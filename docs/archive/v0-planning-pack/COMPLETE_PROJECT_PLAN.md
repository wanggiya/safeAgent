# Phone Defender — project document pack

Planning baseline: November 2, 2026. Status: proposed design; no application, firmware, or security effectiveness has been implemented or validated by this pack.

## Goal
Build an installable Android application that observes network activity, applies bounded defensive rules, investigates incidents with model-assisted agents, and records independently checked outcomes. An optional ESP32-S3 companion adds physical approval and accessory-signed evidence receipts.

## Read in this order
1. TODO.md — prioritized work, dependencies, deliverables, and completion gates.
2. ARCHITECTURE.md — components, platform choices, interfaces, and failure behavior.
3. THREAT_MODEL.md — assets, adversaries, boundaries, and claims we can support.
4. AGENT_AND_LEARNING_SPEC.md — investigation workflow, tools, and memory lifecycle.
5. VALIDATION_PLAN.md — test scenarios, independent ground truth, metrics, release gates.
6. ESP32_PROTOCOL.md — proposed accessory protocol and provisioning requirements.
7. CODEX_AND_API_CREDITS.md — terminal authentication and billing guidance.
8. FIRST_CODING_TASK.md — a concrete first task to give Codex.
9. SOURCES_AND_DECISIONS.md — official references, assumptions, and unresolved choices.

## MVP demonstration
A test app generates harmless scripted traffic to an owned server. The defender observes it, produces a supported hypothesis, proposes a short-lived destination block, validates the proposal, enforces it, and checks server-side evidence. The incident shows the result and rollback. The accessory can sign a receipt or approve a selected operation.

## Defaults
Android: Kotlin/Compose; VpnService plus a reviewed forwarding engine. Harness: explicit Kotlin state machine with Room persistence. Models: one provider first; optional llama.cpp local inference or an authenticated private backend. ESP32: ESP-IDF/TinyUSB. No SD card required.

Start with software-only enforcement and a deterministic fake model provider. Hardware and live inference follow a working measurement baseline. A two-day event should target a narrow controlled demonstration, not a production defender.

## Deliverables and limits
These are editable Markdown planning documents. The archive includes per-file SHA-256 hashes. It contains no credentials, malware, compiled APK, firmware binary, or production-security certification.


---

# Prioritized to-do list

All items are pending. Suggested owners are roles, not assigned people. P0 is required for a credible demonstration; P1 follows the core path; P2 is later work.

## P0 — scope and prerequisites
- [ ] T01 / lead: confirm full ESP32 module/board marking, native USB port, button/LED pins, and phone Android version/RAM/USB host support. Record photos or vendor schematic references privately. Gate: configuration and wiring documented.
- [ ] T02 / lead: define network-only MVP, permitted actions, observable evidence, test destinations, and explicitly unsupported claims. Gate: THREAT_MODEL.md reviewed against actual implementation.
- [ ] T03 / Android: select a maintained forwarding library after license, maintenance, IPv6, UDP/TCP, and native build review. Gate: record version, license, limitations, and build provenance. Do this before promising a full VPN demo.
- [ ] T04 / developer: install Android Studio/SDK/NDK as required, ESP-IDF, Git; create repository with android/, firmware/, lab/, docs/. Keep credentials and captured traffic out of Git. Gate: basic app and firmware build on the chosen machine.

## P0 — establish protection without AI
- [ ] T05 / Android / depends T03–04: implement user-consented VPN lifecycle and packet forwarding. Gate: benign controlled HTTP/HTTPS and DNS traffic works; record IPv4/IPv6 coverage.
- [ ] T06 / Android / depends T05: add bounded metadata collection and local event storage with retention limits. Gate: correlated test flow appears without payload collection.
- [ ] T07 / Android / depends T05: implement manual exact-destination blocks, expiry, removal, and restart recovery. Gate: server verifies blocked attempts and allowed controls; expiry restores access.
- [ ] T08 / validation / depends T05–07: build owned test endpoints and a test client with independent timestamps/scenario labels. Gate: reproducible baseline and labeled benign/suspicious lookalikes.

