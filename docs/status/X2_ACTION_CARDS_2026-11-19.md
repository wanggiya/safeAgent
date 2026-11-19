# X2 action cards and guided re-checks — 2026-11-19

Implemented catalog-backed posture cards and radio detail cards with plain-language
what/why,one primary recommendation,Not now and Learn more. Technical posture
details/app labels and numeric radio evidence remain behind expansion. Incomplete
radio evidence and LIVE/SIMULATION/history labels remain visible. No Tier-B action,
model call,network enforcement or automatic Settings change is enabled.

Inline Simple/Careful/Expert choice is stored privately and can be changed later.
Expert expands details;all levels use the same available checks. New preferences
contain only enum-derived source/check/status keys,day numbers and flags. A guided
suggestion claims one slot per UTC day;rollback does not resuggest. Not now defers
for that day;hide persists. Explicit Show recommendation is a manual reopening,
not an automatic reminder. Sources are separate;radio deferral is per finding kind
to avoid repeated groups creating nags. No new notifications are scheduled.

## Guided review contract

1. User requests a LIVE REVIEW card's recommended step. The ViewModel checks X1
   policy against current result/check/level and shows at most3 static steps.
2. User taps Open settings. Revalidate the closed SettingsTarget;open the existing
   fixed intent,fall back to general Settings or report unavailable. No package,
   URL,command or target is accepted from model/external text.
3. On return,read a fresh device snapshot and evaluate only the relevant check.
   Equal result -> Unchanged;changed data -> Changed;UNKNOWN/missing/wrong check
   -> Could not verify. Changed is not proof of remediation or attribution.
   Other results are explicitly from the older full scan.

Pending guidance lives in ViewModel memory across rotation,not durable storage.
Process death never reopens Settings or resumes an action. Tokens prevent an old
read overwriting a newer/closed guide. Completing a read clears the awaiting-return
flag. No source/sink/model/enforcer handle enters core/actions/GuidedRecheck.kt.
Rechecks do not silently write settings or assert the device safe. No Room migration
or new dependency. See ADR-25 and THREAT_MODEL.md.

## Software verification

Windows,from android:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

Real output:BUILD SUCCESSFUL in3m19s;127tasks39executed/88up-to-date. XML309 JVM
tests(274core/35simulation),0failures/errors/skips. Four new pure guided-outcome
checks cover identical,changed,missing/unknown/wrong-ID data. Shared Kotlin fixture
replays remain green. Python/firmware/storage tests were not rerun:their source,
wire/schema and detection rules were unchanged. No firmware build/flash.

Both APKs installed with install-r,without clearing app data. An initial ADB shell
launch of the non-exported PostureActivity was correctly denied. No export or
permission was changed to bypass this;instrumentation opened it in app context.
Phone was locked;temporary USB keep-awake enabled and user unlocked once.

Samsung SM-A037U Android13 direct instrumentation:

- Preferences/fallback run:Time0.388,OK (5 tests). Persistent daily claims,rollback,
  source separation,deferral/hide,level fallback;fake Context tests for missing or
  denied Settings destinations. The fallback tests are controlled,not claims of
  testing every real OEM screen.
- UI run:Time145.738,OK (15 tests). Real debugging REVIEW -> guide -> actual
  Developer settings -> Back -> fresh Unchanged result;ADB_ENABLED before/after1.
  Not now survives Activity recreation. Existing posture scan/copy1,radio3,saved
  history1 and main demo9 pass. Synthetic radio stays SIMULATION/read-only.

```text
adb shell am instrument -w -e class dev.phonedefender.app.actions.ActionPreferencesTest,dev.phonedefender.app.actions.SettingsFallbackTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class dev.phonedefender.app.actions.GuidedReviewUiTest,dev.phonedefender.app.posture.PostureUiTest,dev.phonedefender.app.findings.RadioFindingsUiTest,dev.phonedefender.app.findings.RadioHistoryUiTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
```

Review after the first UI pass found the completed guide could retain its awaiting
flag,causing a repeated read on later resume. Corrected it and added unique guide
tokens;the final targeted test asserts awaiting=false before and after recreating
the completed result dialog. Final build/test results follow below.

Lifecycle-fix app/lint/harness build:BUILD SUCCESSFUL1m47s;123tasks17executed/
106up-to-date. Both final APK installs succeeded. The targeted test then failed
at the later Not now step(Time24.321,1 test/1failure):after completed-dialog rotation,
the daily claim correctly hid the recommendation,so the test's expected defer
button did not exist. Awaiting=false/Unchanged assertions had already passed.
Corrected the test to explicitly Show recommendation before Not now,and wait for
the asynchronous preference-backed hidden state after recreation. No product
behavior was weakened to satisfy the assertion. The failed result is retained in
ignored artifacts/x2/final-guided-test.txt.

Corrected harness/lint build:BUILD SUCCESSFUL49s;105tasks7executed/98up-to-date.
Final targeted GuidedReviewUiTest rerun:Time22.464,OK (1 test). Completed outcome
stayed Unchanged with awaiting=false across recreation;manual Show recommendation
then Not now persisted after another recreation.20 distinct phone checks passed
across the runs,not an invented extra distinct check for this rerun. No broader
rerun was needed for the targeted test-only correction.

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebugAndroidTest :app:lintDebug --console=plain --no-daemon
```

Final phone rerun command:

```text
adb shell am instrument -w -e class dev.phonedefender.app.actions.GuidedReviewUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
```

Original USB wake0 restored/read back;notification permission stayed denied;
MainActivity reopened. Action preference test rules restored prior user choices.
Local Git checkpoint on feature/x2-action-cards uses the human identity;no push.

## Honest limits

Real phone walkthrough deliberately left debugging enabled for development. No
user setting was weakened or toggled to obtain a pass. CHANGED/COULD_NOT_VERIFY
classification is verified in pure tests;actual changed-setting return,pending-guide
process kill,forced late-read race and other OEM Settings layouts remain UNTESTED.
ViewModel/token contracts above describe implemented safeguards,not additional
hardware test results. No non-expert usability study or new
performance measurement. Private dismissal/level choices are restored by test rules.
No ESP32,VPN,LLM or GitHub push is part of X2. Prior live-radio field gates remain
open. Raw logs/build output stay in ignored artifacts/x2;no APKs or private data
are publication candidates.
