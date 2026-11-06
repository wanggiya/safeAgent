package dev.phonedefender.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.phonedefender.simulation.Demo
import dev.phonedefender.simulation.DemoReport
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                var report by remember { mutableStateOf<DemoReport?>(null) }
                var running by remember { mutableStateOf(false) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(20.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Simulation - no live phone protection", style = MaterialTheme.typography.titleLarge)
                        Text("In-memory prototype. No VPN, model API, USB or persistent protection.")
                        fun runScenario(benign: Boolean, malformed: Boolean = false) {
                            scope.launch {
                                running = true
                                try { report = Demo.run(benign, malformed) } finally { running = false }
                            }
                        }
                        Button(onClick = { runScenario(false) }, enabled = !running) { Text("Run temporary block") }
                        Button(onClick = { runScenario(true) }, enabled = !running) { Text("Run benign traffic") }
                        Button(onClick = { runScenario(false, true) }, enabled = !running) { Text("Run invalid model response") }
                        report?.let { result ->
                            Text("Incident timeline", style = MaterialTheme.typography.titleMedium)
                            result.result.timeline.forEach { Text("${it.sequence}. ${it.state}\n${it.detail}") }
                            Text("Simulated outcome: ${result.result.verification?.outcome ?: result.result.state}")
                            Text("Target available after simulated expiry: ${result.restoredAfterExpiry}")
                            Text("Simulated endpoint receipts: ${result.arrivals.size}")
                        }
                    }
                }
            }
        }
    }
}
