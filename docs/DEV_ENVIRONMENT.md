# Development environment: Windows 11 **and** WSL2 — with clear roles

Short answer: **use both.** Windows for anything that touches hardware or Android tooling; WSL for
Python, AI coding agents, and model experiments. The repo stays where it is (`E:\wkspc\project\safeAgent`
= `/mnt/e/wkspc/project/safeAgent` in WSL), because the Android SDK (`D:\Android\android-sdk`) and the
working Gradle build are already on Windows.

| Task | Where | Why |
|---|---|---|
| Android Studio, Gradle builds, `adb`, install APK on phone | **Windows** | SDK lives on Windows; `local.properties` points to `D:\...`; USB to phone just works |
| Flash/monitor ESP32 (VS Code + PlatformIO) | **Windows** | COM ports work natively; WSL needs `usbipd-win` passthrough (fiddly, detaches on reset) |
| Python host tool with real ESP32 (`--serial COM5`) | **Windows** (`.venv-win`) | same COM-port reason |
| Python tests, fixture replay (`pytest`, `--replay`) | **WSL** (`.venv-wsl`) or Windows | pure software |
| AI coding agents (Claude Code, Codex CLI) | **WSL** | best shell tooling; edits files on E: directly |
| Local model server for desk testing (Ollama / llama-server + Qwen) | **Windows** preferred (GPU drivers, reachable from phone on LAN) or WSL | phone must reach it over Wi-Fi for LanProvider |
| BLE testing from PC | **Windows** | WSL has no Bluetooth stack access |
| iOS app | **macOS + Xcode only** | no workaround; borrow/rent a Mac in Phase 7 |
| git | either — but commit from one side consistently | `.gitattributes` normalizes line endings |

## Rules that avoid pain
1. **Do not run `./gradlew` from WSL on this checkout.** The SDK path is a Windows path, and two Gradle
   daemons (Windows + Linux) fighting over `android/.gradle` and `build/` corrupts caches. Agents in WSL
   should call the Windows wrapper if they must build:
   `cmd.exe /c "cd /d E:\wkspc\project\safeAgent\android && gradlew.bat :core:test :simulation:test --console=plain"`
2. Separate Python venvs per OS: `tools/host/.venv-wsl` and `tools/host/.venv-win` (both git-ignored).
3. File I/O on `/mnt/e` from WSL is slower than native ext4. It's fine for this project's size. If it
   ever hurts, move only Python/model experiments into `~/` — keep the Android project on Windows.
4. Secrets (API keys) go in environment variables or Android Keystore, never in files in the repo.

For this project, explicitly select the quieter `Ubuntu` distro with
`wsl -d Ubuntu --exec bash -lc '...'`; leave `Ubuntu-24.04` and its other running
work untouched. The existing .venv-wsl was verified in Ubuntu on 2026-11-16.
Do not reuse that environment from another distro; create a separate environment
if deliberately migrating. No default-distro change is needed.

## One-time setup checklist
Windows: Git, JDK 17 or 21, Android Studio (SDK 36 + build-tools 35 already installed), VS Code +
PlatformIO IDE extension, Python 3.12 (`py`), USB driver if the board's UART port needs CH343 (native
USB port needs none), optional Ollama for Windows.
WSL (Ubuntu): `python3-venv`, git, Claude Code / Codex CLI, optional llama.cpp build.
Phone: Android 8+ (API 26+), Developer options → USB debugging, a USB-C OTG cable/adapter that
supplies power to the board.
