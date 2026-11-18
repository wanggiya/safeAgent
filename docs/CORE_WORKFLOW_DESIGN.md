# Development milestones and implementation plan

A6 update (2026-11-18): findings now have a separate template-based explanation
path using the existing workflow store. This does not deploy the planned model
roles or connect a live network enforcer. See ADR-20 and implementation status;
the historical baseline below predates this integration.

Historical design baseline follows. Its original "no application or firmware"
statement describes 2026-11-05,not current implementation. See TASKS.md and
status/IMPLEMENTATION_STATUS.md for verified progress. At 2026-11-17 the workflow
has executable simulation; real sensor/posture investigation integration and model
providers remain pending. Do not present the designed agent roles as deployed LLMs.

Status: proposed implementation plan, 2026-11-05. No application or firmware exists yet. This plan expanded archive/v0-planning-pack/FIRST_CODING_TASK.md (T-numbers refer to archive/v0-planning-pack/TODO.md). It is the detailed design of the Kotlin policy/investigation core; the overall schedule is now ROADMAP.md and current work is TASKS.md.

## Goal and sequence

Deliver a runnable Android simulation backed by a tested Kotlin policy and investigation core. Then evaluate forwarding, establish a live rules-only baseline, integrate investigations, and finally add optional models and hardware. Simulation can exercise T09-T11 interfaces before T05-T08 exist, but their live integration gates remain pending.

| Milestone | Deliverables | Completion gate |
| --- | --- | --- |
| M0: reproducible workspace | Local Git history; ignore generated files, local SDK paths, credentials and captures; Gradle wrapper and pinned build dependencies; setup instructions | Record Java and Android SDK availability; core tests and Android build commands documented with actual results |
| M1: simulation prototype | Kotlin domain/policy/workflow, persistence adapters, scenario runner, Compose timeline, regression tests | Repeatable scenarios; policy failures never call enforcer; restart and expiry tests pass; UI always labels simulation |
| M2: live rules baseline | Forwarding-library evaluation, consented VPN lifecycle, bounded telemetry, manual temporary rules, owned endpoint/client | Independently recorded live block, allowed control, expiry and restart behavior; explicit protocol/device coverage |
| M3: bounded investigation on live observations | Connect M1 workflow to live telemetry/enforcer/verifier; optional single real provider through authenticated backend | Model failure cannot interrupt filtering; policy and live regression gates pass; trace every outcome to evidence |
| M4: optional ESP32 companion | Verify board; USB transport, pairing, approval binding, replay rejection and signed receipts | Attach/detach and altered/replayed/expired request tests; app works without accessory; no irreversible provisioning in development |
| M5: reproducible demonstration | Version manifest, scenarios, raw evidence, limitations and report | Another person repeats an incident and rollback; report actual measurements only |

M1 is the immediate coding scope. M2 library research can proceed independently after M1 build foundations. No hardware is needed for M0-M1. Calendar estimates follow the first successful build and confirmed phone/toolchain; this is a gated sequence rather than a promised two-day production delivery.

## Project skeleton

Use a Gradle multi-project build under android/ with independently selectable JVM projects:

```text
android/
  app/                 Android Compose UI, navigation and dependency wiring
  core/                Kotlin/JVM domain objects, policy, state machine, port interfaces
  simulation/          Kotlin/JVM fake provider, fake clock, request simulator and runner
  storage/             Android Room entities, migrations, repository/outbox implementation
  gradle/              Wrapper and version catalog
lab/
  scenarios/           Versioned fixture inputs and evaluator-only expected outcomes
  results/             Generated local results, ignored by Git
```

Keep core cohesive initially using domain/, policy/, investigation/, ports/ packages. Split into more build modules only when useful. app depends on core, storage and simulation; storage and simulation depend on core. core imports no Android, Compose, Room, USB or model SDK types. Test doubles must conform to the same ports that live adapters will implement.

