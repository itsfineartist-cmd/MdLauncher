package com.example.data.backup

import com.example.data.local.LauncherPrefsSnapshot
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
import com.example.ui.home.TaskCategory
import com.example.ui.home.WidgetPanelSection
import com.example.ui.home.defaultWidgetPanelSections
import com.example.ui.home.TaskRecurrence
import com.example.ui.home.TaskRemarkEntry
import com.example.ui.home.TaskStatus
import com.example.ui.home.TasbeehMemoryEntry
import com.example.ui.home.TextToneOption
import com.example.ui.home.ThemePreset
import com.example.ui.home.WorkspaceTask
import com.example.ui.home.currentMonthKey
import com.example.ui.home.defaultAreaOptions
import com.example.ui.home.defaultBossOptions
import com.example.ui.home.defaultEnabledHomeWidgets
import com.example.ui.home.defaultExpenseCategories
import com.example.ui.home.defaultFavoriteAppKeys
import com.example.ui.home.defaultQuickAppKeys
import com.example.ui.home.findTasbeehIdByArabic

data class LauncherBackupPayload(
    val version: Int = CURRENT_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val tasks: List<WorkspaceTask>,
    val prefs: LauncherPrefsSnapshot,
    val expenses: List<ExpenseEntry> = emptyList(),
) {
    companion object {
        const val FORMAT_TAG = "MD_PRODUCTIVITY_LAUNCHER_BACKUP"
        const val CURRENT_VERSION = 2
    }
}

object LauncherBackupManager {

