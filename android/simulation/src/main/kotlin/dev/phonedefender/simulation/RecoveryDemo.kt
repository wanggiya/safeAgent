package dev.phonedefender.simulation

import dev.phonedefender.core.*
import java.nio.file.Files

suspend fun runRecoveryDemo() {
    val path = Files.createTempDirectory("phone-defender-recovery-").resolve("workflow.json")
    val clock = FakeClock()
    val enforcer = SimulatedEnforcer(clock)
    val endpoint = SimulatedEndpoint(clock)
    val client = SimulatedClient(enforcer, endpoint)
    val context = InvestigationContext("recovery-demo", listOf(Observation("obs", "recovery-demo",
        Mode.SIMULATION, clock.nowMillis(), Demo.target, EvidenceKind.ENABLED_RULE_MATCH, "Fixture rule")), "v1")
    val proposal = Proposal("recovery-action", context.incidentId, destination = Demo.target,
        ttlSeconds = 20, createdAtMillis = clock.nowMillis(), expiresAtMillis = clock.nowMillis() + 30_000,
        policyVersion = "v1", evidenceIds = listOf("obs"), rationale = "Controlled recovery demo")
    val policy = Policy("v1", Mode.SIMULATION, setOf(Demo.target))
    val verifier = EndpointVerifier(client, endpoint, Demo.target, Demo.control)
    val first = Investigation(clock, PolicyEngine(), FakeModelProvider(proposal), enforcer, verifier,
        store = FileWorkflowStore(path), epoch = "before-restart").run(context, policy)
    check(first.verification?.outcome == Outcome.SUPPORTED)
    check(!enforcer.allows(Demo.target))
    val reopened = FileWorkflowStore(path)
    val report = RecoveryCoordinator(reopened, enforcer, clock, "after-restart").reconcile()
    check(report == RecoveryReport(1, 0))
    check(enforcer.allows(Demo.target))
    val retry = Investigation(clock, PolicyEngine(), FakeModelProvider(proposal), enforcer, verifier,
        store = reopened, epoch = "after-restart").run(context, policy)
    check(retry.state == IncidentState.REJECTED)
    check(enforcer.applyCount == 1)
    println("Reopened store: " + path)
    println("Restart recovery: " + report)
    println("Target restored after restart: " + enforcer.allows(Demo.target))
    println("Duplicate execution rejected: " + (retry.state == IncidentState.REJECTED))
    println("Total apply effects: " + enforcer.applyCount)
    println("SIMULATION: coordinator/store reopened; enforcer ledger retained in memory, no live VPN")
}
