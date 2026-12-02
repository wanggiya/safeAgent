# M5 optional Explainer — software checkpoint, 2026-11-30

Actual airplane-mode follow-up on Samsung SM-A037U passed. Windows Gradle
`:app:assembleDebugAndroidTest` reported `BUILD SUCCESSFUL in 45s`. After installing
the test APK with `adb install -r`, airplane mode was enabled and Wi-Fi disabled.
`adb shell am instrument -w -e airplaneCheck true -e class dev.phonedefender.app.models.AirplaneExplanationUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`
returned `OK (1 test)` in 4.296 seconds. The test used the production Android
connectivity check, simulated finding, temporary consent, and zero cloud attempts.
The original airplane mode off and Wi-Fi on settings were restored and read back.
The source now requires the explicit `airplaneCheck` test argument for discovery
in routine suites. That opt-in guard was added after building the tested APK.
M5 fake-provider/offline acceptance is complete. Real API validation is pending.

Samsung follow-up: USB approval succeeded. Both APKs installed with `adb install -r`.
`CloudSetupTest`, `ExplanationUiTest`, `CloudSetupUiTest`,
`ExplanationNavigationUiTest`, and `ModelPrivacyUiTest` returned `OK (11 tests)`
in 41.366 seconds. USB wake was restored to 7. Fourteen posture, radio, history,
and demo regressions passed in a batch that also reported one initialization
error due to an incorrect package name for `GuidedReviewUiTest`. Running that
test from `dev.phonedefender.app.actions` returned `OK (1 test)` in 16.665 seconds.
The offline test used a simulated network state. The actual airplane-mode
walkthrough and real API test remain pending.

Subsequent emulator validation used the existing Pixel 3a API 34 AVD, since the
Samsung still reported unauthorized. `CloudSetupTest`, `ExplanationUiTest`, and
`CloudSetupUiTest` returned `OK (8 tests)` in 15.528 seconds. Simulated radio
navigation passed. The privacy regression initially failed because it tried to
find a budget button before the lazy list composed that row. The test now scrolls
the parent list first. Final app build, test APK build, and lint returned
`BUILD SUCCESSFUL in 1m 8s`. The radio navigation method and privacy regression
then returned `OK (2 tests)` in 4.697 seconds. Tests used fake providers. Physical
phone acceptance, the real airplane-mode walkthrough, and the real API remain pending.

## Resume attempt — phone restart deferred by user

User reported the upgrade finished and requested continuing. Windows detects the
phone, but ADB reports unauthorized/offline. Restarted the same Windows ADB server,
refreshed offline transport, and user tried revoke approvals/debug off-on/reconnect.
Computer key metadata and ADB auth log confirm the existing key loads and the host
sends its public-key approval request. Original keys were not changed/deleted.
No on-phone shell access, install, test, wake or app-data change in this attempt.
Phone reboot requested as the next non-destructive user step; cause UNPROVEN.
User chose "I'll restart it later". Stop phone access attempts until the user is
ready. No ADB key deletion/regeneration, phone reset or security-feature weakening.

