package com.stormwindos.emulator.ui.settings

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.SwapHoriz
import com.stormwindos.emulator.model.GamepadAxisBinding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormwindos.emulator.ui.emulator.overlay.WindosButtonStyle
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.watermelon
import ru.stormgames.windos.NativeCore

enum class WindosPhysicalAction(
    val prefKey: String,
    val coreKeyMask: Int,
    val defaultKeyCode: Int,
    val isHotkey: Boolean = false,
) {
    UP("key_bind_up", NativeCore.KEY_UP, KeyEvent.KEYCODE_DPAD_UP),
    DOWN("key_bind_down", NativeCore.KEY_DOWN, KeyEvent.KEYCODE_DPAD_DOWN),
    LEFT("key_bind_left", NativeCore.KEY_LEFT, KeyEvent.KEYCODE_DPAD_LEFT),
    RIGHT("key_bind_right", NativeCore.KEY_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT),
    A("key_bind_a", NativeCore.KEY_A, KeyEvent.KEYCODE_BUTTON_A),
    B("key_bind_b", NativeCore.KEY_B, KeyEvent.KEYCODE_BUTTON_B),
    X("key_bind_x", NativeCore.KEY_X, KeyEvent.KEYCODE_BUTTON_X),
    Y("key_bind_y", NativeCore.KEY_Y, KeyEvent.KEYCODE_BUTTON_Y),
    L("key_bind_l", NativeCore.KEY_L, KeyEvent.KEYCODE_BUTTON_L1),
    R("key_bind_r", NativeCore.KEY_R, KeyEvent.KEYCODE_BUTTON_R1),
    START("key_bind_start", NativeCore.KEY_START, KeyEvent.KEYCODE_BUTTON_START),
    SELECT("key_bind_select", NativeCore.KEY_SELECT, KeyEvent.KEYCODE_BUTTON_SELECT),
    MOUSE_LEFT("key_bind_lmb", 0, KeyEvent.KEYCODE_BUTTON_L2, isHotkey = true),
    MOUSE_RIGHT("key_bind_rmb", 0, KeyEvent.KEYCODE_BUTTON_R2, isHotkey = true),
    TOGGLE_KEYBOARD("key_bind_kbd", 0, KeyEvent.KEYCODE_BUTTON_THUMBL, isHotkey = true),
    TOGGLE_MOUSE("key_bind_mouse", 0, KeyEvent.KEYCODE_BUTTON_THUMBR, isHotkey = true),
    QUICK_SAVE("key_bind_qsave", 0, KeyEvent.KEYCODE_F5, isHotkey = true),
    QUICK_LOAD("key_bind_qload", 0, KeyEvent.KEYCODE_F9, isHotkey = true),
    FAST_FORWARD("key_bind_ff", 0, KeyEvent.KEYCODE_TAB, isHotkey = true),
    HOLD_FAST_FORWARD("key_bind_ff_hold", 0, KeyEvent.KEYCODE_F6, isHotkey = true),
    REWIND("key_bind_rewind", 0, KeyEvent.KEYCODE_F7, isHotkey = true),
    SCREENSHOT("key_bind_screenshot", 0, KeyEvent.KEYCODE_F8, isHotkey = true),
    DISK_SWAP("key_bind_disk_swap", 0, KeyEvent.KEYCODE_F11, isHotkey = true),
    OPEN_MENU("key_bind_open_menu", 0, KeyEvent.KEYCODE_F12, isHotkey = true),
    PAUSE_MENU("key_bind_menu", 0, KeyEvent.KEYCODE_BUTTON_MODE, isHotkey = true),
}

object WindosInputPrefs {
    private fun keyFor(action: WindosPhysicalAction, port: Int): String =
        if (port == 1) "p2_${action.prefKey}" else action.prefKey

    private fun defaultFor(action: WindosPhysicalAction, port: Int): Int =
        if (port == 1 && action.isHotkey) 0 else action.defaultKeyCode

    fun getKeyCode(context: Context, action: WindosPhysicalAction, port: Int = 0): Int {
        val sp = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        return sp.getInt(keyFor(action, port), defaultFor(action, port))
    }

    fun setKeyCode(context: Context, action: WindosPhysicalAction, keyCode: Int, port: Int = 0) {
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            .edit()
            .putInt(keyFor(action, port), keyCode)
            .apply()
    }

    fun clearKeyCode(context: Context, action: WindosPhysicalAction, port: Int = 0) {
        setKeyCode(context, action, 0, port)
    }

