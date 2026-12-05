package io.appfactory.inkform.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.R
import io.appfactory.inkform.platform.ReauthProvider
import io.appfactory.inkform.ui.BackupExportDialogInfo
import io.appfactory.inkform.ui.DeleteAccountStage
import io.appfactory.inkform.ui.SettingsLegalDocument
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun SettingsActionDialogs(
    showLogoutConfirm: Boolean,
    showClearCacheConfirm: Boolean,
    deleteAccountStage: DeleteAccountStage,
    deleteAccountBusy: Boolean,
    deleteAccountError: String?,
    backupSummary: BackupExportDialogInfo?,
    legalDocument: SettingsLegalDocument?,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
    onAdvanceDelete: () -> Unit,
    onExecuteDelete: (Activity?, String?) -> Unit,
    onDismissDelete: () -> Unit,
    onDismissBackupSummary: () -> Unit,
    onDismissLegal: () -> Unit,
) {
    if (showLogoutConfirm) {
        LogoutConfirmDialog(onDismiss = onDismissLogout, onConfirm = onConfirmLogout)
    }
    if (showClearCacheConfirm) {
        ClearCacheConfirmDialog(onDismiss = onDismissClearCache, onConfirm = onConfirmClearCache)
    }
    DeleteAccountStageDialogs(
        stage = deleteAccountStage,
        busy = deleteAccountBusy,
        errorMessage = deleteAccountError,
        onAdvance = onAdvanceDelete,
        onExecute = onExecuteDelete,
        onDismiss = onDismissDelete,
    )
    backupSummary?.let { info ->
        BackupSummaryDialog(info = info, onDismiss = onDismissBackupSummary)
    }
    legalDocument?.let { doc ->
        LegalDocumentDialog(doc = doc, onDismiss = onDismissLegal)
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun LogoutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.dialog_logout_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_logout_btn")) {
                Text(stringResource(R.string.settings_btn_log_out))
            }
        },
    )
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun ClearCacheConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.dialog_clear_cache_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_cache_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_clear_cache_btn")) {
                Text(stringResource(R.string.dialog_clear_cache_btn))
            }
        },
    )
}

@Composable
private fun DeleteAccountStageDialogs(
    stage: DeleteAccountStage,
    busy: Boolean,
    errorMessage: String?,
    onAdvance: () -> Unit,
    onExecute: (Activity?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val activity = LocalContext.current as? Activity
    when (stage) {
        DeleteAccountStage.Idle -> Unit
        DeleteAccountStage.ConfirmFirst ->
            DeleteAccountConfirmFirstDialog(
                busy = busy,
                onAdvance = onAdvance,
                onDismiss = onDismiss,
            )
        DeleteAccountStage.ConfirmFinal ->
            DeleteAccountConfirmFinalDialog(
                busy = busy,
                errorMessage = errorMessage,
                onConfirm = { onExecute(activity, null) },
                onDismiss = onDismiss,
            )
        is DeleteAccountStage.ReauthRequired ->
            ReauthForDeleteDialog(
                stage = stage,
                busy = busy,
                errorMessage = errorMessage,
                onDismiss = onDismiss,
                onVerifyPassword = { pwd -> onExecute(activity, pwd) },
                onVerifyGoogle = { onExecute(activity, null) },
            )
    }
}

@Composable
private fun DeleteAccountConfirmFirstDialog(
    busy: Boolean,
    onAdvance: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                stringResource(R.string.dialog_delete_account_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_delete_account_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_delete_account_keep)) }
        },
        confirmButton = {
            Button(
                onClick = onAdvance,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_step1_btn"),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        },
    )
}

@Composable
private fun DeleteAccountConfirmFinalDialog(
    busy: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                stringResource(R.string.dialog_delete_final_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_final_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                DeleteErrorBanner(errorMessage)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_confirm_btn"),
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                } else {
                    Text(stringResource(R.string.dialog_delete_final_btn))
                }
            }
        },
    )
}

@Composable
private fun ReauthForDeleteDialog(
    stage: DeleteAccountStage.ReauthRequired,
    busy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onVerifyPassword: (String) -> Unit,
    onVerifyGoogle: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(stringResource(R.string.dialog_reauth_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = stage.message, style = MaterialTheme.typography.bodyMedium)
                if (stage.provider == ReauthProvider.PASSWORD) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_password_label)) },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation =
                        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector =
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription =
                                    stringResource(
                                        if (showPassword) R.string.cd_hide_password else R.string.cd_show_password,
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("reauth_password_field"),
                    )
                }
                DeleteErrorBanner(errorMessage)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            val isPassword = stage.provider == ReauthProvider.PASSWORD
            Button(
                onClick = { if (isPassword) onVerifyPassword(password) else onVerifyGoogle() },
                enabled = !busy && (!isPassword || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("reauth_delete_confirm_btn"),
            ) {
                Text(
                    stringResource(
                        if (isPassword) R.string.dialog_reauth_btn_password else R.string.dialog_reauth_btn_google,
                    ),
                )
            }
        },
    )
}

@Composable
private fun DeleteErrorBanner(errorMessage: String?) {
    if (errorMessage != null) {
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
        }
    }
}

@Composable
private fun BackupSummaryDialog(
    info: BackupExportDialogInfo,
    onDismiss: () -> Unit,
) {
    val formattedTime =
        Instant
            .ofEpochMilli(info.syncedAtMs)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy • HH:mm"))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.dialog_backup_title), style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(info.summary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = stringResource(R.string.dialog_backup_destination_format, info.destinationLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.dialog_backup_completed_format, formattedTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
        },
    )
}

@Composable
private fun LegalDocumentDialog(
    doc: SettingsLegalDocument,
    onDismiss: () -> Unit,
) {
    val bodyRes =
        when (doc) {
            SettingsLegalDocument.PRIVACY_POLICY -> R.string.legal_privacy_body
            SettingsLegalDocument.TERMS_OF_SERVICE -> R.string.legal_terms_body
            SettingsLegalDocument.OPEN_SOURCE_LICENSES -> R.string.legal_licenses_body
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(doc.titleRes), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(bodyRes), style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}
