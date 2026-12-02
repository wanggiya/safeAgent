package dev.phonedefender.app.models

import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CloudSetupUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun syntheticSetupSavesWithoutRequestAndDoesNotRestoreKeyAcrossRotation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ModelTestPreferences(context).use {
            ActivityScenario.launch<CloudSetupActivity>(Intent(context, CloudSetupActivity::class.java)).use { scenario ->
                scenario.onActivity { assertTrue(it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0) }
                compose.onNodeWithTag("cloud-setup-list").performScrollToNode(hasTestTag("cloud-key"))
                compose.onNodeWithTag("cloud-key").performTextInput("synthetic-before-rotation")
                scenario.recreate()
                compose.onNodeWithTag("cloud-setup-list").performScrollToNode(hasTestTag("cloud-key"))
                assertEquals("", compose.onNodeWithTag("cloud-key").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
                compose.onNodeWithTag("cloud-setup-list").performScrollToNode(hasTestTag("cloud-endpoint"))
                compose.onNodeWithTag("cloud-endpoint").performTextInput("https://example.invalid/v1/chat/completions")
                compose.onNodeWithTag("cloud-model").performScrollTo().performTextInput("synthetic-model")
                compose.onNodeWithTag("cloud-key").performScrollTo().performTextInput("synthetic-m5-key")
                compose.onNodeWithTag("cloud-save").performScrollTo().performClick()
                compose.waitUntil(10_000) { CloudSetup(context).read() != null }
                compose.onNodeWithTag("cloud-setup-list").performScrollToNode(hasTestTag("cloud-setup-message"))
                compose.onNodeWithTag("cloud-setup-message").assertTextContains("No request sent", substring = true)
                assertFalse(runBlocking { AppModelControls.get(context).status().consent })
            }
        }
    }
}
