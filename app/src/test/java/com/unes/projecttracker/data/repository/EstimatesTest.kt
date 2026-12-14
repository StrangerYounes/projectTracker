package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.testutil.FakeDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EstimatesTest {
    private lateinit var db: FakeDatabase
    private var now = 1_000L
    private lateinit var estimates: EstimateRepository
    private lateinit var categories: CategoryRepository

    @Before
    fun setUp() {
        db = FakeDatabase().apply {
            seedCategory("plaster", "Plastering")
            seedCategory("elec", "Electrical")
            seedCategory("paint", "Painting")
            seedSubcategory("labor", "plaster", "Labor")
            seedSubcategory("mat", "plaster", "Materials")
            seedSubcategory("old", "plaster", "Old", archived = true)
            seedProject("p")
            seedProject("other")
        }
        estimates = EstimateRepository(db.estimateDao) { now }
        categories = CategoryRepository(db.categoryDao, db.expenseDao, estimateDao = db.estimateDao)
    }

    private suspend fun report(projectId: String = "p") =
        estimates.getReport(projectId, categories.getCategories(includeArchived = true)).first()

    @Test
    fun report_joinsEstimatesWithSpending() = runTest {
        db.seedExpense("e1", "p", 60_000, 1, "plaster", "labor")
        db.seedExpense("e2", "p", 15_000, 2, "plaster", "mat")
        db.seedExpense("e3", "p", 5_000, 3, "plaster") // no subcategory
        db.seedExpense("e4", "p", 9_000, 3, "elec")
        db.seedExpense("x", "other", 99_999, 3, "paint") // other project: ignored
        db.seedEstimate("p", "plaster", "labor", amount = 50_000)
        db.seedEstimate("p", "plaster", "mat", amount = 20_000)

        val r = report()

        assertEquals(listOf("plaster", "elec"), r.lines.map { it.category.id }) // estimated first
        val plaster = r.lines.first()
        assertNull(plaster.ownEstimate)
        assertEquals(70_000L, plaster.estimate) // sum of subcategory estimates
        assertEquals(80_000L, plaster.spent)
        assertEquals(listOf("labor", "mat", null), plaster.subcategories.map { it.subcategoryId })
        assertEquals(50_000L, plaster.subcategories[0].estimate)
        assertEquals(5_000L, plaster.subcategories[2].spent)
        assertEquals(5_000L, plaster.spentOutsideEstimatedSubcategories)

        assertEquals(70_000L, r.totalEstimate)
        assertEquals(80_000L, r.spentOnEstimated)
        assertEquals(9_000L, r.unestimatedSpent)
        assertEquals(89_000L, r.totalSpent)
    }

    @Test
    fun report_categoryEstimateWinsOverSubcategorySum() = runTest {
        db.seedEstimate("p", "plaster", amount = 60_000)
        db.seedEstimate("p", "plaster", "labor", amount = 50_000)
        db.seedEstimate("p", "plaster", "mat", amount = 20_000)

        val plaster = report().lines.single()

        assertEquals(60_000L, plaster.estimate)
        assertEquals(70_000L, plaster.subcategoryEstimateSum)
        assertTrue(plaster.subcategoriesExceedOwn)
        assertEquals(0L, plaster.spent) // estimate without spending still shows
    }

    @Test
    fun save_insertsUpdatesAndRemoves() = runTest {
        estimates.saveCategoryEstimates("p", "plaster", 100_000, mapOf("labor" to 60_000L, "mat" to null))
        assertEquals(2, db.estimates.value.size)
        val created = db.estimates.value.getValue(EstimateEntity.keyFor("p", "plaster", null))
        assertEquals(1_000L, created.createdAt)

        now = 2_000L
        estimates.saveCategoryEstimates("p", "plaster", null, mapOf("labor" to 65_000L, "mat" to 30_000L))

        assertNull(db.estimates.value[EstimateEntity.keyFor("p", "plaster", null)])
        val labor = db.estimates.value.getValue(EstimateEntity.keyFor("p", "plaster", "labor"))
        assertEquals(65_000L, labor.amount)
        assertEquals(1_000L, labor.createdAt)
        assertEquals(2_000L, labor.updatedAt)
        assertEquals(30_000L, db.estimates.value.getValue(EstimateEntity.keyFor("p", "plaster", "mat")).amount)
    }

    @Test
    fun save_unchangedAmountKeepsTimestamp() = runTest {
        estimates.saveCategoryEstimates("p", "elec", 5_000, emptyMap())
        now = 9_000L
        estimates.saveCategoryEstimates("p", "elec", 5_000, emptyMap())
        assertEquals(1_000L, db.estimates.value.values.single().updatedAt)
    }

    @Test
    fun deletingProject_removesItsEstimates() = runTest {
        db.seedEstimate("p", "elec", amount = 1)
        db.seedEstimate("other", "elec", amount = 2)
        db.projectDao.deleteProjectById("p")
        assertEquals(listOf("other"), db.estimates.value.values.map { it.projectId })
    }

    @Test
    fun mergeCategory_foldsEstimatesIntoTarget() = runTest {
        // Source estimated per subcategory (30k total), target has its own 10k estimate.
        db.seedEstimate("p", "plaster", "labor", amount = 20_000)
        db.seedEstimate("p", "plaster", "mat", amount = 10_000)
        db.seedEstimate("p", "paint", amount = 10_000)
        // In the other project only the source has an estimate.
        db.seedEstimate("other", "plaster", amount = 7_000)

        categories.mergeCategory("plaster", "paint")

        assertFalse(db.estimates.value.values.any { it.categoryId == "plaster" })
        assertEquals(40_000L, db.estimates.value.getValue(EstimateEntity.keyFor("p", "paint", null)).amount)
        assertEquals(7_000L, db.estimates.value.getValue(EstimateEntity.keyFor("other", "paint", null)).amount)
    }

    @Test
    fun overEstimate_listsCategoriesPastTheirEstimate() = runTest {
        db.seedExpense("e1", "p", 60_000, 1, "plaster", "labor")
        db.seedExpense("e2", "p", 4_000, 1, "elec")
        db.seedExpense("e3", "p", 3_000, 1, "paint")
        db.seedEstimate("p", "plaster", amount = 50_000)
        db.seedEstimate("p", "elec", amount = 4_000) // exactly on estimate: not over

        val r = report()

        assertEquals(listOf("plaster"), r.overEstimate.map { it.category.id })
        assertEquals(54_000L, r.totalEstimate)
        assertEquals(64_000L, r.spentOnEstimated)
        assertEquals(3_000L, r.unestimatedSpent)
    }

    @Test
    fun impactOf_newExpense_countsAgainstSubcategoryThenCategory() = runTest {
        db.seedExpense("e1", "p", 40_000, 1, "plaster", "labor")
        db.seedExpense("e2", "p", 5_000, 1, "plaster", "mat")
        db.seedEstimate("p", "plaster", amount = 60_000)
        db.seedEstimate("p", "plaster", "labor", amount = 45_000)

        val impacts = report().impactOf("plaster", "labor", 10_000)

        assertEquals(listOf("Labor", "Plastering"), impacts.map { it.name })
        val labor = impacts[0]
        assertTrue(labor.isSubcategory)
        assertEquals(40_000L, labor.spentBefore)
        assertEquals(50_000L, labor.spentAfter)
        assertTrue(labor.isOverAfter)
        assertTrue(labor.tipsOver)
        val plaster = impacts[1]
        assertEquals(45_000L, plaster.spentBefore)
        assertEquals(55_000L, plaster.spentAfter)
        assertFalse(plaster.isOverAfter)

        // A subcategory without an estimate only shows the category's.
        assertEquals(listOf("Plastering"), report().impactOf("plaster", "mat", 1).map { it.name })
        // No amount typed yet: before == after.
        val empty = report().impactOf("plaster", null, null).single()
        assertEquals(empty.spentBefore, empty.spentAfter)
        // Categories without an estimate, or not selected, give nothing.
        assertTrue(report().impactOf("elec", null, 100).isEmpty())
        assertTrue(report().impactOf(null, null, 100).isEmpty())
    }

    @Test
    fun impactOf_editing_takesTheSavedExpenseOutFirst() = runTest {
        db.seedExpense("e1", "p", 40_000, 1, "plaster", "labor")
        db.seedEstimate("p", "plaster", amount = 60_000)
        db.seedEstimate("p", "plaster", "labor", amount = 45_000)
        val original = com.unes.projecttracker.data.model.Expense("e1", "p", 40_000, 1, "plaster", "labor", null, 1, 1)

        val same = report().impactOf("plaster", "labor", 40_000, original)
        assertEquals(listOf(0L, 0L), same.map { it.spentBefore })
        assertEquals(listOf(40_000L, 40_000L), same.map { it.spentAfter })

        // Moved to another subcategory: still in the category, no longer in Labor.
        db.seedEstimate("p", "plaster", "mat", amount = 1_000)
        val moved = report().impactOf("plaster", "mat", 40_000, original)
        assertEquals(listOf("Materials", "Plastering"), moved.map { it.name })
        assertEquals(listOf(0L, 0L), moved.map { it.spentBefore })
        assertTrue(moved[0].tipsOver)
    }

    @Test
    fun impactOf_skipsCategoryLineThatOnlyRepeatsTheSubcategory() = runTest {
        db.seedExpense("e1", "p", 1_000, 1, "plaster", "labor")
        db.seedEstimate("p", "plaster", "labor", amount = 5_000)

        assertEquals(listOf("Labor"), report().impactOf("plaster", "labor", 500).map { it.name })
        // Picking another subcategory still shows the category's (derived) estimate.
        assertEquals(listOf("Plastering"), report().impactOf("plaster", "mat", 500).map { it.name })
    }
}
