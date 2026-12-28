package com.stormwindos.emulator.ui.settings

import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.platform.LocalResources
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.BuildConfig
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BezelRepository
import com.stormwindos.emulator.data.BoxArtRepository
import com.stormwindos.emulator.data.RaPrefs
import com.stormwindos.emulator.data.RemovableStorageHelper
import com.stormwindos.emulator.data.RetroArchShaderPreset
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.StorageVolumeKind
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.AppOrientation
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.GamepadAxisBinding
import com.stormwindos.emulator.model.RomViewMode
import com.stormwindos.emulator.ui.common.StormBottomBackBar
import com.stormwindos.emulator.ui.common.StormDsPreferenceCard
import com.stormwindos.emulator.ui.common.StormDsPreferenceCategory
import com.stormwindos.emulator.ui.common.StormDsSeekBarPreferenceCard
import com.stormwindos.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormwindos.emulator.ui.common.StormPlatformDropdown
import com.stormwindos.emulator.ui.common.StormSettingsIconBadge
import com.stormwindos.emulator.ui.common.settingsCategoryAccent
import com.stormwindos.emulator.ui.emulator.RewindSpeedStepper
import com.stormwindos.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.findClosestSpeedPresetIndex
import com.stormwindos.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormwindos.emulator.ui.emulator.overlay.formatSpeedPresetLabel
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryDialog
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.MultiplayerPanelContent
import com.stormwindos.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormwindos.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormwindos.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormwindos.emulator.ui.emulator.shader.RetroArchShaderEditorDialog
import com.stormwindos.emulator.ui.emulator.skin.UnifiedSkinBezelDialog
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.ra.RetroAchievementsSettingsContent
import com.stormwindos.emulator.ui.theme.ACCENT_PRESETS
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormTvCalibrationBackgroundLayer
import com.stormwindos.emulator.ui.theme.StormTvCalibrationFullscreenDialog
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.Theme
import com.stormwindos.emulator.ui.theme.TvCalibrationMode
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.findComponentActivity
import com.stormwindos.emulator.ui.theme.isSoftwareKeyboardVisible
import com.stormwindos.emulator.ui.theme.rememberStormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.stormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.watermelon
import com.stormwindos.emulator.update.DualMirrorUpdateBundle
import com.stormwindos.emulator.update.StormUpdateDialog
import com.stormwindos.emulator.update.StormUpdateInfoDialog
import com.stormwindos.emulator.update.StormUpdateInfoMode
import com.stormwindos.emulator.update.StormUpdateMirrorClient
import com.stormwindos.emulator.update.StormUpdateProgressDialog
import com.stormwindos.emulator.update.StormUpdateSession
import com.stormwindos.emulator.update.UpdateCheckResult
import com.stormwindos.emulator.update.UpdateDownloadState
import com.stormwindos.emulator.vulkandriver.GraphicsTelemetry
import com.stormwindos.emulator.vulkandriver.VulkanDriverManager
import com.stormwindos.emulator.vulkandriver.VulkanDriverManagerSheet
import com.stormwindos.emulator.vulkandriver.VulkanDriverRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import com.stormwindos.emulator.ui.emulator.skin.Skin3DRepository

private enum class SettingsPage {
    HOME,
    SYSTEM,
    VIDEO,
    AUDIO,
    CONTROLS,
    GAMEPAD,
    RETRO_ACHIEVEMENTS,
    MULTIPLAYER,
    LIBRARY,
    SAVE_FILES,
    GENERAL,
    ABOUT,
}

private data class SettingsSearchItem(
    val title: String,
    val subtitle: String,
    val keywords: String,
    val icon: ImageVector,
    val page: SettingsPage,
)

private val OS_DISK_TARGETS = listOf(
    ConsoleSystem.WINDOWS_3X to R.string.sys_os_disk_win3x,
    ConsoleSystem.WINDOWS_9X to R.string.sys_os_disk_win9x,
)

private val PHOSPHOR_PROFILES = listOf(
    "color" to R.string.phosphor_standard,
    "green_p1" to R.string.phosphor_green_p1,
    "amber_p3" to R.string.phosphor_amber_p3,
    "paper_white" to R.string.phosphor_paper_white,
    "cga_composite" to R.string.phosphor_cga_composite,
    "trinitron" to R.string.phosphor_trinitron,
)

private val CARD_STYLE_OPTIONS = listOf(
    "glassmorphism" to R.string.rom_card_style_glass,
    "solid" to R.string.rom_card_style_solid,
    "3d_boxart" to R.string.rom_card_style_3d,
    "flat_minimal" to R.string.rom_card_style_flat,
)

class SettingsActivity : AppCompatActivity() {
    companion object {
        const val KEY_IN_GAME = "in_game"
        const val KEY_RETURN_DIRECT_TO_GAME = "return_direct_to_game"
        const val KEY_INITIAL_PAGE = "initial_page"
    }

    private val awaitingActionState = mutableStateOf<WindosPhysicalAction?>(null)
    private val awaitingInputPortState = mutableIntStateOf(0)
    private val captureAxisBaselines = HashMap<Int, MutableMap<Int, Float>>()
    private var pendingOsDiskTarget: ConsoleSystem? = null
    private var pendingShaderSystem: ConsoleSystem = ConsoleSystem.MS_DOS
    private val shaderRefreshTick = mutableIntStateOf(0)
    private var onCycleFocusBlock: ((Int) -> Boolean)? = null