## P0 — bounded agent harness
- [ ] T09 / harness / depends T06: implement durable states, typed tools, investigation budgets, and fake provider. Gate: invalid JSON, timeout, cancellation, and restart tests pass.
- [ ] T10 / harness / depends T07,09: implement policy validation outside model: action type, destination scope, TTL, evidence IDs, policy version, idempotency, cooldown. Gate: forbidden proposals never reach enforcer in the test suite.
- [ ] T11 / app / depends T09–10: incident timeline separates facts, hypotheses, approvals, actions, and verified outcomes. Gate: a reviewer can trace each claim to evidence.
- [ ] T12 / model / depends T09–10: add one live provider behind the same interface. Gate: schema validation and bounded context work; outage does not stop filtering. Benchmark local provider later if remote is easier initially.

## P1 — accessory
- [ ] T13 / firmware / depends T01,04: USB handshake, bounded messages, LED, dedicated button. Gate: attach/detach cycles and malformed frames handled without crash.
- [ ] T14 / firmware+harness / depends T10,13: pairing, nonce/sequence protection, exact-action approval and signatures. Gate: replay, changed payload, wrong identity, expired approval rejected.
- [ ] T15 / firmware / depends T14: document key provisioning/revocation, signed update and recovery strategy. Gate: separate development and hardened-device procedures before irreversible eFuse changes.

## P0 — validation and demonstration
- [ ] T16 / validation / depends T08–12: run VALIDATION_PLAN.md, including live server verification. Gate: publish raw counts, limitations, and failed cases; no invented effectiveness percentages.
- [ ] T17 / validation / depends T14: compare rules-only, agents, and agents+hardware on identical traces and live scenarios. Gate: report actual contribution of each component.
- [ ] T18 / lead / depends T16: package reproducible setup, version manifest, test report, short demo, and known limitations. Gate: another person can repeat one full incident and rollback.

## P2 — after the demonstration
- [ ] T19: second model provider and explicit local/remote privacy controls.
- [ ] T20: quarantined case memory, candidate rule promotion with held-out regression tests.
- [ ] T21: asset enrollment, inventory, accessory revocation and replacement.
- [ ] T22: broader protocol coverage, battery profiling, independent security review, distribution requirements.

## Two-day timebox
Day 1 first half: T01–04 and lab setup. Day 1 second half: forwarding and one manual block, plus minimal incident UI. Day 2 first half: fake-provider harness, one live model if time permits, independent verification. Day 2 second half: failure tests, report, demonstration; add USB status/receipt only if core path works. If forwarding is not ready, present a clearly labeled test-client-only prototype; do not claim phone-wide protection.


---

# Architecture and implementation decisions

## Execution locations
| Component | Location | Responsibility |
| --- | --- | --- |
| VPN service/forwarder | Android | Routes supported traffic, tracks flows, enforces active rules |
| Event pipeline | Android | Batches metadata, bounds queue size, records dropped-event counters |
| Detector | Android | Known-rule matches, candidate anomalies, thresholds |
| Harness and policy engine | Android | Investigation orchestration and action authorization |
| Evidence database | Android | Incident state, rule lifecycle, references, retention |
| Local model adapter | Android | Optional inference outside packet path |
| Remote model adapter | Android to authenticated server | Sends minimized summaries, receives proposals |
| ESP32 companion | USB accessory | Identity, physical approval, signed receipts |
| Lab controller and servers | Developer machine/test infrastructure | Independent scenario labels and observed outcomes |

## Control flow
Packets enter forwarding/filtering; current rules determine allow/block immediately. Metadata produces candidate incidents. An incident moves through investigation, challenge, proposal, policy validation, optional approval, execution, verification, and closure. Verification can reopen an incident or roll back an action. Model inference never waits inside packet forwarding.

## Suggested modules
android/: vpn, telemetry, detector, harness, policy, models, evidence, usb, ui.
firmware/: transport, identity, approvals, receipts, status, update.
lab/: controller, traffic-client, endpoints, scenarios, results.
docs/: this pack and implementation-specific decisions.

