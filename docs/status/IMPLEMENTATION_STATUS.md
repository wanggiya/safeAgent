# Implementation status

## 2026-11-30 M5 resume: USB approval unresolved; restart deferred

User reports phone upgrade finished. ADB remains unauthorized/offline; Windows
server restarted, offline transport refreshed, user tried revoke/debug toggle/
reconnect. Existing key metadata/auth log confirm key loads/public-key request
sent; private key untouched. No device shell/install/tests; agent did not write
phone settings/app data. Root cause UNPROVEN. User chose restart later; stop phone
attempts until ready. No security feature disabled or ADB key regenerated.
Added2 fake-provider navigation UI checks for radio example/posture debugging
review -> template without a model request. Total10 new device checks prepared,
still UNTESTED. Windows harness/lint SUCCESS33s,then final SUCCESS34s, each107tasks
7executed/100up-to-date;
core/provider unchanged, previous347 JVM result not rerun. Exact resumption and
limitations: status/M5_EXPLAINER_SOFTWARE_2026-11-30.md. No real API or GitHub push;
M5 remains DOING. Prior hardware records/photos remain separate uncommitted work.

## 2026-11-30 M5 software checkpoint; phone validation deferred

Shared template-first ExplanationActivity linked from radio/history and posture
REVIEW/UNKNOWN. Explicit Explain with AI only, source/mode/history/quality labels,
plain untrusted text separated from actions/evidence. Pure one-job session has
generation guards and cancellation/rebind handling. No automatic request/replay.
API setup uses explicit HTTPS endpoint/model, M1 encrypted key storage, password
entry/FLAG_SECURE/no Bundle key; save makes no call and revokes consent. Profile
revisions and locked credential binding prevent stale endpoint/new-key mixing.
Shared M4 budgets/privacy/router remain mandatory; normal INTERNET permission now
supports this explicit path. No actual profile/key/provider request configured.

347 JVM checks(294core/35simulation/18cloud),0failures/errors/skips. First full
build/lint/harness SUCCESS4m2s,131tasks44executed/87up-to-date;follow-up
SUCCESS3m29s,131tasks13executed/118up-to-date. Five new core lifecycle checks.
Final Android packaging/lint/harness SUCCESS2m23s,125tasks16executed/109up-to-date.
Eight new Android tests prepared, not run. User's phone became unavailable during
an upgrade; user explicitly requested no phone tests for now. No install/wake/
connectivity/preference changes or ESP32 use. Real device/airplane-mode/navigation/
Keystore/setup UI and API validation UNTESTED; M5 remains DOING. No real API until
fake-provider phone acceptance passes. Final packaging result and exact resume
commands: status/M5_EXPLAINER_SOFTWARE_2026-11-30.md. No GitHub push.

## 2026-11-20 M4 privacy, model routing and budgets complete

Added pure enum-only prompt projection, default-off controls, durable atomic
request ledger and ModelRouter. Private Android preferences hold only consent,
revision,limit/counters/UTC high-water day/local case hashes. Default10/day,
user0..100; one reservation per case/mode survives normal reopen/days, failures
count,2048 lifetime claim cap fails closed. Clock rollback cannot reset budget.
Cloud -> optional injected on-device provider -> templates, no reachability probe.
Strict one-field output, bounded64/24h memory cache, source/consent separation,
active cloud cancellation/revision checks. No model action authority or new SDK.
New AI privacy & budget screen linked from test lab; explicitly no API connected.
No INTERNET permission, real key/provider request, Qwen/LAN implementation or
finding-screen model wiring. User schedules real API setup/test after M5.

JVM final BUILD SUCCESSFUL1m27s,12tasks8executed/4up-to-date;342 checks
(289core/35simulation/18cloud),0failures/errors/skips,15new M4 core checks.
Android initial build/lint/harness SUCCESS1m41s,125tasks36executed/89up-to-date;
final packaging/lint SUCCESS1m2s,125tasks21executed/104up-to-date. Phone SM-A037U:
Time118.682,OK12(2ledger,1privacy UI,9demo regressions). Reopened store retains
reservations; corrupted state fails closed without reset. Consent/budget persist
Activity recreation. Original model preferences restored. Original USB wake0
temporarily2 for tests,restored/read back0;demo reopened. No app-data clear.
Actual process-kill/power-loss, real API/Android HTTPS and airplane-mode Explainer
UI remain UNTESTED. No firmware/Python/storage-module rerun(unchanged),ESP32 use,
protection guarantee or GitHub push. Local human Git checkpoint. Full commands
and limitations: status/M4_MODEL_ROUTER_2026-11-20.md. M5 next separate card;
earlier Phase2 radio field gates remain open.

## 2026-11-19 M1 dormant cloud foundation complete

Added separate cloud JVM/Android-compatible module implementing ModelProvider for
EXPLAINER only, OpenAI-compatible/Anthropic schema requests, bounded HTTPS I/O,
safe failures, cancellation and atomic per-instance attempt cap. Untrusted strict
explanation JSON only, no tools/actions. app/models encrypts personal credentials
with an Android Keystore AES-GCM wrapping key. No app caller, INTERNET permission,
real key/remote request, UI/firmware/protocol change or GitHub push. M4 owns consent,
redaction,durable budget/router/cache before M5 optional explanation UI.

Windows final BUILD SUCCESSFUL1m26s,131tasks16executed/115up-to-date;327JVM
(274core/35simulation/18cloud),0failures/errors/skips. Build/lint/test APKs pass.
Initial socket timeout check failed NETWORK instead of TIMEOUT; targeted rerun
reproduced; worker cancellation handling fixed and full reruns pass. Synthetic
fake-server checks cover both dialects, invalid/hostile responses, concurrency,
socket timeout/cancellation and size limits; live provider/TLS remains UNTESTED.
Phone SM-A037U Android13 synthetic Keystore checks:Time0.428,OK2;encrypted
roundtrip/reopen/removal/fresh ciphertext/AAD/corruption;original ciphertext
preferences restored. No cable change or screen/wake-setting change. Android
HTTP on-device and OEM key invalidation/reinstall UNTESTED. No Python/storage/
firmware rerun(unchanged),no UI/performance claim. Local human Git checkpoint.
Details/exact commands: status/M1_CLOUD_PROVIDER_2026-11-19.md. Earlier field gates
remain open; this foundation does not activate an AI agent on the phone yet.

## 2026-11-19 X2 action cards and guided Settings review complete

Added app/actions plain what/why/primary/Not now/Learn more cards,inline persisted
detail level and source-separated bounded enum/date dismissal keys. Guided slots
limited per UTC day;manual reopening explicit. Radio SIMULATION remains read-only;
incomplete evidence/history/source labels preserved. LIVE posture REVIEW uses the
X1 gate before guidance/opening fixed Settings intents;fallback/unavailable states.
Fresh relevant-check result on return:Changed/Unchanged/Could not verify,not proof
of a fix. Pending guide not persisted across process death;tokens reject late
results and completed awaiting flag cleared. No settings write/model/network action.

Windows full build/lint/harness SUCCESS3m19s,127tasks39executed/88up-to-date;
309JVM(274core/35simulation),0 failures/errors/skips. Phone Samsung Android13:
prefs/fallback OK5(Time0.388);UI OK15(Time145.738),including real debugging review
with ADB_ENABLED1 unchanged. An ADB direct private-Activity launch was denied;
instrumentation used app context instead,without changing export/permissions.
Lifecycle review then fixed awaiting/token handling;build/lint SUCCESS1m47s,
123tasks17executed/106up-to-date. Extended guided test failed1(Time24.321) because
daily suppression correctly hid its expected defer button after rotation. Test
corrected to explicitly Show recommendation,then Not now. Harness/lint SUCCESS49s,
105tasks7executed/98up-to-date;final guided OK1(Time22.464).20 distinct phone checks
passed across runs,not a single final20-run. Failure evidence retained in ignored
artifacts/x2. Original wake0 restored/read back,notification denied,MainActivity
reopened;test preferences restored. No app data clear,dependency/schema/firmware
change,ESP32 use or GitHub push. Python/storage/firmware not rerun(unchanged).

X2 DONE for software and read-only actual-phone walkthrough;changed-setting and
other OEM paths UNTESTED. No non-expert usability/performance claim. Prior live
radio gates remain open. Exact commands and limitations:X2_ACTION_CARDS_2026-11-19.md.

## 2026-11-18 X1 pure action catalog complete;GitHub publication prepared

core/actions adds8 metadata-only entries,closed finding/target types,default
Simple/Careful/Expert levels,template keys and bounded TTL/Undo metadata. Separate
PolicyEngine recommendation gate rejects all12 defined failure categories;
MODEL selections and all supplied target strings cannot select an action.
All radio kinds explain;LIVE posture REVIEW maps to existing SettingsTarget/check;
UNKNOWN/SIMULATION REVIEW explain;PASS/OBSERVED have no primary action. No actual
navigation,notification or device operation. Tier B hard-disabled,Tier D forbidden;
original60s policy default and existing network simulation stay unchanged.

Windows JVM suite BUILD SUCCESSFUL1m43s,8tasks7executed/1up-to-date;305tests
(270core/35simulation),0 failures/errors/skips.26 new catalog tests. Ubuntu Python
suite160passed2.88s;shared fixtures unchanged and green in both languages. Windows
app build/lint BUILD SUCCESSFUL2m14s,96tasks23executed/73up-to-date. No dependency,
schema,detector,firmware,app UI or model changes;no phone install/device test.
X2 UI and live-radio acceptance remain UNTESTED/open.

Read-only remote check:origin/main f54c51e;no feature branch published. X1 branch
includes11 earlier local checkpoint commits;pre-X1 outgoing history reviewed200
blobs/128paths with heuristic credential/generated checks0 matches and no AI
trailers. Explicit candidate review/local human checkpoint and post-commit push
dry-run are part of publication preparation,not an actual GitHub push. Main and
access controls unchanged. Exact commands,scope and limits:X1_ACTION_CATALOG_2026-11-18.md.

## 2026-11-18 X0 action tiers and agent-runtime plan (documentation only)