    fun encodeToJson(
        tasks: List<WorkspaceTask>,
        prefs: LauncherPrefsSnapshot,
        exportedAtMillis: Long = System.currentTimeMillis(),
        expenses: List<ExpenseEntry> = emptyList(),
    ): String {
        val prefsMap = linkedMapOf<String, Any?>(
            "favoriteAppKeys" to prefs.favoriteAppKeys,
            "quickAppKeys" to prefs.quickAppKeys,
            "recentlyUsedKeys" to prefs.recentlyUsedKeys,
            "zikrId" to prefs.zikrId,
            "zikrArabic" to prefs.zikrArabic,
            "zikrCount" to prefs.zikrCount,
            "zikrTarget" to prefs.zikrTarget,
            "zikrLifetimeCount" to prefs.zikrLifetimeCount,
            "tasbeehMemories" to tasbeehMemoriesToMaps(prefs.tasbeehMemories),
            "dayStartHour" to prefs.dayStartHour,
            "dayStartMinute" to prefs.dayStartMinute,
            "dayLengthHours" to prefs.dayLengthHours,
            "workStartHour" to prefs.workStartHour,
            "workLengthHours" to prefs.workLengthHours,
            "lastNamazSyncKey" to prefs.lastNamazSyncKey,
            "use24HourClock" to prefs.use24HourClock,
            "hapticFeedbackEnabled" to prefs.hapticFeedbackEnabled,
            "weatherCity" to prefs.weatherCity,
            "weatherLat" to prefs.weatherLat,
            "weatherLon" to prefs.weatherLon,
            "compassTargetMode" to prefs.compassTargetMode.name,
            "swipeUpAction" to prefs.swipeUpAction.name,
            "swipeDownAction" to prefs.swipeDownAction.name,
            "swipeLeftAction" to prefs.swipeLeftAction.name,
            "bossOptions" to prefs.bossOptions,
            "areaOptions" to prefs.areaOptions,
            "expenseCategories" to prefs.expenseCategories,
            "workDeletePasswordHash" to prefs.workDeletePasswordHash,
            "workReviewEnabled" to prefs.workReviewEnabled,
            "workReviewHour" to prefs.workReviewHour,
            "workReviewMinute" to prefs.workReviewMinute,
            "personalReviewEnabled" to prefs.personalReviewEnabled,
            "personalReviewHour" to prefs.personalReviewHour,
            "personalReviewMinute" to prefs.personalReviewMinute,
            "goalsReviewEnabled" to prefs.goalsReviewEnabled,
            "goalsReviewHour" to prefs.goalsReviewHour,
            "goalsReviewMinute" to prefs.goalsReviewMinute,
            "reviewAlarmSoundEnabled" to prefs.reviewAlarmSoundEnabled,
            "lastWorkReviewedDate" to prefs.lastWorkReviewedDate,
            "lastPersonalReviewedDate" to prefs.lastPersonalReviewedDate,
            "lastGoalsReviewedDate" to prefs.lastGoalsReviewedDate,
            "themePreset" to prefs.themePreset.name,
            "accentColorHex" to prefs.accentColorHex,
            "backgroundTone" to prefs.backgroundTone.name,
            "textTone" to prefs.textTone.name,
            "borderContrast" to prefs.borderContrast.name,
            "fontOption" to prefs.fontOption.name,
            "fontScale" to prefs.fontScale.name,
            "cornerRadiusDp" to prefs.cornerRadiusDp,
            "enabledHomeWidgets" to prefs.enabledHomeWidgets.map { it.name },
            "quickDialContacts" to prefs.quickDialContacts.map { c ->
                linkedMapOf<String, Any?>(
                    "id" to c.id,
                    "name" to c.name,
                    "phone" to c.phone,
                    "label" to c.label,
                )
            },
            "quickLinks" to prefs.quickLinks.map { l ->
                linkedMapOf<String, Any?>(
                    "id" to l.id,
                    "title" to l.title,
                    "url" to l.url,
                )
            },
            "widgetPanelNote" to prefs.widgetPanelNote,
            "enabledWidgetPanelSections" to prefs.enabledWidgetPanelSections.map { it.name },
        )
        val taskMaps = tasks.map { task ->
            linkedMapOf<String, Any?>(
                "id" to task.id,
                "title" to task.title,
                "category" to task.category.name,
                "status" to task.status.name,
                "dueLabel" to task.dueLabel,
                "isCompleted" to task.isCompleted,
                "bossName" to task.bossName,
                "areaName" to task.areaName,
                "remark" to task.remark,
                "remarkHistory" to remarkHistoryToMaps(task.remarkHistory),
                "recurrence" to task.recurrence.name,
                "recurrenceDayOfWeek" to task.recurrenceDayOfWeek,
                "goalType" to task.goalType?.name,
                "goalConfigJson" to task.goalConfigJson,
                "monthKey" to task.monthKey,
                "dueDateMillis" to task.dueDateMillis,
                "isStarred" to task.isStarred,
            )
        }
        val expenseMaps = expenses.map { expense ->
            linkedMapOf<String, Any?>(
                "id" to expense.id,
                "title" to expense.title,
                "amount" to expense.amount,
                "category" to expense.category,
                "dateMillis" to expense.dateMillis,
                "monthKey" to expense.monthKey,
                "isImportant" to expense.isImportant,
            )
        }
        val root = linkedMapOf<String, Any?>(
            "format" to LauncherBackupPayload.FORMAT_TAG,
            "version" to LauncherBackupPayload.CURRENT_VERSION,
            "exportedAtMillis" to exportedAtMillis,
            "prefs" to prefsMap,
            "tasks" to taskMaps,
            "expenses" to expenseMaps,
        )
        return StringBuilder().apply { writeJsonValue(root, indent = 0) }.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeFromJson(rawJson: String): Result<LauncherBackupPayload> = runCatching {
        val root = MiniJsonParser(rawJson).parseValue() as? Map<String, Any?>
            ?: error("Not a valid MD Productivity Launcher backup file")
        val format = root["format"] as? String ?: ""
        require(format == LauncherBackupPayload.FORMAT_TAG) {
            "Not a valid MD Productivity Launcher backup file"
        }
        val version = (root["version"] as? Number)?.toInt() ?: 1
        val exportedAt = (root["exportedAtMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

        val prefsMap = root["prefs"] as? Map<String, Any?> ?: emptyMap()
        val favKeys = prefsMap.strList("favoriteAppKeys").ifEmpty { defaultFavoriteAppKeys() }
        val quickKeys = if (prefsMap.containsKey("quickAppKeys")) {
            prefsMap.strList("quickAppKeys")
        } else {
            defaultQuickAppKeys()
        }
        val recentKeys = prefsMap.strList("recentlyUsedKeys")
        val bossList = prefsMap.strList("bossOptions").ifEmpty { defaultBossOptions() }
        val areaList = prefsMap.strList("areaOptions").ifEmpty { defaultAreaOptions() }
        val expenseCatList = prefsMap.strList("expenseCategories").ifEmpty { defaultExpenseCategories() }
        val widgetList = if (prefsMap.containsKey("enabledHomeWidgets")) {
            prefsMap.strList("enabledHomeWidgets").mapNotNull { token ->
                HomeWidgetType.entries.find { it.name == token }
            }
        } else {
            defaultEnabledHomeWidgets()
        }

        val zikrArabicVal = prefsMap.str("zikrArabic", "سُبْحَانَ اللَّهِ")
            .ifBlank { "سُبْحَانَ اللَّهِ" }
        val zikrCountVal = prefsMap.intVal("zikrCount", 0).coerceAtLeast(0)
        val zikrTargetVal = prefsMap.intVal("zikrTarget", 33).coerceIn(1, 10000)
        val zikrLifetimeVal = prefsMap.intVal("zikrLifetimeCount", 0).coerceAtLeast(0)
        val decodedMemories = parseTasbeehMemoriesList(prefsMap["tasbeehMemories"] as? List<*>)
        val resolvedZikrId = prefsMap.str("zikrId", "")
            .ifBlank { findTasbeehIdByArabic(zikrArabicVal, decodedMemories) }
        val mergedMemories = if (decodedMemories.isEmpty() && (zikrCountVal > 0 || zikrLifetimeVal > 0)) {
            mapOf(
                resolvedZikrId to TasbeehMemoryEntry(
                    id = resolvedZikrId,
                    arabic = zikrArabicVal,
                    currentCount = zikrCountVal,
                    target = zikrTargetVal,
                    allTimeCount = zikrLifetimeVal.coerceAtLeast(zikrCountVal),
                ),
            )
        } else {
            decodedMemories
        }

        val prefs = LauncherPrefsSnapshot(
            favoriteAppKeys = favKeys,
            quickAppKeys = quickKeys,
            recentlyUsedKeys = recentKeys,
            zikrId = resolvedZikrId,
            zikrArabic = zikrArabicVal,
            zikrCount = zikrCountVal,
            zikrTarget = zikrTargetVal,
            zikrLifetimeCount = zikrLifetimeVal,
            tasbeehMemories = mergedMemories,
            dayStartHour = prefsMap.intVal("dayStartHour", 6).coerceIn(0, 23),
            dayStartMinute = prefsMap.intVal("dayStartMinute", 0).coerceIn(0, 59),
            dayLengthHours = prefsMap.intVal("dayLengthHours", 16).coerceIn(6, 24),
            workStartHour = prefsMap.intVal("workStartHour", 10).coerceIn(0, 23),
            workLengthHours = prefsMap.intVal("workLengthHours", 9).coerceIn(1, 16),
            lastNamazSyncKey = prefsMap.str("lastNamazSyncKey", ""),
            use24HourClock = prefsMap.boolVal("use24HourClock", false),
            hapticFeedbackEnabled = prefsMap.boolVal("hapticFeedbackEnabled", true),
            weatherCity = prefsMap.str("weatherCity", "Makkah").ifBlank { "Makkah" },
            weatherLat = prefsMap.doubleVal("weatherLat", 21.4225),
            weatherLon = prefsMap.doubleVal("weatherLon", 39.8262),
            compassTargetMode = enumOrDefault(prefsMap.str("compassTargetMode"), CompassTargetMode.WEST),
            swipeUpAction = enumOrDefault(prefsMap.str("swipeUpAction"), HomeGestureAction.APP_DRAWER),
            swipeDownAction = enumOrDefault(prefsMap.str("swipeDownAction"), HomeGestureAction.NOTIFICATION_PANEL),
            swipeLeftAction = enumOrDefault(prefsMap.str("swipeLeftAction"), HomeGestureAction.PHONE_APP),
            bossOptions = bossList,
            areaOptions = areaList,
            expenseCategories = expenseCatList,
            workDeletePasswordHash = prefsMap.str("workDeletePasswordHash", ""),
            workReviewEnabled = prefsMap.boolVal("workReviewEnabled", true),
            workReviewHour = prefsMap.intVal("workReviewHour", 10).coerceIn(0, 23),
            workReviewMinute = prefsMap.intVal("workReviewMinute", 0).coerceIn(0, 59),
            personalReviewEnabled = prefsMap.boolVal("personalReviewEnabled", true),
            personalReviewHour = prefsMap.intVal("personalReviewHour", 20).coerceIn(0, 23),
            personalReviewMinute = prefsMap.intVal("personalReviewMinute", 0).coerceIn(0, 59),
            goalsReviewEnabled = prefsMap.boolVal("goalsReviewEnabled", true),
            goalsReviewHour = prefsMap.intVal("goalsReviewHour", 21).coerceIn(0, 23),
            goalsReviewMinute = prefsMap.intVal("goalsReviewMinute", 0).coerceIn(0, 59),
            reviewAlarmSoundEnabled = prefsMap.boolVal("reviewAlarmSoundEnabled", true),
            lastWorkReviewedDate = prefsMap.str("lastWorkReviewedDate", ""),
            lastPersonalReviewedDate = prefsMap.str("lastPersonalReviewedDate", ""),
            lastGoalsReviewedDate = prefsMap.str("lastGoalsReviewedDate", ""),
            themePreset = enumOrDefault(prefsMap.str("themePreset"), ThemePreset.NEON_LIME),
            accentColorHex = prefsMap.longValOrNull("accentColorHex") ?: ThemePreset.NEON_LIME.accentHex,
            backgroundTone = enumOrDefault(prefsMap.str("backgroundTone"), BackgroundTone.SLATE_DARK),
            textTone = enumOrDefault(prefsMap.str("textTone"), TextToneOption.PURE_WHITE),
            borderContrast = enumOrDefault(prefsMap.str("borderContrast"), BorderContrastOption.DEFAULT),
            fontOption = enumOrDefault(prefsMap.str("fontOption"), LauncherFontOption.INTER),
            fontScale = enumOrDefault(prefsMap.str("fontScale"), LauncherFontScale.NORMAL),
            cornerRadiusDp = prefsMap.intVal("cornerRadiusDp", 16).coerceIn(0, 28),
            enabledHomeWidgets = widgetList,
            quickDialContacts = (prefsMap["quickDialContacts"] as? List<*>).orEmpty().mapIndexedNotNull { idx, raw ->
                val map = raw as? Map<String, Any?> ?: return@mapIndexedNotNull null
                val name = map.str("name", "").trim()
                val phone = map.str("phone", "").trim()
                if (name.isEmpty() || phone.isEmpty()) return@mapIndexedNotNull null
                QuickDialContact(
                    id = map.intVal("id", idx + 1),
                    name = name,
                    phone = phone,
                    label = map.str("label", "").trim(),
                )
            },
            quickLinks = (prefsMap["quickLinks"] as? List<*>).orEmpty().mapIndexedNotNull { idx, raw ->
                val map = raw as? Map<String, Any?> ?: return@mapIndexedNotNull null
                val title = map.str("title", "").trim()
                val url = map.str("url", "").trim()
                if (title.isEmpty() || url.isEmpty()) return@mapIndexedNotNull null
                QuickLinkItem(
                    id = map.intVal("id", idx + 1),
                    title = title,
                    url = url,
                )
            },
            widgetPanelNote = prefsMap.str("widgetPanelNote", ""),
            enabledWidgetPanelSections = (prefsMap["enabledWidgetPanelSections"] as? List<*>)?.mapNotNull { token ->
                val name = token?.toString()
                WidgetPanelSection.entries.find { it.name == name }
            } ?: defaultWidgetPanelSections(),
        )

        val tasksRaw = root["tasks"] as? List<*> ?: emptyList<Any?>()
        val tasks = tasksRaw.mapIndexedNotNull { idx, entry ->
            val item = entry as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val title = item.str("title", "").trim()
            if (title.isEmpty()) return@mapIndexedNotNull null
            val category = enumOrDefault(item.str("category"), TaskCategory.WORK)
            val status = enumOrDefault(item.str("status"), TaskStatus.PENDING)
            val done = item.boolVal("isCompleted", status == TaskStatus.DONE) || status == TaskStatus.DONE
            val recurrence = enumOrDefault(item.str("recurrence"), TaskRecurrence.ONCE)
            val dow = (item["recurrenceDayOfWeek"] as? Number)?.toInt()
            val gTypeRaw = item.str("goalType", "")
            val gType = if (gTypeRaw.isBlank()) null else GoalType.entries.find { it.name == gTypeRaw }
            val dueMillis = (item["dueDateMillis"] as? Number)?.toLong()
            WorkspaceTask(
                id = item.intVal("id", idx + 1),
                title = title,
                category = category,
                status = if (done) TaskStatus.DONE else status,
                dueLabel = item.str("dueLabel", "Today").ifBlank { "Today" },
                isCompleted = done,
                bossName = item.str("bossName", ""),
                areaName = item.str("areaName", ""),
                remark = item.str("remark", ""),
                remarkHistory = parseRemarkHistoryList(item["remarkHistory"] as? List<*>),
                recurrence = recurrence,
                recurrenceDayOfWeek = dow,
                goalType = gType,
                goalConfigJson = item.str("goalConfigJson", ""),
                monthKey = item.str("monthKey", "").ifBlank { currentMonthKey() },
                dueDateMillis = dueMillis,
                isStarred = item.boolVal("isStarred", false),
            )
        }

        val expensesRaw = root["expenses"] as? List<*> ?: emptyList<Any?>()
        val expenses = expensesRaw.mapIndexedNotNull { idx, entry ->
            val item = entry as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val title = item.str("title", "").trim()
            if (title.isEmpty()) return@mapIndexedNotNull null
            val amount = item.doubleVal("amount", 0.0).coerceAtLeast(0.0)
            val category = item.str("category", "Other").ifBlank { "Other" }
            val dateMillis = item.longValOrNull("dateMillis") ?: System.currentTimeMillis()
            val monthKey = item.str("monthKey", "").ifBlank { currentMonthKey() }
            ExpenseEntry(
                id = item.intVal("id", idx + 1),
                title = title,
                amount = amount,
                category = category,
                dateMillis = dateMillis,
                monthKey = monthKey,
                isImportant = item.boolVal("isImportant", true),
            )
        }

        LauncherBackupPayload(
            version = version,
            exportedAtMillis = exportedAt,
            tasks = tasks,
            prefs = prefs,
            expenses = expenses,
        )
    }

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.intVal(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.longValOrNull(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<String, Any?>.doubleVal(key: String, default: Double): Double =
        (this[key] as? Number)?.toDouble() ?: default

    private fun Map<String, Any?>.boolVal(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private fun Map<String, Any?>.strList(key: String): List<String> {
        val raw = this[key] as? List<*> ?: return emptyList()
        return raw.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, fallback: E): E {
        return enumValues<E>().find { it.name == raw } ?: fallback
    }

    fun encodeTasbeehMemoriesJson(memories: Map<String, TasbeehMemoryEntry>): String {
        if (memories.isEmpty()) return "[]"
        return StringBuilder().apply {
            writeJsonValue(tasbeehMemoriesToMaps(memories), indent = 0)
        }.toString()
    }

    fun decodeTasbeehMemoriesJson(raw: String?): Map<String, TasbeehMemoryEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val parsed = MiniJsonParser(raw).parseValue() as? List<*>
            parseTasbeehMemoriesList(parsed)
        }.getOrDefault(emptyMap())
    }

    fun encodeRemarkHistoryJson(entries: List<TaskRemarkEntry>): String {
        if (entries.isEmpty()) return "[]"
        return StringBuilder().apply {
            writeJsonValue(remarkHistoryToMaps(entries), indent = 0)
        }.toString()
    }

    fun decodeRemarkHistoryJson(raw: String?): List<TaskRemarkEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val parsed = MiniJsonParser(raw).parseValue() as? List<*>
            parseRemarkHistoryList(parsed)
        }.getOrDefault(emptyList())
    }

    fun encodeAnyMapJson(map: Map<String, Any?>): String {
        if (map.isEmpty()) return "{}"
        return StringBuilder().apply {
            writeJsonValue(map, indent = 0)
        }.toString()
    }

    @Suppress("UNCHECKED_CAST")
    fun decodeAnyMapJson(raw: String?): Map<String, Any?> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            (MiniJsonParser(raw).parseValue() as? Map<String, Any?>).orEmpty()
        }.getOrDefault(emptyMap())
    }

