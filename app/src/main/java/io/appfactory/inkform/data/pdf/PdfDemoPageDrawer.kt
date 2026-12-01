package io.appfactory.inkform.data.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import io.appfactory.inkform.domain.demo.DemoElementKind
import io.appfactory.inkform.domain.demo.DemoFormElement
import io.appfactory.inkform.domain.demo.DemoFormPage
import io.appfactory.inkform.domain.demo.DemoFormTemplate

private data class ElementDrawSpec(
    val canvas: Canvas,
    val label: String,
    val bounds: RectF,
    val pageW: Float,
)

/**
 * Draws realistic paper-form Demo Form sheets onto Android Canvas / PdfDocument pages.
 */
object PdfDemoPageDrawer {
    fun drawDemoFormPage(
        canvas: Canvas,
        template: DemoFormTemplate,
        page: DemoFormPage,
        pageBounds: RectF,
    ) {
        val pageW = pageBounds.width()
        val pageH = pageBounds.height()
        canvas.drawColor(Color.rgb(252, 250, 246))
        drawPageFrame(canvas, template, page.pageIndex + 1, pageBounds)
        for (el in page.elements) {
            val bounds =
                RectF(
                    el.leftNorm * pageW,
                    el.topNorm * pageH,
                    el.rightNorm * pageW,
                    el.bottomNorm * pageH,
                )
            drawElement(ElementDrawSpec(canvas, el.label, bounds, pageW), el)
        }
    }

    private fun drawElement(
        spec: ElementDrawSpec,
        el: DemoFormElement,
    ) {
        when (el.kind) {
            DemoElementKind.HEADER -> drawHeader(spec)
            DemoElementKind.SUBHEADER -> drawSubheader(spec)
            DemoElementKind.PARAGRAPH -> drawParagraph(spec)
            DemoElementKind.TEXT_LINE -> drawUnderlineField(spec)
            DemoElementKind.BOX_FIELD -> drawBoxField(spec)
            DemoElementKind.CHECKBOX -> drawCheckboxField(spec)
            DemoElementKind.SIGNATURE_LINE -> drawSignatureLine(spec)
        }
    }

    private fun drawPageFrame(
        canvas: Canvas,
        template: DemoFormTemplate,
        pageNumber: Int,
        pageBounds: RectF,
    ) {
        val pageW = pageBounds.width()
        val pageH = pageBounds.height()
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(210, 202, 186)
                style = Paint.Style.STROKE
                strokeWidth = (pageW * 0.002f).coerceAtLeast(1f)
            }
        canvas.drawRect(pageW * 0.05f, pageH * 0.045f, pageW * 0.95f, pageH * 0.955f, borderPaint)

