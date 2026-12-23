package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.backup.LauncherBackupManager
import com.example.data.reports.ImportedTaskRow
import com.example.ui.home.BackgroundTone
import com.example.ui.home.BorderContrastOption
import com.example.ui.home.CompassTargetMode
import com.example.ui.home.ExpenseEntry
import com.example.ui.home.GoalType
import com.example.ui.home.HomeGestureAction
import com.example.ui.home.HomeWidgetType
import com.example.ui.home.LauncherFontOption
import com.example.ui.home.LauncherFontScale
import com.example.ui.home.QuickDialContact
import com.example.ui.home.QuickLinkItem
import com.example.ui.home.QuickListItem
import com.example.ui.home.WidgetPanelSection
import com.example.ui.home.defaultWidgetPanelSections
import com.example.ui.home.TaskCategory
import com.example.ui.home.TaskRecurrence
import com.example.ui.home.TaskRemarkEntry
import com.example.ui.home.TaskStatus
import com.example.ui.home.TasbeehMemoryEntry
import com.example.ui.home.TextToneOption
import com.example.ui.home.ThemePreset
import com.example.ui.home.WorkspaceTask
import org.json.JSONArray
import org.json.JSONObject
import com.example.ui.home.currentMonthKey
import com.example.ui.home.findTasbeehIdByArabic
import com.example.ui.home.defaultAreaOptions
import com.example.ui.home.defaultBossOptions
import com.example.ui.home.defaultEnabledHomeWidgets
import com.example.ui.home.defaultExpenseCategories
import com.example.ui.home.defaultFavoriteAppKeys
import com.example.ui.home.defaultQuickAppKeys
import com.example.ui.home.defaultWorkspaceTasks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private val Context.noorPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_launcher_prefs")

data class LauncherPrefsSnapshot(
    val favoriteAppKeys: List<String> = defaultFavoriteAppKeys(),
    val quickAppKeys: List<String> = defaultQuickAppKeys(),
    val recentlyUsedKeys: List<String> = emptyList(),
    val zikrId: String = "subhanallah",
    val zikrArabic: String = "سُبْحَانَ اللَّهِ",
    val zikrCount: Int = 0,
    val zikrTarget: Int = 33,
    val zikrLifetimeCount: Int = 0,
    val tasbeehMemories: Map<String, TasbeehMemoryEntry> = emptyMap(),
    val dayStartHour: Int = 6,
    val dayStartMinute: Int = 0,
    val dayLengthHours: Int = 16,
    val workStartHour: Int = 10,
    val workLengthHours: Int = 9,
    val use24HourClock: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val weatherCity: String = "Makkah",
    val weatherLat: Double = 21.4225,
    val weatherLon: Double = 39.8262,
    val cachedTemp: String = "--\u00B0",
    val cachedHighLow: String = "\u2191--\u00B0 \u2193--\u00B0",
    val cachedWind: String = "--\u00B0",
    val cachedCondition: String = "Loading...",
    val cachedWeatherCode: Int = 2,
    val cachedWeatherUpdated: String = "",
    val compassTargetMode: CompassTargetMode = CompassTargetMode.WEST,
    val swipeUpAction: HomeGestureAction = HomeGestureAction.APP_DRAWER,
    val swipeDownAction: HomeGestureAction = HomeGestureAction.NOTIFICATION_PANEL,
    val swipeLeftAction: HomeGestureAction = HomeGestureAction.PHONE_APP,
    val bossOptions: List<String> = defaultBossOptions(),
    val areaOptions: List<String> = defaultAreaOptions(),
    val expenseCategories: List<String> = defaultExpenseCategories(),
    val workDeletePasswordHash: String = "",
    val workReviewEnabled: Boolean = true,
    val workReviewHour: Int = 10,
    val workReviewMinute: Int = 0,
    val personalReviewEnabled: Boolean = true,
    val personalReviewHour: Int = 20,
    val personalReviewMinute: Int = 0,
    val goalsReviewEnabled: Boolean = true,
    val goalsReviewHour: Int = 21,
    val goalsReviewMinute: Int = 0,
    val reviewAlarmSoundEnabled: Boolean = true,
    val lastWorkReviewedDate: String = "",
    val lastPersonalReviewedDate: String = "",
    val lastGoalsReviewedDate: String = "",
    val lastRecurrenceDate: String = "",
    val lastRecurrenceMonth: String = "",
    val lastNamazSyncKey: String = "",
    val themePreset: ThemePreset = ThemePreset.NEON_LIME,
    val accentColorHex: Long = ThemePreset.NEON_LIME.accentHex,
    val backgroundTone: BackgroundTone = BackgroundTone.SLATE_DARK,
    val textTone: TextToneOption = TextToneOption.PURE_WHITE,
    val borderContrast: BorderContrastOption = BorderContrastOption.DEFAULT,
    val fontOption: LauncherFontOption = LauncherFontOption.INTER,
    val fontScale: LauncherFontScale = LauncherFontScale.NORMAL,
    val cornerRadiusDp: Int = 16,
    val enabledHomeWidgets: List<HomeWidgetType> = defaultEnabledHomeWidgets(),
    val quickDialContacts: List<QuickDialContact> = emptyList(),
    val quickLinks: List<QuickLinkItem> = emptyList(),
    val widgetPanelNote: String = "",
    val enabledWidgetPanelSections: List<WidgetPanelSection> = defaultWidgetPanelSections(),
    val hasSeenStartGuide: Boolean = false,
)

