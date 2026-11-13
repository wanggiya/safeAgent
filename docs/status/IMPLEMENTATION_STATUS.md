# Implementation status

Updated 2026-11-13. Plan: ../ROADMAP.md and ../TASKS.md. Core workflow design: ../CORE_WORKFLOW_DESIGN.md, PHONE_DEMO.md for the tester walkthrough, and ANDROID_BUILD_REPORT.md for the APK/toolchain report.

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
