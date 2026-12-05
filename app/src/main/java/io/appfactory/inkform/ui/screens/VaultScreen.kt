package io.appfactory.inkform.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.ui.VaultUiState
import io.appfactory.inkform.ui.components.OfficialStampBadge
import io.appfactory.inkform.ui.components.VectorSignaturePreview
import io.appfactory.inkform.ui.components.localizedDisplayLabel
import io.appfactory.inkform.ui.theme.highContrastBrassInk

private enum class VaultViewMode {
    PROFILES,
    LOCKED_SEALS,
    SEALS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultScreen(
    vaultState: VaultUiState,
    tier: AppTier,
    onSelectProfile: (String) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: (IdentityProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDrawSignature: (Boolean) -> Unit,
    onSelectSignature: (String) -> Unit,
    onDeleteSignature: (String) -> Unit,
    onAddStamp: () -> Unit,
    onSelectStamp: (String) -> Unit,
    onDeleteStamp: (String) -> Unit,
    onUnlockVault: () -> Unit,
    onOpenProSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSignaturesTab by rememberSaveable { mutableStateOf(false) }
    val mode =
        when {
            !showSignaturesTab -> VaultViewMode.PROFILES
            !vaultState.isVaultUnlocked -> VaultViewMode.LOCKED_SEALS
            else -> VaultViewMode.SEALS
        }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.vault_title), style = MaterialTheme.typography.headlineMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = !showSignaturesTab,
                onClick = { showSignaturesTab = false },
                label = { Text(stringResource(R.string.vault_tab_profiles)) },
            )
            FilterChip(
                selected = showSignaturesTab,
                onClick = { showSignaturesTab = true },
                label = { Text(stringResource(R.string.vault_tab_signatures)) },
            )
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "vaultTabTransition",
            modifier = Modifier.weight(1f),
        ) { currentMode ->
            when (currentMode) {
                VaultViewMode.PROFILES ->
                    ProfilesVaultList(
                        profiles = vaultState.profiles,
                        activeProfileId = vaultState.activeProfile?.id,
                        onSelectProfile = onSelectProfile,
                        onAddProfile = onAddProfile,
                        onEditProfile = onEditProfile,
                        onDeleteProfile = onDeleteProfile,
                        modifier = Modifier.fillMaxSize(),
                    )
                VaultViewMode.LOCKED_SEALS ->
                    LockedSignatureVaultCard(onUnlock = onUnlockVault, modifier = Modifier.fillMaxSize())
                VaultViewMode.SEALS ->
                    SignaturesAndStampsList(
                        vaultState = vaultState,
                        tier = tier,
                        onDrawSignature = onDrawSignature,
                        onSelectSignature = onSelectSignature,
                        onDeleteSignature = onDeleteSignature,
                        onAddStamp = onAddStamp,
                        onSelectStamp = onSelectStamp,
                        onDeleteStamp = onDeleteStamp,
                        onOpenProSheet = onOpenProSheet,
                        modifier = Modifier.fillMaxSize(),
                    )
            }
        }
    }
}

@Composable
private fun ProfilesVaultList(
    profiles: List<IdentityProfile>,
    activeProfileId: String?,
    onSelectProfile: (String) -> Unit,
    onAddProfile: () -> Unit,
    onEditProfile: (IdentityProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.vault_encryption_banner),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
        if (profiles.isEmpty()) {
            item {
                VaultEmptyCard(
                    title = stringResource(R.string.vault_empty_profiles_title),
                    subtitle = stringResource(R.string.vault_empty_profiles_body),
                    buttonLabel = stringResource(R.string.vault_empty_profiles_cta),
                    onAction = onAddProfile,
                )
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                val isActive = profile.id == activeProfileId
                ProfileCard(
                    profile = profile,
                    isActive = isActive,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectProfile(profile.id)
                    },
                    onEdit = { onEditProfile(profile) },
                    onDelete = { onDeleteProfile(profile.id) },
                )
            }
        }
        item {
            Button(onClick = onAddProfile, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    stringResource(R.string.vault_btn_add_profile),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileCard(
    profile: IdentityProfile,
    isActive: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "profileBorder",
    )
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .selectable(selected = isActive, onClick = onSelect, role = Role.RadioButton),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = if (isActive) 1.8.dp else 1.dp, color = borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProfileCardHeader(profile = profile, isActive = isActive)
            ProfileCardDetails(profile = profile)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.vault_cd_edit_profile))
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.vault_cd_delete_profile),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCardHeader(
    profile: IdentityProfile,
    isActive: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val localizedLabel = profile.localizedDisplayLabel()
            Text(
                text = "$localizedLabel • ${stringResource(profile.category.displayLabelRes)}",
                style = MaterialTheme.typography.labelSmall,
                color = highContrastBrassInk(),
            )
            Text(
                text = profile.fullName.ifBlank { localizedLabel },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isActive) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = stringResource(R.string.vault_cd_active_profile),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ProfileCardDetails(profile: IdentityProfile) {
    if (profile.decryptionError) {
        Text(
            text = stringResource(R.string.vault_decryption_error),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    } else {
        val details =
            listOf(profile.email, profile.phone, profile.streetAddress, profile.company)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
        if (details.isNotBlank()) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VaultEmptyCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonAddAlt1,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onAction) { Text(buttonLabel) }
        }
    }
}

