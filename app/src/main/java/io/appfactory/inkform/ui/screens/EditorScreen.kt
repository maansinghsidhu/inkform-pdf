package io.appfactory.inkform.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.platform.AppTier
import io.appfactory.inkform.ui.EditorTool
import io.appfactory.inkform.ui.EditorUiState
import io.appfactory.inkform.ui.VaultUiState
import io.appfactory.inkform.ui.components.OfficialStampBadge
import io.appfactory.inkform.ui.components.VectorSignaturePreview
import io.appfactory.inkform.ui.components.localizedDisplayTitle
import io.appfactory.inkform.ui.theme.TabularSpecTextStyle
import io.appfactory.inkform.ui.theme.highContrastBrassInk
import kotlin.math.roundToInt

@Composable
fun EditorScreen(
    editorState: EditorUiState,
    vaultState: VaultUiState,
    tier: AppTier,
    onBack: () -> Unit,
    onChangePage: (Int) -> Unit,
    onCycleZoom: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onCanvasTap: (Float, Float) -> Unit,
    onTapAnnotation: (FormAnnotation) -> Unit,
    onMoveAnnotation: (FormAnnotation, Float, Float) -> Unit,
    onDeleteAnnotation: (String) -> Unit,
    onRestoreDeletedAnnotation: () -> Unit,
    onDismissDeletedUndo: () -> Unit,
    onRunAutoFillVision: () -> Unit,
    onOpenSignaturePad: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val doc = editorState.activeDocument ?: return
    val haptics = LocalHapticFeedback.current
    var selectedAnnotationId by rememberSaveable(doc.id, editorState.currentPageIndex) { mutableStateOf<String?>(null) }
    val selectedAnnotation =
        editorState.activeAnnotations.firstOrNull {
            it.id == selectedAnnotationId && it.pageIndex == editorState.currentPageIndex
        }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        EditorTopBar(
            title = doc.localizedDisplayTitle(),
            pageIndex = editorState.currentPageIndex,
            pageCount = doc.pageCount,
            tier = tier,
            isDetecting = editorState.isDetectingFields,
            isExporting = editorState.isExporting,
            onBack = onBack,
            onPrevPage = { onChangePage(-1) },
            onNextPage = { onChangePage(1) },
            onRunAutoFillVision = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunAutoFillVision()
            },
            onExportPdf = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onExportPdf()
            },
        )

        EditorCanvasViewport(
            editorState = editorState,
            signatures = vaultState.signatures,
            stamps = vaultState.stamps,
            selectedAnnotationId = selectedAnnotation?.id,
            onTapCanvas = { xNorm, yNorm ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (selectedAnnotationId != null) selectedAnnotationId = null else onCanvasTap(xNorm, yNorm)
            },
            onTapAnnotation = { ann ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (selectedAnnotationId == ann.id) onTapAnnotation(ann) else selectedAnnotationId = ann.id
            },
            onMoveAnnotation = onMoveAnnotation,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )

        EditorContextualActionBar(
            selectedAnnotation = selectedAnnotation,
            showUndoDelete = editorState.lastDeletedAnnotation != null,
            onEdit = { selectedAnnotation?.let(onTapAnnotation) },
            onDelete = {
                selectedAnnotation?.let { ann ->
                    selectedAnnotationId = null
                    onDeleteAnnotation(ann.id)
                }
            },
            onClearSelection = { selectedAnnotationId = null },
            onRestoreDeletedAnnotation = onRestoreDeletedAnnotation,
            onDismissDeletedUndo = onDismissDeletedUndo,
        )

        EditorToolDock(
            selectedTool = editorState.selectedTool,
            zoomScale = editorState.zoomScale,
            tier = tier,
            onSelectTool = onSelectTool,
            onCycleZoom = onCycleZoom,
            onOpenSignaturePad = onOpenSignaturePad,
        )
    }
}

