package com.unes.projecttracker.ui.project

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Expense
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.IconRegistry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormDialog(
    expenseToEdit: Expense?,
    categories: List<Category>,
    recentCategories: List<Category> = emptyList(),
    amountInput: String,
    expenseDateEpochDay: Long,
    selectedCategory: Category?,
    selectedSubcategory: Subcategory?,
    noteInput: String,
    amountValidationError: String?,
    categoryValidationError: String?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onAmountChanged: (String) -> Unit,
    onDateChanged: (Long) -> Unit,
    onCategorySelected: (Category) -> Unit,
    onSubcategorySelected: (Subcategory?) -> Unit,
    onNoteChanged: (String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDuplicate: (() -> Unit)? = null
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var subcategoryExpanded by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.epochDayToMillis(expenseDateEpochDay)
    )

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateChanged(DateUtils.millisToEpochDay(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    selectedDayContainerColor = MaterialTheme.colorScheme.primary,
                    selectedDayContentColor = MaterialTheme.colorScheme.onPrimary,
                    todayContentColor = MaterialTheme.colorScheme.primary,
                    todayDateBorderColor = MaterialTheme.colorScheme.primary,
                    headlineContentColor = MaterialTheme.colorScheme.onSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    dayContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (expenseToEdit == null) "Add Expense" else "Edit Expense")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = onAmountChanged,
                    label = { Text("Amount ($currencySymbol)*") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    isError = amountValidationError != null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = androidx.compose.ui.text.input.ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onSave() }
                    ),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        if (amountValidationError != null) {
                            Text(text = amountValidationError, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    prefix = { Text(text = currencySymbol, style = MaterialTheme.typography.headlineMedium) }
                )

                OutlinedTextField(
                    value = DateUtils.formatDate(expenseDateEpochDay),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Date*") },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(imageVector = Icons.Default.DateRange, contentDescription = "Select Date")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCategory?.let { it.name + if (it.isArchived) " (Archived)" else "" } ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category*") },
                        leadingIcon = {
                            if (selectedCategory != null) {
                                val iconVector = IconRegistry.getIcon(selectedCategory.iconIdentifier)
                                val color = ColorPalette.parseColor(selectedCategory.iconColor)
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = selectedCategory.name,
                                        tint = color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        isError = categoryValidationError != null,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        supportingText = {
                            if (categoryValidationError != null) {
                                Text(text = categoryValidationError, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    )

                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        if (recentCategories.size >= 2) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Recent",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {},
                                enabled = false
                            )
                            recentCategories.forEach { category ->
                                val iconVector = IconRegistry.getIcon(category.iconIdentifier)
                                val color = ColorPalette.parseColor(category.iconColor)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(color.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = iconVector,
                                                    contentDescription = category.name,
                                                    tint = color,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(category.name)
                                        }
                                    },
                                    onClick = {
                                        onCategorySelected(category)
                                        categoryExpanded = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "All Categories",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {},
                                enabled = false
                            )
                        }

                        val availableCategories = categories.filter { !it.isArchived || it.id == selectedCategory?.id }
                        availableCategories.forEach { category ->
                            val iconVector = IconRegistry.getIcon(category.iconIdentifier)
                            val color = ColorPalette.parseColor(category.iconColor)
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(color.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = iconVector,
                                                contentDescription = category.name,
                                                tint = color,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(category.name + if (category.isArchived) " (Archived)" else "")
                                    }
                                },
                                onClick = {
                                    onCategorySelected(category)
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                val availableSubcategories = remember(selectedCategory, selectedSubcategory) {
                    selectedCategory?.subcategories?.filter { !it.isArchived || it.id == selectedSubcategory?.id } ?: emptyList()
                }

                if (availableSubcategories.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = subcategoryExpanded,
                        onExpandedChange = { subcategoryExpanded = !subcategoryExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedSubcategory?.let { it.name + if (it.isArchived) " (Archived)" else "" } ?: "None",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Subcategory (Optional)") },
                            leadingIcon = {
                                if (selectedSubcategory != null) {
                                    val iconVector = IconRegistry.getIcon(selectedSubcategory.iconIdentifier)
                                    val color = ColorPalette.parseColor(selectedSubcategory.iconColor)
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(color.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = selectedSubcategory.name,
                                            tint = color,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subcategoryExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = subcategoryExpanded,
                            onDismissRequest = { subcategoryExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    onSubcategorySelected(null)
                                    subcategoryExpanded = false
                                }
                            )
                            availableSubcategories.forEach { subcategory ->
                                val subIcon = IconRegistry.getIcon(subcategory.iconIdentifier)
                                val subColor = ColorPalette.parseColor(subcategory.iconColor)
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(subColor.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = subIcon,
                                                    contentDescription = subcategory.name,
                                                    tint = subColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(subcategory.name + if (subcategory.isArchived) " (Archived)" else "")
                                        }
                                    },
                                    onClick = {
                                        onSubcategorySelected(subcategory)
                                        subcategoryExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = onNoteChanged,
                    label = { Text("Note (Optional)") },
                    placeholder = { Text("e.g. Cement for foundation") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = onSave) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expenseToEdit != null && onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                    if (expenseToEdit != null && onDuplicate != null) {
                        TextButton(
                            onClick = onDuplicate
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Duplicate expense",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Duplicate")
                        }
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
