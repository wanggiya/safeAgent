# F1-M measured passive windows — 2026-11-16

Latest continuation: fw0.3.0 flashed once and short Windows steady measurement
check passed. Phone app installed and offline UI checked; phone measured sensor
session still pending. Initial failed capture and inter-probe restart cause are
retained/UNVERIFIED. See F1_MEASUREMENT_HARDWARE_2026-11-16.md. Earlier software-phase
statements below describe their original verification time.

Status: DONE-UNTESTED (software verified; hardware not flashed/tested). One card,
F1-M, following the A2 v6 review. A2 acceptance, F2 baseline tuning and A3 grouping
remain separate. No device connection, app installation, flash, commit or push.

Continuation: updated app installation returned Success on the Samsung phone.
Before install, saved its later v6 report to ignored
artifacts/a2/pre-f1m-phone-report-2026-11-16.txt: 2949 valid events, no rejections or
sequence anomalies, 56 heuristic triggers, one connection/one final disconnect,
324284 bytes read/enqueued/delivered with balanced framing and no recorded queue
loss. This supersedes the earlier 2662-event live snapshot, not a new independent
run or proof of reliability. Matching device-test APK build passed in 22 s,
75 tasks (4 executed, 71 up-to-date). Matching test APK installed successfully;
direct instrumentation PhoneDemoUiTest#liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation
returned `Time: 7.791`, `OK (1 test)`. Covers offline/report controls, not RF sensing.
Temporary USB stay-awake restored to original 0 and read back 0; app reopened.
Firmware
still not flashed. Historical offline-only statements below refer to the initial
software phase, not this subsequent phone installation.

## Contract and implementation

Schema first: additive optional v1 `data.measurement` for deauth_rate/beacon_rate.
Fields window_ms (1..UINT32_MAX), count (0..UINT32_MAX), and for deauth only required
deauth_count/disassoc_count. Deauth count equals subtype sum. per_s equals integer
floor(count*1000/window_ms), using overflow-safe arithmetic. JSON Schema enforces
types/ranges/subtype presence; both receivers and the offline validator additionally
enforce the arithmetic. A present inconsistent profile is rejected, not downgraded
to legacy. Metadata-free legacy v1 stays accepted and explicitly approximate.
Old receivers ignore optional metadata; only updated receivers enforce consistency.
No existing fixture expectation or detector threshold/cooldown changed. One new
synthetic fixture has expected deauth_flood and beacon_flood; no real-baseline claim.

Firmware 0.3.0 uses a platform-independent measurement.h for validation, counts,
normalization and explicit window begin/close. Callback checks management header
version/type, RX state zero, minimum header+body+FCS length (30 deauth/disassoc,
40 beacon), and SDK received channel against the active window. Other-channel and
invalid observations are counted separately. Retries remain observations, not
unique frames. No identifiers, payload retention, injection or new command exists.
No parsing beyond the fixed frame-control byte is needed.

Callback/main access is serialized by the existing counterMux. Close atomically
stops counting and snapshots elapsed millis; send time, channel transitions and
passive scans are explicit pauses. Only successfully selected channels begin a
window. Old-channel callbacks are excluded; mode changes/scan boundaries discard
unfinished windows and increment discarded_windows. Failed channel/radio operations
increment channel_errors; a mode ack is emitted only after successful setup.
After a failure no normal zero-rate samples are emitted while the window is inactive.
No calibrated reception coverage claim: callback latency, radio/SDK losses and
millisecond quantization remain. Helpers handle one millis rollover, not a pause
lasting more than a full 32-bit clock period. uint32 counters saturate; paused_ms
is accumulated as uint64. Scan/command-discarded partial windows are deliberately
not treated as ordinary full samples.

