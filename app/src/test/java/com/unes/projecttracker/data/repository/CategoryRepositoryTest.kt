package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class FakeCategoryDao : CategoryDao {
    private val categoriesMap = mutableMapOf<String, CategoryEntity>()
    private val subcategoriesMap = mutableMapOf<String, SubcategoryEntity>()

    private val categoriesFlow = MutableStateFlow<List<CategoryEntity>>(emptyList())
    private val subcategoriesFlow = MutableStateFlow<List<SubcategoryEntity>>(emptyList())

    private fun emit() {
        categoriesFlow.value = categoriesMap.values.sortedBy { it.name }
        subcategoriesFlow.value = subcategoriesMap.values.sortedBy { it.name }
    }

    override fun getCategories(): Flow<List<CategoryEntity>> = categoriesFlow.map { list ->
        list.filter { !it.isArchived }
    }

    override fun getAllCategoriesIncludeArchived(): Flow<List<CategoryEntity>> = categoriesFlow

    override fun getSubcategoriesForCategory(categoryId: String): Flow<List<SubcategoryEntity>> = subcategoriesFlow.map { list ->
        list.filter { it.categoryId == categoryId && !it.isArchived }
    }

    override fun getSubcategoriesForCategoryIncludeArchived(categoryId: String): Flow<List<SubcategoryEntity>> = subcategoriesFlow.map { list ->
        list.filter { it.categoryId == categoryId }
    }

    override fun getAllSubcategories(): Flow<List<SubcategoryEntity>> = subcategoriesFlow.map { list ->
        list.filter { !it.isArchived }
    }

    override fun getAllSubcategoriesIncludeArchived(): Flow<List<SubcategoryEntity>> = subcategoriesFlow

    override fun getCategoryById(id: String): Flow<CategoryEntity?> = categoriesFlow.map { list ->
        list.find { it.id == id }
    }

    override fun getSubcategoryById(id: String): Flow<SubcategoryEntity?> = subcategoriesFlow.map { list ->
        list.find { it.id == id }
    }

    override suspend fun getCategoryByIdDirect(id: String): CategoryEntity? = categoriesMap[id]

    override suspend fun getSubcategoryByIdDirect(id: String): SubcategoryEntity? = subcategoriesMap[id]

    override suspend fun getAllCategoriesDirect(): List<CategoryEntity> = categoriesMap.values.toList()

    override suspend fun getAllSubcategoriesDirect(): List<SubcategoryEntity> = subcategoriesMap.values.toList()

    override suspend fun getSubcategoriesForCategoryDirect(categoryId: String): List<SubcategoryEntity> =
        subcategoriesMap.values.filter { it.categoryId == categoryId }

    override suspend fun insertCategory(category: CategoryEntity) {
        categoriesMap[category.id] = category
        emit()
    }

    override suspend fun insertSubcategory(subcategory: SubcategoryEntity) {
        subcategoriesMap[subcategory.id] = subcategory
        emit()
    }

    override suspend fun updateCategory(category: CategoryEntity) {
        categoriesMap[category.id] = category
        emit()
    }

    override suspend fun updateSubcategory(subcategory: SubcategoryEntity) {
        subcategoriesMap[subcategory.id] = subcategory
        emit()
    }

    override suspend fun updateCategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        val cat = categoriesMap[id]
        if (cat != null) {
            categoriesMap[id] = cat.copy(isArchived = isArchived, updatedAt = updatedAt)
            emit()
        }
    }

    override suspend fun updateSubcategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        val sub = subcategoriesMap[id]
        if (sub != null) {
            subcategoriesMap[id] = sub.copy(isArchived = isArchived, updatedAt = updatedAt)
            emit()
        }
    }
}

class CategoryRepositoryTest {

    private lateinit var fakeDao: FakeCategoryDao
    private lateinit var repository: CategoryRepository

    @Before
    fun setUp() {
        fakeDao = FakeCategoryDao()
        repository = CategoryRepository(fakeDao)
    }

    @Test
    fun createCategory_success() = runTest {
        val result = repository.createCategory("Materials", "construction", "#FF6200EE")
        assertTrue(result.isSuccess)
        val category = result.getOrNull()
        assertNotNull(category)
        assertEquals("Materials", category?.name)

        val categories = repository.categories.first()
        assertEquals(1, categories.size)
    }

    @Test
    fun createCategory_duplicateName_failsCaseInsensitive() = runTest {
        repository.createCategory("Materials", "construction", "#FF6200EE")
        val result = repository.createCategory("materials", "build", "#FF3700B3")
        assertTrue(result.isFailure)
        assertEquals("Category name must be unique", result.exceptionOrNull()?.message)
    }

    @Test
    fun archiveAndRestoreCategory_works() = runTest {
        val created = repository.createCategory("Tools", "build", "#FF3700B3").getOrNull()!!
        assertEquals(1, repository.categories.first().size)

        repository.archiveCategory(created.id)
        assertTrue(repository.categories.first().isEmpty())

        // with includeArchived = true
        val all = repository.getCategories(includeArchived = true).first()
        assertEquals(1, all.size)
        assertTrue(all.first().isArchived)

        repository.restoreCategory(created.id)
        assertEquals(1, repository.categories.first().size)
        assertFalse(repository.categories.first().first().isArchived)
    }

    @Test
    fun createSubcategory_successAndDuplicateCheck() = runTest {
        val category = repository.createCategory("Transport", "directions_car", "#FF018786").getOrNull()!!

        val subResult1 = repository.createSubcategory(category.id, "Fuel", "local_gas_station", "#FF018786")
        assertTrue(subResult1.isSuccess)

        // duplicate case-insensitive
        val subResult2 = repository.createSubcategory(category.id, "fuel", "build", "#FF3700B3")
        assertTrue(subResult2.isFailure)
        assertEquals("Subcategory name must be unique", subResult2.exceptionOrNull()?.message)

        val subcategories = repository.getSubcategoriesForCategory(category.id).first()
        assertEquals(1, subcategories.size)
    }

    @Test
    fun updateCategory_success() = runTest {
        val created = repository.createCategory("Materials", "construction", "#FF6200EE").getOrNull()!!
        val updateResult = repository.updateCategory(created.id, "Building Materials", "build", "#123456")
        assertTrue(updateResult.isSuccess)

        val updated = repository.getCategories().first().find { it.id == created.id }
        assertNotNull(updated)
        assertEquals("Building Materials", updated?.name)
        assertEquals("build", updated?.iconIdentifier)
        assertEquals("#123456", updated?.iconColor)
    }

    @Test
    fun updateSubcategory_success() = runTest {
        val category = repository.createCategory("Transport", "directions_car", "#FF018786").getOrNull()!!
        val sub = repository.createSubcategory(category.id, "Fuel", "local_gas_station", "#FF018786").getOrNull()!!

        val updateResult = repository.updateSubcategory(sub.id, category.id, "Gasoline", "ev_station", "#654321")
        assertTrue(updateResult.isSuccess)

        val updated = repository.getSubcategoriesForCategory(category.id).first().find { it.id == sub.id }
        assertNotNull(updated)
        assertEquals("Gasoline", updated?.name)
        assertEquals("ev_station", updated?.iconIdentifier)
        assertEquals("#654321", updated?.iconColor)
    }
}
