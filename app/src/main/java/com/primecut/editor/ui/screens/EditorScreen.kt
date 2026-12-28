package com.primecut.editor.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primecut.editor.engine.AudioExtractor
import com.primecut.editor.engine.ColorPresetCatalog
import com.primecut.editor.engine.CubeLut3D
import com.primecut.editor.engine.EasingAndKeyframes
import com.primecut.editor.engine.ProjectStore
import com.primecut.editor.engine.SrtManager
import com.primecut.editor.engine.VideoExporter
import com.primecut.editor.model.AspectRatioPreset
import com.primecut.editor.model.AudioTrackClip
import com.primecut.editor.model.BlendModeType
import com.primecut.editor.model.ColorGrade
import com.primecut.editor.model.CustomLutMeta
import com.primecut.editor.model.EasingPreset
import com.primecut.editor.model.KeyframePoint
import com.primecut.editor.model.KeyframeProperty
import com.primecut.editor.model.MaskShape
import com.primecut.editor.model.MediaClip
import com.primecut.editor.model.PrimeCutProject
import com.primecut.editor.model.TextAnimation
import com.primecut.editor.model.TextOverlayClip
import com.primecut.editor.model.TransitionType
import com.primecut.editor.ui.theme.PrimeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class StudioTool(val label: String) {
    COLOR("Color/LUT"),
    TRANSITIONS("Transitions"),
    MOTION("Motion/AE"),
    TEXT("Text/SRT"),
    AUDIO("Audio")
}

