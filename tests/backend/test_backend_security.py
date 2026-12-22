"""Local-only API security regression suite; all generated inputs stay on Flask's test client."""

from __future__ import annotations

import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

import pytest


ROOT = Path(__file__).resolve().parents[2]
BACKEND_DIR = ROOT / "backend"
SUPABASE_SCHEMA = (ROOT / "supabase" / "schema.sql").read_text(encoding="utf-8")
_test_db_dir = Path(tempfile.mkdtemp(prefix="helix-security-tests-"))
os.environ["HELIX_DB_PATH"] = str(_test_db_dir / "helix-security.sqlite3")
os.environ["HELIX_DEV_MODE"] = "0"
os.environ["HELIX_ALLOWED_ORIGINS"] = "http://localhost:8000,http://127.0.0.1:8000"
sys.path.insert(0, str(BACKEND_DIR))

from app import app as flask_app  # noqa: E402
from auth import create_session, hash_password  # noqa: E402
from db import get_db  # noqa: E402


flask_app.config.update(TESTING=True)


@pytest.fixture(scope="session")
def security_context():
    client = flask_app.test_client()
    with flask_app.app_context():
        db = get_db()
        demo = db.execute("SELECT id FROM users WHERE email = ?", ("sandhya@helix.lab",)).fetchone()
        db.execute(
            "INSERT INTO users (full_name, email, password_hash, organization, role, created_at) "
            "VALUES (?, ?, ?, ?, ?, ?)",
            ("Other Researcher", "other@helix.lab", hash_password("TestPassword123"), "Lab B", "Researcher", "2026-01-01T00:00:00Z"),
        )
        other_id = db.execute("SELECT id FROM users WHERE email = ?", ("other@helix.lab",)).fetchone()["id"]
        db.commit()
        demo_token, _ = create_session(demo["id"])
        other_token, _ = create_session(other_id)

    owner_headers = {"Authorization": f"Bearer {demo_token}"}
    other_headers = {"Authorization": f"Bearer {other_token}"}
    foreign_analysis_ids = []
    for _ in range(80):
        response = client.post(
            "/api/analyses/analyze",
            headers=other_headers,
            json={"sequence": "C" * 20},
        )
        assert response.status_code == 201
        foreign_analysis_ids.append(response.get_json()["analysis"]["id"])

    return client, owner_headers, other_headers, foreign_analysis_ids


AUTH_HEADERS = [
    None,
    "",
    "Bearer",
    "Basic dXNlcjpwYXNz",
    *[f"Bearer invalid-token-{index:02d}" for index in range(36)],
]
PROTECTED_PATHS = [
    "/api/auth/me",
    "/api/overview",
    "/api/analyses",
    "/api/analyses/1",
]
UNAUTHORIZED_CASES = [
    (path, header, f"TC-API-AUTH-{path.rsplit('/', 1)[-1]}-{index:02d}")
    for path in PROTECTED_PATHS
    for index, header in enumerate(AUTH_HEADERS)
]

INVALID_EMAILS = [
    (f"probe{index:03d}' OR '1'='1 @example.invalid", f"TC-API-INPUT-EMAIL-{index:03d}")
    for index in range(100)
]

MALFORMED_REGISTRATION_BODIES = []
for _index in range(40):
    if _index % 4 == 0:
        _body = f'{{"full_name":"User {_index}",'
    elif _index % 4 == 1:
        _body = json.dumps([_index, "unexpected array"])
    elif _index % 4 == 2:
        _body = json.dumps({"full_name": "", "email": f"body-{_index}@example.invalid"})
    else:
        _body = json.dumps(None)
    MALFORMED_REGISTRATION_BODIES.append((_body, f"TC-API-INPUT-BODY-{_index:03d}"))

IDOR_CASES = [
    (action, index, f"TC-API-IDOR-{action.upper()}-{index:03d}")
    for action in ("read", "delete")
    for index in range(40)
]
PASSWORD_RESET_CASES = [
    (
        "sandhya@helix.lab" if index % 2 == 0 else f"missing-{index:02d}@helix.lab",
        f"TC-API-RESET-ENUM-{index:02d}",
    )
    for index in range(20)
]


