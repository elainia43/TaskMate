package com.example.taskmate.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.taskmate.data.repository.TaskRepository
import com.example.taskmate.reminder.NotificationSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    val notificationsEnabled: Boolean = true,
    val sampleMessage: String? = null,
)

class SettingsViewModel(
    private val repository: TaskRepository,
    private val notificationSettings: NotificationSettings,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SettingsUiState(notificationSettings.notificationsEnabled),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.applyNotificationSetting(enabled)
            _uiState.value = _uiState.value.copy(notificationsEnabled = enabled)
        }
    }

    fun clearAllTasks() {
        viewModelScope.launch {
            repository.deleteAll()
            _uiState.value = _uiState.value.copy(sampleMessage = "任务已清空")
        }
    }

    fun createSampleTasks() {
        viewModelScope.launch {
            repository.createSampleTasks()
            _uiState.value = _uiState.value.copy(sampleMessage = "已生成 4 条示例任务")
        }
    }

    class Factory(
        private val repository: TaskRepository,
        private val notificationSettings: NotificationSettings,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, notificationSettings) as T
        }
    }
}
