# F1 sensor firmware validation

Status: DONE, 2026-11-14. Bring-up began 2026-11-13; corrected firmware passed the full-hour gate.

## Final F1 acceptance

Firmware 0.2.2 on the connected ESP32-S3 N8R8 passed a fresh continuous recording:

| Metric | Verified result |
| --- | --- |
| Host recording duration | 3605.376 seconds |
| Sensor uptime span | 3604.878 seconds |
| Bytes / lines | 1157767 / 10459 |
| Schema-valid / invalid | 10459 / 0 |
| Sequence gaps / resets or duplicates / missing sequence | 0 / 0 / 0 |
| Timestamp regressions / wrong source | 0 / 0 |
| Events | hello 1, ack 1, AP 3367, deauth-rate 3365, beacon-rate 3365, heartbeat 360 |
| Heap after 60 s warmup | 355 samples, first/last/min/max all 296724 bytes |
| Heap endpoint loss / observed range | 0 / 0 bytes |
| Acceptance | passed=true, failedChecks=[]; recorder and validator exited 0 |

Exact final commands from repository root, after resetting the already-flashed board into its firmware:

    tools/host/.venv-win/Scripts/python.exe -m cyberguard.capture --serial COM5 --seconds 3605 --log lab/recordings/f1-soak-02.ndjson --report lab/results/f1/soak-capture-02.json --stop-file lab/results/f1/stop-soak-02
    tools/host/.venv-win/Scripts/python.exe -m cyberguard.validate lab/recordings/f1-soak-02.ndjson --hardware --min-seconds 3600 --report lab/results/f1/soak-validation-02.json

The second recording continued in the background during a conversation interruption; it was not
restarted or extended. No stop file was applied. Full raw recording, capture/validation reports and
the failed first run remain local and git-ignored. Earlier failed runs below are historical, not erased.

Uploaded firmware binary: 694624 bytes, SHA-256
`37bc77d453c4d1471dd0d9baf4b850ad9d2d891f5d8029f4b4e6dd038f8fe575`.
Local manifest: lab/results/f1/firmware-manifest.json. Host tests: 44 passed; build/upload and
minimal command checks passed as detailed below. No Kotlin rule/schema change or new runtime
dependency was introduced; no Android/Kotlin rerun is claimed. No commit or push performed.

Limits: one board, one environment, one clean hour. This does not prove no slow memory leak,
accurate attack detection, reconnect reliability, lossless operation under every load, or absence of
over-the-air transmissions measured with independent equipment. Passive scan blind periods and the
64-result AP report cap remain. Separate command-session gaps remain documented below. Phone/ESP32
integration, button/LED pins and phone OTG power remain UNVERIFIED for their later cards.

## Bring-up history: first long recording failed; buffering correction

The first long recording on firmware 0.2.1 was NOT a pass. At sensor uptime ~2611.5 s, during
an AP-report burst, line 7421 was malformed and the next valid sequence jumped from 7419 to 7425.
That is five missing sequence positions. The recorder was stopped after detection; final file
contains 7735 lines, 7733 valid, two invalid, five sequence gaps and 2728.905 seconds sensor span.
One invalid line is the original mid-stream corruption; the other is a trailing partial line caused
by forced interruption. Both remain in the raw recording. Heap stayed 297756 bytes across 267
post-warmup samples; stable heap does not override the stream/duration failure.

Evidence: lab/recordings/f1-soak-01.ndjson and lab/results/f1/soak-validation-01.json. Forced interruption
ended the process before its capture-summary cleanup, so no successful capture summary is claimed.
There were no detected reboots or timestamp regressions. The precise external trigger is unproven.

Source inspection of the pinned Arduino HWCDC driver found a default 256-byte TX ring and a path
which discards queued bytes when a host is classified disconnected. The observed burst corruption is
consistent with backpressure, not proof of the exact internal path. Firmware 0.2.2 now serializes each
bounded 1024-byte JSON frame before one write, waits up to 1000 ms for queue space, uses a 16384-byte
TX ring, and caps each AP-report burst at 64 results. A whole event skipped after a timeout still
consumes its sequence number, so the unchanged validator will detect it. No missing data is hidden.
RX ring is 512 bytes to allow rejecting a command beyond the 256-byte application limit.

