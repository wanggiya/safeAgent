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
import dev.phonedefender.core.*
import dev.phonedefender.core.actions.*
import dev.phonedefender.app.actions.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GuidedReview(val before: PostureResult, val token: Long, val awaiting: Boolean = false, val checking: Boolean = false,
    val outcome: GuidedOutcome? = null, val launch: SettingsLaunch? = null)
data class PostureUiState(val running: Boolean = false, val results: List<PostureResult> = emptyList(), val error: Boolean = false,
    val guide: GuidedReview? = null, val rechecked: CheckId? = null)

class PostureViewModel(application: Application) : AndroidViewModel(application) {
    private val mutable = MutableStateFlow(PostureUiState())
    val state = mutable.asStateFlow()
    private var guideToken = 0L
    fun guide(id: CheckId) {
        if (mutable.value.running) return
        val result = mutable.value.results.singleOrNull { it.id == id } ?: return
        val prefs = ActionPreferences(getApplication())
        val decision = PolicyEngine().recommend(CatalogFinding.Posture(id, result.status, Mode.LIVE),
            CatalogContext(Mode.LIVE, prefs.level())) as? CatalogDecision.Recommended
        if (decision?.recommendation?.target is CatalogTarget.Settings) mutable.value = mutable.value.copy(guide = GuidedReview(result, ++guideToken))
    }
    fun closeGuide() {
        val before = mutable.value.guide?.before ?: return
        ActionPreferences(getApplication()).defer(CatalogFinding.Posture(before.id, before.status, Mode.LIVE))
        mutable.value = mutable.value.copy(guide = null)
    }
    fun openGuide(context: Context) {
        val guide = mutable.value.guide ?: return
        if (guide.awaiting || guide.checking) return
        val decision = PolicyEngine().recommend(CatalogFinding.Posture(guide.before.id, guide.before.status, Mode.LIVE),
            CatalogContext(Mode.LIVE, ActionPreferences(getApplication()).level())) as? CatalogDecision.Recommended
        val target = decision?.recommendation?.target as? CatalogTarget.Settings ?: return
        mutable.value = mutable.value.copy(guide = guide.copy(awaiting = true))
        val launched = PostureSettings.open(context, target.screen)
        mutable.value = mutable.value.copy(guide = guide.copy(awaiting = launched != SettingsLaunch.UNAVAILABLE,
            launch = launched, outcome = if (launched == SettingsLaunch.UNAVAILABLE) GuidedOutcome.COULD_NOT_VERIFY else null))
    }
    fun returnedFromSettings() {
        val guide = mutable.value.guide?.takeIf { it.awaiting } ?: return
        mutable.value = mutable.value.copy(guide = guide.copy(awaiting = false, checking = true))
        viewModelScope.launch {
            val after = try { withContext(Dispatchers.IO) {
                PostureAuditor.checks.single { it.id == guide.before.id }.evaluate(AndroidDeviceStateReader(getApplication()).snapshot())
            } } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
            if (mutable.value.guide?.token == guide.token) mutable.value = mutable.value.copy(
                results = mutable.value.results.map { if (after != null && it.id == after.id) after else it },
                rechecked = guide.before.id, guide = guide.copy(awaiting = false, checking = false, outcome = guidedOutcome(guide.before, after)))
        }
    }
    fun run() {
        if (mutable.value.running || mutable.value.guide?.checking == true) return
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

enum class SettingsLaunch { OPENED, FALLBACK, UNAVAILABLE }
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
    fun open(context: Context, target: SettingsTarget): SettingsLaunch {
        return try { context.startActivity(intent(target)); SettingsLaunch.OPENED }
        catch (_: ActivityNotFoundException) { fallback(context) }
        catch (_: SecurityException) { fallback(context) }
    }
    private fun fallback(context: Context): SettingsLaunch {
        return try { context.startActivity(Intent(Settings.ACTION_SETTINGS)); SettingsLaunch.FALLBACK }
        catch (_: ActivityNotFoundException) { SettingsLaunch.UNAVAILABLE }
        catch (_: SecurityException) { SettingsLaunch.UNAVAILABLE }
    }
}

class PostureActivity : ComponentActivity() {
    private lateinit var model: PostureViewModel
    private val resumed = mutableIntStateOf(0)
    override fun onResume() {
        super.onResume(); resumed.intValue++
        if (::model.isInitialized) model.returnedFromSettings()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        model = ViewModelProvider(this)[PostureViewModel::class.java]
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            val prefs = remember { ActionPreferences(this) }
            var level by remember { mutableStateOf(prefs.level()) }
            LaunchedEffect(resumed.intValue) { level = prefs.level() }
            MaterialTheme {
                state.guide?.let { guide ->
                    AlertDialog(onDismissRequest = model::closeGuide,
                        title = { Text("Review ${PostureActionText.title(guide.before.id).lowercase()}") },
                        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PostureActionText.steps(guide.before.id).forEachIndexed { index, step -> Text("${index + 1}. $step") }
                            Text("Only you change settings. A changed observation does not prove the phone safe.")
                            if (guide.launch == SettingsLaunch.FALLBACK) Text("This phone opened general Settings; use the steps above.")
                            if (guide.checking) Text("Checking the current setting...")
                            guide.outcome?.let { Text(when (it) {
                                GuidedOutcome.CHANGED -> "Changed"
                                GuidedOutcome.UNCHANGED -> "Unchanged"
                                GuidedOutcome.COULD_NOT_VERIFY -> "Could not verify"
                            }, Modifier.testTag("guided-outcome")) }
                        } },
                        confirmButton = {
                            if (guide.outcome == null) TextButton(onClick = { model.openGuide(this) },
                                enabled = !guide.awaiting && !guide.checking, modifier = Modifier.testTag("guided-open")) { Text("Open settings") }
                            else TextButton(onClick = model::closeGuide) { Text("Close") }
                        },
                        dismissButton = { TextButton(onClick = model::closeGuide, modifier = Modifier.testTag("guided-defer")) { Text("Not now") } })
                }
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
                                Button(onClick = model::run, enabled = !state.running && state.guide?.checking != true, modifier = Modifier.testTag("posture-run")) {
                                    Text(if (state.running) "Checking..." else "Run phone checks")
                                }
                                if (state.running) CircularProgressIndicator()
                                if (state.error) Text("Checks could not finish. Retry; no security conclusion was made.")
                            }
                        }
                        item("level") { ActionLevelPicker(level) { level = it } }
                        if (state.results.isNotEmpty()) {
                            item("summary") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${state.results.count { it.status == CheckStatus.REVIEW }} items to review | ${state.results.count { it.status == CheckStatus.UNKNOWN }} checks without a conclusion",
                                        Modifier.testTag("posture-results-ready"))
                                    Text("Review items may be expected. Observations can have partial coverage; a passing check does not prove the phone safe.")
                                    Text("These checks do not examine app code or messages. Rerun after changing settings.")
                                    if (state.rechecked != null) Text("Return check attempted for ${PostureActionText.title(state.rechecked!!).lowercase()}; other results are from the last full scan.")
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
                            Column {
                            FindingActionCard(CatalogFinding.Posture(result.id, result.status, Mode.LIVE), level,
                                "posture-${result.id}", PostureActionText.what(result), PostureActionText.why(result.id),
                                onGuided = { model.guide(result.id) }) {
                                    Text("${result.status} · ${result.severity}")
                                    Text(result.explanation)
                                    result.details.forEach { Text(it) }
                            }
                            if (result.status == CheckStatus.REVIEW || result.status == CheckStatus.UNKNOWN) {
                                TextButton(onClick = {
                                    FindingAdapters.posture(RuntimeEpoch.current, result, android.os.SystemClock.elapsedRealtime())?.let { case ->
                                        startActivity(dev.phonedefender.app.models.ExplanationNavigation.intent(this@PostureActivity,
                                            dev.phonedefender.core.models.ExplanationRequest(case.observation.incidentId,
                                                CatalogFinding.Posture(result.id, result.status, Mode.LIVE), result.severity),
                                            incomplete = result.status == CheckStatus.UNKNOWN))
                                    }
                                }, modifier = Modifier.testTag("posture-explain-${result.id}")) { Text("Explain this check") }
                            }
                            }
                        }
                    }
                }
            }
        }
    }
}