@Composable
private fun EditorCanvasViewport(
    editorState: EditorUiState,
    signatures: List<SavedSignature>,
    stamps: List<CompanyStamp>,
    selectedAnnotationId: String?,
    onTapCanvas: (Float, Float) -> Unit,
    onTapAnnotation: (FormAnnotation) -> Unit,
    onMoveAnnotation: (FormAnnotation, Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
        modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        DocumentPageCanvas(
            editorState = editorState,
            signatures = signatures,
            stamps = stamps,
            selectedAnnotationId = selectedAnnotationId,
            onTapCanvas = onTapCanvas,
            onTapAnnotation = onTapAnnotation,
            onMoveAnnotation = onMoveAnnotation,
        )
    }
}

@Composable
private fun EditorContextualActionBar(
    selectedAnnotation: FormAnnotation?,
    showUndoDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClearSelection: () -> Unit,
    onRestoreDeletedAnnotation: () -> Unit,
    onDismissDeletedUndo: () -> Unit,
) {
    if (selectedAnnotation != null) {
        EditorSelectionActionBar(
            annotation = selectedAnnotation,
            onEdit = onEdit,
            onDelete = onDelete,
            onClearSelection = onClearSelection,
        )
    } else if (showUndoDelete) {
        EditorUndoDeleteBar(
            onUndo = onRestoreDeletedAnnotation,
            onDismiss = onDismissDeletedUndo,
        )
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    pageIndex: Int,
    pageCount: Int,
    tier: AppTier,
    isDetecting: Boolean,
    isExporting: Boolean,
    onBack: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onRunAutoFillVision: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.editor_cd_back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.editor_page_subtitle_format, pageIndex + 1, pageCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pageCount > 1) {
                    IconButton(onClick = onPrevPage, enabled = pageIndex > 0) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.editor_cd_prev_page),
                        )
                    }
                    IconButton(onClick = onNextPage, enabled = pageIndex < pageCount - 1) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.editor_cd_next_page),
                        )
                    }
                }
            }
            EditorTopActionRow(
                tier = tier,
                isDetecting = isDetecting,
                isExporting = isExporting,
                onRunAutoFillVision = onRunAutoFillVision,
                onExportPdf = onExportPdf,
            )
        }
    }
}

