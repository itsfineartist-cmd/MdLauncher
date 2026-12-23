package com.example.ui.home

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.notifications.ReviewReminderHelper
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    initialCategory: TaskCategory,
    existingTask: WorkspaceTask? = null,
    bossOptions: List<String>,
    areaOptions: List<String>,
    defaultMonthKey: String,
    onDismiss: () -> Unit,
    onSaveNew: (
        title: String,
        category: TaskCategory,
        status: TaskStatus,
        dueLabel: String,
        bossName: String,
        areaName: String,
        remark: String,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int?,
        goalType: GoalType?,
        monthKey: String,
        dueDateMillis: Long?,
    ) -> Unit,
    onSaveEdit: (WorkspaceTask) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val effectiveCategory = existingTask?.category ?: initialCategory
    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var remark by remember(existingTask) { mutableStateOf(existingTask?.remark.orEmpty()) }
    var bossName by remember(existingTask, bossOptions) {
        mutableStateOf(
            existingTask?.bossName?.takeIf { it.isNotBlank() }
                ?: bossOptions.firstOrNull().orEmpty(),
        )
    }
    var areaName by remember(existingTask, areaOptions) {
        mutableStateOf(
            existingTask?.areaName?.takeIf { it.isNotBlank() }
                ?: areaOptions.firstOrNull().orEmpty(),
        )
    }
    var selectedStatus by remember(existingTask) {
        mutableStateOf(
            if (existingTask?.status == TaskStatus.WAITING) TaskStatus.WAITING else TaskStatus.PENDING,
        )
    }
    var recurrence by remember(existingTask) {
        mutableStateOf(
            existingTask?.recurrence ?: if (effectiveCategory == TaskCategory.GOALS) TaskRecurrence.DAILY else TaskRecurrence.ONCE,
        )
    }
    var recurrenceDay by remember(existingTask) {
        mutableIntStateOf(existingTask?.recurrenceDayOfWeek ?: Calendar.MONDAY)
    }
    var goalType by remember(existingTask) {
        mutableStateOf(existingTask?.goalType ?: GoalType.ADD_HABIT)
    }
    var dueDateMillis by remember(existingTask) {
        mutableStateOf(existingTask?.dueDateMillis ?: System.currentTimeMillis())
    }
    var dueLabel by remember(existingTask) {
        mutableStateOf(existingTask?.dueLabel?.takeIf { it.isNotBlank() } ?: "Today")
    }
    var monthKey by remember(existingTask, defaultMonthKey) {
        mutableStateOf(existingTask?.monthKey?.takeIf { it.isNotBlank() } ?: defaultMonthKey)
    }

    var showBossMenu by remember { mutableStateOf(false) }
    var showAreaMenu by remember { mutableStateOf(false) }
    var showRecurrenceMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val dialogTitle = when {
        existingTask != null -> "Edit ${effectiveCategory.label}"
        effectiveCategory == TaskCategory.WORK -> "New Work Task"
        effectiveCategory == TaskCategory.PERSONAL -> "New Personal Task"
        else -> "New Goal"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Work Tab: Boss Name + Area Dropdowns on top row
                if (effectiveCategory == TaskCategory.WORK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            WorkspaceDropdownField(
                                label = "Boss",
                                value = bossName.ifBlank { "Select Boss" },
                                onClick = { showBossMenu = true },
                                modifier = Modifier.testTag("task_boss_dropdown"),
                            )
                            DropdownMenu(
                                expanded = showBossMenu,
                                onDismissRequest = { showBossMenu = false },
                                containerColor = theme.cardFill,
                            ) {
                                bossOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontFamily = fontFamily, color = theme.textPrimary) },
                                        onClick = {
                                            bossName = option
                                            showBossMenu = false
                                        },
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            WorkspaceDropdownField(
                                label = "Area",
                                value = areaName.ifBlank { "Select Area" },
                                onClick = { showAreaMenu = true },
                                modifier = Modifier.testTag("task_area_dropdown"),
                            )
                            DropdownMenu(
                                expanded = showAreaMenu,
                                onDismissRequest = { showAreaMenu = false },
                                containerColor = theme.cardFill,
                            ) {
                                areaOptions.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontFamily = fontFamily, color = theme.textPrimary) },
                                        onClick = {
                                            areaName = option
                                            showAreaMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Title / Goal Name
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            text = if (effectiveCategory == TaskCategory.GOALS) "Goal Name" else "Title",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        focusedLabelColor = theme.accent,
                        unfocusedLabelColor = theme.textSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input"),
                )

                // Personal tab status selector (or when editing existing task)
                if (effectiveCategory == TaskCategory.PERSONAL || existingTask != null) {
                    Text(
                        text = "Status",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(TaskStatus.PENDING, TaskStatus.WAITING).forEach { st ->
                            val selected = selectedStatus == st
                            val shape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(shape)
                                    .background(if (selected) theme.accent else theme.cardFill)
                                    .border(1.dp, if (selected) theme.accent else theme.cardBorder, shape)
                                    .clickable { selectedStatus = st },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = st.label,
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) theme.onAccent else theme.textPrimary,
                                )
                            }
                        }
                    }
                }

                // Goal Type selector for Goals
                if (effectiveCategory == TaskCategory.GOALS) {
                    Text(
                        text = "Goal Type",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GoalType.entries.forEach { gt ->
                            val selected = goalType == gt
                            val shape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(shape)
                                    .background(if (selected) theme.accent else theme.cardFill)
                                    .border(1.dp, if (selected) theme.accent else theme.cardBorder, shape)
                                    .clickable { goalType = gt },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = gt.label,
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) theme.onAccent else theme.textPrimary,
                                )
                            }
                        }
                    }
                }

                // Remark input
                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = {
                        Text(
                            text = "Remark",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        focusedLabelColor = theme.accent,
                        unfocusedLabelColor = theme.textSecondary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_remark_input"),
                )

                // Due Date Picker (for Work & Personal) + Recurrence dropdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (effectiveCategory != TaskCategory.GOALS) {
                        Box(modifier = Modifier.weight(1f)) {
                            WorkspaceDropdownField(
                                label = "Due Date",
                                value = dueLabel,
                                trailingIcon = AppVectors.CalendarMonth,
                                onClick = { showDatePicker = true },
                                modifier = Modifier.testTag("task_due_date_button"),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        WorkspaceDropdownField(
                            label = "Recurrence",
                            value = recurrence.label,
                            onClick = { showRecurrenceMenu = true },
                            modifier = Modifier.testTag("task_recurrence_dropdown"),
                        )
                        DropdownMenu(
                            expanded = showRecurrenceMenu,
                            onDismissRequest = { showRecurrenceMenu = false },
                            containerColor = theme.cardFill,
                        ) {
                            TaskRecurrence.entries.forEach { rec ->
                                DropdownMenuItem(
                                    text = { Text(rec.label, fontFamily = fontFamily, color = theme.textPrimary) },
                                    onClick = {
                                        recurrence = rec
                                        showRecurrenceMenu = false
                                    },
                                )
                            }
                        }
                    }
                }

                // Weekly Day-of-Week Selector
                if (recurrence == TaskRecurrence.WEEKLY) {
                    Text(
                        text = "Repeat Day (Weekly)",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textSecondary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        weekdayOptions().forEach { (dow, shortName) ->
                            val selected = recurrenceDay == dow
                            val shape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(shape)
                                    .background(if (selected) theme.accent else theme.cardFill)
                                    .border(1.dp, if (selected) theme.accent else theme.cardBorder, shape)
                                    .clickable { recurrenceDay = dow }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = shortName,
                                    fontFamily = fontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) theme.onAccent else theme.textPrimary,
                                )
                            }
                        }
                    }
                }

                // Delete button inside Edit Task dialog
                if (existingTask != null && onDelete != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        border = androidx.compose.foundation.BorderStroke(1.dp, theme.pendingText.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = theme.pendingBadgeBg.copy(alpha = 0.35f),
                            contentColor = theme.pendingText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("task_edit_delete_button"),
                    ) {
                        Icon(
                            imageVector = AppVectors.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Delete Task",
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = title.trim()
                    if (clean.isEmpty()) return@Button
                    val dow = if (recurrence == TaskRecurrence.WEEKLY) recurrenceDay else null
                    val gType = if (effectiveCategory == TaskCategory.GOALS) goalType else null
                    if (existingTask != null) {
                        onSaveEdit(
                            existingTask.copy(
                                title = clean,
                                status = if (existingTask.isCompleted) TaskStatus.DONE else selectedStatus,
                                dueLabel = dueLabel,
                                bossName = if (effectiveCategory == TaskCategory.WORK) bossName else "",
                                areaName = if (effectiveCategory == TaskCategory.WORK) areaName else "",
                                remark = remark.trim(),
                                recurrence = recurrence,
                                recurrenceDayOfWeek = dow,
                                goalType = gType,
                                monthKey = monthKey,
                                dueDateMillis = dueDateMillis,
                            ),
                        )
                    } else {
                        val initStatus = if (effectiveCategory == TaskCategory.PERSONAL) selectedStatus else TaskStatus.PENDING
                        onSaveNew(
                            clean,
                            effectiveCategory,
                            initStatus,
                            dueLabel,
                            if (effectiveCategory == TaskCategory.WORK) bossName else "",
                            if (effectiveCategory == TaskCategory.WORK) areaName else "",
                            remark.trim(),
                            recurrence,
                            dow,
                            gType,
                            monthKey,
                            dueDateMillis,
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.testTag("task_save_button"),
            ) {
                Text(
                    text = if (existingTask != null) "Save" else stringResource(R.string.add_task_save),
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_task_cancel), fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selected = pickerState.selectedDateMillis
                        if (selected != null) {
                            dueDateMillis = selected
                            dueLabel = formatDueDateLabel(selected)
                            monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(selected))
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK", color = theme.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = theme.textSecondary)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun AddRemarkDialog(
    taskTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var draft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Add Remark",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    text = taskTitle,
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(
                        text = "What happened? Add update...",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        color = theme.textMuted,
                    )
                },
                singleLine = false,
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(theme.innerCornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    cursorColor = theme.accent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_remark_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty()) {
                        onSave(clean)
                    }
                },
                enabled = draft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = theme.onAccent,
                ),
                modifier = Modifier.testTag("add_remark_save_button"),
            ) {
                Text(
                    text = "Save",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.add_task_cancel),
                    fontFamily = fontFamily,
                    color = theme.textSecondary,
                )
            }
        },
    )
}

