package com.unes.projecttracker.data.local

data class ProjectSummaryStatsEntity(
    val totalSpent: Long,
    val count: Int,
    val maxExpense: Long
)

data class CategorySpendingEntity(
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
    val categoryIsArchived: Boolean,
    val totalSpent: Long
)

data class SubcategorySpendingEntity(
    val subcategoryId: String?,
    val subcategoryName: String?,
    val subcategoryIcon: String?,
    val subcategoryColor: String?,
    val subcategoryIsArchived: Boolean,
    val totalSpent: Long
)

data class SpendingOverTimeEntity(
    val periodKey: String,
    val minEpochDay: Long,
    val totalSpent: Long
)

