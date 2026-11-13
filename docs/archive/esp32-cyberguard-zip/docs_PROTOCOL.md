# ESP32 -> phone protocol v1
Newline-delimited JSON (one event per line) over USB CDC; over BLE use a notify characteristic with the
same JSON chunked to MTU (add `seq`/`last` framing in Phase 2). See `protocol/event.schema.json`.
Event types: `hello`, `heartbeat`, `ap_seen`, `deauth_rate`, `beacon_rate`, `ble_seen`.
Phone -> ESP32 commands (v1, minimal): `{"cmd":"set_channel_mode","mode":"hop|fixed","ch":6}`, `{"cmd":"ping"}`.
