package com.unes.projecttracker.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategorySpending
import com.unes.projecttracker.data.model.DailyTotal
import com.unes.projecttracker.data.model.EstimateReport
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.PayeeSpending
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectSummaryStats
import com.unes.projecttracker.data.model.SpendingBucket
import com.unes.projecttracker.data.model.SpendingBuckets
import com.unes.projecttracker.data.model.StatisticsFilterState
import com.unes.projecttracker.data.model.SubcategorySpending
import com.unes.projecttracker.data.model.TimeGrouping
import com.unes.projecttracker.data.repository.CategoryRepository
import com.unes.projecttracker.data.repository.EstimateRepository
import com.unes.projecttracker.data.repository.ExpenseRepository
import com.unes.projecttracker.data.repository.ProjectRepository
import com.unes.projecttracker.ui.container
import com.unes.projecttracker.ui.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StatsPeriod(val label: String) {
    ALL("All time"),
    THIS_MONTH("This month"),
    LAST_30("Last 30 days"),
    LAST_90("Last 90 days"),
    THIS_YEAR("This year"),
    CUSTOM("Custom")
}

/** Budget progress and a simple pace-based forecast. Always all-time, ignoring filters. */
data class BudgetInsight(
    val budget: Long,
    val spent: Long,
    val cumulative: List<DailyTotal>,
    val firstDay: Long,
    val today: Long,
    /** Average spend per day used for the forecast, in minor units. */
    val dailyPace: Double,
    /** Day the budget is reached at the current pace; null if already over or no pace. */
    val projectedBudgetDay: Long?
)

