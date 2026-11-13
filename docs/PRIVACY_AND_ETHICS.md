# Privacy & ethics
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
