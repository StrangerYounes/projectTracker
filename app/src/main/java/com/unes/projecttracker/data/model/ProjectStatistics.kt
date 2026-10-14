package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.DailyTotalEntity
import com.unes.projecttracker.data.local.PayeeSpendingEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import com.unes.projecttracker.data.local.SubcategorySpendingEntity
import com.unes.projecttracker.ui.util.DateUtils

enum class TimeGrouping(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year")
}

data class StatisticsFilterState(
    val startDate: Long? = null,
    val endDate: Long? = null,
    val selectedCategoryIds: Set<String> = emptySet()
) {
    val isFiltered: Boolean
        get() = startDate != null || endDate != null || selectedCategoryIds.isNotEmpty()
}

data class ProjectSummaryStats(
    val totalSpent: Long = 0L,
    val transactionCount: Int = 0,
    val averageExpense: Long = 0L,
    val largestExpense: Long = 0L,
    val firstDay: Long? = null,
    val lastDay: Long? = null
)

data class CategorySpending(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
    val isArchived: Boolean,
    val totalSpent: Long,
    val count: Int = 0
)

data class SubcategorySpending(
    val subcategoryId: String?,
    val subcategoryName: String,
    val subcategoryIcon: String?,
    val subcategoryColor: String?,
    val isArchived: Boolean,
    val totalSpent: Long
)

data class PayeeSpending(
    val payee: String,
    val totalSpent: Long,
    val count: Int
)

data class DailyTotal(val epochDay: Long, val totalSpent: Long)

data class SpendingBucket(
    val startDay: Long,
    val label: String,
    val totalSpent: Long
)

fun ProjectSummaryStatsEntity.toDomainModel(): ProjectSummaryStats = ProjectSummaryStats(
    totalSpent = totalSpent,
    transactionCount = count,
    averageExpense = if (count > 0) totalSpent / count else 0L,
    largestExpense = maxExpense,
    firstDay = firstDay,
    lastDay = lastDay
)

fun CategorySpendingEntity.toDomainModel(): CategorySpending = CategorySpending(
    categoryId = categoryId,
    categoryName = categoryName,
    categoryIcon = categoryIcon,
    categoryColor = categoryColor,
    isArchived = categoryIsArchived,
    totalSpent = totalSpent,
    count = count
)

fun SubcategorySpendingEntity.toDomainModel(): SubcategorySpending = SubcategorySpending(
    subcategoryId = subcategoryId,
    subcategoryName = if (subcategoryId == null) "No subcategory" else (subcategoryName ?: "Unknown subcategory"),
    subcategoryIcon = subcategoryIcon,
    subcategoryColor = subcategoryColor,
    isArchived = subcategoryIsArchived,
    totalSpent = totalSpent
)

fun PayeeSpendingEntity.toDomainModel() = PayeeSpending(payee, totalSpent, count)

fun DailyTotalEntity.toDomainModel() = DailyTotal(epochDay, totalSpent)

object SpendingBuckets {
    /** Upper bound so a multi-year range grouped by day stays drawable. */
    const val MAX_BUCKETS = 400

    fun bucketStart(day: Long, grouping: TimeGrouping): Long = when (grouping) {
        TimeGrouping.DAY -> day
        TimeGrouping.WEEK -> DateUtils.weekStart(day)
        TimeGrouping.MONTH -> DateUtils.monthStart(day)
        TimeGrouping.YEAR -> DateUtils.yearStart(day)
    }

    private fun nextBucket(start: Long, grouping: TimeGrouping): Long = when (grouping) {
        TimeGrouping.DAY -> start + 1
        TimeGrouping.WEEK -> start + 7
        TimeGrouping.MONTH -> DateUtils.addMonths(start, 1)
        TimeGrouping.YEAR -> DateUtils.addYears(start, 1)
    }

    fun label(start: Long, grouping: TimeGrouping): String = when (grouping) {
        TimeGrouping.DAY, TimeGrouping.WEEK -> DateUtils.formatShortDate(start)
        TimeGrouping.MONTH -> DateUtils.formatShortMonthYear(start)
        TimeGrouping.YEAR -> DateUtils.year(start).toString()
    }

    /**
     * Groups daily totals into contiguous buckets, filling gaps with zero so the chart
     * shows quiet periods honestly. When [rangeStart]/[rangeEnd] are given the series
     * spans the whole range, otherwise it spans first to last expense.
     */
    fun build(
        daily: List<DailyTotal>,
        grouping: TimeGrouping,
        rangeStart: Long? = null,
        rangeEnd: Long? = null
    ): List<SpendingBucket> {
        if (daily.isEmpty()) return emptyList()
        val first = bucketStart(rangeStart ?: daily.first().epochDay, grouping)
        val last = bucketStart(rangeEnd ?: daily.last().epochDay, grouping)
        val totals = HashMap<Long, Long>()
        for (d in daily) {
            val key = bucketStart(d.epochDay, grouping)
            totals[key] = (totals[key] ?: 0L) + d.totalSpent
        }
        val result = ArrayList<SpendingBucket>()
        var cursor = first
        while (cursor <= last) {
            result += SpendingBucket(cursor, label(cursor, grouping), totals[cursor] ?: 0L)
            cursor = nextBucket(cursor, grouping)
        }
        return if (result.size > MAX_BUCKETS) result.takeLast(MAX_BUCKETS) else result
    }

    /** Running total per day with spending, for burn-up charts. */
    fun cumulative(daily: List<DailyTotal>): List<DailyTotal> {
        var running = 0L
        return daily.map { d ->
            running += d.totalSpent
            DailyTotal(d.epochDay, running)
        }
    }
}
