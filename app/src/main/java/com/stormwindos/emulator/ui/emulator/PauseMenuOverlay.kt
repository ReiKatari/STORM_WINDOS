package com.stormwindos.emulator.ui.emulator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.common.StormBackButtonBottomPadding
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormModalBackBarReservedHeight
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPreferenceCardRow
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.UnifiedBackButton
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.bouncingClickable
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.settings.InterlockInlineHint
import com.stormwindos.emulator.ui.settings.VideoInterlockBanner
import com.stormwindos.emulator.ui.settings.VideoInterlockCompactLine
import com.stormwindos.emulator.ui.settings.applyBalancedCompilerProfile
import com.stormwindos.emulator.ui.settings.computeVideoInterlockState
import com.stormwindos.emulator.ui.settings.readDisplayRefreshHz
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ru.stormgames.windos.CompilerStats
import ru.stormgames.windos.NativeCore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class PauseSubDialog {
    NONE,
    SLOTS,
    VIDEO,
    AUDIO,
    COMPILER,
    CUSTOMIZER,
}

private enum class ConfirmAction {
    NONE,
    RESET,
    EXIT,
}

private data class PauseTileItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val extendedOnly: Boolean = false,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

private fun formatPlayTimeLabel(seconds: Long, hoursUnit: String, minutesUnit: String): String {
    if (seconds < 60L) return ""
    val mins = seconds / 60L
    val hrs = mins / 60L
    val rem = mins % 60L
    return if (hrs > 0L) "${hrs}${hoursUnit} ${rem}${minutesUnit}" else "${mins}${minutesUnit}"
}

private fun compilerModeShortLabel(mode: Int): String = when (mode) {
    NativeCore.COMPILER_OFF -> "OFF"
    NativeCore.COMPILER_BALANCED -> "BAL"
    NativeCore.COMPILER_TURBO -> "TURBO"
    NativeCore.COMPILER_MAX -> "MAX"
    else -> "TURBO"
}

