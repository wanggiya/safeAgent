package dev.phonedefender.core.radio

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SensorMeasurementTest {
    @Test fun numericTelemetrySeparatesMeasuredLegacyAndFirmwareTotals() {
        val telemetry = SensorTelemetry()
        fun feed(type: String, data: String) = telemetry.observe(SensorEvent.decode(
            """{"v":1,"ts":1000,"src":"sim","type":"$type","data":$data}""")!!)
        feed("deauth_rate", """{"ch":6,"per_s":10,"measurement":{"window_ms":3000,"count":30,"deauth_count":20,"disassoc_count":10}}""")
        assertEquals(1L, telemetry.snapshot.measuredRateSamples)
        assertEquals(3000L, telemetry.snapshot.lastWindowMillis)
        assertEquals(20L, telemetry.snapshot.lastDeauthenticationCount)
        assertEquals(10L, telemetry.snapshot.lastDisassociationCount)
        feed("heartbeat", """{"diagnostics":{"rx_invalid":2,"rx_other_channel":3,"paused_ms":2500,"discarded_windows":1,"tx_oversize":0,"tx_backpressure":4,"tx_short_write":0,"channel_errors":0},"private_extra":"must not be retained"}""")
        assertEquals(2500L, telemetry.snapshot.firmwareDiagnostics["paused_ms"])
        assertFalse(telemetry.snapshot.report().contains("private_extra"))
        assertFalse(telemetry.snapshot.report().contains("must not be retained"))
        feed("deauth_rate", """{"ch":6,"per_s":10}""")
        assertEquals(1L, telemetry.snapshot.legacyRateSamples)
        assertNull(telemetry.snapshot.lastWindowMillis)
        assertNull(telemetry.snapshot.lastDeauthenticationCount)
        feed("heartbeat", "{}")
        assertTrue(telemetry.snapshot.firmwareDiagnostics.isEmpty())
    }
}
