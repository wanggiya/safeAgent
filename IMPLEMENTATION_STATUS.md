# Implementation status

Development started 2026-11-06. The detailed agreed design and gates are in DEVELOPMENT_PLAN.md; build/run instructions are in android/README.md.

## Current checkpoint

- M0: local repository, initial plan commit, ignore rules, line-ending rules, pinned Gradle wrapper and JVM build foundation exist. Android environment verification remains pending.
- M1.1: JVM core and simulation build independently of Android SDK configuration. Optional Android Compose project skeleton exists.
- M1.2: first policy implementation and boundary tests exist: schema/scope/evidence/expiry/TTL, policy version, budgets, duplicate checks, cooldown and approval digest binding.
- M1.3: in-memory three-role workflow exists with deadline, rejection, uncertainty and rollback states. Durable transitions/outbox, approval resumption, persisted budgets and restart reconciliation remain pending.
- M1.4: executable deterministic simulator exists with virtual clock, request attempts, separate endpoint receipts, target/control verification and expiry.
- M1.5: initial Compose source screen exists; Room, ViewModel and detailed evidence UI remain pending. Android build/device tests have not been run.
- M1.6: initial run instructions and known limitations documented; complete milestone handoff remains pending.

M1 is in progress. Existing TODO.md tasks retain their live acceptance gates; no live protection or hardware work is claimed complete.

## Validation

The final JVM build and executable simulation passed. All 18 test methods passed (7 policy, 11 simulation), with zero failures, errors or skips. This includes the regression checks for uncertain execution timeout and role-to-role context.

The executed command, from android/, was:

    .\gradlew.bat :core:test :simulation:test :simulation:run --no-daemon --console=plain

The simulated result was SUPPORTED; target requests were restored after virtual expiry. These results do not establish VPN functionality or security effectiveness.

Available environment: Java 21.0.1 and Gradle 8.13. No Android SDK location was found in the standard paths checked or in ANDROID_HOME/ANDROID_SDK_ROOT. The Android skeleton is unverified; no dependencies, SDK or emulator installation is represented as complete.

## Immediate next slice

Introduce a durable workflow-store interface and execution intent with fake persistent storage; test crashes before apply and after apply but before receipt persistence. Carry budget/cooldown/idempotency state across coordinator replacement and implement conservative temporary-rule cleanup. Then connect the same contract to Room and build/test the Android app.
