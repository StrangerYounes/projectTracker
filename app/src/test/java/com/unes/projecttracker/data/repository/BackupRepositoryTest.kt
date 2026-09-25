package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.model.BackupData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeProjectDaoForBackup : ProjectDao {
    private val projectsMap = mutableMapOf<String, ProjectEntity>()
    private val flow = MutableStateFlow<List<ProjectEntity>>(emptyList())

    override fun getProjects(): Flow<List<ProjectEntity>> = flow
    override fun getProjectById(id: String): Flow<ProjectEntity?> = MutableStateFlow(projectsMap[id])
    override suspend fun getProjectByIdDirect(id: String): ProjectEntity? = projectsMap[id]
    override suspend fun insertProject(project: ProjectEntity) {
        projectsMap[project.id] = project
        flow.value = projectsMap.values.toList()
    }
    override suspend fun updateProject(project: ProjectEntity) {
        projectsMap[project.id] = project
        flow.value = projectsMap.values.toList()
    }
    override suspend fun deleteProject(project: ProjectEntity) {
        projectsMap.remove(project.id)
        flow.value = projectsMap.values.toList()
    }
    override suspend fun deleteProjectById(id: String) {
        projectsMap.remove(id)
        flow.value = projectsMap.values.toList()
    }
    override suspend fun getAllProjectsDirect(): List<ProjectEntity> = projectsMap.values.toList()
}

class FakeCategoryDaoForBackup : CategoryDao {
    val categoriesMap = mutableMapOf<String, CategoryEntity>()
    val subcategoriesMap = mutableMapOf<String, SubcategoryEntity>()

    override fun getCategories(): Flow<List<CategoryEntity>> = MutableStateFlow(categoriesMap.values.filter { !it.isArchived })
    override fun getAllCategoriesIncludeArchived(): Flow<List<CategoryEntity>> = MutableStateFlow(categoriesMap.values.toList())
    override fun getSubcategoriesForCategory(categoryId: String): Flow<List<SubcategoryEntity>> =
        MutableStateFlow(subcategoriesMap.values.filter { it.categoryId == categoryId && !it.isArchived })
    override fun getSubcategoriesForCategoryIncludeArchived(categoryId: String): Flow<List<SubcategoryEntity>> =
        MutableStateFlow(subcategoriesMap.values.filter { it.categoryId == categoryId })
    override fun getAllSubcategories(): Flow<List<SubcategoryEntity>> =
        MutableStateFlow(subcategoriesMap.values.filter { !it.isArchived })
    override fun getAllSubcategoriesIncludeArchived(): Flow<List<SubcategoryEntity>> =
        MutableStateFlow(subcategoriesMap.values.toList())
    override fun getCategoryById(id: String): Flow<CategoryEntity?> = MutableStateFlow(categoriesMap[id])
    override fun getSubcategoryById(id: String): Flow<SubcategoryEntity?> = MutableStateFlow(subcategoriesMap[id])
    override suspend fun getCategoryByIdDirect(id: String): CategoryEntity? = categoriesMap[id]
    override suspend fun getSubcategoryByIdDirect(id: String): SubcategoryEntity? = subcategoriesMap[id]
    override suspend fun getAllCategoriesDirect(): List<CategoryEntity> = categoriesMap.values.toList()
    override suspend fun getAllSubcategoriesDirect(): List<SubcategoryEntity> = subcategoriesMap.values.toList()
    override suspend fun getSubcategoriesForCategoryDirect(categoryId: String): List<SubcategoryEntity> =
        subcategoriesMap.values.filter { it.categoryId == categoryId }
    override suspend fun insertCategory(category: CategoryEntity) { categoriesMap[category.id] = category }
    override suspend fun insertSubcategory(subcategory: SubcategoryEntity) { subcategoriesMap[subcategory.id] = subcategory }
    override suspend fun updateCategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        categoriesMap[id]?.let { categoriesMap[id] = it.copy(isArchived = isArchived, updatedAt = updatedAt) }
    }
    override suspend fun updateSubcategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        subcategoriesMap[id]?.let { subcategoriesMap[id] = it.copy(isArchived = isArchived, updatedAt = updatedAt) }
    }
}

class FakeExpenseDaoForBackup : ExpenseDao {
    private val expensesMap = mutableMapOf<String, ExpenseEntity>()

    override fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>> =
        MutableStateFlow(expensesMap.values.filter { it.projectId == projectId })
    override fun getExpenseById(id: String): Flow<ExpenseEntity?> = MutableStateFlow(expensesMap[id])
    override suspend fun getExpenseByIdDirect(id: String): ExpenseEntity? = expensesMap[id]
    override suspend fun insertExpense(expense: ExpenseEntity) { expensesMap[expense.id] = expense }
    override suspend fun updateExpense(expense: ExpenseEntity) { expensesMap[expense.id] = expense }
    override suspend fun deleteExpense(expense: ExpenseEntity) { expensesMap.remove(expense.id) }
    override suspend fun deleteExpenseById(id: String) { expensesMap.remove(id) }
    override fun getTotalSpentForProject(projectId: String): Flow<Long?> =
        MutableStateFlow(expensesMap.values.filter { it.projectId == projectId }.sumOf { it.amount })
    override suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity> =
        expensesMap.values.filter { it.projectId == projectId }
    override suspend fun getAllExpensesDirect(): List<ExpenseEntity> = expensesMap.values.toList()
}

