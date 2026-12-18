package com.stormwindos.emulator.data

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication
import com.stormwindos.emulator.model.ConsoleSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.ZipInputStream

data class RetroArchShaderPreset(
    val id: String,
    val name: String,
    val description: String,
    val path: String,
    val isBuiltIn: Boolean = true,
    @StringRes val displayNameRes: Int = 0,
    @StringRes val descriptionRes: Int = 0,
    val category: String = "custom",
    val featured: Boolean = false,
) {
    val displayName: String
        get() = if (displayNameRes != 0) StormWindosApplication.appString(displayNameRes) else name

    fun localizedName(@Suppress("UNUSED_PARAMETER") context: Context): String =
        if (displayNameRes != 0) StormWindosApplication.appString(displayNameRes) else name

    @Composable
    fun localizedName(): String =
        if (displayNameRes != 0) stringResource(displayNameRes) else name

    @Composable
    fun localizedDescription(): String =
        if (descriptionRes != 0) stringResource(descriptionRes) else description
}

data class ShaderPassChoice(
    val fileName: String,
    val relativePath: String,
    val absolutePath: String,
    val category: String,
    val format: String, // "GLSL" | "Slang"
)

data class OnlineShaderEntry(
    val id: String,
    val name: String,
    val repo: String, // "libretro/slang-shaders" | "libretro/glsl-shaders"
    val branch: String,
    val presetRepoPath: String,
    val category: String,
    val format: String,
)

object ShaderRepository {
    private data class BuiltInDef(
        val file: String,
        val fallbackTitle: String,
        val fallbackDesc: String,
        @StringRes val displayNameRes: Int = 0,
        @StringRes val descRes: Int = 0,
    )

    private val BUILT_INS = listOf(
        BuiltInDef("dot.slangp", "dot.glsl / dot.slang (Dot Matrix)", "Themaister handheld LCD dot-matrix shader"),
        BuiltInDef("crt-lottes.slangp", "CRT Lottes", "Aperture grille CRT with halation bloom"),
        BuiltInDef("crt-geom.slangp", "CRT Geom", "Curved shadow-mask CRT geometry"),
        BuiltInDef("crt-easymode.slangp", "CRT Easymode", "Balanced scanlines with sharp pixel edges"),
        BuiltInDef("zfast-crt.slangp", "zFast CRT", "Lightweight CRT scanline & mask shader"),
        BuiltInDef("crt-scanlines.slangp", "CRT Scanlines", "Classic retro CRT scanlines", R.string.shader_name_crt, R.string.shader_desc_crt),
        BuiltInDef("lcd-grid-v2.slangp", "LCD Grid v2", "RetroArch LCD grid pixel matrix"),
        BuiltInDef("lcd3x-sharp.slangp", "LCD 3x Sharp", "Crisp 3x LCD subpixel matrix", R.string.shader_name_lcd3x, R.string.shader_desc_lcd3x),
        BuiltInDef("pixellate.slangp", "Pixellate", "Subpixel-accurate sharp pixel art scaling"),
        BuiltInDef("scale2x.slangp", "Scale2x (EPX)", "Smooth retro pixel-art edge scaler"),
        BuiltInDef("xbrz-smooth.slangp", "xBRZ Smooth", "Edge-preserving xBRZ scaler", R.string.shader_name_xbrz, R.string.shader_desc_xbrz),
        BuiltInDef("sharp-bilinear.slangp", "Sharp Bilinear", "Crisp bilinear pixel upscaling", R.string.shader_name_sharp_bilinear, R.string.shader_desc_sharp_bilinear),
        BuiltInDef("ntsc-composite.slangp", "NTSC Composite", "Retro analog NTSC chroma bleed"),
        BuiltInDef("vhs-retro.slangp", "VHS Retro", "VHS tracking chroma & film grain"),
        BuiltInDef("vibrant-hd.slangp", "Vibrant HD", "High-contrast vibrant color grading", R.string.shader_name_vibrant, R.string.shader_desc_vibrant),
        BuiltInDef("grayscale-pocket.slangp", "Grayscale Pocket", "Classic monochrome handheld tone", R.string.shader_name_pocket, R.string.shader_desc_pocket),
        BuiltInDef("fsr1-easu-rcas.slangp", "AMD FSR 1 (EASU + RCAS)", "Edge-adaptive spatial upscaler", R.string.filter_fsr1, R.string.shader_desc_fsr1),
        BuiltInDef("fsr3-temporal-rcas.slangp", "AMD FSR 3 (Temporal + RCAS)", "Temporal anti-aliased upscaler", R.string.filter_fsr3, R.string.shader_desc_fsr3),
    )

