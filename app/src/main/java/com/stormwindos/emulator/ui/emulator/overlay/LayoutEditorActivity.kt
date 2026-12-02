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
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.common.StormBackButtonBottomPadding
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

private enum class LayoutEditorCategory(
    @StringRes val labelRes: Int,
    val systems: List<ConsoleSystem>,
) {
    IBM_PC_DOS(
        R.string.skin_category_ibm_pc,
        listOf(
            ConsoleSystem.MS_DOS,
            ConsoleSystem.IBM_PC,
            ConsoleSystem.IBM_PCJR,
            ConsoleSystem.TANDY_VIS,
            ConsoleSystem.FORTE_VFX1,
        ),
    ),
    MSX_FAMILY(
        R.string.windos_cat_msx_family,
        listOf(
            ConsoleSystem.MSX,
            ConsoleSystem.MSX2,
            ConsoleSystem.MSX2_PLUS,
            ConsoleSystem.MSX_TURBO_R,
        ),
    ),
    WORKSTATION(
        R.string.skin_category_workstation,
        listOf(
            ConsoleSystem.WINDOWS_3X,
            ConsoleSystem.WINDOWS_9X,
            ConsoleSystem.WINDOWS_NT,
            ConsoleSystem.WINDOWS_2000,
            ConsoleSystem.WINDOWS_XP,
            ConsoleSystem.IBM_OS2,
        ),
    ),
    SOVIET_PC(
        R.string.skin_category_soviet,
        listOf(
            ConsoleSystem.ISKRA_1030,
            ConsoleSystem.POISK,
            ConsoleSystem.ELEKTRONIKA_MS1502,
        ),
    ),
    ZEMMIX_SVI(
        R.string.skin_category_zemmix_svi,
        listOf(
            ConsoleSystem.DAEWOO_ZEMMIX,
            ConsoleSystem.SPECTRAVIDEO_SV318,
            ConsoleSystem.SPECTRAVIDEO_SV328,
        ),
    );

    companion object {
        fun forSystem(system: ConsoleSystem): LayoutEditorCategory =
            entries.firstOrNull { system in it.systems } ?: IBM_PC_DOS
    }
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
): Rect {
    val wf = when (cfg.screenPreset) {
        1, 2 -> 1.0f
        else -> cfg.widthFraction.coerceIn(0.20f, 1.0f)
    }
    val hf = when (cfg.screenPreset) {
        1, 2 -> 1.0f
        else -> cfg.heightFraction.coerceIn(0.20f, 1.0f)
    }
    val cx = containerW * if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 0.50f else cfg.centerX
    val cy = containerH * if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 0.50f else cfg.centerY
    val hw = (containerW * wf).coerceAtLeast(64f)
    val hh = (containerH * hf).coerceAtLeast(64f)
    val left = (cx - hw / 2f).coerceIn(0f, (containerW - hw).coerceAtLeast(0f))
    val top = (cy - hh / 2f).coerceIn(0f, (containerH - hh).coerceAtLeast(0f))
    return Rect(left, top, left + hw, top + hh)
}

