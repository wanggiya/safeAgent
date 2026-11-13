# AGENTS.md — rules for every AI coding agent working in this repo

Applies to Claude Code, Codex, Cursor, Copilot, or any other agent. Humans: this is also the short version of the project.

## Mission
safeAgent is a **defensive-only** personal cybersecurity assistant: an ESP32-S3 N8R8 board plugged into
a phone (Android first, iPhone later) plus an on-phone multi-agent "brain" that detects attacks and
device weaknesses in real time, explains them, and takes only safe, validated, reversible actions.
Models: cloud API when online and allowed, local Qwen when offline, templates when no model is available.

## Read before working (in this order)
1. `docs/TASKS.md` — find your card; work on **one card only**.
2. `docs/PROJECT_STRUCTURE.md` — where code goes and dependency rules.
3. `docs/ARCHITECTURE.md` — agents, model routing, transports, honest limits.
4. Card-specific docs listed under "Read" on the card.
5. `docs/status/IMPLEMENTATION_STATUS.md` — what is actually verified today.

## Hard rules (a PR breaking any of these is rejected)
1. **Defensive only.** No deauth/beacon/frame transmission, packet injection, credential capture, exploitation,
   malware, or USB HID/input injection (ADR-08). The ESP32 is passive; its command set stays minimal.
2. **LLM output never executes anything.** Models return untrusted structured data. Only the deterministic
   `PolicyEngine` can turn a proposal into a `ValidatedAction`. Models get no shell, no file write, no network tool,
   no enforcer handle.
3. **All external data is untrusted** — SSIDs, BLE names, URLs, app labels, model output, sensor stream.
   Sanitize, bound sizes, wrap in `<data>` delimiters for prompts, and never build JSON/SQL/commands by string
   concatenation (firmware uses ArduinoJson).
4. **Offline must work.** Detection and alerts never wait on a network or model. Template explanations exist for every finding kind.
5. **Privacy:** local by default; redact MACs/SSIDs before any cloud call unless the user opted in; never log
   or commit API keys; lab recordings stay in git-ignored `lab/recordings/`.
6. **Protocol single source of truth:** `protocol/event.schema.json` + `protocol/fixtures/`. Change schema first,
   then firmware, `tools/host`, `android/core` in the same change. Every rule change keeps
   `protocol/fixtures/expected.json` passing in **both** Python and Kotlin.
7. **Honest status.** Never claim something works on hardware/phone unless you ran it there. Use
   `UNTESTED` / `UNVERIFIED` explicitly. No invented metrics. "Simulation" stays labelled in UI.
8. `android/core` stays pure Kotlin (no Android/Room/Compose/USB/model-SDK imports).
9. No irreversible device operations (eFuse burning, secure-boot enable, flash encryption) without an explicit human instruction.
10. Don't add dependencies without pinning a version and noting why in the PR/summary.

## How to verify (run what applies; paste real output in your summary)
| Area | Command | Where |
|---|---|---|
| Python host tool | `cd tools/host && .venv-wsl/bin/pytest -q` (create venv per tools/host/README.md) | WSL |
| Kotlin core + simulation | `cd android && gradlew.bat :core:test :simulation:test --console=plain` | **Windows** (from WSL: `cmd.exe /c "cd /d E:\wkspc\project\safeAgent\android && gradlew.bat :core:test :simulation:test --console=plain"`) |
| Android app build + lint | `gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug` | Windows |
| Device tests | `gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest` | Windows + phone |
| Firmware | `cd firmware/esp32s3 && pio run` (build), `pio run -t upload` (needs board) | Windows |
Never run `./gradlew` from WSL on this checkout (see docs/DEV_ENVIRONMENT.md).

## Definition of done for a card
- Code + tests in the right module; verification commands run with real output.
- `docs/TASKS.md` card status updated; dated entry in `docs/status/IMPLEMENTATION_STATUS.md` with what was
  verified vs. still UNTESTED and exact commands the human must run (hardware, phone).
- Docs touched by the change updated (schema, architecture, threat model, decisions/ADR for real choices).
- No new offensive capability; no secrets; no generated artifacts committed (APKs, `.pio`, venvs, recordings).

## Conventions
Kotlin 2.2 / JVM 17, coroutines, kotlinx.serialization, JUnit 5; Compose + Room in app/storage.
Python ≥3.10, type hints, pytest, stdlib-only runtime for tools/host. Firmware C++17, PlatformIO, ArduinoJson 7.
Commits: small, one card per branch/PR, imperative subject line. Don't commit unless the human asks.

## Git attribution
- Keep the configured human Git author and committer identity.
- Do not add Claude or other AI tools as commit authors, committers, or `Co-Authored-By` trailers.
- Claude Code commit attribution is disabled in `.claude/settings.json`.
- Do not rewrite existing history or push unless the human requests it.
