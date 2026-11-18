package dev.phonedefender.app.findings

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.phonedefender.app.R
import dev.phonedefender.core.radio.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.*
import java.util.UUID
import dev.phonedefender.app.DefenderApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Current-process summaries plus an independent numeric-only history adapter. No model handle. */
internal object RadioFindings {
    private val log = RadioObservationLog()
    private val mutable = MutableStateFlow<List<RadioObservation>>(emptyList())
    val state = mutable.asStateFlow()
    val epoch: String = UUID.randomUUID().toString()
    private var writer: RadioHistoryWriter? = null
    @Synchronized fun attach(context: Context) {
        if (writer == null) writer = RadioHistoryWriter { (context.applicationContext as DefenderApplication).radioHistory }
    }
    val saveState get() = checkNotNull(writer).state
    suspend fun flush() = checkNotNull(writer).flush()
    suspend fun saved(context: Context, source: ObservationSource): RadioHistoryPage = withContext(Dispatchers.IO) {
        attach(context); flush()
        (context.applicationContext as DefenderApplication).radioHistory.read(source, System.currentTimeMillis())
    }
    suspend fun saved(context: Context, epoch: String, id: Long): SavedRadioObservation? = withContext(Dispatchers.IO) {
        attach(context); flush()
        (context.applicationContext as DefenderApplication).radioHistory.find(epoch, id, System.currentTimeMillis())
    }
    @Synchronized fun record(context: Context, finding: Finding, source: ObservationSource,
        connection: Long, now: Long, quality: StreamQualitySnapshot) {
        val update = log.add(finding, source, connection, now, quality)
        mutable.value = log.snapshot
        attach(context)
        checkNotNull(writer).save(epoch, update.observation, System.currentTimeMillis())
        if (update.observation.triggers == 1L) {
            (context.applicationContext as DefenderApplication).findings.submit(
                dev.phonedefender.core.FindingAdapters.radio(epoch, update.observation))
        }
        if (update.notificationCandidate) try { RadioAlerts.post(context, update.observation) }
        catch (_: RuntimeException) { /* Notification failures must not terminate sensor detection. */ }
    }
    @Synchronized fun clearExamples() {
        log.clearSimulation(); mutable.value = log.snapshot; writer?.clearExamples()
    }
    fun example(context: Context) {
        val rules = RadioRules()
        val now = SystemClock.elapsedRealtime()
        repeat(3) { index ->
            val raw = buildJsonObject {
                put("v", 1); put("ts", index * 1000); put("src", "sim"); put("seq", index)
                put("type", "deauth_rate"); put("data", buildJsonObject { put("ch", 6); put("per_s", 15) })
            }.toString()
            rules.feedLine(raw).forEach { record(context, it, ObservationSource.SIMULATION, 0, now,
                StreamQualitySnapshot(StreamQuality.NO_ANOMALIES_OBSERVED)) }
        }
    }
}

internal object RadioAlerts {
    private fun preferences(context: Context) = context.getSharedPreferences("radio-alerts", Context.MODE_PRIVATE)
    fun enabled(context: Context) = preferences(context).getBoolean("enabled", false)
    fun setEnabled(context: Context, enabled: Boolean) { preferences(context).edit().putBoolean("enabled", enabled).apply() }
    fun permitted(context: Context): Boolean = (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    fun channels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        RadioLevel.entries.forEach { level -> manager.createNotificationChannel(NotificationChannel(
            channel(level), "Radio observations: ${level.name.lowercase()}",
            if (level == RadioLevel.INFO) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT)) }
    }
    private fun channel(level: RadioLevel) = "radio-observations-${level.name.lowercase()}"
    fun post(context: Context, observation: RadioObservation): Boolean {
        if (observation.source != ObservationSource.LIVE || !enabled(context) || !permitted(context)) return false
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        channels(context)
        val explanation = RadioExplanations.forKind(observation.kind)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(channel(explanation.level)).importance == NotificationManager.IMPORTANCE_NONE) return false
        return try {
            // At most one outstanding radio notification per severity.
            manager.notify(800 + explanation.level.ordinal, notification(context, observation)); true
        } catch (_: SecurityException) { false }
    }
    fun notification(context: Context, observation: RadioObservation): android.app.Notification {
        val explanation = RadioExplanations.forKind(observation.kind)
        val intent = Intent(context, RadioFindingsActivity::class.java)
            .setAction("radio-observation.${RadioFindings.epoch}.${observation.id}")
            .putExtra("observation_id", observation.id).putExtra("observation_epoch", RadioFindings.epoch)
        val open = PendingIntent.getActivity(context, explanation.level.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(context, channel(explanation.level))
            .setSmallIcon(R.drawable.ic_sensor).setContentTitle(if (observation.source == ObservationSource.SIMULATION) "SIMULATION: ${explanation.title}" else explanation.title)
            .setContentText(when {
                observation.source == ObservationSource.SIMULATION -> "Synthetic device test; no live sensor alert."
                observation.quality.state != StreamQuality.NO_ANOMALIES_OBSERVED -> "Incomplete sensor evidence. Review this heuristic; no confirmed attack."
                else -> "Live heuristic observation. Review evidence; no confirmed attack."
            })
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setContentIntent(open)
            .setAutoCancel(true).setOnlyAlertOnce(false).build()
    }
}
