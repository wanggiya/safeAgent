# ESP32-S3 firmware (radio sensor, later trusted companion)

Status: **UNTESTED ON HARDWARE.** Never mark a firmware task done without a real flash + serial log.

Board: ESP32-S3 N8R8 (8 MB flash, 8 MB octal PSRAM). Framework: Arduino on PlatformIO for Phase 1
(fast bring-up). Re-evaluate pure ESP-IDF before Phase 5 (TinyUSB, secure boot, flash encryption) — see docs/DECISIONS.md ADR-10.

## Build / flash (Windows 11, VS Code + PlatformIO extension)
Plug the board's **native USB** port (often labelled "USB", not "UART/COM"). Then:

    cd firmware\esp32s3
    pio run -t upload
    pio device monitor          # expect a "hello" line, then deauth_rate/beacon_rate every second

If upload fails: hold BOOT, tap RESET, release BOOT, retry. If no output, check `ARDUINO_USB_CDC_ON_BOOT=1`
and that you are on the native USB port.

## What it does
- Wi-Fi promiscuous mode, management frames only: counts deauth/disassoc and beacons per 1 s window.
- Hops channels 1..13 by default, or stays on one channel (`{"cmd":"set_channel_mode","mode":"fixed","ch":6}`).
  The phone should pin the sensor to its own AP's channel — that is where attacks against you happen.
- AP scan every 30 s -> `ap_seen` (used for evil-twin detection).
- Heartbeat every 10 s with free heap.

## Hard rules
Passive only. No frame transmission beyond normal scans, no payload capture, no extra commands
(no shell, no file access, no TX). All JSON goes through ArduinoJson (never string concatenation),
because SSIDs are attacker-controlled. Protocol changes: update protocol/event.schema.json first.
