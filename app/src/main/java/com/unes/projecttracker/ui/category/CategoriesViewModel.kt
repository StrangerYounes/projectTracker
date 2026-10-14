package com.unes.projecttracker.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val active: List<Category> = emptyList(),
    val archived: List<Category> = emptyList(),
    val usage: Map<String, Int> = emptyMap(),
    val showArchived: Boolean = false,
    val isLoading: Boolean = true,
    val isFormOpen: Boolean = false,
    val categoryToEdit: Category? = null,
    val nameValidationError: String? = null,
    val categoryToArchive: Category? = null,
    val categoryToMerge: Category? = null,
    val message: UiMessage? = null
)

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(categoryRepository.getCategories(includeArchived = true), expenseRepository.getCategoryUsage()) { c, u -> c to u }
                .collect { (categories, usage) ->
                    val (archived, active) = categories.partition { it.isArchived }
                    _uiState.update { it.copy(active = active, archived = archived, usage = usage, isLoading = false) }
                }
        }
    }

    fun toggleShowArchived() = _uiState.update { it.copy(showArchived = !it.showArchived) }

    fun openCreateDialog() = _uiState.update { it.copy(isFormOpen = true, categoryToEdit = null, nameValidationError = null) }
    fun openEditDialog(category: Category) = _uiState.update { it.copy(isFormOpen = true, categoryToEdit = category, nameValidationError = null) }
    fun closeDialog() = _uiState.update { it.copy(isFormOpen = false, categoryToEdit = null, nameValidationError = null) }

    fun saveCategory(name: String, iconIdentifier: String, iconColor: String) {
        val editing = _uiState.value.categoryToEdit
        viewModelScope.launch {
            val result = if (editing == null) categoryRepository.createCategory(name, iconIdentifier, iconColor).map { }
            else categoryRepository.updateCategory(editing.id, name, iconIdentifier, iconColor)
            result.fold(
                onSuccess = { closeDialog(); showMessage(if (editing == null) "Category created" else "Category updated") },
                onFailure = { e -> _uiState.update { it.copy(nameValidationError = friendly(e.message)) } }
            )
        }
    }

    private fun friendly(message: String?) = when (message) {
        "Category name is required" -> "Enter a name"
        "Category name must be unique" -> "You already have a category with this name"
        else -> message ?: "Couldn't save"
    }

    fun requestArchiveCategory(category: Category) = _uiState.update { it.copy(categoryToArchive = category) }
    fun cancelArchiveCategory() = _uiState.update { it.copy(categoryToArchive = null) }

    fun confirmArchiveCategory() {
        val category = _uiState.value.categoryToArchive ?: return
        _uiState.update { it.copy(categoryToArchive = null) }
        viewModelScope.launch {
            categoryRepository.archiveCategory(category.id)
            showMessage("\"${category.name}\" archived. Existing expenses keep it.")
        }
    }

    fun restoreCategory(category: Category) {
        viewModelScope.launch {
            categoryRepository.restoreCategory(category.id)
            showMessage("\"${category.name}\" restored")
        }
    }

    fun requestMerge(category: Category) = _uiState.update { it.copy(categoryToMerge = category) }
    fun cancelMerge() = _uiState.update { it.copy(categoryToMerge = null) }

    fun mergeInto(target: Category) {
        val source = _uiState.value.categoryToMerge ?: return
        _uiState.update { it.copy(categoryToMerge = null) }
        viewModelScope.launch {
            categoryRepository.mergeCategory(source.id, target.id)
            showMessage("Moved \"${source.name}\" expenses into \"${target.name}\"")
        }
    }

    fun clearNameValidationError() = _uiState.update { it.copy(nameValidationError = null) }

    private fun showMessage(text: String) = _uiState.update { it.copy(message = UiMessage(text)) }
    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        val Factory = viewModelFactory {
            initializer { CategoriesViewModel(container.categoryRepository, container.expenseRepository) }
        }
    }
}
