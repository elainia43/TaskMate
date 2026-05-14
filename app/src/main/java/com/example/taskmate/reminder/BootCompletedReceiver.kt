package com.example.taskmate.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.taskmate.TaskMateApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as TaskMateApplication
                app.appContainer.taskRepository.rescheduleAllPendingReminders()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
