package dev.phonedefender.core

import kotlinx.serialization.json.Json

/** Shared storage encoding; incompatible/corrupt state must never reset authorization history. */
object SnapshotCodec {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = false }
    fun encode(snapshot: WorkflowSnapshot): String = json.encodeToString(WorkflowSnapshot.serializer(), snapshot)
    fun checkChange(before: WorkflowSnapshot, after: WorkflowSnapshot) {
        try {
            require(after.schemaVersion == before.schemaVersion)
            require(after.incidents.keys.containsAll(before.incidents.keys))
            require(after.actions.keys.containsAll(before.actions.keys))
            require(after.consumedApprovalDigests.containsAll(before.consumedApprovalDigests))
            before.incidents.forEach { (id, old) ->
                val next = after.incidents.getValue(id)
                require(next.context == old.context && next.epoch == old.epoch && next.mode == old.mode)
                require(next.modelCalls >= old.modelCalls && next.revision >= old.revision)
                require(next.timeline.take(old.timeline.size) == old.timeline)
                require(old.actionId == null || old.actionId == next.actionId)
            }
            before.actions.forEach { (id, old) ->
                val next = after.actions.getValue(id)
                require(next.proposal == old.proposal && next.digest == old.digest && next.mode == old.mode && next.epoch == old.epoch)
                require(next.approval == old.approval)
                require(old.receipt == null || old.receipt == next.receipt)
                require(old.verification == null || old.verification == next.verification)
                require(old.reconciliation == null || old.reconciliation == next.reconciliation)
                require(old.phase != ActionPhase.RESOLVED || next.phase == ActionPhase.RESOLVED)
            }
        } catch (e: Exception) { throw StorageException("Cannot rewrite authorization or audit history", e) }
    }
    fun decode(raw: String): WorkflowSnapshot {
        try {
            val data = json.decodeFromString<WorkflowSnapshot>(raw)
            require(data.schemaVersion == 1 && data.revision >= 0) { "Unsupported storage schema" }
            require(data.incidents.all { (id, incident) ->
                id == incident.context.incidentId && incident.modelCalls in 0..3 &&
                    incident.timeline.map { it.sequence } == (1..incident.timeline.size).toList() &&
                    (incident.actionId == null || data.actions[incident.actionId]?.proposal?.incidentId == id)
            }) { "Invalid incident records" }
            require(data.actions.all { (id, intent) ->
                id == intent.proposal.id && intent.proposal.incidentId in data.incidents &&
                    data.incidents.getValue(intent.proposal.incidentId).actionId == id &&
                    PolicyEngine().digest(intent.proposal, intent.mode) == intent.digest &&
                    (intent.receipt == null || intent.receipt.actionId == id && intent.receipt.mode == intent.mode)
            }) { "Invalid action records" }
            return data
        } catch (e: Exception) {
            throw StorageException("Workflow store is corrupt or incompatible; manual recovery required", e)
        }
    }
}
