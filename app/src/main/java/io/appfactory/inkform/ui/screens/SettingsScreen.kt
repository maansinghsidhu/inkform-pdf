package io.appfactory.inkform.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.BuildConfig
import io.appfactory.inkform.data.prefs.DateFormatPreset
import io.appfactory.inkform.data.prefs.ThemeMode
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.platform.AccountState
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.platform.DistributionInfo
import io.appfactory.inkform.ui.SettingsLegalDocument
import io.appfactory.inkform.ui.SettingsPreferenceAction
import io.appfactory.inkform.ui.SettingsUiState
import io.appfactory.inkform.ui.components.InkColorSwatchButton
import io.appfactory.inkform.ui.theme.TabularSpecTextStyle
import io.appfactory.inkform.ui.theme.highContrastBrassInk
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    settingsState: SettingsUiState,
    ocrEngineDisplayName: String,
    onOpenAuthScreen: () -> Unit,
    onOpenSubscriptionScreen: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
    onPreferenceAction: (SettingsPreferenceAction) -> Unit,
    onRequestLogout: () -> Unit,
    onStartDeleteAccount: () -> Unit,
    onExportBackup: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (SettingsLegalDocument) -> Unit,
    onReportStatus: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Private, offline-first PDF desk preferences",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            AccountAndSyncSection(
                settingsState = settingsState,
                onOpenAuthScreen = onOpenAuthScreen,
                onRequestLogout = onRequestLogout,
                onStartDeleteAccount = onStartDeleteAccount,
                onExportBackup = onExportBackup,
            )
        }
        item {
            SubscriptionSummaryCard(
                tier = settingsState.tier,
                onOpenSubscription = onOpenSubscriptionScreen,
            )
        }
        item {
            AppPreferencesCard(
                settingsState = settingsState,
                onPreferenceAction = onPreferenceAction,
            )
        }
        item {
            SecurityAndExportCard(
                settingsState = settingsState,
                ocrEngineDisplayName = ocrEngineDisplayName,
                onPreferenceAction = onPreferenceAction,
            )
        }
        item {
            DataAndPrivacyCard(
                supportsCloudBackup = settingsState.authCapabilities.supportsCloudAuth,
                onExportBackup = onExportBackup,
                onRequestClearCache = onRequestClearCache,
                onOpenLegal = onOpenLegal,
            )
        }
        item {
            AboutAndGrowthCard(
                onRateApp = { launchPlayListing(context, onReportStatus) },
                onShareApp = { shareInkFormApp(context, onReportStatus) },
                onSendFeedback = { sendFeedbackEmail(context, onReportStatus) },
                onOpenLicenses = { onOpenLegal(SettingsLegalDocument.OPEN_SOURCE_LICENSES) },
            )
        }
        item {
            DeveloperPreviewSection(
                tier = settingsState.tier,
                onToggleProPreview = onToggleProPreview,
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AccountAndSyncSection(
    settingsState: SettingsUiState,
    onOpenAuthScreen: () -> Unit,
    onRequestLogout: () -> Unit,
    onStartDeleteAccount: () -> Unit,
    onExportBackup: () -> Unit,
) {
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
                        text = if (caps.supportsCloudAuth) "Account & Cloud Sync" else "Offline Device Vault",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = caps.modeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = highContrastBrassInk(),
                    )
                }
            }

            if (!caps.supportsCloudAuth) {
                Text(
                    text = caps.modeDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onExportBackup,
                    enabled = !settingsState.isSyncingBackup,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Device Backup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                CloudAccountCardContent(
                    account = account,
                    description = caps.modeDescription,
                    isSyncing = settingsState.isSyncingBackup,
                    onOpenAuthScreen = onOpenAuthScreen,
                    onExportBackup = onExportBackup,
                    onRequestLogout = onRequestLogout,
                    onStartDeleteAccount = onStartDeleteAccount,
                )
            }
        }
    }
}

