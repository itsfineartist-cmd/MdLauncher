package com.example.ui.home

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.apps.InstalledAppsLoader
import com.example.data.audio.ExternalMediaSnapshot
import com.example.data.audio.RealMediaControllerTracker
import com.example.data.backup.LauncherBackupManager
import com.example.data.local.AndroidLauncherStorage
import com.example.data.local.InMemoryLauncherStorage
import com.example.data.local.LauncherPrefsSnapshot
import com.example.data.local.LauncherStorage
import com.example.data.notifications.NoorNotificationListenerService
import com.example.data.notifications.ReviewReminderHelper
import com.example.data.reports.ImportedTaskRow
import com.example.data.sensors.CompassReading
import com.example.data.sensors.CompassSensorTracker
import com.example.data.sensors.DeviceLocationHelper
import com.example.data.prayer.AladhanPrayerTimesRepository
import com.example.data.prayer.PrayerTimesRepository
import com.example.data.prayer.buildNamazSyncKey
import com.example.data.weather.OpenMeteoWeatherRepository
import com.example.data.weather.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class ClockSystemSnapshot(
    val timeText: String = "--:--",
    val amPm: String = "",
    val dateText: String = "---",
    val nextAlarmText: String = "No alarm",
    val isSystemAlarm: Boolean = false,
    val isNotificationAccessGranted: Boolean = false,
    val currentDateKey: String = currentDateKey(),
    val currentHour: Int = 12,
    val currentMinute: Int = 0,
    val weekPercent: Int = 0,
    val weekLabel: String = "Day 1/7",
    val monthPercent: Int = 0,
    val monthLabel: String = "1/30",
    val yearPercent: Int = 0,
    val yearLabel: String = "1/365",
)

private data class WorkspaceFilterState(
    val selectedFilter: WorkspaceFilter = WorkspaceFilter.WORK,
    val selectedStatusFilter: TaskStatus? = null,
    val isStarredFilterSelected: Boolean = false,
    val selectedDueFilter: DueFilter = DueFilter.ALL_DATES,
    val selectedSortOption: TaskSortOption = TaskSortOption.NEWEST,
    val selectedMonthKey: String = currentMonthKey(),
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val selectedExpenseCategoryFilter: String = "All",
    val selectedExpenseImportanceFilter: ExpenseImportanceFilter = ExpenseImportanceFilter.ALL,
    val selectedExpenseDateFilterMillis: Long? = null,
    val selectedExpenseSortOption: ExpenseSortOption = ExpenseSortOption.DATE_NEWEST,
)

private data class DrawerUiPart(
    val filter: DrawerFilter = DrawerFilter.ALL,
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val installedApps: List<DrawerAppItem> = emptyList(),
    val dockCatalogApps: List<DrawerAppItem> = defaultDockCatalogApps(),
)

private data class WeatherStatusPart(
    val isLoading: Boolean = false,
)

sealed interface NamazToggleResult {
    data class Locked(val prayerName: String, val availableAt: String) : NamazToggleResult
    data class Toggled(val prayerName: String, val completed: Boolean) : NamazToggleResult
    data object Missing : NamazToggleResult
}

