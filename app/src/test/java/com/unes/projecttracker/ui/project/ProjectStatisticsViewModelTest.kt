package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.FakeProjectDao
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class FakeStatisticsExpenseDao : ExpenseDao {
    var summaryStats = ProjectSummaryStatsEntity(totalSpent = 3900L, count = 3, maxExpense = 2000L)
    var categorySpending = listOf(
        CategorySpendingEntity("c1", "Materials", "construction", "#FF6200EE", false, 3000L),
        CategorySpendingEntity("c2", "Labor", "group", "#FF3700B3", true, 900L)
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
    override fun getTotalSpentForProject(projectId: String): Flow<Long?> = flowOf(summaryStats.totalSpent)

    override fun getSummaryStatsForProject(projectId: String): Flow<ProjectSummaryStatsEntity> = flowOf(summaryStats)
    override suspend fun getSummaryStatsForProjectDirect(projectId: String): ProjectSummaryStatsEntity = summaryStats
    override fun getCategorySpendingForProject(projectId: String): Flow<List<CategorySpendingEntity>> = flowOf(categorySpending)
    override suspend fun getCategorySpendingForProjectDirect(projectId: String): List<CategorySpendingEntity> = categorySpending
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectStatisticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeProjectDao: FakeProjectDao
    private lateinit var fakeExpenseDao: FakeStatisticsExpenseDao
    private lateinit var projectRepository: ProjectRepository
    private lateinit var expenseRepository: ExpenseRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeProjectDao = FakeProjectDao()
        fakeExpenseDao = FakeStatisticsExpenseDao()
        projectRepository = ProjectRepository(fakeProjectDao)
        expenseRepository = ExpenseRepository(fakeExpenseDao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_combinesProjectAndStatisticsData() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "House Renovation", "Full kitchen remodel", "USD", now, now)
        fakeProjectDao.insertProject(project)

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertFalse(uiState.isLoading)
        assertEquals("p1", uiState.project?.id)
        assertEquals("House Renovation", uiState.project?.name)

        assertEquals(3900L, uiState.summaryStats.totalSpent)
        assertEquals(3, uiState.summaryStats.transactionCount)
        assertEquals(1300L, uiState.summaryStats.averageExpense) // 3900 / 3
        assertEquals(2000L, uiState.summaryStats.largestExpense)

        assertEquals(2, uiState.categorySpending.size)
        assertEquals("Materials", uiState.categorySpending[0].categoryName)
        assertEquals(3000L, uiState.categorySpending[0].totalSpent)
        assertEquals("Labor", uiState.categorySpending[1].categoryName)
        assertEquals(true, uiState.categorySpending[1].isArchived)
    }
}
