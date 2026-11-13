from __future__ import annotations
import json
from dataclasses import dataclass, field
from typing import Any

@dataclass
class Event:
    ts: float
    src: str
    type: str
    data: dict[str, Any] = field(default_factory=dict)
    v: int = 1
    seq: int | None = None

    @staticmethod
    def from_json(line: str) -> "Event | None":
        try:
            o = json.loads(line)
            if not isinstance(o, dict) or o.get("v") != 1 or not isinstance(o.get("type"), str):
                return None
            data = o.get("data", {})
            if not isinstance(data, dict):
                return None
            return Event(ts=float(o.get("ts", 0)), src=str(o.get("src", "?")),
                         type=o["type"], data=data, seq=o.get("seq"))
        except (ValueError, TypeError):
            return None

@dataclass
class Finding:
    kind: str            # e.g. deauth_flood, evil_twin
    severity: str        # info | low | medium | high
    summary: str
    evidence: dict[str, Any] = field(default_factory=dict)

@dataclass
class Action:
    name: str            # must be in POLICY allowlist
    text: str
    needs_confirm: bool = True
