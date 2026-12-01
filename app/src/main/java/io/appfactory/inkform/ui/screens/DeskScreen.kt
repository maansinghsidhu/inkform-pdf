package io.appfactory.inkform.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.demo.DemoFormTemplate
import io.appfactory.inkform.domain.model.BatchPacketResult
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormSourceType
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.ui.DeskUiState
import io.appfactory.inkform.ui.components.AuditHashBanner
import io.appfactory.inkform.ui.components.FormStatusChip
import io.appfactory.inkform.ui.components.TierStampBadge
import io.appfactory.inkform.ui.theme.highContrastBrassInk

@Composable
fun DeskScreen(
    deskState: DeskUiState,
    tier: AppTier,
    profiles: List<IdentityProfile>,
    activeProfile: IdentityProfile?,
    onSelectProfile: (String) -> Unit,
    onOpenPdfPicker: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenDemoForm: (DemoFormTemplate) -> Unit,
    onOpenDocument: (String) -> Unit,
    onExportDocument: (FormDocument) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onRunBatchPacket: () -> Unit,
    onOpenProSheet: () -> Unit,
    onDismissBatchResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var pendingDeleteDoc by remember { mutableStateOf<FormDocument?>(null) }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("desk_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            DeskTopHeader(tier = tier, onOpenProSheet = onOpenProSheet)
        }
        item {
            DeskActionFolio(
                tier = tier,
                isRunningBatch = deskState.isRunningBatch,
                onOpenPdfPicker = onOpenPdfPicker,
                onOpenScanner = onOpenScanner,
                onRunBatchPacket = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (tier == AppTier.PRO) onRunBatchPacket() else onOpenProSheet()
                },
            )
        }
        if (profiles.isNotEmpty()) {
            item {
                ActiveProfileStrip(
                    profiles = profiles,
                    activeProfileId = activeProfile?.id,
                    onSelectProfile = onSelectProfile,
                )
            }
        }
        item {
            DemoFormsStarterSection(onOpenDemoForm = onOpenDemoForm)
        }
        item {
            Text(
                text = "Recent Drafting Desk",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (deskState.documents.isEmpty()) {
            item {
                EmptyDeskCard(onTryFirstDemo = { onOpenDemoForm(DemoFormCatalog.allTemplates.first()) })
            }
        } else {
            items(deskState.documents, key = { it.id }) { doc ->
                DocumentFolioCard(
                    doc = doc,
                    onOpen = { onOpenDocument(doc.id) },
                    onExport = { onExportDocument(doc) },
                    onDelete = { pendingDeleteDoc = doc },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    deskState.lastBatchResult?.let { result ->
        BatchPacketResultDialog(result = result, onDismiss = onDismissBatchResult)
    }

    pendingDeleteDoc?.let { doc ->
        DeleteDocumentDialog(
            doc = doc,
            onConfirm = {
                onDeleteDocument(doc.id)
                pendingDeleteDoc = null
            },
            onDismiss = { pendingDeleteDoc = null },
        )
    }
}

@Composable
private fun DeleteDocumentDialog(
    doc: FormDocument,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Document?") },
        text = { Text("Remove \"${doc.title}\" and all annotations from your device? This cannot be undone.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun DeskTopHeader(
    tier: AppTier,
    onOpenProSheet: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "InkForm",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Offline PDF Fill & Sign • Zero Watermarks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TierStampBadge(tier = tier, onClick = onOpenProSheet)
    }
}

@Composable
private fun DeskActionFolio(
    tier: AppTier,
    isRunningBatch: Boolean,
    onOpenPdfPicker: () -> Unit,
    onOpenScanner: () -> Unit,
    onRunBatchPacket: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Drafting Desk",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenPdfPicker,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                ) {
                    Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenScanner,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Snap Paper", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            BatchPacketBanner(
                tier = tier,
                isRunningBatch = isRunningBatch,
                onRunBatchPacket = onRunBatchPacket,
            )
        }
    }
}

@Composable
private fun BatchPacketBanner(
    tier: AppTier,
    isRunningBatch: Boolean,
    onRunBatchPacket: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(enabled = !isRunningBatch, onClick = onRunBatchPacket),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isRunningBatch) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                    if (tier == AppTier.PRO) {
                        "Batch Auto-Fill 3-Form Packet"
                    } else {
                        "Pro: Batch Multi-Form Packet Auto-Fill"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text = "Apply active profile + signature + SHA-256 seals across all packet forms",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                )
            }
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = highContrastBrassInk(),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ActiveProfileStrip(
    profiles: List<IdentityProfile>,
    activeProfileId: String?,
    onSelectProfile: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.PersonOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Active Auto-Fill Identity",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            profiles.forEach { profile ->
                val subtitle = profile.fullName.ifBlank { profile.category.displayLabel }
                FilterChip(
                    selected = profile.id == activeProfileId,
                    onClick = { onSelectProfile(profile.id) },
                    label = { Text("${profile.label} ($subtitle)") },
                )
            }
        }
    }
}

@Composable
private fun DemoFormsStarterSection(onOpenDemoForm: (DemoFormTemplate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Interactive Demo Forms (Offline Ready)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier =
            Modifier
                .horizontalScroll(rememberScrollState())
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DemoFormCatalog.allTemplates.forEach { template ->
                Surface(
                    modifier = Modifier.width(220.dp).fillMaxHeight().clickable { onOpenDemoForm(template) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${template.category.uppercase()} • ${template.pages.size}P",
                            style = MaterialTheme.typography.labelSmall,
                            color = highContrastBrassInk(),
                        )
                        Text(
                            text = template.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Tap to Fill & Sign",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDeskCard(onTryFirstDemo: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Text("Your Drafting Desk is Ready", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Open any PDF, snap a paper form, or launch a realistic sample form in one tap.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(onClick = onTryFirstDemo) {
                Text("Try Sample Lease Form")
            }
        }
    }
}

@Composable
private fun DocumentFolioCard(
    doc: FormDocument,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${doc.sourceType.displayLabel()} • ${doc.pageCount} page(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FormStatusChip(status = doc.status)
            }
            doc.auditSha256?.let { sha ->
                AuditHashBanner(sha256Hex = sha)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onOpen,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fill & Sign", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExport) {
                        Icon(
                            imageVector = Icons.Outlined.IosShare,
                            contentDescription = "Export flattened PDF",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete document",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchPacketResultDialog(
    result: BatchPacketResult,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batch Packet Complete", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${result.packetName}: auto-filled ${result.totalFieldsApplied} fields across " +
                        "${result.documentsUpdated} PDFs and stamped SHA-256 seals.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                result.auditDigests.firstOrNull()?.let { firstDigest ->
                    AuditHashBanner(sha256Hex = firstDigest)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

private fun FormSourceType.displayLabel(): String =
    when (this) {
        FormSourceType.PDF -> "PDF Document"
        FormSourceType.CAMERA_SCAN -> "Scanned Paper"
        FormSourceType.DEMO_FORM -> "Sample Form"
    }
