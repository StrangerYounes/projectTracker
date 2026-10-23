package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.CategoryDao
import com.unes.projecttracker.data.local.CategoryEntity
import com.unes.projecttracker.data.local.EstimateDao
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseEntity
import com.unes.projecttracker.data.local.ProjectDao
import com.unes.projecttracker.data.local.SubcategoryEntity
import com.unes.projecttracker.data.model.BackupData
import com.unes.projecttracker.data.model.toBackup
import com.unes.projecttracker.data.model.toEntity
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import java.util.Currency

data class ImportResult(
    val projectsAdded: Int,
    val projectsUpdated: Int,
    val expensesAdded: Int,
    val expensesUpdated: Int,
    val expensesUnchanged: Int,
    val estimatesChanged: Int = 0
) {
    val projectsCount: Int get() = projectsAdded + projectsUpdated
    val expensesCount: Int get() = expensesAdded + expensesUpdated

    fun summary(): String {
        if (projectsAdded + projectsUpdated + expensesAdded + expensesUpdated + estimatesChanged == 0) {
            return "Everything in this backup is already here"
        }
        val parts = mutableListOf<String>()
        if (projectsAdded > 0) parts += plural(projectsAdded, "new project", "new projects")
        if (expensesAdded > 0) parts += plural(expensesAdded, "new expense", "new expenses")
        val updated = projectsUpdated + expensesUpdated
        if (updated > 0) parts += "$updated updated"
        if (estimatesChanged > 0) parts += plural(estimatesChanged, "estimate", "estimates")
        return "Restored " + parts.joinToString(", ")
    }

    private fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"
}

/** Thrown for backup files that cannot be imported; [message] is user-facing. */
class BackupFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