        val metaPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(92, 99, 110)
                textSize = (pageW * 0.016f).coerceIn(8f, 15f)
                typeface = Typeface.MONOSPACE
            }
        canvas.drawText(
            "${template.category.uppercase()} • FORM ${template.id.uppercase()}",
            pageW * 0.08f,
            pageH * 0.082f,
            metaPaint,
        )
        val pageLabel = "PAGE $pageNumber / ${template.pages.size}"
        val labelW = metaPaint.measureText(pageLabel)
        canvas.drawText(pageLabel, pageW * 0.92f - labelW, pageH * 0.082f, metaPaint)
    }

    private fun drawHeader(spec: ElementDrawSpec) {
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(29, 53, 87)
                textSize = (spec.pageW * 0.027f).coerceIn(13f, 26f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
        val linePaint =
            Paint().apply {
                color = Color.rgb(181, 131, 42)
                strokeWidth = (spec.pageW * 0.003f).coerceAtLeast(1.5f)
            }
        val y = spec.bounds.top + titlePaint.textSize
        spec.canvas.drawText(spec.label, spec.bounds.left, y, titlePaint)
        spec.canvas.drawLine(spec.bounds.left, y + 8f, spec.bounds.right, y + 8f, linePaint)
    }

    private fun drawSubheader(spec: ElementDrawSpec) {
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(29, 53, 87)
                textSize = (spec.pageW * 0.021f).coerceIn(10f, 20f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val rule =
            Paint().apply {
                color = Color.rgb(203, 196, 182)
                strokeWidth = 1.2f
            }
        val y = spec.bounds.top + paint.textSize
        spec.canvas.drawText(spec.label, spec.bounds.left, y, paint)
        spec.canvas.drawLine(spec.bounds.left, y + 6f, spec.bounds.right, y + 6f, rule)
    }

    private fun drawParagraph(spec: ElementDrawSpec) {
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(74, 82, 92)
                textSize = (spec.pageW * 0.017f).coerceIn(8.5f, 16f)
                typeface = Typeface.SANS_SERIF
            }
        val maxWidth = spec.bounds.width()
        var y = spec.bounds.top + paint.textSize
        var currentLine = StringBuilder()
        for (word in spec.label.split(" ")) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = StringBuilder(candidate)
            } else {
                spec.canvas.drawText(currentLine.toString(), spec.bounds.left, y, paint)
                y += paint.textSize * 1.35f
                currentLine = StringBuilder(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            spec.canvas.drawText(currentLine.toString(), spec.bounds.left, y, paint)
        }
    }

    private fun drawUnderlineField(spec: ElementDrawSpec) {
        val labelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(66, 73, 84)
                textSize = (spec.pageW * 0.016f).coerceIn(8f, 15f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val linePaint =
            Paint().apply {
                color = Color.rgb(44, 52, 64)
                strokeWidth = (spec.pageW * 0.0022f).coerceAtLeast(1.2f)
            }
        spec.canvas.drawText(spec.label, spec.bounds.left, spec.bounds.top + labelPaint.textSize * 0.9f, labelPaint)
        spec.canvas.drawLine(spec.bounds.left, spec.bounds.bottom, spec.bounds.right, spec.bounds.bottom, linePaint)
    }

    private fun drawBoxField(spec: ElementDrawSpec) {
        val labelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(66, 73, 84)
                textSize = (spec.pageW * 0.0155f).coerceIn(8f, 14f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val boxPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(68, 76, 88)
                style = Paint.Style.STROKE
                strokeWidth = (spec.pageW * 0.002f).coerceAtLeast(1.1f)
            }
        val boxTop = spec.bounds.top + labelPaint.textSize * 1.15f
        spec.canvas.drawText(spec.label, spec.bounds.left, spec.bounds.top + labelPaint.textSize * 0.9f, labelPaint)
        spec.canvas.drawRect(spec.bounds.left, boxTop, spec.bounds.right, spec.bounds.bottom, boxPaint)
    }

    private fun drawCheckboxField(spec: ElementDrawSpec) {
        val size = spec.bounds.height().coerceIn(spec.pageW * 0.022f, spec.pageW * 0.036f)
        val boxTop = spec.bounds.top + (spec.bounds.height() - size) * 0.5f
        val boxPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(38, 45, 56)
                style = Paint.Style.STROKE
                strokeWidth = (spec.pageW * 0.0024f).coerceAtLeast(1.3f)
            }
        val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(32, 38, 46)
                textSize = (spec.pageW * 0.0175f).coerceIn(9f, 16f)
            }
        spec.canvas.drawRect(spec.bounds.left, boxTop, spec.bounds.left + size, boxTop + size, boxPaint)
        spec.canvas.drawText(
            spec.label,
            spec.bounds.left + size + spec.pageW * 0.014f,
            boxTop + size * 0.82f,
            textPaint,
        )
    }

    private fun drawSignatureLine(spec: ElementDrawSpec) {
        val linePaint =
            Paint().apply {
                color = Color.rgb(29, 53, 87)
                strokeWidth = (spec.pageW * 0.0024f).coerceAtLeast(1.4f)
            }
        val hintPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(78, 85, 97)
                textSize = (spec.pageW * 0.0155f).coerceIn(8f, 14f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
        spec.canvas.drawLine(spec.bounds.left, spec.bounds.bottom, spec.bounds.right, spec.bounds.bottom, linePaint)
        spec.canvas.drawText(
            "X  ${spec.label}",
            spec.bounds.left,
            spec.bounds.bottom + hintPaint.textSize * 1.15f,
            hintPaint,
        )
    }
}

object PdfBitmapFallback {
    fun createBlankFallbackBitmap(targetWidthPx: Int): Bitmap {
        val fallbackH = ((targetWidthPx * 792) / 612).coerceAtLeast(640)
        return Bitmap.createBitmap(targetWidthPx, fallbackH, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.rgb(252, 250, 246))
        }
    }

    fun isUniformBlankBitmap(bitmap: Bitmap): Boolean {
        val sampleX = bitmap.width / 2
        val sampleY = bitmap.height / 2
        val topLeft = bitmap.getPixel(4.coerceAtMost(bitmap.width - 1), 4.coerceAtMost(bitmap.height - 1))
        val center = bitmap.getPixel(sampleX, sampleY)
        val bottom = bitmap.getPixel(sampleX, (bitmap.height * 0.7f).toInt().coerceAtMost(bitmap.height - 1))
        return topLeft == center && center == bottom
    }
}
