package com.unes.projecttracker.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Subcategory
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

data class CategoryDetailUiState(
    val category: Category? = null,
    val usage: Map<String, Int> = emptyMap(),
    val showArchived: Boolean = false,
    val isLoading: Boolean = true,
    val isFormOpen: Boolean = false,
    val isEditingCategory: Boolean = false,
    val subcategoryToEdit: Subcategory? = null,
    val nameValidationError: String? = null,
    val message: UiMessage? = null
) {
    val active: List<Subcategory> get() = category?.subcategories?.filter { !it.isArchived }.orEmpty()
    val archived: List<Subcategory> get() = category?.subcategories?.filter { it.isArchived }.orEmpty()
}

class CategoryDetailViewModel(
    private val categoryId: String,
    private val categoryRepository: CategoryRepository,
    expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryDetailUiState())
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(categoryRepository.getCategories(includeArchived = true), expenseRepository.getSubcategoryUsage()) { c, u -> c to u }
                .collect { (categories, usage) ->
                    _uiState.update { it.copy(category = categories.find { c -> c.id == categoryId }, usage = usage, isLoading = false) }
                }
        }
    }

    fun toggleShowArchived() = _uiState.update { it.copy(showArchived = !it.showArchived) }

    fun openCreateDialog() = _uiState.update { it.copy(isFormOpen = true, subcategoryToEdit = null, isEditingCategory = false, nameValidationError = null) }
    fun openEditDialog(sub: Subcategory) = _uiState.update { it.copy(isFormOpen = true, subcategoryToEdit = sub, isEditingCategory = false, nameValidationError = null) }
    fun openEditCategory() = _uiState.update { it.copy(isFormOpen = true, subcategoryToEdit = null, isEditingCategory = true, nameValidationError = null) }
    fun closeDialog() = _uiState.update { it.copy(isFormOpen = false, subcategoryToEdit = null, isEditingCategory = false, nameValidationError = null) }

    fun save(name: String, icon: String, color: String) {
        val state = _uiState.value
        viewModelScope.launch {
            val result = when {
                state.isEditingCategory -> categoryRepository.updateCategory(categoryId, name, icon, color)
                state.subcategoryToEdit != null -> categoryRepository.updateSubcategory(state.subcategoryToEdit.id, categoryId, name, icon, color)
                else -> categoryRepository.createSubcategory(categoryId, name, icon, color).map { }
            }
            result.fold(
                onSuccess = { closeDialog() },
                onFailure = { e ->
                    val msg = when {
                        e.message?.contains("required") == true -> "Enter a name"
                        e.message?.contains("unique") == true -> "That name is already used here"
                        else -> e.message ?: "Couldn't save"
                    }
                    _uiState.update { it.copy(nameValidationError = msg) }
                }
            )
        }
    }

    fun archive(sub: Subcategory) {
        viewModelScope.launch {
            categoryRepository.archiveSubcategory(sub.id)
            _uiState.update { it.copy(message = UiMessage("\"${sub.name}\" archived")) }
        }
    }

    fun restore(sub: Subcategory) {
        viewModelScope.launch { categoryRepository.restoreSubcategory(sub.id) }
    }

    fun clearNameValidationError() = _uiState.update { it.copy(nameValidationError = null) }
    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        const val ARG_CATEGORY_ID = "categoryId"

        val Factory = viewModelFactory {
            initializer {
                CategoryDetailViewModel(
                    checkNotNull(createSavedStateHandle().get<String>(ARG_CATEGORY_ID)),
                    container.categoryRepository,
                    container.expenseRepository
                )
            }
        }
    }
}
