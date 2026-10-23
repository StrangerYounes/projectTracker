package com.unes.projecttracker.ui.estimates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.EstimateReport
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstimatesUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val report: EstimateReport = EstimateReport(),
    /** Every category, archived included, so lines for archived ones still resolve. */
    val categories: List<Category> = emptyList(),
    val editingCategoryId: String? = null,
    val message: UiMessage? = null
) {
    /** Active categories that don't appear in the report yet, for "add an estimate". */
    val otherCategories: List<Category>
        get() {
            val shown = report.lines.map { it.category.id }.toSet()
            return categories.filter { !it.isArchived && it.id !in shown }
        }
}

class EstimatesViewModel(
    private val projectId: String,
    projectRepository: ProjectRepository,
    categoryRepository: CategoryRepository,
    private val estimateRepository: EstimateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EstimatesUiState())
    val uiState: StateFlow<EstimatesUiState> = _uiState.asStateFlow()

    init {
        val categories = categoryRepository.getCategories(includeArchived = true)
        viewModelScope.launch {
            combine(
                projectRepository.getProject(projectId),
                categories,
                estimateRepository.getReport(projectId, categories)
            ) { project, cats, report -> Triple(project, cats, report) }
                .collect { (project, cats, report) ->
                    _uiState.update { it.copy(isLoading = false, project = project, categories = cats, report = report) }
                }
        }
    }

    fun openEditor(categoryId: String) = _uiState.update { it.copy(editingCategoryId = categoryId) }

    fun closeEditor() = _uiState.update { it.copy(editingCategoryId = null) }

    fun save(categoryId: String, categoryAmount: Long?, subcategoryAmounts: Map<String, Long?>) {
        viewModelScope.launch {
            val result = runCatching {
                estimateRepository.saveCategoryEstimates(projectId, categoryId, categoryAmount, subcategoryAmounts)
            }
            _uiState.update {
                it.copy(
                    editingCategoryId = if (result.isSuccess) null else it.editingCategoryId,
                    message = UiMessage(if (result.isSuccess) "Estimate saved" else "Couldn't save the estimate")
                )
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    companion object {
        const val ARG_PROJECT_ID = "projectId"

        val Factory = viewModelFactory {
            initializer {
                val c = container
                EstimatesViewModel(
                    projectId = checkNotNull(createSavedStateHandle().get<String>(ARG_PROJECT_ID)),
                    projectRepository = c.projectRepository,
                    categoryRepository = c.categoryRepository,
                    estimateRepository = c.estimateRepository
                )
            }
        }
    }
}
