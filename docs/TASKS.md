# Task cards (the work queue)

How to use: give an AI agent **one card at a time** with the prompt template at the bottom. Cards list
the files to read, the scope, what "done" means, and how to prove it. Status is updated here and in
`docs/status/IMPLEMENTATION_STATUS.md` by the agent finishing the task.

Status legend: `TODO` · `DOING` · `DONE` (verified) · `DONE-UNTESTED` (code exists, hardware/device
verification pending) · `BLOCKED(reason)`.

Order of the next few: **P0-1 → F1 → A1 → F2 → A2 → A3 …** (F-tasks need you at the board; A1 can run in parallel.)

---

## Phase 0
### P0-1 Verify demo APK on phone — `DONE` (simulation-demo acceptance; limits recorded)
Read: docs/status/PHONE_DEMO.md, docs/status/ANDROID_BUILD_REPORT.md.
Do: install APK, walkthrough; with phone connected run `gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest` on Windows.
Done when: results (pass/fail per step) recorded in IMPLEMENTATION_STATUS.md.
Verified 2026-11-13 on Samsung SM-A037U / Android 13: installation/launch, build/lint, all six UI
checks and two Room checks. Direct instrumentation passed the final non-debuggable performance
variant (`OK (6 tests)`, 21.031 s). No successful combined Gradle device run is claimed.
Actual app process restart retained 6 incidents, 3 actions and 47 audit rows. Connection soak:
30/30 probes over 300.05 seconds. Rotation/history and smoother responsiveness are USER-REPORTED.
Final three-launch median WaitTime: 1193 ms versus debug 3684 ms; small ordered diagnostic samples.
Reconnect evidence: first two cycles have independent post-reconnect probes, with cycle 2's initial
failure retained. User reported completing cycles 3-5, but the monitor captured zero transitions:
additional reconnect stress check INCONCLUSIVE. Final ADB echo and launch passed; Stay awake read 0.
No five-cycle reliability pass is claimed. Actual mid-run process interruption, precise active-run
physical rotation timing, controlled scrolling benchmarks and live sensor/protection remain UNVERIFIED.
No dependencies added, app data cleared, commit or push. Details and historical failures:
docs/status/P0_PHONE_VALIDATION.md and docs/status/P0_PHONE_PERFORMANCE.md.
### P0-2 Hardware facts — `TODO` (human)
Record in IMPLEMENTATION_STATUS.md: board vendor/marking, which port is native USB, BOOT/RST/user button
and LED GPIOs, phone model/Android version/RAM, whether phone powers the board via OTG.

---

## Phase 1 — ESP32 radio sensor
### F1 Flash and validate sensor stream — `DONE`
Read: firmware/esp32s3/README.md, docs/ESP32_PROTOCOL.md §A, protocol/event.schema.json.
Do: build/flash on Windows (PlatformIO); fix compile errors; run `tools/host` with `--serial COMx --log`;
write a small schema validator script in tools/host (`python -m cyberguard.validate FILE`, using `jsonschema` as a dev dependency).
Done when: 1 h log shows hello/heartbeat/rates/ap_seen; 100% schema-valid; seq gaps counted; free heap stable.
Constraints: passive only; ArduinoJson for all output.
Verified 2026-11-14 on ESP32-S3 N8R8 / COM5: fw 0.2.2 build/upload, 44 Windows host tests,
smoke and minimal command checks passed. Full-hour recording: 3605.376 s host / 3604.878 s sensor,
10459/10459 valid events, zero gaps/resets/clock regressions; all 355 post-warmup heap samples
296724 bytes. Capture and validator exited 0. First failed run and separate command-session gaps
remain documented. No claim of phone integration or universal reconnect reliability. No commit/push.
See docs/status/F1_SENSOR_VALIDATION.md for exact commands, pins, artifact hash and limitations.
### F2 Real recordings → fixtures, threshold tuning — `TODO` (needs F1)
Record ≥30 min in: home, a café/public place (receive-only), and fixed-channel mode on your AP's channel.
Redact SSIDs/BSSIDs, add to protocol/fixtures with expected.json entries (normally `[]` = no false alarms).
Done when: no false positives on real baselines; thresholds and rationale noted in docs/THREAT_MODEL.md.

