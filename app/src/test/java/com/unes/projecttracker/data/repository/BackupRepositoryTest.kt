package com.unes.projecttracker.data.repository

import com.unes.projecttracker.testutil.FakeDatabase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class BackupRepositoryTest {

    private lateinit var source: FakeDatabase
    private lateinit var target: FakeDatabase

    private fun repo(db: FakeDatabase) = BackupRepository(db.projectDao, db.categoryDao, db.expenseDao, db.estimateDao, clock = { 42L })

    @Before
    fun setUp() {
        source = FakeDatabase().apply {
            seedCategory("c-mat", "Materials", icon = "construction", color = "#FFFB8C00")
            seedCategory("c-old", "Equipment", archived = true)
            seedSubcategory("s-cem", "c-mat", "Cement")
            seedProject("p1", "House", budget = 500_000)
            seedProject("p2", "Trip", currency = "JPY")
            seedExpense("e1", "p1", 12_550, 20_000, "c-mat", "s-cem", note = "Cement", payee = "Ahmad")
            seedExpense("e2", "p1", 99_900, 20_001, "c-old")
            seedExpense("e3", "p2", 1_500, 20_002, "c-mat")
            seedEstimate("p1", "c-mat", amount = 300_000)
            seedEstimate("p1", "c-mat", "s-cem", amount = 100_000)
        }
        target = FakeDatabase()
    }

    /** JSON exactly as the old (format 1) app wrote it: no formatVersion key, no v2 fields. */
    private val legacyV1Json = """
        {
            "projects": [
                { "id": "p1", "name": "House", "description": null, "currency": "USD", "createdAt": 1, "updatedAt": 5 }
            ],
            "categories": [
                { "id": "c-mat", "name": "Materials", "iconIdentifier": "construction", "iconColor": "#FF6200EE",
                  "createdAt": 1, "updatedAt": 1, "isArchived": false }
            ],
            "subcategories": [
                { "id": "s-cem", "categoryId": "c-mat", "name": "Cement", "iconIdentifier": "foundation",
                  "iconColor": "#FF795548", "createdAt": 1, "updatedAt": 1, "isArchived": false }
            ],
            "expenses": [
                { "id": "e1", "projectId": "p1", "amount": 12550, "expenseDate": 20000, "categoryId": "c-mat",
                  "subcategoryId": "s-cem", "note": "Cement", "createdAt": 1, "updatedAt": 1 }
            ]
        }
    """.trimIndent()

    @Test
    fun exportThenRestore_roundTripsEverything() = runTest {
        val json = repo(source).exportAllProjectsJson()
        assertTrue(json.contains("\"formatVersion\": 3"))

        val result = repo(target).importJson(json)

        assertEquals(2, result.projectsAdded)
        assertEquals(3, result.expensesAdded)
        assertEquals(source.expenses.value, target.expenses.value)
        assertEquals(source.projects.value, target.projects.value)
        assertEquals(500_000L, target.projects.value["p1"]?.budget)
        assertEquals("Ahmad", target.expenses.value["e1"]?.payee)
        assertTrue(target.categories.value["c-old"]!!.isArchived)
        assertEquals(source.estimates.value, target.estimates.value)
        assertEquals(2, result.estimatesChanged)
    }

    @Test
    fun restoringTheSameFileTwice_changesNothing() = runTest {
        val json = repo(source).exportAllProjectsJson()
        repo(target).importJson(json)
        val before = target.expenses.value

        val second = repo(target).importJson(json)

        assertEquals(0, second.projectsAdded + second.projectsUpdated + second.expensesAdded + second.expensesUpdated)
        assertEquals(3, second.expensesUnchanged)
        assertEquals(before, target.expenses.value)
        assertEquals("Everything in this backup is already here", second.summary())
    }

    @Test
    fun legacyV1File_isRestored() = runTest {
        val result = repo(target).importJson(legacyV1Json)

        assertEquals(1, result.projectsAdded)
        assertEquals(1, result.expensesAdded)
        val project = target.projects.value.getValue("p1")
        assertNull(project.budget)
        assertFalse(project.isArchived)
        assertNull(target.expenses.value.getValue("e1").payee)
        assertEquals("s-cem", target.expenses.value.getValue("e1").subcategoryId)
    }

    @Test
    fun restore_mergesCategoriesByNameInsteadOfDuplicating() = runTest {
        // A fresh install has seeded defaults with different ids.
        target.seedCategory("seed-mat", "materials", icon = "build", color = "#FF000000", updatedAt = 999)

        repo(target).importJson(legacyV1Json)

        assertEquals(1, target.categories.value.size)
        val merged = target.categories.value.getValue("seed-mat")
        assertEquals("seed-mat", target.expenses.value.getValue("e1").categoryId)
        // Unused seeded category adopts the backup's look.
        assertEquals("construction", merged.iconIdentifier)
        assertEquals("#FF6200EE", merged.iconColor)
        // Subcategory was created under the merged category.
        assertEquals("seed-mat", target.subcategories.value.getValue("s-cem").categoryId)
    }

    @Test
    fun restore_estimatesFollowCategoriesMatchedByName() = runTest {
        target.seedCategory("seed-mat", "Materials")
        target.seedSubcategory("seed-cem", "seed-mat", "cement")

        repo(target).importJson(repo(source).exportAllProjectsJson())

        val keys = target.estimates.value.keys
        assertEquals(setOf("p1/seed-mat/*", "p1/seed-mat/seed-cem"), keys)
        // Restoring again changes nothing.
        assertEquals(0, repo(target).importJson(repo(source).exportAllProjectsJson()).estimatesChanged)
    }

    @Test
    fun projectExport_includesEstimatesAndTheirCategories() = runTest {
        source.seedCategory("c-paint", "Painting")
        source.seedEstimate("p2", "c-paint", amount = 5_000)

        val data = repo(source).parse(repo(source).exportProjectJson("p2"))

        assertEquals(listOf("c-paint"), data.estimates.map { it.categoryId })
        assertTrue(data.categories.any { it.id == "c-paint" })
    }

    @Test
    fun restore_keepsTheLookOfCategoriesAlreadyInUse() = runTest {
        target.seedCategory("mine", "Materials", icon = "build", color = "#FF111111")
        target.seedProject("px")
        target.seedExpense("ex", "px", 100, 1, "mine")

        repo(target).importJson(legacyV1Json)

        assertEquals("build", target.categories.value.getValue("mine").iconIdentifier)
        assertEquals("mine", target.expenses.value.getValue("e1").categoryId)
    }

    @Test
    fun restore_newerCopyWins() = runTest {
        repo(target).importJson(repo(source).exportAllProjectsJson())
        // Edit locally after the backup was made.
        target.expenses.value += ("e1" to target.expenses.value.getValue("e1").copy(amount = 1, updatedAt = 10_000_000))
        // And the source has a newer edit of another expense.
        source.expenses.value += ("e3" to source.expenses.value.getValue("e3").copy(amount = 2, updatedAt = 10_000_000))

        val result = repo(target).importJson(repo(source).exportAllProjectsJson())

        assertEquals(1L, target.expenses.value.getValue("e1").amount) // local newer kept
        assertEquals(2L, target.expenses.value.getValue("e3").amount) // backup newer applied
        assertEquals(1, result.expensesUpdated)
    }

    @Test
    fun projectExport_containsOnlyThatProjectAndItsCategories() = runTest {
        val json = repo(source).exportProjectJson("p2")
        val data = repo(source).parse(json)

        assertEquals(listOf("p2"), data.projects.map { it.id })
        assertEquals(listOf("e3"), data.expenses.map { it.id })
        assertEquals(listOf("c-mat"), data.categories.map { it.id })
        assertEquals(listOf("s-cem"), data.subcategories.map { it.id }) // all subcategories of used categories
    }

    private suspend fun assertRejected(json: String, messagePart: String) {
        try {
            repo(target).importJson(json)
            fail("Expected rejection")
        } catch (e: BackupFormatException) {
            assertTrue("'${e.message}' should mention '$messagePart'", e.message!!.contains(messagePart, ignoreCase = true))
        }
        assertTrue("Nothing may be written", target.projects.value.isEmpty() && target.expenses.value.isEmpty())
    }

    @Test
    fun invalidFiles_areRejectedWithReadableMessages() = runTest {
        assertRejected("not json", "isn't a Project Tracker backup")
        assertRejected(
            legacyV1Json.trimEnd().removeSuffix("}") +
                """, "estimates": [{"projectId": "p1", "categoryId": "nope", "amount": 1, "createdAt": 1, "updatedAt": 1}]}""",
            "estimate uses a category"
        )
        assertRejected("""{"formatVersion": 99}""", "newer version")
        assertRejected(legacyV1Json.replace("\"currency\": \"USD\"", "\"currency\": \"XXQ\""), "unknown currency")
        assertRejected(legacyV1Json.replace("\"projectId\": \"p1\"", "\"projectId\": \"nope\""), "project that isn't in the backup")
        assertRejected(legacyV1Json.replace("\"amount\": 12550", "\"amount\": -5"), "negative")
        assertRejected(
            legacyV1Json.replace("\"subcategoryId\": \"s-cem\"", "\"subcategoryId\": \"missing\""),
            "subcategory that isn't in the backup"
        )
    }

    @Test
    fun summary_describesWhatHappened() {
        assertEquals("Restored 1 new project, 3 new expenses", ImportResult(1, 0, 3, 0, 0).summary())
        assertEquals("Restored 2 new expenses, 1 updated", ImportResult(0, 0, 2, 1, 5).summary())
    }
}
