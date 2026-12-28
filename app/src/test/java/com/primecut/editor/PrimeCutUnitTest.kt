package com.primecut.editor

import com.primecut.editor.engine.ColorPresetCatalog
import com.primecut.editor.engine.CubeLutParser
import com.primecut.editor.engine.EasingAndKeyframes
import com.primecut.editor.engine.SrtManager
import com.primecut.editor.engine.TemplateManager
import com.primecut.editor.model.AspectRatioPreset
import com.primecut.editor.model.ColorGrade
import com.primecut.editor.model.EasingPreset
import com.primecut.editor.model.KeyframePoint
import com.primecut.editor.model.KeyframeProperty
import com.primecut.editor.model.PrimeCutProject
import com.primecut.editor.model.TextAnimation
import com.primecut.editor.model.TextOverlayClip
import com.primecut.editor.model.TransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimeCutUnitTest {

    @Test
    fun cubeLut_parsesIdentityAndInterpolatesMidpoint() {
        val cube = """
            TITLE "Identity 2"
            LUT_3D_SIZE 2
            DOMAIN_MIN 0.0 0.0 0.0
            DOMAIN_MAX 1.0 1.0 1.0
            # r g b
            0.0 0.0 0.0
            1.0 0.0 0.0
            0.0 1.0 0.0
            1.0 1.0 0.0
            0.0 0.0 1.0
            1.0 0.0 1.0
            0.0 1.0 1.0
            1.0 1.0 1.0
        """.trimIndent()

        val lut = CubeLutParser.parse(cube)
        assertEquals("Identity 2", lut.title)
        assertEquals(2, lut.size)
        val mid = lut.sample(0.25f, 0.5f, 0.75f)
        assertEquals(0.25f, mid[0], 0.001f)
        assertEquals(0.50f, mid[1], 0.001f)
        assertEquals(0.75f, mid[2], 0.001f)
    }

    @Test
    fun cubeLut_supportsCustomDomainRange() {
        val cube = """
            LUT_3D_SIZE 2
            DOMAIN_MIN 0.5 0.5 0.5
            DOMAIN_MAX 1.0 1.0 1.0
            0 0 0
            1 0 0
            0 1 0
            1 1 0
            0 0 1
            1 0 1
            0 1 1
            1 1 1
        """.trimIndent()

        val lut = CubeLutParser.parse(cube, "Half Domain")
        val sampled = lut.sample(0.75f, 0.5f, 1.0f)
        assertEquals(0.5f, sampled[0], 0.001f)
        assertEquals(0.0f, sampled[1], 0.001f)
        assertEquals(1.0f, sampled[2], 0.001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun cubeLut_rejectsMissingSize() {
        CubeLutParser.parse("0 0 0\n1 1 1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun cubeLut_rejectsWrongEntryCount() {
        CubeLutParser.parse("LUT_3D_SIZE 2\n0 0 0\n1 1 1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun cubeLut_rejectsOversizedGrid() {
        CubeLutParser.parse("LUT_3D_SIZE 128\n0 0 0")
    }

    @Test
    fun easing_linearEaseInOutAndOvershoot() {
        assertEquals(0.5f, EasingAndKeyframes.evaluateCubicBezier(0.5f, 0f, 0f, 1f, 1f), 0.002f)
        val eioMid = EasingAndKeyframes.evaluateCubicBezier(0.5f, 0.42f, 0f, 0.58f, 1f)
        assertEquals(0.5f, eioMid, 0.02f)
        val overshoot = EasingAndKeyframes.evaluateCubicBezier(
            0.7f,
            EasingPreset.OVERSHOOT.x1,
            EasingPreset.OVERSHOOT.y1,
            EasingPreset.OVERSHOOT.x2,
            EasingPreset.OVERSHOOT.y2
        )
        assertTrue("Overshoot curve should exceed 1.0 near 0.7", overshoot > 1.0f)
    }

    @Test
    fun keyframes_clampAndInterpolate() {
        val points = listOf(
            KeyframePoint(timeMs = 1000L, value = 1.0f, easing = EasingPreset.LINEAR),
            KeyframePoint(timeMs = 3000L, value = 2.0f, easing = EasingPreset.LINEAR)
        )
        assertEquals(1.0f, EasingAndKeyframes.evaluateTrack(points, KeyframeProperty.SCALE, 0L), 0.001f)
        assertEquals(1.5f, EasingAndKeyframes.evaluateTrack(points, KeyframeProperty.SCALE, 2000L), 0.01f)
        assertEquals(2.0f, EasingAndKeyframes.evaluateTrack(points, KeyframeProperty.SCALE, 5000L), 0.001f)
    }

    @Test
    fun srt_parsesBomMultilineAndRoundTrips() {
        val raw = "\uFEFF1\r\n00:00:01,250 --> 00:00:03,750\r\nHello PrimeCut\r\nLine two\r\n\r\n2\r\n00:00:04.000 --> 00:00:06.000\r\nNo watermark!\r\n"
        val overlays = SrtManager.parseToOverlays(raw)
        assertEquals(2, overlays.size)
        assertEquals(1250L, overlays[0].startAtMs)
        assertEquals(2500L, overlays[0].durationMs)
        assertTrue(overlays[0].text.contains("Hello PrimeCut\nLine two"))

        val exported = SrtManager.exportFromOverlays(overlays)
        assertTrue(exported.contains("00:00:01,250 --> 00:00:03,750"))
        assertTrue(exported.contains("00:00:04,000 --> 00:00:06,000"))
    }

    @Test
    fun templateManager_roundTripsAndClampsBounds() {
        val proj = PrimeCutProject(
            name = "Test Project",
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            adjustmentGrade = ColorGrade(presetId = "teal_orange", contrast = 1.2f, saturation = 1.15f),
            textOverlays = listOf(
                TextOverlayClip(text = "Intro", startAtMs = 0L, durationMs = 2000L, fontSizeSp = 32f, animation = TextAnimation.POP)
            )
        )
        val json = TemplateManager.exportProjectAsTemplate(proj, "My Export")
        val imported = TemplateManager.parseTemplateJson(json)
        assertEquals("My Export", imported.name)
        assertEquals(AspectRatioPreset.RATIO_16_9, imported.aspectRatio)
        assertEquals(1.2f, imported.colorGrade.contrast, 0.001f)
        assertEquals(1, imported.textOverlays.size)

        val clamped = TemplateManager.parseTemplateJson(
            """{"name":"X","aspectRatio":"BAD","transition":"BAD","colorGrade":{"contrast":99.0,"saturation":-5.0},"textOverlays":[{"text":"Hi","fontSizeSp":999.0,"durationMs":1}]}"""
        )
        assertEquals(AspectRatioPreset.RATIO_9_16, clamped.aspectRatio)
        assertEquals(TransitionType.CROSSFADE, clamped.transition)
        assertEquals(2.2f, clamped.colorGrade.contrast, 0.001f)
        assertEquals(0f, clamped.colorGrade.saturation, 0.001f)
        assertEquals(96f, clamped.textOverlays.first().fontSizeSp, 0.001f)
        assertEquals(300L, clamped.textOverlays.first().durationMs)
    }

    @Test
    fun colorPresetCatalog_has14UniquePresets() {
        assertEquals(14, ColorPresetCatalog.presets.size)
        assertEquals(14, ColorPresetCatalog.presets.map { it.id }.toSet().size)
        assertEquals(6, TemplateManager.builtInTemplates.size)
    }
}
