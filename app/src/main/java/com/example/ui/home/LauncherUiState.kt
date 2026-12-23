package com.example.ui.home

import androidx.compose.runtime.Immutable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TaskCategory(val label: String) {
    WORK("Work"),
    PERSONAL("Personal"),
    GOALS("Goals"),
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    WAITING("Waiting"),
    DONE("Done"),
}

enum class WorkspaceFilter(val label: String) {
    WORK("Work"),
    PERSONAL("Personal"),
    GOALS("Goals"),
    LIST("List"),
    EXPENSE("Expense"),
}

@Immutable
data class ExpenseEntry(
    val id: Int,
    val title: String,
    val amount: Double,
    val category: String,
    val dateMillis: Long,
    val monthKey: String,
    val isImportant: Boolean = true,
)

enum class ExpenseSortOption(val label: String) {
    DATE_NEWEST("Date (New)"),
    DATE_OLDEST("Date (Old)"),
    AMOUNT_HIGH("Amount \u2193"),
    AMOUNT_LOW("Amount \u2191"),
    TITLE_AZ("A\u2013Z"),
}

enum class ExpenseImportanceFilter(val label: String) {
    ALL("All"),
    IMPORTANT("Important"),
    NOT_IMPORTANT("Optional"),
}

fun defaultExpenseCategories(): List<String> = listOf(
    "Fuel",
    "Food",
    "Medical",
    "Grocery",
    "Dairy",
    "Vegetables",
    "Clothes",
    "Bills & Utilities",
    "Transport",
    "Rent",
    "Education",
    "Household",
    "Shopping",
    "Recharge",
    "Charity",
    "Other",
)

@Immutable
data class QuickListItem(
    val id: Int,
    val text: String,
    val isCompleted: Boolean = false,
)

enum class PasswordUpdateResult {
    SUCCESS,
    EMPTY_PASSWORD,
    WRONG_CURRENT_PASSWORD,
}

sealed class OldDataCleanupResult {
    data class Success(
        val deletedCount: Int,
        val clearedHistoryCount: Int,
        val keptRecurringCount: Int,
    ) : OldDataCleanupResult()

    data object WrongPassword : OldDataCleanupResult()
    data object EmptyPassword : OldDataCleanupResult()
}

data class OldDataCleanupPlan(
    val deleteIds: List<Int>,
    val scrubMasterTasks: List<WorkspaceTask>,
    val keptMasterCount: Int,
)

/**
 * Plans cleanup of older-month Work & Personal tasks strictly before [currentMonthKey] (yyyy-MM).
 * - Never touches current/future months or Goals.
 * - Deletes all older one-time tasks and duplicate older recurring rows.
 * - If a recurring task has no copy in the current month yet, preserves one clean master row
 *   (remark and remarkHistory cleared) so monthly/weekly/daily recurrence continues automatically.
 */
fun planOldDataCleanup(
    tasks: List<WorkspaceTask>,
    currentMonthKey: String,
): OldDataCleanupPlan {
    val activeKeys = tasks
        .filter { it.category != TaskCategory.GOALS && it.monthKey >= currentMonthKey }
        .map { Triple(it.title.trim().lowercase(), it.category, it.recurrence) }
        .toSet()

    val olderWorkPersonal = tasks.filter {
        it.category != TaskCategory.GOALS && it.monthKey < currentMonthKey
    }

    val deleteIds = mutableListOf<Int>()
    val scrubMasterTasks = mutableListOf<WorkspaceTask>()
    var keptMasterCount = 0

    olderWorkPersonal
        .filter { it.recurrence == TaskRecurrence.ONCE }
        .forEach { deleteIds.add(it.id) }

    val olderRecurringGroups = olderWorkPersonal
        .filter { it.recurrence != TaskRecurrence.ONCE }
        .groupBy { Triple(it.title.trim().lowercase(), it.category, it.recurrence) }

    for ((key, group) in olderRecurringGroups) {
        if (key in activeKeys) {
            group.forEach { deleteIds.add(it.id) }
        } else {
            val master = group.maxWith(compareBy<WorkspaceTask> { it.monthKey }.thenBy { it.id })
            group.forEach { entry ->
                if (entry.id != master.id) {
                    deleteIds.add(entry.id)
                }
            }
            keptMasterCount += 1
            if (master.remark.isNotBlank() || master.remarkHistory.isNotEmpty()) {
                scrubMasterTasks.add(
                    master.copy(
                        remark = "",
                        remarkHistory = emptyList(),
                    ),
                )
            }
        }
    }

    return OldDataCleanupPlan(
        deleteIds = deleteIds,
        scrubMasterTasks = scrubMasterTasks,
        keptMasterCount = keptMasterCount,
    )
}

enum class DueFilter(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    THIS_WEEK("This Week"),
    ALL_DATES("All Dates"),
}

enum class TaskSortOption(val label: String) {
    NEWEST("Newest"),
    STATUS("Status"),
    TITLE_AZ("A\u2013Z"),
    DUE("Due"),
}

enum class TaskRecurrence(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
}

enum class GoalType(val label: String) {
    ADD_HABIT("Add Habit"),
    BREAK_HABIT("Break Habit"),
}

enum class CompassTargetMode(val label: String, val fixedDegrees: Float?) {
    WEST("West (Default)", 270f),
    NORTH("North", 0f),
    EAST("East", 90f),
    SOUTH("South", 180f),
    QIBLA("Qibla", null),
    LIVE_HEADING("Live Heading", null),
}

