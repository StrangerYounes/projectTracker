package com.unes.projecttracker.ui.project

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.data.model.toEntity
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.util.Currency

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val expenses: List<Expense> = emptyList(),
    val totalSpent: Long = 0L,
    val categories: List<Category> = emptyList(),
    val recentCategories: List<Category> = emptyList(),
    val isAddEditExpenseDialogOpen: Boolean = false,
    val expenseToEdit: Expense? = null,
    val amountInput: String = "",
    val expenseDateEpochDay: Long = DateUtils.getCurrentEpochDay(),
    val selectedCategory: Category? = null,
    val selectedSubcategory: Subcategory? = null,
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
    private val expenseDao: ExpenseDao,
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailUiState())
    val uiState: StateFlow<ProjectDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                projectRepository.getProject(projectId),
                expenseRepository.getExpensesForProject(projectId),
                expenseRepository.getTotalSpentForProject(projectId),
                categoryRepository.getCategories(includeArchived = true),
                expenseRepository.getRecentCategoryIdsForProjectFlow(projectId, 5)
            ) { project, expenses, totalSpent, categories, recentCategoryIds ->
                val currentState = _uiState.value
                val updatedSelectedCategory = if (currentState.selectedCategory != null) {
                    categories.find { it.id == currentState.selectedCategory.id } ?: currentState.selectedCategory
                } else {
                    categories.firstOrNull { !it.isArchived } ?: categories.firstOrNull()
                }
                val updatedSelectedSubcategory = if (currentState.selectedSubcategory != null && updatedSelectedCategory != null) {
                    updatedSelectedCategory.subcategories.find { it.id == currentState.selectedSubcategory.id } ?: currentState.selectedSubcategory
                } else {
                    null
                }

                val recentCategories = recentCategoryIds.mapNotNull { id ->
                    categories.find { it.id == id && !it.isArchived }
                }

                ProjectDetailUiState(
                    isLoading = false,
                    project = project,
                    expenses = expenses,
                    totalSpent = totalSpent,
                    categories = categories,
                    recentCategories = recentCategories,
                    isAddEditExpenseDialogOpen = currentState.isAddEditExpenseDialogOpen,
                    expenseToEdit = currentState.expenseToEdit,
                    amountInput = currentState.amountInput,
                    expenseDateEpochDay = currentState.expenseDateEpochDay,
                    selectedCategory = updatedSelectedCategory,
                    selectedSubcategory = updatedSelectedSubcategory,
                    noteInput = currentState.noteInput,
                    amountValidationError = currentState.amountValidationError,
                    categoryValidationError = currentState.categoryValidationError,
                    snackbarMessage = currentState.snackbarMessage,
                    recentDeletedExpense = currentState.recentDeletedExpense
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun openAddExpenseDialog() {
        val defaultCategory = _uiState.value.categories.firstOrNull { !it.isArchived } ?: _uiState.value.categories.firstOrNull()
        _uiState.update {
            it.copy(
                isAddEditExpenseDialogOpen = true,
                expenseToEdit = null,
                amountInput = "",
                expenseDateEpochDay = DateUtils.getCurrentEpochDay(),
                selectedCategory = defaultCategory,
                selectedSubcategory = null,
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
        val subcategory = category?.subcategories?.find { it.id == expense.subcategoryId }

        _uiState.update {
            it.copy(
                isAddEditExpenseDialogOpen = true,
                expenseToEdit = expense,
                amountInput = amountStr,
                expenseDateEpochDay = expense.expenseDate,
                selectedCategory = category,
                selectedSubcategory = subcategory,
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
                selectedSubcategory = null,
                amountValidationError = null,
                categoryValidationError = null
            )
        }
    }

    fun duplicateExpense() {
        val expense = _uiState.value.expenseToEdit ?: return
        val category = _uiState.value.categories.find { it.id == expense.categoryId }
            ?: _uiState.value.categories.firstOrNull()
        val subcategory = category?.subcategories?.find { it.id == expense.subcategoryId }

        _uiState.update {
            it.copy(
                expenseToEdit = null,
                expenseDateEpochDay = expense.expenseDate,
                selectedCategory = category,
                selectedSubcategory = subcategory,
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
            val subcategoryBelongs = it.selectedSubcategory?.categoryId == category.id
            it.copy(
                selectedCategory = category,
                selectedSubcategory = if (subcategoryBelongs) it.selectedSubcategory else null,
                categoryValidationError = null
            )
        }
    }

    fun onSubcategorySelected(subcategory: Subcategory?) {
        _uiState.update {
            it.copy(selectedSubcategory = subcategory)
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
                    subcategoryId = state.selectedSubcategory?.id,
                    note = state.noteInput
                )
            } else {
                expenseRepository.updateExpense(
                    id = state.expenseToEdit.id,
                    amount = minorUnits!!,
                    expenseDate = state.expenseDateEpochDay,
                    categoryId = category!!.id,
                    subcategoryId = state.selectedSubcategory?.id,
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

    fun exportProject(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonString = backupRepository.exportProjectJson(projectId)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open output stream")
                }
                _uiState.update { it.copy(snackbarMessage = "Project exported successfully") }
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Export failed: ${e.localizedMessage ?: "Unknown error"}") }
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
        private val expenseDao: ExpenseDao,
        private val backupRepository: BackupRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectDetailViewModel::class.java)) {
                return ProjectDetailViewModel(
                    projectId,
                    projectRepository,
                    expenseRepository,
                    categoryRepository,
                    expenseDao,
                    backupRepository
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
