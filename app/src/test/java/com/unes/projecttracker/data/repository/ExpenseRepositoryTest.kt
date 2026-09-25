package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseRepositoryTest {

    private val fakeExpenseDao = object : ExpenseDao {
        var totalSpent: Long? = 500L
        override fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>> = flowOf(emptyList())
        override fun getExpenseById(id: String): Flow<ExpenseEntity?> = flowOf(null)
        override suspend fun getExpenseByIdDirect(id: String): ExpenseEntity? = null
        override suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity> = emptyList()
        override suspend fun getAllExpensesDirect(): List<ExpenseEntity> = emptyList()
        override suspend fun insertExpense(expense: ExpenseEntity) {}
        override suspend fun updateExpense(expense: ExpenseEntity) {}
        override suspend fun deleteExpense(expense: ExpenseEntity) {}
        override suspend fun deleteExpenseById(id: String) {}
        override fun getTotalSpentForProject(projectId: String): Flow<Long?> = flowOf(totalSpent)
    }

    private val repository = ExpenseRepository(fakeExpenseDao)

    @Test
    fun getTotalSpentForProject_returnsCorrectSum() = runTest {
        fakeExpenseDao.totalSpent = 500L
        val total = repository.getTotalSpentForProject("project-1").first()
        assertEquals(500L, total)
    }

    @Test
    fun getTotalSpentForProject_returnsZeroWhenNull() = runTest {
        fakeExpenseDao.totalSpent = null
        val total = repository.getTotalSpentForProject("project-1").first()
        assertEquals(0L, total)
    }
}
