package com.primecut.editor.engine

import com.primecut.editor.model.TextAnimation
import com.primecut.editor.model.TextOverlayClip

/**
 * Real SRT subtitle parser & exporter (free forever, compatible with Whisper & external captions).
 */
object SrtManager {
    private val TIME_RE = Regex(
        """(\d{2}):(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})[,.](\d{3})"""
    )

    fun parseToOverlays(srtContent: String): List<TextOverlayClip> {
        val cleaned = srtContent.removePrefix("\uFEFF").replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) return emptyList()
        val blocks = cleaned.split(Regex("\n{2,}"))
        val result = ArrayList<TextOverlayClip>()
        for (block in blocks) {
            if (result.size >= 500) break
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.size < 2) continue
            val timeIdx = lines.indexOfFirst { TIME_RE.containsMatchIn(it) }
            if (timeIdx < 0 || timeIdx + 1 >= lines.size) continue
            val m = TIME_RE.find(lines[timeIdx]) ?: continue
            val startMs = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val endMs = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            if (endMs <= startMs) continue
            val text = lines.drop(timeIdx + 1).joinToString("\n").take(240)
            result.add(
                TextOverlayClip(
                    text = text,
                    startAtMs = startMs,
                    durationMs = (endMs - startMs).coerceAtLeast(300L),
                    fontSizeSp = 24f,
                    animation = TextAnimation.POP
                )
            )
        }
        return result
    }

    fun exportFromOverlays(overlays: List<TextOverlayClip>): String {
        val sb = StringBuilder()
        overlays.sortedBy { it.startAtMs }.forEachIndexed { idx, clip ->
            sb.appendLine(idx + 1)
            sb.appendLine("${formatMs(clip.startAtMs)} --> ${formatMs(clip.startAtMs + clip.durationMs)}")
            sb.appendLine(clip.text)
            sb.appendLine()
        }
        return sb.toString()
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()

    fun formatMs(totalMs: Long): String {
        val safe = totalMs.coerceAtLeast(0L)
        val h = safe / 3_600_000L
        val m = (safe % 3_600_000L) / 60_000L
        val s = (safe % 60_000L) / 1_000L
        val ms = safe % 1_000L
        return String.format(java.util.Locale.US, "%02d:%02d:%02d,%03d", h, m, s, ms)
    }
}
