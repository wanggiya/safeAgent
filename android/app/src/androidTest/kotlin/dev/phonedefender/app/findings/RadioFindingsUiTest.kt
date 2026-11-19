package dev.phonedefender.app.findings

import android.app.KeyguardManager
import android.content.Intent
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.sensor.SensorStatusStore
import dev.phonedefender.core.radio.*
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test

class RadioFindingsUiTest {
    @get:Rule(order = 0) val preferences = dev.phonedefender.app.actions.ActionPreferencesRule()
    @get:Rule(order = 1) val compose = createEmptyComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private var scenario: ActivityScenario<RadioFindingsActivity>? = null
    private fun launch(intent: Intent = Intent(context, RadioFindingsActivity::class.java)) {
        assumeFalse(SensorStatusStore.state.value.running)
        RadioFindings.clearExamples()
        scenario = ActivityScenario.launch<RadioFindingsActivity>(intent).also { scenario -> scenario.onActivity {
            assertFalse("Unlock phone for A3 UI tests", it.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } }
    }
    @After fun cleanup() { scenario?.close(); RadioFindings.clearExamples() }
    private fun scroll(tag: String) = compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag(tag))

    @Test fun exampleIsClearlySimulationAndDetailsExplainAlternativesAndLimits() {
        launch()
        scroll("radio-example"); compose.onNodeWithTag("radio-example").performClick()
        compose.waitUntil(5000) { RadioFindings.state.value.any { it.source == ObservationSource.SIMULATION } }
        val id = RadioFindings.state.value.first { it.source == ObservationSource.SIMULATION }.id
        scroll("radio-entry-$id"); compose.onNodeWithTag("radio-entry-$id").performClick()
        compose.onNodeWithTag("radio-detail-source").assertTextEquals("SIMULATION")
        scroll("radio-open-investigation"); compose.onNodeWithTag("radio-open-investigation").performClick()
        val caseId = dev.phonedefender.core.FindingAdapters.radioIncidentId(RadioFindings.epoch, id, ObservationSource.SIMULATION)
        compose.waitUntil(10000) { compose.onAllNodesWithTag("investigation-$caseId").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("investigations-count").assertTextEquals("Saved cases: 1")
        compose.onNodeWithText("Back").performClick()
        scroll("radio-action-primary")
        compose.waitUntil(5000) { compose.onAllNodesWithTag("radio-action-primary").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("radio-action-primary").performClick()
        compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasText("Benign alternatives"))
        compose.onNodeWithText("Benign alternatives").assertIsDisplayed()
        compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasText("Safe next steps"))
        compose.onNodeWithText("Safe next steps").assertIsDisplayed()
        scenario!!.recreate()
        compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag("radio-detail-source"))
        compose.onNodeWithTag("radio-detail-source").assertTextEquals("SIMULATION")
    }

    @Test fun degradedExampleRetainsWarningAfterGoodRepeatedTrigger() {
        launch()
        val finding = Finding("deauth_flood", "untrusted", "do not display this", buildJsonObject {
            put("channel", 6); put("threshold", 10); put("rates", JsonArray(listOf(JsonPrimitive(15))))
        })
        val now = SystemClock.elapsedRealtime()
        RadioFindings.record(context, finding, ObservationSource.SIMULATION, 0, now,
            StreamQualitySnapshot(StreamQuality.DEGRADED, setOf(StreamIssue.SEQUENCE_GAPS)))
        RadioFindings.record(context, finding, ObservationSource.SIMULATION, 0, now + 1,
            StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED))
        compose.waitUntil(5000) { RadioFindings.state.value.any { it.triggers == 2L } }
        val entry = RadioFindings.state.value.first { it.source == ObservationSource.SIMULATION }
        scroll("radio-entry-${entry.id}"); compose.onNodeWithTag("radio-entry-${entry.id}").performClick()
        scroll("radio-action-more"); compose.onNodeWithTag("radio-action-more").performClick()
        compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag("radio-detail-quality"))
        compose.onNodeWithTag("radio-detail-quality").assertTextContains("DEGRADED", substring = true)
        compose.onNodeWithTag("radio-detail-quality").assertTextContains("SEQUENCE_GAPS", substring = true)
        compose.onNodeWithText("do not display this").assertDoesNotExist()
    }

    @Test fun staleNotificationEpochCannotOpenUnrelatedNewFinding() {
        launch(Intent(context, RadioFindingsActivity::class.java).putExtra("observation_id", 1L)
            .putExtra("observation_epoch", "old-process-fixture"))
        compose.waitUntil(5000) { compose.onAllNodesWithTag("radio-expired").fetchSemanticsNodes().isNotEmpty() }
        scroll("radio-expired"); compose.onNodeWithTag("radio-expired").assertTextContains("no longer available", substring = true)
    }
}
