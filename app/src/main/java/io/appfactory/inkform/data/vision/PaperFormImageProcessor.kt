package io.appfactory.inkform.data.vision

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import io.appfactory.inkform.domain.model.PaperCleanupMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Offline paper-form auto-crop and shadow-removal processor.
 * Removes uneven phone shadows via local background illumination normalization
 * and trims dark surrounding desk borders before saving or OCR scanning.
 */
object PaperFormImageProcessor {
    private const val MAX_WORKING_SIDE = 1440

    suspend fun cleanPaperScan(
        source: Bitmap,
        mode: PaperCleanupMode = PaperCleanupMode.VELLUM_CLEAN,
    ): Bitmap = withContext(Dispatchers.Default) {
        val bounded = downscaleIfNeeded(source)
        val cropped = autoCropDeskBorder(bounded)
        if (bounded !== source && bounded !== cropped) {
            bounded.recycle()
        }
        if (mode == PaperCleanupMode.ORIGINAL_COLOR) {
            return@withContext cropped
        }
        val cleaned = normalizeIllumination(cropped, highContrastBw = mode == PaperCleanupMode.HIGH_CONTRAST_INK)
        if (cropped !== source) {
            cropped.recycle()
        }
        cleaned
    }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = max(bitmap.width, bitmap.height)
        if (maxDim <= MAX_WORKING_SIDE) return bitmap
        val scale = MAX_WORKING_SIDE.toFloat() / maxDim
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun autoCropDeskBorder(bitmap: Bitmap): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 64 || h < 64) return bitmap.copy(Bitmap.Config.ARGB_8888, false)

        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val rowBrightRatio = FloatArray(h)
        val colBrightCounts = IntArray(w)

        for (y in 0 until h) {
            var bright = 0
            val offset = y * w
            for (x in 0 until w) {
                val px = pixels[offset + x]
                val luma = (Color.red(px) * 30 + Color.green(px) * 59 + Color.blue(px) * 11) / 100
                if (luma >= 128) {
                    bright++
                    colBrightCounts[x]++
                }
            }
            rowBrightRatio[y] = bright.toFloat() / w
        }

        val top = findFirstBrightBound(rowBrightRatio, 0.35f, forward = true) ?: 0
        val bottom = findFirstBrightBound(rowBrightRatio, 0.35f, forward = false) ?: (h - 1)
        val colBrightRatio = FloatArray(w) { x -> colBrightCounts[x].toFloat() / h }
        val left = findFirstBrightBound(colBrightRatio, 0.35f, forward = true) ?: 0
        val right = findFirstBrightBound(colBrightRatio, 0.35f, forward = false) ?: (w - 1)

        val cropW = right - left + 1
        val cropH = bottom - top + 1
        val validCrop = cropW >= (w * 0.55f) && cropH >= (h * 0.55f) && (cropW < w - 12 || cropH < h - 12)
        return if (validCrop) {
            Bitmap.createBitmap(bitmap, left, top, cropW, cropH)
        } else {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    private fun findFirstBrightBound(
        ratios: FloatArray,
        threshold: Float,
        forward: Boolean,
    ): Int? {
        val range = if (forward) ratios.indices else ratios.indices.reversed()
        return range.firstOrNull { ratios[it] >= threshold }
    }

    private fun normalizeIllumination(
        bitmap: Bitmap,
        highContrastBw: Boolean,
    ): Bitmap {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val gridW = (w / 12).coerceIn(8, 120)
        val gridH = (h / 12).coerceIn(8, 160)
        val bgMap = estimateLocalBackground(pixels, w, h, gridW, gridH)

        val out = IntArray(w * h)
        for (y in 0 until h) {
            val gy = min((y * gridH) / h, gridH - 1)
            val rowOffset = y * w
            val bgRow = gy * gridW
            for (x in 0 until w) {
                val gx = min((x * gridW) / w, gridW - 1)
                val bgLuma = bgMap[bgRow + gx].coerceAtLeast(60)
                out[rowOffset + x] = transformCleanPixel(pixels[rowOffset + x], bgLuma, highContrastBw)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun transformCleanPixel(
        px: Int,
        bgLuma: Int,
        highContrastBw: Boolean,
    ): Int {
        val r = Color.red(px)
        val g = Color.green(px)
        val b = Color.blue(px)
        val luma = (r * 30 + g * 59 + b * 11) / 100
        val ratio = luma.toFloat() / bgLuma.toFloat()
        return if (highContrastBw) {
            val ink = ((ratio - 0.56f) / 0.34f).coerceIn(0f, 1f)
            val v = (ink * 255f).toInt()
            Color.rgb(v, v, v)
        } else {
            val lift = (250f / bgLuma.toFloat()).coerceIn(0.95f, 2.2f)
            val nr = (r * lift).toInt().coerceIn(0, 251)
            val ng = (g * lift).toInt().coerceIn(0, 249)
            val nb = (b * lift).toInt().coerceIn(0, 244)
            if (ratio >= 0.88f) Color.rgb(max(nr, 247), max(ng, 244), max(nb, 236)) else Color.rgb(nr, ng, nb)
        }
    }

    private fun estimateLocalBackground(
        pixels: IntArray,
        w: Int,
        h: Int,
        gridW: Int,
        gridH: Int,
    ): IntArray {
        val maxGrid = IntArray(gridW * gridH)
        val cellW = max(1, w / gridW)
        val cellH = max(1, h / gridH)
        for (gy in 0 until gridH) {
            val startY = gy * cellH
            val endY = min(h, startY + cellH)
            for (gx in 0 until gridW) {
                val startX = gx * cellW
                val endX = min(w, startX + cellW)
                maxGrid[gy * gridW + gx] = sampleCellPeakLuma(pixels, w, Rect(startX, startY, endX, endY))
            }
        }
        return maxGrid
    }

    private fun sampleCellPeakLuma(
        pixels: IntArray,
        w: Int,
        cellRect: Rect,
    ): Int {
        var peakLuma = 128
        for (y in cellRect.top until cellRect.bottom step 2) {
            val off = y * w
            for (x in cellRect.left until cellRect.right step 2) {
                val px = pixels[off + x]
                val luma = (Color.red(px) * 30 + Color.green(px) * 59 + Color.blue(px) * 11) / 100
                if (luma > peakLuma) peakLuma = luma
            }
        }
        return peakLuma
    }
}
