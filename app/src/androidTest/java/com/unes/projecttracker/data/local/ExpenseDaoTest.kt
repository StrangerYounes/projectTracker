package com.unes.projecttracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class ExpenseDaoTest {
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
    fun insertAndGetExpenses() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Test Project", null, "USD", now, now)
        projectDao.insertProject(project)

        val category = CategoryEntity("c1", "Materials", "construction", "#FF6200EE", now, now, false)
        categoryDao.insertCategory(category)

        val expense = ExpenseEntity(
            id = "e1",
            projectId = "p1",
            amount = 1500L,
            expenseDate = 1000L,
            categoryId = "c1",
            subcategoryId = null,
            note = "Cement",
            createdAt = now,
            updatedAt = now
        )
        expenseDao.insertExpense(expense)

        val expenses = expenseDao.getExpensesForProject("p1").first()
        assertEquals(1, expenses.size)
        assertEquals("e1", expenses[0].id)
        assertEquals(1500L, expenses[0].amount)

        val total = expenseDao.getTotalSpentForProject("p1").first()
        assertEquals(1500L, total)
    }
}
