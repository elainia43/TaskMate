package com.example.taskmate.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.taskmate.model.TaskPriority

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val courseName: String,
    val deadlineAtMillis: Long,
    val priority: Int = TaskPriority.MEDIUM.value,
    val note: String = "",
    val isFinished: Boolean = false,
    val reminderEnabled: Boolean = true,
    val remindAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)
