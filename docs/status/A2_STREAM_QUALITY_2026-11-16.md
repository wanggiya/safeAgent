# A2 stream-quality diagnostics — 2026-11-16

A2 remains DOING. This update adds diagnostic attribution, not a demonstrated fix
for every field rejection or sequence gap. No firmware, wire schema, radio rule
threshold, permission or dependency change. No ESP32 write, commit or push.

## Preserved evidence

Before installing v6, retrieved the phone's private saved v5 snapshot to ignored
`artifacts/a2/pre-v6-report-2026-11-16.txt`. It is later than the pasted live report:
30441 valid events, 5 JSON_SYNTAX rejections, 220 DEAUTH_FLOOD heuristic firings;
one connection, one interruption and zero recoveries. Last-session missing sequence
positions reached 373, versus 361 in the earlier live snapshot. This final unplug
is consistent with moving the phone to Windows. No rejected row bytes were retained.
Heuristic firings are not confirmed attacks or distinct incidents.

## Implementation and boundaries

Pure Kotlin `core/radio/SensorStreamQuality.kt` owns byte/frame snapshots, quality
assessment and content-free syntax shape inspection. Android's `SensorService`
collects these at the serial API, queue, framer and decoder boundaries. Status,
Compose panel and private saved report expose them. No new module is required.

Quality is WAITING, NO_ANOMALIES_OBSERVED or DEGRADED. Known rejected rows, sequence
anomalies, clock rollback or explicit phone queue loss make the connection DEGRADED
until it closes. A new connection starts a new assessment. This is data quality,
not a security verdict. Valid rows continue through existing deterministic rules;
numeric finding entries include the quality observed at their trigger. No model
or enforcement path is introduced.

Byte counters begin at bytes returned by Android's serial API. They distinguish
read/enqueued/delivered, failed enqueue, undelivered while active and discarded on
close. Closing discards alone do not assert queue failure. Counters are individually
atomic; a concurrent snapshot can be temporarily unbalanced. Pending is an estimate,
not a loss verdict. These counters cannot prove firmware or USB-driver delivery.

Framing accounts for payload, delimiters, oversize discard, partial tail discarded
on close and pending bytes. Existing framing limits and decoder acceptance remain
unchanged. JSON_SYNTAX adds only failure stage, bounded structural counts/booleans
and coarse boundary classes. No raw row, identifier, string value, hash or exception
message is retained. Shape metadata cannot reconstruct a bad row or establish its
origin. Rejection/stage counts are process-local totals; telemetry/quality and
current ledgers describe the current/last connection. Last 20 syntax shapes and
last 8 closed-session numeric summaries are retained, so a retry does not erase the
only accounting for a failed connection. Existing private report size cap remains.

Report v6 is a diagnostic text version; protocol v1 and shared fixtures are unchanged.
The next hardware investigation should use these counters before selecting a fix.
The known firmware emit-skip/unchecked-write possibilities remain hypotheses.

## Verification

Windows, from `android`:

```text
.\gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
BUILD SUCCESSFUL in 1m 9s
127 actionable tasks: 35 executed, 92 up-to-date
```

JUnit XML: 235 tests (201 core, 34 simulation), zero failures/errors. Seven new
tests cover quality flags, queue closing accounting, frame byte conservation,
oversize recovery, syntax stages and content-free structural metadata. Existing
shared decoder/rule/fixture tests passed.

WSL, from `tools/host`: `.venv-wsl/bin/pytest -q`:
`136 passed in 1.04s`.

Final app build after bounded closed-session history:

```text
.\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --console=plain --no-daemon
BUILD SUCCESSFUL in 42s
123 actionable tasks: 16 executed, 107 up-to-date
```

Both app and test APK installs returned Success on Samsung SM-A037U / Android 13.
Direct instrumentation:
`adb shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`
returned `Time: 84.309`, `OK (9 tests)`. Original stay-awake setting 0 was restored
and read back as 0; MainActivity reopened. ESP32 remained disconnected throughout.
The quality UI fixture is explicitly labelled SIMULATION, not live sensor evidence.
At installation time, real v6 ESP32-to-phone stream was UNTESTED. A subsequent
user-supplied 15-minute clean observed sample is documented in
A2_V6_RADIO_REVIEW_2026-11-16.md; root-cause attribution remains UNVERIFIED.
No further blind long soak is requested at this stage.

For a future authorized hardware check, install this APK once, move the phone from
Windows to ESP32 USB-OTG once, tap Connect sensor and preserve the report if a
rejection/gap occurs. Do not interpret a clean short sample as a reliability proof.
