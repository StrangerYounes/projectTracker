package com.unes.projecttracker.ui.project

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.EstimateImpact
import com.unes.projecttracker.data.model.EstimateReport
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.data.preferences.SettingsRepository
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.DataTransfer
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ExpenseInput
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectInput
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.AmountExpression
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import com.unes.projecttracker.ui.util.UiMessage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpenseEditorState(
    /** Null when creating a new expense. */
    val expenseId: String? = null,
    val amountText: String = "",
    val date: Long = DateUtils.todayEpochDay(),
    val categoryId: String? = null,
    val subcategoryId: String? = null,
    val payee: String = "",
    val note: String = "",
    val amountError: String? = null,
    val categoryError: String? = null,
    /** Incremented after "Save & add another" so the sheet can refocus the amount. */
    val savedInSession: Int = 0,
    /** The saved expense being edited (already counted in spending); null for a new one. */
    val original: Expense? = null
) {
    val isNew: Boolean get() = expenseId == null
}

enum class RowPosition { SINGLE, FIRST, MIDDLE, LAST }

sealed interface ExpenseListItem {
    val key: String

    data class MonthHeader(val monthStart: Long, val label: String, val total: Long) : ExpenseListItem {
        override val key = "m$monthStart"
    }

    data class DayHeader(val epochDay: Long, val label: String, val total: Long) : ExpenseListItem {
        override val key = "d$epochDay"
    }

    data class Row(
        val expense: Expense,
        val category: Category?,
        val subcategory: Subcategory?,
        val position: RowPosition
    ) : ExpenseListItem {
        override val key = expense.id
    }
}

data class ProjectDetailUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val totalSpent: Long = 0L,
    val expenseCount: Int = 0,
    val spentThisMonth: Long = 0L,
    val spentLast30Days: Long = 0L,
    val categories: List<Category> = emptyList(),
    /** Categories used in this project, highest spend first (for filter chips). */
    val usedCategories: List<Category> = emptyList(),
    val recentCategoryIds: List<String> = emptyList(),
    val payees: List<String> = emptyList(),
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val categoryFilter: String? = null,
    val items: List<ExpenseListItem> = emptyList(),
    val filteredTotal: Long = 0L,
    val filteredCount: Int = 0,
    val editor: ExpenseEditorState? = null,
    val isEditingProject: Boolean = false,
    val isConfirmingDelete: Boolean = false,
    val message: UiMessage? = null,
    val projectDeleted: Boolean = false,
    val estimates: EstimateReport = EstimateReport()
) {
    val isFiltered: Boolean get() = searchQuery.isNotBlank() || categoryFilter != null

    /** The estimates the expense in the editor counts against, including its current amount. */
    val editorEstimateImpact: List<EstimateImpact>
        get() {
            val e = editor ?: return emptyList()
            val currency = project?.currency ?: return emptyList()
            val amount = MoneyUtils.parseAmountToMinorUnits(e.amountText, currency)
            return estimates.impactOf(e.categoryId, e.subcategoryId, amount, e.original)
        }
}

