package com.unes.projecttracker.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface EstimateDao {
    @Query("SELECT * FROM estimates WHERE projectId = :projectId")
    fun getEstimatesForProject(projectId: String): Flow<List<EstimateEntity>>

    @Query("SELECT * FROM estimates WHERE projectId = :projectId")
    suspend fun getEstimatesForProjectDirect(projectId: String): List<EstimateEntity>

    @Query("SELECT * FROM estimates WHERE categoryId = :categoryId")
    suspend fun getEstimatesForCategoryDirect(categoryId: String): List<EstimateEntity>

    @Query("SELECT * FROM estimates")
    suspend fun getAllEstimatesDirect(): List<EstimateEntity>

    @Query("SELECT * FROM estimates WHERE id = :id")
    suspend fun getEstimateByIdDirect(id: String): EstimateEntity?

    @Insert
    suspend fun insertEstimate(estimate: EstimateEntity)

    @Update
    suspend fun updateEstimate(estimate: EstimateEntity)

    @Upsert
    suspend fun upsertEstimate(estimate: EstimateEntity)

    @Query("DELETE FROM estimates WHERE id = :id")
    suspend fun deleteEstimateById(id: String)

    @Query(
        """
        SELECT categoryId, subcategoryId, SUM(amount) AS totalSpent, COUNT(*) AS count
        FROM expenses
        WHERE projectId = :projectId
        GROUP BY categoryId, subcategoryId
        """
    )
    fun getLineSpending(projectId: String): Flow<List<LineSpendingEntity>>
}
