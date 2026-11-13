# Roadmap
- Phase 0 (PC/WSL): event schema, rules, LLM router, simulator, tests. <- skeleton provided
- Phase 1 (ESP32): flash firmware, verify JSON stream, tune thresholds, add BLE GATT transport.
- Phase 2 (Android): USB-OTG + BLE transport, foreground service, rules port to Kotlin, notifications, phone-health agent.
- Phase 3 (Local LLM): Qwen2.5/Qwen3 small GGUF (0.5B-3B, Q4) via llama.cpp/MLC/MediaPipe; benchmark battery/latency;
  cloud routing with redaction.
- Phase 4 (iOS): Swift app, BLE only, MLX/llama.cpp local model, network checks. Limited by iOS sandbox.
- Phase 5: logging/export, allowlist of trusted APs, user feedback loop, field testing in your own environment.
Testing policy: only test against networks/devices you own.
