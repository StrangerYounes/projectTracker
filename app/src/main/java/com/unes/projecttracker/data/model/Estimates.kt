package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.LineSpendingEntity

/** One subcategory line (or the "no subcategory" line when [subcategoryId] is null). */
data class SubcategoryEstimateLine(
    val subcategoryId: String?,
    val name: String,
    val iconIdentifier: String?,
    val iconColor: String?,
    val isArchived: Boolean,
    val estimate: Long?,
    val spent: Long,
    val count: Int
)

data class CategoryEstimateLine(
    val category: Category,
    /** Estimate entered for the category as a whole. */
    val ownEstimate: Long?,
    val spent: Long,
    val count: Int,
    val subcategories: List<SubcategoryEstimateLine>
) {
    /** Sum of the subcategory estimates, or null when none has one. */
    val subcategoryEstimateSum: Long? =
        subcategories.mapNotNull { it.estimate }.takeIf { it.isNotEmpty() }?.sum()

    /** The category's own estimate wins; otherwise its subcategory estimates add up to it. */
    val estimate: Long? get() = ownEstimate ?: subcategoryEstimateSum

    /**
     * When the estimate comes from subcategory estimates only: spending in this category that
     * none of them covers (no subcategory, or a subcategory without an estimate).
     */
    val spentOutsideEstimatedSubcategories: Long
        get() = if (ownEstimate != null || subcategoryEstimateSum == null) 0L
        else subcategories.filter { it.estimate == null }.sumOf { it.spent }

    /** Subcategory estimates add up to more than the category's own estimate. */
    val subcategoriesExceedOwn: Boolean
        get() = ownEstimate != null && subcategoryEstimateSum != null && subcategoryEstimateSum > ownEstimate
}

data class EstimateReport(
    val lines: List<CategoryEstimateLine> = emptyList()
) {
    val estimated: List<CategoryEstimateLine> get() = lines.filter { it.estimate != null }
    val totalEstimate: Long get() = estimated.sumOf { it.estimate!! }
    /** What was actually spent in the categories that have an estimate. */
    val spentOnEstimated: Long get() = estimated.sumOf { it.spent }
    /** Spending in categories without any estimate. */
    val unestimatedSpent: Long get() = lines.filter { it.estimate == null }.sumOf { it.spent }
    val totalSpent: Long get() = lines.sumOf { it.spent }
    val hasEstimates: Boolean get() = estimated.isNotEmpty()

    companion object {
        /**
         * Joins estimates with actual spending. A category appears when it has spending or an
         * estimate in this project; within it, a subcategory appears when it has either.
         */
        fun build(
            categories: List<Category>,
            estimates: List<EstimateEntity>,
            spending: List<LineSpendingEntity>
        ): EstimateReport {
            val categoryById = categories.associateBy { it.id }
            val ownEstimate = estimates.filter { it.subcategoryId == null }.associate { it.categoryId to it.amount }
            val subEstimate = estimates.filter { it.subcategoryId != null }.associate { it.subcategoryId!! to it.amount }
            val spendingByCategory = spending.groupBy { it.categoryId }
            val estimatesByCategory = estimates.groupBy { it.categoryId }

            val categoryIds = (spendingByCategory.keys + estimatesByCategory.keys).filter { it in categoryById }
            val lines = categoryIds.map { categoryId ->
                val category = categoryById.getValue(categoryId)
                val catSpending = spendingByCategory[categoryId].orEmpty()
                val spentBySub = catSpending.associateBy { it.subcategoryId }
                val subIds = (catSpending.mapNotNull { it.subcategoryId } +
                    estimatesByCategory[categoryId].orEmpty().mapNotNull { it.subcategoryId }).distinct()

                val subLines = subIds.mapNotNull { subId ->
                    val sub = category.subcategories.firstOrNull { it.id == subId } ?: return@mapNotNull null
                    SubcategoryEstimateLine(
                        subcategoryId = sub.id,
                        name = sub.name,
                        iconIdentifier = sub.iconIdentifier,
                        iconColor = sub.iconColor,
                        isArchived = sub.isArchived,
                        estimate = subEstimate[sub.id],
                        spent = spentBySub[sub.id]?.totalSpent ?: 0L,
                        count = spentBySub[sub.id]?.count ?: 0
                    )
                }.sortedWith(compareByDescending<SubcategoryEstimateLine> { maxOf(it.estimate ?: 0L, it.spent) }.thenBy { it.name.lowercase() })

                val unassigned = spentBySub[null]?.let {
                    SubcategoryEstimateLine(null, "No subcategory", null, null, false, null, it.totalSpent, it.count)
                }

                CategoryEstimateLine(
                    category = category,
                    ownEstimate = ownEstimate[categoryId],
                    spent = catSpending.sumOf { it.totalSpent },
                    count = catSpending.sumOf { it.count },
                    subcategories = subLines + listOfNotNull(unassigned)
                )
            }.sortedWith(
                compareByDescending<CategoryEstimateLine> { it.estimate != null }
                    .thenByDescending { maxOf(it.estimate ?: 0L, it.spent) }
                    .thenBy { it.category.name.lowercase() }
            )
            return EstimateReport(lines)
        }
    }
}
