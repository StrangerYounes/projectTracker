package com.unes.projecttracker.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.toEntity
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Currency

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val expenses: List<Expense> = emptyList(),
    val totalSpent: Long = 0L,
    val categories: List<Category> = emptyList(),
    val isAddEditExpenseDialogOpen: Boolean = false,
    val expenseToEdit: Expense? = null,
    val amountInput: String = "",
    val expenseDateEpochDay: Long = DateUtils.getCurrentEpochDay(),
    val selectedCategory: Category? = null,
    val noteInput: String = "",
    val amountValidationError: String? = null,
    val categoryValidationError: String? = null,
    val snackbarMessage: String? = null,
    val recentDeletedExpense: Expense? = null
)

class ProjectDetailViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val expenseDao: ExpenseDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailUiState())
    val uiState: StateFlow<ProjectDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                projectRepository.getProject(projectId),
                expenseRepository.getExpensesForProject(projectId),
                expenseRepository.getTotalSpentForProject(projectId),
                categoryRepository.categories
            ) { project, expenses, totalSpent, categories ->
                ProjectDetailUiState(
                    isLoading = false,
                    project = project,
                    expenses = expenses,
                    totalSpent = totalSpent,
                    categories = categories,
                    isAddEditExpenseDialogOpen = _uiState.value.isAddEditExpenseDialogOpen,
                    expenseToEdit = _uiState.value.expenseToEdit,
                    amountInput = _uiState.value.amountInput,
                    expenseDateEpochDay = _uiState.value.expenseDateEpochDay,
                    selectedCategory = _uiState.value.selectedCategory ?: categories.firstOrNull(),
                    noteInput = _uiState.value.noteInput,
                    amountValidationError = _uiState.value.amountValidationError,
                    categoryValidationError = _uiState.value.categoryValidationError,
                    snackbarMessage = _uiState.value.snackbarMessage,
                    recentDeletedExpense = _uiState.value.recentDeletedExpense
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun openAddExpenseDialog() {
        val defaultCategory = _uiState.value.categories.firstOrNull()
        _uiState.update {
            it.copy(
                isAddEditExpenseDialogOpen = true,
                expenseToEdit = null,
                amountInput = "",
                expenseDateEpochDay = DateUtils.getCurrentEpochDay(),
                selectedCategory = defaultCategory,
                noteInput = "",
                amountValidationError = null,
                categoryValidationError = null
            )
        }
    }

    fun openEditExpenseDialog(expense: Expense) {
        val project = _uiState.value.project
        val currencyCode = project?.currency ?: "USD"
        val amountStr = try {
            val currency = Currency.getInstance(currencyCode.uppercase())
            val fractionDigits = currency.defaultFractionDigits.coerceAtLeast(0)
            BigDecimal(expense.amount).movePointLeft(fractionDigits).toPlainString()
        } catch (e: Exception) {
            expense.amount.toString()
        }

        val category = _uiState.value.categories.find { it.id == expense.categoryId }
            ?: _uiState.value.categories.firstOrNull()

        _uiState.update {
            it.copy(
                isAddEditExpenseDialogOpen = true,
                expenseToEdit = expense,
                amountInput = amountStr,
                expenseDateEpochDay = expense.expenseDate,
                selectedCategory = category,
                noteInput = expense.note ?: "",
                amountValidationError = null,
                categoryValidationError = null
            )
        }
    }

    fun closeAddEditExpenseDialog() {
        _uiState.update {
            it.copy(
                isAddEditExpenseDialogOpen = false,
                expenseToEdit = null,
                amountValidationError = null,
                categoryValidationError = null
            )
        }
    }

    fun onAmountChanged(amount: String) {
        _uiState.update {
            it.copy(
                amountInput = amount,
                amountValidationError = null
            )
        }
    }

    fun onDateChanged(epochDay: Long) {
        _uiState.update {
            it.copy(expenseDateEpochDay = epochDay)
        }
    }

    fun onCategorySelected(category: Category) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                categoryValidationError = null
            )
        }
    }

    fun onNoteChanged(note: String) {
        _uiState.update {
            it.copy(noteInput = note)
        }
    }

    fun saveExpense(): Boolean {
        val state = _uiState.value
        val project = state.project ?: return false
        val amountInput = state.amountInput.trim()
        val category = state.selectedCategory

        var hasError = false
        var amountError: String? = null
        var categoryError: String? = null

        val minorUnits = MoneyUtils.parseAmountToMinorUnits(amountInput, project.currency)
        if (amountInput.isEmpty()) {
            amountError = "Amount is required"
            hasError = true
        } else if (minorUnits == null || minorUnits <= 0) {
            amountError = "Invalid amount"
            hasError = true
        }

        if (category == null) {
            categoryError = "Category is required"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    amountValidationError = amountError,
                    categoryValidationError = categoryError
                )
            }
            return false
        }

        viewModelScope.launch {
            if (state.expenseToEdit == null) {
                expenseRepository.createExpense(
                    projectId = projectId,
                    amount = minorUnits!!,
                    expenseDate = state.expenseDateEpochDay,
                    categoryId = category!!.id,
                    subcategoryId = null,
                    note = state.noteInput
                )
            } else {
                expenseRepository.updateExpense(
                    id = state.expenseToEdit.id,
                    amount = minorUnits!!,
                    expenseDate = state.expenseDateEpochDay,
                    categoryId = category!!.id,
                    subcategoryId = null,
                    note = state.noteInput
                )
            }
        }
        closeAddEditExpenseDialog()
        return true
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expense.id)
            _uiState.update {
                it.copy(
                    recentDeletedExpense = expense,
                    snackbarMessage = "Expense deleted"
                )
            }
        }
    }

    fun undoDeleteExpense() {
        val expense = _uiState.value.recentDeletedExpense ?: return
        viewModelScope.launch {
            expenseDao.insertExpense(expense.toEntity())
            _uiState.update {
                it.copy(
                    recentDeletedExpense = null,
                    snackbarMessage = "Expense restored"
                )
            }
        }
    }

    fun clearSnackbarMessage() {
        _uiState.update {
            it.copy(snackbarMessage = null)
        }
    }

    class Factory(
        private val projectId: String,
        private val projectRepository: ProjectRepository,
        private val expenseRepository: ExpenseRepository,
        private val categoryRepository: CategoryRepository,
        private val expenseDao: ExpenseDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectDetailViewModel::class.java)) {
                return ProjectDetailViewModel(
                    projectId,
                    projectRepository,
                    expenseRepository,
                    categoryRepository,
                    expenseDao
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
