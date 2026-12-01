package dev.phonedefender.app.models

import android.provider.Settings
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.Mode
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.models.ExplanationRequest
import dev.phonedefender.core.radio.SensorFindingKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class AirplaneExplanationUiTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun platformOfflineStateKeepsTemplateAndSpendsNothing() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("airplaneCheck") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(1, Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON))
        ModelTestPreferences(context).use {
            val controls = AppModelControls.get(context)
            runBlocking { controls.consent(true) }
            val request = ExplanationRequest("airplane-demo", CatalogFinding.Radio(SensorFindingKind.DEAUTH_FLOOD, Mode.SIMULATION))
            ActivityScenario.launch<ExplanationActivity>(ExplanationNavigation.intent(context, request)).use {
                compose.onNodeWithTag("explanation-list").performScrollToNode(hasTestTag("explain-ai"))
                compose.onNodeWithTag("explain-ai").performClick()
                compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-reason").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("explanation-reason").assertTextContains("Offline", substring = true)
                compose.onNodeWithTag("explanation-list").performScrollToNode(hasTestTag("explanation-template"))
                compose.onNodeWithTag("explanation-template").assertIsDisplayed()
                assertEquals(0, runBlocking { controls.status().used })
            }
        }
    }
}
