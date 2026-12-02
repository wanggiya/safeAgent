package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import dev.phonedefender.core.radio.SensorEvent.Companion.integer

class DeauthFloodRule(
    private val thresholdPerS: Long = 10, private val sustain: Int = 3, private val windowMillis: Double = 60_000.0
) : RadioRule("deauth_rate") {
    init { require(thresholdPerS > 0 && sustain in 1..1024 && windowMillis.isFinite() && windowMillis >= 0) }
    private val recent = mutableMapOf<Int, ArrayDeque<Pair<Double, Long>>>()
    private val lastSample = mutableMapOf<Int, Double>()
    override fun clearState() { recent.clear(); lastSample.clear() }
    override fun detect(event: SensorEvent): Finding? {
        val channel = event.data["ch"].integer()!!.toInt()
        val rate = event.data["per_s"].integer()!!
        if (lastSample[channel] == event.ts) return null
        lastSample[channel] = event.ts
        val queue = recent.getOrPut(channel) { ArrayDeque() }
        if (rate < thresholdPerS) { queue.clear(); return null }
        if (queue.size == sustain) queue.removeFirst()
        queue.addLast(event.ts to rate)
        if (queue.size < sustain || event.ts - queue.first().first > windowMillis) return null
        val evidence = buildJsonObject {
            put("rates", JsonArray(queue.map { JsonPrimitive(it.second) }))
            put("threshold", thresholdPerS); put("channel", channel)
        }
        queue.clear()
        return Finding("deauth_flood", "high", "Sustained Wi-Fi deauthentication flood nearby.", evidence)
    }
}
