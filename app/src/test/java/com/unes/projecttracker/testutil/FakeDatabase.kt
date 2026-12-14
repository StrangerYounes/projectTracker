package com.unes.projecttracker.testutil

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.CategorySpendingEntity
import com.unes.projecttracker.data.local.DailyTotalEntity
import com.unes.projecttracker.data.local.EstimateDao
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ExpenseExportRow
import com.unes.projecttracker.data.local.LineSpendingEntity
import com.unes.projecttracker.data.local.PayeeSpendingEntity
import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.ProjectEntity
import com.unes.projecttracker.data.local.ProjectOverviewEntity
import com.unes.projecttracker.data.local.ProjectSummaryStatsEntity
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.local.SubcategorySpendingEntity
import com.unes.projecttracker.data.local.UsageCountEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * In-memory stand-in for the Room database. Tables are observable like Room's Flows,
 * and the queries mirror the SQL in the DAOs (including foreign-key style checks for
 * inserts, so tests catch writes Room would reject).
 */
class FakeDatabase {
    val projects = MutableStateFlow<Map<String, ProjectEntity>>(emptyMap())
    val categories = MutableStateFlow<Map<String, CategoryEntity>>(emptyMap())
    val subcategories = MutableStateFlow<Map<String, SubcategoryEntity>>(emptyMap())
    val expenses = MutableStateFlow<Map<String, ExpenseEntity>>(emptyMap())
    val estimates = MutableStateFlow<Map<String, EstimateEntity>>(emptyMap())

    val projectDao: ProjectDao = FakeProjectDao(this)
    val categoryDao: CategoryDao = FakeCategoryDao(this)
    val expenseDao: ExpenseDao = FakeExpenseDao(this)
    val estimateDao: EstimateDao = FakeEstimateDao(this)

    fun seedEstimate(projectId: String, categoryId: String, subcategoryId: String? = null, amount: Long, updatedAt: Long = 1L) =
        EstimateEntity(EstimateEntity.keyFor(projectId, categoryId, subcategoryId), projectId, categoryId, subcategoryId, amount, 1L, updatedAt)
            .also { estimates.value += (it.id to it) }

    fun seedCategory(id: String, name: String, archived: Boolean = false, icon: String = "category", color: String = "#FF757575", updatedAt: Long = 1L) =
        CategoryEntity(id, name, icon, color, 1L, updatedAt, archived).also { categories.value += (id to it) }

    fun seedSubcategory(id: String, categoryId: String, name: String, archived: Boolean = false) =
        SubcategoryEntity(id, categoryId, name, "category", "#FF757575", 1L, 1L, archived).also { subcategories.value += (id to it) }

    fun seedProject(id: String, name: String = "Project $id", currency: String = "USD", budget: Long? = null, archived: Boolean = false, updatedAt: Long = 1L) =
        ProjectEntity(id, name, null, currency, 1L, updatedAt, budget, null, null, archived).also { projects.value += (id to it) }

    fun seedExpense(
        id: String, projectId: String, amount: Long, day: Long, categoryId: String,
        subcategoryId: String? = null, note: String? = null, payee: String? = null, createdAt: Long = day, updatedAt: Long = day
    ) = ExpenseEntity(id, projectId, amount, day, categoryId, subcategoryId, note, createdAt, updatedAt, payee)
        .also { expenses.value += (id to it) }
}

private fun <T> fail(msg: String): T = throw IllegalStateException(msg)

private class FakeProjectDao(private val db: FakeDatabase) : ProjectDao {
    override fun getProjects() = db.projects.map { it.values.sortedByDescending { p -> p.updatedAt } }

    override fun getProjectOverviews(monthStart: Long): Flow<List<ProjectOverviewEntity>> =
        combine(db.projects, db.expenses) { projects, expenses ->
            projects.values.map { p ->
                val es = expenses.values.filter { it.projectId == p.id }
                ProjectOverviewEntity(
                    project = p,
                    totalSpent = es.sumOf { it.amount },
                    expenseCount = es.size,
                    lastExpenseDay = es.maxOfOrNull { it.expenseDate },
                    spentThisMonth = es.filter { it.expenseDate >= monthStart }.sumOf { it.amount },
                    lastActivity = maxOf(p.updatedAt, es.maxOfOrNull { it.updatedAt } ?: 0L)
                )
            }.sortedByDescending { it.lastActivity }
        }

    override fun getProjectById(id: String) = db.projects.map { it[id] }
    override suspend fun getProjectByIdDirect(id: String) = db.projects.value[id]
    override suspend fun getAllProjectsDirect() = db.projects.value.values.sortedByDescending { it.updatedAt }

