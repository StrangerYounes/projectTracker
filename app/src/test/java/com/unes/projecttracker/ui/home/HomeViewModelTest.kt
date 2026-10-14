package com.unes.projecttracker.ui.home

import com.unes.projecttracker.data.repository.ProjectInput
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

class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: FakeDatabase
    private val today = DateUtils.todayEpochDay()

    private fun vm() = HomeViewModel(ProjectRepository(db.projectDao), FakeDataTransfer())

    @Before
    fun setUp() {
        db = FakeDatabase().apply {
            seedCategory("c", "C")
            seedProject("usd1", currency = "USD")
            seedProject("usd2", currency = "USD")
            seedProject("jpy", currency = "JPY")
            seedProject("arch", archived = true)
            seedExpense("e1", "usd1", 100, today, "c")
            seedExpense("e2", "usd2", 50, today, "c")
            seedExpense("e3", "jpy", 7, today, "c")
            seedExpense("e4", "usd1", 999, today - 400, "c")
            seedExpense("e5", "arch", 1_000, today, "c")
        }
    }

    @Test
    fun splitsArchived_andTotalsThisMonthPerCurrency() {
        val s = vm().uiState.value
        assertFalse(s.isLoading)
        assertEquals(setOf("usd1", "usd2", "jpy"), s.active.map { it.project.id }.toSet())
        assertEquals(listOf("arch"), s.archived.map { it.project.id })
        assertEquals(listOf("USD" to 150L, "JPY" to 7L), s.monthTotals)
    }

    @Test
    fun creatingAProject_opensIt() {
        val vm = vm()
        vm.openCreate()
        vm.save(ProjectInput("New", null, "EUR"))
        assertNull(vm.uiState.value.editor)
        val id = vm.uiState.value.openProjectId
        assertNotNull(id)
        assertEquals("New", db.projects.value.getValue(id!!).name)
        vm.onProjectOpened()
        assertNull(vm.uiState.value.openProjectId)
    }

    @Test
    fun archiveWithUndo() {
        val vm = vm()
        val project = vm.uiState.value.active.first { it.project.id == "jpy" }.project
        vm.setArchived(project, true)
        assertTrue(db.projects.value.getValue("jpy").isArchived)
        assertEquals("Undo", vm.uiState.value.message?.actionLabel)
        vm.undoArchive()
        assertFalse(db.projects.value.getValue("jpy").isArchived)
    }

    @Test
    fun deleteRequiresConfirmation() {
        val vm = vm()
        val target = vm.uiState.value.active.first { it.project.id == "usd2" }
        vm.requestDelete(target)
        assertTrue("usd2" in db.projects.value)
        vm.confirmDelete()
        assertFalse("usd2" in db.projects.value)
        assertFalse(db.expenses.value.containsKey("e2"))
    }
}
