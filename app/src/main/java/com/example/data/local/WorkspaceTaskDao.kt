package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceTaskDao {
    @Query("SELECT * FROM workspace_tasks ORDER BY isCompleted ASC, id DESC")
    fun observeAllTasks(): Flow<List<WorkspaceTaskEntity>>

    @Query("SELECT COUNT(*) FROM workspace_tasks")
    suspend fun countTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: WorkspaceTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<WorkspaceTaskEntity>)

    @Update
    suspend fun updateTask(task: WorkspaceTaskEntity)

    @Query("DELETE FROM workspace_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)

    @Query("DELETE FROM workspace_tasks")
    suspend fun deleteAllTasks()

    @androidx.room.Transaction
    suspend fun replaceAllTasks(tasks: List<WorkspaceTaskEntity>) {
        deleteAllTasks()
        if (tasks.isNotEmpty()) {
            insertAll(tasks)
        }
    }
}