    override suspend fun insertProject(project: ProjectEntity) {
        if (project.id in db.projects.value) fail<Unit>("UNIQUE constraint failed: projects.id")
        db.projects.value += (project.id to project)
    }

    override suspend fun upsertProject(project: ProjectEntity) {
        db.projects.value += (project.id to project)
    }

    override suspend fun updateProject(project: ProjectEntity) {
        if (project.id in db.projects.value) db.projects.value += (project.id to project)
    }

    override suspend fun setProjectArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        db.projects.value[id]?.let { db.projects.value += (id to it.copy(isArchived = isArchived, updatedAt = updatedAt)) }
    }

    override suspend fun deleteProjectById(id: String) {
        db.projects.value -= id
        db.expenses.value = db.expenses.value.filterValues { it.projectId != id } // ON DELETE CASCADE
        db.estimates.value = db.estimates.value.filterValues { it.projectId != id }
    }
}

private class FakeCategoryDao(private val db: FakeDatabase) : CategoryDao {
    private fun sortedCats(m: Map<String, CategoryEntity>) = m.values.sortedBy { it.name.lowercase() }
    private fun sortedSubs(m: Map<String, SubcategoryEntity>) = m.values.sortedBy { it.name.lowercase() }

    override fun getCategories() = db.categories.map { sortedCats(it).filter { c -> !c.isArchived } }
    override fun getAllCategoriesIncludeArchived() = db.categories.map { sortedCats(it) }
    override fun getSubcategoriesForCategory(categoryId: String) =
        db.subcategories.map { sortedSubs(it).filter { s -> s.categoryId == categoryId && !s.isArchived } }
    override fun getSubcategoriesForCategoryIncludeArchived(categoryId: String) =
        db.subcategories.map { sortedSubs(it).filter { s -> s.categoryId == categoryId } }
    override fun getAllSubcategories() = db.subcategories.map { sortedSubs(it).filter { s -> !s.isArchived } }
    override fun getAllSubcategoriesIncludeArchived() = db.subcategories.map { sortedSubs(it) }
    override fun getCategoryById(id: String) = db.categories.map { it[id] }
    override suspend fun getCategoryByIdDirect(id: String) = db.categories.value[id]
    override suspend fun getSubcategoryByIdDirect(id: String) = db.subcategories.value[id]
    override suspend fun getAllCategoriesDirect() = sortedCats(db.categories.value)
    override suspend fun getAllSubcategoriesDirect() = sortedSubs(db.subcategories.value)
    override suspend fun getSubcategoriesForCategoryDirect(categoryId: String) =
        sortedSubs(db.subcategories.value).filter { it.categoryId == categoryId }

    override suspend fun insertCategory(category: CategoryEntity) {
        if (category.id in db.categories.value) fail<Unit>("UNIQUE constraint failed: categories.id")
        db.categories.value += (category.id to category)
    }

    override suspend fun insertSubcategory(subcategory: SubcategoryEntity) {
        if (subcategory.id in db.subcategories.value) fail<Unit>("UNIQUE constraint failed: subcategories.id")
        if (subcategory.categoryId !in db.categories.value) fail<Unit>("FOREIGN KEY constraint failed")
        db.subcategories.value += (subcategory.id to subcategory)
    }

    override suspend fun upsertCategory(category: CategoryEntity) { db.categories.value += (category.id to category) }
    override suspend fun upsertSubcategory(subcategory: SubcategoryEntity) { db.subcategories.value += (subcategory.id to subcategory) }
    override suspend fun updateCategory(category: CategoryEntity) {
        if (category.id in db.categories.value) db.categories.value += (category.id to category)
    }
    override suspend fun updateSubcategory(subcategory: SubcategoryEntity) {
        if (subcategory.id in db.subcategories.value) db.subcategories.value += (subcategory.id to subcategory)
    }
    override suspend fun updateCategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        db.categories.value[id]?.let { db.categories.value += (id to it.copy(isArchived = isArchived, updatedAt = updatedAt)) }
    }
    override suspend fun updateSubcategoryArchived(id: String, isArchived: Boolean, updatedAt: Long) {
        db.subcategories.value[id]?.let { db.subcategories.value += (id to it.copy(isArchived = isArchived, updatedAt = updatedAt)) }
    }
}

private class FakeExpenseDao(private val db: FakeDatabase) : ExpenseDao {
    private fun Map<String, ExpenseEntity>.inProject(projectId: String) = values.filter { it.projectId == projectId }

