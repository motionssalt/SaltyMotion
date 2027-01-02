package com.motionsalt.saltystudio

import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.media.MediaProbe
import com.motionsalt.saltystudio.model.ProjectDoc
import java.io.File

val instrumentation get() = InstrumentationRegistry.getInstrumentation()
val app get() = instrumentation.targetContext
val device: UiDevice get() = UiDevice.getInstance(instrumentation)
val outDir get() = app.getExternalFilesDir("out")!!

fun log(file: String, line: String) {
    File(outDir, file).appendText(line + "\n")
    android.util.Log.i("SaltyTest", line)
}

fun asset(name: String): File {
    val out = File(app.cacheDir, name.substringAfterLast('/'))
    instrumentation.context.assets.open(name).use { input -> out.outputStream().use { input.copyTo(it) } }
    return out
}

fun cleanApp() {
    File(app.filesDir, "projects").listFiles()?.forEach { it.delete() }
    app.getSharedPreferences("settings", 0).edit().clear().commit()
}

/** A saved project holding the given asset clips, as the app itself would write it. */
fun projectWith(name: String, vararg media: String): String {
    val store = ProjectStore(app)
    val id = store.create(name, 1280, 720)
    var doc = ProjectDoc(store.load(id))
    media.forEachIndexed { i, m ->
        val uri = Uri.fromFile(asset("media/$m"))
        val info = MediaProbe.read(app, uri)
        doc = doc.addMedia("m$i", m, uri.toString(), info.toJson()).appendClip("m$i", info.duration, "c$i")
    }
    store.save(id, doc)
    return id
}

// Throws while an activity is still launching and has no composition yet; that counts as "not there".
fun ComposeTestRule.exists(tag: String) =
    runCatching { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)

fun ComposeTestRule.await(tag: String, present: Boolean = true, timeout: Long = 15_000) {
    waitUntil(timeout) { exists(tag) == present }
}

fun screenshot(name: String) {
    instrumentation.waitForIdleSync()
    SystemClock.sleep(900)
    val bitmap = instrumentation.uiAutomation.takeScreenshot()
    File(outDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
