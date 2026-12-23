package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.backup.LauncherBackupManager
import com.example.ui.home.GoalType
import com.example.ui.home.TaskCategory
import com.example.ui.home.TaskRecurrence
import com.example.ui.home.TaskStatus
import com.example.ui.home.WorkspaceTask
import com.example.ui.home.currentMonthKey

@Entity(tableName = "workspace_tasks")
data class WorkspaceTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val status: String,
    val dueLabel: String,
    val isCompleted: Boolean,
    val createdAt: Long = System.currentTimeMillis(),
    val bossName: String = "",
    val areaName: String = "",
    val remark: String = "",
    val remarkHistoryJson: String = "[]",
    val recurrence: String = TaskRecurrence.ONCE.name,
    val recurrenceDayOfWeek: Int? = null,
    val goalType: String? = null,
    val goalConfigJson: String = "{}",
    val monthKey: String = currentMonthKey(),
    val dueDateMillis: Long? = null,
    val isStarred: Boolean = false,
)

fun WorkspaceTaskEntity.toDomain(): WorkspaceTask {
    val parsedStatus = runCatching { TaskStatus.valueOf(status) }.getOrDefault(TaskStatus.PENDING)
    val done = isCompleted || parsedStatus == TaskStatus.DONE
    val parsedRecurrence = runCatching { TaskRecurrence.valueOf(recurrence) }.getOrDefault(TaskRecurrence.ONCE)
    val parsedGoalType = goalType?.let { raw -> runCatching { GoalType.valueOf(raw) }.getOrNull() }
    return WorkspaceTask(
        id = id,
        title = title,
        category = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.WORK),
        status = if (done) TaskStatus.DONE else parsedStatus,
        dueLabel = dueLabel,
        isCompleted = done,
        bossName = bossName,
        areaName = areaName,
        remark = remark,
        remarkHistory = LauncherBackupManager.decodeRemarkHistoryJson(remarkHistoryJson),
        recurrence = parsedRecurrence,
        recurrenceDayOfWeek = recurrenceDayOfWeek,
        goalType = parsedGoalType,
        goalConfigJson = if (goalConfigJson == "{}") "" else goalConfigJson,
        monthKey = monthKey.ifBlank { currentMonthKey() },
        dueDateMillis = dueDateMillis,
        isStarred = isStarred,
    )
}

fun WorkspaceTask.toEntity(createdAt: Long = System.currentTimeMillis()): WorkspaceTaskEntity {
    val done = isCompleted || status == TaskStatus.DONE
    return WorkspaceTaskEntity(
        id = id,
        title = title,
        category = category.name,
        status = if (done) TaskStatus.DONE.name else status.name,
        dueLabel = dueLabel,
        isCompleted = done,
        createdAt = createdAt,
        bossName = bossName,
        areaName = areaName,
        remark = remark,
        remarkHistoryJson = LauncherBackupManager.encodeRemarkHistoryJson(remarkHistory),
        recurrence = recurrence.name,
        recurrenceDayOfWeek = recurrenceDayOfWeek,
        goalType = goalType?.name,
        goalConfigJson = goalConfigJson.ifBlank { "{}" },
        monthKey = monthKey.ifBlank { currentMonthKey() },
        dueDateMillis = dueDateMillis,
        isStarred = isStarred,
    )
}
