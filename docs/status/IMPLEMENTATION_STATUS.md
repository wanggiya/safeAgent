# Implementation status

Updated 2026-11-14. Plan: ../ROADMAP.md and ../TASKS.md. Core workflow design: ../CORE_WORKFLOW_DESIGN.md, PHONE_DEMO.md for the tester walkthrough, and ANDROID_BUILD_REPORT.md for the APK/toolchain report.

## 2026-11-14 F1 (DONE; corrected firmware passed full-hour hardware acceptance)

- Firmware 0.2.2 on ESP32-S3 N8R8, USB-OTG/COM5: VERIFIED 3605.376 s host recording, 3604.878 s
  sensor span, 10459/10459 schema-valid events, zero sequence gaps/resets/duplicates/missing seq,
  zero clock regressions or wrong-source events. hello 1, ping ack 1, AP 3367, deauth-rate 3365,
  beacon-rate 3365, heartbeat 360. All 355 post-warmup heap samples were 296724 bytes (drop/range 0).
- Actual final commands: `python -m cyberguard.capture --serial COM5 --seconds 3605 --log lab/recordings/f1-soak-02.ndjson --report lab/results/f1/soak-capture-02.json --stop-file lab/results/f1/stop-soak-02`;
  `python -m cyberguard.validate lab/recordings/f1-soak-02.ndjson --hardware --min-seconds 3600 --report lab/results/f1/soak-validation-02.json`.
  Both exited 0; capture `passed=true`, validation `passed=true, failedChecks=[]`.
- Build/upload, 44 Windows host tests, corrected smoke and minimal command checks passed. First
  failed recording and command-transcript gaps remain preserved/documented; no clean prefix was
  substituted for the full-hour run. Recording continued through a conversation interruption.
- Details, pinned dependency reasons, binary hash, exact Windows setup, prior failure and limits:
  F1_SENSOR_VALIDATION.md. No generated artifacts, raw SSIDs/BSSIDs, secrets or unique board IDs
  committed. No commit/push performed. Phone integration/reconnect reliability and P0-2 remaining
  hardware facts are UNVERIFIED; one clean hour does not establish universal reliability.

## 2026-11-13 F1 (DOING; first soak failed, USB buffering correction under test)

Latest: first long recording on fw 0.2.1 FAILED. Mid-stream corruption in an AP burst at ~2611.5 s
produced five missing sequence positions. Recording was stopped; preserved file: 7735 lines,
7733 valid, two invalid (original corruption plus forced-stop partial tail), five sequence gaps,
2728.905 seconds sensor span. Heap remained 297756 bytes; this is NOT a stability acceptance pass.
FW 0.2.2 adds bounded whole-frame USB writes, 16 KiB TX ring/space pacing, 512-byte RX ring and
64-result AP burst cap. Capture requests 64 KiB Windows RX, finishes its last line and supports a
graceful stop file. Exact original trigger is unproven; unchanged validation gates will decide the
new run. Host tests: 44 passed in 0.27 s. Corrected build passed; reflash/smoke under way. Full-hour
acceptance remains UNVERIFIED. Evidence and method: F1_SENSOR_VALIDATION.md. Earlier results follow.

Correction follow-up: FW 0.2.2 build/upload PASSED in 11.51 s (RAM 44696/327680, flash
694265/3342336 bytes). Fresh 95-second smoke PASSED: 281/281 schema-valid events, zero gaps/resets,
post-warmup heap 296724 bytes in all 4 samples. Real ping/rejection/fixed-channel/restored-hop
checks PASSED, but their separate transcript has 24 sequence gaps and is NOT continuity evidence.
The fresh reset-based 3605-second capture is running in lab/recordings/f1-soak-02.ndjson, using
the unchanged strict schema/continuity/duration/heap gates. F1 remains DOING until it completes.

- Windows detected USB-OTG serial COM5, VID 303A/PID 1001. esptool identified ESP32-S3 rev v0.2,
  8 MB flash and 8 MB embedded PSRAM. Board vendor/PCB, button/LED pins and phone OTG power remain
  UNVERIFIED; P0-2 is not marked done.
