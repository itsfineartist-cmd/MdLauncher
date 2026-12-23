package com.example.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.apps.InstalledAppsLoader
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.NoorLauncherTheme
import com.example.ui.theme.TaskCheckboxBorder
import com.example.ui.theme.TaskGreenAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

private enum class ActiveHomeSheet {
    FAVORITES,
    QUICK_APPS,
    WEATHER,
    DAY_SCHEDULE,
    ZIKR,
    SEARCH_PANEL,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherHomeRoute(
    viewModel: LauncherViewModel = viewModel(),
    onOpenWorkspace: (WorkspaceFilter) -> Unit = {},
    onOpenExpenseWorkspace: (ExpenseImportanceFilter) -> Unit = {},
    onOpenAppDrawer: () -> Unit = {},
    onDrawerScrubDelta: (Float) -> Unit = {},
    onDrawerScrubEnd: (Float) -> Unit = {},
    drawerProgressProvider: () -> Float = { 0f },
    onOpenLauncherSettings: () -> Unit = {},
    onHideKeyboard: () -> Unit = {},
    externalSearchTrigger: Int = 0,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val theme = LocalLauncherTheme.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var activeSheet by remember { mutableStateOf<ActiveHomeSheet?>(null) }
    var showNotifAccessDialog by remember { mutableStateOf(false) }
    var editingNamazItem by remember { mutableStateOf<NamazBarItem?>(null) }
    var promptedReviewNotifPermOnce by remember { mutableStateOf(false) }
    var pendingDirectCallPhone by remember { mutableStateOf<String?>(null) }

    val reviewNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.refreshSystemStatus(context)
        }
    }

    val callPhonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val number = pendingDirectCallPhone
        pendingDirectCallPhone = null
        if (!number.isNullOrBlank()) {
            val ok = placeDirectCall(context, number, forceDialerFallback = !granted)
            if (!ok) {
                scope.launch {
                    snackbarHostState.showSnackbar("No phone app found")
                }
            } else if (!granted) {
                scope.launch {
                    snackbarHostState.showSnackbar("Phone permission denied — opened dialer instead")
                }
            }
        }
    }

    val triggerDirectCall: (String) -> Unit = { rawPhone ->
        val clean = sanitizePhoneNumber(rawPhone)
        if (clean.isNotEmpty()) {
            if (uiState.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val ok = placeDirectCall(context, clean, forceDialerFallback = false)
                if (!ok) {
                    scope.launch { snackbarHostState.showSnackbar("No phone app found") }
                }
            } else {
                pendingDirectCallPhone = clean
                callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    val anyReviewDueNow = uiState.isWorkReviewDue || uiState.isPersonalReviewDue || uiState.isGoalsReviewDue
    LaunchedEffect(anyReviewDueNow) {
        if (anyReviewDueNow &&
            !promptedReviewNotifPermOnce &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            promptedReviewNotifPermOnce = true
            reviewNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(externalSearchTrigger) {
        if (externalSearchTrigger > 0) {
            activeSheet = ActiveHomeSheet.SEARCH_PANEL
        }
    }

    LaunchedEffect(context) {
        viewModel.startLiveServices(context)
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onHostResumed(context)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.onHostPaused()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onHostPaused()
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
        resolveQuickStripItems(
            keys = uiState.quickAppKeys,
            allApps = allCatalogApps,
            contacts = uiState.quickDialContacts,
        )
    }

    fun launchWithFeedback(app: DrawerAppItem) {
        if (app.id == AppIconId.SEARCH) {
            activeSheet = ActiveHomeSheet.SEARCH_PANEL
            return
        }
        if (app.id == AppIconId.MD_SETTINGS) {
            onOpenLauncherSettings()
            return
        }
        viewModel.recordAppLaunched(app.key)
        val launched = InstalledAppsLoader.launchApp(context, app)
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.app_not_installed_msg, app.name),
                )
            }
        }
    }

    fun executeGestureAction(action: HomeGestureAction) {
        if (action != HomeGestureAction.SEARCH_PANEL) {
            onHideKeyboard()
        }
        when (action) {
            HomeGestureAction.APP_DRAWER -> onOpenAppDrawer()
            HomeGestureAction.NOTIFICATION_PANEL -> openNotificationPanel(context)
            HomeGestureAction.PHONE_APP -> {
                val phoneApp = allCatalogApps.find { it.id == AppIconId.PHONE }
                if (phoneApp != null) {
                    launchWithFeedback(phoneApp)
                } else {
                    launchIntentSafely(context, Intent(Intent.ACTION_DIAL))
                }
            }
            HomeGestureAction.SEARCH_PANEL -> activeSheet = ActiveHomeSheet.SEARCH_PANEL
            HomeGestureAction.CAMERA -> {
                val cam = allCatalogApps.find { it.id == AppIconId.CAMERA }
                if (cam != null) launchWithFeedback(cam)
            }
            HomeGestureAction.MESSAGES -> {
                val msg = allCatalogApps.find { it.id == AppIconId.MESSAGES }
                if (msg != null) launchWithFeedback(msg)
            }
            HomeGestureAction.MD_SETTINGS -> onOpenLauncherSettings()
            HomeGestureAction.NONE -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LauncherHomeScreen(
            state = uiState,
            favoriteApps = favoriteApps,
            quickApps = quickApps,
            onClockClick = { activeSheet = ActiveHomeSheet.DAY_SCHEDULE },
            onAlarmClick = {
                val opened = launchIntentSafely(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                if (!opened) {
                    activeSheet = ActiveHomeSheet.DAY_SCHEDULE
                }
            },
            onDateClick = {
                val calLaunched = launchIntentSafely(
                    context,
                    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR),
                )
                if (!calLaunched) {
                    onOpenWorkspace(WorkspaceFilter.WORK)
                }
            },
            onWeatherClick = {
                if (!uiState.isWeatherLoading) {
                    viewModel.refreshWeather()
                }
            },
            onWeatherLongClick = { activeSheet = ActiveHomeSheet.WEATHER },
            onBellClick = {
                if (!uiState.isNotificationAccessGranted) {
                    showNotifAccessDialog = true
                } else {
                    openNotificationPanel(context)
                }
            },
            onMailClick = {
                val gmailApp = allCatalogApps.find { it.id == AppIconId.GMAIL }
                if (gmailApp != null) {
                    launchWithFeedback(gmailApp)
                } else {
                    launchIntentSafely(
                        context,
                        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL),
                    )
                }
                if (!uiState.isNotificationAccessGranted) {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Enable Notification Access for live Mail count",
                            actionLabel = "Enable",
                            duration = SnackbarDuration.Short,
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            launchIntentSafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                }
            },
            onWhatsAppClick = {
                val waApp = allCatalogApps.find { it.id == AppIconId.WHATSAPP }
                    ?: allCatalogApps.find { it.id == AppIconId.MESSAGES }
                if (waApp != null) {
                    launchWithFeedback(waApp)
                }
                if (!uiState.isNotificationAccessGranted) {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(
                            message = "Enable Notification Access for live WhatsApp count",
                            actionLabel = "Enable",
                            duration = SnackbarDuration.Short,
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            launchIntentSafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                }
            },
            onNotifBadgeLongClick = { showNotifAccessDialog = true },
            onDayProgressClick = { activeSheet = ActiveHomeSheet.DAY_SCHEDULE },
            onCategoryClick = onOpenWorkspace,
            onOpenExpenseWorkspace = onOpenExpenseWorkspace,
            onToggleQuickTask = viewModel::toggleTaskCompletion,
            onOpenWorkspaceTasks = { onOpenWorkspace(WorkspaceFilter.WORK) },
            onZikrClick = {
                if (uiState.hapticFeedbackEnabled) {
                    val type = if (uiState.zikrCount + 1 >= uiState.zikrTarget) {
                        HapticFeedbackType.LongPress
                    } else {
                        HapticFeedbackType.TextHandleMove
                    }
                    haptic.performHapticFeedback(type)
                }
                viewModel.incrementZikrCount()
            },
            onZikrNext = {
                if (uiState.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                viewModel.nextTasbeeh()
            },
            onZikrPrev = {
                if (uiState.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                viewModel.previousTasbeeh()
            },
            onZikrOptionsClick = {
                if (uiState.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                activeSheet = ActiveHomeSheet.ZIKR
            },
            onNamazClick = { item ->
                when (val result = viewModel.toggleNamazPrayer(item.name)) {
                    is NamazToggleResult.Locked -> {
                        if (uiState.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                message = "${result.prayerName} time starts at ${result.availableAt}",
                                duration = SnackbarDuration.Short,
                            )
                        }
                    }
                    is NamazToggleResult.Toggled -> {
                        if (uiState.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(
                                if (result.completed) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                            )
                        }
                    }
                    NamazToggleResult.Missing -> Unit
                }
            },
            onNamazLongClick = { item ->
                if (uiState.hapticFeedbackEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                editingNamazItem = item
            },
            onDrawerScrubDelta = onDrawerScrubDelta,
            onDrawerScrubEnd = onDrawerScrubEnd,
            drawerProgressProvider = drawerProgressProvider,
            onMediaPanelClick = {
                val opened = viewModel.openActiveMediaApp(context)
                if (!opened && !uiState.isNotificationAccessGranted) {
                    showNotifAccessDialog = true
                } else if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar("No music app found on device")
                    }
                }
            },
            onAdjustMediaVolumeStep = { delta -> viewModel.adjustMediaVolumeStep(context, delta) },
            onPrevTrack = { viewModel.previousTrack(context) },
            onTogglePlayPause = { viewModel.togglePlayPause(context) },
            onNextTrack = { viewModel.nextTrack(context) },
            quickStripItems = quickStripItems,
            onQuickAppClick = { app -> launchWithFeedback(app) },
            onQuickContactClick = { contact -> triggerDirectCall(contact.phone) },
            onQuickAppLongClick = { activeSheet = ActiveHomeSheet.QUICK_APPS },
            onAddQuickAppClick = { activeSheet = ActiveHomeSheet.QUICK_APPS },
            onFavoriteAppClick = { app -> launchWithFeedback(app) },
            onFavoriteAppLongClick = { activeSheet = ActiveHomeSheet.FAVORITES },
            onAddFavoriteClick = { activeSheet = ActiveHomeSheet.FAVORITES },
            onOpenLauncherSettings = onOpenLauncherSettings,
            onTriggerGesture = ::executeGestureAction,
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
        )
    }

    editingNamazItem?.let { item ->
        val totalMin = parseTimeToMinutes(item.timeHHmm) ?: (5 * 60 + 15)
        val pickerState = rememberTimePickerState(
            initialHour = totalMin / 60,
            initialMinute = totalMin % 60,
            is24Hour = uiState.use24HourClock,
        )
        AlertDialog(
            onDismissRequest = { editingNamazItem = null },
            containerColor = theme.workspaceContainerBg,
            title = {
                Text(
                    text = "Set ${item.name} Time",
                    color = theme.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateNamazTime(item.name, pickerState.hour, pickerState.minute)
                        editingNamazItem = null
                    },
                ) {
                    Text(
                        text = "Save",
                        color = theme.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNamazItem = null }) {
                    Text(
                        text = "Cancel",
                        color = theme.textSecondary,
                    )
                }
            },
        )
    }

    if (showNotifAccessDialog) {
        AlertDialog(
            onDismissRequest = { showNotifAccessDialog = false },
            containerColor = theme.workspaceContainerBg,
            titleContentColor = theme.textPrimary,
            textContentColor = theme.textSecondary,
            title = { Text(stringResource(R.string.notif_access_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.notif_access_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNotifAccessDialog = false
                        launchIntentSafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                ) {
                    Text(stringResource(R.string.open_notif_settings), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotifAccessDialog = false }) {
                    Text(stringResource(R.string.add_task_cancel), color = theme.textSecondary)
                }
            },
        )
    }

    activeSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = theme.workspaceContainerBg,
            contentColor = theme.textPrimary,
        ) {
            when (sheet) {
                ActiveHomeSheet.FAVORITES -> FavoritesManagerSheetContent(
                    favoriteApps = favoriteApps,
                    allAvailableApps = allCatalogApps,
                    favoriteKeys = uiState.favoriteAppKeys.toSet(),
                    onToggleFavorite = viewModel::toggleFavoriteApp,
                    onMoveFavorite = viewModel::moveFavoriteApp,
                    onResetDefaults = viewModel::resetFavoriteApps,
                    onClose = { activeSheet = null },
                )
                ActiveHomeSheet.QUICK_APPS -> FavoritesManagerSheetContent(
                    favoriteApps = quickApps,
                    allAvailableApps = allCatalogApps,
                    favoriteKeys = uiState.quickAppKeys.toSet(),
                    onToggleFavorite = viewModel::toggleQuickApp,
                    onMoveFavorite = viewModel::moveQuickApp,
                    onResetDefaults = viewModel::resetQuickApps,
                    onClose = { activeSheet = null },
                    titleOverride = "Quick App Strip",
                    subtitleOverride = "Add apps & direct-dial contacts; 5 show at a time with scroll.",
                    allowEmpty = true,
                    orderedStripItems = quickStripItems,
                    onAddContacts = viewModel::addQuickDialContactsToQuickStrip,
                )
                ActiveHomeSheet.WEATHER -> WeatherDetailSheetContent(
                    state = uiState,
                    onRefresh = viewModel::refreshWeather,
                    onUseDeviceLocation = { viewModel.syncWeatherFromDeviceLocation(context) },
                    onSelectCity = viewModel::selectWeatherCity,
                    onSearchCities = viewModel::searchWeatherCities,
                    onClose = { activeSheet = null },
                )
                ActiveHomeSheet.DAY_SCHEDULE -> DayScheduleSheetContent(
                    state = uiState,
                    onSaveSchedule = viewModel::updateDaySchedule,
                    onSaveWorkSchedule = viewModel::updateWorkSchedule,
                    onOpenSystemAlarms = {
                        launchIntentSafely(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                    },
                    onClose = { activeSheet = null },
                )
                ActiveHomeSheet.ZIKR -> ZikrDetailSheetContent(
                    state = uiState,
                    onSelectTasbeeh = viewModel::selectTasbeehById,
                    onIncrementTasbeeh = viewModel::incrementTasbeehById,
                    onUpdateTarget = viewModel::updateActiveTasbeehTarget,
                    onAddCustomTasbeeh = { phrase, target ->
                        viewModel.addCustomTasbeeh(phrase, target = target)
                    },
                    onResetCount = viewModel::resetZikrCount,
                    onResetAllTime = viewModel::resetTasbeehAllTime,
                    onClose = { activeSheet = null },
                )
                ActiveHomeSheet.SEARCH_PANEL -> UniversalSearchSheetContent(
                    allApps = allCatalogApps,
                    onLaunchApp = { app -> launchWithFeedback(app) },
                    onClose = { activeSheet = null },
                )
            }
        }
    }
}

@Composable
fun LauncherHomeScreen(
    state: LauncherUiState,
    favoriteApps: List<DrawerAppItem> = remember(state.favoriteAppKeys, state.dockCatalogApps, state.drawerApps) {
        val byKey = (state.dockCatalogApps + state.drawerApps).associateBy { it.key }
        state.favoriteAppKeys.mapNotNull { byKey[it] }
    },
    quickApps: List<DrawerAppItem> = remember(state.quickAppKeys, state.dockCatalogApps, state.drawerApps) {
        val byKey = (state.dockCatalogApps + state.drawerApps).associateBy { it.key }
        state.quickAppKeys.mapNotNull { byKey[it] }
    },
    quickStripItems: List<QuickStripItem> = remember(state.quickAppKeys, state.dockCatalogApps, state.drawerApps, state.quickDialContacts) {
        resolveQuickStripItems(
            keys = state.quickAppKeys,
            allApps = state.dockCatalogApps + state.drawerApps,
            contacts = state.quickDialContacts,
        )
    },
    onClockClick: () -> Unit = {},
    onAlarmClick: () -> Unit = onClockClick,
    onDateClick: () -> Unit = {},
    onWeatherClick: () -> Unit = {},
    onWeatherLongClick: () -> Unit = {},
    onBellClick: () -> Unit = {},
    onMailClick: () -> Unit = {},
    onWhatsAppClick: () -> Unit = {},
    onNotifBadgeLongClick: () -> Unit = {},
    onDayProgressClick: () -> Unit = {},
    onCategoryClick: (WorkspaceFilter) -> Unit = {},
    onOpenExpenseWorkspace: (ExpenseImportanceFilter) -> Unit = {},
    onToggleQuickTask: (Int) -> Unit = {},
    onOpenWorkspaceTasks: () -> Unit = {},
    onZikrClick: () -> Unit = {},
    onZikrNext: () -> Unit = {},
    onZikrPrev: () -> Unit = {},
    onZikrOptionsClick: () -> Unit = {},
    onNamazClick: (NamazBarItem) -> Unit = {},
    onNamazLongClick: (NamazBarItem) -> Unit = {},
    onDrawerScrubDelta: (Float) -> Unit = {},
    onDrawerScrubEnd: (Float) -> Unit = {},
    drawerProgressProvider: () -> Float = { 0f },
    onMediaPanelClick: () -> Unit = {},
    onAdjustMediaVolumeStep: (Int) -> Unit = {},
    onPrevTrack: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onNextTrack: () -> Unit = {},
    onQuickAppClick: (DrawerAppItem) -> Unit = {},
    onQuickContactClick: (QuickDialContact) -> Unit = {},
    onQuickAppLongClick: () -> Unit = {},
    onAddQuickAppClick: () -> Unit = {},
    onFavoriteAppClick: (DrawerAppItem) -> Unit = {},
    onFavoriteAppLongClick: (DrawerAppItem) -> Unit = {},
    onAddFavoriteClick: () -> Unit = {},
    onOpenLauncherSettings: () -> Unit = {},
    onTriggerGesture: (HomeGestureAction) -> Unit = {},
) {
    val theme = LocalLauncherTheme.current
    val screenBrush = remember(theme.screenBgTop, theme.screenBgMid, theme.screenBgBottom) {
        Brush.verticalGradient(
            colors = listOf(theme.screenBgTop, theme.screenBgMid, theme.screenBgBottom),
        )
    }

    val bodyWidgets = remember(state.enabledHomeWidgets) {
        state.enabledHomeWidgets.filter {
            it != HomeWidgetType.FAVORITES_DOCK && it != HomeWidgetType.MEDIA_DECK
        }
    }
    val showDock = HomeWidgetType.FAVORITES_DOCK in state.enabledHomeWidgets
    val showMediaDeck = HomeWidgetType.MEDIA_DECK in state.enabledHomeWidgets

    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    var containerHeightPx by remember { mutableFloatStateOf(1600f) }
    var overscrollUpAccum by remember { mutableFloatStateOf(0f) }
    var overscrollDownAccum by remember { mutableFloatStateOf(0f) }
    var verticalGestureFired by remember { mutableStateOf(false) }
    // 0 = none, 1 = nestedScroll (widgets column), 2 = direct pointerInput (dock/empty space)
    var activeDrawerDragOwner by remember { mutableIntStateOf(0) }
    var gestureGeneration by remember { mutableIntStateOf(0) }
    val homeGestureScope = rememberCoroutineScope()

    val isDrawerSwipeUp = state.swipeUpAction == HomeGestureAction.APP_DRAWER
    val homeNestedScroll = remember(
        state.swipeUpAction,
        state.swipeDownAction,
        isDrawerSwipeUp,
        swipeThresholdPx,
    ) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isDrawerSwipeUp && (activeDrawerDragOwner == 1 || (activeDrawerDragOwner == 0 && drawerProgressProvider() > 0.001f))) {
                    activeDrawerDragOwner = 1
                    val h = containerHeightPx.coerceAtLeast(300f)
                    onDrawerScrubDelta(-available.y / h)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (isDrawerSwipeUp && activeDrawerDragOwner != 2 && available.y < 0f && !scrollState.canScrollForward) {
                        activeDrawerDragOwner = 1
                        val h = containerHeightPx.coerceAtLeast(300f)
                        onDrawerScrubDelta(-available.y / h)
                        return Offset(0f, available.y)
                    }
                    if (!verticalGestureFired) {
                        if (!isDrawerSwipeUp && available.y < 0f && !scrollState.canScrollForward) {
                            overscrollUpAccum += -available.y
                            overscrollDownAccum = 0f
                            if (overscrollUpAccum >= swipeThresholdPx) {
                                verticalGestureFired = true
                                overscrollUpAccum = 0f
                                onTriggerGesture(state.swipeUpAction)
                            }
                        } else if (available.y > 0f && !scrollState.canScrollBackward) {
                            overscrollDownAccum += available.y
                            overscrollUpAccum = 0f
                            if (overscrollDownAccum >= swipeThresholdPx) {
                                verticalGestureFired = true
                                overscrollDownAccum = 0f
                                onTriggerGesture(state.swipeDownAction)
                            }
                        } else {
                            overscrollUpAccum = 0f
                            overscrollDownAccum = 0f
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isDrawerSwipeUp && (activeDrawerDragOwner == 1 || (activeDrawerDragOwner == 0 && drawerProgressProvider() > 0.001f))) {
                    activeDrawerDragOwner = 0
                    onDrawerScrubEnd(available.y)
                    overscrollUpAccum = 0f
                    overscrollDownAccum = 0f
                    return available
                }
                if (!verticalGestureFired) {
                    if (!isDrawerSwipeUp && ((available.y < -480f && !scrollState.canScrollForward) || overscrollUpAccum >= swipeThresholdPx)) {
                        verticalGestureFired = true
                        onTriggerGesture(state.swipeUpAction)
                    } else if ((available.y > 480f && !scrollState.canScrollBackward) || overscrollDownAccum >= swipeThresholdPx) {
                        verticalGestureFired = true
                        onTriggerGesture(state.swipeDownAction)
                    }
                }
                overscrollUpAccum = 0f
                overscrollDownAccum = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                verticalGestureFired = false
                if (activeDrawerDragOwner == 1) {
                    activeDrawerDragOwner = 0
                }
                overscrollUpAccum = 0f
                overscrollDownAccum = 0f
                return Velocity.Zero
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { if (it.height > 0) containerHeightPx = it.height.toFloat() }
            .background(screenBrush)
            .nestedScroll(homeNestedScroll)
            .pointerInput(isDrawerSwipeUp, scrollState) {
                if (!isDrawerSwipeUp) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val myGen = gestureGeneration + 1
                    gestureGeneration = myGen
                    val startPos = down.position
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var lastY = startPos.y
                    var localOwner = false
                    var decidedOtherDirection = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            if (localOwner) {
                                val vy = velocityTracker.calculateVelocity().y
                                activeDrawerDragOwner = 0
                                onDrawerScrubEnd(vy)
                            } else if (activeDrawerDragOwner == 1) {
                                // Let nestedScroll.onPreFling run first with real flick velocity;
                                // fall back only if the gesture was cancelled without a fling callback.
                                homeGestureScope.launch {
                                    delay(64L)
                                    if (myGen == gestureGeneration && activeDrawerDragOwner == 1 && drawerProgressProvider() in 0.001f..0.999f) {
                                        activeDrawerDragOwner = 0
                                        onDrawerScrubEnd(0f)
                                    }
                                }
                            }
                            break
                        }

                        if (activeDrawerDragOwner == 1) {
                            lastY = change.position.y
                            continue
                        }

                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y

                        if (!localOwner && !decidedOtherDirection && !change.isConsumed) {
                            if ((abs(dx) > touchSlop && abs(dx) > abs(dy)) ||
                                (dy > touchSlop && abs(dy) > abs(dx))
                            ) {
                                decidedOtherDirection = true
                            } else if (
                                dy < -touchSlop &&
                                abs(dy) > abs(dx) * 1.08f &&
                                !scrollState.canScrollForward &&
                                activeDrawerDragOwner == 0
                            ) {
                                localOwner = true
                                activeDrawerDragOwner = 2
                                lastY = change.position.y
                                val h = containerHeightPx.coerceAtLeast(300f)
                                onDrawerScrubDelta(-dy / h)
                                change.consume()
                            }
                        } else if (localOwner) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val stepDy = change.position.y - lastY
                            lastY = change.position.y
                            val h = containerHeightPx.coerceAtLeast(300f)
                            onDrawerScrubDelta(-stepDy / h)
                            change.consume()
                        }
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        val contentMaxWidth = maxWidth.coerceAtMost(560.dp)
        val dockTileSize = ((contentMaxWidth - 28.dp - 40.dp) / 5f).coerceIn(58.dp, 72.dp)
        val dockBottomPadding = 14.dp
        val dockZoneHeight = if (showDock) dockTileSize + dockBottomPadding + 10.dp else 14.dp
        val floatingBottomOffset = dockZoneHeight
        val scrollBottomClearance = dockZoneHeight + if (showMediaDeck) 68.dp else 8.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState)
                .heightIn(min = maxHeight)
                .padding(horizontal = 10.dp)
                .padding(top = 18.dp, bottom = scrollBottomClearance),
        ) {
            if (bodyWidgets.isEmpty() && !showDock) {
                EmptyWidgetsHomeCard(onOpenSettings = onOpenLauncherSettings)
            } else {
                var i = 0
                while (i < bodyWidgets.size) {
                    val current = bodyWidgets[i]
                    val next = bodyWidgets.getOrNull(i + 1)
                    val isTopPair = (current == HomeWidgetType.CLOCK_ALARM && next == HomeWidgetType.WEATHER_NOTIFS) ||
                        (current == HomeWidgetType.WEATHER_NOTIFS && next == HomeWidgetType.CLOCK_ALARM)

                    if (isTopPair) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (current == HomeWidgetType.CLOCK_ALARM) {
                                ClockAlarmCard(
                                    state = state,
                                    onClockClick = onClockClick,
                                    onAlarmClick = onAlarmClick,
                                    onDateClick = onDateClick,
                                    modifier = Modifier
                                        .weight(1.03f)
                                        .fillMaxHeight(),
                                )
                                WeatherNotificationCard(
                                    state = state,
                                    onWeatherClick = onWeatherClick,
                                    onWeatherLongClick = onWeatherLongClick,
                                    onBellClick = onBellClick,
                                    onMailClick = onMailClick,
                                    onWhatsAppClick = onWhatsAppClick,
                                    onNotifLongClick = onNotifBadgeLongClick,
                                    modifier = Modifier
                                        .weight(0.97f)
                                        .fillMaxHeight(),
                                )
                            } else {
                                WeatherNotificationCard(
                                    state = state,
                                    onWeatherClick = onWeatherClick,
                                    onWeatherLongClick = onWeatherLongClick,
                                    onBellClick = onBellClick,
                                    onMailClick = onMailClick,
                                    onWhatsAppClick = onWhatsAppClick,
                                    onNotifLongClick = onNotifBadgeLongClick,
                                    modifier = Modifier
                                        .weight(0.97f)
                                        .fillMaxHeight(),
                                )
                                ClockAlarmCard(
                                    state = state,
                                    onClockClick = onClockClick,
                                    onAlarmClick = onAlarmClick,
                                    onDateClick = onDateClick,
                                    modifier = Modifier
                                        .weight(1.03f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                        i += 2
                    } else {
                        when (current) {
                            HomeWidgetType.CLOCK_ALARM -> ClockAlarmCard(
                                state = state,
                                onClockClick = onClockClick,
                                onAlarmClick = onAlarmClick,
                                onDateClick = onDateClick,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HomeWidgetType.WEATHER_NOTIFS -> WeatherNotificationCard(
                                state = state,
                                onWeatherClick = onWeatherClick,
                                onWeatherLongClick = onWeatherLongClick,
                                onBellClick = onBellClick,
                                onMailClick = onMailClick,
                                onWhatsAppClick = onWhatsAppClick,
                                onNotifLongClick = onNotifBadgeLongClick,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HomeWidgetType.DAY_PROGRESS -> DayProgressCard(
                                state = state,
                                onClick = onDayProgressClick,
                            )
                            HomeWidgetType.CATEGORY_COUNTS -> CategoryShortcutsCard(
                                state = state,
                                onCategoryClick = onCategoryClick,
                            )
                            HomeWidgetType.EXPENSE_SUMMARY -> ExpenseSummaryHomeCard(
                                state = state,
                                onOpenExpenseFilter = onOpenExpenseWorkspace,
                            )
                            HomeWidgetType.ZIKR_COUNTER -> ZikrCounterCard(
                                state = state,
                                onClick = onZikrClick,
                                onNextClick = onZikrNext,
                                onPrevClick = onZikrPrev,
                                onOptionsClick = onZikrOptionsClick,
                                onNamazClick = onNamazClick,
                                onNamazLongClick = onNamazLongClick,
                            )
                            HomeWidgetType.MEDIA_DECK -> Unit
                            HomeWidgetType.QUICK_APPS -> QuickAppStripCard(
                                stripItems = quickStripItems,
                                onAppClick = onQuickAppClick,
                                onContactClick = onQuickContactClick,
                                onItemLongClick = onQuickAppLongClick,
                                onAddClick = onAddQuickAppClick,
                            )
                            HomeWidgetType.QUICK_TASKS -> QuickTasksHomeCard(
                                state = state,
                                onToggleTask = onToggleQuickTask,
                                onOpenAll = onOpenWorkspaceTasks,
                            )
                            HomeWidgetType.FAVORITES_DOCK -> Unit
                        }
                        i += 1
                    }

                    if (i < bodyWidgets.size) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }

        if (showMediaDeck) {
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 10.dp)
                    .padding(bottom = floatingBottomOffset),
                contentAlignment = Alignment.BottomEnd,
            ) {
                FloatingMediaDeck(
                    state = state,
                    expandedWidth = maxWidth,
                    canScrollForward = scrollState.canScrollForward,
                    onMediaPanelClick = onMediaPanelClick,
                    onAdjustVolumeStep = onAdjustMediaVolumeStep,
                    onSwipeUpAction = { onTriggerGesture(state.swipeUpAction) },
                    onPrevClick = onPrevTrack,
                    onPlayPauseClick = onTogglePlayPause,
                    onNextClick = onNextTrack,
                )
            }
        }

        if (showDock) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 10.dp)
                    .padding(bottom = dockBottomPadding),
            ) {
                FavoritesAppStrip(
                    favoriteApps = favoriteApps,
                    onAppClick = onFavoriteAppClick,
                    onAppLongClick = onFavoriteAppLongClick,
                    onAddClick = onAddFavoriteClick,
                )
            }
        }
    }
}

