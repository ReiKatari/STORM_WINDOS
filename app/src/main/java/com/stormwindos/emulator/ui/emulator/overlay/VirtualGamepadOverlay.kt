package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.SystemOverlayProfile
import ru.stormgames.windos.NativeCore
import kotlin.math.roundToInt

private fun resolveEffectivePreset(system: ConsoleSystem, presetKey: String): OverlayLayoutPreset {
    val parsed = OverlayLayoutPreset.fromKey(presetKey)
    if (parsed != OverlayLayoutPreset.CUSTOM) return parsed
    return when (system) {
        ConsoleSystem.TANDY_VIS -> OverlayLayoutPreset.TANDY_VIS_REMOTE
        ConsoleSystem.FORTE_VFX1 -> OverlayLayoutPreset.FORTE_VFX1_PUCK
        ConsoleSystem.DAEWOO_ZEMMIX -> OverlayLayoutPreset.ZEMMIX_CONSOLE
        ConsoleSystem.SPECTRAVIDEO_SV318, ConsoleSystem.SPECTRAVIDEO_SV328 -> OverlayLayoutPreset.SVI_JOYSTICK
        ConsoleSystem.ISKRA_1030, ConsoleSystem.POISK, ConsoleSystem.ELEKTRONIKA_MS1502 -> OverlayLayoutPreset.SOVIET_CYRILLIC
        ConsoleSystem.WINDOWS_NT, ConsoleSystem.WINDOWS_2000, ConsoleSystem.WINDOWS_XP, ConsoleSystem.IBM_OS2 -> OverlayLayoutPreset.WORKSTATION_NT
        ConsoleSystem.WINDOWS_3X, ConsoleSystem.WINDOWS_9X -> OverlayLayoutPreset.WINDOWS_MOUSE
        ConsoleSystem.MSX, ConsoleSystem.MSX2, ConsoleSystem.MSX2_PLUS, ConsoleSystem.MSX_TURBO_R -> OverlayLayoutPreset.MSX_COMPUTER
        else -> OverlayLayoutPreset.PC_GAMEPAD
    }
}

/**
 * Unified 21-System Touch Overlay + Trackpad Mouse + CyberPuck / VIS Remote / Workstation / Cyrillic Keyboard.
 */