@Composable
fun PauseMenuOverlay(
    rom: RomEntry,
    system: ConsoleSystem,
    sessionStartMs: Long,
    activeCoreName: String,
    activeBackendLabel: String,
    compilerStats: CompilerStats,
    showVirtualKeyboard: Boolean,
    touchMouseEnabled: Boolean,
    onResume: () -> Unit,
    onQuickSave: (Int) -> Unit,
    onQuickLoad: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onOpenSkinPicker: () -> Unit,
    onOpenOverlayPicker: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenRamFinder: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onConfigApplied: () -> Unit,
    onTakeScreenshot: () -> Unit,
    onOpenSettings: () -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp

    var subDialog by remember { mutableStateOf(PauseSubDialog.NONE) }
    var confirmAction by remember { mutableStateOf(ConfirmAction.NONE) }
    var activeQuickSlot by remember { mutableIntStateOf(prefs.getInt("active_quick_slot", 1).coerceIn(1, 10)) }
    var hiddenKeys by remember {
        mutableStateOf(prefs.getStringSet("hidden_pause_tiles", emptySet())?.toSet() ?: emptySet())
    }
    var isExtended by remember { mutableStateOf(prefs.getBoolean("extended_pause_menu", false)) }

    val batteryManager = remember(context) { context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager }
    var batteryLevel by remember { mutableStateOf<Int?>(null) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var currentTimeStr by remember { mutableStateOf(timeFmt.format(Date())) }
    var sessionDurationMs by remember { mutableStateOf((System.currentTimeMillis() - sessionStartMs).coerceAtLeast(0L)) }

    LaunchedEffect(batteryManager) {
        while (true) {
            val level = withContext(Dispatchers.IO) {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            }
            batteryLevel = if (level in 0..100) level else null
            currentTimeStr = timeFmt.format(Date())
            sessionDurationMs = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(0L)
            delay(15_000L)
        }
    }

    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val formattedSession = remember(sessionDurationMs, hoursUnit, minutesUnit) {
        val secs = sessionDurationMs / 1000L
        val mins = secs / 60L
        val hrs = mins / 60L
        val rem = mins % 60L
        when {
            mins < 1L -> context.getString(R.string.pause_session_lt_min)
            hrs > 0L -> "${hrs}${hoursUnit} ${rem}${minutesUnit}"
            else -> "${mins}${minutesUnit}"
        }
    }

    BackHandler {
        when {
            subDialog != PauseSubDialog.NONE -> subDialog = PauseSubDialog.NONE
            confirmAction != ConfirmAction.NONE -> confirmAction = ConfirmAction.NONE
            else -> onResume()
        }
    }

    val compilerMode = WindosPrefs.getEffectiveCompilerMode()
    val compilerBadge = compilerModeShortLabel(compilerMode)

    val allTiles = listOf(
        PauseTileItem("save_state", stringResource(R.string.pause_save_state), Icons.Filled.Download, "#$activeQuickSlot") {
            onQuickSave(activeQuickSlot)
            onResume()
        },
        PauseTileItem("load_state", stringResource(R.string.pause_load_state), Icons.Filled.Upload, "#$activeQuickSlot") {
            onQuickLoad(activeQuickSlot)
            onResume()
        },
        PauseTileItem("keyboard", "Keyboard", Icons.Filled.Keyboard, if (showVirtualKeyboard) "ON" else null) {
            onToggleKeyboard()
            onResume()
        },
        PauseTileItem("mouse", "Touch Mouse", Icons.Filled.Mouse, if (touchMouseEnabled) "ON" else null) {
            onToggleMouse()
            onResume()
        },
        PauseTileItem("compiler", "Compiler", Icons.Filled.Bolt, compilerBadge) {
            subDialog = PauseSubDialog.COMPILER
        },
        PauseTileItem("screenshot", stringResource(R.string.pause_screenshot), Icons.Filled.CameraAlt) {
            onTakeScreenshot()
            onResume()
        },
        PauseTileItem("skins", stringResource(R.string.pause_skins), Icons.Filled.Devices, system.label) {
            onOpenSkinPicker()
        },
        PauseTileItem("overlay", stringResource(R.string.pause_overlay), Icons.Filled.Gamepad) {
            onOpenOverlayPicker()
        },
        PauseTileItem("screen", stringResource(R.string.pause_screen), Icons.Filled.AspectRatio) {
            onOpenLayoutEditor()
        },
        PauseTileItem("video", stringResource(R.string.pause_video), Icons.Filled.Palette, extendedOnly = true) {
            subDialog = PauseSubDialog.VIDEO
        },
        PauseTileItem("audio", stringResource(R.string.pause_audio), Icons.Filled.GraphicEq, extendedOnly = true) {
            subDialog = PauseSubDialog.AUDIO
        },
        PauseTileItem("multiplayer", stringResource(R.string.pause_multiplayer), Icons.Filled.Cable, extendedOnly = true) {
            onOpenMultiplayer()
        },
        PauseTileItem("ram_finder", stringResource(R.string.pause_ram_finder), Icons.Filled.Search, extendedOnly = true) {
            onOpenRamFinder()
        },
        PauseTileItem("settings", stringResource(R.string.settings), Icons.Filled.Settings) {
            onOpenSettings()
        },
        PauseTileItem("reset", stringResource(R.string.pause_reset), Icons.Filled.RestartAlt, destructive = true) {
            confirmAction = ConfirmAction.RESET
        },
        PauseTileItem("exit", stringResource(R.string.pause_exit), Icons.AutoMirrored.Filled.Logout, destructive = true) {
            confirmAction = ConfirmAction.EXIT
        },
    )

    val displayedTiles = remember(allTiles, isExtended, hiddenKeys) {
        allTiles.filter { tile ->
            (isExtended || !tile.extendedOnly) && !hiddenKeys.contains(tile.key)
        }
    }

    val gridColumns = if (isLandscape) {
        when {
            displayedTiles.size <= 9 -> 3
            displayedTiles.size <= 12 -> 4
            else -> 5
        }
    } else {
        3
    }
    val panelMaxWidth = if (isLandscape) {
        when (gridColumns) {
            3 -> 480.dp
            4 -> 560.dp
            else -> 650.dp
        }
    } else {
        460.dp
    }
    val horizontalEdge = if (isLandscape) 16.dp else 12.dp
    val compactHeight = displayedTiles.size > 12

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.84f else 0.68f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onResume() },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(
                    top = if (isLandscape) 4.dp else 8.dp,
                    bottom = StormModalBackBarReservedHeight,
                ),
            contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = panelMaxWidth)
                    .fillMaxWidth()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 1. Top Information Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalEdge, vertical = if (isLandscape) 3.dp else 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                        .padding(horizontal = 11.dp, vertical = if (isLandscape) 6.dp else 7.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(if (isLandscape) 34.dp else 36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val cover = rom.coverPath
                                if (!cover.isNullOrBlank() && File(cover).exists()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(File(cover)).build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(Icons.Filled.VideogameAsset, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(Modifier.width(9.dp))

                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = rom.title.ifBlank { rom.fileName },
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = if (isLandscape) 13.5.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 1.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(colors.red.copy(alpha = 0.18f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.pause_paused_label),
                                            color = colors.red,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(system.accentHex).copy(alpha = 0.22f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = system.label,
                                            color = Color(system.accentHex),
                                            fontFamily = WatermelonMono,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    val pt = formatPlayTimeLabel(rom.playTimeSeconds, hoursUnit, minutesUnit)
                                    if (pt.isNotEmpty()) {
                                        Text(pt, color = colors.text2, fontSize = 9.5.sp, modifier = Modifier.padding(start = 6.dp))
                                    }
                                    if (isLandscape) {
                                        Text(
                                            text = buildString {
                                                append(" | ")
                                                append(currentTimeStr)
                                                if (batteryLevel != null) append(" | $batteryLevel%")
                                                append(" | ")
                                                append(formattedSession)
                                            },
                                            color = colors.text2,
                                            fontFamily = WatermelonMono,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.5.dp, colors.green.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                                    .bouncingClickable(onClick = onResume)
                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.pause_resume), color = colors.green, fontFamily = SpaceGrotesk, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }

                        if (!isLandscape) {
                            Spacer(Modifier.height(5.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surface2.copy(alpha = 0.78f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = colors.text2, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(currentTimeStr, color = colors.text, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (batteryLevel != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.BatteryStd,
                                            contentDescription = null,
                                            tint = if (batteryLevel!! <= 20) colors.red else colors.green,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text("$batteryLevel%", color = colors.text, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.HourglassTop, contentDescription = null, tint = colors.text2, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("$formattedSession | $activeCoreName | $activeBackendLabel", color = colors.text2, fontFamily = WatermelonMono, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                // 2. Quick Save Slot Bar (Portrait)
                if (!isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalEdge, vertical = 3.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .clickable { subDialog = PauseSubDialog.SLOTS }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(stringResource(R.string.pause_quick_slot_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(stringResource(R.string.pause_quick_slot_fmt, activeQuickSlot), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val pauseOverlayProf = WindosPrefs.getOverlayProfile(system)
                val isVulkanActive = activeBackendLabel.startsWith("Vulkan", ignoreCase = true) || WindosPrefs.rendererBackendState.intValue == 1
                val pauseRefreshHz = remember { readDisplayRefreshHz(context) }
                val pauseVideoInterlock = computeVideoInterlockState(
                    activeSlangpPath = pauseOverlayProf.retroArchShaderPath,
                    effectiveFilter = pauseOverlayProf.shaderOverlay,
                    fsrMode = WindosPrefs.fsrModeState.intValue,
                    isVulkan = isVulkanActive,
                    displayRefreshHz = pauseRefreshHz,
                    fsrQualityMode = WindosPrefs.fsrQualityState.intValue,
                    fsrSharpness = WindosPrefs.rcasSharpnessState.value,
                )
                VideoInterlockCompactLine(
                    state = pauseVideoInterlock,
                    modifier = Modifier.padding(horizontal = horizontalEdge, vertical = 2.dp),
                    onClick = { subDialog = PauseSubDialog.VIDEO },
                )

                // 3. Compact Customizable Icon Tile Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = if (isLandscape) 260.dp else 430.dp)
                        .padding(horizontal = horizontalEdge, vertical = 4.dp),
                ) {
                    items(displayedTiles, key = { it.key }) { tile ->
                        PauseTileCard(tile = tile, compactHeight = compactHeight)
                    }
                }

                // 4. Bottom Controls Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalEdge, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                                .clickable { subDialog = PauseSubDialog.SLOTS }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                            Text(stringResource(R.string.pause_quick_slot_fmt, activeQuickSlot), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isLandscape) 38.dp else 40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .clickable {
                                val next = !isExtended
                                isExtended = next
                                prefs.edit().putBoolean("extended_pause_menu", next).apply()
                            }
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
                            Icon(Icons.Filled.DashboardCustomize, contentDescription = null, tint = if (isExtended) colors.green else colors.text2, modifier = Modifier.size(15.dp))
                            Text(
                                text = stringResource(R.string.pause_extended_menu),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = isExtended,
                            onCheckedChange = { v ->
                                isExtended = v
                                prefs.edit().putBoolean("extended_pause_menu", v).apply()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.green,
                                checkedTrackColor = colors.greenDim,
                                uncheckedThumbColor = colors.text,
                                uncheckedTrackColor = colors.line,
                            ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .height(if (isLandscape) 38.dp else 40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .bouncingClickable { subDialog = PauseSubDialog.CUSTOMIZER }
                            .padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                            Text(stringResource(R.string.pause_customize), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .stormHorizontalSafePadding()
                .padding(bottom = StormBackButtonBottomPadding),
            contentAlignment = Alignment.Center,
        ) {
            UnifiedBackButton(onClick = onResume)
        }
    }

    if (confirmAction != ConfirmAction.NONE) {
        val isReset = confirmAction == ConfirmAction.RESET
        StormModalDialog(onDismissRequest = { confirmAction = ConfirmAction.NONE }, showBottomBackButton = true, maxWidth = 420.dp) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(if (isReset) R.string.pause_reset else R.string.pause_exit),
                        color = colors.red,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(if (isReset) R.string.pause_confirm_reset else R.string.pause_confirm_exit),
                        color = colors.text,
                        fontSize = 13.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .clickable { confirmAction = ConfirmAction.NONE }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.cancel), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.red)
                                .clickable {
                                    val act = confirmAction
                                    confirmAction = ConfirmAction.NONE
                                    if (act == ConfirmAction.RESET) onReset() else onExit()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.confirm), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    when (subDialog) {
        PauseSubDialog.SLOTS -> SaveSlotsDialog(
            rom = rom,
            activeSlot = activeQuickSlot,
            onSelectActive = { slot ->
                activeQuickSlot = slot
                prefs.edit().putInt("active_quick_slot", slot).apply()
            },
            onSaveSlot = { slot ->
                activeQuickSlot = slot
                prefs.edit().putInt("active_quick_slot", slot).apply()
                onSaveSlot(slot)
            },
            onLoadSlot = { slot ->
                activeQuickSlot = slot
                prefs.edit().putInt("active_quick_slot", slot).apply()
                onLoadSlot(slot)
                subDialog = PauseSubDialog.NONE
                onResume()
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
        PauseSubDialog.VIDEO -> VideoSettingsDialog(
            system = system,
            isVulkanActive = activeBackendLabel.startsWith("Vulkan", ignoreCase = true) || WindosPrefs.rendererBackendState.intValue == 1,
            onConfigApplied = onConfigApplied,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
        PauseSubDialog.AUDIO -> AudioSettingsDialog(
            onConfigApplied = onConfigApplied,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
        PauseSubDialog.COMPILER -> CompilerSettingsDialog(
            compilerStats = compilerStats,
            onConfigApplied = onConfigApplied,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
        PauseSubDialog.CUSTOMIZER -> PauseCustomizerDialog(
            allTiles = allTiles,
            hiddenKeys = hiddenKeys,
            onToggleHidden = { key ->
                val next = hiddenKeys.toMutableSet()
                if (next.contains(key)) next.remove(key) else next.add(key)
                hiddenKeys = next
                prefs.edit().putStringSet("hidden_pause_tiles", next).apply()
            },
            onResetAll = {
                hiddenKeys = emptySet()
                prefs.edit().putStringSet("hidden_pause_tiles", emptySet()).apply()
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
        PauseSubDialog.NONE -> {}
    }
}

@Composable
private fun PauseTileCard(
    tile: PauseTileItem,
    compactHeight: Boolean,
) {
    val colors = watermelon
    val iconTint = if (tile.destructive) colors.red else colors.green
    val borderCol = if (tile.destructive) colors.red.copy(alpha = 0.45f) else colors.line

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compactHeight) 62.dp else 72.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface)
            .border(1.dp, borderCol, RoundedCornerShape(13.dp))
            .bouncingClickable(onClick = tile.onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        if (!tile.badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.greenDim)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(tile.badge, color = colors.green, fontFamily = WatermelonMono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(tile.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(if (compactHeight) 20.dp else 22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = tile.label,
                color = if (tile.destructive) colors.red else colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = if (compactHeight) 10.5.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PauseCustomizerDialog(
    allTiles: List<PauseTileItem>,
    hiddenKeys: Set<String>,
    onToggleHidden: (String) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.pause_customize), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allTiles.forEach { tile ->
                        val visible = !hiddenKeys.contains(tile.key)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .clickable { onToggleHidden(tile.key) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Icon(tile.icon, contentDescription = null, tint = if (tile.destructive) colors.red else colors.green, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(tile.label, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            WatermelonSwitch(checked = visible, onCheckedChange = { onToggleHidden(tile.key) })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .clickable(onClick = onResetAll)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.reset), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.green)
                            .clickable(onClick = onDismiss)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.confirm), color = Color(0xFF05060A), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSlotsDialog(
    rom: RomEntry,
    activeSlot: Int,
    onSelectActive: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val fmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.pause_slots), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (slot in 1..10) {
                        val file = remember(refreshTick, slot) { RomRepository.getStateFile(context, rom.path, slot) }
                        val thumb = remember(refreshTick, slot) { File("${file.absolutePath}.png") }
                        val exists = file.exists() && file.length() > 0L
                        val isAct = slot == activeSlot

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .border(if (isAct) 1.5.dp else 1.dp, if (isAct) colors.green else colors.line, RoundedCornerShape(12.dp))
                                .clickable { onSelectActive(slot) }
                                .padding(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0E17)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val thumbPath = thumb.absolutePath
                                val bmp by produceState<ImageBitmap?>(initialValue = null, key1 = thumbPath, key2 = refreshTick) {
                                    value = withContext(Dispatchers.IO) {
                                        val thumbFile = File(thumbPath)
                                        if (!thumbFile.exists() || thumbFile.length() <= 0L) return@withContext null
                                        val opts = BitmapFactory.Options().apply {
                                            inPreferredConfig = Bitmap.Config.RGB_565
                                            inSampleSize = 2
                                        }
                                        BitmapFactory.decodeFile(thumbPath, opts)?.asImageBitmap()
                                    }
                                }
                                val decodedThumb = bmp
                                if (decodedThumb != null) {
                                    Image(bitmap = decodedThumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Text("#$slot", color = colors.text2, fontFamily = WatermelonMono, fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.pause_quick_slot_fmt, slot), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = if (exists) fmt.format(Date(file.lastModified())) else stringResource(R.string.empty_slot),
                                    color = colors.text2,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.greenDim)
                                    .clickable { onSaveSlot(slot); refreshTick++ }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(stringResource(R.string.save), color = colors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            if (exists) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.green)
                                        .clickable { onLoadSlot(slot) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(stringResource(R.string.load), color = Color(0xFF05060A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSettingsDialog(
    system: ConsoleSystem,
    isVulkanActive: Boolean,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    var overlayProf by remember(system) { mutableStateOf(WindosPrefs.getOverlayProfile(system)) }
    val activeFilter = overlayProf.shaderOverlay
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }
    val fsrMode = WindosPrefs.fsrModeState.intValue
    val fsrQuality = WindosPrefs.fsrQualityState.intValue
    val rcasSharp = WindosPrefs.rcasSharpnessState.value
    val depthMode = WindosPrefs.depth3dModeState.intValue
    val depthStrength = WindosPrefs.depth3dStrengthState.value

    val interlock = computeVideoInterlockState(
        activeSlangpPath = overlayProf.retroArchShaderPath,
        effectiveFilter = activeFilter,
        fsrMode = fsrMode,
        isVulkan = isVulkanActive,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = fsrQuality,
        fsrSharpness = rcasSharp,
    )
    val clearSlangp: () -> Unit = {
        val next = overlayProf.copy(retroArchShaderPath = "")
        overlayProf = next
        WindosPrefs.saveOverlayProfile(system, next)
        runCatching { NativeCore.nativeSetRetroArchShader("") }
        onConfigApplied()
    }
    val filterModes = listOf(
        NativeCore.FILTER_CRT_SCANLINES to R.string.filter_crt_scanlines,
        NativeCore.FILTER_SHARP_BILINEAR to R.string.filter_sharp_bilinear,
        NativeCore.FILTER_LCD_GRID to R.string.filter_lcd_grid,
        NativeCore.FILTER_RGB_SUBPIXEL to R.string.filter_rgb_subpixel,
        NativeCore.FILTER_XBRZ_LITE to R.string.filter_xbrz_lite,
        NativeCore.FILTER_NEAREST to R.string.filter_nearest,
        NativeCore.FILTER_BILINEAR to R.string.filter_bilinear,
    )
    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_ultra,
        1 to R.string.vid_fsr_q_quality,
        2 to R.string.vid_fsr_q_balanced,
        3 to R.string.vid_fsr_q_performance,
    )
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showDepth3dStrengthChoice by remember { mutableStateOf(false) }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.set_video_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }

                VideoInterlockBanner(
                    state = interlock,
                    compact = true,
                    onClearSlangp = clearSlangp,
                    onSwitchToBalanced = {
                        applyBalancedCompilerProfile(context)
                        onConfigApplied()
                    },
                )

                Text(stringResource(R.string.vid_builtin_filter), color = colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                if (interlock.builtinFiltersLocked) {
                    InterlockInlineHint(
                        message = stringResource(R.string.video_interlock_locked_by_slangp),
                        actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                        isWarning = true,
                        onAction = clearSlangp,
                    )
                }
                filterModes.forEach { (id, titleRes) ->
                    val sel = activeFilter == id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (!interlock.builtinFiltersLocked) 1f else 0.48f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable(enabled = !interlock.builtinFiltersLocked) {
                                val next = overlayProf.copy(shaderOverlay = id, retroArchShaderPath = "")
                                overlayProf = next
                                WindosPrefs.saveOverlayProfile(system, next)
                                runCatching { NativeCore.nativeSetRetroArchShader("") }
                                onConfigApplied()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(titleRes),
                            color = if (sel) colors.green else colors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // AMD FSR 1 / FSR 3 selector
                Text(stringResource(R.string.vid_fsr_section), color = colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        0 to stringResource(R.string.off_label),
                        1 to stringResource(R.string.filter_fsr1),
                        2 to stringResource(R.string.filter_fsr3),
                    ).forEach { (modeVal, label) ->
                        val sel = fsrMode == modeVal
                        val locked = modeVal == 2 && interlock.isMaxCompiler
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (locked) 0.45f else 1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable(enabled = !locked) {
                                    WindosPrefs.fsrModeState.intValue = modeVal
                                    prefs.edit().putInt("fsr_mode", modeVal).apply()
                                    onConfigApplied()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                val activeFsrPill = stringResource(
                    fsrQualities.getOrElse(fsrQuality.coerceIn(0, 3)) { fsrQualities[1] }.second,
                )
                StormPreferenceCardRow(
                    title = stringResource(R.string.vid_fsr_quality),
                    valuePill = activeFsrPill,
                    leadingIcon = Icons.Filled.Tune,
                    enabled = !interlock.fsrParamsLocked,
                    onClick = { showFsrQualityChoice = true },
                )

                var rcasSlider by remember(rcasSharp) { mutableFloatStateOf(rcasSharp) }
                Column(modifier = Modifier.fillMaxWidth().alpha(if (interlock.fsrParamsLocked) 0.48f else 1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.vid_fsr_sharpness), color = colors.text, fontSize = 12.sp)
                        Text("${(rcasSlider * 100f).roundToInt().coerceIn(0, 100)}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                    }
                    Slider(
                        value = rcasSlider,
                        onValueChange = { rcasSlider = it },
                        onValueChangeFinished = {
                            val clamped = rcasSlider.coerceIn(0f, 1f)
                            WindosPrefs.rcasSharpnessState.value = clamped
                            prefs.edit().putFloat("rcas_sharpness", clamped).apply()
                            onConfigApplied()
                        },
                        enabled = !interlock.fsrParamsLocked,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                    )
                }

                val depthModeResList = listOf(
                    R.string.vid_depth3d_mode_off,
                    R.string.vid_depth3d_mode_gyro,
                    R.string.vid_depth3d_mode_anaglyph,
                    R.string.vid_depth3d_mode_sbs,
                )
                Text(stringResource(R.string.vid_depth3d_section), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp)
                StormPreferenceCardRow(
                    title = stringResource(R.string.vid_depth3d_mode_title),
                    summary = stringResource(depthModeResList[depthMode.coerceIn(0, 3)]),
                    leadingIcon = Icons.Filled.Tune,
                    onClick = { showDepth3dModeChoice = true },
                )
                if (depthMode != 0) {
                    StormPreferenceCardRow(
                        title = stringResource(R.string.vid_depth3d_strength_title),
                        valuePill = "${(depthStrength * 100f).roundToInt()}%",
                        leadingIcon = Icons.Filled.Tune,
                        onClick = { showDepth3dStrengthChoice = true },
                    )
                }
            }
        }
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.GridView,
            options = fsrQualities.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) },
            selectedIndex = fsrQuality.coerceIn(0, 3),
            onSelect = { idx ->
                WindosPrefs.fsrQualityState.intValue = idx
                prefs.edit().putInt("fsr_quality", idx).apply()
                onConfigApplied()
            },
            onDismiss = { showFsrQualityChoice = false },
        )
    }

    if (showDepth3dModeChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            icon = Icons.Filled.GridView,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_off)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_gyro)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_anaglyph)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_sbs)),
            ),
            selectedIndex = depthMode.coerceIn(0, 3),
            onSelect = { idx ->
                WindosPrefs.depth3dModeState.intValue = idx
                prefs.edit().putInt("depth_3d_mode", idx).apply()
                onConfigApplied()
            },
            onDismiss = { showDepth3dModeChoice = false },
        )
    }

    if (showDepth3dStrengthChoice) {
        val strengths = listOf(0.25f, 0.50f, 0.75f, 1.0f)
        val selIdx = strengths.indexOfFirst { kotlin.math.abs(it - depthStrength) < 0.08f }.let { if (it >= 0) it else 1 }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_strength_title),
            icon = Icons.Filled.GridView,
            options = strengths.map { pct -> StormChoiceOption(title = "${(pct * 100f).roundToInt()}%") },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = strengths.getOrElse(idx) { 0.5f }
                WindosPrefs.depth3dStrengthState.value = chosen
                prefs.edit().putFloat("depth_3d_strength", chosen).apply()
                onConfigApplied()
            },
            onDismiss = { showDepth3dStrengthChoice = false },
        )
    }
}

@Composable
private fun AudioSettingsDialog(
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    var muted by remember { mutableStateOf(prefs.getBoolean("audio_muted", false)) }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.set_audio_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.aud_mute), color = colors.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    WatermelonSwitch(
                        checked = muted,
                        onCheckedChange = { m ->
                            muted = m
                            prefs.edit().putBoolean("audio_muted", m).apply()
                            NativeCore.nativeAudioPause(m)
                            onConfigApplied()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CompilerSettingsDialog(
    compilerStats: CompilerStats,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    val enabled = WindosPrefs.stormCompilerEnabledState.value
    val mode = WindosPrefs.stormCompilerModeState.intValue
    val showTelemetry = WindosPrefs.showCompilerTelemetryState.value
    val showFps = WindosPrefs.showFpsCounterState.value

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("STORM-Compiler", color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.Close, contentDescription = null, tint = colors.text, modifier = Modifier.size(20.dp).clickable(onClick = onDismiss))
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable STORM-Compiler JIT", color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    WatermelonSwitch(
                        checked = enabled,
                        onCheckedChange = { c ->
                            WindosPrefs.setStormCompilerEnabled(c)
                            onConfigApplied()
                        },
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        NativeCore.COMPILER_OFF to "Off",
                        NativeCore.COMPILER_BALANCED to "Balanced",
                        NativeCore.COMPILER_TURBO to "Turbo",
                        NativeCore.COMPILER_MAX to "Max",
                    ).forEach { (m, lbl) ->
                        val sel = (if (!enabled) NativeCore.COMPILER_OFF else mode) == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable {
                                    WindosPrefs.setStormCompilerMode(m)
                                    onConfigApplied()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(lbl, color = if (sel) Color(0xFF05060A) else colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Compiler Telemetry HUD", color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    WatermelonSwitch(
                        checked = showTelemetry,
                        onCheckedChange = { c ->
                            WindosPrefs.showCompilerTelemetryState.value = c
                            prefs.edit().putBoolean("show_compiler_telemetry", c).apply()
                        },
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("FPS Counter", color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    WatermelonSwitch(
                        checked = showFps,
                        onCheckedChange = { c ->
                            WindosPrefs.showFpsCounterState.value = c
                            prefs.edit().putBoolean("show_fps_counter", c).apply()
                        },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Backend: ${compilerStats.backend.ifBlank { "Active" }}", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                    Text("Speed: ${String.format("%.1f", compilerStats.speedMhz)} MHz", color = colors.text, fontFamily = WatermelonMono, fontSize = 11.sp)
                    Text("x86 Blocks: ${compilerStats.x86Blocks} | Hits: ${compilerStats.x86Hits}", color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.5.sp)
                    Text("MSX Blocks: ${compilerStats.msxBlocks} | Cache: ${compilerStats.x86CacheUsedKb}/${compilerStats.x86CacheCapKb} KB", color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.5.sp)
                }
            }
        }
    }
}