- Fixed imported active scanning to passive scanning before flashing; channels 1..11, fixed scan
  obeys selected channel, counter exchange protected and rate windows restart after scan gaps.
  No schema or detection-rule change. Pins: PlatformIO Core 6.1.18, Espressif32 6.12.0, ArduinoJson
  7.4.2; dev-only jsonschema 4.25.1, existing pytest 8.4.2 and pyserial 3.5. Reasons/commands in
  docs/status/F1_SENSOR_VALIDATION.md. Replay/rules retain stdlib-only runtime; no model/cloud used.
- VERIFIED Windows host tests: `.venv-win/Scripts/python.exe -m pytest -q`, `44 passed in 0.55s`.
  Includes shared expected findings and schema rejection of deliberate malformed fixture rows.
  Kotlin/Android tests not rerun because their inputs/logic are unchanged.
- VERIFIED build: `python -m platformio run -d firmware/esp32s3`, SUCCESS 174.79 s; static RAM
  43672/327680 bytes, flash image 693261/3342336 bytes. Upload `-t upload --upload-port COM5`
  SUCCESS 18.80 s; flash-region hashes verified. No irreversible provisioning operations performed.
- VERIFIED 95-second live smoke: 295/295 schema-valid lines, zero sequence gaps/resets/missing seq,
  all required event kinds, ping ack, initialized PSRAM, 4 post-warmup heap samples all 297748 bytes.
  Full-hour stability remains UNVERIFIED; the 3605-second capture is running, with raw data ignored
  under lab/recordings and aggregate evidence in lab/results/f1. No commits/pushes performed.

## 2026-11-13 consolidation (merged esp32-cyberguard.zip)

