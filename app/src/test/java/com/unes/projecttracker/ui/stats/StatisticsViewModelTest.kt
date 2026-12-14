package com.unes.projecttracker.ui.stats

import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.testutil.FakeDatabase
import com.unes.projecttracker.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class StatisticsViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: FakeDatabase
    private val today = 20_500L

    private fun vm() = StatisticsViewModel(
        "p", ProjectRepository(db.projectDao), ExpenseRepository(db.expenseDao),
        CategoryRepository(db.categoryDao, db.expenseDao), clock = { today },
        estimateRepository = EstimateRepository(db.estimateDao)
    )

    @Before
    fun setUp() {
        db = FakeDatabase().apply {
            seedCategory("a", "A")
            seedCategory("b", "B")
            seedSubcategory("a1", "a", "A1")
            seedProject("p", budget = 10_000)
            // 60 days of history: 100/day for the first 30 days, 200/day for the last 30.
            for (i in 0 until 60) {
                val day = today - 59 + i
                seedExpense("e$i", "p", if (i < 30) 100 else 200, day, if (i % 2 == 0) "a" else "b",
                    subcategoryId = if (i == 0) "a1" else null, payee = if (i % 3 == 0) "Shop" else null)
            }
        }
    }

    @Test
    fun summaryAndAutoGrouping() {
        val s = vm().uiState.value
        assertEquals(9_000L, s.summary.totalSpent)
        assertEquals(60, s.summary.transactionCount)
        assertEquals(150L, s.dailyAverage)
        assertEquals(TimeGrouping.WEEK, s.grouping)
        assertEquals(2, s.categorySpending.size)
        assertEquals("Shop", s.topPayees.single().payee)
        assertEquals(200L, s.largestExpenses.first().amount)
    }

    @Test
    fun budgetForecast_usesRecentPace() {
        val b = vm().uiState.value.budget!!
        assertEquals(9_000L, b.spent)
        assertEquals(200.0, b.dailyPace, 0.001)
        assertEquals(today + 5, b.projectedBudgetDay) // 1,000 left at 200/day
    }

    @Test
    fun overBudget_hasNoProjection() {
        db.seedExpense("big", "p", 5_000, today, "a")
        assertNull(vm().uiState.value.budget!!.projectedBudgetDay)
    }

    @Test
    fun periodAndCategoryFilters() {
        val vm = vm()
        vm.setPeriod(StatsPeriod.LAST_30)
        assertEquals(today - 29, vm.uiState.value.filter.startDate)
        assertEquals(6_000L, vm.uiState.value.summary.totalSpent)
        assertEquals(TimeGrouping.DAY, vm.uiState.value.grouping)
        assertEquals(30, vm.uiState.value.buckets.size)

        vm.toggleCategoryFilter("a")
        assertEquals(3_000L, vm.uiState.value.summary.totalSpent)
        vm.clearCategoryFilter()
        vm.setGrouping(TimeGrouping.MONTH)
        assertEquals(TimeGrouping.MONTH, vm.uiState.value.grouping)
        vm.setPeriod(StatsPeriod.ALL)
        assertEquals(9_000L, vm.uiState.value.summary.totalSpent)
    }

    @Test
    fun expandingCategory_loadsSubcategories() {
        val vm = vm()
        vm.toggleExpanded("a")
        val subs = vm.uiState.value.subcategorySpending["a"]
        assertNotNull(subs)
        assertEquals(setOf("A1", "No subcategory"), subs!!.map { it.subcategoryName }.toSet())
    }

    @Test
    fun estimates_areAllTimeAndFlagOverEstimateCategories() {
        db.seedEstimate("p", "a", amount = 4_000) // A spent 30 * 150 = 4,500: over
        db.seedEstimate("p", "b", amount = 5_000) // B spent 4,500: under
        val vm = vm()
        val r = vm.uiState.value.estimates
        assertEquals(9_000L, r.totalEstimate)
        assertEquals(9_000L, r.spentOnEstimated)
        assertEquals(listOf("a"), r.overEstimate.map { it.category.id })

        // Filters don't change the (whole-project) estimates.
        vm.setPeriod(StatsPeriod.LAST_30)
        assertEquals(9_000L, vm.uiState.value.estimates.spentOnEstimated)
    }

    @Test
    fun estimates_emptyWithoutAny() {
        assertEquals(false, vm().uiState.value.estimates.hasEstimates)
    }
}
