@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormwindos.emulator.ui.emulator.overlay
import androidx.compose.material.IconButton

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.atan2
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
import com.stormwindos.emulator.ui.emulator.skin.Skin3DRepository
import com.stormwindos.emulator.ui.emulator.skin.Skin3DTouchAlignmentMapper
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.stormgames.windos.NativeCore
import kotlin.math.hypot
import kotlin.math.roundToInt
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upload

private fun resolveEffectivePreset(system: ConsoleSystem, presetKey: String): OverlayLayoutPreset {
    val parsed = OverlayLayoutPreset.fromKey(presetKey)
    if (parsed != OverlayLayoutPreset.CUSTOM) return parsed
    return when (system) {
        ConsoleSystem.TANDY_VIS -> OverlayLayoutPreset.TANDY_VIS_REMOTE
        ConsoleSystem.SPECTRAVIDEO_SV318 -> OverlayLayoutPreset.SVI_JOYSTICK
        ConsoleSystem.WINDOWS_3X, ConsoleSystem.WINDOWS_9X -> OverlayLayoutPreset.WINDOWS_MOUSE
        ConsoleSystem.MSX, ConsoleSystem.MSX2, ConsoleSystem.MSX2_PLUS, ConsoleSystem.MSX_TURBO_R -> OverlayLayoutPreset.MSX_COMPUTER
        else -> OverlayLayoutPreset.PC_GAMEPAD
    }
}

/**
 * Sleek translucent icon-only top bar shared across Standard & Per-Game Custom Overlays.
 */
