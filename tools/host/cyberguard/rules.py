"""Deterministic, offline detection rules. No LLM here.

This Python copy is the DESK-TEST reference used with real ESP32 hardware on a PC.
The canonical phone implementation will live in android/core (Kotlin). Both must pass the
shared fixtures in protocol/fixtures/expected.json. Event `ts` is sender uptime in ms.
"""
from __future__ import annotations
from collections import deque
from .events import Event, Finding


def _int(v: object, default: int = 0) -> int:
    """Sensor data is untrusted: never let a malformed number crash the pipeline."""
    try:
        return int(v)  # type: ignore[arg-type]
    except (TypeError, ValueError):
        return default


class DeauthFloodRule:
    """Alert when `sustain` consecutive samples *on the same channel* are >= threshold
    within `window_ms`. Per-channel tracking matters: the sensor hops channels, so a flood
    on one channel is only sampled once per hop cycle (~13 s)."""

    def __init__(self, threshold_per_s: int = 10, sustain: int = 3, window_ms: int = 60_000):
        self.threshold, self.sustain, self.window_ms = threshold_per_s, sustain, window_ms
        self.recent: dict[int, deque[tuple[float, int]]] = {}

    def feed(self, e: Event) -> Finding | None:
        if e.type != "deauth_rate":
            return None
        ch = _int(e.data.get("ch"))
        rate = _int(e.data.get("per_s"))
        q = self.recent.setdefault(ch, deque(maxlen=self.sustain))
        if rate < self.threshold:
            q.clear()
            return None
        q.append((e.ts, rate))
        if len(q) == self.sustain and q[-1][0] - q[0][0] <= self.window_ms:
            rates = [r for _, r in q]
            q.clear()
            return Finding("deauth_flood", "high",
                           "Sustained Wi-Fi deauthentication flood nearby.",
                           {"rates": rates, "threshold": self.threshold, "channel": ch})
        return None


class EvilTwinRule:
    """An open AP using the same SSID as a secured one (classic evil-twin / captive-portal phishing)."""
    OPEN = 0

    def __init__(self, max_ssids: int = 2048):
        self.seen: dict[str, dict[str, int]] = {}   # ssid -> {bssid: auth}
        self.alerted: set[str] = set()
        self.max_ssids = max_ssids                  # bound memory against beacon floods

    def feed(self, e: Event) -> Finding | None:
        if e.type != "ap_seen":
            return None
        ssid, bssid, auth = e.data.get("ssid", ""), e.data.get("bssid", ""), e.data.get("auth", -1)
        if not isinstance(ssid, str) or not ssid or not bssid:
            return None
        if ssid not in self.seen and len(self.seen) >= self.max_ssids:
            return None
        aps = self.seen.setdefault(ssid, {})
        aps[bssid] = auth
        auths = set(aps.values())
        if len(aps) > 1 and self.OPEN in auths and len(auths) > 1 and ssid not in self.alerted:
            self.alerted.add(ssid)
            return Finding("evil_twin", "high",
                           "An open access point is copying the name of a secured network.",
                           {"ssid": ssid, "aps": dict(aps)})
        return None


class BeaconFloodRule:
    def __init__(self, threshold_per_s: int = 200, cooldown_ms: int = 60_000):
        self.threshold, self.cooldown_ms = threshold_per_s, cooldown_ms
        self.last_alert: float | None = None

    def feed(self, e: Event) -> Finding | None:
        if e.type != "beacon_rate" or _int(e.data.get("per_s")) < self.threshold:
            return None
        if self.last_alert is not None and e.ts - self.last_alert < self.cooldown_ms:
            return None
        self.last_alert = e.ts
        return Finding("beacon_flood", "medium",
                       "Abnormally high number of Wi-Fi beacons (possible fake-AP flood).",
                       {"per_s": e.data.get("per_s")})


def default_rules():
    return [DeauthFloodRule(), EvilTwinRule(), BeaconFloodRule()]