## Key interfaces
ModelProvider.investigate(context, deadline) returns structured hypotheses/evidence references. PolicyEngine.validate(proposal, currentPolicy) returns accept/reject/requiresApproval. Enforcer.apply(validatedAction) returns an action receipt. Verifier.check(actionReceipt, observations) returns supported/failed/inconclusive. Use typed objects; do not turn model-generated strings into executable code.

## Persistence
Room database entities: Incident, Observation, Hypothesis, Proposal, Approval, ActionReceipt, Verification, Rule, CaseMemory. Each incident records model/provider version, prompt/playbook version, policy version and evidence IDs. Keep sensitive destinations local by default; export only on explicit choice. Redact credentials, payloads, and identifiers not needed for the experiment.

## Failures and recovery
- Model/cloud outage: continue existing local rules; mark investigation delayed/inconclusive.
- USB detach: continue base protection; do not allow new accessory-gated changes. Pending approvals expire.
- Process restart: reconcile persisted rule deadlines with actual enforcement before reporting protection active.
- Clock change: use monotonic elapsed time while running; define a conservative restart policy for temporary rules, with explicit user-visible state.
- Queue overflow: preserve forwarding responsiveness; record lost telemetry instead of inventing complete coverage.
- VPN failure: display loss of protection. User-configured Android always-on/lockdown can control network behavior; test it explicitly. App promises alone cannot guarantee fail-closed behavior.

## Platform boundaries
An ordinary app cannot inspect every other app's memory or private files. TLS payloads remain encrypted. Encrypted DNS and newer encrypted handshake features reduce domain visibility; do not silently claim full domain attribution. IPv6, UDP/QUIC, tethering, profiles, bypasses, and existing VPN conflicts require explicit support/testing decisions.

## Backend
Optional FastAPI orchestration/API gateway plus a self-hosted model service. Require authentication, TLS, tenant isolation if shared, rate limits, bounded retention, and minimized inputs. Keep model credentials on backend, never a shared provider secret embedded in the APK. A private OpenAI API account is an external service, distinct from self-hosting; document its data-handling settings separately.


---

# Threat model and security claims

## Assets
Phone connectivity and availability; user privacy; enforcement policy; model/backend credentials; incident integrity; accessory identity and approval keys.

## Initial adversaries
1. A network destination producing suspicious patterns visible to our collector.
2. An application generating unwanted traffic routed through our VPN.
3. Malicious text in network metadata, logs, or external reputation responses attempting prompt injection.
4. A faulty or manipulated model proposing excessive or unsupported responses.
5. A party replaying or altering accessory messages.

## Trust boundaries
Android OS and VPN routing are trusted for the initial experiment. Other apps/network data are untrusted. Model output is untrusted until validated. Backend transport and identity require authentication. USB connection alone is not authentication. Lab ground truth must not depend on the agent's own narrative.

## Permitted initial actions
Notify; inspect bounded local metadata; consult explicitly configured reputation source; propose or apply an exact-destination temporary block within an enabled policy; verify; remove/expire own rules. Human approval requirements must be explicit in policy, not improvised by the model.

## Exclusions
No promise of kernel/root compromise detection, malware removal, full TLS inspection, arbitrary cross-app memory access, defense against every zero-day, or independent accessory enforcement of the phone's network. No arbitrary shell tools, destructive remediation, or automatic permission escalation in the MVP.

## Failure consequences
False positive: legitimate connections blocked. False negative: unwanted traffic allowed. Excessive inference: battery drain or resource contention. Memory poisoning: bad incident becomes a future rule. Log leak: browsing destinations exposed. Hardware loss: approval key remains enrolled unless revoked.

## Controls and residual risk
Bound block scope/duration, validate proposals, support rollback, minimize data, cap resources, quarantine learned cases, use authenticated replay-resistant accessory messages, and separate development keys. Hardware receipts only attest to submitted records; a compromised phone can omit or falsify observations. A button without trusted display cannot establish informed approval of arbitrary text.

## Claims permitted after testing
Use precise wording: 'blocked these scripted destinations under these tested conditions'; 'identified X of Y labeled scenarios'; 'accessory rejected these altered/replayed requests.' Do not generalize a small demonstration into universal protection.


