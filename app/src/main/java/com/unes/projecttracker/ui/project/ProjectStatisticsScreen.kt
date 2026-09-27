package com.unes.projecttracker.ui.project

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.unes.projecttracker.data.model.SubcategorySpending
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.SpendingOverTimePoint
import com.unes.projecttracker.data.model.StatisticsFilterState
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.IconRegistry
import com.unes.projecttracker.ui.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectStatisticsScreen(
    uiState: ProjectStatisticsUiState,
    onBackClick: () -> Unit,
    onSetTimeGrouping: (TimeGrouping) -> Unit = {},
    onOpenFilterSheet: (FilterSheetType) -> Unit = {},
    onCloseFilterSheet: () -> Unit = {},
    onSetDateRange: (Long?, Long?) -> Unit = { _, _ -> },
    onToggleCategorySelection: (String) -> Unit = {},
    onClearCategories: () -> Unit = {},
    onClearFilters: () -> Unit = {},
    onToggleCategoryExpanded: (String) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistics") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                uiState.project == null -> {
                    Text(
                        text = "Project not found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    val project = uiState.project
                    val stats = uiState.summaryStats
                    val categorySpending = uiState.categorySpending
                    val spendingOverTime = uiState.spendingOverTime
                    val filterState = uiState.filterState

                    val isFilteredAndEmpty = filterState.isFiltered && stats.transactionCount == 0

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        item {
                            Text(
                                text = project.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Filter Chips Control Row
                        item {
                            FilterBar(
                                filterState = filterState,
                                availableCategories = uiState.availableCategories,
                                onOpenDateFilter = { onOpenFilterSheet(FilterSheetType.DATE_RANGE) },
                                onOpenCategoryFilter = { onOpenFilterSheet(FilterSheetType.CATEGORY) },
                                onClearFilters = onClearFilters
                            )
                        }

                        if (isFilteredAndEmpty) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(56.dp),
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "No expenses match your filters",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Try adjusting or clearing your date range and category filters.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(onClick = onClearFilters) {
                                        Text("Clear Filters")
                                    }
                                }
                            }
                        } else if (stats.transactionCount == 0) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PieChart,
                                        contentDescription = null,
                                        modifier = Modifier.size(64.dp),
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "No statistics available",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Add expenses to ${project.name} to view spending summary and category breakdown.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            // Summary Section
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Summary",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SummaryCard(
                                            title = "Total Spent",
                                            value = MoneyUtils.formatAmount(stats.totalSpent, project.currency),
                                            icon = Icons.Default.AccountBalance,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SummaryCard(
                                            title = "Transactions",
                                            value = stats.transactionCount.toString(),
                                            icon = Icons.Default.Receipt,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SummaryCard(
                                            title = "Average Expense",
                                            value = MoneyUtils.formatAmount(stats.averageExpense, project.currency),
                                            icon = Icons.Default.Calculate,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SummaryCard(
                                            title = "Largest Expense",
                                            value = MoneyUtils.formatAmount(stats.largestExpense, project.currency),
                                            icon = Icons.Default.ArrowUpward,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // Spending Over Time Section
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Spending Over Time",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    TimeGroupingSelector(
                                        selectedGrouping = uiState.timeGrouping,
                                        onGroupingSelected = onSetTimeGrouping
                                    )

                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            SpendingOverTimeChart(
                                                points = spendingOverTime,
                                                grouping = uiState.timeGrouping,
                                                currencyCode = project.currency
                                            )
                                        }
                                    }
                                }
                            }

                            // Spending by Category Section
                            if (categorySpending.isNotEmpty()) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "Spending by Category",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                CategoryDonutChart(
                                                    categorySpending = categorySpending,
                                                    totalSpent = stats.totalSpent,
                                                    currencyCode = project.currency
                                                )
                                            }
                                        }
                                    }
                                }

                                items(
                                    items = categorySpending,
                                    key = { it.categoryId }
                                ) { item ->
                                    CategorySpendingRow(
                                        item = item,
                                        totalSpent = stats.totalSpent,
                                        currencyCode = project.currency,
                                        isExpanded = uiState.expandedCategoryIds.contains(item.categoryId),
                                        subcategorySpendingList = uiState.subcategorySpendingMap[item.categoryId],
                                        onToggleExpand = { onToggleCategoryExpanded(item.categoryId) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filter Bottom Sheets
            if (uiState.filterSheetType == FilterSheetType.DATE_RANGE) {
                DateRangeFilterSheet(
                    currentStartDate = uiState.filterState.startDate,
                    currentEndDate = uiState.filterState.endDate,
                    onDismiss = onCloseFilterSheet,
                    onApplyDateRange = { start, end ->
                        onSetDateRange(start, end)
                        onCloseFilterSheet()
                    }
                )
            } else if (uiState.filterSheetType == FilterSheetType.CATEGORY) {
                CategoryFilterSheet(
                    availableCategories = uiState.availableCategories,
                    selectedCategoryIds = uiState.filterState.selectedCategoryIds,
                    onDismiss = onCloseFilterSheet,
                    onToggleCategory = onToggleCategorySelection,
                    onClearCategories = onClearCategories,
                    onApply = onCloseFilterSheet
                )
            }
        }
    }
}

