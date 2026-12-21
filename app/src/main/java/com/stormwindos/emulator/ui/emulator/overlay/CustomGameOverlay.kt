package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LabelOff
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RightStickMode
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.bouncingClickable
import com.stormwindos.emulator.ui.common.stormBottomSystemBarPadding
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.stormgames.windos.NativeCore
import java.util.UUID
import kotlin.math.roundToInt

private val DiamondShape = GenericShape { size, _ ->
    moveTo(size.width * 0.5f, 0f)
    lineTo(size.width, size.height * 0.5f)
    lineTo(size.width * 0.5f, size.height)
    lineTo(0f, size.height * 0.5f)
    close()
}

private val HexagonShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w * 0.94f, h * 0.25f)
    lineTo(w * 0.94f, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(w * 0.06f, h * 0.75f)
    lineTo(w * 0.06f, h * 0.25f)
    close()
}

private fun widgetShapeObj(shape: CustomWidgetShape): Shape = when (shape) {
    CustomWidgetShape.CIRCLE -> CircleShape
    CustomWidgetShape.ROUNDED -> RoundedCornerShape(14.dp)
    CustomWidgetShape.PILL -> RoundedCornerShape(50)
    CustomWidgetShape.DIAMOND -> DiamondShape
    CustomWidgetShape.HEXAGON -> HexagonShape
}

private fun isHotkeyWidgetType(type: CustomWidgetType): Boolean = when (type) {
    CustomWidgetType.QUICK_SAVE,
    CustomWidgetType.QUICK_LOAD,
    CustomWidgetType.KEYBOARD_TOGGLE,
    CustomWidgetType.MOUSE_TOGGLE,
    CustomWidgetType.FAST_FORWARD,
    CustomWidgetType.PAUSE,
    CustomWidgetType.SCREENSHOT,
    CustomWidgetType.DISK_SWAP -> true
    else -> false
}

