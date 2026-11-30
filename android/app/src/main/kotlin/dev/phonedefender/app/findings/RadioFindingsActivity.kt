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
import kotlinx.coroutines.CancellationException
import java.time.Instant
import dev.phonedefender.app.actions.*
import dev.phonedefender.core.Mode
import dev.phonedefender.core.actions.*

class RadioFindingsActivity : ComponentActivity() {
    private val resumed = mutableIntStateOf(0)
    override fun onResume() { super.onResume(); resumed.intValue++ }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme {
            val observations by RadioFindings.state.collectAsStateWithLifecycle()
            val sensor by SensorStatusStore.state.collectAsStateWithLifecycle()
            val saves by RadioFindings.saveState.collectAsStateWithLifecycle()
            var selected by rememberSaveable { mutableStateOf(intent.getLongExtra("observation_id", -1)) }
            val actionPrefs = remember { ActionPreferences(this@RadioFindingsActivity) }
            var actionLevel by remember { mutableStateOf(actionPrefs.level()) }
            // Notification links resolve a durable snapshot, never reinterpret an old ID as live.
            var savedEpoch by rememberSaveable { mutableStateOf(if (intent.hasExtra("observation_id")) intent.getStringExtra("observation_epoch") else null) }
            var detailsExpanded by rememberSaveable(selected, savedEpoch) { mutableStateOf(false) }
            LaunchedEffect(resumed.intValue) { actionLevel = actionPrefs.level() }
            var expired by remember { mutableStateOf(intent.hasExtra("observation_id") && savedEpoch == null) }
            var history by rememberSaveable { mutableStateOf(false) }
            var filter by rememberSaveable { mutableStateOf(ObservationSource.LIVE) }
            var revision by remember { mutableIntStateOf(0) }
            var page by remember { mutableStateOf(RadioHistoryPage(emptyList(), 0, 0)) }
            var loading by remember { mutableStateOf(false) }
            var historyError by remember { mutableStateOf(false) }
            var savedDetail by remember { mutableStateOf<SavedRadioObservation?>(null) }
            var detailLoading by remember { mutableStateOf(false) }
            var detailError by remember { mutableStateOf(false) }
            LaunchedEffect(history, filter, resumed.intValue, revision) {
                if (history) {
                    loading = true; historyError = false; page = RadioHistoryPage(emptyList(), 0, 0)
                    try { page = RadioFindings.saved(this@RadioFindingsActivity, filter) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { historyError = true }
                    finally { loading = false }
                }
            }
            LaunchedEffect(savedEpoch, selected) {
                val epoch = savedEpoch
                if (epoch != null && selected > 0) {
                    detailLoading = true; detailError = false; expired = false
                    try {
                        savedDetail = RadioFindings.saved(this@RadioFindingsActivity, epoch, selected)
                        expired = savedDetail == null
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { detailError = true }
                    finally { detailLoading = false }
                }
            }
            var settingsRevision by remember { mutableIntStateOf(0) }
            val enabled = remember(resumed.intValue, settingsRevision) { RadioAlerts.enabled(this) }
            val permitted = remember(resumed.intValue, settingsRevision) { RadioAlerts.permitted(this) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                RadioAlerts.setEnabled(this, granted); settingsRevision++
            }
            fun back() {
                if (selected >= 0 || expired) { selected = -1; savedEpoch = null; savedDetail = null; expired = false }
                else if (history) history = false else finish()
            }
            BackHandler(enabled = selected >= 0 || expired || history) { back() }
            Scaffold { padding ->
                LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("radio-findings-list"),
                    contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item {
                        Text("Radio findings", style = MaterialTheme.typography.headlineMedium)
                        Text("Heuristic observations, not confirmed attacks. Optional AI explains generic finding types; it cannot take protection actions.")
                    }
                    item { ActionLevelPicker(actionLevel) { actionLevel = it } }
                    item {
                        Text("Current process: up to 50 groups. Saved history: up to 500 live / 50 simulation groups, up to seven days.")
                        if (saves.pending > 0) Text("Saving ${saves.pending} changes. Sudden shutdown can lose pending changes.", Modifier.testTag("radio-saving"))
                        if (saves.incomplete) Text("History may be incomplete: a save failed or could not be queued.", Modifier.testTag("radio-save-error"))
                        Text("Current sensor: ${sensor.message}")
                        Text("Current stream quality: ${sensor.quality.state}")
                        if (sensor.quality.state == StreamQuality.DEGRADED) Text("Current sensor evidence is incomplete.")
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { back() }, modifier = Modifier.testTag("radio-back")) {
                                Text(if (selected >= 0 || expired) "Back to findings" else if (history) "Back to current" else "Back to app")
                            }
                        }
                    }
                    if (selected >= 0 || expired) {
                        val observation = if (savedEpoch != null) savedDetail?.observation else observations.firstOrNull { it.id == selected }
                        if (savedEpoch != null && (detailLoading || (savedDetail == null && !expired && !detailError))) item { Text("Loading saved finding", Modifier.testTag("radio-history-loading")) }
                        else if (detailError) item { Text("Saved finding could not be loaded; it has not been cleared.") }
                        else if (expired || observation == null) item { Text("Finding no longer available: not saved, expired or evicted.", Modifier.testTag("radio-expired")) }
                        else {
                            val explanation = RadioExplanations.forKind(observation.kind)
                            if (savedEpoch != null) item {
                                Text("HISTORICAL RECORD — not current sensor state", Modifier.testTag("radio-historical"))
                                Text("Last saved ${Instant.ofEpochMilli(savedDetail!!.lastSavedAtMillis)}. Explanations use current templates.")
                            }
                            item { Text(observation.source.name, Modifier.testTag("radio-detail-source"), style = MaterialTheme.typography.labelLarge) }
                            item {
                                if (observation.quality.state == StreamQuality.DEGRADED) Text("Evidence is incomplete; some sensor observations may be missing.")
                                FindingActionCard(CatalogFinding.Radio(observation.kind,
                                    if (observation.source == ObservationSource.LIVE) Mode.LIVE else Mode.SIMULATION),
                                    actionLevel, "radio-action", explanation.title,
                                    "This pattern has benign explanations and is not a confirmed attack.",
                                    onExpandedChange = { detailsExpanded = it }) { }
                            }
                            item {
                                TextButton(onClick = {
                                    val request = dev.phonedefender.core.models.ExplanationRequest(
                                        dev.phonedefender.core.FindingAdapters.radioIncidentId(savedEpoch ?: RadioFindings.epoch,
                                            observation.id, observation.source),
                                        CatalogFinding.Radio(observation.kind, if (observation.source == ObservationSource.LIVE) Mode.LIVE else Mode.SIMULATION))
                                    startActivity(dev.phonedefender.app.models.ExplanationNavigation.intent(this@RadioFindingsActivity,
                                        request, historical = savedEpoch != null, incomplete = observation.quality.state == StreamQuality.DEGRADED))
                                }, modifier = Modifier.testTag("radio-open-explanation")) { Text("Explain this finding") }
                            }
                            item {
                                TextButton(onClick = {
                                    startActivity(Intent(this@RadioFindingsActivity,
                                        dev.phonedefender.app.investigation.InvestigationsActivity::class.java)
                                        .putExtra("case_id", dev.phonedefender.core.FindingAdapters.radioIncidentId(
                                            savedEpoch ?: RadioFindings.epoch, observation.id, observation.source)))
                                }, modifier = Modifier.testTag("radio-open-investigation")) { Text("View saved investigation") }
                                Text("Shows the first accepted finding. Opening this link does not create an investigation.")
                            }
                            if (detailsExpanded) {
                            item { Text("Grouped triggers: ${observation.triggers}. This group may cover different access points; it is not an incident identity.") }
                            item { Text("Connection ${observation.connection}; first ${observation.firstMillis} ms, latest ${observation.lastMillis} ms (phone uptime).") }
                            item { Text("Evidence quality at trigger(s): ${observation.quality.state}; ${observation.quality.issues.joinToString()}", Modifier.testTag("radio-detail-quality")) }
                            item { Text("Latest numeric evidence: ${observation.evidence.report()}") }
                            item { Text("Observed", style = MaterialTheme.typography.titleMedium); Text(explanation.observed) }
                            item { Text("Benign alternatives", style = MaterialTheme.typography.titleMedium); Text(explanation.alternatives) }
                            item { Text("Limits and uncertainty", style = MaterialTheme.typography.titleMedium); Text(explanation.limits) }
                            item { Text("Safe next steps", style = MaterialTheme.typography.titleMedium); Text(explanation.nextSteps) }
                            }
                        }
                    } else {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { history = false }, modifier = Modifier.testTag("radio-current-tab")) { Text("Current") }
                                TextButton(onClick = { history = true; revision++ }, modifier = Modifier.testTag("radio-history-tab")) { Text("Saved history") }
                            }
                        }
                        if (history) {
                            item {
                                Text("HISTORICAL — saved observations do not reconnect a sensor or replay alerts.")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ObservationSource.entries.forEach { source -> TextButton(onClick = { filter = source },
                                        modifier = Modifier.testTag("radio-filter-${source.name}")) { Text(source.name) } }
                                }
                                TextButton(onClick = { revision++ }) { Text("Refresh saved history") }
                            }
                            if (loading) item { Text("Loading saved history", Modifier.testTag("radio-history-loading")) }
                            else if (historyError) item { Text("Saved history could not be loaded; existing records were not cleared.") }
                            else {
                                item { Text("Showing ${page.entries.size} of ${page.total} $filter saved groups; latest 100 at most.", Modifier.testTag("radio-history-count")) }
                                if (page.unreadable > 0) item { Text("Some saved rows are unreadable; history may be incomplete.") }
                                items(page.entries, key = { "${it.epoch}:${it.observation.id}" }) { entry ->
                                    OutlinedButton(onClick = { savedDetail = entry; savedEpoch = entry.epoch; selected = entry.observation.id },
                                        modifier = Modifier.fillMaxWidth().testTag("radio-saved-${entry.epoch}-${entry.observation.id}")) {
                                        Column {
                                            Text("HISTORICAL ${entry.observation.source.name} · ${RadioExplanations.forKind(entry.observation.kind).title}")
                                            Text("${entry.observation.triggers} triggers · ${entry.observation.quality.state}")
                                        }
                                    }
                                }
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
                            TextButton(onClick = { RadioFindings.clearExamples() }) { Text("Clear examples (including saved)") }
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
            }
        } }
    }
}