@pytest.mark.parametrize(
    "path,authorization,case_id",
    UNAUTHORIZED_CASES,
    ids=[case_id for _, _, case_id in UNAUTHORIZED_CASES],
)
def test_protected_routes_reject_missing_or_invalid_bearer_tokens(security_context, path, authorization, case_id):
    client, _, _, _ = security_context
    headers = {} if authorization is None else {"Authorization": authorization}
    response = client.get(path, headers=headers)
    assert response.status_code == 401, case_id
    assert "error" in response.get_json()


@pytest.mark.parametrize("email,case_id", INVALID_EMAILS, ids=[case_id for _, case_id in INVALID_EMAILS])
def test_registration_rejects_sql_shaped_invalid_email_without_writing(security_context, email, case_id):
    client, _, _, _ = security_context
    response = client.post(
        "/api/auth/register",
        json={"full_name": "Security Probe", "email": email, "password": "SafePass123"},
    )
    assert response.status_code == 400, case_id
    assert "valid email" in response.get_json()["error"]


@pytest.mark.parametrize(
    "body,case_id",
    MALFORMED_REGISTRATION_BODIES,
    ids=[case_id for _, case_id in MALFORMED_REGISTRATION_BODIES],
)
def test_registration_handles_malformed_and_non_object_json(security_context, body, case_id):
    client, _, _, _ = security_context
    response = client.post("/api/auth/register", data=body, content_type="application/json")
    assert response.status_code == 400, case_id
    assert isinstance(response.get_json().get("error"), str)


@pytest.mark.parametrize("action,index,case_id", IDOR_CASES, ids=[case_id for _, _, case_id in IDOR_CASES])
def test_analysis_records_are_isolated_between_users(security_context, action, index, case_id):
    client, owner_headers, other_headers, foreign_ids = security_context
    analysis_id = foreign_ids[index]
    if action == "read":
        response = client.get(f"/api/analyses/{analysis_id}", headers=owner_headers)
        assert response.status_code == 404, case_id
        assert "analysis" not in response.get_json()
    else:
        response = client.delete(f"/api/analyses/{analysis_id}", headers=owner_headers)
        assert response.status_code == 404, case_id
        assert client.get(f"/api/analyses/{analysis_id}", headers=other_headers).status_code == 200


@pytest.mark.parametrize(
    "origin,allowed",
    [
        ("http://localhost:8000", True),
        ("http://127.0.0.1:8000", True),
        ("https://attacker.invalid", False),
        ("http://localhost.evil.invalid:8000", False),
        ("null", False),
        ("https://localhost:8000", False),
        ("http://localhost:8001", False),
        ("*", False),
    ],
    ids=[f"TC-API-CORS-{index:02d}" for index in range(8)],
)
def test_cors_is_restricted_to_configured_exact_origins(security_context, origin, allowed):
    client, _, _, _ = security_context
    response = client.get("/api/health", headers={"Origin": origin})
    assert response.headers.get("Access-Control-Allow-Origin") == (origin if allowed else None)
    assert "Origin" in response.headers.get("Vary", "")


@pytest.mark.parametrize(
    "origin,allowed",
    [("http://localhost:8000", True), ("https://attacker.invalid", False)],
    ids=["TC-API-PREFLIGHT-TRUSTED", "TC-API-PREFLIGHT-UNTRUSTED"],
)
def test_cors_preflight_obeys_origin_allowlist(security_context, origin, allowed):
    client, _, _, _ = security_context
    response = client.options(
        "/api/health",
        headers={
            "Origin": origin,
            "Access-Control-Request-Method": "POST",
            "Access-Control-Request-Headers": "Authorization, Content-Type",
        },
    )
    assert response.status_code == 204
    assert response.headers.get("Access-Control-Allow-Origin") == (origin if allowed else None)


def test_security_response_headers_are_present(security_context):
    client, _, _, _ = security_context
    response = client.get("/api/health")
    assert response.headers["X-Content-Type-Options"] == "nosniff"
    assert response.headers["X-Frame-Options"] == "DENY"
    assert response.headers["Referrer-Policy"] == "no-referrer"