    private fun List<ExpenseEntity>.filtered(start: Long?, end: Long?, filterCategories: Boolean, ids: List<String>) = filter {
        (start == null || it.expenseDate >= start) && (end == null || it.expenseDate <= end) &&
            (!filterCategories || it.categoryId in ids)
    }

    private fun checkRefs(e: ExpenseEntity) {
        if (e.projectId !in db.projects.value) fail<Unit>("FOREIGN KEY constraint failed: project")
        if (e.categoryId !in db.categories.value) fail<Unit>("FOREIGN KEY constraint failed: category")
        if (e.subcategoryId != null && e.subcategoryId !in db.subcategories.value) fail<Unit>("FOREIGN KEY constraint failed: subcategory")
    }

    override fun getExpensesForProject(projectId: String) = db.expenses.map { m ->
        m.inProject(projectId).sortedWith(compareByDescending<ExpenseEntity> { it.expenseDate }.thenByDescending { it.createdAt })
    }

    override suspend fun getExpenseByIdDirect(id: String) = db.expenses.value[id]
    override suspend fun getExpensesForProjectDirect(projectId: String) = db.expenses.value.inProject(projectId).sortedByDescending { it.expenseDate }
    override suspend fun getAllExpensesDirect() = db.expenses.value.values.sortedByDescending { it.expenseDate }

