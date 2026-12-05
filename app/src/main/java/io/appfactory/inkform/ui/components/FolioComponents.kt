package io.appfactory.inkform.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.inkform.BuildConfig
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.FormDocument
import io.appfactory.inkform.domain.model.FormStatus
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.OfficialStampStyle
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.signature.BezierSignatureSmoother
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.ui.theme.adaptInkColorForSurface
import io.appfactory.inkform.ui.theme.highContrastBrassInk

private data class StatusChipStyle(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val text: String,
)

@Composable
fun TierStampBadge(
    tier: AppTier,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPro = tier == AppTier.PRO
    val container =
        if (isPro) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
    val content =
        if (isPro) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier =
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = container,
            border = BorderStroke(1.dp, content.copy(alpha = 0.25f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (isPro) Icons.Outlined.AutoAwesome else Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(if (isPro) R.string.tier_badge_pro else R.string.tier_badge_free),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun FormStatusChip(
    status: FormStatus,
    modifier: Modifier = Modifier,
) {
    val chipStyle =
        when (status) {
            FormStatus.SIGNED ->
                StatusChipStyle(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                    Icons.Outlined.CheckCircle,
                    stringResource(status.labelRes),
                )
            FormStatus.FILLED ->
                StatusChipStyle(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    Icons.Outlined.EditNote,
                    stringResource(status.labelRes),
                )
            FormStatus.DRAFT ->
                StatusChipStyle(
                    MaterialTheme.colorScheme.surfaceContainer,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    Icons.Outlined.Description,
                    stringResource(status.labelRes),
                )
        }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = chipStyle.bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(chipStyle.icon, contentDescription = null, tint = chipStyle.fg, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = chipStyle.text, style = MaterialTheme.typography.labelSmall, color = chipStyle.fg)
        }
    }
}

@Composable
fun InkColorSwatchButton(
    preset: InkColorPreset,
    selected: Boolean,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    circleSize: Dp = 32.dp,
) {
    val presetDesc = stringResource(preset.displayNameRes)
    Box(
        modifier =
        modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.RadioButton) { onSelect(preset.argbHex) }
            .semantics {
                contentDescription = presetDesc
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(circleSize),
            shape = CircleShape,
            color = Color(preset.argbHex),
            border =
            if (selected) {
                BorderStroke(2.5.dp, MaterialTheme.colorScheme.tertiary)
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
        ) {}
    }
}

@Composable
fun VectorSignaturePreview(
    signature: SavedSignature,
    modifier: Modifier = Modifier,
    overrideInkColor: Color? = null,
    strokeScale: Float = 1f,
) {
    val inkColor = overrideInkColor ?: Color(signature.inkColorHex)
    val sigCd = stringResource(R.string.cd_signature_preview_format, signature.label)
    Canvas(
        modifier = modifier.semantics { contentDescription = sigCd },
    ) {
        val w = size.width
        val h = size.height
        val baseStroke = (signature.strokeWidthDp * density * 0.72f * strokeScale).coerceIn(1.5f, 9f)
        for (stroke in signature.strokes) {
            val segments = BezierSignatureSmoother.buildSegments(stroke, w, h, baseStroke)
            for (seg in segments) {
                val path =
                    Path().apply {
                        moveTo(seg.startX, seg.startY)
                        quadraticTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                    }
                drawPath(
                    path = path,
                    color = inkColor,
                    style = Stroke(width = seg.strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

@Composable
fun OfficialStampBadge(
    stamp: CompanyStamp,
    modifier: Modifier = Modifier,
) {
    val ink = adaptInkColorForSurface(stamp.inkColorHex)
    val radius = if (stamp.style == OfficialStampStyle.COMPANY_SEAL) 20.dp else 6.dp
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(radius),
        color = ink.copy(alpha = 0.10f),
        border = BorderStroke(1.5.dp, ink),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stamp.title,
                style = MaterialTheme.typography.labelLarge,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stamp.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ink.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FormDocument.localizedDisplayTitle(): String {
    val template = demoFormId?.let { DemoFormCatalog.findById(it) }
    return if (template != null && title == template.title) {
        stringResource(template.titleRes)
    } else {
        title
    }
}

@Composable
fun IdentityProfile.localizedDisplayLabel(): String = if (label == category.displayLabel) {
    stringResource(category.displayLabelRes)
} else {
    label
}

@Composable
fun SavedSignature.localizedDisplayLabel(): String = if (id == "sig_starter_elena" && label == "Elena Vance (Sample)") {
    stringResource(R.string.starter_signature_sample_label)
} else {
    label
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProFeaturePreviewSheet(
    isPro: Boolean,
    isBillingLive: Boolean,
    onTogglePro: (Boolean) -> Unit,
    onComparePlans: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProSheetHeader()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ProHighlightRow(
                icon = Icons.Outlined.AutoAwesome,
                title = stringResource(R.string.pro_highlight_vision_title),
                subtitle = stringResource(R.string.pro_highlight_vision_desc),
            )
            ProHighlightRow(
                icon = Icons.Outlined.Layers,
                title = stringResource(R.string.pro_highlight_batch_title),
                subtitle = stringResource(R.string.pro_highlight_batch_desc),
            )
            ProHighlightRow(
                icon = Icons.Outlined.Fingerprint,
                title = stringResource(R.string.pro_highlight_biometric_title),
                subtitle = stringResource(R.string.pro_highlight_biometric_desc),
            )
            if (BuildConfig.DEBUG) {
                ProPreviewToggleCard(isPro = isPro, isBillingLive = isBillingLive, onTogglePro = onTogglePro)
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
                Button(onClick = onComparePlans) {
                    Text(
                        stringResource(R.string.pro_btn_compare_plans),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProSheetHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(10.dp).size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.pro_vision_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.pro_sheet_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProPreviewToggleCard(
    isPro: Boolean,
    isBillingLive: Boolean,
    onTogglePro: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val toggleCd = stringResource(R.string.pro_toggle_cd)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text =
                    stringResource(
                        if (isPro) R.string.pro_toggle_active_title else R.string.pro_toggle_try_title,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Text(
                    text =
                    stringResource(
                        if (isBillingLive) R.string.pro_toggle_live_desc else R.string.pro_toggle_preview_desc,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                )
            }
            Switch(
                checked = isPro,
                onCheckedChange = { checked ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onTogglePro(checked)
                },
                modifier = Modifier.semantics {
                    contentDescription = toggleCd
                },
            )
        }
    }
}

@Composable
private fun ProHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = highContrastBrassInk(),
            modifier = Modifier.padding(top = 2.dp).size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun RuledVellumDivider(modifier: Modifier = Modifier) {
    val ruleColor = MaterialTheme.colorScheme.outlineVariant
    Box(modifier = modifier.fillMaxWidth().height(1.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = ruleColor,
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}

@Composable
fun AuditHashBanner(
    sha256Hex: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = stringResource(R.string.cd_audit_verified),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "SHA-256 ${sha256Hex.take(16).uppercase()}…${sha256Hex.takeLast(8).uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun FormDocument.localizedDisplayTitle(): String {
    val template = demoFormId?.let { DemoFormCatalog.findById(it) }
    return if (template != null && title == template.title) {
        stringResource(template.titleRes)
    } else {
        title
    }
}

@Composable
fun IdentityProfile.localizedDisplayLabel(): String = if (label == category.displayLabel) {
    stringResource(category.displayLabelRes)
} else {
    label
}

@Composable
fun SavedSignature.localizedDisplayLabel(): String = if (id == "sig_starter_elena" && label == "Elena Vance (Sample)") {
    stringResource(R.string.starter_signature_sample_label)
} else {
    label
}
