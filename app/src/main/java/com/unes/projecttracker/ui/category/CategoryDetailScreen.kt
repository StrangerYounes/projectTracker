package com.unes.projecttracker.ui.category

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.unes.projecttracker.data.model.Subcategory
import com.unes.projecttracker.ui.util.AppSnackbarHost
import com.unes.projecttracker.ui.util.ColorPalette
import com.unes.projecttracker.ui.util.IconRegistry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    uiState: CategoryDetailUiState,
    onBackClick: () -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onCreateSubcategoryClick: () -> Unit,
    onEditSubcategoryClick: (Subcategory) -> Unit,
    onArchiveSubcategoryClick: (Subcategory) -> Unit,
    onRestoreSubcategoryClick: (Subcategory) -> Unit,
    onDismissDialog: () -> Unit,
    onSaveSubcategory: (String?, String, String, String) -> Unit,
    onNameChanged: () -> Unit,
    onCancelArchive: () -> Unit,
    onConfirmArchive: () -> Unit,
    onSnackbarDismissed: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    val snackbarMessage = uiState.snackbarMessage
    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(
                message = snackbarMessage,
                duration = SnackbarDuration.Short
            )
            onSnackbarDismissed()
        }
    }

    val category = uiState.category

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = category?.name ?: "Subcategories") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            if (category != null) {
                FloatingActionButton(
                    onClick = onCreateSubcategoryClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Subcategory")
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Show archived subcategories",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = uiState.showArchived,
                    onCheckedChange = onToggleShowArchived
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    uiState.subcategories.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No subcategories yet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Add subcategories to break down expenses in this category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uiState.subcategories,
                                key = { it.id }
                            ) { subcategory ->
                                SubcategoryItemCard(
                                    subcategory = subcategory,
                                    onEditClick = { onEditSubcategoryClick(subcategory) },
                                    onArchiveClick = { onArchiveSubcategoryClick(subcategory) },
                                    onRestoreClick = { onRestoreSubcategoryClick(subcategory) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isFormOpen) {
        CategoryFormDialog(
            title = if (uiState.subcategoryToEdit == null) "Create Subcategory" else "Edit Subcategory",
            initialName = uiState.subcategoryToEdit?.name,
            initialIconIdentifier = uiState.subcategoryToEdit?.iconIdentifier,
            initialIconColor = uiState.subcategoryToEdit?.iconColor,
            nameValidationError = uiState.nameValidationError,
            onDismiss = onDismissDialog,
            onSave = { name, iconIdentifier, iconColor ->
                onSaveSubcategory(uiState.subcategoryToEdit?.id, name, iconIdentifier, iconColor)
            },
            onNameChanged = onNameChanged
        )
    }

    if (uiState.subcategoryToArchive != null) {
        AlertDialog(
            onDismissRequest = onCancelArchive,
            title = { Text("Archive Subcategory") },
            text = {
                Text("Are you sure you want to archive '${uiState.subcategoryToArchive.name}'? Existing expenses keep this subcategory, but it will not be offered for new expenses.")
            },
            confirmButton = {
                Button(
                    onClick = onConfirmArchive,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelArchive) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SubcategoryItemCard(
    subcategory: Subcategory,
    onEditClick: () -> Unit,
    onArchiveClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconVector = IconRegistry.getIcon(subcategory.iconIdentifier)
    val color = ColorPalette.parseColor(subcategory.iconColor)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (subcategory.isArchived)
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            else
                MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = subcategory.name,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = subcategory.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subcategory.isArchived) {
                        Text(
                            text = "Archived",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (subcategory.isArchived) {
                    IconButton(onClick = onRestoreClick) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restore ${subcategory.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit ${subcategory.name}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onArchiveClick) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Archive ${subcategory.name}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
