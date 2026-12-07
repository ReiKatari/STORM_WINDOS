package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.stormwindos.emulator.model.RightStickMode
import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.ui.common.stormBottomSystemBarPadding
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import ru.stormgames.windos.NativeCore
import kotlin.math.hypot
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
 * Sleek translucent icon-only top bar shared across Standard & Per-Game Custom Overlays.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OverlayTopIconBar(
    buttonStyleKey: String,
    alpha: Float,
    touchMouseEnabled: Boolean,
    showVirtualKeyboard: Boolean,
    useCustomOverlay: Boolean,
    hasCustomProfile: Boolean,
    onOpenMenu: () -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onToggleMouse: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleOverlayMode: () -> Unit,
    onOpenProfileManager: () -> Unit,
    onEditCustomProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = remember(buttonStyleKey) { ButtonThemeManager.resolve(buttonStyleKey) }
    val safeAlpha = alpha.coerceIn(0.35f, 1.0f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .stormTopSystemBarPadding()
            .stormHorizontalSafePadding()
            .padding(top = 6.dp, start = 10.dp, end = 10.dp)
            .alpha(safeAlpha),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OverlayIconButton(
            contentDescription = stringResource(R.string.qbtn_menu),
            style = style,
            highlighted = false,
            onClick = onOpenMenu,
        ) { tint ->
            Icon(Icons.Rounded.Menu, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }

        OverlayIconButton(
            contentDescription = stringResource(R.string.save),
            style = style,
            highlighted = false,
            onClick = onQuickSave,
        ) { tint ->
            Icon(Icons.Rounded.Save, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }

        OverlayIconButton(
            contentDescription = stringResource(R.string.load),
            style = style,
            highlighted = false,
            onClick = onQuickLoad,
        ) { tint ->
            Icon(Icons.Rounded.History, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        }

        OverlayIconButton(
            contentDescription = stringResource(R.string.ctrl_direct_touch_mouse),
            style = style,
            highlighted = touchMouseEnabled,
            onClick = onToggleMouse,
        ) { tint ->
            Icon(Icons.Rounded.Mouse, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }

        OverlayIconButton(
            contentDescription = "Keyboard",
            style = style,
            highlighted = showVirtualKeyboard,
            onClick = onToggleKeyboard,
        ) { tint ->
            StormKeyboardVectorIcon(
                tint = tint,
                active = showVirtualKeyboard,
                modifier = Modifier.size(22.dp),
            )
        }

        OverlayIconButton(
            contentDescription = stringResource(R.string.overlay_switch_mode_desc),
            style = style,
            highlighted = useCustomOverlay,
            onClick = onToggleOverlayMode,
            onLongClick = onOpenProfileManager,
        ) { tint ->
            Icon(
                imageVector = Icons.Rounded.DashboardCustomize,
                contentDescription = null,
                tint = if (hasCustomProfile && useCustomOverlay) Color(0xFF22C55E) else tint,
                modifier = Modifier.size(18.dp),
            )
        }

        if (useCustomOverlay) {
            OverlayIconButton(
                contentDescription = stringResource(R.string.profile_edit_layout),
                style = style,
                highlighted = false,
                onClick = onEditCustomProfile,
            ) { tint ->
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OverlayIconButton(
    contentDescription: String,
    style: WindosButtonStyle,
    highlighted: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable (tint: Color) -> Unit,
) {
    val activeAccent = Color(0xFF22C55E)
    val borderColor = if (highlighted) activeAccent else style.glow.copy(alpha = 0.55f)
    val bgColor = if (highlighted) Color(0xD00B2218) else style.pillBg.copy(alpha = 0.78f)
    val tint = if (highlighted) activeAccent else style.labelColor
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(bgColor)
            .border(if (highlighted) 1.5.dp else 1.dp, borderColor, shape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}

/**
 * Custom beveled hardware keyboard vector icon with staggered keycaps, spacebar, and power LED.
 */
@Composable
fun StormKeyboardVectorIcon(
    tint: Color,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val top = h * 0.16f
        val bodyH = h * 0.68f
        val bodyLeft = w * 0.06f
        val bodyW = w * 0.88f

        // Chassis fill + beveled outline
        drawRoundRect(
            color = tint.copy(alpha = 0.16f),
            topLeft = Offset(bodyLeft, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(bodyLeft, top),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = w * 0.075f),
        )

        // Row 1 keycaps (5)
        val row1Y = top + bodyH * 0.22f
        val keyW = bodyW * 0.11f
        val keyH = bodyH * 0.16f
        for (i in 0 until 5) {
            val kx = bodyLeft + bodyW * (0.11f + i * 0.165f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(kx, row1Y),
                size = Size(keyW, keyH),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            )
        }

        // Row 2 staggered keycaps (4)
        val row2Y = top + bodyH * 0.45f
        for (i in 0 until 4) {
            val kx = bodyLeft + bodyW * (0.17f + i * 0.175f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(kx, row2Y),
                size = Size(keyW * 1.05f, keyH),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
            )
        }

        // Spacebar row
        drawRoundRect(
            color = tint,
            topLeft = Offset(bodyLeft + bodyW * 0.24f, top + bodyH * 0.70f),
            size = Size(bodyW * 0.52f, keyH),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )

        // Small Ctrl/Alt side keys
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft + bodyW * 0.10f, top + bodyH * 0.70f),
            size = Size(bodyW * 0.10f, keyH),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        )
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyLeft + bodyW * 0.80f, top + bodyH * 0.70f),
            size = Size(bodyW * 0.10f, keyH),
            cornerRadius = CornerRadius(w * 0.03f, w * 0.03f),
        )

        // Glowing LED indicator in top-right bezel
        if (active) {
            drawCircle(
                color = Color(0xFF22C55E),
                radius = w * 0.065f,
                center = Offset(bodyLeft + bodyW * 0.88f, top + bodyH * 0.12f),
            )
        }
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
    hotkeysOnly: Boolean = false,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onGamepadMaskChanged: (Int) -> Unit,
    onAnalogAxesChanged: (lx: Float, ly: Float, rx: Float, ry: Float) -> Unit = { _, _, _, _ -> },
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
    var lxAxis by remember { mutableFloatStateOf(0f) }
    var lyAxis by remember { mutableFloatStateOf(0f) }
    var rxAxis by remember { mutableFloatStateOf(0f) }
    var ryAxis by remember { mutableFloatStateOf(0f) }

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
        val safeMarginPx = with(density) { 12.dp.toPx() }
        val topSafePx = with(density) { 64.dp.toPx() }
        val bottomSafePx = with(density) { 68.dp.toPx() }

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

        if (profile.showVirtualControls && !showVirtualKeyboard) {
            if (!hotkeysOnly && "dpad" !in profile.hiddenControls) {
                // Left Stick (animated ModernAnalogStick) or Classic D-Pad
                val dpadScale = layout.dpadPos.scale.coerceIn(0.6f, 1.6f)
                val dpadSizeDp = (132f * profile.overlayScale * dpadScale).dp
                val dpadPx = with(density) { dpadSizeDp.toPx() }
                val (dpadX, dpadY) = clampWidgetTopLeftPx(
                    centerXFraction = layout.dpadPos.xFraction,
                    centerYFraction = layout.dpadPos.yFraction,
                    widgetWidthPx = dpadPx,
                    widgetHeightPx = dpadPx,
                    containerW = maxW,
                    containerH = maxH,
                    sideMarginPx = safeMarginPx,
                    topMarginPx = topSafePx,
                    bottomMarginPx = bottomSafePx,
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dpadX.roundToInt(), dpadY.roundToInt()) }
                        .size(dpadSizeDp)
                        .alpha(alpha),
                ) {
                    val onDir: (Boolean, Boolean, Boolean, Boolean) -> Unit = { u, d, l, r ->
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
                    if (profile.useAnalogLeftStick) {
                        ModernAnalogStick(
                            accent = accent,
                            baseBg = buttonStyle.dpadBgBottom,
                            label = "L",
                            onAxesChanged = { nx, ny ->
                                lxAxis = nx
                                lyAxis = ny
                                onAnalogAxesChanged(lxAxis, lyAxis, rxAxis, ryAxis)
                            },
                            onDirectionChanged = onDir,
                        )
                    } else {
                        PcDPadWidget(
                            style = buttonStyle,
                            onDirection = onDir,
                        )
                    }
                }
            }

            // Optional Animated Right Stick (Mouse Look / Arrows / Numpad / WASD / Custom Keys)
            if (!hotkeysOnly && profile.showRightStick && "rightStick" !in profile.hiddenControls) {
                val rScale = layout.rightStickPos.scale.coerceIn(0.6f, 1.6f)
                val rSizeDp = (116f * profile.overlayScale * rScale).dp
                val rPx = with(density) { rSizeDp.toPx() }
                val (rxPos, ryPos) = clampWidgetTopLeftPx(
                    centerXFraction = layout.rightStickPos.xFraction,
                    centerYFraction = layout.rightStickPos.yFraction,
                    widgetWidthPx = rPx,
                    widgetHeightPx = rPx,
                    containerW = maxW,
                    containerH = maxH,
                    sideMarginPx = safeMarginPx,
                    topMarginPx = topSafePx,
                    bottomMarginPx = bottomSafePx,
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(rxPos.roundToInt(), ryPos.roundToInt()) }
                        .size(rSizeDp)
                        .alpha(alpha),
                ) {
                    ConfigurableRightStick(
                        mode = profile.rightStickMode,
                        customKeys = profile.rightStickCustomKeys,
                        mouseSensitivity = profile.mouseSensitivity,
                        accent = Color(0xFF22C55E),
                        baseBg = buttonStyle.dpadBgBottom,
                        onAnalogChanged = { nx, ny ->
                            rxAxis = nx
                            ryAxis = ny
                            onAnalogAxesChanged(lxAxis, lyAxis, rxAxis, ryAxis)
                        },
                        onSendRetroKey = onSendRetroKey,
                        onSendMouseDelta = { dx, dy -> onSendMouseDelta(dx, dy, mouseButtons) },
                    )
                }
            }

            // Right Action Cluster clamped strictly inside safe screen margins (zero clipped B button)
            if (!hotkeysOnly && "abxy" !in profile.hiddenControls) {
                val abxyScale = layout.abxyPos.scale.coerceIn(0.6f, 1.6f)
                val clusterSizeDp = (152f * profile.overlayScale * abxyScale).dp
                val clusterPx = with(density) { clusterSizeDp.toPx() }
                val (clusterX, clusterY) = clampWidgetTopLeftPx(
                    centerXFraction = layout.abxyPos.xFraction,
                    centerYFraction = layout.abxyPos.yFraction,
                    widgetWidthPx = clusterPx,
                    widgetHeightPx = clusterPx,
                    containerW = maxW,
                    containerH = maxH,
                    sideMarginPx = safeMarginPx,
                    topMarginPx = topSafePx,
                    bottomMarginPx = bottomSafePx,
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(clusterX.roundToInt(), clusterY.roundToInt()) }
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
            }

            // Bottom System Keys Strip (kept visible in hotkeysOnly mode when keepHotkeys is enabled)
            if (profile.showQuickKeysBar && activePreset != OverlayLayoutPreset.COMPACT_MINIMAL && "hotkeys" !in profile.hiddenControls) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .stormBottomSystemBarPadding()
                        .stormHorizontalSafePadding()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 12.dp)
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
fun ModernAnalogStick(
    accent: Color,
    baseBg: Color = Color(0xFF111622),
    label: String = "",
    deadzone: Float = 0.22f,
    onAxesChanged: (normX: Float, normY: Float) -> Unit = { _, _ -> },
    onDirectionChanged: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier,
) {
    var rawOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    var lastDirBits by remember { mutableIntStateOf(0) }

    val animOffset by animateOffsetAsState(
        targetValue = rawOffset,
        animationSpec = if (active) spring(stiffness = 1800f) else spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow),
        label = "ModernStickKnob",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(deadzone) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val p = ev.changes.firstOrNull { it.pressed }
                        if (p != null) {
                            active = true
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxRadius = (minOf(size.width, size.height) * 0.34f).coerceAtLeast(1f)
                            val dx = p.position.x - cx
                            val dy = p.position.y - cy
                            val dist = hypot(dx, dy)
                            val clamped = if (dist > maxRadius) {
                                Offset(dx * maxRadius / dist, dy * maxRadius / dist)
                            } else {
                                Offset(dx, dy)
                            }
                            rawOffset = clamped
                            val nx = (clamped.x / maxRadius).coerceIn(-1f, 1f)
                            val ny = (clamped.y / maxRadius).coerceIn(-1f, 1f)
                            onAxesChanged(nx, ny)
                            val u = ny < -deadzone
                            val d = ny > deadzone
                            val l = nx < -deadzone
                            val r = nx > deadzone
                            val bits = (if (u) 1 else 0) or (if (d) 2 else 0) or (if (l) 4 else 0) or (if (r) 8 else 0)
                            if (bits != lastDirBits) {
                                lastDirBits = bits
                                onDirectionChanged(u, d, l, r)
                            }
                        } else if (active || rawOffset != Offset.Zero) {
                            active = false
                            rawOffset = Offset.Zero
                            onAxesChanged(0f, 0f)
                            if (lastDirBits != 0) {
                                lastDirBits = 0
                                onDirectionChanged(false, false, false, false)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sz = minOf(size.width, size.height)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = sz * 0.47f
            val travelR = sz * 0.34f
            val normMag = if (travelR > 0f) (hypot(animOffset.x, animOffset.y) / travelR).coerceIn(0f, 1f) else 0f

            // Outer translucent socket + glowing active ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(baseBg.copy(alpha = 0.85f), Color(0x990A0E18)),
                    center = Offset(cx, cy),
                    radius = baseR,
                ),
                radius = baseR,
                center = Offset(cx, cy),
            )
            if (normMag > 0.05f) {
                drawCircle(
                    color = accent.copy(alpha = 0.18f + 0.32f * normMag),
                    radius = baseR * 0.99f,
                    center = Offset(cx, cy),
                    style = Stroke(width = sz * 0.045f),
                )
            }
            drawCircle(
                color = accent.copy(alpha = 0.48f + 0.45f * normMag),
                radius = baseR * 0.96f,
                center = Offset(cx, cy),
                style = Stroke(width = (sz * 0.018f).coerceAtLeast(1.8f)),
            )

            // Cardinal directional ticks inside socket
            val tickIn = baseR * 0.70f
            val tickOut = baseR * 0.88f
            val tickCol = accent.copy(alpha = 0.36f)
            drawLine(tickCol, Offset(cx, cy - tickIn), Offset(cx, cy - tickOut), strokeWidth = 2f)
            drawLine(tickCol, Offset(cx, cy + tickIn), Offset(cx, cy + tickOut), strokeWidth = 2f)
            drawLine(tickCol, Offset(cx - tickIn, cy), Offset(cx - tickOut, cy), strokeWidth = 2f)
            drawLine(tickCol, Offset(cx + tickIn, cy), Offset(cx + tickOut, cy), strokeWidth = 2f)

            // Animated Thumb Knob
            val kx = cx + animOffset.x
            val ky = cy + animOffset.y
            val knobR = sz * 0.21f
            drawCircle(
                color = accent.copy(alpha = if (active) 0.28f else 0.12f),
                radius = knobR * 1.24f,
                center = Offset(kx, ky),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF1F5F9).copy(alpha = 0.94f), Color(0xFF94A3B8).copy(alpha = 0.88f)),
                    center = Offset(kx - knobR * 0.22f, ky - knobR * 0.22f),
                    radius = knobR * 1.3f,
                ),
                radius = knobR,
                center = Offset(kx, ky),
            )
            drawCircle(
                color = accent.copy(alpha = 0.92f),
                radius = knobR,
                center = Offset(kx, ky),
                style = Stroke(width = (sz * 0.022f).coerceAtLeast(2.2f)),
            )
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = accent.copy(alpha = 0.72f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
fun ConfigurableRightStick(
    mode: RightStickMode,
    customKeys: List<Int>,
    mouseSensitivity: Float,
    accent: Color,
    baseBg: Color = Color(0xFF111622),
    onAnalogChanged: (rx: Float, ry: Float) -> Unit = { _, _ -> },
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onSendMouseDelta: (dx: Int, dy: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var axisX by remember { mutableFloatStateOf(0f) }
    var axisY by remember { mutableFloatStateOf(0f) }

    // Continuous smooth Mouse Look ticks when in MOUSE_LOOK mode
    LaunchedEffect(mode, mouseSensitivity) {
        if (mode != RightStickMode.MOUSE_LOOK) return@LaunchedEffect
        while (isActive) {
            if (kotlin.math.abs(axisX) > 0.10f || kotlin.math.abs(axisY) > 0.10f) {
                val scale = 8.5f * mouseSensitivity.coerceIn(0.4f, 3.0f)
                val dx = (axisX * scale).roundToInt()
                val dy = (axisY * scale).roundToInt()
                if (dx != 0 || dy != 0) {
                    onSendMouseDelta(dx, dy)
                }
            }
            delay(16L)
        }
    }

    val badgeLabel = when (mode) {
        RightStickMode.MOUSE_LOOK -> "LOOK"
        RightStickMode.ARROWS -> "ARW"
        RightStickMode.NUMPAD -> "NUM"
        RightStickMode.WASD -> "WASD"
        RightStickMode.CUSTOM_KEYS -> "KEY"
    }

    ModernAnalogStick(
        accent = accent,
        baseBg = baseBg,
        label = badgeLabel,
        onAxesChanged = { nx, ny ->
            axisX = nx
            axisY = ny
            onAnalogChanged(nx, ny)
        },
        onDirectionChanged = { u, d, l, r ->
            when (mode) {
                RightStickMode.MOUSE_LOOK -> Unit
                RightStickMode.ARROWS -> {
                    onSendRetroKey(NativeCore.RETROK_UP, u, 0)
                    onSendRetroKey(NativeCore.RETROK_DOWN, d, 0)
                    onSendRetroKey(NativeCore.RETROK_LEFT, l, 0)
                    onSendRetroKey(NativeCore.RETROK_RIGHT, r, 0)
                }
                RightStickMode.NUMPAD -> {
                    onSendRetroKey(264, u, '8'.code) // KP8
                    onSendRetroKey(258, d, '2'.code) // KP2
                    onSendRetroKey(260, l, '4'.code) // KP4
                    onSendRetroKey(262, r, '6'.code) // KP6
                }
                RightStickMode.WASD -> {
                    onSendRetroKey('w'.code, u, 'w'.code)
                    onSendRetroKey('s'.code, d, 's'.code)
                    onSendRetroKey('a'.code, l, 'a'.code)
                    onSendRetroKey('d'.code, r, 'd'.code)
                }
                RightStickMode.CUSTOM_KEYS -> {
                    val ku = customKeys.getOrElse(0) { NativeCore.RETROK_UP }
                    val kd = customKeys.getOrElse(1) { NativeCore.RETROK_DOWN }
                    val kl = customKeys.getOrElse(2) { NativeCore.RETROK_LEFT }
                    val kr = customKeys.getOrElse(3) { NativeCore.RETROK_RIGHT }
                    onSendRetroKey(ku, u, if (ku in 32..126) ku else 0)
                    onSendRetroKey(kd, d, if (kd in 32..126) kd else 0)
                    onSendRetroKey(kl, l, if (kl in 32..126) kl else 0)
                    onSendRetroKey(kr, r, if (kr in 32..126) kr else 0)
                }
            }
        },
        modifier = modifier,
    )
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
