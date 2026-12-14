package com.vlad.neborak.waypoint.todo

/** A list's tasks split the way the list screen shows them: open tasks first, then completed ones. */
data class SplitTasks(val open: List<Task>, val completed: List<Task>)

object TaskOrdering {
    /** Splits [tasks] (already in position order) into open and completed tasks, keeping their order. */
    fun split(tasks: List<Task>): SplitTasks {
        val (completed, open) = tasks.partition { it.isCompleted }
        return SplitTasks(open = open, completed = completed)
    }

    /**
     * The ids of [tasks] after moving [taskId] by [offset] places among the tasks with the same
     * completion state, or `null` when the task is missing or cannot move that far.
     *
     * Moving among same-state tasks only keeps "move up" from swapping with a completed task the
     * user doesn't see next to it.
     */
    fun move(tasks: List<Task>, taskId: Long, offset: Int): List<Long>? {
        val task = tasks.firstOrNull { it.id == taskId } ?: return null
        val group = tasks.filter { it.isCompleted == task.isCompleted }
        val from = group.indexOf(task)
        val to = from + offset
        if (offset == 0 || to !in group.indices) return null
        val reorderedGroup = group.toMutableList().apply { add(to, removeAt(from)) }
        // Put the group back into the slots it held, so tasks in the other group keep their places.
        val groupIterator = reorderedGroup.iterator()
        return tasks.map { if (it.isCompleted == task.isCompleted) groupIterator.next().id else it.id }
    }
}