@pytest.mark.parametrize(
    "email,case_id",
    PASSWORD_RESET_CASES,
    ids=[case_id for _, case_id in PASSWORD_RESET_CASES],
)
def test_password_reset_does_not_disclose_account_existence(security_context, email, case_id):
    client, _, _, _ = security_context
    response = client.post("/api/auth/forgot-password", json={"email": email})
    assert response.status_code == 200, case_id
    assert set(response.get_json()) == {"message"}
    assert "dev_reset_code" not in response.get_json()


def test_development_reset_code_requires_explicit_opt_in():
    environment = os.environ.copy()
    environment.pop("HELIX_DEV_MODE", None)
    environment["HELIX_DB_PATH"] = str(_test_db_dir / "default-mode.sqlite3")
    result = subprocess.run(
        [sys.executable, "-c", "import app; print(app.DEV_MODE)"],
        cwd=BACKEND_DIR,
        env=environment,
        capture_output=True,
        text=True,
        check=True,
        timeout=30,
    )
    assert result.stdout.strip() == "False"


@pytest.mark.parametrize(
    "table",
    ["profiles", "disorders", "research_notes", "analyses"],
    ids=[f"TC-SUPABASE-RLS-{table.upper()}" for table in ("profiles", "disorders", "research_notes", "analyses")],
)
def test_supabase_tables_enable_row_level_security(table):
    statement = rf"ALTER TABLE public\.{table} ENABLE ROW LEVEL SECURITY;"
    assert re.search(statement, SUPABASE_SCHEMA, flags=re.IGNORECASE)


@pytest.mark.parametrize(
    "policy,table,operation,ownership_column",
    [
        ("Users can view own profile", "profiles", "SELECT", "id"),
        ("Users can insert own profile", "profiles", "INSERT", "id"),
        ("Users can update own profile", "profiles", "UPDATE", "id"),
        ("Users can view own analyses", "analyses", "SELECT", "user_id"),
        ("Users can create own analyses", "analyses", "INSERT", "user_id"),
        ("Users can delete own analyses", "analyses", "DELETE", "user_id"),
    ],
    ids=[
        "TC-SUPABASE-PROFILE-SELECT",
        "TC-SUPABASE-PROFILE-INSERT",
        "TC-SUPABASE-PROFILE-UPDATE",
        "TC-SUPABASE-ANALYSIS-SELECT",
        "TC-SUPABASE-ANALYSIS-INSERT",
        "TC-SUPABASE-ANALYSIS-DELETE",
    ],
)
def test_supabase_user_policies_bind_rows_to_authenticated_user(policy, table, operation, ownership_column):
    escaped_policy = re.escape(policy)
    pattern = (
        rf'CREATE POLICY "{escaped_policy}"\s+ON public\.{table} FOR {operation}'
        rf'.*?auth\.uid\(\)\s*=\s*{ownership_column}'
    )
    assert re.search(pattern, SUPABASE_SCHEMA, flags=re.IGNORECASE | re.DOTALL)


@pytest.mark.parametrize(
    "table",
    ["disorders", "research_notes"],
    ids=["TC-SUPABASE-REFERENCE-DISORDERS", "TC-SUPABASE-REFERENCE-RESEARCH"],
)
def test_supabase_reference_tables_have_no_client_write_grants(table):
    grants = re.findall(rf"GRANT\s+([^;]+)\s+ON\s+public\.{table}\s+TO\s+([^;]+);", SUPABASE_SCHEMA, re.IGNORECASE)
    assert grants
    assert all(not re.search(r"\b(INSERT|UPDATE|DELETE|ALL)\b", privileges, re.IGNORECASE) for privileges, _ in grants)


def test_supabase_overview_rpc_is_invoker_scoped():
    rpc = re.search(
        r"CREATE OR REPLACE FUNCTION public\.get_overview\(\).*?\$\$;",
        SUPABASE_SCHEMA,
        flags=re.IGNORECASE | re.DOTALL,
    )
    assert rpc is not None
    assert re.search(r"SECURITY INVOKER", rpc.group(), flags=re.IGNORECASE)
    assert "auth.uid()" in rpc.group()