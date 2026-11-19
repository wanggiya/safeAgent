# Roadmap and timeline

2026-11-18 update:N1 research/design completed independently of the still-open
Phase2 live-radio gates. A5/A6 software and phone-posture workflow now exist;their
radio field acceptance and A2 reliability remain open. Network Guard/VPN and model
providers are not implemented. N2 is staged in NETWORK_GUARD_PLAN.md;older dated
checkpoint text below is historical,not a rollback of later implementation.

Current checkpoint (2026-11-17): work is partway through Phase2,with Phase1 baseline/
BLE tasks still open. A1 radio core and A4 posture are implemented; A2 has one clean
short v7 reception/Stop observation,not full reliability acceptance. A3 live finding
UI/notifications,A5 persistent radio history and A6 real investigation integration
remain TODO. LLM providers remain Phase4 work; no live LLM agent runs on the phone.
Dates below are original estimates,not current delivery commitments. TASKS.md and
status/IMPLEMENTATION_STATUS.md are the authoritative verified state. Git checkpoint
review is allowed before a phase is complete if open limitations remain explicit.

Baseline: 2026-11-13. Assumes **one person, ~10–15 h/week, with AI coding agents** doing most typing.
Dates are estimates; **gates, not dates, decide when a phase is done.** Full-time roughly halves durations.
Task IDs refer to TASKS.md. Old milestone names (M0–M5 from CORE_WORKFLOW_DESIGN.md) are shown for mapping.

## Overview
| Phase | Weeks (est.) | Dates (est.) | Outcome |
|---|---|---|---|
| 0. Consolidate (done 2026-11-13) + phone demo check | 1 | Nov 16 – Nov 22, 2026 | One repo, one plan; demo APK verified on your phone |
| 1. ESP32 radio sensor bring-up | 3 | Nov 23 – Dec 13, 2026 | Real board streams valid events; real recordings become fixtures |
| 2. Android sensor link + radio rules + posture audit | 6 | Dec 14, 2026 – Jan 24, 2027 | Phone app shows live radio alerts and "loophole" findings |
| 3. Network Guard (VPN/DNS) live baseline — old M2 | 6 | Jan 25 – Mar 7, 2027 | Real blocking with independent verification |
| 4. Model layer: cloud + local Qwen — old M3 | 5 | Mar 8 – Apr 11, 2027 | Agents investigate real findings online and offline |
| 5. ESP32 trusted companion + BLE — old M4 | 5 | Apr 12 – May 16, 2027 | Button approval, signed receipts, BLE transport |
| 6. Validation + Android v1.0 — old M5 | 4 | May 17 – Jun 13, 2027 | Measured report, repeatable demo, sideload release |
| 7. iOS app | 10–12 | Jun 14 – Sep 2027 | iPhone app over BLE with shared Kotlin core |
| 8. Later | — | — | Learning loop, more detectors, hardening, distribution |

```
2026 Nov  |0|--1--|
     Dec        |----------2----------|   (holidays included)
2027 Jan                         |-----------3-----------|
     Mar                                         |------4------|
     Apr–May                                               |------5------|
     May–Jun                                                         |---6---|
     Jun–Sep                                                               |-------7-------|
```

## Phase 0 — Consolidate (1 week)
- [x] Merge zip + repo, move docs, AGENTS.md, roadmap, task cards, shared fixtures, firmware JSON-escaping fix, per-channel deauth rule (2026-11-13).
- [ ] P0-1 Install `artifacts/PhoneDefender-Demo.apk` on your Android phone; walk through docs/status/PHONE_DEMO.md; run connected tests.
- [ ] P0-2 Record board facts: exact module marking, which USB-C port is native USB, button/LED pins; phone model, Android version, RAM, OTG support.
**Gate:** demo passes on phone (or failures recorded); hardware facts written in docs/status/IMPLEMENTATION_STATUS.md.

## Phase 1 — ESP32 radio sensor (3 weeks) → tasks F1–F3, H1
Flash firmware on Windows, see the event stream, record your own environment, tune thresholds, add BLE scan.
**Gate:** 1 h continuous run without crash; every line schema-valid; `seq` gaps measured; at least
two redacted real recordings added as fixtures; fixed-channel mode verified against your own AP's channel.

## Phase 2 — Android link, radio rules, posture audit (6 weeks) → tasks A1–A6
Port rules to Kotlin with shared fixtures; USB-OTG transport in a foreground service; notifications;
Posture Auditor v1 (the "detect loopholes" feature); findings screen alongside existing demo.
**Gate:** phone + plugged-in ESP32 raises a deauth/evil-twin alert from a fixture-injection test and
from at least one real owned-lab condition (e.g. your own open hotspot cloning your SSID); unplug shows
"sensor offline"; posture audit lists real findings on your phone with fix links. All JVM tests green.

## Phase 3 — Network Guard (6 weeks) → tasks N1–N4
Start with pure DNS policy/state simulation,then an isolated engine spike and a
consented DNS-only VPN filter. N1 comparison/ADR-21 is complete;no dependency adopted.
Exact-destination temporary blocks require separate N3 full forwarding/enforcer
validation. Owned DNS/endpoint evidence must distinguish DNS refusal from containment.
**Gate:** VALIDATION_PLAN V02, V07, V09, V13 pass on the phone with server-side evidence.

## Phase 4 — Model layer (5 weeks) → tasks M1–M5
Cloud provider, LAN provider (Ollama on your PC), on-device Qwen via llama.cpp, router, redaction,
budgets; connect investigation roles to real findings.
**Gate:** airplane-mode test: radio alert + explanation still produced (local model or template);
V08, V11, V15 pass; latency/RAM/battery for the local model measured and recorded.

## Phase 5 — ESP32 trusted companion (5 weeks) → tasks F4–F7
BLE GATT transport; pairing; button-gated approval bound to the action digest; signed receipts.
**Gate:** V10, V12 pass; app fully works without the accessory; no irreversible eFuse changes.

## Phase 6 — Validation + Android v1.0 (4 weeks) → tasks V1–V3
Run VALIDATION_PLAN with rules-only vs rules+agents vs rules+agents+ESP32. Publish raw counts.
**Gate:** another person reproduces one full incident + rollback from the docs.

## Phase 7 — iOS (10–12 weeks, needs a Mac) → tasks I1–I4
Convert `android/core` to Kotlin Multiplatform (or port to Swift if KMP blocks), SwiftUI app, CoreBluetooth
link to ESP32, NetworkExtension DNS filter, MLX/llama.cpp local model.
**Gate:** iPhone receives ESP32 radio alerts over BLE and explains them offline.

## Phase 8 — Later
Quarantined case memory and rule promotion (AGENT_AND_LEARNING_SPEC.md); BLE tracker database;
optional read-only "chat with your security assistant" surface (MCP server / OpenClaw skill — see ADR-07);
independent security review; Play Store policy review.

## Risks that could move dates
| Risk | Mitigation |
|---|---|
| Phone doesn't power the board via OTG / USB host flaky | Powered OTG hub; BLE transport earlier |
| Full VPN forwarding library is hard | DNS-only filter first (Phase 3 plan already does this) |
| Local Qwen too slow / hot on your phone | Smaller model, LAN provider, templates; measure before committing |
| Real deauth testing is illegal/unsafe outside an isolated lab | Use synthetic fixtures; test only owned gear |
| Agents "complete" tasks without running them | AGENTS.md: UNTESTED/UNVERIFIED labelling, gates require real logs |
