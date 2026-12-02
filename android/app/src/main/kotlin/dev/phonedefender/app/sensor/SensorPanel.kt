package dev.phonedefender.app.sensor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import android.widget.Toast
import android.os.Handler
import android.os.Looper

private fun reportFeedback(context: Context, message: String, report: String? = null) {
    // Saving resumes through Compose/test dispatchers; Android clipboard/toast always use main.
    Handler(Looper.getMainLooper()).post {
        if (report != null) context.getSystemService(ClipboardManager::class.java).setPrimaryClip(
            ClipData.newPlainText("USB sensor diagnostics", report))
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SensorPanel(connect: () -> Unit) {
    val status by SensorStatusStore.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tools by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().testTag("live-sensor")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Live USB sensor", style = MaterialTheme.typography.titleMedium)
            Text(status.message, Modifier.testTag("sensor-status"))
            Text("Session data quality: ${status.quality.state}", Modifier.testTag("sensor-quality"))
            if (status.quality.issues.isNotEmpty()) Text("Evidence is incomplete: ${status.quality.issues.joinToString()}. Findings need extra caution.")
            Text("${status.events} valid events · ${status.rejected} rejected · ${status.findings} findings")
            Text("Connections: ${status.connections} · interruptions: ${status.interruptions}")
            Text("Successful reconnects: ${status.recoveries}", Modifier.testTag("sensor-recoveries"))
            if (status.rejected > 0) Text("Last rejected input: ${status.lastRejection}")
            if (status.findings > 0) Text("Heuristic counts: ${status.findingCounts.entries.joinToString { "${it.key}=${it.value}" }}. These are not confirmed attacks.")
            Text(status.channelMode)
            Text("Receive-only radio sensing. Open Radio findings for grouped observations and optional alerts. Protection actions are not enabled.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = connect) { Text(if (status.running) "Reconnect / allow USB" else "Connect sensor") }
                if (status.running) OutlinedButton(onClick = {
                    context.stopService(Intent(context, SensorService::class.java))
                }) { Text("Stop") }
            }
            TextButton(onClick = { scope.launch {
                val report = SensorStatusStore.report()
                val saved = SensorReportStore(context).save(report)
                reportFeedback(context, if (saved) "Report copied and saved on this phone" else "Report copied; saving failed", report)
            } }) { Text("Copy connection report") }
            TextButton(onClick = { tools = !tools }) { Text(if (tools) "Hide connection tools" else "Connection tools") }
            if (tools) {
                Text("Reports save privately during monitoring and after disconnect. Only the latest snapshot is kept; it may be stale after restarting.")
                Text("Latest connection: ${status.telemetry.samples} samples, ${status.telemetry.sequenceGaps} missing sequence positions")
                TextButton(onClick = { scope.launch {
                    val report = SensorReportStore(context).read()
                    if (report == null) reportFeedback(context, "No saved report available")
                    else {
                        reportFeedback(context, "Saved report copied", "SAVED SNAPSHOT — may be stale\n$report")
                    }
                } }) { Text("Copy saved report") }
            }
        }
    }
}
