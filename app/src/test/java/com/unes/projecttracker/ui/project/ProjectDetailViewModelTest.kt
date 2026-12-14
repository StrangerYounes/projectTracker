package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.testutil.FakeDataTransfer
import com.unes.projecttracker.testutil.FakeDatabase
import com.unes.projecttracker.testutil.MainDispatcherRule
import com.unes.projecttracker.ui.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProjectDetailViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private lateinit var db: FakeDatabase
    private val today = DateUtils.todayEpochDay()

    private fun vm(openEditor: Boolean = false) = ProjectDetailViewModel(
        projectId = "p",
        openEditorOnStart = openEditor,
        projectRepository = ProjectRepository(db.projectDao),
        expenseRepository = ExpenseRepository(db.expenseDao),
        categoryRepository = CategoryRepository(db.categoryDao, db.expenseDao),
        dataTransfer = FakeDataTransfer(),
        settingsRepository = null,
        computeDispatcher = main.dispatcher,
        estimateRepository = EstimateRepository(db.estimateDao)
    )

    @Before
    fun setUp() {
        db = FakeDatabase().apply {
            seedCategory("mat", "Materials")
            seedCategory("lab", "Labor")
            seedCategory("old", "Old", archived = true)
            seedSubcategory("cem", "mat", "Cement")
            seedProject("p", "House", budget = 100_000)
            seedExpense("e1", "p", 1_000, today, "mat", "cem", note = "Bags", payee = "Ahmad", createdAt = 2)
            seedExpense("e2", "p", 2_500, today, "lab", createdAt = 1)
            seedExpense("e3", "p", 400, today - 40, "mat")
        }
    }

    private val ProjectDetailViewModel.rows get() = uiState.value.items.filterIsInstance<ExpenseListItem.Row>()

    @Test
    fun groupsByMonthAndDay_withTotals() {
        val state = vm().uiState.value
        assertEquals(3_900L, state.totalSpent)
        assertEquals(3, state.expenseCount)
        val days = state.items.filterIsInstance<ExpenseListItem.DayHeader>()
        assertEquals(listOf(3_500L, 400L), days.map { it.total })
        assertEquals("Today", days.first().label)
        val months = state.items.filterIsInstance<ExpenseListItem.MonthHeader>()
        assertTrue(months.size in 1..2)
        // Same-day rows are ordered newest first and shaped as a group.
        val todayRows = state.items.filterIsInstance<ExpenseListItem.Row>().take(2)
        assertEquals(listOf("e1", "e2"), todayRows.map { it.expense.id })
        assertEquals(listOf(RowPosition.FIRST, RowPosition.LAST), todayRows.map { it.position })
        assertEquals("Cement", todayRows.first().subcategory?.name)
        // Highest-spend category first in the filter chips.
        assertEquals(listOf("lab", "mat"), state.usedCategories.map { it.id })
    }

    @Test
    fun searchAndCategoryFilter() {
        val vm = vm()
        vm.setQuery("ahmad")
        assertEquals(listOf("e1"), vm.rows.map { it.expense.id })
        vm.setQuery("cement")
        assertEquals(listOf("e1"), vm.rows.map { it.expense.id })
        vm.setQuery("25")
        assertEquals(listOf("e2"), vm.rows.map { it.expense.id })
        assertEquals(2_500L, vm.uiState.value.filteredTotal)
        vm.setQuery("")
        vm.setCategoryFilter("mat")
        assertEquals(listOf("e1", "e3"), vm.rows.map { it.expense.id })
        assertTrue(vm.uiState.value.isFiltered)
        vm.setSearchActive(false)
        vm.setCategoryFilter(null)
        assertEquals(3, vm.rows.size)
    }

    @Test
    fun newExpense_defaultsToMostRecentCategory_andValidates() {
        val vm = vm()
        vm.openNewExpense()
        val editor = vm.uiState.value.editor!!
        assertEquals(today, editor.date)
        assertEquals("mat", editor.categoryId) // e1 was created last today

        vm.saveExpense()
        assertEquals("Enter an amount", vm.uiState.value.editor?.amountError)
        vm.onAmountChanged("abc")
        vm.saveExpense()
        assertEquals("That doesn't look like a number", vm.uiState.value.editor?.amountError)
        vm.onAmountChanged("0")
        vm.saveExpense()
        assertNotNull(vm.uiState.value.editor?.amountError)
    }

    @Test
    fun saveExpression_createsExpenseAndCloses() {
        val vm = vm()
        vm.openNewExpense()
        vm.onAmountChanged("120+35.5")
        vm.onCategorySelected("lab")
        vm.onPayeeChanged(" Hardware Co ")
        vm.onNoteChanged("Wire")
        vm.saveExpense()

        assertNull(vm.uiState.value.editor)
        val created = db.expenses.value.values.single { it.note == "Wire" }
        assertEquals(15_550L, created.amount)
        assertEquals("Hardware Co", created.payee)
        assertEquals("Saved $155.50", vm.uiState.value.message?.text)
    }

    @Test
    fun saveAndAddAnother_keepsDateAndCategory() {
        val vm = vm()
        vm.openNewExpense()
        vm.onDateChanged(today - 3)
        vm.onCategorySelected("lab")
        vm.onAmountChanged("10")
        vm.onNoteChanged("first")
        vm.saveExpense(addAnother = true)

        val editor = vm.uiState.value.editor!!
        assertEquals("", editor.amountText)
        assertEquals("", editor.note)
        assertEquals(today - 3, editor.date)
        assertEquals("lab", editor.categoryId)
        assertEquals(1, editor.savedInSession)
        assertEquals(4, db.expenses.value.size)
    }

    @Test
    fun changingCategory_dropsForeignSubcategory() {
        val vm = vm()
        vm.openExpense(vm.rows.first { it.expense.id == "e1" }.expense)
        assertEquals("cem", vm.uiState.value.editor?.subcategoryId)
        assertEquals("10", vm.uiState.value.editor?.amountText)
        vm.onCategorySelected("lab")
        assertNull(vm.uiState.value.editor?.subcategoryId)
    }

    @Test
    fun editAndDuplicate() {
        val vm = vm()
        vm.openExpense(vm.rows.first { it.expense.id == "e2" }.expense)
        vm.onAmountChanged("30")
        vm.saveExpense()
        assertEquals(3_000L, db.expenses.value.getValue("e2").amount)

        vm.openExpense(vm.rows.first { it.expense.id == "e2" }.expense)
        vm.duplicateExpense()
        assertTrue(vm.uiState.value.editor!!.isNew)
        vm.saveExpense()
        assertEquals(2, db.expenses.value.values.count { it.amount == 3_000L })
    }

    @Test
    fun deleteAndUndo() {
        val vm = vm()
        val e3 = vm.rows.first { it.expense.id == "e3" }.expense
        vm.deleteExpense(e3)
        assertFalse("e3" in db.expenses.value)
        assertEquals("Undo", vm.uiState.value.message?.actionLabel)
        vm.undoDelete()
        assertEquals(e3.amount, db.expenses.value.getValue("e3").amount)
    }

    @Test
    fun openEditorOnStart_opensNewExpenseWithRecentCategory() {
        val editor = vm(openEditor = true).uiState.value.editor
        assertNotNull(editor)
        assertEquals("mat", editor!!.categoryId) // not just the alphabetically first category
    }

    @Test
    fun deletingProject_signalsNavigation() {
        val vm = vm()
        vm.requestDeleteProject()
        vm.confirmDeleteProject()
        assertTrue(vm.uiState.value.projectDeleted)
        assertTrue(db.expenses.value.isEmpty())
    }

    @Test
    fun editor_showsEstimateImpactOfTheTypedAmount() {
        db.seedEstimate("p", "mat", amount = 2_000)
        db.seedEstimate("p", "mat", "cem", amount = 1_000)
        val vm = vm()

        vm.openNewExpense()
        vm.onCategorySelected("mat")
        vm.onSubcategorySelected("cem")
        vm.onAmountChanged("5")
        val impacts = vm.uiState.value.editorEstimateImpact
        assertEquals(listOf("Cement", "Materials"), impacts.map { it.name })
        assertEquals(listOf(1_000L, 1_400L), impacts.map { it.spentBefore })
        assertEquals(listOf(1_500L, 1_900L), impacts.map { it.spentAfter })
        assertTrue(impacts[0].tipsOver)

        // Editing e1 (10.00 in Cement): its saved amount isn't counted twice.
        vm.openExpense(vm.rows.first { it.expense.id == "e1" }.expense)
        assertEquals(listOf(1_000L, 1_400L), vm.uiState.value.editorEstimateImpact.map { it.spentAfter })

        // Duplicating turns it into a new expense that adds on top.
        vm.duplicateExpense()
        assertEquals(listOf(2_000L, 2_400L), vm.uiState.value.editorEstimateImpact.map { it.spentAfter })

        // A category without an estimate shows nothing.
        vm.onCategorySelected("lab")
        assertTrue(vm.uiState.value.editorEstimateImpact.isEmpty())
    }
}
