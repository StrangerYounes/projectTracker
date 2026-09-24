package com.unes.projecttracker.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val categories: List<Category> = emptyList(),
    val showArchived: Boolean = false,
    val isLoading: Boolean = true,
    val isFormOpen: Boolean = false,
    val categoryToEdit: Category? = null,
    val nameValidationError: String? = null,
    val snackbarMessage: String? = null,
    val categoryToArchive: Category? = null
)

class CategoriesViewModel(private val categoryRepository: CategoryRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            categoryRepository.getCategories(includeArchived = _uiState.value.showArchived).collect { categories ->
                _uiState.update {
                    it.copy(
                        categories = categories,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun toggleShowArchived(show: Boolean) {
        _uiState.update { it.copy(showArchived = show, isLoading = true) }
        loadCategories()
    }

    fun openCreateDialog() {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                categoryToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun openEditDialog(category: Category) {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                categoryToEdit = category,
                nameValidationError = null
            )
        }
    }

    fun closeDialog() {
        _uiState.update {
            it.copy(
                isFormOpen = false,
                categoryToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun saveCategory(id: String?, name: String, iconIdentifier: String, iconColor: String) {
        viewModelScope.launch {
            if (id == null) {
                val result = categoryRepository.createCategory(name, iconIdentifier, iconColor)
                if (result.isSuccess) {
                    closeDialog()
                    _uiState.update { it.copy(snackbarMessage = "Category created successfully") }
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Failed to create category"
                    _uiState.update { it.copy(nameValidationError = message) }
                }
            } else {
                val result = categoryRepository.updateCategory(id, name, iconIdentifier, iconColor)
                if (result.isSuccess) {
                    closeDialog()
                    _uiState.update { it.copy(snackbarMessage = "Category updated successfully") }
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Failed to update category"
                    _uiState.update { it.copy(nameValidationError = message) }
                }
            }
        }
    }

    fun requestArchiveCategory(category: Category) {
        _uiState.update { it.copy(categoryToArchive = category) }
    }

    fun cancelArchiveCategory() {
        _uiState.update { it.copy(categoryToArchive = null) }
    }

    fun confirmArchiveCategory() {
        val category = _uiState.value.categoryToArchive ?: return
        viewModelScope.launch {
            categoryRepository.archiveCategory(category.id)
            _uiState.update {
                it.copy(
                    categoryToArchive = null,
                    snackbarMessage = "Category archived. Existing expenses keep this category."
                )
            }
        }
    }

    fun restoreCategory(category: Category) {
        viewModelScope.launch {
            categoryRepository.restoreCategory(category.id)
            _uiState.update { it.copy(snackbarMessage = "Category restored successfully") }
        }
    }

    fun clearNameValidationError() {
        _uiState.update { it.copy(nameValidationError = null) }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(private val categoryRepository: CategoryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CategoriesViewModel::class.java)) {
                return CategoriesViewModel(categoryRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
