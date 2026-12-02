package dev.phonedefender.app.findings

import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.DefenderApplication
import dev.phonedefender.app.sensor.SensorStatusStore
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.*
import org.junit.Test

/** Run seed, externally force-stop/relaunch the app, then verify in a separate instrumentation process. */
class RadioHistoryRestartTest {
    @Test fun seedForProcessRestart(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        RadioFindings.clearExamples(); assertTrue(RadioFindings.flush())
        val finding = Finding("beacon_flood", "medium", "SIMULATION restart fixture", buildJsonObject { put("per_s", 250) })
        RadioFindings.record(context, finding, ObservationSource.SIMULATION, 0, 1000,
            StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS)))
        RadioFindings.record(context, finding, ObservationSource.SIMULATION, 0, 1001,
            StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED))
        assertTrue(RadioFindings.flush())
        val entry = RadioFindings.state.value.single { it.source == ObservationSource.SIMULATION }
        assertTrue(context.getSharedPreferences("a5-restart-fixture", 0).edit()
            .putString("epoch", RadioFindings.epoch).putLong("id", entry.id).commit())
        assertNotNull((context.applicationContext as DefenderApplication).radioHistory.find(RadioFindings.epoch, entry.id, System.currentTimeMillis()))
    }
    @Test fun verifyAfterExternalProcessRestart(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val marker = context.getSharedPreferences("a5-restart-fixture", 0)
        val oldEpoch = marker.getString("epoch", null) ?: error("Run seed first")
        val id = marker.getLong("id", -1)
        assertNotEquals(oldEpoch, RadioFindings.epoch)
        assertTrue(RadioFindings.state.value.isEmpty())
        assertFalse(SensorStatusStore.state.value.running)
        val saved = (context.applicationContext as DefenderApplication).radioHistory.find(oldEpoch, id, System.currentTimeMillis())!!
        assertEquals(2L, saved.observation.triggers)
        assertEquals(ObservationSource.SIMULATION, saved.observation.source)
        assertEquals(StreamQuality.DEGRADED, saved.observation.quality.state)
        assertTrue(StreamIssue.SEQUENCE_GAPS in saved.observation.quality.issues)
        // Leave this clearly-labelled saved example for manual inspection; no live finding is invented.
    }
}