    private val CURATED_ONLINE_SHADERS = listOf(
        OnlineShaderEntry("dot_glsl", "handheld/dot.glslp", "libretro/glsl-shaders", "master", "handheld/dot.glslp", "handheld", "GLSL"),
        OnlineShaderEntry("dot_slang", "handheld/dot.slangp", "libretro/slang-shaders", "master", "handheld/dot.slangp", "handheld", "Slang"),
        OnlineShaderEntry("lcd_grid_v2_glsl", "handheld/lcd-grid-v2.glslp", "libretro/glsl-shaders", "master", "handheld/lcd-grid-v2.glslp", "handheld", "GLSL"),
        OnlineShaderEntry("crt_lottes_glsl", "crt/crt-lottes.glslp", "libretro/glsl-shaders", "master", "crt/crt-lottes.glslp", "crt", "GLSL"),
        OnlineShaderEntry("crt_geom_glsl", "crt/crt-geom.glslp", "libretro/glsl-shaders", "master", "crt/crt-geom.glslp", "crt", "GLSL"),
        OnlineShaderEntry("crt_easymode_glsl", "crt/crt-easymode.glslp", "libretro/glsl-shaders", "master", "crt/crt-easymode.glslp", "crt", "GLSL"),
        OnlineShaderEntry("zfast_crt_glsl", "crt/zfast-crt.glslp", "libretro/glsl-shaders", "master", "crt/zfast-crt.glslp", "crt", "GLSL"),
        OnlineShaderEntry("crt_lottes_slang", "crt/crt-lottes.slangp", "libretro/slang-shaders", "master", "crt/crt-lottes.slangp", "crt", "Slang"),
        OnlineShaderEntry("crt_geom_slang", "crt/crt-geom.slangp", "libretro/slang-shaders", "master", "crt/crt-geom.slangp", "crt", "Slang"),
        OnlineShaderEntry("crt_easymode_slang", "crt/crt-easymode.slangp", "libretro/slang-shaders", "master", "crt/crt-easymode.slangp", "crt", "Slang"),
        OnlineShaderEntry("zfast_crt_slang", "crt/zfast_crt.slangp", "libretro/slang-shaders", "master", "crt/zfast_crt.slangp", "crt", "Slang"),
        OnlineShaderEntry("crt_hyllian_slang", "crt/crt-hyllian.slangp", "libretro/slang-shaders", "master", "crt/crt-hyllian.slangp", "crt", "Slang"),
        OnlineShaderEntry("pixellate_slang", "pixel-art-scaling/pixellate.slangp", "libretro/slang-shaders", "master", "pixel-art-scaling/pixellate.slangp", "pixel-art-scaling", "Slang"),
        OnlineShaderEntry("sharp_bilinear_slang", "pixel-art-scaling/sharp-bilinear.slangp", "libretro/slang-shaders", "master", "pixel-art-scaling/sharp-bilinear.slangp", "pixel-art-scaling", "Slang"),
        OnlineShaderEntry("xbrz_4x_slang", "xbrz/xbrz-freescale.slangp", "libretro/slang-shaders", "master", "xbrz/xbrz-freescale.slangp", "xbrz", "Slang"),
        OnlineShaderEntry("scalefx_slang", "scalefx/scalefx.slangp", "libretro/slang-shaders", "master", "scalefx/scalefx.slangp", "scalefx", "Slang"),
        OnlineShaderEntry("ntsc_320_slang", "ntsc/ntsc-320px.slangp", "libretro/slang-shaders", "master", "ntsc/ntsc-320px.slangp", "ntsc", "Slang"),
        OnlineShaderEntry("vhs_slang", "vhs/vhs.slangp", "libretro/slang-shaders", "master", "vhs/vhs.slangp", "vhs", "Slang"),
        OnlineShaderEntry("smaa_slang", "anti-aliasing/smaa.slangp", "libretro/slang-shaders", "master", "anti-aliasing/smaa.slangp", "anti-aliasing", "Slang"),
    )

