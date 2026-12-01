package io.appfactory.inkform.data.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import io.appfactory.inkform.domain.model.CompanyStamp
import io.appfactory.inkform.domain.model.FieldAnnotationType
import io.appfactory.inkform.domain.model.FormAnnotation
import io.appfactory.inkform.domain.model.OfficialStampStyle
import io.appfactory.inkform.domain.model.SavedSignature
import io.appfactory.inkform.domain.signature.BezierSignatureSmoother

data class AnnotationPageContext(
    val canvas: Canvas,
    val pageW: Float,
    val pageH: Float,
    val signaturesById: Map<String, SavedSignature>,
    val stampsById: Map<String, CompanyStamp>,
)

/**
 * Flattens typed text, checkmarks, crosses, Bézier ink signatures, official stamps,
 * and SHA-256 audit seals onto PDF Canvas pages.
 */
object PdfAnnotationRenderer {
    fun drawAnnotationsOnPage(
        ctx: AnnotationPageContext,
        annotations: List<FormAnnotation>,
    ) {
        for (item in annotations) {
            val left = item.xNorm * ctx.pageW
            val top = item.yNorm * ctx.pageH
            val width = (item.widthNorm * ctx.pageW).coerceAtLeast(ctx.pageW * 0.03f)
            val height = (item.heightNorm * ctx.pageH).coerceAtLeast(ctx.pageH * 0.025f)
            val bounds = RectF(left, top, left + width, top + height)
            val inkColor = item.inkColorHex.toInt()
            drawSingleAnnotation(ctx, item, bounds, inkColor)
        }
    }

