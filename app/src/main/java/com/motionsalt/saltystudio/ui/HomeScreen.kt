package com.motionsalt.saltystudio.ui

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

@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ProjectStore(context) }
    var projects by remember { mutableStateOf(store.list()) }
    var creating by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<ProjectSummary?>(null) }
    var deleting by remember { mutableStateOf<ProjectSummary?>(null) }
    SaltyScreen(
        "home", "Salty Studio", onBack = null,
        actions = { IconAction(R.drawable.ic_settings, "Settings", onSettings, Modifier.testTag("openSettings")) },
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
    if (creating) NewProjectSheet(
        suggested = "Project ${projects.size + 1}",
        onDismiss = { creating = false },
        onCreate = { name, c ->
            creating = false
            val id = if (c.auto) store.create(name, 1920, 1080, 30.0, c.background, true)
            else store.create(name, c.width, c.height, c.rate.toDouble(), c.background, false)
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
