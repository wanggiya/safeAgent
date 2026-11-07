# Implementation status

Updated 2026-11-07. See DEVELOPMENT_PLAN.md for the agreed architecture, PHONE_DEMO.md for the tester walkthrough, and ANDROID_BUILD_REPORT.md for the APK/toolchain report.

## Current checkpoint

- Kotlin policy and investigation core implemented with bounded provider calls, deterministic validation and typed evidence/actions.
- Workflow storage contract, atomic action reservation/outbox, budgets, cooldowns, approval consumption and append-only history implemented.
- Recovery inspects persisted intents, removes old-runtime temporary rules, retains uncertainty and avoids duplicate effects or extended expiry.
- File-backed JVM adapter and Android Room adapter implemented.
- Native phone demo implemented: four scenario cards, run button, plain-language results, timeline/details and saved history. Room and a lifecycle-aware ViewModel are wired through an application-scoped session.
- Installable debug APK built at artifacts/PhoneDefender-Demo.apk. It requires Android 8.0/API 26 or newer.
- Launcher icon, themed icon and explicit backup/transfer exclusions added.
- Room v1 schema exported and retained for future migration work.

M1 remains in progress until phone/emulator UI, database and process-recreation validation pass. Live VPN and ESP32 work remain pending; the app is explicitly a simulation.

## Passed validation

- All 41 JVM tests: 7 policy, 12 simulation/workflow, 18 disk-backed recovery and 4 phone-session tests; zero failures/errors/skips.
- Android app debug APK compilation/assembly.
- Android Room compilation and schema export.
- App UI and Room instrumentation test APK compilation.
- Android lint and APK signature verification.
- APK manifest inspection: expected package/API levels and launcher; no Internet or VPN permission.

See ANDROID_BUILD_REPORT.md and artifacts/build-manifest.json for the final APK fingerprint, size and lint issue count. Generated APKs are not stored in Git.

## Environment setup

The user accepted the SDK license. Android API 36 and build tools 35.0.0 are installed in D:\Android\android-sdk. Ignored android/local.properties points there. No SDK license question remains pending.

## Unverified device behavior

No Android phone was connected, and the configured emulator has no installed system image. Android instrumentation tests have compiled but have not run. No APK launch, visual inspection, rotation, Room runtime/reopen behavior or actual Android process-death test is claimed passed.

Next gate: install the APK on a test phone and follow PHONE_DEMO.md; connect a device/emulator to run the compiled UI/Room tests.

## Persistence and simulation scope

The JVM file adapter uses a versioned JSON snapshot, file lock, forced temporary write and atomic replacement. Room uses an authorization snapshot and separate audit table in one transaction. Both preserve consumed history and fail on corrupt/incompatible state; one active application process and trusted local storage are assumed.

Phone scenarios execute the real policy/recovery core using synthetic requests and model output. A completion event is saved only after test checks finish; interrupted runs remain incomplete. Phone-process startup restores only inactive simulated receipt history and reconciles records, never recreating a test block. This startup fixture is not a live VPN ledger implementation.

No live traffic forwarding, production security effectiveness, power-loss durability, hostile file-tampering resistance, multi-process dispatch or retention/compaction guarantee is claimed.

## Next steps

1. Run phone/emulator UI and Room tests and the tester walkthrough.
2. Validate real Android process recreation, rotation and saved-history behavior.
3. Add explicit evidence retention/compaction.
4. Evaluate forwarding libraries and establish the live manual-rule/owned-endpoint baseline.
