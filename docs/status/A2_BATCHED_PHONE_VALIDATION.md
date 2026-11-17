# A2 batched phone diagnostics — 2026-11-14

Scope: finish A2 phone-side diagnostics in one update to reduce phone/laptop/board
swaps. A3 alert UI, A5 event persistence and firmware changes are outside this card.
The ESP32 can remain unplugged throughout software and offline phone checks.

## Diagnostic v4

- Numeric finding evidence: latest 20 entries, phone uptime, connection number,
  closed finding-kind enum, deauth channel/three trigger counts/threshold; beacon
  reported count; mixed-security AP count. SSIDs, BSSIDs, raw finding evidence and
  external summaries are not retained. Beacon threshold/channel are not invented
  when absent from the finding evidence. Arrays are capped at 16 numbers.
- Current/last connection telemetry: sample count, missing sequence fields,
  missing sequence positions, duplicate/older sequence numbers, uptime rollbacks,
  latest sensor uptime, deauth sample count/maximum and latest channel/count.
  New connections start fresh. Duplicate/older sequences do not advance the
  baseline; uptime rollback resets it. Gap totals saturate at Long.MAX_VALUE.
  These are observation counters, not authenticated delivery or physical-frame
  loss measurements. Generic event counters still count decoded rows, including
  duplicates; the telemetry explains this distinction.
- Mode acknowledgement is shown only when a valid ESP32 ack names the existing
  set_channel_mode command and agrees with the requested hop/fixed mode. Fixed
  channel comes from the bounded local request, not an echoed external string.
  Until an ack arrives, the mode remains requested. A malformed ack shape cannot
  cause an unsafe cast. This stream is unauthenticated, so an ack is not proof of
  sensor identity or independently verified radio configuration.
- One latest private report in app files/sensor-diagnostics.txt, using AtomicFile,
  capped at 128 KiB with bounded UTF-8 reads. Saves on monitoring state changes,
  at most once per 30 seconds in a continuous live session, and during orderly
  cleanup. Copy connection report also saves the current report. Writes run off
  the UI thread. A failed/oversized save does not replace the prior snapshot.
- Connection tools → Copy saved report reads the snapshot after reconnecting to
  Windows or restarting the app. It is labelled SAVED SNAPSHOT — may be stale.
  Saving is best effort: abrupt process/power loss can lose the last unsaved
  interval. Only one snapshot is retained; this is not a Room event archive.
  It is app-private and excluded from backup by the existing application policy.
  No cloud/network report upload or new dependencies were added.

Only the phone's private diagnostic file is written. Firmware, flash/NVS/eFuses
and the board filesystem are untouched. The existing RAM-only channel command
is still the sole sensor configuration request.

## Passive firmware source review, no flash

