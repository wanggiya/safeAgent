package dev.phonedefender.app.actions

import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.*
import dev.phonedefender.core.actions.*
import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ActionPreferencesTest {
    @get:Rule val restore = ActionPreferencesRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val finding = CatalogFinding.Posture(CheckId.USB_DEBUGGING, CheckStatus.REVIEW, Mode.LIVE)
    @Test fun guidedSuggestionClaimPersistsAndClockRollbackDoesNotResuggest() {
        assertTrue(ActionPreferences(context).claim(finding, true, 20000))
        assertFalse(ActionPreferences(context).claim(finding, true, 20000))
        assertFalse(ActionPreferences(context).claim(finding, true, 19999))
        assertTrue(ActionPreferences(context).claim(finding, true, 20001))
    }
    @Test fun deferIgnoreAndSourceSeparationDoNotChangePolicy() {
        val prefs = ActionPreferences(context)
        val simulation = CatalogFinding.Radio(SensorFindingKind.EVIL_TWIN, Mode.SIMULATION)
        prefs.defer(simulation, day = 20000)
        assertFalse(prefs.claim(simulation, false, 20000))
        assertTrue(prefs.claim(simulation.copy(mode = Mode.LIVE), false, 20000))
        assertTrue(prefs.claim(simulation, false, 20001))
        prefs.defer(simulation, ignore = true, day = 20001)
        assertFalse(prefs.claim(simulation, false, 20010))
    }
    @Test fun levelChoiceSurvivesNewAdapterAndBadValuesFallBack() {
        val prefs = ActionPreferences(context)
        assertFalse(prefs.chosen()); assertEquals(ProtectionLevel.SIMPLE, prefs.level())
        prefs.choose(ProtectionLevel.EXPERT)
        assertTrue(ActionPreferences(context).chosen())
        assertEquals(ProtectionLevel.EXPERT, ActionPreferences(context).level())
        context.getSharedPreferences("action-cards", 0).edit().putString("level", "untrusted").commit()
        assertEquals(ProtectionLevel.SIMPLE, prefs.level())
    }
}
