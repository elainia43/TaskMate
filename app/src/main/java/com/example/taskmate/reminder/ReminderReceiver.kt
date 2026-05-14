package com.example.taskmate.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.taskmate.TaskMateApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as TaskMateApplication
                if (!app.appContainer.notificationSettings.notificationsEnabled) return@launch

                val task = app.appContainer.taskRepository.getTaskNow(taskId)
                if (task != null && !task.isFinished) {
                    app.appContainer.notificationHelper.showTaskReminder(task)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "com.example.taskmate.extra.TASK_ID"
    }
}
