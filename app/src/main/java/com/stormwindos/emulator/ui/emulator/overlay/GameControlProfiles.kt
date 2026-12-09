package com.stormwindos.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.ui.graphics.vector.ImageVector
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OrientationControlsLayout
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.model.RightStickMode
import kotlinx.serialization.Serializable
import ru.stormgames.windos.NativeCore

@Serializable
enum class CustomWidgetType {
    KEY,
    KEY_COMBO,
    KEY_MACRO,
    DPAD,
    RIGHT_STICK,
    MOUSE_LEFT,
    MOUSE_RIGHT,
    MOUSE_WHEEL_UP,
    MOUSE_WHEEL_DOWN,
    GAMEPAD_BUTTON,
    QUICK_SAVE,
    QUICK_LOAD,
    FAST_FORWARD,
    PAUSE,
    SCREENSHOT,
    DISK_SWAP,
    KEYBOARD_TOGGLE,
    MOUSE_TOGGLE,
}

@Serializable
enum class CustomWidgetShape {
    CIRCLE,
    ROUNDED,
    PILL,
    DIAMOND,
    HEXAGON,
}

@Serializable
enum class CustomControlIcon(@StringRes val labelRes: Int, val magicIconId: String) {
    NONE(R.string.ctrl_icon_none, "none"),
    SWORD(R.string.ctrl_icon_sword, "sword"),
    SHIELD(R.string.ctrl_icon_shield, "shield"),
    CROSSHAIR(R.string.ctrl_icon_crosshair, "target"),
    FIRE(R.string.ctrl_icon_fire, "fire"),
    MAGIC(R.string.ctrl_icon_magic, "magic"),
    POTION(R.string.ctrl_icon_potion, "potion"),
    HEART(R.string.ctrl_icon_heart, "heart"),
    BAG(R.string.ctrl_icon_bag, "inventory"),
    MAP(R.string.ctrl_icon_map, "map"),
    COMPASS(R.string.ctrl_icon_compass, "map"),
    KEY_ITEM(R.string.ctrl_icon_key, "key"),
    HAND(R.string.ctrl_icon_hand, "pickup"),
    EYE(R.string.ctrl_icon_eye, "look"),
    BOOK(R.string.ctrl_icon_book, "book"),
    CHAT(R.string.ctrl_icon_chat, "talk"),
    RUN(R.string.ctrl_icon_run, "run"),
    JUMP(R.string.ctrl_icon_jump, "jump"),
    SKULL(R.string.ctrl_icon_skull, "skull"),
    STAR(R.string.ctrl_icon_star, "star"),
    GEAR(R.string.ctrl_icon_gear, "reset"),
    SAVE(R.string.ctrl_icon_save, "save"),
    LOAD(R.string.ctrl_icon_load, "load"),
    KEYBOARD(R.string.ctrl_icon_keyboard, "keyboard"),
    MOUSE(R.string.ctrl_icon_mouse, "gamepad"),
    ARROWS(R.string.ctrl_icon_arrows, "swap"),
    ENTER(R.string.ctrl_icon_enter, "terminal"),
    ESCAPE(R.string.ctrl_icon_escape, "stop"),
    SPACE(R.string.ctrl_icon_space, "play"),
    NUMBERS(R.string.ctrl_icon_numbers, "code");

    fun magicIconIdOrNull(): String? = magicIconId.takeIf { it != "none" }

    fun vectorIconOrNull(): ImageVector? = when (this) {
        NONE -> null
        SWORD -> Icons.Rounded.Bolt
        SHIELD -> Icons.Rounded.Security
        CROSSHAIR -> Icons.Rounded.GpsFixed
        FIRE -> Icons.Rounded.LocalFireDepartment
        MAGIC -> Icons.Rounded.AutoFixHigh
        POTION -> Icons.Rounded.LocalDrink
        HEART -> Icons.Rounded.Favorite
        BAG -> Icons.Rounded.Backpack
        MAP -> Icons.Rounded.Map
        COMPASS -> Icons.Rounded.Explore
        KEY_ITEM -> Icons.Rounded.VpnKey
        HAND -> Icons.Rounded.PanTool
        EYE -> Icons.Rounded.Visibility
        BOOK -> Icons.Rounded.MenuBook
        CHAT -> Icons.AutoMirrored.Rounded.Message
        RUN -> Icons.Rounded.DirectionsRun
        JUMP -> Icons.Rounded.NorthEast
        SKULL -> Icons.Rounded.Dangerous
        STAR -> Icons.Rounded.Star
        GEAR -> Icons.Rounded.Settings
        SAVE -> Icons.Rounded.Download
        LOAD -> Icons.Rounded.Upload
        KEYBOARD -> Icons.Rounded.Keyboard
        MOUSE -> Icons.Rounded.Mouse
        ARROWS -> Icons.Rounded.OpenWith
        ENTER -> Icons.AutoMirrored.Rounded.KeyboardReturn
        ESCAPE -> Icons.Rounded.Close
        SPACE -> Icons.Rounded.SpaceBar
        NUMBERS -> Icons.Rounded.Pin
    }
}