    private fun remarkHistoryToMaps(
        entries: List<TaskRemarkEntry>,
    ): List<Map<String, Any?>> = entries.map { entry ->
        linkedMapOf<String, Any?>(
            "text" to entry.text,
            "timestampMillis" to entry.timestampMillis,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseRemarkHistoryList(rawList: List<*>?): List<TaskRemarkEntry> {
        if (rawList == null) return emptyList()
        return rawList.mapNotNull { item ->
            val map = item as? Map<String, Any?> ?: return@mapNotNull null
            val text = map.str("text", "").trim()
            if (text.isEmpty()) return@mapNotNull null
            val ts = map.longValOrNull("timestampMillis") ?: 0L
            TaskRemarkEntry(text = text, timestampMillis = ts)
        }.sortedByDescending { it.timestampMillis }
    }

    private fun tasbeehMemoriesToMaps(
        memories: Map<String, TasbeehMemoryEntry>,
    ): List<Map<String, Any?>> = memories.values.map { entry ->
        linkedMapOf<String, Any?>(
            "id" to entry.id,
            "arabic" to entry.arabic,
            "transliteration" to entry.transliteration,
            "meaning" to entry.meaning,
            "currentCount" to entry.currentCount,
            "target" to entry.target,
            "allTimeCount" to entry.allTimeCount,
            "isCustom" to entry.isCustom,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseTasbeehMemoriesList(rawList: List<*>?): Map<String, TasbeehMemoryEntry> {
        if (rawList == null) return emptyMap()
        val out = linkedMapOf<String, TasbeehMemoryEntry>()
        for (item in rawList) {
            val map = item as? Map<String, Any?> ?: continue
            val arabic = map.str("arabic", "").trim()
            if (arabic.isEmpty()) continue
            val id = map.str("id", "").ifBlank { findTasbeehIdByArabic(arabic) }
            val currentCount = map.intVal("currentCount", 0).coerceAtLeast(0)
            val target = map.intVal("target", 33).coerceIn(1, 10000)
            val allTime = map.intVal("allTimeCount", 0).coerceAtLeast(0)
            out[id] = TasbeehMemoryEntry(
                id = id,
                arabic = arabic,
                transliteration = map.str("transliteration", ""),
                meaning = map.str("meaning", ""),
                currentCount = currentCount,
                target = target,
                allTimeCount = allTime,
                isCustom = map.boolVal("isCustom", false),
            )
        }
        return out
    }

    private fun StringBuilder.writeJsonValue(value: Any?, indent: Int) {
        when (value) {
            null -> append("null")
            is Boolean -> append(value)
            is Number -> append(value.toString())
            is String -> writeQuotedString(value)
            is Map<*, *> -> {
                if (value.isEmpty()) {
                    append("{}")
                    return
                }
                append("{\n")
                val entries = value.entries.toList()
                entries.forEachIndexed { idx, (k, v) ->
                    appendIndent(indent + 2)
                    writeQuotedString(k.toString())
                    append(": ")
                    writeJsonValue(v, indent + 2)
                    if (idx < entries.lastIndex) append(',')
                    append('\n')
                }
                appendIndent(indent)
                append('}')
            }
            is Iterable<*> -> {
                val items = value.toList()
                if (items.isEmpty()) {
                    append("[]")
                    return
                }
                append("[\n")
                items.forEachIndexed { idx, elem ->
                    appendIndent(indent + 2)
                    writeJsonValue(elem, indent + 2)
                    if (idx < items.lastIndex) append(',')
                    append('\n')
                }
                appendIndent(indent)
                append(']')
            }
            else -> writeQuotedString(value.toString())
        }
    }

    private fun StringBuilder.appendIndent(count: Int) {
        repeat(count) { append(' ') }
    }

    private fun StringBuilder.writeQuotedString(s: String) {
        append('"')
        for (ch in s) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append(String.format("\\u%04x", ch.code))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }
}

private class MiniJsonParser(private val src: String) {
    private var pos = 0

    fun parseValue(): Any? {
        skipWhitespace()
        require(pos < src.length) { "Unexpected end of JSON" }
        return when (val ch = src[pos]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> error("Unexpected token '$ch' at $pos")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // '{'
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (true) {
            skipWhitespace()
            require(pos < src.length && src[pos] == '"') { "Expected string key at $pos" }
            val key = parseString()
            skipWhitespace()
            require(pos < src.length && src[pos] == ':') { "Expected ':' at $pos" }
            pos++
            map[key] = parseValue()
            skipWhitespace()
            if (pos >= src.length) error("Unterminated object")
            when (src[pos]) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return map
                }
                else -> error("Expected ',' or '}' at $pos")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        pos++ // '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (true) {
            list.add(parseValue())
            skipWhitespace()
            if (pos >= src.length) error("Unterminated array")
            when (src[pos]) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return list
                }
                else -> error("Expected ',' or ']' at $pos")
            }
        }
    }

    private fun parseString(): String {
        pos++ // '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    require(pos < src.length) { "Unterminated escape sequence" }
                    when (val esc = src[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            require(pos + 4 <= src.length) { "Invalid unicode escape" }
                            val hex = src.substring(pos, pos + 4)
                            sb.append(hex.toInt(16).toChar())
                            pos += 4
                        }
                        else -> error("Invalid escape '\\$esc'")
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        var isFloat = false
        if (pos < src.length && src[pos] == '.') {
            isFloat = true
            pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            isFloat = true
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        val token = src.substring(start, pos)
        return if (isFloat) token.toDouble() else token.toLong()
    }

    private fun parseLiteral(expected: String, result: Any?): Any? {
        require(src.startsWith(expected, pos)) { "Invalid literal at $pos" }
        pos += expected.length
        return result
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }
}
