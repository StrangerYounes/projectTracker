package com.unes.projecttracker.ui.components

import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier

/** Snackbar host whose snackbars can be swiped away. */
@Composable
fun AppSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        key(data) {
            val state = rememberSwipeToDismissBoxState()
            SwipeToDismissBox(
                state = state,
                backgroundContent = {},
                onDismiss = { data.dismiss() }
            ) {
                Snackbar(snackbarData = data)
            }
        }
    }
}
