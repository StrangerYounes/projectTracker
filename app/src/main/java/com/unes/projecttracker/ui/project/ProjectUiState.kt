package com.unes.projecttracker.ui.project

import com.unes.projecttracker.data.model.Project

data class ProjectUiState(
    val isLoading: Boolean = true,
    val projects: List<Project> = emptyList(),
    val projectTotals: Map<String, Long> = emptyMap(),
    val isCreateDialogOpen: Boolean = false,
    val projectToEdit: Project? = null,
    val projectToDelete: Project? = null,
    val nameValidationError: String? = null,
    val snackbarMessage: String? = null,
    val navigateToProjectList: Boolean = false
)
