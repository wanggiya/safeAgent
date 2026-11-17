package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import kotlin.random.Random

/** Synthetic probes for established-session syntax rejections; no captured radio identifiers. */
class SensorEscapeProbeTest {
    private fun row(ssid: String): String = buildJsonObject {
        put("v", 1); put("ts", 100); put("src", "esp32"); put("type", "ap_seen")
        put("seq", 1)
        put("data", buildJsonObject {
            put("ssid", ssid); put("bssid", "00:11:22:33:44:55"); put("ch", 6)
            put("rssi", -50); put("auth", 3)
        })
    }.toString()

    @Test fun `all ASCII characters and equivalent JSON escapes remain data`() {
        val ascii = (0..127).map { it.toChar() }.joinToString("")
        val event = SensorEvent.decode(row(ascii))
        assertNotNull(event)
        assertEquals(ascii, event!!.data.getValue("ssid").jsonPrimitive.content)
        listOf("\\\"", "\\\\", "\\/", "\\b", "\\f", "\\n", "\\r", "\\t", "\\u0000", "\\u001b", "\\u003a").forEach { escaped ->
            val line = row("sentinel").replace("\"sentinel\"", "\"$escaped\"")
            assertNotNull(SensorEvent.decode(line), "Valid JSON escape $escaped")
        }
    }

    @Test fun `seeded escaped names survive arbitrary byte boundaries including split unicode`() {
        val random = Random(15112026)
        val tokens = listOf("a", "\"", "\\", ":", "{", "}", "[", "]", "\n", "\r", "\t", "\u0000", "é", "中", "😀")
        repeat(500) {
            val name = (0 until random.nextInt(1, 33)).joinToString("") { tokens[random.nextInt(tokens.size)] }
            val bytes = (row(name) + "\r\n").toByteArray(Charsets.UTF_8)
            val decoded = mutableListOf<SensorEvent>()
            val framer = SensorLineFramer({ line ->
                val event = SensorEvent.decodeDetailed(line)
                assertTrue(event is SensorDecodeResult.Valid, "Valid synthetic row rejected: $event")
                decoded += (event as SensorDecodeResult.Valid).event
            }, { fail("Synthetic bounded row rejected by framer: $it") })
            var position = 0
            while (position < bytes.size) {
                val length = minOf(random.nextInt(1, 32), bytes.size - position)
                framer.accept(bytes.copyOfRange(position, position + length)); position += length
            }
            assertEquals(name, decoded.single().data.getValue("ssid").jsonPrimitive.content)
        }
    }

    @Test fun `truncation and raw newline remain invalid rather than relaxed`() {
        val valid = row("synthetic-name")
        val truncated = SensorEvent.decodeDetailed(valid.dropLast(1))
        assertEquals(SensorDecodeResult.Rejected(SensorRejection.INVALID_EVENT, SensorValidationFailure.JSON_SYNTAX,
            SyntaxStage.PREFLIGHT), truncated)
        val rows = mutableListOf<SensorDecodeResult>()
        val framer = SensorLineFramer({ rows += SensorEvent.decodeDetailed(it) }, {})
        framer.accept((row("sentinel").replace("sentinel", "broken\nname") + "\n").toByteArray())
        assertEquals(2, rows.size)
        assertTrue(rows.all { it is SensorDecodeResult.Rejected })
    }
}
