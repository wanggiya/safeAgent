package dev.phonedefender.core.radio

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class RadioHistoryCodecTest {
    private fun observation(source: ObservationSource = ObservationSource.LIVE) = RadioObservation(
        1, source, 1, SensorFindingKind.DEAUTH_FLOOD, 1000, 2000, 2,
        NumericFindingEvidence(SensorFindingKind.DEAUTH_FLOOD, 6, listOf(15, 14, 13), 10, null),
        StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS)))

    @Test fun roundTripPreservesSourceCountsEvidenceAndDegradedQuality() {
        ObservationSource.entries.forEach { source ->
            val original = observation(source)
            assertEquals(original, RadioHistoryCodec.decode(RadioHistoryCodec.encode(original)))
        }
    }
    @Test fun corruptUnknownVersionsAndUnknownFieldsAreUnreadable() {
        val payload = RadioHistoryCodec.encode(observation())
        assertNull(RadioHistoryCodec.decode(payload.replace("\"version\":1", "\"version\":2")))
        assertNull(RadioHistoryCodec.decode(payload.replace("LIVE", "REMOTE")))
        assertNull(RadioHistoryCodec.decode(payload.dropLast(1) + ",\"ssid\":\"do not retain\"}"))
        assertNull(RadioHistoryCodec.decode(payload.dropLast(2)))
        assertNull(RadioHistoryCodec.decode("x".repeat(4097)))
    }
    @Test fun invalidNumericEvidenceAndIdentityCannotBeSaved() {
        val original = observation()
        listOf(original.copy(connection = 0), original.copy(firstMillis = 3000), original.copy(triggers = 0),
            original.copy(evidence = original.evidence.copy(channel = 197)),
            original.copy(evidence = original.evidence.copy(rates = List(17) { 1L })),
            original.copy(quality = StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED, setOf(StreamIssue.REJECTED_ROWS))))
            .forEach { invalid -> assertThrows(IllegalArgumentException::class.java) { RadioHistoryCodec.encode(invalid) } }
    }
    @Test fun epochsAreBoundedAndNotExternalFilePaths() {
        assertTrue(RadioHistoryPolicy.validEpoch("12345678-1234-1234-1234-123456789abc"))
        assertFalse(RadioHistoryPolicy.validEpoch("../../other.db"))
        assertFalse(RadioHistoryPolicy.validEpoch("x".repeat(4096)))
    }
}
