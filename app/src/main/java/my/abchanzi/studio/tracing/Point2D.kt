package my.abchanzi.studio.tracing

import kotlin.math.hypot

data class Point2D(val x: Float, val y: Float) {
    fun distanceTo(other: Point2D): Float = hypot(x - other.x, y - other.y)

    fun lerp(other: Point2D, t: Float): Point2D =
        Point2D(x + (other.x - x) * t, y + (other.y - y) * t)

    companion object {
        fun distanceToSegment(p: Point2D, a: Point2D, b: Point2D): Float {
            val abx = b.x - a.x
            val aby = b.y - a.y
            val lenSq = abx * abx + aby * aby
            if (lenSq <= 1e-6f) return p.distanceTo(a)
            val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
            val projX = a.x + t * abx
            val projY = a.y + t * aby
            return hypot(p.x - projX, p.y - projY)
        }
    }
}