@Composable
private fun EditorTopActionRow(
    tier: AppTier,
    isDetecting: Boolean,
    isExporting: Boolean,
    onRunAutoFillVision: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onRunAutoFillVision,
            enabled = !isDetecting,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (isDetecting) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = highContrastBrassInk(),
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text =
                stringResource(
                    if (tier == AppTier.PRO) R.string.editor_btn_autofill_pro else R.string.editor_btn_autofill_free,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(
            onClick = onExportPdf,
            enabled = !isExporting,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Outlined.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.editor_btn_export_pdf), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DocumentPageCanvas(
    editorState: EditorUiState,
    signatures: List<SavedSignature>,
    stamps: List<CompanyStamp>,
    selectedAnnotationId: String?,
    onTapCanvas: (Float, Float) -> Unit,
    onTapAnnotation: (FormAnnotation) -> Unit,
    onMoveAnnotation: (FormAnnotation, Float, Float) -> Unit,
) {
    val bmp = editorState.currentPageBitmap
    val ratio =
        if (bmp != null && bmp.height > 0) {
            (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.55f, 1.4f)
        } else {
            612f / 792f
        }
    val baseWidthDp = (348f * editorState.zoomScale).dp
    val sigMap = signatures.associateBy { it.id }
    val stampMap = stamps.associateBy { it.id }
    val pageAnnotations = editorState.activeAnnotations.filter { it.pageIndex == editorState.currentPageIndex }

    Surface(
        modifier = Modifier.width(baseWidthDp).aspectRatio(ratio),
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        // Keep physical left-to-right PDF page coordinate space even in RTL locales.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(
                modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(editorState.selectedTool, editorState.currentPageIndex) {
                        detectTapGestures { offset ->
                            val xNorm = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val yNorm = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            onTapCanvas(xNorm, yNorm)
                        }
                    },
            ) {
                val density = LocalDensity.current
                val pageWpx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val pageHpx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription =
                        stringResource(
                            R.string.editor_cd_form_page,
                            editorState.currentPageIndex + 1,
                        ),
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (editorState.isRenderingPage) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                pageAnnotations.forEach { annotation ->
                    AnnotationOverlayItem(
                        annotation = annotation,
                        signature = annotation.signatureId?.let { sigMap[it] },
                        stamp = annotation.stampId?.let { stampMap[it] },
                        isSelected = annotation.id == selectedAnnotationId,
                        pageWpx = pageWpx,
                        pageHpx = pageHpx,
                        onTap = { onTapAnnotation(annotation) },
                        onMove = { dx, dy -> onMoveAnnotation(annotation, dx / pageWpx, dy / pageHpx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnotationOverlayItem(
    annotation: FormAnnotation,
    signature: SavedSignature?,
    stamp: CompanyStamp?,
    isSelected: Boolean,
    pageWpx: Float,
    pageHpx: Float,
    onTap: () -> Unit,
    onMove: (Float, Float) -> Unit,
) {
    val scaleAnim = remember(annotation.id) { Animatable(if (annotation.isAutoDetected) 0.84f else 0.94f) }
    LaunchedEffect(annotation.id) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        )
    }
    val currentOnMove by rememberUpdatedState(onMove)
    var dragOffset by remember(annotation.id) { mutableStateOf(Offset.Zero) }
    val safeXNorm = if (annotation.xNorm.isFinite()) annotation.xNorm else 0f
    val safeYNorm = if (annotation.yNorm.isFinite()) annotation.yNorm else 0f
    val xPx = (safeXNorm * pageWpx + dragOffset.x).roundToInt()
    val yPx = (safeYNorm * pageHpx + dragOffset.y).roundToInt()
    val widthDp = with(LocalDensity.current) { (annotation.widthNorm * pageWpx).toDp() }.coerceAtLeast(48.dp)
    val heightDp = with(LocalDensity.current) { (annotation.heightNorm * pageHpx).toDp() }.coerceAtLeast(48.dp)
    val inkColor = Color(annotation.inkColorHex)
    val borderColor by animateColorAsState(
        targetValue =
        when {
            isSelected -> MaterialTheme.colorScheme.primary
            annotation.isAutoDetected -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.75f)
            else -> inkColor.copy(alpha = 0.35f)
        },
        label = "annotationBorder",
    )

    val semanticLabel = annotationSemanticLabel(annotation)
    Box(
        modifier =
        Modifier
            .absoluteOffset { IntOffset(xPx, yPx) }
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .size(width = widthDp, height = heightDp)
            .semantics { contentDescription = semanticLabel }
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                alpha = scaleAnim.value.coerceIn(0.4f, 1f)
            }
            .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(4.dp))
            .background(
                color =
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                } else {
                    Color.White.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(4.dp),
            )
            .pointerInput(annotation.id) {
                detectDragGestures(
                    onDragEnd = {
                        val pending = dragOffset
                        if (pending != Offset.Zero) {
                            currentOnMove(pending.x, pending.y)
                        }
                        dragOffset = Offset.Zero
                    },
                    onDragCancel = { dragOffset = Offset.Zero },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount
                    },
                )
            }
            .clickable(onClick = onTap),
    ) {
        AnnotationOverlayContent(
            annotation = annotation,
            signature = signature,
            stamp = stamp,
            inkColor = inkColor,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun EditorSelectionActionBar(
    annotation: FormAnnotation,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClearSelection: () -> Unit,
) {
    val canEditText =
        annotation.type == FieldAnnotationType.TEXT || annotation.type == FieldAnnotationType.DATE
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = annotation.text.ifBlank { stringResource(annotation.type.displayLabelRes) }.take(28),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (canEditText) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_edit))
                }
            }
            TextButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_remove), color = MaterialTheme.colorScheme.error)
            }
            IconButton(onClick = onClearSelection) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.editor_cd_deselect))
            }
        }
    }
}

