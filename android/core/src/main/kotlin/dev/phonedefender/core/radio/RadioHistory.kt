package dev.phonedefender.core.radio

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class SavedRadioObservation(val epoch: String, val observation: RadioObservation,
    val firstSavedAtMillis: Long, val lastSavedAtMillis: Long)
data class RadioHistoryPage(val entries: List<SavedRadioObservation>, val total: Int, val unreadable: Int)

interface RadioHistoryStore {
    suspend fun save(epoch: String, observation: RadioObservation, nowMillis: Long)
    suspend fun read(source: ObservationSource, nowMillis: Long, limit: Int = 100): RadioHistoryPage
    suspend fun find(epoch: String, id: Long, nowMillis: Long): SavedRadioObservation?
    suspend fun clearSimulation()
}

object RadioHistoryPolicy {
    const val LIVE_LIMIT = 500
    const val SIMULATION_LIMIT = 50
    const val MAX_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000
    const val MAX_PAYLOAD_BYTES = 4096
    fun validEpoch(epoch: String) = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}").matches(epoch)
    fun validate(observation: RadioObservation) {
        require(observation.id > 0 && observation.connection >= 0)
        require(observation.source != ObservationSource.LIVE || observation.connection > 0)
        require(observation.firstMillis >= 0 && observation.lastMillis >= observation.firstMillis && observation.triggers > 0)
        val evidence = observation.evidence
        require(evidence.kind == observation.kind && (evidence.channel == null || evidence.channel in 1..196))
        require(evidence.rates.size <= 16 && evidence.rates.all { it >= 0 })
        require(evidence.threshold == null || evidence.threshold >= 0)
        require(evidence.accessPointCount == null || evidence.accessPointCount in 0..32)
        require(observation.quality.state != StreamQuality.NO_ANOMALIES_OBSERVED || observation.quality.issues.isEmpty())
    }
}

/** Versioned local numeric-only codec. Never authorization evidence by itself. */
object RadioHistoryCodec {
    @Serializable private data class Payload(val version: Int = 1, val observation: RadioObservation)
    private val json = Json { encodeDefaults = true }
    fun encode(observation: RadioObservation): String {
        RadioHistoryPolicy.validate(observation)
        return json.encodeToString(Payload.serializer(), Payload(observation = observation)).also {
            require(it.toByteArray(Charsets.UTF_8).size <= RadioHistoryPolicy.MAX_PAYLOAD_BYTES)
        }
    }
    fun decode(payload: String): RadioObservation? {
        if (payload.length > RadioHistoryPolicy.MAX_PAYLOAD_BYTES || payload.toByteArray(Charsets.UTF_8).size > RadioHistoryPolicy.MAX_PAYLOAD_BYTES) return null
        return try {
            val parsed = json.decodeFromString(Payload.serializer(), payload)
            require(parsed.version == 1)
            parsed.observation.also { RadioHistoryPolicy.validate(it) }
        } catch (_: IllegalArgumentException) { null }
    }
}
