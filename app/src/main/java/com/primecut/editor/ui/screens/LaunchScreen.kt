package com.primecut.editor.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primecut.editor.ui.theme.PrimeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class BokehDot(
    var x: Float,
    var y: Float,
    val r: Float,
    val speed: Float,
    val color: Color,
    val alpha: Float
)

private data class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val size: Float,
    val color: Color
)

/**
 * Interactive 60fps cinema-aperture & razor-prism launch screen for PrimeCut.
 * Drag anywhere to tilt light rays and stir bokeh dust; tap Open Studio for a prism burst.
 */
@Composable
fun LaunchScreen(onEnter: () -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val bladeProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleScale = remember { Animatable(0.76f) }
    val exitAlpha = remember { Animatable(1f) }

    var touchPos by remember { mutableStateOf<Offset?>(null) }
    var bursting by remember { mutableStateOf(false) }
    var tick by remember { mutableLongStateOf(0L) }
    var centerRef by remember { mutableStateOf(Offset.Zero) }

    val bokeh = remember {
        List(36) { i ->
            BokehDot(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                r = 3f + Random.nextFloat() * 14f,
                speed = 0.015f + Random.nextFloat() * 0.04f,
                color = if (i % 3 == 0) PrimeColors.Amber else PrimeColors.Cyan,
                alpha = 0.07f + Random.nextFloat() * 0.16f
            )
        }
    }
    val sparks = remember { mutableStateListOf<Spark>() }

    val inf = rememberInfiniteTransition(label = "pc_launch")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "spin")
    val breath by inf.animateFloat(0.95f, 1.05f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")

    fun triggerBurst() {
        if (bursting) return
        bursting = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        repeat(56) { i ->
            val a = i * 2f * PI.toFloat() / 56f + Random.nextFloat() * 0.15f
            val spd = 7f + Random.nextFloat() * 20f
            sparks.add(
                Spark(
                    x = centerRef.x,
                    y = centerRef.y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    life = 1f,
                    size = 3.5f + Random.nextFloat() * 7f,
                    color = when {
                        i % 3 == 0 -> PrimeColors.Amber
                        i % 2 == 0 -> PrimeColors.Cyan
                        else -> Color.White
                    }
                )
            )
        }
        scope.launch {
            delay(180)
            exitAlpha.animateTo(0f, tween(360))
            onEnter()
        }
    }

    LaunchedEffect(Unit) {
        launch { bladeProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        delay(200)
        launch { titleAlpha.animateTo(1f, tween(520)) }
        launch { titleScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    }

    LaunchedEffect(Unit) {
        var prev = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (prev == 0L) 0.016f else ((ns - prev) / 1e9f).coerceIn(0.001f, 0.05f)
                prev = ns
                for (b in bokeh) {
                    b.y -= b.speed * dt
                    if (b.y < -0.05f) {
                        b.y = 1.05f
                        b.x = Random.nextFloat()
                    }
                }
                val it = sparks.listIterator()
                while (it.hasNext()) {
                    val s = it.next()
                    s.x += s.vx; s.y += s.vy
                    s.vx *= 0.95f; s.vy *= 0.95f
                    s.life -= dt * 1.5f
                    if (s.life <= 0f) it.remove()
                }
                tick = ns
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1F160A), PrimeColors.Bg, Color(0xFF050608)),
                    radius = 1200f
                )
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { touchPos = it },
                    onDrag = { ch, _ -> ch.consume(); touchPos = ch.position },
                    onDragEnd = { touchPos = null },
                    onDragCancel = { touchPos = null }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { pos ->
                    touchPos = pos
                    repeat(12) {
                        val a = Random.nextFloat() * 2f * PI.toFloat()
                        val spd = 3f + Random.nextFloat() * 8f
                        sparks.add(Spark(pos.x, pos.y, cos(a) * spd, sin(a) * spd, 0.8f, 3f + Random.nextFloat() * 4f, PrimeColors.Amber))
                    }
                })
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (tick < 0L) return@Canvas
            val center = Offset(size.width / 2f, size.height * 0.43f)
            centerRef = center
            val minDim = size.minDimension
            val tp = touchPos

            // Drifting cinema bokeh dust
            for (b in bokeh) {
                val shiftX = if (tp != null) (tp.x - center.x) * 0.04f else 0f
                drawCircle(
                    color = b.color.copy(alpha = b.alpha),
                    radius = b.r,
                    center = Offset(b.x * size.width + shiftX, b.y * size.height)
                )
            }

            // Light beams toward touch point
            if (tp != null) {
                drawLine(
                    brush = Brush.linearGradient(listOf(PrimeColors.Amber.copy(alpha = 0.4f), Color.Transparent), center, tp),
                    start = center,
                    end = tp,
                    strokeWidth = 3f
                )
            }

            // Rotating shutter aperture ring
            val outerR = minDim * 0.28f * breath
            rotate(spin, center) {
                for (i in 0 until 8) {
                    drawArc(
                        color = (if (i % 2 == 0) PrimeColors.Cyan else PrimeColors.Amber).copy(alpha = 0.26f),
                        startAngle = i * 45f,
                        sweepAngle = 22f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerR, center.y - outerR),
                        size = Size(outerR * 2f, outerR * 2f),
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Film frame emblem
            val fw = minDim * 0.34f * bladeProgress.value
            val fh = fw * 0.72f
            val fLeft = center.x - fw / 2f
            val fTop = center.y - fh / 2f
            drawRoundRect(
                color = PrimeColors.Cyan,
                topLeft = Offset(fLeft, fTop),
                size = Size(fw, fh),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 9f)
            )

            // Diagonal razor cut beam
            val cutLen = fw * 0.78f * bladeProgress.value
            drawLine(
                brush = Brush.linearGradient(listOf(PrimeColors.Amber, Color.White, PrimeColors.Amber)),
                start = Offset(center.x - cutLen, center.y + cutLen * 0.56f),
                end = Offset(center.x + cutLen, center.y - cutLen * 0.56f),
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )

            // Play prism triangle
            val pSize = minDim * 0.085f * bladeProgress.value * breath
            val playPath = Path().apply {
                moveTo(center.x - pSize * 0.5f, center.y - pSize * 0.85f)
                lineTo(center.x + pSize * 0.95f, center.y)
                lineTo(center.x - pSize * 0.5f, center.y + pSize * 0.85f)
                close()
            }
            drawPath(playPath, color = Color.White)

            // Sparks
            for (s in sparks) {
                drawCircle(
                    color = s.color.copy(alpha = s.life.coerceIn(0f, 1f)),
                    radius = s.size * s.life.coerceAtLeast(0.2f),
                    center = Offset(s.x, s.y)
                )
            }
        }

        // Top badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PrimeColors.Amber.copy(alpha = 0.16f)
            ) {
                Text(
                    "FREE · 4K · ZERO WATERMARK",
                    color = PrimeColors.Amber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = PrimeColors.SurfaceAlt.copy(alpha = 0.85f),
                modifier = Modifier.clickable { onEnter() }
            ) {
                Text(
                    "Skip",
                    color = PrimeColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom wordmark + CTA
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 28.dp, vertical = 48.dp)
                .alpha(titleAlpha.value)
                .scale(titleScale.value),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "PrimeCut",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1).sp,
                color = PrimeColors.Text
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "100% offline. Custom .cube LUTs, JSON templates,\nAE keyframes & Bezier graphs. Zero AI bloat.",
                fontSize = 13.sp,
                color = PrimeColors.Muted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrimeColors.Amber,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clickable { triggerBurst() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Open Studio",
                        color = PrimeColors.AmberDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
