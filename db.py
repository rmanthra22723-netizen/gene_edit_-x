"""SQLite database connection, schema creation, and initial reference data seeding."""

from __future__ import annotations

import os
import sqlite3
from datetime import datetime, timezone

from flask import g

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DB_PATH = os.environ.get("HELIX_DB_PATH", os.path.join(BASE_DIR, "helix.db"))

SEED_DISORDERS = [
    {
        "id": "healthy",
        "name": "Healthy variant",
        "gene": "HBB",
        "locus": "Chr 11",
        "pattern": "CCTGAGGAGA",
        "example_sequence": "GCTACTCCTGAGGAGAACTCTGTGGAGGCTAAGGCTAAC",
        "accent": "#4e9a86",
        "tint": "#edf6f3",
        "label": "Reference",
        "icon_letter": "H",
        "mutation": "No pathogenic motif",
        "precision": "99%",
        "stability": "99%",
        "risk": "Very low",
        "status": "Reference match",
        "summary": "Matches the wild-type beta-globin coding motif on chromosome 11.",
    },
    {
        "id": "sickle",
        "name": "Sickle cell",
        "gene": "HBB",
        "locus": "Chr 11",
        "pattern": "CCTGTGGAGA",
        "example_sequence": "GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC",
        "accent": "#c56c63",
        "tint": "#f8eeee",
        "label": "Missense",
        "icon_letter": "S",
        "mutation": "HBB missense change (A→T)",
        "precision": "91%",
        "stability": "88%",
        "risk": "Low",
        "status": "Variant detected",
        "summary": "Single nucleotide substitution replacing glutamic acid with valine in beta-globin.",
    },
    {
        "id": "thalassemia",
        "name": "Beta thalassemia",
        "gene": "HBB",
        "locus": "Chr 11",
        "pattern": "GTTGATGGT",
        "example_sequence": "GTTGATGGTAGTCTACGAACTGCTACGATGGGCTA",
        "accent": "#c99543",
        "tint": "#f7f1e7",
        "label": "Frameshift",
        "icon_letter": "β",
        "mutation": "Beta-globin variant",
        "precision": "89%",
        "stability": "85%",
        "risk": "Moderate",
        "status": "Variant detected",
        "summary": "Disruptive HBB frameshift motif affecting hemoglobin beta-chain synthesis.",
    },
    {
        "id": "cf",
        "name": "Cystic fibrosis",
        "gene": "CFTR",
        "locus": "Chr 7",
        "pattern": "TTTGGTGTTTCCTATGAT",
        "example_sequence": "GCACTTTTGGTGTTTCCTATGATGAATATAGATAC",
        "accent": "#7464d8",
        "tint": "#f0eef9",
        "label": "Deletion",
        "icon_letter": "C",
        "mutation": "CFTR sequence variant",
        "precision": "87%",
        "stability": "84%",
        "risk": "Moderate",
        "status": "Variant detected",
        "summary": "CFTR channel sequence variant associated with impaired chloride transport.",
    },
    {
        "id": "dmd",
        "name": "Duchenne MD",
        "gene": "DMD",
        "locus": "X chromosome",
        "pattern": "ATGGATCCGATGGTTACT",
        "example_sequence": "GACTATGGATCCGATGGTTACTAGAGTCTTACG",
        "accent": "#567ba8",
        "tint": "#edf2f7",
        "label": "Exon variant",
        "icon_letter": "D",
        "mutation": "DMD exon variant",
        "precision": "86%",
        "stability": "82%",
        "risk": "Moderate",
        "status": "Variant detected",
        "summary": "Exonic motif alteration in the dystrophin gene on the X chromosome.",
    },
]

SEED_RESEARCH = [
    {
        "index_label": "01",
        "title": "Clinical context",
        "body": "Genetic interpretation requires clinical validation and should never replace diagnosis by a qualified professional.",
    },
    {
        "index_label": "02",
        "title": "Editing constraints",
        "body": "Off-target activity, delivery efficiency, mosaicism, and long-term stability remain active research areas.",
    },
    {
        "index_label": "03",
        "title": "Data integrity",
        "body": "Use representative, validated samples and retain provenance for every sequence entered into a workspace.",
    },
]


def utc_iso() -> str:
    return datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")


def get_db() -> sqlite3.Connection:
    if "db" not in g:
        conn = sqlite3.connect(DB_PATH)
        conn.row_factory = sqlite3.Row
        conn.execute("PRAGMA foreign_keys = ON;")
        g.db = conn
    return g.db


def close_db(_exc=None) -> None:
    conn = g.pop("db", None)
    if conn is not None:
        conn.close()


