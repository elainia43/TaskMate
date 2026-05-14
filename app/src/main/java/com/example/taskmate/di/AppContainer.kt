package com.example.taskmate.di

import android.content.Context
import androidx.room.Room
import com.example.taskmate.data.local.TaskDatabase
import com.example.taskmate.data.repository.TaskRepository
import com.example.taskmate.reminder.AlarmReminderScheduler
import com.example.taskmate.reminder.NotificationHelper
import com.example.taskmate.reminder.NotificationSettings

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: TaskDatabase = Room.databaseBuilder(
        appContext,
        TaskDatabase::class.java,
        "taskmate.db",
    ).build()

    val notificationSettings = NotificationSettings(appContext)
    val reminderScheduler = AlarmReminderScheduler(appContext)
    val notificationHelper = NotificationHelper(appContext)

    val taskRepository = TaskRepository(
        dao = database.taskDao(),
        reminderScheduler = reminderScheduler,
        notificationSettings = notificationSettings,
    )
}
