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
}
