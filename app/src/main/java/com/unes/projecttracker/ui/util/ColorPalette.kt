package com.unes.projecttracker.ui.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

object ColorPalette {
    /** Stored as "#AARRGGBB" strings, the same format as existing data. */
    val colors = listOf(
        "#FFE53935", // red
        "#FFD81B60", // pink
        "#FF8E24AA", // purple
        "#FF5E35B1", // deep purple
        "#FF3949AB", // indigo
        "#FF1E88E5", // blue
        "#FF039BE5", // light blue
        "#FF00ACC1", // cyan
        "#FF00897B", // teal
        "#FF43A047", // green
        "#FF7CB342", // light green
        "#FFC0CA33", // lime
        "#FFFFB300", // amber
        "#FFFB8C00", // orange
        "#FFF4511E", // deep orange
        "#FF6D4C41", // brown
        "#FF757575", // grey
        "#FF546E7A"  // blue grey
    )

    private val fallback = Color(0xFF757575)

    fun parseColor(colorHex: String?): Color {
        if (colorHex.isNullOrBlank()) return fallback
        return try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (e: Exception) {
            fallback
        }
    }

    /** Deterministic default color for things without one (e.g. legacy projects). */
    fun colorForKey(key: String): String = vivid[Math.floorMod(key.hashCode(), vivid.size)]

    /** Palette minus the muted greys/brown, for automatically assigned colors. */
    private val vivid = colors.filterNot { it in setOf("#FF6D4C41", "#FF757575", "#FF546E7A") }

    /**
     * A tint that stays readable on the theme's surfaces: very light colors are darkened in
     * light theme and very dark ones lightened in dark theme.
     */
    fun readableTint(color: Color, darkTheme: Boolean): Color {
        val lum = color.luminance()
        return when {
            !darkTheme && lum > 0.45f -> lerp(color, Color.Black, 0.35f)
            darkTheme && lum < 0.08f -> lerp(color, Color.White, 0.45f)
            darkTheme -> lerp(color, Color.White, 0.15f)
            else -> color
        }
    }

    fun badgeBackground(color: Color, darkTheme: Boolean): Color =
        color.copy(alpha = if (darkTheme) 0.24f else 0.14f)
}
