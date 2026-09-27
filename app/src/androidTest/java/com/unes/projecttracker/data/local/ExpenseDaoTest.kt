package com.unes.projecttracker.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun summaryStats_withKnownFixtureData() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Renovation", null, "USD", now, now)
        projectDao.insertProject(project)

        val cat1 = CategoryEntity("c1", "Materials", "construction", "#FF6200EE", now, now, false)
        val cat2 = CategoryEntity("c2", "Labor", "group", "#FF3700B3", now, now, true) // archived
        categoryDao.insertCategory(cat1)
        categoryDao.insertCategory(cat2)

        // Add expenses: $20.00, $10.00, $9.00 (in minor units: 2000, 1000, 900)
        expenseDao.insertExpense(ExpenseEntity("e1", "p1", 2000L, 1000L, "c1", null, "Lumber", now, now))
        expenseDao.insertExpense(ExpenseEntity("e2", "p1", 1000L, 1001L, "c1", null, "Nails", now, now))
        expenseDao.insertExpense(ExpenseEntity("e3", "p1", 900L, 1002L, "c2", null, "Laborer", now, now))

        val summary = expenseDao.getSummaryStatsForProject("p1").first()
        assertEquals(3900L, summary.totalSpent)
        assertEquals(3, summary.count)
        assertEquals(2000L, summary.maxExpense)

        val categorySpending = expenseDao.getCategorySpendingForProject("p1").first()
        assertEquals(2, categorySpending.size)

        // Sorted highest spending first
        assertEquals("c1", categorySpending[0].categoryId)
        assertEquals("Materials", categorySpending[0].categoryName)
        assertEquals(3000L, categorySpending[0].totalSpent)
        assertEquals(false, categorySpending[0].categoryIsArchived)

        // Archived category still appears correctly
        assertEquals("c2", categorySpending[1].categoryId)
        assertEquals("Labor", categorySpending[1].categoryName)
        assertEquals("group", categorySpending[1].categoryIcon)
        assertEquals("#FF3700B3", categorySpending[1].categoryColor)
        assertEquals(900L, categorySpending[1].totalSpent)
        assertEquals(true, categorySpending[1].categoryIsArchived)
    }

    @Test
    fun summaryStats_projectWithZeroExpenses() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p0", "Empty Project", null, "USD", now, now)
        projectDao.insertProject(project)

        val summary = expenseDao.getSummaryStatsForProject("p0").first()
        assertEquals(0L, summary.totalSpent)
        assertEquals(0, summary.count)
        assertEquals(0L, summary.maxExpense)

        val categorySpending = expenseDao.getCategorySpendingForProject("p0").first()
        assertTrue(categorySpending.isEmpty())
    }

    @Test
    fun timeGrouping_dayWeekMonthYear_andYearBoundary() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Time Grouping Test", null, "USD", now, now)
        projectDao.insertProject(project)

        val cat = CategoryEntity("c1", "General", "category", "#FF6200EE", now, now, false)
        categoryDao.insertCategory(cat)

        // Epoch days:
        // Dec 30, 2025 = 20452
        // Dec 31, 2025 = 20453
        // Jan 1, 2026  = 20454
        // Feb 28, 2026 = 20512
        expenseDao.insertExpense(ExpenseEntity("e1", "p1", 1000L, 20452L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e2", "p1", 1500L, 20453L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e3", "p1", 2000L, 20454L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e4", "p1", 3000L, 20512L, "c1", null, null, now, now))

        // DAY grouping
        val byDay = expenseDao.getSpendingByDayForProject("p1").first()
        assertEquals(4, byDay.size)
        assertEquals("2025-12-30", byDay[0].periodKey)
        assertEquals(1000L, byDay[0].totalSpent)

        // MONTH grouping
        val byMonth = expenseDao.getSpendingByMonthForProject("p1").first()
        assertEquals(3, byMonth.size)
        assertEquals("2025-12", byMonth[0].periodKey)
        assertEquals(2500L, byMonth[0].totalSpent) // 1000 + 1500
        assertEquals("2026-01", byMonth[1].periodKey)
        assertEquals(2000L, byMonth[1].totalSpent)
        assertEquals("2026-02", byMonth[2].periodKey)
        assertEquals(3000L, byMonth[2].totalSpent)

        // YEAR grouping across year boundary
        val byYear = expenseDao.getSpendingByYearForProject("p1").first()
        assertEquals(2, byYear.size)
        assertEquals("2025", byYear[0].periodKey)
        assertEquals(2500L, byYear[0].totalSpent)
        assertEquals("2026", byYear[1].periodKey)
        assertEquals(5000L, byYear[1].totalSpent) // 2000 + 3000
    }

    @Test
    fun filtering_dateRange_category_combined_andNoResults() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Filtering Test", null, "USD", now, now)
        projectDao.insertProject(project)

        val cat1 = CategoryEntity("c1", "Materials", "construction", "#FF6200EE", now, now, false)
        val cat2 = CategoryEntity("c2", "Labor", "group", "#FF3700B3", now, now, false)
        categoryDao.insertCategory(cat1)
        categoryDao.insertCategory(cat2)

        // Expenses at epoch days:
        // e1: day 100, cat1, $10
        // e2: day 200, cat1, $20
        // e3: day 200, cat2, $30
        // e4: day 300, cat2, $40
        expenseDao.insertExpense(ExpenseEntity("e1", "p1", 1000L, 100L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e2", "p1", 2000L, 200L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e3", "p1", 3000L, 200L, "c2", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e4", "p1", 4000L, 300L, "c2", null, null, now, now))

        // Date range only (days 150 to 250)
        val dateFilteredStats = expenseDao.getSummaryStatsForProject(
            projectId = "p1",
            startDate = 150L,
            endDate = 250L
        ).first()
        assertEquals(5000L, dateFilteredStats.totalSpent) // e2 ($20) + e3 ($30)
        assertEquals(2, dateFilteredStats.count)

        // Category only (c1)
        val catFilteredStats = expenseDao.getSummaryStatsForProject(
            projectId = "p1",
            filterCategories = true,
            categoryIds = listOf("c1")
        ).first()
        assertEquals(3000L, catFilteredStats.totalSpent) // e1 ($10) + e2 ($20)
        assertEquals(2, catFilteredStats.count)

        // Combined (days 150 to 250 AND cat1)
        val combinedStats = expenseDao.getSummaryStatsForProject(
            projectId = "p1",
            startDate = 150L,
            endDate = 250L,
            filterCategories = true,
            categoryIds = listOf("c1")
        ).first()
        assertEquals(2000L, combinedStats.totalSpent) // e2 ($20) only
        assertEquals(1, combinedStats.count)

        // Filter combination producing NO results (days 500 to 600)
        val noResultStats = expenseDao.getSummaryStatsForProject(
            projectId = "p1",
            startDate = 500L,
            endDate = 600L
        ).first()
        assertEquals(0L, noResultStats.totalSpent)
        assertEquals(0, noResultStats.count)
    }

    @Test
    fun subcategorySpending_returnsCorrectAmountsAndBucketsWithFiltersAndArchived() = runBlocking {
        val now = System.currentTimeMillis()
        val project = ProjectEntity("p1", "Project", null, "USD", now, now)
        projectDao.insertProject(project)

        val cat1 = CategoryEntity("c1", "Materials", "construction", "#FF0000", now, now, false)
        categoryDao.insertCategory(cat1)

        val subActive = SubcategoryEntity("s1", "c1", "Wood", "wood", "#00FF00", now, now, false)
        val subArchived = SubcategoryEntity("s2", "c1", "Old Paint", "palette", "#0000FF", now, now, true)
        categoryDao.insertSubcategory(subActive)
        categoryDao.insertSubcategory(subArchived)

        expenseDao.insertExpense(ExpenseEntity("e1", "p1", 1000L, 100L, "c1", "s1", null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e2", "p1", 2000L, 200L, "c1", "s2", null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e3", "p1", 500L, 200L, "c1", null, null, now, now))
        expenseDao.insertExpense(ExpenseEntity("e4", "p1", 3000L, 400L, "c1", "s1", null, now, now))

        val allSubs = expenseDao.getSubcategorySpendingForCategory("p1", "c1").first()
        assertEquals(3, allSubs.size)
        assertEquals("s1", allSubs[0].subcategoryId)
        assertEquals(4000L, allSubs[0].totalSpent)

        assertEquals("s2", allSubs[1].subcategoryId)
        assertEquals("Old Paint", allSubs[1].subcategoryName)
        assertEquals(true, allSubs[1].subcategoryIsArchived)
        assertEquals(2000L, allSubs[1].totalSpent)

        assertEquals(null, allSubs[2].subcategoryId)
        assertEquals(500L, allSubs[2].totalSpent)

        val filteredSubs = expenseDao.getSubcategorySpendingForCategory(
            projectId = "p1",
            categoryId = "c1",
            startDate = 50L,
            endDate = 250L
        ).first()
        assertEquals(3, filteredSubs.size)
        assertEquals("s2", filteredSubs[0].subcategoryId)
        assertEquals(2000L, filteredSubs[0].totalSpent)

        assertEquals("s1", filteredSubs[1].subcategoryId)
        assertEquals(1000L, filteredSubs[1].totalSpent)

        assertEquals(null, filteredSubs[2].subcategoryId)
        assertEquals(500L, filteredSubs[2].totalSpent)
    }
}
