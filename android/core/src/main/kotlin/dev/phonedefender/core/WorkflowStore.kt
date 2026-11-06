package dev.phonedefender.core

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.util.UUID

/** One identifier per process, never a wall-clock timestamp. */
object RuntimeEpoch { val current: String = UUID.randomUUID().toString() }

@Serializable
data class StoredIncident(
    val context: InvestigationContext,
    val mode: Mode,
    val epoch: String,
    val state: IncidentState = IncidentState.OBSERVED,
    val revision: Long = 0,
    val modelCalls: Int = 0,
    val proposal: Proposal? = null,
    val actionId: String? = null,
    val timeline: List<TimelineEvent> = emptyList()
) {
    fun event(state: IncidentState, detail: String) = copy(
        state = state, revision = revision + 1,
        timeline = timeline + TimelineEvent(timeline.size + 1, state, detail)
    )
}

@Serializable enum class ActionPhase { PREPARED, ACTIVE, REMOVE_PENDING, RESOLVED }
@Serializable
data class ReconciliationRecord(
    val epoch: String,
    val atMillis: Long,
    val finding: String,
    val scope: String = "Enforcer state only; not proof of remote connectivity"
)
@Serializable
data class ActionIntent(
    val proposal: Proposal,
    val mode: Mode,
    val digest: String,
    val epoch: String,
    val phase: ActionPhase = ActionPhase.PREPARED,
    val approval: Approval? = null,
    val receipt: ActionReceipt? = null,
    val verification: Verification? = null,
    val reconciliation: ReconciliationRecord? = null
)
@Serializable
data class Cooldown(val destination: Destination, val mode: Mode, val epoch: String, val untilMillis: Long)
@Serializable
data class WorkflowSnapshot(
    val schemaVersion: Int = 1,
    val revision: Long = 0,
    val epoch: String? = null,
    val incidents: Map<String, StoredIncident> = emptyMap(),
    val actions: Map<String, ActionIntent> = emptyMap(),
    val cooldowns: List<Cooldown> = emptyList(),
    val consumedApprovalDigests: Set<String> = emptySet()
)

data class StoreChange<T>(val snapshot: WorkflowSnapshot, val result: T)
class StorageException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * Transactions contain no external calls and commit all-or-nothing before returning.
 * Implementations must serialize readers/writers and propagate failed/corrupt reads.
 * operationMutex is shared by all coordinators accessing this store in one process.
 * A store is owned by one app process; multi-process dispatch is not supported.
 */
interface WorkflowStore {
    val operationMutex: Mutex
    suspend fun snapshot(): WorkflowSnapshot
    suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T
}

/** Copy-on-write fake persistent database: retain the store across coordinator replacement. */
class MemoryWorkflowStore : WorkflowStore {
    override val operationMutex = Mutex()
    private val mutex = Mutex()
    private var data = WorkflowSnapshot()
    override suspend fun snapshot() = mutex.withLock { SnapshotCodec.decode(SnapshotCodec.encode(data)) }
    override suspend fun <T> transaction(block: (WorkflowSnapshot) -> StoreChange<T>): T = mutex.withLock {
        val change = block(SnapshotCodec.decode(SnapshotCodec.encode(data)))
        SnapshotCodec.checkChange(data, change.snapshot)
        data = SnapshotCodec.decode(SnapshotCodec.encode(change.snapshot.copy(revision = data.revision + 1)))
        change.result
    }
}

internal fun WorkflowSnapshot.updateIncident(id: String, block: (StoredIncident) -> StoredIncident) =
    copy(incidents = incidents + (id to block(incidents.getValue(id))))
