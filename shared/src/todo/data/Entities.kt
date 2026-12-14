package com.vlad.neborak.waypoint.todo.data

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.vlad.neborak.waypoint.todo.ListColor
import com.vlad.neborak.waypoint.todo.Project
import com.vlad.neborak.waypoint.todo.ProjectSummary
import com.vlad.neborak.waypoint.todo.Task

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** A [ListColor] name. */
    val color: String,
)

@Entity(tableName = "tasks", indices = [Index("projectId")])
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** `null` for Inbox tasks. Tasks of a project are deleted with it by [TodoDao.deleteProjectWithTasks]. */
    val projectId: Long?,
    val title: String,
    val notes: String,
    val isCompleted: Boolean,
    val dueEpochDay: Long?,
    val position: Int,
)

data class ProjectWithOpenCount(
    @Embedded val project: ProjectEntity,
    @ColumnInfo(name = "openTaskCount") val openTaskCount: Int,
)

internal fun ProjectEntity.toProject() = Project(id = id, name = name, color = ListColor.fromStored(color))

internal fun Project.toEntity() = ProjectEntity(id = id, name = name, color = color.name)

internal fun ProjectWithOpenCount.toSummary() = ProjectSummary(project.toProject(), openTaskCount)

internal fun TaskEntity.toTask() = Task(
    id = id,
    projectId = projectId,
    title = title,
    notes = notes,
    isCompleted = isCompleted,
    dueEpochDay = dueEpochDay,
    position = position,
)