def init_db() -> None:
    """Create tables and seed reference disorders, research notes, and a demo user."""
    from auth import hash_password

    os.makedirs(os.path.dirname(DB_PATH), exist_ok=True)
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON;")

    conn.executescript(
        """
        CREATE TABLE IF NOT EXISTS users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name TEXT NOT NULL,
            email TEXT NOT NULL UNIQUE,
            password_hash TEXT NOT NULL,
            organization TEXT NOT NULL DEFAULT 'Genomics lab',
            role TEXT NOT NULL DEFAULT 'Researcher',
            created_at TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            token_hash TEXT NOT NULL UNIQUE,
            created_at TEXT NOT NULL,
            expires_at TEXT NOT NULL,
            FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS password_resets (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            code_hash TEXT NOT NULL,
            created_at TEXT NOT NULL,
            expires_at TEXT NOT NULL,
            used INTEGER NOT NULL DEFAULT 0,
            FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS disorders (
            id TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            gene TEXT NOT NULL,
            locus TEXT NOT NULL,
            pattern TEXT NOT NULL,
            example_sequence TEXT NOT NULL,
            accent TEXT NOT NULL,
            tint TEXT NOT NULL,
            label TEXT NOT NULL,
            icon_letter TEXT NOT NULL,
            mutation TEXT NOT NULL,
            precision TEXT NOT NULL,
            stability TEXT NOT NULL,
            risk TEXT NOT NULL,
            status TEXT NOT NULL,
            summary TEXT NOT NULL,
            sort_order INTEGER NOT NULL DEFAULT 0
        );

        CREATE TABLE IF NOT EXISTS research_notes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            index_label TEXT NOT NULL UNIQUE,
            title TEXT NOT NULL,
            body TEXT NOT NULL
        );

        CREATE TABLE IF NOT EXISTS analyses (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            disorder_id TEXT NOT NULL,
            disorder_name TEXT NOT NULL,
            gene TEXT NOT NULL,
            locus TEXT NOT NULL,
            variant_class TEXT NOT NULL,
            pattern TEXT NOT NULL,
            mutation TEXT NOT NULL,
            precision TEXT NOT NULL,
            stability TEXT NOT NULL,
            risk TEXT NOT NULL,
            status TEXT NOT NULL,
            is_variant INTEGER NOT NULL DEFAULT 0,
            is_match INTEGER NOT NULL DEFAULT 0,
            match_start INTEGER NOT NULL DEFAULT -1,
            match_end INTEGER NOT NULL DEFAULT -1,
            target_condition TEXT NOT NULL DEFAULT 'auto',
            sequence TEXT NOT NULL,
            base_count INTEGER NOT NULL,
            accent TEXT NOT NULL DEFAULT '#728095',
            tint TEXT NOT NULL DEFAULT '#edf1f3',
            created_at TEXT NOT NULL,
            FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
        );

        CREATE INDEX IF NOT EXISTS idx_sessions_user ON sessions(user_id);
        CREATE INDEX IF NOT EXISTS idx_analyses_user ON analyses(user_id, created_at DESC);
        CREATE INDEX IF NOT EXISTS idx_resets_user ON password_resets(user_id);
        """
    )

    for order, item in enumerate(SEED_DISORDERS):
        conn.execute(
            """
            INSERT OR REPLACE INTO disorders (
                id, name, gene, locus, pattern, example_sequence, accent, tint,
                label, icon_letter, mutation, precision, stability, risk, status,
                summary, sort_order
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            (
                item["id"],
                item["name"],
                item["gene"],
                item["locus"],
                item["pattern"],
                item["example_sequence"],
                item["accent"],
                item["tint"],
                item["label"],
                item["icon_letter"],
                item["mutation"],
                item["precision"],
                item["stability"],
                item["risk"],
                item["status"],
                item["summary"],
                order,
            ),
        )

    for note in SEED_RESEARCH:
        conn.execute(
            """
            INSERT OR REPLACE INTO research_notes (index_label, title, body)
            VALUES (?, ?, ?)
            """,
            (note["index_label"], note["title"], note["body"]),
        )

    demo_email = "sandhya@helix.lab"
    existing_demo = conn.execute(
        "SELECT id FROM users WHERE email = ?", (demo_email,)
    ).fetchone()
    if existing_demo is None:
        conn.execute(
            """
            INSERT INTO users (full_name, email, password_hash, organization, role, created_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """,
            (
                "Dr. Sandhya",
                demo_email,
                hash_password("HelixLab2026!"),
                "Genomics lab",
                "Lead Geneticist",
                utc_iso(),
            ),
        )

    conn.commit()
    conn.close()
