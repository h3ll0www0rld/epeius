package com.epeius.app.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.epeius.app.ui.EpeiusViewModel

@Composable
fun ErrorSnackbarEffect(
    viewModel: EpeiusViewModel,
    snackbarHostState: SnackbarHostState
) {
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    LaunchedEffect(errorMsg) {
        val msg = errorMsg ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(msg)
        } finally {
            viewModel.clearError(msg)
        }
    }
}
