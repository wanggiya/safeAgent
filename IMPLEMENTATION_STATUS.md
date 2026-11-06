# Implementation status

Updated 2026-11-06. The agreed design is in DEVELOPMENT_PLAN.md. Build instructions are in android/README.md and the recovery validation matrix is in android/RECOVERY_VALIDATION.md.

## Current checkpoint: durable workflow and conservative recovery

- M0: repository, pinned Gradle/JVM build, ignore rules and optional Android build configuration exist.
- M1.1-M1.2: typed domain, policy checks and deterministic provider/simulator remain available.
- M1.3: workflow-store contract, atomic incident/action reservations, persisted model-call counts, action IDs, cooldowns, approval consumption, receipts and append-only timelines implemented. Approval resumption revalidates current policy and evidence. Recovery inspects unfinished actions, confirms removal/expiry, preserves uncertain states, and never replays an old block.
- M1.4: disk-backed JVM adapter and crash/restart validation implemented. The command-line recovery demo reopens the store and replaces the coordinator while retaining the simulated enforcer ledger.
- M1.5: Room adapter and two Android database integration tests written. Android compilation/instrumentation and UI integration remain pending. The existing Compose demo still uses a fresh in-memory simulation for each run.
- M1.6: run instructions, test matrix, result summary and remaining limitations updated.

M1 remains in progress until Android database/UI and process-recreation gates are validated. Live TODO.md gates are unchanged; no phone-wide protection or ESP32 functionality is claimed.

## Validation results

All 37 JVM tests passed: 7 policy tests, 12 simulation/workflow tests, and 18 file-backed recovery integration tests. There were zero failures, errors or skipped tests.

From android/:

    .\gradlew.bat :core:test :simulation:test --no-daemon --console=plain
    .\gradlew.bat :simulation:run --args=--recovery --no-daemon --console=plain

The recovery demonstration passed with one resolved action, zero unresolved actions, restored synthetic target access, rejected duplicate execution and exactly one apply effect. Store state is saved in a new temporary directory printed by the demo.

Coverage includes failed intent and receipt commits, crashes before/after enforcement, concurrent coordinators, repeated restarts, clock epochs, cooldown preservation, unknown/altered enforcement state, removal failures, approval consumption, corrupted schemas, abandoned temporary writes, audit-history rewrite rejection and recovery-commit failure. The complete matrix is in android/RECOVERY_VALIDATION.md.

## Android validation barrier

Attempted:

    .\gradlew.bat -PwithAndroid=true :storage:assembleDebug :storage:assembleDebugAndroidTest --no-daemon --console=plain

Fixed the shared Kotlin/Android plugin classloader configuration during this check. The final attempt reached Android storage task dependency resolution and stopped with: SDK location not found. Configure ANDROID_HOME or android/local.properties with sdk.dir.

No Room compilation, instrumentation result, APK launch or actual Android process-death behavior is marked passed. Room schema export and later migration tests must be verified with the SDK. The two instrumentation tests cover database close/reopen and rollback when the audit insert fails after a candidate snapshot update.

## Persistence scope

The JVM file adapter uses a versioned JSON snapshot, file lock, forced temporary write and atomic replacement. Room uses a snapshot plus separate audit table in one transaction. Both adapters preserve action history and fail on incompatible/corrupted state. They assume trusted local storage and a single active application process.

Recovery cancels never-applied intents rather than replaying old proposals. Surviving old-runtime temporary rules are removed and confirmed inactive. Old monotonic cooldown values are replaced with a conservative 60-second cooldown in the new epoch. Unknown outcomes block new dispatch until resolved. A reconciliation record describes local enforcer evidence; independent live endpoint verification remains an M2 gate.

No power-loss, hostile file tampering, multi-process dispatch, retention/compaction, background scheduling or live VPN guarantee is claimed. The default memory adapter is not durable unless an explicitly persistent adapter is injected.

## Next steps

1. Configure Android SDK platform 36 and run Room build/instrumentation tests on an emulator or device.
2. Wire one application-scoped Room store and enforcer into the Android ViewModel; restore persisted timelines and run recovery before reporting rule state.
3. Validate actual Android process recreation; add explicit evidence-retention/compaction behavior.
4. Evaluate forwarding libraries and establish the live manual-rule/owned-endpoint baseline.
