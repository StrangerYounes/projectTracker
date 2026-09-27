package com.unes.projecttracker.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE projectId = :projectId ORDER BY expenseDate DESC, updatedAt DESC")
    fun getExpensesForProject(projectId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun getExpenseById(id: String): Flow<ExpenseEntity?>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getExpenseByIdDirect(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE projectId = :projectId ORDER BY expenseDate DESC")
    suspend fun getExpensesForProjectDirect(projectId: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    suspend fun getAllExpensesDirect(): List<ExpenseEntity>

    @Query("""
        SELECT e.categoryId 
        FROM expenses e 
        JOIN categories c ON e.categoryId = c.id 
        WHERE e.projectId = :projectId AND c.isArchived = 0 
        GROUP BY e.categoryId 
        ORDER BY MAX(e.expenseDate) DESC, MAX(e.createdAt) DESC 
        LIMIT :limit
    """)
    suspend fun getRecentCategoryIdsForProjectDirect(projectId: String, limit: Int = 5): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("SELECT SUM(amount) FROM expenses WHERE projectId = :projectId")
    fun getTotalSpentForProject(projectId: String): Flow<Long?>

    @Query("""
        SELECT 
            COALESCE(SUM(amount), 0) AS totalSpent,
            COUNT(*) AS count,
            COALESCE(MAX(amount), 0) AS maxExpense
        FROM expenses
        WHERE projectId = :projectId
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
    """)
    fun getSummaryStatsForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<ProjectSummaryStatsEntity>

    @Query("""
        SELECT 
            COALESCE(SUM(amount), 0) AS totalSpent,
            COUNT(*) AS count,
            COALESCE(MAX(amount), 0) AS maxExpense
        FROM expenses
        WHERE projectId = :projectId
          AND (:startDate IS NULL OR expenseDate >= :startDate)
          AND (:endDate IS NULL OR expenseDate <= :endDate)
          AND (:filterCategories = 0 OR categoryId IN (:categoryIds))
    """)
    suspend fun getSummaryStatsForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): ProjectSummaryStatsEntity

    @Query("""
        SELECT 
            e.categoryId AS categoryId,
            COALESCE(c.name, 'Unknown Category') AS categoryName,
            COALESCE(c.iconIdentifier, 'category_default') AS categoryIcon,
            COALESCE(c.iconColor, '#9E9E9E') AS categoryColor,
            COALESCE(c.isArchived, 0) AS categoryIsArchived,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        LEFT JOIN categories c ON e.categoryId = c.id
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY e.categoryId, c.name, c.iconIdentifier, c.iconColor, c.isArchived
        ORDER BY totalSpent DESC
    """)
    fun getCategorySpendingForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<CategorySpendingEntity>>

    @Query("""
        SELECT 
            e.categoryId AS categoryId,
            COALESCE(c.name, 'Unknown Category') AS categoryName,
            COALESCE(c.iconIdentifier, 'category_default') AS categoryIcon,
            COALESCE(c.iconColor, '#9E9E9E') AS categoryColor,
            COALESCE(c.isArchived, 0) AS categoryIsArchived,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        LEFT JOIN categories c ON e.categoryId = c.id
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY e.categoryId, c.name, c.iconIdentifier, c.iconColor, c.isArchived
        ORDER BY totalSpent DESC
    """)
    suspend fun getCategorySpendingForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<CategorySpendingEntity>

    @Query("""
        SELECT 
            strftime('%Y-%m-%d', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    fun getSpendingByDayForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<SpendingOverTimeEntity>>

    @Query("""
        SELECT 
            strftime('%Y-%m-%d', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    suspend fun getSpendingByDayForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<SpendingOverTimeEntity>

    @Query("""
        SELECT 
            strftime('%Y-%W', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    fun getSpendingByWeekForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<SpendingOverTimeEntity>>

    @Query("""
        SELECT 
            strftime('%Y-%W', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    suspend fun getSpendingByWeekForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<SpendingOverTimeEntity>

    @Query("""
        SELECT 
            strftime('%Y-%m', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    fun getSpendingByMonthForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<SpendingOverTimeEntity>>

    @Query("""
        SELECT 
            strftime('%Y-%m', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    suspend fun getSpendingByMonthForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<SpendingOverTimeEntity>

    @Query("""
        SELECT 
            strftime('%Y', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    fun getSpendingByYearForProject(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<SpendingOverTimeEntity>>

    @Query("""
        SELECT 
            strftime('%Y', e.expenseDate * 86400, 'unixepoch') AS periodKey,
            MIN(e.expenseDate) AS minEpochDay,
            SUM(e.amount) AS totalSpent
        FROM expenses e
        WHERE e.projectId = :projectId
          AND (:startDate IS NULL OR e.expenseDate >= :startDate)
          AND (:endDate IS NULL OR e.expenseDate <= :endDate)
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY periodKey
        ORDER BY minEpochDay ASC
    """)
    suspend fun getSpendingByYearForProjectDirect(
        projectId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<SpendingOverTimeEntity>

    @Query("""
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
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY e.subcategoryId, s.name, s.iconIdentifier, s.iconColor, s.isArchived
        ORDER BY totalSpent DESC
    """)
    fun getSubcategorySpendingForCategory(
        projectId: String,
        categoryId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): Flow<List<SubcategorySpendingEntity>>

    @Query("""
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
          AND (:filterCategories = 0 OR e.categoryId IN (:categoryIds))
        GROUP BY e.subcategoryId, s.name, s.iconIdentifier, s.iconColor, s.isArchived
        ORDER BY totalSpent DESC
    """)
    suspend fun getSubcategorySpendingForCategoryDirect(
        projectId: String,
        categoryId: String,
        startDate: Long? = null,
        endDate: Long? = null,
        filterCategories: Boolean = false,
        categoryIds: List<String> = emptyList()
    ): List<SubcategorySpendingEntity>
}
