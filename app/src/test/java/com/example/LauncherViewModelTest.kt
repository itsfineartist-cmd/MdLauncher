package com.example

import com.example.data.audio.RealMediaControllerTracker
import com.example.data.local.InMemoryLauncherStorage
import com.example.data.notifications.NoorNotificationListenerService
import com.example.data.prayer.AladhanPrayerTimesRepository
import com.example.data.prayer.PrayerTimesRepository
import com.example.data.prayer.calculateLocalPrayerTimes
import com.example.data.weather.LiveWeatherData
import com.example.data.weather.WeatherRepository
import com.example.ui.home.CompassTargetMode
import com.example.ui.home.ExpenseImportanceFilter
import com.example.ui.home.ExpenseSortOption
import com.example.ui.home.GoalTrackingMode
import com.example.ui.home.GoalType
import com.example.ui.home.HomeGestureAction
import com.example.ui.home.LauncherViewModel
import com.example.ui.home.NamazToggleResult
import com.example.ui.home.PasswordUpdateResult
import com.example.ui.home.TasbeehMemoryEntry
import com.example.ui.home.TaskCategory
import com.example.ui.home.TaskRecurrence
import com.example.ui.home.TaskStatus
import com.example.ui.home.ThemePreset
import com.example.ui.home.WeatherCityOption
import com.example.ui.home.WorkspaceFilter
import com.example.ui.home.best99TasbeehCatalog
import com.example.ui.home.buildTasbeehCatalog
import com.example.ui.home.computePeriodProgress24h
import com.example.ui.home.computeWorkProgressMetrics
import com.example.ui.home.defaultGoalPresets
import com.example.ui.home.findTasbeehIdByArabic
import com.example.ui.home.formatCompactHighLow
import com.example.ui.home.formatCountdownClock
import com.example.ui.home.formatPace
import com.example.ui.home.goalProgressPercent
import com.example.ui.home.isNamazGoal
import com.example.ui.home.isNamazPassed
import com.example.ui.home.isNamazUnlocked
import com.example.ui.home.resolvedGoalConfig
import com.example.ui.home.timerTargetSeconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeWeatherRepository : WeatherRepository {
        override suspend fun fetchWeather(latitude: Double, longitude: Double): Result<LiveWeatherData> =
            Result.success(
                LiveWeatherData(
                    temperature = "26\u00B0",
                    highLowText = "H: 30\u00B0 L: 20\u00B0",
                    windText = "W 12 km/h",
                    condition = "Clear",
                    weatherCode = 0,
                ),
            )

        override suspend fun searchCities(query: String): Result<List<WeatherCityOption>> =
            Result.success(listOf(WeatherCityOption("Dubai", "UAE", 25.2048, 55.2708)))
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default compass is west, default eq style is raw lines, and gestures match spec`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(CompassTargetMode.WEST, state.compassTargetMode)
        assertEquals(270f, state.compassArrowDegrees, 0.1f)
        assertEquals(HomeGestureAction.APP_DRAWER, state.swipeUpAction)
        assertEquals(HomeGestureAction.NOTIFICATION_PANEL, state.swipeDownAction)
        assertEquals(HomeGestureAction.PHONE_APP, state.swipeLeftAction)
        assertTrue(state.dayDurationText.contains("/16"))
        collectJob.cancel()
    }

    @Test
    fun `incrementing zikr count updates count cleanly without clearing alarm state`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val beforeAlarm = vm.uiState.value.nextAlarmText
        vm.incrementZikrCount()
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.zikrCount)
        assertEquals(beforeAlarm, vm.uiState.value.nextAlarmText)
        collectJob.cancel()
    }

    @Test
    fun `status pill toggles strictly between pending and waiting while checkbox sets done`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val firstTask = vm.uiState.value.tasks.first { !it.isCompleted && it.status == TaskStatus.PENDING }
        vm.toggleTaskStatus(firstTask.id)
        advanceUntilIdle()

        val afterWait = vm.uiState.value.tasks.first { it.id == firstTask.id }
        assertEquals(TaskStatus.WAITING, afterWait.status)
        assertFalse(afterWait.isCompleted)

        vm.toggleTaskStatus(firstTask.id)
        advanceUntilIdle()

        val afterBackPending = vm.uiState.value.tasks.first { it.id == firstTask.id }
        assertEquals(TaskStatus.PENDING, afterBackPending.status)
        assertFalse(afterBackPending.isCompleted)

        vm.toggleTaskCompletion(firstTask.id)
        advanceUntilIdle()

        val afterCheckbox = vm.uiState.value.tasks.first { it.id == firstTask.id }
        assertTrue(afterCheckbox.isCompleted)
        assertEquals(TaskStatus.DONE, afterCheckbox.status)
        collectJob.cancel()
    }

    @Test
    fun `adding contextual work task and goal persists boss area recurrence and goalType`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.addTask(
            title = "Monthly Audit",
            category = TaskCategory.WORK,
            status = TaskStatus.PENDING,
            dueLabel = "Tomorrow",
            bossName = "Director",
            areaName = "Operations",
            remark = "Include VAT sheet",
            recurrence = TaskRecurrence.MONTHLY,
        )
        vm.addTask(
            title = "Walk 30 mins",
            category = TaskCategory.GOALS,
            status = TaskStatus.PENDING,
            dueLabel = "Today",
            remark = "Morning routine",
            recurrence = TaskRecurrence.DAILY,
            goalType = GoalType.ADD_HABIT,
        )
        advanceUntilIdle()

        val addedWork = vm.uiState.value.tasks.first { it.title == "Monthly Audit" }
        assertEquals("Director", addedWork.bossName)
        assertEquals("Operations", addedWork.areaName)
        assertEquals("Include VAT sheet", addedWork.remark)
        assertEquals(TaskRecurrence.MONTHLY, addedWork.recurrence)

        val addedGoal = vm.uiState.value.tasks.first { it.title == "Walk 30 mins" }
        assertEquals(TaskCategory.GOALS, addedGoal.category)
        assertEquals(GoalType.ADD_HABIT, addedGoal.goalType)
        collectJob.cancel()
    }

    @Test
    fun `compass eq style quick apps month shift and review completion update state`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.setCompassTargetMode(CompassTargetMode.NORTH)
        vm.setHomeGestures(
            swipeUp = HomeGestureAction.SEARCH_PANEL,
            swipeDown = HomeGestureAction.NOTIFICATION_PANEL,
            swipeLeft = HomeGestureAction.CAMERA,
        )
        val initialMonth = vm.uiState.value.selectedMonthKey
        vm.shiftSelectedMonth(1)
        vm.toggleQuickApp("spotify")
        vm.updateReviewSettings(
            workEnabled = true,
            workHour = 0,
            workMinute = 0,
        )
        advanceUntilIdle()

        val updated = vm.uiState.value
        assertEquals(CompassTargetMode.NORTH, updated.compassTargetMode)
        assertEquals(0f, updated.compassArrowDegrees, 0.1f)
        assertEquals(HomeGestureAction.SEARCH_PANEL, updated.swipeUpAction)
        assertEquals(HomeGestureAction.CAMERA, updated.swipeLeftAction)
        assertNotEquals(initialMonth, updated.selectedMonthKey)
        assertTrue("spotify" in updated.quickAppKeys)
        assertTrue(updated.isWorkReviewDue)

        vm.selectWorkspaceFilter(WorkspaceFilter.WORK)
        vm.markActiveWorkspaceTabReviewed()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isWorkReviewDue)
        collectJob.cancel()
    }

    @Test
    fun `media deck shows real media player defaults and does not play synthetic fallback audio`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals("Media Player", vm.uiState.value.mediaAppName)
        assertFalse(vm.uiState.value.isPlaying)

        vm.togglePlayPause()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isPlaying)
        assertEquals("Media Player", vm.uiState.value.mediaAppName)
        collectJob.cancel()
    }

    @Test
    fun `weather high low formatter converts H and L labels to compact arrows`() {
        assertEquals("\u219130\u00B0 \u219320\u00B0", formatCompactHighLow("H: 30\u00B0 L: 20\u00B0"))
        assertEquals("\u2191-2\u00B0 \u2193-11\u00B0", formatCompactHighLow("H: -2\u00B0 L: -11\u00B0"))
        assertEquals("\u219134\u00B0 \u219324\u00B0", formatCompactHighLow("\u219134\u00B0 \u219324\u00B0"))
    }

    @Test
    fun `workspace filters contain work personal goals list and expense with work as default`() = runTest {
        assertEquals(
            listOf(
                WorkspaceFilter.WORK,
                WorkspaceFilter.PERSONAL,
                WorkspaceFilter.GOALS,
                WorkspaceFilter.LIST,
                WorkspaceFilter.EXPENSE,
            ),
            WorkspaceFilter.entries,
        )
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()
        assertEquals(WorkspaceFilter.WORK, vm.uiState.value.selectedFilter)
        collectJob.cancel()
    }

    @Test
    fun `quick list supports add toggle delete and is excluded from backup`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.addQuickListItem("  Saffron Rice 99  ")
        vm.addQuickListItem("Cardamom Pods 88")
        vm.addQuickListItem("   ")
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.quickListItems.size)
        val second = vm.uiState.value.quickListItems.first()
        assertEquals("Cardamom Pods 88", second.text)
        assertFalse(second.isCompleted)

        vm.toggleQuickListItem(second.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.quickListItems.first { it.id == second.id }.isCompleted)

        val backupJson = vm.exportMasterBackupJson()
        assertFalse(backupJson.contains("Saffron Rice 99"))
        assertFalse(backupJson.contains("Cardamom Pods 88"))

        vm.deleteQuickListItem(second.id)
        advanceUntilIdle()
        assertEquals(listOf("Saffron Rice 99"), vm.uiState.value.quickListItems.map { it.text })
        collectJob.cancel()
    }

    @Test
    fun `deleting work task requires password set or reset while personal and goal delete freely with status removed`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val initialPending = vm.uiState.value.pendingCount
        val initialPersonalCount = vm.uiState.value.homeCount
        val personalPending = vm.uiState.value.tasks.first {
            it.category == TaskCategory.PERSONAL && it.status == TaskStatus.PENDING
        }

        // Personal task deletes immediately without password, and removes its status count
        vm.deleteTask(personalPending.id)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.tasks.any { it.id == personalPending.id })
        assertEquals(initialPersonalCount - 1, vm.uiState.value.homeCount)
        assertEquals(initialPending - 1, vm.uiState.value.pendingCount)

        // Work task refuses unauthenticated delete
        val workPending = vm.uiState.value.tasks.first {
            it.category == TaskCategory.WORK && it.status == TaskStatus.PENDING
        }
        val beforeWorkPending = vm.uiState.value.pendingCount
        val beforeWorkCount = vm.uiState.value.workCount
        vm.deleteTask(workPending.id)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.tasks.any { it.id == workPending.id })

        // Set password in Workspace Settings, then wrong reset / wrong delete fails, right reset + delete succeeds
        assertEquals(
            PasswordUpdateResult.SUCCESS,
            vm.setOrResetWorkDeletePassword("", "1234"),
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasWorkDeletePassword)

        assertEquals(
            PasswordUpdateResult.WRONG_CURRENT_PASSWORD,
            vm.setOrResetWorkDeletePassword("9999", "5678"),
        )
        assertEquals(
            PasswordUpdateResult.SUCCESS,
            vm.setOrResetWorkDeletePassword("1234", "5678"),
        )

        assertFalse(vm.deleteWorkTaskWithPassword(workPending.id, "1234"))
        assertTrue(vm.deleteWorkTaskWithPassword(workPending.id, "5678"))
        advanceUntilIdle()

        assertFalse(vm.uiState.value.tasks.any { it.id == workPending.id })
        assertEquals(beforeWorkCount - 1, vm.uiState.value.workCount)
        assertEquals(beforeWorkPending - 1, vm.uiState.value.pendingCount)
        collectJob.cancel()
    }

    @Test
    fun `master backup and restore preserves tasks, tasbeeh counts, password, and customization after reinstall`() = runTest {
        val originalVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob1 = launch { originalVm.uiState.collect() }
        advanceUntilIdle()

        originalVm.addTask(
            title = "Quarterly Filing",
            category = TaskCategory.WORK,
            status = TaskStatus.WAITING,
            dueLabel = "Tomorrow",
            bossName = "Director",
            areaName = "Operations",
            remark = "Backup test note",
            recurrence = TaskRecurrence.MONTHLY,
        )
        originalVm.selectZikrPhrase("الحمد لله", 33)
        repeat(5) { originalVm.incrementZikrCount() }
        originalVm.selectThemePreset(ThemePreset.CYBER_CYAN)
        originalVm.setOrResetWorkDeletePassword("", "secret99")
        advanceUntilIdle()

        val expectedZikrCount = originalVm.uiState.value.zikrCount
        val expectedZikrLifetime = originalVm.uiState.value.zikrLifetimeCount
        val backupJson = originalVm.exportMasterBackupJson()
        collectJob1.cancel()

        // Fresh storage simulating a clean app reinstall
        val reinstalledVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { reinstalledVm.uiState.collect() }
        advanceUntilIdle()

        val restoreResult = reinstalledVm.restoreMasterBackupJson(backupJson)
        advanceUntilIdle()

        assertTrue(restoreResult.isSuccess)
        val restoredState = reinstalledVm.uiState.value
        val restoredWorkTask = restoredState.tasks.firstOrNull { it.title == "Quarterly Filing" }
        assertTrue(restoredWorkTask != null)
        assertEquals(TaskStatus.WAITING, restoredWorkTask?.status)
        assertEquals("Director", restoredWorkTask?.bossName)
        assertEquals("Backup test note", restoredWorkTask?.remark)
        assertEquals("الْحَمْدُ لِلَّهِ", restoredState.zikrArabic)
        assertEquals(expectedZikrCount, restoredState.zikrCount)
        assertEquals(expectedZikrLifetime, restoredState.zikrLifetimeCount)
        assertEquals(ThemePreset.CYBER_CYAN, restoredState.themePreset)
        assertTrue(restoredState.hasWorkDeletePassword)
        assertTrue(reinstalledVm.deleteWorkTaskWithPassword(restoredWorkTask!!.id, "secret99"))
        collectJob2.cancel()
    }

    @Test
    fun `24 hour period progress math accurately computes week month year percentages`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.JUNE)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val period = computePeriodProgress24h(cal)
        // Month of June has 30 days: 14 full days + 0.5 day = 14.5 / 30 = 48.33% -> 48%
        assertEquals(48, period.monthPercent)
        assertEquals("15/30 days", period.monthLabel)
        assertTrue(period.weekPercent in 0..100)
        assertTrue(period.yearPercent in 40..50)
    }

    @Test
    fun `notification package classifier identifies whatsapp and email apps accurately`() {
        assertTrue(NoorNotificationListenerService.isWhatsAppPackage("com.whatsapp"))
        assertTrue(NoorNotificationListenerService.isWhatsAppPackage("com.whatsapp.w4b"))
        assertFalse(NoorNotificationListenerService.isWhatsAppPackage("com.google.android.gm"))

        assertTrue(NoorNotificationListenerService.isMailPackageOrCategory("com.google.android.gm", null))
        assertTrue(NoorNotificationListenerService.isMailPackageOrCategory("com.microsoft.office.outlook", null))
        assertTrue(NoorNotificationListenerService.isMailPackageOrCategory("ch.protonmail.android", null))
        assertTrue(NoorNotificationListenerService.isMailPackageOrCategory("com.yahoo.mobile.client.android.mail", null))
        assertTrue(NoorNotificationListenerService.isMailPackageOrCategory("com.custom.client", "email"))
        assertFalse(NoorNotificationListenerService.isMailPackageOrCategory("com.whatsapp", "msg"))
        assertFalse(NoorNotificationListenerService.isMailPackageOrCategory("com.protonvpn.android", null))
        assertFalse(NoorNotificationListenerService.isMailPackageOrCategory("com.yahoo.mobile.client.android.weather", null))
        assertFalse(NoorNotificationListenerService.isMailPackageOrCategory("com.google.android.voicemail", null))

        assertTrue(NoorNotificationListenerService.shouldIgnoreCategory("service"))
        assertTrue(NoorNotificationListenerService.shouldIgnoreCategory("transport"))
        assertTrue(NoorNotificationListenerService.shouldIgnoreCategory("progress"))
        assertTrue(NoorNotificationListenerService.shouldIgnoreCategory("navigation"))
        assertFalse(NoorNotificationListenerService.shouldIgnoreCategory("msg"))
        assertFalse(NoorNotificationListenerService.shouldIgnoreCategory("email"))
    }

    @Test
    fun `99 tasbeeh catalog switches next and prev while remembering counts and all-time totals across backup`() = runTest {
        val catalog = best99TasbeehCatalog()
        assertEquals(99, catalog.size)
        assertEquals(99, catalog.map { it.id }.toSet().size)

        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        // Count 5 on first Tasbeeh (SubhanAllah)
        repeat(5) { vm.incrementZikrCount() }
        advanceUntilIdle()
        assertEquals("subhanallah", vm.uiState.value.zikrId)
        assertEquals(5, vm.uiState.value.zikrCount)
        assertEquals(5, vm.uiState.value.zikrAllTimeCount)

        // Slide Next -> Alhamdulillah (starts at 0, counts 3)
        vm.nextTasbeeh()
        advanceUntilIdle()
        assertEquals("alhamdulillah", vm.uiState.value.zikrId)
        assertEquals(0, vm.uiState.value.zikrCount)
        repeat(3) { vm.incrementZikrCount() }
        advanceUntilIdle()
        assertEquals(3, vm.uiState.value.zikrCount)
        assertEquals(3, vm.uiState.value.zikrAllTimeCount)
        assertEquals(8, vm.uiState.value.zikrLifetimeCount)

        // Slide Previous back to SubhanAllah -> counts MUST still be remembered (5/33, All time 5)
        vm.previousTasbeeh()
        advanceUntilIdle()
        assertEquals("subhanallah", vm.uiState.value.zikrId)
        assertEquals(5, vm.uiState.value.zikrCount)
        assertEquals(5, vm.uiState.value.zikrAllTimeCount)

        // Changing target keeps existing count and all-time memory
        vm.updateActiveTasbeehTarget(99)
        advanceUntilIdle()
        assertEquals(5, vm.uiState.value.zikrCount)
        assertEquals(99, vm.uiState.value.zikrTarget)
        assertEquals(5, vm.uiState.value.zikrAllTimeCount)

        // Reset cycle only clears cycle count to 0, preserving all-time memory
        vm.resetZikrCount()
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.zikrCount)
        assertEquals(5, vm.uiState.value.zikrAllTimeCount)

        // Export & restore into clean instance preserves both Tasbeeh memories
        val backupJson = vm.exportMasterBackupJson()
        collectJob.cancel()

        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()

        assertEquals(5, restoredVm.uiState.value.zikrAllTimeCount)
        restoredVm.selectTasbeehById("alhamdulillah")
        advanceUntilIdle()
        assertEquals(3, restoredVm.uiState.value.zikrCount)
        assertEquals(3, restoredVm.uiState.value.zikrAllTimeCount)
        collectJob2.cancel()
    }

    @Test
    fun `changing review time re-arms category due pulse after earlier review completion`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.updateReviewSettings(
            workEnabled = true,
            workHour = 0,
            workMinute = 0,
            personalEnabled = true,
            personalHour = 23,
            personalMinute = 59,
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isWorkReviewDue)

        vm.selectWorkspaceFilter(WorkspaceFilter.WORK)
        vm.markActiveWorkspaceTabReviewed()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isWorkReviewDue)

        // Changing Work review schedule time must re-arm Work review without affecting Personal
        vm.updateReviewSettings(
            workEnabled = true,
            workHour = 0,
            workMinute = 1,
        )
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isWorkReviewDue)

        collectJob.cancel()
    }

    @Test
    fun `all 99 tasbeeh items include Arabic vowels and match unvoweled legacy text`() {
        val catalog = best99TasbeehCatalog()
        assertEquals(99, catalog.size)
        val harakatRegex = Regex("[\u064B-\u065F\u0670]")
        catalog.forEach { item ->
            assertTrue("Missing vowels in ${item.id}: ${item.arabic}", harakatRegex.containsMatchIn(item.arabic))
        }
        assertEquals("subhanallah", findTasbeehIdByArabic("سبحان الله"))
        assertEquals("alhamdulillah", findTasbeehIdByArabic("الحمد لله"))
        assertEquals("subhanallah", findTasbeehIdByArabic("سُبْحَانَ اللَّهِ"))

        val merged = buildTasbeehCatalog(
            mapOf(
                "legacy_subhan" to TasbeehMemoryEntry(
                    id = "subhanallah",
                    arabic = "سبحان الله",
                    currentCount = 7,
                    target = 33,
                    allTimeCount = 40,
                ),
            ),
        )
        assertEquals(99, merged.size)
        assertEquals(7, merged.first().currentCount)
        assertEquals(40, merged.first().allTimeCount)
        assertTrue(harakatRegex.containsMatchIn(merged.first().arabic))
    }

    @Test
    fun `review reminder window accepts only exact set time within 2 minutes including midnight wrap`() {
        val helper = com.example.data.notifications.ReviewReminderHelper
        assertTrue(helper.isWithinScheduledWindow(10, 0, 10, 0, maxDeltaMinutes = 2))
        assertTrue(helper.isWithinScheduledWindow(10, 2, 10, 0, maxDeltaMinutes = 2))
        assertTrue(helper.isWithinScheduledWindow(0, 1, 23, 59, maxDeltaMinutes = 2))
        assertFalse(helper.isWithinScheduledWindow(10, 3, 10, 0, maxDeltaMinutes = 2))
        assertFalse(helper.isWithinScheduledWindow(14, 0, 10, 0, maxDeltaMinutes = 2))
        assertFalse(helper.isWithinScheduledWindow(9, 55, 10, 0, maxDeltaMinutes = 2))
    }

    @Test
    fun `task remark history logs updates newest first and survives backup restore`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.addTask(
            title = "Quarterly Review Deck",
            category = TaskCategory.WORK,
            bossName = "Director",
            areaName = "Operations",
            remark = "Initial outline started",
        )
        advanceUntilIdle()

        val created = vm.uiState.value.tasks.first { it.title == "Quarterly Review Deck" }
        assertEquals(1, created.remarkHistory.size)
        assertEquals("Initial outline started", created.remark)

        Thread.sleep(5)
        vm.addTaskRemark(created.id, "Sent draft to Director")
        advanceUntilIdle()

        val afterRemark = vm.uiState.value.tasks.first { it.id == created.id }
        assertEquals(2, afterRemark.remarkHistory.size)
        assertEquals("Sent draft to Director", afterRemark.remark)
        assertEquals("Sent draft to Director", afterRemark.remarkHistory.first().text)
        assertEquals("Initial outline started", afterRemark.remarkHistory.last().text)

        val json = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(json).isSuccess)
        advanceUntilIdle()

        val restoredTask = restoredVm.uiState.value.tasks.first { it.title == "Quarterly Review Deck" }
        assertEquals(2, restoredTask.remarkHistory.size)
        assertEquals("Sent draft to Director", restoredTask.remarkHistory.first().text)
        assertEquals("Initial outline started", restoredTask.remarkHistory.last().text)
        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun `5 daily namaz checklist auto-completes only when all prayers checked and never enters waiting status`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val namazPreset = defaultGoalPresets().first { it.key == "namaz_5" }
        vm.addGoal(
            title = namazPreset.title,
            goalType = namazPreset.goalType,
            recurrence = namazPreset.recurrence,
            config = namazPreset.config,
        )
        advanceUntilIdle()

        val namaz = vm.uiState.value.tasks.first { it.title == namazPreset.title }
        assertEquals(TaskStatus.PENDING, namaz.status)
        assertEquals(0, namaz.goalProgressPercent())

        // Toggling status on a goal must NEVER produce WAITING
        vm.toggleTaskStatus(namaz.id)
        advanceUntilIdle()
        val afterStatusToggle = vm.uiState.value.tasks.first { it.id == namaz.id }
        assertNotEquals(TaskStatus.WAITING, afterStatusToggle.status)

        // Reset to pending if toggled to done, then tick 4 of 5 prayers
        if (afterStatusToggle.isCompleted) {
            vm.toggleTaskCompletion(namaz.id)
            advanceUntilIdle()
        }
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib").forEach { prayer ->
            vm.toggleGoalChecklistItem(namaz.id, prayer)
            advanceUntilIdle()
        }
        val fourDone = vm.uiState.value.tasks.first { it.id == namaz.id }
        assertFalse(fourDone.isCompleted)
        assertEquals(TaskStatus.PENDING, fourDone.status)
        assertEquals(80, fourDone.goalProgressPercent())

        // Ticking the 5th (Isha) auto-marks Done at 100%
        vm.toggleGoalChecklistItem(namaz.id, "Isha")
        advanceUntilIdle()
        val allDone = vm.uiState.value.tasks.first { it.id == namaz.id }
        assertTrue(allDone.isCompleted)
        assertEquals(TaskStatus.DONE, allDone.status)
        assertEquals(100, allDone.goalProgressPercent())

        // Unchecking one returns it to Pending at 80%
        vm.toggleGoalChecklistItem(namaz.id, "Asr")
        advanceUntilIdle()
        val uncheckedOne = vm.uiState.value.tasks.first { it.id == namaz.id }
        assertFalse(uncheckedOne.isCompleted)
        assertEquals(TaskStatus.PENDING, uncheckedOne.status)
        assertEquals(80, uncheckedOne.goalProgressPercent())
        collectJob.cancel()
    }

    @Test
    fun `water quantity and manual running goals compute progress pace and completion accurately`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val waterPreset = defaultGoalPresets().first { it.key == "water_intake" }
        vm.addGoal(
            title = waterPreset.title,
            goalType = waterPreset.goalType,
            recurrence = waterPreset.recurrence,
            config = waterPreset.config,
        )
        val runPreset = defaultGoalPresets().first { it.key == "running" }
        vm.addGoal(
            title = runPreset.title,
            goalType = runPreset.goalType,
            recurrence = runPreset.recurrence,
            config = runPreset.config,
        )
        advanceUntilIdle()

        val water = vm.uiState.value.tasks.first { it.title == waterPreset.title }
        vm.adjustGoalQuantity(water.id, 1000f)
        advanceUntilIdle()
        val waterHalf = vm.uiState.value.tasks.first { it.id == water.id }
        assertFalse(waterHalf.isCompleted)
        assertEquals(TaskStatus.PENDING, waterHalf.status)
        assertEquals(40, waterHalf.goalProgressPercent())

        vm.setGoalQuantity(water.id, 2500f)
        advanceUntilIdle()
        val waterDone = vm.uiState.value.tasks.first { it.id == water.id }
        assertTrue(waterDone.isCompleted)
        assertEquals(TaskStatus.DONE, waterDone.status)
        assertEquals(100, waterDone.goalProgressPercent())

        val run = vm.uiState.value.tasks.first { it.title == runPreset.title }
        vm.logGoalDistanceTime(run.id, addKm = 2.5f, addMin = 15, note = "Morning park")
        advanceUntilIdle()
        val runMid = vm.uiState.value.tasks.first { it.id == run.id }
        assertFalse(runMid.isCompleted)
        assertEquals("6:00 /km", runMid.resolvedGoalConfig().formatPace())

        vm.logGoalDistanceTime(run.id, addKm = 2.5f, addMin = 15, note = "Evening loop")
        advanceUntilIdle()
        val runDone = vm.uiState.value.tasks.first { it.id == run.id }
        assertTrue(runDone.isCompleted)
        assertEquals(TaskStatus.DONE, runDone.status)
        assertEquals(5.0f, runDone.resolvedGoalConfig().loggedDistanceKm, 0.01f)
        assertEquals(30, runDone.resolvedGoalConfig().loggedDurationMin)
        collectJob.cancel()
    }

    @Test
    fun `quit smoking urge resisted vs slip updates streak and survives master backup restore`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val smokePreset = defaultGoalPresets().first { it.key == "quit_smoking" }
        vm.addGoal(
            title = smokePreset.title,
            goalType = smokePreset.goalType,
            recurrence = smokePreset.recurrence,
            config = smokePreset.config,
        )
        advanceUntilIdle()

        val smoke = vm.uiState.value.tasks.first { it.title == smokePreset.title }
        vm.toggleGoalCleanToday(smoke.id)
        vm.logGoalUrge(smoke.id, trigger = "Coffee", intensity = 4, resisted = true, note = "Deep breaths")
        advanceUntilIdle()

        val afterResist = vm.uiState.value.tasks.first { it.id == smoke.id }
        assertTrue(afterResist.isCompleted)
        assertEquals(1, afterResist.resolvedGoalConfig().urgeHistory.size)
        assertTrue(afterResist.resolvedGoalConfig().urgeHistory.first().resisted)
        assertEquals(0, afterResist.resolvedGoalConfig().slipCount)

        // Verify backup round-trip preserves full GoalConfig
        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()

        val restoredSmoke = restoredVm.uiState.value.tasks.first { it.title == smokePreset.title }
        val restoredCfg = restoredSmoke.resolvedGoalConfig()
        assertEquals(GoalTrackingMode.QUIT_HABIT, restoredCfg.mode)
        assertEquals(1, restoredCfg.urgeHistory.size)
        assertEquals("Coffee", restoredCfg.urgeHistory.first().trigger)

        // Slip resets clean status & increments slipCount
        restoredVm.logGoalUrge(restoredSmoke.id, trigger = "Stress", intensity = 5, resisted = false, note = "One puff")
        advanceUntilIdle()
        val afterSlip = restoredVm.uiState.value.tasks.first { it.id == restoredSmoke.id }
        assertFalse(afterSlip.isCompleted)
        assertEquals(TaskStatus.PENDING, afterSlip.status)
        assertEquals(1, afterSlip.resolvedGoalConfig().slipCount)
        assertEquals(2, afterSlip.resolvedGoalConfig().urgeHistory.size)
        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun `simple reading habit updates custom book name cleanly`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val readPreset = defaultGoalPresets().first { it.key == "read_30m" }
        vm.addGoal(
            title = readPreset.title,
            goalType = readPreset.goalType,
            recurrence = readPreset.recurrence,
            config = readPreset.config,
        )
        advanceUntilIdle()

        val readGoal = vm.uiState.value.tasks.first { it.title == readPreset.title }
        vm.updateGoalCustomLabel(readGoal.id, "  Atomic Habits  ")
        advanceUntilIdle()

        val updated = vm.uiState.value.tasks.first { it.id == readGoal.id }
        assertEquals("Atomic Habits", updated.resolvedGoalConfig().customLabel)
        assertEquals(GoalTrackingMode.SIMPLE_HABIT, updated.resolvedGoalConfig().mode)
        collectJob.cancel()
    }

    @Test
    fun `inline goal reverse countdown timer ticks pauses resumes finishes and marks goals complete`() = runTest {
        assertEquals("30:00", formatCountdownClock(1800))
        assertEquals("04:59", formatCountdownClock(299))
        assertEquals("1:05:09", formatCountdownClock(3909))

        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val readPreset = defaultGoalPresets().first { it.key == "read_30m" }
        vm.addGoal(
            title = readPreset.title,
            goalType = readPreset.goalType,
            recurrence = readPreset.recurrence,
            config = readPreset.config,
        )
        advanceUntilIdle()

        val readGoal = vm.uiState.value.tasks.first { it.title == readPreset.title }
        assertEquals(1800, readGoal.resolvedGoalConfig().timerTargetSeconds())

        val startMs = 1_000_000L
        vm.startOrPauseGoalTimer(readGoal.id, nowMillis = startMs)
        assertEquals(1800, vm.goalTimers.value[readGoal.id]?.remainingSeconds)
        assertTrue(vm.goalTimers.value[readGoal.id]?.isRunning == true)

        // Advance 45 seconds -> reverse clock shows 1755s left (29:15)
        vm.tickGoalTimers(nowMillis = startMs + 45_000L)
        assertEquals(1755, vm.goalTimers.value[readGoal.id]?.remainingSeconds)
        assertEquals("29:15", formatCountdownClock(vm.goalTimers.value[readGoal.id]!!.remainingSeconds))

        // Pause keeps remaining time frozen
        vm.startOrPauseGoalTimer(readGoal.id, nowMillis = startMs + 60_000L)
        assertFalse(vm.goalTimers.value[readGoal.id]?.isRunning == true)
        assertEquals(1740, vm.goalTimers.value[readGoal.id]?.remainingSeconds)

        // Resume and let finish
        vm.startOrPauseGoalTimer(readGoal.id, nowMillis = startMs + 120_000L)
        vm.tickGoalTimers(nowMillis = startMs + 120_000L + 1_800_000L)
        val finished = vm.goalTimers.value[readGoal.id]
        assertTrue(finished?.isFinished == true)
        assertEquals(0, finished?.remainingSeconds)

        // Complete from finished timer marks goal Done and clears timer
        vm.completeGoalFromTimer(readGoal.id, nowMillis = startMs + 120_000L + 1_800_000L)
        advanceUntilIdle()
        val doneRead = vm.uiState.value.tasks.first { it.id == readGoal.id }
        assertTrue(doneRead.isCompleted)
        assertEquals(TaskStatus.DONE, doneRead.status)
        assertEquals(null, vm.goalTimers.value[readGoal.id])

        // Verify Running goal timerTargetSeconds shrinks as minutes are logged & logs minutes on complete
        val runPreset = defaultGoalPresets().first { it.key == "running" }
        vm.addGoal(
            title = runPreset.title,
            goalType = runPreset.goalType,
            recurrence = runPreset.recurrence,
            config = runPreset.config,
        )
        advanceUntilIdle()
        val runGoal = vm.uiState.value.tasks.first { it.title == runPreset.title }
        vm.startOrPauseGoalTimer(runGoal.id, nowMillis = startMs)
        vm.tickGoalTimers(nowMillis = startMs + 600_000L) // 10 min elapsed
        vm.completeGoalFromTimer(runGoal.id, nowMillis = startMs + 600_000L)
        advanceUntilIdle()
        val afterRun = vm.uiState.value.tasks.first { it.id == runGoal.id }
        assertEquals(10, afterRun.resolvedGoalConfig().loggedDurationMin)
        assertEquals(1200, afterRun.resolvedGoalConfig().timerTargetSeconds()) // 20 min left

        // Reset clears active timer
        vm.startOrPauseGoalTimer(runGoal.id, nowMillis = startMs)
        assertTrue(vm.goalTimers.value.containsKey(runGoal.id))
        vm.resetGoalTimer(runGoal.id)
        assertFalse(vm.goalTimers.value.containsKey(runGoal.id))
        collectJob.cancel()
    }

    @Test
    fun `spiritual presets include daily tasbeeh dua and azkar with qty and timer configured`() {
        val spiritual = defaultGoalPresets().filter {
            it.category == com.example.ui.home.GoalPresetCategory.SPIRITUAL
        }
        val keys = spiritual.map { it.key }.toSet()
        assertTrue("daily_tasbeeh" in keys)
        assertTrue("daily_dua" in keys)
        assertTrue("daily_azkar" in keys)

        val tasbeeh = spiritual.first { it.key == "daily_tasbeeh" }
        assertEquals(GoalTrackingMode.QUANTITY, tasbeeh.config.mode)
        assertEquals(99f, tasbeeh.config.targetValue, 0.01f)
        assertEquals(33f, tasbeeh.config.stepValue, 0.01f)
        assertEquals(600, tasbeeh.config.timerTargetSeconds())

        val dua = spiritual.first { it.key == "daily_dua" }
        assertEquals(GoalTrackingMode.QUANTITY, dua.config.mode)
        assertEquals(5f, dua.config.targetValue, 0.01f)
        assertEquals("duas", dua.config.unit)
        assertEquals(600, dua.config.timerTargetSeconds())

        val azkar = spiritual.first { it.key == "daily_azkar" }
        assertEquals(GoalTrackingMode.CHECKLIST, azkar.config.mode)
        assertEquals(listOf("Morning Azkar", "Evening Azkar"), azkar.config.checklistItems)
        assertEquals(900, azkar.config.timerTargetSeconds())
    }

    @Test
    fun `quit explicit better sleep and focus audio presets manage playlist playback and backup`() = runTest {
        val presets = defaultGoalPresets()
        val quitExplicit = presets.first { it.key == "quit_explicit" }
        assertEquals(com.example.ui.home.GoalPresetCategory.QUIT, quitExplicit.category)
        assertEquals(GoalTrackingMode.QUIT_HABIT, quitExplicit.config.mode)
        assertEquals(GoalType.BREAK_HABIT, quitExplicit.goalType)

        val sleep = presets.first { it.key == "better_sleep" }
        assertEquals(com.example.ui.home.GoalPresetCategory.HEALTH, sleep.category)
        assertEquals(GoalTrackingMode.CHECKLIST, sleep.config.mode)
        assertEquals(1800, sleep.config.timerTargetSeconds())

        val focusPreset = presets.first { it.key == "focus_mode" }
        assertEquals("Focus", focusPreset.title)
        assertEquals(com.example.ui.home.GoalPresetCategory.MIND, focusPreset.category)
        assertEquals(1500, focusPreset.config.timerTargetSeconds())

        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.addGoal(
            title = focusPreset.title,
            goalType = focusPreset.goalType,
            recurrence = focusPreset.recurrence,
            config = focusPreset.config,
        )
        advanceUntilIdle()

        val focusGoal = vm.uiState.value.tasks.first { it.title == "Focus" }
        val track1 = com.example.ui.home.GoalAudioTrack("content://audio/rain", "Rain Loop")
        val track2 = com.example.ui.home.GoalAudioTrack("content://audio/lofi", "Soft Focus")
        vm.addGoalAudioTracks(focusGoal.id, listOf(track1, track2, track1)) // duplicate ignored
        advanceUntilIdle()

        val withTracks = vm.uiState.value.tasks.first { it.id == focusGoal.id }
        assertEquals(2, withTracks.resolvedGoalConfig().audioPlaylist.size)

        vm.toggleGoalAudioPlayPause(focusGoal.id)
        assertTrue(vm.goalAudioState.value.isPlaying)
        assertEquals(0, vm.goalAudioState.value.trackIndex)

        vm.nextGoalAudioTrack(focusGoal.id)
        advanceUntilIdle()
        assertEquals(1, vm.goalAudioState.value.trackIndex)
        assertTrue(vm.goalAudioState.value.isPlaying)

        vm.previousGoalAudioTrack(focusGoal.id)
        advanceUntilIdle()
        assertEquals(0, vm.goalAudioState.value.trackIndex)

        vm.toggleGoalAudioPlayPause(focusGoal.id)
        assertFalse(vm.goalAudioState.value.isPlaying)

        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()

        val restoredFocus = restoredVm.uiState.value.tasks.first { it.title == "Focus" }
        assertEquals(2, restoredFocus.resolvedGoalConfig().audioPlaylist.size)
        assertEquals("Rain Loop", restoredFocus.resolvedGoalConfig().audioPlaylist.first().title)

        vm.removeGoalAudioTrack(focusGoal.id, track1.uri)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.tasks.first { it.id == focusGoal.id }.resolvedGoalConfig().audioPlaylist.size)
        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun `start guide shows on first launch hides after done and can be replayed`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isPrefsLoaded)
        assertFalse(vm.uiState.value.hasSeenStartGuide)

        vm.markStartGuideSeen()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.hasSeenStartGuide)

        vm.replayStartGuide()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasSeenStartGuide)
        collectJob.cancel()
    }

    @Test
    fun `workspace all status filter clears pending and waiting filters`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(null, vm.uiState.value.selectedStatusFilter)
        vm.selectStatusFilter(TaskStatus.PENDING)
        advanceUntilIdle()
        assertEquals(TaskStatus.PENDING, vm.uiState.value.selectedStatusFilter)

        vm.selectStatusFilter(null)
        advanceUntilIdle()
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        vm.selectStatusFilter(TaskStatus.WAITING)
        advanceUntilIdle()
        assertEquals(TaskStatus.WAITING, vm.uiState.value.selectedStatusFilter)

        vm.selectStatusFilter(null)
        advanceUntilIdle()
        assertEquals(null, vm.uiState.value.selectedStatusFilter)
        collectJob.cancel()
    }

    @Test
    fun `media deck playback state ignores sticky audioManager isMusicActive when controller is paused or absent`() {
        // PlaybackState.STATE_PAUSED == 2, STATE_PLAYING == 3, STATE_STOPPED == 1
        assertTrue(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = 3,
                hasActiveController = true,
                hasNotificationAccess = true,
                isAudioManagerMusicActive = false,
            ),
        )
        assertFalse(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = 2,
                hasActiveController = true,
                hasNotificationAccess = true,
                isAudioManagerMusicActive = true,
            ),
        )
        assertFalse(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = 1,
                hasActiveController = true,
                hasNotificationAccess = true,
                isAudioManagerMusicActive = true,
            ),
        )
        assertFalse(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = null,
                hasActiveController = false,
                hasNotificationAccess = true,
                isAudioManagerMusicActive = true,
            ),
        )
        assertTrue(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = null,
                hasActiveController = false,
                hasNotificationAccess = false,
                isAudioManagerMusicActive = true,
            ),
        )
        assertFalse(
            RealMediaControllerTracker.resolvePlaybackIsPlaying(
                playbackState = null,
                hasActiveController = false,
                hasNotificationAccess = false,
                isAudioManagerMusicActive = false,
            ),
        )
    }

    @Test
    fun `home namaz bar links to default goal enforces time lock and persists custom times`() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(5, vm.uiState.value.namazItems.size)
        assertEquals(listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"), vm.uiState.value.namazItems.map { it.name })
        assertTrue(isNamazUnlocked("05:15", currentHour = 5, currentMinute = 15))
        assertFalse(isNamazUnlocked("05:15", currentHour = 5, currentMinute = 14))
        assertFalse(isNamazPassed("05:15", nextPrayerHHmm = "12:30", currentHour = 12, currentMinute = 29))
        assertTrue(isNamazPassed("05:15", nextPrayerHHmm = "12:30", currentHour = 12, currentMinute = 30))
        assertFalse(isNamazPassed("19:30", nextPrayerHHmm = null, currentHour = 23, currentMinute = 59))

        // Before Fajr (05:14) -> locked, not marked complete
        val lockedResult = vm.toggleNamazPrayer("Fajr", currentHour = 5, currentMinute = 14)
        assertTrue(lockedResult is NamazToggleResult.Locked)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.namazItems.first { it.name == "Fajr" }.isCompleted)

        // Exactly at Fajr (05:15) -> unlocked and marked complete
        val onTimeResult = vm.toggleNamazPrayer("Fajr", currentHour = 5, currentMinute = 15)
        assertEquals(NamazToggleResult.Toggled("Fajr", completed = true), onTimeResult)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.namazItems.first { it.name == "Fajr" }.isCompleted)
        val namazGoal = vm.uiState.value.tasks.first { it.isNamazGoal() }
        assertEquals(20, namazGoal.goalProgressPercent())

        // Mark remaining 4 after Isha (20:00) -> goal becomes DONE (100%)
        listOf("Dhuhr", "Asr", "Maghrib", "Isha").forEach { name ->
            val res = vm.toggleNamazPrayer(name, currentHour = 20, currentMinute = 0)
            assertEquals(NamazToggleResult.Toggled(name, completed = true), res)
        }
        advanceUntilIdle()
        val completedGoal = vm.uiState.value.tasks.first { it.isNamazGoal() }
        assertEquals(100, completedGoal.goalProgressPercent())
        assertEquals(TaskStatus.DONE, completedGoal.status)
        assertTrue(completedGoal.isCompleted)

        // Update Fajr time to 06:00 -> persists across backup/restore and locks at 05:30
        vm.updateNamazTime("Fajr", hour = 6, minute = 0)
        advanceUntilIdle()
        assertEquals("06:00", vm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)
        val afterMoveLocked = vm.toggleNamazPrayer("Fajr", currentHour = 5, currentMinute = 30)
        assertTrue(afterMoveLocked is NamazToggleResult.Locked)

        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()
        assertEquals("06:00", restoredVm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)

        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun `work progress metrics track 10 to 7 shift and settings survive backup restore`() = runTest {
        val pre = computeWorkProgressMetrics(hour = 9, minute = 0, startHour = 10, lengthHours = 9)
        assertEquals(0, pre.percent)
        assertEquals("9h 0m/9", pre.durationText)
        assertEquals(0, pre.filledSegments)

        val mid = computeWorkProgressMetrics(hour = 14, minute = 30, startHour = 10, lengthHours = 9)
        assertEquals(50, mid.percent)
        assertEquals("4h 30m/9", mid.durationText)
        assertEquals(5, mid.filledSegments)

        val post = computeWorkProgressMetrics(hour = 19, minute = 30, startHour = 10, lengthHours = 9)
        assertEquals(100, post.percent)
        assertEquals("0h 0m/9", post.durationText)
        assertEquals(9, post.filledSegments)

        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        assertEquals(10, vm.uiState.value.workStartHour)
        assertEquals(9, vm.uiState.value.workLengthHours)
        assertEquals(9, vm.uiState.value.workTotalSegments)

        vm.updateWorkSchedule(startHour = 9, lengthHours = 8)
        advanceUntilIdle()
        assertEquals(9, vm.uiState.value.workStartHour)
        assertEquals(8, vm.uiState.value.workLengthHours)
        assertEquals(8, vm.uiState.value.workTotalSegments)

        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()

        assertEquals(9, restoredVm.uiState.value.workStartHour)
        assertEquals(8, restoredVm.uiState.value.workLengthHours)
        assertEquals(8, restoredVm.uiState.value.workTotalSegments)

        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun `namaz prayer times parse api json compute offline fallback and sync once daily per city`() = runTest {
        val sampleJson = """
            {"data":{"timings":{
              "Fajr":"05:24 (IST)","Dhuhr":"12:18","Asr":"15:36 (IST)",
              "Maghrib":"18:04","Isha":"19:27 (IST)"
            }}}
        """.trimIndent()
        val parsed = AladhanPrayerTimesRepository.parseAladhanTimings(sampleJson)
        assertEquals("05:24", parsed["Fajr"])
        assertEquals("12:18", parsed["Dhuhr"])
        assertEquals("15:36", parsed["Asr"])
        assertEquals("18:04", parsed["Maghrib"])
        assertEquals("19:27", parsed["Isha"])

        // Offline solar calculation for Makkah on June 21 (UTC+3) produces ordered realistic times
        val local = calculateLocalPrayerTimes(2026, 6, 21, 21.4225, 39.8262, 3.0)
        val ordered = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").map {
            val (h, m) = local.getValue(it).split(":").map(String::toInt)
            h * 60 + m
        }
        assertTrue(ordered[0] in 200..360) // Fajr ~04:00-06:00
        assertTrue(ordered[0] < ordered[1] && ordered[1] < ordered[2] && ordered[2] < ordered[3] && ordered[3] < ordered[4])

        // Sync once per day per city, skips repeat same day, refreshes on new day or city change
        var fetchCalls = 0
        var nextTimes = mapOf(
            "Fajr" to "05:30",
            "Dhuhr" to "12:20",
            "Asr" to "15:40",
            "Maghrib" to "18:05",
            "Isha" to "19:25",
        )
        val fakePrayerRepo = object : PrayerTimesRepository {
            override suspend fun fetchDailyPrayerTimes(
                latitude: Double,
                longitude: Double,
                dateKey: String,
            ): Result<Map<String, String>> {
                fetchCalls++
                return Result.success(nextTimes)
            }
        }
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
            prayerTimesRepository = fakePrayerRepo,
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        // First sync today succeeds
        assertTrue(vm.syncNamazTimesIfNeeded(city = "Makkah", latitude = 21.4225, longitude = 39.8262, dateKey = "2026-12-19"))
        advanceUntilIdle()
        assertEquals(1, fetchCalls)
        assertEquals("05:30", vm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)

        // Second sync same day & same city is skipped
        assertFalse(vm.syncNamazTimesIfNeeded(city = "Makkah", latitude = 21.4225, longitude = 39.8262, dateKey = "2026-12-19"))
        assertEquals(1, fetchCalls)

        // New day refreshes automatically once
        nextTimes = nextTimes.toMutableMap().apply { put("Fajr", "05:31") }
        assertTrue(vm.syncNamazTimesIfNeeded(city = "Makkah", latitude = 21.4225, longitude = 39.8262, dateKey = "2026-12-20"))
        advanceUntilIdle()
        assertEquals(2, fetchCalls)
        assertEquals("05:31", vm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)

        // Changing city triggers a fresh sync even on the same day
        nextTimes = nextTimes.toMutableMap().apply { put("Fajr", "05:50") }
        assertTrue(vm.syncNamazTimesIfNeeded(city = "Delhi", latitude = 28.6139, longitude = 77.2090, dateKey = "2026-12-20"))
        advanceUntilIdle()
        assertEquals(3, fetchCalls)
        assertEquals("05:50", vm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)

        // Manual edit locks today's sync key so same-day sync doesn't overwrite it
        vm.updateNamazTime("Fajr", hour = 6, minute = 5)
        advanceUntilIdle()
        assertFalse(vm.syncNamazTimesIfNeeded(city = "Makkah", latitude = 21.4225, longitude = 39.8262, dateKey = com.example.ui.home.currentDateKey()))
        assertEquals("06:05", vm.uiState.value.namazItems.first { it.name == "Fajr" }.timeHHmm)

        collectJob.cancel()
    }

    @Test
    fun `light mode preset and tones resolve light tokens with readable dark ink`() {
        assertTrue(com.example.ui.home.ThemePreset.LIGHT.backgroundTone.isLight)
        assertTrue(com.example.ui.home.BackgroundTone.LIGHT_CLEAN.isLight)
        assertTrue(com.example.ui.home.BackgroundTone.LIGHT_WARM.isLight)
        assertFalse(com.example.ui.home.BackgroundTone.SLATE_DARK.isLight)

        val lightTokens = com.example.ui.theme.resolveLauncherThemeTokens(
            com.example.ui.home.LauncherUiState(
                themePreset = com.example.ui.home.ThemePreset.LIGHT,
                accentColorHex = com.example.ui.home.ThemePreset.LIGHT.accentHex,
                backgroundTone = com.example.ui.home.BackgroundTone.LIGHT_CLEAN,
            ),
        )
        assertTrue(lightTokens.isLight)
        assertTrue(lightTokens.screenBgMid.red > 0.85f && lightTokens.screenBgMid.green > 0.85f)
        assertTrue(lightTokens.textPrimary.red < 0.15f && lightTokens.textPrimary.green < 0.15f)

        val darkTokens = com.example.ui.theme.resolveLauncherThemeTokens(
            com.example.ui.home.LauncherUiState(
                themePreset = com.example.ui.home.ThemePreset.NEON_LIME,
                backgroundTone = com.example.ui.home.BackgroundTone.SLATE_DARK,
            ),
        )
        assertFalse(darkTokens.isLight)
        assertTrue(darkTokens.textPrimary.red > 0.9f)
    }

    @Test
    fun `workspace report sorts alphabetically with descending dated remarks and writable final remark`() {
        val olderTs = 1700000000000L // Nov 2023
        val middleTs = 1700086400000L // +1 day
        val latestTs = 1700172800000L // +2 days

        val tasks = listOf(
            com.example.ui.home.WorkspaceTask(
                id = 1,
                title = "zeta Vendor Check",
                category = TaskCategory.WORK,
                status = TaskStatus.WAITING,
                dueLabel = "Today",
                bossName = "Director",
                areaName = "Procurement",
                remarkHistory = listOf(
                    com.example.ui.home.TaskRemarkEntry("Initial call", olderTs),
                    com.example.ui.home.TaskRemarkEntry("Final quote received", latestTs),
                    com.example.ui.home.TaskRemarkEntry("Follow-up sent", middleTs),
                ),
            ),
            com.example.ui.home.WorkspaceTask(
                id = 2,
                title = "Alpha Budget Review",
                category = TaskCategory.WORK,
                status = TaskStatus.PENDING,
                dueLabel = "Tomorrow",
                bossName = "CFO",
                areaName = "Finance",
                remark = "Legacy single remark",
            ),
            com.example.ui.home.WorkspaceTask(
                id = 3,
                title = "middle Site Audit",
                category = TaskCategory.PERSONAL,
                status = TaskStatus.DONE,
                dueLabel = "Done",
            ),
        )

        val rows = com.example.data.reports.WorkspaceReportManager.buildReportRows(
            tasks = tasks,
            locale = java.util.Locale.US,
        )

        assertEquals(3, rows.size)
        assertEquals(listOf(1, 2, 3), rows.map { it.serialNo })
        assertEquals(
            listOf("Alpha Budget Review", "middle Site Audit", "zeta Vendor Check"),
            rows.map { it.taskTitle },
        )
        assertEquals("Boss: CFO | Area: Finance", rows[0].bossAndAreaText)
        assertEquals("Legacy single remark", rows[0].remarksText)
        assertEquals("", rows[0].finalRemark)
        assertEquals("Boss: Director | Area: Procurement", rows[2].bossAndAreaText)

        val zetaRemarkLines = rows[2].remarksText.lines()
        assertEquals(3, zetaRemarkLines.size)
        assertTrue(zetaRemarkLines[0].endsWith("] Final quote received"))
        assertTrue(zetaRemarkLines[1].endsWith("] Follow-up sent"))
        assertTrue(zetaRemarkLines[2].endsWith("] Initial call"))
        assertEquals("Waiting", rows[2].statusLabel)
        assertEquals("", rows[2].finalRemark)

        val xml = com.example.data.reports.WorkspaceReportManager.buildTasksWorksheetXml(rows)
        assertTrue(xml.contains("Sr. No."))
        assertTrue(xml.contains("Task Name (Boss / Area)"))
        assertTrue(xml.contains("Remarks (Latest First)"))
        assertTrue(xml.contains("Status"))
        assertTrue(xml.contains("Final Remark (Meeting Notes)"))
        assertTrue(xml.contains("""xml:space="preserve""""))
        assertTrue(xml.contains("Alpha Budget Review\nBoss: CFO | Area: Finance"))
        assertTrue(xml.indexOf("Final quote received") < xml.indexOf("Initial call"))
        assertTrue(xml.contains("""<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>"""))
        assertTrue(xml.contains("""<pageMargins left="0.3" right="0.3" top="0.4" bottom="0.4" header="0.2" footer="0.2"/>"""))
        assertTrue(xml.contains("""<pageSetup paperSize="9" orientation="portrait" fitToWidth="1" fitToHeight="0"/>"""))
    }

    @Test
    fun `clear old data deletes older months and history while keeping current month goals and recurring masters`() = runTest {
        val storage = InMemoryLauncherStorage()
        storage.restoreMasterBackup(
            tasks = listOf(
                // Old one-time Work -> must be deleted
                com.example.ui.home.WorkspaceTask(
                    id = 1,
                    title = "Old One-Time Audit",
                    category = TaskCategory.WORK,
                    status = TaskStatus.DONE,
                    dueLabel = "Last Month",
                    monthKey = "2026-10",
                    recurrence = TaskRecurrence.ONCE,
                    remark = "Old note",
                    remarkHistory = listOf(com.example.ui.home.TaskRemarkEntry("Old note", 1700000000000L)),
                ),
                // Old recurring Monthly with NO current-month copy -> keep newest master with remarks cleared
                com.example.ui.home.WorkspaceTask(
                    id = 2,
                    title = "Monthly GST Filing",
                    category = TaskCategory.WORK,
                    status = TaskStatus.DONE,
                    dueLabel = "1st of Month",
                    monthKey = "2026-09",
                    recurrence = TaskRecurrence.MONTHLY,
                    remark = "Sept filed",
                    remarkHistory = listOf(com.example.ui.home.TaskRemarkEntry("Sept filed", 1700000000000L)),
                ),
                com.example.ui.home.WorkspaceTask(
                    id = 3,
                    title = "Monthly GST Filing",
                    category = TaskCategory.WORK,
                    status = TaskStatus.DONE,
                    dueLabel = "1st of Month",
                    monthKey = "2026-11",
                    recurrence = TaskRecurrence.MONTHLY,
                    bossName = "CFO",
                    areaName = "Tax",
                    remark = "Nov filed",
                    remarkHistory = listOf(com.example.ui.home.TaskRemarkEntry("Nov filed", 1700100000000L)),
                ),
                // Old recurring Weekly that ALREADY has a current-month copy -> delete older copy
                com.example.ui.home.WorkspaceTask(
                    id = 4,
                    title = "Weekly Sync",
                    category = TaskCategory.PERSONAL,
                    status = TaskStatus.DONE,
                    dueLabel = "Today",
                    monthKey = "2026-11",
                    recurrence = TaskRecurrence.WEEKLY,
                    recurrenceDayOfWeek = 2,
                ),
                com.example.ui.home.WorkspaceTask(
                    id = 5,
                    title = "Weekly Sync",
                    category = TaskCategory.PERSONAL,
                    status = TaskStatus.PENDING,
                    dueLabel = "Today",
                    monthKey = "2026-12",
                    recurrence = TaskRecurrence.WEEKLY,
                    recurrenceDayOfWeek = 2,
                ),
                // Current-month one-time task -> MUST stay untouched
                com.example.ui.home.WorkspaceTask(
                    id = 6,
                    title = "Active Dec Task",
                    category = TaskCategory.WORK,
                    status = TaskStatus.PENDING,
                    dueLabel = "Today",
                    monthKey = "2026-12",
                    recurrence = TaskRecurrence.ONCE,
                    remark = "Keep this",
                ),
                // Old-month Goal -> MUST stay untouched
                com.example.ui.home.WorkspaceTask(
                    id = 7,
                    title = "Read Quran Daily",
                    category = TaskCategory.GOALS,
                    status = TaskStatus.PENDING,
                    dueLabel = "Today",
                    monthKey = "2026-10",
                    recurrence = TaskRecurrence.DAILY,
                ),
            ),
            prefs = com.example.data.local.LauncherPrefsSnapshot(),
        )
        val vm = LauncherViewModel(
            storage = storage,
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        // Without password set, clearOldDataWithPassword rejects
        assertTrue(
            vm.clearOldDataWithPassword("1234", currentMonth = "2026-12")
                is com.example.ui.home.OldDataCleanupResult.WrongPassword,
        )

        // Set password & clear old data
        val setupRes = vm.setupPasswordAndClearOldData("secret", currentMonth = "2026-12")
        assertTrue(setupRes is com.example.ui.home.OldDataCleanupResult.Success)
        val success = setupRes as com.example.ui.home.OldDataCleanupResult.Success
        assertEquals(3, success.deletedCount) // ids 1, 2, 4 deleted
        assertEquals(1, success.clearedHistoryCount) // id 3 remark history wiped
        assertEquals(1, success.keptRecurringCount) // id 3 master kept
        advanceUntilIdle()

        val remainingIds = vm.uiState.value.tasks.map { it.id }.toSet()
        assertFalse(1 in remainingIds)
        assertFalse(2 in remainingIds)
        assertFalse(4 in remainingIds)
        assertTrue(3 in remainingIds)
        assertTrue(5 in remainingIds)
        assertTrue(6 in remainingIds)
        assertTrue(7 in remainingIds)

        val gstMaster = vm.uiState.value.tasks.first { it.id == 3 }
        assertEquals("", gstMaster.remark)
        assertTrue(gstMaster.remarkHistory.isEmpty())
        assertEquals(TaskRecurrence.MONTHLY, gstMaster.recurrence)
        assertEquals("CFO", gstMaster.bossName)

        // Wrong password rejected after password is set
        assertTrue(
            vm.clearOldDataWithPassword("wrong", currentMonth = "2026-12")
                is com.example.ui.home.OldDataCleanupResult.WrongPassword,
        )

        collectJob.cancel()
    }

    @Test
    fun `starred task toggle defaults workspace to starred when present and all when none`() = runTest {
        val month = com.example.ui.home.currentMonthKey()
        val storage = InMemoryLauncherStorage()
        storage.restoreMasterBackup(
            tasks = listOf(
                com.example.ui.home.WorkspaceTask(
                    id = 1,
                    title = "Quarterly Plan",
                    category = TaskCategory.WORK,
                    status = TaskStatus.PENDING,
                    dueLabel = "Today",
                    monthKey = month,
                    isStarred = false,
                ),
                com.example.ui.home.WorkspaceTask(
                    id = 2,
                    title = "Pay Bills",
                    category = TaskCategory.PERSONAL,
                    status = TaskStatus.PENDING,
                    dueLabel = "Today",
                    monthKey = month,
                    isStarred = false,
                ),
            ),
            prefs = com.example.data.local.LauncherPrefsSnapshot(),
        )
        val vm = LauncherViewModel(
            storage = storage,
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        // No starred tasks -> defaults to All filter
        assertFalse(vm.uiState.value.isStarredFilterSelected)
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        // Star a Work task
        vm.toggleTaskStar(1)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.tasks.first { it.id == 1 }.isStarred)

        // Entering Workspace now selects Starred automatically
        vm.applyDefaultWorkspaceStatusFilter()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isStarredFilterSelected)
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        // Selecting Pending clears Starred
        vm.selectStatusFilter(TaskStatus.PENDING)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isStarredFilterSelected)
        assertEquals(TaskStatus.PENDING, vm.uiState.value.selectedStatusFilter)

        // Switching to Personal (no starred tasks) defaults to All
        vm.selectWorkspaceFilter(WorkspaceFilter.PERSONAL)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isStarredFilterSelected)
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        // Switching back to Work (has starred task) defaults to Starred
        vm.selectWorkspaceFilter(WorkspaceFilter.WORK)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isStarredFilterSelected)
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        // Backup round-trip preserves isStarred
        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()
        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()
        assertTrue(restoredVm.uiState.value.tasks.first { it.id == 1 }.isStarred)
        assertFalse(restoredVm.uiState.value.tasks.first { it.id == 2 }.isStarred)

        // Unstarring the last Work task causes next Workspace entry to default back to All
        vm.toggleTaskStar(1)
        advanceUntilIdle()
        vm.applyDefaultWorkspaceStatusFilter()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isStarredFilterSelected)
        assertEquals(null, vm.uiState.value.selectedStatusFilter)

        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun expenseTabCrudCategoriesAndBackupRoundTrip() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        // Default presets include required categories
        val presets = vm.uiState.value.expenseCategories
        assertTrue(listOf("Fuel", "Food", "Medical", "Grocery", "Dairy", "Vegetables", "Clothes").all { it in presets })

        // Custom category add & remove
        vm.addExpenseCategory("Pet Care")
        advanceUntilIdle()
        assertTrue("Pet Care" in vm.uiState.value.expenseCategories)

        // Add & update & toggle importance
        val now = System.currentTimeMillis()
        vm.addExpense(
            title = "Petrol refill",
            amount = 1500.5,
            category = "Fuel",
            dateMillis = now,
            isImportant = true,
        )
        vm.addExpense(
            title = "Snack",
            amount = 80.0,
            category = "Food",
            dateMillis = now,
            isImportant = false,
        )
        advanceUntilIdle()

        val fuel = vm.uiState.value.expenses.first { it.title == "Petrol refill" }
        assertEquals(1500.5, fuel.amount, 0.001)
        assertTrue(fuel.isImportant)

        vm.toggleExpenseImportance(fuel.id)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.expenses.first { it.id == fuel.id }.isImportant)

        // Filter & sort state updates
        vm.selectExpenseCategoryFilter("Fuel")
        vm.selectExpenseImportanceFilter(ExpenseImportanceFilter.NOT_IMPORTANT)
        vm.selectExpenseSortOption(ExpenseSortOption.AMOUNT_HIGH)
        advanceUntilIdle()
        assertEquals("Fuel", vm.uiState.value.selectedExpenseCategoryFilter)
        assertEquals(ExpenseImportanceFilter.NOT_IMPORTANT, vm.uiState.value.selectedExpenseImportanceFilter)
        assertEquals(ExpenseSortOption.AMOUNT_HIGH, vm.uiState.value.selectedExpenseSortOption)

        // Unified master backup round-trip restores expenses and custom categories
        val backupJson = vm.exportMasterBackupJson()
        val restoredVm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob2 = launch { restoredVm.uiState.collect() }
        advanceUntilIdle()

        assertTrue(restoredVm.restoreMasterBackupJson(backupJson).isSuccess)
        advanceUntilIdle()

        assertEquals(2, restoredVm.uiState.value.expenses.size)
        assertTrue("Pet Care" in restoredVm.uiState.value.expenseCategories)
        assertEquals(1500.5, restoredVm.uiState.value.expenses.first { it.title == "Petrol refill" }.amount, 0.001)
        assertFalse(restoredVm.uiState.value.expenses.first { it.title == "Petrol refill" }.isImportant)

        // Delete & remove category
        restoredVm.deleteExpense(restoredVm.uiState.value.expenses.first { it.title == "Snack" }.id)
        restoredVm.removeExpenseCategory("Pet Care")
        advanceUntilIdle()
        assertEquals(1, restoredVm.uiState.value.expenses.size)
        assertFalse("Pet Care" in restoredVm.uiState.value.expenseCategories)

        // Default Home widget order places EXPENSE_SUMMARY immediately after CATEGORY_COUNTS
        val defaults = com.example.ui.home.defaultEnabledHomeWidgets()
        val taskIdx = defaults.indexOf(com.example.ui.home.HomeWidgetType.CATEGORY_COUNTS)
        val expenseIdx = defaults.indexOf(com.example.ui.home.HomeWidgetType.EXPENSE_SUMMARY)
        assertTrue(taskIdx >= 0 && expenseIdx == taskIdx + 1)

        // Opening Expense from Home widget selects EXPENSE tab, current month, and exact importance filter
        restoredVm.openExpenseWorkspace(ExpenseImportanceFilter.IMPORTANT)
        advanceUntilIdle()
        assertEquals(WorkspaceFilter.EXPENSE, restoredVm.uiState.value.selectedFilter)
        assertEquals(ExpenseImportanceFilter.IMPORTANT, restoredVm.uiState.value.selectedExpenseImportanceFilter)
        assertEquals("All", restoredVm.uiState.value.selectedExpenseCategoryFilter)

        restoredVm.openExpenseWorkspace(ExpenseImportanceFilter.NOT_IMPORTANT)
        advanceUntilIdle()
        assertEquals(ExpenseImportanceFilter.NOT_IMPORTANT, restoredVm.uiState.value.selectedExpenseImportanceFilter)

        restoredVm.openExpenseWorkspace(ExpenseImportanceFilter.ALL)
        advanceUntilIdle()
        assertEquals(ExpenseImportanceFilter.ALL, restoredVm.uiState.value.selectedExpenseImportanceFilter)

        collectJob.cancel()
        collectJob2.cancel()
    }

    @Test
    fun incrementTasbeehByIdCountsWithoutSwitchingActiveSelection() = runTest {
        val vm = LauncherViewModel(
            storage = InMemoryLauncherStorage(),
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        val initialActiveId = vm.uiState.value.zikrId
        val other = buildTasbeehCatalog(vm.uiState.value.tasbeehMemories)
            .first { it.id != initialActiveId }

        vm.incrementTasbeehById(other.id)
        vm.incrementTasbeehById(other.id)
        advanceUntilIdle()

        assertEquals(initialActiveId, vm.uiState.value.zikrId)
        assertEquals(2, vm.uiState.value.tasbeehMemories[other.id]?.currentCount)
        assertEquals(2, vm.uiState.value.tasbeehMemories[other.id]?.allTimeCount)
        assertEquals(2, vm.uiState.value.zikrLifetimeCount)

        // Selecting it with the tick button makes it active with the saved count intact
        vm.selectTasbeehById(other.id)
        advanceUntilIdle()
        assertEquals(other.id, vm.uiState.value.zikrId)
        assertEquals(2, vm.uiState.value.zikrCount)

        collectJob.cancel()
    }

    @Test
    fun weatherLocationFormatterShortensStateAndCountryCodes() {
        assertEquals(
            "Raipur CG IN",
            com.example.data.sensors.formatCompactLocationLabel(
                city = "Raipur",
                state = "Chhattisgarh",
                countryCode = "IN",
                countryName = "India",
            ),
        )
        assertEquals(
            "Raipur CG IN",
            com.example.data.sensors.formatCompactLocationFromRegion("Raipur", "Chattisgarh, India"),
        )
        assertEquals(
            "Makkah SA",
            com.example.data.sensors.formatCompactLocationFromRegion("Makkah", "Saudi Arabia"),
        )
    }

    @Test
    fun widgetPanelCrudReorderingAndBackupRoundTrip() = runTest {
        val storage = InMemoryLauncherStorage()
        val vm = LauncherViewModel(
            storage = storage,
            weatherRepository = FakeWeatherRepository(),
        )
        val collectJob = launch { vm.uiState.collect() }
        advanceUntilIdle()

        vm.addQuickDialContact("Mom", "+91 98765 43210", "Family")
        vm.addQuickDialContact("Office", "0771-400123", "Work")
        vm.addQuickLink("Portal", "example.com/dashboard")
        vm.addQuickLink("Unsafe", "javascript:alert(1)")
        vm.saveWidgetPanelNote("Gate code 4821")
        vm.toggleWidgetPanelSection(com.example.ui.home.WidgetPanelSection.QUICK_LINKS)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(2, state.quickDialContacts.size)
        assertEquals("Mom", state.quickDialContacts[0].name)
        assertEquals(1, state.quickLinks.size)
        assertEquals("https://example.com/dashboard", state.quickLinks[0].url)
        assertEquals("Gate code 4821", state.widgetPanelNote)
        assertFalse(com.example.ui.home.WidgetPanelSection.QUICK_LINKS in state.enabledWidgetPanelSections)

        // Reorder and update
        val officeId = state.quickDialContacts[1].id
        vm.moveQuickDialContact(officeId, -1)
        vm.updateQuickDialContact(officeId, "HQ Office", "0771-400999", "Work")
        advanceUntilIdle()
        assertEquals("HQ Office", vm.uiState.value.quickDialContacts[0].name)
        assertEquals("0771-400999", vm.uiState.value.quickDialContacts[0].phone)

        // Backup round-trip
        val json = vm.exportMasterBackupJson()
        vm.deleteQuickDialContact(officeId)
        vm.saveWidgetPanelNote("")
        vm.resetWidgetPanelSections()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.quickDialContacts.size)
        assertEquals("", vm.uiState.value.widgetPanelNote)

        val restoreResult = vm.restoreMasterBackupJson(json)
        assertTrue(restoreResult.isSuccess)
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.quickDialContacts.size)
        assertEquals("HQ Office", vm.uiState.value.quickDialContacts[0].name)
        assertEquals("Gate code 4821", vm.uiState.value.widgetPanelNote)
        assertEquals(1, vm.uiState.value.quickLinks.size)
        assertFalse(com.example.ui.home.WidgetPanelSection.QUICK_LINKS in vm.uiState.value.enabledWidgetPanelSections)

        collectJob.cancel()
    }
}
