package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import com.unes.projecttracker.data.local.SpendingOverTimeEntity
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.FakeCategoryDao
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeStatisticsExpenseDao : ExpenseDao {
    var summaryStats = ProjectSummaryStatsEntity(totalSpent = 3900L, count = 3, maxExpense = 2000L)
    var categorySpending = listOf(
        CategorySpendingEntity("c1", "Materials", "construction", "#FF6200EE", false, 3000L),
        CategorySpendingEntity("c2", "Labor", "group", "#FF3700B3", true, 900L)
    )
    var spendingOverTimeList = listOf(
        SpendingOverTimeEntity("2026-09", 20722L, 3900L)
    )
    var expensesFlow = kotlinx.coroutines.flow.MutableStateFlow<List<ExpenseEntity>>(emptyList())

    override fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>> = expensesFlow
    override fun getExpenseById(id: String): Flow<ExpenseEntity?> = flowOf(null)
    override suspend fun getExpenseByIdDirect(id: String): ExpenseEntity? = null
    override suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity> = emptyList()
    override suspend fun getAllExpensesDirect(): List<ExpenseEntity> = emptyList()
    override suspend fun getRecentCategoryIdsForProjectDirect(projectId: String, limit: Int): List<String> = emptyList()
    override suspend fun insertExpense(expense: ExpenseEntity) {}
    override suspend fun updateExpense(expense: ExpenseEntity) {}
    override suspend fun deleteExpense(expense: ExpenseEntity) {}
    override suspend fun deleteExpenseById(id: String) {}
    override fun getTotalSpentForProject(projectId: String): Flow<Long?> = flowOf(summaryStats.totalSpent)

    override fun getSummaryStatsForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<ProjectSummaryStatsEntity> = flowOf(summaryStats)

    override suspend fun getSummaryStatsForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): ProjectSummaryStatsEntity = summaryStats

    override fun getCategorySpendingForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<CategorySpendingEntity>> = flowOf(categorySpending)

    override suspend fun getCategorySpendingForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<CategorySpendingEntity> = categorySpending

    override fun getSubcategorySpendingForCategory(
        projectId: String,
        categoryId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<com.unes.projecttracker.data.local.SubcategorySpendingEntity>> = flowOf(
        listOf(
            com.unes.projecttracker.data.local.SubcategorySpendingEntity("sub1", "Sub1", "wrench", "#FF0000", false, 3000L)
        )
    )

    override suspend fun getSubcategorySpendingForCategoryDirect(
        projectId: String,
        categoryId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<com.unes.projecttracker.data.local.SubcategorySpendingEntity> = listOf(
        com.unes.projecttracker.data.local.SubcategorySpendingEntity("sub1", "Sub1", "wrench", "#FF0000", false, 3000L)
    )

    override fun getSpendingByDayForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<SpendingOverTimeEntity>> = flowOf(spendingOverTimeList)

    override suspend fun getSpendingByDayForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<SpendingOverTimeEntity> = spendingOverTimeList

    override fun getSpendingByWeekForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<SpendingOverTimeEntity>> = flowOf(spendingOverTimeList)

    override suspend fun getSpendingByWeekForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<SpendingOverTimeEntity> = spendingOverTimeList

    override fun getSpendingByMonthForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<SpendingOverTimeEntity>> = flowOf(spendingOverTimeList)

    override suspend fun getSpendingByMonthForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<SpendingOverTimeEntity> = spendingOverTimeList

    override fun getSpendingByYearForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<SpendingOverTimeEntity>> = flowOf(spendingOverTimeList)

    override suspend fun getSpendingByYearForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<SpendingOverTimeEntity> = spendingOverTimeList
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectStatisticsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeProjectDao: FakeProjectDao
    private lateinit var fakeExpenseDao: FakeStatisticsExpenseDao
    private lateinit var fakeCategoryDao: FakeCategoryDao
    private lateinit var projectRepository: ProjectRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var categoryRepository: CategoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeProjectDao = FakeProjectDao()
        fakeExpenseDao = FakeStatisticsExpenseDao()
        fakeCategoryDao = FakeCategoryDao()
        projectRepository = ProjectRepository(fakeProjectDao)
        expenseRepository = ExpenseRepository(fakeExpenseDao)
        categoryRepository = CategoryRepository(fakeCategoryDao)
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

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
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

    @Test
    fun setTimeGrouping_updatesState() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "House Renovation", null, "USD", now, now)
        fakeProjectDao.insertProject(project)

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(TimeGrouping.MONTH, viewModel.uiState.value.timeGrouping)

        viewModel.setTimeGrouping(TimeGrouping.DAY)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(TimeGrouping.DAY, viewModel.uiState.value.timeGrouping)
    }

    @Test
    fun dateRangeAndCategoryFiltering_updatesStateAndClears() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "House Renovation", null, "USD", now, now)
        fakeProjectDao.insertProject(project)

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.filterState.isFiltered)

        viewModel.setDateRange(20000L, 20100L)
        viewModel.toggleCategorySelection("c1")
        testDispatcher.scheduler.advanceUntilIdle()

        val filteredState = viewModel.uiState.value.filterState
        assertTrue(filteredState.isFiltered)
        assertEquals(20000L, filteredState.startDate)
        assertEquals(20100L, filteredState.endDate)
        assertTrue(filteredState.selectedCategoryIds.contains("c1"))

        viewModel.clearFilters()
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.filterState.isFiltered)
    }

    @Test
    fun filterSheetType_opensAndCloses() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "House Renovation", null, "USD", now, now)
        fakeProjectDao.insertProject(project)

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.filterSheetType)

        viewModel.openFilterSheet(FilterSheetType.DATE_RANGE)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(FilterSheetType.DATE_RANGE, viewModel.uiState.value.filterSheetType)

        viewModel.closeFilterSheet()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.filterSheetType)
    }

    @Test
    fun availableCategories_containsUniqueCategoriesWithMultipleExpensesAndSubcategories() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Renovation", null, "USD", now, now)
        fakeProjectDao.insertProject(project)

        // Category 1: Active "Electrical" with 2 subcategories
        val catElectrical = com.unes.projecttracker.data.local.CategoryEntity("cat_elec", "Electrical", "bolt", "#FF0000", now, now, isArchived = false)
        fakeCategoryDao.insertCategory(catElectrical)
        fakeCategoryDao.insertSubcategory(
            com.unes.projecttracker.data.local.SubcategoryEntity("sub1", "cat_elec", "Wiring", "wire", "#FF0000", now, now, false)
        )
        fakeCategoryDao.insertSubcategory(
            com.unes.projecttracker.data.local.SubcategoryEntity("sub2", "cat_elec", "Outlets", "outlet", "#FF0000", now, now, false)
        )

        // Category 2: Archived "Labor" referenced by expense
        val catLabor = com.unes.projecttracker.data.local.CategoryEntity("cat_labor", "Labor", "person", "#00FF00", now, now, isArchived = true)
        fakeCategoryDao.insertCategory(catLabor)

        // Category 3: Archived "Old Category" NOT referenced by any expense
        val catUnused = com.unes.projecttracker.data.local.CategoryEntity("cat_unused", "Old Category", "icon", "#0000FF", now, now, isArchived = true)
        fakeCategoryDao.insertCategory(catUnused)

        // Multiple expenses for Electrical (4 expenses across sub1, sub2, and null)
        val expenses = listOf(
            ExpenseEntity("e1", "p1", 100L, now, "cat_elec", "sub1", "Wiring 1", now, now),
            ExpenseEntity("e2", "p1", 150L, now, "cat_elec", "sub1", "Wiring 2", now, now),
            ExpenseEntity("e3", "p1", 200L, now, "cat_elec", "sub2", "Outlets 1", now, now),
            ExpenseEntity("e4", "p1", 250L, now, "cat_elec", null, "General Electrical", now, now),
            ExpenseEntity("e5", "p1", 300L, now, "cat_labor", null, "Labor Work", now, now)
        )
        fakeExpenseDao.expensesFlow.value = expenses

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        val availableCategories = viewModel.uiState.value.availableCategories

        // Assert Electrical appears EXACTLY ONCE despite 4 expenses and 2 subcategories
        assertEquals(1, availableCategories.count { it.id == "cat_elec" })
        assertEquals(1, availableCategories.count { it.name == "Electrical" })

        // Assert archived category referenced by expense appears EXACTLY ONCE
        assertEquals(1, availableCategories.count { it.id == "cat_labor" })

        // Assert unused archived category does NOT appear
        assertEquals(0, availableCategories.count { it.id == "cat_unused" })
    }

    @Test
    fun toggleCategoryExpanded_loadsSubcategoryBreakdownLazily() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Renovation", null, "USD", now, now)
        fakeProjectDao.insertProject(project)

        val viewModel = ProjectStatisticsViewModel("p1", projectRepository, expenseRepository, categoryRepository)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.expandedCategoryIds.isEmpty())
        assertTrue(viewModel.uiState.value.subcategorySpendingMap.isEmpty())

        viewModel.toggleCategoryExpanded("c1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.expandedCategoryIds.contains("c1"))
        assertTrue(viewModel.uiState.value.subcategorySpendingMap.containsKey("c1"))
        assertEquals(1, viewModel.uiState.value.subcategorySpendingMap["c1"]?.size)
        assertEquals("Sub1", viewModel.uiState.value.subcategorySpendingMap["c1"]?.get(0)?.subcategoryName)

        viewModel.toggleCategoryExpanded("c1")
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.expandedCategoryIds.contains("c1"))
        assertTrue(viewModel.uiState.value.subcategorySpendingMap.isEmpty())
    }
}
