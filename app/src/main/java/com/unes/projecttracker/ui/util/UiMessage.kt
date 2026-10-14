package com.unes.projecttracker.ui.util

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * A one-off message for the snackbar. [id] makes two identical texts distinct events.
 * [actionLabel] (e.g. "Undo") is reported back through [ShowMessages]'s onAction.
 */
data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val id: Long = System.nanoTime()
)

@Composable
fun ShowMessages(
    message: UiMessage?,
    hostState: SnackbarHostState,
    onShown: () -> Unit,
    onAction: () -> Unit = {}
) {
    val currentOnShown by rememberUpdatedState(onShown)
    val currentOnAction by rememberUpdatedState(onAction)
    LaunchedEffect(message?.id) {
        val msg = message ?: return@LaunchedEffect
        // Let the next message replace the current one immediately.
        hostState.currentSnackbarData?.dismiss()
        val result = hostState.showSnackbar(
            message = msg.text,
            actionLabel = msg.actionLabel,
            withDismissAction = msg.actionLabel == null && msg.text.length > 60,
            duration = if (msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) currentOnAction()
        currentOnShown()
    }
}
