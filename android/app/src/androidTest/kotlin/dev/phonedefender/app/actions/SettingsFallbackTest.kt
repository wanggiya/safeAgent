package dev.phonedefender.app.actions

import android.content.*
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.app.posture.*
import dev.phonedefender.core.posture.SettingsTarget
import org.junit.Assert.*
import org.junit.Test

class SettingsFallbackTest {
    @Test fun unsupportedDestinationFallsBackToGeneralSettings() {
        val calls = mutableListOf<String?>()
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun startActivity(intent: Intent) { calls += intent.action; if (calls.size == 1) throw ActivityNotFoundException() }
        }
        assertEquals(SettingsLaunch.FALLBACK, PostureSettings.open(context, SettingsTarget.UPDATE))
        assertEquals(listOf("android.settings.SYSTEM_UPDATE_SETTINGS", android.provider.Settings.ACTION_SETTINGS), calls)
    }
    @Test fun deniedDestinationAndFallbackReturnUnavailable() {
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun startActivity(intent: Intent) { throw SecurityException("synthetic test") }
        }
        assertEquals(SettingsLaunch.UNAVAILABLE, PostureSettings.open(context, SettingsTarget.SECURITY))
    }
}