    private val osDiskPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingOsDiskTarget ?: return@registerForActivityResult
        pendingOsDiskTarget = null
        if (uri != null) {
            lifecycleScope.launch {
                val destFile = withContext(Dispatchers.IO) { materializeOsDisk(uri, target) }
                if (destFile != null) {
                    WindosPrefs.setOsDiskPathFor(target, destFile.absolutePath)
                    Toast.makeText(this@SettingsActivity, "${target.label}: ${destFile.name}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val biosFolderPicker = registerForActivityResult(
        com.stormwindos.emulator.common.DirectoryPickerContract(
            com.stormwindos.emulator.common.DirectoryPermission.READ
        )
    ) { uri ->
        if (uri != null) {
            com.stormwindos.emulator.common.persistSafTreePermission(contentResolver, uri)
            val resolved = uri.path?.substringAfter("primary:", "")?.let { rel ->
                if (rel.isNotBlank()) "/storage/emulated/0/$rel" else uri.toString()
            } ?: uri.toString()
            WindosPrefs.customSystemBiosDirState.value = resolved
            PreferenceManager.getDefaultSharedPreferences(applicationContext)
                .edit().putString("custom_system_bios_dir", resolved).apply()
            Toast.makeText(this, resolved, Toast.LENGTH_SHORT).show()
        }
    }

    private val shaderImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(this@SettingsActivity, uri)?.name }.getOrNull()
                val imported = ShaderRepository.importCustomShader(this@SettingsActivity, uri, docName)
                if (imported != null) {
                    val cur = WindosPrefs.getOverlayProfile(pendingShaderSystem)
                    WindosPrefs.saveOverlayProfile(pendingShaderSystem, cur.copy(retroArchShaderPath = imported.path))
                    shaderRefreshTick.intValue++
                    Toast.makeText(this@SettingsActivity, "${pendingShaderSystem.label}: ${imported.name}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val backupExportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val allPrefs = PreferenceManager.getDefaultSharedPreferences(applicationContext).all
                val obj = JSONObject()
                allPrefs.forEach { (k, v) -> obj.put(k, v) }
                contentResolver.openOutputStream(uri)?.use { it.write(obj.toString(2).toByteArray()) }
                Toast.makeText(this, getString(R.string.export_backup), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val romFolderPicker = registerForActivityResult(
        com.stormwindos.emulator.common.DirectoryPickerContract(
            com.stormwindos.emulator.common.DirectoryPermission.READ_WRITE
        )
    ) { uri ->
        if (uri != null) {
            com.stormwindos.emulator.common.persistSafTreePermission(contentResolver, uri)
            val next = (WindosPrefs.romFoldersState.value + uri.toString()).distinct()
            WindosPrefs.setRomFolders(next)
            lifecycleScope.launch {
                RomRepository.scanFolders(this@SettingsActivity)
            }
            Toast.makeText(this, getString(R.string.add_rom_folder), Toast.LENGTH_SHORT).show()
        }
    }

    private fun materializeOsDisk(uri: Uri, system: ConsoleSystem): File? {
        return runCatching {
            val docName = DocumentFile.fromSingleUri(this, uri)?.name
                ?: "${system.name.lowercase(Locale.ROOT)}_disk.img"
            val safeName = docName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dir = File(filesDir, "os_disks").apply { mkdirs() }
            val outFile = File(dir, safeName)
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            outFile.takeIf { it.exists() && it.length() > 0L }
        }.getOrNull()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        WindosPrefs.init(this)
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        val isInGame = intent.getBooleanExtra(KEY_IN_GAME, false)
        val initialPage = intent.getStringExtra(KEY_INITIAL_PAGE)?.let { raw ->
            runCatching { SettingsPage.valueOf(raw) }.getOrNull()
        } ?: SettingsPage.HOME

        setContent {
            StormWatermelonTheme {
                SettingsScreen(
                    initialPage = initialPage,
                    isInGame = isInGame,
                    awaitingAction = awaitingActionState.value,
                    activeInputPort = awaitingInputPortState.intValue,
                    onInputPortChange = { awaitingInputPortState.intValue = it },
                    shaderTick = shaderRefreshTick.intValue,
                    onCloseActivity = { finish() },
                    onReturnToGame = {
                        setResult(RESULT_OK, Intent().putExtra(KEY_RETURN_DIRECT_TO_GAME, true))
                        finish()
                    },
                    onPickOsDisk = { sys ->
                        pendingOsDiskTarget = sys
                        osDiskPicker.launch(arrayOf("*/*"))
                    },
                    onPickBiosFolder = { biosFolderPicker.launch(null) },
                    onImportShader = { sys ->
                        pendingShaderSystem = sys
                        shaderImportPicker.launch(arrayOf("*/*"))
                    },
                    onOpenLayoutEditor = { sys ->
                        val intent = Intent(this@SettingsActivity, LayoutEditorActivity::class.java).apply {
                            putExtra("system", sys.name)
                        }
                        startActivity(intent)
                    },
                    onStartBindKey = { action ->
                        captureAxisBaselines.clear()
                        awaitingActionState.value = action
                    },
                    onCancelBindKey = {
                        captureAxisBaselines.clear()
                        awaitingActionState.value = null
                    },
                    onExportBackup = { backupExportPicker.launch("storm_windos_backup.json") },
                    onAddRomFolder = { initialUri ->
                        romFolderPicker.launch(
                            initialUri ?: DocumentsContract.buildDocumentUri(
                                "com.android.externalstorage.documents",
                                "primary:GAMES",
                            ),
                        )
                    },
                    onOrientationChanged = { option ->
                        PreferenceManager.getDefaultSharedPreferences(applicationContext)
                            .edit().putString("app_orientation", option.prefValue).apply()
                        requestedOrientation = option.systemOrientation
                        runCatching { AppOrientationManager.applyToActivity(this@SettingsActivity, option) }
                    },
                    onRegisterFocusCycle = { cb -> onCycleFocusBlock = cb },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        supportActionBar?.hide()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window?.decorView) && event.keyCode != KeyEvent.KEYCODE_BUTTON_B) {
            return super.dispatchKeyEvent(event)
        }
        if (awaitingActionState.value == null && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> if (onCycleFocusBlock?.invoke(-1) == true) return true
                KeyEvent.KEYCODE_BUTTON_R1 -> if (onCycleFocusBlock?.invoke(1) == true) return true
                KeyEvent.KEYCODE_TAB -> if (onCycleFocusBlock?.invoke(if (event.isShiftPressed) -1 else 1) == true) return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val action = awaitingActionState.value
        if (action != null) {
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                captureAxisBaselines.clear()
                awaitingActionState.value = null
                return true
            }
            val port = awaitingInputPortState.intValue
            WindosInputPrefs.setKeyCode(this, action, keyCode, port)
            captureAxisBaselines.clear()
            awaitingActionState.value = null
            val cleanKey = KeyEvent.keyCodeToString(keyCode).replace("KEYCODE_", "").replace("BUTTON_", "").replace("_", " ")
            Toast.makeText(this, "P${port + 1} ${action.name}: $cleanKey", Toast.LENGTH_SHORT).show()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent?): Boolean {
        if (isSoftwareKeyboardVisible(window?.decorView)) {
            return super.dispatchGenericMotionEvent(ev)
        }
        val action = awaitingActionState.value
        if (action != null && ev != null &&
            ((ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
        ) {
            val baselines = captureAxisBaselines.getOrPut(ev.deviceId) { HashMap() }
            val candidateAxes = intArrayOf(
                MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ, MotionEvent.AXIS_RX, MotionEvent.AXIS_RY,
                MotionEvent.AXIS_X, MotionEvent.AXIS_Y, MotionEvent.AXIS_HAT_X, MotionEvent.AXIS_HAT_Y,
                MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_GAS,
            )
            for (axis in candidateAxes) {
                val raw = ev.getAxisValue(axis)
                val base = baselines.getOrPut(axis) { raw }
                val delta = raw - base
                if (abs(delta) >= 0.55f) {
                    val code = GamepadAxisBinding.encode(axis, delta < 0f)
                    val port = awaitingInputPortState.intValue
                    WindosInputPrefs.setKeyCode(this, action, code, port)
                    captureAxisBaselines.clear()
                    awaitingActionState.value = null
                    Toast.makeText(this, "P${port + 1} ${action.name}: ${GamepadAxisBinding.label(code)}", Toast.LENGTH_SHORT).show()
                    return true
                }
            }
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }
}

@Composable
private fun localizedPhosphorLabel(key: String): String {
    val resId = PHOSPHOR_PROFILES.firstOrNull { it.first.equals(key, ignoreCase = true) }?.second
        ?: R.string.phosphor_standard
    return stringResource(resId)
}

@Composable
private fun localizedCardStyleLabel(style: String): String {
    val resId = CARD_STYLE_OPTIONS.firstOrNull { it.first.equals(style, ignoreCase = true) }?.second
        ?: R.string.rom_card_style_glass
    return stringResource(resId)
}

private class WindosSettingsUiState(prefs: android.content.SharedPreferences) {
    var showAudioLatencyChoice by mutableStateOf(false)
    var showAudioStereoPanoramaChoice by mutableStateOf(false)
    var showTvCalibrationDialog by mutableStateOf(false)
    var showRendererChoice by mutableStateOf(false)
    var showShaderPresetChoice by mutableStateOf(false)
    var showFsrQualityChoice by mutableStateOf(false)
    var showDepth3dModeChoice by mutableStateOf(false)
    var showDepth3dStrengthChoice by mutableStateOf(false)
    var showVfx1VrChoice by mutableStateOf(false)
    var showPhosphorChoice by mutableStateOf(false)
    var showPeriodicSaveChoice by mutableStateOf(false)
    var showCreditsDialog by mutableStateOf(false)
    var showStorageVolumesDialog by mutableStateOf(false)
    var showCpuTimingChoice by mutableStateOf(false)
    var showCompilerProfileChoice by mutableStateOf(false)
    var showOptProfileChoice by mutableStateOf(false)
    var showRunAheadChoice by mutableStateOf(false)
    var showRewindSpeedChoice by mutableStateOf(false)
    var showResScaleChoice by mutableStateOf(false)
    var showFsrModeChoice by mutableStateOf(false)
    var showFfModeChoice by mutableStateOf(false)
    var showFfSpeedChoice by mutableStateOf(false)
    var showCardStyleChoice by mutableStateOf(false)
    var showThemeChoice by mutableStateOf(false)
    var showAccentChoice by mutableStateOf(false)
    var showLanguageChoice by mutableStateOf(false)
    var showOrientationChoice by mutableStateOf(false)
    var showUpdateSourceChoice by mutableStateOf(false)
    var showFpsPositionChoice by mutableStateOf(false)
    var showVulkanDriverSheet by mutableStateOf(false)
    var controlsSystemTab by mutableStateOf(ConsoleSystem.MS_DOS)
    var shaderTabSystem by mutableStateOf(ConsoleSystem.MS_DOS)
    var skinDialogSystem by mutableStateOf<ConsoleSystem?>(null)
    var bezelDialogSystem by mutableStateOf<ConsoleSystem?>(null)
    var shaderEditorSystem by mutableStateOf<ConsoleSystem?>(null)
    var overlayDialogSystem by mutableStateOf<ConsoleSystem?>(null)
    var cyclesPref by mutableStateOf(prefs.getString("dosbox_pure_cycles", "auto") ?: "auto")
    var optProfile by mutableIntStateOf(prefs.getInt("optimization_profile", if (WindosPrefs.isLowEndDevice) 1 else 2))
    var runAheadFrames by mutableIntStateOf(prefs.getInt("run_ahead_frames", 0).coerceIn(0, 3))
    var enableRewind by mutableStateOf(prefs.getBoolean("enable_rewind", true))
    var skipBios by mutableStateOf(prefs.getBoolean("skip_bios", true))
    var periodicSaveMin by mutableIntStateOf(prefs.getInt("periodic_auto_save_interval_minutes", 0))
    var enableLibretroCovers by mutableStateOf(prefs.getBoolean("enable_libretro_covers", true))
    var enableRaCovers by mutableStateOf(prefs.getBoolean("enable_ra_covers", true))
    var currentLangTag by mutableStateOf(WindosPrefs.getAppLanguageTag())
    var currentOrientation by mutableStateOf(AppOrientation.fromPrefValue(prefs.getString("app_orientation", AppOrientation.AUTO.prefValue)))
    var updateSourcePref by mutableStateOf(prefs.getString("update_source_pref", "auto") ?: "auto")
    var autoCheckUpdates by mutableStateOf(prefs.getBoolean("auto_check_updates", true))

    val anyChoiceOpen: Boolean
        get() = showAudioLatencyChoice || showAudioStereoPanoramaChoice || showTvCalibrationDialog ||
            showRendererChoice || showShaderPresetChoice || showFsrQualityChoice || showDepth3dModeChoice ||
            showDepth3dStrengthChoice || showVfx1VrChoice || showPhosphorChoice || showPeriodicSaveChoice ||
            showCreditsDialog || showStorageVolumesDialog || showCpuTimingChoice || showCompilerProfileChoice ||
            showOptProfileChoice || showRunAheadChoice || showRewindSpeedChoice || showResScaleChoice ||
            showFsrModeChoice || showFfModeChoice || showFfSpeedChoice || showCardStyleChoice ||
            showThemeChoice || showAccentChoice || showLanguageChoice || showOrientationChoice || showUpdateSourceChoice || showFpsPositionChoice
}

@Composable
private fun SettingsScreen(
    initialPage: SettingsPage,
    isInGame: Boolean,
    awaitingAction: WindosPhysicalAction?,
    activeInputPort: Int,
    onInputPortChange: (Int) -> Unit,
    shaderTick: Int,
    onCloseActivity: () -> Unit,
    onReturnToGame: () -> Unit,
    onPickOsDisk: (ConsoleSystem) -> Unit,
    onPickBiosFolder: () -> Unit,
    onImportShader: (ConsoleSystem) -> Unit,
    onOpenLayoutEditor: (ConsoleSystem) -> Unit,
    onStartBindKey: (WindosPhysicalAction) -> Unit,
    onCancelBindKey: () -> Unit,
    onExportBackup: () -> Unit,
    onAddRomFolder: (Uri?) -> Unit,
    onOrientationChanged: (AppOrientation) -> Unit,
    onRegisterFocusCycle: (((Int) -> Boolean)?) -> Unit = {},
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }

    var currentPageName by rememberSaveable { mutableStateOf(initialPage.name) }
    val currentPage = remember(currentPageName) {
        runCatching { SettingsPage.valueOf(currentPageName) }.getOrDefault(SettingsPage.HOME)
    }
    val blockFocusCycle = rememberStormBlockFocusCycle(2)
    SideEffect {
        onRegisterFocusCycle { delta ->
            if (delta < 0) blockFocusCycle.movePrev() else blockFocusCycle.moveNext()
        }
    }
    val pageContentFocus = blockFocusCycle.blocks[1]
    val pageScrollState = rememberScrollState()
    val scrollPosByPage = remember { mutableStateMapOf<String, Int>() }
    var lastFocusedSettingKey by rememberSaveable { mutableStateOf("") }
    val settingsView = LocalView.current
    val settingsCtx = LocalContext.current
    val settingsIsTv = remember(settingsCtx) { (((settingsCtx.getSystemService(android.content.Context.UI_MODE_SERVICE) as? android.app.UiModeManager)?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION) || settingsCtx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)) }
    val uiState = remember(prefs) { WindosSettingsUiState(prefs) }
    val anyChoiceOpen = uiState.anyChoiceOpen
    LaunchedEffect(currentPageName, !anyChoiceOpen, settingsIsTv) {
        if (anyChoiceOpen) return@LaunchedEffect
        val savedPos = scrollPosByPage[currentPageName] ?: 0
        runCatching { pageScrollState.scrollTo(savedPos) }
        val wantFocus = settingsIsTv || !settingsView.isInTouchMode || android.view.InputDevice.getDeviceIds().any { id -> val d = android.view.InputDevice.getDevice(id); d != null && !d.isVirtual && ((d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD || (d.sources and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK) }
        if (!wantFocus) return@LaunchedEffect
        for (attempt in 0 until 6) {
            withFrameNanos { }
            val ok = runCatching { pageContentFocus.requestFocus(); true }.getOrDefault(false)
            if (ok) break
            kotlinx.coroutines.delay(30L)
        }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var audioMuted by remember { mutableStateOf(prefs.getBoolean("audio_muted", false)) }
    var audioVolume by remember { mutableFloatStateOf(prefs.getInt("audio_volume", 100).coerceIn(0, 200) / 100f) }
    var audioDrc by remember { mutableStateOf(prefs.getBoolean("audio_drc", true)) }
    var autoSaveOnExit by remember { mutableStateOf(prefs.getBoolean("auto_save_state_on_exit", false)) }
    var autoLoadOnLaunch by remember { mutableStateOf(prefs.getBoolean("auto_load_state_on_launch", false)) }
    var updateChannel by remember { mutableStateOf("stable") }
    var foundUpdate by remember { mutableStateOf<DualMirrorUpdateBundle?>(null) }
    var activeProgressVersion by remember { mutableStateOf<String?>(null) }
    var updateInfoDialog by remember { mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    val sessionDownloadState by StormUpdateSession.state.collectAsState()
    val sessionBackgrounded by StormUpdateSession.isBackgrounded.collectAsState()
    val cleanAppVer = remember {
        BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V").ifBlank { "1.10.0" }
    }

    val runManualUpdateCheck: () -> Unit = {
        updateStatus = context.getString(R.string.update_checking)
        scope.launch {
            when (
                val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                    preferredSource = uiState.updateSourcePref,
                    updateChannel = updateChannel,
                )
            ) {
                is UpdateCheckResult.Available -> {
                    foundUpdate = res.bundle
                    val cleanRelVer = res.bundle.primary.version.trim().removePrefix("v").removePrefix("V")
                    updateStatus = context.getString(R.string.update_available_fmt, cleanRelVer)
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatus = context.getString(R.string.update_latest, cleanAppVer)
                    updateInfoDialog = StormUpdateInfoMode.UP_TO_DATE to null
                }
                is UpdateCheckResult.Error -> {
                    updateStatus = context.getString(R.string.update_error_title)
                    updateInfoDialog = StormUpdateInfoMode.ERROR to res.message
                }
            }
        }
    }

    var gfxTelemetry by remember {
        mutableStateOf(
            GraphicsTelemetry(
                vulkanSupported = false,
                gpuName = "",
                vulkanDeviceApi = "",
                vulkanInstanceApi = "",
                glesVersion = "3.0",
            )
        )
    }
    var librashaderReady by remember { mutableStateOf(false) }
    var shaderPresets by remember { mutableStateOf<List<RetroArchShaderPreset>>(emptyList()) }

    LaunchedEffect(WindosPrefs.activeVulkanDriverIdState.value) {
        val (tel, libra) = withContext(Dispatchers.IO) {
            VulkanDriverRepository.readGraphicsTelemetry(context) to
                runCatching { NativeCore.nativeIsLibrashaderAvailable() }.getOrDefault(false)
        }
        gfxTelemetry = tel
        librashaderReady = libra
    }

    LaunchedEffect(shaderTick) {
        shaderPresets = withContext(Dispatchers.IO) {
            ShaderRepository.listPresets(context)
        }
    }

    val vkSupported = gfxTelemetry.vulkanSupported
    val vkGpuName = gfxTelemetry.gpuName

    val handleBack: () -> Unit = {
        when {
            awaitingAction != null -> onCancelBindKey()
            searchOpen -> {
                searchOpen = false
                searchQuery = ""
            }
            currentPage == SettingsPage.GAMEPAD -> currentPageName = SettingsPage.CONTROLS.name
            currentPage == SettingsPage.HOME -> onCloseActivity()
            else -> currentPageName = SettingsPage.HOME.name
        }
    }

    BackHandler(onBack = handleBack)

    val pageTitle = when (currentPage) {
        SettingsPage.HOME -> stringResource(R.string.settings)
        SettingsPage.SYSTEM -> stringResource(R.string.set_system_title)
        SettingsPage.VIDEO -> stringResource(R.string.set_video_title)
        SettingsPage.AUDIO -> stringResource(R.string.set_audio_title)
        SettingsPage.CONTROLS -> stringResource(R.string.set_controls_title)
        SettingsPage.GAMEPAD -> stringResource(R.string.ctrl_gamepad)
        SettingsPage.RETRO_ACHIEVEMENTS -> stringResource(R.string.set_ra_title)
        SettingsPage.MULTIPLAYER -> stringResource(R.string.set_multiplayer_title)
        SettingsPage.LIBRARY -> stringResource(R.string.set_library_title)
        SettingsPage.SAVE_FILES -> stringResource(R.string.set_saves_title)
        SettingsPage.GENERAL -> stringResource(R.string.set_general_title)
        SettingsPage.ABOUT -> stringResource(R.string.set_about_title)
    }

    val pageIcon = when (currentPage) {
        SettingsPage.HOME -> Icons.Filled.Settings
        SettingsPage.SYSTEM -> Icons.Filled.Memory
        SettingsPage.VIDEO -> Icons.Filled.Videocam
        SettingsPage.AUDIO -> Icons.Filled.GraphicEq
        SettingsPage.CONTROLS, SettingsPage.GAMEPAD -> Icons.Filled.Gamepad
        SettingsPage.RETRO_ACHIEVEMENTS -> Icons.Filled.EmojiEvents
        SettingsPage.MULTIPLAYER -> Icons.Filled.Cable
        SettingsPage.LIBRARY -> Icons.Filled.Folder
        SettingsPage.SAVE_FILES -> Icons.Filled.Save
        SettingsPage.GENERAL -> Icons.Filled.Palette
        SettingsPage.ABOUT -> Icons.Filled.Info
    }

    // Dynamic HOME summaries (live reactive, 100% localized)
    val jitLabel = when (WindosPrefs.getEffectiveCompilerProfile()) {
        NativeCore.COMPILER_PROFILE_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility)
        NativeCore.COMPILER_PROFILE_BALANCED -> stringResource(R.string.compiler_profile_balanced)
        NativeCore.COMPILER_PROFILE_PERFORMANCE -> stringResource(R.string.compiler_profile_performance)
        NativeCore.COMPILER_PROFILE_ULTRA -> stringResource(R.string.compiler_profile_ultra)
        else -> stringResource(R.string.compiler_profile_auto)
    }
    val systemLiveSummary = stringResource(R.string.set_system_summary_fmt, jitLabel)

    val rendererLabel = if (WindosPrefs.rendererBackendState.intValue == 2) "OpenGL" else "Vulkan"
    val fsrShortLabel = when (WindosPrefs.fsrModeState.intValue) {
        1 -> "FSR 1"
        2 -> "FSR 3"
        else -> stringResource(R.string.off_label)
    }
    val phosphorLabel = localizedPhosphorLabel(WindosPrefs.monitorPhosphorState.value)
    val videoLiveSummary = stringResource(R.string.set_video_summary_fmt, rendererLabel, fsrShortLabel, phosphorLabel)

    val audioLiveSummary = stringResource(if (audioMuted) R.string.set_audio_muted else R.string.set_audio_enabled)

    val dosOverlay = WindosPrefs.getOverlayProfile(ConsoleSystem.MS_DOS)
    val dosSkinLabel = if (WindosPrefs.enable3dChassisState.value) {
        WindosSkinId.fromKey(WindosPrefs.getSkinKey(ConsoleSystem.MS_DOS), ConsoleSystem.MS_DOS).localizedLabel(context)
    } else {
        stringResource(R.string.off_label)
    }
    val directTouchLabel = stringResource(if (dosOverlay.directTouchMouse) R.string.rom_config_audio_enabled else R.string.off_label)
    val controlsLiveSummary = stringResource(R.string.set_controls_summary_fmt, dosSkinLabel, directTouchLabel)

    val raUsername = RaPrefs.getRaUsername()
    val raEnabled = RaPrefs.isRaEnabled()
    val raHardcore = RaPrefs.raHardcoreState.value
    val raLiveSummary = when {
        !raEnabled -> stringResource(R.string.set_ra_summary_disabled)
        raUsername.isNotBlank() -> {
            val modeLbl = stringResource(if (raHardcore) R.string.ra_mode_hardcore else R.string.ra_mode_casual)
            "$raUsername \u2022 $modeLbl"
        }
        else -> stringResource(R.string.set_ra_summary_login)
    }

    val mpLiveSummary = stringResource(R.string.set_multiplayer_summary_val)

    val romFoldersCount = WindosPrefs.romFoldersState.value.size
    val viewModeStr = stringResource(
        if (WindosPrefs.romViewModeState.value == RomViewMode.GRID) R.string.v793_view_mode_grid else R.string.v793_view_mode_list
    )
    val cardStyleStr = localizedCardStyleLabel(WindosPrefs.cardStyleState.value)
    val libraryLiveSummary = stringResource(R.string.set_library_summary_fmt, romFoldersCount, viewModeStr, cardStyleStr)

    val autoSaveTxt = stringResource(R.string.v793_summary_autosave)
    val autoLoadTxt = stringResource(R.string.v793_summary_autoload)
    val intervalTxt = stringResource(R.string.v793_summary_interval_save)
    val standardSaveTxt = stringResource(R.string.v793_summary_standard_mode)
    val savesLiveSummary = buildList {
        if (autoSaveOnExit) add(autoSaveTxt)
        if (autoLoadOnLaunch && !raHardcore) add(autoLoadTxt)
        if (uiState.periodicSaveMin > 0) add(intervalTxt)
        if (isEmpty()) add(standardSaveTxt)
    }.joinToString(" \u2022 ")

    val activeTheme = AppThemeManager.themeState.value
    val themeDisplayName = if (activeTheme == Theme.SYSTEM) stringResource(R.string.theme_system_option) else activeTheme.displayName
    val orientationDisplayName = when (uiState.currentOrientation) {
        AppOrientation.AUTO -> stringResource(R.string.app_orientation_auto)
        AppOrientation.PORTRAIT -> stringResource(R.string.app_orientation_portrait)
        AppOrientation.LANDSCAPE -> stringResource(R.string.app_orientation_landscape)
    }
    val generalLiveSummary = "$themeDisplayName \u2022 $orientationDisplayName"
    val aboutLiveSummary = "STORM WINDOS $cleanAppVer \u2022 Android ${Build.VERSION.RELEASE} \u2022 ${WindosPrefs.detectedPrimaryAbi}"

    // Search Index (all settings across all 11 pages, localized RU + EN keywords)
    val searchItems = listOf(
        SettingsSearchItem(
            title = stringResource(R.string.sys_engine_section),
            subtitle = systemLiveSummary,
            keywords = "storm core compiler x86 z80 r800 turbo storm turbo max balanced telemetry profile cpu ядро компилятор турбо макс баланс телеметрия процессор",
            icon = Icons.Filled.Memory,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.sys_dosbox_cycles_title),
            subtitle = stringResource(R.string.cpu_timing_auto_desc),
            keywords = "cpu timing cycles 8086 486 max auto скорость процессор циклы частота тайминг",
            icon = Icons.Filled.Memory,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.sys_compiler_section),
            subtitle = jitLabel,
            keywords = "storm compiler storm turbo off balanced max telemetry рекомпилятор компилятор турбо телеметрия",
            icon = Icons.Filled.Memory,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.opt_profile_title),
            subtitle = stringResource(R.string.opt_balanced),
            keywords = "optimization profile lite balanced performance accuracy профиль оптимизации легкий баланс производительность точность",
            icon = Icons.Filled.Memory,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.sys_os_disks_section),
            subtitle = "Windows 3x / 9x",
            keywords = "os disk image windows 3x 9x img vhd iso msx bios образ диска ос биос система",
            icon = Icons.Filled.Storage,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.sys_memory_rewind_section),
            subtitle = stringResource(R.string.sys_rewind),
            keywords = "memory storage run ahead rewind skip bios память перемотка упреждение пропуск биос",
            icon = Icons.Filled.Memory,
            page = SettingsPage.SYSTEM,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_renderer_title),
            subtitle = rendererLabel,
            keywords = "video renderer vulkan opengl graphics api backend рендерер видео вулкан опенгл графика движок",
            icon = Icons.Filled.Videocam,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vk_mgr_title),
            subtitle = stringResource(R.string.vk_mgr_storm_title),
            keywords = "vulkan turnip adreno panvk storm driver gpu драйвер вулкан турнип адрено",
            icon = Icons.Filled.Videocam,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.sys_show_fps),
            subtitle = videoLiveSummary,
            keywords = "fps counter hud overlay performance video счетчик кадров фпс оверлей",
            icon = Icons.Filled.Videocam,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_fsr_section),
            subtitle = fsrShortLabel,
            keywords = "fsr 1 3 rcas sharpness quality frame generation апскейл резкость кадры фср",
            icon = Icons.Filled.GridView,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_depth3d_section),
            subtitle = stringResource(R.string.vid_depth3d_mode_title),
            keywords = "3d depth parallax anaglyph sbs stereo xr vr глубина параллакс анаглиф стерео",
            icon = Icons.Filled.GridView,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_vfx1_section),
            subtitle = stringResource(R.string.vid_vfx1_vr_mode),
            keywords = "vfx1 vr headset stereo sbs anaglyph gyro head tracking шлем визор гироскоп трекинг головы",
            icon = Icons.Filled.Visibility,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_phosphor_title),
            subtitle = phosphorLabel,
            keywords = "crt monitor phosphor green amber paper white cga composite trinitron элт люминофор монитор зеленый янтарный белый",
            icon = Icons.Filled.Tv,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.vid_shaders),
            subtitle = stringResource(if (librashaderReady) R.string.set_librashader_active else R.string.set_librashader_fallback),
            keywords = "shader slangp retroarch librashader scanlines crt шейдеры сглаживание развертка",
            icon = Icons.Filled.GridView,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_audio_title),
            subtitle = audioLiveSummary,
            keywords = "audio sound soundblaster adlib psg mute volume drc latency panorama звук громкость задержка панорама микшер",
            icon = Icons.Filled.GraphicEq,
            page = SettingsPage.AUDIO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.skin_bezel_unified_title),
            subtitle = stringResource(R.string.skin_bezel_unified_desc),
            keywords = "skin bezel 3d chassis скин безель рамка корпус",
            icon = Icons.Filled.Devices,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.tv_calibration_title),
            subtitle = stringResource(R.string.tv_calibration_desc),
            keywords = "tv calibration test card snow ueit smpte pm5544 ebu настройка телевизора снежок таблица",
            icon = Icons.Filled.Tv,
            page = SettingsPage.VIDEO,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_controls_title),
            subtitle = controlsLiveSummary,
            keywords = "controls input skin overlay layout mouse touch keyboard screen управление корпус оверлей мышь клавиатура раскладка экран",
            icon = Icons.Filled.Gamepad,
            page = SettingsPage.CONTROLS,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.ctrl_gamepad),
            subtitle = stringResource(R.string.ctrl_gamepad_sub),
            keywords = "gamepad bluetooth usb controller physical keys bindings геймпад контроллер кнопки привязка клавиши",
            icon = Icons.Filled.Gamepad,
            page = SettingsPage.GAMEPAD,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_ra_title),
            subtitle = raLiveSummary,
            keywords = "retroachievements ra achievements hardcore softcore trophy login достижения трофеи хардкор ретроачивки вход",
            icon = Icons.Filled.EmojiEvents,
            page = SettingsPage.RETRO_ACHIEVEMENTS,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_multiplayer_title),
            subtitle = mpLiveSummary,
            keywords = "multiplayer ipx udp lan wifi netplay serial com loopback мультиплеер сеть локальная игра комнаты",
            icon = Icons.Filled.Cable,
            page = SettingsPage.MULTIPLAYER,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_library_title),
            subtitle = libraryLiveSummary,
            keywords = "roms folders library card style glassmorphism solid 3d minimal badges covers exo clear cache ромы папки библиотека карточки бейджи обложки кэш",
            icon = Icons.Filled.Folder,
            page = SettingsPage.LIBRARY,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.badge_show_hardware),
            subtitle = stringResource(R.string.badge_show_hardware_sub),
            keywords = "badge platform region hardware ra exo mod version бейдж платформа регион версия мод достижения",
            icon = Icons.Filled.Folder,
            page = SettingsPage.LIBRARY,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.clear_cover_cache),
            subtitle = stringResource(R.string.clear_cover_cache_sub),
            keywords = "clear cover cache libretro boxart обложки очистить кэш",
            icon = Icons.Filled.Folder,
            page = SettingsPage.LIBRARY,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_saves_title),
            subtitle = savesLiveSummary,
            keywords = "save files state auto-save auto-load periodic interval directory сохранения слоты автосохранение автозагрузка папка",
            icon = Icons.Filled.Save,
            page = SettingsPage.SAVE_FILES,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_general_title),
            subtitle = generalLiveSummary,
            keywords = "theme system accent color language indonesian english russian orientation backup тема акцент цвет язык ориентация экран резервная копия",
            icon = Icons.Filled.Palette,
            page = SettingsPage.GENERAL,
        ),
        SettingsSearchItem(
            title = stringResource(R.string.set_about_title),
            subtitle = aboutLiveSummary,
            keywords = "about version diagnostics copy credits libraries license updates github storm games world о программе версия диагностика обновления авторы лицензии",
            icon = Icons.Filled.Info,
            page = SettingsPage.ABOUT,
        ),
    )

    val activeTvMode = TvCalibrationMode.fromId(WindosPrefs.tvCalibrationModeState.value)
    val tvBgEnabled = WindosPrefs.tvCalibrationAsBackgroundState.value
    val tvBgActive = tvBgEnabled && activeTvMode != TvCalibrationMode.OFF

    Box(modifier = Modifier.fillMaxSize().background(colors.bg).stormBlockFocusCycle(blockFocusCycle)) {
        if (tvBgActive) {
            StormTvCalibrationBackgroundLayer(
                mode = activeTvMode,
                enabled = true,
                opacity = if (colors.isDark) 0.52f else 0.38f,
                isDarkTheme = colors.isDark,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (tvBgActive) Color.Transparent else colors.bg),
        ) {
            // Unified STORM DS Settings Header with Search + Return-to-Game toolbar button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (tvBgActive) colors.surface.copy(alpha = 0.85f) else colors.surface)
                    .focusRequester(blockFocusCycle.blocks[0])
                    .onFocusChanged { if (it.hasFocus) blockFocusCycle.syncActiveBlock(0) }
                    .stormTopSystemBarPadding(),
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .stormHorizontalSafePadding()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StormSettingsIconBadge(
                    icon = pageIcon,
                    accent = settingsCategoryAccent(pageIcon),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "STORM WINDOS $cleanAppVer",
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }

                if (isInGame) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green, RoundedCornerShape(9.dp))
                            .clickable(onClick = onReturnToGame)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.return_to_game),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                }

                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (searchOpen) colors.greenDim else colors.surface2)
                        .border(1.dp, if (searchOpen) colors.green else colors.line, RoundedCornerShape(9.dp)),
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = stringResource(R.string.settings_search_title),
                        tint = if (searchOpen) colors.green else colors.text2,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (searchOpen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .stormHorizontalSafePadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontFamily = Manrope, fontSize = 14.sp),
                        cursorBrush = SolidColor(colors.green),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.settings_search_hint),
                                        color = colors.text3,
                                        fontFamily = Manrope,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = colors.text2,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
            }
            WatermelonRowSeparator()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .stormHorizontalSafePadding()
                .focusRequester(pageContentFocus)
                .onFocusChanged { if (it.hasFocus) blockFocusCycle.syncActiveBlock(1) }
                .focusGroup()
                .verticalScroll(pageScrollState)
                .padding(bottom = 16.dp),
        ) {
            if (searchOpen && searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase(Locale.ROOT)
                val matches = searchItems.filter { item ->
                    item.title.lowercase(Locale.ROOT).contains(q) ||
                        item.subtitle.lowercase(Locale.ROOT).contains(q) ||
                        item.keywords.lowercase(Locale.ROOT).contains(q)
                }
                StormDsPreferenceCategory(stringResource(R.string.settings_search_title))
                if (matches.isEmpty()) {
                    StormDsPreferenceCard(
                        title = stringResource(R.string.settings_search_empty),
                        icon = Icons.Filled.Search,
                    )
                } else {
                    matches.forEach { item ->
                        StormDsPreferenceCard(
                            title = item.title,
                            summary = item.subtitle,
                            icon = item.icon,
                            onClick = {
                                searchOpen = false
                                searchQuery = ""
                                currentPageName = item.page.name
                            },
                        )
                    }
                }
            } else when (currentPage) {
                SettingsPage.HOME -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isTabletTwoCol = maxWidth >= 600.dp
                        val renderHomeCategory: @Composable (
                            catTitle: String,
                            entries: List<Triple<ImageVector, String, Pair<String, () -> Unit>>>,
                        ) -> Unit = { catTitle, entries ->
                            StormDsPreferenceCategory(catTitle)
                            if (isTabletTwoCol) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                ) {
                                    entries.chunked(2).forEach { pair ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            pair.forEach { (ic, ttl, subClick) ->
                                                Box(modifier = Modifier.weight(1f)) {
                                                    StormDsPreferenceCard(
                                                        title = ttl,
                                                        summary = subClick.first,
                                                        icon = ic,
                                                        horizontalPadding = 0.dp,
                                                        onClick = subClick.second,
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                entries.forEach { (ic, ttl, subClick) ->
                                    StormDsPreferenceCard(
                                        title = ttl,
                                        summary = subClick.first,
                                        icon = ic,
                                        onClick = subClick.second,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            renderHomeCategory(
                                stringResource(R.string.cat_emulation_hardware),
                                listOf(
                                    Triple(Icons.Filled.Memory, stringResource(R.string.set_system_title), systemLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.SYSTEM.name; currentPageName = SettingsPage.SYSTEM.name }),
                                    Triple(Icons.Filled.Videocam, stringResource(R.string.set_video_title), videoLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.VIDEO.name; currentPageName = SettingsPage.VIDEO.name }),
                                    Triple(Icons.Filled.GraphicEq, stringResource(R.string.set_audio_title), audioLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.AUDIO.name; currentPageName = SettingsPage.AUDIO.name }),
                                    Triple(Icons.Filled.Gamepad, stringResource(R.string.set_controls_title), controlsLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.CONTROLS.name; currentPageName = SettingsPage.CONTROLS.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_features_tools),
                                listOf(
                                    Triple(Icons.Filled.EmojiEvents, stringResource(R.string.set_ra_title), raLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.RETRO_ACHIEVEMENTS.name; currentPageName = SettingsPage.RETRO_ACHIEVEMENTS.name }),
                                    Triple(Icons.Filled.Cable, stringResource(R.string.set_multiplayer_title), mpLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.MULTIPLAYER.name; currentPageName = SettingsPage.MULTIPLAYER.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_library_data),
                                listOf(
                                    Triple(Icons.Filled.Folder, stringResource(R.string.set_library_title), libraryLiveSubSummarySafe(libraryLiveSummary) to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.LIBRARY.name; currentPageName = SettingsPage.LIBRARY.name }),
                                    Triple(Icons.Filled.Save, stringResource(R.string.set_saves_title), savesLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.SAVE_FILES.name; currentPageName = SettingsPage.SAVE_FILES.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_app_system),
                                listOf(
                                    Triple(Icons.Filled.Palette, stringResource(R.string.set_general_title), generalLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.GENERAL.name; currentPageName = SettingsPage.GENERAL.name }),
                                    Triple(Icons.Filled.Info, stringResource(R.string.set_about_title), aboutLiveSummary to { scrollPosByPage[currentPageName] = pageScrollState.value; lastFocusedSettingKey = SettingsPage.ABOUT.name; currentPageName = SettingsPage.ABOUT.name }),
                                ),
                            )
                        }
                    }
                }

                SettingsPage.SYSTEM -> {
                    WindosSettingsSystemPage(
                        uiState = uiState,
                        colors = colors,
                        context = context,
                        prefs = prefs,
                        cleanAppVer = cleanAppVer,
                        jitLabel = jitLabel,
                        onPickOsDisk = onPickOsDisk,
                        onPickBiosFolder = onPickBiosFolder,
                    )
                }

                SettingsPage.VIDEO -> {
                    WindosSettingsVideoPage(
                        uiState = uiState,
                        colors = colors,
                        context = context,
                        prefs = prefs,
                        displayRefreshHz = displayRefreshHz,
                        gfxTelemetry = gfxTelemetry,
                        librashaderReady = librashaderReady,
                        shaderPresets = shaderPresets,
                        vkSupported = vkSupported,
                        vkGpuName = vkGpuName,
                        currentPageName = currentPageName,
                        pageScrollState = pageScrollState,
                        scrollPosByPage = scrollPosByPage,
                        onImportShader = onImportShader,
                        onLastFocusedChange = { lastFocusedSettingKey = it },
                    )
                }

                SettingsPage.AUDIO -> {
                    StormDsPreferenceCategory(
                        title = stringResource(R.string.set_audio_title),
                        hintTitle = stringResource(R.string.set_audio_title),
                        hintMessage = stringResource(R.string.set_audio_summary),
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.aud_mute),
                        checked = audioMuted,
                        onCheckedChange = { m ->
                            audioMuted = m
                            prefs.edit().putBoolean("audio_muted", m).apply()
                            runCatching { NativeCore.nativeAudioPause(m) }
                        },
                    )
                    StormDsSeekBarPreferenceCard(
                        title = stringResource(R.string.aud_master),
                        valueText = "${(audioVolume * 100f).roundToInt().coerceIn(0, 200)}%",
                        value = (audioVolume * 100f).coerceIn(0f, 200f),
                        valueRange = 0f..200f,
                        formatValue = { "${it.roundToInt().coerceIn(0, 200)}%" },
                        enabled = !audioMuted,
                        onValueChangeFinished = { pct ->
                            val clamped = (pct / 100f).coerceIn(0f, 2.0f)
                            audioVolume = clamped
                            WindosPrefs.setMasterVolume(clamped)
                        },
                    )
                    val audioLatMs = WindosPrefs.audioLatencyMsState.intValue
                    val audioLatSummary = when (audioLatMs) {
                        6 -> stringResource(R.string.audio_latency_6ms)
                        12 -> stringResource(R.string.audio_latency_12ms)
                        else -> stringResource(R.string.aud_latency_ms_fmt, audioLatMs)
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.aud_latency_title),
                        summary = audioLatSummary,
                        onClick = {
                            scrollPosByPage[currentPageName] = pageScrollState.value
                            lastFocusedSettingKey = "audio_latency"
                            uiState.showAudioLatencyChoice = true
                        },
                    )
                    val panoLevel = WindosPrefs.audioStereoPanoramaState.intValue.coerceIn(0, 12)
                    val panoSummary = if (panoLevel == 0) {
                        stringResource(R.string.audio_stereo_panorama_off)
                    } else {
                        stringResource(R.string.audio_stereo_panorama_level, panoLevel)
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.audio_stereo_panorama_title),
                        summary = "$panoSummary - ${stringResource(R.string.audio_stereo_panorama_desc)}",
                        onClick = {
                            scrollPosByPage[currentPageName] = pageScrollState.value
                            lastFocusedSettingKey = "audio_stereo_panorama"
                            uiState.showAudioStereoPanoramaChoice = true
                        },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.aud_drc),
                        checked = audioDrc,
                        onCheckedChange = { enabled ->
                            audioDrc = enabled
                            prefs.edit().putBoolean("audio_drc", enabled).apply()
                        },
                    )
                }

                SettingsPage.CONTROLS -> {
                    WindosSettingsControlsPage(
                        uiState = uiState,
                        currentPageName = currentPageName,
                        pageScrollState = pageScrollState,
                        scrollPosByPage = scrollPosByPage,
                        onOpenLayoutEditor = onOpenLayoutEditor,
                        onOpenGamepadPage = { currentPageName = SettingsPage.GAMEPAD.name },
                        onLastFocusedChange = { lastFocusedSettingKey = it },
                    )
                }

                SettingsPage.GAMEPAD -> {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        PhysicalInputSetupContent(
                            activePort = activeInputPort,
                            onPortChange = onInputPortChange,
                            awaitingAction = awaitingAction,
                            onStartBind = onStartBindKey,
                            onCancelBind = onCancelBindKey,
                        )
                    }
                }

                SettingsPage.RETRO_ACHIEVEMENTS -> {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        RetroAchievementsSettingsContent()
                    }
                }

                SettingsPage.MULTIPLAYER -> {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        MultiplayerPanelContent(nativeHandle = 0L)
                    }
                }

                SettingsPage.LIBRARY -> {
                    WindosSettingsLibraryPage(
                        uiState = uiState,
                        colors = colors,
                        context = context,
                        prefs = prefs,
                        scope = scope,
                        onAddRomFolder = onAddRomFolder,
                    )
                }

                SettingsPage.SAVE_FILES -> {
                    val saveDirPath = remember { RomRepository.getSaveDir(context).absolutePath }
                    val periodicSummary = if (uiState.periodicSaveMin <= 0) {
                        stringResource(R.string.save_periodic_off)
                    } else {
                        stringResource(R.string.save_periodic_min_fmt, uiState.periodicSaveMin)
                    }
                    StormDsPreferenceCategory(stringResource(R.string.set_saves_title))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.save_directory_title),
                        summary = saveDirPath,
                        icon = Icons.Filled.Folder,
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.save_auto_exit_title),
                        summary = stringResource(R.string.save_auto_exit_summary),
                        checked = autoSaveOnExit,
                        icon = Icons.Filled.Save,
                        onCheckedChange = { enabled ->
                            autoSaveOnExit = enabled
                            prefs.edit().putBoolean("auto_save_state_on_exit", enabled).apply()
                            WindosPrefs.autoSaveOnExitState.value = enabled
                        },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.save_auto_load_title),
                        summary = if (raHardcore) {
                            stringResource(R.string.v820_auto_load_ra_hardcore_notice)
                        } else {
                            stringResource(R.string.save_auto_load_summary)
                        },
                        checked = autoLoadOnLaunch && !raHardcore,
                        enabled = !raHardcore,
                        icon = Icons.Filled.Save,
                        onCheckedChange = { enabled ->
                            autoLoadOnLaunch = enabled
                            prefs.edit().putBoolean("auto_load_state_on_launch", enabled).apply()
                            WindosPrefs.autoLoadOnLaunchState.value = enabled
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.save_periodic_title),
                        summary = periodicSummary,
                        icon = Icons.Filled.Save,
                        onClick = { uiState.showPeriodicSaveChoice = true },
                    )
                }

                SettingsPage.GENERAL -> {
                    val activeAccentPreset = ACCENT_PRESETS.firstOrNull { it.key == AppThemeManager.accentColorState.value }
                        ?: ACCENT_PRESETS.first()
                    val langDisplay = when (uiState.currentLangTag.lowercase(Locale.ROOT)) {
                        "en" -> "English"
                        "ru" -> "\u0420\u0443\u0441\u0441\u043A\u0438\u0439"
                        "de" -> "Deutsch"
                        "fr" -> "Fran\u00E7ais"
                        "es" -> "Espa\u00F1ol"
                        "it" -> "Italiano"
                        "pt-br" -> "Portugu\u00EAs (BR)"
                        "id" -> "Bahasa Indonesia"
                        "ja" -> "\u65E5\u672C\u8A9E"
                        "zh-hans" -> "\u7B80\u4F53\u4E2D\u6587"
                        "ko" -> "\uD55C\uAD6D\uC5B4"
                        "hi" -> "\u0939\u093F\u0928\u094D\u0926\u0940"
                        else -> stringResource(R.string.language_system)
                    }
                    StormDsPreferenceCategory(stringResource(R.string.set_general_title))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.themes_title),
                        summary = themeDisplayName,
                        onClick = { uiState.showThemeChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.accents_title),
                        summary = activeAccentPreset.localizedLabel(),
                        onClick = { uiState.showAccentChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.language_title),
                        summary = langDisplay,
                        icon = Icons.Filled.Language,
                        onClick = { uiState.showLanguageChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.app_orientation_title),
                        summary = "$orientationDisplayName \u2022 ${stringResource(R.string.app_orientation_summary)}",
                        icon = Icons.Filled.AspectRatio,
                        onClick = { uiState.showOrientationChoice = true },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.cat_app_system))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.export_backup),
                        summary = stringResource(R.string.export_backup_sub),
                        icon = Icons.Filled.Restore,
                        onClick = { onExportBackup() },
                    )
                }

                SettingsPage.ABOUT -> {
                    WindosSettingsAboutPage(
                        uiState = uiState,
                        cleanAppVer = cleanAppVer,
                        context = context,
                        prefs = prefs,
                        gfxTelemetry = gfxTelemetry,
                        vkSupported = vkSupported,
                        vkGpuName = vkGpuName,
                        updateStatus = updateStatus,
                        onRunManualUpdateCheck = runManualUpdateCheck,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        StormBottomBackBar(
            onBack = handleBack,
            backgroundColor = if (tvBgActive) Color.Transparent else colors.bg,
            showDivider = true,
            applyNavigationBarPadding = true,
        )
        }
    }

    uiState.skinDialogSystem?.let { sys ->
        UnifiedSkinBezelDialog(initialSystem = sys, initialSection = 0, onDismiss = { uiState.skinDialogSystem = null })
    }

    uiState.bezelDialogSystem?.let { sys ->
        UnifiedSkinBezelDialog(initialSystem = sys, initialSection = 1, onDismiss = { uiState.bezelDialogSystem = null })
    }

    if (uiState.showTvCalibrationDialog) {
        val tvResources = LocalResources.current
        StormTvCalibrationFullscreenDialog(
            initialMode = activeTvMode,
            backgroundEnabled = tvBgEnabled,
            onSelectMode = { mode -> WindosPrefs.setTvCalibrationMode(mode.id) },
            onToggleBackground = { enabled -> WindosPrefs.setTvCalibrationAsBackground(enabled) },
            onDismiss = { uiState.showTvCalibrationDialog = false },
            modeLabel = { mode -> localizedTvModeLabel(mode, tvResources) },
            titleText = stringResource(R.string.tv_calibration_title),
            backgroundToggleLabel = stringResource(R.string.tv_calibration_bg_toggle),
            hudHintText = stringResource(R.string.tv_calibration_hud_hint),
            closeLabel = stringResource(R.string.close),
        )
    }

    WindosSettingsDialogsHost(
        uiState = uiState,
        colors = colors,
        context = context,
        prefs = prefs,
        vkSupported = vkSupported,
        onImportShader = onImportShader,
        onAddRomFolder = onAddRomFolder,
        onOrientationChanged = onOrientationChanged,
    )

    val hostActivity = remember(context) { context.findComponentActivity() }
    val showProgModal = activeProgressVersion != null &&
        !sessionBackgrounded &&
        sessionDownloadState !is UpdateDownloadState.Idle

    if (showProgModal) {
        StormUpdateProgressDialog(
            version = activeProgressVersion ?: foundUpdate?.primary?.version.orEmpty(),
            downloadState = sessionDownloadState,
            onMoveToBackground = { StormUpdateSession.moveToBackground() },
            onCancelDownload = {
                StormUpdateSession.cancelDownload()
                activeProgressVersion = null
            },
            onInstallApk = { apk ->
                val act = hostActivity
                if (act != null) {
                    StormUpdateMirrorClient.installApkWithPermissionCheck(act, apk)
                } else {
                    StormUpdateMirrorClient.installApk(context, apk)
                }
            },
        )
    } else {
        foundUpdate?.let { res ->
            StormUpdateDialog(
                release = res.primary,
                stormRelease = res.stormRelease,
                githubRelease = res.githubRelease,
                preferredSource = uiState.updateSourcePref,
                downloadState = sessionDownloadState,
                onStartDownload = { selectedRel ->
                    activeProgressVersion = selectedRel.version
                    foundUpdate = null
                    StormUpdateSession.startDownload(context, res, selectedRel)
                },
                onInstallApk = { apk ->
                    val act = hostActivity
                    if (act != null) {
                        StormUpdateMirrorClient.installApkWithPermissionCheck(act, apk)
                    } else {
                        StormUpdateMirrorClient.installApk(context, apk)
                    }
                },
                onSkipVersion = {
                    prefs.edit().putString("skipped_update_version", res.primary.version).apply()
                    foundUpdate = null
                },
                onDismiss = { foundUpdate = null },
            )
        }
    }

    updateInfoDialog?.let { (infoMode, infoMsg) ->
        StormUpdateInfoDialog(
            mode = infoMode,
            message = infoMsg,
            onRetry = if (infoMode == StormUpdateInfoMode.ERROR) runManualUpdateCheck else null,
            onDismiss = { updateInfoDialog = null },
        )
    }
}

