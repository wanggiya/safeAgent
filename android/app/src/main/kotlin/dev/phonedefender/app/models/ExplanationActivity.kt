package dev.phonedefender.app.models

import android.app.Application
import android.content.Context
import android.content.Intent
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
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.phonedefender.core.*
import dev.phonedefender.core.actions.CatalogFinding
import dev.phonedefender.core.models.*
import dev.phonedefender.core.posture.*
import dev.phonedefender.core.radio.SensorFindingKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ExplanationNavigation {
    fun intent(context: Context, request: ExplanationRequest, historical: Boolean = false, incomplete: Boolean = false) =
        Intent(context, ExplanationActivity::class.java).putExtra("case", request.incidentId)
            .putExtra("mode", request.finding.mode.name).putExtra("severity", request.severity.name)
            .putExtra("historical", historical).putExtra("incomplete", incomplete).apply {
                when (val finding = request.finding) {
                    is CatalogFinding.Radio -> putExtra("radio", finding.kind.name)
                    is CatalogFinding.Posture -> { putExtra("check", finding.id.name); putExtra("status", finding.status.name) }
                }
            }
    fun parse(intent: Intent): ExplanationRequest? { return try {
        val id = intent.getStringExtra("case") ?: return null
        require(id.length in 1..256)
        val mode = Mode.valueOf(intent.getStringExtra("mode") ?: "")
        val severity = PostureSeverity.valueOf(intent.getStringExtra("severity") ?: "")
        val radio = intent.getStringExtra("radio")
        require((radio != null) != intent.hasExtra("check"))
        val finding = if (radio != null) CatalogFinding.Radio(SensorFindingKind.valueOf(radio), mode)
            else CatalogFinding.Posture(CheckId.valueOf(intent.getStringExtra("check") ?: ""),
                CheckStatus.valueOf(intent.getStringExtra("status") ?: ""), mode)
        ExplanationRequest(id, finding, severity)
    } catch (_: Exception) { null } }
}

class ExplanationViewModel(app: Application) : AndroidViewModel(app) {
    private var runtime = AppExplanations.get(app)
    val session = ExplanationSession(viewModelScope) { request, online -> runtime.router.explain(request, online) }
    val budget = MutableStateFlow<CloudBudgetStatus?>(null)
    fun refresh() {
        runtime = AppExplanations.get(getApplication())
        viewModelScope.launch {
            try {
                budget.value = AppModelControls.get(getApplication()).status()
                if (budget.value?.consent == false && session.state.value.result?.source in
                    setOf(ExplanationSource.CLOUD, ExplanationSource.CLOUD_CACHE)) {
                    session.clearResult()
                }
            } catch (cancel: CancellationException) { throw cancel }
            catch (_: Exception) { budget.value = null; session.clearResult() }
        }
    }
    fun explain() {
        val online = runCatching { runtime.online() }.getOrDefault(false)
        session.start(online); refreshBudgetAfterWork()
    }
    private fun refreshBudgetAfterWork() {
        viewModelScope.launch {
            // StateFlow avoids a polling loop; wait only when an optional request is pending.
            session.state.first { !it.busy }
            refresh()
        }
    }
}

fun routeMessage(reason: RouteReason?): String = when (reason) {
    RouteReason.CLOUD_DISABLED -> "Cloud permission is off. The built-in explanation is available."
    RouteReason.OFFLINE -> "Offline. The built-in explanation remains available."
    RouteReason.NO_PROVIDER -> "No API is configured. Open AI privacy & budget to set one up."
    RouteReason.DAILY_BUDGET -> "Daily cloud limit reached. No request sent."
    RouteReason.INCIDENT_BUDGET -> "This case already reserved its cloud attempt. No new request sent."
    RouteReason.CAPACITY -> "The saved request ledger is full. No request sent."
    RouteReason.CLOCK_ROLLBACK -> "Clock moved backward. Cloud requests are paused."
    RouteReason.STORAGE_UNAVAILABLE -> "Privacy settings could not be verified. No explanation is available from AI."
    RouteReason.CONSENT_CHANGED -> "Privacy settings changed. The pending AI result was discarded."
    RouteReason.INVALID_REQUEST -> "This finding could not be explained. No request sent."
    RouteReason.PROVIDER_FAILED -> "AI was unavailable or returned an invalid result. Any reserved attempt still counts."
    null -> ""
}

