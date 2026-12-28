@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormwindos.emulator.ui.romdetails

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BezelRepository
import com.stormwindos.emulator.data.RaGameSession
import com.stormwindos.emulator.data.RaPrefs
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.PerGameWindosConfig
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryDialog
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormColorPill
import com.stormwindos.emulator.ui.common.StormHintTrigger
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.WatermelonCard
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.WatermelonSectionLabel
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.rememberStormPillPalette
import com.stormwindos.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonColors
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import ru.stormgames.windos.NativeCore
import java.io.File
import java.util.UUID

@Serializable
private data class WindosCheatItem(
    val id: String,
    val name: String,
    val code: String,
    val enabled: Boolean = true,
)

private val cheatJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private enum class RomConfigCategory(@StringRes val titleRes: Int) {
    ALL(R.string.v870_rom_config_cat_all),
    SYSTEM(R.string.v870_rom_config_cat_sys),
    VIDEO(R.string.v870_rom_config_cat_gfx),
    AUDIO_RA(R.string.v870_rom_config_cat_aud),
    SAVES(R.string.v870_rom_config_cat_sav),
}

private val OS_DISK_SYSTEMS = setOf(
    ConsoleSystem.WINDOWS_3X,
    ConsoleSystem.WINDOWS_9X,
)

@Composable
private fun localizedOverlayPresetName(preset: OverlayLayoutPreset): String = when (preset) {
    OverlayLayoutPreset.PC_GAMEPAD -> stringResource(R.string.overlay_preset_pc_gamepad)
    OverlayLayoutPreset.MSX_COMPUTER -> stringResource(R.string.overlay_preset_msx_computer)
    OverlayLayoutPreset.WINDOWS_MOUSE -> stringResource(R.string.overlay_preset_windows_mouse)
    OverlayLayoutPreset.TANDY_VIS_REMOTE -> stringResource(R.string.overlay_preset_tandy_vis)
    OverlayLayoutPreset.FORTE_VFX1_PUCK -> stringResource(R.string.overlay_preset_vfx1)
    OverlayLayoutPreset.ZEMMIX_CONSOLE -> stringResource(R.string.overlay_preset_zemmix)
    OverlayLayoutPreset.SVI_JOYSTICK -> stringResource(R.string.overlay_preset_svi)
    OverlayLayoutPreset.SOVIET_CYRILLIC -> stringResource(R.string.overlay_preset_soviet_pc)
    OverlayLayoutPreset.WORKSTATION_NT -> stringResource(R.string.overlay_preset_workstation)
    OverlayLayoutPreset.COMPACT_MINIMAL -> stringResource(R.string.overlay_preset_compact_minimal)
    OverlayLayoutPreset.CUSTOM -> stringResource(R.string.overlay_preset_custom)
}

@Composable
private fun localizedCoreBackendName(backend: Int): String = when (backend) {
    NativeCore.CORE_DOSBOX_PURE -> stringResource(R.string.backend_dosbox_pure)
    NativeCore.CORE_BLUEMSX -> stringResource(R.string.windos_backend_msx)
    NativeCore.CORE_PC86 -> stringResource(R.string.backend_pc86)
    else -> stringResource(R.string.backend_auto)
}

@Composable
private fun localizedCompilerModeName(mode: Int): String = when (mode) {
    NativeCore.COMPILER_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility)
    NativeCore.COMPILER_BALANCED -> stringResource(R.string.compiler_profile_balanced)
    NativeCore.COMPILER_PERFORMANCE -> stringResource(R.string.compiler_profile_performance)
    NativeCore.COMPILER_ULTRA -> stringResource(R.string.compiler_profile_ultra)
    else -> stringResource(R.string.compiler_profile_auto)
}

@Composable
private fun localizedRendererName(renderer: Int): String = when (renderer) {
    2 -> "OpenGL"
    else -> "Vulkan"
}

@Composable
private fun localizedVideoFilterName(filter: Int): String = when (filter) {
    NativeCore.FILTER_NEAREST -> stringResource(R.string.filter_nearest)
    NativeCore.FILTER_BILINEAR -> stringResource(R.string.filter_bilinear)
    NativeCore.FILTER_LCD_GRID -> stringResource(R.string.filter_lcd_grid)
    NativeCore.FILTER_RGB_SUBPIXEL -> stringResource(R.string.filter_rgb_subpixel)
    NativeCore.FILTER_XBRZ_LITE -> stringResource(R.string.filter_xbrz_lite)
    NativeCore.FILTER_CRT_SCANLINES -> stringResource(R.string.filter_crt_scanlines)
    NativeCore.FILTER_SHARP_BILINEAR -> stringResource(R.string.filter_sharp_bilinear)
    else -> stringResource(R.string.filter_crt_scanlines)
}