@Composable
private fun WindosSettingsSystemPage(
    uiState: WindosSettingsUiState,
    colors: com.stormwindos.emulator.ui.theme.WatermelonColors,
    context: android.content.Context,
    prefs: android.content.SharedPreferences,
    cleanAppVer: String,
    jitLabel: String,
    onPickOsDisk: (ConsoleSystem) -> Unit,
    onPickBiosFolder: () -> Unit,
) {
    val cyclesLabel = when (uiState.cyclesPref) {
        "max" -> stringResource(R.string.compiler_mode_max)
        "3000" -> "8086"
        "25000" -> "486"
        else -> stringResource(R.string.auto)
    }
    val cyclesDesc = stringResource(
        when (uiState.cyclesPref) {
            "max" -> R.string.cpu_timing_max_desc
            "3000" -> R.string.cpu_timing_8086_desc
            "25000" -> R.string.cpu_timing_486_desc
            else -> R.string.cpu_timing_auto_desc
        },
    )
    val compilerProfile = WindosPrefs.getEffectiveCompilerProfile()
    val compilerProfileDesc = stringResource(
        when (compilerProfile) {
            NativeCore.COMPILER_PROFILE_COMPATIBILITY -> R.string.compiler_profile_compatibility_desc
            NativeCore.COMPILER_PROFILE_BALANCED -> R.string.compiler_profile_balanced_desc
            NativeCore.COMPILER_PROFILE_PERFORMANCE -> R.string.compiler_profile_performance_desc
            NativeCore.COMPILER_PROFILE_ULTRA -> R.string.compiler_profile_ultra_desc
            else -> R.string.compiler_profile_auto_desc
        },
    )
    val recLabel = stringResource(if (WindosPrefs.isLowEndDevice) R.string.compiler_profile_balanced else R.string.compiler_profile_performance)
    val optLabel = stringResource(
        when (uiState.optProfile) {
            0 -> R.string.opt_lite
            1 -> R.string.opt_balanced
            3 -> R.string.opt_accuracy
            else -> R.string.opt_performance
        },
    )
    val deviceInfo = stringResource(R.string.opt_device_info_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb, recLabel)

    StormDsPreferenceCategory(
        title = stringResource(R.string.sys_engine_section),
        hintTitle = stringResource(R.string.compiler_dialog_title),
        hintMessage = stringResource(R.string.compiler_dialog_desc),
    )
    StormDsPreferenceCard(
        title = "STORM CORE $cleanAppVer",
        summary = stringResource(R.string.sys_core_arch_subtitle),
        icon = Icons.Filled.Memory,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_dosbox_cycles_title),
        summary = "$cyclesLabel \u2022 $cyclesDesc",
        icon = Icons.Filled.Speed,
        onClick = { uiState.showCpuTimingChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_compiler_section),
        summary = "$jitLabel \u2022 $compilerProfileDesc",
        icon = Icons.Filled.Speed,
        onClick = { uiState.showCompilerProfileChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_profile_title),
        summary = "$optLabel \u2022 $deviceInfo",
        icon = Icons.Filled.Memory,
        onClick = { uiState.showOptProfileChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sys_compiler_telemetry),
        checked = WindosPrefs.showCompilerTelemetryState.value,
        icon = Icons.Filled.Speed,
        onCheckedChange = { c ->
            WindosPrefs.showCompilerTelemetryState.value = c
            prefs.edit().putBoolean("show_compiler_telemetry", c).apply()
        },
    )

    val configuredDisksCount = OS_DISK_TARGETS.count { (osSystem, _) ->
        WindosPrefs.getOsDiskPathFor(osSystem).isNotBlank()
    }
    StormDsPreferenceCategory(
        "${stringResource(R.string.sys_os_disks_section)} (${stringResource(R.string.sys_os_disks_summary_fmt, configuredDisksCount)})",
    )
    OS_DISK_TARGETS.forEach { (osSystem, titleRes) ->
        val diskPath = WindosPrefs.getOsDiskPathFor(osSystem)
        val hasDisk = diskPath.isNotBlank()
        StormDsPreferenceCard(
            title = stringResource(titleRes),
            summary = if (hasDisk) "${File(diskPath).name} \u2022 ${stringResource(R.string.os_disk_ready)}" else stringResource(R.string.os_disk_not_selected),
            icon = Icons.Filled.Storage,
            onClick = { onPickOsDisk(osSystem) },
            trailing = if (hasDisk) {
                {
                    IconButton(onClick = { WindosPrefs.setOsDiskPathFor(osSystem, "") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.os_disk_clear),
                            tint = colors.red,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
    val customDir = WindosPrefs.customSystemBiosDirState.value
    val bundledMsxOk = remember { File(context.filesDir, "msx_system/Machines").isDirectory }
    StormDsPreferenceCard(
        title = stringResource(if (bundledMsxOk) R.string.sys_msx_bios_ready else R.string.sys_msx_bios_pending),
        icon = Icons.Filled.Storage,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_msx_bios_custom_title),
        summary = customDir.ifBlank { stringResource(R.string.sys_msx_bios_bundled_summary) },
        icon = Icons.Filled.Folder,
        onClick = onPickBiosFolder,
        trailing = if (customDir.isNotBlank()) {
            {
                IconButton(
                    onClick = {
                        WindosPrefs.customSystemBiosDirState.value = ""
                        prefs.edit().putString("custom_system_bios_dir", "").apply()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = stringResource(R.string.sys_msx_bios_reset),
                        tint = colors.red,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        } else {
            null
        },
    )

    StormDsPreferenceCategory(stringResource(R.string.sys_memory_rewind_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_run_ahead),
        summary = if (uiState.runAheadFrames == 0) stringResource(R.string.off_label) else "${uiState.runAheadFrames}",
        icon = Icons.Filled.Memory,
        onClick = { uiState.showRunAheadChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sys_rewind),
        summary = stringResource(R.string.sys_rewind_sub),
        checked = uiState.enableRewind,
        icon = Icons.Filled.Memory,
        onCheckedChange = { c ->
            uiState.enableRewind = c
            prefs.edit().putBoolean("enable_rewind", c).apply()
        },
    )
    StormDsSwitchPreferenceCard(
        title = "ADPF Thermal / Performance Hint",
        summary = "Android PerformanceHintManager frame pacing",
        checked = WindosPrefs.adpfEnabledState.value,
        icon = Icons.Filled.Speed,
        onCheckedChange = { c -> WindosPrefs.setAdpfEnabled(c) },
    )
    StormDsSwitchPreferenceCard(
        title = "Big-Core Affinity",
        summary = "Schedule emulation thread on Prime/Performance cores",
        checked = WindosPrefs.pinBigCoresState.value,
        icon = Icons.Filled.Memory,
        onCheckedChange = { c -> WindosPrefs.setPinBigCores(c) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sys_skip_bios),
        summary = stringResource(R.string.sys_skip_bios_sub),
        checked = uiState.skipBios,
        icon = Icons.Filled.Memory,
        onCheckedChange = { c ->
            uiState.skipBios = c
            WindosPrefs.setShowBootSplash(!c)
        },
    )
}

@Composable
private fun WindosSettingsVideoPage(
    uiState: WindosSettingsUiState,
    colors: com.stormwindos.emulator.ui.theme.WatermelonColors,
    context: android.content.Context,
    prefs: android.content.SharedPreferences,
    displayRefreshHz: Float,
    gfxTelemetry: com.stormwindos.emulator.vulkandriver.GraphicsTelemetry,
    librashaderReady: Boolean,
    shaderPresets: List<RetroArchShaderPreset>,
    vkSupported: Boolean,
    vkGpuName: String,
    currentPageName: String,
    pageScrollState: androidx.compose.foundation.ScrollState,
    scrollPosByPage: MutableMap<String, Int>,
    onImportShader: (ConsoleSystem) -> Unit,
    onLastFocusedChange: (String) -> Unit,
) {
    val rendererIdx = if (WindosPrefs.rendererBackendState.intValue == 2) 0 else 1
    val rendererName = if (rendererIdx == 0) "OpenGL" else "Vulkan"
    val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.0" }
    val gpuInfoLine = buildString {
        if (vkGpuName.isNotBlank()) append(vkGpuName).append(" \u2022 ")
        append(stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion))
        append(" \u2022 ")
        append(if (vkSupported) stringResource(R.string.vid_min_vk_fmt, vkVer) else stringResource(R.string.vid_vk_not_supported))
        if (gfxTelemetry.driverInfo.isNotBlank()) append(" \u2022 ").append(gfxTelemetry.driverInfo)
    }

    StormDsPreferenceCategory(stringResource(R.string.vid_renderer_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_renderer_title),
        summary = rendererName,
        onClick = { uiState.showRendererChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_gpu_info_title),
        summary = gpuInfoLine,
        icon = Icons.Filled.Videocam,
    )
    if (vkSupported || rendererIdx == 1) {
        val installedDrivers = WindosPrefs.installedVulkanDriversState.value
        val activeDriverPath = WindosPrefs.getActiveVulkanDriverPath()
        val activeDriverObj = activeDriverPath.takeIf { it.isNotBlank() }?.let { path ->
            com.stormwindos.emulator.vulkandriver.VulkanDriverMetaHelper.findInstalledDriverByPath(path, installedDrivers)
        }
        val activeDriverSub = if (activeDriverPath.isBlank()) {
            stringResource(R.string.vid_driver_active_system)
        } else {
            val name = activeDriverObj?.displayName ?: File(activeDriverPath).name
            stringResource(R.string.vid_driver_active_custom_fmt, name)
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.vk_mgr_title),
            summary = activeDriverSub,
            icon = Icons.Filled.Videocam,
            onClick = { uiState.showVulkanDriverSheet = true },
            trailing = if (activeDriverPath.isNotBlank()) {
                {
                    IconButton(
                        onClick = {
                            WindosPrefs.setActiveVulkanDriverId("")
                            VulkanDriverManager.setSystemDriver()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = stringResource(R.string.reset),
                            tint = colors.red,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sys_show_fps),
        checked = WindosPrefs.showFpsCounterState.value,
        icon = Icons.Filled.Speed,
        onCheckedChange = { c ->
            WindosPrefs.showFpsCounterState.value = c
            prefs.edit().putBoolean("show_fps_counter", c).apply()
        },
    )
    if (WindosPrefs.showFpsCounterState.value) {
        val fpsPosRes = listOf(
            R.string.fps_pos_top_left,
            R.string.fps_pos_top_right,
            R.string.fps_pos_bottom_left,
            R.string.fps_pos_bottom_right,
        )
        StormDsPreferenceCard(
            title = stringResource(R.string.fps_position_title),
            summary = stringResource(fpsPosRes[WindosPrefs.fpsCounterPositionState.intValue.coerceIn(0, 3)]),
            icon = Icons.Filled.Speed,
            onClick = { uiState.showFpsPositionChoice = true },
        )
    }
    StormDsPreferenceCategory(stringResource(R.string.skin_bezel_unified_title))
    StormDsPreferenceCard(
        title = stringResource(R.string.skin_bezel_unified_title),
        summary = stringResource(R.string.skin_bezel_unified_desc),
        onClick = {
            scrollPosByPage[currentPageName] = pageScrollState.value
            onLastFocusedChange("skin_bezel_unified")
            uiState.skinDialogSystem = uiState.shaderTabSystem
        },
    )
    StormDsPreferenceCategory(stringResource(R.string.tv_calibration_title))
    StormDsPreferenceCard(
        title = stringResource(R.string.tv_calibration_title),
        summary = stringResource(R.string.tv_calibration_desc),
        onClick = {
            scrollPosByPage[currentPageName] = pageScrollState.value
            onLastFocusedChange("tv_calibration")
            uiState.showTvCalibrationDialog = true
        },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.tv_calibration_bg_toggle),
        summary = stringResource(R.string.tv_calibration_bg_desc),
        checked = WindosPrefs.tvCalibrationAsBackgroundState.value,
        onCheckedChange = { c -> WindosPrefs.setTvCalibrationAsBackground(c) },
    )

    val resScale = WindosPrefs.resolutionScaleState.intValue
    StormDsPreferenceCategory(stringResource(R.string.vid_scale))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_scale),
        summary = "${resScale}x",
        icon = Icons.Filled.GridView,
        onClick = { uiState.showResScaleChoice = true },
    )

    val fsrMode = WindosPrefs.fsrModeState.intValue
    val fsrQ = WindosPrefs.fsrQualityState.intValue
    val rcas = WindosPrefs.rcasSharpnessState.value
    val tabProfile = WindosPrefs.getOverlayProfile(uiState.shaderTabSystem)
    val clearTabSlangp: () -> Unit = {
        WindosPrefs.saveOverlayProfile(uiState.shaderTabSystem, tabProfile.copy(retroArchShaderPath = ""))
        runCatching { NativeCore.nativeSetRetroArchShader("") }
    }
    val interlock = computeVideoInterlockState(
        activeSlangpPath = tabProfile.retroArchShaderPath,
        effectiveFilter = tabProfile.shaderOverlay,
        fsrMode = fsrMode,
        isVulkan = rendererIdx == 1,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = fsrQ,
        fsrSharpness = rcas,
    )
    val fsrModeLabel = when (fsrMode) {
        1 -> stringResource(R.string.filter_fsr1)
        2 -> stringResource(R.string.filter_fsr3)
        else -> stringResource(R.string.off_label)
    }
    val fsrModeDesc = stringResource(
        when (fsrMode) {
            1 -> R.string.vid_fsr_mode_1_desc
            2 -> R.string.vid_fsr_mode_3_desc
            else -> R.string.vid_fsr_mode_off_desc
        },
    )
    val fsrQualities = listOf(
        Triple(0, R.string.vid_fsr_q_native, R.string.vid_fsr_q_native_desc),
        Triple(1, R.string.vid_fsr_q_super, R.string.vid_fsr_q_super_desc),
        Triple(2, R.string.vid_fsr_q_quality, R.string.vid_fsr_q_quality_desc),
        Triple(3, R.string.vid_fsr_q_balanced, R.string.vid_fsr_q_balanced_desc),
        Triple(4, R.string.vid_fsr_q_performance, R.string.vid_fsr_q_performance_desc),
        Triple(5, R.string.vid_fsr_q_ultra_perf, R.string.vid_fsr_q_ultra_perf_desc),
    )
    val curQ = fsrQualities.getOrElse(fsrQ.coerceIn(0, 5)) { fsrQualities[1] }

    StormDsPreferenceCategory(
        title = stringResource(R.string.vid_fsr_section),
        hintTitle = stringResource(R.string.vid_fsr_section),
        hintMessage = stringResource(R.string.vid_fsr_mode_1_desc),
    )
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        VideoInterlockBanner(
            state = interlock,
            onClearSlangp = clearTabSlangp,
            onSwitchToBalanced = { applyBalancedCompilerProfile(context) },
        )
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_fsr_section),
        summary = "$fsrModeLabel \u2022 $fsrModeDesc",
        icon = Icons.Filled.GridView,
        onClick = { uiState.showFsrModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_fsr_quality),
        summary = "${stringResource(curQ.second)} - ${stringResource(curQ.third)}",
        icon = Icons.Filled.GridView,
        enabled = !interlock.fsrParamsLocked,
        onClick = { uiState.showFsrQualityChoice = true },
    )
    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.vid_fsr_sharpness),
        valueText = "${(rcas * 100f).roundToInt().coerceIn(0, 100)}%",
        value = (rcas * 100f).coerceIn(0f, 100f),
        valueRange = 0f..100f,
        formatValue = { "${it.roundToInt().coerceIn(0, 100)}%" },
        icon = Icons.Filled.GridView,
        enabled = !interlock.fsrParamsLocked,
        onValueChangeFinished = { pct ->
            val clamped = (pct / 100f).coerceIn(0f, 1f)
            WindosPrefs.rcasSharpnessState.value = clamped
            prefs.edit().putFloat("rcas_sharpness", clamped).apply()
        },
    )

    val depthMode = WindosPrefs.depth3dModeState.intValue
    val depthStrength = WindosPrefs.depth3dStrengthState.value
    val depthModeResList = listOf(
        R.string.vid_depth3d_mode_off,
        R.string.vid_depth3d_mode_gyro,
        R.string.vid_depth3d_mode_anaglyph,
        R.string.vid_depth3d_mode_sbs,
    )
    StormDsPreferenceCategory(stringResource(R.string.vid_depth3d_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_depth3d_mode_title),
        summary = stringResource(depthModeResList[depthMode.coerceIn(0, 3)]),
        icon = Icons.Filled.GridView,
        onClick = { uiState.showDepth3dModeChoice = true },
    )
    if (depthMode != 0) {
        StormDsPreferenceCard(
            title = stringResource(R.string.vid_depth3d_strength_title),
            summary = "${(depthStrength * 100f).roundToInt()}%",
            icon = Icons.Filled.GridView,
            onClick = { uiState.showDepth3dStrengthChoice = true },
        )
    }

    val vfx1Mode = WindosPrefs.vfx1VrModeState.intValue.coerceIn(0, 2)
    val vfx1ModeLabel = when (vfx1Mode) {
        1 -> stringResource(R.string.vid_depth3d_mode_sbs)
        2 -> stringResource(R.string.vid_depth3d_mode_anaglyph)
        else -> stringResource(R.string.off_label)
    }
    StormDsPreferenceCategory(stringResource(R.string.vid_vfx1_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_vfx1_vr_mode),
        summary = "$vfx1ModeLabel \u2022 ${stringResource(R.string.vid_vfx1_vr_mode_sub)}",
        icon = Icons.Filled.Visibility,
        onClick = { uiState.showVfx1VrChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.vid_vfx1_head_tracking),
        summary = stringResource(R.string.vid_vfx1_head_tracking_sub),
        checked = WindosPrefs.vfx1HeadTrackingState.value,
        icon = Icons.Filled.Visibility,
        onCheckedChange = { enabled -> WindosPrefs.setVfx1HeadTracking(enabled) },
    )

    StormDsPreferenceCategory(stringResource(R.string.vid_phosphor_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_phosphor_title),
        summary = localizedPhosphorLabel(WindosPrefs.monitorPhosphorState.value),
        onClick = { uiState.showPhosphorChoice = true },
    )

    StormDsPreferenceCategory(stringResource(R.string.vid_shaders))
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        StormPlatformDropdown(
            selectedSystem = uiState.shaderTabSystem,
            onSelect = { uiState.shaderTabSystem = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_import_shader),
        summary = stringResource(if (librashaderReady) R.string.set_librashader_active else R.string.set_librashader_fallback),
        icon = Icons.Filled.AutoFixHigh,
        onClick = { onImportShader(uiState.shaderTabSystem) },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.shader_editor_title),
        summary = stringResource(R.string.shader_editor_settings_sub),
        icon = Icons.Filled.AutoFixHigh,
        onClick = { uiState.shaderEditorSystem = uiState.shaderTabSystem },
    )
    val activeShaderPath = WindosPrefs.getOverlayProfile(uiState.shaderTabSystem).retroArchShaderPath
    val activePreset = shaderPresets.firstOrNull { it.path == activeShaderPath }
    StormDsPreferenceCard(
        title = stringResource(R.string.video_shader_catalog_title),
        summary = "${activePreset?.localizedName() ?: stringResource(R.string.off_label)} (${shaderPresets.size})",
        icon = Icons.Filled.AutoAwesome,
        onClick = { uiState.showShaderPresetChoice = true },
    )
}