enum class HomeGestureAction(val label: String) {
    APP_DRAWER("App Drawer"),
    NOTIFICATION_PANEL("Notification Panel"),
    PHONE_APP("Phone App"),
    SEARCH_PANEL("Search Panel"),
    CAMERA("Camera"),
    MESSAGES("Messages"),
    MD_SETTINGS("MD Settings"),
    NONE("None"),
}

enum class WidgetPanelSection(val label: String) {
    QUICK_DIALER("Quick Dialer"),
    QUICK_LINKS("Quick Links"),
    QUICK_NOTE("Quick Note"),
    QUICK_APPS("Pinned Apps"),
    SYSTEM_ACTIONS("System Shortcuts"),
}

fun defaultWidgetPanelSections(): List<WidgetPanelSection> = listOf(
    WidgetPanelSection.QUICK_DIALER,
    WidgetPanelSection.QUICK_LINKS,
    WidgetPanelSection.QUICK_NOTE,
    WidgetPanelSection.QUICK_APPS,
    WidgetPanelSection.SYSTEM_ACTIONS,
)

data class QuickDialContact(
    val id: Int,
    val name: String,
    val phone: String,
    val label: String = "",
)

data class QuickLinkItem(
    val id: Int,
    val title: String,
    val url: String,
)

enum class DrawerFilter(val label: String) {
    ALL("All"),
    WORK("Work"),
    PERSONAL("Personal"),
    TOOLS("Tools"),
}

enum class ColorPaletteGroup(val label: String) {
    ALL("All"),
    MINIMAL("Minimal"),
    VIBRANT("Vibrant"),
    PREMIUM("Premium"),
}

enum class ThemePreset(
    val label: String,
    val accentHex: Long,
    val backgroundTone: BackgroundTone,
    val group: ColorPaletteGroup = ColorPaletteGroup.VIBRANT,
) {
    // Classic & Vibrant
    NEON_LIME("Neon Lime", 0xFF8BF601L, BackgroundTone.SLATE_DARK, ColorPaletteGroup.VIBRANT),
    CYBER_CYAN("Cyber Cyan", 0xFF00E5FFL, BackgroundTone.MIDNIGHT_BLUE, ColorPaletteGroup.VIBRANT),
    AMBER_GOLD("Amber Gold", 0xFFFFB300L, BackgroundTone.WARM_OBSIDIAN, ColorPaletteGroup.VIBRANT),
    EMERALD("Emerald", 0xFF10B981L, BackgroundTone.FOREST_DARK, ColorPaletteGroup.VIBRANT),
    CRIMSON("Crimson", 0xFFFF4D6DL, BackgroundTone.ROSE_DARK, ColorPaletteGroup.VIBRANT),
    VIOLET("Violet", 0xFFA855F7L, BackgroundTone.DUSK_VIOLET, ColorPaletteGroup.VIBRANT),
    SOLAR_CORAL("Solar Coral", 0xFFFF6B57L, BackgroundTone.WARM_OBSIDIAN, ColorPaletteGroup.VIBRANT),
    MAGENTA("Magenta", 0xFFFF3CACL, BackgroundTone.ROSE_DARK, ColorPaletteGroup.VIBRANT),
    TURBO_TEAL("Turbo Teal", 0xFF14F1C9L, BackgroundTone.FOREST_DARK, ColorPaletteGroup.VIBRANT),
    COBALT("Cobalt", 0xFF3B82F6L, BackgroundTone.MIDNIGHT_BLUE, ColorPaletteGroup.VIBRANT),
    SUNBURST("Sunburst", 0xFFFFD60AL, BackgroundTone.AMOLED_BLACK, ColorPaletteGroup.VIBRANT),
    AMOLED("AMOLED", 0xFF8BF601L, BackgroundTone.AMOLED_BLACK, ColorPaletteGroup.VIBRANT),

    // Minimal
    MONO_SLATE("Mono Slate", 0xFFCBD5E1L, BackgroundTone.GRAPHITE_MINIMAL, ColorPaletteGroup.MINIMAL),
    SAGE_CALM("Sage Calm", 0xFF8FA998L, BackgroundTone.STONE_DARK, ColorPaletteGroup.MINIMAL),
    WARM_SAND("Warm Sand", 0xFFD6C2A8L, BackgroundTone.ESPRESSO_DARK, ColorPaletteGroup.MINIMAL),
    NORD_MIST("Nord Mist", 0xFF88C0D0L, BackgroundTone.NORD_DARK, ColorPaletteGroup.MINIMAL),
    LIGHT("Light", 0xFF16A34AL, BackgroundTone.LIGHT_CLEAN, ColorPaletteGroup.MINIMAL),
    FROST_MINIMAL("Frost", 0xFF334155L, BackgroundTone.LIGHT_FROST, ColorPaletteGroup.MINIMAL),
    PAPER_INK("Paper Ink", 0xFF475569L, BackgroundTone.LIGHT_WARM, ColorPaletteGroup.MINIMAL),

    // Premium
    CHAMPAGNE("Champagne", 0xFFD4AF6AL, BackgroundTone.OBSIDIAN_LUX, ColorPaletteGroup.PREMIUM),
    ROSE_BRONZE("Rose Bronze", 0xFFD99A8BL, BackgroundTone.VELVET_DARK, ColorPaletteGroup.PREMIUM),
    SAPPHIRE("Sapphire", 0xFF60A5FAL, BackgroundTone.NAVY_LUX, ColorPaletteGroup.PREMIUM),
    IMPERIAL_JADE("Jade Luxe", 0xFF2EC4B6L, BackgroundTone.PINE_LUX, ColorPaletteGroup.PREMIUM),
    AMETHYST("Amethyst", 0xFFC084FCL, BackgroundTone.DUSK_VIOLET, ColorPaletteGroup.PREMIUM),
    TITANIUM("Titanium", 0xFFA3B1C6L, BackgroundTone.GRAPHITE_MINIMAL, ColorPaletteGroup.PREMIUM),
}

