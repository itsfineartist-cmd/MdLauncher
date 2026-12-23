package com.example.ui.home

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CompletedBadgeBg
import com.example.ui.theme.CompletedBadgeBorder
import com.example.ui.theme.CompletedBadgeText
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.PendingBadgeBg
import com.example.ui.theme.PendingBadgeBorder
import com.example.ui.theme.PendingBadgeText
import com.example.ui.theme.TaskGreenAccent
import com.example.ui.theme.WaitingBadgeText
import com.example.data.media.resolveAudioDisplayName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GoalPresetPickerDialog(
    onDismiss: () -> Unit,
    onSelectPreset: (GoalPresetTemplate) -> Unit,
    onCreateCustom: (GoalTrackingMode) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var selectedCategory by remember { mutableStateOf(GoalPresetCategory.ALL) }
    val allPresets = remember { defaultGoalPresets() }
    val filteredPresets = remember(selectedCategory, allPresets) {
        if (selectedCategory == GoalPresetCategory.ALL) {
            allPresets
        } else {
            allPresets.filter { it.category == selectedCategory }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        modifier = Modifier.testTag("goal_preset_picker_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Add Goal or Habit",
                    fontFamily = fontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Pick a preset to customize, or build your own",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = theme.textMuted,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GoalPresetCategory.entries.forEach { cat ->
                        val active = cat == selectedCategory
                        val chipShape = RoundedCornerShape(50)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(chipShape)
                                .background(if (active) theme.accent else theme.cardFill)
                                .border(1.dp, if (active) theme.accent else theme.cardBorder, chipShape)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cat.label,
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) theme.onAccent else theme.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Quick custom goal launcher button
                    val customShape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(customShape)
                            .background(theme.accent.copy(alpha = 0.14f))
                            .border(1.dp, theme.accent.copy(alpha = 0.55f), customShape)
                            .clickable { onCreateCustom(GoalTrackingMode.SIMPLE_HABIT) }
                            .testTag("goal_preset_custom_button")
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(theme.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = theme.onAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build Custom Goal",
                                fontFamily = fontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.accent,
                            )
                            Text(
                                text = "Choose Checklist, Quantity, Distance/Time, Quit or Simple",
                                fontFamily = fontFamily,
                                fontSize = 10.5.sp,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    filteredPresets.forEach { preset ->
                        val shape = RoundedCornerShape(theme.innerCornerRadius)
                        val isBreak = preset.goalType == GoalType.BREAK_HABIT
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .background(theme.cardFill)
                                .border(1.dp, theme.cardBorder, shape)
                                .clickable { onSelectPreset(preset) }
                                .testTag("goal_preset_${preset.key}")
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = preset.title,
                                        fontFamily = fontFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (isBreak) theme.pendingBadgeBg else theme.completedBadgeBg,
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = preset.config.mode.label,
                                            fontFamily = fontFamily,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isBreak) theme.pendingText else theme.accent,
                                        )
                                    }
                                }
                                Text(
                                    text = preset.subtitle,
                                    fontFamily = fontFamily,
                                    fontSize = 11.sp,
                                    color = theme.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = preset.recurrence.label,
                                fontFamily = fontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalConfigEditorDialog(
    existingTask: WorkspaceTask? = null,
    initialPreset: GoalPresetTemplate? = null,
    initialMode: GoalTrackingMode = GoalTrackingMode.SIMPLE_HABIT,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        goalType: GoalType,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int?,
        remark: String,
        config: GoalConfig,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val seedConfig = remember(existingTask, initialPreset, initialMode) {
        when {
            existingTask != null -> existingTask.resolvedGoalConfig()
            initialPreset != null -> initialPreset.config
            else -> GoalConfig(mode = initialMode, lastProgressDate = currentDateKey())
        }
    }

    var title by remember(existingTask, initialPreset) {
        mutableStateOf(existingTask?.title ?: initialPreset?.title.orEmpty())
    }
    var remark by remember(existingTask) {
        mutableStateOf(existingTask?.remark.orEmpty())
    }
    var mode by remember(seedConfig) { mutableStateOf(seedConfig.mode) }
    var goalType by remember(existingTask, initialPreset, mode) {
        mutableStateOf(
            existingTask?.goalType
                ?: initialPreset?.goalType
                ?: if (mode == GoalTrackingMode.QUIT_HABIT) GoalType.BREAK_HABIT else GoalType.ADD_HABIT,
        )
    }
    var recurrence by remember(existingTask, initialPreset) {
        mutableStateOf(existingTask?.recurrence ?: initialPreset?.recurrence ?: TaskRecurrence.DAILY)
    }
    var recurrenceDay by remember(existingTask) {
        mutableIntStateOf(existingTask?.recurrenceDayOfWeek ?: java.util.Calendar.MONDAY)
    }
    var showRecurrenceMenu by remember { mutableStateOf(false) }

    // Mode-specific fields
    var checklistDraft by remember(seedConfig) {
        mutableStateOf(
            if (seedConfig.checklistItems.isNotEmpty()) seedConfig.checklistItems.joinToString("\n")
            else "Step 1\nStep 2\nStep 3",
        )
    }
    var targetValueText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.targetValue > 0f) formatGoalNumber(seedConfig.targetValue) else "2500")
    }
    var unitText by remember(seedConfig) { mutableStateOf(seedConfig.unit.ifBlank { "ml" }) }
    var stepValueText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.stepValue > 0f) formatGoalNumber(seedConfig.stepValue) else "250")
    }
    var targetDistText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.targetDistanceKm > 0f) formatGoalNumber(seedConfig.targetDistanceKm) else "5")
    }
    var targetMinText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.targetDurationMin > 0) seedConfig.targetDurationMin.toString() else "30")
    }
    var costPerDayText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.costPerDay > 0f) formatGoalNumber(seedConfig.costPerDay) else "0")
    }
    var unitsPerDayText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.unitsPerDay > 0) seedConfig.unitsPerDay.toString() else "0")
    }
    var unitLabelText by remember(seedConfig) { mutableStateOf(seedConfig.unitLabel.ifBlank { "cigarettes" }) }
    var currencyText by remember(seedConfig) { mutableStateOf(seedConfig.currencySymbol.ifBlank { "$" }) }
    var customLabelTitle by remember(seedConfig) { mutableStateOf(seedConfig.customLabelTitle.ifBlank { "Book Name" }) }
    var customLabelValue by remember(seedConfig) { mutableStateOf(seedConfig.customLabel) }
    var focusMinutesText by remember(seedConfig) {
        mutableStateOf(if (seedConfig.focusMinutesTarget > 0) seedConfig.focusMinutesTarget.toString() else "")
    }
    var draftAudioPlaylist by remember(seedConfig) { mutableStateOf(seedConfig.audioPlaylist) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val picked = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        runCatching {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        }
                        GoalAudioTrack(
                            uri = uri.toString(),
                            title = resolveAudioDisplayName(context, uri),
                        )
                    }
                }
                val existing = draftAudioPlaylist.map { it.uri }.toSet()
                draftAudioPlaylist = draftAudioPlaylist + picked.filter { it.uri !in existing }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = theme.accent,
        unfocusedBorderColor = theme.cardBorder,
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        focusedLabelColor = theme.accent,
        unfocusedLabelColor = theme.textSecondary,
        cursorColor = theme.accent,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        modifier = Modifier.testTag("goal_editor_dialog"),
        title = {
            Text(
                text = if (existingTask != null) "Edit Goal" else "Setup Goal",
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Name", fontFamily = fontFamily, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                )

                Text(
                    text = "Tracking Style",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GoalTrackingMode.entries.forEach { m ->
                        val active = mode == m
                        val shape = RoundedCornerShape(50)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(if (active) theme.accent else theme.cardFill)
                                .border(1.dp, if (active) theme.accent else theme.cardBorder, shape)
                                .clickable {
                                    mode = m
                                    goalType = if (m == GoalTrackingMode.QUIT_HABIT) GoalType.BREAK_HABIT else GoalType.ADD_HABIT
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = m.label,
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) theme.onAccent else theme.textPrimary,
                            )
                        }
                    }
                }

                // Dynamic mode-specific configuration
                when (mode) {
                    GoalTrackingMode.CHECKLIST -> {
                        OutlinedTextField(
                            value = checklistDraft,
                            onValueChange = { checklistDraft = it },
                            label = { Text("Checklist Items (one per line)", fontFamily = fontFamily, fontSize = 12.sp) },
                            minLines = 3,
                            maxLines = 7,
                            shape = RoundedCornerShape(theme.innerCornerRadius),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("goal_checklist_input"),
                        )
                        Text(
                            text = "Goal auto-completes (Done) only when all items are ticked.",
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            color = theme.textMuted,
                        )
                    }
                    GoalTrackingMode.QUANTITY -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetValueText,
                                onValueChange = { targetValueText = it },
                                label = { Text("Target", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = unitText,
                                onValueChange = { unitText = it },
                                label = { Text("Unit", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.9f),
                            )
                            OutlinedTextField(
                                value = stepValueText,
                                onValueChange = { stepValueText = it },
                                label = { Text("Quick +", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                    }
                    GoalTrackingMode.DURATION_DISTANCE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = targetDistText,
                                onValueChange = { targetDistText = it },
                                label = { Text("Target km", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = targetMinText,
                                onValueChange = { targetMinText = it },
                                label = { Text("Target min", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = "Manual entry only — no device health or GPS required.",
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            color = theme.textMuted,
                        )
                    }
                    GoalTrackingMode.QUIT_HABIT -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = costPerDayText,
                                onValueChange = { costPerDayText = it },
                                label = { Text("Cost / day", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = currencyText,
                                onValueChange = { currencyText = it.take(4) },
                                label = { Text("Currency", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.7f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = unitsPerDayText,
                                onValueChange = { unitsPerDayText = it },
                                label = { Text("Units / day", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.9f),
                            )
                            OutlinedTextField(
                                value = unitLabelText,
                                onValueChange = { unitLabelText = it },
                                label = { Text("Item label", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                        Text(
                            text = "Includes 3-min Urge SOS breathing timer, triggers, clean streak & money saved.",
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            color = theme.textMuted,
                        )
                    }
                    GoalTrackingMode.SIMPLE_HABIT -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customLabelTitle,
                                onValueChange = { customLabelTitle = it },
                                label = { Text("Field Name", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(1.1f),
                            )
                            OutlinedTextField(
                                value = focusMinutesText,
                                onValueChange = { focusMinutesText = it },
                                label = { Text("Minutes", fontFamily = fontFamily, fontSize = 11.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(theme.innerCornerRadius),
                                colors = fieldColors,
                                modifier = Modifier.weight(0.9f),
                            )
                        }
                        OutlinedTextField(
                            value = customLabelValue,
                            onValueChange = { customLabelValue = it },
                            label = {
                                Text(
                                    text = customLabelTitle.ifBlank { "Book / Focus Name" },
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "e.g. Atomic Habits, Surah Yaseen...",
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    color = theme.textMuted,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(theme.innerCornerRadius),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("goal_custom_label_input"),
                        )
                    }
                }

                if (mode != GoalTrackingMode.SIMPLE_HABIT && mode != GoalTrackingMode.DURATION_DISTANCE) {
                    OutlinedTextField(
                        value = focusMinutesText,
                        onValueChange = { focusMinutesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Countdown Timer (min, optional)", fontFamily = fontFamily, fontSize = 11.5.sp) },
                        placeholder = { Text("e.g. 15 or 30 (shows on goal list)", fontFamily = fontFamily, fontSize = 11.5.sp, color = theme.textMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("goal_timer_minutes_input"),
                    )
                }

                if (seedConfig.presetKey == "focus_mode" || mode == GoalTrackingMode.SIMPLE_HABIT || draftAudioPlaylist.isNotEmpty()) {
                    val boxShape = RoundedCornerShape(theme.innerCornerRadius)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(boxShape)
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder, boxShape)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Audio / Song List (${draftAudioPlaylist.size})",
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary,
                                )
                                Text(
                                    text = "Pick songs or ambient audio from device",
                                    fontFamily = fontFamily,
                                    fontSize = 10.sp,
                                    color = theme.textMuted,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(theme.accent)
                                    .clickable { audioPickerLauncher.launch(arrayOf("audio/*")) }
                                    .testTag("goal_editor_add_audio_btn")
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+ Add",
                                    fontFamily = fontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.onAccent,
                                )
                            }
                        }
                        if (draftAudioPlaylist.isEmpty()) {
                            Text(
                                text = "No audio added yet — tap + Add to choose files.",
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                color = theme.textMuted,
                            )
                        } else {
                            draftAudioPlaylist.forEach { track ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(theme.workspaceContainerBg)
                                        .padding(start = 10.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = track.title,
                                        fontFamily = fontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { draftAudioPlaylist = draftAudioPlaylist.filterNot { it.uri == track.uri } },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove ${track.title}",
                                            tint = theme.textMuted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recurrence dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    val recShape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(recShape)
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder, recShape)
                            .clickable { showRecurrenceMenu = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Recurrence", fontFamily = fontFamily, fontSize = 10.sp, color = theme.textMuted)
                            Text(recurrence.label, fontFamily = fontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                        }
                        Icon(AppVectors.KeyboardArrowDown, contentDescription = "Recurrence", tint = theme.accent, modifier = Modifier.size(18.dp))
                    }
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

                if (recurrence == TaskRecurrence.WEEKLY) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            java.util.Calendar.SUNDAY to "Sun",
                            java.util.Calendar.MONDAY to "Mon",
                            java.util.Calendar.TUESDAY to "Tue",
                            java.util.Calendar.WEDNESDAY to "Wed",
                            java.util.Calendar.THURSDAY to "Thu",
                            java.util.Calendar.FRIDAY to "Fri",
                            java.util.Calendar.SATURDAY to "Sat",
                        ).forEach { (dow, short) ->
                            val active = recurrenceDay == dow
                            val shape = RoundedCornerShape(50)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(shape)
                                    .background(if (active) theme.accent else theme.cardFill)
                                    .border(1.dp, if (active) theme.accent else theme.cardBorder, shape)
                                    .clickable { recurrenceDay = dow }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(short, fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) theme.onAccent else theme.textPrimary)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = { Text("Note / Remark (optional)", fontFamily = fontFamily, fontSize = 12.sp) },
                    maxLines = 2,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (existingTask != null && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        border = BorderStroke(1.dp, theme.pendingText.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = theme.pendingBadgeBg.copy(alpha = 0.55f),
                            contentColor = theme.pendingText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("goal_edit_delete_button"),
                    ) {
                        Icon(AppVectors.DeleteOutline, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete Goal", fontFamily = fontFamily, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.testTag("goal_editor_save_button"),
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) return@Button
                    val parsedItems = checklistDraft.lines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    val builtConfig = seedConfig.copy(
                        mode = mode,
                        checklistItems = if (mode == GoalTrackingMode.CHECKLIST) parsedItems else seedConfig.checklistItems,
                        checkedItems = if (mode == GoalTrackingMode.CHECKLIST) seedConfig.checkedItems.filter { it in parsedItems } else seedConfig.checkedItems,
                        targetValue = targetValueText.toFloatOrNull()?.coerceAtLeast(1f) ?: seedConfig.targetValue.coerceAtLeast(1f),
                        unit = unitText.trim().ifBlank { "units" },
                        stepValue = stepValueText.toFloatOrNull()?.coerceAtLeast(0.1f) ?: 1f,
                        targetDistanceKm = targetDistText.toFloatOrNull()?.coerceAtLeast(0f) ?: 0f,
                        targetDurationMin = targetMinText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        quitStartMillis = if (mode == GoalTrackingMode.QUIT_HABIT && seedConfig.quitStartMillis <= 0L) System.currentTimeMillis() else seedConfig.quitStartMillis,
                        costPerDay = costPerDayText.toFloatOrNull()?.coerceAtLeast(0f) ?: 0f,
                        unitsPerDay = unitsPerDayText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        unitLabel = unitLabelText.trim().ifBlank { "units" },
                        currencySymbol = currencyText.trim().ifBlank { "$" },
                        customLabelTitle = customLabelTitle.trim().ifBlank { "Book / Focus" },
                        customLabel = customLabelValue.trim(),
                        focusMinutesTarget = focusMinutesText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        audioPlaylist = draftAudioPlaylist,
                        currentTrackIndex = if (draftAudioPlaylist.isEmpty()) 0 else seedConfig.currentTrackIndex.coerceIn(0, draftAudioPlaylist.size - 1),
                    )
                    onSave(
                        cleanTitle,
                        goalType,
                        recurrence,
                        if (recurrence == TaskRecurrence.WEEKLY) recurrenceDay else null,
                        remark.trim(),
                        builtConfig,
                    )
                },
            ) {
                Text(if (existingTask != null) "Save" else "Add Goal", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogDistanceTimeDialog(
    taskTitle: String,
    config: GoalConfig,
    onDismiss: () -> Unit,
    onLog: (addKm: Float, addMin: Int, note: String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var kmText by remember { mutableStateOf("") }
    var minText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = theme.accent,
        unfocusedBorderColor = theme.cardBorder,
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        focusedLabelColor = theme.accent,
        unfocusedLabelColor = theme.textSecondary,
        cursorColor = theme.accent,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Log Session", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    text = "$taskTitle \u2022 Today: ${formatGoalNumber(config.loggedDistanceKm)} km / ${config.loggedDurationMin} min",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    color = theme.accent,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kmText,
                        onValueChange = { kmText = it },
                        label = { Text("Add km", fontFamily = fontFamily, fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("goal_log_km_input"),
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        label = { Text("Add min", fontFamily = fontFamily, fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f).testTag("goal_log_min_input"),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1f to "1 km", 2f to "2 km", 5f to "5 km").forEach { (km, lbl) ->
                        QuickLogChip(label = "+$lbl") { kmText = formatGoalNumber((kmText.toFloatOrNull() ?: 0f) + km) }
                    }
                    listOf(15, 30, 45).forEach { m ->
                        QuickLogChip(label = "+$m min") { minText = ((minText.toIntOrNull() ?: 0) + m).toString() }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)", fontFamily = fontFamily, fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val km = kmText.toFloatOrNull() ?: 0f
            val mins = minText.toIntOrNull() ?: 0
            Button(
                enabled = km > 0f || mins > 0,
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                onClick = { onLog(km, mins, note) },
                modifier = Modifier.testTag("goal_log_save_button"),
            ) {
                Text("Log", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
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
fun LogQuantityDialog(
    taskTitle: String,
    config: GoalConfig,
    onDismiss: () -> Unit,
    onSetQuantity: (Float) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var amountText by remember { mutableStateOf(formatGoalNumber(config.currentValue)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        title = {
            Text("Update $taskTitle", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Target: ${formatGoalNumber(config.targetValue)} ${config.unit}",
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = theme.accent,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Total today (${config.unit})", fontFamily = fontFamily, fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        focusedLabelColor = theme.accent,
                        unfocusedLabelColor = theme.textSecondary,
                        cursorColor = theme.accent,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("goal_qty_input"),
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                onClick = { onSetQuantity((amountText.toFloatOrNull() ?: 0f).coerceAtLeast(0f)) },
            ) {
                Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrgeSosDialog(
    taskTitle: String,
    onDismiss: () -> Unit,
    onLogUrge: (trigger: String, intensity: Int, resisted: Boolean, note: String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var timerRunning by remember { mutableStateOf(true) }
    var remainingSec by remember { mutableIntStateOf(180) }
    var selectedTrigger by remember { mutableStateOf("Stress") }
    var intensity by remember { mutableIntStateOf(3) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(timerRunning, remainingSec) {
        if (timerRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
    }

    val cyclePos = (180 - remainingSec) % 12
    val phaseLabel = when {
        !timerRunning -> "Paused"
        remainingSec == 0 -> "Craving peak passed!"
        cyclePos < 4 -> "Inhale slowly..."
        cyclePos < 8 -> "Hold gently..."
        else -> "Exhale slowly..."
    }
    val targetScale = when {
        !timerRunning -> 1f
        cyclePos < 4 -> 1.18f
        cyclePos < 8 -> 1.18f
        else -> 0.88f
    }
    val breathScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200),
        label = "sos_breath_scale",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        modifier = Modifier.testTag("goal_sos_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SOS Craving Relief", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = theme.accent)
                Text(taskTitle, fontFamily = fontFamily, fontSize = 12.sp, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 3-Minute Breathing Timer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(theme.innerCornerRadius))
                        .background(theme.cardFill)
                        .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(theme.innerCornerRadius))
                        .padding(vertical = 14.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .scale(breathScale)
                            .clip(CircleShape)
                            .background(theme.accent.copy(alpha = 0.20f))
                            .border(2.dp, theme.accent, CircleShape)
                            .clickable { timerRunning = !timerRunning },
                        contentAlignment = Alignment.Center,
                    ) {
                        val mm = remainingSec / 60
                        val ss = remainingSec % 60
                        Text(
                            text = String.format(Locale.US, "%d:%02d", mm, ss),
                            fontFamily = fontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accent,
                        )
                    }
                    Text(phaseLabel, fontFamily = fontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = theme.textPrimary)
                    Text(
                        text = if (timerRunning) "Tap circle to pause \u2022 Most urges pass in 3 min" else "Tap circle to resume",
                        fontFamily = fontFamily,
                        fontSize = 10.sp,
                        color = theme.textMuted,
                    )
                }

                Text("What triggered it?", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = theme.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    defaultUrgeTriggers().forEach { trig ->
                        val active = selectedTrigger == trig
                        val shape = RoundedCornerShape(50)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(if (active) theme.accent else theme.cardFill)
                                .border(1.dp, if (active) theme.accent else theme.cardBorder, shape)
                                .clickable { selectedTrigger = trig }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(trig, fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) theme.onAccent else theme.textPrimary)
                        }
                    }
                }

                Text("Urge Strength: $intensity / 5", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = theme.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    (1..5).forEach { level ->
                        val active = intensity == level
                        val shape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(if (active) theme.pendingText else theme.cardFill)
                                .border(1.dp, if (active) theme.pendingText else theme.cardBorder, shape)
                                .clickable { intensity = level }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = level.toString(),
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else theme.textPrimary,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Quick note (optional)", fontFamily = fontFamily, fontSize = 11.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        cursorColor = theme.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onLogUrge(selectedTrigger, intensity, false, note) },
                        border = BorderStroke(1.dp, theme.pendingText.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = theme.pendingText),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("goal_sos_slip_button"),
                    ) {
                        Text("Log Slip", fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onLogUrge(selectedTrigger, intensity, true, note) },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                        modifier = Modifier.weight(1.25f).heightIn(min = 48.dp).testTag("goal_sos_resisted_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("I Resisted", fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@Composable
fun GoalDetailDialog(
    task: WorkspaceTask,
    use24HourClock: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onAddRemark: () -> Unit,
    onUpdateCustomLabel: (String) -> Unit,
    onOpenSos: () -> Unit,
    onOpenLogDistance: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val cfg = remember(task.goalConfigJson, task.isCompleted) { task.resolvedGoalConfig() }
    val done = task.isCompleted || task.status == TaskStatus.DONE
    val pct = cfg.progressPercent(fallbackDone = done)
    val last28Days = remember { lastNDaysKeys(28) }
    val todayKey = remember { currentDateKey() }

    var bookDraft by remember(cfg.customLabel) { mutableStateOf(cfg.customLabel) }

    val fmt = remember(use24HourClock) {
        SimpleDateFormat(if (use24HourClock) "MMM d \u2022 HH:mm" else "MMM d \u2022 h:mm a", Locale.getDefault())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.workspaceContainerBg,
        titleContentColor = theme.textPrimary,
        textContentColor = theme.textSecondary,
        modifier = Modifier.testTag("goal_detail_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(task.title, fontFamily = fontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${cfg.mode.label} \u2022 ${task.recurrence.label} \u2022 $pct%",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("goal_detail_edit_button")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Goal", tint = theme.accent, modifier = Modifier.size(19.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Streak Stats Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalStatTile("Current Streak", "${cfg.streakDays}d", Modifier.weight(1f))
                    GoalStatTile("Best Streak", "${cfg.bestStreakDays}d", Modifier.weight(1f))
                    GoalStatTile("Today", "$pct%", Modifier.weight(1f))
                }

                // 28-Day Consistency Heatmap
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(theme.innerCornerRadius))
                        .background(theme.cardFill)
                        .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Last 28 Days Consistency", fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary)
                    last28Days.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            week.forEach { dKey ->
                                val dayPct = if (dKey == todayKey) pct else (cfg.historyMap[dKey] ?: 0)
                                val cellColor = when {
                                    dayPct >= 100 -> theme.accent
                                    dayPct >= 50 -> theme.accent.copy(alpha = 0.55f)
                                    dayPct > 0 -> theme.accent.copy(alpha = 0.28f)
                                    else -> theme.dockTileBg
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cellColor)
                                        .border(
                                            width = if (dKey == todayKey) 1.dp else 0.dp,
                                            color = if (dKey == todayKey) theme.textPrimary else Color.Transparent,
                                            shape = RoundedCornerShape(4.dp),
                                        ),
                                )
                            }
                        }
                    }
                }

                // Mode-specific deep tools
                when (cfg.mode) {
                    GoalTrackingMode.SIMPLE_HABIT -> {
                        OutlinedTextField(
                            value = bookDraft,
                            onValueChange = { bookDraft = it },
                            label = { Text(cfg.customLabelTitle.ifBlank { "Book / Focus Name" }, fontFamily = fontFamily, fontSize = 11.5.sp) },
                            singleLine = true,
                            trailingIcon = {
                                if (bookDraft.trim() != cfg.customLabel) {
                                    IconButton(onClick = { onUpdateCustomLabel(bookDraft) }) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Save name", tint = theme.accent)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(theme.innerCornerRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = theme.accent,
                                unfocusedBorderColor = theme.cardBorder,
                                focusedTextColor = theme.textPrimary,
                                unfocusedTextColor = theme.textPrimary,
                                cursorColor = theme.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    GoalTrackingMode.QUIT_HABIT -> {
                        val saved = cfg.computeMoneySaved()
                        val avoided = cfg.computeUnitsAvoided()
                        val resistedCount = cfg.urgeHistory.count { it.resisted }
                        val elapsedHrs = cfg.cleanHours()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoalStatTile("Clean Time", cfg.formatCleanDuration(), Modifier.weight(1f))
                            GoalStatTile("Saved", "${cfg.currencySymbol}${String.format(Locale.US, "%.1f", saved)}", Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoalStatTile("Urges Beat", resistedCount.toString(), Modifier.weight(1f))
                            GoalStatTile(
                                if (cfg.unitsPerDay > 0) "Avoided" else "Slips",
                                if (cfg.unitsPerDay > 0) "$avoided" else "${cfg.slipCount}",
                                Modifier.weight(1f),
                            )
                        }
                        Button(
                            onClick = onOpenSos,
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Open Urge SOS & Breathing Timer", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }

                        if (cfg.presetKey == "quit_smoking" || task.title.contains("smok", ignoreCase = true)) {
                            Text("Health Recovery Milestones", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary)
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                smokingRecoveryMilestones().forEach { ms ->
                                    val unlocked = elapsedHrs >= ms.hoursRequired
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (unlocked) theme.completedBadgeBg else theme.cardFill)
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (unlocked) "\u2713 ${ms.label}" else ms.label,
                                            fontFamily = fontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (unlocked) TaskGreenAccent else theme.textMuted,
                                            modifier = Modifier.width(68.dp),
                                        )
                                        Text(
                                            text = ms.description,
                                            fontFamily = fontFamily,
                                            fontSize = 11.sp,
                                            color = if (unlocked) theme.textPrimary else theme.textMuted,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        if (cfg.urgeHistory.isNotEmpty()) {
                            Text("Recent Urge Log", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary)
                            cfg.urgeHistory.take(8).forEach { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(theme.cardFill)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.trigger} \u2022 ${entry.intensity}/5",
                                            fontFamily = fontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.textPrimary,
                                        )
                                        Text(
                                            text = fmt.format(Date(entry.timestampMillis)) +
                                                if (entry.note.isNotBlank()) " \u2022 ${entry.note}" else "",
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            color = theme.textMuted,
                                        )
                                    }
                                    Text(
                                        text = if (entry.resisted) "Resisted" else "Slip",
                                        fontFamily = fontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (entry.resisted) theme.completedText else theme.waitingText,
                                    )
                                }
                            }
                        }
                    }
                    GoalTrackingMode.DURATION_DISTANCE -> {
                        val pace = cfg.formatPace()
                        if (pace != null) {
                            GoalStatTile("Average Pace Today", pace, Modifier.fillMaxWidth())
                        }
                        Button(
                            onClick = onOpenLogDistance,
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("+ Log Distance / Time", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> Unit
                }

                // Remark history preview
                val remarks = task.resolvedRemarkHistory()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Notes (${remarks.size})", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary)
                    QuickLogChip(label = "+ Add Note", onClick = onAddRemark)
                }
                remarks.take(5).forEach { r ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.cardFill)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        if (r.timestampMillis > 0L) {
                            Text(fmt.format(Date(r.timestampMillis)), fontFamily = fontFamily, fontSize = 9.5.sp, color = theme.accent)
                        }
                        Text(r.text, fontFamily = fontFamily, fontSize = 11.5.sp, color = theme.textPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontFamily = fontFamily, color = theme.accent, fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun GoalStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(theme.innerCornerRadius))
            .background(theme.cardFill)
            .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontFamily = fontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = theme.accent, maxLines = 1)
        Text(label, fontFamily = fontFamily, fontSize = 9.5.sp, color = theme.textMuted, maxLines = 1)
    }
}

@Composable
private fun QuickLogChip(label: String, onClick: () -> Unit) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(theme.dockTileBg)
            .border(1.dp, theme.accent.copy(alpha = 0.5f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = fontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.accent)
    }
}
