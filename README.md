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