enum class BackgroundTone(
    val label: String,
    val bgTopHex: Long,
    val bgMidHex: Long,
    val bgBottomHex: Long,
    val cardFillHex: Long,
    val cardBorderHex: Long,
    val drawerTopHex: Long,
    val drawerBottomHex: Long,
    val isLight: Boolean = false,
) {
    SLATE_DARK("Slate", 0xFF0E1117L, 0xFF090C13L, 0xFF07090EL, 0xFF15161BL, 0xFF5D5F62L, 0xFF1B2224L, 0xFF0D1114L),
    AMOLED_BLACK("AMOLED", 0xFF000000L, 0xFF000000L, 0xFF000000L, 0xFF0B0C0EL, 0xFF3E4044L, 0xFF0A0C0EL, 0xFF000000L),
    GRAPHITE_MINIMAL("Graphite", 0xFF121214L, 0xFF0D0D0FL, 0xFF09090BL, 0xFF1A1A1EL, 0xFF47474EL, 0xFF1C1C20L, 0xFF0E0E10L),
    STONE_DARK("Stone", 0xFF151513L, 0xFF10100EL, 0xFF0B0B0AL, 0xFF1E1E1BL, 0xFF52524AL, 0xFF20201DL, 0xFF11110FL),
    NORD_DARK("Nord", 0xFF1B212CL, 0xFF151A23L, 0xFF10141CL, 0xFF242B38L, 0xFF4C566AL, 0xFF252D3AL, 0xFF141922L),
    ESPRESSO_DARK("Espresso", 0xFF16110EL, 0xFF100C09L, 0xFF0B0806L, 0xFF211A15L, 0xFF5E4E42L, 0xFF221B16L, 0xFF110D0AL),
    OBSIDIAN_LUX("Noir Lux", 0xFF0C0C0EL, 0xFF08080AL, 0xFF050506L, 0xFF141418L, 0xFF4B473CL, 0xFF16161AL, 0xFF09090BL),
    VELVET_DARK("Velvet", 0xFF150E12L, 0xFF0F090CL, 0xFF0A0608L, 0xFF1F151AL, 0xFF5C424DL, 0xFF21161CL, 0xFF0E090CL),
    NAVY_LUX("Royal Navy", 0xFF091224L, 0xFF060D1BL, 0xFF040914L, 0xFF101C33L, 0xFF3E567FL, 0xFF111E36L, 0xFF070F1FL),
    PINE_LUX("Deep Pine", 0xFF091514L, 0xFF060F0EL, 0xFF040A09L, 0xFF10201EL, 0xFF3A5C57L, 0xFF112220L, 0xFF071110L),
    MIDNIGHT_BLUE("Midnight", 0xFF08101AL, 0xFF060B12L, 0xFF04080EL, 0xFF101925L, 0xFF42546AL, 0xFF121E2BL, 0xFF080E16L),
    FOREST_DARK("Forest", 0xFF081410L, 0xFF060E0BL, 0xFF040907L, 0xFF101E19L, 0xFF3F5B50L, 0xFF11211BL, 0xFF070F0CL),
    WARM_OBSIDIAN("Obsidian", 0xFF14110DL, 0xFF0E0B08L, 0xFF090705L, 0xFF1C1712L, 0xFF5C5044L, 0xFF1F1A14L, 0xFF0D0A07L),
    ROSE_DARK("Rose Dark", 0xFF140B0FL, 0xFF0E070AL, 0xFF090406L, 0xFF1C1116L, 0xFF5E414CL, 0xFF201319L, 0xFF0D0609L),
    DUSK_VIOLET("Dusk", 0xFF100C18L, 0xFF0B0812L, 0xFF07050CL, 0xFF181324L, 0xFF52446BL, 0xFF1C1629L, 0xFF0A0810L),
    LIGHT_CLEAN("Light", 0xFFF4F6F9L, 0xFFEEF1F5L, 0xFFE6EAF0L, 0xFFFFFFFFL, 0xFFC5CBD4L, 0xFFF8F9FBL, 0xFFECEFF4L, isLight = true),
    LIGHT_FROST("Frost", 0xFFF2F5F8L, 0xFFEBEEF3L, 0xFFE2E7EEL, 0xFFFCFDFFL, 0xFFBFC8D4L, 0xFFF7F9FCL, 0xFFEAF0F6L, isLight = true),
    LIGHT_WARM("Paper", 0xFFFAF6EEL, 0xFFF4EFE4L, 0xFFECE5D6L, 0xFFFFFDF8L, 0xFFCFC6B4L, 0xFFFCF9F2L, 0xFFF0EADDL, isLight = true),
}

enum class TextToneOption(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
) {
    PURE_WHITE("Pure White", 0xFFFFFFFFL, 0xFFC2C2BFL),
    WARM_IVORY("Warm Ivory", 0xFFF7F2E7L, 0xFFC9C0B2L),
    COOL_ICE("Cool Ice", 0xFFE8F4FFL, 0xFFAABED1L),
    SOFT_MINT("Soft Mint", 0xFFE9FCECL, 0xFFB0CDB8L),
}