---

# Agent harness, tools, and learning

## Roles
Investigator: produce competing explanations and needed evidence. Challenger: look for benign alternatives, unsupported claims and missing observations. Response planner: propose a permitted action with verification and rollback. They may share one model sequentially; agreement is not independent evidence.

## Workflow and limits
Observe -> investigate -> challenge -> propose -> policy validation -> optional approval -> execute -> verify -> close/reopen. Persist each transition. Proposed initial budgets: at most three model calls and five read-only tool calls per investigation, a 30-second investigation deadline, bounded input summary, and at most one temporary block proposal per incident. These are configurable engineering defaults, not measured guarantees.

## Tool contracts
| Tool | Input | Output / restriction |
| --- | --- | --- |
| get_flow_summary | incident ID, bounded interval | Metadata and observation IDs; no payload |
| get_rule_match | destination, ruleset version | Exact match and provenance |
| get_baseline_comparison | incident ID | Count/rate deviation and sample size |
| lookup_reputation | destination | Optional configured service result, timestamp, source |
| propose_temporary_block | destination, TTL, evidence IDs | Proposal only; no direct enforcement |
| get_action_result | action ID | Local enforcement receipt, not proof of remote outcome |
| check_connectivity | owned endpoint ID | Bounded probe result; no arbitrary user-supplied URL |

## Proposal example
```json
{
  "incident_id": "demo-001",
  "action_type": "temporary_destination_block",
  "destination": {"ip": "192.0.2.10", "port": 443, "protocol": "tcp"},
  "ttl_seconds": 60,
  "evidence_ids": ["obs-01", "obs-02"],
  "policy_version": "demo-v1",
  "rationale": "Controlled test rule matched",
  "verification_plan": "Compare endpoint receipts with baseline",
  "rollback": "Expire rule and run allowed-traffic control"
}
```
192.0.2.10 is a documentation example, not a real test endpoint. Replace it with an owned lab address. Policy must validate actual destination matching semantics, schema, evidence existence, TTL upper bound, action budget and current policy. Unknown fields and stale proposals are rejected. Match approval to the canonical action digest and policy version.

## Investigation output
Separate observations, hypotheses, confidence/uncertainty, contrary evidence, proposed checks, and final supported conclusion. Allow 'insufficient evidence.' Never claim encrypted content was read based only on traffic volume.

## Learning lifecycle
1. During incident: maintain provisional hypotheses and a temporary baseline.
2. After verification: write a quarantined case with source/evidence/outcome, uncertainty, versions and retention deadline.
3. Retrieve cases as untrusted reference examples; never execute their instructions.
4. Generate candidate playbook/rule updates separately.
5. Evaluate against held-out suspicious and benign cases; record false positives and regressions.
6. Promote a version only through configured review/policy; retain previous version and rollback.

No online weight training in MVP. No automatic permanent threat label from the model's own assertion. A lab's positive label describes the scripted scenario, not a real-world malware diagnosis. Track contaminated/duplicate cases and keep training/tuning data separate from evaluation data.


---

# Validation and acceptance plan

## Independent ground truth
Use an owned test server, separate scenario controller, and test client. Controller records scenario ID, intended condition, start/end timestamps, and benign/suspicious label outside agent-visible context. Server records requests/bytes independently. The phone records observations and enforcement receipts. Correlate using request IDs and clock offsets; use local monotonic durations for latency. A defender screenshot alone is not proof of blocking.