Added ExplanationNavigationUiTest2: radio example detail -> SIMULATION template,
and actual debugging REVIEW -> LIVE generic template; both assert no model call.
Fixtures enable consent and inject an online fake so accidental automatic calls
would reach the counter rather than being hidden by an offline/consent gate.
Prepared total is now10 new Android checks, none run yet. Windows command:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebugAndroidTest :app:lintDebug --console=plain --no-daemon
```

Actual output: `BUILD SUCCESSFUL in 33s`;107 tasks7 executed/100 up-to-date.
Final fixture-hardened harness/lint rerun: `BUILD SUCCESSFUL in 34s`;107 tasks7
executed/100 up-to-date. No app runtime change or device test.
This run compiled navigation checks and linted the app; it did not rerun the
previous347 JVM checks(unchanged core/provider code). Device acceptance and API
test remain pending. Add ExplanationNavigationUiTest to the device command below.

At the original software checkpoint, phone tests and real API tests were pending. The user's
phone is upgrading; user explicitly requested continuing without phone tests.
Do not add a real API key or make a real API call until the fake-provider phone
checks below pass. No ESP32 needed; the old board's reassignment/backup is separate.

## Implemented

Radio current/history detail and phone posture REVIEW/UNKNOWN results link to one
non-exported ExplanationActivity. The fixed template is immediately available,
followed by a user-requested Explain with AI control. Mode, historical state,
incomplete evidence and snapshot/uncertainty labels are independent of model text.
No auto request on navigation/recreation/detector events. Only enum-based M4
context is sent; IDs/hashes/raw radio rows/names/app inventory stay out.

Pure ExplanationSession admits one job, retains a same-request job over rotation,
rejects old-generation results, and cancels on leaving. No job/result persisted
across process death; reopening never auto-replays. UI source labels distinguish
template/cloud/cache/local and mark AI unverified. Plain Text, no model-generated
links, intents, buttons or action selection. Original policy/action cards remain.
Offline/provider errors/budgets/consent changes retain the template with closed
reason text. Failed/cancelled reservations still count under M4.

Personal API setup accepts explicit HTTPS endpoint/model/key. Saving/removing is
serialized, revokes consent first and makes no API call. No preconfigured provider.
Profile metadata/revision are in private preferences; key uses M1 Keystore. Setup
blocks screenshots, uses password keyboard and does not save keys in Bundle or
ViewModel. Save/disposal clears the entry; JVM strings cannot be fully zeroized.
Configured host/model are shown before permission is enabled. No credential is
read back into a text field. A stale profile cannot acquire a replacement key for
its old endpoint: key retrieval validates revision/endpoint/model/dialect under
the same lock used by setup. M5 reviewed and fixed this cross-configuration risk.

AppExplanations shares M4 controls, caches per configuration revision, supplies
validated-network indication(no probe) and creates a single-attempt M1 provider
only inside the reserved call. INTERNET permission added for this explicit path.
Network-capability errors become offline fallback. Debuggable-only internal
instrumentation injection has no intent/file/release activation path. No Qwen,
LAN, general agent framework, dependency upgrade, protocol or firmware change.

## Software verification

Windows, in `android`:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :core:test :simulation:test :cloud:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

First full build: `BUILD SUCCESSFUL in 4m 2s`;131 tasks44 executed/87 up-to-date.
Follow-up: `BUILD SUCCESSFUL in 3m 29s`;131 tasks13 executed/118 up-to-date.
XML: **347 JVM tests**, core294 + simulation35 + cloud18, zero failures/errors/
skips. Cached unchanged results reused in follow-up; first run executed tests.
Five new pure session tests cover no auto call, duplicate tap, same-request
rebind, cancellation/late noncooperative result, error/template and clearing state.
The M1/M4 fake-server/privacy/budget tests also pass. No real provider configured.

Final Android packaging/lint/harness: `BUILD SUCCESSFUL in 2m 23s`;
125 tasks16 executed/109 up-to-date, including the final credential/profile binding,
network-capability failure fallback and all eight Android test methods. Both APKs
built, lint passed. They were not installed on the upgrading phone.

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

Eight new Android tests are prepared, **not run**: CloudSetupTest3 encrypted save/
revoke/remove, unsafe endpoint/navigation and stale key/profile binding;
ExplanationUiTest4 template/source/history/quality/no-auto-call, rotation, offline,
revoked consent and invalid-action JSON/case budget; CloudSetupUiTest1 synthetic
setup/password rotation/screenshot flag. Compilation is not proof they pass.

ADB initially unauthorized, then Windows no longer detected the phone. User
reported it is upgrading and directed no phone tests for now. No M5 APK installed,
no phone preference/wake/network setting changed, no ESP32 operation or API test.
No Python/Room/firmware suites rerun(unchanged). No UI usability/performance claim.

## Resume on phone after upgrade

Only after user reconnects an unlocked authorized phone, install both debug APKs
with `adb install -r` to preserve app data. Tests use synthetic keys and .invalid
endpoints and restore original model preferences; no real account is needed.

```text
adb shell am instrument -w -e class dev.phonedefender.app.models.CloudSetupTest,dev.phonedefender.app.models.ExplanationUiTest,dev.phonedefender.app.models.CloudSetupUiTest,dev.phonedefender.app.models.ExplanationNavigationUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class dev.phonedefender.app.models.ModelPrivacyUiTest,dev.phonedefender.app.posture.PostureUiTest,dev.phonedefender.app.findings.RadioFindingsUiTest,dev.phonedefender.app.findings.RadioHistoryUiTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
```

Also verify actual radio example/history -> explanation and posture REVIEW ->
explanation links, cancellation/Back, privacy-return clearing, and process-reopen
template/no replay. Run a temporarily consented actual airplane-mode/offline demo
and restore connectivity afterward; no such setting change was attempted now.
Adjust tests only from actual failures, keep failure evidence, and record real output.
Device acceptance remains open; do not close M5 or start the real API test yet.

## After those checks pass

User selects a supported provider, full schema-capable HTTPS endpoint, model ID and
personal key in the secure setup screen. Save without testing, review destination
and disclosure, then explicitly enable cloud permission and request one synthetic
SIMULATION explanation under a small budget. Verify source/budget/fallback; never
paste keys in chat/repo/logs. Real API/TLS/model compatibility, actual provider
refusal/latency/cost, local Qwen and new ESP32 validation remain UNTESTED.
No GitHub push; local software checkpoint only. Earlier hardware records/photos
remain separate uncommitted work and are preserved, not bundled into M5.
