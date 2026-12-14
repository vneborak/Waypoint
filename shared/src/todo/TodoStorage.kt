package com.vlad.neborak.waypoint.todo

import androidx.compose.runtime.Composable

/**
 * The app's [TodoRepository] for this platform: Room on Android, desktop and iOS, memory on the
 * web. The same instance is returned for the life of the process.
 */
@Composable
expect fun rememberTodoRepository(): TodoRepository
