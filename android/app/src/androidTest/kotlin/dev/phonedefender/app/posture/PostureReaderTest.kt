package dev.phonedefender.app.posture

import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import dev.phonedefender.core.posture.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PostureReaderTest {
    @Test fun actualPhoneReadProducesBoundedProfileResultsWithoutChangingDebugSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun debugSetting() = runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED) }.getOrNull()
        val before = debugSetting()
        val state = AndroidDeviceStateReader(context).snapshot()
        val results = PostureAuditor.evaluate(state)
        assertEquals(before, debugSetting())
        assertTrue(state.sdk in 26..100)
        assertTrue((state.apps?.size ?: 0) <= 1024)
        assertEquals(CheckId.entries.toSet(), results.map { it.id }.toSet())
        assertTrue(results.all { it.details.size <= 8 })
        val safePatch = state.securityPatch?.takeIf { Regex("\\d{4}-\\d{2}-\\d{2}").matches(it) } ?: "unavailable"
        val metadata = "A4 actual phone metadata (no app names)\nUTC=${state.todayUtc}\nSDK=${state.sdk}\nPatch=$safePatch\n" +
            "VisibleApps=${state.apps?.size}, inventoryComplete=${state.appsComplete}\n" +
            "InventoryLimits=${state.inventoryLimits.joinToString()}\n" +
            postureSummary(results)
        // Test-only sanitized result artifact; the production scan keeps app inventory in memory.
        File(context.filesDir, "posture-test-summary.txt").writeText(metadata, Charsets.UTF_8)
    }
}
