package com.stormwindos.emulator.data

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.os.LocaleListCompat
import androidx.documentfile.provider.DocumentFile
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.model.AppOrientation
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.PerGameWindosConfig
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.model.RomSortMode
import com.stormwindos.emulator.model.RomViewMode
import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.vulkandriver.InstalledVulkanDriver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import ru.stormgames.windos.NativeCore
import java.io.File
import java.util.Locale

object WindosPrefs {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var prefs: SharedPreferences
    private val romCacheLock = Any()
    private val _cachedRomsFlow = MutableStateFlow<List<RomEntry>>(emptyList())
    val cachedRomsFlow: StateFlow<List<RomEntry>> = _cachedRomsFlow.asStateFlow()
    private val _sgwInstalledMetaFlow = MutableStateFlow<Map<String, SgwInstalledMeta>>(emptyMap())
    val sgwInstalledMetaFlow: StateFlow<Map<String, SgwInstalledMeta>> = _sgwInstalledMetaFlow.asStateFlow()

    val stormCompilerEnabledState = mutableStateOf(true)
    val stormCompilerModeState = mutableIntStateOf(NativeCore.COMPILER_AUTO)
    val stormCompilerProfileState = mutableStateOf(NativeCore.COMPILER_PROFILE_AUTO)
    val showCompilerTelemetryState = mutableStateOf(false)
    val showFpsCounterState = mutableStateOf(false)
    val fpsCounterPositionState = mutableIntStateOf(0)
    val enable3dChassisState = mutableStateOf(false)
    val autoSkinBezelOrientationState = mutableStateOf(false)
    val showTouchControlsState = mutableStateOf(true)
    val hideTouchOnGamepadState = mutableStateOf(true)
    val keepHotkeysOnGamepadState = mutableStateOf(true)
    val fastForwardModeState = mutableStateOf("hold") // "hold" or "toggle"
    val fastForwardSpeedState = mutableIntStateOf(3)
    val fastForwardMultiplierState = mutableStateOf(3.0f) // 0.5x .. 6.0x, 16.0f = MAX
    val rewindSpeedState = mutableStateOf(1.0f) // 0.5x .. 4.0x
    val runAheadFramesState = mutableIntStateOf(0)
    val autoSaveOnExitState = mutableStateOf(false)
    val autoLoadOnLaunchState = mutableStateOf(false)
    val periodicAutoSaveMinState = mutableIntStateOf(0)
    val swapPlayersState = mutableStateOf(false)
    val adpfEnabledState = mutableStateOf(true)
    val pinBigCoresState = mutableStateOf(true)
    val sgwDirectPlayEnabledState = mutableStateOf(false)
    val screenViewLockedState = mutableStateOf(false)
    val audioLatencyMsState = mutableIntStateOf(48)
    val audioStereoPanoramaState = mutableIntStateOf(0)
    val masterVolumeState = mutableStateOf(1.0f) // 0.0f..2.0f (0..200%)
    val tvCalibrationModeState = mutableStateOf("off")
    val tvCalibrationAsBackgroundState = mutableStateOf(false)

    // Graphics & Renderer (1=Vulkan default with safe OpenGL fallback, 2=OpenGL)
    val rendererBackendState = mutableIntStateOf(1)
    val preferredX86BackendState = mutableIntStateOf(NativeCore.CORE_AUTO)
    val resolutionScaleState = mutableIntStateOf(1) // 1..4x
    val fsrModeState = mutableIntStateOf(0) // 0=Off, 1=FSR1, 2=FSR3
    val fsrQualityState = mutableIntStateOf(1) // 0..3
    val rcasSharpnessState = mutableStateOf(0.35f)
    val depth3dModeState = mutableIntStateOf(0)
    val depth3dStrengthState = mutableStateOf(0.5f)
    val retroArchShaderPathState = mutableStateOf("")
    val vfx1VrModeState = mutableIntStateOf(1) // 0=Off, 1=SBS Stereo, 2=Anaglyph
    val vfx1HeadTrackingState = mutableStateOf(true)
    val monitorPhosphorState = mutableStateOf("color")

    // Library cards & badges
    val cardStyleState = mutableStateOf("glassmorphism")
    val showPlatformBadgeState = mutableStateOf(false)
    val showRegionBadgeState = mutableStateOf(true)
    val showHardwareBadgeState = mutableStateOf(true)
    val showRaBadgeState = mutableStateOf(true)

    // Per-system 3D skins, overlays & backend overrides (10 independent profiles)
    private val systemSkinStates = ConsoleSystem.entries.associateWith {
        mutableStateOf(defaultSkinKeyFor(it))
    }
    private val systemSkinDimmingStates = ConsoleSystem.entries.associateWith {
        mutableIntStateOf(100)
    }
    private val systemOverlayStates = ConsoleSystem.entries.associateWith {
        mutableStateOf(defaultOverlayFor(it))
    }
    private val systemBackendOverrideStates = ConsoleSystem.entries.associateWith {
        mutableIntStateOf(NativeCore.CORE_AUTO)
    }

