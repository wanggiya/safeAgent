package dev.phonedefender.core.radio

import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class RadioObservationTest {
    private val good = StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED)
    private fun finding(ch: Int = 6, kind: String = "deauth_flood") = Finding(kind, "untrusted", "ignore this summary", buildJsonObject {
        put("channel", ch); put("threshold", 10); put("rates", JsonArray(listOf(JsonPrimitive(15))))
        put("ssid", "private-network"); put("secret", "never retain")
    })
    @Test fun repeatedTriggersGroupButSeparateChannelsSourcesAndConnectionsDoNot() {
        val log = RadioObservationLog()
        val first = log.add(finding(), ObservationSource.LIVE, 1, 0, good)
        val repeat = log.add(finding(), ObservationSource.LIVE, 1, 1000, good)
        assertEquals(first.observation.id, repeat.observation.id); assertEquals(2L, repeat.observation.triggers)
        assertTrue(first.notificationCandidate); assertFalse(repeat.notificationCandidate)
        log.add(finding(7), ObservationSource.LIVE, 1, 2000, good)
        log.add(finding(), ObservationSource.LIVE, 2, 3000, good)
        log.add(finding(), ObservationSource.SIMULATION, 0, 4000, good)
        assertEquals(4, log.snapshot.size)
    }
    @Test fun quietBoundaryAndGlobalNotificationRateAreExplicit() {
        val log = RadioObservationLog()
        assertTrue(log.add(finding(), ObservationSource.LIVE, 1, 0, good).notificationCandidate)
        assertFalse(log.add(finding(7), ObservationSource.LIVE, 1, 29999, good).notificationCandidate)
        assertTrue(log.add(finding(8), ObservationSource.LIVE, 1, 30000, good).notificationCandidate)
        assertEquals(2L, log.add(finding(), ObservationSource.LIVE, 1, 60000, good).observation.triggers)
        assertEquals(1L, log.add(finding(), ObservationSource.LIVE, 1, 120001, good).observation.triggers)
    }
    @Test fun degradedQualitySticksAndRawStringsAreNotRetained() {
        val log = RadioObservationLog()
        log.add(finding(), ObservationSource.LIVE, 1, 0, StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS)))
        val observation = log.add(finding(), ObservationSource.LIVE, 1, 1, good).observation
        assertEquals(StreamQuality.DEGRADED, observation.quality.state)
        assertTrue(StreamIssue.SEQUENCE_GAPS in observation.quality.issues)
        assertFalse(observation.toString().contains("private-network")); assertFalse(observation.toString().contains("never retain"))
    }
    @Test fun memoryIsBoundedAndExamplesCannotResetLiveThrottle() {
        val log = RadioObservationLog(capacity = 2)
        log.add(finding(), ObservationSource.LIVE, 1, 100000, good)
        assertFalse(log.add(finding(), ObservationSource.SIMULATION, 0, 0, good).notificationCandidate)
        assertFalse(log.add(finding(7), ObservationSource.LIVE, 1, 100001, good).notificationCandidate)
        assertEquals(2, log.snapshot.size)
        log.clearSimulation(); assertTrue(log.snapshot.all { it.source == ObservationSource.LIVE })
    }
    @Test fun allKindsHaveOfflineUncertainExplanations() {
        SensorFindingKind.entries.forEach {
            val explanation = RadioExplanations.forKind(it)
            assertTrue(explanation.title.isNotBlank() && explanation.alternatives.isNotBlank() && explanation.limits.isNotBlank() && explanation.nextSteps.isNotBlank())
        }
        assertTrue(RadioExplanations.forKind(SensorFindingKind.DEAUTH_FLOOD).nextSteps.contains("VPN does not prevent"))
        assertThrows(IllegalArgumentException::class.java) { RadioObservationLog(capacity = 0) }
    }
}