class BackupRepository(
    private val projectDao: ProjectDao,
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao,
    private val estimateDao: EstimateDao? = null,
    private val transactionRunner: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val appVersion: String? = null,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportAllProjectsJson(): String {
        val backup = BackupData(
            formatVersion = BackupData.CURRENT_VERSION,
            exportedAt = clock(),
            appVersion = appVersion,
            projects = projectDao.getAllProjectsDirect().map { it.toBackup() },
            categories = categoryDao.getAllCategoriesDirect().map { it.toBackup() },
            subcategories = categoryDao.getAllSubcategoriesDirect().map { it.toBackup() },
            expenses = expenseDao.getAllExpensesDirect().map { it.toBackup() },
            estimates = estimateDao?.getAllEstimatesDirect().orEmpty().map { it.toBackup() }
        )
        return json.encodeToString(BackupData.serializer(), backup)
    }

    suspend fun exportProjectJson(projectId: String): String {
        val project = projectDao.getProjectByIdDirect(projectId)
            ?: throw IllegalArgumentException("Project not found")
        val expenses = expenseDao.getExpensesForProjectDirect(projectId)
        val estimates = estimateDao?.getEstimatesForProjectDirect(projectId).orEmpty()

        // Categories used by this project's expenses or estimates, with all of their subcategories.
        val categories = (expenses.map { it.categoryId } + estimates.map { it.categoryId }).distinct()
            .mapNotNull { categoryDao.getCategoryByIdDirect(it) }
        val subcategories = LinkedHashMap<String, SubcategoryEntity>()
        (expenses.mapNotNull { it.subcategoryId } + estimates.mapNotNull { it.subcategoryId }).distinct().forEach { id ->
            categoryDao.getSubcategoryByIdDirect(id)?.let { subcategories[it.id] = it }
        }
        categories.forEach { cat ->
            categoryDao.getSubcategoriesForCategoryDirect(cat.id).forEach { subcategories.putIfAbsent(it.id, it) }
        }

        val backup = BackupData(
            formatVersion = BackupData.CURRENT_VERSION,
            exportedAt = clock(),
            appVersion = appVersion,
            projects = listOf(project.toBackup()),
            categories = categories.map { it.toBackup() },
            subcategories = subcategories.values.map { it.toBackup() },
            expenses = expenses.map { it.toBackup() },
            estimates = estimates.map { it.toBackup() }
        )
        return json.encodeToString(BackupData.serializer(), backup)
    }

    /** Parses and validates a backup without touching the database. */
    fun parse(jsonString: String): BackupData {
        val data = try {
            json.decodeFromString(BackupData.serializer(), jsonString)
        } catch (e: Exception) {
            throw BackupFormatException("This file isn't a Project Tracker backup, or it is damaged.", e)
        }
        validate(data)
        return data
    }

    private fun validate(data: BackupData) {
        if (data.formatVersion !in BackupData.SUPPORTED_VERSIONS) {
            throw BackupFormatException(
                "This backup was made by a newer version of the app (format ${data.formatVersion}). Please update the app first."
            )
        }
        fun requireUnique(ids: List<String>, what: String) {
            if (ids.toSet().size != ids.size) throw BackupFormatException("The backup contains duplicate $what.")
        }
        requireUnique(data.projects.map { it.id }, "projects")
        requireUnique(data.categories.map { it.id }, "categories")
        requireUnique(data.subcategories.map { it.id }, "subcategories")
        requireUnique(data.expenses.map { it.id }, "expenses")

        val projectIds = data.projects.map { it.id }.toSet()
        val categoryIds = data.categories.map { it.id }.toSet()
        val subcategoryById = data.subcategories.associateBy { it.id }

        data.projects.forEach { p ->
            if (p.name.isBlank()) throw BackupFormatException("A project in the backup has no name.")
            val validCurrency = runCatching { Currency.getInstance(p.currency.uppercase()) }.isSuccess
            if (!validCurrency) throw BackupFormatException("Project '${p.name}' uses an unknown currency (${p.currency}).")
        }
        data.categories.forEach { c ->
            if (c.name.isBlank()) throw BackupFormatException("A category in the backup has no name.")
        }
        data.subcategories.forEach { s ->
            if (s.categoryId !in categoryIds) {
                throw BackupFormatException("Subcategory '${s.name}' belongs to a category that isn't in the backup.")
            }
        }
        data.expenses.forEach { e ->
            if (e.projectId !in projectIds) throw BackupFormatException("An expense belongs to a project that isn't in the backup.")
            if (e.categoryId !in categoryIds) throw BackupFormatException("An expense uses a category that isn't in the backup.")
            if (e.subcategoryId != null) {
                val sub = subcategoryById[e.subcategoryId]
                    ?: throw BackupFormatException("An expense uses a subcategory that isn't in the backup.")
                if (sub.categoryId != e.categoryId) {
                    throw BackupFormatException("An expense's subcategory doesn't match its category.")
                }
            }
            if (e.amount < 0) throw BackupFormatException("The backup contains a negative amount.")
        }
        data.estimates.forEach { e ->
            if (e.projectId !in projectIds) throw BackupFormatException("An estimate belongs to a project that isn't in the backup.")
            if (e.categoryId !in categoryIds) throw BackupFormatException("An estimate uses a category that isn't in the backup.")
            if (e.subcategoryId != null && subcategoryById[e.subcategoryId]?.categoryId != e.categoryId) {
                throw BackupFormatException("An estimate uses a subcategory that isn't in the backup.")
            }
            if (e.amount < 0) throw BackupFormatException("The backup contains a negative estimate.")
        }
        requireUnique(data.estimates.map { EstimateEntity.keyFor(it.projectId, it.categoryId, it.subcategoryId) }, "estimates")
    }

    /**
     * Restores a backup by merging it into the existing data. Importing the same file
     * twice changes nothing.
     *
     * - Records whose id already exists are updated only if the backup copy is newer.
     * - Categories/subcategories that don't exist by id are matched by name (so restoring
     *   onto a fresh install reuses the default categories instead of duplicating them).
     * - Everything runs in one transaction: an error leaves the database untouched.
     */
    suspend fun importJson(jsonString: String): ImportResult {
        val data = parse(jsonString)

        var projectsAdded = 0
        var projectsUpdated = 0
        var expensesAdded = 0
        var expensesUpdated = 0
        var expensesUnchanged = 0
        var estimatesChanged = 0

        transactionRunner {
            // Categories
            val existingCategories = categoryDao.getAllCategoriesDirect()
            val existingCategoryIds = existingCategories.associateBy { it.id }
            val categoriesByName = existingCategories
                .sortedBy { it.isArchived } // prefer an active category on name clashes
                .groupBy { it.name.trim().lowercase() }
            val categoryIdMap = HashMap<String, String>()
            val categoryUsage = expenseDao.getCategoryUsage().first().associate { it.id to it.count }

            for (c in data.categories) {
                val existing = existingCategoryIds[c.id]
                val entity = CategoryEntity(c.id, c.name.trim(), c.iconIdentifier, c.iconColor, c.createdAt, c.updatedAt, c.isArchived)
                when {
                    existing != null -> {
                        if (c.updatedAt > existing.updatedAt) categoryDao.updateCategory(entity)
                        categoryIdMap[c.id] = c.id
                    }
                    else -> {
                        val sameName = categoriesByName[c.name.trim().lowercase()]?.firstOrNull()
                        if (sameName != null) {
                            categoryIdMap[c.id] = sameName.id
                            // An unused local category (e.g. a freshly seeded default) takes the
                            // backup's look and archived state, so restoring keeps customizations.
                            if ((categoryUsage[sameName.id] ?: 0) == 0) {
                                categoryDao.updateCategory(
                                    sameName.copy(
                                        iconIdentifier = c.iconIdentifier,
                                        iconColor = c.iconColor,
                                        isArchived = c.isArchived,
                                        updatedAt = maxOf(sameName.updatedAt, c.updatedAt)
                                    )
                                )
                            }
                        } else {
                            categoryDao.insertCategory(entity)
                            categoryIdMap[c.id] = c.id
                        }
                    }
                }
            }

            // Subcategories
            val existingSubcategories = categoryDao.getAllSubcategoriesDirect()
            val existingSubIds = existingSubcategories.associateBy { it.id }
            val subsByKey = existingSubcategories.groupBy { it.categoryId to it.name.trim().lowercase() }
            val subcategoryIdMap = HashMap<String, String>()

            for (s in data.subcategories) {
                val categoryId = categoryIdMap.getValue(s.categoryId)
                val existing = existingSubIds[s.id]
                val entity = SubcategoryEntity(s.id, categoryId, s.name.trim(), s.iconIdentifier, s.iconColor, s.createdAt, s.updatedAt, s.isArchived)
                when {
                    existing != null -> {
                        if (s.updatedAt > existing.updatedAt) categoryDao.updateSubcategory(entity)
                        subcategoryIdMap[s.id] = s.id
                    }
                    else -> {
                        val sameName = subsByKey[categoryId to s.name.trim().lowercase()]?.firstOrNull()
                        if (sameName != null) {
                            subcategoryIdMap[s.id] = sameName.id
                        } else {
                            categoryDao.insertSubcategory(entity)
                            subcategoryIdMap[s.id] = s.id
                        }
                    }
                }
            }

            // Projects
            for (p in data.projects) {
                val existing = projectDao.getProjectByIdDirect(p.id)
                val entity = p.toEntity().copy(name = p.name.trim(), currency = p.currency.uppercase())
                if (existing == null) {
                    projectDao.insertProject(entity)
                    projectsAdded++
                } else if (p.updatedAt > existing.updatedAt) {
                    projectDao.updateProject(entity)
                    projectsUpdated++
                }
            }

            // Expenses
            for (e in data.expenses) {
                val subcategoryId = e.subcategoryId?.let { subcategoryIdMap[it] }
                // A subcategory can only stay attached if it belongs to the (possibly remapped) category.
                val categoryId = categoryIdMap.getValue(e.categoryId)
                val entity = ExpenseEntity(
                    id = e.id,
                    projectId = e.projectId,
                    amount = e.amount,
                    expenseDate = e.expenseDate,
                    categoryId = categoryId,
                    subcategoryId = subcategoryId,
                    note = e.note,
                    createdAt = e.createdAt,
                    updatedAt = e.updatedAt,
                    payee = e.payee
                )
                val existing = expenseDao.getExpenseByIdDirect(e.id)
                when {
                    existing == null -> {
                        expenseDao.insertExpense(entity)
                        expensesAdded++
                    }
                    e.updatedAt > existing.updatedAt -> {
                        expenseDao.updateExpense(entity)
                        expensesUpdated++
                    }
                    else -> expensesUnchanged++
                }
            }

            // Estimates (keyed by project + category + subcategory after remapping)
            val estimates = estimateDao
            if (estimates != null) {
                for (e in data.estimates) {
                    val categoryId = categoryIdMap.getValue(e.categoryId)
                    val subcategoryId = e.subcategoryId?.let { subcategoryIdMap[it] }
                    val id = EstimateEntity.keyFor(e.projectId, categoryId, subcategoryId)
                    val entity = EstimateEntity(id, e.projectId, categoryId, subcategoryId, e.amount, e.createdAt, e.updatedAt)
                    val existing = estimates.getEstimateByIdDirect(id)
                    when {
                        existing == null -> estimates.insertEstimate(entity)
                        e.updatedAt > existing.updatedAt -> estimates.updateEstimate(entity)
                        else -> continue
                    }
                    estimatesChanged++
                }
            }
        }

        return ImportResult(projectsAdded, projectsUpdated, expensesAdded, expensesUpdated, expensesUnchanged, estimatesChanged)
    }
}
