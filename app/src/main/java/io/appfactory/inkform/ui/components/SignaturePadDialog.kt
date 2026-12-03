package io.appfactory.inkform.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.InkColorPreset
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.model.SignatureStroke
import io.appfactory.inkform.domain.model.StrokePoint
import io.appfactory.inkform.domain.signature.BezierSignatureSmoother
import io.appfactory.inkform.ui.theme.GraphiteAnnotationOnSurfaceVariant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private const val MAX_SIGNATURE_LABEL_CHARS = 48

@Composable
fun SignaturePadDialog(
    initialsMode: Boolean,
    defaultInkColorHex: Long,
    onDismiss: () -> Unit,
    onSave: (SavedSignature) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var isInitials by rememberSaveable(initialsMode) { mutableStateOf(initialsMode) }
    val defaultLabel =
        stringResource(if (initialsMode) R.string.sig_default_initials_label else R.string.sig_default_primary_label)
    val fallbackLabel = stringResource(R.string.sig_fallback_label)
    var label by rememberSaveable(initialsMode) {
        mutableStateOf(defaultLabel)
    }
    var selectedInk by rememberSaveable { mutableLongStateOf(defaultInkColorHex) }
    var nibWeight by rememberSaveable { mutableFloatStateOf(2.8f) }
    var savedStrokesJson by rememberSaveable { mutableStateOf("[]") }
    val strokes =
        remember {
            mutableStateListOf<SignatureStroke>().apply {
                val restored = runCatching { Json.decodeFromString<List<SignatureStroke>>(savedStrokesJson) }
                    .getOrDefault(emptyList())
                addAll(restored)
            }
        }
    val activePoints = remember { mutableStateListOf<StrokePoint>() }

    fun syncStrokesJson() {
        savedStrokesJson = Json.encodeToString(strokes.toList())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        SignaturePadDialogBody(
            isInitials = isInitials,
            onToggleInitials = { isInitials = it },
            label = label,
            onLabelChange = { if (it.length <= MAX_SIGNATURE_LABEL_CHARS) label = it },
            selectedInk = selectedInk,
            onSelectInk = { selectedInk = it },
            nibWeight = nibWeight,
            onNibWeightChange = { nibWeight = it },
            strokes = strokes,
            activePoints = activePoints,
            onSyncStrokes = { syncStrokesJson() },
            onDismiss = onDismiss,
            onSave = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSave(
                    SavedSignature(
                        id = "sig_${UUID.randomUUID()}",
                        label = label.trim().ifBlank { fallbackLabel },
                        isInitials = isInitials,
                        inkColorHex = selectedInk,
                        strokeWidthDp = nibWeight,
                        strokes = strokes.toList(),
                        createdAtMs = System.currentTimeMillis(),
                    ),
                )
            },
        )
    }
}

