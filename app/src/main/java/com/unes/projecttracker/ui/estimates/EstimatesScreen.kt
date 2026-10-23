package com.unes.projecttracker.ui.estimates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.CategoryEstimateLine
import com.unes.projecttracker.data.model.EstimateReport
import com.unes.projecttracker.data.model.SubcategoryEstimateLine
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.BudgetBar
import com.unes.projecttracker.ui.components.BudgetState
import com.unes.projecttracker.ui.components.BudgetStatus
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.EmptyState
import com.unes.projecttracker.ui.components.budgetColor
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.MoneyUtils
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstimatesScreen(
    viewModel: EstimatesViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pickingCategory by rememberSaveable { mutableStateOf(false) }
    ShowMessages(state.message, snackbarHostState, viewModel::onMessageShown)

    val project = state.project
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Estimates")
                        if (project != null) {
                            Text(
                                project.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                state.isLoading -> Unit
                project == null -> EmptyState(
                    icon = Icons.Default.SearchOff,
                    title = "Project not found",
                    message = "It may have been deleted.",
                    primaryActionLabel = "Back",
                    onPrimaryAction = onBack,
                    modifier = Modifier.align(Alignment.Center)
                )
                state.report.lines.isEmpty() -> EmptyState(
                    icon = Icons.Default.Calculate,
                    title = "No estimates yet",
                    message = "Write down what you expect each category to cost. As expenses come in, you'll see where the real cost differs from your estimate.",
                    primaryActionLabel = "Add an estimate",
                    primaryActionIcon = Icons.Default.Add,
                    onPrimaryAction = { pickingCategory = true },
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "summary") { SummaryCard(state.report, project.currency, project.budget) }
                    if (!state.report.hasEstimates) {
                        item(key = "hint") {
                            Text(
                                "Tap a category to enter what you expect it to cost in total, or per subcategory.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(state.report.lines, key = { it.category.id }) { line ->
                        CategoryCard(line, project.currency, onClick = { viewModel.openEditor(line.category.id) }, modifier = Modifier.animateItem())
                    }
                    if (state.otherCategories.isNotEmpty()) {
                        item(key = "add") {
                            OutlinedButton(
                                onClick = { pickingCategory = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Estimate another category")
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickingCategory) {
        CategoryPickerDialog(
            categories = state.otherCategories,
            onSelect = { pickingCategory = false; viewModel.openEditor(it) },
            onDismiss = { pickingCategory = false }
        )
    }

    val editingId = state.editingCategoryId
    val editingCategory = state.categories.firstOrNull { it.id == editingId }
    if (editingCategory != null && project != null) {
        EstimateEditorSheet(
            category = editingCategory,
            line = state.report.lines.firstOrNull { it.category.id == editingId },
            currency = project.currency,
            onDismiss = viewModel::closeEditor,
            onSave = { own, subs -> viewModel.save(editingCategory.id, own, subs) }
        )
    }
}

/** "1,200 over (+15%)" / "300 left" for a line with an estimate. */
internal fun varianceText(spent: Long, estimate: Long, currency: String): String {
    val diff = spent - estimate
    return when {
        diff > 0 && estimate > 0 -> "${MoneyUtils.formatAmountShort(diff, currency)} over (+${diff * 100 / estimate}%)"
        diff > 0 -> "${MoneyUtils.formatAmountShort(diff, currency)} over"
        diff == 0L -> "Exactly on estimate"
        else -> "${MoneyUtils.formatAmountShort(-diff, currency)} left"
    }
}

@Composable
private fun SummaryCard(report: EstimateReport, currency: String, budget: Long?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            val faint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            if (report.hasEstimates) {
                val status = BudgetStatus(report.spentOnEstimated, report.totalEstimate)
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("Spent", style = MaterialTheme.typography.labelLarge)
                        Text(
                            MoneyUtils.formatAmountShort(report.spentOnEstimated, currency),
                            style = MaterialTheme.typography.headlineMedium.tabular
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Estimated", style = MaterialTheme.typography.labelLarge, color = faint)
                        Text(
                            MoneyUtils.formatAmountShort(report.totalEstimate, currency),
                            style = MaterialTheme.typography.titleLarge.tabular
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                BudgetBar(status, trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        "${status.percent}% of what you estimated",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        varianceText(report.spentOnEstimated, report.totalEstimate, currency),
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = if (status.state == BudgetState.ON_TRACK) Color.Unspecified else budgetColor(status.state)
                    )
                }
                val notes = buildList {
                    if (report.unestimatedSpent > 0) {
                        add("${MoneyUtils.formatAmountShort(report.unestimatedSpent, currency)} spent in categories without an estimate")
                    }
                    if (budget != null && budget > 0) {
                        val pct = report.totalEstimate * 100 / budget
                        add("Estimates add up to $pct% of the ${MoneyUtils.formatAmountShort(budget, currency)} budget")
                    }
                }
                if (notes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
                    Spacer(Modifier.height(10.dp))
                    notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = faint) }
                }
            } else {
                Text("Spent so far", style = MaterialTheme.typography.labelLarge)
                Text(MoneyUtils.formatAmountShort(report.totalSpent, currency), style = MaterialTheme.typography.headlineMedium.tabular)
                Spacer(Modifier.height(4.dp))
                Text("No estimates yet", style = MaterialTheme.typography.bodyMedium, color = faint)
            }
        }
    }
}

@Composable
private fun CategoryCard(line: CategoryEstimateLine, currency: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(line.category.iconIdentifier, line.category.iconColor, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        line.category.name + if (line.category.isArchived) " (archived)" else "",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val estimate = line.estimate
                    val status = estimate?.let { BudgetStatus(line.spent, it) }
                    Text(
                        when {
                            estimate == null -> "No estimate · tap to add"
                            else -> varianceText(line.spent, estimate, currency)
                        },
                        style = MaterialTheme.typography.bodySmall.tabular,
                        color = when {
                            status == null || status.state == BudgetState.ON_TRACK -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> budgetColor(status.state)
                        }
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(MoneyUtils.formatAmountShort(line.spent, currency), style = MaterialTheme.typography.titleMedium.tabular)
                    line.estimate?.let {
                        Text(
                            "of ${MoneyUtils.formatAmountShort(it, currency)}",
                            style = MaterialTheme.typography.bodySmall.tabular,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            line.estimate?.let {
                Spacer(Modifier.height(10.dp))
                BudgetBar(BudgetStatus(line.spent, it))
            }
            if (line.spentOutsideEstimatedSubcategories > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Includes ${MoneyUtils.formatAmountShort(line.spentOutsideEstimatedSubcategories, currency)} not covered by a subcategory estimate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (line.subcategoriesExceedOwn) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Subcategory estimates add up to ${MoneyUtils.formatAmountShort(line.subcategoryEstimateSum ?: 0, currency)}, more than this estimate",
                    style = MaterialTheme.typography.bodySmall,
                    color = budgetColor(BudgetState.NEAR_LIMIT)
                )
            }
            val showSubs = line.subcategories.any { it.subcategoryId != null || it.estimate != null }
            if (showSubs) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(Modifier.padding(top = 4.dp)) {
                    line.subcategories.forEach { SubcategoryRow(it, currency) }
                }
            }
        }
    }
}

@Composable
private fun SubcategoryRow(line: SubcategoryEstimateLine, currency: String) {
    val estimate = line.estimate
    val status = estimate?.let { BudgetStatus(line.spent, it) }
    Column(Modifier.padding(start = 52.dp, top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                line.name + if (line.isArchived) " (archived)" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = if (line.subcategoryId == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                buildString {
                    append(MoneyUtils.formatAmountShort(line.spent, currency))
                    if (estimate != null) append(" / ").append(MoneyUtils.formatAmountShort(estimate, currency))
                },
                style = MaterialTheme.typography.bodySmall.tabular,
                color = when {
                    status == null || status.state == BudgetState.ON_TRACK -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> budgetColor(status.state)
                }
            )
        }
        if (status != null) {
            Spacer(Modifier.height(4.dp))
            BudgetBar(status, modifier = Modifier.heightIn(max = 4.dp))
        }
    }
}

@Composable
private fun CategoryPickerDialog(
    categories: List<Category>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Estimate a category") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(categories, key = { it.id }) { category ->
                    ListItem(
                        headlineContent = { Text(category.name) },
                        leadingContent = { CategoryBadge(category.iconIdentifier, category.iconColor, size = 32.dp) },
                        modifier = Modifier.clickable { onSelect(category.id) }
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
