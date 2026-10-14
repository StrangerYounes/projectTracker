package com.unes.projecttracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the real SQL in [ExpenseDao] and [ProjectDao] against an in-memory Room database. */
@RunWith(AndroidJUnit4::class)
class ExpenseDaoTest {
    private lateinit var db: AppDatabase
    private lateinit var projectDao: ProjectDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var expenseDao: ExpenseDao

    private fun expense(id: String, project: String, amount: Long, day: Long, category: String,
                        sub: String? = null, payee: String? = null, updatedAt: Long = day) =
        ExpenseEntity(id, project, amount, day, category, sub, null, day, updatedAt, payee)

    @Before
    fun createDb() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        projectDao = db.projectDao()
        categoryDao = db.categoryDao()
        expenseDao = db.expenseDao()

        projectDao.insertProject(ProjectEntity("p1", "House", null, "USD", 1, 1, budget = 10_000))
        projectDao.insertProject(ProjectEntity("p2", "Empty", null, "USD", 1, 1))
        categoryDao.insertCategory(CategoryEntity("a", "A", "category", "#FF000000", 1, 1, false))
        categoryDao.insertCategory(CategoryEntity("b", "B", "category", "#FF000000", 1, 1, false))
        categoryDao.insertCategory(CategoryEntity("z", "Z", "category", "#FF000000", 1, 1, true))
        categoryDao.insertSubcategory(SubcategoryEntity("a1", "a", "A1", "category", "#FF000000", 1, 1, false))
        // 2026-01-05 (epoch day 20458) is a Monday.
        expenseDao.insertExpense(expense("e1", "p1", 100, 20_458, "a", "a1", payee = "Shop"))
        expenseDao.insertExpense(expense("e2", "p1", 250, 20_459, "b", payee = "shop"))
        expenseDao.insertExpense(expense("e3", "p1", 50, 20_490, "a", payee = "Other"))
        expenseDao.insertExpense(expense("e4", "p1", 999, 20_491, "z"))
    }

    @After
    fun closeDb() = db.close()

    @Test
    fun summary_withAndWithoutFilters() = runBlocking {
        val all = expenseDao.getSummaryStats("p1", null, null, false, emptyList()).first()
        assertEquals(1_399L, all.totalSpent)
        assertEquals(4, all.count)
        assertEquals(999L, all.maxExpense)
        assertEquals(20_458L, all.firstDay)
        assertEquals(20_491L, all.lastDay)

        val filtered = expenseDao.getSummaryStats("p1", 20_459, 20_490, true, listOf("a")).first()
        assertEquals(50L, filtered.totalSpent)
        assertEquals(1, filtered.count)

        val empty = expenseDao.getSummaryStats("p2", null, null, false, emptyList()).first()
        assertEquals(0L, empty.totalSpent)
        assertNull(empty.firstDay)
    }

    @Test
    fun categoryAndSubcategorySpending() = runBlocking {
        val cats = expenseDao.getCategorySpending("p1", null, null, false, emptyList()).first()
        assertEquals(listOf("z", "b", "a"), cats.map { it.categoryId })
        assertTrue(cats.first().categoryIsArchived)
        assertEquals(2, cats.last().count)

        val subs = expenseDao.getSubcategorySpending("p1", "a", null, null).first().associateBy { it.subcategoryId }
        assertEquals(100L, subs.getValue("a1").totalSpent)
        assertEquals(50L, subs.getValue(null).totalSpent)
    }

    @Test
    fun dailyTotals_payees_largest_recent() = runBlocking {
        val daily = expenseDao.getDailyTotals("p1", null, null, false, emptyList()).first()
        assertEquals(listOf(20_458L, 20_459L, 20_490L, 20_491L), daily.map { it.epochDay })

        val payees = expenseDao.getTopPayees("p1", null, null, false, emptyList(), 5).first()
        assertEquals(2, payees.size) // "Shop" and "shop" group together
        assertEquals(350L, payees.first().totalSpent)
        assertEquals(2, expenseDao.getPayees().first().size)

        val largest = expenseDao.getLargestExpenses("p1", null, null, false, emptyList(), 2).first()
        assertEquals(listOf("e4", "e2"), largest.map { it.id })

        // Archived categories never show up as "recent".
        assertEquals(listOf("a", "b"), expenseDao.getRecentCategoryIdsForProject("p1", 5).first())
    }

    @Test
    fun overview_aggregatesPerProject() = runBlocking {
        val overviews = projectDao.getProjectOverviews(monthStart = 20_490).first().associateBy { it.project.id }
        val house = overviews.getValue("p1")
        assertEquals(1_399L, house.totalSpent)
        assertEquals(4, house.expenseCount)
        assertEquals(1_049L, house.spentThisMonth)
        assertEquals(10_000L, house.project.budget)
        assertEquals(0, overviews.getValue("p2").expenseCount)
    }

    @Test
    fun upsertingAnExistingProject_keepsItsExpenses() = runBlocking {
        projectDao.upsertProject(ProjectEntity("p1", "Renamed", null, "USD", 1, 2))
        assertEquals("Renamed", projectDao.getProjectByIdDirect("p1")?.name)
        assertEquals(4, expenseDao.getExpensesForProjectDirect("p1").size)
    }

    @Test
    fun deletingAProject_cascadesToItsExpenses() = runBlocking {
        projectDao.deleteProjectById("p1")
        assertTrue(expenseDao.getAllExpensesDirect().isEmpty())
    }

    @Test
    fun reassignCategory_movesExpensesAndClearsSubcategory() = runBlocking {
        expenseDao.reassignCategory("a", "b", 5)
        val moved = expenseDao.getExpenseByIdDirect("e1")!!
        assertEquals("b", moved.categoryId)
        assertNull(moved.subcategoryId)
    }

    @Test
    fun exportRows_joinNames() = runBlocking {
        val rows = expenseDao.getExportRows("p1")
        assertEquals(4, rows.size)
        assertEquals("A1", rows.first().subcategoryName)
        assertEquals("House", rows.first().projectName)
    }
}
