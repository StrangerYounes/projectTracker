package com.unes.projecttracker.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategoryEstimateLine
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.EstimateReport
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.ui.components.BudgetBar
import com.unes.projecttracker.ui.components.BudgetState
import com.unes.projecttracker.ui.components.BudgetStatus
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.budgetColor
import com.unes.projecttracker.ui.estimates.varianceText
import com.unes.projecttracker.ui.components.EmptyState
import com.unes.projecttracker.ui.theme.AppTheme
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel, onBack: () -> Unit, onOpenEstimates: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showRangePicker by rememberSaveable { mutableStateOf(false) }
    var showCategorySheet by rememberSaveable { mutableStateOf(false) }
    val project = state.project
    val currency = project?.currency ?: "USD"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Statistics")
                        project?.let {
                            Text(it.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "filters") {
                FilterRow(
                    period = state.period,
                    filterStart = state.filter.startDate,
                    filterEnd = state.filter.endDate,
                    selectedCategoryCount = state.filter.selectedCategoryIds.size,
                    onPeriod = { p -> if (p == StatsPeriod.CUSTOM) showRangePicker = true else viewModel.setPeriod(p) },
                    onCategories = { showCategorySheet = true }
                )
            }

            if (state.summary.transactionCount == 0) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Default.Insights,
                        title = if (state.filter.isFiltered) "Nothing in this selection" else "No data yet",
                        message = if (state.filter.isFiltered) "Try a longer period or fewer category filters."
                        else "Statistics appear once you've added some expenses.",
                        primaryActionLabel = if (state.filter.isFiltered) "Show all time" else null,
                        onPrimaryAction = if (state.filter.isFiltered) ({
                            viewModel.setPeriod(StatsPeriod.ALL); viewModel.clearCategoryFilter()
                        }) else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                item(key = "summary") { SummarySection(state, currency) }

                state.budget?.let { insight ->
                    if (!state.filter.isFiltered) item(key = "budget") { BudgetSection(insight, currency) }
                }

                if (!state.filter.isFiltered && state.estimates.hasEstimates) {
                    item(key = "estimates") { EstimatesSection(state.estimates, currency, onOpenEstimates) }
                }

                if (state.buckets.size > 1) {
                    item(key = "time") {
                        StatCard(title = "Spending over time") {
                            GroupingSelector(state.grouping, viewModel::setGrouping)
                            Spacer(Modifier.height(16.dp))
                            SpendingBarChart(state.buckets, state.grouping, currency)
                        }
                    }
                }

                item(key = "categories") {
                    CategorySection(
                        spending = state.categorySpending,
                        total = state.summary.totalSpent,
                        currency = currency,
                        expanded = state.expandedCategoryIds,
                        subcategories = state.subcategorySpending,
                        onToggle = viewModel::toggleExpanded
                    )
                }

                if (state.topPayees.isNotEmpty()) {
                    item(key = "payees") {
                        StatCard(title = "Top payees") {
                            state.topPayees.forEachIndexed { i, p ->
                                RankedRow(
                                    leading = {
                                        Box(
                                            Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) { Icon(Icons.Default.Storefront, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
                                    },
                                    title = p.payee,
                                    subtitle = if (p.count == 1) "1 expense" else "${p.count} expenses",
                                    amount = MoneyUtils.formatAmount(p.totalSpent, currency)
                                )
                                if (i < state.topPayees.lastIndex) Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }

                if (state.largestExpenses.isNotEmpty()) {
                    item(key = "largest") {
                        val categoryById = remember(state.categories) { state.categories.associateBy { it.id } }
                        StatCard(title = "Largest expenses") {
                            state.largestExpenses.forEach { e ->
                                val c = categoryById[e.categoryId]
                                RankedRow(
                                    leading = { CategoryBadge(c?.iconIdentifier, c?.iconColor, size = 36.dp) },
                                    title = e.note?.takeIf { it.isNotBlank() } ?: c?.name ?: "Expense",
                                    subtitle = listOfNotNull(DateUtils.formatShortDate(e.expenseDate), c?.name, e.payee).joinToString(" · "),
                                    amount = MoneyUtils.formatAmount(e.amount, currency)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRangePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = state.filter.startDate?.let(DateUtils::epochDayToMillis),
            initialSelectedEndDateMillis = state.filter.endDate?.let(DateUtils::epochDayToMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedStartDateMillis != null,
                    onClick = {
                        val start = pickerState.selectedStartDateMillis?.let(DateUtils::millisToEpochDay)
                        val end = pickerState.selectedEndDateMillis?.let(DateUtils::millisToEpochDay) ?: start
                        viewModel.setPeriod(StatsPeriod.CUSTOM, start, end)
                        showRangePicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showRangePicker = false }) { Text("Cancel") } }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.weight(1f))
        }
    }

    if (showCategorySheet) {
        CategoryFilterSheet(
            categories = state.categorySpendingCategories(),
            selected = state.filter.selectedCategoryIds,
            onToggle = viewModel::toggleCategoryFilter,
            onClear = viewModel::clearCategoryFilter,
            onDismiss = { showCategorySheet = false }
        )
    }
}

/** Categories that can be filtered on: those that have spending in this project. */
private fun StatisticsUiState.categorySpendingCategories(): List<Category> {
    val used = categorySpending.map { it.categoryId }.toSet() + filter.selectedCategoryIds
    return categories.filter { it.id in used }.ifEmpty { categories.filter { !it.isArchived } }
}

@Composable
private fun FilterRow(
    period: StatsPeriod,
    filterStart: Long?,
    filterEnd: Long?,
    selectedCategoryCount: Int,
    onPeriod: (StatsPeriod) -> Unit,
    onCategories: () -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        item {
            FilterChip(
                selected = selectedCategoryCount > 0,
                onClick = onCategories,
                label = { Text(if (selectedCategoryCount == 0) "All categories" else if (selectedCategoryCount == 1) "1 category" else "$selectedCategoryCount categories") },
                leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(18.dp)) }
            )
        }
        items(StatsPeriod.entries) { p ->
            val label = if (p == StatsPeriod.CUSTOM && period == StatsPeriod.CUSTOM && filterStart != null) {
                DateUtils.formatShortDate(filterStart) + if (filterEnd != null && filterEnd != filterStart) " – " + DateUtils.formatShortDate(filterEnd) else ""
            } else p.label
            FilterChip(selected = period == p, onClick = { onPeriod(p) }, label = { Text(label) })
        }
    }
}

@Composable
private fun StatCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SummarySection(state: StatisticsUiState, currency: String) {
    val s = state.summary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Total spent", style = MaterialTheme.typography.labelLarge)
            Text(MoneyUtils.formatAmount(s.totalSpent, currency), style = MaterialTheme.typography.displaySmall.tabular)
            Text(
                buildString {
                    append(if (s.transactionCount == 1) "1 expense" else "${s.transactionCount} expenses")
                    if (s.firstDay != null && s.lastDay != null) {
                        append(" · ")
                        append(DateUtils.formatShortDate(s.firstDay))
                        if (s.lastDay != s.firstDay) append(" – ").append(DateUtils.formatShortDate(s.lastDay))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(16.dp))
            Row {
                Tile("Average", MoneyUtils.formatAmountShort(s.averageExpense, currency), Modifier.weight(1f))
                Tile("Per day", MoneyUtils.formatAmountShort(state.dailyAverage, currency), Modifier.weight(1f))
                Tile("Largest", MoneyUtils.formatAmountShort(s.largestExpense, currency), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Tile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium.tabular, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BudgetSection(insight: BudgetInsight, currency: String) {
    StatCard(title = "Budget") {
        val remaining = insight.budget - insight.spent
        val over = remaining < 0
        Text(
            text = if (over) "${MoneyUtils.formatAmount(-remaining, currency)} over budget"
            else "${MoneyUtils.formatAmount(remaining, currency)} left of ${MoneyUtils.formatAmountShort(insight.budget, currency)}",
            style = MaterialTheme.typography.titleSmall.tabular,
            color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(12.dp))
        BudgetBurnChart(insight, currency)
        Spacer(Modifier.height(8.dp))
        // Rounded to whole currency units; cents would be false precision for a forecast.
        val unit = Math.pow(10.0, MoneyUtils.fractionDigits(currency).toDouble())
        val weekly = (Math.round(insight.dailyPace * 7 / unit) * unit).toLong()
        val forecast = when {
            over -> "You've spent ${(insight.spent * 100 / insight.budget)}% of the budget."
            insight.projectedBudgetDay != null && weekly > 0 ->
                "At your recent pace (~${MoneyUtils.formatAmountShort(weekly, currency)}/week) the budget runs out around " +
                    DateUtils.formatShortDate(insight.projectedBudgetDay) + "."
            else -> "No recent spending. The budget isn't being used up right now."
        }
        Text(forecast, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EstimatesSection(report: EstimateReport, currency: String, onOpen: () -> Unit) {
    StatCard(title = "Estimates vs actual") {
        val status = BudgetStatus(report.spentOnEstimated, report.totalEstimate)
        // Headline and variance on separate lines: side by side, large amounts wrapped mid-sentence.
        Text(
            "${MoneyUtils.formatAmountShort(report.spentOnEstimated, currency)} of ${MoneyUtils.formatAmountShort(report.totalEstimate, currency)} estimated",
            style = MaterialTheme.typography.titleSmall.tabular
        )
        Spacer(Modifier.height(8.dp))
        BudgetBar(status)
        Text(
            varianceText(report.spentOnEstimated, report.totalEstimate, currency),
            style = MaterialTheme.typography.labelMedium.tabular,
            color = if (status.state == BudgetState.ON_TRACK) MaterialTheme.colorScheme.onSurfaceVariant else budgetColor(status.state),
            modifier = Modifier.padding(top = 4.dp)
        )
        val over = report.overEstimate
        val notes = buildList {
            if (over.isNotEmpty()) {
                add((if (over.size == 1) "1 category is" else "${over.size} categories are") + " over the estimate" to true)
            }
            if (report.unestimatedSpent > 0) {
                add("${MoneyUtils.formatAmountShort(report.unestimatedSpent, currency)} spent in categories without an estimate" to false)
            }
        }
        if (notes.isNotEmpty()) Spacer(Modifier.height(8.dp))
        notes.forEach { (text, isWarning) ->
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        report.estimated.forEach { EstimateRow(it, currency) }
        TextButton(onClick = onOpen, modifier = Modifier.align(Alignment.End)) { Text("Open estimates") }
    }
}

@Composable
private fun EstimateRow(line: CategoryEstimateLine, currency: String) {
    val estimate = line.estimate ?: return
    val status = BudgetStatus(line.spent, estimate)
    val highlight = if (status.state == BudgetState.ON_TRACK) Color.Unspecified else budgetColor(status.state)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        CategoryBadge(line.category.iconIdentifier, line.category.iconColor, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    line.category.name + if (line.category.isArchived) " (archived)" else "",
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${MoneyUtils.formatAmountShort(line.spent, currency)} / ${MoneyUtils.formatAmountShort(estimate, currency)}",
                    style = MaterialTheme.typography.bodyMedium.tabular,
                    color = highlight
                )
            }
            Spacer(Modifier.height(6.dp))
            BudgetBar(status, modifier = Modifier.height(6.dp))
            Text(
                varianceText(line.spent, estimate, currency),
                style = MaterialTheme.typography.labelMedium.tabular,
                color = if (status.state == BudgetState.ON_TRACK) MaterialTheme.colorScheme.onSurfaceVariant else highlight,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun GroupingSelector(selected: TimeGrouping, onSelect: (TimeGrouping) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        TimeGrouping.entries.forEachIndexed { i, g ->
            SegmentedButton(
                selected = g == selected,
                onClick = { onSelect(g) },
                shape = SegmentedButtonDefaults.itemShape(i, TimeGrouping.entries.size),
                icon = {}
            ) { Text(g.label) }
        }
    }
}

@Composable
private fun CategorySection(
    spending: List<CategorySpending>,
    total: Long,
    currency: String,
    expanded: Set<String>,
    subcategories: Map<String, List<com.unes.projecttracker.data.model.SubcategorySpending>>,
    onToggle: (String) -> Unit
) {
    if (spending.isEmpty()) return
    val dark = AppTheme.extendedColors.isDark
    StatCard(title = "By category") {
        val slices = remember(spending, dark) {
            spending.map { DonutSlice(it.totalSpent, ColorPalette.readableTint(ColorPalette.parseColor(it.categoryColor), dark)) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DonutChart(slices) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${spending.size} ${if (spending.size == 1) "category" else "categories"}",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyUtils.formatCompact(total, currency), style = MaterialTheme.typography.titleLarge.tabular)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        spending.forEach { item ->
            CategoryRow(
                item = item,
                total = total,
                currency = currency,
                isExpanded = item.categoryId in expanded,
                subcategories = subcategories[item.categoryId],
                onToggle = { onToggle(item.categoryId) }
            )
        }
    }
}

@Composable
private fun CategoryRow(
    item: CategorySpending,
    total: Long,
    currency: String,
    isExpanded: Boolean,
    subcategories: List<com.unes.projecttracker.data.model.SubcategorySpending>?,
    onToggle: () -> Unit
) {
    val dark = AppTheme.extendedColors.isDark
    val fraction = if (total > 0) item.totalSpent.toFloat() / total else 0f
    val color = ColorPalette.readableTint(ColorPalette.parseColor(item.categoryColor), dark)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClickLabel = if (isExpanded) "Hide subcategories" else "Show subcategories", onClick = onToggle)
            .animateContentSize()
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(item.categoryIcon, item.categoryColor, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.categoryName + if (item.isArchived) " (archived)" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(MoneyUtils.formatAmount(item.totalSpent, currency), style = MaterialTheme.typography.bodyLarge.tabular)
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = color,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                        modifier = Modifier.weight(1f).height(6.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${(fraction * 100).let { if (it > 0f && it < 1f) "<1" else it.toInt().toString() }}%",
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(36.dp)
                    )
                }
            }
            Icon(
                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(isExpanded) {
            Column(Modifier.padding(start = 48.dp, top = 8.dp)) {
                when {
                    subcategories == null -> Unit
                    subcategories.isEmpty() -> Text("No subcategories", style = MaterialTheme.typography.bodySmall)
                    else -> subcategories.forEach { sub ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                sub.subcategoryName + if (sub.isArchived) " (archived)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (sub.subcategoryId == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${if (item.totalSpent > 0) sub.totalSpent * 100 / item.totalSpent else 0}%",
                                style = MaterialTheme.typography.labelMedium.tabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(MoneyUtils.formatAmount(sub.totalSpent, currency), style = MaterialTheme.typography.bodyMedium.tabular)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankedRow(leading: @Composable () -> Unit, title: String, subtitle: String, amount: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        leading()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        Text(amount, style = MaterialTheme.typography.bodyLarge.tabular)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryFilterSheet(
    categories: List<Category>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Filter by category", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (selected.isNotEmpty()) TextButton(onClick = onClear) { Text("Clear") }
            }
            Spacer(Modifier.height(8.dp))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                categories.forEach { c ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onToggle(c.id) }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = c.id in selected, onCheckedChange = { onToggle(c.id) })
                        CategoryBadge(c.iconIdentifier, c.iconColor, size = 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        }
    }
}
