package dev.phonedefender.storage

import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.withTransaction
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class RoomRadioHistoryTest {
    private val epoch = "12345678-1234-1234-1234-123456789abc"
    private val now = 2_000_000_000L
    private fun observation(id: Long = 1, source: ObservationSource = ObservationSource.LIVE, triggers: Long = 1) = RadioObservation(
        id, source, 1, SensorFindingKind.DEAUTH_FLOOD, 1000, 1000 + triggers, triggers,
        NumericFindingEvidence(SensorFindingKind.DEAUTH_FLOOD, 6, listOf(15, 16, 17), 10, null),
        StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS)))

    @Test fun upsertReopenAndDistinctEpochsRetainCountsSourceAndQuality(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "a5-${UUID.randomUUID()}.db"
        var db = WorkflowDatabase.open(context, name)
        try {
            var store = RoomRadioHistory(db)
            store.save(epoch, observation(), now)
            store.save(epoch, observation(triggers = 3), now + 100)
            store.save(epoch, observation(triggers = 2), now + 200) // Late update must not roll back the count.
            val other = UUID.randomUUID().toString()
            store.save(other, observation(source = ObservationSource.SIMULATION), now + 100)
            db.close(); db = WorkflowDatabase.open(context, name); store = RoomRadioHistory(db)
            val saved = store.find(epoch, 1, now + 300)!!
            assertEquals(3L, saved.observation.triggers)
            assertEquals(now, saved.firstSavedAtMillis); assertEquals(now + 100, saved.lastSavedAtMillis)
            assertEquals(StreamQuality.DEGRADED, saved.observation.quality.state)
            assertEquals(1, store.read(ObservationSource.LIVE, now + 300).entries.size)
            assertEquals(1, store.read(ObservationSource.SIMULATION, now + 300).entries.size)
            store.clearSimulation()
            assertEquals(0, store.read(ObservationSource.SIMULATION, now + 300).total)
            assertEquals(1, store.read(ObservationSource.LIVE, now + 300).total)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun retentionIsAtomicBoundedAndDoesNotTouchWorkflowRows(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "a5-${UUID.randomUUID()}.db"; val db = WorkflowDatabase.open(context, name)
        try {
            val store = RoomRadioHistory(db)
            db.workflow().save(SnapshotRow(revision = 9, json = "unchanged fixture"))
            val simulatedEpoch = UUID.nameUUIDFromBytes("simulation".toByteArray()).toString()
            db.withTransaction {
                for (id in 1L..505L) db.radioHistory().put(RadioHistoryRow(epoch, id, "LIVE", now + id, now + id, RadioHistoryCodec.encode(observation(id))))
                for (id in 1L..55L) db.radioHistory().put(RadioHistoryRow(simulatedEpoch, id, "SIMULATION", now + id, now + id, RadioHistoryCodec.encode(observation(id, ObservationSource.SIMULATION))))
            }
            store.save(epoch, observation(506), now + 506)
            assertEquals(500, db.radioHistory().count("LIVE"))
            assertEquals(50, db.radioHistory().count("SIMULATION"))
            assertEquals(0, store.read(ObservationSource.LIVE, now + RadioHistoryPolicy.MAX_AGE_MILLIS + 1000).total)
            assertEquals("unchanged fixture", db.workflow().load()!!.json)
        } finally { db.close(); context.deleteDatabase(name) }
    }

    @Test fun corruptAndOversizedPayloadsAreReportedWithoutRendering(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "a5-${UUID.randomUUID()}.db"; val db = WorkflowDatabase.open(context, name)
        try {
            val store = RoomRadioHistory(db)
            db.radioHistory().put(RadioHistoryRow(epoch, 1, "LIVE", now, now, "not json"))
            db.radioHistory().put(RadioHistoryRow(epoch, 2, "LIVE", now, now, "x".repeat(4097)))
            val page = store.read(ObservationSource.LIVE, now)
            assertEquals(2, page.unreadable); assertTrue(page.entries.isEmpty())
            assertNull(store.find(epoch, 1, now))
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
