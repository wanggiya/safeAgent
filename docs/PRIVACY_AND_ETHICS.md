# Privacy & ethics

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
