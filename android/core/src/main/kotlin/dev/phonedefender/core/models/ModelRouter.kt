package dev.phonedefender.core.models

import dev.phonedefender.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.LinkedHashMap

enum class ExplanationSource { TEMPLATE, CLOUD, CLOUD_CACHE, LOCAL }
data class RoutedExplanation(val text: String, val source: ExplanationSource, val reason: RouteReason? = null)
@Serializable private data class ExplanationPayload(val explanation: String)

/** Every provider, including local/fakes, is untrusted. Flat, one-field schema; no action fields. */
object ExplanationOutput {
    private val json = Json { ignoreUnknownKeys = false }
    fun decode(raw: String): String? {
        if (raw.length > 8192) return null
        var quoted = false; var escaped = false; var depth = 0; var colons = 0
        for (c in raw) {
            if (quoted) {
                if (escaped) escaped = false else if (c == '\\') escaped = true else if (c == '"') quoted = false
            } else when (c) {
                '"' -> quoted = true
                '{' -> { depth++; if (depth > 1) return null }
                '}' -> { depth--; if (depth < 0) return null }
                '[' , ']' -> return null
                ':' -> colons++
            }
        }
        if (quoted || depth != 0 || colons != 1) return null
        return try {
            json.decodeFromString<ExplanationPayload>(raw).explanation.takeIf { text ->
                text.isNotBlank() && text.length <= 2048 && text.none {
                    (it.isISOControl() && it != '\n' && it != '\t') || Character.getType(it) == Character.FORMAT.toInt()
                }
            }
        } catch (_: Exception) { null }
    }
}

/** Optional thinking path only. No network probing. `online` comes from a trusted platform adapter.
 * Local provider means on-device only; LAN requires separate future consent/integration.
 * Cache is process-local generic redacted text, never current evidence/security status.
 */
class ModelRouter(private val controls: ModelControls, private val clock: Clock,
    private val cloud: ModelProvider? = null, private val local: ModelProvider? = null,
    private val cloudTimeoutMillis: Long = 15_000, private val localTimeoutMillis: Long = 5_000) {
    init { require(cloudTimeoutMillis in 100..30_000 && localTimeoutMillis in 100..10_000) }
    private val routeLock = Mutex()
    private data class Cached(val text: String, val time: Long, val revision: Long)
    private val cache = LinkedHashMap<String, Cached>()

    suspend fun explain(request: ExplanationRequest, online: Boolean): RoutedExplanation = routeLock.withLock {
        val context: InvestigationContext
        val hash: String
        try { context = ExplanationPrivacy.context(request); hash = ExplanationPrivacy.incidentHash(request) }
        catch (_: IllegalArgumentException) { return@withLock fallback(request, RouteReason.INVALID_REQUEST, null) }
        val epoch = controls.changes.value
        var reason: RouteReason
        try {
            val status = controls.status()
            reason = when {
                !status.consent -> RouteReason.CLOUD_DISABLED
                status.clockRollback -> RouteReason.CLOCK_ROLLBACK
                !online -> RouteReason.OFFLINE
                cloud == null -> RouteReason.NO_PROVIDER
                else -> {
                    val now = clock.nowMillis()
                    val key = ExplanationPrivacy.key(request)
                    val cached = cache[key]
                    if (cached != null && now >= cached.time && now - cached.time < 86_400_000 &&
                        controls.permitted(cached.revision) && controls.changes.value == epoch) {
                        return@withLock RoutedExplanation(cached.text, ExplanationSource.CLOUD_CACHE)
                    }
                    when (val reservation = controls.reserve(hash)) {
                        is CloudReservation.Denied -> reservation.reason
                        is CloudReservation.Granted -> {
                            val text = cloudText(context, reservation.revision, epoch)
                            if (text != null && controls.permitted(reservation.revision) && controls.changes.value == epoch) {
                                cache[key] = Cached(text, clock.nowMillis(), reservation.revision)
                                while (cache.size > 64) cache.remove(cache.keys.first())
                                return@withLock RoutedExplanation(text, ExplanationSource.CLOUD)
                            }
                            if (controls.changes.value != epoch) RouteReason.CONSENT_CHANGED else RouteReason.PROVIDER_FAILED
                        }
                    }
                }
            }
        } catch (cancel: CancellationException) { throw cancel
        } catch (_: Exception) { reason = RouteReason.STORAGE_UNAVAILABLE }
        if (reason == RouteReason.CLOUD_DISABLED || reason == RouteReason.CONSENT_CHANGED) cache.clear()
        fallback(request, reason, context)
    }

    private suspend fun cloudText(context: InvestigationContext, revision: Long, epoch: Long): String? {
        if (controls.changes.value != epoch || !controls.permitted(revision)) return null
        return coroutineScope {
            val result = async { providerText(cloud!!, context, cloudTimeoutMillis) }
            val changed = async { controls.changes.first { it != epoch } }
            try { select { result.onAwait { it }; changed.onAwait { null } } }
            finally { result.cancel(); changed.cancel() }
        }
    }
    private suspend fun providerText(provider: ModelProvider, context: InvestigationContext, timeout: Long): String? = try {
        withTimeoutOrNull(timeout) { ExplanationOutput.decode(provider.respond(Role.EXPLAINER, context)) }
    } catch (_: TimeoutCancellationException) { currentCoroutineContext().ensureActive(); null
    } catch (cancel: CancellationException) { throw cancel
    } catch (_: Exception) { null }

    private suspend fun fallback(request: ExplanationRequest, reason: RouteReason,
        context: InvestigationContext?): RoutedExplanation {
        if (local != null && context != null) {
            val text = providerText(local, context, localTimeoutMillis)
            if (text != null) return RoutedExplanation(text, ExplanationSource.LOCAL, reason)
        }
        return RoutedExplanation(ExplanationPrivacy.template(request), ExplanationSource.TEMPLATE, reason)
    }
}
