package dev.phonedefender.storage

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomWorkflowStoreTest {
    @Test fun closeReopenAndFailedTransactionPreserveBudgetAndTimeline(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "test-" + UUID.randomUUID() + ".db"
        var database = WorkflowDatabase.open(context, name)
        try {
            val store = RoomWorkflowStore(database)
            val incident = StoredIncident(InvestigationContext("i", emptyList(), "v1"), Mode.SIMULATION, "epoch",
                modelCalls = 3).event(IncidentState.INCONCLUSIVE, "Test observation")
            store.transaction { data -> StoreChange(data.copy(incidents = mapOf("i" to incident)), Unit) }
            try {
                store.transaction<Unit> { data ->
                    // The transaction must not persist this candidate value.
                    data.copy(incidents = emptyMap())
                    error("Injected transaction failure")
                }
                fail("Expected failed transaction")
            } catch (_: StorageException) { }
            database.close()
            database = WorkflowDatabase.open(context, name)
            val reopened = RoomWorkflowStore(database).snapshot()
            assertEquals(3, reopened.incidents.getValue("i").modelCalls)
            assertEquals(incident.timeline, reopened.incidents.getValue("i").timeline)
            assertEquals(1, database.workflow().timeline("i").size)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun auditInsertFailureRollsBackSnapshotUpdate(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "test-" + UUID.randomUUID() + ".db"
        val database = WorkflowDatabase.open(context, name)
        try {
            // Force a primary-key conflict after the adapter has saved a candidate snapshot.
            database.workflow().append(listOf(TimelineRow("i", 1, "OBSERVED", "existing")))
            val store = RoomWorkflowStore(database)
            try {
                store.transaction { data ->
                    val incident = StoredIncident(InvestigationContext("i", emptyList(), "v1"), Mode.SIMULATION, "epoch")
                        .event(IncidentState.OBSERVED, "new")
                    StoreChange(data.copy(incidents = mapOf("i" to incident)), Unit)
                }
                fail("Expected audit conflict")
            } catch (_: StorageException) { }
            assertTrue(store.snapshot().incidents.isEmpty())
            assertEquals("existing", database.workflow().timeline("i").single().detail)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