enum class BorderContrastOption(val label: String, val alphaMultiplier: Float, val widthDp: Float) {
    SUBTLE("Subtle", 0.45f, 0.8f),
    DEFAULT("Balanced", 1.0f, 1.0f),
    CRISP("Crisp", 1.35f, 1.3f),
}

enum class LauncherFontOption(val label: String) {
    INTER("Inter"),
    SPACE_GROTESK("Space Grotesk"),
    PLUS_JAKARTA("Jakarta Sans"),
    OUTFIT("Outfit"),
    JETBRAINS_MONO("JetBrains Mono"),
    LORA("Lora Serif"),
}

enum class LauncherFontScale(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.90f),
    NORMAL("Default", 1.00f),
    LARGE("Large", 1.08f),
    EXTRA_LARGE("XL", 1.15f),
}

enum class HomeWidgetType(
    val label: String,
    val description: String,
) {
    CLOCK_ALARM("Clock & Alarm", "Live time, date pill & next alarm"),
    WEATHER_NOTIFS("Weather & Alerts", "Temp, city, compass & unread badges"),
    DAY_PROGRESS("Day Progress", "Remaining day window + hold for Week/Month/Year"),
    CATEGORY_COUNTS("Task Summary", "Pending + Waiting counts for Work, Personal & Goals"),
    EXPENSE_SUMMARY("Expense Summary", "Compact monthly Total, Important & Optional sums"),
    ZIKR_COUNTER("Tasbih / Zikr", "Interactive Dhikr counter & target progress"),
    MEDIA_DECK("Media Deck", "App icon, player controls & slide volume"),
    QUICK_APPS("Quick App Strip", "Scrollable 5-app shortcut strip with + button"),
    QUICK_TASKS("Quick Tasks", "Top active Workspace tasks right on Home"),
    FAVORITES_DOCK("Favorites Strip", "Single-line scrollable app dock at bottom"),
}

fun defaultEnabledHomeWidgets(): List<HomeWidgetType> = listOf(
    HomeWidgetType.CLOCK_ALARM,
    HomeWidgetType.WEATHER_NOTIFS,
    HomeWidgetType.DAY_PROGRESS,
    HomeWidgetType.CATEGORY_COUNTS,
    HomeWidgetType.EXPENSE_SUMMARY,
    HomeWidgetType.ZIKR_COUNTER,
    HomeWidgetType.MEDIA_DECK,
    HomeWidgetType.FAVORITES_DOCK,
)

fun accentColorSwatchGroups(): List<Pair<ColorPaletteGroup, List<Pair<String, Long>>>> = listOf(
    ColorPaletteGroup.MINIMAL to listOf(
        "Pure Ice" to 0xFFE2E8F0L,
        "Soft Sage" to 0xFF8FA998L,
        "Warm Sand" to 0xFFD6C2A8L,
        "Mist Blue" to 0xFF88C0D0L,
        "Dusty Rose" to 0xFFD4A5A5L,
        "Muted Olive" to 0xFFA3B18AL,
        "Slate Stone" to 0xFF94A3B8L,
        "Charcoal Ink" to 0xFF334155L,
    ),
    ColorPaletteGroup.VIBRANT to listOf(
        "Neon Lime" to 0xFF8BF601L,
        "Cyber Cyan" to 0xFF00E5FFL,
        "Turbo Teal" to 0xFF14F1C9L,
        "Emerald" to 0xFF10B981L,
        "Mint" to 0xFF4ADE80L,
        "Sunburst" to 0xFFFFD60AL,
        "Amber Gold" to 0xFFFFB300L,
        "Electric Orange" to 0xFFFF6D00L,
        "Solar Coral" to 0xFFFF6B57L,
        "Crimson" to 0xFFFF4D6DL,
        "Hot Magenta" to 0xFFFF3CACL,
        "Violet" to 0xFFA855F7L,
        "Cobalt Blue" to 0xFF3B82F6L,
        "Sky Blue" to 0xFF38BDF8L,
    ),
    ColorPaletteGroup.PREMIUM to listOf(
        "Champagne Gold" to 0xFFD4AF6AL,
        "Rose Bronze" to 0xFFD99A8BL,
        "Burnished Copper" to 0xFFC97A57L,
        "Imperial Jade" to 0xFF2EC4B6L,
        "Royal Sapphire" to 0xFF60A5FAL,
        "Amethyst" to 0xFFC084FCL,
        "Titanium" to 0xFFA3B1C6L,
        "Platinum" to 0xFFD1D5DBL,
        "Emerald Luxe" to 0xFF059669L,
        "Deep Garnet" to 0xFFE11D48L,
    ),
)

fun accentColorSwatches(): List<Pair<String, Long>> =
    accentColorSwatchGroups().flatMap { it.second }

fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

fun currentDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private val legacyHighLowRegex = Regex("""H:\s*([^\sL]+)\s*L:\s*(\S+)""", RegexOption.IGNORE_CASE)

fun formatCompactHighLow(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "\u2191--\u00B0 \u2193--\u00B0"
    if (trimmed.startsWith("\u2191") && trimmed.contains("\u2193")) return trimmed
    val match = legacyHighLowRegex.find(trimmed)
    return if (match != null) {
        val high = match.groupValues[1]
        val low = match.groupValues[2]
        "\u2191$high \u2193$low"
    } else {
        trimmed
            .replace("H:", "\u2191")
            .replace("L:", "\u2193")
            .replace("\u2191 ", "\u2191")
            .replace("\u2193 ", "\u2193")
    }
}

