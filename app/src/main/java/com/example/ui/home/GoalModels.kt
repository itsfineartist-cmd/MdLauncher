package com.example.ui.home

import androidx.compose.runtime.Immutable
import com.example.data.backup.LauncherBackupManager
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class GoalTrackingMode(val label: String, val shortHint: String) {
    CHECKLIST("Checklist", "Multi-step daily items (e.g. 5 Namaz)"),
    QUANTITY("Quantity", "Track count or volume (e.g. Water ml)"),
    DURATION_DISTANCE("Time & Distance", "Manual km & minutes (no health sensor)"),
    QUIT_HABIT("Quit Habit", "Clean streak, urges, SOS & money saved"),
    SIMPLE_HABIT("Simple Daily", "Done/Pending + custom book or topic"),
}

enum class GoalPresetCategory(val label: String) {
    ALL("All"),
    SPIRITUAL("Spiritual"),
    HEALTH("Health"),
    FITNESS("Fitness"),
    QUIT("Quit"),
    MIND("Mind"),
}

@Immutable
data class GoalUrgeEntry(
    val timestampMillis: Long = System.currentTimeMillis(),
    val trigger: String = "Stress",
    val intensity: Int = 3, // 1..5
    val resisted: Boolean = true,
    val note: String = "",
)

@Immutable
data class GoalHealthMilestone(
    val label: String,
    val description: String,
    val hoursRequired: Long,
)

@Immutable
data class GoalConfig(
    val mode: GoalTrackingMode = GoalTrackingMode.SIMPLE_HABIT,
    val presetKey: String = "custom",
    // CHECKLIST mode (e.g., 5 Daily Namaz: Fajr, Dhuhr, Asr, Maghrib, Isha)
    val checklistItems: List<String> = emptyList(),
    val checkedItems: List<String> = emptyList(),
    val checklistItemTimes: Map<String, String> = emptyMap(),
    // QUANTITY mode (e.g., Water Intake: 2500 ml, step 250 ml)
    val targetValue: Float = 0f,
    val currentValue: Float = 0f,
    val unit: String = "",
    val stepValue: Float = 1f,
    // DURATION_DISTANCE mode (manual user input only, no device health API)
    val targetDistanceKm: Float = 0f,
    val loggedDistanceKm: Float = 0f,
    val targetDurationMin: Int = 0,
    val loggedDurationMin: Int = 0,
    // QUIT_HABIT mode (e.g., Quit Smoking, Quit Sugar)
    val quitStartMillis: Long = 0L,
    val costPerDay: Float = 0f,
    val unitsPerDay: Int = 0,
    val unitLabel: String = "cigarettes",
    val currencySymbol: String = "$",
    val cleanCheckedToday: Boolean = false,
    val slipCount: Int = 0,
    val urgeHistory: List<GoalUrgeEntry> = emptyList(),
    // SIMPLE_HABIT mode (e.g., Read 30 min daily with custom Book Name)
    val customLabel: String = "",
    val customLabelTitle: String = "Book / Focus",
    val focusMinutesTarget: Int = 0,
    // Focus audio playlist (user-picked local audio URIs)
    val audioPlaylist: List<GoalAudioTrack> = emptyList(),
    val currentTrackIndex: Int = 0,
    // Streak & Daily Progress History (dateKey "yyyy-MM-dd" -> 0..100%)
    val streakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val lastProgressDate: String = "",
    val historyMap: Map<String, Int> = emptyMap(),
)

@Immutable
data class GoalAudioTrack(
    val uri: String,
    val title: String,
)

@Immutable
data class GoalAudioPlaybackState(
    val activeTaskId: Int? = null,
    val trackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val errorMessage: String? = null,
)

@Immutable
data class GoalPresetTemplate(
    val key: String,
    val title: String,
    val subtitle: String,
    val category: GoalPresetCategory,
    val goalType: GoalType,
    val recurrence: TaskRecurrence,
    val config: GoalConfig,
)