    override fun getRecentCategoryIdsForProject(projectId: String, limit: Int) = combine(db.expenses, db.categories) { es, cats ->
        es.inProject(projectId)
            .filter { cats[it.categoryId]?.isArchived == false }
            .groupBy { it.categoryId }
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, List<ExpenseEntity>>> { e -> e.value.maxOf { it.expenseDate } }
                .thenByDescending { e -> e.value.maxOf { it.createdAt } })
            .take(limit)
            .map { it.key }
    }

    override fun getPayees() = db.expenses.map { m ->
        m.values.filter { !it.payee.isNullOrEmpty() }
            .groupBy { it.payee!!.lowercase() }
            .values
            .sortedByDescending { g -> g.maxOf { it.updatedAt } }
            .map { it.first().payee!! }
    }

    override fun getCategoryUsage() = db.expenses.map { m ->
        m.values.groupingBy { it.categoryId }.eachCount().map { UsageCountEntity(it.key, it.value) }
    }

    override fun getSubcategoryUsage() = db.expenses.map { m ->
        m.values.mapNotNull { it.subcategoryId }.groupingBy { it }.eachCount().map { UsageCountEntity(it.key, it.value) }
    }

    override suspend fun insertExpense(expense: ExpenseEntity) {
        if (expense.id in db.expenses.value) fail<Unit>("UNIQUE constraint failed: expenses.id")
        checkRefs(expense)
        db.expenses.value += (expense.id to expense)
    }

    override suspend fun upsertExpense(expense: ExpenseEntity) {
        checkRefs(expense)
        db.expenses.value += (expense.id to expense)
    }

    override suspend fun updateExpense(expense: ExpenseEntity) {
        if (expense.id !in db.expenses.value) return
        checkRefs(expense)
        db.expenses.value += (expense.id to expense)
    }

    override suspend fun deleteExpenseById(id: String) { db.expenses.value -= id }

    override suspend fun reassignCategory(fromCategoryId: String, toCategoryId: String, updatedAt: Long) {
        db.expenses.value = db.expenses.value.mapValues { (_, e) ->
            if (e.categoryId == fromCategoryId) e.copy(categoryId = toCategoryId, subcategoryId = null, updatedAt = updatedAt) else e
        }
    }

    override fun getSummaryStats(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        db.expenses.map { m ->
            val es = m.inProject(projectId).filtered(startDate, endDate, filterCategories, categoryIds)
            ProjectSummaryStatsEntity(es.sumOf { it.amount }, es.size, es.maxOfOrNull { it.amount } ?: 0L,
                es.minOfOrNull { it.expenseDate }, es.maxOfOrNull { it.expenseDate })
        }

    override fun getCategorySpending(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        combine(db.expenses, db.categories) { m, cats ->
            m.inProject(projectId).filtered(startDate, endDate, filterCategories, categoryIds)
                .groupBy { it.categoryId }
                .map { (id, es) ->
                    val c = cats[id]
                    CategorySpendingEntity(id, c?.name ?: "Unknown category", c?.iconIdentifier ?: "category",
                        c?.iconColor ?: "#FF757575", c?.isArchived ?: false, es.sumOf { it.amount }, es.size)
                }
                .sortedByDescending { it.totalSpent }
        }

    override fun getSubcategorySpending(projectId: String, categoryId: String, startDate: Long?, endDate: Long?) =
        combine(db.expenses, db.subcategories) { m, subs ->
            m.inProject(projectId).filtered(startDate, endDate, false, emptyList())
                .filter { it.categoryId == categoryId }
                .groupBy { it.subcategoryId }
                .map { (id, es) ->
                    val s = id?.let(subs::get)
                    SubcategorySpendingEntity(id, s?.name, s?.iconIdentifier, s?.iconColor, s?.isArchived ?: false, es.sumOf { it.amount })
                }
                .sortedByDescending { it.totalSpent }
        }

    override fun getDailyTotals(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>) =
        db.expenses.map { m ->
            m.inProject(projectId).filtered(startDate, endDate, filterCategories, categoryIds)
                .groupBy { it.expenseDate }
                .map { (day, es) -> DailyTotalEntity(day, es.sumOf { it.amount }) }
                .sortedBy { it.epochDay }
        }

    override fun getTopPayees(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>, limit: Int) =
        db.expenses.map { m ->
            m.inProject(projectId).filtered(startDate, endDate, filterCategories, categoryIds)
                .filter { !it.payee.isNullOrEmpty() }
                .groupBy { it.payee!!.lowercase() }
                .map { (_, es) -> PayeeSpendingEntity(es.first().payee!!, es.sumOf { it.amount }, es.size) }
                .sortedByDescending { it.totalSpent }
                .take(limit)
        }

    override fun getLargestExpenses(projectId: String, startDate: Long?, endDate: Long?, filterCategories: Boolean, categoryIds: List<String>, limit: Int) =
        db.expenses.map { m ->
            m.inProject(projectId).filtered(startDate, endDate, filterCategories, categoryIds).sortedByDescending { it.amount }.take(limit)
        }

    override suspend fun getExportRows(projectId: String?): List<ExpenseExportRow> {
        val projects = db.projects.value
        return db.expenses.value.values
            .filter { projectId == null || it.projectId == projectId }
            .mapNotNull { e ->
                val p = projects[e.projectId] ?: return@mapNotNull null
                ExpenseExportRow(e.expenseDate, p.name, p.currency, db.categories.value[e.categoryId]?.name,
                    e.subcategoryId?.let { db.subcategories.value[it]?.name }, e.payee, e.note, e.amount,
                    e.projectId, e.categoryId, e.subcategoryId)
            }
            .sortedWith(compareBy<ExpenseExportRow> { it.projectName.lowercase() }.thenBy { it.expenseDate })
    }
}

private class FakeEstimateDao(private val db: FakeDatabase) : EstimateDao {
    private fun checkRefs(e: EstimateEntity) {
        if (e.projectId !in db.projects.value) fail<Unit>("FOREIGN KEY constraint failed: project")
        if (e.categoryId !in db.categories.value) fail<Unit>("FOREIGN KEY constraint failed: category")
        if (e.subcategoryId != null && e.subcategoryId !in db.subcategories.value) fail<Unit>("FOREIGN KEY constraint failed: subcategory")
    }

    override fun getEstimatesForProject(projectId: String) = db.estimates.map { m -> m.values.filter { it.projectId == projectId } }
    override suspend fun getEstimatesForProjectDirect(projectId: String) = db.estimates.value.values.filter { it.projectId == projectId }
    override suspend fun getEstimatesForCategoryDirect(categoryId: String) = db.estimates.value.values.filter { it.categoryId == categoryId }
    override suspend fun getAllEstimatesDirect() = db.estimates.value.values.toList()
    override suspend fun getEstimateByIdDirect(id: String) = db.estimates.value[id]

    override suspend fun insertEstimate(estimate: EstimateEntity) {
        if (estimate.id in db.estimates.value) fail<Unit>("UNIQUE constraint failed: estimates.id")
        checkRefs(estimate)
        db.estimates.value += (estimate.id to estimate)
    }

    override suspend fun updateEstimate(estimate: EstimateEntity) {
        if (estimate.id !in db.estimates.value) return
        checkRefs(estimate)
        db.estimates.value += (estimate.id to estimate)
    }

    override suspend fun upsertEstimate(estimate: EstimateEntity) {
        checkRefs(estimate)
        db.estimates.value += (estimate.id to estimate)
    }

    override suspend fun deleteEstimateById(id: String) { db.estimates.value -= id }

    override fun getLineSpending(projectId: String) = db.expenses.map { m ->
        m.values.filter { it.projectId == projectId }
            .groupBy { it.categoryId to it.subcategoryId }
            .map { (key, es) -> LineSpendingEntity(key.first, key.second, es.sumOf { it.amount }, es.size) }
    }
}
