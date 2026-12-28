package com.primecut.editor.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

/**
 * Lossless on-device "Extract Audio" engine using MediaExtractor + MediaMuxer.
 * 100% free forever — extracts audio tracks directly to .m4a without re-encoding or uploading.
 */
object AudioExtractor {
    suspend fun extractToM4a(context: Context, videoUri: Uri, outputName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = outputName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(48).ifBlank { "audio" }
                val outDir = File(context.filesDir, "extracted_audio").apply { mkdirs() }
                val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.m4a")

                val extractor = MediaExtractor()
                try {
                    extractor.setDataSource(context, videoUri, null)
                    var audioTrackIdx = -1
                    var audioFormat: MediaFormat? = null
                    for (i in 0 until extractor.trackCount) {
                        val fmt = extractor.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                        if (mime.startsWith("audio/")) {
                            audioTrackIdx = i
                            audioFormat = fmt
                            break
                        }
                    }
                    require(audioTrackIdx >= 0 && audioFormat != null) { "No audio track found in video." }

                    extractor.selectTrack(audioTrackIdx)
                    val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                    try {
                        val outTrack = muxer.addTrack(audioFormat)
                        muxer.start()
                        val bufSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
                        } else {
                            256 * 1024
                        }
                        val buffer = ByteBuffer.allocate(bufSize)
                        val info = MediaCodec.BufferInfo()
                        while (true) {
                            buffer.clear()
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) break
                            info.offset = 0
                            info.size = sampleSize
                            info.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                            info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                                MediaCodec.BUFFER_FLAG_KEY_FRAME
                            } else 0
                            muxer.writeSampleData(outTrack, buffer, info)
                            extractor.advance()
                        }
                        muxer.stop()
                    } finally {
                        runCatching { muxer.release() }
                    }
                } finally {
                    runCatching { extractor.release() }
                }
                outFile
            }
        }
}
