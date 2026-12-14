package com.unes.projecttracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Statistics queries share one filter shape: optional inclusive date bounds (epoch days)
 * and an optional category set (`filterCategories = 0` means "all categories").
 */
@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE projectId = :projectId ORDER BY expenseDate DESC, createdAt DESC")
    fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getExpenseByIdDirect(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE projectId = :projectId ORDER BY expenseDate DESC")
    suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    suspend fun getAllExpensesDirect(): List<ExpenseEntity>

    @Query(
        """
        SELECT e.categoryId
        FROM expenses e
        JOIN categories c ON e.categoryId = c.id
        WHERE e.projectId = :projectId AND c.isArchived = 0
        GROUP BY e.categoryId
        ORDER BY MAX(e.expenseDate) DESC, MAX(e.createdAt) DESC
        LIMIT :limit
        """
    )
    fun getRecentCategoryIdsForProject(projectId: String, limit: Int): Flow<List<String>>

    /** Distinct payees across all projects, most recently used first. */
    @Query(
        """
        SELECT payee FROM expenses
        WHERE payee IS NOT NULL AND payee != ''
        GROUP BY payee COLLATE NOCASE
        ORDER BY MAX(updatedAt) DESC
        LIMIT 200
        """
    )
    fun getPayees(): Flow<List<String>>

    @Query("SELECT categoryId AS id, COUNT(*) AS count FROM expenses GROUP BY categoryId")
    fun getCategoryUsage(): Flow<List<UsageCountEntity>>

    @Query("SELECT subcategoryId AS id, COUNT(*) AS count FROM expenses WHERE subcategoryId IS NOT NULL GROUP BY subcategoryId")
    fun getSubcategoryUsage(): Flow<List<UsageCountEntity>>

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity)

    @Upsert
    suspend fun upsertExpense(expense: ExpenseEntity)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    /** Moves every expense of one category into another (used when merging categories). */
    @Query("UPDATE expenses SET categoryId = :toCategoryId, subcategoryId = NULL, updatedAt = :updatedAt WHERE categoryId = :fromCategoryId")
    suspend fun reassignCategory(fromCategoryId: String, toCategoryId: String, updatedAt: Long)

    @Query(
        """
        SELECT
            COALESCE(SUM(amount), 0) AS totalSpent,
            COUNT(*) AS count,
            COALESCE(MAX(amount), 0) AS maxExpense,
            MIN(expenseDate) AS firstDay,
            MAX(expenseDate) AS lastDay
        FROM expenses
        WHERE projectId = :projectId
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
        """
    )
    fun getSummaryStats(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<ProjectSummaryStatsEntity>

    @Query(
        """
        SELECT
            e.categoryId AS categoryId,
            COALESCE(c.name, 'Unknown category') AS categoryName,
            COALESCE(c.iconIdentifier, 'category') AS categoryIcon,
            COALESCE(c.iconColor, '#FF757575') AS categoryColor,
            COALESCE(c.isArchived, 0) AS categoryIsArchived,
            SUM(e.amount) AS totalSpent,
            COUNT(*) AS count
        FROM expenses e
        LEFT JOIN categories c ON e.categoryId = c.id
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY e.categoryId
        ORDER BY totalSpent DESC
        """
    )
    fun getCategorySpending(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<CategorySpendingEntity>>

    @Query(
        """
        SELECT
            e.subcategoryId AS subcategoryId,
            s.name AS subcategoryName,
            s.iconIdentifier AS subcategoryIcon,
            s.iconColor AS subcategoryColor,
            COALESCE(s.isArchived, 0) AS subcategoryIsArchived,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        LEFT JOIN subcategories s ON e.subcategoryId = s.id
        WHERE e.projectId = :projectId
          AND e.categoryId = :categoryId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
        GROUP BY e.subcategoryId
        ORDER BY totalSpent DESC
        """
    )
    fun getSubcategorySpending(
        projectId: String,
        categoryId: String,
        startDate: Long?,
        endDate: Long?
    ): Flow<List<SubcategorySpendingEntity>>

    /** Per-day totals; week/month/year buckets are derived from these in Kotlin. */
    @Query(
        """
        SELECT expenseDate AS epochDay, SUM(amount) AS totalSpent
        FROM expenses
        WHERE projectId = :projectId
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
        GROUP BY expenseDate
        ORDER BY expenseDate ASC
        """
    )
    fun getDailyTotals(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>
    ): Flow<List<DailyTotalEntity>>

    @Query(
        """
        SELECT payee, SUM(amount) AS totalSpent, COUNT(*) AS count
        FROM expenses
        WHERE projectId = :projectId
          AND payee IS NOT NULL AND payee != ''
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
        GROUP BY payee COLLATE NOCASE
        ORDER BY totalSpent DESC
        LIMIT :limit
        """
    )
    fun getTopPayees(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>,
        limit: Int
    ): Flow<List<PayeeSpendingEntity>>

    @Query(
        """
        SELECT * FROM expenses
        WHERE projectId = :projectId
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
        ORDER BY amount DESC
        LIMIT :limit
        """
    )
    fun getLargestExpenses(
        projectId: String,
        startDate: Long?,
        endDate: Long?,
        filterCategories: Boolean,
        categoryIds: List<String>,
        limit: Int
    ): Flow<List<ExpenseEntity>>

    @Query(
        """
        SELECT e.expenseDate, p.name AS projectName, p.currency AS currency,
            c.name AS categoryName, s.name AS subcategoryName, e.payee, e.note, e.amount,
            e.projectId, e.categoryId, e.subcategoryId
        FROM expenses e
        JOIN projects p ON p.id = e.projectId
        LEFT JOIN categories c ON c.id = e.categoryId
        LEFT JOIN subcategories s ON s.id = e.subcategoryId
        WHERE (:projectId IS NULL OR e.projectId = :projectId)
        ORDER BY p.name COLLATE NOCASE, e.expenseDate, e.createdAt
        """
    )
    suspend fun getExportRows(projectId: String?): List<ExpenseExportRow>
}