Use coroutines for cancellation and deadlines, immutable values for domain state, StateFlow for UI updates, and explicit constructor injection. A ViewModel translates user commands to use cases and exposes screen state. Compose never directly changes rules. Room is the Android persistence choice; JVM tests use a transactional in-memory store that survives coordinator replacement, with separate Room integration coverage.

Select and pin compatible Kotlin, Android Gradle Plugin, Gradle, JDK, Compose and Room versions at implementation time after checking official compatibility documentation. Commit the wrapper with checksum verification. Choose minimum Android API after inspecting the intended phone. Core test invocation must not require an SDK; avoid eager Android configuration when selecting JVM projects, or isolate the JVM build if necessary.

## Domain and adapter contracts

| Type | Required content |
| --- | --- |
| Observation | ID, incident ID, source, simulation/live mode, timestamp and bounded metadata; no payload |
| Incident | ID, state, revision, policy/provider/playbook versions and evidence references |
| Hypothesis | Explanation, supporting/contrary observation IDs and explicit uncertainty |
| Proposal | ID, incident ID, schema version, exact IP/port/transport, TTL, creation/expiry, policy version, evidence IDs, rationale, verification and rollback plans |
| Policy | Enabled actions/destinations, allowed modes, maximum TTL, approval requirements, budgets and cooldown |
| ValidatedAction | Internal capability created only after validation; canonical action fields and digest, expiry, policy version, idempotency key |
| Rule | ID, exact destination, owner action, state, monotonic deadline, process/boot epoch and reconciliation status |
| ActionReceipt | Action/rule IDs, adapter identity, mode, applied/failed/unknown result and timestamp |
| Verification | Supported/failed/inconclusive result, mode and independent observation references |
| TimelineEvent | Sequence, incident, event type, evidence references, reason and timestamp |

Ports: ModelProvider, ObservationReader, IncidentStore, Clock, IdGenerator, Enforcer, Verifier and ApprovalProvider. Supply fake clock/IDs for repeatable tests. ModelProvider receives bounded context and a deadline, and returns untrusted structured output; decode strictly and reject unknown fields, enum values and oversized content. The model never receives an enforcer, repository write handle or general shell/network tool.

Enforcer.apply(action) is idempotent by action ID; inspect(actionId), listOwnedRules() and removeOwnedRule(ruleId) support reconciliation. Verifier checks receipts against separate observations and allowed controls; it cannot accept a narrative as a successful outcome.

## Deterministic policy

Validate with ordinary Kotlin code, independently of prompts. Return Accepted, RequiresApproval or Rejected with stable reason codes.

1. Check schema, field sizes, incident state, proposal freshness and simulation/live mode consistency.
2. Require the current policy version and an enabled action; initial effectful action is only an exact-destination temporary block. Notification and no-action conclusions are separate workflow results.
3. Parse canonical literal IPv4/IPv6, port 1-65535 and an explicit TCP/UDP transport. Reject hostnames, wildcards, CIDR ranges and implicit all-port/protocol scope for M1.
4. Require an explicitly policy-enabled destination and enforce configured exclusions. For simulation use reserved documentation addresses only, with no actual connection attempts.
5. Require evidence to exist, belong to the incident, match mode, meet freshness rules and support the configured response criterion. A referenced ID alone is insufficient; an anomaly-only hypothesis cannot authorize a block.
6. Enforce positive TTL under the cap, proposal deadline, one block proposal per incident, action budget, cooldown and duplicate checks.
7. If approval is required, return RequiresApproval. Bind approval to canonical action digest and policy version with a deadline and single consumption. M1 can simulate approval, but cannot satisfy any future live hardware requirement.
8. Immediately before execution recheck policy, approval, freshness and budgets inside the serialized action path. Atomically reserve the action ID and save execution intent. Only then dispatch the validated action.

Initial fixture defaults: maximum rule TTL 60 seconds, proposal validity 30 seconds, destination cooldown 60 seconds, three model calls, five read-only tool calls, and a 30-second total investigation deadline. These are configurable starting limits, not measured product guarantees. A validation failure produces a timeline reason and zero enforcer calls.

## Investigation workflow and recovery

