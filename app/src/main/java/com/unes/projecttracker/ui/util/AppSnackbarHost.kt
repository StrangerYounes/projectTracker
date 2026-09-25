package com.unes.projecttracker.ui.util

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        val dismissState = rememberSwipeToDismissBoxState()

        if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            LaunchedEffect(dismissState.currentValue) {
                data.dismiss()
            }
        }

        SwipeToDismissBox(
            state = dismissState,
            backgroundContent = {}
        ) {
            Snackbar(snackbarData = data)
        }
    }
}
