package com.example.ui.home

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.data.media.resolveAudioDisplayName
import java.io.File
import java.io.OutputStream
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.reports.WorkspaceReportManager
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.PendingRedAccent
import com.example.ui.theme.TaskCheckboxBorder
import com.example.ui.theme.TaskGreenAccent
import com.example.ui.theme.WaitingYellow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private enum class WorkspaceModalSheet {
    CALENDAR,
    REPORTS,
    SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    state: LauncherUiState,
    onSelectFilter: (WorkspaceFilter) -> Unit = {},
    onSelectStarredFilter: () -> Unit = {},
    onSelectStatusFilter: (TaskStatus?) -> Unit = {},
    onSelectSortOption: (TaskSortOption) -> Unit = {},
    onCycleDueFilter: () -> Unit = {},
    onShiftMonth: (Int) -> Unit = {},
    onToggleSearch: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onToggleTaskCompletion: (Int) -> Unit = {},
    onToggleTaskStatus: (Int) -> Unit = {},
    onToggleTaskStar: (Int) -> Unit = {},
    onDeleteTask: (Int) -> Unit = {},
    onDeleteWorkTaskWithPassword: (Int, String) -> Boolean = { _, _ -> false },
    onSetupPasswordAndDeleteWorkTask: (Int, String) -> Boolean = { _, _ -> false },
    onSetOrResetDeletePassword: (String, String) -> PasswordUpdateResult = { _, _ -> PasswordUpdateResult.SUCCESS },
    onClearOldDataWithPassword: (String) -> OldDataCleanupResult = { OldDataCleanupResult.WrongPassword },
    onSetupPasswordAndClearOldData: (String) -> OldDataCleanupResult = { OldDataCleanupResult.EmptyPassword },
    onAddTask: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateTask: (WorkspaceTask) -> Unit = {},
    onAddTaskRemark: (Int, String) -> Unit = { _, _ -> },
    onAddGoal: (
        title: String,
        goalType: GoalType,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int?,
        remark: String,
        config: GoalConfig,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateGoal: (
        taskId: Int,
        title: String,
        goalType: GoalType,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int?,
        remark: String,
        config: GoalConfig,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleGoalChecklistItem: (Int, String) -> Unit = { _, _ -> },
    onAdjustGoalQuantity: (Int, Float) -> Unit = { _, _ -> },
    onSetGoalQuantity: (Int, Float) -> Unit = { _, _ -> },
    onLogGoalDistanceTime: (Int, Float, Int, String) -> Unit = { _, _, _, _ -> },
    onToggleGoalCleanToday: (Int) -> Unit = {},
    onLogGoalUrge: (Int, String, Int, Boolean, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateGoalCustomLabel: (Int, String) -> Unit = { _, _ -> },
    goalTimers: Map<Int, GoalTimerState> = emptyMap(),
    onStartPauseGoalTimer: (Int) -> Unit = {},
    onResetGoalTimer: (Int) -> Unit = {},
    onCompleteGoalFromTimer: (Int) -> Unit = {},
    goalAudioState: GoalAudioPlaybackState = GoalAudioPlaybackState(),
    onAddGoalAudioTracks: (Int, List<GoalAudioTrack>) -> Unit = { _, _ -> },
    onToggleGoalAudioPlayPause: (Int) -> Unit = {},
    onPrevGoalAudioTrack: (Int) -> Unit = {},
    onNextGoalAudioTrack: (Int) -> Unit = {},
    onClearGoalAudioError: () -> Unit = {},
    onAddQuickListItem: (String) -> Unit = {},
    onToggleQuickListItem: (Int) -> Unit = {},
    onDeleteQuickListItem: (Int) -> Unit = {},
    onImportTasks: (List<com.example.data.reports.ImportedTaskRow>) -> Unit = {},
    onAddBossOption: (String) -> Unit = {},
    onRemoveBossOption: (String) -> Unit = {},
    onAddAreaOption: (String) -> Unit = {},
    onRemoveAreaOption: (String) -> Unit = {},
    onAddExpense: (title: String, amount: Double, category: String, dateMillis: Long, isImportant: Boolean) -> Unit = { _, _, _, _, _ -> },
    onUpdateExpense: (id: Int, title: String, amount: Double, category: String, dateMillis: Long, isImportant: Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteExpense: (Int) -> Unit = {},
    onToggleExpenseImportance: (Int) -> Unit = {},
    onSelectExpenseCategoryFilter: (String?) -> Unit = {},
    onSelectExpenseImportanceFilter: (ExpenseImportanceFilter) -> Unit = {},
    onSelectExpenseDateFilter: (Long?) -> Unit = {},
    onSelectExpenseSortOption: (ExpenseSortOption) -> Unit = {},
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onMarkTabReviewed: () -> Unit = {},
    onToggle24HourClock: (Boolean) -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onExportMasterBackupJson: suspend () -> String = { "" },
    onRestoreMasterBackupJson: suspend (String) -> Result<Pair<Int, Int>> = { Result.failure(IllegalStateException("Unavailable")) },
    onOpenLauncherSettings: () -> Unit = {},
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogInitialCategory by remember { mutableStateOf(TaskCategory.WORK) }
    var editingTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var remarkInputTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var remarkHistoryTaskId by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var activeModalSheet by remember { mutableStateOf<WorkspaceModalSheet?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var quickListDraft by remember { mutableStateOf("") }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntry?>(null) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    androidx.compose.runtime.LaunchedEffect(state.selectedFilter) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    var showGoalPresetPicker by remember { mutableStateOf(false) }
    var selectedGoalPreset by remember { mutableStateOf<GoalPresetTemplate?>(null) }
    var creatingCustomGoalMode by remember { mutableStateOf<GoalTrackingMode?>(null) }
    var editingGoalTask by remember { mutableStateOf<WorkspaceTask?>(null) }
    var goalQuantityTaskId by remember { mutableStateOf<Int?>(null) }
    var goalDistanceTaskId by remember { mutableStateOf<Int?>(null) }
    var goalSosTaskId by remember { mutableStateOf<Int?>(null) }
    var goalDetailTaskId by remember { mutableStateOf<Int?>(null) }
    var pendingAudioTargetTaskId by remember { mutableStateOf<Int?>(null) }

    val focusCardAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        val targetId = pendingAudioTargetTaskId
        pendingAudioTargetTaskId = null
        if (targetId != null && uris.isNotEmpty()) {
            scope.launch {
                val tracks = withContext(Dispatchers.IO) {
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
                onAddGoalAudioTracks(targetId, tracks)
                snackbarHostState.showSnackbar("Added ${tracks.size} audio file(s)")
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(goalAudioState.errorMessage) {
        val err = goalAudioState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            onClearGoalAudioError()
        }
    }

    val isListTab = state.selectedFilter == WorkspaceFilter.LIST
    val isGoalsTab = state.selectedFilter == WorkspaceFilter.GOALS
    val isExpenseTab = state.selectedFilter == WorkspaceFilter.EXPENSE
    val allGoalTasks = remember(state.tasks) {
        state.tasks.filter { it.category == TaskCategory.GOALS }
    }

    val bgBrush = remember(theme.screenBgTop, theme.screenBgBottom) {
        Brush.verticalGradient(colors = listOf(theme.screenBgTop, theme.screenBgBottom))
    }

    val activeTabReviewDue = when (state.selectedFilter) {
        WorkspaceFilter.WORK -> state.isWorkReviewDue
        WorkspaceFilter.PERSONAL -> state.isPersonalReviewDue
        WorkspaceFilter.GOALS -> state.isGoalsReviewDue
        WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> false
    }

    val pulseFill by if (activeTabReviewDue) {
        val pulseTransition = rememberInfiniteTransition(label = "review_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(560, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "review_pulse_fill",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val monthTasks = remember(state.tasks, state.selectedMonthKey) {
        state.tasks.filter { it.monthKey.isBlank() || it.monthKey == state.selectedMonthKey }
    }

    val visibleTasks = remember(
        monthTasks,
        state.selectedFilter,
        state.isStarredFilterSelected,
        state.selectedStatusFilter,
        state.selectedDueFilter,
        state.selectedSortOption,
        state.searchQuery,
    ) {
        val filtered = monthTasks.filter { task ->
            val matchesTab = when (state.selectedFilter) {
                WorkspaceFilter.WORK -> task.category == TaskCategory.WORK
                WorkspaceFilter.PERSONAL -> task.category == TaskCategory.PERSONAL
                WorkspaceFilter.GOALS -> task.category == TaskCategory.GOALS
                WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> false
            }
            val matchesStatus = if (state.isStarredFilterSelected) {
                task.isStarred
            } else {
                when (state.selectedStatusFilter) {
                    null -> true
                    TaskStatus.DONE -> task.isCompleted || task.status == TaskStatus.DONE
                    TaskStatus.PENDING -> !task.isCompleted && task.status == TaskStatus.PENDING
                    TaskStatus.WAITING -> !task.isCompleted && task.status == TaskStatus.WAITING
                }
            }
            val matchesDue = when (state.selectedDueFilter) {
                DueFilter.ALL_DATES -> true
                DueFilter.TODAY -> task.dueLabel.contains("Today", ignoreCase = true)
                DueFilter.TOMORROW -> task.dueLabel.contains("Tomorrow", ignoreCase = true)
                DueFilter.THIS_WEEK -> task.dueLabel.contains("Today", ignoreCase = true) ||
                    task.dueLabel.contains("Tomorrow", ignoreCase = true) ||
                    task.dueLabel.contains("Week", ignoreCase = true)
            }
            val q = state.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                task.title.contains(q, ignoreCase = true) ||
                task.bossName.contains(q, ignoreCase = true) ||
                task.areaName.contains(q, ignoreCase = true) ||
                task.remark.contains(q, ignoreCase = true) ||
                task.dueLabel.contains(q, ignoreCase = true)
            matchesTab && matchesStatus && matchesDue && matchesQuery
        }

        when (state.selectedSortOption) {
            TaskSortOption.NEWEST -> filtered.sortedWith(
                compareBy<WorkspaceTask> { it.isCompleted }.thenByDescending { it.id },
            )
            TaskSortOption.STATUS -> filtered.sortedWith(
                compareBy<WorkspaceTask> { it.isCompleted }.thenBy { it.status.ordinal },
            )
            TaskSortOption.TITLE_AZ -> filtered.sortedWith(
                compareBy<WorkspaceTask> { it.isCompleted }.thenBy { it.title.lowercase() },
            )
            TaskSortOption.DUE -> filtered.sortedWith(
                compareBy<WorkspaceTask> { it.isCompleted }.thenBy { it.dueDateMillis ?: Long.MAX_VALUE },
            )
        }
    }

    val tabMonthTasks = remember(monthTasks, state.selectedFilter) {
        monthTasks.filter { task ->
            when (state.selectedFilter) {
                WorkspaceFilter.WORK -> task.category == TaskCategory.WORK
                WorkspaceFilter.PERSONAL -> task.category == TaskCategory.PERSONAL
                WorkspaceFilter.GOALS -> task.category == TaskCategory.GOALS
                WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> false
            }
        }
    }

    val starredMonthCount = tabMonthTasks.count { it.isStarred }
    val pendingMonthCount = tabMonthTasks.count { !it.isCompleted && it.status == TaskStatus.PENDING }
    val waitingMonthCount = tabMonthTasks.count { !it.isCompleted && it.status == TaskStatus.WAITING }
    val doneMonthCount = tabMonthTasks.count { it.isCompleted || it.status == TaskStatus.DONE }
    val allMonthCount = pendingMonthCount + waitingMonthCount + doneMonthCount

    val workMonthTasks = remember(monthTasks) {
        monthTasks.filter { it.category == TaskCategory.WORK }
    }
    val workCompletionPercent = remember(workMonthTasks) {
        if (workMonthTasks.isEmpty()) {
            0
        } else {
            val doneWork = workMonthTasks.count { it.isCompleted || it.status == TaskStatus.DONE }
            ((doneWork * 100f) / workMonthTasks.size).roundToInt().coerceIn(0, 100)
        }
    }

    // File pickers for Reports Import/Export
    val importExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            WorkspaceReportManager.parseTasksFromExcelOrCsv(stream, uri.lastPathSegment)
                        }.orEmpty()
                    }
                }
                res.onSuccess { rows ->
                    onImportTasks(rows)
                    snackbarHostState.showSnackbar("Imported ${rows.size} task(s)")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Import failed")
                }
            }
        }
    }

    val exportExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            WorkspaceReportManager.writeExcelWorkbook(
                                tasks = visibleTasks,
                                pendingCount = pendingMonthCount,
                                waitingCount = waitingMonthCount,
                                doneCount = doneMonthCount,
                                workCount = state.workCount,
                                homeCount = state.homeCount,
                                focusCount = state.focusCount,
                                output = out,
                                reportScopeLabel = "${state.selectedFilter.label} (${formatMonthDisplay(state.selectedMonthKey)})",
                            )
                        }
                    }
                }
                snackbarHostState.showSnackbar(
                    if (res.isSuccess) "Excel report saved" else "Failed to export Excel",
                )
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            WorkspaceReportManager.writePdfReport(
                                tasks = visibleTasks,
                                pendingCount = pendingMonthCount,
                                waitingCount = waitingMonthCount,
                                doneCount = doneMonthCount,
                                workCount = state.workCount,
                                homeCount = state.homeCount,
                                focusCount = state.focusCount,
                                output = out,
                                reportScopeLabel = "${state.selectedFilter.label} (${formatMonthDisplay(state.selectedMonthKey)})",
                            )
                        }
                    }
                }
                snackbarHostState.showSnackbar(
                    if (res.isSuccess) "PDF report saved" else "Failed to export PDF",
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("workspace_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                // Header: Logo + "Workspace" + Small Review Tick Mark ONLY (no search or + here)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WorkspaceLayersIcon(
                        tint = theme.accent,
                        modifier = Modifier.semantics {
                            contentDescription = context.getString(R.string.cd_workspace_logo)
                        },
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.workspace_title),
                        fontFamily = fontFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isListTab && !isExpenseTab) {
                        // Small Review Tick Button at top-right corner
                        val reviewBg = if (activeTabReviewDue) {
                            lerp(theme.surfaceElevated, theme.accent, pulseFill)
                        } else {
                            theme.surfaceElevated
                        }
                        val reviewIconTint = if (activeTabReviewDue) {
                            lerp(theme.accent, theme.onAccent, pulseFill)
                        } else {
                            theme.accent
                        }
                        val reviewTextTint = if (activeTabReviewDue) {
                            lerp(theme.textPrimary, theme.onAccent, pulseFill)
                        } else {
                            theme.textPrimary
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(reviewBg)
                                .border(
                                    width = 1.dp,
                                    color = if (activeTabReviewDue) theme.accent else theme.surfaceBorder,
                                    shape = RoundedCornerShape(50),
                                )
                                .clickable {
                                    onMarkTabReviewed()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Reviewed ${state.selectedFilter.label} tasks")
                                    }
                                }
                                .testTag("workspace_review_tick_button")
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Mark daily review complete",
                                    tint = reviewIconTint,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Review",
                                    fontFamily = fontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = reviewTextTint,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Filter Tabs Row: Work | Personal | [Goals Icon] | [List Icon] | [Expense Wallet Icon]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WorkspaceTabChip(
                        label = "${stringResource(R.string.filter_work)}- $workCompletionPercent%",
                        selected = state.selectedFilter == WorkspaceFilter.WORK,
                        isDueDot = state.isWorkReviewDue,
                        testTag = "ws_tab_work",
                        onClick = { onSelectFilter(WorkspaceFilter.WORK) },
                        modifier = Modifier.weight(1.22f),
                        leadingIcon = { tint -> SmallBriefcaseIcon(sizeDp = 14.dp, tint = tint) },
                    )
                    WorkspaceTabChip(
                        label = stringResource(R.string.filter_personal),
                        selected = state.selectedFilter == WorkspaceFilter.PERSONAL,
                        isDueDot = state.isPersonalReviewDue,
                        testTag = "ws_tab_personal",
                        onClick = { onSelectFilter(WorkspaceFilter.PERSONAL) },
                        modifier = Modifier.weight(0.95f),
                        leadingIcon = { tint -> SmallHomeIcon(sizeDp = 14.dp, tint = tint) },
                    )
                    // Small Goal icon-only tab aligned with Work and Personal (no word)
                    val goalSelected = state.selectedFilter == WorkspaceFilter.GOALS
                    val goalShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .padding(vertical = 4.dp)
                            .clip(goalShape)
                            .background(if (goalSelected) theme.accent else theme.chipBg)
                            .border(
                                width = 1.dp,
                                color = if (goalSelected) theme.accent else if (state.isGoalsReviewDue) theme.accent else theme.chipBorder,
                                shape = goalShape,
                            )
                            .clickable { onSelectFilter(WorkspaceFilter.GOALS) }
                            .semantics { contentDescription = "Goals" }
                            .testTag("ws_tab_goals"),
                        contentAlignment = Alignment.Center,
                    ) {
                        GoalsTargetTileIcon(
                            tint = if (goalSelected) theme.onAccent else theme.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    // Simple quick List icon-only tab (no reports, no backup, no review)
                    val listShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .padding(vertical = 4.dp)
                            .clip(listShape)
                            .background(if (isListTab) theme.accent else theme.chipBg)
                            .border(
                                width = 1.dp,
                                color = if (isListTab) theme.accent else theme.chipBorder,
                                shape = listShape,
                            )
                            .clickable { onSelectFilter(WorkspaceFilter.LIST) }
                            .semantics { contentDescription = "List" }
                            .testTag("ws_tab_list"),
                        contentAlignment = Alignment.Center,
                    ) {
                        QuickListTabIcon(
                            tint = if (isListTab) theme.onAccent else theme.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    // Monthly Expense corner icon-only tab (subtle muted red)
                    val expenseShape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .padding(vertical = 4.dp)
                            .clip(expenseShape)
                            .background(if (isExpenseTab) theme.expenseAccent else theme.expenseSurface)
                            .border(
                                width = 1.dp,
                                color = if (isExpenseTab) theme.expenseAccent else theme.expenseBorder,
                                shape = expenseShape,
                            )
                            .clickable { onSelectFilter(WorkspaceFilter.EXPENSE) }
                            .semantics { contentDescription = "Expense" }
                            .testTag("ws_tab_expense"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppVectors.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (isExpenseTab) theme.onExpenseAccent else theme.expenseAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (isListTab) {
                    val submitQuickItem = {
                        val trimmed = quickListDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddQuickListItem(trimmed)
                            quickListDraft = ""
                        }
                    }

                    // Active typing bar + plus button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ws_quick_list_input_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = quickListDraft,
                            onValueChange = { quickListDraft = it },
                            placeholder = {
                                Text(
                                    text = "Add item (e.g. Milk, Bread)...",
                                    fontFamily = fontFamily,
                                    fontSize = 13.5.sp,
                                    color = theme.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitQuickItem() }),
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
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ws_quick_list_input"),
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(theme.accent)
                                .border(1.5.dp, Color.Black.copy(alpha = 0.55f), CircleShape)
                                .clickable { submitQuickItem() }
                                .semantics { contentDescription = "Add list item" }
                                .testTag("ws_quick_list_add_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = theme.onAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val quickListShape = RoundedCornerShape(theme.cardCornerRadius)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(quickListShape)
                            .background(theme.workspaceContainerBg)
                            .border(theme.borderWidth, theme.workspaceContainerBorder, quickListShape),
                    ) {
                        if (state.quickListItems.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Type an item above and tap + to add.",
                                    fontFamily = fontFamily,
                                    fontSize = 13.5.sp,
                                    color = theme.textSecondary,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("ws_quick_list"),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(state.quickListItems, key = { it.id }) { item ->
                                    QuickListRow(
                                        item = item,
                                        onToggle = { onToggleQuickListItem(item.id) },
                                        onDelete = { onDeleteQuickListItem(item.id) },
                                    )
                                    HorizontalDivider(color = theme.rowDivider, thickness = 1.dp)
                                }
                            }
                        }
                    }
                } else if (isGoalsTab) {
                    GoalsTabContent(
                        goals = allGoalTasks,
                        searchQuery = state.searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onOpenPresets = { showGoalPresetPicker = true },
                        onToggleGoalComplete = onToggleTaskCompletion,
                        onToggleChecklistItem = onToggleGoalChecklistItem,
                        onAdjustQuantity = onAdjustGoalQuantity,
                        onOpenQuantityDialog = { task -> goalQuantityTaskId = task.id },
                        onOpenLogDistance = { task -> goalDistanceTaskId = task.id },
                        onOpenSosDialog = { task -> goalSosTaskId = task.id },
                        onToggleCleanToday = onToggleGoalCleanToday,
                        onOpenDetail = { task -> goalDetailTaskId = task.id },
                        onEditGoal = { task -> editingGoalTask = task },
                        onAddRemark = { task -> remarkInputTask = task },
                        goalTimers = goalTimers,
                        onStartPauseTimer = onStartPauseGoalTimer,
                        onResetTimer = onResetGoalTimer,
                        onCompleteFromTimer = onCompleteGoalFromTimer,
                        goalAudioState = goalAudioState,
                        onAddAudioForGoal = { targetId ->
                            pendingAudioTargetTaskId = targetId
                            focusCardAudioLauncher.launch(arrayOf("audio/*"))
                        },
                        onToggleAudioPlayPause = onToggleGoalAudioPlayPause,
                        onPrevAudioTrack = onPrevGoalAudioTrack,
                        onNextAudioTrack = onNextGoalAudioTrack,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else if (isExpenseTab) {
                    ExpenseTabContent(
                        state = state,
                        onShiftMonth = onShiftMonth,
                        onSelectCategoryFilter = onSelectExpenseCategoryFilter,
                        onSelectImportanceFilter = onSelectExpenseImportanceFilter,
                        onSelectDateFilter = onSelectExpenseDateFilter,
                        onSelectSortOption = onSelectExpenseSortOption,
                        onToggleImportance = onToggleExpenseImportance,
                        onEditExpense = { entry -> editingExpense = entry },
                        onOpenAddExpense = { showAddExpenseDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {

                // Whole Search Bar right after tabs
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_tasks_hint),
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            color = theme.textMuted,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = theme.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = theme.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                    ),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_search_input"),
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Monthly Switcher + Due + Sort + Status Summary Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(theme.surfaceElevated)
                            .border(1.dp, theme.surfaceBorder, RoundedCornerShape(50)),
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.testTag("ws_prev_month"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = theme.textPrimary,
                            )
                        }
                        Text(
                            text = formatMonthDisplay(state.selectedMonthKey),
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accent,
                            modifier = Modifier.testTag("ws_current_month"),
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.testTag("ws_next_month"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = theme.textPrimary,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(theme.chipBg)
                                .border(1.dp, theme.chipBorder, RoundedCornerShape(50))
                                .clickable(onClick = onCycleDueFilter)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.selectedDueFilter.label,
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary,
                            )
                        }
                        Box {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(theme.chipBg)
                                    .border(1.dp, theme.chipBorder, RoundedCornerShape(50))
                                    .clickable { showSortMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Sort: ${state.selectedSortOption.label}",
                                    fontFamily = fontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.textPrimary,
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = theme.cardFill,
                            ) {
                                TaskSortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = opt.label,
                                                fontFamily = fontFamily,
                                                color = if (opt == state.selectedSortOption) theme.accent else theme.textPrimary,
                                            )
                                        },
                                        onClick = {
                                            onSelectSortOption(opt)
                                            showSortMenu = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Status Summary Cards (Starred | All | Pending | Waiting | Done)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    StatusMetricChip(
                        label = stringResource(R.string.filter_starred),
                        count = starredMonthCount,
                        bg = theme.waitingSurface,
                        border = if (starredMonthCount > 0) WaitingYellow.copy(alpha = 0.55f) else theme.chipBorder,
                        accentColor = WaitingYellow,
                        selected = state.isStarredFilterSelected,
                        showStarIcon = true,
                        onClick = onSelectStarredFilter,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ws_status_starred"),
                    )
                    StatusMetricChip(
                        label = stringResource(R.string.filter_all),
                        count = allMonthCount,
                        bg = theme.chipBg,
                        border = theme.chipBorder,
                        accentColor = theme.accent,
                        selected = !state.isStarredFilterSelected && state.selectedStatusFilter == null,
                        onClick = { onSelectStatusFilter(null) },
                        modifier = Modifier
                            .weight(0.92f)
                            .testTag("ws_status_all"),
                    )
                    StatusMetricChip(
                        label = stringResource(R.string.status_pending),
                        count = pendingMonthCount,
                        bg = theme.pendingSurface,
                        border = theme.pendingBorder,
                        accentColor = PendingRedAccent,
                        selected = !state.isStarredFilterSelected && state.selectedStatusFilter == TaskStatus.PENDING,
                        onClick = { onSelectStatusFilter(TaskStatus.PENDING) },
                        modifier = Modifier
                            .weight(1.06f)
                            .testTag("ws_status_pending"),
                    )
                    StatusMetricChip(
                        label = stringResource(R.string.status_waiting),
                        count = waitingMonthCount,
                        bg = theme.waitingSurface,
                        border = theme.waitingBorder,
                        accentColor = WaitingYellow,
                        selected = !state.isStarredFilterSelected && state.selectedStatusFilter == TaskStatus.WAITING,
                        onClick = { onSelectStatusFilter(TaskStatus.WAITING) },
                        modifier = Modifier
                            .weight(1.04f)
                            .testTag("ws_status_waiting"),
                    )
                    StatusMetricChip(
                        label = stringResource(R.string.status_completed),
                        count = doneMonthCount,
                        bg = theme.completedSurface,
                        border = theme.completedBorder,
                        accentColor = TaskGreenAccent,
                        selected = !state.isStarredFilterSelected && state.selectedStatusFilter == TaskStatus.DONE,
                        onClick = { onSelectStatusFilter(TaskStatus.DONE) },
                        modifier = Modifier
                            .weight(0.94f)
                            .testTag("ws_status_done"),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Full Task / Goal List (uses full remaining vertical height, NOT clipped to 3 rows)
                val listShape = RoundedCornerShape(theme.cardCornerRadius)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(listShape)
                        .background(theme.workspaceContainerBg)
                        .border(theme.borderWidth, theme.workspaceContainerBorder, listShape),
                ) {
                    if (visibleTasks.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.no_tasks_match),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = theme.textSecondary,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("workspace_task_list"),
                            contentPadding = PaddingValues(top = 2.dp, bottom = 72.dp),
                        ) {
                            items(visibleTasks, key = { it.id }) { task ->
                                Column(
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(160, easing = FastOutSlowInEasing),
                                        placementSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                        fadeOutSpec = tween(120, easing = FastOutSlowInEasing),
                                    ),
                                ) {
                                    WorkspaceTaskRow(
                                        task = task,
                                        onToggleComplete = { onToggleTaskCompletion(task.id) },
                                        onToggleStatus = { onToggleTaskStatus(task.id) },
                                        onToggleStar = { onToggleTaskStar(task.id) },
                                        onAddRemark = { remarkInputTask = task },
                                        onViewHistory = { remarkHistoryTaskId = task.id },
                                        onEdit = { editingTask = task },
                                    )
                                    HorizontalDivider(color = theme.rowDivider, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bottom Bar: Calendar | Reports | Settings (Goals dedicated tab is in top row)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_bottom_nav"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkspaceBottomTile(
                        label = stringResource(R.string.nav_calendar),
                        icon = { CalendarTileIcon(tint = theme.textPrimary) },
                        onClick = { activeModalSheet = WorkspaceModalSheet.CALENDAR },
                        modifier = Modifier.weight(1f),
                    )
                    WorkspaceBottomTile(
                        label = stringResource(R.string.nav_reports),
                        icon = { ReportsBarTileIcon(tint = theme.textPrimary) },
                        onClick = { activeModalSheet = WorkspaceModalSheet.REPORTS },
                        modifier = Modifier.weight(1f),
                    )
                    WorkspaceBottomTile(
                        label = stringResource(R.string.nav_settings),
                        icon = { SettingsGearTileIcon(tint = theme.textPrimary) },
                        onClick = { activeModalSheet = WorkspaceModalSheet.SETTINGS },
                        modifier = Modifier.weight(1f),
                    )
                }
                }

                if (!isListTab && isGoalsTab) {
                    // Bottom Bar on Goals tab: Calendar | Reports | Settings
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workspace_bottom_nav"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WorkspaceBottomTile(
                            label = stringResource(R.string.nav_calendar),
                            icon = { CalendarTileIcon(tint = theme.textPrimary) },
                            onClick = { activeModalSheet = WorkspaceModalSheet.CALENDAR },
                            modifier = Modifier.weight(1f),
                        )
                        WorkspaceBottomTile(
                            label = stringResource(R.string.nav_reports),
                            icon = { ReportsBarTileIcon(tint = theme.textPrimary) },
                            onClick = { activeModalSheet = WorkspaceModalSheet.REPORTS },
                            modifier = Modifier.weight(1f),
                        )
                        WorkspaceBottomTile(
                            label = stringResource(R.string.nav_settings),
                            icon = { SettingsGearTileIcon(tint = theme.textPrimary) },
                            onClick = { activeModalSheet = WorkspaceModalSheet.SETTINGS },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (isExpenseTab) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workspace_bottom_nav"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WorkspaceBottomTile(
                            label = stringResource(R.string.nav_settings),
                            icon = { SettingsGearTileIcon(tint = theme.expenseAccent) },
                            onClick = { activeModalSheet = WorkspaceModalSheet.SETTINGS },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Bottom-right + FloatingActionButton for Work / Personal / Goals / Expense tabs
            if (!isListTab) {
                FloatingActionButton(
                    onClick = {
                        when {
                            isExpenseTab -> showAddExpenseDialog = true
                            isGoalsTab -> showGoalPresetPicker = true
                            else -> {
                                addDialogInitialCategory = when (state.selectedFilter) {
                                    WorkspaceFilter.WORK -> TaskCategory.WORK
                                    WorkspaceFilter.PERSONAL -> TaskCategory.PERSONAL
                                    WorkspaceFilter.GOALS -> TaskCategory.GOALS
                                    WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> TaskCategory.PERSONAL
                                }
                                showAddDialog = true
                            }
                        }
                    },
                    containerColor = if (isExpenseTab) theme.expenseAccent else theme.accent,
                    contentColor = if (isExpenseTab) theme.onExpenseAccent else theme.onAccent,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 22.dp, bottom = 84.dp)
                        .border(1.5.dp, Color.Black.copy(alpha = 0.55f), CircleShape)
                        .testTag(if (isExpenseTab) "expense_fab_add" else "workspace_fab_add"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = if (isExpenseTab) "Add expense" else stringResource(R.string.cd_workspace_add),
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp, start = 16.dp, end = 16.dp),
            )
        }
    }

    if (showAddExpenseDialog || editingExpense != null) {
        val currentEditing = editingExpense
        ExpenseEditorDialog(
            existingExpense = currentEditing,
            categories = state.expenseCategories,
            onDismiss = {
                showAddExpenseDialog = false
                editingExpense = null
            },
            onSave = { title, amount, category, dateMillis, isImportant ->
                if (currentEditing == null) {
                    onAddExpense(title, amount, category, dateMillis, isImportant)
                } else {
                    onUpdateExpense(currentEditing.id, title, amount, category, dateMillis, isImportant)
                }
                showAddExpenseDialog = false
                editingExpense = null
            },
            onDelete = currentEditing?.let { entry ->
                {
                    onDeleteExpense(entry.id)
                    showAddExpenseDialog = false
                    editingExpense = null
                }
            },
        )
    }

    if (showAddDialog || editingTask != null) {
        TaskEditorDialog(
            initialCategory = editingTask?.category ?: addDialogInitialCategory,
            existingTask = editingTask,
            bossOptions = state.bossOptions,
            areaOptions = state.areaOptions,
            defaultMonthKey = state.selectedMonthKey,
            onDismiss = {
                showAddDialog = false
                editingTask = null
            },
            onSaveNew = { title, category, status, dueLabel, bossName, areaName, remark, recurrence, dow, goalType, monthKey, dueMillis ->
                onAddTask(
                    title,
                    category,
                    status,
                    dueLabel,
                    bossName,
                    areaName,
                    remark,
                    recurrence,
                    dow,
                    goalType,
                    monthKey,
                    dueMillis,
                )
                showAddDialog = false
            },
            onSaveEdit = { updated ->
                onUpdateTask(updated)
                editingTask = null
            },
            onDelete = editingTask?.let { target ->
                {
                    editingTask = null
                    if (target.category == TaskCategory.WORK) {
                        pendingDeleteTask = target
                    } else {
                        onDeleteTask(target.id)
                        scope.launch { snackbarHostState.showSnackbar("Task deleted") }
                    }
                }
            },
        )
    }

    remarkInputTask?.let { target ->
        AddRemarkDialog(
            taskTitle = target.title,
            onDismiss = { remarkInputTask = null },
            onSave = { text ->
                onAddTaskRemark(target.id, text)
                remarkInputTask = null
                scope.launch { snackbarHostState.showSnackbar("Remark saved") }
            },
        )
    }

    remarkHistoryTaskId?.let { targetId ->
        val latestTask = state.tasks.find { it.id == targetId }
        if (latestTask == null) {
            remarkHistoryTaskId = null
        } else {
            RemarkHistoryDialog(
                task = latestTask,
                use24HourClock = state.use24HourClock,
                onDismiss = { remarkHistoryTaskId = null },
                onAddRemarkClick = { remarkInputTask = latestTask },
            )
        }
    }

    if (activeModalSheet != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeModalSheet = null },
            sheetState = sheetState,
            containerColor = theme.workspaceContainerBg,
            contentColor = theme.textPrimary,
        ) {
            when (activeModalSheet) {
                WorkspaceModalSheet.CALENDAR -> WorkspaceCalendarSheet(
                    monthKey = state.selectedMonthKey,
                    tasks = monthTasks,
                    onShiftMonth = onShiftMonth,
                    onToggleComplete = onToggleTaskCompletion,
                )
                WorkspaceModalSheet.REPORTS -> WorkspaceReportsSheet(
                    pendingCount = pendingMonthCount,
                    waitingCount = waitingMonthCount,
                    doneCount = doneMonthCount,
                    onImport = {
                        importExcelLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "text/csv",
                                "text/comma-separated-values",
                                "*/*",
                            ),
                        )
                    },
                    onExportExcel = {
                        exportExcelLauncher.launch("md_home_tasks_${state.selectedMonthKey}.xlsx")
                    },
                    onShareExcel = {
                        val fileName = "md_home_tasks_${state.selectedMonthKey}.xlsx"
                        val scopeLabel = "${state.selectedFilter.label} (${formatMonthDisplay(state.selectedMonthKey)})"
                        scope.launch {
                            val res = shareGeneratedReport(
                                context = context,
                                fileName = fileName,
                                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                chooserTitle = "Share Excel Report",
                            ) { out ->
                                WorkspaceReportManager.writeExcelWorkbook(
                                    tasks = visibleTasks,
                                    pendingCount = pendingMonthCount,
                                    waitingCount = waitingMonthCount,
                                    doneCount = doneMonthCount,
                                    workCount = state.workCount,
                                    homeCount = state.homeCount,
                                    focusCount = state.focusCount,
                                    output = out,
                                    reportScopeLabel = scopeLabel,
                                )
                            }
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("Failed to share Excel report")
                            }
                        }
                    },
                    onExportPdf = {
                        exportPdfLauncher.launch("md_home_report_${state.selectedMonthKey}.pdf")
                    },
                    onSharePdf = {
                        val fileName = "md_home_report_${state.selectedMonthKey}.pdf"
                        val scopeLabel = "${state.selectedFilter.label} (${formatMonthDisplay(state.selectedMonthKey)})"
                        scope.launch {
                            val res = shareGeneratedReport(
                                context = context,
                                fileName = fileName,
                                mimeType = "application/pdf",
                                chooserTitle = "Share PDF Report",
                            ) { out ->
                                WorkspaceReportManager.writePdfReport(
                                    tasks = visibleTasks,
                                    pendingCount = pendingMonthCount,
                                    waitingCount = waitingMonthCount,
                                    doneCount = doneMonthCount,
                                    workCount = state.workCount,
                                    homeCount = state.homeCount,
                                    focusCount = state.focusCount,
                                    output = out,
                                    reportScopeLabel = scopeLabel,
                                )
                            }
                            if (res.isFailure) {
                                snackbarHostState.showSnackbar("Failed to share PDF report")
                            }
                        }
                    },
                )
                WorkspaceModalSheet.SETTINGS -> WorkspaceSettingsSheetContent(
                    state = state,
                    onAddNewTask = { cat ->
                        activeModalSheet = null
                        if (cat == TaskCategory.GOALS) {
                            showGoalPresetPicker = true
                        } else {
                            addDialogInitialCategory = cat
                            showAddDialog = true
                        }
                    },
                    onEditTask = { task ->
                        activeModalSheet = null
                        if (task.category == TaskCategory.GOALS) {
                            editingGoalTask = task
                        } else {
                            editingTask = task
                        }
                    },
                    onDeleteTask = onDeleteTask,
                    onDeleteWorkTaskWithPassword = onDeleteWorkTaskWithPassword,
                    onSetupPasswordAndDeleteWorkTask = onSetupPasswordAndDeleteWorkTask,
                    onSetOrResetDeletePassword = onSetOrResetDeletePassword,
                    onClearOldDataWithPassword = onClearOldDataWithPassword,
                    onSetupPasswordAndClearOldData = onSetupPasswordAndClearOldData,
                    onAddBoss = onAddBossOption,
                    onRemoveBoss = onRemoveBossOption,
                    onAddArea = onAddAreaOption,
                    onRemoveArea = onRemoveAreaOption,
                    onAddExpenseCategory = onAddExpenseCategory,
                    onRemoveExpenseCategory = onRemoveExpenseCategory,
                    onUpdateReviewSettings = onUpdateReviewSettings,
                    onToggle24HourClock = onToggle24HourClock,
                    onToggleHaptic = onToggleHaptic,
                    onExportMasterBackupJson = onExportMasterBackupJson,
                    onRestoreMasterBackupJson = onRestoreMasterBackupJson,
                    onOpenLauncherSettings = onOpenLauncherSettings,
                    onClose = { activeModalSheet = null },
                )
                null -> Unit
            }
        }
    }

    pendingDeleteTask?.let { target ->
        WorkTaskDeleteConfirmDialog(
            taskTitle = target.title,
            hasPasswordSet = state.hasWorkDeletePassword,
            onDismiss = { pendingDeleteTask = null },
            onVerifyAndDelete = { password ->
                val deleted = onDeleteWorkTaskWithPassword(target.id, password)
                if (deleted) {
                    pendingDeleteTask = null
                    scope.launch { snackbarHostState.showSnackbar("Task & status deleted") }
                }
                deleted
            },
            onSetupPasswordAndDelete = { newPassword ->
                val deleted = onSetupPasswordAndDeleteWorkTask(target.id, newPassword)
                if (deleted) {
                    pendingDeleteTask = null
                    scope.launch { snackbarHostState.showSnackbar("Password set & task deleted") }
                }
                deleted
            },
        )
    }

    if (showGoalPresetPicker) {
        GoalPresetPickerDialog(
            onDismiss = { showGoalPresetPicker = false },
            onSelectPreset = { preset ->
                showGoalPresetPicker = false
                selectedGoalPreset = preset
            },
            onCreateCustom = { mode ->
                showGoalPresetPicker = false
                creatingCustomGoalMode = mode
            },
        )
    }

    if (selectedGoalPreset != null || creatingCustomGoalMode != null || editingGoalTask != null) {
        val currentEdit = editingGoalTask
        GoalConfigEditorDialog(
            existingTask = currentEdit,
            initialPreset = selectedGoalPreset,
            initialMode = creatingCustomGoalMode ?: GoalTrackingMode.SIMPLE_HABIT,
            onDismiss = {
                selectedGoalPreset = null
                creatingCustomGoalMode = null
                editingGoalTask = null
            },
            onSave = { title, goalType, recurrence, dow, remark, config ->
                if (currentEdit != null) {
                    onUpdateGoal(currentEdit.id, title, goalType, recurrence, dow, remark, config)
                    scope.launch { snackbarHostState.showSnackbar("Goal updated") }
                } else {
                    onAddGoal(title, goalType, recurrence, dow, remark, config)
                    scope.launch { snackbarHostState.showSnackbar("Goal added") }
                }
                selectedGoalPreset = null
                creatingCustomGoalMode = null
                editingGoalTask = null
            },
            onDelete = currentEdit?.let { target ->
                {
                    onDeleteTask(target.id)
                    if (goalDetailTaskId == target.id) goalDetailTaskId = null
                    editingGoalTask = null
                    scope.launch { snackbarHostState.showSnackbar("Goal deleted") }
                }
            },
        )
    }

    goalQuantityTaskId?.let { targetId ->
        val latest = state.tasks.find { it.id == targetId }
        if (latest == null) {
            goalQuantityTaskId = null
        } else {
            LogQuantityDialog(
                taskTitle = latest.title,
                config = latest.resolvedGoalConfig(),
                onDismiss = { goalQuantityTaskId = null },
                onSetQuantity = { value ->
                    onSetGoalQuantity(latest.id, value)
                    goalQuantityTaskId = null
                },
            )
        }
    }

    goalDistanceTaskId?.let { targetId ->
        val latest = state.tasks.find { it.id == targetId }
        if (latest == null) {
            goalDistanceTaskId = null
        } else {
            LogDistanceTimeDialog(
                taskTitle = latest.title,
                config = latest.resolvedGoalConfig(),
                onDismiss = { goalDistanceTaskId = null },
                onLog = { km, mins, note ->
                    onLogGoalDistanceTime(latest.id, km, mins, note)
                    goalDistanceTaskId = null
                    scope.launch { snackbarHostState.showSnackbar("Session logged") }
                },
            )
        }
    }

    goalSosTaskId?.let { targetId ->
        val latest = state.tasks.find { it.id == targetId }
        if (latest == null) {
            goalSosTaskId = null
        } else {
            UrgeSosDialog(
                taskTitle = latest.title,
                onDismiss = { goalSosTaskId = null },
                onLogUrge = { trigger, intensity, resisted, note ->
                    onLogGoalUrge(latest.id, trigger, intensity, resisted, note)
                    goalSosTaskId = null
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            if (resisted) "Urge resisted! Stay strong" else "Slip logged — fresh start now",
                        )
                    }
                },
            )
        }
    }

    goalDetailTaskId?.let { targetId ->
        val latest = state.tasks.find { it.id == targetId }
        if (latest == null) {
            goalDetailTaskId = null
        } else {
            GoalDetailDialog(
                task = latest,
                use24HourClock = state.use24HourClock,
                onDismiss = { goalDetailTaskId = null },
                onEdit = {
                    goalDetailTaskId = null
                    editingGoalTask = latest
                },
                onAddRemark = { remarkInputTask = latest },
                onUpdateCustomLabel = { label ->
                    onUpdateGoalCustomLabel(latest.id, label)
                    scope.launch { snackbarHostState.showSnackbar("Saved") }
                },
                onOpenSos = { goalSosTaskId = latest.id },
                onOpenLogDistance = { goalDistanceTaskId = latest.id },
            )
        }
    }
}

