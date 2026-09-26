package com.unes.projecttracker.ui.util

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
}
