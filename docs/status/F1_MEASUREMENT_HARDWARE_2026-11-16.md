# F1-M hardware continuation — 2026-11-16

Status: board flash and partial Windows observation verified; phone measured-stream
acceptance pending. Historical software/phone UI checks are in
F1_MEASUREMENT_2026-11-16.md. Work remains scoped to F1-M. No commit/push.

## Flash

Windows enumerated the native USB interface VID303A/PID1001 on COM5. With repo
PLATFORMIO_CORE_DIR=.pio and telemetry disabled, ran:

```text
tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3 -t upload --upload-port COM5
Hash of data verified.
Hard resetting via RTS pin...
[SUCCESS] Took 8.28 seconds
```

One flash only; no eFuse/security provisioning, attack transmission or USB HID.
Captured hello independently reported fw 0.3.0. No production source changes in
this hardware continuation. Phone app already installed/tested in preceding turn.

## First capture: failure retained, not a clean pass

Local ignored probe artifacts/a2/f1m-hardware-probe.py exercised only ping,
set_channel_mode fixed ch6 and hop. Raw AP data stays ignored in
lab/recordings/f1m-030-windows-01.ndjson; numeric result is in
lab/results/f1m-030-windows-01.json. Reported host duration 105.378 s;
sensor duration spans 174.003 s because pre-reader buffered events were included.

407 valid rows, one invalid final row; 24 missing sequence positions in one jump
from seq107 to seq132 before ping ack seq158. No resets/duplicates/missing seq or
timestamp regressions. The final invalid row is a one-byte partial tail from the
probe stopping mid-row. The first probe appended a newline to that tail; it must
not be represented as an untouched raw recording or a demonstrated firmware JSON
defect. The failed probe exited 1 and remains preserved.

271 measured samples, zero legacy; 1000..1001 ms windows. Ping/fixed/hop acked.
68 rate samples while fixed, all ch6. Hopping samples cover channels1..11.
Maximum reported normalized deauth rate8 is not comparable proof that old
readings were false positives: RF conditions/dwell differ and no frame ground truth
was collected. 14 heartbeats and 118 passive AP reports observed. Post-warmup heap
11 samples all296532 bytes (small sample, not a leak/reliability proof).

Last heartbeat counters: rx_invalid0, rx_other_channel0, paused_ms28472,
discarded_windows7, tx_oversize0, tx_backpressure24, tx_short_write0, channel_errors0.
The 24 backpressure skips match the pre-ping gap; cumulative boot totals must not
be equated to steady reader losses. Passive pauses and scan/mode-discarded partial
windows are intentional coverage limits, not continuous RF observation.

## Corrected steady capture

Second local ignored probe artifacts/a2/f1m-steady-probe.py keeps pre-ping bytes
separately and starts its validation recording at the new ping acknowledgement.
It runs 75 s and drains to a complete newline with a bounded timeout; no invented
terminator. Same board connection, no second flash. Pre-reader gap/partial evidence
from the first capture is not deleted or retrospectively treated as successful.
Final results are recorded in IMPLEMENTATION_STATUS.md.

Steady result: 75.201 s host, 74.247 s sensor, 212/212 valid rows, no malformed
rows, sequence gaps/resets/duplicates/missing seq, wrong source or time regressions;
basicPass=true, probe exited0. 140 measured samples (70 deauth/70 beacon), zero
legacy, duration1000..1001 ms; 8 heartbeats,63 AP reports,1 ping ack.
Between first/last heartbeat, paused_ms increased2740 and discarded_windows2;
TX oversize/backpressure/short-write, channel_errors, RX invalid/other-channel
deltas all0. Last backpressure total21 is boot-cumulative, not21 steady losses.
Two post-60s heap samples both296532 bytes: limited evidence only.

The pre-ping sidecar contains a NEW fw0.3.0 hello at ts718 seq0. Diagnostic totals
are lower than the first probe's later boot totals. A board restart occurred
between the two probe sessions; its cause is UNVERIFIED (serial-control effects
are a possibility, not a conclusion). Do not combine these as one continuous run
or assert no resets outside the steady validation interval. No second flash or
manual cable change occurred. Root cause of this inter-session restart and old
intermittent JSON issues remain open. Future phone check must retain any startup/
reconnect/rollback evidence rather than equating the new boot with an attack.

## Remaining phone check

After Windows checks complete and the serial port is closed, move ESP32 USB-OTG
to the updated phone. USB-UART unused. Allow USB, Connect sensor, leave connected
>=5 min, then Copy current report. Need measured samples >0, legacy0 for this fresh
service run, window/subtype/firmware numeric metadata present, and no unexplained
receiver errors. Counters are boot-cumulative; pre-host/closed-port backpressure
may already be nonzero. Compare heartbeat snapshots/deltas and preserve failures;
do not require boot totals to be zero or mistake them for this phone session.
This is not full A2 reconnect acceptance or F2 baseline/attack validation.
