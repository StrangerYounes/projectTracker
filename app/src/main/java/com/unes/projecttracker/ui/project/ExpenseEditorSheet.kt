package com.unes.projecttracker.ui.project

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.ui.graphics.Color
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.EstimateImpact
import com.unes.projecttracker.ui.components.BudgetBar
import com.unes.projecttracker.ui.components.BudgetState
import com.unes.projecttracker.ui.components.BudgetStatus
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.budgetColor
import com.unes.projecttracker.ui.estimates.varianceText
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.AmountExpression
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    editor: ExpenseEditorState,
    currency: String,
    categories: List<Category>,
    recentCategoryIds: List<String>,
    payees: List<String>,
    onDismiss: () -> Unit,
    onAmountChanged: (String) -> Unit,
    onDateChanged: (Long) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSubcategorySelected: (String?) -> Unit,
    onPayeeChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: (addAnother: Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onManageCategories: () -> Unit,
    estimateImpact: List<EstimateImpact> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountFocus = remember { FocusRequester() }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    // Focus the amount when a new expense starts (also after "Save & add another").
    LaunchedEffect(editor.isNew, editor.savedInSession) {
        if (editor.isNew) amountFocus.requestFocus()
    }

    val orderedCategories = remember(categories, recentCategoryIds, editor.categoryId) {
        val selectable = categories.filter { !it.isArchived || it.id == editor.categoryId }
        val recent = recentCategoryIds.mapNotNull { id -> selectable.find { it.id == id } }
        recent + selectable.filter { it !in recent }
    }
    val selectedCategory = categories.find { it.id == editor.categoryId }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (editor.isNew) "New expense" else "Edit expense",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (!editor.isNew) {
                    IconButton(onClick = onDuplicate) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate") }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
                // Always reachable, even when the keyboard covers the bottom buttons.
                TextButton(onClick = { onSave(false) }) { Text("Save") }
            }

            AmountField(
                text = editor.amountText,
                currency = currency,
                error = editor.amountError,
                onChange = onAmountChanged,
                modifier = Modifier.focusRequester(amountFocus)
            )

            DateChips(
                date = editor.date,
                onDateChanged = onDateChanged,
                onPickDate = { showDatePicker = true }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Category", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onManageCategories) { Text("Manage") }
                }
                editor.categoryError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    orderedCategories.forEach { category ->
                        FilterChip(
                            selected = category.id == editor.categoryId,
                            onClick = { onCategorySelected(category.id) },
                            label = { Text(category.name + if (category.isArchived) " (archived)" else "") },
                            leadingIcon = {
                                CategoryBadge(category.iconIdentifier, category.iconColor, size = 24.dp)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    }
                }
            }

            val subcategories = selectedCategory?.subcategories
                ?.filter { !it.isArchived || it.id == editor.subcategoryId }
                .orEmpty()
            if (subcategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subcategory", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = editor.subcategoryId == null,
                            onClick = { onSubcategorySelected(null) },
                            label = { Text("None") }
                        )
                        subcategories.forEach { sub ->
                            FilterChip(
                                selected = sub.id == editor.subcategoryId,
                                onClick = { onSubcategorySelected(sub.id) },
                                label = { Text(sub.name) },
                                leadingIcon = { CategoryBadge(sub.iconIdentifier, sub.iconColor, size = 24.dp) }
                            )
                        }
                    }
                }
            }

            if (estimateImpact.isNotEmpty()) EstimateImpactCard(estimateImpact, currency)

            PayeeField(value = editor.payee, payees = payees, onChange = onPayeeChanged)

            OutlinedTextField(
                value = editor.note,
                onValueChange = onNoteChanged,
                label = { Text("Note") },
                placeholder = { Text("e.g. Cement for the foundation") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null) },
                minLines = 1,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(2.dp))
            if (editor.isNew) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(onClick = { onSave(true) }, modifier = Modifier.weight(1f)) {
                        Text("Save & add another")
                    }
                    Button(onClick = { onSave(false) }, modifier = Modifier.weight(1f)) { Text("Save") }
                }
            } else {
                Button(onClick = { onSave(false) }, modifier = Modifier.fillMaxWidth()) { Text("Save changes") }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateUtils.epochDayToMillis(editor.date))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDateChanged(DateUtils.millisToEpochDay(it)) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

