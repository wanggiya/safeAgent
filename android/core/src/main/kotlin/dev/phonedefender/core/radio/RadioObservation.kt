package dev.phonedefender.core.radio

@kotlinx.serialization.Serializable
enum class ObservationSource { LIVE, SIMULATION }
enum class RadioLevel { HIGH, REVIEW, INFO }

data class RadioExplanation(val title: String, val level: RadioLevel, val observed: String,
    val alternatives: String, val limits: String, val nextSteps: String)

/** Static offline templates; no untrusted summaries, names or addresses enter UI/prompts. */
object RadioExplanations {
    fun forKind(kind: SensorFindingKind): RadioExplanation = when (kind) {
        SensorFindingKind.DEAUTH_FLOOD -> RadioExplanation("Elevated Wi-Fi disconnect traffic", RadioLevel.HIGH,
            "Several same-channel observations met the disconnect-frame threshold.",
            "Normal roaming, access-point restarts and retries can also produce disconnect traffic.",
            "Deauthentication and disassociation observations are combined. Hopping leaves gaps; this does not prove an attack or impact on your phone.",
            "Check whether your Wi-Fi is actually disconnecting. If concerned, use a trusted alternative connection and review your router. A VPN does not prevent radio disconnections.")
        SensorFindingKind.EVIL_TWIN -> RadioExplanation("Same Wi-Fi name, different security", RadioLevel.HIGH,
            "An open and a secured access point advertised the same network name.",
            "Guest networks and legitimate configuration changes can share a name.",
            "A matching name does not establish impersonation. No credentials or encrypted traffic were inspected.",
            "Check the intended network and security with its owner before connecting. Do not enter credentials into an unfamiliar network.")
        SensorFindingKind.BEACON_FLOOD -> RadioExplanation("High Wi-Fi announcement rate", RadioLevel.REVIEW,
            "The sensor reported an elevated rate of Wi-Fi beacon observations.",
            "Crowded environments, multiple access points and retries can raise the count.",
            "Counts do not prove that network names are fake or that your phone is affected.",
            "Use a known network and compare observations over time. No automatic blocking is performed.")
        SensorFindingKind.UNKNOWN -> RadioExplanation("Unrecognized radio observation", RadioLevel.INFO,
            "A detector returned a finding kind without a supported explanation.",
            "This may reflect a version mismatch.", "The app cannot interpret this finding reliably.",
            "Review the app and sensor versions; no action is taken.")
    }
}

@kotlinx.serialization.Serializable
data class RadioObservation(
    val id: Long, val source: ObservationSource, val connection: Long,
    val kind: SensorFindingKind, val firstMillis: Long, val lastMillis: Long,
    val triggers: Long, val evidence: NumericFindingEvidence, val quality: StreamQualitySnapshot
)
data class RadioObservationUpdate(val observation: RadioObservation, val notificationCandidate: Boolean)

/** Bounded summaries, not incident identity. Same-kind AP observations may refer to different APs. */
class RadioObservationLog(private val capacity: Int = 50, private val quietMillis: Long = 60_000,
    private val notificationGapMillis: Long = 30_000) {
    init { require(capacity in 1..200 && quietMillis > 0 && notificationGapMillis > 0) }
    private val entries = mutableListOf<RadioObservation>()
    private var nextId = 1L
    private var lastNotification: Long? = null
    private var lastTime: Long? = null
    val snapshot: List<RadioObservation> get() = entries.toList()
    fun clearSimulation() { entries.removeAll { it.source == ObservationSource.SIMULATION } }

    fun add(finding: Finding, source: ObservationSource, connection: Long, now: Long,
        quality: StreamQualitySnapshot): RadioObservationUpdate {
        require(now >= 0 && connection >= 0 && (source != ObservationSource.LIVE || connection > 0))
        val rollback = source == ObservationSource.LIVE && lastTime?.let { now < it } == true
        if (rollback) lastNotification = null
        if (source == ObservationSource.LIVE) lastTime = now
        val evidence = NumericFindingEvidence.from(finding)
        val prior = if (rollback) -1 else entries.indexOfFirst {
            it.source == source && it.connection == connection && it.kind == evidence.kind &&
                it.evidence.channel == evidence.channel && now >= it.lastMillis && now - it.lastMillis <= quietMillis
        }
        val old = entries.getOrNull(prior)
        val combinedQuality = if (old == null) quality else {
            val states = setOf(old.quality.state, quality.state)
            StreamQualitySnapshot(when {
                StreamQuality.DEGRADED in states -> StreamQuality.DEGRADED
                StreamQuality.WAITING in states -> StreamQuality.WAITING
                else -> StreamQuality.NO_ANOMALIES_OBSERVED
            }, old.quality.issues + quality.issues)
        }
        val observation = RadioObservation(old?.id ?: nextId++, source, connection, evidence.kind,
            old?.firstMillis ?: now, now, old?.triggers?.let { if (it == Long.MAX_VALUE) it else it + 1 } ?: 1,
            evidence, combinedQuality)
        if (prior >= 0) entries.removeAt(prior)
        entries.add(0, observation)
        while (entries.size > capacity) entries.removeAt(entries.lastIndex)
        // Only a new live group can notify; further groups share a global rate limit.
        val notify = old == null && source == ObservationSource.LIVE &&
            lastNotification?.let { now >= it && now - it >= notificationGapMillis } != false
        if (notify) lastNotification = now
        return RadioObservationUpdate(observation, notify)
    }
}
