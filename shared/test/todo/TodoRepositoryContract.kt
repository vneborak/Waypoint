package com.vlad.neborak.waypoint.todo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** The behaviour every [TodoRepository] must have. Subclass it once per implementation. */
abstract class TodoRepositoryContract {
    abstract fun createRepository(): TodoRepository

    private suspend fun TodoRepository.titles(list: TaskListId) = tasks(list).first().map { it.title }

    @Test
    fun `a new repository is empty`() = runTest {
        val repository = createRepository()
        assertEquals(emptyList(), repository.projects.first())
        assertEquals(0, repository.inboxOpenTaskCount.first())
        assertEquals(emptyList(), repository.tasks(TaskListId.Inbox).first())
    }

    @Test
    fun `created projects are listed in creation order`() = runTest {
        val repository = createRepository()
        val work = repository.createProject("Work", ListColor.Red)
        val home = repository.createProject("Home", ListColor.Green)

        assertEquals(
            listOf(
                ProjectSummary(Project(work, "Work", ListColor.Red), openTaskCount = 0),
                ProjectSummary(Project(home, "Home", ListColor.Green), openTaskCount = 0),
            ),
            repository.projects.first(),
        )
        assertEquals(Project(home, "Home", ListColor.Green), repository.project(home).first())
    }

    @Test
    fun `a project can be renamed and recoloured`() = runTest {
        val repository = createRepository()
        val id = repository.createProject("Work", ListColor.Red)
        repository.updateProject(Project(id, "Office", ListColor.Purple))
        assertEquals(Project(id, "Office", ListColor.Purple), repository.project(id).first())
    }

    @Test
    fun `tasks are created at the end of their list`() = runTest {
        val repository = createRepository()
        val project = TaskListId.OfProject(repository.createProject("Work", ListColor.Blue))
        repository.createTask(project, "First")
        repository.createTask(TaskListId.Inbox, "Inbox task")
        repository.createTask(project, "Second")

        assertEquals(listOf("First", "Second"), repository.titles(project))
        assertEquals(listOf("Inbox task"), repository.titles(TaskListId.Inbox))
        val created = repository.tasks(project).first().first()
        assertEquals(project.projectId, created.projectId)
        assertEquals(false, created.isCompleted)
        assertEquals("", created.notes)
        assertNull(created.dueEpochDay)
    }

    @Test
    fun `open task counts leave out completed tasks`() = runTest {
        val repository = createRepository()
        val projectId = repository.createProject("Work", ListColor.Blue)
        val done = repository.createTask(TaskListId.OfProject(projectId), "Done")
        repository.createTask(TaskListId.OfProject(projectId), "Open")
        val inboxDone = repository.createTask(TaskListId.Inbox, "Inbox done")
        repository.createTask(TaskListId.Inbox, "Inbox open")
        repository.updateTask(repository.task(done).first()!!.copy(isCompleted = true))
        repository.updateTask(repository.task(inboxDone).first()!!.copy(isCompleted = true))

        assertEquals(1, repository.projects.first().single().openTaskCount)
        assertEquals(1, repository.inboxOpenTaskCount.first())
    }

    @Test
    fun `updating a task saves its content but keeps its list and place`() = runTest {
        val repository = createRepository()
        val projectId = repository.createProject("Work", ListColor.Blue)
        val id = repository.createTask(TaskListId.Inbox, "Draft")
        val stored = repository.task(id).first()!!

        repository.updateTask(
            stored.copy(
                title = "Final",
                notes = "Some notes",
                isCompleted = true,
                dueEpochDay = 20_000,
                projectId = projectId,
                position = 42,
            ),
        )

        assertEquals(
            stored.copy(title = "Final", notes = "Some notes", isCompleted = true, dueEpochDay = 20_000),
            repository.task(id).first(),
        )
    }

    @Test
    fun `a task moves to the end of another list`() = runTest {
        val repository = createRepository()
        val project = TaskListId.OfProject(repository.createProject("Work", ListColor.Blue))
        repository.createTask(project, "Already there")
        val id = repository.createTask(TaskListId.Inbox, "Mover")

        repository.moveTask(id, project)
        assertEquals(listOf("Already there", "Mover"), repository.titles(project))
        assertEquals(emptyList(), repository.titles(TaskListId.Inbox))

        repository.moveTask(id, TaskListId.Inbox)
        assertEquals(listOf("Mover"), repository.titles(TaskListId.Inbox))
        assertEquals(null, repository.task(id).first()!!.projectId)
    }

    @Test
    fun `moving a task to its own list keeps its place`() = runTest {
        val repository = createRepository()
        val first = repository.createTask(TaskListId.Inbox, "First")
        repository.createTask(TaskListId.Inbox, "Second")

        repository.moveTask(first, TaskListId.Inbox)
        assertEquals(listOf("First", "Second"), repository.titles(TaskListId.Inbox))
    }

    @Test
    fun `a deleted task is gone`() = runTest {
        val repository = createRepository()
        val project = TaskListId.OfProject(repository.createProject("Work", ListColor.Blue))
        val keep = repository.createTask(project, "Keep")
        val drop = repository.createTask(project, "Drop")

        repository.deleteTask(drop)
        assertEquals(listOf("Keep"), repository.titles(project))
        assertNull(repository.task(drop).first())
        assertEquals("Keep", repository.task(keep).first()?.title)
    }

    @Test
    fun `deleting a project deletes its tasks and nothing else`() = runTest {
        val repository = createRepository()
        val doomed = repository.createProject("Doomed", ListColor.Red)
        val kept = repository.createProject("Kept", ListColor.Green)
        val doomedTask = repository.createTask(TaskListId.OfProject(doomed), "Goes")
        repository.createTask(TaskListId.OfProject(kept), "Stays")
        repository.createTask(TaskListId.Inbox, "Inbox stays")

        repository.deleteProject(doomed)

        assertEquals(listOf(kept), repository.projects.first().map { it.project.id })
        assertNull(repository.project(doomed).first())
        assertNull(repository.task(doomedTask).first())
        assertEquals(emptyList(), repository.tasks(TaskListId.OfProject(doomed)).first())
        assertEquals(listOf("Stays"), repository.titles(TaskListId.OfProject(kept)))
        assertEquals(listOf("Inbox stays"), repository.titles(TaskListId.Inbox))
    }

    @Test
    fun `tasks can be reordered`() = runTest {
        val repository = createRepository()
        val a = repository.createTask(TaskListId.Inbox, "A")
        val b = repository.createTask(TaskListId.Inbox, "B")
        val c = repository.createTask(TaskListId.Inbox, "C")

        repository.reorderTasks(listOf(c, a, b))
        assertEquals(listOf("C", "A", "B"), repository.titles(TaskListId.Inbox))

        repository.createTask(TaskListId.Inbox, "D")
        assertEquals(listOf("C", "A", "B", "D"), repository.titles(TaskListId.Inbox))
    }
}
