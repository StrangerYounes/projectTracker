package com.unes.projecttracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class CategoryDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var projectDao: ProjectDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var expenseDao: ExpenseDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        projectDao = db.projectDao()
        categoryDao = db.categoryDao()
        expenseDao = db.expenseDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        db.close()
    }

    @Test
    fun updateCategoryAndSubcategory_withReferencingExpense_succeedsWithoutForeignKeyConstraintException() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Test Project", null, "USD", now, now)
        projectDao.insertProject(project)

        val category = CategoryEntity("c1", "Materials", "construction", "#FF6200EE", now, now, false)
        categoryDao.insertCategory(category)

        val subcategory = SubcategoryEntity("s1", "c1", "Lumber", "wood", "#FF6200EE", now, now, false)
        categoryDao.insertSubcategory(subcategory)

        val expense = ExpenseEntity(
            id = "e1",
            projectId = "p1",
            amount = 1500L,
            expenseDate = 1000L,
            categoryId = "c1",
            subcategoryId = "s1",
            note = "Timber purchase",
            createdAt = now,
            updatedAt = now
        )
        expenseDao.insertExpense(expense)

        // Update category (name, icon, color) using updateCategory (@Update)
        val updatedCategory = category.copy(
            name = "Building Materials",
            iconIdentifier = "home",
            iconColor = "#123456",
            updatedAt = now + 100
        )
        categoryDao.updateCategory(updatedCategory)

        // Verify category was updated in place
        val fetchedCategory = categoryDao.getCategoryByIdDirect("c1")
        assertNotNull(fetchedCategory)
        assertEquals("Building Materials", fetchedCategory?.name)
        assertEquals("home", fetchedCategory?.iconIdentifier)
        assertEquals("#123456", fetchedCategory?.iconColor)

        // Update subcategory (name, icon, color) using updateSubcategory (@Update)
        val updatedSubcategory = subcategory.copy(
            name = "Hardwood Timber",
            iconIdentifier = "forest",
            iconColor = "#654321",
            updatedAt = now + 100
        )
        categoryDao.updateSubcategory(updatedSubcategory)

        // Verify subcategory was updated in place
        val fetchedSubcategory = categoryDao.getSubcategoryByIdDirect("s1")
        assertNotNull(fetchedSubcategory)
        assertEquals("Hardwood Timber", fetchedSubcategory?.name)
        assertEquals("forest", fetchedSubcategory?.iconIdentifier)
        assertEquals("#654321", fetchedSubcategory?.iconColor)

        // Verify expense is still referencing category c1 and subcategory s1
        val expenses = expenseDao.getExpensesForProject("p1").first()
        assertEquals(1, expenses.size)
        assertEquals("c1", expenses[0].categoryId)
        assertEquals("s1", expenses[0].subcategoryId)
    }
}
