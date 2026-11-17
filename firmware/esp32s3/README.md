# ESP32-S3 firmware (radio sensor, later trusted companion)

Current source is fw 0.3.0 (F1-M): build/native tests verified; flashed once and
short Windows steady measurement check passed. Phone measured-stream check is
pending; inter-session restart cause remains UNVERIFIED. See
docs/status/F1_MEASUREMENT_HARDWARE_2026-11-16.md for failures/limits. The F1
one-hour evidence below applies to historical fw 0.2.2 only.
Measured windows now exclude explicit send/channel/scan pauses, filter invalid or
other-channel RX, separate deauth/disassoc observations, normalize per_s by actual
window duration, and report cumulative pause/RX/TX/channel diagnostics. Command set
unchanged. Update the phone parser/report before flashing. Exact compatibility,
tests and one later batched hardware validation: docs/status/F1_MEASUREMENT_2026-11-16.md.

Status: F1 DONE on one ESP32-S3 N8R8: build/upload, smoke, commands and a clean one-hour recording.
See docs/status/F1_SENSOR_VALIDATION.md for actual evidence, the earlier failed run and limits.

Board: ESP32-S3 N8R8 (8 MB flash, 8 MB octal PSRAM). Framework: Arduino on PlatformIO for Phase 1
(fast bring-up). Re-evaluate pure ESP-IDF before Phase 5 (TinyUSB, secure boot, flash encryption) — see docs/DECISIONS.md ADR-10.

## Build / flash (Windows 11)
Plug the board's **native USB** port (often labelled "USB", not "UART/COM"). Then:

    cd firmware\esp32s3
    pio run -t upload
    pio device monitor          # expect a "hello" line, then deauth_rate/beacon_rate every second

The current board is user-labelled ESP32-S3 N8R8, USB-UART + USB-OTG; use USB-OTG. Windows detected
VID 0x303A / PID 0x1001 on COM5 (the COM number can change). esptool independently reported ESP32-S3,
8 MB flash and 8 MB embedded PSRAM. Board vendor, exact PCB and LED/button pins remain unverified.

Reproducible CLI setup from the repository root (Python 3.13 used for Windows verification):

    py -3.13 -m venv tools/host/.venv-win
    tools/host/.venv-win/Scripts/python.exe -m pip install -e "tools/host[dev]" -r firmware/esp32s3/requirements-dev.txt
    $env:PLATFORMIO_CORE_DIR = (Join-Path (Get-Location) '.pio')
    $env:PLATFORMIO_SETTING_ENABLE_TELEMETRY = 'No'
    tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3
    tools/host/.venv-win/Scripts/python.exe -m platformio run -d firmware/esp32s3 -t upload --upload-port COM5

Pins: PlatformIO Core 6.1.18, Espressif32 platform 6.12.0 (Arduino ESP32 2.0.17), ArduinoJson 7.4.2.
The established Arduino 2.x platform is deliberately pinned for this first hardware baseline, not
claimed to be latest. C++17 is explicit. No unrelated firmware/platform migration is included.

If upload fails: hold BOOT, tap RESET, release BOOT, retry. If no output, check `ARDUINO_USB_CDC_ON_BOOT=1`
and that you are on the native USB port.

## What it does
- Wi-Fi promiscuous mode, management frames only: counts deauth/disassoc and beacons per 1 s window.
- Hops channels 1..11 by default, or stays on one channel (`{"cmd":"set_channel_mode","mode":"fixed","ch":6}`).
  The phone should pin the sensor to its own AP's channel — that is where attacks against you happen.
- Passive AP scan every 30 s -> `ap_seen` (used for evil-twin detection); no probe requests.
  Fixed mode scans only its selected channel. Rate reporting pauses while scanning; counters and
  the rate window restart afterward instead of attributing a scan gap to a normal one-second sample.
- Heartbeat every 10 s with free heap.
- Firmware 0.2.2 sends bounded whole JSON lines through a 16 KiB TX queue and waits up to one second
  for space. AP bursts are capped at 64 results. If a whole event cannot be queued, its consumed
  sequence number exposes the drop. These changes address a real corrupted burst in the first long
  recording; see the F1 report for corrected-run verification rather than assuming they fixed it.

## Hard rules
Passive only. Passive scans only; no intentional frame transmission, no payload capture, no extra commands
(no shell, no file access, no TX). All JSON goes through ArduinoJson (never string concatenation),
because SSIDs are attacker-controlled. Protocol changes: update protocol/event.schema.json first.
