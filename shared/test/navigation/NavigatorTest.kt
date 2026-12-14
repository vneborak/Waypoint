package com.vlad.neborak.waypoint.navigation

import com.vlad.neborak.waypoint.todo.TaskListId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigatorTest {
    private val work = Route.Tasks(TaskListId.OfProject(3))

    @Test
    fun `starts on the overview`() {
        assertEquals(listOf<Route>(Route.Lists), Navigator().backStack.toList())
    }

    @Test
    fun `open pushes and back pops`() {
        val navigator = Navigator()
        navigator.open(work)
        navigator.open(Route.TaskDetail(5))
        assertEquals(listOf(Route.Lists, work, Route.TaskDetail(5)), navigator.backStack.toList())

        assertTrue(navigator.back())
        assertEquals(listOf(Route.Lists, work), navigator.backStack.toList())
    }

    @Test
    fun `opening the screen already on top does nothing`() {
        val navigator = Navigator()
        navigator.open(work)
        navigator.open(work)
        assertEquals(listOf(Route.Lists, work), navigator.backStack.toList())
    }

    @Test
    fun `back on the overview is refused`() {
        val navigator = Navigator()
        assertFalse(navigator.back())
        assertEquals(listOf<Route>(Route.Lists), navigator.backStack.toList())
    }

    @Test
    fun `closing a screen removes it and everything above`() {
        val navigator = Navigator()
        navigator.open(work)
        navigator.open(Route.TaskDetail(5))
        navigator.close(work)
        assertEquals(listOf<Route>(Route.Lists), navigator.backStack.toList())
    }

    @Test
    fun `closing a screen not on the stack, or the overview, does nothing`() {
        val navigator = Navigator()
        navigator.open(work)
        navigator.close(Route.TaskDetail(9))
        navigator.close(Route.Lists)
        assertEquals(listOf(Route.Lists, work), navigator.backStack.toList())
    }

    @Test
    fun `the back stack survives saving and restoring`() {
        val stack = listOf(Route.Lists, Route.Tasks(TaskListId.Inbox), work, Route.TaskDetail(5))
        assertEquals(stack, Navigator.restore(Navigator.save(stack)))
        assertEquals(stack, Navigator(Navigator.restore(Navigator.save(stack))).backStack.toList())
    }

    @Test
    fun `unreadable saved entries are dropped and the overview is kept at the bottom`() {
        assertEquals(
            listOf(Route.Lists, Route.TaskDetail(5)),
            Navigator(Navigator.restore(listOf("tasks:abc", "nonsense", "task:5"))).backStack.toList(),
        )
    }
}
