package com.unes.projecttracker.ui.project

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectSummaryStats
import com.unes.projecttracker.data.model.SpendingOverTimePoint
import com.unes.projecttracker.data.model.StatisticsFilterState
import com.unes.projecttracker.data.model.SubcategorySpending
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

enum class FilterSheetType {
    DATE_RANGE,
    CATEGORY
}

data class ProjectStatisticsUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val summaryStats: ProjectSummaryStats = ProjectSummaryStats(),
    val categorySpending: List<CategorySpending> = emptyList(),
    val spendingOverTime: List<SpendingOverTimePoint> = emptyList(),
    val timeGrouping: TimeGrouping = TimeGrouping.MONTH,
    val filterState: StatisticsFilterState = StatisticsFilterState(),
    val availableCategories: List<Category> = emptyList(),
    val filterSheetType: FilterSheetType? = null,
    val expandedCategoryIds: Set<String> = emptySet(),
    val subcategorySpendingMap: Map<String, List<SubcategorySpending>> = emptyMap()
) {
    val isFilterSheetOpen: Boolean
        get() = filterSheetType != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectStatisticsViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val _timeGrouping = MutableStateFlow(TimeGrouping.MONTH)
    private val _filterState = MutableStateFlow(StatisticsFilterState())
    private val _filterSheetType = MutableStateFlow<FilterSheetType?>(null)
    private val _expandedCategoryIds = MutableStateFlow<Set<String>>(emptySet())

    private val _uiState = MutableStateFlow(ProjectStatisticsUiState())
    val uiState: StateFlow<ProjectStatisticsUiState> = _uiState.asStateFlow()

    init {
        val availableCategoriesFlow = combine(
            categoryRepository.getCategories(includeArchived = true),
            expenseRepository.getExpensesForProject(projectId)
        ) { allCategories, expenses ->
            val referencedCategoryIds = expenses.map { it.categoryId }.toSet()
            allCategories
                .filter { !it.isArchived || referencedCategoryIds.contains(it.id) }
                .distinctBy { it.id }
        }

        viewModelScope.launch {
            val paramsFlow = combine(
                projectRepository.getProject(projectId),
                availableCategoriesFlow,
                _timeGrouping,
                _filterState,
                _filterSheetType
            ) { project, availableCategories, timeGrouping, filterState, filterSheetType ->
                StatisticsParams(project, availableCategories, timeGrouping, filterState, filterSheetType)
            }

            combine(paramsFlow, _expandedCategoryIds) { params, expandedIds ->
                params to expandedIds
            }.flatMapLatest { (params, expandedIds) ->
                val project = params.project
                val availableCategories = params.availableCategories
                val timeGrouping = params.timeGrouping
                val filterState = params.filterState
                val filterSheetType = params.filterSheetType

                val subcategorySpendingFlow: Flow<Map<String, List<SubcategorySpending>>> = if (expandedIds.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    val flows = expandedIds.map { categoryId ->
                        expenseRepository.getSubcategorySpendingForCategory(
                            projectId = projectId,
                            categoryId = categoryId,
                            startDate = filterState.startDate,
                            endDate = filterState.endDate,
                            categoryIds = filterState.selectedCategoryIds
                        ).map { list -> categoryId to list }
                    }
                    combine(flows) { pairs ->
                        pairs.toMap()
                    }
                }

                combine(
                    expenseRepository.getSummaryStatsForProject(
                        projectId = projectId,
                        startDate = filterState.startDate,
                        endDate = filterState.endDate,
                        categoryIds = filterState.selectedCategoryIds
                    ),
                    expenseRepository.getCategorySpendingForProject(
                        projectId = projectId,
                        startDate = filterState.startDate,
                        endDate = filterState.endDate,
                        categoryIds = filterState.selectedCategoryIds
                    ),
                    expenseRepository.getSpendingOverTimeForProject(
                        projectId = projectId,
                        grouping = timeGrouping,
                        startDate = filterState.startDate,
                        endDate = filterState.endDate,
                        categoryIds = filterState.selectedCategoryIds
                    ),
                    subcategorySpendingFlow
                ) { summaryStats, categorySpending, spendingOverTime, subcategorySpendingMap ->
                    ProjectStatisticsUiState(
                        isLoading = false,
                        project = project,
                        summaryStats = summaryStats,
                        categorySpending = categorySpending,
                        spendingOverTime = spendingOverTime,
                        timeGrouping = timeGrouping,
                        filterState = filterState,
                        availableCategories = availableCategories,
                        filterSheetType = filterSheetType,
                        expandedCategoryIds = expandedIds,
                        subcategorySpendingMap = subcategorySpendingMap
                    )
                }
            }.collect { newState ->
                _uiState.value = newState
            }
        }
    }

    fun toggleCategoryExpanded(categoryId: String) {
        val current = _expandedCategoryIds.value
        _expandedCategoryIds.value = if (current.contains(categoryId)) {
            current - categoryId
        } else {
            current + categoryId
        }
    }

    fun setTimeGrouping(grouping: TimeGrouping) {
        _timeGrouping.value = grouping
    }

    fun setDateRange(startDate: Long?, endDate: Long?) {
        _filterState.value = _filterState.value.copy(
            startDate = startDate,
            endDate = endDate
        )
    }

    fun toggleCategorySelection(categoryId: String) {
        val current = _filterState.value.selectedCategoryIds
        val updated = if (current.contains(categoryId)) {
            current - categoryId
        } else {
            current + categoryId
        }
        _filterState.value = _filterState.value.copy(selectedCategoryIds = updated)
    }

    fun setSelectedCategories(categoryIds: Set<String>) {
        _filterState.value = _filterState.value.copy(selectedCategoryIds = categoryIds)
    }

    fun clearCategories() {
        _filterState.value = _filterState.value.copy(selectedCategoryIds = emptySet())
    }

    fun clearDateRange() {
        _filterState.value = _filterState.value.copy(startDate = null, endDate = null)
    }

    fun clearFilters() {
        _filterState.value = StatisticsFilterState()
    }

    fun openFilterSheet(type: FilterSheetType) {
        _filterSheetType.value = type
    }

    fun closeFilterSheet() {
        _filterSheetType.value = null
    }

    private data class StatisticsParams(
        val project: Project?,
        val availableCategories: List<Category>,
        val timeGrouping: TimeGrouping,
        val filterState: StatisticsFilterState,
        val filterSheetType: FilterSheetType?
    )

    class Factory(
        private val projectId: String,
        private val projectRepository: ProjectRepository,
        private val expenseRepository: ExpenseRepository,
        private val categoryRepository: CategoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProjectStatisticsViewModel(
                projectId = projectId,
                projectRepository = projectRepository,
                expenseRepository = expenseRepository,
                categoryRepository = categoryRepository
            ) as T
        }
    }
}