@Composable
private fun CloudAccountCardContent(
    account: AccountState,
    description: String,
    isSyncing: Boolean,
    onOpenAuthScreen: () -> Unit,
    onExportBackup: () -> Unit,
    onRequestLogout: () -> Unit,
    onStartDeleteAccount: () -> Unit,
) {
    when (account) {
        AccountState.SignedOut -> {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenAuthScreen,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_open_auth_btn"),
            ) {
                Text("Sign In / Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        AccountState.SigningIn -> {
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Connecting…")
            }
        }
        is AccountState.SignedIn -> {
            SignedInAccountPanel(
                account = account,
                isSyncing = isSyncing,
                onExportBackup = onExportBackup,
                onRequestLogout = onRequestLogout,
                onStartDeleteAccount = onStartDeleteAccount,
            )
        }
    }
}

@Composable
private fun SignedInAccountPanel(
    account: AccountState.SignedIn,
    isSyncing: Boolean,
    onExportBackup: () -> Unit,
    onRequestLogout: () -> Unit,
    onStartDeleteAccount: () -> Unit,
) {
    SignedInProfileBanner(account = account)
    SignedInActionRow(
        isSyncing = isSyncing,
        onRequestLogout = onRequestLogout,
        onExportBackup = onExportBackup,
    )
    TextButton(
        onClick = onStartDeleteAccount,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_delete_account_btn"),
    ) {
        Icon(
            imageVector = Icons.Outlined.DeleteForever,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Delete Account",
            color = MaterialTheme.colorScheme.error,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SignedInProfileBanner(account: AccountState.SignedIn) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "IN" }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = account.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${account.email} • ${account.provider}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val syncTimeLabel =
                    account.lastBackupAtMs?.let { ts ->
                        val fmt =
                            Instant
                                .ofEpochMilli(ts)
                                .atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))
                        "Synced $fmt"
                    } ?: "Ready to sync"
                Text(
                    text = account.lastBackupSummary?.let { "$syncTimeLabel • $it" } ?: syncTimeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SignedInActionRow(
    isSyncing: Boolean,
    onRequestLogout: () -> Unit,
    onExportBackup: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onRequestLogout,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_logout_btn"),
        ) {
            Text("Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onExportBackup,
            enabled = !isSyncing,
            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("settings_sync_now_btn"),
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isSyncing) "Syncing…" else "Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SubscriptionSummaryCard(
    tier: AppTier,
    onOpenSubscription: () -> Unit,
) {
    val isPro = tier == AppTier.PRO
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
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
                    tint = highContrastBrassInk(),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPro) "InkForm Pro Vision" else "InkForm Free Plan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text =
                        if (isPro) {
                            "Auto-Field Vision, Batch Packets & Biometric Vault unlocked"
                        } else {
                            "Upgrade for AI field detection, unlimited profiles & audit seals"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_open_subscription_btn"),
            ) {
                Text(
                    text = if (isPro) "Manage Plan" else "View Plans & Compare Features",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AppPreferencesCard(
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
            Text("App Preferences", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settingsState.themeMode == mode,
                        onClick = { onPreferenceAction(SettingsPreferenceAction.SetThemeMode(mode)) },
                        label = { Text(mode.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
            PreferenceSwitchRow(
                title = "Material You Dynamic Palette",
                subtitle = "Match system wallpaper palette on Android 12+",
                checked = settingsState.settings.useDynamicColor,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetDynamicColor(it)) },
            )
            PreferenceSwitchRow(
                title = "Tactile Haptics",
                subtitle = "Subtle haptic clicks when snapping stamps and marks",
                checked = settingsState.settings.hapticsEnabled,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetHapticsEnabled(it)) },
            )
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
                        label = { Text(preset.sampleLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityAndExportCard(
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
            Text("Security & Export", style = MaterialTheme.typography.titleMedium)
            PreferenceSwitchRow(
                title = "Biometric Signature Vault Lock",
                subtitle = "Require fingerprint or device lock before opening saved seals",
                checked = settingsState.settings.biometricVaultLockEnabled,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetBiometricVaultLock(it)) },
                switchModifier = Modifier.testTag("biometric_vault_lock_switch"),
            )
            PreferenceSwitchRow(
                title = "SHA-256 Audit Seal on Export",
                subtitle = "Embed tamper-evident SHA-256 footer on flattened PDFs (Pro)",
                checked = settingsState.settings.embedAuditChecksumOnExport,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetAuditChecksum(it)) },
            )
            Text(
                text = "Active On-Device Vision: $ocrEngineDisplayName",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DataAndPrivacyCard(
    supportsCloudBackup: Boolean,
    onExportBackup: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegal: (SettingsLegalDocument) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = "Data & Privacy",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRowItem(
                icon = Icons.Outlined.CloudUpload,
                title = if (supportsCloudBackup) "Export Backup Snapshot" else "Export Device Backup",
                subtitle = "Save portable backup of profiles, signatures & desk metadata",
                onClick = onExportBackup,
            )
            SettingsRowItem(
                icon = Icons.Outlined.DeleteSweep,
                title = "Clear Temporary Cache",
                subtitle = "Delete temporary scan previews without removing saved forms",
                onClick = onRequestClearCache,
                modifier = Modifier.testTag("settings_clear_cache_row"),
            )
            SettingsRowItem(
                icon = Icons.Outlined.PrivacyTip,
                title = "Privacy Policy",
                subtitle = "On-device storage, AES-256 vault & optional sync rules",
                onClick = { onOpenLegal(SettingsLegalDocument.PRIVACY_POLICY) },
                modifier = Modifier.testTag("settings_privacy_row"),
            )
            SettingsRowItem(
                icon = Icons.Outlined.Gavel,
                title = "Terms of Service",
                subtitle = "Usage guidelines and ownership guarantees",
                onClick = { onOpenLegal(SettingsLegalDocument.TERMS_OF_SERVICE) },
                modifier = Modifier.testTag("settings_terms_row"),
            )
        }
    }
}

@Composable
private fun AboutAndGrowthCard(
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text(
                text = "About & Growth",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRowItem(
                icon = Icons.Outlined.StarOutline,
                title = "Rate InkForm",
                subtitle = "Support independent offline-first software",
                onClick = onRateApp,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Share,
                title = "Share InkForm",
                subtitle = "Recommend to colleagues or family",
                onClick = onShareApp,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Feedback,
                title = "Send Feedback",
                subtitle = "Report a form layout issue or request a feature",
                onClick = onSendFeedback,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Info,
                title = "Version ${BuildConfig.VERSION_NAME} • Open-Source Licenses",
                subtitle = "View third-party attributions and licenses",
                onClick = onOpenLicenses,
            )
        }
    }
}

