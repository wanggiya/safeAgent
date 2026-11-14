# Project structure

```text
safeAgent/
├── AGENTS.md                  ← rules for every AI coding agent (read first)
├── CLAUDE.md                  ← points Claude Code at AGENTS.md
├── README.md                  ← human overview + quick start
│
├── docs/
│   ├── README.md              ← doc index / reading order
│   ├── PROJECT_STRUCTURE.md   ← this file
│   ├── ROADMAP.md             ← phases, timeline, gates
│   ├── TASKS.md               ← task cards to hand to agents (the work queue)
│   ├── ARCHITECTURE.md        ← components, agents, model routing, transports
│   ├── CORE_WORKFLOW_DESIGN.md← detailed Kotlin policy/investigation state machine (M1 design)
│   ├── AGENT_AND_LEARNING_SPEC.md ← agent roles, tool contracts, learning lifecycle
│   ├── THREAT_MODEL.md        ← what we defend against, and what we can't
│   ├── PRIVACY_AND_ETHICS.md
│   ├── ESP32_PROTOCOL.md      ← sensor stream (v1) + companion protocol (Phase 5)
│   ├── VALIDATION_PLAN.md     ← test matrix V01..V24, metrics, release gates
│   ├── DEV_ENVIRONMENT.md     ← Windows 11 vs WSL2 split
│   ├── DECISIONS.md           ← ADRs + sources + open questions
│   ├── status/                ← living reports: IMPLEMENTATION_STATUS, build report, phone demo
│   └── archive/               ← original planning pack + imported zip docs (read-only history)
│
├── protocol/                  ← SINGLE SOURCE OF TRUTH for ESP32 ↔ phone messages
│   ├── event.schema.json
│   └── fixtures/              ← *.ndjson replay streams + expected.json (shared by Python & Kotlin tests)
│
├── firmware/
│   └── esp32s3/               ← PlatformIO/Arduino firmware for ESP32-S3 N8R8 (F1 verified on one board)
│
├── android/                   ← Gradle multi-project (Kotlin)
│   ├── core/                  ← pure Kotlin/JVM: domain, PolicyEngine, Investigation, recovery, ports
│   │                             (planned packages: radio/, posture/, model/ — no Android imports)
│   ├── simulation/            ← fake provider/clock/enforcer, scenario runner, CLI demo
│   ├── storage/               ← Room adapter (Android library)
│   ├── app/                   ← Compose UI, ViewModels, (planned) services: sensor link, VPN, posture
│   └── gradle/                ← wrapper + version catalog
│
├── tools/
│   └── host/                  ← Python `cyberguard`: serial reader, recorder, replay, rule + LLM-router prototype
│
├── lab/                       ← owned-equipment testing: recordings/ and results/ (both git-ignored)
│
└── ios/                       ← Phase 7 placeholder (needs macOS + Xcode)
```

## Dependency rules
- `android/core` imports nothing from Android, Room, Compose, USB, or any model SDK. It is the logic
  that a future iOS app reuses (via Kotlin Multiplatform, ADR-09).
- `app` → `core`, `storage`, `simulation`. `storage`, `simulation` → `core`. Never the reverse.
- Planned Android adapters (in `app` or new modules when they grow): `sensorlink` (USB/BLE transport),
  `vpn` (Network Guard), `posture`, `models` (cloud/local/LAN providers). Each implements a `core` port.
- `firmware`, `android/core` and `tools/host` never redefine message formats; they follow `protocol/`.
- `tools/host` is developer tooling. Nothing on the phone depends on Python.

## Where does new code go?
| You are adding… | Put it in | Test it with |
|---|---|---|
| A new radio detection rule | `android/core/.../radio/` (+ mirror in `tools/host/cyberguard/rules.py`) | fixture in `protocol/fixtures/` + both test suites |
| A new sensor event type | `protocol/event.schema.json` first, then firmware, then parsers | schema-valid fixture |
| A posture ("loophole") check | `core/.../posture/` (pure logic) + Android reader in `app` | JVM test with fake `DeviceStateReader` |
| A model provider | `core` port `ModelProvider`; adapter in `app`/`models` | fake HTTP server / recorded responses |
| A new allowed action | `PolicyEngine` + `Policy` + THREAT_MODEL "permitted actions" | rejection tests first |
| UI | `android/app` | Compose UI test |
| Firmware feature | `firmware/esp32s3/src` | serial log on real board, recorded to `lab/recordings` |
