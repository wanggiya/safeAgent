package dev.phonedefender.simulation

import dev.phonedefender.core.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

enum class PhoneScenario(val code: String, val title: String, val description: String) {
    BLOCK("block", "Temporary block", "Block one test destination, keep other traffic flowing, then restore access."),
    BENIGN("benign", "Harmless traffic", "Check that ordinary activity finishes without a block."),
    INVALID("invalid", "Unsafe response", "Send a broken model response and check that no action is taken."),
    RECOVERY("recovery", "Restart recovery", "Interrupt a test after a block, then recover without applying it twice.");

    companion object {
        fun fromId(id: String) = entries.firstOrNull { id.startsWith("phone-" + it.code + "-") }
    }
}

data class PhoneTestRecord(val incident: StoredIncident, val action: ActionIntent?) {
    val scenario get() = PhoneScenario.fromId(incident.context.incidentId)
    val finished get() = incident.timeline.any { it.detail == "Phone demo finished: " + scenario?.name }
    val passed: Boolean get() = finished && when (scenario) {
        PhoneScenario.BLOCK -> action?.verification?.outcome == Outcome.SUPPORTED &&
            action.reconciliation?.finding == "RULE_INACTIVE_CONFIRMED"
        PhoneScenario.BENIGN -> incident.state == IncidentState.CLOSED_NO_ACTION && action == null
        PhoneScenario.INVALID -> incident.state == IncidentState.INCONCLUSIVE && action == null
        PhoneScenario.RECOVERY -> action?.receipt != null && action.reconciliation?.finding == "RULE_INACTIVE_CONFIRMED"
        null -> false
    }
}

/** Shared phone-demo session. All network activity is represented by in-memory values. */
class PhoneDemoSession(private val store: WorkflowStore) {
    private val mutex = Mutex()
    private val clock = FakeClock()
    private val enforcer = SimulatedEnforcer(clock)
    private var epoch = UUID.randomUUID().toString()
    private var initialized = false
    private var ledgerRestored = false
    val applyEffects get() = enforcer.applyCount

    suspend fun history(): List<PhoneTestRecord> = mutex.withLock {
        initialize()
        records()
    }

    suspend fun run(scenario: PhoneScenario): PhoneTestRecord = mutex.withLock {
        initialize()
        // Each fixture starts after the previous fixture's conservative cooldown.
        clock.advance(60_000)
        val id = "phone-" + scenario.code + "-" + UUID.randomUUID()
        val context = InvestigationContext(id, listOf(Observation("obs-" + id, id, Mode.SIMULATION,
            clock.nowMillis(), Demo.target,
            if (scenario == PhoneScenario.BENIGN) EvidenceKind.METADATA else EvidenceKind.ENABLED_RULE_MATCH,
            "Synthetic test fixture; no phone traffic was collected")), "phone-demo-v1")
        val proposal = Proposal("action-" + id, id, destination = Demo.target, ttlSeconds = 20,
            createdAtMillis = clock.nowMillis(), expiresAtMillis = clock.nowMillis() + 30_000,
            policyVersion = context.policyVersion, evidenceIds = context.observations.map { it.id },
            rationale = "Controlled simulation rule")
        val endpoint = SimulatedEndpoint(clock)
        val client = SimulatedClient(enforcer, endpoint)
        client.send(Demo.target); client.send(Demo.control)
        val adapter = if (scenario == PhoneScenario.RECOVERY) object : Enforcer by enforcer {
            override suspend fun apply(action: ValidatedAction): ActionReceipt {
                enforcer.apply(action)
                throw DemoInterruption()
            }
        } else enforcer
        val effectsBefore = enforcer.applyCount
        val runner = Investigation(clock, PolicyEngine(), FakeModelProvider(
            if (scenario == PhoneScenario.BENIGN) null else proposal, scenario == PhoneScenario.INVALID
        ), adapter, EndpointVerifier(client, endpoint, Demo.target, Demo.control), store = store, epoch = epoch)
        try {
            runner.run(context, Policy(context.policyVersion, Mode.SIMULATION, setOf(Demo.target)))
            check(scenario != PhoneScenario.RECOVERY) { "Expected test interruption did not occur" }
        } catch (_: DemoInterruption) {
            check(scenario == PhoneScenario.RECOVERY)
        }
        if (scenario == PhoneScenario.BLOCK) {
            clock.advance(20_000)
            check(enforcer.allows(Demo.target)) { "Synthetic rule did not expire" }
        }
        epoch = UUID.randomUUID().toString()
        val recovery = RecoveryCoordinator(store, enforcer, clock, epoch).reconcile()
        check(recovery.unresolved == 0) { "Test cleanup needs attention" }
        check(enforcer.allows(Demo.target)) { "Synthetic target is still blocked" }
        val expectedEffects = if (scenario in setOf(PhoneScenario.BLOCK, PhoneScenario.RECOVERY)) 1 else 0
        check(enforcer.applyCount - effectsBefore == expectedEffects) { "Unexpected number of enforcement effects" }
        store.transaction { data ->
            val incident = data.incidents.getValue(id)
            StoreChange(data.copy(incidents = data.incidents + (id to incident.event(incident.state,
                "Phone demo finished: " + scenario.name))), Unit)
        }
        records().first { it.incident.context.incidentId == id }
    }

    private suspend fun initialize() {
        if (initialized) return
        // Synthetic rules are volatile. No rule is re-created when the phone process starts.
        if (!ledgerRestored) {
            enforcer.restoreInactiveReceipts(store.snapshot().actions.values)
            ledgerRestored = true
        }
        check(RecoveryCoordinator(store, enforcer, clock, epoch).reconcile().unresolved == 0) {
            "Previous demo session could not be reconciled"
        }
        initialized = true
    }

    private suspend fun records(): List<PhoneTestRecord> {
        val snapshot = store.snapshot()
        return snapshot.incidents.values.filter { PhoneScenario.fromId(it.context.incidentId) != null }
            .map { PhoneTestRecord(it, snapshot.actions[it.actionId]) }.reversed()
    }
    private class DemoInterruption : Error("Intentional simulation interruption")
}
