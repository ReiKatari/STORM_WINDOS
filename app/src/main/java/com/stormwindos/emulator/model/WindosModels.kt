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
    IBM_PC(NativeCore.PLATFORM_IBM_PC, "IBM PC", "IBM PC", 109, 0xFF0EA5E9),
    IBM_PCJR(NativeCore.PLATFORM_IBM_PCJR, "IBM PCjr", "IBM PCjr", 110, 0xFF0284C7),
    TANDY_VIS(NativeCore.PLATFORM_TANDY_VIS, "Tandy Memorex VIS", "Tandy Memorex VIS", 596, 0xFFEC4899),
    FORTE_VFX1(NativeCore.PLATFORM_FORTE_VFX1, "Forte VFX1", "Forte VFX1", 808, 0xFF22D3EE),
    ISKRA_1030(NativeCore.PLATFORM_ISKRA_1030, "Искра-1030", "Искра-1030", 760, 0xFFEF4444),
    POISK(NativeCore.PLATFORM_POISK, "Поиск", "Поиск", 757, 0xFFF97316),
    ELEKTRONIKA_MS1502(NativeCore.PLATFORM_ELEKTRONIKA_MS1502, "Электроника МС 1502", "Электроника МС 1502", 759, 0xFFEAB308),
    WINDOWS_NT(NativeCore.PLATFORM_WINDOWS_NT, "Microsoft Windows NT", "Microsoft Windows NT", 694, 0xFF2563EB),
    WINDOWS_2000(NativeCore.PLATFORM_WINDOWS_2000, "Microsoft Windows 2000", "Microsoft Windows 2000", 695, 0xFF1D4ED8),
    WINDOWS_XP(NativeCore.PLATFORM_WINDOWS_XP, "Microsoft Windows XP", "Microsoft Windows XP", 696, 0xFF10B981),
    IBM_OS2(NativeCore.PLATFORM_IBM_OS2, "IBM OS-2", "IBM OS-2", 705, 0xFF0D9488),
    DAEWOO_ZEMMIX(NativeCore.PLATFORM_DAEWOO_ZEMMIX, "Daewoo Zemmix", "Daewoo Zemmix", 81, 0xFFA855F7),
    SPECTRAVIDEO_SV318(NativeCore.PLATFORM_SPECTRAVIDEO_SV318, "SpectraVideo SV-318", "SpectraVideo SV-318", 279, 0xFF7C3AED),
    SPECTRAVIDEO_SV328(NativeCore.PLATFORM_SPECTRAVIDEO_SV328, "SpectraVideo SV-328", "SpectraVideo SV-328", 280, 0xFF6D28D9);

    val isMsx: Boolean
        get() = this == MSX ||
            this == MSX2 ||
            this == MSX2_PLUS ||
            this == MSX_TURBO_R ||
            this == DAEWOO_ZEMMIX ||
            this == SPECTRAVIDEO_SV318 ||
            this == SPECTRAVIDEO_SV328

    val isWindows: Boolean
        get() = this == WINDOWS_3X ||
            this == WINDOWS_9X ||
            this == WINDOWS_NT ||
            this == WINDOWS_2000 ||
            this == WINDOWS_XP

    val isSovietPc: Boolean
        get() = this == ISKRA_1030 || this == POISK || this == ELEKTRONIKA_MS1502

    val isPc86Default: Boolean
        get() = this == WINDOWS_NT ||
            this == WINDOWS_2000 ||
            this == WINDOWS_XP ||
            this == IBM_OS2

    companion object {
        fun fromPlatform(platform: Int): ConsoleSystem =
            entries.firstOrNull { it.platformId == platform } ?: MS_DOS

        fun fromSgwId(sgwId: Int): ConsoleSystem? = entries.firstOrNull { it.sgwPlatformId == sgwId }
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
    IBM_PC,
    IBM_PCJR,
    TANDY_VIS,
    FORTE_VFX1,
    ISKRA_1030,
    POISK,
    ELEKTRONIKA_MS1502,
    WINDOWS_NT,
    WINDOWS_2000,
    WINDOWS_XP,
    IBM_OS2,
    DAEWOO_ZEMMIX,
    SPECTRAVIDEO_SV318,
    SPECTRAVIDEO_SV328,
    RUS_TRANSLATIONS,
    WITH_RETRO_ACHIEVEMENTS,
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
) {
    companion object {
        fun defaultPortrait(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.19f, 0.75f, 1.0f),
            abxyPos = CustomControlPos(0.80f, 0.75f, 1.0f),
            selectPos = CustomControlPos(0.31f, 0.90f, 1.0f),
            startPos = CustomControlPos(0.69f, 0.90f, 1.0f),
            kbdTogglePos = CustomControlPos(0.15f, 0.55f, 1.0f),
            mouseTogglePos = CustomControlPos(0.85f, 0.55f, 1.0f),
            escKeyPos = CustomControlPos(0.38f, 0.55f, 1.0f),
            enterKeyPos = CustomControlPos(0.62f, 0.55f, 1.0f),
            menuBtnPos = CustomControlPos(0.50f, 0.055f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.72f, 0.055f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.88f, 0.055f, 1.0f),
            rightStickPos = CustomControlPos(0.50f, 0.75f, 1.0f),
        )

        fun defaultLandscape(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.12f, 0.62f, 1.0f),
            abxyPos = CustomControlPos(0.88f, 0.60f, 1.0f),
            selectPos = CustomControlPos(0.10f, 0.89f, 1.0f),
            startPos = CustomControlPos(0.90f, 0.89f, 1.0f),
            kbdTogglePos = CustomControlPos(0.09f, 0.30f, 1.0f),
            mouseTogglePos = CustomControlPos(0.91f, 0.30f, 1.0f),
            escKeyPos = CustomControlPos(0.24f, 0.89f, 1.0f),
            enterKeyPos = CustomControlPos(0.76f, 0.89f, 1.0f),
            menuBtnPos = CustomControlPos(0.055f, 0.11f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.855f, 0.11f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.942f, 0.11f, 1.0f),
            rightStickPos = CustomControlPos(0.73f, 0.68f, 1.0f),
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
    val uiThemeKey: String = "",
    val shaderOverlay: Int = NativeCore.FILTER_CRT_SCANLINES,
    val retroArchShaderPath: String = "",
    val showVirtualControls: Boolean = true,
    val showQuickKeysBar: Boolean = true,
    val useAnalogLeftStick: Boolean = true,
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
    val landscapeScreen: ScreenRectConfig = ScreenRectConfig(centerY = 0.50f, widthFraction = 0.72f, heightFraction = 0.88f),
    val defaultSkinKey: String = "",
    val bezelId: String = "",
    val bezelOpacity: Float = 1.0f,
    val bezelAutoFitScreen: Boolean = true,
    val bezelPortraitAutoAdapt: Boolean = true,
    val mouseSensitivity: Float = 1.35f,
    val directTouchMouse: Boolean = false,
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
