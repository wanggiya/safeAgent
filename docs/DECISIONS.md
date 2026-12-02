# Decisions (ADRs), sources, and open questions

## ADR-28: template-first, user-requested explanation screen (2026-11-30)

M5 uses one non-exported Activity shared by radio/history and posture REVIEW/UNKNOWN
links. Always render the fixed template and source/history/quality disclaimers;
model text is optional untrusted plain Text. It cannot choose catalog actions or
replace evidence, direct Settings, or create a successful remediation result.
No model request on navigation, recreation or detector events. One UI task with
generation guards; same-request rotation retains it, leaving cancels it. No task
or response persisted in saved state/Room. M4 reservations survive normal restart.

Add a personal API setup screen so later real tests need no secret source edits.
Endpoint/model/key are explicit user input, validated by M1 HTTPS configuration.
Setup serializes, disables consent before replacing metadata/credentials and sends
no request. No key saved in Bundle, preferences plaintext or logs; Keystore stores
ciphertext. Password keyboard and FLAG_SECURE reduce accidental exposure, not root/
process compromise. Config revisions invalidate process router/cache. Create a
one-attempt M1 provider inside each M4-reserved request; daily/case budget stays
in durable controls. Add normal INTERNET permission for this explicit path only.

Use validated Android network capabilities, no external probe. No local Qwen/LAN
implementation or model tools. Debuggable-only test injection is internal process
code, never externally addressable via intents. Fake provider tests require no
actual API credentials or traffic. The user postpones phone tests during an OS
upgrade; mark them UNTESTED. Do not perform real API tests until M5 fake-provider
phone validation passes and the user supplies personal configuration afterward.

## ADR-27: enum-only cloud context and durable request reservations (2026-11-20)

M4 adds a pure router/controls/ledger port, keeping Android storage/UI in app.
Follow the Python prototype's cloud->local->template order but do not copy its
external network probe or raw messages: trusted online indication is passed in.
Local means on-device only; LAN remains a separately consented future adapter.
No model SDK/dependency or INTERNET permission is added. Provider/key setup and
real API testing wait until after M5, per the user's explicit instruction.

Use closed CatalogFinding types, mode and posture severity to construct generic
context. Omit all arbitrary details and local IDs rather than attempting regex
redaction of free-form telemetry. This sacrifices case-specific narrative to make
the first Explainer boundary reviewable. No share-details toggle. Output has one
bounded string field; reject extra/duplicate fields, nesting, controls and bidi
format characters. Text cannot choose a catalog action or be evidence of success.

Default-off consent and0..100 requests/day(default10) live in an atomic durable
single-process ledger. Persist reservation before dispatch; no refund on errors,
timeouts or cancellation. UTC high-water day prevents budget reset by clock
rollback. One SHA-256 local case identity/mode is reserved once across days and
normal restarts. At2048 claims, fail closed rather than evict authorization history.
This is not a money/token limit or resistance to app-data deletion/root tampering.
No silent recovery/reset of corrupt ledger; show unavailable and use templates.

Use one AppModelControls singleton for UI and future M5 router. Signal changes
before disk I/O, block this process during/after failed writes, cancel pending cloud
work and recheck persisted consent revision before publishing a result. Data already
transmitted cannot be recalled. Providers must cooperate with cancellation; no
hard real-time deadline claim. Caller cancellation remains cancellation.

Cache only generic redacted text, max64 entries/24h in process memory, keyed by
kind/status/severity/mode/template/prompt version and bound to consent revision.
Provider is fixed for a router instance; replacing provider creates a fresh cache.
No model response stored in preferences; cache hits spend no request and convey no
new/current evidence. Detection/alerts/actions remain entirely outside this path.
M5 will retain immediate templates and explicit model/source/uncertainty labels.

## ADR-26: dormant explanation-only cloud boundary (2026-11-19)

Implement M1 in a separate JVM/Android-compatible cloud module behind the core
ModelProvider port. Core stays free of Android and HTTP/provider SDK imports.
Use existing pinned serialization/coroutines and platform URLConnection, not a
new SDK/dependency. Support OpenAI-compatible Chat Completions response_format
json_schema/strict and Anthropic Messages output_config.format json_schema.
No tool definitions or automatic retries, redirects, streaming or action fields.
Only EXPLAINER is accepted. The old simulated Investigator/Challenger/Planner
workflow is unchanged; those cloud roles remain deferred under ADR-23.

