package com.primecut.editor.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.primecut.editor.engine.TemplateManager
import com.primecut.editor.engine.VideoExporter
import com.primecut.editor.model.ExportConfig
import com.primecut.editor.model.PrimeCutProject
import com.primecut.editor.model.ResolutionPreset
import com.primecut.editor.ui.theme.PrimeColors
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    project: PrimeCutProject,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var config by remember { mutableStateOf(ExportConfig()) }
    val caps = remember(config.useHevc) { VideoExporter.probeEncoderCapabilities(config.useHevc) }
    val (targetW, targetH) = remember(project.aspectRatio, config.resolution) {
        VideoExporter.getTargetDimensions(project, config.resolution)
    }

    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var savedLocation by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val cancelFlag = remember { AtomicBoolean(false) }

    val saveTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val json = TemplateManager.exportProjectAsTemplate(project, project.name)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Cannot open destination file")
            Toast.makeText(context, "Exported template JSON", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Template export failed: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!exporting) onDismiss()
        },
        sheetState = sheetState,
        containerColor = PrimeColors.Surface,
        contentColor = PrimeColors.Text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Movie, null, tint = PrimeColors.Amber)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Video", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = { if (!exporting) onDismiss() }) {
                    Icon(Icons.Rounded.Close, "Close")
                }
            }

            // Hardware capability readout
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PrimeColors.SurfaceAlt,
                border = BorderStroke(1.dp, if (caps.supports4k) PrimeColors.Emerald.copy(0.45f) else PrimeColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (caps.supports4k) "Hardware 4K Encoder Detected" else "Max Encoder: ${caps.maxWidth}×${caps.maxHeight}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (caps.supports4k) PrimeColors.Emerald else PrimeColors.Amber
                    )
                    Text(
                        "${caps.codecName} · HEVC ${if (caps.supportsHevc) "Available" else "Not reported"} · Target ${targetW}×${targetH}",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimeColors.Muted
                    )
                    Text(
                        "Lossless multi-clip trim & concat preserves source quality up to 4K 60fps with zero watermark. Per-frame EGL burn-in of LUT/effects/captions is planned next.",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimeColors.Muted.copy(alpha = 0.85f)
                    )
                }
            }

            Text("Resolution", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ResolutionPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = config.resolution == preset,
                        onClick = {
                            if (!exporting) config = config.copy(resolution = preset, bitrateMbps = preset.recommendedMbps)
                        },
                        label = { Text(preset.label.substringBefore(' '), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimeColors.Amber.copy(0.22f),
                            selectedLabelColor = PrimeColors.Amber
                        )
                    )
                }
            }

            Text("Frame Rate & Codec", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(24, 30, 60).forEach { fps ->
                    FilterChip(
                        selected = config.fps == fps,
                        onClick = { if (!exporting) config = config.copy(fps = fps) },
                        label = { Text("${fps}fps") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimeColors.Cyan.copy(0.2f),
                            selectedLabelColor = PrimeColors.Cyan
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = !config.useHevc,
                    onClick = { if (!exporting) config = config.copy(useHevc = false) },
                    label = { Text("H.264") }
                )
                FilterChip(
                    selected = config.useHevc,
                    enabled = caps.supportsHevc,
                    onClick = { if (!exporting) config = config.copy(useHevc = true) },
                    label = { Text("HEVC") }
                )
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Target Bitrate", style = MaterialTheme.typography.titleMedium)
                    Text("${config.bitrateMbps} Mbps", color = PrimeColors.Amber, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = config.bitrateMbps.toFloat(),
                    onValueChange = { if (!exporting) config = config.copy(bitrateMbps = it.toInt()) },
                    valueRange = 4f..80f,
                    colors = SliderDefaults.colors(thumbColor = PrimeColors.Amber, activeTrackColor = PrimeColors.Amber)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Include Audio Track", style = MaterialTheme.typography.titleMedium)
                    Text("Copies clip audio losslessly", style = MaterialTheme.typography.labelMedium, color = PrimeColors.Muted)
                }
                Switch(
                    checked = config.includeAudio,
                    onCheckedChange = { if (!exporting) config = config.copy(includeAudio = it) }
                )
            }

            if (exporting || savedLocation != null || errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrimeColors.SurfaceAlt,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (exporting) {
                            LinearProgressIndicator(
                                progress = { progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = PrimeColors.Amber,
                                trackColor = PrimeColors.Border
                            )
                            Text(statusText, style = MaterialTheme.typography.bodyMedium)
                        }
                        savedLocation?.let { loc ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = PrimeColors.Emerald)
                                Spacer(Modifier.width(6.dp))
                                Text("Saved watermark-free: $loc", style = MaterialTheme.typography.bodyMedium, color = PrimeColors.Emerald)
                            }
                        }
                        errorMessage?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodyMedium, color = PrimeColors.Rose)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val safe = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "primecut" }
                        saveTemplateLauncher.launch("${safe}_template.json")
                    },
                    enabled = !exporting,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Save Template")
                }

                if (exporting) {
                    Button(
                        onClick = { cancelFlag.set(true) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Rose)
                    ) {
                        Text("Cancel Export", color = PrimeColors.Bg, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = {
                            cancelFlag.set(false)
                            savedLocation = null
                            errorMessage = null
                            exporting = true
                            progress = 0.02f
                            statusText = "Starting export..."
                            scope.launch {
                                val res = VideoExporter.exportProject(
                                    context = context,
                                    project = project,
                                    config = config,
                                    isCancelled = { cancelFlag.get() },
                                    onProgress = { p, msg ->
                                        progress = p
                                        statusText = msg
                                    }
                                )
                                exporting = false
                                res.onSuccess { path ->
                                    savedLocation = path
                                    Toast.makeText(context, "Exported to $path", Toast.LENGTH_LONG).show()
                                }.onFailure { err ->
                                    errorMessage = err.localizedMessage ?: "Export failed"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Amber)
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = PrimeColors.AmberDark)
                        Spacer(Modifier.width(4.dp))
                        Text("Export MP4", color = PrimeColors.AmberDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}
