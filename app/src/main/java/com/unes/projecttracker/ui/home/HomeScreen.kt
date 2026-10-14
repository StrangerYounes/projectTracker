package com.unes.projecttracker.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Project
import com.unes.projecttracker.data.model.ProjectOverview
import com.unes.projecttracker.data.repository.ExportNames
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.BudgetBar
import com.unes.projecttracker.ui.components.BudgetState
import com.unes.projecttracker.ui.components.BudgetStatus
import com.unes.projecttracker.ui.components.ConfirmDialog
import com.unes.projecttracker.ui.components.EmptyState
import com.unes.projecttracker.ui.components.ProjectAvatar
import com.unes.projecttracker.ui.components.budgetColor
import com.unes.projecttracker.ui.project.ProjectEditorSheet
import com.unes.projecttracker.ui.theme.tabular
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.MoneyUtils
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenProject: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

    var pendingExportId by rememberSaveable { mutableStateOf<String?>(null) }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val id = pendingExportId
        if (uri != null && id != null) viewModel.backupProject(id, uri)
        pendingExportId = null
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val id = pendingExportId
        if (uri != null && id != null) viewModel.exportCsv(id, uri)
        pendingExportId = null
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.restore(uri)
    }

    ShowMessages(uiState.message, snackbarHostState, viewModel::onMessageShown, onAction = viewModel::undoArchive)

    LaunchedEffect(uiState.openProjectId) {
        uiState.openProjectId?.let {
            onOpenProject(it)
            viewModel.onProjectOpened()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Projects") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            if (uiState.hasProjects) {
                ExtendedFloatingActionButton(
                    text = { Text("New project") },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    onClick = viewModel::openCreate,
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
            if (uiState.isWorking) {
                LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
            when {
                uiState.isLoading -> Unit
                !uiState.hasProjects -> EmptyState(
                    icon = Icons.Outlined.Savings,
                    title = "Know what your projects really cost",
                    message = "Create a project for a renovation, a trip or anything else, then log expenses as they happen.",
                    primaryActionLabel = "Create your first project",
                    primaryActionIcon = Icons.Default.Add,
                    onPrimaryAction = viewModel::openCreate,
                    secondaryActionLabel = "Restore from a backup",
                    onSecondaryAction = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.align(Alignment.Center)
                )
                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (uiState.monthTotals.isNotEmpty()) {
                        item(key = "month") { MonthSummary(uiState.monthTotals) }
                    }
                    items(uiState.active, key = { it.project.id }) { overview ->
                        ProjectCard(
                            overview = overview,
                            onClick = { onOpenProject(overview.project.id) },
                            onEdit = { viewModel.openEdit(overview.project) },
                            onArchiveToggle = { viewModel.setArchived(overview.project, !overview.project.isArchived) },
                            onExportJson = {
                                pendingExportId = overview.project.id
                                jsonLauncher.launch(ExportNames.backupProject(overview.project.name, DateUtils.formatIso(DateUtils.todayEpochDay())))
                            },
                            onExportCsv = {
                                pendingExportId = overview.project.id
                                csvLauncher.launch(ExportNames.csvProject(overview.project.name, DateUtils.formatIso(DateUtils.todayEpochDay())))
                            },
                            onDelete = { viewModel.requestDelete(overview) },
                            modifier = Modifier.animateItem()
                        )
                    }
                    if (uiState.active.isEmpty()) {
                        item(key = "all-archived") {
                            Text(
                                "All projects are archived. Create a new one or restore one below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                    if (uiState.archived.isNotEmpty()) {
                        item(key = "archived-header") {
                            TextButton(onClick = viewModel::toggleShowArchived, modifier = Modifier.animateItem()) {
                                Icon(
                                    if (uiState.showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Archived (${uiState.archived.size})")
                            }
                        }
                        if (uiState.showArchived) {
                            items(uiState.archived, key = { it.project.id }) { overview ->
                                ProjectCard(
                                    overview = overview,
                                    onClick = { onOpenProject(overview.project.id) },
                                    onEdit = { viewModel.openEdit(overview.project) },
                                    onArchiveToggle = { viewModel.setArchived(overview.project, false) },
                                    onExportJson = {
                                        pendingExportId = overview.project.id
                                        jsonLauncher.launch(ExportNames.backupProject(overview.project.name, DateUtils.formatIso(DateUtils.todayEpochDay())))
                                    },
                                    onExportCsv = {
                                        pendingExportId = overview.project.id
                                        csvLauncher.launch(ExportNames.csvProject(overview.project.name, DateUtils.formatIso(DateUtils.todayEpochDay())))
                                    },
                                    onDelete = { viewModel.requestDelete(overview) },
                                    modifier = Modifier
                                        .animateItem()
                                        .alpha(0.75f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (val editor = uiState.editor) {
        null -> Unit
        else -> ProjectEditorSheet(
            project = (editor as? ProjectEditorTarget.Edit)?.project,
            onDismiss = viewModel::closeEditor,
            onSave = viewModel::save
        )
    }

    uiState.deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete \"${target.project.name}\"?",
            message = if (target.expenseCount > 0) {
                "This permanently deletes the project and its ${target.expenseCount} expenses. Consider archiving it or exporting a backup first."
            } else {
                "This permanently deletes the project."
            },
            confirmLabel = "Delete",
            destructive = true,
            icon = Icons.Default.Delete,
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete
        )
    }
}

@Composable
private fun MonthSummary(totals: List<Pair<String, Long>>) {
    Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
        Text(
            "Spent this month",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            totals.joinToString("  ·  ") { (currency, amount) -> MoneyUtils.formatAmountShort(amount, currency) },
            style = MaterialTheme.typography.headlineMedium.tabular,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ProjectCard(
    overview: ProjectOverview,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onArchiveToggle: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val project = overview.project
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProjectAvatar(project)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        project.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = project.description?.takeIf { it.isNotBlank() } ?: activityLine(overview),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                ProjectMenu(project, onEdit, onArchiveToggle, onExportJson, onExportCsv, onDelete)
            }

            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.padding(end = 12.dp)
            ) {
                Text(
                    MoneyUtils.formatAmount(overview.totalSpent, project.currency),
                    style = MaterialTheme.typography.headlineSmall.tabular,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.width(12.dp))
                if (overview.spentThisMonth > 0) {
                    Text(
                        "+${MoneyUtils.formatAmountShort(overview.spentThisMonth, project.currency)} this month",
                        style = MaterialTheme.typography.labelMedium.tabular,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(bottom = 4.dp)
                    )
                }
            }

            val budget = project.budget
            if (budget != null && budget > 0) {
                val status = BudgetStatus(overview.totalSpent, budget)
                Spacer(Modifier.height(12.dp))
                Column(Modifier.padding(end = 12.dp)) {
                    BudgetBar(status)
                    Spacer(Modifier.height(6.dp))
                    Row {
                        Text(
                            "${status.percent}% of ${MoneyUtils.formatAmountShort(budget, project.currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (status.state == BudgetState.OVER) {
                                "${MoneyUtils.formatAmountShort(-status.remaining, project.currency)} over"
                            } else {
                                "${MoneyUtils.formatAmountShort(status.remaining, project.currency)} left"
                            },
                            style = MaterialTheme.typography.labelMedium.tabular,
                            color = if (status.state == BudgetState.ON_TRACK) MaterialTheme.colorScheme.onSurfaceVariant else budgetColor(status.state)
                        )
                    }
                }
            }
        }
    }
}

private fun activityLine(overview: ProjectOverview): String {
    if (overview.expenseCount == 0) return "No expenses yet"
    val count = if (overview.expenseCount == 1) "1 expense" else "${overview.expenseCount} expenses"
    val last = overview.lastExpenseDay?.let { " · last ${DateUtils.formatDate(it).replaceFirstChar { c -> c.lowercase() }}" }.orEmpty()
    return count + last
}

@Composable
private fun ProjectMenu(
    project: Project,
    onEdit: () -> Unit,
    onArchiveToggle: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Options for ${project.name}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Edit") },
                leadingIcon = { Icon(Icons.Default.Edit, null) },
                onClick = { expanded = false; onEdit() }
            )
            DropdownMenuItem(
                text = { Text("Export backup") },
                leadingIcon = { Icon(Icons.Default.Save, null) },
                onClick = { expanded = false; onExportJson() }
            )
            DropdownMenuItem(
                text = { Text("Export spreadsheet (CSV)") },
                leadingIcon = { Icon(Icons.Default.TableChart, null) },
                onClick = { expanded = false; onExportCsv() }
            )
            DropdownMenuItem(
                text = { Text(if (project.isArchived) "Unarchive" else "Archive") },
                leadingIcon = { Icon(if (project.isArchived) Icons.Default.Unarchive else Icons.Default.Archive, null) },
                onClick = { expanded = false; onArchiveToggle() }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                onClick = { expanded = false; onDelete() }
            )
        }
    }
}
