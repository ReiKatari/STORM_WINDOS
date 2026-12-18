package com.stormwindos.emulator.ui.settings

import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.focusGroup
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
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import com.stormwindos.emulator.ui.common.StormHomeCategoryCard
import com.stormwindos.emulator.ui.common.StormPlatformDropdown
import com.stormwindos.emulator.ui.emulator.RewindSpeedStepper
import com.stormwindos.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryDialog
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPreferenceCardRow
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.WatermelonCard
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.WatermelonSectionLabel
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.MultiplayerPanelContent
import com.stormwindos.emulator.ui.emulator.bezel.BezelPickerDialog
import com.stormwindos.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormwindos.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormwindos.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormwindos.emulator.ui.emulator.shader.RetroArchShaderEditorDialog
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.ra.RetroAchievementsSettingsContent
import com.stormwindos.emulator.ui.theme.ACCENT_PRESETS
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.Theme
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.findComponentActivity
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
    val pageContentFocus = remember { FocusRequester() }
    val pageScrollState = rememberScrollState()
    val settingsView = LocalView.current
    val settingsCtx = LocalContext.current
    val settingsIsTv = remember(settingsCtx) { (((settingsCtx.getSystemService(android.content.Context.UI_MODE_SERVICE) as? android.app.UiModeManager)?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION) || settingsCtx.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)) }
    LaunchedEffect(currentPageName, settingsIsTv) {
        runCatching { pageScrollState.scrollTo(0) }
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

    var controlsSystemTab by remember { mutableStateOf(ConsoleSystem.MS_DOS) }
    var shaderTabSystem by remember { mutableStateOf(ConsoleSystem.MS_DOS) }
    var skinDialogSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var bezelDialogSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var shaderEditorSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var overlayDialogSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var showVulkanDriverSheet by remember { mutableStateOf(false) }
    var showRendererChoice by remember { mutableStateOf(false) }
    var showShaderPresetChoice by remember { mutableStateOf(false) }
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showDepth3dStrengthChoice by remember { mutableStateOf(false) }
    var showVfx1VrChoice by remember { mutableStateOf(false) }
    var showPhosphorChoice by remember { mutableStateOf(false) }
    var showPeriodicSaveChoice by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }
    var showStorageVolumesDialog by remember { mutableStateOf(false) }

    // Live reactive preferences for dynamic HOME summaries & pages
    var audioMuted by remember { mutableStateOf(prefs.getBoolean("audio_muted", false)) }
    var audioVolume by remember { mutableFloatStateOf(prefs.getInt("audio_volume", 100).coerceIn(0, 100) / 100f) }
    var audioDrc by remember { mutableStateOf(prefs.getBoolean("audio_drc", true)) }
    var autoSaveOnExit by remember { mutableStateOf(prefs.getBoolean("auto_save_state_on_exit", false)) }
    var autoLoadOnLaunch by remember { mutableStateOf(prefs.getBoolean("auto_load_state_on_launch", false)) }
    var periodicSaveMin by remember { mutableIntStateOf(prefs.getInt("periodic_auto_save_interval_minutes", 0)) }
    var enableLibretroCovers by remember { mutableStateOf(prefs.getBoolean("enable_libretro_covers", true)) }
    var enableRaCovers by remember { mutableStateOf(prefs.getBoolean("enable_ra_covers", true)) }
    var currentLangTag by remember { mutableStateOf(WindosPrefs.getAppLanguageTag()) }
    var currentOrientation by remember {
        mutableStateOf(AppOrientation.fromPrefValue(prefs.getString("app_orientation", AppOrientation.AUTO.prefValue)))
    }

    var updateSourcePref by remember { mutableStateOf(prefs.getString("update_source_pref", "auto") ?: "auto") }
    var updateChannel by remember { mutableStateOf("stable") }
    var autoCheckUpdates by remember { mutableStateOf(prefs.getBoolean("auto_check_updates", true)) }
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
                    preferredSource = updateSourcePref,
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

    LaunchedEffect(Unit) {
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
        if (periodicSaveMin > 0) add(intervalTxt)
        if (isEmpty()) add(standardSaveTxt)
    }.joinToString(" \u2022 ")

    val activeTheme = AppThemeManager.themeState.value
    val themeDisplayName = if (activeTheme == Theme.SYSTEM) stringResource(R.string.theme_system_option) else activeTheme.displayName
    val orientationDisplayName = when (currentOrientation) {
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
            keywords = "audio sound soundblaster adlib psg mute volume drc звук громкость отключение звука микшер",
            icon = Icons.Filled.GraphicEq,
            page = SettingsPage.AUDIO,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        // Unified STORM DS Settings Header with Search + Return-to-Game toolbar button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(pageIcon, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                }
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
                .focusRequester(pageContentFocus).focusGroup().verticalScroll(pageScrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            if (searchOpen && searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase(Locale.ROOT)
                val matches = searchItems.filter { item ->
                    item.title.lowercase(Locale.ROOT).contains(q) ||
                        item.subtitle.lowercase(Locale.ROOT).contains(q) ||
                        item.keywords.lowercase(Locale.ROOT).contains(q)
                }
                WatermelonSectionLabel(stringResource(R.string.settings_search_title))
                if (matches.isEmpty()) {
                    WatermelonCard {
                        Text(
                            text = stringResource(R.string.settings_search_empty),
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 13.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        matches.forEach { item ->
                            WatermelonCard {
                                SettingsNavRow(item.icon, item.title, item.subtitle) {
                                    searchOpen = false
                                    searchQuery = ""
                                    currentPageName = item.page.name
                                }
                            }
                        }
                    }
                }
            } else when (currentPage) {
                SettingsPage.HOME -> {
                    // Quick Search pill on HOME matching STORM DS
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
                            .clickable { searchOpen = true }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_search_hint),
                            color = colors.text3,
                            fontFamily = Manrope,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isTabletTwoCol = maxWidth >= 600.dp
                        val renderHomeCategory: @Composable (
                            catTitle: String,
                            entries: List<Triple<ImageVector, String, Pair<String, () -> Unit>>>,
                        ) -> Unit = { catTitle, entries ->
                            WatermelonSectionLabel(catTitle)
                            if (isTabletTwoCol) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    entries.chunked(2).forEach { pair ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            pair.forEach { (ic, ttl, subClick) ->
                                                Box(modifier = Modifier.weight(1f)) {
                                                    StormHomeCategoryCard(
                                                        title = ttl,
                                                        summary = subClick.first,
                                                        icon = ic,
                                                        onClick = subClick.second,
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    entries.forEach { (ic, ttl, subClick) ->
                                        StormHomeCategoryCard(
                                            title = ttl,
                                            summary = subClick.first,
                                            icon = ic,
                                            onClick = subClick.second,
                                        )
                                    }
                                }
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            renderHomeCategory(
                                stringResource(R.string.cat_emulation_hardware),
                                listOf(
                                    Triple(Icons.Filled.Memory, stringResource(R.string.set_system_title), systemLiveSummary to { currentPageName = SettingsPage.SYSTEM.name }),
                                    Triple(Icons.Filled.Videocam, stringResource(R.string.set_video_title), videoLiveSummary to { currentPageName = SettingsPage.VIDEO.name }),
                                    Triple(Icons.Filled.GraphicEq, stringResource(R.string.set_audio_title), audioLiveSummary to { currentPageName = SettingsPage.AUDIO.name }),
                                    Triple(Icons.Filled.Gamepad, stringResource(R.string.set_controls_title), controlsLiveSummary to { currentPageName = SettingsPage.CONTROLS.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_features_tools),
                                listOf(
                                    Triple(Icons.Filled.EmojiEvents, stringResource(R.string.set_ra_title), raLiveSummary to { currentPageName = SettingsPage.RETRO_ACHIEVEMENTS.name }),
                                    Triple(Icons.Filled.Cable, stringResource(R.string.set_multiplayer_title), mpLiveSummary to { currentPageName = SettingsPage.MULTIPLAYER.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_library_data),
                                listOf(
                                    Triple(Icons.Filled.Folder, stringResource(R.string.set_library_title), libraryLiveSummary to { currentPageName = SettingsPage.LIBRARY.name }),
                                    Triple(Icons.Filled.Save, stringResource(R.string.set_saves_title), savesLiveSummary to { currentPageName = SettingsPage.SAVE_FILES.name }),
                                ),
                            )
                            renderHomeCategory(
                                stringResource(R.string.cat_app_system),
                                listOf(
                                    Triple(Icons.Filled.Palette, stringResource(R.string.set_general_title), generalLiveSummary to { currentPageName = SettingsPage.GENERAL.name }),
                                    Triple(Icons.Filled.Info, stringResource(R.string.set_about_title), aboutLiveSummary to { currentPageName = SettingsPage.ABOUT.name }),
                                ),
                            )
                        }
                    }
                }

                SettingsPage.SYSTEM -> {
                    // 1. Engine (STORM CORE & STORM COMPILER)
                    WatermelonSectionLabel(stringResource(R.string.sys_engine_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Unified STORM CORE active architecture card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "STORM CORE $cleanAppVer",
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.greenDim)
                                            .border(0.8.dp, colors.green.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "10",
                                            color = colors.green,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(R.string.sys_core_arch_subtitle),
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                )
                            }

                            var cyclesPref by remember { mutableStateOf(prefs.getString("dosbox_pure_cycles", "auto") ?: "auto") }
                            Text(
                                text = stringResource(R.string.sys_dosbox_cycles_title),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "auto" to stringResource(R.string.auto),
                                    "max" to stringResource(R.string.compiler_mode_max),
                                    "3000" to "8086",
                                    "25000" to "486",
                                ).forEach { (valStr, lbl) ->
                                    GridSelectChip(lbl, cyclesPref == valStr, Modifier.weight(1f)) {
                                        cyclesPref = valStr
                                        prefs.edit().putString("dosbox_pure_cycles", valStr).apply()
                                    }
                                }
                            }
                            Text(
                                text = stringResource(
                                    when (cyclesPref) {
                                        "max" -> R.string.cpu_timing_max_desc
                                        "3000" -> R.string.cpu_timing_8086_desc
                                        "25000" -> R.string.cpu_timing_486_desc
                                        else -> R.string.cpu_timing_auto_desc
                                    },
                                ),
                                color = colors.text2,
                                fontSize = 11.5.sp,
                            )

                            WatermelonRowSeparator()

                            // Unified 5-profile STORM COMPILER selector (Auto / Compatibility / Balanced / Performance / Ultra)
                            val compilerProfile = WindosPrefs.getEffectiveCompilerProfile()
                            Text(
                                text = stringResource(R.string.sys_compiler_section),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            val profileOptions = listOf(
                                NativeCore.COMPILER_PROFILE_AUTO to stringResource(R.string.compiler_profile_auto),
                                NativeCore.COMPILER_PROFILE_COMPATIBILITY to stringResource(R.string.compiler_profile_compatibility),
                                NativeCore.COMPILER_PROFILE_BALANCED to stringResource(R.string.compiler_profile_balanced),
                                NativeCore.COMPILER_PROFILE_PERFORMANCE to stringResource(R.string.compiler_profile_performance),
                                NativeCore.COMPILER_PROFILE_ULTRA to stringResource(R.string.compiler_profile_ultra),
                            )
                            profileOptions.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (id, lbl) ->
                                        GridSelectChip(lbl, compilerProfile == id, Modifier.weight(1f)) {
                                            WindosPrefs.setStormCompilerProfile(id)
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            Text(
                                text = stringResource(
                                    when (compilerProfile) {
                                        NativeCore.COMPILER_PROFILE_COMPATIBILITY -> R.string.compiler_profile_compatibility_desc
                                        NativeCore.COMPILER_PROFILE_BALANCED -> R.string.compiler_profile_balanced_desc
                                        NativeCore.COMPILER_PROFILE_PERFORMANCE -> R.string.compiler_profile_performance_desc
                                        NativeCore.COMPILER_PROFILE_ULTRA -> R.string.compiler_profile_ultra_desc
                                        else -> R.string.compiler_profile_auto_desc
                                    },
                                ),
                                color = colors.text2,
                                fontSize = 11.5.sp,
                            )

                            // Optimization Profile
                            val recLabel = stringResource(if (WindosPrefs.isLowEndDevice) R.string.compiler_profile_balanced else R.string.compiler_profile_performance)
                            Text(
                                text = stringResource(R.string.opt_profile_title),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.opt_device_info_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb, recLabel),
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                            var optProfile by remember {
                                mutableIntStateOf(prefs.getInt("optimization_profile", if (WindosPrefs.isLowEndDevice) 1 else 2))
                            }
                            listOf(
                                0 to stringResource(R.string.opt_lite),
                                1 to stringResource(R.string.opt_balanced),
                                2 to stringResource(R.string.opt_performance),
                                3 to stringResource(R.string.opt_accuracy),
                            ).chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (id, lbl) ->
                                        GridSelectChip(lbl, optProfile == id, Modifier.weight(1f)) {
                                            optProfile = id
                                            prefs.edit().putInt("optimization_profile", id).apply()
                                        }
                                    }
                                }
                            }
                            Text(
                                text = stringResource(
                                    when (optProfile) {
                                        0 -> R.string.opt_lite_desc
                                        1 -> R.string.opt_balanced_desc
                                        3 -> R.string.opt_accuracy_desc
                                        else -> R.string.opt_performance_desc
                                    },
                                ),
                                color = colors.text2,
                                fontSize = 11.5.sp,
                            )

                            SettingsSwitchRow(stringResource(R.string.sys_compiler_telemetry), WindosPrefs.showCompilerTelemetryState.value) { c ->
                                WindosPrefs.showCompilerTelemetryState.value = c
                                prefs.edit().putBoolean("show_compiler_telemetry", c).apply()
                            }
                        }
                    }

                    // 2. OS Disk Images & BIOS (compact expandable group)
                    var osDisksExpanded by rememberSaveable { mutableStateOf(false) }
                    val configuredDisksCount = OS_DISK_TARGETS.count { (osSystem, _) ->
                        WindosPrefs.getOsDiskPathFor(osSystem).isNotBlank()
                    }
                    WatermelonSectionLabel(stringResource(R.string.sys_os_disks_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { osDisksExpanded = !osDisksExpanded }
                                    .padding(vertical = 4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.green.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Storage, contentDescription = null, tint = colors.green, modifier = Modifier.size(19.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.sys_os_disks_section),
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = stringResource(R.string.sys_os_disks_summary_fmt, configuredDisksCount),
                                        color = colors.text2,
                                        fontSize = 11.5.sp,
                                    )
                                }
                                Icon(
                                    imageVector = if (osDisksExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = colors.text2,
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            AnimatedVisibility(visible = osDisksExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    WatermelonRowSeparator()
                                    OS_DISK_TARGETS.forEachIndexed { idx, (osSystem, titleRes) ->
                                        if (idx > 0) WatermelonRowSeparator()
                                        OsDiskPickerCard(
                                            title = stringResource(titleRes),
                                            path = WindosPrefs.getOsDiskPathFor(osSystem),
                                            onPick = { onPickOsDisk(osSystem) },
                                            onClear = { WindosPrefs.setOsDiskPathFor(osSystem, "") },
                                        )
                                    }

                                    WatermelonRowSeparator()
                                    val customDir = WindosPrefs.customSystemBiosDirState.value
                                    val bundledMsxOk = remember { File(context.filesDir, "msx_system/Machines").isDirectory }
                                    Text(
                                        text = stringResource(if (bundledMsxOk) R.string.sys_msx_bios_ready else R.string.sys_msx_bios_pending),
                                        color = colors.green,
                                        fontFamily = WatermelonMono,
                                        fontSize = 11.sp,
                                    )
                                    StormPreferenceCardRow(
                                        title = stringResource(R.string.sys_msx_bios_custom_title),
                                        summary = customDir.ifBlank { stringResource(R.string.sys_msx_bios_bundled_summary) },
                                        leadingIcon = Icons.Filled.Folder,
                                        onClick = onPickBiosFolder,
                                    )
                                    if (customDir.isNotBlank()) {
                                        GridSelectChip(stringResource(R.string.sys_msx_bios_reset), false, Modifier.fillMaxWidth()) {
                                            WindosPrefs.customSystemBiosDirState.value = ""
                                            prefs.edit().putString("custom_system_bios_dir", "").apply()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Memory & Storage / Run-Ahead / Rewind
                    WatermelonSectionLabel(stringResource(R.string.sys_memory_rewind_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            var runAheadFrames by remember { mutableIntStateOf(prefs.getInt("run_ahead_frames", 0).coerceIn(0, 3)) }
                            Text(
                                text = stringResource(R.string.sys_run_ahead),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    0 to stringResource(R.string.off_label),
                                    1 to "1",
                                    2 to "2",
                                    3 to "3",
                                ).forEach { (frames, lbl) ->
                                    GridSelectChip(lbl, runAheadFrames == frames, Modifier.weight(1f)) {
                                        runAheadFrames = frames
                                        prefs.edit().putInt("run_ahead_frames", frames).apply()
                                    }
                                }
                            }

                            WatermelonRowSeparator()
                            var enableRewind by remember { mutableStateOf(prefs.getBoolean("enable_rewind", true)) }
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.sys_rewind),
                                subtitle = stringResource(R.string.sys_rewind_sub),
                                checked = enableRewind,
                                horizontalPad = 0.dp,
                            ) { c ->
                                enableRewind = c
                                prefs.edit().putBoolean("enable_rewind", c).apply()
                            }

                            if (enableRewind) {
                                val rwSpeed = WindosPrefs.rewindSpeedState.value
                                Text(
                                    text = stringResource(R.string.rewind_speed_title),
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.rewind_speed_sub),
                                    color = colors.text2,
                                    fontSize = 11.sp,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    RewindSpeedStepper.PRESETS.forEach { spd ->
                                        val selected = abs(rwSpeed - spd) < 0.08f
                                        GridSelectChip(formatRewindSpeedLabel(spd), selected, Modifier.weight(1f)) {
                                            WindosPrefs.setRewindSpeed(spd)
                                        }
                                    }
                                }
                            }

                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = "ADPF Thermal / Performance Hint",
                                subtitle = "Android PerformanceHintManager frame pacing",
                                checked = WindosPrefs.adpfEnabledState.value,
                                horizontalPad = 0.dp,
                            ) { c ->
                                WindosPrefs.setAdpfEnabled(c)
                            }
                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = "Big-Core Affinity",
                                subtitle = "Schedule emulation thread on Prime/Performance cores",
                                checked = WindosPrefs.pinBigCoresState.value,
                                horizontalPad = 0.dp,
                            ) { c ->
                                WindosPrefs.setPinBigCores(c)
                            }

                            WatermelonRowSeparator()
                            var skipBios by remember { mutableStateOf(prefs.getBoolean("skip_bios", true)) }
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.sys_skip_bios),
                                subtitle = stringResource(R.string.sys_skip_bios_sub),
                                checked = skipBios,
                                horizontalPad = 0.dp,
                            ) { c ->
                                skipBios = c
                                WindosPrefs.setShowBootSplash(!c)
                            }
                        }
                    }
                }

                SettingsPage.VIDEO -> {
                    val rendererIdx = if (WindosPrefs.rendererBackendState.intValue == 2) 0 else 1
                    val rendererOptions = listOf(
                        StormChoiceOption(title = "OpenGL", enabled = true),
                        StormChoiceOption(title = "Vulkan", enabled = vkSupported),
                    )

                    WatermelonSectionLabel(stringResource(R.string.vid_renderer_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_renderer_title),
                                summary = rendererOptions[rendererIdx].title,
                                leadingIcon = Icons.Filled.Tv,
                                onClick = { showRendererChoice = true },
                            )

                            val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.0" }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(stringResource(R.string.vid_gpu_info_title), color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                if (vkGpuName.isNotBlank()) {
                                    Text(vkGpuName, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (vkSupported) stringResource(R.string.vid_min_vk_fmt, vkVer) else stringResource(R.string.vid_vk_not_supported),
                                    color = if (vkSupported) Color(0xFF22C55E) else colors.text2,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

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
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StormPreferenceCardRow(
                                        title = stringResource(R.string.vk_mgr_title),
                                        summary = activeDriverSub,
                                        accentBorder = colors.green.copy(alpha = 0.65f),
                                        modifier = Modifier.weight(1f),
                                        onClick = { showVulkanDriverSheet = true },
                                    )
                                    if (activeDriverPath.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.red.copy(alpha = 0.2f))
                                                .clickable {
                                                    WindosPrefs.setActiveVulkanDriverId("")
                                                    VulkanDriverManager.setSystemDriver()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 14.dp),
                                        ) {
                                            Text(stringResource(R.string.reset), color = colors.red, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            WatermelonRowSeparator()
                            SettingsSwitchRow(stringResource(R.string.sys_show_fps), WindosPrefs.showFpsCounterState.value) { c ->
                                WindosPrefs.showFpsCounterState.value = c
                                prefs.edit().putBoolean("show_fps_counter", c).apply()
                            }
                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.ctrl_enable_3d_chassis),
                                subtitle = stringResource(R.string.ctrl_enable_3d_chassis_sub),
                                checked = WindosPrefs.enable3dChassisState.value,
                                horizontalPad = 0.dp,
                            ) { c ->
                                WindosPrefs.setEnable3dChassis(c)
                            }
                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.auto_skin_bezel_title),
                                subtitle = stringResource(R.string.auto_skin_bezel_sub),
                                checked = WindosPrefs.autoSkinBezelOrientationState.value,
                                horizontalPad = 0.dp,
                            ) { c ->
                                WindosPrefs.setAutoSkinBezelOrientation(c)
                            }
                        }
                    }

                    // Internal Resolution Scale (1x..4x)
                    val resScale = WindosPrefs.resolutionScaleState.intValue
                    WatermelonSectionLabel(stringResource(R.string.vid_scale))
                    WatermelonCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                        ) {
                            listOf(1, 2, 3, 4).forEach { sc ->
                                GridSelectChip("${sc}x", resScale == sc, Modifier.weight(1f)) {
                                    WindosPrefs.setResolutionScale(sc)
                                }
                            }
                        }
                    }

                    // AMD FSR 1 / FSR 3 & RCAS Sharpness
                    val fsrMode = WindosPrefs.fsrModeState.intValue
                    val fsrQ = WindosPrefs.fsrQualityState.intValue
                    val rcas = WindosPrefs.rcasSharpnessState.value
                    val tabProfile = WindosPrefs.getOverlayProfile(shaderTabSystem)
                    val clearTabSlangp: () -> Unit = {
                        WindosPrefs.saveOverlayProfile(shaderTabSystem, tabProfile.copy(retroArchShaderPath = ""))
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

                    WatermelonSectionLabel(stringResource(R.string.vid_fsr_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            VideoInterlockBanner(
                                state = interlock,
                                onClearSlangp = clearTabSlangp,
                                onSwitchToBalanced = { applyBalancedCompilerProfile(context) },
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    0 to stringResource(R.string.off_label),
                                    1 to stringResource(R.string.filter_fsr1),
                                    2 to stringResource(R.string.filter_fsr3),
                                ).forEach { (m, lbl) ->
                                    val locked = m == 2 && interlock.isMaxCompiler
                                    GridSelectChip(lbl, fsrMode == m, Modifier.weight(1f), enabled = !locked) {
                                        WindosPrefs.fsrModeState.intValue = m
                                        prefs.edit().putInt("fsr_mode", m).apply()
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

                            val fsrQualities = listOf(
                                Triple(0, R.string.vid_fsr_q_native, R.string.vid_fsr_q_native_desc),
                                Triple(1, R.string.vid_fsr_q_super, R.string.vid_fsr_q_super_desc),
                                Triple(2, R.string.vid_fsr_q_quality, R.string.vid_fsr_q_quality_desc),
                                Triple(3, R.string.vid_fsr_q_balanced, R.string.vid_fsr_q_balanced_desc),
                                Triple(4, R.string.vid_fsr_q_performance, R.string.vid_fsr_q_performance_desc),
                                Triple(5, R.string.vid_fsr_q_ultra_perf, R.string.vid_fsr_q_ultra_perf_desc),
                            )
                            val curQ = fsrQualities.getOrElse(fsrQ.coerceIn(0, 5)) { fsrQualities[1] }
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_fsr_quality),
                                summary = "${stringResource(curQ.second)} - ${stringResource(curQ.third)}",
                                leadingIcon = Icons.Filled.GridView,
                                enabled = !interlock.fsrParamsLocked,
                                onClick = { showFsrQualityChoice = true },
                            )

                            var rcasSlider by remember(rcas) { mutableFloatStateOf(rcas) }
                            Column(modifier = Modifier.fillMaxWidth().alpha(if (interlock.fsrParamsLocked) 0.48f else 1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(R.string.vid_fsr_sharpness), color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${(rcasSlider * 100f).roundToInt().coerceIn(0, 100)}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp)
                                }
                                Slider(
                                    value = rcasSlider,
                                    onValueChange = { rcasSlider = it },
                                    onValueChangeFinished = {
                                        val clamped = rcasSlider.coerceIn(0f, 1f)
                                        WindosPrefs.rcasSharpnessState.value = clamped
                                        prefs.edit().putFloat("rcas_sharpness", clamped).apply()
                                    },
                                    enabled = !interlock.fsrParamsLocked,
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                                )
                            }
                        }
                    }

                    // 3D Depth
                    val depthMode = WindosPrefs.depth3dModeState.intValue
                    val depthStrength = WindosPrefs.depth3dStrengthState.value
                    val depthModeResList = listOf(
                        R.string.vid_depth3d_mode_off,
                        R.string.vid_depth3d_mode_gyro,
                        R.string.vid_depth3d_mode_anaglyph,
                        R.string.vid_depth3d_mode_sbs,
                    )
                    WatermelonSectionLabel(stringResource(R.string.vid_depth3d_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_depth3d_mode_title),
                                summary = stringResource(depthModeResList[depthMode.coerceIn(0, 3)]),
                                leadingIcon = Icons.Filled.GridView,
                                onClick = { showDepth3dModeChoice = true },
                            )
                            if (depthMode != 0) {
                                StormPreferenceCardRow(
                                    title = stringResource(R.string.vid_depth3d_strength_title),
                                    summary = "${(depthStrength * 100f).roundToInt()}%",
                                    leadingIcon = Icons.Filled.GridView,
                                    onClick = { showDepth3dStrengthChoice = true },
                                )
                            }
                        }
                    }

                    // Forte VFX1 VR Headset
                    val vfx1Mode = WindosPrefs.vfx1VrModeState.intValue.coerceIn(0, 2)
                    val vfx1ModeLabel = when (vfx1Mode) {
                        1 -> stringResource(R.string.vid_depth3d_mode_sbs)
                        2 -> stringResource(R.string.vid_depth3d_mode_anaglyph)
                        else -> stringResource(R.string.off_label)
                    }
                    WatermelonSectionLabel(stringResource(R.string.vid_vfx1_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_vfx1_vr_mode),
                                summary = vfx1ModeLabel,
                                leadingIcon = Icons.Filled.Visibility,
                                onClick = { showVfx1VrChoice = true },
                            )
                            Text(
                                text = stringResource(R.string.vid_vfx1_vr_mode_sub),
                                color = colors.text3,
                                fontFamily = Manrope,
                                fontSize = 11.5.sp,
                            )
                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.vid_vfx1_head_tracking),
                                subtitle = stringResource(R.string.vid_vfx1_head_tracking_sub),
                                checked = WindosPrefs.vfx1HeadTrackingState.value,
                                horizontalPad = 0.dp,
                            ) { enabled ->
                                WindosPrefs.setVfx1HeadTracking(enabled)
                            }
                        }
                    }

                    // CRT Monitor Phosphor & Color
                    WatermelonSectionLabel(stringResource(R.string.vid_phosphor_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_phosphor_title),
                                summary = localizedPhosphorLabel(WindosPrefs.monitorPhosphorState.value),
                                leadingIcon = Icons.Filled.Tv,
                                onClick = { showPhosphorChoice = true },
                            )
                        }
                    }

                    // RetroArch .slangp Shaders across 21 systems
                    WatermelonSectionLabel(stringResource(R.string.vid_shaders))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = stringResource(if (librashaderReady) R.string.set_librashader_active else R.string.set_librashader_fallback),
                                    color = if (librashaderReady) Color(0xFF22C55E) else colors.text2,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.greenDim)
                                        .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                                        .clickable { onImportShader(shaderTabSystem) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(stringResource(R.string.vid_import_shader), color = colors.green, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            StormPlatformDropdown(
                                selectedSystem = shaderTabSystem,
                                onSelect = { shaderTabSystem = it },
                                modifier = Modifier.fillMaxWidth(),
                            )

                            SettingsNavRow(
                                icon = Icons.Filled.AutoFixHigh,
                                title = stringResource(R.string.shader_editor_title),
                                subtitle = stringResource(R.string.shader_editor_settings_sub),
                            ) { shaderEditorSystem = shaderTabSystem }

                            val activeShaderPath = WindosPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
                            val activePreset = shaderPresets.firstOrNull { it.path == activeShaderPath }
                            SettingsNavRow(
                                icon = Icons.Filled.AutoAwesome,
                                title = stringResource(R.string.video_shader_catalog_title),
                                subtitle = "${activePreset?.localizedName() ?: stringResource(R.string.off_label)} (${shaderPresets.size})",
                            ) { showShaderPresetChoice = true }
                        }
                    }
                }

                SettingsPage.AUDIO -> {
                    WatermelonSectionLabel(stringResource(R.string.set_audio_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsSwitchRow(stringResource(R.string.aud_mute), audioMuted) { m ->
                                audioMuted = m
                                prefs.edit().putBoolean("audio_muted", m).apply()
                                runCatching { NativeCore.nativeAudioPause(m) }
                            }
                            WatermelonRowSeparator()
                            Column(modifier = Modifier.fillMaxWidth().alpha(if (audioMuted) 0.45f else 1f)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(R.string.aud_master), color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${(audioVolume * 100f).roundToInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp)
                                }
                                Slider(
                                    value = audioVolume,
                                    onValueChange = { audioVolume = it },
                                    onValueChangeFinished = {
                                        prefs.edit().putInt("audio_volume", (audioVolume * 100f).roundToInt().coerceIn(0, 100)).apply()
                                    },
                                    enabled = !audioMuted,
                                    valueRange = 0f..1f,
                                    colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                                )
                            }
                            WatermelonRowSeparator()
                            SettingsSwitchRow(stringResource(R.string.aud_drc), audioDrc) { enabled ->
                                audioDrc = enabled
                                prefs.edit().putBoolean("audio_drc", enabled).apply()
                            }
                        }
                    }
                }

                SettingsPage.CONTROLS -> {
                    WatermelonSectionLabel(stringResource(R.string.ctrl_per_system_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StormPlatformDropdown(
                                selectedSystem = controlsSystemTab,
                                onSelect = { controlsSystemTab = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val ov = WindosPrefs.getOverlayProfile(controlsSystemTab)
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.AspectRatio,
                            title = stringResource(R.string.ctrl_screen_fmt, controlsSystemTab.label),
                            subtitle = if (ov.portraitScreen.useCustom || ov.landscapeScreen.useCustom) stringResource(R.string.screen_preset_custom) else stringResource(R.string.auto),
                        ) { onOpenLayoutEditor(controlsSystemTab) }
                        WatermelonRowSeparator()
                        val activeBezelName = remember(ov.bezelId) {
                            BezelRepository.findById(context, ov.bezelId)?.name
                        }
                        SettingsNavRow(
                            icon = Icons.Filled.Image,
                            title = stringResource(R.string.ctrl_bezel_fmt, controlsSystemTab.label),
                            subtitle = activeBezelName ?: stringResource(R.string.off_label),
                        ) { bezelDialogSystem = controlsSystemTab }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.auto_skin_bezel_title),
                            subtitle = stringResource(R.string.auto_skin_bezel_sub),
                            checked = WindosPrefs.autoSkinBezelOrientationState.value,
                        ) { c ->
                            WindosPrefs.setAutoSkinBezelOrientation(c)
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.ctrl_enable_3d_chassis),
                            subtitle = stringResource(R.string.ctrl_enable_3d_chassis_sub),
                            checked = WindosPrefs.enable3dChassisState.value,
                        ) { c ->
                            WindosPrefs.setEnable3dChassis(c)
                        }
                        WatermelonRowSeparator()
                        val chassisEnabled = WindosPrefs.enable3dChassisState.value
                        SettingsNavRow(
                            icon = Icons.Filled.Devices,
                            title = stringResource(R.string.ctrl_skin_fmt, controlsSystemTab.label),
                            subtitle = if (!chassisEnabled) {
                                stringResource(R.string.off_label)
                            } else {
                                "${Skin3DRepository.displayLabel(context, controlsSystemTab, WindosPrefs.getSkinKey(controlsSystemTab))} (${WindosPrefs.getSkinDimming(controlsSystemTab)}%)"
                            },
                        ) { skinDialogSystem = controlsSystemTab }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Gamepad,
                            title = stringResource(R.string.ctrl_overlay_fmt, controlsSystemTab.label),
                            subtitle = ButtonThemeManager.resolve(ov.buttonStyle).localizedLabel(),
                        ) { overlayDialogSystem = controlsSystemTab }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.ctrl_direct_touch_mouse),
                            subtitle = stringResource(R.string.ctrl_direct_touch_mouse_sub),
                            checked = ov.directTouchMouse,
                        ) { c ->
                            WindosPrefs.saveOverlayProfile(controlsSystemTab, ov.copy(directTouchMouse = c))
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.ctrl_touch_controls),
                            subtitle = stringResource(R.string.ctrl_touch_controls_sub),
                            checked = WindosPrefs.showTouchControlsState.value,
                        ) { c ->
                            WindosPrefs.setShowTouchControls(c)
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.ctrl_hide_touch_gamepad),
                            subtitle = stringResource(R.string.ctrl_hide_touch_gamepad_sub),
                            checked = WindosPrefs.hideTouchOnGamepadState.value,
                        ) { c ->
                            WindosPrefs.setHideTouchOnGamepad(c)
                        }
                        if (WindosPrefs.hideTouchOnGamepadState.value) {
                            WatermelonRowSeparator()
                            SettingsSwitchSubRow(
                                title = stringResource(R.string.ctrl_keep_hotkeys_gamepad),
                                subtitle = stringResource(R.string.ctrl_keep_hotkeys_gamepad_sub),
                                checked = WindosPrefs.keepHotkeysOnGamepadState.value,
                            ) { c ->
                                WindosPrefs.setKeepHotkeysOnGamepad(c)
                            }
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.ctrl_screen_view_lock),
                            subtitle = stringResource(R.string.ctrl_screen_view_lock_sub),
                            checked = WindosPrefs.screenViewLockedState.value,
                        ) { c ->
                            WindosPrefs.setScreenViewLocked(c)
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.ctrl_fast_forward_section))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val ffHold = WindosPrefs.fastForwardModeState.value.equals("hold", ignoreCase = true)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                GridSelectChip(stringResource(R.string.ctrl_ff_mode_hold), ffHold, Modifier.weight(1f)) {
                                    WindosPrefs.setFastForwardMode("hold")
                                }
                                GridSelectChip(stringResource(R.string.ctrl_ff_mode_toggle), !ffHold, Modifier.weight(1f)) {
                                    WindosPrefs.setFastForwardMode("toggle")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(2, 3, 4, 6, 8).forEach { spd ->
                                    GridSelectChip("${spd}x", WindosPrefs.fastForwardSpeedState.intValue == spd, Modifier.weight(1f)) {
                                        WindosPrefs.setFastForwardSpeed(spd)
                                    }
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.ctrl_gamepad))
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.Gamepad,
                            title = "${stringResource(R.string.ctrl_gamepad)} - P1",
                            subtitle = stringResource(R.string.ctrl_gamepad_sub),
                        ) { currentPageName = SettingsPage.GAMEPAD.name }
                        SettingsNavRow(
                            icon = Icons.Filled.Gamepad,
                            title = "${stringResource(R.string.ctrl_gamepad)} - P2",
                            subtitle = stringResource(R.string.ctrl_gamepad_sub),
                        ) { currentPageName = SettingsPage.GAMEPAD.name }
                    }
                }

                SettingsPage.GAMEPAD -> {
                    PhysicalInputSetupContent(
                        activePort = activeInputPort,
                        onPortChange = onInputPortChange,
                        awaitingAction = awaitingAction,
                        onStartBind = onStartBindKey,
                        onCancelBind = onCancelBindKey,
                    )
                }

                SettingsPage.RETRO_ACHIEVEMENTS -> {
                    Spacer(Modifier.height(8.dp))
                    RetroAchievementsSettingsContent()
                }

                SettingsPage.MULTIPLAYER -> {
                    Spacer(Modifier.height(8.dp))
                    MultiplayerPanelContent(nativeHandle = 0L)
                }

                SettingsPage.LIBRARY -> {
                    val romFolders = WindosPrefs.romFoldersState.value
                    WatermelonSectionLabel(stringResource(R.string.rom_folders_section))
                    WatermelonCard {
                        if (romFolders.isEmpty()) {
                            Text(
                                text = stringResource(R.string.rom_folders_empty),
                                color = colors.text2,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                            )
                        } else {
                            romFolders.forEachIndexed { idx, folderPath ->
                                if (idx > 0) WatermelonRowSeparator()
                                val internalLabel = stringResource(R.string.set_storage_internal)
                                val sdLabel = stringResource(R.string.set_storage_sd)
                                val (folderTitle, folderSubtitle) = remember(folderPath, internalLabel, sdLabel) {
                                    formatFolderLabel(folderPath, internalLabel, sdLabel)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.green.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Folder, contentDescription = null, tint = colors.green, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folderTitle, color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(folderSubtitle, color = colors.text2, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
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
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.remove_rom_folder), tint = colors.red, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.CreateNewFolder,
                            title = stringResource(R.string.add_rom_folder),
                            subtitle = stringResource(R.string.rom_folders_count_fmt, romFolders.size),
                        ) { onAddRomFolder(null) }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Storage,
                            title = stringResource(R.string.storage_volumes_title),
                            subtitle = stringResource(R.string.storage_volumes_sub),
                        ) { showStorageVolumesDialog = true }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.sgw_direct_play_title),
                            subtitle = stringResource(R.string.sgw_direct_play_sub),
                            checked = WindosPrefs.sgwDirectPlayEnabledState.value,
                        ) { enabled ->
                            WindosPrefs.setSgwDirectPlayEnabled(enabled)
                        }
                    }

                    // Card Style (Glassmorphism / Solid / 3D Box / Minimal)
                    WatermelonSectionLabel(stringResource(R.string.rom_card_style_title))
                    WatermelonCard {
                        val activeCardStyle = WindosPrefs.cardStyleState.value
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CARD_STYLE_OPTIONS.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (styleKey, labelRes) ->
                                        GridSelectChip(
                                            label = stringResource(labelRes),
                                            selected = activeCardStyle.equals(styleKey, ignoreCase = true),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            WindosPrefs.setCardStyle(styleKey)
                                            AppThemeManager.updateCardStyle(context, styleKey)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Card Badges Visibility Toggles
                    WatermelonSectionLabel(stringResource(R.string.sec_badges))
                    WatermelonCard {
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.badge_show_platform),
                            subtitle = stringResource(R.string.toggle_platform_badge),
                            checked = WindosPrefs.showPlatformBadgeState.value,
                        ) { WindosPrefs.setShowPlatformBadge(it) }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.badge_show_region),
                            subtitle = stringResource(R.string.toggle_region_badge),
                            checked = WindosPrefs.showRegionBadgeState.value,
                        ) { WindosPrefs.setShowRegionBadge(it) }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.badge_show_hardware),
                            subtitle = stringResource(R.string.badge_show_hardware_sub),
                            checked = WindosPrefs.showHardwareBadgeState.value,
                        ) { WindosPrefs.setShowHardwareBadge(it) }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.badge_show_ra),
                            subtitle = stringResource(R.string.toggle_ra_badge),
                            checked = WindosPrefs.showRaBadgeState.value,
                        ) { WindosPrefs.setShowRaBadge(it) }
                    }

                    // Cover Art Sources
                    WatermelonSectionLabel(stringResource(R.string.sec_covers))
                    WatermelonCard {
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.toggle_libretro_covers),
                            subtitle = stringResource(R.string.toggle_libretro_covers_sub),
                            checked = enableLibretroCovers,
                        ) { enabled ->
                            enableLibretroCovers = enabled
                            prefs.edit().putBoolean("enable_libretro_covers", enabled).apply()
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.toggle_ra_covers),
                            subtitle = stringResource(R.string.toggle_ra_covers_sub),
                            checked = enableRaCovers,
                        ) { enabled ->
                            enableRaCovers = enabled
                            prefs.edit().putBoolean("enable_ra_covers", enabled).apply()
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Delete,
                            title = stringResource(R.string.clear_cover_cache),
                            subtitle = stringResource(R.string.clear_cover_cache_sub),
                            iconTint = colors.red,
                        ) {
                            scope.launch {
                                val deleted = withContext(Dispatchers.IO) { BoxArtRepository.clearAllCachedCovers(context) }
                                Toast.makeText(context, context.getString(R.string.toast_covers_cleared, deleted), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                SettingsPage.SAVE_FILES -> {
                    val saveDirPath = remember { RomRepository.getSaveDir(context).absolutePath }
                    WatermelonSectionLabel(stringResource(R.string.set_saves_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.save_directory_title),
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = saveDirPath,
                                color = colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.save_auto_exit_title),
                            subtitle = stringResource(R.string.save_auto_exit_summary),
                            checked = autoSaveOnExit,
                        ) { enabled ->
                            autoSaveOnExit = enabled
                            prefs.edit().putBoolean("auto_save_state_on_exit", enabled).apply()
                        }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.save_auto_load_title),
                            subtitle = if (raHardcore) {
                                stringResource(R.string.v820_auto_load_ra_hardcore_notice)
                            } else {
                                stringResource(R.string.save_auto_load_summary)
                            },
                            checked = autoLoadOnLaunch && !raHardcore,
                            enabled = !raHardcore,
                        ) { enabled ->
                            autoLoadOnLaunch = enabled
                            prefs.edit().putBoolean("auto_load_state_on_launch", enabled).apply()
                        }
                        WatermelonRowSeparator()
                        val periodicSummary = if (periodicSaveMin <= 0) {
                            stringResource(R.string.save_periodic_off)
                        } else {
                            stringResource(R.string.save_periodic_min_fmt, periodicSaveMin)
                        }
                        SettingsNavRow(
                            icon = Icons.Filled.Save,
                            title = stringResource(R.string.save_periodic_title),
                            subtitle = periodicSummary,
                        ) { showPeriodicSaveChoice = true }
                    }
                }

                SettingsPage.GENERAL -> {
                    WatermelonSectionLabel(stringResource(R.string.themes_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Theme.entries.chunked(3).forEach { rowThemes ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    rowThemes.forEach { t ->
                                        val label = if (t == Theme.SYSTEM) stringResource(R.string.theme_system_option) else t.displayName
                                        GridSelectChip(label, AppThemeManager.themeState.value == t, Modifier.weight(1f)) {
                                            AppThemeManager.updateTheme(context, t)
                                        }
                                    }
                                    repeat(3 - rowThemes.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.accents_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ACCENT_PRESETS.chunked(5).forEach { rowPresets ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    rowPresets.forEach { preset ->
                                        val selected = AppThemeManager.accentColorState.value == preset.key
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(preset.previewColor)
                                                .border(if (selected) 3.dp else 1.5.dp, if (selected) colors.text else colors.line, CircleShape)
                                                .clickable { AppThemeManager.updateAccent(context, preset.key) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.language_title))
                    WatermelonCard {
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
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            langs.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (tag, label) ->
                                        GridSelectChip(label, currentLangTag.equals(tag, ignoreCase = true), Modifier.weight(1f)) {
                                            currentLangTag = tag
                                            WindosPrefs.setAppLanguageTag(tag)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.app_orientation_title))
                    WatermelonCard {
                        val orientationOptions = listOf(
                            AppOrientation.AUTO to stringResource(R.string.app_orientation_auto),
                            AppOrientation.PORTRAIT to stringResource(R.string.app_orientation_portrait),
                            AppOrientation.LANDSCAPE to stringResource(R.string.app_orientation_landscape),
                        )
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.app_orientation_summary), color = colors.text2, fontSize = 11.5.sp)
                            orientationOptions.forEach { (option, label) ->
                                GridSelectChip(
                                    label = label,
                                    selected = currentOrientation == option,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    currentOrientation = option
                                    onOrientationChanged(option)
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.cat_app_system))
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.Restore,
                            title = stringResource(R.string.export_backup),
                            subtitle = stringResource(R.string.export_backup_sub),
                        ) { onExportBackup() }
                    }
                }

                SettingsPage.ABOUT -> {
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

                    WatermelonSectionLabel("STORM WINDOS")
                    WatermelonCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("STORM WINDOS $cleanAppVer", color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text(stringResource(R.string.about_core_engines_subtitle), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.set_android_ver_fmt, Build.VERSION.RELEASE, Build.VERSION.SDK_INT), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Text(stringResource(R.string.set_abi_ram_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Text(stringResource(R.string.set_core_ver_fmt, cleanCoreVer), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Text(glesApiInfo, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                            Text(vkApiInfo, color = if (vkSupported) Color(0xFF22C55E) else colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp)
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.ContentCopy,
                            title = stringResource(R.string.v780_about_copy_diagnostics_title),
                            subtitle = diagPreview,
                        ) {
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
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.pref_cat_updates))
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.Refresh,
                            title = stringResource(R.string.check_updates),
                            subtitle = updateStatus ?: stringResource(R.string.check_updates_summary),
                        ) { runManualUpdateCheck() }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = stringResource(R.string.auto_check_updates),
                            subtitle = stringResource(R.string.auto_check_updates_summary),
                            checked = autoCheckUpdates,
                        ) { c ->
                            autoCheckUpdates = c
                            prefs.edit().putBoolean("auto_check_updates", c).apply()
                        }
                        if (autoCheckUpdates) {
                            WatermelonRowSeparator()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringResource(R.string.update_channel_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(R.string.update_channel_stable), color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        WatermelonRowSeparator()
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.update_source_default), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                GridSelectChip(stringResource(R.string.update_source_auto), updateSourcePref == "auto", Modifier.weight(0.75f)) {
                                    updateSourcePref = "auto"
                                    prefs.edit().putString("update_source_pref", "auto").apply()
                                }
                                GridSelectChip("STORM GAMES WORLD", updateSourcePref == "storm", Modifier.weight(1.35f)) {
                                    updateSourcePref = "storm"
                                    prefs.edit().putString("update_source_pref", "storm").apply()
                                }
                                GridSelectChip("GitHub", updateSourcePref == "github", Modifier.weight(0.8f)) {
                                    updateSourcePref = "github"
                                    prefs.edit().putString("update_source_pref", "github").apply()
                                }
                            }
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.about_legal_section))
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.LibraryBooks,
                            title = stringResource(R.string.about_credits_libraries_title),
                            subtitle = stringResource(R.string.about_credits_libraries_sub),
                        ) { showCreditsDialog = true }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Info,
                            title = stringResource(R.string.about_privacy_policy),
                            subtitle = stringResource(R.string.about_privacy_policy_sub),
                        ) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_WINDOS/blob/main/PRIVACY_POLICY.md")))
                            }
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Info,
                            title = stringResource(R.string.about_third_party_licenses),
                            subtitle = stringResource(R.string.about_third_party_licenses_sub),
                        ) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_WINDOS/blob/main/THIRD_PARTY_LICENSES.md")))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        StormBottomBackBar(
            onBack = handleBack,
            backgroundColor = colors.bg,
            showDivider = true,
            applyNavigationBarPadding = true,
        )
    }

    skinDialogSystem?.let { sys ->
        ConsoleSkinPickerDialog(initialSystem = sys, onDismiss = { skinDialogSystem = null })
    }

    bezelDialogSystem?.let { sys ->
        BezelPickerDialog(initialSystem = sys, onDismiss = { bezelDialogSystem = null })
    }

    shaderEditorSystem?.let { sys ->
        RetroArchShaderEditorDialog(
            initialSystem = sys,
            onApplied = { _, _ -> /* preset updated */ },
            onDismiss = { shaderEditorSystem = null },
        )
    }

    overlayDialogSystem?.let { sys ->
        OverlayPickerDialog(initialSystem = sys, onDismiss = { overlayDialogSystem = null })
    }

    if (showVulkanDriverSheet) {
        VulkanDriverManagerSheet(onDismiss = { showVulkanDriverSheet = false })
    }

    if (showShaderPresetChoice) {
        val activeProf = WindosPrefs.getOverlayProfile(shaderTabSystem)
        StormShaderGalleryDialog(
            initialBuiltInFilter = activeProf.shaderOverlay,
            initialPresetPath = activeProf.retroArchShaderPath,
            includeBuiltinFilters = true,
            onImportShaderFile = { onImportShader(shaderTabSystem) },
            onApply = { builtInMode, presetPath, _ ->
                if (builtInMode != null) {
                    val prof = WindosPrefs.getOverlayProfile(shaderTabSystem)
                    WindosPrefs.saveOverlayProfile(shaderTabSystem, prof.copy(shaderOverlay = builtInMode, retroArchShaderPath = ""))
                    runCatching { NativeCore.nativeSetRetroArchShader("") }
                } else {
                    val prof = WindosPrefs.getOverlayProfile(shaderTabSystem)
                    WindosPrefs.saveOverlayProfile(shaderTabSystem, prof.copy(retroArchShaderPath = presetPath))
                    runCatching { NativeCore.nativeSetRetroArchShader(presetPath) }
                }
                showShaderPresetChoice = false
            },
            onDismiss = { showShaderPresetChoice = false },
        )
    }

    if (showRendererChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_renderer_title),
            icon = Icons.Filled.Tv,
            options = listOf(
                StormChoiceOption(title = "OpenGL", enabled = true),
                StormChoiceOption(title = "Vulkan", enabled = vkSupported),
            ),
            selectedIndex = if (WindosPrefs.rendererBackendState.intValue == 2) 0 else 1,
            onSelect = { idx -> WindosPrefs.setRendererBackend(if (idx == 0) 2 else 1) },
            onDismiss = { showRendererChoice = false },
        )
    }

    if (showFsrQualityChoice) {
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
            selectedIndex = WindosPrefs.depth3dModeState.intValue.coerceIn(0, 3),
            onSelect = { idx ->
                WindosPrefs.depth3dModeState.intValue = idx
                prefs.edit().putInt("depth_3d_mode", idx).apply()
            },
            onDismiss = { showDepth3dModeChoice = false },
        )
    }

    if (showDepth3dStrengthChoice) {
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
            onDismiss = { showDepth3dStrengthChoice = false },
        )
    }

    if (showVfx1VrChoice) {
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
            onDismiss = { showVfx1VrChoice = false },
        )
    }

    if (showPhosphorChoice) {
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
            onDismiss = { showPhosphorChoice = false },
        )
    }

    if (showPeriodicSaveChoice) {
        val intervals = listOf(0, 1, 3, 5, 10, 15)
        val selIdx = intervals.indexOf(periodicSaveMin).coerceAtLeast(0)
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
                periodicSaveMin = chosen
                prefs.edit().putInt("periodic_auto_save_interval_minutes", chosen).apply()
            },
            onDismiss = { showPeriodicSaveChoice = false },
        )
    }

    if (showCreditsDialog) {
        StormModalDialog(
            onDismissRequest = { showCreditsDialog = false },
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
                            .clickable { showCreditsDialog = false }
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

    if (showStorageVolumesDialog) {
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
            onDismiss = { showStorageVolumesDialog = false },
        )
    }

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
                preferredSource = updateSourcePref,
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

// Deprecated grid selector replaced by StormPlatformDropdown with bespoke left icons.

@Composable
private fun OsDiskPickerCard(
    title: String,
    path: String,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StormPreferenceCardRow(
            title = title,
            summary = if (path.isBlank()) stringResource(R.string.os_disk_not_selected) else File(path).name,
            valuePill = if (path.isNotBlank()) stringResource(R.string.os_disk_ready) else null,
            leadingIcon = Icons.Filled.Storage,
            onClick = onPick,
        )
        if (path.isNotBlank()) {
            GridSelectChip(stringResource(R.string.os_disk_clear), false, Modifier.fillMaxWidth(), onClick = onClear)
        }
    }
}

@Composable
private fun GridSelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (!enabled) colors.text2.copy(alpha = 0.45f) else if (selected) Color(0xFF05060A) else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SettingsSwitchRow(title: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChanged(!checked) }
            .padding(vertical = 4.dp),
    ) {
        Text(title, color = colors.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        WatermelonSwitch(checked = checked, onCheckedChange = onChanged)
    }
}

@Composable
private fun SettingsSwitchSubRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    horizontalPad: androidx.compose.ui.unit.Dp = 14.dp,
    onChanged: (Boolean) -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clickable(enabled = enabled) { onChanged(!checked) }
            .padding(horizontal = horizontalPad, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = colors.text2, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        WatermelonSwitch(checked = checked, enabled = enabled, onCheckedChange = onChanged)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color? = null,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background((iconTint ?: colors.green).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint ?: colors.green, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = colors.text2, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
    }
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
