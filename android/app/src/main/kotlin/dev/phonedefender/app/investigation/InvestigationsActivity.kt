package dev.phonedefender.app.investigation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.phonedefender.app.DefenderApplication
import dev.phonedefender.core.StoredIncident
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InvestigationsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val workflow = (application as DefenderApplication).findings
        val linked = intent.hasExtra("case_id")
        val requestedId = intent.getStringExtra("case_id")?.takeIf { it.matches(Regex("finding-[0-9a-f]{64}")) }
        setContent {
            val queue by workflow.state.collectAsStateWithLifecycle()
            var revision by remember { mutableIntStateOf(0) }
            var records by remember { mutableStateOf<List<StoredIncident>>(emptyList()) }
            var failed by remember { mutableStateOf(false) }
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(queue.completed, revision) {
                loading = true
                try {
                    val history = withContext(Dispatchers.IO) { workflow.history() }
                    records = if (linked) history.filter { it.context.incidentId == requestedId } else history
                    failed = false
                }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed = true }
                finally { loading = false }
            }
            MaterialTheme { Scaffold { padding ->
                LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("investigations-list"),
                    contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        TextButton(onClick = { finish() }) { Text("Back") }
                        Text("Finding investigations", style = MaterialTheme.typography.headlineSmall)
                        Text("Offline templates; no LLM agent or protection action. Saved evidence is historical, not current phone state.")
                        Text("Queued: ${queue.pending}. Up to 150 live / 50 simulation saved cases; duplicates do not create new cases. Pending work can be lost on shutdown.")
                        Text("This process: saved ${queue.saved}; already recorded ${queue.duplicates}. Counters reset when the app process restarts.",
                            Modifier.testTag("investigations-outcomes"))
                        if (queue.incomplete) Text("Incomplete attempts: queue full ${queue.dropped}; case limit ${queue.capacity}; policy rejected ${queue.rejected}; timed out ${queue.timeouts}; storage errors ${queue.storageFailures}. A timeout may occur after a commit; check saved history before retrying.",
                            Modifier.testTag("investigations-failures"))
                        if (queue.incomplete) Text("Some investigations may not have been saved. Review the counts and saved history.", Modifier.testTag("investigations-error"))
                        if (failed) Text("History could not be loaded. Existing data was not cleared.")
                        TextButton(onClick = { revision++ }) { Text("Refresh") }
                        if (linked) {
                            Text("Linked radio investigation", Modifier.testTag("investigation-linked"))
                            if (loading) Text("Loading saved investigation")
                            else if (!failed && records.isEmpty()) Text(
                                "No saved investigation is available for this finding. It may be pending, predate investigation support, or not have been saved. Nothing was created or rerun.",
                                Modifier.testTag("investigation-missing"))
                        }
                        Text("Saved cases: ${records.size}", Modifier.testTag("investigations-count"))
                    }
                    items(records, key = { it.context.incidentId }) { record ->
                        Card(Modifier.fillMaxWidth().testTag("investigation-${record.context.incidentId}")) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${record.mode} / ${record.context.observations.single().origin} / ${record.state}")
                                Text("HISTORICAL • first accepted finding; later group updates are in Radio findings.")
                                record.timeline.forEach { Text("${it.sequence}. ${it.detail}") }
                            }
                        }
                    }
                }
            } }
        }
    }
}
