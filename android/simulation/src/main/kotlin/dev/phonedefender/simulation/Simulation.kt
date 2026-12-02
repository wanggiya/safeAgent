package dev.phonedefender.simulation

import dev.phonedefender.core.*

class FakeClock : Clock {
    private var time = 1_000L
    override fun nowMillis() = time
    fun advance(millis: Long) { require(millis >= 0); time += millis }
}
data class Arrival(val id: String, val destination: Destination, val atMillis: Long)
class SimulatedEndpoint(private val clock: Clock) {
    private val records = mutableListOf<Arrival>()
    val arrivals: List<Arrival> get() = records.toList()
    fun receive(destination: Destination) {
        records += Arrival("arrival-" + (records.size + 1), destination, clock.nowMillis())
    }
}
class SimulatedEnforcer(private val clock: Clock) : Enforcer {
    private data class Rule(val destination: Destination, val expires: Long)
    private val rules = mutableMapOf<String, Rule>()
    private val receipts = mutableMapOf<String, ActionReceipt>()
    private val digests = mutableMapOf<String, String>()
    var applyCount: Int = 0
        private set
    override suspend fun apply(action: ValidatedAction): ActionReceipt {
        require(action.mode == Mode.SIMULATION)
        require(digests[action.proposal.id] == null || digests[action.proposal.id] == action.digest) {
            "Action ID reused with changed payload"
        }
        return receipts.getOrPut(action.proposal.id) {
            require(clock.nowMillis() < action.proposal.expiresAtMillis) { "Expired action" }
            applyCount++
            digests[action.proposal.id] = action.digest
            val id = "rule-" + action.proposal.id
            rules[id] = Rule(action.proposal.destination, clock.nowMillis() + action.proposal.ttlSeconds * 1000L)
            ActionReceipt(action.proposal.id, id, Mode.SIMULATION)
        }
    }
    override suspend fun removeOwnedRule(ruleId: String) { rules.remove(ruleId) }
    /** Phone demo only: process death destroys all synthetic rules; restore inactive receipt history. */
    fun restoreInactiveReceipts(actions: Collection<ActionIntent>) {
        require(rules.isEmpty() && receipts.isEmpty())
        actions.filter { it.mode == Mode.SIMULATION }.forEach { intent ->
            intent.receipt?.let { receipt ->
                receipts[receipt.actionId] = receipt
                digests[receipt.actionId] = intent.digest
            }
        }
    }
    override suspend fun inspect(actionId: String): EnforcementStatus {
        rules.entries.removeAll { it.value.expires <= clock.nowMillis() }
        val receipt = receipts[actionId] ?: return EnforcementStatus.NotApplied
        return EnforcementStatus.Applied(receipt, digests.getValue(actionId), receipt.ruleId in rules)
    }
    fun allows(destination: Destination): Boolean {
        rules.entries.removeAll { it.value.expires <= clock.nowMillis() }
        val canonical = destination.canonical() ?: return false
        return rules.values.none { it.destination == canonical }
    }
}
data class Attempt(val id: String, val destination: Destination, val delivered: Boolean)
/** Requests are in-memory values. This adapter never opens a network socket. */
class SimulatedClient(
    private val enforcer: SimulatedEnforcer,
    private val endpoint: SimulatedEndpoint
) {
    private val records = mutableListOf<Attempt>()
    val attempts: List<Attempt> get() = records.toList()
    fun send(destination: Destination) {
        val delivered = enforcer.allows(destination)
        records += Attempt("attempt-" + (records.size + 1), destination, delivered)
        if (delivered) endpoint.receive(destination)
    }
}
class EndpointVerifier(
    private val client: SimulatedClient,
    private val endpoint: SimulatedEndpoint,
    private val target: Destination,
    private val control: Destination
) : Verifier {
    override suspend fun check(receipt: ActionReceipt): Verification {
        val start = endpoint.arrivals.size
        client.send(target)
        client.send(control)
        val arrivals = endpoint.arrivals.drop(start)
        val outcome = when {
            arrivals.any { it.destination == target } -> Outcome.FAILED
            arrivals.none { it.destination == control } -> Outcome.INCONCLUSIVE
            else -> Outcome.SUPPORTED
        }
        return Verification(outcome, Mode.SIMULATION,
            client.attempts.takeLast(2).map { it.id } + arrivals.map { it.id })
    }
}
class FakeModelProvider(
    private val proposal: Proposal?,
    private val malformed: Boolean = false
) : ModelProvider {
    override suspend fun respond(role: Role, context: InvestigationContext): String = when (role) {
        Role.EXPLAINER -> "{\"explanation\":\"Simulation template; no security verdict.\"}"
        Role.INVESTIGATOR -> "Fixture evidence matches an enabled test rule; no malware claim."
        Role.CHALLENGER -> "Periodic traffic can be benign. Require the enabled rule evidence."
        Role.PLANNER -> if (malformed) "{invalid}" else proposal?.let(ProposalDecoder::encode) ?: ""
    }
}
data class DemoReport(
    val result: InvestigationResult,
    val restoredAfterExpiry: Boolean,
    val baselineArrivals: Int,
    val arrivals: List<Arrival>,
    val attempts: List<Attempt>
)
object Demo {
    val target = Destination("192.0.2.10", 443, Transport.TCP)
    val control = Destination("192.0.2.20", 443, Transport.TCP)

    suspend fun run(benign: Boolean = false, malformed: Boolean = false): DemoReport {
        val clock = FakeClock()
        val endpoint = SimulatedEndpoint(clock)
        val enforcer = SimulatedEnforcer(clock)
        val client = SimulatedClient(enforcer, endpoint)
        client.send(target); client.send(control)
        val baseline = endpoint.arrivals.size
        val observations = listOf(Observation(
            "obs-1", "demo-1", Mode.SIMULATION, clock.nowMillis(), target,
            if (benign) EvidenceKind.METADATA else EvidenceKind.ENABLED_RULE_MATCH,
            "Synthetic fixture metadata"
        ))
        val proposal = Proposal(
            "proposal-1", "demo-1", destination = target, ttlSeconds = 20,
            createdAtMillis = clock.nowMillis(), expiresAtMillis = clock.nowMillis() + 30_000,
            policyVersion = "demo-v1", evidenceIds = listOf("obs-1"), rationale = "Controlled enabled rule"
        )
        val runner = Investigation(
            clock, PolicyEngine(), FakeModelProvider(if (benign) null else proposal, malformed),
            enforcer, EndpointVerifier(client, endpoint, target, control)
        )
        val result = runner.run(
            InvestigationContext("demo-1", observations, "demo-v1"),
            Policy("demo-v1", Mode.SIMULATION, setOf(target))
        )
        clock.advance(20_000)
        val before = endpoint.arrivals.size
        client.send(target)
        return DemoReport(result, endpoint.arrivals.size == before + 1, baseline, endpoint.arrivals, client.attempts)
    }
}
