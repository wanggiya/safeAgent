package dev.phonedefender.app.findings

import dev.phonedefender.core.radio.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class RadioHistoryWriterTest {
    @Test fun overflowIsVisibleAndFlushDoesNotPretendLostWritesWereSaved(): Unit = runBlocking {
        val entered = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val saved = mutableListOf<Long>()
        val fake = object : RadioHistoryStore {
            override suspend fun save(epoch: String, observation: RadioObservation, nowMillis: Long) {
                entered.complete(Unit); release.await(); saved += observation.triggers
            }
            override suspend fun read(source: ObservationSource, nowMillis: Long, limit: Int) = RadioHistoryPage(emptyList(), 0, 0)
            override suspend fun find(epoch: String, id: Long, nowMillis: Long): SavedRadioObservation? = null
            override suspend fun clearSimulation() { }
        }
        val writer = RadioHistoryWriter { fake }
        val observation = RadioObservation(1, ObservationSource.SIMULATION, 0, SensorFindingKind.DEAUTH_FLOOD,
            0, 1, 1, NumericFindingEvidence(SensorFindingKind.DEAUTH_FLOOD, 6, listOf(15), 10, null),
            StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED))
        try {
            writer.save("12345678-1234-1234-1234-123456789abc", observation, 0)
            withTimeout(5000) { entered.await() }
            for (count in 2L..70L) writer.save("12345678-1234-1234-1234-123456789abc", observation.copy(triggers = count), count)
            assertTrue(writer.state.value.incomplete)
            release.complete(Unit)
            assertFalse(writer.flush())
            assertEquals(0, writer.state.value.pending)
            assertEquals(65, saved.size); assertEquals(65L, saved.last())
        } finally { release.complete(Unit); writer.close() }
    }
}