@Composable
private fun EditorUndoDeleteBar(
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.editor_annotation_removed),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onUndo) {
                Text(stringResource(R.string.action_undo), color = MaterialTheme.colorScheme.inversePrimary)
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_dismiss),
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        }
    }
}

@Composable
private fun AnnotationOverlayContent(
    annotation: FormAnnotation,
    signature: SavedSignature?,
    stamp: CompanyStamp?,
    inkColor: Color,
    modifier: Modifier = Modifier,
) {
    when (annotation.type) {
        FieldAnnotationType.TEXT,
        FieldAnnotationType.DATE,
        ->
            Text(
                text = annotation.text,
                color = inkColor,
                fontSize = annotation.fontSizeSp.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
        FieldAnnotationType.CHECKMARK ->
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = stringResource(R.string.ann_type_checkmark),
                tint = inkColor,
                modifier = modifier.size(20.dp),
            )
        FieldAnnotationType.CROSS ->
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.ann_type_cross),
                tint = inkColor,
                modifier = modifier.size(20.dp),
            )
        FieldAnnotationType.SIGNATURE,
        FieldAnnotationType.INITIALS,
        ->
            if (signature != null) {
                VectorSignaturePreview(
                    signature = signature,
                    overrideInkColor = inkColor,
                    modifier = Modifier.fillMaxSize().padding(2.dp),
                )
            } else {
                Text(
                    text = annotation.text,
                    color = inkColor,
                    fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = modifier,
                )
            }
        FieldAnnotationType.STAMP ->
            if (stamp != null) {
                OfficialStampBadge(stamp = stamp, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    text = annotation.text,
                    color = inkColor,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = modifier,
                )
            }
    }
}

@Composable
private fun EditorToolDock(
    selectedTool: EditorTool,
    zoomScale: Float,
    tier: AppTier,
    onSelectTool: (EditorTool) -> Unit,
    onCycleZoom: () -> Unit,
    onOpenSignaturePad: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                )
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorTool.entries.forEach { tool ->
                val icon =
                    when (tool) {
                        EditorTool.TEXT -> Icons.Outlined.TextFields
                        EditorTool.CHECKMARK -> Icons.Outlined.Check
                        EditorTool.CROSS -> Icons.Outlined.Close
                        EditorTool.DATE -> Icons.Outlined.CalendarToday
                        EditorTool.SIGNATURE -> Icons.Outlined.Draw
                        EditorTool.INITIALS -> Icons.Outlined.EditNoteCompat
                        EditorTool.STAMP -> Icons.Outlined.Verified
                    }
                val toolLabel = stringResource(tool.labelRes)
                val label =
                    if (tool.requiresPro && tier != AppTier.PRO) {
                        stringResource(R.string.editor_tool_pro_format, toolLabel)
                    } else {
                        toolLabel
                    }
                FilterChip(
                    selected = selectedTool == tool,
                    onClick = { onSelectTool(tool) },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(label) },
                )
            }
            OutlinedButton(onClick = onOpenSignaturePad) {
                Text(stringResource(R.string.editor_btn_draw_sig))
            }
            OutlinedButton(onClick = onCycleZoom) {
                Icon(Icons.Outlined.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.editor_zoom_format, zoomScale),
                    style = TabularSpecTextStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                )
            }
        }
    }
}

private val Icons.Outlined.EditNoteCompat
    get() = Icons.Outlined.Draw

@Composable
private fun annotationSemanticLabel(annotation: FormAnnotation): String {
    val typeLabel = stringResource(annotation.type.displayLabelRes)
    val cleanText = annotation.text.trim()
    return if (cleanText.isNotEmpty()) {
        stringResource(R.string.editor_annotation_cd_format, typeLabel, cleanText)
    } else {
        typeLabel
    }
}
