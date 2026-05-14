package com.example.taskmate

import android.app.Application
import com.example.taskmate.di.AppContainer

class TaskMateApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        appContainer.notificationHelper.createReminderChannel()
    }
}