internal fun computeWindosPortraitDockRect(
    screenRect: Rect,
    portraitControlsTopPx: Float,
    containerW: Float,
    containerH: Float,
    safeLeftPx: Float,
    safeTopPx: Float,
    safeRightPx: Float,
    dockHeightPx: Float,
    densityPx: Float,
): Rect {
    val d = densityPx.coerceIn(1.0f, 4.5f)
    val gapPx = 6f * d
    val maxDockBottom = (if (portraitControlsTopPx > 0f) portraitControlsTopPx - gapPx else containerH - gapPx)
        .coerceAtLeast(safeTopPx + dockHeightPx)
    val dockTop = if (!screenRect.isEmpty && screenRect.bottom > 1f) {
        (screenRect.bottom + gapPx)
            .coerceAtMost((maxDockBottom - dockHeightPx).coerceAtLeast(screenRect.bottom + 1f))
            .coerceAtLeast(screenRect.bottom + 1f)
    } else {
        (maxDockBottom - dockHeightPx).coerceAtLeast(safeTopPx)
    }
    return Rect(
        left = safeLeftPx,
        top = dockTop,
        right = (containerW - safeRightPx).coerceAtLeast(safeLeftPx + 100f),
        bottom = dockTop + dockHeightPx,
    )
}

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
    profile: SystemOverlayProfile? = null,
    rewindActive: Boolean = false,
    fastForwardActive: Boolean = false,
    diskCount: Int = 0,
    onRewindChange: (Boolean) -> Unit = {},
    onToggleFastForward: () -> Unit = {},
    onFastForwardChange: ((Boolean) -> Unit)? = null,
    onTakeScreenshot: () -> Unit = {},
    onSwapDisk: () -> Unit = {},
    onCycleLeftControlMode: () -> Unit = {},
    onToggleLeftHanded: () -> Unit = {},
    onRewindRadialStart: (Offset) -> Unit = {},
    onRewindRadialMove: (Offset) -> Unit = {},
    onRewindRadialEnd: () -> Unit = {},
    onFastForwardRadialStart: (Offset) -> Unit = {},
    onFastForwardRadialMove: (Offset) -> Unit = {},
    onFastForwardRadialEnd: () -> Unit = {},
    screenRect: Rect = Rect.Zero,
    portraitControlsTopPx: Float = 0f,
) {
    val style = remember(buttonStyleKey) { ButtonThemeManager.resolve(buttonStyleKey) }
    val safeAlpha = alpha.coerceIn(0.25f, 1.0f)
    val hidden = profile?.hiddenControls ?: emptySet()
    val cfg = LocalConfiguration.current
    val isLandscape = cfg.screenWidthDp > cfg.screenHeightDp
    val leftMode = profile?.let { if (it.leftControlMode in 0..2) it.leftControlMode else if (it.useAnalogLeftStick) 1 else 0 } ?: 0
    val leftHanded = profile?.leftHanded ?: false

    val crimsonAccent = Color(0xFFEF4444)
    val hotkeyScale = (profile?.overlayScale ?: 1.0f).coerceIn(0.70f, 1.40f)
    val desiredBtnDp = (46.dp * hotkeyScale).coerceIn(44.dp, 54.dp)
    val symmetricBtnDp = minOf(desiredBtnDp, 46.dp).coerceIn(36.dp, 54.dp)
    val wingScale = (symmetricBtnDp.value / 38f).coerceIn(0.94f, 1.42f)
    val dockBarRect = androidx.compose.ui.geometry.Rect(0f, 0f, 1080f, 52f)
    var platformPanelExpanded by remember { mutableStateOf(false) }
    val stickModeIcon = when (leftMode) {
        2 -> Icons.Filled.ControlCamera
        1 -> Icons.Filled.SportsEsports
        else -> Icons.Filled.Gamepad
    }

    val menuDesc = stringResource(R.string.a11y_hotkey_menu)
    val saveDesc = stringResource(R.string.a11y_hotkey_save)
    val loadDesc = stringResource(R.string.a11y_hotkey_load)
    val ffDesc = stringResource(R.string.a11y_hotkey_ff)
    val rewindDesc = stringResource(R.string.a11y_hotkey_rewind)
    val screenshotDesc = stringResource(R.string.a11y_hotkey_screenshot)
    val modeDesc = stringResource(R.string.a11y_hotkey_mode)
    val swapDesc = stringResource(R.string.a11y_hotkey_swap)
    val kbdDesc = stringResource(R.string.qbtn_kbd)
    val mouseDesc = stringResource(R.string.ctrl_direct_touch_mouse)
    val diskDesc = stringResource(R.string.qbtn_disk)
    val customOverlayDesc = stringResource(R.string.overlay_switch_mode_desc)
    val editLayoutDesc = stringResource(R.string.profile_edit_layout)
    val moreDesc = stringResource(R.string.a11y_hotkey_more)

    if (!isLandscape) {
        // PortraitDockBar: canonical single-row 8-circle hotkey dock strictly BELOW gameRect.bottom
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            val safeLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
            val safeTopPx = safeInsets.getTop(density).toFloat()
            val safeRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
            val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val dockHeightDp = 46.dp
            val dockHeightPx = with(density) { dockHeightDp.toPx() }
            val computedDock = computeWindosPortraitDockRect(
                screenRect = screenRect,
                portraitControlsTopPx = portraitControlsTopPx,
                containerW = containerW,
                containerH = containerH,
                safeLeftPx = safeLeftPx,
                safeTopPx = safeTopPx,
                safeRightPx = safeRightPx,
                dockHeightPx = dockHeightPx,
                densityPx = density.density,
            )
            val dockWDp = with(density) { computedDock.width.toDp() }
            val portraitSlots = listOfNotNull(
                "MENU".takeIf { "menu" !in hidden && (profile?.showMenuBtn != false) },
                "QUICK_SAVE".takeIf { "qsave" !in hidden && (profile?.showQuickSaveBtn != false) },
                "QUICK_LOAD".takeIf { "qload" !in hidden && (profile?.showQuickLoadBtn != false) },
                "FAST_FORWARD".takeIf { "ff" !in hidden && (profile?.showFastForwardBtn != false) },
                "REWIND".takeIf { "rewind" !in hidden && (profile?.showRewindBtn != false) },
                "SCREENSHOT".takeIf { "screenshot" !in hidden && (profile?.showScreenshotBtn != false) },
                "MODE".takeIf { true },
                "SWAP".takeIf { true },
            ).take(8).toSet()
            val portCount = portraitSlots.size.coerceIn(1, 8)
            val availW = (dockWDp - 16.dp).coerceAtLeast(80.dp)
            val desiredGap = (6.dp * hotkeyScale).coerceIn(4.dp, 8.dp)
            val desiredPortBtn = (34.dp * hotkeyScale).coerceIn(28.dp, 38.dp)
            val portGap = if (portCount <= 1) 0.dp else ((availW - desiredPortBtn * portCount) / (portCount - 1)).coerceIn(4.dp, desiredGap)
            val maxFitPortBtn = if (portCount <= 1) availW else (availW - portGap * (portCount - 1)) / portCount
            val portBtnDp = minOf(desiredPortBtn, maxFitPortBtn).coerceIn(28.dp, 38.dp)
            val portScale = (portBtnDp.value / 36f).coerceIn(0.75f, 1.05f)

            Row(
                modifier = Modifier
                    .offset { IntOffset(computedDock.left.roundToInt(), computedDock.top.roundToInt()) }
                    .size(dockWDp, dockHeightDp)
                    .background(Color(0xEB0B0F1A), RectangleShape)
                    .drawBehind {
                        val strokePx = 0.8.dp.toPx()
                        val hairline = crimsonAccent.copy(alpha = 0.34f)
                        drawRect(color = hairline, topLeft = Offset.Zero, size = Size(size.width, strokePx))
                        drawRect(color = hairline, topLeft = Offset(0f, size.height - strokePx), size = Size(size.width, strokePx))
                    }
                    .padding(horizontal = 8.dp)
                    .alpha(safeAlpha.coerceIn(0.55f, 1.0f)),
                horizontalArrangement = Arrangement.spacedBy(portGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if ("MENU" in portraitSlots) {
                    StormDrawerIconButton(menuDesc, style, Color.White, false, portScale, sizeDp = portBtnDp, onClick = onOpenMenu) { tint ->
                        Icon(Icons.Filled.Menu, contentDescription = menuDesc, tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
                if ("QUICK_SAVE" in portraitSlots) {
                    StormDrawerIconButton(saveDesc, style, Color(0xFF38BDF8), false, portScale, sizeDp = portBtnDp, onClick = onQuickSave) { tint ->
                        Icon(Icons.Filled.Save, contentDescription = saveDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("QUICK_LOAD" in portraitSlots) {
                    StormDrawerIconButton(loadDesc, style, Color(0xFFA855F7), false, portScale, sizeDp = portBtnDp, onClick = onQuickLoad) { tint ->
                        Icon(Icons.Filled.Upload, contentDescription = loadDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("FAST_FORWARD" in portraitSlots) {
                    OverlaySpeedHotkeyButton(
                        kind = SpeedHotkeyKind.FAST_FORWARD,
                        contentDescription = ffDesc,
                        style = style,
                        active = fastForwardActive,
                        scale = portScale,
                        sizeDp = portBtnDp,
                        onSetActive = { next ->
                            if (onFastForwardChange != null) onFastForwardChange(next)
                            else if (next != fastForwardActive) onToggleFastForward()
                        },
                        onDoubleTapWheelStart = onFastForwardRadialStart,
                        onDoubleTapWheelMove = onFastForwardRadialMove,
                        onDoubleTapWheelEnd = onFastForwardRadialEnd,
                    ) { tint ->
                        Icon(Icons.Filled.FastForward, contentDescription = ffDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("REWIND" in portraitSlots) {
                    OverlaySpeedHotkeyButton(
                        kind = SpeedHotkeyKind.REWIND,
                        contentDescription = rewindDesc,
                        style = style,
                        active = rewindActive,
                        scale = portScale,
                        sizeDp = portBtnDp,
                        onSetActive = onRewindChange,
                        onDoubleTapWheelStart = onRewindRadialStart,
                        onDoubleTapWheelMove = onRewindRadialMove,
                        onDoubleTapWheelEnd = onRewindRadialEnd,
                    ) { tint ->
                        Icon(Icons.Filled.History, contentDescription = rewindDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("SCREENSHOT" in portraitSlots) {
                    StormDrawerIconButton(screenshotDesc, style, Color(0xFF00E5FF), false, portScale, sizeDp = portBtnDp, onClick = onTakeScreenshot) { tint ->
                        Icon(Icons.Filled.CameraAlt, contentDescription = screenshotDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("MODE" in portraitSlots) {
                    StormDrawerIconButton(modeDesc, style, crimsonAccent, leftMode != 0, portScale, sizeDp = portBtnDp, onClick = onCycleLeftControlMode) { tint ->
                        Icon(imageVector = stickModeIcon, contentDescription = modeDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
                if ("SWAP" in portraitSlots) {
                    StormDrawerIconButton(swapDesc, style, crimsonAccent, leftHanded, portScale, sizeDp = portBtnDp, onClick = onToggleLeftHanded) { tint ->
                        Icon(Icons.Filled.SwapHoriz, contentDescription = swapDesc, tint = tint, modifier = Modifier.size(17.dp))
                    }
                }
            }
            if ("kbd" !in hidden || "mouse" !in hidden || ("disk" !in hidden && diskCount > 1)) {
                Column(
                    modifier = Modifier
                        .offset { IntOffset(0, (computedDock.bottom + with(density) { 4.dp.toPx() }).roundToInt()) }
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StormDrawerIconButton(moreDesc, style, Color(0xFF00E5FF), platformPanelExpanded || showVirtualKeyboard || touchMouseEnabled, portScale, sizeDp = 28.dp, onClick = { platformPanelExpanded = !platformPanelExpanded }) { tint ->
                        Icon(
                            imageVector = if (platformPanelExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = moreDesc,
                            tint = tint,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (platformPanelExpanded) {
                        Row(
                            modifier = Modifier
                                .background(Color(0xF00B0F1A), RoundedCornerShape(999.dp))
                                .border(0.9.dp, Color(0xFF00E5FF).copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if ("kbd" !in hidden) {
                                StormDrawerIconButton(kbdDesc, style, Color(0xFF00E5FF), showVirtualKeyboard, portScale, sizeDp = 30.dp, onClick = onToggleKeyboard) { tint ->
                                    StormKeyboardVectorIcon(tint = tint, active = showVirtualKeyboard, modifier = Modifier.size(17.dp))
                                }
                            }
                            if ("mouse" !in hidden) {
                                StormDrawerIconButton(mouseDesc, style, Color(0xFF22C55E), touchMouseEnabled, portScale, sizeDp = 30.dp, onClick = onToggleMouse) { tint ->
                                    Icon(Icons.Rounded.Mouse, contentDescription = mouseDesc, tint = tint, modifier = Modifier.size(16.dp))
                                }
                            }
                            if ("disk" !in hidden && diskCount > 1) {
                                StormDrawerIconButton(diskDesc, style, Color(0xFFFACC15), false, portScale, sizeDp = 30.dp, onClick = onSwapDisk) { tint ->
                                    Icon(Icons.Rounded.Album, contentDescription = diskDesc, tint = tint, modifier = Modifier.size(16.dp))
                                }
                            }
                            StormDrawerIconButton(
                                contentDescription = customOverlayDesc,
                                style = style,
                                accentColor = Color(0xFF22C55E),
                                highlighted = useCustomOverlay,
                                scale = portScale,
                                sizeDp = 30.dp,
                                onClick = onToggleOverlayMode,
                                onLongClick = onOpenProfileManager,
                            ) { tint ->
                                Icon(
                                    imageVector = Icons.Rounded.DashboardCustomize,
                                    contentDescription = customOverlayDesc,
                                    tint = if (hasCustomProfile && useCustomOverlay) Color(0xFF22C55E) else tint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            StormDrawerIconButton(editLayoutDesc, style, crimsonAccent, false, portScale, sizeDp = 30.dp, onClick = onEditCustomProfile) { tint ->
                                Icon(Icons.Rounded.Edit, contentDescription = editLayoutDesc, tint = tint, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    } else {
        // LandscapeWingHotkeysGrid: Symmetric 4+4 top-left and top-right wings (unified 46.dp, bezel-invariant edge anchor)
        val bezelInvariantRail = true
        val edgeAnchorMargin = 6.dp
        Box(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .stormTopSystemBarPadding()
                    .stormHorizontalSafePadding()
                    .padding(horizontal = if (bezelInvariantRail) edgeAnchorMargin else 6.dp)
                    .padding(top = 6.dp)
                    .alpha(safeAlpha.coerceIn(0.55f, 1.0f)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if ("menu" !in hidden && (profile?.showMenuBtn != false)) {
                            StormDrawerIconButton(menuDesc, style, Color.White, false, wingScale, sizeDp = symmetricBtnDp, onClick = onOpenMenu) { tint ->
                                Icon(Icons.Filled.Menu, contentDescription = menuDesc, tint = tint, modifier = Modifier.size(20.dp))
                            }
                        }
                        if ("qsave" !in hidden && (profile?.showQuickSaveBtn != false)) {
                            StormDrawerIconButton(saveDesc, style, Color(0xFF38BDF8), false, wingScale, sizeDp = symmetricBtnDp, onClick = onQuickSave) { tint ->
                                Icon(Icons.Filled.Save, contentDescription = saveDesc, tint = tint, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if ("qload" !in hidden && (profile?.showQuickLoadBtn != false)) {
                            StormDrawerIconButton(loadDesc, style, Color(0xFFA855F7), false, wingScale, sizeDp = symmetricBtnDp, onClick = onQuickLoad) { tint ->
                                Icon(Icons.Filled.Upload, contentDescription = loadDesc, tint = tint, modifier = Modifier.size(19.dp))
                            }
                        }
                        if ("ff" !in hidden && (profile?.showFastForwardBtn != false)) {
                            OverlaySpeedHotkeyButton(
                                kind = SpeedHotkeyKind.FAST_FORWARD,
                                contentDescription = ffDesc,
                                style = style,
                                active = fastForwardActive,
                                scale = wingScale,
                                sizeDp = symmetricBtnDp,
                                onSetActive = { next ->
                                    if (onFastForwardChange != null) onFastForwardChange(next)
                                    else if (next != fastForwardActive) onToggleFastForward()
                                },
                                onDoubleTapWheelStart = onFastForwardRadialStart,
                                onDoubleTapWheelMove = onFastForwardRadialMove,
                                onDoubleTapWheelEnd = onFastForwardRadialEnd,
                            ) { tint ->
                                Icon(Icons.Filled.FastForward, contentDescription = ffDesc, tint = tint, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if ("rewind" !in hidden && (profile?.showRewindBtn != false)) {
                            OverlaySpeedHotkeyButton(
                                kind = SpeedHotkeyKind.REWIND,
                                contentDescription = rewindDesc,
                                style = style,
                                active = rewindActive,
                                scale = wingScale,
                                sizeDp = symmetricBtnDp,
                                onSetActive = onRewindChange,
                                onDoubleTapWheelStart = onRewindRadialStart,
                                onDoubleTapWheelMove = onRewindRadialMove,
                                onDoubleTapWheelEnd = onRewindRadialEnd,
                            ) { tint ->
                                Icon(Icons.Filled.History, contentDescription = rewindDesc, tint = tint, modifier = Modifier.size(19.dp))
                            }
                        }
                        if ("screenshot" !in hidden && (profile?.showScreenshotBtn != false)) {
                            StormDrawerIconButton(screenshotDesc, style, Color(0xFF00E5FF), false, wingScale, sizeDp = symmetricBtnDp, onClick = onTakeScreenshot) { tint ->
                                Icon(Icons.Filled.CameraAlt, contentDescription = screenshotDesc, tint = tint, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StormDrawerIconButton(modeDesc, style, crimsonAccent, leftMode != 0, wingScale, sizeDp = symmetricBtnDp, onClick = onCycleLeftControlMode) { tint ->
                            Icon(imageVector = stickModeIcon, contentDescription = modeDesc, tint = tint, modifier = Modifier.size(19.dp))
                        }
                        StormDrawerIconButton(swapDesc, style, crimsonAccent, leftHanded, wingScale, sizeDp = symmetricBtnDp, onClick = onToggleLeftHanded) { tint ->
                            Icon(Icons.Filled.SwapHoriz, contentDescription = swapDesc, tint = tint, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
            if ("kbd" !in hidden || "mouse" !in hidden || ("disk" !in hidden && diskCount > 1)) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (platformPanelExpanded) {
                        Row(
                            modifier = Modifier
                                .background(Color(0xF00B0F1A), RoundedCornerShape(999.dp))
                                .border(0.9.dp, Color(0xFF00E5FF).copy(alpha = 0.42f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if ("kbd" !in hidden) {
                                StormDrawerIconButton(kbdDesc, style, Color(0xFF00E5FF), showVirtualKeyboard, wingScale, sizeDp = 34.dp, onClick = onToggleKeyboard) { tint ->
                                    StormKeyboardVectorIcon(tint = tint, active = showVirtualKeyboard, modifier = Modifier.size(19.dp))
                                }
                            }
                            if ("mouse" !in hidden) {
                                StormDrawerIconButton(mouseDesc, style, Color(0xFF22C55E), touchMouseEnabled, wingScale, sizeDp = 34.dp, onClick = onToggleMouse) { tint ->
                                    Icon(Icons.Rounded.Mouse, contentDescription = mouseDesc, tint = tint, modifier = Modifier.size(18.dp))
                                }
                            }
                            if ("disk" !in hidden && diskCount > 1) {
                                StormDrawerIconButton(diskDesc, style, Color(0xFFFACC15), false, wingScale, sizeDp = 34.dp, onClick = onSwapDisk) { tint ->
                                    Icon(Icons.Rounded.Album, contentDescription = diskDesc, tint = tint, modifier = Modifier.size(18.dp))
                                }
                            }
                            StormDrawerIconButton(
                                contentDescription = customOverlayDesc,
                                style = style,
                                accentColor = Color(0xFF22C55E),
                                highlighted = useCustomOverlay,
                                scale = wingScale,
                                sizeDp = 34.dp,
                                onClick = onToggleOverlayMode,
                                onLongClick = onOpenProfileManager,
                            ) { tint ->
                                Icon(
                                    imageVector = Icons.Rounded.DashboardCustomize,
                                    contentDescription = customOverlayDesc,
                                    tint = if (hasCustomProfile && useCustomOverlay) Color(0xFF22C55E) else tint,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            StormDrawerIconButton(editLayoutDesc, style, crimsonAccent, false, wingScale, sizeDp = 34.dp, onClick = onEditCustomProfile) { tint ->
                                Icon(Icons.Rounded.Edit, contentDescription = editLayoutDesc, tint = tint, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    StormDrawerIconButton(moreDesc, style, Color(0xFF00E5FF), platformPanelExpanded || showVirtualKeyboard || touchMouseEnabled, wingScale, sizeDp = 34.dp, onClick = { platformPanelExpanded = !platformPanelExpanded }) { tint ->
                        Icon(
                            imageVector = if (platformPanelExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = moreDesc,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
    @Suppress("UNUSED_VARIABLE")
    val unusedDock = dockBarRect
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StormDrawerIconButton(
    contentDescription: String,
    style: WindosButtonStyle,
    accentColor: Color,
    highlighted: Boolean,
    scale: Float = 1.0f,
    sizeDp: Dp = Dp.Unspecified,
    pulseWhenActive: Boolean = false,
    itemAlpha: Float = 1.0f,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    content: @Composable (tint: Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val visualActive = highlighted || isPressed
    val borderGlow = Color(0xFFEF4444)
    val activeAccent = lerp(borderGlow, accentColor, 0.35f)
    val idleBg = Color(0xCC111827)
    val bgColor by animateColorAsState(
        targetValue = if (visualActive) lerp(idleBg, activeAccent, 0.30f) else idleBg,
        animationSpec = tween(220),
        label = "windosHkBg_$contentDescription",
    )
    val borderColor by animateColorAsState(
        targetValue = if (visualActive) activeAccent else borderGlow.copy(alpha = 0.44f),
        animationSpec = tween(220),
        label = "windosHkBorder_$contentDescription",
    )
    val tint by animateColorAsState(
        targetValue = if (visualActive) lerp(activeAccent, Color.White, 0.25f) else accentColor,
        animationSpec = tween(220),
        label = "windosHkTint_$contentDescription",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (visualActive) 1f else 0f,
        animationSpec = tween(220),
        label = "windosHkGlow_$contentDescription",
    )
    val scaleAnim by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.08f
            highlighted -> 1.05f
            else -> 1.0f
        },
        animationSpec = tween(220),
        label = "windosHkScale_$contentDescription",
    )
    val pulseAlpha = if (highlighted && pulseWhenActive) {
        val transition = rememberInfiniteTransition(label = "windosHkPulse_$contentDescription")
        val p by transition.animateFloat(
            initialValue = 0.48f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "windosHkPulsePhase_$contentDescription",
        )
        p
    } else {
        1.0f
    }
    val shape = CircleShape
    val btnSizeDp = if (sizeDp != Dp.Unspecified) sizeDp else (46.dp * scale.coerceIn(0.6f, 1.45f))

    Box(
        modifier = Modifier
            .size(btnSizeDp)
            .semantics {
                if (contentDescription.isNotBlank()) {
                    this.contentDescription = contentDescription
                }
            }
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    val haloR = size.minDimension * (0.68f + 0.14f * pulseAlpha)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAccent.copy(alpha = 0.42f * glowAlpha * pulseAlpha), Color.Transparent),
                            center = center,
                            radius = haloR,
                        ),
                        radius = haloR,
                        center = center,
                    )
                }
            }
            .alpha(itemAlpha.coerceIn(0.2f, 1.0f))
            .clip(shape)
            .background(bgColor)
            .border(if (visualActive) 1.6.dp else 1.0.dp, borderColor, shape)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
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
    mouseAbsoluteMode: Boolean = profile.mouseAbsoluteMode,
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
    onOpenMenu: () -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onSendSpecialKey: (Int) -> Unit = {},
    onResetVrHead: () -> Unit = {},
    onToggleVrMode: () -> Unit = {},
    onSwapDisk: () -> Unit = {},
    modifier: Modifier = Modifier,
    skinId: WindosSkinId = WindosSkinId.NONE,
    skinKeyOverride: String? = null,
    dpadStyleOverride: String = "",
) {
    if (!profile.showVirtualControls && !showVirtualKeyboard && !touchMouseEnabled) {
        return
    }

    val layout = if (isLandscape) profile.landscapeLayout else profile.portraitLayout
    val buttonStyle = remember(profile.buttonStyle, profile.customAccentColorHex) {
        OverlayCustomizationKit.applyAccentTint(ButtonThemeManager.resolve(profile.buttonStyle), profile.customAccentColorHex)
    }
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
        val layoutDirection = LocalLayoutDirection.current
        val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val insetLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
        val insetTopPx = safeInsets.getTop(density).toFloat()
        val insetRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
        val insetBottomPx = safeInsets.getBottom(density).toFloat()
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val safeMarginPx = with(density) { (if (isLandscape) 6.dp else 10.dp).toPx() }
        val leftSafePx = insetLeftPx + safeMarginPx
        val rightSafePx = insetRightPx + safeMarginPx
        val landscapeHotkeyReservePx = if (isLandscape) with(density) { 116.dp.toPx() } else with(density) { 54.dp.toPx() }
        val topSafePx = insetTopPx + landscapeHotkeyReservePx
        val bottomSafePx = insetBottomPx + with(density) { (if (isLandscape) 16.dp else 54.dp).toPx() }

        val context = LocalContext.current
        val skinLookupId = remember(skinId, skinKeyOverride, system) {
            if (skinId == WindosSkinId.NONE && !Skin3DRepository.is3DStyleKey(skinKeyOverride)) {
                null
            } else {
                val effectiveKey = skinKeyOverride?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) } ?: skinId.key
                val plat = Skin3DRepository.resolvePlatformDir(skinId.system ?: system, effectiveKey)
                val styleKey = Skin3DRepository.extractStyle(effectiveKey)
                "${plat}__${styleKey}"
            }
        }
        val skinTouchRegions = remember(context, skinLookupId, isLandscape, maxW, maxH, activePreset) {
            if (skinLookupId != null && activePreset != OverlayLayoutPreset.CUSTOM) {
                Skin3DTouchAlignmentMapper.resolveComposeRegions(
                    context = context,
                    skinAssetPathOrId = skinLookupId,
                    isLandscape = isLandscape,
                    containerWidth = maxW,
                    containerHeight = maxH,
                )
            } else {
                emptyMap()
            }
        }

        // Interactive Absolute / Relative Touch Mouse Surface when touch mouse mode is active
        if (touchMouseEnabled) {
            TouchMouseInteractiveSurface(
                screenRect = screenRect,
                mouseAbsoluteMode = mouseAbsoluteMode,
                mouseSensitivity = profile.mouseSensitivity,
                mouseButtons = mouseButtons,
                onSendMouseDelta = onSendMouseDelta,
                onSendMouseAbs = onSendMouseAbs,
            )
        }

        val gameplayAlpha by animateFloatAsState(
            targetValue = if (hotkeysOnly) 0f else 1f,
            animationSpec = tween(200),
            label = "windosGameplayFade",
        )
        val showGameplayCluster = gameplayAlpha > 0.01f
        val leftCtrlMode = if (profile.leftControlMode in 0..2) profile.leftControlMode else if (profile.useAnalogLeftStick) 1 else 0
        fun effX(xFrac: Float): Float = if (profile.leftHanded) (1f - xFrac) else xFrac
        if (profile.showVirtualControls && !showVirtualKeyboard) {
            if (showGameplayCluster) {
            Box(modifier = Modifier.fillMaxSize().alpha(gameplayAlpha)) {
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
            // Compute clamped bounds for dpad, abxy, rightStick, select, start & enforce zero pairwise overlap
            val dpadScaleVal = layout.dpadPos.scale.coerceIn(0.6f, 1.6f)
            val dpadSizeDp = (132f * profile.overlayScale * dpadScaleVal).dp
            val dpadPx = with(density) { dpadSizeDp.toPx() }
            val (rawDpadX, rawDpadY) = clampWidgetTopLeftWithInsetsPx(
                centerXFraction = effX(layout.dpadPos.xFraction),
                centerYFraction = layout.dpadPos.yFraction,
                widgetWidthPx = dpadPx,
                widgetHeightPx = dpadPx,
                containerW = maxW,
                containerH = maxH,
                leftMarginPx = leftSafePx,
                rightMarginPx = rightSafePx,
                topMarginPx = topSafePx,
                bottomMarginPx = bottomSafePx,
            )
            val abxyScaleVal = layout.abxyPos.scale.coerceIn(0.6f, 1.6f)
            val clusterSizeDp = (152f * profile.overlayScale * abxyScaleVal).dp
            val clusterPx = with(density) { clusterSizeDp.toPx() }
            val (rawClusterX, rawClusterY) = clampWidgetTopLeftWithInsetsPx(
                centerXFraction = effX(layout.abxyPos.xFraction),
                centerYFraction = layout.abxyPos.yFraction,
                widgetWidthPx = clusterPx,
                widgetHeightPx = clusterPx,
                containerW = maxW,
                containerH = maxH,
                leftMarginPx = leftSafePx,
                rightMarginPx = rightSafePx,
                topMarginPx = topSafePx,
                bottomMarginPx = bottomSafePx,
            )
            val gapPx = with(density) { 8.dp.toPx() }
            val skinTopFloorPx = if (!isLandscape && !screenRect.isEmpty) maxOf(topSafePx, screenRect.bottom + gapPx) else topSafePx
            fun skinAlignedTopLeft(
                region: Rect?,
                wPx: Float,
                hPx: Float,
                fallback: Pair<Float, Float>,
            ): Pair<Float, Float> {
                if (region == null) return fallback
                val cxRaw = if (profile.leftHanded) (maxW - region.center.x) else region.center.x
                val minX = leftSafePx
                val maxX = (maxW - rightSafePx - wPx).coerceAtLeast(minX)
                val minY = skinTopFloorPx.coerceAtMost((maxH - bottomSafePx - hPx).coerceAtLeast(topSafePx))
                val maxY = (maxH - bottomSafePx - hPx).coerceAtLeast(minY)
                return (cxRaw - wPx * 0.5f).coerceIn(minX, maxX) to (region.center.y - hPx * 0.5f).coerceIn(minY, maxY)
            }
            val clusterSkinRegion = run {
                val parts = listOfNotNull(
                    skinTouchRegions["a"],
                    skinTouchRegions["b"],
                    skinTouchRegions["x"],
                    skinTouchRegions["y"],
                )
                if (parts.isEmpty()) null else Rect(
                    left = parts.minOf { it.left },
                    top = parts.minOf { it.top },
                    right = parts.maxOf { it.right },
                    bottom = parts.maxOf { it.bottom },
                )
            }
            val (alignedDpadX, alignedDpadY) = skinAlignedTopLeft(skinTouchRegions["dpad"], dpadPx, dpadPx, rawDpadX to rawDpadY)
            val (alignedClusterX, alignedClusterY) = skinAlignedTopLeft(clusterSkinRegion, clusterPx, clusterPx, rawClusterX to rawClusterY)
            var finalDpadX = alignedDpadX
            val finalDpadY = alignedDpadY
            var finalClusterX = alignedClusterX
            val finalClusterY = alignedClusterY
            if ("dpad" !in profile.hiddenControls && leftCtrlMode != 2 && "abxy" !in profile.hiddenControls) {
                if (finalDpadX + dpadPx + gapPx > finalClusterX &&
                    finalDpadY < finalClusterY + clusterPx + gapPx &&
                    finalClusterY < finalDpadY + dpadPx + gapPx
                ) {
                    if (finalDpadX <= finalClusterX) {
                        finalDpadX = leftSafePx
                        finalClusterX = (maxW - rightSafePx - clusterPx).coerceAtLeast(finalDpadX + dpadPx + gapPx)
                    } else {
                        finalClusterX = leftSafePx
                        finalDpadX = (maxW - rightSafePx - dpadPx).coerceAtLeast(finalClusterX + clusterPx + gapPx)
                    }
                }
            }
            if ("dpad" !in profile.hiddenControls) {
                if (leftCtrlMode == 2) {
                    // Invisible Floating Stick inside left (or mirrored right) zone
                    val zoneLeft = if (profile.leftHanded) maxW * 0.5f else 0f
                    val zoneWidthDp = with(density) { (maxW * 0.5f).toDp() }
                    val zoneHeightDp = with(density) { (maxH - topSafePx).coerceAtLeast(120f).toDp() }
                    InvisibleFloatingStickZone(
                        accent = accent,
                        baseBg = buttonStyle.dpadBgBottom,
                        onAxesChanged = { nx, ny ->
                            lxAxis = nx
                            lyAxis = ny
                            onAnalogAxesChanged(lxAxis, lyAxis, rxAxis, ryAxis)
                        },
                        onDirectionChanged = onDir,
                        modifier = Modifier
                            .offset { IntOffset(zoneLeft.roundToInt(), topSafePx.roundToInt()) }
                            .size(zoneWidthDp, zoneHeightDp),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(finalDpadX.roundToInt(), finalDpadY.roundToInt()) }
                            .size(dpadSizeDp)
                            .alpha((alpha * layout.dpadPos.alpha).coerceIn(0.15f, 1.0f)),
                    ) {
                        if (leftCtrlMode == 1) {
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
                                dpadStyle = dpadStyleOverride,
                                onDirection = onDir,
                            )
                        }
                    }
                }
            }

            // Optional Animated Right Stick (Mouse Look / Arrows / Numpad / WASD / Custom Keys) with overlap guard
            if (profile.showRightStick && "rightStick" !in profile.hiddenControls) {
                val rScale = layout.rightStickPos.scale.coerceIn(0.6f, 1.6f)
                val rSizeDp = (116f * profile.overlayScale * rScale).dp
                val rPx = with(density) { rSizeDp.toPx() }
                val (rawRxPos, rawRyPos) = clampWidgetTopLeftWithInsetsPx(
                    centerXFraction = effX(layout.rightStickPos.xFraction),
                    centerYFraction = layout.rightStickPos.yFraction,
                    widgetWidthPx = rPx,
                    widgetHeightPx = rPx,
                    containerW = maxW,
                    containerH = maxH,
                    leftMarginPx = leftSafePx,
                    rightMarginPx = rightSafePx,
                    topMarginPx = topSafePx,
                    bottomMarginPx = bottomSafePx,
                )
                var rxPos = rawRxPos
                var ryPos = rawRyPos
                if ("abxy" !in profile.hiddenControls) {
                    val abOverlapX = rxPos < finalClusterX + clusterPx + gapPx && finalClusterX < rxPos + rPx + gapPx
                    val abOverlapY = ryPos < finalClusterY + clusterPx + gapPx && finalClusterY < ryPos + rPx + gapPx
                    if (abOverlapX && abOverlapY) {
                        val candidateLeft = (finalClusterX - gapPx - rPx).coerceAtLeast(leftSafePx)
                        if (candidateLeft + rPx + gapPx <= finalClusterX) {
                            rxPos = candidateLeft
                        } else {
                            ryPos = (finalClusterY - gapPx - rPx).coerceAtLeast(topSafePx)
                        }
                    }
                }
                if ("dpad" !in profile.hiddenControls && leftCtrlMode != 2) {
                    val dpOverlapX = rxPos < finalDpadX + dpadPx + gapPx && finalDpadX < rxPos + rPx + gapPx
                    val dpOverlapY = ryPos < finalDpadY + dpadPx + gapPx && finalDpadY < ryPos + rPx + gapPx
                    if (dpOverlapX && dpOverlapY) {
                        val candidateRight = finalDpadX + dpadPx + gapPx
                        if (candidateRight + rPx <= maxW - rightSafePx) {
                            rxPos = candidateRight
                        } else {
                            ryPos = (finalDpadY - gapPx - rPx).coerceAtLeast(topSafePx)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(rxPos.roundToInt(), ryPos.roundToInt()) }
                        .size(rSizeDp)
                        .alpha((alpha * layout.rightStickPos.alpha).coerceIn(0.15f, 1.0f)),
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
            if ("abxy" !in profile.hiddenControls) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(finalClusterX.roundToInt(), finalClusterY.roundToInt()) }
                        .size(clusterSizeDp)
                        .alpha((alpha * layout.abxyPos.alpha).coerceIn(0.15f, 1.0f)),
                ) {
                    when (activePreset) {
                        OverlayLayoutPreset.TANDY_VIS_REMOTE -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HoldActionButton("1", buttonStyle.btnATop, 42) {
                                        setBit(NativeCore.KEY_A, it)
                                        onSendRetroKey('1'.code, it, '1'.code)
                                    }
                                    HoldActionButton("2", buttonStyle.btnBTop, 42) {
                                        setBit(NativeCore.KEY_B, it)
                                        onSendRetroKey('2'.code, it, '2'.code)
                                    }
                                    HoldActionButton("3", Color(0xFFF59E0B), 42) {
                                        setBit(NativeCore.KEY_X, it)
                                        onSendRetroKey('3'.code, it, '3'.code)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    HoldActionButton("MENU", Color(0xFF38BDF8), 50) {
                                        setBit(NativeCore.KEY_SELECT, it)
                                        onSendRetroKey(NativeCore.RETROK_F10, it, 0)
                                    }
                                    HoldActionButton("PAUSE", Color(0xFF22C55E), 50) {
                                        setBit(NativeCore.KEY_START, it)
                                        onSendRetroKey(NativeCore.RETROK_PAUSE, it, 0)
                                    }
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HoldActionButton("BTN3", Color(0xFF8B5CF6), 42) { setBit(NativeCore.KEY_X, it) }
                                    TapActionButton("VR", Color(0xFF00E5FF), 42, onToggleVrMode)
                                    TapActionButton("RST", Color(0xFF22C55E), 42, onResetVrHead)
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TapActionButton("WIN", Color(0xFF8B5CF6), 42) { onSendSpecialKey(3) }
                                    TapActionButton("CAD", Color(0xFFEF4444), 42) { onSendSpecialKey(1) }
                                    TapActionButton("DSK", Color(0xFF22C55E), 42, onSwapDisk)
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
                                    HoldActionButton("SEL", Color(0xFF38BDF8), 48) { down ->
                                        if (down) onToggleKeyboard()
                                    }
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
                                    HoldActionButton("SPC", Color(0xFF06B6D4), 50) { onSendRetroKey(NativeCore.RETROK_SPACE, it, 32) }
                                    HoldActionButton("RET", Color(0xFF22C55E), 50) { onSendRetroKey(NativeCore.RETROK_RETURN, it, 13) }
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
                                HoldActionButton("Y", Color(0xFFF59E0B), 56, Modifier.align(Alignment.TopCenter)) { setBit(NativeCore.KEY_Y, it) }
                                HoldActionButton("X", Color(0xFF3B82F6), 56, Modifier.align(Alignment.CenterStart)) { setBit(NativeCore.KEY_X, it) }
                                HoldActionButton("B", buttonStyle.btnBTop, 56, Modifier.align(Alignment.CenterEnd)) { setBit(NativeCore.KEY_B, it) }
                                HoldActionButton("A", buttonStyle.btnATop, 56, Modifier.align(Alignment.BottomCenter)) { setBit(NativeCore.KEY_A, it) }
                            }
                        }
                    }
            }
            }

            if (activePreset != OverlayLayoutPreset.COMPACT_MINIMAL) {
                if ("select" !in profile.hiddenControls) {
                    val sScale = layout.selectPos.scale.coerceIn(0.6f, 1.6f)
                    val sW = (62f * profile.overlayScale * sScale).dp
                    val sH = (26f * profile.overlayScale * sScale).dp
                    val sWPx = with(density) { sW.toPx() }
                    val sHPx = with(density) { sH.toPx() }
                    val (rawSx, rawSy) = clampWidgetTopLeftWithInsetsPx(
                        centerXFraction = effX(layout.selectPos.xFraction),
                        centerYFraction = layout.selectPos.yFraction,
                        widgetWidthPx = sWPx,
                        widgetHeightPx = sHPx,
                        containerW = maxW,
                        containerH = maxH,
                        leftMarginPx = leftSafePx,
                        rightMarginPx = rightSafePx,
                        topMarginPx = topSafePx,
                        bottomMarginPx = bottomSafePx,
                    )
                    val alignedSel = skinAlignedTopLeft(skinTouchRegions["select"], sWPx, sHPx, rawSx to rawSy)
                    var sx = alignedSel.first
                    var sy = alignedSel.second
                    if ("dpad" !in profile.hiddenControls && leftCtrlMode != 2 &&
                        sx < finalDpadX + dpadPx + gapPx && finalDpadX < sx + sWPx + gapPx &&
                        sy < finalDpadY + dpadPx + gapPx && finalDpadY < sy + sHPx + gapPx
                    ) {
                        val pushDown = finalDpadY + dpadPx + gapPx
                        if (pushDown + sHPx <= maxH - bottomSafePx) {
                            sy = pushDown
                        } else {
                            sx = (finalDpadX + dpadPx + gapPx).coerceAtMost(maxW - rightSafePx - sWPx)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                            .size(width = sW, height = sH)
                            .alpha((alpha * layout.selectPos.alpha).coerceIn(0.15f, 1.0f)),
                    ) {
                        HoldPillControlButton("SEL", accent) { down ->
                            if (down) onToggleKeyboard()
                        }
                    }
                }
                if ("start" !in profile.hiddenControls) {
                    val stScale = layout.startPos.scale.coerceIn(0.6f, 1.6f)
                    val stW = (62f * profile.overlayScale * stScale).dp
                    val stH = (26f * profile.overlayScale * stScale).dp
                    val stWPx = with(density) { stW.toPx() }
                    val stHPx = with(density) { stH.toPx() }
                    val (rawStx, rawSty) = clampWidgetTopLeftWithInsetsPx(
                        centerXFraction = effX(layout.startPos.xFraction),
                        centerYFraction = layout.startPos.yFraction,
                        widgetWidthPx = stWPx,
                        widgetHeightPx = stHPx,
                        containerW = maxW,
                        containerH = maxH,
                        leftMarginPx = leftSafePx,
                        rightMarginPx = rightSafePx,
                        topMarginPx = topSafePx,
                        bottomMarginPx = bottomSafePx,
                    )
                    val alignedStart = skinAlignedTopLeft(skinTouchRegions["start"], stWPx, stHPx, rawStx to rawSty)
                    var stx = alignedStart.first
                    var sty = alignedStart.second
                    if ("abxy" !in profile.hiddenControls &&
                        stx < finalClusterX + clusterPx + gapPx && finalClusterX < stx + stWPx + gapPx &&
                        sty < finalClusterY + clusterPx + gapPx && finalClusterY < sty + stHPx + gapPx
                    ) {
                        val pushDown = finalClusterY + clusterPx + gapPx
                        if (pushDown + stHPx <= maxH - bottomSafePx) {
                            sty = pushDown
                        } else {
                            stx = (finalClusterX - gapPx - stWPx).coerceAtLeast(leftSafePx)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(stx.roundToInt(), sty.roundToInt()) }
                            .size(width = stW, height = stH)
                            .alpha((alpha * layout.startPos.alpha).coerceIn(0.15f, 1.0f)),
                    ) {
                        HoldPillControlButton("START", accent) { setBit(NativeCore.KEY_START, it) }
                    }
                }
            }

            }
            }

            // Bottom System Keys Strip (kept visible in hotkeysOnly mode when keepHotkeys is enabled)
            if ((hotkeysOnly || (profile.showQuickKeysBar && activePreset != OverlayLayoutPreset.COMPACT_MINIMAL)) && "hotkeys" !in profile.hiddenControls) {
                FlowRow(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .stormBottomSystemBarPadding()
                        .stormHorizontalSafePadding()
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .alpha(alpha),
                    horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp),) {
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
                                HoldQuickKeyChip("TAB", NativeCore.RETROK_TAB, 9, accent, onSendRetroKey)
                                HoldQuickKeyChip("CTRL", NativeCore.RETROK_LCTRL, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("LAT", NativeCore.RETROK_LALT, 0, accent, onSendRetroKey)
                                HoldQuickKeyChip("SPC", NativeCore.RETROK_SPACE, 32, accent, onSendRetroKey)
                                HoldQuickKeyChip("RET", NativeCore.RETROK_RETURN, 13, accent, onSendRetroKey)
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

        if (touchMouseEnabled && !showVirtualKeyboard) {
            val barWidthPx = with(density) { (if (isLandscape) 148.dp else 196.dp).toPx() }
            val barHeightPx = with(density) { 36.dp.toPx() }
            val dpadTopEstPx = if (profile.showVirtualControls && !hotkeysOnly && "dpad" !in profile.hiddenControls) {
                val dPx = with(density) { (132f * profile.overlayScale * layout.dpadPos.scale.coerceIn(0.6f, 1.6f)).dp.toPx() }
                clampWidgetTopLeftWithInsetsPx(
                    layout.dpadPos.xFraction, layout.dpadPos.yFraction, dPx, dPx,
                    maxW, maxH, leftSafePx, rightSafePx, topSafePx, bottomSafePx,
                ).second
            } else {
                maxH - bottomSafePx
            }
            val portraitDockBottomPx = if (!isLandscape) {
                computeWindosPortraitDockRect(
                    screenRect = screenRect,
                    portraitControlsTopPx = dpadTopEstPx,
                    containerW = maxW,
                    containerH = maxH,
                    safeLeftPx = leftSafePx,
                    safeTopPx = insetTopPx,
                    safeRightPx = rightSafePx,
                    dockHeightPx = with(density) { 48.dp.toPx() },
                    densityPx = density.density,
                ).bottom + with(density) { 4.dp.toPx() }
            } else {
                topSafePx
            }
            val effScreenRectForBar = if (!isLandscape && !screenRect.isEmpty && portraitDockBottomPx > screenRect.bottom) {
                screenRect.copy(bottom = portraitDockBottomPx)
            } else {
                screenRect
            }
            val (barX, barY) = computeMouseControlsBarTopLeftPx(
                containerW = maxW,
                containerH = maxH,
                isLandscape = isLandscape,
                screenRect = effScreenRectForBar,
                barWidthPx = barWidthPx,
                barHeightPx = barHeightPx,
                leftSafePx = leftSafePx,
                topSafePx = maxOf(topSafePx, portraitDockBottomPx),
                rightSafePx = rightSafePx,
                bottomSafePx = bottomSafePx,
                controlsTopPx = dpadTopEstPx,
            )
            TouchMouseFloatingControlsBar(
                mouseAbsoluteMode = mouseAbsoluteMode,
                vertical = false,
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
private fun InvisibleFloatingStickZone(
    accent: Color,
    baseBg: Color,
    deadzone: Float = 0.22f,
    onAxesChanged: (normX: Float, normY: Float) -> Unit,
    onDirectionChanged: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestAxes by rememberUpdatedState(onAxesChanged)
    val latestDir by rememberUpdatedState(onDirectionChanged)
    var touchOrigin by remember { mutableStateOf<Offset?>(null) }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var lastBits by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val maxRadiusPx = with(density) { 46.dp.toPx() }
    val stickDiameterDp = 120.dp

    Box(
        modifier = modifier.pointerInput(deadzone) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                touchOrigin = down.position
                knobOffset = Offset.Zero
                while (true) {
                    val ev = awaitPointerEvent()
                    val primary = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                    if (primary == null || !primary.pressed) {
                        touchOrigin = null
                        knobOffset = Offset.Zero
                        latestAxes(0f, 0f)
                        if (lastBits != 0) {
                            lastBits = 0
                            latestDir(false, false, false, false)
                        }
                        break
                    }
                    primary.consume()
                    val orig = touchOrigin ?: down.position
                    val dx = primary.position.x - orig.x
                    val dy = primary.position.y - orig.y
                    val dist = hypot(dx, dy)
                    val clamped = if (dist > maxRadiusPx) {
                        Offset(dx * maxRadiusPx / dist, dy * maxRadiusPx / dist)
                    } else {
                        Offset(dx, dy)
                    }
                    knobOffset = clamped
                    val nx = (clamped.x / maxRadiusPx).coerceIn(-1f, 1f)
                    val ny = (clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                    latestAxes(nx, ny)
                    val u = ny < -deadzone
                    val d = ny > deadzone
                    val l = nx < -deadzone
                    val r = nx > deadzone
                    val bits = (if (u) 1 else 0) or (if (d) 2 else 0) or (if (l) 4 else 0) or (if (r) 8 else 0)
                    if (bits != lastBits) {
                        lastBits = bits
                        latestDir(u, d, l, r)
                    }
                }
            }
        },
    ) {
        val origin = touchOrigin
        if (origin != null) {
            val halfPx = with(density) { (stickDiameterDp * 0.5f).toPx() }
            Canvas(
                modifier = Modifier
                    .offset { IntOffset((origin.x - halfPx).roundToInt(), (origin.y - halfPx).roundToInt()) }
                    .size(stickDiameterDp),
            ) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.45f
                drawCircle(baseBg.copy(alpha = 0.55f), radius = r, center = Offset(cx, cy))
                drawCircle(accent.copy(alpha = 0.72f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                drawCircle(accent.copy(alpha = 0.90f), radius = r * 0.42f, center = Offset(cx + knobOffset.x, cy + knobOffset.y))
            }
        }
    }
}

@Composable
private fun PcDPadWidget(
    style: WindosButtonStyle,
    dpadStyle: String = "sculpted",
    onDirection: (up: Boolean, down: Boolean, left: Boolean, right: Boolean) -> Unit,
) {
    val isClassic = dpadStyle.trim().lowercase() == "classic"
    var dirBits by remember { mutableIntStateOf(0) }
    val latestDir by rememberUpdatedState(onDirection)
    val upDown = (dirBits and 1) != 0
    val downDown = (dirBits and 2) != 0
    val leftDown = (dirBits and 4) != 0
    val rightDown = (dirBits and 8) != 0

    val dpadSpring = remember { spring<Float>(stiffness = 780f, dampingRatio = 0.72f) }
    val upAnim by animateFloatAsState(if (upDown) 1f else 0f, dpadSpring, label = "windosDpadUp")
    val downAnim by animateFloatAsState(if (downDown) 1f else 0f, dpadSpring, label = "windosDpadDown")
    val leftAnim by animateFloatAsState(if (leftDown) 1f else 0f, dpadSpring, label = "windosDpadLeft")
    val rightAnim by animateFloatAsState(if (rightDown) 1f else 0f, dpadSpring, label = "windosDpadRight")

    val density = LocalDensity.current
    val skirtDepthPx = with(density) { 5.5.dp.toPx() }
    val bevelInsetPx = with(density) { 2.8.dp.toPx() }
    val normalStrokePx = with(density) { 1.4.dp.toPx() }
    val pressedStrokePx = with(density) { 2.3.dp.toPx() }

    fun buildCross(cx: Float, cy: Float, armWidth: Float, armLen: Float, outerCornerR: Float, innerFilletR: Float): Path {
        val hw = armWidth * 0.5f
        val hl = armLen * 0.5f
        val maxCorner = (hl - hw) * 0.45f
        val rOut = outerCornerR.coerceIn(1f, minOf(hw * 0.85f, maxCorner))
        val rIn = innerFilletR.coerceIn(1f, (hl - hw - rOut).coerceAtLeast(1f))
        val x0 = cx - hl; val x1 = cx - hw; val x2 = cx + hw; val x3 = cx + hl
        val y0 = cy - hl; val y1 = cy - hw; val y2 = cy + hw; val y3 = cy + hl
        return Path().apply {
            moveTo(x1 + rOut, y0); lineTo(x2 - rOut, y0); quadraticTo(x2, y0, x2, y0 + rOut)
            lineTo(x2, y1 - rIn); quadraticTo(x2, y1, x2 + rIn, y1)
            lineTo(x3 - rOut, y1); quadraticTo(x3, y1, x3, y1 + rOut)
            lineTo(x3, y2 - rOut); quadraticTo(x3, y2, x3 - rOut, y2)
            lineTo(x2 + rIn, y2); quadraticTo(x2, y2, x2, y2 + rIn)
            lineTo(x2, y3 - rOut); quadraticTo(x2, y3, x2 - rOut, y3)
            lineTo(x1 + rOut, y3); quadraticTo(x1, y3, x1, y3 - rOut)
            lineTo(x1, y2 + rIn); quadraticTo(x1, y2, x1 - rIn, y2)
            lineTo(x0 + rOut, y2); quadraticTo(x0, y2, x0, y2 - rOut)
            lineTo(x0, y1 + rOut); quadraticTo(x0, y1, x0 + rOut, y1)
            lineTo(x1 - rIn, y1); quadraticTo(x1, y1, x1, y1 - rIn)
            lineTo(x1, y0 + rOut); quadraticTo(x1, y0, x1 + rOut, y0)
            close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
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
                            val u = dy < -dead
                            val d = dy > dead
                            val l = dx < -dead
                            val r = dx > dead
                            val nextBits = (if (u) 1 else 0) or (if (d) 2 else 0) or (if (l) 4 else 0) or (if (r) 8 else 0)
                            if (nextBits != dirBits) {
                                dirBits = nextBits
                                latestDir(u, d, l, r)
                            }
                        } else if (dirBits != 0) {
                            dirBits = 0
                            latestDir(false, false, false, false)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!isClassic) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = size.minDimension * 0.44f
                val armWidth = radius * 0.56f
                val armLen = radius * 1.80f
                val outerCornerR = armWidth * 0.21f
                val innerFilletR = armWidth * 0.16f
                val tiltX = rightAnim - leftAnim
                val tiltY = downAnim - upAnim
                val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)

                val pad = (armWidth * 0.14f).coerceIn(4f, 11f)
                val sockPath = buildCross(c.x, c.y + 1.5f, armWidth + pad * 2f, armLen + pad * 2f, outerCornerR + pad * 0.35f, (innerFilletR - pad * 0.15f).coerceAtLeast(1.5f))
                drawPath(sockPath, Color(0xD805070B))
                drawPath(sockPath, Color.Black.copy(alpha = 0.72f), style = Stroke(width = 2.4f))
                drawPath(sockPath, lerp(style.dpadBorder.copy(alpha = 0.38f), style.glow.copy(alpha = 0.70f), press * 0.50f), style = Stroke(width = 1.5f))

                val capAnchor = Offset(
                    c.x + tiltX * skirtDepthPx * 0.14f,
                    c.y + press * skirtDepthPx * 0.36f + tiltY * skirtDepthPx * 0.22f,
                )
                val skirtBase = Offset(
                    c.x - tiltX * skirtDepthPx * 0.24f,
                    c.y + skirtDepthPx * (1f - 0.30f * downAnim + 0.22f * upAnim),
                )
                val skirtDark = lerp(style.dpadBgBottom, Color.Black, 0.62f)
                val skirtMid = lerp(style.dpadBgBottom, Color.Black, 0.38f)

                drawPath(buildCross(skirtBase.x, skirtBase.y + 3f, armWidth, armLen, outerCornerR, innerFilletR), Color.Black.copy(alpha = 0.56f))
                for (step in 5 downTo 1) {
                    val t = step / 5f
                    val lx = skirtBase.x + (capAnchor.x - skirtBase.x) * (1f - t)
                    val ly = skirtBase.y + (capAnchor.y - skirtBase.y) * (1f - t)
                    drawPath(buildCross(lx, ly, armWidth, armLen, outerCornerR, innerFilletR), lerp(skirtMid, skirtDark, t))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isClassic) return@graphicsLayer
                    val tiltX = rightAnim - leftAnim
                    val tiltY = downAnim - upAnim
                    val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
                    rotationX = -tiltY * 8.5f
                    rotationY = tiltX * 8.5f
                    cameraDistance = 28f * density.density
                    scaleX = 1f - 0.015f * press
                    scaleY = 1f - 0.015f * press
                    translationX = tiltX * skirtDepthPx * 0.14f
                    translationY = press * skirtDepthPx * 0.36f + tiltY * skirtDepthPx * 0.22f
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = size.minDimension * 0.44f
                val armWidth = radius * 0.56f
                val armLen = radius * 1.80f
                val outerCornerR = armWidth * 0.21f
                val innerFilletR = armWidth * 0.16f
                val outerPath = buildCross(c.x, c.y, armWidth, armLen, outerCornerR, innerFilletR)
                val innerPath = buildCross(
                    c.x, c.y,
                    (armWidth - bevelInsetPx * 2f).coerceAtLeast(8f),
                    (armLen - bevelInsetPx * 2f).coerceAtLeast(16f),
                    (outerCornerR - bevelInsetPx * 0.4f).coerceAtLeast(1f),
                    (innerFilletR + bevelInsetPx * 0.3f).coerceAtLeast(1f),
                )
                val tiltX = rightAnim - leftAnim
                val tiltY = downAnim - upAnim
                val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
                val halfArmL = armLen * 0.5f
                val armDist = armLen * 0.33f
                val lightTop = lerp(style.dpadBgTop, Color.White, 0.14f)
                val darkBot = lerp(style.dpadBgBottom, Color.Black, 0.20f)
                val lx = (-tiltX).coerceIn(-1f, 1f)
                val ly = (-1f - tiltY * 0.6f).coerceIn(-1.4f, 0.6f)

                clipPath(outerPath) {
                    drawPath(
                        path = outerPath,
                        brush = Brush.linearGradient(
                            colors = listOf(lightTop, style.dpadBgTop, darkBot),
                            start = Offset(c.x + lx * halfArmL, c.y + ly * halfArmL),
                            end = Offset(c.x - lx * halfArmL, c.y - ly * halfArmL),
                        ),
                    )
                    if (press > 0.01f) {
                        val glowCenter = Offset(c.x + tiltX * halfArmL * 0.62f, c.y + tiltY * halfArmL * 0.62f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(style.glow.copy(alpha = 0.50f * press), Color.Transparent),
                                center = glowCenter,
                                radius = armLen * 0.50f,
                            ),
                            radius = armLen * 0.50f,
                            center = glowCenter,
                        )
                    }
                }

                val satinTop = lerp(style.dpadBgTop, style.dpadBgBottom, 0.25f)
                val satinBot = lerp(style.dpadBgBottom, Color.Black, 0.12f)
                clipPath(innerPath) {
                    drawPath(
                        path = innerPath,
                        brush = Brush.linearGradient(
                            colors = listOf(satinTop, satinBot),
                            start = Offset(c.x - tiltX * halfArmL * 0.4f, c.y - halfArmL * 0.85f - tiltY * 14f),
                            end = Offset(c.x + tiltX * halfArmL * 0.4f, c.y + halfArmL * 0.85f + tiltY * 14f),
                        ),
                    )
                }
                drawPath(innerPath, color = Color.White.copy(alpha = 0.10f), style = Stroke(width = 1.2f, join = StrokeJoin.Round))
                val strokeW = normalStrokePx + (pressedStrokePx - normalStrokePx) * press
                drawPath(outerPath, color = lerp(style.dpadBorder.copy(alpha = 0.68f), style.glow, press), style = Stroke(width = strokeW, join = StrokeJoin.Round))

                fun drawWedge(dirX: Float, dirY: Float, anim: Float) {
                    val armCenter = Offset(c.x + dirX * armDist, c.y + dirY * armDist)
                    val w = armWidth * 0.34f
                    val d = armWidth * 0.21f
                    val px = -dirY
                    val py = dirX
                    fun wedgePath(ac: Offset): Path {
                        val tip = Offset(ac.x + dirX * d * 0.72f, ac.y + dirY * d * 0.72f)
                        val baseL = Offset(ac.x - dirX * d * 0.48f + px * w * 0.5f, ac.y - dirY * d * 0.48f + py * w * 0.5f)
                        val baseR = Offset(ac.x - dirX * d * 0.48f - px * w * 0.5f, ac.y - dirY * d * 0.48f - py * w * 0.5f)
                        return Path().apply {
                            moveTo(tip.x, tip.y); lineTo(baseL.x, baseL.y); lineTo(baseR.x, baseR.y); close()
                        }
                    }
                    drawPath(wedgePath(Offset(armCenter.x, armCenter.y + 1.2f)), Color.Black.copy(alpha = 0.52f))
                    val wedge = wedgePath(armCenter)
                    drawPath(wedge, color = lerp(lerp(style.dpadBgBottom, style.labelColor, 0.24f), style.glow, anim))
                    if (anim > 0.01f) {
                        drawPath(wedge, color = style.glow.copy(alpha = 0.85f * anim), style = Stroke(width = 1.6f, join = StrokeJoin.Round))
                    }
                }
                drawWedge(0f, -1f, upAnim)
                drawWedge(0f, 1f, downAnim)
                drawWedge(-1f, 0f, leftAnim)
                drawWedge(1f, 0f, rightAnim)

                val cradleR = armWidth * 0.35f
                val focus = Offset(c.x - tiltX * cradleR * 0.24f, c.y + 1.4f - tiltY * cradleR * 0.24f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.54f), style.dpadBgBottom.copy(alpha = 0.82f)), center = focus, radius = cradleR),
                    radius = cradleR,
                    center = c,
                )
                val crescentAngle = if (hypot(tiltX, tiltY) > 0.05f) {
                    Math.toDegrees(atan2((-tiltY).toDouble(), (-tiltX).toDouble())).toFloat() - 55f
                } else 205f
                drawArc(
                    color = lerp(Color.White.copy(alpha = 0.18f), style.glow.copy(alpha = 0.45f), press * 0.5f),
                    startAngle = crescentAngle,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(c.x - cradleR, c.y - cradleR),
                    size = Size(cradleR * 2f, cradleR * 2f),
                    style = Stroke(width = 1.5f, cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun HoldPillControlButton(
    label: String,
    accent: Color,
    onPressChange: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "windosPill_$label",
    )
    val baseColor = Color(0xFF141026)
    val skirtDark = remember(baseColor) { lerp(baseColor, Color.Black, 0.58f) }
    val skirtMid = remember(baseColor) { lerp(baseColor, Color.Black, 0.34f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val skirtPx = 2.6.dp.toPx().coerceAtMost(h * 0.22f)
                val corner = CornerRadius(h * 0.5f, h * 0.5f)
                val capTop = skirtPx * 0.80f * pressAnim
                val baseTop = skirtPx * (1f - 0.12f * pressAnim)
                val capH = (h - skirtPx).coerceAtLeast(8f)

                drawRoundRect(Color(0xCC030509), Offset(-1.5f, skirtPx * 0.40f), Size(w + 3f, capH + skirtPx * 0.55f), corner)
                drawRoundRect(lerp(Color.White.copy(alpha = 0.12f), accent.copy(alpha = 0.45f), pressAnim), Offset(-1.5f, skirtPx * 0.35f), Size(w + 3f, capH + skirtPx * 0.55f), corner, style = Stroke(width = 1.4f))
                if (pressAnim > 0.01f) {
                    val glowR = w * 0.62f
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.38f * pressAnim), Color.Transparent), Offset(w * 0.5f, capTop + capH * 0.5f), glowR), glowR, Offset(w * 0.5f, capTop + capH * 0.5f))
                }
                drawRoundRect(Color.Black.copy(alpha = 0.54f), Offset(0f, baseTop + 1.5f), Size(w, capH), corner)
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawRoundRect(lerp(skirtMid, skirtDark, t), Offset(0f, capTop + (baseTop - capTop) * t), Size(w, capH), corner)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(lerp(baseColor, Color.White, 0.14f * (1f - pressAnim)), lerp(baseColor, accent, 0.42f * pressAnim)),
                        startY = capTop,
                        endY = capTop + capH,
                    ),
                    topLeft = Offset(0f, capTop),
                    size = Size(w, capH),
                    cornerRadius = corner,
                )
                drawLine(
                    color = lerp(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.65f), pressAnim),
                    start = Offset(capH * 0.38f, capTop + 1.8f),
                    end = Offset(w - capH * 0.38f, capTop + 1.8f),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = lerp(accent.copy(alpha = 0.78f), accent, pressAnim),
                    topLeft = Offset(0f, capTop),
                    size = Size(w, capH),
                    cornerRadius = corner,
                    style = Stroke(width = (1.2f + 0.9f * pressAnim).dp.toPx()),
                )
            }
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
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 2.6.dp.toPx() * 0.55f * pressAnim
            },
        )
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
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "windosHoldBtn_$label",
    )
    val density = LocalDensity.current
    val topColor = remember(accent) { lerp(accent, Color(0xFF18142C), 0.18f) }
    val bottomColor = remember(accent) { lerp(accent, Color.Black, 0.52f) }
    val skirtDark = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.58f) }
    val skirtMid = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.34f) }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .drawBehind {
                val radius = (size.minDimension * 0.5f - 3.dp.toPx()).coerceAtLeast(10f)
                val skirtDepthPx = 4.4.dp.toPx().coerceAtMost(radius * 0.20f)
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val capY = c.y + skirtDepthPx * 0.80f * pressAnim
                val capR = radius * (1f - 0.032f * pressAnim)

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xCC030509), Color(0x88070B12), Color.Transparent),
                        Offset(c.x, c.y + skirtDepthPx * 0.45f),
                        size.minDimension * 0.54f,
                    ),
                    radius = size.minDimension * 0.54f,
                    center = Offset(c.x, c.y + skirtDepthPx * 0.45f),
                )
                drawCircle(
                    lerp(Color.White.copy(alpha = 0.14f), accent.copy(alpha = 0.55f), pressAnim),
                    radius + 1.8f,
                    Offset(c.x, c.y + skirtDepthPx * 0.35f),
                    style = Stroke(width = 1.6f),
                )
                if (pressAnim > 0.01f) {
                    val glowR = radius * (1.16f + 0.14f * pressAnim)
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.44f * pressAnim), Color.Transparent), Offset(c.x, capY), glowR), glowR, Offset(c.x, capY))
                }

                val baseSkirtY = c.y + skirtDepthPx * (1f - 0.12f * pressAnim)
                drawCircle(Color.Black.copy(alpha = 0.56f), capR * 1.01f, Offset(c.x, baseSkirtY + 2f))
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawCircle(lerp(skirtMid, skirtDark, t), capR, Offset(c.x, capY + (baseSkirtY - capY) * t))
                }

                val capCenter = Offset(c.x, capY)
                drawCircle(Brush.verticalGradient(listOf(lerp(topColor, Color.White, 0.18f), bottomColor), capY - capR, capY + capR), capR, capCenter)
                val dishR = capR * 0.78f
                drawCircle(Brush.verticalGradient(listOf(lerp(bottomColor, Color.Black, 0.24f), lerp(bottomColor, topColor, 0.65f)), capY - dishR, capY + dishR), dishR, capCenter)
                drawArc(
                    color = lerp(Color.White.copy(alpha = 0.30f), accent.copy(alpha = 0.75f), pressAnim),
                    startAngle = 205f, sweepAngle = 130f, useCenter = false,
                    topLeft = Offset(c.x - capR + 2.5f, capY - capR + 2.5f), size = Size((capR - 2.5f) * 2f, (capR - 2.5f) * 2f),
                    style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                )
                drawCircle(lerp(accent.copy(alpha = 0.78f), accent, pressAnim), capR - 0.8f, capCenter, style = Stroke(width = (1.4f + 1.1f * pressAnim).dp.toPx()))
                if (pressAnim > 0.01f) drawCircle(accent.copy(alpha = 0.42f * pressAnim), dishR, capCenter, style = Stroke(width = 1.6f))
            }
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
        val skirtPx = with(density) { 4.4.dp.toPx() }.coerceAtMost(with(density) { (sizeDp * 0.5f).dp.toPx() } * 0.20f)
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontSize = if (label.length > 3) 11.sp else 14.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = skirtPx * 0.80f * pressAnim
            },
        )
    }
}

@Composable
private fun TapActionButton(
    label: String,
    accent: Color,
    sizeDp: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "windosTapBtn_$label",
    )
    val density = LocalDensity.current
    val topColor = remember(accent) { lerp(accent, Color(0xFF18142C), 0.18f) }
    val bottomColor = remember(accent) { lerp(accent, Color.Black, 0.52f) }
    val skirtDark = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.58f) }
    val skirtMid = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.34f) }

    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .drawBehind {
                val radius = (size.minDimension * 0.5f - 3.dp.toPx()).coerceAtLeast(10f)
                val skirtDepthPx = 4.4.dp.toPx().coerceAtMost(radius * 0.20f)
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val capY = c.y + skirtDepthPx * 0.80f * pressAnim
                val capR = radius * (1f - 0.032f * pressAnim)

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xCC030509), Color(0x88070B12), Color.Transparent),
                        Offset(c.x, c.y + skirtDepthPx * 0.45f),
                        size.minDimension * 0.54f,
                    ),
                    radius = size.minDimension * 0.54f,
                    center = Offset(c.x, c.y + skirtDepthPx * 0.45f),
                )
                drawCircle(
                    lerp(Color.White.copy(alpha = 0.14f), accent.copy(alpha = 0.55f), pressAnim),
                    radius + 1.8f,
                    Offset(c.x, c.y + skirtDepthPx * 0.35f),
                    style = Stroke(width = 1.6f),
                )
                if (pressAnim > 0.01f) {
                    val glowR = radius * (1.16f + 0.14f * pressAnim)
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.44f * pressAnim), Color.Transparent), Offset(c.x, capY), glowR), glowR, Offset(c.x, capY))
                }

                val baseSkirtY = c.y + skirtDepthPx * (1f - 0.12f * pressAnim)
                drawCircle(Color.Black.copy(alpha = 0.56f), capR * 1.01f, Offset(c.x, baseSkirtY + 2f))
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawCircle(lerp(skirtMid, skirtDark, t), capR, Offset(c.x, capY + (baseSkirtY - capY) * t))
                }

                val capCenter = Offset(c.x, capY)
                drawCircle(Brush.verticalGradient(listOf(lerp(topColor, Color.White, 0.18f), bottomColor), capY - capR, capY + capR), capR, capCenter)
                val dishR = capR * 0.78f
                drawCircle(Brush.verticalGradient(listOf(lerp(bottomColor, Color.Black, 0.24f), lerp(bottomColor, topColor, 0.65f)), capY - dishR, capY + dishR), dishR, capCenter)
                drawArc(
                    color = lerp(Color.White.copy(alpha = 0.30f), accent.copy(alpha = 0.75f), pressAnim),
                    startAngle = 205f, sweepAngle = 130f, useCenter = false,
                    topLeft = Offset(c.x - capR + 2.5f, capY - capR + 2.5f), size = Size((capR - 2.5f) * 2f, (capR - 2.5f) * 2f),
                    style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                )
                drawCircle(lerp(accent.copy(alpha = 0.78f), accent, pressAnim), capR - 0.8f, capCenter, style = Stroke(width = (1.4f + 1.1f * pressAnim).dp.toPx()))
                if (pressAnim > 0.01f) drawCircle(accent.copy(alpha = 0.42f * pressAnim), dishR, capCenter, style = Stroke(width = 1.6f))
            }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val skirtPx = with(density) { 4.4.dp.toPx() }.coerceAtMost(with(density) { (sizeDp * 0.5f).dp.toPx() } * 0.20f)
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontSize = if (label.length > 3) 10.5.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = skirtPx * 0.80f * pressAnim
            },
        )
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
        Text(label, color = Color.White, fontFamily = SpaceGrotesk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
        Text(label, color = Color.White, fontFamily = SpaceGrotesk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

internal fun computeMouseControlsBarTopLeftPx(
    containerW: Float,
    containerH: Float,
    isLandscape: Boolean,
    screenRect: Rect,
    barWidthPx: Float,
    barHeightPx: Float,
    leftSafePx: Float,
    topSafePx: Float,
    rightSafePx: Float,
    bottomSafePx: Float,
    controlsTopPx: Float,
): Pair<Float, Float> {
    val maxX = (containerW - rightSafePx - barWidthPx).coerceAtLeast(leftSafePx)
    val maxY = (containerH - bottomSafePx - barHeightPx).coerceAtLeast(topSafePx)
    if (isLandscape) {
        val gapAboveControls = controlsTopPx - topSafePx
        if (gapAboveControls >= barHeightPx + 8f) {
            val y = (topSafePx + (gapAboveControls - barHeightPx) * 0.5f).coerceIn(topSafePx, maxY)
            return leftSafePx.coerceIn(leftSafePx, maxX) to y
        }
        if (!screenRect.isEmpty && screenRect.left - leftSafePx >= barWidthPx + 8f) {
            return leftSafePx to topSafePx.coerceIn(topSafePx, maxY)
        }
        return leftSafePx to topSafePx.coerceIn(topSafePx, maxY)
    }
    val centerX = ((containerW - barWidthPx) * 0.5f).coerceIn(leftSafePx, maxX)
    val screenBottom = if (!screenRect.isEmpty) screenRect.bottom else topSafePx
    val gapBelowScreen = controlsTopPx - screenBottom
    val y = if (gapBelowScreen >= barHeightPx + 12f) {
        (screenBottom + (gapBelowScreen - barHeightPx) * 0.40f).coerceIn(topSafePx, maxY)
    } else {
        (controlsTopPx - barHeightPx - 8f).coerceIn(topSafePx, maxY)
    }
    return centerX to y
}

@Composable
internal fun TouchMouseInteractiveSurface(
    screenRect: Rect,
    mouseAbsoluteMode: Boolean,
    mouseSensitivity: Float,
    mouseButtons: Int,
    onSendMouseDelta: (dx: Int, dy: Int, buttonsMask: Int) -> Unit,
    onSendMouseAbs: (absX: Int, absY: Int, buttonsMask: Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val latestRect by rememberUpdatedState(screenRect)
    val latestAbsMode by rememberUpdatedState(mouseAbsoluteMode)
    val latestSens by rememberUpdatedState(mouseSensitivity)
    val latestButtons by rememberUpdatedState(mouseButtons)
    val latestDelta by rememberUpdatedState(onSendMouseDelta)
    val latestAbs by rememberUpdatedState(onSendMouseAbs)

    fun mapToNorm(pos: Offset, containerW: Float, containerH: Float): Pair<Int, Int> {
        val r = if (latestRect.width > 12f && latestRect.height > 12f) latestRect else Rect(0f, 0f, containerW, containerH)
        val nx = ((pos.x - r.left) / r.width.coerceAtLeast(1f)).coerceIn(0f, 1f) * 2f - 1f
        val ny = ((pos.y - r.top) / r.height.coerceAtLeast(1f)).coerceIn(0f, 1f) * 2f - 1f
        val ax = (nx * 32767f).roundToInt().coerceIn(-32767, 32767)
        val ay = (ny * 32767f).roundToInt().coerceIn(-32767, 32767)
        return ax to ay
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val tapSlopPx = 12.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val startTime = System.currentTimeMillis()
                    val startPos = down.position
                    var lastPos = down.position
                    var totalTravel = 0f
                    var twoFingerTap = false

                    if (latestAbsMode) {
                        val (ax, ay) = mapToNorm(startPos, w, h)
                        latestAbs(ax, ay, latestButtons or NativeCore.MOUSE_LEFT)
                    }

                    while (true) {
                        val ev = awaitPointerEvent()
                        if (ev.changes.count { it.pressed } >= 2) twoFingerTap = true
                        val primary = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                        if (primary == null || !primary.pressed) {
                            val elapsed = System.currentTimeMillis() - startTime
                            if (latestAbsMode) {
                                val (ax, ay) = mapToNorm(primary?.position ?: lastPos, w, h)
                                latestAbs(ax, ay, latestButtons)
                            } else if (totalTravel <= tapSlopPx && elapsed <= 260L) {
                                val clickBit = if (twoFingerTap) NativeCore.MOUSE_RIGHT else NativeCore.MOUSE_LEFT
                                scope.launch {
                                    latestDelta(0, 0, latestButtons or clickBit)
                                    delay(45L)
                                    latestDelta(0, 0, latestButtons)
                                }
                            }
                            break
                        }
                        val cur = primary.position
                        val dx = cur.x - lastPos.x
                        val dy = cur.y - lastPos.y
                        totalTravel += hypot(dx, dy)
                        lastPos = cur
                        primary.consume()
                        if (latestAbsMode) {
                            val (ax, ay) = mapToNorm(cur, w, h)
                            latestAbs(ax, ay, latestButtons or NativeCore.MOUSE_LEFT)
                        } else if (dx != 0f || dy != 0f) {
                            latestDelta(
                                (dx * latestSens).roundToInt(),
                                (dy * latestSens).roundToInt(),
                                latestButtons,
                            )
                        }
                    }
                }
            },
    )
}

@Composable
internal fun TouchMouseFloatingControlsBar(
    mouseAbsoluteMode: Boolean,
    vertical: Boolean = false,
    compact: Boolean = false,
    onToggleMouseMode: () -> Unit,
    onLeftButtonChange: (Boolean) -> Unit,
    onRightButtonChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerMod = modifier
        .clip(RoundedCornerShape(14.dp))
        .background(Color(0xD80E111E))
        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f), RoundedCornerShape(14.dp))
        .padding(horizontal = 7.dp, vertical = 5.dp)
    val modePill: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(if (mouseAbsoluteMode) Color(0xFF0E7490) else Color(0xFF334155))
                .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(9.dp))
                .clickable(onClick = onToggleMouseMode)
                .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (mouseAbsoluteMode) "ABS" else "REL",
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = SpaceGrotesk,
            )
        }
    }
    if (vertical) {
        Column(
            modifier = containerMod,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TouchMouseHoldButton("LMB", Color(0xFF22C55E), onLeftButtonChange)
            TouchMouseHoldButton("RMB", Color(0xFFF59E0B), onRightButtonChange)
            modePill()
        }
    } else {
        Row(
            modifier = containerMod,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TouchMouseHoldButton("LMB", Color(0xFF22C55E), onLeftButtonChange, compact = compact)
            modePill()
            TouchMouseHoldButton("RMB", Color(0xFFF59E0B), onRightButtonChange, compact = compact)
        }
    }
}

@Composable
private fun TouchMouseHoldButton(
    label: String,
    accent: Color,
    onPressChange: (Boolean) -> Unit,
    compact: Boolean = false,
) {
    val latestOnPress by rememberUpdatedState(onPressChange)
    var pressed by remember { mutableStateOf(false) }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "windosMouseBtn_$label",
    )
    val baseColor = Color(0xFF181B2C)
    val skirtDark = remember(baseColor) { lerp(baseColor, Color.Black, 0.58f) }
    val skirtMid = remember(baseColor) { lerp(baseColor, Color.Black, 0.34f) }

    Box(
        modifier = Modifier
            .drawBehind {
                val w = size.width
                val h = size.height
                val skirtPx = 2.6.dp.toPx().coerceAtMost(h * 0.22f)
                val corner = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                val capTop = skirtPx * 0.80f * pressAnim
                val baseTop = skirtPx * (1f - 0.12f * pressAnim)
                val capH = (h - skirtPx * 0.5f).coerceAtLeast(8f)

                drawRoundRect(Color(0xCC030509), Offset(-1f, skirtPx * 0.35f), Size(w + 2f, capH + skirtPx * 0.5f), corner)
                if (pressAnim > 0.01f) {
                    val glowR = w * 0.62f
                    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.38f * pressAnim), Color.Transparent), Offset(w * 0.5f, capTop + capH * 0.5f), glowR), glowR, Offset(w * 0.5f, capTop + capH * 0.5f))
                }
                drawRoundRect(Color.Black.copy(alpha = 0.54f), Offset(0f, baseTop + 1f), Size(w, capH), corner)
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawRoundRect(lerp(skirtMid, skirtDark, t), Offset(0f, capTop + (baseTop - capTop) * t), Size(w, capH), corner)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(lerp(baseColor, Color.White, 0.14f * (1f - pressAnim)), lerp(baseColor, accent, 0.45f * pressAnim)),
                        startY = capTop,
                        endY = capTop + capH,
                    ),
                    topLeft = Offset(0f, capTop),
                    size = Size(w, capH),
                    cornerRadius = corner,
                )
                drawLine(
                    color = lerp(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.65f), pressAnim),
                    start = Offset(6.dp.toPx(), capTop + 1.5f),
                    end = Offset(w - 6.dp.toPx(), capTop + 1.5f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = lerp(accent.copy(alpha = 0.85f), accent, pressAnim),
                    topLeft = Offset(0f, capTop),
                    size = Size(w, capH),
                    cornerRadius = corner,
                    style = Stroke(width = (1.2f + 0.9f * pressAnim).dp.toPx()),
                )
            }
            .pointerInput(label) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val down = ev.changes.any { it.pressed }
                        if (down != pressed) {
                            pressed = down
                            latestOnPress(down)
                        }
                        ev.changes.forEach { it.consume() }
                    }
                }
            }
            .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = if (compact) 5.dp else 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (pressed) Color.White else Color.White.copy(alpha = 0.94f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = SpaceGrotesk,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 2.6.dp.toPx() * 0.5f * pressAnim
            },
        )
    }
}
