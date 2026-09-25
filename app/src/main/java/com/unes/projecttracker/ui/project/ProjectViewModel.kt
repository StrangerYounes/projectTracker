package com.unes.projecttracker.ui.project

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.repository.BackupRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProjectViewModel(
    private val repository: ProjectRepository,
    private val expenseDao: ExpenseDao,
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectUiState())
    val uiState: StateFlow<ProjectUiState> = _uiState.asStateFlow()

    private val totalJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            repository.projects.collect { projectsList ->
                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        projects = projectsList
                    )
                }

                val currentProjectIds = projectsList.map { it.id }.toSet()
                val iterator = totalJobs.iterator()
                while (iterator.hasNext()) {
                    val entry = iterator.next()
                    if (!currentProjectIds.contains(entry.key)) {
                        entry.value.cancel()
                        iterator.remove()
                    }
                }

                for (project in projectsList) {
                    if (!totalJobs.containsKey(project.id)) {
                        totalJobs[project.id] = viewModelScope.launch {
                            expenseDao.getTotalSpentForProject(project.id).collect { total ->
                                val spent = total ?: 0L
                                _uiState.update { state ->
                                    state.copy(
                                        projectTotals = state.projectTotals + (project.id to spent)
                                    )
                                }
                            }
                        }
                    }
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
            totalJobs[project.id]?.cancel()
            totalJobs.remove(project.id)
            _uiState.update {
                it.copy(
                    projectToDelete = null,
                    projectTotals = it.projectTotals - project.id
                )
            }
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

    fun exportAll(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonString = backupRepository.exportAllProjectsJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open output stream")
                }
                _uiState.update { it.copy(snackbarMessage = "All projects exported successfully") }
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Export failed: ${e.localizedMessage ?: "Unknown error"}") }
            }
        }
    }

    fun exportProject(context: Context, projectId: String, uri: Uri) {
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

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonString = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        inputStream.bufferedReader().use { it.readText() }
                    } ?: throw IllegalStateException("Could not open input stream")
                }
                val result = backupRepository.importJson(jsonString)
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Successfully imported ${result.projectsCount} project(s) and ${result.expensesCount} expense(s)",
                        navigateToProjectList = true
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Import failed: ${e.localizedMessage ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    fun clearNavigateToProjectList() {
        _uiState.update {
            it.copy(navigateToProjectList = false)
        }
    }

    class Factory(
        private val repository: ProjectRepository,
        private val expenseDao: ExpenseDao,
        private val backupRepository: BackupRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
                return ProjectViewModel(repository, expenseDao, backupRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
