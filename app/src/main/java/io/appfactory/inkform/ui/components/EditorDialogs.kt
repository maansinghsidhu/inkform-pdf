package io.appfactory.inkform.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.OfficialStampStyle
import io.appfactory.inkform.domain.model.ProfileCategory
import io.appfactory.inkform.ui.ExportedPdfInfo
import io.appfactory.inkform.ui.PendingTextPlacement
import io.appfactory.inkform.ui.theme.highContrastBrassInk
import java.util.UUID

@Composable
fun TextPlacementDialog(
    placement: PendingTextPlacement,
    activeProfile: IdentityProfile?,
    todayFormatted: String,
    defaultInkHex: Long,
    onDismiss: () -> Unit,
    onDeleteExisting: ((String) -> Unit)?,
    onCommit: (text: String, inkColorHex: Long) -> Unit,
) {
    var text by rememberSaveable(placement) { mutableStateOf(placement.existingAnnotation?.text.orEmpty()) }
    var inkHex by rememberSaveable(placement) {
        mutableLongStateOf(placement.existingAnnotation?.inkColorHex ?: defaultInkHex)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (placement.existingAnnotation != null) "Edit Field Text" else "Place Form Text",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 240) text = it },
                    label = { Text("Field value") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextQuickInsertChips(
                    activeProfile = activeProfile,
                    todayFormatted = todayFormatted,
                    onSelectChip = { text = it },
                )
                InkChoiceRow(selectedHex = inkHex, onSelect = { inkHex = it })
            }
        },
        dismissButton = {
            Row {
                val existing = placement.existingAnnotation
                if (existing != null && onDeleteExisting != null) {
                    IconButton(onClick = { onDeleteExisting(existing.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete annotation",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        confirmButton = {
            Button(onClick = { onCommit(text, inkHex) }, enabled = text.isNotBlank()) {
                Text("Place")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextQuickInsertChips(
    activeProfile: IdentityProfile?,
    todayFormatted: String,
    onSelectChip: (String) -> Unit,
) {
    val quickChips = buildQuickProfileChips(activeProfile, todayFormatted)
    if (quickChips.isEmpty()) return
    Text(
        text = "1-Tap from ${activeProfile?.label ?: "Profile"}:",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        quickChips.forEach { (chipLabel, chipVal) ->
            AssistChip(onClick = { onSelectChip(chipVal) }, label = { Text(chipLabel) })
        }
    }
}

private fun buildQuickProfileChips(
    profile: IdentityProfile?,
    todayFormatted: String,
): List<Pair<String, String>> = buildList {
    if (profile != null) {
        if (profile.fullName.isNotBlank()) add("Name" to profile.fullName)
        if (profile.email.isNotBlank()) add("Email" to profile.email)
        if (profile.phone.isNotBlank()) add("Phone" to profile.phone)
        if (profile.dateOfBirth.isNotBlank()) add("DOB" to profile.dateOfBirth)
        if (profile.streetAddress.isNotBlank()) add("Address" to profile.streetAddress)
        val cityLine =
            listOf(profile.city, profile.stateRegion, profile.postalCode)
                .filter { it.isNotBlank() }
                .joinToString(" ")
        if (cityLine.isNotBlank()) add("City/ZIP" to cityLine)
        if (profile.company.isNotBlank()) add("Company" to profile.company)
    }
    add("Today" to todayFormatted)
}

@Composable
private fun InkChoiceRow(
    selectedHex: Long,
    onSelect: (Long) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Ink:", style = MaterialTheme.typography.labelMedium)
        listOf(
            InkColorPreset.PRUSSIAN_BLUE,
            InkColorPreset.ARCHIVAL_BLACK,
            InkColorPreset.CRIMSON_SEAL,
        ).forEach { preset ->
            InkColorSwatchButton(
                preset = preset,
                selected = selectedHex == preset.argbHex,
                onSelect = onSelect,
                circleSize = 28.dp,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetectedFieldsReviewSheet(
    engineName: String?,
    profileLabel: String,
    fields: List<DetectedFormField>,
    onToggleField: (String) -> Unit,
    onUpdateValue: (String, String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = highContrastBrassInk())
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-Field Vision Results", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${engineName ?: "On-Device Vision"} • Profile: $profileLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(fields, key = { it.id }) { field ->
                    DetectedFieldReviewCard(field, onToggleField, onUpdateValue)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApply()
                    },
                    enabled = fields.any { it.selectedForApply },
                    modifier = Modifier.weight(1.4f).testTag("apply_detected_fields_btn"),
                ) {
                    Text("Auto-Fill ${fields.count { it.selectedForApply }} Fields")
                }
            }
        }
    }
}

@Composable
private fun DetectedFieldReviewCard(
    field: DetectedFormField,
    onToggleField: (String) -> Unit,
    onUpdateValue: (String, String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = field.selectedForApply,
                    role = Role.Checkbox,
                    onValueChange = { onToggleField(field.id) },
                )
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = field.selectedForApply, onCheckedChange = null)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = field.labelText,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(field.confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = highContrastBrassInk(),
                    )
                }
                OutlinedTextField(
                    value = field.suggestedValue,
                    onValueChange = { if (it.length <= 240) onUpdateValue(field.id, it) },
                    singleLine = true,
                    label = { Text(field.semanticKey.displayLabel) },
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
fun ExportedPdfDialog(
    info: ExportedPdfInfo,
    onShare: (ExportedPdfInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Flattened PDF Ready", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    "${info.documentTitle} (${info.pageCount} page${if (info.pageCount == 1) "" else "s"}) " +
                        "exported cleanly with zero watermarks.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = info.fileName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AuditHashBanner(sha256Hex = info.sha256Hex)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        confirmButton = {
            Button(onClick = { onShare(info) }) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share PDF")
            }
        },
    )
}

@Composable
fun ProfileEditorDialog(
    existing: IdentityProfile?,
    onDismiss: () -> Unit,
    onSave: (IdentityProfile) -> Unit,
) {
    var draft by rememberSaveable(existing?.id, stateSaver = IdentityProfileSaver) {
        mutableStateOf(
            existing ?: IdentityProfile(
                id = "prof_${UUID.randomUUID()}",
                label = "",
                category = ProfileCategory.PERSONAL,
                fullName = "",
            ),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "New Encrypted Profile" else "Edit Profile",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            ProfileEditorFields(draft = draft, onUpdate = { draft = it })
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        draft.copy(
                            label = draft.label.trim().ifBlank { draft.category.displayLabel },
                            fullName = draft.fullName.trim(),
                            email = draft.email.trim(),
                            phone = draft.phone.trim(),
                            dateOfBirth = draft.dateOfBirth.trim(),
                            streetAddress = draft.streetAddress.trim(),
                            city = draft.city.trim(),
                            stateRegion = draft.stateRegion.trim(),
                            postalCode = draft.postalCode.trim(),
                            company = draft.company.trim(),
                            jobTitle = draft.jobTitle.trim(),
                            taxOrIdRef = draft.taxOrIdRef.trim(),
                            updatedAtMs = System.currentTimeMillis(),
                            decryptionError = false,
                            preservedEncryptedPayload = null,
                        ),
                    )
                },
                enabled = draft.fullName.isNotBlank() || draft.label.isNotBlank(),
            ) {
                Text("Encrypt & Save")
            }
        },
    )
}

