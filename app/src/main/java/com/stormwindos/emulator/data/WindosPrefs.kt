package com.stormwindos.emulator.data

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.os.Environment
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.model.AppOrientation
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.model.RomSortMode
import com.stormwindos.emulator.model.RomViewMode
import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.vulkandriver.InstalledVulkanDriver
import kotlinx.serialization.json.Json
import ru.stormgames.windos.NativeCore
import java.io.File

object WindosPrefs {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var prefs: SharedPreferences

    val stormCompilerEnabledState = mutableStateOf(true)
    val stormCompilerModeState = mutableIntStateOf(NativeCore.COMPILER_TURBO)
    val showCompilerTelemetryState = mutableStateOf(false)
    val showFpsCounterState = mutableStateOf(true)

    // Graphics & Renderer
    val rendererBackendState = mutableIntStateOf(0) // 0=Auto, 1=Vulkan, 2=GLES3
    val fsrModeState = mutableIntStateOf(0) // 0=Off, 1=FSR1, 2=FSR3
    val fsrQualityState = mutableIntStateOf(1) // 0..3
    val rcasSharpnessState = mutableStateOf(0.35f)
    val depth3dModeState = mutableIntStateOf(0)
    val depth3dStrengthState = mutableStateOf(0.5f)
    val retroArchShaderPathState = mutableStateOf("")

    // Per-system 3D skins & overlays (7 independent profiles)
    private val systemSkinStates = ConsoleSystem.entries.associateWith {
        mutableStateOf(defaultSkinKeyFor(it))
    }
    private val systemSkinDimmingStates = ConsoleSystem.entries.associateWith {
        mutableIntStateOf(100)
    }
    private val systemOverlayStates = ConsoleSystem.entries.associateWith {
        mutableStateOf(defaultOverlayFor(it))
    }

    // OS Disk images for Windows 3x & Windows 9x
    val win3xDiskPathState = mutableStateOf("")
    val win9xDiskPathState = mutableStateOf("")
    val customSystemBiosDirState = mutableStateOf("")

