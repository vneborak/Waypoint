package com.vlad.neborak.waypoint.todo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TaskOrderingTest {
    private fun task(id: Long, completed: Boolean = false) =
        Task(id = id, projectId = null, title = "Task $id", isCompleted = completed, position = id.toInt())

    @Test
    fun `split keeps order within open and completed tasks`() {
        val tasks = listOf(task(1), task(2, completed = true), task(3), task(4, completed = true))
        assertEquals(
            SplitTasks(open = listOf(task(1), task(3)), completed = listOf(task(2, true), task(4, true))),
            TaskOrdering.split(tasks),
        )
    }

    @Test
    fun `moving down swaps with the next open task`() {
        val tasks = listOf(task(1), task(2), task(3))
        assertEquals(listOf(2L, 1L, 3L), TaskOrdering.move(tasks, taskId = 1, offset = 1))
    }

    @Test
    fun `moving up skips completed tasks in between`() {
        val tasks = listOf(task(1), task(2, completed = true), task(3))
        assertEquals(listOf(3L, 2L, 1L), TaskOrdering.move(tasks, taskId = 3, offset = -1))
    }

    @Test
    fun `completed tasks move among completed tasks`() {
        val tasks = listOf(task(1, completed = true), task(2), task(3, completed = true))
        assertEquals(listOf(3L, 2L, 1L), TaskOrdering.move(tasks, taskId = 1, offset = 1))
    }

    @Test
    fun `moves past either end are refused`() {
        val tasks = listOf(task(1), task(2))
        assertNull(TaskOrdering.move(tasks, taskId = 1, offset = -1))
        assertNull(TaskOrdering.move(tasks, taskId = 2, offset = 1))
        assertNull(TaskOrdering.move(tasks, taskId = 1, offset = 0))
        assertNull(TaskOrdering.move(tasks, taskId = 99, offset = 1))
    }
}
