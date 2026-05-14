package com.example.taskmate.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.data.repository.TaskRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val todayTasks: List<TaskEntity> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList(),
    val unfinishedCount: Int = 0,
    val overdueCount: Int = 0,
    val courseNames: List<String> = emptyList(),
)

class MainViewModel(
    private val repository: TaskRepository,
) : ViewModel() {
    private val todayRange = todayMillisRange()

    val uiState: StateFlow<MainUiState> = repository.observeAllTasks()
        .map { allTasks ->
            val now = System.currentTimeMillis()
            val todayTasks = allTasks.filter {
                it.deadlineAtMillis in todayRange.first until todayRange.second
            }
            MainUiState(
                todayTasks = todayTasks,
                allTasks = allTasks,
                unfinishedCount = allTasks.count { !it.isFinished },
                overdueCount = allTasks.count { !it.isFinished && it.deadlineAtMillis < now },
                courseNames = allTasks
                    .map { it.courseName.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted(),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState(),
        )

    fun setFinished(taskId: Long, finished: Boolean) {
        viewModelScope.launch {
            repository.setFinished(taskId, finished)
        }
    }

    private fun todayMillisRange(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val end = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    class Factory(
        private val repository: TaskRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
