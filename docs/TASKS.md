# Task cards (the work queue)

How to use: give an AI agent **one card at a time** with the prompt template at the bottom. Cards list
the files to read, the scope, what "done" means, and how to prove it. Status is updated here and in
`docs/status/IMPLEMENTATION_STATUS.md` by the agent finishing the task.

Status legend: `TODO` · `DOING` · `DONE` (verified) · `DONE-UNTESTED` (code exists, hardware/device
verification pending) · `BLOCKED(reason)`.

Order of the next few: **P0-1 → F1 → A1 → F2 → A2 → A3 …** (F-tasks need you at the board; A1 can run in parallel.)
Current order (2026-11-18): **P0-2 → A2 → F2 → Phase-2 live gate (A3/A5/A6 LIVE) → X1 → X2 → M1 → M4 → M5 → M3-S**,
then N2-B/N2-C → N3 → N4. X1 and N2-A are pure Kotlin and may start before the Phase-2 field gates close.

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

### F1-M Correct passive measurement windows — `DOING` (partial hardware verified; phone stream acceptance failed)
Read: docs/status/A2_V6_RADIO_REVIEW_2026-11-16.md, docs/ESP32_PROTOCOL.md,
firmware/esp32s3/README.md, protocol/event.schema.json, core/radio and tools/host.
Scope: additive v1 measured-rate metadata, subtype counts, RX validation, channel
attribution, window/pause and TX-drop diagnostics; matching Python/Kotlin validation.
Keep legacy fixtures/thresholds and passive-only minimal commands. No flash in software phase.
Verify: native C++ receive/window tests, firmware build, both shared replay/decoder
suites, Android build/lint. Hardware is UNTESTED until one later batched flash/check.
Do not work on A2 acceptance, F2 tuning or A3 grouping in this card.
Verified: native C++ tests; fw 0.3.0 build SUCCESS (5.72 s), 258 JVM tests,
160 Python tests in Ubuntu, Android build/lint. No flash/app install. Exact results,
limits and later hardware commands: docs/status/F1_MEASUREMENT_2026-11-16.md.
Continuation: app/test APKs installed on Samsung; report/offline UI instrumentation
passed `OK (1 test)`, 7.791 s. Subsequent one flash to0.3.0 succeeded. Windows
steady probe passed212/212 rows,140 measured samples,zero gaps/invalid rows or
TX-drop/channel-error deltas; first failed capture retained, inter-probe reboot
cause UNVERIFIED. Phone measured stream still UNTESTED. Details:
docs/status/F1_MEASUREMENT_HARDWARE_2026-11-16.md.
2026-11-17 phone report:56m58.062s,9947 valid,6382 measured/0 legacy,
but2 PREFLIGHT JSON_SYNTAX rows (both225 bytes),6 missing positions. No queue/
framer discard or reported firmware TX errors. Quality DEGRADED; no clean pass.
No further blind soak/reflash. See docs/status/F1_PHONE_MEASUREMENT_2026-11-17.md.

### F3 BLE passive scan → `ble_seen` — `TODO` (needs F1)
NimBLE-Arduino passive scan; rate-limited events; schema already defines `ble_seen`. Measure how much
Wi-Fi sensing time is lost (radio coexistence). Add tracker-detection rule spec (same unknown device
following you across locations) to TASKS as A7 — do not implement yet.

### H1 Host tool polish — `TODO` (small, WSL-friendly)
Add `jsonschema` validation of fixtures to pytest; add `--stats` (events/s, seq gaps). Keep stdlib-only runtime.

---

