package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import dev.phonedefender.core.radio.SensorEvent.Companion.integer

class BeaconFloodRule(private val thresholdPerS: Long = 200, private val cooldownMillis: Double = 60_000.0) : RadioRule("beacon_rate") {
    init { require(thresholdPerS > 0 && cooldownMillis.isFinite() && cooldownMillis >= 0) }
    private var lastAlert: Double? = null
    override fun clearState() { lastAlert = null }
    override fun detect(event: SensorEvent): Finding? {
        val rate = event.data["per_s"].integer()!!
        if (rate < thresholdPerS || lastAlert?.let { event.ts <= it || event.ts - it < cooldownMillis } == true) return null
        lastAlert = event.ts
        return Finding("beacon_flood", "medium", "Abnormally high number of Wi-Fi beacons (possible fake-AP flood).",
            buildJsonObject { put("per_s", rate) })
    }
}
