# Architecture

Status 2026-11-13: unified design. Merges the original "Phone Defender" plan (Android VPN + bounded
investigation agents, ESP32 as approval companion) with the "ESP32 CyberGuard" plan (ESP32 as passive
Wi-Fi/BLE sensor, cloud/local LLM router). The original documents are kept in `docs/archive/`.

## 1. One-paragraph summary
The **phone is the brain**, the **ESP32-S3 is the eyes and the trusted button**, the **LLM is the
explainer/investigator, never the hand**. Deterministic detectors run continuously (real time). Only
*findings* go to the agents. Every action an agent proposes goes through a deterministic policy gate,
and risky ones need user approval (on-screen first, ESP32 button later). Everything keeps working
offline: rules + local Qwen (or templates if no model fits).

## 2. Honest capability boundaries (read before designing anything)
| Claim people expect | Reality | What we build instead |
|---|---|---|
| "ESP32 runs the AI agent" | ESP32-S3 has 512 KB SRAM + 8 MB PSRAM. It can call a cloud API (like MimiClaw) but cannot run Qwen. | ESP32 = sensor + trusted I/O. Models run on the phone, a LAN PC, or the cloud. |
| "Plug ESP32 into phone to scan it for viruses" | A USB accessory cannot read another device's storage or memory. | Phone-side app audits what the OS lets it see (apps, permissions, settings). |
| "Antivirus on Android" | Ordinary apps can list packages/permissions/installers, not inspect other apps' memory. | Posture audit + known-bad package/hash matching + network filtering. |
| "Antivirus on iPhone" | iOS sandbox forbids inspecting other apps or system traffic (except via a VPN/DNS extension). | iOS: sensor alerts, network checks, DNS filtering, link checks, advice. |
| "Block all attacks in real time" | Zero-days and kernel compromises are out of reach. | Measured detection latency for the specific attacks in THREAT_MODEL.md. |
| "Let AI control the phone (like Handsy/HID)" | USB HID keyboard/mouse injection is an attack technique. | **Forbidden** in this project (DECISIONS.md ADR-08). |

## 3. Component diagram
```
 [Air: Wi-Fi / BLE]
        |
 ┌──────▼─────────────────────┐   USB-C OTG (Android, NDJSON over CDC)
 │ ESP32-S3 N8R8 firmware      │──────────────────────────────┐
 │  • Radio sensor (passive)   │   BLE GATT (iPhone; Android  │
 │  • Approval button + LED    │   wireless fallback)          │
 │  • Signing key (Phase 5)    │──────────────────────────────┤
 └─────────────────────────────┘                              │
                                                              ▼
 ┌──────────────────────────────── Phone app (Android first) ───────────────────────────────┐
 │  Transports ──► Event bus (protocol v1, untrusted input, bounded queues)                   │
 │                                                                                            │
 │  DETECTORS (deterministic, always on, no LLM)                                              │
 │   • Radio Sentinel     — deauth flood, evil twin, beacon flood, BLE trackers              │
 │   • Posture Auditor    — "loophole" checks: sideloaded/risky apps, accessibility/device-  │
 │                          admin abuse, user CA certs, USB debugging, screen lock, OS patch  │
 │   • Network Guard      — VPN/DNS filter, blocklists, temporary exact-destination blocks    │
 │   • Link Checker       — URL/phishing heuristics on shared/opened links                    │
 │                │ Findings                                                                  │
 │                ▼                                                                           │
 │  ORCHESTRATOR (explicit Kotlin state machine, persisted in Room — android/core)           │
 │   Investigator → Challenger → Response Planner   (LLM roles, budgets, deadlines)          │
 │   Explainer (plain-language advice; templates when no model)                               │
 │                │ typed Proposal (never free text → action)                                 │
 │                ▼                                                                           │
 │  POLICY GATE (deterministic PolicyEngine) → approval? → Enforcer → Verifier → timeline    │
 │                                                                                            │
 │  MODEL ROUTER: cloud API (online, user consent, redacted) → local Qwen (on-device or LAN)  │
 │                → templates                                                                 │
 └────────────────────────────────────────────────────────────────────────────────────────────┘
```

## 4. The agents ("multi-agent" without giving an LLM the keys)
| Agent | Kind | Input | Output | May act? |
|---|---|---|---|---|
| Radio Sentinel | deterministic rules (Kotlin, mirrored in tools/host Python) | ESP32 events | Finding | no |
| Posture Auditor | deterministic checks via Android APIs | OS state, periodic + on change | Finding (+ "fix it" deep link) | no |
| Network Guard | VPN service + rules | traffic metadata (no payload) | Finding; enforces *already-validated* rules | only validated rules |
| Link Checker | heuristics + optional reputation API | URLs the user shares to the app | Finding | no |
| Investigator | LLM role | bounded finding context + read-only tools | hypotheses with evidence IDs | no |
| Challenger | LLM role | investigator output | benign alternatives, gaps | no |
| Response Planner | LLM role | the above | typed Proposal (schema-checked) | no — proposal only |
| Explainer | LLM role or template | Finding/Incident | plain-language text | no |
| Policy Gate | deterministic code (`PolicyEngine`) | Proposal + policy + evidence | Accepted / RequiresApproval / Rejected | grants capability |
| Approval Companion | ESP32 button (Phase 5), on-screen before that | action digest | signed approval | human decides |

