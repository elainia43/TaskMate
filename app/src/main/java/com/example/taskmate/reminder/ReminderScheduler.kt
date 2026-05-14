package com.example.taskmate.reminder

import com.example.taskmate.data.local.TaskEntity

interface ReminderScheduler {
    fun schedule(task: TaskEntity)
    fun cancel(taskId: Long)
}