@Composable
private fun WindosSettingsControlsPage(
    uiState: WindosSettingsUiState,
    currentPageName: String,
    pageScrollState: androidx.compose.foundation.ScrollState,
    scrollPosByPage: MutableMap<String, Int>,
    onOpenLayoutEditor: (ConsoleSystem) -> Unit,
    onOpenGamepadPage: () -> Unit,
    onLastFocusedChange: (String) -> Unit,
) {
    StormDsPreferenceCategory(stringResource(R.string.ctrl_per_system_section))
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        StormPlatformDropdown(
            selectedSystem = uiState.controlsSystemTab,
            onSelect = { uiState.controlsSystemTab = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val ov = WindosPrefs.getOverlayProfile(uiState.controlsSystemTab)
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_screen_fmt, uiState.controlsSystemTab.label),
        summary = if (ov.portraitScreen.useCustom || ov.landscapeScreen.useCustom) stringResource(R.string.screen_preset_custom) else stringResource(R.string.auto),
        icon = Icons.Filled.AspectRatio,
        onClick = { onOpenLayoutEditor(uiState.controlsSystemTab) },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.skin_bezel_unified_title),
        summary = stringResource(R.string.skin_bezel_unified_desc),
        onClick = {
            scrollPosByPage[currentPageName] = pageScrollState.value
            onLastFocusedChange("skin_bezel_unified")
            uiState.skinDialogSystem = uiState.controlsSystemTab
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_overlay_fmt, uiState.controlsSystemTab.label),
        summary = ButtonThemeManager.resolve(ov.buttonStyle).localizedLabel(),
        icon = Icons.Filled.Gamepad,
        onClick = { uiState.overlayDialogSystem = uiState.controlsSystemTab },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_direct_touch_mouse),
        summary = stringResource(R.string.ctrl_direct_touch_mouse_sub),
        checked = ov.directTouchMouse,
        icon = Icons.Filled.Gamepad,
        onCheckedChange = { c ->
            WindosPrefs.saveOverlayProfile(uiState.controlsSystemTab, ov.copy(directTouchMouse = c))
        },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_touch_controls),
        summary = stringResource(R.string.ctrl_touch_controls_sub),
        checked = WindosPrefs.showTouchControlsState.value,
        icon = Icons.Filled.Gamepad,
        onCheckedChange = { c -> WindosPrefs.setShowTouchControls(c) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_hide_touch_gamepad),
        summary = stringResource(R.string.ctrl_hide_touch_gamepad_sub),
        checked = WindosPrefs.hideTouchOnGamepadState.value,
        icon = Icons.Filled.Gamepad,
        onCheckedChange = { c -> WindosPrefs.setHideTouchOnGamepad(c) },
    )
    if (WindosPrefs.hideTouchOnGamepadState.value) {
        StormDsSwitchPreferenceCard(
            title = stringResource(R.string.ctrl_keep_hotkeys_gamepad),
            summary = stringResource(R.string.ctrl_keep_hotkeys_gamepad_sub),
            checked = WindosPrefs.keepHotkeysOnGamepadState.value,
            icon = Icons.Filled.Gamepad,
            onCheckedChange = { c -> WindosPrefs.setKeepHotkeysOnGamepad(c) },
        )
    }
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_screen_view_lock),
        summary = stringResource(R.string.ctrl_screen_view_lock_sub),
        checked = WindosPrefs.screenViewLockedState.value,
        icon = Icons.Filled.AspectRatio,
        onCheckedChange = { c -> WindosPrefs.setScreenViewLocked(c) },
    )

    val ffHold = WindosPrefs.fastForwardModeState.value.equals("hold", ignoreCase = true)
    StormDsPreferenceCategory(stringResource(R.string.ctrl_fast_forward_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_fast_forward_section),
        summary = stringResource(if (ffHold) R.string.ctrl_ff_mode_hold else R.string.ctrl_ff_mode_toggle),
        icon = Icons.Filled.Speed,
        onClick = { uiState.showFfModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.key_ff),
        summary = formatSpeedPresetLabel(WindosPrefs.fastForwardMultiplierState.value, stringResource(R.string.ff_speed_unlimited)),
        icon = Icons.Filled.Speed,
        onClick = { uiState.showFfSpeedChoice = true },
    )
    val rwSpeed = WindosPrefs.rewindSpeedState.value
    StormDsPreferenceCard(
        title = stringResource(R.string.rewind_speed_title),
        summary = "${formatRewindSpeedLabel(rwSpeed)} \u2022 ${stringResource(R.string.rewind_speed_sub)}",
        icon = Icons.Filled.Speed,
        enabled = uiState.enableRewind,
        onClick = { uiState.showRewindSpeedChoice = true },
    )

    StormDsPreferenceCategory(stringResource(R.string.ctrl_gamepad))
    StormDsPreferenceCard(
        title = "${stringResource(R.string.ctrl_gamepad)} - P1",
        summary = stringResource(R.string.ctrl_gamepad_sub),
        icon = Icons.Filled.Gamepad,
        onClick = { onOpenGamepadPage() },
    )
    StormDsPreferenceCard(
        title = "${stringResource(R.string.ctrl_gamepad)} - P2",
        summary = stringResource(R.string.ctrl_gamepad_sub),
        icon = Icons.Filled.Gamepad,
        onClick = { onOpenGamepadPage() },
    )
}

