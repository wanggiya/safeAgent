package dev.phonedefender.core.models

import dev.phonedefender.core.*
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.posture.PostureSeverity
import dev.phonedefender.core.radio.RadioExplanations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.security.MessageDigest

/** Only closed enums cross the model boundary. Arbitrary case IDs are hashed locally, never sent. */
class ExplanationRequest(val incidentId: String, val finding: CatalogFinding,
    val severity: PostureSeverity = PostureSeverity.INFO) {
    override fun toString() = "ExplanationRequest(private local identity)"
}

object ExplanationPrivacy {
    const val TEMPLATE_VERSION = 1
    const val PROMPT_VERSION = 1
    fun key(request: ExplanationRequest): String = when (val f = request.finding) {
        is CatalogFinding.Radio -> "${f.mode}:RADIO:${f.kind}:${RadioExplanations.forKind(f.kind).level}"
        is CatalogFinding.Posture -> "${f.mode}:POSTURE:${f.id}:${f.status}:${request.severity}"
    } + ":t$TEMPLATE_VERSION:p$PROMPT_VERSION"
    fun incidentHash(request: ExplanationRequest): String {
        require(request.incidentId.length in 1..256)
        return MessageDigest.getInstance("SHA-256").digest(
            "${request.finding.mode}:${request.incidentId}".toByteArray(Charsets.UTF_8)
        ).joinToString("") { "%02x".format(it) }
    }
    fun context(request: ExplanationRequest): InvestigationContext {
        incidentHash(request) // Validate local identity; deliberately do not include the hash in the prompt.
        val origin = if (request.finding is CatalogFinding.Radio) ObservationOrigin.RADIO else ObservationOrigin.POSTURE
        return InvestigationContext("explanation", listOf(Observation("summary", "explanation",
            request.finding.mode, 0, null, EvidenceKind.METADATA,
            "${key(request)}; generic explanation only; no attack or remediation confirmed", origin)), "explanation-v1")
    }
    fun template(request: ExplanationRequest): String = when (val f = request.finding) {
        is CatalogFinding.Radio -> RadioExplanations.forKind(f.kind).let {
            "${it.observed} ${it.alternatives} ${it.limits}"
        }
        is CatalogFinding.Posture -> "Phone check ${f.id.name.lowercase().replace('_', ' ')}: ${f.status.name.lowercase()}. " +
            "Review items can be expected or user-authorized. Missing visibility is not a pass or proof of compromise. " +
            "Review the phone-check evidence and guidance before changing settings."
    }.let { if (request.finding.mode == Mode.SIMULATION) "SIMULATION. $it" else it }
}

@Serializable
data class ModelLedger(val version: Int = 1, val cloudConsent: Boolean = false, val consentRevision: Long = 0,
    val dailyLimit: Int = 10, val day: Long = -1, val used: Int = 0, val incidents: Set<String> = emptySet()) {
    fun validate() {
        require(version == 1 && consentRevision >= 0 && dailyLimit in 0..100 && day >= -1 && used in 0..100)
        require(incidents.size <= 2048 && incidents.all { it.matches(Regex("[0-9a-f]{64}")) })
        require(day != -1L || used == 0)
    }
}
data class LedgerChange<T>(val state: ModelLedger, val result: T)
interface ModelLedgerStore {
    /** Atomic in one app process; persistence must succeed before returning a reservation. */
    suspend fun <T> transaction(change: (ModelLedger) -> LedgerChange<T>): T
}
data class CloudBudgetStatus(val consent: Boolean, val dailyLimit: Int, val used: Int,
    val remaining: Int, val clockRollback: Boolean)
enum class RouteReason { CLOUD_DISABLED, OFFLINE, NO_PROVIDER, DAILY_BUDGET, INCIDENT_BUDGET,
    CAPACITY, CLOCK_ROLLBACK, STORAGE_UNAVAILABLE, PROVIDER_FAILED, CONSENT_CHANGED, INVALID_REQUEST }
sealed interface CloudReservation {
    data class Granted(val revision: Long) : CloudReservation
    data class Denied(val reason: RouteReason) : CloudReservation
}

/** Shared by the future router and current settings screen. No network or key access. */
class ModelControls(private val store: ModelLedgerStore, private val clock: Clock) {
    private val changesLock = Mutex()
    internal val changes = MutableStateFlow(0L)
    @Volatile private var blocked = false
    private fun today(): Long = (clock.nowMillis().also { require(it >= 0) }) / 86_400_000
    private fun ModelLedger.roll(dayNow: Long) = if (dayNow > day) copy(day = dayNow, used = 0) else this
    suspend fun status(): CloudBudgetStatus = store.transaction { old ->
        val now = today(); val state = old.roll(now)
        LedgerChange(state, CloudBudgetStatus(state.cloudConsent && !blocked, state.dailyLimit, state.used,
            (state.dailyLimit - state.used).coerceAtLeast(0), now < state.day))
    }
    suspend fun consent(enabled: Boolean) = changesLock.withLock {
        // Signal revocation before disk I/O; even a failed persistence attempt stops this process's pending call.
        blocked = true
        changes.value++
        store.transaction { old ->
            require(old.consentRevision < Long.MAX_VALUE)
            LedgerChange(old.copy(cloudConsent = enabled, consentRevision = old.consentRevision + 1), Unit)
        }
        blocked = false
    }
    suspend fun limit(limit: Int) = changesLock.withLock {
        require(limit in 0..100)
        blocked = true
        changes.value++
        store.transaction { old -> LedgerChange(old.copy(dailyLimit = limit), Unit) }
        blocked = false
    }
    internal suspend fun reserve(hash: String): CloudReservation = store.transaction { old ->
        val now = today(); val state = old.roll(now)
        val reason = when {
            blocked -> RouteReason.CONSENT_CHANGED
            !state.cloudConsent -> RouteReason.CLOUD_DISABLED
            now < state.day -> RouteReason.CLOCK_ROLLBACK
            hash in state.incidents -> RouteReason.INCIDENT_BUDGET
            state.used >= state.dailyLimit -> RouteReason.DAILY_BUDGET
            state.incidents.size >= 2048 -> RouteReason.CAPACITY
            else -> null
        }
        if (reason != null) LedgerChange(state, CloudReservation.Denied(reason))
        else LedgerChange(state.copy(used = state.used + 1, incidents = state.incidents + hash),
            CloudReservation.Granted(state.consentRevision))
    }
    internal suspend fun permitted(revision: Long): Boolean = store.transaction { state ->
        LedgerChange(state, !blocked && state.cloudConsent && state.consentRevision == revision)
    }
}
