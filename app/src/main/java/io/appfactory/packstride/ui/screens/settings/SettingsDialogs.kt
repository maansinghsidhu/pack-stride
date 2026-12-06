package io.appfactory.packstride.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.R
import io.appfactory.packstride.platform.AppLocaleManager
import io.appfactory.packstride.platform.AuthProviderType
import io.appfactory.packstride.platform.DistributionInfo

@Composable
fun SettingsDialogsHost(
    state: SettingsUiState,
    showRestoreDialog: Boolean,
    showLogoutDialog: Boolean,
    deleteConfirmStep: Int,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    legalDoc: LegalDocType?,
    onDismissRestore: () -> Unit,
    onPickBackupFile: () -> Unit,
    onRestoreDraftChange: (String) -> Unit,
    onRestoreBackupText: (String) -> Unit,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onAdvanceDeleteStep: (Int) -> Unit,
    onConfirmFinalDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onDismissLanguage: () -> Unit,
    onDismissLegal: () -> Unit,
    onReauthGoogle: () -> Unit,
    onReauthPassword: (String) -> Unit,
    onDismissReauth: () -> Unit,
) {
    if (showRestoreDialog) {
        RestoreBackupDialog(
            jsonInput = state.restoreJsonDraft,
            onJsonInputChange = onRestoreDraftChange,
            onDismiss = onDismissRestore,
            onPickFile = onPickBackupFile,
            onRestoreText = onRestoreBackupText,
        )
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
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
    legalDoc?.let { LegalDocumentDialog(docType = it, onDismiss = onDismissLegal) }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    val tagSuffix = tag.ifEmpty { "system" }
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lang_option_$tagSuffix")
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_cancel_language"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_logout")) {
                Text(stringResource(R.string.settings_btn_log_out))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun DeleteAccountWarningDialog(onDismiss: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val deleteAccountUrl = stringResource(R.string.url_delete_account)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_account_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.dialog_delete_account_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!DistributionInfo.IS_FOSS) {
                    TextButton(
                        onClick = { openExternalUrl(context, deleteAccountUrl) },
                        modifier = Modifier.testTag("btn_delete_dialog_portal"),
                    ) {
                        Text(stringResource(R.string.legal_btn_delete_portal))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_delete_step1_continue"),
            ) { Text(stringResource(R.string.action_continue)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_keep_account)) } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ClearCacheConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = {
            Text(
                stringResource(R.string.dialog_clear_cache_body),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("btn_confirm_clear_cache")) {
                Text(stringResource(R.string.action_clear_cache))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_clear_cache")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ConfirmFinalDeleteDialog(onDismiss: () -> Unit, onConfirmDelete: () -> Unit) {
    var confirmText by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_confirm_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.dialog_confirm_delete_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text(stringResource(R.string.label_type_delete)) },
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
            ) { Text(stringResource(R.string.action_delete_permanently)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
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
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val accountLabel = prompt.email.ifBlank { stringResource(R.string.dialog_reauth_your_account) }
                Text(
                    stringResource(R.string.dialog_reauth_body, accountLabel),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (prompt.providerType != AuthProviderType.GOOGLE) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.label_current_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (prompt.providerType == AuthProviderType.GOOGLE) {
                Button(onClick = onVerifyGoogle, enabled = !isBusy) {
                    Text(stringResource(R.string.action_verify_google))
                }
            } else {
                Button(onClick = { onVerifyPassword(password) }, enabled = !isBusy && password.isNotBlank()) {
                    Text(stringResource(R.string.action_verify_delete))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun RestoreBackupDialog(
    jsonInput: String,
    onJsonInputChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onRestoreText: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_restore_json_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPickFile,
                    modifier = Modifier.fillMaxWidth().testTag("btn_pick_json_file"),
                ) {
                    Text(stringResource(R.string.btn_pick_json_file))
                }
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = onJsonInputChange,
                    label = { Text(stringResource(R.string.label_paste_json)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("input_restore_json"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onRestoreText(jsonInput) },
                enabled = jsonInput.isNotBlank(),
                modifier = Modifier.testTag("btn_confirm_restore_json"),
            ) {
                Text(stringResource(R.string.action_restore))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_restore_json")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