    fun drawAuditFooter(
        canvas: Canvas,
        footerText: String,
        pageW: Float,
        pageH: Float,
    ) {
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(43, 91, 78)
                textSize = (pageW * 0.015f).coerceIn(7.5f, 14f)
                typeface = Typeface.MONOSPACE
            }
        val rulePaint =
            Paint().apply {
                color = Color.rgb(219, 211, 194)
                strokeWidth = 1f
            }
        val y = pageH - (pageH * 0.025f)
        canvas.drawLine(pageW * 0.07f, y - 12f, pageW * 0.93f, y - 12f, rulePaint)
        canvas.drawText(footerText, pageW * 0.07f, y, paint)
    }

    private fun drawSingleAnnotation(
        ctx: AnnotationPageContext,
        item: FormAnnotation,
        bounds: RectF,
        inkColor: Int,
    ) {
        when (item.type) {
            FieldAnnotationType.TEXT,
            FieldAnnotationType.DATE,
            -> drawTextAnnotation(ctx.canvas, item, bounds, ctx.pageW, inkColor)
            FieldAnnotationType.CHECKMARK -> drawCheckmark(ctx.canvas, bounds, inkColor)
            FieldAnnotationType.CROSS -> drawCross(ctx.canvas, bounds, inkColor)
            FieldAnnotationType.SIGNATURE,
            FieldAnnotationType.INITIALS,
            -> {
                val sig = item.signatureId?.let { ctx.signaturesById[it] }
                if (sig != null) {
                    drawVectorSignature(ctx.canvas, sig, bounds, inkColor)
                } else if (item.text.isNotBlank()) {
                    drawCursiveFallback(ctx.canvas, item.text, bounds, ctx.pageW, inkColor)
                }
            }
            FieldAnnotationType.STAMP -> {
                val stamp =
                    item.stampId?.let { ctx.stampsById[it] }
                        ?: CompanyStamp(
                            id = "fallback",
                            title = item.text.ifBlank { "VERIFIED" },
                            subtitle = "INKFORM SEAL",
                            style = OfficialStampStyle.APPROVED_VERIFIED,
                            inkColorHex = item.inkColorHex,
                        )
                drawOfficialStamp(ctx.canvas, stamp, bounds, inkColor)
            }
        }
    }

    private fun drawTextAnnotation(
        canvas: Canvas,
        item: FormAnnotation,
        bounds: RectF,
        pageW: Float,
        inkColor: Int,
    ) {
        if (item.text.isBlank()) return
        val scaledSize = ((item.fontSizeSp / 13f) * (pageW * 0.020f)).coerceIn(9f, 24f)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = scaledSize
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        val baseline = bounds.top + (bounds.height() * 0.72f).coerceAtLeast(scaledSize)
        canvas.drawText(item.text, bounds.left + 4f, baseline, paint)
    }

    private fun drawCheckmark(
        canvas: Canvas,
        bounds: RectF,
        inkColor: Int,
    ) {
        val size = minOf(bounds.width(), bounds.height()).coerceAtLeast(14f)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                strokeWidth = (size * 0.14f).coerceIn(2f, 6f)
            }
        val path =
            Path().apply {
                moveTo(bounds.left + size * 0.16f, bounds.top + size * 0.54f)
                lineTo(bounds.left + size * 0.42f, bounds.top + size * 0.80f)
                lineTo(bounds.left + size * 0.86f, bounds.top + size * 0.22f)
            }
        canvas.drawPath(path, paint)
    }

    private fun drawCross(
        canvas: Canvas,
        bounds: RectF,
        inkColor: Int,
    ) {
        val size = minOf(bounds.width(), bounds.height()).coerceAtLeast(14f)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = (size * 0.14f).coerceIn(2f, 6f)
            }
        canvas.drawLine(
            bounds.left + size * 0.2f,
            bounds.top + size * 0.2f,
            bounds.left + size * 0.8f,
            bounds.top + size * 0.8f,
            paint,
        )
        canvas.drawLine(
            bounds.left + size * 0.8f,
            bounds.top + size * 0.2f,
            bounds.left + size * 0.2f,
            bounds.top + size * 0.8f,
            paint,
        )
    }

    private fun drawVectorSignature(
        canvas: Canvas,
        signature: SavedSignature,
        bounds: RectF,
        inkColor: Int,
    ) {
        val width = bounds.width()
        val height = bounds.height()
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        val baseStroke = (width * 0.018f).coerceIn(1.8f, 6f)
        canvas.save()
        canvas.translate(bounds.left, bounds.top)
        for (stroke in signature.strokes) {
            val segments = BezierSignatureSmoother.buildSegments(stroke, width, height, baseStroke)
            for (seg in segments) {
                paint.strokeWidth = seg.strokeWidthPx
                val path =
                    Path().apply {
                        moveTo(seg.startX, seg.startY)
                        quadTo(seg.controlX, seg.controlY, seg.endX, seg.endY)
                    }
                canvas.drawPath(path, paint)
            }
        }
        canvas.restore()
    }

    private fun drawCursiveFallback(
        canvas: Canvas,
        text: String,
        bounds: RectF,
        pageW: Float,
        inkColor: Int,
    ) {
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = (pageW * 0.026f).coerceIn(12f, 26f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
        canvas.drawText(text, bounds.left + 4f, bounds.top + bounds.height() * 0.72f, paint)
    }

    private fun drawOfficialStamp(
        canvas: Canvas,
        stamp: CompanyStamp,
        bounds: RectF,
        inkColor: Int,
    ) {
        val height = bounds.height()
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeWidth = (height * 0.055f).coerceIn(1.6f, 4f)
            }
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = (height * 0.28f).coerceIn(7f, 16f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        val subPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = (height * 0.18f).coerceIn(6f, 12f)
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
            }
        val radius = if (stamp.style == OfficialStampStyle.COMPANY_SEAL) height * 0.35f else 6f
        canvas.drawRoundRect(bounds, radius, radius, borderPaint)
        canvas.drawText(stamp.title.take(24), bounds.centerX(), bounds.centerY() - height * 0.04f, titlePaint)
        canvas.drawText(stamp.subtitle.take(28), bounds.centerX(), bounds.centerY() + height * 0.24f, subPaint)
    }
}