private val IdentityProfileSaver =
    androidx.compose.runtime.saveable.Saver<IdentityProfile, String>(
        save = { io.appfactory.inkform.data.InkFormMappers.json.encodeToString(IdentityProfile.serializer(), it) },
        restore = { raw ->
            runCatching {
                io.appfactory.inkform.data.InkFormMappers.json.decodeFromString(
                    IdentityProfile.serializer(),
                    raw,
                )
            }.getOrElse {
                IdentityProfile(
                    id = "prof_${UUID.randomUUID()}",
                    label = "",
                    category = ProfileCategory.PERSONAL,
                    fullName = "",
                )
            }
        },
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileEditorFields(
    draft: IdentityProfile,
    onUpdate: (IdentityProfile) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProfileCategory.entries.forEach { cat ->
                FilterChip(
                    selected = draft.category == cat,
                    onClick = { onUpdate(draft.copy(category = cat)) },
                    label = { Text(cat.displayLabel) },
                )
            }
        }
        OutlinedTextField(
            value = draft.label,
            onValueChange = { if (it.length <= 48) onUpdate(draft.copy(label = it)) },
            label = { Text("Profile Name") },
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.fullName,
            onValueChange = { if (it.length <= 120) onUpdate(draft.copy(fullName = it)) },
            label = { Text("Full Legal Name") },
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.email,
            onValueChange = { if (it.length <= 120) onUpdate(draft.copy(email = it)) },
            label = { Text("Email") },
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.phone,
            onValueChange = { if (it.length <= 40) onUpdate(draft.copy(phone = it)) },
            label = { Text("Phone") },
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.dateOfBirth,
            onValueChange = { if (it.length <= 32) onUpdate(draft.copy(dateOfBirth = it)) },
            label = { Text("Date of Birth") },
            singleLine = true,
        )
        OutlinedTextField(
            value = draft.streetAddress,
            onValueChange = { if (it.length <= 160) onUpdate(draft.copy(streetAddress = it)) },
            label = { Text("Street Address") },
            singleLine = true,
        )
        ProfileCityAndEmploymentFields(draft = draft, onUpdate = onUpdate)
    }
}