    fun resetDefaults(context: Context, port: Int = 0) {
        val edit = PreferenceManager.getDefaultSharedPreferences(context.applicationContext).edit()
        WindosPhysicalAction.entries.forEach { edit.putInt(keyFor(it, port), defaultFor(it, port)) }
        edit.apply()
    }

    fun clearAll(context: Context, port: Int = 0) {
        val edit = PreferenceManager.getDefaultSharedPreferences(context.applicationContext).edit()
        WindosPhysicalAction.entries.forEach { edit.putInt(keyFor(it, port), 0) }
        edit.apply()
    }

    fun listConnectedGamepads(): List<InputDevice> = runCatching {
        InputDevice.getDeviceIds().toList().mapNotNull { id ->
            val d = InputDevice.getDevice(id) ?: return@mapNotNull null
            if (d.isVirtual) return@mapNotNull null
            val src = d.sources
            val isPad = ((src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) ||
                ((src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
            if (isPad && d.hasKeys(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_DPAD_UP).any { it }) {
                d
            } else {
                null
            }
        }
    }.getOrDefault(emptyList())
}

private val CONSOLE_ACTIONS = WindosPhysicalAction.entries.filter { !it.isHotkey }
private val HOTKEY_ACTIONS = WindosPhysicalAction.entries.filter { it.isHotkey }

@Composable
fun PhysicalInputSetupContent(
    activePort: Int = 0,
    onPortChange: (Int) -> Unit = {},
    awaitingAction: WindosPhysicalAction?,
    onStartBind: (WindosPhysicalAction) -> Unit,
    onCancelBind: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val activeStyle = remember {
        ButtonThemeManager.resolve(WindosPrefs.getOverlayProfile(ConsoleSystem.MS_DOS).buttonStyle)
    }
    val p1Accent = Color(0xFF00E5FF)
    val p2Accent = Color(0xFF10B981)
    val portAccent = if (activePort == 1) p2Accent else p1Accent
    val swapPlayers = WindosPrefs.swapPlayersState.value
    val connectedPads = remember(refreshTick, awaitingAction) { WindosInputPrefs.listConnectedGamepads() }

    val mappedCount = remember(refreshTick, awaitingAction, activePort) {
        WindosPhysicalAction.entries.count { WindosInputPrefs.getKeyCode(context, it, activePort) != 0 }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Player 1 (Cyan) / Player 2 (Emerald) Port Selector + 1P <-> 2P Swap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(0, stringResource(R.string.player_1_label), p1Accent),
                Triple(1, stringResource(R.string.player_2_label), p2Accent),
            ).forEach { (portIdx, label, accent) ->
                val selected = activePort == portIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) accent.copy(alpha = 0.22f) else colors.surface2)
                        .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else colors.line, RoundedCornerShape(11.dp))
                        .clickable { onPortChange(portIdx) }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) accent else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (swapPlayers) colors.greenDim else colors.surface2)
                    .border(1.dp, if (swapPlayers) colors.green else colors.line, RoundedCornerShape(11.dp))
                    .clickable { WindosPrefs.setSwapPlayers(!swapPlayers) }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.swap_players_btn), tint = if (swapPlayers) colors.green else colors.text2, modifier = Modifier.size(16.dp))
                    Text("1P<->2P", color = if (swapPlayers) colors.green else colors.text, fontFamily = SpaceGrotesk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Live Connected BT/USB Controllers Card
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2)
                .border(1.dp, portAccent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
                .clickable { refreshTick++ }
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = portAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.connected_controllers_label)}: ${connectedPads.size}",
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (connectedPads.isNotEmpty()) {
                    val names = connectedPads.mapIndexed { idx, d ->
                        val assigned = if (swapPlayers) (1 - idx.coerceAtMost(1)) else idx.coerceAtMost(1)
                        "P${assigned + 1}: ${d.name}"
                    }.joinToString(" | ")
                    Text(names, color = portAccent, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (awaitingAction != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.greenDim)
                    .border(1.5.dp, colors.green, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                ConsoleButtonCap3D(
                    action = awaitingAction,
                    style = activeStyle,
                    size = 38.dp,
                    isHighlighted = true,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${actionLabel(awaitingAction)}: ${stringResource(R.string.input_press_any)}",
                        color = colors.green,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.input_waiting_sub),
                        color = colors.text2,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable(onClick = onCancelBind)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.cancel), color = colors.text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        InputSummaryCard3D(
            mappedCount = mappedCount,
            totalCount = WindosPhysicalAction.entries.size,
            style = activeStyle,
            onAutoMap = {
                WindosInputPrefs.resetDefaults(context, activePort)
                refreshTick++
            },
            onClearAll = {
                WindosInputPrefs.clearAll(context, activePort)
                refreshTick++
            },
        )

        InputSectionHeader(
            title = stringResource(R.string.input_group_console),
            icon = Icons.Filled.SportsEsports,
            accent = portAccent,
        )
        CONSOLE_ACTIONS.forEach { action ->
            val keyCode = remember(refreshTick, awaitingAction, activePort) { WindosInputPrefs.getKeyCode(context, action, activePort) }
            InputRow3D(
                action = action,
                keyCode = keyCode,
                style = activeStyle,
                isBeingConfigured = awaitingAction == action,
                onClick = { onStartBind(action) },
                onClearClick = {
                    WindosInputPrefs.clearKeyCode(context, action, activePort)
                    refreshTick++
                },
            )
        }

        Spacer(Modifier.height(4.dp))

        InputSectionHeader(
            title = stringResource(R.string.input_group_hotkeys),
            icon = Icons.Filled.Bolt,
            accent = portAccent,
        )
        HOTKEY_ACTIONS.forEach { action ->
            val keyCode = remember(refreshTick, awaitingAction, activePort) { WindosInputPrefs.getKeyCode(context, action, activePort) }
            InputRow3D(
                action = action,
                keyCode = keyCode,
                style = activeStyle,
                isBeingConfigured = awaitingAction == action,
                onClick = { onStartBind(action) },
                onClearClick = {
                    WindosInputPrefs.clearKeyCode(context, action, activePort)
                    refreshTick++
                },
            )
        }
    }
}

