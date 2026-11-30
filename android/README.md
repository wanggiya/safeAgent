# Phone Defender implementation

Current status: [implementation log](../docs/status/IMPLEMENTATION_STATUS.md).
M5 software links a template-first optional Explainer to radio/posture finding
screens, with M4 privacy/budgets and encrypted personal API setup. INTERNET is
present for explicit consented HTTPS requests; no real key/API test has run.
Phone validation is deferred during the user's upgrade; see the
[M5 software report](../docs/status/M5_EXPLAINER_SOFTWARE_2026-11-30.md).
The [cloud provider module](cloud/README.md) JVM tests use a synthetic loopback
fake server. The original skeleton/checkpoint description
below is historical; it does not describe today's USB/posture/findings capabilities.

This checkpoint implements the durable workflow/recovery slice of ../docs/CORE_WORKFLOW_DESIGN.md. It provides a Kotlin core, disk-backed JVM validation, an executable simulator, an Android Room adapter, and a Compose source skeleton. It does not provide live phone protection.

## Run JVM checks and the simulation

Use JDK 17 or 21. The wrapper pins Gradle 8.13 with its official distribution SHA-256 checksum. Dependency downloads require network access on the first build. No Android SDK, board or model credentials are needed for these commands.

Windows PowerShell, from this directory:

    .\gradlew.bat :core:test :simulation:test :cloud:test
    .\gradlew.bat :simulation:run
    .\gradlew.bat :simulation:run --args=--recovery

Linux/macOS:

    sh ./gradlew :core:test :simulation:test :cloud:test
    sh ./gradlew :simulation:run

The build produces HTML test reports in core/build/reports/tests/test/ and simulation/build/reports/tests/test/. The simulator prints a SIMULATION banner, the investigation timeline, verification outcome and availability after expiry. It makes no network connections; Gradle itself downloads build dependencies.

## Android skeleton

The Android project is opt-in so JVM checks never configure AGP or require an SDK. Install Android SDK platform 36 and configure ANDROID_HOME or an untracked local.properties file with sdk.dir. The provisional minimum API is 26; confirm it against the target phone before live integration.

    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug

Open android/ in Android Studio with the withAndroid project property enabled. Install the debug APK on a suitable emulator or device. The app has no Internet, VPN or USB permissions. Its test lab offers temporary block, harmless traffic, unsafe response and restart recovery scenarios. A signed debug APK and both Android test packages now compile. Android lint passes. No emulator/device execution has been verified; see ../docs/status/ANDROID_BUILD_REPORT.md.

The phone demo now has scenario selection, results, timeline details and saved history, with an application-scoped Room store and a lifecycle-aware ViewModel. See ../docs/status/PHONE_DEMO.md for the phone walkthrough. The Compose screen and Room integration compile successfully; device execution still needs validation. The command-line demo remains in memory unless a persistent adapter is injected.

## Implemented boundaries

- core: typed domain values, literal destination normalization, strict proposal JSON, deterministic policy decisions and three-role workflow.
- simulation: fake provider, monotonic clock, exact-rule enforcer, synthetic request client, separate endpoint ledger and verifier.
- cloud: dormant explanation-only provider, bounded HTTPS transport and synthetic fake-server checks; no UI wiring until M4/M5.
- app: permanent simulation banner and a timeline rendered from actual simulator results.
- Tests: rejected actions never reach enforcement; evidence scope; approval binding; timeouts; concurrent duplicate investigation; expiry; rollback; malformed output; prompt-injection metadata; reproducibility.

Investigation and recovery coordinators share a WorkflowStore. Action intents, role-call budgets, cooldowns, approvals, receipts and append-only timelines can survive coordinator replacement through FileWorkflowStore or RoomWorkflowStore. Approval resumption revalidates current policy and consumes approval with the action. The default demo still uses MemoryWorkflowStore; persistence must be explicitly injected. There is no live VPN adapter or Android background scheduler.

An execution timeout or adapter error after intent creation returns UNRESOLVED. Storage failures propagate and retain any committed intent. Recovery inspects the enforcer and confirms removal of previous-runtime rules; it never extends or blindly reapplies an old rule. Caller cancellation propagates. See RECOVERY_VALIDATION.md for exact scope, crash tests, local removal evidence, and Android validation gates.

## Next work

1. Execute the compiled UI and Room instrumentation tests on a device/emulator.
2. Validate the new ViewModel/Room-backed phone interface, saved history and configuration changes on Android.
3. Validate real Android process recreation and add explicit retention/compaction.
4. Evaluate live forwarding libraries and independent endpoint verification.

## Dependency choices

Pinned library versions are in gradle/libs.versions.toml; AGP is conditionally pinned in the root build.gradle.kts. This baseline uses Kotlin 2.2.20, Gradle 8.13 and optional AGP 8.13.0, with Java 17 bytecode. Versions are deliberate pins, not claims of being the newest releases.

Compatibility references:
- https://kotlinlang.org/docs/gradle-configure-project.html
- https://developer.android.com/build/releases/agp-8-13-0-release-notes
- https://docs.gradle.org/8.13/release-notes.html

The original planning pack (with its SHA256SUMS.txt) is preserved unchanged under ../docs/archive/v0-planning-pack/. Project-wide structure, roadmap and agent rules: ../AGENTS.md and ../docs/.