    fun shadersDir(context: Context): File = File(context.filesDir, "shaders").apply { mkdirs() }
    fun customShadersDir(context: Context): File = File(shadersDir(context), "custom").apply { mkdirs() }
    fun onlineShadersDir(context: Context): File = File(shadersDir(context), "online").apply { mkdirs() }
    fun transpiledShadersDir(context: Context): File = File(shadersDir(context), "transpiled").apply { mkdirs() }
    fun activeChainPresetFile(context: Context, system: ConsoleSystem): File =
        File(shadersDir(context), "active_${system.name.lowercase(Locale.ROOT)}.slangp")

    fun ensureExtracted(context: Context) {
        val dir = shadersDir(context)
        runCatching {
            val verFile = File(dir, ".extracted_ver_11000")
            val curVer = com.stormwindos.emulator.BuildConfig.VERSION_CODE.toString()
            val forceRefresh = !verFile.isFile || verFile.readText().trim() != curVer
            extractAssetFolderRecursive(context, "shaders", dir, forceRefresh)
            verFile.writeText(curVer)
        }
    }

    private fun extractAssetFolderRecursive(context: Context, assetPath: String, targetDir: File, forceRefresh: Boolean) {
        val entries = context.assets.list(assetPath) ?: return
        targetDir.mkdirs()
        for (name in entries) {
            val childAsset = "$assetPath/$name"
            val subEntries = context.assets.list(childAsset)
            if (subEntries != null && subEntries.isNotEmpty()) {
                extractAssetFolderRecursive(context, childAsset, File(targetDir, name), forceRefresh)
            } else {
                val dst = File(targetDir, name)
                if (forceRefresh || !dst.exists() || dst.length() == 0L) {
                    runCatching {
                        context.assets.open(childAsset).use { input ->
                            FileOutputStream(dst).use { output -> input.copyTo(output) }
                        }
                    }
                }
            }
        }
    }

