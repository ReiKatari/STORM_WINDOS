package com.stormwindos.emulator.model

import kotlinx.serialization.Serializable
import ru.stormgames.windos.NativeCore

enum class ConsoleSystem(
    val platformId: Int,
    val label: String,
    val fullName: String,
    val sgwPlatformId: Int,
    val accentHex: Long,
) {
    MS_DOS(NativeCore.PLATFORM_MS_DOS, "Microsoft MS-DOS", "Microsoft MS-DOS", 136, 0xFF06B6D4),
    MSX(NativeCore.PLATFORM_MSX, "Microsoft MSX", "Microsoft MSX", 712, 0xFF6366F1),
    MSX2(NativeCore.PLATFORM_MSX2, "Microsoft MSX2", "Microsoft MSX2", 713, 0xFF8B5CF6),
    MSX2_PLUS(NativeCore.PLATFORM_MSX2_PLUS, "Microsoft MSX2+", "Microsoft MSX2+", 714, 0xFFD946EF),
    MSX_TURBO_R(NativeCore.PLATFORM_MSX_TURBO_R, "Microsoft MSX Turbo R", "Microsoft MSX Turbo R", 715, 0xFFF59E0B),
    WINDOWS_3X(NativeCore.PLATFORM_WINDOWS_3X, "Microsoft Windows 3x", "Microsoft Windows 3x", 137, 0xFF14B8A6),
    WINDOWS_9X(NativeCore.PLATFORM_WINDOWS_9X, "Microsoft Windows 9x", "Microsoft Windows 9x", 138, 0xFF3B82F6),
    IBM_PCJR(NativeCore.PLATFORM_IBM_PCJR, "IBM PCjr", "IBM PCjr", 110, 0xFF0284C7),
    TANDY_VIS(NativeCore.PLATFORM_TANDY_VIS, "Tandy Memorex VIS", "Tandy Memorex VIS", 596, 0xFFEC4899),
    SPECTRAVIDEO_SV318(NativeCore.PLATFORM_SPECTRAVIDEO_SV318, "SpectraVideo SV-318/328", "SpectraVideo SV-318/328", 279, 0xFF7C3AED);

    val isMsx: Boolean
        get() = this == MSX ||
            this == MSX2 ||
            this == MSX2_PLUS ||
            this == MSX_TURBO_R ||
            this == SPECTRAVIDEO_SV318

    val isWindows: Boolean
        get() = this == WINDOWS_3X || this == WINDOWS_9X

    val isPc86Default: Boolean
        get() = false

    val linkedGroup: String
        get() = name.lowercase()

    fun matchesFilter(other: ConsoleSystem): Boolean =
        this == other || linkedGroup == other.linkedGroup

    companion object {
        fun fromPlatform(platform: Int): ConsoleSystem =
            entries.firstOrNull { it.platformId == platform } ?: MS_DOS

        fun fromSgwId(sgwId: Int): ConsoleSystem? = when (sgwId) {
            280 -> SPECTRAVIDEO_SV318
            else -> entries.firstOrNull { it.sgwPlatformId == sgwId }
        }
    }
}

enum class RomFilter {
    ALL,
    FAVORITES,
    RECENTLY_PLAYED,
    UNPLAYED,
    HAS_SAVES,
    EXO_COLLECTIONS,
    MS_DOS,
    MSX,
    MSX2,
    MSX2_PLUS,
    MSX_TURBO_R,
    WINDOWS_3X,
    WINDOWS_9X,
    IBM_PCJR,
    TANDY_VIS,
    SPECTRAVIDEO_SV318,
    RUS_TRANSLATIONS,
    WITH_RETRO_ACHIEVEMENTS;

