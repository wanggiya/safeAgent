"""Bounded protocol-v1 receiver profile, mirrored by core.radio.SensorEvent (stdlib only)."""
import json
import math
import re
from .measurement import valid_measurement

MAX_LINE_BYTES = 8192
LONG_MIN, LONG_MAX = -(2 ** 63), 2 ** 63 - 1
TYPES = {"hello", "heartbeat", "ap_seen", "deauth_rate", "beacon_rate", "ble_seen", "ack", "error"}
MAC = re.compile(r"[0-9a-f]{2}(:[0-9a-f]{2}){5}")


def _object(pairs):
    result = {}
    for key, value in pairs:
        if key in result: raise ValueError("duplicate_key")
        result[key] = value
    return result


def _reject_constant(value):
    raise ValueError("nonfinite_number")


def _bounded(value):
    nodes = 0
    def visit(item):
        nonlocal nodes
        nodes += 1
        if nodes > 1024: return False
        if isinstance(item, dict):
            return all(len(k) <= 1024 and not any(0xD800 <= ord(c) <= 0xDFFF for c in k) and visit(v)
                       for k, v in item.items())
        if isinstance(item, list): return all(visit(v) for v in item)
        if isinstance(item, str):
            return len(item) <= 1024 and not any(0xD800 <= ord(c) <= 0xDFFF for c in item)
        return item is None or type(item) is bool or math.isfinite(item)
    return visit(value)


def decode_event(line: str | bytes) -> dict | None:
    try:
        if isinstance(line, bytes):
            if len(line) > MAX_LINE_BYTES: return None
            line = line.decode("utf-8", errors="strict")
        if not isinstance(line, str) or len(line) > MAX_LINE_BYTES or len(line.encode("utf-8")) > MAX_LINE_BYTES:
            return None
        depth = 0
        quoted = escaped = False
        for char in line:
            if quoted:
                if escaped: escaped = False
                elif char == "\\": escaped = True
                elif char == '"': quoted = False
            elif char == '"': quoted = True
            elif char in "{[":
                depth += 1
                if depth > 32: return None
            elif char in "}]": depth -= 1
        obj = json.loads(line, object_pairs_hook=_object, parse_constant=_reject_constant)
        if not isinstance(obj, dict) or not _bounded(obj) or type(obj.get("v")) is not int or obj["v"] != 1:
            return None
        ts = obj.get("ts")
        if type(ts) not in (int, float) or not math.isfinite(ts) or ts < 0: return None
        if obj.get("src") not in ("esp32", "phone", "sim") or obj.get("type") not in TYPES: return None
        def integer(value): return type(value) is int and LONG_MIN <= value <= LONG_MAX
        if "seq" in obj and (not integer(obj["seq"]) or obj["seq"] < 0): return None
        data = obj.get("data")
        if not isinstance(data, dict): return None
        def int_field(key): return integer(data.get(key))
        def channel(): return int_field("ch") and 1 <= data["ch"] <= 196
        kind = obj["type"]
        if kind == "hello" and not {"fw", "board"} <= data.keys(): return None
        if kind == "ap_seen" and not (
            isinstance(data.get("ssid"), str) and len(data["ssid"]) <= 128 and
            isinstance(data.get("bssid"), str) and MAC.fullmatch(data["bssid"]) and
            int_field("auth") and channel() and int_field("rssi")): return None
        if kind in ("deauth_rate", "beacon_rate") and not (int_field("per_s") and data["per_s"] >= 0 and channel()): return None
        if kind == "ble_seen" and not (
            isinstance(data.get("addr"), str) and int_field("rssi") and
            ("name" not in data or isinstance(data["name"], str) and len(data["name"]) <= 64) and
            ("mfg_id" not in data or int_field("mfg_id")) and
            ("svc" not in data or isinstance(data["svc"], list) and len(data["svc"]) <= 16 and
             all(isinstance(v, str) for v in data["svc"]))): return None
        return obj if valid_measurement(kind, data) else None
    except (ValueError, TypeError, OverflowError, RecursionError):
        return None
