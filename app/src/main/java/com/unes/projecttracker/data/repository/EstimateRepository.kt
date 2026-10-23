package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.EstimateDao
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.EstimateReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class EstimateRepository(
    private val estimateDao: EstimateDao,
    private val transactionRunner: suspend (suspend () -> Unit) -> Unit = { block -> block() },
    private val clock: () -> Long = System::currentTimeMillis
) {
    fun getReport(projectId: String, categories: Flow<List<Category>>): Flow<EstimateReport> =
        combine(categories, estimateDao.getEstimatesForProject(projectId), estimateDao.getLineSpending(projectId)) { c, e, s ->
            EstimateReport.build(c, e, s)
        }

    /**
     * Saves the estimates of one category in one go: [categoryAmount] for the category as a
     * whole and [subcategoryAmounts] per subcategory. A null amount removes that estimate.
     */
    suspend fun saveCategoryEstimates(
        projectId: String,
        categoryId: String,
        categoryAmount: Long?,
        subcategoryAmounts: Map<String, Long?>
    ) {
        transactionRunner {
            val now = clock()
            val entries = mapOf<String?, Long?>(null to categoryAmount) + subcategoryAmounts
            for ((subcategoryId, amount) in entries) {
                require(amount == null || amount >= 0) { "Estimates can't be negative" }
                val id = EstimateEntity.keyFor(projectId, categoryId, subcategoryId)
                val existing = estimateDao.getEstimateByIdDirect(id)
                when {
                    amount == null -> if (existing != null) estimateDao.deleteEstimateById(id)
                    existing == null -> estimateDao.insertEstimate(
                        EstimateEntity(id, projectId, categoryId, subcategoryId, amount, now, now)
                    )
                    existing.amount != amount -> estimateDao.updateEstimate(existing.copy(amount = amount, updatedAt = now))
                }
            }
        }
    }
}