    fun targetConsoleSystem(): ConsoleSystem? = when (this) {
        MS_DOS -> ConsoleSystem.MS_DOS
        MSX -> ConsoleSystem.MSX
        MSX2 -> ConsoleSystem.MSX2
        MSX2_PLUS -> ConsoleSystem.MSX2_PLUS
        MSX_TURBO_R -> ConsoleSystem.MSX_TURBO_R
        WINDOWS_3X -> ConsoleSystem.WINDOWS_3X
        WINDOWS_9X -> ConsoleSystem.WINDOWS_9X
        IBM_PCJR -> ConsoleSystem.IBM_PCJR
        TANDY_VIS -> ConsoleSystem.TANDY_VIS
        SPECTRAVIDEO_SV318 -> ConsoleSystem.SPECTRAVIDEO_SV318
        else -> null
    }

    fun matchesSystem(system: ConsoleSystem): Boolean =
        targetConsoleSystem()?.matchesFilter(system) ?: true
}

enum class RomSortMode {
    TITLE,
    RECENT,
    PLATFORM,
    PLAY_TIME,
}

enum class RomViewMode {
    GRID,
    LIST,
}

enum class OverlayLayoutPreset(val key: String) {
    PC_GAMEPAD("pc_gamepad"),
    MSX_COMPUTER("msx_computer"),
    WINDOWS_MOUSE("windows_mouse"),
    TANDY_VIS_REMOTE("tandy_vis_remote"),
    FORTE_VFX1_PUCK("forte_vfx1_puck"),
    ZEMMIX_CONSOLE("zemmix_console"),
    SVI_JOYSTICK("svi_joystick"),
    SOVIET_CYRILLIC("soviet_cyrillic"),
    WORKSTATION_NT("workstation_nt"),
    COMPACT_MINIMAL("compact_minimal"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): OverlayLayoutPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PC_GAMEPAD
    }
}

@Serializable
enum class RightStickMode {
    MOUSE_LOOK,
    ARROWS,
    NUMPAD,
    WASD,
    CUSTOM_KEYS,
}

@Serializable
data class CustomControlPos(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1.0f,
    val alpha: Float = 1.0f,
)

@Serializable
data class OrientationControlsLayout(
    val dpadPos: CustomControlPos,
    val abxyPos: CustomControlPos,
    val selectPos: CustomControlPos,
    val startPos: CustomControlPos,
    val kbdTogglePos: CustomControlPos,
    val mouseTogglePos: CustomControlPos,
    val escKeyPos: CustomControlPos,
    val enterKeyPos: CustomControlPos,
    val menuBtnPos: CustomControlPos,
    val quickSaveBtnPos: CustomControlPos,
    val quickLoadBtnPos: CustomControlPos,
    val rightStickPos: CustomControlPos = CustomControlPos(0.50f, 0.75f, 1.0f),
    val fastForwardBtnPos: CustomControlPos = CustomControlPos(0.28f, 0.055f, 1.0f),
    val screenshotBtnPos: CustomControlPos = CustomControlPos(0.61f, 0.055f, 1.0f),
    val diskBtnPos: CustomControlPos = CustomControlPos(0.39f, 0.055f, 1.0f),
) {
    companion object {
        fun defaultPortrait(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.19f, 0.74f, 1.0f),
            abxyPos = CustomControlPos(0.80f, 0.74f, 1.0f),
            selectPos = CustomControlPos(0.31f, 0.89f, 1.0f),
            startPos = CustomControlPos(0.69f, 0.89f, 1.0f),
            kbdTogglePos = CustomControlPos(0.15f, 0.56f, 1.0f),
            mouseTogglePos = CustomControlPos(0.85f, 0.56f, 1.0f),
            escKeyPos = CustomControlPos(0.38f, 0.56f, 1.0f),
            enterKeyPos = CustomControlPos(0.62f, 0.56f, 1.0f),
            menuBtnPos = CustomControlPos(0.14f, 0.055f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.72f, 0.055f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.86f, 0.055f, 1.0f),
            rightStickPos = CustomControlPos(0.50f, 0.62f, 0.74f),
            fastForwardBtnPos = CustomControlPos(0.28f, 0.055f, 1.0f),
            screenshotBtnPos = CustomControlPos(0.58f, 0.055f, 1.0f),
            diskBtnPos = CustomControlPos(0.43f, 0.055f, 1.0f),
        )

        fun defaultLandscape(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.068f, 0.620f, 0.88f),
            abxyPos = CustomControlPos(0.930f, 0.580f, 0.88f),
            selectPos = CustomControlPos(0.068f, 0.880f, 1.0f),
            startPos = CustomControlPos(0.930f, 0.880f, 1.0f),
            kbdTogglePos = CustomControlPos(0.068f, 0.30f, 1.0f),
            mouseTogglePos = CustomControlPos(0.930f, 0.30f, 1.0f),
            escKeyPos = CustomControlPos(0.24f, 0.89f, 1.0f),
            enterKeyPos = CustomControlPos(0.76f, 0.89f, 1.0f),
            menuBtnPos = CustomControlPos(0.055f, 0.11f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.855f, 0.11f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.942f, 0.11f, 1.0f),
            rightStickPos = CustomControlPos(0.68f, 0.70f, 0.88f),
            fastForwardBtnPos = CustomControlPos(0.145f, 0.11f, 1.0f),
            screenshotBtnPos = CustomControlPos(0.768f, 0.11f, 1.0f),
            diskBtnPos = CustomControlPos(0.235f, 0.11f, 1.0f),
        )
    }
}

