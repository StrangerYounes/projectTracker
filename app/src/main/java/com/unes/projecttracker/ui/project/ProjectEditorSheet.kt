package com.unes.projecttracker.ui.project

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.repository.ProjectInput
import com.unes.projecttracker.ui.components.ColorSwatches
import com.unes.projecttracker.ui.components.IconPicker
import com.unes.projecttracker.ui.components.ProjectAvatar
import com.unes.projecttracker.ui.components.SelectorField
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.CurrencyUtils
import com.unes.projecttracker.ui.util.IconRegistry
import com.unes.projecttracker.ui.util.MoneyUtils

/**
 * Create or edit a project. Keeps its own form state and reports a validated
 * [ProjectInput] through [onSave].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectEditorSheet(
    project: Project?,
    onDismiss: () -> Unit,
    onSave: (ProjectInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultColor = remember { ColorPalette.colors.random() }

    var name by rememberSaveable { mutableStateOf(project?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(project?.description.orEmpty()) }
    var currency by rememberSaveable { mutableStateOf(project?.currency ?: CurrencyUtils.defaultCurrencyCode) }
    var budgetText by rememberSaveable {
        mutableStateOf(project?.budget?.let { MoneyUtils.toInputString(it, project.currency) }.orEmpty())
    }
    var color by rememberSaveable { mutableStateOf(project?.color ?: project?.id?.let(ColorPalette::colorForKey) ?: defaultColor) }
    var icon by rememberSaveable { mutableStateOf(project?.iconIdentifier ?: "home_work") }
    var nameError by rememberSaveable { mutableStateOf<String?>(null) }
    var budgetError by rememberSaveable { mutableStateOf<String?>(null) }
    var showCurrencyPicker by rememberSaveable { mutableStateOf(false) }

    fun submit() {
        val trimmed = name.trim()
        nameError = if (trimmed.isEmpty()) "Give your project a name" else null
        val budget = if (budgetText.isBlank()) null else MoneyUtils.parseAmountToMinorUnits(budgetText, currency)
        budgetError = if (budgetText.isNotBlank() && (budget == null || budget <= 0)) "Enter a positive amount, or leave empty" else null
        if (nameError == null && budgetError == null) {
            onSave(ProjectInput(trimmed, description, currency, budget, icon, color))
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ProjectAvatar(icon, color, size = 56.dp)
                Text(
                    text = if (project == null) "New project" else "Edit project",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = null },
                label = { Text("Name") },
                placeholder = { Text("e.g. Kitchen renovation") },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                minLines = 1,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SelectorField(
                    label = "Currency",
                    value = currency,
                    onClick = { showCurrencyPicker = true },
                    modifier = Modifier.weight(0.9f)
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it; budgetError = null },
                    label = { Text("Budget (optional)") },
                    prefix = { Text(MoneyUtils.symbol(currency) + " ") },
                    isError = budgetError != null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1.3f)
                )
            }
            budgetError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (project != null && project.currency != currency) {
                Text(
                    "Changing the currency relabels existing amounts; it doesn't convert them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text("Color", style = MaterialTheme.typography.titleSmall)
            ColorSwatches(selected = color, onSelect = { color = it })

            Text("Icon", style = MaterialTheme.typography.titleSmall)
            IconPicker(
                selected = icon,
                colorHex = color,
                onSelect = { icon = it },
                icons = IconRegistry.projectIcons,
                searchable = false
            )

            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(Modifier.padding(4.dp))
                Button(onClick = ::submit) { Text(if (project == null) "Create project" else "Save") }
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerDialog(
            selected = currency,
            onSelect = { currency = it; showCurrencyPicker = false },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}

@Composable
fun CurrencyPickerDialog(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val options = remember(query) { CurrencyUtils.search(query) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Currency") },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search code or name") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(options, key = { it.code }) { option ->
                        ListItem(
                            headlineContent = { Text(option.code) },
                            supportingContent = { Text(option.name) },
                            trailingContent = {
                                if (option.code == selected) Icon(Icons.Default.Check, contentDescription = "Selected")
                                else Text(option.symbol, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            modifier = Modifier.clickable { onSelect(option.code) }
                        )
                        if (option.code == CurrencyUtils.commonCodes.last() && query.isBlank()) HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
