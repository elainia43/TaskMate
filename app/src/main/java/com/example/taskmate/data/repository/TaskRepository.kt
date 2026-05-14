package com.example.taskmate.data.repository

import com.example.taskmate.data.local.TaskDao
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.reminder.NotificationSettings
import com.example.taskmate.reminder.ReminderScheduler
import kotlinx.coroutines.flow.Flow

class TaskRepository(
    private val dao: TaskDao,
    private val reminderScheduler: ReminderScheduler,
    private val notificationSettings: NotificationSettings,
) {
    fun observeAllTasks(): Flow<List<TaskEntity>> = dao.observeAllTasks()

    fun observeTodayTasks(startMillis: Long, endMillis: Long): Flow<List<TaskEntity>> {
        return dao.observeTodayTasks(startMillis, endMillis)
    }

    fun observeTaskById(id: Long): Flow<TaskEntity?> = dao.observeTaskById(id)

    suspend fun getTaskNow(id: Long): TaskEntity? = dao.getTaskById(id)

    suspend fun saveTask(task: TaskEntity): Long {
        require(task.title.isNotBlank()) { "任务标题不能为空" }
        val now = System.currentTimeMillis()
        val savedId = if (task.id == 0L) {
            dao.insert(task.copy(createdAtMillis = now, updatedAtMillis = now))
        } else {
            dao.update(task.copy(updatedAtMillis = now))
            task.id
        }

        val savedTask = dao.getTaskById(savedId)
        if (savedTask != null) {
            scheduleOrCancel(savedTask)
        }
        return savedId
    }

    suspend fun setFinished(id: Long, finished: Boolean) {
        dao.setFinished(id, finished, System.currentTimeMillis())
        val task = dao.getTaskById(id)
        if (task == null || task.isFinished) {
            reminderScheduler.cancel(id)
        } else {
            scheduleOrCancel(task)
        }
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteById(id)
        reminderScheduler.cancel(id)
    }

    suspend fun deleteAll() {
        val tasks = dao.getPendingReminderTasks(nowMillis = 0)
        dao.deleteAll()
        tasks.forEach { reminderScheduler.cancel(it.id) }
    }

    suspend fun rescheduleAllPendingReminders() {
        if (!notificationSettings.notificationsEnabled) return
        dao.getPendingReminderTasks(System.currentTimeMillis()).forEach { task ->
            reminderScheduler.schedule(task)
        }
    }

    suspend fun applyNotificationSetting(enabled: Boolean) {
        notificationSettings.notificationsEnabled = enabled
        if (enabled) {
            rescheduleAllPendingReminders()
        } else {
            dao.getPendingReminderTasks(nowMillis = 0).forEach { task ->
                reminderScheduler.cancel(task.id)
            }
        }
    }

    private fun scheduleOrCancel(task: TaskEntity) {
        val remindAtMillis = task.remindAtMillis
        val shouldSchedule = notificationSettings.notificationsEnabled &&
            task.reminderEnabled &&
            !task.isFinished &&
            remindAtMillis != null &&
            remindAtMillis > System.currentTimeMillis()

        if (shouldSchedule) {
            reminderScheduler.schedule(task)
        } else {
            reminderScheduler.cancel(task.id)
        }
    }
}
