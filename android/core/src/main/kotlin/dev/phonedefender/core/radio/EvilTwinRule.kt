package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import dev.phonedefender.core.radio.SensorEvent.Companion.integer

class EvilTwinRule(private val maxSsids: Int = 2048, private val maxApsPerSsid: Int = 32) : RadioRule("ap_seen") {
    init { require(maxSsids in 1..2048 && maxApsPerSsid in 1..32) }
    private val seen = mutableMapOf<String, MutableMap<String, Long>>()
    private val alerted = mutableSetOf<String>()
    override fun clearState() { seen.clear(); alerted.clear() }
    override fun detect(event: SensorEvent): Finding? {
        val ssid = event.data.getValue("ssid").jsonPrimitive.content
        val bssid = event.data.getValue("bssid").jsonPrimitive.content
        val auth = event.data["auth"].integer()!!
        if (ssid.isEmpty() || (ssid !in seen && seen.size >= maxSsids)) return null
        val aps = seen.getOrPut(ssid) { mutableMapOf() }
        if (bssid !in aps && aps.size >= maxApsPerSsid) return null
        aps[bssid] = auth
        if (aps.size <= 1 || 0L !in aps.values || aps.values.toSet().size <= 1 || !alerted.add(ssid)) return null
        return Finding("evil_twin", "high", "An open access point is copying the name of a secured network.",
            buildJsonObject { put("ssid", ssid); put("aps", JsonObject(aps.mapValues { JsonPrimitive(it.value) })) })
    }
}
