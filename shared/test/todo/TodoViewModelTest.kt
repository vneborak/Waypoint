package com.vlad.neborak.waypoint.todo

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class TodoViewModelTest {
    private val repository = InMemoryTodoRepository()
    private lateinit var viewModel: TodoViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = TodoViewModel(repository)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun projectId(name: String) =
        repository.projects.first().first { it.project.name == name }.project.id

    @Test
    fun `the overview shows inbox count and projects`() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.overview.collect {} }
        assertTrue(viewModel.createProject("Work", ListColor.Orange))
        viewModel.addTask(TaskListId.Inbox, "Call mum")

        val overview = viewModel.overview.value
        assertEquals(1, overview.inboxOpenTaskCount)
        assertEquals(listOf("Work"), overview.projects.map { it.project.name })
    }

    @Test
    fun `project names are trimmed and blank names refused`() = runTest {
        assertFalse(viewModel.createProject("   ", ListColor.Blue))
        assertTrue(viewModel.createProject("  Work ", ListColor.Blue))
        assertEquals(listOf("Work"), repository.projects.first().map { it.project.name })

        val project = repository.projects.first().single().project
        assertFalse(viewModel.updateProject(project, " ", ListColor.Red))
        assertTrue(viewModel.updateProject(project, "Office", ListColor.Red))
        assertEquals(Project(project.id, "Office", ListColor.Red), repository.project(project.id).first())
    }

    @Test
    fun `task titles are trimmed and blank titles refused`() = runTest {
        assertFalse(viewModel.addTask(TaskListId.Inbox, " "))
        assertTrue(viewModel.addTask(TaskListId.Inbox, " Buy milk "))
        val task = repository.tasks(TaskListId.Inbox).first().single()
        assertEquals("Buy milk", task.title)

        assertFalse(viewModel.saveTask(task.copy(title = "")))
        assertTrue(viewModel.saveTask(task.copy(title = "Buy oat milk ", notes = "2 litres")))
        assertEquals(task.copy(title = "Buy oat milk", notes = "2 litres"), repository.task(task.id).first())
    }

    @Test
    fun `a task list puts completed tasks after open ones`() = runTest {
        viewModel.createProject("Work", ListColor.Purple)
        val list = TaskListId.OfProject(projectId("Work"))
        viewModel.addTask(list, "First")
        viewModel.addTask(list, "Second")
        val first = repository.tasks(list).first().first()
        viewModel.setCompleted(first, true)

        val state = viewModel.taskList(list).first()!!
        assertEquals("Work", state.title)
        assertEquals(ListColor.Purple, state.color)
        assertEquals(listOf("Second"), state.openTasks.map { it.title })
        assertEquals(listOf("First"), state.completedTasks.map { it.title })
    }

    @Test
    fun `the inbox list has its own title`() = runTest {
        val state = viewModel.taskList(TaskListId.Inbox).first()!!
        assertEquals(TodoViewModel.INBOX_TITLE, state.title)
        assertNull(state.project)
    }

    @Test
    fun `deleting a project waits for confirmation`() = runTest {
        viewModel.createProject("Work", ListColor.Blue)
        val project = repository.project(projectId("Work")).first()!!
        viewModel.addTask(TaskListId.OfProject(project.id), "Task")

        viewModel.requestProjectDeletion(project)
        assertEquals(project, viewModel.pendingProjectDeletion.value)
        assertEquals(1, repository.projects.first().size)

        viewModel.cancelProjectDeletion()
        assertNull(viewModel.pendingProjectDeletion.value)
        assertEquals(1, repository.projects.first().size)

        viewModel.requestProjectDeletion(project)
        assertEquals(project, viewModel.confirmProjectDeletion())
        assertNull(viewModel.pendingProjectDeletion.value)
        assertEquals(emptyList(), repository.projects.first())
        assertEquals(emptyList(), repository.tasks(TaskListId.OfProject(project.id)).first())
        assertNull(viewModel.taskList(TaskListId.OfProject(project.id)).first())
    }

    @Test
    fun `confirming with nothing pending deletes nothing`() = runTest {
        viewModel.createProject("Work", ListColor.Blue)
        assertNull(viewModel.confirmProjectDeletion())
        assertEquals(1, repository.projects.first().size)
    }

    @Test
    fun `tasks move between projects and back to the inbox`() = runTest {
        viewModel.createProject("Work", ListColor.Blue)
        val work = TaskListId.OfProject(projectId("Work"))
        viewModel.addTask(TaskListId.Inbox, "Report")
        val task = repository.tasks(TaskListId.Inbox).first().single()

        viewModel.moveTask(task, work)
        assertEquals(work.projectId, repository.task(task.id).first()!!.projectId)

        viewModel.moveTask(task, TaskListId.Inbox)
        assertNull(repository.task(task.id).first()!!.projectId)
    }

    @Test
    fun `the task editor offers every project and disappears when the task is deleted`() = runTest {
        viewModel.createProject("Work", ListColor.Blue)
        viewModel.createProject("Home", ListColor.Green)
        viewModel.addTask(TaskListId.Inbox, "Report")
        val task = repository.tasks(TaskListId.Inbox).first().single()

        val detail = viewModel.taskDetail(task.id).first()!!
        assertEquals(task, detail.task)
        assertEquals(listOf("Work", "Home"), detail.projects.map { it.name })

        viewModel.deleteTask(task)
        assertNull(viewModel.taskDetail(task.id).first())
    }

    @Test
    fun `tasks move up and down within their list`() = runTest {
        listOf("A", "B", "C").forEach { viewModel.addTask(TaskListId.Inbox, it) }
        val tasks = repository.tasks(TaskListId.Inbox).first()

        viewModel.moveTaskInList(tasks[2], -1)
        assertEquals(listOf("A", "C", "B"), repository.tasks(TaskListId.Inbox).first().map { it.title })

        viewModel.moveTaskInList(tasks[0], -1)
        assertEquals(listOf("A", "C", "B"), repository.tasks(TaskListId.Inbox).first().map { it.title })
    }

    @Test
    fun `due dates are saved and cleared`() = runTest {
        viewModel.addTask(TaskListId.Inbox, "Taxes")
        val task = repository.tasks(TaskListId.Inbox).first().single()

        viewModel.saveTask(task.copy(dueEpochDay = 20_801))
        assertEquals(20_801, repository.task(task.id).first()!!.dueEpochDay)

        viewModel.saveTask(task.copy(dueEpochDay = null))
        assertNull(repository.task(task.id).first()!!.dueEpochDay)
    }

    @Test
    fun `the editor's text is saved on top of fields changed meanwhile`() = runTest {
        viewModel.addTask(TaskListId.Inbox, "Taxes")
        val task = repository.tasks(TaskListId.Inbox).first().single()
        viewModel.saveTask(task.copy(dueEpochDay = 20_801, isCompleted = true))

        viewModel.saveTaskText(task.id, " File taxes ", "Before April")

        assertEquals(
            task.copy(title = "File taxes", notes = "Before April", dueEpochDay = 20_801, isCompleted = true),
            repository.task(task.id).first(),
        )
    }

    @Test
    fun `a blank title in the editor keeps the old title but saves the notes`() = runTest {
        viewModel.addTask(TaskListId.Inbox, "Taxes")
        val task = repository.tasks(TaskListId.Inbox).first().single()

        viewModel.saveTaskText(task.id, "  ", "Receipts in the drawer")

        assertEquals(task.copy(notes = "Receipts in the drawer"), repository.task(task.id).first())
    }

    @Test
    fun `the editor's text is not saved for a deleted task`() = runTest {
        viewModel.addTask(TaskListId.Inbox, "Taxes")
        val task = repository.tasks(TaskListId.Inbox).first().single()
        viewModel.deleteTask(task)

        viewModel.saveTaskText(task.id, "File taxes", "")

        assertEquals(emptyList(), repository.tasks(TaskListId.Inbox).first())
    }
}
