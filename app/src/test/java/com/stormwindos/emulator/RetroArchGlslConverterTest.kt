package com.stormwindos.emulator

import com.stormwindos.emulator.data.RetroArchGlslConverter
import com.stormwindos.emulator.data.ShaderChainConfig
import com.stormwindos.emulator.data.ShaderFilterMode
import com.stormwindos.emulator.data.ShaderPassConfig
import com.stormwindos.emulator.data.ShaderScaleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class RetroArchGlslConverterTest {

    @Test
    fun `converts official Themaister dot glsl to valid librashader slang`() {
        val candidates = listOf(
            File("src/main/assets/shaders/handheld/dot.glsl"),
            File("app/src/main/assets/shaders/handheld/dot.glsl"),
        )
        val dotFile = candidates.firstOrNull { it.isFile }
        val src = dotFile?.readText() ?: """
            #pragma parameter gamma "Dot Gamma" 2.4 0.0 5.0 0.05
            #pragma parameter shine "Dot Shine" 0.05 0.0 0.5 0.01
            #pragma parameter blend "Dot Blend" 0.65 0.0 1.0 0.01
            #pragma parameter soft "Dot Soft" 0.0 0.0 1.0 0.1
            #if defined(VERTEX)
            COMPAT_ATTRIBUTE vec4 VertexCoord;
            COMPAT_ATTRIBUTE vec4 COLOR;
            COMPAT_ATTRIBUTE vec4 TexCoord;
            COMPAT_VARYING vec4 TEX0;
            uniform mat4 MVPMatrix;
            void main() { gl_Position = MVPMatrix * VertexCoord; TEX0.xy = TexCoord.xy; }
            #elif defined(FRAGMENT)
            uniform sampler2D Texture;
            COMPAT_VARYING vec4 TEX0;
            void main() { FragColor = COMPAT_TEXTURE(Texture, TEX0.xy); }
            #endif
        """.trimIndent()

        val params = RetroArchGlslConverter.parseParameters(src)
        assertEquals(4, params.size)
        assertEquals("gamma", params[0].id)
        assertEquals(2.4f, params[0].defaultValue, 0.001f)
        assertEquals("soft", params[3].id)

        val slang = RetroArchGlslConverter.convertGlslToSlang(src, "dot.glsl")
        assertTrue(slang.startsWith("#version 450"))
        assertTrue(slang.contains("#pragma stage vertex"))
        assertTrue(slang.contains("#pragma stage fragment"))
        assertTrue(slang.contains("layout(set = 0, binding = 2) uniform sampler2D Source;"))
        assertTrue(slang.contains("layout(location = 0) out vec4 FragColor;"))
        assertTrue(slang.contains("#pragma parameter gamma"))
        assertFalse(slang.contains("COMPAT_VARYING vec4"))
    }

    @Test
    fun `writes and parses multi-pass slangp preset with dot glsl and parameters`() {
        val tempDir = Files.createTempDirectory("storm_shader_test").toFile()
        try {
            val dotGlsl = File(tempDir, "dot.glsl").apply {
                writeText(
                    """
                    #pragma parameter gamma "Dot Gamma" 2.4 0.0 5.0 0.05
                    #if defined(VERTEX)
                    COMPAT_ATTRIBUTE vec4 VertexCoord;
                    COMPAT_ATTRIBUTE vec4 TexCoord;
                    COMPAT_VARYING vec4 TEX0;
                    uniform mat4 MVPMatrix;
                    void main() { gl_Position = MVPMatrix * VertexCoord; TEX0 = TexCoord; }
                    #elif defined(FRAGMENT)
                    uniform sampler2D Texture;
                    COMPAT_VARYING vec4 TEX0;
                    void main() { FragColor = COMPAT_TEXTURE(Texture, TEX0.xy); }
                    #endif
                    """.trimIndent()
                )
            }
            val transpileDir = File(tempDir, "transpiled")
            val presetOut = File(tempDir, "chain.slangp")

            val cfg = ShaderChainConfig(
                passes = listOf(
                    ShaderPassConfig(
                        shaderPath = dotGlsl.absolutePath,
                        displayName = "dot.glsl",
                        filter = ShaderFilterMode.NEAREST,
                        scale = ShaderScaleMode.VIEWPORT,
                    ),
                ),
                parameters = mapOf("gamma" to 2.95f),
            )
            RetroArchGlslConverter.writeChainPreset(cfg, presetOut, transpileDir)
            assertTrue(presetOut.isFile)
            val raw = presetOut.readText()
            assertTrue(raw.contains("shaders = \"1\""))
            assertTrue(raw.contains("filter_linear0 = \"false\""))
            assertTrue(raw.contains("scale_type0 = \"viewport\""))
            assertTrue(raw.contains("gamma = \"2.9500\""))

            val reparsed = RetroArchGlslConverter.parseChainConfig(presetOut.absolutePath)
            assertEquals(1, reparsed.passes.size)
            assertEquals(ShaderFilterMode.NEAREST, reparsed.passes[0].filter)
            assertEquals(ShaderScaleMode.VIEWPORT, reparsed.passes[0].scale)
            assertEquals(2.95f, reparsed.parameters["gamma"] ?: 0f, 0.001f)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
