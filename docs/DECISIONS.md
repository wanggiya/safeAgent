# Decisions (ADRs), sources, and open questions

ADR-01..06 come from the original planning pack (2026-11-02). ADR-07..12 were added 2026-11-13 when the
ESP32 CyberGuard plan was merged in. Superseded ADRs stay listed with a note; never delete history.

Official references, checked for this planning baseline or earlier in this conversation. Re-check versions and installation instructions at implementation time.

| Topic | Reference |
| --- | --- |
| Codex authentication and billing mode | https://learn.chatgpt.com/docs/auth |
| CLI command reference | https://learn.chatgpt.com/docs/developer-commands |
| CLI installation entry point | https://developers.openai.com/codex/cli |
| Android VPN | https://developer.android.com/develop/connectivity/vpn |
| Android sandbox | https://source.android.com/docs/security/app-sandbox |
| Android USB host | https://developer.android.com/develop/connectivity/usb/host |
| ESP32 USB device | https://docs.espressif.com/projects/esp-idf/en/release-v5.2/esp32s3/api-reference/peripherals/usb_device.html |
| ESP32 secure boot | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/security/secure-boot-v2.html |
| ESP32 flash encryption | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/security/flash-encryption.html |
| llama.cpp Android | https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md |
| LiteRT-LM Android integration | https://developer.android.com/agents/skills/device-ai/litert/litert-lm/skill |

## Decisions (01–06 original)
ADR-01: keep forwarding and current rules independent of inference.
ADR-02: Kotlin state machine on device; optional backend orchestration later.
ADR-03: model proposals must pass deterministic validation.
ADR-04: learning starts as quarantined case memory, not online retraining.
ADR-05: accessory is optional and is not an inline firewall. (Extended by ADR-11: it is also the radio sensor.)
ADR-06: evaluate rules-only, agents, and hardware separately.

## Decisions added 2026-11-13

**ADR-07 — OpenClaw (and similar general agent frameworks) are not in the protection path.**
Context: the idea was inspired by OpenClaw-style agents and ESP32 "claw" projects (MimiClaw, ESP-Claw).
OpenClaw is a general personal agent with broad tool access and third-party skills; 2026 reporting documents
unsolved prompt-injection risk, a large share of vulnerable/malicious ClawHub skills, and CVE-2026-25253.
A security product must not route detection or enforcement through such a stack.
Decision: our agents are explicit Kotlin roles with typed ports, budgets and a deterministic policy gate.
Later (Phase 8) we *may* expose a **read-only** status/explanation interface (MCP server or OpenClaw skill)
for users who already run one. It must never receive enforcement or settings capabilities.
Revisit if: a framework offers enforceable capability boundaries and works fully offline on-device.

**ADR-08 — No HID / input injection.**
The "ESP32 iPhone agent" (Handsy) pattern makes the ESP32 a USB keyboard/mouse so an AI can drive the phone.
That is functionally a BadUSB attack path. This project's ESP32 never enumerates as HID and never sends
input events. Any PR adding USB HID is rejected.

**ADR-09 — Kotlin core is canonical; share it with iOS via Kotlin Multiplatform (to be validated).**
android/core has no Android imports; only `java.net.InetAddress`, `java.security.MessageDigest`,
`java.util.UUID` need expect/actual replacements. Python tools/host is developer tooling only and mirrors
radio rules for desk testing; parity enforced by protocol/fixtures/expected.json. Validate in task I1.

**ADR-10 — Firmware: Arduino-on-PlatformIO for Phase 1, re-decide before Phase 5.**
Arduino-ESP32 is faster for sensor bring-up and still exposes ESP-IDF APIs. Phase 5 (TinyUSB composite,
secure boot, flash encryption, NVS key storage) may justify moving to pure ESP-IDF; record that decision then.

**ADR-11 — ESP32 has two roles, in order: passive radio sensor (Phase 1–2), trusted companion (Phase 5).**
The radio sensor is the only capability the phone cannot provide itself (monitor-mode Wi-Fi, independent
BLE scanning). Approval/receipts follow once the base system works.

**ADR-12 — Model routing: cloud (opt-in, redacted) → local Qwen (on-device or LAN) → templates.**
All behind `ModelProvider`; all output untrusted and schema-validated; detection never waits on a model.
Protocol v1 `ts` is sender uptime in milliseconds (fixed 2026-11-13; the zip draft allowed seconds or ms).

## Additional references (2026-11-13)
| Topic | Reference |
| --- | --- |
| ESP32-as-iPhone-HID agent (pattern rejected, ADR-08) | https://www.electromaker.io/project/view/let-ai-use-your-iphone-with-a-7-esp32-s3-no-jailbreak |
| MimiClaw (agent on ESP32-S3 calling cloud APIs) | https://github.com/DFRobot/mimiclaw |
| Espressif ESP-Claw | https://www.cnx-software.com/2026/04/23/espressif-systems-esp-claw-framework-builds-local-ai-agents-for-esp32-devices/ |
| OpenClaw security risks | https://www.techradar.com/pro/here-are-the-openclaw-security-risks-you-should-know-about |
| OpenClaw skills audit | https://www.esecurityplanet.com/threats/over-41-of-popular-openclaw-skills-found-to-contain-security-vulnerabilities/ |
| usb-serial-for-android | https://github.com/mik3y/usb-serial-for-android |
| ESP32 Wi-Fi promiscuous mode | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/api-guides/wifi.html |

## Unresolved before implementation
Exact board/module/USB wiring; phone OS/RAM and host power; forwarding-library license and supported protocols; model/provider and measured latency; cloud retention/data settings; approval semantics; exact accessory cryptographic construction; distribution plan; quantitative performance targets after baseline.

## Terminology
Real time means measured detection/enforcement latency within the tested scope, not instantaneous model reasoning. Learning means retaining verified evidence and evaluating candidate improvements. Private model may mean fully on-phone, self-hosted on your infrastructure, or an external API with account-specific settings; record which one applies.
