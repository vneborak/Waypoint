package com.vlad.neborak.waypoint

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.vlad.neborak.waypoint.navigation.Navigator
import com.vlad.neborak.waypoint.navigation.Route
import com.vlad.neborak.waypoint.todo.TaskListId
import com.vlad.neborak.waypoint.todo.TodoViewModel
import com.vlad.neborak.waypoint.todo.rememberTodoRepository
import com.vlad.neborak.waypoint.ui.DeleteProjectDialog
import com.vlad.neborak.waypoint.ui.ListsScreen
import com.vlad.neborak.waypoint.ui.TaskDetailScreen
import com.vlad.neborak.waypoint.ui.TaskListScreen
import org.jetbrains.compose.reload.DevelopmentEntryPoint

@Composable
@DevelopmentEntryPoint
fun App() {
    val repository = rememberTodoRepository()
    val viewModel = viewModel { TodoViewModel(repository) }
    val navigator = rememberSaveable(
        saver = listSaver(
            save = { Navigator.save(it.backStack) },
            restore = { Navigator(Navigator.restore(it)) },
        ),
    ) { Navigator() }

    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        NavDisplay(
            backStack = navigator.backStack,
            onBack = { navigator.back() },
            entryProvider = entryProvider {
                entry<Route.Lists> {
                    ListsScreen(
                        viewModel = viewModel,
                        onOpenList = { navigator.open(Route.Tasks(it)) },
                    )
                }
                entry<Route.Tasks> { route ->
                    TaskListScreen(
                        viewModel = viewModel,
                        list = route.list,
                        onBack = { navigator.back() },
                        onOpenTask = { navigator.open(Route.TaskDetail(it.id)) },
                        onListGone = { navigator.close(route) },
                    )
                }
                entry<Route.TaskDetail> { route ->
                    TaskDetailScreen(
                        viewModel = viewModel,
                        taskId = route.taskId,
                        onDone = { navigator.back() },
                        onTaskGone = { navigator.close(route) },
                    )
                }
            },
        )

        val pendingDeletion by viewModel.pendingProjectDeletion.collectAsStateWithLifecycle()
        pendingDeletion?.let { project ->
            DeleteProjectDialog(
                project = project,
                onConfirm = {
                    viewModel.confirmProjectDeletion()?.let { deleted ->
                        navigator.close(Route.Tasks(TaskListId.OfProject(deleted.id)))
                    }
                },
                onDismiss = viewModel::cancelProjectDeletion,
            )
        }
    }
}
