package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.ProjectSummaryStats
import com.unes.projecttracker.data.model.SpendingOverTimePoint
import com.unes.projecttracker.data.model.SubcategorySpending
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.data.model.toDomainModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    fun getExpensesForProject(projectId: String): Flow<List<Expense>> {
        return expenseDao.getExpensesForProject(projectId).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    fun getTotalSpentForProject(projectId: String): Flow<Long> {
        return expenseDao.getTotalSpentForProject(projectId).map { sum ->
            sum ?: 0L
        }
    }

    fun getSummaryStatsForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        categoryIds: Set<String>? = null
    ): Flow<ProjectSummaryStats> {
        val filterCategories = !categoryIds.isNullOrEmpty()
        val catList = categoryIds?.toList() ?: emptyList()
        return expenseDao.getSummaryStatsForProject(
            projectId = projectId,
            startDate = startDate,
            endDate = endDate,
            filterCategories = filterCategories,
            categoryIds = catList
        ).map { entity ->
            entity.toDomainModel()
        }
    }

    fun getCategorySpendingForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        categoryIds: Set<String>? = null
    ): Flow<List<CategorySpending>> {
        val filterCategories = !categoryIds.isNullOrEmpty()
        val catList = categoryIds?.toList() ?: emptyList()
        return expenseDao.getCategorySpendingForProject(
            projectId = projectId,
            startDate = startDate,
            endDate = endDate,
            filterCategories = filterCategories,
            categoryIds = catList
        ).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    fun getSubcategorySpendingForCategory(
        projectId: String,
        categoryId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        categoryIds: Set<String>? = null
    ): Flow<List<SubcategorySpending>> {
        val filterCategories = !categoryIds.isNullOrEmpty()
        val catList = categoryIds?.toList() ?: emptyList()
        return expenseDao.getSubcategorySpendingForCategory(
            projectId = projectId,
            categoryId = categoryId,
            startDate = startDate,
            endDate = endDate,
            filterCategories = filterCategories,
            categoryIds = catList
        ).map { entities ->
            entities.map { it.toDomainModel() }
        }
    }

    fun getSpendingOverTimeForProject(
        projectId: String,
        grouping: TimeGrouping,
        startDate: Long? = null,
        endDate: Long? = null,
        categoryIds: Set<String>? = null
    ): Flow<List<SpendingOverTimePoint>> {
        val filterCategories = !categoryIds.isNullOrEmpty()
        val catList = categoryIds?.toList() ?: emptyList()
        val flow = when (grouping) {
            TimeGrouping.DAY -> expenseDao.getSpendingByDayForProject(
                projectId = projectId,
                startDate = startDate,
                endDate = endDate,
                filterCategories = filterCategories,
                categoryIds = catList
            )
            TimeGrouping.WEEK -> expenseDao.getSpendingByWeekForProject(
                projectId = projectId,
                startDate = startDate,
                endDate = endDate,
                filterCategories = filterCategories,
                categoryIds = catList
            )
            TimeGrouping.MONTH -> expenseDao.getSpendingByMonthForProject(
                projectId = projectId,
                startDate = startDate,
                endDate = endDate,
                filterCategories = filterCategories,
                categoryIds = catList
            )
            TimeGrouping.YEAR -> expenseDao.getSpendingByYearForProject(
                projectId = projectId,
                startDate = startDate,
                endDate = endDate,
                filterCategories = filterCategories,
                categoryIds = catList
            )
        }
        return flow.map { entities ->
            entities.map { it.toDomainModel(grouping) }
        }
    }

    fun getExpense(id: String): Flow<Expense?> {
        return expenseDao.getExpenseById(id).map { entity ->
            entity?.toDomainModel()
        }
    }

    suspend fun createExpense(
        projectId: String,
        amount: Long,
        expenseDate: Long,
        categoryId: String,
        subcategoryId: String?,
        note: String?
    ): Expense {
        val now = System.currentTimeMillis()
        val expenseEntity = ExpenseEntity(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            amount = amount,
            expenseDate = expenseDate,
            categoryId = categoryId,
            subcategoryId = subcategoryId?.ifEmpty { null },
            note = note?.trim()?.ifEmpty { null },
            createdAt = now,
            updatedAt = now
        )
        expenseDao.insertExpense(expenseEntity)
        return expenseEntity.toDomainModel()
    }

    suspend fun updateExpense(
        id: String,
        amount: Long,
        expenseDate: Long,
        categoryId: String,
        subcategoryId: String?,
        note: String?
    ) {
        val existing = expenseDao.getExpenseByIdDirect(id) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            amount = amount,
            expenseDate = expenseDate,
            categoryId = categoryId,
            subcategoryId = subcategoryId?.ifEmpty { null },
            note = note?.trim()?.ifEmpty { null },
            updatedAt = now
        )
        expenseDao.updateExpense(updated)
    }

    suspend fun deleteExpense(id: String) {
        expenseDao.deleteExpenseById(id)
    }

    suspend fun getRecentCategoryIdsForProject(projectId: String, limit: Int = 5): List<String> {
        return expenseDao.getRecentCategoryIdsForProjectDirect(projectId, limit)
    }

    fun getRecentCategoryIdsForProjectFlow(projectId: String, limit: Int = 5): Flow<List<String>> {
        return expenseDao.getExpensesForProject(projectId).map {
            expenseDao.getRecentCategoryIdsForProjectDirect(projectId, limit)
        }
    }
}