### F3 BLE passive scan → `ble_seen` — `TODO` (needs F1)
NimBLE-Arduino passive scan; rate-limited events; schema already defines `ble_seen`. Measure how much
Wi-Fi sensing time is lost (radio coexistence). Add tracker-detection rule spec (same unknown device
following you across locations) to TASKS as A7 — do not implement yet.

### H1 Host tool polish — `TODO` (small, WSL-friendly)
Add `jsonschema` validation of fixtures to pytest; add `--stats` (events/s, seq gaps). Keep stdlib-only runtime.

---

## Phase 2 — Android
### A1 Port radio rules to Kotlin core with shared fixtures — `TODO` (can start now, no hardware)
Read: tools/host/cyberguard/{events,rules}.py, protocol/fixtures/*, android/core sources, docs/PROJECT_STRUCTURE.md.
Do: new package `dev.phonedefender.core.radio`: `SensorEvent` (strict NDJSON decoder, rejects like the
Python `from_json`), `Finding`, `DeauthFloodRule` (per-channel, window), `EvilTwinRule` (bounded memory),
`BeaconFloodRule` (cooldown), `RadioRules` runner. Pure Kotlin, no Android imports. Parse with
kotlinx-serialization-json `JsonElement` (already a core dependency, see SnapshotCodec.kt); never throw on bad input.
Tests: parametrized test that loads every `protocol/fixtures/*.ndjson` (path from a Gradle test system property
pointing at `../../protocol/fixtures`) and asserts `expected.json`; plus unit tests mirroring tools/host/tests.
Done when: `gradlew.bat :core:test :simulation:test` green on Windows (existing 41 tests + new ones); test count recorded.

### A2 USB-OTG sensor link — `TODO` (needs A1, F1)
`usb-serial-for-android`; device filter for ESP32-S3 native USB (VID 0x303A); permission flow; line reader
with max line length; bounded queue; foreground service type `connectedDevice`; reconnect; "sensor offline" state.
Sends `set_channel_mode fixed` with the phone's current AP channel when known, else hop.
Done when: on your phone, live events flow into RadioRules; unplug/replug 20× without crash (log it).

### A3 Radio findings UI + notifications — `TODO` (needs A2)
Findings list/detail; template explanations (port `TEMPLATES` from tools/host agents.py); notification
channel per severity; must label simulated vs live findings.

### A4 Posture Auditor v1 ("loophole" checks) — `TODO` (can start after A1)
Core: `PostureCheck` interface + pure logic over a `DeviceState` snapshot (testable on JVM).
App: `AndroidDeviceStateReader` collecting: screen lock set (KeyguardManager), OS version + security patch
level, developer options/USB debugging (Settings.Global), unknown-sources installers, apps with
Accessibility services enabled, device admin apps, user-installed CA certificates, active VPN/proxy,
current Wi-Fi security type, apps not installed from a store (installer package), apps holding high-risk
permission combos (SMS + accessibility, overlay + accessibility, etc.).
Each finding: severity, plain explanation, a "fix it" Settings deep link. Read-only — never changes settings.
Done when: JVM tests for every check; real run on your phone listed in IMPLEMENTATION_STATUS.md.

### A5 Persist sensor events/findings in Room — `TODO`
New entities + **migration 1→2 with migration test** (schema v1 is exported). Bounded retention.

### A6 Wire radio/posture findings into the investigation workflow — `TODO` (needs A3–A5)
Findings create `Observation`s; only notify/explain actions for radio findings (no enforcement exists for
them). Policy must reject any proposal type not enabled. Simulation label rules still apply.

---

## Phase 3 — Network Guard
N1 Forwarding/DNS-filter library evaluation (license, IPv6, UDP, maintenance) → write ADR.
N2 DNS-only VpnService with blocklist + allowlist, consent flow, "protection on/off" truthfully shown.
N3 Live `Enforcer` adapter for exact-destination temporary blocks; reconcile on restart.
N4 Owned test endpoint + client (lab/), independent verification of V02/V07/V09/V13.

## Phase 4 — Models
M1 `CloudProvider` (OpenAI-compatible + Anthropic) behind `ModelProvider`, key in Keystore, budgets, timeouts.
M2 `LanProvider` (Ollama/llama-server on PC) + reachability check.
M3 `LocalProvider`: llama.cpp JNI + small Qwen GGUF; benchmark latency/RAM/battery on your phone; ADR with numbers.
M4 `ModelRouter` (port of tools/host router + privacy mode + budget) and redaction tests (V11, V15).
M5 Explainer role for radio/posture findings; offline airplane-mode demo.

## Phase 5 — ESP32 companion
F4 BLE GATT transport (notify characteristic, seq/last framing, MTU chunking) + Android BLE client.
F5 Pairing + identity key (reviewed library, e.g. mbedTLS Ed25519/ECDSA; no homemade crypto).
F6 Button-gated approval of action digest; LED states; cancel on detach.
F7 Signed evidence receipts with hash chain; phone-side verification.

## Phase 6 — Validation
V1 Run VALIDATION_PLAN matrix; V2 three-configuration comparison; V3 release packaging + report.

## Phase 7 — iOS
I1 KMP feasibility spike for android/core (java.* usages: InetAddress, MessageDigest, UUID need expect/actual).
I2 SwiftUI shell + CoreBluetooth link. I3 DNS filter via NetworkExtension. I4 Local model (MLX or llama.cpp).

---

## Git maintenance
### G2 Publish consolidated main and require owner review — `DONE` (2026-11-13)
Read: AGENTS.md, docs/PROJECT_STRUCTURE.md, docs/status/IMPLEMENTATION_STATUS.md.
Scope: publish the already staged consolidation using the configured human identity; retain public
visibility; keep the owner as the only writer; add CODEOWNERS/contribution policy and enforce owner
review on main. No history rewrite or force push. The user explicitly authorized commit/push and
approved proceeding without WSL; Python tests are not rerun in this card.
Done when: Windows Kotlin checks and staged checks pass, remote main matches local HEAD, branch
protection requires code-owner approval and actual collaborator access is verified.
Verified: consolidation commit f8badca pushed to main; GitHub API confirms that commit, valid CODEOWNERS
with no errors, only @wanggiya as push/admin collaborator, and enforced code-owner review. The owner
retains administrator bypass. Windows Kotlin checks passed (8 tasks up-to-date); Python not rerun by
user agreement. See docs/status/IMPLEMENTATION_STATUS.md for real output and verification details.

### G1 Prepare Git attribution — `DONE` (2026-11-13)
Scope: verify existing author/committer identities and co-author trailers; disable Claude Code commit
attribution at project scope; document the human-only commit attribution rule. Preserve the existing
staged consolidation. Do not commit, push, or rewrite history.
Verified: existing five commits use the configured human identity, with no Claude/Anthropic co-author
trailers; settings JSON parses; staged diff whitespace checks pass. See docs/status/IMPLEMENTATION_STATUS.md.

## Prompt template for handing a card to an agent
```
You are working in the safeAgent repo. First read AGENTS.md, then docs/TASKS.md card <ID>
and every file the card lists under "Read". Work only on that card.
Before coding, reply with a short plan (files to touch, tests to add). Then implement.
Finish by: running the verification commands in the card and AGENTS.md, pasting their real output,
updating the card status in docs/TASKS.md and a dated entry in docs/status/IMPLEMENTATION_STATUS.md.
If something cannot be verified here (hardware, phone), mark it UNTESTED and say exactly what I must run.
```
