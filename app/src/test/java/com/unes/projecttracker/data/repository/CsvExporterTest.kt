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
        assertEquals("Date,Project,Category,Subcategory,Payee,Note,Amount,Currency", lines[0])
        assertEquals("1970-01-01,House,Materials,Cement,Ahmad,\"Bags, 10\",1234.56,USD", lines[1])
        assertEquals("1970-01-02,Trip,Materials,,,,1500,JPY", lines[2])

        val single = CsvExporter(db.expenseDao).exportCsv("j").trimEnd().split("\r\n")
        assertEquals(2, single.size)
    }
}