@Composable
private fun SignaturePadDialogBody(
    isInitials: Boolean,
    onToggleInitials: (Boolean) -> Unit,
    label: String,
    onLabelChange: (String) -> Unit,
    selectedInk: Long,
    onSelectInk: (Long) -> Unit,
    nibWeight: Float,
    onNibWeightChange: (Float) -> Unit,
    strokes: MutableList<SignatureStroke>,
    activePoints: MutableList<StrokePoint>,
    onSyncStrokes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        modifier =
        Modifier
            .fillMaxWidth()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SignaturePadHeader(isInitials = isInitials, onToggleInitials = onToggleInitials)
            OutlinedTextField(
                value = label,
                onValueChange = onLabelChange,
                label = { Text(stringResource(R.string.sig_pad_field_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            InkWellAndNibRow(
                selectedInkHex = selectedInk,
                nibWeight = nibWeight,
                onSelectInk = onSelectInk,
                onChangeNibWeight = onNibWeightChange,
            )
            SignaturePadSurface(
                strokes = strokes,
                activePoints = activePoints,
                selectedInk = selectedInk,
                nibWeight = nibWeight,
                onStrokeCommitted = onSyncStrokes,
            )
            SignaturePadActions(
                hasStrokes = strokes.isNotEmpty(),
                onUndo = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        onSyncStrokes()
                    }
                },
                onClear = {
                    strokes.clear()
                    onSyncStrokes()
                },
                onDismiss = onDismiss,
                onSave = onSave,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignaturePadHeader(
    isInitials: Boolean,
    onToggleInitials: (Boolean) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text =
            stringResource(
                if (isInitials) R.string.sig_pad_title_initials else R.string.sig_pad_title_signature,
            ),
            style = MaterialTheme.typography.headlineSmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = !isInitials,
                onClick = { onToggleInitials(false) },
                label = { Text(stringResource(R.string.sig_pad_chip_signature)) },
            )
            FilterChip(
                selected = isInitials,
                onClick = { onToggleInitials(true) },
                label = { Text(stringResource(R.string.sig_pad_chip_initials)) },
            )
        }
    }
}

@Composable
private fun SignaturePadSurface(
    strokes: MutableList<SignatureStroke>,
    activePoints: MutableList<StrokePoint>,
    selectedInk: Long,
    nibWeight: Float,
    onStrokeCommitted: () -> Unit,
) {
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val padCd = stringResource(R.string.sig_pad_cd)
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 210.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFBF9F4))
            .border(1.2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .semantics { contentDescription = padCd }
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pointerId = down.id
                    activePoints.clear()
                    activePoints += toNormalizedPoint(down.position, canvasSize, down.pressure)
                    var anyPressed = true
                    while (anyPressed) {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.id == pointerId && it.pressed }
                        if (active != null) {
                            active.consume()
                            activePoints += toNormalizedPoint(active.position, canvasSize, active.pressure)
                        } else {
                            anyPressed = false
                        }
                    }
                    if (activePoints.isNotEmpty()) {
                        strokes +=
                            SignatureStroke(
                                BezierSignatureSmoother.normalizeStroke(activePoints.toList()),
                            )
                        activePoints.clear()
                        onStrokeCommitted()
                    }
                }
            },
    ) {
        SignaturePadCanvas(
            strokes = strokes,
            livePoints = activePoints,
            inkColor = Color(selectedInk),
            nibWeightDp = nibWeight,
        )
        if (strokes.isEmpty() && activePoints.isEmpty()) {
            Text(
                text = stringResource(R.string.sig_pad_hint),
                style = MaterialTheme.typography.bodySmall,
                color = GraphiteAnnotationOnSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignaturePadActions(
    hasStrokes: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onUndo, enabled = hasStrokes) { Text(stringResource(R.string.action_undo)) }
            TextButton(onClick = onClear, enabled = hasStrokes) { Text(stringResource(R.string.action_clear)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            Button(onClick = onSave, enabled = hasStrokes) { Text(stringResource(R.string.action_save)) }
        }
    }
}

@Composable
private fun InkWellAndNibRow(
    selectedInkHex: Long,
    nibWeight: Float,
    onSelectInk: (Long) -> Unit,
    onChangeNibWeight: (Float) -> Unit,
) {
    val wells =
        listOf(
            InkColorPreset.PRUSSIAN_BLUE,
            InkColorPreset.ARCHIVAL_BLACK,
            InkColorPreset.CRIMSON_SEAL,
        )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        wells.forEach { preset ->
            InkColorSwatchButton(
                preset = preset,
                selected = selectedInkHex == preset.argbHex,
                onSelect = onSelectInk,
                circleSize = 32.dp,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.sig_pad_nib_format, nibWeight),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = nibWeight,
                onValueChange = onChangeNibWeight,
                valueRange = 1.6f..4.6f,
            )
        }
    }
}

@Composable
private fun SignaturePadCanvas(
    strokes: List<SignatureStroke>,
    livePoints: List<StrokePoint>,
    inkColor: Color,
    nibWeightDp: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baselineY = h * 0.78f
        drawLine(
            color = Color(0xFFC9C1AF),
            start = Offset(w * 0.06f, baselineY),
            end = Offset(w * 0.94f, baselineY),
            strokeWidth = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        )

        val baseStroke = nibWeightDp * density
        val all = if (livePoints.isNotEmpty()) strokes + SignatureStroke(livePoints) else strokes
        for (stroke in all) {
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

private fun toNormalizedPoint(
    offset: Offset,
    size: IntSize,
    pressure: Float = 0.65f,
): StrokePoint {
    val x = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
    val y = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
    return StrokePoint(xNorm = x, yNorm = y, pressure = pressure.coerceIn(0.2f, 1f))
}