interface LauncherStorage {
    fun observeTasks(): Flow<List<WorkspaceTask>>
    fun observeExpenses(): Flow<List<ExpenseEntry>>
    fun observeQuickList(): Flow<List<QuickListItem>>
    fun observePrefs(): Flow<LauncherPrefsSnapshot>
    suspend fun saveQuickList(items: List<QuickListItem>)
    suspend fun insertExpense(entry: ExpenseEntry): ExpenseEntry
    suspend fun updateExpense(entry: ExpenseEntry)
    suspend fun deleteExpense(expenseId: Int)
    suspend fun saveExpenseCategories(categories: List<String>)
    suspend fun ensureSeeded()
    suspend fun insertTask(
        title: String,
        category: TaskCategory,
        status: TaskStatus,
        dueLabel: String,
        bossName: String = "",
        areaName: String = "",
        remark: String = "",
        recurrence: TaskRecurrence = TaskRecurrence.ONCE,
        recurrenceDayOfWeek: Int? = null,
        goalType: GoalType? = null,
        goalConfigJson: String = "",
        monthKey: String = currentMonthKey(),
        dueDateMillis: Long? = null,
    ): WorkspaceTask
    suspend fun insertTasks(rows: List<ImportedTaskRow>): Int
    suspend fun updateTask(task: WorkspaceTask)
    suspend fun deleteTask(taskId: Int)
    suspend fun saveFavoriteAppKeys(keys: List<String>)
    suspend fun saveQuickAppKeys(keys: List<String>)
    suspend fun saveRecentAppKeys(keys: List<String>)
    suspend fun saveZikrState(
        zikrId: String,
        arabic: String,
        count: Int,
        target: Int,
        lifetime: Int,
        memories: Map<String, TasbeehMemoryEntry>,
    )
    suspend fun saveDaySchedule(startHour: Int, startMinute: Int, lengthHours: Int, use24Hour: Boolean)
    suspend fun saveWorkSchedule(startHour: Int, lengthHours: Int)
    suspend fun saveHapticEnabled(enabled: Boolean)
    suspend fun saveHasSeenStartGuide(seen: Boolean)
    suspend fun saveWeatherLocation(city: String, lat: Double, lon: Double)
    suspend fun saveWeatherSnapshot(
        temp: String,
        highLow: String,
        wind: String,
        condition: String,
        code: Int,
        updatedLabel: String,
    )
    suspend fun saveCompassTargetMode(mode: CompassTargetMode)
    suspend fun saveHomeGestures(
        swipeUp: HomeGestureAction,
        swipeDown: HomeGestureAction,
        swipeLeft: HomeGestureAction,
    )
    suspend fun saveBossOptions(options: List<String>)
    suspend fun saveAreaOptions(options: List<String>)
    suspend fun saveWorkDeletePasswordHash(hash: String)
    suspend fun saveReviewSettings(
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
    )
    suspend fun saveCategoryReviewedDate(category: TaskCategory, dateKey: String)
    suspend fun saveRecurrenceCheckpoint(dateKey: String, monthKey: String)
    suspend fun saveLastNamazSyncKey(syncKey: String)
    suspend fun saveThemePreset(preset: ThemePreset)
    suspend fun saveAccentColor(hex: Long)
    suspend fun saveBackgroundTone(tone: BackgroundTone)
    suspend fun saveTextTone(tone: TextToneOption)
    suspend fun saveBorderContrast(contrast: BorderContrastOption)
    suspend fun saveFontOption(option: LauncherFontOption)
    suspend fun saveFontScale(scale: LauncherFontScale)
    suspend fun saveCornerRadius(radiusDp: Int)
    suspend fun saveEnabledHomeWidgets(widgets: List<HomeWidgetType>)
    suspend fun saveQuickDialContacts(contacts: List<QuickDialContact>)
    suspend fun saveQuickLinks(links: List<QuickLinkItem>)
    suspend fun saveWidgetPanelNote(note: String)
    suspend fun saveEnabledWidgetPanelSections(sections: List<WidgetPanelSection>)
    suspend fun resetAllCustomization()
    suspend fun restoreMasterBackup(
        tasks: List<WorkspaceTask>,
        prefs: LauncherPrefsSnapshot,
        expenses: List<ExpenseEntry> = emptyList(),
    )
}

class InMemoryLauncherStorage : LauncherStorage {
    private val tasksFlow = MutableStateFlow(defaultWorkspaceTasks())
    private val expensesFlow = MutableStateFlow<List<ExpenseEntry>>(emptyList())
    private val quickListFlow = MutableStateFlow<List<QuickListItem>>(emptyList())
    private val prefsFlow = MutableStateFlow(LauncherPrefsSnapshot())
    private var nextId = 100
    private var nextExpenseId = 1

    override fun observeTasks(): Flow<List<WorkspaceTask>> = tasksFlow
    override fun observeExpenses(): Flow<List<ExpenseEntry>> = expensesFlow
    override fun observeQuickList(): Flow<List<QuickListItem>> = quickListFlow
    override fun observePrefs(): Flow<LauncherPrefsSnapshot> = prefsFlow
    override suspend fun saveQuickList(items: List<QuickListItem>) {
        quickListFlow.value = items
    }
    override suspend fun insertExpense(entry: ExpenseEntry): ExpenseEntry {
        val created = entry.copy(id = nextExpenseId++)
        expensesFlow.update { (listOf(created) + it).sortedWith(compareByDescending<ExpenseEntry> { e -> e.dateMillis }.thenByDescending { e -> e.id }) }
        return created
    }
    override suspend fun updateExpense(entry: ExpenseEntry) {
        expensesFlow.update { list -> list.map { if (it.id == entry.id) entry else it } }
    }
    override suspend fun deleteExpense(expenseId: Int) {
        expensesFlow.update { list -> list.filterNot { it.id == expenseId } }
    }
    override suspend fun saveExpenseCategories(categories: List<String>) {
        prefsFlow.update { it.copy(expenseCategories = categories) }
    }
    override suspend fun ensureSeeded() = Unit

    override suspend fun insertTask(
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
        goalConfigJson: String,
        monthKey: String,
        dueDateMillis: Long?,
    ): WorkspaceTask {
        val cleanRemark = remark.trim()
        val initialHistory = if (cleanRemark.isNotEmpty()) {
            listOf(TaskRemarkEntry(text = cleanRemark, timestampMillis = System.currentTimeMillis()))
        } else {
            emptyList()
        }
        val created = WorkspaceTask(
            id = nextId++,
            title = title,
            category = category,
            status = status,
            dueLabel = dueLabel,
            isCompleted = status == TaskStatus.DONE,
            bossName = bossName,
            areaName = areaName,
            remark = cleanRemark,
            remarkHistory = initialHistory,
            recurrence = recurrence,
            recurrenceDayOfWeek = recurrenceDayOfWeek,
            goalType = goalType,
            goalConfigJson = goalConfigJson,
            monthKey = monthKey,
            dueDateMillis = dueDateMillis,
        )
        tasksFlow.update { listOf(created) + it }
        return created
    }

    override suspend fun insertTasks(rows: List<ImportedTaskRow>): Int {
        val valid = rows.filter { it.title.isNotBlank() }
        if (valid.isEmpty()) return 0
        val created = valid.map { row ->
            WorkspaceTask(
                id = nextId++,
                title = row.title.trim(),
                category = row.category,
                status = row.status,
                dueLabel = row.dueLabel.ifBlank { "Today" },
                isCompleted = row.status == TaskStatus.DONE,
            )
        }
        tasksFlow.update { created.reversed() + it }
        return created.size
    }

    override suspend fun updateTask(task: WorkspaceTask) {
        tasksFlow.update { list -> list.map { if (it.id == task.id) task else it } }
    }

