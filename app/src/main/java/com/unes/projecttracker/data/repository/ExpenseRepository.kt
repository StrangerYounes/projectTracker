package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.DailyTotal
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.PayeeSpending
import com.unes.projecttracker.data.model.ProjectSummaryStats
import com.unes.projecttracker.data.model.StatisticsFilterState
import com.unes.projecttracker.data.model.SubcategorySpending
import com.unes.projecttracker.data.model.toDomainModel
import com.unes.projecttracker.data.model.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Editable expense fields, shared by create and update. */
data class ExpenseInput(
    val amount: Long,
    val expenseDate: Long,
    val categoryId: String,
    val subcategoryId: String?,
    val note: String?,
    val payee: String? = null
)

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val clock: () -> Long = System::currentTimeMillis
) {

    fun getExpensesForProject(projectId: String): Flow<List<Expense>> =
        expenseDao.getExpensesForProject(projectId).map { entities -> entities.map { it.toDomainModel() } }

    fun getRecentCategoryIds(projectId: String, limit: Int = 6): Flow<List<String>> =
        expenseDao.getRecentCategoryIdsForProject(projectId, limit)

    fun getPayees(): Flow<List<String>> = expenseDao.getPayees()

    fun getCategoryUsage(): Flow<Map<String, Int>> =
        expenseDao.getCategoryUsage().map { list -> list.associate { it.id to it.count } }

    fun getSubcategoryUsage(): Flow<Map<String, Int>> =
        expenseDao.getSubcategoryUsage().map { list -> list.associate { it.id to it.count } }

    suspend fun createExpense(projectId: String, input: ExpenseInput): Expense {
        val now = clock()
        val entity = ExpenseEntity(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            amount = input.amount,
            expenseDate = input.expenseDate,
            categoryId = input.categoryId,
            subcategoryId = input.subcategoryId?.ifEmpty { null },
            note = input.note?.trim()?.ifEmpty { null },
            createdAt = now,
            updatedAt = now,
            payee = input.payee?.trim()?.ifEmpty { null }
        )
        expenseDao.insertExpense(entity)
        return entity.toDomainModel()
    }

    suspend fun updateExpense(id: String, input: ExpenseInput) {
        val existing = expenseDao.getExpenseByIdDirect(id) ?: return
        expenseDao.updateExpense(
            existing.copy(
                amount = input.amount,
                expenseDate = input.expenseDate,
                categoryId = input.categoryId,
                subcategoryId = input.subcategoryId?.ifEmpty { null },
                note = input.note?.trim()?.ifEmpty { null },
                payee = input.payee?.trim()?.ifEmpty { null },
                updatedAt = clock()
            )
        )
    }

    suspend fun deleteExpense(id: String) {
        expenseDao.deleteExpenseById(id)
    }

    /** Puts a deleted expense back exactly as it was (undo). */
    suspend fun restoreExpense(expense: Expense) {
        expenseDao.upsertExpense(expense.toEntity())
    }

    // region Statistics

    private val StatisticsFilterState.filterCategories get() = selectedCategoryIds.isNotEmpty()
    private val StatisticsFilterState.categoryList get() = selectedCategoryIds.toList()

    fun getSummaryStats(projectId: String, filter: StatisticsFilterState = StatisticsFilterState()): Flow<ProjectSummaryStats> =
        expenseDao.getSummaryStats(projectId, filter.startDate, filter.endDate, filter.filterCategories, filter.categoryList)
            .map { it.toDomainModel() }

    fun getCategorySpending(projectId: String, filter: StatisticsFilterState = StatisticsFilterState()): Flow<List<CategorySpending>> =
        expenseDao.getCategorySpending(projectId, filter.startDate, filter.endDate, filter.filterCategories, filter.categoryList)
            .map { list -> list.map { it.toDomainModel() } }

    fun getSubcategorySpending(projectId: String, categoryId: String, filter: StatisticsFilterState = StatisticsFilterState()): Flow<List<SubcategorySpending>> =
        expenseDao.getSubcategorySpending(projectId, categoryId, filter.startDate, filter.endDate)
            .map { list -> list.map { it.toDomainModel() } }

    fun getDailyTotals(projectId: String, filter: StatisticsFilterState = StatisticsFilterState()): Flow<List<DailyTotal>> =
        expenseDao.getDailyTotals(projectId, filter.startDate, filter.endDate, filter.filterCategories, filter.categoryList)
            .map { list -> list.map { it.toDomainModel() } }

    fun getTopPayees(projectId: String, filter: StatisticsFilterState = StatisticsFilterState(), limit: Int = 5): Flow<List<PayeeSpending>> =
        expenseDao.getTopPayees(projectId, filter.startDate, filter.endDate, filter.filterCategories, filter.categoryList, limit)
            .map { list -> list.map { it.toDomainModel() } }

    fun getLargestExpenses(projectId: String, filter: StatisticsFilterState = StatisticsFilterState(), limit: Int = 5): Flow<List<Expense>> =
        expenseDao.getLargestExpenses(projectId, filter.startDate, filter.endDate, filter.filterCategories, filter.categoryList, limit)
            .map { list -> list.map { it.toDomainModel() } }

    // endregion
}
