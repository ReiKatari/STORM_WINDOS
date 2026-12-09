package com.stormwindos.emulator.ui.emulator.overlay

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.platform.LocalLayoutDirection
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.CustomControlPos
import com.stormwindos.emulator.model.OrientationControlsLayout
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.RightStickMode
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.common.StormBackButtonBottomPadding
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.UnifiedBackButton
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.stormBottomSystemBarPadding
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlin.math.roundToInt

private enum class LayoutEditTarget {
    SCREEN,
    CONTROLS,
}

private enum class LayoutEditorCategory(
    @StringRes val labelRes: Int,
    val systems: List<ConsoleSystem>,
) {
    IBM_PC_DOS(
        R.string.skin_category_ibm_pc,
        listOf(
            ConsoleSystem.MS_DOS,
            ConsoleSystem.IBM_PCJR,
            ConsoleSystem.TANDY_VIS,
        ),
    ),
    MSX_FAMILY(
        R.string.windos_cat_msx_family,
        listOf(
            ConsoleSystem.MSX,
            ConsoleSystem.MSX2,
            ConsoleSystem.MSX2_PLUS,
            ConsoleSystem.MSX_TURBO_R,
            ConsoleSystem.SPECTRAVIDEO_SV318,
        ),
    ),
    WORKSTATION(
        R.string.skin_category_workstation,
        listOf(
            ConsoleSystem.WINDOWS_3X,
            ConsoleSystem.WINDOWS_9X,
        ),
    ),
}

internal fun clampEditorCenterPx(
    centerPx: Float,
    itemSizePx: Float,
    containerSizePx: Float,
    marginPx: Float,
): Float {
    val safeSize = itemSizePx.coerceAtLeast(1f)
    val safeContainer = containerSizePx.coerceAtLeast(safeSize + marginPx * 2f)
    val minCenter = safeSize / 2f + marginPx
    val maxCenter = (safeContainer - safeSize / 2f - marginPx).coerceAtLeast(minCenter)
    return centerPx.coerceIn(minCenter, maxCenter)
}

class LayoutEditorActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        val systemName = intent.getStringExtra("system") ?: ConsoleSystem.MS_DOS.name
        val initialSystem = runCatching { ConsoleSystem.valueOf(systemName) }.getOrDefault(ConsoleSystem.MS_DOS)

        setContent {
            StormWatermelonTheme {
                LayoutEditorScreen(
                    initialSystem = initialSystem,
                    onDone = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }
}

private fun computeEditorViewportRect(
    containerW: Float,
    containerH: Float,
    cfg: ScreenRectConfig,
    layout: OrientationControlsLayout,
    overlayScale: Float,
    hiddenControls: Set<String>,
    showRightStick: Boolean,
    showControls: Boolean,
    showHotkeys: Boolean,
    safeLeftPx: Float,
    safeTopPx: Float,
    safeRightPx: Float,
    safeBottomPx: Float,
    densityPxPerDp: Float,
): Rect {
    val (lRes, rRes, portTop) = BezelLayoutMath.computeControlReserveBounds(
        containerW = containerW,
        containerH = containerH,
        layout = layout,
        overlayScale = overlayScale,
        hiddenControls = hiddenControls,
        showRightStick = showRightStick,
        densityPxPerDp = densityPxPerDp,
    )
    return BezelLayoutMath.computeSafeViewportRect(
        containerW = containerW,
        containerH = containerH,
        cfg = cfg,
        nativeW = 640,
        nativeH = 480,
        safeLeftPx = safeLeftPx,
        safeTopPx = safeTopPx,
        safeRightPx = safeRightPx,
        safeBottomPx = safeBottomPx,
        controlsVisible = showControls,
        hotkeysVisible = showHotkeys,
        topBarReservePx = 50f * densityPxPerDp,
        bottomHotkeysReservePx = 44f * densityPxPerDp,
        leftControlReservePx = lRes,
        rightControlReservePx = rRes,
        portraitControlsTopPx = portTop,
    )
}

@Composable
private fun LayoutEditorScreen(
    initialSystem: ConsoleSystem,
    onDone: () -> Unit,
) {
    val colors = watermelon
    var activeSystem by remember { mutableStateOf(initialSystem) }
    var profile by remember(activeSystem) { mutableStateOf(WindosPrefs.getOverlayProfile(activeSystem)) }
    var editTarget by remember { mutableStateOf(LayoutEditTarget.SCREEN) }
    var showPlatformPicker by remember { mutableStateOf(false) }
    var showScreenSettingsModal by remember { mutableStateOf(false) }
    var showElementsModal by remember { mutableStateOf(false) }
    var orientationOverride by remember { mutableStateOf<Boolean?>(null) }
    var selectedControlKey by remember { mutableStateOf<String?>(null) }

    val screenConfigNow = LocalConfiguration.current
    val physicalLandscape = screenConfigNow.screenWidthDp > screenConfigNow.screenHeightDp
    val editIsLandscape = orientationOverride ?: physicalLandscape

    val saveAndDone = {
        WindosPrefs.saveOverlayProfile(activeSystem, profile)
        onDone()
    }

    BackHandler {
        when {
            showPlatformPicker -> showPlatformPicker = false
            showScreenSettingsModal -> showScreenSettingsModal = false
            showElementsModal -> showElementsModal = false
            else -> saveAndDone()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070E)),
    ) {
        // Zone 1: Fixed Top Toolbar (never covers canvas)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface.copy(alpha = 0.96f))
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable { showPlatformPicker = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = activeSystem.fullName,
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        if (editTarget == LayoutEditTarget.CONTROLS) {
                            showElementsModal = true
                        } else {
                            showScreenSettingsModal = true
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = if (editTarget == LayoutEditTarget.CONTROLS) Icons.Filled.Visibility else Icons.Filled.Tune,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        if (editTarget == LayoutEditTarget.CONTROLS) R.string.layout_elements_title else R.string.layout_screen_btn,
                    ),
                    color = colors.text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        val def = WindosPrefs.defaultOverlayFor(activeSystem)
                        profile = def
                        WindosPrefs.saveOverlayProfile(activeSystem, def)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = stringResource(R.string.reset),
                    tint = colors.text2,
                    modifier = Modifier.size(18.dp),
                )
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.green)
                    .clickable(onClick = saveAndDone)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.layout_done),
                    color = Color(0xFF05060A),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        // Zone 2: Edit Target Mode Tabs + Orientation Toggle (Portrait / Landscape independent)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface.copy(alpha = 0.90f))
                .stormHorizontalSafePadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            listOf(
                Triple(LayoutEditTarget.SCREEN, R.string.layout_mode_screen, Icons.Filled.AspectRatio),
                Triple(LayoutEditTarget.CONTROLS, R.string.layout_mode_controls, Icons.Filled.Gamepad),
            ).forEach { (mode, labelRes, icon) ->
                val selected = editTarget == mode
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.greenDim else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable { editTarget = mode }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) colors.green else colors.text2,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) colors.green else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Portrait / Landscape layout switcher so both orientations can be configured cleanly
            listOf(
                false to R.string.layout_portrait,
                true to R.string.layout_landscape,
            ).forEach { (landFlag, lblRes) ->
                val sel = editIsLandscape == landFlag
                Box(
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.green else colors.surface2)
                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable { orientationOverride = landFlag }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(lblRes),
                        color = if (sel) Color(0xFF05060A) else colors.text2,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )

        // Zone 3: Dedicated Clipped Interactive Canvas (strictly between toolbars & back button)
        val screenConfig = LocalConfiguration.current
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .background(Color(0xFF05070E)),
        ) {
            val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val isLandscape = editIsLandscape
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            val safeLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
            val safeRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
            val nodeMarginPx = with(density) { 6.dp.toPx() }
            val minCanvasXMargin = safeLeftPx + nodeMarginPx
            val maxCanvasMargin = maxOf(minCanvasXMargin, safeRightPx + nodeMarginPx)

            val currentScreenCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen
            val currentControls = if (isLandscape) profile.landscapeLayout else profile.portraitLayout

            fun updateScreenCfg(transform: (ScreenRectConfig) -> ScreenRectConfig) {
                val nextCfg = transform(currentScreenCfg)
                profile = if (isLandscape) {
                    profile.copy(landscapeScreen = nextCfg)
                } else {
                    profile.copy(portraitScreen = nextCfg)
                }
            }

            fun updateControls(transform: (OrientationControlsLayout) -> OrientationControlsLayout) {
                val nextCtrl = transform(currentControls)
                profile = if (isLandscape) {
                    profile.copy(landscapeLayout = nextCtrl)
                } else {
                    profile.copy(portraitLayout = nextCtrl)
                }
            }

            val chassisEnabled = WindosPrefs.enable3dChassisState.value
            val activeSkin = WindosSkinId.fromKey(WindosPrefs.getSkinKey(activeSystem), activeSystem)
            val viewportRect = computeEditorViewportRect(
                containerW = w,
                containerH = h,
                cfg = currentScreenCfg,
                layout = currentControls,
                overlayScale = profile.overlayScale,
                hiddenControls = profile.hiddenControls,
                showRightStick = profile.showRightStick,
                showControls = profile.showVirtualControls,
                showHotkeys = profile.showVirtualControls && profile.showQuickKeysBar,
                safeLeftPx = safeLeftPx,
                safeTopPx = 0f,
                safeRightPx = safeRightPx,
                safeBottomPx = 0f,
                densityPxPerDp = density.density,
            )

            val hideSkinNow = !chassisEnabled || (
                currentScreenCfg.hideSkinInFullscreen && (
                    currentScreenCfg.screenPreset == 1 ||
                        currentScreenCfg.screenPreset == 2 ||
                        (currentScreenCfg.useCustom && currentScreenCfg.widthFraction >= 0.96f && currentScreenCfg.heightFraction >= 0.88f)
                    )
                )
            if (!hideSkinNow && activeSkin != WindosSkinId.NONE) {
                ConsoleSkinOverlayView(
                    skin = activeSkin,
                    screenRect = currentScreenCfg,
                    isLandscape = isLandscape,
                    dimmingPct = WindosPrefs.getSkinDimming(activeSystem),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Alignment center snap guides
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                drawLine(
                    color = colors.green.copy(alpha = 0.22f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 1.5f,
                    pathEffect = dash,
                )
                drawLine(
                    color = colors.green.copy(alpha = 0.22f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5f,
                    pathEffect = dash,
                )
            }

            val vpWidthDp = with(density) { viewportRect.width.toDp() }
            val vpHeightDp = with(density) { viewportRect.height.toDp() }
            val latestW by rememberUpdatedState(w)
            val latestH by rememberUpdatedState(h)
            val latestViewportRect by rememberUpdatedState(viewportRect)
            val latestScreenCfg by rememberUpdatedState(currentScreenCfg)
            val latestUpdateScreenCfg by rememberUpdatedState(::updateScreenCfg)

            if (editTarget == LayoutEditTarget.SCREEN) {
                // Non-interactive ghost reference outlines for main controls so user aligns screen cleanly
                GhostControlOutline(
                    pos = currentControls.dpadPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = 96,
                    marginPx = nodeMarginPx,
                    accent = colors.green,
                )
                GhostControlOutline(
                    pos = currentControls.abxyPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = 98,
                    marginPx = nodeMarginPx,
                    accent = colors.red,
                )

                // Interactive draggable & resizable screen frame
                Box(
                    modifier = Modifier
                        .offset { IntOffset(viewportRect.left.roundToInt(), viewportRect.top.roundToInt()) }
                        .size(width = vpWidthDp, height = vpHeightDp)
                        .alpha(if (currentScreenCfg.screenHidden) 0.32f else 1.0f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xC20F172A))
                        .border(2.dp, if (currentScreenCfg.screenHidden) colors.red else colors.green, RoundedCornerShape(8.dp))
                        .pointerInput(activeSystem, isLandscape) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val cw = latestW
                                val ch = latestH
                                val vr = latestViewportRect
                                val curCx = vr.left + vr.width / 2f
                                val curCy = vr.top + vr.height / 2f
                                val curWf = vr.width / cw
                                val curHf = vr.height / ch
                                val clampedX = clampEditorCenterPx(curCx + dragAmount.x, vr.width, cw, 0f)
                                val clampedY = clampEditorCenterPx(curCy + dragAmount.y, vr.height, ch, 0f)
                                var nx = (clampedX / cw).coerceIn(0.05f, 0.95f)
                                val ny = (clampedY / ch).coerceIn(0.05f, 0.95f)
                                if (kotlin.math.abs(nx - 0.5f) < 0.018f) nx = 0.5f
                                latestUpdateScreenCfg {
                                    it.copy(
                                        useCustom = true,
                                        screenPreset = 4,
                                        centerX = nx,
                                        centerY = ny,
                                        widthFraction = if (it.useCustom) it.widthFraction else curWf.coerceIn(0.20f, 1.0f),
                                        heightFraction = if (it.useCustom) it.heightFraction else curHf.coerceIn(0.20f, 1.0f),
                                    )
                                }
                            }
                        },
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 38.dp),
                    ) {
                        Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.layout_screen_title_fmt,
                                activeSystem.fullName,
                                stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                            ),
                            color = Color.White,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${viewportRect.width.roundToInt()}x${viewportRect.height.roundToInt()} px | ${currentScreenCfg.rotationDeg}°",
                            color = colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                        if (vpHeightDp >= 125.dp) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.layout_drag_hint),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Bottom-Right Resize Handle (clear of info text)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(36.dp)
                            .clip(RoundedCornerShape(topStart = 10.dp))
                            .background(colors.green)
                            .pointerInput(activeSystem, isLandscape) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val cw = latestW
                                    val ch = latestH
                                    val vr = latestViewportRect
                                    val cfgSnap = latestScreenCfg
                                    val curWf = if (cfgSnap.useCustom) cfgSnap.widthFraction else (vr.width / cw)
                                    val curHf = if (cfgSnap.useCustom) cfgSnap.heightFraction else (vr.height / ch)
                                    val nwf = (curWf + (dragAmount.x * 1.6f) / cw).coerceIn(0.20f, 1.0f)
                                    val nhf = (curHf + (dragAmount.y * 1.6f) / ch).coerceIn(0.20f, 1.0f)
                                    latestUpdateScreenCfg {
                                        it.copy(
                                            useCustom = true,
                                            screenPreset = 4,
                                            widthFraction = nwf,
                                            heightFraction = nhf,
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("⤡", color = Color(0xFF05060A), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            } else {
                // Reference non-interactive outline of Screen Rect when editing Controls
                Box(
                    modifier = Modifier
                        .offset { IntOffset(viewportRect.left.roundToInt(), viewportRect.top.roundToInt()) }
                        .size(width = vpWidthDp, height = vpHeightDp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x330F172A))
                        .border(1.5.dp, colors.green.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                )

                val actionClusterLabel = when (activeSystem) {
                    ConsoleSystem.TANDY_VIS -> "VIS A/B/C"
                    ConsoleSystem.SPECTRAVIDEO_SV318 -> "FIRE 1/2"
                    else -> if (activeSystem.isWindows) "LMB / RMB" else if (activeSystem.isMsx) "TRG A/B" else "ABXY"
                }

                DraggableNode(
                    label = if (profile.useAnalogLeftStick) stringResource(R.string.layout_left_stick) else stringResource(R.string.layout_dpad),
                    pos = currentControls.dpadPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (96f * currentControls.dpadPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = if ("dpad" in profile.hiddenControls) colors.text3 else colors.green,
                    selected = selectedControlKey == "dpad",
                    hidden = "dpad" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "dpad" },
                    onMove = { next -> updateControls { it.copy(dpadPos = next) } },
                )
                if (profile.showRightStick) {
                    DraggableNode(
                        label = stringResource(R.string.layout_right_stick),
                        pos = currentControls.rightStickPos,
                        containerW = w,
                        containerH = h,
                        sizeDp = (90f * currentControls.rightStickPos.scale).roundToInt(),
                        marginPx = nodeMarginPx,
                        accent = if ("rightStick" in profile.hiddenControls) colors.text3 else Color(0xFF22C55E),
                        selected = selectedControlKey == "rightStick",
                        hidden = "rightStick" in profile.hiddenControls,
                        onSelect = { selectedControlKey = "rightStick" },
                        onMove = { next -> updateControls { it.copy(rightStickPos = next) } },
                    )
                }
                DraggableNode(
                    label = actionClusterLabel,
                    pos = currentControls.abxyPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (98f * currentControls.abxyPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = if ("abxy" in profile.hiddenControls) colors.text3 else colors.red,
                    selected = selectedControlKey == "abxy",
                    hidden = "abxy" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "abxy" },
                    onMove = { next -> updateControls { it.copy(abxyPos = next) } },
                )
                DraggableNode(
                    label = stringResource(R.string.layout_select),
                    pos = currentControls.selectPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (64f * currentControls.selectPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = colors.green,
                    selected = selectedControlKey == "select",
                    hidden = "select" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "select" },
                    onMove = { next -> updateControls { it.copy(selectPos = next) } },
                )
                DraggableNode(
                    label = stringResource(R.string.layout_start),
                    pos = currentControls.startPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (64f * currentControls.startPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = colors.green,
                    selected = selectedControlKey == "start",
                    hidden = "start" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "start" },
                    onMove = { next -> updateControls { it.copy(startPos = next) } },
                )
                DraggableNode(
                    label = "ESC",
                    pos = currentControls.escKeyPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (54f * currentControls.escKeyPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = Color(0xFF38BDF8),
                    selected = selectedControlKey == "esc",
                    hidden = "esc" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "esc" },
                    onMove = { next -> updateControls { it.copy(escKeyPos = next) } },
                )
                DraggableNode(
                    label = stringResource(R.string.layout_enter),
                    pos = currentControls.enterKeyPos,
                    containerW = w,
                    containerH = h,
                    sizeDp = (54f * currentControls.enterKeyPos.scale).roundToInt(),
                    marginPx = nodeMarginPx,
                    accent = Color(0xFF38BDF8),
                    selected = selectedControlKey == "enter",
                    hidden = "enter" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "enter" },
                    onMove = { next -> updateControls { it.copy(enterKeyPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Keyboard,
                    pos = currentControls.kbdTogglePos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("kbd" in profile.hiddenControls) colors.text3 else Color(0xFF06B6D4),
                    selected = selectedControlKey == "kbd",
                    hidden = "kbd" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "kbd" },
                    onMove = { next -> updateControls { it.copy(kbdTogglePos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Mouse,
                    pos = currentControls.mouseTogglePos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("mouse" in profile.hiddenControls) colors.text3 else Color(0xFF22C55E),
                    selected = selectedControlKey == "mouse",
                    hidden = "mouse" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "mouse" },
                    onMove = { next -> updateControls { it.copy(mouseTogglePos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Album,
                    pos = currentControls.diskBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("disk" in profile.hiddenControls) colors.text3 else Color(0xFFF59E0B),
                    selected = selectedControlKey == "disk",
                    hidden = "disk" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "disk" },
                    onMove = { next -> updateControls { it.copy(diskBtnPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Menu,
                    pos = currentControls.menuBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("menu" in profile.hiddenControls) colors.text3 else Color.White,
                    selected = selectedControlKey == "menu",
                    hidden = "menu" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "menu" },
                    onMove = { next -> updateControls { it.copy(menuBtnPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Save,
                    pos = currentControls.quickSaveBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("qsave" in profile.hiddenControls) colors.text3 else Color(0xFF38BDF8),
                    selected = selectedControlKey == "qsave",
                    hidden = "qsave" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "qsave" },
                    onMove = { next -> updateControls { it.copy(quickSaveBtnPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.Upload,
                    pos = currentControls.quickLoadBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("qload" in profile.hiddenControls) colors.text3 else Color(0xFFA855F7),
                    selected = selectedControlKey == "qload",
                    hidden = "qload" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "qload" },
                    onMove = { next -> updateControls { it.copy(quickLoadBtnPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.FastForward,
                    pos = currentControls.fastForwardBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("ff" in profile.hiddenControls) colors.text3 else Color(0xFF22C55E),
                    selected = selectedControlKey == "ff",
                    hidden = "ff" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "ff" },
                    onMove = { next -> updateControls { it.copy(fastForwardBtnPos = next) } },
                )
                DraggableIconNode(
                    icon = Icons.Filled.CameraAlt,
                    pos = currentControls.screenshotBtnPos,
                    containerW = w,
                    containerH = h,
                    marginPx = maxCanvasMargin,
                    accent = if ("screenshot" in profile.hiddenControls) colors.text3 else Color(0xFF00E5FF),
                    selected = selectedControlKey == "screenshot",
                    hidden = "screenshot" in profile.hiddenControls,
                    onSelect = { selectedControlKey = "screenshot" },
                    onMove = { next -> updateControls { it.copy(screenshotBtnPos = next) } },
                )

                // Floating Stick & Selected Control Inspector Strip
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.92f))
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (profile.useAnalogLeftStick) colors.green else colors.surface2)
                                .border(1.dp, if (profile.useAnalogLeftStick) colors.green else colors.line, RoundedCornerShape(8.dp))
                                .clickable { profile = profile.copy(useAnalogLeftStick = !profile.useAnalogLeftStick) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (profile.useAnalogLeftStick) "L: Analog Stick" else "L: D-Pad",
                                color = if (profile.useAnalogLeftStick) Color(0xFF05060A) else colors.text,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (profile.showRightStick) Color(0xFF22C55E) else colors.surface2)
                                .border(1.dp, if (profile.showRightStick) Color(0xFF22C55E) else colors.line, RoundedCornerShape(8.dp))
                                .clickable { profile = profile.copy(showRightStick = !profile.showRightStick) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (profile.showRightStick) "R-Stick: ON" else "R-Stick: OFF",
                                color = if (profile.showRightStick) Color(0xFF05060A) else colors.text,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (profile.showRightStick) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .clickable {
                                        val modes = RightStickMode.entries
                                        val nextMode = modes[(modes.indexOf(profile.rightStickMode) + 1) % modes.size]
                                        profile = profile.copy(rightStickMode = nextMode)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = profile.rightStickMode.name,
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    val selKey = selectedControlKey
                    if (selKey != null) {
                        val selPos = when (selKey) {
                            "dpad" -> currentControls.dpadPos
                            "rightStick" -> currentControls.rightStickPos
                            "abxy" -> currentControls.abxyPos
                            "select" -> currentControls.selectPos
                            "start" -> currentControls.startPos
                            "esc" -> currentControls.escKeyPos
                            "enter" -> currentControls.enterKeyPos
                            "kbd" -> currentControls.kbdTogglePos
                            "mouse" -> currentControls.mouseTogglePos
                            "disk" -> currentControls.diskBtnPos
                            "menu" -> currentControls.menuBtnPos
                            "qsave" -> currentControls.quickSaveBtnPos
                            "qload" -> currentControls.quickLoadBtnPos
                            "ff" -> currentControls.fastForwardBtnPos
                            "screenshot" -> currentControls.screenshotBtnPos
                            else -> null
                        }
                        if (selPos != null) {
                            val isHidden = selKey in profile.hiddenControls
                            fun applySelTransform(fn: (CustomControlPos) -> CustomControlPos) {
                                updateControls { cur ->
                                    when (selKey) {
                                        "dpad" -> cur.copy(dpadPos = fn(cur.dpadPos))
                                        "rightStick" -> cur.copy(rightStickPos = fn(cur.rightStickPos))
                                        "abxy" -> cur.copy(abxyPos = fn(cur.abxyPos))
                                        "select" -> cur.copy(selectPos = fn(cur.selectPos))
                                        "start" -> cur.copy(startPos = fn(cur.startPos))
                                        "esc" -> cur.copy(escKeyPos = fn(cur.escKeyPos))
                                        "enter" -> cur.copy(enterKeyPos = fn(cur.enterKeyPos))
                                        "kbd" -> cur.copy(kbdTogglePos = fn(cur.kbdTogglePos))
                                        "mouse" -> cur.copy(mouseTogglePos = fn(cur.mouseTogglePos))
                                        "disk" -> cur.copy(diskBtnPos = fn(cur.diskBtnPos))
                                        "menu" -> cur.copy(menuBtnPos = fn(cur.menuBtnPos))
                                        "qsave" -> cur.copy(quickSaveBtnPos = fn(cur.quickSaveBtnPos))
                                        "qload" -> cur.copy(quickLoadBtnPos = fn(cur.quickLoadBtnPos))
                                        "ff" -> cur.copy(fastForwardBtnPos = fn(cur.fastForwardBtnPos))
                                        "screenshot" -> cur.copy(screenshotBtnPos = fn(cur.screenshotBtnPos))
                                        else -> cur
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "$selKey ${((selPos.scale * 100f).roundToInt())}%",
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.5.sp,
                                )
                                Slider(
                                    value = selPos.scale.coerceIn(0.6f, 1.6f),
                                    onValueChange = { nextScale ->
                                        applySelTransform { it.copy(scale = nextScale.coerceIn(0.6f, 1.6f)) }
                                    },
                                    valueRange = 0.6f..1.6f,
                                    colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isHidden) colors.red else colors.surface2)
                                        .border(1.dp, if (isHidden) colors.red else colors.line, RoundedCornerShape(7.dp))
                                        .clickable {
                                            val nextSet = if (isHidden) profile.hiddenControls - selKey else profile.hiddenControls + selKey
                                            profile = profile.copy(hiddenControls = nextSet)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = stringResource(if (isHidden) R.string.layout_hidden_label else R.string.layout_visible_label),
                                        color = if (isHidden) Color.White else colors.text,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${stringResource(R.string.layout_opacity)} ${((selPos.alpha * 100f).roundToInt())}%",
                                    color = Color(0xFF38BDF8),
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.sp,
                                )
                                Slider(
                                    value = selPos.alpha.coerceIn(0.2f, 1.0f),
                                    onValueChange = { nextAlpha ->
                                        applySelTransform { it.copy(alpha = nextAlpha.coerceIn(0.2f, 1.0f)) }
                                    },
                                    valueRange = 0.2f..1.0f,
                                    colors = SliderDefaults.colors(thumbColor = Color(0xFF38BDF8), activeTrackColor = Color(0xFF38BDF8)),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Zone 4: Dedicated Bottom Bar for UnifiedBackButton (zero overlap)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface.copy(alpha = 0.94f))
                .stormBottomSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(top = 8.dp, bottom = StormBackButtonBottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            UnifiedBackButton(onClick = saveAndDone)
        }
    }

    // Modal C: Per-Button Visibility & Opacity Controls Dialog
    if (showElementsModal) {
        val toggleEntries: List<Triple<String, Int, Boolean>> = listOf(
            Triple("dpad", R.string.layout_dpad, "dpad" !in profile.hiddenControls),
            Triple("abxy", R.string.layout_mode_controls, "abxy" !in profile.hiddenControls),
            Triple("select", R.string.layout_select, "select" !in profile.hiddenControls),
            Triple("start", R.string.layout_start, "start" !in profile.hiddenControls),
            Triple("esc", R.string.layout_esc, "esc" !in profile.hiddenControls),
            Triple("enter", R.string.layout_enter, "enter" !in profile.hiddenControls),
            Triple("menu", R.string.qbtn_menu, "menu" !in profile.hiddenControls),
            Triple("qsave", R.string.qbtn_qsave, "qsave" !in profile.hiddenControls),
            Triple("qload", R.string.qbtn_qload, "qload" !in profile.hiddenControls),
            Triple("ff", R.string.qbtn_ff, "ff" !in profile.hiddenControls),
            Triple("screenshot", R.string.qbtn_screenshot, "screenshot" !in profile.hiddenControls),
            Triple("kbd", R.string.qbtn_kbd, "kbd" !in profile.hiddenControls),
            Triple("mouse", R.string.qbtn_mouse, "mouse" !in profile.hiddenControls),
            Triple("disk", R.string.qbtn_disk, "disk" !in profile.hiddenControls),
        )
        StormModalDialog(
            onDismissRequest = { showElementsModal = false },
            showBottomBackButton = true,
            maxWidth = 520.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                elevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.overlay_section_visibility),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .clickable { showElementsModal = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }

                    ScreenSliderRow(
                        label = stringResource(R.string.overlay_opacity),
                        valueText = "${(profile.overlayAlpha * 100f).roundToInt()}%",
                        value = profile.overlayAlpha.coerceIn(0.2f, 1.0f),
                        range = 0.2f..1.0f,
                    ) { v ->
                        profile = profile.copy(overlayAlpha = v.coerceIn(0.2f, 1.0f))
                    }

                    toggleEntries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (key, labelRes, visible) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (visible) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (visible) colors.green else colors.line, RoundedCornerShape(10.dp))
                                        .clickable {
                                            val next = if (visible) profile.hiddenControls + key else profile.hiddenControls - key
                                            profile = profile.copy(hiddenControls = next)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = if (visible) colors.green else colors.text3,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(labelRes),
                                        color = if (visible) colors.green else colors.text2,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // Modal A: Full-Name Platform Selector
    if (showPlatformPicker) {
        StormModalDialog(
            onDismissRequest = { showPlatformPicker = false },
            showBottomBackButton = true,
            maxWidth = 520.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                elevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.layout_pick_platform),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .clickable { showPlatformPicker = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        LayoutEditorCategory.entries.forEach { cat ->
                            Text(
                                text = stringResource(cat.labelRes),
                                color = colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            cat.systems.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { sys ->
                                        val selected = sys == activeSystem
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) colors.greenDim else colors.surface2)
                                                .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    WindosPrefs.saveOverlayProfile(activeSystem, profile)
                                                    activeSystem = sys
                                                    showPlatformPicker = false
                                                }
                                                .padding(horizontal = 8.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = sys.fullName,
                                                color = if (selected) colors.green else colors.text,
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal B: Spacious Zero-Overlap Screen Settings Dialog
    if (showScreenSettingsModal) {
        val isLandscape = editIsLandscape
        val currentScreenCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen
        fun updateScreenCfgModal(transform: (ScreenRectConfig) -> ScreenRectConfig) {
            val nextCfg = transform(currentScreenCfg)
            profile = if (isLandscape) {
                profile.copy(landscapeScreen = nextCfg)
            } else {
                profile.copy(portraitScreen = nextCfg)
            }
        }

        StormModalDialog(
            onDismissRequest = { showScreenSettingsModal = false },
            showBottomBackButton = true,
            maxWidth = 520.dp,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                elevation = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.layout_geometry_fmt,
                                activeSystem.fullName,
                                stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                            ),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .clickable { updateScreenCfgModal { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${currentScreenCfg.rotationDeg}°", color = colors.text, fontFamily = WatermelonMono, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .clickable { showScreenSettingsModal = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        // Presets in spacious 2x2 grid
                        Text(
                            text = stringResource(R.string.screen_preset_title),
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        val presets = listOf(
                            2 to R.string.screen_preset_fullscreen,
                            1 to R.string.screen_preset_max_fit,
                            0 to R.string.screen_preset_skin,
                            3 to R.string.screen_preset_integer,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presets.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (pid, labelRes) ->
                                        val sel = !currentScreenCfg.useCustom && currentScreenCfg.screenPreset == pid
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) colors.green else colors.surface2)
                                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    updateScreenCfgModal {
                                                        it.copy(
                                                            useCustom = false,
                                                            screenPreset = pid,
                                                            aspectMode = if (pid == 2) 2 else if (pid == 3) 1 else 0,
                                                            widthFraction = if (pid == 2 || pid == 1) 1.0f else if (isLandscape) 0.72f else 0.92f,
                                                            heightFraction = if (pid == 2 || pid == 1) 1.0f else if (isLandscape) 0.88f else 0.45f,
                                                            centerX = 0.50f,
                                                            centerY = if (pid == 2 || pid == 1 || isLandscape) 0.50f else 0.31f,
                                                        )
                                                    }
                                                }
                                                .padding(vertical = 8.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                                if (pid == 2) {
                                                    Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = if (sel) Color(0xFF05060A) else colors.green, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                }
                                                Text(
                                                    text = stringResource(labelRes),
                                                    color = if (sel) Color(0xFF05060A) else colors.text,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Aspect ratios in spacious 2x2 grid
                        val aspects = listOf(
                            0 to R.string.vid_aspect_orig,
                            1 to R.string.vid_aspect_int,
                            2 to R.string.vid_aspect_full,
                            3 to R.string.layout_aspect_free,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            aspects.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (m, labelRes) ->
                                        val sel = currentScreenCfg.aspectMode == m
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) colors.green else colors.surface2)
                                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                                                .clickable { updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, aspectMode = m) } }
                                                .padding(vertical = 7.dp, horizontal = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = stringResource(labelRes),
                                                color = if (sel) Color(0xFF05060A) else colors.text,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick alignment snaps in 2x2 grid
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    0.24f to R.string.screen_snap_top,
                                    0.50f to R.string.screen_snap_middle,
                                ).forEach { (yVal, lblRes) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surface2)
                                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                            .clickable { updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, centerY = yVal) } }
                                            .padding(vertical = 7.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(lblRes), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable { updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, centerY = 0.74f) } }
                                        .padding(vertical = 7.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.screen_snap_bottom), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable { updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, centerX = 0.50f) } }
                                        .padding(vertical = 7.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.layout_center_x), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        // Full-height non-overlapping Sliders
                        ScreenSliderRow(stringResource(R.string.layout_width), "${(currentScreenCfg.widthFraction * 100).roundToInt()}%", currentScreenCfg.widthFraction, 0.20f..1.0f) { v ->
                            updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, widthFraction = v) }
                        }
                        ScreenSliderRow(stringResource(R.string.layout_height), "${(currentScreenCfg.heightFraction * 100).roundToInt()}%", currentScreenCfg.heightFraction, 0.20f..1.0f) { v ->
                            updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, heightFraction = v) }
                        }
                        ScreenSliderRow(stringResource(R.string.layout_pos_x), "${(currentScreenCfg.centerX * 100).roundToInt()}%", currentScreenCfg.centerX, 0.05f..0.95f) { v ->
                            updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, centerX = v) }
                        }
                        ScreenSliderRow(stringResource(R.string.layout_pos_y), "${(currentScreenCfg.centerY * 100).roundToInt()}%", currentScreenCfg.centerY, 0.05f..0.95f) { v ->
                            updateScreenCfgModal { it.copy(useCustom = true, screenPreset = 4, centerY = v) }
                        }

                        // Master 3D Chassis Switch & Screen Visibility
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Hide Screen (${stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait)})",
                                color = colors.text,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            WatermelonSwitch(
                                checked = currentScreenCfg.screenHidden,
                                onCheckedChange = { hFlag -> updateScreenCfgModal { it.copy(screenHidden = hFlag) } },
                            )
                        }

                        val chassisEnabled = WindosPrefs.enable3dChassisState.value
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.ctrl_enable_3d_chassis), color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.ctrl_enable_3d_chassis_sub), color = colors.text2, fontSize = 10.5.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            WatermelonSwitch(
                                checked = chassisEnabled,
                                onCheckedChange = { WindosPrefs.setEnable3dChassis(it) },
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (chassisEnabled) 1f else 0.45f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.screen_hide_skin_fs), color = colors.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            WatermelonSwitch(
                                checked = currentScreenCfg.hideSkinInFullscreen,
                                onCheckedChange = { c ->
                                    if (chassisEnabled) {
                                        updateScreenCfgModal { it.copy(hideSkinInFullscreen = c) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GhostControlOutline(
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    sizeDp: Int,
    marginPx: Float,
    accent: Color,
) {
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val cxPx = clampEditorCenterPx(pos.xFraction * containerW, sizePx, containerW, marginPx)
    val cyPx = clampEditorCenterPx(pos.yFraction * containerH, sizePx, containerH, marginPx)
    Box(
        modifier = Modifier
            .offset { IntOffset((cxPx - sizePx / 2f).roundToInt(), (cyPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .alpha(0.16f)
            .clip(CircleShape)
            .border(1.5.dp, accent, CircleShape),
    )
}

@Composable
private fun ScreenSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.text2, fontSize = 11.5.sp)
            Text(valueText, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
        )
    }
}

@Composable
private fun DraggableNode(
    label: String,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    sizeDp: Int,
    marginPx: Float,
    accent: Color,
    selected: Boolean = false,
    hidden: Boolean = false,
    onSelect: () -> Unit = {},
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val clampedSize = sizeDp.coerceIn(38, 180)
    val sizePx = with(density) { clampedSize.dp.toPx() }
    val xPx = clampEditorCenterPx(pos.xFraction * containerW, sizePx, containerW, marginPx)
    val yPx = clampEditorCenterPx(pos.yFraction * containerH, sizePx, containerH, marginPx)
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestOnMove by rememberUpdatedState(onMove)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(clampedSize.dp)
            .alpha(if (hidden) 0.28f else pos.alpha.coerceIn(0.2f, 1.0f))
            .clip(CircleShape)
            .background(accent.copy(alpha = if (selected) 0.42f else 0.28f))
            .border(if (selected) 3.dp else 2.dp, if (selected) Color.White else accent, CircleShape)
            .clickable { onSelect() }
            .pointerInput(label) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                ) { change, dragAmount ->
                    change.consume()
                    val cw = latestW
                    val ch = latestH
                    val cur = latestPos
                    val nextCx = clampEditorCenterPx(cur.xFraction * cw + dragAmount.x, sizePx, cw, marginPx)
                    val nextCy = clampEditorCenterPx(cur.yFraction * ch + dragAmount.y, sizePx, ch, marginPx)
                    latestOnMove(cur.copy(xFraction = nextCx / cw, yFraction = nextCy / ch))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            lineHeight = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun DraggableIconNode(
    icon: ImageVector,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    marginPx: Float,
    accent: Color,
    selected: Boolean = false,
    hidden: Boolean = false,
    onSelect: () -> Unit = {},
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = (44f * pos.scale.coerceIn(0.6f, 1.6f)).roundToInt().coerceIn(32, 76)
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val xPx = clampEditorCenterPx(pos.xFraction * containerW, sizePx, containerW, marginPx)
    val yPx = clampEditorCenterPx(pos.yFraction * containerH, sizePx, containerH, marginPx)
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestOnMove by rememberUpdatedState(onMove)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .alpha(if (hidden) 0.28f else pos.alpha.coerceIn(0.2f, 1.0f))
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.28f) else Color(0xCC0D1220))
            .border(if (selected) 2.5.dp else 1.8.dp, if (selected) Color.White else accent, CircleShape)
            .clickable { onSelect() }
            .pointerInput(icon.name) {
                detectDragGestures(
                    onDragStart = { onSelect() },
                ) { change, dragAmount ->
                    change.consume()
                    val cw = latestW
                    val ch = latestH
                    val cur = latestPos
                    val nextCx = clampEditorCenterPx(cur.xFraction * cw + dragAmount.x, sizePx, cw, marginPx)
                    val nextCy = clampEditorCenterPx(cur.yFraction * ch + dragAmount.y, sizePx, ch, marginPx)
                    latestOnMove(cur.copy(xFraction = nextCx / cw, yFraction = nextCy / ch))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size((sizeDp * 0.45f).dp))
    }
}
