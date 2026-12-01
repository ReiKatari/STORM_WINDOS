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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.SystemOverlayProfile
import ru.stormgames.windos.NativeCore
import kotlin.math.roundToInt

/**
 * Unified PC / MSX / Windows Touch Overlay + Trackpad Mouse + Toggleable Retro Keyboard.
 * Authentic PC, MSX, and Windows hardware overlays with mapped D-Pad, A/B, keyboard and mouse inputs.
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
    modifier: Modifier = Modifier,
) {
    if (!profile.showVirtualControls && !showVirtualKeyboard && !touchMouseEnabled) {
        return
    }

    val layout = if (isLandscape) profile.landscapeLayout else profile.portraitLayout
    val accent = Color(system.accentHex)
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

        // Interactive Trackpad Mouse Surface when touch mouse mode is active (ideal for Windows 3x/9x & DOS mouse games)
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
                                mouseButtons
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
                            }
                        )
                    }
            )
        }

        if (profile.showVirtualControls) {
            // Top Quick Action Pills (Menu, Quick Save, Quick Load, Mouse Mode, Virtual Keyboard)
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
                    label = "MENU",
                    accent = accent,
                    onClick = onOpenMenu
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Save,
                    label = "SAVE",
                    accent = accent,
                    onClick = onQuickSave
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Upload,
                    label = "LOAD",
                    accent = accent,
                    onClick = onQuickLoad
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Mouse,
                    label = if (touchMouseEnabled) "MOUSE ON" else "MOUSE",
                    accent = if (touchMouseEnabled) Color(0xFF22C55E) else accent,
                    onClick = onToggleMouse
                )
                OverlayQuickIconPill(
                    icon = Icons.Default.Keyboard,
                    label = if (showVirtualKeyboard) "KB ON" else "KB",
                    accent = if (showVirtualKeyboard) Color(0xFF06B6D4) else accent,
                    onClick = onToggleKeyboard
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
                                (layout.dpadPos.yFraction * maxH - dpadPx / 2f).roundToInt()
                            )
                        }
                        .size(dpadSizeDp)
                        .alpha(alpha)
                ) {
                    PcDPadWidget(
                        accent = accent,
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
                        }
                    )
                }

                // Right Action Cluster (System-specific: MSX Triggers, DOS Gravis 4-Btn, or Win LMB/RMB)
                val clusterSizeDp = (146f * profile.overlayScale).dp
                val clusterPx = with(density) { clusterSizeDp.toPx() }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (layout.abxyPos.xFraction * maxW - clusterPx / 2f).roundToInt(),
                                (layout.abxyPos.yFraction * maxH - clusterPx / 2f).roundToInt()
                            )
                        }
                        .size(clusterSizeDp)
                        .alpha(alpha)
                ) {
                    if (system.isWindows) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HoldActionButton(
                                    label = "LMB",
                                    accent = accent,
                                    sizeDp = 62,
                                    onPressChange = { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                )
                                HoldActionButton(
                                    label = "RMB",
                                    accent = Color(0xFF0EA5E9),
                                    sizeDp = 62,
                                    onPressChange = { down ->
                                        mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                                        onSendMouseDelta(0, 0, mouseButtons)
                                    }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HoldActionButton(
                                    label = "WIN",
                                    accent = Color(0xFF8B5CF6),
                                    sizeDp = 50,
                                    onPressChange = { down -> onSendRetroKey(NativeCore.RETROK_LSUPER, down, 0) }
                                )
                                HoldActionButton(
                                    label = "ENT",
                                    accent = Color(0xFF22C55E),
                                    sizeDp = 50,
                                    onPressChange = { down -> onSendRetroKey(NativeCore.RETROK_RETURN, down, 13) }
                                )
                            }
                        }
                    } else if (system.isMsx) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                HoldActionButton(
                                    label = "TRG A",
                                    accent = accent,
                                    sizeDp = 62,
                                    onPressChange = { down -> setBit(NativeCore.KEY_A, down) }
                                )
                                HoldActionButton(
                                    label = "TRG B",
                                    accent = Color(0xFFF59E0B),
                                    sizeDp = 62,
                                    onPressChange = { down -> setBit(NativeCore.KEY_B, down) }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HoldActionButton(
                                    label = "SPC",
                                    accent = Color(0xFF06B6D4),
                                    sizeDp = 50,
                                    onPressChange = { down -> onSendRetroKey(NativeCore.RETROK_SPACE, down, 32) }
                                )
                                HoldActionButton(
                                    label = "RET",
                                    accent = Color(0xFF22C55E),
                                    sizeDp = 50,
                                    onPressChange = { down -> onSendRetroKey(NativeCore.RETROK_RETURN, down, 13) }
                                )
                            }
                        }
                    } else {
                        // MS-DOS 4-button Gravis/SideWinder Pad
                        Box(modifier = Modifier.fillMaxSize()) {
                            HoldActionButton("Y", Color(0xFFF59E0B), 52, Modifier.align(Alignment.TopCenter)) { setBit(NativeCore.KEY_Y, it) }
                            HoldActionButton("X", Color(0xFF3B82F6), 52, Modifier.align(Alignment.CenterStart)) { setBit(NativeCore.KEY_X, it) }
                            HoldActionButton("B", accent, 52, Modifier.align(Alignment.CenterEnd)) { setBit(NativeCore.KEY_B, it) }
                            HoldActionButton("A", Color(0xFF10B981), 52, Modifier.align(Alignment.BottomCenter)) { setBit(NativeCore.KEY_A, it) }
                        }
                    }
                }

                // Bottom System Keys Strip (ESC, TAB, SPACE, ENTER, F1, CTRL)
                if (profile.showQuickKeysBar) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                            .alpha(alpha),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HoldQuickKeyChip("ESC", NativeCore.RETROK_ESCAPE, 27, accent, onSendRetroKey)
                        HoldQuickKeyChip("TAB", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                        HoldQuickKeyChip(if (system.isMsx) "GRAPH" else "CTRL", NativeCore.RETROK_LCTRL, 0, accent, onSendRetroKey)
                        HoldQuickKeyChip(if (system.isMsx) "STOP" else "F1", if (system.isMsx) NativeCore.RETROK_F1 else NativeCore.RETROK_F1, 0, accent, onSendRetroKey)
                        HoldQuickKeyChip("SPACE", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                        HoldQuickKeyChip("ENTER", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
                    }
                }
            }
        }

        // Toggleable On-Screen Retro QWERTY / MSX Keyboard
        if (showVirtualKeyboard) {
            VirtualKeyboardOverlay(
                system = system,
                onSendRetroKey = onSendRetroKey,
                onClose = onToggleKeyboard,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OverlayQuickIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xCC141026))
            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(15.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PcDPadWidget(
    accent: Color,
    onDirection: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(Color(0x99141026))
            .border(1.5.dp, accent.copy(alpha = 0.5f), CircleShape)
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
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Text("▲", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("◀", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                Text("▶", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            }
            Text("▼", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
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
            .background(if (pressed) accent.copy(alpha = 0.78f) else Color(0xAA18142C))
            .border(1.5.dp, accent.copy(alpha = 0.85f), CircleShape)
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
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
            .pointerInput(retroKey) {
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
