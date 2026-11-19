package dev.phonedefender.app.actions

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.posture.PostureActivity
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Actual phone settings navigation only. Never toggle debugging or weaken the device. */
class GuidedReviewUiTest {
    @get:Rule(order = 0) val preferences = ActionPreferencesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<PostureActivity>()
    @Before fun unlocked() {
        compose.activityRule.scenario.onActivity {
            assertFalse("Unlock phone for X2 UI tests", it.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    @Test fun actualDebuggingReviewRechecksUnchangedAndNotNowSurvivesRotation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        fun debugging() = Settings.Global.getInt(instrumentation.targetContext.contentResolver, Settings.Global.ADB_ENABLED)
        val before = debugging()
        assertEquals("ADB-connected test phone must have debugging on", 1, before)
        compose.onNodeWithTag("posture-run").performClick()
        compose.waitUntil(30000) { compose.onAllNodesWithTag("posture-results-ready").fetchSemanticsNodes().isNotEmpty() }
        fun scroll(tag: String) { compose.onNodeWithTag("posture-list").performScrollToNode(hasTestTag(tag)) }
        scroll("action-level-SIMPLE"); compose.onNodeWithTag("action-level-SIMPLE").performClick()
        scroll("posture-USB_DEBUGGING")
        compose.waitUntil(10000) { compose.onAllNodesWithTag("posture-USB_DEBUGGING-primary").fetchSemanticsNodes().isNotEmpty() }
        scroll("posture-USB_DEBUGGING-primary"); compose.onNodeWithTag("posture-USB_DEBUGGING-primary").performClick()
        compose.onNodeWithTag("guided-open").assertIsDisplayed().performClick()
        instrumentation.uiAutomation.waitForIdle(500, 10000)
        assertTrue(instrumentation.uiAutomation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK))
        compose.waitUntil(30000) { compose.onAllNodesWithTag("guided-outcome").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("guided-outcome").assertTextEquals("Unchanged")
        val model = androidx.lifecycle.ViewModelProvider(compose.activity)[dev.phonedefender.app.posture.PostureViewModel::class.java]
        assertFalse(model.state.value.guide!!.awaiting)
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("guided-outcome").assertTextEquals("Unchanged")
        assertFalse(model.state.value.guide!!.awaiting)
        assertEquals(before, debugging())
        compose.onNodeWithText("Close").performClick()
        scroll("posture-USB_DEBUGGING")
        compose.waitUntil(10000) {
            compose.onAllNodesWithTag("posture-USB_DEBUGGING-show").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithTag("posture-USB_DEBUGGING-defer").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithTag("posture-USB_DEBUGGING-show").fetchSemanticsNodes().isNotEmpty()) {
            scroll("posture-USB_DEBUGGING-show"); compose.onNodeWithTag("posture-USB_DEBUGGING-show").performClick()
        }
        scroll("posture-USB_DEBUGGING-defer"); compose.onNodeWithTag("posture-USB_DEBUGGING-defer").performClick()
        compose.activityRule.scenario.recreate()
        scroll("posture-USB_DEBUGGING")
        compose.waitUntil(10000) { compose.onAllNodesWithTag("posture-USB_DEBUGGING-hidden").fetchSemanticsNodes().isNotEmpty() }
        scroll("posture-USB_DEBUGGING-hidden")
        compose.onNodeWithTag("posture-USB_DEBUGGING-primary").assertDoesNotExist()
        compose.onNodeWithTag("posture-USB_DEBUGGING-more").assertExists()
        assertTrue(ActionPreferences(instrumentation.targetContext).chosen())
    }
}
