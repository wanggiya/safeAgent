package dev.phonedefender.app

import android.os.Bundle
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import dev.phonedefender.app.posture.PostureActivity
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.phonedefender.core.*
import dev.phonedefender.simulation.*
import dev.phonedefender.app.sensor.*

private val Forest = Color(0xFF174D40)
private val Ink = Color(0xFF172F29)
private val Paper = Color(0xFFF5F6F0)
private val Muted = Color(0xFF5D6D64)
private val Lime = Color(0xFFD9F3B4)
private val Amber = Color(0xFF785500)

class MainActivity : ComponentActivity() {
    private val usbPermission = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != SensorUsb.PERMISSION) return
            val manager = getSystemService(android.hardware.usb.UsbManager::class.java)
            if (SensorUsb.devices(this@MainActivity).singleOrNull()?.let { manager.hasPermission(it) } == true) {
                SensorUsb.connect(this@MainActivity)
            } else SensorStatusStore.transition("USB permission denied — tap Connect to retry", SensorStatusStore.state.value.running)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ContextCompat.registerReceiver(this, usbPermission, IntentFilter(SensorUsb.PERMISSION), ContextCompat.RECEIVER_NOT_EXPORTED)
        val model = ViewModelProvider(this)[PhoneDemoViewModel::class.java]
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Forest, onPrimary = Color.White, secondary = Forest,
                background = Paper, surface = Color.White, onSurface = Ink
            )) {
                val state by model.state.collectAsStateWithLifecycle()
                PhoneDemo(state, model::run, model::open, model::close, model::refresh) { SensorUsb.connect(this) }
            }
        }
    }
    override fun onDestroy() { unregisterReceiver(usbPermission); super.onDestroy() }
}

