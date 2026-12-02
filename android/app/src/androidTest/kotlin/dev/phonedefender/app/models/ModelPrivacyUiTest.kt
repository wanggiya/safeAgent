package dev.phonedefender.app.models

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.models.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ModelPrivacyUiTest {
    @get:Rule val compose = createEmptyComposeRule()
    @Test fun consentAndBudgetAreVisiblePersistAcrossRecreationAndCanBeTurnedOff() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("model-ledger-v1", Context.MODE_PRIVATE)
        val before = prefs.getString("state", null)
        var scenario: ActivityScenario<ModelPrivacyActivity>? = null
        try {
            check(prefs.edit().remove("state").commit())
            scenario = ActivityScenario.launch(Intent(context, ModelPrivacyActivity::class.java))
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("cloud-consent").fetchSemanticsNodes().size == 1 }
            compose.onNodeWithTag("cloud-consent").assertIsOff().performClick()
            compose.waitUntil(10_000) { runBlocking { AppModelControls.get(context).status().consent } }
            compose.onNodeWithTag("model-privacy-list").performScrollToNode(hasTestTag("budget-less"))
            compose.onNodeWithTag("budget-less").performClick()
            compose.waitUntil(10_000) { runBlocking { AppModelControls.get(context).status().dailyLimit == 9 } }
            scenario.recreate()
            compose.onNodeWithTag("model-privacy-list").performScrollToNode(hasTestTag("cloud-budget"))
            compose.onNodeWithTag("cloud-budget").assertTextContains("0 / 9", substring = true)
            compose.onNodeWithTag("model-privacy-list").performScrollToNode(hasTestTag("cloud-consent"))
            compose.onNodeWithTag("cloud-consent").assertIsOn().performClick()
            compose.waitUntil(10_000) { !runBlocking { AppModelControls.get(context).status().consent } }
            assertEquals(9, runBlocking { ModelControls(PreferenceModelLedger(context), object : dev.phonedefender.core.Clock {
                override fun nowMillis() = System.currentTimeMillis()
            }).status().dailyLimit })
        } finally {
            scenario?.close()
            check(prefs.edit().putString("state", before).commit())
        }
    }
}
