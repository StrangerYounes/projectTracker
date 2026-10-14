package com.unes.projecttracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.ui.theme.AppTheme
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.IconRegistry

/** Round tinted badge with a category/subcategory icon. */
@Composable
fun CategoryBadge(
    iconIdentifier: String?,
    colorHex: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    contentDescription: String? = null
) {
    val dark = AppTheme.extendedColors.isDark
    val base = remember(colorHex) { ColorPalette.parseColor(colorHex) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ColorPalette.badgeBackground(base, dark)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconRegistry.getIcon(iconIdentifier),
            contentDescription = contentDescription,
            tint = ColorPalette.readableTint(base, dark),
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/** Solid rounded-square avatar for a project. */
@Composable
fun ProjectAvatar(
    project: Project,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val colorHex = project.color ?: ColorPalette.colorForKey(project.id)
    ProjectAvatar(project.iconIdentifier ?: "home_work_default", colorHex, modifier, size)
}

@Composable
fun ProjectAvatar(
    iconIdentifier: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val color = remember(colorHex) { ColorPalette.parseColor(colorHex) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = IconRegistry.getProjectIcon(iconIdentifier),
            contentDescription = null,
            tint = if (color.luminance() > 0.5f) Color.Black.copy(alpha = 0.75f) else Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}
