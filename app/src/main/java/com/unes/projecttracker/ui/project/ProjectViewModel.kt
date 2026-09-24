package com.unes.projecttracker.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProjectViewModel(
    private val repository: ProjectRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectUiState())
    val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.projects.collect { projectsList ->
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        projects = projectsList
                    )
                }
            }
        }
    }

    fun openCreateDialog() {
        _uiState.update {
            it.copy(
                isCreateDialogOpen = true,
                projectToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun closeCreateDialog() {
        _uiState.update {
            it.copy(
                isCreateDialogOpen = false,
                nameValidationError = null
            )
        }
    }

    fun openEditDialog(project: Project) {
        _uiState.update {
            it.copy(
                projectToEdit = project,
                isCreateDialogOpen = false,
                nameValidationError = null
            )
        }
    }

    fun closeEditDialog() {
        _uiState.update {
            it.copy(
                projectToEdit = null,
                nameValidationError = null
            )
        }
    }

    fun requestDeleteProject(project: Project) {
        _uiState.update {
            it.copy(
                projectToDelete = project
            )
        }
    }

    fun cancelDeleteProject() {
        _uiState.update {
            it.copy(
                projectToDelete = null
            )
        }
    }

    fun confirmDeleteProject() {
        val project = _uiState.value.projectToDelete ?: return
        viewModelScope.launch {
            repository.deleteProject(project.id)
            _uiState.update { it.copy(projectToDelete = null) }
        }
    }

    fun saveProject(
        id: String?,
        name: String,
        description: String?,
        currency: String
    ): Boolean {
        if (name.isBlank()) {
            _uiState.update {
                it.copy(nameValidationError = "Project name is required")
            }
            return false
        }

        viewModelScope.launch {
            if (id == null) {
                repository.createProject(
                    name = name,
                    description = description,
                    currency = currency
                )
            } else {
                repository.updateProject(
                    id = id,
                    name = name,
                    description = description,
                    currency = currency
                )
            }
        }

        if (id == null) {
            closeCreateDialog()
        } else {
            closeEditDialog()
        }
        return true
    }

    fun clearNameValidationError() {
        _uiState.update {
            it.copy(nameValidationError = null)
        }
    }

    class Factory(private val repository: ProjectRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
                return ProjectViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
