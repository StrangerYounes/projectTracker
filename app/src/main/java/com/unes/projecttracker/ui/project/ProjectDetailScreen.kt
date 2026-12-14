package com.unes.projecttracker.ui.project

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.repository.ExportNames
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.BudgetBar
import com.unes.projecttracker.ui.components.BudgetState
import com.unes.projecttracker.ui.components.BudgetStatus
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.ConfirmDialog
import com.unes.projecttracker.ui.components.EmptyState
import com.unes.projecttracker.ui.components.budgetColor
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailScreen(
    viewModel: ProjectDetailViewModel,
    onBack: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenEstimates: () -> Unit,
    onManageCategories: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex < 2 } }
    val today = remember { DateUtils.formatIso(DateUtils.todayEpochDay()) }

    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportJson)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }

    ShowMessages(state.message, snackbarHostState, viewModel::onMessageShown, onAction = viewModel::undoDelete)

    LaunchedEffect(state.projectDeleted) { if (state.projectDeleted) onBack() }
    BackHandler(enabled = state.isSearchActive) { viewModel.setSearchActive(false) }

    val project = state.project

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (state.isSearchActive) {
                SearchBarTop(
                    query = state.searchQuery,
                    onQueryChange = viewModel::setQuery,
                    onClose = { viewModel.setSearchActive(false) }
                )
            } else {
                TopAppBar(
                    title = {
                        Text(project?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to projects")
                        }
                    },
                    actions = {
                        if (project != null) {
                            IconButton(onClick = { viewModel.setSearchActive(true) }) {
                                Icon(Icons.Default.Search, contentDescription = "Search expenses")
                            }
                            IconButton(onClick = onOpenStatistics) {
                                Icon(Icons.Default.Insights, contentDescription = "Statistics")
                            }
                            DetailMenu(
                                project = project,
                                onEdit = viewModel::openProjectEditor,
                                onEstimates = onOpenEstimates,
                                onExportJson = { jsonLauncher.launch(ExportNames.backupProject(project.name, today)) },
                                onExportCsv = { csvLauncher.launch(ExportNames.csvProject(project.name, today)) },
                                onManageCategories = onManageCategories,
                                onArchiveToggle = viewModel::toggleArchived,
                                onDelete = viewModel::requestDeleteProject
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            }
        },
        floatingActionButton = {
            if (project != null && !state.isSearchActive) {
                ExtendedFloatingActionButton(
                    text = { Text("Add expense") },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = viewModel::openNewExpense,
                    expanded = fabExpanded
                )
            }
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
                    primaryActionLabel = "Back to projects",
                    onPrimaryAction = onBack,
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> ExpenseList(
                    state = state,
                    project = project,
                    listState = listState,
                    viewModel = viewModel,
                    onOpenStatistics = onOpenStatistics,
                    onOpenEstimates = onOpenEstimates
                )
            }
        }
    }

    val editor = state.editor
    if (editor != null && project != null) {
        ExpenseEditorSheet(
            editor = editor,
            currency = project.currency,
            categories = state.categories,
            recentCategoryIds = state.recentCategoryIds,
            payees = state.payees,
            onDismiss = viewModel::closeEditor,
            onAmountChanged = viewModel::onAmountChanged,
            onDateChanged = viewModel::onDateChanged,
            onCategorySelected = viewModel::onCategorySelected,
            onSubcategorySelected = viewModel::onSubcategorySelected,
            onPayeeChanged = viewModel::onPayeeChanged,
            onNoteChanged = viewModel::onNoteChanged,
            onSave = viewModel::saveExpense,
            onDuplicate = viewModel::duplicateExpense,
            onDelete = viewModel::deleteEditingExpense,
            onManageCategories = {
                viewModel.closeEditor()
                onManageCategories()
            },
            estimateImpact = state.editorEstimateImpact
        )
    }

    if (state.isEditingProject && project != null) {
        ProjectEditorSheet(project = project, onDismiss = viewModel::closeProjectEditor, onSave = viewModel::saveProject)
    }

    if (state.isConfirmingDelete && project != null) {
        ConfirmDialog(
            title = "Delete \"${project.name}\"?",
            message = if (state.expenseCount > 0) {
                "This permanently deletes the project and its ${state.expenseCount} expenses. Consider archiving it or exporting a backup first."
            } else "This permanently deletes the project.",
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Default.Delete,
            onConfirm = viewModel::confirmDeleteProject,
            onDismiss = viewModel::cancelDeleteProject
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseList(
    state: ProjectDetailUiState,
    project: Project,
    listState: androidx.compose.foundation.lazy.LazyListState,
    viewModel: ProjectDetailViewModel,
    onOpenStatistics: () -> Unit,
    onOpenEstimates: () -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!state.isSearchActive) {
            item(key = "summary") {
                SummaryCard(state, project, onOpenStatistics, onOpenEstimates, Modifier.padding(top = 4.dp, bottom = 12.dp))
            }
            if (project.isArchived) {
                item(key = "archived") {
                    ArchivedBanner(onUnarchive = viewModel::toggleArchived)
                }
            }
        }
        if (state.usedCategories.size >= 2) {
            item(key = "filters") {
                CategoryFilterRow(
                    categories = state.usedCategories,
                    selected = state.categoryFilter,
                    onSelect = viewModel::setCategoryFilter
                )
            }
        }
        if (state.isFiltered) {
            item(key = "results") {
                Text(
                    text = if (state.filteredCount == 0) "No matching expenses"
                    else "${state.filteredCount} ${if (state.filteredCount == 1) "expense" else "expenses"} · " +
                        MoneyUtils.formatAmount(state.filteredTotal, project.currency),
                    style = MaterialTheme.typography.labelLarge.tabular,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                )
            }
        }

        if (state.expenseCount == 0) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    title = "No expenses yet",
                    message = "Log your first expense. Amounts, dates and categories can always be edited later.",
                    primaryActionLabel = "Add expense",
                    primaryActionIcon = Icons.Default.Add,
                    onPrimaryAction = viewModel::openNewExpense,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        state.items.forEach { item ->
            when (item) {
                is ExpenseListItem.MonthHeader -> stickyHeader(key = item.key, contentType = "month") {
                    MonthHeader(item, project.currency)
                }
                is ExpenseListItem.DayHeader -> item(key = item.key, contentType = "day") {
                    DayHeader(item, project.currency, Modifier.animateItem())
                }
                is ExpenseListItem.Row -> item(key = item.key, contentType = "row") {
                    SwipeableExpenseRow(
                        row = item,
                        currency = project.currency,
                        onClick = { viewModel.openExpense(item.expense) },
                        onDelete = { viewModel.deleteExpense(item.expense) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    state: ProjectDetailUiState,
    project: Project,
    onOpenStatistics: () -> Unit,
    onOpenEstimates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("Total spent", style = MaterialTheme.typography.labelLarge)
            Text(
                MoneyUtils.formatAmount(state.totalSpent, project.currency),
                style = MaterialTheme.typography.displaySmall.tabular
            )

            val budget = project.budget
            if (budget != null && budget > 0) {
                val status = BudgetStatus(state.totalSpent, budget)
                Spacer(Modifier.height(14.dp))
                BudgetBar(status, trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        "${status.percent}% of ${MoneyUtils.formatAmountShort(budget, project.currency)} budget",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (status.state == BudgetState.OVER) "${MoneyUtils.formatAmountShort(-status.remaining, project.currency)} over"
                        else "${MoneyUtils.formatAmountShort(status.remaining, project.currency)} left",
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = if (status.state == BudgetState.ON_TRACK) Color.Unspecified else budgetColor(status.state)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                MiniStat("This month", MoneyUtils.formatAmountShort(state.spentThisMonth, project.currency), Modifier.weight(1f))
                MiniStat("Last 30 days", MoneyUtils.formatAmountShort(state.spentLast30Days, project.currency), Modifier.weight(1f))
                MiniStat("Expenses", state.expenseCount.toString(), Modifier.weight(0.7f))
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f))
            Spacer(Modifier.height(4.dp))
            if (state.expenseCount > 0) {
                CardLink(Icons.Default.Insights, "Statistics & breakdown", onOpenStatistics)
            }
            CardLink(Icons.Default.Calculate, "Estimates vs actual", onOpenEstimates)
        }
    }
}

@Composable
private fun CardLink(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium.tabular, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ArchivedBanner(onUnarchive: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 8.dp)) {
            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text("This project is archived", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onUnarchive) { Text("Unarchive") }
        }
    }
}

@Composable
private fun CategoryFilterRow(categories: List<Category>, selected: String?, onSelect: (String?) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "all") {
            FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("All") })
        }
        items(categories, key = { it.id }) { category ->
            FilterChip(
                selected = selected == category.id,
                onClick = { onSelect(if (selected == category.id) null else category.id) },
                label = { Text(category.name) },
                leadingIcon = { CategoryBadge(category.iconIdentifier, category.iconColor, size = 22.dp) }
            )
        }
    }
}