The Windows recorder now requests a 65536-byte RX buffer. It finishes the current line at normal
duration expiry (bounded two-second grace), and supports `--stop-file` for graceful early interruption;
an interrupted capture cannot pass. Raw data is still preserved and never silently trimmed.
Firmware rebuild PASSED (6.35 seconds before the additional RX-ring setting); host tests still
PASSED: 44 in 0.27 seconds. Corrected hardware smoke/new full-hour results remain pending below.

### Corrected hardware smoke and commands

FW 0.2.2 build/upload PASSED in 11.51 s, region hashes verified. Static sizes: RAM 44696/327680,
flash 694265/3342336 bytes. Fresh 95.002-second recording (94.641 s sensor span) PASSED: 281/281
valid lines, no gaps/resets/missing seq/clock regressions; hello 1, ack 1, AP 93, deauth-rate 89,
beacon-rate 88, heartbeat 9. Four post-warmup heap samples were all 296724 bytes.
Evidence: f1-smoke-02.ndjson in ignored lab/recordings and smoke-{capture,validation}-02.json in lab/results/f1.

Real command checks PASSED: ping acknowledgement; malformed JSON, 300-byte oversized input,
unknown command and invalid fixed channel rejected; fixed channel 6 acknowledged and all six
subsequent rate samples reported channel 6; hopping restored and acknowledged afterward.
Only existing minimal commands were used. Local evidence: lab/recordings/f1-commands-01.ndjson
and lab/results/f1/commands-summary-01.json. No new command or transmit capability was introduced.
Strict schema validation of the command transcript found 175/175 valid lines but 24 sequence gaps;
that separate recording is NOT continuity evidence. Its gap cause across separate port sessions is
unverified. Only the explicit command-response checks are marked passed. The new soak resets the
board first and must independently show zero gaps for its whole continuous recording.

A fresh 3605-second run on corrected firmware is being started in f1-soak-02.ndjson. The first
failed run remains preserved; no clean prefix is substituted for a full-hour pass. Full F1 acceptance
remains pending the new run's complete report.

## Scope and target

User identified ESP32-S3 N8R8 with USB-UART and USB-OTG ports; connected through USB-OTG to Windows.
Windows detected COM5, VID 0x303A / PID 0x1001, USB JTAG/serial interface, driver status OK.
Read-only esptool identification reported:

    Chip is ESP32-S3 (QFN56) (revision v0.2)
    Features: WiFi, BLE, Embedded PSRAM 8MB (AP_3v3)
    Crystal is 40MHz
    Detected flash size: 8MB

No unique board identifiers are stored here. Exact vendor/PCB, LED GPIOs and phone OTG power behavior
remain UNVERIFIED; P0-2 is a separate card. No eFuse, secure-boot or encryption changes are authorized
or performed. F1 work is passive sensing and minimal serial commands only.

## Changes before flashing

- Fixed the imported active AP scan to request passive scanning explicitly. No probe requests are
  requested by this firmware; over-the-air absence of transmissions is not independently measured.
- Limited this baseline to channels 1..11; fixed-channel mode scans only that selected channel.
- Protected callback counter exchange with a critical section. Rate windows/counters restart after
  scans so a scan interruption is not labelled as a normal one-second rate window.
- Pinned PlatformIO Core 6.1.18, Espressif32 6.12.0 (Arduino ESP32 2.0.17) and ArduinoJson 7.4.2 for
  reproducible initial hardware bring-up. Explicit C++17, 8 MB partition table and qio_opi PSRAM mode.
- Added dev-only jsonschema 4.25.1 for the F1 validator; pinned existing pyserial 3.5 and pytest 8.4.2.
  Replay/rules keep a stdlib-only runtime. PlatformIO and serial dependencies stay in an ignored venv.
- Added bounded offline NDJSON validation and finite raw serial capture. Raw bytes stay in ignored
  lab/recordings; aggregate reports/errors do not echo SSIDs, MACs or sensor-provided text. Capture
  calls no models or network tools. Existing rule behavior/schema/shared expected findings are unchanged.

## Verification so far

Windows Python 3.13, tools/host/.venv-win. Command from tools/host:

    .venv-win/Scripts/python.exe -m pytest -q

Actual output:

    44 passed in 0.55s

