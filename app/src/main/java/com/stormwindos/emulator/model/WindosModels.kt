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
    MS_DOS(NativeCore.PLATFORM_MS_DOS, "DOS", "Microsoft MS-DOS", 136, 0xFF06B6D4),
    MSX(NativeCore.PLATFORM_MSX, "MSX", "Microsoft MSX", 712, 0xFF6366F1),
    MSX2(NativeCore.PLATFORM_MSX2, "MSX2", "Microsoft MSX2", 713, 0xFF8B5CF6),
    MSX2_PLUS(NativeCore.PLATFORM_MSX2_PLUS, "MSX2+", "Microsoft MSX2+", 714, 0xFFD946EF),
    MSX_TURBO_R(NativeCore.PLATFORM_MSX_TURBO_R, "TURBO R", "Microsoft MSX Turbo R", 715, 0xFFF59E0B),
    WINDOWS_3X(NativeCore.PLATFORM_WINDOWS_3X, "WIN 3x", "Microsoft Windows 3x", 137, 0xFF14B8A6),
    WINDOWS_9X(NativeCore.PLATFORM_WINDOWS_9X, "WIN 9x", "Microsoft Windows 9x", 138, 0xFF3B82F6);

    val isMsx: Boolean
        get() = this == MSX || this == MSX2 || this == MSX2_PLUS || this == MSX_TURBO_R

    val isWindows: Boolean
        get() = this == WINDOWS_3X || this == WINDOWS_9X

    companion object {
        fun fromPlatform(platform: Int): ConsoleSystem = when (platform) {
            NativeCore.PLATFORM_MSX -> MSX
            NativeCore.PLATFORM_MSX2 -> MSX2
            NativeCore.PLATFORM_MSX2_PLUS -> MSX2_PLUS
            NativeCore.PLATFORM_MSX_TURBO_R -> MSX_TURBO_R
            NativeCore.PLATFORM_WINDOWS_3X -> WINDOWS_3X
            NativeCore.PLATFORM_WINDOWS_9X -> WINDOWS_9X
            else -> MS_DOS
        }

        fun fromSgwId(sgwId: Int): ConsoleSystem? = entries.firstOrNull { it.sgwPlatformId == sgwId }
    }
}

enum class RomFilter {
    ALL,
    FAVORITES,
    RECENTLY_PLAYED,
    UNPLAYED,
    HAS_SAVES,
    MS_DOS,
    MSX,
    MSX2,
    MSX2_PLUS,
    MSX_TURBO_R,
    WINDOWS_3X,
    WINDOWS_9X,
    RUS_TRANSLATIONS,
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
    COMPACT_MINIMAL("compact_minimal"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): OverlayLayoutPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PC_GAMEPAD
    }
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
) {
    companion object {
        fun defaultPortrait(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.18f, 0.74f, 1.0f),
            abxyPos = CustomControlPos(0.82f, 0.74f, 1.0f),
            selectPos = CustomControlPos(0.32f, 0.91f, 1.0f),
            startPos = CustomControlPos(0.68f, 0.91f, 1.0f),
            kbdTogglePos = CustomControlPos(0.22f, 0.57f, 1.0f),
            mouseTogglePos = CustomControlPos(0.78f, 0.57f, 1.0f),
            escKeyPos = CustomControlPos(0.42f, 0.57f, 1.0f),
            enterKeyPos = CustomControlPos(0.58f, 0.57f, 1.0f),
            menuBtnPos = CustomControlPos(0.50f, 0.055f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.72f, 0.055f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.88f, 0.055f, 1.0f),
        )

        fun defaultLandscape(): OrientationControlsLayout = OrientationControlsLayout(
            dpadPos = CustomControlPos(0.105f, 0.62f, 1.0f),
            abxyPos = CustomControlPos(0.895f, 0.62f, 1.0f),
            selectPos = CustomControlPos(0.105f, 0.90f, 1.0f),
            startPos = CustomControlPos(0.895f, 0.90f, 1.0f),
            kbdTogglePos = CustomControlPos(0.105f, 0.32f, 1.0f),
            mouseTogglePos = CustomControlPos(0.895f, 0.32f, 1.0f),
            escKeyPos = CustomControlPos(0.22f, 0.90f, 1.0f),
            enterKeyPos = CustomControlPos(0.78f, 0.90f, 1.0f),
            menuBtnPos = CustomControlPos(0.055f, 0.11f, 1.0f),
            quickSaveBtnPos = CustomControlPos(0.855f, 0.11f, 1.0f),
            quickLoadBtnPos = CustomControlPos(0.942f, 0.11f, 1.0f),
        )
    }
}

@Serializable
data class ScreenRectConfig(
    val useCustom: Boolean = false,
    val screenPreset: Int = 0,
    val hideSkinInFullscreen: Boolean = true,
    val centerX: Float = 0.50f,
    val centerY: Float = 0.31f,
    val widthFraction: Float = 0.92f,
    val heightFraction: Float = 0.45f,
    val aspectMode: Int = 0,
    val rotationDeg: Int = 0,
)

@Serializable
data class SystemOverlayProfile(
    val layoutVersion: Int = 1,
    val layoutPreset: String = OverlayLayoutPreset.PC_GAMEPAD.key,
    val buttonStyle: String = "storm_neon",
    val uiThemeKey: String = "",
    val shaderOverlay: Int = NativeCore.FILTER_CRT_SCANLINES,
    val retroArchShaderPath: String = "",
    val showVirtualControls: Boolean = true,
    val showQuickKeysBar: Boolean = true,
    val overlayAlpha: Float = 0.85f,
    val overlayScale: Float = 1.0f,
    val portraitLayout: OrientationControlsLayout = OrientationControlsLayout.defaultPortrait(),
    val landscapeLayout: OrientationControlsLayout = OrientationControlsLayout.defaultLandscape(),
    val portraitScreen: ScreenRectConfig = ScreenRectConfig(),
    val landscapeScreen: ScreenRectConfig = ScreenRectConfig(centerY = 0.50f, widthFraction = 0.72f, heightFraction = 0.88f),
    val defaultSkinKey: String = "",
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
) {
    val uriString: String get() = path
    val displayTitle: String get() = title
    val internalTitle: String get() = title
    val platform: Int get() = system.platformId
    val romSize: Long get() = fileSizeBytes
    val cleanTitleBeforeYear: String
        get() = title.replace(Regex("""\s*[\(\[].*?[\)\]]"""), "").trim().ifBlank { title }
}
