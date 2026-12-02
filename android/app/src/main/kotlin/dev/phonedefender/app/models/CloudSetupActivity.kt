package dev.phonedefender.app.models

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import dev.phonedefender.cloud.CloudDialect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class CloudSetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val setup = CloudSetup(this)
        setContent {
            val profile = remember { setup.read() }
            var dialect by remember { mutableStateOf(profile?.dialect ?: CloudDialect.OPENAI_COMPATIBLE) }
            var endpoint by remember { mutableStateOf(profile?.endpoint ?: "") }
            var model by remember { mutableStateOf(profile?.model ?: "") }
            // Never save credentials to a Bundle, ViewModel, log or plain preferences.
            var key by remember { mutableStateOf("") }
            var busy by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf("") }
            val scope = rememberCoroutineScope()
            DisposableEffect(Unit) { onDispose { key = "" } }
            MaterialTheme { Surface(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize().testTag("cloud-setup-list"), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text("Personal API setup", style = MaterialTheme.typography.headlineSmall) }
                    item { Text("Use your own schema-capable provider. The key will be sent only to the HTTPS endpoint you enter. " +
                        "Saving makes no API call and turns cloud permission OFF; review and enable it separately. " +
                        "The key is encrypted on this phone. Do not put it in Git or screenshots.") }
                    item {
                        CloudDialect.entries.forEach { candidate ->
                            TextButton(onClick = { dialect = candidate }, enabled = !busy) {
                                Text((if (candidate == dialect) "Selected: " else "") + candidate.name)
                            }
                        }
                    }
                    item { OutlinedTextField(endpoint, { if (it.length <= 256) endpoint = it }, enabled = !busy,
                        singleLine = true, label = { Text("Full HTTPS API endpoint") }, modifier = Modifier.fillMaxWidth().testTag("cloud-endpoint")) }
                    item { Text("OpenAI-compatible: endpoint ending /v1/chat/completions. Anthropic: endpoint ending /v1/messages. " +
                        "The selected model must support JSON-schema output; no plain-text fallback.") }
                    item { OutlinedTextField(model, { if (it.length <= 128) model = it }, enabled = !busy,
                        singleLine = true, label = { Text("Exact model ID") }, modifier = Modifier.fillMaxWidth().testTag("cloud-model")) }
                    item { OutlinedTextField(key, { if (it.length <= 512) key = it }, enabled = !busy,
                        singleLine = true, visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
                        label = { Text("API key (enter to save or replace)") }, modifier = Modifier.fillMaxWidth().testTag("cloud-key")) }
                    item {
                        Button(onClick = {
                            busy = true; message = ""
                            scope.launch {
                                try {
                                    setup.save(dialect, endpoint.trim(), model.trim(), key)
                                    key = ""; message = "Saved. No request sent. Cloud permission is off."
                                } catch (cancel: CancellationException) { throw cancel }
                                catch (_: Exception) { key = ""; message = "Could not save. Check the endpoint, model and key; no request was sent." }
                                finally { busy = false }
                            }
                        }, enabled = !busy && key.isNotEmpty(), modifier = Modifier.testTag("cloud-save")) { Text("Save without testing") }
                        TextButton(onClick = {
                            busy = true
                            scope.launch {
                                try { setup.remove(); key = ""; message = "Configuration and stored keys removed. Cloud permission is off." }
                                catch (cancel: CancellationException) { throw cancel }
                                catch (_: Exception) { message = "Removal could not finish. Cloud use remains unavailable; retry." }
                                finally { busy = false }
                            }
                        }, enabled = !busy) { Text("Remove API configuration") }
                        if (message.isNotEmpty()) Text(message, Modifier.testTag("cloud-setup-message"))
                    }
                    item { TextButton(onClick = { key = ""; finish() }, enabled = !busy) { Text("Back") } }
                }
            } }
        }
    }
}
