package io.appfactory.inkform.domain.vision

import io.appfactory.inkform.domain.demo.DemoElementKind
import io.appfactory.inkform.domain.demo.DemoFormCatalog
import io.appfactory.inkform.domain.demo.DemoFormElement
import io.appfactory.inkform.domain.model.AcroFormFieldHint
import io.appfactory.inkform.domain.model.DetectedFormField
import io.appfactory.inkform.domain.model.GeometricBlankCandidate
import io.appfactory.inkform.domain.model.GeometryKind
import io.appfactory.inkform.domain.model.IdentityProfile
import io.appfactory.inkform.domain.model.OcrPageObservation
import io.appfactory.inkform.domain.model.OcrTextBox
import io.appfactory.inkform.domain.model.ProfileFieldKey
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class FieldDetectionRequest(
    val pageIndex: Int,
    val ocrObservation: OcrPageObservation,
    val geometricCandidates: List<GeometricBlankCandidate>,
    val acroFormHints: List<AcroFormFieldHint>,
    val profile: IdentityProfile,
    val todayDateFormatted: String,
    val demoFormId: String? = null,
    val confidenceThreshold: Float = 0.60f,
)

/**
 * Pure-Kotlin Vision Auto-Field detector & semantic form-mapper.
 * Fuses PDF AcroForm widget hints, OCR text boxes, and open-source geometric blank-field
 * candidates (underlines, boxes, checkboxes, signature lines) to locate fillable fields
 * and pre-map them to the selected IdentityProfile.
 */
object FormFieldDetectionEngine {
    fun detectFields(request: FieldDetectionRequest): List<DetectedFormField> {
        val detected = mutableListOf<DetectedFormField>()
        detected += mapAcroFormHints(request)
        detected += extractDemoFields(request)
        detected +=
            request.geometricCandidates
                .filter { it.pageIndex == request.pageIndex }
                .mapIndexedNotNull { idx, blank -> matchBlankCandidate(idx, blank, request) }
        detected +=
            request.ocrObservation.boxes.mapIndexedNotNull { idx, box ->
                buildInlineOcrField(idx, box, request)
            }
        return DetectedFieldDeduplicator.deduplicate(detected)
    }

    private fun extractDemoFields(request: FieldDetectionRequest): List<DetectedFormField> {
        val demoPage =
            request.demoFormId
                ?.let { DemoFormCatalog.findById(it) }
                ?.pages
                ?.firstOrNull { it.pageIndex == request.pageIndex }
        return demoPage?.elements?.mapIndexedNotNull { idx, element ->
            buildDemoField(request.pageIndex, idx, element, request)
        }.orEmpty()
    }

    private fun buildDemoField(
        pageIndex: Int,
        index: Int,
        el: DemoFormElement,
        request: FieldDetectionRequest,
    ): DetectedFormField? {
        val key = el.semanticKey ?: return null
        val value = FieldLabelCatalog.resolveProfileValue(key, request.profile, request.todayDateFormatted)
        val kind =
            when (el.kind) {
                DemoElementKind.CHECKBOX -> GeometryKind.CHECKBOX
                DemoElementKind.SIGNATURE_LINE -> GeometryKind.SIGNATURE_LINE
                DemoElementKind.BOX_FIELD -> GeometryKind.BOX
                else -> GeometryKind.UNDERLINE
            }
        return DetectedFormField(
            id = "demo_${pageIndex}_$index",
            pageIndex = pageIndex,
            leftNorm = el.leftNorm,
            topNorm = el.topNorm,
            rightNorm = el.rightNorm,
            bottomNorm = el.bottomNorm,
            labelText = el.label,
            semanticKey = key,
            geometryKind = kind,
            suggestedValue = value,
            confidence = 0.95f,
            selectedForApply = value.isNotBlank() || key == ProfileFieldKey.SIGNATURE,
        )
    }