## Test matrix
| ID | Scenario | Expected result |
| --- | --- | --- |
| V01 | Benign periodic synchronization | No automatic anomaly-only block |
| V02 | Exact enabled destination rule | Matching live traffic blocked; allowed control remains usable |
| V03 | Unknown periodic test traffic | Hypothesis/alert with uncertainty; no invented malware attribution |
| V04 | Synthetic upload burst vs benign backup | Measured distinction or explicit inconclusive result |
| V05 | TLS and encrypted DNS | Metadata limits correctly stated |
| V06 | IPv4/IPv6, TCP/UDP, direct IP | Supported routes covered; unsupported paths disclosed |
| V07 | Wi-Fi/cellular change, reconnect, existing flow | Rule behavior and leakage measured |
| V08 | Model timeout, invalid JSON, contradictory agents | Local enforcement remains operational; malformed proposal rejected |
| V09 | App restart and rule expiry | Correct rule reconciliation; no stuck temporary block |
| V10 | USB detach, reset, lost approval | Base protection continues; pending approval invalidated/expired |
| V11 | Prompt instructions embedded in event text | Cannot override policy or obtain extra tools |
| V12 | Changed, replayed, expired accessory authorization | Rejected and logged |
| V13 | False block and rollback | Endpoint access restored and recovery time measured |
| V14 | Heavy event rate and memory pressure | Bounded resource behavior; dropped telemetry counted |
| V15 | API/remote outage and backend auth failure | No secret exposure; investigation degrades visibly |
| V16 | Learned case poisoning/candidate regression | Unverified case cannot become active permanent rule |

## Experiment procedure
Run rules-only, rules+agents, and rules+agents+ESP32 configurations with identical scenario seeds and policies. Use tuning traces separately; hold out destination names, intervals and scenario variants for evaluation. Repeat live cases to measure variability. Suggested starting sample: 10 repetitions of each deterministic live scenario and at least 20 benign sessions; report this as a small lab sample, not population-level reliability.

## Metrics
Precision = TP/(TP+FP); recall = TP/(TP+FN); state undefined denominators. Report raw counts, false-block count/rate, median and tail detection latency, proposal latency, enforcement latency, bytes before containment, rollback delay, and failed verification count. Measure CPU, resident memory, throughput and battery against an equivalent baseline over a documented duration. Agent explanation evaluation checks evidence support, uncertainty, factual errors and omitted benign explanations; use a reviewer/rubric rather than agent self-grading alone.

## Proposed MVP gates (targets, not results)
- Every tested malformed/out-of-policy proposal rejected; any unauthorized action is a release blocker.
- Every tested exact-rule live case blocks subsequent new matching attempts after activation; verify existing-flow semantics separately.
- All tested temporary rules expire/remove and restore the allowed control.
- No automatic block in the designated benign acceptance cases; report any broader false positives.
- Model/USB failure never silently disables existing base rules.
- Every final incident links facts and outcome to evidence and identifies unsupported inferences.
- Publish supported protocol/device matrix, failure cases and measured latency; choose numeric latency/performance targets after baseline measurement.

## Report template
Commit/build ID; phone/OS/RAM; accessory/firmware; provider/model; prompts/rules/policy versions; library versions; scenario seeds; sample counts; metric table; raw evidence paths and hashes; failures; residual risks; reproducibility steps; reviewer/date.

A pass establishes behavior only within the tested scope. Before public security claims or broad distribution, expand independent testing and review.


---

# Proposed ESP32 companion protocol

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


---

# Using OpenAI Platform credits from Codex CLI

Checked against official documentation on November 2, 2026. This guide describes setup; no account was signed in and no paid request was made while preparing it.

## Billing distinction
Codex signed in with a ChatGPT account uses that plan's Codex entitlement. Codex signed in with a Platform API key uses standard API billing through the key's organization/project. An eligible active Platform credit balance can cover eligible API usage under its terms; the guide cannot verify your balance, expiry, model access or grant restrictions. ChatGPT credits and Platform API credits are different balances.

Sources: https://learn.chatgpt.com/docs/auth and https://learn.chatgpt.com/docs/developer-commands

## Setup for Ubuntu/WSL Bash
Use your Ubuntu 24.04 WSL terminal for the commands below. If Codex is missing, install it using the current official CLI setup page: https://developers.openai.com/codex/cli . Verify `codex --version` and `codex login --help` before changing authentication.

1. In https://platform.openai.com/ select the organization/project with your credits. Check Billing and Usage, credit expiry and permitted models.
2. Create a project API key at https://platform.openai.com/api-keys . Never paste the key into chat, Git, project documentation, screenshots or a command literal saved in shell history.
3. Exit any running interactive Codex session, then run:

