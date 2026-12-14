package com.vlad.neborak.waypoint.todo.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query(
        """
        SELECT projects.*,
            (SELECT COUNT(*) FROM tasks WHERE tasks.projectId = projects.id AND tasks.isCompleted = 0)
            AS openTaskCount
        FROM projects ORDER BY projects.id
        """,
    )
    fun observeProjects(): Flow<List<ProjectWithOpenCount>>

    @Query("SELECT COUNT(*) FROM tasks WHERE projectId IS NULL AND isCompleted = 0")
    fun observeInboxOpenTaskCount(): Flow<Int>

    @Query("SELECT * FROM tasks WHERE projectId IS NULL ORDER BY position, id")
    fun observeInboxTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY position, id")
    fun observeProjectTasks(projectId: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTask(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeProject(id: Long): Flow<ProjectEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTask(id: Long): TaskEntity?

    @Insert
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Query("DELETE FROM tasks WHERE projectId = :projectId")
    suspend fun deleteTasksOfProject(projectId: Long)

    @Transaction
    suspend fun deleteProjectWithTasks(id: Long) {
        deleteTasksOfProject(id)
        deleteProject(id)
    }

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Query("UPDATE tasks SET title = :title, notes = :notes, isCompleted = :isCompleted, dueEpochDay = :dueEpochDay WHERE id = :id")
    suspend fun updateTaskContent(id: Long, title: String, notes: String, isCompleted: Boolean, dueEpochDay: Long?)

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM tasks WHERE projectId IS :projectId")
    suspend fun nextPosition(projectId: Long?): Int

    @Transaction
    suspend fun insertTaskAtEnd(projectId: Long?, title: String): Long =
        insertTask(
            TaskEntity(
                projectId = projectId,
                title = title,
                notes = "",
                isCompleted = false,
                dueEpochDay = null,
                position = nextPosition(projectId),
            ),
        )

    @Query("UPDATE tasks SET projectId = :projectId, position = :position WHERE id = :id")
    suspend fun setTaskList(id: Long, projectId: Long?, position: Int)

    @Transaction
    suspend fun moveTaskToEnd(id: Long, projectId: Long?) {
        val task = getTask(id) ?: return
        if (task.projectId == projectId) return
        setTaskList(id, projectId, nextPosition(projectId))
    }

    @Query("UPDATE tasks SET position = :position WHERE id = :id")
    suspend fun setTaskPosition(id: Long, position: Int)

    @Transaction
    suspend fun reorderTasks(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> setTaskPosition(id, index) }
    }

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: Long)
}
