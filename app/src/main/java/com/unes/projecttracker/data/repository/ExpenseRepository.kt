package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.ProjectSummaryStats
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

    fun getSummaryStatsForProject(projectId: String): Flow<ProjectSummaryStats> {
        return expenseDao.getSummaryStatsForProject(projectId).map { entity ->
            entity.toDomainModel()
        }
    }

    fun getCategorySpendingForProject(projectId: String): Flow<List<CategorySpending>> {
        return expenseDao.getCategorySpendingForProject(projectId).map { entities ->
            entities.map { it.toDomainModel() }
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
}
