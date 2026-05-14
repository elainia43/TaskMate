package com.example.taskmate.ui.detail

import android.content.Intent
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taskmate.TaskMateApplication
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.model.TaskPriority
import com.example.taskmate.ui.components.formatTaskDateTime
import com.example.taskmate.ui.edit.EditTaskActivity
import com.example.taskmate.ui.theme.TaskMateTheme

class TaskDetailActivity : ComponentActivity() {
    private val taskId by lazy { intent.getLongExtra(EXTRA_TASK_ID, 0L) }
    private val viewModel: TaskDetailViewModel by viewModels {
        val app = application as TaskMateApplication
        TaskDetailViewModel.Factory(app.appContainer.taskRepository, taskId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            TaskMateTheme {
                val task by viewModel.task.collectAsStateWithLifecycle()
                val isDeleted by viewModel.isDeleted.collectAsStateWithLifecycle()
                LaunchedEffect(isDeleted) {
                    if (isDeleted) finish()
                }
                TaskDetailScreen(
                    task = task,
                    onBack = ::finish,
                    onEdit = {
                        startActivity(
                            Intent(this, EditTaskActivity::class.java)
                                .putExtra(EditTaskActivity.EXTRA_TASK_ID, taskId),
                        )
                    },
                    onFinishedChange = viewModel::setFinished,
                    onDelete = viewModel::deleteTask,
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
private fun TaskDetailScreen(
    task: TaskEntity?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onFinishedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("任务详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, enabled = task != null) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑")
                    }
                    IconButton(onClick = { showDeleteDialog = true }, enabled = task != null) {
                        Icon(Icons.Outlined.Delete, contentDescription = "删除")
                    }
                },
            )
        },
    ) { padding ->
        if (task == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text("任务不存在或已被删除")
            }
        } else {
            DetailContent(
                task = task,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                onFinishedChange = onFinishedChange,
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除任务") },
            text = { Text("删除后无法恢复，确认删除这个任务吗？") },
            confirmButton = {
                Button(onClick = onDelete) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun DetailContent(
    task: TaskEntity,
    modifier: Modifier = Modifier,
    onFinishedChange: (Boolean) -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = task.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.isFinished,
                onCheckedChange = onFinishedChange,
            )
            Text(if (task.isFinished) "已完成" else "未完成")
        }

        DetailItem(label = "课程", value = task.courseName.ifBlank { "未填写" })
        DetailItem(label = "截止时间", value = formatTaskDateTime(task.deadlineAtMillis))
        DetailItem(label = "优先级", value = TaskPriority.fromValue(task.priority).label)
        DetailItem(
            label = "提醒",
            value = if (task.reminderEnabled && task.remindAtMillis != null) {
                formatTaskDateTime(task.remindAtMillis)
            } else {
                "未开启"
            },
        )

        if (task.note.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            DetailItem(label = "备注", value = task.note)
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { onFinishedChange(!task.isFinished) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(if (task.isFinished) "标记为未完成" else "标记为已完成")
        }
    }
}

@Composable
private fun DetailItem(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
