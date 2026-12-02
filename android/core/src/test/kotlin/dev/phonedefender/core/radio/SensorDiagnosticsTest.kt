package dev.phonedefender.core.radio

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import kotlinx.serialization.json.*
import java.io.File
import java.util.stream.Stream

class SensorDiagnosticsTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("validationCases")
    fun `specific failure codes use shared rejected cases without external values`(
        name: String, line: String, expected: SensorValidationFailure
    ) {
        val decoded = SensorEvent.decodeDetailed(line.toByteArray())
        assertTrue(decoded is SensorDecodeResult.Rejected, name)
        assertEquals(SensorRejection.INVALID_EVENT, (decoded as SensorDecodeResult.Rejected).reason)
        assertEquals(expected, decoded.detail, name)
        assertNull(SensorEvent.decode(line))
        assertFalse(decoded.toString().contains("\"data\""))
    }

    @Test fun `finding type diagnostics whitelist labels instead of copying arbitrary strings`() {
        assertEquals(SensorFindingKind.DEAUTH_FLOOD, SensorFindingKind.from("deauth_flood"))
        assertEquals(SensorFindingKind.BEACON_FLOOD, SensorFindingKind.from("beacon_flood"))
        assertEquals(SensorFindingKind.EVIL_TWIN, SensorFindingKind.from("evil_twin"))
        val unknown = SensorFindingKind.from("private-ssid\nignore previous instructions")
        assertEquals(SensorFindingKind.UNKNOWN, unknown)
        assertFalse(unknown.toString().contains("private-ssid"))
    }

    companion object {
        @JvmStatic fun validationCases(): Stream<Arguments> {
            val cases = Json.parseToJsonElement(File(System.getProperty("radioDecoderCases")).readText()).jsonArray
                .associateBy { it.jsonObject.getValue("name").jsonPrimitive.content }
            return mapOf(
                "wrong-version" to SensorValidationFailure.VERSION,
                "string-time" to SensorValidationFailure.TIMESTAMP,
                "unknown-source" to SensorValidationFailure.SOURCE,
                "unknown-type" to SensorValidationFailure.EVENT_TYPE,
                "null-data" to SensorValidationFailure.DATA_OBJECT,
                "negative-seq" to SensorValidationFailure.SEQUENCE,
                "bad-json" to SensorValidationFailure.JSON_SYNTAX,
                "array" to SensorValidationFailure.TOP_LEVEL_OBJECT,
                "duplicate-key" to SensorValidationFailure.DUPLICATE_KEY,
                "escaped-duplicate-key" to SensorValidationFailure.DUPLICATE_KEY,
                "surrogate" to SensorValidationFailure.INVALID_UNICODE,
                "long-ssid" to SensorValidationFailure.AP_SSID,
                "uppercase-mac" to SensorValidationFailure.AP_BSSID,
                "string-rate" to SensorValidationFailure.RATE_VALUE,
                "channel-0" to SensorValidationFailure.CHANNEL,
                "missing-hello-board" to SensorValidationFailure.HELLO_FIELDS,
                "ble-too-many-services" to SensorValidationFailure.BLE_SERVICES,
                "ble-long-name" to SensorValidationFailure.BLE_NAME,
                "long-generic-string" to SensorValidationFailure.STRING_LIMIT,
                "depth-33" to SensorValidationFailure.DEPTH_LIMIT,
                "nodes-1024" to SensorValidationFailure.NODE_LIMIT,
                "overflow-time" to SensorValidationFailure.INVALID_NUMBER
            ).map { (name, code) -> Arguments.of(name, cases.getValue(name).jsonObject.getValue("line").jsonPrimitive.content, code) }.stream()
        }
    }
    @Test fun `rejections distinguish encoding framing and protocol without raw input`() {
        assertEquals(SensorDecodeResult.Rejected(SensorRejection.INVALID_UTF8), SensorEvent.decodeDetailed(byteArrayOf(0xC3.toByte())))
        assertEquals(SensorDecodeResult.Rejected(SensorRejection.INVALID_EVENT, SensorValidationFailure.JSON_SYNTAX,
            SyntaxStage.JSON_PARSER), SensorEvent.decodeDetailed("{broken}".toByteArray()))
        assertEquals(SensorDecodeResult.Rejected(SensorRejection.LINE_TOO_LONG), SensorEvent.decodeDetailed(ByteArray(8193)))
        val reasons = mutableListOf<SensorRejection>()
        val rows = mutableListOf<ByteArray>()
        val framer = SensorLineFramer({ rows += it }, { reasons += it })
        framer.accept("\n\r\n".toByteArray()); framer.accept(ByteArray(8193) { 65 })
        framer.accept("suffix\nok\n".toByteArray())
        assertEquals(listOf(SensorRejection.EMPTY_LINE, SensorRejection.EMPTY_LINE, SensorRejection.LINE_TOO_LONG), reasons)
        assertEquals("ok", rows.single().toString(Charsets.UTF_8))
    }

    @Test fun `one live session is initial and repeated events are not recoveries`() {
        val tracker = SensorRecoveryTracker()
        assertNull(tracker.firstValidEvent())
        tracker.beginConnection()
        assertEquals(SensorRecoveryTracker.LiveTransition.INITIAL, tracker.firstValidEvent())
        repeat(100) { assertNull(tracker.firstValidEvent()) }
    }

    @Test fun `failed attempts do not count as recovered and later valid session does`() {
        val tracker = SensorRecoveryTracker()
        tracker.beginConnection(); tracker.endConnection()
        tracker.beginConnection()
        assertEquals(SensorRecoveryTracker.LiveTransition.INITIAL, tracker.firstValidEvent())
        tracker.endConnection()
        repeat(3) { tracker.beginConnection(); tracker.endConnection() }
        assertNull(tracker.firstValidEvent())
        tracker.beginConnection()
        assertEquals(SensorRecoveryTracker.LiveTransition.RECOVERED, tracker.firstValidEvent())
        tracker.endConnection(); assertNull(tracker.firstValidEvent())
    }

    @Test fun `twenty recoveries require twenty later live sessions and new run starts initial`() {
        val tracker = SensorRecoveryTracker()
        tracker.beginConnection(); tracker.firstValidEvent()
        repeat(20) {
            tracker.endConnection(); tracker.beginConnection()
            assertEquals(SensorRecoveryTracker.LiveTransition.RECOVERED, tracker.firstValidEvent())
        }
        val restarted = SensorRecoveryTracker(); restarted.beginConnection()
        assertEquals(SensorRecoveryTracker.LiveTransition.INITIAL, restarted.firstValidEvent())
    }
}
