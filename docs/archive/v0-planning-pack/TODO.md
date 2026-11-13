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