@Composable
private fun LockedSignatureVaultCard(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = highContrastBrassInk(),
                modifier = Modifier.size(40.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(stringResource(R.string.vault_locked_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.vault_locked_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onUnlock) {
                Text(stringResource(R.string.vault_btn_unlock))
            }
        }
    }
}

@Composable
private fun SignaturesAndStampsList(
    vaultState: VaultUiState,
    tier: AppTier,
    onDrawSignature: (Boolean) -> Unit,
    onSelectSignature: (String) -> Unit,
    onDeleteSignature: (String) -> Unit,
    onAddStamp: () -> Unit,
    onSelectStamp: (String) -> Unit,
    onDeleteStamp: (String) -> Unit,
    onOpenProSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            NewSignatureActionRow(onDrawSignature = onDrawSignature)
        }
        if (vaultState.signatures.isEmpty()) {
            item {
                VaultEmptyCard(
                    title = stringResource(R.string.vault_empty_signatures_title),
                    subtitle = stringResource(R.string.vault_empty_signatures_body),
                    buttonLabel = stringResource(R.string.vault_empty_signatures_cta),
                    onAction = { onDrawSignature(false) },
                )
            }
        } else {
            items(vaultState.signatures, key = { it.id }) { sig ->
                SignatureVaultCard(
                    signature = sig,
                    isActive = sig.id == vaultState.activeSignatureId,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSignature(sig.id)
                    },
                    onDelete = { onDeleteSignature(sig.id) },
                )
            }
        }
        item {
            StampsSectionHeader(tier = tier, onAddStamp = onAddStamp, onOpenProSheet = onOpenProSheet)
        }
        if (vaultState.stamps.isEmpty()) {
            item {
                VaultEmptyCard(
                    title = stringResource(R.string.vault_empty_stamps_title),
                    subtitle = stringResource(R.string.vault_empty_stamps_body),
                    buttonLabel =
                    stringResource(
                        if (tier == AppTier.PRO) R.string.vault_btn_new_stamp else R.string.vault_btn_preview_pro,
                    ),
                    onAction = { if (tier == AppTier.PRO) onAddStamp() else onOpenProSheet() },
                )
            }
        } else {
            items(vaultState.stamps, key = { it.id }) { stamp ->
                StampVaultCard(
                    stamp = stamp,
                    isActive = stamp.id == vaultState.activeStampId,
                    enabled = tier == AppTier.PRO,
                    onSelect = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (tier == AppTier.PRO) onSelectStamp(stamp.id) else onOpenProSheet()
                    },
                    onDelete = { onDeleteStamp(stamp.id) },
                )
            }
        }
    }
}

@Composable
private fun NewSignatureActionRow(onDrawSignature: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = { onDrawSignature(false) }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                stringResource(R.string.vault_btn_new_signature),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(onClick = { onDrawSignature(true) }, modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.vault_btn_new_initials),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StampsSectionHeader(
    tier: AppTier,
    onAddStamp: () -> Unit,
    onOpenProSheet: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
            stringResource(
                if (tier == AppTier.PRO) R.string.vault_stamps_header_pro else R.string.vault_stamps_header_free,
            ),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        OutlinedButton(onClick = { if (tier == AppTier.PRO) onAddStamp() else onOpenProSheet() }) {
            Icon(
                imageVector = if (tier == AppTier.PRO) Icons.Outlined.Add else Icons.Outlined.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text =
                stringResource(
                    if (tier == AppTier.PRO) R.string.vault_btn_new_stamp else R.string.vault_btn_preview_pro,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignatureVaultCard(
    signature: SavedSignature,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "signatureBorder",
    )
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .selectable(selected = isActive, onClick = onSelect, role = Role.RadioButton),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = if (isActive) 1.8.dp else 1.dp, color = borderColor),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val sigLabel = signature.localizedDisplayLabel()
                Text(
                    text =
                    if (signature.isInitials) {
                        stringResource(R.string.vault_signature_initials_format, sigLabel)
                    } else {
                        sigLabel
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.vault_cd_delete_signature),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFBF9F4),
            ) {
                VectorSignaturePreview(
                    signature = signature,
                    modifier = Modifier.fillMaxWidth().height(72.dp).padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun StampVaultCard(
    stamp: CompanyStamp,
    isActive: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue =
        if (isActive && enabled) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        label = "stampBorder",
    )
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .selectable(selected = isActive && enabled, onClick = onSelect, role = Role.RadioButton),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(width = if (isActive && enabled) 1.8.dp else 1.dp, color = borderColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OfficialStampBadge(stamp = stamp, modifier = Modifier.weight(1f, fill = false))
            if (enabled) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.vault_cd_delete_stamp),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
