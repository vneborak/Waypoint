package com.vlad.neborak.waypoint.todo

import androidx.compose.runtime.Composable
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.vlad.neborak.waypoint.todo.data.RoomTodoRepository
import com.vlad.neborak.waypoint.todo.data.TODO_DATABASE_NAME
import com.vlad.neborak.waypoint.todo.data.TodoDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The database lives in the app's Documents directory on iOS. */
@OptIn(ExperimentalForeignApi::class)
private val iosRepository: TodoRepository by lazy {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val path = requireNotNull(documents?.path) { "No Documents directory" } + "/" + TODO_DATABASE_NAME
    val database = Room.databaseBuilder<TodoDatabase>(name = path)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
    RoomTodoRepository(database)
}

@Composable
actual fun rememberTodoRepository(): TodoRepository = iosRepository
