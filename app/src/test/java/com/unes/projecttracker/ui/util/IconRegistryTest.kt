package com.unes.projecttracker.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Test

class IconRegistryTest {

    @Test
    fun everySeededIconIdentifierResolvesInRegistry() {
        val seededIcons = listOf(
            "construction",
            "build",
            "group",
            "engineering",
            "directions_car",
            "hotel",
            "restaurant",
            "bolt",
            "handyman",
            "room_service",
            "category"
        )

        for (identifier in seededIcons) {
            val vector = IconRegistry.getIcon(identifier)
            assertNotNull("Icon for identifier '$identifier' should not be null", vector)
        }
    }

    @Test
    fun unknownIdentifierFallsBackToDefaultWithoutCrashing() {
        val unknown = IconRegistry.getIcon("non_existent_icon_xyz")
        assertNotNull(unknown)
        val blank = IconRegistry.getIcon("")
        assertNotNull(blank)
        val nullId = IconRegistry.getIcon(null)
        assertNotNull(nullId)
    }

    @Test
    fun searchIconsWithKnownQueryReturnsExpectedSubset() {
        val results = IconRegistry.searchIcons("electrical")
        org.junit.Assert.assertTrue("Results should contain bolt or electrical_services", results.any { it.identifier == "bolt" || it.identifier == "electrical_services" })
    }

    @Test
    fun searchIconsWithUnknownQueryReturnsEmpty() {
        val results = IconRegistry.searchIcons("xyznotfoundabc")
        org.junit.Assert.assertTrue("Results should be empty for unknown query", results.isEmpty())
    }

    @Test
    fun searchIconsWithEmptyQueryReturnsEverything() {
        val results = IconRegistry.searchIcons("")
        org.junit.Assert.assertEquals("Empty query should return all available icons", IconRegistry.availableIcons.size, results.size)
        val nullResults = IconRegistry.searchIcons(null)
        org.junit.Assert.assertEquals("Null query should return all available icons", IconRegistry.availableIcons.size, nullResults.size)
    }

    @Test
    fun newConstructionAndTradeIconsResolveAndSearchCorrectly() {
        val newIdentifiers = listOf(
            "engineering",
            "health_and_safety",
            "architecture",
            "square_foot",
            "straighten",
            "format_paint",
            "roofing",
            "foundation",
            "fence",
            "yard",
            "grass",
            "forest",
            "deck",
            "bathtub",
            "kitchen",
            "shower",
            "outlet",
            "power",
            "door_front",
            "window",
            "countertops",
            "table_restaurant",
            "chair",
            "fireplace",
            "precision_manufacturing",
            "texture",
            "layers"
        )

        for (identifier in newIdentifiers) {
            val vector = IconRegistry.getIcon(identifier)
            assertNotNull("New icon '$identifier' should resolve successfully", vector)
        }

        val hardHatResults = IconRegistry.searchIcons("hard hat")
        org.junit.Assert.assertTrue("Search for 'hard hat' should find health_and_safety", hardHatResults.any { it.identifier == "health_and_safety" })

        val roofingResults = IconRegistry.searchIcons("roofing")
        org.junit.Assert.assertTrue("Search for 'roofing' should find roofing", roofingResults.any { it.identifier == "roofing" })

        val plumbingResults = IconRegistry.searchIcons("plumbing")
        org.junit.Assert.assertTrue("Search for 'plumbing' should find bathtub/shower/etc.", plumbingResults.any { it.identifier == "bathtub" || it.identifier == "shower" })

        val paintResults = IconRegistry.searchIcons("paint")
        org.junit.Assert.assertTrue("Search for 'paint' should find format_paint", paintResults.any { it.identifier == "format_paint" })

        val outletResults = IconRegistry.searchIcons("outlet")
        org.junit.Assert.assertTrue("Search for 'outlet' should find outlet", outletResults.any { it.identifier == "outlet" })
    }

    @Test
    fun everyProjectIconResolves() {
        assertEquals(IconRegistry.projectIconIds.size, IconRegistry.projectIcons.size)
    }
}
