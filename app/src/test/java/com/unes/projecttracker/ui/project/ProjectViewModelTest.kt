package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.FakeCategoryDao
import com.unes.projecttracker.data.repository.FakeProjectDao
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeExpenseDao : ExpenseDao {
    private val totalsMap = mutableMapOf<String, MutableStateFlow<Long?>>()

    override fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>> = flowOf(emptyList())

    override fun getExpenseById(id: String): Flow<ExpenseEntity?> = flowOf(null)

    override suspend fun getExpenseByIdDirect(id: String): ExpenseEntity? = null

    override suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity> = emptyList()

    override suspend fun getAllExpensesDirect(): List<ExpenseEntity> = emptyList()

    override suspend fun getRecentCategoryIdsForProjectDirect(projectId: String, limit: Int): List<String> = emptyList()

    override suspend fun insertExpense(expense: ExpenseEntity) {}

    override suspend fun updateExpense(expense: ExpenseEntity) {}

    override suspend fun deleteExpense(expense: ExpenseEntity) {}

    override suspend fun deleteExpenseById(id: String) {}

    override fun getTotalSpentForProject(projectId: String): Flow<Long?> {
        return totalsMap.getOrPut(projectId) { MutableStateFlow(0L) }
    }

    override fun getSummaryStatsForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<com.unes.projecttracker.data.local.ProjectSummaryStatsEntity> =
        flowOf(com.unes.projecttracker.data.local.ProjectSummaryStatsEntity(0L, 0, 0L))

    override suspend fun getSummaryStatsForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): com.unes.projecttracker.data.local.ProjectSummaryStatsEntity =
        com.unes.projecttracker.data.local.ProjectSummaryStatsEntity(0L, 0, 0L)

    override fun getCategorySpendingForProject(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<com.unes.projecttracker.data.local.CategorySpendingEntity>> =
        flowOf(emptyList())

    override suspend fun getCategorySpendingForProjectDirect(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<com.unes.projecttracker.data.local.CategorySpendingEntity> =
        emptyList()

    override fun getSubcategorySpendingForCategory(
        projectId: String,
        categoryId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<com.unes.projecttracker.data.local.SubcategorySpendingEntity>> =
        flowOf(emptyList())

    override suspend fun getSubcategorySpendingForCategoryDirect(
        projectId: String,
        categoryId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): List<com.unes.projecttracker.data.local.SubcategorySpendingEntity> =
        emptyList()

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
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeProjectDao: FakeProjectDao
    private lateinit var fakeCategoryDao: FakeCategoryDao
    private lateinit var fakeExpenseDao: FakeExpenseDao
    private lateinit var repository: ProjectRepository
    private lateinit var backupRepository: BackupRepository
    private lateinit var viewModel: ProjectViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeProjectDao = FakeProjectDao()
        fakeCategoryDao = FakeCategoryDao()
        fakeExpenseDao = FakeExpenseDao()
        repository = ProjectRepository(fakeProjectDao)
        backupRepository = BackupRepository(fakeProjectDao, fakeCategoryDao, fakeExpenseDao)
        viewModel = ProjectViewModel(repository, fakeExpenseDao, backupRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun saveProject_withBlankName_showsInlineValidationError() = runTest {
        val success = viewModel.saveProject(
            id = null,
            name = "   ",
            description = "Some description",
            currency = "USD"
        )

        assertFalse(success)
        assertEquals("Project name is required", viewModel.uiState.value.nameValidationError)
    }

    @Test
    fun saveProject_withValidName_createsProject() = runTest {
        val success = viewModel.saveProject(
            id = null,
            name = "New Office Setup",
            description = "Monitors & Desk",
            currency = "EUR"
        )

        assertTrue(success)
        assertNull(viewModel.uiState.value.nameValidationError)

        testDispatcher.scheduler.advanceUntilIdle()

        val projects = viewModel.uiState.value.projects
        assertEquals(1, projects.size)
        assertEquals("New Office Setup", projects.first().name)
    }

    @Test
    fun deleteProject_confirmationRemovesProject() = runTest {
        viewModel.saveProject(null, "Test Project", null, "USD")
        testDispatcher.scheduler.advanceUntilIdle()

        val project = viewModel.uiState.value.projects.first()
        viewModel.requestDeleteProject(project)

        assertNotNull(viewModel.uiState.value.projectToDelete)

        viewModel.confirmDeleteProject()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.projectToDelete)
        assertTrue(viewModel.uiState.value.projects.isEmpty())
    }
}
