package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SensorTelemetryTest {
    private fun event(ts: Int, seq: Long? = null) = SensorEvent.decode(
        """{"v":1,"ts":$ts,"src":"esp32","type":"deauth_rate","data":{"ch":6,"per_s":15}${seq?.let { ",\"seq\":$it" } ?: ""}}"""
    )!!

    @Test fun `gaps duplicates older seq and reset follow separate baselines`() {
        val stats = SensorTelemetry()
        stats.observe(event(1, 1)); stats.observe(event(2, 4))
        stats.observe(event(2, 4)); stats.observe(event(3, 2))
        stats.observe(event(4, 5)); stats.observe(event(0, 0))
        assertEquals(2L, stats.snapshot.sequenceGaps)
        assertEquals(1L, stats.snapshot.duplicateSequence)
        assertEquals(1L, stats.snapshot.olderSequence)
        assertEquals(1L, stats.snapshot.clockRollbacks)
        assertEquals(4L, stats.snapshot.deauthSamples)
        assertEquals(15L, stats.snapshot.maximumDeauthCount)
        assertEquals(6, stats.snapshot.lastDeauthChannel)
    }

    @Test fun `missing seq and new connection do not invent a gap`() {
        val stats = SensorTelemetry()
        stats.observe(event(1, 1)); stats.observe(event(2)); stats.observe(event(3, 100))
        assertEquals(1L, stats.snapshot.missingSequence)
        assertEquals(0L, stats.snapshot.sequenceGaps)
        val fresh = SensorTelemetry(); fresh.observe(event(4, 200))
        assertEquals(0L, fresh.snapshot.sequenceGaps)
    }

    @Test fun `radio finding evidence reports numeric trigger but no identifiers`() {
        val rules = RadioRules()
        val findings = (1..3).flatMap { rules.feed(event(it, it.toLong())) }
        val safe = NumericFindingEvidence.from(findings.single())
        assertEquals(listOf(15L, 15L, 15L), safe.rates)
        assertEquals(10L, safe.threshold); assertEquals(6, safe.channel)
        val privateFinding = Finding("evil_twin", "high", "private-network", buildJsonObject {
            put("ssid", "private-network"); put("aps", buildJsonObject { put("aa:bb:cc:dd:ee:ff", 0); put("11:22:33:44:55:66", 3) })
        })
        val result = NumericFindingEvidence.from(privateFinding)
        assertEquals(2, result.accessPointCount)
        assertFalse(result.toString().contains("private-network"))
        assertFalse(result.report().contains("aa:bb"))
    }

    @Test fun `numeric extraction bounds arrays and does not coerce string values`() {
        val finding = Finding("deauth_flood", "high", "untrusted", buildJsonObject {
            put("channel", "6"); put("threshold", -1)
            put("rates", JsonArray(List(100) { JsonPrimitive(10) }))
        })
        val safe = NumericFindingEvidence.from(finding)
        assertNull(safe.channel); assertNull(safe.threshold); assertEquals(16, safe.rates.size)
        assertFalse(safe.report().contains("untrusted"))
    }
}