@Composable
private fun EmptyWidgetsHomeCard(
    onOpenSettings: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.cardFill)
            .border(theme.borderWidth, theme.cardBorder, shape)
            .padding(20.dp)
            .testTag("empty_widgets_home_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = AppVectors.Widgets,
            contentDescription = null,
            tint = theme.accent,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = stringResource(R.string.no_widgets_title),
            fontFamily = fontFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Button(
            onClick = onOpenSettings,
            colors = ButtonDefaults.buttonColors(
                containerColor = theme.accent,
                contentColor = theme.onAccent,
            ),
            modifier = Modifier.testTag("empty_widgets_customize_button"),
        ) {
            Text(
                text = stringResource(R.string.no_widgets_cta),
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun QuickTasksHomeCard(
    state: LauncherUiState,
    onToggleTask: (Int) -> Unit,
    onOpenAll: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    val activeTasks = remember(state.tasks) {
        state.tasks.filter { !it.isCompleted && it.status != TaskStatus.DONE }.take(3)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.dayCardFill)
            .border(theme.borderWidth, theme.dayCardBorder, shape)
            .testTag("quick_tasks_home_card")
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAll),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.quick_tasks_title),
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.accent,
            )
            Text(
                text = "${state.pendingCount + state.waitingCount} active",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textSecondary,
            )
        }

        if (activeTasks.isEmpty()) {
            Text(
                text = "All tasks completed",
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = theme.textSecondary,
            )
        } else {
            activeTasks.forEach { task ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(theme.innerCornerRadius))
                        .clickable { onToggleTask(task.id) }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val boxShape = RoundedCornerShape(5.dp)
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(boxShape)
                            .border(1.5.dp, TaskCheckboxBorder, boxShape),
                    ) {
                        if (task.isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = task.title,
                        fontFamily = fontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = task.status.label,
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (task.status) {
                            TaskStatus.PENDING -> theme.pendingText
                            TaskStatus.WAITING -> theme.waitingText
                            TaskStatus.DONE -> TaskGreenAccent
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockAlarmCard(
    state: LauncherUiState,
    onClockClick: () -> Unit,
    onAlarmClick: () -> Unit,
    onDateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(theme.cardFill)
            .border(theme.borderWidth, theme.cardBorder, shape)
            .clickable(onClick = onClockClick)
            .testTag("clock_alarm_card")
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Time + Accent Left Accent Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(6.5.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(theme.blockCornerRadius))
                    .background(theme.accent),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = state.timeText,
                    fontFamily = fontFamily,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    color = theme.textPrimary,
                    letterSpacing = (-1.6).sp,
                    lineHeight = 44.sp,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = state.amPm,
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }

        Spacer(modifier = Modifier.height(13.dp))

        // Date Pill
        val pillShape = RoundedCornerShape(50)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(35.dp)
                .clip(pillShape)
                .background(theme.datePillFill)
                .clickable(onClick = onDateClick)
                .testTag("date_pill_button")
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = state.dateText,
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_date_chevron),
                tint = theme.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(modifier = Modifier.height(13.dp))

        // Next Alarm Row (opens system alarms)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAlarmClick)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val alarmCd = stringResource(R.string.cd_alarm_icon)
            AlarmClockOutlineIcon(
                tint = theme.textPrimary,
                modifier = Modifier.semantics { contentDescription = alarmCd },
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = state.nextAlarmText,
                fontFamily = fontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary,
                maxLines = 1,
            )
            if (state.isSystemAlarm) {
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.next_label),
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherNotificationCard(
    state: LauncherUiState,
    onWeatherClick: () -> Unit,
    onWeatherLongClick: () -> Unit,
    onBellClick: () -> Unit,
    onMailClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onNotifLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    val compactHighLow = remember(state.highLowText) { formatCompactHighLow(state.highLowText) }
    var tempFontSize by remember(state.temperature, state.fontOption, state.fontScale) {
        mutableStateOf(38.sp)
    }
    var metaFontSize by remember(compactHighLow, state.compassHeadingText, state.fontOption, state.fontScale) {
        mutableStateOf(11.sp)
    }
    val contentAlpha by animateFloatAsState(
        targetValue = if (state.isWeatherLoading) 0.68f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "weather_sync_alpha",
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(theme.weatherCardFill)
            .border(theme.borderWidth, theme.weatherCardBorder, shape)
            .testTag("weather_notification_card")
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Weather Info (tap syncs live weather, touch & hold opens city & details sheet)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .combinedClickable(
                    onClick = {
                        if (state.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onWeatherClick()
                    },
                    onLongClick = {
                        if (state.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onWeatherLongClick()
                    },
                )
                .testTag("weather_top_area")
                .padding(vertical = 2.dp),
        ) {
            if (state.isWeatherLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 2.dp)
                        .size(10.dp),
                    color = theme.accent,
                    strokeWidth = 1.5.dp,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            // Row 1: Hero icon + temperature centered together
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val weatherCd = stringResource(R.string.cd_weather_icon)
                WeatherSunCloudIcon(
                    widthDp = 38.dp,
                    heightDp = 30.dp,
                    modifier = Modifier.semantics { contentDescription = weatherCd },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = state.temperature,
                    fontFamily = fontFamily,
                    fontSize = tempFontSize,
                    lineHeight = tempFontSize,
                    fontWeight = FontWeight.Black,
                    color = theme.textPrimary,
                    letterSpacing = (-1.2).sp,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { result ->
                        if ((result.didOverflowWidth || result.hasVisualOverflow) && tempFontSize.value > 22f) {
                            tempFontSize = (tempFontSize.value - 2f).coerceAtLeast(22f).sp
                        }
                    },
                    modifier = Modifier.testTag("weather_temperature_label"),
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Row 2: City + smaller State/Country codes centered cleanly below temp
            val styledLocation = remember(state.weatherCity, theme.textPrimary, theme.textSecondary) {
                val tokens = state.weatherCity.trim().split(" ").filter { it.isNotBlank() }
                val trailingCodesCount = tokens.reversed().takeWhile {
                    it.length in 2..3 && it.all { ch -> ch.isUpperCase() }
                }.size.coerceAtMost((tokens.size - 1).coerceAtLeast(0))
                val cityPart = tokens.dropLast(trailingCodesCount).joinToString(" ")
                val codePart = tokens.takeLast(trailingCodesCount).joinToString(" ")
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = theme.textPrimary)) {
                        append(cityPart)
                    }
                    if (codePart.isNotEmpty()) {
                        append("  ")
                        withStyle(SpanStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = theme.textSecondary, letterSpacing = 0.3.sp)) {
                            append(codePart)
                        }
                    }
                }
            }
            Text(
                text = styledLocation,
                fontFamily = fontFamily,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weather_city_label"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Row 3: Centered, bold High/Low | Compass strip aligned cleanly across the card width
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(theme.datePillFill)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = compactHighLow,
                    fontFamily = fontFamily,
                    fontSize = metaFontSize,
                    lineHeight = metaFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = theme.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { result ->
                        if ((result.didOverflowWidth || result.hasVisualOverflow) && metaFontSize.value > 8.5f) {
                            metaFontSize = (metaFontSize.value - 0.5f).coerceAtLeast(8.5f).sp
                        }
                    },
                    modifier = Modifier.testTag("weather_high_low_label"),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(11.dp)
                        .background(theme.weatherDivider),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val compassCd = stringResource(R.string.cd_compass_direction)
                    WindArrowIcon(
                        tint = theme.textPrimary,
                        rotationDegrees = state.compassArrowDegrees,
                        sizeDp = 11.dp,
                        modifier = Modifier.semantics { contentDescription = compassCd },
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = state.compassHeadingText,
                        fontFamily = fontFamily,
                        fontSize = metaFontSize,
                        lineHeight = metaFontSize,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = theme.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        onTextLayout = { result ->
                            if ((result.didOverflowWidth || result.hasVisualOverflow) && metaFontSize.value > 8.5f) {
                                metaFontSize = (metaFontSize.value - 0.5f).coerceAtLeast(8.5f).sp
                            }
                        },
                        modifier = Modifier.testTag("compass_heading_text"),
                    )
                }
            }
        }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(theme.weatherDivider),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom 3 Actionable Notification / Shortcut Counts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val bellCd = stringResource(R.string.cd_notifications)
            val mailCd = stringResource(R.string.cd_messages_count)
            val waCd = stringResource(R.string.cd_whatsapp_count)
            NotificationBadgeItem(
                badgeText = if (state.isNotificationAccessGranted) state.bellCount.toString() else "!",
                onClick = onBellClick,
                onLongClick = onNotifLongClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                icon = {
                    BellOutlineIcon(
                        tint = theme.textPrimary,
                        modifier = Modifier.semantics { contentDescription = bellCd },
                    )
                },
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(theme.weatherDivider),
            )
            NotificationBadgeItem(
                badgeText = state.mailCount.toString(),
                onClick = onMailClick,
                onLongClick = onNotifLongClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                icon = {
                    MailOutlineIcon(
                        tint = theme.textPrimary,
                        modifier = Modifier.semantics { contentDescription = mailCd },
                    )
                },
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(28.dp)
                    .background(theme.weatherDivider),
            )
            NotificationBadgeItem(
                badgeText = state.whatsappCount.toString(),
                onClick = onWhatsAppClick,
                onLongClick = onNotifLongClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                icon = {
                    WhatsAppOutlineIcon(
                        tint = theme.textPrimary,
                        modifier = Modifier.semantics { contentDescription = waCd },
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationBadgeItem(
    badgeText: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(theme.accentBadge)
                .padding(horizontal = 5.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badgeText,
                fontFamily = fontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.onAccent,
                lineHeight = 14.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DayProgressCard(
    state: LauncherUiState,
    onClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    var showWorkMode by remember { mutableStateOf(false) }
    var isHoldingDayProgress by remember { mutableStateOf(false) }
    var showProgressPopup by remember { mutableStateOf(false) }

    LaunchedEffect(isHoldingDayProgress) {
        if (isHoldingDayProgress) {
            delay(200L)
            if (isHoldingDayProgress) {
                showProgressPopup = true
            }
        } else {
            showProgressPopup = false
        }
    }

    val toggleMode: () -> Unit = {
        showWorkMode = !showWorkMode
        if (state.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val totalSegments = (if (showWorkMode) state.workTotalSegments else state.dayTotalSegments).coerceAtLeast(1)
    val filledSegments = (if (showWorkMode) state.workFilledSegments else state.dayFilledSegments)
        .coerceIn(0, totalSegments)
    val activePercent = if (showWorkMode) state.workProgressPercent else state.dayProgressPercent
    val activeDurationText = if (showWorkMode) state.workDurationText else state.dayDurationText
    val activeTitle = if (showWorkMode) "Work Progress" else "Day Progress"
    val activeWindowHours = if (showWorkMode) state.workLengthHours else state.dayLengthHours
    val shouldPulse = activePercent < 100

    // GPU-only gentle 1-second pulse on the last active block (created only while active for battery efficiency)
    val pulseProgress by if (shouldPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "day_block_pulse")
        pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "day_block_pulse_alpha",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(theme.dayCardFill)
                .border(theme.borderWidth, theme.dayCardBorder, shape)
                .padding(horizontal = 10.dp, vertical = 7.dp)
                .testTag("day_progress_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = activeTitle,
                    fontFamily = fontFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textMuted,
                    letterSpacing = 0.3.sp,
                    maxLines = 1,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${activeWindowHours}h",
                        fontFamily = fontFamily,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.accent.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                    // Compact 2-dot indicator showing active mode (Day vs Work)
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (!showWorkMode) theme.accent else theme.inactiveTrack),
                        )
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (showWorkMode) theme.accent else theme.inactiveTrack),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // First section: remaining/total duration (tap opens Day Progress settings)
                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .fillMaxHeight()
                        .clickable(onClick = onClick)
                        .testTag("day_progress_settings_area"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    AnimatedContent(
                        targetState = activeDurationText,
                        transitionSpec = {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.94f, animationSpec = tween(180))) togetherWith
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
                        },
                        label = "day_duration_toggle",
                    ) { text ->
                        val remPart = text.substringBefore('/')
                        val rawTotal = text.substringAfter('/', missingDelimiterValue = "")
                        val totalSuffix = when {
                            rawTotal.isEmpty() -> ""
                            rawTotal.endsWith("h", ignoreCase = true) -> "/$rawTotal"
                            else -> "/${rawTotal}h"
                        }
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp,
                                        color = theme.textPrimary,
                                    ),
                                ) {
                                    append(remPart)
                                }
                                if (totalSuffix.isNotEmpty()) {
                                    withStyle(
                                        SpanStyle(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.textMuted,
                                        ),
                                    ) {
                                        append(totalSuffix)
                                    }
                                }
                            },
                            fontFamily = fontFamily,
                            lineHeight = 15.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(theme.divider),
                )

                Spacer(modifier = Modifier.width(7.dp))

                // Middle: Square segment blocks (16 for Day, 9 for Work). Tap toggles, hold opens popup.
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                var movedBeyondSlop = false
                                isHoldingDayProgress = true
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val anyPressed = event.changes.any { it.pressed }
                                        if (!anyPressed) break
                                        val primary = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (primary != null && !showProgressPopup) {
                                            if (abs(primary.position.x - downPos.x) > touchSlop ||
                                                abs(primary.position.y - downPos.y) > touchSlop
                                            ) {
                                                movedBeyondSlop = true
                                                isHoldingDayProgress = false
                                                break
                                            }
                                        } else if (showProgressPopup) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } finally {
                                    val elapsedHold = System.currentTimeMillis() - downTime
                                    val wasTap = !showProgressPopup && !movedBeyondSlop && elapsedHold < 200L
                                    isHoldingDayProgress = false
                                    showProgressPopup = false
                                    if (wasTap) {
                                        toggleMode()
                                    }
                                }
                            }
                        }
                        .testTag("day_progress_hold_area"),
                    contentAlignment = Alignment.Center,
                ) {
                    val gridCount = maxOf(state.dayTotalSegments, state.workTotalSegments).coerceAtLeast(1)
                    val gap = if (gridCount > 12) 2.dp else 4.dp
                    val rawSide = (maxWidth - gap * (gridCount - 1)) / gridCount
                    val squareSize = rawSide.coerceIn(7.dp, 12.5.dp)
                    val blockShape = RoundedCornerShape(if (gridCount > 12) 2.dp else 2.5.dp)
                    val localPulseIdx = if (filledSegments > 0) (filledSegments - 1).coerceIn(0, totalSegments - 1) else 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(gridCount) { index ->
                            val isActiveSlot = index < totalSegments
                            val isFilled = isActiveSlot && index < filledSegments
                            val isPulsingBlock = isActiveSlot && shouldPulse && index == localPulseIdx
                            val slotAlpha by animateFloatAsState(
                                targetValue = if (isActiveSlot) 1f else 0f,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "day_block_visibility_$index",
                            )
                            val targetBg = when {
                                isFilled || isPulsingBlock -> theme.accent
                                else -> theme.inactiveTrack
                            }
                            val bgColor by animateColorAsState(
                                targetValue = targetBg,
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                label = "day_block_bg_$index",
                            )
                            Box(
                                modifier = Modifier
                                    .size(squareSize)
                                    .graphicsLayer {
                                        alpha = if (isPulsingBlock) slotAlpha * pulseProgress else slotAlpha
                                        if (isPulsingBlock) {
                                            val s = 0.90f + 0.10f * pulseProgress
                                            scaleX = s
                                            scaleY = s
                                        }
                                    }
                                    .clip(blockShape)
                                    .background(bgColor),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(7.dp))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(theme.divider),
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Right: percentage (tap toggles 16h <-> 9h)
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .fillMaxHeight()
                        .clickable(onClick = toggleMode),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    AnimatedContent(
                        targetState = activePercent,
                        transitionSpec = {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.94f, animationSpec = tween(180))) togetherWith
                                fadeOut(tween(120, easing = FastOutSlowInEasing))
                        },
                        label = "day_percent_toggle",
                    ) { pct ->
                        Text(
                            text = "$pct%",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (showProgressPopup) {
            val density = LocalDensity.current
            val yOffset = with(density) { (-168).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, yOffset),
                properties = PopupProperties(focusable = false, dismissOnClickOutside = false),
            ) {
                val popupShape = RoundedCornerShape(theme.cardCornerRadius)
                Column(
                    modifier = Modifier
                        .widthIn(min = 270.dp, max = 330.dp)
                        .clip(popupShape)
                        .background(theme.workspaceContainerBg)
                        .border(1.5.dp, theme.accent, popupShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("day_progress_floating_popup"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "24h Progress \u2022 ${state.dayElapsedLabel} (${state.dayLengthHours}h day)",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.accent,
                    )
                    PeriodProgressBarRow(
                        label = "Week",
                        detail = state.weekProgressLabel,
                        percent = state.weekProgressPercent,
                    )
                    PeriodProgressBarRow(
                        label = "Month",
                        detail = state.monthProgressLabel,
                        percent = state.monthProgressPercent,
                    )
                    PeriodProgressBarRow(
                        label = "Year",
                        detail = state.yearProgressLabel,
                        percent = state.yearProgressPercent,
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodProgressBarRow(
    label: String,
    detail: String,
    percent: Int,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$label \u2022 $detail",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary,
            )
            Text(
                text = "$percent%",
                fontFamily = fontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.accent,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(theme.inactiveTrack),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(theme.accent),
            )
        }
    }
}

@Composable
private fun ExpenseSummaryHomeCard(
    state: LauncherUiState,
    onOpenExpenseFilter: (ExpenseImportanceFilter) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    val thisMonthKey = remember { currentMonthKey() }
    val monthExpenses = remember(state.expenses, thisMonthKey) {
        state.expenses.filter { it.monthKey == thisMonthKey }
    }
    val totalSum = remember(monthExpenses) { monthExpenses.sumOf { it.amount } }
    val importantSum = remember(monthExpenses) { monthExpenses.filter { it.isImportant }.sumOf { it.amount } }
    val optionalSum = remember(monthExpenses) { monthExpenses.filter { !it.isImportant }.sumOf { it.amount } }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(theme.expenseSurface)
            .border(theme.borderWidth, theme.expenseBorder, shape)
            .testTag("home_expense_summary_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpenseMiniSegment(
            label = "Total",
            value = formatExpenseAmount(totalSum),
            accent = theme.expenseAccent,
            icon = {
                Icon(
                    imageVector = AppVectors.AccountBalanceWallet,
                    contentDescription = null,
                    tint = theme.expenseAccent,
                    modifier = Modifier.size(14.dp),
                )
            },
            contentDesc = "This month total expenses ${formatExpenseAmount(totalSum)}. Tap to view all.",
            testTag = "home_expense_total",
            onClick = { onOpenExpenseFilter(ExpenseImportanceFilter.ALL) },
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(theme.expenseBorder.copy(alpha = 0.85f)),
        )
        ExpenseMiniSegment(
            label = "Imp",
            value = formatExpenseAmount(importantSum),
            accent = theme.textPrimary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = theme.expenseAccent,
                    modifier = Modifier.size(13.dp),
                )
            },
            contentDesc = "This month important expenses ${formatExpenseAmount(importantSum)}. Tap to filter important.",
            testTag = "home_expense_important",
            onClick = { onOpenExpenseFilter(ExpenseImportanceFilter.IMPORTANT) },
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(theme.expenseBorder.copy(alpha = 0.85f)),
        )
        ExpenseMiniSegment(
            label = "Opt",
            value = formatExpenseAmount(optionalSum),
            accent = theme.textSecondary,
            icon = {
                Icon(
                    imageVector = AppVectors.StarOutline,
                    contentDescription = null,
                    tint = theme.textSecondary,
                    modifier = Modifier.size(13.dp),
                )
            },
            contentDesc = "This month non-important expenses ${formatExpenseAmount(optionalSum)}. Tap to filter non-important.",
            testTag = "home_expense_optional",
            onClick = { onOpenExpenseFilter(ExpenseImportanceFilter.NOT_IMPORTANT) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ExpenseMiniSegment(
    label: String,
    value: String,
    accent: Color,
    icon: @Composable () -> Unit,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        icon()
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = theme.textSecondary,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategoryShortcutsCard(
    state: LauncherUiState,
    onCategoryClick: (WorkspaceFilter) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    val anyPulse = state.isWorkReviewDue || state.isPersonalReviewDue || state.isGoalsReviewDue
    val pulseFraction by if (anyPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "review_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_fraction",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(shape)
            .background(theme.categoryCardFill)
            .border(theme.borderWidth, theme.categoryCardBorder, shape)
            .testTag("category_shortcuts_card"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val workCd = stringResource(R.string.cd_work_category)
        val homeCd = stringResource(R.string.cd_home_category)
        val focusCd = stringResource(R.string.cd_focus_category)
        val workTint = if (state.isWorkReviewDue) lerp(theme.textPrimary, theme.accent, 0.35f + pulseFraction * 0.65f) else theme.textPrimary
        val homeTint = if (state.isPersonalReviewDue) lerp(theme.textPrimary, theme.accent, 0.35f + pulseFraction * 0.65f) else theme.textPrimary
        val goalsTint = if (state.isGoalsReviewDue) lerp(theme.textPrimary, theme.accent, 0.35f + pulseFraction * 0.65f) else theme.textPrimary

        CategoryCountItem(
            count = state.workCount,
            isReviewDue = state.isWorkReviewDue,
            pulseFraction = if (state.isWorkReviewDue) pulseFraction else 0f,
            onClick = { onCategoryClick(WorkspaceFilter.WORK) },
            modifier = Modifier.weight(1f),
            icon = {
                BriefcaseMintIcon(
                    tint = workTint,
                    fillProgress = if (state.isWorkReviewDue) pulseFraction else 0f,
                    modifier = Modifier
                        .scale(if (state.isWorkReviewDue) 1f + 0.08f * pulseFraction else 1f)
                        .semantics { contentDescription = workCd },
                )
            },
        )
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .height(42.dp)
                .background(theme.divider),
        )
        CategoryCountItem(
            count = state.homeCount,
            isReviewDue = state.isPersonalReviewDue,
            pulseFraction = if (state.isPersonalReviewDue) pulseFraction else 0f,
            onClick = { onCategoryClick(WorkspaceFilter.PERSONAL) },
            modifier = Modifier.weight(1f),
            icon = {
                HomeMintIcon(
                    tint = homeTint,
                    fillProgress = if (state.isPersonalReviewDue) pulseFraction else 0f,
                    modifier = Modifier
                        .scale(if (state.isPersonalReviewDue) 1f + 0.08f * pulseFraction else 1f)
                        .semantics { contentDescription = homeCd },
                )
            },
        )
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .height(42.dp)
                .background(theme.divider),
        )
        CategoryCountItem(
            count = state.focusCount,
            isReviewDue = state.isGoalsReviewDue,
            pulseFraction = if (state.isGoalsReviewDue) pulseFraction else 0f,
            onClick = { onCategoryClick(WorkspaceFilter.GOALS) },
            modifier = Modifier.weight(1f),
            icon = {
                TargetMintIcon(
                    tint = goalsTint,
                    fillProgress = if (state.isGoalsReviewDue) pulseFraction else 0f,
                    modifier = Modifier
                        .scale(if (state.isGoalsReviewDue) 1f + 0.08f * pulseFraction else 1f)
                        .semantics { contentDescription = focusCd },
                )
            },
        )
    }
}

@Composable
private fun CategoryCountItem(
    count: Int,
    isReviewDue: Boolean = false,
    pulseFraction: Float = 0f,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val tileShape = RoundedCornerShape(theme.cardCornerRadius)
    val tileBg = if (isReviewDue) {
        theme.accent.copy(alpha = 0.08f + 0.24f * pulseFraction)
    } else {
        Color.Transparent
    }
    val tileBorder = if (isReviewDue) {
        theme.accent.copy(alpha = 0.28f + 0.68f * pulseFraction)
    } else {
        Color.Transparent
    }
    val badgeBg = if (isReviewDue) {
        lerp(theme.categoryCountBg, theme.accent, 0.25f + 0.70f * pulseFraction)
    } else {
        theme.categoryCountBg
    }
    val badgeTextColor = if (isReviewDue && pulseFraction > 0.45f) {
        theme.onAccent
    } else {
        theme.textPrimary
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(3.dp)
            .clip(tileShape)
            .background(tileBg)
            .then(
                if (isReviewDue) {
                    Modifier.border(1.5.dp, tileBorder, tileShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            Spacer(modifier = Modifier.width(10.dp))
            val badgeShape = RoundedCornerShape(theme.innerCornerRadius)
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(30.dp)
                    .clip(badgeShape)
                    .background(badgeBg)
                    .border(
                        width = 0.8.dp,
                        color = if (isReviewDue) theme.accent.copy(alpha = 0.55f) else theme.categoryCardBorder.copy(alpha = 0.6f),
                        shape = badgeShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    fontFamily = fontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeTextColor,
                    maxLines = 1,
                )
            }
        }
        if (isReviewDue) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 7.dp)
                    .size(7.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(theme.accent.copy(alpha = 0.45f + 0.55f * pulseFraction)),
            )
        }
    }
}

private data class ZikrSlideSnapshot(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val count: Int,
    val target: Int,
    val allTimeCount: Int,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ZikrCounterCard(
    state: LauncherUiState,
    onClick: () -> Unit,
    onNextClick: () -> Unit,
    onPrevClick: () -> Unit,
    onOptionsClick: () -> Unit,
    onNamazClick: (NamazBarItem) -> Unit = {},
    onNamazLongClick: (NamazBarItem) -> Unit = {},
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    val allTimePrefix = stringResource(R.string.count_label)
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 42.dp.toPx() }
    var rawDragOffset by remember { mutableFloatStateOf(0f) }
    val animatedDragOffset by animateFloatAsState(
        targetValue = rawDragOffset,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.85f),
        label = "tasbeeh_drag_offset",
    )
    var slideDirection by remember { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 112.dp)
            .animateContentSize(animationSpec = tween(200, easing = FastOutSlowInEasing))
            .clip(shape)
            .background(theme.zikrCardFill)
            .border(theme.borderWidth, theme.zikrCardBorder, shape)
            .pointerInput(swipeThresholdPx) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var isDraggingHoriz = false
                    var lastDx = 0f
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            if (isDraggingHoriz) {
                                if (lastDx <= -swipeThresholdPx) {
                                    slideDirection = 1
                                    onNextClick()
                                } else if (lastDx >= swipeThresholdPx) {
                                    slideDirection = -1
                                    onPrevClick()
                                }
                                rawDragOffset = 0f
                            }
                            break
                        }
                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        if (!isDraggingHoriz && abs(dx) > touchSlop && abs(dx) > abs(dy) * 1.15f) {
                            isDraggingHoriz = true
                        }
                        if (isDraggingHoriz) {
                            lastDx = dx
                            rawDragOffset = (dx * 0.35f).coerceIn(-68f, 68f)
                            change.consume()
                        }
                    }
                }
            }
            .testTag("zikr_counter_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 72.dp)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onOptionsClick,
                    )
                    .graphicsLayer { translationX = animatedDragOffset }
                    .padding(start = 14.dp, end = 2.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(theme.blockCornerRadius))
                    .background(theme.accent),
            )
            Spacer(modifier = Modifier.width(12.dp))
            val zikrSnapshot = remember(
                state.zikrId,
                state.zikrArabic,
                state.zikrTransliteration,
                state.zikrCount,
                state.zikrTarget,
                state.zikrAllTimeCount,
            ) {
                ZikrSlideSnapshot(
                    id = state.zikrId,
                    arabic = state.zikrArabic,
                    transliteration = state.zikrTransliteration,
                    count = state.zikrCount,
                    target = state.zikrTarget,
                    allTimeCount = state.zikrAllTimeCount,
                )
            }
            AnimatedContent(
                targetState = zikrSnapshot,
                contentKey = { it.id },
                transitionSpec = {
                    val dir = slideDirection
                    (slideInHorizontally(tween(200, easing = FastOutSlowInEasing)) { w -> dir * (w / 3) } +
                        fadeIn(tween(170, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { w -> -dir * (w / 3) } +
                            fadeOut(tween(130, easing = FastOutSlowInEasing)))
                },
                label = "tasbeeh_slide_switch",
                modifier = Modifier.weight(1f),
            ) { snap ->
                val isCurrent = snap.id == state.zikrId
                val phrase = snap.arabic
                val shownCount = if (isCurrent) state.zikrCount else snap.count
                val shownTarget = if (isCurrent) state.zikrTarget else snap.target
                val shownAllTime = if (isCurrent) state.zikrAllTimeCount else snap.allTimeCount
                val shownTranslit = snap.transliteration
                val plainLength = remember(phrase) { stripArabicDiacritics(phrase).length }
                val initialFontSize = remember(plainLength) {
                    when {
                        plainLength <= 16 -> 22.0f
                        plainLength <= 26 -> 19.0f
                        plainLength <= 44 -> 16.0f
                        else -> 14.0f
                    }
                }
                val initialMaxLines = remember(plainLength) {
                    if (plainLength > 26) 2 else 1
                }
                var tasbeehFontSizeSp by remember(snap.id, phrase, density.fontScale) {
                    mutableFloatStateOf(initialFontSize)
                }
                var tasbeehMaxLines by remember(snap.id, phrase, density.fontScale) {
                    mutableIntStateOf(initialMaxLines)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = phrase,
                            fontFamily = ArabicFontFamily,
                            fontSize = tasbeehFontSizeSp.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                            lineHeight = (tasbeehFontSizeSp * 1.3f).sp,
                            maxLines = tasbeehMaxLines,
                            softWrap = tasbeehMaxLines > 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { layoutResult ->
                                if (layoutResult.hasVisualOverflow) {
                                    val minSingleLineSp = if (tasbeehMaxLines == 1) 14.5f else 12.0f
                                    if (tasbeehFontSizeSp > minSingleLineSp) {
                                        tasbeehFontSizeSp = (tasbeehFontSizeSp - 1.25f)
                                            .coerceAtLeast(minSingleLineSp)
                                    } else if (tasbeehMaxLines < 3) {
                                        tasbeehMaxLines += 1
                                    }
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = theme.textSecondary, fontWeight = FontWeight.Medium)) {
                                        append("$allTimePrefix ")
                                    }
                                    withStyle(SpanStyle(color = theme.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                                        append(shownAllTime.toString())
                                    }
                                },
                                fontFamily = fontFamily,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                maxLines = 1,
                            )
                            if (shownTranslit.isNotBlank()) {
                                Text(
                                    text = "  \u2022  $shownTranslit",
                                    fontFamily = fontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    color = theme.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = shownCount.toString(),
                            fontFamily = fontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = theme.accent,
                            maxLines = 1,
                        )
                        Text(
                            text = " / $shownTarget",
                            fontFamily = fontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.textPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .combinedClickable(
                        onClick = onOptionsClick,
                        onLongClick = onOptionsClick,
                    )
                    .testTag("zikr_options_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_zikr_chevron),
                    tint = theme.textPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

            if (state.namazItems.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(0.8.dp)
                        .background(theme.zikrCardBorder.copy(alpha = 0.65f)),
                )
                NamazQuickBar(
                    items = state.namazItems,
                    onNamazClick = onNamazClick,
                    onNamazLongClick = onNamazLongClick,
                )
            }
        }

        // Subtle cycle progress track along the bottom edge
        val cycleProgress = (state.zikrCount.toFloat() / state.zikrTarget.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
        if (cycleProgress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(cycleProgress)
                    .height(3.dp)
                    .background(theme.accent.copy(alpha = 0.85f)),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NamazQuickBar(
    items: List<NamazBarItem>,
    onNamazClick: (NamazBarItem) -> Unit,
    onNamazLongClick: (NamazBarItem) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val pillShape = RoundedCornerShape(9.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("home_namaz_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val isMissed = !item.isCompleted && item.isPassed
            val bgColor = when {
                item.isCompleted -> theme.completedBadgeBg
                isMissed -> theme.textMuted.copy(alpha = if (theme.isLight) 0.14f else 0.10f)
                item.isUnlocked -> theme.textPrimary.copy(alpha = 0.055f)
                else -> Color.Transparent
            }
            val borderColor = when {
                item.isCompleted -> theme.completedBadgeBorder
                isMissed -> theme.pendingText.copy(alpha = if (theme.isLight) 0.58f else 0.55f)
                item.isUnlocked -> theme.accent.copy(alpha = 0.55f)
                else -> theme.zikrCardBorder.copy(alpha = 0.45f)
            }
            val nameColor = when {
                item.isCompleted -> theme.completedText
                isMissed -> theme.textMuted.copy(alpha = 0.72f)
                item.isUnlocked -> theme.textPrimary
                else -> theme.textMuted.copy(alpha = 0.68f)
            }
            val timeColor = when {
                item.isCompleted -> theme.completedText.copy(alpha = 0.88f)
                isMissed -> theme.textMuted.copy(alpha = 0.56f)
                item.isUnlocked -> theme.textSecondary
                else -> theme.textMuted.copy(alpha = 0.58f)
            }
            val statusDesc = when {
                item.isCompleted -> "completed"
                isMissed -> "missed, tap to mark"
                item.isUnlocked -> "ready to mark"
                else -> "starts at ${item.fullTime}"
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(pillShape)
                    .background(bgColor)
                    .border(
                        width = when {
                            item.isCompleted || item.isUnlocked && !isMissed -> 1.1.dp
                            isMissed -> 1.0.dp
                            else -> 0.8.dp
                        },
                        color = borderColor,
                        shape = pillShape,
                    )
                    .combinedClickable(
                        onClick = { onNamazClick(item) },
                        onLongClick = { onNamazLongClick(item) },
                    )
                    .semantics {
                        contentDescription = "${item.name} ${item.fullTime}, $statusDesc"
                    }
                    .testTag("home_namaz_${item.name.lowercase()}")
                    .padding(horizontal = 3.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (item.isCompleted) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = theme.completedText,
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Text(
                        text = item.name,
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = if (item.isCompleted || (item.isUnlocked && !isMissed)) FontWeight.Bold else FontWeight.Medium,
                        color = nameColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 13.sp,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.displayTime,
                    fontFamily = fontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = timeColor,
                    maxLines = 1,
                    softWrap = false,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FloatingMediaDeck(
    state: LauncherUiState,
    expandedWidth: androidx.compose.ui.unit.Dp,
    canScrollForward: Boolean,
    onMediaPanelClick: () -> Unit,
    onAdjustVolumeStep: (Int) -> Unit,
    onSwipeUpAction: () -> Unit,
    onPrevClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val isExpanded = state.isPlaying
    val deckHeight = 60.dp
    val collapsedSize = deckHeight

    // Fast, subtle open when playing; smooth, unhurried minimize when paused
    val widthSpec = remember(isExpanded) {
        tween<androidx.compose.ui.unit.Dp>(
            durationMillis = if (isExpanded) 220 else 320,
            easing = FastOutSlowInEasing,
        )
    }
    val animatedWidth by animateDpAsState(
        targetValue = if (isExpanded) expandedWidth else collapsedSize,
        animationSpec = widthSpec,
        label = "floating_media_width",
    )
    val animatedCorner by animateDpAsState(
        targetValue = if (isExpanded) theme.cardCornerRadius else theme.tileCornerRadius,
        animationSpec = widthSpec,
        label = "floating_media_corner",
    )
    val shape = RoundedCornerShape(animatedCorner)
    val density = LocalDensity.current
    // Deliberate, slow per-notch travel (32.dp) so users can dial volume precisely
    val stepPx = with(density) { 32.dp.toPx() }
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var isDraggingVolume by remember { mutableStateOf(false) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var lastVolumeEventTime by remember { mutableLongStateOf(0L) }
    var pointerInInfoArea by remember { mutableStateOf(false) }
    val currentOnAdjustVolumeStep by rememberUpdatedState(onAdjustVolumeStep)
    val currentOnSwipeUpAction by rememberUpdatedState(onSwipeUpAction)
    val currentSwipeUpAction by rememberUpdatedState(state.swipeUpAction)
    val currentCanScrollForward by rememberUpdatedState(canScrollForward)

    val targetVolumeFraction = (state.mediaVolumePercent / 100f).coerceIn(0f, 1f)
    val animatedVolumeFraction by animateFloatAsState(
        targetValue = targetVolumeFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "floating_media_volume_bar",
    )
    val animatedVolumePercent by animateFloatAsState(
        targetValue = state.mediaVolumePercent.toFloat().coerceIn(0f, 100f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "floating_media_volume_pct",
    )
    val animatedHudAlpha by animateFloatAsState(
        targetValue = if (isExpanded && showVolumeHud) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (showVolumeHud) 160 else 280,
            easing = FastOutSlowInEasing,
        ),
        label = "floating_media_hud_alpha",
    )
    val animatedBorderWidth by animateDpAsState(
        targetValue = when {
            !isExpanded -> 1.6.dp
            showVolumeHud -> theme.borderWidth + 0.5.dp
            else -> theme.borderWidth
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "floating_media_border_width",
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (!isExpanded || showVolumeHud) theme.accent else theme.mediaCardBorder,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "floating_media_border_color",
    )

    LaunchedEffect(lastVolumeEventTime, isDraggingVolume) {
        if (lastVolumeEventTime > 0L && !isDraggingVolume) {
            delay(1400L)
            showVolumeHud = false
        }
    }

    LaunchedEffect(isExpanded) {
        if (!isExpanded) {
            showVolumeHud = false
            isDraggingVolume = false
            dragAccum = 0f
        }
    }

    Box(
        modifier = Modifier
            .width(animatedWidth)
            .height(deckHeight)
            .shadow(
                elevation = if (theme.isLight) 10.dp else 14.dp,
                shape = shape,
                clip = false,
            )
            .clip(shape)
            .background(if (isExpanded) theme.mediaCardFill else theme.mediaPauseBg)
            .border(
                width = animatedBorderWidth,
                color = animatedBorderColor,
                shape = shape,
            )
            .pointerInput(isExpanded) {
                if (!isExpanded) return@pointerInput
                // Swallow unconsumed drags/swipes across the deck, EXCEPT upward swipes on the
                // middle info section which forward to the home screen swipe-up gesture.
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var consuming = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (change.isConsumed) continue
                        if (!consuming) {
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            val isDrawerPassThrough = pointerInInfoArea &&
                                currentSwipeUpAction == HomeGestureAction.APP_DRAWER &&
                                !currentCanScrollForward &&
                                dy < -touchSlop &&
                                abs(dy) > abs(dx) * 1.08f
                            if (isDrawerPassThrough) {
                                // Leave event unconsumed so root home swipe-up handles it.
                                break
                            }
                            if ((change.position - startPos).getDistance() > touchSlop) {
                                consuming = true
                                change.consume()
                            }
                        } else {
                            change.consume()
                        }
                    }
                }
            }
            .testTag("media_player_card"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedContent(
            targetState = isExpanded,
            contentAlignment = Alignment.CenterEnd,
            transitionSpec = {
                if (targetState) {
                    (fadeIn(tween(170, delayMillis = 45, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.94f, animationSpec = tween(200, easing = FastOutSlowInEasing))) togetherWith
                        fadeOut(tween(80, easing = FastOutSlowInEasing))
                } else {
                    (fadeIn(tween(180, delayMillis = 120, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.92f, animationSpec = tween(180, easing = FastOutSlowInEasing))) togetherWith
                        (fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.95f, animationSpec = tween(120, easing = FastOutSlowInEasing)))
                }
            },
            label = "floating_media_content",
        ) { expanded ->
            if (!expanded) {
                val playCd = stringResource(R.string.cd_play_track)
                Box(
                    modifier = Modifier
                        .size(deckHeight)
                        .semantics { contentDescription = playCd }
                        .combinedClickable(
                            onClick = onPlayPauseClick,
                            onLongClick = onMediaPanelClick,
                        )
                        .testTag("media_play_pause_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    MediaPlayIcon(tint = theme.accent)
                }
            } else {
                Box(
                    modifier = Modifier
                        .requiredWidth(expandedWidth)
                        .height(deckHeight),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val openMediaAppCd = stringResource(R.string.cd_open_media_app)
                        Box(
                            modifier = Modifier
                                .width(66.dp)
                                .fillMaxHeight()
                                .clip(
                                    RoundedCornerShape(
                                        topStart = animatedCorner,
                                        bottomStart = animatedCorner,
                                    ),
                                )
                                .pointerInput(stepPx) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            dragAccum = 0f
                                            isDraggingVolume = true
                                            showVolumeHud = true
                                            lastVolumeEventTime = System.currentTimeMillis()
                                        },
                                        onDragEnd = {
                                            dragAccum = 0f
                                            isDraggingVolume = false
                                            lastVolumeEventTime = System.currentTimeMillis()
                                        },
                                        onDragCancel = {
                                            dragAccum = 0f
                                            isDraggingVolume = false
                                            lastVolumeEventTime = System.currentTimeMillis()
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            dragAccum += dragAmount
                                            while (dragAccum <= -stepPx) {
                                                dragAccum += stepPx
                                                currentOnAdjustVolumeStep(1)
                                                lastVolumeEventTime = System.currentTimeMillis()
                                            }
                                            while (dragAccum >= stepPx) {
                                                dragAccum -= stepPx
                                                currentOnAdjustVolumeStep(-1)
                                                lastVolumeEventTime = System.currentTimeMillis()
                                            }
                                        },
                                    )
                                }
                                .clickable(onClick = onMediaPanelClick)
                                .semantics { contentDescription = openMediaAppCd }
                                .padding(start = 10.dp, end = 8.dp)
                                .testTag("media_app_icon"),
                            contentAlignment = Alignment.Center,
                        ) {
                            MediaDeckAppIcon(packageName = state.mediaPackageName)
                        }

                        Box(
                            modifier = Modifier
                                .width(1.2.dp)
                                .height(34.dp)
                                .background(theme.divider),
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(theme.innerCornerRadius))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(
                                            requireUnconsumed = false,
                                            pass = PointerEventPass.Initial,
                                        )
                                        pointerInInfoArea = true
                                        try {
                                            while (true) {
                                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                if (ev.changes.none { it.pressed }) break
                                            }
                                        } finally {
                                            pointerInInfoArea = false
                                        }
                                    }
                                }
                                .pointerInput(swipeThresholdPx) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startPos = down.position
                                        var trackingCustomSwipeUp = false
                                        var fired = false
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            if (!change.pressed) break
                                            val action = currentSwipeUpAction
                                            if (action == HomeGestureAction.APP_DRAWER || action == HomeGestureAction.NONE) {
                                                break
                                            }
                                            val dx = change.position.x - startPos.x
                                            val dy = change.position.y - startPos.y
                                            if (!trackingCustomSwipeUp) {
                                                if (dy < -touchSlop && abs(dy) > abs(dx) * 1.08f) {
                                                    trackingCustomSwipeUp = true
                                                    change.consume()
                                                } else if ((change.position - startPos).getDistance() > touchSlop) {
                                                    break
                                                }
                                            } else {
                                                change.consume()
                                                if (!fired && dy <= -swipeThresholdPx) {
                                                    fired = true
                                                    currentOnSwipeUpAction()
                                                }
                                            }
                                        }
                                    }
                                }
                                .clickable(onClick = onMediaPanelClick)
                                .semantics {
                                    contentDescription = "${state.mediaAppName}: ${state.trackTitle}"
                                }
                                .testTag("media_info_area")
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = state.mediaAppName,
                                    fontFamily = fontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Text(
                                    text = "${state.mediaVolumePercent}%",
                                    fontFamily = fontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accent.copy(alpha = 0.85f),
                                    maxLines = 1,
                                )
                            }
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = state.trackTitle,
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MediaControlButton(
                                isHighlighted = false,
                                testTag = "media_prev_button",
                                contentDescriptionText = stringResource(R.string.cd_previous_track),
                                onClick = onPrevClick,
                            ) {
                                MediaPrevIcon(tint = theme.textPrimary)
                            }
                            MediaControlButton(
                                isHighlighted = true,
                                testTag = "media_play_pause_button",
                                contentDescriptionText = stringResource(
                                    if (state.isPlaying) R.string.cd_pause_track else R.string.cd_play_track,
                                ),
                                onClick = onPlayPauseClick,
                            ) {
                                if (state.isPlaying) {
                                    MediaPauseIcon(tint = theme.textPrimary)
                                } else {
                                    MediaPlayIcon(tint = theme.textPrimary)
                                }
                            }
                            MediaControlButton(
                                isHighlighted = false,
                                testTag = "media_next_button",
                                contentDescriptionText = stringResource(R.string.cd_next_track),
                                onClick = onNextClick,
                            ) {
                                MediaNextIcon(tint = theme.textPrimary)
                            }
                        }
                    }

                    // Subtle GPU-composited full-deck volume wash while adjusting
                    if (animatedHudAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = animatedHudAlpha
                                    scaleX = animatedVolumeFraction.coerceIn(0f, 1f)
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                                .background(theme.accent.copy(alpha = 0.09f)),
                        )
                    }

                    AnimatedVisibility(
                        visible = showVolumeHud,
                        enter = fadeIn(tween(160, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.96f,
                                transformOrigin = TransformOrigin(0.5f, 1f),
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                            ),
                        exit = fadeOut(tween(260, easing = FastOutSlowInEasing)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .background(theme.inactiveTrack),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = animatedVolumeFraction.coerceIn(0f, 1f)
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                    }
                                    .background(theme.accent),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showVolumeHud,
                        enter = fadeIn(tween(150, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.86f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            ),
                        exit = fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                            scaleOut(
                                targetScale = 0.90f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                            ),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(theme.accent)
                                .padding(horizontal = 8.dp, vertical = 1.5.dp),
                        ) {
                            Text(
                                text = "VOL ${animatedVolumePercent.toInt().coerceIn(0, 100)}%",
                                fontFamily = fontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = theme.onAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaDeckAppIcon(
    packageName: String?,
) {
    val theme = LocalLauncherTheme.current
    val context = LocalContext.current
    val cachedBmp = remember(packageName) {
        packageName?.let { InstalledAppsLoader.getCachedIconBitmap(it)?.asImageBitmap() }
    }
    val bitmapState = produceState<ImageBitmap?>(initialValue = cachedBmp, packageName) {
        if (value == null && !packageName.isNullOrBlank()) {
            value = withContext(Dispatchers.IO) {
                InstalledAppsLoader.loadAppIconBitmap(context, packageName)?.asImageBitmap()
            }
        }
    }
    val bmp = bitmapState.value
    val iconShape = RoundedCornerShape(10.dp)
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(40.dp)
                .clip(iconShape),
        )
    } else {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(iconShape)
                .background(theme.dockTileBg)
                .border(0.8.dp, theme.cardBorder.copy(alpha = 0.55f), iconShape),
            contentAlignment = Alignment.Center,
        ) {
            MediaNoteIcon(tint = theme.accent)
        }
    }
}

@Composable
private fun MediaControlButton(
    isHighlighted: Boolean,
    testTag: String,
    contentDescriptionText: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val visualShape = RoundedCornerShape(theme.innerCornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                onClick = onClick,
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(visualShape)
                .background(if (isHighlighted) theme.mediaPauseBg else theme.mediaButtonBg)
                .border(
                    width = if (isHighlighted) 1.6.dp else 1.dp,
                    color = if (isHighlighted) theme.accent else theme.mediaButtonBorder,
                    shape = visualShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesAppStrip(
    favoriteApps: List<DrawerAppItem>,
    onAppClick: (DrawerAppItem) -> Unit,
    onAppLongClick: (DrawerAppItem) -> Unit,
    onAddClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .testTag("launcher_dock_bar"),
    ) {
        val spacing = 10.dp
        val tileSize = ((maxWidth - spacing * 4) / 5f).coerceIn(58.dp, 72.dp)
        val tileShape = RoundedCornerShape(theme.tileCornerRadius)

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(tileSize)
                .testTag("favorites_single_line_strip"),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(favoriteApps, key = { it.key }) { app ->
                Box(
                    modifier = Modifier
                        .size(tileSize)
                        .clip(tileShape)
                        .background(theme.dockTileBg)
                        .border(theme.borderWidth, theme.dockTileBorder, tileShape)
                        .semantics { contentDescription = app.name }
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                        )
                        .testTag("dock_${app.key}_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    AppTileIconView(
                        app = app,
                        iconSizeDp = 31.dp,
                        forceWhiteTint = true,
                    )
                }
            }

            item(key = "add_favorite_tile") {
                val addCd = stringResource(R.string.cd_add_favorite)
                Box(
                    modifier = Modifier
                        .size(tileSize)
                        .clip(tileShape)
                        .background(theme.dockTileBg)
                        .border(theme.borderWidth, theme.accent.copy(alpha = 0.55f), tileShape)
                        .semantics { contentDescription = addCd }
                        .clickable(onClick = onAddClick)
                        .testTag("dock_add_favorite_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAppStripCard(
    stripItems: List<QuickStripItem>,
    onAppClick: (DrawerAppItem) -> Unit,
    onContactClick: (QuickDialContact) -> Unit,
    onItemLongClick: () -> Unit,
    onAddClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val cardShape = RoundedCornerShape(theme.cardCornerRadius)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(cardShape)
            .background(theme.cardFill)
            .border(theme.borderWidth, theme.cardBorder, cardShape)
            .padding(horizontal = 8.dp)
            .testTag("quick_app_strip_card"),
        contentAlignment = Alignment.Center,
    ) {
        val spacing = 10.dp
        val tileSize = ((maxWidth - spacing * 4) / 5f).coerceIn(50.dp, 62.dp)
        val tileShape = RoundedCornerShape(theme.tileCornerRadius)

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(tileSize)
                .testTag("quick_app_strip_row"),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(stripItems, key = { "quick_${it.key}" }) { item ->
                when (item) {
                    is QuickStripItem.App -> {
                        val app = item.app
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .clip(tileShape)
                                .background(theme.dockTileBg)
                                .border(theme.borderWidth, theme.dockTileBorder, tileShape)
                                .semantics { contentDescription = app.name }
                                .combinedClickable(
                                    onClick = { onAppClick(app) },
                                    onLongClick = onItemLongClick,
                                )
                                .testTag("quick_strip_${app.key}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppTileIconView(
                                app = app,
                                iconSizeDp = 28.dp,
                                forceWhiteTint = true,
                            )
                        }
                    }
                    is QuickStripItem.Contact -> {
                        val contact = item.contact
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .clip(tileShape)
                                .background(theme.accent.copy(alpha = 0.16f))
                                .border(theme.borderWidth, theme.accent.copy(alpha = 0.55f), tileShape)
                                .semantics { contentDescription = "Direct call ${contact.name}" }
                                .combinedClickable(
                                    onClick = { onContactClick(contact) },
                                    onLongClick = onItemLongClick,
                                )
                                .testTag("quick_strip_contact_${contact.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            QuickContactTileGlyph(
                                name = contact.name,
                                badgeSizeDp = 17.dp,
                            )
                        }
                    }
                }
            }

            item(key = "add_quick_app_tile") {
                Box(
                    modifier = Modifier
                        .size(tileSize)
                        .clip(tileShape)
                        .background(theme.dockTileBg)
                        .border(theme.borderWidth, theme.accent.copy(alpha = 0.65f), tileShape)
                        .semantics { contentDescription = "Add quick app or contact" }
                        .clickable(onClick = onAddClick)
                        .testTag("quick_strip_add_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

internal fun sanitizePhoneNumber(rawPhone: String): String =
    rawPhone.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }

internal fun placeDirectCall(
    context: Context,
    rawPhone: String,
    forceDialerFallback: Boolean = false,
): Boolean {
    val clean = sanitizePhoneNumber(rawPhone)
    if (clean.isEmpty()) return false
    val uri = Uri.parse("tel:${Uri.encode(clean)}")
    val canDirectCall = !forceDialerFallback &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    if (canDirectCall) {
        if (launchIntentSafely(context, Intent(Intent.ACTION_CALL, uri))) {
            return true
        }
    }
    return launchIntentSafely(context, Intent(Intent.ACTION_DIAL, uri))
}

@SuppressLint("WrongConstant", "PrivateApi")
fun openNotificationPanel(context: Context) {
    val expanded = runCatching {
        val sbService = context.getSystemService("statusbar") ?: return@runCatching false
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val method = statusBarManager.getMethod("expandNotificationsPanel")
        method.invoke(sbService)
        true
    }.getOrDefault(false)
    if (!expanded) {
        launchIntentSafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
}

private fun launchIntentSafely(context: Context, intent: Intent): Boolean {
    return runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

@Preview(showBackground = true, widthDp = 392, heightDp = 820)
@Composable
private fun LauncherHomeScreenPreview() {
    NoorLauncherTheme {
        LauncherHomeScreen(state = LauncherUiState())
    }
}
