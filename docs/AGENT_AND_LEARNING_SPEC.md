# Agent harness, tools, and learning

A6 implementation (2026-11-18): radio/posture evidence now reaches an explanation-only
workflow with offline templates and saved audit steps. No Investigator/Challenger/
Planner LLM provider is deployed. Template audit stages are deterministic, not model
reasoning or independent corroboration. See ADR-20 and current implementation status.

2026-11-18 plan (ADR-22/23): build the Explainer role first (M5); Investigator/Challenger/
Planner below are deferred until the Explainer is verified and shown insufficient. Action
types come from the tiered catalog in ACTIONS_AND_AGENT_PLAN.md §3.

## Roles
Full agent roster (detectors, LLM roles, policy gate, approval companion): ARCHITECTURE.md §4. This section covers the LLM investigation roles.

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
