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
    /** Categories whose spending has gone past their estimate. */
    val overEstimate: List<CategoryEstimateLine> get() = estimated.filter { it.spent > it.estimate!! }

    /**
     * What saving an expense of [amount] in [categoryId]/[subcategoryId] does to the estimates it
     * falls under: the subcategory's (if it has one) first, then the category's. [original] is the
     * expense being edited, if any: its saved amount is already counted in the spending, so it is
     * taken out first. Lines without an estimate are left out.
     */
    fun impactOf(categoryId: String?, subcategoryId: String?, amount: Long?, original: Expense? = null): List<EstimateImpact> {
        val line = lines.firstOrNull { it.category.id == categoryId } ?: return emptyList()
        val added = amount?.coerceAtLeast(0L) ?: 0L
        val result = mutableListOf<EstimateImpact>()

        val subLine = subcategoryId?.let { id -> line.subcategories.firstOrNull { it.subcategoryId == id } }
        val subEstimate = subLine?.estimate
        if (subLine != null && subEstimate != null) {
            val before = subLine.spent - if (original != null && original.categoryId == categoryId && original.subcategoryId == subcategoryId) original.amount else 0L
            result += EstimateImpact(subLine.name, isSubcategory = true, estimate = subEstimate, spentBefore = before, spentAfter = before + added)
        }

        val categoryEstimate = line.estimate
        // An estimate that is just this one subcategory's estimate would repeat the line above.
        val repeatsSubcategory = line.ownEstimate == null && subEstimate != null &&
            line.subcategories.count { it.estimate != null } == 1
        if (categoryEstimate != null && !repeatsSubcategory) {
            val before = line.spent - if (original != null && original.categoryId == categoryId) original.amount else 0L
            result += EstimateImpact(line.category.name, isSubcategory = false, estimate = categoryEstimate, spentBefore = before, spentAfter = before + added)
        }
        return result
    }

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

/** One estimate an expense being entered counts against, before and after saving it. */
data class EstimateImpact(
    val name: String,
    val isSubcategory: Boolean,
    val estimate: Long,
    /** Spent on this line, not counting the expense in the editor. */
    val spentBefore: Long,
    /** Spent on this line once the expense in the editor is saved. */
    val spentAfter: Long
) {
    val isOverAfter: Boolean get() = spentAfter > estimate
    /** This expense is what pushes the line past its estimate. */
    val tipsOver: Boolean get() = spentBefore <= estimate && spentAfter > estimate
}
