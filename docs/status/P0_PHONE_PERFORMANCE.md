# P0-1 phone responsiveness

Verified 2026-11-13 on Samsung SM-A037U, Android 13/API 33. This is the simulation app only.

## Delivered change

Added a `performance` app build type: non-debuggable, release-based, signed with the existing local
debug certificate, same package/version code, version name `0.1-simulation-performance`. It updates
the debug installation using `adb install -r`; no app data was cleared. Debug remains the default.
No UI, policy, database schema or dependency change was needed for this performance adjustment.
No system animation, power-saving or unrelated phone setting was changed.

R8/resource shrinking are OFF in the delivered variant. An initial minified candidate launched
quickly, but separate AndroidX/Compose instrumentation depended on runtime classes removed by R8
(Intrinsics, Trace, LazyKt, then JobKt). Candidate keep rules were investigated and removed; no broad
runtime keep rules or annotation-warning suppressions remain. Those candidate test failures are
not app scenario passes. An external test harness is needed before adopting that minified candidate.

## Measurements

Same phone, existing history retained, three process-cold launches per build using force-stop then
`adb shell am start -W -n dev.phonedefender.app/.MainActivity`, with three seconds between launches.
Filesystem caches were retained. These are small diagnostic samples, not a formal benchmark or
time-to-loaded-history measurement; debug was measured first, so order/cache effects are not isolated.

| Build | Android WaitTime samples (ms) | Median (ms) |
| --- | --- | --- |
| Existing debug | 3714, 3641, 3684 | 3684 |
| Delivered non-debuggable performance | 1230, 1193, 1180 | 1193 |

Android TotalTime samples were 3709/3635/3678 ms for debug and 1226/1188/1172 ms for performance.
An earlier abandoned minified candidate measured median WaitTime 953 ms; that is not the delivered
APK and must not be reported as its performance.

Initial debug rendering counters mixed prior automated/manual work: 379 frames, 231 janky (60.95%),
median 44 ms, 95th percentile 150 ms. After resetting only our app's gfxinfo counters and asking the
user to scroll the lab/history and open a result, the final build recorded 203 frames, 55 janky
(27.09%), median 19 ms, 95th percentile 53 ms. These workloads are not matched; no controlled jank
reduction percentage is claimed. Missed frames remain, so this does not establish consistently smooth
rendering. The user independently reported the final build was "Noticeably smoother".

## Validation and artifact

Windows command from android/:

    .\gradlew.bat -PwithAndroid=true -PphoneTestBuildType=performance :app:assemblePerformance :app:assemblePerformanceAndroidTest :app:lintPerformance --console=plain --no-daemon

Actual output:

    BUILD SUCCESSFUL in 1m
    131 actionable tasks: 30 executed, 101 up-to-date

Lint: `No issues found.` APK signature verification passed and matched the installed debug signer.
Manifest inspection confirmed the performance version and no debuggable application flag.
Both app and matching test APK installs returned `Success`. Direct instrumentation:

    adb -s <phone-serial> shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner

Actual result:

    Time: 21.031
    OK (6 tests)
    INSTRUMENTATION_CODE: -1

This covers all four scenarios, history, activity recreation and technical details on the final
non-debuggable build. The two earlier Room passes are historical; not rerun in this adjustment.
Core/simulation logic was unchanged, so JVM tests were not rerun for this build-only adjustment.

Ignored artifact: artifacts/PhoneDefender-Performance.apk, 7,992,969 bytes, SHA-256
`bf7b82b84cf4771548a9e068bfb48d9c324dbcfd854095ba446305c0ac0c199a`.
Metadata: artifacts/performance-build-manifest.json. Original debug artifact remains available.
This locally debug-signed APK is not a production release. No APK or raw result is committed.

Local evidence: lab/results/p0-1/startup-debug.json, startup-performance.json,
startup-r8-candidate.json, ui-performance-final.txt and gfxinfo-performance-manual.txt.
Failed candidate outputs are retained in the same ignored directory. The attempted counter read
after instrumentation ended returned no rendering sample; only the later manual sample is used above.

Temporary USB keep-awake was reapplied after reading original value 0, with user approval already
given for P0 testing. After testing, set it back to 0 and independently read back `0`: restoration
VERIFIED. The phone may lock normally again. No lock bypass was used.

P0-1 acceptance was subsequently closed with the limitations in P0_PHONE_VALIDATION.md. The first
two reconnect checks have independent post-reconnect probes; cycles 3-5 are user-reported and their
automated transition monitor was inconclusive. Cycle 2's initial failure remains recorded.
User-reported rotation/history acceptance is recorded separately in P0_PHONE_VALIDATION.md. Actual
interruption of a running simulation across process death is still UNVERIFIED.