@Composable
fun EditorScreen(
    project: PrimeCutProject,
    canUndo: Boolean,
    canRedo: Boolean,
    customLuts: List<CustomLutMeta>,
    onUpdateProject: (PrimeCutProject) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReplayLaunch: () -> Unit,
    onOpenExport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedClipId by remember(project.id) { mutableStateOf(project.clips.firstOrNull()?.id) }
    var selectedTextId by remember(project.id) { mutableStateOf(project.textOverlays.firstOrNull()?.id) }
    var selectedTool by remember { mutableStateOf(StudioTool.COLOR) }
    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var useAdjustmentLayer by remember { mutableStateOf(project.adjustmentGrade != null) }

    // Motion/AE state
    var activeKfProp by remember { mutableStateOf(KeyframeProperty.SCALE) }
    var activeEasing by remember { mutableStateOf(EasingPreset.EASE_IN_OUT) }
    var customBezier by remember { mutableStateOf(floatArrayOf(0.42f, 0f, 0.58f, 1f)) }

    // Text draft
    var draftText by remember { mutableStateOf("") }

    // Keep selection valid
    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId } ?: project.clips.firstOrNull()
    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)

    LaunchedEffect(isPlaying, totalMs) {
        if (!isPlaying) return@LaunchedEffect
        var last = System.currentTimeMillis()
        while (isPlaying) {
            delay(33L)
            val now = System.currentTimeMillis()
            val dt = (now - last).coerceIn(1L, 120L)
            last = now
            val next = playheadMs + dt
            playheadMs = if (next >= totalMs) 0L else next
        }
    }

    // Active clip at playhead
    val activeClipInfo = remember(project.clips, playheadMs) {
        var cursor = 0L
        for ((idx, clip) in project.clips.withIndex()) {
            val end = cursor + clip.timelineDurationMs
            if (playheadMs < end || idx == project.clips.lastIndex) {
                return@remember Triple(clip, (playheadMs - cursor).coerceAtLeast(0L), idx)
            }
            cursor = end
        }
        null
    }
    val activeClip = activeClipInfo?.first
    val clipLocalMs = activeClipInfo?.second ?: 0L

    // Preview bitmap extraction
    var rawPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(activeClip?.uriString, activeClip?.isImage, (clipLocalMs / 250L)) {
        val clip = activeClip
        if (clip == null) {
            rawPreviewBitmap = null
            return@LaunchedEffect
        }
        val uri = Uri.parse(clip.uriString)
        val bmp = withContext(Dispatchers.IO) {
            loadPreviewBitmap(context, uri, clip.isImage, clip.trimStartMs + (clipLocalMs * clip.speed).toLong())
        }
        if (bmp != null) rawPreviewBitmap = bmp
    }

    // Active ColorGrade (adjustment layer overrides clip grade when enabled)
    val activeGrade = if (useAdjustmentLayer && project.adjustmentGrade != null) {
        project.adjustmentGrade
    } else {
        selectedClip?.colorGrade ?: ColorGrade()
    }

    // Apply custom .cube 3D LUT onto preview bitmap off the main thread
    var lutPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val loadedLut = remember(activeGrade.lutName, customLuts) {
        activeGrade.lutName?.let { ProjectStore.loadLutByName(it) }
    }
    LaunchedEffect(rawPreviewBitmap, loadedLut, activeGrade.lutIntensity) {
        val src = rawPreviewBitmap
        if (src == null || loadedLut == null || activeGrade.lutIntensity <= 0.01f) {
            lutPreviewBitmap = src
            return@LaunchedEffect
        }
        lutPreviewBitmap = withContext(Dispatchers.Default) {
            applyLutToBitmap(src, loadedLut, activeGrade.lutIntensity.coerceIn(0f, 1f))
        }
    }

    // Media pickers
    val addVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val dur = VideoExporter.probeClipDurationMs(context, uri)
        val name = queryDisplayName(context, uri) ?: "Clip ${project.clips.size + 1}"
        val clip = MediaClip(
            uriString = uri.toString(),
            name = name,
            sourceDurationMs = dur,
            trimStartMs = 0L,
            trimEndMs = dur.coerceAtLeast(500L),
            isImage = false
        )
        selectedClipId = clip.id
        onUpdateProject(project.copy(clips = project.clips + clip, updatedAtMs = System.currentTimeMillis()))
    }

    val addImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = queryDisplayName(context, uri) ?: "Image ${project.clips.size + 1}"
        val clip = MediaClip(
            uriString = uri.toString(),
            name = name,
            sourceDurationMs = 5_000L,
            trimStartMs = 0L,
            trimEndMs = 5_000L,
            isImage = true
        )
        selectedClipId = clip.id
        onUpdateProject(project.copy(clips = project.clips + clip, updatedAtMs = System.currentTimeMillis()))
    }

    val addAudioLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        val name = queryDisplayName(context, uri) ?: "Audio ${project.audioTracks.size + 1}"
        val dur = VideoExporter.probeClipDurationMs(context, uri)
        val track = AudioTrackClip(
            uriString = uri.toString(),
            name = name,
            startAtMs = playheadMs,
            durationMs = dur.coerceAtLeast(1000L)
        )
        onUpdateProject(project.copy(audioTracks = project.audioTracks + track, updatedAtMs = System.currentTimeMillis()))
    }

    val importSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = readBoundedText(context, uri, 1 * 1024 * 1024)
            val parsed = SrtManager.parseToOverlays(content)
            require(parsed.isNotEmpty()) { "No valid SRT captions found." }
            onUpdateProject(project.copy(textOverlays = project.textOverlays + parsed, updatedAtMs = System.currentTimeMillis()))
            Toast.makeText(context, "Imported ${parsed.size} captions", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "SRT error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    val exportSrtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val srt = SrtManager.exportFromOverlays(project.textOverlays)
            context.contentResolver.openOutputStream(uri)?.use { it.write(srt.toByteArray(Charsets.UTF_8)) }
            Toast.makeText(context, "Exported ${project.textOverlays.size} captions to SRT", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "SRT export failed: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    fun updateSelectedGrade(transform: (ColorGrade) -> ColorGrade) {
        if (useAdjustmentLayer) {
            val base = project.adjustmentGrade ?: ColorGrade()
            onUpdateProject(project.copy(adjustmentGrade = transform(base), updatedAtMs = System.currentTimeMillis()))
        } else if (selectedClip != null) {
            val updated = project.clips.map {
                if (it.id == selectedClip.id) it.copy(colorGrade = transform(it.colorGrade)) else it
            }
            onUpdateProject(project.copy(clips = updated, updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun updateSelectedClip(transform: (MediaClip) -> MediaClip) {
        val id = selectedClip?.id ?: return
        onUpdateProject(
            project.copy(
                clips = project.clips.map { if (it.id == id) transform(it) else it },
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PrimeColors.Bg)
    ) {
        // Top Studio Bar
        Surface(color = PrimeColors.Surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "PrimeCut",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimeColors.Amber,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = if (canUndo) PrimeColors.Text else PrimeColors.Border)
                }
                IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", tint = if (canRedo) PrimeColors.Text else PrimeColors.Border)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PrimeColors.SurfaceAlt,
                    border = BorderStroke(1.dp, PrimeColors.Border),
                    modifier = Modifier.clickable {
                        val all = AspectRatioPreset.entries
                        val next = all[(all.indexOf(project.aspectRatio) + 1) % all.size]
                        onUpdateProject(project.copy(aspectRatio = next, updatedAtMs = System.currentTimeMillis()))
                    }
                ) {
                    Text(
                        project.aspectRatio.label.substringBefore(' '),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimeColors.Cyan
                    )
                }
                IconButton(onClick = onReplayLaunch, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Replay, "Replay Launch", tint = PrimeColors.Muted)
                }
                Button(
                    onClick = onOpenExport,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Amber),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, tint = PrimeColors.AmberDark, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export", color = PrimeColors.AmberDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Preview Stage
        val arFloat = (project.aspectRatio.w.toFloat() / project.aspectRatio.h.toFloat()).coerceIn(0.56f, 2.33f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(215.dp)
                .background(Color(0xFF050608))
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            val evaluatedScale = activeClip?.let {
                EasingAndKeyframes.evaluateTrack(it.keyframes[KeyframeProperty.SCALE], KeyframeProperty.SCALE, clipLocalMs)
            } ?: 1f
            val evaluatedPosX = activeClip?.let {
                EasingAndKeyframes.evaluateTrack(it.keyframes[KeyframeProperty.POS_X], KeyframeProperty.POS_X, clipLocalMs)
            } ?: 0f
            val evaluatedPosY = activeClip?.let {
                EasingAndKeyframes.evaluateTrack(it.keyframes[KeyframeProperty.POS_Y], KeyframeProperty.POS_Y, clipLocalMs)
            } ?: 0f
            val evaluatedRot = activeClip?.let {
                EasingAndKeyframes.evaluateTrack(it.keyframes[KeyframeProperty.ROTATION], KeyframeProperty.ROTATION, clipLocalMs)
            } ?: 0f
            val evaluatedAlpha = activeClip?.let {
                EasingAndKeyframes.evaluateTrack(it.keyframes[KeyframeProperty.OPACITY], KeyframeProperty.OPACITY, clipLocalMs)
            } ?: 1f

            val colorFilter = remember(activeGrade) {
                val cm = ColorPresetCatalog.toColorMatrix(activeGrade)
                ColorFilter.colorMatrix(ColorMatrix(cm.array))
            }
            val maskShape = when (activeClip?.maskShape ?: MaskShape.NONE) {
                MaskShape.CIRCLE -> CircleShape
                MaskShape.ROUNDED_RECT -> RoundedCornerShape(24.dp)
                else -> RoundedCornerShape(10.dp)
            }

            Box(
                modifier = Modifier
                    .aspectRatio(arFloat)
                    .clip(maskShape)
                    .background(Color(0xFF10131A))
                    .border(1.dp, PrimeColors.Border, maskShape),
                contentAlignment = Alignment.Center
            ) {
                val bmp = lutPreviewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Preview Frame",
                        contentScale = ContentScale.Crop,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = evaluatedScale.coerceIn(0.2f, 4f)
                                scaleY = evaluatedScale.coerceIn(0.2f, 4f)
                                translationX = evaluatedPosX * 140f
                                translationY = evaluatedPosY * 140f
                                rotationZ = evaluatedRot
                                alpha = evaluatedAlpha.coerceIn(0f, 1f)
                            }
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Movie, null, tint = PrimeColors.Amber, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap + Video or + Image below",
                            fontSize = 11.sp,
                            color = PrimeColors.Muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Vignette overlay
                if (activeGrade.vignette > 0.02f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = activeGrade.vignette * 0.78f))
                                )
                            )
                    )
                }

                // Cinema bars mask
                if (activeClip?.maskShape == MaskShape.FILMSTRIP) {
                    Box(modifier = Modifier.fillMaxWidth().height(20.dp).align(Alignment.TopCenter).background(Color.Black))
                    Box(modifier = Modifier.fillMaxWidth().height(20.dp).align(Alignment.BottomCenter).background(Color.Black))
                } else if (activeClip?.maskShape == MaskShape.SPLIT) {
                    Box(modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.Center).background(PrimeColors.Cyan))
                }

                // Active transition indicator near clip tail
                if (activeClip != null && activeClip.transitionOut != TransitionType.NONE) {
                    val remaining = activeClip.timelineDurationMs - clipLocalMs
                    if (remaining in 0..activeClip.transitionDurationMs) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = PrimeColors.Amber.copy(0.85f),
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                        ) {
                            Text(
                                activeClip.transitionOut.label,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimeColors.AmberDark,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Active badges
                if (activeClip != null && (activeClip.blendMode != BlendModeType.NORMAL || activeClip.chromaKey.enabled || activeGrade.lutName != null)) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (activeGrade.lutName != null) {
                            BadgePill("LUT: ${activeGrade.lutName.take(10)}", PrimeColors.Cyan)
                        }
                        if (activeClip.blendMode != BlendModeType.NORMAL) {
                            BadgePill(activeClip.blendMode.label, PrimeColors.Amber)
                        }
                        if (activeClip.chromaKey.enabled) {
                            BadgePill("Chroma", PrimeColors.Emerald)
                        }
                    }
                }

                // Text / Caption overlays at current playhead
                project.textOverlays
                    .filter { playheadMs in it.startAtMs..(it.startAtMs + it.durationMs) }
                    .forEach { ov ->
                        val frac = ((playheadMs - ov.startAtMs).toFloat() / ov.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                        val shownText = if (ov.animation == TextAnimation.TYPEWRITER) {
                            ov.text.take((ov.text.length * (frac * 2f).coerceIn(0f, 1f)).roundToInt().coerceAtLeast(1))
                        } else ov.text
                        val scaleAnim = when (ov.animation) {
                            TextAnimation.POP -> if (frac < 0.15f) 0.6f + (frac / 0.15f) * 0.45f else 1f
                            TextAnimation.BOUNCE -> if (frac < 0.2f) 0.8f + abs(kotlin.math.sin(frac * 20f)) * 0.25f else 1f
                            else -> 1f
                        }
                        val alphaAnim = if (ov.animation == TextAnimation.FADE) {
                            when {
                                frac < 0.18f -> frac / 0.18f
                                frac > 0.82f -> (1f - frac) / 0.18f
                                else -> 1f
                            }
                        } else 1f
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = (ov.posY.coerceIn(0.08f, 0.88f) * 165f).dp, start = 8.dp, end = 8.dp)
                                .graphicsLayer {
                                    scaleX = scaleAnim
                                    scaleY = scaleAnim
                                    alpha = alphaAnim.coerceIn(0f, 1f)
                                }
                                .background(
                                    if (ov.showBackground) Color(ov.bgColorHex) else Color.Transparent,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                shownText,
                                color = Color(ov.textColorHex),
                                fontSize = (ov.fontSizeSp * 0.55f).coerceIn(10f, 24f).sp,
                                fontWeight = if (ov.bold) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
            }
        }

        // Playback Bar & Scrubber
        Surface(color = PrimeColors.Surface) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(34.dp).background(PrimeColors.Amber, CircleShape)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            if (isPlaying) "Pause" else "Play",
                            tint = PrimeColors.AmberDark
                        )
                    }
                    Text(
                        "${formatShortTime(playheadMs)} / ${formatShortTime(totalMs)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimeColors.Muted
                    )
                    Slider(
                        value = playheadMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                        onValueChange = {
                            isPlaying = false
                            playheadMs = it.toLong()
                        },
                        valueRange = 0f..totalMs.toFloat(),
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = PrimeColors.Amber, activeTrackColor = PrimeColors.Amber)
                    )
                }

                // Quick Media & Clip Action Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallActionChip("Video", Icons.Rounded.VideoLibrary, PrimeColors.Amber) {
                        addVideoLauncher.launch(arrayOf("video/*"))
                    }
                    SmallActionChip("Image", Icons.Rounded.AddPhotoAlternate, PrimeColors.Cyan) {
                        addImageLauncher.launch(arrayOf("image/*"))
                    }
                    SmallActionChip("Audio", Icons.Rounded.AudioFile, PrimeColors.Emerald) {
                        addAudioLauncher.launch(arrayOf("audio/*"))
                    }
                    if (selectedClip != null) {
                        SmallActionChip("Split", Icons.Rounded.ContentCut, PrimeColors.Text) {
                            val splitOffset = (clipLocalMs * selectedClip.speed).toLong()
                            val cutPoint = (selectedClip.trimStartMs + splitOffset)
                                .coerceIn(selectedClip.trimStartMs + 250L, selectedClip.trimEndMs - 250L)
                            if (selectedClip.trimEndMs - selectedClip.trimStartMs >= 600L) {
                                val first = selectedClip.copy(trimEndMs = cutPoint)
                                val second = selectedClip.copy(
                                    id = java.util.UUID.randomUUID().toString(),
                                    trimStartMs = cutPoint,
                                    name = "${selectedClip.name} B"
                                )
                                val newList = project.clips.flatMap { if (it.id == selectedClip.id) listOf(first, second) else listOf(it) }
                                onUpdateProject(project.copy(clips = newList, updatedAtMs = System.currentTimeMillis()))
                            } else {
                                Toast.makeText(context, "Clip too short to split", Toast.LENGTH_SHORT).show()
                            }
                        }
                        SmallActionChip("Duplicate", Icons.Rounded.ContentCopy, PrimeColors.Text) {
                            val copy = selectedClip.copy(id = java.util.UUID.randomUUID().toString())
                            onUpdateProject(project.copy(clips = project.clips + copy, updatedAtMs = System.currentTimeMillis()))
                        }
                        SmallActionChip("Delete", Icons.Rounded.Delete, PrimeColors.Rose) {
                            onUpdateProject(project.copy(clips = project.clips.filterNot { it.id == selectedClip.id }, updatedAtMs = System.currentTimeMillis()))
                        }
                    }
                }
            }
        }

        // Compact Multi-track Timeline
        Surface(color = Color(0xFF0E1016), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                TimelineTrackRow("VID", PrimeColors.Amber) {
                    if (project.clips.isEmpty()) {
                        Text("Empty video track", fontSize = 10.sp, color = PrimeColors.Muted, modifier = Modifier.padding(start = 6.dp))
                    } else {
                        project.clips.forEach { clip ->
                            val isSel = clip.id == selectedClip?.id
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) PrimeColors.Amber.copy(0.28f) else PrimeColors.SurfaceAlt,
                                border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) PrimeColors.Amber else PrimeColors.Border),
                                modifier = Modifier.clickable { selectedClipId = clip.id }
                            ) {
                                Text(
                                    "${clip.name.take(14)} (${formatShortTime(clip.timelineDurationMs)})",
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSel) PrimeColors.Amber else PrimeColors.Text,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                TimelineTrackRow("TXT", PrimeColors.Cyan) {
                    if (project.textOverlays.isEmpty()) {
                        Text("No captions / text", fontSize = 10.sp, color = PrimeColors.Muted, modifier = Modifier.padding(start = 6.dp))
                    } else {
                        project.textOverlays.forEach { ov ->
                            val isSel = ov.id == selectedTextId
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSel) PrimeColors.Cyan.copy(0.24f) else PrimeColors.SurfaceAlt,
                                border = BorderStroke(1.dp, if (isSel) PrimeColors.Cyan else PrimeColors.Border),
                                modifier = Modifier.clickable { selectedTextId = ov.id; playheadMs = ov.startAtMs }
                            ) {
                                Text(
                                    ov.text.take(16),
                                    fontSize = 10.sp,
                                    color = if (isSel) PrimeColors.Cyan else PrimeColors.Text,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                TimelineTrackRow("AUD", PrimeColors.Emerald) {
                    if (project.audioTracks.isEmpty()) {
                        Text("No external audio", fontSize = 10.sp, color = PrimeColors.Muted, modifier = Modifier.padding(start = 6.dp))
                    } else {
                        project.audioTracks.forEach { aud ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PrimeColors.Emerald.copy(0.18f),
                                border = BorderStroke(1.dp, PrimeColors.Emerald.copy(0.5f))
                            ) {
                                Text(
                                    "${aud.name.take(14)} (${formatShortTime(aud.durationMs)})",
                                    fontSize = 10.sp,
                                    color = PrimeColors.Emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tool Category Tabs
        TabRow(
            selectedTabIndex = selectedTool.ordinal,
            containerColor = PrimeColors.Surface,
            contentColor = PrimeColors.Amber
        ) {
            StudioTool.entries.forEach { tool ->
                Tab(
                    selected = selectedTool == tool,
                    onClick = { selectedTool = tool },
                    text = {
                        Text(
                            tool.label,
                            fontSize = 10.sp,
                            maxLines = 1,
                            fontWeight = if (selectedTool == tool) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        // Tool Controls Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTool) {
                StudioTool.COLOR -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Layers, null, tint = PrimeColors.Cyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Adjustment Layer (all clips)", style = MaterialTheme.typography.titleMedium)
                        }
                        Switch(
                            checked = useAdjustmentLayer,
                            onCheckedChange = { checked ->
                                useAdjustmentLayer = checked
                                if (checked && project.adjustmentGrade == null) {
                                    onUpdateProject(project.copy(adjustmentGrade = ColorGrade()))
                                }
                            }
                        )
                    }

                    Text("Filters & Color Presets (14)", style = MaterialTheme.typography.titleMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ColorPresetCatalog.presets.forEach { preset ->
                            FilterChip(
                                selected = activeGrade.presetId == preset.id,
                                onClick = { updateSelectedGrade { preset.grade.copy(lutName = it.lutName, lutIntensity = it.lutIntensity) } },
                                label = { Text(preset.name, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimeColors.Amber.copy(0.22f),
                                    selectedLabelColor = PrimeColors.Amber
                                )
                            )
                        }
                    }

                    // Custom uploaded .cube 3D LUT selector
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ColorLens, null, tint = PrimeColors.Cyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Custom .cube 3D LUTs", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = activeGrade.lutName == null,
                            onClick = { updateSelectedGrade { it.copy(lutName = null) } },
                            label = { Text("None", fontSize = 11.sp) }
                        )
                        customLuts.forEach { lut ->
                            FilterChip(
                                selected = activeGrade.lutName == lut.name,
                                onClick = { updateSelectedGrade { it.copy(lutName = lut.name) } },
                                label = { Text("${lut.name} (${lut.size}³)", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimeColors.Cyan.copy(0.22f),
                                    selectedLabelColor = PrimeColors.Cyan
                                )
                            )
                        }
                    }
                    if (activeGrade.lutName != null) {
                        LabeledSlider("LUT Intensity", activeGrade.lutIntensity, 0f..1f) { v ->
                            updateSelectedGrade { it.copy(lutIntensity = v) }
                        }
                    } else if (customLuts.isEmpty()) {
                        Text(
                            "Upload any .cube 3D LUT from the Templates & LUTs tab to grade live here.",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimeColors.Muted
                        )
                    }

                    LabeledSlider("Exposure", activeGrade.exposure, -1f..1f) { v -> updateSelectedGrade { it.copy(exposure = v) } }
                    LabeledSlider("Contrast", activeGrade.contrast, 0.2f..2.2f) { v -> updateSelectedGrade { it.copy(contrast = v) } }
                    LabeledSlider("Saturation", activeGrade.saturation, 0f..2.5f) { v -> updateSelectedGrade { it.copy(saturation = v) } }
                    LabeledSlider("Temperature", activeGrade.temperature, -1f..1f) { v -> updateSelectedGrade { it.copy(temperature = v) } }
                    LabeledSlider("Tint", activeGrade.tint, -1f..1f) { v -> updateSelectedGrade { it.copy(tint = v) } }
                    LabeledSlider("Vignette", activeGrade.vignette, 0f..1f) { v -> updateSelectedGrade { it.copy(vignette = v) } }
                    LabeledSlider("Film Grain", activeGrade.grain, 0f..1f) { v -> updateSelectedGrade { it.copy(grain = v) } }

                    Text("Tone Curve", style = MaterialTheme.typography.titleMedium)
                    ToneCurvePreview(activeGrade.curveLow, activeGrade.curveMid, activeGrade.curveHigh)
                    LabeledSlider("Shadows", activeGrade.curveLow, 0f..0.65f) { v -> updateSelectedGrade { it.copy(curveLow = v) } }
                    LabeledSlider("Midtones", activeGrade.curveMid, 0.15f..0.85f) { v -> updateSelectedGrade { it.copy(curveMid = v) } }
                    LabeledSlider("Highlights", activeGrade.curveHigh, 0.35f..1f) { v -> updateSelectedGrade { it.copy(curveHigh = v) } }
                }

                StudioTool.TRANSITIONS -> {
                    Text("Clip Exit Transition", style = MaterialTheme.typography.titleMedium)
                    if (selectedClip == null) {
                        Text("Add and select a video or image clip first.", color = PrimeColors.Muted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TransitionType.entries.forEach { t ->
                                FilterChip(
                                    selected = selectedClip.transitionOut == t,
                                    onClick = { updateSelectedClip { it.copy(transitionOut = t) } },
                                    label = { Text(t.label, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimeColors.Amber.copy(0.22f),
                                        selectedLabelColor = PrimeColors.Amber
                                    )
                                )
                            }
                        }
                        LabeledSlider(
                            "Transition Duration (${(selectedClip.transitionDurationMs / 1000f)}s)",
                            selectedClip.transitionDurationMs / 1000f,
                            0.1f..2.0f
                        ) { v -> updateSelectedClip { it.copy(transitionDurationMs = (v * 1000f).toLong()) } }

                        Spacer(Modifier.height(4.dp))
                        Text("Speed Ramp (0.25× – 4×)", style = MaterialTheme.typography.titleMedium)
                        LabeledSlider("Clip Speed (${String.format(java.util.Locale.US, "%.2f", selectedClip.speed)}×)", selectedClip.speed, 0.25f..4f) { v ->
                            updateSelectedClip { it.copy(speed = v) }
                        }
                        if (!selectedClip.isImage) {
                            Text("Trim Range", style = MaterialTheme.typography.titleMedium)
                            val maxDur = selectedClip.sourceDurationMs.coerceAtLeast(1000L).toFloat()
                            LabeledSlider("Trim Start (${formatShortTime(selectedClip.trimStartMs)})", selectedClip.trimStartMs.toFloat(), 0f..maxDur) { v ->
                                updateSelectedClip { it.copy(trimStartMs = v.toLong().coerceAtMost(it.trimEndMs - 250L).coerceAtLeast(0L)) }
                            }
                            LabeledSlider("Trim End (${formatShortTime(selectedClip.trimEndMs)})", selectedClip.trimEndMs.toFloat(), 250f..maxDur) { v ->
                                updateSelectedClip { it.copy(trimEndMs = v.toLong().coerceAtLeast(it.trimStartMs + 250L).coerceAtMost(it.sourceDurationMs)) }
                            }
                        }
                    }
                }

                StudioTool.MOTION -> {
                    if (selectedClip == null) {
                        Text("Add and select a clip to animate keyframes, bezier curves, blend modes, masks & chroma key.", color = PrimeColors.Muted)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Animation, null, tint = PrimeColors.Amber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Keyframes & Bezier Graph Editor", style = MaterialTheme.typography.titleMedium)
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KeyframeProperty.entries.forEach { prop ->
                                FilterChip(
                                    selected = activeKfProp == prop,
                                    onClick = { activeKfProp = prop },
                                    label = { Text(prop.label, fontSize = 11.sp) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val existing = selectedClip.keyframes[activeKfProp].orEmpty()
                                    val nextVal = when (activeKfProp) {
                                        KeyframeProperty.SCALE -> if (existing.size % 2 == 0) 1.25f else 1.0f
                                        KeyframeProperty.OPACITY -> if (existing.size % 2 == 0) 0.4f else 1.0f
                                        KeyframeProperty.ROTATION -> if (existing.size % 2 == 0) 15f else 0f
                                        else -> if (existing.size % 2 == 0) 0.25f else 0f
                                    }
                                    val kf = KeyframePoint(
                                        timeMs = clipLocalMs,
                                        value = nextVal,
                                        easing = activeEasing,
                                        x1 = customBezier[0], y1 = customBezier[1],
                                        x2 = customBezier[2], y2 = customBezier[3]
                                    )
                                    val updated = (existing.filterNot { abs(it.timeMs - clipLocalMs) < 120L } + kf).sortedBy { it.timeMs }
                                    updateSelectedClip { it.copy(keyframes = it.keyframes + (activeKfProp to updated)) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Amber),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("+ Keyframe @ ${formatShortTime(clipLocalMs)}", color = PrimeColors.AmberDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { updateSelectedClip { it.copy(keyframes = it.keyframes - activeKfProp) } },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear (${selectedClip.keyframes[activeKfProp]?.size ?: 0})", fontSize = 11.sp)
                            }
                        }

                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EasingPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = activeEasing == preset,
                                    onClick = {
                                        activeEasing = preset
                                        customBezier = floatArrayOf(preset.x1, preset.y1, preset.x2, preset.y2)
                                    },
                                    label = { Text(preset.label, fontSize = 10.sp) }
                                )
                            }
                        }

                        BezierGraphEditor(
                            x1 = customBezier[0], y1 = customBezier[1],
                            x2 = customBezier[2], y2 = customBezier[3],
                            onChange = { x1, y1, x2, y2 ->
                                activeEasing = EasingPreset.CUSTOM
                                customBezier = floatArrayOf(x1, y1, x2, y2)
                            }
                        )

                        Text("Blend Mode", style = MaterialTheme.typography.titleMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BlendModeType.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedClip.blendMode == mode,
                                    onClick = { updateSelectedClip { it.copy(blendMode = mode) } },
                                    label = { Text(mode.label, fontSize = 10.sp) }
                                )
                            }
                        }

                        Text("Shape Mask", style = MaterialTheme.typography.titleMedium)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MaskShape.entries.forEach { shape ->
                                FilterChip(
                                    selected = selectedClip.maskShape == shape,
                                    onClick = { updateSelectedClip { it.copy(maskShape = shape) } },
                                    label = { Text(shape.label, fontSize = 10.sp) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chroma Key (Green Screen)", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = selectedClip.chromaKey.enabled,
                                onCheckedChange = { en -> updateSelectedClip { it.copy(chromaKey = it.chromaKey.copy(enabled = en)) } }
                            )
                        }
                        if (selectedClip.chromaKey.enabled) {
                            LabeledSlider("Similarity", selectedClip.chromaKey.similarity, 0.05f..0.9f) { v ->
                                updateSelectedClip { it.copy(chromaKey = it.chromaKey.copy(similarity = v)) }
                            }
                            LabeledSlider("Smoothness", selectedClip.chromaKey.smoothness, 0.01f..0.5f) { v ->
                                updateSelectedClip { it.copy(chromaKey = it.chromaKey.copy(smoothness = v)) }
                            }
                        }
                    }
                }

                StudioTool.TEXT -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Subtitles, null, tint = PrimeColors.Cyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Kinetic Text & Open SRT Captions", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { importSrtLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import .srt", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { exportSrtLauncher.launch("captions.srt") },
                            enabled = project.textOverlays.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export .srt", fontSize = 11.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it.take(180) },
                            placeholder = { Text("Add title or caption...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val text = draftText.trim().ifBlank { return@Button }
                                val ov = TextOverlayClip(text = text, startAtMs = playheadMs, durationMs = 3000L)
                                selectedTextId = ov.id
                                draftText = ""
                                onUpdateProject(project.copy(textOverlays = project.textOverlays + ov, updatedAtMs = System.currentTimeMillis()))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Cyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Add", color = PrimeColors.CyanDark, fontWeight = FontWeight.Bold)
                        }
                    }

                    val selOv = project.textOverlays.firstOrNull { it.id == selectedTextId }
                    if (selOv != null) {
                        Text("Selected: \"${selOv.text.take(26)}\"", style = MaterialTheme.typography.titleMedium, color = PrimeColors.Cyan)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextAnimation.entries.forEach { anim ->
                                FilterChip(
                                    selected = selOv.animation == anim,
                                    onClick = {
                                        onUpdateProject(project.copy(textOverlays = project.textOverlays.map {
                                            if (it.id == selOv.id) it.copy(animation = anim) else it
                                        }))
                                    },
                                    label = { Text(anim.label, fontSize = 10.sp) }
                                )
                            }
                        }
                        LabeledSlider("Font Size (${selOv.fontSizeSp.toInt()}sp)", selOv.fontSizeSp, 12f..64f) { v ->
                            onUpdateProject(project.copy(textOverlays = project.textOverlays.map {
                                if (it.id == selOv.id) it.copy(fontSizeSp = v) else it
                            }))
                        }
                        LabeledSlider("Vertical Position", selOv.posY, 0.08f..0.88f) { v ->
                            onUpdateProject(project.copy(textOverlays = project.textOverlays.map {
                                if (it.id == selOv.id) it.copy(posY = v) else it
                            }))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Background Box", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = selOv.showBackground,
                                    onCheckedChange = { bg ->
                                        onUpdateProject(project.copy(textOverlays = project.textOverlays.map {
                                            if (it.id == selOv.id) it.copy(showBackground = bg) else it
                                        }))
                                    }
                                )
                                IconButton(onClick = {
                                    onUpdateProject(project.copy(textOverlays = project.textOverlays.filterNot { it.id == selOv.id }))
                                }) {
                                    Icon(Icons.Rounded.Delete, "Delete Caption", tint = PrimeColors.Rose)
                                }
                            }
                        }
                    }
                }

                StudioTool.AUDIO -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = PrimeColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Audio Mixing & Lossless Extract Audio", style = MaterialTheme.typography.titleMedium)
                    }
                    if (selectedClip != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Clip Audio (${selectedClip.name.take(18)})", style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { updateSelectedClip { it.copy(muted = !it.muted) } }) {
                                Icon(
                                    if (selectedClip.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    "Mute Toggle",
                                    tint = if (selectedClip.muted) PrimeColors.Rose else PrimeColors.Emerald
                                )
                            }
                        }
                        LabeledSlider("Clip Volume (${(selectedClip.volume * 100).toInt()}%)", selectedClip.volume, 0f..1.5f) { v ->
                            updateSelectedClip { it.copy(volume = v) }
                        }
                        if (!selectedClip.isImage) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        val res = AudioExtractor.extractToM4a(context, Uri.parse(selectedClip.uriString), selectedClip.name)
                                        res.onSuccess { file ->
                                            val track = AudioTrackClip(
                                                uriString = Uri.fromFile(file).toString(),
                                                name = "${selectedClip.name}.m4a",
                                                startAtMs = 0L,
                                                durationMs = selectedClip.timelineDurationMs
                                            )
                                            onUpdateProject(project.copy(audioTracks = project.audioTracks + track, updatedAtMs = System.currentTimeMillis()))
                                            Toast.makeText(context, "Extracted lossless audio: ${file.name}", Toast.LENGTH_LONG).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "Extract failed: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Emerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = PrimeColors.Bg)
                                Spacer(Modifier.width(6.dp))
                                Text("Extract Audio → .m4a (Free Forever)", color = PrimeColors.Bg, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Text("Select a video clip to adjust volume or extract lossless audio.", color = PrimeColors.Muted)
                    }
                    project.audioTracks.forEach { aud ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PrimeColors.SurfaceAlt,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(aud.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Duration ${formatShortTime(aud.durationMs)} · Vol ${(aud.volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = PrimeColors.Muted)
                                }
                                IconButton(onClick = {
                                    onUpdateProject(project.copy(audioTracks = project.audioTracks.filterNot { it.id == aud.id }))
                                }) {
                                    Icon(Icons.Rounded.Delete, "Remove Audio", tint = PrimeColors.Rose)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgePill(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(5.dp), color = color.copy(alpha = 0.85f)) {
        Text(text, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = PrimeColors.Bg, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
    }
}

@Composable
private fun SmallActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = PrimeColors.SurfaceAlt,
        border = BorderStroke(1.dp, PrimeColors.Border),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 11.sp, color = tint, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun TimelineTrackRow(label: String, color: Color, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Surface(shape = RoundedCornerShape(4.dp), color = color.copy(0.2f), modifier = Modifier.width(34.dp)) {
            Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 4.dp))
        }
        Spacer(Modifier.width(6.dp))
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(String.format(java.util.Locale.US, "%.2f", value), fontSize = 11.sp, color = PrimeColors.Amber)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = PrimeColors.Amber, activeTrackColor = PrimeColors.Amber)
        )
    }
}

@Composable
private fun ToneCurvePreview(low: Float, mid: Float, high: Float) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .background(PrimeColors.SurfaceAlt, RoundedCornerShape(10.dp))
            .border(1.dp, PrimeColors.Border, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        val w = size.width
        val h = size.height
        drawLine(PrimeColors.Border, Offset(0f, h), Offset(w, 0f), strokeWidth = 2f)
        val path = Path().apply {
            moveTo(0f, h)
            cubicTo(w * 0.25f, h * (1f - low), w * 0.5f, h * (1f - mid), w * 0.75f, h * (1f - high))
            lineTo(w, 0f)
        }
        drawPath(path, PrimeColors.Cyan, style = Stroke(width = 4f, cap = StrokeCap.Round))
        drawCircle(PrimeColors.Amber, 6f, Offset(w * 0.25f, h * (1f - low)))
        drawCircle(PrimeColors.Amber, 6f, Offset(w * 0.5f, h * (1f - mid)))
        drawCircle(PrimeColors.Amber, 6f, Offset(w * 0.75f, h * (1f - high)))
    }
}

@Composable
private fun BezierGraphEditor(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    onChange: (Float, Float, Float, Float) -> Unit
) {
    var draggingHandle by remember { mutableIntStateOf(0) }
    val cur = floatArrayOf(x1, y1, x2, y2)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .background(PrimeColors.SurfaceAlt, RoundedCornerShape(12.dp))
            .border(1.dp, PrimeColors.Border, RoundedCornerShape(12.dp))
            .padding(14.dp)
            .pointerInput(x1, y1, x2, y2) {
                detectDragGestures(
                    onDragStart = { pos ->
                        val p1 = Offset(cur[0] * size.width, (1f - cur[1]) * size.height)
                        val p2 = Offset(cur[2] * size.width, (1f - cur[3]) * size.height)
                        draggingHandle = if (hypot(pos.x - p1.x, pos.y - p1.y) <= hypot(pos.x - p2.x, pos.y - p2.y)) 1 else 2
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val ny = (1f - change.position.y / size.height.toFloat()).coerceIn(-0.4f, 1.6f)
                        if (draggingHandle == 1) onChange(nx, ny, cur[2], cur[3])
                        else if (draggingHandle == 2) onChange(cur[0], cur[1], nx, ny)
                    },
                    onDragEnd = { draggingHandle = 0 },
                    onDragCancel = { draggingHandle = 0 }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(PrimeColors.Border, style = Stroke(width = 1.5f))
            drawLine(PrimeColors.Border, Offset(0f, h), Offset(w, 0f), strokeWidth = 1.5f)
            val p1 = Offset(x1 * w, (1f - y1) * h)
            val p2 = Offset(x2 * w, (1f - y2) * h)
            drawLine(PrimeColors.Cyan.copy(0.6f), Offset(0f, h), p1, strokeWidth = 2f)
            drawLine(PrimeColors.Amber.copy(0.6f), Offset(w, 0f), p2, strokeWidth = 2f)
            val curve = Path().apply {
                moveTo(0f, h)
                cubicTo(p1.x, p1.y, p2.x, p2.y, w, 0f)
            }
            drawPath(curve, PrimeColors.Text, style = Stroke(width = 4f, cap = StrokeCap.Round))
            drawCircle(PrimeColors.Cyan, 9f, p1)
            drawCircle(PrimeColors.Amber, 9f, p2)
        }
        Text(
            "Drag handles · cubic-bezier(${String.format(java.util.Locale.US, "%.2f", x1)}, ${String.format(java.util.Locale.US, "%.2f", y1)}, ${String.format(java.util.Locale.US, "%.2f", x2)}, ${String.format(java.util.Locale.US, "%.2f", y2)})",
            fontSize = 9.sp,
            color = PrimeColors.Muted,
            modifier = Modifier.align(Alignment.BottomEnd)
        )
    }
}

private fun formatShortTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format(java.util.Locale.US, "%d:%02d.%d", m, s, tenths)
}

private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()

private fun readBoundedText(context: Context, uri: Uri, maxBytes: Int): String {
    val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot read file")
    return stream.use { input ->
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            require(total <= maxBytes) { "File exceeds ${maxBytes / (1024 * 1024)} MB limit" }
            out.write(buf, 0, n)
        }
        out.toString(Charsets.UTF_8.name())
    }
}

