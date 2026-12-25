package com.stormwindos.emulator.model

import kotlinx.serialization.Serializable

/**
 * Single Source of Truth for all per-game override categories in STORM WINDOS.
 * Null / -1 / blank means inherit the global or per-system setting.
 */
@Serializable
data class PerGameWindosConfig(
    val backendOverride: Int = -1,
    val compilerOverride: Int = -1,
    val rendererOverride: Int = -1,
    val filterOverride: Int = -1,
    val shaderPathOverride: String = "",
    val aspectOverride: Int = -1,
    val resolutionScaleOverride: Int = -1,
    val skinKeyOverride: String = "",
    val bezelIdOverride: String = "",
    val audioOverride: Int = -1,
    val audioLatencyMsOverride: Int = -1,
    val audioStereoPanoramaOverride: Int = -1,
    val overlayPresetOverride: String = "",
    val buttonStyleOverride: String = "",
    val dpadStyleOverride: String = "",
    val raOverride: Int = -1,
) {
    fun activeOverridesCount(): Int = listOf(
        backendOverride != -1,
        compilerOverride != -1,
        rendererOverride != -1,
        filterOverride != -1,
        shaderPathOverride.isNotBlank(),
        aspectOverride != -1,
        resolutionScaleOverride != -1,
        skinKeyOverride.isNotBlank(),
        bezelIdOverride.isNotBlank(),
        audioOverride != -1,
        audioLatencyMsOverride != -1,
        audioStereoPanoramaOverride != -1,
        overlayPresetOverride.isNotBlank(),
        buttonStyleOverride.isNotBlank(),
        dpadStyleOverride.isNotBlank(),
        raOverride != -1,
    ).count { it }
}