@Composable
private fun InputSummaryCard3D(
    mappedCount: Int,
    totalCount: Int,
    style: WindosButtonStyle,
    onAutoMap: () -> Unit,
    onClearAll: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.14f))
            .padding(bottom = 3.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(colors.surface2, colors.surface)))
                .border(1.2.dp, style.glow.copy(alpha = 0.45f), shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Mini3DCap("A", style.btnATop to style.btnABottom, style.glow)
                    Mini3DCap("B", style.btnBTop to style.btnBBottom, style.glow)
                    Mini3DCap("X", style.shoulderTop to style.shoulderBottom, style.glow)
                    Mini3DCap("Y", style.shoulderTop to style.shoulderBottom, style.glow)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ctrl_gamepad),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.input_mapped_count_fmt, mappedCount, totalCount),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Elevated3DActionButton(
                    label = stringResource(R.string.input_auto_map),
                    icon = Icons.Filled.AutoFixHigh,
                    accent = colors.green,
                    onClick = onAutoMap,
                    modifier = Modifier.weight(1f),
                )
                Elevated3DActionButton(
                    label = stringResource(R.string.input_clear_all),
                    icon = Icons.Filled.DeleteOutline,
                    accent = colors.red,
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Elevated3DActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = if (colors.isDark) 0.25f else 0.16f))
            .padding(bottom = 2.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), colors.surface2)))
                .border(1.1.dp, accent.copy(alpha = 0.55f), shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Mini3DCap(
    letter: String,
    capColors: Pair<Color, Color>,
    borderGlow: Color,
) {
    val labelColor = if (capColors.first.luminance() > 0.62f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(capColors.second.copy(alpha = 0.78f))
            .padding(bottom = 1.5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(capColors.first, capColors.second)))
                .border(1.2.dp, borderGlow.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.75f)
                    .fillMaxHeight(0.42f)
                    .padding(top = 1.5.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent))),
            )
            Text(
                text = letter,
                color = labelColor,
                fontFamily = SpaceGrotesk,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
private fun InputSectionHeader(
    title: String,
    icon: ImageVector,
    accent: Color,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        }
        Text(
            text = title,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent))),
        )
    }
}

private data class CapSpec(
    val colors: Pair<Color, Color>,
    val shape: Shape,
    val textLabel: String?,
    val icon: ImageVector?,
    val isFace: Boolean = false,
)