@Composable
private fun WindosSettingsLibraryPage(
    uiState: WindosSettingsUiState,
    colors: com.stormwindos.emulator.ui.theme.WatermelonColors,
    context: android.content.Context,
    prefs: android.content.SharedPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    onAddRomFolder: (Uri?) -> Unit,
) {
    val romFolders = WindosPrefs.romFoldersState.value
    StormDsPreferenceCategory(stringResource(R.string.rom_folders_section))
    if (romFolders.isEmpty()) {
        StormDsPreferenceCard(
            title = stringResource(R.string.rom_folders_empty),
            icon = Icons.Filled.Folder,
        )
    } else {
        val internalLabel = stringResource(R.string.set_storage_internal)
        val sdLabel = stringResource(R.string.set_storage_sd)
        romFolders.forEach { folderPath ->
            val (folderTitle, folderSubtitle) = remember(folderPath, internalLabel, sdLabel) {
                formatFolderLabel(folderPath, internalLabel, sdLabel)
            }
            StormDsPreferenceCard(
                title = folderTitle,
                summary = folderSubtitle,
                icon = Icons.Filled.Folder,
                trailing = {
                    IconButton(
                        onClick = {
                            if (folderPath.startsWith("content://")) {
                                runCatching {
                                    context.contentResolver.releasePersistableUriPermission(
                                        Uri.parse(folderPath),
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                                    )
                                }
                            }
                            WindosPrefs.setRomFolders(romFolders.filterNot { it == folderPath })
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.remove_rom_folder),
                            tint = colors.red,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        }
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.add_rom_folder),
        summary = stringResource(R.string.rom_folders_count_fmt, romFolders.size),
        icon = Icons.Filled.CreateNewFolder,
        onClick = { onAddRomFolder(null) },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.storage_volumes_title),
        summary = stringResource(R.string.storage_volumes_sub),
        icon = Icons.Filled.Storage,
        onClick = { uiState.showStorageVolumesDialog = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sgw_direct_play_title),
        summary = stringResource(R.string.sgw_direct_play_sub),
        checked = WindosPrefs.sgwDirectPlayEnabledState.value,
        icon = Icons.Filled.Folder,
        onCheckedChange = { enabled -> WindosPrefs.setSgwDirectPlayEnabled(enabled) },
    )

    StormDsPreferenceCategory(stringResource(R.string.rom_card_style_title))
    StormDsPreferenceCard(
        title = stringResource(R.string.rom_card_style_title),
        summary = localizedCardStyleLabel(WindosPrefs.cardStyleState.value),
        onClick = { uiState.showCardStyleChoice = true },
    )

    StormDsPreferenceCategory(stringResource(R.string.sec_badges))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.badge_show_platform),
        summary = stringResource(R.string.toggle_platform_badge),
        checked = WindosPrefs.showPlatformBadgeState.value,
        icon = Icons.Filled.Folder,
        onCheckedChange = { WindosPrefs.setShowPlatformBadge(it) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.badge_show_region),
        summary = stringResource(R.string.toggle_region_badge),
        checked = WindosPrefs.showRegionBadgeState.value,
        icon = Icons.Filled.Folder,
        onCheckedChange = { WindosPrefs.setShowRegionBadge(it) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.badge_show_hardware),
        summary = stringResource(R.string.badge_show_hardware_sub),
        checked = WindosPrefs.showHardwareBadgeState.value,
        icon = Icons.Filled.Folder,
        onCheckedChange = { WindosPrefs.setShowHardwareBadge(it) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.badge_show_ra),
        summary = stringResource(R.string.toggle_ra_badge),
        checked = WindosPrefs.showRaBadgeState.value,
        icon = Icons.Filled.EmojiEvents,
        onCheckedChange = { WindosPrefs.setShowRaBadge(it) },
    )

    StormDsPreferenceCategory(stringResource(R.string.sec_covers))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_libretro_covers),
        summary = stringResource(R.string.toggle_libretro_covers_sub),
        checked = uiState.enableLibretroCovers,
        icon = Icons.Filled.Image,
        onCheckedChange = { enabled ->
            uiState.enableLibretroCovers = enabled
            prefs.edit().putBoolean("enable_libretro_covers", enabled).apply()
        },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_ra_covers),
        summary = stringResource(R.string.toggle_ra_covers_sub),
        checked = uiState.enableRaCovers,
        icon = Icons.Filled.EmojiEvents,
        onCheckedChange = { enabled ->
            uiState.enableRaCovers = enabled
            prefs.edit().putBoolean("enable_ra_covers", enabled).apply()
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.clear_cover_cache),
        summary = stringResource(R.string.clear_cover_cache_sub),
        icon = Icons.Filled.Delete,
        iconTint = colors.red,
        onClick = {
            scope.launch {
                val deleted = withContext(Dispatchers.IO) { BoxArtRepository.clearAllCachedCovers(context) }
                Toast.makeText(context, context.getString(R.string.toast_covers_cleared, deleted), Toast.LENGTH_SHORT).show()
            }
        },
    )
}