firmware/esp32s3/src/main.cpp currently checks management-packet classification
and sig_len >=1, then counts subtype 0x0C or 0x0A together. It does not explicitly
check rx_state, a complete management-frame structure or retry duplicates. This
is a source limitation, not evidence that erroneous frames reached this callback.
Espressif documents rx_state=0 as no receive error and sig_len as including FCS:
[ESP-IDF ESP32-S3 Wi-Fi reference](https://docs.espressif.com/projects/esp-idf/en/v4.4.7/esp32s3/api-reference/network/esp_wifi.html).

The loop copies raw counts after a nominal >=1000 ms interval and labels them
per_s without normalizing to the actual elapsed interval. USB backpressure or other
delays can extend intervals; no recorded sample proves that caused the findings.
Passive AP scans reset rate counters/windows. Hopping revisits channels, so the
three high samples accepted within 60 seconds are not necessarily three adjacent
one-second samples. Both legitimate disassociation and repeated elevated samples
can complicate interpretation. The reported six findings remain UNVERIFIED; do not
raise thresholds or change classification merely to make the count disappear.

Any receive-validation/window-normalization firmware change requires its own
review, tests and explicit later hardware validation. None was made here.

## Verification

Windows from android:

```text
gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
BUILD SUCCESSFUL in 1m 12s
127 actionable tasks: 37 executed, 90 up-to-date
```

175 JVM tests (141 core, 34 simulation), zero failures/errors. Four new tests
cover numeric evidence/identifier exclusion, bounded extraction, connection and
sequence lifetimes, duplicate/old samples and missing sequence baselines. Decoder,
rule acceptance and shared fixture expectations remain unchanged.

Both APK installs returned Success with install -r; no app data was cleared.
Direct instrumentation on Samsung SM-A037U / Android 13:

```text
adb shell am instrument -w -e class dev.phonedefender.app.sensor.SensorReportStoreTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
Time: 0.31
OK (3 tests)
```

File tests use a separate private test filename and clean only that file. They
verify a new store instance reads the saved snapshot, oversized writes preserve
the preceding snapshot, and oversized/invalid-UTF8 files are rejected.
Full UI suite result and restored USB keep-awake value: IMPLEMENTATION_STATUS.md.
An initial locked-screen guard skipped the suite before execution; temporary USB
keep-awake was subsequently enabled under prior approval to finish this batch.
No full combined Gradle app/Room run is implied by direct instrumentation.

## One later hardware session

Keep the phone on Windows until offline checks finish. Later, one phone-to-board
session can collect stable input, numeric findings, rejection codes, mode ack and
sequence diagnostics together. Do not perform another physical cycle just to
exercise a report button. Copy the current report before switching when practical;
otherwise retrieve the saved snapshot after reconnecting to Windows. For the
debug build, authorized ADB can read the sanitized file with:

```text
adb shell run-as dev.phonedefender.app cat files/sensor-diagnostics.txt
```

The actual ESP32 path, mode ack, periodic saves during a live service and reconnect
acceptance still need hardware testing. Synthetic/offline tests do not replace
physical USB cycles. Prior user reports remain separate historical evidence;
the two old rejected rows cannot be reconstructed or declared resolved.

No commit or push. A2 remains DOING until its hardware acceptance is complete.


## V4 final phone verification (2026-11-14)

Initial seven-UI run: Time: 70.264, six passed/one failed. New Copy report feedback
hit Can't toast on a thread that has not called Looper.prepare() after asynchronous
saving. Clipboard and toast now dispatch explicitly through Android's main Handler;
the failure is preserved here rather than reported as a clean original suite.

Final app build/lint: BUILD SUCCESSFUL in 59s; 123 tasks (13 executed, 110 up-to-date).
Updated app installed with Success. Targeted corrected UI test passed in 7.047 s.
The expanded saved-snapshot clipboard assertion was rebuilt with:
`gradlew.bat -PwithAndroid=true :app:assembleDebugAndroidTest --rerun-tasks --console=plain --no-daemon`:
BUILD SUCCESSFUL in 1m 3s; 75 actionable tasks: 75 executed.
Final expanded test: Time: 6.857, OK (1 test), using the targeted instrumentation
command from earlier A2 reports. It verifies current-report save, v4 report fields,
Connection tools and copying a stale-labelled saved snapshot to the clipboard.
All seven UI checks have passing results across separate runs, plus three file
tests; no single all-green seven-UI or combined app/Room run is claimed.

Actual process-restart check: SHA-256 of the private report was read through
`adb shell run-as dev.phonedefender.app sha256sum files/sensor-diagnostics.txt`;
`adb shell am force-stop dev.phonedefender.app`, then launch MainActivity, then
read its hash again. Output: Saved diagnostic snapshot survived actual app process
restart: PASS. This was an offline diagnostic snapshot, not a live sensor recording.
No app data was cleared. Original USB keep-awake was restored and read back as 0.
The app is reopened; no ESP32 connection or flash was needed for these checks.

JVM total remains 175 (141 core, 34 simulation), zero failures/errors. App/Room
storage implementation, Python, wire schema and firmware unchanged in this batch;
no additional Python/Room/firmware runs are claimed. No dependencies added, commit
or push. Actual live v4 numeric evidence, sequence counters, mode acknowledgement,
automatic periodic saves during sensor use, and complete reconnect acceptance remain
UNTESTED. The two old invalid events and six deauth heuristic firings are unresolved.
The next user-operated hardware session can collect these together; no immediate
cable swap or physical reconnect cycle is required to exercise report controls.
