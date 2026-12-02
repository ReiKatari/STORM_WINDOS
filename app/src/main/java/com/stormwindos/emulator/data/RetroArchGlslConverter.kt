package com.stormwindos.emulator.data

import java.io.File
import java.util.Locale

enum class ShaderFilterMode(val configValue: String?) {
    DONT_CARE(null),
    NEAREST("false"),
    LINEAR("true"),
    ;

    companion object {
        fun fromConfig(raw: String?): ShaderFilterMode = when (raw?.trim()?.trim('"')?.lowercase(Locale.ROOT)) {
            "false", "0" -> NEAREST
            "true", "1" -> LINEAR
            else -> DONT_CARE
        }
    }
}

enum class ShaderScaleMode(val scaleType: String?, val scaleFactor: String?) {
    DEFAULT(null, null),
    SCALE_1X("source", "1.0"),
    SCALE_2X("source", "2.0"),
    SCALE_3X("source", "3.0"),
    SCALE_4X("source", "4.0"),
    SCALE_5X("source", "5.0"),
    VIEWPORT("viewport", "1.0"),
    ;

    companion object {
        fun fromConfig(scaleType: String?, scale: String?): ShaderScaleMode {
            val st = scaleType?.trim()?.trim('"')?.lowercase(Locale.ROOT).orEmpty()
            val sc = scale?.trim()?.trim('"')?.toFloatOrNull()
            if (st == "viewport") return VIEWPORT
            if (st == "source" && sc != null) {
                return when {
                    sc <= 1.25f -> SCALE_1X
                    sc <= 2.25f -> SCALE_2X
                    sc <= 3.25f -> SCALE_3X
                    sc <= 4.25f -> SCALE_4X
                    else -> SCALE_5X
                }
            }
            return DEFAULT
        }
    }
}

data class ShaderPassConfig(
    val shaderPath: String,
    val displayName: String = File(shaderPath).name,
    val filter: ShaderFilterMode = ShaderFilterMode.DONT_CARE,
    val scale: ShaderScaleMode = ShaderScaleMode.DEFAULT,
)

data class ShaderParameterDef(
    val id: String,
    val label: String,
    val defaultValue: Float,
    val minValue: Float,
    val maxValue: Float,
    val step: Float,
    val currentValue: Float = defaultValue,
)

data class ShaderChainConfig(
    val passes: List<ShaderPassConfig> = emptyList(),
    val parameters: Map<String, Float> = emptyMap(),
)

/**
 * Pure RetroArch preset parser, writer, and GLSL -> Slang transpiler so both Vulkan and OpenGL ES 3.2
 * librashader pipelines can run .slang, .slangp, .glsl (including dot.glsl), and .glslp shaders.
 */
object RetroArchGlslConverter {

    private val PRAGMA_PARAM_REGEX = Regex(
        """^\s*#pragma\s+parameter\s+([A-Za-z_][A-Za-z0-9_]*)\s+"([^"]*)"\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s+([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s*([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)?"""
    )

    private val KEY_VAL_REGEX = Regex("""^\s*([A-Za-z0-9_]+)\s*=\s*(.+?)\s*$""")

    fun parseParameters(shaderSource: String): List<ShaderParameterDef> {
        val out = ArrayList<ShaderParameterDef>()
        val seen = HashSet<String>()
        for (line in shaderSource.lineSequence()) {
            val m = PRAGMA_PARAM_REGEX.find(line) ?: continue
            val id = m.groupValues[1]
            if (!seen.add(id)) continue
            val label = m.groupValues[2].ifBlank { id }
            val defVal = m.groupValues[3].toFloatOrNull() ?: 0f
            val minVal = m.groupValues[4].toFloatOrNull() ?: 0f
            val maxVal = m.groupValues[5].toFloatOrNull() ?: 1f
            val stepVal = m.groupValues[6].toFloatOrNull()?.takeIf { it > 0f } ?: ((maxVal - minVal) / 20f).coerceAtLeast(0.01f)
            out.add(
                ShaderParameterDef(
                    id = id,
                    label = label,
                    defaultValue = defVal,
                    minValue = minVal,
                    maxValue = maxVal,
                    step = stepVal,
                    currentValue = defVal,
                )
            )
        }
        return out
    }