fun defaultBossOptions(): List<String> = listOf("Director", "Manager", "Team Lead", "Self")

fun defaultAreaOptions(): List<String> = listOf("Operations", "Sales", "Admin", "Field", "Client")

fun defaultQuickAppKeys(): List<String> = listOf("gmail", "whatsapp", "calendar", "youtube", "maps")

const val QUICK_CONTACT_KEY_PREFIX = "contact:"

fun quickContactKey(contactId: Int): String = "$QUICK_CONTACT_KEY_PREFIX$contactId"

fun parseQuickContactId(key: String): Int? =
    if (key.startsWith(QUICK_CONTACT_KEY_PREFIX)) {
        key.removePrefix(QUICK_CONTACT_KEY_PREFIX).toIntOrNull()
    } else {
        null
    }

@Immutable
sealed interface QuickStripItem {
    val key: String
    val displayName: String

    data class App(val app: DrawerAppItem) : QuickStripItem {
        override val key: String get() = app.key
        override val displayName: String get() = app.name
    }

    data class Contact(val contact: QuickDialContact) : QuickStripItem {
        override val key: String get() = quickContactKey(contact.id)
        override val displayName: String get() = contact.name
    }
}

fun resolveQuickStripItems(
    keys: List<String>,
    allApps: List<DrawerAppItem>,
    contacts: List<QuickDialContact>,
): List<QuickStripItem> {
    val appsByKey = allApps.associateBy { it.key }
    val contactsById = contacts.associateBy { it.id }
    return keys.mapNotNull { key ->
        val contactId = parseQuickContactId(key)
        if (contactId != null) {
            contactsById[contactId]?.let { QuickStripItem.Contact(it) }
        } else {
            appsByKey[key]?.let { QuickStripItem.App(it) }
        }
    }
}

fun contactInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.ROOT)
        else -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.ROOT)
    }
}

enum class AppIconId {
    BROWSER,
    CALCULATOR,
    CALENDAR,
    CAMERA,
    CHROME,
    CLOCK,
    CONTACTS,
    DRIVE,
    FILES,
    GMAIL,
    KEEP,
    MAPS,
    MD_SETTINGS,
    MESSAGES,
    PHONE,
    PHOTOS,
    PLAY_STORE,
    SEARCH,
    SETTINGS,
    SPOTIFY,
    TELEGRAM,
    WHATSAPP,
    YOUTUBE,
}

@Immutable
data class DrawerAppItem(
    val id: AppIconId?,
    val name: String,
    val category: DrawerFilter,
    val isLimeAccent: Boolean,
    val packageHints: List<String> = emptyList(),
    val key: String = id?.name?.lowercase() ?: packageHints.firstOrNull().orEmpty(),
    val resolvedPackage: String? = null,
)

