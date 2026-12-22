"""Password hashing, opaque bearer sessions, and password-reset helpers.

Uses only the Python standard library (PBKDF2-HMAC-SHA256 + secrets) so it runs
cleanly on Python 3.11+ without native wheel issues.
"""

from __future__ import annotations

import hashlib
import hmac
import re
import secrets
from datetime import datetime, timedelta, timezone
from functools import wraps
from typing import Callable, Optional

from flask import g, jsonify, request

from db import get_db

PBKDF2_ITERATIONS = 200_000
SESSION_TTL_DAYS = 7
RESET_CODE_TTL_MINUTES = 15
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")


def utc_now() -> datetime:
    return datetime.now(timezone.utc)


def utc_iso(dt: Optional[datetime] = None) -> str:
    target = dt or utc_now()
    return target.isoformat().replace("+00:00", "Z")


def parse_iso(value: str) -> datetime:
    return datetime.fromisoformat(value.replace("Z", "+00:00"))


def normalize_email(email: str) -> str:
    return (email or "").strip().lower()


def is_valid_email(email: str) -> bool:
    return bool(EMAIL_RE.match(normalize_email(email)))


def validate_password(password: str) -> Optional[str]:
    if not password or len(password) < 8:
        return "Password must be at least 8 characters long."
    if not re.search(r"[A-Za-z]", password) or not re.search(r"\d", password):
        return "Password must include at least one letter and one number."
    return None


def hash_password(password: str) -> str:
    salt = secrets.token_hex(16)
    digest = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        salt.encode("utf-8"),
        PBKDF2_ITERATIONS,
    ).hex()
    return f"pbkdf2_sha256${PBKDF2_ITERATIONS}${salt}${digest}"


def verify_password(password: str, stored_hash: str) -> bool:
    try:
        algorithm, iter_str, salt, expected_hex = stored_hash.split("$", 3)
        if algorithm != "pbkdf2_sha256":
            return False
        iterations = int(iter_str)
    except (ValueError, AttributeError):
        return False

    actual_hex = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        salt.encode("utf-8"),
        iterations,
    ).hex()
    return hmac.compare_digest(actual_hex, expected_hex)


def serialize_user(row) -> dict:
    parts = [p for p in (row["full_name"] or "").strip().split() if p]
    if len(parts) >= 2:
        initials = (parts[0][0] + parts[-1][0]).upper()
    elif parts:
        initials = parts[0][:2].upper()
    else:
        initials = "HX"

    return {
        "id": row["id"],
        "full_name": row["full_name"],
        "email": row["email"],
        "organization": row["organization"] or "Genomics lab",
        "role": row["role"] or "Researcher",
        "initials": initials,
        "created_at": row["created_at"],
    }


def create_session(user_id: int) -> tuple[str, str]:
    token = secrets.token_urlsafe(32)
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    created_at = utc_now()
    expires_at = created_at + timedelta(days=SESSION_TTL_DAYS)
    db = get_db()
    db.execute(
        """
        INSERT INTO sessions (user_id, token_hash, created_at, expires_at)
        VALUES (?, ?, ?, ?)
        """,
        (user_id, token_hash, utc_iso(created_at), utc_iso(expires_at)),
    )
    db.commit()
    return token, utc_iso(expires_at)


def revoke_token(token: str) -> None:
    if not token:
        return
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    db = get_db()
    db.execute("DELETE FROM sessions WHERE token_hash = ?", (token_hash,))
    db.commit()


def revoke_all_user_sessions(user_id: int) -> None:
    db = get_db()
    db.execute("DELETE FROM sessions WHERE user_id = ?", (user_id,))
    db.commit()


def extract_bearer_token() -> Optional[str]:
    header = request.headers.get("Authorization", "")
    if header.lower().startswith("bearer "):
        token = header[7:].strip()
        return token or None
    return None


def get_session_user(token: Optional[str]):
    if not token:
        return None
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    db = get_db()
    row = db.execute(
        """
        SELECT u.*, s.expires_at AS session_expires_at, s.id AS session_id
        FROM sessions s
        JOIN users u ON u.id = s.user_id
        WHERE s.token_hash = ?
        """,
        (token_hash,),
    ).fetchone()
    if not row:
        return None
    if parse_iso(row["session_expires_at"]) <= utc_now():
        db.execute("DELETE FROM sessions WHERE id = ?", (row["session_id"],))
        db.commit()
        return None
    return row


def require_auth(fn: Callable):
    @wraps(fn)
    def wrapper(*args, **kwargs):
        token = extract_bearer_token()
        user = get_session_user(token)
        if not user:
            return jsonify({"error": "Authentication required. Please sign in again."}), 401
        g.current_user = user
        g.auth_token = token
        return fn(*args, **kwargs)

    return wrapper


def create_password_reset_code(user_id: int) -> tuple[str, str]:
    # Cryptographically secure 6-digit numeric reset code
    code = f"{secrets.randbelow(1_000_000):06d}"
    code_hash = hashlib.sha256(code.encode("utf-8")).hexdigest()
    created_at = utc_now()
    expires_at = created_at + timedelta(minutes=RESET_CODE_TTL_MINUTES)

    db = get_db()
    db.execute("UPDATE password_resets SET used = 1 WHERE user_id = ? AND used = 0", (user_id,))
    db.execute(
        """
        INSERT INTO password_resets (user_id, code_hash, created_at, expires_at, used)
        VALUES (?, ?, ?, ?, 0)
        """,
        (user_id, code_hash, utc_iso(created_at), utc_iso(expires_at)),
    )
    db.commit()
    return code, utc_iso(expires_at)


def verify_and_consume_reset_code(user_id: int, code: str) -> bool:
    cleaned = (code or "").strip()
    if not cleaned:
        return False
    code_hash = hashlib.sha256(cleaned.encode("utf-8")).hexdigest()
    db = get_db()
    row = db.execute(
        """
        SELECT id, expires_at
        FROM password_resets
        WHERE user_id = ? AND code_hash = ? AND used = 0
        ORDER BY id DESC
        LIMIT 1
        """,
        (user_id, code_hash),
    ).fetchone()
    if not row:
        return False
    if parse_iso(row["expires_at"]) <= utc_now():
        db.execute("UPDATE password_resets SET used = 1 WHERE id = ?", (row["id"],))
        db.commit()
        return False
    db.execute("UPDATE password_resets SET used = 1 WHERE id = ?", (row["id"],))
    db.commit()
    return True
