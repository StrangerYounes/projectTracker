package com.unes.projecttracker.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.data.repository.CategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryDetailUiState(
    val category: Category? = null,
    val subcategories: List<Subcategory> = emptyList(),
    val showArchived: Boolean = false,
    val isLoading: Boolean = true,
    val isFormOpen: Boolean = false,
    val subcategoryToEdit: Subcategory? = null,
    val nameValidationError: String? = null,
    val snackbarMessage: String? = null,
    val subcategoryToArchive: Subcategory? = null
)

class CategoryDetailViewModel(
    private val categoryId: String,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryDetailUiState())
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // Observe category
            launch {
                categoryRepository.getCategories(includeArchived = true).collect { categories ->
                    val cat = categories.find { it.id == categoryId }
                    _uiState.update { it.copy(category = cat) }
                }
            }
            // Observe subcategories
            launch {
                categoryRepository.getSubcategoriesForCategory(categoryId, includeArchived = _uiState.value.showArchived)
                    .collect { subs ->
                        _uiState.update { it.copy(subcategories = subs, isLoading = false) }
                    }
            }
        }
    }

    fun toggleShowArchived(show: Boolean) {
        _uiState.update { it.copy(showArchived = show, isLoading = true) }
        viewModelScope.launch {
            categoryRepository.getSubcategoriesForCategory(categoryId, includeArchived = show)
                .collect { subs ->
                    _uiState.update { it.copy(subcategories = subs, isLoading = false) }
                }
        }
    }

    fun openCreateDialog() {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                subcategoryToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun openEditDialog(subcategory: Subcategory) {
        _uiState.update {
            it.copy(
                isFormOpen = true,
                subcategoryToEdit = subcategory,
                nameValidationError = null
            )
        }
    }

    fun closeDialog() {
        _uiState.update {
            it.copy(
                isFormOpen = false,
                subcategoryToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun saveSubcategory(id: String?, name: String, iconIdentifier: String, iconColor: String) {
        viewModelScope.launch {
            if (id == null) {
                val result = categoryRepository.createSubcategory(categoryId, name, iconIdentifier, iconColor)
                if (result.isSuccess) {
                    closeDialog()
                    _uiState.update { it.copy(snackbarMessage = "Subcategory created successfully") }
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Failed to create subcategory"
                    _uiState.update { it.copy(nameValidationError = message) }
                }
            } else {
                val result = categoryRepository.updateSubcategory(id, categoryId, name, iconIdentifier, iconColor)
                if (result.isSuccess) {
                    closeDialog()
                    _uiState.update { it.copy(snackbarMessage = "Subcategory updated successfully") }
                } else {
                    val message = result.exceptionOrNull()?.message ?: "Failed to update subcategory"
                    _uiState.update { it.copy(nameValidationError = message) }
                }
            }
        }
    }

    fun requestArchiveSubcategory(subcategory: Subcategory) {
        _uiState.update { it.copy(subcategoryToArchive = subcategory) }
    }

    fun cancelArchiveSubcategory() {
        _uiState.update { it.copy(subcategoryToArchive = null) }
    }

    fun confirmArchiveSubcategory() {
        val subcategory = _uiState.value.subcategoryToArchive ?: return
        viewModelScope.launch {
            categoryRepository.archiveSubcategory(subcategory.id)
            _uiState.update {
                it.copy(
                    subcategoryToArchive = null,
                    snackbarMessage = "Subcategory archived. Existing expenses keep this subcategory."
                )
            }
        }
    }

    fun restoreSubcategory(subcategory: Subcategory) {
        viewModelScope.launch {
            categoryRepository.restoreSubcategory(subcategory.id)
            _uiState.update { it.copy(snackbarMessage = "Subcategory restored successfully") }
        }
    }

    fun clearNameValidationError() {
        _uiState.update { it.copy(nameValidationError = null) }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(
        private val categoryId: String,
        private val categoryRepository: CategoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CategoryDetailViewModel::class.java)) {
                return CategoryDetailViewModel(categoryId, categoryRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
