# Android build report

Built 2026-11-07 after the user explicitly accepted the Android SDK license.

This is the historical 2026-11-07 build report. P0-1 preparation produced an updated APK on
2026-11-13; its current fingerprint and validation limits are in P0_PHONE_VALIDATION.md and the ignored
artifacts/build-manifest.json. The size/hash at the end of this report identify the original build.

A later local non-debuggable comparison APK is documented in P0_PHONE_PERFORMANCE.md. Its separate
artifact is artifacts/PhoneDefender-Performance.apk; it does not replace the original debug artifact.

## Installable phone demo

Artifact: artifacts/PhoneDefender-Demo.apk
Package: dev.phonedefender.app
Label: Phone Defender Demo
Version: 0.1-simulation (1)
Minimum Android: API 26 / Android 8.0
Target/compile API: 36
Build: debug, signed with the local Android debug key

Copy the APK to the phone and open it to install. The test lab, results, timeline and saved history are available without a terminal, ESP32 or model credentials. See PHONE_DEMO.md for the tester walkthrough.

The artifact and its build-manifest.json are generated locally and ignored by Git. This report and the source/schema are committed; no APK has been uploaded to a release service.

## Validation

- App debug APK assembled successfully.
- Room adapter compiled successfully and exported its version-one database schema.
- App UI test APK and Room test APK compiled successfully.
- Android lint completed successfully; final issue count is recorded in the artifact manifest and implementation status.
- APK signature verification passed using Android build-tools apksigner.
- Manifest inspection confirmed minimum API 26, target API 36, launchable MainActivity, and no Internet or VPN permissions. An AndroidX-generated signature-level receiver permission is present.
- The existing 41 JVM tests passed before resource-only packaging changes. Policy, workflow and phone-session Kotlin code was not changed during SDK setup/packaging.

Successful commands, from android/:

    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest :storage:assembleDebugAndroidTest --no-daemon --console=plain

After icon/resource compatibility fixes, the app was rebuilt from a clean app resource state and lint rerun. The final APK is copied from app/build/outputs/apk/debug/app-debug.apk. Its size and SHA-256 are below.

## Device validation still pending

adb devices reported no connected device. The existing AVD configuration refers to an API 34 system image not installed in the configured SDK. No emulator or physical-device test was executed.

Thus compilation and static checks are verified; UI interaction, Room runtime behavior, rotation and actual phone-process recreation are not marked passed. Connect an authorized test phone or prepare an emulator, then run:

    .\gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest

Perform the no-terminal walkthrough in PHONE_DEMO.md as well. The demo always labels simulated traffic; this is not a live network-defense release.

## Toolchain

SDK: D:\Android\android-sdk (local.properties is ignored)
Installed platform: Android API 36, revision 2
Installed build tools: 35.0.0
Java: 21.0.1
Gradle: 8.13
Android Gradle Plugin: 8.13.0
Kotlin: 2.2.20
Room: 2.8.4

Future Room schema changes must provide a migration and migration tests. The exported v1 schema is under android/storage/schemas/.

APK bytes: 10876367
SHA-256: 2329f5b27c9dd6a27cc309e9d359ba59b4fa3692993ff40034034c08380df2c2
Final lint issues: 0
