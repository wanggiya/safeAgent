# Dev environment: Windows 11 vs WSL2
Recommended: **use both, with clear roles.**
- Windows 11 (native): Android Studio, USB debugging with phone, flashing/monitoring ESP32
  (PlatformIO in VS Code on Windows; COM port just works). Also best for BLE testing.
- WSL2 (Ubuntu): `core/` Python, tests, llama.cpp experiments, git, CI-like scripts.
  Open the repo from VS Code with the "WSL" extension.
- ESP32 inside WSL needs `usbipd-win` USB passthrough - possible but fiddly; avoid unless needed.
- Keep the repo in the WSL filesystem (`~/projects/...`) if you mostly work in WSL; Android Studio on Windows
  can open it via `\\wsl$\Ubuntu\...` but Gradle is slower there. Simplest: keep repo on Windows (C:\dev), and
  run WSL on `/mnt/c/dev/...` only for light Python tasks.
- iPhone app: requires macOS + Xcode (no way around it). Use a Mac/cloud Mac in Phase 4.
Tools: Git, VS Code + PlatformIO, Python 3.10+, Android Studio, (later) llama.cpp, Ollama for PC-side Qwen tests.
