package dev.phonedefender.app.posture

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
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
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.phonedefender.core.posture.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PostureUiState(val running: Boolean = false, val results: List<PostureResult> = emptyList(), val error: Boolean = false)

class PostureViewModel(application: Application) : AndroidViewModel(application) {
    private val mutable = MutableStateFlow(PostureUiState())
    val state = mutable.asStateFlow()
    fun run() {
        if (mutable.value.running) return
        mutable.value = PostureUiState(running = true)
        viewModelScope.launch {
            try {
                val results = withContext(Dispatchers.IO) { PostureAuditor.evaluate(AndroidDeviceStateReader(getApplication()).snapshot()) }
                mutable.value = PostureUiState(results = results)
                val app = getApplication<dev.phonedefender.app.DefenderApplication>()
                results.forEach { result ->
                    dev.phonedefender.core.FindingAdapters.posture(dev.phonedefender.core.RuntimeEpoch.current,
                        result, android.os.SystemClock.elapsedRealtime())?.let(app.findings::submit)
                }
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (_: Exception) { mutable.value = PostureUiState(error = true) }
        }
    }
}

fun postureSummary(results: List<PostureResult>): String = "A4 read-only phone posture (current profile; not a malware verdict)\n" +
    results.joinToString("\n") { "${it.id}=${it.status}/${it.severity}" }

object PostureSettings {
    fun intent(target: SettingsTarget): Intent = Intent(when (target) {
        SettingsTarget.SECURITY -> Settings.ACTION_SECURITY_SETTINGS
        SettingsTarget.UPDATE -> "android.settings.SYSTEM_UPDATE_SETTINGS"
        SettingsTarget.DEVELOPER -> Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
        SettingsTarget.UNKNOWN_APPS -> Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
        SettingsTarget.ACCESSIBILITY -> Settings.ACTION_ACCESSIBILITY_SETTINGS
        SettingsTarget.ADMINS -> "android.settings.DEVICE_ADMIN_SETTINGS"
        SettingsTarget.VPN -> Settings.ACTION_VPN_SETTINGS
        SettingsTarget.NETWORK -> Settings.ACTION_WIRELESS_SETTINGS
        SettingsTarget.WIFI -> Settings.ACTION_WIFI_SETTINGS
        SettingsTarget.APPS -> Settings.ACTION_APPLICATION_SETTINGS
    })
    fun open(context: Context, target: SettingsTarget) {
        try { context.startActivity(intent(target)) }
        catch (_: ActivityNotFoundException) { fallback(context) }
        catch (_: SecurityException) { fallback(context) }
    }
    private fun fallback(context: Context) {
        try { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
        catch (_: ActivityNotFoundException) { /* OEM has no accessible settings activity. */ }
        catch (_: SecurityException) { /* Managed device may forbid opening settings. */ }
    }
}

class PostureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val model = ViewModelProvider(this)[PostureViewModel::class.java]
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            MaterialTheme {
                Scaffold { padding ->
                    LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("posture-list"),
                        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item("header") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { finish() }) { Text("Back") }
                                Text("Phone security checks", style = MaterialTheme.typography.headlineSmall)
                                Text("Live, read-only phone snapshot. Settings are never changed automatically.")
                            }
                        }
                        item("controls") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Run checks to read available security metadata. Results stay on this phone; no radio board or cloud call is needed.")
                                Button(onClick = model::run, enabled = !state.running, modifier = Modifier.testTag("posture-run")) {
                                    Text(if (state.running) "Checking..." else "Run phone checks")
                                }
                                if (state.running) CircularProgressIndicator()
                                if (state.error) Text("Checks could not finish. Retry; no security conclusion was made.")
                            }
                        }
                        if (state.results.isNotEmpty()) {
                            item("summary") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${state.results.count { it.status == CheckStatus.REVIEW }} items to review | ${state.results.count { it.status == CheckStatus.UNKNOWN }} checks without a conclusion",
                                        Modifier.testTag("posture-results-ready"))
                                    Text("Review items may be expected. Observations can have partial coverage; a passing check does not prove the phone safe.")
                                    Text("These checks do not examine app code or messages. Rerun after changing settings.")
                                }
                            }
                            item("copy") {
                                TextButton(onClick = {
                                    getSystemService(ClipboardManager::class.java).setPrimaryClip(
                                        ClipData.newPlainText("Phone posture summary", postureSummary(state.results)))
                                }, modifier = Modifier.testTag("posture-copy")) { Text("Copy summary without app names") }
                            }
                        }
                        items(state.results, key = { it.id.name }) { result ->
                            Card(Modifier.fillMaxWidth().testTag("posture-${result.id}")) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(result.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${result.status} · ${result.severity}")
                                    Text(result.explanation)
                                    result.details.forEach { Text(it) }
                                    TextButton(onClick = { PostureSettings.open(this@PostureActivity, result.settings) }) { Text("Review settings") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
