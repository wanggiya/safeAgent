package dev.phonedefender.storage

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class RadioHistoryMigrationTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), WorkflowDatabase::class.java)

    @Test fun migrateVersionOnePreservesExactWorkflowSnapshotAndTimeline(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "a5-migration-${UUID.randomUUID()}.db"
        val incident = StoredIncident(InvestigationContext("migration-fixture", emptyList(), "v1"),
            Mode.SIMULATION, "old-epoch", modelCalls = 3).event(IncidentState.INCONCLUSIVE, "existing audit")
        val snapshot = WorkflowSnapshot(revision = 7, incidents = mapOf("migration-fixture" to incident))
        val encoded = SnapshotCodec.encode(snapshot)
        helper.createDatabase(name, 1).apply {
            execSQL("INSERT INTO workflow_snapshot (id, revision, json) VALUES (?, ?, ?)", arrayOf(1, 7, encoded))
            execSQL("INSERT INTO timeline (incidentId, sequence, state, detail) VALUES (?, ?, ?, ?)",
                arrayOf("migration-fixture", 1, "INCONCLUSIVE", "existing audit"))
            close()
        }
        helper.runMigrationsAndValidate(name, 2, true, WorkflowDatabase.MIGRATION_1_2).close()
        val database = WorkflowDatabase.open(context, name)
        try {
            val row = database.workflow().load()!!
            assertEquals(7L, row.revision); assertEquals(encoded, row.json)
            assertEquals(snapshot, RoomWorkflowStore(database).snapshot())
            assertEquals(listOf(TimelineRow("migration-fixture", 1, "INCONCLUSIVE", "existing audit")), database.workflow().timeline("migration-fixture"))
            assertEquals(0, database.radioHistory().count("LIVE"))
        } finally { database.close(); context.deleteDatabase(name) }
    }
}