Owner discussion recorded as ACTIONS_AND_AGENT_PLAN.md, ADR-22 (tiered action catalog
for non-expert users: automatic / one-tap temporary with Undo / guided with re-check /
never) and ADR-23 (thin in-house agent layer on existing core ports; no agent framework;
Explainer-only first). Roadmap reordered: Phase 3 is now actions + first agent, Phase 4
Network Guard; later phases shift about one week. New cards X1, X2, M3-S; M-cards
re-scoped. Nothing implemented: no code, dependency, phone, board or network change and
no tests rerun. All action, model and Android-limit statements remain plans/UNTESTED.

## 2026-11-18 N1 Network Guard evaluation complete (documentation only)

Compared Android platform DNS scope and5 upstream candidates using primary docs,
pinned source/license files and public GitHub metadata. ADR-21 selects DNS scope
before full forwarding;HevSocks5Tunnel2.20.0 is the preferred unadopted engine-spike
candidate,not a validated dependency. Pin75dbc1e9ace6c70d3d1b94df7c283efe1de7effc;
4 gitlink root licenses inventoried,complete linked-file clearance still pending.
Outline SDK runner-up;Intra,Firestack,NetGuard compared. Maintenance dates are
observations,not security/compatibility guarantees. Sources checked Nov18 local /
Nov19 UTC. N2 staged:pure policy/state simulation,engine spike,consented phone
prototype. DNS refusal is not N3 exact-destination enforcement.

No code/dependency/manifest/phone/network setting changes,no ADB/board use,no
upstream code execution and no application tests rerun. All engine build,protocol,
performance and phone behavior remain UNTESTED/UNVERIFIED. Phase2 field gates
remain open;no deployed model agents. One public metadata read was sandbox-blocked
(WinError10013);approved read-only retry succeeded. Ignored artifacts/n1 retains
metadata/review scripts,not publication content.

Documentation verification:local Markdown targets exist,code fences balanced,
candidate/source gitlink SHAs match fetched metadata,docs-only scope and
git diff --check clean. Local human Git checkpoint,no push. Decision,tradeoffs,
sources,remaining risks and exact N2/N3 validation plan:NETWORK_GUARD_PLAN.md.

## 2026-11-18 A6 software follow-up: outcome/failure diagnostics

Queue state/UI distinguish confirmed saves,duplicates,policy rejection,case cap,
overflow,timeout and storage exceptions. All finished attempts trigger history
refresh,including timeout after commit. Counters are process-local,not receipts;
timeout can be ambiguous and never triggers automatic replay. No core policy,
schema,dependency,firmware or model change. LIVE radio acceptance remains UNTESTED.

Windows app build/lint/harness SUCCESS3m16s,123tasks16executed/107up-to-date.
After interrupted turn,no active test found;both APK install-r commands succeeded,
no data clear. Samsung Android13 selected instrumentation OK11(Time35.225),
including4 isolated fault-injection checks and7 UI/link regressions. External
force-stop/start then restart OK1(Time1.589):all counters reset,saved audit retained,
no resubmission.12 distinct phone checks pass. Original wake0 restored/read back,
notification denied,app reopened. Previous279 JVM result not rerun for app-only
change;storage/Python/firmware unchanged and not rerun. No ESP32 connection or
model agents. Local Git checkpoint,no push. Exact commands:A6_WORKFLOW_2026-11-18.md.

## 2026-11-18 A6 software follow-up: exact radio investigation navigation

Current and saved radio details now open the matching durable investigation using
the existing epoch/group/source hash. Core identity helper preserves stored IDs;
destination validates the fixed-format ID and filters to that case. Missing/invalid
links show unavailable without fallback or resubmission. Existing all-cases view
remains available. No schema,dependency,policy permission,detector,firmware or model
change. Original A6 LIVE radio acceptance remains UNTESTED.

Windows build/lint SUCCESS3m45s,127tasks36executed/91up-to-date;279 JVM tests
(244core/35simulation),0failures/errors. App/test install-r succeeded,no data clear.
Samsung Android13 targeted instrumentation Time32.227,OK7tests:current/saved detail
navigation,missing/malformed links and recreation,no work creation,unfiltered view.
Original wake0 restored/read back;notification denied;MainActivity reopened.
No cable change,ESP32 or model-agent work. Local Git checkpoint,no push.
Exact command and earlier evidence:A6_WORKFLOW_2026-11-18.md.

## 2026-11-18 A6 explanation workflow verified; LIVE radio integration pending

New radio groups and posture REVIEW/UNKNOWN results reach bounded16-slot queue,
FindingInvestigation and PolicyEngine explain-only gate. Five template/audit steps
commit atomically to existing workflow tables as CLOSED_NO_ACTION. No LLM/model,
enforcer,settings handle or new dependency. Observation destination nullable with
explicit NETWORK/RADIO/POSTURE origin; old JSON defaults NETWORK. Network-block
policy rejects non-network origins even with forged evidence kind. Caps150LIVE/
50SIMULATION;pending loss/storage/queue/capacity failures visible. Saved history
does not replay work. First-trigger evidence immutable;later radio updates remain A5.

Windows build/lint/test SUCCESS5m1s(156tasks50/106);final SUCCESS3m20s(156tasks36/120).
278 JVM tests(243core/35simulation),0 failures/errors. Phone Samsung Android13:
app OK17(Time126.567),storage OK6(Time4.557),external force-stop/cold launch then
restart OK1(Time1.536).24 distinct phone checks pass. Private DB integrity ok;
11 saved cases(4SIMradio,1SIMposture,6LIVEposture),all zero model calls/no action/
no destination. Actual posture scan reached saved workflow. No data clear.

First install failed with absent ADB/Windows phone;server restart insufficient;
user reconnect restored access,all3APKs installed. Wake0 restored/read back;
notification permission stayed denied;MainActivity reopened. No board/flash or
Python/firmware rerun(unchanged). Local Git checkpoint authorized,no push.
A6 DONE-UNTESTED for actual ESP32 LIVE radio case. A2 reliability/A3/A5 field gates
remain open;Phase2 incomplete. Exact commands/limits:A6_WORKFLOW_2026-11-18.md.

## 2026-11-18 A5 durable numeric history verified; live USB persistence pending

Added pure core history port/4096-byte codec, independent Room radio_history table,
migration1->2,64-request background writer and historical/source-filtered UI. Caps
500 LIVE/50 SIMULATION,seven-day prune on write/access. No raw event archive,
identifiers,model/enforcement,wire/detector/firmware changes. Test-only room-testing
uses existing pinned2.8.4. No destructive migration or app data clear.

Windows full build/lint SUCCESS7m2s,159 tasks158 executed/1 up-to-date;270 JVM tests
(236core/34simulation),0 failures/errors. Samsung Android13 direct instrumentation:
storage OK6(Time4.935),app OK23(Time104.302),separate restart seed OK1(Time0.459),
external force-stop/cold launch,restart verify OK1(Time0.266).31 device checks pass.
Saved synthetic group survives new process with counts/degraded quality/source;
no restored current group or running sensor. All APKs installed without data clear.

Actual v1->v2 database integrity ok.433 audit rows exactly unchanged; full snapshot
hash initially differed. Inspection/normalization confirms only normal startup
revision706->707,epoch and cooldown epoch changes. Isolated migration test preserves
exact fixture JSON/revision/audit. Backups/logs remain ignored. Temporary settings
restored/read back:wake0,POST_NOTIFICATIONS granted=false;MainActivity reopened.

A5 DONE-UNTESTED for live USB-triggered durable finding; no board needed this turn.
A2 reliability/F1-M/A6 remain open. Local Git checkpoint authorized; no push.
Exact commands,limits and manual live acceptance:A5_HISTORY_2026-11-18.md.

## 2026-11-17 A3 software/phone UI complete; live radio alert pending

Implemented core numeric observations/static explanations/50-group log;Android
list/detail,SIM preview,sticky degraded evidence and opt-in per-severity alerts.
Grouping60s quiet boundary/global30s candidate budget preserve counts,not incident
identity. Raw summaries/identifiers not displayed. POST_NOTIFICATIONS requested
only on user Enable;alerts default off. No A5/A6,LLM,enforcement,firmware/protocol/
rule/dependency changes. A2 reliability remains open.

Windows full JVM/app/lint/test build SUCCESS6m38s,127 tasks43/84;XML266 tests
(232 core/34 simulation),0 failures/errors. Final app/harness build/lint SUCCESS
1m28s,123 tasks17/106. Final test wait rebuild SUCCESS49s,105 tasks7/98.
First install failed offline before settings changed;software reconnect then user
debugging approval restored ADB. Both APKs installed. Old2377-event report preserved.

Samsung SM-A037U Android13:21-check run Time98.15,2 failures in new UI substring
assertions,19 passed including silent SIMULATION SDK delivery. Expected UI text
was present. Corrected assertions only,test APK/lint SUCCESS30s (105 tasks7/98),
reinstalled and A3 UI rerun Time8.845,OK3 tests.21 distinct checks passed across
runs,not one clean21-run. Test899 cancelled;alerts preferencefalse,notification
permission denied and USB wake0 restored/read back;MainActivity reopened.
No data clear/board use/flash. Python/firmware not rerun because unchanged.
git diff --check passed. Exact commands/failure history:A3_FINDINGS_2026-11-17.md.

A3 DONE-UNTESTED for actual live USB-triggered finding/alert and permission-dialog
walkthrough. Local checkpoint on its own feature branch using human identity;
no push. Phone can remain on Windows for next card;no extra sensor soak requested.

## 2026-11-17 G3 local Git checkpoint (DONE; not pushed)

User requested Git actions at appropriate checkpoints. Reviewed accumulated work
and created local branch checkpoint/phase2-2026-11-17 from main f54c51e. Source
commits:5fc952b shared radio/measurement contract (44 files),776f8be pure Kotlin
posture (2),d01be83 Android integration (19). Fourth commit records validation and
phase gates (24 documentation files). Main and remote are unchanged; no push,
merge,history rewrite or repository permission change.

89 candidate text files reviewed; heuristic credential patterns0 matches,not a
proof of secret absence. git check-ignore confirms raw lab recordings/results,
phone reports,APK/build output and .pio excluded. Explicit reviewed path/hash
manifest used; pre-existing index was empty. Per-group staged paths/checks and
human author/committer verified; no AI Co-Authored-By. J Qi identity preserved.
No custom standard hooks/core.hooksPath found. Local audit artifacts remain ignored.

