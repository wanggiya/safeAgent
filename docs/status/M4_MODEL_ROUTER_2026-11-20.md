# M4 privacy, routing and budgets — 2026-11-20

Scope: one card, M4. Pure core/models contains enum-only context projection,
ModelControls/ledger port, ModelRouter, strict one-field output decoder and a
bounded generic text cache. app/models implements private preference persistence
and a non-exported AI privacy & budget Activity linked from the test lab.
No new library, cloud SDK, permission, schema/radio rule/firmware or Room migration.
No API key configured and no real provider called. User explicitly schedules
real API setup/testing after M5's fake-provider explanation integration.

## Behavior and boundaries

- Cloud consent defaults off. The screen explains generic metadata disclosure,
  allows permission off/on and daily limit0..100(default10), and shows used/limit/
  remaining. It explicitly says no API is connected in this build.
- Requests are rebuilt from finding/check/status/severity/source enums only.
  Arbitrary local IDs are hashed for the local ledger and omitted from prompts.
  No arbitrary evidence/detail/name/address/app identity/timestamp/destination can
  enter the outbound projection; no share-details bypass. This trades detailed
  case-specific interpretation for a small, reviewable privacy boundary.
- Atomic durable reservation precedes dispatch. Failure, timeout and cancellation
  consume the attempt. One cloud attempt per local case/mode across normal restarts
  and days. Increasing UTC day resets the daily count only; rollback cannot reset
  it. Default10/day, not a token or monetary cap. Max2048 lifetime case claims;
  fail closed at capacity, no eviction/reset that re-enables old cases.
- Private ledger contains only consent/revision/counters/day/local hashes. Hashing
  is not anonymity for guessable IDs. App-data deletion/root modification remain
  outside the budget guarantee. Corrupt store fails closed without silently resetting.
- Cloud requires consent, an online indication, provider and reservation. No external
  reachability probe. Failure/denial/offline -> optional on-device provider -> static
  templates. No Local Qwen or LAN provider is implemented/installed. Models get no
  tool/action/enforcer/repository handle. Output is advisory JSON text only.
- Pending cloud work is cancelled when shared controls change; persisted consent
  revision checked before publishing. Failed settings writes block this process.
  Already-transmitted data cannot be recalled. Provider cancellation is cooperative,
  not a hard real-time guarantee; caller cancellation still propagates.
- Cache: max64 process-memory entries/24h, keyed by kind/status/severity/mode and
  template/prompt versions, bound to consent revision and fixed provider instance.
  Hits spend no request. These are generic explanations, never new evidence or a
  current security verdict. No response text persisted to preferences.

M5 must reuse AppModelControls, show static templates immediately, bound optional
work and preserve source/simulation/uncertainty labels. Model text cannot choose
actions. Deterministic detection/alerts must not wait for the router.

## JVM verification

Windows, in `android`:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' :core:test :simulation:test :cloud:test --console=plain --no-daemon
```

Initial run: `BUILD SUCCESSFUL in 57s`,12 tasks10 executed/2 up-to-date. Final
run after adding provider-owned-timeout handling/regression: `BUILD SUCCESSFUL
in 1m 27s`,12 tasks8 executed/4 up-to-date. XML **342 tests**: core289,
simulation35,cloud18; zero failures/errors/skips.15 new M4 core checks.

Coverage: malicious/private local identity never enters serialized context(V11);
all posture check/status combinations/templates; default-off/offline gates;
durable per-case/daily claims, no refund, rollover/rollback, concurrent routers;
cache separation/expiry/consent revision; active revocation/caller cancellation;
cloud/auth/outage/invalid JSON/timeout fallback(V15); unavailable/corrupt storage;
bounded case-cap failure; strict bounded output/no action fields. No live provider.
Provider-owned timeout is treated as unavailable; caller deadline stays cancellation.

## Android verification

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

Initial output: `BUILD SUCCESSFUL in 1m 41s`,125 tasks36 executed/89 up-to-date.
App, lint and test harness pass. Final packaging/lint check against the final JVM
code: `BUILD SUCCESSFUL in 1m 2s`,125 tasks21 executed/104 up-to-date. Both APKs
built; phone checks below ran before this packaging check. No later UI code change.

Connected Samsung SM-A037U: app/test APK install-r both `Success`, no app-data clear.

```text
adb shell am instrument -w -e class dev.phonedefender.app.models.ModelLedgerTest,dev.phonedefender.app.models.ModelPrivacyUiTest,dev.phonedefender.app.PhoneDemoUiTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
Time: 118.682
OK (12 tests)
```

Two store checks verified default-off, persistent reservations/counts/consent,
same-case/day denial after constructing a new store, no raw identity in serialized
ledger, and corruption fallback without reset. Privacy UI checked permission off/on,
visible budget and lowered limit across recreation, then off. Nine existing demo
UI regressions passed. This is a test walkthrough, not a non-expert usability study.
Tests restored original preference records. ADB initially had no device; user
connected/unlocked it. Screen relocked before tests; temporary USB wake2 enabled,
user unlocked once; original wake0 restored and read back0 afterward. Demo reopened.

## Limits / next gates

Normal store reopen and Activity recreation verified; an actual process-kill/power-loss
reservation test is **UNTESTED**. Multi-process access is unsupported. Real API/model
schema compatibility, actual network outage/airplane-mode Explainer UI, Android HTTPS
I/O, OEM clock/key invalidation and local Qwen are **UNTESTED**. No provider is wired
to current finding screens yet; no INTERNET permission. M5 is the next separate card.
Only after M5's fake-provider checks will the user add the real API for a consented,
redacted test. No API key belongs in Git, reports, logs or an APK shared with others.
Python/storage/firmware suites not rerun because their modules/contracts are unchanged.
Earlier Phase2 live-radio reliability/field gates remain open. No ESP32 use/reflash,
protection/enforcement claim or GitHub push. Local human Git checkpoint only.
