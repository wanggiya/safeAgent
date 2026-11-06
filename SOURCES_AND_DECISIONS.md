# Sources, assumptions, and open decisions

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

## Decisions proposed, not implemented
ADR-01: keep forwarding and current rules independent of inference.
ADR-02: Kotlin state machine on device; optional backend orchestration later.
ADR-03: model proposals must pass deterministic validation.
ADR-04: learning starts as quarantined case memory, not online retraining.
ADR-05: accessory is optional and is not an inline firewall.
ADR-06: evaluate rules-only, agents, and hardware separately.

## Unresolved before implementation
Exact board/module/USB wiring; phone OS/RAM and host power; forwarding-library license and supported protocols; model/provider and measured latency; cloud retention/data settings; approval semantics; exact accessory cryptographic construction; distribution plan; quantitative performance targets after baseline.

## Terminology
Real time means measured detection/enforcement latency within the tested scope, not instantaneous model reasoning. Learning means retaining verified evidence and evaluating candidate improvements. Private model may mean fully on-phone, self-hosted on your infrastructure, or an external API with account-specific settings; record which one applies.
