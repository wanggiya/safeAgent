from __future__ import annotations
from .sensor_decode import decode_event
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
    def from_json(line: str | bytes) -> "Event | None":
        obj = decode_event(line)
        return None if obj is None else Event(ts=float(obj["ts"]), src=obj["src"],
            type=obj["type"], data=obj["data"], seq=obj.get("seq"))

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
