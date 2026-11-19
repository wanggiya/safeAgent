package dev.phonedefender.app.actions

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.phonedefender.core.PolicyEngine
import dev.phonedefender.core.actions.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ActionLevelPicker(level: ProtectionLevel, onChange: (ProtectionLevel) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { ActionPreferences(context) }
    var choosing by rememberSaveable { mutableStateOf(!prefs.chosen()) }
    Column {
        Text("Detail level: ${level.name.lowercase()}")
        Text("All levels use the same available checks. Expert shows technical details.")
        if (choosing) {
            Text("Choose once; you can change this later.")
            Row { ProtectionLevel.entries.forEach { value ->
                TextButton(onClick = { prefs.choose(value); onChange(value); choosing = false },
                    modifier = Modifier.testTag("action-level-$value")) { Text(value.name.lowercase().replaceFirstChar { it.uppercase() }) }
            } }
        } else TextButton(onClick = { choosing = true }) { Text("Change detail level") }
    }
}

/** Only explicit user callbacks can navigate; policy is rechecked again on the button tap. */
@Composable
fun FindingActionCard(finding: CatalogFinding, level: ProtectionLevel, tag: String,
    what: String, why: String, onGuided: () -> Unit = {}, onExpandedChange: ((Boolean) -> Unit)? = null,
    details: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { ActionPreferences(context) }
    val engine = remember { PolicyEngine() }
    val decision = engine.recommend(finding, CatalogContext(finding.mode, level)) as? CatalogDecision.Recommended
    val guided = decision?.recommendation?.definition?.id == ActionCatalog.REVIEW_SETTINGS
    var visible by rememberSaveable(finding) { mutableStateOf<Boolean?>(null) }
    var expanded by rememberSaveable(finding) { mutableStateOf(level == ProtectionLevel.EXPERT) }
    LaunchedEffect(finding) { visible = withContext(Dispatchers.IO) { prefs.claim(finding, guided) } }
    LaunchedEffect(level) { if (level == ProtectionLevel.EXPERT) expanded = true }
    LaunchedEffect(expanded) { onExpandedChange?.invoke(expanded) }
    Card(Modifier.fillMaxWidth().testTag(tag)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(what, style = MaterialTheme.typography.titleMedium)
            Text(why)
            if (visible == true && decision != null) {
                Button(onClick = {
                    val checked = engine.recommend(finding, CatalogContext(finding.mode, level)) as? CatalogDecision.Recommended
                    if (checked?.recommendation?.definition?.id == ActionCatalog.REVIEW_SETTINGS) onGuided()
                    else if (checked?.recommendation?.definition?.id == ActionCatalog.EXPLAIN) expanded = true
                }, modifier = Modifier.testTag("$tag-primary")) { Text(if (guided) "Review this setting" else "Read explanation") }
                TextButton(onClick = { prefs.defer(finding); visible = false }, modifier = Modifier.testTag("$tag-defer")) { Text("Not now") }
            } else if (visible == false && decision != null) {
                Text("Suggestion hidden for now. You can still read the details.", Modifier.testTag("$tag-hidden"))
                TextButton(onClick = { visible = true }, modifier = Modifier.testTag("$tag-show")) { Text("Show recommendation") }
            }
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.testTag("$tag-more")) { Text(if (expanded) "Less detail" else "Learn more") }
            if (expanded) {
                details()
                if (decision != null) TextButton(onClick = { prefs.defer(finding, ignore = true); visible = false },
                    modifier = Modifier.testTag("$tag-ignore")) { Text("I understand; hide this suggestion") }
            }
        }
    }
}
