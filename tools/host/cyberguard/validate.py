"""Offline schema and continuity checks for local NDJSON recordings (dev extra required)."""
from __future__ import annotations

import argparse
from collections import Counter
import json
import math
from pathlib import Path
from typing import BinaryIO, Any
from .measurement import valid_measurement

MAX_LINE_BYTES = 8192
SCHEMA = Path(__file__).resolve().parents[3] / "protocol" / "event.schema.json"
HARDWARE_TYPES = {"hello", "heartbeat", "deauth_rate", "beacon_rate", "ap_seen"}


def reject_constant(value: str) -> None:
    raise ValueError("Non-finite JSON constant")


def validate_stream(stream: BinaryIO, schema: dict[str, Any], *, hardware: bool = False) -> dict[str, Any]:
    from jsonschema import Draft202012Validator

    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema)
    types: Counter[str] = Counter()
    lines = valid = invalid = gaps = resets = missing_seq = wrong_source = 0
    previous_seq = previous_ts = first_ts = last_ts = None
    time_regressions = 0
    heap_summary = None
    errors: list[dict[str, Any]] = []
    while raw := stream.readline(MAX_LINE_BYTES + 1):
        lines += 1
        reason = None
        if len(raw) > MAX_LINE_BYTES:
            while raw and not raw.endswith(b"\n"):
                raw = stream.readline(MAX_LINE_BYTES + 1)
            reason = "oversized_line"
        else:
            try:
                event = json.loads(raw.decode("utf-8"), parse_constant=reject_constant)
                if not validator.is_valid(event):
                    reason = "schema_violation"
                elif not valid_measurement(event["type"], event["data"]):
                    reason = "measurement_inconsistent"
                elif not math.isfinite(event["ts"]):
                    reason = "nonfinite_timestamp"
            except (UnicodeDecodeError, ValueError, RecursionError, OverflowError):
                reason = "invalid_utf8_or_json"
        if reason:
            invalid += 1
            if len(errors) < 20:
                errors.append({"line": lines, "reason": reason})  # Never echo untrusted field content.
            continue
        valid += 1
        types[event["type"]] += 1
        if event["src"] != "esp32":
            wrong_source += 1
        seq = event.get("seq")
        if type(seq) is not int or seq < 0:
            missing_seq += 1
        else:
            if previous_seq is not None:
                if seq <= previous_seq:
                    resets += 1
                else:
                    gaps += max(0, seq - previous_seq - 1)
            previous_seq = seq
        ts = event["ts"]
        if not math.isfinite(ts):
            time_regressions += 1
        else:
            if previous_ts is not None and ts < previous_ts:
                time_regressions += 1
            previous_ts = ts
            first_ts = ts if first_ts is None else first_ts
            last_ts = ts
            free = event["data"].get("heap")
            if (event["type"] == "heartbeat" and type(free) is int and free > 0
                    and ts - first_ts >= 60_000):
                if heap_summary is None:
                    heap_summary = dict(samples=0, first=free, last=free, minimum=free, maximum=free)
                heap_summary["samples"] += 1
                heap_summary["last"] = free
                heap_summary["minimum"] = min(heap_summary["minimum"], free)
                heap_summary["maximum"] = max(heap_summary["maximum"], free)
    duration = max(0, (last_ts - first_ts) / 1000) if first_ts is not None else 0
    if heap_summary is not None:
        heap_summary["drop"] = heap_summary["first"] - heap_summary["last"]
        heap_summary["span"] = heap_summary["maximum"] - heap_summary["minimum"]
    return dict(lines=lines, valid=valid, invalid=invalid, types=dict(sorted(types.items())),
                sequenceGaps=gaps, sequenceResetsOrDuplicates=resets, missingSequence=missing_seq,
                wrongHardwareSource=wrong_source, timeRegressions=time_regressions,
                sensorDurationSeconds=duration, steadyHeap=heap_summary, errors=errors,
                basicPass=valid > 0 and invalid == 0 and (not hardware or
                    gaps == resets == missing_seq == wrong_source == time_regressions == 0))


def acceptance(summary: dict[str, Any], *, hardware: bool, min_seconds: float) -> list[str]:
    failed = []
    if not summary["basicPass"]:
        failed.append("schema_or_continuity")
    if summary["sensorDurationSeconds"] < min_seconds:
        failed.append("duration")
    if hardware:
        if not HARDWARE_TYPES.issubset(summary["types"]):
            failed.append("missing_event_kinds")
        heap = summary["steadyHeap"]
        # F1 diagnostic gate: after 60 s warmup, <=4 KiB endpoint loss and <=8 KiB range.
        # This is a bounded soak criterion, not proof that no memory leak exists.
        if heap is None or heap["samples"] < 2 or heap["drop"] > 4096 or heap["span"] > 8192:
            failed.append("heap_stability")
    return failed


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("file", type=Path)
    parser.add_argument("--schema", type=Path, default=SCHEMA)
    parser.add_argument("--hardware", action="store_true", help="Require ESP32 source, continuity and F1 event kinds/heap")
    parser.add_argument("--min-seconds", type=float, default=0)
    parser.add_argument("--report", type=Path, help="Write aggregate JSON only; raw field values are never included")
    args = parser.parse_args()
    if not math.isfinite(args.min_seconds) or args.min_seconds < 0:
        parser.error("--min-seconds must be finite and nonnegative")
    try:
        schema = json.loads(args.schema.read_text(encoding="utf-8"))
        with args.file.open("rb") as source:
            summary = validate_stream(source, schema, hardware=args.hardware)
        summary["failedChecks"] = acceptance(summary, hardware=args.hardware, min_seconds=args.min_seconds)
        summary["passed"] = not summary["failedChecks"]
        output = json.dumps(summary, indent=2)
        if args.report:
            args.report.write_text(output + "\n", encoding="utf-8")
        print(output)
        return 0 if summary["passed"] else 1
    except (OSError, ValueError, ImportError) as exc:
        print(json.dumps({"passed": False, "error": type(exc).__name__}))
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