    // OS Disk images for Windows 3x & 9x
    val win3xDiskPathState = mutableStateOf("")
    val win9xDiskPathState = mutableStateOf("")
    val customSystemBiosDirState = mutableStateOf("")

    // Library & SGW
    val romFoldersState = mutableStateOf<List<String>>(emptyList())
    val installedVulkanDriversState = mutableStateOf<List<InstalledVulkanDriver>>(emptyList())
    val activeVulkanDriverIdState = mutableStateOf("")
    val showBootSplashState = mutableStateOf(false)
    val romViewModeState = mutableStateOf(RomViewMode.LIST)
    val romSortModeState = mutableStateOf(RomSortMode.TITLE)
    val romFilterState = mutableStateOf(RomFilter.ALL)

    var detectedTotalRamMb: Long = 4096L
        private set
    var detectedPrimaryAbi: String = "arm64-v8a"
        private set
    var isLowEndDevice: Boolean = false
        private set

    fun defaultSkinKeyFor(system: ConsoleSystem): String = when (system) {
        ConsoleSystem.MS_DOS -> "dos_storm_cyber"
        ConsoleSystem.MSX -> "msx_sony_hb75"
        ConsoleSystem.MSX2 -> "msx2_philips_8250"
        ConsoleSystem.MSX2_PLUS -> "msx2p_panasonic_wx"
        ConsoleSystem.MSX_TURBO_R -> "tr_panasonic_gt"
        ConsoleSystem.WINDOWS_3X -> "win3x_progman"
        ConsoleSystem.WINDOWS_9X -> "win9x_storm_aurora"
        ConsoleSystem.IBM_PCJR -> "ibm_pcjr_home"
        ConsoleSystem.TANDY_VIS -> "tandy_vis_deck"
        ConsoleSystem.SPECTRAVIDEO_SV318 -> "svi_318_classic"
    }

