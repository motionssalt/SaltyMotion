package com.motionsalt.saltystudio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.motionsalt.saltystudio.R
import com.motionsalt.saltystudio.data.ProjectStore
import com.motionsalt.saltystudio.data.ProjectSummary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(onOpen: (String) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = remember { ProjectStore(context) }
    var projects by remember { mutableStateOf(store.list()) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<ProjectSummary?>(null) }
    Scaffold(
        modifier = Modifier.testTag("home"),
        topBar = {
            TopAppBar(title = { Text("Salty Studio") }, actions = {
                SymbolButton(R.drawable.ic_settings, "Settings", Modifier.testTag("openSettings"), onClick = onSettings)
            })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(painterResource(R.drawable.ic_add), null) },
                text = { Text("New project") },
                modifier = Modifier.testTag("newProject"),
            )
        },
    ) { padding ->
        if (projects.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(padding), Arrangement.Center, Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_movie), null, Modifier.size(48.dp), MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                Text("Create one to start editing.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp, padding.calculateTopPadding(), 12.dp, padding.calculateBottomPadding() + 88.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(projects, key = { it.id }) { p ->
                    Card(Modifier.fillMaxWidth().testTag("project").combinedClickable(onClick = { onOpen(p.id) }, onLongClick = { deleting = p })) {
                        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                Text(
                                    if (p.broken) "Damaged project file" else timecode(p.duration, false),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            SymbolButton(R.drawable.ic_delete, "Delete project", Modifier.testTag("deleteProject")) { deleting = p }
                        }
                    }
                }
            }
        }
    }
    if (creating) NewProjectDialog(
        suggested = "Project ${projects.size + 1}",
        onDismiss = { creating = false },
        onCreate = { name, w, h ->
            creating = false
            val id = store.create(name, w, h)
            projects = store.list()
            onOpen(id)
        },
    )
    deleting?.let { p ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            modifier = Modifier.testTag("deleteDialog"),
            title = { Text("Delete ${p.name}?") },
            text = { Text("The project is removed. Your media files are not touched.") },
            confirmButton = { TextButton(onClick = { store.delete(p.id); projects = store.list(); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NewProjectDialog(suggested: String, onDismiss: () -> Unit, onCreate: (String, Int, Int) -> Unit) {
    var name by remember { mutableStateOf(suggested) }
    var shape by remember { mutableIntStateOf(0) }
    val shapes = listOf(Triple("16:9", 1920, 1080), Triple("9:16", 1080, 1920), Triple("1:1", 1080, 1080))
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("newProjectDialog"),
        title = { Text("New project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                Choices(shapes.map { it.first }, shape) { shape = it }
                Text("The first imported clip sets the final size.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name.trim().ifEmpty { suggested }, shapes[shape].second, shapes[shape].third) }, modifier = Modifier.testTag("createProject")) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A Material 3 Expressive connected button group. */
@Composable
fun Choices(labels: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        labels.forEachIndexed { i, label ->
            ToggleButton(
                checked = i == selected,
                onCheckedChange = { onSelect(i) },
                modifier = Modifier.weight(1f),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    labels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) { Text(label, maxLines = 1) }
        }
    }
}
