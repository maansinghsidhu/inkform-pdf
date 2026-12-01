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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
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

@Composable
private fun LogoutConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Out of Cloud Sync?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text = "Your PDFs, signatures, and encrypted identity profiles stay safely on this device. " +
                    "Cloud backup sync will pause until you sign in again.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_logout_btn")) {
                Text("Log Out")
            }
        },
    )
}

@Composable
private fun ClearCacheConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Temporary Cache?", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text = "Removes temporary camera scan previews from cache. Saved forms, signatures, " +
                    "and encrypted profiles are never touched.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(onClick = onConfirm, modifier = Modifier.testTag("confirm_clear_cache_btn")) {
                Text("Clear Cache")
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
            AlertDialog(
                onDismissRequest = { if (!busy) onDismiss() },
                title = { Text("Delete Cloud Account?", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Text(
                        text = "This permanently deletes your InkForm cloud account and removes all synced " +
                            "cloud backups. Your local files on this phone will stay untouched.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                dismissButton = { TextButton(onClick = onDismiss) { Text("Keep Account") } },
                confirmButton = {
                    Button(
                        onClick = onAdvance,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_account_step1_btn"),
                    ) {
                        Text("Continue")
                    }
                },
            )
        DeleteAccountStage.ConfirmFinal ->
            AlertDialog(
                onDismissRequest = { if (!busy) onDismiss() },
                title = { Text("Confirm Permanent Deletion", style = MaterialTheme.typography.headlineSmall) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Are you sure? Cloud backup snapshots cannot be recovered once deleted.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        DeleteErrorBanner(errorMessage)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
                },
                confirmButton = {
                    Button(
                        onClick = { onExecute(activity, null) },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_account_confirm_btn"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                        } else {
                            Text("Delete Account Forever")
                        }
                    }
                },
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
        title = { Text("Verify Identity to Delete", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(text = stage.message, style = MaterialTheme.typography.bodyMedium)
                if (stage.provider == ReauthProvider.PASSWORD) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation =
                        if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector =
                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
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
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        },
        confirmButton = {
            val isPassword = stage.provider == ReauthProvider.PASSWORD
            Button(
                onClick = { if (isPassword) onVerifyPassword(password) else onVerifyGoogle() },
                enabled = !busy && (!isPassword || password.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("reauth_delete_confirm_btn"),
            ) {
                Text(if (isPassword) "Verify & Delete" else "Verify with Google")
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
        title = { Text("Backup Complete", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(info.summary, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Destination: ${info.destinationLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Completed: $formattedTime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
private fun LegalDocumentDialog(
    doc: SettingsLegalDocument,
    onDismiss: () -> Unit,
) {
    val body =
        when (doc) {
            SettingsLegalDocument.PRIVACY_POLICY ->
                """
                InkForm PDF Privacy Policy

                1. On-Device First
                Filling, signing, OCR scanning, and PDF export run locally on your device.
                No internet connection or account is required.

                2. Local Encryption
                Identity profiles are encrypted on-device using AES-256-GCM backed by Android Keystore.
                Saved signatures and PDFs remain in private app storage.

                3. Optional Cloud Sync (Google Play Edition)
                If you choose to sign in with Google or Email, encrypted profile backups and desk
                preferences are stored privately under your account in InkForm's isolated database.
                You can export, log out, or permanently delete your cloud account and data anytime.

                4. Zero Ads or Behavioral Tracking
                InkForm contains zero advertising SDKs and never sells or shares your documents.
                """.trimIndent()
            SettingsLegalDocument.TERMS_OF_SERVICE ->
                """
                InkForm PDF Terms of Service

                1. Personal & Professional Use
                InkForm helps you prepare, fill, and sign PDF documents and scanned forms on your device.
                You retain 100% ownership of all documents and signatures you create.

                2. Verification Responsibility
                Please verify exported PDFs before legal, financial, or official submission.
                SHA-256 export footers confirm file integrity after export and do not constitute
                notarization unless accepted by the receiving party.

                3. Subscriptions & Open Source
                Core PDF fill and sign tools are free. Optional Pro Vision capabilities may be unlocked
                via supported Google Play plans or previewed locally prior to Play launch.
                """.trimIndent()
            SettingsLegalDocument.OPEN_SOURCE_LICENSES ->
                """
                Open-Source Attributions

                • InkForm PDF — Apache License 2.0
                • Jetpack Compose, Material 3, Room, DataStore, CameraX & Glance — Apache License 2.0
                • Tesseract 5 (`tesseract4android`) & `tessdata_fast` (FOSS flavor) — Apache License 2.0
                • Typography: Newsreader, Plus Jakarta Sans & JetBrains Mono — SIL Open Font License 1.1
                """.trimIndent()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(doc.title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