@Immutable
data class TaskRemarkEntry(
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class WorkspaceTask(
    val id: Int,
    val title: String,
    val category: TaskCategory,
    val status: TaskStatus,
    val dueLabel: String,
    val isCompleted: Boolean = status == TaskStatus.DONE,
    val bossName: String = "",
    val areaName: String = "",
    val remark: String = "",
    val remarkHistory: List<TaskRemarkEntry> = emptyList(),
    val recurrence: TaskRecurrence = TaskRecurrence.ONCE,
    val recurrenceDayOfWeek: Int? = null,
    val goalType: GoalType? = null,
    val goalConfigJson: String = "",
    val monthKey: String = currentMonthKey(),
    val dueDateMillis: Long? = null,
    val isStarred: Boolean = false,
)

fun WorkspaceTask.resolvedRemarkHistory(): List<TaskRemarkEntry> {
    if (remarkHistory.isNotEmpty()) return remarkHistory.sortedByDescending { it.timestampMillis }
    return if (remark.isNotBlank()) {
        listOf(TaskRemarkEntry(text = remark.trim(), timestampMillis = 0L))
    } else {
        emptyList()
    }
}

fun WorkspaceTask.latestRemarkText(): String =
    resolvedRemarkHistory().firstOrNull()?.text.orEmpty()

@Immutable
data class ZikrPhraseOption(
    val arabic: String,
    val transliteration: String,
    val target: Int,
)

@Immutable
data class WeatherCityOption(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

@Immutable
data class LauncherUiState(
    val timeText: String = "--:--",
    val amPm: String = "",
    val dateText: String = "---",
    val nextAlarmText: String = "No alarm",
    val isSystemAlarm: Boolean = false,
    val use24HourClock: Boolean = false,
    val temperature: String = "--\u00B0",
    val highLowText: String = "\u2191--\u00B0 \u2193--\u00B0",
    val windText: String = "--\u00B0",
    val compassHeadingText: String = "W 270\u00B0",
    val compassDegrees: Float = 270f,
    val compassArrowDegrees: Float = 270f,
    val compassTargetMode: CompassTargetMode = CompassTargetMode.WEST,
    val hasCompassSensor: Boolean = false,
    val weatherCity: String = "Makkah",
    val weatherLat: Double = 21.4225,
    val weatherLon: Double = 39.8262,
    val weatherCondition: String = "Loading...",
    val weatherCode: Int = 2,
    val isWeatherLoading: Boolean = false,
    val weatherLastUpdated: String = "",
    val bellCount: Int = 0,
    val mailCount: Int = 0,
    val whatsappCount: Int = 0,
    val isNotificationAccessGranted: Boolean = false,
    val dayStartHour: Int = 6,
    val dayStartMinute: Int = 0,
    val dayLengthHours: Int = 16,
    val dayDurationText: String = "16h 0m/16",
    val dayElapsedLabel: String = "0h 0m elapsed",
    val dayProgressPercent: Int = 0,
    val dayFilledSegments: Int = 0,
    val dayTotalSegments: Int = 16,
    val workStartHour: Int = 10,
    val workLengthHours: Int = 9,
    val workDurationText: String = "9h 0m/9",
    val workElapsedLabel: String = "0h 0m elapsed",
    val workProgressPercent: Int = 0,
    val workFilledSegments: Int = 0,
    val workTotalSegments: Int = 9,
    val weekProgressPercent: Int = 0,
    val weekProgressLabel: String = "Day 1/7",
    val monthProgressPercent: Int = 0,
    val monthProgressLabel: String = "1/30",
    val yearProgressPercent: Int = 0,
    val yearProgressLabel: String = "1/365",
    val workCount: Int = 3,
    val homeCount: Int = 2,
    val focusCount: Int = 2,
    val zikrId: String = "subhanallah",
    val zikrArabic: String = "سُبْحَانَ اللَّهِ",
    val zikrTransliteration: String = "SubhanAllah",
    val zikrCount: Int = 0,
    val zikrTarget: Int = 33,
    val zikrAllTimeCount: Int = 0,
    val zikrLifetimeCount: Int = 0,
    val zikrIndexNumber: Int = 1,
    val zikrTotalItems: Int = 99,
    val tasbeehMemories: Map<String, TasbeehMemoryEntry> = emptyMap(),
    val namazGoalId: Int? = null,
    val namazItems: List<NamazBarItem> = emptyList(),
    val mediaAppName: String = "Media Player",
    val mediaPackageName: String? = null,
    val isExternalMediaActive: Boolean = false,
    val mediaVolumePercent: Int = 50,
    val playlistTitle: String = "Media Control",
    val trackTitle: String = "Tap to open music app",
    val isPlaying: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val hasSeenStartGuide: Boolean = false,
    val isPrefsLoaded: Boolean = false,
    // Home Screen Gestures (Swipe Right is fixed to Workspace)
    val swipeUpAction: HomeGestureAction = HomeGestureAction.APP_DRAWER,
    val swipeDownAction: HomeGestureAction = HomeGestureAction.NOTIFICATION_PANEL,
    val swipeLeftAction: HomeGestureAction = HomeGestureAction.PHONE_APP,
    // Appearance, Font, Corner Radius & Home Widget Tile Customization
    val themePreset: ThemePreset = ThemePreset.NEON_LIME,
    val accentColorHex: Long = ThemePreset.NEON_LIME.accentHex,
    val backgroundTone: BackgroundTone = BackgroundTone.SLATE_DARK,
    val textTone: TextToneOption = TextToneOption.PURE_WHITE,
    val borderContrast: BorderContrastOption = BorderContrastOption.DEFAULT,
    val fontOption: LauncherFontOption = LauncherFontOption.INTER,
    val fontScale: LauncherFontScale = LauncherFontScale.NORMAL,
    val cornerRadiusDp: Int = 16,
    val enabledHomeWidgets: List<HomeWidgetType> = defaultEnabledHomeWidgets(),
    // Workspace state connected to Home task counts
    val pendingCount: Int = 3,
    val waitingCount: Int = 2,
    val completedCount: Int = 0,
    val selectedFilter: WorkspaceFilter = WorkspaceFilter.WORK,
    val selectedStatusFilter: TaskStatus? = null,
    val isStarredFilterSelected: Boolean = false,
    val selectedDueFilter: DueFilter = DueFilter.ALL_DATES,
    val selectedSortOption: TaskSortOption = TaskSortOption.NEWEST,
    val selectedMonthKey: String = currentMonthKey(),
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val tasks: List<WorkspaceTask> = defaultWorkspaceTasks(),
    val quickListItems: List<QuickListItem> = emptyList(),
    val bossOptions: List<String> = defaultBossOptions(),
    val areaOptions: List<String> = defaultAreaOptions(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val expenseCategories: List<String> = defaultExpenseCategories(),
    val selectedExpenseCategoryFilter: String = "All",
    val selectedExpenseImportanceFilter: ExpenseImportanceFilter = ExpenseImportanceFilter.ALL,
    val selectedExpenseDateFilterMillis: Long? = null,
    val selectedExpenseSortOption: ExpenseSortOption = ExpenseSortOption.DATE_NEWEST,
    val hasWorkDeletePassword: Boolean = false,
    // Daily review reminders & pulse state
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
    val isWorkReviewDue: Boolean = false,
    val isPersonalReviewDue: Boolean = false,
    val isGoalsReviewDue: Boolean = false,
    // Favorites & Quick App Strip
    val favoriteAppKeys: List<String> = defaultFavoriteAppKeys(),
    val quickAppKeys: List<String> = defaultQuickAppKeys(),
    // App Drawer state
    val drawerFilter: DrawerFilter = DrawerFilter.ALL,
    val isDrawerSearchActive: Boolean = false,
    val drawerSearchQuery: String = "",
    val drawerApps: List<DrawerAppItem> = emptyList(),
    val dockCatalogApps: List<DrawerAppItem> = defaultDockCatalogApps(),
    val recentlyUsedKeys: List<String> = emptyList(),
    // Widget Panel (swipe left from Home)
    val quickDialContacts: List<QuickDialContact> = emptyList(),
    val quickLinks: List<QuickLinkItem> = emptyList(),
    val widgetPanelNote: String = "",
    val enabledWidgetPanelSections: List<WidgetPanelSection> = defaultWidgetPanelSections(),
)

fun defaultFavoriteAppKeys(): List<String> = listOf(
    "phone",
    "messages",
    "browser",
    "camera",
    "search",
)

fun defaultDockCatalogApps(): List<DrawerAppItem> = listOf(
    DrawerAppItem(
        id = AppIconId.PHONE,
        name = "Phone",
        category = DrawerFilter.PERSONAL,
        isLimeAccent = false,
        packageHints = listOf("com.google.android.dialer", "com.android.dialer"),
        key = "phone",
    ),
    DrawerAppItem(
        id = AppIconId.MESSAGES,
        name = "Messages",
        category = DrawerFilter.PERSONAL,
        isLimeAccent = false,
        packageHints = listOf("com.google.android.apps.messaging", "com.android.messaging"),
        key = "messages",
    ),
    DrawerAppItem(
        id = AppIconId.BROWSER,
        name = "Browser",
        category = DrawerFilter.TOOLS,
        isLimeAccent = false,
        packageHints = listOf("com.android.chrome", "org.mozilla.firefox", "com.android.browser"),
        key = "browser",
    ),
    DrawerAppItem(
        id = AppIconId.CAMERA,
        name = "Camera",
        category = DrawerFilter.TOOLS,
        isLimeAccent = false,
        packageHints = listOf("com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera"),
        key = "camera",
    ),
    DrawerAppItem(
        id = AppIconId.SEARCH,
        name = "Search",
        category = DrawerFilter.TOOLS,
        isLimeAccent = false,
        packageHints = listOf("com.google.android.googlequicksearchbox"),
        key = "search",
    ),
)

fun defaultDrawerApps(): List<DrawerAppItem> = listOf(
    DrawerAppItem(AppIconId.CALCULATOR, "Calculator", DrawerFilter.TOOLS, false, listOf("com.google.android.calculator", "com.android.calculator2"), key = "calculator"),
    DrawerAppItem(AppIconId.CALENDAR, "Calendar", DrawerFilter.WORK, true, listOf("com.google.android.calendar", "com.android.calendar"), key = "calendar"),
    DrawerAppItem(AppIconId.CAMERA, "Camera", DrawerFilter.TOOLS, false, listOf("com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera"), key = "camera"),
    DrawerAppItem(AppIconId.CHROME, "Chrome", DrawerFilter.TOOLS, true, listOf("com.android.chrome"), key = "chrome"),
    DrawerAppItem(AppIconId.CLOCK, "Clock", DrawerFilter.TOOLS, false, listOf("com.google.android.deskclock", "com.android.deskclock"), key = "clock"),
    DrawerAppItem(AppIconId.CONTACTS, "Contacts", DrawerFilter.PERSONAL, false, listOf("com.google.android.contacts", "com.android.contacts"), key = "contacts"),
    DrawerAppItem(AppIconId.DRIVE, "Drive", DrawerFilter.WORK, true, listOf("com.google.android.apps.docs"), key = "drive"),
    DrawerAppItem(AppIconId.FILES, "Files", DrawerFilter.TOOLS, false, listOf("com.google.android.apps.nbu.files", "com.android.documentsui"), key = "files"),
    DrawerAppItem(AppIconId.GMAIL, "Gmail", DrawerFilter.WORK, true, listOf("com.google.android.gm"), key = "gmail"),
    DrawerAppItem(AppIconId.KEEP, "Keep", DrawerFilter.WORK, true, listOf("com.google.android.keep"), key = "keep"),
    DrawerAppItem(AppIconId.MAPS, "Maps", DrawerFilter.TOOLS, false, listOf("com.google.android.apps.maps"), key = "maps"),
    DrawerAppItem(AppIconId.MESSAGES, "Messages", DrawerFilter.PERSONAL, false, listOf("com.google.android.apps.messaging", "com.android.messaging"), key = "messages"),
    DrawerAppItem(AppIconId.PHONE, "Phone", DrawerFilter.PERSONAL, false, listOf("com.google.android.dialer", "com.android.dialer"), key = "phone"),
    DrawerAppItem(AppIconId.PHOTOS, "Photos", DrawerFilter.PERSONAL, true, listOf("com.google.android.apps.photos"), key = "photos"),
    DrawerAppItem(AppIconId.PLAY_STORE, "Play Store", DrawerFilter.TOOLS, true, listOf("com.android.vending"), key = "play_store"),
    DrawerAppItem(AppIconId.SETTINGS, "Settings", DrawerFilter.TOOLS, false, listOf("com.android.settings"), key = "settings"),
    DrawerAppItem(AppIconId.SPOTIFY, "Spotify", DrawerFilter.PERSONAL, true, listOf("com.spotify.music"), key = "spotify"),
    DrawerAppItem(AppIconId.TELEGRAM, "Telegram", DrawerFilter.PERSONAL, false, listOf("org.telegram.messenger"), key = "telegram"),
    DrawerAppItem(AppIconId.WHATSAPP, "WhatsApp", DrawerFilter.PERSONAL, true, listOf("com.whatsapp"), key = "whatsapp"),
    DrawerAppItem(AppIconId.YOUTUBE, "YouTube", DrawerFilter.PERSONAL, true, listOf("com.google.android.youtube"), key = "youtube"),
)

fun defaultWorkspaceTasks(): List<WorkspaceTask> {
    val month = currentMonthKey()
    return listOf(
        WorkspaceTask(
            id = 1,
            title = "Work Report \u2013 Stock & Leads",
            category = TaskCategory.WORK,
            status = TaskStatus.PENDING,
            dueLabel = "Today",
            bossName = "Director",
            areaName = "Sales",
            remark = "Compile regional numbers",
            recurrence = TaskRecurrence.MONTHLY,
            monthKey = month,
        ),
        WorkspaceTask(
            id = 2,
            title = "VAS Validation Update",
            category = TaskCategory.WORK,
            status = TaskStatus.WAITING,
            dueLabel = "Today",
            bossName = "Manager",
            areaName = "Operations",
            remark = "Awaiting sign-off",
            recurrence = TaskRecurrence.WEEKLY,
            recurrenceDayOfWeek = 3,
            monthKey = month,
        ),
        WorkspaceTask(
            id = 3,
            title = "Team Meeting \u2013 ETVBRL",
            category = TaskCategory.WORK,
            status = TaskStatus.PENDING,
            dueLabel = "Tomorrow",
            bossName = "Team Lead",
            areaName = "Client",
            remark = "Prepare deck",
            recurrence = TaskRecurrence.ONCE,
            monthKey = month,
        ),
        WorkspaceTask(
            id = 4,
            title = "Milk & Grocery",
            category = TaskCategory.PERSONAL,
            status = TaskStatus.PENDING,
            dueLabel = "Today",
            remark = "Evening pickup",
            recurrence = TaskRecurrence.DAILY,
            monthKey = month,
        ),
        WorkspaceTask(
            id = 5,
            title = "Gas Cylinder Booking",
            category = TaskCategory.PERSONAL,
            status = TaskStatus.WAITING,
            dueLabel = "This Week",
            remark = "Check delivery SMS",
            recurrence = TaskRecurrence.MONTHLY,
            monthKey = month,
        ),
        WorkspaceTask(
            id = 6,
            title = "Read 30 Mins Daily",
            category = TaskCategory.GOALS,
            status = TaskStatus.PENDING,
            dueLabel = "Today",
            remark = "Build steady focus",
            recurrence = TaskRecurrence.DAILY,
            goalType = GoalType.ADD_HABIT,
            goalConfigJson = GoalConfigCodec.encode(
                GoalConfig(
                    mode = GoalTrackingMode.SIMPLE_HABIT,
                    presetKey = "read_30m",
                    customLabelTitle = "Book Name",
                    focusMinutesTarget = 30,
                    lastProgressDate = currentDateKey(),
                ),
            ),
            monthKey = month,
        ),
        WorkspaceTask(
            id = 7,
            title = "No Late-Night Sugar",
            category = TaskCategory.GOALS,
            status = TaskStatus.PENDING,
            dueLabel = "Today",
            remark = "After 9 PM",
            recurrence = TaskRecurrence.DAILY,
            goalType = GoalType.BREAK_HABIT,
            goalConfigJson = GoalConfigCodec.encode(
                GoalConfig(
                    mode = GoalTrackingMode.QUIT_HABIT,
                    presetKey = "quit_sugar",
                    quitStartMillis = System.currentTimeMillis(),
                    costPerDay = 5f,
                    unitsPerDay = 1,
                    unitLabel = "treats",
                    currencySymbol = "$",
                    lastProgressDate = currentDateKey(),
                ),
            ),
            monthKey = month,
        ),
        defaultNamazGoalTask(monthKey = month, id = 8),
    )
}

@Immutable
data class NamazBarItem(
    val name: String,
    val timeHHmm: String,
    val displayTime: String,
    val fullTime: String,
    val isCompleted: Boolean,
    val isUnlocked: Boolean,
    val isPassed: Boolean = false,
)

fun defaultZikrPhrases(): List<ZikrPhraseOption> = listOf(
    ZikrPhraseOption("سُبْحَانَ اللَّهِ", "SubhanAllah", 33),
    ZikrPhraseOption("الْحَمْدُ لِلَّهِ", "Alhamdulillah", 33),
    ZikrPhraseOption("اللَّهُ أَكْبَرُ", "Allahu Akbar", 34),
    ZikrPhraseOption("لَا إِلٰهَ إِلَّا اللَّهُ", "La ilaha illAllah", 100),
    ZikrPhraseOption("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", 100),
)

fun presetWeatherCities(): List<WeatherCityOption> = listOf(
    WeatherCityOption("Makkah", "Saudi Arabia", 21.4225, 39.8262),
    WeatherCityOption("Madinah", "Saudi Arabia", 24.5247, 39.5692),
    WeatherCityOption("Dubai", "UAE", 25.2048, 55.2708),
    WeatherCityOption("Istanbul", "Turkey", 41.0082, 28.9784),
    WeatherCityOption("Cairo", "Egypt", 30.0444, 31.2357),
    WeatherCityOption("Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
    WeatherCityOption("Jakarta", "Indonesia", -6.2088, 106.8456),
    WeatherCityOption("London", "United Kingdom", 51.5072, -0.1276),
    WeatherCityOption("New York", "United States", 40.7128, -74.0060),
)
