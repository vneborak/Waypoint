package com.vlad.neborak.waypoint.todo

/** The colour a project is shown with. Stored by [name], so renaming an entry breaks saved data. */
enum class ListColor(val argb: Long) {
    Blue(0xFF0A84FF),
    Red(0xFFFF453A),
    Orange(0xFFFF9F0A),
    Yellow(0xFFFFD60A),
    Green(0xFF30D158),
    Purple(0xFFBF5AF2),
    Brown(0xFFAC8E68),
    Gray(0xFF8E8E93);

    companion object {
        val Default = Blue

        /** Reads a stored colour, falling back to [Default] for names this version doesn't know. */
        fun fromStored(name: String): ListColor = entries.firstOrNull { it.name == name } ?: Default
    }
}

/** A named list of tasks, like a list in Apple Reminders. */
data class Project(
    val id: Long,
    val name: String,
    val color: ListColor,
)

/** A project and how many of its tasks are still open, for the list overview. */
data class ProjectSummary(
    val project: Project,
    val openTaskCount: Int,
)

/**
 * A single to-do item. A task belongs to at most one project; with [projectId] `null` it sits in
 * the Inbox.
 */
data class Task(
    val id: Long,
    val projectId: Long?,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    /** Due date as days since 1970-01-01, or `null` when the task has no due date. */
    val dueEpochDay: Long? = null,
    /** Order of the task inside its list; lower comes first. */
    val position: Int = 0,
)

/** Where a list of tasks comes from: the Inbox (tasks without a project) or one project. */
sealed interface TaskListId {
    val projectId: Long?

    data object Inbox : TaskListId {
        override val projectId: Long? get() = null
    }

    data class OfProject(override val projectId: Long) : TaskListId

    companion object {
        fun of(projectId: Long?): TaskListId = if (projectId == null) Inbox else OfProject(projectId)
    }
}