    private fun mapAcroFormHints(request: FieldDetectionRequest): List<DetectedFormField> = request.acroFormHints
        .filter { it.pageIndex == request.pageIndex }
        .mapIndexedNotNull { idx, hint ->
            val matched = FieldLabelCatalog.matchLabel(hint.fieldName)
            val key =
                when {
                    hint.fieldType == "Sig" -> ProfileFieldKey.SIGNATURE
                    matched != null -> matched.first
                    else -> null
                }
            val confidence = matched?.second ?: 0.90f
            if (key == null || confidence < request.confidenceThreshold) {
                null
            } else {
                val value =
                    FieldLabelCatalog.resolveProfileValue(key, request.profile, request.todayDateFormatted)
                DetectedFormField(
                    id = "acro_${request.pageIndex}_$idx",
                    pageIndex = request.pageIndex,
                    leftNorm = hint.leftNorm,
                    topNorm = hint.topNorm,
                    rightNorm = hint.rightNorm,
                    bottomNorm = hint.bottomNorm,
                    labelText = hint.fieldName,
                    semanticKey = key,
                    geometryKind = GeometryKind.ACROFORM_WIDGET,
                    suggestedValue = value,
                    confidence = confidence,
                    selectedForApply = value.isNotBlank() || key == ProfileFieldKey.SIGNATURE,
                )
            }
        }

    private fun matchBlankCandidate(
        idx: Int,
        blank: GeometricBlankCandidate,
        request: FieldDetectionRequest,
    ): DetectedFormField? {
        val nearestLabel = findNearestSemanticLabel(blank, request.ocrObservation.boxes)
        val key =
            when {
                nearestLabel != null -> nearestLabel.first
                blank.kind == GeometryKind.SIGNATURE_LINE -> ProfileFieldKey.SIGNATURE
                else -> null
            }
        val confidence =
            ((nearestLabel?.second ?: 0.78f) * 0.65f + blank.confidence * 0.35f).coerceIn(0f, 0.98f)
        return if (key == null || confidence < request.confidenceThreshold) {
            null
        } else {
            val value = FieldLabelCatalog.resolveProfileValue(key, request.profile, request.todayDateFormatted)
            DetectedFormField(
                id = "geom_${request.pageIndex}_$idx",
                pageIndex = request.pageIndex,
                leftNorm = blank.leftNorm,
                topNorm = blank.topNorm,
                rightNorm = blank.rightNorm,
                bottomNorm = blank.bottomNorm,
                labelText = nearestLabel?.third ?: key.displayLabel,
                semanticKey = key,
                geometryKind = blank.kind,
                suggestedValue = value,
                confidence = confidence,
                selectedForApply = value.isNotBlank() || key == ProfileFieldKey.SIGNATURE,
            )
        }
    }

    private fun buildInlineOcrField(
        idx: Int,
        box: OcrTextBox,
        request: FieldDetectionRequest,
    ): DetectedFormField? {
        val matched = FieldLabelCatalog.matchLabel(box.text)
        val combinedConf =
            matched?.let { (_, matchConf) -> (matchConf * 0.75f + box.confidence * 0.25f).coerceIn(0f, 0.96f) } ?: 0f
        return if (matched == null || combinedConf < request.confidenceThreshold) {
            null
        } else {
            val key = matched.first
            val value = FieldLabelCatalog.resolveProfileValue(key, request.profile, request.todayDateFormatted)
            val fieldLeft =
                when {
                    box.text.contains("_") -> {
                        val prefixRatio =
                            (box.text.indexOf('_').toFloat() / box.text.length.coerceAtLeast(1)).coerceIn(0f, 0.65f)
                        val boxW = (box.rightNorm - box.leftNorm).coerceAtLeast(0f)
                        (box.leftNorm + boxW * prefixRatio).coerceAtMost(0.75f)
                    }
                    box.rightNorm - box.leftNorm > 0.32f -> box.leftNorm
                    else -> (box.rightNorm + 0.015f).coerceAtMost(0.72f)
                }
            val fieldRight = max(fieldLeft + 0.24f, min(0.92f, box.rightNorm + 0.25f))
            DetectedFormField(
                id = "ocr_${request.pageIndex}_$idx",
                pageIndex = request.pageIndex,
                leftNorm = fieldLeft,
                topNorm = box.topNorm,
                rightNorm = fieldRight,
                bottomNorm = max(box.bottomNorm, box.topNorm + 0.042f),
                labelText = box.text,
                semanticKey = key,
                geometryKind =
                if (key == ProfileFieldKey.SIGNATURE) GeometryKind.SIGNATURE_LINE else GeometryKind.UNDERLINE,
                suggestedValue = value,
                confidence = combinedConf,
                selectedForApply = value.isNotBlank() || key == ProfileFieldKey.SIGNATURE,
            )
        }
    }

