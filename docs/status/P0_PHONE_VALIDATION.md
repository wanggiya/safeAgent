# P0-1 phone validation

Prepared 2026-11-13. Status: DONE for P0-1 simulation-demo acceptance, with limits below.
Scope: the Android simulation app, not ESP32 sensing or live VPN protection.
No device acceptance result is recorded until the corresponding check runs on the phone.

## P0-1 acceptance closure

P0-1 demo acceptance is recorded as complete: app installation/launch, all four simulated scenarios,
history, activity recreation, technical details, two Room tests, and persisted completed history across
an actual process restart have real device evidence. Rotation/history and improved responsiveness
also have explicit user reports. Detailed automated versus manual evidence is distinguished below.

Remaining physical cycles 3-5: the user reported completing all three. The 180.08-second ADB listing
monitor captured ZERO disconnect/reconnect transitions; these cycles are USER-REPORTED ONLY.
The final independent check returned `device`, `p0-final-connection-ok`, Stay awake `0`, and
MainActivity `Status: ok`. This verifies the final data connection, not each intervening cycle.
There is no claim of five independently observed reliable reconnects. The additional ADB stress
check is INCONCLUSIVE and retained as a limitation; it is developer tooling, not the future sensor link.

Local monitor evidence: lab/results/p0-1/remaining-reconnects.jsonl and remaining-reconnects-summary.json.
The monitor saved its summary, then its final logging call raised a duplicate elapsedSeconds TypeError.
The logger was corrected locally; the physical cycles were not rerun and no missing observation was
invented. The summary's observed transition count remains zero. No host recovery was used during it.

Known limits: actual interruption during a running simulation, precise active-run physical rotation
timing, matched scrolling benchmarks, live protection, and ESP32/phone transport are UNVERIFIED.
The latter capabilities belong to later cards. P0-2 hardware facts remains TODO. No commit/push.

Current verified baseline: APK installed on Samsung SM-A037U / Android 13; six Compose UI tests
and two Room tests passed. Stay awake was restored to 0 and read back through ADB. Earlier failed
attempts below are historical. The human walkthrough and physical rotation remain pending.

Latest responsiveness follow-up: user reported no disappearance/freezing after the rotation/history
walkthrough. Delivered a non-debuggable local performance variant; all six UI tests PASSED (21.031 s),
three-launch median WaitTime was 1193 ms versus debug 3684 ms, and user reported "Noticeably smoother".
See P0_PHONE_PERFORMANCE.md for method, rendering limitations, artifact and failed R8 candidate details.
Stay awake was restored to 0 again and verified. Physical reconnect coverage is still 2/5.

## Connection

### Five-minute connection and process restart checks

Verified 2026-11-13 on the same Samsung phone:

- Connection: 30 read-only `adb -s <phone-serial> shell echo p0-connection-ok` probes,
  scheduled ten seconds apart, each bounded by a five-second timeout. All 30 passed,
  zero failed/timed out; total observation window 300.05 seconds. No ADB restart or recovery
  command was used during this window. This is a bounded observation, not proof of future reliability.
- Actual process restart: captured the app PID, force-stopped only `dev.phonedefender.app`,
  verified its process disappeared, then launched MainActivity and verified a new PID.
  After five seconds, stopped the app again to read a consistent database copy, compared it with
  the pre-launch copy, and reopened the app. Both launches returned `Status: ok`.
- Saved-data integrity: SQLite integrity checks passed for both copies; 6 incidents, 3 actions
  and 47 audit rows were retained. Incident contexts, existing timeline entries and completion
  markers were preserved. No app data was cleared and no scenario was created by this check.
- Limit: the restart check verified persisted data and process replacement. Opening individual
  history records in the UI, physical rotation, and killing an actively running simulation remain
  UNVERIFIED. The existing records did not exercise an unfinished run across actual process death.
- Five physical unplug/replug cycles are pending user assistance; no reconnect pass is claimed.