    /**
     * Converts a RetroArch single-file .glsl shader (#if defined(VERTEX) / #elif defined(FRAGMENT))
     * into a valid #version 450 .slang shader compatible with librashader (Vulkan + OpenGL ES 3.2).
     */
    fun convertGlslToSlang(glslSource: String, sourceName: String = "shader.glsl"): String {
        val params = parseParameters(glslSource)
        val paramIds = params.map { it.id }.toSet()

        // Normalize CRLF -> LF
        val lines = glslSource.replace("\r\n", "\n").replace("\r", "\n").split('\n')

        val vertexLines = ArrayList<String>()
        val fragmentLines = ArrayList<String>()
        val commonLines = ArrayList<String>()

        var stage = 0 // 0=common, 1=vertex, 2=fragment
        var depth = 0
        var stageSwitchDepth = -1

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("#version ") || trimmed.startsWith("#pragma parameter")) {
                continue
            }

            if (trimmed.startsWith("#if") && Regex("""defined\s*\(\s*VERTEX\s*\)|ifdef\s+VERTEX""").containsMatchIn(trimmed)) {
                depth++
                stage = 1
                stageSwitchDepth = depth
                continue
            }
            if (stageSwitchDepth > 0 && depth == stageSwitchDepth &&
                (trimmed.startsWith("#elif") || trimmed.startsWith("#else"))
            ) {
                stage = if (Regex("""FRAGMENT""").containsMatchIn(trimmed) || trimmed.startsWith("#else")) 2 else stage
                continue
            }
            if (trimmed.startsWith("#if")) {
                depth++
            } else if (trimmed.startsWith("#endif")) {
                if (depth == stageSwitchDepth) {
                    stage = 0
                    stageSwitchDepth = -1
                    depth--
                    continue
                }
                depth = (depth - 1).coerceAtLeast(0)
            }

