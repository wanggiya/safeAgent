package dev.phonedefender.app.investigation

import dev.phonedefender.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FindingQueueState(val pending: Int = 0, val completed: Long = 0,
    val saved: Long = 0, val duplicates: Long = 0, val rejected: Long = 0,
    val capacity: Long = 0, val dropped: Long = 0, val timeouts: Long = 0, val storageFailures: Long = 0) {
    val incomplete get() = rejected > 0 || capacity > 0 || dropped > 0 || timeouts > 0 || storageFailures > 0
}

/** Best-effort process queue; never blocks sensor detection. Completed cases are durable. */
class FindingWorkflow(private val store: WorkflowStore, private val caseTimeoutMillis: Long = 5000) : AutoCloseable {
    init { require(caseTimeoutMillis in 1..5000) }
    private val queue = Channel<FindingCase>(16)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutable = MutableStateFlow(FindingQueueState())
    val state = mutable.asStateFlow()
    init { scope.launch {
        val runner = FindingInvestigation(store)
        for (case in queue) {
            try {
                val result = withTimeout(caseTimeoutMillis) { runner.run(case, RuntimeEpoch.current) }
                mutable.update { when (result) {
                    FindingDisposition.SAVED -> it.copy(saved = it.saved + 1)
                    FindingDisposition.DUPLICATE -> it.copy(duplicates = it.duplicates + 1)
                    FindingDisposition.REJECTED -> it.copy(rejected = it.rejected + 1)
                    FindingDisposition.CAPACITY -> it.copy(capacity = it.capacity + 1)
                } }
            } catch (_: TimeoutCancellationException) { mutable.update { it.copy(timeouts = it.timeouts + 1) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.update { it.copy(storageFailures = it.storageFailures + 1) } }
            finally { mutable.update { it.copy(pending = (it.pending - 1).coerceAtLeast(0), completed = it.completed + 1) } }
        }
    } }
    fun submit(case: FindingCase) {
        mutable.update { it.copy(pending = it.pending + 1) }
        if (queue.trySend(case).isFailure) mutable.update {
            it.copy(pending = (it.pending - 1).coerceAtLeast(0), dropped = it.dropped + 1)
        }
    }
    suspend fun history(): List<StoredIncident> = store.snapshot().incidents.values
        .filter { it.context.policyVersion == "finding-explain-v1" }.reversed()
    override fun close() { queue.close(); scope.cancel() }
}
