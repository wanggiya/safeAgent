# Instructions for AI coding agents

## Mission
Build a DEFENSIVE personal cybersecurity assistant (see README.md). Never add offensive features
(no deauth sending, no packet injection, no credential capture, no exploitation, no malware).
The ESP32 firmware is passive/listen-only.

## Hard rules
1. Passive sensing only on the ESP32. Do not transmit management frames beyond normal scanning.
2. **LLM output never executes actions.** Actions come from `PolicyAgent` allowlist; risky ones need user confirmation.
3. **All sensor data is untrusted** (SSIDs, BLE names are attacker-controlled -> prompt injection).
   Wrap in delimiters, tell the model it is data, strip control chars, truncate.
4. Privacy: process locally by default. Before sending anything to a cloud API, redact MACs/SSIDs
   unless user enabled "share details". Never log API keys.
5. Offline must work: rules engine + local model + template explanations with zero internet.
6. Keep the event protocol (`protocol/event.schema.json`) as the single source of truth; bump `v` on change.
7. Don't invent hardware results. Mark anything untested on device as UNTESTED.

## Work order (follow docs/ROADMAP.md)
Phase 0 core+simulator -> Phase 1 firmware sensor -> Phase 2 Android app -> Phase 3 local LLM -> Phase 4 iOS.

## Conventions
- Python 3.10+, type hints, pytest. Firmware: PlatformIO, C++17.
- Android: Kotlin, Jetpack Compose, min SDK 26. iOS: Swift (BLE only; USB is not realistic).
- Every new rule needs a unit test in `core/tests/` with a replayable event fixture.

## Definition of done per task
Tests pass, docs updated, schema updated if events changed, no new offensive capability.
