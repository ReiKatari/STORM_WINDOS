package ru.stormgames.windos

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RomInfo(
    val platform: Int = NativeCore.PLATFORM_NONE,
    val backend: Int = NativeCore.CORE_AUTO,
    val title: String = "",
    val crc32: Long = 0L,
    val romSize: Long = 0L,
    val core: String = "",
    val machine: String = "",
)

@Serializable
data class CompilerStats(
    val mode: Int = NativeCore.COMPILER_TURBO,
    val x86Blocks: Long = 0L,
    val x86Hits: Long = 0L,
    val x86Misses: Long = 0L,
    val x86CacheUsedKb: Int = 0,
    val x86CacheCapKb: Int = 0,
    val msxBlocks: Long = 0L,
    val msxHits: Long = 0L,
    val speedMhz: Float = 0f,
    val backend: String = "",
)

object NativeCore {
    init {
        System.loadLibrary("storm_windos_core")
    }

    private val json = Json { ignoreUnknownKeys = true }

    // Gamepad bitmask (matches storm_windos_core.h)
    const val KEY_B = 1 shl 0
    const val KEY_Y = 1 shl 1
    const val KEY_SELECT = 1 shl 2
    const val KEY_START = 1 shl 3
    const val KEY_UP = 1 shl 4
    const val KEY_DOWN = 1 shl 5
    const val KEY_LEFT = 1 shl 6
    const val KEY_RIGHT = 1 shl 7
    const val KEY_A = 1 shl 8
    const val KEY_X = 1 shl 9
    const val KEY_L = 1 shl 10
    const val KEY_R = 1 shl 11
    const val KEY_L2 = 1 shl 12
    const val KEY_R2 = 1 shl 13
    const val KEY_L3 = 1 shl 14
    const val KEY_R3 = 1 shl 15

    // Mouse buttons
    const val MOUSE_LEFT = 1 shl 0
    const val MOUSE_RIGHT = 1 shl 1
    const val MOUSE_MIDDLE = 1 shl 2

    // Platform IDs (matches storm_windos_core.h)
    const val PLATFORM_NONE = 0
    const val PLATFORM_MS_DOS = 1
    const val PLATFORM_MSX = 2
    const val PLATFORM_MSX2 = 3
    const val PLATFORM_MSX2_PLUS = 4
    const val PLATFORM_MSX_TURBO_R = 5
    const val PLATFORM_WINDOWS_3X = 6
    const val PLATFORM_WINDOWS_9X = 7
    const val PLATFORM_IBM_PCJR = 9
    const val PLATFORM_TANDY_VIS = 10
    const val PLATFORM_SPECTRAVIDEO_SV318 = 20

    // STORM CORE runtime modes (internal engine routing)
    const val CORE_AUTO = 0
    const val CORE_DOSBOX_PURE = 1 // STORM CORE: Accelerated x86 Mode
    const val CORE_BLUEMSX = 2     // STORM CORE: MSX Family Mode
    const val CORE_PC86 = 3        // STORM CORE: Hardware PC Mode

    // STORM COMPILER modes & unified 5-profile selector
    const val COMPILER_OFF = 0
    const val COMPILER_COMPATIBILITY = 0
    const val COMPILER_BALANCED = 1
    const val COMPILER_TURBO = 2
    const val COMPILER_PERFORMANCE = 2
    const val COMPILER_MAX = 3
    const val COMPILER_ULTRA = 3
    const val COMPILER_AUTO = 4

    const val COMPILER_PROFILE_AUTO = "auto"
    const val COMPILER_PROFILE_COMPATIBILITY = "compatibility"
    const val COMPILER_PROFILE_BALANCED = "balanced"
    const val COMPILER_PROFILE_PERFORMANCE = "performance"
    const val COMPILER_PROFILE_ULTRA = "ultra"

    fun normalizeCompilerProfile(profile: String?): String = when (profile?.trim()?.lowercase()) {
        COMPILER_PROFILE_COMPATIBILITY, "compat", "off", "0" -> COMPILER_PROFILE_COMPATIBILITY
        COMPILER_PROFILE_BALANCED, "1" -> COMPILER_PROFILE_BALANCED
        COMPILER_PROFILE_PERFORMANCE, "turbo", "2" -> COMPILER_PROFILE_PERFORMANCE
        COMPILER_PROFILE_ULTRA, "max", "maximum", "3" -> COMPILER_PROFILE_ULTRA
        else -> COMPILER_PROFILE_AUTO
    }