    override suspend fun deleteTask(taskId: Int) {
        tasksFlow.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun saveFavoriteAppKeys(keys: List<String>) {
        prefsFlow.update { it.copy(favoriteAppKeys = keys) }
    }

    override suspend fun saveQuickAppKeys(keys: List<String>) {
        prefsFlow.update { it.copy(quickAppKeys = keys) }
    }

    override suspend fun saveRecentAppKeys(keys: List<String>) {
        prefsFlow.update { it.copy(recentlyUsedKeys = keys) }
    }

    override suspend fun saveZikrState(
        zikrId: String,
        arabic: String,
        count: Int,
        target: Int,
        lifetime: Int,
        memories: Map<String, TasbeehMemoryEntry>,
    ) {
        prefsFlow.update {
            it.copy(
                zikrId = zikrId,
                zikrArabic = arabic,
                zikrCount = count,
                zikrTarget = target,
                zikrLifetimeCount = lifetime,
                tasbeehMemories = memories,
            )
        }
    }

    override suspend fun saveDaySchedule(startHour: Int, startMinute: Int, lengthHours: Int, use24Hour: Boolean) {
        prefsFlow.update {
            it.copy(dayStartHour = startHour, dayStartMinute = startMinute, dayLengthHours = lengthHours, use24HourClock = use24Hour)
        }
    }

    override suspend fun saveWorkSchedule(startHour: Int, lengthHours: Int) {
        prefsFlow.update {
            it.copy(workStartHour = startHour, workLengthHours = lengthHours)
        }
    }

    override suspend fun saveHapticEnabled(enabled: Boolean) {
        prefsFlow.update { it.copy(hapticFeedbackEnabled = enabled) }
    }

    override suspend fun saveHasSeenStartGuide(seen: Boolean) {
        prefsFlow.update { it.copy(hasSeenStartGuide = seen) }
    }

    override suspend fun saveWeatherLocation(city: String, lat: Double, lon: Double) {
        prefsFlow.update { it.copy(weatherCity = city, weatherLat = lat, weatherLon = lon) }
    }

    override suspend fun saveWeatherSnapshot(
        temp: String,
        highLow: String,
        wind: String,
        condition: String,
        code: Int,
        updatedLabel: String,
    ) {
        prefsFlow.update {
            it.copy(
                cachedTemp = temp,
                cachedHighLow = highLow,
                cachedWind = wind,
                cachedCondition = condition,
                cachedWeatherCode = code,
                cachedWeatherUpdated = updatedLabel,
            )
        }
    }

    override suspend fun saveCompassTargetMode(mode: CompassTargetMode) {
        prefsFlow.update { it.copy(compassTargetMode = mode) }
    }

    override suspend fun saveHomeGestures(
        swipeUp: HomeGestureAction,
        swipeDown: HomeGestureAction,
        swipeLeft: HomeGestureAction,
    ) {
        prefsFlow.update {
            it.copy(swipeUpAction = swipeUp, swipeDownAction = swipeDown, swipeLeftAction = swipeLeft)
        }
    }

    override suspend fun saveBossOptions(options: List<String>) {
        prefsFlow.update { it.copy(bossOptions = options) }
    }

    override suspend fun saveAreaOptions(options: List<String>) {
        prefsFlow.update { it.copy(areaOptions = options) }
    }

    override suspend fun saveWorkDeletePasswordHash(hash: String) {
        prefsFlow.update { it.copy(workDeletePasswordHash = hash) }
    }

    override suspend fun saveReviewSettings(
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
    ) {
        prefsFlow.update {
            it.copy(
                workReviewEnabled = workEnabled,
                workReviewHour = workHour,
                workReviewMinute = workMinute,
                personalReviewEnabled = personalEnabled,
                personalReviewHour = personalHour,
                personalReviewMinute = personalMinute,
                goalsReviewEnabled = goalsEnabled,
                goalsReviewHour = goalsHour,
                goalsReviewMinute = goalsMinute,
                reviewAlarmSoundEnabled = alarmSoundEnabled,
            )
        }
    }

    override suspend fun saveCategoryReviewedDate(category: TaskCategory, dateKey: String) {
        prefsFlow.update {
            when (category) {
                TaskCategory.WORK -> it.copy(lastWorkReviewedDate = dateKey)
                TaskCategory.PERSONAL -> it.copy(lastPersonalReviewedDate = dateKey)
                TaskCategory.GOALS -> it.copy(lastGoalsReviewedDate = dateKey)
            }
        }
    }

    override suspend fun saveRecurrenceCheckpoint(dateKey: String, monthKey: String) {
        prefsFlow.update { it.copy(lastRecurrenceDate = dateKey, lastRecurrenceMonth = monthKey) }
    }

    override suspend fun saveLastNamazSyncKey(syncKey: String) {
        prefsFlow.update { it.copy(lastNamazSyncKey = syncKey) }
    }

    override suspend fun saveThemePreset(preset: ThemePreset) {
        prefsFlow.update {
            it.copy(
                themePreset = preset,
                accentColorHex = preset.accentHex,
                backgroundTone = preset.backgroundTone,
            )
        }
    }

    override suspend fun saveAccentColor(hex: Long) {
        prefsFlow.update { it.copy(accentColorHex = hex) }
    }

    override suspend fun saveBackgroundTone(tone: BackgroundTone) {
        prefsFlow.update { it.copy(backgroundTone = tone) }
    }

    override suspend fun saveTextTone(tone: TextToneOption) {
        prefsFlow.update { it.copy(textTone = tone) }
    }

    override suspend fun saveBorderContrast(contrast: BorderContrastOption) {
        prefsFlow.update { it.copy(borderContrast = contrast) }
    }

    override suspend fun saveFontOption(option: LauncherFontOption) {
        prefsFlow.update { it.copy(fontOption = option) }
    }

    override suspend fun saveFontScale(scale: LauncherFontScale) {
        prefsFlow.update { it.copy(fontScale = scale) }
    }

    override suspend fun saveCornerRadius(radiusDp: Int) {
        prefsFlow.update { it.copy(cornerRadiusDp = radiusDp.coerceIn(0, 28)) }
    }

    override suspend fun saveEnabledHomeWidgets(widgets: List<HomeWidgetType>) {
        prefsFlow.update { it.copy(enabledHomeWidgets = widgets) }
    }

    override suspend fun saveQuickDialContacts(contacts: List<QuickDialContact>) {
        prefsFlow.update { it.copy(quickDialContacts = contacts) }
    }

    override suspend fun saveQuickLinks(links: List<QuickLinkItem>) {
        prefsFlow.update { it.copy(quickLinks = links) }
    }

    override suspend fun saveWidgetPanelNote(note: String) {
        prefsFlow.update { it.copy(widgetPanelNote = note) }
    }

    override suspend fun saveEnabledWidgetPanelSections(sections: List<WidgetPanelSection>) {
        prefsFlow.update { it.copy(enabledWidgetPanelSections = sections) }
    }

    override suspend fun resetAllCustomization() {
        prefsFlow.update {
            it.copy(
                themePreset = ThemePreset.NEON_LIME,
                accentColorHex = ThemePreset.NEON_LIME.accentHex,
                backgroundTone = BackgroundTone.SLATE_DARK,
                textTone = TextToneOption.PURE_WHITE,
                borderContrast = BorderContrastOption.DEFAULT,
                fontOption = LauncherFontOption.INTER,
                fontScale = LauncherFontScale.NORMAL,
                cornerRadiusDp = 16,
                enabledHomeWidgets = defaultEnabledHomeWidgets(),
                dayStartHour = 6,
                dayStartMinute = 0,
                dayLengthHours = 16,
                workStartHour = 10,
                workLengthHours = 9,
                use24HourClock = false,
                hapticFeedbackEnabled = true,
                compassTargetMode = CompassTargetMode.WEST,
                swipeUpAction = HomeGestureAction.APP_DRAWER,
                swipeDownAction = HomeGestureAction.NOTIFICATION_PANEL,
                swipeLeftAction = HomeGestureAction.PHONE_APP,
            )
        }
    }

    override suspend fun restoreMasterBackup(
        tasks: List<WorkspaceTask>,
        prefs: LauncherPrefsSnapshot,
        expenses: List<ExpenseEntry>,
    ) {
        val normalizedTasks = tasks.mapIndexed { index, task ->
            val cleanId = if (task.id > 0) task.id else (nextId + index)
            task.copy(id = cleanId)
        }
        nextId = (normalizedTasks.maxOfOrNull { it.id } ?: nextId) + 1
        tasksFlow.value = normalizedTasks

        val normalizedExpenses = expenses.mapIndexed { index, exp ->
            val cleanId = if (exp.id > 0) exp.id else (nextExpenseId + index)
            exp.copy(id = cleanId)
        }
        nextExpenseId = (normalizedExpenses.maxOfOrNull { it.id } ?: nextExpenseId) + 1
        expensesFlow.value = normalizedExpenses.sortedWith(
            compareByDescending<ExpenseEntry> { it.dateMillis }.thenByDescending { it.id },
        )
        prefsFlow.value = prefs
    }
}

class AndroidLauncherStorage(
    private val context: Context,
    private val taskDao: WorkspaceTaskDao = NoorDatabase.getInstance(context).workspaceTaskDao(),
    private val expenseDao: ExpenseDao = NoorDatabase.getInstance(context).expenseDao(),
) : LauncherStorage {

    private object Keys {
        val FAVORITE_KEYS = stringPreferencesKey("favorite_app_keys")
        val QUICK_APP_KEYS = stringPreferencesKey("quick_app_keys")
        val RECENT_KEYS = stringPreferencesKey("recent_app_keys")
        val ZIKR_ID = stringPreferencesKey("zikr_id")
        val ZIKR_ARABIC = stringPreferencesKey("zikr_arabic")
        val ZIKR_COUNT = intPreferencesKey("zikr_count")
        val ZIKR_TARGET = intPreferencesKey("zikr_target")
        val ZIKR_LIFETIME = intPreferencesKey("zikr_lifetime")
        val TASBEEH_MEMORIES_JSON = stringPreferencesKey("tasbeeh_memories_json")
        val DAY_START_HOUR = intPreferencesKey("day_start_hour")
        val DAY_START_MINUTE = intPreferencesKey("day_start_minute")
        val DAY_LENGTH_HOURS = intPreferencesKey("day_length_hours")
        val WORK_START_HOUR = intPreferencesKey("work_start_hour")
        val WORK_LENGTH_HOURS = intPreferencesKey("work_length_hours")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val CACHED_TEMP = stringPreferencesKey("cached_temp")
        val CACHED_HIGH_LOW = stringPreferencesKey("cached_high_low")
        val CACHED_WIND = stringPreferencesKey("cached_wind")
        val CACHED_CONDITION = stringPreferencesKey("cached_condition")
        val CACHED_WEATHER_CODE = intPreferencesKey("cached_weather_code")
        val CACHED_WEATHER_UPDATED = stringPreferencesKey("cached_weather_updated")
        val COMPASS_TARGET_MODE = stringPreferencesKey("compass_target_mode")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
        val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        val BOSS_OPTIONS = stringPreferencesKey("boss_options")
        val AREA_OPTIONS = stringPreferencesKey("area_options")
        val EXPENSE_CATEGORIES = stringPreferencesKey("expense_categories")
        val WORK_DELETE_PASSWORD_HASH = stringPreferencesKey("work_delete_password_hash")
        val WORK_REVIEW_ENABLED = booleanPreferencesKey("work_review_enabled")
        val WORK_REVIEW_HOUR = intPreferencesKey("work_review_hour")
        val WORK_REVIEW_MINUTE = intPreferencesKey("work_review_minute")
        val PERSONAL_REVIEW_ENABLED = booleanPreferencesKey("personal_review_enabled")
        val PERSONAL_REVIEW_HOUR = intPreferencesKey("personal_review_hour")
        val PERSONAL_REVIEW_MINUTE = intPreferencesKey("personal_review_minute")
        val GOALS_REVIEW_ENABLED = booleanPreferencesKey("goals_review_enabled")
        val GOALS_REVIEW_HOUR = intPreferencesKey("goals_review_hour")
        val GOALS_REVIEW_MINUTE = intPreferencesKey("goals_review_minute")
        val REVIEW_ALARM_SOUND = booleanPreferencesKey("review_alarm_sound")
        val LAST_WORK_REVIEWED = stringPreferencesKey("last_work_reviewed")
        val LAST_PERSONAL_REVIEWED = stringPreferencesKey("last_personal_reviewed")
        val LAST_GOALS_REVIEWED = stringPreferencesKey("last_goals_reviewed")
        val LAST_RECURRENCE_DATE = stringPreferencesKey("last_recurrence_date")
        val LAST_RECURRENCE_MONTH = stringPreferencesKey("last_recurrence_month")
        val LAST_NAMAZ_SYNC_KEY = stringPreferencesKey("last_namaz_sync_key")
        val SEEDED_TASKS = booleanPreferencesKey("seeded_initial_tasks")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val ACCENT_COLOR_HEX = longPreferencesKey("accent_color_hex")
        val BACKGROUND_TONE = stringPreferencesKey("background_tone")
        val TEXT_TONE = stringPreferencesKey("text_tone")
        val BORDER_CONTRAST = stringPreferencesKey("border_contrast")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val CORNER_RADIUS_DP = intPreferencesKey("corner_radius_dp")
        val ENABLED_HOME_WIDGETS = stringPreferencesKey("enabled_home_widgets")
        val EXPENSE_WIDGET_SEEDED = booleanPreferencesKey("expense_widget_seeded")
        val QUICK_LIST_JSON = stringPreferencesKey("quick_list_json")
        val QUICK_DIAL_JSON = stringPreferencesKey("quick_dial_json")
        val QUICK_LINKS_JSON = stringPreferencesKey("quick_links_json")
        val WIDGET_PANEL_NOTE = stringPreferencesKey("widget_panel_note")
        val WIDGET_PANEL_SECTIONS = stringPreferencesKey("widget_panel_sections")
        val HAS_SEEN_START_GUIDE = booleanPreferencesKey("has_seen_start_guide")
    }

    private val dataStore = context.applicationContext.noorPrefsDataStore

    override fun observeTasks(): Flow<List<WorkspaceTask>> =
        taskDao.observeAllTasks().map { entities -> entities.map { it.toDomain() } }

    override fun observeExpenses(): Flow<List<ExpenseEntry>> =
        expenseDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun insertExpense(entry: ExpenseEntry): ExpenseEntry {
        val rowId = expenseDao.insert(entry.copy(id = 0).toEntity())
        return entry.copy(id = rowId.toInt())
    }

    override suspend fun updateExpense(entry: ExpenseEntry) {
        expenseDao.update(entry.toEntity())
    }

    override suspend fun deleteExpense(expenseId: Int) {
        expenseDao.deleteById(expenseId)
    }

    override suspend fun saveExpenseCategories(categories: List<String>) {
        dataStore.edit { it[Keys.EXPENSE_CATEGORIES] = categories.joinToString("|") }
    }

    override fun observeQuickList(): Flow<List<QuickListItem>> =
        dataStore.data.map { prefs -> decodeQuickListJson(prefs[Keys.QUICK_LIST_JSON]) }

    override suspend fun saveQuickList(items: List<QuickListItem>) {
        dataStore.edit { it[Keys.QUICK_LIST_JSON] = encodeQuickListJson(items) }
    }

    override fun observePrefs(): Flow<LauncherPrefsSnapshot> =
        dataStore.data.map { prefs ->
            val favRaw = prefs[Keys.FAVORITE_KEYS]
            val favList = if (favRaw != null) {
                favRaw.split("|").filter { it.isNotBlank() }
            } else {
                defaultFavoriteAppKeys()
            }
            val quickRaw = prefs[Keys.QUICK_APP_KEYS]
            val quickList = if (quickRaw != null) {
                if (quickRaw == "__NONE__") emptyList() else quickRaw.split("|").filter { it.isNotBlank() }
            } else {
                defaultQuickAppKeys()
            }
            val recentRaw = prefs[Keys.RECENT_KEYS]
            val recentList = if (recentRaw != null) {
                recentRaw.split("|").filter { it.isNotBlank() }
            } else {
                emptyList()
            }
            val widgetsRaw = prefs[Keys.ENABLED_HOME_WIDGETS]
            val expenseSeeded = prefs[Keys.EXPENSE_WIDGET_SEEDED] == true
            val widgetsList = if (widgetsRaw != null) {
                if (widgetsRaw == "__NONE__") {
                    emptyList()
                } else {
                    val parsed = widgetsRaw.split("|").mapNotNull { token ->
                        HomeWidgetType.entries.find { it.name == token }
                    }.toMutableList()
                    if (!expenseSeeded && HomeWidgetType.EXPENSE_SUMMARY !in parsed) {
                        val catIdx = parsed.indexOf(HomeWidgetType.CATEGORY_COUNTS)
                        if (catIdx >= 0) {
                            parsed.add(catIdx + 1, HomeWidgetType.EXPENSE_SUMMARY)
                        } else {
                            val dockIdx = parsed.indexOf(HomeWidgetType.FAVORITES_DOCK)
                            if (dockIdx >= 0) parsed.add(dockIdx, HomeWidgetType.EXPENSE_SUMMARY)
                            else parsed.add(HomeWidgetType.EXPENSE_SUMMARY)
                        }
                    }
                    parsed
                }
            } else {
                defaultEnabledHomeWidgets()
            }
            val bossRaw = prefs[Keys.BOSS_OPTIONS]
            val bossList = bossRaw?.split("|")?.filter { it.isNotBlank() } ?: defaultBossOptions()
            val areaRaw = prefs[Keys.AREA_OPTIONS]
            val areaList = areaRaw?.split("|")?.filter { it.isNotBlank() } ?: defaultAreaOptions()
            val expenseCatRaw = prefs[Keys.EXPENSE_CATEGORIES]
            val expenseCatList = expenseCatRaw?.split("|")?.filter { it.isNotBlank() } ?: defaultExpenseCategories()

            val legacyArabic = prefs[Keys.ZIKR_ARABIC] ?: "سُبْحَانَ اللَّهِ"
            val legacyCount = prefs[Keys.ZIKR_COUNT] ?: 0
            val legacyTarget = prefs[Keys.ZIKR_TARGET] ?: 33
            val legacyLifetime = prefs[Keys.ZIKR_LIFETIME] ?: 0
            val decodedMemories = LauncherBackupManager.decodeTasbeehMemoriesJson(prefs[Keys.TASBEEH_MEMORIES_JSON])
            val resolvedZikrId = prefs[Keys.ZIKR_ID]?.takeIf { it.isNotBlank() }
                ?: findTasbeehIdByArabic(legacyArabic, decodedMemories)
            val hydratedMemories = if (decodedMemories.isEmpty() && (legacyCount > 0 || legacyLifetime > 0)) {
                mapOf(
                    resolvedZikrId to TasbeehMemoryEntry(
                        id = resolvedZikrId,
                        arabic = legacyArabic,
                        currentCount = legacyCount,
                        target = legacyTarget,
                        allTimeCount = legacyLifetime.coerceAtLeast(legacyCount),
                    ),
                )
            } else {
                decodedMemories
            }

            LauncherPrefsSnapshot(
                favoriteAppKeys = favList,
                quickAppKeys = quickList,
                recentlyUsedKeys = recentList,
                zikrId = resolvedZikrId,
                zikrArabic = legacyArabic,
                zikrCount = legacyCount,
                zikrTarget = legacyTarget,
                zikrLifetimeCount = legacyLifetime,
                tasbeehMemories = hydratedMemories,
                dayStartHour = prefs[Keys.DAY_START_HOUR] ?: 6,
                dayStartMinute = prefs[Keys.DAY_START_MINUTE] ?: 0,
                dayLengthHours = prefs[Keys.DAY_LENGTH_HOURS] ?: 16,
                workStartHour = prefs[Keys.WORK_START_HOUR] ?: 10,
                workLengthHours = prefs[Keys.WORK_LENGTH_HOURS] ?: 9,
                use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                hasSeenStartGuide = prefs[Keys.HAS_SEEN_START_GUIDE] ?: false,
                weatherCity = prefs[Keys.WEATHER_CITY] ?: "Makkah",
                weatherLat = prefs[Keys.WEATHER_LAT] ?: 21.4225,
                weatherLon = prefs[Keys.WEATHER_LON] ?: 39.8262,
                cachedTemp = prefs[Keys.CACHED_TEMP] ?: "--\u00B0",
                cachedHighLow = prefs[Keys.CACHED_HIGH_LOW] ?: "\u2191--\u00B0 \u2193--\u00B0",
                cachedWind = prefs[Keys.CACHED_WIND] ?: "--\u00B0",
                cachedCondition = prefs[Keys.CACHED_CONDITION] ?: "Loading...",
                cachedWeatherCode = prefs[Keys.CACHED_WEATHER_CODE] ?: 2,
                cachedWeatherUpdated = prefs[Keys.CACHED_WEATHER_UPDATED] ?: "",
                compassTargetMode = enumByName(prefs[Keys.COMPASS_TARGET_MODE], CompassTargetMode.WEST),
                swipeUpAction = enumByName(prefs[Keys.SWIPE_UP_ACTION], HomeGestureAction.APP_DRAWER),
                swipeDownAction = enumByName(prefs[Keys.SWIPE_DOWN_ACTION], HomeGestureAction.NOTIFICATION_PANEL),
                swipeLeftAction = enumByName(prefs[Keys.SWIPE_LEFT_ACTION], HomeGestureAction.PHONE_APP),
                bossOptions = bossList,
                areaOptions = areaList,
                expenseCategories = expenseCatList,
                workDeletePasswordHash = prefs[Keys.WORK_DELETE_PASSWORD_HASH] ?: "",
                workReviewEnabled = prefs[Keys.WORK_REVIEW_ENABLED] ?: true,
                workReviewHour = prefs[Keys.WORK_REVIEW_HOUR] ?: 10,
                workReviewMinute = prefs[Keys.WORK_REVIEW_MINUTE] ?: 0,
                personalReviewEnabled = prefs[Keys.PERSONAL_REVIEW_ENABLED] ?: true,
                personalReviewHour = prefs[Keys.PERSONAL_REVIEW_HOUR] ?: 20,
                personalReviewMinute = prefs[Keys.PERSONAL_REVIEW_MINUTE] ?: 0,
                goalsReviewEnabled = prefs[Keys.GOALS_REVIEW_ENABLED] ?: true,
                goalsReviewHour = prefs[Keys.GOALS_REVIEW_HOUR] ?: 21,
                goalsReviewMinute = prefs[Keys.GOALS_REVIEW_MINUTE] ?: 0,
                reviewAlarmSoundEnabled = prefs[Keys.REVIEW_ALARM_SOUND] ?: true,
                lastWorkReviewedDate = prefs[Keys.LAST_WORK_REVIEWED] ?: "",
                lastPersonalReviewedDate = prefs[Keys.LAST_PERSONAL_REVIEWED] ?: "",
                lastGoalsReviewedDate = prefs[Keys.LAST_GOALS_REVIEWED] ?: "",
                lastRecurrenceDate = prefs[Keys.LAST_RECURRENCE_DATE] ?: "",
                lastRecurrenceMonth = prefs[Keys.LAST_RECURRENCE_MONTH] ?: "",
                lastNamazSyncKey = prefs[Keys.LAST_NAMAZ_SYNC_KEY] ?: "",
                themePreset = enumByName(prefs[Keys.THEME_PRESET], ThemePreset.NEON_LIME),
                accentColorHex = prefs[Keys.ACCENT_COLOR_HEX] ?: ThemePreset.NEON_LIME.accentHex,
                backgroundTone = enumByName(prefs[Keys.BACKGROUND_TONE], BackgroundTone.SLATE_DARK),
                textTone = enumByName(prefs[Keys.TEXT_TONE], TextToneOption.PURE_WHITE),
                borderContrast = enumByName(prefs[Keys.BORDER_CONTRAST], BorderContrastOption.DEFAULT),
                fontOption = enumByName(prefs[Keys.FONT_OPTION], LauncherFontOption.INTER),
                fontScale = enumByName(prefs[Keys.FONT_SCALE], LauncherFontScale.NORMAL),
                cornerRadiusDp = (prefs[Keys.CORNER_RADIUS_DP] ?: 16).coerceIn(0, 28),
                enabledHomeWidgets = widgetsList,
                quickDialContacts = decodeQuickDialJson(prefs[Keys.QUICK_DIAL_JSON]),
                quickLinks = decodeQuickLinksJson(prefs[Keys.QUICK_LINKS_JSON]),
                widgetPanelNote = prefs[Keys.WIDGET_PANEL_NOTE] ?: "",
                enabledWidgetPanelSections = decodeWidgetPanelSections(prefs[Keys.WIDGET_PANEL_SECTIONS]),
            )
        }

    override suspend fun ensureSeeded() {
        val prefs = dataStore.data.first()
        val alreadySeeded = prefs[Keys.SEEDED_TASKS] ?: false
        if (!alreadySeeded && taskDao.countTasks() == 0) {
            val defaults = defaultWorkspaceTasks().mapIndexed { index, task ->
                task.copy(id = 0).toEntity(createdAt = System.currentTimeMillis() - index * 1000L)
            }
            taskDao.insertAll(defaults)
            dataStore.edit { it[Keys.SEEDED_TASKS] = true }
        }
    }

    override suspend fun insertTask(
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
        goalConfigJson: String,
        monthKey: String,
        dueDateMillis: Long?,
    ): WorkspaceTask {
        val cleanRemark = remark.trim()
        val initialHistory = if (cleanRemark.isNotEmpty()) {
            listOf(TaskRemarkEntry(text = cleanRemark, timestampMillis = System.currentTimeMillis()))
        } else {
            emptyList()
        }
        val entity = WorkspaceTaskEntity(
            id = 0,
            title = title,
            category = category.name,
            status = status.name,
            dueLabel = dueLabel,
            isCompleted = status == TaskStatus.DONE,
            bossName = bossName,
            areaName = areaName,
            remark = cleanRemark,
            remarkHistoryJson = LauncherBackupManager.encodeRemarkHistoryJson(initialHistory),
            recurrence = recurrence.name,
            recurrenceDayOfWeek = recurrenceDayOfWeek,
            goalType = goalType?.name,
            goalConfigJson = goalConfigJson.ifBlank { "{}" },
            monthKey = monthKey,
            dueDateMillis = dueDateMillis,
        )
        val newId = taskDao.insertTask(entity).toInt()
        return entity.copy(id = newId).toDomain()
    }

    override suspend fun insertTasks(rows: List<ImportedTaskRow>): Int {
        val valid = rows.filter { it.title.isNotBlank() }
        if (valid.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val month = currentMonthKey()
        val entities = valid.mapIndexed { index, row ->
            WorkspaceTaskEntity(
                id = 0,
                title = row.title.trim(),
                category = row.category.name,
                status = row.status.name,
                dueLabel = row.dueLabel.ifBlank { "Today" },
                isCompleted = row.status == TaskStatus.DONE,
                createdAt = now + index,
                monthKey = month,
            )
        }
        taskDao.insertAll(entities)
        return entities.size
    }

    override suspend fun updateTask(task: WorkspaceTask) {
        taskDao.updateTask(task.toEntity())
    }

    override suspend fun deleteTask(taskId: Int) {
        taskDao.deleteTaskById(taskId)
    }

    override suspend fun saveFavoriteAppKeys(keys: List<String>) {
        dataStore.edit { it[Keys.FAVORITE_KEYS] = keys.joinToString("|") }
    }

    override suspend fun saveQuickAppKeys(keys: List<String>) {
        dataStore.edit {
            it[Keys.QUICK_APP_KEYS] = if (keys.isEmpty()) "__NONE__" else keys.joinToString("|")
        }
    }

    override suspend fun saveRecentAppKeys(keys: List<String>) {
        dataStore.edit { it[Keys.RECENT_KEYS] = keys.joinToString("|") }
    }

    override suspend fun saveZikrState(
        zikrId: String,
        arabic: String,
        count: Int,
        target: Int,
        lifetime: Int,
        memories: Map<String, TasbeehMemoryEntry>,
    ) {
        val encoded = LauncherBackupManager.encodeTasbeehMemoriesJson(memories)
        dataStore.edit {
            it[Keys.ZIKR_ID] = zikrId
            it[Keys.ZIKR_ARABIC] = arabic
            it[Keys.ZIKR_COUNT] = count
            it[Keys.ZIKR_TARGET] = target
            it[Keys.ZIKR_LIFETIME] = lifetime
            it[Keys.TASBEEH_MEMORIES_JSON] = encoded
        }
    }

    override suspend fun saveDaySchedule(startHour: Int, startMinute: Int, lengthHours: Int, use24Hour: Boolean) {
        dataStore.edit {
            it[Keys.DAY_START_HOUR] = startHour
            it[Keys.DAY_START_MINUTE] = startMinute
            it[Keys.DAY_LENGTH_HOURS] = lengthHours
            it[Keys.USE_24H_CLOCK] = use24Hour
        }
    }

    override suspend fun saveWorkSchedule(startHour: Int, lengthHours: Int) {
        dataStore.edit {
            it[Keys.WORK_START_HOUR] = startHour
            it[Keys.WORK_LENGTH_HOURS] = lengthHours
        }
    }

    override suspend fun saveHapticEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    override suspend fun saveHasSeenStartGuide(seen: Boolean) {
        dataStore.edit { it[Keys.HAS_SEEN_START_GUIDE] = seen }
    }

    override suspend fun saveWeatherLocation(city: String, lat: Double, lon: Double) {
        dataStore.edit {
            it[Keys.WEATHER_CITY] = city
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
        }
    }

    override suspend fun saveWeatherSnapshot(
        temp: String,
        highLow: String,
        wind: String,
        condition: String,
        code: Int,
        updatedLabel: String,
    ) {
        dataStore.edit {
            it[Keys.CACHED_TEMP] = temp
            it[Keys.CACHED_HIGH_LOW] = highLow
            it[Keys.CACHED_WIND] = wind
            it[Keys.CACHED_CONDITION] = condition
            it[Keys.CACHED_WEATHER_CODE] = code
            it[Keys.CACHED_WEATHER_UPDATED] = updatedLabel
        }
    }

    override suspend fun saveCompassTargetMode(mode: CompassTargetMode) {
        dataStore.edit { it[Keys.COMPASS_TARGET_MODE] = mode.name }
    }

    override suspend fun saveHomeGestures(
        swipeUp: HomeGestureAction,
        swipeDown: HomeGestureAction,
        swipeLeft: HomeGestureAction,
    ) {
        dataStore.edit {
            it[Keys.SWIPE_UP_ACTION] = swipeUp.name
            it[Keys.SWIPE_DOWN_ACTION] = swipeDown.name
            it[Keys.SWIPE_LEFT_ACTION] = swipeLeft.name
        }
    }

    override suspend fun saveBossOptions(options: List<String>) {
        dataStore.edit { it[Keys.BOSS_OPTIONS] = options.joinToString("|") }
    }

    override suspend fun saveAreaOptions(options: List<String>) {
        dataStore.edit { it[Keys.AREA_OPTIONS] = options.joinToString("|") }
    }

    override suspend fun saveWorkDeletePasswordHash(hash: String) {
        dataStore.edit { it[Keys.WORK_DELETE_PASSWORD_HASH] = hash }
    }

    override suspend fun saveReviewSettings(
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
    ) {
        dataStore.edit {
            it[Keys.WORK_REVIEW_ENABLED] = workEnabled
            it[Keys.WORK_REVIEW_HOUR] = workHour
            it[Keys.WORK_REVIEW_MINUTE] = workMinute
            it[Keys.PERSONAL_REVIEW_ENABLED] = personalEnabled
            it[Keys.PERSONAL_REVIEW_HOUR] = personalHour
            it[Keys.PERSONAL_REVIEW_MINUTE] = personalMinute
            it[Keys.GOALS_REVIEW_ENABLED] = goalsEnabled
            it[Keys.GOALS_REVIEW_HOUR] = goalsHour
            it[Keys.GOALS_REVIEW_MINUTE] = goalsMinute
            it[Keys.REVIEW_ALARM_SOUND] = alarmSoundEnabled
        }
    }

    override suspend fun saveCategoryReviewedDate(category: TaskCategory, dateKey: String) {
        dataStore.edit {
            when (category) {
                TaskCategory.WORK -> it[Keys.LAST_WORK_REVIEWED] = dateKey
                TaskCategory.PERSONAL -> it[Keys.LAST_PERSONAL_REVIEWED] = dateKey
                TaskCategory.GOALS -> it[Keys.LAST_GOALS_REVIEWED] = dateKey
            }
        }
    }

    override suspend fun saveRecurrenceCheckpoint(dateKey: String, monthKey: String) {
        dataStore.edit {
            it[Keys.LAST_RECURRENCE_DATE] = dateKey
            it[Keys.LAST_RECURRENCE_MONTH] = monthKey
        }
    }

    override suspend fun saveLastNamazSyncKey(syncKey: String) {
        dataStore.edit { it[Keys.LAST_NAMAZ_SYNC_KEY] = syncKey }
    }

    override suspend fun saveThemePreset(preset: ThemePreset) {
        dataStore.edit {
            it[Keys.THEME_PRESET] = preset.name
            it[Keys.ACCENT_COLOR_HEX] = preset.accentHex
            it[Keys.BACKGROUND_TONE] = preset.backgroundTone.name
        }
    }

    override suspend fun saveAccentColor(hex: Long) {
        dataStore.edit { it[Keys.ACCENT_COLOR_HEX] = hex }
    }

    override suspend fun saveBackgroundTone(tone: BackgroundTone) {
        dataStore.edit { it[Keys.BACKGROUND_TONE] = tone.name }
    }

    override suspend fun saveTextTone(tone: TextToneOption) {
        dataStore.edit { it[Keys.TEXT_TONE] = tone.name }
    }

    override suspend fun saveBorderContrast(contrast: BorderContrastOption) {
        dataStore.edit { it[Keys.BORDER_CONTRAST] = contrast.name }
    }

    override suspend fun saveFontOption(option: LauncherFontOption) {
        dataStore.edit { it[Keys.FONT_OPTION] = option.name }
    }

    override suspend fun saveFontScale(scale: LauncherFontScale) {
        dataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }

    override suspend fun saveCornerRadius(radiusDp: Int) {
        dataStore.edit { it[Keys.CORNER_RADIUS_DP] = radiusDp.coerceIn(0, 28) }
    }

    override suspend fun saveEnabledHomeWidgets(widgets: List<HomeWidgetType>) {
        dataStore.edit {
            it[Keys.EXPENSE_WIDGET_SEEDED] = true
            it[Keys.ENABLED_HOME_WIDGETS] = if (widgets.isEmpty()) {
                "__NONE__"
            } else {
                widgets.joinToString("|") { w -> w.name }
            }
        }
    }

    override suspend fun saveQuickDialContacts(contacts: List<QuickDialContact>) {
        dataStore.edit { it[Keys.QUICK_DIAL_JSON] = encodeQuickDialJson(contacts) }
    }

    override suspend fun saveQuickLinks(links: List<QuickLinkItem>) {
        dataStore.edit { it[Keys.QUICK_LINKS_JSON] = encodeQuickLinksJson(links) }
    }

    override suspend fun saveWidgetPanelNote(note: String) {
        dataStore.edit { it[Keys.WIDGET_PANEL_NOTE] = note }
    }

    override suspend fun saveEnabledWidgetPanelSections(sections: List<WidgetPanelSection>) {
        dataStore.edit {
            it[Keys.WIDGET_PANEL_SECTIONS] = if (sections.isEmpty()) {
                "__NONE__"
            } else {
                sections.joinToString("|") { s -> s.name }
            }
        }
    }

    override suspend fun resetAllCustomization() {
        dataStore.edit {
            it[Keys.THEME_PRESET] = ThemePreset.NEON_LIME.name
            it[Keys.ACCENT_COLOR_HEX] = ThemePreset.NEON_LIME.accentHex
            it[Keys.BACKGROUND_TONE] = BackgroundTone.SLATE_DARK.name
            it[Keys.TEXT_TONE] = TextToneOption.PURE_WHITE.name
            it[Keys.BORDER_CONTRAST] = BorderContrastOption.DEFAULT.name
            it[Keys.FONT_OPTION] = LauncherFontOption.INTER.name
            it[Keys.FONT_SCALE] = LauncherFontScale.NORMAL.name
            it[Keys.CORNER_RADIUS_DP] = 16
            it[Keys.ENABLED_HOME_WIDGETS] = defaultEnabledHomeWidgets().joinToString("|") { w -> w.name }
            it[Keys.EXPENSE_WIDGET_SEEDED] = true
            it[Keys.DAY_START_HOUR] = 6
            it[Keys.DAY_START_MINUTE] = 0
            it[Keys.DAY_LENGTH_HOURS] = 16
            it[Keys.WORK_START_HOUR] = 10
            it[Keys.WORK_LENGTH_HOURS] = 9
            it[Keys.USE_24H_CLOCK] = false
            it[Keys.HAPTIC_ENABLED] = true
            it[Keys.COMPASS_TARGET_MODE] = CompassTargetMode.WEST.name
            it[Keys.SWIPE_UP_ACTION] = HomeGestureAction.APP_DRAWER.name
            it[Keys.SWIPE_DOWN_ACTION] = HomeGestureAction.NOTIFICATION_PANEL.name
            it[Keys.SWIPE_LEFT_ACTION] = HomeGestureAction.PHONE_APP.name
        }
    }

    override suspend fun restoreMasterBackup(
        tasks: List<WorkspaceTask>,
        prefs: LauncherPrefsSnapshot,
        expenses: List<ExpenseEntry>,
    ) {
        val now = System.currentTimeMillis()
        val entities = tasks.mapIndexed { index, task ->
            task.copy(id = 0).toEntity(createdAt = now - index * 1000L)
        }
        taskDao.replaceAllTasks(entities)
        val expenseEntities = expenses.map { exp -> exp.copy(id = 0).toEntity() }
        expenseDao.replaceAllExpenses(expenseEntities)
        dataStore.edit { p ->
            p[Keys.SEEDED_TASKS] = true
            p[Keys.FAVORITE_KEYS] = prefs.favoriteAppKeys.joinToString("|")
            p[Keys.QUICK_APP_KEYS] = if (prefs.quickAppKeys.isEmpty()) "__NONE__" else prefs.quickAppKeys.joinToString("|")
            p[Keys.RECENT_KEYS] = prefs.recentlyUsedKeys.joinToString("|")
            p[Keys.ZIKR_ID] = prefs.zikrId
            p[Keys.ZIKR_ARABIC] = prefs.zikrArabic
            p[Keys.ZIKR_COUNT] = prefs.zikrCount
            p[Keys.ZIKR_TARGET] = prefs.zikrTarget
            p[Keys.ZIKR_LIFETIME] = prefs.zikrLifetimeCount
            p[Keys.TASBEEH_MEMORIES_JSON] = LauncherBackupManager.encodeTasbeehMemoriesJson(prefs.tasbeehMemories)
            p[Keys.DAY_START_HOUR] = prefs.dayStartHour
            p[Keys.DAY_START_MINUTE] = prefs.dayStartMinute
            p[Keys.DAY_LENGTH_HOURS] = prefs.dayLengthHours
            p[Keys.WORK_START_HOUR] = prefs.workStartHour
            p[Keys.WORK_LENGTH_HOURS] = prefs.workLengthHours
            p[Keys.USE_24H_CLOCK] = prefs.use24HourClock
            p[Keys.HAPTIC_ENABLED] = prefs.hapticFeedbackEnabled
            p[Keys.HAS_SEEN_START_GUIDE] = prefs.hasSeenStartGuide
            p[Keys.WEATHER_CITY] = prefs.weatherCity
            p[Keys.WEATHER_LAT] = prefs.weatherLat
            p[Keys.WEATHER_LON] = prefs.weatherLon
            p[Keys.COMPASS_TARGET_MODE] = prefs.compassTargetMode.name
            p[Keys.SWIPE_UP_ACTION] = prefs.swipeUpAction.name
            p[Keys.SWIPE_DOWN_ACTION] = prefs.swipeDownAction.name
            p[Keys.SWIPE_LEFT_ACTION] = prefs.swipeLeftAction.name
            p[Keys.BOSS_OPTIONS] = prefs.bossOptions.joinToString("|")
            p[Keys.AREA_OPTIONS] = prefs.areaOptions.joinToString("|")
            p[Keys.EXPENSE_CATEGORIES] = prefs.expenseCategories.joinToString("|")
            p[Keys.WORK_DELETE_PASSWORD_HASH] = prefs.workDeletePasswordHash
            p[Keys.WORK_REVIEW_ENABLED] = prefs.workReviewEnabled
            p[Keys.WORK_REVIEW_HOUR] = prefs.workReviewHour
            p[Keys.WORK_REVIEW_MINUTE] = prefs.workReviewMinute
            p[Keys.PERSONAL_REVIEW_ENABLED] = prefs.personalReviewEnabled
            p[Keys.PERSONAL_REVIEW_HOUR] = prefs.personalReviewHour
            p[Keys.PERSONAL_REVIEW_MINUTE] = prefs.personalReviewMinute
            p[Keys.GOALS_REVIEW_ENABLED] = prefs.goalsReviewEnabled
            p[Keys.GOALS_REVIEW_HOUR] = prefs.goalsReviewHour
            p[Keys.GOALS_REVIEW_MINUTE] = prefs.goalsReviewMinute
            p[Keys.REVIEW_ALARM_SOUND] = prefs.reviewAlarmSoundEnabled
            p[Keys.LAST_WORK_REVIEWED] = prefs.lastWorkReviewedDate
            p[Keys.LAST_PERSONAL_REVIEWED] = prefs.lastPersonalReviewedDate
            p[Keys.LAST_GOALS_REVIEWED] = prefs.lastGoalsReviewedDate
            p[Keys.LAST_NAMAZ_SYNC_KEY] = prefs.lastNamazSyncKey
            p[Keys.THEME_PRESET] = prefs.themePreset.name
            p[Keys.ACCENT_COLOR_HEX] = prefs.accentColorHex
            p[Keys.BACKGROUND_TONE] = prefs.backgroundTone.name
            p[Keys.TEXT_TONE] = prefs.textTone.name
            p[Keys.BORDER_CONTRAST] = prefs.borderContrast.name
            p[Keys.FONT_OPTION] = prefs.fontOption.name
            p[Keys.FONT_SCALE] = prefs.fontScale.name
            p[Keys.CORNER_RADIUS_DP] = prefs.cornerRadiusDp.coerceIn(0, 28)
            p[Keys.ENABLED_HOME_WIDGETS] = if (prefs.enabledHomeWidgets.isEmpty()) {
                "__NONE__"
            } else {
                prefs.enabledHomeWidgets.joinToString("|") { w -> w.name }
            }
            p[Keys.QUICK_DIAL_JSON] = encodeQuickDialJson(prefs.quickDialContacts)
            p[Keys.QUICK_LINKS_JSON] = encodeQuickLinksJson(prefs.quickLinks)
            p[Keys.WIDGET_PANEL_NOTE] = prefs.widgetPanelNote
            p[Keys.WIDGET_PANEL_SECTIONS] = if (prefs.enabledWidgetPanelSections.isEmpty()) {
                "__NONE__"
            } else {
                prefs.enabledWidgetPanelSections.joinToString("|") { s -> s.name }
            }
        }
    }

    private inline fun <reified E : Enum<E>> enumByName(raw: String?, fallback: E): E {
        return enumValues<E>().find { it.name == raw } ?: fallback
    }

    private fun encodeQuickListJson(items: List<QuickListItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("text", item.text)
                    .put("done", item.isCompleted),
            )
        }
        return arr.toString()
    }

