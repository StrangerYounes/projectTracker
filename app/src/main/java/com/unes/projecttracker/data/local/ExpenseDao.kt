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
    """)
    fun getSummaryStatsForProject(projectId: String): Flow<ProjectSummaryStatsEntity>

    @Query("""
        SELECT 
            COALESCE(SUM(amount), 0) AS totalSpent,
            COUNT(*) AS count,
            COALESCE(MAX(amount), 0) AS maxExpense
        FROM expenses
        WHERE projectId = :projectId
    """)
    suspend fun getSummaryStatsForProjectDirect(projectId: String): ProjectSummaryStatsEntity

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
        GROUP BY e.categoryId, c.name, c.iconIdentifier, c.iconColor, c.isArchived
        ORDER BY totalSpent DESC
    """)
    fun getCategorySpendingForProject(projectId: String): Flow<List<CategorySpendingEntity>>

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
        GROUP BY e.categoryId, c.name, c.iconIdentifier, c.iconColor, c.isArchived
        ORDER BY totalSpent DESC
    """)
    suspend fun getCategorySpendingForProjectDirect(projectId: String): List<CategorySpendingEntity>
}
