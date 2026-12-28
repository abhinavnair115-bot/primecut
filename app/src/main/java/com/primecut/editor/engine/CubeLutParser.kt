package com.primecut.editor.engine

import kotlin.math.floor

/**
 * Spec-compliant standard .cube 3D LUT parser & trilinear interpolator.
 * Supports LUT_3D_SIZE 2..65, DOMAIN_MIN, DOMAIN_MAX, comments, and TITLE.
 * Enforces strict size & entry bounds so malformed uploads never OOM.
 */
data class CubeLut3D(
    val title: String,
    val size: Int,
    val domainMin: FloatArray,
    val domainMax: FloatArray,
    val data: FloatArray // length = size * size * size * 3 (RGB packed, R varies fastest)
) {
    fun sample(rIn: Float, gIn: Float, bIn: Float): FloatArray {
        val rN = ((rIn - domainMin[0]) / (domainMax[0] - domainMin[0]).coerceAtLeast(1e-6f)).coerceIn(0f, 1f)
        val gN = ((gIn - domainMin[1]) / (domainMax[1] - domainMin[1]).coerceAtLeast(1e-6f)).coerceIn(0f, 1f)
        val bN = ((bIn - domainMin[2]) / (domainMax[2] - domainMin[2]).coerceAtLeast(1e-6f)).coerceIn(0f, 1f)

        val maxIdx = (size - 1).toFloat()
        val rf = rN * maxIdx
        val gf = gN * maxIdx
        val bf = bN * maxIdx

        val r0 = floor(rf).toInt().coerceIn(0, size - 1)
        val g0 = floor(gf).toInt().coerceIn(0, size - 1)
        val b0 = floor(bf).toInt().coerceIn(0, size - 1)
        val r1 = (r0 + 1).coerceAtMost(size - 1)
        val g1 = (g0 + 1).coerceAtMost(size - 1)
        val b1 = (b0 + 1).coerceAtMost(size - 1)

        val dr = rf - r0
        val dg = gf - g0
        val db = bf - b0

        val out = FloatArray(3)
        for (c in 0..2) {
            val c000 = at(r0, g0, b0, c)
            val c100 = at(r1, g0, b0, c)
            val c010 = at(r0, g1, b0, c)
            val c110 = at(r1, g1, b0, c)
            val c001 = at(r0, g0, b1, c)
            val c101 = at(r1, g0, b1, c)
            val c011 = at(r0, g1, b1, c)
            val c111 = at(r1, g1, b1, c)

            val c00 = c000 + (c100 - c000) * dr
            val c10 = c010 + (c110 - c010) * dr
            val c01 = c001 + (c101 - c001) * dr
            val c11 = c011 + (c111 - c011) * dr
            val c0 = c00 + (c10 - c00) * dg
            val c1 = c01 + (c11 - c01) * dg
            out[c] = (c0 + (c1 - c0) * db).coerceIn(0f, 1f)
        }
        return out
    }

    private fun at(r: Int, g: Int, b: Int, c: Int): Float =
        data[((b * size + g) * size + r) * 3 + c]

    override fun equals(other: Any?): Boolean =
        this === other || (other is CubeLut3D && title == other.title && size == other.size && data.contentEquals(other.data))

    override fun hashCode(): Int = 31 * (31 * title.hashCode() + size) + data.contentHashCode()
}

object CubeLutParser {
    private const val MAX_FILE_CHARS = 16 * 1024 * 1024 // 16 MB safety ceiling

    fun parse(content: String, fallbackTitle: String = "Custom LUT"): CubeLut3D {
        require(content.length <= MAX_FILE_CHARS) { "LUT file exceeds 16 MB limit" }
        var title = fallbackTitle
        var size = -1
        var domainMin = floatArrayOf(0f, 0f, 0f)
        var domainMax = floatArrayOf(1f, 1f, 1f)
        val values = ArrayList<Float>()

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val upper = line.uppercase()
            when {
                upper.startsWith("TITLE") -> {
                    title = line.substringAfter(' ', fallbackTitle).trim().trim('"').ifBlank { fallbackTitle }.take(64)
                }
                upper.startsWith("LUT_3D_SIZE") -> {
                    size = line.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull()
                        ?: error("Invalid LUT_3D_SIZE")
                    require(size in 2..65) { "Unsupported LUT_3D_SIZE: $size (supported 2–65)" }
                }
                upper.startsWith("DOMAIN_MIN") -> {
                    val parts = line.split(Regex("\\s+"))
                    require(parts.size >= 4) { "Invalid DOMAIN_MIN" }
                    domainMin = floatArrayOf(parts[1].toFloat(), parts[2].toFloat(), parts[3].toFloat())
                }
                upper.startsWith("DOMAIN_MAX") -> {
                    val parts = line.split(Regex("\\s+"))
                    require(parts.size >= 4) { "Invalid DOMAIN_MAX" }
                    domainMax = floatArrayOf(parts[1].toFloat(), parts[2].toFloat(), parts[3].toFloat())
                }
                upper.startsWith("LUT_1D_SIZE") || upper.startsWith("LUT_1D_INPUT_RANGE") || upper.startsWith("LUT_3D_INPUT_RANGE") -> {
                    // Unsupported optional 1D header; skip cleanly unless no 3D table exists.
                }
                else -> {
                    val parts = line.split(Regex("\\s+"))
                    if (parts.size >= 3) {
                        val r = parts[0].toFloatOrNull() ?: continue
                        val g = parts[1].toFloatOrNull() ?: continue
                        val b = parts[2].toFloatOrNull() ?: continue
                        values.add(r)
                        values.add(g)
                        values.add(b)
                    }
                }
            }
        }

        require(size in 2..65) { "Missing LUT_3D_SIZE in .cube file" }
        val expected = size * size * size * 3
        require(values.size == expected) {
            "Expected $expected RGB values for size $size LUT, found ${values.size}"
        }
        return CubeLut3D(title, size, domainMin, domainMax, values.toFloatArray())
    }
}