@Composable
private fun WindosSettingsAboutPage(
    uiState: WindosSettingsUiState,
    cleanAppVer: String,
    context: android.content.Context,
    prefs: android.content.SharedPreferences,
    gfxTelemetry: com.stormwindos.emulator.vulkandriver.GraphicsTelemetry,
    vkSupported: Boolean,
    vkGpuName: String,
    updateStatus: String?,
    onRunManualUpdateCheck: () -> Unit,
) {
    val cleanCoreVer = runCatching { NativeCore.nativeVersion() }
        .getOrDefault(cleanAppVer)
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .ifBlank { cleanAppVer }
    val memSummary = remember(context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val availGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)
        val totalGb = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
        String.format(Locale.US, "%.1f / %.1f GB", availGb, totalGb)
    }
    val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.0" }
    val glesApiInfo = stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion)
    val vkApiInfo = if (vkSupported) {
        stringResource(R.string.vid_min_vk_fmt, vkVer)
    } else {
        stringResource(R.string.vid_vk_not_supported)
    }
    val diagPreview = "${Build.MANUFACTURER} ${Build.MODEL} \u2022 Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) \u2022 RAM: $memSummary \u2022 $glesApiInfo \u2022 $vkApiInfo"

    StormDsPreferenceCategory("STORM WINDOS")
    StormDsPreferenceCard(
        title = "STORM WINDOS $cleanAppVer",
        summary = "${stringResource(R.string.about_core_engines_subtitle)}\n${stringResource(R.string.set_android_ver_fmt, Build.VERSION.RELEASE, Build.VERSION.SDK_INT)} \u2022 ${stringResource(R.string.set_abi_ram_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb)} \u2022 ${stringResource(R.string.set_core_ver_fmt, cleanCoreVer)}",
        icon = Icons.Filled.Info,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.v780_about_copy_diagnostics_title),
        summary = diagPreview,
        icon = Icons.Filled.ContentCopy,
        onClick = {
            val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.takeIf { !it.isNullOrBlank() } ?: Build.HARDWARE
            } else {
                Build.HARDWARE
            }
            val storagePath = context.getExternalFilesDir(null)?.absolutePath ?: context.filesDir.absolutePath
            val diagnosticsText = buildString {
                appendLine("STORM WINDOS $cleanAppVer")
                appendLine("Core: $cleanCoreVer")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
                appendLine("SoC: $soc (Hardware: ${Build.HARDWARE})")
                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("ABI: ${WindosPrefs.detectedPrimaryAbi} (Supported: ${Build.SUPPORTED_ABIS.joinToString(", ")})")
                appendLine("RAM: $memSummary")
                appendLine("GPU: ${vkGpuName.ifBlank { "Unknown" }}")
                appendLine(glesApiInfo)
                appendLine(vkApiInfo)
                appendLine("Storage: $storagePath")
            }.trimEnd()
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("STORM WINDOS Diagnostics", diagnosticsText))
            Toast.makeText(context, context.getString(R.string.v780_about_copy_diagnostics_success), Toast.LENGTH_SHORT).show()
        },
    )

    val updateSourceLabel = when (uiState.updateSourcePref) {
        "storm" -> "STORM GAMES WORLD"
        "github" -> "GitHub"
        else -> stringResource(R.string.update_source_auto)
    }
    StormDsPreferenceCategory(stringResource(R.string.pref_cat_updates))
    StormDsPreferenceCard(
        title = stringResource(R.string.check_updates),
        summary = updateStatus ?: stringResource(R.string.check_updates_summary),
        icon = Icons.Filled.Refresh,
        onClick = { onRunManualUpdateCheck() },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.auto_check_updates),
        summary = stringResource(R.string.auto_check_updates_summary),
        checked = uiState.autoCheckUpdates,
        icon = Icons.Filled.Refresh,
        onCheckedChange = { c ->
            uiState.autoCheckUpdates = c
            prefs.edit().putBoolean("auto_check_updates", c).apply()
        },
    )
    if (uiState.autoCheckUpdates) {
        StormDsPreferenceCard(
            title = stringResource(R.string.update_channel_title),
            summary = stringResource(R.string.update_channel_stable),
            icon = Icons.Filled.Info,
        )
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.update_source_default),
        summary = updateSourceLabel,
        icon = Icons.Filled.Settings,
        onClick = { uiState.showUpdateSourceChoice = true },
    )

    StormDsPreferenceCategory(stringResource(R.string.about_legal_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.about_credits_libraries_title),
        summary = stringResource(R.string.about_credits_libraries_sub),
        icon = Icons.Filled.LibraryBooks,
        onClick = { uiState.showCreditsDialog = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_privacy_policy),
        summary = stringResource(R.string.about_privacy_policy_sub),
        icon = Icons.Filled.Info,
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_WINDOS/blob/main/PRIVACY_POLICY.md")))
            }
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_third_party_licenses),
        summary = stringResource(R.string.about_third_party_licenses_sub),
        icon = Icons.Filled.Info,
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_WINDOS/blob/main/THIRD_PARTY_LICENSES.md")))
            }
        },
    )
}

