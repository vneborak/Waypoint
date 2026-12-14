package com.vlad.neborak.waypoint.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.TaskListId
import com.vlad.neborak.waypoint.todo.TodoViewModel

/** The overview: the Inbox, then every project with its open-task count. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(viewModel: TodoViewModel, onOpenList: (TaskListId) -> Unit) {
    val overview by viewModel.overview.collectAsStateWithLifecycle()
    var creatingProject by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { LargeTopAppBar(title = { Text("Lists") }) },
        bottomBar = {
            BottomAppBar {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { creatingProject = true }) { Text("Add List") }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    ListRow(
                        name = TodoViewModel.INBOX_TITLE,
                        color = ListColor.Gray,
                        count = overview.inboxOpenTaskCount,
                        onClick = { onOpenList(TaskListId.Inbox) },
                    )
                }
            }
            if (overview.projects.isNotEmpty()) {
                item {
                    Text(
                        "My Lists",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                item {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        overview.projects.forEachIndexed { index, summary ->
                            if (index > 0) HorizontalDivider(Modifier.padding(start = 60.dp))
                            ListRow(
                                name = summary.project.name,
                                color = summary.project.color,
                                count = summary.openTaskCount,
                                onClick = { onOpenList(TaskListId.OfProject(summary.project.id)) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (creatingProject) {
        ProjectEditorDialog(
            project = null,
            onSave = viewModel::createProject,
            onDismiss = { creatingProject = false },
        )
    }
}

@Composable
private fun ListRow(name: String, color: ListColor, count: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorDot(color)
        Spacer(Modifier.width(16.dp))
        Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("$count", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
