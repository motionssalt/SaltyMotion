package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.BuildConfig
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.ThemeChoice
import com.motionsalt.saltystudio.design.*
import android.opengl.GLES20
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.os.Build
import com.motionsalt.saltystudio.engine.EglCore
import com.motionsalt.saltystudio.export.Exporter

@Composable
private fun Page(title: String, tag: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    SaltyScreen(tag, title, onBack, R.drawable.ic_arrow_back) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()), content = content)
    }
}

@Composable
fun isDark(choice: ThemeChoice) = when (choice) {
    ThemeChoice.DARK -> true
    ThemeChoice.LIGHT -> false
    ThemeChoice.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
}

@Composable
fun SettingsScreen(
    theme: ThemeChoice, onTheme: (ThemeChoice) -> Unit, monet: Boolean, onMonet: (Boolean) -> Unit,
    seed: Int?, onSeed: (Int?) -> Unit, onAbout: () -> Unit, onBack: () -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    var device by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    Page("Settings", "settings", onBack) {
        SectionHeader("Customization")
        Choices(listOf("Dark", "Light", "System"), theme.ordinal, Modifier.padding(horizontal = Space.l)) { onTheme(ThemeChoice.entries[it]) }
        Spacer(Modifier.height(Space.m))
        if (Build.VERSION.SDK_INT >= 31) Box(Modifier.padding(horizontal = Space.l)) { SwitchRow("Monet dynamic colour", monet, onMonet, "monet_switch") }
        ListRow(
            "Select colour", Modifier.testTag("select_colour"),
            subtitle = when {
                monet && Build.VERSION.SDK_INT >= 31 -> "Ignored while Monet is on"
                seed == null -> "Salty Studio colours"
                else -> "#%06X".format(seed and 0xFFFFFF)
            },
            onClick = { picking = true },
        )
        SectionHeader("About this device and app")
        ListRow("App info", Modifier.testTag("openAbout"), subtitle = "Version ${BuildConfig.VERSION_NAME}", onClick = onAbout)
        ListRow("Device info", Modifier.testTag("device_info"), onClick = { device = true })
        ListRow("Help", Modifier.testTag("help"), onClick = { help = true })
    }
    if (picking) {
        var colour by remember { mutableIntStateOf(seed ?: 0xFF52F0B0.toInt()) }
        SaltyDialog("Select colour", "colour_dialog", "Use colour", { onSeed(colour); picking = false }, { picking = false }) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ColorPicker(colour, { colour = it }, withAlpha = false)
                SaltyButton("Reset to Salty Studio colours", { onSeed(null); picking = false }, Modifier.testTag("colour_reset"), ButtonKind.TEXT)
            }
        }
    }
    if (device) {
        val info by produceState("Reading...") { value = withContext(Dispatchers.Default) { deviceInfo() } }
        SaltyDialog("Device info", "device_dialog", "Close", { device = false }, { device = false }) {
            Column(Modifier.verticalScroll(rememberScrollState())) { SaltyText(info) }
        }
    }
    if (help) SaltyDialog("Help", "help_dialog", "Close", { help = false }, { help = false }) {
        SaltyText(
            "Tap the time above the playhead to add or remove a marker; hold it to choose a colour.\n" +
                "Hold Play for playback options.\nHold a layer's handle and drag to reorder layers.\n" +
                "Hold a project on Home to select several.\nExports are saved in the Salty Studio folder under Movies, Music, Pictures or Documents.",
        )
    }
}

private fun deviceInfo(): String {
    val gpu = runCatching {
        val egl = EglCore()
        try { GLES20.glGetString(GLES20.GL_RENDERER) } finally { egl.release() }
    }.getOrNull() ?: "unknown"
    val encoders = runCatching { Exporter.probe() }.getOrDefault("unknown")
    return "Model: ${Build.MANUFACTURER} ${Build.MODEL}\nAndroid: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})\nGPU: $gpu\n\nVideo encoders:\n$encoders"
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