data class StatisticsUiState(
    val isLoading: Boolean = true,
    val project: Project? = null,
    val period: StatsPeriod = StatsPeriod.ALL,
    val filter: StatisticsFilterState = StatisticsFilterState(),
    val grouping: TimeGrouping = TimeGrouping.MONTH,
    val summary: ProjectSummaryStats = ProjectSummaryStats(),
    /** Average per calendar day across the period (or first expense to today). */
    val dailyAverage: Long = 0L,
    val buckets: List<SpendingBucket> = emptyList(),
    val categorySpending: List<CategorySpending> = emptyList(),
    val expandedCategoryIds: Set<String> = emptySet(),
    val subcategorySpending: Map<String, List<SubcategorySpending>> = emptyMap(),
    val topPayees: List<PayeeSpending> = emptyList(),
    val largestExpenses: List<Expense> = emptyList(),
    val categories: List<Category> = emptyList(),
    val budget: BudgetInsight? = null,
    /** Estimates vs actual, all time and ignoring filters (estimates are for the whole project). */
    val estimates: EstimateReport = EstimateReport()
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatisticsViewModel(
    private val projectId: String,
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository,
    private val categoryRepository: CategoryRepository,
    private val clock: () -> Long = { DateUtils.todayEpochDay() },
    private val estimateRepository: EstimateRepository? = null
) : ViewModel() {

    private val period = MutableStateFlow(StatsPeriod.ALL)
    private val filter = MutableStateFlow(StatisticsFilterState())
    private val grouping = MutableStateFlow<TimeGrouping?>(null) // null = automatic
    private val expanded = MutableStateFlow<Set<String>>(emptySet())

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    private data class Core(
        val summary: ProjectSummaryStats,
        val daily: List<DailyTotal>,
        val categorySpending: List<CategorySpending>,
        val payees: List<PayeeSpending>,
        val largest: List<Expense>
    )

    init {
        viewModelScope.launch {
            combine(projectRepository.getProject(projectId), categoryRepository.getCategories(includeArchived = true)) { p, c -> p to c }
                .collect { (project, categories) ->
                    _uiState.update { it.copy(project = project, categories = categories) }
                }
        }

        // All-time budget insight, independent of filters.
        viewModelScope.launch {
            combine(projectRepository.getProject(projectId), expenseRepository.getDailyTotals(projectId)) { project, daily ->
                budgetInsight(project, daily)
            }.collect { insight -> _uiState.update { it.copy(budget = insight) } }
        }

        estimateRepository?.let { repo ->
            viewModelScope.launch {
                repo.getReport(projectId, categoryRepository.getCategories(includeArchived = true))
                    .collect { report -> _uiState.update { it.copy(estimates = report) } }
            }
        }

        viewModelScope.launch {
            filter.flatMapLatest { f ->
                combine(
                    expenseRepository.getSummaryStats(projectId, f),
                    expenseRepository.getDailyTotals(projectId, f),
                    expenseRepository.getCategorySpending(projectId, f),
                    expenseRepository.getTopPayees(projectId, f),
                    expenseRepository.getLargestExpenses(projectId, f)
                ) { summary, daily, categories, payees, largest -> Core(summary, daily, categories, payees, largest) }
                    .let { core -> combine(core, grouping, period) { c, g, p -> Triple(c, g, p) } }
                    .map { (core, g, p) -> Triple(core, f, g to p) }
            }.collect { (core, f, gp) ->
                val (manualGrouping, p) = gp
                val today = clock()
                val spanStart = f.startDate ?: core.summary.firstDay
                val spanEnd = f.endDate ?: today
                val effectiveGrouping = manualGrouping ?: autoGrouping(spanStart, spanEnd)
                val days = if (spanStart == null) 0L else (spanEnd - spanStart + 1).coerceAtLeast(1)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        period = p,
                        filter = f,
                        grouping = effectiveGrouping,
                        summary = core.summary,
                        dailyAverage = if (days > 0) core.summary.totalSpent / days else 0L,
                        buckets = SpendingBuckets.build(core.daily, effectiveGrouping, f.startDate, f.endDate),
                        categorySpending = core.categorySpending,
                        topPayees = core.payees,
                        largestExpenses = core.largest
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(expanded, filter) { ids, f -> ids to f }
                .flatMapLatest { (ids, f) ->
                    if (ids.isEmpty()) flowOf(emptyMap())
                    else combine(ids.map { id -> expenseRepository.getSubcategorySpending(projectId, id, f).map { id to it } }) { it.toMap() }
                }
                .collect { map -> _uiState.update { it.copy(expandedCategoryIds = expanded.value, subcategorySpending = map) } }
        }
    }

    private fun autoGrouping(start: Long?, end: Long): TimeGrouping {
        if (start == null) return TimeGrouping.MONTH
        val span = end - start
        return when {
            span <= 31 -> TimeGrouping.DAY
            span <= 190 -> TimeGrouping.WEEK
            span <= 365 * 4 -> TimeGrouping.MONTH
            else -> TimeGrouping.YEAR
        }
    }

    private fun budgetInsight(project: Project?, daily: List<DailyTotal>): BudgetInsight? {
        val budget = project?.budget?.takeIf { it > 0 } ?: return null
        val today = clock()
        val spent = daily.sumOf { it.totalSpent }
        val firstDay = daily.firstOrNull()?.epochDay ?: today
        val spanDays = (today - firstDay + 1).coerceAtLeast(1)
        // Prefer the recent pace once there's enough history; it reacts to slowdowns.
        val recent = daily.filter { it.epochDay > today - 30 }.sumOf { it.totalSpent }
        val pace = if (spanDays >= 30) recent / 30.0 else spent / spanDays.toDouble()
        val remaining = budget - spent
        val projected = if (remaining > 0 && pace > 0) today + kotlin.math.ceil(remaining / pace).toLong() else null
        return BudgetInsight(budget, spent, SpendingBuckets.cumulative(daily), firstDay, today, pace, projected)
    }

    fun setPeriod(p: StatsPeriod, customStart: Long? = null, customEnd: Long? = null) {
        val today = clock()
        val (start, end) = when (p) {
            StatsPeriod.ALL -> null to null
            StatsPeriod.THIS_MONTH -> DateUtils.monthStart(today) to today
            StatsPeriod.LAST_30 -> today - 29 to today
            StatsPeriod.LAST_90 -> today - 89 to today
            StatsPeriod.THIS_YEAR -> DateUtils.yearStart(today) to today
            StatsPeriod.CUSTOM -> customStart to customEnd
        }
        period.value = p
        grouping.value = null
        filter.update { it.copy(startDate = start, endDate = end) }
    }

    fun setGrouping(g: TimeGrouping) {
        grouping.value = g
    }

    fun toggleCategoryFilter(categoryId: String) {
        filter.update {
            val ids = it.selectedCategoryIds
            it.copy(selectedCategoryIds = if (categoryId in ids) ids - categoryId else ids + categoryId)
        }
    }

    fun clearCategoryFilter() = filter.update { it.copy(selectedCategoryIds = emptySet()) }

    fun toggleExpanded(categoryId: String) {
        expanded.update { if (categoryId in it) it - categoryId else it + categoryId }
        _uiState.update { it.copy(expandedCategoryIds = expanded.value) }
    }

    companion object {
        const val ARG_PROJECT_ID = "projectId"

        val Factory = viewModelFactory {
            initializer {
                val c = container
                StatisticsViewModel(
                    projectId = checkNotNull(createSavedStateHandle().get<String>(ARG_PROJECT_ID)),
                    projectRepository = c.projectRepository,
                    expenseRepository = c.expenseRepository,
                    categoryRepository = c.categoryRepository,
                    estimateRepository = c.estimateRepository
                )
            }
        }
    }
}
