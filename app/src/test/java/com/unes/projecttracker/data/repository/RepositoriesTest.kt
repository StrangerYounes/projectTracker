package com.unes.projecttracker.data.repository

import com.unes.projecttracker.testutil.FakeDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RepositoriesTest {
    private lateinit var db: FakeDatabase
    private var now = 1_000L
    private lateinit var projects: ProjectRepository
    private lateinit var expenses: ExpenseRepository
    private lateinit var categories: CategoryRepository

    @Before
    fun setUp() {
        db = FakeDatabase()
        projects = ProjectRepository(db.projectDao) { now }
        expenses = ExpenseRepository(db.expenseDao) { now }
        categories = CategoryRepository(db.categoryDao, db.expenseDao)
    }

    @Test
    fun createProject_trimsAndNormalizes() = runTest {
        val p = projects.createProject(ProjectInput("  Kitchen  ", "  ", "usd", budget = 0, iconIdentifier = "kitchen", color = "#FF00897B"))
        assertEquals("Kitchen", p.name)
        assertNull(p.description)
        assertEquals("USD", p.currency)
        assertNull("A zero budget means no budget", p.budget)
        assertEquals("kitchen", p.iconIdentifier)
    }

    @Test
    fun updateProject_keepsCreatedAtAndArchiving() = runTest {
        val p = projects.createProject(ProjectInput("A", null, "USD"))
        now = 2_000L
        projects.updateProject(p.id, ProjectInput("B", "desc", "EUR", budget = 10_000))
        val updated = db.projects.value.getValue(p.id)
        assertEquals(1_000L, updated.createdAt)
        assertEquals(2_000L, updated.updatedAt)
        assertEquals(10_000L, updated.budget)

        projects.setArchived(p.id, true)
        assertTrue(db.projects.value.getValue(p.id).isArchived)
    }

    @Test
    fun legacyUpdate_preservesNewFields() = runTest {
        val p = projects.createProject(ProjectInput("A", null, "USD", budget = 500, color = "#FF43A047"))
        projects.updateProject(p.id, "A2", null, "USD")
        val updated = db.projects.value.getValue(p.id)
        assertEquals(500L, updated.budget)
        assertEquals("#FF43A047", updated.color)
    }

    @Test
    fun overviews_aggregatePerProject() = runTest {
        db.seedCategory("c", "Cat")
        db.seedProject("p1")
        db.seedProject("p2")
        db.seedExpense("e1", "p1", 100, 10, "c")
        db.seedExpense("e2", "p1", 50, 12, "c")
        val overviews = projects.getProjectOverviews().first().associateBy { it.project.id }
        assertEquals(150L, overviews.getValue("p1").totalSpent)
        assertEquals(2, overviews.getValue("p1").expenseCount)
        assertEquals(12L, overviews.getValue("p1").lastExpenseDay)
        assertEquals(0, overviews.getValue("p2").expenseCount)
    }

    @Test
    fun expenses_createUpdateDeleteRestore() = runTest {
        db.seedCategory("c", "Cat")
        db.seedProject("p")
        val e = expenses.createExpense("p", ExpenseInput(1234, 100, "c", "", "  note ", "  Ahmad  "))
        assertNull(e.subcategoryId)
        assertEquals("note", e.note)
        assertEquals("Ahmad", e.payee)

        now = 5_000L
        expenses.updateExpense(e.id, ExpenseInput(999, 101, "c", null, "", ""))
        val updated = db.expenses.value.getValue(e.id)
        assertEquals(999L, updated.amount)
        assertNull(updated.note)
        assertNull(updated.payee)
        assertEquals(5_000L, updated.updatedAt)
        assertEquals(e.createdAt, updated.createdAt)

        val snapshot = expenses.getExpensesForProject("p").first().single()
        expenses.deleteExpense(e.id)
        assertTrue(db.expenses.value.isEmpty())
        expenses.restoreExpense(snapshot)
        assertEquals(snapshot.id, db.expenses.value.values.single().id)
    }

    @Test
    fun payees_areDistinctMostRecentFirst() = runTest {
        db.seedCategory("c", "Cat")
        db.seedProject("p")
        db.seedExpense("e1", "p", 1, 1, "c", payee = "Ahmad", updatedAt = 1)
        db.seedExpense("e2", "p", 1, 1, "c", payee = "ahmad", updatedAt = 2)
        db.seedExpense("e3", "p", 1, 1, "c", payee = "Hardware Co", updatedAt = 3)
        val payees = expenses.getPayees().first()
        assertEquals(2, payees.size)
        assertEquals("Hardware Co", payees.first())
    }

    @Test
    fun categories_uniqueNamesCaseInsensitive() = runTest {
        assertTrue(categories.createCategory("Tools", "build", "#FF000000").isSuccess)
        assertTrue(categories.createCategory("tools", "build", "#FF000000").isFailure)
        assertTrue(categories.createCategory("   ", "build", "#FF000000").isFailure)
        val tools = db.categories.value.values.single()
        assertTrue(categories.updateCategory(tools.id, "Tools & gear", "handyman", "").isSuccess)
        assertEquals("handyman", db.categories.value.getValue(tools.id).iconIdentifier)
        assertEquals("#FF000000", db.categories.value.getValue(tools.id).iconColor) // blank keeps old
    }

    @Test
    fun subcategories_createUpdateArchive() = runTest {
        db.seedCategory("c", "Materials")
        val sub = categories.createSubcategory("c", "Cement", "foundation", "").getOrThrow()
        assertTrue(categories.createSubcategory("c", "cement", "", "").isFailure)
        assertTrue(categories.updateSubcategory(sub.id, "c", "Concrete", "", "").isSuccess)
        assertEquals("Concrete", db.subcategories.value.getValue(sub.id).name)
        categories.archiveSubcategory(sub.id)
        assertTrue(categories.getSubcategoriesForCategory("c").first().isEmpty())
        categories.restoreSubcategory(sub.id)
        assertEquals(1, categories.getSubcategoriesForCategory("c").first().size)
    }

    @Test
    fun mergeCategory_movesExpensesAndArchivesSource() = runTest {
        db.seedCategory("a", "Labour")
        db.seedCategory("b", "Labor")
        db.seedSubcategory("sa", "a", "Plumber")
        db.seedProject("p")
        db.seedExpense("e1", "p", 100, 1, "a", "sa")
        db.seedExpense("e2", "p", 100, 1, "b")

        categories.mergeCategory("a", "b")

        assertTrue(db.expenses.value.values.all { it.categoryId == "b" })
        assertNull(db.expenses.value.getValue("e1").subcategoryId)
        assertTrue(db.categories.value.getValue("a").isArchived)
        assertFalse(db.categories.value.getValue("b").isArchived)
    }
}
