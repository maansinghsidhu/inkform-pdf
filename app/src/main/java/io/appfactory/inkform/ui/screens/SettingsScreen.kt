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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.BuildConfig
import io.appfactory.inkform.R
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
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.settings_subtitle),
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
            LanguageSectionCard(onOpenLanguagePicker = { showLanguageDialog = true })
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
        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            item {
                DeveloperPreviewSection(
                    tier = settingsState.tier,
                    onToggleProPreview = onToggleProPreview,
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = { showLanguageDialog = false })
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
    val modeTitle = caps.modeTitleRes.takeIf { it != 0 }?.let { stringResource(it) } ?: caps.modeTitle
    val modeDescription =
        caps.modeDescriptionRes.takeIf { it != 0 }?.let { stringResource(it) } ?: caps.modeDescription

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
                        stringResource(
                            if (caps.supportsCloudAuth) {
                                R.string.settings_account_cloud_title
                            } else {
                                R.string.settings_account_offline_title
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = modeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = highContrastBrassInk(),
                    )
                }
            }

            if (!caps.supportsCloudAuth) {
                Text(
                    text = modeDescription,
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
                    Text(
                        stringResource(R.string.settings_btn_export_device_backup),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                CloudAccountCardContent(
                    account = account,
                    description = modeDescription,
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
                Text(
                    stringResource(R.string.settings_btn_sign_in),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AccountState.SigningIn -> {
            OutlinedButton(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.settings_connecting))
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
            text = stringResource(R.string.settings_btn_delete_account),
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
                        stringResource(R.string.settings_synced_format, fmt)
                    } ?: stringResource(R.string.settings_ready_to_sync)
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
            Text(stringResource(R.string.settings_btn_log_out), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(
                stringResource(if (isSyncing) R.string.settings_syncing else R.string.settings_btn_sync_now),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
                        text = stringResource(if (isPro) R.string.pro_vision_title else R.string.free_plan_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.settings_sub_pro_desc else R.string.settings_sub_free_desc,
                        ),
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
                    text =
                    stringResource(
                        if (isPro) R.string.settings_btn_manage_plan else R.string.settings_btn_view_plans,
                    ),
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
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settingsState.themeMode == mode,
                        onClick = { onPreferenceAction(SettingsPreferenceAction.SetThemeMode(mode)) },
                        label = {
                            Text(
                                stringResource(mode.displayLabelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
            PreferenceSwitchRow(
                title = stringResource(R.string.settings_dynamic_color_title),
                subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
                checked = settingsState.settings.useDynamicColor,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetDynamicColor(it)) },
            )
            PreferenceSwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                checked = settingsState.settings.hapticsEnabled,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetHapticsEnabled(it)) },
            )
            Text(stringResource(R.string.settings_default_ink_label), style = MaterialTheme.typography.labelLarge)
            DefaultInkSelectorRow(
                selectedHex = settingsState.settings.defaultInkColorHex,
                onSelect = { onPreferenceAction(SettingsPreferenceAction.SetDefaultInkColor(it)) },
            )
            Text(stringResource(R.string.settings_date_format_label), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateFormatPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settingsState.dateFormatPreset == preset,
                        onClick = { onPreferenceAction(SettingsPreferenceAction.SetDateFormat(preset)) },
                        label = {
                            Text(
                                stringResource(preset.sampleLabelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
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
            Text(stringResource(R.string.settings_security_title), style = MaterialTheme.typography.titleMedium)
            PreferenceSwitchRow(
                title = stringResource(R.string.settings_biometric_title),
                subtitle = stringResource(R.string.settings_biometric_subtitle),
                checked = settingsState.settings.biometricVaultLockEnabled,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetBiometricVaultLock(it)) },
                switchModifier = Modifier.testTag("biometric_vault_lock_switch"),
            )
            PreferenceSwitchRow(
                title = stringResource(R.string.settings_audit_title),
                subtitle = stringResource(R.string.settings_audit_subtitle),
                checked = settingsState.settings.embedAuditChecksumOnExport,
                onCheckedChange = { onPreferenceAction(SettingsPreferenceAction.SetAuditChecksum(it)) },
            )
            Text(
                text = stringResource(R.string.settings_active_vision_format, ocrEngineDisplayName),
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
                text = stringResource(R.string.settings_data_privacy_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRowItem(
                icon = Icons.Outlined.CloudUpload,
                title =
                stringResource(
                    if (supportsCloudBackup) {
                        R.string.settings_btn_export_backup
                    } else {
                        R.string.settings_btn_export_device_backup
                    },
                ),
                subtitle = stringResource(R.string.settings_export_backup_subtitle),
                onClick = onExportBackup,
            )
            SettingsRowItem(
                icon = Icons.Outlined.DeleteSweep,
                title = stringResource(R.string.settings_clear_cache_title),
                subtitle = stringResource(R.string.settings_clear_cache_subtitle),
                onClick = onRequestClearCache,
                modifier = Modifier.testTag("settings_clear_cache_row"),
            )
            SettingsRowItem(
                icon = Icons.Outlined.PrivacyTip,
                title = stringResource(R.string.legal_privacy_title),
                subtitle = stringResource(R.string.settings_privacy_subtitle),
                onClick = { onOpenLegal(SettingsLegalDocument.PRIVACY_POLICY) },
                modifier = Modifier.testTag("settings_privacy_row"),
            )
            SettingsRowItem(
                icon = Icons.Outlined.Gavel,
                title = stringResource(R.string.legal_terms_title),
                subtitle = stringResource(R.string.settings_terms_subtitle),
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
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            SettingsRowItem(
                icon = Icons.Outlined.StarOutline,
                title = stringResource(R.string.settings_rate_title),
                subtitle = stringResource(R.string.settings_rate_subtitle),
                onClick = onRateApp,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_subtitle),
                onClick = onShareApp,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Feedback,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_subtitle),
                onClick = onSendFeedback,
            )
            SettingsRowItem(
                icon = Icons.Outlined.Info,
                title = stringResource(R.string.settings_version_licenses_format, BuildConfig.VERSION_NAME),
                subtitle = stringResource(R.string.settings_licenses_subtitle),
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
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(R.string.settings_dev_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    PreferenceSwitchRow(
                        title = stringResource(R.string.settings_dev_preview_title),
                        subtitle = stringResource(R.string.settings_dev_preview_subtitle),
                        checked = isPro,
                        onCheckedChange = onToggleProPreview,
                        switchModifier = Modifier.testTag("pro_preview_switch"),
                    )
                    val modeLabel =
                        stringResource(
                            if (isPro) R.string.settings_plan_mode_pro else R.string.settings_plan_mode_free,
                        )
                    Text(
                        text = stringResource(R.string.settings_plan_mode_format, modeLabel),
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
        switchModifier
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
        onReportStatus(context.getString(R.string.status_thanks_support))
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
                    context.getString(R.string.share_app_text_format, shareUrl),
                )
            }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_app_chooser)))
    }.onFailure {
        onReportStatus(context.getString(R.string.error_no_share_target))
    }
}

private fun sendFeedbackEmail(
    context: Context,
    onReportStatus: (String) -> Unit,
) {
    val email = "maanindersinghsidhu@gmail.com"
    runCatching {
        val intent =
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                val subject = context.getString(R.string.feedback_subject_format, BuildConfig.VERSION_NAME)
                putExtra(Intent.EXTRA_SUBJECT, subject)
            }
        context.startActivity(intent)
    }.onFailure {
        onReportStatus(context.getString(R.string.feedback_fallback_format, email))
    }
}
