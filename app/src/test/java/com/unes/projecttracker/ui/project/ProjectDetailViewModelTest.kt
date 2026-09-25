package com.unes.projecttracker.ui.project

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
    private lateinit var fakeExpenseDao: FakeExpenseDao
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
        fakeExpenseDao = FakeExpenseDao()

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
}