@Composable
private fun MonthHeader(header: ExpenseListItem.MonthHeader, currency: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = 16.dp, bottom = 4.dp, start = 4.dp, end = 4.dp)
    ) {
        Text(header.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(
            MoneyUtils.formatAmount(header.total, currency),
            style = MaterialTheme.typography.titleSmall.tabular,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun DayHeader(header: ExpenseListItem.DayHeader, currency: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp, start = 4.dp, end = 4.dp)
    ) {
        Text(
            header.label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            MoneyUtils.formatAmount(header.total, currency),
            style = MaterialTheme.typography.labelMedium.tabular,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun RowPosition.shape(): RoundedCornerShape {
    val big = 20.dp
    val small = 4.dp
    return when (this) {
        RowPosition.SINGLE -> RoundedCornerShape(big)
        RowPosition.FIRST -> RoundedCornerShape(topStart = big, topEnd = big, bottomStart = small, bottomEnd = small)
        RowPosition.MIDDLE -> RoundedCornerShape(small)
        RowPosition.LAST -> RoundedCornerShape(topStart = small, topEnd = small, bottomStart = big, bottomEnd = big)
    }
}

@Composable
private fun SwipeableExpenseRow(
    row: ExpenseListItem.Row,
    currency: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val shape = row.position.shape()
    Box(modifier.padding(bottom = if (row.position == RowPosition.LAST || row.position == RowPosition.SINGLE) 0.dp else 2.dp)) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            onDismiss = { if (it == SwipeToDismissBoxValue.EndToStart) onDelete() },
            backgroundContent = {
                Box(
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.errorContainer, shape)
                        .padding(end = 24.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        ) {
            ExpenseRow(row, currency, shape, onClick)
        }
    }
}

@Composable
private fun ExpenseRow(
    row: ExpenseListItem.Row,
    currency: String,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    val expense = row.expense
    val category = row.category
    val sub = row.subcategory
    val categoryName = category?.name ?: "Unknown category"
    val note = expense.note?.takeIf { it.isNotBlank() }
    // Categories are the meaningful level (e.g. trades); subcategories are often generic.
    val title = note ?: categoryName
    val archivedSuffix = if (category?.isArchived == true) " (archived)" else ""
    val details = buildList {
        when {
            // Title is the note: show where it belongs.
            note != null -> add(categoryName + archivedSuffix)
            // Title is the category itself: only flag archived.
            archivedSuffix.isNotEmpty() -> add("Archived category")
        }
        sub?.let { add(it.name) }
        expense.payee?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString(" · ")

    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            CategoryBadge(
                iconIdentifier = sub?.iconIdentifier ?: category?.iconIdentifier,
                colorHex = sub?.iconColor ?: category?.iconColor,
                contentDescription = categoryName
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (details.isNotEmpty()) {
                    Text(
                        details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                MoneyUtils.formatAmount(expense.amount, currency),
                style = MaterialTheme.typography.titleMedium.tabular
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchBarTop(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    TopAppBar(
        navigationIcon = {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search") }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search note, payee, category, amount") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Default.Close, contentDescription = "Clear") }
            }
        }
    )
}

@Composable
private fun DetailMenu(
    project: Project,
    onEdit: () -> Unit,
    onEstimates: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onManageCategories: () -> Unit,
    onArchiveToggle: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More options") }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Edit project") }, leadingIcon = { Icon(Icons.Default.Edit, null) },
                onClick = { expanded = false; onEdit() })
            DropdownMenuItem(text = { Text("Estimates") }, leadingIcon = { Icon(Icons.Default.Calculate, null) },
                onClick = { expanded = false; onEstimates() })
            DropdownMenuItem(text = { Text("Manage categories") }, leadingIcon = { Icon(Icons.Default.Category, null) },
                onClick = { expanded = false; onManageCategories() })
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Export backup") }, leadingIcon = { Icon(Icons.Default.Save, null) },
                onClick = { expanded = false; onExportJson() })
            DropdownMenuItem(text = { Text("Export spreadsheet (CSV)") }, leadingIcon = { Icon(Icons.Default.TableChart, null) },
                onClick = { expanded = false; onExportCsv() })
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(if (project.isArchived) "Unarchive" else "Archive") },
                leadingIcon = { Icon(if (project.isArchived) Icons.Default.Unarchive else Icons.Default.Archive, null) },
                onClick = { expanded = false; onArchiveToggle() }
            )
            DropdownMenuItem(
                text = { Text("Delete project", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { expanded = false; onDelete() }
            )
        }
    }
}
