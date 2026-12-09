package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.East
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.West
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenshotMonitor
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp

enum class WindosIconCategory(val titleEn: String) {
    COMBAT("Combat"),
    MOVEMENT("Move"),
    ADVENTURE("Quest"),
    MEDIA_PC("PC"),
    SYSTEM("Sys"),
    SYMBOLS("Symbol"),
}

enum class WindosCustomGlyph {
    SWORD,
    GUN,
    BOMB,
    SKULL,
    FLOPPY,
    CASSETTE,
    CROWN,
    MOUSE_LEFT,
    MOUSE_RIGHT,
    MACRO,
}

data class WindosIconDef(
    val id: String,
    val category: WindosIconCategory,
    val label: String,
    val vector: ImageVector? = null,
    val customGlyph: WindosCustomGlyph? = null,
)

// Magic DOSBox-style categorized icons
val ALL_WINDOS_MAGIC_ICONS: List<WindosIconDef> = listOf(
    // COMBAT (14)
    WindosIconDef("sword", WindosIconCategory.COMBAT, "Sword", customGlyph = WindosCustomGlyph.SWORD),
    WindosIconDef("shield", WindosIconCategory.COMBAT, "Shield", vector = Icons.Filled.Shield),
    WindosIconDef("gun", WindosIconCategory.COMBAT, "Gun", customGlyph = WindosCustomGlyph.GUN),
    WindosIconDef("target", WindosIconCategory.COMBAT, "Target", vector = Icons.Filled.GpsFixed),
    WindosIconDef("bolt", WindosIconCategory.COMBAT, "Bolt", vector = Icons.Filled.Bolt),
    WindosIconDef("fire", WindosIconCategory.COMBAT, "Fire", vector = Icons.Filled.LocalFireDepartment),
    WindosIconDef("bomb", WindosIconCategory.COMBAT, "Bomb", customGlyph = WindosCustomGlyph.BOMB),
    WindosIconDef("blast", WindosIconCategory.COMBAT, "Blast", vector = Icons.Filled.Flare),
    WindosIconDef("crosshair", WindosIconCategory.COMBAT, "Aim", vector = Icons.Filled.MyLocation),
    WindosIconDef("martial", WindosIconCategory.COMBAT, "Kick", vector = Icons.Filled.SportsMartialArts),
    WindosIconDef("rocket", WindosIconCategory.COMBAT, "Missile", vector = Icons.Filled.RocketLaunch),
    WindosIconDef("skull", WindosIconCategory.COMBAT, "Skull", customGlyph = WindosCustomGlyph.SKULL),
    WindosIconDef("danger", WindosIconCategory.COMBAT, "Danger", vector = Icons.Filled.Dangerous),

    // MOVEMENT (13)
    WindosIconDef("jump", WindosIconCategory.MOVEMENT, "Jump", vector = Icons.Filled.ArrowUpward),
    WindosIconDef("crouch", WindosIconCategory.MOVEMENT, "Crouch", vector = Icons.Filled.ArrowDownward),
    WindosIconDef("left", WindosIconCategory.MOVEMENT, "Left", vector = Icons.Filled.West),
    WindosIconDef("right", WindosIconCategory.MOVEMENT, "Right", vector = Icons.Filled.East),
    WindosIconDef("arrows", WindosIconCategory.MOVEMENT, "Arrows", vector = Icons.Filled.SwapVert),
    WindosIconDef("up_left", WindosIconCategory.MOVEMENT, "Up-L", vector = Icons.Filled.NorthWest),
    WindosIconDef("up_right", WindosIconCategory.MOVEMENT, "Up-R", vector = Icons.Filled.NorthEast),
    WindosIconDef("run", WindosIconCategory.MOVEMENT, "Run", vector = Icons.Filled.DirectionsRun),
    WindosIconDef("walk", WindosIconCategory.MOVEMENT, "Walk", vector = Icons.Filled.DirectionsWalk),
    WindosIconDef("turn_right", WindosIconCategory.MOVEMENT, "Turn R", vector = Icons.Filled.RotateRight),
    WindosIconDef("turn_left", WindosIconCategory.MOVEMENT, "Turn L", vector = Icons.Filled.RotateLeft),
    WindosIconDef("swap", WindosIconCategory.MOVEMENT, "Swap", vector = Icons.Filled.SwapVert),
    WindosIconDef("anchor", WindosIconCategory.MOVEMENT, "Anchor", vector = Icons.Filled.Anchor),

    // ADVENTURE (13)
    WindosIconDef("use", WindosIconCategory.ADVENTURE, "Use", vector = Icons.Filled.PanTool),
    WindosIconDef("look", WindosIconCategory.ADVENTURE, "Look", vector = Icons.Filled.Visibility),
    WindosIconDef("pickup", WindosIconCategory.ADVENTURE, "Take", vector = Icons.Filled.PanTool),
    WindosIconDef("talk", WindosIconCategory.ADVENTURE, "Talk", vector = Icons.Filled.Forum),
    WindosIconDef("inventory", WindosIconCategory.ADVENTURE, "Bag", vector = Icons.Filled.Backpack),
    WindosIconDef("key", WindosIconCategory.ADVENTURE, "Key", vector = Icons.Filled.VpnKey),
    WindosIconDef("door", WindosIconCategory.ADVENTURE, "Door", vector = Icons.Filled.MeetingRoom),
    WindosIconDef("spell", WindosIconCategory.ADVENTURE, "Spell", vector = Icons.Filled.AutoAwesome),
    WindosIconDef("potion", WindosIconCategory.ADVENTURE, "Potion", vector = Icons.Filled.LocalDrink),
    WindosIconDef("map", WindosIconCategory.ADVENTURE, "Map", vector = Icons.Filled.Explore),
    WindosIconDef("book", WindosIconCategory.ADVENTURE, "Book", vector = Icons.Filled.MenuBook),
    WindosIconDef("coins", WindosIconCategory.ADVENTURE, "Gold", vector = Icons.Filled.MonetizationOn),
    WindosIconDef("magic", WindosIconCategory.ADVENTURE, "Magic", vector = Icons.Filled.AutoFixHigh),

    // MEDIA_PC (19)
    WindosIconDef("esc", WindosIconCategory.MEDIA_PC, "Esc", vector = Icons.Filled.Stop),
    WindosIconDef("enter", WindosIconCategory.MEDIA_PC, "Enter", vector = Icons.Filled.Terminal),
    WindosIconDef("space", WindosIconCategory.MEDIA_PC, "Space", vector = Icons.Filled.PlayArrow),
    WindosIconDef("tab", WindosIconCategory.MEDIA_PC, "Tab", vector = Icons.Filled.FastForward),
    WindosIconDef("mouse_l", WindosIconCategory.MEDIA_PC, "Mouse L", customGlyph = WindosCustomGlyph.MOUSE_LEFT),
    WindosIconDef("mouse_r", WindosIconCategory.MEDIA_PC, "Mouse R", customGlyph = WindosCustomGlyph.MOUSE_RIGHT),
    WindosIconDef("macro", WindosIconCategory.MEDIA_PC, "Macro", customGlyph = WindosCustomGlyph.MACRO),
    WindosIconDef("disk", WindosIconCategory.MEDIA_PC, "Disk", vector = Icons.Filled.Album),
    WindosIconDef("floppy", WindosIconCategory.MEDIA_PC, "Floppy", customGlyph = WindosCustomGlyph.FLOPPY),
    WindosIconDef("tape", WindosIconCategory.MEDIA_PC, "Tape", vector = Icons.Filled.Audiotrack),
    WindosIconDef("cassette", WindosIconCategory.MEDIA_PC, "Tape", customGlyph = WindosCustomGlyph.CASSETTE),
    WindosIconDef("keyboard", WindosIconCategory.MEDIA_PC, "Keys", vector = Icons.Filled.Keyboard),
    WindosIconDef("terminal", WindosIconCategory.MEDIA_PC, "Cmd", vector = Icons.Filled.Terminal),
    WindosIconDef("gamepad", WindosIconCategory.MEDIA_PC, "Pad", vector = Icons.Filled.Gamepad),
    WindosIconDef("esports", WindosIconCategory.MEDIA_PC, "Joy", vector = Icons.Filled.SportsEsports),
    WindosIconDef("computer", WindosIconCategory.MEDIA_PC, "PC", vector = Icons.Filled.Computer),
    WindosIconDef("memory", WindosIconCategory.MEDIA_PC, "RAM", vector = Icons.Filled.Memory),
    WindosIconDef("code", WindosIconCategory.MEDIA_PC, "Code", vector = Icons.Filled.Code),
    WindosIconDef("sd_card", WindosIconCategory.MEDIA_PC, "Card", vector = Icons.Filled.SdStorage),

    // SYSTEM (12)
    WindosIconDef("pause", WindosIconCategory.SYSTEM, "Pause", vector = Icons.Filled.Pause),
    WindosIconDef("play", WindosIconCategory.SYSTEM, "Play", vector = Icons.Filled.PlayArrow),
    WindosIconDef("stop", WindosIconCategory.SYSTEM, "Stop", vector = Icons.Filled.Stop),
    WindosIconDef("save", WindosIconCategory.SYSTEM, "Save", vector = Icons.Filled.Save),
    WindosIconDef("load", WindosIconCategory.SYSTEM, "Load", vector = Icons.Filled.FileOpen),
    WindosIconDef("rewind", WindosIconCategory.SYSTEM, "Rewind", vector = Icons.Filled.FastRewind),
    WindosIconDef("fast_forward", WindosIconCategory.SYSTEM, "FF", vector = Icons.Filled.FastForward),
    WindosIconDef("screenshot", WindosIconCategory.SYSTEM, "Snap", vector = Icons.Filled.CameraAlt),
    WindosIconDef("reset", WindosIconCategory.SYSTEM, "Reset", vector = Icons.Filled.RestartAlt),
    WindosIconDef("zoom_in", WindosIconCategory.SYSTEM, "Zoom", vector = Icons.Filled.ZoomIn),
    WindosIconDef("lock", WindosIconCategory.SYSTEM, "Lock", vector = Icons.Filled.Lock),
    WindosIconDef("unlock", WindosIconCategory.SYSTEM, "Unlock", vector = Icons.Filled.LockOpen),

    // SYMBOLS (12)
    WindosIconDef("star", WindosIconCategory.SYMBOLS, "Star", vector = Icons.Filled.Star),
    WindosIconDef("heart", WindosIconCategory.SYMBOLS, "Heart", vector = Icons.Filled.Favorite),
    WindosIconDef("crown", WindosIconCategory.SYMBOLS, "Crown", customGlyph = WindosCustomGlyph.CROWN),
    WindosIconDef("trophy", WindosIconCategory.SYMBOLS, "Trophy", vector = Icons.Filled.EmojiEvents),
    WindosIconDef("flag", WindosIconCategory.SYMBOLS, "Flag", vector = Icons.Filled.Flag),
    WindosIconDef("diamond", WindosIconCategory.SYMBOLS, "Gem", vector = Icons.Filled.Diamond),
    WindosIconDef("hexagon", WindosIconCategory.SYMBOLS, "Hex", vector = Icons.Filled.Hexagon),
    WindosIconDef("dice", WindosIconCategory.SYMBOLS, "Dice", vector = Icons.Filled.Casino),
    WindosIconDef("bulb", WindosIconCategory.SYMBOLS, "Idea", vector = Icons.Filled.Lightbulb),
    WindosIconDef("snow", WindosIconCategory.SYMBOLS, "Ice", vector = Icons.Filled.AcUnit),
    WindosIconDef("water", WindosIconCategory.SYMBOLS, "Water", vector = Icons.Filled.WaterDrop),
    WindosIconDef("warning", WindosIconCategory.SYMBOLS, "Alert", vector = Icons.Filled.Warning),

    // SIMULATION, COMBAT & PC EXTRAS (+24)
    WindosIconDef("plane", WindosIconCategory.MOVEMENT, "Flight", vector = Icons.Filled.AirplanemodeActive),
    WindosIconDef("drive", WindosIconCategory.MOVEMENT, "Drive", vector = Icons.Filled.DirectionsCar),
    WindosIconDef("throttle", WindosIconCategory.MOVEMENT, "Speed", vector = Icons.Filled.Speed),
    WindosIconDef("radar", WindosIconCategory.COMBAT, "Radar", vector = Icons.Filled.Radar),
    WindosIconDef("medkit", WindosIconCategory.ADVENTURE, "Medkit", vector = Icons.Filled.LocalHospital),
    WindosIconDef("torch", WindosIconCategory.ADVENTURE, "Light", vector = Icons.Filled.FlashlightOn),
    WindosIconDef("touch", WindosIconCategory.ADVENTURE, "Touch", vector = Icons.Filled.TouchApp),
    WindosIconDef("race_flag", WindosIconCategory.SYMBOLS, "Finish", vector = Icons.Filled.SportsScore),
    WindosIconDef("bell", WindosIconCategory.SYMBOLS, "Notify", vector = Icons.Filled.Notifications),
    WindosIconDef("headset", WindosIconCategory.MEDIA_PC, "Audio", vector = Icons.Filled.Headset),
    WindosIconDef("mic", WindosIconCategory.MEDIA_PC, "Mic", vector = Icons.Filled.Mic),
    WindosIconDef("monitor", WindosIconCategory.MEDIA_PC, "Screen", vector = Icons.Filled.ScreenshotMonitor),
    WindosIconDef("vol_up", WindosIconCategory.SYSTEM, "Sound+", vector = Icons.Filled.VolumeUp),
    WindosIconDef("mute", WindosIconCategory.SYSTEM, "Mute", vector = Icons.Filled.VolumeOff),
    WindosIconDef("fullscreen", WindosIconCategory.SYSTEM, "Full", vector = Icons.Filled.Fullscreen),
    WindosIconDef("zoom_out", WindosIconCategory.SYSTEM, "Zoom-", vector = Icons.Filled.ZoomOut),
    WindosIconDef("refresh", WindosIconCategory.SYSTEM, "Reload", vector = Icons.Filled.Refresh),
    WindosIconDef("power", WindosIconCategory.SYSTEM, "Power", vector = Icons.Filled.PowerSettingsNew),
)

