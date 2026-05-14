package com.example.taskmate.reminder

import android.content.Context

class NotificationSettings(context: Context) {
    private val preferences = context.getSharedPreferences("taskmate_settings", Context.MODE_PRIVATE)

    var notificationsEnabled: Boolean
        get() = preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)
        set(value) {
            preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, value).apply()
        }

    companion object {
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
    }
}
