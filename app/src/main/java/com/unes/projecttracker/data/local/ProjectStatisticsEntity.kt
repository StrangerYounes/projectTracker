package com.unes.projecttracker.data.local

import androidx.room.Embedded

data class ProjectSummaryStatsEntity(
    val totalSpent: Long,
    val count: Int,
    val maxExpense: Long,
    val firstDay: Long?,
    val lastDay: Long?
)

data class CategorySpendingEntity(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
    val categoryIsArchived: Boolean,
    val totalSpent: Long,
    val count: Int
)

data class SubcategorySpendingEntity(
    val subcategoryId: String?,
    val subcategoryName: String?,
    val subcategoryIcon: String?,
    val subcategoryColor: String?,
    val subcategoryIsArchived: Boolean,
    val totalSpent: Long
)

data class DailyTotalEntity(
    val epochDay: Long,
    val totalSpent: Long
)

data class PayeeSpendingEntity(
    val payee: String,
    val totalSpent: Long,
    val count: Int
)

data class ProjectOverviewEntity(
    @Embedded
    val project: ProjectEntity,
    val totalSpent: Long,
    val expenseCount: Int,
    val lastExpenseDay: Long?,
    val spentThisMonth: Long,
    val lastActivity: Long
)

data class UsageCountEntity(
    val id: String,
    val count: Int
)

data class ExpenseExportRow(
    val expenseDate: Long,
    val projectName: String,
    val currency: String,
    val categoryName: String?,
    val subcategoryName: String?,
    val payee: String?,
    val note: String?,
    val amount: Long,
    // Ids, so the export can look up the estimates the expense falls under.
    val projectId: String = "",
    val categoryId: String? = null,
    val subcategoryId: String? = null
)