No runtime implementation changed during G3; earlier261 JVM/160 Python/native
firmware/Android build/lint and17 phone-check results retain their exact dated
scope,not newly rerun. Intermediate commits not individually built. Phase2 is
incomplete: A2 reliability/intermittent cause/reconnect gates,A3/A5/A6 and live LLM
providers remain open; failures and short user reception/Stop evidence retained.
Documentation roadmap/historical design status clarified. See
GIT_CHECKPOINT_2026-11-17.md. Final Git status/range checks are recorded in local
audit and completion response; documentation commit cannot include its own hash.

## 2026-11-17 A2 v7 user Stop report (short reception/cleanup observed)

User report after Stop:2377 valid events,1470 measured/0 legacy,0 rejected/gaps/
interruptions/findings. One connection closed;no shutdown timeout/restart-blocked
transition. First valid338222680 to closed339001780 ms spans12m59.100s. Stop marker
to closed snapshot17ms is timestamp ordering,not independently measured native
cancel latency.367782 serial-API bytes accounted;2377 balanced framed rows,no
queue/framer/closing discard or pending. Last firmware error/drop/channel counters0.
One real short reception-and-stop observation; not a second independent run,
reconnect/reliability/root-cause pass. A2 remains DOING. No further sensor soak/
cycle requested in this batch. Next phone-to-Windows/Git review; no flash.
No code/device operation/tests rerun/commit/push in this report-recording turn.
Details: A2_QUEUED_READ_2026-11-17.md.

## 2026-11-17 A2 v7 user field sample (clean short reception; Stop pending)

User-supplied report:8m48.954s from first valid app timestamp,1625 valid events,
0 rejected/findings/sequence anomalies/interruptions.1006 measured/0 legacy.
250903 serial-API bytes read/enqueued/delivered;1625 framed rows,balanced,no queue/
framer discards. Last firmware error/TX/channel counters0;pauses23239 ms,discarded
partial windows18. Hopping acknowledged,quality NO_ANOMALIES_OBSERVED. Real queued
reception observed in this sample; earlier intermittent root cause/fix still
UNVERIFIED. Hardware Stop/detach/cancel not yet observed; one in-place Stop check
is next,no extra cable cycle/soak. A2 remains DOING. No code/device change,tests
rerun,flash,commit or push. Details: A2_QUEUED_READ_2026-11-17.md.

## 2026-11-17 A2 v7 queued-read experiment installed (real USB UNTESTED)

Batched coding/build/device checks with phone remaining on Windows,ESP32 disconnected.
App-only QueuedSensorReader uses pinned USB3.9.0 read(timeout0),copy-on-return and
existing bounded channel. Close precedes one shared2s completion wait; process
lease blocks replacement workers until native read/close finish. Existing select
idle/deadline,framer/strict decoder/thresholds unchanged. Report v7 labels queued
strategy experimental. No claim old field root cause is fixed; A2 remains DOING.

Pre-install report preserved to ignored artifacts/a2/pre-v7-20261117-132138.txt;
11636 valid,2 rejected,6 missing positions,one final disconnect. Both app and
matching test APK installs returned Success. No data clear or firmware operation.
Windows android:
`gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
`BUILD SUCCESSFUL in 1m 43s`;127 tasks,20 executed/107 up-to-date. XML261 JVM tests,
zero failures/errors;core/simulation tasks up-to-date. Final test-source timestamp
13:19:10 precedes test APK13:19:45. No stale test APK claimed.

Samsung SM-A037U / Android13 direct instrumentation:
`adb shell am instrument -w -r -e class dev.phonedefender.app.sensor.QueuedSensorReaderTest,dev.phonedefender.app.sensor.SensorReportStoreTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`:
`Time: 89.09`, `OK (17 tests)` (5 fake-transport lifecycle,3 saved-file,9 UI).
Fake transport is SIMULATION,not proof of native USB cancellation or delivery.
USB wake restored to original0,read back0;MainActivity reopened. git diff --check
passed. Python/firmware not rerun because unchanged. No schema/dependency/permission/
firmware/LLM changes,commit or push. Next required connection change: phone to ESP32
USB-OTG for short functional report; no reflash. Details,limitations and steps:
A2_QUEUED_READ_2026-11-17.md.

## 2026-11-17 A2 offline measured receive investigation

Preserved later phone snapshot before any modification:
artifacts/a2/phone-measurement-2026-11-17-124010.txt (ignored).11636 valid,2 same
syntax failures,6 missing positions,0 findings;7426 measured/0 legacy;1819890
serial-API bytes accounted and11638 balanced framed rows. One final disconnect
recorded,not an extra successful recovery. Phone on Windows,board disconnected.

Added3 synthetic Kotlin tests: every split boundary of225-byte measured rows,
escaped/Unicode/chunk/CRLF cases, and explicit upstream corruption+row omissions
demonstrating that field-shaped rejections/gaps can coexist with balanced phone
counters. No actual parser/transport root cause reproduced. First speculative
same-offset splice generator found no matching case and failed; replaced with an
explicit labelled corruption model, not a field defect claim.

Pinned USB3.9.0 source review: nonzero timeout uses bulkTransfer with documented
short-timeout loss caveats; our500ms conditions differ. Firmware HWCDC internals
also lie below application counters. Both are hypotheses,not attribution. A blind
switch to timeout0 would conflict with current join-before-close teardown; any
future queued-read experiment requires close/cancellation lifecycle tests first.

Windows android command:
`gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" :core:test :simulation:test --console=plain --no-daemon`:
`BUILD SUCCESSFUL in 18s`;8 actionable tasks:2 executed,6 up-to-date.
JUnit XML261 tests (227 core/34 simulation),zero failures/errors;simulation up-to-date.
Initial generator run failed1/227 core tests before correction; not hidden.
No runtime/schema/rule/firmware/dependency changes,phone install/restart,wake
setting change,flash,commit or push. Python/Android build/lint/device tests not
rerun for Kotlin test/docs-only work; previous verification retains its dated scope.
git diff --check passed. A2 DOING; F1-M stream acceptance unresolved. Details and
pinned source link: A2_RECEIVE_INVESTIGATION_2026-11-17.md.

## 2026-11-17 F1-M phone measurement evidence (partial, acceptance failed)

User report spans56m58.062s:9947 valid rows,6382 measured/0 legacy,2 JSON_SYNTAX
PREFLIGHT failures (both225 bytes,objectBalance1/unclosedString),6 missing seq
positions. One connection/no interruptions or clock rollbacks. All1554231
serial-API bytes accounted;9949 framed rows=9947 valid+2 rejected,no queue/framer
discard. Last firmware heartbeat TX/RX/channel error counters0; pauses155452 ms,
discarded partial windows115. These counters do not establish upstream delivery.
Zero findings is not protection/attack-absence evidence. F1-M DOING, no clean
acceptance; root cause unresolved. No code/device change/tests/commit/push in this
report turn. Preserve phone report on next Windows connection; no new blind soak
or reflash. Details: F1_PHONE_MEASUREMENT_2026-11-17.md. Earlier dated entries below
retain their historical verification scope.

Updated 2026-11-16. Plan: ../ROADMAP.md and ../TASKS.md. Core workflow design: ../CORE_WORKFLOW_DESIGN.md, PHONE_DEMO.md for the tester walkthrough, and ANDROID_BUILD_REPORT.md for the APK/toolchain report.

## 2026-11-16 F1-M measured passive windows (DONE-UNTESTED)

Board continuation (supersedes earlier pending-flash status below): native USB
COM5 verified VID303A/PID1001; one `platformio run -d firmware/esp32s3 -t upload --upload-port COM5`
with repo .pio core dir returned `[SUCCESS] Took 8.28 seconds`, hash verified.
Captured hello fw0.3.0. First local ignored probe failed: 407 valid/1 invalid
capture-stop partial tail, 24 seq positions skipped before ping ack matching TX
backpressure. Kept failure/artifacts. Ping/fixed6/hop acked,68 fixed samples all6,
hop channels1..11,271 measured samples at1000..1001 ms. No second flash.
Corrected steady probe (same physical connection) started at ping ack and drained
tail:75.201 s host/74.247 s sensor,212/212 valid,140 measured/0 legacy, no sequence
anomalies or malformed rows; no TX-drop/channel-error increase between heartbeat
snapshots, pause+2740 ms,discarded_windows+2. Exited0. Pre-ping sidecar contains a
new boot hello ts718/seq0; inter-session restart cause UNVERIFIED. This is not
continuous uptime/reliability proof. Serial port closed; phone measured-stream
check still pending. No production edits/extra tests/commit/push in this hardware
turn. Detailed commands/results/limitations: F1_MEASUREMENT_HARDWARE_2026-11-16.md.

Phone continuation: preserved later saved v6 snapshot before update (2949 events,
0 rejected/seq anomalies, 56 heuristic triggers, one final disconnect, 324284 bytes
accounted with balanced framing) in ignored artifacts/a2/pre-f1m-phone-report-2026-11-16.txt.
App and matching test APK installs returned Success. Instrumentation build:
`gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" -PwithAndroid=true :app:assembleDebugAndroidTest --console=plain --no-daemon`:
`BUILD SUCCESSFUL in 22s` (75 tasks, 4 executed/71 up-to-date).
Direct `adb shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest#liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`:
`Time: 7.791`, `OK (1 test)`. Phone Samsung SM-A037U / Android13; offline/report
controls only. USB stay-awake restored to original 0 and read back 0; app reopened.
Firmware still not flashed; awaiting board USB-OTG connection to Windows. No
commit/push. Initial software-phase statements below precede this installation.

Implemented additive v1 measurement metadata, real elapsed-window normalization,
separate deauth/disassoc counts, RX validity/received-channel filtering, explicit
sampling pauses and cumulative firmware RX/TX/channel diagnostics. Firmware source
now 0.3.0. Schema, shared synthetic fixture/decoder cases, Python runtime/offline
validator and Kotlin receiver/phone numeric report updated together. Metadata-free
legacy recordings retain behavior; existing fixture expectations and thresholds
unchanged. No offensive capability, new dependency/permission, flash, phone update,
commit or push. Only card F1-M worked; A2/F2/A3 acceptance not advanced.

Actual checks:
- Native g++ C++17 (-Wall -Wextra -Werror) test executable: PASS classification,
  lengths, RX errors, channels, retries, saturation, normalized duration,
  pause/resume, channel transitions, timer rollover.