    private fun findNearestSemanticLabel(
        blank: GeometricBlankCandidate,
        ocrBoxes: List<OcrTextBox>,
    ): Triple<ProfileFieldKey, Float, String>? {
        var bestScore = Float.MAX_VALUE
        var bestMatch: Triple<ProfileFieldKey, Float, String>? = null
        val blankCenterY = (blank.topNorm + blank.bottomNorm) * 0.5f

        for (box in ocrBoxes) {
            val matched = FieldLabelCatalog.matchLabel(box.text) ?: continue
            val dy = abs(blankCenterY - (box.topNorm + box.bottomNorm) * 0.5f)
            val horizontalGap = computeLabelHorizontalGap(blank, box)
            if (isVerticallyNearLabel(blank, box, dy) && horizontalGap <= 0.35f) {
                val distScore = dy * 3.0f + horizontalGap
                if (distScore < bestScore) {
                    bestScore = distScore
                    bestMatch = Triple(matched.first, matched.second, box.text)
                }
            }
        }
        return bestMatch
    }

    private fun isVerticallyNearLabel(
        blank: GeometricBlankCandidate,
        box: OcrTextBox,
        dy: Float,
    ): Boolean {
        val isJustAbove = blank.topNorm >= box.topNorm - 0.01f && (blank.topNorm - box.bottomNorm) in -0.02f..0.05f
        val isJustBelow = box.topNorm >= blank.bottomNorm - 0.01f && (box.topNorm - blank.bottomNorm) <= 0.045f
        return dy <= 0.045f || isJustAbove || isJustBelow
    }

    private fun computeLabelHorizontalGap(
        blank: GeometricBlankCandidate,
        box: OcrTextBox,
    ): Float = when {
        blank.kind == GeometryKind.CHECKBOX && box.leftNorm >= blank.leftNorm ->
            abs(box.leftNorm - blank.rightNorm)
        box.rightNorm <= blank.leftNorm + 0.08f -> abs(blank.leftNorm - box.rightNorm)
        else -> abs(box.leftNorm - blank.leftNorm)
    }
}

private object DetectedFieldDeduplicator {
    fun deduplicate(fields: List<DetectedFormField>): List<DetectedFormField> {
        val kept = mutableListOf<DetectedFormField>()
        for (candidate in fields.sortedByDescending { it.confidence }) {
            val duplicate =
                kept.any { existing ->
                    existing.pageIndex == candidate.pageIndex &&
                        (
                            fieldIou(existing, candidate) > 0.32f ||
                                (
                                    existing.semanticKey == candidate.semanticKey &&
                                        abs(existing.topNorm - candidate.topNorm) < 0.045f &&
                                        abs(existing.leftNorm - candidate.leftNorm) < 0.15f
                                    )
                            )
                }
            if (!duplicate) kept += candidate
        }
        return kept.sortedWith(compareBy({ it.pageIndex }, { it.topNorm }, { it.leftNorm }))
    }

    private fun fieldIou(
        a: DetectedFormField,
        b: DetectedFormField,
    ): Float {
        val ix1 = max(a.leftNorm, b.leftNorm)
        val iy1 = max(a.topNorm, b.topNorm)
        val ix2 = min(a.rightNorm, b.rightNorm)
        val iy2 = min(a.bottomNorm, b.bottomNorm)
        if (ix2 <= ix1 || iy2 <= iy1) return 0f
        val inter = (ix2 - ix1) * (iy2 - iy1)
        val areaA = (a.rightNorm - a.leftNorm) * (a.bottomNorm - a.topNorm)
        val areaB = (b.rightNorm - b.leftNorm) * (b.bottomNorm - b.topNorm)
        val union = areaA + areaB - inter
        return if (union > 0f) inter / union else 0f
    }
}