@Composable
private fun WidgetGlyphContent(
    widget: CustomOverlayWidget,
    shouldShowLabel: Boolean,
    iconSizeDp: Float,
    labelSizeSp: Float,
    maxLabelSizeSp: Float = 12.5f,
) {
    val magicDef = widget.effectiveMagicIconId()?.let(::findWindosMagicIcon)
    val fallbackVec = if (magicDef == null && widget.showIcon) widget.icon.vectorIconOrNull() else null
    when {
        magicDef != null && shouldShowLabel -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                WindosMagicGlyphView(magicDef, Color.White, iconSizeDp.dp)
                Text(
                    text = widget.label,
                    color = Color.White,
                    fontFamily = Manrope,
                    fontSize = labelSizeSp.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        fallbackVec != null && shouldShowLabel -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Icon(fallbackVec, contentDescription = widget.label, tint = Color.White, modifier = Modifier.size(iconSizeDp.dp))
                Text(
                    text = widget.label,
                    color = Color.White,
                    fontFamily = Manrope,
                    fontSize = labelSizeSp.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        magicDef != null -> {
            WindosMagicGlyphView(magicDef, Color.White, (iconSizeDp * 1.25f).coerceIn(18f, 30f).dp)
        }
        fallbackVec != null -> {
            Icon(
                imageVector = fallbackVec,
                contentDescription = widget.label,
                tint = Color.White,
                modifier = Modifier.size((iconSizeDp * 1.25f).coerceIn(18f, 30f).dp),
            )
        }
        else -> {
            Text(
                text = widget.label,
                color = Color.White,
                fontFamily = Manrope,
                fontSize = (if (widget.label.length > 4) 10f else maxLabelSizeSp).sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}


private fun colorLongToHsv(argbHex: Long): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argbHex.toInt(), hsv)
    return hsv
}

private fun hsvToColorLong(h: Float, s: Float, v: Float): Long {
    val c = android.graphics.Color.HSVToColor(255, floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    return c.toLong() and 0xFFFFFFFFL
}

private fun findFreeWidgetSpot(
    existing: List<CustomOverlayWidget>,
    startX: Float,
    startY: Float,
    sizeDp: Float,
): Pair<Float, Float> {
    val minDist = (sizeDp / 380f).coerceIn(0.11f, 0.24f)
    fun isFree(x: Float, y: Float): Boolean = existing.all { w ->
        val (wd, _) = widgetDimsDp(w)
        val req = ((wd + sizeDp) * 0.5f / 420f).coerceAtLeast(minDist)
        kotlin.math.hypot(x - w.xFraction, y - w.yFraction) >= req
    }
    val sx = startX.coerceIn(0.12f, 0.88f)
    val sy = startY.coerceIn(0.24f, 0.88f)
    if (isFree(sx, sy)) return sx to sy
    val ys = listOf(sy, 0.54f, 0.66f, 0.78f, 0.42f, 0.86f, 0.30f)
    val xs = listOf(sx, 0.50f, 0.65f, 0.35f, 0.80f, 0.20f, 0.72f, 0.42f)
    for (cy in ys) {
        for (cx in xs) {
            if (isFree(cx, cy)) return cx to cy
        }
    }
    return sx to sy
}

private fun widgetDimsDp(widget: CustomOverlayWidget): Pair<Float, Float> = when {
    widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK ->
        widget.sizeDp.coerceIn(96f, 188f) to widget.sizeDp.coerceIn(96f, 188f)
    widget.shape == CustomWidgetShape.PILL ->
        (widget.sizeDp * 1.42f).coerceIn(58f, 152f) to (widget.sizeDp * 0.78f).coerceIn(36f, 84f)
    else -> widget.sizeDp.coerceIn(38f, 116f) to widget.sizeDp.coerceIn(38f, 116f)
}

@Composable
fun CustomGameControlOverlay(
    system: ConsoleSystem,
    profile: GameControlProfile,
    isLandscape: Boolean,
    showVirtualKeyboard: Boolean,
    touchMouseEnabled: Boolean,
    mouseSensitivity: Float,
    mouseAbsoluteMode: Boolean = true,
    screenRect: Rect = Rect.Zero,
    hotkeysOnly: Boolean = false,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onToggleMouseMode: () -> Unit = {},
    onGamepadMaskChanged: (Int) -> Unit,
    onAnalogAxesChanged: (lx: Float, ly: Float, rx: Float, ry: Float) -> Unit = { _, _, _, _ -> },
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onSendMouseDelta: (dx: Int, dy: Int, buttonsMask: Int) -> Unit,
    onSendMouseAbs: (absX: Int, absY: Int, buttonsMask: Int) -> Unit = { _, _, _ -> },
    onSendMouseWheel: (wheelDelta: Int) -> Unit = {},
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onToggleFastForward: () -> Unit = {},
    onOpenMenu: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onSwapDisk: () -> Unit = {},
    onSendSpecialKey: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allWidgets = if (isLandscape) profile.widgetsLandscape else profile.widgetsPortrait
    val widgets = if (hotkeysOnly) allWidgets.filter { isHotkeyWidgetType(it.type) } else allWidgets
    val alpha = profile.opacity.coerceIn(0.25f, 1.0f)
    val scope = rememberCoroutineScope()

    var padMask by remember { mutableIntStateOf(0) }
    var mouseButtons by remember { mutableIntStateOf(0) }
    val stickyActive = remember { mutableStateMapOf<String, Boolean>() }

    fun updateGamepadBit(bit: Int, down: Boolean) {
        val next = if (down) (padMask or bit) else (padMask and bit.inv())
        if (next != padMask) {
            padMask = next
            onGamepadMaskChanged(next)
        }
    }

    fun dispatchDirection(dpadMode: String, up: Boolean, down: Boolean, left: Boolean, right: Boolean) {
        when (dpadMode.uppercase()) {
            "WASD" -> {
                onSendRetroKey('w'.code, up, 'w'.code)
                onSendRetroKey('s'.code, down, 's'.code)
                onSendRetroKey('a'.code, left, 'a'.code)
                onSendRetroKey('d'.code, right, 'd'.code)
            }
            "GAMEPAD" -> {
                val dirMask = (if (up) NativeCore.KEY_UP else 0) or
                    (if (down) NativeCore.KEY_DOWN else 0) or
                    (if (left) NativeCore.KEY_LEFT else 0) or
                    (if (right) NativeCore.KEY_RIGHT else 0)
                val clr = (NativeCore.KEY_UP or NativeCore.KEY_DOWN or NativeCore.KEY_LEFT or NativeCore.KEY_RIGHT).inv()
                val next = (padMask and clr) or dirMask
                if (next != padMask) {
                    padMask = next
                    onGamepadMaskChanged(next)
                }
            }
            else -> {
                onSendRetroKey(NativeCore.RETROK_UP, up, 0)
                onSendRetroKey(NativeCore.RETROK_DOWN, down, 0)
                onSendRetroKey(NativeCore.RETROK_LEFT, left, 0)
                onSendRetroKey(NativeCore.RETROK_RIGHT, right, 0)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val sideMarginPx = with(density) { 10.dp.toPx() }
        val topMarginPx = with(density) { 62.dp.toPx() }
        val bottomMarginPx = with(density) { 14.dp.toPx() }

        if (touchMouseEnabled) {
            TouchMouseInteractiveSurface(
                screenRect = screenRect,
                mouseAbsoluteMode = mouseAbsoluteMode,
                mouseSensitivity = mouseSensitivity,
                mouseButtons = mouseButtons,
                onSendMouseDelta = onSendMouseDelta,
                onSendMouseAbs = onSendMouseAbs,
            )
        }

        if (!showVirtualKeyboard) {
            widgets.forEach { widget ->
                val (wDp, hDp) = widgetDimsDp(widget)
                val wPx = with(density) { wDp.dp.toPx() }
                val hPx = with(density) { hDp.dp.toPx() }
                val (tlX, tlY) = clampWidgetTopLeftPx(
                    centerXFraction = widget.xFraction,
                    centerYFraction = widget.yFraction,
                    widgetWidthPx = wPx,
                    widgetHeightPx = hPx,
                    containerW = maxW,
                    containerH = maxH,
                    sideMarginPx = sideMarginPx,
                    topMarginPx = topMarginPx,
                    bottomMarginPx = bottomMarginPx,
                )
                val accent = Color(widget.accentHex)
                val shouldShowLabel = (widget.showLabel ?: profile.showLabels) && widget.label.isNotBlank()

                if (widget.type == CustomWidgetType.DPAD) {
                    val useStick = widget.dpadMode.equals("ANALOG", ignoreCase = true) ||
                        widget.dpadMode.equals("WASD", ignoreCase = true) ||
                        widget.dpadMode.equals("GAMEPAD", ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                            .size(wDp.dp, hDp.dp)
                            .alpha(alpha),
                    ) {
                        if (useStick) {
                            ModernAnalogStick(
                                accent = accent,
                                baseBg = Color(widget.bgColorHex),
                                label = if (shouldShowLabel) widget.label else widget.dpadMode,
                                onAxesChanged = { nx, ny ->
                                    if (widget.dpadMode.equals("ANALOG", ignoreCase = true) || widget.dpadMode.equals("GAMEPAD", ignoreCase = true)) {
                                        onAnalogAxesChanged(nx, ny, 0f, 0f)
                                    }
                                },
                                onDirectionChanged = { u, d, l, r ->
                                    dispatchDirection(widget.dpadMode, u, d, l, r)
                                },
                            )
                        } else {
                            var lastDir by remember(widget.id) { mutableIntStateOf(0) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(0x99121624))
                                    .border(1.5.dp, accent.copy(alpha = 0.72f), CircleShape)
                                    .pointerInput(widget.id, widget.dpadMode) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val p = ev.changes.firstOrNull { it.pressed }
                                                val u: Boolean
                                                val d: Boolean
                                                val l: Boolean
                                                val r: Boolean
                                                if (p != null) {
                                                    val dx = p.position.x - size.width / 2f
                                                    val dy = p.position.y - size.height / 2f
                                                    val dead = size.width * 0.14f
                                                    u = dy < -dead; d = dy > dead; l = dx < -dead; r = dx > dead
                                                } else {
                                                    u = false; d = false; l = false; r = false
                                                }
                                                val bits = (if (u) 1 else 0) or (if (d) 2 else 0) or (if (l) 4 else 0) or (if (r) 8 else 0)
                                                if (bits != lastDir) {
                                                    lastDir = bits
                                                    dispatchDirection(widget.dpadMode, u, d, l, r)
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
                                    Text("▲", color = accent, fontSize = 13.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("◀", color = accent, fontSize = 13.sp)
                                        if (shouldShowLabel) {
                                            Text(widget.label, color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("▶", color = accent, fontSize = 13.sp)
                                    }
                                    Text("▼", color = accent, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                } else if (widget.type == CustomWidgetType.RIGHT_STICK) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                            .size(wDp.dp, hDp.dp)
                            .alpha(alpha),
                    ) {
                        ConfigurableRightStick(
                            mode = widget.rightStickMode,
                            customKeys = widget.rightStickKeys,
                            mouseSensitivity = mouseSensitivity,
                            accent = accent,
                            baseBg = Color(widget.bgColorHex),
                            onAnalogChanged = { rx, ry -> onAnalogAxesChanged(0f, 0f, rx, ry) },
                            onSendRetroKey = onSendRetroKey,
                            onSendMouseDelta = { dx, dy -> onSendMouseDelta(dx, dy, mouseButtons) },
                        )
                    }
                } else {
                    var pressed by remember(widget.id) { mutableStateOf(false) }
                    val isToggled = stickyActive[widget.id] == true
                    val shape = widgetShapeObj(widget.shape)
                    val bgBase = Color(widget.bgColorHex)
                    val bgColor = when {
                        pressed || isToggled -> accent.copy(alpha = 0.78f)
                        else -> bgBase.copy(alpha = 0.72f)
                    }
                    val borderHex = if (widget.borderColorHex != 0L) Color(widget.borderColorHex) else accent
                    val borderColor = if (pressed || isToggled) Color.White else borderHex.copy(alpha = 0.85f)
                    val widgetAlpha = (widget.opacityPercent.coerceIn(20, 100) / 100f) * alpha

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                            .size(wDp.dp, hDp.dp)
                            .alpha(widgetAlpha)
                            .clip(shape)
                            .background(bgColor)
                            .border(if (pressed || isToggled) 2.dp else 1.4.dp, borderColor, shape)
                            .pointerInput(widget.id, widget) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val downNow = ev.changes.any { it.pressed }
                                        if (downNow != pressed) {
                                            pressed = downNow
                                            when (widget.type) {
                                                CustomWidgetType.KEY -> {
                                                    if (widget.toggleMode) {
                                                        if (downNow) {
                                                            val next = !(stickyActive[widget.id] ?: false)
                                                            stickyActive[widget.id] = next
                                                            onSendRetroKey(widget.retroKey, next, widget.unicodeChar)
                                                        }
                                                    } else {
                                                        onSendRetroKey(widget.retroKey, downNow, widget.unicodeChar)
                                                    }
                                                }
                                                CustomWidgetType.KEY_COMBO -> {
                                                    widget.comboKeys.forEach { code ->
                                                        onSendRetroKey(code, downNow, 0)
                                                    }
                                                }
                                                CustomWidgetType.KEY_MACRO -> {
                                                    if (downNow) {
                                                        scope.launch {
                                                            widget.macroKeys.forEach { code ->
                                                                val uni = if (code in 32..126 || code == 13 || code == 27 || code == 9 || code == 8) code else 0
                                                                onSendRetroKey(code, true, uni)
                                                                delay(45L)
                                                                onSendRetroKey(code, false, uni)
                                                                delay(40L)
                                                            }
                                                        }
                                                    }
                                                }
                                                CustomWidgetType.GAMEPAD_BUTTON -> updateGamepadBit(widget.retroKey, downNow)
                                                CustomWidgetType.MOUSE_LEFT -> {
                                                    mouseButtons = if (downNow) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                                                    onSendMouseDelta(0, 0, mouseButtons)
                                                }
                                                CustomWidgetType.MOUSE_RIGHT -> {
                                                    mouseButtons = if (downNow) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                                                    onSendMouseDelta(0, 0, mouseButtons)
                                                }
                                                CustomWidgetType.MOUSE_WHEEL_UP -> if (downNow) onSendMouseWheel(1)
                                                CustomWidgetType.MOUSE_WHEEL_DOWN -> if (downNow) onSendMouseWheel(-1)
                                                CustomWidgetType.QUICK_SAVE -> if (downNow) onQuickSave()
                                                CustomWidgetType.QUICK_LOAD -> if (downNow) onQuickLoad()
                                                CustomWidgetType.FAST_FORWARD -> if (downNow) onToggleFastForward()
                                                CustomWidgetType.PAUSE -> if (downNow) onOpenMenu()
                                                CustomWidgetType.SCREENSHOT -> if (downNow) onTakeScreenshot()
                                                CustomWidgetType.DISK_SWAP -> if (downNow) onSwapDisk()
                                                CustomWidgetType.KEYBOARD_TOGGLE -> if (downNow) onToggleKeyboard()
                                                CustomWidgetType.MOUSE_TOGGLE -> if (downNow) onToggleMouse()
                                                CustomWidgetType.DPAD, CustomWidgetType.RIGHT_STICK -> {}
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        WidgetGlyphContent(
                            widget = widget,
                            shouldShowLabel = shouldShowLabel,
                            iconSizeDp = (hDp * 0.34f).coerceIn(14f, 24f),
                            labelSizeSp = 9.5f,
                        )
                    }
                }
            }
        }

        if (touchMouseEnabled && !showVirtualKeyboard) {
            val barCompactVertical = false
            val barWidthPx = with(density) { (if (isLandscape) 148.dp else 196.dp).toPx() }
            val barHeightPx = with(density) { 36.dp.toPx() }
            val stickTopPx = widgets
                .filter { it.type == CustomWidgetType.DPAD || it.type == CustomWidgetType.RIGHT_STICK }
                .minOfOrNull { w ->
                    val (wDp, hDp) = widgetDimsDp(w)
                    clampWidgetTopLeftPx(
                        w.xFraction, w.yFraction,
                        with(density) { wDp.dp.toPx() }, with(density) { hDp.dp.toPx() },
                        maxW, maxH, sideMarginPx, topMarginPx, bottomMarginPx,
                    ).second
                } ?: (maxH - bottomMarginPx)
            val (barX, barY) = computeMouseControlsBarTopLeftPx(
                containerW = maxW,
                containerH = maxH,
                isLandscape = isLandscape,
                screenRect = screenRect,
                barWidthPx = barWidthPx,
                barHeightPx = barHeightPx,
                leftSafePx = sideMarginPx,
                topSafePx = topMarginPx,
                rightSafePx = sideMarginPx,
                bottomSafePx = bottomMarginPx,
                controlsTopPx = stickTopPx,
            )
            TouchMouseFloatingControlsBar(
                mouseAbsoluteMode = mouseAbsoluteMode,
                vertical = barCompactVertical,
                compact = isLandscape,
                onToggleMouseMode = onToggleMouseMode,
                onLeftButtonChange = { down ->
                    mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_LEFT) else (mouseButtons and NativeCore.MOUSE_LEFT.inv())
                    onSendMouseDelta(0, 0, mouseButtons)
                },
                onRightButtonChange = { down ->
                    mouseButtons = if (down) (mouseButtons or NativeCore.MOUSE_RIGHT) else (mouseButtons and NativeCore.MOUSE_RIGHT.inv())
                    onSendMouseDelta(0, 0, mouseButtons)
                },
                modifier = Modifier.offset { IntOffset(barX.roundToInt(), barY.roundToInt()) },
            )
        }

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomProfileEditorOverlay(
    profile: GameControlProfile,
    isLandscape: Boolean,
    onSaveProfile: (GameControlProfile) -> Unit,
    onOpenProfileManager: () -> Unit,
    onExitEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    var draft by remember(profile) { mutableStateOf(profile) }
    var selectedWidgetId by remember(profile) { mutableStateOf<String?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(true) }

    val widgets = if (isLandscape) draft.widgetsLandscape else draft.widgetsPortrait
    fun updateWidgets(nextList: List<CustomOverlayWidget>) {
        draft = if (isLandscape) draft.copy(widgetsLandscape = nextList) else draft.copy(widgetsPortrait = nextList)
    }

    val selectedWidget = widgets.firstOrNull { it.id == selectedWidgetId }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f)),
    ) {
        val density = LocalDensity.current
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val sideMarginPx = with(density) { 10.dp.toPx() }
        val topMarginPx = with(density) { 68.dp.toPx() }
        val bottomMarginPx = with(density) { 14.dp.toPx() }
        val gridStepPx = with(density) { 36.dp.toPx() }.coerceAtLeast(12f)

        // Alignment Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            val gridCol = Color.White.copy(alpha = 0.08f)
            var x = step
            while (x < size.width) {
                drawLine(gridCol, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(gridCol, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        // Draggable widgets on canvas
        widgets.forEach { widget ->
            val (wDp, hDp) = widgetDimsDp(widget)
            val wPx = with(density) { wDp.dp.toPx() }
            val hPx = with(density) { hDp.dp.toPx() }
            val (tlX, tlY) = clampWidgetTopLeftPx(
                widget.xFraction, widget.yFraction, wPx, hPx, maxW, maxH, sideMarginPx, topMarginPx, bottomMarginPx,
            )
            val isSel = widget.id == selectedWidgetId
            val accent = Color(widget.accentHex)
            val borderCol = if (isSel) colors.green else Color(if (widget.borderColorHex != 0L) widget.borderColorHex else widget.accentHex)
            val shape = if (widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK) CircleShape else widgetShapeObj(widget.shape)
            val shouldShowLabel = (widget.showLabel ?: draft.showLabels) && widget.label.isNotBlank()
            val editAlpha = (widget.opacityPercent.coerceIn(20, 100) / 100f)

            Box(
                modifier = Modifier
                    .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                    .size(wDp.dp, hDp.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(editAlpha)
                        .clip(shape)
                        .background(if (isSel) accent.copy(alpha = 0.36f) else Color(widget.bgColorHex).copy(alpha = 0.85f))
                        .border(if (isSel) 2.5.dp else 1.4.dp, borderCol, shape)
                        .clickable { selectedWidgetId = widget.id }
                        .pointerInput(widget.id, isLandscape, maxW, maxH, snapToGrid) {
                            detectDragGestures(
                                onDrag = { change, drag ->
                                    change.consume()
                                    val current = widgets.firstOrNull { it.id == widget.id } ?: return@detectDragGestures
                                    val (cw, ch) = widgetDimsDp(current)
                                    val (nx, ny) = clampWidgetCenterFraction(
                                        centerXFraction = current.xFraction + drag.x / maxW,
                                        centerYFraction = current.yFraction + drag.y / maxH,
                                        widgetWidthPx = with(density) { cw.dp.toPx() },
                                        widgetHeightPx = with(density) { ch.dp.toPx() },
                                        containerW = maxW,
                                        containerH = maxH,
                                        sideMarginPx = sideMarginPx,
                                        topMarginPx = topMarginPx,
                                        bottomMarginPx = bottomMarginPx,
                                    )
                                    updateWidgets(
                                        widgets.map { if (it.id == widget.id) it.copy(xFraction = nx, yFraction = ny) else it },
                                    )
                                },
                                onDragEnd = {
                                    if (!snapToGrid) return@detectDragGestures
                                    val current = widgets.firstOrNull { it.id == widget.id } ?: return@detectDragGestures
                                    val (cw, ch) = widgetDimsDp(current)
                                    val snappedPxX = ((current.xFraction * maxW) / gridStepPx).roundToInt() * gridStepPx
                                    val snappedPxY = ((current.yFraction * maxH) / gridStepPx).roundToInt() * gridStepPx
                                    val (sx, sy) = clampWidgetCenterFraction(
                                        centerXFraction = snappedPxX / maxW,
                                        centerYFraction = snappedPxY / maxH,
                                        widgetWidthPx = with(density) { cw.dp.toPx() },
                                        widgetHeightPx = with(density) { ch.dp.toPx() },
                                        containerW = maxW,
                                        containerH = maxH,
                                        sideMarginPx = sideMarginPx,
                                        topMarginPx = topMarginPx,
                                        bottomMarginPx = bottomMarginPx,
                                    )
                                    updateWidgets(
                                        widgets.map { if (it.id == widget.id) it.copy(xFraction = sx, yFraction = sy) else it },
                                    )
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK) {
                        val badge = if (widget.type == CustomWidgetType.RIGHT_STICK) {
                            "R"
                        } else if (widget.dpadMode.equals("ANALOG", ignoreCase = true) || widget.dpadMode.equals("WASD", ignoreCase = true) || widget.dpadMode.equals("GAMEPAD", ignoreCase = true)) {
                            "L"
                        } else {
                            "+"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.25f))
                                .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((wDp * 0.40f).coerceIn(32f, 64f).dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.28f))
                                    .border(1.5.dp, accent, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badge,
                                    color = Color.White,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    } else {
                        WidgetGlyphContent(
                            widget = widget,
                            shouldShowLabel = shouldShowLabel,
                            iconSizeDp = (hDp * 0.34f).coerceIn(14f, 22f),
                            labelSizeSp = 9f,
                            maxLabelSizeSp = 11f,
                        )
                    }
                }
                if (isSel) {
                    // Magic DOSBox-style corner drag resize handle
                    val isStick = widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK
                    val minS = if (isStick) 96f else 38f
                    val maxS = if (isStick) 188f else 116f
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.green)
                            .border(1.5.dp, Color.White, CircleShape)
                            .pointerInput(widget.id, minS, maxS) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val current = widgets.firstOrNull { it.id == widget.id } ?: return@detectDragGestures
                                    val deltaDp = ((drag.x + drag.y) * 0.5f) / density.density
                                    val nextSz = (current.sizeDp + deltaDp).coerceIn(minS, maxS)
                                    updateWidgets(
                                        widgets.map { if (it.id == widget.id) it.copy(sizeDp = nextSz) else it },
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(12.dp))
                    }
                }
            }
        }

        // Top Editor Toolbar (wrapped multi-row FlowRow, zero horizontal scroll per E280)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface.copy(alpha = 0.94f))
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EditorToolbarPill(
                icon = Icons.Rounded.Add,
                label = stringResource(R.string.profile_add_button),
                accent = colors.green,
            ) {
                val created = CustomOverlayWidget(
                    id = "btn_${UUID.randomUUID().toString().take(6)}",
                    type = CustomWidgetType.KEY,
                    label = "Space",
                    showLabel = null,
                    icon = CustomControlIcon.SWORD,
                    showIcon = true,
                    xFraction = findFreeWidgetSpot(widgets, 0.50f, 0.45f, 56f).first,
                    yFraction = findFreeWidgetSpot(widgets, 0.50f, 0.45f, 56f).second,
                    sizeDp = 56f,
                    shape = CustomWidgetShape.CIRCLE,
                    accentHex = 0xFF00E5FF,
                    retroKey = NativeCore.RETROK_SPACE,
                    unicodeChar = 32,
                )
                updateWidgets(widgets + created)
                selectedWidgetId = created.id
            }

            EditorToolbarPill(
                icon = Icons.Rounded.Add,
                label = "Right Stick",
                accent = Color(0xFF22C55E),
            ) {
                val created = CustomOverlayWidget(
                    id = "rstick_${UUID.randomUUID().toString().take(6)}",
                    type = CustomWidgetType.RIGHT_STICK,
                    label = "Look",
                    showLabel = true,
                    icon = CustomControlIcon.CROSSHAIR,
                    showIcon = true,
                    xFraction = 0.72f,
                    yFraction = 0.72f,
                    sizeDp = 116f,
                    shape = CustomWidgetShape.CIRCLE,
                    accentHex = 0xFF22C55E,
                    rightStickMode = RightStickMode.MOUSE_LOOK,
                )
                updateWidgets(widgets + created)
                selectedWidgetId = created.id
            }

            EditorToolbarPill(
                icon = Icons.Rounded.Add,
                label = "Left Stick",
                accent = Color(0xFF38BDF8),
            ) {
                val created = CustomOverlayWidget(
                    id = "lstick_${UUID.randomUUID().toString().take(6)}",
                    type = CustomWidgetType.DPAD,
                    label = "Move",
                    showLabel = false,
                    icon = CustomControlIcon.ARROWS,
                    showIcon = true,
                    xFraction = 0.18f,
                    yFraction = 0.72f,
                    sizeDp = 128f,
                    shape = CustomWidgetShape.CIRCLE,
                    accentHex = 0xFF00E5FF,
                    dpadMode = "ANALOG",
                )
                updateWidgets(widgets + created)
                selectedWidgetId = created.id
            }

            EditorToolbarPill(
                icon = if (draft.showLabels) Icons.Rounded.Label else Icons.Rounded.LabelOff,
                label = stringResource(
                    if (draft.showLabels) R.string.profile_labels_on else R.string.profile_labels_off,
                ),
                accent = if (draft.showLabels) colors.green else colors.text2,
            ) {
                val next = draft.copy(showLabels = !draft.showLabels)
                draft = next
                onSaveProfile(next)
            }

            EditorToolbarPill(
                icon = if (snapToGrid) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                label = stringResource(R.string.profile_grid_snap),
                accent = if (snapToGrid) colors.green else colors.text2,
            ) {
                snapToGrid = !snapToGrid
            }

            EditorToolbarPill(
                icon = Icons.Rounded.ContentCopy,
                label = if (isLandscape) stringResource(R.string.profile_copy_from_portrait) else stringResource(R.string.profile_copy_from_landscape),
                accent = Color(0xFFF59E0B),
            ) {
                val src = if (isLandscape) draft.widgetsPortrait else draft.widgetsLandscape
                if (src.isNotEmpty()) {
                    val cloned = src.map { it.copy(id = "btn_${UUID.randomUUID().toString().take(6)}") }
                    updateWidgets(cloned)
                    selectedWidgetId = null
                }
            }

            EditorToolbarPill(
                icon = Icons.Rounded.DashboardCustomize,
                label = stringResource(R.string.profile_templates),
                accent = Color(0xFF38BDF8),
            ) {
                showTemplatePicker = true
            }

            EditorToolbarPill(
                icon = Icons.Rounded.Tune,
                label = stringResource(R.string.pause_control_profiles),
                accent = colors.text,
            ) {
                onSaveProfile(draft)
                onOpenProfileManager()
            }

            EditorToolbarPill(
                icon = Icons.Rounded.Check,
                label = stringResource(R.string.save),
                accent = colors.green,
                filled = true,
            ) {
                onSaveProfile(draft)
                onExitEditor()
            }
        }

        // Widget Inspector Bottom Sheet when a button is tapped
        if (selectedWidget != null) {
            WidgetInspectorSheet(
                widget = selectedWidget,
                globalShowLabels = draft.showLabels,
                onUpdate = { updated ->
                    updateWidgets(widgets.map { if (it.id == updated.id) updated else it })
                },
                onDuplicate = {
                    val (fx, fy) = findFreeWidgetSpot(
                        widgets,
                        (selectedWidget.xFraction + 0.14f).coerceAtMost(0.88f),
                        selectedWidget.yFraction,
                        selectedWidget.sizeDp,
                    )
                    val copy = selectedWidget.copy(
                        id = "btn_${UUID.randomUUID().toString().take(6)}",
                        xFraction = fx,
                        yFraction = fy,
                    )
                    updateWidgets(widgets + copy)
                    selectedWidgetId = copy.id
                },
                onDelete = {
                    updateWidgets(widgets.filterNot { it.id == selectedWidget.id })
                    selectedWidgetId = null
                },
                onClose = { selectedWidgetId = null },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .stormBottomSystemBarPadding()
                    .stormHorizontalSafePadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }

    if (showTemplatePicker) {
        StormModalDialog(onDismissRequest = { showTemplatePicker = false }, showBottomBackButton = true, maxWidth = 420.dp) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.profile_templates),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { showTemplatePicker = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.text)
                        }
                    }
                    GameProfileTemplateId.entries.forEach { tpl ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    val rebuilt = GameControlCatalog.createTemplateProfile(
                                        template = tpl,
                                        id = draft.id,
                                        name = draft.name,
                                        boundGameKey = draft.boundGameKeys.firstOrNull(),
                                    )
                                    draft = draft.copy(
                                        templateKey = tpl.key,
                                        widgetsPortrait = rebuilt.widgetsPortrait,
                                        widgetsLandscape = rebuilt.widgetsLandscape,
                                    )
                                    selectedWidgetId = null
                                    showTemplatePicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = stringResource(tpl.titleRes),
                                color = colors.text,
                                fontFamily = Manrope,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorToolbarPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (filled) colors.green else colors.surface2)
            .border(1.dp, if (filled) colors.green else accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (filled) Color(0xFF05060A) else accent,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            color = if (filled) Color(0xFF05060A) else colors.text,
            fontFamily = Manrope,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetInspectorSheet(
    widget: CustomOverlayWidget,
    globalShowLabels: Boolean,
    onUpdate: (CustomOverlayWidget) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    var tab by remember { mutableIntStateOf(0) } // 0=Key/Action, 1=Icon, 2=Style

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface.copy(alpha = 0.96f))
            .border(1.dp, colors.line, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = widget.label.ifBlank { widget.type.name },
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(18.dp))
            }
        }

        // Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                0 to stringResource(R.string.profile_tab_action),
                1 to stringResource(R.string.profile_tab_icon),
                2 to stringResource(R.string.profile_tab_style),
            ).forEach { (idx, title) ->
                val sel = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) colors.greenDim else colors.surface2)
                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                        .clickable { tab = idx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(title, color = if (sel) colors.green else colors.text2, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (tab) {
                0 -> {
                    OutlinedTextField(
                        value = widget.label,
                        onValueChange = { onUpdate(widget.copy(label = it.take(14))) },
                        label = { Text(stringResource(R.string.profile_button_label)) },
                        singleLine = true,
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text2,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            null to "${stringResource(R.string.auto_label)} (${if (globalShowLabels) "ON" else "OFF"})",
                            true to stringResource(R.string.profile_show_label_yes),
                            false to stringResource(R.string.profile_show_label_no),
                        ).forEach { (mode, lbl) ->
                            val sel = widget.showLabel == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { onUpdate(widget.copy(showLabel = mode)) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, color = if (sel) colors.green else colors.text2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }

                    if (widget.type == CustomWidgetType.RIGHT_STICK) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(
                                RightStickMode.MOUSE_LOOK to "Mouse Look",
                                RightStickMode.ARROWS to "Arrows",
                                RightStickMode.NUMPAD to "Numpad",
                                RightStickMode.WASD to "WASD",
                                RightStickMode.CUSTOM_KEYS to "Custom Keys",
                            ).forEach { (rMode, lbl) ->
                                val sel = widget.rightStickMode == rMode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (sel) colors.green else colors.surface2)
                                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(7.dp))
                                        .clickable { onUpdate(widget.copy(rightStickMode = rMode, label = lbl)) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(lbl, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (widget.type == CustomWidgetType.DPAD) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("ANALOG", "WASD", "ARROWS", "GAMEPAD").forEach { dMode ->
                                val sel = widget.dpadMode.equals(dMode, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (sel) colors.green else colors.surface2)
                                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(7.dp))
                                        .clickable { onUpdate(widget.copy(dpadMode = dMode)) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(dMode, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Special actions (Mouse L/R/Wheel, Gamepad A/B, Hotkeys, Macro Mode)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            Triple(CustomWidgetType.MOUSE_LEFT, "LMB", 0),
                            Triple(CustomWidgetType.MOUSE_RIGHT, "RMB", 0),
                            Triple(CustomWidgetType.MOUSE_WHEEL_UP, "Wheel+", 0),
                            Triple(CustomWidgetType.MOUSE_WHEEL_DOWN, "Wheel-", 0),
                            Triple(CustomWidgetType.GAMEPAD_BUTTON, "Pad A", NativeCore.KEY_A),
                            Triple(CustomWidgetType.GAMEPAD_BUTTON, "Pad B", NativeCore.KEY_B),
                            Triple(CustomWidgetType.QUICK_SAVE, "Save", 0),
                            Triple(CustomWidgetType.QUICK_LOAD, "Load", 0),
                            Triple(CustomWidgetType.FAST_FORWARD, "FF", 0),
                            Triple(CustomWidgetType.PAUSE, "Pause", 0),
                            Triple(CustomWidgetType.SCREENSHOT, "Snap", 0),
                            Triple(CustomWidgetType.DISK_SWAP, "Disk", 0),
                            Triple(CustomWidgetType.KEY_MACRO, "Macro", 0),
                        ).forEach { (wType, lbl, code) ->
                            val sel = widget.type == wType && (wType != CustomWidgetType.GAMEPAD_BUTTON || widget.retroKey == code)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(7.dp))
                                    .clickable {
                                        onUpdate(widget.copy(type = wType, retroKey = code, label = widget.label.ifBlank { lbl }))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(lbl, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (widget.type == CustomWidgetType.KEY_MACRO) {
                        val macroSummary = widget.macroKeys.joinToString(" -> ") { code ->
                            GameControlCatalog.commonKeys.firstOrNull { it.retroKey == code }?.label
                                ?: if (code in 33..126) code.toChar().uppercaseChar().toString() else "#$code"
                        }.ifBlank { stringResource(R.string.profile_macro_empty) }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "${stringResource(R.string.profile_macro_seq)}: $macroSummary",
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.line, RoundedCornerShape(6.dp))
                                        .clickable {
                                            if (widget.macroKeys.isNotEmpty()) {
                                                onUpdate(widget.copy(macroKeys = widget.macroKeys.dropLast(1)))
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text("<-", color = colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.red.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                        .clickable { onUpdate(widget.copy(macroKeys = emptyList())) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(stringResource(R.string.input_clear_all), color = colors.red, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Preset combos
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        GameControlCatalog.presetCombos.forEach { (comboLabel, codes) ->
                            val sel = widget.type == CustomWidgetType.KEY_COMBO && widget.comboKeys == codes
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) Color(0xFF38BDF8) else colors.surface2)
                                    .border(1.dp, if (sel) Color(0xFF38BDF8) else colors.line, RoundedCornerShape(7.dp))
                                    .clickable {
                                        onUpdate(widget.copy(type = CustomWidgetType.KEY_COMBO, comboKeys = codes, label = comboLabel))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(comboLabel, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Keys grid (sets KEY or appends to KEY_MACRO when Macro mode is active)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        GameControlCatalog.commonKeys.forEach { opt ->
                            val sel = (widget.type == CustomWidgetType.KEY && widget.retroKey == opt.retroKey) ||
                                (widget.type == CustomWidgetType.KEY_MACRO && opt.retroKey in widget.macroKeys)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(7.dp))
                                    .clickable {
                                        if (widget.type == CustomWidgetType.KEY_MACRO) {
                                            if (widget.macroKeys.size < 12) {
                                                onUpdate(widget.copy(macroKeys = widget.macroKeys + opt.retroKey))
                                            }
                                        } else {
                                            onUpdate(
                                                widget.copy(
                                                    type = CustomWidgetType.KEY,
                                                    retroKey = opt.retroKey,
                                                    unicodeChar = opt.unicodeChar,
                                                    label = opt.label,
                                                ),
                                            )
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(opt.label, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                1 -> {
                    var selectedCat by remember { mutableStateOf<WindosIconCategory?>(null) }
                    val curIconId = widget.effectiveMagicIconId()
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selectedCat == null) colors.green else colors.surface2)
                                .border(1.dp, if (selectedCat == null) colors.green else colors.line, RoundedCornerShape(7.dp))
                                .clickable { selectedCat = null }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("All (${ALL_WINDOS_MAGIC_ICONS.size})", color = if (selectedCat == null) Color(0xFF05060A) else colors.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        WindosIconCategory.entries.forEach { cat ->
                            val active = selectedCat == cat
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) colors.green else colors.surface2)
                                    .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(7.dp))
                                    .clickable { selectedCat = cat }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(cat.titleEn, color = if (active) Color(0xFF05060A) else colors.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    val visibleIcons = if (selectedCat == null) ALL_WINDOS_MAGIC_ICONS else ALL_WINDOS_MAGIC_ICONS.filter { it.category == selectedCat }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val noneSel = curIconId == null
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(54.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (noneSel) colors.greenDim else colors.surface2)
                                .border(1.dp, if (noneSel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable { onUpdate(widget.copy(icon = CustomControlIcon.NONE, iconId = "none", showIcon = false)) }
                                .padding(vertical = 6.dp, horizontal = 3.dp),
                        ) {
                            Text("Ø", color = colors.text3, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.ctrl_icon_none), color = if (noneSel) colors.green else colors.text2, fontSize = 8.5.sp, maxLines = 1)
                        }
                        visibleIcons.forEach { def ->
                            val sel = curIconId == def.id && widget.showIcon
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(54.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                    .clickable { onUpdate(widget.copy(iconId = def.id, showIcon = true)) }
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                            ) {
                                WindosMagicGlyphView(def, if (sel) colors.green else colors.text, 18.dp)
                                Text(
                                    text = def.label,
                                    color = if (sel) colors.green else colors.text2,
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                2 -> {
                    val isStick = widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK
                    val minSize = if (isStick) 96f else 38f
                    val maxSize = if (isStick) 188f else 116f
                    var sz by remember(widget.id, widget.sizeDp) { mutableFloatStateOf(widget.sizeDp.coerceIn(minSize, maxSize)) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.overlay_scale), color = colors.text, fontSize = 12.sp)
                        Text("${sz.roundToInt()} dp", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                    }
                    Slider(
                        value = sz,
                        onValueChange = {
                            sz = it
                            onUpdate(widget.copy(sizeDp = it))
                        },
                        valueRange = minSize..maxSize,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                    )

                    var opPct by remember(widget.id, widget.opacityPercent) { mutableIntStateOf(widget.opacityPercent.coerceIn(20, 100)) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.overlay_opacity), color = colors.text, fontSize = 12.sp)
                        Text("$opPct%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                    }
                    Slider(
                        value = opPct.toFloat(),
                        onValueChange = {
                            val clamped = it.roundToInt().coerceIn(20, 100)
                            opPct = clamped
                            onUpdate(widget.copy(opacityPercent = clamped))
                        },
                        valueRange = 20f..100f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            CustomWidgetShape.CIRCLE to stringResource(R.string.profile_shape_circle),
                            CustomWidgetShape.ROUNDED to stringResource(R.string.profile_shape_rounded),
                            CustomWidgetShape.PILL to stringResource(R.string.profile_shape_pill),
                            CustomWidgetShape.DIAMOND to stringResource(R.string.profile_shape_diamond),
                            CustomWidgetShape.HEXAGON to stringResource(R.string.profile_shape_hexagon),
                        ).forEach { (sh, lbl) ->
                            val sel = widget.shape == sh
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { onUpdate(widget.copy(shape = sh)) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, color = if (sel) colors.green else colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    var editFillTarget by remember(widget.id) { mutableStateOf(false) }
                    val targetHex = if (editFillTarget) {
                        widget.bgColorHex
                    } else {
                        if (widget.borderColorHex != 0L) widget.borderColorHex else widget.accentHex
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(false to "Border / Accent", true to "Fill").forEach { (isFill, title) ->
                                val active = editFillTarget == isFill
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(7.dp))
                                        .clickable { editFillTarget = isFill }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(title, color = if (active) colors.green else colors.text2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(targetHex))
                                .border(1.5.dp, Color.White, CircleShape),
                        )
                    }

                    val activePalette = if (editFillTarget) GameControlCatalog.bgPalette else GameControlCatalog.accentPalette
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activePalette.forEach { hex ->
                            val sel = targetHex == hex
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable {
                                        if (editFillTarget) {
                                            onUpdate(widget.copy(bgColorHex = hex))
                                        } else {
                                            onUpdate(widget.copy(accentHex = hex, borderColorHex = hex))
                                        }
                                    },
                            )
                        }
                    }

                    val initHsv = remember(widget.id, editFillTarget) { colorLongToHsv(targetHex) }
                    var hue by remember(widget.id, editFillTarget) { mutableFloatStateOf(initHsv[0]) }
                    var sat by remember(widget.id, editFillTarget) { mutableFloatStateOf(initHsv[1]) }
                    var bri by remember(widget.id, editFillTarget) { mutableFloatStateOf(initHsv[2]) }
                    fun applyHsv() {
                        val nextHex = hsvToColorLong(hue, sat, bri)
                        if (editFillTarget) {
                            onUpdate(widget.copy(bgColorHex = nextHex))
                        } else {
                            onUpdate(widget.copy(accentHex = nextHex, borderColorHex = nextHex))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Hue", color = colors.text2, fontSize = 9.5.sp, modifier = Modifier.widthIn(min = 28.dp))
                        Slider(
                            value = hue,
                            onValueChange = { hue = it; applyHsv() },
                            valueRange = 0f..360f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = Color(hsvToColorLong(hue, 1f, 1f)), activeTrackColor = Color(hsvToColorLong(hue, 1f, 1f))),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Sat", color = colors.text2, fontSize = 9.5.sp, modifier = Modifier.widthIn(min = 28.dp))
                        Slider(
                            value = sat,
                            onValueChange = { sat = it; applyHsv() },
                            valueRange = 0f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                        )
                        Text("Val", color = colors.text2, fontSize = 9.5.sp, modifier = Modifier.widthIn(min = 24.dp))
                        Slider(
                            value = bri,
                            onValueChange = { bri = it; applyHsv() },
                            valueRange = 0.08f..1f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                        )
                    }

                    if (widget.type == CustomWidgetType.KEY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.profile_sticky_toggle), color = colors.text, fontSize = 12.sp)
                            WatermelonSwitch(
                                checked = widget.toggleMode,
                                onCheckedChange = { onUpdate(widget.copy(toggleMode = it)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameControlProfileManagerDialog(
    rom: RomEntry,
    activeProfile: GameControlProfile?,
    useCustomOverlay: Boolean,
    onSelectProfile: (GameControlProfile) -> Unit,
    onCreateFromTemplate: (GameProfileTemplateId, String) -> Unit,
    onDuplicateProfile: (GameControlProfile) -> Unit,
    onDeleteProfile: (GameControlProfile) -> Unit,
    onUpdateProfileMeta: (GameControlProfile) -> Unit,
    onUseStandardOverlay: () -> Unit,
    onOpenVisualEditor: (GameControlProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val gameKey = remember(rom) { GameControlProfileStore.canonicalGameKey(rom) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val profiles = remember(refreshTick, activeProfile) { GameControlProfileStore.loadProfiles(context) }
    var newName by remember(rom) { mutableStateOf(rom.cleanTitleBeforeYear.ifBlank { rom.title }.take(24)) }
    var selectedTemplate by remember { mutableStateOf(GameProfileTemplateId.RPG_CLASSIC) }
    var showImportJson by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pause_control_profiles),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.text)
                    }
                }

                // Mode Switch: Standard vs Per-Game Custom
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (!useCustomOverlay) colors.greenDim else colors.surface2)
                            .border(1.2.dp, if (!useCustomOverlay) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .bouncingClickable {
                                onUseStandardOverlay()
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.overlay_mode_standard),
                            color = if (!useCustomOverlay) colors.green else colors.text2,
                            fontFamily = Manrope,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (useCustomOverlay) colors.greenDim else colors.surface2)
                            .border(1.2.dp, if (useCustomOverlay) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .bouncingClickable {
                                val prof = activeProfile ?: GameControlProfileStore.getOrCreateDefaultProfileForGame(context, rom)
                                onSelectProfile(prof)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.overlay_mode_custom),
                            color = if (useCustomOverlay) colors.green else colors.text2,
                            fontFamily = Manrope,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Active profile quick controls (Global Labels ON/OFF + Opacity + Visual Editor)
                if (activeProfile != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = stringResource(R.string.profile_show_all_labels),
                                color = colors.text,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            WatermelonSwitch(
                                checked = activeProfile.showLabels,
                                onCheckedChange = { onUpdateProfileMeta(activeProfile.copy(showLabels = it)) },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .bouncingClickable {
                                    onDismiss()
                                    onOpenVisualEditor(activeProfile)
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.profile_edit_layout),
                                    color = Color(0xFF05060A),
                                    fontFamily = Manrope,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        val exported = GameControlProfileStore.exportProfileJson(activeProfile)
                                        clipboard.setText(AnnotatedString(exported))
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.profile_export_json), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        importJsonText = clipboard.getText()?.text.orEmpty()
                                        showImportJson = true
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                    Text(stringResource(R.string.profile_import_json), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (showImportJson) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = importJsonText,
                            onValueChange = { importJsonText = it },
                            label = { Text(stringResource(R.string.profile_import_json)) },
                            maxLines = 4,
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                textColor = colors.text,
                                focusedBorderColor = colors.green,
                                unfocusedBorderColor = colors.line,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.green)
                                    .clickable {
                                        val imported = GameControlProfileStore.importProfileJson(context, importJsonText, gameKey)
                                        if (imported != null) {
                                            onSelectProfile(imported)
                                            showImportJson = false
                                            refreshTick++
                                        }
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.save), color = Color(0xFF05060A), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                    .clickable { showImportJson = false }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.cancel), color = colors.text2, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Existing profiles list
                if (profiles.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        profiles.forEach { prof ->
                            val isActive = activeProfile?.id == prof.id
                            val isBoundHere = gameKey in prof.boundGameKeys
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isActive) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (isActive) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onSelectProfile(prof)
                                        refreshTick++
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = prof.name,
                                        color = if (isActive) colors.green else colors.text,
                                        fontFamily = Manrope,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = if (isBoundHere) {
                                        "${stringResource(R.string.profile_autoload_badge)} - ${prof.widgetsPortrait.size} / ${prof.widgetsLandscape.size}"
                                    } else {
                                        "${prof.widgetsPortrait.size} / ${prof.widgetsLandscape.size}"
                                    }
                                    Text(sub, color = colors.text3, fontSize = 10.5.sp, maxLines = 1)
                                }
                                IconButton(
                                    onClick = {
                                        onSelectProfile(prof)
                                        onDismiss()
                                        onOpenVisualEditor(prof)
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onDuplicateProfile(prof)
                                        refreshTick++
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.text2, modifier = Modifier.size(15.dp))
                                }
                                IconButton(
                                    onClick = {
                                        onDeleteProfile(prof)
                                        refreshTick++
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Create New Profile Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profile_create_new),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.profile_name_hint)) },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GameProfileTemplateId.entries.forEach { tpl ->
                            val sel = selectedTemplate == tpl
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { selectedTemplate = tpl }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(tpl.titleRes),
                                    color = if (sel) Color(0xFF05060A) else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.red)
                            .bouncingClickable {
                                val finalName = newName.trim().ifBlank { rom.cleanTitleBeforeYear.ifBlank { "Custom" } }
                                onCreateFromTemplate(selectedTemplate, finalName)
                                refreshTick++
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.profile_create_and_bind),
                            color = Color.White,
                            fontFamily = Manrope,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
