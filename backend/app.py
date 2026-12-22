"""Common REST API backend for Helix (Web + Android).

Run with:
    py backend/app.py

Serves the JSON REST API under /api/* and hosts the integrated web app from /
(web/ directory) so both web and Android clients share the same backend and SQLite DB.
"""

from __future__ import annotations

import os
import sqlite3

from flask import Flask, g, jsonify, request, send_from_directory

from auth import (
    RESET_CODE_TTL_MINUTES,
    create_password_reset_code,
    create_session,
    hash_password,
    is_valid_email,
    normalize_email,
    require_auth,
    revoke_all_user_sessions,
    revoke_token,
    serialize_user,
    utc_iso,
    validate_password,
    verify_and_consume_reset_code,
    verify_password,
)
from db import close_db, get_db, init_db
from genomics import analyze_dna_sequence, clean_sequence

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
WEB_DIR = os.path.abspath(os.path.join(BASE_DIR, "..", "web"))
DEV_MODE = os.environ.get("HELIX_DEV_MODE", "0") == "1"
ALLOWED_ORIGINS = {
    origin.strip().rstrip("/")
    for origin in os.environ.get(
        "HELIX_ALLOWED_ORIGINS",
        "http://localhost:8000,http://127.0.0.1:8000",
    ).split(",")
    if origin.strip()
}

app = Flask(__name__, static_folder=WEB_DIR, static_url_path="")
app.teardown_appcontext(close_db)


@app.after_request
def add_cors_headers(response):
    """Enable cross-origin access for standalone web dev servers and mobile clients."""
    origin = request.headers.get("Origin")
    response.headers["Vary"] = "Origin"
    response.headers["X-Content-Type-Options"] = "nosniff"
    response.headers["X-Frame-Options"] = "DENY"
    response.headers["Referrer-Policy"] = "no-referrer"
    if origin in ALLOWED_ORIGINS:
        response.headers["Access-Control-Allow-Origin"] = origin
        response.headers["Access-Control-Allow-Headers"] = "Content-Type, Authorization"
        response.headers["Access-Control-Allow-Methods"] = "GET, POST, PUT, PATCH, DELETE, OPTIONS"
        response.headers["Access-Control-Max-Age"] = "600"
    return response


@app.before_request
def handle_preflight():
    if request.method == "OPTIONS":
        return ("", 204)


def serialize_disorder(row) -> dict:
    return {
        "id": row["id"],
        "name": row["name"],
        "gene": row["gene"],
        "locus": row["locus"],
        "pattern": row["pattern"],
        "example_sequence": row["example_sequence"],
        "accent": row["accent"],
        "tint": row["tint"],
        "label": row["label"],
        "icon_letter": row["icon_letter"],
        "mutation": row["mutation"],
        "precision": row["precision"],
        "stability": row["stability"],
        "risk": row["risk"],
        "status": row["status"],
        "summary": row["summary"],
    }


def serialize_analysis(row) -> dict:
    return {
        "id": row["id"],
        "disorder_id": row["disorder_id"],
        "disorder_name": row["disorder_name"],
        "gene": row["gene"],
        "locus": row["locus"],
        "variant_class": row["variant_class"],
        "pattern": row["pattern"],
        "mutation": row["mutation"],
        "precision": row["precision"],
        "stability": row["stability"],
        "risk": row["risk"],
        "status": row["status"],
        "is_variant": bool(row["is_variant"]),
        "is_match": bool(row["is_match"]),
        "match_start": row["match_start"],
        "match_end": row["match_end"],
        "target_condition": row["target_condition"],
        "sequence": row["sequence"],
        "base_count": row["base_count"],
        "accent": row["accent"],
        "tint": row["tint"],
        "created_at": row["created_at"],
    }


def parse_json() -> dict:
    data = request.get_json(silent=True)
    return data if isinstance(data, dict) else {}


# ---------------------------------------------------------------------------
# Health & Static Web Hosting
# ---------------------------------------------------------------------------

@app.get("/api/health")
def health():
    return jsonify({
        "status": "ok",
        "service": "helix-backend",
        "version": "1.0.0",
        "dev_mode": DEV_MODE,
    })


