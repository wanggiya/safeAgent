package dev.phonedefender.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

data class InvestigationResult(
    val state: IncidentState,
    val timeline: List<TimelineEvent>,
    val receipt: ActionReceipt? = null,
    val verification: Verification? = null
)

/**
 * First in-memory workflow slice. Serializes runs and budgets per coordinator.
 * Durable outbox, restart reconciliation and approval resumption are the next slice.
 */
class Investigation(
    private val clock: Clock,
    private val policyEngine: PolicyEngine,
    private val provider: ModelProvider,
    private val enforcer: Enforcer,
    private val verifier: Verifier,
    private val deadlineMillis: Long = 30_000
) {
    private val mutex = Mutex()
    private val consumedIncidents = mutableSetOf<String>()
    private val executedProposals = mutableSetOf<String>()
    private val cooldowns = mutableMapOf<Destination, Long>()

    suspend fun run(context: InvestigationContext, policy: Policy): InvestigationResult = mutex.withLock {
        val events = mutableListOf<TimelineEvent>()
        fun event(state: IncidentState, detail: String) {
            events += TimelineEvent(events.size + 1, state, detail)
        }
        fun finish(state: IncidentState, detail: String): InvestigationResult {
            event(state, detail)
            return InvestigationResult(state, events.toList())
        }
        event(IncidentState.OBSERVED, "Mode: " + policy.mode)
        if (!consumedIncidents.add(context.incidentId))
            return@withLock finish(IncidentState.REJECTED, "Incident budget already consumed")
        if (context.observations.size > 100 || context.observations.any { it.detail.length > 2048 })
            return@withLock finish(IncidentState.REJECTED, "Context exceeds budget")
        var receipt: ActionReceipt? = null
        try {
            withTimeout(deadlineMillis) {
                event(IncidentState.INVESTIGATING, "Investigator")
                val hypothesis = provider.respond(Role.INVESTIGATOR, context)
                require(hypothesis.length <= 16_384) { "Oversized hypothesis" }
                event(IncidentState.CHALLENGING, "Hypothesis is unverified: $hypothesis")
                val challenge = provider.respond(Role.CHALLENGER, context.copy(hypothesis = hypothesis))
                require(challenge.length <= 16_384) { "Oversized challenge" }
                event(IncidentState.PROPOSING, "Challenge: $challenge")
                val raw = provider.respond(Role.PLANNER, context.copy(hypothesis = hypothesis, challenge = challenge))
                if (raw.isBlank()) return@withTimeout finish(IncidentState.CLOSED_NO_ACTION, "No action proposed")
                val proposal = ProposalDecoder.decode(raw)
                event(IncidentState.VALIDATING, "Validate proposal")
                val canonical = proposal.destination.canonical()
                val decision = policyEngine.validate(
                    proposal, policy, ValidationContext(
                        context.incidentId, policy.mode, clock.nowMillis(), context.observations,
                        executedProposals, cooldownUntilMillis = cooldowns[canonical] ?: 0
                    )
                )
                when (decision) {
                    is Decision.Rejected -> finish(IncidentState.REJECTED, decision.reason.name)
                    is Decision.RequiresApproval ->
                        finish(IncidentState.AWAITING_APPROVAL, "Approval required: " + decision.digest)
                    is Decision.Accepted -> {
                        // Serialized validation/reservation; persistence is deliberately not claimed yet.
                        executedProposals += proposal.id
                        event(IncidentState.EXECUTING, "Apply validated temporary rule")
                        receipt = enforcer.apply(decision.action)
                        cooldowns[decision.action.proposal.destination] = clock.nowMillis() + 60_000
                        event(IncidentState.VERIFYING, "Check endpoint evidence")
                        val verification = verifier.check(receipt!!)
                        require(verification.mode == policy.mode) { "Verification mode mismatch" }
                        require(receipt!!.mode == policy.mode) { "Receipt mode mismatch" }
                        if (verification.outcome != Outcome.SUPPORTED) {
                            event(IncidentState.ROLLING_BACK, "Verification " + verification.outcome)
                            enforcer.removeOwnedRule(receipt!!.ruleId)
                        }
                        event(IncidentState.CLOSED, "Verification: " + verification.outcome)
                        InvestigationResult(IncidentState.CLOSED, events.toList(), receipt, verification)
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            if (events.any { it.state == IncidentState.EXECUTING })
                finish(IncidentState.UNRESOLVED, "Timed out during or after execution; reconciliation required")
            else finish(IncidentState.INCONCLUSIVE, "Investigation deadline exceeded")
        } catch (e: CancellationException) {
            // Structured cancellation propagates; an executing action may need reconciliation.
            throw e
        } catch (e: Exception) {
            val uncertain = events.any { it.state == IncidentState.EXECUTING }
            finish(
                if (uncertain) IncidentState.UNRESOLVED else IncidentState.INCONCLUSIVE,
                if (uncertain) "Adapter failure; reconciliation required" else "Invalid or failed provider response"
            )
        }
    }
}