Reconnect update: cycle 1/5 PASSED after the user reported unplugging, reconnecting and unlocking.
ADB reported `device`, shell echo returned `p0-reconnect-1-ok`, and MainActivity launch returned
`Status: ok` without an ADB recovery command. At the subsequent check, keyguard reported
`showing=true`; unlocked UI readiness is therefore not verified for this cycle. Four cycles remain.

Reconnect cycle 2 did NOT PASS: the initial ADB list was empty, and all six follow-up checks over
a nominal twenty-second detection window remained empty. Shell probes failed with device not found.
One subsequent host ADB restart did not recover detection. Windows PnP inspection found no matching
Samsung phone/ADB interface at that checkpoint (the Samsung NVMe disk is unrelated). This does not
identify a cable, port or phone fault. No UI tests or phone settings changes occurred in this attempt.
Current physical reconnect result: 1 pass, 1 unsuccessful attempt; three planned cycles not attempted.

Cycle 2 retry: the user reported the phone had not been charging but was now charging. ADB then
reported `device`, shell echo returned `p0-reconnect-2-retry-ok`, and MainActivity returned `Status: ok`.
Data connectivity recovered without another host recovery command. Keyguard still reported
`showing=true`; unlocked UI testing remains pending. Cycle 2 is a recovered pass with its initial
failure retained. Current result: 2/5 cycles completed (one required a physical connection correction),
3 not attempted. The precise cause of the initial loss of power/data remains undiagnosed.

Post-reconnect UI validation: ADB remained authorized and keyguard read `showing=false`.
Ran the same direct instrumentation command for `dev.phonedefender.app.PhoneDemoUiTest` again:

    Time: 49.3
    OK (6 tests)
    INSTRUMENTATION_CODE: -1

All six UI tests PASSED after reconnect recovery. Local output is ignored at
lab/results/p0-1/ui-after-reconnect.txt. This verifies UI operation after the recovered connection;
it does not count as another physical reconnect cycle or physical rotation/human acceptance.

Local evidence (git-ignored): lab/results/p0-1/connection-soak.jsonl,
connection-soak-summary.json, process-restart-summary.json, and restart-before/restart-after database
copies. The local scripts are connection-soak.ps1 and verify-process-restart.py in that same directory.
Raw phone identifiers and database contents remain outside tracked documentation.

Reproduction uses `adb shell am force-stop dev.phonedefender.app`, `adb shell pidof dev.phonedefender.app`,
and `adb shell am start -W -n dev.phonedefender.app/.MainActivity`. Debug-only `run-as` reads were
restricted to our app's phone-demo.db and WAL; comparisons used Python's standard-library sqlite3.

Connect the phone to the Windows computer using a data-capable USB cable. Unlock the phone, enable
USB debugging in Developer options, and approve the computer's USB-debugging authorization prompt.
The ESP32 can stay disconnected. USB debugging is for development testing, not a future end-user requirement.

Preflight command:

    D:\Android\android-sdk\platform-tools\adb.exe devices -l

Initial observation on 2026-11-13 (historical; the phone was subsequently connected):

    List of devices attached

No device was listed at this initial checkpoint. User confirmed the phone was not connected yet.
The later installation and actual phone-test results are recorded below.

### Connection update

The phone was subsequently connected. An initial offline transport recovered with adb reconnect
offline, and property queries, installation and app launch succeeded. The first UI run encountered a
locked/dozing display: all six tests failed before scenario execution with "No compose hierarchies
found". Diagnostics showed mWakefulness=Dozing and keyguard showing=true.

The test harness now checks for an unlocked phone, keeps only the test activity awake, and permits
an initially absent Compose root while waiting for the actual ready/result state. It does not bypass
keyguard or change system screen-timeout settings. That test package compiled successfully.

A subsequent connected-suite attempt ran no tests because the USB transport was offline. Reconnect
then reported unauthorized; a fresh user approval of the phone's USB-debugging dialog is required.
Raw first-attempt XML is preserved locally in ignored lab/results/p0-1/attempt-1-ui.xml.

### Further device results

An authorized/unlocked preflight succeeded, but the 30,000 ms screen timeout expired during the
Gradle setup/install phase. All six UI cases then failed the explicit unlocked-phone prerequisite;
none passed a scenario assertion. With --continue, both Room tests ran and PASSED on the phone.
Raw Room XML is local/ignored at lab/results/p0-1/room-device-results.xml; the third UI attempt is
preserved at lab/results/p0-1/attempt-3-ui.xml.

