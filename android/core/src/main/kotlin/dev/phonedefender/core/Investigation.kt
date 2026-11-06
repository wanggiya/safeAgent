package dev.phonedefender.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

data class InvestigationResult(
    val state: IncidentState,
    val timeline: List<TimelineEvent>,
    val receipt: ActionReceipt? = null,
    val verification: Verification? = null
)

class Investigation(
    private val clock: Clock,
    private val policyEngine: PolicyEngine,
    private val provider: ModelProvider,
    private val enforcer: Enforcer,
    private val verifier: Verifier,
    private val deadlineMillis: Long = 30_000,
    private val store: WorkflowStore = MemoryWorkflowStore(),
    private val epoch: String = RuntimeEpoch.current
) {
    suspend fun run(context: InvestigationContext, policy: Policy): InvestigationResult = store.operationMutex.withLock {
        val recovery = RecoveryCoordinator(store, enforcer, clock, epoch).reconcileLocked()
        if (recovery.unresolved > 0) return@withLock InvestigationResult(IncidentState.UNRESOLVED,
            listOf(TimelineEvent(1, IncidentState.UNRESOLVED, "Pending recovery prevents new actions")))
        require(context.incidentId.isNotBlank() && context.incidentId.length <= 128)
        val claimed = store.transaction { data ->
            if (context.incidentId in data.incidents) StoreChange(data, false)
            else {
                val incident = StoredIncident(context, policy.mode, epoch)
                    .event(IncidentState.OBSERVED, "Mode: " + policy.mode)
                StoreChange(data.copy(incidents = data.incidents + (context.incidentId to incident)), true)
            }
        }
        if (!claimed) return@withLock InvestigationResult(IncidentState.REJECTED,
            listOf(TimelineEvent(1, IncidentState.REJECTED, "Incident budget already consumed")))
        executeSafely(context.incidentId) {
            if (context.observations.size > 100 || context.observations.any { it.detail.length > 2048 })
                return@executeSafely finish(context.incidentId, IncidentState.REJECTED, "Context exceeds budget")
            event(context.incidentId, IncidentState.INVESTIGATING, "Investigator")
            val hypothesis = call(Role.INVESTIGATOR, context)
            event(context.incidentId, IncidentState.CHALLENGING, "Hypothesis is unverified: " + hypothesis)
            val challenge = call(Role.CHALLENGER, context.copy(hypothesis = hypothesis))
            event(context.incidentId, IncidentState.PROPOSING, "Challenge: " + challenge)
            val raw = call(Role.PLANNER, context.copy(hypothesis = hypothesis, challenge = challenge))
            if (raw.isBlank()) return@executeSafely finish(context.incidentId, IncidentState.CLOSED_NO_ACTION, "No action proposed")
            val proposal = ProposalDecoder.decode(raw)
            event(context.incidentId, IncidentState.VALIDATING, "Validate proposal")
            dispatch(context.incidentId, proposal, policy, null)
        }
    }

    /** Approval is revalidated against current policy/evidence and consumed with the intent. */
    suspend fun approve(incidentId: String, approval: Approval, currentPolicy: Policy): InvestigationResult =
        store.operationMutex.withLock {
            val report = RecoveryCoordinator(store, enforcer, clock, epoch).reconcileLocked()
            val incident = store.snapshot().incidents.getValue(incidentId)
            if (report.unresolved > 0 || incident.epoch != epoch || incident.state != IncidentState.AWAITING_APPROVAL)
                return@withLock InvestigationResult(IncidentState.REJECTED, incident.timeline)
            executeSafely(incidentId) { dispatch(incidentId, requireNotNull(incident.proposal), currentPolicy, approval) }
        }

    private suspend fun call(role: Role, context: InvestigationContext): String {
        store.transaction { data ->
            val incident = data.incidents.getValue(context.incidentId)
            require(incident.modelCalls < 3) { "Model budget exhausted" }
            StoreChange(data.updateIncident(context.incidentId) {
                it.copy(modelCalls = it.modelCalls + 1, revision = it.revision + 1)
            }, Unit)
        }
        return provider.respond(role, context).also { require(it.length <= 16_384) { "Oversized provider response" } }
    }

    private suspend fun dispatch(id: String, proposal: Proposal, policy: Policy, approval: Approval?): InvestigationResult {
        // Validation, action reservation, cooldown and approval consumption are ONE transaction.
        val decision = store.transaction { data ->
            val incident = data.incidents.getValue(id)
            val destination = proposal.destination.canonical()
            val cooldown = data.cooldowns.singleOrNull { it.destination == destination && it.mode == policy.mode }
            val result = if (approval != null && approval.actionDigest in data.consumedApprovalDigests)
                Decision.Rejected(Rejection.INVALID_APPROVAL)
            else policyEngine.validate(proposal, policy, ValidationContext(
                id, incident.mode, clock.nowMillis(), incident.context.observations,
                data.actions.keys, if (incident.actionId == null) 1 else 0,
                cooldownUntilMillis = cooldown?.untilMillis ?: 0, approval = approval
            ))
            when (result) {
                is Decision.Rejected -> StoreChange(data.updateIncident(id) {
                    it.event(IncidentState.REJECTED, result.reason.name)
                }, result)
                is Decision.RequiresApproval -> StoreChange(data.updateIncident(id) {
                    it.copy(proposal = proposal).event(IncidentState.AWAITING_APPROVAL, "Approval required: " + result.digest)
                }, result)
                is Decision.Accepted -> {
                    val action = result.action
                    val intent = ActionIntent(action.proposal, action.mode, action.digest, epoch, approval = approval)
                    StoreChange(data.copy(
                        actions = data.actions + (proposal.id to intent),
                        cooldowns = data.cooldowns.filterNot { it.destination == destination && it.mode == policy.mode } +
                            Cooldown(action.proposal.destination, action.mode, epoch, clock.nowMillis() + 60_000),
                        consumedApprovalDigests = if (approval != null) data.consumedApprovalDigests + approval.actionDigest
                            else data.consumedApprovalDigests
                    ).updateIncident(id) {
                        it.copy(proposal = proposal, actionId = proposal.id)
                            .event(IncidentState.EXECUTING, "Execution intent saved; apply validated temporary rule")
                    }, result)
                }
            }
        }
        if (decision !is Decision.Accepted) return result(id)
        val receipt = enforcer.apply(decision.action)
        require(receipt.actionId == proposal.id && receipt.mode == policy.mode && receipt.ruleId.isNotBlank())
        store.transaction { data ->
            StoreChange(data.copy(actions = data.actions + (proposal.id to data.actions.getValue(proposal.id).copy(
                phase = ActionPhase.ACTIVE, receipt = receipt
            ))).updateIncident(id) { it.event(IncidentState.VERIFYING, "Check independent endpoint evidence") }, Unit)
        }
        val verification = verifier.check(receipt)
        require(verification.mode == policy.mode)
        require(verification.outcome != Outcome.SUPPORTED || verification.evidenceIds.isNotEmpty())
        store.transaction { data ->
            StoreChange(data.copy(actions = data.actions + (proposal.id to data.actions.getValue(proposal.id).copy(
                verification = verification,
                phase = if (verification.outcome == Outcome.SUPPORTED) ActionPhase.ACTIVE else ActionPhase.REMOVE_PENDING
            ))).updateIncident(id) {
                it.event(if (verification.outcome == Outcome.SUPPORTED) IncidentState.CLOSED else IncidentState.ROLLING_BACK,
                    "Verification: " + verification.outcome)
            }, Unit)
        }
        if (verification.outcome != Outcome.SUPPORTED)
            RecoveryCoordinator(store, enforcer, clock, epoch).reconcileLocked()
        return result(id)
    }

    private suspend fun executeSafely(id: String, block: suspend () -> InvestigationResult): InvestigationResult {
        try {
            return withTimeout(deadlineMillis) { block() }
        } catch (e: StorageException) {
            throw e // The saved intent remains the source of truth after a storage failure.
        } catch (e: TimeoutCancellationException) {
            val hasIntent = store.snapshot().incidents.getValue(id).actionId != null
            return finish(id, if (hasIntent) IncidentState.UNRESOLVED else IncidentState.INCONCLUSIVE,
                "Investigation deadline exceeded; reconcile any saved action intent")
        } catch (e: CancellationException) {
            throw e // Startup recovery handles cancellation with a saved intent.
        } catch (e: Exception) {
            val hasIntent = store.snapshot().incidents.getValue(id).actionId != null
            return finish(id, if (hasIntent) IncidentState.UNRESOLVED else IncidentState.INCONCLUSIVE,
                if (hasIntent) "Adapter failure; reconciliation required" else "Invalid or failed provider response")
        }
    }

    private suspend fun event(id: String, state: IncidentState, detail: String) = store.transaction { data ->
        StoreChange(data.updateIncident(id) { it.event(state, detail) }, Unit)
    }
    private suspend fun finish(id: String, state: IncidentState, detail: String): InvestigationResult {
        event(id, state, detail)
        return result(id)
    }
    private suspend fun result(id: String): InvestigationResult {
        val data = store.snapshot()
        val incident = data.incidents.getValue(id)
        val action = data.actions[incident.actionId]
        return InvestigationResult(incident.state, incident.timeline, action?.receipt, action?.verification)
    }
}