- `tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3`
  with repo .pio core dir: `[SUCCESS] Took 5.72 seconds`; RAM 44760, flash 696037 bytes.
- Windows android: `gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug --console=plain --no-daemon`:
  `BUILD SUCCESSFUL in 1m 19s`; 100 actionable tasks, 31 executed/69 up-to-date.
  XML 258 tests (224 core/34 simulation), zero failures/errors.
- `wsl -d Ubuntu --exec bash -lc 'cd /mnt/e/wkspc/project/safeAgent/tools/host && .venv-wsl/bin/pytest -q'`:
  `160 passed in 2.09s`. Explicit Ubuntu; no Ubuntu-24.04 environment changes.

Final hardware behavior and phone presentation remain UNTESTED; software tests do
not prove corrected RF counts or fix all historical JSON/seq issues. Initial
firmware refactor name-shadow compile error corrected before final successful
build; no failed result counted as pass. No device test run or wake-setting change.
Exact later install/flash/measurement acceptance instructions and limitations:
F1_MEASUREMENT_2026-11-16.md. F1-M marked DONE-UNTESTED pending hardware verification.

## 2026-11-16 A2 v6 user sample and offline radio evidence review

User-supplied sample spans 900.109 s from first valid app timestamp to report:
2662 events, zero rejected rows, sequence anomalies or interruptions. All 293014
serial-API bytes accounted for, framing balanced; hopping acknowledged. 47
DEAUTH_FLOOD heuristic firings from 853 samples (max reported count 42), not
confirmed attacks or distinct incidents. Observed transport clean in this sample;
earlier intermittent failure root cause and full A2 acceptance remain UNVERIFIED.

Source review: firmware merges deauth/disassociation counts, lacks RX-state/full
frame validation and received-channel binning, does not normalize elapsed windows,
and pauses sensing during scans. These limit evidence, but do not establish what
caused this run's counts. Detector intentionally clears evidence after each three
qualifying same-channel samples in 60 s, so repeated firings can describe one
period of activity. Four shared synthetic replay cases added; no production,
schema, threshold, dependency or firmware change. No phone update/board use.

Windows from android:
`gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" :core:test :simulation:test --console=plain --no-daemon`:
`BUILD SUCCESSFUL in 15s`, `8 actionable tasks: 2 executed, 6 up-to-date`.
XML: 239 tests (205 core, 34 simulation), zero failures/errors; simulation task
up-to-date. WSL from tools/host `.venv-wsl/bin/pytest -q`:
`140 passed in 1.19s`. Existing fixtures/expected.json remain unchanged and pass
both suites. git diff --check passed. No app build/lint/device tests rerun because
only shared test data and docs changed.

Initial attempts: sandbox cache/WSL access denied; escalated. Kotlin daemon/test
socket bind failed, then an unquoted PowerShell property argument was split;
quoted IPv4/in-process retry passed. First synthetic-data serialization introduced
a wrapper, causing Python collection failure; corrected before final passing runs.
No failures hidden as successful checks. No commit/push. Detailed review and next
measurement proposal: A2_V6_RADIO_REVIEW_2026-11-16.md.

## 2026-11-16 A2 diagnostic v6 installed (hardware attribution still UNVERIFIED)

Implemented per-connection stream quality, serial-API/queue/framing byte accounting,
content-free JSON failure stages/shapes and last-eight closed-session summaries.
The phone panel exposes incomplete evidence; valid rows still reach deterministic
rules. No firmware/schema/rule threshold/dependency/permission changes in this update.
Before installation preserved later saved v5 evidence: 30441 events, 5 syntax
rejections, 373 missing positions, 220 heuristic firings; final move to Windows
added one interruption. No claim that these findings prove attacks or that v6 fixes
the field errors. A2 remains DOING.

Verified Windows command, from android:
`gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
`BUILD SUCCESSFUL in 1m 9s`; XML 235 tests, zero failures/errors.
WSL `cd tools/host && .venv-wsl/bin/pytest -q`: `136 passed in 1.04s`.
Final app/test APK build + lint after closed-session addition: `BUILD SUCCESSFUL in 42s`.
App and test APK installs returned Success on Samsung SM-A037U / Android 13.
Direct device command:
`adb shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`:
`Time: 84.309`, `OK (9 tests)`. Includes explicitly labelled simulated degraded
quality UI, offline report controls, posture entry and existing simulation flows;
not a live ESP32 test. Temporary stay-awake restored to original 0 and read back 0;
MainActivity reopened. ESP32 disconnected; no firmware write, commit or push.
Real v6 USB stream, root-cause attribution and complete A2 hardware acceptance
remain UNTESTED/UNVERIFIED. Details: A2_STREAM_QUALITY_2026-11-16.md.

## 2026-11-16 A2 long v5 report (user-supplied; quality gate not met)

One continuous reported connection: 30351 valid events, 5 JSON_SYNTAX rejections,
361 missing sequence positions, no missing seq fields/duplicates/older sequences/
uptime rollbacks, no connection interruptions. Hopping acknowledged. 9702 deauth
samples, maximum reported count 61. 220 DEAUTH_FLOOD heuristic firings, zero other
finding kinds. Last 20 numeric entries show three counts >=10 on channels 5/6/7
with threshold 10. They support rule activation, not an attack verdict, 220 distinct
incidents or established false-positive labels. The old v2/v3 findings remain
separate evidence; do not retrospectively assign them this run's cause.

First live phone uptime 257458959 ms, report 268012473 ms: 10553.514 seconds
(2h55m53.514s) between those app timestamps. This is user-supplied, not an independently
observed controlled lab run. First logged syntax rejection: 246 bytes at 258884508 ms;
last: 231 bytes at 267075162 ms. Intermediate bad rows/times were not retained.
The v5 cancellation defect correction passed its deterministic regression but
clearly did not eliminate all field syntax failures or sequence gaps. No further
claim that this race caused all field errors is justified.

361 missing positions are sequence jumps, not necessarily 361 malformed JSON rows
or USB disconnects. Five rejected lines can account for some missing observations;
sensor emit skips and transport loss are other possibilities. Firmware increments
seq before size/backpressure checks and does not currently expose per-cause TX drop
counters; Serial.write's returned byte count is not checked. This source observation
is a hypothesis boundary, not proof of which component lost bytes. Zero observed
interruptions does not mean a complete stream. No source/USB/root-cause attribution
or reliability pass is established by this aggregate report.

A2 remains DOING; do not advance it as validated. Next proposed scope stays A2:
trace byte/frame/drop accounting and syntax failure stage, reproduce/fix the specific
loss or malformed-input cause, and expose a distinct recent stream-quality state
(separate from connected/offline and threat severity). Use bounded privacy-safe
metadata; no raw SSID/MAC capture by default. Firmware diagnostics changes, if
needed, follow schema/fixtures/host/core contract rules and later hardware verification.
Do not increase thresholds merely to suppress findings. Real-baseline tuning is F2;
incident aggregation/explanation is separate from interpreting 220 firings as attacks.

No production code changed or tests rerun in this report-recording turn. Proposed
quality-state changes are not implemented. No phone/firmware update, board flash,
commit or push. Avoid another blind long soak/cable cycle until capture can identify
failure location. See earlier A2 reports for exact existing software gates and limits.

## 2026-11-15 A4 (DONE; read-only phone checks verified on Samsung)

Implemented core/posture DeviceState/PostureCheck/PostureAuditor with 14 checks,
Android metadata reader, user-triggered live PostureActivity and MainActivity entry.
No automatic fixes, model calls, app-content reads, cloud transfer, Room changes,
firmware writes or new dependencies. Results distinguish PASS/REVIEW/OBSERVED/UNKNOWN;
partial inventory, install/overlay grant limits and CA alias visibility are explicit.
QUERY_ALL_PACKAGES enables personal local metadata inventory including non-launcher
apps; one-declaration lint exception documented in ADR-15, not Play approval.

Full Windows JVM/build/lint/instrumentation compile:
`gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
BUILD SUCCESSFUL in 46s; 127 tasks (36 executed, 91 up-to-date). Final UI-layout and
framework-package support build/lint/instrumentation compile:
`gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
BUILD SUCCESSFUL in 1m 32s; 123 tasks (16 executed, 107 up-to-date).
JUnit XML: 228 tests (194 core, 34 simulation), zero failures/errors; 48 new posture
cases cover all checks and boundaries. Lint XML zero issues with the documented
specific visibility exception. Initial unsuppressed lint failure is retained in report.

Phone Samsung SM-A037U / Android 13; install -r Success, no app data clear:
- PostureUiTest: Time: 14.096, OK (1 test), real scan/display and redacted clipboard.
- PhoneDemoUiTest + final PostureReaderTest: Time: 86.133, OK (9 tests), eight main
  regressions including new entry/back navigation plus actual metadata collection.
Ten device tests passed across those two runs. No full combined Gradle app/Room
run is claimed. Earlier combined UI attempt stalled after scan results rendered;
explicit am force-stop aborted it (Process crashed output was that deliberate abort).
Screen header split into smaller lazy items; retry passed. This history is preserved.

Final sanitized actual snapshot: phone UTC 2026-11-16, API33, patch 2024-05-01,
368 app records, partial due PERMISSION_LIMIT (256 requested permissions/app).
Screen lock configured, developer options/USB debugging enabled; patch, installation
capability, admins and non-recognized sources are REVIEW conditions, not malware.
No enabled accessibility combination observed; unknown/partial checks remain bounded
by Android visibility. App names omitted from committed reports/clipboard summary.
Phone clock, vendor update availability, grant states inaccessible to ordinary apps,
other profiles/phones/SDKs and Settings destinations remain UNVERIFIED as documented.

Prior-approved USB keep-awake used for UI validation; original value restored/read
0 and MainActivity reopened. No ESP32 connection or physical cycle required. A2
remains open separately for field validation. No Python/Room/firmware rerun for A4,
no commit/push. Full coverage, sources and limitations: A4_PHONE_POSTURE_VALIDATION.md.

## 2026-11-15 A2 receive cancellation race (v5 installed; phone check pending)

Preserved later saved v4 report before update in ignored artifacts/a2. It supersedes
the pasted snapshot: 14260 valid rows, 6 JSON_SYNTAX rejections, 0 findings, two
connections/two interruptions, one recovery; last-connection 2802 samples and TWO
missing sequence positions, no duplicate/old seq/uptime rollback. Final state waiting
for reconnect after moving phone to Windows. Missing-position timing/source unknown.

Reproduced an actual app defect: `withTimeoutOrNull(500) { chunks.receive() }` can
remove a selected byte chunk then cancel before dispatch/delivery, returning null
and continuing the stream without those bytes. Deterministic virtual-time test of
the old pattern reports one undelivered chunk. New core receiveSensorChunk uses
select between receipt and idle tick; same schedule preserves the byte array with
zero undelivered chunks. Second test checks genuine idle wakeup preserves a partial
line. This proves the code loss path, NOT that it caused all six field rejections.
App reader wired to helper; report v5 identifies strategy. No decoder/rule/schema,
firmware/Python, dependency or offensive capability changes. No board flash.

Targeted repro: BUILD SUCCESSFUL in 31s, 4 tasks executed. Full Windows command:
`gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
BUILD SUCCESSFUL in 59s; 127 tasks (34 executed, 93 up-to-date). JUnit XML:
180 tests (146 core, 34 simulation), zero failures/errors. Lint XML zero issues.
Both installs Success with install -r, no app data clear. After user unlock,
targeted offline/report UI check passed: Time: 7.205, OK (1 test). Original USB
keep-awake restored/read back as 0; app reopened. Early locked-screen guard
skipped execution, no false test pass claimed. No full combined device suite rerun.