@Composable
private fun ConsoleButtonCap3D(
    action: WindosPhysicalAction,
    style: WindosButtonStyle,
    size: Dp,
    isHighlighted: Boolean = false,
) {
    val colors = watermelon
    val neutralTop = if (colors.isDark) Color(0xFF334155) else Color(0xFFE2E8F0)
    val neutralBot = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFCBD5E1)
    val shoulderTop = style.shoulderTop
    val shoulderBot = style.shoulderBottom

    val spec = when (action) {
        WindosPhysicalAction.A -> CapSpec(style.btnATop to style.btnABottom, CircleShape, "A", null, isFace = true)
        WindosPhysicalAction.B -> CapSpec(style.btnBTop to style.btnBBottom, CircleShape, "B", null, isFace = true)
        WindosPhysicalAction.X -> CapSpec(style.btnATop to style.btnABottom, CircleShape, "X", null, isFace = true)
        WindosPhysicalAction.Y -> CapSpec(style.btnBTop to style.btnBBottom, CircleShape, "Y", null, isFace = true)
        WindosPhysicalAction.UP -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), null, Icons.Filled.KeyboardArrowUp)
        WindosPhysicalAction.DOWN -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), null, Icons.Filled.KeyboardArrowDown)
        WindosPhysicalAction.LEFT -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), null, Icons.Filled.KeyboardArrowLeft)
        WindosPhysicalAction.RIGHT -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), null, Icons.Filled.KeyboardArrowRight)
        WindosPhysicalAction.L -> CapSpec(shoulderTop to shoulderBot, RoundedCornerShape(10.dp), "L", null)
        WindosPhysicalAction.R -> CapSpec(shoulderTop to shoulderBot, RoundedCornerShape(10.dp), "R", null)
        WindosPhysicalAction.START -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), "ST", null)
        WindosPhysicalAction.SELECT -> CapSpec(neutralTop to neutralBot, RoundedCornerShape(10.dp), "SE", null)
        WindosPhysicalAction.MOUSE_LEFT -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), "LMB", null)
        WindosPhysicalAction.MOUSE_RIGHT -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), "RMB", null)
        WindosPhysicalAction.TOGGLE_KEYBOARD -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.Keyboard)
        WindosPhysicalAction.TOGGLE_MOUSE -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.Mouse)
        WindosPhysicalAction.QUICK_SAVE -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.Save)
        WindosPhysicalAction.QUICK_LOAD -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.FolderOpen)
        WindosPhysicalAction.FAST_FORWARD -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.FastForward)
        WindosPhysicalAction.HOLD_FAST_FORWARD -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), "FF+", null)
        WindosPhysicalAction.REWIND -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.FastRewind)
        WindosPhysicalAction.SCREENSHOT -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.CameraAlt)
        WindosPhysicalAction.DISK_SWAP -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.Album)
        WindosPhysicalAction.OPEN_MENU,
        WindosPhysicalAction.PAUSE_MENU -> CapSpec(colors.surface3 to colors.surface2, RoundedCornerShape(11.dp), null, Icons.Filled.Menu)
    }

    val isConsole = !action.isHotkey
    val rimColor = when {
        isHighlighted -> colors.green
        spec.isFace -> style.glow.copy(alpha = 0.88f)
        isConsole -> style.glow.copy(alpha = 0.50f)
        else -> colors.green.copy(alpha = 0.45f)
    }
    val fgColor = when {
        spec.isFace || isConsole -> if (spec.colors.first.luminance() > 0.62f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
        else -> colors.green
    }

    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        if (spec.isFace || isHighlighted) {
            val glowColor = if (isHighlighted) colors.green else style.glow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(listOf(glowColor.copy(alpha = 0.34f), Color.Transparent)), spec.shape),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(spec.shape)
                .background(spec.colors.second.copy(alpha = 0.85f))
                .padding(bottom = 2.5.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(spec.shape)
                    .background(Brush.verticalGradient(listOf(spec.colors.first, spec.colors.second)))
                    .border(if (isHighlighted) 1.8.dp else 1.2.dp, rimColor, spec.shape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.78f)
                        .fillMaxHeight(0.45f)
                        .padding(top = 2.dp)
                        .clip(spec.shape)
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.36f), Color.Transparent))),
                )
                if (spec.textLabel != null) {
                    Text(
                        text = spec.textLabel,
                        color = fgColor,
                        fontFamily = SpaceGrotesk,
                        fontSize = if (spec.textLabel.length > 2) 9.5.sp else if (spec.textLabel.length > 1) 11.5.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                } else if (spec.icon != null) {
                    Icon(spec.icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun InputRow3D(
    action: WindosPhysicalAction,
    keyCode: Int,
    style: WindosButtonStyle,
    isBeingConfigured: Boolean,
    onClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.38f else 0.10f))
            .padding(bottom = 2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        if (isBeingConfigured) listOf(colors.surface3, colors.surface2) else listOf(colors.surface2, colors.surface)
                    )
                )
                .border(
                    width = if (isBeingConfigured) 2.dp else 1.dp,
                    color = if (isBeingConfigured) colors.green else colors.line,
                    shape = shape,
                )
                .clickable(onClick = onClick)
                .padding(start = 12.dp, top = 10.dp, end = 10.dp, bottom = 10.dp),
        ) {
            ConsoleButtonCap3D(
                action = action,
                style = style,
                size = 42.dp,
                isHighlighted = isBeingConfigured,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = actionLabel(action),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (isBeingConfigured) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green, RoundedCornerShape(7.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.input_press_any),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                } else if (keyCode == 0) {
                    UnmappedDashedChip(stringResource(R.string.input_not_set))
                } else {
                    PhysicalKeycapChip3D(keyCode = keyCode)
                }
            }

            if (keyCode != 0 && !isBeingConfigured) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surface3.copy(alpha = 0.72f))
                        .border(1.dp, colors.line, CircleShape)
                        .clickable(onClick = onClearClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = null,
                        tint = colors.text,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UnmappedDashedChip(text: String) {
    val colors = watermelon
    val dashColor = colors.text2.copy(alpha = 0.55f)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(colors.surface.copy(alpha = 0.45f))
            .drawBehind {
                drawRoundRect(
                    color = dashColor,
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                    ),
                )
            }
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
    ) {
        Text(text = text, color = colors.text2, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun PhysicalKeycapChip3D(keyCode: Int) {
    val colors = watermelon
    val chipShape = RoundedCornerShape(7.dp)
    val (icon, label) = remember(keyCode) { formatKeyCodeChip(keyCode) }

    Box(
        modifier = Modifier
            .clip(chipShape)
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f))
            .padding(bottom = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(chipShape)
                .background(Brush.verticalGradient(listOf(colors.surface3, colors.surface2)))
                .border(1.dp, colors.green.copy(alpha = 0.42f), chipShape)
                .padding(horizontal = 8.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.green, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun formatKeyCodeChip(keyCode: Int): Pair<ImageVector, String> {
    if (GamepadAxisBinding.isAxis(keyCode)) {
        return Icons.Filled.Gamepad to GamepadAxisBinding.label(keyCode)
    }
    val raw = KeyEvent.keyCodeToString(keyCode)
    val isGamepad = raw.contains("BUTTON_") || raw.contains("DPAD_")
    val clean = raw
        .replace("KEYCODE_", "")
        .replace("BUTTON_", "")
        .replace("_", " ")
        .trim()
        .ifBlank { "#$keyCode" }
    val icon = if (isGamepad) Icons.Filled.Gamepad else Icons.Filled.Keyboard
    return icon to clean
}

@Composable
fun actionLabel(action: WindosPhysicalAction): String = when (action) {
    WindosPhysicalAction.UP -> stringResource(R.string.key_up)
    WindosPhysicalAction.DOWN -> stringResource(R.string.key_down)
    WindosPhysicalAction.LEFT -> stringResource(R.string.key_left)
    WindosPhysicalAction.RIGHT -> stringResource(R.string.key_right)
    WindosPhysicalAction.A -> stringResource(R.string.key_a)
    WindosPhysicalAction.B -> stringResource(R.string.key_b)
    WindosPhysicalAction.X -> stringResource(R.string.key_x_label)
    WindosPhysicalAction.Y -> stringResource(R.string.key_y_label)
    WindosPhysicalAction.L -> stringResource(R.string.key_l)
    WindosPhysicalAction.R -> stringResource(R.string.key_r)
    WindosPhysicalAction.START -> stringResource(R.string.key_start)
    WindosPhysicalAction.SELECT -> stringResource(R.string.key_select)
    WindosPhysicalAction.MOUSE_LEFT -> stringResource(R.string.key_mouse_left)
    WindosPhysicalAction.MOUSE_RIGHT -> stringResource(R.string.key_mouse_right)
    WindosPhysicalAction.TOGGLE_KEYBOARD -> stringResource(R.string.key_toggle_keyboard)
    WindosPhysicalAction.TOGGLE_MOUSE -> stringResource(R.string.key_toggle_mouse)
    WindosPhysicalAction.QUICK_SAVE -> stringResource(R.string.key_qsave)
    WindosPhysicalAction.QUICK_LOAD -> stringResource(R.string.key_qload)
    WindosPhysicalAction.FAST_FORWARD -> stringResource(R.string.pause_fast_forward)
    WindosPhysicalAction.HOLD_FAST_FORWARD -> stringResource(R.string.key_hold_fast_forward)
    WindosPhysicalAction.REWIND -> stringResource(R.string.qbtn_rewind)
    WindosPhysicalAction.SCREENSHOT -> stringResource(R.string.qbtn_screenshot)
    WindosPhysicalAction.DISK_SWAP -> stringResource(R.string.qbtn_disk)
    WindosPhysicalAction.OPEN_MENU -> stringResource(R.string.key_open_menu)
    WindosPhysicalAction.PAUSE_MENU -> stringResource(R.string.key_pause_menu)
}
