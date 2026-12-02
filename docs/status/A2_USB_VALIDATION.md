# A2 USB sensor adapter — 2026-11-14

Status: DOING. Software implemented; actual phone-to-ESP32 USB and 20-cycle
reconnect acceptance are UNTESTED. No hardware success is implied by JVM checks.

## Implementation

- Android app adapter in `app/.../sensor`; the core stays independent of Android.
- Exact native USB filter VID 0x303A / PID 0x1001 (F1 board), CDC serial at 115200
  8N1 with DTR asserted. VID/PID is selection, not authenticated device identity.
- User taps Connect sensor; the visible activity requests USB permission. A
  private compat broadcast receiver rechecks the actual USB grant. Only after a
  grant does the app start a non-exported connectedDevice foreground service.
- No boot/background auto-start and no sticky restart. A running service polls
  for reconnect, but never prompts for permission in the background. A new grant
  may require reopening the app and tapping Connect. Stop closes the session.
- Separate reader/consumer with 32 chunks of at most 2048 bytes queued. Queue
  overflow ends the session; no silent continuation across lost evidence. Reads
  time out at 500 ms; 15 seconds without a valid ESP32 event ends the session.
- Connection-local SensorLineFramer bounds rows to 8192 bytes, discards an
  oversized row through newline and resets detector evidence. Raw bytes go to
  the strict A1 UTF-8 decoder. Only src=esp32 events enter RadioRules. Disconnect,
  retry, rejection and stop cannot carry rule evidence into another connection.
- Startup requests fixed channel when Android exposes a 2.4 GHz frequency for
  channel 1..11; otherwise hop. No location permission is requested merely to
  learn the channel. Android <29 uses hop. Mode is labelled requested, not
  confirmed: command acknowledgement/configuration confirmation is not yet shown.
  Configuration is chosen per connection, not continuously following AP roaming.
- Live panel shows aggregate events/rejections/findings, connection attempts and
  interruptions. A copyable report retains at most 128 transitions, with device
  uptime timestamps. Counts/history are process-local and reset on process death;
  an opened port counts as a connection before valid telemetry is received.
  Only increasing event counts plus live status prove decoding during a test.
- No raw event, SSID, BSSID or model call in diagnostics. No radio enforcement,
  finding detail screen, Room migration or A3 alert notifications added. The
  ongoing service notification is connection status, not an attack alert.

## Dependencies and sources

usb-serial-for-android is pinned to 3.9.0, MIT, for native CDC communication.
The MIT notice is packaged in app assets/licenses. JitPack is restricted to that
single module. AndroidX core 1.15.0 is explicitly pinned for private receiver
registration across API levels; it was already transitive. The app also directly
uses the existing pinned kotlinx.serialization 1.9.0 to construct the sole allowed
configuration command as structured JSON. No firmware or schema changes.

