package dev.phonedefender.app.models

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.phonedefender.core.models.CloudBudgetStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

data class ModelPrivacyState(val status: CloudBudgetStatus? = null, val busy: Boolean = false, val failed: Boolean = false)
class ModelPrivacyViewModel(app: Application) : AndroidViewModel(app) {
    val state = MutableStateFlow(ModelPrivacyState())
    private val controls = AppModelControls.get(app)
    init { refresh() }
    fun refresh() = update { }
    fun consent(enabled: Boolean) = update { controls.consent(enabled) }
    fun limit(value: Int) = update { controls.limit(value) }
    private fun update(change: suspend () -> Unit) {
        if (state.value.busy) return
        state.value = state.value.copy(busy = true, failed = false)
        viewModelScope.launch {
            try { change(); state.value = ModelPrivacyState(controls.status()) }
            catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { state.value = ModelPrivacyState(failed = true) }
        }
    }
}
class ModelPrivacyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vm = ViewModelProvider(this)[ModelPrivacyViewModel::class.java]
        setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("AI privacy & budget", style = MaterialTheme.typography.headlineSmall) }
                        item { Text("Cloud explanations are not connected yet. No API requests are made by this build. " +
                            "Real API testing is planned after the explanation screen is ready.") }
                        item { Text("When available, cloud explanations will share only the finding type, status, severity and simulation label. " +
                            "Network names, addresses, app names, device IDs and raw evidence are excluded. " +
                            "This still reveals the general security check or finding to the chosen provider.") }
                        item { Text("Rules, alerts and offline templates continue without a model. AI text cannot change settings or choose actions.") }
                        if (state.failed) item {
                            Text("Could not read or save privacy settings. Cloud use is unavailable.", Modifier.testTag("model-settings-error"))
                            Button(onClick = { vm.refresh() }) { Text("Retry") }
                        }
                        state.status?.let { status ->
                            item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (status.consent) "Cloud permission: on" else "Cloud permission: off")
                                    Switch(status.consent, onCheckedChange = { vm.consent(it) }, enabled = !state.busy,
                                        modifier = Modifier.testTag("cloud-consent"))
                                }
                            }
                            item { Text("Cloud attempts today: ${status.used} / ${status.dailyLimit}; ${status.remaining} remaining.",
                                Modifier.testTag("cloud-budget")) }
                            item { Text("Failed requests count. The limit is requests, not a money or token cap. " +
                                "UTC day rollover resets the daily count; restarting or switching permission off does not. " +
                                "Each finding case can reserve at most one cloud request.") }
                            if (status.clockRollback) item { Text("The clock moved backward. New cloud requests are paused until it catches up.") }
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedButton(onClick = { vm.limit((status.dailyLimit - 1).coerceAtLeast(0)) },
                                        enabled = !state.busy && status.dailyLimit > 0, modifier = Modifier.testTag("budget-less")) { Text("Lower limit") }
                                    OutlinedButton(onClick = { vm.limit((status.dailyLimit + 1).coerceAtMost(100)) },
                                        enabled = !state.busy && status.dailyLimit < 100, modifier = Modifier.testTag("budget-more")) { Text("Raise limit") }
                                }
                            }
                        }
                        item { TextButton(onClick = { finish() }) { Text("Back") } }
                    }
                }
            }
        }
    }
}
