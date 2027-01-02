package com.motionsalt.saltystudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.motionsalt.saltystudio.data.Prefs
import com.motionsalt.saltystudio.ui.AboutScreen
import com.motionsalt.saltystudio.ui.EditorScreen
import com.motionsalt.saltystudio.ui.HomeScreen
import com.motionsalt.saltystudio.design.SaltyTheme
import com.motionsalt.saltystudio.ui.GalleryScreen
import com.motionsalt.saltystudio.ui.SettingsScreen
import com.motionsalt.saltystudio.ui.isDark

object Routes {
    const val HOME = "home"
    const val EDITOR = "editor/{id}?export={export}"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val GALLERY = "gallery"
    fun editor(id: String, export: Boolean = false) = "editor/$id?export=$export"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        setContent {
            var theme by remember { mutableStateOf(prefs.theme) }
            var monet by remember { mutableStateOf(prefs.monet) }
            var seed by remember { mutableStateOf(prefs.seed) }
            val dark = isDark(theme)
            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            SaltyTheme(dark, seed, monet) {
                // One back stack. Back pops one screen; only Home leaves the app (docs/ARCHITECTURE.md).
                val nav = rememberNavController()
                val back: () -> Unit = { if (nav.previousBackStackEntry != null) nav.popBackStack() }
                NavHost(nav, startDestination = Routes.HOME) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            onOpen = { id, export -> nav.navigate(Routes.editor(id, export)) { launchSingleTop = true } },
                            onSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                        )
                    }
                    composable(Routes.EDITOR) { entry ->
                        EditorScreen(entry.arguments?.getString("id")!!, onBack = back, openExport = entry.arguments?.getString("export") == "true")
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            theme = theme,
                            onTheme = { theme = it; prefs.theme = it },
                            monet = monet, onMonet = { monet = it; prefs.monet = it },
                            seed = seed, onSeed = { seed = it; prefs.seed = it },
                            onAbout = { nav.navigate(Routes.ABOUT) { launchSingleTop = true } },
                            onBack = back,
                        )
                    }
                    composable(Routes.ABOUT) {
                        AboutScreen(onBack = back, onGallery = { nav.navigate(Routes.GALLERY) { launchSingleTop = true } })
                    }
                    composable(Routes.GALLERY) { GalleryScreen(onBack = back) }
                }
            }
        }
    }
}