References: [library API](https://github.com/mik3y/usb-serial-for-android/tree/v3.9.0),
[MIT license](https://github.com/mik3y/usb-serial-for-android/blob/v3.9.0/LICENSE.txt),
[Android USB host](https://developer.android.com/develop/connectivity/usb/host),
[connectedDevice foreground services](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device).

## Software verification

Six new core framing tests cover split UTF-8/multiple rows, overflow resynchronization,
exact bounds, empty rows, disconnect reset, all five fixtures through 7-byte chunks,
and oversized-input breaks in sustained evidence. JVM total: 144 tests (110 core,
34 simulation), zero failures/errors. An offline USB device UI check was added and passed on the Samsung (see results below).

Run on Windows from android:

```powershell
.\gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

Final build/lint result is recorded in IMPLEMENTATION_STATUS.md. Initial checks
found an unavailable platform icon, a serial parity constant and receiver flags;
these were corrected, without suppressing lint errors.

Initial ADB check returned an empty device list. After the user reconnected in file-transfer
mode, ADB recognized Samsung SM-A037U and `adb install -r` returned `Success`.
Final app build/lint: BUILD SUCCESSFUL in 48s (96 tasks: 12 executed, 84 up-to-date).
The added instrumentation test compiled: BUILD SUCCESSFUL in 27s.
Both Room tests passed. Six original UI checks passed in the unlocked retry; the
corrected offline USB check then passed separately: Time: 10.462, OK (1 test).
No single all-green combined run is claimed. Power, valid live stream and reconnect
cycles remain UNTESTED. Phone advertises android.hardware.usb.host. Python and firmware
are unchanged by A2 and their tests were not rerun for this card.

## Hardware procedure still required

1. Connect unlocked phone to Windows with a data cable; approve its debugging
   prompt. Keep ESP32 disconnected. Install with
   `D:\Android\android-sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk`.
   Run `gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest`
   with the phone unlocked and no board attached. Preserve real outputs.
2. Disconnect phone from Windows. Attach the ESP32 **USB-OTG** port to the phone
   using a host/OTG data cable or adapter. Leave USB-UART disconnected for the
   initial power test; phone-host power and cable suitability are UNVERIFIED.
3. Open the app, tap Connect sensor and allow the USB dialog. Confirm live status
   and an increasing valid-event count over at least 60 seconds. Boot may begin
   before USB is opened; a hello event is not required to appear after attach.
4. Repeat 20 times: unplug 5 seconds, observe offline, reconnect and allow up to
   20 seconds for increasing valid events. If Android asks again, grant USB
   permission through the app. Record each success/failure and any manual tap.
   Counts alone cannot replace an observed transition and recovered stream.
5. Copy connection report before stopping or restarting the process. Reconnect
   phone to Windows to collect crash logs if needed. Check denial/retry, Stop,
   rotation and background/screen-off behavior separately. Never manufacture radio
   attacks to provoke findings; use synthetic JVM fixtures for detector checks.

Do not mark A2 DONE until real valid events and all 20 reconnect outcomes have
been recorded. No commit or push is authorized by this implementation step.

First device run: seven failures at the unlocked-phone precondition, BUILD FAILED in
1m 30s; Room did not run. Original outputs preserved in ignored artifacts/a2.
The user unlocked again: six original UI checks passed, and the new offline check
failed due to exact-text assertion semantics despite correct offline guidance.
After fixing the assertion to use substring=true, a targeted instrumentation run
passed OK (1 test), 10.462 s. Both Room tests passed via Gradle (BUILD SUCCESSFUL
in 50s, 106 tasks: 34 executed, 72 up-to-date). Failures remain preserved in artifacts/a2.


## 2026-11-14 preliminary live report supplied by the user

User reports approximately six unplug operations. Pasted process-local diagnostics:
2447 valid events, 1 rejection, 0 findings, 6 opened connections and 6 interruptions;
mode Hopping requested. Six live-session transitions are recorded, and five
interruptions are followed by another valid live-session transition. The final
interruption has no subsequent reconnect in this report. Count five evidenced
reconnect recoveries, not six completed cycles or a 20-cycle pass.

Recorded first-valid-event delays after the USB-connected transition are
34, 11, 9, 9, 9 and 8 ms. These are in-app timestamps, not physical plug-to-ready
latencies or a controlled performance benchmark. The six live-to-interruption
intervals are approximately 262.660, 85.188, 12.155, 128.779, 43.169 and 307.319
seconds. The report contains sustained live sessions longer than one minute,
but no continuous trace of counter growth or independently observed responsiveness.

Final status: Sensor offline ? USB I/O failed; retrying. If copied after unplugging,
this is consistent with expected unplug handling. If it occurred while still
physically connected, it is an unresolved connection failure requiring investigation.
The generic I/O message does not prove the cause. A single rejected row also has
no reason, timestamp or raw sample in these diagnostics: partial framing, malformed
input and other decoder rejection reasons cannot be distinguished. Do not label
it harmless or fixed without further evidence. No crash transition is shown, but
this is not proof that all crash/background scenarios passed.

This is user-supplied hardware evidence, not an agent-observed live USB test.
Physical phone-to-board communication is supported by the report; universal power
compatibility, configuration acknowledgement and the complete 20-cycle acceptance
remain UNVERIFIED. A2 stays DOING. Next: clarify whether the last interruption was
an intentional unplug, reconnect once and observe whether rejection remains at 1
for a connected minute, then continue documented cycle testing or inspect a failure.

## Intentional final unplug and diagnostic revision (2026-11-14)

User confirmed the final interruption in the supplied report was an intentional
unplug, not a reported spontaneous failure. Five recovered reconnects remain
evidenced; the final sixth unplug has no return to live events in that report.
The prior single rejection remains unexplained. No additional cycles are credited.

Revision v2 adds fixed rejection categories EMPTY_LINE, LINE_TOO_LONG, INVALID_UTF8,
INVALID_EVENT and UNEXPECTED_SOURCE; aggregate counts, last rejection timestamp and
connection number, and a first occurrence per category/connection in a bounded
256-entry transition report. INVALID_EVENT deliberately groups malformed JSON,
wrong field types and other bounded-profile failures; it does not prove a specific
root cause or distinguish a truncated attach fragment. No raw input is retained.
Counters publish in batches, including final cleanup on reader cancellation/failure.

A service-local recovery tracker counts the initial live session separately from
later returns to valid ESP32 events. Failed opens and repeated events do not count
as recoveries. Process-local aggregate counters survive a service Stop/start, but
a newly started service begins a fresh recovery baseline; process death/update
resets all counters. These counts do not prove intentional physical cycles or the
20-second deadline; timestamps and observed physical operations are still needed.
USB disappearance is reported separately when Android's device list confirms it.
If still listed at failure, the report says USB I/O failed (device still listed),
without guessing the underlying cause. Rejection categories and recovery counters
are diagnostic API additions; accepted v1 input and detector rules are unchanged.
No firmware/schema/Python changes or new dependencies in this revision.

Software and phone results for the revision will be recorded in IMPLEMENTATION_STATUS.md.
Historical five successful recoveries remain a separate recorded batch; a new app
process will start at zero. The remaining 15-cycle acceptance is still pending.

Revision v2 software verification: same full Windows command above, BUILD SUCCESSFUL
in 42s (127 tasks: 35 executed, 92 up-to-date). 148 JVM tests (114 core, 34 simulation),
zero failures/errors; lint zero issues. Four added diagnostic tests cover fixed
encoding/framing/event rejection categories, first-vs-recovered state, failed attempts,
repeated events, 20 later live sessions and a fresh service baseline. Both app/test
APK installs returned Success. After manual unlock, updated offline UI check passed
on Samsung SM-A037U: Time: 5.248, OK (1 test), via the targeted instrumentation
command documented above. It verifies offline state, successful-reconnect UI and
v2 report fields. Live v2 report and remaining 15 physical cycles remain UNTESTED.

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


## Batched v4 follow-up

See A2_BATCHED_PHONE_VALIDATION.md for numeric finding evidence, per-connection
sequence diagnostics, matched mode ack, one bounded private saved report and the
passive firmware review. 175 JVM tests passed; build/lint passed. Phone file tests
OK (3 tests), 0.31 s; six existing UI checks passed, new toast-thread failure fixed,
expanded report UI check OK (1 test), 6.857 s. Saved report survived an actual app
process restart (hash comparison PASS). Original USB keep-awake restored/read 0.
No board flash or immediate cable swap. A2 hardware acceptance remains pending;
old rejections/findings are not explained by these offline checks. No commit/push.

## Receive race correction v5 (2026-11-15)

Later saved v4 evidence preserved before update: 14260 rows, 6 JSON_SYNTAX
rejections, 0 findings, last-connection two missing sequence positions. An independent
receive-timeout cancellation race was reproduced with virtual time and corrected
using select. Full JVM suite: 180 tests, zero failures/errors; build/lint passed.
Installed v5; targeted UI OK (1 test), 7.205 s; keep-awake restored/read 0.
No board/firmware changes or immediate physical cycles. Exact field failure cause
and post-fix live behavior remain UNVERIFIED. See A2_RECEIVE_RACE_2026-11-15.md.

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
