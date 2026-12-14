package com.vlad.neborak.waypoint.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the overview screen shows. */
data class Overview(
    val inboxOpenTaskCount: Int = 0,
    val projects: List<ProjectSummary> = emptyList(),
)

/** What a task list screen shows. */
data class TaskListState(
    val list: TaskListId,
    /** "Inbox", or the project's name. */
    val title: String,
    val color: ListColor,
    /** The project shown, or `null` for the Inbox. */
    val project: Project?,
    val openTasks: List<Task>,
    val completedTasks: List<Task>,
)

/** What the task editor shows: the task and the lists it can be moved to. */
data class TaskDetailState(
    val task: Task,
    val projects: List<Project>,
)

/** Holds the app's state and turns user actions into [TodoRepository] calls. */
class TodoViewModel(private val repository: TodoRepository) : ViewModel() {

    val overview: StateFlow<Overview> =
        combine(repository.inboxOpenTaskCount, repository.projects) { inboxCount, projects ->
            Overview(inboxOpenTaskCount = inboxCount, projects = projects)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Overview())

    private val _pendingProjectDeletion = MutableStateFlow<Project?>(null)

    /** The project the user asked to delete and has not yet confirmed, or `null`. */
    val pendingProjectDeletion: StateFlow<Project?> = _pendingProjectDeletion.asStateFlow()

    /** The state of one list, or `null` once its project has been deleted. */
    fun taskList(list: TaskListId): Flow<TaskListState?> {
        val project: Flow<Project?> = when (list) {
            TaskListId.Inbox -> flowOf(null)
            is TaskListId.OfProject -> repository.project(list.projectId)
        }
        return combine(project, repository.tasks(list)) { project, tasks ->
            if (list is TaskListId.OfProject && project == null) return@combine null
            val split = TaskOrdering.split(tasks)
            TaskListState(
                list = list,
                title = project?.name ?: INBOX_TITLE,
                color = project?.color ?: ListColor.Default,
                project = project,
                openTasks = split.open,
                completedTasks = split.completed,
            )
        }
    }

    /** The state of the task editor, or `null` once the task has been deleted. */
    fun taskDetail(taskId: Long): Flow<TaskDetailState?> =
        combine(repository.task(taskId), repository.projects) { task, projects ->
            task?.let { TaskDetailState(it, projects.map(ProjectSummary::project)) }
        }

    /** Creates a project. Returns `false`, and creates nothing, when [name] is blank. */
    fun createProject(name: String, color: ListColor): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        viewModelScope.launch { repository.createProject(trimmed, color) }
        return true
    }

    /** Renames or recolours a project. Returns `false`, and changes nothing, when [name] is blank. */
    fun updateProject(project: Project, name: String, color: ListColor): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        viewModelScope.launch { repository.updateProject(project.copy(name = trimmed, color = color)) }
        return true
    }

    /** Asks for confirmation before [project] and its tasks are deleted. */
    fun requestProjectDeletion(project: Project) {
        _pendingProjectDeletion.value = project
    }

    fun cancelProjectDeletion() {
        _pendingProjectDeletion.value = null
    }

    /** Deletes the pending project with all its tasks. Returns the deleted project, if any. */
    fun confirmProjectDeletion(): Project? {
        val project = _pendingProjectDeletion.value ?: return null
        _pendingProjectDeletion.value = null
        viewModelScope.launch { repository.deleteProject(project.id) }
        return project
    }

    /** Adds a task at the end of [list]. Returns `false`, and adds nothing, when [title] is blank. */
    fun addTask(list: TaskListId, title: String): Boolean {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return false
        viewModelScope.launch { repository.createTask(list, trimmed) }
        return true
    }

    fun setCompleted(task: Task, completed: Boolean) {
        viewModelScope.launch { repository.updateTask(task.copy(isCompleted = completed)) }
    }

    /**
     * Saves the editable fields of [task]. A blank title is not saved; the old title is kept.
     * Returns `false` in that case.
     */
    fun saveTask(task: Task): Boolean {
        val trimmed = task.title.trim()
        if (trimmed.isEmpty()) return false
        viewModelScope.launch { repository.updateTask(task.copy(title = trimmed)) }
        return true
    }

    /**
     * Saves the title and notes typed in the task editor on top of the stored task, so fields
     * saved meanwhile (completion, due date) are kept. A blank title keeps the stored title; the
     * notes are saved anyway. Does nothing when the task is gone or nothing changed.
     */
    fun saveTaskText(taskId: Long, title: String, notes: String) {
        viewModelScope.launch {
            val stored = repository.task(taskId).first() ?: return@launch
            val edited = stored.copy(title = title.trim().ifEmpty { stored.title }, notes = notes)
            if (edited != stored) repository.updateTask(edited)
        }
    }

    fun moveTask(task: Task, to: TaskListId) {
        viewModelScope.launch { repository.moveTask(task.id, to) }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch { repository.deleteTask(task.id) }
    }

    /** Moves [task] [offset] places up (negative) or down (positive) among its list's tasks. */
    fun moveTaskInList(task: Task, offset: Int) {
        viewModelScope.launch {
            val tasks = repository.tasks(TaskListId.of(task.projectId)).first()
            TaskOrdering.move(tasks, task.id, offset)?.let { repository.reorderTasks(it) }
        }
    }

    companion object {
        const val INBOX_TITLE = "Inbox"
    }
}
