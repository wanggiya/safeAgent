# Phone Defender implementation

This is the first in-memory implementation slice of DEVELOPMENT_PLAN.md. It provides a tested Kotlin core, an executable simulator, and an Android Compose source skeleton. It does not provide live phone protection.

## Run JVM checks and the simulation

Use JDK 17 or 21. The wrapper pins Gradle 8.13 with its official distribution SHA-256 checksum. Dependency downloads require network access on the first build. No Android SDK, board or model credentials are needed for these commands.

Windows PowerShell, from this directory:

    .\gradlew.bat :core:test :simulation:test
    .\gradlew.bat :simulation:run

Linux/macOS:

    sh ./gradlew :core:test :simulation:test
    sh ./gradlew :simulation:run

The build produces HTML test reports in core/build/reports/tests/test/ and simulation/build/reports/tests/test/. The simulator prints a SIMULATION banner, the investigation timeline, verification outcome and availability after expiry. It makes no network connections; Gradle itself downloads build dependencies.

## Android skeleton

The Android project is opt-in so JVM checks never configure AGP or require an SDK. Install Android SDK platform 36 and configure ANDROID_HOME or an untracked local.properties file with sdk.dir. The provisional minimum API is 26; confirm it against the target phone before live integration.

    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug

Open android/ in Android Studio with the withAndroid project property enabled. Install the debug APK on a suitable emulator or device. The app has no Internet, VPN or USB permissions. Its three buttons run a successful temporary-block simulation, benign traffic, or a malformed provider response. No APK or emulator result has been verified yet in this workspace.

The UI is intentionally an initial source skeleton: ViewModel/StateFlow integration, Room persistence, evidence detail navigation and configuration-change recovery remain pending. Scenario state is currently in memory and virtual time advances automatically.

## Implemented boundaries

- core: typed domain values, literal destination normalization, strict proposal JSON, deterministic policy decisions and three-role workflow.
- simulation: fake provider, monotonic clock, exact-rule enforcer, synthetic request client, separate endpoint ledger and verifier.
- app: permanent simulation banner and a timeline rendered from actual simulator results.
- Tests: rejected actions never reach enforcement; evidence scope; approval binding; timeouts; concurrent duplicate investigation; expiry; rollback; malformed output; prompt-injection metadata; reproducibility.

Investigation runs are serialized within one coordinator. Consumed incident IDs, action IDs and destination cooldowns are in memory. They do not survive process restart and must not be treated as a production authorization ledger. Approval can be evaluated by the policy engine, but the coordinator currently stops at AWAITING_APPROVAL; resumption is pending. There is no durable outbox, background scheduling, persistent evidence store or live adapter.

An execution timeout or adapter error after execution begins returns UNRESOLVED. Temporary simulator rules still expire when requests are evaluated. Structured caller cancellation propagates. Recovery of those states, rollback verification and persisted budgets belong to the next workflow slice.

## Next work

1. Add durable workflow store and action intent/outbox interfaces with crash-window/restart tests.
2. Implement approval resumption and persist budget/cooldown consumption.
3. Add rule reconciliation across runtime epochs, conservative restart cleanup and rollback verification.
4. Add the Room adapter and Android ViewModel, then verify the APK and UI on an emulator/device.
5. Evaluate live forwarding libraries and owned-endpoint verification separately.

## Dependency choices

Pinned versions are in gradle/libs.versions.toml. This baseline uses Kotlin 2.2.20, Gradle 8.13 and optional AGP 8.13.0, with Java 17 bytecode. Versions are deliberate pins, not claims of being the newest releases.

Compatibility references:
- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/agp-8-13-0-release-notes
- https://docs.gradle.org/8.13/release-notes.html

SHA256SUMS.txt belongs to the original planning pack. It is not a manifest of generated application sources. The original planning documents have not been edited.