    fun profileToNativeMode(profile: String?): Int = when (normalizeCompilerProfile(profile)) {
        COMPILER_PROFILE_COMPATIBILITY -> COMPILER_COMPATIBILITY
        COMPILER_PROFILE_BALANCED -> COMPILER_BALANCED
        COMPILER_PROFILE_PERFORMANCE -> COMPILER_PERFORMANCE
        COMPILER_PROFILE_ULTRA -> COMPILER_ULTRA
        else -> COMPILER_AUTO
    }

    fun nativeModeToProfile(mode: Int): String = when (mode) {
        COMPILER_COMPATIBILITY -> COMPILER_PROFILE_COMPATIBILITY
        COMPILER_BALANCED -> COMPILER_PROFILE_BALANCED
        COMPILER_PERFORMANCE -> COMPILER_PROFILE_PERFORMANCE
        COMPILER_ULTRA -> COMPILER_PROFILE_ULTRA
        else -> COMPILER_PROFILE_AUTO
    }

    // Pixel formats
    const val PIXEL_FORMAT_RGBA8888 = 0
    const val PIXEL_FORMAT_BGRA8888 = 1

    // Video filters / GLES3 display modes
    const val FILTER_NEAREST = 0
    const val FILTER_BILINEAR = 1
    const val FILTER_LCD_GRID = 2
    const val FILTER_RGB_SUBPIXEL = 3
    const val FILTER_XBRZ_LITE = 4
    const val FILTER_CRT_SCANLINES = 5
    const val FILTER_SHARP_BILINEAR = 6

    // Common libretro keyboard codes (retro_key)
    const val RETROK_BACKSPACE = 8
    const val RETROK_TAB = 9
    const val RETROK_RETURN = 13
    const val RETROK_ESCAPE = 27
    const val RETROK_SPACE = 32
    const val RETROK_UP = 273
    const val RETROK_DOWN = 274
    const val RETROK_RIGHT = 275
    const val RETROK_LEFT = 276
    const val RETROK_INSERT = 277
    const val RETROK_HOME = 278
    const val RETROK_END = 279
    const val RETROK_PAGEUP = 280
    const val RETROK_PAGEDOWN = 281
    const val RETROK_F1 = 282
    const val RETROK_F2 = 283
    const val RETROK_F3 = 284
    const val RETROK_F4 = 285
    const val RETROK_F5 = 286
    const val RETROK_F6 = 287
    const val RETROK_F7 = 288
    const val RETROK_F8 = 289
    const val RETROK_F9 = 290
    const val RETROK_F10 = 291
    const val RETROK_F11 = 292
    const val RETROK_F12 = 293
    const val RETROK_DELETE = 127
    const val RETROK_PAUSE = 19
    const val RETROK_LSHIFT = 304
    const val RETROK_RCTRL = 305
    const val RETROK_LCTRL = 306
    const val RETROK_RALT = 307
    const val RETROK_LALT = 308
    const val RETROK_LSUPER = 311
    const val RETROK_BREAK = 318