## Phase 2 — Android
### A1 Port radio rules to Kotlin core with shared fixtures — `DONE` (2026-11-14; no hardware required)
Read: tools/host/cyberguard/{events,rules}.py, protocol/fixtures/*, android/core sources, docs/PROJECT_STRUCTURE.md.
Do: new package `dev.phonedefender.core.radio`: `SensorEvent` (strict NDJSON decoder, rejects like the
Python `from_json`), `Finding`, `DeauthFloodRule` (per-channel, window), `EvilTwinRule` (bounded memory),
`BeaconFloodRule` (cooldown), `RadioRules` runner. Pure Kotlin, no Android imports. Parse with
kotlinx-serialization-json `JsonElement` (already a core dependency, see SnapshotCodec.kt); never throw on bad input.
Tests: parametrized test that loads every `protocol/fixtures/*.ndjson` (path from a Gradle test system property
pointing at `../../protocol/fixtures`) and asserts `expected.json`; plus unit tests mirroring tools/host/tests.
Done when: `gradlew.bat :core:test :simulation:test` green on Windows (existing 41 tests + new ones); test count recorded.

Verified: 138 JVM tests (104 core, 34 simulation); 136 Python tests on Windows and WSL.
Shared fixtures, 68 decoder cases and 14 rule traces pass. See docs/status/A1_RADIO_VALIDATION.md.
Live USB/UI remain UNVERIFIED; no dependencies added, commit or push.

### A2 USB-OTG sensor link ? `DOING` (batched phone update; hardware acceptance pending)
Active 2026-11-17 scope: preserve measured report,offline fragmentation/preflight
and pinned-driver review,then queued-read experiment with fake lifecycle and phone
UI checks. No F1-M firmware edits,acceptance relaxation,reflash or blind soak.
Preserved later11636-event report; three synthetic probes added,261 JVM tests
passed (simulation up-to-date). No preflight/framer production defect reproduced;
timed USB reads/SDK buffering remain hypotheses. No runtime/firmware update.
Evidence,next bounded experiment: docs/status/A2_RECEIVE_INVESTIGATION_2026-11-17.md.
Queued-read continuation: v7 experiment uses queued requests with close-before-wait,
2s caller budget and process lease to prevent stalled-reader accumulation. Batched
phone lifecycle/report/UI tests and installation; no firmware change. Actual USB
still UNTESTED. See docs/status/A2_QUEUED_READ_2026-11-17.md.
v7 installed: build/lint passed,261 JVM XML tests retained (tasks up-to-date),
device `OK (17 tests)` in89.09s. Original USB wake0 restored/read back0. No board
use/flash; next action requires phone to ESP32 USB-OTG. No commit/push.
Subsequent v7 user USB sample:8m48.954s,1625 valid,0 rejected/gaps/interruptions,
1006 measured/0 legacy,250903 bytes accounted,framing balanced. Short reception
evidence only; native Stop/cancel/detach and intermittent fix UNVERIFIED. Next is
one Stop check with the cable unchanged. A2 remains DOING; no further blind soak.
User Stop report:2377 valid,0 rejected/gaps,1470 measured/0 legacy;closed summary
present,no shutdown timeout shown. Same run extended to12m59.100s. One reception/
cleanup observation,not reliability or reconnect acceptance. No more sensor tests
for this batch; next Windows/Git review. A2 remains DOING.
Read: docs/status/A2_USB_VALIDATION.md, docs/status/A2_BATCHED_PHONE_VALIDATION.md,
docs/ESP32_PROTOCOL.md, android/core/.../radio and android/app/.../sensor.
Scope: native USB CDC filter 303A:1001, permission flow, bounded framing/queue,
connectedDevice foreground service, reconnect/offline state, safe numeric diagnostics.
Request supported known AP channel or hopping; label mode requested until matching ack.
Done when: live events reach RadioRules on the phone and 20 physical reconnect outcomes
are recorded without crash. Offline simulations do not replace USB acceptance.

Software: strict shared parser/rules, diagnostic v4 installed; 175 JVM tests passed,
Android build/lint passed. Saved-report device tests: OK (3 tests), 0.31 s.
Full UI run: six existing checks passed; new copy feedback hit a UI-thread error,
fixed and targeted check passed: OK (1 test), 7.047 s. Expanded saved-clipboard
check passed: OK (1 test), 6.857 s. Actual process restart preserved saved report
(hash comparison PASS); keep-awake restored to 0. All seven UI checks passed across
separate runs, plus three file tests. No new dependencies or firmware flash.
V4 batches numeric trigger evidence, sequence diagnostics, mode ack and one bounded
private saved snapshot so one later hardware session can collect these together.

Hardware evidence: five historical recoveries plus three cumulative v2 recoveries
across builds, not a 20-cycle pass. Two v2 invalid rows remain unexplained. Latest
user-supplied v3 sample: 1400 events, zero rejected/interrupted, six DEAUTH_FLOOD
heuristic firings (not confirmed attacks). V4 user report (2026-11-15): 14084 rows, 6 JSON_SYNTAX rejections in
connection 1, 0 findings, hopping acknowledged, one intentional unplug/recovery.
Connection 2: 2626 samples with zero sequence anomalies. Nine recoveries across
builds, not full acceptance; syntax rejection root cause remains UNRESOLVED.
Offline escape/framing probes passed: 178 JVM tests, BUILD SUCCESSFUL in 1m 28s;
no production/device update or additional physical cycle. User requests minimizing cable swaps; keep board disconnected
through phone checks. Record historical outcomes separately; do not demand a new
physical cycle solely to test report controls.

2026-11-15 receive fix v5: selected-chunk loss under an independent receive timeout
reproduced offline; idle select helper preserves the chunk under the same schedule.
180 JVM tests, build/lint passed; v5 installed, report UI check OK (1 test),
7.205 s. Keep-awake restored/read 0; app reopened.
Later saved v4 report had two missing seq positions; neither these nor the six
syntax failures are proven caused by the race. Actual v5 USB remains UNTESTED.
Details: docs/status/A2_RECEIVE_RACE_2026-11-15.md.

Details, exact commands, previous failures and open limits: the two A2 validation
reports. No commit/push; do not mark DONE until hardware acceptance is complete.

2026-11-16 user-supplied long v5 report: 30351 valid events, 5 JSON_SYNTAX rows,
361 missing sequence positions, 220 DEAUTH_FLOOD heuristic firings, no interruptions.
No clean stream/attack/root-cause pass. Stay on A2 for loss/failure attribution and
explicit stream-quality reporting. Diagnostic v6 now implements per-connection
quality state, byte/framing accounting and content-free syntax metadata; hardware
attribution remains UNVERIFIED. See docs/status/A2_STREAM_QUALITY_2026-11-16.md.
v6 installed: 235 JVM tests, 136 Python tests, build/lint and nine real-phone UI
tests passed (84.309 s); USB stay-awake restored/read back 0. No firmware write.
No new blind soak requested. Evidence/limits: docs/status/A2_USB_VALIDATION.md.

2026-11-16 user-supplied v6 sample: 900.109 s, 2662 valid events, zero rejected
rows/sequence anomalies/interruptions; all 293014 serial-API bytes accounted for,
framing balanced. 47 DEAUTH_FLOOD triggers remain heuristics. Offline source review
and four shared synthetic traces document repeated triggers, hopping/window limits
and firmware measurement gaps without tuning thresholds. No production update or
firmware flash. See docs/status/A2_V6_RADIO_REVIEW_2026-11-16.md. A2 remains DOING.
Review verification: 239 JVM tests (zero failures/errors; simulation up-to-date),
140 Python tests passed. Measurement corrections remain proposed, not implemented.

### A3 Radio findings UI + notifications — `DONE-UNTESTED` (software/phone UI verified; live sensor alert pending)
Findings list/detail; template explanations (port `TEMPLATES` from tools/host agents.py); notification
channel per severity; must label simulated vs live findings.
Authorized scope: read-only bounded in-memory observations/explanations,grouping,
opt-in notification permission and phone tests. A2's short live evidence permits
development,not full reliability acceptance. A5 persistence/A6 agents excluded.
Implemented50-group list/detail,offline explanations,source/quality labels,60s
quiet grouping and30s global alert-candidate rate. Alerts default off; explicit
POST_NOTIFICATIONS opt-in.266 JVM tests and build/lint passed. Phone21-check run
had2 substring-assertion failures; corrected A3 UI rerun OK3 tests in8.845s.
Other19 passed including silent SIMULATION Android notification;21 distinct checks
passed across runs,not one clean21-run. Wake0,permission denied,alerts-off restored.
Real USB-triggered finding/alert and permission-dialog walkthrough UNTESTED.
Details: docs/status/A3_FINDINGS_2026-11-17.md. No firmware/schema/dependency change.

### A4 Posture Auditor v1 ("loophole" checks) — `DONE` (2026-11-15; Android v1 with explicit visibility limits) (can start after A1)
Core: `PostureCheck` interface + pure logic over a `DeviceState` snapshot (testable on JVM).
App: `AndroidDeviceStateReader` collecting: screen lock set (KeyguardManager), OS version + security patch
level, developer options/USB debugging (Settings.Global), unknown-sources installers, apps with
Accessibility services enabled, device admin apps, user-installed CA certificates, active VPN/proxy,
current Wi-Fi security type, apps not installed from a store (installer package), apps holding high-risk
permission combos (SMS + accessibility, overlay + accessibility, etc.).
Each finding: severity, plain explanation, a "fix it" Settings deep link. Read-only — never changes settings.
Done when: JVM tests for every check; real run on your phone listed in IMPLEMENTATION_STATUS.md.

Verified: 14 pure-core checks, Android reader and live read-only screen installed.
228 JVM tests (48 new posture cases), build/lint passed with the documented
single package-visibility lint exception (ADR-15). Samsung device UI OK (1 test)
14.096 s; main UI + real reader OK (9 tests), 86.133 s. Actual snapshot: API33,
reported patch 2024-05-01, 368 app records, partial inventory due permission limit.
No automatic changes/model/network calls, new dependencies, board use or data clear.
USB keep-awake restored/read 0. Scope/coverage/initial stalled UI attempt and remaining
UNVERIFIED platform limits: docs/status/A4_PHONE_POSTURE_VALIDATION.md.
No commit/push. A2 hardware acceptance remains a separate open card.

### A5 Persist sensor events/findings in Room — `DONE-UNTESTED` (2026-11-18; live USB finding persistence pending)
New entities + **migration 1→2 with migration test** (schema v1 is exported). Bounded retention.
Scope: persist grouped findings with numeric evidence,not raw event/packet archives
or identifiers. Preserve demo snapshot/timeline,cap500 LIVE/50 SIMULATION groups,
seven-day pruning on writes/history access. Show historical/source/quality labels,
pending/error saves; no restored live state or alert replay. A6/model work excluded.
Verified: Windows build/lint,270 JVM tests; Samsung31 device checks including
migration,retention,UI and external process restart. Existing433 audit rows retained;
snapshot differs only by normal startup epoch/revision/cooldown metadata. Original
wake0/notification denied restored. Live USB-triggered durable finding UNTESTED.
Details/commands: docs/status/A5_HISTORY_2026-11-18.md.

### A6 Wire radio/posture findings into the investigation workflow — `DONE-UNTESTED` (2026-11-18; LIVE radio case pending)
Findings create `Observation`s; only notify/explain actions for radio findings (no enforcement exists for
them). Policy must reject any proposal type not enabled. Simulation label rules still apply.
Implemented explanation-only template workflow with independent16-slot queue,
150LIVE/50SIMULATION admission and existing Room audit. Nullable destination and
explicit origin prevent radio/posture evidence from authorizing network blocks.
Verified278 JVM tests,Windows app build/lint,24 phone checks including real posture
cases and external restart. No model/enforcer handle or new dependency. Actual
ESP32-triggered LIVE radio case UNTESTED. A2/A3/A5 field gates remain open.
Details/commands: docs/status/A6_WORKFLOW_2026-11-18.md.
Software follow-up: current/saved radio detail links open only the exact saved
case; missing/invalid links never recreate work or show unrelated history.
Verified279 JVM tests,build/lint,and7 targeted phone checks(Time32.227).
Wake0 restored,no ESP32/model-agent work. LIVE radio gate unchanged.
Outcome diagnostics follow-up: saved/duplicate attempts separated from queue,
capacity,policy,timeout and storage failures;post-commit timeout never auto-replays.
App build/lint SUCCESS3m16s;12 phone checks pass(11+external restart1),counters
reset while saved audit survives. No core/schema/firmware/model change.

---

## Phase 3 — Plain-language actions + first agent (reordered 2026-11-18, ADR-22/23)
Execution order after Phase 2 gates: X1 → X2 → M1 → M4 → M5 → M3-S, with N2-A
allowed in parallel (pure Kotlin). N2-B/N2-C and N3/N4 follow in Phase 4.
Plan: docs/ACTIONS_AND_AGENT_PLAN.md.

### X0 Action tiers, protection path and agent-runtime plan — `DONE` (2026-11-18; documentation only)
Wrote ACTIONS_AND_AGENT_PLAN.md, ADR-22 (tiered actions for non-expert users),
ADR-23 (thin in-house agent layer, no framework), reordered ROADMAP/TASKS.
No code, dependency, phone or board change; no tests rerun (docs only).

### X1 Action catalog in core — `DONE` (2026-11-18;pure core foundation)
Read: ACTIONS_AND_AGENT_PLAN.md §3, DECISIONS.md ADR-22, core/PolicyEngine.kt,
core/Domain.kt, core/FindingInvestigation.kt, core/posture.
Scope: pure-Kotlin `ActionCatalog` (tier A/B/C/D, id, enabled-by-level, TTL bounds,
undo requirement, template text keys); map each radio/posture finding kind to at most
one recommended action; protection level Simple/Careful/Expert. Tier B entries stay
disabled until N3 exists. PolicyEngine rejects unknown/tier-D/disabled actions and
model-chosen targets. No Android imports, no model work.
Done when: JVM tests cover every finding kind → action mapping, every rejection,
level defaults; shared fixtures still pass in Python and Kotlin.
Verified:305 JVM tests(26 new catalog cases),160 Python tests in Ubuntu,Android
app build/lint. Catalog results are not execution capabilities;no app wiring.
Tier B remains disabled,Tier D forbidden,model selections/target overrides rejected,
SIMULATION read-only,current60s default unchanged. No phone/board/model work.
Details and GitHub preparation scope:status/X1_ACTION_CATALOG_2026-11-18.md.

### X2 Action cards UI + guided fix with re-check — `DONE` (2026-11-19;software/read-only phone walkthrough)
Read: X1 output, app/posture/PostureActivity.kt, app/findings, ADR-22.
Scope: one card per finding (what happened / why it matters / one button / Not now /
Learn more); tier-C guided flow opens the existing Settings intent, shows 1–3 steps,
re-runs the relevant posture check on return and shows Changed / Unchanged /
Could not verify (not proof of a fix); daily
reminder limit; one-time protection-level choice; Simulation labels unchanged.
Done when: app build/lint, device UI tests for card, guided return/re-check and
Not now; one real posture finding walked through on the phone; wording reviewed.
Verified309 JVM tests,app build/lint,20 distinct phone checks across runs. Real
debugging guide opened Settings and returned Unchanged without toggling it;
completed-result rotation/manual reopening/Not now passed after documented test
correction. Preferences/fallback checks pass. All actual changed-setting/OEM paths
remain UNTESTED;no automatic settings/model/network actions. Wake0 restored,no push.
Exact results/limits:status/X2_ACTION_CARDS_2026-11-19.md.

---

## Phase 4 — Network Guard (was Phase 3; order changed 2026-11-18)
### N1 Forwarding/DNS-filter evaluation — `DONE` (2026-11-18; research/design only)
Read: PROJECT_STRUCTURE.md,ARCHITECTURE.md,THREAT_MODEL.md,VALIDATION_PLAN.md,
DEV_ENVIRONMENT.md and current IMPLEMENTATION_STATUS.md.
Compare platform DNS-scoped VPN and forwarding libraries using current primary
sources;record licenses,IPv4/IPv6,TCP/UDP,maintenance evidence and adoption costs.
Write ADR and scoped N2/N3 implementation/validation plan. No dependencies,VPN
activation,phone setting changes or model/ESP32 work in N1. Hardware remains UNTESTED.
Done:platform plus5 upstream candidates compared with pinned revisions/license
inventory;ADR-21 selects DNS scope first and Hev2.20.0 as an unadopted engine-spike
candidate. All runtime/build/phone suitability UNTESTED. Exact sources,gates and
N2 sequence:NETWORK_GUARD_PLAN.md. Documentation checks only,no runtime tests rerun.
### N2 DNS-only VpnService — `TODO` (staged; no implementation in N1)
Read:NETWORK_GUARD_PLAN.md,DECISIONS.md ADR-21,THREAT_MODEL.md,VALIDATION_PLAN.md.
- N2-A:dependency-free pure rule/scope/lifecycle model and simulation;allowlist wins,
  exact normalized names,input/time/queue bounds,late callbacks and safe defaults.
  Done when Windows core/simulation tests prove behavior;no live routes or consent.
- N2-B:isolated pinned-engine source build,complete linked-license/ABI inventory,
  bounded local DNS adapter,TCP/UDP and IPv4/IPv6/readiness/stop/resource tests.
  No general-use filtering before this passes;revisit ADR if candidate fails.
- N2-C:user-started VPN consent/lifetime/UI,owned resolver/endpoint acceptance and
  API26/34/36 coverage. Limited DNS scope shown truthfully;no always-on or model
  actions. State remains off/degraded on unsupported configurations or failures.
Work on one N2 stage at a time;no IP temporary-block claim from DNS refusal.
N3 Live `Enforcer` adapter for exact-destination temporary blocks; reconcile on restart.
N4 Owned test endpoint + client (lab/), independent verification of V02/V07/V09/V13.

## Model cards (scheduled in Phase 3 since 2026-11-18; ADR-23 — thin in-house layer)
### M1 Cloud provider foundation — `DONE` (2026-11-19; synthetic foundation only)
Read: PROJECT_STRUCTURE.md, ARCHITECTURE.md section 6, ACTIONS_AND_AGENT_PLAN.md
section 4, ADR-23/24/25, CORE_WORKFLOW_DESIGN.md (existing port),
PRIVACY_AND_ETHICS.md and status/IMPLEMENTATION_STATUS.md.
`CloudProvider` (OpenAI-compatible + Anthropic) behind `ModelProvider`, encrypted
credentials using Android Keystore, bounded attempts/input/output/time,
JSON-schema explanation output only. No tools exposed to the model. Test with
synthetic data and a loopback fake server; no real provider call or API key.
First cloud role is EXPLAINER; existing simulated three-role workflow stays unchanged.
No live finding/UI integration or INTERNET permission before M4/M5 consent/redaction.
Per-instance attempt cap is a backstop; durable daily/incident budgets are M4.
Done: provider/transport failure tests, Android build/lint, Keystore tests with
synthetic credentials, documented unverified live-provider/TLS/OEM behavior.
Verified327 JVM checks (274core/35simulation/18cloud), build/lint/harness and
Samsung Android13 Keystore OK2(Time0.428). No real cloud/INTERNET permission,
ESP32 change or GitHub push. Report: status/M1_CLOUD_PROVIDER_2026-11-19.md.

### M4 Privacy, model routing and budgets — `DONE` (2026-11-20; fake providers only)
Read: PROJECT_STRUCTURE.md, ARCHITECTURE.md section 6, ACTIONS_AND_AGENT_PLAN.md
section 4, PRIVACY_AND_ETHICS.md, VALIDATION_PLAN.md V11/V15, ADR-23/26,
status/IMPLEMENTATION_STATUS.md and M1_CLOUD_PROVIDER_2026-11-19.md.
Implement pure ModelRouter/ModelControls, closed-data redaction, durable request
reservations, bounded per-kind explanation cache and visible daily cloud budget.
Consent defaults off; no raw identifiers/context fields sent. Failed calls count;
UTC high-water day and one reservation per case survive normal store reopen.
Cloud outage/denial -> optional injected on-device provider -> offline templates.
No local Qwen/LAN implementation, INTERNET permission, API key or real provider
request in this card. User schedules real API setup/testing after M5.
Done: privacy/budget/restart/cancellation tests, Android build/lint, phone store
and privacy-screen checks, honest report and local human Git checkpoint.
Verified342 JVM (289core/35simulation/18cloud), final Android build/lint, Samsung
phone OK12(Time118.682):2 ledger,1 privacy UI,9 demo regressions. Original model
preferences restored; USB wake0 restored/read back. Real process-kill/power-loss,
API/HTTPS and airplane-mode explanation UI UNTESTED. Report:
status/M4_MODEL_ROUTER_2026-11-20.md. Next separate card M5; real API after M5.

### M5 Optional finding Explainer UI — `DOING` (software checkpoint2026-11-30)
Read: PROJECT_STRUCTURE.md, ARCHITECTURE.md section6, ACTIONS_AND_AGENT_PLAN.md,
PRIVACY_AND_ETHICS.md, ADR-23/26/27, M1/M4 validation reports and IMPLEMENTATION_STATUS.md.
Radio detail/history and posture REVIEW/UNKNOWN open one template-first screen.
Only user tap requests generic enum-only explanation via shared M4 controls/router.
Untrusted text never selects an action/target. Preserve simulation/history/quality
labels; cancellation and rotation must not duplicate calls or publish stale text.
Personal HTTPS endpoint/model/key setup uses Keystore, saves without testing and
disables consent; no real key/API test until fake-provider phone checks pass.
Adds INTERNET permission for explicitly requested optional explanations only.
Done: JVM lifecycle/privacy regressions, Android build/lint/harness, phone fake
provider/lifecycle/navigation/Settings regression checks and offline/airplane demo.
User's phone is upgrading; user explicitly requested continuing without phone tests.
Device/airplane-mode and real API validation remain UNTESTED; do not close M5 yet.
Resume attempt: upgrade finished, but USB RSA approval unavailable despite host
restart/reconnect and user revoke/debug toggle. Existing computer key preserved.
User defers phone restart; stop phone attempts for now. Two added navigation
checks compile;10 prepared Android checks remain UNTESTED. M5 stays DOING.

M3-S Local Qwen benchmark spike (llama.cpp JNI, small GGUF) on the real phone: latency/RAM/battery/heat;
   ADR with numbers; adopt `LocalProvider` (M3) only if acceptable, otherwise templates/LAN stay offline path.
M2 `LanProvider` (Ollama/llama-server on PC) + reachability check — optional, after M5.
Investigator/Challenger/Planner roles: deferred until M5 is verified and shown insufficient.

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
### G3 Checkpoint accumulated verified work — `DONE` (local checkpoint 2026-11-17; no push)
Read: AGENTS.md, docs/PROJECT_STRUCTURE.md, docs/ARCHITECTURE.md,
docs/status/IMPLEMENTATION_STATUS.md and feature validation reports.
User requests continued work with Git checkpoints when needed. Scope: review
accumulated A1/A2/A4/F1-M changes, scan publication candidates for credentials and
generated/private artifacts, create focused local commits using configured human
identity, retain unresolved validation limits. No push/history rewrite in this card.
Keep schema/firmware/Python/Kotlin measurement contract in the same commit.
Done: reviewed path manifest,clean staged checks,local commits/identities checked,
final clean working tree or remaining files explained. Preserve existing source
and prior test evidence; no feature implementation/device operations in G3.
Reviewed89 candidate files in4 groups; heuristic credential scan0 matches and
generated/private samples confirmed ignored. Local branch checkpoint/phase2-2026-11-17:
5fc952b shared radio/measurement contract,776f8be pure posture,d01be83 Android
integration,then validation/phase-gate documentation commit. Configured human
identity retained,no AI trailers. Final staged/tree checks are part of this
checkpoint; no source tests rerun because runtime content unchanged. Main/remote
untouched. Scope/results: docs/status/GIT_CHECKPOINT_2026-11-17.md.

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
