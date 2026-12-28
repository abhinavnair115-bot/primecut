package com.primecut.editor.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.primecut.editor.engine.ProjectStore
import com.primecut.editor.engine.TemplateManager
import com.primecut.editor.model.CustomLutMeta
import com.primecut.editor.model.PrimeCutTemplate
import com.primecut.editor.ui.theme.PrimeColors

@Composable
fun TemplatesScreen(
    onApplyTemplate: (PrimeCutTemplate) -> Unit,
    onLutsChanged: () -> Unit
) {
    val context = LocalContext.current
    var customTemplates by remember { mutableStateOf(ProjectStore.listCustomTemplates()) }
    var customLuts by remember { mutableStateOf(ProjectStore.listLuts()) }

    fun readBoundedUtf8(uri: android.net.Uri, maxBytes: Int): String {
        val stream = context.contentResolver.openInputStream(uri) ?: error("Cannot read file")
        return stream.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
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

    val importTemplateLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = readBoundedUtf8(uri, 2 * 1024 * 1024)
            val tpl = ProjectStore.saveTemplate(content)
            customTemplates = ProjectStore.listCustomTemplates()
            Toast.makeText(context, "Imported template: ${tpl.name}", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Import failed: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    val importLutLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = readBoundedUtf8(uri, 16 * 1024 * 1024)
            val meta = ProjectStore.saveLut(content, "Custom LUT")
            customLuts = ProjectStore.listLuts()
            onLutsChanged()
            Toast.makeText(context, "Loaded .cube LUT: ${meta.name} (${meta.size}³)", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "LUT error: ${it.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Templates & 3D LUTs", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Import your own .cube LUTs & JSON templates. Zero cloud feed, zero NSFW risk.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { importLutLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Amber)
                ) {
                    Icon(Icons.Rounded.ColorLens, null, tint = PrimeColors.AmberDark)
                    Spacer(Modifier.width(6.dp))
                    Text("Upload .cube LUT", color = PrimeColors.AmberDark, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { importTemplateLauncher.launch(arrayOf("application/json", "*/*")) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Upload, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Template")
                }
            }
        }

        if (customLuts.isNotEmpty()) {
            item {
                Text("Uploaded .cube LUTs (${customLuts.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(customLuts, key = { it.filePath }) { lut: CustomLutMeta ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, PrimeColors.Cyan.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(lut.name, style = MaterialTheme.typography.titleMedium)
                            Text("3D LUT · ${lut.size}×${lut.size}×${lut.size}", style = MaterialTheme.typography.labelMedium, color = PrimeColors.Cyan)
                        }
                        Text("Ready in Editor", style = MaterialTheme.typography.labelMedium, color = PrimeColors.Emerald)
                    }
                }
            }
        }

        item {
            Text("Templates (${customTemplates.size + TemplateManager.builtInTemplates.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(customTemplates + TemplateManager.builtInTemplates, key = { it.id }) { tpl ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, PrimeColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${tpl.category} · ${tpl.aspectRatio.label} · ${tpl.transition.label}", style = MaterialTheme.typography.labelMedium, color = PrimeColors.Amber)
                        Spacer(Modifier.height(2.dp))
                        Text(tpl.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onApplyTemplate(tpl) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimeColors.Cyan)
                    ) {
                        Text("Use", color = PrimeColors.CyanDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
