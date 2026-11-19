package dev.phonedefender.app.actions

import android.content.SharedPreferences
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource

/** Keep real user choices/dismissals intact around isolated UI tests. */
class ActionPreferencesRule : ExternalResource() {
    private lateinit var prefs: SharedPreferences
    private lateinit var snapshot: Map<String, *>
    override fun before() {
        prefs = InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences("action-cards", 0)
        snapshot = prefs.all.toMap()
        check(prefs.edit().clear().commit())
    }
    override fun after() {
        val edit = prefs.edit().clear()
        snapshot.forEach { (key, value) -> when (value) {
            is String -> edit.putString(key, value)
            is Boolean -> edit.putBoolean(key, value)
            is Long -> edit.putLong(key, value)
            is Int -> edit.putInt(key, value)
            is Float -> edit.putFloat(key, value)
        } }
        check(edit.commit())
    }
}
