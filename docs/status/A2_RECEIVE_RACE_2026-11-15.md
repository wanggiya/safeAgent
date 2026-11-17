# A2 selected-chunk cancellation race — 2026-11-15

Status: deterministic code defect reproduced offline; field root cause and
hardware acceptance remain UNVERIFIED. This is not proof that all six rejected
rows came from this defect.

## Preserved phone evidence

Before updating/restarting the phone, retrieved its private saved v4 report through
authorized ADB and preserved it in git-ignored
artifacts/a2/phone-v4-report-2026-11-15.txt. It is later than the pasted live report:
14260 valid rows, 6 JSON_SYNTAX rejections, 0 findings, two connections/two
interruptions and one successful recovery; final status waiting for reconnect.
Latest connection: 2802 samples, missing seq 0, **two missing sequence positions**,
no duplicates, older seq or clock rollbacks. 958 deauth samples, max reported count
15, hopping acknowledged. Both connections ended in reported USB disappearance.
The final disconnect is consistent with moving the phone to Windows; its exact
timing/cause is not independently observed. The earlier mid-run unplug was confirmed
intentional by the user.

The previous live snapshot's zero sequence-gap result was accurate at that time;
it must not be generalized to this later saved snapshot. Gap timing and source
are not retained. Missing positions can reflect sensor or transport loss, not
necessarily this app defect. Original rejected bytes are still unavailable.

## Defect and reproduction

The old ongoing consumer used:

```kotlin
withTimeoutOrNull(500) { chunks.receive() }?.let { framer.accept(it) }
```

A successful queue selection can remove a chunk before its receiver is dispatched.
If the timeout cancels the suspended receive before dispatch, the chunk is not
returned, the timeout branch returns null, and the ongoing connection continues
without those bytes. This can leave an incomplete JSON row or skip entire events.
Kotlin documents channel prompt cancellation and undelivered elements:
[Channel reference](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.channels/-channel/).

SensorChunkReceiverTest uses the project's pinned coroutines 1.10.2, a virtual
timer and a held consumer dispatcher. Under the same dispatch schedule, the old
pattern returns null and reports one undelivered selected chunk. The replacement
returns the original byte array and reports zero undelivered elements. A second
test verifies a genuine idle wakeup leaves later bytes available and preserves a
partial line across idle periods. No sleeps, physical USB, captured identifiers
or field timing assumptions are required for this reproduction.

Targeted command from android on Windows:

```text
gradlew.bat :core:test --tests dev.phonedefender.core.radio.SensorChunkReceiverTest --console=plain --no-daemon
BUILD SUCCESSFUL in 31s
4 actionable tasks: 4 executed
```

## Correction

Core receiveSensorChunk selects between the queue's onReceive clause and an idle
timer in one select operation. Once the byte branch wins, its idle timer cannot
subsequently cancel that selected chunk. The service uses this helper instead of
wrapping receive in an independent timeout. Existing 500 ms idle checks, 32-chunk
queue, line limits and whole-session cleanup remain. Actual service cancellation
still ends the connection; queued bytes at shutdown are not promised delivered.

The idle-clause API is experimental in the existing pinned coroutines dependency;
the small helper opts in locally, with regression coverage. No dependency upgrade.
See [onTimeout reference](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.selects/on-timeout.html).

The app report header becomes v5 and identifies the receive strategy, making
pre/post-fix batches distinguishable. No wire schema, rule thresholds, decoder
acceptance, Python, firmware or ESP32 flash changes. No raw capture was enabled.

## Validation scope

Full JVM/build/lint and phone results are recorded in IMPLEMENTATION_STATUS.md.
Do not call the six field rejections fixed until post-change live evidence exists.
Firmware backpressure, USB-driver behavior or other causes are not ruled out.
Keep the phone connected to Windows for software/device checks; no repeated
physical reconnect is needed to test this race. A2 remains DOING; no commit/push.


## Final v5 verification

Full Windows command from android:
`gradlew.bat -PwithAndroid=true :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon`
returned BUILD SUCCESSFUL in 59s; 127 tasks (34 executed, 93 up-to-date).
JUnit XML: 180 tests (146 core, 34 simulation), zero failures/errors.
Android lint XML: zero issues. Two new regression tests passed on coroutines 1.10.2.
No firmware build/upload or Python rerun: those sources and the wire contract are unchanged.

Both install -r operations returned Success on Samsung SM-A037U; no app data clear.
Prior saved report was preserved before updating. Initial locked-screen guard
skipped UI execution rather than reporting failures. Temporary USB keep-awake
was enabled under prior approval; after user unlock, targeted report UI command:
`adb shell am instrument -w -e class dev.phonedefender.app.PhoneDemoUiTest#liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`
returned Time: 7.205, OK (1 test). It checks v5 receive-strategy report fields,
offline controls and saved-report copy, not physical USB traffic. Original keep-awake
was restored and read back as 0; app reopened. No full combined device suite rerun.

Code defect reproduced and corrected; exact cause of the six field syntax failures
and two sequence gaps remains UNVERIFIED. No change in detector thresholds, schema,
firmware, model capabilities or dependency versions. No commit/push. A2 remains
DOING. Keep phone connected to Windows now; a later uninterrupted sensor run can
check field behavior without repeated connector cycling. A short clean run alone
would not establish that an intermittent failure has been eliminated.