Actual v5 USB field results and full 20-cycle acceptance UNTESTED. Keep phone on
Windows for the pending offline device check; no new physical cycle requested.
Details, evidence limits and official cancellation references: A2_RECEIVE_RACE_2026-11-15.md.
A2 remains DOING. No commit/push.

## 2026-11-15 A2 live v4 evidence (user-supplied; syntax rejection investigation)

14084 valid rows, 6 JSON_SYNTAX rejections (all connection 1), 0 findings. One
intentional unplug confirmed by user; live connection 2 recovered. Latest-connection
2626 samples/900 deauth samples, zero missing sequence positions/duplicates/older
seq/uptime rollbacks; max reported deauth count 15 did not produce a finding.
Hopping acknowledged. Latest connection spans 964.546 s to report-copy timestamp;
zero anomaly counts apply only to that connection, not the whole process lifetime.
All historical batches give nine evidenced recoveries across builds, not a full
20-cycle acceptance pass. Actual six bad rows unavailable; root cause UNRESOLVED.
Details/timeline and limits: A2_LIVE_V4_2026-11-15.md. Offline synthetic escape/framing
probes passed: BUILD SUCCESSFUL in 1m 28s; 178 tests (144 core, 34 simulation),
zero failures/errors. Includes 500 seeded escaped-name/chunk-boundary cases.
Actual six failures were not reproduced or diagnosed. Test-only change; no device
modification, install, flash, commit or push.

## 2026-11-14 A2 batched phone update v4 (DOING; offline checks)

User requested batching phone work to reduce board/phone/laptop swaps. Implemented
numeric finding evidence (last 20, no identifiers), connection-local sequence/uptime
and deauth-count telemetry, matched mode acknowledgement, and one private atomic
128 KiB diagnostic snapshot. Copy current report saves it; Connection tools can
copy the last saved snapshot with a stale label after reconnect/restart. Saves
periodically/on orderly connection cleanup, best effort; no raw event archive,
Room schema change, model/network call or new dependencies. No firmware changes
or flash; passive counting limitations reviewed, without asserting a root cause.

Full Windows build/JVM/lint/instrumentation compile: BUILD SUCCESSFUL in 1m 12s;
127 tasks (37 executed, 90 up-to-date). 175 JVM tests (141 core, 34 simulation),
zero failures/errors; lint passed. New source/test files: SensorTelemetry.kt,
SensorTelemetryTest.kt, SensorReportStore.kt and SensorReportStoreTest.kt.
Both installs Success. Device file suite: Time: 0.31, OK (3 tests).
Full seven-UI run: Time: 70.264, six passed/one failed at Copy report toast due
missing UI Looper after asynchronous saving. Fixed clipboard/toast dispatch via
main Handler. Rebuild/lint passed: BUILD SUCCESSFUL in 59s, 123 tasks (13 executed,
110 up-to-date). Targeted UI retry passed: Time: 7.047, OK (1 test).
Expanded saved-snapshot clipboard check passed: Time: 6.857, OK (1 test), after
instrumentation APK rebuild (BUILD SUCCESSFUL in 1m 3s; 75 tasks executed).
All seven UI checks have passing results across separate runs; all three file tests
passed. No single all-green full UI/combined app-Room run is claimed. Actual app
process restart preserved the private report byte-for-byte (SHA-256 comparison PASS).
Temporary USB keep-awake was restored and read back as original 0; app reopened.
No app data cleared. Room/Python/firmware unchanged, no extra reruns. Hardware v4
and complete 20-cycle acceptance remain UNTESTED. No commit/push.
See A2_BATCHED_PHONE_VALIDATION.md and A2_USB_VALIDATION.md for source review,
privacy/retention limits and the next consolidated hardware procedure.

## 2026-11-14 A2 user-supplied live v3 report (clean transport sample; heuristic review pending)

V3 report: 1400 valid events, zero rejected rows, zero interruptions, one connection,
one live session and zero reconnect recoveries; ending live, hopping requested.
Six heuristic findings, all DEAUTH_FLOOD; no validation failure recorded. First
live timestamp 113285300 ms, first recorded finding 113551940 ms, latest finding
113740956 ms. Thus telemetry includes a finding 455.656 seconds after initial live
status; report-copy time and continuous event cadence are not supplied. Do not
claim a controlled soak duration, zero wire loss or general reliability from counters.

This clean sample does not explain or resolve the earlier two v2 invalid events.
No new recoveries are credited. Prior v2 findings cannot retroactively be classified.
DEAUTH_FLOOD firings are not six confirmed attacks or necessarily six distinct
incidents. The current rule fires after three distinct >=10/s samples on one
channel within an inclusive 60-second window, then clears that channel's queue;
ongoing elevated counts can therefore produce repeated findings. Firmware counts
both deauthentication and disassociation under deauth_rate. Neither rule evidence
rates/channel nor raw frame validity is available in this report, so source accuracy,
benign explanations, false positives and threshold suitability remain UNVERIFIED.
Do not tune thresholds or dismiss findings merely to suppress the count.

Next investigation: review passive firmware counting and obtain bounded numeric
finding evidence (channel, rates and threshold) before interpreting real-world
findings. No attack generation is required. A2 stays DOING; clean live v3 smoke
supported by user-supplied report, reconnect acceptance and prior rejection root
cause remain pending. Documentation update/read-only source review only; no code
changes, hardware flash, tests rerun, commit or push.

## 2026-11-14 A2 latest cumulative v2 report and v3 investigation

Latest user-supplied report from the same v2 run supersedes earlier totals:
3372 events, 2 INVALID_EVENT rejections, 5 findings, 4 connections, 3 interruptions,
4 live sessions, 3 successful recoveries, ending live. Do not sum these cumulative
reports. Historical prior-build five plus v2 three = eight evidenced recoveries
across builds; no 20-cycle acceptance or single-build 20-cycle pass is claimed.
The first batch's final unplug was confirmed intentional; intentionality of all
later v2 interruptions is still awaiting confirmation. Last v2 interruption was
reported USB disconnected (Android confirmed absence), followed by valid live
connection 4. Findings are heuristic firings, not confirmed attacks or five unique
threats; v2 did not retain finding types, so their kinds cannot be reconstructed.
The old rejection causes likewise remain unknown.

V3 diagnostic implementation adds fixed first-failure validation codes to the
existing strict decoder: JSON/structure, duplicate keys, depth/nodes/string/Unicode/
number bounds, envelope fields and event-specific fields. No raw values, keys,
exception text, SSIDs or BSSIDs are included. Rejection metadata includes bounded
line byte count when known. Existing accepted input, thresholds and rule outcomes
are intended unchanged and checked against shared fixtures/vectors. Finding counts
use a closed enum (DEAUTH_FLOOD, BEACON_FLOOD, EVIL_TWIN, UNKNOWN); last finding
records only type, phone uptime and connection number. No finding evidence or
external strings are copied into diagnostics. Detail/type counts are batched and
bounded by enum cardinality; transition history remains bounded to 256 entries.

A2 remains DOING. Further cycle acceptance is paused for investigation of repeated
invalid input. V3 cannot retroactively identify the two old rejected rows or five
old findings. No firmware flashing, schema changes, dependency additions, commit
or push. V3 build/device checks completed as recorded below.


