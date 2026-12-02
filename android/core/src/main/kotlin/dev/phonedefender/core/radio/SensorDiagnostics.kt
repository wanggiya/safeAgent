package dev.phonedefender.core.radio

/** Fixed labels only: no raw input or external exception messages in diagnostics. */
enum class SensorRejection {
    EMPTY_LINE, LINE_TOO_LONG, INVALID_UTF8, INVALID_EVENT, UNEXPECTED_SOURCE
}

sealed interface SensorDecodeResult {
    data class Valid(val event: SensorEvent) : SensorDecodeResult
    data class Rejected(val reason: SensorRejection, val detail: SensorValidationFailure? = null,
                        val syntaxStage: SyntaxStage? = null) : SensorDecodeResult
}

enum class SensorValidationFailure {
    JSON_SYNTAX, TOP_LEVEL_OBJECT, DUPLICATE_KEY, DEPTH_LIMIT, NODE_LIMIT,
    STRING_LIMIT, INVALID_UNICODE, INVALID_NUMBER, VERSION, TIMESTAMP, SOURCE,
    EVENT_TYPE, DATA_OBJECT, SEQUENCE, HELLO_FIELDS, AP_SSID, AP_BSSID, AP_AUTH,
    CHANNEL, AP_RSSI, RATE_VALUE, BLE_ADDRESS, BLE_RSSI, BLE_NAME, BLE_MANUFACTURER, BLE_SERVICES, MEASUREMENT
}

@kotlinx.serialization.Serializable
enum class SensorFindingKind {
    DEAUTH_FLOOD, BEACON_FLOOD, EVIL_TWIN, UNKNOWN;
    companion object {
        fun from(kind: String): SensorFindingKind = when (kind) {
            "deauth_flood" -> DEAUTH_FLOOD
            "beacon_flood" -> BEACON_FLOOD
            "evil_twin" -> EVIL_TWIN
            else -> UNKNOWN
        }
    }
}

/** One service run; opened ports and failed attempts are not successful recoveries. */
class SensorRecoveryTracker {
    private var active = false
    private var live = false
    private var hadLiveSession = false

    fun beginConnection() { active = true; live = false }
    fun endConnection() { active = false; live = false }
    fun firstValidEvent(): LiveTransition? {
        if (!active || live) return null
        live = true
        return (if (hadLiveSession) LiveTransition.RECOVERED else LiveTransition.INITIAL).also { hadLiveSession = true }
    }
    enum class LiveTransition { INITIAL, RECOVERED }
}
