package dev.phonedefender.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneDemoUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun runScenarioAndFindSavedResultInHistory() {
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText("Opening saved tests").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithTag("scenario-BLOCK").performScrollTo().performClick()
        compose.onNodeWithTag("run-test").performScrollTo().performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithTag("result-title").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("result-title").performScrollTo().assertTextEquals("All checks passed")
        compose.onNodeWithText("DEMO MODE  ·  Real protection is off").assertExists()
        compose.onNodeWithTag("tab-history").performClick()
        compose.onNodeWithText("Saved on this phone").assertIsDisplayed()
        compose.onAllNodesWithText("Passed · simulated test").onFirst().assertExists()
    }
}