The user authorized a temporary USB-only keep-awake setting. The original global value was 0;
temporary value 2 was applied and USB powered=true was verified. Subsequent debugging transports
became offline/unauthorized and then disappeared, preventing further UI runs and automated restoration.
The local backup lab/results/p0-1/wake-setting-backup.json tracks restoration as pending. The user was
asked to switch Developer options -> Stay awake OFF manually and reconnect with a stable data cable.
Do not claim restoration until verified by ADB or explicitly reported by the user.

Latest user confirmation: "Stay awake is off and phone is reconnected". Restoration is now
USER-REPORTED; an independent settings read remains UNVERIFIED. The next ADB check showed offline;
`adb reconnect offline` then showed unauthorized. No further UI tests executed and no setting was changed.

Windows diagnostics found one ADB server under the normal Windows account, ADB 34.0.1, and driver
error code 0 for the Samsung USB/composite/ADB interfaces. This does not establish cable reliability.
No private key or unique phone identifier is stored in this report.

## Device and build record

### Latest successful UI execution

Restarting the host ADB server recovered an authorized connection. The phone was unlocked
(`showing=false`) and Stay awake read 2, correcting the earlier user-reported OFF state.
The already-installed test package was executed directly without Gradle setup delay:

    adb -s <phone-serial> shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner

Actual output:

    Time: 38.991
    OK (6 tests)
    INSTRUMENTATION_CODE: -1

All six UI tests PASSED on Samsung SM-A037U / Android 13. Output is preserved locally in
ignored lab/results/p0-1/ui-direct-instrumentation.txt. Earlier failures above remain historical.
The earlier two Room passes remain valid; the combined Gradle command has not subsequently passed.
Physical rotation, actual process death/relaunch and the complete human walkthrough remain UNVERIFIED.
After the tests, `settings put global stay_on_while_plugged_in 0` succeeded and a subsequent
`settings get global stay_on_while_plugged_in` returned `0`: Stay awake restoration is ADB-VERIFIED.
The demo was reopened with `am start -W`; Android returned `Status: ok`.

| Field | Value |
| --- | --- |
| Manufacturer/model | Samsung SM-A037U (read from device) |
| Android version/API | Android 13 / API 33; compatible with minimum API 26 |
| Security patch / RAM | 2024-05-01; reported MemTotal 2,850,444 kB |
| CPU ABIs | arm64-v8a, armeabi-v7a, armeabi |
| APK installed | PASS: streamed install returned Success; no pre-existing demo package was found |
| Prepared APK SHA-256 | 67ab13024516f867dd3f3b06f27fb23986a7ceabf69110e1574069b0de67f607 |
| UI/device report | Latest direct run: 6 UI passes; earlier Room run: 2 passes; earlier failures retained below |

Keep raw device serials, screenshots and logs in ignored lab/results/ if needed. Do not record IMEI,
Android ID, personal app lists or unrelated phone content. Do not clear an existing app database just
to make a test pass; keep saved demo history unless the user authorizes a reset.
The Gradle property android.injected.androidTest.leaveApksInstalledAfterRun=true is configured so the
test runner does not automatically uninstall the app at the end. Its on-device behavior still needs
verification. See the Android Gradle Plugin option definition:
https://android.googlesource.com/platform/tools/base/+/77b69cf85219f333699ba865d83ad999cbd8e077/build-system/gradle-core/src/main/java/com/android/build/gradle/options/BooleanOption.kt

## Automated checks

Windows, from android/:

    .\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest :storage:assembleDebugAndroidTest --console=plain --no-daemon
    .\gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest --console=plain --no-daemon

The UI suite includes six tests: block/control/expiry/history, harmless traffic, malformed response,
synthetic restart recovery, activity recreation, and policy/evidence details. The Room suite includes
two tests for database close/reopen and transaction rollback. Compilation is not a device-test pass.
ActivityScenario.recreate() tests activity recreation; it is not an actual process-death test.

