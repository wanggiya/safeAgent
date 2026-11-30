# Cloud provider foundation

M5 software now connects optional explanation UI through M4 consent, enum-only
redaction, durable request budgets and routing. The app has INTERNET permission,
but no real profile/key/provider request was configured or tested in development.
Saving personal API setup sends nothing and revokes consent; an explicit Explain
with AI tap is required. M5 phone/fake-provider acceptance remains UNTESTED during
the user's phone upgrade. Real API setup/testing waits until those checks pass.
JVM tests here still need no real key or remote request.
Existing deterministic templates/detection work independently.

`CloudProvider : ModelProvider` accepts **EXPLAINER only** and returns untrusted
`{"explanation":"..."}` JSON. It rejects cloud investigator/planner calls.
No actions, catalog selections, tools or execution handles. OpenAI-compatible
Chat Completions uses `response_format.json_schema` with `strict=true`; Anthropic
Messages uses `output_config.format`. A provider/model must support that schema
dialect; no fallback to plain JSON/text. Full endpoint URI and model are explicit
trusted configuration. Public configuration requires HTTPS and disallows URL
credentials/query/fragment. Default TLS/hostname verification stays enabled.

Limits: 16 observations, 1,024 characters per detail, 16 KiB request, 32 KiB
response, 2,048-character explanation, 24 nesting levels, duplicate decoded keys
rejected. Default 512 output tokens/15 s/one attempt per provider instance; bounded
configuration ranges are enforced. Attempts are reserved atomically and failures
consume the reservation. This is not a billing limit: no monetary guarantee and
no durable budget across provider replacement/restart. No automatic retry or redirect.
Cancellation disconnects before joining the I/O worker; DNS/platform close behavior
remains best-effort, so the deadline is not a hard real-time shutdown guarantee.

Context must already be consented/redacted by M4. M1 rejects network destinations
and intermediate hypothesis/challenge fields but does not detect every private
identifier in strings. JSON serialization escapes `<` and `>` before wrapping data;
prompt text is not the security boundary. Strict response decoding rejects
refusal/truncation/tool blocks and unknown explanation fields, while allowing
provider envelope metadata such as usage/IDs. Output remains untrusted even if valid.
Do not execute it or interpret it as proof of an attack/remediation.

`app/models/KeystoreCloudKeys` implements the key source for personal use: AES-256-GCM
private ciphertext, provider enum as AAD, fresh IV, non-exportable Android Keystore
wrapping key. Invalid ciphertext/key material fails closed. No production storage
caller/UI yet. `CloudSecret.toString()` is redacted; byte copies from `forStorage()`
must be cleared by storage adapters. JVM strings cannot be reliably zeroized.
Distributed apps still need an authenticated backend, never a shared key in the APK.

Run from **Windows**, in `android`:

```powershell
.\gradlew.bat :cloud:test :core:test :simulation:test --console=plain
.\gradlew.bat -PwithAndroid=true :app:assembleDebug :app:lintDebug :app:assembleDebugAndroidTest --console=plain
```

The JVM suite uses synthetic contexts/keys and an internal `127.0.0.1` HTTP fake
server. No external endpoint is contacted. After installing both debug APKs on an
authorized Android test phone, run the headless storage checks:

```powershell
adb shell am instrument -w -e class dev.phonedefender.app.models.KeystoreCloudKeysTest dev.phonedefender.app.test/androidx.test.runner.AndroidJUnitRunner
```

Tests restore original encrypted preferences without reading real credentials.
Real provider compatibility, TLS integration, OEM key invalidation/reinstall and
compromised-process resistance are not established by these tests. See
`docs/status/M1_CLOUD_PROVIDER_2026-11-19.md` and ADR-26 for actual verification.
