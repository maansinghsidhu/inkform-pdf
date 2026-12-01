package io.appfactory.inkform.data.vision

import android.graphics.Bitmap
import android.graphics.Color
import io.appfactory.inkform.domain.model.GeometricBlankCandidate
import io.appfactory.inkform.domain.model.GeometryKind
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 100% open-source pure-Kotlin geometric form-field detector.
 * Locates horizontal underlines, signature lines, hollow input boxes, and square checkboxes
 * directly from rendered PDF pages or scanned paper form bitmaps.
 */
object FormGeometryDetector {
    private const val SAMPLE_W = 480
    private const val SAMPLE_H = 640

    fun detectBlankFields(
        bitmap: Bitmap,
        pageIndex: Int,
    ): List<GeometricBlankCandidate> {
        if (bitmap.width < 16 || bitmap.height < 16) return emptyList()
        val scaled =
            if (bitmap.width == SAMPLE_W && bitmap.height == SAMPLE_H) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, SAMPLE_W, SAMPLE_H, true)
            }
        val binary = buildInkMask(scaled)
        if (scaled !== bitmap) scaled.recycle()
        val candidates = detectUnderlines(binary, pageIndex) + detectCheckboxes(binary, pageIndex)
        return deduplicate(candidates)
    }

    private fun buildInkMask(bitmap: Bitmap): BooleanArray {
        val pixels = IntArray(SAMPLE_W * SAMPLE_H)
        bitmap.getPixels(pixels, 0, SAMPLE_W, 0, 0, SAMPLE_W, SAMPLE_H)
        var lumaSum = 0L
        val lumas = IntArray(pixels.size)
        for (i in pixels.indices) {
            val px = pixels[i]
            val luma = (Color.red(px) * 30 + Color.green(px) * 59 + Color.blue(px) * 11) / 100
            lumas[i] = luma
            lumaSum += luma
        }
        val mean = (lumaSum / pixels.size.coerceAtLeast(1)).toInt()
        val threshold = (mean - 32).coerceIn(50, 210)
        return BooleanArray(pixels.size) { idx -> lumas[idx] < threshold }
    }

    private fun detectUnderlines(
        ink: BooleanArray,
        pageIndex: Int,
    ): List<GeometricBlankCandidate> {
        val found = mutableListOf<GeometricBlankCandidate>()
        for (y in 16 until SAMPLE_H - 12 step 2) {
            scanUnderlineRow(ink, y, pageIndex, found)
        }
        return found
    }

    private fun scanUnderlineRow(
        ink: BooleanArray,
        y: Int,
        pageIndex: Int,
        out: MutableList<GeometricBlankCandidate>,
    ) {
        val minLineLen = (SAMPLE_W * 0.14f).toInt()
        var x = 8
        while (x < SAMPLE_W - 8) {
            if (!ink[y * SAMPLE_W + x]) {
                x++
            } else {
                val startX = x
                while (x < SAMPLE_W - 8 && (ink[y * SAMPLE_W + x] || ink[(y + 1) * SAMPLE_W + x])) {
                    x++
                }
                val runLen = x - startX
                if (runLen >= minLineLen && hasBlankSpaceAbove(ink, startX, x, y)) {
                    out += buildUnderlineCandidate(startX, x, y, pageIndex)
                }
            }
        }
    }

    private fun buildUnderlineCandidate(
        startX: Int,
        endX: Int,
        y: Int,
        pageIndex: Int,
    ): GeometricBlankCandidate {
        val left = startX.toFloat() / SAMPLE_W
        val right = endX.toFloat() / SAMPLE_W
        val bottom = y.toFloat() / SAMPLE_H
        val top = ((y - 22).coerceAtLeast(0)).toFloat() / SAMPLE_H
        val kind =
            if (bottom >= 0.68f && (right - left) >= 0.25f) {
                GeometryKind.SIGNATURE_LINE
            } else {
                GeometryKind.UNDERLINE
            }
        return GeometricBlankCandidate(
            pageIndex = pageIndex,
            leftNorm = left,
            topNorm = top,
            rightNorm = right,
            bottomNorm = bottom,
            kind = kind,
            confidence = 0.84f,
        )
    }

    private fun hasBlankSpaceAbove(
        ink: BooleanArray,
        startX: Int,
        endX: Int,
        lineY: Int,
    ): Boolean {
        val topY = (lineY - 16).coerceAtLeast(0)
        val botY = (lineY - 3).coerceAtLeast(0)
        var total = 0
        var dark = 0
        for (y in topY until botY) {
            val rowOff = y * SAMPLE_W
            for (x in (startX + 4) until (endX - 4) step 2) {
                total++
                if (ink[rowOff + x]) dark++
            }
        }
        return total > 0 && (dark.toFloat() / total) < 0.10f
    }

    private fun detectCheckboxes(
        ink: BooleanArray,
        pageIndex: Int,
    ): List<GeometricBlankCandidate> {
        val boxes = mutableListOf<GeometricBlankCandidate>()
        for (y in 12 until SAMPLE_H - 28 step 3) {
            for (x in 10 until SAMPLE_W - 28 step 3) {
                measureCheckboxAt(ink, x, y, pageIndex)?.let { boxes += it }
            }
        }
        return boxes
    }

    private fun measureCheckboxAt(
        ink: BooleanArray,
        x: Int,
        y: Int,
        pageIndex: Int,
    ): GeometricBlankCandidate? {
        if (!ink[y * SAMPLE_W + x]) return null
        var endX = x
        while (endX < min(SAMPLE_W - 1, x + 30) && ink[y * SAMPLE_W + endX]) endX++
        val w = endX - x
        var endY = y
        while (endY < min(SAMPLE_H - 1, y + 30) && ink[endY * SAMPLE_W + x]) endY++
        val h = endY - y
        val validDims = w in 11..26 && h in 11..26 && abs(w - h) <= 5
        val isHollowBox =
            validDims &&
                ink[(y + h / 2) * SAMPLE_W + (endX - 1)] &&
                ink[(endY - 1) * SAMPLE_W + (x + w / 2)] &&
                !ink[(y + h / 2) * SAMPLE_W + (x + w / 2)]
        return if (!isHollowBox) {
            null
        } else {
            GeometricBlankCandidate(
                pageIndex = pageIndex,
                leftNorm = x.toFloat() / SAMPLE_W,
                topNorm = y.toFloat() / SAMPLE_H,
                rightNorm = endX.toFloat() / SAMPLE_W,
                bottomNorm = endY.toFloat() / SAMPLE_H,
                kind = GeometryKind.CHECKBOX,
                confidence = 0.88f,
            )
        }
    }

    private fun deduplicate(list: List<GeometricBlankCandidate>): List<GeometricBlankCandidate> {
        val kept = mutableListOf<GeometricBlankCandidate>()
        for (item in list.sortedByDescending { it.confidence }) {
            val overlaps =
                kept.any { existing ->
                    existing.pageIndex == item.pageIndex &&
                        iou(existing, item) > 0.35f ||
                        (abs(existing.topNorm - item.topNorm) < 0.02f && abs(existing.leftNorm - item.leftNorm) < 0.04f)
                }
            if (!overlaps) kept += item
        }
        return kept.take(36)
    }

    private fun iou(
        a: GeometricBlankCandidate,
        b: GeometricBlankCandidate,
    ): Float {
        val ix1 = max(a.leftNorm, b.leftNorm)
        val iy1 = max(a.topNorm, b.topNorm)
        val ix2 = min(a.rightNorm, b.rightNorm)
        val iy2 = min(a.bottomNorm, b.bottomNorm)
        if (ix2 <= ix1 || iy2 <= iy1) return 0f
        val inter = (ix2 - ix1) * (iy2 - iy1)
        val union =
            (a.rightNorm - a.leftNorm) * (a.bottomNorm - a.topNorm) +
                (b.rightNorm - b.leftNorm) * (b.bottomNorm - b.topNorm) - inter
        return if (union > 0f) inter / union else 0f
    }
}
