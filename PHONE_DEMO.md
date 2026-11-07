# Phone test experience

Phone Defender now has a native Compose demo interface. Testers use the phone UI, not Gradle commands. This is a simulation of the defense workflow; it does not inspect or protect real phone traffic.

## Screens

- Test lab: permanent demo-mode indicator, four scenario cards, and Run selected test.
- Results: plain-language outcome, check summary, actual investigation timeline, and optional technical/evidence details.
- History: saved test results on this phone, available after closing and reopening the app.

## Install on a phone

Use the PhoneDefender-Demo.apk build artifact on an Android 8.0 or newer test phone. Copy the APK to the phone's Downloads folder, open it from the phone's file manager, and allow that file source to install the app if Android prompts. Open Phone Defender Demo after installation. This debug APK is for testing; no account, ESP32, API key or VPN setup is needed.

The packaged artifact is copied to artifacts/PhoneDefender-Demo.apk after a successful build; generated APKs are not committed to Git. Build and device-test results are recorded separately in IMPLEMENTATION_STATUS.md.

## Guided acceptance walkthrough

After installing and opening Phone Defender Demo:

1. Select Temporary block, then Run selected test. Expect All checks passed: the synthetic target is blocked, the allowed control works, and access returns after simulated expiry.
2. Return to the lab and run Harmless traffic. Expect no block to be created.
3. Run Unsafe response. A deliberately malformed model response must be stopped without enforcement. This is a successful safety test, not a live attack detection claim.
4. Run Restart recovery. The fixture interrupts after applying a synthetic rule. Recovery must remove it, with only one application effect. It does not kill the Android process.
5. Open History and view any saved result. Close and reopen the app; the history must remain. Rotate the phone during a test; the ViewModel should retain progress and the eventual result.
6. Review the demo banner on every screen. No screen may claim that live protection is enabled.

An interrupted run must remain visibly incomplete. Reopening the app and cleaning up a previous synthetic rule must not turn an unfinished test into a pass. Database errors show a retry state and do not clear saved history. No ESP32, model account, VPN permission, or terminal is required to use the demo.

## Implementation

The application owns one Room store and one PhoneDemoSession. A ViewModel exposes StateFlow to lifecycle-aware Compose screens. The JVM-tested session drives the existing policy/investigation core. Results use persisted incident/action records, and a completion event is saved only after the scenario's checks finish. Technical details are optional; default labels explain behavior in plain language.

All simulated rules are in-memory values. On phone-process startup the demo restores inactive receipt history and reconciles persisted records; it never recreates a synthetic block. This simulation-only startup behavior must not be reused as a live VPN receipt-ledger implementation.

## Developer validation and packaging

JVM checks:

    cd android
    .\gradlew.bat :core:test :simulation:test

With Android API 36 and build tools installed, and sdk.dir set in the ignored android/local.properties:

    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest
    .\gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest

The debug APK is generated at android/app/build/outputs/apk/debug/app-debug.apk. Install it on an Android 8.0/API 26 or newer test device, then perform the walkthrough above. Debug builds are test artifacts, not store-ready releases.

The Compose instrumentation test runs the temporary-block scenario, checks its result, and opens saved history. The Room tests cover database reopen and transaction rollback. Source tests are not marked passed until executed on a device/emulator. Build/install results are recorded in IMPLEMENTATION_STATUS.md.
