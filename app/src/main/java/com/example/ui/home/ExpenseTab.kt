package com.example.ui.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

internal fun formatExpenseAmount(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.getDefault())
    val hasFraction = abs(amount - amount.toLong().toDouble()) > 0.004
    formatter.minimumFractionDigits = if (hasFraction) 2 else 0
    formatter.maximumFractionDigits = 2
    return formatter.format(amount)
}

private fun formatExpenseDate(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return fmt.format(Date(millis))
}

private fun formatExpenseShortDate(millis: Long): String {
    val fmt = SimpleDateFormat("dd MMM", Locale.getDefault())
    return fmt.format(Date(millis))
}

private fun formatExpenseMonthLabel(monthKey: String): String {
    return runCatching {
        val parse = SimpleDateFormat("yyyy-MM", Locale.US)
        val out = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val date = parse.parse(monthKey) ?: return monthKey
        out.format(date)
    }.getOrDefault(monthKey)
}

private fun isSameLocalDay(millisA: Long, millisB: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = millisA }
    val b = Calendar.getInstance().apply { timeInMillis = millisB }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

private fun localMillisToUtcPickerMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }
    return utc.timeInMillis
}

private fun utcPickerMillisToLocalMillis(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    val local = Calendar.getInstance().apply {
        clear()
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    }
    return local.timeInMillis
}

