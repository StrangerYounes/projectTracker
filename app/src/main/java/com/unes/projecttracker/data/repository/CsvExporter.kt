package com.unes.projecttracker.data.repository

import com.unes.projecttracker.data.local.ExpenseDao
import com.unes.projecttracker.data.local.ExpenseExportRow
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils

/** Spreadsheet-friendly export (RFC 4180, UTF-8 with BOM so Excel detects the encoding). */
class CsvExporter(private val expenseDao: ExpenseDao) {

    suspend fun exportCsv(projectId: String? = null): String = buildCsv(expenseDao.getExportRows(projectId))

    companion object {
        private val HEADER = listOf("Date", "Project", "Category", "Subcategory", "Payee", "Note", "Amount", "Currency")

        fun buildCsv(rows: List<ExpenseExportRow>): String = buildString {
            append('\uFEFF')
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
                        r.currency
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