@Composable
fun RemarkHistoryDialog(
    task: WorkspaceTask,
    use24HourClock: Boolean,
    onDismiss: () -> Unit,
    onAddRemarkClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val history = remember(task.remark, task.remarkHistory) { task.resolvedRemarkHistory() }
    val fmt = remember(use24HourClock) {
        val pattern = if (use24HourClock) "MMM d, yyyy \u2022 HH:mm" else "MMM d, yyyy \u2022 h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        modifier = Modifier.testTag("remark_history_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Remark History",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Text(
                    text = task.title,
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    color = theme.accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No remarks yet. Tap Add Remark to log an update.",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = theme.textMuted,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    history.forEachIndexed { index, entry ->
                        val shape = RoundedCornerShape(theme.innerCornerRadius)
                        val timeText = if (entry.timestampMillis > 0L) {
                            fmt.format(Date(entry.timestampMillis))
                        } else {
                            "Earlier remark"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(theme.cardFill)
                                .border(
                                    width = 1.dp,
                                    color = if (index == 0) theme.accent.copy(alpha = 0.45f) else theme.cardBorder,
                                    shape = shape,
                                )
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = timeText,
                                fontFamily = fontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (index == 0) theme.accent else theme.textMuted,
                            )
                            Text(
                                text = entry.text,
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                color = theme.textPrimary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAddRemarkClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = theme.onAccent,
                ),
                modifier = Modifier.testTag("remark_history_add_button"),
            ) {
                Icon(
                    imageVector = AppVectors.Message,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Remark",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    fontFamily = fontFamily,
                    color = theme.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun WorkspaceDropdownField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector = AppVectors.KeyboardArrowDown,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(theme.cardFill)
            .border(1.dp, theme.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 10.sp,
            color = theme.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = value,
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = trailingIcon,
                contentDescription = label,
                tint = theme.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun WorkspaceSettingsSheetContent(
    state: LauncherUiState,
    onAddNewTask: (TaskCategory) -> Unit,
    onEditTask: (WorkspaceTask) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onDeleteWorkTaskWithPassword: (Int, String) -> Boolean,
    onSetupPasswordAndDeleteWorkTask: (Int, String) -> Boolean,
    onSetOrResetDeletePassword: (String, String) -> PasswordUpdateResult,
    onClearOldDataWithPassword: (String) -> OldDataCleanupResult = { OldDataCleanupResult.WrongPassword },
    onSetupPasswordAndClearOldData: (String) -> OldDataCleanupResult = { OldDataCleanupResult.EmptyPassword },
    onAddBoss: (String) -> Unit,
    onRemoveBoss: (String) -> Unit,
    onAddArea: (String) -> Unit,
    onRemoveArea: (String) -> Unit,
    onAddExpenseCategory: (String) -> Unit = {},
    onRemoveExpenseCategory: (String) -> Unit = {},
    onUpdateReviewSettings: (
        workEnabled: Boolean,
        workHour: Int,
        workMinute: Int,
        personalEnabled: Boolean,
        personalHour: Int,
        personalMinute: Int,
        goalsEnabled: Boolean,
        goalsHour: Int,
        goalsMinute: Int,
        alarmSoundEnabled: Boolean,
    ) -> Unit,
    onToggle24HourClock: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onExportMasterBackupJson: suspend () -> String = { "" },
    onRestoreMasterBackupJson: suspend (String) -> Result<Pair<Int, Int>> = { Result.failure(IllegalStateException("Unavailable")) },
    onOpenLauncherSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    var newBossInput by remember { mutableStateOf("") }
    var newAreaInput by remember { mutableStateOf("") }
    var newExpenseCategoryInput by remember { mutableStateOf("") }
    var currentPasswordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var showSettingsPasswords by remember { mutableStateOf(false) }
    var passwordFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var pendingMasterDeleteTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var showClearOldDataDialog by remember { mutableStateOf(false) }
    var cleanupFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifPermission by remember {
        mutableStateOf(ReviewReminderHelper.hasPostNotificationPermission(context))
    }
    var canExactAlarms by remember {
        mutableStateOf(ReviewReminderHelper.canScheduleExactAlarms(context))
    }
    var pendingTestAlert by remember { mutableStateOf(false) }
    var testAlertFeedback by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = ReviewReminderHelper.hasPostNotificationPermission(context)
                canExactAlarms = ReviewReminderHelper.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted && ReviewReminderHelper.hasPostNotificationPermission(context)
        if (pendingTestAlert) {
            pendingTestAlert = false
            if (hasNotifPermission) {
                val posted = ReviewReminderHelper.showReviewNotification(
                    context = context,
                    category = TaskCategory.WORK,
                    useAlarmSound = state.reviewAlarmSoundEnabled,
                    pendingTaskCount = state.workCount,
                )
                testAlertFeedback = if (posted) "Review notification sent" else "Enable app notifications in Settings"
            } else {
                testAlertFeedback = "Notification permission is blocked"
            }
        }
    }

    fun requestNotifPermissionIfMissing() {
        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Workspace Settings",
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )

        // Daily Review Alarms & Notifications
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Daily Review Alarms & Notifications",
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                    modifier = Modifier.weight(1f),
                )
                val testPillShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(testPillShape)
                        .background(theme.dockTileBg)
                        .border(1.dp, theme.accent.copy(alpha = 0.65f), testPillShape)
                        .clickable {
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pendingTestAlert = true
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val posted = ReviewReminderHelper.showReviewNotification(
                                    context = context,
                                    category = TaskCategory.WORK,
                                    useAlarmSound = state.reviewAlarmSoundEnabled,
                                    pendingTaskCount = state.workCount,
                                )
                                testAlertFeedback = if (posted) {
                                    "Review notification sent"
                                } else {
                                    "Enable app notifications in Settings"
                                }
                            }
                        }
                        .testTag("ws_test_review_notification_button")
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Test Alert",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
            }

            if (testAlertFeedback != null) {
                Text(
                    text = testAlertFeedback.orEmpty(),
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = theme.textSecondary,
                )
            }

            if (!hasNotifPermission) {
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    },
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Allow Notification Reminders",
                        fontFamily = fontFamily,
                        color = theme.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}"),
                                ),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Allow Exact Reminder Timing",
                        fontFamily = fontFamily,
                        color = theme.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            ReviewTimeConfigRow(
                label = "Work Review",
                enabled = state.workReviewEnabled,
                hour = state.workReviewHour,
                minute = state.workReviewMinute,
                use24HourClock = state.use24HourClock,
                testTag = "ws_work_review_time_picker",
                onToggle = { en ->
                    if (en) requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        en, state.workReviewHour, state.workReviewMinute,
                        state.personalReviewEnabled, state.personalReviewHour, state.personalReviewMinute,
                        state.goalsReviewEnabled, state.goalsReviewHour, state.goalsReviewMinute,
                        state.reviewAlarmSoundEnabled,
                    )
                },
                onTimePicked = { nextH, nextM ->
                    requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        state.workReviewEnabled, nextH, nextM,
                        state.personalReviewEnabled, state.personalReviewHour, state.personalReviewMinute,
                        state.goalsReviewEnabled, state.goalsReviewHour, state.goalsReviewMinute,
                        state.reviewAlarmSoundEnabled,
                    )
                },
            )

            ReviewTimeConfigRow(
                label = "Personal Review",
                enabled = state.personalReviewEnabled,
                hour = state.personalReviewHour,
                minute = state.personalReviewMinute,
                use24HourClock = state.use24HourClock,
                testTag = "ws_personal_review_time_picker",
                onToggle = { en ->
                    if (en) requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        state.workReviewEnabled, state.workReviewHour, state.workReviewMinute,
                        en, state.personalReviewHour, state.personalReviewMinute,
                        state.goalsReviewEnabled, state.goalsReviewHour, state.goalsReviewMinute,
                        state.reviewAlarmSoundEnabled,
                    )
                },
                onTimePicked = { nextH, nextM ->
                    requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        state.workReviewEnabled, state.workReviewHour, state.workReviewMinute,
                        state.personalReviewEnabled, nextH, nextM,
                        state.goalsReviewEnabled, state.goalsReviewHour, state.goalsReviewMinute,
                        state.reviewAlarmSoundEnabled,
                    )
                },
            )

            ReviewTimeConfigRow(
                label = "Goals Review",
                enabled = state.goalsReviewEnabled,
                hour = state.goalsReviewHour,
                minute = state.goalsReviewMinute,
                use24HourClock = state.use24HourClock,
                testTag = "ws_goals_review_time_picker",
                onToggle = { en ->
                    if (en) requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        state.workReviewEnabled, state.workReviewHour, state.workReviewMinute,
                        state.personalReviewEnabled, state.personalReviewHour, state.personalReviewMinute,
                        en, state.goalsReviewHour, state.goalsReviewMinute,
                        state.reviewAlarmSoundEnabled,
                    )
                },
                onTimePicked = { nextH, nextM ->
                    requestNotifPermissionIfMissing()
                    onUpdateReviewSettings(
                        state.workReviewEnabled, state.workReviewHour, state.workReviewMinute,
                        state.personalReviewEnabled, state.personalReviewHour, state.personalReviewMinute,
                        state.goalsReviewEnabled, nextH, nextM,
                        state.reviewAlarmSoundEnabled,
                    )
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Play Alarm Sound on Review Due", fontFamily = fontFamily, fontSize = 13.sp, color = theme.textPrimary)
                Switch(
                    checked = state.reviewAlarmSoundEnabled,
                    onCheckedChange = { snd ->
                        onUpdateReviewSettings(
                            state.workReviewEnabled, state.workReviewHour, state.workReviewMinute,
                            state.personalReviewEnabled, state.personalReviewHour, state.personalReviewMinute,
                            state.goalsReviewEnabled, state.goalsReviewHour, state.goalsReviewMinute,
                            snd,
                        )
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = theme.onAccent, checkedTrackColor = theme.accent),
                )
            }
        }

        // Boss & Area Dropdown Management
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Boss Names (Work)", fontFamily = fontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newBossInput,
                    onValueChange = { newBossInput = it },
                    placeholder = { Text("Add Boss name", fontFamily = fontFamily, fontSize = 12.sp, color = theme.textMuted) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        onAddBoss(newBossInput)
                        newBossInput = ""
                    },
                    enabled = newBossInput.isNotBlank(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add boss", tint = theme.accent)
                }
            }
            OptionChipsList(
                items = state.bossOptions,
                onRemove = onRemoveBoss,
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text("Work Areas", fontFamily = fontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newAreaInput,
                    onValueChange = { newAreaInput = it },
                    placeholder = { Text("Add Area name", fontFamily = fontFamily, fontSize = 12.sp, color = theme.textMuted) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        onAddArea(newAreaInput)
                        newAreaInput = ""
                    },
                    enabled = newAreaInput.isNotBlank(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add area", tint = theme.accent)
                }
            }
            OptionChipsList(
                items = state.areaOptions,
                onRemove = onRemoveArea,
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text("Expense Categories", fontFamily = fontFamily, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = theme.expenseAccent)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newExpenseCategoryInput,
                    onValueChange = { newExpenseCategoryInput = it },
                    placeholder = { Text("Add expense category", fontFamily = fontFamily, fontSize = 12.sp, color = theme.textMuted) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ws_settings_expense_category_input"),
                )
                IconButton(
                    onClick = {
                        onAddExpenseCategory(newExpenseCategoryInput)
                        newExpenseCategoryInput = ""
                    },
                    enabled = newExpenseCategoryInput.isNotBlank(),
                    modifier = Modifier.testTag("ws_settings_expense_category_add"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add expense category", tint = theme.expenseAccent)
                }
            }
            OptionChipsList(
                items = state.expenseCategories,
                onRemove = onRemoveExpenseCategory,
            )
        }

        // Work Task Delete Password Setup & Reset
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(12.dp)
                .testTag("ws_delete_password_card"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = AppVectors.Lock,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Work Task Delete Password",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (state.hasWorkDeletePassword) theme.completedBadgeBg else theme.pendingBadgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (state.hasWorkDeletePassword) "Protected" else "Not Set",
                        fontFamily = fontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.hasWorkDeletePassword) theme.completedText else theme.pendingText,
                    )
                }
            }
            Text(
                text = "Required when deleting Work tasks from the task screen or Master Task List. Personal tasks and Goals do not need a password.",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                color = theme.textSecondary,
            )
            val passwordTransformation = if (showSettingsPasswords) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            }
            if (state.hasWorkDeletePassword) {
                OutlinedTextField(
                    value = currentPasswordInput,
                    onValueChange = {
                        currentPasswordInput = it
                        passwordFeedback = null
                    },
                    label = { Text("Current Password", fontFamily = fontFamily, fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = passwordTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showSettingsPasswords = !showSettingsPasswords }) {
                            Icon(
                                imageVector = if (showSettingsPasswords) AppVectors.VisibilityOff else AppVectors.Visibility,
                                contentDescription = if (showSettingsPasswords) "Hide password" else "Show password",
                                tint = theme.textSecondary,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ws_current_password_input"),
                )
            }
            OutlinedTextField(
                value = newPasswordInput,
                onValueChange = {
                    newPasswordInput = it
                    passwordFeedback = null
                },
                label = {
                    Text(
                        text = if (state.hasWorkDeletePassword) "New Password" else "Set Password",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                    )
                },
                singleLine = true,
                visualTransformation = passwordTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = if (!state.hasWorkDeletePassword) {
                    {
                        IconButton(onClick = { showSettingsPasswords = !showSettingsPasswords }) {
                            Icon(
                                imageVector = if (showSettingsPasswords) AppVectors.VisibilityOff else AppVectors.Visibility,
                                contentDescription = if (showSettingsPasswords) "Hide password" else "Show password",
                                tint = theme.textSecondary,
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ws_new_password_input"),
            )
            OutlinedTextField(
                value = confirmPasswordInput,
                onValueChange = {
                    confirmPasswordInput = it
                    passwordFeedback = null
                },
                label = { Text("Confirm Password", fontFamily = fontFamily, fontSize = 12.sp) },
                singleLine = true,
                visualTransformation = passwordTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ws_confirm_password_input"),
            )
            passwordFeedback?.let { (msg, isOk) ->
                Text(
                    text = msg,
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOk) theme.completedText else theme.pendingText,
                )
            }
            Button(
                onClick = {
                    val cleanNew = newPasswordInput.trim()
                    if (cleanNew.isEmpty()) {
                        passwordFeedback = "Enter a non-empty password" to false
                        return@Button
                    }
                    if (cleanNew != confirmPasswordInput.trim()) {
                        passwordFeedback = "Passwords do not match" to false
                        return@Button
                    }
                    when (onSetOrResetDeletePassword(currentPasswordInput, cleanNew)) {
                        PasswordUpdateResult.SUCCESS -> {
                            currentPasswordInput = ""
                            newPasswordInput = ""
                            confirmPasswordInput = ""
                            passwordFeedback = (if (state.hasWorkDeletePassword) "Password reset successfully" else "Delete password saved") to true
                        }
                        PasswordUpdateResult.WRONG_CURRENT_PASSWORD -> {
                            passwordFeedback = "Current password is incorrect" to false
                        }
                        PasswordUpdateResult.EMPTY_PASSWORD -> {
                            passwordFeedback = "Enter a non-empty password" to false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ws_save_password_button"),
            ) {
                Text(
                    text = if (state.hasWorkDeletePassword) "Reset Password" else "Set Password",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Manage All Tasks (Add / Edit / Remove directly)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Master Task List (${state.tasks.size})",
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                )
                TextButton(onClick = { onAddNewTask(TaskCategory.WORK) }) {
                    Text("+ Add Work", fontFamily = fontFamily, fontSize = 12.sp, color = theme.accent, fontWeight = FontWeight.Bold)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.tasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.dockTileBg)
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                fontFamily = fontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${task.category.label} \u2022 ${task.status.label} \u2022 ${task.monthKey}",
                                fontFamily = fontFamily,
                                fontSize = 10.5.sp,
                                color = theme.textSecondary,
                                maxLines = 1,
                            )
                        }
                        IconButton(onClick = { onEditTask(task) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit task", tint = theme.accent, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = {
                                if (task.category == TaskCategory.WORK) {
                                    pendingMasterDeleteTask = task
                                } else {
                                    onDeleteTask(task.id)
                                }
                            },
                            modifier = Modifier.testTag("master_delete_task_${task.id}"),
                        ) {
                            Icon(AppVectors.DeleteOutline, contentDescription = "Delete task", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Master Backup & Restore (survives uninstall & reinstall)
        MasterBackupRestoreCard(
            onExportJson = onExportMasterBackupJson,
            onRestoreJson = onRestoreMasterBackupJson,
        )

        // Password-Protected Clear Old Months Data
        val thisMonthKey = remember { currentMonthKey() }
        val cleanupPreview = remember(state.tasks, thisMonthKey) {
            planOldDataCleanup(state.tasks, thisMonthKey)
        }
        val cleanableCount = cleanupPreview.deleteIds.size + cleanupPreview.scrubMasterTasks.size
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = AppVectors.Lock,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Clear Old Data",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (cleanableCount > 0) theme.waitingBadgeBg else theme.completedBadgeBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (cleanableCount > 0) "$cleanableCount old" else "Clean",
                        fontFamily = fontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (cleanableCount > 0) theme.waitingText else theme.completedText,
                    )
                }
            }
            Text(
                text = "Removes older-month Work & Personal tasks and remark history before $thisMonthKey. Current month, Goals, and recurring master tasks are kept so they continue auto-adding.",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                color = theme.textSecondary,
                lineHeight = 15.sp,
            )
            cleanupFeedback?.let { (msg, isOk) ->
                Text(
                    text = msg,
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOk) theme.completedText else theme.pendingText,
                )
            }
            OutlinedButton(
                onClick = {
                    cleanupFeedback = null
                    showClearOldDataDialog = true
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, theme.pendingText.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = theme.pendingBadgeBg.copy(alpha = 0.45f),
                    contentColor = theme.pendingText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ws_clear_old_data_button"),
            ) {
                Icon(
                    imageVector = AppVectors.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Clear Old Months (Password Protected)",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                )
            }
        }

        // General Preferences
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("24-Hour Clock Format", fontFamily = fontFamily, fontSize = 13.5.sp, color = theme.textPrimary)
            Switch(
                checked = state.use24HourClock,
                onCheckedChange = onToggle24HourClock,
                colors = SwitchDefaults.colors(checkedThumbColor = theme.onAccent, checkedTrackColor = theme.accent),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Haptic Feedback", fontFamily = fontFamily, fontSize = 13.5.sp, color = theme.textPrimary)
            Switch(
                checked = state.hapticFeedbackEnabled,
                onCheckedChange = onToggleHaptic,
                colors = SwitchDefaults.colors(checkedThumbColor = theme.onAccent, checkedTrackColor = theme.accent),
            )
        }

        OutlinedButton(
            onClick = {
                onClose()
                onOpenLauncherSettings()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Open MD Home Theme & Gestures", fontFamily = fontFamily, color = theme.accent, fontWeight = FontWeight.SemiBold)
        }

        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.done_label), fontFamily = fontFamily, fontWeight = FontWeight.Bold)
        }
    }

    pendingMasterDeleteTask?.let { target ->
        WorkTaskDeleteConfirmDialog(
            taskTitle = target.title,
            hasPasswordSet = state.hasWorkDeletePassword,
            onDismiss = { pendingMasterDeleteTask = null },
            onVerifyAndDelete = { password ->
                val deleted = onDeleteWorkTaskWithPassword(target.id, password)
                if (deleted) {
                    pendingMasterDeleteTask = null
                }
                deleted
            },
            onSetupPasswordAndDelete = { newPassword ->
                val deleted = onSetupPasswordAndDeleteWorkTask(target.id, newPassword)
                if (deleted) {
                    pendingMasterDeleteTask = null
                }
                deleted
            },
        )
    }

    if (showClearOldDataDialog) {
        val thisMonthKey = remember { currentMonthKey() }
        val preview = remember(state.tasks, thisMonthKey) {
            planOldDataCleanup(state.tasks, thisMonthKey)
        }
        ClearOldDataPasswordDialog(
            currentMonthKey = thisMonthKey,
            deleteCount = preview.deleteIds.size,
            historyScrubCount = preview.scrubMasterTasks.size,
            keptMasterCount = preview.keptMasterCount,
            hasPasswordSet = state.hasWorkDeletePassword,
            onDismiss = { showClearOldDataDialog = false },
            onVerifyAndClear = { password ->
                val result = onClearOldDataWithPassword(password)
                if (result is OldDataCleanupResult.Success) {
                    showClearOldDataDialog = false
                    cleanupFeedback = "Cleared ${result.deletedCount} old tasks & ${result.clearedHistoryCount} remark logs (kept ${result.keptRecurringCount} recurring masters)." to true
                }
                result
            },
            onSetupPasswordAndClear = { newPassword ->
                val result = onSetupPasswordAndClearOldData(newPassword)
                if (result is OldDataCleanupResult.Success) {
                    showClearOldDataDialog = false
                    cleanupFeedback = "Password set. Cleared ${result.deletedCount} old tasks & ${result.clearedHistoryCount} remark logs (kept ${result.keptRecurringCount} recurring masters)." to true
                }
                result
            },
        )
    }
}

@Composable
private fun ClearOldDataPasswordDialog(
    currentMonthKey: String,
    deleteCount: Int,
    historyScrubCount: Int,
    keptMasterCount: Int,
    hasPasswordSet: Boolean,
    onDismiss: () -> Unit,
    onVerifyAndClear: (String) -> OldDataCleanupResult,
    onSetupPasswordAndClear: (String) -> OldDataCleanupResult,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AppVectors.Lock,
                    contentDescription = null,
                    tint = theme.pendingText,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (hasPasswordSet) "Clear Old Data" else "Set Password & Clear Old Data",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.5.sp,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Older than $currentMonthKey: $deleteCount tasks to remove, $historyScrubCount recurring remark logs to wipe, $keptMasterCount recurring masters kept. Current month & Goals are untouched.",
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                )
                val visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = {
                        Text(
                            if (hasPasswordSet) "Workspace Password" else "Create Password",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                        )
                    },
                    singleLine = true,
                    visualTransformation = visual,
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) AppVectors.VisibilityOff else AppVectors.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = theme.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_old_data_password_input"),
                )
                if (!hasPasswordSet) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text("Confirm Password", fontFamily = fontFamily, fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = visual,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = theme.pendingText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = password.trim()
                    if (clean.isEmpty()) {
                        errorMessage = "Please enter a password"
                        return@Button
                    }
                    if (!hasPasswordSet && clean != confirmPassword.trim()) {
                        errorMessage = "Passwords do not match"
                        return@Button
                    }
                    val res = if (hasPasswordSet) {
                        onVerifyAndClear(clean)
                    } else {
                        onSetupPasswordAndClear(clean)
                    }
                    when (res) {
                        is OldDataCleanupResult.Success -> Unit
                        OldDataCleanupResult.WrongPassword -> errorMessage = "Incorrect password"
                        OldDataCleanupResult.EmptyPassword -> errorMessage = "Please enter a password"
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.pendingText,
                    contentColor = Color.White,
                ),
                modifier = Modifier.testTag("clear_old_data_confirm_button"),
            ) {
                Text("Clear Old Data", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@Composable
fun WorkTaskDeleteConfirmDialog(
    taskTitle: String,
    hasPasswordSet: Boolean,
    onDismiss: () -> Unit,
    onVerifyAndDelete: (String) -> Boolean,
    onSetupPasswordAndDelete: (String) -> Boolean,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AppVectors.Lock,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (hasPasswordSet) "Verify Delete Password" else "Set Work Delete Password",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasPasswordSet) {
                        "Enter your delete password to remove \"$taskTitle\" and its status."
                    } else {
                        "Deleting Work tasks requires a password. Set a password now (you can change or reset it in Workspace Settings) to delete \"$taskTitle\"."
                    },
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                )
                val visual = if (showPassword) VisualTransformation.None else PasswordVisualTransformation()
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = {
                        Text(
                            text = if (hasPasswordSet) "Password" else "New Password",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                        )
                    },
                    singleLine = true,
                    visualTransformation = visual,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) AppVectors.VisibilityOff else AppVectors.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = theme.textSecondary,
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_password_verify_input"),
                )
                if (!hasPasswordSet) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text("Confirm Password", fontFamily = fontFamily, fontSize = 12.sp) },
                        singleLine = true,
                        visualTransformation = visual,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_password_confirm_input"),
                    )
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.pendingText,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = password.trim()
                    if (clean.isEmpty()) {
                        errorMessage = "Enter password"
                        return@Button
                    }
                    if (hasPasswordSet) {
                        if (!onVerifyAndDelete(clean)) {
                            errorMessage = "Incorrect password"
                        }
                    } else {
                        if (clean != confirmPassword.trim()) {
                            errorMessage = "Passwords do not match"
                            return@Button
                        }
                        if (!onSetupPasswordAndDelete(clean)) {
                            errorMessage = "Could not set password"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.testTag("delete_password_confirm_button"),
            ) {
                Text(
                    text = if (hasPasswordSet) "Delete" else "Set & Delete",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.add_task_cancel), fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@Composable
fun MasterBackupRestoreCard(
    onExportJson: suspend () -> String,
    onRestoreJson: suspend (String) -> Result<Pair<Int, Int>>,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = runCatching {
                val json = onExportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open destination file")
                }
            }
            statusFeedback = if (result.isSuccess) {
                "Master backup saved successfully" to true
            } else {
                (result.exceptionOrNull()?.message ?: "Backup export failed") to false
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Unable to read backup file")
                }
            }
            val parsedResult = rawResult.fold(
                onSuccess = { json -> onRestoreJson(json) },
                onFailure = { err -> Result.failure(err) },
            )
            statusFeedback = parsedResult.fold(
                onSuccess = { (taskCount, zikrLifetime) ->
                    "Restored $taskCount tasks, $zikrLifetime tasbeeh & all settings" to true
                },
                onFailure = { err ->
                    (err.message ?: "Invalid backup file") to false
                },
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(theme.innerCornerRadius))
            .background(theme.cardFill)
            .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
            .padding(12.dp)
            .testTag("master_backup_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Master Backup & Restore",
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = theme.accent,
        )
        Text(
            text = "Save a complete backup file of all tasks, Tasbih counts, review schedules, and launcher settings to restore anytime after reinstalling.",
            fontFamily = fontFamily,
            fontSize = 11.5.sp,
            color = theme.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = {
                    val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                    backupLauncher.launch("md_launcher_master_backup_$dateStamp.json")
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier
                    .weight(1f)
                    .testTag("master_backup_export_button"),
            ) {
                Icon(
                    imageVector = AppVectors.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Backup All", fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("master_backup_restore_button"),
            ) {
                Icon(
                    imageVector = AppVectors.Restore,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore", fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
            }
        }
        statusFeedback?.let { (msg, ok) ->
            Text(
                text = msg,
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (ok) theme.completedText else theme.pendingText,
            )
        }
    }
}

@Composable
private fun ReviewTimeConfigRow(
    label: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    use24HourClock: Boolean,
    testTag: String,
    onToggle: (Boolean) -> Unit,
    onTimePicked: (Int, Int) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val isSystem24Hour = use24HourClock || DateFormat.is24HourFormat(context)
    val timeFmt = remember(hour, minute, use24HourClock) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontFamily = fontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
            Text("At $timeFmt daily", fontFamily = fontFamily, fontSize = 11.sp, color = theme.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val pillShape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(pillShape)
                    .background(if (enabled) theme.dockTileBg else theme.cardFill.copy(alpha = 0.5f))
                    .border(
                        width = 1.dp,
                        color = if (enabled) theme.accent.copy(alpha = 0.7f) else theme.cardBorder.copy(alpha = 0.4f),
                        shape = pillShape,
                    )
                    .clickable(enabled = enabled) {
                        TimePickerDialog(
                            context,
                            { _, pickedHour, pickedMinute ->
                                onTimePicked(pickedHour, pickedMinute)
                            },
                            hour,
                            minute,
                            isSystem24Hour,
                        ).show()
                    }
                    .testTag(testTag)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = timeFmt,
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) theme.accent else theme.textMuted,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedThumbColor = theme.onAccent, checkedTrackColor = theme.accent),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChipsList(
    items: List<String>,
    onRemove: (String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { item ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(theme.dockTileBg)
                    .border(1.dp, theme.cardBorder, RoundedCornerShape(50))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item, fontFamily = fontFamily, fontSize = 11.5.sp, color = theme.textPrimary)
                if (items.size > 1) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(20.dp)
                            .clickable { onRemove(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove $item", tint = theme.textSecondary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

private fun weekdayOptions(): List<Pair<Int, String>> = listOf(
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat",
    Calendar.SUNDAY to "Sun",
)

fun formatDueDateLabel(millis: Long): String {
    val todayCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = millis }
    return when {
        todayCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            todayCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR) -> "Today"
        todayCal.apply { add(Calendar.DAY_OF_YEAR, 1) }.let {
            it.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                it.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        } -> "Tomorrow"
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))
    }
}