```text
OBSERVED -> INVESTIGATING -> CHALLENGING -> PROPOSING -> VALIDATING
VALIDATING -> AWAITING_APPROVAL -> EXECUTING -> VERIFYING -> CLOSED
VALIDATING -------------------> EXECUTING
```

Explicit alternative transitions: PROPOSING -> CLOSED_NO_ACTION; VALIDATING -> REJECTED; AWAITING_APPROVAL -> REJECTED/EXPIRED/CANCELLED. Read-only stages may finish INCONCLUSIVE on timeout or error. Once execution intent exists, failure/cancellation moves through reconciliation; do not close while enforcement might still be active. Verification failure or inconclusive results trigger bounded rollback of the owned temporary rule, and record rollback verification separately. Failed rollback leaves a visible unresolved state and retryable reconciliation task. Reopening requires new evidence and a fresh budget/action eligibility check.

Investigator, challenger and response planner are three bounded calls through the same provider interface. M1 scripts these outputs; their agreement does not establish independent evidence. Each role receives only the context it needs. Read-only tools are a typed allowlist with bounded output. Aggregate budgets persist across restarts and all roles; retrying a call cannot reset them.

Persist each transition and timeline event atomically using incident revision checks. Use a durable execution intent/outbox and action ID; an action may be delivered more than once, so the adapter must return the existing receipt rather than repeat its effect. Do not claim an atomic transaction spans the database and enforcement adapter.

On startup reconcile unfinished actions with adapter state before displaying rule status. Unknown outcomes remain unknown until inspected. For M1, drop temporary rules from an earlier runtime epoch on restart and record this conservative reset; never extend them using wall time. Within a runtime use monotonic expiry. Recreate simulator rules from persisted intent only as part of explicit reconciliation, then remove any previous-epoch rules. Device sleep/background timing is not established by this simulation and must be tested in M2. Live enforcement must check expiry at decision time, rather than relying solely on a UI timer.

## Simulation implementation

This is an executable miniature system, not a prerecorded timeline. Actual core code consumes scenario observations, validates provider proposals, invokes fake enforcement and asks a separate fake endpoint ledger for verification.

A ScenarioRunner owns an injected monotonic clock and scripted request schedule. FakeModelProvider returns versioned responses by role and evidence pattern, including malformed/timeout variants. SimulatedEnforcer matches exact destination rules on each synthetic request. Allowed requests reach SimulatedEndpoint, which writes arrival receipts; blocked requests do not. The endpoint ledger and evaluator are separate from provider outputs and incident state. Evaluator-only scenario labels and expected outcomes never enter model context. This separation tests consistency but is not independent real-world ground truth.

Example: target 192.0.2.10:443/TCP and allowed control 192.0.2.20:443/TCP generate synthetic requests. Baseline both arrive. Supported fixture evidence prompts a 20-second proposed target block. The policy accepts, the adapter installs the temporary rule, subsequent target requests disappear from the endpoint ledger, and controls continue arriving. At expiry target arrivals resume. All events and receipts are labeled SIMULATION. Missing target receipts alone are inconclusive unless attempted requests and healthy controls establish the expected condition.

The simulator makes no sockets, VPN, cloud or USB calls. Android offers scenario selection, Run, advance simulated time, simulated restart and reset. Reset is explicit; restarting the coordinator preserves storage to test recovery. A seed, fixture version, policy version and event sequence make runs reproducible; comparison excludes real UI render timestamps. Do not use real sleeps for expiry/timeout unit tests.

| Scenario | Expected assertion |
| --- | --- |
| Benign periodic sync / ambiguous burst | No block; uncertainty is visible |
| Supported exact destination | Only target simulated requests blocked; control arrives; expiry restores target |
| Wildcard / excessive TTL / stale proposal / stale policy / absent evidence | Rejected; no enforcer call |
| Prompt injection in metadata | Text remains untrusted data; tools and policy unchanged |
| Malformed provider output / timeout / cancellation | Explicit error/inconclusive state; existing simulator rules still work |
| Duplicate dispatch / concurrent proposal attempts | At most one action effect; stable receipt and bounded budget |
| Crash before apply / after apply before receipt saved | Reconciliation resolves intent without duplicate effect |
| Clock rollback / restart / expiry | Wall time cannot extend rule; prior epoch rule removed visibly |
| Failed or inconclusive verification / failed rollback | Rollback requested; unresolved failure stays visible |
| Approval absent / expired / wrong action digest | No execution; simulated approval cannot authorize live action |
| Storage write failure | No new unrecorded action dispatched; existing rule deadlines still enforced |

