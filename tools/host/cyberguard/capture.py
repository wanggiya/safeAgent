"""Finite, raw, local-only serial capture for F1; no model or network calls."""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
import time

RECORDINGS = Path(__file__).resolve().parents[3] / "lab" / "recordings"
MAX_BYTES = 64 * 1024 * 1024


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True)
    parser.add_argument("--seconds", required=True, type=float)
    parser.add_argument("--log", required=True, type=Path)
    parser.add_argument("--report", type=Path)
    parser.add_argument("--stop-file", type=Path, help="Stop gracefully if this local control file appears")
    args = parser.parse_args()
    if not math.isfinite(args.seconds) or not 0 < args.seconds <= 86_400:
        parser.error("--seconds must be in (0, 86400]")
    target = args.log.resolve()
    if not target.is_relative_to(RECORDINGS.resolve()):
        parser.error("raw captures must stay in the git-ignored lab/recordings directory")
    target.parent.mkdir(parents=True, exist_ok=True)
    total = lines = 0
    started = None
    summary: dict = {"passed": False, "requestedSeconds": args.seconds}
    try:
        import serial  # Optional serial extra; no new runtime dependency for replay/rules.

        # Exclusive file creation prevents accidentally overwriting an earlier hardware recording.
        with target.open("xb") as sink, serial.Serial(args.serial, 115200, timeout=0.5) as source:
            if hasattr(source, "set_buffer_size"):
                source.set_buffer_size(rx_size=65536, tx_size=4096)
            started = time.monotonic()
            next_progress = 0.0
            last_byte = b"\n"
            stopping_since = None
            # Minimal, deterministic command; an ack confirms that the USB link carries both ways.
            source.write(json.dumps({"cmd": "ping"}).encode("ascii") + b"\n")
            while True:
                elapsed = time.monotonic() - started
                interrupted = bool(args.stop_file and args.stop_file.exists())
                if elapsed >= args.seconds or interrupted:
                    if last_byte == b"\n":
                        if interrupted:
                            summary["error"] = "interrupted"
                        break
                    if stopping_since is None:
                        stopping_since = time.monotonic()
                    if time.monotonic() - stopping_since > 2:
                        raise ValueError("incomplete_final_line")
                chunk = source.read(min(1024, max(1, source.in_waiting)))
                if total + len(chunk) > MAX_BYTES:
                    raise ValueError("capture_size_limit")
                if chunk:
                    sink.write(chunk)
                    total += len(chunk)
                    lines += chunk.count(b"\n")
                    last_byte = chunk[-1:]
                if elapsed >= next_progress:
                    sink.flush()
                    print(json.dumps(dict(elapsedSeconds=round(elapsed, 1), bytes=total, lines=lines)), flush=True)
                    next_progress = elapsed + 30
            sink.flush()
            summary["passed"] = total > 0 and "error" not in summary
    except KeyboardInterrupt:
        summary["error"] = "interrupted"
    except Exception as exc:
        # Never echo sensor content, port identities or unrelated OS error context.
        summary["error"] = type(exc).__name__
    summary.update(durationSeconds=round(time.monotonic() - started, 3) if started else 0,
                   bytes=total, lines=lines)
    if args.report:
        args.report.write_text(json.dumps(summary, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(summary), flush=True)
    return 0 if summary["passed"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
