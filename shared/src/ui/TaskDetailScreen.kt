package com.vlad.neborak.waypoint.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vlad.neborak.waypoint.todo.DueDates
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.Task
import com.vlad.neborak.waypoint.todo.TaskDetailState
import com.vlad.neborak.waypoint.todo.TaskListId
import com.vlad.neborak.waypoint.todo.TodoViewModel

/**
 * Edits one task. Title and notes are saved when the screen closes; completion, due date and list
 * are saved as soon as they change.
 */
@Composable
fun TaskDetailScreen(viewModel: TodoViewModel, taskId: Long, onDone: () -> Unit, onTaskGone: () -> Unit) {
    val loaded by collectLoaded(taskId) { viewModel.taskDetail(taskId) }
    val current = loaded ?: return
    val state = current.value
    if (state == null) {
        LaunchedEffect(Unit) { onTaskGone() }
        return
    }
    TaskEditor(viewModel, state, onDone)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditor(viewModel: TodoViewModel, state: TaskDetailState, onDone: () -> Unit) {
    val task = state.task
    var title by rememberSaveable(task.id) { mutableStateOf(task.title) }
    var notes by rememberSaveable(task.id) { mutableStateOf(task.notes) }
    var deleted by remember { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }

    // Save the text fields on top of the latest stored task, so fields saved meanwhile are kept.
    val latestTask by rememberUpdatedState(task)
    val latestTitle by rememberUpdatedState(title)
    val latestNotes by rememberUpdatedState(notes)
    val latestDeleted by rememberUpdatedState(deleted)
    DisposableEffect(task.id) {
        onDispose {
            val edited = latestTask.copy(title = latestTitle, notes = latestNotes)
            if (!latestDeleted && edited != latestTask) viewModel.saveTask(edited)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Details") },
                actions = { TextButton(onClick = onDone) { Text("Done") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                isError = title.isBlank(),
                supportingText = { if (title.isBlank()) Text("A blank title is not saved") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Completed", modifier = Modifier.weight(1f))
                Switch(checked = task.isCompleted, onCheckedChange = { viewModel.setCompleted(task, it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Due", modifier = Modifier.weight(1f))
                TextButton(onClick = { pickingDate = true }) {
                    Text(task.dueEpochDay?.let(DueDates::format) ?: "Add Date")
                }
                if (task.dueEpochDay != null) {
                    TextButton(onClick = { viewModel.saveTask(task.copy(dueEpochDay = null)) }) { Text("Clear") }
                }
            }
            ListPicker(state) { viewModel.moveTask(task, it) }
            OutlinedButton(
                onClick = {
                    deleted = true
                    viewModel.deleteTask(task)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Delete Reminder", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (pickingDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = task.dueEpochDay?.let(DueDates::utcMillisFromEpochDay),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickingDate = false
                    pickerState.selectedDateMillis?.let { millis ->
                        viewModel.saveTask(task.copy(dueEpochDay = DueDates.epochDayFromUtcMillis(millis)))
                    }
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickingDate = false }) { Text("Cancel") } },
        ) { DatePicker(pickerState) }
    }
}

@Composable
private fun ListPicker(state: TaskDetailState, onMove: (TaskListId) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val currentProject = state.projects.firstOrNull { it.id == state.task.projectId }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("List", modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { open = true }) {
                ColorDot(currentProject?.color ?: ListColor.Gray, size = 12.dp)
                Spacer(Modifier.width(8.dp))
                Text(currentProject?.name ?: TodoViewModel.INBOX_TITLE)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text(TodoViewModel.INBOX_TITLE) },
                    leadingIcon = { ColorDot(ListColor.Gray, size = 12.dp) },
                    onClick = { open = false; onMove(TaskListId.Inbox) },
                )
                state.projects.forEach { project ->
                    DropdownMenuItem(
                        text = { Text(project.name) },
                        leadingIcon = { ColorDot(project.color, size = 12.dp) },
                        onClick = { open = false; onMove(TaskListId.OfProject(project.id)) },
                    )
                }
            }
        }
    }
}