@Serializable
data class CustomOverlayWidget(
    val id: String,
    val type: CustomWidgetType = CustomWidgetType.KEY,
    val label: String,
    val showLabel: Boolean? = null, // null = inherit profile.showLabels
    val icon: CustomControlIcon = CustomControlIcon.NONE,
    val showIcon: Boolean = true,
    val xFraction: Float,
    val yFraction: Float,
    val sizeDp: Float = 54f,
    val shape: CustomWidgetShape = CustomWidgetShape.CIRCLE,
    val accentHex: Long = 0xFF00E5FF,
    val retroKey: Int = 0,
    val unicodeChar: Int = 0,
    val comboKeys: List<Int> = emptyList(),
    val dpadMode: String = "ARROWS", // ARROWS | WASD | GAMEPAD | ANALOG
    val rightStickMode: RightStickMode = RightStickMode.MOUSE_LOOK,
    val rightStickKeys: List<Int> = listOf(
        NativeCore.RETROK_UP,
        NativeCore.RETROK_DOWN,
        NativeCore.RETROK_LEFT,
        NativeCore.RETROK_RIGHT,
    ),
    val toggleMode: Boolean = false,
    val iconId: String = "",
    val bgColorHex: Long = 0xFF121624,
    val borderColorHex: Long = 0L,
    val opacityPercent: Int = 85,
    val macroKeys: List<Int> = emptyList(),
)

@Serializable
data class GameControlProfile(
    val id: String,
    val name: String,
    val templateKey: String = "RPG_CLASSIC",
    val boundGameKeys: List<String> = emptyList(),
    val showLabels: Boolean = true,
    val opacity: Float = 0.85f,
    val widgetsPortrait: List<CustomOverlayWidget> = emptyList(),
    val widgetsLandscape: List<CustomOverlayWidget> = emptyList(),
    val updatedAtMs: Long = 0L,
)

data class KeyBindingOption(
    val label: String,
    val retroKey: Int,
    val unicodeChar: Int = 0,
    val category: String = "COMMON",
)

enum class GameProfileTemplateId(val key: String, @StringRes val titleRes: Int) {
    RPG_CLASSIC("RPG_CLASSIC", R.string.profile_tpl_rpg),
    FPS_ACTION("FPS_ACTION", R.string.profile_tpl_fps),
    POINT_CLICK("POINT_CLICK", R.string.profile_tpl_adventure),
    ARCADE_MSX("ARCADE_MSX", R.string.profile_tpl_arcade),
    BLANK("BLANK", R.string.profile_tpl_blank),
}

object GameControlCatalog {
    val accentPalette: List<Long> = listOf(
        0xFF00E5FF, // Cyan
        0xFF22C55E, // Green
        0xFFF59E0B, // Amber
        0xFFEF4444, // Red
        0xFF8B5CF6, // Violet
        0xFF3B82F6, // Blue
        0xFFEC4899, // Pink
        0xFFE2E8F0, // Ice
        0xFF10B981, // Emerald
        0xFF06B6D4, // Teal
        0xFFF97316, // Orange
        0xFFEAB308, // Gold
        0xFFD946EF, // Magenta
        0xFF6366F1, // Indigo
        0xFFFB7185, // Rose
        0xFF94A3B8, // Titanium
    )

    val bgPalette: List<Long> = listOf(
        0xFF121624, // Slate Dark
        0xFF090D16, // Obsidian
        0xFF1E1B4B, // Indigo Deep
        0xFF064E3B, // Forest Deep
        0xFF450A0A, // Crimson Deep
        0xFF172554, // Navy Deep
        0xFF3B0764, // Plum Deep
        0xFF431407, // Bronze Deep
        0xFF083344, // Abyssal Cyan
        0xFF1F2937, // Graphite
    )

