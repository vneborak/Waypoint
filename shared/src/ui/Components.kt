package com.vlad.neborak.waypoint.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.Project

val ListColor.color: Color get() = Color(argb)

/** A filled circle in a list's colour, like the list icons in Apple Reminders. */
@Composable
fun ColorDot(color: ListColor, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(color.color))
}

/** The round check-off button in front of each task. */
@Composable
fun CompletionCircle(completed: Boolean, color: ListColor, onToggle: () -> Unit) {
    val outline = if (completed) color.color else MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .border(2.dp, outline, CircleShape)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .semantics { contentDescription = if (completed) "Mark as not done" else "Mark as done" },
        contentAlignment = Alignment.Center,
    ) {
        if (completed) Box(Modifier.size(14.dp).clip(CircleShape).background(color.color))
    }
}

/** Creates a project ([project] `null`) or edits its name and colour. */
@Composable
fun ProjectEditorDialog(
    project: Project?,
    onSave: (name: String, color: ListColor) -> Boolean,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(project?.name ?: "") }
    var color by remember { mutableStateOf(project?.color ?: ListColor.Default) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (project == null) "New List" else "Edit List") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListColor.entries.forEach { option ->
                        val selected = option == color
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                .clickable(role = Role.RadioButton) { color = option }
                                .padding(if (selected) 5.dp else 0.dp)
                                .semantics { contentDescription = option.name },
                        ) { ColorDot(option, size = 36.dp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { if (onSave(name, color)) onDismiss() }) {
                Text(if (project == null) "Add" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Asks before a project and all its tasks are deleted. */
@Composable
fun DeleteProjectDialog(project: Project, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete \"${project.name}\"?") },
        text = { Text("This will delete all reminders in this list.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
