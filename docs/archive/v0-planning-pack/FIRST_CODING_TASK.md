# First task to give Codex

Use this after creating a trusted local repository and copying these documents into docs/. Do not claim that this document pack already contains working code.

## Suggested prompt
Read docs/README.md, docs/TODO.md, docs/ARCHITECTURE.md and docs/THREAT_MODEL.md. Implement the first reviewable software milestone: an Android Kotlin project skeleton and a platform-independent policy/harness core with a deterministic fake model provider. Implement typed incidents/proposals/actions, explicit states, bounded proposal validation, temporary rule lifecycle, evidence references, and fake enforcement/verification adapters. Add meaningful tests for rejected actions, expired proposals, duplicate execution, model timeout and restart reconciliation. Provide an incident timeline screen backed by deterministic demo data. Clearly label it simulation until live traffic forwarding exists. Do not add live cloud calls, real packet interception, hardware provisioning or irreversible eFuse changes. Summarize changes, build/test results and remaining TODOs.

## Acceptance
- A reviewer can run core tests without hardware or a paid model.
- The demonstration UI never reports simulated blocking as live protection.
- Policy validation is ordinary code independent of model instructions.
- Next task is forwarding-library evaluation followed by a live manual-rule baseline.