@Composable
private fun WindosSettingsDialogsHost(
    uiState: WindosSettingsUiState,
    colors: com.stormwindos.emulator.ui.theme.WatermelonColors,
    context: android.content.Context,
    prefs: android.content.SharedPreferences,
    vkSupported: Boolean,
    onImportShader: (ConsoleSystem) -> Unit,
    onAddRomFolder: (Uri?) -> Unit,
    onOrientationChanged: (AppOrientation) -> Unit,
) {
    if (uiState.showAudioLatencyChoice) {
        val latencies = listOf(6, 12, 24, 48, 64, 96)
        val curLat = WindosPrefs.audioLatencyMsState.intValue
        val selIdx = latencies.indexOf(curLat).let { if (it >= 0) it else 3 }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_latency_title),
            icon = Icons.Filled.GraphicEq,
            options = latencies.map { ms ->
                val lbl = when (ms) {
                    6 -> stringResource(R.string.audio_latency_6ms)
                    12 -> stringResource(R.string.audio_latency_12ms)
                    else -> stringResource(R.string.aud_latency_ms_fmt, ms)
                }
                StormChoiceOption(title = lbl)
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = latencies.getOrElse(idx) { 48 }
                WindosPrefs.setAudioLatencyMs(chosen)
                runCatching { NativeCore.nativeAudioSetLatencyMs(chosen) }
            },
            onDismiss = { uiState.showAudioLatencyChoice = false },
        )
    }

    if (uiState.showAudioStereoPanoramaChoice) {
        val levels = (0..12).toList()
        val curPano = WindosPrefs.audioStereoPanoramaState.intValue.coerceIn(0, 12)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.audio_stereo_panorama_title),
            subtitle = stringResource(R.string.audio_stereo_panorama_desc),
            icon = Icons.Filled.GraphicEq,
            options = levels.map { lvl ->
                val lbl = if (lvl == 0) {
                    stringResource(R.string.audio_stereo_panorama_off)
                } else {
                    stringResource(R.string.audio_stereo_panorama_level, lvl)
                }
                StormChoiceOption(title = lbl)
            },
            selectedIndex = curPano,
            onSelect = { idx ->
                val chosen = levels.getOrElse(idx) { 0 }
                WindosPrefs.setAudioStereoPanorama(chosen)
                runCatching { NativeCore.nativeAudioSetStereoPanorama(chosen) }
            },
            onDismiss = { uiState.showAudioStereoPanoramaChoice = false },
        )
    }

    uiState.shaderEditorSystem?.let { sys ->
        RetroArchShaderEditorDialog(
            initialSystem = sys,
            onApplied = { _, _ -> /* preset updated */ },
            onDismiss = { uiState.shaderEditorSystem = null },
        )
    }

    uiState.overlayDialogSystem?.let { sys ->
        OverlayPickerDialog(initialSystem = sys, onDismiss = { uiState.overlayDialogSystem = null })
    }

    if (uiState.showVulkanDriverSheet) {
        VulkanDriverManagerSheet(onDismiss = { uiState.showVulkanDriverSheet = false })
    }

    if (uiState.showShaderPresetChoice) {
        val activeProf = WindosPrefs.getOverlayProfile(uiState.shaderTabSystem)
        StormShaderGalleryDialog(
            initialBuiltInFilter = activeProf.shaderOverlay,
            initialPresetPath = activeProf.retroArchShaderPath,
            includeBuiltinFilters = true,
            onImportShaderFile = { onImportShader(uiState.shaderTabSystem) },
            onApply = { builtInMode, presetPath, _ ->
                if (builtInMode != null) {
                    val prof = WindosPrefs.getOverlayProfile(uiState.shaderTabSystem)
                    WindosPrefs.saveOverlayProfile(uiState.shaderTabSystem, prof.copy(shaderOverlay = builtInMode, retroArchShaderPath = ""))
                    runCatching { NativeCore.nativeSetRetroArchShader("") }
                } else {
                    val prof = WindosPrefs.getOverlayProfile(uiState.shaderTabSystem)
                    WindosPrefs.saveOverlayProfile(uiState.shaderTabSystem, prof.copy(retroArchShaderPath = presetPath))
                    runCatching { NativeCore.nativeSetRetroArchShader(presetPath) }
                }
                uiState.showShaderPresetChoice = false
            },
            onDismiss = { uiState.showShaderPresetChoice = false },
        )
    }

    if (uiState.showRendererChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_renderer_title),
            icon = Icons.Filled.Tv,
            options = listOf(
                StormChoiceOption(title = "OpenGL", enabled = true),
                StormChoiceOption(title = "Vulkan", enabled = vkSupported),
            ),
            selectedIndex = if (WindosPrefs.rendererBackendState.intValue == 2) 0 else 1,
            onSelect = { idx -> WindosPrefs.setRendererBackend(if (idx == 0) 2 else 1) },
            onDismiss = { uiState.showRendererChoice = false },
        )
    }

    if (uiState.showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.GridView,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_native), subtitle = stringResource(R.string.vid_fsr_q_native_desc)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_super), subtitle = stringResource(R.string.vid_fsr_q_super_desc)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_quality), subtitle = stringResource(R.string.vid_fsr_q_quality_desc)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_balanced), subtitle = stringResource(R.string.vid_fsr_q_balanced_desc)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_performance), subtitle = stringResource(R.string.vid_fsr_q_performance_desc)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_ultra_perf), subtitle = stringResource(R.string.vid_fsr_q_ultra_perf_desc)),
            ),
            selectedIndex = WindosPrefs.fsrQualityState.intValue.coerceIn(0, 5),
            onSelect = { idx ->
                WindosPrefs.fsrQualityState.intValue = idx
                prefs.edit().putInt("fsr_quality", idx).apply()
            },
            onDismiss = { uiState.showFsrQualityChoice = false },
        )
    }

    if (uiState.showDepth3dModeChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            icon = Icons.Filled.GridView,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_off)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_gyro)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_anaglyph)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_sbs)),
            ),
            selectedIndex = WindosPrefs.depth3dModeState.intValue.coerceIn(0, 3),
            onSelect = { idx ->
                WindosPrefs.depth3dModeState.intValue = idx
                prefs.edit().putInt("depth_3d_mode", idx).apply()
            },
            onDismiss = { uiState.showDepth3dModeChoice = false },
        )
    }

    if (uiState.showDepth3dStrengthChoice) {
        val strengths = listOf(0.25f, 0.50f, 0.75f, 1.0f)
        val selIdx = strengths.indexOfFirst { kotlin.math.abs(it - WindosPrefs.depth3dStrengthState.value) < 0.08f }.let { if (it >= 0) it else 1 }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_strength_title),
            icon = Icons.Filled.GridView,
            options = strengths.map { pct -> StormChoiceOption(title = "${(pct * 100f).roundToInt()}%") },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = strengths.getOrElse(idx) { 0.5f }
                WindosPrefs.depth3dStrengthState.value = chosen
                prefs.edit().putFloat("depth_3d_strength", chosen).apply()
            },
            onDismiss = { uiState.showDepth3dStrengthChoice = false },
        )
    }

    if (uiState.showVfx1VrChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_vfx1_vr_mode),
            subtitle = stringResource(R.string.vid_vfx1_vr_mode_sub),
            icon = Icons.Filled.Visibility,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.off_label)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_sbs)),
                StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_anaglyph)),
            ),
            selectedIndex = WindosPrefs.vfx1VrModeState.intValue.coerceIn(0, 2),
            onSelect = { idx -> WindosPrefs.setVfx1VrMode(idx) },
            onDismiss = { uiState.showVfx1VrChoice = false },
        )
    }

    if (uiState.showPhosphorChoice) {
        val currentKey = WindosPrefs.monitorPhosphorState.value
        val selIdx = PHOSPHOR_PROFILES.indexOfFirst { it.first.equals(currentKey, ignoreCase = true) }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_phosphor_title),
            icon = Icons.Filled.Tv,
            options = PHOSPHOR_PROFILES.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                PHOSPHOR_PROFILES.getOrNull(idx)?.let { (key, _) -> WindosPrefs.setMonitorPhosphor(key) }
            },
            onDismiss = { uiState.showPhosphorChoice = false },
        )
    }

    if (uiState.showPeriodicSaveChoice) {
        val intervals = listOf(0, 1, 3, 5, 10, 15)
        val selIdx = intervals.indexOf(uiState.periodicSaveMin).coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.save_periodic_title),
            icon = Icons.Filled.Save,
            options = intervals.map { m ->
                StormChoiceOption(
                    title = if (m <= 0) stringResource(R.string.save_periodic_off) else stringResource(R.string.save_periodic_min_fmt, m)
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = intervals.getOrElse(idx) { 0 }
                uiState.periodicSaveMin = chosen
                prefs.edit().putInt("periodic_auto_save_interval_minutes", chosen).apply()
                WindosPrefs.periodicAutoSaveMinState.intValue = chosen
            },
            onDismiss = { uiState.showPeriodicSaveChoice = false },
        )
    }

    if (uiState.showCpuTimingChoice) {
        val cycleItems = listOf(
            Triple("auto", R.string.auto, R.string.cpu_timing_auto_desc),
            Triple("max", R.string.compiler_mode_max, R.string.cpu_timing_max_desc),
            Triple("3000", null, R.string.cpu_timing_8086_desc),
            Triple("25000", null, R.string.cpu_timing_486_desc),
        )
        val selIdx = cycleItems.indexOfFirst { it.first == uiState.cyclesPref }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_dosbox_cycles_title),
            icon = Icons.Filled.Speed,
            options = cycleItems.map { (key, titleRes, descRes) ->
                val lbl = if (titleRes != null) stringResource(titleRes) else if (key == "3000") "8086" else "486"
                StormChoiceOption(title = lbl, subtitle = stringResource(descRes))
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = cycleItems.getOrNull(idx)?.first ?: "auto"
                uiState.cyclesPref = chosen
                prefs.edit().putString("dosbox_pure_cycles", chosen).apply()
            },
            onDismiss = { uiState.showCpuTimingChoice = false },
        )
    }

    if (uiState.showCompilerProfileChoice) {
        val profileItems = listOf(
            Triple(NativeCore.COMPILER_PROFILE_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
            Triple(NativeCore.COMPILER_PROFILE_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
            Triple(NativeCore.COMPILER_PROFILE_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
            Triple(NativeCore.COMPILER_PROFILE_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
            Triple(NativeCore.COMPILER_PROFILE_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
        )
        val curProfile = WindosPrefs.getEffectiveCompilerProfile()
        val selIdx = profileItems.indexOfFirst { it.first == curProfile }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_compiler_section),
            icon = Icons.Filled.Speed,
            options = profileItems.map { (_, tRes, dRes) ->
                StormChoiceOption(title = stringResource(tRes), subtitle = stringResource(dRes))
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                profileItems.getOrNull(idx)?.first?.let { WindosPrefs.setStormCompilerProfile(it) }
            },
            onDismiss = { uiState.showCompilerProfileChoice = false },
        )
    }

    if (uiState.showOptProfileChoice) {
        val optItems = listOf(
            Triple(0, R.string.opt_lite, R.string.opt_lite_desc),
            Triple(1, R.string.opt_balanced, R.string.opt_balanced_desc),
            Triple(2, R.string.opt_performance, R.string.opt_performance_desc),
            Triple(3, R.string.opt_accuracy, R.string.opt_accuracy_desc),
        )
        val selIdx = optItems.indexOfFirst { it.first == uiState.optProfile }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_profile_title),
            icon = Icons.Filled.Memory,
            options = optItems.map { (_, tRes, dRes) ->
                StormChoiceOption(title = stringResource(tRes), subtitle = stringResource(dRes))
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = optItems.getOrNull(idx)?.first ?: 2
                uiState.optProfile = chosen
                prefs.edit().putInt("optimization_profile", chosen).apply()
            },
            onDismiss = { uiState.showOptProfileChoice = false },
        )
    }

    if (uiState.showRunAheadChoice) {
        val frames = listOf(0, 1, 2, 3)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_run_ahead),
            icon = Icons.Filled.Memory,
            options = frames.map { f ->
                StormChoiceOption(title = if (f == 0) stringResource(R.string.off_label) else "$f")
            },
            selectedIndex = frames.indexOf(uiState.runAheadFrames).coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = frames.getOrElse(idx) { 0 }
                uiState.runAheadFrames = chosen
                prefs.edit().putInt("run_ahead_frames", chosen).apply()
                WindosPrefs.runAheadFramesState.intValue = chosen
            },
            onDismiss = { uiState.showRunAheadChoice = false },
        )
    }

    if (uiState.showRewindSpeedChoice) {
        val rwSpeed = WindosPrefs.rewindSpeedState.value
        val selIdx = RewindSpeedStepper.PRESETS.indexOfFirst { abs(rwSpeed - it) < 0.08f }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rewind_speed_title),
            subtitle = stringResource(R.string.rewind_speed_sub),
            icon = Icons.Filled.Speed,
            options = RewindSpeedStepper.PRESETS.map { spd ->
                StormChoiceOption(title = formatRewindSpeedLabel(spd))
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                RewindSpeedStepper.PRESETS.getOrNull(idx)?.let { WindosPrefs.setRewindSpeed(it) }
            },
            onDismiss = { uiState.showRewindSpeedChoice = false },
        )
    }

    if (uiState.showResScaleChoice) {
        val scales = listOf(1, 2, 3, 4)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_scale),
            icon = Icons.Filled.GridView,
            options = scales.map { StormChoiceOption(title = "${it}x") },
            selectedIndex = scales.indexOf(WindosPrefs.resolutionScaleState.intValue).coerceAtLeast(0),
            onSelect = { idx -> scales.getOrNull(idx)?.let { WindosPrefs.setResolutionScale(it) } },
            onDismiss = { uiState.showResScaleChoice = false },
        )
    }

    if (uiState.showFsrModeChoice) {
        val isMaxCompiler = WindosPrefs.getEffectiveCompilerMode() == NativeCore.COMPILER_ULTRA
        val fsrModes = listOf(
            Triple(0, R.string.off_label, R.string.vid_fsr_mode_off_desc),
            Triple(1, R.string.filter_fsr1, R.string.vid_fsr_mode_1_desc),
            Triple(2, R.string.filter_fsr3, R.string.vid_fsr_mode_3_desc),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_section),
            icon = Icons.Filled.GridView,
            options = fsrModes.map { (m, tRes, dRes) ->
                StormChoiceOption(
                    title = stringResource(tRes),
                    subtitle = stringResource(dRes),
                    enabled = !(m == 2 && isMaxCompiler),
                )
            },
            selectedIndex = fsrModes.indexOfFirst { it.first == WindosPrefs.fsrModeState.intValue }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = fsrModes.getOrNull(idx)?.first ?: 0
                WindosPrefs.fsrModeState.intValue = chosen
                prefs.edit().putInt("fsr_mode", chosen).apply()
            },
            onDismiss = { uiState.showFsrModeChoice = false },
        )
    }

    if (uiState.showFfModeChoice) {
        val ffHold = WindosPrefs.fastForwardModeState.value.equals("hold", ignoreCase = true)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.ctrl_fast_forward_section),
            icon = Icons.Filled.Speed,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.ctrl_ff_mode_hold)),
                StormChoiceOption(title = stringResource(R.string.ctrl_ff_mode_toggle)),
            ),
            selectedIndex = if (ffHold) 0 else 1,
            onSelect = { idx -> WindosPrefs.setFastForwardMode(if (idx == 0) "hold" else "toggle") },
            onDismiss = { uiState.showFfModeChoice = false },
        )
    }

    if (uiState.showFfSpeedChoice) {
        val speeds = STORM_FF_SPEED_PRESETS
        val unlimitedLabel = stringResource(R.string.ff_speed_unlimited)
        val selIdx = findClosestSpeedPresetIndex(WindosPrefs.fastForwardMultiplierState.value, speeds)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.key_ff),
            icon = Icons.Filled.Speed,
            options = speeds.map { StormChoiceOption(title = formatSpeedPresetLabel(it, unlimitedLabel)) },
            selectedIndex = selIdx,
            onSelect = { idx -> speeds.getOrNull(idx)?.let { WindosPrefs.setFastForwardMultiplier(it) } },
            onDismiss = { uiState.showFfSpeedChoice = false },
        )
    }

    if (uiState.showCardStyleChoice) {
        val cur = WindosPrefs.cardStyleState.value
        val selIdx = CARD_STYLE_OPTIONS.indexOfFirst { it.first.equals(cur, ignoreCase = true) }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_card_style_title),
            icon = Icons.Filled.Palette,
            options = CARD_STYLE_OPTIONS.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                CARD_STYLE_OPTIONS.getOrNull(idx)?.let { (styleKey, _) ->
                    WindosPrefs.setCardStyle(styleKey)
                    AppThemeManager.updateCardStyle(context, styleKey)
                }
            },
            onDismiss = { uiState.showCardStyleChoice = false },
        )
    }

    if (uiState.showThemeChoice) {
        val cur = AppThemeManager.themeState.value
        StormSettingsChoiceDialog(
            title = stringResource(R.string.themes_title),
            icon = Icons.Filled.Palette,
            options = Theme.entries.map { t ->
                StormChoiceOption(title = if (t == Theme.SYSTEM) stringResource(R.string.theme_system_option) else t.displayName)
            },
            selectedIndex = Theme.entries.indexOf(cur).coerceAtLeast(0),
            onSelect = { idx ->
                Theme.entries.getOrNull(idx)?.let { AppThemeManager.updateTheme(context, it) }
            },
            onDismiss = { uiState.showThemeChoice = false },
        )
    }

    if (uiState.showAccentChoice) {
        val curKey = AppThemeManager.accentColorState.value
        val selIdx = ACCENT_PRESETS.indexOfFirst { it.key == curKey }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.accents_title),
            icon = Icons.Filled.Palette,
            options = ACCENT_PRESETS.map { preset ->
                StormChoiceOption(
                    title = preset.localizedLabel(),
                    swatchColor = preset.previewColor,
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                ACCENT_PRESETS.getOrNull(idx)?.let { AppThemeManager.updateAccent(context, it.key) }
            },
            onDismiss = { uiState.showAccentChoice = false },
        )
    }

    if (uiState.showLanguageChoice) {
        val langs = listOf(
            "" to stringResource(R.string.language_system),
            "en" to "English",
            "ru" to "\u0420\u0443\u0441\u0441\u043A\u0438\u0439",
            "de" to "Deutsch",
            "fr" to "Fran\u00E7ais",
            "es" to "Espa\u00F1ol",
            "it" to "Italiano",
            "pt-BR" to "Portugu\u00EAs (BR)",
            "id" to "Bahasa Indonesia",
            "ja" to "\u65E5\u672C\u8A9E",
            "zh-Hans" to "\u7B80\u4F53\u4E2D\u6587",
            "ko" to "\uD55C\uAD6D\uC5B4",
            "hi" to "\u0939\u093F\u0928\u094D\u0926\u0940",
        )
        val selIdx = langs.indexOfFirst { it.first.equals(uiState.currentLangTag, ignoreCase = true) }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.language_title),
            icon = Icons.Filled.Language,
            options = langs.map { (_, lbl) -> StormChoiceOption(title = lbl) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                langs.getOrNull(idx)?.let { (tag, _) ->
                    uiState.currentLangTag = tag
                    WindosPrefs.setAppLanguageTag(tag)
                }
            },
            onDismiss = { uiState.showLanguageChoice = false },
        )
    }

    if (uiState.showOrientationChoice) {
        val orientationOptions = listOf(
            AppOrientation.AUTO to stringResource(R.string.app_orientation_auto),
            AppOrientation.PORTRAIT to stringResource(R.string.app_orientation_portrait),
            AppOrientation.LANDSCAPE to stringResource(R.string.app_orientation_landscape),
        )
        val selIdx = orientationOptions.indexOfFirst { it.first == uiState.currentOrientation }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.app_orientation_title),
            subtitle = stringResource(R.string.app_orientation_summary),
            icon = Icons.Filled.AspectRatio,
            options = orientationOptions.map { (_, lbl) -> StormChoiceOption(title = lbl) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                orientationOptions.getOrNull(idx)?.let { (option, _) ->
                    uiState.currentOrientation = option
                    onOrientationChanged(option)
                }
            },
            onDismiss = { uiState.showOrientationChoice = false },
        )
    }

    if (uiState.showFpsPositionChoice) {
        val selIdx = WindosPrefs.fpsCounterPositionState.intValue.coerceIn(0, 3)
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.fps_pos_top_left)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_top_right)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_bottom_left)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_bottom_right)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.fps_position_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> WindosPrefs.setFpsCounterPosition(idx) },
            onDismiss = { uiState.showFpsPositionChoice = false },
        )
    }

    if (uiState.showUpdateSourceChoice) {
        val sources = listOf(
            "auto" to stringResource(R.string.update_source_auto),
            "storm" to "STORM GAMES WORLD",
            "github" to "GitHub",
        )
        val selIdx = sources.indexOfFirst { it.first == uiState.updateSourcePref }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.update_source_default),
            icon = Icons.Filled.Settings,
            options = sources.map { (_, lbl) -> StormChoiceOption(title = lbl) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                sources.getOrNull(idx)?.let { (key, _) ->
                    uiState.updateSourcePref = key
                    prefs.edit().putString("update_source_pref", key).apply()
                }
            },
            onDismiss = { uiState.showUpdateSourceChoice = false },
        )
    }

    if (uiState.showCreditsDialog) {
        StormModalDialog(
            onDismissRequest = { uiState.showCreditsDialog = false },
            showBottomBackButton = true,
            maxWidth = 480.dp,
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
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.LibraryBooks, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                        Text(
                            text = stringResource(R.string.about_credits_libraries_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    WatermelonRowSeparator()
                    val creditLines = listOf(
                        "- DOSBox-Pure (DOS / Windows 3x & 9x / PCjr / VIS Runtime)",
                        "- blueMSX (MSX / MSX2 / MSX2+ / Turbo R / SpectraVideo)",
                        "- Bochs x86 Hardware Simulation Components",
                        "- Khronos Vulkan, OpenGL ES 3.2 & SPIR-V",
                        "- Mesa Freedreno / Turnip & libadrenotools (bylaws)",
                        "- librashader (SnowflakePowered) & Libretro Slang Shaders",
                        "- AMD FidelityFX FSR 1 / FSR 3 & RCAS",
                        "- Google Oboe (AAudio / OpenSL ES Low-Latency Audio)",
                        "- rcheevos (RetroAchievements) & Libretro Thumbnails",
                        "- Jetpack Compose, Material, AndroidX & Coil",
                        "- Kotlin Coroutines, Serialization & OkHttp",
                    )
                    creditLines.forEach { entry ->
                        Text(
                            text = entry,
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.green)
                            .clickable { uiState.showCreditsDialog = false }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.ok),
                            color = Color(0xFF05060A),
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }

    if (uiState.showStorageVolumesDialog) {
        val volumes = remember { RemovableStorageHelper.listStorageVolumes(context) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.storage_volumes_title),
            subtitle = stringResource(R.string.storage_volumes_sub),
            icon = Icons.Filled.Storage,
            options = volumes.map { vol ->
                val kindTag = when (vol.kind) {
                    StorageVolumeKind.INTERNAL -> stringResource(R.string.set_storage_internal)
                    StorageVolumeKind.MICRO_SD -> stringResource(R.string.set_storage_sd)
                    StorageVolumeKind.USB_OTG -> "USB OTG"
                }
                StormChoiceOption(
                    title = "${vol.label} ($kindTag)",
                    subtitle = vol.path ?: vol.rootTreeUri?.toString(),
                )
            },
            selectedIndex = -1,
            onSelect = { idx ->
                val chosen = volumes.getOrNull(idx) ?: return@StormSettingsChoiceDialog
                onAddRomFolder(chosen.rootTreeUri)
            },
            onDismiss = { uiState.showStorageVolumesDialog = false },
        )
    }
}


// Unified STORM DS preference cards and dialogs are provided by WatermelonComponents.kt.

private fun libraryLiveSubSummarySafe(raw: String): String = raw

private fun localizedTvModeLabel(mode: TvCalibrationMode, resources: android.content.res.Resources): String {
    val resId = when (mode) {
        TvCalibrationMode.OFF -> R.string.tv_mode_off
        TvCalibrationMode.WHITE_SNOW -> R.string.tv_mode_white_snow
        TvCalibrationMode.UEIT -> R.string.tv_mode_ueit
        TvCalibrationMode.TIT_0249 -> R.string.tv_mode_tit_0249
        TvCalibrationMode.SMPTE -> R.string.tv_mode_smpte
        TvCalibrationMode.PM5544 -> R.string.tv_mode_pm5544
        TvCalibrationMode.EBU -> R.string.tv_mode_ebu
        TvCalibrationMode.FUBK -> R.string.tv_mode_fubk
        TvCalibrationMode.INDIAN_HEAD -> R.string.tv_mode_indian_head
    }
    return resources.getString(resId)
}

private fun formatFolderLabel(
    rawPath: String,
    internalLabel: String,
    sdLabel: String,
): Pair<String, String> {
    if (!rawPath.startsWith("content://")) {
        val f = File(rawPath)
        return (f.name.ifBlank { rawPath }) to rawPath
    }
    val decoded = Uri.decode(rawPath)
    val afterTree = decoded.substringAfter("/tree/", decoded).substringBefore("/document/")
    val colonIdx = afterTree.indexOf(':')
    if (colonIdx >= 0) {
        val volume = afterTree.substring(0, colonIdx)
        val relPath = afterTree.substring(colonIdx + 1).trim('/')
        val storageLabel = if (volume.equals("primary", ignoreCase = true)) internalLabel else sdLabel
        if (relPath.isEmpty()) return storageLabel to storageLabel
        val segments = relPath.split('/').filter { it.isNotBlank() }
        val title = segments.lastOrNull() ?: storageLabel
        val fullPath = (listOf(storageLabel) + segments).joinToString(" / ")
        return title to fullPath
    }
    val fallback = afterTree.substringAfterLast('/').ifBlank { decoded }
    return fallback to afterTree
}