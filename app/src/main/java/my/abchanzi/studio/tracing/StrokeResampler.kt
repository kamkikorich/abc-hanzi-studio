package my.abchanzi.studio.tracing

import kotlin.math.ceil

data class ResampledStroke(
    val originalPoints: List<Point2D>,
    val checkpoints: List<Point2D>,
    val totalLength: Float,
    val isShortStroke: Boolean
) {
    fun minDistanceToPolyline(p: Point2D): Float {
        if (checkpoints.isEmpty()) return Float.MAX_VALUE
        if (checkpoints.size == 1) return p.distanceTo(checkpoints[0])
        var best = Float.MAX_VALUE
        for (i in 0 until checkpoints.lastIndex) {
            val d = Point2D.distanceToSegment(p, checkpoints[i], checkpoints[i + 1])
            if (d < best) best = d
        }
        return best
    }
}

object StrokeResampler {
    const val GRID_SIZE = 1000f
    const val HANZI_RAW_SIZE = 1024f
    const val HANZI_Y_OFFSET = 900f
    const val DEFAULT_SPACING = 30f
    const val SHORT_STROKE_THRESHOLD = 80f

    /**
     * Exact PRD Section 6 transformation from hanzi-writer-data (1024x1024, inverted Y)
     * into the unified 1000x1000 top-left-origin grid.
     */
    fun convertHanziPoint(x: Float, y: Float): Point2D {
        val scale = GRID_SIZE / HANZI_RAW_SIZE
        return Point2D(
            x = x * scale,
            y = (HANZI_Y_OFFSET - y) * scale
        )
    }

    fun polylineLength(points: List<Point2D>): Float {
        if (points.size < 2) return 0f
        var length = 0f
        for (i in 0 until points.lastIndex) {
            length += points[i].distanceTo(points[i + 1])
        }
        return length
    }

    /**
     * Resamples a stroke polyline into evenly spaced checkpoints (~30 units apart).
     * Strokes shorter than 80 units (e.g. dots on i and j) are marked as short strokes.
     */
    fun resample(
        points: List<Point2D>,
        spacing: Float = DEFAULT_SPACING
    ): ResampledStroke {
        require(points.isNotEmpty()) { "Stroke must contain at least one point" }
        val cleaned = buildList {
            add(points.first())
            for (i in 1 until points.size) {
                if (points[i].distanceTo(last()) > 0.01f) {
                    add(points[i])
                }
            }
        }
        val totalLen = polylineLength(cleaned)
        if (totalLen < SHORT_STROKE_THRESHOLD || cleaned.size == 1) {
            val anchor = if (cleaned.size == 1) {
                cleaned[0]
            } else {
                Point2D(
                    x = cleaned.map { it.x }.average().toFloat(),
                    y = cleaned.map { it.y }.average().toFloat()
                )
            }
            return ResampledStroke(
                originalPoints = cleaned,
                checkpoints = listOf(anchor),
                totalLength = totalLen,
                isShortStroke = true
            )
        }

        val segmentCount = ceil(totalLen / spacing).toInt().coerceAtLeast(1)
        val step = totalLen / segmentCount
        val checkpoints = ArrayList<Point2D>(segmentCount + 1)
        checkpoints.add(cleaned.first())

        var segIndex = 0
        var distAlongSeg = 0f
        var nextTarget = step

        while (checkpoints.size < segmentCount && segIndex < cleaned.lastIndex) {
            val a = cleaned[segIndex]
            val b = cleaned[segIndex + 1]
            val segLen = a.distanceTo(b)
            val remainingInSeg = segLen - distAlongSeg
            if (remainingInSeg >= nextTarget && segLen > 1e-5f) {
                distAlongSeg += nextTarget
                val t = (distAlongSeg / segLen).coerceIn(0f, 1f)
                checkpoints.add(a.lerp(b, t))
                nextTarget = step
            } else {
                nextTarget -= remainingInSeg
                segIndex++
                distAlongSeg = 0f
            }
        }
        checkpoints.add(cleaned.last())

        return ResampledStroke(
            originalPoints = cleaned,
            checkpoints = checkpoints,
            totalLength = totalLen,
            isShortStroke = false
        )
    }
}