| Check | Result |
| --- | --- |
| Updated app and test packages compile | PASS on Windows, 2026-11-13 |
| Android lint | PASS, zero issues |
| Six Compose device tests | PASS: direct instrumentation, 6 tests in 38.991 seconds |
| Two Room device tests | PASS on Samsung SM-A037U / Android 13: 2 tests, 0 failures/errors/skips |

Actual build output:

    BUILD SUCCESSFUL in 1m 4s
    152 actionable tasks: 18 executed, 134 up-to-date

The compiled app signature passed apksigner verification. The updated prepared artifact is
artifacts/PhoneDefender-Demo.apk (10,941,985 bytes); artifacts/build-manifest.json records its hash.
At that preparation checkpoint a second adb devices -l check still returned an empty device list.
Installation, launch and device-test attempts subsequently occurred as described above. No app data
was cleared. The app remained installed after the failed UI run.

Actual launch output:

    Performing Streamed Install
    Success
    Status: ok
    Activity: dev.phonedefender.app/.MainActivity

First connected run:

    Starting 6 tests on SM-A037U - 13
    Tests on SM-A037U - 13 failed: There was 6 failure(s).
    BUILD FAILED in 1m 36s

After the test-harness prerequisite/synchronization changes:

    BUILD SUCCESSFUL in 20s
    75 actionable tasks: 4 executed, 71 up-to-date

Second connected run, with --continue to report both modules:

    BUILD FAILED in 16s
    125 actionable tasks: 2 executed, 123 up-to-date

Both modules reported an offline device; no scenario or Room test result is counted from that run.

Third connected run (after a successful authorized/unlocked preflight):

    Starting 6 tests on SM-A037U - 13
    Tests on SM-A037U - 13 failed: There was 6 failure(s).
    Starting 2 tests on SM-A037U - 13
    Finished 2 tests on SM-A037U - 13
    BUILD FAILED in 1m 30s
    125 actionable tasks: 2 executed, 123 up-to-date

The build failed because the UI cases hit the lock-screen prerequisite. Room XML independently
confirms auditInsertFailureRollsBackSnapshotUpdate and closeReopenAndFailedTransactionPreserveBudgetAndTimeline
both passed. Later UI retries were stopped before instrumentation because the phone was unavailable.

## Phone walkthrough

User-reported manual result: after the requested rotation and history walkthrough, the user said
"nothing disappears or freezes" and reported that the phone felt sluggish. Rotation/history review
are recorded as USER-REPORTED PASS, not instrumented observations. Exact timing of rotation relative
to active execution and objective responsiveness remain UNVERIFIED at this checkpoint.

| Check | Expected behavior | Result |
| --- | --- | --- |
| First launch | App opens without crash; demo banner is visible | PASS: Android launch plus automated UI assertions |
| Temporary block | Target blocked, allowed control works, expiry restores target | PASS: automated on-device simulation checks |
| Harmless traffic | No block created | PASS: automated on-device simulation checks |
| Unsafe response | Malformed model response causes no enforcement | PASS: automated on-device simulation checks |
| Restart recovery | Synthetic interruption recovered without duplicate application | PASS: automated synthetic recovery; actual mid-run process death UNVERIFIED |
| History | Completed results can be reopened | USER-REPORTED PASS: nothing disappeared or froze |
| Rotate during a run | Selection/progress/result remains coherent; no duplicate run | USER-REPORTED no disappearance/freeze; active-run timing/duplicates UNVERIFIED |
| Close/reopen app | Saved history persists | Stored-data persistence PASS; manual UI review UNVERIFIED |
| Actual process stop/relaunch | Saved history persists; unfinished runs are not falsely passed | Saved completed history PASS; active-run interruption UNVERIFIED |
| Simulation label | Visible on lab, history and result screens | Lab/result banner asserted; history simulated-result label asserted; full manual label audit UNVERIFIED |

Record the test date, non-unique device facts, exact commands, actual pass/fail counts and report paths
after execution. P0-1 acceptance is now recorded above with limits; P0-2 hardware facts is a separate card.