private fun loadPreviewBitmap(context: Context, uri: Uri, isImage: Boolean, timeMs: Long): Bitmap? = runCatching {
    if (isImage) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } else {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            val frame = mmr.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return@runCatching null
            scaleDownBitmap(frame, 360)
        } finally {
            runCatching { mmr.release() }
        }
    }
}.getOrNull()

private fun scaleDownBitmap(src: Bitmap, maxEdge: Int): Bitmap {
    val maxDim = maxOf(src.width, src.height)
    if (maxDim <= maxEdge) return src
    val scale = maxEdge.toFloat() / maxDim.toFloat()
    return Bitmap.createScaledBitmap(src, (src.width * scale).toInt().coerceAtLeast(1), (src.height * scale).toInt().coerceAtLeast(1), true)
}

private fun applyLutToBitmap(src: Bitmap, lut: CubeLut3D, intensity: Float): Bitmap {
    val scaled = scaleDownBitmap(src, 240)
    val w = scaled.width
    val h = scaled.height
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    val inv = 1f - intensity
    for (i in pixels.indices) {
        val c = pixels[i]
        val a = c and 0xFF000000.toInt()
        val r = ((c shr 16) and 0xFF) / 255f
        val g = ((c shr 8) and 0xFF) / 255f
        val b = (c and 0xFF) / 255f
        val mapped = lut.sample(r, g, b)
        val nr = ((r * inv + mapped[0] * intensity) * 255f).toInt().coerceIn(0, 255)
        val ng = ((g * inv + mapped[1] * intensity) * 255f).toInt().coerceIn(0, 255)
        val nb = ((b * inv + mapped[2] * intensity) * 255f).toInt().coerceIn(0, 255)
        pixels[i] = a or (nr shl 16) or (ng shl 8) or nb
    }
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
}
