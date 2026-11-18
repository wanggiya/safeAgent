package dev.phonedefender.app.findings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.phonedefender.app.sensor.SensorStatusStore
import dev.phonedefender.core.radio.*

class RadioFindingsActivity : ComponentActivity() {
    private val resumed = mutableIntStateOf(0)
    override fun onResume() { super.onResume(); resumed.intValue++ }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme {
            val observations by RadioFindings.state.collectAsStateWithLifecycle()
            val sensor by SensorStatusStore.state.collectAsStateWithLifecycle()
            val epochMatches = intent.getStringExtra("observation_epoch") == RadioFindings.epoch
            var selected by rememberSaveable { mutableStateOf(if (epochMatches) intent.getLongExtra("observation_id", -1) else -1L) }
            var expired by rememberSaveable { mutableStateOf(intent.hasExtra("observation_id") && !epochMatches) }
            var settingsRevision by remember { mutableIntStateOf(0) }
            val enabled = remember(resumed.intValue, settingsRevision) { RadioAlerts.enabled(this) }
            val permitted = remember(resumed.intValue, settingsRevision) { RadioAlerts.permitted(this) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                RadioAlerts.setEnabled(this, granted); settingsRevision++
            }
            BackHandler(enabled = selected >= 0 || expired) { selected = -1; expired = false }
            Scaffold { padding ->
                LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("radio-findings-list"),
                    contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        Text("Radio findings", style = MaterialTheme.typography.headlineMedium)
                        Text("Heuristic observations, not confirmed attacks. No protection actions or LLM investigation.")
                    }
                    item {
                        Text("Stored only in this app process; up to 50 groups. Restarting the process clears them.")
                        Text("Current sensor: ${sensor.message}")
                        Text("Current stream quality: ${sensor.quality.state}")
                        if (sensor.quality.state == StreamQuality.DEGRADED) Text("Current sensor evidence is incomplete.")
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { if (selected >= 0 || expired) { selected = -1; expired = false } else finish() },
                                modifier = Modifier.testTag("radio-back")) { Text(if (selected >= 0 || expired) "Back to findings" else "Back to app") }
                        }
                    }
                    if (selected >= 0 || expired) {
                        val observation = observations.firstOrNull { it.id == selected }
                        if (expired || observation == null) item { Text("Finding no longer available: process restarted or group evicted.", Modifier.testTag("radio-expired")) }
                        else {
                            val explanation = RadioExplanations.forKind(observation.kind)
                            item { Text(observation.source.name, Modifier.testTag("radio-detail-source"), style = MaterialTheme.typography.labelLarge) }
                            item { Text(explanation.title, style = MaterialTheme.typography.titleLarge) }
                            item { Text("Grouped triggers: ${observation.triggers}. This group may cover different access points; it is not an incident identity.") }
                            item { Text("Connection ${observation.connection}; first ${observation.firstMillis} ms, latest ${observation.lastMillis} ms (phone uptime).") }
                            item { Text("Evidence quality at trigger(s): ${observation.quality.state}; ${observation.quality.issues.joinToString()}", Modifier.testTag("radio-detail-quality")) }
                            item { Text("Latest numeric evidence: ${observation.evidence.report()}") }
                            item { Text("Observed", style = MaterialTheme.typography.titleMedium); Text(explanation.observed) }
                            item { Text("Benign alternatives", style = MaterialTheme.typography.titleMedium); Text(explanation.alternatives) }
                            item { Text("Limits and uncertainty", style = MaterialTheme.typography.titleMedium); Text(explanation.limits) }
                            item { Text("Safe next steps", style = MaterialTheme.typography.titleMedium); Text(explanation.nextSteps) }
                        }
                    } else {
                        item {
                            Text(when { !enabled -> "Alerts off"; !permitted -> "Alerts enabled in app, blocked by Android"; else -> "Alerts enabled; channel settings also apply" }, Modifier.testTag("radio-alert-status"))
                            Button(onClick = {
                                if (enabled) RadioAlerts.setEnabled(this@RadioFindingsActivity, false)
                                else if (Build.VERSION.SDK_INT >= 33 && !permitted) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else RadioAlerts.setEnabled(this@RadioFindingsActivity, true)
                                settingsRevision++
                            }, modifier = Modifier.testTag("radio-alert-toggle")) { Text(if (enabled) "Disable alerts" else "Enable alerts") }
                            TextButton(onClick = { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) }) { Text("Android notification settings") }
                            Text("Only new live groups can notify, at most one candidate per 30 seconds. Repeated triggers stay visible here. Examples never notify.")
                        }
                        item {
                            OutlinedButton(onClick = { RadioFindings.example(this@RadioFindingsActivity) },
                                modifier = Modifier.testTag("radio-example")) { Text("Preview example (simulation)") }
                            TextButton(onClick = { RadioFindings.clearExamples() }) { Text("Clear examples") }
                        }
                        if (observations.isEmpty()) item { Text("No observations in this app process.", Modifier.testTag("radio-empty")) }
                        items(observations, key = { it.id }) { observation ->
                            OutlinedButton(onClick = { selected = observation.id }, modifier = Modifier.fillMaxWidth().testTag("radio-entry-${observation.id}")) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text("${observation.source.name} · ${RadioExplanations.forKind(observation.kind).title}")
                                    Text("${observation.triggers} triggers · connection ${observation.connection} · ${observation.quality.state}")
                                }
                            }
                        }
                    }
                }
            }
        } }
    }
}