    val commonKeys: List<KeyBindingOption> = listOf(
        KeyBindingOption("Enter", NativeCore.RETROK_RETURN, 13, "COMMON"),
        KeyBindingOption("Esc", NativeCore.RETROK_ESCAPE, 27, "COMMON"),
        KeyBindingOption("Space", NativeCore.RETROK_SPACE, 32, "COMMON"),
        KeyBindingOption("Tab", NativeCore.RETROK_TAB, 9, "COMMON"),
        KeyBindingOption("Bksp", NativeCore.RETROK_BACKSPACE, 8, "COMMON"),
        KeyBindingOption("Ctrl", NativeCore.RETROK_LCTRL, 0, "COMMON"),
        KeyBindingOption("Alt", NativeCore.RETROK_LALT, 0, "COMMON"),
        KeyBindingOption("Shift", NativeCore.RETROK_LSHIFT, 0, "COMMON"),
        KeyBindingOption("1", '1'.code, '1'.code, "NUM"),
        KeyBindingOption("2", '2'.code, '2'.code, "NUM"),
        KeyBindingOption("3", '3'.code, '3'.code, "NUM"),
        KeyBindingOption("4", '4'.code, '4'.code, "NUM"),
        KeyBindingOption("5", '5'.code, '5'.code, "NUM"),
        KeyBindingOption("6", '6'.code, '6'.code, "NUM"),
        KeyBindingOption("7", '7'.code, '7'.code, "NUM"),
        KeyBindingOption("8", '8'.code, '8'.code, "NUM"),
        KeyBindingOption("9", '9'.code, '9'.code, "NUM"),
        KeyBindingOption("0", '0'.code, '0'.code, "NUM"),
        KeyBindingOption("Y", 'y'.code, 'y'.code, "ALPHA"),
        KeyBindingOption("N", 'n'.code, 'n'.code, "ALPHA"),
        KeyBindingOption("W", 'w'.code, 'w'.code, "ALPHA"),
        KeyBindingOption("A", 'a'.code, 'a'.code, "ALPHA"),
        KeyBindingOption("S", 's'.code, 's'.code, "ALPHA"),
        KeyBindingOption("D", 'd'.code, 'd'.code, "ALPHA"),
        KeyBindingOption("E", 'e'.code, 'e'.code, "ALPHA"),
        KeyBindingOption("F", 'f'.code, 'f'.code, "ALPHA"),
        KeyBindingOption("I", 'i'.code, 'i'.code, "ALPHA"),
        KeyBindingOption("L", 'l'.code, 'l'.code, "ALPHA"),
        KeyBindingOption("M", 'm'.code, 'm'.code, "ALPHA"),
        KeyBindingOption("U", 'u'.code, 'u'.code, "ALPHA"),
        KeyBindingOption("C", 'c'.code, 'c'.code, "ALPHA"),
        KeyBindingOption("R", 'r'.code, 'r'.code, "ALPHA"),
        KeyBindingOption("Q", 'q'.code, 'q'.code, "ALPHA"),
        KeyBindingOption("F1", NativeCore.RETROK_F1, 0, "FUNC"),
        KeyBindingOption("F2", NativeCore.RETROK_F2, 0, "FUNC"),
        KeyBindingOption("F3", NativeCore.RETROK_F3, 0, "FUNC"),
        KeyBindingOption("F4", NativeCore.RETROK_F4, 0, "FUNC"),
        KeyBindingOption("F5", NativeCore.RETROK_F5, 0, "FUNC"),
        KeyBindingOption("F6", NativeCore.RETROK_F6, 0, "FUNC"),
        KeyBindingOption("F7", NativeCore.RETROK_F7, 0, "FUNC"),
        KeyBindingOption("F8", NativeCore.RETROK_F8, 0, "FUNC"),
        KeyBindingOption("F9", NativeCore.RETROK_F9, 0, "FUNC"),
        KeyBindingOption("F10", NativeCore.RETROK_F10, 0, "FUNC"),
        KeyBindingOption("Up", NativeCore.RETROK_UP, 0, "NAV"),
        KeyBindingOption("Down", NativeCore.RETROK_DOWN, 0, "NAV"),
        KeyBindingOption("Left", NativeCore.RETROK_LEFT, 0, "NAV"),
        KeyBindingOption("Right", NativeCore.RETROK_RIGHT, 0, "NAV"),
        KeyBindingOption("PgUp", NativeCore.RETROK_PAGEUP, 0, "NAV"),
        KeyBindingOption("PgDn", NativeCore.RETROK_PAGEDOWN, 0, "NAV"),
    ) + ('a'..'z').mapNotNull { ch ->
        val up = ch.uppercaseChar().toString()
        if (ch in listOf('y', 'n', 'w', 'a', 's', 'd', 'e', 'f', 'i', 'l', 'm', 'u', 'c', 'r', 'q')) null
        else KeyBindingOption(up, ch.code, ch.code, "ALPHA")
    }

    val presetCombos: List<Pair<String, List<Int>>> = listOf(
        "Ctrl+S" to listOf(NativeCore.RETROK_LCTRL, 's'.code),
        "Ctrl+L" to listOf(NativeCore.RETROK_LCTRL, 'l'.code),
        "Alt+X" to listOf(NativeCore.RETROK_LALT, 'x'.code),
        "Alt+Enter" to listOf(NativeCore.RETROK_LALT, NativeCore.RETROK_RETURN),
        "Ctrl+C" to listOf(NativeCore.RETROK_LCTRL, 'c'.code),
    )

