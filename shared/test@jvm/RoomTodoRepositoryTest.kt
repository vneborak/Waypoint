package com.vlad.neborak.waypoint.todo

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.vlad.neborak.waypoint.todo.data.RoomTodoRepository
import com.vlad.neborak.waypoint.todo.data.TodoDatabase
import kotlin.test.AfterTest
import kotlinx.coroutines.Dispatchers

/** Runs the repository contract against Room on an in-memory SQLite database. */
class RoomTodoRepositoryTest : TodoRepositoryContract() {
    private val databases = mutableListOf<TodoDatabase>()

    override fun createRepository(): TodoRepository {
        val database = Room.inMemoryDatabaseBuilder<TodoDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        databases += database
        return RoomTodoRepository(database)
    }

    @AfterTest
    fun closeDatabases() {
        databases.forEach { it.close() }
    }
}
