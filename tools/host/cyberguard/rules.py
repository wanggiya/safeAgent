"""Bounded offline radio detectors, mirrored by android/core/.../radio. Uptime is in ms."""
from __future__ import annotations
from collections import deque
import math
from .events import Event, Finding


def _int(value: object, default: int = 0) -> int:
    return value if type(value) is int and -(2 ** 63) <= value < 2 ** 63 else default


class RadioRule:
    event_type = ""
    def __init__(self):
        self._source = self._timestamp = None
    def reset(self):
        self._clear()
        self._source = self._timestamp = None
    def feed(self, event: Event) -> Finding | None:
        if event.type != self.event_type or not isinstance(event.data, dict): return None
        try:
            if type(event.ts) not in (int, float) or not math.isfinite(event.ts) or event.ts < 0: return None
        except OverflowError: return None
        if event.src not in ("esp32", "phone", "sim"): return None
        if ((self._source is not None and self._source != event.src) or
                self._timestamp is not None and event.ts < self._timestamp): self._clear()
        self._source, self._timestamp = event.src, event.ts
        return self._detect(event)


class DeauthFloodRule(RadioRule):
    event_type = "deauth_rate"
    def __init__(self, threshold_per_s: int = 10, sustain: int = 3, window_ms: float = 60_000):
        if not (0 < threshold_per_s < 2 ** 63 and 1 <= sustain <= 1024 and math.isfinite(window_ms) and window_ms >= 0):
            raise ValueError("invalid_rule_limits")
        super().__init__()
        self.threshold, self.sustain, self.window_ms = threshold_per_s, sustain, window_ms
        self.recent, self.last_sample = {}, {}
    def _clear(self):
        self.recent.clear(); self.last_sample.clear()
    def _detect(self, event):
        channel, rate = _int(event.data.get("ch")), _int(event.data.get("per_s"))
        if not 1 <= channel <= 196 or rate < 0: return None
        if self.last_sample.get(channel) == event.ts: return None
        self.last_sample[channel] = event.ts
        queue = self.recent.setdefault(channel, deque(maxlen=self.sustain))
        if rate < self.threshold:
            queue.clear(); return None
        queue.append((event.ts, rate))
        if len(queue) == self.sustain and event.ts - queue[0][0] <= self.window_ms:
            rates = [r for _, r in queue]
            queue.clear()
            return Finding("deauth_flood", "high", "Sustained Wi-Fi deauthentication flood nearby.",
                           {"rates": rates, "threshold": self.threshold, "channel": channel})
        return None


class EvilTwinRule(RadioRule):
    event_type = "ap_seen"
    OPEN = 0
    def __init__(self, max_ssids: int = 2048, max_aps_per_ssid: int = 32):
        if not (1 <= max_ssids <= 2048 and 1 <= max_aps_per_ssid <= 32): raise ValueError("invalid_rule_limits")
        super().__init__()
        self.seen, self.alerted = {}, set()
        self.max_ssids, self.max_aps_per_ssid = max_ssids, max_aps_per_ssid
    def _clear(self):
        self.seen.clear(); self.alerted.clear()
    def _detect(self, event):
        ssid, bssid, auth = event.data.get("ssid"), event.data.get("bssid"), event.data.get("auth")
        if not isinstance(ssid, str) or not 0 < len(ssid) <= 128 or not isinstance(bssid, str) or not 0 < len(bssid) <= 17:
            return None
        if type(auth) is not int or not -(2 ** 63) <= auth < 2 ** 63: return None
        if ssid not in self.seen and len(self.seen) >= self.max_ssids: return None
        aps = self.seen.setdefault(ssid, {})
        if bssid not in aps and len(aps) >= self.max_aps_per_ssid: return None
        aps[bssid] = auth
        if len(aps) > 1 and self.OPEN in aps.values() and len(set(aps.values())) > 1 and ssid not in self.alerted:
            self.alerted.add(ssid)
            return Finding("evil_twin", "high", "An open access point is copying the name of a secured network.",
                           {"ssid": ssid, "aps": dict(aps)})
        return None


class BeaconFloodRule(RadioRule):
    event_type = "beacon_rate"
    def __init__(self, threshold_per_s: int = 200, cooldown_ms: float = 60_000):
        if not (0 < threshold_per_s < 2 ** 63 and math.isfinite(cooldown_ms) and cooldown_ms >= 0):
            raise ValueError("invalid_rule_limits")
        super().__init__()
        self.threshold, self.cooldown_ms, self.last_alert = threshold_per_s, cooldown_ms, None
    def _clear(self): self.last_alert = None
    def _detect(self, event):
        rate = _int(event.data.get("per_s"))
        if rate < self.threshold: return None
        if self.last_alert is not None and (event.ts <= self.last_alert or event.ts - self.last_alert < self.cooldown_ms): return None
        self.last_alert = event.ts
        return Finding("beacon_flood", "medium", "Abnormally high number of Wi-Fi beacons (possible fake-AP flood).",
                       {"per_s": rate})


def default_rules():
    return [DeauthFloodRule(), EvilTwinRule(), BeaconFloodRule()]


class RadioRules:
    """One serialized stream per instance. Gaps reset detector evidence; duplicates are ignored."""
    def __init__(self, rules=None):
        self.rules = list(default_rules() if rules is None else rules)
        self._source = self._timestamp = self._sequence = None
    def reset(self):
        for rule in self.rules: rule.reset()
        self._source = self._timestamp = self._sequence = None
    def feed_line(self, line):
        event = Event.from_json(line)
        if event is None:
            self.reset()
            return []
        return self.feed(event)
    def feed(self, event):
        try:
            valid = (type(event.ts) in (int, float) and math.isfinite(event.ts) and event.ts >= 0 and
                     event.src in ("esp32", "phone", "sim") and isinstance(event.data, dict) and
                     (event.seq is None or type(event.seq) is int and 0 <= event.seq < 2 ** 63))
        except (TypeError, OverflowError):
            valid = False
        if not valid:
            self.reset()
            return []
        if ((self._source is not None and self._source != event.src) or
                self._timestamp is not None and event.ts < self._timestamp): self.reset()
        seq = event.seq
        if seq is not None and self._sequence is not None:
            if seq <= self._sequence: return []
            if seq - self._sequence > 1:
                for rule in self.rules: rule.reset()
        self._source, self._timestamp, self._sequence = event.src, event.ts, seq
        return [finding for rule in self.rules if (finding := rule.feed(event))]