V3 verification completed (2026-11-14):
- Windows `gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
  BUILD SUCCESSFUL in 1m 6s; 127 tasks (35 executed, 92 up-to-date).
- JUnit XML: 171 tests (137 core, 34 simulation), zero failures/errors. The 23
  new checks cover 22 specific failures from shared decoder vectors and finding
  type whitelisting. All original fixture and decoder acceptance checks pass.
- WSL `.venv-wsl/bin/pytest -q`: 136 passed in 1.18s. Python source unchanged.
- Android lint XML: zero issues. Both APK installs returned Success (install -r,
  no app data clear). Phone Samsung SM-A037U / Android 13.
- After manual unlock, targeted offline UI instrumentation command used above:
  Time: 6.803, OK (1 test). This checks v3 report fields and offline controls;
  it is not a live USB test. No global settings changed during this revision.
- Live v3 rejection codes/finding kinds and remaining cycle acceptance UNTESTED.
  Old rows cannot be retroactively classified. No firmware flash, new dependency,
  commit or push. A2 remains DOING.

## 2026-11-14 A2 second cumulative v2 report (repeated invalid event)

User supplied a later report from the SAME process/run: 2275 events, 2 rejected
(both INVALID_EVENT), 0 findings, 3 connections, 2 interruptions, 3 live sessions,
2 successful recoveries, ending live. This supersedes the earlier v2 totals;
do not add its two recoveries to the earlier one. Historical prior-build five
plus current v2 two = seven evidenced recoveries across builds, pending physical
confirmation of the second v2 interruption and full acceptance.

New connection-2 interruption: 111524223 ms, followed by waiting for reconnect at
111525725 ms and connection-3 live at 111544924 ms. Whether that physical unplug
was intentional has not yet been confirmed for this report. New INVALID_EVENT at
111620616 ms is 75.692 seconds into connection 3. The two rejected samples occurred
during established live sessions, not just at initial attach. Cause still unknown:
the category combines JSON/schema/size/depth/value failures, without raw sample
or specific validation reason. No claim of harmlessness, corruption root cause,
firmware defect or fixed issue is justified. Rejected input is excluded from rules
and resets evidence; intermittent rejections may reduce sustained detection coverage.

Pause additional acceptance cycles to investigate the recurring rejection. Next:
confirm whether the new interruption was an intentional unplug; reconnect phone
to Windows for further diagnostics. Preserve existing reports. Any additional
instrumentation should retain only bounded, privacy-safe failure metadata and
must not silently relax the shared v1 decoder contract. A2 remains DOING.
Documentation only; no tests rerun, commit or push.

## 2026-11-14 A2 live v2 report (user-supplied; one recovered reconnect)

User supplied diagnostics v2 ending Live sensor events received: 1201 valid events,
1 INVALID_EVENT rejection, 0 findings, 2 opened connections, 1 interruption,
2 live sessions and 1 successful recovery. Hopping requested; no confirmed channel
acknowledgement is recorded. The explicit recovery count agrees with the transitions.
This adds one recovery on the revised build to five historical recoveries on the
prior build: six evidenced across separate batches, not a 20-cycle pass on v2.

Initial live event at 110961652 ms; rejection at 111075306 ms: 113.654 seconds into
live connection 1. It occurred 205.692 seconds before the interruption at 111280998 ms,
so the available timing does not support attributing it to initial attachment or
the later unplug. INVALID_EVENT groups JSON/schema/bounds failures; no raw row or
specific validation failure was retained. It is rejected safely, but cause remains
UNRESOLVED. The previous build's rejection is a separate sample with unknown cause.

Android still listed the device at the I/O failure, then reported waiting for
reconnect 1.503 seconds later. This is consistent with delayed detach enumeration
in the requested physical unplug test, not proof of the exact I/O cause. Connection
2 received valid events 13 ms after USB-open status; this is not physical plug latency.
The first live session lasted 319.346 seconds, but the report is not a continuous
trace of event cadence, USB loss or UI responsiveness. No crash is shown in this
process-local report; this does not replace independent crash/background testing.

Current status live; v2 recovery diagnostic smoke check supported by user-supplied
hardware evidence. Remaining acceptance: 14 additional documented recoveries to
reach the existing total target across batches; version-specific v2 evidence remains
one recovery. Single-rejection investigation and full A2 acceptance stay pending.
Documentation only; no code changes, test reruns, commit or push.

## 2026-11-14 A2 diagnostic revision v2 (DOING; updated app installed)

User confirmed the final interruption was an intentional unplug. Historical batch
remains six live sessions/five evidenced recoveries, one unexplained rejection.
Added fixed rejection categories/counts, last rejection time/connection, explicit
live-session and successful-recovery counters, and bounded 256-entry transition
report. No raw input or external exception text retained. USB removal is reported
separately only when Android confirms absence; otherwise I/O remains unresolved.
Cleanup now flushes pending counters even when the reader cancels/fails its scope.
Recovery counting requires valid events in a later connection in the same service
run; opened ports, failed attempts and repeated events cannot inflate recoveries.
No detection thresholds, accepted wire messages, firmware, schema, Python or dependencies changed.

Windows command: `gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`.
Actual output: `BUILD SUCCESSFUL in 42s`; `127 actionable tasks: 35 executed, 92 up-to-date`.
JUnit XML: 148 tests (114 core, 34 simulation), zero failures/errors; lint XML zero issues.
Both updated APK installs returned `Success` on Samsung SM-A037U, using install -r;
no app data cleared. After the user unlocked the phone, targeted updated offline UI
check passed: `Time: 5.248`, `OK (1 test)`. Exact command:
`adb shell am instrument -w -e class dev.phonedefender.app.PhoneDemoUiTest#liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`.
This checks offline status, recovery-counter UI and v2 report fields; it does not
exercise actual USB input. No global settings changed in this revision. Live v2 report
and remaining 15 cycles UNTESTED. No commit/push. Details: A2_USB_VALIDATION.md.

## 2026-11-14 A2 preliminary live evidence (user-supplied; acceptance pending)

Pasted diagnostics: 2447 events, 1 rejected, 0 findings, 6 connections and
6 interruptions; six valid live sessions and five evidenced reconnect recoveries.
User estimates six unplugs. Last interruption has no recovery in the supplied report.
Several sessions exceed 60 seconds; no continuous counter/response trace is available.
User subsequently confirmed the final USB I/O interruption followed an intentional unplug. Single
rejection cause is unknown; no raw sample/reason/timestamp was captured. Do not
claim six completed cycles, zero data loss or a full 20-cycle pass. A2 remains DOING.
Details and interpretation: A2_USB_VALIDATION.md. Documentation only; no tests rerun,
commit or push. No new agent-observed hardware pass is claimed.

## 2026-11-14 A2 (DOING; software and offline phone checks verified)

Implemented the native USB adapter, private permission flow, connectedDevice
foreground service, bounded queue/framing and connection-local RadioRules.
Separate live panel shows aggregate counters and a copyable connection report;
no A3 findings detail, attack notifications or radio enforcement. Firmware and
wire schema unchanged. No commit/push.

Windows verification:
- `gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
  BUILD SUCCESSFUL in 2m 42s; 127 tasks (123 executed, 4 up-to-date).
  JUnit XML: 144 tests (110 core, 34 simulation), zero failures/errors.
- Final diagnostic change: `gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug --console=plain --no-daemon`:
  BUILD SUCCESSFUL in 48s; 96 tasks (12 executed, 84 up-to-date). Lint: zero issues.
- `adb install -r app/build/outputs/apk/debug/app-debug.apk`: Success on Samsung SM-A037U / Android 13.
  Phone advertises `feature:android.hardware.usb.host`; physical power/cable remain UNTESTED.
- First combined app/Room run FAILED in 1m 30s: seven app checks stopped at locked-screen
  precondition, Room did not run. Saved original reports in ignored artifacts/a2.
- After user unlock, app retry: six original UI checks passed; new offline USB check failed
  because its assertion required exact text instead of substring. Actual UI correctly showed
  Sensor offline with connection guidance. Original failure preserved; assertion corrected.
- `gradlew.bat -PwithAndroid=true :app:assembleDebugAndroidTest :storage:connectedDebugAndroidTest --console=plain --no-daemon`:
  BUILD SUCCESSFUL in 50s; 106 tasks (34 executed, 72 up-to-date); both Room tests passed.
- Installed corrected instrumentation APK and ran
  `adb shell am instrument -w -e class dev.phonedefender.app.PhoneDemoUiTest#liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`:
  `Time: 10.462`, `OK (1 test)`. All seven UI checks passed across separate runs;
  no all-green single combined app/Room run is claimed.

Temporary USB keep-awake used prior user approval; saved original 0, set 2 for the
unlocked retry, restored and read back 0 before OTG. App reopened; saved history retained
(no clear/uninstall). Live phone-to-board stream, power and 20 reconnect cycles remain
UNTESTED and await the physical test. Python/firmware unchanged in A2; no reruns claimed.
Dependencies: USB serial 3.9.0 (MIT notice included), explicit AndroidX core 1.15.0
compat API pin (already transitive), existing serialization 1.9.0 used directly.
Details and exact remaining procedure: A2_USB_VALIDATION.md.

## 2026-11-14 A1 (DONE; Kotlin radio core and Python parity)

Pure Kotlin bounded SensorEvent decoder and three passive radio detectors implemented.
Shared existing fixtures/expected.json, 68 decoder cases and 14 rule traces pass.
Windows `gradlew.bat :core:test :simulation:test --console=plain --no-daemon`:
BUILD SUCCESSFUL in 34s; 138 tests, zero failures/errors/skips (104 core, 34 simulation).
Windows `.venv-win/Scripts/python.exe -m pytest -q`: 136 passed in 0.53s.
WSL `.venv-wsl/bin/pytest -q`: 136 passed in 1.87s.
No Android/model/enforcer imports, new dependencies, firmware/schema changes, commit or push.
Phone/board integration UNVERIFIED; F2 field baselines, A2 USB and A3 UI remain pending.
Details, exact reproduction commands and bounded-profile limitations: A1_RADIO_VALIDATION.md.

## 2026-11-14 F1 (DONE; corrected firmware passed full-hour hardware acceptance)

- Firmware 0.2.2 on ESP32-S3 N8R8, USB-OTG/COM5: VERIFIED 3605.376 s host recording, 3604.878 s
  sensor span, 10459/10459 schema-valid events, zero sequence gaps/resets/duplicates/missing seq,
  zero clock regressions or wrong-source events. hello 1, ping ack 1, AP 3367, deauth-rate 3365,
  beacon-rate 3365, heartbeat 360. All 355 post-warmup heap samples were 296724 bytes (drop/range 0).
- Actual final commands: `python -m cyberguard.capture --serial COM5 --seconds 3605 --log lab/recordings/f1-soak-02.ndjson --report lab/results/f1/soak-capture-02.json --stop-file lab/results/f1/stop-soak-02`;
  `python -m cyberguard.validate lab/recordings/f1-soak-02.ndjson --hardware --min-seconds 3600 --report lab/results/f1/soak-validation-02.json`.
  Both exited 0; capture `passed=true`, validation `passed=true, failedChecks=[]`.
- Build/upload, 44 Windows host tests, corrected smoke and minimal command checks passed. First
  failed recording and command-transcript gaps remain preserved/documented; no clean prefix was
  substituted for the full-hour run. Recording continued through a conversation interruption.
- Details, pinned dependency reasons, binary hash, exact Windows setup, prior failure and limits:
  F1_SENSOR_VALIDATION.md. No generated artifacts, raw SSIDs/BSSIDs, secrets or unique board IDs
  committed. No commit/push performed. Phone integration/reconnect reliability and P0-2 remaining
  hardware facts are UNVERIFIED; one clean hour does not establish universal reliability.

## 2026-11-13 F1 (DOING; first soak failed, USB buffering correction under test)