Heartbeat diagnostics are cumulative since sensor boot: rx_invalid,
rx_other_channel, paused_ms, discarded_windows, tx_oversize, tx_backpressure,
tx_short_write, channel_errors. They are last-heartbeat snapshots, not per-session
deltas or exhaustive loss accounting. TX skips retain consumed seq; short writes
are counted and followed by a best-effort newline. This cannot guarantee delivery
or repair a partial event and does not prove the old JSON failure root cause.

Core SensorMeasurement / Python measurement validate the same profile. Existing
detectors consume normalized per_s; thresholds stay unchanged. Whole-rate flooring
can affect borderline samples versus old raw counts; F2 tuning is deferred.
SensorTelemetry projects fixed numeric metadata and diagnostic keys into the
existing private phone report; no new Android module, SDK, permission or dependency.
Measured/legacy sample counters show whether new firmware metadata was received.
These RF measurement limits remain separate from USB session quality: clean USB
delivery alone cannot establish continuous RF coverage or an attack verdict.

## Verification actually run

Windows, repository root:

```text
g++ -std=c++17 -Wall -Wextra -Werror -I firmware/esp32s3/include firmware/esp32s3/test/native/measurement_test.cpp -o artifacts/a2/measurement_test.exe
artifacts/a2/measurement_test.exe
PASS: classification, lengths, RX errors, channels, retries, saturation, normalized duration, pause/resume, channel transitions, timer rollover
```

Compiler used: D:/cod_Ins/mingw/ucrt64/bin/g++.exe. Fixtures only in memory; no
radio hardware/transmission. Not an SDK callback scheduling or USB hardware test.

With PLATFORMIO_CORE_DIR set to repository `.pio` and telemetry disabled:

```text
tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3
[SUCCESS] Took 5.72 seconds
RAM 44760 / 327680 bytes; Flash 696037 / 3342336 bytes
```

Windows, from android:

```text
gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug --console=plain --no-daemon
BUILD SUCCESSFUL in 1m 19s
100 actionable tasks: 31 executed, 69 up-to-date
```

JUnit XML: 258 tests, zero failures/errors (224 core, 34 simulation). Includes
legacy fixtures, new measured fixture, 17 new shared decoder cases and a telemetry
projection/privacy test. WSL explicitly selects the quieter Ubuntu distro:

```text
wsl -d Ubuntu --exec bash -lc 'cd /mnt/e/wkspc/project/safeAgent/tools/host && .venv-wsl/bin/pytest -q'
160 passed in 2.09s
```

Initial refactor build caught a local Snapshot/window name shadow; renamed before
final successful firmware build. Temporary edit script needed explicit UTF-8 on
Windows; corrected. No failed check counted as passed. Phone UI/device tests not
run; new APK not installed. SDK receiver behavior, actual window timing, radio
counts, power and real TX/drop diagnostics remain UNTESTED on hardware.

## One later batched hardware validation

First connect phone to Windows and preserve its old private report before installing
`android/app/build/outputs/apk/debug/app-debug.apk` via `adb install -r`.
Run phone report/UI checks and restore any temporary wake setting. Then connect
ESP32 USB-OTG to Windows (phone can be disconnected). Confirm its current COM port;
do not assume COM5. With the same PLATFORMIO_CORE_DIR, flash once using:

```text
tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3 -t upload --upload-port COMx
```

Replace COMx with the verified board port. Use the Windows host capture/validator
from firmware README to verify fw 0.3.0 hello, valid measured rows, channel-mode
acks, duration/count arithmetic and heartbeat counters. Do not generate attack
traffic. Preserve artifacts under ignored lab/recordings and lab/results.
Finally move the board USB-OTG to the phone once, allow USB, Connect sensor, and
copy a report after >=5 minutes (covers passive scans). Check measured samples >0,
legacy samples 0 for the fresh run, sane actual durations, separate subtype counts,
pause counters and any RX/TX/channel errors; preserve the first failure immediately.
No clean-short-run reliability or confirmed-attack claim. Only after these checks
can F1-M hardware behavior be recorded as verified; A2's separate gates stay open.