    // Library & SGW
    val romFoldersState = mutableStateOf<List<String>>(emptyList())
    val installedVulkanDriversState = mutableStateOf<List<InstalledVulkanDriver>>(emptyList())
    val activeVulkanDriverIdState = mutableStateOf("")
    val romViewModeState = mutableStateOf(RomViewMode.GRID)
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
    }

    fun defaultOverlayFor(system: ConsoleSystem): SystemOverlayProfile = when (system) {
        ConsoleSystem.MS_DOS -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.PC_GAMEPAD.key,
            buttonStyle = "dos_crt",
            shaderOverlay = NativeCore.FILTER_CRT_SCANLINES,
            defaultSkinKey = defaultSkinKeyFor(system),
        )
        ConsoleSystem.MSX, ConsoleSystem.MSX2, ConsoleSystem.MSX2_PLUS, ConsoleSystem.MSX_TURBO_R -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.MSX_COMPUTER.key,
            buttonStyle = "msx_neon",
            shaderOverlay = NativeCore.FILTER_CRT_SCANLINES,
            defaultSkinKey = defaultSkinKeyFor(system),
        )
        ConsoleSystem.WINDOWS_3X, ConsoleSystem.WINDOWS_9X -> SystemOverlayProfile(
            layoutPreset = OverlayLayoutPreset.WINDOWS_MOUSE.key,
            buttonStyle = "win_glass",
            shaderOverlay = NativeCore.FILTER_SHARP_BILINEAR,
            defaultSkinKey = defaultSkinKeyFor(system),
            directTouchMouse = true,
        )
    }

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        val appCtx = context.applicationContext
        prefs = PreferenceManager.getDefaultSharedPreferences(appCtx)
        detectDeviceCapabilities(appCtx)

        stormCompilerEnabledState.value = prefs.getBoolean("enable_storm_compiler", true)
        stormCompilerModeState.intValue = prefs.getInt("storm_compiler_mode", if (isLowEndDevice) NativeCore.COMPILER_BALANCED else NativeCore.COMPILER_TURBO)
        showCompilerTelemetryState.value = prefs.getBoolean("show_compiler_telemetry", false)
        showFpsCounterState.value = prefs.getBoolean("show_fps_counter", true)

        rendererBackendState.intValue = prefs.getInt("renderer_backend", 0)
        fsrModeState.intValue = prefs.getInt("fsr_mode", 0)
        fsrQualityState.intValue = prefs.getInt("fsr_quality", 1)
        rcasSharpnessState.value = prefs.getFloat("rcas_sharpness", 0.35f)
        depth3dModeState.intValue = prefs.getInt("depth_3d_mode", 0)
        depth3dStrengthState.value = prefs.getFloat("depth_3d_strength", 0.5f)
        retroArchShaderPathState.value = prefs.getString("retroarch_shader_path", "") ?: ""

        win3xDiskPathState.value = prefs.getString("win3x_disk_path", "") ?: ""
        win9xDiskPathState.value = prefs.getString("win9x_disk_path", "") ?: ""
        customSystemBiosDirState.value = prefs.getString("custom_system_bios_dir", "") ?: ""

        for (sys in ConsoleSystem.entries) {
            systemSkinStates[sys]?.value = prefs.getString("skin_${sys.name}", defaultSkinKeyFor(sys)) ?: defaultSkinKeyFor(sys)
            systemSkinDimmingStates[sys]?.intValue = prefs.getInt("skin_dim_${sys.name}", 100)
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

    fun setStormCompilerEnabled(enabled: Boolean) {
        stormCompilerEnabledState.value = enabled
        val effective = if (!enabled) NativeCore.COMPILER_OFF else stormCompilerModeState.intValue.coerceAtLeast(NativeCore.COMPILER_BALANCED)
        prefs.edit().putBoolean("enable_storm_compiler", enabled).putInt("storm_compiler_mode", effective).apply()
    }

    fun setStormCompilerMode(mode: Int) {
        val m = mode.coerceIn(0, 3)
        stormCompilerModeState.intValue = m
        stormCompilerEnabledState.value = m > 0
        prefs.edit().putInt("storm_compiler_mode", m).putBoolean("enable_storm_compiler", m > 0).apply()
    }

    fun getEffectiveCompilerMode(): Int =
        if (!stormCompilerEnabledState.value) NativeCore.COMPILER_OFF else stormCompilerModeState.intValue

    fun setRendererBackend(backend: Int) {
        rendererBackendState.intValue = backend.coerceIn(0, 2)
        prefs.edit().putInt("renderer_backend", rendererBackendState.intValue).apply()
    }

    fun setRomFolders(folders: List<String>) {
        val distinct = folders.distinct()
        romFoldersState.value = distinct
        saveStringList("rom_folders", distinct)
    }

    fun getCachedRoms(): List<RomEntry> = runCatching {
        val raw = prefs.getString("cached_roms_json", null) ?: return emptyList()
        json.decodeFromString<List<RomEntry>>(raw)
    }.getOrDefault(emptyList())

    fun saveCachedRoms(roms: List<RomEntry>) {
        prefs.edit().putString("cached_roms_json", json.encodeToString(roms)).apply()
    }

    fun getSgwInstalledMeta(): Map<String, SgwInstalledMeta> = runCatching {
        val raw = prefs.getString("sgw_installed_meta_json", null) ?: return emptyMap()
        json.decodeFromString<Map<String, SgwInstalledMeta>>(raw)
    }.getOrDefault(emptyMap())

    fun saveSgwInstalledMeta(map: Map<String, SgwInstalledMeta>) {
        prefs.edit().putString("sgw_installed_meta_json", json.encodeToString(map)).apply()
    }

    fun getInstalledVulkanDrivers(): List<InstalledVulkanDriver> = installedVulkanDriversState.value
    fun saveInstalledVulkanDrivers(list: List<InstalledVulkanDriver>) {
        installedVulkanDriversState.value = list
        prefs.edit().putString("installed_vulkan_drivers_json", json.encodeToString(list)).apply()
    }
    private fun loadInstalledVulkanDrivers(): List<InstalledVulkanDriver> = runCatching {
        val raw = prefs.getString("installed_vulkan_drivers_json", null) ?: return emptyList()
        json.decodeFromString<List<InstalledVulkanDriver>>(raw)
    }.getOrDefault(emptyList())

    fun getActiveVulkanDriverId(): String = activeVulkanDriverIdState.value
    fun setActiveVulkanDriverId(id: String) {
        activeVulkanDriverIdState.value = id
        prefs.edit().putString("active_vulkan_driver_id", id).apply()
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

    fun getAppLanguageTag(): String = prefs.getString("app_language", "") ?: ""
    fun setAppLanguageTag(tag: String) {
        prefs.edit().putString("app_language", tag).apply()
        val list = if (tag.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        AppCompatDelegate.setApplicationLocales(list)
    }

    fun getUiThemeKey(): String = prefs.getString("ui_theme_key", "midnight") ?: "midnight"
    fun setUiThemeKey(key: String) { prefs.edit().putString("ui_theme_key", key).apply() }

    private fun loadStringList(key: String): List<String> = runCatching {
        val raw = prefs.getString(key, null) ?: return emptyList()
        json.decodeFromString<List<String>>(raw)
    }.getOrDefault(emptyList())

    private fun saveStringList(key: String, list: List<String>) {
        prefs.edit().putString(key, json.encodeToString(list)).apply()
    }
}
