# A4 read-only phone posture v1 — 2026-11-15

Status: DONE for Android v1 with the documented visibility and scope limits. A2 remains open for its
separate live USB acceptance; A4 is allowed after A1 and does not need the ESP32.

## Implemented structure

`core/posture/Posture.kt` contains DeviceState, AppPosture, PostureCheck,
PostureAuditor and 14 closed check IDs. It is pure Kotlin/JVM, using java.time
for patch age; no Android/Room/USB/model imports or effectful action capabilities.
Results distinguish PASS, REVIEW, OBSERVED and UNKNOWN. Unknown input cannot become
a passing check merely because nothing was visible. Numeric review thresholds are
heuristics and do not establish compromise. Templates exist for every result.

`app/posture/AndroidDeviceStateReader.kt` collects user-triggered current-profile
metadata. `PostureActivity.kt` contains the AndroidViewModel, live read-only screen,
bounded result display, closed SettingsTarget mapping and redacted summary export.
MainActivity adds Open phone checks. The activity is not exported. No scan runs
on boot or in the background. Inventory remains in memory; no Room change or cloud
call. Settings links are user-initiated only; no setting, permission or app is
automatically changed. An unavailable OEM settings activity falls back to general
settings without constructing actions from app labels or model output.

## Check coverage and limits

| Check | Observation and interpretation |
|---|---|
| Screen lock | KeyguardManager.isDeviceSecure; configuration, not password strength |
| Android version | API level observed; no unsupported vendor-EOL assertion |
| Security patch | Build patch date versus device UTC date; >180 days prompts review; future/invalid dates UNKNOWN; not proof of update availability |
| Developer options | Settings.Global observation; expected while developing |
| USB debugging | Settings.Global observation; expected for authorized ADB; no automatic disabling |
| Unknown-app installation | Manifest installation-request capability only; other apps' actual allow-source grant is not exposed by canRequestPackageInstalls, which applies to the caller |
| Accessibility | Enabled service packages exposed by AccessibilityManager, current profile; legitimate uses exist |
| Device admins | Active admin packages exposed by DevicePolicyManager; managed apps can be legitimate |
| User CA review | Count of user-prefixed AndroidCAStore aliases; implementation convention, partial provider/profile visibility; no certificate/key material exported |
| VPN | Visible VPN transport metadata; neither presence nor absence proves security |
| Proxy | Proxy configured for the default network visible to this app; no host/PAC URL exported |
| Wi-Fi security | Visible default-network WifiInfo security type on API31+; redacted/unavailable/other types UNKNOWN, no location permission requested; not AP authentication |
| App source | Installer attribution against a small recognized-installer set; non-store/absent attribution is review information, not malware proof; system apps excluded from this review |
| Permission combinations | Enabled accessibility plus granted SMS metadata or requested overlay capability; overlay's actual app-op grant is not established; no SMS/message content read |

Snapshot limits: 1024 installed-app records, first 256 requested permissions per app,
1024 accessibility/admin entries, 2048 certificate aliases. Incomplete permission
metadata, app metadata or limits mark app-inventory coverage partial. No matching
app under partial coverage remains UNKNOWN. Known absence of enabled accessibility
is sufficient to rule out this specific accessibility-based combination even if
other inventory is partial. Only eight local app labels per result are shown,
sanitized to 80 code points with controls, formatting/bidi characters and invalid
surrogates removed. DeviceState/AppPosture/result toString omit private inventory.
Copied summary contains only check IDs/status/severity, not app names/package IDs.

This is not malware scanning, cross-profile enumeration, app-code inspection,
credential capture, a complete certificate audit or an always-on protection service.
No model is connected; A6 must redact/wrap external strings before any future
model context. Unsupported Android/OEM/profile behavior remains UNKNOWN or UNTESTED.

## Package visibility decision / lint exception

The existing architecture permits QUERY_ALL_PACKAGES for the personal sideloaded
security app. A4 needs non-launcher app inventory, which launcher/scoped-intent
queries cannot supply generally. The normal visibility permission is declared;
no READ_SMS, REQUEST_INSTALL_PACKAGES, overlay, accessibility-service or device-admin
permission is requested for safeAgent itself. The screen explains local metadata
reading and starts only on user Run.

Initial lint correctly flagged QueryAllPackagesPermission. A narrowly scoped
tools:ignore on that declaration documents this deliberate prototype choice;
no lint baseline/global suppression. This does not establish Google Play eligibility.
Distribution must review current policy, necessity and privacy disclosure before
publishing; no publication is part of A4. ADR-15 records the rationale.