class ProjectDetailViewModel(
    private val projectId: String,
    openEditorOnStart: Boolean,
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val dataTransfer: DataTransfer,
    private val settingsRepository: SettingsRepository?,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val estimateRepository: EstimateRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectDetailUiState())
    val uiState: StateFlow<ProjectDetailUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow<String?>(null)
    private var lastDeleted: Expense? = null
    private var pendingOpenEditor = openEditorOnStart

    private data class Derived(
        val project: Project?,
        val categories: List<Category>,
        val items: List<ExpenseListItem>,
        val total: Long,
        val count: Int,
        val month: Long,
        val last30: Long,
        val usedCategories: List<Category>,
        val filteredTotal: Long,
        val filteredCount: Int,
        val query: String,
        val filter: String?
    )

    init {
        settingsRepository?.setLastProjectId(projectId)

        viewModelScope.launch {
            combine(
                projectRepository.getProject(projectId),
                expenseRepository.getExpensesForProject(projectId),
                categoryRepository.getCategories(includeArchived = true),
                expenseRepository.getRecentCategoryIds(projectId),
                combine(query, categoryFilter) { q, f -> q to f }
            ) { project, expenses, categories, recent, (q, filter) ->
                derive(project, expenses, categories, q, filter) to recent
            }.flowOn(computeDispatcher).collect { (d, recent) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        project = d.project,
                        categories = d.categories,
                        recentCategoryIds = recent,
                        items = d.items,
                        totalSpent = d.total,
                        expenseCount = d.count,
                        spentThisMonth = d.month,
                        spentLast30Days = d.last30,
                        usedCategories = d.usedCategories,
                        filteredTotal = d.filteredTotal,
                        filteredCount = d.filteredCount,
                        searchQuery = d.query,
                        categoryFilter = d.filter
                    )
                }
                // Opened from the launcher shortcut: wait until categories and recents are known.
                if (pendingOpenEditor && d.project != null) {
                    pendingOpenEditor = false
                    openNewExpense()
                }
            }
        }
        viewModelScope.launch {
            expenseRepository.getPayees().collect { payees -> _uiState.update { it.copy(payees = payees) } }
        }
        estimateRepository?.let { repo ->
            viewModelScope.launch {
                repo.getReport(projectId, categoryRepository.getCategories(includeArchived = true))
                    .collect { report -> _uiState.update { it.copy(estimates = report) } }
            }
        }
    }

    private fun derive(
        project: Project?,
        expenses: List<Expense>,
        categories: List<Category>,
        q: String,
        filter: String?
    ): Derived {
        val categoryById = categories.associateBy { it.id }
        val subcategoryById = categories.flatMap { it.subcategories }.associateBy { it.id }
        val today = DateUtils.todayEpochDay()
        val monthStart = DateUtils.monthStart(today)

        var total = 0L
        var month = 0L
        var last30 = 0L
        val spendByCategory = HashMap<String, Long>()
        for (e in expenses) {
            total += e.amount
            if (e.expenseDate >= monthStart) month += e.amount
            if (e.expenseDate > today - 30) last30 += e.amount
            spendByCategory[e.categoryId] = (spendByCategory[e.categoryId] ?: 0L) + e.amount
        }
        val usedCategories = spendByCategory.entries.sortedByDescending { it.value }.mapNotNull { categoryById[it.key] }
        // Drop a filter whose category no longer appears in this project.
        val activeFilter = filter?.takeIf { it in spendByCategory }

        val needle = q.trim()
        val filtered = expenses.filter { e ->
            (activeFilter == null || e.categoryId == activeFilter) &&
                (needle.isEmpty() || matches(e, needle, categoryById[e.categoryId], e.subcategoryId?.let(subcategoryById::get), project))
        }

        val items = ArrayList<ExpenseListItem>(filtered.size + 32)
        // Expenses arrive sorted by date desc.
        val byMonth = filtered.groupBy { DateUtils.monthStart(it.expenseDate) }
        for ((mStart, monthExpenses) in byMonth) {
            items += ExpenseListItem.MonthHeader(mStart, DateUtils.formatMonthYear(mStart), monthExpenses.sumOf { it.amount })
            for ((day, dayExpenses) in monthExpenses.groupBy { it.expenseDate }) {
                items += ExpenseListItem.DayHeader(day, DateUtils.formatDayHeader(day), dayExpenses.sumOf { it.amount })
                dayExpenses.forEachIndexed { index, e ->
                    val position = when {
                        dayExpenses.size == 1 -> RowPosition.SINGLE
                        index == 0 -> RowPosition.FIRST
                        index == dayExpenses.lastIndex -> RowPosition.LAST
                        else -> RowPosition.MIDDLE
                    }
                    items += ExpenseListItem.Row(e, categoryById[e.categoryId], e.subcategoryId?.let(subcategoryById::get), position)
                }
            }
        }

        return Derived(
            project = project,
            categories = categories,
            items = items,
            total = total,
            count = expenses.size,
            month = month,
            last30 = last30,
            usedCategories = usedCategories,
            filteredTotal = filtered.sumOf { it.amount },
            filteredCount = filtered.size,
            query = q,
            filter = activeFilter
        )
    }

    private fun matches(e: Expense, needle: String, category: Category?, sub: Subcategory?, project: Project?): Boolean {
        fun String?.has() = this?.contains(needle, ignoreCase = true) == true
        if (e.note.has() || e.payee.has() || category?.name.has() || sub?.name.has()) return true
        val currency = project?.currency ?: return false
        // Allow searching by amount, e.g. "125" or "125.5".
        val digits = needle.filter { it.isDigit() || it == '.' || it == ',' }
        return digits.isNotEmpty() && digits.length == needle.length &&
            MoneyUtils.toPlainString(e.amount, currency).startsWith(digits.replace(',', '.'))
    }

    // region Search & filter

    fun setSearchActive(active: Boolean) {
        _uiState.update { it.copy(isSearchActive = active) }
        if (!active) query.value = ""
    }

    fun setQuery(text: String) {
        query.value = text
        _uiState.update { it.copy(searchQuery = text) }
    }

    fun setCategoryFilter(categoryId: String?) {
        categoryFilter.value = categoryId
        _uiState.update { it.copy(categoryFilter = categoryId) }
    }

    // endregion

    // region Expense editor

    private fun defaultCategoryId(): String? {
        val state = _uiState.value
        val active = state.categories.filter { !it.isArchived }
        return state.recentCategoryIds.firstOrNull { id -> active.any { it.id == id } } ?: active.firstOrNull()?.id
    }

    fun openNewExpense() {
        _uiState.update { it.copy(editor = ExpenseEditorState(date = DateUtils.todayEpochDay(), categoryId = defaultCategoryId())) }
    }

    fun openExpense(expense: Expense) {
        val currency = _uiState.value.project?.currency ?: return
        _uiState.update {
            it.copy(
                editor = ExpenseEditorState(
                    expenseId = expense.id,
                    amountText = MoneyUtils.toInputString(expense.amount, currency),
                    date = expense.expenseDate,
                    categoryId = expense.categoryId,
                    subcategoryId = expense.subcategoryId,
                    payee = expense.payee.orEmpty(),
                    note = expense.note.orEmpty(),
                    original = expense
                )
            )
        }
    }

    fun closeEditor() = _uiState.update { it.copy(editor = null) }

    private fun updateEditor(transform: (ExpenseEditorState) -> ExpenseEditorState) {
        _uiState.update { state -> state.editor?.let { state.copy(editor = transform(it)) } ?: state }
    }

    fun onAmountChanged(text: String) = updateEditor { it.copy(amountText = text, amountError = null) }
    fun onDateChanged(epochDay: Long) = updateEditor { it.copy(date = epochDay) }
    fun onPayeeChanged(text: String) = updateEditor { it.copy(payee = text) }
    fun onNoteChanged(text: String) = updateEditor { it.copy(note = text) }

    fun onCategorySelected(categoryId: String) = updateEditor { editor ->
        val keepSub = editor.subcategoryId != null &&
            _uiState.value.categories.find { it.id == categoryId }?.subcategories?.any { it.id == editor.subcategoryId } == true
        editor.copy(categoryId = categoryId, subcategoryId = if (keepSub) editor.subcategoryId else null, categoryError = null)
    }

    fun onSubcategorySelected(subcategoryId: String?) = updateEditor { it.copy(subcategoryId = subcategoryId) }

    /** Turns the open expense into a new, unsaved copy. */
    fun duplicateExpense() = updateEditor { it.copy(expenseId = null, original = null, amountError = null, categoryError = null) }

    fun saveExpense(addAnother: Boolean = false) {
        val state = _uiState.value
        val editor = state.editor ?: return
        val project = state.project ?: return

        val minor = MoneyUtils.parseAmountToMinorUnits(editor.amountText, project.currency)
        val amountError = when {
            editor.amountText.isBlank() -> "Enter an amount"
            minor == null -> "That doesn't look like a number"
            minor <= 0 -> "The amount must be more than zero"
            else -> null
        }
        val categoryError = if (editor.categoryId == null) "Pick a category" else null
        if (amountError != null || categoryError != null) {
            updateEditor { it.copy(amountError = amountError, categoryError = categoryError) }
            return
        }

        val input = ExpenseInput(
            amount = minor!!,
            expenseDate = editor.date,
            categoryId = editor.categoryId!!,
            subcategoryId = editor.subcategoryId,
            note = editor.note,
            payee = editor.payee
        )
        viewModelScope.launch {
            if (editor.isNew) expenseRepository.createExpense(projectId, input)
            else expenseRepository.updateExpense(editor.expenseId!!, input)
        }

        val savedText = MoneyUtils.formatAmount(minor, project.currency)
        if (addAnother) {
            // Keep date and category: batches are usually entered for the same day.
            updateEditor {
                ExpenseEditorState(
                    date = it.date,
                    categoryId = it.categoryId,
                    savedInSession = it.savedInSession + 1
                )
            }
            _uiState.update { it.copy(message = UiMessage("Saved $savedText")) }
        } else {
            _uiState.update {
                it.copy(
                    editor = null,
                    message = if (editor.isNew && AmountExpression.isExpression(editor.amountText)) UiMessage("Saved $savedText") else it.message
                )
            }
        }
    }

    fun deleteExpense(expense: Expense) {
        lastDeleted = expense
        _uiState.update { it.copy(editor = null, message = UiMessage("Expense deleted", actionLabel = "Undo")) }
        viewModelScope.launch { expenseRepository.deleteExpense(expense.id) }
    }

    fun deleteEditingExpense() {
        val id = _uiState.value.editor?.expenseId ?: return
        val expense = _uiState.value.items.filterIsInstance<ExpenseListItem.Row>().find { it.expense.id == id }?.expense
        if (expense != null) deleteExpense(expense) else {
            _uiState.update { it.copy(editor = null) }
            viewModelScope.launch { expenseRepository.deleteExpense(id) }
        }
    }

    fun undoDelete() {
        val expense = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { expenseRepository.restoreExpense(expense) }
    }

    // endregion

    // region Project actions

    fun openProjectEditor() = _uiState.update { it.copy(isEditingProject = true) }
    fun closeProjectEditor() = _uiState.update { it.copy(isEditingProject = false) }

    fun saveProject(input: ProjectInput) {
        _uiState.update { it.copy(isEditingProject = false) }
        viewModelScope.launch { projectRepository.updateProject(projectId, input) }
    }

    fun toggleArchived() {
        val project = _uiState.value.project ?: return
        viewModelScope.launch {
            projectRepository.setArchived(projectId, !project.isArchived)
            _uiState.update {
                it.copy(message = UiMessage(if (project.isArchived) "Project restored" else "Project archived. Find it at the bottom of your project list."))
            }
        }
    }

    fun requestDeleteProject() = _uiState.update { it.copy(isConfirmingDelete = true) }
    fun cancelDeleteProject() = _uiState.update { it.copy(isConfirmingDelete = false) }

    fun confirmDeleteProject() {
        _uiState.update { it.copy(isConfirmingDelete = false) }
        viewModelScope.launch {
            projectRepository.deleteProject(projectId)
            if (settingsRepository?.settings?.value?.lastProjectId == projectId) settingsRepository.setLastProjectId(null)
            _uiState.update { it.copy(projectDeleted = true) }
        }
    }

    fun exportJson(uri: Uri) = viewModelScope.launch {
        _uiState.update { it.copy(message = UiMessage(dataTransfer.backupProject(projectId, uri))) }
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        _uiState.update { it.copy(message = UiMessage(dataTransfer.exportCsv(projectId, uri))) }
    }

    // endregion

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        const val ARG_PROJECT_ID = "projectId"
        const val ARG_ADD = "add"

        val Factory = viewModelFactory {
            initializer {
                val handle = createSavedStateHandle()
                val c = container
                ProjectDetailViewModel(
                    projectId = checkNotNull(handle.get<String>(ARG_PROJECT_ID)),
                    openEditorOnStart = handle.get<Boolean>(ARG_ADD) ?: false,
                    projectRepository = c.projectRepository,
                    expenseRepository = c.expenseRepository,
                    categoryRepository = c.categoryRepository,
                    dataTransfer = c.dataTransfer,
                    settingsRepository = c.settingsRepository,
                    estimateRepository = c.estimateRepository
                )
            }
        }
    }
}