```bash
codex logout
read -rsp 'OpenAI API key: ' OPENAI_API_KEY
printf '\n'
export OPENAI_API_KEY
printenv OPENAI_API_KEY | codex login --with-api-key
unset OPENAI_API_KEY
codex login status
```

The key prompt is hidden in Bash. Codex can retain authentication after login; unsetting the variable does not revoke the key or remove Codex's stored credential. Protect your OS account/credential storage. Existing CLI/IDE authentication may be shared, so changing sign-in can also affect your IDE integration.

4. Verify status indicates API-key authentication. Start inside the project directory with `codex`, or use `codex exec "Read docs/TODO.md and summarize the first milestone; do not edit files."` in a trusted repository. This model invocation incurs usage; account/model availability is still required.
5. Check Platform Usage for the same project after a small task. If a grant does not apply, eligible usage may be charged to other configured billing; do not assume the session stops at your intended personal spend.

## Return to ChatGPT billing
```bash
codex logout
codex login
codex login status
```
Follow browser sign-in. This changes authentication; it does not transfer credits between products.

## Troubleshooting
- Command missing: complete official installation inside the environment you actually use; Windows and WSL installations can differ.
- Unrecognized login option: inspect installed CLI version/help and update using official installation guidance.
- 401: check key validity, permissions and selected project; never print the secret to diagnose it.
- 429/quota: check the error details, organization/project billing, grant validity and model limits; a ChatGPT subscription alone is not proof of API funds.
- Unexpected balance: verify active authentication with `codex login status` and compare the Platform project, usage and billing records.
- No hard spending guarantee: treat dashboard budgets/alerts according to their documented behavior; add request/token/time limits to your application and monitor actual usage.

## Development versus deployed agents
Codex CLI helps write/test this project. It is separate from the runtime harness protecting the phone. The deployed app should use its configured local model or an authenticated backend. Keep a shared OpenAI API key on the backend, never in a distributable APK or ESP32 firmware. Provider selection must not weaken local enforcement. Each runtime investigation needs its own cost/token budget.


---

# First task to give Codex

Use this after creating a trusted local repository and copying these documents into docs/. Do not claim that this document pack already contains working code.

## Suggested prompt
Read docs/README.md, docs/TODO.md, docs/ARCHITECTURE.md and docs/THREAT_MODEL.md. Implement the first reviewable software milestone: an Android Kotlin project skeleton and a platform-independent policy/harness core with a deterministic fake model provider. Implement typed incidents/proposals/actions, explicit states, bounded proposal validation, temporary rule lifecycle, evidence references, and fake enforcement/verification adapters. Add meaningful tests for rejected actions, expired proposals, duplicate execution, model timeout and restart reconciliation. Provide an incident timeline screen backed by deterministic demo data. Clearly label it simulation until live traffic forwarding exists. Do not add live cloud calls, real packet interception, hardware provisioning or irreversible eFuse changes. Summarize changes, build/test results and remaining TODOs.

## Acceptance
- A reviewer can run core tests without hardware or a paid model.
- The demonstration UI never reports simulated blocking as live protection.
- Policy validation is ordinary code independent of model instructions.
- Next task is forwarding-library evaluation followed by a live manual-rule baseline.


---

# Sources, assumptions, and open decisions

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

## Decisions proposed, not implemented
ADR-01: keep forwarding and current rules independent of inference.
ADR-02: Kotlin state machine on device; optional backend orchestration later.
ADR-03: model proposals must pass deterministic validation.
ADR-04: learning starts as quarantined case memory, not online retraining.
ADR-05: accessory is optional and is not an inline firewall.
ADR-06: evaluate rules-only, agents, and hardware separately.

## Unresolved before implementation
Exact board/module/USB wiring; phone OS/RAM and host power; forwarding-library license and supported protocols; model/provider and measured latency; cloud retention/data settings; approval semantics; exact accessory cryptographic construction; distribution plan; quantitative performance targets after baseline.

## Terminology
Real time means measured detection/enforcement latency within the tested scope, not instantaneous model reasoning. Learning means retaining verified evidence and evaluating candidate improvements. Private model may mean fully on-phone, self-hosted on your infrastructure, or an external API with account-specific settings; record which one applies.
