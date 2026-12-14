package com.vlad.neborak.waypoint.navigation

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import com.vlad.neborak.waypoint.todo.TaskListId

/** A screen of the app. The back stack is a list of these, shown by Navigation 3's `NavDisplay`. */
sealed interface Route {
    /** The overview of the Inbox and all projects. */
    data object Lists : Route

    /** The tasks of one list. */
    data class Tasks(val list: TaskListId) : Route

    /** Editing one task. */
    data class TaskDetail(val taskId: Long) : Route
}

/** Owns the back stack. The overview is always at the bottom and is never popped. */
class Navigator(initial: List<Route> = listOf(Route.Lists)) {
    val backStack: SnapshotStateList<Route> =
        (listOf(Route.Lists) + initial.dropWhile { it == Route.Lists }).toMutableStateList()

    /** Opens [route] on top, unless it is already on top. */
    fun open(route: Route) {
        if (backStack.last() != route) backStack.add(route)
    }

    /** Pops the top screen. Returns `false`, and does nothing, on the overview. */
    fun back(): Boolean {
        if (backStack.size <= 1) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    /** Removes [route] and every screen above it, for when what it shows was deleted. */
    fun close(route: Route) {
        val index = backStack.indexOf(route)
        if (index <= 0) return
        while (backStack.size > index) backStack.removeAt(backStack.lastIndex)
    }

    companion object {
        /** Encodes the back stack as strings, so it survives Android configuration changes. */
        fun save(backStack: List<Route>): List<String> = backStack.map { route ->
            when (route) {
                Route.Lists -> "lists"
                is Route.Tasks -> "tasks:" + (route.list.projectId?.toString() ?: "inbox")
                is Route.TaskDetail -> "task:${route.taskId}"
            }
        }

        /** Reverses [save]. Entries it can't read are dropped. */
        fun restore(saved: List<String>): List<Route> = saved.mapNotNull { entry ->
            val value = entry.substringAfter(':', "")
            when (entry.substringBefore(':')) {
                "lists" -> Route.Lists
                "tasks" -> if (value == "inbox") {
                    Route.Tasks(TaskListId.Inbox)
                } else {
                    value.toLongOrNull()?.let { Route.Tasks(TaskListId.OfProject(it)) }
                }
                "task" -> value.toLongOrNull()?.let { Route.TaskDetail(it) }
                else -> null
            }
        }
    }
}
