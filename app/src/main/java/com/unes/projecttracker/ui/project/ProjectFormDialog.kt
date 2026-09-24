package com.unes.projecttracker.ui.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.ui.util.CurrencyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFormDialog(
    projectToEdit: Project? = null,
    nameValidationError: String? = null,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, description: String?, currency: String) -> Unit,
    onNameChanged: () -> Unit = {}
) {
    var name by remember(projectToEdit) { mutableStateOf(projectToEdit?.name ?: "") }
    var description by remember(projectToEdit) { mutableStateOf(projectToEdit?.description ?: "") }
    var selectedCurrencyCode by remember(projectToEdit) {
        mutableStateOf(projectToEdit?.currency ?: CurrencyUtils.defaultCurrencyCode)
    }
    var isCurrencyDropdownExpanded by remember { mutableStateOf(false) }

    val isEditing = projectToEdit != null
    val titleText = if (isEditing) "Edit Project" else "Create Project"
    val confirmButtonText = if (isEditing) "Save" else "Create"

    val currencyOptions = remember { CurrencyUtils.allCurrencyOptions }
    val selectedCurrencyOption = remember(selectedCurrencyCode) {
        currencyOptions.find { it.code.equals(selectedCurrencyCode, ignoreCase = true) }
            ?: currencyOptions.firstOrNull()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = titleText) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (nameValidationError != null) {
                            onNameChanged()
                        }
                    },
                    label = { Text("Project Name *") },
                    isError = nameValidationError != null,
                    supportingText = nameValidationError?.let {
                        { Text(text = it, color = MaterialTheme.colorScheme.error) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = isCurrencyDropdownExpanded,
                    onExpandedChange = { isCurrencyDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedCurrencyOption?.displayName ?: selectedCurrencyCode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Currency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCurrencyDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = isCurrencyDropdownExpanded,
                        onDismissRequest = { isCurrencyDropdownExpanded = false }
                    ) {
                        currencyOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName) },
                                onClick = {
                                    selectedCurrencyCode = option.code
                                    isCurrencyDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(projectToEdit?.id, name, description, selectedCurrencyCode)
                }
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
