package com.unes.projecttracker.ui.estimates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategoryEstimateLine
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.MoneyUtils

private const val WHOLE = "" // key of the whole-category field

/**
 * Edits one category's estimates: a total for the category and/or one per subcategory.
 * Empty fields mean "no estimate". Reports parsed amounts through [onSave].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstimateEditorSheet(
    category: Category,
    line: CategoryEstimateLine?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (categoryAmount: Long?, subcategoryAmounts: Map<String, Long?>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val subLines = line?.subcategories.orEmpty().filter { it.subcategoryId != null }.associateBy { it.subcategoryId!! }
    // Active subcategories, plus archived ones that already have spending or an estimate here.
    val subcategories = remember(category, line) {
        category.subcategories.filter { !it.isArchived || it.id in subLines }
    }
    val text = remember(category.id) {
        mutableStateMapOf<String, String>().apply {
            put(WHOLE, line?.ownEstimate?.let { MoneyUtils.toInputString(it, currency) }.orEmpty())
            subcategories.forEach { sub ->
                put(sub.id, subLines[sub.id]?.estimate?.let { MoneyUtils.toInputString(it, currency) }.orEmpty())
            }
        }
    }
    val errors = remember(category.id) { mutableStateMapOf<String, Boolean>() }

    fun parse(key: String): Long? = text[key].orEmpty().takeIf { it.isNotBlank() }?.let {
        MoneyUtils.parseAmountToMinorUnits(it, currency)
    }

    fun submit() {
        errors.clear()
        text.forEach { (key, value) ->
            val amount = parse(key)
            if (value.isNotBlank() && (amount == null || amount < 0)) errors[key] = true
        }
        if (errors.isEmpty()) onSave(parse(WHOLE), subcategories.associate { it.id to parse(it.id) })
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(category.iconIdentifier, category.iconColor, size = 48.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Spent so far: ${MoneyUtils.formatAmountShort(line?.spent ?: 0L, currency)}",
                        style = MaterialTheme.typography.bodyMedium.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                // At the top so it stays reachable while the keyboard covers the bottom.
                Button(onClick = ::submit) { Text("Save") }
            }

            val subSum = subcategories.mapNotNull { parse(it.id)?.takeIf { v -> v >= 0 } }.takeIf { it.isNotEmpty() }?.sum()
            AmountField(
                value = text[WHOLE].orEmpty(),
                onValueChange = { text[WHOLE] = it; errors.remove(WHOLE) },
                label = "Estimate for the whole category",
                placeholder = subSum?.let { MoneyUtils.toInputString(it, currency) },
                currency = currency,
                isError = errors[WHOLE] == true,
                supporting = when {
                    errors[WHOLE] == true -> "Enter an amount, or leave empty"
                    text[WHOLE].isNullOrBlank() && subSum != null ->
                        "Empty: the subcategory estimates (${MoneyUtils.formatAmountShort(subSum, currency)}) are used"
                    else -> "Optional if you estimate the subcategories below"
                }
            )

            if (subcategories.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(top = 4.dp))
                Text("Per subcategory", style = MaterialTheme.typography.titleSmall)
                subcategories.forEach { sub ->
                    val spent = subLines[sub.id]?.spent ?: 0L
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                sub.name + if (sub.isArchived) " (archived)" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (spent > 0) "Spent ${MoneyUtils.formatAmountShort(spent, currency)}" else "Nothing spent yet",
                                style = MaterialTheme.typography.bodySmall.tabular,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        AmountField(
                            value = text[sub.id].orEmpty(),
                            onValueChange = { text[sub.id] = it; errors.remove(sub.id) },
                            label = "Estimate",
                            currency = currency,
                            isError = errors[sub.id] == true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
                if (subSum != null) {
                    Text(
                        "Subcategories add up to ${MoneyUtils.formatAmountShort(subSum, currency)}",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (text.values.any { it.isNotBlank() }) {
                TextButton(onClick = { text.keys.toList().forEach { text[it] = "" }; errors.clear() }) {
                    Text("Clear all estimates")
                }
            }
        }
    }
}

@Composable
private fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    currency: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supporting: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        prefix = { Text(MoneyUtils.symbol(currency)) },
        isError = isError,
        supportingText = supporting?.let { { Text(it) } },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.tabular,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = modifier.fillMaxWidth()
    )
}
