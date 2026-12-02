package dev.phonedefender.app.findings

import dev.phonedefender.core.radio.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RadioSaveState(val pending: Int = 0, val incomplete: Boolean = false)

/** Single bounded writer. Never make detection await storage or create one coroutine per finding. */
internal class RadioHistoryWriter(private val store: () -> RadioHistoryStore) : AutoCloseable {
    private sealed interface Request {
        data class Save(val epoch: String, val observation: RadioObservation, val wallMillis: Long) : Request
        data object ClearExamples : Request
        data class Barrier(val done: CompletableDeferred<Unit>) : Request
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<Request>(64)
    private val mutable = MutableStateFlow(RadioSaveState())
    val state = mutable.asStateFlow()
    init { scope.launch {
        for (request in queue) {
            if (request is Request.Barrier) { request.done.complete(Unit); continue }
            try {
                when (request) {
                    is Request.Save -> store().save(request.epoch, request.observation, request.wallMillis)
                    Request.ClearExamples -> store().clearSimulation()
                    is Request.Barrier -> Unit
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutable.update { it.copy(incomplete = true) } }
            finally { mutable.update { it.copy(pending = (it.pending - 1).coerceAtLeast(0)) } }
        }
    } }
    fun save(epoch: String, observation: RadioObservation, wallMillis: Long) = enqueue(Request.Save(epoch, observation, wallMillis))
    fun clearExamples() = enqueue(Request.ClearExamples)
    private fun enqueue(request: Request) {
        mutable.update { it.copy(pending = it.pending + 1) }
        if (queue.trySend(request).isFailure) mutable.update { it.copy(pending = (it.pending - 1).coerceAtLeast(0), incomplete = true) }
    }
    suspend fun flush(): Boolean {
        val completed = withTimeoutOrNull(5000) {
            val done = CompletableDeferred<Unit>(); queue.send(Request.Barrier(done)); done.await(); true
        } ?: false
        if (!completed) mutable.update { it.copy(incomplete = true) }
        return completed && !state.value.incomplete
    }
    override fun close() { queue.close(); scope.cancel() }
}
