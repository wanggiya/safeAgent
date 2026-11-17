"""Additive v1 measured-window profile, mirrored by core SensorMeasurement."""
U32 = 2**32 - 1
DIAGNOSTIC_KEYS = ("rx_invalid", "rx_other_channel", "paused_ms", "discarded_windows",
                   "tx_oversize", "tx_backpressure", "tx_short_write", "channel_errors")


def valid_measurement(kind: str, data: dict) -> bool:
    def bounded(value, maximum=U32):
        return type(value) is int and 0 <= value <= maximum
    if kind in ("deauth_rate", "beacon_rate") and "measurement" in data:
        m = data["measurement"]
        if not isinstance(m, dict): return False
        duration, count = m.get("window_ms"), m.get("count")
        if not bounded(duration) or duration == 0 or not bounded(count): return False
        if data.get("per_s") != count * 1000 // duration: return False
        if kind == "deauth_rate":
            d, a = m.get("deauth_count"), m.get("disassoc_count")
            if not bounded(d) or not bounded(a) or d + a != count: return False
        elif "deauth_count" in m or "disassoc_count" in m: return False
    if kind == "heartbeat" and "diagnostics" in data:
        d = data["diagnostics"]
        if not isinstance(d, dict) or not all(
            bounded(d.get(key), 2**63 - 1 if key == "paused_ms" else U32)
            for key in DIAGNOSTIC_KEYS): return False
    return True
