package com.vlad.neborak.waypoint.todo

import androidx.compose.runtime.Composable
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.vlad.neborak.waypoint.todo.data.RoomTodoRepository
import com.vlad.neborak.waypoint.todo.data.TODO_DATABASE_NAME
import com.vlad.neborak.waypoint.todo.data.TodoDatabase
import java.io.File
import kotlinx.coroutines.Dispatchers

/** The database lives in `~/.waypoint/` on desktop. */
private val desktopRepository: TodoRepository by lazy {
    val directory = File(System.getProperty("user.home"), ".waypoint").apply { mkdirs() }
    val database = Room.databaseBuilder<TodoDatabase>(name = File(directory, TODO_DATABASE_NAME).absolutePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    RoomTodoRepository(database)
}

@Composable
actual fun rememberTodoRepository(): TodoRepository = desktopRepository