Latest: first long recording on fw 0.2.1 FAILED. Mid-stream corruption in an AP burst at ~2611.5 s
produced five missing sequence positions. Recording was stopped; preserved file: 7735 lines,
7733 valid, two invalid (original corruption plus forced-stop partial tail), five sequence gaps,
2728.905 seconds sensor span. Heap remained 297756 bytes; this is NOT a stability acceptance pass.
FW 0.2.2 adds bounded whole-frame USB writes, 16 KiB TX ring/space pacing, 512-byte RX ring and
64-result AP burst cap. Capture requests 64 KiB Windows RX, finishes its last line and supports a
graceful stop file. Exact original trigger is unproven; unchanged validation gates will decide the
new run. Host tests: 44 passed in 0.27 s. Corrected build passed; reflash/smoke under way. Full-hour
acceptance remains UNVERIFIED. Evidence and method: F1_SENSOR_VALIDATION.md. Earlier results follow.

Correction follow-up: FW 0.2.2 build/upload PASSED in 11.51 s (RAM 44696/327680, flash
694265/3342336 bytes). Fresh 95-second smoke PASSED: 281/281 schema-valid events, zero gaps/resets,
post-warmup heap 296724 bytes in all 4 samples. Real ping/rejection/fixed-channel/restored-hop
checks PASSED, but their separate transcript has 24 sequence gaps and is NOT continuity evidence.
The fresh reset-based 3605-second capture is running in lab/recordings/f1-soak-02.ndjson, using
the unchanged strict schema/continuity/duration/heap gates. F1 remains DOING until it completes.

- Windows detected USB-OTG serial COM5, VID 303A/PID 1001. esptool identified ESP32-S3 rev v0.2,
  8 MB flash and 8 MB embedded PSRAM. Board vendor/PCB, button/LED pins and phone OTG power remain
  UNVERIFIED; P0-2 is not marked done.
- Fixed imported active scanning to passive scanning before flashing; channels 1..11, fixed scan
  obeys selected channel, counter exchange protected and rate windows restart after scan gaps.
  No schema or detection-rule change. Pins: PlatformIO Core 6.1.18, Espressif32 6.12.0, ArduinoJson
  7.4.2; dev-only jsonschema 4.25.1, existing pytest 8.4.2 and pyserial 3.5. Reasons/commands in
  docs/status/F1_SENSOR_VALIDATION.md. Replay/rules retain stdlib-only runtime; no model/cloud used.
- VERIFIED Windows host tests: `.venv-win/Scripts/python.exe -m pytest -q`, `44 passed in 0.55s`.
  Includes shared expected findings and schema rejection of deliberate malformed fixture rows.
  Kotlin/Android tests not rerun because their inputs/logic are unchanged.
- VERIFIED build: `python -m platformio run -d firmware/esp32s3`, SUCCESS 174.79 s; static RAM
  43672/327680 bytes, flash image 693261/3342336 bytes. Upload `-t upload --upload-port COM5`
  SUCCESS 18.80 s; flash-region hashes verified. No irreversible provisioning operations performed.
- VERIFIED 95-second live smoke: 295/295 schema-valid lines, zero sequence gaps/resets/missing seq,
  all required event kinds, ping ack, initialized PSRAM, 4 post-warmup heap samples all 297748 bytes.
  Full-hour stability remains UNVERIFIED; the 3605-second capture is running, with raw data ignored
  under lab/recordings and aggregate evidence in lab/results/f1. No commits/pushes performed.

## 2026-11-13 consolidation (merged esp32-cyberguard.zip)

