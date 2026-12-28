package com.primecut.editor.model

import java.util.UUID

enum class AspectRatioPreset(val label: String, val w: Int, val h: Int) {
    RATIO_9_16("9:16 Reels", 9, 16),
    RATIO_16_9("16:9 YouTube", 16, 9),
    RATIO_1_1("1:1 Square", 1, 1),
    RATIO_4_5("4:5 Portrait", 4, 5),
    RATIO_21_9("21:9 Cinema", 21, 9)
}

enum class ResolutionPreset(val label: String, val longEdge: Int, val recommendedMbps: Int) {
    RES_720P("720p HD", 1280, 6),
    RES_1080P("1080p FHD", 1920, 12),
    RES_2K("2K QHD", 2560, 22),
    RES_4K("4K UHD", 3840, 45)
}

enum class TransitionType(val label: String) {
    NONE("None"),
    CROSSFADE("Crossfade"),
    DIP_BLACK("Dip Black"),
    DIP_WHITE("Dip White"),
    SLIDE_LEFT("Slide Left"),
    SLIDE_RIGHT("Slide Right"),
    PUSH_UP("Push Up"),
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    WHIP_BLUR("Whip Blur"),
    GLITCH_RGB("Glitch RGB"),
    IRIS("Radial Iris")
}

enum class BlendModeType(val label: String) {
    NORMAL("Normal"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    DARKEN("Darken"),
    LIGHTEN("Lighten"),
    ADD("Add"),
    SOFT_LIGHT("Soft Light")
}

enum class MaskShape(val label: String) {
    NONE("None"),
    CIRCLE("Circle"),
    ROUNDED_RECT("Rounded Box"),
    SPLIT("Split Line"),
    FILMSTRIP("Cinema Bars")
}

enum class TextAnimation(val label: String) {
    NONE("Static"),
    POP("Pop"),
    BOUNCE("Bounce"),
    SLIDE_UP("Slide Up"),
    TYPEWRITER("Typewriter"),
    FADE("Fade"),
    GLOW_PULSE("Glow Pulse")
}

enum class EasingPreset(
    val label: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
) {
    LINEAR("Linear", 0f, 0f, 1f, 1f),
    EASE_IN("Ease In", 0.42f, 0f, 1f, 1f),
    EASE_OUT("Ease Out", 0f, 0f, 0.58f, 1f),
    EASE_IN_OUT("Ease In-Out", 0.42f, 0f, 0.58f, 1f),
    OVERSHOOT("Overshoot", 0.34f, 1.56f, 0.64f, 1f),
    CINEMATIC("Cinematic", 0.22f, 1f, 0.36f, 1f),
    SNAP("Snap", 0.7f, 0f, 0.2f, 1f),
    CUSTOM("Custom", 0.25f, 0.1f, 0.25f, 1f)
}

enum class KeyframeProperty(val label: String, val defaultVal: Float) {
    SCALE("Scale", 1f),
    POS_X("Position X", 0f),
    POS_Y("Position Y", 0f),
    ROTATION("Rotation", 0f),
    OPACITY("Opacity", 1f)
}

data class KeyframePoint(
    val timeMs: Long,
    val value: Float,
    val easing: EasingPreset = EasingPreset.EASE_IN_OUT,
    val x1: Float = easing.x1,
    val y1: Float = easing.y1,
    val x2: Float = easing.x2,
    val y2: Float = easing.y2
)

data class ColorGrade(
    val presetId: String = "neutral",
    val exposure: Float = 0f,       // -1f..1f
    val contrast: Float = 1f,       // 0.2f..2.2f
    val saturation: Float = 1f,     // 0f..2.5f
    val temperature: Float = 0f,    // -1f..1f
    val tint: Float = 0f,           // -1f..1f
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val vignette: Float = 0f,       // 0f..1f
    val grain: Float = 0f,          // 0f..1f
    val blur: Float = 0f,           // 0f..24f px
    val curveMid: Float = 0.5f,     // 0.15f..0.85f tone curve midtone handle
    val curveHigh: Float = 0.75f,   // 0.35f..1f
    val curveLow: Float = 0.25f,    // 0f..0.65f
    val lutName: String? = null,
    val lutIntensity: Float = 0.85f
)

data class ChromaKeyConfig(
    val enabled: Boolean = false,
    val keyColorHex: Long = 0xFF00FF00,
    val similarity: Float = 0.35f,
    val smoothness: Float = 0.12f
)

data class MediaClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val name: String,
    val sourceDurationMs: Long = 10_000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 10_000L,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val muted: Boolean = false,
    val reverse: Boolean = false,
    val transitionOut: TransitionType = TransitionType.NONE,
    val transitionDurationMs: Long = 600L,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val maskShape: MaskShape = MaskShape.NONE,
    val chromaKey: ChromaKeyConfig = ChromaKeyConfig(),
    val colorGrade: ColorGrade = ColorGrade(),
    val keyframes: Map<KeyframeProperty, List<KeyframePoint>> = emptyMap(),
    val isImage: Boolean = false
) {
    val timelineDurationMs: Long
        get() = ((trimEndMs - trimStartMs).coerceAtLeast(250L) / speed.coerceIn(0.25f, 4f)).toLong()
}

data class AudioTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val name: String,
    val startAtMs: Long = 0L,
    val durationMs: Long = 10_000L,
    val volume: Float = 1f,
    val fadeInMs: Long = 0L,
    val fadeOutMs: Long = 0L,
    val muted: Boolean = false
)

data class TextOverlayClip(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startAtMs: Long = 0L,
    val durationMs: Long = 3_000L,
    val fontSizeSp: Float = 28f,
    val textColorHex: Long = 0xFFFFFFFF,
    val bgColorHex: Long = 0x99000000,
    val showBackground: Boolean = true,
    val strokeWidth: Float = 2f,
    val posX: Float = 0.5f,
    val posY: Float = 0.78f,
    val animation: TextAnimation = TextAnimation.POP,
    val bold: Boolean = true
)

data class ExportConfig(
    val resolution: ResolutionPreset = ResolutionPreset.RES_4K,
    val fps: Int = 60,
    val useHevc: Boolean = false,
    val bitrateMbps: Int = 45,
    val includeAudio: Boolean = true
)

data class PrimeCutTemplate(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val aspectRatio: AspectRatioPreset,
    val colorGrade: ColorGrade,
    val transition: TransitionType,
    val textOverlays: List<TextOverlayClip>
)

data class CustomLutMeta(
    val name: String,
    val size: Int,
    val filePath: String
)

data class PrimeCutProject(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Edit",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val clips: List<MediaClip> = emptyList(),
    val overlays: List<MediaClip> = emptyList(),
    val audioTracks: List<AudioTrackClip> = emptyList(),
    val textOverlays: List<TextOverlayClip> = emptyList(),
    val adjustmentGrade: ColorGrade? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long
        get() {
            val videoEnd = clips.sumOf { it.timelineDurationMs }
            val textEnd = textOverlays.maxOfOrNull { it.startAtMs + it.durationMs } ?: 0L
            val audioEnd = audioTracks.maxOfOrNull { it.startAtMs + it.durationMs } ?: 0L
            return maxOf(videoEnd, textEnd, audioEnd, 0L)
        }
}
