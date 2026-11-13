# iOS app (Phase 7) — plan only

Requires macOS + Xcode (no Windows/WSL path). Tasks I1–I4 in docs/TASKS.md.
- Transport: CoreBluetooth to the ESP32 BLE GATT service (iOS apps can't open generic USB serial; Lightning needs MFi).
- Logic: reuse `android/core` via Kotlin Multiplatform if the I1 spike succeeds (ADR-09); otherwise port to Swift
  and keep parity with `protocol/fixtures/expected.json`.
- Local model: MLX Swift or llama.cpp with a small Qwen.
- Protection available on iOS: ESP32 radio alerts, DNS filtering via NetworkExtension, link checks,
  settings advice. iOS does not let apps inspect other apps or system-wide traffic otherwise — say so in the UI.
- Never use the ESP32 as a HID keyboard/mouse to "drive" the phone (ADR-08).