- Repo restructured: planning docs moved to docs/ (history kept via git mv); original pack in docs/archive/v0-planning-pack/, zip docs in docs/archive/esp32-cyberguard-zip/. New: AGENTS.md, CLAUDE.md, docs/{PROJECT_STRUCTURE,ROADMAP,TASKS,DEV_ENVIRONMENT}.md, ADR-07..12.
- Imported from zip: firmware/esp32s3 (PlatformIO/Arduino), protocol/event.schema.json, tools/host Python desk tool.
- Fixed while importing: firmware built JSON by string concatenation with raw SSIDs (JSON/field injection by any nearby AP) → now ArduinoJson; deauth rule required 3 consecutive samples but the sensor hops 13 channels, so it could never fire on hardware → per-channel window rule; malformed numbers no longer crash rules; `ts` defined as uptime ms.
- Added shared fixtures protocol/fixtures/*.ndjson + expected.json.
- VERIFIED (WSL, Python 3.12): `tools/host` pytest 27 passed; `python -m cyberguard --simulate --no-llm` and `--replay` on fixtures print expected findings.
- UNTESTED: firmware (not compiled — no PlatformIO in this environment, no board attached). Kotlin/Android code unchanged in this step.
- VERIFIED: WSL→Windows Gradle invocation in AGENTS.md works; `:core:test :simulation:test` BUILD SUCCESSFUL (tasks UP-TO-DATE because inputs unchanged; existing results 41 tests, 0 failures).

## 2026-11-13 G1: Git attribution preparation

- VERIFIED: all five existing commits have author and committer `J Qi <jqi622@gmail.com>`; no
  Claude/Anthropic or `Co-Authored-By` trailers found in the existing local history.
- Added project `.claude/settings.json` with `attribution.commit` set to an empty string, following
  https://code.claude.com/docs/en/settings-reference#attributioncommit . Added matching AGENTS.md rules.
- VERIFIED: settings JSON parses and commit attribution is empty; staged diff whitespace check passes.
  Commands: PowerShell `Get-Content .claude/settings.json -Raw | ConvertFrom-Json`;
  `git diff --cached --check`; `git log --all --format=full`.
- Existing consolidation preserved and prepared for review. No commit, push, history rewrite or runtime
  code change. No application/hardware test applies to this configuration-only card.
- This is a project setting and instruction, not a Git hook enforcing future commit contents. Review
  future commit messages before publishing. Remote GitHub contributor display was not checked.

## 2026-11-13 G2: publish and protect main (DONE)

- User explicitly authorized commit/push and owner-only editing. The user approved continuing on
  Windows without WSL; Python host tests are NOT RERUN in this card. Earlier reported Python results
  remain historical. No firmware build, hardware test or phone test is claimed here.
- VERIFIED via authenticated GitHub API: public personal repository wanggiya/safeAgent, main default
  branch, owner wanggiya as the only push/admin collaborator; no pending invitations or deploy keys.
- VERIFIED via GitHub API after HTTP 200 protection update: one required approval, code-owner review,
  stale-approval dismissal, conversation resolution, force pushes disabled and branch deletion disabled.
  Owner/admin exemption is intentional so the owner can directly maintain main. No CI checks invented.
- Added .github/CODEOWNERS assigning every file to @wanggiya, .github/CONTRIBUTING.md and
  docs/REPOSITORY_ACCESS.md. Public visibility is unchanged. No credentials were printed or committed.
- VERIFIED Windows command: cd android; gradlew.bat :core:test :simulation:test --console=plain --no-daemon

  Actual output:

      BUILD SUCCESSFUL in 8s
      8 actionable tasks: 8 up-to-date

  Existing test results are 41 tests, zero failures. This was an up-to-date verification, not a forced rerun.
- VERIFIED remote fetch: local main is three commits ahead and zero behind origin/main before publication.
  Staged diff checks and author/trailer checks passed before committing.
- VERIFIED publication: commit f8badcab4655852b42a1f25152f864541ef80004 was pushed to GitHub main.
  Actual output from git push origin main:

      remote: Bypassed rule violations for refs/heads/main:
      remote: - Changes must be made through a pull request.
      To https://github.com/wanggiya/safeAgent.git
         438afb8..f8badca  main -> main

  The bypass is the intentional owner/admin maintenance exception. No force push was used.
- VERIFIED after push via GitHub API: main SHA matches f8badca; CODEOWNERS contents are `* @wanggiya`;
  code-owner validation HTTP 200 with errors=[]; branch protection HTTP 200 still requires code-owner
  review and one approval. Only wanggiya has push/admin access; no invitations or deploy keys.
- Commit author/committer remain the configured human identity, with no Claude/AI co-author trailer.
  The completion report is saved as a follow-up documentation commit. No application runtime changes
  or additional tests are introduced by that report.

## 2026-11-13 P0-1 (DONE for simulation demo; verification limits recorded)

Acceptance closure: installation/launch, six UI checks, two Room checks, actual process restart
with saved completed history, user-reported rotation/history and smoother responsiveness are recorded.
Cycles 3-5 are USER-REPORTED ONLY: the user said all three were completed, but the 180.08-second
monitor captured zero disconnect/reconnect transitions. Its saved summary was followed by a final
logging TypeError; the logger was corrected without rerunning or inventing observations.
The extra ADB reconnect stress check is INCONCLUSIVE, not a five-cycle reliability pass. Final ADB
check VERIFIED `device`, echo `p0-final-connection-ok`, Stay awake `0`, MainActivity `Status: ok`.
P0-1 demo acceptance is closed with these limits; actual mid-run process death, precise active-run
rotation timing, controlled scrolling benchmarks and live sensor/protection remain UNVERIFIED.
P0-2 remains TODO. See P0_PHONE_VALIDATION.md for current acceptance; subsequent paragraphs retain
the historical sequence of results. No commit/push performed.

Responsiveness follow-up: user reported no disappearance/freezing on rotation/history, then
"Noticeably smoother" after the delivered non-debuggable performance build. Added only a local
release-based build type and matching test-build selector; no dependencies or policy/schema changes.
R8/resource shrinking remain disabled after candidate instrumentation compatibility failures.
VERIFIED final build/test assembly and lint: BUILD SUCCESSFUL in 1m; 131 tasks, 30 executed and
101 up-to-date; lint `No issues found.` Same signing certificate, installs `Success`. All six UI
tests PASSED on the final build: `Time: 21.031`, `OK (6 tests)`. Three process-cold launch WaitTime
samples: debug 3714/3641/3684 ms, final 1230/1193/1180 ms (medians 3684/1193 ms). Small ordered
samples, not a formal benchmark. Manual rendering sample still had 55/203 janky frames; no matched
before/after scrolling improvement claim. Temporary USB keep-awake restored and read back 0.
See P0_PHONE_PERFORMANCE.md for exact commands, artifact hash, failed candidates and limits.
P0-1 remains DOING; three physical reconnect cycles remain. No commit/push performed.

Additional P0-1 checks: connection soak PASSED, 30/30 read-only ADB shell echo probes over 300.05
seconds, zero failures/timeouts and no recovery commands during the window. Actual demo process
stop/relaunch PASSED stored-history verification: old process disappearance and replacement verified;
6 incidents, 3 actions and 47 audit rows retained; both SQLite copies passed integrity checks.
Existing incident contexts, timelines and completion markers were preserved. Only our app was stopped;
no app data was cleared. MainActivity was reopened afterward (`Status: ok`). Local evidence and exact
command scope are in P0_PHONE_VALIDATION.md. Physical reconnects/rotation and human walkthrough remain
UNVERIFIED, as does actual process interruption during a running simulation.
Physical reconnect cycle 1/5 subsequently PASSED: ADB `device`, shell echo
`p0-reconnect-1-ok`, MainActivity `Status: ok`, no ADB recovery needed. Keyguard was showing at
the subsequent check, so no unlocked UI acceptance is claimed. Four physical cycles remain.
Cycle 2 subsequently did NOT PASS: phone absent from initial ADB list and six follow-up checks
over a nominal twenty-second detection window. One ADB restart did not recover detection; Windows
PnP inspection found no matching phone/ADB interface. No phone setting was changed or UI test run.
Physical reconnect result is 1 pass, 1 unsuccessful attempt, 3 not attempted. Cause remains undiagnosed.
Cycle 2 retry recovered after user-reported charging resumed: ADB `device`, echo
`p0-reconnect-2-retry-ok`, MainActivity `Status: ok`. No additional ADB recovery command was needed.
Progress is 2/5 completed with cycle 2's initial failure preserved; 3 not attempted. Keyguard still
showed `showing=true`; no unlocked UI result is claimed. Exact physical failure cause is undiagnosed.
Subsequent preflight showed authorized ADB and keyguard `showing=false`. Post-reconnect direct
instrumentation of PhoneDemoUiTest PASSED all six tests: `Time: 49.3`, `OK (6 tests)`.
Ignored output: lab/results/p0-1/ui-after-reconnect.txt. This confirms UI operation following recovery;
physical reconnect count remains 2/5 and physical rotation/human walkthrough remain pending.

Latest result: restarting the host ADB server recovered phone authorization. Direct execution of
`adb -s <phone-serial> shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`
PASSED: `Time: 38.991`, `OK (6 tests)`. All six UI cases passed on Samsung SM-A037U / Android 13;
the earlier two Room device tests also passed. This does not claim a subsequent successful aggregate
Gradle run. Human walkthrough, physical rotation and actual process restart remain UNVERIFIED.
Final lint rerun: `:app:lintDebug` BUILD SUCCESSFUL in 20s; 74 tasks, 3 executed and 71 up-to-date.
After testing, restored global `stay_on_while_plugged_in` to 0 and independently read back 0:
restoration is VERIFIED. Reopening MainActivity returned `Status: ok`.

- User found an old Android phone and authorized starting P0-1. Work is limited to this card;
  P0-2 board facts, firmware flashing and live sensor features are not part of this change.
- VERIFIED preflight: adb devices -l runs successfully outside the sandbox, but lists no devices.
  The user confirmed "Not connected yet"; a second check also returned an empty list.
- Added five more Compose checks (six total): all demo scenarios, saved history, scenario/result
  preservation across activity recreation, and technical/evidence details. Added lazy-list test
  identification and accessible loading/running/ready state so tests wait for actual UI state.
- Configured android.injected.androidTest.leaveApksInstalledAfterRun=true to avoid automatic app
  uninstall at test completion. Its actual on-device behavior is UNVERIFIED.
- VERIFIED Windows command from android/:

      gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest :storage:assembleDebugAndroidTest --console=plain --no-daemon

  Actual output:

      BUILD SUCCESSFUL in 1m 4s
      152 actionable tasks: 18 executed, 134 up-to-date

- VERIFIED zero lint issues and successful APK signature check. Updated ignored artifact:
  artifacts/PhoneDefender-Demo.apk, 10,941,985 bytes, SHA-256
  67ab13024516f867dd3f3b06f27fb23986a7ceabf69110e1574069b0de67f607.
- VERIFIED device facts: Samsung SM-A037U, Android 13/API 33, security patch 2024-05-01, MemTotal
  2,850,444 kB, ARM64 ABI. No unique device identifier is stored in this report.
- VERIFIED streamed APK install returned Success; explicit MainActivity launch returned Status: ok.
  No demo package was installed before this run, and no app data was cleared. The app remained
  installed after the first connected test attempt.
- First device run: six UI tests failed before scenarios with No compose hierarchies found; Room
  tests were not reached. Actual output: BUILD FAILED in 1m 36s. Device diagnostics showed a dozing
  display and keyguard showing=true. Raw XML is local/ignored at lab/results/p0-1/attempt-1-ui.xml.
- Added a test-only unlocked-phone prerequisite and activity keep-awake flag; startup polling allows
  an initially absent Compose root without weakening result assertions. No lock bypass/global setting
  change. Test package rebuild: BUILD SUCCESSFUL in 20s; 75 tasks, 4 executed and 71 up-to-date.
- Second connected run with --continue: BUILD FAILED in 16s; both modules reported an offline phone
  and executed no tests. Reconnect now reports unauthorized; the user must approve the phone dialog.
- Third run had a successful online/unlocked preflight, then the 30,000 ms screen timeout locked the
  phone before UI execution. All six UI cases failed the explicit keyguard prerequisite. The Room
  suite ran independently under --continue: VERIFIED 2 tests, 0 failures/errors/skips. Actual aggregate
  output: BUILD FAILED in 1m 30s; 125 tasks, 2 executed and 123 up-to-date. The aggregate failure is UI,
  not Room. Raw Room XML is local/ignored at lab/results/p0-1/room-device-results.xml.
- User authorized temporary USB keep-awake. VERIFIED original setting 0, temporary value 2, USB
  powered=true. Further transports became offline/unauthorized and finally absent. Retried UI runs
  executed no tests. RESTORATION IS PENDING: ADB could not restore value 0 while disconnected; the user
  was asked to turn Developer options -> Stay awake OFF manually. Local backup tracks restorePending.
  The user subsequently explicitly confirmed "Stay awake is off and phone is reconnected": restoration
  is USER-REPORTED, with an independent ADB settings read still UNVERIFIED. The latest check showed
  offline, then unauthorized after `adb reconnect offline`; no further UI tests executed.
- VERIFIED host diagnostics: one ADB server under the expected Windows account, ADB 34.0.1; Samsung
  USB/composite/ADB driver error code 0. Physical USB stability remains unresolved; no lock bypass,
  authorization bypass or app-data clearing was used.
- UNVERIFIED: six successful UI results, physical rotation, actual process
  restart and manual walkthrough. No hardware effectiveness, commit or push is claimed.
- Next human step: unlock the phone and approve Allow USB debugging (optionally always allow on this
  trusted computer). Then run the Windows command below on that authorized device (no ESP32 required):

      gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest --console=plain --no-daemon

  Full result checklist: docs/status/P0_PHONE_VALIDATION.md. Keep card P0-1 DOING until actual phone
  acceptance results are recorded. Existing historical JVM results were not rerun for UI-only changes.

## Current checkpoint (2026-11-07)

- Kotlin policy and investigation core implemented with bounded provider calls, deterministic validation and typed evidence/actions.
- Workflow storage contract, atomic action reservation/outbox, budgets, cooldowns, approval consumption and append-only history implemented.
- Recovery inspects persisted intents, removes old-runtime temporary rules, retains uncertainty and avoids duplicate effects or extended expiry.
- File-backed JVM adapter and Android Room adapter implemented.
- Native phone demo implemented: four scenario cards, run button, plain-language results, timeline/details and saved history. Room and a lifecycle-aware ViewModel are wired through an application-scoped session.
- Installable debug APK built at artifacts/PhoneDefender-Demo.apk (repo root, ignored by Git). It requires Android 8.0/API 26 or newer.
- Launcher icon, themed icon and explicit backup/transfer exclusions added.
- Room v1 schema exported and retained for future migration work.

M1 remains in progress until phone/emulator UI, database and process-recreation validation pass. Live VPN and ESP32 work remain pending; the app is explicitly a simulation.

## Passed validation

- All 41 JVM tests: 7 policy, 12 simulation/workflow, 18 disk-backed recovery and 4 phone-session tests; zero failures/errors/skips.
- Android app debug APK compilation/assembly.
- Android Room compilation and schema export.
- App UI and Room instrumentation test APK compilation.
- Android lint and APK signature verification.
- APK manifest inspection: expected package/API levels and launcher; no Internet or VPN permission.

See ANDROID_BUILD_REPORT.md and artifacts/build-manifest.json for the final APK fingerprint, size and lint issue count. Generated APKs are not stored in Git.

## Environment setup

The user accepted the SDK license. Android API 36 and build tools 35.0.0 are installed in D:\Android\android-sdk. Ignored android/local.properties points there. No SDK license question remains pending.

## Unverified device behavior

No Android phone was connected, and the configured emulator has no installed system image. Android instrumentation tests have compiled but have not run. No APK launch, visual inspection, rotation, Room runtime/reopen behavior or actual Android process-death test is claimed passed.

Next gate: install the APK on a test phone and follow PHONE_DEMO.md; connect a device/emulator to run the compiled UI/Room tests.

## Persistence and simulation scope

The JVM file adapter uses a versioned JSON snapshot, file lock, forced temporary write and atomic replacement. Room uses an authorization snapshot and separate audit table in one transaction. Both preserve consumed history and fail on corrupt/incompatible state; one active application process and trusted local storage are assumed.

Phone scenarios execute the real policy/recovery core using synthetic requests and model output. A completion event is saved only after test checks finish; interrupted runs remain incomplete. Phone-process startup restores only inactive simulated receipt history and reconciles records, never recreating a test block. This startup fixture is not a live VPN ledger implementation.

No live traffic forwarding, production security effectiveness, power-loss durability, hostile file-tampering resistance, multi-process dispatch or retention/compaction guarantee is claimed.

## Next steps

1. Run phone/emulator UI and Room tests and the tester walkthrough.
2. Validate real Android process recreation, rotation and saved-history behavior.
3. Add explicit evidence retention/compaction.
4. Evaluate forwarding libraries and establish the live manual-rule/owned-endpoint baseline.