    fun createTemplateProfile(
        template: GameProfileTemplateId,
        id: String,
        name: String,
        boundGameKey: String? = null,
    ): GameControlProfile {
        val portrait: List<CustomOverlayWidget>
        val landscape: List<CustomOverlayWidget>

        when (template) {
            GameProfileTemplateId.RPG_CLASSIC -> {
                portrait = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Arrows", false, CustomControlIcon.ARROWS, true, 0.21f, 0.72f, 128f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "ARROWS"),
                    CustomOverlayWidget("k1", CustomWidgetType.KEY, "1", true, CustomControlIcon.NUMBERS, false, 0.44f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFF00E5FF, '1'.code, '1'.code),
                    CustomOverlayWidget("k2", CustomWidgetType.KEY, "2", true, CustomControlIcon.NUMBERS, false, 0.58f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFF3B82F6, '2'.code, '2'.code),
                    CustomOverlayWidget("k3", CustomWidgetType.KEY, "3", true, CustomControlIcon.NUMBERS, false, 0.72f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFF8B5CF6, '3'.code, '3'.code),
                    CustomOverlayWidget("k4", CustomWidgetType.KEY, "4", true, CustomControlIcon.NUMBERS, false, 0.86f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, '4'.code, '4'.code),
                    CustomOverlayWidget("k5", CustomWidgetType.KEY, "5", true, CustomControlIcon.NUMBERS, false, 0.44f, 0.73f, 46f, CustomWidgetShape.ROUNDED, 0xFFEC4899, '5'.code, '5'.code),
                    CustomOverlayWidget("ky", CustomWidgetType.KEY, "Y", true, CustomControlIcon.STAR, true, 0.58f, 0.73f, 48f, CustomWidgetShape.CIRCLE, 0xFF22C55E, 'y'.code, 'y'.code),
                    CustomOverlayWidget("kn", CustomWidgetType.KEY, "N", true, CustomControlIcon.ESCAPE, true, 0.72f, 0.73f, 48f, CustomWidgetShape.CIRCLE, 0xFFEF4444, 'n'.code, 'n'.code),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.85f, 0.75f, 58f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_RETURN, 13),
                    CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.62f, 0.88f, 50f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                    CustomOverlayWidget("space", CustomWidgetType.KEY, "Space", true, CustomControlIcon.SPACE, true, 0.81f, 0.88f, 54f, CustomWidgetShape.PILL, 0xFF00E5FF, NativeCore.RETROK_SPACE, 32),
                )
                landscape = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Arrows", false, CustomControlIcon.ARROWS, true, 0.13f, 0.68f, 124f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "ARROWS"),
                    CustomOverlayWidget("k1", CustomWidgetType.KEY, "1", true, CustomControlIcon.NUMBERS, false, 0.72f, 0.46f, 46f, CustomWidgetShape.ROUNDED, 0xFF00E5FF, '1'.code, '1'.code),
                    CustomOverlayWidget("k2", CustomWidgetType.KEY, "2", true, CustomControlIcon.NUMBERS, false, 0.81f, 0.46f, 46f, CustomWidgetShape.ROUNDED, 0xFF3B82F6, '2'.code, '2'.code),
                    CustomOverlayWidget("k3", CustomWidgetType.KEY, "3", true, CustomControlIcon.NUMBERS, false, 0.90f, 0.46f, 46f, CustomWidgetShape.ROUNDED, 0xFF8B5CF6, '3'.code, '3'.code),
                    CustomOverlayWidget("k4", CustomWidgetType.KEY, "4", true, CustomControlIcon.NUMBERS, false, 0.72f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, '4'.code, '4'.code),
                    CustomOverlayWidget("k5", CustomWidgetType.KEY, "5", true, CustomControlIcon.NUMBERS, false, 0.81f, 0.62f, 46f, CustomWidgetShape.ROUNDED, 0xFFEC4899, '5'.code, '5'.code),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.89f, 0.76f, 58f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_RETURN, 13),
                    CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.74f, 0.86f, 50f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                    CustomOverlayWidget("space", CustomWidgetType.KEY, "Space", true, CustomControlIcon.SPACE, true, 0.86f, 0.89f, 52f, CustomWidgetShape.PILL, 0xFF00E5FF, NativeCore.RETROK_SPACE, 32),
                )
            }

            GameProfileTemplateId.FPS_ACTION -> {
                portrait = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "WASD", false, CustomControlIcon.ARROWS, true, 0.20f, 0.74f, 128f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "WASD"),
                    CustomOverlayWidget("rstick", CustomWidgetType.RIGHT_STICK, "Look", false, CustomControlIcon.CROSSHAIR, true, 0.52f, 0.75f, 112f, CustomWidgetShape.CIRCLE, 0xFF22C55E, rightStickMode = RightStickMode.MOUSE_LOOK),
                    CustomOverlayWidget("fire", CustomWidgetType.KEY, "Fire", true, CustomControlIcon.CROSSHAIR, true, 0.83f, 0.71f, 62f, CustomWidgetShape.CIRCLE, 0xFFEF4444, NativeCore.RETROK_LCTRL, 0, iconId = "gun"),
                    CustomOverlayWidget("use", CustomWidgetType.KEY, "Use", true, CustomControlIcon.HAND, true, 0.80f, 0.57f, 52f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_SPACE, 32, iconId = "use"),
                    CustomOverlayWidget("run", CustomWidgetType.KEY, "Run", true, CustomControlIcon.RUN, true, 0.65f, 0.88f, 50f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, NativeCore.RETROK_LSHIFT, 0, toggleMode = true),
                    CustomOverlayWidget("map", CustomWidgetType.KEY, "Map", true, CustomControlIcon.MAP, true, 0.38f, 0.88f, 48f, CustomWidgetShape.ROUNDED, 0xFF3B82F6, NativeCore.RETROK_TAB, 9),
                    CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.84f, 0.87f, 48f, CustomWidgetShape.PILL, 0xFFE2E8F0, NativeCore.RETROK_ESCAPE, 27, iconId = "esc"),
                )
                landscape = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "WASD", false, CustomControlIcon.ARROWS, true, 0.13f, 0.65f, 124f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "WASD"),
                    CustomOverlayWidget("rstick", CustomWidgetType.RIGHT_STICK, "Look", false, CustomControlIcon.CROSSHAIR, true, 0.73f, 0.72f, 110f, CustomWidgetShape.CIRCLE, 0xFF22C55E, rightStickMode = RightStickMode.MOUSE_LOOK),
                    CustomOverlayWidget("fire", CustomWidgetType.KEY, "Fire", true, CustomControlIcon.CROSSHAIR, true, 0.89f, 0.62f, 62f, CustomWidgetShape.CIRCLE, 0xFFEF4444, NativeCore.RETROK_LCTRL, 0, iconId = "gun"),
                    CustomOverlayWidget("use", CustomWidgetType.KEY, "Use", true, CustomControlIcon.HAND, true, 0.86f, 0.44f, 52f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_SPACE, 32, iconId = "use"),
                    CustomOverlayWidget("run", CustomWidgetType.KEY, "Run", true, CustomControlIcon.RUN, true, 0.76f, 0.46f, 48f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, NativeCore.RETROK_LSHIFT, 0, toggleMode = true),
                    CustomOverlayWidget("map", CustomWidgetType.KEY, "Map", true, CustomControlIcon.MAP, true, 0.89f, 0.86f, 48f, CustomWidgetShape.ROUNDED, 0xFF3B82F6, NativeCore.RETROK_TAB, 9),
                )
            }

            GameProfileTemplateId.POINT_CLICK -> {
                portrait = listOf(
                    CustomOverlayWidget("lmb", CustomWidgetType.MOUSE_LEFT, "Click", true, CustomControlIcon.MOUSE, true, 0.17f, 0.73f, 62f, CustomWidgetShape.CIRCLE, 0xFF22C55E),
                    CustomOverlayWidget("rmb", CustomWidgetType.MOUSE_RIGHT, "Alt", true, CustomControlIcon.EYE, true, 0.35f, 0.73f, 54f, CustomWidgetShape.CIRCLE, 0xFF3B82F6),
                    CustomOverlayWidget("bag", CustomWidgetType.KEY, "Bag", true, CustomControlIcon.BAG, true, 0.59f, 0.66f, 50f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, 'i'.code, 'i'.code),
                    CustomOverlayWidget("look", CustomWidgetType.KEY, "Look", true, CustomControlIcon.EYE, true, 0.83f, 0.66f, 50f, CustomWidgetShape.ROUNDED, 0xFF00E5FF, 'l'.code, 'l'.code),
                    CustomOverlayWidget("skip", CustomWidgetType.KEY, "Skip", true, CustomControlIcon.SPACE, true, 0.57f, 0.82f, 48f, CustomWidgetShape.PILL, 0xFF8B5CF6, NativeCore.RETROK_SPACE, 32),
                    CustomOverlayWidget("menu", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.83f, 0.82f, 48f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                )
                landscape = listOf(
                    CustomOverlayWidget("lmb", CustomWidgetType.MOUSE_LEFT, "Click", true, CustomControlIcon.MOUSE, true, 0.12f, 0.72f, 60f, CustomWidgetShape.CIRCLE, 0xFF22C55E),
                    CustomOverlayWidget("rmb", CustomWidgetType.MOUSE_RIGHT, "Alt", true, CustomControlIcon.EYE, true, 0.23f, 0.72f, 52f, CustomWidgetShape.CIRCLE, 0xFF3B82F6),
                    CustomOverlayWidget("bag", CustomWidgetType.KEY, "Bag", true, CustomControlIcon.BAG, true, 0.77f, 0.66f, 50f, CustomWidgetShape.ROUNDED, 0xFFF59E0B, 'i'.code, 'i'.code),
                    CustomOverlayWidget("skip", CustomWidgetType.KEY, "Skip", true, CustomControlIcon.SPACE, true, 0.88f, 0.66f, 52f, CustomWidgetShape.PILL, 0xFF8B5CF6, NativeCore.RETROK_SPACE, 32),
                    CustomOverlayWidget("menu", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.88f, 0.84f, 48f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                )
            }

            GameProfileTemplateId.ARCADE_MSX -> {
                portrait = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Pad", false, CustomControlIcon.ARROWS, true, 0.21f, 0.73f, 128f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "GAMEPAD"),
                    CustomOverlayWidget("act_a", CustomWidgetType.GAMEPAD_BUTTON, "A", true, CustomControlIcon.SWORD, true, 0.82f, 0.77f, 60f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.KEY_A),
                    CustomOverlayWidget("act_b", CustomWidgetType.GAMEPAD_BUTTON, "B", true, CustomControlIcon.SHIELD, true, 0.65f, 0.72f, 56f, CustomWidgetShape.CIRCLE, 0xFFEF4444, NativeCore.KEY_B),
                    CustomOverlayWidget("jump", CustomWidgetType.KEY, "Space", true, CustomControlIcon.JUMP, true, 0.77f, 0.59f, 50f, CustomWidgetShape.PILL, 0xFFF59E0B, NativeCore.RETROK_SPACE, 32),
                    CustomOverlayWidget("f1", CustomWidgetType.KEY, "F1", true, CustomControlIcon.GEAR, true, 0.56f, 0.88f, 48f, CustomWidgetShape.ROUNDED, 0xFF3B82F6, NativeCore.RETROK_F1, 0),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.82f, 0.89f, 50f, CustomWidgetShape.PILL, 0xFF00E5FF, NativeCore.RETROK_RETURN, 13),
                )
                landscape = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Pad", false, CustomControlIcon.ARROWS, true, 0.13f, 0.68f, 124f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "GAMEPAD"),
                    CustomOverlayWidget("act_a", CustomWidgetType.GAMEPAD_BUTTON, "A", true, CustomControlIcon.SWORD, true, 0.87f, 0.70f, 58f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.KEY_A),
                    CustomOverlayWidget("act_b", CustomWidgetType.GAMEPAD_BUTTON, "B", true, CustomControlIcon.SHIELD, true, 0.76f, 0.68f, 54f, CustomWidgetShape.CIRCLE, 0xFFEF4444, NativeCore.KEY_B),
                    CustomOverlayWidget("jump", CustomWidgetType.KEY, "Space", true, CustomControlIcon.JUMP, true, 0.84f, 0.50f, 48f, CustomWidgetShape.PILL, 0xFFF59E0B, NativeCore.RETROK_SPACE, 32),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.86f, 0.87f, 48f, CustomWidgetShape.PILL, 0xFF00E5FF, NativeCore.RETROK_RETURN, 13),
                )
            }

            GameProfileTemplateId.BLANK -> {
                portrait = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Arrows", false, CustomControlIcon.ARROWS, true, 0.21f, 0.74f, 126f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "ARROWS"),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.82f, 0.75f, 56f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_RETURN, 13),
                    CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.64f, 0.80f, 50f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                )
                landscape = listOf(
                    CustomOverlayWidget("dpad", CustomWidgetType.DPAD, "Arrows", false, CustomControlIcon.ARROWS, true, 0.13f, 0.68f, 124f, CustomWidgetShape.CIRCLE, 0xFF00E5FF, dpadMode = "ARROWS"),
                    CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, 0.86f, 0.72f, 56f, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.RETROK_RETURN, 13),
                    CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, 0.75f, 0.82f, 48f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27),
                )
            }
        }

        return GameControlProfile(
            id = id,
            name = name,
            templateKey = template.key,
            boundGameKeys = listOfNotNull(boundGameKey?.takeIf { it.isNotBlank() }),
            showLabels = true,
            opacity = 0.85f,
            widgetsPortrait = portrait,
            widgetsLandscape = landscape,
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    fun createProfileFromSystemOverlay(
        system: ConsoleSystem,
        sysProfile: SystemOverlayProfile,
        id: String,
        name: String,
        boundGameKey: String? = null,
    ): GameControlProfile {
        val hidden = sysProfile.hiddenControls
        val preset = OverlayLayoutPreset.fromKey(sysProfile.layoutPreset)
        val scale = sysProfile.overlayScale.coerceIn(0.7f, 1.35f)
        val dpadModeStr = when {
            sysProfile.useAnalogLeftStick -> "ANALOG"
            system.isMsx || system == ConsoleSystem.SPECTRAVIDEO_SV318 -> "GAMEPAD"
            else -> "ARROWS"
        }

        fun buildForOrientation(layout: OrientationControlsLayout, isLandscape: Boolean): List<CustomOverlayWidget> {
            val list = mutableListOf<CustomOverlayWidget>()
            if ("dpad" !in hidden) {
                list.add(
                    CustomOverlayWidget(
                        id = "dpad",
                        type = CustomWidgetType.DPAD,
                        label = if (sysProfile.useAnalogLeftStick) "Stick" else "D-Pad",
                        showLabel = false,
                        icon = CustomControlIcon.ARROWS,
                        showIcon = true,
                        xFraction = layout.dpadPos.xFraction,
                        yFraction = layout.dpadPos.yFraction,
                        sizeDp = (132f * scale * layout.dpadPos.scale).coerceIn(96f, 188f),
                        shape = CustomWidgetShape.CIRCLE,
                        accentHex = 0xFF00E5FF,
                        dpadMode = dpadModeStr,
                    ),
                )
            }
            if (sysProfile.showRightStick && "rightStick" !in hidden) {
                list.add(
                    CustomOverlayWidget(
                        id = "rstick",
                        type = CustomWidgetType.RIGHT_STICK,
                        label = "R-Stick",
                        showLabel = false,
                        icon = CustomControlIcon.CROSSHAIR,
                        showIcon = true,
                        xFraction = layout.rightStickPos.xFraction,
                        yFraction = layout.rightStickPos.yFraction,
                        sizeDp = (116f * scale * layout.rightStickPos.scale).coerceIn(96f, 188f),
                        shape = CustomWidgetShape.CIRCLE,
                        accentHex = 0xFF22C55E,
                        rightStickMode = sysProfile.rightStickMode,
                    ),
                )
            }
            if ("abxy" !in hidden) {
                val cx = if (isLandscape) 0.875f else 0.77f
                val cy = if (isLandscape) 0.52f else layout.abxyPos.yFraction
                val dx = if (isLandscape) 0.060f else 0.135f
                val dy = if (isLandscape) 0.136f else 0.062f
                val btnSize = (46f * scale * layout.abxyPos.scale).coerceIn(40f, 64f)
                if (preset == OverlayLayoutPreset.WINDOWS_MOUSE || preset == OverlayLayoutPreset.WORKSTATION_NT) {
                    list.add(CustomOverlayWidget("act_lmb", CustomWidgetType.MOUSE_LEFT, "LMB", true, CustomControlIcon.MOUSE, true, (cx - dx * 0.75f).coerceIn(0.08f, 0.94f), (cy - dy * 0.75f).coerceIn(0.15f, 0.92f), btnSize + 4f, CustomWidgetShape.CIRCLE, 0xFF22C55E))
                    list.add(CustomOverlayWidget("act_rmb", CustomWidgetType.MOUSE_RIGHT, "RMB", true, CustomControlIcon.EYE, true, (cx + dx * 0.75f).coerceIn(0.08f, 0.94f), (cy - dy * 0.75f).coerceIn(0.15f, 0.92f), btnSize + 4f, CustomWidgetShape.CIRCLE, 0xFFF59E0B))
                    list.add(CustomOverlayWidget("act_ent", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, cx, (cy + dy * 0.95f).coerceIn(0.15f, 0.92f), btnSize, CustomWidgetShape.CIRCLE, 0xFF00E5FF, NativeCore.RETROK_RETURN, 13))
                } else {
                    list.add(CustomOverlayWidget("act_a", CustomWidgetType.GAMEPAD_BUTTON, "A", true, CustomControlIcon.SWORD, false, cx, (cy + dy).coerceIn(0.15f, 0.92f), btnSize, CustomWidgetShape.CIRCLE, 0xFF22C55E, NativeCore.KEY_A))
                    list.add(CustomOverlayWidget("act_b", CustomWidgetType.GAMEPAD_BUTTON, "B", true, CustomControlIcon.SHIELD, false, (cx + dx).coerceIn(0.08f, 0.94f), cy, btnSize, CustomWidgetShape.CIRCLE, 0xFFEF4444, NativeCore.KEY_B))
                    list.add(CustomOverlayWidget("act_x", CustomWidgetType.GAMEPAD_BUTTON, "X", true, CustomControlIcon.MAGIC, false, (cx - dx).coerceIn(0.08f, 0.94f), cy, btnSize, CustomWidgetShape.CIRCLE, 0xFF3B82F6, NativeCore.KEY_X))
                    list.add(CustomOverlayWidget("act_y", CustomWidgetType.GAMEPAD_BUTTON, "Y", true, CustomControlIcon.STAR, false, cx, (cy - dy).coerceIn(0.15f, 0.92f), btnSize, CustomWidgetShape.CIRCLE, 0xFFF59E0B, NativeCore.KEY_Y))
                }
            }
            if (preset != OverlayLayoutPreset.COMPACT_MINIMAL) {
                if ("select" !in hidden) {
                    list.add(CustomOverlayWidget("sel", CustomWidgetType.GAMEPAD_BUTTON, "SEL", true, CustomControlIcon.NONE, false, layout.selectPos.xFraction, layout.selectPos.yFraction, 48f, CustomWidgetShape.PILL, 0xFF94A3B8, NativeCore.KEY_SELECT))
                }
                if ("start" !in hidden) {
                    list.add(CustomOverlayWidget("start", CustomWidgetType.GAMEPAD_BUTTON, "START", true, CustomControlIcon.GEAR, false, layout.startPos.xFraction, layout.startPos.yFraction, 48f, CustomWidgetShape.PILL, 0xFF00E5FF, NativeCore.KEY_START))
                }
                if (sysProfile.showQuickKeysBar && "hotkeys" !in hidden) {
                    val qy = if (isLandscape) 0.93f else 0.955f
                    list.add(CustomOverlayWidget("esc", CustomWidgetType.KEY, "Esc", true, CustomControlIcon.ESCAPE, true, if (isLandscape) 0.42f else 0.38f, qy, 44f, CustomWidgetShape.PILL, 0xFFEF4444, NativeCore.RETROK_ESCAPE, 27))
                    list.add(CustomOverlayWidget("enter", CustomWidgetType.KEY, "Enter", true, CustomControlIcon.ENTER, true, if (isLandscape) 0.58f else 0.62f, qy, 46f, CustomWidgetShape.PILL, 0xFF22C55E, NativeCore.RETROK_RETURN, 13))
                }
            }
            return list
        }

        return GameControlProfile(
            id = id,
            name = name,
            templateKey = sysProfile.layoutPreset,
            boundGameKeys = listOfNotNull(boundGameKey?.takeIf { it.isNotBlank() }),
            showLabels = true,
            opacity = sysProfile.overlayAlpha.coerceIn(0.35f, 1.0f),
            widgetsPortrait = buildForOrientation(sysProfile.portraitLayout, isLandscape = false),
            widgetsLandscape = buildForOrientation(sysProfile.landscapeLayout, isLandscape = true),
            updatedAtMs = System.currentTimeMillis(),
        )
    }
}

