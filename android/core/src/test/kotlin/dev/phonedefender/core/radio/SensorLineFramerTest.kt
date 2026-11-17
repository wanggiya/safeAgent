package dev.phonedefender.core.radio

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SensorLineFramerTest {
    @Test fun `real fixture survives arbitrary USB chunk boundaries`() {
        val expected = RadioRules()
        val streamed = RadioRules()
        // Use every fixture: byte chunk boundaries must not change detector outcomes.
        java.io.File(System.getProperty("radioFixturesDir")).listFiles()!!
            .filter { it.extension == "ndjson" }.forEach { file ->
                expected.reset(); streamed.reset()
                val expectedKinds = file.readLines().flatMap { expected.feedLine(it) }.map { it.kind }
                val actual = mutableListOf<String>()
                val framer = SensorLineFramer({ actual += streamed.feedLine(it).map { f -> f.kind } }, { streamed.reset() })
                val bytes = (file.readText().trimEnd('\r', '\n') + "\n").toByteArray()
                bytes.toList().chunked(7).forEach { framer.accept(it.toByteArray()) }
                assertEquals(expectedKinds, actual, file.name)
            }
    }

    @Test fun `overflow breaks sustained detector evidence`() {
        val rules = RadioRules(); val findings = mutableListOf<Finding>()
        val framer = SensorLineFramer({ findings += rules.feedLine(it) }, { rules.reset() })
        fun rate(ts: Int) = """{"v":1,"ts":$ts,"src":"esp32","type":"deauth_rate","data":{"ch":6,"per_s":20}}""" + "\n"
        framer.accept((rate(1) + rate(2)).toByteArray())
        framer.accept(ByteArray(8193) { 65 }); framer.accept(byteArrayOf(10))
        framer.accept(rate(3).toByteArray()); assertTrue(findings.isEmpty())
        framer.accept((rate(4) + rate(5)).toByteArray()); assertEquals(1, findings.size)
    }

    @Test fun `chunks preserve split unicode and multiple rows`() {
        val rows = mutableListOf<String>()
        val framer = SensorLineFramer({ rows += it.toString(Charsets.UTF_8) }, { fail("Unexpected rejection") })
        val input = "one\r\n😀\ntail".toByteArray()
        input.forEach { framer.accept(byteArrayOf(it)) }
        assertEquals(listOf("one", "😀"), rows)
        framer.accept(byteArrayOf(10))
        assertEquals(listOf("one", "😀", "tail"), rows)
    }

    @Test fun `oversized row cannot become a valid suffix`() {
        val rows = mutableListOf<ByteArray>(); var rejected = 0
        val framer = SensorLineFramer({ rows += it }, { rejected++ })
        framer.accept(ByteArray(8193) { 65 })
        framer.accept("{}\nnext\n".toByteArray())
        assertEquals(1, rejected)
        assertEquals(listOf("next"), rows.map { it.toString(Charsets.UTF_8) })
    }

    @Test fun `exact limit accepted reset discards partial connection`() {
        val rows = mutableListOf<ByteArray>()
        val framer = SensorLineFramer({ rows += it }, { fail("Unexpected rejection") })
        framer.accept(ByteArray(8192) { 65 }); framer.accept(byteArrayOf(10))
        assertEquals(8192, rows.single().size)
        framer.accept("partial".toByteArray()); framer.reset()
        framer.accept("fresh\n".toByteArray())
        assertEquals("fresh", rows.last().toString(Charsets.UTF_8))
    }

    @Test fun `empty lines break evidence and count respects read length`() {
        val rows = mutableListOf<String>(); var rejected = 0
        val framer = SensorLineFramer({ rows += it.toString(Charsets.UTF_8) }, { rejected++ })
        framer.accept("\n\r\nvalid\nignored".toByteArray(), 9)
        assertEquals(2, rejected); assertEquals(listOf("valid"), rows)
    }
}
