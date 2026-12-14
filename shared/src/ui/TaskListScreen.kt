package com.vlad.neborak.waypoint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.vlad.neborak.waypoint.todo.DueDates
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.Task
import com.vlad.neborak.waypoint.todo.TaskListId
import com.vlad.neborak.waypoint.todo.TodoViewModel

/** The tasks of one list, with a field at the bottom to add more. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(
    viewModel: TodoViewModel,
    list: TaskListId,
    onBack: () -> Unit,
    onOpenTask: (Task) -> Unit,
    onListGone: () -> Unit,
) {
    val loaded by collectLoaded(list) { viewModel.taskList(list) }
    val current = loaded ?: return
    val state = current.value
    if (state == null) {
        LaunchedEffect(Unit) { onListGone() }
        return
    }

    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val accent = state.color.color

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(state.title, color = accent) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Lists") } },
                actions = {
                    state.project?.let { project ->
                        Box {
                            TextButton(onClick = { menuOpen = true }) { Text("•••") }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Edit List") },
                                    onClick = { menuOpen = false; editingProject = true },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete List", color = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; viewModel.requestProjectDeletion(project) },
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = { NewTaskField(accent) { title -> viewModel.addTask(list, title) } },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            if (state.openTasks.isEmpty()) {
                item {
                    Text(
                        "No Reminders",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                    )
                }
            }
            items(state.openTasks, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    color = state.color,
                    canMoveUp = task != state.openTasks.first(),
                    canMoveDown = task != state.openTasks.last(),
                    viewModel = viewModel,
                    onOpen = { onOpenTask(task) },
                )
            }
            if (state.completedTasks.isNotEmpty()) {
                item {
                    TextButton(onClick = { showCompleted = !showCompleted }, modifier = Modifier.padding(start = 8.dp)) {
                        Text("${if (showCompleted) "Hide" else "Show"} Completed (${state.completedTasks.size})")
                    }
                }
                if (showCompleted) {
                    items(state.completedTasks, key = { it.id }) { task ->
                        TaskRow(
                            task = task,
                            color = state.color,
                            canMoveUp = task != state.completedTasks.first(),
                            canMoveDown = task != state.completedTasks.last(),
                            viewModel = viewModel,
                            onOpen = { onOpenTask(task) },
                        )
                    }
                }
            }
        }
    }

    if (editingProject) {
        state.project?.let { project ->
            ProjectEditorDialog(
                project = project,
                onSave = { name, color -> viewModel.updateProject(project, name, color) },
                onDismiss = { editingProject = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskRow(
    task: Task,
    color: ListColor,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    viewModel: TodoViewModel,
    onOpen: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    var menuOpen by remember { mutableStateOf(false) }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) viewModel.deleteTask(task) },
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.error).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Text("Delete", color = MaterialTheme.colorScheme.onError) }
        },
    ) {
        Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompletionCircle(task.isCompleted, color) { viewModel.setCompleted(task, !task.isCompleted) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        task.title,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    )
                    val details = listOfNotNull(
                        task.dueEpochDay?.let(DueDates::format),
                        task.notes.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() },
                    )
                    if (details.isNotEmpty()) {
                        Text(
                            details.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Box {
                    TextButton(onClick = { menuOpen = true }) { Text("⋯") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Move Up") },
                            enabled = canMoveUp,
                            onClick = { menuOpen = false; viewModel.moveTaskInList(task, -1) },
                        )
                        DropdownMenuItem(
                            text = { Text("Move Down") },
                            enabled = canMoveDown,
                            onClick = { menuOpen = false; viewModel.moveTaskInList(task, 1) },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            onClick = { menuOpen = false; viewModel.deleteTask(task) },
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(start = 54.dp))
        }
    }
}

@Composable
private fun NewTaskField(accent: Color, onAdd: (String) -> Boolean) {
    var title by rememberSaveable { mutableStateOf("") }
    val submit = { if (onAdd(title)) title = "" }
    Row(
        modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("New Reminder") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
            ),
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = submit, enabled = title.isNotBlank()) { Text("Add", color = accent) }
    }
}