- Repo restructured: planning docs moved to docs/ (history kept via git mv); original pack in docs/archive/v0-planning-pack/, zip docs in docs/archive/esp32-cyberguard-zip/. New: AGENTS.md, CLAUDE.md, docs/{PROJECT_STRUCTURE,ROADMAP,TASKS,DEV_ENVIRONMENT}.md, ADR-07..12.
- Imported from zip: firmware/esp32s3 (PlatformIO/Arduino), protocol/event.schema.json, tools/host Python desk tool.
- Fixed while importing: firmware built JSON by string concatenation with raw SSIDs (JSON/field injection by any nearby AP) → now ArduinoJson; deauth rule required 3 consecutive samples but the sensor hops 13 channels, so it could never fire on hardware → per-channel window rule; malformed numbers no longer crash rules; `ts` defined as uptime ms.
- Added shared fixtures protocol/fixtures/*.ndjson + expected.json.
- VERIFIED (WSL, Python 3.12): `tools/host` pytest 27 passed; `python -m cyberguard --simulate --no-llm` and `--replay` on fixtures print expected findings.
- UNTESTED: firmware (not compiled — no PlatformIO in this environment, no board attached). Kotlin/Android code unchanged in this step.
- VERIFIED: WSL→Windows Gradle invocation in AGENTS.md works; `:core:test :simulation:test` BUILD SUCCESSFUL (tasks UP-TO-DATE because inputs unchanged; existing results 41 tests, 0 failures).

## 2026-11-13 G1: Git attribution preparation

- VERIFIED: all five existing commits have author and committer `J Qi <jqi622@gmail.com>`; no
  Claude/Anthropic or `Co-Authored-By` trailers found in the existing local history.
- Added project `.claude/settings.json` with `attribution.commit` set to an empty string, following
  https://code.claude.com/docs/en/settings-reference#attributioncommit . Added matching AGENTS.md rules.
- VERIFIED: settings JSON parses and commit attribution is empty; staged diff whitespace check passes.
  Commands: PowerShell `Get-Content .claude/settings.json -Raw | ConvertFrom-Json`;
  `git diff --cached --check`; `git log --all --format=full`.
- Existing consolidation preserved and prepared for review. No commit, push, history rewrite or runtime
  code change. No application/hardware test applies to this configuration-only card.
- This is a project setting and instruction, not a Git hook enforcing future commit contents. Review
  future commit messages before publishing. Remote GitHub contributor display was not checked.

## 2026-11-13 G2: publish and protect main (DONE)

- User explicitly authorized commit/push and owner-only editing. The user approved continuing on
  Windows without WSL; Python host tests are NOT RERUN in this card. Earlier reported Python results
  remain historical. No firmware build, hardware test or phone test is claimed here.
- VERIFIED via authenticated GitHub API: public personal repository wanggiya/safeAgent, main default
  branch, owner wanggiya as the only push/admin collaborator; no pending invitations or deploy keys.
- VERIFIED via GitHub API after HTTP 200 protection update: one required approval, code-owner review,
  stale-approval dismissal, conversation resolution, force pushes disabled and branch deletion disabled.
  Owner/admin exemption is intentional so the owner can directly maintain main. No CI checks invented.
- Added .github/CODEOWNERS assigning every file to @wanggiya, .github/CONTRIBUTING.md and
  docs/REPOSITORY_ACCESS.md. Public visibility is unchanged. No credentials were printed or committed.
- VERIFIED Windows command: cd android; gradlew.bat :core:test :simulation:test --console=plain --no-daemon

  Actual output:

      BUILD SUCCESSFUL in 8s
      8 actionable tasks: 8 up-to-date

  Existing test results are 41 tests, zero failures. This was an up-to-date verification, not a forced rerun.
- VERIFIED remote fetch: local main is three commits ahead and zero behind origin/main before publication.
  Staged diff checks and author/trailer checks passed before committing.
- VERIFIED publication: commit f8badcab4655852b42a1f25152f864541ef80004 was pushed to GitHub main.
  Actual output from git push origin main:

      remote: Bypassed rule violations for refs/heads/main:
      remote: - Changes must be made through a pull request.
      To https://github.com/wanggiya/safeAgent.git
         438afb8..f8badca  main -> main

  The bypass is the intentional owner/admin maintenance exception. No force push was used.
- VERIFIED after push via GitHub API: main SHA matches f8badca; CODEOWNERS contents are `* @wanggiya`;
  code-owner validation HTTP 200 with errors=[]; branch protection HTTP 200 still requires code-owner
  review and one approval. Only wanggiya has push/admin access; no invitations or deploy keys.
- Commit author/committer remain the configured human identity, with no Claude/AI co-author trailer.
  The completion report is saved as a follow-up documentation commit. No application runtime changes
  or additional tests are introduced by that report.

## 2026-11-13 P0-1 (DONE for simulation demo; verification limits recorded)

Acceptance closure: installation/launch, six UI checks, two Room checks, actual process restart
with saved completed history, user-reported rotation/history and smoother responsiveness are recorded.
Cycles 3-5 are USER-REPORTED ONLY: the user said all three were completed, but the 180.08-second
monitor captured zero disconnect/reconnect transitions. Its saved summary was followed by a final
logging TypeError; the logger was corrected without rerunning or inventing observations.
The extra ADB reconnect stress check is INCONCLUSIVE, not a five-cycle reliability pass. Final ADB
check VERIFIED `device`, echo `p0-final-connection-ok`, Stay awake `0`, MainActivity `Status: ok`.
P0-1 demo acceptance is closed with these limits; actual mid-run process death, precise active-run
rotation timing, controlled scrolling benchmarks and live sensor/protection remain UNVERIFIED.
P0-2 remains TODO. See P0_PHONE_VALIDATION.md for current acceptance; subsequent paragraphs retain
the historical sequence of results. No commit/push performed.

Responsiveness follow-up: user reported no disappearance/freezing on rotation/history, then
"Noticeably smoother" after the delivered non-debuggable performance build. Added only a local
release-based build type and matching test-build selector; no dependencies or policy/schema changes.
R8/resource shrinking remain disabled after candidate instrumentation compatibility failures.
VERIFIED final build/test assembly and lint: BUILD SUCCESSFUL in 1m; 131 tasks, 30 executed and
101 up-to-date; lint `No issues found.` Same signing certificate, installs `Success`. All six UI
tests PASSED on the final build: `Time: 21.031`, `OK (6 tests)`. Three process-cold launch WaitTime
samples: debug 3714/3641/3684 ms, final 1230/1193/1180 ms (medians 3684/1193 ms). Small ordered
samples, not a formal benchmark. Manual rendering sample still had 55/203 janky frames; no matched
before/after scrolling improvement claim. Temporary USB keep-awake restored and read back 0.
See P0_PHONE_PERFORMANCE.md for exact commands, artifact hash, failed candidates and limits.
P0-1 remains DOING; three physical reconnect cycles remain. No commit/push performed.

Additional P0-1 checks: connection soak PASSED, 30/30 read-only ADB shell echo probes over 300.05
seconds, zero failures/timeouts and no recovery commands during the window. Actual demo process
stop/relaunch PASSED stored-history verification: old process disappearance and replacement verified;
6 incidents, 3 actions and 47 audit rows retained; both SQLite copies passed integrity checks.
Existing incident contexts, timelines and completion markers were preserved. Only our app was stopped;
no app data was cleared. MainActivity was reopened afterward (`Status: ok`). Local evidence and exact
command scope are in P0_PHONE_VALIDATION.md. Physical reconnects/rotation and human walkthrough remain
UNVERIFIED, as does actual process interruption during a running simulation.
Physical reconnect cycle 1/5 subsequently PASSED: ADB `device`, shell echo
`p0-reconnect-1-ok`, MainActivity `Status: ok`, no ADB recovery needed. Keyguard was showing at
the subsequent check, so no unlocked UI acceptance is claimed. Four physical cycles remain.
Cycle 2 subsequently did NOT PASS: phone absent from initial ADB list and six follow-up checks
over a nominal twenty-second detection window. One ADB restart did not recover detection; Windows
PnP inspection found no matching phone/ADB interface. No phone setting was changed or UI test run.
Physical reconnect result is 1 pass, 1 unsuccessful attempt, 3 not attempted. Cause remains undiagnosed.
Cycle 2 retry recovered after user-reported charging resumed: ADB `device`, echo
`p0-reconnect-2-retry-ok`, MainActivity `Status: ok`. No additional ADB recovery command was needed.
Progress is 2/5 completed with cycle 2's initial failure preserved; 3 not attempted. Keyguard still
showed `showing=true`; no unlocked UI result is claimed. Exact physical failure cause is undiagnosed.
Subsequent preflight showed authorized ADB and keyguard `showing=false`. Post-reconnect direct
instrumentation of PhoneDemoUiTest PASSED all six tests: `Time: 49.3`, `OK (6 tests)`.
Ignored output: lab/results/p0-1/ui-after-reconnect.txt. This confirms UI operation following recovery;
physical reconnect count remains 2/5 and physical rotation/human walkthrough remain pending.

Latest result: restarting the host ADB server recovered phone authorization. Direct execution of
`adb -s <phone-serial> shell am instrument -w -r -e class dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner`
PASSED: `Time: 38.991`, `OK (6 tests)`. All six UI cases passed on Samsung SM-A037U / Android 13;
the earlier two Room device tests also passed. This does not claim a subsequent successful aggregate
Gradle run. Human walkthrough, physical rotation and actual process restart remain UNVERIFIED.
Final lint rerun: `:app:lintDebug` BUILD SUCCESSFUL in 20s; 74 tasks, 3 executed and 71 up-to-date.
After testing, restored global `stay_on_while_plugged_in` to 0 and independently read back 0:
restoration is VERIFIED. Reopening MainActivity returned `Status: ok`.

- User found an old Android phone and authorized starting P0-1. Work is limited to this card;
  P0-2 board facts, firmware flashing and live sensor features are not part of this change.
- VERIFIED preflight: adb devices -l runs successfully outside the sandbox, but lists no devices.
  The user confirmed "Not connected yet"; a second check also returned an empty list.
- Added five more Compose checks (six total): all demo scenarios, saved history, scenario/result
  preservation across activity recreation, and technical/evidence details. Added lazy-list test
  identification and accessible loading/running/ready state so tests wait for actual UI state.
- Configured android.injected.androidTest.leaveApksInstalledAfterRun=true to avoid automatic app
  uninstall at test completion. Its actual on-device behavior is UNVERIFIED.
- VERIFIED Windows command from android/:

      gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest :storage:assembleDebugAndroidTest --console=plain --no-daemon

  Actual output:

      BUILD SUCCESSFUL in 1m 4s
      152 actionable tasks: 18 executed, 134 up-to-date

- VERIFIED zero lint issues and successful APK signature check. Updated ignored artifact:
  artifacts/PhoneDefender-Demo.apk, 10,941,985 bytes, SHA-256
  67ab13024516f867dd3f3b06f27fb23986a7ceabf69110e1574069b0de67f607.
- VERIFIED device facts: Samsung SM-A037U, Android 13/API 33, security patch 2024-05-01, MemTotal
  2,850,444 kB, ARM64 ABI. No unique device identifier is stored in this report.
- VERIFIED streamed APK install returned Success; explicit MainActivity launch returned Status: ok.
  No demo package was installed before this run, and no app data was cleared. The app remained
  installed after the first connected test attempt.
- First device run: six UI tests failed before scenarios with No compose hierarchies found; Room
  tests were not reached. Actual output: BUILD FAILED in 1m 36s. Device diagnostics showed a dozing
  display and keyguard showing=true. Raw XML is local/ignored at lab/results/p0-1/attempt-1-ui.xml.
- Added a test-only unlocked-phone prerequisite and activity keep-awake flag; startup polling allows
  an initially absent Compose root without weakening result assertions. No lock bypass/global setting
  change. Test package rebuild: BUILD SUCCESSFUL in 20s; 75 tasks, 4 executed and 71 up-to-date.
- Second connected run with --continue: BUILD FAILED in 16s; both modules reported an offline phone
  and executed no tests. Reconnect now reports unauthorized; the user must approve the phone dialog.
- Third run had a successful online/unlocked preflight, then the 30,000 ms screen timeout locked the
  phone before UI execution. All six UI cases failed the explicit keyguard prerequisite. The Room
  suite ran independently under --continue: VERIFIED 2 tests, 0 failures/errors/skips. Actual aggregate
  output: BUILD FAILED in 1m 30s; 125 tasks, 2 executed and 123 up-to-date. The aggregate failure is UI,
  not Room. Raw Room XML is local/ignored at lab/results/p0-1/room-device-results.xml.
- User authorized temporary USB keep-awake. VERIFIED original setting 0, temporary value 2, USB
  powered=true. Further transports became offline/unauthorized and finally absent. Retried UI runs
  executed no tests. RESTORATION IS PENDING: ADB could not restore value 0 while disconnected; the user
  was asked to turn Developer options -> Stay awake OFF manually. Local backup tracks restorePending.
  The user subsequently explicitly confirmed "Stay awake is off and phone is reconnected": restoration
  is USER-REPORTED, with an independent ADB settings read still UNVERIFIED. The latest check showed
  offline, then unauthorized after `adb reconnect offline`; no further UI tests executed.
- VERIFIED host diagnostics: one ADB server under the expected Windows account, ADB 34.0.1; Samsung
  USB/composite/ADB driver error code 0. Physical USB stability remains unresolved; no lock bypass,
  authorization bypass or app-data clearing was used.
- UNVERIFIED: six successful UI results, physical rotation, actual process
  restart and manual walkthrough. No hardware effectiveness, commit or push is claimed.
- Next human step: unlock the phone and approve Allow USB debugging (optionally always allow on this
  trusted computer). Then run the Windows command below on that authorized device (no ESP32 required):

      gradlew.bat -PwithAndroid=true :app:connectedDebugAndroidTest :storage:connectedDebugAndroidTest --console=plain --no-daemon

  Full result checklist: docs/status/P0_PHONE_VALIDATION.md. Keep card P0-1 DOING until actual phone
  acceptance results are recorded. Existing historical JVM results were not rerun for UI-only changes.

## Current checkpoint (2026-11-07)

- Kotlin policy and investigation core implemented with bounded provider calls, deterministic validation and typed evidence/actions.
- Workflow storage contract, atomic action reservation/outbox, budgets, cooldowns, approval consumption and append-only history implemented.
- Recovery inspects persisted intents, removes old-runtime temporary rules, retains uncertainty and avoids duplicate effects or extended expiry.
- File-backed JVM adapter and Android Room adapter implemented.
- Native phone demo implemented: four scenario cards, run button, plain-language results, timeline/details and saved history. Room and a lifecycle-aware ViewModel are wired through an application-scoped session.
- Installable debug APK built at artifacts/PhoneDefender-Demo.apk (repo root, ignored by Git). It requires Android 8.0/API 26 or newer.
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
