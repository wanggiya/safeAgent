# Architecture

```
 [Air: Wi-Fi/BLE]        [ESP32-S3 N8R8]                 [Phone]
  APs, clients, tags --> passive sensor firmware --JSON--> Transport (USB-OTG serial | BLE GATT | Wi-Fi/WebSocket)
                                                              |
                                                       Event bus (schema v1)
                                                              |
                  +----------------+-----------------+--------+---------+
                  | Sensor/Rules   | Phone-Health    | Network-Check    |
                  | Agent (fast,   | Agent (Android: | Agent (captive   |
                  | deterministic) | apps/perms/cert)| portal, DNS, TLS)|
                  +-------+--------+--------+--------+---------+--------+
                          \                  |                  /
                           +---- Triage Agent (LLM: explain, rank, advise) ----+
                                         |
                                   LLM Router
                          online & key -> Cloud API (Claude/OpenAI-compatible)
                          else         -> Local Qwen (llama.cpp / MLC / MediaPipe)
                          else         -> Template explanations (no LLM)
                                         |
                                   Policy Agent (allowlist, user approval)
                                         |
                                   UI / notifications / log
```

## Why this split
- Detection must be real-time and cheap: deterministic rules, not an LLM, on every event.
- The LLM is used only for explanation/triage/advice on *findings*, which are rare.
- ESP32 = eyes (radio). Phone = brain. Cloud = optional bigger brain.

## Multi-agent design
Agents are plain classes with `handle(event|finding) -> list[Finding|Action]` over an in-process bus.
You can later wrap them in OpenClaw or another framework as tool-calling agents; keep the core logic
framework-independent so the offline path never depends on a framework/network.
(Verify what OpenClaw actually provides before adopting - treat it as optional orchestration.)

## Transports (ESP32 <-> phone)
| Phone | Best | Notes |
|---|---|---|
| Android | USB-OTG serial (CDC) | Use usb-serial-for-android lib; also power via phone. BLE as wireless fallback. |
| iPhone | BLE GATT | USB-C iPhones don't expose generic serial to apps; Lightning needs MFi. Plan BLE from day one. |
So: **implement BLE transport in firmware early**; USB serial is the dev/debug path.

## ESP32-S3 N8R8 notes
8 MB flash, 8 MB octal PSRAM. PlatformIO: `board_build.arduino.memory_type = qio_opi`.
Two USB ports: UART (CH343) and native USB. Use native USB CDC for phone link.
Wi-Fi promiscuous scanning hops channels, so the ESP32 cannot stay associated at the same time for monitoring.
Use it as dedicated sensor, not as the phone's network.

## What can actually be detected
| Signal | How | Where |
|---|---|---|
| Deauth/disassoc flood | count mgmt frames in promiscuous mode | ESP32 |
| Evil twin / rogue AP | same SSID, new BSSID / changed auth / open | ESP32 |
| Beacon flood / fake APs | many new SSIDs per second | ESP32 |
| BLE trackers / spam adverts | BLE scan, advert rate, known tracker UUIDs | ESP32 |
| Risky current network | open Wi-Fi, captive portal, TLS mismatch, DNS tamper | Phone |
| Risky apps (Android) | sideloaded installs, accessibility/overlay/device-admin abuse | Phone |
| Added user CA cert / proxy / VPN change | Android APIs | Phone |
| ARP spoofing on joined LAN | phone-side ARP/gateway MAC watch (limited by OS) | Phone |
Not realistic: scanning the iPhone for malware, detecting zero-days, stopping an attack by itself.
