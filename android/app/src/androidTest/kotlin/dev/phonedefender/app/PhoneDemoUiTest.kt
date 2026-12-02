package dev.phonedefender.app

import android.app.KeyguardManager
import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhoneDemoUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun simulatedStreamQualityIsVisibleWithoutClaimingAnAttack() {
        org.junit.Assume.assumeFalse(dev.phonedefender.app.sensor.SensorStatusStore.state.value.running)
        waitUntilReady()
        val original = dev.phonedefender.app.sensor.SensorStatusStore.state.value
        try {
            val telemetry = dev.phonedefender.core.radio.SensorTelemetrySnapshot(samples = 1, sequenceGaps = 2)
            val quality = dev.phonedefender.core.radio.assessStreamQuality(telemetry, 1, dev.phonedefender.core.radio.SensorByteSnapshot())
            dev.phonedefender.app.sensor.SensorStatusStore.update { it.copy(
                message = "SIMULATION - stream-quality fixture", events = 1, rejected = 1,
                telemetry = telemetry, quality = quality, findings = 0) }
            scrollTo(hasText("SIMULATION - stream-quality fixture")).assertIsDisplayed()
            scrollTo(hasTestTag("sensor-quality")).assertTextContains("DEGRADED", substring = true)
            org.junit.Assert.assertEquals(0L, dev.phonedefender.app.sensor.SensorStatusStore.state.value.findings)
        } finally { dev.phonedefender.app.sensor.SensorStatusStore.update { original } }
    }

    @Test fun phonePostureEntryOpensAndReturnsWithoutStartingSimulation() {
        waitUntilReady()
        scrollTo(hasTestTag("open-posture")).performClick()
        compose.onNodeWithTag("posture-run").assertIsDisplayed()
        compose.onNodeWithText("Back").performClick()
        compose.onNodeWithTag("open-posture").assertIsDisplayed()
    }

    @Test fun liveSensorWithoutBoardStaysOfflineAndSeparateFromSimulation() {
        org.junit.Assume.assumeTrue(dev.phonedefender.app.sensor.SensorUsb.devices(compose.activity).isEmpty())
        org.junit.Assume.assumeFalse(dev.phonedefender.app.sensor.SensorStatusStore.state.value.running)
        waitUntilReady()
        scrollTo(hasTestTag("live-sensor")).assertIsDisplayed()
        scrollTo(hasText("Connect sensor")).performClick()
        scrollTo(hasTestTag("sensor-status")).assertTextContains("Sensor offline", substring = true)
        scrollTo(hasTestTag("sensor-recoveries")).assertTextContains("Successful reconnects:", substring = true)
        val report = dev.phonedefender.app.sensor.SensorStatusStore.report()
        org.junit.Assert.assertTrue(report.contains("diagnostics v7"))
        org.junit.Assert.assertTrue(report.contains("Session data quality="))
        org.junit.Assert.assertTrue(report.contains("SerialAPI bytes="))
        org.junit.Assert.assertTrue(report.contains("Recent syntax shapes"))
        org.junit.Assert.assertTrue(report.contains("Receive strategy=select"))
        org.junit.Assert.assertTrue(report.contains("USB read strategy=queued UsbRequest (experimental)"))
        org.junit.Assert.assertTrue(report.contains("successful recoveries="))
        org.junit.Assert.assertTrue(report.contains("Rejections by category="))
        org.junit.Assert.assertTrue(report.contains("Validation failures="))
        org.junit.Assert.assertTrue(report.contains("Findings by type="))
        org.junit.Assert.assertTrue(report.contains("Numeric telemetry for current/last connection"))
        org.junit.Assert.assertTrue(report.contains("Recent numeric finding evidence"))
        scrollTo(hasText("Copy connection report")).performClick()
        compose.waitUntil(5000) {
            kotlinx.coroutines.runBlocking {
                dev.phonedefender.app.sensor.SensorReportStore(compose.activity).read()?.contains("diagnostics v7") == true
            }
        }
        scrollTo(hasText("Connection tools")).performClick()
        scrollTo(hasText("Copy saved report")).performClick()
        compose.waitUntil(5000) {
            var copied = false
            compose.activityRule.scenario.onActivity { activity ->
                val clipboard = activity.getSystemService(android.content.ClipboardManager::class.java)
                copied = clipboard.primaryClip?.getItemAt(0)?.text?.startsWith("SAVED SNAPSHOT") == true
            }
            copied
        }
    }

    @Before fun requireUnlockedPhoneAndKeepActivityAwake() {
        compose.activityRule.scenario.onActivity { activity ->
            val keyguard = activity.getSystemService(KeyguardManager::class.java)
            assertFalse("Unlock the test phone before running device UI tests.", keyguard.isKeyguardLocked)
            // Only this test activity stays awake; no global timeout/lock settings are changed.
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    @Test fun temporaryBlockKeepsControlWorkingRestoresAccessAndSavesHistory() {
        runScenario("BLOCK", "Temporary block")
        scrollTo(hasText("Exact destination checked")).assertIsDisplayed()
        scrollTo(hasText("Allowed control kept working")).assertIsDisplayed()
        scrollTo(hasText("Expiry restored access")).assertIsDisplayed()
        compose.onNodeWithTag("tab-history").performClick()
        scrollTo(hasText("Saved on this phone")).assertIsDisplayed()
        scrollTo(hasText("Passed · simulated test")).assertIsDisplayed()
    }

    @Test fun harmlessTrafficCreatesNoBlock() {
        runScenario("BENIGN", "Harmless traffic")
        scrollTo(hasText("No block created")).assertIsDisplayed()
    }

    @Test fun brokenModelResponseStopsBeforeEnforcement() {
        runScenario("INVALID", "Unsafe response")
        scrollTo(hasText("Broken response rejected")).assertIsDisplayed()
        scrollTo(hasText("No enforcement action applied")).assertIsDisplayed()
    }

    @Test fun interruptedSyntheticActionIsRecoveredWithoutDuplicateApplication() {
        runScenario("RECOVERY", "Restart recovery")
        scrollTo(hasText("Saved action reconciled")).assertIsDisplayed()
        scrollTo(hasText("Test block removed")).assertIsDisplayed()
        scrollTo(hasText("No duplicate application")).assertIsDisplayed()
    }

    @Test fun activityRecreationPreservesScenarioSelectionAndCompletedResult() {
        waitUntilReady()
        scrollTo(hasTestTag("scenario-BENIGN")).performClick()
        compose.activityRule.scenario.recreate()
        requireUnlockedPhoneAndKeepActivityAwake()
        waitUntilReady()
        startSelectedScenario("Harmless traffic")
        compose.activityRule.scenario.recreate()
        requireUnlockedPhoneAndKeepActivityAwake()
        waitUntilReady()
        scrollTo(hasTestTag("result-title")).assertTextEquals("All checks passed")
        scrollTo(hasText("Harmless traffic")).assertIsDisplayed()
        compose.onNodeWithTag("tab-history").performClick()
        scrollTo(hasText("Passed · simulated test")).assertIsDisplayed()
    }

    @Test fun technicalDetailsExposeSimulationPolicyAndEvidenceReferences() {
        runScenario("BLOCK", "Temporary block")
        scrollTo(hasText("Show technical details")).performClick()
        scrollTo(hasText("Mode: SIMULATION")).assertIsDisplayed()
        scrollTo(hasText("Policy: phone-demo-v1")).assertIsDisplayed()
        scrollTo(hasText("Evidence references:", substring = true)).assertIsDisplayed()
    }

    private fun runScenario(code: String, title: String) {
        waitUntilReady()
        scrollTo(hasTestTag("scenario-" + code)).performClick()
        startSelectedScenario(title)
    }

    private fun startSelectedScenario(title: String) {
        scrollTo(hasTestTag("run-test")).assertIsEnabled().performClick()
        compose.waitUntil(30_000) {
            compose.onAllNodesWithTag("result-title").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        waitUntilReady()
        scrollTo(hasTestTag("result-title")).assertTextEquals("All checks passed")
        scrollTo(hasText(title)).assertIsDisplayed()
        scrollTo(hasText("DEMO MODE  ·  Real protection is off")).assertIsDisplayed()
    }

    private fun waitUntilReady() {
        val ready = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Ready")
        compose.waitUntil(30_000) {
            compose.onAllNodes(hasTestTag("demo-list") and ready)
                .fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
    }

    private fun scrollTo(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        compose.onNodeWithTag("demo-list").performScrollToNode(matcher)
        return compose.onAllNodes(matcher).onFirst().performScrollTo()
    }
}
