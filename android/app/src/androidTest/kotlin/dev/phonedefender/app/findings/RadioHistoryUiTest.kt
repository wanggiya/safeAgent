package dev.phonedefender.app.findings

import android.app.KeyguardManager
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RadioHistoryUiTest {
    @get:Rule(order = 0) val preferences = dev.phonedefender.app.actions.ActionPreferencesRule()
    @get:Rule(order = 1) val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<RadioFindingsActivity>? = null
    @After fun finish() {
        scenario?.close(); RadioFindings.clearExamples(); runBlocking { RadioFindings.flush() }
    }
    @Test fun savedExamplesAreFilteredHistoricalAndSurviveActivityRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        RadioFindings.clearExamples(); runBlocking { assertTrue(RadioFindings.flush()) }
        RadioFindings.example(context); runBlocking { assertTrue(RadioFindings.flush()) }
        val observation = RadioFindings.state.value.single { it.source == ObservationSource.SIMULATION }
        val tag = "radio-saved-${RadioFindings.epoch}-${observation.id}"
        scenario = ActivityScenario.launch(RadioFindingsActivity::class.java)
        scenario!!.onActivity {
            assertFalse("Unlock phone for A5 UI tests", it.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        fun scroll(tag: String) { compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag(tag)) }
        scroll("radio-history-tab"); compose.onNodeWithTag("radio-history-tab").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("radio-history-count").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag(tag).assertDoesNotExist()
        scroll("radio-filter-SIMULATION"); compose.onNodeWithTag("radio-filter-SIMULATION").performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("radio-history-count").fetchSemanticsNodes().isNotEmpty() }
        scroll(tag); compose.onNodeWithTag(tag).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("radio-historical").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("radio-historical").assertTextContains("HISTORICAL", substring = true)
        compose.onNodeWithTag("radio-detail-source").assertTextEquals("SIMULATION")
        scenario!!.recreate()
        compose.waitUntil(10000) { compose.onAllNodesWithTag("radio-historical").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("radio-historical").assertTextContains("not current", substring = true)
        scroll("radio-open-investigation"); compose.onNodeWithTag("radio-open-investigation").performClick()
        val caseId = dev.phonedefender.core.FindingAdapters.radioIncidentId(RadioFindings.epoch, observation.id, observation.source)
        compose.waitUntil(10000) { compose.onAllNodesWithTag("investigation-$caseId").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("investigations-count").assertTextEquals("Saved cases: 1")
        compose.onNodeWithText("Back").performClick()
    }
}
