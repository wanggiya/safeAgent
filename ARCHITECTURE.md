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
