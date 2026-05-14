package com.example.taskmate.ui.main

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.taskmate.TaskMateApplication
import com.example.taskmate.data.local.TaskEntity
import com.example.taskmate.ui.components.TaskCard
import com.example.taskmate.ui.detail.TaskDetailActivity
import com.example.taskmate.ui.edit.EditTaskActivity
import com.example.taskmate.ui.settings.SettingsActivity
import com.example.taskmate.ui.theme.TaskMateTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        val app = application as TaskMateApplication
        MainViewModel.Factory(app.appContainer.taskRepository)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        requestExactAlarmPermissionIfNeeded()

        setContent {
            TaskMateTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                MainScreen(
                    uiState = uiState,
                    onAddTask = {
                        startActivity(Intent(this, EditTaskActivity::class.java))
                    },
                    onOpenSettings = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    },
                    onOpenTask = { taskId ->
                        startActivity(
                            Intent(this, TaskDetailActivity::class.java)
                                .putExtra(TaskDetailActivity.EXTRA_TASK_ID, taskId),
                        )
                    },
                    onFinishedChange = viewModel::setFinished,
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun requestExactAlarmPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) return

        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreen(
    uiState: MainUiState,
    onAddTask: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTask: (Long) -> Unit,
    onFinishedChange: (Long, Boolean) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCourse by remember { mutableStateOf("全部") }
    var searchQuery by remember { mutableStateOf("") }
    val tabs = listOf("今日任务", "全部任务")
    val baseTasks = if (selectedTab == 0) uiState.todayTasks else uiState.allTasks
    val courseFilteredTasks = if (selectedCourse == "全部") {
        baseTasks
    } else {
        baseTasks.filter { it.courseName == selectedCourse }
    }
    val normalizedQuery = searchQuery.trim()
    val tasks = if (normalizedQuery.isBlank()) {
        courseFilteredTasks
    } else {
        courseFilteredTasks.filter { task ->
            task.title.contains(normalizedQuery, ignoreCase = true) ||
                task.courseName.contains(normalizedQuery, ignoreCase = true) ||
                task.note.contains(normalizedQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TaskMate") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "设置")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTask) {
                Icon(Icons.Outlined.Add, contentDescription = "添加任务")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "未完成 ${uiState.unfinishedCount} 项",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "逾期 ${uiState.overdueCount} 项",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (uiState.overdueCount > 0) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true,
                label = { Text("搜索任务、课程或备注") },
            )

            if (uiState.courseNames.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCourse == "全部",
                            onClick = { selectedCourse = "全部" },
                            label = { Text("全部课程") },
                        )
                    }
                    items(uiState.courseNames) { course ->
                        FilterChip(
                            selected = selectedCourse == course,
                            onClick = { selectedCourse = course },
                            label = { Text(course) },
                        )
                    }
                }
            }

            TaskList(
                tasks = tasks,
                emptyText = when {
                    normalizedQuery.isNotBlank() -> "没有匹配的任务"
                    selectedCourse != "全部" -> "当前课程没有任务"
                    selectedTab == 0 -> "今天没有待办任务"
                    else -> "还没有学习任务"
                },
                emptyDescription = if (normalizedQuery.isNotBlank()) {
                    "换一个关键词，或清空搜索条件后再查看。"
                } else {
                    "点击右下角按钮添加课程作业、实验、考试或报告。"
                },
                onOpenTask = onOpenTask,
                onFinishedChange = onFinishedChange,
            )
        }
    }
}

@Composable
private fun TaskList(
    tasks: List<TaskEntity>,
    emptyText: String,
    emptyDescription: String,
    onOpenTask: (Long) -> Unit,
    onFinishedChange: (Long, Boolean) -> Unit,
) {
    if (tasks.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = emptyDescription,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskCard(
                task = task,
                onClick = { onOpenTask(task.id) },
                onFinishedChange = { onFinishedChange(task.id, it) },
            )
        }
    }
}
