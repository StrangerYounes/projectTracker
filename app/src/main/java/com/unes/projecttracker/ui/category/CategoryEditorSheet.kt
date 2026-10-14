package com.unes.projecttracker.ui.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.ColorSwatches
import com.unes.projecttracker.ui.components.IconPicker
import com.unes.projecttracker.ui.util.ColorPalette

/** Name, color and icon editor shared by categories and subcategories. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryEditorSheet(
    title: String,
    initialName: String?,
    initialIcon: String?,
    initialColor: String?,
    nameError: String?,
    onNameChanged: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, color: String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initialName.orEmpty()) }
    var icon by rememberSaveable { mutableStateOf(initialIcon?.takeIf { it.isNotBlank() } ?: "category") }
    var color by rememberSaveable { mutableStateOf(initialColor?.takeIf { it.isNotBlank() } ?: ColorPalette.colors.random()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(icon, color, size = 52.dp)
                Spacer(Modifier.width(16.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; onNameChanged() },
                label = { Text("Name") },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Color", style = MaterialTheme.typography.titleSmall)
            ColorSwatches(selected = color, onSelect = { color = it })
            Text("Icon", style = MaterialTheme.typography.titleSmall)
            IconPicker(selected = icon, colorHex = color, onSelect = { icon = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onSave(name, icon, color) }) { Text("Save") }
            }
        }
    }
}