fun smokingRecoveryMilestones(): List<GoalHealthMilestone> = listOf(
    GoalHealthMilestone("20 min", "Heart rate & blood pressure start dropping", 1L),
    GoalHealthMilestone("12 hrs", "Carbon monoxide returns to normal levels", 12L),
    GoalHealthMilestone("24 hrs", "Lungs begin clearing mucus & debris", 24L),
    GoalHealthMilestone("48 hrs", "Sense of taste & smell noticeably improve", 48L),
    GoalHealthMilestone("1 week", "Breathing easier & energy steadier", 24L * 7),
    GoalHealthMilestone("2 weeks", "Circulation & lung function boost", 24L * 14),
    GoalHealthMilestone("1 month", "Coughing & shortness of breath decrease", 24L * 30),
    GoalHealthMilestone("3 months", "Lung capacity significantly recovers", 24L * 90),
    GoalHealthMilestone("1 year", "Heart disease risk cut nearly in half", 24L * 365),
)

fun defaultUrgeTriggers(): List<String> = listOf(
    "Stress",
    "Coffee",
    "After Meal",
    "Boredom",
    "Alone",
    "Phone in Bed",
    "Social",
    "Work Break",
    "Late Night",
)

fun defaultGoalPresets(nowMillis: Long = System.currentTimeMillis()): List<GoalPresetTemplate> = listOf(
    GoalPresetTemplate(
        key = "namaz_5",
        title = "5 Daily Namaz",
        subtitle = "Mark Fajr, Dhuhr, Asr, Maghrib & Isha one by one",
        category = GoalPresetCategory.SPIRITUAL,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "namaz_5",
            checklistItems = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"),
            checklistItemTimes = defaultNamazSchedule(),
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "quran_daily",
        title = "Quran Reading",
        subtitle = "Track daily recitation with Surah or Juz name",
        category = GoalPresetCategory.SPIRITUAL,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.SIMPLE_HABIT,
            presetKey = "quran_daily",
            customLabelTitle = "Surah / Juz",
            focusMinutesTarget = 15,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "daily_tasbeeh",
        title = "Daily Tasbeeh",
        subtitle = "Set daily tasbeeh count & countdown timer",
        category = GoalPresetCategory.SPIRITUAL,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUANTITY,
            presetKey = "daily_tasbeeh",
            targetValue = 99f,
            currentValue = 0f,
            unit = "times",
            stepValue = 33f,
            focusMinutesTarget = 10,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "daily_dua",
        title = "Daily Dua",
        subtitle = "Set daily dua quantity & countdown timer",
        category = GoalPresetCategory.SPIRITUAL,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUANTITY,
            presetKey = "daily_dua",
            targetValue = 5f,
            currentValue = 0f,
            unit = "duas",
            stepValue = 1f,
            focusMinutesTarget = 10,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "daily_azkar",
        title = "Morning & Evening Azkar",
        subtitle = "Track morning and evening azkar with optional timer",
        category = GoalPresetCategory.SPIRITUAL,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "daily_azkar",
            checklistItems = listOf("Morning Azkar", "Evening Azkar"),
            focusMinutesTarget = 15,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "water_intake",
        title = "Water Intake",
        subtitle = "Quick-add glasses or ml to hit daily hydration",
        category = GoalPresetCategory.HEALTH,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUANTITY,
            presetKey = "water_intake",
            targetValue = 2500f,
            currentValue = 0f,
            unit = "ml",
            stepValue = 250f,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "quit_smoking",
        title = "Quit Smoking",
        subtitle = "Urge SOS breathing timer, triggers, clean streak & savings",
        category = GoalPresetCategory.QUIT,
        goalType = GoalType.BREAK_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUIT_HABIT,
            presetKey = "quit_smoking",
            quitStartMillis = nowMillis,
            costPerDay = 8f,
            unitsPerDay = 10,
            unitLabel = "cigarettes",
            currencySymbol = "$",
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "quit_sugar",
        title = "No Sugar / Junk Food",
        subtitle = "Log cravings, stay clean daily & track savings",
        category = GoalPresetCategory.QUIT,
        goalType = GoalType.BREAK_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUIT_HABIT,
            presetKey = "quit_sugar",
            quitStartMillis = nowMillis,
            costPerDay = 5f,
            unitsPerDay = 1,
            unitLabel = "treats",
            currencySymbol = "$",
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "quit_scrolling",
        title = "Quit Doomscrolling",
        subtitle = "Beat phone urges & build mindful focus",
        category = GoalPresetCategory.QUIT,
        goalType = GoalType.BREAK_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUIT_HABIT,
            presetKey = "quit_scrolling",
            quitStartMillis = nowMillis,
            costPerDay = 0f,
            unitsPerDay = 0,
            unitLabel = "sessions",
            currencySymbol = "$",
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "quit_explicit",
        title = "Quit Explicit Content",
        subtitle = "Clean streak, urge SOS breathing timer & triggers",
        category = GoalPresetCategory.QUIT,
        goalType = GoalType.BREAK_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUIT_HABIT,
            presetKey = "quit_explicit",
            quitStartMillis = nowMillis,
            costPerDay = 0f,
            unitsPerDay = 0,
            unitLabel = "slips",
            currencySymbol = "$",
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "better_sleep",
        title = "Better Sleep",
        subtitle = "Bedtime wind-down checklist with 30-min timer",
        category = GoalPresetCategory.HEALTH,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "better_sleep",
            checklistItems = listOf("No Screens 30m", "Dim Lights", "Set Alarm", "In Bed on Time"),
            focusMinutesTarget = 30,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "focus_mode",
        title = "Focus",
        subtitle = "Focus timer + custom song/audio list in one compact box",
        category = GoalPresetCategory.MIND,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.SIMPLE_HABIT,
            presetKey = "focus_mode",
            customLabelTitle = "Focus Topic",
            focusMinutesTarget = 25,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "running",
        title = "Running",
        subtitle = "Manual time (min) & distance (km) log with pace",
        category = GoalPresetCategory.FITNESS,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.DURATION_DISTANCE,
            presetKey = "running",
            targetDistanceKm = 5f,
            targetDurationMin = 30,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "walking",
        title = "Walking",
        subtitle = "Log daily walk duration & kilometres manually",
        category = GoalPresetCategory.FITNESS,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.DURATION_DISTANCE,
            presetKey = "walking",
            targetDistanceKm = 3f,
            targetDurationMin = 30,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "read_30m",
        title = "Read 30 Min Daily",
        subtitle = "Simple Done/Pending with your current book name",
        category = GoalPresetCategory.MIND,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.SIMPLE_HABIT,
            presetKey = "read_30m",
            customLabelTitle = "Book Name",
            focusMinutesTarget = 30,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "workout_checklist",
        title = "Daily Workout",
        subtitle = "Warm-up, Strength, Cardio & Stretching checklist",
        category = GoalPresetCategory.FITNESS,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "workout_checklist",
            checklistItems = listOf("Warm-up", "Strength", "Cardio", "Stretch"),
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "pushups_qty",
        title = "Push-ups / Reps",
        subtitle = "Count sets across the day until you hit your target",
        category = GoalPresetCategory.FITNESS,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.QUANTITY,
            presetKey = "pushups_qty",
            targetValue = 50f,
            unit = "reps",
            stepValue = 10f,
            lastProgressDate = currentDateKey(),
        ),
    ),
    GoalPresetTemplate(
        key = "evening_routine",
        title = "Night Routine",
        subtitle = "No screens, Brush, Plan tomorrow & Lights out",
        category = GoalPresetCategory.HEALTH,
        goalType = GoalType.ADD_HABIT,
        recurrence = TaskRecurrence.DAILY,
        config = GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "evening_routine",
            checklistItems = listOf("No Screens", "Brush", "Plan Tomorrow", "Lights Out"),
            lastProgressDate = currentDateKey(),
        ),
    ),
)

