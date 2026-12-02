package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import dev.phonedefender.core.radio.SensorEvent.Companion.integer

/** Additive v1 profile: legacy events remain accepted, present metadata must be consistent. */
internal object SensorMeasurement {
    private const val U32 = 4294967295L
    val diagnosticKeys = listOf("rx_invalid", "rx_other_channel", "paused_ms", "discarded_windows",
        "tx_oversize", "tx_backpressure", "tx_short_write", "channel_errors")
    fun valid(type: String, data: JsonObject): Boolean {
        if (type in setOf("deauth_rate", "beacon_rate") && "measurement" in data) {
            val m = data["measurement"] as? JsonObject ?: return false
            val duration = m["window_ms"].integer()?.takeIf { it in 1..U32 } ?: return false
            val count = m["count"].integer()?.takeIf { it in 0..U32 } ?: return false
            if (data["per_s"].integer() != count * 1000 / duration) return false
            if (type == "deauth_rate") {
                val d = m["deauth_count"].integer()?.takeIf { it in 0..U32 } ?: return false
                val a = m["disassoc_count"].integer()?.takeIf { it in 0..U32 } ?: return false
                if (d + a != count) return false
            } else if ("deauth_count" in m || "disassoc_count" in m) return false
        }
        if (type == "heartbeat" && "diagnostics" in data) {
            val diagnostics = data["diagnostics"] as? JsonObject ?: return false
            if (!diagnosticKeys.all { key -> diagnostics[key].integer()?.let {
                it >= 0 && (key == "paused_ms" || it <= U32)
            } == true }) return false
        }
        return true
    }
}
