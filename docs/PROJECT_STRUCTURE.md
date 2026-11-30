# Project structure

M5 adds pure core/models/ExplanationSession.kt (one UI-owned task, generation-guarded
results) and app/models/ExplanationActivity.kt shared by radio/posture finding links.
Templates render before any optional model request. Navigation passes only bounded
case identity and enums plus history/quality flags; no raw evidence or labels.
CloudSetup/CloudSetupActivity store trusted HTTPS profile metadata and encrypted
Keystore credentials; setup itself never tests/sends. AppExplanations shares the
M4 controls and per-profile router/cache. INTERNET permission now supports explicit
consented calls. No actual provider configured/tested by development. Debug-only
instrumentation injection is not exposed through intents or the release runtime.
Phone upgrade defers actual-device validation; source/build checks are not UI proof.

M4 adds pure core/models/ModelPrivacy.kt (closed enum projection, controls and
durable ledger port) and ModelRouter.kt (provider routing, strict untrusted text
decoder and bounded process-local cache). app/models/PreferenceModelLedger.kt
stores only consent/counters/UTC high-water day/local case hashes; AppModelControls
is the shared process singleton. ModelPrivacyActivity shows consent and budget,
linked from the test lab. No provider is instantiated or given finding data yet.
M5 must reuse the shared controls instance, present templates immediately and
connect optional explanations separately from deterministic detection/actions.

M1 adds the JVM/Android-compatible cloud module (depends on core, never the reverse):
CloudProvider implements ModelProvider for EXPLAINER only; UrlConnectionTransport
owns bounded HTTP I/O. JVM tests use an internal numeric-loopback override; public
configuration requires HTTPS. app/models/KeystoreCloudKeys encrypts credentials
with an Android Keystore AES-GCM wrapping key. No provider is wired into the app,
no INTERNET permission is added, and existing findings/templates remain local.
M4 owns consent/redaction/durable budgets/router; M5 owns optional explanation UI.
No external library dependency added; cloud reuses existing pinned Kotlin,
coroutines,serialization and JUnit versions. Java/platform networking replaces an SDK.

X2 adds app/actions (plain action cards,local preference/daily-suggestion adapter,
static guidance copy) and core/actions/GuidedRecheck.kt (pure outcome assessment).
PostureActivity owns the user-started Settings/return lifecycle through its ViewModel;
radio details use the same catalog-backed card. No model or network adapter added.

X1 adds pure core/actions/ActionCatalog.kt:closed finding/target types,action metadata,
levels and template keys. PolicyEngine.recommend/evaluateCatalog return descriptive
catalog results,not ValidatedAction. App UI/storage/model integration remains X2/M.

N1 is documentation only:NETWORK_GUARD_PLAN.md/ADR-21 define planned core/network
pure DNS policy/state,app/network VPN/engine adapters and simulation fakes. These
packages are not implemented yet;no dependency or runtime structure changed.

A6 adds core/FindingInvestigation.kt (finding adapters and atomic explanation audit),
app/investigation/FindingWorkflow.kt (bounded process queue) and InvestigationsActivity.
Radio groups and phone-check REVIEW/UNKNOWN results submit numeric/enum metadata.
Observation destinations are nullable for non-network sources; PolicyEngine excludes
those sources from network-block authorization. Existing Room workflow tables are reused.
Radio detail screens now use the same core radioIncidentId helper as the adapter
to open exactly one saved investigation. The destination Activity validates the
link and reads history only; absent/invalid links never fall back to another case.

A5 adds core/radio/RadioHistory.kt (numeric codec, retention policy and storage port),
storage/RoomRadioHistory.kt (independent Room table and migration 1 to 2), and
app/findings/RadioHistoryWriter.kt (bounded background saves). The findings Activity
shows historical records separately from current observations. Core stays Android-free.
See status/A5_HISTORY_2026-11-18.md.

A3 work: core/radio/RadioObservation.kt holds numeric summaries,templates and
bounded grouping; app/findings owns in-memory StateFlow,notification SDK/permission
and list/detail Activity. No core Android import,model SDK or Room migration.
Verification: docs/status/A3_FINDINGS_2026-11-17.md.

A2 v7 adds app/sensor/QueuedSensorReader.kt and fake-transport Android lifecycle
tests. Native handles stay in app; no core Android imports,new modules or
dependencies. See status/A2_QUEUED_READ_2026-11-17.md.

F1-M additions: firmware/esp32s3/include/measurement.h (platform-independent
measurement logic), test/native/measurement_test.cpp (offline C++ verification),
core/radio/SensorMeasurement.kt and tools/host/cyberguard/measurement.py (matching
contract validation). Existing modules and dependency directions are unchanged.
Status: software and partial hardware verified; phone measured profile observed
but malformed rows/gaps persist. See docs/status/F1_PHONE_MEASUREMENT_2026-11-17.md.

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
│   │                             (implemented: radio/, posture/; planned: model/ — no Android imports)
│   ├── simulation/            ← fake provider/clock/enforcer, scenario runner, CLI demo
│   ├── storage/               ← Room adapter (Android library)
│   ├── app/                   ← Compose UI, ViewModels, USB sensor service, posture screen; planned: VPN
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


A2 software update (2026-11-14): `android/app/.../sensor/` implements Android USB
permission, CDC transport, foreground lifetime and aggregate live status UI.
`core.radio.SensorLineFramer` supplies bounded byte framing without Android imports.
The adapter has partial user-supplied live evidence; full hardware acceptance remains pending; see
status/A2_USB_VALIDATION.md. VPN/posture/model adapters remain planned.

A2 v4 adds pure core SensorTelemetry and numeric-only evidence projection. The
Android SensorReportStore keeps one bounded private diagnostic file, not raw events
or the planned A5 Room event archive. See status/A2_BATCHED_PHONE_VALIDATION.md.

A4 (2026-11-15): core/posture contains pure DeviceState/check logic; app/posture
contains Android metadata collection, ViewModel, non-exported Activity and fixed
Settings navigation. Inventory stays in memory; copied summary excludes app names.
This is independent of ESP32/USB and has no enforcement or model handle.
Scope and actual tests: status/A4_PHONE_POSTURE_VALIDATION.md.

A2 v6 (2026-11-16): core/radio/SensorStreamQuality.kt defines byte/frame accounting,
per-connection data quality and content-free syntax metadata. app/sensor collects
and displays it, retaining bounded closed-session summaries in the existing private
report. No module/dependency/schema change. See status/A2_STREAM_QUALITY_2026-11-16.md.
