package com.primecut.editor.engine

import com.primecut.editor.model.AspectRatioPreset
import com.primecut.editor.model.ColorGrade
import com.primecut.editor.model.PrimeCutProject
import com.primecut.editor.model.PrimeCutTemplate
import com.primecut.editor.model.TextAnimation
import com.primecut.editor.model.TextOverlayClip
import com.primecut.editor.model.TransitionType
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Open, local-only JSON template importer/exporter + 6 clean built-in templates.
 * Zero NSFW community feed, zero cloud tracking, zero paywalls.
 */
object TemplateManager {
    private const val MAX_TEMPLATE_CHARS = 2 * 1024 * 1024

    val builtInTemplates: List<PrimeCutTemplate> = listOf(
        PrimeCutTemplate(
            id = "tpl_reels_kinetic",
            name = "Reels Kinetic Opener",
            category = "9:16 Reels",
            description = "Bold hook title, punchy teal-orange grade, zoom-in cuts.",
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            colorGrade = ColorGrade(presetId = "teal_orange", contrast = 1.15f, saturation = 1.18f, vignette = 0.25f),
            transition = TransitionType.ZOOM_IN,
            textOverlays = listOf(
                TextOverlayClip(text = "STOP SCROLLING", startAtMs = 0L, durationMs = 2000L, fontSizeSp = 36f, posY = 0.35f, animation = TextAnimation.POP),
                TextOverlayClip(text = "Here is the breakdown", startAtMs = 2000L, durationMs = 2500L, fontSizeSp = 24f, posY = 0.78f, animation = TextAnimation.SLIDE_UP)
            )
        ),
        PrimeCutTemplate(
            id = "tpl_podcast",
            name = "Minimal Podcast Clip",
            category = "Talking Head",
            description = "Clean contrast, crisp lower captions, subtle crossfades.",
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            colorGrade = ColorGrade(presetId = "neutral", contrast = 1.08f, saturation = 1.04f),
            transition = TransitionType.CROSSFADE,
            textOverlays = listOf(
                TextOverlayClip(text = "Speaker Name", startAtMs = 0L, durationMs = 3000L, fontSizeSp = 22f, posY = 0.16f, animation = TextAnimation.FADE),
                TextOverlayClip(text = "Your caption appears here", startAtMs = 0L, durationMs = 4000L, fontSizeSp = 26f, posY = 0.76f, animation = TextAnimation.BOUNCE)
            )
        ),
        PrimeCutTemplate(
            id = "tpl_cinema_travel",
            name = "Cinematic Travel",
            category = "21:9 Film",
            description = "Widescreen cinema bars, Kodak-style warmth, dip-to-black cuts.",
            aspectRatio = AspectRatioPreset.RATIO_21_9,
            colorGrade = ColorGrade(presetId = "kodak_portra", temperature = 0.18f, contrast = 1.1f, vignette = 0.35f, grain = 0.18f),
            transition = TransitionType.DIP_BLACK,
            textOverlays = listOf(
                TextOverlayClip(text = "LOCATION · 2026", startAtMs = 500L, durationMs = 3000L, fontSizeSp = 24f, posY = 0.5f, showBackground = false, animation = TextAnimation.FADE)
            )
        ),
        PrimeCutTemplate(
            id = "tpl_tutorial",
            name = "Tutorial / Study Breakdown",
            category = "16:9 YouTube",
            description = "High legibility chapter cards and crisp neutral colors.",
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            colorGrade = ColorGrade(presetId = "neutral", contrast = 1.05f, saturation = 1.02f),
            transition = TransitionType.SLIDE_LEFT,
            textOverlays = listOf(
                TextOverlayClip(text = "CHAPTER 01", startAtMs = 0L, durationMs = 2500L, fontSizeSp = 28f, posY = 0.22f, animation = TextAnimation.SLIDE_UP),
                TextOverlayClip(text = "Key Takeaway", startAtMs = 2600L, durationMs = 3000L, fontSizeSp = 24f, posY = 0.80f, animation = TextAnimation.TYPEWRITER)
            )
        ),
        PrimeCutTemplate(
            id = "tpl_product_promo",
            name = "Product Launch Promo",
            category = "1:1 / Social",
            description = "High contrast studio punch with glitch transition energy.",
            aspectRatio = AspectRatioPreset.RATIO_1_1,
            colorGrade = ColorGrade(presetId = "high_contrast", contrast = 1.25f, saturation = 1.22f),
            transition = TransitionType.GLITCH_RGB,
            textOverlays = listOf(
                TextOverlayClip(text = "NEW DROP", startAtMs = 0L, durationMs = 1800L, fontSizeSp = 38f, posY = 0.45f, animation = TextAnimation.GLOW_PULSE),
                TextOverlayClip(text = "Available Now", startAtMs = 1800L, durationMs = 2500L, fontSizeSp = 26f, posY = 0.80f, animation = TextAnimation.POP)
            )
        ),
        PrimeCutTemplate(
            id = "tpl_noir",
            name = "Noir Monochrome Reel",
            category = "Art / Story",
            description = "Moody black & white with heavy vignette & film grain.",
            aspectRatio = AspectRatioPreset.RATIO_4_5,
            colorGrade = ColorGrade(presetId = "noir", saturation = 0f, contrast = 1.32f, vignette = 0.45f, grain = 0.30f),
            transition = TransitionType.DIP_BLACK,
            textOverlays = listOf(
                TextOverlayClip(text = "A story worth telling.", startAtMs = 300L, durationMs = 3500L, fontSizeSp = 26f, posY = 0.72f, showBackground = false, animation = TextAnimation.TYPEWRITER)
            )
        )
    )

