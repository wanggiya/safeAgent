package dev.phonedefender.app.investigation

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.DefenderApplication
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class InvestigationLinkTest {
    @get:Rule val compose = createEmptyComposeRule()
    private fun missingLink(id: String): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val workflow = (context.applicationContext as DefenderApplication).findings
        withTimeout(10000) { while (workflow.state.value.pending > 0) delay(20) }
        val count = workflow.history().size
        val completed = workflow.state.value.completed
        val intent = Intent(context, InvestigationsActivity::class.java).putExtra("case_id", id)
        ActivityScenario.launch<InvestigationsActivity>(intent).use { scenario ->
            compose.waitUntil(10000) { compose.onAllNodesWithTag("investigation-missing").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("investigations-count").assertTextEquals("Saved cases: 0")
            scenario.recreate()
            compose.waitUntil(10000) { compose.onAllNodesWithTag("investigation-missing").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("investigations-count").assertTextEquals("Saved cases: 0")
        }
        assertEquals(count, workflow.history().size)
        assertEquals(completed, workflow.state.value.completed)
    }
    @Test fun missingCaseDoesNotFallBackToAnotherCaseOrResubmit() = missingLink("finding-" + "0".repeat(64))
    @Test fun malformedLinkDoesNotShowUnrelatedHistory() = missingLink("untrusted".repeat(100))
}