@Composable
private fun ProfileCityAndEmploymentFields(
    draft: IdentityProfile,
    onUpdate: (IdentityProfile) -> Unit,
) {
    OutlinedTextField(
        value = draft.city,
        onValueChange = { if (it.length <= 80) onUpdate(draft.copy(city = it)) },
        label = { Text("City") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = draft.stateRegion,
            onValueChange = { if (it.length <= 40) onUpdate(draft.copy(stateRegion = it)) },
            label = { Text("State") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = draft.postalCode,
            onValueChange = { if (it.length <= 24) onUpdate(draft.copy(postalCode = it)) },
            label = { Text("ZIP") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }
    OutlinedTextField(
        value = draft.company,
        onValueChange = { if (it.length <= 120) onUpdate(draft.copy(company = it)) },
        label = { Text("Company / Org") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = draft.jobTitle,
        onValueChange = { if (it.length <= 100) onUpdate(draft.copy(jobTitle = it)) },
        label = { Text("Job Title") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = draft.taxOrIdRef,
        onValueChange = { if (it.length <= 64) onUpdate(draft.copy(taxOrIdRef = it)) },
        label = { Text("ID / Tax Ref") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun StampEditorDialog(
    onDismiss: () -> Unit,
    onSave: (CompanyStamp) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("CERTIFIED COPY") }
    var subtitle by rememberSaveable { mutableStateOf("VERIFIED OFFLINE") }
    var styleName by rememberSaveable { mutableStateOf(OfficialStampStyle.COMPANY_SEAL.name) }
    val style = runCatching { OfficialStampStyle.valueOf(styleName) }.getOrDefault(OfficialStampStyle.COMPANY_SEAL)
    var inkHex by rememberSaveable { mutableLongStateOf(InkColorPreset.BRASS_NIB.argbHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Official Stamp", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Stamp Title") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 60) subtitle = it },
                    label = { Text("Subtitle / Reg #") },
                    singleLine = true,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OfficialStampStyle.entries.forEach { entry ->
                        FilterChip(
                            selected = style == entry,
                            onClick = { styleName = entry.name },
                            label = { Text(entry.displayName) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        InkColorPreset.BRASS_NIB,
                        InkColorPreset.PRUSSIAN_BLUE,
                        InkColorPreset.VERDIGRIS,
                        InkColorPreset.CRIMSON_SEAL,
                    ).forEach { preset ->
                        InkColorSwatchButton(
                            preset = preset,
                            selected = inkHex == preset.argbHex,
                            onSelect = { inkHex = it },
                            circleSize = 30.dp,
                        )
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CompanyStamp(
                            id = "stamp_${UUID.randomUUID()}",
                            title = title.trim().ifBlank { "VERIFIED" },
                            subtitle = subtitle.trim().ifBlank { "INKFORM SEAL" },
                            style = style,
                            inkColorHex = inkHex,
                            createdAtMs = System.currentTimeMillis(),
                        ),
                    )
                },
                enabled = title.isNotBlank(),
            ) {
                Text("Create Stamp")
            }
        },
    )
}