class BackupRepositoryTest {

    private lateinit var projectDao: FakeProjectDaoForBackup
    private lateinit var categoryDao: FakeCategoryDaoForBackup
    private lateinit var expenseDao: FakeExpenseDaoForBackup
    private lateinit var backupRepository: BackupRepository

    @Before
    fun setUp() {
        projectDao = FakeProjectDaoForBackup()
        categoryDao = FakeCategoryDaoForBackup()
        expenseDao = FakeExpenseDaoForBackup()
        backupRepository = BackupRepository(projectDao, categoryDao, expenseDao)
    }

    @Test
    fun exportAllProjects_roundTripsCorrectly() = runTest {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "House Reno", "Kitchen remodel", "USD", now, now)
        projectDao.insertProject(project)

        val category = CategoryEntity("c1", "Materials", "build", "#FF0000", now, now, isArchived = true)
        categoryDao.insertCategory(category)

        val subcategory = SubcategoryEntity("s1", "c1", "Wood", "wood", "#FF0000", now, now, isArchived = false)
        categoryDao.insertSubcategory(subcategory)

        // Expense 1 with subcategory
        val expense1 = ExpenseEntity("e1", "p1", 12345L, 20000L, "c1", "s1", "Lumber", now, now)
        // Expense 2 with null subcategory
        val expense2 = ExpenseEntity("e2", "p1", 5000L, 20001L, "c1", null, "Nails", now, now)
        expenseDao.insertExpense(expense1)
        expenseDao.insertExpense(expense2)

        val jsonString = backupRepository.exportAllProjectsJson()
        assertNotNull(jsonString)

        val parsed = Json.decodeFromString<BackupData>(jsonString)
        assertEquals(1, parsed.formatVersion)
        assertEquals(1, parsed.projects.size)
        assertEquals("p1", parsed.projects[0].id)
        assertEquals("House Reno", parsed.projects[0].name)
        assertEquals("USD", parsed.projects[0].currency)

        assertEquals(1, parsed.categories.size)
        assertEquals("c1", parsed.categories[0].id)
        assertTrue(parsed.categories[0].isArchived)

        assertEquals(1, parsed.subcategories.size)
        assertEquals("s1", parsed.subcategories[0].id)

        assertEquals(2, parsed.expenses.size)
        val e1Parsed = parsed.expenses.find { it.id == "e1" }
        assertNotNull(e1Parsed)
        assertEquals(12345L, e1Parsed?.amount) // exact minor units integer
        assertEquals("s1", e1Parsed?.subcategoryId)

        val e2Parsed = parsed.expenses.find { it.id == "e2" }
        assertNotNull(e2Parsed)
        assertEquals(5000L, e2Parsed?.amount)
        assertNull(e2Parsed?.subcategoryId)
    }

    @Test
    fun exportSingleProject_includesProjectAndReferencedCategoriesAndExpenses() = runTest {
        val now = System.currentTimeMillis()
        val p1 = ProjectEntity("p1", "Project 1", null, "USD", now, now)
        val p2 = ProjectEntity("p2", "Project 2", null, "EUR", now, now)
        projectDao.insertProject(p1)
        projectDao.insertProject(p2)

        val c1 = CategoryEntity("c1", "Tools", "build", "#111111", now, now, false)
        val c2 = CategoryEntity("c2", "Food", "restaurant", "#222222", now, now, false)
        categoryDao.insertCategory(c1)
        categoryDao.insertCategory(c2)

        val s1 = SubcategoryEntity("s1", "c1", "Drill", "drill", "#111111", now, now, false)
        categoryDao.insertSubcategory(s1)

        val e1 = ExpenseEntity("e1", "p1", 999L, 1000L, "c1", "s1", "Drill purchase", now, now)
        val e2 = ExpenseEntity("e2", "p2", 2000L, 1001L, "c2", null, "Dinner", now, now)
        expenseDao.insertExpense(e1)
        expenseDao.insertExpense(e2)

        val jsonString = backupRepository.exportProjectJson("p1")
        val parsed = Json.decodeFromString<BackupData>(jsonString)

        assertEquals(1, parsed.projects.size)
        assertEquals("p1", parsed.projects[0].id)

        // Should include c1 and its subcategories, but not c2 (since p1 doesn't use c2)
        assertEquals(1, parsed.expenses.size)
        assertEquals("e1", parsed.expenses[0].id)
        assertEquals(999L, parsed.expenses[0].amount)
    }
}