class LauncherViewModel(
    private val storage: LauncherStorage = InMemoryLauncherStorage(),
    private val weatherRepository: WeatherRepository = OpenMeteoWeatherRepository(),
    private val prayerTimesRepository: PrayerTimesRepository = AladhanPrayerTimesRepository(),
) : ViewModel() {

    private val namazSyncMutex = Mutex()

    private val clockSystemFlow = MutableStateFlow(buildClockSnapshot(use24h = false, prevAlarm = "No alarm", prevIsSystem = false))
    private val workspaceFilterFlow = MutableStateFlow(WorkspaceFilterState())
    private val drawerPartFlow = MutableStateFlow(DrawerUiPart())
    private val weatherStatusFlow = MutableStateFlow(WeatherStatusPart())
    private val compassFlow = MutableStateFlow(CompassReading(270f, "W 270\u00B0", hasSensor = false))
    private val externalMediaFlow = MutableStateFlow(ExternalMediaSnapshot())
    private val goalTimersFlow = MutableStateFlow<Map<Int, GoalTimerState>>(emptyMap())
    val goalTimers: StateFlow<Map<Int, GoalTimerState>> = goalTimersFlow
    private val goalAudioFlow = MutableStateFlow(GoalAudioPlaybackState())
    val goalAudioState: StateFlow<GoalAudioPlaybackState> = goalAudioFlow
    private val goalAudioPlayer = com.example.data.media.GoalAudioPlayer()

    private var liveServicesStarted = false
    private var isHostResumed = false
    private var lastAppsRefreshMs = 0L
    private var appContextRef: Context? = null
    private var mediaTracker: RealMediaControllerTracker? = null
    private var launcherAppsService: LauncherApps? = null
    private var launcherAppsCallback: LauncherApps.Callback? = null
    private var packageChangeReceiver: BroadcastReceiver? = null
    private var appsRefreshJob: Job? = null
    private var tickerJob: Job? = null
    private var goalTimerTickerJob: Job? = null
    private var compassJob: Job? = null
    private var externalMediaJob: Job? = null
    private var notifiedReviewKeys = mutableSetOf<String>()
    private var latestPrefsSnapshot = LauncherPrefsSnapshot()
    private val quickListMutex = Mutex()

    val uiState: StateFlow<LauncherUiState> = combine(
        storage.observeTasks(),
        storage.observePrefs(),
        clockSystemFlow,
        workspaceFilterFlow,
        drawerPartFlow,
        weatherStatusFlow,
        compassFlow,
        externalMediaFlow,
        NoorNotificationListenerService.counts,
        storage.observeQuickList(),
        storage.observeExpenses(),
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val tasks = args[0] as List<WorkspaceTask>
        val prefs = args[1] as LauncherPrefsSnapshot
        val clock = args[2] as ClockSystemSnapshot
        val wsFilter = args[3] as WorkspaceFilterState
        val drawer = args[4] as DrawerUiPart
        val weatherStatus = args[5] as WeatherStatusPart
        val compass = args[6] as CompassReading
        val extMedia = args[7] as ExternalMediaSnapshot
        val notifCounts = args[8] as com.example.data.notifications.LiveNotificationCounts
        @Suppress("UNCHECKED_CAST")
        val quickList = args[9] as List<QuickListItem>
        @Suppress("UNCHECKED_CAST")
        val expenses = args[10] as List<ExpenseEntry>

        val activeTasks = tasks.filter { !it.isCompleted && it.status != TaskStatus.DONE }
        val pendingCount = activeTasks.count { it.status == TaskStatus.PENDING }
        val waitingCount = activeTasks.count { it.status == TaskStatus.WAITING }
        val completedCount = tasks.count { it.isCompleted || it.status == TaskStatus.DONE }

        val workCount = activeTasks.count { it.category == TaskCategory.WORK }
        val homeCount = activeTasks.count { it.category == TaskCategory.PERSONAL }
        val focusCount = activeTasks.count { it.category == TaskCategory.GOALS }

        val namazGoal = tasks.firstOrNull { it.isNamazGoal() }
        val namazCfg = namazGoal?.resolvedGoalConfig()
        val namazDefaults = defaultNamazSchedule()
        val namazNames = namazCfg?.checklistItems?.takeIf { it.isNotEmpty() } ?: defaultNamazNames()
        val namazSchedulePairs = namazNames.take(5).map { name ->
            val matchedTime = namazCfg?.checklistItemTimes?.entries
                ?.firstOrNull { it.key.equals(name, ignoreCase = true) }
                ?.value
                ?: namazDefaults.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
                ?: "00:00"
            name to matchedTime
        }
        val namazBarItems = namazSchedulePairs.mapIndexed { index, (name, matchedTime) ->
            val nextTime = namazSchedulePairs.getOrNull(index + 1)?.second
            val completed = namazCfg?.checkedItems?.any { it.equals(name, ignoreCase = true) } == true
            val unlocked = isNamazUnlocked(matchedTime, clock.currentHour, clock.currentMinute)
            NamazBarItem(
                name = name,
                timeHHmm = matchedTime,
                displayTime = formatScheduledTime(matchedTime, prefs.use24HourClock, compact = true),
                fullTime = formatScheduledTime(matchedTime, prefs.use24HourClock, compact = false),
                isCompleted = completed,
                isUnlocked = unlocked,
                isPassed = unlocked && isNamazPassed(matchedTime, nextTime, clock.currentHour, clock.currentMinute),
            )
        }

        val dayMetrics = computeDayProgress(
            hour = clock.currentHour,
            minute = clock.currentMinute,
            startHour = prefs.dayStartHour,
            startMinute = prefs.dayStartMinute,
            lengthHours = prefs.dayLengthHours,
        )
        val workMetrics = computeWorkProgress(
            hour = clock.currentHour,
            minute = clock.currentMinute,
            startHour = prefs.workStartHour,
            lengthHours = prefs.workLengthHours,
        )

        val targetBearing = resolveTargetBearing(
            mode = prefs.compassTargetMode,
            lat = prefs.weatherLat,
            lon = prefs.weatherLon,
        )
        val arrowRotation = if (compass.hasSensor) {
            if (prefs.compassTargetMode == CompassTargetMode.LIVE_HEADING || targetBearing == null) {
                compass.degrees
            } else {
                ((targetBearing - compass.degrees) + 360f) % 360f
            }
        } else {
            targetBearing ?: 270f
        }
        val compassLabel = if (prefs.compassTargetMode == CompassTargetMode.LIVE_HEADING && compass.hasSensor) {
            compass.label
        } else {
            val deg = (targetBearing ?: 270f).roundToInt() % 360
            "${CompassSensorTracker.degreesToCompass(deg)} $deg\u00B0"
        }

        val mediaAppName = extMedia.appName.ifBlank { "Media Player" }
        val mediaTrackTitle = extMedia.trackTitle.ifBlank { "Tap to open music app" }
        val mediaPlaying = extMedia.isPlaying
        val useExternal = extMedia.isActive

        val todayKey = clock.currentDateKey
        val workDue = isReviewDue(
            enabled = prefs.workReviewEnabled,
            dueHour = prefs.workReviewHour,
            dueMinute = prefs.workReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastWorkReviewedDate,
            todayKey = todayKey,
        )
        val personalDue = isReviewDue(
            enabled = prefs.personalReviewEnabled,
            dueHour = prefs.personalReviewHour,
            dueMinute = prefs.personalReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastPersonalReviewedDate,
            todayKey = todayKey,
        )
        val goalsDue = isReviewDue(
            enabled = prefs.goalsReviewEnabled,
            dueHour = prefs.goalsReviewHour,
            dueMinute = prefs.goalsReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastGoalsReviewedDate,
            todayKey = todayKey,
        )

        val tasbeehCatalog = buildTasbeehCatalog(prefs.tasbeehMemories)
        val activeTasbeehIdx = tasbeehCatalog.indexOfFirst { it.id == prefs.zikrId }
            .takeIf { it >= 0 }
            ?: tasbeehCatalog.indexOfFirst {
                it.arabic == prefs.zikrArabic ||
                    stripArabicDiacritics(it.arabic) == stripArabicDiacritics(prefs.zikrArabic)
            }.takeIf { it >= 0 }
            ?: 0
        val activeTasbeeh = tasbeehCatalog.getOrNull(activeTasbeehIdx)
        val resolvedZikrId = activeTasbeeh?.id ?: prefs.zikrId
        val resolvedZikrArabic = activeTasbeeh?.arabic ?: prefs.zikrArabic
        val resolvedZikrAllTime = prefs.tasbeehMemories[resolvedZikrId]?.allTimeCount
            ?: activeTasbeeh?.allTimeCount
            ?: if (prefs.tasbeehMemories.isEmpty()) prefs.zikrLifetimeCount else 0

        LauncherUiState(
            timeText = clock.timeText,
            amPm = if (prefs.use24HourClock) "" else clock.amPm,
            dateText = clock.dateText,
            nextAlarmText = clock.nextAlarmText,
            isSystemAlarm = clock.isSystemAlarm,
            use24HourClock = prefs.use24HourClock,
            temperature = prefs.cachedTemp,
            highLowText = formatCompactHighLow(prefs.cachedHighLow),
            windText = prefs.cachedWind,
            compassHeadingText = compassLabel,
            compassDegrees = compass.degrees,
            compassArrowDegrees = arrowRotation,
            compassTargetMode = prefs.compassTargetMode,
            hasCompassSensor = compass.hasSensor,
            weatherCity = prefs.weatherCity,
            weatherLat = prefs.weatherLat,
            weatherLon = prefs.weatherLon,
            weatherCondition = prefs.cachedCondition,
            weatherCode = prefs.cachedWeatherCode,
            isWeatherLoading = weatherStatus.isLoading,
            weatherLastUpdated = prefs.cachedWeatherUpdated,
            bellCount = notifCounts.totalCount,
            mailCount = notifCounts.mailCount,
            whatsappCount = notifCounts.whatsappCount,
            isNotificationAccessGranted = clock.isNotificationAccessGranted,
            dayStartHour = prefs.dayStartHour,
            dayStartMinute = prefs.dayStartMinute,
            dayLengthHours = prefs.dayLengthHours,
            dayDurationText = dayMetrics.durationText,
            dayElapsedLabel = dayMetrics.elapsedLabel,
            dayProgressPercent = dayMetrics.percent,
            dayFilledSegments = dayMetrics.filledSegments,
            dayTotalSegments = prefs.dayLengthHours,
            workStartHour = prefs.workStartHour,
            workLengthHours = prefs.workLengthHours,
            workDurationText = workMetrics.durationText,
            workElapsedLabel = workMetrics.elapsedLabel,
            workProgressPercent = workMetrics.percent,
            workFilledSegments = workMetrics.filledSegments,
            workTotalSegments = prefs.workLengthHours,
            weekProgressPercent = clock.weekPercent,
            weekProgressLabel = clock.weekLabel,
            monthProgressPercent = clock.monthPercent,
            monthProgressLabel = clock.monthLabel,
            yearProgressPercent = clock.yearPercent,
            yearProgressLabel = clock.yearLabel,
            workCount = workCount,
            homeCount = homeCount,
            focusCount = focusCount,
            zikrId = resolvedZikrId,
            zikrArabic = resolvedZikrArabic,
            zikrTransliteration = activeTasbeeh?.transliteration ?: "",
            zikrCount = prefs.zikrCount,
            zikrTarget = prefs.zikrTarget,
            zikrAllTimeCount = resolvedZikrAllTime,
            zikrLifetimeCount = prefs.zikrLifetimeCount,
            zikrIndexNumber = activeTasbeehIdx + 1,
            zikrTotalItems = tasbeehCatalog.size,
            tasbeehMemories = prefs.tasbeehMemories,
            namazGoalId = namazGoal?.id,
            namazItems = namazBarItems,
            mediaAppName = mediaAppName,
            mediaPackageName = extMedia.packageName,
            isExternalMediaActive = useExternal,
            mediaVolumePercent = extMedia.volumePercent,
            playlistTitle = "Media Control",
            trackTitle = mediaTrackTitle,
            isPlaying = mediaPlaying,
            hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
            hasSeenStartGuide = prefs.hasSeenStartGuide,
            isPrefsLoaded = true,
            swipeUpAction = prefs.swipeUpAction,
            swipeDownAction = prefs.swipeDownAction,
            swipeLeftAction = prefs.swipeLeftAction,
            themePreset = prefs.themePreset,
            accentColorHex = prefs.accentColorHex,
            backgroundTone = prefs.backgroundTone,
            textTone = prefs.textTone,
            borderContrast = prefs.borderContrast,
            fontOption = prefs.fontOption,
            fontScale = prefs.fontScale,
            cornerRadiusDp = prefs.cornerRadiusDp,
            enabledHomeWidgets = prefs.enabledHomeWidgets,
            pendingCount = pendingCount,
            waitingCount = waitingCount,
            completedCount = completedCount,
            selectedFilter = wsFilter.selectedFilter,
            selectedStatusFilter = wsFilter.selectedStatusFilter,
            isStarredFilterSelected = wsFilter.isStarredFilterSelected,
            selectedDueFilter = wsFilter.selectedDueFilter,
            selectedSortOption = wsFilter.selectedSortOption,
            selectedMonthKey = wsFilter.selectedMonthKey,
            isSearchActive = wsFilter.isSearchActive,
            searchQuery = wsFilter.searchQuery,
            tasks = tasks,
            quickListItems = quickList,
            bossOptions = prefs.bossOptions,
            areaOptions = prefs.areaOptions,
            expenses = expenses,
            expenseCategories = prefs.expenseCategories,
            selectedExpenseCategoryFilter = wsFilter.selectedExpenseCategoryFilter,
            selectedExpenseImportanceFilter = wsFilter.selectedExpenseImportanceFilter,
            selectedExpenseDateFilterMillis = wsFilter.selectedExpenseDateFilterMillis,
            selectedExpenseSortOption = wsFilter.selectedExpenseSortOption,
            hasWorkDeletePassword = prefs.workDeletePasswordHash.isNotBlank(),
            workReviewEnabled = prefs.workReviewEnabled,
            workReviewHour = prefs.workReviewHour,
            workReviewMinute = prefs.workReviewMinute,
            personalReviewEnabled = prefs.personalReviewEnabled,
            personalReviewHour = prefs.personalReviewHour,
            personalReviewMinute = prefs.personalReviewMinute,
            goalsReviewEnabled = prefs.goalsReviewEnabled,
            goalsReviewHour = prefs.goalsReviewHour,
            goalsReviewMinute = prefs.goalsReviewMinute,
            reviewAlarmSoundEnabled = prefs.reviewAlarmSoundEnabled,
            lastWorkReviewedDate = prefs.lastWorkReviewedDate,
            lastPersonalReviewedDate = prefs.lastPersonalReviewedDate,
            lastGoalsReviewedDate = prefs.lastGoalsReviewedDate,
            isWorkReviewDue = workDue,
            isPersonalReviewDue = personalDue,
            isGoalsReviewDue = goalsDue,
            favoriteAppKeys = prefs.favoriteAppKeys,
            quickAppKeys = prefs.quickAppKeys,
            drawerFilter = drawer.filter,
            isDrawerSearchActive = drawer.isSearchActive,
            drawerSearchQuery = drawer.searchQuery,
            drawerApps = drawer.installedApps,
            dockCatalogApps = drawer.dockCatalogApps,
            recentlyUsedKeys = prefs.recentlyUsedKeys,
            quickDialContacts = prefs.quickDialContacts,
            quickLinks = prefs.quickLinks,
            widgetPanelNote = prefs.widgetPanelNote,
            enabledWidgetPanelSections = prefs.enabledWidgetPanelSections,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LauncherUiState(),
    )

    init {
        viewModelScope.launch {
            storage.observePrefs().collect { prefs ->
                val compassChanged = (HomeWidgetType.WEATHER_NOTIFS in latestPrefsSnapshot.enabledHomeWidgets) !=
                    (HomeWidgetType.WEATHER_NOTIFS in prefs.enabledHomeWidgets)
                val mediaChanged = (HomeWidgetType.MEDIA_DECK in latestPrefsSnapshot.enabledHomeWidgets) !=
                    (HomeWidgetType.MEDIA_DECK in prefs.enabledHomeWidgets)
                latestPrefsSnapshot = prefs
                if (compassChanged) {
                    updateCompassSubscription()
                }
                if (mediaChanged) {
                    updateMediaSubscription()
                }
            }
        }
        viewModelScope.launch {
            storage.ensureSeeded()
            ensureDefaultNamazGoalExists()
            processRecurringTasksIfNeeded()
            val seededTasks = storage.observeTasks().stateIn(viewModelScope).value
            applyDefaultWorkspaceStatusFilter(seededTasks)
        }
    }

    private suspend fun ensureDefaultNamazGoalExists() {
        val existingTasks = storage.observeTasks().stateIn(viewModelScope).value
        if (existingTasks.any { it.isNamazGoal() }) return
        val seed = defaultNamazGoalTask(monthKey = currentMonthKey())
        storage.insertTask(
            title = seed.title,
            category = seed.category,
            status = seed.status,
            dueLabel = seed.dueLabel,
            bossName = seed.bossName,
            areaName = seed.areaName,
            remark = seed.remark,
            recurrence = seed.recurrence,
            recurrenceDayOfWeek = seed.recurrenceDayOfWeek,
            goalType = seed.goalType,
            goalConfigJson = seed.goalConfigJson,
            monthKey = seed.monthKey,
            dueDateMillis = seed.dueDateMillis,
        )
    }

    fun startLiveServices(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (liveServicesStarted) {
            onHostResumed(appCtx)
            return
        }
        liveServicesStarted = true

        ReviewReminderHelper.ensureChannels(appCtx)
        refreshInstalledApps(appCtx, immediate = true)
        registerAppChangeListeners(appCtx)

        val tracker = RealMediaControllerTracker(appCtx)
        mediaTracker = tracker

        externalMediaJob = viewModelScope.launch {
            tracker.mediaState.collect { snap -> externalMediaFlow.value = snap }
        }

        onHostResumed(appCtx)
        refreshWeather()
        viewModelScope.launch { syncNamazTimesIfNeeded() }
    }

    fun onHostResumed(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        isHostResumed = true
        if (!liveServicesStarted) {
            startLiveServices(appCtx)
            return
        }
        refreshSystemStatus(appCtx)
        updateMediaSubscription()
        updateCompassSubscription()
        startTickerJob(appCtx)
    }

    fun onHostPaused() {
        isHostResumed = false
        tickerJob?.cancel()
        tickerJob = null
        compassJob?.cancel()
        compassJob = null
        mediaTracker?.stop()
    }

    private fun updateMediaSubscription() {
        val needMedia = isHostResumed &&
            (HomeWidgetType.MEDIA_DECK in latestPrefsSnapshot.enabledHomeWidgets)
        if (needMedia) {
            mediaTracker?.start()
        } else {
            mediaTracker?.stop()
        }
    }

    private fun updateCompassSubscription() {
        val appCtx = appContextRef
        val needCompass = isHostResumed &&
            appCtx != null &&
            (HomeWidgetType.WEATHER_NOTIFS in latestPrefsSnapshot.enabledHomeWidgets)
        if (!needCompass) {
            compassJob?.cancel()
            compassJob = null
            return
        }
        if (compassJob?.isActive == true) return
        compassJob = viewModelScope.launch {
            CompassSensorTracker.observeCompass(appCtx).collect { reading ->
                compassFlow.value = reading
            }
        }
    }

    private fun startTickerJob(appCtx: Context) {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val cal = Calendar.getInstance()
                val msIntoMinute = cal.get(Calendar.SECOND) * 1000L + cal.get(Calendar.MILLISECOND)
                val msUntilNextMinute = (60_000L - msIntoMinute + 150L).coerceIn(1_000L, 60_500L)
                delay(msUntilNextMinute)

                val state = uiState.value
                val prevClock = clockSystemFlow.value
                val alarmInfo = readNextAlarm(appCtx, state.use24HourClock, prevClock.nextAlarmText, prevClock.isSystemAlarm)
                val notifGranted = NoorNotificationListenerService.isAccessGranted(appCtx)
                val freshClock = buildClockSnapshot(
                    use24h = state.use24HourClock,
                    prevAlarm = alarmInfo.first,
                    prevIsSystem = alarmInfo.second,
                    notifGranted = notifGranted,
                )
                clockSystemFlow.value = freshClock
                checkAndTriggerReviewAlerts(appCtx, latestPrefsSnapshot, freshClock)
                if (freshClock.currentDateKey != prevClock.currentDateKey) {
                    processRecurringTasksIfNeeded()
                    syncNamazTimesIfNeeded(dateKey = freshClock.currentDateKey)
                }
            }
        }
    }

    fun refreshSystemStatus(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val state = uiState.value
        val prev = clockSystemFlow.value
        val alarmInfo = readNextAlarm(appCtx, state.use24HourClock, prev.nextAlarmText, prev.isSystemAlarm)
        val notifGranted = NoorNotificationListenerService.isAccessGranted(appCtx)
        NoorNotificationListenerService.refreshCounts(appCtx)
        val freshClock = buildClockSnapshot(
            use24h = state.use24HourClock,
            prevAlarm = alarmInfo.first,
            prevIsSystem = alarmInfo.second,
            notifGranted = notifGranted,
        )
        clockSystemFlow.value = freshClock
        mediaTracker?.refreshState()
        val nowMs = android.os.SystemClock.elapsedRealtime()
        if (drawerPartFlow.value.installedApps.isEmpty() || nowMs - lastAppsRefreshMs > 300_000L) {
            refreshInstalledApps(appCtx, immediate = false)
        }
        viewModelScope.launch {
            processRecurringTasksIfNeeded()
            syncNamazTimesIfNeeded()
            checkAndTriggerReviewAlerts(appCtx, latestPrefsSnapshot, freshClock)
        }
    }

    fun refreshInstalledApps(context: Context? = appContextRef, immediate: Boolean = false) {
        val appCtx = context?.applicationContext ?: return
        appContextRef = appCtx
        appsRefreshJob?.cancel()
        appsRefreshJob = viewModelScope.launch {
            if (!immediate) {
                delay(120L)
            }
            lastAppsRefreshMs = android.os.SystemClock.elapsedRealtime()
            val loaded = InstalledAppsLoader.loadInstalledAndCuratedApps(appCtx)
            val dockApps = defaultDockCatalogApps().map { dock ->
                val match = loaded.find { it.key == dock.key || it.id == dock.id }
                if (match != null) dock.copy(resolvedPackage = match.resolvedPackage) else dock
            }
            val current = drawerPartFlow.value
            if (current.installedApps != loaded || current.dockCatalogApps != dockApps) {
                drawerPartFlow.update { it.copy(installedApps = loaded, dockCatalogApps = dockApps) }
            }
        }
    }

    private fun registerAppChangeListeners(appCtx: Context) {
        if (launcherAppsCallback == null) {
            runCatching {
                val service = appCtx.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (service != null) {
                    val callback = object : LauncherApps.Callback() {
                        override fun onPackageRemoved(packageName: String, user: UserHandle) {
                            InstalledAppsLoader.evictIcon(packageName)
                            refreshInstalledApps(appCtx, immediate = false)
                        }

                        override fun onPackageAdded(packageName: String, user: UserHandle) {
                            InstalledAppsLoader.evictIcon(packageName)
                            refreshInstalledApps(appCtx, immediate = false)
                        }

                        override fun onPackageChanged(packageName: String, user: UserHandle) {
                            InstalledAppsLoader.evictIcon(packageName)
                            refreshInstalledApps(appCtx, immediate = false)
                        }

                        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                            packageNames.forEach { InstalledAppsLoader.evictIcon(it) }
                            refreshInstalledApps(appCtx, immediate = false)
                        }

                        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                            packageNames.forEach { InstalledAppsLoader.evictIcon(it) }
                            refreshInstalledApps(appCtx, immediate = false)
                        }
                    }
                    service.registerCallback(callback, Handler(Looper.getMainLooper()))
                    launcherAppsService = service
                    launcherAppsCallback = callback
                }
            }
        }
        // LauncherApps.Callback already reports package add/remove/change events;
        // only fall back to BroadcastReceiver if LauncherApps is unavailable.
        if (launcherAppsService == null && packageChangeReceiver == null) {
            runCatching {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        val pkg = intent?.data?.schemeSpecificPart
                        if (!pkg.isNullOrBlank()) {
                            InstalledAppsLoader.evictIcon(pkg)
                        }
                        refreshInstalledApps(appCtx, immediate = false)
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addDataScheme("package")
                }
                ContextCompat.registerReceiver(appCtx, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                packageChangeReceiver = receiver
            }
        }
    }

    // --- Zikr / Tasbeeh Counter (99-item catalog + persistent per-Tasbeeh memory) ---
    fun incrementZikrCount() {
        val current = uiState.value
        val nextCount = if (current.zikrCount + 1 > current.zikrTarget) 1 else current.zikrCount + 1
        val prevMem = current.tasbeehMemories[current.zikrId]
        val nextItemAllTime = (prevMem?.allTimeCount ?: current.zikrAllTimeCount) + 1
        val nextLifetime = current.zikrLifetimeCount + 1
        val updatedEntry = TasbeehMemoryEntry(
            id = current.zikrId,
            arabic = current.zikrArabic,
            transliteration = prevMem?.transliteration?.ifBlank { current.zikrTransliteration }
                ?: current.zikrTransliteration,
            meaning = prevMem?.meaning.orEmpty(),
            currentCount = nextCount,
            target = current.zikrTarget,
            allTimeCount = nextItemAllTime,
            isCustom = prevMem?.isCustom == true,
        )
        val nextMemories = current.tasbeehMemories + (current.zikrId to updatedEntry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = current.zikrId,
                arabic = current.zikrArabic,
                count = nextCount,
                target = current.zikrTarget,
                lifetime = nextLifetime,
                memories = nextMemories,
            )
        }
    }

    fun incrementTasbeehById(tasbeehId: String) {
        val current = uiState.value
        val catalog = buildTasbeehCatalog(current.tasbeehMemories)
        val chosen = catalog.firstOrNull { it.id == tasbeehId } ?: return
        val prevMem = current.tasbeehMemories[chosen.id]
        val target = prevMem?.target ?: chosen.target
        val prevCount = prevMem?.currentCount ?: chosen.currentCount
        val nextCount = if (prevCount + 1 > target) 1 else prevCount + 1
        val nextItemAllTime = (prevMem?.allTimeCount ?: chosen.allTimeCount) + 1
        val nextLifetime = current.zikrLifetimeCount + 1
        val updatedEntry = TasbeehMemoryEntry(
            id = chosen.id,
            arabic = chosen.arabic,
            transliteration = prevMem?.transliteration?.ifBlank { chosen.transliteration }
                ?: chosen.transliteration,
            meaning = prevMem?.meaning?.ifBlank { chosen.meaning } ?: chosen.meaning,
            currentCount = nextCount,
            target = target,
            allTimeCount = nextItemAllTime,
            isCustom = prevMem?.isCustom ?: chosen.isCustom,
        )
        val nextMemories = current.tasbeehMemories + (chosen.id to updatedEntry)
        val isActive = chosen.id == current.zikrId
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = current.zikrId,
                arabic = current.zikrArabic,
                count = if (isActive) nextCount else current.zikrCount,
                target = current.zikrTarget,
                lifetime = nextLifetime,
                memories = nextMemories,
            )
        }
    }

    fun resetZikrCount() {
        val current = uiState.value
        val prevMem = current.tasbeehMemories[current.zikrId]
        val updatedEntry = TasbeehMemoryEntry(
            id = current.zikrId,
            arabic = current.zikrArabic,
            transliteration = prevMem?.transliteration?.ifBlank { current.zikrTransliteration }
                ?: current.zikrTransliteration,
            meaning = prevMem?.meaning.orEmpty(),
            currentCount = 0,
            target = current.zikrTarget,
            allTimeCount = prevMem?.allTimeCount ?: current.zikrAllTimeCount,
            isCustom = prevMem?.isCustom == true,
        )
        val nextMemories = current.tasbeehMemories + (current.zikrId to updatedEntry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = current.zikrId,
                arabic = current.zikrArabic,
                count = 0,
                target = current.zikrTarget,
                lifetime = current.zikrLifetimeCount,
                memories = nextMemories,
            )
        }
    }

    fun resetTasbeehAllTime(tasbeehId: String = uiState.value.zikrId) {
        val current = uiState.value
        val mem = current.tasbeehMemories[tasbeehId] ?: return
        val newLifetime = (current.zikrLifetimeCount - mem.allTimeCount).coerceAtLeast(0)
        val updatedEntry = mem.copy(currentCount = 0, allTimeCount = 0)
        val nextMemories = current.tasbeehMemories + (tasbeehId to updatedEntry)
        val newActiveCount = if (tasbeehId == current.zikrId) 0 else current.zikrCount
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = current.zikrId,
                arabic = current.zikrArabic,
                count = newActiveCount,
                target = current.zikrTarget,
                lifetime = newLifetime,
                memories = nextMemories,
            )
        }
    }

    fun selectTasbeehById(tasbeehId: String) {
        val current = uiState.value
        val catalog = buildTasbeehCatalog(current.tasbeehMemories)
        val chosen = catalog.firstOrNull { it.id == tasbeehId } ?: return
        val existingMem = current.tasbeehMemories[chosen.id]
        val entry = existingMem ?: TasbeehMemoryEntry(
            id = chosen.id,
            arabic = chosen.arabic,
            transliteration = chosen.transliteration,
            meaning = chosen.meaning,
            currentCount = chosen.currentCount,
            target = chosen.target,
            allTimeCount = chosen.allTimeCount,
            isCustom = chosen.isCustom,
        )
        val nextMemories = current.tasbeehMemories + (chosen.id to entry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = chosen.id,
                arabic = chosen.arabic,
                count = entry.currentCount,
                target = entry.target,
                lifetime = current.zikrLifetimeCount,
                memories = nextMemories,
            )
        }
    }

    fun nextTasbeeh() {
        val current = uiState.value
        val catalog = buildTasbeehCatalog(current.tasbeehMemories)
        if (catalog.isEmpty()) return
        val idx = catalog.indexOfFirst { it.id == current.zikrId }.takeIf { it >= 0 } ?: 0
        val next = catalog[(idx + 1) % catalog.size]
        selectTasbeehById(next.id)
    }

    fun previousTasbeeh() {
        val current = uiState.value
        val catalog = buildTasbeehCatalog(current.tasbeehMemories)
        if (catalog.isEmpty()) return
        val idx = catalog.indexOfFirst { it.id == current.zikrId }.takeIf { it >= 0 } ?: 0
        val prev = catalog[(idx - 1 + catalog.size) % catalog.size]
        selectTasbeehById(prev.id)
    }

    fun updateActiveTasbeehTarget(target: Int) {
        val current = uiState.value
        val cleanTarget = target.coerceIn(1, 10000)
        val preservedCount = current.zikrCount.coerceAtMost(cleanTarget)
        val prevMem = current.tasbeehMemories[current.zikrId]
        val updatedEntry = TasbeehMemoryEntry(
            id = current.zikrId,
            arabic = current.zikrArabic,
            transliteration = prevMem?.transliteration?.ifBlank { current.zikrTransliteration }
                ?: current.zikrTransliteration,
            meaning = prevMem?.meaning.orEmpty(),
            currentCount = preservedCount,
            target = cleanTarget,
            allTimeCount = prevMem?.allTimeCount ?: current.zikrAllTimeCount,
            isCustom = prevMem?.isCustom == true,
        )
        val nextMemories = current.tasbeehMemories + (current.zikrId to updatedEntry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = current.zikrId,
                arabic = current.zikrArabic,
                count = preservedCount,
                target = cleanTarget,
                lifetime = current.zikrLifetimeCount,
                memories = nextMemories,
            )
        }
    }

    fun addCustomTasbeeh(arabic: String, transliteration: String = "", target: Int = uiState.value.zikrTarget) {
        val cleanArabic = arabic.trim()
        if (cleanArabic.isEmpty()) return
        val cleanTarget = target.coerceIn(1, 10000)
        val current = uiState.value
        val existingPreset = best99TasbeehCatalog().firstOrNull { it.arabic == cleanArabic }
        if (existingPreset != null) {
            selectTasbeehById(existingPreset.id)
            return
        }
        val id = findTasbeehIdByArabic(cleanArabic, current.tasbeehMemories)
        val existingMem = current.tasbeehMemories[id]
        val preservedCount = (existingMem?.currentCount ?: 0).coerceAtMost(cleanTarget)
        val entry = TasbeehMemoryEntry(
            id = id,
            arabic = cleanArabic,
            transliteration = transliteration.trim().ifBlank { existingMem?.transliteration.orEmpty() },
            meaning = existingMem?.meaning ?: "Custom Tasbeeh",
            currentCount = preservedCount,
            target = cleanTarget,
            allTimeCount = existingMem?.allTimeCount ?: 0,
            isCustom = true,
        )
        val nextMemories = current.tasbeehMemories + (id to entry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = id,
                arabic = entry.arabic,
                count = preservedCount,
                target = cleanTarget,
                lifetime = current.zikrLifetimeCount,
                memories = nextMemories,
            )
        }
    }

    fun selectZikrPhrase(arabic: String, target: Int) {
        val cleanArabic = arabic.trim()
        val current = uiState.value
        if (cleanArabic.isEmpty() || cleanArabic == current.zikrArabic) {
            updateActiveTasbeehTarget(target)
            return
        }
        val cleanTarget = target.coerceIn(1, 10000)
        val id = findTasbeehIdByArabic(cleanArabic, current.tasbeehMemories)
        val catalog = buildTasbeehCatalog(current.tasbeehMemories)
        val match = catalog.firstOrNull { it.id == id || it.arabic == cleanArabic }
        val existingMem = current.tasbeehMemories[id]
        val preservedCount = (existingMem?.currentCount ?: match?.currentCount ?: 0).coerceAtMost(cleanTarget)
        val preservedAllTime = existingMem?.allTimeCount ?: match?.allTimeCount ?: 0
        val entry = TasbeehMemoryEntry(
            id = id,
            arabic = match?.arabic ?: cleanArabic,
            transliteration = match?.transliteration ?: existingMem?.transliteration.orEmpty(),
            meaning = match?.meaning ?: existingMem?.meaning.orEmpty(),
            currentCount = preservedCount,
            target = cleanTarget,
            allTimeCount = preservedAllTime,
            isCustom = match?.isCustom ?: (best99TasbeehCatalog().none { it.id == id }),
        )
        val nextMemories = current.tasbeehMemories + (id to entry)
        viewModelScope.launch {
            storage.saveZikrState(
                zikrId = id,
                arabic = entry.arabic,
                count = preservedCount,
                target = cleanTarget,
                lifetime = current.zikrLifetimeCount,
                memories = nextMemories,
            )
        }
    }

    // --- Media Deck (Real Installed Media App Control Only) ---
    fun togglePlayPause(context: Context? = appContextRef) {
        val tracker = ensureMediaTracker(context) ?: return
        tracker.togglePlayPause()
    }

    fun nextTrack(context: Context? = appContextRef) {
        val tracker = ensureMediaTracker(context) ?: return
        tracker.skipToNext()
    }

    fun previousTrack(context: Context? = appContextRef) {
        val tracker = ensureMediaTracker(context) ?: return
        tracker.skipToPrevious()
    }

    fun adjustMediaVolumeStep(context: Context, delta: Int) {
        val tracker = ensureMediaTracker(context) ?: return
        val pct = tracker.adjustVolumeStep(delta)
        externalMediaFlow.update { it.copy(volumePercent = pct) }
    }

    fun openActiveMediaApp(context: Context): Boolean {
        val tracker = ensureMediaTracker(context) ?: return false
        return tracker.openActiveMediaApp(context)
    }

    private fun ensureMediaTracker(context: Context?): RealMediaControllerTracker? {
        mediaTracker?.let { return it }
        val appCtx = context?.applicationContext ?: appContextRef ?: return null
        appContextRef = appCtx
        return RealMediaControllerTracker(appCtx).also { mediaTracker = it }
    }

    // --- Weather & Compass ---
    fun refreshWeather() {
        val state = uiState.value
        viewModelScope.launch {
            weatherStatusFlow.value = WeatherStatusPart(isLoading = true)
            weatherRepository.fetchWeather(state.weatherLat, state.weatherLon).onSuccess { data ->
                val updated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                storage.saveWeatherSnapshot(
                    temp = data.temperature,
                    highLow = data.highLowText,
                    wind = data.windText,
                    condition = data.condition,
                    code = data.weatherCode,
                    updatedLabel = updated,
                )
            }
            weatherStatusFlow.value = WeatherStatusPart(isLoading = false)
        }
    }

    fun selectWeatherCity(city: WeatherCityOption) {
        val compactLabel = com.example.data.sensors.formatCompactLocationFromRegion(city.name, city.region)
            .ifBlank { city.name }
        viewModelScope.launch {
            storage.saveWeatherLocation(compactLabel, city.latitude, city.longitude)
            refreshWeather()
            syncNamazTimesIfNeeded(
                city = compactLabel,
                latitude = city.latitude,
                longitude = city.longitude,
            )
        }
    }

    fun syncWeatherFromDeviceLocation(context: Context) {
        viewModelScope.launch {
            weatherStatusFlow.value = WeatherStatusPart(isLoading = true)
            val resolved = DeviceLocationHelper.getLastKnownDeviceLocation(context)
            if (resolved != null) {
                storage.saveWeatherLocation(
                    city = resolved.cityName ?: "Current Location",
                    lat = resolved.latitude,
                    lon = resolved.longitude,
                )
                weatherRepository.fetchWeather(resolved.latitude, resolved.longitude).onSuccess { data ->
                    val updated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                    storage.saveWeatherSnapshot(
                        temp = data.temperature,
                        highLow = data.highLowText,
                        wind = data.windText,
                        condition = data.condition,
                        code = data.weatherCode,
                        updatedLabel = updated,
                    )
                }
                syncNamazTimesIfNeeded(
                    city = resolved.cityName ?: "Current Location",
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                )
            }
            weatherStatusFlow.value = WeatherStatusPart(isLoading = false)
        }
    }

    suspend fun searchWeatherCities(query: String): Result<List<WeatherCityOption>> {
        return weatherRepository.searchCities(query)
    }

    fun setCompassTargetMode(mode: CompassTargetMode) {
        viewModelScope.launch { storage.saveCompassTargetMode(mode) }
    }

    // --- Workspace Tasks & Monthly / Recurrence / Reviews ---
    private fun hasStarredInFilter(
        tasks: List<WorkspaceTask>,
        filter: WorkspaceFilter,
        monthKey: String,
    ): Boolean = tasks.any { task ->
        task.isStarred &&
            (task.monthKey.isBlank() || task.monthKey == monthKey) &&
            when (filter) {
                WorkspaceFilter.WORK -> task.category == TaskCategory.WORK
                WorkspaceFilter.PERSONAL -> task.category == TaskCategory.PERSONAL
                WorkspaceFilter.GOALS -> task.category == TaskCategory.GOALS
                WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> false
            }
    }

    fun applyDefaultWorkspaceStatusFilter(tasksOverride: List<WorkspaceTask>? = null) {
        val tasks = tasksOverride ?: uiState.value.tasks
        workspaceFilterFlow.update { curr ->
            val showStarred = hasStarredInFilter(tasks, curr.selectedFilter, curr.selectedMonthKey)
            curr.copy(
                isStarredFilterSelected = showStarred,
                selectedStatusFilter = null,
            )
        }
    }

    fun selectWorkspaceFilter(filter: WorkspaceFilter) {
        val tasks = uiState.value.tasks
        workspaceFilterFlow.update { curr ->
            val showStarred = hasStarredInFilter(tasks, filter, curr.selectedMonthKey)
            curr.copy(
                selectedFilter = filter,
                isStarredFilterSelected = showStarred,
                selectedStatusFilter = null,
            )
        }
    }

    fun selectStarredFilter() {
        workspaceFilterFlow.update { curr ->
            curr.copy(
                isStarredFilterSelected = true,
                selectedStatusFilter = null,
            )
        }
    }

    fun selectStatusFilter(status: TaskStatus?) {
        workspaceFilterFlow.update { curr ->
            val nextStatus = if (!curr.isStarredFilterSelected && curr.selectedStatusFilter == status) {
                null
            } else {
                status
            }
            curr.copy(
                isStarredFilterSelected = false,
                selectedStatusFilter = nextStatus,
            )
        }
    }

    fun toggleTaskStar(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId } ?: return
        val updated = task.copy(isStarred = !task.isStarred)
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun selectSortOption(option: TaskSortOption) {
        workspaceFilterFlow.update { it.copy(selectedSortOption = option) }
    }

    fun cycleDueFilter() {
        workspaceFilterFlow.update { curr ->
            val values = DueFilter.entries
            val next = values[(values.indexOf(curr.selectedDueFilter) + 1) % values.size]
            curr.copy(selectedDueFilter = next)
        }
    }

    fun shiftSelectedMonth(deltaMonths: Int) {
        workspaceFilterFlow.update { curr ->
            val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
            val cal = Calendar.getInstance()
            runCatching {
                val parsed = sdf.parse(curr.selectedMonthKey)
                if (parsed != null) cal.time = parsed
            }
            cal.add(Calendar.MONTH, deltaMonths)
            curr.copy(selectedMonthKey = sdf.format(cal.time))
        }
    }

    fun toggleSearch() {
        workspaceFilterFlow.update { curr ->
            val next = !curr.isSearchActive
            curr.copy(isSearchActive = next, searchQuery = if (!next) "" else curr.searchQuery)
        }
    }

    fun updateSearchQuery(query: String) {
        workspaceFilterFlow.update { it.copy(searchQuery = query) }
    }

    fun toggleTaskCompletion(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId } ?: return
        if (task.category == TaskCategory.GOALS) {
            val today = currentDateKey()
            val cfg = task.resolvedGoalConfig()
            val nextDone = !(task.isCompleted || task.status == TaskStatus.DONE)
            val updatedCfg = when (cfg.mode) {
                GoalTrackingMode.CHECKLIST -> {
                    val nextChecked = if (nextDone) cfg.checklistItems else emptyList()
                    cfg.copy(checkedItems = nextChecked, lastProgressDate = today)
                }
                GoalTrackingMode.QUANTITY -> {
                    val nextVal = if (nextDone) cfg.targetValue.coerceAtLeast(1f) else 0f
                    cfg.copy(currentValue = nextVal, lastProgressDate = today)
                }
                GoalTrackingMode.DURATION_DISTANCE -> {
                    cfg.copy(
                        loggedDistanceKm = if (nextDone) cfg.targetDistanceKm else 0f,
                        loggedDurationMin = if (nextDone) cfg.targetDurationMin else 0,
                        lastProgressDate = today,
                    )
                }
                GoalTrackingMode.QUIT_HABIT -> cfg.copy(
                    cleanCheckedToday = nextDone,
                    lastProgressDate = today,
                )
                GoalTrackingMode.SIMPLE_HABIT -> cfg.copy(lastProgressDate = today)
            }
            val pct = updatedCfg.progressPercent(fallbackDone = nextDone)
            val withHistory = applyDailyHistoryAndStreak(updatedCfg, today, pct, nextDone)
            val finalTask = task.copy(
                goalConfigJson = GoalConfigCodec.encode(withHistory),
                isCompleted = nextDone,
                status = if (nextDone) TaskStatus.DONE else TaskStatus.PENDING,
            )
            viewModelScope.launch { storage.updateTask(finalTask) }
            return
        }
        val nextDone = !task.isCompleted
        val updated = task.copy(
            isCompleted = nextDone,
            status = if (nextDone) TaskStatus.DONE else TaskStatus.PENDING,
        )
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun toggleTaskStatus(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId } ?: return
        // Goals never have Waiting status — strictly Pending or Done.
        if (task.category == TaskCategory.GOALS) {
            toggleTaskCompletion(taskId)
            return
        }
        // Status pill toggles strictly between Pending and Waiting.
        // Completing a task is done via the checkbox.
        val nextStatus = when (task.status) {
            TaskStatus.PENDING -> TaskStatus.WAITING
            TaskStatus.WAITING -> TaskStatus.PENDING
            TaskStatus.DONE -> TaskStatus.PENDING
        }
        val updated = task.copy(
            status = nextStatus,
            isCompleted = false,
        )
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun addTask(
        title: String,
        category: TaskCategory,
        status: TaskStatus = TaskStatus.PENDING,
        dueLabel: String = "Today",
        bossName: String = "",
        areaName: String = "",
        remark: String = "",
        recurrence: TaskRecurrence = TaskRecurrence.ONCE,
        recurrenceDayOfWeek: Int? = null,
        goalType: GoalType? = null,
        goalConfigJson: String = "",
        monthKey: String = uiState.value.selectedMonthKey,
        dueDateMillis: Long? = null,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val safeStatus = if (status == TaskStatus.DONE || (category == TaskCategory.GOALS && status == TaskStatus.WAITING)) {
            TaskStatus.PENDING
        } else {
            status
        }
        viewModelScope.launch {
            storage.insertTask(
                title = cleanTitle,
                category = category,
                status = safeStatus,
                dueLabel = dueLabel.ifBlank { "Today" },
                bossName = bossName.trim(),
                areaName = areaName.trim(),
                remark = remark.trim(),
                recurrence = recurrence,
                recurrenceDayOfWeek = recurrenceDayOfWeek,
                goalType = goalType,
                goalConfigJson = goalConfigJson,
                monthKey = monthKey.ifBlank { currentMonthKey() },
                dueDateMillis = dueDateMillis,
            )
        }
    }

    fun addGoal(
        title: String,
        goalType: GoalType,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int? = null,
        remark: String = "",
        config: GoalConfig,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val today = currentDateKey()
        val normalizedCfg = config.copy(lastProgressDate = today)
        val encoded = GoalConfigCodec.encode(normalizedCfg)
        addTask(
            title = cleanTitle,
            category = TaskCategory.GOALS,
            status = TaskStatus.PENDING,
            dueLabel = when (recurrence) {
                TaskRecurrence.DAILY -> "Daily"
                TaskRecurrence.WEEKLY -> "Weekly"
                TaskRecurrence.MONTHLY -> "Monthly"
                TaskRecurrence.ONCE -> "Today"
            },
            remark = remark,
            recurrence = recurrence,
            recurrenceDayOfWeek = recurrenceDayOfWeek,
            goalType = goalType,
            goalConfigJson = encoded,
            monthKey = currentMonthKey(),
        )
    }

    fun updateGoal(
        taskId: Int,
        title: String,
        goalType: GoalType,
        recurrence: TaskRecurrence,
        recurrenceDayOfWeek: Int? = null,
        remark: String = "",
        config: GoalConfig,
    ) {
        val existing = uiState.value.tasks.find { it.id == taskId } ?: return
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val today = currentDateKey()
        val safeCfg = config.copy(lastProgressDate = config.lastProgressDate.ifBlank { today })
        val fallbackDone = if (safeCfg.mode == GoalTrackingMode.SIMPLE_HABIT) existing.isCompleted else false
        val done = safeCfg.isGoalCompleted(fallbackDone = fallbackDone)
        val pct = safeCfg.progressPercent(fallbackDone = done)
        val withHistory = applyDailyHistoryAndStreak(safeCfg, today, pct, done)
        val updated = existing.copy(
            title = cleanTitle,
            goalType = goalType,
            recurrence = recurrence,
            recurrenceDayOfWeek = if (recurrence == TaskRecurrence.WEEKLY) recurrenceDayOfWeek else null,
            dueLabel = when (recurrence) {
                TaskRecurrence.DAILY -> "Daily"
                TaskRecurrence.WEEKLY -> "Weekly"
                TaskRecurrence.MONTHLY -> "Monthly"
                TaskRecurrence.ONCE -> existing.dueLabel.ifBlank { "Today" }
            },
            remark = remark.trim(),
            goalConfigJson = GoalConfigCodec.encode(withHistory),
            isCompleted = done,
            status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
        )
        updateTask(updated)
    }

    fun toggleGoalChecklistItem(taskId: Int, itemName: String) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val nextChecked = if (itemName in cfg.checkedItems) {
            cfg.checkedItems.filterNot { it == itemName }
        } else {
            (cfg.checkedItems + itemName).distinct()
        }
        val nextCfg = cfg.copy(checkedItems = nextChecked, lastProgressDate = today)
        persistGoalConfigUpdate(task, nextCfg, today)
    }

    fun toggleNamazPrayer(
        prayerName: String,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        currentMinute: Int = Calendar.getInstance().get(Calendar.MINUTE),
    ): NamazToggleResult {
        val task = uiState.value.tasks.firstOrNull { it.isNamazGoal() } ?: return NamazToggleResult.Missing
        val cfg = task.resolvedGoalConfig()
        val matchedName = cfg.checklistItems.firstOrNull { it.equals(prayerName, ignoreCase = true) } ?: prayerName
        val defaults = defaultNamazSchedule()
        val scheduledTime = cfg.checklistItemTimes.entries
            .firstOrNull { it.key.equals(matchedName, ignoreCase = true) }
            ?.value
            ?: defaults.entries.firstOrNull { it.key.equals(matchedName, ignoreCase = true) }?.value
            ?: "00:00"
        val use24h = uiState.value.use24HourClock

        if (!isNamazUnlocked(scheduledTime, currentHour, currentMinute)) {
            return NamazToggleResult.Locked(
                prayerName = matchedName,
                availableAt = formatScheduledTime(scheduledTime, use24h, compact = false),
            )
        }
        val wasChecked = cfg.checkedItems.any { it.equals(matchedName, ignoreCase = true) }
        toggleGoalChecklistItem(task.id, matchedName)
        return NamazToggleResult.Toggled(prayerName = matchedName, completed = !wasChecked)
    }

    fun updateNamazTime(prayerName: String, hour: Int, minute: Int) {
        val task = uiState.value.tasks.firstOrNull { it.isNamazGoal() } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val matchedName = cfg.checklistItems.firstOrNull { it.equals(prayerName, ignoreCase = true) } ?: prayerName
        val formatted = formatTimeHHmm(hour, minute)
        val mergedTimes = defaultNamazSchedule().toMutableMap().apply {
            putAll(cfg.checklistItemTimes)
            put(matchedName, formatted)
        }
        val nextCfg = cfg.copy(checklistItemTimes = mergedTimes, lastProgressDate = today)
        persistGoalConfigUpdate(task, nextCfg, today)
        // Lock today's sync key for this city so a later resume won't overwrite the user's manual edit today
        val prefs = latestPrefsSnapshot
        val syncKey = buildNamazSyncKey(today, prefs.weatherCity, prefs.weatherLat, prefs.weatherLon)
        viewModelScope.launch { storage.saveLastNamazSyncKey(syncKey) }
    }

    internal suspend fun syncNamazTimesIfNeeded(
        city: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        dateKey: String = currentDateKey(),
    ): Boolean = namazSyncMutex.withLock {
        val prefs = storage.observePrefs().first()
        val resolvedCity = city ?: prefs.weatherCity
        val resolvedLat = latitude ?: prefs.weatherLat
        val resolvedLon = longitude ?: prefs.weatherLon
        val targetKey = buildNamazSyncKey(dateKey, resolvedCity, resolvedLat, resolvedLon)
        if (prefs.lastNamazSyncKey == targetKey) return@withLock false

        val fetched = prayerTimesRepository.fetchDailyPrayerTimes(
            latitude = resolvedLat,
            longitude = resolvedLon,
            dateKey = dateKey,
        ).getOrNull() ?: return@withLock false

        ensureDefaultNamazGoalExists()
        val currentTasks = storage.observeTasks().first()
        val namazTask = currentTasks.firstOrNull { it.isNamazGoal() } ?: return@withLock false
        val cfg = namazTask.resolvedGoalConfig()
        val mergedTimes = defaultNamazSchedule().toMutableMap().apply {
            putAll(cfg.checklistItemTimes)
            putAll(fetched)
        }
        val nextCfg = cfg.copy(checklistItemTimes = mergedTimes)
        storage.updateTask(
            namazTask.copy(goalConfigJson = GoalConfigCodec.encode(nextCfg)),
        )
        storage.saveLastNamazSyncKey(targetKey)
        true
    }

    fun adjustGoalQuantity(taskId: Int, delta: Float) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val nextVal = (cfg.currentValue + delta).coerceAtLeast(0f)
        val nextCfg = cfg.copy(currentValue = nextVal, lastProgressDate = today)
        persistGoalConfigUpdate(task, nextCfg, today)
    }

    fun setGoalQuantity(taskId: Int, value: Float) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val nextCfg = cfg.copy(currentValue = value.coerceAtLeast(0f), lastProgressDate = today)
        persistGoalConfigUpdate(task, nextCfg, today)
    }

    fun logGoalDistanceTime(taskId: Int, addKm: Float, addMin: Int, note: String = "") {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val nextKm = (cfg.loggedDistanceKm + addKm.coerceAtLeast(0f))
        val nextMin = (cfg.loggedDurationMin + addMin.coerceAtLeast(0))
        val nextCfg = cfg.copy(
            loggedDistanceKm = nextKm,
            loggedDurationMin = nextMin,
            lastProgressDate = today,
        )
        val cleanNote = note.trim()
        val withRemark = if (cleanNote.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val entryText = buildString {
                if (addKm > 0f) append("${formatGoalNumber(addKm)} km")
                if (addKm > 0f && addMin > 0) append(" \u2022 ")
                if (addMin > 0) append("${addMin} min")
                append(" \u2014 $cleanNote")
            }
            task.copy(
                remark = entryText,
                remarkHistory = listOf(TaskRemarkEntry(entryText, now)) + task.resolvedRemarkHistory(),
            )
        } else {
            task
        }
        persistGoalConfigUpdate(withRemark, nextCfg, today)
    }

    fun toggleGoalCleanToday(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val cfg = task.resolvedGoalConfig()
        val nextClean = !cfg.cleanCheckedToday
        val nextCfg = cfg.copy(
            cleanCheckedToday = nextClean,
            quitStartMillis = if (cfg.quitStartMillis <= 0L) System.currentTimeMillis() else cfg.quitStartMillis,
            lastProgressDate = today,
        )
        persistGoalConfigUpdate(task, nextCfg, today)
    }

    fun logGoalUrge(
        taskId: Int,
        trigger: String,
        intensity: Int,
        resisted: Boolean,
        note: String = "",
    ) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val today = currentDateKey()
        val now = System.currentTimeMillis()
        val cfg = task.resolvedGoalConfig()
        val entry = GoalUrgeEntry(
            timestampMillis = now,
            trigger = trigger.trim().ifBlank { "Stress" },
            intensity = intensity.coerceIn(1, 5),
            resisted = resisted,
            note = note.trim(),
        )
        val updatedHistory = (listOf(entry) + cfg.urgeHistory).take(40)
        val nextCfg = if (resisted) {
            cfg.copy(
                urgeHistory = updatedHistory,
                lastProgressDate = today,
            )
        } else {
            cfg.copy(
                urgeHistory = updatedHistory,
                quitStartMillis = now,
                slipCount = cfg.slipCount + 1,
                cleanCheckedToday = false,
                streakDays = 0,
                lastProgressDate = today,
            )
        }
        val summaryRemark = if (resisted) {
            "Resisted urge (${entry.trigger}, ${entry.intensity}/5)"
        } else {
            "Logged slip (${entry.trigger}, ${entry.intensity}/5)"
        }
        val withRemark = task.copy(
            remark = if (entry.note.isNotBlank()) "$summaryRemark: ${entry.note}" else summaryRemark,
            remarkHistory = listOf(
                TaskRemarkEntry(
                    text = if (entry.note.isNotBlank()) "$summaryRemark: ${entry.note}" else summaryRemark,
                    timestampMillis = now,
                ),
            ) + task.resolvedRemarkHistory(),
        )
        persistGoalConfigUpdate(withRemark, nextCfg, today)
    }

    fun updateGoalCustomLabel(taskId: Int, label: String) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val cfg = task.resolvedGoalConfig()
        val nextCfg = cfg.copy(customLabel = label.trim())
        val updated = task.copy(goalConfigJson = GoalConfigCodec.encode(nextCfg))
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun startOrPauseGoalTimer(taskId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val targetSeconds = task.resolvedGoalConfig().timerTargetSeconds()
        val currentMap = goalTimersFlow.value
        val existing = currentMap[taskId]

        val next = when {
            existing == null -> {
                if (targetSeconds <= 0) return
                GoalTimerState(
                    totalSeconds = targetSeconds,
                    remainingSeconds = targetSeconds,
                    isRunning = true,
                    endTimeMillis = nowMillis + targetSeconds * 1000L,
                    isFinished = false,
                )
            }
            existing.isRunning -> {
                val left = ((existing.endTimeMillis - nowMillis + 999L) / 1000L)
                    .toInt()
                    .coerceIn(0, existing.totalSeconds)
                existing.copy(
                    remainingSeconds = left,
                    isRunning = false,
                    endTimeMillis = 0L,
                    isFinished = left == 0,
                )
            }
            existing.isFinished || existing.remainingSeconds <= 0 -> {
                val total = if (targetSeconds > 0) targetSeconds else existing.totalSeconds
                if (total <= 0) return
                GoalTimerState(
                    totalSeconds = total,
                    remainingSeconds = total,
                    isRunning = true,
                    endTimeMillis = nowMillis + total * 1000L,
                    isFinished = false,
                )
            }
            else -> {
                existing.copy(
                    isRunning = true,
                    endTimeMillis = nowMillis + existing.remainingSeconds * 1000L,
                    isFinished = false,
                )
            }
        }
        goalTimersFlow.value = currentMap + (taskId to next)
        ensureGoalTimerTicker()
    }

    fun resetGoalTimer(taskId: Int) {
        val currentMap = goalTimersFlow.value
        if (taskId !in currentMap) return
        goalTimersFlow.value = currentMap - taskId
        if (goalTimersFlow.value.values.none { it.isRunning }) {
            goalTimerTickerJob?.cancel()
            goalTimerTickerJob = null
        }
    }

    fun tickGoalTimers(nowMillis: Long = System.currentTimeMillis()) {
        val currentMap = goalTimersFlow.value
        if (currentMap.isEmpty()) return
        var anyChanged = false
        var anyRunning = false
        val updated = currentMap.mapValues { (_, timer) ->
            if (!timer.isRunning) {
                timer
            } else {
                val left = ((timer.endTimeMillis - nowMillis + 999L) / 1000L)
                    .toInt()
                    .coerceIn(0, timer.totalSeconds)
                if (left == 0) {
                    anyChanged = true
                    timer.copy(
                        remainingSeconds = 0,
                        isRunning = false,
                        endTimeMillis = 0L,
                        isFinished = true,
                    )
                } else {
                    anyRunning = true
                    if (left != timer.remainingSeconds) {
                        anyChanged = true
                        timer.copy(remainingSeconds = left)
                    } else {
                        timer
                    }
                }
            }
        }
        if (anyChanged) {
            goalTimersFlow.value = updated
        }
        if (!anyRunning) {
            goalTimerTickerJob?.cancel()
            goalTimerTickerJob = null
        }
    }

    fun completeGoalFromTimer(taskId: Int, nowMillis: Long = System.currentTimeMillis()) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val timer = goalTimersFlow.value[taskId]
        val cfg = task.resolvedGoalConfig()

        val elapsedSeconds = if (timer != null && timer.totalSeconds > 0) {
            val left = if (timer.isRunning) {
                ((timer.endTimeMillis - nowMillis + 999L) / 1000L).toInt().coerceIn(0, timer.totalSeconds)
            } else {
                timer.remainingSeconds
            }
            if (timer.isFinished || left == 0) timer.totalSeconds else (timer.totalSeconds - left).coerceAtLeast(60)
        } else {
            cfg.timerTargetSeconds()
        }
        val elapsedMinutes = ((elapsedSeconds + 59) / 60).coerceAtLeast(1)

        when (cfg.mode) {
            GoalTrackingMode.DURATION_DISTANCE -> {
                logGoalDistanceTime(taskId, addKm = 0f, addMin = elapsedMinutes, note = "Timer completed")
            }
            GoalTrackingMode.QUIT_HABIT -> {
                if (!cfg.cleanCheckedToday) {
                    toggleGoalCleanToday(taskId)
                }
            }
            else -> {
                if (!task.isCompleted) {
                    toggleTaskCompletion(taskId)
                }
            }
        }
        resetGoalTimer(taskId)
    }

    private fun ensureGoalTimerTicker() {
        if (goalTimerTickerJob?.isActive == true) return
        if (goalTimersFlow.value.values.none { it.isRunning }) return
        goalTimerTickerJob = viewModelScope.launch {
            while (goalTimersFlow.value.values.any { it.isRunning }) {
                delay(1_000L)
                tickGoalTimers(System.currentTimeMillis())
            }
        }
    }

    fun addGoalAudioTracks(taskId: Int, tracks: List<GoalAudioTrack>) {
        if (tracks.isEmpty()) return
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val cfg = task.resolvedGoalConfig()
        val existingUris = cfg.audioPlaylist.map { it.uri }.toSet()
        val newUnique = tracks
            .filter { it.uri.isNotBlank() && it.uri !in existingUris }
            .distinctBy { it.uri }
        if (newUnique.isEmpty()) return
        val merged = cfg.audioPlaylist + newUnique
        val nextCfg = cfg.copy(
            audioPlaylist = merged,
            currentTrackIndex = cfg.currentTrackIndex.coerceIn(0, (merged.size - 1).coerceAtLeast(0)),
        )
        val updated = task.copy(goalConfigJson = GoalConfigCodec.encode(nextCfg))
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun removeGoalAudioTrack(taskId: Int, uri: String) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val cfg = task.resolvedGoalConfig()
        val removedIndex = cfg.audioPlaylist.indexOfFirst { it.uri == uri }
        if (removedIndex < 0) return
        val remaining = cfg.audioPlaylist.filterNot { it.uri == uri }
        val nextIdx = if (remaining.isEmpty()) 0 else cfg.currentTrackIndex.coerceIn(0, remaining.size - 1)
        val nextCfg = cfg.copy(audioPlaylist = remaining, currentTrackIndex = nextIdx)
        val updated = task.copy(goalConfigJson = GoalConfigCodec.encode(nextCfg))
        viewModelScope.launch { storage.updateTask(updated) }

        val playback = goalAudioFlow.value
        if (playback.activeTaskId == taskId) {
            if (remaining.isEmpty()) {
                goalAudioPlayer.stop()
                goalAudioFlow.value = GoalAudioPlaybackState()
            } else if (removedIndex == playback.trackIndex) {
                goalAudioPlayer.stop()
                goalAudioFlow.value = GoalAudioPlaybackState(
                    activeTaskId = taskId,
                    trackIndex = nextIdx,
                    isPlaying = false,
                )
            }
        }
    }

    fun toggleGoalAudioPlayPause(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val cfg = task.resolvedGoalConfig()
        if (cfg.audioPlaylist.isEmpty()) return
        val playback = goalAudioFlow.value
        val safeIdx = cfg.currentTrackIndex.coerceIn(0, cfg.audioPlaylist.size - 1)

        if (playback.activeTaskId == taskId && playback.isPlaying) {
            goalAudioPlayer.pause()
            goalAudioFlow.value = playback.copy(isPlaying = false, errorMessage = null)
            return
        }

        val track = cfg.audioPlaylist[safeIdx]
        val ctx = appContextRef
        if (ctx != null) {
            val isResumingSame = playback.activeTaskId == taskId && playback.trackIndex == safeIdx && !playback.isPlaying
            if (isResumingSame) {
                goalAudioPlayer.resume(
                    context = ctx,
                    uriString = track.uri,
                    onCompleted = { nextGoalAudioTrack(taskId, forcePlay = true) },
                    onError = { msg ->
                        goalAudioFlow.value = goalAudioFlow.value.copy(isPlaying = false, errorMessage = msg)
                    },
                )
            } else {
                goalAudioPlayer.play(
                    context = ctx,
                    uriString = track.uri,
                    onCompleted = { nextGoalAudioTrack(taskId, forcePlay = true) },
                    onError = { msg ->
                        goalAudioFlow.value = goalAudioFlow.value.copy(isPlaying = false, errorMessage = msg)
                    },
                )
            }
        }
        goalAudioFlow.value = GoalAudioPlaybackState(
            activeTaskId = taskId,
            trackIndex = safeIdx,
            isPlaying = true,
            errorMessage = null,
        )
    }

    fun nextGoalAudioTrack(taskId: Int, forcePlay: Boolean = false) {
        shiftGoalAudioTrack(taskId, delta = 1, forcePlay = forcePlay)
    }

    fun previousGoalAudioTrack(taskId: Int) {
        shiftGoalAudioTrack(taskId, delta = -1, forcePlay = false)
    }

    private fun shiftGoalAudioTrack(taskId: Int, delta: Int, forcePlay: Boolean) {
        val task = uiState.value.tasks.find { it.id == taskId && it.category == TaskCategory.GOALS } ?: return
        val cfg = task.resolvedGoalConfig()
        val count = cfg.audioPlaylist.size
        if (count == 0) return

        val curIdx = cfg.currentTrackIndex.coerceIn(0, count - 1)
        val nextIdx = ((curIdx + delta) % count + count) % count
        val nextCfg = cfg.copy(currentTrackIndex = nextIdx)
        val updated = task.copy(goalConfigJson = GoalConfigCodec.encode(nextCfg))
        viewModelScope.launch { storage.updateTask(updated) }

        val shouldPlay = forcePlay || (goalAudioFlow.value.activeTaskId == taskId && goalAudioFlow.value.isPlaying)
        val nextTrack = cfg.audioPlaylist[nextIdx]
        val ctx = appContextRef
        if (shouldPlay && ctx != null) {
            goalAudioPlayer.play(
                context = ctx,
                uriString = nextTrack.uri,
                onCompleted = { nextGoalAudioTrack(taskId, forcePlay = true) },
                onError = { msg ->
                    goalAudioFlow.value = goalAudioFlow.value.copy(isPlaying = false, errorMessage = msg)
                },
            )
        } else if (goalAudioFlow.value.activeTaskId == taskId && !shouldPlay) {
            goalAudioPlayer.stop()
        }
        goalAudioFlow.value = GoalAudioPlaybackState(
            activeTaskId = taskId,
            trackIndex = nextIdx,
            isPlaying = shouldPlay,
            errorMessage = null,
        )
    }

    fun clearGoalAudioError() {
        goalAudioFlow.value = goalAudioFlow.value.copy(errorMessage = null)
    }

    private fun persistGoalConfigUpdate(task: WorkspaceTask, newConfig: GoalConfig, todayKey: String) {
        val fallbackDone = if (newConfig.mode == GoalTrackingMode.SIMPLE_HABIT) task.isCompleted else false
        val done = newConfig.isGoalCompleted(fallbackDone = fallbackDone)
        val pct = newConfig.progressPercent(fallbackDone = done)
        val withHistory = applyDailyHistoryAndStreak(newConfig, todayKey, pct, done)
        val finalTask = task.copy(
            goalConfigJson = GoalConfigCodec.encode(withHistory),
            isCompleted = done,
            status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
        )
        viewModelScope.launch { storage.updateTask(finalTask) }
    }

    private fun applyDailyHistoryAndStreak(
        config: GoalConfig,
        todayKey: String,
        todayPercent: Int,
        todayDone: Boolean,
    ): GoalConfig {
        val nextHistory = config.historyMap.toMutableMap().apply {
            put(todayKey, todayPercent.coerceIn(0, 100))
        }
        val computedStreak = computeCurrentStreak(nextHistory, todayKey, todayDone)
        val best = maxOf(config.bestStreakDays, computedStreak)
        return config.copy(
            historyMap = nextHistory,
            streakDays = computedStreak,
            bestStreakDays = best,
            lastProgressDate = todayKey,
        )
    }

    private fun computeCurrentStreak(
        history: Map<String, Int>,
        todayKey: String,
        todayDone: Boolean,
    ): Int {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        runCatching {
            val parsed = sdf.parse(todayKey)
            if (parsed != null) cal.time = parsed
        }
        if (!todayDone) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        for (i in 0 until 365) {
            val key = sdf.format(cal.time)
            if ((history[key] ?: 0) >= 100) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else {
                break
            }
        }
        return streak
    }

    fun updateTask(task: WorkspaceTask) {
        val prev = uiState.value.tasks.find { it.id == task.id }
        val cleanRemark = task.remark.trim()
        val baseHistory = if (task.remarkHistory.isNotEmpty()) {
            task.remarkHistory
        } else {
            prev?.resolvedRemarkHistory().orEmpty()
        }
        val updatedHistory = if (cleanRemark.isNotEmpty() && cleanRemark != prev?.latestRemarkText()) {
            listOf(TaskRemarkEntry(text = cleanRemark, timestampMillis = System.currentTimeMillis())) + baseHistory
        } else {
            baseHistory
        }
        val finalTask = task.copy(remark = cleanRemark, remarkHistory = updatedHistory)
        viewModelScope.launch { storage.updateTask(finalTask) }
    }

    fun addTaskRemark(taskId: Int, remarkText: String) {
        val clean = remarkText.trim()
        if (clean.isEmpty()) return
        val task = uiState.value.tasks.find { it.id == taskId } ?: return
        val now = System.currentTimeMillis()
        val baseHistory = task.resolvedRemarkHistory()
        val nextHistory = listOf(TaskRemarkEntry(text = clean, timestampMillis = now)) + baseHistory
        val updated = task.copy(
            remark = clean,
            remarkHistory = nextHistory,
        )
        viewModelScope.launch { storage.updateTask(updated) }
    }

    fun deleteTask(taskId: Int) {
        val task = uiState.value.tasks.find { it.id == taskId } ?: return
        // Personal & Goal tasks delete without password verification; Work tasks require password
        if (task.category == TaskCategory.WORK) return
        viewModelScope.launch { storage.deleteTask(taskId) }
    }

    fun deleteWorkTaskWithPassword(taskId: Int, password: String): Boolean {
        val storedHash = latestPrefsSnapshot.workDeletePasswordHash
        if (storedHash.isBlank()) return false
        if (hashPassword(password) != storedHash) return false
        viewModelScope.launch { storage.deleteTask(taskId) }
        return true
    }

    fun setupPasswordAndDeleteWorkTask(taskId: Int, newPassword: String): Boolean {
        if (latestPrefsSnapshot.workDeletePasswordHash.isNotBlank()) return false
        val clean = newPassword.trim()
        if (clean.isEmpty()) return false
        val hash = hashPassword(clean)
        latestPrefsSnapshot = latestPrefsSnapshot.copy(workDeletePasswordHash = hash)
        viewModelScope.launch {
            storage.saveWorkDeletePasswordHash(hash)
            storage.deleteTask(taskId)
        }
        return true
    }

    fun setOrResetWorkDeletePassword(
        currentPassword: String,
        newPassword: String,
    ): PasswordUpdateResult {
        val cleanNew = newPassword.trim()
        if (cleanNew.isEmpty()) return PasswordUpdateResult.EMPTY_PASSWORD
        val existingHash = latestPrefsSnapshot.workDeletePasswordHash
        if (existingHash.isNotBlank() && hashPassword(currentPassword) != existingHash) {
            return PasswordUpdateResult.WRONG_CURRENT_PASSWORD
        }
        val nextHash = hashPassword(cleanNew)
        latestPrefsSnapshot = latestPrefsSnapshot.copy(workDeletePasswordHash = nextHash)
        viewModelScope.launch { storage.saveWorkDeletePasswordHash(nextHash) }
        return PasswordUpdateResult.SUCCESS
    }

    fun clearOldDataWithPassword(
        password: String,
        currentMonth: String = currentMonthKey(),
    ): OldDataCleanupResult {
        val storedHash = latestPrefsSnapshot.workDeletePasswordHash
        if (storedHash.isBlank()) return OldDataCleanupResult.WrongPassword
        if (hashPassword(password) != storedHash) return OldDataCleanupResult.WrongPassword
        return executeOldDataCleanup(currentMonth)
    }

    fun setupPasswordAndClearOldData(
        newPassword: String,
        currentMonth: String = currentMonthKey(),
    ): OldDataCleanupResult {
        if (latestPrefsSnapshot.workDeletePasswordHash.isNotBlank()) return OldDataCleanupResult.WrongPassword
        val clean = newPassword.trim()
        if (clean.isEmpty()) return OldDataCleanupResult.EmptyPassword
        val hash = hashPassword(clean)
        latestPrefsSnapshot = latestPrefsSnapshot.copy(workDeletePasswordHash = hash)
        viewModelScope.launch { storage.saveWorkDeletePasswordHash(hash) }
        return executeOldDataCleanup(currentMonth)
    }

    private fun executeOldDataCleanup(currentMonth: String): OldDataCleanupResult {
        val plan = planOldDataCleanup(
            tasks = uiState.value.tasks,
            currentMonthKey = currentMonth,
        )
        viewModelScope.launch {
            plan.deleteIds.forEach { taskId ->
                storage.deleteTask(taskId)
            }
            plan.scrubMasterTasks.forEach { cleanedMaster ->
                storage.updateTask(cleanedMaster)
            }
        }
        return OldDataCleanupResult.Success(
            deletedCount = plan.deleteIds.size,
            clearedHistoryCount = plan.scrubMasterTasks.size,
            keptRecurringCount = plan.keptMasterCount,
        )
    }

    private fun hashPassword(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.trim().toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun importTasks(rows: List<ImportedTaskRow>) {
        viewModelScope.launch { storage.insertTasks(rows) }
    }

    fun addBossOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val current = uiState.value.bossOptions
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        viewModelScope.launch { storage.saveBossOptions(current + clean) }
    }

    fun removeBossOption(name: String) {
        val next = uiState.value.bossOptions.filterNot { it == name }
        if (next.isEmpty()) return
        viewModelScope.launch { storage.saveBossOptions(next) }
    }

    fun addAreaOption(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val current = uiState.value.areaOptions
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        viewModelScope.launch { storage.saveAreaOptions(current + clean) }
    }

    fun removeAreaOption(name: String) {
        val next = uiState.value.areaOptions.filterNot { it == name }
        if (next.isEmpty()) return
        viewModelScope.launch { storage.saveAreaOptions(next) }
    }

    fun updateReviewSettings(
        workEnabled: Boolean = uiState.value.workReviewEnabled,
        workHour: Int = uiState.value.workReviewHour,
        workMinute: Int = uiState.value.workReviewMinute,
        personalEnabled: Boolean = uiState.value.personalReviewEnabled,
        personalHour: Int = uiState.value.personalReviewHour,
        personalMinute: Int = uiState.value.personalReviewMinute,
        goalsEnabled: Boolean = uiState.value.goalsReviewEnabled,
        goalsHour: Int = uiState.value.goalsReviewHour,
        goalsMinute: Int = uiState.value.goalsReviewMinute,
        alarmSoundEnabled: Boolean = uiState.value.reviewAlarmSoundEnabled,
    ) {
        val safeWorkH = workHour.coerceIn(0, 23)
        val safeWorkM = workMinute.coerceIn(0, 59)
        val safePersonalH = personalHour.coerceIn(0, 23)
        val safePersonalM = personalMinute.coerceIn(0, 59)
        val safeGoalsH = goalsHour.coerceIn(0, 23)
        val safeGoalsM = goalsMinute.coerceIn(0, 59)

        viewModelScope.launch {
            val prev = latestPrefsSnapshot
            val workRescheduled = workEnabled &&
                (!prev.workReviewEnabled || safeWorkH != prev.workReviewHour || safeWorkM != prev.workReviewMinute)
            val personalRescheduled = personalEnabled &&
                (!prev.personalReviewEnabled || safePersonalH != prev.personalReviewHour || safePersonalM != prev.personalReviewMinute)
            val goalsRescheduled = goalsEnabled &&
                (!prev.goalsReviewEnabled || safeGoalsH != prev.goalsReviewHour || safeGoalsM != prev.goalsReviewMinute)

            if (workRescheduled || !workEnabled) {
                if (workRescheduled) storage.saveCategoryReviewedDate(TaskCategory.WORK, "")
                notifiedReviewKeys.removeAll { it.startsWith("WORK_") }
                appContextRef?.let {
                    ReviewReminderHelper.clearNotifiedForCategory(it, TaskCategory.WORK)
                    ReviewReminderHelper.cancelNotification(it, TaskCategory.WORK)
                }
            }
            if (personalRescheduled || !personalEnabled) {
                if (personalRescheduled) storage.saveCategoryReviewedDate(TaskCategory.PERSONAL, "")
                notifiedReviewKeys.removeAll { it.startsWith("PERSONAL_") }
                appContextRef?.let {
                    ReviewReminderHelper.clearNotifiedForCategory(it, TaskCategory.PERSONAL)
                    ReviewReminderHelper.cancelNotification(it, TaskCategory.PERSONAL)
                }
            }
            if (goalsRescheduled || !goalsEnabled) {
                if (goalsRescheduled) storage.saveCategoryReviewedDate(TaskCategory.GOALS, "")
                notifiedReviewKeys.removeAll { it.startsWith("GOALS_") }
                appContextRef?.let {
                    ReviewReminderHelper.clearNotifiedForCategory(it, TaskCategory.GOALS)
                    ReviewReminderHelper.cancelNotification(it, TaskCategory.GOALS)
                }
            }

            storage.saveReviewSettings(
                workEnabled = workEnabled,
                workHour = safeWorkH,
                workMinute = safeWorkM,
                personalEnabled = personalEnabled,
                personalHour = safePersonalH,
                personalMinute = safePersonalM,
                goalsEnabled = goalsEnabled,
                goalsHour = safeGoalsH,
                goalsMinute = safeGoalsM,
                alarmSoundEnabled = alarmSoundEnabled,
            )

            val updatedPrefs = prev.copy(
                workReviewEnabled = workEnabled,
                workReviewHour = safeWorkH,
                workReviewMinute = safeWorkM,
                personalReviewEnabled = personalEnabled,
                personalReviewHour = safePersonalH,
                personalReviewMinute = safePersonalM,
                goalsReviewEnabled = goalsEnabled,
                goalsReviewHour = safeGoalsH,
                goalsReviewMinute = safeGoalsM,
                reviewAlarmSoundEnabled = alarmSoundEnabled,
                lastWorkReviewedDate = if (workRescheduled) "" else prev.lastWorkReviewedDate,
                lastPersonalReviewedDate = if (personalRescheduled) "" else prev.lastPersonalReviewedDate,
                lastGoalsReviewedDate = if (goalsRescheduled) "" else prev.lastGoalsReviewedDate,
            )
            latestPrefsSnapshot = updatedPrefs

            appContextRef?.let { ctx ->
                ReviewReminderHelper.scheduleDailyReview(ctx, TaskCategory.WORK, workEnabled, safeWorkH, safeWorkM, alarmSoundEnabled)
                ReviewReminderHelper.scheduleDailyReview(ctx, TaskCategory.PERSONAL, personalEnabled, safePersonalH, safePersonalM, alarmSoundEnabled)
                ReviewReminderHelper.scheduleDailyReview(ctx, TaskCategory.GOALS, goalsEnabled, safeGoalsH, safeGoalsM, alarmSoundEnabled)

                val prevClock = clockSystemFlow.value
                val freshClock = buildClockSnapshot(
                    use24h = updatedPrefs.use24HourClock,
                    prevAlarm = prevClock.nextAlarmText,
                    prevIsSystem = prevClock.isSystemAlarm,
                    notifGranted = prevClock.isNotificationAccessGranted,
                )
                clockSystemFlow.value = freshClock
                val matchesExactMinuteNow =
                    (workRescheduled && freshClock.currentHour == safeWorkH && freshClock.currentMinute == safeWorkM) ||
                        (personalRescheduled && freshClock.currentHour == safePersonalH && freshClock.currentMinute == safePersonalM) ||
                        (goalsRescheduled && freshClock.currentHour == safeGoalsH && freshClock.currentMinute == safeGoalsM)
                if (matchesExactMinuteNow) {
                    checkAndTriggerReviewAlerts(ctx, updatedPrefs, freshClock)
                }
            }
        }
    }

    fun addQuickListItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            quickListMutex.withLock {
                val current = storage.observeQuickList().first()
                val nextId = (current.maxOfOrNull { it.id } ?: 0) + 1
                val updated = listOf(QuickListItem(id = nextId, text = clean, isCompleted = false)) + current
                storage.saveQuickList(updated)
            }
        }
    }

    fun toggleQuickListItem(id: Int) {
        viewModelScope.launch {
            quickListMutex.withLock {
                val current = storage.observeQuickList().first()
                val updated = current.map { item ->
                    if (item.id == id) item.copy(isCompleted = !item.isCompleted) else item
                }
                storage.saveQuickList(updated)
            }
        }
    }

    fun deleteQuickListItem(id: Int) {
        viewModelScope.launch {
            quickListMutex.withLock {
                val current = storage.observeQuickList().first()
                storage.saveQuickList(current.filterNot { it.id == id })
            }
        }
    }

    fun markCategoryReviewed(category: TaskCategory) {
        val today = currentDateKey()
        viewModelScope.launch {
            storage.saveCategoryReviewedDate(category, today)
            appContextRef?.let { ReviewReminderHelper.cancelNotification(it, category) }
        }
    }

    fun markActiveWorkspaceTabReviewed() {
        val today = currentDateKey()
        viewModelScope.launch {
            when (uiState.value.selectedFilter) {
                WorkspaceFilter.WORK -> {
                    storage.saveCategoryReviewedDate(TaskCategory.WORK, today)
                    appContextRef?.let { ReviewReminderHelper.cancelNotification(it, TaskCategory.WORK) }
                }
                WorkspaceFilter.PERSONAL -> {
                    storage.saveCategoryReviewedDate(TaskCategory.PERSONAL, today)
                    appContextRef?.let { ReviewReminderHelper.cancelNotification(it, TaskCategory.PERSONAL) }
                }
                WorkspaceFilter.GOALS -> {
                    storage.saveCategoryReviewedDate(TaskCategory.GOALS, today)
                    appContextRef?.let { ReviewReminderHelper.cancelNotification(it, TaskCategory.GOALS) }
                }
                WorkspaceFilter.LIST, WorkspaceFilter.EXPENSE -> Unit
            }
        }
    }

    private suspend fun processRecurringTasksIfNeeded() {
        val today = currentDateKey()
        val thisMonth = currentMonthKey()
        val prefs = storage.observePrefs().stateIn(viewModelScope).value
        val existingTasks = storage.observeTasks().stateIn(viewModelScope).value
        if (prefs.lastRecurrenceDate == today && prefs.lastRecurrenceMonth == thisMonth) return

        val cal = Calendar.getInstance()
        val todayDow = cal.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat

        // Smart in-place rollover for recurring Goals (archives history + keeps streaks, zero duplicate rows)
        val goalsToRollover = existingTasks.filter {
            it.category == TaskCategory.GOALS && it.recurrence != TaskRecurrence.ONCE
        }
        for (goal in goalsToRollover) {
            val cfg = goal.resolvedGoalConfig()
            val prevDate = cfg.lastProgressDate
            if (prevDate == today) continue

            val shouldReset = when (goal.recurrence) {
                TaskRecurrence.DAILY -> true
                TaskRecurrence.WEEKLY -> goal.recurrenceDayOfWeek == null || goal.recurrenceDayOfWeek == todayDow
                TaskRecurrence.MONTHLY -> goal.monthKey != thisMonth
                TaskRecurrence.ONCE -> false
            }
            if (!shouldReset && goal.monthKey == thisMonth) continue

            val prevPct = cfg.progressPercent(fallbackDone = goal.isCompleted || goal.status == TaskStatus.DONE)
            val nextHistory = cfg.historyMap.toMutableMap().apply {
                if (prevDate.isNotBlank()) put(prevDate, prevPct)
            }
            val resetCfg = if (shouldReset) {
                when (cfg.mode) {
                    GoalTrackingMode.CHECKLIST -> cfg.copy(
                        checkedItems = emptyList(),
                        historyMap = nextHistory,
                        lastProgressDate = today,
                    )
                    GoalTrackingMode.QUANTITY -> cfg.copy(
                        currentValue = 0f,
                        historyMap = nextHistory,
                        lastProgressDate = today,
                    )
                    GoalTrackingMode.DURATION_DISTANCE -> cfg.copy(
                        loggedDistanceKm = 0f,
                        loggedDurationMin = 0,
                        historyMap = nextHistory,
                        lastProgressDate = today,
                    )
                    GoalTrackingMode.QUIT_HABIT -> cfg.copy(
                        cleanCheckedToday = false,
                        historyMap = nextHistory,
                        lastProgressDate = today,
                    )
                    GoalTrackingMode.SIMPLE_HABIT -> cfg.copy(
                        historyMap = nextHistory,
                        lastProgressDate = today,
                    )
                }
            } else {
                cfg.copy(historyMap = nextHistory, lastProgressDate = today)
            }
            val resetDone = if (shouldReset) false else goal.isCompleted
            val nextStreak = computeCurrentStreak(nextHistory, today, resetDone)
            val finalCfg = resetCfg.copy(
                streakDays = nextStreak,
                bestStreakDays = maxOf(cfg.bestStreakDays, nextStreak),
            )
            storage.updateTask(
                goal.copy(
                    goalConfigJson = GoalConfigCodec.encode(finalCfg),
                    isCompleted = resetDone,
                    status = if (resetDone) TaskStatus.DONE else TaskStatus.PENDING,
                    monthKey = thisMonth,
                ),
            )
        }

        // Monthly Work/Personal tasks: auto-add on new month if not already present for this month
        if (prefs.lastRecurrenceMonth != thisMonth && prefs.lastRecurrenceMonth.isNotEmpty()) {
            val monthlyTemplates = existingTasks
                .filter { it.category != TaskCategory.GOALS && it.recurrence == TaskRecurrence.MONTHLY }
                .distinctBy { it.title.lowercase() to it.category }
            for (tpl in monthlyTemplates) {
                val alreadyInMonth = existingTasks.any {
                    it.monthKey == thisMonth &&
                        it.title.equals(tpl.title, ignoreCase = true) &&
                        it.category == tpl.category
                }
                if (!alreadyInMonth) {
                    storage.insertTask(
                        title = tpl.title,
                        category = tpl.category,
                        status = TaskStatus.PENDING,
                        dueLabel = "1st of Month",
                        bossName = tpl.bossName,
                        areaName = tpl.areaName,
                        remark = tpl.remark,
                        recurrence = TaskRecurrence.MONTHLY,
                        goalType = tpl.goalType,
                        monthKey = thisMonth,
                    )
                }
            }
        }

        // Daily & Weekly Work/Personal tasks on a new day
        if (prefs.lastRecurrenceDate != today && prefs.lastRecurrenceDate.isNotEmpty()) {
            val dailyTemplates = existingTasks
                .filter { it.category != TaskCategory.GOALS && it.recurrence == TaskRecurrence.DAILY }
                .distinctBy { it.title.lowercase() to it.category }
            for (tpl in dailyTemplates) {
                val hasActive = existingTasks.any {
                    !it.isCompleted &&
                        it.title.equals(tpl.title, ignoreCase = true) &&
                        it.category == tpl.category &&
                        it.monthKey == thisMonth
                }
                if (!hasActive) {
                    storage.insertTask(
                        title = tpl.title,
                        category = tpl.category,
                        status = TaskStatus.PENDING,
                        dueLabel = "Today",
                        bossName = tpl.bossName,
                        areaName = tpl.areaName,
                        remark = tpl.remark,
                        recurrence = TaskRecurrence.DAILY,
                        goalType = tpl.goalType,
                        monthKey = thisMonth,
                    )
                }
            }

            val weeklyTemplates = existingTasks
                .filter {
                    it.category != TaskCategory.GOALS &&
                        it.recurrence == TaskRecurrence.WEEKLY &&
                        it.recurrenceDayOfWeek == todayDow
                }
                .distinctBy { it.title.lowercase() to it.category }
            for (tpl in weeklyTemplates) {
                val hasActive = existingTasks.any {
                    !it.isCompleted &&
                        it.title.equals(tpl.title, ignoreCase = true) &&
                        it.category == tpl.category &&
                        it.monthKey == thisMonth
                }
                if (!hasActive) {
                    storage.insertTask(
                        title = tpl.title,
                        category = tpl.category,
                        status = TaskStatus.PENDING,
                        dueLabel = "Today",
                        bossName = tpl.bossName,
                        areaName = tpl.areaName,
                        remark = tpl.remark,
                        recurrence = TaskRecurrence.WEEKLY,
                        recurrenceDayOfWeek = tpl.recurrenceDayOfWeek,
                        goalType = tpl.goalType,
                        monthKey = thisMonth,
                    )
                }
            }
        }

        storage.saveRecurrenceCheckpoint(today, thisMonth)
    }

    private fun checkAndTriggerReviewAlerts(
        context: Context,
        prefs: LauncherPrefsSnapshot,
        clock: ClockSystemSnapshot,
    ) {
        val today = clock.currentDateKey
        val s = uiState.value

        val workDue = shouldNotifyNow(
            enabled = prefs.workReviewEnabled,
            dueHour = prefs.workReviewHour,
            dueMinute = prefs.workReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastWorkReviewedDate,
            todayKey = today,
        )
        if (workDue) {
            val key = "WORK_${today}_${prefs.workReviewHour}_${prefs.workReviewMinute}"
            val alreadyInPrefs = ReviewReminderHelper.wasNotifiedForSchedule(
                context, TaskCategory.WORK, today, prefs.workReviewHour, prefs.workReviewMinute,
            )
            if (!alreadyInPrefs && key !in notifiedReviewKeys) {
                val posted = ReviewReminderHelper.showReviewNotification(
                    context = context,
                    category = TaskCategory.WORK,
                    useAlarmSound = prefs.reviewAlarmSoundEnabled,
                    pendingTaskCount = s.workCount,
                )
                if (posted) {
                    notifiedReviewKeys.add(key)
                    ReviewReminderHelper.markNotifiedForSchedule(
                        context, TaskCategory.WORK, today, prefs.workReviewHour, prefs.workReviewMinute,
                    )
                }
            }
        }

        val personalDue = shouldNotifyNow(
            enabled = prefs.personalReviewEnabled,
            dueHour = prefs.personalReviewHour,
            dueMinute = prefs.personalReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastPersonalReviewedDate,
            todayKey = today,
        )
        if (personalDue) {
            val key = "PERSONAL_${today}_${prefs.personalReviewHour}_${prefs.personalReviewMinute}"
            val alreadyInPrefs = ReviewReminderHelper.wasNotifiedForSchedule(
                context, TaskCategory.PERSONAL, today, prefs.personalReviewHour, prefs.personalReviewMinute,
            )
            if (!alreadyInPrefs && key !in notifiedReviewKeys) {
                val posted = ReviewReminderHelper.showReviewNotification(
                    context = context,
                    category = TaskCategory.PERSONAL,
                    useAlarmSound = prefs.reviewAlarmSoundEnabled,
                    pendingTaskCount = s.homeCount,
                )
                if (posted) {
                    notifiedReviewKeys.add(key)
                    ReviewReminderHelper.markNotifiedForSchedule(
                        context, TaskCategory.PERSONAL, today, prefs.personalReviewHour, prefs.personalReviewMinute,
                    )
                }
            }
        }

        val goalsDue = shouldNotifyNow(
            enabled = prefs.goalsReviewEnabled,
            dueHour = prefs.goalsReviewHour,
            dueMinute = prefs.goalsReviewMinute,
            nowHour = clock.currentHour,
            nowMinute = clock.currentMinute,
            lastReviewedDate = prefs.lastGoalsReviewedDate,
            todayKey = today,
        )
        if (goalsDue) {
            val key = "GOALS_${today}_${prefs.goalsReviewHour}_${prefs.goalsReviewMinute}"
            val alreadyInPrefs = ReviewReminderHelper.wasNotifiedForSchedule(
                context, TaskCategory.GOALS, today, prefs.goalsReviewHour, prefs.goalsReviewMinute,
            )
            if (!alreadyInPrefs && key !in notifiedReviewKeys) {
                val posted = ReviewReminderHelper.showReviewNotification(
                    context = context,
                    category = TaskCategory.GOALS,
                    useAlarmSound = prefs.reviewAlarmSoundEnabled,
                    pendingTaskCount = s.focusCount,
                )
                if (posted) {
                    notifiedReviewKeys.add(key)
                    ReviewReminderHelper.markNotifiedForSchedule(
                        context, TaskCategory.GOALS, today, prefs.goalsReviewHour, prefs.goalsReviewMinute,
                    )
                }
            }
        }
    }

    // --- Favorites & Quick Apps ---
    fun toggleFavoriteApp(key: String) {
        val current = uiState.value.favoriteAppKeys
        val next = if (key in current) {
            if (current.size <= 1) current else current - key
        } else {
            current + key
        }
        viewModelScope.launch { storage.saveFavoriteAppKeys(next) }
    }

    fun moveFavoriteApp(key: String, delta: Int) {
        val list = uiState.value.favoriteAppKeys.toMutableList()
        val idx = list.indexOf(key)
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            list.removeAt(idx)
            list.add(target, key)
            viewModelScope.launch { storage.saveFavoriteAppKeys(list) }
        }
    }

    fun resetFavoriteApps() {
        viewModelScope.launch { storage.saveFavoriteAppKeys(defaultFavoriteAppKeys()) }
    }

    fun toggleQuickApp(key: String) {
        val current = uiState.value.quickAppKeys
        val next = if (key in current) current - key else current + key
        viewModelScope.launch { storage.saveQuickAppKeys(next) }
    }

    fun moveQuickApp(key: String, delta: Int) {
        val list = uiState.value.quickAppKeys.toMutableList()
        val idx = list.indexOf(key)
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            list.removeAt(idx)
            list.add(target, key)
            viewModelScope.launch { storage.saveQuickAppKeys(list) }
        }
    }

    fun resetQuickApps() {
        viewModelScope.launch { storage.saveQuickAppKeys(defaultQuickAppKeys()) }
    }

    fun addQuickDialContactsToQuickStrip(picked: List<Pair<String, String>>) {
        if (picked.isEmpty()) return
        val existingContacts = latestPrefsSnapshot.quickDialContacts.toMutableList()
        val existingKeys = latestPrefsSnapshot.quickAppKeys.toMutableList()
        var contactsChanged = false
        var keysChanged = false
        var nextId = (existingContacts.maxOfOrNull { it.id } ?: 0) + 1

        picked.forEach { (rawName, rawPhone) ->
            val cleanName = rawName.trim()
            val cleanPhone = rawPhone.trim()
            val normalizedDigits = cleanPhone.filter { it.isDigit() || it == '+' }
            if (cleanName.isEmpty() || normalizedDigits.isEmpty()) return@forEach

            val matched = existingContacts.firstOrNull {
                it.phone.filter { ch -> ch.isDigit() || ch == '+' } == normalizedDigits
            }
            val contactId = if (matched != null) {
                matched.id
            } else {
                val created = QuickDialContact(
                    id = nextId++,
                    name = cleanName,
                    phone = cleanPhone,
                )
                existingContacts.add(created)
                contactsChanged = true
                created.id
            }
            val key = quickContactKey(contactId)
            if (key !in existingKeys) {
                existingKeys.add(key)
                keysChanged = true
            }
        }

        if (contactsChanged || keysChanged) {
            viewModelScope.launch {
                if (contactsChanged) {
                    storage.saveQuickDialContacts(existingContacts)
                }
                if (keysChanged) {
                    storage.saveQuickAppKeys(existingKeys)
                }
            }
        }
    }

    // --- App Drawer ---
    fun selectDrawerFilter(filter: DrawerFilter) {
        drawerPartFlow.update { it.copy(filter = filter) }
    }

    fun toggleDrawerSearch() {
        drawerPartFlow.update { curr ->
            val next = !curr.isSearchActive
            curr.copy(isSearchActive = next, searchQuery = if (!next) "" else curr.searchQuery)
        }
    }

    fun updateDrawerSearchQuery(query: String) {
        drawerPartFlow.update { it.copy(searchQuery = query) }
    }

    fun resetDrawerFilters() {
        drawerPartFlow.update {
            it.copy(
                filter = DrawerFilter.ALL,
                isSearchActive = false,
                searchQuery = "",
            )
        }
    }

    fun recordAppLaunched(key: String) {
        val current = uiState.value.recentlyUsedKeys
        val next = (listOf(key) + current.filterNot { it == key }).take(5)
        viewModelScope.launch { storage.saveRecentAppKeys(next) }
    }

    // --- Settings & Customization ---
    fun updateDaySchedule(startHour: Int, startMinute: Int, lengthHours: Int, use24Hour: Boolean) {
        viewModelScope.launch {
            storage.saveDaySchedule(
                startHour = startHour.coerceIn(0, 23),
                startMinute = startMinute.coerceIn(0, 59),
                lengthHours = lengthHours.coerceIn(6, 24),
                use24Hour = use24Hour,
            )
            clockSystemFlow.update { prev ->
                buildClockSnapshot(
                    use24h = use24Hour,
                    prevAlarm = prev.nextAlarmText,
                    prevIsSystem = prev.isSystemAlarm,
                    notifGranted = prev.isNotificationAccessGranted,
                )
            }
        }
    }

    fun updateWorkSchedule(startHour: Int, lengthHours: Int) {
        viewModelScope.launch {
            storage.saveWorkSchedule(
                startHour = startHour.coerceIn(0, 23),
                lengthHours = lengthHours.coerceIn(1, 16),
            )
        }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { storage.saveHapticEnabled(enabled) }
    }

    fun markStartGuideSeen() {
        viewModelScope.launch { storage.saveHasSeenStartGuide(true) }
    }

    fun replayStartGuide() {
        viewModelScope.launch { storage.saveHasSeenStartGuide(false) }
    }

    fun setHomeGestures(
        swipeUp: HomeGestureAction = uiState.value.swipeUpAction,
        swipeDown: HomeGestureAction = uiState.value.swipeDownAction,
        swipeLeft: HomeGestureAction = uiState.value.swipeLeftAction,
    ) {
        viewModelScope.launch { storage.saveHomeGestures(swipeUp, swipeDown, swipeLeft) }
    }

    fun selectThemePreset(preset: ThemePreset) {
        viewModelScope.launch { storage.saveThemePreset(preset) }
    }

    fun selectAccentColor(hex: Long) {
        viewModelScope.launch { storage.saveAccentColor(hex) }
    }

    fun selectBackgroundTone(tone: BackgroundTone) {
        viewModelScope.launch { storage.saveBackgroundTone(tone) }
    }

    fun selectTextTone(tone: TextToneOption) {
        viewModelScope.launch { storage.saveTextTone(tone) }
    }

    fun selectBorderContrast(contrast: BorderContrastOption) {
        viewModelScope.launch { storage.saveBorderContrast(contrast) }
    }

    fun selectFontOption(option: LauncherFontOption) {
        viewModelScope.launch { storage.saveFontOption(option) }
    }

    fun selectFontScale(scale: LauncherFontScale) {
        viewModelScope.launch { storage.saveFontScale(scale) }
    }

    fun setCornerRadius(radiusDp: Int) {
        viewModelScope.launch { storage.saveCornerRadius(radiusDp) }
    }

    fun toggleHomeWidget(widget: HomeWidgetType) {
        val current = uiState.value.enabledHomeWidgets
        val next = if (widget in current) current - widget else current + widget
        viewModelScope.launch { storage.saveEnabledHomeWidgets(next) }
    }

    fun moveHomeWidget(widget: HomeWidgetType, delta: Int) {
        val list = uiState.value.enabledHomeWidgets.toMutableList()
        val idx = list.indexOf(widget)
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            list.removeAt(idx)
            list.add(target, widget)
            viewModelScope.launch { storage.saveEnabledHomeWidgets(list) }
        }
    }

    fun resetHomeWidgets() {
        viewModelScope.launch { storage.saveEnabledHomeWidgets(defaultEnabledHomeWidgets()) }
    }

    fun resetAllSettings() {
        viewModelScope.launch { storage.resetAllCustomization() }
    }

    // --- Monthly Expenses & Categories ---
    fun addExpense(
        title: String,
        amount: Double,
        category: String,
        dateMillis: Long,
        isImportant: Boolean,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || amount <= 0.0) return
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(dateMillis))
        val cleanCategory = category.trim().ifEmpty { "Other" }
        viewModelScope.launch {
            storage.insertExpense(
                ExpenseEntry(
                    id = 0,
                    title = cleanTitle,
                    amount = amount,
                    category = cleanCategory,
                    dateMillis = dateMillis,
                    monthKey = monthKey,
                    isImportant = isImportant,
                ),
            )
            // Keep selectedMonthKey aligned if the user added an entry in the currently viewed month or another month
            workspaceFilterFlow.update { it.copy(selectedMonthKey = monthKey) }
        }
    }

    fun updateExpense(entry: ExpenseEntry) {
        val cleanTitle = entry.title.trim()
        if (cleanTitle.isEmpty() || entry.amount <= 0.0) return
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(entry.dateMillis))
        viewModelScope.launch {
            storage.updateExpense(
                entry.copy(
                    title = cleanTitle,
                    category = entry.category.trim().ifEmpty { "Other" },
                    monthKey = monthKey,
                ),
            )
        }
    }

    fun deleteExpense(expenseId: Int) {
        viewModelScope.launch {
            storage.deleteExpense(expenseId)
        }
    }

    fun toggleExpenseImportance(expenseId: Int) {
        val target = uiState.value.expenses.find { it.id == expenseId } ?: return
        viewModelScope.launch {
            storage.updateExpense(target.copy(isImportant = !target.isImportant))
        }
    }

    fun selectExpenseCategoryFilter(category: String) {
        workspaceFilterFlow.update { it.copy(selectedExpenseCategoryFilter = category.ifBlank { "All" }) }
    }

    fun selectExpenseImportanceFilter(filter: ExpenseImportanceFilter) {
        workspaceFilterFlow.update { it.copy(selectedExpenseImportanceFilter = filter) }
    }

    fun openExpenseWorkspace(filter: ExpenseImportanceFilter) {
        workspaceFilterFlow.update {
            it.copy(
                selectedFilter = WorkspaceFilter.EXPENSE,
                selectedMonthKey = currentMonthKey(),
                selectedExpenseImportanceFilter = filter,
                selectedExpenseCategoryFilter = "All",
                selectedExpenseDateFilterMillis = null,
            )
        }
    }

    fun selectExpenseDateFilter(dateMillis: Long?) {
        workspaceFilterFlow.update { it.copy(selectedExpenseDateFilterMillis = dateMillis) }
    }

    fun selectExpenseSortOption(option: ExpenseSortOption) {
        workspaceFilterFlow.update { it.copy(selectedExpenseSortOption = option) }
    }

    fun addExpenseCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val current = uiState.value.expenseCategories
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        viewModelScope.launch { storage.saveExpenseCategories(current + clean) }
    }

    fun removeExpenseCategory(name: String) {
        val current = uiState.value.expenseCategories
        if (current.size <= 1) return
        val next = current.filterNot { it == name }
        viewModelScope.launch {
            storage.saveExpenseCategories(next)
            if (workspaceFilterFlow.value.selectedExpenseCategoryFilter == name) {
                workspaceFilterFlow.update { it.copy(selectedExpenseCategoryFilter = "All") }
            }
        }
    }

    suspend fun exportMasterBackupJson(): String {
        val currentTasks = storage.observeTasks().first()
        val currentPrefs = storage.observePrefs().first()
        val currentExpenses = storage.observeExpenses().first()
        return LauncherBackupManager.encodeToJson(
            tasks = currentTasks,
            prefs = currentPrefs,
            expenses = currentExpenses,
        )
    }

    suspend fun restoreMasterBackupJson(rawJson: String): Result<Pair<Int, Int>> {
        val parsed = LauncherBackupManager.decodeFromJson(rawJson)
        return parsed.map { payload ->
            storage.restoreMasterBackup(payload.tasks, payload.prefs, payload.expenses)
            latestPrefsSnapshot = payload.prefs
            appContextRef?.let { ctx ->
                ReviewReminderHelper.scheduleDailyReview(
                    ctx,
                    TaskCategory.WORK,
                    payload.prefs.workReviewEnabled,
                    payload.prefs.workReviewHour,
                    payload.prefs.workReviewMinute,
                    payload.prefs.reviewAlarmSoundEnabled,
                )
                ReviewReminderHelper.scheduleDailyReview(
                    ctx,
                    TaskCategory.PERSONAL,
                    payload.prefs.personalReviewEnabled,
                    payload.prefs.personalReviewHour,
                    payload.prefs.personalReviewMinute,
                    payload.prefs.reviewAlarmSoundEnabled,
                )
                ReviewReminderHelper.scheduleDailyReview(
                    ctx,
                    TaskCategory.GOALS,
                    payload.prefs.goalsReviewEnabled,
                    payload.prefs.goalsReviewHour,
                    payload.prefs.goalsReviewMinute,
                    payload.prefs.reviewAlarmSoundEnabled,
                )
                refreshWeather()
            }
            payload.tasks.size to payload.prefs.zikrLifetimeCount
        }
    }

    // --- Widget Panel (Quick Dialer, Quick Links, Quick Note, Layout) ---
    fun addQuickDialContact(name: String, phone: String, label: String = "") {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return
        val current = latestPrefsSnapshot.quickDialContacts
        val nextId = (current.maxOfOrNull { it.id } ?: 0) + 1
        val updated = current + QuickDialContact(
            id = nextId,
            name = cleanName,
            phone = cleanPhone,
            label = label.trim(),
        )
        viewModelScope.launch { storage.saveQuickDialContacts(updated) }
    }

    fun updateQuickDialContact(id: Int, name: String, phone: String, label: String = "") {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return
        val updated = latestPrefsSnapshot.quickDialContacts.map { c ->
            if (c.id == id) c.copy(name = cleanName, phone = cleanPhone, label = label.trim()) else c
        }
        viewModelScope.launch { storage.saveQuickDialContacts(updated) }
    }

    fun deleteQuickDialContact(id: Int) {
        val updated = latestPrefsSnapshot.quickDialContacts.filterNot { it.id == id }
        val contactKey = quickContactKey(id)
        val updatedKeys = latestPrefsSnapshot.quickAppKeys.filterNot { it == contactKey }
        viewModelScope.launch {
            storage.saveQuickDialContacts(updated)
            if (updatedKeys.size != latestPrefsSnapshot.quickAppKeys.size) {
                storage.saveQuickAppKeys(updatedKeys)
            }
        }
    }

    fun moveQuickDialContact(id: Int, direction: Int) {
        val current = latestPrefsSnapshot.quickDialContacts.toMutableList()
        val idx = current.indexOfFirst { it.id == id }
        if (idx < 0) return
        val target = (idx + direction).coerceIn(0, current.lastIndex)
        if (target == idx) return
        val item = current.removeAt(idx)
        current.add(target, item)
        viewModelScope.launch { storage.saveQuickDialContacts(current) }
    }

    fun addQuickLink(title: String, rawUrl: String) {
        val cleanTitle = title.trim()
        val normalizedUrl = normalizeSafeUrl(rawUrl)
        if (cleanTitle.isEmpty() || normalizedUrl == null) return
        val current = latestPrefsSnapshot.quickLinks
        val nextId = (current.maxOfOrNull { it.id } ?: 0) + 1
        val updated = current + QuickLinkItem(id = nextId, title = cleanTitle, url = normalizedUrl)
        viewModelScope.launch { storage.saveQuickLinks(updated) }
    }

    fun updateQuickLink(id: Int, title: String, rawUrl: String) {
        val cleanTitle = title.trim()
        val normalizedUrl = normalizeSafeUrl(rawUrl)
        if (cleanTitle.isEmpty() || normalizedUrl == null) return
        val updated = latestPrefsSnapshot.quickLinks.map { l ->
            if (l.id == id) l.copy(title = cleanTitle, url = normalizedUrl) else l
        }
        viewModelScope.launch { storage.saveQuickLinks(updated) }
    }

    fun deleteQuickLink(id: Int) {
        val updated = latestPrefsSnapshot.quickLinks.filterNot { it.id == id }
        viewModelScope.launch { storage.saveQuickLinks(updated) }
    }

    fun saveWidgetPanelNote(note: String) {
        viewModelScope.launch { storage.saveWidgetPanelNote(note.take(2000)) }
    }

    fun toggleWidgetPanelSection(section: WidgetPanelSection) {
        val current = latestPrefsSnapshot.enabledWidgetPanelSections.toMutableList()
        if (section in current) current.remove(section) else current.add(section)
        viewModelScope.launch { storage.saveEnabledWidgetPanelSections(current) }
    }

    fun moveWidgetPanelSection(section: WidgetPanelSection, direction: Int) {
        val current = latestPrefsSnapshot.enabledWidgetPanelSections.toMutableList()
        val idx = current.indexOf(section)
        if (idx < 0) return
        val target = (idx + direction).coerceIn(0, current.lastIndex)
        if (target == idx) return
        current.removeAt(idx)
        current.add(target, section)
        viewModelScope.launch { storage.saveEnabledWidgetPanelSections(current) }
    }

    fun resetWidgetPanelSections() {
        viewModelScope.launch { storage.saveEnabledWidgetPanelSections(defaultWidgetPanelSections()) }
    }

    private fun normalizeSafeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("javascript:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            return null
        }
        return when {
            lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("mailto:") || lower.startsWith("tel:") -> trimmed
            '.' in trimmed && ' ' !in trimmed -> "https://$trimmed"
            else -> null
        }
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        appsRefreshJob?.cancel()
        goalTimerTickerJob?.cancel()
        goalAudioPlayer.stop()
        compassJob?.cancel()
        externalMediaJob?.cancel()
        mediaTracker?.stop()
        val appCtx = appContextRef
        launcherAppsCallback?.let { cb ->
            runCatching { launcherAppsService?.unregisterCallback(cb) }
        }
        launcherAppsCallback = null
        launcherAppsService = null
        packageChangeReceiver?.let { rx ->
            if (appCtx != null) {
                runCatching { appCtx.unregisterReceiver(rx) }
            }
        }
        packageChangeReceiver = null
    }

    private fun shouldNotifyNow(
        enabled: Boolean,
        dueHour: Int,
        dueMinute: Int,
        nowHour: Int,
        nowMinute: Int,
        lastReviewedDate: String,
        todayKey: String,
    ): Boolean {
        if (!enabled) return false
        if (lastReviewedDate == todayKey) return false
        return nowHour == dueHour && nowMinute == dueMinute
    }

    private fun isReviewDue(
        enabled: Boolean,
        dueHour: Int,
        dueMinute: Int,
        nowHour: Int,
        nowMinute: Int,
        lastReviewedDate: String,
        todayKey: String,
    ): Boolean {
        if (!enabled) return false
        if (lastReviewedDate == todayKey) return false
        val nowTotal = nowHour * 60 + nowMinute
        val dueTotal = dueHour * 60 + dueMinute
        return nowTotal >= dueTotal
    }

    private fun readNextAlarm(
        context: Context,
        use24h: Boolean,
        fallbackText: String,
        fallbackIsSystem: Boolean,
    ): Pair<String, Boolean> {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return fallbackText to fallbackIsSystem
        val next = runCatching { am.nextAlarmClock }.getOrNull()
        return if (next != null) {
            val pattern = if (use24h) "HH:mm" else "hh:mm a"
            val formatted = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(next.triggerTime))
            formatted to true
        } else {
            "No alarm" to false
        }
    }

    private fun buildClockSnapshot(
        use24h: Boolean,
        prevAlarm: String,
        prevIsSystem: Boolean,
        notifGranted: Boolean = false,
    ): ClockSystemSnapshot {
        val now = Date()
        val cal = Calendar.getInstance().apply { time = now }
        val timeFmt = if (use24h) {
            SimpleDateFormat("HH:mm", Locale.getDefault())
        } else {
            SimpleDateFormat("hh:mm", Locale.getDefault())
        }
        val amPmFmt = SimpleDateFormat("a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault())

        val periods = computePeriodProgress24h(cal)

        return ClockSystemSnapshot(
            timeText = timeFmt.format(now),
            amPm = amPmFmt.format(now).uppercase(Locale.getDefault()),
            dateText = dateFmt.format(now),
            nextAlarmText = prevAlarm,
            isSystemAlarm = prevIsSystem,
            isNotificationAccessGranted = notifGranted,
            currentDateKey = currentDateKey(),
            currentHour = cal.get(Calendar.HOUR_OF_DAY),
            currentMinute = cal.get(Calendar.MINUTE),
            weekPercent = periods.weekPercent,
            weekLabel = periods.weekLabel,
            monthPercent = periods.monthPercent,
            monthLabel = periods.monthLabel,
            yearPercent = periods.yearPercent,
            yearLabel = periods.yearLabel,
        )
    }

    private data class DayMetrics(
        val durationText: String,
        val elapsedLabel: String,
        val percent: Int,
        val filledSegments: Int,
    )

    private fun computeDayProgress(
        hour: Int,
        minute: Int,
        startHour: Int,
        startMinute: Int,
        lengthHours: Int,
    ): DayMetrics {
        val totalMinutes = (lengthHours.coerceIn(1, 24)) * 60
        val nowMins = hour * 60 + minute
        val startMins = startHour * 60 + startMinute
        val rawElapsed = if (nowMins >= startMins) nowMins - startMins else (24 * 60 - startMins) + nowMins
        val elapsed = rawElapsed.coerceIn(0, totalMinutes)
        val remaining = (totalMinutes - elapsed).coerceAtLeast(0)

        val remH = remaining / 60
        val remM = remaining % 60
        val elapH = elapsed / 60
        val elapM = elapsed % 60
        val pct = ((elapsed * 100f) / totalMinutes.toFloat()).roundToInt().coerceIn(0, 100)
        val filled = ((elapsed.toFloat() / totalMinutes.toFloat()) * lengthHours).roundToInt().coerceIn(0, lengthHours)

        return DayMetrics(
            durationText = "${remH}h ${remM}m/$lengthHours",
            elapsedLabel = "${elapH}h ${elapM}m elapsed",
            percent = pct,
            filledSegments = filled,
        )
    }

    private fun computeWorkProgress(
        hour: Int,
        minute: Int,
        startHour: Int,
        lengthHours: Int,
    ): DayMetrics {
        val m = computeWorkProgressMetrics(hour, minute, startHour, lengthHours)
        return DayMetrics(
            durationText = m.durationText,
            elapsedLabel = m.elapsedLabel,
            percent = m.percent,
            filledSegments = m.filledSegments,
        )
    }

    private fun resolveTargetBearing(
        mode: CompassTargetMode,
        lat: Double,
        lon: Double,
    ): Float? {
        return when (mode) {
            CompassTargetMode.WEST -> 270f
            CompassTargetMode.NORTH -> 0f
            CompassTargetMode.EAST -> 90f
            CompassTargetMode.SOUTH -> 180f
            CompassTargetMode.QIBLA -> computeQiblaBearing(lat, lon)
            CompassTargetMode.LIVE_HEADING -> null
        }
    }

    private fun computeQiblaBearing(latDeg: Double, lonDeg: Double): Float {
        val kaabaLat = Math.toRadians(21.4225)
        val kaabaLon = Math.toRadians(39.8262)
        val lat = Math.toRadians(latDeg)
        val dLon = kaabaLon - Math.toRadians(lonDeg)
        val y = sin(dLon) * cos(kaabaLat)
        val x = cos(lat) * sin(kaabaLat) - sin(lat) * cos(kaabaLat) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x)).toFloat()
        return ((bearing % 360f) + 360f) % 360f
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appCtx = context.applicationContext
                return LauncherViewModel(
                    storage = AndroidLauncherStorage(appCtx),
                    weatherRepository = OpenMeteoWeatherRepository(),
                ) as T
            }
        }
    }
}