Roles may share one model sequentially; their agreement is not independent evidence
(AGENT_AND_LEARNING_SPEC.md). Agents are plain Kotlin classes behind ports
(`ModelProvider`, `Enforcer`, `Verifier`, `WorkflowStore`, `Clock`) in `android/core`.
Frameworks such as OpenClaw are **not** in the protection path (ADR-07).

## 5. Real-time path vs. thinking path
- **Real-time (ms–s):** sensor counts → rules → notification; VPN rule match → block. No network,
  no model, no framework. Must work in airplane mode with the ESP32 attached.
- **Thinking (s–30 s):** findings → investigation roles → proposal → policy → approval → action.
  Bounded: ≤3 model calls, ≤5 read-only tool calls, 30 s deadline per incident (configurable).
- Model failure, timeout or garbage output ⇒ incident marked inconclusive, real-time path unaffected.

## 6. Model routing (online API + offline Qwen)
```
if user enabled cloud AND network up AND budget left  -> CloudProvider (redacted context)
elif local model loaded and fits RAM/battery policy   -> LocalProvider (Qwen, on-device llama.cpp)
elif LAN model configured and reachable               -> LanProvider (Ollama/llama-server on your PC)
else                                                   -> TemplateProvider (no LLM)
```
- All providers implement the existing `ModelProvider` port and return **untrusted structured output**
  that `ProposalDecoder` validates strictly.
- Cloud: any OpenAI-compatible or Anthropic endpoint. For personal use the API key lives in Android
  Keystore-backed storage; for any distribution, put keys behind your own authenticated backend (never in the APK).
- Local on phone: small instruct Qwen in GGUF Q4 via llama.cpp (JNI) — start with ~1.5–4 B params,
  choose by measured latency/RAM on your actual phone. Re-check the current Qwen release at Phase 4.
- Redaction default: MACs truncated, SSIDs/hostnames omitted unless the user enables "share details".
  Untrusted strings are always sanitized and wrapped in `<data>` delimiters.
- The Python `tools/host/cyberguard/llm/router.py` is the working prototype of this logic.

## 7. ESP32 ↔ phone transports
| Phone | Primary | Notes |
|---|---|---|
| Android | USB-C OTG, CDC serial (`usb-serial-for-android`) | Phone powers the board; most reliable; needs USB host permission. |
| Android | BLE GATT (fallback) | Same NDJSON, chunked with seq/last framing. |
| iPhone | BLE GATT only | Generic USB serial is not available to iOS apps; Lightning needs MFi. |
Implement BLE in firmware by Phase 5 so iOS is not blocked later.

## 8. ESP32-S3 role details
- Phase 1–2: passive radio sensor (see firmware/esp32s3/README.md). Promiscuous mode and channel hopping
  mean the sensor cannot also be a normal Wi-Fi client; it is a dedicated sensor, not the phone's network.
- Phase 5: trusted companion — unique key, pairing, button-gated approval of an *action digest*,
  signed evidence receipts (ESP32_PROTOCOL.md). Wi-Fi and BLE share one radio: measure sensor gaps
  while BLE is active.
- Not a secure element; no production eFuse/secure-boot changes during development.

## 9. Persistence, failures and recovery (kept from the original design)
Room entities: Incident, Observation, Hypothesis, Proposal, Approval, ActionReceipt, Verification, Rule,
CaseMemory, plus SensorEvent/Finding for radio and posture. Each incident records model/provider,
prompt, policy and fixture versions.
- Model/cloud outage: rules continue; investigation inconclusive/delayed.
- ESP32 detach: radio alerts stop with a visible "sensor offline" state; base protection continues;
  pending hardware approvals expire.
- Process restart: reconcile persisted rule deadlines with actual enforcement before showing status.
- Queue overflow: keep forwarding responsive; record dropped telemetry (`seq` gaps for sensor events).
- VPN failure: show loss of protection explicitly.

## 10. Platform boundaries
TLS payloads stay encrypted; encrypted DNS/ECH reduce domain visibility. IPv6, UDP/QUIC, tethering,
work profiles, and other VPN apps need explicit testing. Android 11+ package visibility requires
`QUERY_ALL_PACKAGES` for a full app audit (fine for sideloaded personal use; restricted on Play).

## 11. Code layout mapping
See PROJECT_STRUCTURE.md. Detailed core workflow/state machine design: CORE_WORKFLOW_DESIGN.md.
