package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.FakeCategoryDao
import com.unes.projecttracker.data.repository.FakeProjectDao
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeCategoryDao: FakeCategoryDao
    private lateinit var fakeProjectDao: FakeProjectDao
    private lateinit var fakeExpenseDao: ProjectDetailFakeExpenseDao
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var projectRepository: ProjectRepository
    private lateinit var expenseRepository: ExpenseRepository
    private lateinit var backupRepository: BackupRepository
    private lateinit var viewModel: ProjectDetailViewModel

    private val projectId = "project-1"

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(testDispatcher)
        fakeCategoryDao = FakeCategoryDao()
        fakeProjectDao = FakeProjectDao()
        fakeExpenseDao = ProjectDetailFakeExpenseDao()

        categoryRepository = CategoryRepository(fakeCategoryDao)
        projectRepository = ProjectRepository(fakeProjectDao)
        expenseRepository = ExpenseRepository(fakeExpenseDao)
        backupRepository = BackupRepository(fakeProjectDao, fakeCategoryDao, fakeExpenseDao)

        // Seed project
        fakeProjectDao.insertProject(
            ProjectEntity(
                id = projectId,
                name = "Test Project",
                description = "Desc",
                currency = "USD",
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )

        viewModel = ProjectDetailViewModel(
            projectId = projectId,
            projectRepository = projectRepository,
            expenseRepository = expenseRepository,
            categoryRepository = categoryRepository,
            expenseDao = fakeExpenseDao,
            backupRepository = backupRepository
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onCategorySelected_clearsSubcategory_whenSubcategoryDoesNotBelongToNewCategory() = runTest {
        // Create category A with subcategory S1
        val catA = categoryRepository.createCategory("Category A", "build", "#FF6200EE").getOrNull()!!
        val sub1 = categoryRepository.createSubcategory(catA.id, "Sub 1", "build", "#FF6200EE").getOrNull()!!

        // Create category B
        val catB = categoryRepository.createCategory("Category B", "build", "#FF3700B3").getOrNull()!!
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.openAddExpenseDialog()
        viewModel.onCategorySelected(catA)
        viewModel.onSubcategorySelected(sub1)

        assertEquals(catA.id, viewModel.uiState.value.selectedCategory?.id)
        assertEquals(sub1.id, viewModel.uiState.value.selectedSubcategory?.id)

        // Change category to B
        viewModel.onCategorySelected(catB)

        assertEquals(catB.id, viewModel.uiState.value.selectedCategory?.id)
        assertNull(viewModel.uiState.value.selectedSubcategory)
    }

    @Test
    fun openEditExpenseDialog_withArchivedCategoryAndSubcategory_keepsThemSelected() = runTest {
        // Create category and subcategory
        val cat = categoryRepository.createCategory("Materials", "build", "#FF6200EE").getOrNull()!!
        val sub = categoryRepository.createSubcategory(cat.id, "Cement", "build", "#FF6200EE").getOrNull()!!
        testDispatcher.scheduler.advanceUntilIdle()

        // Archive category and subcategory
        categoryRepository.archiveCategory(cat.id)
        categoryRepository.archiveSubcategory(sub.id)
        testDispatcher.scheduler.advanceUntilIdle()

        val expense = Expense(
            id = "exp-1",
            projectId = projectId,
            amount = 1000L,
            expenseDate = 2000L,
            categoryId = cat.id,
            subcategoryId = sub.id,
            note = "Archived test",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        viewModel.openEditExpenseDialog(expense)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.selectedCategory)
        assertEquals(cat.id, state.selectedCategory?.id)
        assertTrue(state.selectedCategory?.isArchived == true)

        assertNotNull(state.selectedSubcategory)
        assertEquals(sub.id, state.selectedSubcategory?.id)
        assertTrue(state.selectedSubcategory?.isArchived == true)
    }

    @Test
    fun duplicateExpense_producesNewUnsavedFormStateWithPreFilledFieldsAndTodayDate() = runTest {
        val cat = categoryRepository.createCategory("Materials", "build", "#FF6200EE").getOrNull()!!
        val sub = categoryRepository.createSubcategory(cat.id, "Cement", "build", "#FF6200EE").getOrNull()!!
        testDispatcher.scheduler.advanceUntilIdle()

        val expense = Expense(
            id = "exp-1",
            projectId = projectId,
            amount = 1500L,
            expenseDate = 1000L, // old date
            categoryId = cat.id,
            subcategoryId = sub.id,
            note = "Original note",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        viewModel.openEditExpenseDialog(expense)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(expense, viewModel.uiState.value.expenseToEdit)
        assertEquals(1000L, viewModel.uiState.value.expenseDateEpochDay)

        viewModel.duplicateExpense()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.expenseToEdit)
        assertEquals("15.00", state.amountInput)
        assertEquals(1000L, state.expenseDateEpochDay)
        assertEquals(cat.id, state.selectedCategory?.id)
        assertEquals(sub.id, state.selectedSubcategory?.id)
        assertEquals("Original note", state.noteInput)
    }

    @Test
    fun saveDuplicatedExpense_createsNewExpenseWithoutAlteringOriginal() = runTest {
        val cat = categoryRepository.createCategory("Materials", "build", "#FF6200EE").getOrNull()!!
        testDispatcher.scheduler.advanceUntilIdle()

        // Create original expense via repository
        val original = expenseRepository.createExpense(
            projectId = projectId,
            amount = 1500L,
            expenseDate = 1000L,
            categoryId = cat.id,
            subcategoryId = null,
            note = "Original note"
        )
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.openEditExpenseDialog(original)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.duplicateExpense()
        testDispatcher.scheduler.advanceUntilIdle()

        // Save the duplicate
        val saved = viewModel.saveExpense()
        assertTrue(saved)
        testDispatcher.scheduler.advanceUntilIdle()

        val expenses = expenseRepository.getExpensesForProject(projectId).first()
        assertEquals(2, expenses.size)

        val originalFound = expenses.find { it.id == original.id }
        val duplicateFound = expenses.find { it.id != original.id }

        assertNotNull(originalFound)
        assertNotNull(duplicateFound)

        // Original remains unchanged
        assertEquals(1500L, originalFound?.amount)
        assertEquals(1000L, originalFound?.expenseDate)
        assertEquals("Original note", originalFound?.note)

        // Duplicate has original's date and same amount/note/category but new id
        assertEquals(1500L, duplicateFound?.amount)
        assertEquals(1000L, duplicateFound?.expenseDate)
        assertEquals("Original note", duplicateFound?.note)
        assertEquals(cat.id, duplicateFound?.categoryId)
    }
}

class ProjectDetailFakeExpenseDao : com.unes.projecttracker.data.local.ExpenseDao {
    private val expensesMap = mutableMapOf<String, ExpenseEntity>()
    private val expensesFlow = MutableStateFlow<List<ExpenseEntity>>(emptyList())

    private fun emit() {
        expensesFlow.value = expensesMap.values.toList()
    }

    override fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>> {
        return expensesFlow.map { list -> list.filter { it.projectId == projectId } }
    }

    override fun getExpenseById(id: String): Flow<ExpenseEntity?> = expensesFlow.map { list -> list.find { it.id == id } }

    override suspend fun getExpenseByIdDirect(id: String): ExpenseEntity? = expensesMap[id]

    override suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity> {
        return expensesMap.values.filter { it.projectId == projectId }
    }

    override suspend fun getAllExpensesDirect(): List<ExpenseEntity> = expensesMap.values.toList()

    override suspend fun getRecentCategoryIdsForProjectDirect(projectId: String, limit: Int): List<String> = emptyList()

    override suspend fun insertExpense(expense: ExpenseEntity) {
        expensesMap[expense.id] = expense
        emit()
    }

    override suspend fun updateExpense(expense: ExpenseEntity) {
        expensesMap[expense.id] = expense
        emit()
    }

    override suspend fun deleteExpense(expense: ExpenseEntity) {
        expensesMap.remove(expense.id)
        emit()
    }

    override suspend fun deleteExpenseById(id: String) {
        expensesMap.remove(id)
        emit()
    }

    override fun getTotalSpentForProject(projectId: String): Flow<Long?> {
        return expensesFlow.map { list ->
            list.filter { it.projectId == projectId }.sumOf { it.amount }
        }
    }

    override fun getSummaryStatsForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(com.unes.projecttracker.data.local.ProjectSummaryStatsEntity(0L, 0, 0L))

    override suspend fun getSummaryStatsForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        com.unes.projecttracker.data.local.ProjectSummaryStatsEntity(0L, 0, 0L)

    override fun getCategorySpendingForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.CategorySpendingEntity>())

    override suspend fun getCategorySpendingForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.CategorySpendingEntity>()

    override fun getSubcategorySpendingForCategory(projectId: String, categoryId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.SubcategorySpendingEntity>())

    override suspend fun getSubcategorySpendingForCategoryDirect(projectId: String, categoryId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.SubcategorySpendingEntity>()

    override fun getSpendingByDayForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>())

    override suspend fun getSpendingByDayForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>()

    override fun getSpendingByWeekForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>())

    override suspend fun getSpendingByWeekForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>()

    override fun getSpendingByMonthForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>())

    override suspend fun getSpendingByMonthForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>()

    override fun getSpendingByYearForProject(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        kotlinx.coroutines.flow.flowOf(emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>())

    override suspend fun getSpendingByYearForProjectDirect(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        emptyList<com.unes.projecttracker.data.local.SpendingOverTimeEntity>()
}