class ExplanationActivity : ComponentActivity() {
    private lateinit var vm: ExplanationViewModel
    override fun onResume() { super.onResume(); if (::vm.isInitialized) vm.refresh() }
    override fun onStop() { if (::vm.isInitialized && !isChangingConfigurations) vm.session.cancel(); super.onStop() }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[ExplanationViewModel::class.java]
        val request = ExplanationNavigation.parse(intent)
        if (request != null) vm.session.bind(request)
        setContent {
            val state by vm.session.state.collectAsStateWithLifecycle()
            val budget by vm.budget.collectAsStateWithLifecycle()
            MaterialTheme { Surface(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize().testTag("explanation-list"), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { TextButton(onClick = { finish() }) { Text("Back") }; Text("Finding explanation", style = MaterialTheme.typography.headlineSmall) }
                    if (request == null) item { Text("Finding unavailable. No request was made.", Modifier.testTag("explanation-invalid")) }
                    else {
                        item { Text(request.finding.mode.name, Modifier.testTag("explanation-mode")) }
                        item { Text("Finding snapshot: this screen does not recheck the phone or reconnect a sensor.") }
                        if (intent.getBooleanExtra("historical", false)) item { Text("HISTORICAL — not current sensor state", Modifier.testTag("explanation-history")) }
                        if (intent.getBooleanExtra("incomplete", false)) item { Text("Evidence is incomplete. AI cannot repair missing observations.", Modifier.testTag("explanation-incomplete")) }
                        item { Text("Built-in explanation — available offline", style = MaterialTheme.typography.titleMedium)
                            Text(ExplanationPrivacy.template(request), Modifier.testTag("explanation-template")) }
                        item { Text("AI explains only the generic finding/check type. It does not inspect your network, apps or raw evidence. " +
                            "AI text may be wrong; it cannot confirm attacks, change settings or choose actions.") }
                        item { budget?.let { Text("Cloud attempts today: ${it.used} / ${it.dailyLimit}", Modifier.testTag("explanation-budget")) } }
                        item {
                            Button(onClick = vm::explain, enabled = !state.busy, modifier = Modifier.testTag("explain-ai")) { Text("Explain with AI") }
                            if (state.busy) {
                                Text("Waiting for optional explanation; the template stays available.", Modifier.testTag("explanation-waiting"))
                                TextButton(onClick = { vm.session.cancel() }, modifier = Modifier.testTag("explanation-cancel")) { Text("Cancel") }
                            }
                            if (state.cancelled) Text("Cancelled. Any reserved cloud attempt still counts.", Modifier.testTag("explanation-cancelled"))
                        }
                        state.result?.let { result ->
                            item {
                                Text(when (result.source) {
                                    ExplanationSource.CLOUD -> "Cloud AI explanation — unverified"
                                    ExplanationSource.CLOUD_CACHE -> "Cached cloud AI explanation — generic, unverified"
                                    ExplanationSource.LOCAL -> "On-device AI explanation — unverified"
                                    ExplanationSource.TEMPLATE -> "Using built-in explanation"
                                }, Modifier.testTag("explanation-source"))
                                if (result.source != ExplanationSource.TEMPLATE) Text(result.text, Modifier.testTag("explanation-ai-text"))
                                if (result.reason != null) Text(routeMessage(result.reason), Modifier.testTag("explanation-reason"))
                            }
                        }
                        item { TextButton(onClick = {
                            vm.session.cancel()
                            startActivity(Intent(this@ExplanationActivity, ModelPrivacyActivity::class.java))
                        }, modifier = Modifier.testTag("explanation-privacy")) { Text("AI privacy & budget") } }
                    }
                }
            } }
        }
    }
}