@Composable
private fun PhoneDemo(
    state: PhoneUiState,
    run: (PhoneScenario) -> Unit,
    open: (String) -> Unit,
    close: () -> Unit,
    retry: () -> Unit,
    connectSensor: () -> Unit
) {
    var history by rememberSaveable { mutableStateOf(false) }
    var scenarioName by rememberSaveable { mutableStateOf(PhoneScenario.BLOCK.name) }
    val selectedScenario = PhoneScenario.valueOf(scenarioName)
    val record = state.records.firstOrNull { it.incident.context.incidentId == state.selectedId }
    val listState = rememberLazyListState()
    LaunchedEffect(history, state.selectedId, state.running) { listState.scrollToItem(0) }
    BackHandler(enabled = record != null || history) { if (record != null) close() else history = false }
    Scaffold(
        containerColor = Paper,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                NavigationBarItem(selected = !history, onClick = { history = false; close() },
                    icon = { Text("01", fontWeight = FontWeight.Bold) }, label = { Text("Test lab") },
                    modifier = Modifier.testTag("tab-lab"))
                NavigationBarItem(selected = history, onClick = { history = true; close() },
                    icon = { Text("02", fontWeight = FontWeight.Bold) }, label = { Text("History") },
                    modifier = Modifier.testTag("tab-history"))
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding).testTag("demo-list").semantics {
                stateDescription = when {
                    state.loading -> "Loading"
                    state.running -> "Running"
                    state.error != null -> "Needs attention"
                    else -> "Ready"
                }
            },
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(46.dp).background(Forest, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Text("PD", color = Lime, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("PHONE DEFENDER", color = Forest, style = MaterialTheme.typography.labelLarge)
                        Text(if (record != null) "Test results" else if (history) "Your test history" else "Your test lab",
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Surface(color = Color(0xFFFFEDBF), shape = RoundedCornerShape(12.dp)) {
                    Text("DEMO MODE  ·  Real protection is off", Modifier.fillMaxWidth().padding(12.dp),
                        color = Amber, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (state.error != null) item {
                SectionCard {
                    Text("Something needs attention", fontWeight = FontWeight.Bold)
                    Text(state.error)
                    OutlinedButton(onClick = retry, enabled = !state.running && !state.loading) { Text("Retry") }
                }
            }
            if (!history && record == null) item { SensorPanel(connectSensor) }
            if (!history && record == null) item {
                SectionCard {
                    Text("Radio findings", style = MaterialTheme.typography.titleMedium)
                    Text("Live heuristic observations, evidence and offline explanations. Examples are labelled simulation.")
                    val context = androidx.compose.ui.platform.LocalContext.current
                    Button(onClick = { context.startActivity(Intent(context, dev.phonedefender.app.findings.RadioFindingsActivity::class.java)) },
                        modifier = Modifier.testTag("open-radio-findings")) { Text("Open radio findings") }
                }
            }
            if (!history && record == null) item {
                SectionCard {
                    Text("Phone security checks", style = MaterialTheme.typography.titleMedium)
                    Text("Read-only checks for lock, updates, powerful app access and network configuration.")
                    val context = androidx.compose.ui.platform.LocalContext.current
                    Button(onClick = { context.startActivity(Intent(context, PostureActivity::class.java)) },
                        modifier = Modifier.testTag("open-posture")) { Text("Open phone checks") }
                }
            }
            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                Button(onClick = { context.startActivity(Intent(context,
                    dev.phonedefender.app.investigation.InvestigationsActivity::class.java)) },
                    modifier = Modifier.testTag("open-investigations")) { Text("Finding investigations") }
            }
            if (!history && record == null) item {
                val context = androidx.compose.ui.platform.LocalContext.current
                OutlinedButton(onClick = { context.startActivity(Intent(context,
                    dev.phonedefender.app.models.ModelPrivacyActivity::class.java)) },
                    modifier = Modifier.testTag("open-model-privacy")) { Text("AI privacy & budget") }
            }
            if (state.loading || state.running) item {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
                        Column {
                            Text(if (state.loading) "Opening saved tests" else "Running your test", fontWeight = FontWeight.Bold)
                            Text(if (state.loading) "Checking the previous demo session." else "Checking safety rules and recording results.",
                                color = Muted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (record != null) {
                item { TextButton(onClick = close) { Text(if (history) "Back to history" else "Back to test lab") } }
                item { ResultCard(record) }
                item { EvidenceCard(record) }
                item {
                    Text("What happened", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("A timeline from the actual simulated investigation.", color = Muted)
                }
                items(record.incident.timeline, key = { it.sequence }) { event ->
                    TimelineRow(event)
                }
                item { TechnicalDetails(record) }
                item {
                    Button(onClick = { close(); history = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text("Try another test")
                    }
                }
            } else if (history) {
                item {
                    Text("Saved on this phone", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Open a test to review its result and evidence.", color = Muted)
                }
                if (state.records.isEmpty() && !state.loading) item {
                    SectionCard {
                        Text("Your first test starts here", style = MaterialTheme.typography.titleMedium)
                        Text("Run a scenario in the test lab. Its result will appear here, even after you close the app.", color = Muted)
                        Button(onClick = { history = false }) { Text("Open test lab") }
                    }
                }
                items(state.records, key = { it.incident.context.incidentId }) { saved ->
                    Card(onClick = { open(saved.incident.context.incidentId) },
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            StatusMark(saved.passed)
                            Column(Modifier.weight(1f)) {
                                Text(saved.scenario?.title ?: "Saved test", fontWeight = FontWeight.Bold)
                                Text(if (saved.passed) "Passed · simulated test" else if (!saved.finished) "Interrupted · review details" else "Needs attention",
                                    color = Muted, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text("View", color = Forest, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                item {
                    Box(Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(Forest, Color(0xFF2C6950))), RoundedCornerShape(24.dp)
                    ).padding(24.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("LEARN BY TRYING", color = Lime, style = MaterialTheme.typography.labelLarge)
                            Text("Try it.\nSee the evidence.", color = Color.White,
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Text("Explore safe test scenarios without changing your phone's traffic.", color = Color(0xFFE0EADF))
                            Text("4 scenarios  ·  No hardware needed", color = Lime, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                item {
                    Text("Choose a test", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("No terminal, account, or ESP32 required.", color = Muted)
                }
                items(PhoneScenario.entries) { scenario ->
                    val selected = scenario == selectedScenario
                    Card(onClick = { scenarioName = scenario.name }, enabled = !state.running && !state.loading,
                        modifier = Modifier.fillMaxWidth().testTag("scenario-" + scenario.name),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Forest else Color(0xFFDEE4DC)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFFEBF2E7) else Color.White)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            RadioButton(selected = selected, onClick = null)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(scenario.title, fontWeight = FontWeight.Bold)
                                Text(scenario.description, color = Muted, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                item {
                    Button(onClick = { run(selectedScenario) }, enabled = !state.loading && !state.running && state.error == null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("run-test"),
                        shape = RoundedCornerShape(16.dp)) {
                        Text("Run selected test", style = MaterialTheme.typography.titleMedium)
                    }
                }
                item {
                    Text("All requests, model responses, and blocks in this demo are simulated. Results are saved locally; no real phone traffic is inspected.",
                        color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun StatusMark(passed: Boolean) {
    Box(Modifier.size(40.dp).background(if (passed) Lime else Color(0xFFFFEDBF), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center) {
        Text(if (passed) "✓" else "!", fontWeight = FontWeight.Bold, color = if (passed) Forest else Amber)
    }
}

@Composable
private fun ResultCard(record: PhoneTestRecord) {
    SectionCard {
        StatusMark(record.passed)
        Text(if (record.passed) "All checks passed" else if (!record.finished) "Test interrupted" else "Needs attention",
            modifier = Modifier.testTag("result-title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(record.scenario?.title ?: "Saved test", fontWeight = FontWeight.SemiBold)
        Text(if (!record.finished) "This saved test did not finish. Start a fresh test to try again." else when (record.scenario) {
            PhoneScenario.BLOCK -> "The test destination was blocked, other requests kept flowing, and access returned after simulated expiry."
            PhoneScenario.BENIGN -> "Harmless test activity finished without creating a block."
            PhoneScenario.INVALID -> "The broken model response was stopped before any action was applied."
            PhoneScenario.RECOVERY -> "An interruption was simulated. Recovery removed the test block without applying it a second time."
            null -> "Review the timeline for this saved investigation."
        }, color = Muted)
        Text("Simulated result · not a live protection assessment", color = Forest, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun EvidenceCard(record: PhoneTestRecord) {
    val checks = when (record.scenario) {
        PhoneScenario.BLOCK -> listOf("Exact destination checked", "Allowed control kept working", "Expiry restored access")
        PhoneScenario.BENIGN -> listOf("Harmless activity reviewed", "No block created")
        PhoneScenario.INVALID -> listOf("Broken response rejected", "No enforcement action applied")
        PhoneScenario.RECOVERY -> listOf("Saved action reconciled", "Test block removed", "No duplicate application")
        null -> emptyList()
    }
    SectionCard {
        Text("Checks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        checks.forEach { label ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (record.passed) "✓" else "○", color = Forest, fontWeight = FontWeight.Bold)
                Text(label)
            }
        }
        if (!record.passed) Text("These checks are not all confirmed. Review the timeline.", color = Amber)
    }
}

@Composable
private fun TimelineRow(event: TimelineEvent) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Box(Modifier.size(30.dp).background(Color(0xFFE3EBDD), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Text(event.sequence.toString(), color = Forest, style = MaterialTheme.typography.labelMedium)
        }
        Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
            Text(when (event.state) {
                IncidentState.OBSERVED -> "Test activity observed"
                IncidentState.INVESTIGATING -> "Investigation started"
                IncidentState.CHALLENGING -> "Alternative explanations checked"
                IncidentState.PROPOSING -> "Response planned"
                IncidentState.VALIDATING -> "Safety rules checked"
                IncidentState.AWAITING_APPROVAL -> "Waiting for approval"
                IncidentState.EXECUTING -> "Temporary test block requested"
                IncidentState.VERIFYING -> "Endpoint evidence checked"
                IncidentState.CLOSED -> "Investigation recorded"
                IncidentState.CLOSED_NO_ACTION -> "No block needed"
                IncidentState.REJECTED -> "Proposal rejected"
                IncidentState.INCONCLUSIVE -> "Investigation stopped"
                IncidentState.ROLLING_BACK -> "Test rule cleanup started"
                IncidentState.UNRESOLVED -> "Follow-up needed"
            }, fontWeight = FontWeight.SemiBold)
            if (event.detail.startsWith("Phone demo finished:")) Text("Test checks completed and saved.", color = Muted,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TechnicalDetails(record: PhoneTestRecord) {
    var expanded by rememberSaveable(record.incident.context.incidentId) { mutableStateOf(false) }
    SectionCard {
        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide technical details" else "Show technical details") }
        if (expanded) {
            Text("Policy: " + record.incident.context.policyVersion)
            Text("Mode: SIMULATION")
            Text("Core state: " + record.incident.state)
            Text("Evidence references: " + record.action?.verification?.evidenceIds.orEmpty().joinToString())
            record.incident.timeline.forEach { Text(it.sequence.toString() + ". " + it.detail,
                style = MaterialTheme.typography.bodySmall, color = Muted) }
        }
    }
}
