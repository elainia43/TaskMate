# TaskMate

TaskMate 是一个个人学习任务与 DDL 提醒 App，适合作为 Kotlin/Android 课程个人项目。项目采用 Kotlin、Jetpack Compose、Room 和 Android 通知机制实现，不依赖后端服务。

## 已搭建功能

- 今日任务和全部任务列表
- 添加、编辑、查看、删除任务
- 标记任务为已完成或未完成
- Room 本地数据库持久化
- AlarmManager + BroadcastReceiver 到点提醒
- 通知点击跳转任务详情页
- 按课程筛选任务
- 未完成 / 逾期任务统计
- 任务标题、课程、备注搜索
- 逾期任务红色高亮
- 一键生成演示任务
- 设置页通知总开关和清空数据

## 技术结构

```text
ui/            Compose 页面、Activity、ViewModel
data/local/    Room Entity、Dao、Database
data/repository/ 任务数据仓库
reminder/      Alarm 调度、通知、广播接收器
di/            简单依赖容器 AppContainer
model/         业务枚举和模型
```

## 页面

- `MainActivity`：今日任务 / 全部任务
- `EditTaskActivity`：添加 / 编辑任务
- `TaskDetailActivity`：任务详情
- `SettingsActivity`：通知设置、清空数据、关于 App

## 构建说明

当前仓库没有提交 Gradle Wrapper。建议用 Android Studio 打开 `TaskMate` 目录并同步项目；如果要用命令行构建，需要先安装 Android SDK 和 Gradle，然后执行：

```bash
gradle :app:assembleDebug
```

如果需要固定命令行构建环境，可以在安装 Gradle 后执行：

```bash
gradle wrapper
```

再使用 `./gradlew :app:assembleDebug`。

## 测试建议

- 添加任务后确认列表出现新任务
- 标题为空时保存应提示错误
- 编辑任务后详情页显示更新内容
- 删除任务后列表不再显示
- 标记完成后通知应取消
- 设置 1 分钟后的提醒，确认系统通知出现
- 点击通知进入对应任务详情页
- 添加不同课程任务，确认首页筛选正确
- 输入关键词搜索任务，确认列表只显示匹配项
- 保留一条逾期未完成任务，确认任务卡片红色高亮
- 点击“生成示例任务”，确认首页出现 4 条演示任务
- 关闭并重新打开 App，确认任务仍存在