This includes original rule/shared-expected tests and new schema/continuity/malformed-recording checks.
quiet_baseline.ndjson deliberately includes three invalid rows; the validator rejects exactly those,
rather than editing the fixture or pretending the full recording is schema-valid. No Kotlin rule
change was made; Kotlin/Android tests are not rerun in F1.

Windows build from repository root:

    $env:PLATFORMIO_CORE_DIR = (Join-Path (Get-Location) '.pio')
    $env:PLATFORMIO_SETTING_ENABLE_TELEMETRY = 'No'
    tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3

Actual output:

    RAM: 13.3% (used 43672 bytes from 327680 bytes)
    Flash: 20.7% (used 693261 bytes from 3342336 bytes)
    [SUCCESS] Took 174.79 seconds

These are linker/static sizes, not measured runtime heap. The generic board banner says N8/no PSRAM;
the explicit qio_opi and BOARD_HAS_PSRAM overrides configure N8R8. Runtime hello still must confirm
PSRAM initialization. The platform resolved framework 3.20017.241212+sha.dcc1105b, esptool 4.9.0
and GCC 8.4.0+2021r2-patch5.

## Flash and smoke results

Upload to COM5 PASSED: esptool reported hash verification for each flashed region and
`[SUCCESS] Took 18.80 seconds`. No erase-all, eFuse, secure-boot or flash-encryption operation was used.
Firmware was flashed only to the confirmed ESP32-S3; the phone was disconnected from this workflow.

The 95-second capture PASSED (95.264 seconds wall time, 94.698 seconds sensor span):

| Metric | Result |
| --- | --- |
| Lines / valid / invalid | 295 / 295 / 0 |
| Sequence gaps / resets or duplicates / missing seq | 0 / 0 / 0 |
| Clock regressions / wrong source | 0 / 0 |
| Event counts | hello 1, ack 1, heartbeat 9, deauth_rate 89, beacon_rate 89, ap_seen 106 |
| Heap after warmup | 4 samples, all 297748 bytes; endpoint drop/range 0 / 0 |
| Startup | fw 0.2.1; board esp32s3-n8r8; seq 0; reported PSRAM 8386071 bytes |

The reported PSRAM value is the runtime allocator's total, not a claim of exactly 8388608 usable
bytes. The chip identification independently reported embedded 8 MB PSRAM.
Local evidence: lab/recordings/f1-smoke-01.ndjson and lab/results/f1/smoke-{capture,validation}-01.json.
Raw SSIDs/BSSIDs remain in the ignored recording. This short pass does NOT complete F1.

Historical first long run: lab/recordings/f1-soak-01.ndjson after an esptool read/reset of the
already-flashed firmware. It subsequently failed as recorded above. Full-hour acceptance remains
UNVERIFIED. Neither the phone nor a model/network connection is needed during capture.

## One-hour acceptance method

After the smoke check, record at least 3605 wall-clock seconds to allow an observed sensor span of
3600 seconds. Require valid UTF-8/JSON and canonical schema for every recorded line, ESP32 source,
sequence numbers with zero gaps/resets/duplicates, nondecreasing uptime, hello/heartbeat/rates/ap_seen.
After a 60-second warmup, the predeclared heap gate is at least two samples, <=4096 bytes endpoint
loss and <=8192 bytes observed range. Report all raw ranges/sample counts; passing this bounded
criterion does not prove absence of a slow leak. Passive scan interruptions are expected blind periods.

Commands from repository root (choose unused recording names; capture refuses overwrite):

    tools/host/.venv-win/Scripts/python.exe -m cyberguard.capture --serial COM5 --seconds 3605 --log lab/recordings/f1-soak-01.ndjson --report lab/results/f1/soak-capture-01.json
    tools/host/.venv-win/Scripts/python.exe -m cyberguard.validate lab/recordings/f1-soak-01.ndjson --hardware --min-seconds 3600 --report lab/results/f1/soak-validation-01.json

The finite capture sends only `ping` on opening the link, preserves raw bytes (no replacement decoding),
caps output at 64 MiB and fails on serial errors. Validator caps lines at 8192 bytes, drains oversized
lines, keeps bounded aggregate state and reports line numbers/reason codes without untrusted content.
Any serial drop, reboot, invalid line, missing event kind or failed heap/duration gate prevents F1 DONE.

No commit or push performed. The phone is not needed for these computer-to-ESP32 tests.
