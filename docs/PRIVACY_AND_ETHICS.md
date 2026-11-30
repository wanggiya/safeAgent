# Privacy & ethics

M5 software adds optional explicit user-requested HTTPS explanation wiring and
INTERNET permission. No raw finding text/app inventory is passed: the M4 enum-only
projection remains mandatory. API setup stores endpoint/model/revision locally and
the personal credential in M1 Keystore-encrypted storage. Saving makes no request
and disables consent for explicit review. The configured host/model is visible.
API-key entry uses a password keyboard, blocks screenshots, is not saved to a
Bundle and is cleared on disposal/save. JVM strings cannot be perfectly zeroized.
No shared/API key committed, entered or sent during development. Device fake-provider
and real API tests remain UNTESTED while the phone upgrades; real key setup waits
until those fake-provider tests pass. Model text is untrusted plain display only,
separate from evidence/action controls. No model text is persisted to findings/audit.

M4 constructs requests from closed finding/check/status/severity/source enums only.
No raw sensor row, SSID, MAC/IP, hostname, app label/package, device ID, free-form
case text, wall time or local case hash is forwarded. Generic check/finding type
still reveals security-related metadata; cloud consent is off by default. There
is no share-details override. Model output remains untrusted text with no action
authority. No actual provider/network/key setup is connected before M5.

Private model-ledger preferences retain consent, revision, daily request limit,
UTC high-water day, count and at most2048 SHA-256 case hashes. Hashing is not
anonymization against guessable IDs; hashes remain local. Claims are retained
without eviction to preserve one-attempt-per-case across days/restarts; at capacity
cloud reservations stop. No reset button/durable monetary guarantee. User app-data
deletion resets private state and is outside this request-budget safeguard.
Generic model text cache is process-memory only, max64 entries/24h, source/version
separated and consent-revision gated. Revocation cancels pending cloud work but
cannot recall data already transmitted. Raw API errors and keys never enter UI.

M1 cloud adapter is dormant: no app caller/INTERNET permission or real cloud test.
Synthetic fake-server requests do not contain phone/radio identifiers. The adapter
bounds input and escapes data delimiters, but is NOT a redactor or consent gate.
M4 must provide those controls before any finding is passed to it. No API key is
committed or placed in the APK. Optional personal credentials use private AES-GCM
ciphertext and a non-exportable Android Keystore wrapping key; plaintext exists
temporarily in process memory and cannot be perfectly zeroized on the JVM.
Provider error bodies are never read/logged, exceptions contain closed reason codes,
and credentials/config/wire response diagnostics are redacted. Distributed builds
still require an authenticated backend rather than embedded shared credentials.

A6 stores only radio numeric/enum evidence and posture check/status/severity in
explanation cases; app labels, package inventory, SSIDs, MACs and raw rows are
excluded. Cases remain local in the existing private workflow database. Admission
is capped at 150 LIVE/50 SIMULATION cases; audit is append-only and has no automatic
age deletion in this prototype. No cloud/model calls occur. Historical cases are
not current security verdicts. A future archival/deletion policy must preserve
authorization records; do not imply A5's seven-day retention applies to workflow audit.
Defensive only. Passive listening to broadcast management frames/adverts only. Don't capture payloads, don't store
other people's identifiers longer than needed (hash MACs, rotate). Cloud calls: redacted by default, user opt-in for details.
Check local laws; only test on equipment you own.

## Concrete rules (2026-11-13)
- Radio data describes *other people's* devices. Keep raw recordings in `lab/recordings/` (git-ignored);
  redact SSIDs/BSSIDs before anything becomes a fixture or leaves your machine.
- On the phone: retain raw sensor events for a bounded time (default proposal: 24 h), findings longer.
- Cloud model calls: redacted by default; "share details" is an explicit per-user opt-in shown in settings.
- No offensive features, ever: no deauth/beacon transmission, no packet injection, no credential capture,
  no HID/input injection (DECISIONS.md ADR-08), no exploitation of other devices.
