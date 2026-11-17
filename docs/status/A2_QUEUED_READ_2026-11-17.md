# A2 queued-read experiment — 2026-11-17

## Subsequent user Stop report

Final report after requested Stop: offline-stopped,one closed-session summary,
2377 valid events,0 rejected/findings/sequence anomalies/interruptions.1470 measured
rate samples/0 legacy. First valid timestamp338222680 to closed339001780 ms spans
779100 ms (12m59.100s). Stop transition339001763 ms precedes closed snapshot by17ms;
this is report timestamp ordering,not independently timed native cancellation.
No shutdown-incomplete/restart-blocked transition is shown. Supports one successful
real hardware stop/cleanup observation,not all cancellation/race/detach cases.

Serial read/enqueued/delivered367782 bytes each;no queue loss/closing discard/pending.
Framer2377 rows,payload365405+delimiters2377=367782,no discarded/pending bytes,
balanced. Last firmware heartbeat errors/TX/channel counters0;paused_ms35498,
discarded_windows27 (RF coverage gaps,not serialized-row loss). Zero findings is
not an attack-absence/protection verdict. This extends the earlier live snapshot
of the same run,not a second independent session or recovery. No reconnect tested.

A2 remains DOING; intermittent root cause/fix and full acceptance UNVERIFIED.
Do not request another blind soak or cycle for this batch. Next is Windows/Git
review with the phone; no board flash needed. No code/device operation,test rerun,
commit or push in this report-recording turn. Earlier UNTESTED statements below
describe their original pre-field scope and are superseded only for this one
short reception-and-Stop observation.

## Subsequent user-supplied real USB sample

v7 queued strategy confirmed in pasted report. Initial valid phone timestamp
338222680 to report338751634 ms:528954 ms (8m48.954s). One connection/no
interruptions;1625 valid events,0 rejected/findings,0 sequence anomalies or clock
rollbacks. 1006 measured rate samples/0 legacy; last window1000 ms. Deauth samples
503,max reported normalized per_s27; no sustained-rule finding is implied by that
single maximum. Hopping acknowledged. Quality NO_ANOMALIES_OBSERVED.

Serial read/enqueued/delivered250903 bytes each;0 queue loss/closing discard/pending.
Framer1625 rows,payload249278+delimiters1625=250903,no discard/pending,balanced.
Last firmware heartbeat rx_invalid/rx_other_channel/TX/channel errors all0,
paused_ms23239,discarded_windows18. Those pauses are explicit RF coverage limits.
No syntax shapes or closed sessions. This supports real queued reception for this
sample,not a proven fix for earlier intermittent faults or protection/attack absence.
Actual Stop/detach/native cancellation remain UNTESTED. Next bounded action is
one Stop check while leaving the cable attached; preserve the final report.
No code/device changes,tests rerun,flash,commit or push in this report-recording turn.
Earlier UNTESTED statements below describe pre-field verification time.

A2 remains DOING. Real ESP32-to-phone queued reads/root cause remain UNTESTED/
UNVERIFIED. This is an experiment, not a demonstrated fix for the two225-byte
malformed rows/six gaps. No firmware/schema/threshold/model/permission/dependency
change; pinned USB library remains3.9.0. No flash,commit or push.

## Implementation

SensorService uses port.read(buffer,0), selecting pinned driver's queued
UsbRequest/requestWait path instead of periodic500ms bulkTransfer reads. Existing
core select-based idle checks,15s valid-event deadline,32x2048-byte queue,8192-byte
framer and strict decoding remain. Report v7 labels the strategy experimental;
wire protocol remains v1. No coroutine/requestWait timeout cancels selected bytes.

New app/sensor/QueuedSensorReader owns one blocking daemon reader and close action.
Returned data is copied before reuse. Nonblocking bounded delivery and numeric
accounting remain; external exception messages never enter status. Stop starts
one daemon close worker before waiting for completion, using one shared monotonic
2s caller budget. Port close cancels queued request; connection.close runs in finally.
If native code stalls, threads are not force-killed: a process-wide lease prevents
replacement readers until both workers finish. Failed shutdown/retry blocking is
recorded in transitions; repeated worker accumulation is prevented. Stop is
idempotent. USB ownership stays in app, core remains Android-free.

A late returned chunk rejected by the closing queue is discardedOnClose, not an
active queue loss. That counter includes both late-read and queued shutdown discards;
pendingEstimate remains approximate. A timeout can leave later native completion
outside the final snapshot: do not treat incomplete shutdown as a reliable ledger.
SDK/native delivery and hardware cancel behavior are still unverified.

## Verification

Five Android SIMULATION tests run real threads with fake transport: blocked read
closed before join/idempotence; copied chunks/read error; stalled close with bounded
wait and replacement blocking/release; invalid read length; stop-before-start.
They do not test USB/kernel/ESP32. Updated main UI asserts v7/experimental strategy.
Saved-report/main UI/simulation/posture navigation checks are batched with them.

Windows android:

```text
gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
BUILD SUCCESSFUL in 1m 43s
127 actionable tasks: 20 executed, 107 up-to-date
```

261 JVM XML cases,zero failures/errors; core/simulation tasks up-to-date. Python/
firmware tests not repeated because their code/contracts were unchanged.
Pre-update saved report preserved in ignored artifacts/a2/pre-v7-20261117-132138.txt:
11636 events,2 rejected,6 missing positions,one final disconnect. Both installs
returned Success; test APK timestamp later than final test source edit. No data clear.
Device test result/restored wake setting are recorded in IMPLEMENTATION_STATUS.

Samsung SM-A037U / Android13 direct instrumentation:

```text
adb shell am instrument -w -r -e class dev.phonedefender.app.sensor.QueuedSensorReaderTest,dev.phonedefender.app.sensor.SensorReportStoreTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
Time: 89.09
OK (17 tests)
```

Five fake-transport lifecycle,three saved-file,nine UI tests passed. Original USB
wake setting0 restored/read back0;MainActivity reopened. git diff --check passed.
ESP32 disconnected throughout; actual queued USB delivery/Stop/detach still UNTESTED.

## Next connection change

After tests/wake restoration, move phone from Windows to ESP32 USB-OTG once;
USB-UART unused. Connect sensor/allow USB. Verify v7/experimental queued strategy
and measured samples growing,zero legacy. Copy report after a short5-minute
functional check,or immediately on DEGRADED/offline/error. Preserve sequence,
byte/framing,firmware and shutdown transitions. Do not extend blindly or demand
replug cycles. A clean short sample is not a reliability/root-cause pass. Actual
Stop/detach/cancel on hardware remains UNTESTED until observed. No firmware flash.
