# A1 radio core validation — 2026-11-14

Status: DONE for the pure Kotlin radio parser and detectors. Live Android USB input,
phone findings UI, notifications and radio enforcement are not implemented by this card.

## Changes

`android/core/.../radio` contains SensorEvent, Finding, DeauthFloodRule,
EvilTwinRule, BeaconFloodRule and RadioRules. It has no Android, USB, model or
enforcer dependency. Findings are data, not validated actions. Detection is offline.
The Python host mirrors the decoder and state rules; its orchestrator now resets
detector evidence when a malformed line is received.

The existing five fixture streams and expected.json are unchanged and pass in both
languages. protocol/decoder-cases.json adds 68 shared acceptance/rejection cases;
protocol/radio-rule-cases.json adds 14 shared event traces. Gradle declares these
files as test inputs so editing a vector invalidates cached test results.

The bounded receiver profile is a stricter subset of protocol v1, not a new wire
format: 8192 UTF-8 bytes, nesting depth 32, 1024 value nodes, strings/keys up to
1024 Unicode code points, SSIDs up to 128 and BLE names up to 64. Duplicate keys,
invalid UTF-8/surrogates, nonfinite numbers, wrongly typed fields and integer
overflow are rejected. Integer fields use integer JSON tokens within signed 64-bit
range. Firmware and event.schema.json did not change.

Deauth evidence stays per channel, requires distinct sample timestamps, and uses
an inclusive 60-second window. Beacon alerts use an inclusive 60-second cooldown.
Evil-twin state retains at most 2048 SSIDs and 32 BSSIDs per SSID; at capacity new
identities are ignored while retained identities can update. Evidence is copied
when a finding is produced. There is no TTL or eviction: an old observation can
remain until reset, and capacity limits can miss new observations.

RadioRules is single-consumer state for one connection. Invalid input, sequence
gaps, source changes and uptime rollback reset accumulated evidence. Duplicate or
older sequence numbers are ignored. Missing sequence numbers cannot establish
continuity. The future USB adapter must call reset on disconnect/reconnect and feed
raw bytes to the strict decoder. The legacy Python serial CLI still decodes with
replacement before parsing; byte-level rejection is verified at the decoder API,
not claimed for that legacy serial path.

## Actual verification

Windows, from android:

```text
.\gradlew.bat :core:test :simulation:test --console=plain --no-daemon
BUILD SUCCESSFUL in 34s
8 actionable tasks: 7 executed, 1 up-to-date
```

JUnit XML: 138 tests, zero failures/errors/skips (104 core, 34 simulation).
This includes the existing 41 tests and 97 radio tests. Checks include all shared
fixtures/vectors, bounded state, immutable evidence snapshots, malformed UTF-8,
seeded malformed input, clock/source/sequence transitions and explicit reset.

Windows, from tools/host:

```text
.venv-win/Scripts/python.exe -m pytest -q
136 passed in 0.53s
```

WSL, from tools/host:

```text
.venv-wsl/bin/pytest -q
136 passed in 1.87s
```

The broken project-local WSL virtual environment was repaired using pip 24.3.1
bootstrapped from the installed Windows Python wheel; no WSL system packages were
installed. No runtime dependency was added to the project.

## Remaining validation

These are deterministic synthetic/replay checks, not attack confirmation or field
false-positive measurements. Multi-AP networks may legitimately have mixed security;
channel hopping can miss bursts; unauthenticated sensor data can be forged. F2 still
needs redacted real baseline recordings and threshold assessment. A2 still needs
actual phone-to-board USB, power, permission and 20-cycle reconnect testing. A3
still needs live findings UI. Neither device was required or tested for A1.

No commit or push is part of this card.
