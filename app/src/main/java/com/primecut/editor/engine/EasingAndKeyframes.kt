package com.primecut.editor.engine

import com.primecut.editor.model.KeyframePoint
import com.primecut.editor.model.KeyframeProperty
import kotlin.math.abs

/**
 * Motion-graph cubic-bezier easing solver (Newton-Raphson) + keyframe evaluator.
 */
object EasingAndKeyframes {
    fun evaluateCubicBezier(x: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val tTarget = x.coerceIn(0f, 1f)
        if (tTarget == 0f || tTarget == 1f) return tTarget
        if (abs(x1 - y1) < 1e-4f && abs(x2 - y2) < 1e-4f) return tTarget

        var u = tTarget
        for (i in 0 until 8) {
            val curX = bezierCoord(u, x1, x2) - tTarget
            if (abs(curX) < 1e-5f) break
            val slope = bezierDerivative(u, x1, x2)
            if (abs(slope) < 1e-6f) break
            u = (u - curX / slope).coerceIn(0f, 1f)
        }
        return bezierCoord(u, y1, y2)
    }

    private fun bezierCoord(t: Float, p1: Float, p2: Float): Float {
        val inv = 1f - t
        return 3f * inv * inv * t * p1 + 3f * inv * t * t * p2 + t * t * t
    }

    private fun bezierDerivative(t: Float, p1: Float, p2: Float): Float {
        val inv = 1f - t
        return 3f * inv * inv * p1 + 6f * inv * t * (p2 - p1) + 3f * t * t * (1f - p2)
    }

    fun evaluateTrack(
        points: List<KeyframePoint>?,
        property: KeyframeProperty,
        timeMs: Long
    ): Float {
        if (points.isNullOrEmpty()) return property.defaultVal
        val sorted = points.sortedBy { it.timeMs }
        if (timeMs <= sorted.first().timeMs) return sorted.first().value
        if (timeMs >= sorted.last().timeMs) return sorted.last().value

        for (i in 0 until sorted.size - 1) {
            val a = sorted[i]
            val b = sorted[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val rawT = (timeMs - a.timeMs) / span
                val eased = evaluateCubicBezier(rawT, a.x1, a.y1, a.x2, a.y2)
                return a.value + (b.value - a.value) * eased
            }
        }
        return property.defaultVal
    }
}
