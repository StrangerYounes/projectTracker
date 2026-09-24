package com.unes.projecttracker.ui.util

import androidx.compose.ui.graphics.Color

object ColorPalette {
    val colors = listOf(
        "#FF6200EE",
        "#FF3700B3",
        "#FF03DAC5",
        "#FF018786",
        "#FFB00020",
        "#FFFF5722",
        "#FFFFEB3B",
        "#FF4CAF50",
        "#FF2196F3",
        "#FF9C27B0",
        "#FFE91E63",
        "#FF00BCD4",
        "#FF8BC34A",
        "#FFFFC107",
        "#FF795548",
        "#FF607D8B"
    )

    fun parseColor(colorHex: String?): Color {
        if (colorHex.isNullOrBlank()) return Color(0xFF6200EE)
        return try {
            Color(android.graphics.Color.parseColor(colorHex))
        } catch (e: Exception) {
            Color(0xFF6200EE)
        }
    }
}