fun GoalConfig.progressPercent(fallbackDone: Boolean = false): Int {
    val pct = when (mode) {
        GoalTrackingMode.CHECKLIST -> {
            if (checklistItems.isEmpty()) {
                if (fallbackDone) 100 else 0
            } else {
                val checked = checklistItems.count { it in checkedItems }
                ((checked * 100f) / checklistItems.size).roundToInt()
            }
        }
        GoalTrackingMode.QUANTITY -> {
            if (targetValue <= 0f) {
                if (fallbackDone) 100 else 0
            } else {
                ((currentValue / targetValue) * 100f).roundToInt()
            }
        }
        GoalTrackingMode.DURATION_DISTANCE -> {
            val hasDist = targetDistanceKm > 0f
            val hasTime = targetDurationMin > 0
            when {
                hasDist && hasTime -> {
                    val dRatio = (loggedDistanceKm / targetDistanceKm).coerceIn(0f, 1f)
                    val tRatio = (loggedDurationMin.toFloat() / targetDurationMin.toFloat()).coerceIn(0f, 1f)
                    (((dRatio + tRatio) / 2f) * 100f).roundToInt()
                }
                hasDist -> ((loggedDistanceKm / targetDistanceKm) * 100f).roundToInt()
                hasTime -> ((loggedDurationMin.toFloat() / targetDurationMin.toFloat()) * 100f).roundToInt()
                else -> if (fallbackDone) 100 else 0
            }
        }
        GoalTrackingMode.QUIT_HABIT -> if (cleanCheckedToday || fallbackDone) 100 else 0
        GoalTrackingMode.SIMPLE_HABIT -> if (fallbackDone) 100 else 0
    }
    return pct.coerceIn(0, 100)
}

