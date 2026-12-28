package com.stormwindos.emulator.ui.emulator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.BatteryManager
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.stormwindos.emulator.data.BoxArtRepository
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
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
import androidx.compose.ui.graphics.lerp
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
import com.stormwindos.emulator.data.RaPrefs
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.common.SettingsDialogScaffold
import com.stormwindos.emulator.ui.common.StormBackButtonBottomPadding
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormHintTrigger
import com.stormwindos.emulator.ui.common.StormModalBackBarReservedHeight
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPreferenceCardRow
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.UnifiedBackButton
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.bouncingClickable
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormwindos.emulator.ui.emulator.overlay.formatSpeedPresetLabel
import com.stormwindos.emulator.ui.emulator.shader.StormShaderBeforeAfterPreview
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryDialog
import com.stormwindos.emulator.ui.settings.InterlockInlineHint
import com.stormwindos.emulator.ui.settings.VideoInterlockBanner
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.stormwindos.emulator.ui.settings.applyBalancedCompilerProfile
import com.stormwindos.emulator.ui.settings.computeVideoInterlockState
import com.stormwindos.emulator.ui.settings.readDisplayRefreshHz
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.rememberStormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.stormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.stormgames.windos.CompilerStats
import ru.stormgames.windos.NativeCore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class PauseSubDialog {
    NONE,
    SLOTS,
    VIDEO,
    AUDIO,
    COMPILER,
    VFX1_VR,
    CUSTOMIZER,
    SPEED_FF,
    SPEED_REWIND,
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
    val highlighted: Boolean = false,
    val extendedOnly: Boolean = false,
    val destructive: Boolean = false,
    val onClick: () -> Unit,
)

@Serializable
private data class InGameCheatEntry(
    val id: String,
    val name: String,
    val code: String,
    val enabled: Boolean = true,
)

private val inGameCheatJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private fun formatPlayTimeLabel(seconds: Long, hoursUnit: String, minutesUnit: String): String {
    if (seconds < 60L) return ""
    val mins = seconds / 60L
    val hrs = mins / 60L
    val rem = mins % 60L
    return if (hrs > 0L) "${hrs}${hoursUnit} ${rem}${minutesUnit}" else "${mins}${minutesUnit}"
}

@Composable
private fun compilerModeBadgeLabel(mode: Int): String = when (mode) {
    NativeCore.COMPILER_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility)
    NativeCore.COMPILER_BALANCED -> stringResource(R.string.compiler_profile_balanced)
    NativeCore.COMPILER_PERFORMANCE -> stringResource(R.string.compiler_profile_performance)
    NativeCore.COMPILER_ULTRA -> stringResource(R.string.compiler_profile_ultra)
    else -> stringResource(R.string.compiler_profile_auto)
}

