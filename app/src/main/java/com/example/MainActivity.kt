package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.notifications.ReviewReminderReceiver
import com.example.ui.home.AppDrawerScreen
import com.example.ui.home.FavoritesManagerSheetContent
import com.example.ui.home.LauncherHomeRoute
import com.example.ui.home.LauncherSettingsOverlay
import com.example.ui.home.LauncherViewModel
import com.example.ui.home.StartGuideOverlay
import com.example.ui.home.TaskCategory
import com.example.ui.home.WeatherDetailSheetContent
import com.example.ui.home.WorkspaceFilter
import com.example.ui.home.WorkspaceScreen
import com.example.ui.theme.NoorLauncherTheme
import com.example.ui.theme.resolveLauncherThemeTokens
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var launchReviewCategory by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchReviewCategory = intent?.getStringExtra(ReviewReminderReceiver.EXTRA_CATEGORY)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            NoorLauncherRoot(
                pendingReviewCategory = launchReviewCategory,
                onConsumeReviewCategory = { launchReviewCategory = null },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        forceHideSoftKeyboard()
    }

    override fun onPause() {
        forceHideSoftKeyboard()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchReviewCategory = intent.getStringExtra(ReviewReminderReceiver.EXTRA_CATEGORY)
        forceHideSoftKeyboard()
    }

    private fun forceHideSoftKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val token = currentFocus?.windowToken ?: window?.decorView?.windowToken
        if (token != null) {
            imm?.hideSoftInputFromWindow(token, 0)
        }
        currentFocus?.clearFocus()
    }
}