@Composable
fun RomConfigTab(
    rom: RomEntry,
    hasCustomCover: Boolean,
    hasSaveFile: Boolean,
    onToggleFavorite: () -> Unit,
    onSetCustomName: (String) -> Unit,
    onSetSystemOverride: (ConsoleSystem) -> Unit,
    onPickCustomCover: () -> Unit,
    onResetCustomCover: () -> Unit,
    onPickOsDisk: (ConsoleSystem) -> Unit,
    onClearOsDisk: (ConsoleSystem) -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onResetPlayStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }

    var perGameCfg by remember(rom.id) { mutableStateOf(WindosPrefs.getPerGameConfig(rom.id)) }
    fun updatePerGame(transform: (PerGameWindosConfig) -> PerGameWindosConfig) {
        val next = transform(perGameCfg)
        perGameCfg = next
        WindosPrefs.savePerGameConfig(rom.id, next)
    }

    val backendOverride = perGameCfg.backendOverride
    val compilerOverride = perGameCfg.compilerOverride
    val rendererOverride = perGameCfg.rendererOverride
    val filterOverride = perGameCfg.filterOverride
    val shaderPathOverride = perGameCfg.shaderPathOverride
    val aspectOverride = perGameCfg.aspectOverride
    val resScaleOverride = perGameCfg.resolutionScaleOverride
    val skinKeyOverride = perGameCfg.skinKeyOverride
    val bezelIdOverride = perGameCfg.bezelIdOverride
    val audioOverride = perGameCfg.audioOverride
    val audioLatencyOverride = perGameCfg.audioLatencyMsOverride
    val audioPanoramaOverride = perGameCfg.audioStereoPanoramaOverride
    val overlayPresetOverride = perGameCfg.overlayPresetOverride
    val buttonStyleOverride = perGameCfg.buttonStyleOverride
    val dpadStyleOverride = perGameCfg.dpadStyleOverride
    val raOverride = perGameCfg.raOverride

    var selectedCategory by remember { mutableStateOf(RomConfigCategory.ALL) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showPlatformDialog by remember { mutableStateOf(false) }
    var showBackendDialog by remember { mutableStateOf(false) }
    var showCompilerDialog by remember { mutableStateOf(false) }
    var showRendererDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showShaderDialog by remember { mutableStateOf(false) }
    var showAspectDialog by remember { mutableStateOf(false) }
    var showResScaleDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showAudioLatencyDialog by remember { mutableStateOf(false) }
    var showAudioPanoramaDialog by remember { mutableStateOf(false) }
    var showRaDialog by remember { mutableStateOf(false) }
    var showSkinDialog by remember { mutableStateOf(false) }
    var showBezelDialog by remember { mutableStateOf(false) }
    var showOverlayPresetDialog by remember { mutableStateOf(false) }
    var showOverlayStyleDialog by remember { mutableStateOf(false) }
    var showDpadStyleDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }
    var showResetAllOverridesDialog by remember { mutableStateOf(false) }

    val activeOverridesCount = perGameCfg.activeOverridesCount()

    val globalSkinKey = WindosPrefs.getSkinKey(rom.system)
    val activeSkinKey = skinKeyOverride.ifBlank { globalSkinKey }
    val activeSkin = remember(activeSkinKey, rom.system) {
        WindosSkinId.fromKey(activeSkinKey, rom.system)
    }
    val overlayProfile = WindosPrefs.getOverlayProfile(rom.system)
    val availableBezels = remember(context, rom.system) {
        BezelRepository.listBezelsForSystem(context, rom.system)
    }
    val activeBezelId = bezelIdOverride.ifBlank { overlayProfile.bezelId }
    val activeBezelLabel = remember(activeBezelId, availableBezels) {
        if (activeBezelId.isBlank() || activeBezelId.equals("none", ignoreCase = true) || activeBezelId.equals("off", ignoreCase = true)) {
            ""
        } else {
            availableBezels.firstOrNull { it.id == activeBezelId }?.name ?: activeBezelId.substringAfterLast('/')
        }
    }
    val globalBackend = WindosPrefs.getSystemBackendOverride(rom.system).let { sysOv ->
        if (sysOv != NativeCore.CORE_AUTO) sysOv else WindosPrefs.preferredX86BackendState.intValue
    }
    val globalBackendLabel = localizedCoreBackendName(globalBackend)
    val globalCompilerLabel = localizedCompilerModeName(WindosPrefs.getEffectiveCompilerMode())
    val globalRendererLabel = localizedRendererName(WindosPrefs.rendererBackendState.intValue)
    val globalFilterLabel = localizedVideoFilterName(overlayProfile.shaderOverlay)
    val globalResScale = WindosPrefs.resolutionScaleState.intValue.coerceIn(1, 4)
    val globalAspect = overlayProfile.portraitScreen.aspectMode
    val globalAudioMuted = prefs.getBoolean("audio_muted", false)
    val globalAudioLabel = stringResource(if (globalAudioMuted) R.string.rom_config_audio_muted else R.string.rom_config_audio_enabled)
    val globalLatencyMs = WindosPrefs.audioLatencyMsState.intValue
    val globalPanorama = WindosPrefs.audioStereoPanoramaState.intValue
    val globalRaEnabled = RaPrefs.isRaEnabled()
    val globalRaLabel = stringResource(if (globalRaEnabled) R.string.rom_config_ra_enabled else R.string.rom_config_ra_disabled)
    val enabledCheatsCount = remember(rom.id) { WindosPrefs.getWindosCheatCount(rom.id) }

    val backendSummary = if (backendOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, globalBackendLabel)
    } else {
        localizedCoreBackendName(backendOverride)
    }
    val compilerSummary = if (compilerOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, globalCompilerLabel)
    } else {
        localizedCompilerModeName(compilerOverride)
    }
    val rendererSummary = if (rendererOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, globalRendererLabel)
    } else {
        localizedRendererName(rendererOverride)
    }
    val filterSummary = if (filterOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, globalFilterLabel)
    } else {
        localizedVideoFilterName(filterOverride)
    }
    val shaderSummary = if (shaderPathOverride.isBlank()) {
        val gPath = overlayProfile.retroArchShaderPath
        val gLabel = if (gPath.isBlank()) stringResource(R.string.shader_off_name) else File(gPath).nameWithoutExtension
        stringResource(R.string.use_global_preference_with_value, gLabel)
    } else {
        File(shaderPathOverride).nameWithoutExtension.ifBlank { shaderPathOverride }
    }
    val aspectLabelFn: @Composable (Int) -> String = { mode ->
        when (mode) {
            1 -> stringResource(R.string.vid_aspect_int)
            2 -> stringResource(R.string.vid_aspect_full)
            else -> stringResource(R.string.vid_aspect_orig)
        }
    }
    val aspectSummary = if (aspectOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, aspectLabelFn(globalAspect))
    } else {
        aspectLabelFn(aspectOverride)
    }
    val resScaleSummary = if (resScaleOverride == -1) {
        stringResource(R.string.use_global_preference_with_value, "${globalResScale}x")
    } else {
        "${resScaleOverride}x"
    }
    val audioSummary = when (audioOverride) {
        1 -> stringResource(R.string.rom_config_audio_enabled)
        0 -> stringResource(R.string.rom_config_audio_muted)
        else -> stringResource(R.string.use_global_preference_with_value, globalAudioLabel)
    }
    val latencyLabelFn: @Composable (Int) -> String = { ms ->
        when (ms) {
            6 -> stringResource(R.string.audio_latency_6ms)
            12 -> stringResource(R.string.audio_latency_12ms)
            else -> stringResource(R.string.aud_latency_ms_fmt, ms)
        }
    }
    val audioLatencySummary = if (audioLatencyOverride <= 0) {
        stringResource(R.string.use_global_preference_with_value, latencyLabelFn(globalLatencyMs))
    } else {
        latencyLabelFn(audioLatencyOverride)
    }
    val panoramaLabelFn: @Composable (Int) -> String = { lvl ->
        if (lvl <= 0) stringResource(R.string.audio_stereo_panorama_off)
        else stringResource(R.string.audio_stereo_panorama_level, lvl.coerceIn(1, 12))
    }
    val audioPanoramaSummary = if (audioPanoramaOverride < 0) {
        stringResource(R.string.use_global_preference_with_value, panoramaLabelFn(globalPanorama))
    } else {
        panoramaLabelFn(audioPanoramaOverride)
    }
    val raSummary = when (raOverride) {
        1 -> stringResource(R.string.rom_config_ra_enabled)
        0 -> stringResource(R.string.rom_config_ra_disabled)
        else -> stringResource(R.string.use_global_preference_with_value, globalRaLabel)
    }
    val skinSummary = if (skinKeyOverride.isBlank()) {
        stringResource(R.string.use_global_preference_with_value, activeSkin.localizedLabel(context))
    } else {
        activeSkin.localizedLabel(context)
    }
    val bezelSummary = if (bezelIdOverride.isBlank()) {
        val gLbl = activeBezelLabel.ifBlank { stringResource(R.string.off_label) }
        stringResource(R.string.use_global_preference_with_value, gLbl)
    } else {
        activeBezelLabel.ifBlank { stringResource(R.string.off_label) }
    }
    val overlayPresetLabel = localizedOverlayPresetName(OverlayLayoutPreset.fromKey(overlayPresetOverride.ifBlank { overlayProfile.layoutPreset }))
    val overlayPresetSummary = if (overlayPresetOverride.isBlank()) {
        stringResource(R.string.use_global_preference_with_value, overlayPresetLabel)
    } else {
        overlayPresetLabel
    }
    val overlayStyleLabel = ButtonThemeManager.resolve(buttonStyleOverride.ifBlank { overlayProfile.buttonStyle }).localizedLabel()
    val overlayStyleSummary = if (buttonStyleOverride.isBlank()) {
        stringResource(R.string.use_global_preference_with_value, overlayStyleLabel)
    } else {
        overlayStyleLabel
    }
    val dpadStyleSummary = when (dpadStyleOverride) {
        "sculpted" -> "3D"
        "classic" -> stringResource(R.string.layout_dpad)
        else -> stringResource(R.string.use_global_preference_with_value, "3D")
    }

    val showProfile = selectedCategory == RomConfigCategory.ALL
    val showSystem = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.SYSTEM
    val showVideo = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.VIDEO
    val showAudioRa = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.AUDIO_RA
    val showSaves = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.SAVES

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Summary Banner Card matching STORM DS RomConfigUi
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (activeOverridesCount > 0) colors.green.copy(alpha = 0.12f) else colors.surface2)
                .border(
                    width = 1.dp,
                    color = if (activeOverridesCount > 0) colors.green.copy(alpha = 0.45f) else colors.line,
                    shape = RoundedCornerShape(12.dp),
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (activeOverridesCount > 0) colors.green.copy(alpha = 0.22f) else colors.surface3),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = if (activeOverridesCount > 0) colors.green else colors.text3,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeOverridesCount > 0) {
                            stringResource(R.string.v870_rom_config_overrides_count, activeOverridesCount)
                        } else {
                            stringResource(R.string.v870_rom_config_using_global)
                        },
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (activeOverridesCount > 0) {
                            stringResource(R.string.v870_rom_config_overrides_desc)
                        } else {
                            stringResource(R.string.v870_rom_config_global_desc)
                        },
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 11.sp,
                        lineHeight = 13.5.sp,
                    )
                }
                StormHintTrigger(
                    title = stringResource(R.string.rom_config_section_system),
                    message = stringResource(R.string.v870_rom_config_overrides_desc) + "\n" + stringResource(R.string.v870_rom_config_global_desc),
                    tint = colors.text2,
                )
            }
        }

        // Quick Category Filter Bar matching STORM DS
        FlowRow(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),) {
            RomConfigCategory.entries.forEach { cat ->
                val isSelected = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.green.copy(alpha = 0.22f) else colors.surface2)
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) colors.green else colors.line,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(cat.titleRes),
                        color = if (isSelected) colors.green else colors.text2,
                        fontSize = 11.5.sp,
                        fontFamily = SpaceGrotesk,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }

        if (showProfile) {
            WatermelonSectionLabel(stringResource(R.string.rom_config_section_profile), modifier = Modifier.padding(top = 4.dp))
            WatermelonCard {
                Column {
                    if (!rom.isCloudSgw) {
                        ConfigRow(
                            title = stringResource(R.string.rom_config_custom_name),
                            subtitle = rom.title,
                            onClick = { showRenameDialog = true },
                        )
                        WatermelonRowSeparator()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleFavorite() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.filter_favorites),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.v870_ctx_sub_pin),
                                color = colors.text3,
                                fontFamily = Manrope,
                                fontSize = 11.5.sp,
                            )
                        }
                        WatermelonSwitch(checked = rom.isFavorite, onCheckedChange = { onToggleFavorite() })
                    }
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.custom_cover_pick),
                        subtitle = stringResource(R.string.v870_ctx_sub_set_cover),
                        onClick = onPickCustomCover,
                    )
                    if (hasCustomCover) {
                        WatermelonRowSeparator()
                        ConfigRow(
                            title = stringResource(R.string.custom_cover_reset),
                            subtitle = stringResource(R.string.v870_ctx_sub_reset_cover),
                            titleColor = colors.red,
                            onClick = onResetCustomCover,
                        )
                    }
                }
            }
        }

        if (showSystem) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                WatermelonSectionLabel(
                    stringResource(R.string.rom_config_section_system),
                    modifier = Modifier.weight(1f),
                )
                StormHintTrigger(
                    title = stringResource(R.string.compiler_dialog_title),
                    message = stringResource(R.string.compiler_dialog_desc),
                )
            }
            WatermelonCard {
                Column {
                    ConfigRow(
                        title = stringResource(R.string.info_platform),
                        subtitle = rom.system.fullName,
                        onClick = { showPlatformDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.sys_core_backend_title),
                        subtitle = backendSummary,
                        titleColor = if (backendOverride != -1) colors.green else colors.text,
                        onClick = { showBackendDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_compiler_mode),
                        subtitle = compilerSummary,
                        titleColor = if (compilerOverride != -1) colors.green else colors.text,
                        onClick = { showCompilerDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_details_cheats_tab),
                        subtitle = stringResource(R.string.rom_cheats_count_fmt, enabledCheatsCount, enabledCheatsCount),
                        onClick = {
                            Toast.makeText(context, context.getString(R.string.rom_details_cheats_tab), Toast.LENGTH_SHORT).show()
                        },
                    )
                    if (rom.system in OS_DISK_SYSTEMS) {
                        val activeOsPath = WindosPrefs.getOsDiskPathFor(rom.system)
                        WatermelonRowSeparator()
                        ConfigRow(
                            title = stringResource(R.string.rom_config_os_disk_fmt, rom.system.label),
                            subtitle = activeOsPath.ifBlank { stringResource(R.string.os_disk_not_selected) },
                            onClick = { onPickOsDisk(rom.system) },
                        )
                        if (activeOsPath.isNotBlank()) {
                            WatermelonRowSeparator()
                            ConfigRow(
                                title = stringResource(R.string.os_disk_clear),
                                subtitle = File(activeOsPath).name,
                                titleColor = colors.red,
                                onClick = { onClearOsDisk(rom.system) },
                            )
                        }
                    }
                }
            }
        }

        if (showVideo) {
            WatermelonSectionLabel(stringResource(R.string.v870_rom_config_cat_gfx))
            WatermelonCard {
                Column {
                    ConfigRow(
                        title = stringResource(R.string.rom_config_video_renderer),
                        subtitle = rendererSummary,
                        titleColor = if (rendererOverride != -1) colors.green else colors.text,
                        onClick = { showRendererDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_video_filter),
                        subtitle = filterSummary,
                        titleColor = if (filterOverride != -1) colors.green else colors.text,
                        onClick = { showFilterDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.pause_shaders),
                        subtitle = shaderSummary,
                        titleColor = if (shaderPathOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showShaderDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.vid_aspect),
                        subtitle = aspectSummary,
                        titleColor = if (aspectOverride != -1) colors.green else colors.text,
                        onClick = { showAspectDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.vid_scale),
                        subtitle = resScaleSummary,
                        titleColor = if (resScaleOverride != -1) colors.green else colors.text,
                        onClick = { showResScaleDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_console_skin_fmt, rom.system.label),
                        subtitle = skinSummary,
                        titleColor = if (skinKeyOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showSkinDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.ctrl_bezel_fmt, rom.system.label),
                        subtitle = bezelSummary,
                        titleColor = if (bezelIdOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showBezelDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_overlay_layout_fmt, rom.system.label),
                        subtitle = overlayPresetSummary,
                        titleColor = if (overlayPresetOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showOverlayPresetDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_overlay_style_fmt, rom.system.label),
                        subtitle = overlayStyleSummary,
                        titleColor = if (buttonStyleOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showOverlayStyleDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.layout_dpad),
                        subtitle = dpadStyleSummary,
                        titleColor = if (dpadStyleOverride.isNotBlank()) colors.green else colors.text,
                        onClick = { showDpadStyleDialog = true },
                    )
                }
            }
        }

        if (showAudioRa) {
            WatermelonSectionLabel(stringResource(R.string.v870_rom_config_cat_aud))
            WatermelonCard {
                Column {
                    ConfigRow(
                        title = stringResource(R.string.rom_config_audio_output),
                        subtitle = audioSummary,
                        titleColor = if (audioOverride != -1) colors.green else colors.text,
                        onClick = { showAudioDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.aud_latency_title),
                        subtitle = audioLatencySummary,
                        titleColor = if (audioLatencyOverride > 0) colors.green else colors.text,
                        onClick = { showAudioLatencyDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.audio_stereo_panorama_title),
                        subtitle = audioPanoramaSummary,
                        titleColor = if (audioPanoramaOverride >= 0) colors.green else colors.text,
                        onClick = { showAudioPanoramaDialog = true },
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_ra_title),
                        subtitle = raSummary,
                        titleColor = if (raOverride != -1) colors.green else colors.text,
                        onClick = { showRaDialog = true },
                    )
                }
            }
        }

        if (showSaves) {
            WatermelonSectionLabel(stringResource(R.string.rom_config_section_saves))
            WatermelonCard {
                Column {
                    ConfigRow(
                        title = stringResource(R.string.rom_action_send_save_file),
                        subtitle = stringResource(
                            if (hasSaveFile || rom.hasSaveState) R.string.v870_ctx_sub_backup_sav else R.string.rom_save_file_missing,
                        ),
                        onClick = onSendSaveFile,
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_action_import_save_file),
                        subtitle = stringResource(R.string.v870_ctx_sub_restore_sav),
                        onClick = onImportSaveFile,
                    )
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.rom_config_reset_stats),
                        subtitle = stringResource(R.string.rom_config_reset_stats_confirm),
                        titleColor = colors.red,
                        onClick = { showResetStatsDialog = true },
                    )
                }
            }
        }

        // Reset All Individual Game Overrides button matching STORM DS
        WatermelonSectionLabel(stringResource(R.string.reset_rom_config_section))
        WatermelonCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = activeOverridesCount > 0) { showResetAllOverridesDialog = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (activeOverridesCount > 0) colors.red.copy(alpha = 0.16f) else colors.surface2),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = null,
                        tint = if (activeOverridesCount > 0) colors.red else colors.text3,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.reset_rom_config_title),
                        color = if (activeOverridesCount > 0) colors.red else colors.text3,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (activeOverridesCount > 0) {
                            stringResource(R.string.reset_rom_config_confirm_message)
                        } else {
                            stringResource(R.string.v870_rom_config_using_global)
                        },
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        var draftName by remember(rom.title) { mutableStateOf(rom.title) }
        val defaultTitle = remember(rom.fileName) {
            File(rom.fileName).nameWithoutExtension
                .replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
                .trim()
                .ifBlank { rom.fileName }
        }
        StormModalDialog(
            onDismissRequest = { showRenameDialog = false },
            showBottomBackButton = true,
            maxWidth = 420.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.rom_config_custom_name),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rom_config_custom_name_hint)) },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            cursorColor = colors.green,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text3,
                            backgroundColor = colors.surface2,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetCustomName(defaultTitle)
                                    showRenameDialog = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.rom_config_reset_name),
                                color = colors.text2,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable {
                                    val clean = draftName.trim().ifBlank { defaultTitle }
                                    onSetCustomName(clean)
                                    showRenameDialog = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                color = Color(0xFF05060A),
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlatformDialog) {
        val options = ConsoleSystem.entries.map { sys ->
            StormChoiceOption(title = sys.fullName, subtitle = sys.label)
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.info_platform),
            subtitle = stringResource(R.string.rom_config_platform_subtitle),
            options = options,
            selectedIndex = ConsoleSystem.entries.indexOf(rom.system).coerceAtLeast(0),
            onSelect = { idx ->
                ConsoleSystem.entries.getOrNull(idx)?.let(onSetSystemOverride)
            },
            onDismiss = { showPlatformDialog = false },
        )
    }

    if (showBackendDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalBackendLabel)),
            NativeCore.CORE_AUTO to StormChoiceOption(stringResource(R.string.backend_auto)),
            NativeCore.CORE_DOSBOX_PURE to StormChoiceOption(stringResource(R.string.backend_dosbox_pure)),
            NativeCore.CORE_BLUEMSX to StormChoiceOption(stringResource(R.string.windos_backend_msx)),
            NativeCore.CORE_PC86 to StormChoiceOption(stringResource(R.string.backend_pc86)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_core_backend_title),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == backendOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(backendOverride = items[idx].first) } },
            onDismiss = { showBackendDialog = false },
        )
    }

    if (showCompilerDialog) {
        val modes = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalCompilerLabel)),
            NativeCore.COMPILER_AUTO to StormChoiceOption(stringResource(R.string.compiler_profile_auto), stringResource(R.string.compiler_profile_auto_desc)),
            NativeCore.COMPILER_COMPATIBILITY to StormChoiceOption(stringResource(R.string.compiler_profile_compatibility), stringResource(R.string.compiler_profile_compatibility_desc)),
            NativeCore.COMPILER_BALANCED to StormChoiceOption(stringResource(R.string.compiler_profile_balanced), stringResource(R.string.compiler_profile_balanced_desc)),
            NativeCore.COMPILER_PERFORMANCE to StormChoiceOption(stringResource(R.string.compiler_profile_performance), stringResource(R.string.compiler_profile_performance_desc)),
            NativeCore.COMPILER_ULTRA to StormChoiceOption(stringResource(R.string.compiler_profile_ultra), stringResource(R.string.compiler_profile_ultra_desc)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.compiler_dialog_title),
            subtitle = stringResource(R.string.compiler_dialog_desc),
            options = modes.map { it.second },
            selectedIndex = modes.indexOfFirst { it.first == compilerOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(compilerOverride = modes[idx].first) } },
            onDismiss = { showCompilerDialog = false },
        )
    }

    if (showRendererDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalRendererLabel)),
            2 to StormChoiceOption("OpenGL"),
            1 to StormChoiceOption("Vulkan"),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_video_renderer),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == rendererOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(rendererOverride = items[idx].first) } },
            onDismiss = { showRendererDialog = false },
        )
    }

    if (showFilterDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalFilterLabel)),
            NativeCore.FILTER_NEAREST to StormChoiceOption(stringResource(R.string.filter_nearest)),
            NativeCore.FILTER_BILINEAR to StormChoiceOption(stringResource(R.string.filter_bilinear)),
            NativeCore.FILTER_LCD_GRID to StormChoiceOption(stringResource(R.string.filter_lcd_grid)),
            NativeCore.FILTER_RGB_SUBPIXEL to StormChoiceOption(stringResource(R.string.filter_rgb_subpixel)),
            NativeCore.FILTER_XBRZ_LITE to StormChoiceOption(stringResource(R.string.filter_xbrz_lite)),
            NativeCore.FILTER_CRT_SCANLINES to StormChoiceOption(stringResource(R.string.filter_crt_scanlines)),
            NativeCore.FILTER_SHARP_BILINEAR to StormChoiceOption(stringResource(R.string.filter_sharp_bilinear)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_video_filter),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == filterOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(filterOverride = items[idx].first) } },
            onDismiss = { showFilterDialog = false },
        )
    }

    if (showShaderDialog) {
        StormShaderGalleryDialog(
            initialBuiltInFilter = if (filterOverride >= 0) filterOverride else overlayProfile.shaderOverlay,
            initialPresetPath = shaderPathOverride.ifBlank { overlayProfile.retroArchShaderPath },
            includeBuiltinFilters = true,
            onApply = { builtInMode, presetPath, _ ->
                updatePerGame {
                    it.copy(
                        filterOverride = builtInMode ?: it.filterOverride,
                        shaderPathOverride = presetPath,
                    )
                }
                showShaderDialog = false
            },
            onDismiss = { showShaderDialog = false },
        )
    }

    if (showAspectDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, aspectLabelFn(globalAspect))),
            0 to StormChoiceOption(stringResource(R.string.vid_aspect_orig)),
            1 to StormChoiceOption(stringResource(R.string.vid_aspect_int)),
            2 to StormChoiceOption(stringResource(R.string.vid_aspect_full)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_aspect),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == aspectOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(aspectOverride = items[idx].first) } },
            onDismiss = { showAspectDialog = false },
        )
    }

    if (showResScaleDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, "${globalResScale}x")),
            1 to StormChoiceOption("1x"),
            2 to StormChoiceOption("2x"),
            3 to StormChoiceOption("3x"),
            4 to StormChoiceOption("4x"),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_scale),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == resScaleOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(resolutionScaleOverride = items[idx].first) } },
            onDismiss = { showResScaleDialog = false },
        )
    }

    if (showAudioDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalAudioLabel)),
            1 to StormChoiceOption(stringResource(R.string.rom_config_audio_enabled)),
            0 to StormChoiceOption(stringResource(R.string.rom_config_audio_muted)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_audio_output),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == audioOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(audioOverride = items[idx].first) } },
            onDismiss = { showAudioDialog = false },
        )
    }

    if (showAudioLatencyDialog) {
        val latencies = listOf(-1, 6, 12, 24, 32, 48, 64, 96)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_latency_title),
            options = latencies.map { ms ->
                if (ms == -1) StormChoiceOption(stringResource(R.string.use_global_preference_with_value, latencyLabelFn(globalLatencyMs)))
                else StormChoiceOption(latencyLabelFn(ms))
            },
            selectedIndex = latencies.indexOf(audioLatencyOverride).coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(audioLatencyMsOverride = latencies[idx]) } },
            onDismiss = { showAudioLatencyDialog = false },
        )
    }

    if (showAudioPanoramaDialog) {
        val levels = listOf(-1) + (0..12).toList()
        StormSettingsChoiceDialog(
            title = stringResource(R.string.audio_stereo_panorama_title),
            subtitle = stringResource(R.string.audio_stereo_panorama_desc),
            options = levels.map { lvl ->
                if (lvl == -1) StormChoiceOption(stringResource(R.string.use_global_preference_with_value, panoramaLabelFn(globalPanorama)))
                else StormChoiceOption(panoramaLabelFn(lvl))
            },
            selectedIndex = levels.indexOf(audioPanoramaOverride).coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(audioStereoPanoramaOverride = levels[idx]) } },
            onDismiss = { showAudioPanoramaDialog = false },
        )
    }

    if (showRaDialog) {
        val items = listOf(
            -1 to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalRaLabel)),
            1 to StormChoiceOption(stringResource(R.string.rom_config_ra_enabled)),
            0 to StormChoiceOption(stringResource(R.string.rom_config_ra_disabled)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_ra_title),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == raOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(raOverride = items[idx].first) } },
            onDismiss = { showRaDialog = false },
        )
    }

    if (showSkinDialog) {
        val skins = WindosSkinId.skinsForSystem(rom.system)
        val options = listOf(StormChoiceOption(stringResource(R.string.use_global_preference_with_value, WindosSkinId.fromKey(globalSkinKey, rom.system).localizedLabel(context)))) +
            skins.map { StormChoiceOption(title = it.localizedLabel(context), subtitle = it.badgeText.takeIf { b -> b.isNotBlank() }) }
        val selIdx = if (skinKeyOverride.isBlank()) 0 else (skins.indexOfFirst { it.key == skinKeyOverride }.let { if (it >= 0) it + 1 else 0 })
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_console_skin_fmt, rom.system.label),
            subtitle = rom.system.fullName,
            options = options,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosenKey = if (idx == 0) "" else skins.getOrNull(idx - 1)?.key.orEmpty()
                updatePerGame { it.copy(skinKeyOverride = chosenKey) }
            },
            onDismiss = { showSkinDialog = false },
        )
    }

    if (showBezelDialog) {
        val offLabel = stringResource(R.string.off_label)
        val globalBezLabel = availableBezels.firstOrNull { it.id == overlayProfile.bezelId }?.name ?: offLabel
        val items = listOf(
            "" to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalBezLabel)),
            "off" to StormChoiceOption(offLabel),
        ) + availableBezels.map { it.id to StormChoiceOption(it.name) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.ctrl_bezel_fmt, rom.system.label),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == bezelIdOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(bezelIdOverride = items[idx].first) } },
            onDismiss = { showBezelDialog = false },
        )
    }

    if (showOverlayPresetDialog) {
        val presets = OverlayLayoutPreset.entries
        val globalPresetLbl = localizedOverlayPresetName(OverlayLayoutPreset.fromKey(overlayProfile.layoutPreset))
        val presetOptions = listOf(StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalPresetLbl))) +
            presets.map { StormChoiceOption(title = localizedOverlayPresetName(it)) }
        val selIdx = if (overlayPresetOverride.isBlank()) 0 else (presets.indexOfFirst { it.key.equals(overlayPresetOverride, ignoreCase = true) }.let { if (it >= 0) it + 1 else 0 })
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_overlay_layout_fmt, rom.system.label),
            options = presetOptions,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosenKey = if (idx == 0) "" else presets.getOrNull(idx - 1)?.key.orEmpty()
                updatePerGame { it.copy(overlayPresetOverride = chosenKey) }
            },
            onDismiss = { showOverlayPresetDialog = false },
        )
    }

    if (showOverlayStyleDialog) {
        val styles = ButtonThemeManager.STYLES
        val globalStyleLbl = ButtonThemeManager.resolve(overlayProfile.buttonStyle).localizedLabel()
        val styleOptions = listOf(StormChoiceOption(stringResource(R.string.use_global_preference_with_value, globalStyleLbl))) +
            styles.map { StormChoiceOption(title = it.localizedLabel()) }
        val selIdx = if (buttonStyleOverride.isBlank()) 0 else (styles.indexOfFirst { it.key == buttonStyleOverride }.let { if (it >= 0) it + 1 else 0 })
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_overlay_style_fmt, rom.system.label),
            options = styleOptions,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosenKey = if (idx == 0) "" else styles.getOrNull(idx - 1)?.key.orEmpty()
                updatePerGame { it.copy(buttonStyleOverride = chosenKey) }
            },
            onDismiss = { showOverlayStyleDialog = false },
        )
    }

    if (showDpadStyleDialog) {
        val items = listOf(
            "" to StormChoiceOption(stringResource(R.string.use_global_preference_with_value, "3D")),
            "sculpted" to StormChoiceOption("3D"),
            "classic" to StormChoiceOption(stringResource(R.string.layout_dpad)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.layout_dpad),
            options = items.map { it.second },
            selectedIndex = items.indexOfFirst { it.first == dpadStyleOverride }.coerceAtLeast(0),
            onSelect = { idx -> updatePerGame { it.copy(dpadStyleOverride = items[idx].first) } },
            onDismiss = { showDpadStyleDialog = false },
        )
    }

    if (showResetStatsDialog) {
        StormModalDialog(
            onDismissRequest = { showResetStatsDialog = false },
            showBottomBackButton = true,
            maxWidth = 380.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.rom_config_reset_stats),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.rom_config_reset_stats_confirm),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .clickable { showResetStatsDialog = false }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.red)
                                .clickable {
                                    onResetPlayStats()
                                    showResetStatsDialog = false
                                    Toast.makeText(context, context.getString(R.string.rom_config_stats_reset_done), Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.ok), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showResetAllOverridesDialog) {
        StormModalDialog(
            onDismissRequest = { showResetAllOverridesDialog = false },
            showBottomBackButton = true,
            maxWidth = 390.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.reset_rom_config_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.reset_rom_config_confirm_message),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .clickable { showResetAllOverridesDialog = false }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.red)
                                .clickable {
                                    perGameCfg = PerGameWindosConfig()
                                    WindosPrefs.clearPerGameConfig(rom.id)
                                    showResetAllOverridesDialog = false
                                    Toast.makeText(context, context.getString(R.string.v870_rom_config_using_global), Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.reset), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = watermelon.text,
    enabled: Boolean = true,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (enabled) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            color = if (enabled) titleColor else colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            color = colors.text3,
            fontFamily = Manrope,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RomCheatsTab(
    rom: RomEntry,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val storageKey = remember(rom.id) { "windos_cheats_${rom.id}" }
    var cheats by remember(storageKey) {
        val raw = prefs.getString(storageKey, null)
        val decoded = if (!raw.isNullOrBlank()) {
            runCatching { cheatJson.decodeFromString<List<WindosCheatItem>>(raw) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        mutableStateOf(decoded)
    }
    var editingCheat by remember { mutableStateOf<WindosCheatItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist(next: List<WindosCheatItem>) {
        cheats = next
        prefs.edit().putString(storageKey, cheatJson.encodeToString(next)).apply()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.rom_cheats_count_fmt, cheats.count { it.enabled }, cheats.size),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (cheats.any { it.enabled }) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .clickable { persist(cheats.map { it.copy(enabled = false) }) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.rom_cheats_disable_all),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.green)
                    .clickable {
                        editingCheat = null
                        showEditor = true
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.rom_cheats_add),
                    color = Color(0xFF05060A),
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (cheats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(34.dp))
                    Text(
                        text = stringResource(R.string.rom_cheats_empty_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.rom_cheats_empty_desc),
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(cheats, key = { it.id }) { cheat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(
                                width = 1.dp,
                                color = if (cheat.enabled) colors.green.copy(alpha = 0.6f) else colors.line,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = cheat.name,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = cheat.code,
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingCheat = cheat
                                showEditor = true
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.text3, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { persist(cheats.filterNot { it.id == cheat.id }) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.vk_mgr_delete), tint = colors.red, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        WatermelonSwitch(
                            checked = cheat.enabled,
                            onCheckedChange = { checked ->
                                persist(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        var name by remember(editingCheat) { mutableStateOf(editingCheat?.name ?: "") }
        var code by remember(editingCheat) { mutableStateOf(editingCheat?.code ?: "") }
        val fieldColors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = colors.text,
            cursorColor = colors.green,
            focusedBorderColor = colors.green,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.green,
            unfocusedLabelColor = colors.text3,
            backgroundColor = colors.surface2,
        )
        StormModalDialog(
            onDismissRequest = { showEditor = false },
            showBottomBackButton = true,
            maxWidth = 420.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(if (editingCheat == null) R.string.rom_cheats_add else R.string.rom_cheats_edit),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rom_cheats_name_label)) },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(stringResource(R.string.rom_cheats_code_hint)) },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.green)
                            .clickable {
                                val cleanCode = code.trim()
                                if (cleanCode.isBlank()) return@clickable
                                val cleanName = name.trim().ifBlank { cleanCode.take(24) }
                                val existing = editingCheat
                                val updatedList = if (existing == null) {
                                    cheats + WindosCheatItem(
                                        id = UUID.randomUUID().toString(),
                                        name = cleanName,
                                        code = cleanCode,
                                        enabled = true,
                                    )
                                } else {
                                    cheats.map {
                                        if (it.id == existing.id) it.copy(name = cleanName, code = cleanCode) else it
                                    }
                                }
                                persist(updatedList)
                                showEditor = false
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.save),
                            color = Color(0xFF05060A),
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RomRetroAchievementsTab(
    isLoggedIn: Boolean,
    isLoading: Boolean,
    session: RaGameSession?,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val pills = rememberStormPillPalette()
    val context = LocalContext.current
    var filterIndex by remember { mutableIntStateOf(0) }

    if (!isLoggedIn) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                    .padding(22.dp),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = WatermelonColors.gold, modifier = Modifier.size(38.dp))
                Text(
                    text = stringResource(R.string.ra_not_logged_in),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.green)
                        .clickable(onClick = onOpenLogin)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ra_sign_in),
                        color = Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        return
    }

    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.green)
        }
        return
    }

    if (session == null || session.achievements.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                    .padding(22.dp),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.text3, modifier = Modifier.size(36.dp))
                Text(
                    text = stringResource(R.string.rom_ra_no_set),
                    color = colors.text2,
                    fontFamily = Manrope,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.retry), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }
            }
        }
        return
    }

    val filtered = remember(session.achievements, filterIndex) {
        when (filterIndex) {
            1 -> session.achievements.filter { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
            2 -> session.achievements.filterNot { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
            else -> session.achievements
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (session.gameIconUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(session.gameIconUrl).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = session.gameTitle,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StormColorPill(
                            text = "${session.unlockedCount}/${session.totalCount} (${session.completionPercent}%)",
                            bg = pills.amberBg,
                            textColor = pills.amberText,
                            mono = true,
                        )
                        StormColorPill(
                            text = "${session.earnedPoints}/${stringResource(R.string.unit_pts_fmt, session.totalPoints)}",
                            bg = pills.cyanBg,
                            textColor = pills.cyanText,
                            mono = true,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl)))
                        }
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.rom_ra_open_web), tint = colors.green, modifier = Modifier.size(18.dp))
                }
            }
            LinearProgressIndicator(
                progress = (session.completionPercent / 100f).coerceIn(0f, 1f),
                color = WatermelonColors.gold,
                backgroundColor = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                0 to R.string.rom_ra_filter_all,
                1 to R.string.rom_ra_filter_unlocked,
                2 to R.string.rom_ra_filter_locked,
            ).forEach { (idx, labelRes) ->
                val selected = filterIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .clickable { filterIndex = idx }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) Color(0xFF05060A) else colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(filtered, key = { it.id }) { ach ->
                val isUnlocked = ach.unlocked || ach.unlockedCasual || ach.unlockedHardcore
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(
                            width = 1.dp,
                            color = if (ach.unlockedHardcore) WatermelonColors.gold.copy(alpha = 0.7f) else if (isUnlocked) colors.green.copy(alpha = 0.55f) else colors.line,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ach.badgeUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(ach.badgeUrl).crossfade(true).build(),
                                contentDescription = ach.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = if (isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isUnlocked) WatermelonColors.gold else colors.text3,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = ach.title,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ach.description,
                            color = colors.text3,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            lineHeight = 14.5.sp,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StormColorPill(
                            text = stringResource(R.string.unit_pts_fmt, ach.points),
                            bg = pills.amberBg,
                            textColor = pills.amberText,
                            fontSize = 9.5.sp,
                            mono = true,
                        )
                        if (ach.unlockedHardcore) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = WatermelonColors.gold, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RomOfflineAchievementsTab(
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val scope = rememberCoroutineScope()
    var offlineSoftcore by remember { mutableStateOf(prefs.getBoolean("ra_offline_softcore", true)) }
    var queueRaw by remember { mutableStateOf(prefs.getString("ra_pending_queue", "[]") ?: "[]") }
    var syncing by remember { mutableStateOf(false) }

    val queueEntries = remember(queueRaw) {
        val arr = runCatching { JSONArray(queueRaw) }.getOrNull() ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val kind = obj.optString("kind", "achievement")
            val id = obj.optInt("id", 0)
            val hc = obj.optBoolean("hardcore", false)
            Triple(kind, id, hc)
        }
    }
    val queueCount = queueEntries.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WatermelonCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val next = !offlineSoftcore
                        offlineSoftcore = next
                        prefs.edit().putBoolean("ra_offline_softcore", next).apply()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ra_offline_softcore),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.rom_offline_queue_title),
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                    )
                }
                WatermelonSwitch(
                    checked = offlineSoftcore,
                    onCheckedChange = {
                        offlineSoftcore = it
                        prefs.edit().putBoolean("ra_offline_softcore", it).apply()
                    },
                )
            }
        }

        WatermelonCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rom_offline_queue_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (queueCount == 0) {
                                stringResource(R.string.rom_offline_queue_empty)
                            } else {
                                stringResource(R.string.rom_offline_queue_count, queueCount)
                            },
                            color = colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                    }
                }

                queueEntries.forEachIndexed { idx, (kind, id, hc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabel = if (kind.equals("leaderboard", ignoreCase = true)) {
                            stringResource(R.string.ra_kind_leaderboard)
                        } else {
                            stringResource(R.string.ra_kind_achievement)
                        }
                        Text(
                            text = "${idx + 1}. $kindLabel #$id",
                            color = colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = stringResource(if (hc) R.string.ra_mode_hardcore else R.string.ra_softcore_badge),
                            color = if (hc) WatermelonColors.gold else colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (syncing) colors.surface3 else colors.green)
                        .clickable(enabled = !syncing) {
                            scope.launch {
                                syncing = true
                                queueRaw = prefs.getString("ra_pending_queue", "[]") ?: "[]"
                                syncing = false
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.rom_offline_sync_none),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (syncing) "..." else stringResource(R.string.rom_offline_sync_now),
                        color = if (syncing) colors.text3 else Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
