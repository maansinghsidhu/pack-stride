package io.appfactory.packstride.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.platform.AuthProviderType

@Composable
fun SettingsDialogsHost(
    state: SettingsUiState,
    showRestoreDialog: Boolean,
    showLogoutDialog: Boolean,
    deleteConfirmStep: Int,
    showClearCacheDialog: Boolean,
    legalDoc: LegalDocType?,
    onDismissRestore: () -> Unit,
    onPickBackupFile: () -> Unit,
    onRestoreBackupText: (String) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onAdvanceDeleteStep: (Int) -> Unit,
    onConfirmFinalDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLegal: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismissReauth: () -> Unit,
) {
    if (showRestoreDialog) {
        RestoreBackupDialog(onDismissRestore, onPickBackupFile, onRestoreBackupText)
    }
    if (showLogoutDialog) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirm = onConfirmLogout)
    }
    if (deleteConfirmStep == 1) {
        DeleteAccountWarningDialog(
            onDismiss = { onAdvanceDeleteStep(0) },
            onContinue = { onAdvanceDeleteStep(2) },
        )
    }
    if (deleteConfirmStep == 2) {
        ConfirmFinalDeleteDialog(onDismiss = { onAdvanceDeleteStep(0) }, onConfirmDelete = onConfirmFinalDelete)
    }
    state.reauthPrompt?.let { prompt ->
        ReauthenticateBeforeDeleteDialog(
            prompt = prompt,
            isBusy = state.isAccountBusy,
            onDismiss = onDismissReauth,
            onVerifyGoogle = onReauthGoogle,
            onVerifyPassword = onReauthPassword,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(onDismiss = onDismissClearCache, onConfirm = onConfirmClearCache)
    }
    legalDoc?.let { LegalDocumentDialog(docType = it, onDismiss = onDismissLegal) }
}

@Composable
private fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out of Cloud Sync?") },
        text = {
            Text(
                "Your trips, gear locker, and preferences stay safely stored on this device. " +
                    "Cloud sync will pause until you sign in again.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_logout")) { Text("Log Out") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DeleteAccountWarningDialog(onDismiss: () -> Unit, onContinue: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                "This permanently deletes your PackStride cloud account and all synced backups. " +
                    "Local data on this device will remain intact.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step1_continue"),
            ) { Text("Continue") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep Account") } },
    )
}

@Composable
private fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Export Cache?") },
        text = {
            Text(
                "Removes temporary exported PNG, PDF, CSV, and JSON share files. Your trips and Gear Locker " +
                    "stay untouched.",
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text("Clear Cache")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ConfirmFinalDeleteDialog(onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    var confirmText by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Permanent Deletion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Type DELETE below to permanently remove your cloud account and synced backups.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text("Type DELETE") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_confirm_delete"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = confirmText.trim().equals("DELETE", ignoreCase = true),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step2_confirm"),
            ) { Text("Delete Permanently") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ReauthenticateBeforeDeleteDialog(
    prompt: ReauthPromptState,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onVerifyGoogle: () -> Unit,
    onVerifyPassword: (String) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Identity to Delete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val accountLabel = prompt.email.ifBlank { "your account" }
                Text(
                    "For your security, verify your sign-in before deleting $accountLabel.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (prompt.providerType != AuthProviderType.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (prompt.providerType == AuthProviderType.GOOGLE) {
                Button(onClick = onVerifyGoogle, enabled = !isBusy) { Text("Verify with Google") }
            } else {
                Button(onClick = { onVerifyPassword(password) }, enabled = !isBusy && password.isNotBlank()) {
                    Text("Verify & Delete")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun RestoreBackupDialog(onDismiss: () -> Unit, onPickFile: () -> Unit, onRestoreText: (String) -> Unit) {
    var jsonInput by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore JSON Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickFile, modifier = Modifier.fillMaxWidth()) {
                    Text("Pick .json Backup File")
                }
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Or paste PackStride JSON") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onRestoreText(jsonInput) }, enabled = jsonInput.isNotBlank()) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
