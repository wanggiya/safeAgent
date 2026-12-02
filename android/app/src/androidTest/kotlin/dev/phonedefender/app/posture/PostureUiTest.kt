package dev.phonedefender.app.posture

import android.app.KeyguardManager
import android.content.ClipboardManager
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PostureUiTest {
    @get:Rule(order = 0) val preferences = dev.phonedefender.app.actions.ActionPreferencesRule()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<PostureActivity>()
    @Before fun unlocked() {
        compose.activityRule.scenario.onActivity {
            assertFalse("Unlock phone for the posture UI test", it.getSystemService(KeyguardManager::class.java).isKeyguardLocked)
            it.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    @Test fun liveReadOnlyChecksShowCoverageAndCopyOnlyClosedSummaryFields() {
        compose.onNodeWithTag("posture-run").performClick()
        android.util.Log.i("A4PostureTest", "stage=clicked_run")
        compose.waitUntil(30000) { compose.onAllNodesWithTag("posture-results-ready").fetchSemanticsNodes().isNotEmpty() }
        android.util.Log.i("A4PostureTest", "stage=results_ready")
        compose.onNodeWithTag("posture-list").performScrollToNode(hasTestTag("posture-copy"))
        android.util.Log.i("A4PostureTest", "stage=copy_visible")
        compose.onNodeWithTag("posture-copy").performClick()
        android.util.Log.i("A4PostureTest", "stage=copied")
        var copied: String? = null
        compose.activityRule.scenario.onActivity {
            copied = it.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()
        }
        val lines = copied!!.lines()
        android.util.Log.i("A4PostureTest", "stage=clipboard_read")
        assertTrue(lines.first().startsWith("A4 read-only phone posture"))
        assertEquals(15, lines.size)
        assertTrue(lines.drop(1).all { Regex("[A-Z_]+=(PASS|REVIEW|OBSERVED|UNKNOWN)/(INFO|LOW|MEDIUM|HIGH)").matches(it) })
        compose.onNodeWithTag("posture-list").performScrollToNode(hasTestTag("posture-SCREEN_LOCK"))
        compose.onNodeWithTag("posture-SCREEN_LOCK").assertIsDisplayed()
    }
}
