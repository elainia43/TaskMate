# TaskMate 架构说明

## 项目定位

TaskMate 面向学生用户，用于记录课程作业、实验、考试和报告，并在截止日期前发送提醒。项目范围控制在个人作业适合的本地 App，不包含登录、云同步和多人协作。

## 功能模块

```text
TaskMate
├── 任务管理模块
│   ├── 添加任务
│   ├── 修改任务
│   ├── 删除任务
│   └── 标记完成
├── 任务展示模块
│   ├── 今日任务
│   ├── 全部任务
│   ├── 课程筛选
│   ├── 关键词搜索
│   ├── 未完成/逾期统计
│   ├── 逾期高亮
│   └── 任务详情
├── 提醒通知模块
│   ├── 设置提醒时间
│   ├── 到点发送通知
│   └── 点击通知跳转详情页
├── 数据存储模块
│   ├── 保存任务数据
│   ├── 读取任务数据
│   └── 更新任务状态
└── 设置模块
    ├── 通知开关
    ├── 生成示例任务
    ├── 清空数据
    └── 关于 App
```

## 分层设计

- UI 层：Activity + Jetpack Compose，负责页面展示和用户输入。
- ViewModel 层：维护页面状态，调用 Repository 完成业务操作。
- Repository 层：封装任务增删改查、提醒调度和设置联动。
- Data 层：Room 数据库，包含 `TaskEntity`、`TaskDao`、`TaskDatabase`。
- Reminder 层：`AlarmManager`、`BroadcastReceiver`、`NotificationCompat` 实现到点提醒。

## 数据表

`tasks`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | Long | 主键，自增 |
| title | String | 任务标题 |
| courseName | String | 课程名称 |
| deadlineAtMillis | Long | 截止时间 |
| priority | Int | 优先级，0 低，1 中，2 高 |
| note | String | 备注 |
| isFinished | Boolean | 是否完成 |
| reminderEnabled | Boolean | 是否开启提醒 |
| remindAtMillis | Long? | 提醒时间 |
| createdAtMillis | Long | 创建时间 |
| updatedAtMillis | Long | 更新时间 |

## 业务流程

```text
用户打开 App
    ↓
查看今日任务或全部任务
    ↓
添加学习任务并填写 DDL
    ↓
Room 保存任务数据
    ↓
AlarmManager 安排提醒
    ↓
到达提醒时间
    ↓
ReminderReceiver 接收广播
    ↓
NotificationHelper 发送通知
    ↓
用户点击通知进入任务详情
    ↓
用户标记任务完成
```

## 关键接口

- `TaskRepository.observeAllTasks()`
- `TaskRepository.saveTask(task)`
- `TaskRepository.setFinished(id, finished)`
- `TaskRepository.deleteTask(id)`
- `ReminderScheduler.schedule(task)`
- `ReminderScheduler.cancel(taskId)`

## 权限说明

- `POST_NOTIFICATIONS`：Android 13 及以上发送通知需要用户授权。
- `SCHEDULE_EXACT_ALARM`：用于尽量精确安排 DDL 提醒。
- `RECEIVE_BOOT_COMPLETED`：手机重启后恢复未完成任务提醒。

## 可扩展点

- 任务统计卡片
- 横屏适配
- 使用 WorkManager 做非精确后台同步
- 后续小组项目中扩展课程表、校园资讯和多人任务

## 增强功能说明

- 搜索：在首页输入关键词后，按任务标题、课程名和备注进行本地过滤。
- 逾期高亮：未完成且截止时间早于当前时间的任务，会在列表中显示红色背景和“已逾期”标识。
- 示例任务：设置页可以一键生成 4 条演示任务，其中包含不同课程、不同优先级和一条逾期任务，方便课堂演示和测试。