    private fun decodeQuickListJson(raw: String?): List<QuickListItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isEmpty()) continue
                    add(
                        QuickListItem(
                            id = obj.optInt("id", i + 1),
                            text = text,
                            isCompleted = obj.optBoolean("done", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeQuickDialJson(contacts: List<QuickDialContact>): String {
        val arr = JSONArray()
        contacts.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("phone", c.phone)
                    .put("label", c.label),
            )
        }
        return arr.toString()
    }

    private fun decodeQuickDialJson(raw: String?): List<QuickDialContact> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    val phone = obj.optString("phone", "").trim()
                    if (name.isEmpty() || phone.isEmpty()) continue
                    add(
                        QuickDialContact(
                            id = obj.optInt("id", i + 1),
                            name = name,
                            phone = phone,
                            label = obj.optString("label", "").trim(),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeQuickLinksJson(links: List<QuickLinkItem>): String {
        val arr = JSONArray()
        links.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("title", item.title)
                    .put("url", item.url),
            )
        }
        return arr.toString()
    }

    private fun decodeQuickLinksJson(raw: String?): List<QuickLinkItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    val url = obj.optString("url", "").trim()
                    if (title.isEmpty() || url.isEmpty()) continue
                    add(
                        QuickLinkItem(
                            id = obj.optInt("id", i + 1),
                            title = title,
                            url = url,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeWidgetPanelSections(raw: String?): List<WidgetPanelSection> {
        if (raw == null) return defaultWidgetPanelSections()
        if (raw == "__NONE__") return emptyList()
        val parsed = raw.split("|").mapNotNull { token ->
            WidgetPanelSection.entries.find { it.name == token }
        }
        return parsed
    }
}
