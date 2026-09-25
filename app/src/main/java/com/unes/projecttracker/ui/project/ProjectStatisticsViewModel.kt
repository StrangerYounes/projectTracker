package com.unes.projecttracker.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectSummaryStats
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ProjectStatisticsUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val summaryStats: ProjectSummaryStats = ProjectSummaryStats(),
    val categorySpending: List<CategorySpending> = emptyList()
)

class ProjectStatisticsViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectStatisticsUiState())
    val uiState: StateFlow<ProjectStatisticsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                projectRepository.getProject(projectId),
                expenseRepository.getSummaryStatsForProject(projectId),
                expenseRepository.getCategorySpendingForProject(projectId)
            ) { project, summaryStats, categorySpending ->
                ProjectStatisticsUiState(
                    isLoading = false,
                    project = project,
                    summaryStats = summaryStats,
                    categorySpending = categorySpending
                )
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    class Factory(
        private val projectId: String,
        private val projectRepository: ProjectRepository,
        private val expenseRepository: ExpenseRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectStatisticsViewModel(
                projectId = projectId,
                projectRepository = projectRepository,
                expenseRepository = expenseRepository
            ) as T
        }
    }
}
