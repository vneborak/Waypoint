package com.vlad.neborak.waypoint.todo

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.room3.Room
import com.vlad.neborak.waypoint.todo.data.RoomTodoRepository
import com.vlad.neborak.waypoint.todo.data.TODO_DATABASE_NAME
import com.vlad.neborak.waypoint.todo.data.TodoDatabase
import kotlinx.coroutines.Dispatchers

private object AndroidTodoStorage {
    @Volatile
    private var repository: TodoRepository? = null

    fun repository(context: Context): TodoRepository =
        repository ?: synchronized(this) {
            repository ?: RoomTodoRepository(
                // Without a driver set, Room uses Android's own SQLite.
                Room.databaseBuilder<TodoDatabase>(context.applicationContext, TODO_DATABASE_NAME)
                    .setQueryCoroutineContext(Dispatchers.IO)
                    .build(),
            ).also { repository = it }
        }
}

@Composable
actual fun rememberTodoRepository(): TodoRepository = AndroidTodoStorage.repository(LocalContext.current)