@Serializable
data class ScreenRectConfig(
    val useCustom: Boolean = false,
    val screenPreset: Int = 0,
    val hideSkinInFullscreen: Boolean = true,
    val screenHidden: Boolean = false,
    val centerX: Float = 0.50f,
    val centerY: Float = 0.28f,
    val widthFraction: Float = 0.94f,
    val heightFraction: Float = 0.43f,
    val aspectMode: Int = 0,
    val rotationDeg: Int = 0,
)

@Serializable
data class SystemOverlayProfile(
    val layoutVersion: Int = 2,
    val layoutPreset: String = OverlayLayoutPreset.PC_GAMEPAD.key,
    val buttonStyle: String = "storm_neon",
    val customAccentColorHex: String = "",
    val stickStyle: String = "classic",
    val hotkeyStyle: String = "circle",
    val buttonIconOverrides: Map<String, String> = emptyMap(),
    val uiThemeKey: String = "",
    val shaderOverlay: Int = NativeCore.FILTER_NEAREST,
    val retroArchShaderPath: String = "",
    val showVirtualControls: Boolean = true,
    val showQuickKeysBar: Boolean = true,
    val useAnalogLeftStick: Boolean = true,
    val leftControlMode: Int = 0, // 0 = D-Pad, 1 = Virtual Stick, 2 = Floating Stick
    val leftHanded: Boolean = false,
    val dockCollapsed: Boolean = true,
    val showMenuBtn: Boolean = true,
    val showRewindBtn: Boolean = true,
    val showFastForwardBtn: Boolean = true,
    val showQuickSaveBtn: Boolean = true,
    val showQuickLoadBtn: Boolean = true,
    val showScreenshotBtn: Boolean = false,
    val showRightStick: Boolean = false,
    val rightStickMode: RightStickMode = RightStickMode.MOUSE_LOOK,
    val rightStickCustomKeys: List<Int> = listOf(
        NativeCore.RETROK_UP,
        NativeCore.RETROK_DOWN,
        NativeCore.RETROK_LEFT,
        NativeCore.RETROK_RIGHT,
    ),
    val hiddenControls: Set<String> = emptySet(),
    val overlayAlpha: Float = 0.85f,
    val overlayScale: Float = 1.0f,
    val portraitLayout: OrientationControlsLayout = OrientationControlsLayout.defaultPortrait(),
    val landscapeLayout: OrientationControlsLayout = OrientationControlsLayout.defaultLandscape(),
    val portraitScreen: ScreenRectConfig = ScreenRectConfig(),
    val landscapeScreen: ScreenRectConfig = ScreenRectConfig(centerY = 0.50f, widthFraction = 0.72f, heightFraction = 1.0f),
    val defaultSkinKey: String = "",
    val bezelId: String = "",
    val bezelOpacity: Float = 1.0f,
    val bezelAutoFitScreen: Boolean = true,
    val bezelPortraitAutoAdapt: Boolean = true,
    val mouseSensitivity: Float = 1.35f,
    val directTouchMouse: Boolean = false,
    val mouseAbsoluteMode: Boolean = true,
)