fun GoalConfig.isGoalCompleted(fallbackDone: Boolean = false): Boolean = when (mode) {
    GoalTrackingMode.CHECKLIST -> {
        if (checklistItems.isEmpty()) fallbackDone
        else checklistItems.all { it in checkedItems }
    }
    GoalTrackingMode.QUANTITY -> {
        if (targetValue <= 0f) fallbackDone
        else currentValue >= targetValue
    }
    GoalTrackingMode.DURATION_DISTANCE -> {
        val hasDist = targetDistanceKm > 0f
        val hasTime = targetDurationMin > 0
        when {
            hasDist && hasTime -> loggedDistanceKm >= targetDistanceKm && loggedDurationMin >= targetDurationMin
            hasDist -> loggedDistanceKm >= targetDistanceKm
            hasTime -> loggedDurationMin >= targetDurationMin
            else -> fallbackDone
        }
    }
    GoalTrackingMode.QUIT_HABIT -> cleanCheckedToday || fallbackDone
    GoalTrackingMode.SIMPLE_HABIT -> fallbackDone
}

fun GoalConfig.formatCleanDuration(nowMillis: Long = System.currentTimeMillis()): String {
    if (quitStartMillis <= 0L) return "0d 0h"
    val diffMs = (nowMillis - quitStartMillis).coerceAtLeast(0L)
    val totalMinutes = diffMs / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}

fun GoalConfig.cleanHours(nowMillis: Long = System.currentTimeMillis()): Long {
    if (quitStartMillis <= 0L) return 0L
    return ((nowMillis - quitStartMillis).coerceAtLeast(0L)) / 3_600_000L
}

fun GoalConfig.computeMoneySaved(nowMillis: Long = System.currentTimeMillis()): Float {
    if (quitStartMillis <= 0L || costPerDay <= 0f) return 0f
    val elapsedDays = (nowMillis - quitStartMillis).coerceAtLeast(0L) / 86_400_000f
    return elapsedDays * costPerDay
}

fun GoalConfig.computeUnitsAvoided(nowMillis: Long = System.currentTimeMillis()): Int {
    if (quitStartMillis <= 0L || unitsPerDay <= 0) return 0
    val elapsedDays = (nowMillis - quitStartMillis).coerceAtLeast(0L) / 86_400_000f
    return (elapsedDays * unitsPerDay).roundToInt().coerceAtLeast(0)
}

fun GoalConfig.formatPace(): String? {
    if (loggedDistanceKm <= 0.05f || loggedDurationMin <= 0) return null
    val minPerKm = loggedDurationMin / loggedDistanceKm
    val wholeMin = minPerKm.toInt()
    val sec = ((minPerKm - wholeMin) * 60f).roundToInt().coerceIn(0, 59)
    return String.format(Locale.US, "%d:%02d /km", wholeMin, sec)
}

