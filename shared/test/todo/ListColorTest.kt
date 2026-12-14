package com.vlad.neborak.waypoint.todo

import kotlin.test.Test
import kotlin.test.assertEquals

class ListColorTest {
    @Test
    fun `stored colour names are read back`() {
        ListColor.entries.forEach { assertEquals(it, ListColor.fromStored(it.name)) }
    }

    @Test
    fun `unknown colour names fall back to the default`() {
        assertEquals(ListColor.Default, ListColor.fromStored("Teal"))
    }

    @Test
    fun `list ids map to and from project ids`() {
        assertEquals(TaskListId.Inbox, TaskListId.of(null))
        assertEquals(TaskListId.OfProject(7), TaskListId.of(7))
        assertEquals(null, TaskListId.Inbox.projectId)
        assertEquals(7L, TaskListId.OfProject(7).projectId)
    }
}