@Composable
fun VirtualGamepadOverlay(
    system: ConsoleSystem,
    profile: SystemOverlayProfile,
    isLandscape: Boolean,
    showVirtualKeyboard: Boolean,
    touchMouseEnabled: Boolean,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onGamepadMaskChanged: (Int) -> Unit,
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onSendMouseDelta: (dx: Int, dy: Int, buttonsMask: Int) -> Unit,
    onOpenMenu: () -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onSendSpecialKey: (Int) -> Unit = {},
    onResetVrHead: () -> Unit = {},
    onToggleVrMode: () -> Unit = {},
    onSwapDisk: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (!profile.showVirtualControls && !showVirtualKeyboard && !touchMouseEnabled) {
        return
    }

    val layout = if (isLandscape) profile.landscapeLayout else profile.portraitLayout
    val buttonStyle = remember(profile.buttonStyle) { ButtonThemeManager.resolve(profile.buttonStyle) }
    val activePreset = remember(system, profile.layoutPreset) { resolveEffectivePreset(system, profile.layoutPreset) }
    val accent = buttonStyle.glow
    val alpha = profile.overlayAlpha.coerceIn(0.2f, 1.0f)

    var mask by remember { mutableIntStateOf(0) }
    fun setBit(bit: Int, down: Boolean) {
        val next = if (down) (mask or bit) else (mask and bit.inv())
        if (next != mask) {
            mask = next
            onGamepadMaskChanged(next)
        }
    }

    var mouseButtons by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Interactive Trackpad Mouse Surface when touch mouse mode is active
        if (touchMouseEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(system, profile.mouseSensitivity) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val sens = profile.mouseSensitivity
                            onSendMouseDelta(
                                (dragAmount.x * sens).roundToInt(),
                                (dragAmount.y * sens).roundToInt(),
                                mouseButtons,
                            )
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                onSendMouseDelta(0, 0, NativeCore.MOUSE_LEFT)
                                onSendMouseDelta(0, 0, 0)
                            },
                            onDoubleTap = {
                                onSendMouseDelta(0, 0, NativeCore.MOUSE_LEFT)
                                onSendMouseDelta(0, 0, 0)
                                onSendMouseDelta(0, 0, NativeCore.MOUSE_LEFT)
                                onSendMouseDelta(0, 0, 0)
                            },
                        )
                    },
            )
        }

        if (profile.showVirtualControls) {
            // Top Quick Action Pills
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .alpha(alpha),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverlayQuickIconPill(
                    icon = Icons.Default.Menu,
                    label = stringResource(R.string.qbtn_menu),
                    style = buttonStyle,
                    onClick = onOpenMenu,
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Save,
                    label = stringResource(R.string.save),
                    style = buttonStyle,
                    onClick = onQuickSave,
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Upload,
                    label = stringResource(R.string.load),
                    style = buttonStyle,
                    onClick = onQuickLoad,
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Mouse,
                    label = if (touchMouseEnabled) "M:ON" else "M",
                    style = buttonStyle,
                    highlighted = touchMouseEnabled,
                    onClick = onToggleMouse,
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Keyboard,
                    label = if (showVirtualKeyboard) "KB:ON" else "KB",
                    style = buttonStyle,
                    highlighted = showVirtualKeyboard,
                    onClick = onToggleKeyboard,
                )
            }

            if (!showVirtualKeyboard) {
                // D-Pad (Left)
                val dpadSizeDp = (132f * profile.overlayScale).dp
                val dpadPx = with(density) { dpadSizeDp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (layout.dpadPos.xFraction * maxW - dpadPx / 2f).roundToInt(),
                                (layout.dpadPos.yFraction * maxH - dpadPx / 2f).roundToInt(),
                            )
                        }
                        .size(dpadSizeDp)
                        .alpha(alpha),
                ) {
                    PcDPadWidget(
                        style = buttonStyle,
                        onDirection = { u, d, l, r ->
                            val dirMask = (if (u) NativeCore.KEY_UP else 0) or
                                (if (d) NativeCore.KEY_DOWN else 0) or
                                (if (l) NativeCore.KEY_LEFT else 0) or
                                (if (r) NativeCore.KEY_RIGHT else 0)
                            val clr = (NativeCore.KEY_UP or NativeCore.KEY_DOWN or NativeCore.KEY_LEFT or NativeCore.KEY_RIGHT).inv()
                            val next = (mask and clr) or dirMask
                            if (next != mask) {
                                mask = next
                                onGamepadMaskChanged(next)
                            }
                        },
                    )
                }

                // Right Action Cluster tailored per OverlayLayoutPreset
                val clusterSizeDp = (152f * profile.overlayScale).dp
                val clusterPx = with(density) { clusterSizeDp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (layout.abxyPos.xFraction * maxW - clusterPx / 2f).roundToInt(),
                                (layout.abxyPos.yFraction * maxH - clusterPx / 2f).roundToInt(),
                            )
                        }
                        .size(clusterSizeDp)
                        .alpha(alpha),
                ) {
                    when (activePreset) {
                        OverlayLayoutPreset.TANDY_VIS_REMOTE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("A", buttonStyle.btnATop, 58) { setBit(NativeCore.KEY_A, it) }
                                    HoldActionButton("B", buttonStyle.btnBTop, 58) { setBit(NativeCore.KEY_B, it) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HoldActionButton("C", Color(0xFFF59E0B), 44) { setBit(NativeCore.KEY_X, it) }
                                    HoldActionButton("PLAY", Color(0xFF22C55E), 44) { setBit(NativeCore.KEY_START, it) }
                                    HoldActionButton("MENU", Color(0xFF38BDF8), 44) { setBit(NativeCore.KEY_SELECT, it) }
                                }
                            }
                        }

                        OverlayLayoutPreset.FORTE_VFX1_PUCK -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("FIRE", buttonStyle.btnATop, 60) {
                                        setBit(NativeCore.KEY_A, it)
                                        mouseButtons = if (it) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                    HoldActionButton("BTN2", buttonStyle.btnBTop, 58) {
                                        setBit(NativeCore.KEY_B, it)
                                        mouseButtons = if (it) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HoldActionButton("BTN3", Color(0xFF8B5CF6), 44) { setBit(NativeCore.KEY_X, it) }
                                    TapActionButton("VR", Color(0xFF00E5FF), 44, onToggleVrMode)
                                    TapActionButton("RST", Color(0xFF22C55E), 44, onResetVrHead)
                                }
                            }
                        }

                        OverlayLayoutPreset.WORKSTATION_NT -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("LMB", buttonStyle.btnATop, 62) { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                    HoldActionButton("RMB", buttonStyle.btnBTop, 62) { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TapActionButton("WIN", Color(0xFF8B5CF6), 48) { onSendSpecialKey(3) }
                                    TapActionButton("CAD", Color(0xFFEF4444), 48) { onSendSpecialKey(1) }
                                    TapActionButton("DSK", Color(0xFF22C55E), 48, onSwapDisk)
                                }
                            }
                        }

                        OverlayLayoutPreset.WINDOWS_MOUSE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("LMB", buttonStyle.btnATop, 62) { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                    HoldActionButton("RMB", buttonStyle.btnBTop, 62) { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("WIN", Color(0xFF8B5CF6), 50) { down ->
                                        onSendRetroKey(NativeCore.RETROK_LSUPER, down, 0)
                                    }
                                    HoldActionButton("ENT", Color(0xFF22C55E), 50) { down ->
                                        onSendRetroKey(NativeCore.RETROK_RETURN, down, 13)
                                    }
                                }
                            }
                        }

                        OverlayLayoutPreset.ZEMMIX_CONSOLE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    HoldActionButton("TRG1", buttonStyle.btnATop, 62) { setBit(NativeCore.KEY_A, it) }
                                    HoldActionButton("TRG2", buttonStyle.btnBTop, 62) { setBit(NativeCore.KEY_B, it) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("SEL", Color(0xFF38BDF8), 48) { setBit(NativeCore.KEY_SELECT, it) }
                                    HoldActionButton("PAU", Color(0xFF22C55E), 48) { setBit(NativeCore.KEY_START, it) }
                                }
                            }
                        }

                        OverlayLayoutPreset.SVI_JOYSTICK -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    HoldActionButton("FIR1", buttonStyle.btnATop, 62) { setBit(NativeCore.KEY_A, it) }
                                    HoldActionButton("FIR2", buttonStyle.btnBTop, 62) { setBit(NativeCore.KEY_B, it) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("SPC", Color(0xFF06B6D4), 48) { onSendRetroKey(NativeCore.RETROK_SPACE, it, 32) }
                                    HoldActionButton("RUN", Color(0xFF22C55E), 48) { onSendRetroKey(NativeCore.RETROK_RETURN, it, 13) }
                                }
                            }
                        }

                        OverlayLayoutPreset.MSX_COMPUTER -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    HoldActionButton("TRG A", buttonStyle.btnATop, 62) { setBit(NativeCore.KEY_A, it) }
                                    HoldActionButton("TRG B", buttonStyle.btnBTop, 62) { setBit(NativeCore.KEY_B, it) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("SPC", Color(0xFF06B6D4), 50) { onSendRetroKey(NativeCore.RETROK_SPACE, it, 32) }
                                    HoldActionButton("RET", Color(0xFF22C55E), 50) { onSendRetroKey(NativeCore.RETROK_RETURN, it, 13) }
                                }
                            }
                        }

                        OverlayLayoutPreset.SOVIET_CYRILLIC -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HoldActionButton("A", buttonStyle.btnATop, 60) { setBit(NativeCore.KEY_A, it) }
                                    HoldActionButton("B", buttonStyle.btnBTop, 60) { setBit(NativeCore.KEY_B, it) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("ПРОБ", Color(0xFF06B6D4), 50) { onSendRetroKey(NativeCore.RETROK_SPACE, it, 32) }
                                    HoldActionButton("ВВОД", Color(0xFF22C55E), 50) { onSendRetroKey(NativeCore.RETROK_RETURN, it, 13) }
                                }
                            }
                        }

                        OverlayLayoutPreset.COMPACT_MINIMAL -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HoldActionButton("B", buttonStyle.btnBTop, 56, Modifier.align(Alignment.CenterStart)) { setBit(NativeCore.KEY_B, it) }
                                HoldActionButton("A", buttonStyle.btnATop, 60, Modifier.align(Alignment.CenterEnd)) { setBit(NativeCore.KEY_A, it) }
                            }
                        }

                        else -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                HoldActionButton("Y", Color(0xFFF59E0B), 52, Modifier.align(Alignment.TopCenter)) { setBit(NativeCore.KEY_Y, it) }
                                HoldActionButton("X", Color(0xFF3B82F6), 52, Modifier.align(Alignment.CenterStart)) { setBit(NativeCore.KEY_X, it) }
                                HoldActionButton("B", buttonStyle.btnBTop, 52, Modifier.align(Alignment.CenterEnd)) { setBit(NativeCore.KEY_B, it) }
                                HoldActionButton("A", buttonStyle.btnATop, 52, Modifier.align(Alignment.BottomCenter)) { setBit(NativeCore.KEY_A, it) }
                            }
                        }
                    }
                }

                // Bottom System Keys Strip
                if (profile.showQuickKeysBar && activePreset != OverlayLayoutPreset.COMPACT_MINIMAL) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .alpha(alpha),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        when (activePreset) {
                            OverlayLayoutPreset.WORKSTATION_NT -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                TapQuickKeyChip("ALT+TAB", accent) { onSendSpecialKey(2) }
                                TapQuickKeyChip("WIN", accent) { onSendSpecialKey(3) }
                                TapQuickKeyChip("C+A+DEL", Color(0xFFEF4444)) { onSendSpecialKey(1) }
                                TapQuickKeyChip("DISK", Color(0xFF22C55E), onSwapDisk)
                            }
                            OverlayLayoutPreset.FORTE_VFX1_PUCK -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                HoldQuickKeyChip("TAB", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                                TapQuickKeyChip("VR", Color(0xFF00E5FF), onToggleVrMode)
                                TapQuickKeyChip("HEAD RST", Color(0xFF22C55E), onResetVrHead)
                                HoldQuickKeyChip("ENTER", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                            }
                            OverlayLayoutPreset.TANDY_VIS_REMOTE -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                HoldQuickKeyChip("TAB", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                                TapQuickKeyChip("DISK", Color(0xFFF59E0B), onSwapDisk)
                                HoldQuickKeyChip("SPACE", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                                HoldQuickKeyChip("ENTER", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                            }
                            OverlayLayoutPreset.SOVIET_CYRILLIC -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                HoldQuickKeyChip("ТАБ", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                                HoldQuickKeyChip("АР2", NativeCore.RETROK_LCTRL, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("РУС/ЛАТ", NativeCore.RETROK_LALT, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("ПРОБ", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                                HoldQuickKeyChip("ВВОД", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                            }
                            OverlayLayoutPreset.ZEMMIX_CONSOLE, OverlayLayoutPreset.SVI_JOYSTICK, OverlayLayoutPreset.MSX_COMPUTER -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                HoldQuickKeyChip("GRAPH", NativeCore.RETROK_LALT, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("STOP", NativeCore.RETROK_F1, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("SPACE", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                                HoldQuickKeyChip("ENTER", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                            }
                            else -> {
                                HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                                HoldQuickKeyChip("TAB", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                                HoldQuickKeyChip("CTRL", NativeCore.RETROK_LCTRL, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("F1", NativeCore.RETROK_F1, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("SPACE", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                                HoldQuickKeyChip("ENTER", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                            }
                        }
                    }
                }
            }
        }

        // Toggleable On-Screen Retro QWERTY / Cyrillic / MSX Keyboard
        if (showVirtualKeyboard) {
            VirtualKeyboardOverlay(
                system = system,
                onSendRetroKey = onSendRetroKey,
                onSendSpecialKey = onSendSpecialKey,
                onClose = onToggleKeyboard,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun OverlayQuickIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    style: WindosButtonStyle,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val borderCol = if (highlighted) Color(0xFF22C55E) else style.glow.copy(alpha = 0.65f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(style.pillBg.copy(alpha = 0.85f))
            .border(1.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, tint = style.labelColor, modifier = Modifier.size(15.dp))
        Text(label, color = style.labelColor, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PcDPadWidget(
    style: WindosButtonStyle,
    onDirection: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(style.dpadBgTop.copy(alpha = 0.82f), style.dpadBgBottom.copy(alpha = 0.82f))))
            .border(1.5.dp, style.dpadBorder.copy(alpha = 0.7f), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val pressed = ev.changes.firstOrNull { it.pressed }
                        if (pressed != null) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = pressed.position.x - cx
                            val dy = pressed.position.y - cy
                            val dead = size.width * 0.14f
                            onDirection(dy < -dead, dy > dead, dx < -dead, dx > dead)
                        } else {
                            onDirection(false, false, false, false)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize().padding(14.dp),
        ) {
            Text("▲", color = style.labelColor.copy(alpha = 0.85f), fontSize = 14.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("◀", color = style.labelColor.copy(alpha = 0.85f), fontSize = 14.sp)
                Text("▶", color = style.labelColor.copy(alpha = 0.85f), fontSize = 14.sp)
            }
            Text("▼", color = style.labelColor.copy(alpha = 0.85f), fontSize = 14.sp)
        }
    }
}

@Composable
private fun HoldActionButton(
    label: String,
    accent: Color,
    sizeDp: Int,
    modifier: Modifier = Modifier,
    onPressChange: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (pressed) accent.copy(alpha = 0.82f) else Color(0xAA18142C))
            .border(1.5.dp, accent.copy(alpha = 0.88f), CircleShape)
            .pointerInput(label) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val isDown = ev.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            onPressChange(isDown)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = if (label.length > 3) 10.sp else 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TapActionButton(
    label: String,
    accent: Color,
    sizeDp: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xAA18142C))
            .border(1.5.dp, accent.copy(alpha = 0.88f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HoldQuickKeyChip(
    label: String,
    retroKey: Int,
    unicodeChar: Int,
    accent: Color,
    onSendRetroKey: (Int, Boolean, Int) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (pressed) accent else Color(0xBB141026))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .pointerInput(retroKey, label) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val isDown = ev.changes.any { it.pressed }
                        if (isDown != pressed) {
                            pressed = isDown
                            onSendRetroKey(retroKey, isDown, unicodeChar)
                        }
                    }
                }
            }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun TapQuickKeyChip(
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xBB141026))
            .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
