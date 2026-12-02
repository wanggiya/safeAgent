package dev.phonedefender.core.radio

import kotlinx.serialization.json.*

/** Numeric-only metadata for the current/last connection; no network identifiers retained. */
data class SensorTelemetrySnapshot(
    val samples: Long = 0, val missingSequence: Long = 0, val sequenceGaps: Long = 0,
    val duplicateSequence: Long = 0, val olderSequence: Long = 0, val clockRollbacks: Long = 0,
    val sensorUptimeMillis: Double? = null,
    val deauthSamples: Long = 0, val maximumDeauthCount: Long = 0,
    val lastDeauthChannel: Int? = null, val lastDeauthCount: Long? = null,
    val measuredRateSamples: Long = 0, val legacyRateSamples: Long = 0,
    val lastWindowMillis: Long? = null, val lastWindowCount: Long? = null,
    val lastDeauthenticationCount: Long? = null, val lastDisassociationCount: Long? = null,
    val firmwareDiagnostics: Map<String, Long> = emptyMap()
) {
    fun report() = "Samples=$samples, missingSeq=$missingSequence, missingPositions=$sequenceGaps, " +
        "duplicates=$duplicateSequence, olderSeq=$olderSequence, clockRollbacks=$clockRollbacks\n" +
        "Sensor uptime ms=$sensorUptimeMillis; deauthSamples=$deauthSamples, " +
        "maxReportedDeauthCount=$maximumDeauthCount, lastDeauthChannel=$lastDeauthChannel, lastDeauthCount=$lastDeauthCount\n" +
        "Rate profile: measured=$measuredRateSamples legacyApproximate=$legacyRateSamples; lastWindowMs=$lastWindowMillis rawCount=$lastWindowCount; " +
        "lastDeauthSubtype=$lastDeauthenticationCount lastDisassocSubtype=$lastDisassociationCount\n" +
        "Firmware diagnostics (since sensor boot; last heartbeat, not session deltas)=$firmwareDiagnostics"
}

class SensorTelemetry {
    private var previousSequence: Long? = null
    private var previousTime: Double? = null
    var snapshot = SensorTelemetrySnapshot()
        private set

    fun observe(event: SensorEvent) {
        var next = snapshot.copy(samples = snapshot.samples + 1)
        val rollback = previousTime?.let { event.ts < it } == true
        if (rollback) {
            previousSequence = null
            next = next.copy(clockRollbacks = next.clockRollbacks + 1)
        }
        val sequence = event.seq
        val previous = previousSequence
        when {
            sequence == null -> next = next.copy(missingSequence = next.missingSequence + 1)
            previous != null && sequence == previous -> {
                snapshot = next.copy(duplicateSequence = next.duplicateSequence + 1); return
            }
            previous != null && sequence < previous -> {
                snapshot = next.copy(olderSequence = next.olderSequence + 1); return
            }
            previous != null && sequence - previous > 1 -> next = next.copy(
                sequenceGaps = saturatedAdd(next.sequenceGaps, sequence - previous - 1))
        }
        previousSequence = sequence; previousTime = event.ts
        next = next.copy(sensorUptimeMillis = event.ts)
        if (event.type in setOf("deauth_rate", "beacon_rate")) {
            val m = event.data["measurement"] as? JsonObject
            next = if (m == null) next.copy(legacyRateSamples = next.legacyRateSamples + 1,
                lastWindowMillis = null, lastWindowCount = null)
            else next.copy(measuredRateSamples = next.measuredRateSamples + 1,
                lastWindowMillis = m.getValue("window_ms").jsonPrimitive.long,
                lastWindowCount = m.getValue("count").jsonPrimitive.long)
            if (event.type == "deauth_rate") next = next.copy(
                lastDeauthenticationCount = m?.get("deauth_count")?.jsonPrimitive?.long,
                lastDisassociationCount = m?.get("disassoc_count")?.jsonPrimitive?.long)
        }
        if (event.type == "heartbeat") next = next.copy(firmwareDiagnostics =
            (event.data["diagnostics"] as? JsonObject)?.let { d ->
                SensorMeasurement.diagnosticKeys.associateWith { d.getValue(it).jsonPrimitive.long }
            } ?: emptyMap())
        if (event.type == "deauth_rate") {
            val count = event.data.getValue("per_s").jsonPrimitive.long
            next = next.copy(deauthSamples = next.deauthSamples + 1,
                maximumDeauthCount = maxOf(next.maximumDeauthCount, count),
                lastDeauthChannel = event.data.getValue("ch").jsonPrimitive.int, lastDeauthCount = count)
        }
        snapshot = next
    }
    private fun saturatedAdd(a: Long, b: Long) = if (Long.MAX_VALUE - a < b) Long.MAX_VALUE else a + b
}

/** Never retain Finding.evidence or summary: evil-twin evidence contains SSIDs/BSSIDs. */
@kotlinx.serialization.Serializable
data class NumericFindingEvidence(
    val kind: SensorFindingKind, val channel: Int?, val rates: List<Long>,
    val threshold: Long?, val accessPointCount: Int?
) {
    companion object {
        fun from(finding: Finding): NumericFindingEvidence {
            val kind = SensorFindingKind.from(finding.kind)
            fun number(key: String) = (finding.evidence[key] as? JsonPrimitive)
                ?.takeUnless { it.isString }?.longOrNull?.takeIf { it >= 0 }
            val channel = number("channel")?.takeIf { it in 1..196 }?.toInt()
            val rates = if (kind == SensorFindingKind.DEAUTH_FLOOD)
                (finding.evidence["rates"] as? JsonArray)?.take(16)?.mapNotNull {
                    (it as? JsonPrimitive)?.takeUnless { v -> v.isString }?.longOrNull?.takeIf { v -> v >= 0 }
                } ?: emptyList()
            else if (kind == SensorFindingKind.BEACON_FLOOD) listOfNotNull(number("per_s")) else emptyList()
            return NumericFindingEvidence(kind, if (kind == SensorFindingKind.DEAUTH_FLOOD) channel else null,
                rates, if (kind == SensorFindingKind.DEAUTH_FLOOD) number("threshold") else null,
                if (kind == SensorFindingKind.EVIL_TWIN) (finding.evidence["aps"] as? JsonObject)?.size?.coerceAtMost(32) else null)
        }
    }
    fun report() = "$kind channel=$channel reportedCounts=$rates threshold=$threshold APs=$accessPointCount"
}
