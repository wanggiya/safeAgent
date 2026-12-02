# Architecture

X2 connects catalog recommendations to user-facing cards. Only an explicit user
tap can open a fixed SettingsTarget;the ViewModel revalidates the catalog target
before opening,then reads the relevant posture check again on return. Outcomes
are Changed/Unchanged/Could not verify,not proof of remediation. Simulation radio
cards explain only. Preferences store enum-level choices and bounded enum/date
reminder keys,not external labels or observation content.

X1 catalog foundation:typed radio/posture finding -> ActionCatalog primary ID ->
PolicyEngine catalog gate -> descriptive recommendation. Targets are derived enum
values,not caller/model strings. No action execution or app wiring is added. Tier B
is hard-disabled;Tier D forbidden;MODEL-originated selections rejected. Existing
network simulation and A6 explanation APIs retain their separate contracts.

N1 design (2026-11-18):planned Network Guard starts with DNS-endpoint-only routing,
manual rule configuration and truthful limited/off/degraded states. Hev2.20.0 is
the preferred unadopted engine-spike candidate. No VPN is implemented or activated;
no N3 enforcer/model connection exists. See NETWORK_GUARD_PLAN.md and ADR-21.

A6 connects new radio groups and user-triggered posture REVIEW/UNKNOWN results to
FindingAdapters -> bounded app queue -> FindingInvestigation -> PolicyEngine's
explain-only gate -> existing WorkflowStore. Explanations use static offline
templates, not deployed LLM roles. Each accepted case commits evidence and five
audit steps atomically as CLOSED_NO_ACTION, with no enforcer/model handle. History
does not resubmit cases. Existing A3 opt-in notifications remain separate.
Current and saved radio details can link to an exact historical case through the
same epoch/group/source identity. Opening a link only reads; missing cases remain
missing and are never recreated from old evidence.
The process queue counts saved/duplicate outcomes separately from overflow, case
capacity, policy rejection, timeout and storage exceptions. A completed attempt is
not necessarily a saved case. Timeout after commit is ambiguous; history is checked
without automatic replay. These counters reset on process restart.

A5 adds durable numeric observation history to the A3 path: detection -> in-memory
grouping -> bounded background writer -> independent Room radio_history table.
History reads never restore live sensor state, replay notifications or authorize actions.
Room migration 1 to 2 preserves the existing workflow tables. Retention is 500 LIVE
and 50 SIMULATION groups, with seven-day pruning on writes/history access. No raw
sensor archive, identifiers, model integration or A6 enforcement is added.
See ADR-19 and status/A5_HISTORY_2026-11-18.md. The A3 notes below describe its
original scope before persistence was added.

A3 adds a read-only path from deterministic radio findings to bounded numeric
observation groups,offline explanations and opt-in Android notifications. LIVE and
SIMULATION remain separate; degraded trigger quality is sticky within a group.
Grouping is not incident identity. No persistence/A6 workflow/model/enforcement
connection is added. See status/A3_FINDINGS_2026-11-17.md and ADR-18.

A2 v7 experiment: app/sensor/QueuedSensorReader owns blocking USB read/close,
with close-before-wait,bounded completion and a lease against stalled replacements.
Core select/framing/validation stay unchanged. One short real reception/Stop
observation is user-reported; intermittent root cause/full reliability UNVERIFIED.
See status/A2_QUEUED_READ_2026-11-17.md and ADR-17.

F1-M (software and partial hardware verified; phone stream errors unresolved): additive measured-window v1 metadata is
produced by pure firmware measurement.h plus the ESP32 adapter, validated by pure
core SensorMeasurement/Python measurement, and projected numerically by existing
SensorTelemetry into the app report. No module/dependency or agent/tool changes.
Rate rules use normalized per_s for measured events and retain legacy replay
behavior. RF pauses/drop limits stay separate from USB session quality. See
status/F1_MEASUREMENT_2026-11-16.md and ADR-16.

## A2 receive diagnostics v6 (2026-11-16)

The Android serial reader feeds a bounded channel, core line framer and strict
decoder, then deterministic radio rules. Pure core snapshots assess per-connection
data quality; Android status/UI/private report display it. Explicit byte accounting
starts at the serial API, not at firmware transmission. A degraded stream remains
visibly incomplete while valid rows continue to detection. Model interpretation and
policy enforcement are not connected to this diagnostic path. Content-free syntax
metadata and bounded closed-session summaries assist attribution without storing
raw rows. Details and honest verification: status/A2_STREAM_QUALITY_2026-11-16.md.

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
The protection path needs no LLM or framework; the LLM layer is a thin in-house set of
providers/router/Explainer built step by step (ADR-23). Actions come only from a tiered
catalog designed for non-expert users (ADR-22). See ACTIONS_AND_AGENT_PLAN.md.