@Composable
private fun vrModeShortBadge(mode: Int): String = when (mode) {
    1 -> "SBS"
    2 -> "3D"
    else -> stringResource(R.string.off_label)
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
    diskCount: Int = 0,
    vfx1VrMode: Int = WindosPrefs.vfx1VrModeState.intValue,
    raSummaryBadge: String? = null,
    customProfileBadge: String? = null,
    onResume: () -> Unit,
    onQuickSave: (Int) -> Unit,
    onQuickLoad: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onToggleKeyboard: () -> Unit,
    onToggleMouse: () -> Unit,
    onOpenControlProfiles: () -> Unit = {},
    onOpenBezelPicker: () -> Unit = {},
    onOpenShaderEditor: () -> Unit = {},
    onOpenSkinPicker: () -> Unit,
    onOpenOverlayPicker: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenCheats: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onOpenRamFinder: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onSendSpecialKey: (Int) -> Unit = {},
    onSwapDisk: () -> Unit = {},
    onChangeVrMode: (Int) -> Unit = {},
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
    val compilerBadge = compilerModeBadgeLabel(compilerMode)
    val vrBadge = vrModeShortBadge(vfx1VrMode)
    val activeBadgeText = stringResource(R.string.vk_mgr_active_badge)
    val showPc86Primary = system.isPc86Default || system.isWindows
    val showDiskSwapPrimary = diskCount > 1 || system.isPc86Default || system == ConsoleSystem.TANDY_VIS
    val showVfx1Primary = false
    val curProf = WindosPrefs.getOverlayProfile(system)

    // Exact STORM DS flat tile order (12 crisp tiles in standard mode, expandable via switch)
    val allTiles = listOf(
        PauseTileItem(
            key = "save_state",
            label = stringResource(R.string.pause_save_state),
            icon = Icons.Filled.Download,
            badge = "#$activeQuickSlot",
        ) {
            onQuickSave(activeQuickSlot)
            onResume()
        },
        PauseTileItem(
            key = "load_state",
            label = stringResource(R.string.pause_load_state),
            icon = Icons.Filled.Upload,
            badge = "#$activeQuickSlot",
        ) {
            onQuickLoad(activeQuickSlot)
            onResume()
        },
        PauseTileItem(
            key = "slots",
            label = stringResource(R.string.pause_slots),
            icon = Icons.Filled.Layers,
            badge = "#$activeQuickSlot",
        ) {
            subDialog = PauseSubDialog.SLOTS
        },
        PauseTileItem(
            key = "keyboard",
            label = "QWERTY",
            icon = Icons.Filled.Keyboard,
            badge = if (showVirtualKeyboard) activeBadgeText else null,
            highlighted = showVirtualKeyboard,
        ) {
            onToggleKeyboard()
            onResume()
        },
        PauseTileItem(
            key = "control_profiles",
            label = stringResource(R.string.pause_control_profiles),
            icon = Icons.Filled.DashboardCustomize,
            badge = customProfileBadge,
            highlighted = !customProfileBadge.isNullOrBlank(),
        ) {
            onOpenControlProfiles()
        },
        PauseTileItem(
            key = "mouse",
            label = stringResource(R.string.ctrl_direct_touch_mouse),
            icon = Icons.Filled.Mouse,
            badge = if (touchMouseEnabled) activeBadgeText else null,
            highlighted = touchMouseEnabled,
        ) {
            onToggleMouse()
            onResume()
        },
        PauseTileItem(
            key = "ingame_cheats",
            label = stringResource(R.string.pause_ingame_cheats),
            icon = Icons.Filled.Bolt,
        ) {
            onOpenCheats()
        },
        PauseTileItem(
            key = "ra_achievements",
            label = stringResource(R.string.pause_ra_achievements),
            icon = Icons.Filled.EmojiEvents,
            badge = raSummaryBadge,
        ) {
            onOpenAchievements()
        },
        PauseTileItem(
            key = "shaders",
            label = stringResource(R.string.pause_shaders),
            icon = Icons.Filled.AutoFixHigh,
            badge = curProf.retroArchShaderPath.takeIf { it.isNotBlank() }?.let { File(it).nameWithoutExtension.take(8) },
            highlighted = curProf.retroArchShaderPath.isNotBlank(),
        ) {
            onOpenShaderEditor()
        },
        PauseTileItem(
            key = "skins",
            label = stringResource(R.string.skin_bezel_unified_title),
            icon = Icons.Filled.Devices,
            badge = if (WindosPrefs.enable3dChassisState.value || curProf.bezelId.isNotBlank()) activeBadgeText else null,
            highlighted = WindosPrefs.enable3dChassisState.value || curProf.bezelId.isNotBlank(),
        ) {
            onOpenSkinPicker()
        },
        PauseTileItem(
            key = "settings",
            label = stringResource(R.string.settings),
            icon = Icons.Filled.Settings,
        ) {
            onOpenSettings()
        },
        PauseTileItem(
            key = "reset",
            label = stringResource(R.string.pause_reset),
            icon = Icons.Filled.RestartAlt,
            destructive = true,
        ) {
            confirmAction = ConfirmAction.RESET
        },
        PauseTileItem(
            key = "exit",
            label = stringResource(R.string.pause_exit),
            icon = Icons.AutoMirrored.Filled.Logout,
            destructive = true,
        ) {
            confirmAction = ConfirmAction.EXIT
        },

        // Extended Pause Menu tools
        PauseTileItem(
            key = "overlay",
            label = stringResource(R.string.pause_overlay),
            icon = Icons.Filled.Gamepad,
            extendedOnly = true,
        ) {
            onOpenOverlayPicker()
        },
        PauseTileItem(
            key = "screen",
            label = stringResource(R.string.pause_screen),
            icon = Icons.Filled.AspectRatio,
            extendedOnly = true,
        ) {
            onOpenLayoutEditor()
        },
        PauseTileItem(
            key = "screenshot",
            label = stringResource(R.string.pause_screenshot),
            icon = Icons.Filled.CameraAlt,
            extendedOnly = true,
        ) {
            onTakeScreenshot()
            onResume()
        },
        PauseTileItem(
            key = "compiler",
            label = stringResource(R.string.compiler_dialog_title),
            icon = Icons.Filled.Memory,
            badge = compilerBadge,
            extendedOnly = true,
        ) {
            subDialog = PauseSubDialog.COMPILER
        },
        PauseTileItem(
            key = "ctrl_alt_del",
            label = stringResource(R.string.pause_ctrl_alt_del),
            icon = Icons.Filled.PowerSettingsNew,
            extendedOnly = !showPc86Primary,
        ) {
            onSendSpecialKey(1)
            onResume()
        },
        PauseTileItem(
            key = "swap_disk",
            label = stringResource(R.string.pause_swap_disk),
            icon = Icons.Filled.Album,
            badge = if (diskCount > 1) "${diskCount}x" else null,
            extendedOnly = !showDiskSwapPrimary,
        ) {
            onSwapDisk()
            onResume()
        },
        PauseTileItem(
            key = "vfx1_vr",
            label = stringResource(R.string.pause_vfx1_vr),
            icon = Icons.Filled.Sensors,
            badge = vrBadge,
            highlighted = vfx1VrMode > 0 && showVfx1Primary,
            extendedOnly = !showVfx1Primary,
        ) {
            subDialog = PauseSubDialog.VFX1_VR
        },
        PauseTileItem(
            key = "video",
            label = stringResource(R.string.pause_video),
            icon = Icons.Filled.Palette,
            extendedOnly = true,
        ) {
            subDialog = PauseSubDialog.VIDEO
        },
        PauseTileItem(
            key = "audio",
            label = stringResource(R.string.pause_audio),
            icon = Icons.Filled.GraphicEq,
            extendedOnly = true,
        ) {
            subDialog = PauseSubDialog.AUDIO
        },
        PauseTileItem(
            key = "multiplayer",
            label = stringResource(R.string.pause_multiplayer),
            icon = Icons.Filled.Cable,
            extendedOnly = true,
        ) {
            onOpenMultiplayer()
        },
        PauseTileItem(
            key = "ram_finder",
            label = stringResource(R.string.pause_ram_finder),
            icon = Icons.Filled.Search,
            extendedOnly = true,
        ) {
            onOpenRamFinder()
        },
    )

    val isLandscapePauseSplit = isLandscape
    val leftPaneWeight = 0.42f
    val excludeSpeedTiles = isLandscapePauseSplit
    val ffMultNow = WindosPrefs.fastForwardMultiplierState.value
    val rwSpeedNow = WindosPrefs.rewindSpeedState.value
    val ffSpeedLabel = formatSpeedPresetLabel(ffMultNow, stringResource(R.string.ff_speed_unlimited))
    val rwSpeedLabel = formatRewindSpeedLabel(rwSpeedNow)

    val displayedTiles = remember(allTiles, isExtended, hiddenKeys, excludeSpeedTiles) {
        allTiles.filter { tile ->
            (!excludeSpeedTiles || (tile.key != "fast_forward" && tile.key != "rewind")) &&
                (isExtended || !tile.extendedOnly) &&
                !hiddenKeys.contains(tile.key)
        }
    }

    val gridColumns = if (isLandscape) {
        when {
            displayedTiles.size <= 9 -> 3
            displayedTiles.size <= 14 -> 4
            else -> 4
        }
    } else {
        3
    }
    val panelMaxWidth = if (isLandscape) 960.dp else 460.dp
    val horizontalEdge = 12.dp
    val compactHeight = isLandscape || displayedTiles.size > 12
    val firstTileFocusRequester = remember { FocusRequester() }
    val resolvedCoverPath = remember(rom.path, rom.coverPath) {
        BoxArtRepository.getCachedBoxArtPath(context, rom, allowLibretro = true, allowRa = true)
            ?: rom.coverPath?.takeIf { File(it).isFile }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.84f else 0.68f))
            .focusProperties { canFocus = false }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onResume() },
        contentAlignment = if (isLandscapePauseSplit) Alignment.TopCenter else Alignment.BottomCenter,
    ) {
        if (isLandscapePauseSplit) {
            val pauseFocusCycle = rememberStormBlockFocusCycle(2)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .stormTopSystemBarPadding()
                    .stormHorizontalSafePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = horizontalEdge, vertical = 6.dp)
                    .focusProperties { canFocus = false }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .stormBlockFocusCycle(pauseFocusCycle),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(leftPaneWeight)
                            .fillMaxHeight()
                            .focusRequester(pauseFocusCycle.blocks[0])
                            .onFocusChanged { if (it.hasFocus) pauseFocusCycle.syncActiveBlock(0) }
                            .focusGroup()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!resolvedCoverPath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(File(resolvedCoverPath)).build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.VideogameAsset,
                                            contentDescription = null,
                                            tint = colors.green,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = rom.title.ifBlank { rom.fileName },
                                        color = colors.text,
                                        fontFamily = Manrope,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 1.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(colors.red.copy(alpha = 0.15f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.pause_paused_label),
                                                color = colors.red,
                                                fontFamily = Manrope,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                            )
                                        }
                                        Text(
                                            text = buildString {
                                                append(" ")
                                                append(system.fullName)
                                                append(" - ")
                                                append(currentTimeStr)
                                                if (batteryLevel != null) append(" - $batteryLevel%")
                                                append(" - ")
                                                append(formattedSession)
                                            },
                                            color = colors.text2,
                                            fontFamily = Manrope,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.5.dp, colors.green.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                        .bouncingClickable(onClick = onResume)
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = stringResource(R.string.pause_resume),
                                            tint = colors.green,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.pause_resume),
                                            color = colors.green,
                                            fontFamily = Manrope,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        // Quick Speed Pickers (Fast-Forward & Rewind Speed)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                    .clickable { subDialog = PauseSubDialog.SPEED_FF }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(stringResource(R.string.pause_fast_forward), color = colors.text, fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(ffSpeedLabel, color = colors.green, fontFamily = WatermelonMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                    .clickable { subDialog = PauseSubDialog.SPEED_REWIND }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = Color(0xFFA855F7), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(stringResource(R.string.pause_rewind), color = colors.text, fontFamily = Manrope, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(rwSpeedLabel, color = Color(0xFFA855F7), fontFamily = WatermelonMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Slot + Extended + Customize
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                                    .clickable { subDialog = PauseSubDialog.SLOTS }
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                                Text(stringResource(R.string.pause_quick_slot_fmt, activeQuickSlot), color = colors.green, fontFamily = Manrope, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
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
                                    Text(stringResource(R.string.pause_extended_menu), color = colors.text, fontFamily = Manrope, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Switch(
                                    checked = isExtended,
                                    onCheckedChange = { v ->
                                        isExtended = v
                                        prefs.edit().putBoolean("extended_pause_menu", v).apply()
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = colors.green, checkedTrackColor = colors.greenDim, uncheckedThumbColor = colors.surface3, uncheckedTrackColor = colors.line),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                                    .bouncingClickable { subDialog = PauseSubDialog.CUSTOMIZER }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Filled.Tune, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                                    Text(stringResource(R.string.pause_customize), color = colors.text, fontFamily = Manrope, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f - leftPaneWeight)
                            .fillMaxHeight()
                            .focusRequester(pauseFocusCycle.blocks[1])
                            .onFocusChanged { if (it.hasFocus) pauseFocusCycle.syncActiveBlock(1) }
                            .focusGroup(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.pause_landscape_actions_header),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.gamepad_block_switch_hint),
                                color = colors.text2,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridColumns),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 2.dp),
                        ) {
                            items(displayedTiles, key = { it.key }) { tile ->
                                PauseTileCard(
                                    tile = tile,
                                    isLandscape = isLandscape,
                                    compactHeight = compactHeight,
                                    focusRequester = if (tile.key == displayedTiles.firstOrNull()?.key) firstTileFocusRequester else null,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                UnifiedBackButton(
                    onClick = onResume,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        } else {
        Column(
            modifier = Modifier
                .widthIn(max = panelMaxWidth)
                .fillMaxWidth()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .navigationBarsPadding()
                .padding(top = 8.dp, bottom = 6.dp)
                .focusProperties { canFocus = false }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Top Information Bar (Exact STORM DS Visual Structure)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isLandscape) 34.dp else 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!resolvedCoverPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(File(resolvedCoverPath)).build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.VideogameAsset,
                                    contentDescription = null,
                                    tint = colors.green,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(Modifier.width(9.dp))

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = rom.title.ifBlank { rom.fileName },
                                color = colors.text,
                                fontFamily = Manrope,
                                fontSize = if (isLandscape) 13.5.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 1.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.red.copy(alpha = 0.15f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.pause_paused_label),
                                        color = colors.red,
                                        fontFamily = Manrope,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                    )
                                }
                                Text(
                                    text = system.fullName,
                                    color = colors.text2,
                                    fontFamily = Manrope,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                                val pt = formatPlayTimeLabel(rom.playTimeSeconds, hoursUnit, minutesUnit)
                                if (pt.isNotEmpty()) {
                                    Text(
                                        text = pt,
                                        color = colors.text2,
                                        fontFamily = Manrope,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                                if (isLandscape) {
                                    Text(
                                        text = buildString {
                                            append(" - ")
                                            append(currentTimeStr)
                                            if (batteryLevel != null) append(" - $batteryLevel%")
                                            append(" - ")
                                            append(formattedSession)
                                        },
                                        color = colors.text2,
                                        fontFamily = Manrope,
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
                                .border(1.5.dp, colors.green.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .bouncingClickable(onClick = onResume)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.pause_resume),
                                    tint = colors.green,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.pause_resume),
                                    color = colors.green,
                                    fontFamily = Manrope,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (!isLandscape) {
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = colors.text2,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = currentTimeStr,
                                    color = colors.text,
                                    fontFamily = Manrope,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            if (batteryLevel != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.BatteryStd,
                                        contentDescription = null,
                                        tint = if (batteryLevel!! <= 20) colors.red else colors.green,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$batteryLevel%",
                                        color = colors.text,
                                        fontFamily = Manrope,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.HourglassTop,
                                    contentDescription = null,
                                    tint = colors.text2,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = formattedSession,
                                    color = colors.text2,
                                    fontFamily = Manrope,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Single-Row Quick Save Slot Bar (Portrait) - Exact STORM DS Match
            if (!isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalEdge, vertical = 3.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable { subDialog = PauseSubDialog.SLOTS }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pause_quick_slot_title),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pause_quick_slot_fmt, activeQuickSlot),
                        color = colors.green,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            // 3. Flat Compact Tile Grid (fills available vertical height in landscape!)
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = isLandscape)
                    .padding(horizontal = horizontalEdge, vertical = 4.dp),
            ) {
                items(displayedTiles, key = { it.key }) { tile ->
                    PauseTileCard(
                        tile = tile,
                        isLandscape = isLandscape,
                        compactHeight = compactHeight,
                        focusRequester = if (tile.key == displayedTiles.firstOrNull()?.key) firstTileFocusRequester else null,
                    )
                }
            }

            // 4. Bottom Controls Row (Quick Slot in Landscape + Extended Switch + Customize)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalEdge, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .clickable { subDialog = PauseSubDialog.SLOTS }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = null, tint = colors.green, modifier = Modifier.size(15.dp))
                        Text(
                            text = stringResource(R.string.pause_quick_slot_fmt, activeQuickSlot),
                            color = colors.green,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DashboardCustomize,
                            contentDescription = null,
                            tint = if (isExtended) colors.green else colors.text2,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_extended_menu),
                            color = colors.text,
                            fontFamily = Manrope,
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
                            uncheckedThumbColor = colors.surface3,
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
                        Text(
                            text = stringResource(R.string.pause_customize),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            UnifiedBackButton(
                onClick = onResume,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        }
    }

    if (confirmAction != ConfirmAction.NONE) {
        val isReset = confirmAction == ConfirmAction.RESET
        PauseConfirmModalDsStyle(
            isReset = isReset,
            onCancel = { confirmAction = ConfirmAction.NONE },
            onConfirm = {
                val act = confirmAction
                confirmAction = ConfirmAction.NONE
                if (act == ConfirmAction.RESET) onReset() else onExit()
            },
        )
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
        PauseSubDialog.VFX1_VR -> Vfx1VrSettingsDialog(
            currentVrMode = vfx1VrMode,
            onChangeVrMode = { mode ->
                onChangeVrMode(mode)
            },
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
        PauseSubDialog.SPEED_FF -> {
            val unlimitedLabel = stringResource(R.string.ff_speed_unlimited)
            StormSettingsChoiceDialog(
                title = stringResource(R.string.pause_fast_forward),
                icon = Icons.Filled.FastForward,
                options = STORM_FF_SPEED_PRESETS.map { StormChoiceOption(title = formatSpeedPresetLabel(it, unlimitedLabel)) },
                selectedIndex = com.stormwindos.emulator.ui.emulator.overlay.findClosestSpeedPresetIndex(ffMultNow, STORM_FF_SPEED_PRESETS),
                onSelect = { idx ->
                    val chosen = STORM_FF_SPEED_PRESETS.getOrElse(idx) { 2.0f }
                    WindosPrefs.setFastForwardMultiplier(chosen)
                    onConfigApplied()
                },
                onDismiss = { subDialog = PauseSubDialog.NONE },
            )
        }
        PauseSubDialog.SPEED_REWIND -> StormSettingsChoiceDialog(
            title = stringResource(R.string.pause_rewind),
            icon = Icons.Filled.History,
            options = RewindSpeedStepper.PRESETS.map { StormChoiceOption(title = formatRewindSpeedLabel(it)) },
            selectedIndex = RewindSpeedStepper.PRESETS.indexOfFirst { kotlin.math.abs(it - rwSpeedNow) < 0.15f }.coerceAtLeast(1),
            onSelect = { idx ->
                val chosen = RewindSpeedStepper.PRESETS.getOrElse(idx) { 1.0f }
                WindosPrefs.setRewindSpeed(chosen)
                onConfigApplied()
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )
    }
}

@Composable
private fun PauseTileCard(
    tile: PauseTileItem,
    isLandscape: Boolean,
    compactHeight: Boolean,
    focusRequester: FocusRequester? = null,
) {
    val colors = watermelon
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    val bg = when {
        isFocused -> colors.surface3
        tile.destructive -> lerp(colors.surface2, colors.red, if (colors.isDark) 0.16f else 0.12f)
        tile.highlighted -> lerp(colors.surface2, colors.green, if (colors.isDark) 0.14f else 0.10f)
        else -> colors.surface2
    }
    val borderCol = when {
        isFocused -> colors.green
        tile.destructive -> colors.red.copy(alpha = if (colors.isDark) 0.45f else 0.55f)
        tile.highlighted -> colors.green.copy(alpha = 0.70f)
        else -> colors.line
    }
    val textColor = if (tile.destructive) colors.red else colors.text
    val tileHeight = if (compactHeight) 62.dp else 68.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(tileHeight)
            .clip(shape)
            .background(bg)
            .border(if (isFocused) 1.5.dp else 1.dp, borderCol, shape)
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .bouncingClickable(interactionSource = interactionSource, onClick = tile.onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            StormPauseTileIcon(tileKey = tile.key, fallback = tile.icon, destructive = tile.destructive, locked = false, badgeSize = if (compactHeight) 28.dp else 32.dp, iconSize = if (compactHeight) 16.dp else 18.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = tile.label,
                color = textColor,
                fontFamily = Manrope,
                fontSize = 11.sp,
                lineHeight = 12.5.sp,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!tile.badge.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tile.badge,
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PauseConfirmModalDsStyle(
    isReset: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = watermelon
    val title = stringResource(if (isReset) R.string.pause_reset else R.string.pause_exit)
    val message = stringResource(if (isReset) R.string.pause_confirm_reset else R.string.pause_confirm_exit)

    BackHandler { onCancel() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .focusProperties { canFocus = false }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onCancel() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Escape || event.key == Key.Back || event.key == Key.ButtonB)
                ) {
                    onCancel()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(28.dp)
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(20.dp))
                .focusProperties { canFocus = false }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
        ) {
            Icon(
                imageVector = if (isReset) Icons.Filled.RestartAlt else Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = colors.red,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = title,
                color = colors.text,
                fontFamily = Manrope,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = message,
                color = colors.text3,
                fontFamily = Manrope,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .bouncingClickable(onClick = onCancel),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.width(9.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.red)
                        .bouncingClickable(onClick = onConfirm),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun InGameCheatsDialog(
    rom: RomEntry,
    onOpenRamFinder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    val storageKey = remember(rom.id) { "windos_cheats_${rom.id}" }
    val hardcoreBlocked = RaPrefs.isRaEnabled() && RaPrefs.isRaHardcore()

    var cheats by remember(storageKey) {
        val raw = prefs.getString(storageKey, null)
        val decoded = if (!raw.isNullOrBlank()) {
            runCatching { inGameCheatJson.decodeFromString<List<InGameCheatEntry>>(raw) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        mutableStateOf(decoded)
    }
    var editingCheat by remember { mutableStateOf<InGameCheatEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist(next: List<InGameCheatEntry>) {
        cheats = next
        prefs.edit().putString(storageKey, inGameCheatJson.encodeToString(next)).apply()
    }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 540.dp) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .border(1.dp, colors.line, RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pause_ingame_cheats),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (hardcoreBlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.red.copy(alpha = 0.16f))
                            .border(1.dp, colors.red.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.ra_hardcore_blocked_cheats),
                            color = colors.red,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.rom_cheats_count_fmt, cheats.count { it.enabled }, cheats.size),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (cheats.any { it.enabled }) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface)
                                .clickable { persist(cheats.map { it.copy(enabled = false) }) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(stringResource(R.string.rom_cheats_disable_all), color = colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (hardcoreBlocked) colors.surface3 else colors.green)
                            .clickable(enabled = !hardcoreBlocked) {
                                editingCheat = null
                                showEditor = true
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = if (hardcoreBlocked) colors.text3 else Color(0xFF05060A), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.rom_cheats_add),
                            color = if (hardcoreBlocked) colors.text3 else Color(0xFF05060A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (cheats.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                            .padding(18.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_desc),
                            color = colors.text2,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                    ) {
                        items(cheats, key = { it.id }) { cheat ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface2)
                                    .border(
                                        width = 1.dp,
                                        color = if (cheat.enabled && !hardcoreBlocked) colors.green.copy(alpha = 0.6f) else colors.line,
                                        shape = RoundedCornerShape(11.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cheat.name, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(cheat.code, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        editingCheat = cheat
                                        showEditor = true
                                    },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rom_cheats_edit), tint = colors.text2, modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { persist(cheats.filterNot { it.id == cheat.id }) },
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.vk_mgr_delete), tint = colors.red, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                WatermelonSwitch(
                                    checked = cheat.enabled && !hardcoreBlocked,
                                    onCheckedChange = { checked ->
                                        if (!hardcoreBlocked) {
                                            persist(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onOpenRamFinder()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.ram_title), color = colors.green, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showEditor) {
        var name by remember(editingCheat) { mutableStateOf(editingCheat?.name ?: "") }
        var code by remember(editingCheat) { mutableStateOf(TextFieldValue(editingCheat?.code ?: "")) }
        val codeFocus = remember { FocusRequester() }
        val fieldColors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = colors.text,
            cursorColor = colors.green,
            focusedBorderColor = colors.green,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.green,
            unfocusedLabelColor = colors.text2,
            backgroundColor = colors.surface2,
        )
        StormModalDialog(onDismissRequest = { showEditor = false }, showBottomBackButton = true, maxWidth = 420.dp) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(if (editingCheat == null) R.string.rom_cheats_add else R.string.rom_cheats_edit),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rom_cheats_name_label)) },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 8,
                        textStyle = androidx.compose.ui.text.TextStyle(color = colors.text, fontFamily = WatermelonMono, fontSize = 12.5.sp),
                        label = { Text(stringResource(R.string.rom_cheats_code_hint)) },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().focusRequester(codeFocus),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                                .clickable {
                                    val nextTxt = if (code.text.isEmpty() || code.text.endsWith("\n")) code.text else code.text + "\n"
                                    code = TextFieldValue(text = nextTxt, selection = TextRange(nextTxt.length))
                                    codeFocus.requestFocus()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.cheat_add_to_code), color = colors.green, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable {
                                    val cleanCode = code.text.trim()
                                    if (cleanCode.isBlank()) return@clickable
                                    val cleanName = name.trim().ifBlank { cleanCode.lineSequence().firstOrNull().orEmpty().take(24) }
                                    val existing = editingCheat
                                    val updated = if (existing == null) {
                                        cheats + InGameCheatEntry(UUID.randomUUID().toString(), cleanName, cleanCode, enabled = true)
                                    } else {
                                        cheats.map { if (it.id == existing.id) it.copy(name = cleanName, code = cleanCode) else it }
                                    }
                                    persist(updated)
                                    showEditor = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.save), color = Color(0xFF05060A), fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Vfx1VrSettingsDialog(
    currentVrMode: Int,
    onChangeVrMode: (Int) -> Unit,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val headTracking = WindosPrefs.vfx1HeadTrackingState.value
    val modes = listOf(
        0 to R.string.off_label,
        1 to R.string.vid_depth3d_mode_sbs,
        2 to R.string.vid_depth3d_mode_anaglyph,
    )

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 500.dp) {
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
                    Icon(Icons.Filled.Sensors, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.vid_vfx1_section),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                }

                Text(
                    text = stringResource(R.string.vid_vfx1_vr_mode_sub),
                    color = colors.text2,
                    fontSize = 12.sp,
                )

                modes.forEach { (modeVal, labelRes) ->
                    val selected = currentVrMode == modeVal
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.greenDim else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                onChangeVrMode(modeVal)
                                onConfigApplied()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (selected) colors.green else colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable {
                            WindosPrefs.setVfx1HeadTracking(!headTracking)
                            onConfigApplied()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vid_vfx1_head_tracking),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.vid_vfx1_head_tracking_sub),
                            color = colors.text2,
                            fontSize = 11.5.sp,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    WatermelonSwitch(
                        checked = headTracking,
                        onCheckedChange = { checked ->
                            WindosPrefs.setVfx1HeadTracking(checked)
                            onConfigApplied()
                        },
                    )
                }
            }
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
    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 640.dp, fillMaxHeightFraction = 1f) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxSize().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.pause_customize), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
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
        Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.vid_filter_desc_crt_scanlines),
        Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.vid_filter_desc_sharp_bilinear),
        Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.vid_filter_desc_lcd_grid),
        Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.vid_filter_desc_rgb_subpixel),
        Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.vid_filter_desc_xbrz_lite),
        Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.vid_filter_desc_nearest),
        Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.vid_filter_desc_bilinear),
    )
    val fsrQualities = listOf(
        Triple(0, R.string.vid_fsr_q_native, R.string.vid_fsr_q_native_desc),
        Triple(1, R.string.vid_fsr_q_super, R.string.vid_fsr_q_super_desc),
        Triple(2, R.string.vid_fsr_q_quality, R.string.vid_fsr_q_quality_desc),
        Triple(3, R.string.vid_fsr_q_balanced, R.string.vid_fsr_q_balanced_desc),
        Triple(4, R.string.vid_fsr_q_performance, R.string.vid_fsr_q_performance_desc),
        Triple(5, R.string.vid_fsr_q_ultra_perf, R.string.vid_fsr_q_ultra_perf_desc),
    )
    var stagedFilter by remember(system, activeFilter) { mutableIntStateOf(activeFilter) }
    var stagedSlangp by remember(system, overlayProf.retroArchShaderPath) { mutableStateOf(overlayProf.retroArchShaderPath) }
    var showShaderGallery by remember { mutableStateOf(false) }
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showDepth3dStrengthChoice by remember { mutableStateOf(false) }

    SettingsDialogScaffold(
        title = stringResource(R.string.set_video_title),
        subtitle = system.fullName,
        icon = Icons.Filled.Tune,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VideoInterlockBanner(
                state = interlock,
                compact = true,
                onClearSlangp = {
                    stagedSlangp = ""
                    clearSlangp()
                },
                onSwitchToBalanced = {
                    applyBalancedCompilerProfile(context)
                    onConfigApplied()
                },
            )

            val stagedFilterName = if (stagedSlangp.isNotBlank()) {
                File(stagedSlangp).nameWithoutExtension
            } else {
                stringResource(filterModes.firstOrNull { it.first == stagedFilter }?.second ?: R.string.filter_nearest)
            }
            StormShaderBeforeAfterPreview(
                selectedKey = "pause_${system.name}_${stagedFilter}_${stagedSlangp}",
                selectedName = stagedFilterName,
                builtInFilterMode = if (stagedSlangp.isBlank()) stagedFilter else null,
                presetPath = stagedSlangp.ifBlank { null },
            )

            StormPreferenceCardRow(
                title = stringResource(R.string.shader_gallery_title),
                summary = stringResource(R.string.shader_gallery_subtitle),
                valuePill = stagedFilterName,
                leadingIcon = Icons.Filled.AutoAwesome,
                onClick = { showShaderGallery = true },
            )

            Text(stringResource(R.string.vid_builtin_filter), color = colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp)
            if (interlock.builtinFiltersLocked) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_locked_by_slangp),
                    actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                    isWarning = true,
                    onAction = {
                        stagedSlangp = ""
                        clearSlangp()
                    },
                )
            }
            filterModes.forEach { (id, titleRes, descRes) ->
                val sel = stagedFilter == id && stagedSlangp.isBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (!interlock.builtinFiltersLocked) 1f else 0.48f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) colors.greenDim else colors.surface2)
                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable(enabled = !interlock.builtinFiltersLocked) {
                            stagedFilter = id
                            stagedSlangp = ""
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(titleRes),
                            color = if (sel) colors.green else colors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(descRes),
                            color = colors.text2,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            if (stagedFilter != activeFilter || stagedSlangp != overlayProf.retroArchShaderPath) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                stagedFilter = activeFilter
                                stagedSlangp = overlayProf.retroArchShaderPath
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.green)
                            .clickable {
                                val next = overlayProf.copy(shaderOverlay = stagedFilter, retroArchShaderPath = stagedSlangp)
                                overlayProf = next
                                WindosPrefs.saveOverlayProfile(system, next)
                                runCatching { NativeCore.nativeSetRetroArchShader(stagedSlangp) }
                                onConfigApplied()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.shader_gallery_apply), color = Color(0xFF05060A), fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text(stringResource(R.string.vid_scale), color = colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp)
            val resScaleNow = WindosPrefs.resolutionScaleState.intValue
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(1, 2, 3, 4).forEach { sc ->
                    val sel = resScaleNow == sc
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable {
                                WindosPrefs.setResolutionScale(sc)
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text("${sc}x", color = if (sel) Color(0xFF05060A) else colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // AMD FSR 1 / FSR 3 selector with mode description
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(R.string.vid_fsr_section),
                    color = colors.text,
                    fontFamily = WatermelonMono,
                    fontSize = 11.5.sp,
                    modifier = Modifier.weight(1f),
                )
                StormHintTrigger(
                    title = stringResource(R.string.vid_fsr_section),
                    message = stringResource(R.string.vid_fsr_mode_1_desc),
                )
            }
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
            Text(
                text = stringResource(
                    when (fsrMode) {
                        1 -> R.string.vid_fsr_mode_1_desc
                        2 -> R.string.vid_fsr_mode_3_desc
                        else -> R.string.vid_fsr_mode_off_desc
                    },
                ),
                color = colors.text2,
                fontSize = 11.5.sp,
            )

            val activeFsrPill = stringResource(
                fsrQualities.getOrElse(fsrQuality.coerceIn(0, 5)) { fsrQualities[1] }.second,
            )
            StormPreferenceCardRow(
                title = stringResource(R.string.vid_fsr_quality),
                summary = stringResource(fsrQualities.getOrElse(fsrQuality.coerceIn(0, 5)) { fsrQualities[1] }.third),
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

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.sys_show_fps),
                        color = colors.text,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    WatermelonSwitch(
                        checked = WindosPrefs.showFpsCounterState.value,
                        onCheckedChange = { c ->
                            WindosPrefs.showFpsCounterState.value = c
                            prefs.edit().putBoolean("show_fps_counter", c).apply()
                        },
                    )
                }
                if (WindosPrefs.showFpsCounterState.value) {
                    val fpsPos = WindosPrefs.fpsCounterPositionState.intValue.coerceIn(0, 3)
                    val fpsPosOpts = listOf(
                        0 to R.string.fps_pos_top_left,
                        1 to R.string.fps_pos_top_right,
                        2 to R.string.fps_pos_bottom_left,
                        3 to R.string.fps_pos_bottom_right,
                    )
                    Text(stringResource(R.string.fps_position_title), color = colors.text2, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        fpsPosOpts.forEach { (idx, labelRes) ->
                            val sel = fpsPos == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface2)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { WindosPrefs.setFpsCounterPosition(idx) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (sel) Color(0xFF05060A) else colors.text,
                                    fontSize = 10.sp,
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

    if (showShaderGallery) {
        StormShaderGalleryDialog(
            initialBuiltInFilter = stagedFilter,
            initialPresetPath = stagedSlangp,
            includeBuiltinFilters = true,
            onApply = { builtInMode, presetPath, _ ->
                if (builtInMode != null) {
                    stagedFilter = builtInMode
                    stagedSlangp = ""
                    val next = overlayProf.copy(shaderOverlay = builtInMode, retroArchShaderPath = "")
                    overlayProf = next
                    WindosPrefs.saveOverlayProfile(system, next)
                    runCatching { NativeCore.nativeSetRetroArchShader("") }
                } else {
                    stagedSlangp = presetPath
                    val next = overlayProf.copy(retroArchShaderPath = presetPath)
                    overlayProf = next
                    WindosPrefs.saveOverlayProfile(system, next)
                    runCatching { NativeCore.nativeSetRetroArchShader(presetPath) }
                }
                onConfigApplied()
            },
            onDismiss = { showShaderGallery = false },
        )
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.GridView,
            options = fsrQualities.map { (_, resId, descId) ->
                StormChoiceOption(title = stringResource(resId), subtitle = stringResource(descId))
            },
            selectedIndex = fsrQuality.coerceIn(0, 5),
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
    var volumePct by remember {
        mutableFloatStateOf(prefs.getInt("audio_volume", 100).coerceIn(0, 200).toFloat())
    }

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
                    StormHintTrigger(
                        title = stringResource(R.string.set_audio_title),
                        message = stringResource(R.string.set_audio_summary),
                    )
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (muted) 0.42f else 1f),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.aud_master),
                            color = colors.text,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${volumePct.roundToInt().coerceIn(0, 200)}%",
                            color = colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = volumePct.coerceIn(0f, 200f),
                        onValueChange = { volumePct = it },
                        onValueChangeFinished = {
                            val clamped = volumePct.coerceIn(0f, 200f)
                            WindosPrefs.setMasterVolume(clamped / 100f)
                            onConfigApplied()
                        },
                        valueRange = 0f..200f,
                        enabled = !muted,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.green,
                            activeTrackColor = colors.green,
                            inactiveTrackColor = colors.switchOff,
                        ),
                        modifier = Modifier.fillMaxWidth(),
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
    val compilerProfile = WindosPrefs.getEffectiveCompilerProfile()
    val showTelemetry = WindosPrefs.showCompilerTelemetryState.value
    val effectiveMode = NativeCore.profileToNativeMode(compilerProfile)

    val compilerProfiles = listOf(
        Triple(NativeCore.COMPILER_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
        Triple(NativeCore.COMPILER_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
        Triple(NativeCore.COMPILER_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
        Triple(NativeCore.COMPILER_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
        Triple(NativeCore.COMPILER_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
    )

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 520.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth().border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp).heightIn(max = 540.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Memory, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.compiler_dialog_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    StormHintTrigger(
                        title = stringResource(R.string.compiler_dialog_title),
                        message = stringResource(R.string.compiler_dialog_desc),
                    )
                }

                Text(
                    text = stringResource(R.string.compiler_dialog_desc),
                    color = colors.text2,
                    fontSize = 12.sp,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    compilerProfiles.forEach { (modeVal, titleRes, descRes) ->
                        val sel = effectiveMode == modeVal
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) colors.greenDim else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    WindosPrefs.setStormCompilerMode(modeVal)
                                    onConfigApplied()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(titleRes),
                                    color = if (sel) colors.green else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(descRes),
                                    color = colors.text2,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.sys_compiler_telemetry),
                        color = colors.text,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    WatermelonSwitch(
                        checked = showTelemetry,
                        onCheckedChange = { c ->
                            WindosPrefs.showCompilerTelemetryState.value = c
                            prefs.edit().putBoolean("show_compiler_telemetry", c).apply()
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
                    Text(
                        text = "STORM CORE | ${stringResource(R.string.vk_mgr_active_badge)}",
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = "COMPILER: ${String.format(Locale.US, "%.1f", compilerStats.speedMhz)} MHz | x86: ${compilerStats.x86Blocks} (${compilerStats.x86Hits})",
                        color = colors.text,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "MSX: ${compilerStats.msxBlocks} | RAM: ${compilerStats.x86CacheUsedKb}/${compilerStats.x86CacheCapKb} KB",
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }
    }
}
