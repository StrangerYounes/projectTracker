package com.unes.projecttracker.data.repository

import com.unes.projecttracker.testutil.FakeDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun escape_quotesOnlyWhenNeeded() {
        assertEquals("plain", CsvExporter.escape("plain"))
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.escape("say \"hi\""))
        assertEquals("\"two\nlines\"", CsvExporter.escape("two\nlines"))
    }

    @Test
    fun export_writesHeaderAndPlainAmounts() = runTest {
        val db = FakeDatabase().apply {
            seedCategory("c", "Materials")
            seedSubcategory("s", "c", "Cement")
            seedProject("p", "House", currency = "USD")
            seedProject("j", "Trip", currency = "JPY")
            seedExpense("e1", "p", 123_456, 0, "c", "s", note = "Bags, 10", payee = "Ahmad")
            seedExpense("e2", "j", 1500, 1, "c")
        }
        val csv = CsvExporter(db.expenseDao).exportCsv()
        val lines = csv.removePrefix("\uFEFF").trimEnd().split("\r\n")

        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals("Date,Project,Category,Subcategory,Payee,Note,Amount,Currency,Category estimate,Subcategory estimate", lines[0])
        assertEquals("1970-01-01,House,Materials,Cement,Ahmad,\"Bags, 10\",1234.56,USD,,", lines[1])
        assertEquals("1970-01-02,Trip,Materials,,,,1500,JPY,,", lines[2])

        val single = CsvExporter(db.expenseDao).exportCsv("j").trimEnd().split("\r\n")
        assertEquals(2, single.size)
    }

    @Test
    fun export_appendsEstimateColumnsPerProject() = runTest {
        val db = FakeDatabase().apply {
            seedCategory("c", "Plastering")
            seedCategory("d", "Electrical")
            seedSubcategory("s", "c", "Labor")
            seedSubcategory("m", "c", "Materials")
            seedProject("p", "House", currency = "USD")
            seedProject("j", "Trip", currency = "JPY")
            seedExpense("e1", "p", 10_000, 0, "c", "s")
            seedExpense("e2", "p", 2_000, 1, "c", "m")
            seedExpense("e3", "p", 500, 2, "d")
            seedExpense("e4", "j", 1500, 3, "c", "s")
            seedEstimate("p", "c", amount = 500_000) // own category estimate wins
            seedEstimate("p", "c", "s", amount = 300_050)
            seedEstimate("j", "c", "s", amount = 2000) // Trip: category estimate = sum of subs
            seedEstimate("j", "c", "m", amount = 1000)
        }
        val lines = CsvExporter(db.expenseDao, db.estimateDao).exportCsv().removePrefix("\uFEFF").trimEnd().split("\r\n")

        assertEquals("1970-01-01,House,Plastering,Labor,,,100.00,USD,5000.00,3000.50", lines[1])
        assertEquals("1970-01-02,House,Plastering,Materials,,,20.00,USD,5000.00,", lines[2])
        assertEquals("1970-01-03,House,Electrical,,,,5.00,USD,,", lines[3])
        assertEquals("1970-01-04,Trip,Plastering,Labor,,,1500,JPY,3000,2000", lines[4])
        // The old columns keep their positions.
        lines.drop(1).forEach { assertEquals(10, it.split(",").size) }

        val single = CsvExporter(db.expenseDao, db.estimateDao).exportCsv("j").removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertEquals("1970-01-04,Trip,Plastering,Labor,,,1500,JPY,3000,2000", single[1])
    }
}
