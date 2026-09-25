package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity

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