Bound request bytes, observations, string lengths, output tokens, response bytes,
explanation length and attempt/deadline limits. Failures consume attempt reservations.
This instance-local cap is not a durable incident/daily budget; M4 owns those.
No silent fallback to JSON mode or plain text when schema support is unavailable.
Known refusal, truncation and tool content fail closed; transport/provider errors
become closed reason codes without raw content. HTTPS uses platform TLS verification;
only an internal test override can use numeric-loopback HTTP. Cancellation closes
the connection before awaiting the I/O worker; platform DNS/close cancellation is
best-effort and a configured deadline is not a hard real-time guarantee.

Personal API credentials are AES-GCM private ciphertext with provider identity as
authenticated data and a non-exportable Android Keystore wrapping key. New IV on
each write; invalid/missing wrapping material fails closed. App backup is already
disabled. No SDK tools, model shell, enforcer or storage handle is in the prompt.

Do not wire the provider into findings or add INTERNET permission yet. M4 consent,
redaction and durable budgets must precede M5 optional text. No real cloud call/key
is needed for M1 tests; fake-server compatibility is not a live provider claim.
Production endpoint/model must be explicitly configured and schema-capable; API
compatibility is a dialect contract, not a promise every compatible gateway works.

Primary references checked 2026-11-19:
- [OpenAI structured outputs](https://developers.openai.com/api/docs/guides/structured-outputs?api-mode=chat)
- [Anthropic structured outputs](https://platform.claude.com/docs/en/build-with-claude/structured-outputs)
- [Anthropic Messages](https://platform.claude.com/docs/en/api/messages/create)
- [Android Keystore](https://developer.android.com/privacy-and-security/keystore)

## ADR-25: user-guided Settings review and honest re-checks (2026-11-19)

X2 uses the X1 catalog to render one primary recommendation,Not now and Learn
more. Detail-level choice is inline and persisted once,with an explicit Change
control;no setup dialog blocks existing flows. Expert shows technical details.
Posture REVIEW can open guidance only through a user tap and a newly checked
catalog target. The app opens fixed Settings intents only,falls back to general
Settings,and reports unavailable destinations. No setting is changed by the app.

On return,a fresh read evaluates only the relevant posture check. Equal data is
Unchanged,changed data is Changed,unknown/missing/wrong-check data is Could not
verify. Changed does not establish attribution or remediation. Other scan results
remain explicitly older. ViewModel retains the pending guide over rotation;
process death drops the pending guide rather than replaying navigation. Late
reads cannot overwrite a closed/replaced guide. No persisted private inventory.

Automatic guided suggestions claim at most one slot per enum check/status/source
and UTC day. Clock rollback does not create another slot. Not now defers for that
day;hide-suggestion persists until explicit manual Show recommendation(only for
that visit). Manual reopening is user-driven,not a new automatic reminder. Radio
defer keys are per kind/source,so repeated groups cannot multiply nags. Daily
claims commit off the main thread;dismissals use normal private preferences.
No alerts are generated by reminders,and no model or sensor action is enabled.

## ADR-24: catalog recommendations are not execution capabilities (2026-11-18)

X1 implements a bounded subset of ADR-22 as pure data and a separate PolicyEngine
recommendation gate. Do not reinterpret a CatalogRecommendation as ValidatedAction.
No Enforcer,Android intent,model or repository handle is exposed by the catalog.
Only core-derived enum targets are returned. Model-originated selections and all
caller target strings are rejected. Trusted actor/mode/consent context must come
from adapters,not model data. Existing simulation dispatch remains unchanged.

All radio kinds(including UNKNOWN) recommend an explanation. Posture LIVE REVIEW
recommends user-guided Settings with its check ID;UNKNOWN and simulated REVIEW get
explanation only;PASS/OBSERVED get no primary action. Pure mapping does not assert
that opening Settings fixes anything. Guidance execution,rechecks and unavailable
OEM screens are X2 work. Notification eligibility requires LIVE radio plus consent;
SDK permission/channel checks still belong to the existing Android adapter.

Simple is the default and unknown stored levels fall back to it. Careful currently
shares its enabled subset while Tier B is unavailable. Expert additionally permits
an optional manual save-evidence card;existing background persistence is unaffected.
Tier-B domain/app/link entries are UNIMPLEMENTED at every level with Undo required
and1..60s metadata bounds. The original one-hour X0 examples are future design ideas,
not a change to the current60s Policy default. No capability flag can enable these
entries. Sensor channel control is not included as an automatic catalog action.
Known silent-device change is Tier D/FORBIDDEN;unknown IDs fail closed.

Template fields are keys only;no new UI wording,network rule,model request,schema,
dependency or device operation. See status/X1_ACTION_CATALOG_2026-11-18.md.

## ADR-23: thin in-house agent layer; no agent framework (2026-11-18)

Accepted direction (planning card X0; nothing implemented). The protection path
(sensor → rules → findings/alerts → policy → enforcer → audit) is deterministic and
needs no LLM or agent framework. The LLM layer is advisory and built in-house as a
few small pieces on the existing `android/core` ports: M1 cloud provider, M4 router/
redaction/budgets, M5 Explainer-only role, then an M3 local-Qwen benchmark spike.
Multi-role Investigator/Challenger/Planner work waits until the Explainer is verified
on the phone and shown insufficient.

Rejected: OpenClaw (ADR-07: broad tools, third-party skills, not offline on Android),
general agent frameworks (dependency and attack surface while the policy gate is still
required), Codex/Claude Code (development tools, not app runtime). Model calls are
limited to new finding groups with cached per-kind results and a visible daily cloud
budget; templates remain the tested fallback. Revisit if a JVM/Android framework gives
enforceable capability boundaries, works offline and removes more code than it adds.
Details: [ACTIONS_AND_AGENT_PLAN.md](ACTIONS_AND_AGENT_PLAN.md) §4.

## ADR-22: tiered action catalog designed for non-expert users (2026-11-18)

Accepted direction (planning card X0; nothing implemented). Models propose only
catalog action types; `PolicyEngine` alone accepts them (hard rule 2), because
attacker-controlled names/URLs can inject instructions into any model. Tiers:
A automatic and side-effect free (alerts, evidence, explanation, passive ESP32 mode
hints); B one-tap, temporary, with Undo (network blocks; requires N2/N3); C guided
(Android forbids normal apps from doing it, so the app opens the exact screen, gives
1–3 steps and re-checks on return); D never. UI shows one card with one recommended
step, plain words, "Not now" always accepted, at most one guided reminder per finding
per day, and a one-time Simple/Careful/Expert protection level instead of per-action
settings. Model text may rewrite explanations but never chooses the button, action or
target. Device Owner mode is not planned (needs factory reset); owner decision only.
Details: [ACTIONS_AND_AGENT_PLAN.md](ACTIONS_AND_AGENT_PLAN.md) §3.

## ADR-21: DNS scope before full forwarding (2026-11-18)

Accepted direction;no library adoption or runtime implementation in N1. Choose
Android VpnService for ownership/consent and DNS-endpoint-only routes first.
Prefer HevSocks5Tunnel2.20.0 (`75dbc1e9ace6c70d3d1b94df7c283efe1de7effc`)
for an isolated packet-engine spike,subject to reproducible build,linked-license,
TCP/UDP,IPv4/IPv6,resource and lifecycle gates. It still requires a bounded local
DNS-only SOCKS5 adapter. No external VPN/proxy server is selected. Root MIT does
not clear every bundled file;gitlink/license inventory and alternatives are in
[NETWORK_GUARD_PLAN.md](NETWORK_GUARD_PLAN.md).

Avoid a custom TCP/IP stack or adopting a whole firewall app. Outline SDK is the
runner-up with Go/cgo integration costs;Intra/Firestack/NetGuard remain comparison
references. Start N2 with pure rules/state simulation,then validate engine and
consented phone behavior. No new dependency,manifest permission,APK or networking
change was made here. All routing/engine/phone claims remain UNTESTED.

DNS filtering is not exact IP/port/transport enforcement;N3 remains separate and
the existing temporary-block capability stays disabled for this live path.
Private DNS,custom DNS,DoH/DoT,direct IP,caching and another VPN limit coverage.
Use truthful limited/off/degraded states;never infer active protection from a
preference,VPN icon or started native thread. No automatic model/radio/posture rule
updates. Require owned-server evidence before claiming filtering success.

Primary references:[Android VPN](https://developer.android.com/develop/connectivity/vpn),
[routing/family API](https://developer.android.com/reference/android/net/VpnService.Builder),
[Hev release](https://github.com/heiher/hev-socks5-tunnel/releases/tag/2.20.0),
[DNS TCP requirements](https://www.rfc-editor.org/rfc/rfc7766).

## ADR-20: explanation-only findings in the existing workflow store (2026-11-18)

Queue diagnostics distinguish successful saves, duplicates, policy rejection,
admission-cap refusal, overflow, timeout and storage exceptions. Count every finished
attempt so history refresh also follows failures. Counters are process-local,
not reliability measurements or durable receipts. A timeout may follow a commit;
show that ambiguity and never automatically replay the case. Explicit resubmission
still deduplicates through the existing durable case ID.

Radio detail navigation reuses the adapter's epoch/group/source hash; it never
matches by title, timestamp proximity or current-process ID alone. Validate the
bounded case ID and filter to that exact saved case. Absent/malformed links show
an explicit unavailable state, not unrelated history or a new investigation.

Use nullable Observation.destination and explicit NETWORK/RADIO/POSTURE origin;
old stored observations default to NETWORK. Do not fabricate IP destinations for
radio or posture. Network block policy rejects non-NETWORK evidence even if its
kind is forged to ENABLED_RULE_MATCH. The informational policy permits only explain;
it creates no ValidatedAction/device capability. Existing model-driven network
Investigation remains separate until real providers and enforcers are implemented.

FindingInvestigation has only WorkflowStore and PolicyEngine handles. Commit the
static explanation and all audit steps atomically, so process death leaves a complete
case or no case, never a resumable action. Zero model calls. Radio captures the
first accepted trigger in each process-local group; later evidence/quality updates
remain in A5 history, not silently rewritten into immutable workflow evidence.
Posture captures check/status/severity only, excluding app names and details.
Deduplicate by radio epoch/group or posture process epoch/check/status. No history
reload or model output can dispatch a device operation.

The single background queue has 16 waiting slots and a five-second coroutine budget
per case (not a guarantee against a stalled native database call). Admit at most
150 LIVE and 50 SIMULATION cases; examples cannot consume LIVE admission.
Overflow/storage/case-limit
failures remain visible; pending work is process-local and can be lost on abrupt
termination. Workflow audit is append-only, so bound admission rather than delete
authorization history. This prototype requires a future reviewed archival policy
before continuous long-term operation. No dependency, sensor protocol or firmware
change. Optional model providers remain Phase 4 work.

## ADR-19: independent numeric history before investigation integration (2026-11-18)

Persist grouped numeric findings, not raw sensor rows, packets or identifiers.
Core owns a strict versioned 4096-byte codec and storage port; storage owns Room;
app owns a single 64-request background writer. Save failure/overflow is visible;
pending writes can be lost on abrupt termination. Stop flushes for at most five
seconds after USB cleanup. Detection never awaits disk.

Room migration 1 to 2 adds radio_history without destructive fallback. Keep both
exported schemas. Bound history to 500 LIVE and 50 SIMULATION groups; prune seven-day
age on writes/history access. Device wall-clock changes affect age expiry; count
limits remain. No expiry while stopped is promised. A saved group retains numeric
trigger evidence and worst quality, not AP/incident identity. Historical reads and
notification links cannot restore sensor state, replay alerts or authorize actions.
Sudden shutdown before save completion remains a documented loss boundary.

Add only androidx.room:room-testing at existing pinned Room 2.8.4, as an Android
test dependency to validate the exported v1 schema and exact data preservation.
No new runtime dependency or model integration. See Android's migration guidance:
https://developer.android.com/training/data-storage/room/migrating-db-versions
Verification and remaining live-USB limit: status/A5_HISTORY_2026-11-18.md.

ADR-01..06 come from the original planning pack (2026-11-02). ADR-07..12 were added 2026-11-13 when the
ESP32 CyberGuard plan was merged in. Superseded ADRs stay listed with a note; never delete history.

Official references, checked for this planning baseline or earlier in this conversation. Re-check versions and installation instructions at implementation time.

| Topic | Reference |
| --- | --- |
| Codex authentication and billing mode | https://learn.chatgpt.com/docs/auth |
| CLI command reference | https://learn.chatgpt.com/docs/developer-commands |
| CLI installation entry point | https://developers.openai.com/codex/cli |
| Android VPN | https://developer.android.com/develop/connectivity/vpn |
| Android sandbox | https://source.android.com/docs/security/app-sandbox |
| Android USB host | https://developer.android.com/develop/connectivity/usb/host |
| ESP32 USB device | https://docs.espressif.com/projects/esp-idf/en/release-v5.2/esp32s3/api-reference/peripherals/usb_device.html |
| ESP32 secure boot | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/security/secure-boot-v2.html |
| ESP32 flash encryption | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/security/flash-encryption.html |
| llama.cpp Android | https://github.com/ggml-org/llama.cpp/blob/master/docs/android.md |
| LiteRT-LM Android integration | https://developer.android.com/agents/skills/device-ai/litert/litert-lm/skill |

## Decisions (01–06 original)
ADR-01: keep forwarding and current rules independent of inference.
ADR-02: Kotlin state machine on device; optional backend orchestration later.
ADR-03: model proposals must pass deterministic validation.
ADR-04: learning starts as quarantined case memory, not online retraining.
ADR-05: accessory is optional and is not an inline firewall. (Extended by ADR-11: it is also the radio sensor.)
ADR-06: evaluate rules-only, agents, and hardware separately.

## Decisions added 2026-11-13

**ADR-07 — OpenClaw (and similar general agent frameworks) are not in the protection path.**
Context: the idea was inspired by OpenClaw-style agents and ESP32 "claw" projects (MimiClaw, ESP-Claw).
OpenClaw is a general personal agent with broad tool access and third-party skills; 2026 reporting documents
unsolved prompt-injection risk, a large share of vulnerable/malicious ClawHub skills, and CVE-2026-25253.
A security product must not route detection or enforcement through such a stack.
Decision: our agents are explicit Kotlin roles with typed ports, budgets and a deterministic policy gate.
Later (Phase 8) we *may* expose a **read-only** status/explanation interface (MCP server or OpenClaw skill)
for users who already run one. It must never receive enforcement or settings capabilities.
Revisit if: a framework offers enforceable capability boundaries and works fully offline on-device.

**ADR-08 — No HID / input injection.**
The "ESP32 iPhone agent" (Handsy) pattern makes the ESP32 a USB keyboard/mouse so an AI can drive the phone.
That is functionally a BadUSB attack path. This project's ESP32 never enumerates as HID and never sends
input events. Any PR adding USB HID is rejected.

**ADR-09 — Kotlin core is canonical; share it with iOS via Kotlin Multiplatform (to be validated).**
android/core has no Android imports; only `java.net.InetAddress`, `java.security.MessageDigest`,
`java.util.UUID` and the radio decoder?s `java.nio` UTF-8 support need expect/actual replacements. Python tools/host is developer tooling only and mirrors
radio rules for desk testing; parity enforced by protocol/fixtures/expected.json. Validate in task I1.

**ADR-10 — Firmware: Arduino-on-PlatformIO for Phase 1, re-decide before Phase 5.**
Arduino-ESP32 is faster for sensor bring-up and still exposes ESP-IDF APIs. Phase 5 (TinyUSB composite,
secure boot, flash encryption, NVS key storage) may justify moving to pure ESP-IDF; record that decision then.

**ADR-11 — ESP32 has two roles, in order: passive radio sensor (Phase 1–2), trusted companion (Phase 5).**
The radio sensor is the only capability the phone cannot provide itself (monitor-mode Wi-Fi, independent
BLE scanning). Approval/receipts follow once the base system works.

**ADR-12 — Model routing: cloud (opt-in, redacted) → local Qwen (on-device or LAN) → templates.**
All behind `ModelProvider`; all output untrusted and schema-validated; detection never waits on a model.
Protocol v1 `ts` is sender uptime in milliseconds (fixed 2026-11-13; the zip draft allowed seconds or ms).

## Additional references (2026-11-13)
| Topic | Reference |
| --- | --- |
| ESP32-as-iPhone-HID agent (pattern rejected, ADR-08) | https://www.electromaker.io/project/view/let-ai-use-your-iphone-with-a-7-esp32-s3-no-jailbreak |
| MimiClaw (agent on ESP32-S3 calling cloud APIs) | https://github.com/DFRobot/mimiclaw |
| Espressif ESP-Claw | https://www.cnx-software.com/2026/04/23/espressif-systems-esp-claw-framework-builds-local-ai-agents-for-esp32-devices/ |
| OpenClaw security risks | https://www.techradar.com/pro/here-are-the-openclaw-security-risks-you-should-know-about |
| OpenClaw skills audit | https://www.esecurityplanet.com/threats/over-41-of-popular-openclaw-skills-found-to-contain-security-vulnerabilities/ |
| usb-serial-for-android | https://github.com/mik3y/usb-serial-for-android |
| ESP32 Wi-Fi promiscuous mode | https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/api-guides/wifi.html |

## Unresolved before implementation
Exact board/module/USB wiring; phone OS/RAM and host power; forwarding-library license and supported protocols; model/provider and measured latency; cloud retention/data settings; approval semantics; exact accessory cryptographic construction; distribution plan; quantitative performance targets after baseline.

## Terminology
Real time means measured detection/enforcement latency within the tested scope, not instantaneous model reasoning. Learning means retaining verified evidence and evaluating candidate improvements. Private model may mean fully on-phone, self-hosted on your infrastructure, or an external API with account-specific settings; record which one applies.


## ADR-13: bounded v1 receivers and connection-scoped evidence (2026-11-14)

Keep the firmware/schema contract unchanged and accept a bounded subset on host
and Kotlin receivers. Share decoder and rule trace vectors in protocol/ in addition
to existing fixture expectations. Reject duplicate keys, invalid Unicode and
out-of-range values before detector use. Retain at most 2048 SSIDs and 32 APs per
SSID, ignoring new identities at capacity while allowing retained updates; this
bounds memory but can miss new identities and retains stale evidence until reset.
Use one serialized RadioRules instance per connection. Invalid input, sequence
gaps, source changes and uptime rollback reset evidence; duplicate/older sequences
are ignored. Future transports must reset on reconnect. Findings remain data-only.
No TTL, sensor authentication, live transport or enforcement is claimed by A1.


## ADR-14: Android USB adapter isolation and user-controlled lifetime (2026-11-14)

Use usb-serial-for-android 3.9.0 (MIT; notice packaged in APK) for native CDC, with
JitPack restricted to that module. Pin AndroidX core 1.15.0 explicitly for private
compat receiver registration; it was already transitive. Use existing serialization
1.9.0 for structured command JSON. Keep Android and USB dependencies in app.
Filter the verified board's VID/PID 303A:1001, which does not authenticate it.
Start the connectedDevice foreground service only after user USB permission;
never auto-start on boot or request permission from the reconnect worker.
Fail a session on bounded-queue overflow or 15 seconds without valid telemetry;
reset evidence on retry rather than silently bridging missing input. Request fixed
channel only when a supported channel 1..11 is known, otherwise hop. Keep aggregate
connection diagnostics in memory with no raw identifiers; persistence is A5.
Actual power, permission and reconnect acceptance remains UNTESTED.

Sources: https://github.com/mik3y/usb-serial-for-android/tree/v3.9.0 ;
https://github.com/mik3y/usb-serial-for-android/blob/v3.9.0/LICENSE.txt ;
https://developer.android.com/develop/connectivity/usb/host ;
https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device

ADR-14 diagnostic refinement (A2 v4): keep one private atomic phone snapshot,
128 KiB cap, strict bounded reads, off-main writes and explicit stale label; save
on monitoring transitions/periodically/orderly cleanup and user Copy. Do not
restore live status from disk. Project only numeric finding evidence, whitelist
kinds and cap recent entries to 20. This is not the A5 raw/event Room archive.
Batch offline phone checks before one later hardware session to reduce connector
swaps. Firmware counting concerns are documented without a firmware change or
claim that they caused the reported findings. Source review and actual results:
status/A2_BATCHED_PHONE_VALIDATION.md. No new dependencies.

ADR-14 receive refinement (2026-11-15): an idle deadline must compete with channel
receipt via select, not cancel a separately suspended receive and continue the same
connection. A deterministic test shows a selected chunk lost by the old pattern
and preserved by the replacement under an identical delayed dispatch. Service
cancellation still ends the session. This fixes a demonstrated code defect without
claiming it caused all field failures. Experimental idle-clause opt-in is confined
to the small core helper on the existing pinned coroutines version. No dependency
change. See status/A2_RECEIVE_RACE_2026-11-15.md.

## ADR-15: user-triggered read-only posture metadata (2026-11-15)

Keep policy logic in core/posture and SDK reads/Settings navigation in app/posture.
No automatic fixes, app-content reads or posture model calls. Distinguish UNKNOWN
from PASS and OBSERVED from trust; installer attribution, accessibility/admin/CA
presence and permission combinations are review clues, not malware diagnoses.
Use a documented 180-day patch-age review heuristic based on the device date,
without inferring vendor support/available updates. Bound local app metadata and
labels; copied summaries omit app names. No new dependency; java.time remains JVM
code and needs review in the later KMP feasibility task.

Declare QUERY_ALL_PACKAGES for this personal sideloaded security inventory including
non-launcher apps. The existing architecture permits this use. Scoped launcher or
intent queries do not generally provide the needed inventory. Suppress only
QueryAllPackagesPermission on that single declaration with the rationale in the
manifest; do not suppress other lint errors or claim Play approval. Distribution
requires separate current policy/privacy review. No READ_SMS, installation, overlay,
accessibility-service or device-admin permission is requested for safeAgent.
Android limits still mean partial inventory, unknown per-app install/overlay grants,
profile-restricted observations and implementation-specific CA alias coverage.
References and actual validation: status/A4_PHONE_POSTURE_VALIDATION.md.

## ADR-16: additive measured windows before radio threshold tuning (2026-11-16)

Keep v1 envelope/event names and legacy metadata-free replay. Add optional strict
measurement metadata and cumulative heartbeat diagnostics to schema first; require
consistent count/duration/rate arithmetic in Python/Kotlin and host validator.
New firmware emits separate subtype counts and floor-normalized per_s using
overflow-safe arithmetic. Existing thresholds remain, so borderline outcomes may
change appropriately with measured duration. F2 tuning is deferred until baselines.

Pause count collection while emitting/switching/scanning, close/discard partial
windows on mode/scan boundaries, and accept only valid same-channel RX callbacks
in a successfully opened window. This sacrifices explicit observation time rather
than attributing it to the wrong channel/duration. Pauses/discarded windows and
RX/TX/channel errors are bounded numeric diagnostics. Retries are observations,
not unique attacks. No payload retention, transmission command, dependency or
permission added. Legacy/older receivers ignore optional fields and cannot enforce
the new consistency profile; update phone first. RF gaps remain distinct from
transport quality. Software build/tests pass; hardware UNTESTED. Detailed limits,
compatibility and future batched validation: status/F1_MEASUREMENT_2026-11-16.md.

## ADR-17: queued-read experiment with owned native shutdown (2026-11-17)

Test the pinned USB3.9.0 timeout0 queued-request path instead of recurring500ms
bulk reads. Upstream short-timeout risk is a hypothesis for our different workload,
not a field diagnosis. Keep strict validation/detection and label report v7
experimental. Native USB read is not coroutine-cancellable: close before waiting,
use one shared2s caller budget and retain a process lease until read/close finish.
Stalled native workers block replacements; no forced thread termination or success
claim. Ownership stays in app; no new dependency,permission,firmware/schema change.
Fake-transport lifecycle tests and offline phone UI are necessary but do not replace
real USB validation. Details: status/A2_QUEUED_READ_2026-11-17.md.

## ADR-18: bounded observation UI and opt-in alerts before agents (2026-11-17)

Keep numeric projection/templates/grouping in core; Android permissions/notifications
and UI stay in app. Templates include benign alternatives; no claim VPN prevents
deauth or that a same-name AP is necessarily fake. At most50 process-local groups,
keyed by source/kind/channel/connection,with60s quiet boundary. Preserve trigger
count/latest evidence/worst quality. Not incident/AP identity; A5/A6 remain pending.
Alerts default off. Explicit Enable action requests POST_NOTIFICATIONS on13+.
Only new LIVE groups are candidates,globally separated by30s; SIM never alerts.
One outstanding private notification per severity; immutable intents carry process
epoch to reject stale IDs. Permission/channel denial and notification failure do
not stop detection/listing. No protocol/firmware/rule/dependency/model changes.
References: https://developer.android.com/develop/ui/compose/notifications/notification-permission
and https://developer.android.com/develop/ui/views/notifications/channels.
Verification/limits: status/A3_FINDINGS_2026-11-17.md.