fun formatGoalNumber(value: Float): String {
    return if (value % 1f == 0f) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

@Immutable
data class GoalTimerState(
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val endTimeMillis: Long = 0L,
    val isFinished: Boolean = false,
)

fun GoalConfig.timerTargetSeconds(): Int = when (mode) {
    GoalTrackingMode.SIMPLE_HABIT -> focusMinutesTarget.coerceAtLeast(0) * 60
    GoalTrackingMode.DURATION_DISTANCE -> {
        val remainingMin = (targetDurationMin - loggedDurationMin).coerceAtLeast(0)
        val effectiveMin = if (remainingMin == 0 && targetDurationMin > 0) targetDurationMin else remainingMin
        maxOf(effectiveMin, focusMinutesTarget.coerceAtLeast(0)) * 60
    }
    else -> focusMinutesTarget.coerceAtLeast(0) * 60
}

fun GoalConfig.hasFocusAudioPlayer(): Boolean =
    presetKey == "focus_mode" || audioPlaylist.isNotEmpty()

fun formatCountdownClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun WorkspaceTask.resolvedGoalConfig(): GoalConfig {
    val decoded = GoalConfigCodec.decode(goalConfigJson)
    if (decoded != null) return decoded
    val lower = title.lowercase(Locale.US)
    return when {
        goalType == GoalType.BREAK_HABIT || lower.contains("quit") || lower.contains("no ") -> GoalConfig(
            mode = GoalTrackingMode.QUIT_HABIT,
            presetKey = "legacy_quit",
            quitStartMillis = System.currentTimeMillis(),
            cleanCheckedToday = isCompleted,
            lastProgressDate = currentDateKey(),
        )
        lower.contains("namaz") || lower.contains("prayer") || lower.contains("salah") -> GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "namaz_5",
            checklistItems = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"),
            checklistItemTimes = defaultNamazSchedule(),
            lastProgressDate = currentDateKey(),
        )
        lower.contains("water") || lower.contains("hydrat") -> GoalConfig(
            mode = GoalTrackingMode.QUANTITY,
            presetKey = "water_intake",
            targetValue = 2500f,
            unit = "ml",
            stepValue = 250f,
            lastProgressDate = currentDateKey(),
        )
        lower.contains("read") -> GoalConfig(
            mode = GoalTrackingMode.SIMPLE_HABIT,
            presetKey = "read_30m",
            customLabelTitle = "Book Name",
            focusMinutesTarget = 20,
            lastProgressDate = currentDateKey(),
        )
        else -> GoalConfig(
            mode = GoalTrackingMode.SIMPLE_HABIT,
            presetKey = "custom",
            lastProgressDate = currentDateKey(),
        )
    }
}

fun WorkspaceTask.goalProgressPercent(): Int {
    val cfg = resolvedGoalConfig()
    return cfg.progressPercent(fallbackDone = isCompleted || status == TaskStatus.DONE)
}

fun WorkspaceTask.withUpdatedGoalConfig(newConfig: GoalConfig): WorkspaceTask {
    val done = newConfig.isGoalCompleted(
        fallbackDone = if (newConfig.mode == GoalTrackingMode.SIMPLE_HABIT) isCompleted else false,
    )
    return copy(
        goalConfigJson = GoalConfigCodec.encode(newConfig),
        isCompleted = done,
        status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
    )
}

fun lastNDaysKeys(days: Int, todayCal: Calendar = Calendar.getInstance()): List<String> {
    val out = mutableListOf<String>()
    val cal = todayCal.clone() as Calendar
    for (i in days - 1 downTo 0) {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -i)
        out.add(
            String.format(
                Locale.US,
                "%04d-%02d-%02d",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH),
            ),
        )
    }
    return out
}

