package com.motionsalt.saltystudio.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.BuildConfig
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.Prefs
import com.motionsalt.saltystudio.data.ThemeChoice
import com.motionsalt.saltystudio.design.*

@Composable
private fun Page(title: String, tag: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    SaltyScreen(tag, title, onBack, R.drawable.ic_arrow_back) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()), content = content)
    }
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
fun isDark(choice: ThemeChoice) = when (choice) {
    ThemeChoice.DARK -> true
    ThemeChoice.LIGHT -> false
    ThemeChoice.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
}

@Composable
fun SettingsScreen(theme: ThemeChoice, onTheme: (ThemeChoice) -> Unit, onAbout: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var folder by remember { mutableStateOf(prefs.exportFolder) }
    val pick = rememberFolderPicker(prefs) { folder = prefs.exportFolder }
    Page("Settings", "settings", onBack) {
        SectionHeader("Theme")
        Choices(listOf("Dark", "Light", "System"), theme.ordinal, Modifier.padding(horizontal = Space.l)) { onTheme(ThemeChoice.entries[it]) }
        Spacer(Modifier.height(Space.m))
        ListRow("Export folder", subtitle = folder?.lastPathSegment ?: "Not chosen yet", onClick = pick)
        ListRow("About", Modifier.testTag("openAbout"), onClick = onAbout)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit, onGallery: () -> Unit) {
    // Hidden debug menu: hold the version.
    var menu by remember { mutableStateOf(false) }
    Page("About", "about", onBack) {
        ListRow("Salty Studio", subtitle = "By MOTIONSALT")
        Box {
            ListRow(
                "Version", Modifier.testTag("version_row").combinedClickable(onClick = {}, onLongClick = { menu = true }),
                subtitle = BuildConfig.VERSION_NAME, subtitleModifier = Modifier.testTag("versionName"),
            )
            SaltyMenu(menu, { menu = false }, listOf(MenuEntry("Component gallery", "open_gallery", onClick = onGallery)), "debug_menu")
        }
        ListRow("Build number", subtitle = BuildConfig.VERSION_CODE.toString())
        ListRow("Open source licenses", subtitle = "Placeholder. Uses AndroidX and Material Symbols (Apache 2.0) and nlohmann/json (MIT).")
    }
}