## 5. Real-time path vs. thinking path
- **Real-time (ms–s):** sensor counts → rules → notification; VPN rule match → block. No network,
  no model, no framework. Must work in airplane mode with the ESP32 attached.
- **Thinking (s–30 s):** findings → investigation roles → proposal → policy → approval → action.
  Bounded: ≤3 model calls, ≤5 read-only tool calls, 30 s deadline per incident (configurable).
- Model failure, timeout or garbage output ⇒ incident marked inconclusive, real-time path unaffected.

## 6. Model routing (online API + offline Qwen)

M5 software (2026-11-30, device validation pending): radio detail/history and phone
REVIEW/UNKNOWN checks open a shared non-exported ExplanationActivity. It renders
a built-in template immediately and only starts the M4 route on Explain with AI.
Source/simulation/history/incomplete labels are independent of model text. Plain
Text renders untrusted advisory content; no links, action selection or execution.
Core ExplanationSession admits one task, survives same-request rebinding over
rotation and rejects old-generation results. Leaving the Activity cancels pending
work; process recreation shows a template and never auto-replays a request. M4
durable reservations still count failures/cancellation and enforce case budgets.

CloudSetupActivity accepts an explicit schema-capable HTTPS endpoint/model and
personal key, with screenshot protection/password keyboard/no Bundle key state.
Save/remove disable cloud consent before changing profile/key material; saving
never calls the API. Setup operations serialize; fresh profile revision creates a
fresh router/cache. The UI shows configured host/model so consent is reviewable.
Keys use M1 Keystore storage. A one-attempt M1 provider is created only inside an
M4-reserved call, avoiding an instance-local cap masquerading as daily routing.
Android validated-network indication supplies online status without a probe.
No Qwen/LAN runtime is added. INTERNET permission is now present, but no real key,
configuration or request was used during development. Real API test waits until
M5 fake-provider phone checks pass, as explicitly requested. Actual phone checks
are postponed while the user's phone upgrades; no hardware/UI success claimed.

M4 (2026-11-20): core ModelRouter/ModelControls use a default-off consent flag and
an atomic durable ModelLedgerStore. Android private preferences implement the port
in a single process, committed before provider dispatch. Each cloud attempt counts
even on failure/cancellation. Default10/day, user0..100; UTC day increases reset
only the daily count. Rollback never grants a fresh budget; earlier-day requests
pause. One hashed case identity can reserve once across normal restarts/days;
the bounded2048-case ledger fails closed at capacity rather than evicting claims.
App-data deletion/backup manipulation is not a tamper-resistant budget guarantee.

Requests are rebuilt from CatalogFinding enums, source mode and posture severity.
Case IDs are hashed locally and omitted from prompts; raw names/addresses/app
labels/evidence/timestamps/destinations cannot enter this input type. This stronger
allowlist replaces string-pattern masking; no share-details bypass is offered.
It still discloses a generic security finding/check to the configured provider.

Cloud calls require consent, online indication, provider and durable reservation.
Up to64 generic responses are cached in process for24h by kind/status/severity,
mode/template/prompt version, bound to consent revision and router's fixed provider.
Cache hits do not spend a request; they are not current evidence or security status.
Consent/settings changes cancel this process's active cloud task through the shared
controls object; revision recheck prevents publishing a revoked response. No refund.
Provider failure, timeout, invalid output, denial or offline state falls back to an
optional injected on-device provider, then templates. No local model/LAN backend is
implemented. Caller cancellation propagates. Provider cancellation is cooperative;
deterministic detection/alerts must never wait for this optional thinking path.

M4 privacy/budget Activity is available from the test lab. It explicitly says no
API is connected. No INTERNET permission or provider wiring; real API setup/test
is scheduled after M5 per user instruction. M5 must preserve baseline templates,
source/uncertainty labels and policy-only action selection while adding model text.

M1 foundation (2026-11-19): `android/cloud` implements the existing ModelProvider
port for the new EXPLAINER role only; the simulated three-role investigation is
unchanged. OpenAI-compatible Chat Completions and Anthropic Messages requests use
JSON-schema output and no tools. The returned `{explanation: string}` is untrusted
advisory data, not a Proposal or ValidatedAction. ProposalDecoder still applies
only to the existing simulated planner path. Cloud response decoding rejects
refusal/truncation/tool blocks/malformed or unknown explanation fields.

