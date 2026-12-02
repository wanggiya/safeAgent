package dev.phonedefender.core.radio

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import kotlinx.serialization.json.*

/** A bounded protocol-v1 event. External strings remain untrusted data, never prompt instructions. */
class SensorEvent private constructor(
    val ts: Double, val src: String, val type: String, val data: JsonObject, val seq: Long?
) {
    override fun toString() = "SensorEvent(type=$type, src=$src, data=<untrusted>)"

    companion object {
        const val MAX_LINE_BYTES = 8192
        private const val MAX_DEPTH = 32
        private const val MAX_NODES = 1024
        private val json = Json
        private val integer = Regex("-?(0|[1-9][0-9]*)")
        private val number = Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")
        private val mac = Regex("[0-9a-f]{2}(:[0-9a-f]{2}){5}")
        private val types = setOf("hello", "heartbeat", "ap_seen", "deauth_rate", "beacon_rate", "ble_seen", "ack", "error")

        fun decode(bytes: ByteArray): SensorEvent? = (decodeDetailed(bytes) as? SensorDecodeResult.Valid)?.event

        fun decodeDetailed(bytes: ByteArray): SensorDecodeResult {
            if (bytes.size > MAX_LINE_BYTES) return SensorDecodeResult.Rejected(SensorRejection.LINE_TOO_LONG)
            return try {
                decodeDetailed(Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString())
            } catch (_: java.nio.charset.CharacterCodingException) { SensorDecodeResult.Rejected(SensorRejection.INVALID_UTF8) }
        }

        fun decode(line: String): SensorEvent? = (decodeDetailed(line) as? SensorDecodeResult.Valid)?.event

        fun decodeDetailed(line: String): SensorDecodeResult {
            if (line.length > MAX_LINE_BYTES || line.toByteArray(Charsets.UTF_8).size > MAX_LINE_BYTES)
                return SensorDecodeResult.Rejected(SensorRejection.LINE_TOO_LONG)
            var stage = SyntaxStage.PREFLIGHT
            fun invalid(detail: SensorValidationFailure) = SensorDecodeResult.Rejected(SensorRejection.INVALID_EVENT, detail,
                if (detail == SensorValidationFailure.JSON_SYNTAX) stage else null)
            return try {
                preflight(line)
                stage = SyntaxStage.JSON_PARSER
                val root = json.parseToJsonElement(line) as? JsonObject ?: return invalid(SensorValidationFailure.TOP_LEVEL_OBJECT)
                stage = SyntaxStage.VALIDATION
                bounded(root)
                if (root["v"].integer() != 1L) return invalid(SensorValidationFailure.VERSION)
                val ts = (root["ts"] as? JsonPrimitive)?.takeUnless { it.isString }?.doubleOrNull
                    ?.takeIf { it.isFinite() && it >= 0 } ?: return invalid(SensorValidationFailure.TIMESTAMP)
                val src = root["src"].string()?.takeIf { it in setOf("esp32", "phone", "sim") } ?: return invalid(SensorValidationFailure.SOURCE)
                val type = root["type"].string()?.takeIf { it in types } ?: return invalid(SensorValidationFailure.EVENT_TYPE)
                val data = root["data"] as? JsonObject ?: return invalid(SensorValidationFailure.DATA_OBJECT)
                val seq = if ("seq" in root) root["seq"].integer()?.takeIf { it >= 0 } ?: return invalid(SensorValidationFailure.SEQUENCE) else null
                fun has(vararg keys: String) = keys.all { it in data }
                fun int(key: String) = data[key].integer()
                fun channel() = int("ch")?.let { it in 1..196 } == true
                val failure = when (type) {
                    "hello" -> if (has("fw", "board")) null else SensorValidationFailure.HELLO_FIELDS
                    "ap_seen" -> when {
                        data["ssid"].string()?.let { it.codePointCount(0, it.length) <= 128 } != true -> SensorValidationFailure.AP_SSID
                        data["bssid"].string()?.matches(mac) != true -> SensorValidationFailure.AP_BSSID
                        int("auth") == null -> SensorValidationFailure.AP_AUTH
                        !channel() -> SensorValidationFailure.CHANNEL
                        int("rssi") == null -> SensorValidationFailure.AP_RSSI
                        else -> null
                    }
                    "deauth_rate", "beacon_rate" -> when {
                        int("per_s")?.let { it >= 0 } != true -> SensorValidationFailure.RATE_VALUE
                        !channel() -> SensorValidationFailure.CHANNEL
                        else -> null
                    }
                    "ble_seen" -> when {
                        data["addr"].string() == null -> SensorValidationFailure.BLE_ADDRESS
                        int("rssi") == null -> SensorValidationFailure.BLE_RSSI
                        "name" in data && data["name"].string()?.let { it.codePointCount(0, it.length) <= 64 } != true -> SensorValidationFailure.BLE_NAME
                        "mfg_id" in data && int("mfg_id") == null -> SensorValidationFailure.BLE_MANUFACTURER
                        "svc" in data && (data["svc"] as? JsonArray)?.let { it.size <= 16 && it.all { v -> v.string() != null } } != true -> SensorValidationFailure.BLE_SERVICES
                        else -> null
                    }
                    else -> null
                }
                if (failure != null) invalid(failure)
                else if (!SensorMeasurement.valid(type, data)) invalid(SensorValidationFailure.MEASUREMENT)
                else SensorDecodeResult.Valid(SensorEvent(ts, src, type, data, seq))
            } catch (failure: InvalidEvent) { invalid(failure.detail)
            } catch (_: IllegalArgumentException) { invalid(SensorValidationFailure.JSON_SYNTAX) }
        }

        private class InvalidEvent(val detail: SensorValidationFailure) : IllegalArgumentException()
        private fun reject(detail: SensorValidationFailure): Nothing = throw InvalidEvent(detail)

        internal fun JsonElement?.integer(): Long? = (this as? JsonPrimitive)
            ?.takeIf { !it.isString && integer.matches(it.content) }?.longOrNull
        private fun JsonElement?.string(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

        // Bound depth before calling the JSON parser; reject ambiguous duplicate object keys.
        private fun preflight(raw: String) {
            val stack = mutableListOf<Pair<Char, MutableSet<String>>>()
            var i = 0
            while (i < raw.length) {
                when (val c = raw[i]) {
                    '{', '[' -> { stack.add(c to mutableSetOf()); if (stack.size > MAX_DEPTH) reject(SensorValidationFailure.DEPTH_LIMIT) }
                    '}', ']' -> if (stack.isEmpty() || stack.removeAt(stack.lastIndex).first != if (c == '}') '{' else '[') reject(SensorValidationFailure.JSON_SYNTAX)
                    '"' -> {
                        val start = i++
                        while (i < raw.length && raw[i] != '"') { if (raw[i] == '\\') i++; i++ }
                        if (i >= raw.length) reject(SensorValidationFailure.JSON_SYNTAX)
                        var next = i + 1
                        while (next < raw.length && raw[next].isWhitespace()) next++
                        if (next < raw.length && raw[next] == ':' && stack.lastOrNull()?.first == '{') {
                            val key = json.parseToJsonElement(raw.substring(start, i + 1)).jsonPrimitive.content
                            if (!stack.last().second.add(key)) reject(SensorValidationFailure.DUPLICATE_KEY)
                        }
                    }
                }
                i++
            }
            if (stack.isNotEmpty()) reject(SensorValidationFailure.JSON_SYNTAX)
        }

        private fun bounded(root: JsonElement): Boolean {
            var nodes = 0
            fun validString(s: String): Boolean {
                if (s.codePointCount(0, s.length) > 1024) reject(SensorValidationFailure.STRING_LIMIT)
                var i = 0
                while (i < s.length) {
                    val c = s[i++]
                    if (c.isHighSurrogate()) { if (i >= s.length || !s[i++].isLowSurrogate()) reject(SensorValidationFailure.INVALID_UNICODE) }
                    else if (c.isLowSurrogate()) reject(SensorValidationFailure.INVALID_UNICODE)
                }
                return true
            }
            fun visit(value: JsonElement): Boolean {
                if (++nodes > MAX_NODES) reject(SensorValidationFailure.NODE_LIMIT)
                return when (value) {
                    is JsonObject -> value.all { (key, v) -> validString(key) && visit(v) }
                    is JsonArray -> value.all { visit(it) }
                    is JsonPrimitive -> if (value.isString) validString(value.content) else
                        value == JsonNull || value.content in setOf("true", "false") ||
                            (number.matches(value.content) && value.doubleOrNull?.isFinite() == true) || reject(SensorValidationFailure.INVALID_NUMBER)
                }
            }
            return visit(root)
        }
    }
}