@Composable
private fun LayoutEditorScreen(
    initialSystem: ConsoleSystem,
    onDone: () -> Unit,
) {
    val colors = watermelon
    var activeCategory by remember { mutableStateOf(LayoutEditorCategory.forSystem(initialSystem)) }
    var activeSystem by remember { mutableStateOf(initialSystem) }
    var profile by remember(activeSystem) { mutableStateOf(WindosPrefs.getOverlayProfile(activeSystem)) }
    var panelExpanded by remember { mutableStateOf(false) }

    val saveAndDone = {
        WindosPrefs.saveOverlayProfile(activeSystem, profile)
        onDone()
    }

    BackHandler(onBack = saveAndDone)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070E)),
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isLandscape = w > h
        val density = LocalDensity.current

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
                profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, landscapeLayout = nextCtrl)
            } else {
                profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, portraitLayout = nextCtrl)
            }
        }

        val activeSkin = WindosSkinId.fromKey(WindosPrefs.getSkinKey(activeSystem), activeSystem)
        val viewportRect = computeEditorViewportRect(w, h, currentScreenCfg)

        val hideSkinNow = currentScreenCfg.hideSkinInFullscreen && (
            currentScreenCfg.screenPreset == 1 ||
                currentScreenCfg.screenPreset == 2 ||
                (currentScreenCfg.useCustom && currentScreenCfg.widthFraction >= 0.96f && currentScreenCfg.heightFraction >= 0.88f)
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
                color = colors.green.copy(alpha = 0.20f),
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height),
                strokeWidth = 1.5f,
                pathEffect = dash,
            )
            drawLine(
                color = colors.green.copy(alpha = 0.20f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5f,
                pathEffect = dash,
            )
        }

        // Interactive draggable & resizable screen frame
        val vpWidthDp = with(density) { viewportRect.width.toDp() }
        val vpHeightDp = with(density) { viewportRect.height.toDp() }
        val latestW by rememberUpdatedState(w)
        val latestH by rememberUpdatedState(h)
        val latestViewportRect by rememberUpdatedState(viewportRect)
        val latestScreenCfg by rememberUpdatedState(currentScreenCfg)
        val latestUpdateScreenCfg by rememberUpdatedState(::updateScreenCfg)

        Box(
            modifier = Modifier
                .offset { IntOffset(viewportRect.left.roundToInt(), viewportRect.top.roundToInt()) }
                .size(width = vpWidthDp, height = vpHeightDp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xBB0F172A))
                .border(2.dp, colors.green, RoundedCornerShape(8.dp))
                .pointerInput(activeSystem, isLandscape) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val vr = latestViewportRect
                        val curCx = (vr.left + vr.width / 2f) / cw
                        val curCy = (vr.top + vr.height / 2f) / ch
                        val curWf = vr.width / cw
                        val curHf = vr.height / ch
                        var nx = (curCx + dragAmount.x / cw).coerceIn(0.05f, 0.95f)
                        val ny = (curCy + dragAmount.y / ch).coerceIn(0.05f, 0.95f)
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
                modifier = Modifier.align(Alignment.Center).padding(6.dp),
            ) {
                Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.layout_screen_title_fmt,
                        activeSystem.label,
                        stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                    ),
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text(
                    text = "${viewportRect.width.roundToInt()}x${viewportRect.height.roundToInt()} px | ${currentScreenCfg.rotationDeg}°",
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                )
                Text(
                    text = stringResource(R.string.layout_drag_hint),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                )
            }

            // Bottom-Right Resize Handle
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

        // Draggable Touch Controls for OrientationControlsLayout
        val actionClusterLabel = when (activeSystem) {
            ConsoleSystem.FORTE_VFX1 -> "PUCK / VR"
            ConsoleSystem.TANDY_VIS -> "VIS A/B/C"
            ConsoleSystem.DAEWOO_ZEMMIX -> "TRG 1/2"
            ConsoleSystem.SPECTRAVIDEO_SV318, ConsoleSystem.SPECTRAVIDEO_SV328 -> "FIRE 1/2"
            ConsoleSystem.WINDOWS_NT, ConsoleSystem.WINDOWS_2000, ConsoleSystem.WINDOWS_XP, ConsoleSystem.IBM_OS2 -> "LMB / CAD"
            else -> if (activeSystem.isWindows) "LMB / RMB" else if (activeSystem.isMsx) "TRG A/B" else "ABXY"
        }

        DraggableNode(
            label = stringResource(R.string.layout_dpad),
            pos = currentControls.dpadPos,
            containerW = w,
            containerH = h,
            sizeDp = 96,
            accent = colors.green,
            onMove = { next -> updateControls { it.copy(dpadPos = next) } },
        )
        DraggableNode(
            label = actionClusterLabel,
            pos = currentControls.abxyPos,
            containerW = w,
            containerH = h,
            sizeDp = 98,
            accent = colors.red,
            onMove = { next -> updateControls { it.copy(abxyPos = next) } },
        )
        DraggableNode(
            label = "SELECT",
            pos = currentControls.selectPos,
            containerW = w,
            containerH = h,
            sizeDp = 64,
            accent = colors.green,
            onMove = { next -> updateControls { it.copy(selectPos = next) } },
        )
        DraggableNode(
            label = "START",
            pos = currentControls.startPos,
            containerW = w,
            containerH = h,
            sizeDp = 64,
            accent = colors.green,
            onMove = { next -> updateControls { it.copy(startPos = next) } },
        )
        DraggableNode(
            label = "ESC",
            pos = currentControls.escKeyPos,
            containerW = w,
            containerH = h,
            sizeDp = 54,
            accent = Color(0xFF38BDF8),
            onMove = { next -> updateControls { it.copy(escKeyPos = next) } },
        )
        DraggableNode(
            label = "ENTER",
            pos = currentControls.enterKeyPos,
            containerW = w,
            containerH = h,
            sizeDp = 54,
            accent = Color(0xFF38BDF8),
            onMove = { next -> updateControls { it.copy(enterKeyPos = next) } },
        )
        DraggableIconNode(
            icon = Icons.Filled.Keyboard,
            pos = currentControls.kbdTogglePos,
            containerW = w,
            containerH = h,
            accent = Color(0xFF06B6D4),
            onMove = { next -> updateControls { it.copy(kbdTogglePos = next) } },
        )
        DraggableIconNode(
            icon = Icons.Filled.Mouse,
            pos = currentControls.mouseTogglePos,
            containerW = w,
            containerH = h,
            accent = Color(0xFF22C55E),
            onMove = { next -> updateControls { it.copy(mouseTogglePos = next) } },
        )
        DraggableIconNode(
            icon = Icons.Filled.Menu,
            pos = currentControls.menuBtnPos,
            containerW = w,
            containerH = h,
            accent = Color.White,
            onMove = { next -> updateControls { it.copy(menuBtnPos = next) } },
        )
        DraggableIconNode(
            icon = Icons.Filled.Save,
            pos = currentControls.quickSaveBtnPos,
            containerW = w,
            containerH = h,
            accent = Color(0xFF38BDF8),
            onMove = { next -> updateControls { it.copy(quickSaveBtnPos = next) } },
        )
        DraggableIconNode(
            icon = Icons.Filled.Upload,
            pos = currentControls.quickLoadBtnPos,
            containerW = w,
            containerH = h,
            accent = Color(0xFFA855F7),
            onMove = { next -> updateControls { it.copy(quickLoadBtnPos = next) } },
        )

        // Floating Top Bar + Collapsible Precision Screen Panel
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(top = 8.dp, start = 8.dp, end = 8.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface.copy(alpha = 0.95f))
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                LayoutEditorCategory.entries.chunked(3).forEach { catRow ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        catRow.forEach { cat ->
                            val sel = cat == activeCategory
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .clickable {
                                        WindosPrefs.saveOverlayProfile(activeSystem, profile)
                                        activeCategory = cat
                                        if (activeSystem !in cat.systems) {
                                            activeSystem = cat.systems.first()
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(cat.labelRes),
                                    color = if (sel) Color(0xFF05060A) else colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(3 - catRow.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                activeCategory.systems.chunked(3).forEach { rowSys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowSys.forEach { sys ->
                            val sel = sys == activeSystem
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        WindosPrefs.saveOverlayProfile(activeSystem, profile)
                                        activeSystem = sys
                                    }
                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    sys.label,
                                    color = if (sel) colors.green else colors.text,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(3 - rowSys.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable { panelExpanded = !panelExpanded }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.layout_screen_btn), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Icon(
                                if (panelExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable {
                                val def = WindosPrefs.defaultOverlayFor(activeSystem)
                                profile = def
                                WindosPrefs.saveOverlayProfile(activeSystem, def)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(stringResource(R.string.reset), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.green)
                            .clickable(onClick = saveAndDone)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Text(stringResource(R.string.layout_done), color = Color(0xFF05060A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (panelExpanded) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface.copy(alpha = 0.96f))
                        .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(
                                R.string.layout_geometry_fmt,
                                activeSystem.label,
                                stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                            ),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .clickable { updateScreenCfg { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${currentScreenCfg.rotationDeg}°", color = colors.text, fontFamily = WatermelonMono, fontSize = 10.sp)
                            }
                        }
                    }

                    val presets = listOf(
                        2 to R.string.screen_preset_fullscreen,
                        1 to R.string.screen_preset_max_fit,
                        0 to R.string.screen_preset_skin,
                        3 to R.string.screen_preset_integer,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        presets.forEach { (pid, labelRes) ->
                            val sel = !currentScreenCfg.useCustom && currentScreenCfg.screenPreset == pid
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        updateScreenCfg {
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
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (pid == 2) {
                                        Icon(Icons.Filled.Fullscreen, contentDescription = null, tint = if (sel) Color(0xFF05060A) else colors.green, modifier = Modifier.size(12.dp))
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    Text(stringResource(labelRes), color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(0 to R.string.vid_aspect_orig, 1 to R.string.vid_aspect_int, 2 to R.string.vid_aspect_full, 3 to R.string.layout_aspect_free).forEach { (m, labelRes) ->
                            val sel = currentScreenCfg.aspectMode == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .clickable { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, aspectMode = m) } }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(labelRes), color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            0.24f to R.string.screen_snap_top,
                            0.50f to R.string.screen_snap_middle,
                            0.74f to R.string.screen_snap_bottom,
                        ).forEach { (yVal, lblRes) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface2)
                                    .clickable { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = yVal) } }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(lblRes), color = colors.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .clickable { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerX = 0.50f) } }
                                .padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CenterFocusStrong, contentDescription = null, tint = colors.green, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(stringResource(R.string.layout_center_x), color = colors.text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    ScreenSliderRow(stringResource(R.string.layout_width), "${(currentScreenCfg.widthFraction * 100).roundToInt()}%", currentScreenCfg.widthFraction, 0.20f..1.0f) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, widthFraction = v) }
                    }
                    ScreenSliderRow(stringResource(R.string.layout_height), "${(currentScreenCfg.heightFraction * 100).roundToInt()}%", currentScreenCfg.heightFraction, 0.20f..1.0f) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, heightFraction = v) }
                    }
                    ScreenSliderRow(stringResource(R.string.layout_pos_x), "${(currentScreenCfg.centerX * 100).roundToInt()}%", currentScreenCfg.centerX, 0.05f..0.95f) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerX = v) }
                    }
                    ScreenSliderRow(stringResource(R.string.layout_pos_y), "${(currentScreenCfg.centerY * 100).roundToInt()}%", currentScreenCfg.centerY, 0.05f..0.95f) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = v) }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.screen_hide_skin_fs), color = colors.text, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = currentScreenCfg.hideSkinInFullscreen,
                            onCheckedChange = { c -> updateScreenCfg { it.copy(hideSkinInFullscreen = c) } },
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .stormBottomSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(bottom = StormBackButtonBottomPadding),
        ) {
            UnifiedBackButton(onClick = saveAndDone)
        }
    }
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
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.text2, fontSize = 11.sp)
            Text(valueText, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
            modifier = Modifier.height(26.dp),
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
    accent: Color,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestOnMove by rememberUpdatedState(onMove)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.28f))
            .border(2.dp, accent, CircleShape)
            .pointerInput(label) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val cw = latestW
                    val ch = latestH
                    val cur = latestPos
                    val nx = ((cur.xFraction * cw + dragAmount.x) / cw).coerceIn(0.03f, 0.97f)
                    val ny = ((cur.yFraction * ch + dragAmount.y) / ch).coerceIn(0.05f, 0.95f)
                    latestOnMove(cur.copy(xFraction = nx, yFraction = ny))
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
        )
    }
}

@Composable
private fun DraggableIconNode(
    icon: ImageVector,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    accent: Color,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = 44
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestOnMove by rememberUpdatedState(onMove)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xCC0D1220))
            .border(1.8.dp, accent, CircleShape)
            .pointerInput(icon.name) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val cw = latestW
                    val ch = latestH
                    val cur = latestPos
                    val nx = ((cur.xFraction * cw + dragAmount.x) / cw).coerceIn(0.03f, 0.97f)
                    val ny = ((cur.yFraction * ch + dragAmount.y) / ch).coerceIn(0.05f, 0.95f)
                    latestOnMove(cur.copy(xFraction = nx, yFraction = ny))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
    }
}