@Composable
private fun DeveloperPreviewSection(
    tier: AppTier,
    onToggleProPreview: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val isPro = tier == AppTier.PRO

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("developer_preview_toggle"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Developer & Preview Options", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "QA tier switcher & build diagnostics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PreferenceSwitchRow(
                        title = "Preview Pro Tier",
                        subtitle = "Switch between Free and Pro capabilities for verification",
                        checked = isPro,
                        onCheckedChange = onToggleProPreview,
                        switchModifier = Modifier.testTag("pro_preview_switch"),
                    )
                    Text(
                        text = "Current Plan Mode: ${if (isPro) "Pro Vision" else "Standard Free"}",
                        style = TabularSpecTextStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckedChange(it)
                },
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = switchModifier,
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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

private fun launchPlayListing(
    context: Context,
    onReportStatus: (String) -> Unit,
) {
    val targetUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/inkform-pdf"
        } else {
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
    }.onFailure {
        onReportStatus("Thank you for supporting InkForm PDF!")
    }
}

private fun shareInkFormApp(
    context: Context,
    onReportStatus: (String) -> Unit,
) {
    val shareUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/inkform-pdf"
        } else {
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        }
    runCatching {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Try InkForm PDF — fill, sign, and scan paperwork 100% offline with zero watermarks: $shareUrl",
                )
            }
        context.startActivity(Intent.createChooser(intent, "Share InkForm PDF"))
    }.onFailure {
        onReportStatus("No share target found on this device.")
    }
}

private fun sendFeedbackEmail(
    context: Context,
    onReportStatus: (String) -> Unit,
) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:maanindersinghsidhu@gmail.com")
                putExtra(Intent.EXTRA_SUBJECT, "InkForm PDF Feedback (v${BuildConfig.VERSION_NAME})")
            }
        context.startActivity(intent)
    }.onFailure {
        onReportStatus("Send feedback anytime to maanindersinghsidhu@gmail.com")
    }
}