            when (stage) {
                1 -> vertexLines.add(rawLine)
                2 -> fragmentLines.add(rawLine)
                else -> commonLines.add(rawLine)
            }
        }

        if (vertexLines.isEmpty() || fragmentLines.isEmpty()) {
            // Single-stage fallback or already slang
            if (glslSource.contains("#pragma stage vertex") && glslSource.contains("#pragma stage fragment")) {
                return glslSource
            }
        }

        val cleanedCommon = cleanStageBody(commonLines, paramIds, isVertex = false, collectVaryings = null)
        val vertexVaryings = ArrayList<Pair<String, String>>() // (type, name)
        val cleanedVertex = cleanStageBody(vertexLines, paramIds, isVertex = true, collectVaryings = vertexVaryings)
        val fragVaryings = ArrayList<Pair<String, String>>()
        val cleanedFragment = cleanStageBody(fragmentLines, paramIds, isVertex = false, collectVaryings = fragVaryings)

        val mergedVaryings = if (vertexVaryings.isNotEmpty()) vertexVaryings else fragVaryings

        val sb = StringBuilder()
        sb.appendLine("#version 450")
        sb.appendLine("// Converted from RetroArch GLSL ($sourceName) by STORM WINDOS")
        sb.appendLine()
        for (p in params) {
            sb.appendLine("#pragma parameter ${p.id} \"${p.label}\" ${p.defaultValue} ${p.minValue} ${p.maxValue} ${p.step}")
        }
        if (params.isNotEmpty()) sb.appendLine()

        sb.appendLine("layout(std140, set = 0, binding = 0) uniform UBO {")
        sb.appendLine("    mat4 MVP;")
        sb.appendLine("    vec4 SourceSize;")
        sb.appendLine("    vec4 OriginalSize;")
        sb.appendLine("    vec4 OutputSize;")
        sb.appendLine("    vec4 FinalViewportSize;")
        sb.appendLine("    uint FrameCount;")
        sb.appendLine("    int FrameDirection;")
        for (p in params) {
            sb.appendLine("    float ${p.id};")
        }
        sb.appendLine("} global;")
        sb.appendLine()
        sb.appendLine("#define MVPMatrix global.MVP")
        sb.appendLine("#define TextureSize global.SourceSize.xy")
        sb.appendLine("#define InputSize global.SourceSize.xy")
        sb.appendLine("#define OrigTextureSize global.OriginalSize.xy")
        sb.appendLine("#define OrigInputSize global.OriginalSize.xy")
        sb.appendLine("#define OrigOutputSize global.OutputSize.xy")
        sb.appendLine("#define OutputSize global.OutputSize.xy")
        sb.appendLine("#define SourceSize global.SourceSize")
        sb.appendLine("#define OriginalSize global.OriginalSize")
        sb.appendLine("#define FrameCount int(global.FrameCount)")
        sb.appendLine("#define FrameDirection global.FrameDirection")
        for (p in params) {
            sb.appendLine("#define ${p.id} global.${p.id}")
        }
        sb.appendLine("#define COMPAT_PRECISION")
        sb.appendLine("#define COMPAT_TEXTURE texture")
        sb.appendLine("#define texture2D texture")
        sb.appendLine()

        if (cleanedCommon.isNotEmpty()) {
            cleanedCommon.forEach { sb.appendLine(it) }
            sb.appendLine()
        }

        // Vertex stage
        sb.appendLine("#pragma stage vertex")
        sb.appendLine("layout(location = 0) in vec4 Position;")
        sb.appendLine("layout(location = 1) in vec2 _inTexCoord;")
        sb.appendLine("#define VertexCoord Position")
        sb.appendLine("#define TexCoord vec4(_inTexCoord, 0.0, 1.0)")
        sb.appendLine("#define COLOR vec4(1.0)")
        mergedVaryings.forEachIndexed { idx, (type, name) ->
            sb.appendLine("layout(location = $idx) out $type $name;")
        }
        sb.appendLine()
        cleanedVertex.forEach { sb.appendLine(it) }
        sb.appendLine()

        // Fragment stage
        sb.appendLine("#pragma stage fragment")
        mergedVaryings.forEachIndexed { idx, (type, name) ->
            sb.appendLine("layout(location = $idx) in $type $name;")
        }
        sb.appendLine("layout(location = 0) out vec4 FragColor;")
        sb.appendLine("layout(set = 0, binding = 2) uniform sampler2D Source;")
        sb.appendLine("#define Texture Source")
        sb.appendLine("#define gl_FragColor FragColor")
        sb.appendLine()
        cleanedFragment.forEach { sb.appendLine(it) }

        return sb.toString()
    }

    private fun cleanStageBody(
        lines: List<String>,
        paramIds: Set<String>,
        isVertex: Boolean,
        collectVaryings: MutableList<Pair<String, String>>?,
    ): List<String> {
        val out = ArrayList<String>()
        var skipPreprocessorDepth = 0
        var skipElseBranch = false
        var insideVersionBlock = false

        val attrRegex = Regex("""^\s*(?:COMPAT_ATTRIBUTE|attribute)\s+\S+\s+\S+\s*;""")
        val varyingRegex = Regex("""^\s*(?:COMPAT_VARYING|varying)\s+(?:mediump|highp|lowp|COMPAT_PRECISION\s+)*(\S+)\s+([A-Za-z_][A-Za-z0-9_]*)\s*;""")
        val uniformRegex = Regex("""^\s*uniform\s+(?:[A-Za-z_][A-Za-z0-9_]*\s+)*(\S+)\s+([A-Za-z_][A-Za-z0-9_]*)\s*;""")
        val fragOutRegex = Regex("""^\s*out\s+vec4\s+FragColor\s*;""")

        for (raw in lines) {
            val t = raw.trim()

            // Remove GLSL legacy macro glue blocks (`#if __VERSION__ >= 130` ... `#endif`, `#ifdef GL_ES` / `#if defined(GL_ES)` ... `#endif`, `#ifdef PARAMETER_UNIFORM` ... `#endif`)
            if (t.startsWith("#if __VERSION__") ||
                t.startsWith("#ifdef GL_ES") ||
                Regex("""^#if\s+defined\s*\(\s*GL_ES\s*\)""").containsMatchIn(t) ||
                t.startsWith("#ifdef GL_FRAGMENT_PRECISION_HIGH") ||
                Regex("""^#if\s+defined\s*\(\s*GL_FRAGMENT_PRECISION_HIGH\s*\)""").containsMatchIn(t)
            ) {
                insideVersionBlock = true
                skipPreprocessorDepth++
                continue
            }
            if (t.startsWith("#ifdef PARAMETER_UNIFORM") || t.startsWith("#if defined(PARAMETER_UNIFORM)")) {
                skipPreprocessorDepth++
                skipElseBranch = true
                continue
            }
            if (skipPreprocessorDepth > 0) {
                if (t.startsWith("#if")) {
                    skipPreprocessorDepth++
                } else if (t.startsWith("#endif")) {
                    skipPreprocessorDepth--
                    if (skipPreprocessorDepth == 0) {
                        insideVersionBlock = false
                        skipElseBranch = false
                    }
                }
                continue
            }

            if (t.startsWith("#define COMPAT_VARYING") ||
                t.startsWith("#define COMPAT_ATTRIBUTE") ||
                t.startsWith("#define COMPAT_TEXTURE") ||
                t.startsWith("#define COMPAT_PRECISION") ||
                t.startsWith("#define Source Texture") ||
                t.startsWith("#define FragColor") ||
                t.startsWith("precision ")
            ) {
                continue
            }

            if (attrRegex.matches(t) || fragOutRegex.matches(t)) {
                continue
            }

            val vMatch = varyingRegex.find(t)
            if (vMatch != null) {
                val type = vMatch.groupValues[1]
                val name = vMatch.groupValues[2]
                collectVaryings?.add(type to name)
                continue
            }

            val uMatch = uniformRegex.find(t)
            if (uMatch != null) {
                val uName = uMatch.groupValues[2]
                val builtinUniforms = setOf(
                    "MVPMatrix", "FrameDirection", "FrameCount",
                    "OrigTextureSize", "OrigInputSize", "OrigOutputSize",
                    "TextureSize", "InputSize", "OutputSize", "Texture", "Source",
                )
                if (uName in builtinUniforms || uName in paramIds) {
                    continue
                }
            }

            // Strip any `#define <paramId> ...` leftover
            val defMatch = Regex("""^\s*#define\s+([A-Za-z_][A-Za-z0-9_]*)\b""").find(t)
            if (defMatch != null && defMatch.groupValues[1] in paramIds) {
                continue
            }

            // Strip `in ` / `out ` in GLSL fragments that were guarded inside #if __VERSION__
            var processed = raw
            if (!isVertex && t.startsWith("layout(") && t.contains("sampler2D")) {
                continue
            }
            // Replace global.OutputSize.xy confusion isn't hit because #define OutputSize handles `.xy`
            // Note: avoid double replacement of `SourceSize` if `.glsl` only had TextureSize/InputSize
            out.add(processed)
        }
        return out
    }

    /**
     * Converts a RetroArch `.glslp` preset file into an equivalent `.slangp` file inside [outDir],
     * transpiling every referenced `.glsl` shader pass to `.slang` alongside it.
     */
    fun convertGlslpToSlangp(glslpFile: File, outDir: File): File {
        outDir.mkdirs()
        val parsed = parseChainConfig(glslpFile.absolutePath)
        val outPasses = ArrayList<ShaderPassConfig>(parsed.passes.size)
        for ((idx, pass) in parsed.passes.withIndex()) {
            val srcFile = File(pass.shaderPath)
            val resolvedFile = if (srcFile.isFile && srcFile.extension.equals("glsl", ignoreCase = true)) {
                val dstSlang = File(outDir, "${srcFile.nameWithoutExtension}_${idx}.slang")
                dstSlang.writeText(convertGlslToSlang(srcFile.readText(), srcFile.name))
                dstSlang
            } else {
                srcFile
            }
            outPasses.add(pass.copy(shaderPath = resolvedFile.absolutePath, displayName = srcFile.name))
        }
        val dstPreset = File(outDir, "${glslpFile.nameWithoutExtension}.slangp")
        return writeChainPreset(ShaderChainConfig(outPasses, parsed.parameters), dstPreset, outDir)
    }

    /**
     * Parses a `.slangp`, `.glslp`, `.slang`, or `.glsl` file into a structured [ShaderChainConfig].
     */
    fun parseChainConfig(path: String): ShaderChainConfig {
        val file = File(path)
        if (!file.isFile) return ShaderChainConfig()
        val ext = file.extension.lowercase(Locale.ROOT)
        if (ext == "slang" || ext == "glsl") {
            return ShaderChainConfig(
                passes = listOf(ShaderPassConfig(shaderPath = file.absolutePath, displayName = file.name)),
            )
        }

        val kv = HashMap<String, String>()
        for (line in file.readLines()) {
            val clean = line.substringBefore("//").trim()
            if (clean.isEmpty() || clean.startsWith("#")) continue
            val m = KEY_VAL_REGEX.find(clean) ?: continue
            kv[m.groupValues[1].trim()] = m.groupValues[2].trim().trim('"')
        }

        val count = kv["shaders"]?.toIntOrNull()?.coerceIn(0, 8) ?: 0
        val baseDir = file.parentFile ?: File(".")
        val passes = ArrayList<ShaderPassConfig>(count)
        for (i in 0 until count) {
            val rawRel = kv["shader$i"] ?: continue
            val resolved = File(rawRel).takeIf { it.isAbsolute && it.exists() }
                ?: File(baseDir, rawRel)
            val filter = ShaderFilterMode.fromConfig(kv["filter_linear$i"])
            val scale = ShaderScaleMode.fromConfig(kv["scale_type$i"], kv["scale$i"] ?: kv["scale_x$i"])
            passes.add(
                ShaderPassConfig(
                    shaderPath = resolved.absolutePath,
                    displayName = resolved.name,
                    filter = filter,
                    scale = scale,
                )
            )
        }

        val reservedPrefixes = setOf("shaders", "parameters", "textures")
        val paramOverrides = HashMap<String, Float>()
        for ((k, v) in kv) {
            if (k in reservedPrefixes) continue
            if (Regex("""^(shader|filter_linear|scale_type|scale|scale_x|scale_y|wrap_mode|mipmap_input|float_framebuffer|srgb_framebuffer|frame_count_mod|alias)\d+$""").matches(k)) {
                continue
            }
            v.toFloatOrNull()?.let { paramOverrides[k] = it }
        }

        return ShaderChainConfig(passes = passes, parameters = paramOverrides)
    }

    /**
     * Collects all `#pragma parameter` definitions across the chain's shader files, merged with overrides.
     */
    fun collectChainParameters(config: ShaderChainConfig): List<ShaderParameterDef> {
        val merged = LinkedHashMap<String, ShaderParameterDef>()
        for (pass in config.passes) {
            val f = File(pass.shaderPath)
            if (!f.isFile) continue
            val defs = runCatching { parseParameters(f.readText()) }.getOrDefault(emptyList())
            for (d in defs) {
                val cur = config.parameters[d.id] ?: d.defaultValue
                merged[d.id] = d.copy(currentValue = cur)
            }
        }
        return merged.values.toList()
    }

    /**
     * Resolves `.glsl` files cleanly (preferring a sibling/paired `.slang` or converting `.glsl` -> `.slang`)
     * and writes a runnable RetroArch `.slangp` chain preset file.
     */
    fun writeChainPreset(
        config: ShaderChainConfig,
        outPresetFile: File,
        transpileDir: File,
    ): File {
        outPresetFile.parentFile?.mkdirs()
        transpileDir.mkdirs()

        val sb = StringBuilder()
        sb.appendLine("shaders = \"${config.passes.size}\"")
        sb.appendLine()

        val outBase = outPresetFile.parentFile ?: transpileDir
        config.passes.forEachIndexed { i, pass ->
            val srcFile = File(pass.shaderPath)
            val runnableFile = resolveRunnableSlang(srcFile, transpileDir, i)
            val relOrAbs = runCatching {
                runnableFile.relativeTo(outBase).path.replace('\\', '/')
            }.getOrDefault(runnableFile.absolutePath.replace('\\', '/'))

            sb.appendLine("shader$i = \"$relOrAbs\"")
            pass.filter.configValue?.let { fl ->
                sb.appendLine("filter_linear$i = \"$fl\"")
            }
            pass.scale.scaleType?.let { st ->
                sb.appendLine("scale_type$i = \"$st\"")
                val sc = pass.scale.scaleFactor ?: "1.0"
                sb.appendLine("scale_x$i = \"$sc\"")
                sb.appendLine("scale_y$i = \"$sc\"")
            }
            sb.appendLine()
        }

        val allDefs = collectChainParameters(config)
        val changed = allDefs.filter { kotlin.math.abs(it.currentValue - it.defaultValue) > 0.0005f }
        if (changed.isNotEmpty()) {
            val names = changed.joinToString(";") { it.id }
            sb.appendLine("parameters = \"$names\"")
            changed.forEach { d ->
                sb.appendLine("${d.id} = \"${String.format(Locale.US, "%.4f", d.currentValue)}\"")
            }
        }

        outPresetFile.writeText(sb.toString())
        return outPresetFile
    }

    private fun resolveRunnableSlang(srcFile: File, transpileDir: File, index: Int): File {
        if (!srcFile.isFile) return srcFile
        if (srcFile.extension.equals("slang", ignoreCase = true)) return srcFile

        if (srcFile.extension.equals("glsl", ignoreCase = true)) {
            // If an official matching .slang exists right next to it (e.g. handheld/dot.slang next to dot.glsl), prefer it
            val siblingSlang = File(srcFile.parentFile, "${srcFile.nameWithoutExtension}.slang")
            if (siblingSlang.isFile) return siblingSlang

            val dst = File(transpileDir, "${srcFile.nameWithoutExtension}_pass$index.slang")
            dst.writeText(convertGlslToSlang(srcFile.readText(), srcFile.name))
            return dst
        }

        return srcFile
    }
}
