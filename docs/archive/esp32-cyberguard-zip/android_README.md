# Android app (Phase 2) - plan
- Kotlin + Jetpack Compose, min SDK 26, foreground service (type: connectedDevice) for the sensor link.
- USB: `usb-serial-for-android` (ESP32-S3 native USB CDC). BLE: Android BLE GATT client.
- Port `core/cyberguard/rules.py` to Kotlin (pure functions, same fixtures as tests).
- LLM: local Qwen via llama.cpp (JNI) / MLC-LLM / MediaPipe LLM Inference; cloud via OkHttp to an OpenAI-compatible endpoint.
  Router logic identical to `core/cyberguard/llm/router.py`.
- Phone-Health agent APIs: PackageManager (installer source, permissions), AccessibilityManager (enabled services),
  DevicePolicyManager (admins), KeyChain/user CA store, ConnectivityManager (VPN/proxy), WifiManager (security type).
- Store API keys in Android Keystore/EncryptedSharedPreferences. Never in source.
