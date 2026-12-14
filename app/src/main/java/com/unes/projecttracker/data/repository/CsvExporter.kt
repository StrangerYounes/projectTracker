package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.EstimateDao
import com.unes.projecttracker.data.local.EstimateEntity
import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseExportRow
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils

/** Spreadsheet-friendly export (RFC 4180, UTF-8 with BOM so Excel detects the encoding). */
class CsvExporter(private val expenseDao: ExpenseDao, private val estimateDao: EstimateDao? = null) {

    suspend fun exportCsv(projectId: String? = null): String {
        val estimates = when {
            estimateDao == null -> emptyList()
            projectId == null -> estimateDao.getAllEstimatesDirect()
            else -> estimateDao.getEstimatesForProjectDirect(projectId)
        }
        return buildCsv(expenseDao.getExportRows(projectId), estimates)
    }

    /**
     * The estimates an expense falls under, per project. A category's estimate is its own
     * estimate, else the sum of its subcategory estimates (as on the Estimates screen).
     */
    class EstimateLookup(estimates: List<EstimateEntity>) {
        private val byId = estimates.associateBy { it.id }
        private val subSums = estimates.filter { it.subcategoryId != null }
            .groupBy { it.projectId to it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        fun category(projectId: String, categoryId: String?): Long? {
            if (categoryId == null) return null
            return byId[EstimateEntity.keyFor(projectId, categoryId, null)]?.amount ?: subSums[projectId to categoryId]
        }

        fun subcategory(projectId: String, categoryId: String?, subcategoryId: String?): Long? {
            if (categoryId == null || subcategoryId == null) return null
            return byId[EstimateEntity.keyFor(projectId, categoryId, subcategoryId)]?.amount
        }
    }

    companion object {
        // New columns go at the end so sheets and imports built on the old layout keep working.
        private val HEADER = listOf(
            "Date", "Project", "Category", "Subcategory", "Payee", "Note", "Amount", "Currency",
            "Category estimate", "Subcategory estimate"
        )

        fun buildCsv(rows: List<ExpenseExportRow>, estimates: List<EstimateEntity> = emptyList()): String = buildString {
            val lookup = EstimateLookup(estimates)
            append('﻿')
            appendRow(HEADER)
            rows.forEach { r ->
                appendRow(
                    listOf(
                        DateUtils.formatIso(r.expenseDate),
                        r.projectName,
                        r.categoryName.orEmpty(),
                        r.subcategoryName.orEmpty(),
                        r.payee.orEmpty(),
                        r.note.orEmpty(),
                        MoneyUtils.toPlainString(r.amount, r.currency),
                        r.currency,
                        lookup.category(r.projectId, r.categoryId)?.let { MoneyUtils.toPlainString(it, r.currency) }.orEmpty(),
                        lookup.subcategory(r.projectId, r.categoryId, r.subcategoryId)?.let { MoneyUtils.toPlainString(it, r.currency) }.orEmpty()
                    )
                )
            }
        }

        private fun StringBuilder.appendRow(fields: List<String>) {
            fields.joinTo(this, ",") { escape(it) }
            append("\r\n")
        }

        fun escape(field: String): String {
            val needsQuotes = field.any { it == ',' || it == '"' || it == '\n' || it == '\r' } ||
                field.startsWith(" ") || field.endsWith(" ")
            return if (needsQuotes) "\"" + field.replace("\"", "\"\"") + "\"" else field
        }
    }
}
