# M1 cloud provider foundation — 2026-11-19

Scope: one card, M1. Separate `android/cloud` JVM/Android-compatible module,
`CloudProvider : ModelProvider`, OpenAI-compatible Chat Completions and Anthropic
Messages JSON-schema dialects. New EXPLAINER role only; other cloud roles fail
before credential access. Existing simulated three-role workflow unchanged.
No provider wired to findings/UI, INTERNET permission, live cloud call, real API
key, dependency upgrade, schema/firmware/radio-rule or enforcement change.

Implementation: explicit HTTPS endpoint/model, platform TLS/hostname validation,
fixed-size request streaming, no redirects/explicit retry/streamed generation,
bounded response reads and safe reason-only errors. Refusal, truncation, tool
blocks, extra explanation fields, duplicate decoded keys, depth/size/control
violations fail closed. Provider envelope metadata is tolerated; explanation
schema is strict. Requests serialize bounded context, escape angle brackets and
wrap once in `<data>`. This is not redaction or a prompt-injection guarantee.
Output is untrusted explanation JSON, never a catalog selection or action.

Limits: 16 observations/1,024-character details/16 KiB request/32 KiB response/
2,048-character explanation/24 nesting levels. Defaults: 512 output tokens,
15-second configured deadline and one attempt per provider instance. Atomic
reservation prevents concurrent overspend; failed attempts consume the slot.
No durable daily/incident or monetary budget claim: M4 implements those controls.
Connection disconnect happens before awaiting the cancelled I/O worker. Platform
DNS/disconnect remain best-effort; no hard real-time cancellation guarantee.

Android adapter: private AES-256-GCM credential ciphertext, provider enum AAD,
fresh IV, non-exportable Keystore wrapping key, no logs or exception causes.
Missing/corrupt/incompatible material fails closed. Existing app backup disabled.
Plaintext credentials briefly exist in memory; root/process compromise remains
outside this protection. No key-entry UI or production storage caller exists yet.

## Verification

Windows, `android`:

```powershell
.\gradlew.bat '-Djava.net.preferIPv4Stack=true' '-Pkotlin.compiler.execution.strategy=in-process' -PwithAndroid=true :cloud:test :core:test :simulation:test :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain --no-daemon
```

Final output: `BUILD SUCCESSFUL in 1m 26s`; `131 actionable tasks: 16 executed,
115 up-to-date`. XML: core274 + simulation35 + cloud18 = **327 tests**, zero
failures/errors/skips. Cached unchanged core/simulation results reused by final
build; simulation did execute in the preceding successful full run. Final lint
and both APKs built successfully. Previous full run: `BUILD SUCCESSFUL in 1m 38s`,
131 tasks41 executed/90 up-to-date, before final duplicate-key/depth hardening.

New cloud checks use synthetic data/credentials and numeric-loopback HTTP only:
both dialects/auth/schema/data delimiting; role/input/key gates; six HTTP error
statuses with no redirect/retry; malformed/refused/incomplete/tool responses;
concurrent attempt cap; deadline/caller cancellation; chunked oversize/content
type rejection; real socket timeout/cancel; config/diagnostic safety; duplicate
and deeply nested envelopes. Fake server is not live provider or TLS validation.

Initial JVM run failed one of17 cloud checks: socket closure during the configured
timeout produced NETWORK instead of TIMEOUT. A targeted rerun reproduced it.
Cancellation now rechecks worker activity before propagating close-induced I/O
errors; full reruns pass. Temporary diagnostic stack printing used only against
synthetic data was removed; no raw logging remains in production code.

Connected Samsung SM-A037U, Android13: installed app/test APKs with `adb install -r`
(both `Success`, no app-data clear), then:

```text
adb shell am instrument -w -e class dev.phonedefender.app.models.KeystoreCloudKeysTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
Time: 0.428
OK (2 tests)
```

Verified synthetic encrypted roundtrip/reopen/removal, new IV/ciphertext on repeat
write, provider-AAD binding and corrupted-record failure. Tests restore the original
encrypted preference records without reading real credentials. No screen unlock,
USB keep-awake change, permission grant, cloud account or ESP32 connection needed.
No UI suite rerun: no UI behavior was changed. Android HTTP transport itself has
not been exercised on the phone; actual I/O tests used desktop JVM loopback.

M1 DONE for the dormant synthetic-tested foundation. Local Git checkpoint uses the
configured human identity, no AI trailers; no GitHub publication.

## Limits and next gates

Real provider requests/model availability/schema compatibility, HTTPS certificate
integration, OEM key invalidation/reinstall and changed-account rotation are
**UNTESTED**. No cloud/model-generated explanation is shown on the phone yet.
M4 must supply opt-in consent, redaction tests, durable budget/cache and router
fallback before M5 optional explanation UI. Templates remain the current baseline.
No ESP32 or sensor reconnection required. Python/storage/firmware suites not rerun
because their code/protocol/rules are unchanged. Earlier LIVE radio/field gates
remain open; this card does not close Phase 2 hardware reliability.

Human follow-up after M4/M5 only: configure a schema-capable explicit endpoint/model
and personal key through reviewed UI, verify opt-out/offline/templates and budget
exhaustion first, then run one consented redacted synthetic cloud request. Do not
test with real identifiers to compensate for the currently absent redaction gate.
No GitHub push is part of M1. See ADR-26 and `android/cloud/README.md`.
