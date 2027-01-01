package com.motionsalt.saltystudio.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.motionsalt.saltystudio.BuildConfig
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.Prefs
import com.motionsalt.saltystudio.data.ThemeChoice

@Composable
private fun Page(title: String, tag: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        modifier = Modifier.testTag(tag),
        topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { SymbolButton(R.drawable.ic_arrow_back, "Back", onClick = onBack) }) },
    ) { padding -> Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()), content = content) }
}

/** Remembers a folder through the Storage Access Framework. */
@Composable
fun rememberFolderPicker(prefs: Prefs, onPicked: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            prefs.exportFolder = uri
            onPicked()
        }
    }
    return { launcher.launch(null) }
}

@Composable
fun SettingsScreen(theme: ThemeChoice, onTheme: (ThemeChoice) -> Unit, onAbout: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var folder by remember { mutableStateOf(prefs.exportFolder) }
    val pick = rememberFolderPicker(prefs) { folder = prefs.exportFolder }
    Page("Settings", "settings", onBack) {
        Text("Theme", Modifier.padding(16.dp, 8.dp), style = MaterialTheme.typography.titleSmall)
        Choices(listOf("Dark", "Light", "System"), theme.ordinal, Modifier.padding(horizontal = 16.dp)) { onTheme(ThemeChoice.entries[it]) }
        Spacer(Modifier.height(12.dp))
        ListItem(
            headlineContent = { Text("Export folder") },
            supportingContent = { Text(folder?.lastPathSegment ?: "Not chosen yet") },
            modifier = Modifier.clickable(onClick = pick),
        )
        ListItem(headlineContent = { Text("About") }, modifier = Modifier.testTag("openAbout").clickable(onClick = onAbout))
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Page("About", "about", onBack) {
        ListItem(headlineContent = { Text("Salty Studio") }, supportingContent = { Text("By MOTIONSALT") })
        ListItem(headlineContent = { Text("Version") }, supportingContent = { Text(BuildConfig.VERSION_NAME, Modifier.testTag("versionName")) })
        ListItem(headlineContent = { Text("Build number") }, supportingContent = { Text(BuildConfig.VERSION_CODE.toString()) })
        ListItem(
            headlineContent = { Text("Open source licenses") },
            supportingContent = { Text("Placeholder. Uses AndroidX and Material Symbols (Apache 2.0) and nlohmann/json (MIT).") },
        )
    }
}
