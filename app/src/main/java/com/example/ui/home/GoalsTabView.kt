package com.example.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CompletedBadgeBg
import com.example.ui.theme.CompletedBadgeBorder
import com.example.ui.theme.CompletedBadgeText
import com.example.ui.theme.CompletedCardBg
import com.example.ui.theme.CompletedCardBorder
import com.example.ui.theme.FilterPillBg
import com.example.ui.theme.FilterPillBorder
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.PendingBadgeBg
import com.example.ui.theme.PendingBadgeBorder
import com.example.ui.theme.PendingBadgeText
import com.example.ui.theme.PendingCardBg
import com.example.ui.theme.PendingCardBorder
import com.example.ui.theme.PendingRedAccent
import com.example.ui.theme.TaskCheckboxBorder
import com.example.ui.theme.TaskGreenAccent
import com.example.ui.theme.WorkspaceActionBg
import java.util.Locale
import kotlin.math.roundToInt

private enum class GoalViewFilter(val label: String) {
    ALL("All"),
    BUILD("Build"),
    BREAK("Break"),
    PENDING("Pending"),
    DONE("Done"),
}

@Composable
fun GoalsTabContent(
    goals: List<WorkspaceTask>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenPresets: () -> Unit,
    onToggleGoalComplete: (Int) -> Unit,
    onToggleChecklistItem: (Int, String) -> Unit,
    onAdjustQuantity: (Int, Float) -> Unit,
    onOpenQuantityDialog: (WorkspaceTask) -> Unit,
    onOpenLogDistance: (WorkspaceTask) -> Unit,
    onOpenSosDialog: (WorkspaceTask) -> Unit,
    onToggleCleanToday: (Int) -> Unit,
    onOpenDetail: (WorkspaceTask) -> Unit,
    onEditGoal: (WorkspaceTask) -> Unit,
    onAddRemark: (WorkspaceTask) -> Unit,
    goalTimers: Map<Int, GoalTimerState> = emptyMap(),
    onStartPauseTimer: (Int) -> Unit = {},
    onResetTimer: (Int) -> Unit = {},
    onCompleteFromTimer: (Int) -> Unit = {},
    goalAudioState: GoalAudioPlaybackState = GoalAudioPlaybackState(),
    onAddAudioForGoal: (Int) -> Unit = {},
    onToggleAudioPlayPause: (Int) -> Unit = {},
    onPrevAudioTrack: (Int) -> Unit = {},
    onNextAudioTrack: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var activeFilter by remember { mutableStateOf(GoalViewFilter.ALL) }

    val totalPending = goals.count { !it.isCompleted && it.status != TaskStatus.DONE }
    val totalDone = goals.count { it.isCompleted || it.status == TaskStatus.DONE }
    val overallProgress = remember(goals) {
        if (goals.isEmpty()) 0
        else (goals.sumOf { it.goalProgressPercent() }.toFloat() / goals.size).roundToInt().coerceIn(0, 100)
    }

    val filteredGoals = remember(goals, activeFilter, searchQuery) {
        val q = searchQuery.trim()
        goals.filter { goal ->
            val done = goal.isCompleted || goal.status == TaskStatus.DONE
            val matchesFilter = when (activeFilter) {
                GoalViewFilter.ALL -> true
                GoalViewFilter.BUILD -> goal.goalType != GoalType.BREAK_HABIT
                GoalViewFilter.BREAK -> goal.goalType == GoalType.BREAK_HABIT
                GoalViewFilter.PENDING -> !done
                GoalViewFilter.DONE -> done
            }
            val matchesQuery = q.isEmpty() ||
                goal.title.contains(q, ignoreCase = true) ||
                goal.remark.contains(q, ignoreCase = true) ||
                goal.resolvedGoalConfig().customLabel.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }.sortedWith(compareBy<WorkspaceTask> { it.isCompleted || it.status == TaskStatus.DONE }.thenByDescending { it.id })
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "Search goals, habits, books...",
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    color = theme.textMuted,
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(theme.innerCornerRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = theme.accent,
                unfocusedBorderColor = theme.chipBorder,
                focusedTextColor = theme.textPrimary,
                unfocusedTextColor = theme.textPrimary,
                focusedContainerColor = theme.surfaceElevated,
                unfocusedContainerColor = theme.surfaceElevated,
                cursorColor = theme.accent,
            ),
            modifier = Modifier.fillMaxWidth().testTag("goals_search_input"),
        )

        // Summary Strip: ONLY Pending | Done | Progress % (NO Waiting!)
        Row(
            modifier = Modifier.fillMaxWidth().testTag("goals_summary_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GoalSummaryCard(
                label = "Pending",
                value = totalPending.toString(),
                bg = theme.pendingSurface,
                border = theme.pendingBorder,
                accentColor = PendingRedAccent,
                selected = activeFilter == GoalViewFilter.PENDING,
                onClick = {
                    activeFilter = if (activeFilter == GoalViewFilter.PENDING) GoalViewFilter.ALL else GoalViewFilter.PENDING
                },
                modifier = Modifier.weight(1f),
            )
            GoalSummaryCard(
                label = "Done",
                value = totalDone.toString(),
                bg = theme.completedSurface,
                border = theme.completedBorder,
                accentColor = TaskGreenAccent,
                selected = activeFilter == GoalViewFilter.DONE,
                onClick = {
                    activeFilter = if (activeFilter == GoalViewFilter.DONE) GoalViewFilter.ALL else GoalViewFilter.DONE
                },
                modifier = Modifier.weight(1f),
            )
            GoalSummaryCard(
                label = "Progress",
                value = "$overallProgress%",
                bg = theme.cardFill,
                border = theme.accent.copy(alpha = 0.45f),
                accentColor = theme.accent,
                selected = false,
                onClick = { activeFilter = GoalViewFilter.ALL },
                modifier = Modifier.weight(1f),
            )
        }

        // Filter pills + quick Presets chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GoalViewFilter.entries.forEach { f ->
                val active = activeFilter == f
                val shape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(shape)
                        .background(if (active) theme.accent else theme.chipBg)
                        .border(1.dp, if (active) theme.accent else theme.chipBorder, shape)
                        .clickable { activeFilter = f }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = f.label,
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (active) theme.onAccent else theme.textPrimary,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(theme.accent.copy(alpha = 0.14f))
                    .border(1.dp, theme.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .clickable(onClick = onOpenPresets)
                    .testTag("goals_presets_button")
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = theme.accent, modifier = Modifier.size(14.dp))
                    Text("Presets", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = theme.accent)
                }
            }
        }

        // Goal Cards List
        if (filteredGoals.isEmpty()) {
            val emptyShape = RoundedCornerShape(theme.cardCornerRadius)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(emptyShape)
                    .background(theme.workspaceContainerBg)
                    .border(theme.borderWidth, theme.workspaceContainerBorder, emptyShape),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (goals.isEmpty()) "No goals yet. Tap + or Presets to start!" else "No goals match this filter.",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        color = theme.textSecondary,
                    )
                    if (goals.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(theme.accent)
                                .clickable(onClick = onOpenPresets)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text("Browse Presets", fontFamily = fontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = theme.onAccent)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("goals_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 76.dp),
            ) {
                items(filteredGoals, key = { it.id }) { goal ->
                    GoalTrackingCard(
                        task = goal,
                        onToggleComplete = { onToggleGoalComplete(goal.id) },
                        onToggleChecklistItem = { item -> onToggleChecklistItem(goal.id, item) },
                        onAdjustQuantity = { delta -> onAdjustQuantity(goal.id, delta) },
                        onOpenQuantityDialog = { onOpenQuantityDialog(goal) },
                        onOpenLogDistance = { onOpenLogDistance(goal) },
                        onOpenSosDialog = { onOpenSosDialog(goal) },
                        onToggleCleanToday = { onToggleCleanToday(goal.id) },
                        onOpenDetail = { onOpenDetail(goal) },
                        onEdit = { onEditGoal(goal) },
                        onAddRemark = { onAddRemark(goal) },
                        timerState = goalTimers[goal.id],
                        onStartPauseTimer = { onStartPauseTimer(goal.id) },
                        onResetTimer = { onResetTimer(goal.id) },
                        onCompleteFromTimer = { onCompleteFromTimer(goal.id) },
                        audioState = goalAudioState,
                        onAddAudio = { onAddAudioForGoal(goal.id) },
                        onToggleAudioPlayPause = { onToggleAudioPlayPause(goal.id) },
                        onPrevAudioTrack = { onPrevAudioTrack(goal.id) },
                        onNextAudioTrack = { onNextAudioTrack(goal.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalSummaryCard(
    label: String,
    value: String,
    bg: Color,
    border: Color,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bg)
            .border(if (selected) 1.6.dp else 1.dp, if (selected) theme.accent else border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.textPrimary,
            maxLines = 1,
        )
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun GoalTrackingCard(
    task: WorkspaceTask,
    onToggleComplete: () -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onAdjustQuantity: (Float) -> Unit,
    onOpenQuantityDialog: () -> Unit,
    onOpenLogDistance: () -> Unit,
    onOpenSosDialog: () -> Unit,
    onToggleCleanToday: () -> Unit,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onAddRemark: () -> Unit,
    timerState: GoalTimerState? = null,
    onStartPauseTimer: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    onCompleteFromTimer: () -> Unit = {},
    audioState: GoalAudioPlaybackState = GoalAudioPlaybackState(),
    onAddAudio: () -> Unit = {},
    onToggleAudioPlayPause: () -> Unit = {},
    onPrevAudioTrack: () -> Unit = {},
    onNextAudioTrack: () -> Unit = {},
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val haptics = LocalHapticFeedback.current

    val cfg = remember(task.goalConfigJson, task.isCompleted) { task.resolvedGoalConfig() }
    val done = task.isCompleted || task.status == TaskStatus.DONE
    val pct = cfg.progressPercent(fallbackDone = done)
    val animatedPct by animateFloatAsState(
        targetValue = (pct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "goal_progress",
    )
    val lastRemark = remember(task.remark, task.remarkHistory) { task.latestRemarkText() }
    val last14Days = remember { lastNDaysKeys(14) }
    val todayKey = remember { currentDateKey() }

    val cardShape = RoundedCornerShape(theme.cardCornerRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(theme.workspaceContainerBg)
            .border(
                width = theme.borderWidth,
                color = if (done) theme.accent.copy(alpha = 0.55f) else theme.workspaceContainerBorder,
                shape = cardShape,
            )
            .combinedClickable(
                onClick = onOpenDetail,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("goal_card_${task.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Header row: Title + streak + STRICTLY Pending / Done badge (NO Waiting!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Checkbox only for Simple Habit (others auto-complete via their tracking controls)
            if (cfg.mode == GoalTrackingMode.SIMPLE_HABIT) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clickable(onClick = onToggleComplete)
                        .semantics { contentDescription = "Toggle ${task.title}" }
                        .testTag("goal_checkbox_${task.id}"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (done) theme.accent else Color.Transparent)
                            .border(
                                width = 1.6.dp,
                                color = if (done) theme.accent else TaskCheckboxBorder,
                                shape = RoundedCornerShape(6.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = theme.onAccent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "${cfg.mode.label} \u2022 ${task.recurrence.label}" +
                        if (cfg.streakDays > 0) " \u2022 ${cfg.streakDays}d streak" else "",
                    fontFamily = fontFamily,
                    fontSize = 10.sp,
                    color = if (cfg.streakDays > 0) theme.accent else theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = task.title,
                    fontFamily = fontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (done) theme.textMuted else theme.textPrimary,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Strict Pending / Done badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (done) theme.completedBadgeBg else theme.pendingBadgeBg)
                    .border(1.dp, if (done) theme.completedBadgeBorder else theme.pendingBadgeBorder, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (done) "Done" else "Pending",
                    fontFamily = fontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (done) theme.completedText else theme.pendingText,
                    maxLines = 1,
                )
            }
        }

        // Per-goal Progress Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.dockTileBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedPct)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (done) TaskGreenAccent else theme.accent),
                )
            }
            Text(
                text = "$pct%",
                fontFamily = fontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (done) TaskGreenAccent else theme.accent,
                modifier = Modifier.width(34.dp),
            )
        }

        // Mode-Specific Interactive Controls
        when (cfg.mode) {
            GoalTrackingMode.CHECKLIST -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    cfg.checklistItems.forEach { step ->
                        val checked = step in cfg.checkedItems
                        val chipShape = RoundedCornerShape(10.dp)
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(chipShape)
                                .background(if (checked) theme.accent else theme.cardFill)
                                .border(
                                    width = 1.dp,
                                    color = if (checked) theme.accent else theme.cardBorder,
                                    shape = chipShape,
                                )
                                .clickable { onToggleChecklistItem(step) }
                                .testTag("goal_step_${task.id}_${step.lowercase()}")
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (checked) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = theme.onAccent, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = step,
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (checked) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (checked) theme.onAccent else theme.textPrimary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            GoalTrackingMode.QUANTITY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { onAdjustQuantity(-cfg.stepValue) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("\u2212", fontFamily = fontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
                    }

                    Text(
                        text = "${formatGoalNumber(cfg.currentValue)} / ${formatGoalNumber(cfg.targetValue)} ${cfg.unit}",
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (done) TaskGreenAccent else theme.textPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenQuantityDialog)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.accent)
                            .clickable { onAdjustQuantity(cfg.stepValue) }
                            .testTag("goal_qty_add_${task.id}")
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+${formatGoalNumber(cfg.stepValue)}",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.onAccent,
                        )
                    }
                }
            }

            GoalTrackingMode.DURATION_DISTANCE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = buildString {
                                if (cfg.targetDistanceKm > 0f || cfg.loggedDistanceKm > 0f) {
                                    append("${formatGoalNumber(cfg.loggedDistanceKm)}/${formatGoalNumber(cfg.targetDistanceKm)} km")
                                }
                                if ((cfg.targetDistanceKm > 0f || cfg.loggedDistanceKm > 0f) && (cfg.targetDurationMin > 0 || cfg.loggedDurationMin > 0)) {
                                    append("  \u2022  ")
                                }
                                if (cfg.targetDurationMin > 0 || cfg.loggedDurationMin > 0) {
                                    append("${cfg.loggedDurationMin}/${cfg.targetDurationMin} min")
                                }
                            },
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary,
                        )
                        val pace = cfg.formatPace()
                        if (pace != null) {
                            Text("Pace: $pace", fontFamily = fontFamily, fontSize = 10.sp, color = theme.accent)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.accent)
                            .clickable(onClick = onOpenLogDistance)
                            .testTag("goal_log_dist_btn_${task.id}")
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("+ Log", fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.onAccent)
                    }
                }
            }

            GoalTrackingMode.QUIT_HABIT -> {
                val saved = cfg.computeMoneySaved()
                val resisted = cfg.urgeHistory.count { it.resisted }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Clean: ${cfg.formatCleanDuration()}",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accent,
                        )
                        val metaText = buildList {
                            if (cfg.costPerDay > 0f) {
                                add("Saved ${cfg.currencySymbol}${String.format(Locale.US, "%.1f", saved)}")
                            }
                            if (resisted > 0) add("$resisted urges beat")
                        }.joinToString(" \u2022 ")
                        if (metaText.isNotEmpty()) {
                            Text(metaText, fontFamily = fontFamily, fontSize = 11.sp, color = theme.textSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.pendingBadgeBg.copy(alpha = 0.7f))
                                .border(1.dp, theme.pendingBadgeBorder, RoundedCornerShape(10.dp))
                                .clickable(onClick = onOpenSosDialog)
                                .testTag("goal_sos_btn_${task.id}")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("SOS / Urge", fontFamily = fontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = theme.pendingText)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (cfg.cleanCheckedToday) TaskGreenAccent else theme.cardFill)
                                .border(1.dp, if (cfg.cleanCheckedToday) TaskGreenAccent else theme.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .clickable(onClick = onToggleCleanToday)
                                .testTag("goal_clean_btn_${task.id}")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (cfg.cleanCheckedToday) "\u2713 Clean Today" else "Mark Clean",
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (cfg.cleanCheckedToday) theme.onAccent else theme.accent,
                            )
                        }
                    }
                }
            }

            GoalTrackingMode.SIMPLE_HABIT -> {
                if (cfg.customLabel.isNotBlank() || cfg.focusMinutesTarget > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.cardFill)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (cfg.customLabel.isNotBlank()) "${cfg.customLabelTitle}: ${cfg.customLabel}" else "Tap to add ${cfg.customLabelTitle.lowercase()}",
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (cfg.customLabel.isNotBlank()) theme.textPrimary else theme.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (cfg.focusMinutesTarget > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${cfg.focusMinutesTarget} min",
                                fontFamily = fontFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.accent,
                            )
                        }
                    }
                }
            }
        }

        val targetTimerSec = remember(cfg) { cfg.timerTargetSeconds() }
        val showFocusBox = remember(cfg) { cfg.hasFocusAudioPlayer() }
        if (showFocusBox) {
            GoalFocusCompactBox(
                taskId = task.id,
                config = cfg,
                targetSeconds = targetTimerSec,
                timerState = timerState,
                isGoalDone = done,
                isAudioPlayingHere = audioState.activeTaskId == task.id && audioState.isPlaying,
                onAddAudio = onAddAudio,
                onToggleAudioPlayPause = onToggleAudioPlayPause,
                onPrevTrack = onPrevAudioTrack,
                onNextTrack = onNextAudioTrack,
                onStartPauseTimer = onStartPauseTimer,
                onResetTimer = onResetTimer,
                onMarkDone = onCompleteFromTimer,
            )
        } else if (targetTimerSec > 0 || timerState != null) {
            GoalInlineTimerBar(
                taskId = task.id,
                targetSeconds = targetTimerSec,
                timerState = timerState,
                isGoalDone = done,
                onStartPause = onStartPauseTimer,
                onReset = onResetTimer,
                onMarkDone = onCompleteFromTimer,
            )
        }

        // Footer: 14-day consistency dots + quick remark icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                last14Days.forEach { dKey ->
                    val dPct = if (dKey == todayKey) pct else (cfg.historyMap[dKey] ?: 0)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    dPct >= 100 -> TaskGreenAccent
                                    dPct > 0 -> theme.accent.copy(alpha = 0.5f)
                                    else -> theme.dockTileBg
                                },
                            ),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAddRemark)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Icon(
                    imageVector = AppVectors.Message,
                    contentDescription = "Add note for ${task.title}",
                    tint = if (lastRemark.isNotEmpty()) theme.accent else theme.textMuted,
                    modifier = Modifier.size(14.dp),
                )
                if (lastRemark.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lastRemark,
                        fontFamily = fontFamily,
                        fontSize = 9.5.sp,
                        fontStyle = FontStyle.Normal,
                        color = theme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(110.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalInlineTimerBar(
    taskId: Int,
    targetSeconds: Int,
    timerState: GoalTimerState?,
    isGoalDone: Boolean,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onMarkDone: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val totalSec = (timerState?.totalSeconds?.takeIf { it > 0 } ?: targetSeconds).coerceAtLeast(1)
    val remainingSec = timerState?.remainingSeconds?.coerceIn(0, totalSec) ?: targetSeconds.coerceAtLeast(0)
    val isRunning = timerState?.isRunning == true
    val isFinished = timerState?.isFinished == true
    val isPaused = timerState != null && !isRunning && !isFinished
    val isStarted = timerState != null

    val leftFraction by animateFloatAsState(
        targetValue = (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "goal_timer_left",
    )

    val containerColor = when {
        isFinished -> theme.completedSurface
        isRunning -> theme.accent.copy(alpha = 0.14f)
        else -> theme.cardFill
    }
    val borderColor = when {
        isFinished -> TaskGreenAccent.copy(alpha = 0.7f)
        isRunning -> theme.accent.copy(alpha = 0.75f)
        else -> theme.cardBorder
    }
    val clockColor = when {
        isFinished -> TaskGreenAccent
        isRunning -> theme.accent
        isGoalDone -> theme.textMuted
        else -> theme.textPrimary
    }

    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag("goal_timer_bar_$taskId"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isFinished -> "Time's up"
                        isRunning -> "Left to complete"
                        isPaused -> "Paused"
                        else -> "Timer"
                    },
                    fontFamily = fontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFinished) TaskGreenAccent else if (isRunning) theme.accent else theme.textMuted,
                    maxLines = 1,
                )
                Text(
                    text = formatCountdownClock(remainingSec),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (isStarted) 20.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = clockColor,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    modifier = Modifier.testTag("goal_timer_clock_$taskId"),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isStarted) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.workspaceContainerBg)
                            .border(1.dp, theme.cardBorder, RoundedCornerShape(8.dp))
                            .clickable(onClick = onReset)
                            .semantics { contentDescription = "Reset timer" }
                            .testTag("goal_timer_reset_btn_$taskId")
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Reset",
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textSecondary,
                            maxLines = 1,
                        )
                    }
                }

                if (!isFinished) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isRunning) theme.workspaceContainerBg else theme.accent)
                            .border(
                                width = 1.dp,
                                color = theme.accent,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable(onClick = onStartPause)
                            .testTag("goal_timer_start_btn_$taskId")
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                isRunning -> "Pause"
                                isPaused -> "Resume"
                                else -> "Start"
                            },
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRunning) theme.accent else theme.onAccent,
                            maxLines = 1,
                        )
                    }
                }

                if (isStarted) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(TaskGreenAccent)
                            .clickable(onClick = onMarkDone)
                            .testTag("goal_timer_done_btn_$taskId")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isFinished) "Mark Done" else "Done",
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.onAccent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (isStarted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.dockTileBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(leftFraction)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isFinished) TaskGreenAccent else theme.accent),
                )
            }
        }
    }
}

