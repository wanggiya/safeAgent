# safeAgent — ESP32-S3 + phone defensive security assistant

A **defensive-only** personal cybersecurity assistant: an ESP32-S3 N8R8 board plugged into your phone
(Android first, iPhone later) plus a multi-agent "brain" on the phone that

- **detects in real time**: nearby Wi-Fi attacks (deauth floods, evil-twin APs, beacon floods), later BLE trackers;
- **finds loopholes**: risky phone settings and apps (no screen lock, old patch level, USB debugging,
  sideloaded apps with dangerous permissions, user-added CA certificates, unexpected VPN/proxy);
- **protects**: DNS/VPN filtering and short, reversible blocks — only after a deterministic policy check,
  and with your approval (on screen, later by pressing the ESP32's button);
- **explains** in plain language using a cloud model when online, a local Qwen model when offline, or built-in templates.

> Status 2026-11-13: Kotlin policy/investigation core + Android **simulation** demo built (41 JVM tests).
> ESP32 firmware and phone↔ESP32 link are **untested on hardware**. No live protection yet.
> See docs/status/IMPLEMENTATION_STATUS.md.

## How the pieces fit
```
Air (Wi-Fi/BLE) → ESP32-S3 (passive sensor, later trusted button) ─USB-C/BLE→ Phone app
   Phone app: detectors (rules, always on) → agents (LLM investigate/explain) → policy gate → approval → action
   Models: cloud API ⇢ local Qwen ⇢ templates
```
The ESP32 cannot run Qwen or scan your phone for viruses; it is the radio "eyes" the phone doesn't have.
Details and honest limits: docs/ARCHITECTURE.md.

## Repo map
`android/` Kotlin app + core · `firmware/esp32s3/` sensor firmware · `protocol/` message schema + test fixtures ·
`tools/host/` Python desk tool · `lab/` your own test recordings · `ios/` later · `docs/` everything else.
Full map: docs/PROJECT_STRUCTURE.md.

## Start here
- Working with AI agents: give them **AGENTS.md** and one card from **docs/TASKS.md**.
- Timeline: docs/ROADMAP.md. Windows vs WSL: docs/DEV_ENVIRONMENT.md.

## Quick checks
```bash
# WSL: Python desk tool + shared fixtures
cd tools/host && python3 -m venv .venv-wsl && .venv-wsl/bin/pip install -e ".[dev]" && .venv-wsl/bin/pytest -q
.venv-wsl/bin/python -m cyberguard --simulate --no-llm
```
```powershell
# Windows: Kotlin core + simulation tests, Android demo
cd android; .\gradlew.bat :core:test :simulation:test :cloud:test
.\gradlew.bat -PwithAndroid=true :app:assembleDebug
```

Only test against networks and devices you own.
