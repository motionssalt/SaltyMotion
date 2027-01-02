package com.motionsalt.saltystudio.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.data.ProjectSummary
import com.motionsalt.saltystudio.design.*
import com.motionsalt.saltystudio.model.ProjectDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ProjectStore(context) }
    var projects by remember { mutableStateOf(store.list()) }
    var creating by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleting by remember { mutableStateOf<ProjectSummary?>(null) }
    val scope = rememberCoroutineScope()
    var importError by remember { mutableStateOf<String?>(null) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { store.importPackage(context, uri) } }
            projects = store.list()
            importError = result.exceptionOrNull()?.let { it.message ?: "That package could not be opened." }
        }
    }
    SaltyScreen(
        "home", "Salty Studio", onBack = null,
        actions = { SaltyButton("Import", { importer.launch(arrayOf("application/zip", "application/octet-stream")) }, Modifier.testTag("importPackage"), ButtonKind.TEXT); IconAction(R.drawable.ic_settings, "Settings", onSettings, Modifier.testTag("openSettings")) },
        fab = { SaltyFab("New project", R.drawable.ic_add, { creating = true }, Modifier.testTag("newProject")) },
    ) { padding ->
        if (projects.isEmpty()) {
            EmptyState(R.drawable.ic_movie, "No projects yet", "Create one to start editing.", Modifier.padding(padding))
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Space.m, padding.calculateTopPadding(), Space.m, padding.calculateBottomPadding() + 88.dp), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                items(projects, key = { it.id }) { p ->
                    ItemCard(
                        p.name, if (p.broken) "Damaged project file" else timecode(p.duration, false),
                        onClick = { onOpen(p.id) }, onHold = { deleting = p }, modifier = Modifier.testTag("project"),
                    ) {
                        Row {
                            if (!p.broken) IconAction(R.drawable.ic_undo, "Version history", { history = p }, Modifier.testTag("project_versions"))
                            IconAction(R.drawable.ic_delete, "Delete project", { deleting = p }, Modifier.testTag("deleteProject"))
                        }
                    }
                }
            }
        }
    }
    importError?.let { message ->
        SaltyDialog("Import failed", "importError", "OK", { importError = null }, { importError = null }) { SaltyText(message) }
    }
    if (creating) NewProjectSheet(
        suggested = "Project ${projects.size + 1}",
        onDismiss = { creating = false },
        onCreate = { name, c ->
            creating = false
            val id = store.create(name, c.width, c.height, c.fps.toDouble(), c.background, false)
            projects = store.list()
            onOpen(id)
        },
    )
    history?.let { p ->
        VersionSheet(p.id, { store.load(p.id) }, { store.save(p.id, ProjectDoc(it)); projects = store.list() }) { history = null }
    }
    deleting?.let { p ->
        SaltyDialog(
            "Delete ${p.name}?", "deleteDialog", "Delete",
            onConfirm = { store.delete(p.id); versionStore(context).deleteAll(p.id); projects = store.list(); deleting = null },
            onDismiss = { deleting = null },
        ) { SaltyText("The project is removed. Your media files are not touched.") }
    }
}

fun timecode(seconds: Double, tenths: Boolean = true): String {
    val total = (seconds * 10).toLong()
    val m = total / 600
    val s = total / 10 % 60
    return if (tenths) "%d:%02d.%d".format(m, s, total % 10) else "%d:%02d".format(m, s)
}