/** Where the selected category (and subcategory) stands against its estimate with this expense. */
@Composable
private fun EstimateImpactCard(impacts: List<EstimateImpact>, currency: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        // The sheet itself is surfaceContainerLow: one step up so the card stands out.
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            impacts.forEach { impact ->
                val status = BudgetStatus(impact.spentAfter, impact.estimate)
                val highlight = if (status.state == BudgetState.ON_TRACK) Color.Unspecified else budgetColor(status.state)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${impact.name} estimate",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${MoneyUtils.formatAmountShort(impact.spentAfter, currency)} / ${MoneyUtils.formatAmountShort(impact.estimate, currency)}",
                            style = MaterialTheme.typography.labelLarge.tabular,
                            color = highlight
                        )
                    }
                    BudgetBar(status, modifier = Modifier.height(6.dp))
                    val diff = impact.spentAfter - impact.estimate
                    Text(
                        when {
                            impact.spentAfter == impact.spentBefore -> varianceText(impact.spentBefore, impact.estimate, currency)
                            impact.tipsOver -> "This expense takes it ${MoneyUtils.formatAmountShort(diff, currency)} over the estimate"
                            diff > 0 -> "${MoneyUtils.formatAmountShort(diff, currency)} over the estimate with this expense"
                            diff == 0L -> "Exactly on estimate with this expense"
                            else -> "${MoneyUtils.formatAmountShort(-diff, currency)} left after this expense"
                        },
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = if (status.state == BudgetState.ON_TRACK) MaterialTheme.colorScheme.onSurfaceVariant else highlight
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountField(
    text: String,
    currency: String,
    error: String?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = remember(text, currency) {
        if (!AmountExpression.isExpression(text)) null
        else MoneyUtils.parseAmountToMinorUnits(text, currency)?.let { "= " + MoneyUtils.formatAmount(it, currency) }
    }
    OutlinedTextField(
        value = text,
        onValueChange = { new -> onChange(new.filter { it.isDigit() || it in ".,+-*/×÷() " }) },
        textStyle = MaterialTheme.typography.displaySmall.tabular.copy(textAlign = TextAlign.Start),
        prefix = {
            Text(
                MoneyUtils.symbol(currency) + " ",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        placeholder = { Text("0", style = MaterialTheme.typography.displaySmall) },
        isError = error != null,
        supportingText = {
            Text(error ?: preview ?: "Tip: you can type 120+35 or 3*45")
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        shape = MaterialTheme.shapes.large,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun DateChips(date: Long, onDateChanged: (Long) -> Unit, onPickDate: () -> Unit) {
    val today = remember { DateUtils.todayEpochDay() }
    val isOther = date != today && date != today - 1
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterChip(selected = date == today, onClick = { onDateChanged(today) }, label = { Text("Today") })
        FilterChip(selected = date == today - 1, onClick = { onDateChanged(today - 1) }, label = { Text("Yesterday") })
        FilterChip(
            selected = isOther,
            onClick = onPickDate,
            label = { Text(if (isOther) DateUtils.formatShortDate(date) else "Other date") },
            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
        )
    }
}

@Composable
private fun PayeeField(value: String, payees: List<String>, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val suggestions = remember(value, payees) {
        val q = value.trim()
        payees.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(8)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            label = { Text("Paid to") },
            placeholder = { Text("Shop, contractor, person…") },
            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions.Default,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
        )
        if (focused && suggestions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestions) { s -> SuggestionChip(onClick = { onChange(s) }, label = { Text(s) }) }
            }
        }
    }
}