object GoalConfigCodec {
    fun encode(config: GoalConfig): String {
        val urges = config.urgeHistory.take(40).map { entry ->
            linkedMapOf<String, Any?>(
                "ts" to entry.timestampMillis,
                "trigger" to entry.trigger,
                "intensity" to entry.intensity,
                "resisted" to entry.resisted,
                "note" to entry.note,
            )
        }
        val historyEntries = config.historyMap.entries
            .sortedByDescending { it.key }
            .take(60)
            .associate { it.key to it.value }

        val map = linkedMapOf<String, Any?>(
            "mode" to config.mode.name,
            "presetKey" to config.presetKey,
            "checklistItems" to config.checklistItems,
            "checkedItems" to config.checkedItems,
            "checklistItemTimes" to config.checklistItemTimes,
            "targetValue" to config.targetValue,
            "currentValue" to config.currentValue,
            "unit" to config.unit,
            "stepValue" to config.stepValue,
            "targetDistanceKm" to config.targetDistanceKm,
            "loggedDistanceKm" to config.loggedDistanceKm,
            "targetDurationMin" to config.targetDurationMin,
            "loggedDurationMin" to config.loggedDurationMin,
            "quitStartMillis" to config.quitStartMillis,
            "costPerDay" to config.costPerDay,
            "unitsPerDay" to config.unitsPerDay,
            "unitLabel" to config.unitLabel,
            "currencySymbol" to config.currencySymbol,
            "cleanCheckedToday" to config.cleanCheckedToday,
            "slipCount" to config.slipCount,
            "urgeHistory" to urges,
            "customLabel" to config.customLabel,
            "customLabelTitle" to config.customLabelTitle,
            "focusMinutesTarget" to config.focusMinutesTarget,
            "audioPlaylist" to config.audioPlaylist.map { track ->
                linkedMapOf<String, Any?>(
                    "uri" to track.uri,
                    "title" to track.title,
                )
            },
            "currentTrackIndex" to config.currentTrackIndex,
            "streakDays" to config.streakDays,
            "bestStreakDays" to config.bestStreakDays,
            "lastProgressDate" to config.lastProgressDate,
            "historyMap" to historyEntries,
        )
        return LauncherBackupManager.encodeAnyMapJson(map)
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(raw: String?): GoalConfig? {
        if (raw.isNullOrBlank() || raw.trim() == "{}") return null
        val map = LauncherBackupManager.decodeAnyMapJson(raw)
        if (map.isEmpty()) return null
        val modeRaw = map["mode"] as? String ?: return null
        val mode = GoalTrackingMode.entries.find { it.name == modeRaw } ?: GoalTrackingMode.SIMPLE_HABIT
        val urges = (map["urgeHistory"] as? List<*>)?.mapNotNull { elem ->
            val obj = elem as? Map<String, Any?> ?: return@mapNotNull null
            GoalUrgeEntry(
                timestampMillis = (obj["ts"] as? Number)?.toLong() ?: 0L,
                trigger = (obj["trigger"] as? String).orEmpty().ifBlank { "Stress" },
                intensity = ((obj["intensity"] as? Number)?.toInt() ?: 3).coerceIn(1, 5),
                resisted = (obj["resisted"] as? Boolean) ?: true,
                note = (obj["note"] as? String).orEmpty(),
            )
        }?.sortedByDescending { it.timestampMillis }.orEmpty()

        val history = linkedMapOf<String, Int>()
        (map["historyMap"] as? Map<*, *>)?.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val pct = (v as? Number)?.toInt()?.coerceIn(0, 100) ?: return@forEach
            history[key] = pct
        }

        val itemTimes = linkedMapOf<String, String>()
        (map["checklistItemTimes"] as? Map<*, *>)?.forEach { (k, v) ->
            val key = (k as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val timeStr = (v as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            if (parseTimeToMinutes(timeStr) != null) {
                itemTimes[key] = timeStr
            }
        }

        return GoalConfig(
            mode = mode,
            presetKey = (map["presetKey"] as? String).orEmpty().ifBlank { "custom" },
            checklistItems = (map["checklistItems"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty(),
            checkedItems = (map["checkedItems"] as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty(),
            checklistItemTimes = itemTimes,
            targetValue = (map["targetValue"] as? Number)?.toFloat() ?: 0f,
            currentValue = (map["currentValue"] as? Number)?.toFloat() ?: 0f,
            unit = (map["unit"] as? String).orEmpty(),
            stepValue = ((map["stepValue"] as? Number)?.toFloat() ?: 1f).coerceAtLeast(0.1f),
            targetDistanceKm = (map["targetDistanceKm"] as? Number)?.toFloat() ?: 0f,
            loggedDistanceKm = (map["loggedDistanceKm"] as? Number)?.toFloat() ?: 0f,
            targetDurationMin = (map["targetDurationMin"] as? Number)?.toInt() ?: 0,
            loggedDurationMin = (map["loggedDurationMin"] as? Number)?.toInt() ?: 0,
            quitStartMillis = (map["quitStartMillis"] as? Number)?.toLong() ?: 0L,
            costPerDay = (map["costPerDay"] as? Number)?.toFloat() ?: 0f,
            unitsPerDay = (map["unitsPerDay"] as? Number)?.toInt() ?: 0,
            unitLabel = (map["unitLabel"] as? String).orEmpty().ifBlank { "cigarettes" },
            currencySymbol = (map["currencySymbol"] as? String).orEmpty().ifBlank { "$" },
            cleanCheckedToday = (map["cleanCheckedToday"] as? Boolean) ?: false,
            slipCount = (map["slipCount"] as? Number)?.toInt() ?: 0,
            urgeHistory = urges,
            customLabel = (map["customLabel"] as? String).orEmpty(),
            customLabelTitle = (map["customLabelTitle"] as? String).orEmpty().ifBlank { "Book / Focus" },
            focusMinutesTarget = (map["focusMinutesTarget"] as? Number)?.toInt() ?: 0,
            audioPlaylist = (map["audioPlaylist"] as? List<*>)?.mapNotNull { elem ->
                val obj = elem as? Map<*, *> ?: return@mapNotNull null
                val uri = (obj["uri"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val title = (obj["title"] as? String)?.takeIf { it.isNotBlank() } ?: "Audio Track"
                GoalAudioTrack(uri = uri, title = title)
            }.orEmpty(),
            currentTrackIndex = ((map["currentTrackIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            streakDays = (map["streakDays"] as? Number)?.toInt() ?: 0,
            bestStreakDays = (map["bestStreakDays"] as? Number)?.toInt() ?: 0,
            lastProgressDate = (map["lastProgressDate"] as? String).orEmpty(),
            historyMap = history,
        )
    }
}

fun defaultNamazNames(): List<String> = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

fun defaultNamazSchedule(): Map<String, String> = linkedMapOf(
    "Fajr" to "05:15",
    "Dhuhr" to "12:30",
    "Asr" to "15:45",
    "Maghrib" to "18:10",
    "Isha" to "19:30",
)

fun parseTimeToMinutes(hhmm: String): Int? {
    val parts = hhmm.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun formatTimeHHmm(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

fun formatScheduledTime(hhmm: String, use24Hour: Boolean, compact: Boolean = false): String {
    val totalMin = parseTimeToMinutes(hhmm) ?: return hhmm
    val hour = totalMin / 60
    val minute = totalMin % 60
    if (use24Hour) {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }
    val h12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (compact) {
        if (hour < 12) "a" else "p"
    } else {
        if (hour < 12) " AM" else " PM"
    }
    return String.format(Locale.US, "%d:%02d%s", h12, minute, suffix)
}

fun isNamazUnlocked(scheduledHHmm: String, currentHour: Int, currentMinute: Int): Boolean {
    val targetMin = parseTimeToMinutes(scheduledHHmm) ?: return true
    val nowMin = currentHour.coerceIn(0, 23) * 60 + currentMinute.coerceIn(0, 59)
    return nowMin >= targetMin
}

fun isNamazPassed(
    scheduledHHmm: String,
    nextPrayerHHmm: String?,
    currentHour: Int,
    currentMinute: Int,
): Boolean {
    val nextMin = nextPrayerHHmm?.let(::parseTimeToMinutes) ?: return false
    val startMin = parseTimeToMinutes(scheduledHHmm) ?: return false
    if (nextMin <= startMin) return false
    val nowMin = currentHour.coerceIn(0, 23) * 60 + currentMinute.coerceIn(0, 59)
    return nowMin >= nextMin
}

fun WorkspaceTask.isNamazGoal(): Boolean {
    if (category != TaskCategory.GOALS) return false
    val cfg = resolvedGoalConfig()
    if (cfg.presetKey == "namaz_5") return true
    return cfg.mode == GoalTrackingMode.CHECKLIST &&
        cfg.checklistItems.any { it.equals("Fajr", ignoreCase = true) } &&
        cfg.checklistItems.any { it.equals("Isha", ignoreCase = true) }
}

fun defaultNamazGoalTask(monthKey: String = currentMonthKey(), id: Int = 8): WorkspaceTask = WorkspaceTask(
    id = id,
    title = "5 Daily Namaz",
    category = TaskCategory.GOALS,
    status = TaskStatus.PENDING,
    dueLabel = "Today",
    remark = "Fajr, Dhuhr, Asr, Maghrib & Isha",
    recurrence = TaskRecurrence.DAILY,
    goalType = GoalType.ADD_HABIT,
    goalConfigJson = GoalConfigCodec.encode(
        GoalConfig(
            mode = GoalTrackingMode.CHECKLIST,
            presetKey = "namaz_5",
            checklistItems = defaultNamazNames(),
            checklistItemTimes = defaultNamazSchedule(),
            lastProgressDate = currentDateKey(),
        ),
    ),
    monthKey = monthKey,
)
