package dev.phonedefender.app.investigation

import dev.phonedefender.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FindingQueueState(val pending: Int = 0, val completed: Long = 0, val incomplete: Boolean = false)

/** Best-effort process queue; never blocks sensor detection. Completed cases are durable. */
class FindingWorkflow(private val store: WorkflowStore) : AutoCloseable {
    private val queue = Channel<FindingCase>(16)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutable = MutableStateFlow(FindingQueueState())
    val state = mutable.asStateFlow()
    init { scope.launch {
        val runner = FindingInvestigation(store)
        for (case in queue) {
            try {
                val result = withTimeout(5000) { runner.run(case, RuntimeEpoch.current) }
                mutable.update { it.copy(completed = it.completed + 1,
                    incomplete = it.incomplete || result in setOf(FindingDisposition.CAPACITY, FindingDisposition.REJECTED)) }
            } catch (_: TimeoutCancellationException) { mutable.update { it.copy(incomplete = true) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.update { it.copy(incomplete = true) } }
            finally { mutable.update { it.copy(pending = (it.pending - 1).coerceAtLeast(0)) } }
        }
    } }
    fun submit(case: FindingCase) {
        mutable.update { it.copy(pending = it.pending + 1) }
        if (queue.trySend(case).isFailure) mutable.update {
            it.copy(pending = (it.pending - 1).coerceAtLeast(0), incomplete = true)
        }
    }
    suspend fun history(): List<StoredIncident> = store.snapshot().incidents.values
        .filter { it.context.policyVersion == "finding-explain-v1" }.reversed()
    override fun close() { queue.close(); scope.cancel() }
}