    fun listPresets(context: Context): List<RetroArchShaderPreset> {
        ensureExtracted(context)
        val dir = shadersDir(context)
        val result = ArrayList<RetroArchShaderPreset>()
        result.add(
            RetroArchShaderPreset(
                id = "",
                name = StormWindosApplication.appString(R.string.shader_off_name),
                description = StormWindosApplication.appString(R.string.shader_off_desc),
                path = "",
                isBuiltIn = true,
                displayNameRes = R.string.shader_off_name,
                descriptionRes = R.string.shader_off_desc,
            )
        )
        val builtInMap = BUILT_INS.associateBy { it.file }
        val seenPaths = HashSet<String>()
        val catalogFile = File(dir, "shaders_catalog.json")
        var loadedFromCatalog = false
        if (catalogFile.isFile) {
            runCatching {
                val arr = org.json.JSONArray(catalogFile.readText())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    val rawPresetPath = obj.optString("presetPath", obj.optString("path")).trim()
                    val slangpFallback = obj.optString("slangpFallback").trim()
                    val group = obj.optString("group", obj.optString("category", "handheld")).ifBlank { "handheld" }
                    val featured = obj.optBoolean("featured", false)
                    val title = obj.optString("name", obj.optString("title", id)).ifBlank { id }
                    val candidates = listOfNotNull(
                        slangpFallback.takeIf { it.isNotBlank() && (it.endsWith(".slangp", true) || it.endsWith(".glslp", true)) },
                        rawPresetPath.takeIf { it.isNotBlank() },
                        File(rawPresetPath).name.takeIf { it.isNotBlank() },
                        slangpFallback.takeIf { it.isNotBlank() },
                    )
                    val fileObj = candidates.map { File(dir, it) }.firstOrNull { it.exists() } ?: continue
                    val normPath = normalizeShaderPath(fileObj.absolutePath)
                    if (!seenPaths.add(normPath)) continue
                    val def = builtInMap[fileObj.name]
                    result.add(
                        RetroArchShaderPreset(
                            id = id,
                            name = if (def != null && def.displayNameRes != 0) StormWindosApplication.appString(def.displayNameRes) else title,
                            description = if (def != null && def.descRes != 0) StormWindosApplication.appString(def.descRes) else title,
                            path = fileObj.absolutePath,
                            isBuiltIn = true,
                            displayNameRes = def?.displayNameRes ?: 0,
                            descriptionRes = def?.descRes ?: 0,
                            category = group,
                            featured = featured,
                        )
                    )
                    loadedFromCatalog = true
                }
            }
        }
        val seenEffectKeys = result.mapNotNull { p ->
            if (p.path.isBlank()) null else canonicalShaderDedupeKey(p.path, p.id)
        }.toMutableSet()
        for (def in BUILT_INS) {
            val f = File(dir, def.file)
            val normPath = normalizeShaderPath(f.absolutePath)
            val effectKey = canonicalShaderDedupeKey(f.absolutePath, def.file)
            if (f.exists() && !seenPaths.contains(normPath) && !seenEffectKeys.contains(effectKey)) {
                seenPaths.add(normPath)
                seenEffectKeys.add(effectKey)
                result.add(
                    RetroArchShaderPreset(
                        id = def.file,
                        name = if (def.displayNameRes != 0) StormWindosApplication.appString(def.displayNameRes) else def.fallbackTitle,
                        description = if (def.descRes != 0) StormWindosApplication.appString(def.descRes) else def.fallbackDesc,
                        path = f.absolutePath,
                        isBuiltIn = true,
                        displayNameRes = def.displayNameRes,
                        descriptionRes = def.descRes,
                        category = when {
                            def.file.contains("crt", true) -> "crt"
                            def.file.contains("lcd", true) || def.file.contains("dot", true) || def.file.contains("pocket", true) || def.file.contains("ags", true) || def.file.contains("gbc", true) -> "handheld"
                            def.file.contains("fsr", true) || def.file.contains("xbr", true) || def.file.contains("scale", true) -> "upscale_aa"
                            def.file.contains("ntsc", true) || def.file.contains("vhs", true) || def.file.contains("vibrant", true) -> "analog_fx"
                            else -> "pixel"
                        },
                        featured = !loadedFromCatalog || def.file.contains("fsr", true),
                    )
                )
            }
        }
        listPresetFilesInTree(onlineShadersDir(context)).forEach { f ->
            val normPath = normalizeShaderPath(f.absolutePath)
            if (f.name.endsWith(".slangp", ignoreCase = true) && seenPaths.add(normPath)) {
                val rel = f.relativeTo(onlineShadersDir(context)).path.replace('\\', '/')
                result.add(
                    RetroArchShaderPreset(
                        id = "online/$rel",
                        name = f.nameWithoutExtension,
                        description = "RetroArch Online ($rel)",
                        path = f.absolutePath,
                        isBuiltIn = false,
                        category = "custom",
                    )
                )
            }
        }
        listPresetFilesInTree(customShadersDir(context)).forEach { f ->
            val normPath = normalizeShaderPath(f.absolutePath)
            if (f.name.endsWith(".slangp", ignoreCase = true) && seenPaths.add(normPath)) {
                result.add(
                    RetroArchShaderPreset(
                        id = "custom/${f.name}",
                        name = f.nameWithoutExtension,
                        description = StormWindosApplication.appString(R.string.shader_custom_desc),
                        path = f.absolutePath,
                        isBuiltIn = false,
                        displayNameRes = 0,
                        descriptionRes = R.string.shader_custom_desc,
                        category = "custom",
                    )
                )
            }
        }
        return deduplicatePresets(result)
    }

    internal fun normalizeShaderPath(rawPath: String?): String {
        val trimmed = rawPath?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val slashed = trimmed.replace('\\', '/').replace(Regex("/+"), "/")
        return runCatching {
            val f = File(slashed)
            if (f.exists()) f.canonicalPath.replace('\\', '/').lowercase(Locale.ROOT)
            else slashed.lowercase(Locale.ROOT)
        }.getOrDefault(slashed.lowercase(Locale.ROOT))
    }

    internal fun canonicalShaderDedupeKey(presetPath: String, id: String = ""): String {
        val slashed = presetPath.trim().replace('\\', '/')
        val fileName = slashed.substringAfterLast('/').lowercase(Locale.ROOT)
        val stem = fileName.substringBeforeLast('.')
        return when (stem) {
            "dot", "dot_glsl", "dot-matrix" -> "alias:dot"
            "lcd3x", "lcd3x-sharp" -> "alias:lcd3x"
            "lcd-grid-v2" -> "alias:lcd-grid-v2"
            "crt-lottes" -> "alias:crt-lottes"
            "crt-lottes-fast" -> "alias:crt-lottes-fast"
            "crt-geom" -> "alias:crt-geom"
            "crt-easymode" -> "alias:crt-easymode"
            "zfast-crt" -> "alias:zfast-crt"
            "crt-scanlines" -> "alias:crt-scanlines"
            "xbrz-freescale", "xbrz-smooth" -> "alias:xbrz"
            "hq2x", "hq4x" -> "alias:hqx"
            "sabr", "sabr-v3" -> "alias:sabr"
            "vhs", "vhs-retro" -> "alias:vhs"
            "fsr3-temporal-rcas", "fsr31-super-quality" -> "alias:fsr3"
            "adaptive-sharpen" -> "alias:adaptive-sharpen"
            else -> if (stem.isNotEmpty()) "stem:$stem" else "id:${id.lowercase(Locale.ROOT)}"
        }
    }

    internal fun deduplicatePresets(presets: List<RetroArchShaderPreset>): List<RetroArchShaderPreset> {
        val seenIds = HashSet<String>()
        val seenPaths = HashSet<String>()
        val seenKeys = HashSet<String>()
        val out = ArrayList<RetroArchShaderPreset>(presets.size)
        for (preset in presets) {
            if (!seenIds.add(preset.id)) continue
            if (preset.path.isNotBlank()) {
                val normPath = normalizeShaderPath(preset.path)
                if (!seenPaths.add(normPath)) continue
                if (preset.isBuiltIn) {
                    val key = canonicalShaderDedupeKey(preset.path, preset.id)
                    if (!seenKeys.add(key)) continue
                }
            }
            out.add(preset)
        }
        return out
    }

    private const val PREF_FAVORITE_SHADERS = "storm_shader_favorites"
    private const val PREF_CUSTOM_SHADER_FOLDER = "storm_custom_shader_folder_uri"

    fun favoriteShaderIds(context: Context): Set<String> {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        return prefs.getStringSet(PREF_FAVORITE_SHADERS, emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavoriteShader(context: Context, shaderId: String): Set<String> {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        val current = prefs.getStringSet(PREF_FAVORITE_SHADERS, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!current.add(shaderId)) {
            current.remove(shaderId)
        }
        prefs.edit().putStringSet(PREF_FAVORITE_SHADERS, current.toSet()).apply()
        return current.toSet()
    }

    fun getCustomShaderFolderUri(context: Context): Uri? {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        return prefs.getString(PREF_CUSTOM_SHADER_FOLDER, null)?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
    }

    fun setCustomShaderFolderUri(context: Context, uri: Uri?) {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit().putString(PREF_CUSTOM_SHADER_FOLDER, uri?.toString() ?: "").apply()
    }

    private fun listPresetFilesInTree(root: File): List<File> {
        if (!root.exists()) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && (it.name.endsWith(".slangp", ignoreCase = true) || it.name.endsWith(".glslp", ignoreCase = true)) }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
            .toList()
    }

    /**
     * Lists all individual shader pass files (.glsl & .slang) available for selection in Shader #0..#N,
     * placing official dot.glsl at the top alongside downloaded & custom passes.
     */
    fun listPassShaders(context: Context): List<ShaderPassChoice> {
        ensureExtracted(context)
        val dir = shadersDir(context)
        val items = ArrayList<ShaderPassChoice>()
        val ignoredDirs = setOf("transpiled")

        dir.walkTopDown()
            .onEnter { sub -> sub.name !in ignoredDirs }
            .filter { it.isFile && (it.extension.equals("glsl", true) || it.extension.equals("slang", true)) }
            .forEach { f ->
                val rel = f.relativeTo(dir).path.replace('\\', '/')
                val cat = when {
                    rel.startsWith("online/") -> "Online RetroArch"
                    rel.startsWith("custom/") -> "Custom"
                    rel.startsWith("handheld/") -> "Handheld"
                    else -> "Built-in"
                }
                val fmt = if (f.extension.equals("glsl", true)) "GLSL" else "Slang"
                items.add(ShaderPassChoice(f.name, rel, f.absolutePath, cat, fmt))
            }

        return items.sortedWith(
            compareBy<ShaderPassChoice>(
                { if (it.fileName.equals("dot.glsl", true)) 0 else if (it.fileName.equals("dot.slang", true)) 1 else 2 },
                { it.category },
                { it.fileName.lowercase(Locale.ROOT) },
            )
        )
    }

    fun loadChainForSystem(context: Context, system: ConsoleSystem): ShaderChainConfig {
        ensureExtracted(context)
        val path = WindosPrefs.getOverlayProfile(system).retroArchShaderPath
        if (path.isBlank()) return ShaderChainConfig()
        val parsed = RetroArchGlslConverter.parseChainConfig(path)
        // Prefer displaying "dot.glsl" if pass points to handheld/dot.slang inside dot.slangp
        val patchedPasses = parsed.passes.map { pass ->
            val f = File(pass.shaderPath)
            val glslSibling = File(f.parentFile, "${f.nameWithoutExtension}.glsl")
            if (f.name.equals("dot.slang", true) && glslSibling.isFile) {
                pass.copy(shaderPath = glslSibling.absolutePath, displayName = glslSibling.name)
            } else {
                pass
            }
        }
        return parsed.copy(passes = patchedPasses)
    }

    fun applyChainForSystem(context: Context, system: ConsoleSystem, config: ShaderChainConfig): String {
        ensureExtracted(context)
        if (config.passes.isEmpty()) {
            val cur = WindosPrefs.getOverlayProfile(system)
            WindosPrefs.saveOverlayProfile(system, cur.copy(retroArchShaderPath = ""))
            return ""
        }
        val outPreset = activeChainPresetFile(context, system)
        RetroArchGlslConverter.writeChainPreset(config, outPreset, transpiledShadersDir(context))
        val cur = WindosPrefs.getOverlayProfile(system)
        WindosPrefs.saveOverlayProfile(system, cur.copy(retroArchShaderPath = outPreset.absolutePath))
        return outPreset.absolutePath
    }

    suspend fun importCustomShader(context: Context, uri: Uri, displayName: String?): RetroArchShaderPreset? =
        withContext(Dispatchers.IO) {
            ensureExtracted(context)
            val safe = (displayName ?: "custom_${System.currentTimeMillis()}.slangp")
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val customRoot = customShadersDir(context)

            if (safe.endsWith(".zip", ignoreCase = true)) {
                val packDir = File(customRoot, safe.substringBeforeLast('.')).apply { mkdirs() }
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { raw ->
                        ZipInputStream(raw).use { zis ->
                            while (true) {
                                val entry = zis.nextEntry ?: break
                                val cleanEntry = entry.name.replace('\\', '/').trimStart('/')
                                if (entry.isDirectory || cleanEntry.contains("..")) continue
                                val out = File(packDir, cleanEntry)
                                out.parentFile?.mkdirs()
                                FileOutputStream(out).use { zis.copyTo(it) }
                            }
                        }
                    }
                    // Convert any .glslp presets found inside the zip
                    packDir.walkTopDown().filter { it.isFile && it.extension.equals("glslp", true) }.forEach { gp ->
                        RetroArchGlslConverter.convertGlslpToSlangp(gp, File(packDir, "_transpiled"))
                    }
                    val firstPreset = packDir.walkTopDown().firstOrNull {
                        it.isFile && it.extension.equals("slangp", true)
                    } ?: packDir.walkTopDown().firstOrNull {
                        it.isFile && (it.extension.equals("slang", true) || it.extension.equals("glsl", true))
                    }?.let { shaderFile ->
                        val pFile = File(customRoot, "${packDir.name}.slangp")
                        RetroArchGlslConverter.writeChainPreset(
                            ShaderChainConfig(listOf(ShaderPassConfig(shaderFile.absolutePath, shaderFile.name))),
                            pFile,
                            transpiledShadersDir(context),
                        )
                    } ?: return@runCatching null

                    RetroArchShaderPreset(
                        id = "custom/${firstPreset.name}",
                        name = packDir.name,
                        description = StormWindosApplication.appString(R.string.shader_imported_preset),
                        path = firstPreset.absolutePath,
                        isBuiltIn = false,
                        descriptionRes = R.string.shader_imported_preset,
                    )
                }.getOrNull()
            } else {
                val ext = safe.substringAfterLast('.', "slangp").lowercase(Locale.ROOT)
                val dst = File(customRoot, safe)
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dst).use { output -> input.copyTo(output) }
                    }
                    when (ext) {
                        "slang", "glsl" -> {
                            val wrapper = File(customRoot, "${dst.nameWithoutExtension}.slangp")
                            val converted = RetroArchGlslConverter.writeChainPreset(
                                ShaderChainConfig(
                                    passes = listOf(ShaderPassConfig(dst.absolutePath, dst.name, ShaderFilterMode.NEAREST, ShaderScaleMode.VIEWPORT))
                                ),
                                wrapper,
                                transpiledShadersDir(context),
                            )
                            RetroArchShaderPreset(
                                id = "custom/${converted.name}",
                                name = dst.name,
                                description = StormWindosApplication.appString(R.string.shader_imported_shader),
                                path = converted.absolutePath,
                                isBuiltIn = false,
                                descriptionRes = R.string.shader_imported_shader,
                            )
                        }
                        "glslp" -> {
                            val converted = RetroArchGlslConverter.convertGlslpToSlangp(dst, customRoot)
                            RetroArchShaderPreset(
                                id = "custom/${converted.name}",
                                name = dst.nameWithoutExtension,
                                description = StormWindosApplication.appString(R.string.shader_imported_preset),
                                path = converted.absolutePath,
                                isBuiltIn = false,
                                descriptionRes = R.string.shader_imported_preset,
                            )
                        }
                        else -> {
                            RetroArchShaderPreset(
                                id = "custom/${dst.name}",
                                name = dst.nameWithoutExtension,
                                description = StormWindosApplication.appString(R.string.shader_imported_preset),
                                path = dst.absolutePath,
                                isBuiltIn = false,
                                descriptionRes = R.string.shader_imported_preset,
                            )
                        }
                    }
                }.getOrNull()
            }
        }

    suspend fun fetchOnlineShaderCatalog(categoryFilter: String = ""): List<OnlineShaderEntry> =
        withContext(Dispatchers.IO) {
            val dynamic = ArrayList<OnlineShaderEntry>()
            runCatching {
                val url = URL("https://api.github.com/repos/libretro/slang-shaders/git/trees/master?recursive=1")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 10000
                    setRequestProperty("User-Agent", "STORM-WINDOS/1.10.0")
                }
                if (conn.responseCode == 200) {
                    val root = JSONObject(conn.inputStream.bufferedReader().readText())
                    val tree = root.optJSONArray("tree")
                    if (tree != null) {
                        for (i in 0 until tree.length()) {
                            val node = tree.getJSONObject(i)
                            if (node.optString("type") != "blob") continue
                            val path = node.optString("path")
                            if (!path.endsWith(".slangp", ignoreCase = true)) continue
                            val cat = path.substringBefore('/', "presets")
                            if (categoryFilter.isNotBlank() && !cat.equals(categoryFilter, true)) continue
                            dynamic.add(
                                OnlineShaderEntry(
                                    id = "slang_${path.replace('/', '_')}",
                                    name = path,
                                    repo = "libretro/slang-shaders",
                                    branch = "master",
                                    presetRepoPath = path,
                                    category = cat,
                                    format = "Slang",
                                )
                            )
                            if (dynamic.size >= 120) break
                        }
                    }
                }
            }
            val merged = LinkedHashMap<String, OnlineShaderEntry>()
            for (e in CURATED_ONLINE_SHADERS) {
                if (categoryFilter.isBlank() || e.category.equals(categoryFilter, true)) {
                    merged[e.presetRepoPath] = e
                }
            }
            for (e in dynamic) {
                merged.putIfAbsent(e.presetRepoPath, e)
            }
            merged.values.toList()
        }

    /**
     * Downloads a RetroArch .slangp/.glslp preset plus all referenced shaders, #include dependencies,
     * and LUT textures recursively from libretro GitHub repositories, converting GLSL -> Slang automatically.
     */
    suspend fun downloadOnlineShader(context: Context, entry: OnlineShaderEntry): RetroArchShaderPreset? =
        withContext(Dispatchers.IO) {
            val baseRoot = File(onlineShadersDir(context), entry.repo.replace('/', '_')).apply { mkdirs() }
            val visited = HashSet<String>()

            fun downloadRepoFile(repoPath: String): File? {
                val clean = normalizeRepoPath(repoPath)
                if (!visited.add(clean)) {
                    val existing = File(baseRoot, clean)
                    return existing.takeIf { it.isFile }
                }
                val dst = File(baseRoot, clean)
                dst.parentFile?.mkdirs()
                val rawUrl = "https://raw.githubusercontent.com/${entry.repo}/${entry.branch}/${clean.replace(" ", "%20")}"
                val bytes = runCatching {
                    val c = (URL(rawUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10000
                        readTimeout = 15000
                        setRequestProperty("User-Agent", "STORM-WINDOS/1.10.0")
                    }
                    if (c.responseCode != 200) return null
                    c.inputStream.readBytes()
                }.getOrNull() ?: return null
                dst.writeBytes(bytes)
                return dst
            }

            fun resolveShaderDeps(shaderRepoPath: String) {
                val shaderFile = downloadRepoFile(shaderRepoPath) ?: return
                val parentRepoDir = shaderRepoPath.substringBeforeLast('/', "")
                val text = runCatching { shaderFile.readText() }.getOrDefault("")
                Regex("""#include\s+"([^"]+)"""").findAll(text).forEach { m ->
                    val incRel = m.groupValues[1]
                    val incRepoPath = if (parentRepoDir.isNotEmpty()) "$parentRepoDir/$incRel" else incRel
                    resolveShaderDeps(incRepoPath)
                }
            }

            val presetFile = downloadRepoFile(entry.presetRepoPath) ?: return@withContext null
            val presetDirRepo = entry.presetRepoPath.substringBeforeLast('/', "")
            val parsed = RetroArchGlslConverter.parseChainConfig(presetFile.absolutePath)
            val lines = runCatching { presetFile.readLines() }.getOrDefault(emptyList())

            // Download all pass shaders + #includes
            for (line in lines) {
                val cleanLine = line.substringBefore("//").trim()
                val m = Regex("""^shader\d+\s*=\s*"?([^"\r\n]+)"?""").find(cleanLine)
                if (m != null) {
                    val rel = m.groupValues[1].trim()
                    val repoTarget = if (presetDirRepo.isNotEmpty()) "$presetDirRepo/$rel" else rel
                    resolveShaderDeps(repoTarget)
                }
                val texMatch = Regex("""^([A-Za-z0-9_]+)\s*=\s*"?([^"\r\n]+\.(?:png|jpg|tga))"?""", RegexOption.IGNORE_CASE).find(cleanLine)
                if (texMatch != null) {
                    val texRel = texMatch.groupValues[2].trim()
                    val repoTarget = if (presetDirRepo.isNotEmpty()) "$presetDirRepo/$texRel" else texRel
                    downloadRepoFile(repoTarget)
                }
            }

            val runnablePreset = if (presetFile.extension.equals("glslp", ignoreCase = true)) {
                RetroArchGlslConverter.convertGlslpToSlangp(presetFile, presetFile.parentFile ?: baseRoot)
            } else {
                presetFile
            }

            RetroArchShaderPreset(
                id = "online/${entry.presetRepoPath}",
                name = runnablePreset.nameWithoutExtension,
                description = "${entry.repo} (${entry.format})",
                path = runnablePreset.absolutePath,
                isBuiltIn = false,
            )
        }

    private fun normalizeRepoPath(path: String): String {
        val parts = ArrayList<String>()
        for (seg in path.replace('\\', '/').split('/')) {
            when (seg) {
                "", "." -> {}
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.size - 1)
                else -> parts.add(seg)
            }
        }
        return parts.joinToString("/")
    }
}
