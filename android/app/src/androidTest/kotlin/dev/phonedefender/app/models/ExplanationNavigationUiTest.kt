package dev.phonedefender.app.models

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.findings.*
import dev.phonedefender.app.posture.PostureActivity
import dev.phonedefender.core.*
import dev.phonedefender.core.models.*
import dev.phonedefender.core.radio.ObservationSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class ExplanationNavigationUiTest {
    @get:Rule(order = 0) val preferences = dev.phonedefender.app.actions.ActionPreferencesRule()
    @get:Rule(order = 1) val compose = createEmptyComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun withoutRequests(block: (AtomicInteger) -> Unit) {
        ModelTestPreferences(context).use {
            runBlocking { AppModelControls.get(context).consent(true) }
            val calls = AtomicInteger()
            val provider = object : ModelProvider {
                override suspend fun respond(role: Role, context: InvestigationContext): String {
                    calls.incrementAndGet(); error("Navigation must not start a model call")
                }
            }
            AppExplanations.debugOverride = ExplanationRuntime(ModelRouter(AppModelControls.get(context),
                object : Clock { override fun nowMillis() = System.currentTimeMillis() }, provider), { true })
            try { block(calls) } finally { AppExplanations.debugOverride = null }
        }
    }
    @Test fun radioExampleDetailOpensSimulationTemplateWithoutRequest() = withoutRequests { calls ->
        RadioFindings.clearExamples()
        try {
            ActivityScenario.launch<RadioFindingsActivity>(Intent(context, RadioFindingsActivity::class.java)).use {
                RadioFindings.example(context)
                val id = RadioFindings.state.value.first { it.source == ObservationSource.SIMULATION }.id
                compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag("radio-entry-$id"))
                compose.onNodeWithTag("radio-entry-$id").performClick()
                compose.onNodeWithTag("radio-findings-list").performScrollToNode(hasTestTag("radio-open-explanation"))
                compose.onNodeWithTag("radio-open-explanation").performClick()
                compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-mode").fetchSemanticsNodes().isNotEmpty() }
                compose.onNodeWithTag("explanation-mode").assertTextEquals("SIMULATION")
                compose.onNodeWithTag("explanation-list").performScrollToNode(hasTestTag("explanation-template"))
                compose.onNodeWithTag("explanation-template").assertIsDisplayed()
                assertEquals(0, calls.get())
                compose.onNodeWithTag("explanation-list").performScrollToNode(hasText("Back"))
                compose.onNodeWithText("Back").performClick()
            }
        } finally { RadioFindings.clearExamples() }
    }
    @Test fun actualDebuggingReviewLinksToLiveGenericTemplateWithoutRequest() = withoutRequests { calls ->
        ActivityScenario.launch<PostureActivity>(Intent(context, PostureActivity::class.java)).use {
            compose.onNodeWithTag("posture-run").performClick()
            compose.waitUntil(30_000) { compose.onAllNodesWithTag("posture-results-ready").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("posture-list").performScrollToNode(hasTestTag("posture-explain-USB_DEBUGGING"))
            compose.onNodeWithTag("posture-explain-USB_DEBUGGING").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-mode").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("explanation-mode").assertTextEquals("LIVE")
            compose.onNodeWithTag("explanation-list").performScrollToNode(hasTestTag("explanation-template"))
            compose.onNodeWithTag("explanation-template").assertTextContains("usb debugging", substring = true)
            assertEquals(0, calls.get())
            compose.onNodeWithTag("explanation-list").performScrollToNode(hasText("Back"))
            compose.onNodeWithText("Back").performClick()
        }
    }
}