    @JvmStatic external fun nativeVersion(): String
    @JvmStatic external fun nativeCreate(): Long
    @JvmStatic external fun nativeDestroy(handle: Long)
    @JvmStatic external fun nativeSetDirectories(handle: Long, systemDir: String, saveDir: String)
    @JvmStatic external fun nativeSetOsDiskImage(handle: Long, path: String)
    @JvmStatic external fun nativeSetBackendOverride(handle: Long, backend: Int)
    @JvmStatic external fun nativeSetVrMode(handle: Long, vrMode: Int)
    @JvmStatic external fun nativeSetVrHeadTracking(handle: Long, yaw: Float, pitch: Float, roll: Float)
    @JvmStatic external fun nativeSendSpecialKey(handle: Long, code: Int)
    @JvmStatic external fun nativeGetDiskCount(handle: Long): Int
    @JvmStatic external fun nativeSwapDisk(handle: Long, index: Int): Boolean
    @JvmStatic external fun nativeSetCoreOption(handle: Long, key: String, value: String?)
    @JvmStatic external fun nativeSetCompilerMode(handle: Long, mode: Int)
    @JvmStatic external fun nativeGetCompilerStatsJson(handle: Long): String
    @JvmStatic external fun nativeDetectPlatform(path: String): Int
    @JvmStatic external fun nativeLoadGame(handle: Long, path: String, platformOverride: Int): Int
    @JvmStatic external fun nativeUnloadGame(handle: Long)
    @JvmStatic external fun nativeReset(handle: Long)
    @JvmStatic external fun nativeGetRomInfoJson(handle: Long): String
    @JvmStatic external fun nativeRunFrame(handle: Long)
    @JvmStatic external fun nativeGetVideoInfo(handle: Long, outWH: IntArray): Float
    @JvmStatic external fun nativeGetFrameSeq(handle: Long): Long
    @JvmStatic external fun nativeGetAudioSampleRate(handle: Long): Int
    @JvmStatic external fun nativeCopyFrame(handle: Long, dstPixels: IntArray, maxPixels: Int, pixelFormat: Int): Int
    @JvmStatic external fun nativeSetGamepadState(handle: Long, port: Int, buttonsMask: Int, lx: Short, ly: Short, rx: Short, ry: Short)
    @JvmStatic external fun nativeSendKeyEvent(handle: Long, retroKey: Int, pressed: Boolean, unicodeChar: Int, modifiers: Int)
    @JvmStatic external fun nativeSendMouseEvent(handle: Long, dx: Int, dy: Int, absX: Int, absY: Int, isAbsolute: Boolean, buttonsMask: Int, wheelDelta: Int)
    @JvmStatic external fun nativeSaveState(handle: Long): ByteArray?
    @JvmStatic external fun nativeLoadState(handle: Long, stateData: ByteArray): Boolean

    @JvmStatic external fun nativeAudioStart(sampleRate: Int): Boolean
    @JvmStatic external fun nativeAudioPause(paused: Boolean)
    @JvmStatic external fun nativeAudioStop()
    @JvmStatic external fun nativeAudioSetFastForward(mult: Float)
    @JvmStatic external fun nativeSetFastForward(handle: Long, mult: Float)
    @JvmStatic external fun nativeAudioSetRewindMute(muted: Boolean)
    @JvmStatic external fun nativeAudioClearRing()
    @JvmStatic external fun nativeAudioSetLatencyMs(latencyMs: Int)
    @JvmStatic external fun nativeAudioSetStereoPanorama(level: Int)

    @JvmStatic external fun nativeGlesSetCacheDir(cacheDir: String)
    @JvmStatic external fun nativeGlesInit(shaderSource: String): Boolean
    @JvmStatic external fun nativeGlesResize(width: Int, height: Int)
    @JvmStatic external fun nativeGlesRender(handle: Long, vpX: Int, vpY: Int, vpW: Int, vpH: Int, displayMode: Int)
    @JvmStatic external fun nativeGlesDestroy()
    @JvmStatic external fun nativeGetGlesVersion(): String

    @JvmStatic external fun nativeIsLibrashaderAvailable(): Boolean
    @JvmStatic external fun nativeGetLibrashaderStatus(): String
    @JvmStatic external fun nativeSetRetroArchShader(presetPath: String)
    @JvmStatic external fun nativeSetEmulationThreadTuning(adpfEnabled: Boolean, pinBigCores: Boolean)
    @JvmStatic external fun nativeRenderSlangPresetPreview(
        srcPixels: IntArray, srcW: Int, srcH: Int,
        presetPath: String,
        dstPixels: IntArray, dstW: Int, dstH: Int,
        colorCorrectionMode: Int,
    ): Boolean
    @JvmStatic external fun nativeReleaseSlangPreviewer()
    @JvmStatic external fun nativeSetPostProcess(fsrMode: Int, rcasSharpness: Float, fsrQuality: Int, frameGenEnabled: Boolean)
    @JvmStatic external fun nativeSetUpscale(handle: Long, scale: Int, mode: Int)
    @JvmStatic external fun nativeSetDepth3d(mode: Int, strength: Float)
    @JvmStatic external fun nativeSetDepth3dTilt(tiltX: Float, tiltY: Float)

    @JvmStatic external fun nativeIsVulkanSupported(): Boolean
    @JvmStatic external fun nativeGetVulkanInfo(): String
    @JvmStatic external fun nativeGetVulkanInfoWithDriver(customDriverPath: String, nativeLibDir: String, tmpDir: String): String
    @JvmStatic external fun nativeVkSetCacheDir(cacheDir: String)
    @JvmStatic external fun nativeVkInit(surface: android.view.Surface, customDriverPath: String, hookLibDir: String, tmpLibDir: String): Boolean
    @JvmStatic external fun nativeVkResize(width: Int, height: Int)
    @JvmStatic external fun nativeVkRender(handle: Long, vpX: Int, vpY: Int, vpW: Int, vpH: Int, displayMode: Int, rotationDeg: Int): Boolean
    @JvmStatic external fun nativeVkDestroy()

