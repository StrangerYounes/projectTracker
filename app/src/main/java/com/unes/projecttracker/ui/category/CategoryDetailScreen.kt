package com.unes.projecttracker.ui.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.CategoryBadge
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(viewModel: CategoryDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    ShowMessages(state.message, snackbarHostState, viewModel::onMessageShown)
    val category = state.category

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category?.name ?: "Category") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    if (category != null) IconButton(onClick = viewModel::openEditCategory) { Icon(Icons.Default.Edit, "Edit category") }
                }
            )
        },
        floatingActionButton = {
            if (category != null) {
                ExtendedFloatingActionButton(
                    text = { Text("New subcategory") },
                    icon = { Icon(Icons.Default.Add, null) },
                    onClick = viewModel::openCreateDialog
                )
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        if (state.isLoading || category == null) return@Scaffold
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 104.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "header") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp, top = 4.dp)
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryBadge(category.iconIdentifier, category.iconColor, size = 56.dp)
                        Spacer(Modifier.width(16.dp))
                        Text(
                            "Subcategories are optional. Use them for detail, like Plumbing → Labor / Materials.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (state.active.isEmpty()) {
                item(key = "empty") {
                    Text(
                        "No subcategories yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
            items(state.active, key = { it.id }) { sub ->
                SubRow(sub, state.usage[sub.id] ?: 0, onClick = { viewModel.openEditDialog(sub) }, trailing = {
                    IconButton(onClick = { viewModel.archive(sub) }) { Icon(Icons.Default.Archive, "Archive ${sub.name}") }
                }, modifier = Modifier.animateItem())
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
                    items(state.archived, key = { it.id }) { sub ->
                        SubRow(sub, state.usage[sub.id] ?: 0, onClick = { viewModel.openEditDialog(sub) }, trailing = {
                            IconButton(onClick = { viewModel.restore(sub) }) { Icon(Icons.Default.Unarchive, "Restore ${sub.name}") }
                        }, modifier = Modifier.animateItem().alpha(0.7f))
                    }
                }
            }
        }
    }

    if (state.isFormOpen && category != null) {
        val sub = state.subcategoryToEdit
        CategoryEditorSheet(
            title = when {
                state.isEditingCategory -> "Edit category"
                sub == null -> "New subcategory"
                else -> "Edit subcategory"
            },
            initialName = if (state.isEditingCategory) category.name else sub?.name,
            initialIcon = if (state.isEditingCategory) category.iconIdentifier else sub?.iconIdentifier ?: category.iconIdentifier,
            initialColor = if (state.isEditingCategory) category.iconColor else sub?.iconColor ?: category.iconColor,
            nameError = state.nameValidationError,
            onNameChanged = viewModel::clearNameValidationError,
            onDismiss = viewModel::closeDialog,
            onSave = viewModel::save
        )
    }
}

@Composable
private fun SubRow(
    sub: Subcategory,
    usage: Int,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.fillMaxWidth()) {
        ListItem(
            leadingContent = { CategoryBadge(sub.iconIdentifier, sub.iconColor) },
            headlineContent = { Text(sub.name) },
            supportingContent = { Text(if (usage == 1) "1 expense" else "$usage expenses") },
            trailingContent = { Box { trailing() } },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