M1 is deliberately dormant: no app caller, cloud settings screen, real key,
INTERNET permission or remote request. The public transport requires HTTPS with
platform certificate/hostname verification; local fake HTTP is internal to tests.
Credentials use AES-GCM private ciphertext with a non-exportable Keystore wrapping
key. Per-instance atomic attempt reservation (failed attempts count), request/output
size/token caps and deadlines are backstops; they do not implement daily billing
limits. M4 must add consent,redaction,durable budgets and fallback routing before
M5 connects findings. No model can choose catalog buttons or receive action handles.

The routing below remains the target, not current runtime behavior:
```
if user enabled cloud AND network up AND budget left  -> CloudProvider (redacted context)
elif local model loaded and fits RAM/battery policy   -> LocalProvider (Qwen, on-device llama.cpp)
elif LAN model configured and reachable               -> LanProvider (Ollama/llama-server on your PC)
else                                                   -> TemplateProvider (no LLM)
```
- All providers implement the existing `ModelProvider` port and return **untrusted structured output**.
  `ProposalDecoder` validates the simulated planner; `ExplanationOutput` independently
  validates the one-field explanation response, never turning it into a proposal.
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
| Android | USB-C OTG, CDC serial (`usb-serial-for-android`) | Phone acts as USB host; power/cable compatibility must be tested; needs USB permission. |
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


## Implemented radio core (A1, 2026-11-14)

`core.radio` now provides a bounded protocol-v1 decoder and passive deauth, beacon
and mixed-security AP heuristics. Python and Kotlin share replay expectations and
boundary vectors. This layer returns data-only findings without a model or
enforcement path. Android USB input (A2), findings UI (A3) and investigation
integration (A6) remain planned. See status/A1_RADIO_VALIDATION.md for verified scope.


## Android USB adapter (A2 software, 2026-11-14)

The app now contains sensor/ with a user-started connectedDevice foreground
service. Private USB permission handling precedes startup; a 32x2048-byte queue
and 8192-byte line framer feed strict core.radio decoding. Disconnect, corruption
and queue loss reset evidence. Reconnect needs an existing grant or a new user
grant in the visible app. Startup requests a known supported AP channel or hop.
The UI separates aggregate live connection diagnostics from simulated results.
Software and offline phone UI checks passed; live phone/board power, events and 20-cycle
acceptance remain UNTESTED. No findings persistence, attack notifications or
radio enforcement was added. See status/A2_USB_VALIDATION.md.

A2 diagnostic v3 adds fixed validation-detail and heuristic-kind counts/timestamps
to the existing bounded connection report. It retains no raw event or identifier.
Shared decoder acceptance and rule thresholds remain unchanged; A3 finding details
and notifications are still pending. User-supplied v2 reports support live sensing
and three recoveries, with two unexplained rejections and five unclassified heuristic
firings. This is partial evidence, not full USB acceptance. See status/A2_USB_VALIDATION.md.

A2 v4 batches numeric-only diagnostic evidence, per-connection sequence telemetry,
mode acknowledgement and one private saved report. Android file persistence stays
in app; core has no Android/storage handle. Saved reports may be stale and never
set live status on restart. This is diagnostic snapshot storage, not A5 raw/event
retention. Hardware acceptance remains pending; see status/A2_BATCHED_PHONE_VALIDATION.md.

A2 v5 uses pure-core receiveSensorChunk (coroutines select) for idle wakeups without
an independent timeout cancelling an already-selected byte chunk. App USB and
file ownership stay in app; no new dependencies. Regression/source evidence and
remaining field limits: status/A2_RECEIVE_RACE_2026-11-15.md.

## Implemented phone posture v1 (A4, 2026-11-15)

User-triggered AndroidDeviceStateReader collects current-profile OS/security and
app-capability metadata; pure core PostureAuditor returns 14 bounded data-only
results. The phone screen separates observed/review/unknown outcomes and exposes
only user-initiated Settings links. No model, enforcer or automatic settings write.
Explicit partial coverage prevents treating missing app/permission data as clean.
Inventory is local/in-memory; summaries exclude app names. A4 is verified on one
Samsung Android13 phone; other platform/OEM/profile coverage remains unverified.
This gives the project a second observation source beyond radio; A6 live incident
integration and optional LLM explanations remain planned. See
status/A4_PHONE_POSTURE_VALIDATION.md and ADR-15.