private fun sanitizeDecimalAmount(raw: String): String {
    val builder = StringBuilder()
    var hasDot = false
    var decimals = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!hasDot || decimals < 2) {
                    builder.append(ch)
                    if (hasDot) decimals++
                }
            }
            ch == '.' && !hasDot -> {
                if (builder.isEmpty()) builder.append('0')
                builder.append('.')
                hasDot = true
            }
        }
    }
    return builder.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTabContent(
    state: LauncherUiState,
    onShiftMonth: (Int) -> Unit,
    onSelectCategoryFilter: (String?) -> Unit,
    onSelectImportanceFilter: (ExpenseImportanceFilter) -> Unit,
    onSelectDateFilter: (Long?) -> Unit,
    onSelectSortOption: (ExpenseSortOption) -> Unit,
    onToggleImportance: (Int) -> Unit,
    onEditExpense: (ExpenseEntry) -> Unit,
    onOpenAddExpense: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDateFilterPicker by remember { mutableStateOf(false) }
    var isSummaryView by remember { mutableStateOf(false) }

    val monthExpenses = remember(state.expenses, state.selectedMonthKey) {
        state.expenses.filter { it.monthKey == state.selectedMonthKey }
    }

    val activeCategoryFilter = state.selectedExpenseCategoryFilter
        .takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }

    val filteredExpenses = remember(
        monthExpenses,
        activeCategoryFilter,
        state.selectedExpenseImportanceFilter,
        state.selectedExpenseDateFilterMillis,
        state.selectedExpenseSortOption,
    ) {
        val list = monthExpenses.filter { entry ->
            val matchesCategory = activeCategoryFilter == null ||
                entry.category.equals(activeCategoryFilter, ignoreCase = true)
            val matchesImportance = when (state.selectedExpenseImportanceFilter) {
                ExpenseImportanceFilter.ALL -> true
                ExpenseImportanceFilter.IMPORTANT -> entry.isImportant
                ExpenseImportanceFilter.NOT_IMPORTANT -> !entry.isImportant
            }
            val matchesDate = state.selectedExpenseDateFilterMillis == null ||
                isSameLocalDay(entry.dateMillis, state.selectedExpenseDateFilterMillis)
            matchesCategory && matchesImportance && matchesDate
        }
        when (state.selectedExpenseSortOption) {
            ExpenseSortOption.DATE_NEWEST -> list.sortedWith(
                compareByDescending<ExpenseEntry> { it.dateMillis }.thenByDescending { it.id },
            )
            ExpenseSortOption.DATE_OLDEST -> list.sortedWith(
                compareBy<ExpenseEntry> { it.dateMillis }.thenBy { it.id },
            )
            ExpenseSortOption.AMOUNT_HIGH -> list.sortedWith(
                compareByDescending<ExpenseEntry> { it.amount }.thenByDescending { it.dateMillis },
            )
            ExpenseSortOption.AMOUNT_LOW -> list.sortedWith(
                compareBy<ExpenseEntry> { it.amount }.thenByDescending { it.dateMillis },
            )
            ExpenseSortOption.TITLE_AZ -> list.sortedWith(
                compareBy<ExpenseEntry> { it.title.lowercase(Locale.getDefault()) }.thenByDescending { it.dateMillis },
            )
        }
    }

    val monthTotalAmount = remember(monthExpenses) { monthExpenses.sumOf { it.amount } }
    val monthImportantAmount = remember(monthExpenses) { monthExpenses.filter { it.isImportant }.sumOf { it.amount } }
    val monthOptionalAmount = remember(monthExpenses) { monthExpenses.filter { !it.isImportant }.sumOf { it.amount } }
    val filteredTotalAmount = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val hasActiveFilter = activeCategoryFilter != null ||
        state.selectedExpenseImportanceFilter != ExpenseImportanceFilter.ALL ||
        state.selectedExpenseDateFilterMillis != null

    val categorySummary = remember(filteredExpenses) {
        filteredExpenses
            .groupBy { it.category.ifBlank { "Other" } }
            .map { (cat, list) ->
                ExpenseCategorySummary(
                    category = cat,
                    total = list.sumOf { it.amount },
                    count = list.size,
                )
            }
            .sortedByDescending { it.total }
    }

    val availableFilterCategories = remember(state.expenseCategories, monthExpenses) {
        val seen = linkedSetOf<String>()
        state.expenseCategories.forEach { seen.add(it) }
        monthExpenses.forEach { if (it.category.isNotBlank()) seen.add(it.category) }
        seen.toList()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("expense_tab_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Monthly Header + Summary Card (subtle red accent)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.cardCornerRadius))
                .background(theme.expenseSurface)
                .border(1.dp, theme.expenseBorder, RoundedCornerShape(theme.cardCornerRadius))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.expenseAccent.copy(alpha = 0.16f))
                            .border(1.dp, theme.expenseAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppVectors.AccountBalanceWallet,
                            contentDescription = null,
                            tint = theme.expenseAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "This Month Total",
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = theme.textSecondary,
                        )
                        Text(
                            text = formatExpenseAmount(monthTotalAmount),
                            fontFamily = fontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                            modifier = Modifier.testTag("expense_total_amount"),
                        )
                    }
                }

                // Month switcher
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(theme.cardFill.copy(alpha = 0.65f))
                        .border(1.dp, theme.expenseBorder, RoundedCornerShape(50)),
                ) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier.testTag("expense_prev_month"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = theme.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = formatExpenseMonthLabel(state.selectedMonthKey),
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                    )
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier.testTag("expense_next_month"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = theme.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Monthly Important vs Optional split + single Summary/Details toggle button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpenseStatPill(
                    label = "Important",
                    value = formatExpenseAmount(monthImportantAmount),
                    accent = theme.expenseAccent,
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = theme.expenseAccent,
                            modifier = Modifier.size(12.dp),
                        )
                    },
                )
                ExpenseStatPill(
                    label = "Optional",
                    value = formatExpenseAmount(monthOptionalAmount),
                    accent = theme.textSecondary,
                    modifier = Modifier.weight(1f),
                    icon = {
                        Icon(
                            imageVector = AppVectors.StarOutline,
                            contentDescription = null,
                            tint = theme.textSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                    },
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSummaryView) theme.expenseAccent else theme.cardFill.copy(alpha = 0.78f))
                        .border(
                            width = 1.dp,
                            color = if (isSummaryView) theme.expenseAccent else theme.expenseBorder,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { isSummaryView = !isSummaryView }
                        .padding(horizontal = 12.dp)
                        .semantics {
                            contentDescription = if (isSummaryView) {
                                "Switch to details view"
                            } else {
                                "Switch to summary view"
                            }
                        }
                        .testTag("expense_view_toggle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isSummaryView) "Details" else "Summary",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSummaryView) theme.onExpenseAccent else theme.expenseAccent,
                        maxLines = 1,
                    )
                }
            }

            if (hasActiveFilter) {
                Text(
                    text = "Filtered: ${formatExpenseAmount(filteredTotalAmount)} (${filteredExpenses.size} ${if (filteredExpenses.size == 1) "entry" else "entries"})",
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.expenseAccent,
                    modifier = Modifier.testTag("expense_filtered_subtotal"),
                )
            }
        }

        // Filter & Sort Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_filter_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Category filter dropdown chip
            Box(modifier = Modifier.weight(1f)) {
                val categoryActive = activeCategoryFilter != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (categoryActive) theme.expenseAccent.copy(alpha = 0.16f) else theme.chipBg)
                        .border(
                            width = 1.dp,
                            color = if (categoryActive) theme.expenseAccent else theme.chipBorder,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { showCategoryMenu = true }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("expense_filter_category"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = activeCategoryFilter ?: "Category",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (categoryActive) theme.expenseAccent else theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = AppVectors.KeyboardArrowDown,
                        contentDescription = "Filter by category",
                        tint = if (categoryActive) theme.expenseAccent else theme.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }

                DropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false },
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "All Categories",
                                fontFamily = fontFamily,
                                fontWeight = if (activeCategoryFilter == null) FontWeight.Bold else FontWeight.Normal,
                                color = if (activeCategoryFilter == null) theme.expenseAccent else theme.textPrimary,
                            )
                        },
                        onClick = {
                            onSelectCategoryFilter("All")
                            showCategoryMenu = false
                        },
                    )
                    availableFilterCategories.forEach { cat ->
                        val isSelected = activeCategoryFilter.equals(cat, ignoreCase = true)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = cat,
                                    fontFamily = fontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) theme.expenseAccent else theme.textPrimary,
                                )
                            },
                            onClick = {
                                onSelectCategoryFilter(cat)
                                showCategoryMenu = false
                            },
                        )
                    }
                }
            }

            // Date filter button
            val dateActive = state.selectedExpenseDateFilterMillis != null
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (dateActive) theme.expenseAccent.copy(alpha = 0.16f) else theme.chipBg)
                    .border(
                        width = 1.dp,
                        color = if (dateActive) theme.expenseAccent else theme.chipBorder,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable {
                        if (dateActive) {
                            onSelectDateFilter(null)
                        } else {
                            showDateFilterPicker = true
                        }
                    }
                    .padding(horizontal = 9.dp, vertical = 10.dp)
                    .semantics {
                        contentDescription = if (dateActive) "Clear date filter" else "Filter by date"
                    }
                    .testTag("expense_filter_date"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (dateActive) Icons.Rounded.Close else AppVectors.CalendarMonth,
                    contentDescription = null,
                    tint = if (dateActive) theme.expenseAccent else theme.textPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = state.selectedExpenseDateFilterMillis?.let(::formatExpenseShortDate) ?: "Date",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (dateActive) theme.expenseAccent else theme.textPrimary,
                    maxLines = 1,
                )
            }

            // Icon-only Importance filter toggle (cycles ALL -> IMPORTANT -> NOT_IMPORTANT -> ALL)
            val impFilter = state.selectedExpenseImportanceFilter
            val impActive = impFilter != ExpenseImportanceFilter.ALL
            val nextImp = when (impFilter) {
                ExpenseImportanceFilter.ALL -> ExpenseImportanceFilter.IMPORTANT
                ExpenseImportanceFilter.IMPORTANT -> ExpenseImportanceFilter.NOT_IMPORTANT
                ExpenseImportanceFilter.NOT_IMPORTANT -> ExpenseImportanceFilter.ALL
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (impActive) theme.expenseAccent.copy(alpha = 0.18f) else theme.chipBg)
                    .border(
                        width = 1.dp,
                        color = if (impActive) theme.expenseAccent else theme.chipBorder,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelectImportanceFilter(nextImp) }
                    .semantics {
                        contentDescription = when (impFilter) {
                            ExpenseImportanceFilter.ALL -> "Filter importance: showing all"
                            ExpenseImportanceFilter.IMPORTANT -> "Filter importance: important only"
                            ExpenseImportanceFilter.NOT_IMPORTANT -> "Filter importance: not important only"
                        }
                    }
                    .testTag("expense_filter_importance"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (impFilter) {
                        ExpenseImportanceFilter.ALL -> AppVectors.StarOutline
                        ExpenseImportanceFilter.IMPORTANT -> Icons.Rounded.Star
                        ExpenseImportanceFilter.NOT_IMPORTANT -> AppVectors.StarOutline
                    },
                    contentDescription = null,
                    tint = when (impFilter) {
                        ExpenseImportanceFilter.ALL -> theme.textSecondary
                        ExpenseImportanceFilter.IMPORTANT -> theme.expenseAccent
                        ExpenseImportanceFilter.NOT_IMPORTANT -> theme.textPrimary
                    },
                    modifier = Modifier.size(19.dp),
                )
                if (impFilter == ExpenseImportanceFilter.NOT_IMPORTANT) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(theme.textSecondary),
                    )
                }
            }

            // Sort dropdown chip
            Box {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.chipBg)
                        .border(1.dp, theme.chipBorder, RoundedCornerShape(10.dp))
                        .clickable { showSortMenu = true }
                        .padding(horizontal = 9.dp, vertical = 10.dp)
                        .testTag("expense_sort_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = state.selectedExpenseSortOption.label,
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = AppVectors.KeyboardArrowDown,
                        contentDescription = "Sort expenses",
                        tint = theme.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    ExpenseSortOption.entries.forEach { option ->
                        val isSelected = state.selectedExpenseSortOption == option
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option.label,
                                    fontFamily = fontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) theme.expenseAccent else theme.textPrimary,
                                )
                            },
                            onClick = {
                                onSelectSortOption(option)
                                showSortMenu = false
                            },
                        )
                    }
                }
            }
        }

        // Expense List Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.cardCornerRadius))
                .background(theme.workspaceContainerBg)
                .border(1.dp, theme.workspaceContainerBorder, RoundedCornerShape(theme.cardCornerRadius)),
        ) {
            if (filteredExpenses.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(theme.expenseAccent.copy(alpha = 0.14f))
                            .border(1.dp, theme.expenseAccent.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppVectors.AccountBalanceWallet,
                            contentDescription = null,
                            tint = theme.expenseAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (monthExpenses.isEmpty()) {
                            "No expenses for ${formatExpenseMonthLabel(state.selectedMonthKey)}"
                        } else {
                            "No matching expenses"
                        },
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (monthExpenses.isEmpty()) {
                            "Tap + to add your first expense"
                        } else {
                            "Try clearing a filter to see all entries"
                        },
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = theme.textMuted,
                    )
                    if (monthExpenses.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenAddExpense,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.expenseAccent,
                                contentColor = theme.onExpenseAccent,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("expense_empty_add_button"),
                        ) {
                            Text("Add Expense", fontFamily = fontFamily, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (isSummaryView) {
                val denom = filteredTotalAmount.coerceAtLeast(1.0)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("expense_summary_list"),
                    contentPadding = PaddingValues(12.dp, 10.dp, 12.dp, 84.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categorySummary, key = { it.category }) { item ->
                        val ratio = (item.total / denom).toFloat().coerceIn(0f, 1f)
                        val pct = (ratio * 100f).toInt()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.cardFill.copy(alpha = 0.72f))
                                .border(1.dp, theme.expenseBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectCategoryFilter(item.category)
                                    isSummaryView = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("expense_summary_row_${item.category}"),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(theme.expenseAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = item.category.take(1).uppercase(Locale.getDefault()),
                                            fontFamily = fontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = theme.expenseAccent,
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = item.category,
                                            fontFamily = fontFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${item.count} ${if (item.count == 1) "entry" else "entries"} \u2022 $pct%",
                                            fontFamily = fontFamily,
                                            fontSize = 10.5.sp,
                                            color = theme.textMuted,
                                        )
                                    }
                                }
                                Text(
                                    text = formatExpenseAmount(item.total),
                                    fontFamily = fontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.expenseAccent,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(theme.expenseSurface),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(theme.expenseAccent.copy(alpha = 0.85f)),
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("expense_list"),
                    contentPadding = PaddingValues(bottom = 84.dp),
                ) {
                    items(filteredExpenses, key = { it.id }) { entry ->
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
                            ExpenseRowItem(
                                entry = entry,
                                onToggleImportance = { onToggleImportance(entry.id) },
                                onClick = { onEditExpense(entry) },
                            )
                            HorizontalDivider(color = theme.rowDivider, thickness = 1.dp)
                        }
                    }
                }
            }
        }
    }

    if (showDateFilterPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.selectedExpenseDateFilterMillis?.let(::localMillisToUtcPickerMillis)
                ?: localMillisToUtcPickerMillis(System.currentTimeMillis()),
        )
        DatePickerDialog(
            onDismissRequest = { showDateFilterPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            onSelectDateFilter(utcPickerMillisToLocalMillis(utc))
                        }
                        showDateFilterPicker = false
                    },
                ) {
                    Text("Filter", color = theme.expenseAccent, fontFamily = fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateFilterPicker = false }) {
                    Text("Cancel", color = theme.textSecondary, fontFamily = fontFamily)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private data class ExpenseCategorySummary(
    val category: String,
    val total: Double,
    val count: Int,
)

@Composable
private fun ExpenseStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.cardFill.copy(alpha = 0.65f))
            .border(1.dp, theme.expenseBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon?.invoke()
            Text(
                text = label,
                fontFamily = fontFamily,
                fontSize = 10.sp,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExpenseRowItem(
    entry: ExpenseEntry,
    onToggleImportance: () -> Unit,
    onClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("expense_row_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Category initial badge
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.expenseAccent.copy(alpha = 0.14f))
                .border(1.dp, theme.expenseAccent.copy(alpha = 0.28f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.category.take(1).uppercase(Locale.getDefault()).ifEmpty { "E" },
                fontFamily = fontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = theme.expenseAccent,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.title,
                fontFamily = fontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(theme.chipBg)
                        .border(0.8.dp, theme.chipBorder, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = entry.category,
                        fontFamily = fontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.textSecondary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = formatExpenseShortDate(entry.dateMillis),
                    fontFamily = fontFamily,
                    fontSize = 10.5.sp,
                    color = theme.textMuted,
                    maxLines = 1,
                )
            }
        }

        Text(
            text = formatExpenseAmount(entry.amount),
            fontFamily = fontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (entry.isImportant) theme.expenseAccent else theme.textPrimary,
            maxLines = 1,
        )

        IconButton(
            onClick = onToggleImportance,
            modifier = Modifier.testTag("expense_star_${entry.id}"),
        ) {
            Icon(
                imageVector = if (entry.isImportant) Icons.Rounded.Star else AppVectors.StarOutline,
                contentDescription = if (entry.isImportant) "Important expense. Tap to mark optional" else "Optional expense. Tap to mark important",
                tint = if (entry.isImportant) theme.expenseAccent else theme.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorDialog(
    existingExpense: ExpenseEntry?,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, amount: Double, category: String, dateMillis: Long, isImportant: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val safeCategories = remember(categories, existingExpense) {
        val list = linkedSetOf<String>()
        categories.forEach { if (it.isNotBlank()) list.add(it) }
        existingExpense?.category?.let { if (it.isNotBlank()) list.add(it) }
        if (list.isEmpty()) list.add("Other")
        list.toList()
    }

    var dateMillis by remember(existingExpense) {
        mutableLongStateOf(existingExpense?.dateMillis ?: System.currentTimeMillis())
    }
    var title by remember(existingExpense) {
        mutableStateOf(existingExpense?.title.orEmpty())
    }
    var amountText by remember(existingExpense) {
        mutableStateOf(
            existingExpense?.amount?.let { amt ->
                if (abs(amt - amt.toLong().toDouble()) < 0.004) amt.toLong().toString()
                else String.format(Locale.US, "%.2f", amt)
            }.orEmpty(),
        )
    }
    var selectedCategory by remember(existingExpense, safeCategories) {
        mutableStateOf(existingExpense?.category?.takeIf { it.isNotBlank() } ?: safeCategories.first())
    }
    var isImportant by remember(existingExpense) {
        mutableStateOf(existingExpense?.isImportant ?: true)
    }
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, theme.expenseBorder, RoundedCornerShape(18.dp)),
            color = theme.cardFill,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .testTag("expense_editor_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = AppVectors.AccountBalanceWallet,
                            contentDescription = null,
                            tint = theme.expenseAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (existingExpense == null) "Add Expense" else "Edit Expense",
                            fontFamily = fontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                        )
                    }
                    if (existingExpense != null && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("expense_editor_delete"),
                        ) {
                            Icon(
                                imageVector = AppVectors.DeleteOutline,
                                contentDescription = "Delete expense",
                                tint = theme.expenseAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                // 1. Date (auto-selected today, tap to change)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Date",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(theme.expenseSurface)
                            .border(1.dp, theme.expenseBorder, RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("expense_editor_date"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = AppVectors.CalendarMonth,
                                contentDescription = null,
                                tint = theme.expenseAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = formatExpenseDate(dateMillis),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = theme.textPrimary,
                            )
                        }
                        if (isSameLocalDay(dateMillis, System.currentTimeMillis())) {
                            Text(
                                text = "Today",
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.expenseAccent,
                            )
                        }
                    }
                }

                // 2. Expense Title
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Expense title", fontFamily = fontFamily) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.expenseAccent,
                        focusedLabelColor = theme.expenseAccent,
                        cursorColor = theme.expenseAccent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_editor_title"),
                )

                // 3. Amount (numeric keyboard only)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = sanitizeDecimalAmount(raw)
                        validationError = null
                    },
                    label = { Text("Amount", fontFamily = fontFamily) },
                    placeholder = { Text("0", fontFamily = fontFamily, color = theme.textMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.expenseAccent,
                        focusedLabelColor = theme.expenseAccent,
                        cursorColor = theme.expenseAccent,
                        unfocusedBorderColor = theme.cardBorder,
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_editor_amount"),
                )

                // 4. Category dropdown
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Category",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textSecondary,
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.chipBg)
                                .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { showCategoryDropdown = true }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("expense_editor_category"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selectedCategory,
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = theme.textPrimary,
                            )
                            Icon(
                                imageVector = AppVectors.KeyboardArrowDown,
                                contentDescription = "Select category",
                                tint = theme.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        DropdownMenu(
                            expanded = showCategoryDropdown,
                            onDismissRequest = { showCategoryDropdown = false },
                        ) {
                            safeCategories.forEach { category ->
                                val isSelected = category.equals(selectedCategory, ignoreCase = true)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = category,
                                            fontFamily = fontFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) theme.expenseAccent else theme.textPrimary,
                                        )
                                    },
                                    onClick = {
                                        selectedCategory = category
                                        showCategoryDropdown = false
                                    },
                                )
                            }
                        }
                    }
                }

                // 5. Important / Not Important (icon-only toggle buttons)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.chipBg)
                        .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isImportant) "Important" else "Not Important",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isImportant) theme.expenseAccent else theme.textSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(if (isImportant) theme.expenseAccent else theme.cardFill)
                                .border(
                                    width = 1.dp,
                                    color = if (isImportant) theme.expenseAccent else theme.cardBorder,
                                    shape = CircleShape,
                                )
                                .clickable { isImportant = true }
                                .semantics { contentDescription = "Important expense" }
                                .testTag("expense_editor_important_yes"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (isImportant) theme.onExpenseAccent else theme.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(if (!isImportant) theme.expenseSurface else theme.cardFill)
                                .border(
                                    width = 1.dp,
                                    color = if (!isImportant) theme.textSecondary else theme.cardBorder,
                                    shape = CircleShape,
                                )
                                .clickable { isImportant = false }
                                .semantics { contentDescription = "Not important expense" }
                                .testTag("expense_editor_important_no"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppVectors.StarOutline,
                                contentDescription = null,
                                tint = if (!isImportant) theme.textPrimary else theme.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                validationError?.let { err ->
                    Text(
                        text = err,
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        color = theme.expenseAccent,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            val parsedAmount = amountText.toDoubleOrNull()
                            when {
                                cleanTitle.isEmpty() -> validationError = "Enter an expense title"
                                parsedAmount == null || parsedAmount <= 0.0 -> validationError = "Enter a valid amount"
                                else -> onSave(cleanTitle, parsedAmount, selectedCategory, dateMillis, isImportant)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.expenseAccent,
                            contentColor = theme.onExpenseAccent,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("expense_editor_save"),
                    ) {
                        Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localMillisToUtcPickerMillis(dateMillis),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utc ->
                            dateMillis = utcPickerMillisToLocalMillis(utc)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK", color = theme.expenseAccent, fontFamily = fontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = theme.textSecondary, fontFamily = fontFamily)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
