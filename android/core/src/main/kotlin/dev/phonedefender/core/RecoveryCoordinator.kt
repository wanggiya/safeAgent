package dev.phonedefender.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

data class RecoveryReport(val resolved: Int, val unresolved: Int)

class RecoveryCoordinator(
    private val store: WorkflowStore,
    private val enforcer: Enforcer,
    private val clock: Clock,
    private val epoch: String = RuntimeEpoch.current,
    private val timeoutMillis: Long = 5_000
) {
    suspend fun reconcile(): RecoveryReport = store.operationMutex.withLock { reconcileLocked() }

    /** Caller holds operationMutex; startup must finish before any new dispatch. */
    internal suspend fun reconcileLocked(): RecoveryReport {
        val previous = store.snapshot()
        if (previous.epoch != epoch) {
            store.transaction { data ->
                val interrupted = data.incidents.mapValues { (_, incident) ->
                    if (incident.epoch != epoch && incident.actionId == null && incident.state !in terminalStates)
                        incident.event(IncidentState.INCONCLUSIVE, "Restart cancelled investigation or pending approval")
                    else incident
                }
                StoreChange(data.copy(epoch = epoch, incidents = interrupted,
                    // Old monotonic values cannot be compared with the new process clock.
                    cooldowns = data.cooldowns.map { cooldown ->
                        if (cooldown.epoch != epoch) cooldown.copy(epoch = epoch, untilMillis = clock.nowMillis() + 60_000)
                        else cooldown
                    }), Unit)
            }
        }
        var resolved = 0
        var unresolved = 0
        // Includes verified active rules: CLOSED does not mean the temporary rule vanished.
        for ((id, intent) in store.snapshot().actions) {
            if (intent.phase == ActionPhase.RESOLVED) continue
            // Normal successful rules remain active in this runtime until expiry.
            val incident = store.snapshot().incidents.getValue(intent.proposal.incidentId)
            if (intent.epoch == epoch && intent.phase == ActionPhase.ACTIVE &&
                incident.state == IncidentState.CLOSED) continue
            try {
                var confirmedReceipt: ActionReceipt? = null
                val removed = withTimeout(timeoutMillis) {
                    when (val status = enforcer.inspect(id)) {
                        EnforcementStatus.Unknown -> false
                        EnforcementStatus.NotApplied -> intent.receipt == null
                        is EnforcementStatus.Applied -> {
                            require(status.receipt.actionId == id && status.receipt.mode == intent.mode && status.digest == intent.digest)
                            require(intent.receipt == null || intent.receipt == status.receipt)
                            confirmedReceipt = status.receipt
                            if (status.active) {
                                store.transaction { data ->
                                    StoreChange(data.copy(actions = data.actions + (id to data.actions.getValue(id).copy(
                                        phase = ActionPhase.REMOVE_PENDING, receipt = status.receipt
                                    ))).updateIncident(intent.proposal.incidentId) {
                                        it.event(IncidentState.ROLLING_BACK, "Recovery removing owned temporary rule")
                                    }, Unit)
                                }
                                enforcer.removeOwnedRule(status.receipt.ruleId)
                            }
                            val after = enforcer.inspect(id)
                            after is EnforcementStatus.Applied && !after.active &&
                                after.receipt == status.receipt && after.digest == intent.digest
                        }
                    }
                }
                store.transaction { data ->
                    val next = if (removed) data.copy(actions = data.actions +
                        (id to data.actions.getValue(id).copy(phase = ActionPhase.RESOLVED,
                            receipt = confirmedReceipt ?: data.actions.getValue(id).receipt,
                            reconciliation = ReconciliationRecord(epoch, clock.nowMillis(),
                                if (confirmedReceipt == null) "NOT_APPLIED_CONFIRMED" else "RULE_INACTIVE_CONFIRMED")
                        ))) else data
                    StoreChange(next.updateIncident(intent.proposal.incidentId) {
                        it.event(if (removed) IncidentState.CLOSED else IncidentState.UNRESOLVED,
                            if (removed) "Recovery confirmed no active rule; old proposal not replayed"
                            else "Recovery cannot confirm enforcement state; retry required")
                    }, Unit)
                }
                if (removed) resolved++ else unresolved++
            } catch (e: StorageException) {
                throw e // Never turn failed persistence into a successful recovery report.
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                markUnresolved(intent.proposal.incidentId); unresolved++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                markUnresolved(intent.proposal.incidentId); unresolved++
            }
        }
        return RecoveryReport(resolved, unresolved)
    }

    private suspend fun markUnresolved(incidentId: String) = store.transaction { data ->
        StoreChange(data.updateIncident(incidentId) {
            it.event(IncidentState.UNRESOLVED, "Recovery failed; pending action retained for retry")
        }, Unit)
    }

    private companion object {
        val terminalStates = setOf(IncidentState.CLOSED, IncidentState.CLOSED_NO_ACTION,
            IncidentState.REJECTED, IncidentState.INCONCLUSIVE)
    }
}
