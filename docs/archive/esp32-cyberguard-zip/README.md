# ESP32 CyberGuard

A **defensive-only** personal cybersecurity assistant:
an ESP32-S3 hardware sensor + a phone (Android first, iPhone later) running a multi-agent
"brain" that can use cloud LLM APIs when online and a local Qwen model when offline.

> Status: SKELETON. Firmware is untested on hardware. Core Python reference passes unit tests.
> Read `AGENTS.md` first if you are an AI coding agent.

## Honest scope (read this)
- The ESP32-S3 can NOT run Qwen and can NOT scan the phone for malware. It is a **radio sensor**
  (Wi-Fi/BLE) that watches the air around the phone and reports to it.
- The phone runs the agents + LLM. Phone-internal malware scanning is limited by the OS
  (strong on Android with permissions, almost nil on iOS).
- Goal: detect Wi-Fi attacks (deauth floods, evil-twin APs), rogue/tracker BLE devices, risky networks,
  suspicious phone-side signals (Android: new sideloaded apps, risky permissions, VPN/proxy/cert changes),
  explain them in plain language, and recommend/perform SAFE protective actions with user approval.

## Layout
| Path | What |
|---|---|
| `docs/` | Architecture, threat model, protocol, dev environment, roadmap, ethics |
| `protocol/` | JSON schema of events ESP32 -> phone |
| `firmware/esp32s3/` | PlatformIO firmware (Arduino framework) for ESP32-S3 N8R8 |
| `core/` | Python reference implementation of agents/rules/LLM router (runs on PC/WSL; spec for mobile ports) |
| `android/` | Android app plan + Kotlin skeleton (Phase 2) |
| `ios/` | iOS plan (Phase 4, needs a Mac + Xcode) |
| `tools/` | Event simulator (no hardware needed) |

## Quick start (no hardware)
```bash
cd core && python -m venv .venv && source .venv/bin/activate
pip install -e ".[dev]"
pytest
python -m cyberguard --simulate
```
