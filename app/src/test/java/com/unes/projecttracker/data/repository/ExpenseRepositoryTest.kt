package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpenseRepositoryTest {

    private val fakeExpenseDao = object : ExpenseDao {
        var totalSpent: Long? = 500L
        var summaryStatsEntity = ProjectSummaryStatsEntity(totalSpent = 3000L, count = 3, maxExpense = 1500L)
        var categorySpendingList = listOf(
            CategorySpendingEntity("c1", "Materials", "construction", "#FF6200EE", false, 2000L),
            CategorySpendingEntity("c2", "Labor", "group", "#FF3700B3", true, 1000L)
        )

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

        override fun getSummaryStatsForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<ProjectSummaryStatsEntity> = flowOf(summaryStatsEntity)

        override suspend fun getSummaryStatsForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): ProjectSummaryStatsEntity = summaryStatsEntity

        override fun getCategorySpendingForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<CategorySpendingEntity>> = flowOf(categorySpendingList)

        override suspend fun getCategorySpendingForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<CategorySpendingEntity> = categorySpendingList

        override fun getSubcategorySpendingForCategory(
            projectId: String,
            categoryId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<com.unes.projecttracker.data.local.SubcategorySpendingEntity>> = flowOf(emptyList())

        override suspend fun getSubcategorySpendingForCategoryDirect(
            projectId: String,
            categoryId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<com.unes.projecttracker.data.local.SubcategorySpendingEntity> = emptyList()

        override fun getSpendingByDayForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<com.unes.projecttracker.data.local.SpendingOverTimeEntity>> = flowOf(emptyList())

        override suspend fun getSpendingByDayForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<com.unes.projecttracker.data.local.SpendingOverTimeEntity> = emptyList()

        override fun getSpendingByWeekForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<com.unes.projecttracker.data.local.SpendingOverTimeEntity>> = flowOf(emptyList())

        override suspend fun getSpendingByWeekForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<com.unes.projecttracker.data.local.SpendingOverTimeEntity> = emptyList()

        override fun getSpendingByMonthForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<com.unes.projecttracker.data.local.SpendingOverTimeEntity>> = flowOf(emptyList())

        override suspend fun getSpendingByMonthForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<com.unes.projecttracker.data.local.SpendingOverTimeEntity> = emptyList()

        override fun getSpendingByYearForProject(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): Flow<List<com.unes.projecttracker.data.local.SpendingOverTimeEntity>> = flowOf(emptyList())

        override suspend fun getSpendingByYearForProjectDirect(
            projectId: String,
            startDate: Long?,
            endDate: Long?,
            filterCategories: Boolean,
            categoryIds: List<String>
        ): List<com.unes.projecttracker.data.local.SpendingOverTimeEntity> = emptyList()

        var recentCategoryIdsResult: List<String> = emptyList()
        override suspend fun getRecentCategoryIdsForProjectDirect(projectId: String, limit: Int): List<String> {
            return recentCategoryIdsResult
        }
    }

    private val repository = ExpenseRepository(fakeExpenseDao)

    @Test
    fun getRecentCategoryIdsForProject_returnsCorrectIds() = runTest {
        fakeExpenseDao.recentCategoryIdsResult = listOf("c1", "c2", "c3")
        val ids = repository.getRecentCategoryIdsForProject("project-1", 5)
        assertEquals(listOf("c1", "c2", "c3"), ids)
    }

    @Test
    fun getRecentCategoryIdsForProject_handlesFewerThanTwo() = runTest {
        fakeExpenseDao.recentCategoryIdsResult = listOf("c1")
        val ids = repository.getRecentCategoryIdsForProject("project-1", 5)
        assertEquals(1, ids.size)
        assertEquals(listOf("c1"), ids)
    }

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

    @Test
    fun getSummaryStatsForProject_calculatesAverageCorrectly() = runTest {
        fakeExpenseDao.summaryStatsEntity = ProjectSummaryStatsEntity(totalSpent = 3000L, count = 3, maxExpense = 1500L)
        val stats = repository.getSummaryStatsForProject("project-1").first()

        assertEquals(3000L, stats.totalSpent)
        assertEquals(3, stats.transactionCount)
        assertEquals(1000L, stats.averageExpense) // 3000 / 3
        assertEquals(1500L, stats.largestExpense)
    }

    @Test
    fun getCategorySpendingForProject_mapsEntitiesToDomainModels() = runTest {
        val categorySpending = repository.getCategorySpendingForProject("project-1").first()

        assertEquals(2, categorySpending.size)
        assertEquals("Materials", categorySpending[0].categoryName)
        assertEquals(2000L, categorySpending[0].totalSpent)
        assertEquals(false, categorySpending[0].isArchived)

        assertEquals("Labor", categorySpending[1].categoryName)
        assertEquals(1000L, categorySpending[1].totalSpent)
        assertEquals(true, categorySpending[1].isArchived)
    }
}
