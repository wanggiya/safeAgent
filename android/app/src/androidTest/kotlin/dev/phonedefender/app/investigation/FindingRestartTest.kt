package dev.phonedefender.app.investigation

import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.DefenderApplication
import dev.phonedefender.core.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** Run after FindingWorkflowUiTest and an external force-stop. */
class FindingRestartTest {
    @Test fun completedAuditSurvivesWithoutResubmittingWork(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val marker = context.getSharedPreferences("a6-test", 0)
        assertNotEquals(marker.getString("epoch", null), RuntimeEpoch.current)
        val workflow = (context.applicationContext as DefenderApplication).findings
        val saved = workflow.history().single { it.context.incidentId == marker.getString("case", null) }
        assertEquals(IncidentState.CLOSED_NO_ACTION, saved.state)
        assertEquals(5, saved.timeline.size); assertEquals(0, saved.modelCalls); assertNull(saved.actionId)
        assertEquals(0, workflow.state.value.pending); assertEquals(0L, workflow.state.value.completed)
        assertEquals(FindingQueueState(), workflow.state.value)
    }
}
