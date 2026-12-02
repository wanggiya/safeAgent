# A2 v6 field sample and radio evidence review — 2026-11-16

Scope: A2 evidence interpretation and offline replay review. A2 remains DOING.
No production code, threshold, protocol schema, firmware or phone installation
change in this review. No board connection, flash, new dependency, commit or push.

## User-supplied v6 hardware evidence

Initial valid phone timestamp 283915436 ms; report 284815545 ms: 900109 ms
(15 min 0.109 s) between these app timestamps. One connection, zero interruptions,
2662 valid events, zero rejections. Samples 2662; missing seq, missing positions,
duplicates, older seq and clock rollbacks all zero. Hopping acknowledged.

Serial API read/enqueued/delivered each 293014 bytes; enqueue rejected, active
undelivered, closing discard and pending each zero. Framer input 293014, complete
rows 2662, payload 290352, delimiters 2662, no oversize/partial/pending bytes;
balanced=true. Quality NO_ANOMALIES_OBSERVED; no syntax stages/shapes or closed
sessions. This supports clean observed delivery in this sample, not a fix for the
earlier intermittent failures, independent continuous observation or full acceptance.

853 deauth samples, maximum reported count 42, last channel 6 count 19. 47
DEAUTH_FLOOD firings; last finding 284790008 ms. Last 20 numeric evidence entries
were on channels 5/6/7, each with three counts >=10, all carrying quality
NO_ANOMALIES_OBSERVED. No raw radio frames or complete input event trace supplied.
These are rule activations, not 47 confirmed attacks, distinct incidents or proven
false positives. Balanced transport does not validate radio measurement semantics.

## Source review

Firmware `src/main.cpp` sniffer only accepts SDK WIFI_PKT_MGMT, then reads subtype
from the first payload byte. 0x0C and 0x0A share deauthCount; 0x08 increments
beaconCount. Thus `deauth_rate` is a combined deauthentication/disassociation
observation count, not separate deauthentication evidence. The subtype mapping
alone supplies no proof of malicious intent, affected AP or effect on this phone.

The callback checks only sig_len >=1; it does not check receive error state,
complete frame length, frame-control version/type bits or received channel. SDK
metadata exposes received channel, RX state (0 indicates no error), and packet
length including FCS. See Espressif's
[ESP-IDF 4.4 ESP32-S3 Wi-Fi API](https://docs.espressif.com/projects/esp-idf/en/release-v4.4/esp32s3/api-reference/network/esp_wifi.html).
Those omitted checks are validation gaps, not proof that this sample contained
bad frames. No raw frames were recorded, so no misclassification is established.
Retries are counted as observations; there is no unique-frame/incident claim.

Counters are snapshotted/reset under counterMux, but emissions and subsequent
channel changes occur outside that lock while sensing continues. Frames arriving
between reset and channel switch can enter the next window under the previous
channel; fixed-channel commands also change curCh without resetting the counters.
The callback does not bin by rx_ctrl.channel. This is a source-level opportunity
for mixed-channel windows, not demonstrated attribution for the field counts.
esp_wifi_set_channel return codes are not checked, so an acknowledged request is
not independent measurement of actual reception channel.

`per_s` currently carries the raw counter once loop elapsed time reaches >=1000
ms. It is not divided by measured elapsed time. Serial backpressure/loop work can
extend a window; the callback remains active during emit. Passive scans stop
promiscuous sensing and reset counters/lastRate afterward. Scans therefore create
observation blind spots; contiguous seq does not prove continuous RF coverage.
The report has no per-window dwell duration, RX errors or separate subtype counts.
Do not use these numbers as calibrated one-second rates or infer continuous
same-channel activity while hopping. This review does not quantify these effects.

## Detector behavior verified by synthetic replay

Kotlin DeauthFloodRule and Python mirror keep per-channel samples >=10. A lower
sample on that same channel clears evidence; another channel's quiet sample does
not. Three samples within an inclusive 60000 ms produce a finding, then clear that
channel's evidence. There is no deauth cooldown or incident grouping. This differs
from BeaconFloodRule's cooldown and is not a transport duplicate in itself.

Four new SIMULATION-only shared cases in protocol/radio-rule-cases.json exercise:

- Nine high samples on channel 6: firings at samples 3, 6 and 9. One sustained
  synthetic period can therefore produce three finding records.
- Three high visits to channel 6 at 0/11/22 seconds, interleaved with quiet channel
  7: one trigger. Unobserved time between visits is not confirmed high activity.
- A quiet same-channel visit clears earlier high evidence: no trigger.
- Three high visits at 0/31/62 seconds exceed the window: no trigger.

These cases verify current behavior without changing acceptance or expected.json.
They cannot replay the exact 47 firings because the full field input is unavailable.
No thresholds were raised and repeated triggers were not hidden.

## Next decisions and validation boundary

Keep v6 installed; no further cable cycles needed for this review. A2 acceptance
and intermittent JSON/sequence-gap attribution remain open. F2 baseline tuning and
A3 incident grouping are separate cards; neither is implemented here.

Before tuning real thresholds, a future firmware measurement card should define
actual window/dwell duration, channel attribution, subtype/error counters and
drop accounting in the schema first, then update firmware/host/core together.
Reset/close windows on mode changes and check channel-operation outcomes. Test
classification with offline malformed/valid receive fixtures, time extensions and
channel transitions; build before any single batched hardware flash/check. Keep
receive-only and do not capture payloads or add transmission commands.

Notification/incident grouping belongs in A3/A6: retain trigger counts/evidence,
group related observations with a documented quiet/rearm policy, and distinguish
observed elevated management traffic from confirmed attacks. Do not silently add
a cooldown to suppress evidence in A2.

Verification commands/results are recorded in IMPLEMENTATION_STATUS.md.

Final Windows command, from android:

```text
gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" :core:test :simulation:test --console=plain --no-daemon
BUILD SUCCESSFUL in 15s
8 actionable tasks: 2 executed, 6 up-to-date
```

XML totals: 239 tests, zero failures/errors (205 core, 34 simulation; simulation
task up-to-date). WSL from tools/host `.venv-wsl/bin/pytest -q`:
`140 passed in 1.19s`. Four added cases pass both shared replay harnesses; original
fixture expectations unchanged. git diff --check passed. Initial data-generation
wrapper/collection error and local daemon socket/property-quoting failures were
corrected before these final results; see IMPLEMENTATION_STATUS. No production
source changed, so app build/lint/device tests and firmware build were not repeated.
