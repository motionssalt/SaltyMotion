package com.motionsalt.saltystudio.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.Version
import com.motionsalt.saltystudio.data.VersionStore
import com.motionsalt.saltystudio.design.*
import java.io.File
import java.text.DateFormat
import java.util.Date

fun versionStore(context: Context) = VersionStore(File(context.filesDir, "versions"))

/** Earlier versions of one project. [current] gives the document to keep before a restore. */
@Composable
fun VersionSheet(project: String, current: () -> String, onRestore: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val store = remember { versionStore(context) }
    var versions by remember { mutableStateOf(store.list(project)) }
    var name by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Version?>(null) }
    SaltySheet("Version history", "sheet_VERSIONS", onDismiss) {
        SaltyTextField(name, { name = it }, "Version name (optional)", Modifier.fillMaxWidth().testTag("version_name"))
        SaltyButton("Save version", {
            store.snapshot(project, current(), auto = false, name = name)
            name = ""
            versions = store.list(project)
        }, Modifier.fillMaxWidth().testTag("save_version"))
        if (versions.isEmpty()) SaltyText("No versions yet.")
        for (v in versions) {
            val time = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(v.time))
            ListRow(
                v.name.ifEmpty { if (v.auto) "Automatic" else "Saved" },
                subtitle = "$time, ${maxOf(1, v.size / 1024)} KB",
            ) {
                Row {
                    SaltyButton("Restore", {
                        onRestore(store.restore(project, v, current()))
                        onDismiss()
                    }, Modifier.testTag("restore_version"), ButtonKind.TEXT)
                    IconAction(R.drawable.ic_edit, "Rename version", { renaming = v }, compact = true)
                    IconAction(R.drawable.ic_delete, "Delete version", { store.delete(v); versions = store.list(project) }, compact = true)
                }
            }
        }
    }
    renaming?.let { v ->
        var text by remember(v) { mutableStateOf(v.name) }
        SaltyDialog("Rename version", "renameVersion", "Rename", { store.rename(v, text); versions = store.list(project); renaming = null }, { renaming = null }) {
            SaltyTextField(text, { text = it }, "Name")
        }
    }
}
