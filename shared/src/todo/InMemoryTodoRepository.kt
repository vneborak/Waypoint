package com.vlad.neborak.waypoint.todo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** A [TodoRepository] that keeps everything in memory. Data is lost when the app closes. */
class InMemoryTodoRepository : TodoRepository {
    private data class Snapshot(
        val projects: List<Project> = emptyList(),
        val tasks: List<Task> = emptyList(),
        val nextId: Long = 1,
    )

    private val state = MutableStateFlow(Snapshot())

    override val projects: Flow<List<ProjectSummary>> = state.map { snapshot ->
        snapshot.projects.map { project ->
            ProjectSummary(
                project = project,
                openTaskCount = snapshot.tasks.count { it.projectId == project.id && !it.isCompleted },
            )
        }
    }

    override val inboxOpenTaskCount: Flow<Int> = state.map { snapshot ->
        snapshot.tasks.count { it.projectId == null && !it.isCompleted }
    }

    override fun tasks(list: TaskListId): Flow<List<Task>> = state.map { snapshot ->
        snapshot.tasks
            .filter { it.projectId == list.projectId }
            .sortedWith(compareBy({ it.position }, { it.id }))
    }

    override fun task(id: Long): Flow<Task?> = state.map { snapshot -> snapshot.tasks.firstOrNull { it.id == id } }

    override fun project(id: Long): Flow<Project?> =
        state.map { snapshot -> snapshot.projects.firstOrNull { it.id == id } }

    override suspend fun createProject(name: String, color: ListColor): Long {
        var id = 0L
        state.update { snapshot ->
            id = snapshot.nextId
            snapshot.copy(projects = snapshot.projects + Project(id, name, color), nextId = id + 1)
        }
        return id
    }

    override suspend fun updateProject(project: Project) {
        state.update { snapshot ->
            snapshot.copy(projects = snapshot.projects.map { if (it.id == project.id) project else it })
        }
    }

    override suspend fun deleteProject(id: Long) {
        state.update { snapshot ->
            snapshot.copy(
                projects = snapshot.projects.filterNot { it.id == id },
                tasks = snapshot.tasks.filterNot { it.projectId == id },
            )
        }
    }

    override suspend fun createTask(list: TaskListId, title: String): Long {
        var id = 0L
        state.update { snapshot ->
            id = snapshot.nextId
            val task = Task(
                id = id,
                projectId = list.projectId,
                title = title,
                position = snapshot.nextPosition(list.projectId),
            )
            snapshot.copy(tasks = snapshot.tasks + task, nextId = id + 1)
        }
        return id
    }

    override suspend fun updateTask(task: Task) {
        state.update { snapshot ->
            snapshot.copy(
                tasks = snapshot.tasks.map {
                    if (it.id == task.id) task.copy(projectId = it.projectId, position = it.position) else it
                },
            )
        }
    }

    override suspend fun moveTask(taskId: Long, to: TaskListId) {
        state.update { snapshot ->
            val task = snapshot.tasks.firstOrNull { it.id == taskId } ?: return@update snapshot
            if (task.projectId == to.projectId) return@update snapshot
            val moved = task.copy(projectId = to.projectId, position = snapshot.nextPosition(to.projectId))
            snapshot.copy(tasks = snapshot.tasks.map { if (it.id == taskId) moved else it })
        }
    }

    override suspend fun deleteTask(id: Long) {
        state.update { snapshot -> snapshot.copy(tasks = snapshot.tasks.filterNot { it.id == id }) }
    }

    override suspend fun reorderTasks(orderedIds: List<Long>) {
        val positions = orderedIds.withIndex().associate { (index, id) -> id to index }
        state.update { snapshot ->
            snapshot.copy(tasks = snapshot.tasks.map { task -> positions[task.id]?.let { task.copy(position = it) } ?: task })
        }
    }

    private fun Snapshot.nextPosition(projectId: Long?): Int =
        (tasks.filter { it.projectId == projectId }.maxOfOrNull { it.position } ?: -1) + 1
}