Primary references:
[Android package visibility](https://developer.android.com/training/package-visibility/declaring),
[PackageManager](https://developer.android.com/reference/android/content/pm/PackageManager),
[WifiInfo](https://developer.android.com/reference/android/net/wifi/WifiInfo),
[Conscrypt user-alias convention](https://github.com/google/conscrypt/blob/master/platform/src/main/java/org/conscrypt/TrustedCertificateStore.java).

## Software verification

Windows from android:

```text
gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
BUILD SUCCESSFUL in 46s
127 actionable tasks: 36 executed, 91 up-to-date
```

228 JVM tests (194 core, 34 simulation), zero failures/errors; 48 new posture tests.
Core tests cover every check on observed, review-condition and unknown snapshots,
patch-boundary/date errors, partial inventory, known absence of accessibility,
permission combinations, bounded labels/detail lists and privacy-safe toString.
Final test totals and UI results are recorded in IMPLEMENTATION_STATUS.md.
Initial metadata test passed (9.717 s) and motivated clearer inventory coverage;
final reader test below passed after that refinement. No new dependency added.

## Actual phone reader

Samsung SM-A037U / Android 13, board disconnected, both APK installs Success with
install -r and no app-data clear. Direct device test:

```text
adb shell am instrument -w -e class dev.phonedefender.app.posture.PostureReaderTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
Time: 6.525
OK (1 test)
```

The test checks SDK/profile reads, bounded results and unchanged USB-debug setting,
then writes a test-only sanitized summary (no app names) to app-private
files/posture-test-summary.txt. It does not establish that every check is complete.

Recorded: device UTC 2026-11-16, API33, patch 2024-05-01, initially 367 visible app records and
partial inventory; final reader accepts the legitimate framework package android
and reports 368 records, partial due PERMISSION_LIMIT only. Device clock was not
independently validated. Screen lock PASS; Android version OBSERVED; patch REVIEW;
developer options REVIEW; USB debugging REVIEW; installation capability REVIEW;
accessibility PASS; admins REVIEW; user CA OBSERVED; VPN OBSERVED; proxy PASS;
Wi-Fi OBSERVED; installation source REVIEW; permission combinations PASS.
Review results are not malware or compromise findings. No private app inventory
or names are committed. Debugging remains enabled for this development session.

## Phone UI / outstanding validation

UI and main-screen regression command:

```text
adb shell am instrument -w -e class dev.phonedefender.app.posture.PostureUiTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
```

Final posture UI: Time: 14.096, OK (1 test). Main UI + real reader: Time: 86.133,
OK (9 tests). Ten tests passed across these two runs. Original USB keep-awake was
restored/read 0; MainActivity reopened. No combined app/Room Gradle pass is
implied by direct instrumentation. Room/Python/firmware are unchanged by A4;
no extra reruns or board connection are required for these checks.

Other phones/Android versions/work profiles and actual vendor settings destinations
are UNTESTED. Returning from Settings requires an explicit fresh scan. Posture
findings are not connected to the investigation/enforcement workflow yet (A6).
No commit/push; generated APKs and test artifacts remain ignored.

## Final validation history and limits

Initial lint failed QueryAllPackagesPermission; the narrow declaration exception
is justified above/ADR-15. Core/Android verification then passed. A combined UI
run stalled after the real scan completed and results rendered. Inspected local
ignored screenshot/test logs and deliberately aborted instrumentation with
am force-stop; its Process crashed output was caused by this abort, not an
unobserved spontaneous crash. Header content was split into smaller lazy items.
No claim is made that this diagnoses every possible Compose test stall.

Final UI/layout/framework-package build/lint/instrumentation compile:
`gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`:
BUILD SUCCESSFUL in 1m 32s; 123 tasks (16 executed, 107 up-to-date).
Final UI command for PostureUiTest alone: Time: 14.096, OK (1 test).
Final combined PhoneDemoUiTest,PostureReaderTest: Time: 86.133, OK (9 tests).
Exact direct runner format is the same command above, with those class names.
No all-class Gradle combined app/Room run is claimed. Final saved test summary in
ignored artifacts/a4 has no app names. SDK33, reported patch 2024-05-01, device
UTC 2026-11-16, 368 records with PERMISSION_LIMIT. Snapshot is not a malware verdict.

No new dependencies, persistent posture inventory, automatic fixes or firmware
changes. USB keep-awake restored/read 0. A4 is DONE for this v1; A2 remains pending
its separate hardware acceptance. Settings destinations/profile completeness and
other Android versions/OEMs remain UNTESTED. No commit/push.
