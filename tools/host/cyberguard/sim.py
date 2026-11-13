"""Replay recorded/synthetic NDJSON event streams from protocol/fixtures (shared with Kotlin tests)."""
from __future__ import annotations
from pathlib import Path
from typing import Iterator

FIXTURES = Path(__file__).resolve().parents[3] / "protocol" / "fixtures"
DEFAULT = "evil_twin_and_deauth.ndjson"


def replay(path: str | Path) -> Iterator[str]:
    with open(path, encoding="utf-8", errors="replace") as f:
        for line in f:
            if line.strip():
                yield line.strip()


def scenario(name: str = DEFAULT) -> Iterator[str]:
    yield from replay(FIXTURES / name)