@Composable
private fun WorkspaceTabChip(
    label: String,
    selected: Boolean,
    isDueDot: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable (Color) -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(50)
    val contentColor = if (selected) theme.onAccent else theme.textPrimary
    Row(
        modifier = modifier
            .height(48.dp)
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(if (selected) theme.accent else theme.chipBg)
            .border(
                width = 1.dp,
                color = if (selected) theme.accent else if (isDueDot) theme.accent else theme.chipBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            leadingIcon(contentColor)
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusMetricChip(
    label: String,
    count: Int,
    bg: Color,
    border: Color,
    accentColor: Color,
    selected: Boolean,
    showStarIcon: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(bg)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) theme.accent else border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showStarIcon) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = count.toString(),
                fontFamily = fontFamily,
                fontSize = 13.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = theme.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceTaskRow(
    task: WorkspaceTask,
    onToggleComplete: () -> Unit,
    onToggleStatus: () -> Unit,
    onToggleStar: () -> Unit,
    onAddRemark: () -> Unit,
    onViewHistory: () -> Unit,
    onEdit: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val haptics = LocalHapticFeedback.current
    val done = task.isCompleted || task.status == TaskStatus.DONE
    val topMetaLine = remember(task.bossName, task.areaName, task.dueLabel) {
        buildList {
            if (task.bossName.isNotBlank()) add(task.bossName.trim())
            if (task.areaName.isNotBlank()) add(task.areaName.trim())
            if (task.dueLabel.isNotBlank()) add(task.dueLabel.trim())
        }.joinToString("  \u2022  ")
    }
    val lastRemark = remember(task.remark, task.remarkHistory) {
        task.latestRemarkText()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onViewHistory,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEdit()
                },
            )
            .padding(start = 2.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
            .testTag("task_row_${task.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Checkbox (selecting checkbox marks as Done)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onToggleComplete)
                .semantics { contentDescription = "Toggle ${task.title} done" }
                .testTag("task_checkbox_${task.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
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
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = theme.onAccent,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            // Above title: boss name and area (and due label)
            if (topMetaLine.isNotEmpty()) {
                Text(
                    text = topMetaLine,
                    fontFamily = fontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Title (tap opens remark history; touch & hold edits/deletes)
            Text(
                text = task.title,
                fontFamily = fontFamily,
                fontSize = 13.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (done) theme.textMuted else theme.textPrimary,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            // Below title: larger remark icon (easier to touch) + tiny last remark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAddRemark)
                    .semantics { contentDescription = "Add remark for ${task.title}" }
                    .testTag("task_remark_icon_${task.id}")
                    .padding(top = 3.dp, bottom = 2.dp),
            ) {
                Icon(
                    imageVector = AppVectors.Message,
                    contentDescription = null,
                    tint = if (lastRemark.isNotEmpty()) theme.accent else theme.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = lastRemark.ifEmpty { "Add remark..." },
                    fontFamily = fontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontStyle = if (lastRemark.isEmpty()) FontStyle.Italic else FontStyle.Normal,
                    color = if (lastRemark.isEmpty()) theme.textMuted.copy(alpha = 0.65f) else theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.width(2.dp))

        // Star toggle button right next to status pill (48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleStar)
                .semantics {
                    contentDescription = if (task.isStarred) {
                        "Unstar ${task.title}"
                    } else {
                        "Star ${task.title}"
                    }
                }
                .testTag("task_star_button_${task.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (task.isStarred) Icons.Rounded.Star else AppVectors.StarOutline,
                contentDescription = null,
                tint = if (task.isStarred) WaitingYellow else theme.textMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(21.dp),
            )
        }

        // Status pill: Pending / Waiting only when active; Done only via checkbox
        if (!done) {
            val isWaiting = task.status == TaskStatus.WAITING
            val badgeBg = if (isWaiting) theme.waitingBadgeBg else theme.pendingBadgeBg
            val badgeBorder = if (isWaiting) theme.waitingBadgeBorder else theme.pendingBadgeBorder
            val badgeText = if (isWaiting) theme.waitingText else theme.pendingText
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(50))
                    .clickable(onClick = onToggleStatus)
                    .testTag("task_status_pill_${task.id}")
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isWaiting) "Waiting" else "Pending",
                    fontFamily = fontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeText,
                    maxLines = 1,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(theme.completedBadgeBg)
                    .border(1.dp, theme.completedBadgeBorder, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Done",
                    fontFamily = fontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.completedText,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickListRow(
    item: QuickListItem,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val done = item.isCompleted

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(start = 2.dp, end = 4.dp)
            .testTag("quick_list_row_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Toggle ${item.text}" }
                .testTag("quick_list_checkbox_${item.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (done) theme.accent.copy(alpha = 0.5f) else Color.Transparent)
                    .border(
                        width = 1.6.dp,
                        color = if (done) theme.accent.copy(alpha = 0.5f) else TaskCheckboxBorder,
                        shape = RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = theme.onAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Text(
            text = item.text,
            fontFamily = fontFamily,
            fontSize = 14.5.sp,
            fontWeight = if (done) FontWeight.Normal else FontWeight.Medium,
            color = if (done) theme.textMuted.copy(alpha = 0.55f) else theme.textPrimary,
            textDecoration = if (done) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("quick_list_delete_${item.id}"),
        ) {
            Icon(
                imageVector = AppVectors.DeleteOutline,
                contentDescription = "Delete ${item.text}",
                tint = theme.textMuted,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun WorkspaceBottomTile(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(theme.surfaceElevated)
            .border(theme.borderWidth, theme.surfaceBorder, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon()
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun WorkspaceCalendarSheet(
    monthKey: String,
    tasks: List<WorkspaceTask>,
    onShiftMonth: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val monthCal = remember(monthKey) {
        Calendar.getInstance().apply {
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            runCatching {
                val parsed = sdf.parse(monthKey)
                if (parsed != null) time = parsed
            }
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val targetYear = monthCal.get(Calendar.YEAR)
    val targetMonth = monthCal.get(Calendar.MONTH)
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leadingEmptyDays = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)

    val todayCal = remember { Calendar.getInstance() }
    val tomorrowCal = remember { Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) } }
    val isCurrentMonth = todayCal.get(Calendar.YEAR) == targetYear && todayCal.get(Calendar.MONTH) == targetMonth
    val todayDayOfMonth = if (isCurrentMonth) todayCal.get(Calendar.DAY_OF_MONTH) else -1

    var selectedDay by remember(monthKey) {
        mutableStateOf<Int?>(if (isCurrentMonth) todayDayOfMonth else null)
    }

    val tasksByDay = remember(tasks, targetYear, targetMonth, daysInMonth) {
        val map = mutableMapOf<Int, MutableList<WorkspaceTask>>()
        val cal = Calendar.getInstance()
        tasks.forEach { task ->
            val dom = when {
                task.dueDateMillis != null -> {
                    cal.timeInMillis = task.dueDateMillis
                    if (cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.MONTH) == targetMonth) {
                        cal.get(Calendar.DAY_OF_MONTH)
                    } else null
                }
                task.dueLabel.equals("Today", ignoreCase = true) &&
                    todayCal.get(Calendar.YEAR) == targetYear &&
                    todayCal.get(Calendar.MONTH) == targetMonth -> todayCal.get(Calendar.DAY_OF_MONTH)
                task.dueLabel.equals("Tomorrow", ignoreCase = true) &&
                    tomorrowCal.get(Calendar.YEAR) == targetYear &&
                    tomorrowCal.get(Calendar.MONTH) == targetMonth -> tomorrowCal.get(Calendar.DAY_OF_MONTH)
                else -> null
            }
            if (dom != null && dom in 1..daysInMonth) {
                map.getOrPut(dom) { mutableListOf() }.add(task)
            }
        }
        map
    }

    val displayedTasks = remember(tasks, tasksByDay, selectedDay) {
        val sel = selectedDay
        if (sel != null) tasksByDay[sel].orEmpty() else tasks
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
            .testTag("workspace_calendar_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { onShiftMonth(-1) },
                modifier = Modifier.testTag("cal_prev_month"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                    tint = theme.textPrimary,
                )
            }
            Text(
                text = formatMonthDisplay(monthKey),
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = theme.accent,
                modifier = Modifier.testTag("cal_month_title"),
            )
            IconButton(
                onClick = { onShiftMonth(1) },
                modifier = Modifier.testTag("cal_next_month"),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next month",
                    tint = theme.textPrimary,
                )
            }
        }

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = dayName,
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textSecondary,
                    )
                }
            }
        }

        // Monthly Calendar Grid
        val cells: List<Int?> = buildList {
            repeat(leadingEmptyDays) { add(null) }
            for (d in 1..daysInMonth) add(d)
            while (size % 7 != 0) add(null)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            cells.chunked(7).forEach { weekRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    weekRow.forEach { dayNum ->
                        if (dayNum == null) {
                            Spacer(modifier = Modifier.weight(1f).height(40.dp))
                        } else {
                            val isToday = dayNum == todayDayOfMonth
                            val isSelected = selectedDay == dayNum
                            val dayTasks = tasksByDay[dayNum]
                            val hasPending = dayTasks?.any { !it.isCompleted } == true
                            val hasAny = !dayTasks.isNullOrEmpty()
                            val cellShape = RoundedCornerShape(10.dp)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(cellShape)
                                    .background(
                                        when {
                                            isSelected -> theme.accent
                                            isToday -> theme.accent.copy(alpha = 0.16f)
                                            else -> Color.Transparent
                                        },
                                    )
                                    .border(
                                        width = if (isToday && !isSelected) 1.dp else 0.dp,
                                        color = if (isToday && !isSelected) theme.accent else Color.Transparent,
                                        shape = cellShape,
                                    )
                                    .clickable {
                                        selectedDay = if (isSelected) null else dayNum
                                    }
                                    .testTag("cal_day_$dayNum"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> theme.onAccent
                                        isToday -> theme.accent
                                        else -> theme.textPrimary
                                    },
                                )
                                if (hasAny) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> theme.onAccent
                                                    hasPending -> PendingRedAccent
                                                    else -> TaskGreenAccent
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val dayLabel = selectedDay?.let { day ->
            val picked = Calendar.getInstance().apply {
                set(targetYear, targetMonth, day)
            }
            SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(picked.time)
        } ?: "All Month Tasks"

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$dayLabel (${displayedTasks.size})",
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
            )
            if (selectedDay != null) {
                Text(
                    text = "Show All",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedDay = null }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (displayedTasks.isEmpty()) {
                Text(
                    text = if (selectedDay != null) "No tasks scheduled on this date." else "No tasks scheduled in this month.",
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    color = theme.textSecondary,
                )
            } else {
                displayedTasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.cardFill)
                            .clickable { onToggleComplete(task.id) }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = task.title,
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            color = if (task.isCompleted) theme.textMuted else theme.textPrimary,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = task.category.label,
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            color = theme.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceReportsSheet(
    pendingCount: Int,
    waitingCount: Int,
    doneCount: Int,
    onImport: () -> Unit,
    onExportExcel: () -> Unit,
    onShareExcel: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val cardShape = RoundedCornerShape(theme.innerCornerRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Workspace Reports",
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Text(
            text = "Pending: $pendingCount  \u2022  Waiting: $waitingCount  \u2022  Done: $doneCount",
            fontFamily = fontFamily,
            fontSize = 13.sp,
            color = theme.accent,
            fontWeight = FontWeight.SemiBold,
        )

        // Excel Section (Export + Share)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, cardShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Excel Report (.xlsx)",
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportExcel,
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_export_excel_button"),
                ) {
                    Text("Export Excel", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShareExcel,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_share_excel_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Excel", fontFamily = fontFamily, color = theme.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                }
            }
        }

        // PDF Section (Export + Share)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(theme.cardFill)
                .border(1.dp, theme.cardBorder, cardShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "PDF Report (.pdf)",
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportPdf,
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_export_pdf_button"),
                ) {
                    Text("Export PDF", fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("report_share_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share PDF", fontFamily = fontFamily, color = theme.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1)
                }
            }
        }

        // Single Import Option (unchanged)
        OutlinedButton(
            onClick = onImport,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("report_import_button"),
        ) {
            Text(stringResource(R.string.report_import_excel), fontFamily = fontFamily, color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

private suspend fun shareGeneratedReport(
    context: android.content.Context,
    fileName: String,
    mimeType: String,
    chooserTitle: String,
    writer: (OutputStream) -> Unit,
): Result<Unit> = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(writer)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        withContext(Dispatchers.Main) {
            context.startActivity(chooser)
        }
    }
}

private fun formatMonthDisplay(monthKey: String): String {
    val inFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val outFmt = SimpleDateFormat("MMM yyyy", Locale.getDefault())
    val cal = Calendar.getInstance()
    runCatching {
        val parsed = inFmt.parse(monthKey)
        if (parsed != null) cal.time = parsed
    }
    return outFmt.format(cal.time)
}