private enum class SettingsSubSheet {
    FAVORITES,
    QUICK_APPS,
    WEATHER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoorLauncherRoot(
    pendingReviewCategory: String? = null,
    onConsumeReviewCategory: () -> Unit = {},
    viewModel: LauncherViewModel = viewModel(
        factory = LauncherViewModel.factory(LocalContext.current),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val goalTimers by viewModel.goalTimers.collectAsStateWithLifecycle()
    val goalAudioState by viewModel.goalAudioState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    NoorLauncherTheme(state = uiState) {
        val theme = resolveLauncherThemeTokens(uiState)
        // Page 0: Workspace (fixed Swipe Right from Home)
        // Page 0: Workspace | Page 1: Home | Page 2: Widget Panel
        val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
        val scope = rememberCoroutineScope()
        val drawerProgress = remember { Animatable(0f) }
        val drawerSwipeRightOffset = remember { Animatable(0f) }
        var drawerScrubValue by remember { mutableFloatStateOf(0f) }
        var drawerAnimJob by remember { mutableStateOf<Job?>(null) }
        var lastContainerHeightPx by remember { mutableFloatStateOf(1600f) }
        val isDrawerOpenOrOpening by remember {
            derivedStateOf { drawerProgress.value > 0.001f || drawerProgress.targetValue > 0.5f }
        }
        val isDrawerVisible by remember {
            derivedStateOf { drawerProgress.value > 0.001f || drawerProgress.targetValue > 0.001f }
        }
        LaunchedEffect(theme.isLight) {
            val activity = context as? ComponentActivity ?: return@LaunchedEffect
            val barStyle = if (theme.isLight) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle,
            )
        }
        var showLauncherSettings by remember { mutableStateOf(false) }
        var activeSubSheet by remember { mutableStateOf<SettingsSubSheet?>(null) }
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val localView = LocalView.current
        val lifecycleOwner = LocalLifecycleOwner.current

        val hideKeyboard: () -> Unit = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val activityToken = (context as? Activity)?.currentFocus?.windowToken
            if (activityToken != null) {
                imm?.hideSoftInputFromWindow(activityToken, 0)
            }
            imm?.hideSoftInputFromWindow(localView.windowToken, 0)
        }

        LaunchedEffect(Unit) {
            hideKeyboard()
        }

        LaunchedEffect(pagerState.currentPage) {
            hideKeyboard()
            if (pagerState.currentPage == 0) {
                viewModel.applyDefaultWorkspaceStatusFilter()
            }
        }

        LaunchedEffect(pagerState.isScrollInProgress) {
            if (pagerState.isScrollInProgress) {
                hideKeyboard()
            }
        }

        LaunchedEffect(showLauncherSettings, activeSubSheet) {
            hideKeyboard()
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_PAUSE) {
                    hideKeyboard()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        fun animateDrawerTo(target: Float, initialVelocityY: Float = 0f) {
            hideKeyboard()
            val clampedTarget = target.coerceIn(0f, 1f)
            val h = lastContainerHeightPx.coerceAtLeast(300f)
            val normalizedVelocity = (-initialVelocityY / h).coerceIn(-6f, 6f)
            drawerAnimJob?.cancel()
            drawerScrubValue = clampedTarget
            drawerAnimJob = scope.launch {
                if (clampedTarget > 0.5f) {
                    drawerSwipeRightOffset.snapTo(0f)
                }
                drawerProgress.animateTo(
                    targetValue = clampedTarget,
                    initialVelocity = normalizedVelocity,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
                drawerScrubValue = clampedTarget
                if (clampedTarget <= 0.001f) {
                    drawerSwipeRightOffset.snapTo(0f)
                }
            }
        }

        fun scrubDrawerBy(delta: Float) {
            if (delta == 0f) return
            if (drawerAnimJob?.isActive == true) {
                drawerAnimJob?.cancel()
                drawerScrubValue = drawerProgress.value
            }
            val prev = drawerScrubValue
            if ((prev <= 0.001f && delta > 0f) || (prev >= 0.999f && delta < 0f)) {
                hideKeyboard()
            }
            val next = (prev + delta).coerceIn(0f, 1f)
            drawerScrubValue = next
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                drawerProgress.snapTo(next)
            }
        }

        fun scrubDrawerSwipeRightBy(delta: Float) {
            if (drawerSwipeRightOffset.value <= 0.001f && delta > 0f) {
                hideKeyboard()
            }
            val next = (drawerSwipeRightOffset.value + delta).coerceIn(0f, 1f)
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                drawerSwipeRightOffset.snapTo(next)
            }
        }

        fun settleDrawerFromHome(velocityY: Float) {
            val current = if (drawerAnimJob?.isActive == true) drawerProgress.value else drawerScrubValue
            // Upward flick has negative velocityY
            val shouldOpen = velocityY < -380f || (velocityY <= 220f && current >= 0.14f)
            animateDrawerTo(if (shouldOpen) 1f else 0f, initialVelocityY = velocityY)
        }

        fun settleDrawerFromDrawer(velocityY: Float) {
            val current = if (drawerAnimJob?.isActive == true) drawerProgress.value else drawerScrubValue
            // Downward flick has positive velocityY
            val shouldClose = velocityY > 380f || (velocityY >= -220f && current <= 0.86f)
            animateDrawerTo(if (shouldClose) 0f else 1f, initialVelocityY = velocityY)
        }

        fun settleDrawerSwipeRight(velocityX: Float) {
            // Rightward flick has positive velocityX
            val shouldClose = velocityX > 420f || (velocityX >= -250f && drawerSwipeRightOffset.value >= 0.22f)
            if (shouldClose) {
                hideKeyboard()
            }
            scope.launch {
                if (shouldClose) {
                    drawerSwipeRightOffset.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                    if (pagerState.currentPage != 1) {
                        pagerState.scrollToPage(1)
                    }
                    drawerAnimJob?.cancel()
                    drawerScrubValue = 0f
                    drawerProgress.snapTo(0f)
                    drawerSwipeRightOffset.snapTo(0f)
                } else {
                    drawerSwipeRightOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }
            }
        }

        LaunchedEffect(pendingReviewCategory) {
            if (!pendingReviewCategory.isNullOrBlank()) {
                val filter = when (pendingReviewCategory) {
                    TaskCategory.WORK.name -> WorkspaceFilter.WORK
                    TaskCategory.PERSONAL.name -> WorkspaceFilter.PERSONAL
                    TaskCategory.GOALS.name -> WorkspaceFilter.GOALS
                    else -> WorkspaceFilter.WORK
                }
                viewModel.selectWorkspaceFilter(filter)
                drawerAnimJob?.cancel()
                drawerScrubValue = 0f
                drawerProgress.snapTo(0f)
                showLauncherSettings = false
                pagerState.animateScrollToPage(
                    page = 0,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                )
                onConsumeReviewCategory()
            }
        }

        BackHandler(enabled = !showLauncherSettings && isDrawerOpenOrOpening) {
            animateDrawerTo(0f)
        }

        BackHandler(enabled = !showLauncherSettings && !isDrawerOpenOrOpening && pagerState.currentPage != 1) {
            scope.launch {
                pagerState.animateScrollToPage(
                    page = 1,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { if (it.height > 0) lastContainerHeightPx = it.height.toFloat() },
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = !isDrawerOpenOrOpening,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = drawerProgress.value.coerceIn(0f, 1f)
                        if (p > 0.0005f) {
                            val scale = 1f - 0.045f * p
                            scaleX = scale
                            scaleY = scale
                            translationY = -p * 28.dp.toPx()
                            alpha = 1f - 0.30f * p
                        } else {
                            scaleX = 1f
                            scaleY = 1f
                            translationY = 0f
                            alpha = 1f
                        }
                    },
            ) { page ->
                when (page) {
                    0 -> WorkspaceScreen(
                        state = uiState,
                        onSelectFilter = viewModel::selectWorkspaceFilter,
                        onSelectStarredFilter = viewModel::selectStarredFilter,
                        onSelectStatusFilter = viewModel::selectStatusFilter,
                        onSelectSortOption = viewModel::selectSortOption,
                        onCycleDueFilter = viewModel::cycleDueFilter,
                        onShiftMonth = viewModel::shiftSelectedMonth,
                        onToggleSearch = viewModel::toggleSearch,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onToggleTaskCompletion = viewModel::toggleTaskCompletion,
                        onToggleTaskStatus = viewModel::toggleTaskStatus,
                        onToggleTaskStar = viewModel::toggleTaskStar,
                        onDeleteTask = viewModel::deleteTask,
                        onDeleteWorkTaskWithPassword = viewModel::deleteWorkTaskWithPassword,
                        onSetupPasswordAndDeleteWorkTask = viewModel::setupPasswordAndDeleteWorkTask,
                        onSetOrResetDeletePassword = viewModel::setOrResetWorkDeletePassword,
                        onClearOldDataWithPassword = viewModel::clearOldDataWithPassword,
                        onSetupPasswordAndClearOldData = viewModel::setupPasswordAndClearOldData,
                        onAddTask = { title, category, status, dueLabel, bossName, areaName, remark, recurrence, dow, goalType, monthKey, dueMillis ->
                            viewModel.addTask(
                                title = title,
                                category = category,
                                status = status,
                                dueLabel = dueLabel,
                                bossName = bossName,
                                areaName = areaName,
                                remark = remark,
                                recurrence = recurrence,
                                recurrenceDayOfWeek = dow,
                                goalType = goalType,
                                monthKey = monthKey,
                                dueDateMillis = dueMillis,
                            )
                        },
                        onUpdateTask = viewModel::updateTask,
                        onAddTaskRemark = viewModel::addTaskRemark,
                        onAddGoal = viewModel::addGoal,
                        onUpdateGoal = viewModel::updateGoal,
                        onToggleGoalChecklistItem = viewModel::toggleGoalChecklistItem,
                        onAdjustGoalQuantity = viewModel::adjustGoalQuantity,
                        onSetGoalQuantity = viewModel::setGoalQuantity,
                        onLogGoalDistanceTime = viewModel::logGoalDistanceTime,
                        onToggleGoalCleanToday = viewModel::toggleGoalCleanToday,
                        onLogGoalUrge = viewModel::logGoalUrge,
                        onUpdateGoalCustomLabel = viewModel::updateGoalCustomLabel,
                        goalTimers = goalTimers,
                        onStartPauseGoalTimer = { taskId -> viewModel.startOrPauseGoalTimer(taskId) },
                        onResetGoalTimer = viewModel::resetGoalTimer,
                        onCompleteGoalFromTimer = { taskId -> viewModel.completeGoalFromTimer(taskId) },
                        goalAudioState = goalAudioState,
                        onAddGoalAudioTracks = viewModel::addGoalAudioTracks,
                        onToggleGoalAudioPlayPause = viewModel::toggleGoalAudioPlayPause,
                        onPrevGoalAudioTrack = viewModel::previousGoalAudioTrack,
                        onNextGoalAudioTrack = { taskId -> viewModel.nextGoalAudioTrack(taskId) },
                        onClearGoalAudioError = viewModel::clearGoalAudioError,
                        onAddQuickListItem = viewModel::addQuickListItem,
                        onToggleQuickListItem = viewModel::toggleQuickListItem,
                        onDeleteQuickListItem = viewModel::deleteQuickListItem,
                        onImportTasks = viewModel::importTasks,
                        onAddBossOption = viewModel::addBossOption,
                        onRemoveBossOption = viewModel::removeBossOption,
                        onAddAreaOption = viewModel::addAreaOption,
                        onRemoveAreaOption = viewModel::removeAreaOption,
                        onAddExpense = viewModel::addExpense,
                        onUpdateExpense = { id, title, amount, category, dateMillis, isImportant ->
                            viewModel.updateExpense(
                                com.example.ui.home.ExpenseEntry(
                                    id = id,
                                    title = title,
                                    amount = amount,
                                    category = category,
                                    dateMillis = dateMillis,
                                    monthKey = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date(dateMillis)),
                                    isImportant = isImportant,
                                ),
                            )
                        },
                        onDeleteExpense = viewModel::deleteExpense,
                        onToggleExpenseImportance = viewModel::toggleExpenseImportance,
                        onSelectExpenseCategoryFilter = { category ->
                            viewModel.selectExpenseCategoryFilter(category ?: "All")
                        },
                        onSelectExpenseImportanceFilter = viewModel::selectExpenseImportanceFilter,
                        onSelectExpenseDateFilter = viewModel::selectExpenseDateFilter,
                        onSelectExpenseSortOption = viewModel::selectExpenseSortOption,
                        onAddExpenseCategory = viewModel::addExpenseCategory,
                        onRemoveExpenseCategory = viewModel::removeExpenseCategory,
                        onUpdateReviewSettings = viewModel::updateReviewSettings,
                        onMarkTabReviewed = viewModel::markActiveWorkspaceTabReviewed,
                        onToggle24HourClock = { use24h ->
                            viewModel.updateDaySchedule(
                                startHour = uiState.dayStartHour,
                                startMinute = uiState.dayStartMinute,
                                lengthHours = uiState.dayLengthHours,
                                use24Hour = use24h,
                            )
                        },
                        onToggleHaptic = viewModel::setHapticEnabled,
                        onExportMasterBackupJson = viewModel::exportMasterBackupJson,
                        onRestoreMasterBackupJson = viewModel::restoreMasterBackupJson,
                        onOpenLauncherSettings = { showLauncherSettings = true },
                    )
                    1 -> LauncherHomeRoute(
                        viewModel = viewModel,
                        onOpenWorkspace = { filter ->
                            viewModel.selectWorkspaceFilter(filter)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = 0,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                )
                            }
                        },
                        onOpenExpenseWorkspace = { importanceFilter ->
                            viewModel.openExpenseWorkspace(importanceFilter)
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = 0,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                )
                            }
                        },
                        onOpenAppDrawer = { animateDrawerTo(1f) },
                        onDrawerScrubDelta = ::scrubDrawerBy,
                        onDrawerScrubEnd = ::settleDrawerFromHome,
                        drawerProgressProvider = { drawerProgress.value },
                        onOpenLauncherSettings = { showLauncherSettings = true },
                        onHideKeyboard = hideKeyboard,
                    )
                    2 -> com.example.ui.home.WidgetPanelScreen(
                        state = uiState,
                        onBackToHome = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = 1,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                )
                            }
                        },
                        onAddQuickDialContact = viewModel::addQuickDialContact,
                        onUpdateQuickDialContact = viewModel::updateQuickDialContact,
                        onDeleteQuickDialContact = viewModel::deleteQuickDialContact,
                        onMoveQuickDialContact = viewModel::moveQuickDialContact,
                        onAddQuickLink = viewModel::addQuickLink,
                        onUpdateQuickLink = viewModel::updateQuickLink,
                        onDeleteQuickLink = viewModel::deleteQuickLink,
                        onSaveNote = viewModel::saveWidgetPanelNote,
                        onToggleSection = viewModel::toggleWidgetPanelSection,
                        onMoveSection = viewModel::moveWidgetPanelSection,
                        onResetSections = viewModel::resetWidgetPanelSections,
                        onManagePinnedApps = { activeSubSheet = SettingsSubSheet.QUICK_APPS },
                        onAppLaunch = viewModel::recordAppLaunched,
                        onOpenLauncherSettings = { showLauncherSettings = true },
                    )
                }
            }

            // Keep AppDrawerScreen pre-composed off-screen so swipe-up tracks the finger
            // strictly on the GPU with zero cold-composition jank.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!isDrawerVisible) Modifier.clearAndSetSemantics {} else Modifier)
                    .graphicsLayer {
                        val p = drawerProgress.value.coerceIn(0f, 1f)
                        translationY = if (p <= 0.0005f) {
                            size.height + 64f
                        } else {
                            (1f - p) * size.height
                        }
                        alpha = if (p <= 0.0005f) {
                            0f
                        } else {
                            (p / 0.08f).coerceIn(0f, 1f)
                        }
                    },
            ) {
                AppDrawerScreen(
                    state = uiState,
                    onSelectFilter = viewModel::selectDrawerFilter,
                    onToggleSearch = viewModel::toggleDrawerSearch,
                    onSearchQueryChange = viewModel::updateDrawerSearchQuery,
                    onResetFilters = viewModel::resetDrawerFilters,
                    onAppLaunch = viewModel::recordAppLaunched,
                    onToggleFavoriteApp = viewModel::toggleFavoriteApp,
                    onMoveFavoriteApp = viewModel::moveFavoriteApp,
                    onResetFavorites = viewModel::resetFavoriteApps,
                    onOpenLauncherSettings = { showLauncherSettings = true },
                    onDrawerDragDelta = ::scrubDrawerBy,
                    onDrawerDragEnd = ::settleDrawerFromDrawer,
                    onDrawerSwipeRightDelta = ::scrubDrawerSwipeRightBy,
                    onDrawerSwipeRightEnd = ::settleDrawerSwipeRight,
                    drawerProgressProvider = { drawerProgress.value },
                    swipeRightProgressProvider = { drawerSwipeRightOffset.value },
                    onSwipeDownClose = { animateDrawerTo(0f) },
                )
            }

            AnimatedVisibility(
                visible = showLauncherSettings,
                enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 10 },
                exit = fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                    slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 10 },
            ) {
                LauncherSettingsOverlay(
                    state = uiState,
                    onClose = { showLauncherSettings = false },
                    onSelectThemePreset = viewModel::selectThemePreset,
                    onSelectAccentColor = viewModel::selectAccentColor,
                    onSelectBackgroundTone = viewModel::selectBackgroundTone,
                    onSelectTextTone = viewModel::selectTextTone,
                    onSelectBorderContrast = viewModel::selectBorderContrast,
                    onSelectFontOption = viewModel::selectFontOption,
                    onSelectFontScale = viewModel::selectFontScale,
                    onSetCornerRadius = viewModel::setCornerRadius,
                    onToggleHomeWidget = viewModel::toggleHomeWidget,
                    onMoveHomeWidget = viewModel::moveHomeWidget,
                    onResetHomeWidgets = viewModel::resetHomeWidgets,
                    onManageFavorites = { activeSubSheet = SettingsSubSheet.FAVORITES },
                    onManageQuickApps = { activeSubSheet = SettingsSubSheet.QUICK_APPS },
                    onSelectCompassMode = viewModel::setCompassTargetMode,
                    onUpdateGestures = viewModel::setHomeGestures,
                    onUpdateDaySchedule = viewModel::updateDaySchedule,
                    onUpdateWorkSchedule = viewModel::updateWorkSchedule,
                    onToggleHaptic = viewModel::setHapticEnabled,
                    onOpenWeatherSettings = { activeSubSheet = SettingsSubSheet.WEATHER },
                    onExportMasterBackupJson = viewModel::exportMasterBackupJson,
                    onRestoreMasterBackupJson = viewModel::restoreMasterBackupJson,
                    onResetAllSettings = viewModel::resetAllSettings,
                    onReplayStartGuide = viewModel::replayStartGuide,
                )
            }

            AnimatedVisibility(
                visible = uiState.isPrefsLoaded && !uiState.hasSeenStartGuide,
                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(180, easing = FastOutSlowInEasing)),
            ) {
                StartGuideOverlay(
                    onFinish = viewModel::markStartGuideSeen,
                )
            }
        }

        val allCatalogApps = remember(uiState.dockCatalogApps, uiState.drawerApps) {
            val seenKeys = mutableSetOf<String>()
            buildList {
                uiState.dockCatalogApps.forEach { app ->
                    if (seenKeys.add(app.key)) add(app)
                }
                uiState.drawerApps.forEach { app ->
                    if (seenKeys.add(app.key)) add(app)
                }
            }
        }
        val favoriteApps = remember(uiState.favoriteAppKeys, allCatalogApps) {
            val byKey = allCatalogApps.associateBy { it.key }
            uiState.favoriteAppKeys.mapNotNull { byKey[it] }
        }
        val quickApps = remember(uiState.quickAppKeys, allCatalogApps) {
            val byKey = allCatalogApps.associateBy { it.key }
            uiState.quickAppKeys.mapNotNull { byKey[it] }
        }

        val quickStripItems = remember(uiState.quickAppKeys, allCatalogApps, uiState.quickDialContacts) {
            com.example.ui.home.resolveQuickStripItems(
                keys = uiState.quickAppKeys,
                allApps = allCatalogApps,
                contacts = uiState.quickDialContacts,
            )
        }

        if (activeSubSheet != null) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { activeSubSheet = null },
                sheetState = sheetState,
                containerColor = theme.workspaceContainerBg,
                contentColor = theme.textPrimary,
            ) {
                when (activeSubSheet) {
                    SettingsSubSheet.FAVORITES -> FavoritesManagerSheetContent(
                        favoriteApps = favoriteApps,
                        allAvailableApps = allCatalogApps,
                        favoriteKeys = uiState.favoriteAppKeys.toSet(),
                        onToggleFavorite = viewModel::toggleFavoriteApp,
                        onMoveFavorite = viewModel::moveFavoriteApp,
                        onResetDefaults = viewModel::resetFavoriteApps,
                        onClose = { activeSubSheet = null },
                    )
                    SettingsSubSheet.QUICK_APPS -> FavoritesManagerSheetContent(
                        favoriteApps = quickApps,
                        allAvailableApps = allCatalogApps,
                        favoriteKeys = uiState.quickAppKeys.toSet(),
                        onToggleFavorite = viewModel::toggleQuickApp,
                        onMoveFavorite = viewModel::moveQuickApp,
                        onResetDefaults = viewModel::resetQuickApps,
                        onClose = { activeSubSheet = null },
                        titleOverride = "Quick App Strip",
                        subtitleOverride = "Add apps & direct-dial contacts; 5 show at a time with scroll.",
                        allowEmpty = true,
                        orderedStripItems = quickStripItems,
                        onAddContacts = viewModel::addQuickDialContactsToQuickStrip,
                    )
                    SettingsSubSheet.WEATHER -> WeatherDetailSheetContent(
                        state = uiState,
                        onRefresh = viewModel::refreshWeather,
                        onUseDeviceLocation = { viewModel.syncWeatherFromDeviceLocation(context) },
                        onSelectCity = viewModel::selectWeatherCity,
                        onSearchCities = viewModel::searchWeatherCities,
                        onClose = { activeSubSheet = null },
                    )
                    null -> Unit
                }
            }
        }
    }
}