private val WINDOS_ICON_MAP: Map<String, WindosIconDef> = ALL_WINDOS_MAGIC_ICONS.associateBy { it.id }

fun findWindosMagicIcon(iconId: String): WindosIconDef? = WINDOS_ICON_MAP[iconId]

fun CustomOverlayWidget.effectiveMagicIconId(): String? {
    if (iconId.isNotBlank()) return if (iconId == "none") null else iconId
    return icon.magicIconIdOrNull()
}

@Composable
fun WindosMagicGlyphView(
    def: WindosIconDef,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val vec = def.vector
    if (vec != null) {
        Icon(
            imageVector = vec,
            contentDescription = def.label,
            tint = tint,
            modifier = modifier.size(size),
        )
        return
    }
    val glyph = def.customGlyph ?: WindosCustomGlyph.SWORD
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.09f).coerceAtLeast(1.5f)
        when (glyph) {
            WindosCustomGlyph.SWORD -> {
                val blade = Path().apply {
                    moveTo(w * 0.82f, h * 0.14f)
                    lineTo(w * 0.34f, h * 0.62f)
                    lineTo(w * 0.38f, h * 0.66f)
                    lineTo(w * 0.86f, h * 0.18f)
                    close()
                }
                drawPath(blade, color = tint)
                drawLine(tint, Offset(w * 0.24f, h * 0.52f), Offset(w * 0.48f, h * 0.76f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.64f), Offset(w * 0.18f, h * 0.82f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
                drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.17f, h * 0.83f))
            }
            WindosCustomGlyph.BOMB -> {
                drawCircle(tint, radius = w * 0.28f, center = Offset(w * 0.46f, h * 0.60f))
                drawLine(tint, Offset(w * 0.60f, h * 0.38f), Offset(w * 0.74f, h * 0.24f), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.16f), Offset(w * 0.74f, h * 0.26f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.74f, h * 0.24f), Offset(w * 0.84f, h * 0.20f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
            }
            WindosCustomGlyph.SKULL -> {
                drawCircle(tint, radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.42f))
                drawRoundRect(tint, topLeft = Offset(w * 0.34f, h * 0.56f), size = Size(w * 0.32f, h * 0.24f), cornerRadius = CornerRadius(w * 0.06f))
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = w * 0.07f, center = Offset(w * 0.39f, h * 0.43f))
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = w * 0.07f, center = Offset(w * 0.61f, h * 0.43f))
            }
            WindosCustomGlyph.FLOPPY -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
                drawRect(tint, topLeft = Offset(w * 0.30f, h * 0.18f), size = Size(w * 0.38f, h * 0.22f))
                drawRect(tint, topLeft = Offset(w * 0.28f, h * 0.54f), size = Size(w * 0.44f, h * 0.28f))
            }
            WindosCustomGlyph.CASSETTE -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.76f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f),
                    style = Stroke(width = stroke, join = StrokeJoin.Round),
                )
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.34f, h * 0.50f), style = Stroke(width = stroke * 0.9f))
                drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.66f, h * 0.50f), style = Stroke(width = stroke * 0.9f))
                drawLine(tint, Offset(w * 0.28f, h * 0.68f), Offset(w * 0.72f, h * 0.68f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
            }
            WindosCustomGlyph.GUN -> {
                drawRoundRect(tint, topLeft = Offset(w * 0.18f, h * 0.30f), size = Size(w * 0.66f, h * 0.18f), cornerRadius = CornerRadius(w * 0.04f))
                drawRoundRect(tint, topLeft = Offset(w * 0.22f, h * 0.44f), size = Size(w * 0.18f, h * 0.34f), cornerRadius = CornerRadius(w * 0.04f))
                drawLine(tint, Offset(w * 0.72f, h * 0.25f), Offset(w * 0.72f, h * 0.32f), strokeWidth = stroke, cap = StrokeCap.Round)
            }
            WindosCustomGlyph.MOUSE_LEFT -> {
                drawRoundRect(tint, topLeft = Offset(w * 0.26f, h * 0.16f), size = Size(w * 0.48f, h * 0.68f), cornerRadius = CornerRadius(w * 0.24f), style = Stroke(width = stroke))
                drawRoundRect(tint, topLeft = Offset(w * 0.29f, h * 0.19f), size = Size(w * 0.20f, h * 0.25f), cornerRadius = CornerRadius(w * 0.10f))
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.46f), strokeWidth = stroke * 0.8f)
                drawLine(tint, Offset(w * 0.26f, h * 0.46f), Offset(w * 0.74f, h * 0.46f), strokeWidth = stroke * 0.8f)
            }
            WindosCustomGlyph.MOUSE_RIGHT -> {
                drawRoundRect(tint, topLeft = Offset(w * 0.26f, h * 0.16f), size = Size(w * 0.48f, h * 0.68f), cornerRadius = CornerRadius(w * 0.24f), style = Stroke(width = stroke))
                drawRoundRect(tint, topLeft = Offset(w * 0.51f, h * 0.19f), size = Size(w * 0.20f, h * 0.25f), cornerRadius = CornerRadius(w * 0.10f))
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.46f), strokeWidth = stroke * 0.8f)
                drawLine(tint, Offset(w * 0.26f, h * 0.46f), Offset(w * 0.74f, h * 0.46f), strokeWidth = stroke * 0.8f)
            }
            WindosCustomGlyph.MACRO -> {
                val bolt = Path().apply {
                    moveTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.26f, h * 0.54f)
                    lineTo(w * 0.48f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.86f)
                    lineTo(w * 0.74f, h * 0.44f)
                    lineTo(w * 0.52f, h * 0.44f)
                    close()
                }
                drawPath(bolt, color = tint)
            }
            WindosCustomGlyph.CROWN -> {
                val crown = Path().apply {
                    moveTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.16f, h * 0.32f)
                    lineTo(w * 0.36f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.64f, h * 0.50f)
                    lineTo(w * 0.84f, h * 0.32f)
                    lineTo(w * 0.86f, h * 0.74f)
                    close()
                }
                drawPath(crown, color = tint)
            }
        }
    }
}
