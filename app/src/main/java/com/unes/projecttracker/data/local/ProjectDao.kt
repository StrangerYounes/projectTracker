package com.unes.projecttracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun getProjects(): Flow<List<ProjectEntity>>

    /**
     * Every project with its aggregate spending, most recently active first.
     * [monthStart] is the epoch day of the first day of the current month.
     */
    @Query(
        """
        SELECT p.*,
            COALESCE(SUM(e.amount), 0) AS totalSpent,
            COUNT(e.id) AS expenseCount,
            MAX(e.expenseDate) AS lastExpenseDay,
            COALESCE(SUM(CASE WHEN e.expenseDate >= :monthStart THEN e.amount ELSE 0 END), 0) AS spentThisMonth,
            MAX(p.updatedAt, COALESCE(MAX(e.updatedAt), 0)) AS lastActivity
        FROM projects p
        LEFT JOIN expenses e ON e.projectId = p.id
        GROUP BY p.id
        ORDER BY lastActivity DESC
        """
    )
    fun getProjectOverviews(monthStart: Long): Flow<List<ProjectOverviewEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    fun getProjectById(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectByIdDirect(id: String): ProjectEntity?

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    suspend fun getAllProjectsDirect(): List<ProjectEntity>

    @Insert
    suspend fun insertProject(project: ProjectEntity)

    @Upsert
    suspend fun upsertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setProjectArchived(id: String, isArchived: Boolean, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)
}