@Composable
fun FilterBar(
    filterState: StatisticsFilterState,
    availableCategories: List<Category>,
    onOpenDateFilter: () -> Unit,
    onOpenCategoryFilter: () -> Unit,
    onClearFilters: () -> Unit
) {
    val dateLabel = when {
        filterState.startDate != null && filterState.endDate != null -> {
            "${DateUtils.formatDate(filterState.startDate)} - ${DateUtils.formatDate(filterState.endDate)}"
        }
        filterState.startDate != null -> "From ${DateUtils.formatDate(filterState.startDate)}"
        filterState.endDate != null -> "Until ${DateUtils.formatDate(filterState.endDate)}"
        else -> "All Dates"
    }

    val categoryLabel = when {
        filterState.selectedCategoryIds.isEmpty() -> "All Categories"
        filterState.selectedCategoryIds.size == 1 -> {
            val catId = filterState.selectedCategoryIds.first()
            availableCategories.find { it.id == catId }?.name ?: "1 Category"
        }
        else -> "${filterState.selectedCategoryIds.size} Categories"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = filterState.startDate != null || filterState.endDate != null,
            onClick = onOpenDateFilter,
            label = { Text(dateLabel) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        FilterChip(
            selected = filterState.selectedCategoryIds.isNotEmpty(),
            onClick = onOpenCategoryFilter,
            label = { Text(categoryLabel) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        if (filterState.isFiltered) {
            FilterChip(
                selected = false,
                onClick = onClearFilters,
                label = { Text("Clear All") },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Clear filters",
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun TimeGroupingSelector(
    selectedGrouping: TimeGrouping,
    onGroupingSelected: (TimeGrouping) -> Unit
) {
    val options = TimeGrouping.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                onClick = { onGroupingSelected(option) },
                selected = selectedGrouping == option
            ) {
                Text(
                    text = option.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun SpendingOverTimeChart(
    points: List<SpendingOverTimePoint>,
    grouping: TimeGrouping,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No spending recorded in this period.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val maxSpent = remember(points) { points.maxOf { it.totalSpent }.coerceAtLeast(1L) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val barBackgroundColor = MaterialTheme.colorScheme.surfaceVariant

    val accessibilityText = remember(points, grouping, currencyCode) {
        "Spending over time grouped by ${grouping.name.lowercase()}: " + points.joinToString { p ->
            "${p.label}: ${MoneyUtils.formatAmount(p.totalSpent, currencyCode)}"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityText }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEach { point ->
                val fraction = point.totalSpent.toFloat() / maxSpent.toFloat()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.width(56.dp)
                ) {
                    Text(
                        text = MoneyUtils.formatAmount(point.totalSpent, currencyCode),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Canvas(
                        modifier = Modifier
                            .width(28.dp)
                            .height(140.dp)
                    ) {
                        val barHeight = (size.height * fraction).coerceAtLeast(4.dp.toPx())
                        val topLeftY = size.height - barHeight

                        // Background track
                        drawRoundRect(
                            color = barBackgroundColor,
                            size = size,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        // Active bar
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(0f, topLeftY),
                            size = Size(size.width, barHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangeFilterSheet(
    currentStartDate: Long?,
    currentEndDate: Long?,
    onDismiss: () -> Unit,
    onApplyDateRange: (Long?, Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomStartPicker by remember { mutableStateOf(false) }
    var showCustomEndPicker by remember { mutableStateOf(false) }

    var customStart by remember { mutableStateOf(currentStartDate) }
    var customEnd by remember { mutableStateOf(currentEndDate) }

    val todayEpochDay = remember { DateUtils.todayEpochDay() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Filter by Date Range",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Preset Quick Buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onApplyDateRange(null, null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("All Time")
                }

                OutlinedButton(
                    onClick = {
                        val start = todayEpochDay - 30
                        onApplyDateRange(start, todayEpochDay)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Last 30 Days")
                }

                OutlinedButton(
                    onClick = {
                        val start = todayEpochDay - 90
                        onApplyDateRange(start, todayEpochDay)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Last 90 Days")
                }

                OutlinedButton(
                    onClick = {
                        val start = todayEpochDay - 365
                        onApplyDateRange(start, todayEpochDay)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Last 365 Days")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Custom Range",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showCustomStartPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = customStart?.let { DateUtils.formatDate(it) } ?: "Start Date"
                    )
                }

                OutlinedButton(
                    onClick = { showCustomEndPicker = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = customEnd?.let { DateUtils.formatDate(it) } ?: "End Date"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    customStart = null
                    customEnd = null
                    onApplyDateRange(null, null)
                }) {
                    Text("Clear")
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(onClick = {
                    onApplyDateRange(customStart, customEnd)
                }) {
                    Text("Apply")
                }
            }
        }
    }

    if (showCustomStartPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = customStart?.let { DateUtils.epochDayToMillis(it) }
                ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showCustomStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        customStart = DateUtils.millisToEpochDay(millis)
                    }
                    showCustomStartPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomStartPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCustomEndPicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = customEnd?.let { DateUtils.epochDayToMillis(it) }
                ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showCustomEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        customEnd = DateUtils.millisToEpochDay(millis)
                    }
                    showCustomEndPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomEndPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryFilterSheet(
    availableCategories: List<Category>,
    selectedCategoryIds: Set<String>,
    onDismiss: () -> Unit,
    onToggleCategory: (String) -> Unit,
    onClearCategories: () -> Unit,
    onApply: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filter by Categories",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (selectedCategoryIds.isNotEmpty()) {
                    TextButton(onClick = onClearCategories) {
                        Text("Clear")
                    }
                }
            }

            if (availableCategories.isEmpty()) {
                Text(
                    text = "No categories available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableCategories.forEach { category ->
                        val isSelected = selectedCategoryIds.contains(category.id)
                        val iconVector = IconRegistry.getIcon(category.iconIdentifier)
                        val color = ColorPalette.parseColor(category.iconColor)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleCategory(category.id) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onToggleCategory(category.id) }
                            )

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onApply,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CategoryDonutChart(
    categorySpending: List<CategorySpending>,
    totalSpent: Long,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    if (totalSpent <= 0L || categorySpending.isEmpty()) return

    val chartSummary = remember(categorySpending, totalSpent, currencyCode) {
        "Donut chart showing category breakdown: " + categorySpending.joinToString { item ->
            "${item.categoryName}: ${MoneyUtils.formatAmount(item.totalSpent, currencyCode)}"
        }
    }

    val parsedColors = remember(categorySpending) {
        categorySpending.map { ColorPalette.parseColor(it.categoryColor) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = chartSummary },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.size(180.dp)
        ) {
            val strokeWidth = 32.dp.toPx()
            val outerRadius = size.minDimension / 2 - strokeWidth / 2
            val topLeft = Offset(
                (size.width - outerRadius * 2) / 2,
                (size.height - outerRadius * 2) / 2
            )
            val arcSize = Size(outerRadius * 2, outerRadius * 2)

            var startAngle = -90f
            val totalSpentFloat = totalSpent.toFloat()

            categorySpending.forEachIndexed { index, item ->
                val sweepAngle = (item.totalSpent.toFloat() / totalSpentFloat) * 360f
                val color = parsedColors[index]

                drawArc(
                    color = color,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    topLeft = topLeft,
                    size = arcSize
                )

                startAngle += sweepAngle
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Total Spent",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = MoneyUtils.formatAmount(totalSpent, currencyCode),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CategorySpendingRow(
    item: CategorySpending,
    totalSpent: Long,
    currencyCode: String,
    isExpanded: Boolean = false,
    subcategorySpendingList: List<SubcategorySpending>? = null,
    onToggleExpand: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val iconVector = IconRegistry.getIcon(item.categoryIcon)
    val color = ColorPalette.parseColor(item.categoryColor)
    val percentage = if (totalSpent > 0L) {
        ((item.totalSpent * 100) / totalSpent).toInt()
    } else {
        0
    }

    val displayName = buildString {
        append(item.categoryName)
        if (item.isArchived) append(" (Archived)")
    }

    val expandDescription = if (isExpanded) {
        "Collapse ${item.categoryName} breakdown"
    } else {
        "Expand ${item.categoryName} breakdown"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = expandDescription, onClick = onToggleExpand)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = displayName,
                            tint = color,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$percentage% of total",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = MoneyUtils.formatAmount(item.totalSpent, currencyCode),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.semantics {
                            contentDescription = expandDescription
                        }
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = expandDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    if (subcategorySpendingList.isNullOrEmpty()) {
                        Text(
                            text = "No subcategory details available",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp)
                        )
                    } else {
                        subcategorySpendingList.forEach { subItem ->
                            SubcategorySpendingRow(
                                subItem = subItem,
                                categoryTotalSpent = item.totalSpent,
                                categoryColor = item.categoryColor,
                                categoryIcon = item.categoryIcon,
                                currencyCode = currencyCode
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubcategorySpendingRow(
    subItem: SubcategorySpending,
    categoryTotalSpent: Long,
    categoryColor: String,
    categoryIcon: String,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val subIconVector = IconRegistry.getIcon(subItem.subcategoryIcon ?: categoryIcon)
    val subColor = ColorPalette.parseColor(subItem.subcategoryColor ?: categoryColor)

    val subPercentage = if (categoryTotalSpent > 0L) {
        ((subItem.totalSpent * 100) / categoryTotalSpent).toInt()
    } else {
        0
    }

    val displayName = buildString {
        append(subItem.subcategoryName)
        if (subItem.isArchived) append(" (Archived)")
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(subColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = subIconVector,
                    contentDescription = displayName,
                    tint = subColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$subPercentage% of category",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = MoneyUtils.formatAmount(subItem.totalSpent, currencyCode),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
