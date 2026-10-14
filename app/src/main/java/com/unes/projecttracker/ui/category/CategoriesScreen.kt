package com.unes.projecttracker.ui.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Category
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.components.ConfirmDialog
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    viewModel: CategoriesViewModel,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ShowMessages(state.message, snackbarHostState, viewModel::onMessageShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("New category") },
                icon = { Icon(Icons.Default.Add, null) },
                onClick = viewModel::openCreateDialog
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hint") {
                Text(
                    "Tap a category to manage its subcategories.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
            items(state.active, key = { it.id }) { category ->
                CategoryRow(
                    category = category,
                    usage = state.usage[category.id] ?: 0,
                    onClick = { onOpenCategory(category.id) },
                    onEdit = { viewModel.openEditDialog(category) },
                    onArchive = { viewModel.requestArchiveCategory(category) },
                    onRestore = {},
                    onMerge = { viewModel.requestMerge(category) },
                    modifier = Modifier.animateItem()
                )
            }
            if (state.archived.isNotEmpty()) {
                item(key = "archived-toggle") {
                    TextButton(onClick = viewModel::toggleShowArchived, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(if (state.showArchived) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Archived (${state.archived.size})")
                    }
                }
                if (state.showArchived) {
                    items(state.archived, key = { it.id }) { category ->
                        CategoryRow(
                            category = category,
                            usage = state.usage[category.id] ?: 0,
                            onClick = { onOpenCategory(category.id) },
                            onEdit = { viewModel.openEditDialog(category) },
                            onArchive = {},
                            onRestore = { viewModel.restoreCategory(category) },
                            onMerge = { viewModel.requestMerge(category) },
                            modifier = Modifier.animateItem().alpha(0.7f)
                        )
                    }
                }
            }
        }
    }

    if (state.isFormOpen) {
        val editing = state.categoryToEdit
        CategoryEditorSheet(
            title = if (editing == null) "New category" else "Edit category",
            initialName = editing?.name,
            initialIcon = editing?.iconIdentifier,
            initialColor = editing?.iconColor,
            nameError = state.nameValidationError,
            onNameChanged = viewModel::clearNameValidationError,
            onDismiss = viewModel::closeDialog,
            onSave = viewModel::saveCategory
        )
    }

    state.categoryToArchive?.let { category ->
        ConfirmDialog(
            title = "Archive \"${category.name}\"?",
            message = "It won't be offered for new expenses. Existing expenses keep this category, and you can restore it any time.",
            confirmLabel = "Archive",
            icon = Icons.Default.Archive,
            onConfirm = viewModel::confirmArchiveCategory,
            onDismiss = viewModel::cancelArchiveCategory
        )
    }

    state.categoryToMerge?.let { source ->
        MergeDialog(
            source = source,
            usage = state.usage[source.id] ?: 0,
            targets = state.active.filter { it.id != source.id },
            onPick = viewModel::mergeInto,
            onDismiss = viewModel::cancelMerge
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    usage: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onMerge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subs = category.subcategories.count { !it.isArchived }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        ListItem(
            leadingContent = { CategoryBadge(category.iconIdentifier, category.iconColor) },
            headlineContent = { Text(category.name) },
            supportingContent = {
                Text(
                    listOf(
                        if (subs == 1) "1 subcategory" else "$subs subcategories",
                        if (usage == 1) "1 expense" else "$usage expenses"
                    ).joinToString(" · ")
                )
            },
            trailingContent = {
                var expanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { expanded = true }) { Icon(Icons.Default.MoreVert, "Options for ${category.name}") }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { expanded = false; onEdit() })
                        if (usage > 0) {
                            DropdownMenuItem(text = { Text("Merge into…") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.MergeType, null) },
                                onClick = { expanded = false; onMerge() })
                        }
                        if (category.isArchived) {
                            DropdownMenuItem(text = { Text("Restore") }, leadingIcon = { Icon(Icons.Default.Unarchive, null) },
                                onClick = { expanded = false; onRestore() })
                        } else {
                            DropdownMenuItem(text = { Text("Archive") }, leadingIcon = { Icon(Icons.Default.Archive, null) },
                                onClick = { expanded = false; onArchive() })
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent)
        )
    }
}

@Composable
private fun MergeDialog(
    source: Category,
    usage: Int,
    targets: List<Category>,
    onPick: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Merge \"${source.name}\" into…") },
        text = {
            Column {
                Text(
                    "Its $usage ${if (usage == 1) "expense moves" else "expenses move"} to the category you pick (their subcategory is cleared), then \"${source.name}\" is archived.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.padding(4.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(targets, key = { it.id }) { target ->
                        ListItem(
                            leadingContent = { CategoryBadge(target.iconIdentifier, target.iconColor, size = 32.dp) },
                            headlineContent = { Text(target.name) },
                            modifier = Modifier.clickable { onPick(target) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
