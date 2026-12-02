package dev.phonedefender.app.investigation

import android.app.KeyguardManager
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.DefenderApplication
import dev.phonedefender.app.findings.RadioFindings
import dev.phonedefender.core.*
import dev.phonedefender.core.posture.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FindingWorkflowUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun radioAndPostureReachSavedAuditWithoutEnforcement(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val app = context.applicationContext as DefenderApplication
        RadioFindings.clearExamples(); RadioFindings.example(context)
        val adapted = FindingAdapters.posture(java.util.UUID.randomUUID().toString(),
            PostureResult(CheckId.USER_CA, "PRIVATE", CheckStatus.UNKNOWN, PostureSeverity.INFO,
                "PRIVATE", SettingsTarget.SECURITY, listOf("PRIVATE")), android.os.SystemClock.elapsedRealtime())!!
        val posture = adapted.copy(observation = adapted.observation.copy(mode = Mode.SIMULATION))
        app.findings.submit(posture)
        withTimeout(15000) { while (app.findings.state.value.pending > 0) delay(50) }
        assertFalse(app.findings.state.value.incomplete)
        val records = app.findings.history()
        assertTrue(records.any { it.mode == Mode.SIMULATION && it.context.observations.single().origin == ObservationOrigin.RADIO })
        val saved = records.single { it.context.incidentId == posture.observation.incidentId }
        assertTrue(context.getSharedPreferences("a6-test", 0).edit()
            .putString("case", posture.observation.incidentId).putString("epoch", RuntimeEpoch.current).commit())
        assertNull(saved.actionId); assertEquals(0, saved.modelCalls)
        assertTrue(saved.timeline.none { "PRIVATE" in it.detail })
        ActivityScenario.launch(InvestigationsActivity::class.java).use { scenario ->
            scenario.onActivity {
                assertFalse("Unlock phone for investigation checks", it.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
                it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            compose.waitUntil(10000) { compose.onAllNodesWithTag("investigation-${posture.observation.incidentId}").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("investigations-list").performScrollToNode(hasText("SIMULATION / POSTURE / CLOSED_NO_ACTION"))
            compose.onNodeWithText("SIMULATION / POSTURE / CLOSED_NO_ACTION").assertIsDisplayed()
            compose.onNodeWithTag("investigations-outcomes").assertTextContains("Counters reset", substring = true)
            compose.onNodeWithTag("investigations-failures").assertDoesNotExist()
            scenario.recreate()
            compose.waitUntil(10000) { compose.onAllNodesWithTag("investigations-count").fetchSemanticsNodes().isNotEmpty() }
        }
    }
}