@Serializable
data class RomEntry(
    val id: String,
    val title: String,
    val fileName: String,
    val path: String,
    val system: ConsoleSystem,
    val fileSizeBytes: Long = 0L,
    val modTag: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedMs: Long = 0L,
    val playTimeSeconds: Long = 0L,
    val hasSaveState: Boolean = false,
    val coverPath: String? = null,
    val md5: String = "",
    val crc32: Long = 0L,
    val gameCode: String = "",
    val region: String = "",
    val softPatchUri: String = "",
    val isExoCollection: Boolean = false,
    val isCloudSgw: Boolean = false,
    val sgwId: Int = 0,
    val sgwDownloadUrl: String = "",
    val sgwCoverUrl: String = "",
    val sgwTranslatorTeam: String = "",
) {
    val isExo: Boolean get() = isExoCollection
    val uriString: String get() = path
    val displayTitle: String get() = title
    val internalTitle: String get() = title
    val platform: Int get() = system.platformId
    val romSize: Long get() = fileSizeBytes
    val cleanTitleBeforeYear: String
        get() = title.replace(Regex("""\s*[\(\[].*?[\)\]]"""), "").trim().ifBlank { title }
}

/**
 * Encodes a controller analog axis + polarity into a single Int stored alongside Android KeyEvent keycodes.
 * Bit 30 marks axis bindings; bit 29 marks negative direction (-1.0..0.0).
 */
object GamepadAxisBinding {
    const val AXIS_FLAG = 0x40000000
    const val NEGATIVE_FLAG = 0x20000000
    private const val AXIS_MASK = 0xFF

    fun encode(axis: Int, negative: Boolean): Int =
        AXIS_FLAG or (if (negative) NEGATIVE_FLAG else 0) or (axis and AXIS_MASK)

    fun isAxis(code: Int): Boolean = code != 0 && (code and AXIS_FLAG) != 0
    fun axisOf(code: Int): Int = code and AXIS_MASK
    fun isNegative(code: Int): Boolean = (code and NEGATIVE_FLAG) != 0

    fun label(code: Int): String {
        if (!isAxis(code)) return android.view.KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
        val axis = axisOf(code)
        val sign = if (isNegative(code)) "-" else "+"
        return when (axis) {
            android.view.MotionEvent.AXIS_Z -> if (isNegative(code)) "R-Stick Left" else "R-Stick Right"
            android.view.MotionEvent.AXIS_RZ -> if (isNegative(code)) "R-Stick Up" else "R-Stick Down"
            android.view.MotionEvent.AXIS_RX -> if (isNegative(code)) "R-Stick X-" else "R-Stick X+"
            android.view.MotionEvent.AXIS_RY -> if (isNegative(code)) "R-Stick Y-" else "R-Stick Y+"
            android.view.MotionEvent.AXIS_X -> if (isNegative(code)) "L-Stick Left" else "L-Stick Right"
            android.view.MotionEvent.AXIS_Y -> if (isNegative(code)) "L-Stick Up" else "L-Stick Down"
            android.view.MotionEvent.AXIS_HAT_X -> if (isNegative(code)) "Hat Left" else "Hat Right"
            android.view.MotionEvent.AXIS_HAT_Y -> if (isNegative(code)) "Hat Up" else "Hat Down"
            android.view.MotionEvent.AXIS_LTRIGGER, android.view.MotionEvent.AXIS_BRAKE -> "L2 Trigger"
            android.view.MotionEvent.AXIS_RTRIGGER, android.view.MotionEvent.AXIS_GAS -> "R2 Trigger"
            else -> "Axis $axis $sign"
        }
    }
}