internal data class PeriodProgress24h(
    val weekPercent: Int,
    val weekLabel: String,
    val monthPercent: Int,
    val monthLabel: String,
    val yearPercent: Int,
    val yearLabel: String,
)

internal fun computePeriodProgress24h(cal: Calendar): PeriodProgress24h {
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val dayFraction = ((hour * 60f + minute) / (24f * 60f)).coerceIn(0f, 1f)

    // Week progress based on 24-hour clock
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val weekDay = ((dow - cal.firstDayOfWeek + 7) % 7) + 1
    val weekElapsedDays = (weekDay - 1) + dayFraction
    val weekPct = ((weekElapsedDays * 100f) / 7f).roundToInt().coerceIn(0, 100)

    // Month progress based on 24-hour clock
    val dom = cal.get(Calendar.DAY_OF_MONTH)
    val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    val monthElapsedDays = (dom - 1) + dayFraction
    val monthPct = ((monthElapsedDays * 100f) / maxDom.toFloat()).roundToInt().coerceIn(0, 100)

    // Year progress based on 24-hour clock
    val doy = cal.get(Calendar.DAY_OF_YEAR)
    val maxDoy = cal.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
    val yearElapsedDays = (doy - 1) + dayFraction
    val yearPct = ((yearElapsedDays * 100f) / maxDoy.toFloat()).roundToInt().coerceIn(0, 100)

    return PeriodProgress24h(
        weekPercent = weekPct,
        weekLabel = "Day $weekDay/7",
        monthPercent = monthPct,
        monthLabel = "$dom/$maxDom days",
        yearPercent = yearPct,
        yearLabel = "Day $doy/$maxDoy",
    )
}

