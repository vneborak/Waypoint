package com.vlad.neborak.waypoint.todo

import androidx.compose.runtime.Composable

/**
 * The web build keeps data in memory: Room on the web needs a SQLite web worker bundled from npm,
 * which this build does not set up yet. Data is lost when the page is reloaded.
 */
private val webRepository: TodoRepository by lazy { InMemoryTodoRepository() }

@Composable
actual fun rememberTodoRepository(): TodoRepository = webRepository
