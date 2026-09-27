package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import com.unes.projecttracker.data.local.SpendingOverTimeEntity
import com.unes.projecttracker.data.local.SubcategorySpendingEntity
import com.unes.projecttracker.ui.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class TimeGrouping {
    DAY,
    WEEK,
    MONTH,
    YEAR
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
    val largestExpense: Long = 0L
)

data class CategorySpending(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
    val isArchived: Boolean,
    val totalSpent: Long
)

data class SubcategorySpending(
    val subcategoryId: String?,
    val subcategoryName: String,
    val subcategoryIcon: String?,
    val subcategoryColor: String?,
    val isArchived: Boolean,
    val totalSpent: Long
)

data class SpendingOverTimePoint(
    val periodKey: String,
    val label: String,
    val totalSpent: Long,
    val minEpochDay: Long
)

fun ProjectSummaryStatsEntity.toDomainModel(): ProjectSummaryStats {
    val avg = if (count > 0) totalSpent / count else 0L
    return ProjectSummaryStats(
        totalSpent = totalSpent,
        transactionCount = count,
        averageExpense = avg,
        largestExpense = maxExpense
    )
}

fun CategorySpendingEntity.toDomainModel(): CategorySpending = CategorySpending(
    categoryId = categoryId,
    categoryName = categoryName,
    categoryIcon = categoryIcon,
    categoryColor = categoryColor,
    isArchived = categoryIsArchived,
    totalSpent = totalSpent
)

fun SubcategorySpendingEntity.toDomainModel(): SubcategorySpending = SubcategorySpending(
    subcategoryId = subcategoryId,
    subcategoryName = if (subcategoryId == null) "No subcategory" else (subcategoryName ?: "Unknown Subcategory"),
    subcategoryIcon = subcategoryIcon,
    subcategoryColor = subcategoryColor,
    isArchived = subcategoryIsArchived,
    totalSpent = totalSpent
)

fun SpendingOverTimeEntity.toDomainModel(grouping: TimeGrouping): SpendingOverTimePoint {
    val label = when (grouping) {
        TimeGrouping.DAY -> {
            DateUtils.formatDate(minEpochDay)
        }
        TimeGrouping.WEEK -> {
            val parts = periodKey.split("-")
            if (parts.size == 2) {
                "W${parts[1]}, ${parts[0]}"
            } else {
                periodKey
            }
        }
        TimeGrouping.MONTH -> {
            val millis = DateUtils.epochDayToMillis(minEpochDay)
            val sdf = SimpleDateFormat("MMM yyyy", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.format(Date(millis))
        }
        TimeGrouping.YEAR -> {
            periodKey
        }
    }
    return SpendingOverTimePoint(
        periodKey = periodKey,
        label = label,
        totalSpent = totalSpent,
        minEpochDay = minEpochDay
    )
}