    fun defaultOverlayFor(system: ConsoleSystem): SystemOverlayProfile = when (system) {
        ConsoleSystem.MS_DOS,
        ConsoleSystem.IBM_PCJR,
        -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.PC_GAMEPAD.key,
            buttonStyle = "dos_crt",
            shaderOverlay = NativeCore.FILTER_NEAREST,
            defaultSkinKey = defaultSkinKeyFor(system),
        )
        ConsoleSystem.TANDY_VIS -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.TANDY_VIS_REMOTE.key,
            buttonStyle = "tandy_vis",
            shaderOverlay = NativeCore.FILTER_NEAREST,
            defaultSkinKey = defaultSkinKeyFor(system),
            directTouchMouse = true,
        )
        ConsoleSystem.MSX,
        ConsoleSystem.MSX2,
        ConsoleSystem.MSX2_PLUS,
        ConsoleSystem.MSX_TURBO_R,
        -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.MSX_COMPUTER.key,
            buttonStyle = "msx_neon",
            shaderOverlay = NativeCore.FILTER_NEAREST,
            defaultSkinKey = defaultSkinKeyFor(system),
        )
        ConsoleSystem.SPECTRAVIDEO_SV318 -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.SVI_JOYSTICK.key,
            buttonStyle = "zemmix_svi",
            shaderOverlay = NativeCore.FILTER_NEAREST,
            defaultSkinKey = defaultSkinKeyFor(system),
        )
        ConsoleSystem.WINDOWS_3X,
        ConsoleSystem.WINDOWS_9X,
        -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.WINDOWS_MOUSE.key,
            buttonStyle = "win_glass",
            shaderOverlay = NativeCore.FILTER_NEAREST,
            defaultSkinKey = defaultSkinKeyFor(system),
            directTouchMouse = true,
        )
    }

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        val appCtx = context.applicationContext
        prefs = PreferenceManager.getDefaultSharedPreferences(appCtx)
        detectDeviceCapabilities(appCtx)

        val storedProfile = prefs.getString("storm_compiler_profile", null)
        val migratedProfile = if (!storedProfile.isNullOrBlank()) {
            NativeCore.normalizeCompilerProfile(storedProfile)
        } else if (prefs.contains("enable_storm_compiler") || prefs.contains("storm_compiler_mode")) {
            val legacyEnabled = prefs.getBoolean("enable_storm_compiler", true)
            val legacyMode = prefs.getInt("storm_compiler_mode", NativeCore.COMPILER_PERFORMANCE)
            val resolved = if (!legacyEnabled || legacyMode <= 0) NativeCore.COMPILER_PROFILE_COMPATIBILITY
            else NativeCore.nativeModeToProfile(legacyMode)
            prefs.edit().putString("storm_compiler_profile", resolved).apply()
            resolved
        } else {
            NativeCore.COMPILER_PROFILE_AUTO
        }
        stormCompilerProfileState.value = migratedProfile
        stormCompilerEnabledState.value = migratedProfile != NativeCore.COMPILER_PROFILE_COMPATIBILITY
        stormCompilerModeState.intValue = NativeCore.profileToNativeMode(migratedProfile)
        showCompilerTelemetryState.value = prefs.getBoolean("show_compiler_telemetry", false)
        if (!prefs.getBoolean("v130_hide_fps_default", false)) {
            prefs.edit()
                .putBoolean("show_fps_counter", false)
                .putBoolean("v130_hide_fps_default", true)
                .apply()
        }
        showFpsCounterState.value = prefs.getBoolean("show_fps_counter", false)
        fpsCounterPositionState.intValue = prefs.getInt("fps_counter_position", 0).coerceIn(0, 3)
        if (!prefs.getBoolean("v130_disable_3d_chassis_default", false)) {
            prefs.edit()
                .putBoolean("enable_3d_chassis", false)
                .putBoolean("v130_disable_3d_chassis_default", true)
                .apply()
        }
        enable3dChassisState.value = prefs.getBoolean("enable_3d_chassis", false)
        autoSkinBezelOrientationState.value = prefs.getBoolean("auto_skin_bezel_orientation", false)
        showBootSplashState.value = !prefs.getBoolean("skip_bios", true)
        romViewModeState.value = runCatching {
            RomViewMode.valueOf(prefs.getString("rom_view_mode", RomViewMode.LIST.name) ?: RomViewMode.LIST.name)
        }.getOrDefault(RomViewMode.LIST)
        showTouchControlsState.value = prefs.getBoolean("show_touch_controls", true)
        hideTouchOnGamepadState.value = prefs.getBoolean("hide_touch_on_gamepad", true)
        keepHotkeysOnGamepadState.value = prefs.getBoolean("keep_hotkeys_on_gamepad", true)
        fastForwardModeState.value = prefs.getString("fast_forward_mode", "hold") ?: "hold"
        fastForwardSpeedState.intValue = prefs.getInt("fast_forward_speed", 3).coerceIn(1, 16)
        val rawFfMult = prefs.getFloat(
            "fast_forward_multiplier",
            fastForwardSpeedState.intValue.toFloat(),
        )
        fastForwardMultiplierState.value = when {
            rawFfMult <= 0f || rawFfMult >= 10.0f -> 16.0f
            else -> rawFfMult.coerceIn(0.5f, 6.0f)
        }
        rewindSpeedState.value = prefs.getFloat("rewind_speed", 1.0f).coerceIn(0.5f, 4.0f)
        runAheadFramesState.intValue = prefs.getInt("run_ahead_frames", 0).coerceIn(0, 3)
        autoSaveOnExitState.value = prefs.getBoolean("auto_save_state_on_exit", false)
        autoLoadOnLaunchState.value = prefs.getBoolean("auto_load_state_on_launch", false)
        periodicAutoSaveMinState.intValue = prefs.getInt("periodic_auto_save_interval_minutes", 0).coerceAtLeast(0)
        swapPlayersState.value = prefs.getBoolean("swap_players", false)
        adpfEnabledState.value = prefs.getBoolean("adpf_enabled", true)
        pinBigCoresState.value = prefs.getBoolean("pin_big_cores", true)
        sgwDirectPlayEnabledState.value = prefs.getBoolean("sgw_direct_play_enabled", false)
        screenViewLockedState.value = prefs.getBoolean("screen_view_locked", false)
        audioLatencyMsState.intValue = prefs.getInt("audio_latency_ms", 48).coerceIn(6, 192)
        audioStereoPanoramaState.intValue = prefs.getInt("audio_stereo_panorama", 0).coerceIn(0, 12)
        masterVolumeState.value = prefs.getInt("audio_volume", 100).coerceIn(0, 200) / 100f
        tvCalibrationModeState.value = prefs.getString("tv_calibration_mode", "off") ?: "off"
        tvCalibrationAsBackgroundState.value = prefs.getBoolean("tv_calibration_background", false)

        val rawBackend = prefs.getInt("renderer_backend", 1)
        rendererBackendState.intValue = if (rawBackend == 2) 2 else 1
        preferredX86BackendState.intValue = prefs.getInt("preferred_x86_backend", NativeCore.CORE_AUTO)
        resolutionScaleState.intValue = prefs.getInt("resolution_scale", 1).coerceIn(1, 4)
        fsrModeState.intValue = prefs.getInt("fsr_mode", 0)
        fsrQualityState.intValue = prefs.getInt("fsr_quality", 1)
        rcasSharpnessState.value = prefs.getFloat("rcas_sharpness", 0.35f)
        depth3dModeState.intValue = prefs.getInt("depth_3d_mode", 0)
        depth3dStrengthState.value = prefs.getFloat("depth_3d_strength", 0.5f)
        retroArchShaderPathState.value = prefs.getString("retroarch_shader_path", "") ?: ""
        vfx1VrModeState.intValue = prefs.getInt("vfx1_vr_mode", 1).coerceIn(0, 2)
        vfx1HeadTrackingState.value = prefs.getBoolean("vfx1_head_tracking", true)
        monitorPhosphorState.value = prefs.getString("monitor_phosphor", "color") ?: "color"

        cardStyleState.value = prefs.getString("rom_card_style", "glassmorphism") ?: "glassmorphism"
        if (!prefs.getBoolean("badge_defaults_v3_no_plat", false)) {
            prefs.edit()
                .putBoolean("show_platform_badge", false)
                .putBoolean("show_region_badge", true)
                .putBoolean("show_hardware_badge", true)
                .putBoolean("show_ra_badge", true)
                .putBoolean("badge_defaults_v3_no_plat", true)
                .apply()
        }
        showPlatformBadgeState.value = prefs.getBoolean("show_platform_badge", false)
        showRegionBadgeState.value = prefs.getBoolean("show_region_badge", true)
        showHardwareBadgeState.value = prefs.getBoolean("show_hardware_badge", true)
        showRaBadgeState.value = prefs.getBoolean("show_ra_badge", true)

        win3xDiskPathState.value = prefs.getString("win3x_disk_path", "") ?: ""
        win9xDiskPathState.value = prefs.getString("win9x_disk_path", "") ?: ""
        customSystemBiosDirState.value = prefs.getString("custom_system_bios_dir", "") ?: ""

        for (sys in ConsoleSystem.entries) {
            systemSkinStates[sys]?.value = prefs.getString("skin_${sys.name}", defaultSkinKeyFor(sys)) ?: defaultSkinKeyFor(sys)
            systemSkinDimmingStates[sys]?.intValue = prefs.getInt("skin_dim_${sys.name}", 100)
            systemBackendOverrideStates[sys]?.intValue = prefs.getInt("backend_${sys.name}", NativeCore.CORE_AUTO)
            val rawOv = prefs.getString("overlay_${sys.name}", null)
            systemOverlayStates[sys]?.value = if (!rawOv.isNullOrBlank()) {
                runCatching { json.decodeFromString<SystemOverlayProfile>(rawOv) }.getOrDefault(defaultOverlayFor(sys))
            } else {
                defaultOverlayFor(sys)
            }
        }

        romFoldersState.value = loadStringList("rom_folders").ifEmpty {
            val defaultDir = File(Environment.getExternalStorageDirectory(), "STORM WINDOS/roms")
            runCatching { defaultDir.mkdirs() }
            listOf(defaultDir.absolutePath)
        }
        installedVulkanDriversState.value = loadInstalledVulkanDrivers()
        activeVulkanDriverIdState.value = prefs.getString("active_vulkan_driver_id", "") ?: ""
        _cachedRomsFlow.value = getCachedRoms()
        _sgwInstalledMetaFlow.value = getSgwInstalledMeta()
    }

    private fun detectDeviceCapabilities(context: Context) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                detectedTotalRamMb = mi.totalMem / (1024L * 1024L)
            }
            detectedPrimaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
            isLowEndDevice = detectedTotalRamMb in 1..3200 || !detectedPrimaryAbi.contains("64")
        }
    }

    fun getSkinKey(system: ConsoleSystem): String = systemSkinStates[system]?.value ?: defaultSkinKeyFor(system)
    fun setSkinKey(system: ConsoleSystem, key: String) {
        systemSkinStates[system]?.value = key
        prefs.edit().putString("skin_${system.name}", key).apply()
    }

    fun setShowBootSplash(show: Boolean) {
        showBootSplashState.value = show
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean("skip_bios", !show).apply()
        }
    }

    fun setRomViewMode(mode: RomViewMode) {
        romViewModeState.value = mode
        if (::prefs.isInitialized) {
            prefs.edit().putString("rom_view_mode", mode.name).apply()
        }
    }

    fun setAutoSkinBezelOrientation(enabled: Boolean) {
        autoSkinBezelOrientationState.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean("auto_skin_bezel_orientation", enabled).apply()
        }
        if (enabled) {
            enableAutoSkinBezelDefaults()
        } else {
            val skinEnabled = false
            setEnable3dChassis(skinEnabled)
            val bezelDisabledKey = "off"
            ConsoleSystem.entries.forEach { sys ->
                val cur = getOverlayProfile(sys)
                if (cur.bezelId.isNotBlank() && !cur.bezelId.equals(bezelDisabledKey, ignoreCase = true)) {
                    saveOverlayProfile(sys, cur.copy(bezelId = ""))
                }
            }
        }
    }

    private fun enableAutoSkinBezelDefaults() {
        setEnable3dChassis(true)
        ConsoleSystem.entries.forEach { sys ->
            val cur = getOverlayProfile(sys)
            if (cur.bezelId.isBlank() || cur.bezelId.equals("none", ignoreCase = true)) {
                val platDir = if (sys == ConsoleSystem.SPECTRAVIDEO_SV318) "spectravideo" else sys.name.lowercase()
                saveOverlayProfile(sys, cur.copy(bezelId = "${platDir}__hardware_art"))
            }
        }
    }

    fun setEnable3dChassis(enabled: Boolean) {
        enable3dChassisState.value = enabled
        if (::prefs.isInitialized) {
            prefs.edit().putBoolean("enable_3d_chassis", enabled).apply()
        }
    }

    fun setShowTouchControls(show: Boolean) {
        showTouchControlsState.value = show
        if (::prefs.isInitialized) prefs.edit().putBoolean("show_touch_controls", show).apply()
    }

    fun setHideTouchOnGamepad(hide: Boolean) {
        hideTouchOnGamepadState.value = hide
        if (::prefs.isInitialized) prefs.edit().putBoolean("hide_touch_on_gamepad", hide).apply()
    }

    fun setKeepHotkeysOnGamepad(keep: Boolean) {
        keepHotkeysOnGamepadState.value = keep
        if (::prefs.isInitialized) prefs.edit().putBoolean("keep_hotkeys_on_gamepad", keep).apply()
    }

    fun setFastForwardMode(mode: String) {
        val norm = if (mode.equals("toggle", ignoreCase = true)) "toggle" else "hold"
        fastForwardModeState.value = norm
        if (::prefs.isInitialized) prefs.edit().putString("fast_forward_mode", norm).apply()
    }

    fun setFpsCounterPosition(pos: Int) {
        val clamped = pos.coerceIn(0, 3)
        fpsCounterPositionState.intValue = clamped
        if (::prefs.isInitialized) prefs.edit().putInt("fps_counter_position", clamped).apply()
    }

    fun setFastForwardSpeed(speed: Int) {
        val mult = if (speed <= 0 || speed >= 10) 16.0f else speed.coerceIn(1, 6).toFloat()
        setFastForwardMultiplier(mult)
    }

    fun setFastForwardMultiplier(multiplier: Float) {
        val clamped = when {
            multiplier.isNaN() -> 3.0f
            multiplier <= 0f || multiplier >= 10.0f -> 16.0f
            else -> multiplier.coerceIn(0.5f, 6.0f)
        }
        val intStep = if (clamped >= 10.0f) 16 else kotlin.math.round(clamped).toInt().coerceIn(1, 6)
        fastForwardMultiplierState.value = clamped
        fastForwardSpeedState.intValue = intStep
        if (::prefs.isInitialized) {
            prefs.edit()
                .putFloat("fast_forward_multiplier", clamped)
                .putInt("fast_forward_speed", intStep)
                .apply()
        }
    }

    fun setRewindSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 4.0f)
        rewindSpeedState.value = clamped
        if (::prefs.isInitialized) prefs.edit().putFloat("rewind_speed", clamped).apply()
    }

    fun setSwapPlayers(swap: Boolean) {
        swapPlayersState.value = swap
        if (::prefs.isInitialized) prefs.edit().putBoolean("swap_players", swap).apply()
    }

    fun setAdpfEnabled(enabled: Boolean) {
        adpfEnabledState.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean("adpf_enabled", enabled).apply()
    }

    fun setPinBigCores(enabled: Boolean) {
        pinBigCoresState.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean("pin_big_cores", enabled).apply()
    }

    fun setSgwDirectPlayEnabled(enabled: Boolean) {
        sgwDirectPlayEnabledState.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean("sgw_direct_play_enabled", enabled).apply()
    }

    fun setResolutionScale(scale: Int) {
        val clamped = scale.coerceIn(1, 4)
        resolutionScaleState.intValue = clamped
        if (::prefs.isInitialized) prefs.edit().putInt("resolution_scale", clamped).apply()
    }

    fun setScreenViewLocked(locked: Boolean) {
        screenViewLockedState.value = locked
        if (::prefs.isInitialized) prefs.edit().putBoolean("screen_view_locked", locked).apply()
    }

    fun setAudioLatencyMs(latencyMs: Int) {
        val clamped = latencyMs.coerceIn(6, 192)
        audioLatencyMsState.intValue = clamped
        if (::prefs.isInitialized) prefs.edit().putInt("audio_latency_ms", clamped).apply()
    }

    fun setAudioStereoPanorama(level: Int) {
        val clamped = level.coerceIn(0, 12)
        audioStereoPanoramaState.intValue = clamped
        if (::prefs.isInitialized) prefs.edit().putInt("audio_stereo_panorama", clamped).apply()
    }

    fun setTvCalibrationMode(modeId: String) {
        val clean = modeId.trim().ifBlank { "off" }
        tvCalibrationModeState.value = clean
        if (::prefs.isInitialized) prefs.edit().putString("tv_calibration_mode", clean).apply()
    }

    fun setTvCalibrationAsBackground(enabled: Boolean) {
        tvCalibrationAsBackgroundState.value = enabled
        if (::prefs.isInitialized) prefs.edit().putBoolean("tv_calibration_background", enabled).apply()
    }

    fun getSkinDimming(system: ConsoleSystem): Int = systemSkinDimmingStates[system]?.intValue ?: 100
    fun setSkinDimming(system: ConsoleSystem, pct: Int) {
        val clamped = pct.coerceIn(20, 100)
        systemSkinDimmingStates[system]?.intValue = clamped
        prefs.edit().putInt("skin_dim_${system.name}", clamped).apply()
    }

    fun getOverlayProfile(system: ConsoleSystem): SystemOverlayProfile =
        systemOverlayStates[system]?.value ?: defaultOverlayFor(system)

    fun saveOverlayProfile(system: ConsoleSystem, profile: SystemOverlayProfile) {
        systemOverlayStates[system]?.value = profile
        prefs.edit().putString("overlay_${system.name}", json.encodeToString(profile)).apply()
    }

    fun getSystemBackendOverride(system: ConsoleSystem): Int =
        systemBackendOverrideStates[system]?.intValue ?: NativeCore.CORE_AUTO

    fun setSystemBackendOverride(system: ConsoleSystem, backend: Int) {
        val clamped = backend.coerceIn(NativeCore.CORE_AUTO, NativeCore.CORE_PC86)
        systemBackendOverrideStates[system]?.intValue = clamped
        prefs.edit().putInt("backend_${system.name}", clamped).apply()
    }

    fun setPreferredX86Backend(backend: Int) {
        val clamped = backend.coerceIn(NativeCore.CORE_AUTO, NativeCore.CORE_PC86)
        preferredX86BackendState.intValue = clamped
        prefs.edit().putInt("preferred_x86_backend", clamped).apply()
    }

    fun getOsDiskPathFor(system: ConsoleSystem): String = when (system) {
        ConsoleSystem.WINDOWS_3X -> win3xDiskPathState.value
        ConsoleSystem.WINDOWS_9X -> win9xDiskPathState.value
        else -> ""
    }

    fun setOsDiskPathFor(system: ConsoleSystem, path: String) {
        val clean = path.trim()
        val key = when (system) {
            ConsoleSystem.WINDOWS_3X -> {
                win3xDiskPathState.value = clean
                "win3x_disk_path"
            }
            ConsoleSystem.WINDOWS_9X -> {
                win9xDiskPathState.value = clean
                "win9x_disk_path"
            }
            else -> return
        }
        prefs.edit().putString(key, clean).apply()
    }

    fun setVfx1VrMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        vfx1VrModeState.intValue = clamped
        prefs.edit().putInt("vfx1_vr_mode", clamped).apply()
    }

    fun setVfx1HeadTracking(enabled: Boolean) {
        vfx1HeadTrackingState.value = enabled
        prefs.edit().putBoolean("vfx1_head_tracking", enabled).apply()
    }

    fun setMonitorPhosphor(phosphor: String) {
        val clean = phosphor.trim().ifBlank { "color" }
        monitorPhosphorState.value = clean
        prefs.edit().putString("monitor_phosphor", clean).apply()
    }

    fun setCardStyle(style: String) {
        val clean = style.trim().ifBlank { "glassmorphism" }
        cardStyleState.value = clean
        prefs.edit().putString("rom_card_style", clean).apply()
    }

    fun setShowPlatformBadge(show: Boolean) {
        showPlatformBadgeState.value = show
        prefs.edit().putBoolean("show_platform_badge", show).apply()
    }

    fun setShowRegionBadge(show: Boolean) {
        showRegionBadgeState.value = show
        prefs.edit().putBoolean("show_region_badge", show).apply()
    }

    fun setShowHardwareBadge(show: Boolean) {
        showHardwareBadgeState.value = show
        prefs.edit().putBoolean("show_hardware_badge", show).apply()
    }

    fun setShowRaBadge(show: Boolean) {
        showRaBadgeState.value = show
        prefs.edit().putBoolean("show_ra_badge", show).apply()
    }

    fun setStormCompilerEnabled(enabled: Boolean) {
        val nextProfile = if (!enabled) {
            NativeCore.COMPILER_PROFILE_COMPATIBILITY
        } else if (stormCompilerProfileState.value == NativeCore.COMPILER_PROFILE_COMPATIBILITY) {
            NativeCore.COMPILER_PROFILE_AUTO
        } else {
            stormCompilerProfileState.value
        }
        setStormCompilerProfile(nextProfile)
    }

    fun setStormCompilerMode(mode: Int) {
        val m = mode.coerceIn(0, 4)
        setStormCompilerProfile(NativeCore.nativeModeToProfile(m))
    }

    fun setStormCompilerProfile(profile: String) {
        val norm = NativeCore.normalizeCompilerProfile(profile)
        val nativeMode = NativeCore.profileToNativeMode(norm)
        stormCompilerProfileState.value = norm
        stormCompilerModeState.intValue = nativeMode
        stormCompilerEnabledState.value = norm != NativeCore.COMPILER_PROFILE_COMPATIBILITY
        if (::prefs.isInitialized) {
            prefs.edit()
                .putString("storm_compiler_profile", norm)
                .putInt("storm_compiler_mode", nativeMode)
                .putBoolean("enable_storm_compiler", norm != NativeCore.COMPILER_PROFILE_COMPATIBILITY)
                .apply()
        }
    }

    fun getEffectiveCompilerProfile(): String =
        NativeCore.normalizeCompilerProfile(stormCompilerProfileState.value)

    fun getEffectiveCompilerMode(): Int =
        NativeCore.profileToNativeMode(getEffectiveCompilerProfile())

    fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 2.0f)
        masterVolumeState.value = clamped
        if (::prefs.isInitialized) {
            prefs.edit().putInt("audio_volume", (clamped * 100f).toInt().coerceIn(0, 200)).apply()
        }
    }

    fun setRendererBackend(backend: Int) {
        val normalized = if (backend == 2) 2 else 1
        rendererBackendState.intValue = normalized
        prefs.edit().putInt("renderer_backend", normalized).apply()
    }

    fun setRomFolders(folders: List<String>) {
        val distinct = folders.distinct()
        romFoldersState.value = distinct
        saveStringList("rom_folders", distinct)
    }

    fun getCachedRoms(): List<RomEntry> {
        if (!::prefs.isInitialized) return emptyList()
        synchronized(romCacheLock) {
            return runCatching {
                val raw = prefs.getString("cached_roms_json", null) ?: return emptyList()
                json.decodeFromString<List<RomEntry>>(raw)
            }.getOrDefault(emptyList())
        }
    }

    fun saveCachedRoms(roms: List<RomEntry>) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            prefs.edit().putString("cached_roms_json", json.encodeToString(roms)).apply()
            _cachedRomsFlow.value = roms
        }
    }

    fun pruneMissingCachedRoms(context: Context): List<RomEntry> {
        if (!::prefs.isInitialized) return emptyList()
        val cached = getCachedRoms()
        val meta = getSgwInstalledMeta()
        val existingRoms = cached.filter { doesRomExistOnDisk(context, it.path) }
        if (existingRoms.size != cached.size) {
            saveCachedRoms(existingRoms)
        }
        val existingPaths = existingRoms.mapTo(HashSet(existingRoms.size)) { it.path }
        val staleMetaKeys = meta.keys.filter { key ->
            key !in existingPaths && !doesRomExistOnDisk(context, key)
        }
        if (staleMetaKeys.isNotEmpty()) {
            val cleaned = meta.toMutableMap()
            staleMetaKeys.forEach { cleaned.remove(it) }
            saveSgwInstalledMetaMap(cleaned)
        }
        return existingRoms
    }

    private fun doesRomExistOnDisk(context: Context, pathOrUri: String): Boolean {
        if (pathOrUri.isBlank()) return false
        if (!pathOrUri.startsWith("content://") && !pathOrUri.startsWith("file://")) {
            val f = File(pathOrUri)
            return f.exists() && f.isFile && f.length() > 0L
        }
        val uri = runCatching { Uri.parse(pathOrUri) }.getOrNull() ?: return false
        if (uri.scheme == null || uri.scheme == "file") {
            val p = uri.path ?: return false
            val f = File(p)
            return f.exists() && f.isFile && f.length() > 0L
        }
        val docExists = runCatching {
            DocumentFile.fromSingleUri(context, uri)?.let { it.exists() && it.isFile }
        }.getOrNull()
        if (docExists == true) return true
        val fdExists = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize > 0L } ?: false
        }.getOrDefault(false)
        if (fdExists) return true
        if (uri.scheme == "content" && uri.authority == "com.android.externalstorage.documents") {
            val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            if (docId != null && docId.startsWith("primary:")) {
                val rel = docId.removePrefix("primary:").trimStart('/')
                val f = File("/storage/emulated/0", rel)
                return f.exists() && f.isFile && f.length() > 0L
            }
        }
        return false
    }

    fun getSgwInstalledMeta(): Map<String, SgwInstalledMeta> {
        if (!::prefs.isInitialized) return emptyMap()
        synchronized(romCacheLock) {
            return runCatching {
                val raw = prefs.getString("sgw_installed_meta_json", null) ?: return emptyMap()
                json.decodeFromString<Map<String, SgwInstalledMeta>>(raw)
            }.getOrDefault(emptyMap())
        }
    }

    fun putSgwInstalledMeta(romPath: String, meta: SgwInstalledMeta) {
        if (!::prefs.isInitialized || romPath.isBlank()) return
        synchronized(romCacheLock) {
            val map = getSgwInstalledMeta().toMutableMap()
            map[romPath] = meta
            saveSgwInstalledMetaMap(map)
        }
    }

    fun removeSgwInstalledMeta(romPath: String) {
        if (!::prefs.isInitialized || romPath.isBlank()) return
        synchronized(romCacheLock) {
            val map = getSgwInstalledMeta().toMutableMap()
            if (map.remove(romPath) != null) {
                saveSgwInstalledMetaMap(map)
            }
        }
    }

    fun saveSgwInstalledMetaMap(map: Map<String, SgwInstalledMeta>) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            val copy = map.toMap()
            prefs.edit().putString("sgw_installed_meta_json", json.encodeToString(copy)).apply()
            _sgwInstalledMetaFlow.value = copy
        }
    }

    fun saveSgwInstalledMeta(map: Map<String, SgwInstalledMeta>) {
        saveSgwInstalledMetaMap(map)
    }

    fun getInstalledVulkanDrivers(): List<InstalledVulkanDriver> = installedVulkanDriversState.value
    fun saveInstalledVulkanDrivers(list: List<InstalledVulkanDriver>) {
        installedVulkanDriversState.value = list
        prefs.edit().putString("installed_vulkan_drivers_json", json.encodeToString(list)).commit()
    }
    private fun loadInstalledVulkanDrivers(): List<InstalledVulkanDriver> = runCatching {
        val raw = prefs.getString("installed_vulkan_drivers_json", null) ?: return emptyList()
        json.decodeFromString<List<InstalledVulkanDriver>>(raw)
    }.getOrDefault(emptyList())

    fun getActiveVulkanDriverId(): String = activeVulkanDriverIdState.value
    fun setActiveVulkanDriverId(id: String) {
        activeVulkanDriverIdState.value = id
        prefs.edit().putString("active_vulkan_driver_id", id).commit()
    }

    fun getActiveVulkanDriverPath(): String {
        val id = activeVulkanDriverIdState.value
        if (id.isBlank()) return ""
        return installedVulkanDriversState.value.firstOrNull { it.id == id }?.soPath ?: ""
    }

    fun getOrientationPreference(): AppOrientation =
        AppOrientation.fromKey(prefs.getString("app_orientation", AppOrientation.AUTO.key))

    fun setOrientationPreference(o: AppOrientation) {
        prefs.edit().putString("app_orientation", o.key).apply()
    }

    fun normalizeLanguageTag(tag: String?): String {
        val clean = tag?.trim().orEmpty()
        if (clean.isBlank() || clean.equals("default", ignoreCase = true) || clean.equals("system", ignoreCase = true)) {
            return ""
        }
        val lower = clean.lowercase(Locale.ROOT).replace('_', '-')
        return when {
            lower == "in" || lower.startsWith("in-") || lower == "id" || lower.startsWith("id-") -> "id"
            else -> clean
        }
    }

    fun getAppLanguageTag(): String = normalizeLanguageTag(prefs.getString("app_language", ""))
    fun setAppLanguageTag(tag: String) {
        val normalized = normalizeLanguageTag(tag)
        prefs.edit().putString("app_language", normalized).apply()
        val list = if (normalized.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(normalized)
        AppCompatDelegate.setApplicationLocales(list)
    }

    fun getUiThemeKey(): String = prefs.getString("ui_theme_key", null)
        ?: prefs.getString("theme", "midnight")
        ?: "midnight"

    fun setUiThemeKey(key: String) {
        val normalized = key.trim().lowercase(Locale.ROOT).ifBlank { "system" }
        prefs.edit()
            .putString("ui_theme_key", normalized)
            .putString("theme", normalized)
            .apply()
    }

    fun getPerGameConfig(romId: String): PerGameWindosConfig {
        if (!::prefs.isInitialized || romId.isBlank()) return PerGameWindosConfig()
        val raw = prefs.getString("per_game_cfg_json_$romId", null)
        val base = if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<PerGameWindosConfig>(raw) }.getOrDefault(PerGameWindosConfig())
        } else {
            PerGameWindosConfig()
        }
        return base.copy(
            backendOverride = if (base.backendOverride != -1) base.backendOverride else prefs.getInt("per_game_backend_$romId", -1),
            compilerOverride = if (base.compilerOverride != -1) base.compilerOverride else prefs.getInt("per_game_compiler_$romId", -1),
            rendererOverride = if (base.rendererOverride != -1) base.rendererOverride else prefs.getInt("per_game_renderer_$romId", -1),
            filterOverride = if (base.filterOverride != -1) base.filterOverride else prefs.getInt("per_game_filter_$romId", -1),
            audioOverride = if (base.audioOverride != -1) base.audioOverride else prefs.getInt("per_game_audio_$romId", -1),
            raOverride = if (base.raOverride != -1) base.raOverride else prefs.getInt("per_game_ra_$romId", -1),
        )
    }

    fun savePerGameConfig(romId: String, cfg: PerGameWindosConfig) {
        if (!::prefs.isInitialized || romId.isBlank()) return
        val editor = prefs.edit().putString("per_game_cfg_json_$romId", json.encodeToString(cfg))
        fun syncInt(key: String, value: Int) {
            if (value == -1) editor.remove(key) else editor.putInt(key, value)
        }
        syncInt("per_game_backend_$romId", cfg.backendOverride)
        syncInt("per_game_compiler_$romId", cfg.compilerOverride)
        syncInt("per_game_renderer_$romId", cfg.rendererOverride)
        syncInt("per_game_filter_$romId", cfg.filterOverride)
        syncInt("per_game_audio_$romId", cfg.audioOverride)
        syncInt("per_game_ra_$romId", cfg.raOverride)
        editor.apply()
    }

    fun clearPerGameConfig(romId: String) {
        if (!::prefs.isInitialized || romId.isBlank()) return
        prefs.edit()
            .remove("per_game_cfg_json_$romId")
            .remove("per_game_backend_$romId")
            .remove("per_game_compiler_$romId")
            .remove("per_game_renderer_$romId")
            .remove("per_game_filter_$romId")
            .remove("per_game_audio_$romId")
            .remove("per_game_ra_$romId")
            .apply()
    }

    fun getWindosCheatCount(romId: String): Int {
        if (!::prefs.isInitialized || romId.isBlank()) return 0
        val raw = prefs.getString("windos_cheats_$romId", null) ?: return 0
        return runCatching { Regex("\"enabled\"\\s*:\\s*true").findAll(raw).count() }.getOrDefault(0)
    }

    private fun loadStringList(key: String): List<String> = runCatching {
        val raw = prefs.getString(key, null) ?: return emptyList()
        json.decodeFromString<List<String>>(raw)
    }.getOrDefault(emptyList())

    private fun saveStringList(key: String, list: List<String>) {
        prefs.edit().putString(key, json.encodeToString(list)).apply()
    }
}
