package dev.phonedefender.app.models

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.*
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.models.*
import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.SensorFindingKind
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class ExplanationUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun scroll(tag: String) = compose.onNodeWithTag("explanation-list").performScrollToNode(hasTestTag(tag))
    private fun fixture(online: Boolean = true, body: suspend (InvestigationContext) -> String, test: (ActivityScenario<ExplanationActivity>, AtomicInteger) -> Unit) {
        ModelTestPreferences(context).use {
            runBlocking { AppModelControls.get(context).consent(true) }
            val calls = AtomicInteger()
            val model = object : ModelProvider {
                override suspend fun respond(role: Role, context: InvestigationContext): String {
                    assertEquals(Role.EXPLAINER, role)
                    assertFalse(Json.encodeToString(context).contains("private-user-case"))
                    calls.incrementAndGet(); return body(context)
                }
            }
            val clock = object : Clock { override fun nowMillis() = System.currentTimeMillis() }
            AppExplanations.debugOverride = ExplanationRuntime(ModelRouter(AppModelControls.get(context), clock, model), { online })
            val request = ExplanationRequest("private-user-case", CatalogFinding.Radio(SensorFindingKind.DEAUTH_FLOOD, Mode.SIMULATION))
            try {
                ActivityScenario.launch<ExplanationActivity>(ExplanationNavigation.intent(context, request, historical = true, incomplete = true)).use { scenario ->
                    test(scenario, calls)
                }
            } finally { AppExplanations.debugOverride = null }
        }
    }
    private fun output(text: String) = "{\"explanation\":${Json.encodeToString(text)}}"
    @Test fun templateImmediateHistoricalSimulationWarningsAndRotationDoNotStartModel() {
        fixture(body = { output("Synthetic explanation") }) { scenario, calls ->
            compose.onNodeWithTag("explanation-mode").assertTextEquals("SIMULATION")
            compose.onNodeWithTag("explanation-history").assertExists(); compose.onNodeWithTag("explanation-incomplete").assertExists()
            scroll("explanation-template"); compose.onNodeWithTag("explanation-template").assertIsDisplayed()
            assertEquals(0, calls.get()); scenario.recreate()
            scroll("explain-ai"); compose.onNodeWithTag("explain-ai").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-ai-text").fetchSemanticsNodes().isNotEmpty() }
            scroll("explanation-ai-text"); compose.onNodeWithTag("explanation-ai-text").assertTextEquals("Synthetic explanation")
            scenario.recreate(); scroll("explanation-ai-text"); compose.onNodeWithTag("explanation-ai-text").assertTextEquals("Synthetic explanation")
            assertEquals(1, calls.get()); assertEquals(1, runBlocking { AppModelControls.get(context).status().used })
        }
    }
    @Test fun offlineButtonUsesTemplateWithoutModelOrBudgetSpend() {
        fixture(online = false, body = { error("Must not call offline") }) { _, calls ->
            scroll("explain-ai"); compose.onNodeWithTag("explain-ai").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-reason").fetchSemanticsNodes().isNotEmpty() }
            scroll("explanation-reason"); compose.onNodeWithTag("explanation-reason").assertTextContains("Offline", substring = true)
            assertEquals(0, calls.get()); assertEquals(0, runBlocking { AppModelControls.get(context).status().used })
        }
    }
    @Test fun cancellationDuringRotationAndRevokedConsentDiscardPendingOutput() {
        val gate = CompletableDeferred<String>()
        fixture(body = { gate.await() }) { scenario, calls ->
            scroll("explain-ai"); compose.onNodeWithTag("explain-ai").performClick()
            compose.waitUntil(10_000) { calls.get() == 1 }
            scenario.recreate(); scroll("explanation-cancel"); compose.onNodeWithTag("explanation-cancel").assertExists()
            runBlocking { AppModelControls.get(context).consent(false) }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-reason").fetchSemanticsNodes().isNotEmpty() }
            gate.complete(output("Late result"))
            scroll("explanation-reason"); compose.onNodeWithTag("explanation-reason").assertTextContains("discarded", substring = true)
            compose.onNodeWithTag("explanation-ai-text").assertDoesNotExist()
            assertEquals(1, runBlocking { AppModelControls.get(context).status().used })
        }
    }
    @Test fun invalidActionPayloadCannotReplaceTemplateAndRetryIsBudgetGated() {
        fixture(body = { "{\"explanation\":\"act\",\"action\":\"open_settings\"}" }) { _, calls ->
            scroll("explain-ai"); compose.onNodeWithTag("explain-ai").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-reason").fetchSemanticsNodes().isNotEmpty() }
            scroll("explanation-reason"); compose.onNodeWithTag("explanation-reason").assertTextContains("invalid", substring = true)
            scroll("explain-ai"); compose.onNodeWithTag("explain-ai").performClick()
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("explanation-reason").fetchSemanticsNodes().any { it.config.toString().contains("already reserved") } }
            assertEquals(1, calls.get()); compose.onNodeWithTag("explanation-ai-text").assertDoesNotExist()
        }
    }
}