    fun exportProjectAsTemplate(project: PrimeCutProject, templateName: String): String {
        val grade = project.adjustmentGrade ?: project.clips.firstOrNull()?.colorGrade ?: ColorGrade()
        val transition = project.clips.firstOrNull()?.transitionOut ?: TransitionType.CROSSFADE
        val root = JSONObject()
            .put("format", "primecut-template")
            .put("version", 1)
            .put("name", templateName.take(60).ifBlank { project.name })
            .put("category", "Custom")
            .put("description", "Exported from PrimeCut")
            .put("aspectRatio", project.aspectRatio.name)
            .put("transition", transition.name)
            .put(
                "colorGrade",
                JSONObject()
                    .put("presetId", grade.presetId)
                    .put("exposure", grade.exposure.toDouble())
                    .put("contrast", grade.contrast.toDouble())
                    .put("saturation", grade.saturation.toDouble())
                    .put("temperature", grade.temperature.toDouble())
                    .put("tint", grade.tint.toDouble())
                    .put("vignette", grade.vignette.toDouble())
                    .put("grain", grade.grain.toDouble())
                    .put("blur", grade.blur.toDouble())
                    .put("curveLow", grade.curveLow.toDouble())
                    .put("curveMid", grade.curveMid.toDouble())
                    .put("curveHigh", grade.curveHigh.toDouble())
            )
        val texts = JSONArray()
        for (t in project.textOverlays) {
            texts.put(
                JSONObject()
                    .put("text", t.text)
                    .put("startAtMs", t.startAtMs)
                    .put("durationMs", t.durationMs)
                    .put("fontSizeSp", t.fontSizeSp.toDouble())
                    .put("posX", t.posX.toDouble())
                    .put("posY", t.posY.toDouble())
                    .put("showBackground", t.showBackground)
                    .put("animation", t.animation.name)
                    .put("textColorHex", t.textColorHex)
                    .put("bgColorHex", t.bgColorHex)
            )
        }
        root.put("textOverlays", texts)
        return root.toString(2)
    }

    fun parseTemplateJson(json: String): PrimeCutTemplate {
        require(json.length <= MAX_TEMPLATE_CHARS) { "Template exceeds 2 MB limit" }
        val o = JSONObject(json)
        val name = o.optString("name", "Imported Template").take(60).ifBlank { "Imported Template" }
        val aspect = runCatching { AspectRatioPreset.valueOf(o.optString("aspectRatio", "RATIO_9_16")) }
            .getOrDefault(AspectRatioPreset.RATIO_9_16)
        val trans = runCatching { TransitionType.valueOf(o.optString("transition", "CROSSFADE")) }
            .getOrDefault(TransitionType.CROSSFADE)
        val g = o.optJSONObject("colorGrade")
        val grade = if (g != null) {
            ColorGrade(
                presetId = g.optString("presetId", "neutral").take(32),
                exposure = g.optDouble("exposure", 0.0).toFloat().coerceIn(-1f, 1f),
                contrast = g.optDouble("contrast", 1.0).toFloat().coerceIn(0.2f, 2.2f),
                saturation = g.optDouble("saturation", 1.0).toFloat().coerceIn(0f, 2.5f),
                temperature = g.optDouble("temperature", 0.0).toFloat().coerceIn(-1f, 1f),
                tint = g.optDouble("tint", 0.0).toFloat().coerceIn(-1f, 1f),
                vignette = g.optDouble("vignette", 0.0).toFloat().coerceIn(0f, 1f),
                grain = g.optDouble("grain", 0.0).toFloat().coerceIn(0f, 1f),
                blur = g.optDouble("blur", 0.0).toFloat().coerceIn(0f, 24f),
                curveLow = g.optDouble("curveLow", 0.25).toFloat().coerceIn(0f, 0.65f),
                curveMid = g.optDouble("curveMid", 0.5).toFloat().coerceIn(0.15f, 0.85f),
                curveHigh = g.optDouble("curveHigh", 0.75).toFloat().coerceIn(0.35f, 1f)
            )
        } else ColorGrade()

        val textsArr = o.optJSONArray("textOverlays") ?: JSONArray()
        val overlays = ArrayList<TextOverlayClip>()
        for (i in 0 until minOf(textsArr.length(), 100)) {
            val t = textsArr.optJSONObject(i) ?: continue
            overlays.add(
                TextOverlayClip(
                    text = t.optString("text", "Title").take(200),
                    startAtMs = t.optLong("startAtMs", 0L).coerceAtLeast(0L),
                    durationMs = t.optLong("durationMs", 3000L).coerceIn(300L, 120_000L),
                    fontSizeSp = t.optDouble("fontSizeSp", 26.0).toFloat().coerceIn(10f, 96f),
                    posX = t.optDouble("posX", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                    posY = t.optDouble("posY", 0.78).toFloat().coerceIn(0.05f, 0.95f),
                    showBackground = t.optBoolean("showBackground", true),
                    animation = runCatching { TextAnimation.valueOf(t.optString("animation", "POP")) }
                        .getOrDefault(TextAnimation.POP),
                    textColorHex = t.optLong("textColorHex", 0xFFFFFFFF),
                    bgColorHex = t.optLong("bgColorHex", 0x99000000)
                )
            )
        }
        return PrimeCutTemplate(
            id = "tpl_${UUID.randomUUID().toString().take(8)}",
            name = name,
            category = o.optString("category", "Custom").take(32),
            description = o.optString("description", "Imported local template").take(140),
            aspectRatio = aspect,
            colorGrade = grade,
            transition = trans,
            textOverlays = overlays
        )
    }
}
