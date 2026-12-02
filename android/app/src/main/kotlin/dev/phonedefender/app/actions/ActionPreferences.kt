package dev.phonedefender.app.actions

import android.content.Context
import dev.phonedefender.core.actions.*
import java.time.LocalDate
import java.time.ZoneOffset

/** Only closed enum keys/dates/flags; never app labels, SSIDs, raw evidence or model text. */
class ActionPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("action-cards", Context.MODE_PRIVATE)
    fun level() = ProtectionLevel.fromStored(prefs.getString("level", null))
    fun chosen() = prefs.getBoolean("chosen", false)
    fun choose(level: ProtectionLevel) { prefs.edit().putString("level", level.name).putBoolean("chosen", true).apply() }
    private fun key(finding: CatalogFinding): String = when (finding) {
        is CatalogFinding.Radio -> "${finding.mode}:radio:${finding.kind}"
        is CatalogFinding.Posture -> "${finding.mode}:posture:${finding.id}:${finding.status}"
    }
    fun today(): Long = LocalDate.now(ZoneOffset.UTC).toEpochDay()
    /** Call off the UI thread. Synchronous persistence makes daily claims survive a normal restart. */
    fun claim(finding: CatalogFinding, guided: Boolean, day: Long = today()): Boolean = synchronized(lock) {
        val key = key(finding)
        if (prefs.getBoolean("ignore:$key", false) || prefs.getLong("defer:$key", Long.MIN_VALUE) >= day) return@synchronized false
        if (!guided) return@synchronized true
        if (prefs.getLong("shown:$key", Long.MIN_VALUE) >= day) return@synchronized false
        prefs.edit().putLong("shown:$key", day).commit()
    }
    fun defer(finding: CatalogFinding, ignore: Boolean = false, day: Long = today()) = synchronized(lock) {
        prefs.edit().putLong("defer:${key(finding)}", day).putBoolean("ignore:${key(finding)}", ignore).apply()
    }
    companion object { private val lock = Any() }
}
