package com.example.taskmate.data.repository

import com.example.taskmate.data.local.TaskDao
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.model.TaskPriority
import com.example.taskmate.reminder.NotificationSettings
import com.example.taskmate.reminder.ReminderScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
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

    suspend fun createSampleTasks() {
        val now = System.currentTimeMillis()
        val samples = listOf(
            sampleTask(
                title = "数据库实验报告",
                courseName = "数据库原理",
                deadline = LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(23, 0)),
                priority = TaskPriority.HIGH,
                note = "整理实验截图，补充 SQL 查询结果和总结。",
            ),
            sampleTask(
                title = "移动应用课程作业",
                courseName = "Android 开发",
                deadline = LocalDateTime.of(LocalDate.now().plusDays(3), LocalTime.of(18, 0)),
                priority = TaskPriority.MEDIUM,
                note = "完成 TaskMate 功能测试并准备演示。",
            ),
            sampleTask(
                title = "高等数学章节练习",
                courseName = "高等数学",
                deadline = LocalDateTime.of(LocalDate.now().plusDays(5), LocalTime.of(20, 0)),
                priority = TaskPriority.LOW,
                note = "复习导数应用和积分计算。",
            ),
            sampleTask(
                title = "英语展示 PPT",
                courseName = "大学英语",
                deadline = LocalDateTime.of(LocalDate.now().minusDays(1), LocalTime.of(12, 0)),
                priority = TaskPriority.HIGH,
                note = "这是一条逾期演示任务，用于测试红色高亮。",
            ),
        )

        samples.forEach { task ->
            val savedId = dao.insert(task.copy(createdAtMillis = now, updatedAtMillis = now))
            dao.getTaskById(savedId)?.let(::scheduleOrCancel)
        }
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

    private fun sampleTask(
        title: String,
        courseName: String,
        deadline: LocalDateTime,
        priority: TaskPriority,
        note: String,
    ): TaskEntity {
        val deadlineMillis = deadline.toMillis()
        val remindMillis = deadline.minusHours(2).toMillis()
        return TaskEntity(
            title = title,
            courseName = courseName,
            deadlineAtMillis = deadlineMillis,
            priority = priority.value,
            note = note,
            reminderEnabled = remindMillis > System.currentTimeMillis(),
            remindAtMillis = remindMillis.takeIf { it > System.currentTimeMillis() },
        )
    }

    private fun LocalDateTime.toMillis(): Long {
        return atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
