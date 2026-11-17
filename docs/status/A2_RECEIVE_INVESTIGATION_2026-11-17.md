# A2 measured receive investigation — 2026-11-17

Scope: A2 preservation, offline fragmentation/preflight tests and pinned-source
review. No firmware, protocol, runtime acceptance, permission or dependency change.
No phone update, service restart, wake-setting change, board operation, commit/push.
A2 remains DOING; F1-M/F2/A3 acceptance not advanced by these probes.

## Preserved later phone evidence

Authorized ADB run-as read preserved the private report before any app modification:
ignored artifacts/a2/phone-measurement-2026-11-17-124010.txt. Phone authorized and
connected to Windows; ESP32 disconnected. Snapshot uptime293467042,11636 valid
events,2 syntax rejections,6 missing seq positions,0 findings; one connection and
one final disconnect. Same two225-byte PREFLIGHT shapes as the pasted report.
7426 measured rate samples/0 legacy. Last firmware heartbeat error/drop fields0;
paused_ms180040,discarded_windows133. Serial read/enqueued/delivered1819890 bytes
each,0 queue loss/discard; framer11638 rows=11636 valid+2 rejected,balanced.
Closed-session summary retained the counters. Later report is not an independent
new run or a successful additional reconnect. No bad row content was retained.

## Offline tests

SensorMeasuredFragmentationTest uses exclusively synthetic data:

1. Valid225-byte measured deauth events in two field orders, split at every byte
   boundary, retain exact original bytes and decode; framer accounting balances.
2. Escaped quotes/brackets/backslashes/control escapes and multibyte Unicode in an
   unknown data field survive chunk widths1,7,31,32,63,64,65,225,226,512,2048,
   including split CRLF. No validation relaxation.
3. Deliberately replacing a quote in each of two synthetic225-byte rows and
   omitting four other rows before the simulated serial API reproduces two
   PREFLIGHT rejections with the reported shape,6 missing positions and fully
   balanced phone counters. This is a counter-boundary demonstration, NOT a
   reproduction of the actual device defect or a claim USB replaced a quote.

First attempted synthetic generator tried same-offset splices of reordered rows;
none matched the target shape and the test failed NoSuchElementException. Replaced
that speculative generator with explicit labelled corruption+omission; the failure
was in the test hypothesis, not a discovered runtime defect. Never infer the field
byte-loss amount or mechanism from the final illustrative fixture.

## Source boundaries and hypotheses

App uses pinned usb-serial-for-android3.9.0, port.read(buffer,500). The exact
[v3.9.0 CommonUsbSerialPort source](https://github.com/mik3y/usb-serial-for-android/blob/v3.9.0/usbSerialForAndroid/src/main/java/com/hoho/android/usbserial/driver/CommonUsbSerialPort.java)
routes nonzero read timeouts through bulkTransfer. Its comments document data-loss
risk under short-timeout/high-throughput conditions, with observations up to200ms;
our500ms passive workload is different. It maps negative read results to0 after
connection checking. Thus actual partial-transfer loss below returned byte counts
is a hypothesis, not demonstrated by this phone report. Timeout0 uses queued
UsbRequest/requestWait instead. Do not switch one number blindly: our service
currently joins the reader before closing the port, which would risk hanging a
blocking read. Any adapter change needs explicit close-before-join teardown,
bounded cancellation/idle handling and lifecycle tests first. Do not replace this
with a coroutine timeout cancelling selected data (the earlier reproduced race).

Pinned Arduino-ESP32 2.0.17 local source:
`.pio/packages/framework-arduinoespressif32/cores/esp32/HWCDC.cpp`, functions write,
flushTXBuffer and availableForWrite. In disconnected buffering paths write can
return the requested size while lower-level ring operations manage/replace queued
data. The app's whole-line free-space check reduces exposure; it is not proof
that this path ran or caused field corruption. Lower-level losses would not all
be measured by firmware's short-write counter. SDK queue behavior, Android USB
completion and parser behavior remain distinct boundaries. Neither side is cleared
or blamed by balanced application counters.

No production defect reproduced in preflight/framer in these probes. They are not
exhaustive JSON, kernel/USB scheduling or hardware tests. Strict decoder still
rejects malformed input. Sensor syntax metadata describes its scanner's view,
not the original source text or location of corruption.

## Next bounded investigation

Keep phone on Windows; no new soak/reflash/cable cycles. A targeted Android read
adapter experiment could compare a queued request path with current timed reads,
with close/cancellation tests before real sensor use. Keep this hypothesis-driven
change separate from claiming field root cause. More unstructured long captures
or higher detector thresholds do not resolve delivery. Preserve this unresolved
status in any later Git review. Test results are in IMPLEMENTATION_STATUS.md.

Final Windows android command:

```text
gradlew.bat "-Djava.net.preferIPv4Stack=true" "-Pkotlin.compiler.execution.strategy=in-process" :core:test :simulation:test --console=plain --no-daemon
BUILD SUCCESSFUL in 18s
8 actionable tasks: 2 executed, 6 up-to-date
```

XML261 tests,zero failures/errors (227 core,34 simulation;simulation up-to-date).
git diff --check passed. Python/runtime/Android build/lint/device tests not rerun
because only Kotlin tests and docs changed. The earlier failed synthetic-generator
run is retained above; no successful field fix or hardware acceptance is claimed.
