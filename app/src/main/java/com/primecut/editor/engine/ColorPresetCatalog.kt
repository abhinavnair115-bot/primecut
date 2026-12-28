package com.primecut.editor.engine

import android.graphics.ColorMatrix
import com.primecut.editor.model.ColorGrade

data class FilterPreset(
    val id: String,
    val name: String,
    val grade: ColorGrade
)

object ColorPresetCatalog {
    val presets: List<FilterPreset> = listOf(
        FilterPreset("neutral", "Original", ColorGrade()),
        FilterPreset("teal_orange", "Teal & Orange", ColorGrade(presetId = "teal_orange", contrast = 1.16f, saturation = 1.2f, temperature = 0.14f, tint = -0.06f, vignette = 0.22f)),
        FilterPreset("kodak_portra", "Kodak Portra", ColorGrade(presetId = "kodak_portra", exposure = 0.08f, contrast = 1.06f, saturation = 1.12f, temperature = 0.18f, grain = 0.15f)),
        FilterPreset("fuji_velvia", "Fuji Velvia", ColorGrade(presetId = "fuji_velvia", contrast = 1.22f, saturation = 1.42f, tint = 0.05f)),
        FilterPreset("noir", "Noir B&W", ColorGrade(presetId = "noir", contrast = 1.35f, saturation = 0f, vignette = 0.42f, grain = 0.28f)),
        FilterPreset("moody_forest", "Moody Forest", ColorGrade(presetId = "moody_forest", exposure = -0.08f, contrast = 1.18f, saturation = 0.78f, temperature = -0.14f, tint = -0.08f, vignette = 0.35f)),
        FilterPreset("cyberpunk", "Cyberpunk", ColorGrade(presetId = "cyberpunk", contrast = 1.25f, saturation = 1.45f, temperature = -0.25f, tint = 0.22f)),
        FilterPreset("warm_golden", "Golden Hour", ColorGrade(presetId = "warm_golden", exposure = 0.10f, contrast = 1.08f, saturation = 1.20f, temperature = 0.32f, vignette = 0.15f)),
        FilterPreset("cold_steel", "Cold Steel", ColorGrade(presetId = "cold_steel", contrast = 1.15f, saturation = 0.72f, temperature = -0.28f)),
        FilterPreset("pastel", "Pastel Film", ColorGrade(presetId = "pastel", exposure = 0.12f, contrast = 0.88f, saturation = 0.85f, temperature = 0.08f, grain = 0.12f)),
        FilterPreset("vhs", "Vintage VHS", ColorGrade(presetId = "vhs", contrast = 1.12f, saturation = 0.90f, tint = 0.10f, grain = 0.45f, vignette = 0.35f)),
        FilterPreset("bleach", "Bleach Bypass", ColorGrade(presetId = "bleach", contrast = 1.42f, saturation = 0.48f, exposure = -0.04f)),
        FilterPreset("high_contrast", "Studio Punch", ColorGrade(presetId = "high_contrast", contrast = 1.28f, saturation = 1.18f, exposure = 0.04f)),
        FilterPreset("dreamy", "Dreamy Glow", ColorGrade(presetId = "dreamy", exposure = 0.14f, contrast = 0.92f, saturation = 1.08f, blur = 1.5f))
    )

    /**
     * Converts ColorGrade sliders + tone curve midpoint into a 4x5 Android ColorMatrix.
     */
    fun toColorMatrix(g: ColorGrade): ColorMatrix {
        val out = ColorMatrix()

        // 1. Saturation
        val sat = ColorMatrix()
        sat.setSaturation(g.saturation.coerceIn(0f, 2.5f))
        out.postConcat(sat)

        // 2. Contrast + exposure + midtone curve lift
        val c = g.contrast.coerceIn(0.2f, 2.2f)
        val curveShift = (g.curveMid - 0.5f) * 90f
        val expShift = g.exposure * 75f + curveShift
        val t = (1f - c) * 128f + expShift
        val contrastMat = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        out.postConcat(contrastMat)

        // 3. Temperature (warm red/blue) & Tint (green/magenta)
        val temp = g.temperature * 36f
        val tint = g.tint * 30f
        val wbMat = ColorMatrix(
            floatArrayOf(
                1f, 0f, 0f, 0f, temp,
                0f, 1f, 0f, 0f, -tint,
                0f, 0f, 1f, 0f, -temp,
                0f, 0f, 0f, 1f, 0f
            )
        )
        out.postConcat(wbMat)
        return out
    }
}
