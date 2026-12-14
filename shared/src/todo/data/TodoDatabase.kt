package com.vlad.neborak.waypoint.todo.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/** File name of the on-device database. */
const val TODO_DATABASE_NAME = "waypoint.db"

@Database(entities = [ProjectEntity::class, TaskEntity::class], version = 1, exportSchema = false)
@ConstructedBy(TodoDatabaseConstructor::class)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
}

// Room's KSP processor generates the actual objects for each platform.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object TodoDatabaseConstructor : RoomDatabaseConstructor<TodoDatabase> {
    override fun initialize(): TodoDatabase
}