    fun getRomInfo(handle: Long): RomInfo = runCatching {
        json.decodeFromString<RomInfo>(nativeGetRomInfoJson(handle))
    }.getOrDefault(RomInfo())

    fun getCompilerStats(handle: Long): CompilerStats = runCatching {
        json.decodeFromString<CompilerStats>(nativeGetCompilerStatsJson(handle))
    }.getOrDefault(CompilerStats())

    // Step 1.3 Part B: Unified Netplay (Local / LAN / Internet / Local-over-Internet)
    const val NETPLAY_MODE_NONE = 0
    const val NETPLAY_MODE_LOCAL = 1
    const val NETPLAY_MODE_LAN_HOST = 2
    const val NETPLAY_MODE_LAN_CLIENT = 3
    const val NETPLAY_MODE_INTERNET_HOST = 4
    const val NETPLAY_MODE_INTERNET_CLIENT = 5
    const val NETPLAY_MODE_LOCAL_NET_HOST = 6
    const val NETPLAY_MODE_LOCAL_NET_CLIENT = 7

    @JvmStatic external fun nativeNetplayStartLocal(handle: Long, gameTitle: String): Int
    @JvmStatic external fun nativeNetplayStartLanHost(handle: Long, gameTitle: String, roomName: String, tcpPort: Int): Int
    @JvmStatic external fun nativeNetplayStartLanClient(handle: Long, hostIp: String, tcpPort: Int): Int
    @JvmStatic external fun nativeNetplayStartInternet(handle: Long, mode: Int, roomCode: String, playerSlot: Int, gameTitle: String): Int
    @JvmStatic external fun nativeNetplayDiscoverLan(timeoutMs: Int): Array<String>?
    @JvmStatic external fun nativeNetplayPushRelayPacket(handle: Long, frame: Int, channel: Int, playerSlot: Int, flags: Int, payload: ByteArray?): Int
    @JvmStatic external fun nativeNetplayGetStatus(handle: Long): String?
    @JvmStatic external fun nativeNetplayStop(handle: Long)

    data class NetplayStatusInfo(
        val mode: Int = NETPLAY_MODE_NONE,
        val active: Boolean = false,
        val connected: Boolean = false,
        val playerSlot: Int = 0,
        val playerCount: Int = 1,
        val pingMs: Int = 0,
        val txPackets: Long = 0L,
        val rxPackets: Long = 0L,
        val roomCode: String = "",
        val statusText: String = "",
    )

    data class NetplayLanRoomInfo(
        val hostIp: String,
        val port: Int,
        val roomName: String,
        val emulator: String,
        val gameTitle: String,
        val playerCount: Int,
    )

    fun parseNetplayStatus(raw: String?): NetplayStatusInfo {
        if (raw.isNullOrBlank()) return NetplayStatusInfo()
        val p = raw.split('|')
        if (p.size < 10) return NetplayStatusInfo(statusText = raw)
        return NetplayStatusInfo(
            mode = p[0].toIntOrNull() ?: NETPLAY_MODE_NONE,
            active = (p[1].toIntOrNull() ?: 0) != 0,
            connected = (p[2].toIntOrNull() ?: 0) != 0,
            playerSlot = p[3].toIntOrNull() ?: 0,
            playerCount = p[4].toIntOrNull() ?: 1,
            pingMs = p[5].toIntOrNull() ?: 0,
            txPackets = p[6].toLongOrNull() ?: 0L,
            rxPackets = p[7].toLongOrNull() ?: 0L,
            roomCode = p[8],
            statusText = p[9],
        )
    }

    fun parseNetplayLanRooms(arr: Array<String>?): List<NetplayLanRoomInfo> {
        if (arr == null || arr.isEmpty()) return emptyList()
        return arr.mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 6) return@mapNotNull null
            NetplayLanRoomInfo(
                hostIp = p[0],
                port = p[1].toIntOrNull() ?: 55435,
                roomName = p[2],
                emulator = p[3],
                gameTitle = p[4],
                playerCount = p[5].toIntOrNull() ?: 1,
            )
        }
    }
}
