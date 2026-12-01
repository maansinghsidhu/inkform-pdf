package io.appfactory.inkform.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.platform.AccountState
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.DistributionInfo
import io.appfactory.inkform.ui.SettingsPreferenceAction
import io.appfactory.inkform.ui.SettingsUiState
import io.appfactory.inkform.ui.components.InkColorSwatchButton
import io.appfactory.inkform.ui.theme.TabularSpecTextStyle
import io.appfactory.inkform.ui.theme.highContrastBrassInk

@Composable
fun SettingsScreen(
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    onToggleProPreview: (Boolean) -> Unit,
    onOpenProSheet: () -> Unit,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onExportBackup: () -> Unit,
    onDismissBackupPreview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Desk Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Channel: ${DistributionInfo.CHANNEL}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            TierSwitchCard(
                settingsState = settingsState,
                onToggleProPreview = onToggleProPreview,
                onOpenProSheet = onOpenProSheet,
            )
        }
        item {
            AccountAndBackupCard(
                settingsState = settingsState,
                onSignIn = onSignIn,
                onSignOut = onSignOut,
                onExportBackup = onExportBackup,
            )
        }
        item {
            AppearanceAndInkCard(
                settingsState = settingsState,
                onPreferenceAction = onPreferenceAction,
            )
        }
        item {
            SecurityAndEngineCard(
                settingsState = settingsState,
                ocrEngineDisplayName = ocrEngineDisplayName,
                onPreferenceAction = onPreferenceAction,
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    settingsState.backupJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissBackupPreview,
            title = { Text("Backup Snapshot Exported", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = json.take(650) + if (json.length > 650) "\n…" else "",
                    style = MaterialTheme.typography.labelSmall,
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissBackupPreview) { Text("Done") }
            },
        )
    }
}

@Composable
private fun TierSwitchCard(
    settingsState: SettingsUiState,
    onToggleProPreview: (Boolean) -> Unit,
    onOpenProSheet: () -> Unit,
) {
    val isPro = settingsState.tier == AppTier.PRO
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Free \u2194 Pro Preview",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text = "Active: ${settingsState.tier.name} (${settingsState.entitlementSource.name})",
                        style = TabularSpecTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    )
                }
                Switch(
                    checked = isPro,
                    onCheckedChange = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleProPreview(it)
                    },
                )
            }
            OutlinedButton(onClick = onOpenProSheet, modifier = Modifier.fillMaxWidth()) {
                Text("Inspect Pro Vision Features")
            }
        }
    }
}

@Composable
private fun AccountAndBackupCard(
    settingsState: SettingsUiState,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onExportBackup: () -> Unit,
) {
    val activity = LocalContext.current as? Activity
    val caps = settingsState.authCapabilities
    val account = settingsState.accountState

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text =
                        if (caps.supportsGoogleSignIn) {
                            "Optional Google Sign-In & Sync"
                        } else {
                            "Optional Local Profile & Backup"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = caps.modeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = highContrastBrassInk(),
                    )
                }
            }
            Text(
                text = caps.modeDescription,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (account) {
                is AccountState.SignedOut -> {
                    Button(onClick = { onSignIn(activity) }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (caps.supportsGoogleSignIn) {
                                "Sign in with Google (Optional)"
                            } else {
                                "Activate Local Desk Profile"
                            },
                        )
                    }
                }
                is AccountState.SigningIn -> {
                    OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                        Text("Connecting…")
                    }
                }
                is AccountState.SignedIn -> {
                    SignedInAccountPanel(
                        account = account,
                        onSignOut = onSignOut,
                        onExportBackup = onExportBackup,
                    )
                }
            }

            if (account !is AccountState.SignedIn) {
                OutlinedButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) {
                    Text("Export Local JSON Backup")
                }
            }
        }
    }
}

@Composable
private fun SignedInAccountPanel(
    account: AccountState.SignedIn,
    onSignOut: () -> Unit,
    onExportBackup: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(account.displayName, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "${account.email} • ${account.provider}",
                style = MaterialTheme.typography.bodySmall,
            )
            account.lastBackupSummary?.let { summary ->
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(1f)) {
            Text("Sign Out")
        }
        Button(onClick = onExportBackup, modifier = Modifier.weight(1.3f)) {
            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Backup Now")
        }
    }
}

@Composable
private fun AppearanceAndInkCard(
    settingsState: SettingsUiState,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Appearance & Fountain Ink", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settingsState.themeMode == mode,
                        onClick = { onPreferenceAction(SettingsPreferenceAction.SetThemeMode(mode)) },
                        label = { Text(mode.displayLabel) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Material You Dynamic Palette", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Use Android 12+ wallpaper chrome instead of Warm Vellum",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settingsState.settings.useDynamicColor,
                    onCheckedChange = {
                        onPreferenceAction(SettingsPreferenceAction.SetDynamicColor(it))
                    },
                )
            }
            Text("Default Fountain Ink", style = MaterialTheme.typography.labelLarge)
            DefaultInkSelectorRow(
                selectedHex = settingsState.settings.defaultInkColorHex,
                onSelect = { onPreferenceAction(SettingsPreferenceAction.SetDefaultInkColor(it)) },
            )
            Text("Date Stamp Format", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateFormatPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settingsState.dateFormatPreset == preset,
                        onClick = { onPreferenceAction(SettingsPreferenceAction.SetDateFormat(preset)) },
                        label = { Text(preset.sampleLabel) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultInkSelectorRow(
    selectedHex: Long,
    onSelect: (Long) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(
            InkColorPreset.PRUSSIAN_BLUE,
            InkColorPreset.ARCHIVAL_BLACK,
            InkColorPreset.CRIMSON_SEAL,
        ).forEach { preset ->
            InkColorSwatchButton(
                preset = preset,
                selected = selectedHex == preset.argbHex,
                onSelect = onSelect,
                circleSize = 34.dp,
            )
        }
    }
}

@Composable
private fun SecurityAndEngineCard(
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Security & On-Device Vision", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Biometric Signature Vault Lock (Pro)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Require biometric or device credential before opening saved seals",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    modifier = Modifier.testTag("biometric_vault_lock_switch"),
                    checked = settingsState.settings.biometricVaultLockEnabled,
                    onCheckedChange = {
                        onPreferenceAction(SettingsPreferenceAction.SetBiometricVaultLock(it))
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SHA-256 Audit Seal on Export", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Embed tamper-evident SHA-256 footer on flattened PDFs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settingsState.settings.embedAuditChecksumOnExport,
                    onCheckedChange = {
                        onPreferenceAction(SettingsPreferenceAction.SetAuditChecksum(it))
                    },
                )
            }
            Text(
                text = "Active OCR / Vision Engine: $ocrEngineDisplayName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