internal data class WorkProgressMetrics(
    val durationText: String,
    val elapsedLabel: String,
    val percent: Int,
    val filledSegments: Int,
)

internal fun computeWorkProgressMetrics(
    hour: Int,
    minute: Int,
    startHour: Int,
    lengthHours: Int,
): WorkProgressMetrics {
    val safeLen = lengthHours.coerceIn(1, 16)
    val totalMinutes = safeLen * 60
    val nowMins = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
    val startMins = startHour.coerceIn(0, 23) * 60
    val endMins = startMins + totalMinutes

    val elapsed = if (endMins <= 1440) {
        when {
            nowMins <= startMins -> 0
            nowMins >= endMins -> totalMinutes
            else -> nowMins - startMins
        }
    } else {
        // Overnight shift handling
        val wrappedEnd = endMins % 1440
        when {
            nowMins >= startMins -> (nowMins - startMins).coerceIn(0, totalMinutes)
            nowMins < wrappedEnd -> (1440 - startMins + nowMins).coerceIn(0, totalMinutes)
            else -> {
                val distToStart = startMins - nowMins
                val distFromEnd = nowMins - wrappedEnd
                if (distFromEnd <= distToStart) totalMinutes else 0
            }
        }
    }

    val remaining = (totalMinutes - elapsed).coerceAtLeast(0)
    val remH = remaining / 60
    val remM = remaining % 60
    val elapH = elapsed / 60
    val elapM = elapsed % 60
    val pct = ((elapsed * 100f) / totalMinutes.toFloat()).roundToInt().coerceIn(0, 100)
    val filled = ((elapsed.toFloat() / totalMinutes.toFloat()) * safeLen).roundToInt().coerceIn(0, safeLen)

    return WorkProgressMetrics(
        durationText = "${remH}h ${remM}m/$safeLen",
        elapsedLabel = "${elapH}h ${elapM}m elapsed",
        percent = pct,
        filledSegments = filled,
    )
}
