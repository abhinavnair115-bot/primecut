package com.primecut.editor.engine

import com.primecut.editor.PrimeCutApp
import com.primecut.editor.model.CustomLutMeta
import com.primecut.editor.model.PrimeCutTemplate
import java.io.File

/**
 * Local-first storage for uploaded .cube LUTs and imported JSON templates.
 * Enforces safe filenames to prevent path-traversal attacks.
 */
object ProjectStore {
    private fun safeFileName(raw: String, ext: String): String {
        val base = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace("..", "_")
            .trim('_', '.')
            .take(48)
            .ifBlank { "item" }
        return if (base.endsWith(".$ext", ignoreCase = true)) base else "$base.$ext"
    }

    private fun safeChild(parent: File, fileName: String): File {
        parent.mkdirs()
        val target = File(parent, fileName)
        val parentCanonical = parent.canonicalPath
        val targetCanonical = target.canonicalPath
        require(targetCanonical.startsWith(parentCanonical + File.separator)) {
            "Invalid file path"
        }
        return target
    }

    fun saveLut(content: String, fallbackName: String): CustomLutMeta {
        val parsed = CubeLutParser.parse(content, fallbackName)
        val file = safeChild(PrimeCutApp.instance.lutsDir, safeFileName(parsed.title, "cube"))
        file.writeText(content, Charsets.UTF_8)
        return CustomLutMeta(parsed.title, parsed.size, file.absolutePath)
    }

    fun loadLutByName(name: String): CubeLut3D? {
        val meta = listLuts().firstOrNull { it.name == name } ?: return null
        val file = File(meta.filePath)
        val parentCanonical = PrimeCutApp.instance.lutsDir.canonicalPath
        if (!file.exists() || !file.canonicalPath.startsWith(parentCanonical + File.separator)) return null
        return runCatching { CubeLutParser.parse(file.readText(Charsets.UTF_8), meta.name) }.getOrNull()
    }

    fun listLuts(): List<CustomLutMeta> {
        return PrimeCutApp.instance.lutsDir.listFiles()
            ?.filter { it.extension.equals("cube", ignoreCase = true) }
            ?.mapNotNull { f ->
                runCatching {
                    val lut = CubeLutParser.parse(f.readText(Charsets.UTF_8), f.nameWithoutExtension)
                    CustomLutMeta(lut.title, lut.size, f.absolutePath)
                }.getOrNull()
            }
            ?: emptyList()
    }

    fun saveTemplate(json: String): PrimeCutTemplate {
        val tpl = TemplateManager.parseTemplateJson(json)
        val file = safeChild(PrimeCutApp.instance.templatesDir, safeFileName(tpl.name, "json"))
        file.writeText(json, Charsets.UTF_8)
        return tpl
    }

    fun listCustomTemplates(): List<PrimeCutTemplate> {
        return PrimeCutApp.instance.templatesDir.listFiles()
            ?.filter { it.extension.equals("json", ignoreCase = true) }
            ?.mapNotNull { f ->
                runCatching { TemplateManager.parseTemplateJson(f.readText(Charsets.UTF_8)) }.getOrNull()
            }
            ?: emptyList()
    }
}