@app.get("/")
def serve_web_root():
    if os.path.isdir(WEB_DIR):
        return send_from_directory(WEB_DIR, "index.html")
    return jsonify({"service": "helix-backend", "message": "Web assets directory not found."}), 404


@app.get("/<path:asset_path>")
def serve_web_asset(asset_path: str):
    if asset_path.startswith("api/"):
        return jsonify({"error": "Endpoint not found."}), 404
    full_path = os.path.join(WEB_DIR, asset_path)
    if os.path.isfile(full_path):
        return send_from_directory(WEB_DIR, asset_path)
    return send_from_directory(WEB_DIR, "index.html")


# ---------------------------------------------------------------------------
# Authentication Endpoints
# ---------------------------------------------------------------------------

@app.post("/api/auth/register")
def register():
    data = parse_json()
    full_name = (data.get("full_name") or "").strip()
    email = normalize_email(data.get("email") or "")
    password = data.get("password") or ""
    organization = (data.get("organization") or "Genomics lab").strip() or "Genomics lab"

    if len(full_name) < 2:
        return jsonify({"error": "Please enter your full name."}), 400
    if not is_valid_email(email):
        return jsonify({"error": "Please enter a valid email address."}), 400
    pw_error = validate_password(password)
    if pw_error:
        return jsonify({"error": pw_error}), 400

    db = get_db()
    try:
        cursor = db.execute(
            """
            INSERT INTO users (full_name, email, password_hash, organization, role, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (full_name, email, hash_password(password), organization, "Researcher", utc_iso()),
        )
        db.commit()
        user_id = cursor.lastrowid
    except sqlite3.IntegrityError:
        return jsonify({"error": "An account with this email already exists."}), 409

    user_row = db.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
    token, expires_at = create_session(user_id)
    return jsonify({
        "message": "Account created successfully.",
        "token": token,
        "expires_at": expires_at,
        "user": serialize_user(user_row),
    }), 201


@app.post("/api/auth/login")
def login():
    data = parse_json()
    email = normalize_email(data.get("email") or "")
    password = data.get("password") or ""

    if not is_valid_email(email) or not password:
        return jsonify({"error": "Please enter both email and password."}), 400

    db = get_db()
    user_row = db.execute("SELECT * FROM users WHERE email = ?", (email,)).fetchone()
    if not user_row or not verify_password(password, user_row["password_hash"]):
        return jsonify({"error": "Invalid email or password."}), 401

    token, expires_at = create_session(user_row["id"])
    return jsonify({
        "message": "Signed in successfully.",
        "token": token,
        "expires_at": expires_at,
        "user": serialize_user(user_row),
    })


@app.get("/api/auth/me")
@require_auth
def me():
    return jsonify({"user": serialize_user(g.current_user)})


@app.put("/api/auth/profile")
@require_auth
def update_profile():
    data = parse_json()
    full_name = (data.get("full_name") or "").strip()
    organization = (data.get("organization") or "").strip() or "Genomics lab"
    role = (data.get("role") or g.current_user["role"] or "Researcher").strip()

    if len(full_name) < 2:
        return jsonify({"error": "Full name must be at least 2 characters."}), 400

    db = get_db()
    db.execute(
        """
        UPDATE users
        SET full_name = ?, organization = ?, role = ?
        WHERE id = ?
        """,
        (full_name, organization, role, g.current_user["id"]),
    )
    db.commit()
    updated = db.execute("SELECT * FROM users WHERE id = ?", (g.current_user["id"],)).fetchone()
    return jsonify({"message": "Profile updated.", "user": serialize_user(updated)})


@app.post("/api/auth/change-password")
@require_auth
def change_password():
    data = parse_json()
    current_password = data.get("current_password") or ""
    new_password = data.get("new_password") or ""

    if not verify_password(current_password, g.current_user["password_hash"]):
        return jsonify({"error": "Current password is incorrect."}), 400
    pw_error = validate_password(new_password)
    if pw_error:
        return jsonify({"error": pw_error}), 400

    db = get_db()
    db.execute(
        "UPDATE users SET password_hash = ? WHERE id = ?",
        (hash_password(new_password), g.current_user["id"]),
    )
    db.commit()
    return jsonify({"message": "Password updated successfully."})


@app.post("/api/auth/forgot-password")
def forgot_password():
    data = parse_json()
    email = normalize_email(data.get("email") or "")
    if not is_valid_email(email):
        return jsonify({"error": "Please enter a valid email address."}), 400

    db = get_db()
    user_row = db.execute("SELECT id, email FROM users WHERE email = ?", (email,)).fetchone()
    generic_message = (
        "If an account exists for that email, a 6-digit reset code has been generated "
        f"(valid for {RESET_CODE_TTL_MINUTES} minutes)."
    )

    if not user_row:
        return jsonify({"message": generic_message})

    code, expires_at = create_password_reset_code(user_row["id"])
    payload = {"message": generic_message}
    if DEV_MODE:
        # Local development convenience: surface the reset code so the full flow
        # works without configuring an external SMTP server.
        payload["expires_at"] = expires_at
        payload["dev_reset_code"] = code
        app.logger.info("Password reset code for %s: %s (expires %s)", email, code, expires_at)
    return jsonify(payload)


@app.post("/api/auth/reset-password")
def reset_password():
    data = parse_json()
    email = normalize_email(data.get("email") or "")
    code = (data.get("reset_code") or "").strip()
    new_password = data.get("new_password") or ""

    if not is_valid_email(email):
        return jsonify({"error": "Please enter a valid email address."}), 400
    if not code or len(code) != 6 or not code.isdigit():
        return jsonify({"error": "Enter the 6-digit verification code."}), 400
    pw_error = validate_password(new_password)
    if pw_error:
        return jsonify({"error": pw_error}), 400

    db = get_db()
    user_row = db.execute("SELECT id FROM users WHERE email = ?", (email,)).fetchone()
    if not user_row or not verify_and_consume_reset_code(user_row["id"], code):
        return jsonify({"error": "Invalid or expired reset code."}), 400

    db.execute(
        "UPDATE users SET password_hash = ? WHERE id = ?",
        (hash_password(new_password), user_row["id"]),
    )
    db.commit()
    revoke_all_user_sessions(user_row["id"])
    return jsonify({"message": "Password has been reset. You can now sign in with your new password."})


@app.post("/api/auth/logout")
@require_auth
def logout():
    revoke_token(g.auth_token)
    return jsonify({"message": "Signed out successfully."})


# ---------------------------------------------------------------------------
# Reference Data & Genomic Analysis Endpoints
# ---------------------------------------------------------------------------

@app.get("/api/disorders")
def list_disorders():
    query = (request.args.get("q") or "").strip().lower()
    db = get_db()
    rows = db.execute("SELECT * FROM disorders ORDER BY sort_order ASC").fetchall()
    items = [serialize_disorder(row) for row in rows]
    if query:
        items = [
            item for item in items
            if query in f"{item['name']} {item['gene']} {item['locus']} {item['label']}".lower()
        ]
    return jsonify({"disorders": items})


@app.get("/api/research")
def list_research():
    db = get_db()
    rows = db.execute("SELECT index_label, title, body FROM research_notes ORDER BY id ASC").fetchall()
    return jsonify({
        "headline": "Precision editing, measured responsibly.",
        "subtitle": "Review emerging genomic therapies and the evidence questions that remain.",
        "notes": [
            {"index": row["index_label"], "title": row["title"], "body": row["body"]}
            for row in rows
        ],
    })


@app.get("/api/overview")
@require_auth
def overview():
    user_id = g.current_user["id"]
    db = get_db()
    counts = db.execute(
        """
        SELECT
            COUNT(*) AS total,
            SUM(CASE WHEN is_match = 1 AND is_variant = 1 THEN 1 ELSE 0 END) AS variants,
            SUM(CASE WHEN is_match = 1 AND disorder_id = 'healthy' THEN 1 ELSE 0 END) AS healthy,
            SUM(CASE WHEN is_match = 0 THEN 1 ELSE 0 END) AS unmatched
        FROM analyses
        WHERE user_id = ?
        """,
        (user_id,),
    ).fetchone()

    recent_rows = db.execute(
        """
        SELECT * FROM analyses
        WHERE user_id = ?
        ORDER BY id DESC
        LIMIT 6
        """,
        (user_id,),
    ).fetchall()

    return jsonify({
        "total_analyses": int(counts["total"] or 0),
        "variants_detected": int(counts["variants"] or 0),
        "healthy_matches": int(counts["healthy"] or 0),
        "unmatched_count": int(counts["unmatched"] or 0),
        "recent_analyses": [serialize_analysis(row) for row in recent_rows],
    })


@app.get("/api/analyses")
@require_auth
def list_analyses():
    db = get_db()
    rows = db.execute(
        """
        SELECT * FROM analyses
        WHERE user_id = ?
        ORDER BY id DESC
        LIMIT 100
        """,
        (g.current_user["id"],),
    ).fetchall()
    return jsonify({"analyses": [serialize_analysis(row) for row in rows]})


@app.get("/api/analyses/<int:analysis_id>")
@require_auth
def get_analysis(analysis_id: int):
    db = get_db()
    row = db.execute(
        "SELECT * FROM analyses WHERE id = ? AND user_id = ?",
        (analysis_id, g.current_user["id"]),
    ).fetchone()
    if not row:
        return jsonify({"error": "Analysis not found."}), 404
    return jsonify({"analysis": serialize_analysis(row)})


@app.post("/api/analyses/analyze")
@require_auth
def analyze():
    data = parse_json()
    raw_sequence = data.get("sequence") or ""
    target_condition = (data.get("target_condition") or "auto").strip() or "auto"
    cleaned = clean_sequence(raw_sequence)

    if len(cleaned) < 20:
        return jsonify({"error": "Please enter at least 20 valid DNA bases (A, T, C, G)."}), 400
    if len(cleaned) > 50_000:
        return jsonify({"error": "Sequence exceeds the 50,000-base limit for this workspace."}), 400

    db = get_db()
    disorder_rows = db.execute("SELECT * FROM disorders ORDER BY sort_order ASC").fetchall()
    disorders = [serialize_disorder(row) for row in disorder_rows]

    result = analyze_dna_sequence(cleaned, disorders, target_condition=target_condition)
    created_at = utc_iso()

    cursor = db.execute(
        """
        INSERT INTO analyses (
            user_id, disorder_id, disorder_name, gene, locus, variant_class,
            pattern, mutation, precision, stability, risk, status,
            is_variant, is_match, match_start, match_end, target_condition,
            sequence, base_count, accent, tint, created_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """,
        (
            g.current_user["id"],
            result["disorder_id"],
            result["disorder_name"],
            result["gene"],
            result["locus"],
            result["variant_class"],
            result["pattern"],
            result["mutation"],
            result["precision"],
            result["stability"],
            result["risk"],
            result["status"],
            1 if result["is_variant"] else 0,
            1 if result["is_match"] else 0,
            result["match_start"],
            result["match_end"],
            result["target_condition"],
            result["sequence"],
            result["base_count"],
            result["accent"],
            result["tint"],
            created_at,
        ),
    )
    db.commit()

    saved = db.execute("SELECT * FROM analyses WHERE id = ?", (cursor.lastrowid,)).fetchone()
    return jsonify({"analysis": serialize_analysis(saved)}), 201


@app.delete("/api/analyses/<int:analysis_id>")
@require_auth
def delete_analysis(analysis_id: int):
    db = get_db()
    cursor = db.execute(
        "DELETE FROM analyses WHERE id = ? AND user_id = ?",
        (analysis_id, g.current_user["id"]),
    )
    db.commit()
    if cursor.rowcount == 0:
        return jsonify({"error": "Analysis not found."}), 404
    return jsonify({"message": "Analysis deleted."})


# ---------------------------------------------------------------------------
# Entry Point
# ---------------------------------------------------------------------------

init_db()

if __name__ == "__main__":
    host = os.environ.get("HELIX_HOST", "0.0.0.0")
    port = int(os.environ.get("HELIX_PORT", "8000"))
    print(f"Helix backend running on http://localhost:{port} (LAN: http://0.0.0.0:{port})")
    print("Demo account: sandhya@helix.lab / HelixLab2026!")
    app.run(host=host, port=port, debug=False)
