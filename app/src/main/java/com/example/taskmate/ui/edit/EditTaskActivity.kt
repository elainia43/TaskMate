package com.example.taskmate.ui.edit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taskmate.TaskMateApplication
import com.example.taskmate.model.TaskPriority
import com.example.taskmate.ui.components.formatTaskDate
import com.example.taskmate.ui.components.formatTaskDateTime
import com.example.taskmate.ui.components.formatTaskTime
import com.example.taskmate.ui.theme.TaskMateTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class EditTaskActivity : ComponentActivity() {
    private val taskId by lazy { intent.getLongExtra(EXTRA_TASK_ID, 0L) }
    private val viewModel: EditTaskViewModel by viewModels {
        val app = application as TaskMateApplication
        EditTaskViewModel.Factory(app.appContainer.taskRepository, taskId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskMateTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                LaunchedEffect(uiState.isSaved) {
                    if (uiState.isSaved) finish()
                }
                EditTaskScreen(
                    uiState = uiState,
                    isEdit = taskId > 0,
                    onBack = ::finish,
                    onTitleChange = viewModel::updateTitle,
                    onCourseChange = viewModel::updateCourseName,
                    onDeadlineChange = viewModel::updateDeadline,
                    onPriorityChange = viewModel::updatePriority,
                    onNoteChange = viewModel::updateNote,
                    onReminderEnabledChange = viewModel::updateReminderEnabled,
                    onReminderTimeChange = viewModel::updateReminderTime,
                    onSave = viewModel::save,
                )
            }
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "com.example.taskmate.extra.TASK_ID"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTaskScreen(
    uiState: EditTaskUiState,
    isEdit: Boolean,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onCourseChange: (String) -> Unit,
    onDeadlineChange: (Long) -> Unit,
    onPriorityChange: (TaskPriority) -> Unit,
    onNoteChange: (String) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Long) -> Unit,
    onSave: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "编辑任务" else "添加任务") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("任务标题") },
                singleLine = true,
                isError = uiState.titleError != null,
                supportingText = {
                    if (uiState.titleError != null) {
                        Text(uiState.titleError)
                    }
                },
            )

            OutlinedTextField(
                value = uiState.courseName,
                onValueChange = onCourseChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("课程名称") },
                singleLine = true,
            )

            Text(
                text = "截止时间",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            DateTimePickerRow(
                millis = uiState.deadlineAtMillis,
                onMillisChange = onDeadlineChange,
            )

            Text(
                text = "优先级",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { priority ->
                    FilterChip(
                        selected = uiState.priority == priority,
                        onClick = { onPriorityChange(priority) },
                        label = { Text(priority.label) },
                    )
                }
            }

            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                label = { Text("备注") },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("开启提醒", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = formatTaskDateTime(uiState.remindAtMillis),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = uiState.reminderEnabled,
                    onCheckedChange = onReminderEnabledChange,
                )
            }

            if (uiState.reminderEnabled) {
                DateTimePickerRow(
                    millis = uiState.remindAtMillis,
                    onMillisChange = onReminderTimeChange,
                )
            }

            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("保存")
            }
        }
    }
}

@Composable
private fun DateTimePickerRow(
    millis: Long,
    onMillisChange: (Long) -> Unit,
) {
    val context = LocalContext.current
    val dateTime = millis.toLocalDateTime()

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = {
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        val newDateTime = LocalDateTime.of(
                            LocalDate.of(year, month + 1, dayOfMonth),
                            dateTime.toLocalTime(),
                        )
                        onMillisChange(newDateTime.toMillis())
                    },
                    dateTime.year,
                    dateTime.monthValue - 1,
                    dateTime.dayOfMonth,
                ).show()
            },
        ) {
            Text(formatTaskDate(millis))
        }

        OutlinedButton(
            onClick = {
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val newDateTime = LocalDateTime.of(
                            dateTime.toLocalDate(),
                            LocalTime.of(hour, minute),
                        )
                        onMillisChange(newDateTime.toMillis())
                    },
                    dateTime.hour,
                    dateTime.minute,
                    true,
                ).show()
            },
        ) {
            Text(formatTaskTime(millis))
        }
    }
}

private fun Long.toLocalDateTime(): LocalDateTime {
    return Instant.ofEpochMilli(this)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
}

private fun LocalDateTime.toMillis(): Long {
    return atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
