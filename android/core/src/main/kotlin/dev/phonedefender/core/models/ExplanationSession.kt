package dev.phonedefender.core.models

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ExplanationState(val request: ExplanationRequest? = null, val busy: Boolean = false,
    val result: RoutedExplanation? = null, val cancelled: Boolean = false)

/** UI-owned optional work. Call on one UI dispatcher. One active task, no event queue or auto calls. */
class ExplanationSession(private val scope: CoroutineScope,
    private val explain: suspend (ExplanationRequest, Boolean) -> RoutedExplanation) {
    private val mutable = MutableStateFlow(ExplanationState())
    val state = mutable.asStateFlow()
    private var task: Job? = null
    private var generation = 0L
    fun bind(request: ExplanationRequest) {
        val old = mutable.value.request
        if (old != null && old.incidentId == request.incidentId && ExplanationPrivacy.key(old) == ExplanationPrivacy.key(request)) return
        cancel()
        mutable.value = ExplanationState(request)
    }
    fun start(online: Boolean) {
        val request = mutable.value.request ?: return
        if (mutable.value.busy) return
        val token = ++generation
        mutable.value = mutable.value.copy(busy = true, result = null, cancelled = false)
        task = scope.launch {
            try {
                val result = explain(request, online)
                if (generation == token) mutable.value = mutable.value.copy(busy = false, result = result)
            } catch (cancel: CancellationException) { throw cancel
            } catch (_: Exception) {
                if (generation == token) mutable.value = mutable.value.copy(busy = false,
                    result = RoutedExplanation(ExplanationPrivacy.template(request), ExplanationSource.TEMPLATE, RouteReason.PROVIDER_FAILED))
            }
        }
    }
    fun cancel() {
        ++generation
        task?.cancel(); task = null
        if (mutable.value.busy) mutable.value = mutable.value.copy(busy = false, cancelled = true)
    }
    fun clearResult() { cancel(); mutable.value = mutable.value.copy(result = null) }
}
