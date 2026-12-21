"""Genomic sequence cleaning and variant motif analysis engine."""

from __future__ import annotations

import re

FASTA_HEADER_RE = re.compile(r">.*$", re.MULTILINE)
NON_DNA_RE = re.compile(r"[^ATCGatcg]")


def clean_sequence(raw_sequence: str) -> str:
    """Strip FASTA headers and whitespace/non-DNA characters, returning uppercase ATCG."""
    if not raw_sequence:
        return ""
    without_headers = FASTA_HEADER_RE.sub("", raw_sequence)
    return NON_DNA_RE.sub("", without_headers).upper()


def analyze_dna_sequence(sequence: str, disorders: list[dict], target_condition: str = "auto") -> dict:
    """Match cleaned DNA sequence against the reference disorder motifs.

    If target_condition matches a specific disorder id (not "auto"), prioritize checking
    that disorder first, then fall back to scanning all motifs.
    """
    cleaned = clean_sequence(sequence)
    matched = None

    if target_condition and target_condition != "auto":
        for item in disorders:
            if item["id"] == target_condition and item["pattern"] in cleaned:
                matched = item
                break

    if matched is None:
        for item in disorders:
            if item["pattern"] in cleaned:
                matched = item
                break

    if matched:
        pattern = matched["pattern"]
        match_start = cleaned.find(pattern)
        match_end = match_start + len(pattern) if match_start >= 0 else -1
        return {
            "disorder_id": matched["id"],
            "disorder_name": matched["name"],
            "gene": matched["gene"],
            "locus": matched["locus"],
            "variant_class": matched["label"],
            "pattern": pattern,
            "accent": matched["accent"],
            "tint": matched["tint"],
            "mutation": matched["mutation"],
            "precision": matched["precision"],
            "stability": matched["stability"],
            "risk": matched["risk"],
            "status": matched["status"],
            "is_variant": matched["id"] != "healthy",
            "is_match": True,
            "match_start": match_start,
            "match_end": match_end,
            "target_condition": target_condition or "auto",
            "sequence": cleaned,
            "base_count": len(cleaned),
        }

    return {
        "disorder_id": "unknown",
        "disorder_name": "No reference match",
        "gene": "Unknown",
        "locus": "Unknown",
        "variant_class": "Unknown",
        "pattern": "",
        "accent": "#728095",
        "tint": "#edf1f3",
        "mutation": "No pathogenic pattern identified",
        "precision": "—",
        "stability": "—",
        "risk": "Unknown",
        "status": "No match",
        "is_variant": False,
        "is_match": False,
        "match_start": -1,
        "match_end": -1,
        "target_condition": target_condition or "auto",
        "sequence": cleaned,
        "base_count": len(cleaned),
    }
