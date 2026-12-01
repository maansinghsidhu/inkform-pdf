package io.appfactory.inkform.domain.signature

import io.appfactory.inkform.domain.model.SignatureStroke
import io.appfactory.inkform.domain.model.StrokePoint
import kotlin.math.hypot

data class QuadraticSegment(
    val startX: Float,
    val startY: Float,
    val controlX: Float,
    val controlY: Float,
    val endX: Float,
    val endY: Float,
    val strokeWidthPx: Float,
)

/**
 * Converts raw pointer strokes into smooth velocity-modulated fountain-pen Bézier segments.
 * Pure Kotlin so both Jetpack Compose Canvas and Android PdfDocument rendering share identical ink curves.
 */
object BezierSignatureSmoother {
    fun buildSegments(
        stroke: SignatureStroke,
        widthPx: Float,
        heightPx: Float,
        baseStrokePx: Float,
    ): List<QuadraticSegment> {
        val pts = stroke.points
        if (pts.isEmpty() || widthPx <= 0f || heightPx <= 0f) return emptyList()
        return if (pts.size == 1) {
            val px = pts[0].xNorm * widthPx
            val py = pts[0].yNorm * heightPx
            listOf(
                QuadraticSegment(
                    startX = px,
                    startY = py,
                    controlX = px + 0.5f,
                    controlY = py + 0.5f,
                    endX = px + 1f,
                    endY = py,
                    strokeWidthPx = baseStrokePx * 1.1f,
                ),
            )
        } else {
            buildMultiPointSegments(pts, widthPx, heightPx, baseStrokePx)
        }
    }

    private fun buildMultiPointSegments(
        pts: List<StrokePoint>,
        widthPx: Float,
        heightPx: Float,
        baseStrokePx: Float,
    ): List<QuadraticSegment> {
        val segments = mutableListOf<QuadraticSegment>()
        var prevX = pts[0].xNorm * widthPx
        var prevY = pts[0].yNorm * heightPx
        var prevMidX = prevX
        var prevMidY = prevY

        for (i in 1 until pts.size) {
            val cur = pts[i]
            val curX = cur.xNorm * widthPx
            val curY = cur.yNorm * heightPx
            val midX = (prevX + curX) * 0.5f
            val midY = (prevY + curY) * 0.5f
            val dist = hypot(curX - prevX, curY - prevY)
            val widthFactor = computeNibWidthFactor(dist = dist, pressure = cur.pressure)
            segments +=
                QuadraticSegment(
                    startX = prevMidX,
                    startY = prevMidY,
                    controlX = prevX,
                    controlY = prevY,
                    endX = midX,
                    endY = midY,
                    strokeWidthPx = (baseStrokePx * widthFactor).coerceIn(baseStrokePx * 0.55f, baseStrokePx * 1.35f),
                )
            prevX = curX
            prevY = curY
            prevMidX = midX
            prevMidY = midY
        }

        val last = pts.last()
        val lastX = last.xNorm * widthPx
        val lastY = last.yNorm * heightPx
        segments +=
            QuadraticSegment(
                startX = prevMidX,
                startY = prevMidY,
                controlX = (prevMidX + lastX) * 0.5f,
                controlY = (prevMidY + lastY) * 0.5f,
                endX = lastX,
                endY = lastY,
                strokeWidthPx = baseStrokePx * 0.9f,
            )
        return segments
    }

    fun normalizeStroke(
        points: List<StrokePoint>,
        minSamplesDist: Float = 0.004f,
    ): List<StrokePoint> {
        if (points.size <= 2) return points
        val thinned = ArrayList<StrokePoint>(points.size)
        thinned += points.first()
        for (i in 1 until points.size - 1) {
            val prev = thinned.last()
            val cur = points[i]
            val d = hypot(cur.xNorm - prev.xNorm, cur.yNorm - prev.yNorm)
            if (d >= minSamplesDist) {
                thinned += cur
            }
        }
        thinned += points.last()
        return thinned
    }

    private fun computeNibWidthFactor(
        dist: Float,
        pressure: Float,
    ): Float {
        // Slower strokes deposit slightly richer fountain ink; rapid flicks taper cleanly.
        val velocityTaper = (1.18f - (dist / 42f)).coerceIn(0.62f, 1.18f)
        val pressureBoost = (0.85f + pressure * 0.35f).coerceIn(0.8f, 1.2f)
        return velocityTaper * pressureBoost
    }
}
