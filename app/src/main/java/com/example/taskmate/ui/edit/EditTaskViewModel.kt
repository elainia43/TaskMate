package com.example.taskmate.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.data.repository.TaskRepository
import com.example.taskmate.model.TaskPriority
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class EditTaskUiState(
    val taskId: Long = 0,
    val title: String = "",
    val courseName: String = "",
    val deadlineAtMillis: Long = defaultDeadline(),
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val note: String = "",
    val reminderEnabled: Boolean = true,
    val remindAtMillis: Long = defaultReminder(),
    val titleError: String? = null,
    val isSaved: Boolean = false,
)

class EditTaskViewModel(
    private val repository: TaskRepository,
    private val taskId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EditTaskUiState(taskId = taskId))
    val uiState: StateFlow<EditTaskUiState> = _uiState.asStateFlow()

    private var loadedTask: TaskEntity? = null

    init {
        if (taskId > 0) {
            viewModelScope.launch {
                val task = repository.getTaskNow(taskId) ?: return@launch
                loadedTask = task
                _uiState.value = EditTaskUiState(
                    taskId = task.id,
                    title = task.title,
                    courseName = task.courseName,
                    deadlineAtMillis = task.deadlineAtMillis,
                    priority = TaskPriority.fromValue(task.priority),
                    note = task.note,
                    reminderEnabled = task.reminderEnabled,
                    remindAtMillis = task.remindAtMillis ?: defaultReminder(),
                )
            }
        }
    }

    fun updateTitle(value: String) = update { copy(title = value, titleError = null) }

    fun updateCourseName(value: String) = update { copy(courseName = value) }

    fun updateDeadline(value: Long) = update { copy(deadlineAtMillis = value) }

    fun updatePriority(value: TaskPriority) = update { copy(priority = value) }

    fun updateNote(value: String) = update { copy(note = value) }

    fun updateReminderEnabled(value: Boolean) = update { copy(reminderEnabled = value) }

    fun updateReminderTime(value: Long) = update { copy(remindAtMillis = value) }

    fun save() {
        val state = _uiState.value
        if (state.title.isBlank()) {
            _uiState.value = state.copy(titleError = "任务标题不能为空")
            return
        }

        viewModelScope.launch {
            val oldTask = loadedTask
            val task = TaskEntity(
                id = state.taskId,
                title = state.title.trim(),
                courseName = state.courseName.trim(),
                deadlineAtMillis = state.deadlineAtMillis,
                priority = state.priority.value,
                note = state.note.trim(),
                isFinished = oldTask?.isFinished ?: false,
                reminderEnabled = state.reminderEnabled,
                remindAtMillis = state.remindAtMillis,
                createdAtMillis = oldTask?.createdAtMillis ?: System.currentTimeMillis(),
            )
            repository.saveTask(task)
            _uiState.value = _uiState.value.copy(isSaved = true)
        }
    }

    private fun update(block: EditTaskUiState.() -> EditTaskUiState) {
        _uiState.value = _uiState.value.block()
    }

    class Factory(
        private val repository: TaskRepository,
        private val taskId: Long,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EditTaskViewModel(repository, taskId) as T
        }
    }
}

private fun defaultDeadline(): Long {
    val dateTime = LocalDate.now().plusDays(1).atTime(23, 59)
    return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

private fun defaultReminder(): Long {
    val dateTime = LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(22, 0))
    return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