/**
 * Pure clamping helper ensuring any widget's top-left pixel coordinates stay strictly within safe screen margins.
 */
fun clampWidgetTopLeftPx(
    centerXFraction: Float,
    centerYFraction: Float,
    widgetWidthPx: Float,
    widgetHeightPx: Float,
    containerW: Float,
    containerH: Float,
    sideMarginPx: Float,
    topMarginPx: Float,
    bottomMarginPx: Float,
): Pair<Float, Float> {
    return clampWidgetTopLeftWithInsetsPx(
        centerXFraction = centerXFraction,
        centerYFraction = centerYFraction,
        widgetWidthPx = widgetWidthPx,
        widgetHeightPx = widgetHeightPx,
        containerW = containerW,
        containerH = containerH,
        leftMarginPx = sideMarginPx,
        rightMarginPx = sideMarginPx,
        topMarginPx = topMarginPx,
        bottomMarginPx = bottomMarginPx,
    )
}

fun clampWidgetTopLeftWithInsetsPx(
    centerXFraction: Float,
    centerYFraction: Float,
    widgetWidthPx: Float,
    widgetHeightPx: Float,
    containerW: Float,
    containerH: Float,
    leftMarginPx: Float,
    rightMarginPx: Float,
    topMarginPx: Float,
    bottomMarginPx: Float,
): Pair<Float, Float> {
    val maxX = (containerW - widgetWidthPx - rightMarginPx).coerceAtLeast(leftMarginPx)
    val maxY = (containerH - widgetHeightPx - bottomMarginPx).coerceAtLeast(topMarginPx)
    val x = (centerXFraction * containerW - widgetWidthPx / 2f).coerceIn(leftMarginPx, maxX)
    val y = (centerYFraction * containerH - widgetHeightPx / 2f).coerceIn(topMarginPx, maxY)
    return x to y
}

/**
 * Pure clamping helper returning clamped normalized center fractions `(xFrac, yFrac)`.
 */
fun clampWidgetCenterFraction(
    centerXFraction: Float,
    centerYFraction: Float,
    widgetWidthPx: Float,
    widgetHeightPx: Float,
    containerW: Float,
    containerH: Float,
    sideMarginPx: Float,
    topMarginPx: Float,
    bottomMarginPx: Float,
): Pair<Float, Float> {
    if (containerW <= 1f || containerH <= 1f) return centerXFraction.coerceIn(0.08f, 0.92f) to centerYFraction.coerceIn(0.12f, 0.92f)
    val (tlX, tlY) = clampWidgetTopLeftPx(
        centerXFraction = centerXFraction,
        centerYFraction = centerYFraction,
        widgetWidthPx = widgetWidthPx,
        widgetHeightPx = widgetHeightPx,
        containerW = containerW,
        containerH = containerH,
        sideMarginPx = sideMarginPx,
        topMarginPx = topMarginPx,
        bottomMarginPx = bottomMarginPx,
    )
    return ((tlX + widgetWidthPx / 2f) / containerW) to ((tlY + widgetHeightPx / 2f) / containerH)
}
