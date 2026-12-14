package com.vlad.neborak.waypoint.todo

import kotlinx.coroutines.flow.Flow

/**
 * Stores projects and tasks. Room backs it on Android, desktop and iOS; the web build keeps data in
 * memory ([InMemoryTodoRepository]).
 *
 * Every implementation must behave the same way; `TodoRepositoryContract` in the tests pins that
 * behaviour down.
 */
interface TodoRepository {
    /** All projects in the order they were created, with their open-task counts. */
    val projects: Flow<List<ProjectSummary>>

    /** How many open tasks are in the Inbox. */
    val inboxOpenTaskCount: Flow<Int>

    /** The tasks of one list, ordered by [Task.position]. */
    fun tasks(list: TaskListId): Flow<List<Task>>

    /** One task, or `null` once it has been deleted. */
    fun task(id: Long): Flow<Task?>

    /** One project, or `null` once it has been deleted. */
    fun project(id: Long): Flow<Project?>

    /** Creates a project and returns its id. */
    suspend fun createProject(name: String, color: ListColor): Long

    suspend fun updateProject(project: Project)

    /** Deletes the project and every task in it. */
    suspend fun deleteProject(id: Long)

    /** Adds a task at the end of [list] and returns its id. */
    suspend fun createTask(list: TaskListId, title: String): Long

    /** Saves the title, notes, completion and due date of [task]. Its list and position are kept. */
    suspend fun updateTask(task: Task)

    /** Moves the task to the end of another list. */
    suspend fun moveTask(taskId: Long, to: TaskListId)

    /** Deletes the task for good. */
    suspend fun deleteTask(id: Long)

    /** Sets the position of each task to its index in [orderedIds]. */
    suspend fun reorderTasks(orderedIds: List<Long>)
}
