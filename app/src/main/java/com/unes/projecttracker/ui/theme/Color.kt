package com.unes.projecttracker.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// "Evergreen" brand palette: a calm teal-green primary, blue-grey tertiary.

val LightColors = lightColorScheme(
    primary = Color(0xFF1B6B5F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA6F2E1),
    onPrimaryContainer = Color(0xFF00201B),
    inversePrimary = Color(0xFF8AD5C5),
    secondary = Color(0xFF4A635E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E1),
    onSecondaryContainer = Color(0xFF051F1B),
    tertiary = Color(0xFF44617A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCAE6FF),
    onTertiaryContainer = Color(0xFF001E30),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    // Tinted page with white cards: cards need visible separation even on dim screens.
    background = Color(0xFFE8EFEC),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFE8EFEC),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDAE5E1),
    onSurfaceVariant = Color(0xFF3F4946),
    surfaceTint = Color(0xFF1B6B5F),
    inverseSurface = Color(0xFF2C3230),
    inverseOnSurface = Color(0xFFECF2EF),
    outline = Color(0xFF6F7976),
    outlineVariant = Color(0xFFBEC9C5),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF5FAF8),
    surfaceDim = Color(0xFFD5DBD9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF4F8F6),
    surfaceContainerHigh = Color(0xFFEEF3F1),
    surfaceContainerHighest = Color(0xFFDCE4E0)
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF8AD5C5),
    onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF005046),
    onPrimaryContainer = Color(0xFFA6F2E1),
    inversePrimary = Color(0xFF1B6B5F),
    secondary = Color(0xFFB1CCC5),
    onSecondary = Color(0xFF1C3530),
    secondaryContainer = Color(0xFF334B46),
    onSecondaryContainer = Color(0xFFCCE8E1),
    tertiary = Color(0xFFACCAE6),
    onTertiary = Color(0xFF13334A),
    tertiaryContainer = Color(0xFF2C4961),
    onTertiaryContainer = Color(0xFFCAE6FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1513),
    onBackground = Color(0xFFDEE4E1),
    surface = Color(0xFF0E1513),
    onSurface = Color(0xFFDEE4E1),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    surfaceTint = Color(0xFF8AD5C5),
    inverseSurface = Color(0xFFDEE4E1),
    inverseOnSurface = Color(0xFF2C3230),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4946),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF343B39),
    surfaceDim = Color(0xFF0E1513),
    surfaceContainerLowest = Color(0xFF090F0E),
    surfaceContainerLow = Color(0xFF1C2422),
    surfaceContainer = Color(0xFF202826),
    surfaceContainerHigh = Color(0xFF29312F),
    surfaceContainerHighest = Color(0xFF343C3A)
)

/** Colors Material 3 doesn't name: budget warnings and the "on track" state. */
@Immutable
data class ExtendedColors(
    val warning: Color,
    val onWarningContainer: Color,
    val warningContainer: Color,
    val positive: Color,
    val isDark: Boolean
)

val LightExtendedColors = ExtendedColors(
    warning = Color(0xFF8A5100),
    onWarningContainer = Color(0xFF2C1600),
    warningContainer = Color(0xFFFFDCBE),
    positive = Color(0xFF1B6B5F),
    isDark = false
)

val DarkExtendedColors = ExtendedColors(
    warning = Color(0xFFFFB870),
    onWarningContainer = Color(0xFFFFDCBE),
    warningContainer = Color(0xFF693C00),
    positive = Color(0xFF8AD5C5),
    isDark = true
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