@Composable
private fun GoalFocusCompactBox(
    taskId: Int,
    config: GoalConfig,
    targetSeconds: Int,
    timerState: GoalTimerState?,
    isGoalDone: Boolean,
    isAudioPlayingHere: Boolean,
    onAddAudio: () -> Unit,
    onToggleAudioPlayPause: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onStartPauseTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onMarkDone: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val playlist = config.audioPlaylist
    val hasTracks = playlist.isNotEmpty()
    val safeIdx = if (hasTracks) config.currentTrackIndex.coerceIn(0, playlist.size - 1) else 0
    val currentTrackTitle = if (hasTracks) playlist[safeIdx].title else "Tap + to add song / audio"

    val totalSec = (timerState?.totalSeconds?.takeIf { it > 0 } ?: targetSeconds).coerceAtLeast(1)
    val remainingSec = timerState?.remainingSeconds?.coerceIn(0, totalSec) ?: targetSeconds.coerceAtLeast(0)
    val isRunning = timerState?.isRunning == true
    val isFinished = timerState?.isFinished == true
    val isPaused = timerState != null && !isRunning && !isFinished
    val isStarted = timerState != null

    val leftFraction by animateFloatAsState(
        targetValue = (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "focus_timer_left",
    )

    val shape = RoundedCornerShape(10.dp)
    val borderColor = when {
        isFinished -> TaskGreenAccent.copy(alpha = 0.7f)
        isRunning || isAudioPlayingHere -> theme.accent.copy(alpha = 0.75f)
        else -> theme.cardBorder
    }
    val bgColor = when {
        isFinished -> theme.completedSurface
        isRunning || isAudioPlayingHere -> theme.accent.copy(alpha = 0.12f)
        else -> theme.cardFill
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("goal_focus_compact_box_$taskId"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Row 1: Compact Audio Player (track title + Add + Prev / Play-Pause / Next)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAddAudio)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (hasTracks) "${safeIdx + 1}/${playlist.size} \u2022 Audio" else "Focus Audio",
                    fontFamily = fontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isAudioPlayingHere) theme.accent else theme.textMuted,
                    maxLines = 1,
                )
                Text(
                    text = currentTrackTitle,
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasTracks) theme.textPrimary else theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.workspaceContainerBg)
                        .border(1.dp, theme.cardBorder, CircleShape)
                        .clickable(onClick = onAddAudio)
                        .semantics { contentDescription = "Add audio to list" }
                        .testTag("goal_focus_add_audio_$taskId"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = hasTracks, onClick = onPrevTrack)
                        .semantics { contentDescription = "Previous track" }
                        .testTag("goal_focus_prev_$taskId"),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaPrevIcon(
                        tint = if (hasTracks) theme.textPrimary else theme.textMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(17.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (hasTracks) theme.accent else theme.dockTileBg)
                        .border(1.dp, if (hasTracks) Color.Black.copy(alpha = 0.45f) else theme.cardBorder, CircleShape)
                        .clickable(onClick = { if (hasTracks) onToggleAudioPlayPause() else onAddAudio() })
                        .semantics { contentDescription = if (isAudioPlayingHere) "Pause audio" else "Play audio" }
                        .testTag("goal_focus_play_pause_$taskId"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isAudioPlayingHere) {
                        MediaPauseIcon(tint = theme.onAccent, modifier = Modifier.size(16.dp))
                    } else {
                        MediaPlayIcon(
                            tint = if (hasTracks) theme.onAccent else theme.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(enabled = hasTracks, onClick = onNextTrack)
                        .semantics { contentDescription = "Next track" }
                        .testTag("goal_focus_next_$taskId"),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaNextIcon(
                        tint = if (hasTracks) theme.textPrimary else theme.textMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Subtle divider between audio row & focus countdown row
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(theme.cardBorder.copy(alpha = 0.55f)),
        )

        // Row 2: Compact Focus Reverse Countdown Timer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Text(
                    text = formatCountdownClock(remainingSec),
                    style = TextStyle(
                        fontFamily = fontFamily,
                        fontSize = if (isStarted) 18.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isFinished -> TaskGreenAccent
                            isRunning -> theme.accent
                            isGoalDone -> theme.textMuted
                            else -> theme.textPrimary
                        },
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    modifier = Modifier.testTag("goal_timer_clock_$taskId"),
                )
                Text(
                    text = when {
                        isFinished -> "done!"
                        isRunning -> "left"
                        isPaused -> "paused"
                        else -> "focus"
                    },
                    fontFamily = fontFamily,
                    fontSize = 10.sp,
                    color = if (isFinished) TaskGreenAccent else if (isRunning) theme.accent else theme.textMuted,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isStarted) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(theme.workspaceContainerBg)
                            .border(1.dp, theme.cardBorder, RoundedCornerShape(7.dp))
                            .clickable(onClick = onResetTimer)
                            .testTag("goal_timer_reset_btn_$taskId")
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Reset", fontFamily = fontFamily, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = theme.textSecondary)
                    }
                }
                if (!isFinished && targetSeconds > 0) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (isRunning) theme.workspaceContainerBg else theme.accent)
                            .border(1.dp, theme.accent, RoundedCornerShape(7.dp))
                            .clickable(onClick = onStartPauseTimer)
                            .testTag("goal_timer_start_btn_$taskId")
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                isRunning -> "Pause"
                                isPaused -> "Resume"
                                else -> "Start Focus"
                            },
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRunning) theme.accent else theme.onAccent,
                            maxLines = 1,
                        )
                    }
                }
                if (isStarted) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(7.dp))
                            .background(TaskGreenAccent)
                            .clickable(onClick = onMarkDone)
                            .testTag("goal_timer_done_btn_$taskId")
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isFinished) "Mark Done" else "Done",
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.onAccent,
                        )
                    }
                }
            }
        }

        if (isStarted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.dockTileBg),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(leftFraction)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isFinished) TaskGreenAccent else theme.accent),
                )
            }
        }
    }
}

