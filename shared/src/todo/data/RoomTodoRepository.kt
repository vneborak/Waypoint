package com.vlad.neborak.waypoint.todo.data

import com.vlad.neborak.waypoint.todo.Project
import com.vlad.neborak.waypoint.todo.ProjectSummary
import com.vlad.neborak.waypoint.todo.Task
import com.vlad.neborak.waypoint.todo.TaskListId
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.TodoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A [TodoRepository] saved in a Room [TodoDatabase]. */
class RoomTodoRepository(database: TodoDatabase) : TodoRepository {
    private val dao = database.todoDao()

    override val projects: Flow<List<ProjectSummary>> =
        dao.observeProjects().map { rows -> rows.map { it.toSummary() } }

    override val inboxOpenTaskCount: Flow<Int> = dao.observeInboxOpenTaskCount()

    override fun tasks(list: TaskListId): Flow<List<Task>> {
        val rows = when (list) {
            TaskListId.Inbox -> dao.observeInboxTasks()
            is TaskListId.OfProject -> dao.observeProjectTasks(list.projectId)
        }
        return rows.map { tasks -> tasks.map { it.toTask() } }
    }

    override fun task(id: Long): Flow<Task?> = dao.observeTask(id).map { it?.toTask() }

    override fun project(id: Long): Flow<Project?> = dao.observeProject(id).map { it?.toProject() }

    override suspend fun createProject(name: String, color: ListColor): Long =
        dao.insertProject(ProjectEntity(name = name, color = color.name))

    override suspend fun updateProject(project: Project) = dao.updateProject(project.toEntity())

    override suspend fun deleteProject(id: Long) = dao.deleteProjectWithTasks(id)

    override suspend fun createTask(list: TaskListId, title: String): Long =
        dao.insertTaskAtEnd(list.projectId, title)

    override suspend fun updateTask(task: Task) =
        dao.updateTaskContent(task.id, task.title, task.notes, task.isCompleted, task.dueEpochDay)

    override suspend fun moveTask(taskId: Long, to: TaskListId) = dao.moveTaskToEnd(taskId, to.projectId)

    override suspend fun deleteTask(id: Long) = dao.deleteTask(id)

    override suspend fun reorderTasks(orderedIds: List<Long>) = dao.reorderTasks(orderedIds)
}
