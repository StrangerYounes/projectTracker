package com.unes.projecttracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.IconInfo
import com.unes.projecttracker.ui.util.IconRegistry

@Composable
fun ColorSwatches(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep a legacy color selectable if it isn't part of the current palette.
    val colors = remember(selected) {
        if (ColorPalette.colors.any { it.equals(selected, ignoreCase = true) }) ColorPalette.colors
        else listOf(selected) + ColorPalette.colors
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        colors.forEach { hex ->
            val isSelected = hex.equals(selected, ignoreCase = true)
            val color = ColorPalette.parseColor(hex)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable(role = Role.RadioButton) { onSelect(hex) }
                    .semantics {
                        this.selected = isSelected
                        contentDescription = "Color"
                    },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = if (color.luminance() > 0.6f) Color.Black else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/** Searchable icon grid shown with the selected color. */
@Composable
fun IconPicker(
    selected: String,
    colorHex: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<IconInfo>? = null,
    searchable: Boolean = true
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query, icons) {
        val base = icons ?: IconRegistry.availableIcons
        if (query.isBlank()) base else {
            val matches = IconRegistry.searchIcons(query).map { it.identifier }.toSet()
            base.filter { it.identifier in matches }
        }
    }
    val tint = ColorPalette.parseColor(colorHex)
    Column(modifier) {
        if (searchable) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search icons (e.g. food, car, paint)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                Text("No icons match \"$query\"", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (!searchable) {
            // Small fixed set: lay everything out, no inner scrolling.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                maxItemsInEachRow = 6,
                modifier = Modifier.fillMaxWidth()
            ) {
                shown.forEach { info ->
                    IconCell(info, info.identifier == selected, tint, onSelect, Modifier.weight(1f))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(52.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            ) {
                items(shown, key = { it.identifier }) { info ->
                    IconCell(info, info.identifier == selected, tint, onSelect)
                }
            }
        }
    }
}

@Composable
private fun IconCell(
    info: IconInfo,
    isSelected: Boolean,
    tint: Color,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(
                width = if (isSelected) 2.dp else 0.dp,
                color = if (isSelected) tint else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(role = Role.RadioButton) { onSelect(info.identifier) }
            .semantics { this.selected = isSelected },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = info.icon,
            contentDescription = info.name,
            tint = if (isSelected) tint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
    }
}
