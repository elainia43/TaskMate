package com.example.taskmate.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isFinished ASC, deadlineAtMillis ASC, priority DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM tasks
        WHERE deadlineAtMillis >= :startMillis AND deadlineAtMillis < :endMillis
        ORDER BY isFinished ASC, deadlineAtMillis ASC, priority DESC
        """,
    )
    fun observeTodayTasks(startMillis: Long, endMillis: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeTaskById(id: Long): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query(
        """
        SELECT * FROM tasks
        WHERE isFinished = 0
          AND reminderEnabled = 1
          AND remindAtMillis IS NOT NULL
          AND remindAtMillis > :nowMillis
        """,
    )
    suspend fun getPendingReminderTasks(nowMillis: Long): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET isFinished = :finished, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setFinished(id: Long, finished: Boolean, updatedAtMillis: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
