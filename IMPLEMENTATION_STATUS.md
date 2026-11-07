# Implementation status

Updated 2026-11-06. The agreed design is in DEVELOPMENT_PLAN.md. Build instructions are in android/README.md and the recovery validation matrix is in android/RECOVERY_VALIDATION.md.

## Current checkpoint: durable workflow and conservative recovery

- M0: repository, pinned Gradle/JVM build, ignore rules and optional Android build configuration exist.
- M1.1-M1.2: typed domain, policy checks and deterministic provider/simulator remain available.
- M1.3: workflow-store contract, atomic incident/action reservations, persisted model-call counts, action IDs, cooldowns, approval consumption, receipts and append-only timelines implemented. Approval resumption revalidates current policy and evidence. Recovery inspects unfinished actions, confirms removal/expiry, preserves uncertain states, and never replays an old block.
- M1.4: disk-backed JVM adapter and crash/restart validation implemented. The command-line recovery demo reopens the store and replaces the coordinator while retaining the simulated enforcer ledger.
- M1.5: phone demo interface implemented with four scenario cards, a run button, plain-language results, timeline/details and saved history. An application-scoped Room store/session is connected through a lifecycle-aware ViewModel. Room and Compose instrumentation tests are written; Android build/device validation remains pending.
- M1.6: run instructions, test matrix, result summary and remaining limitations updated.

M1 remains in progress until Android database/UI and process-recreation gates are validated. Live TODO.md gates are unchanged; no phone-wide protection or ESP32 functionality is claimed.

## Validation results

All 41 JVM tests passed: 7 policy tests, 12 simulation/workflow tests, 18 file-backed recovery integration tests and 4 phone-demo session tests. There were zero failures, errors or skipped tests.

From android/:

    .\gradlew.bat :core:test :simulation:test --no-daemon --console=plain
    .\gradlew.bat :simulation:run --args=--recovery --no-daemon --console=plain

The recovery demonstration passed with one resolved action, zero unresolved actions, restored synthetic target access, rejected duplicate execution and exactly one apply effect. Store state is saved in a new temporary directory printed by the demo.

Coverage includes failed intent and receipt commits, crashes before/after enforcement, concurrent coordinators, repeated restarts, clock epochs, cooldown preservation, unknown/altered enforcement state, removal failures, approval consumption, corrupted schemas, abandoned temporary writes, audit-history rewrite rejection and recovery-commit failure. The complete matrix is in android/RECOVERY_VALIDATION.md.

## Android validation barrier

Attempted:

    .\gradlew.bat -PwithAndroid=true :storage:assembleDebug :storage:assembleDebugAndroidTest --no-daemon --console=plain

Fixed the shared Kotlin/Android plugin classloader configuration during this check. The final attempt reached Android storage task dependency resolution and stopped with: SDK location not found. Configure ANDROID_HOME or android/local.properties with sdk.dir.

An additional SDK location was found at D:\Android\android-sdk, containing platforms 31/33 and build tools 32. API 36/build tools 35 installation was attempted and stopped at the unaccepted Google SDK license. A license-acceptance question is pending; no license was accepted automatically. The ignored android/local.properties now points to this SDK.

No Room compilation, instrumentation result, APK launch or actual Android process-death behavior is marked passed. Room schema export and later migration tests must be verified with the SDK. The two instrumentation tests cover database close/reopen and rollback when the audit insert fails after a candidate snapshot update.

## Persistence scope

The JVM file adapter uses a versioned JSON snapshot, file lock, forced temporary write and atomic replacement. Room uses a snapshot plus separate audit table in one transaction. Both adapters preserve action history and fail on incompatible/corrupted state. They assume trusted local storage and a single active application process.

Recovery cancels never-applied intents rather than replaying old proposals. Surviving old-runtime temporary rules are removed and confirmed inactive. Old monotonic cooldown values are replaced with a conservative 60-second cooldown in the new epoch. Unknown outcomes block new dispatch until resolved. A reconciliation record describes local enforcer evidence; independent live endpoint verification remains an M2 gate.

No power-loss, hostile file tampering, multi-process dispatch, retention/compaction, background scheduling or live VPN guarantee is claimed. The default memory adapter is not durable unless an explicitly persistent adapter is injected.

## Next steps

1. Obtain the user SDK-license decision, install API 36/build tools 35, and build the phone APK and Android tests.
2. Validate the phone interface and Room transactions on a device/emulator; confirm saved history and rotation/process-recreation behavior.
3. Validate actual Android process recreation; add explicit evidence-retention/compaction behavior.
4. Evaluate forwarding libraries and establish the live manual-rule/owned-endpoint baseline.

## Phone interface

See PHONE_DEMO.md for the no-terminal tester walkthrough. Four JVM-tested scenarios drive the existing policy/recovery core; they are not prerecorded timelines. A test-completion event is persisted only after its checks finish. Tests cover all scenarios, saved-history restoration, serialized runs and interrupted tests remaining incomplete. The app restores only inactive simulated receipt history after process startup; this is not a live VPN recovery implementation.
