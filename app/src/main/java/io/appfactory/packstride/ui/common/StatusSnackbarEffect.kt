package io.appfactory.packstride.ui.common

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * Displays transient [statusMessage] values without letting a cancelled prior snackbar clear a newer message,
 * while guaranteeing cleanup when leaving the screen.
 */
@Composable
fun StatusSnackbarEffect(
    statusMessage: UiText?,
    snackbarHostState: SnackbarHostState,
    onClearStatus: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnClear by rememberUpdatedState(onClearStatus)
    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(msg.asString(context))
        currentOnClear()
    }
    DisposableEffect(Unit) {
        onDispose { currentOnClear() }
    }
}
