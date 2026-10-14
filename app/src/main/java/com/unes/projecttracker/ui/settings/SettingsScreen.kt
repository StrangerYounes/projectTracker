package com.unes.projecttracker.ui.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unes.projecttracker.BuildConfig
import com.unes.projecttracker.data.preferences.ThemeMode
import com.unes.projecttracker.data.repository.ExportNames
import com.unes.projecttracker.ui.components.AppSnackbarHost
import com.unes.projecttracker.ui.components.ConfirmDialog
import com.unes.projecttracker.ui.util.DateUtils
import com.unes.projecttracker.ui.util.ShowMessages

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenCategories: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val today = DateUtils.formatIso(DateUtils.todayEpochDay())

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::backupAll)
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::exportCsv)
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::requestRestore)
    }

    ShowMessages(state.message, snackbarHostState, viewModel::onMessageShown)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            if (state.isWorking) LinearProgressIndicator(Modifier.fillMaxWidth())

            GroupTitle("Appearance")
            Group {
                Column(Modifier.padding(16.dp)) {
                    Text("Theme", style = MaterialTheme.typography.bodyLarge)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        val modes = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
                        modes.forEachIndexed { i, (mode, label) ->
                            SegmentedButton(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, modes.size)
                            ) { Text(label) }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(
                        icon = Icons.Default.Palette,
                        title = "Use wallpaper colors",
                        subtitle = "Match the app to your phone's color theme",
                        trailing = { Switch(checked = settings.dynamicColor, onCheckedChange = viewModel::setDynamicColor) },
                        onClick = { viewModel.setDynamicColor(!settings.dynamicColor) }
                    )
                }
            }

            GroupTitle("Data")
            Group {
                Row(
                    icon = Icons.Default.Save,
                    title = "Back up everything",
                    subtitle = settings.lastBackupAt?.let { "Last backup: ${DateUtils.formatDate(DateUtils.todayEpochDay(it))}" }
                        ?: "Save all projects, expenses and categories to a file",
                    onClick = { backupLauncher.launch(ExportNames.backupAll(today)) }
                )
                Row(
                    icon = Icons.Default.Restore,
                    title = "Restore from backup",
                    subtitle = "Merges a backup file into your data. Nothing is deleted.",
                    onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) }
                )
                Row(
                    icon = Icons.Default.TableChart,
                    title = "Export to spreadsheet",
                    subtitle = "All expenses as a CSV file for Excel or Sheets",
                    onClick = { csvLauncher.launch(ExportNames.csvAll(today)) }
                )
                Row(
                    icon = Icons.Default.Category,
                    title = "Categories",
                    subtitle = "Add, edit, merge or archive categories",
                    onClick = onOpenCategories
                )
            }

            GroupTitle("About")
            Group {
                Row(
                    icon = Icons.Default.CloudOff,
                    title = "Your data stays on this device",
                    subtitle = "No account, no tracking, works offline. Back up regularly.",
                    onClick = null
                )
                Row(
                    icon = Icons.Outlined.Info,
                    title = "Project Tracker",
                    subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = null
                )
            }
        }
    }

    if (state.confirmRestoreUri != null) {
        ConfirmDialog(
            title = "Restore this backup?",
            message = "Projects and expenses from the file are added to what's already here. Items that already exist are only updated if the backup copy is newer. Nothing is deleted.",
            confirmLabel = "Restore",
            icon = Icons.Default.Restore,
            onConfirm = viewModel::confirmRestore,
            onDismiss = viewModel::cancelRestore
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp)
    )
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun Row(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null
) {
    val content: @Composable () -> Unit = {
        ListItem(
            leadingContent = { Icon(icon, contentDescription = null) },
            headlineContent = { Text(title) },
            supportingContent = subtitle?.let { { Text(it) } },
            trailingContent = trailing,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
    if (onClick != null) Surface(onClick = onClick, color = Color.Transparent) { content() } else content()
}
