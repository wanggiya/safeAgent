# ESP32 protocol

Two layers. **§A sensor stream (v1)** is implemented in firmware (F1 verified on one ESP32-S3; see status/F1_SENSOR_VALIDATION.md). **§B companion
protocol** is the Phase 5 design for approvals and receipts. Schema: protocol/event.schema.json.

## §A Sensor stream v1 (Phase 1–2)
- Transport: USB CDC (Android) — newline-delimited JSON, one object per line, UTF-8 (receivers must tolerate
  invalid bytes: SSIDs are raw). BLE GATT (Phase 5): same objects on a notify characteristic, chunked to MTU
  with `{"seq":..,"part":i,"last":bool}` framing (to be specified in task F4).
- Envelope: `v` (=1), `seq` (per-boot counter; gaps = drops), `ts` (sender uptime **ms**), `src`, `type`, `data`.
- Events: `hello`, `heartbeat`, `ap_seen`, `deauth_rate`, `beacon_rate`, `ble_seen`, `ack`, `error`.
- Commands phone → ESP32 (one JSON per line, max 256 bytes): `{"cmd":"ping"}`,
  `{"cmd":"set_channel_mode","mode":"hop"}`, `{"cmd":"set_channel_mode","mode":"fixed","ch":6}`.
  Unknown commands return `error`. There will never be commands for transmitting frames, shell, or file access.
- Security status: unauthenticated. Anything on this stream may raise an alert but can never authorize an action.
- F1 baseline firmware 0.2.2 uses passive scans only, channels 1..11. Fixed mode scans its selected
  channel only. Scans pause rate sampling; counters/windows restart afterward. Events retain the
  existing schema. Build/flash/smoke evidence and long-soak results: status/F1_SENSOR_VALIDATION.md.
- Changing it: edit the schema first, add/adjust fixtures, then firmware + tools/host + android/core in one change.

---

# §B Proposed ESP32 companion protocol (Phase 5)

Status: design outline, not an audited cryptographic protocol. Use reviewed cryptographic libraries and protocol constructions; do not invent a cipher or signature format.

## Hardware verification
Assume ESP32-S3 N8R8 until checked. Confirm native USB availability, connector type, dedicated button, LED pins, power draw and Android host behavior. Do not repurpose BOOT casually: its behavior during reset can alter boot mode. SD storage is deferred. Keep Wi-Fi/BLE disabled initially unless needed for a defined feature.

## Transport
USB CDC via application firmware; Android uses USB host permission and a compatible CDC implementation. Define length-prefixed frames with schema version, type, bounded payload size, request ID and clear malformed-frame handling. Authenticate message contents at the application layer; a USB identity string is not proof of device identity.

## Messages
HELLO / CHALLENGE / AUTHENTICATE; GET_STATUS; REQUEST_APPROVAL; APPROVAL_RESULT; SIGN_RECEIPT; RECEIPT_RESULT; CANCEL. No arbitrary shell, executable upload, general signing oracle or automatic keyboard emulation.

## Pairing and authorization
Provision a unique accessory identity/key. Bind the phone to the expected public identity through an explicit enrollment procedure. Establish an authenticated session using fresh nonces and a reviewed construction. Signed approvals include domain separation, protocol version, accessory ID, session ID, request ID, action digest, policy digest and freshness fields. Verify all of them on the phone. Handle reset/reconnect by starting a new session so previous requests cannot be replayed. Rate-limit requests and distinguish approval signatures from receipt signatures.

## Physical approval
Store pending action digest in firmware; require a dedicated button event within a bounded window; cancel on detach/reset/session loss. The phone UI displays action details, but is not an independently trusted display. Consequently button approval cannot prove informed authorization if the host itself is malicious. A future accessory screen or independent enforcement gateway would change that boundary.

## Evidence receipts
Sign batches of incident hashes with sequence number, session identity and previous receipt hash. Persist/anchor receipt heads outside the phone if rollback detection matters; hash chaining alone cannot detect all truncation. Sign only domain-separated bounded receipt structures. A receipt attests to submitted bytes, not truth or completeness.

## Provisioning and lifecycle
Keep development keys separate. Document enrollment, replacement, revocation, updates and recovery. Plan secure boot, flash encryption and debug/bootloader changes only after firmware is stable and recovery is tested on development hardware. Production hardening may involve irreversible eFuse operations; perform a device-specific review before making those changes. Do not describe the board as a certified secure element.