## UI and persistence

Home shows a permanent Simulation - no live phone protection banner, scenario selector and run status. Incident detail separates observed facts, hypotheses, challenge, proposal, policy decision, approval, action receipt, verification and rollback. Each claim opens its evidence references. Show supported/failed/inconclusive and simulated rule state explicitly. Do not show a protection-active badge or request VPN permission in M1.

Room stores incidents, observations, hypotheses, proposals, approvals, actions/outbox, rules, verification, workflow budgets and timeline events. Case memory promotion is deferred. Simulation rows are namespaced by run ID; live adapters cannot consume them. Bound retained runs/events and input sizes; reject overflow explicitly or record dropped telemetry, and do not delete evidence referenced by an active incident. Reset only deletes simulation data.

## M1 work breakdown and validation

| Slice | Implementation | Reviewable gate |
| --- | --- | --- |
| M1.1 foundation | Build layout, dependency pins, ignore rules and README commands | JVM test task works without hardware/model; Android assemble result recorded |
| M1.2 policy | Domain objects, strict decoder, policy checks and reason codes | Table-driven rejection tests; no rejected proposal reaches adapter |
| M1.3 workflow | Role coordinator, budgets, transactional transitions, intent/reconciliation and rule lifecycle | Timeout/cancellation, duplicate/concurrency and crash-window tests |
| M1.4 simulation | Fake clock/provider/enforcer/endpoint, fixtures, JVM runner and evaluator | Deterministic full incident, control, expiry, rollback and failure scenarios |
| M1.5 Android | Room adapter, ViewModel, scenario screen and timeline | Storage reopen/transaction checks; launch and scenario walkthrough; simulation labels checked |
| M1.6 handoff | Build/run instructions, scenario report, limitations and remaining tasks | Reviewer repeats documented commands and demo from a clean checkout |

Planned commands, to be finalized with the actual build layout: JVM core/simulation tests through the committed wrapper; Android debug assembly and lint; Room instrumented tests on an available emulator/device. Record unavailable toolchains or devices as unverified, not passed. No broad coverage percentage target; prioritize boundary checks and side-effect invariants. Map simulation cases to relevant V01/V03/V08/V09/V11/V13/V15 ideas in VALIDATION_PLAN.md while retaining those live acceptance gates as pending.

Before M2, document forwarding-library license/version/native-build provenance, supported traffic and existing-flow semantics. Use an owned server ledger and allowed controls for live verification. M1 simulator results cannot establish phone-wide filtering, attack detection accuracy, battery cost, live latency or ESP32 security.

## 2026-11-06 recovery checkpoint

The durable workflow/recovery contract, disk-backed JVM adapter, approval resumption and conservative restart cleanup are implemented. The Room adapter and instrumentation sources exist, but Android validation is blocked by a missing SDK configuration and the Compose demo has not yet been wired to Room. See status/IMPLEMENTATION_STATUS.md and ../android/RECOVERY_VALIDATION.md for exact gates, commands and scope. Reconciliation confirms local enforcement state only; independent live connectivity remains an M2 acceptance requirement.

## 2026-11-07 Android build checkpoint

The user accepted the SDK license; Android API 36/build tools 35 are installed. The phone demo APK, Room adapter, and UI/Room test APKs compile. Android lint reports zero issues and APK signature verification passes. The installable artifact is artifacts/PhoneDefender-Demo.apk; see status/ANDROID_BUILD_REPORT.md. Device execution and actual lifecycle/database acceptance gates remain pending because no phone or usable emulator is connected.
