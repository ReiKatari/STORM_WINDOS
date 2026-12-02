package com.stormwindos.emulator.ui.emulator.overlay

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LabelOff
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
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

private fun widgetShapeObj(shape: CustomWidgetShape): Shape = when (shape) {
    CustomWidgetShape.CIRCLE -> CircleShape
    CustomWidgetShape.ROUNDED -> RoundedCornerShape(14.dp)
    CustomWidgetShape.PILL -> RoundedCornerShape(50)
}

private fun widgetDimsDp(widget: CustomOverlayWidget): Pair<Float, Float> = when {
    widget.type == CustomWidgetType.DPAD -> widget.sizeDp.coerceIn(96f, 176f) to widget.sizeDp.coerceIn(96f, 176f)
    widget.shape == CustomWidgetShape.PILL -> (widget.sizeDp * 1.42f).coerceIn(58f, 148f) to (widget.sizeDp * 0.78f).coerceIn(36f, 82f)
    else -> widget.sizeDp.coerceIn(40f, 108f) to widget.sizeDp.coerceIn(40f, 108f)
}

@Composable
fun CustomGameControlOverlay(
    system: ConsoleSystem,
    profile: GameControlProfile,
    isLandscape: Boolean,
    showVirtualKeyboard: Boolean,
    touchMouseEnabled: Boolean,
    mouseSensitivity: Float,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onGamepadMaskChanged: (Int) -> Unit,
    onSendRetroKey: (retroKey: Int, pressed: Boolean, unicodeChar: Int) -> Unit,
    onSendMouseDelta: (dx: Int, dy: Int, buttonsMask: Int) -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onSendSpecialKey: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val widgets = if (isLandscape) profile.widgetsLandscape else profile.widgetsPortrait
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(system, mouseSensitivity) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onSendMouseDelta(
                                (dragAmount.x * mouseSensitivity).roundToInt(),
                                (dragAmount.y * mouseSensitivity).roundToInt(),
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
                    var lastDir by remember(widget.id) { mutableIntStateOf(0) }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                            .size(wDp.dp, hDp.dp)
                            .alpha(alpha)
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
                } else {
                    var pressed by remember(widget.id) { mutableStateOf(false) }
                    val isToggled = stickyActive[widget.id] == true
                    val shape = widgetShapeObj(widget.shape)
                    val bgColor = when {
                        pressed || isToggled -> accent.copy(alpha = 0.78f)
                        else -> Color(0xB2121624)
                    }
                    val borderColor = if (pressed || isToggled) Color.White else accent.copy(alpha = 0.85f)
                    val iconVec = if (widget.showIcon) widget.icon.vectorIconOrNull() else null

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                            .size(wDp.dp, hDp.dp)
                            .alpha(alpha)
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
                                                CustomWidgetType.QUICK_SAVE -> if (downNow) onQuickSave()
                                                CustomWidgetType.QUICK_LOAD -> if (downNow) onQuickLoad()
                                                CustomWidgetType.KEYBOARD_TOGGLE -> if (downNow) onToggleKeyboard()
                                                CustomWidgetType.MOUSE_TOGGLE -> if (downNow) onToggleMouse()
                                                CustomWidgetType.DPAD -> {}
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            iconVec != null && shouldShowLabel -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = widget.label,
                                        tint = Color.White,
                                        modifier = Modifier.size((hDp * 0.34f).coerceIn(14f, 24f).dp),
                                    )
                                    Text(
                                        text = widget.label,
                                        color = Color.White,
                                        fontFamily = Manrope,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            iconVec != null -> {
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = widget.label,
                                    tint = Color.White,
                                    modifier = Modifier.size((hDp * 0.44f).coerceIn(18f, 28f).dp),
                                )
                            }
                            else -> {
                                Text(
                                    text = widget.label,
                                    color = Color.White,
                                    fontFamily = Manrope,
                                    fontSize = if (widget.label.length > 4) 10.sp else 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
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
    var draft by remember(profile.id) { mutableStateOf(profile) }
    var selectedWidgetId by remember(profile.id) { mutableStateOf<String?>(null) }
    var showTemplatePicker by remember { mutableStateOf(false) }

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
            val shape = if (widget.type == CustomWidgetType.DPAD) CircleShape else widgetShapeObj(widget.shape)
            val shouldShowLabel = (widget.showLabel ?: draft.showLabels) && widget.label.isNotBlank()
            val iconVec = if (widget.showIcon) widget.icon.vectorIconOrNull() else null

            Box(
                modifier = Modifier
                    .offset { IntOffset(tlX.roundToInt(), tlY.roundToInt()) }
                    .size(wDp.dp, hDp.dp)
                    .clip(shape)
                    .background(if (isSel) accent.copy(alpha = 0.36f) else Color(0xCC121624))
                    .border(if (isSel) 2.5.dp else 1.4.dp, if (isSel) colors.green else accent, shape)
                    .clickable { selectedWidgetId = widget.id }
                    .pointerInput(widget.id, isLandscape, maxW, maxH) {
                        detectDragGestures { change, drag ->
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
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (widget.type == CustomWidgetType.DPAD) {
                    Text(
                        text = if (shouldShowLabel) widget.label else widget.dpadMode,
                        color = Color.White,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else if (iconVec != null && shouldShowLabel) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(iconVec, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(widget.label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                } else if (iconVec != null) {
                    Icon(iconVec, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                } else {
                    Text(widget.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // Top Editor Toolbar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface.copy(alpha = 0.94f))
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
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
                    xFraction = 0.50f,
                    yFraction = 0.45f,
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
                    val copy = selectedWidget.copy(
                        id = "btn_${UUID.randomUUID().toString().take(6)}",
                        xFraction = (selectedWidget.xFraction + 0.08f).coerceAtMost(0.88f),
                        yFraction = (selectedWidget.yFraction - 0.08f).coerceAtLeast(0.22f),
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

                    // Special actions (Mouse L/R, Gamepad DPad/A/B, Quick Save/Load)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(
                            Triple(CustomWidgetType.MOUSE_LEFT, "LMB", 0),
                            Triple(CustomWidgetType.MOUSE_RIGHT, "RMB", 0),
                            Triple(CustomWidgetType.GAMEPAD_BUTTON, "Pad A", NativeCore.KEY_A),
                            Triple(CustomWidgetType.GAMEPAD_BUTTON, "Pad B", NativeCore.KEY_B),
                            Triple(CustomWidgetType.QUICK_SAVE, "Save", 0),
                            Triple(CustomWidgetType.QUICK_LOAD, "Load", 0),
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

                    // Keys grid
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        GameControlCatalog.commonKeys.forEach { opt ->
                            val sel = widget.type == CustomWidgetType.KEY && widget.retroKey == opt.retroKey
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(7.dp))
                                    .clickable {
                                        onUpdate(
                                            widget.copy(
                                                type = CustomWidgetType.KEY,
                                                retroKey = opt.retroKey,
                                                unicodeChar = opt.unicodeChar,
                                                label = opt.label,
                                            ),
                                        )
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(opt.label, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                1 -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomControlIcon.entries.forEach { ic ->
                            val sel = widget.icon == ic && (widget.showIcon || ic == CustomControlIcon.NONE)
                            val vec = ic.vectorIconOrNull()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(56.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                    .clickable {
                                        onUpdate(
                                            widget.copy(
                                                icon = ic,
                                                showIcon = ic != CustomControlIcon.NONE,
                                            ),
                                        )
                                    }
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                            ) {
                                if (vec != null) {
                                    Icon(vec, contentDescription = null, tint = if (sel) colors.green else colors.text, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("Ø", color = colors.text3, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = stringResource(ic.labelRes),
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
                    val minSize = if (widget.type == CustomWidgetType.DPAD) 96f else 42f
                    val maxSize = if (widget.type == CustomWidgetType.DPAD) 172f else 96f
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

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            CustomWidgetShape.CIRCLE to stringResource(R.string.profile_shape_circle),
                            CustomWidgetShape.ROUNDED to stringResource(R.string.profile_shape_rounded),
                            CustomWidgetShape.PILL to stringResource(R.string.profile_shape_pill),
                        ).forEach { (sh, lbl) ->
                            val sel = widget.shape == sh
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { onUpdate(widget.copy(shape = sh)) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(lbl, color = if (sel) colors.green else colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GameControlCatalog.accentPalette.forEach { hex ->
                            val sel = widget.accentHex == hex
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Black.copy(alpha = 0.4f), CircleShape)
                                    .clickable { onUpdate(widget.copy(accentHex = hex)) },
                            )
                        }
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
    val gameKey = remember(rom) { GameControlProfileStore.canonicalGameKey(rom) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val profiles = remember(refreshTick, activeProfile) { GameControlProfileStore.loadProfiles(context) }
    var newName by remember(rom) { mutableStateOf(rom.cleanTitleBeforeYear.ifBlank { rom.title }.take(24)) }
    var selectedTemplate by remember { mutableStateOf(GameProfileTemplateId.RPG_CLASSIC) }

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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
