package com.stormwindos.emulator.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.stormwindos.emulator.data.RetroArchShaderPreset
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.AppOrientation
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.common.StormBottomBackBar
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormPreferenceCardRow
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.WatermelonCard
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.WatermelonSectionLabel
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.MultiplayerPanelContent
import com.stormwindos.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormwindos.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormwindos.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.theme.ACCENT_PRESETS
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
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
import kotlin.math.roundToInt

private enum class SettingsPage {
    HOME,
    SYSTEM,
    VIDEO,
    AUDIO,
    CONTROLS,
    GAMEPAD,
    MULTIPLAYER,
    LIBRARY,
    GENERAL,
    ABOUT,
}

class SettingsActivity : AppCompatActivity() {
    private val awaitingActionState = mutableStateOf<WindosPhysicalAction?>(null)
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
                    val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
                    if (target == ConsoleSystem.WINDOWS_3X) {
                        WindosPrefs.win3xDiskPathState.value = destFile.absolutePath
                        prefs.edit().putString("win3x_disk_path", destFile.absolutePath).apply()
                    } else if (target == ConsoleSystem.WINDOWS_9X) {
                        WindosPrefs.win9xDiskPathState.value = destFile.absolutePath
                        prefs.edit().putString("win9x_disk_path", destFile.absolutePath).apply()
                    }
                    Toast.makeText(this@SettingsActivity, "${target.label}: ${destFile.name}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val biosFolderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val resolved = uri.path?.substringAfter("primary:", "")?.let { rel ->
                if (rel.isNotBlank()) "/storage/emulated/0/$rel" else uri.toString()
            } ?: uri.toString()
            WindosPrefs.customSystemBiosDirState.value = resolved
            PreferenceManager.getDefaultSharedPreferences(applicationContext)
                .edit().putString("custom_system_bios_dir", resolved).apply()
            Toast.makeText(this, "BIOS dir: $resolved", Toast.LENGTH_SHORT).show()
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

    private val romFolderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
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
                ?: "${system.name.lowercase()}_disk.img"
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

        setContent {
            StormWatermelonTheme {
                SettingsScreen(
                    awaitingAction = awaitingActionState.value,
                    shaderTick = shaderRefreshTick.intValue,
                    onCloseActivity = { finish() },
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
                    onStartBindKey = { action -> awaitingActionState.value = action },
                    onCancelBindKey = { awaitingActionState.value = null },
                    onExportBackup = { backupExportPicker.launch("storm_windos_backup.json") },
                    onAddRomFolder = { romFolderPicker.launch(null) },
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
                awaitingActionState.value = null
                return true
            }
            WindosInputPrefs.setKeyCode(this, action, keyCode)
            awaitingActionState.value = null
            val cleanKey = KeyEvent.keyCodeToString(keyCode).replace("KEYCODE_", "").replace("BUTTON_", "").replace("_", " ")
            Toast.makeText(this, "${action.name}: $cleanKey", Toast.LENGTH_SHORT).show()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun SettingsScreen(
    awaitingAction: WindosPhysicalAction?,
    shaderTick: Int,
    onCloseActivity: () -> Unit,
    onPickOsDisk: (ConsoleSystem) -> Unit,
    onPickBiosFolder: () -> Unit,
    onImportShader: (ConsoleSystem) -> Unit,
    onOpenLayoutEditor: (ConsoleSystem) -> Unit,
    onStartBindKey: (WindosPhysicalAction) -> Unit,
    onCancelBindKey: () -> Unit,
    onExportBackup: () -> Unit,
    onAddRomFolder: () -> Unit,
    onOrientationChanged: (AppOrientation) -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context.applicationContext) }
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }

    var currentPageName by rememberSaveable { mutableStateOf(SettingsPage.HOME.name) }
    val currentPage = remember(currentPageName) {
        runCatching { SettingsPage.valueOf(currentPageName) }.getOrDefault(SettingsPage.HOME)
    }

    var activeSystemTab by remember { mutableStateOf(ConsoleSystem.MS_DOS) }
    var controlsSystemTab by remember { mutableStateOf(ConsoleSystem.MS_DOS) }
    var shaderTabSystem by remember { mutableStateOf(ConsoleSystem.MS_DOS) }
    var skinDialogSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var overlayDialogSystem by remember { mutableStateOf<ConsoleSystem?>(null) }
    var showVulkanDriverSheet by remember { mutableStateOf(false) }
    var showRendererChoice by remember { mutableStateOf(false) }
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showDepth3dStrengthChoice by remember { mutableStateOf(false) }

    var updateSourcePref by remember { mutableStateOf(prefs.getString("update_source_pref", "auto") ?: "auto") }
    var updateChannel by remember { mutableStateOf(prefs.getString("update_channel", "stable") ?: "stable") }
    var autoCheckUpdates by remember { mutableStateOf(prefs.getBoolean("auto_check_updates", true)) }
    var foundUpdate by remember { mutableStateOf<DualMirrorUpdateBundle?>(null) }
    var activeProgressVersion by remember { mutableStateOf<String?>(null) }
    var updateInfoDialog by remember { mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    val sessionDownloadState by StormUpdateSession.state.collectAsState()
    val sessionBackgrounded by StormUpdateSession.isBackgrounded.collectAsState()
    val cleanAppVer = remember { BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V") }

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
        if (awaitingAction != null) {
            onCancelBindKey()
        } else if (currentPage == SettingsPage.GAMEPAD) {
            currentPageName = SettingsPage.CONTROLS.name
        } else if (currentPage == SettingsPage.HOME) {
            onCloseActivity()
        } else {
            currentPageName = SettingsPage.HOME.name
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
        SettingsPage.MULTIPLAYER -> stringResource(R.string.set_multiplayer_title)
        SettingsPage.LIBRARY -> stringResource(R.string.set_library_title)
        SettingsPage.GENERAL -> stringResource(R.string.set_general_title)
        SettingsPage.ABOUT -> stringResource(R.string.set_about_title)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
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
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(pageTitle, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("STORM WINDOS $cleanAppVer", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                }
            }
            WatermelonRowSeparator()
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .stormHorizontalSafePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            when (currentPage) {
                SettingsPage.HOME -> {
                    WatermelonSectionLabel(stringResource(R.string.cat_emulation_hardware))
                    WatermelonCard {
                        SettingsNavRow(Icons.Filled.Memory, stringResource(R.string.set_system_title), "STORM-Compiler, 7 Systems & OS Disks") {
                            currentPageName = SettingsPage.SYSTEM.name
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(Icons.Filled.Videocam, stringResource(R.string.set_video_title), "Vulkan, Mali/Adreno Drivers, FSR & Shaders") {
                            currentPageName = SettingsPage.VIDEO.name
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(Icons.Filled.GraphicEq, stringResource(R.string.set_audio_title), "SoundBlaster 16, AdLib, PSG & Audio Output") {
                            currentPageName = SettingsPage.AUDIO.name
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(Icons.Filled.Gamepad, stringResource(R.string.set_controls_title), "31 Console Skins, Overlays, Keyboard & Mouse") {
                            currentPageName = SettingsPage.CONTROLS.name
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.cat_features_tools))
                    WatermelonCard {
                        SettingsNavRow(Icons.Filled.Cable, stringResource(R.string.set_multiplayer_title), "DOSBox IPX Over UDP, Serial & MSX Netplay") {
                            currentPageName = SettingsPage.MULTIPLAYER.name
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.cat_library_data))
                    WatermelonCard {
                        SettingsNavRow(Icons.Filled.Folder, stringResource(R.string.set_library_title), stringResource(R.string.set_library_summary)) {
                            currentPageName = SettingsPage.LIBRARY.name
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.cat_app_system))
                    WatermelonCard {
                        SettingsNavRow(Icons.Filled.Palette, stringResource(R.string.set_general_title), stringResource(R.string.set_general_summary)) {
                            currentPageName = SettingsPage.GENERAL.name
                        }
                        WatermelonRowSeparator()
                        SettingsNavRow(Icons.Filled.Info, stringResource(R.string.set_about_title), stringResource(R.string.set_about_summary)) {
                            currentPageName = SettingsPage.ABOUT.name
                        }
                    }
                }

                SettingsPage.SYSTEM -> {
                    // STORM-Compiler Switch + 4 Modes + Telemetry HUD
                    WatermelonSectionLabel("STORM-Compiler (x86 / R800 / Z80 JIT)")
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val compilerEnabled = WindosPrefs.stormCompilerEnabledState.value
                            val compilerMode = WindosPrefs.getEffectiveCompilerMode()
                            val recLabel = if (WindosPrefs.isLowEndDevice) "Balanced" else "Turbo"
                            Text(
                                text = stringResource(R.string.opt_device_info_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb, recLabel),
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                            SettingsSwitchRow("Enable STORM-Compiler", compilerEnabled) { en ->
                                WindosPrefs.setStormCompilerEnabled(en)
                            }
                            val modes = listOf(
                                NativeCore.COMPILER_OFF to "Off",
                                NativeCore.COMPILER_BALANCED to "Balanced",
                                NativeCore.COMPILER_TURBO to "Turbo",
                                NativeCore.COMPILER_MAX to "Max",
                            )
                            modes.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (id, lbl) ->
                                        GridSelectChip(lbl, compilerMode == id, Modifier.weight(1f)) {
                                            WindosPrefs.setStormCompilerMode(id)
                                        }
                                    }
                                }
                            }
                            SettingsSwitchRow("Compiler Telemetry HUD", WindosPrefs.showCompilerTelemetryState.value) { c ->
                                WindosPrefs.showCompilerTelemetryState.value = c
                                prefs.edit().putBoolean("show_compiler_telemetry", c).apply()
                            }
                            SettingsSwitchRow("Show FPS Counter", WindosPrefs.showFpsCounterState.value) { c ->
                                WindosPrefs.showFpsCounterState.value = c
                                prefs.edit().putBoolean("show_fps_counter", c).apply()
                            }
                        }
                    }

                    // 7 System Tabs (MS-DOS, MSX, MSX2, MSX2+, Turbo R, Win 3x, Win 9x)
                    WatermelonSectionLabel("Target System Configuration (7 Systems)")
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SystemSelectorGrid(
                                selectedSystem = activeSystemTab,
                                onSelect = { activeSystemTab = it },
                            )

                            Text(
                                text = activeSystemTab.fullName,
                                color = Color(activeSystemTab.accentHex),
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )

                            when {
                                activeSystemTab == ConsoleSystem.WINDOWS_3X -> {
                                    val diskPath = WindosPrefs.win3xDiskPathState.value
                                    OsDiskPickerCard(
                                        title = "Windows 3x OS Disk (.img / .vhd)",
                                        path = diskPath,
                                        onPick = { onPickOsDisk(ConsoleSystem.WINDOWS_3X) },
                                        onClear = {
                                            WindosPrefs.win3xDiskPathState.value = ""
                                            prefs.edit().putString("win3x_disk_path", "").apply()
                                        },
                                    )
                                }
                                activeSystemTab == ConsoleSystem.WINDOWS_9X -> {
                                    val diskPath = WindosPrefs.win9xDiskPathState.value
                                    OsDiskPickerCard(
                                        title = "Windows 9x OS Disk (.img / .vhd)",
                                        path = diskPath,
                                        onPick = { onPickOsDisk(ConsoleSystem.WINDOWS_9X) },
                                        onClear = {
                                            WindosPrefs.win9xDiskPathState.value = ""
                                            prefs.edit().putString("win9x_disk_path", "").apply()
                                        },
                                    )
                                }
                                activeSystemTab.isMsx -> {
                                    val customDir = WindosPrefs.customSystemBiosDirState.value
                                    val bundledMsxOk = remember { File(context.filesDir, "msx_system/Machines").isDirectory }
                                    Text(
                                        text = if (bundledMsxOk) "Bundled msx_system ROMs: Ready (1.0.0)" else "Bundled msx_system: Pending extraction",
                                        color = colors.green,
                                        fontFamily = WatermelonMono,
                                        fontSize = 11.sp,
                                    )
                                    StormPreferenceCardRow(
                                        title = "Custom MSX BIOS Directory",
                                        summary = customDir.ifBlank { "Using bundled msx_system" },
                                        leadingIcon = Icons.Filled.Folder,
                                        onClick = onPickBiosFolder,
                                    )
                                    if (customDir.isNotBlank()) {
                                        GridSelectChip("Reset to Bundled msx_system", false, Modifier.fillMaxWidth()) {
                                            WindosPrefs.customSystemBiosDirState.value = ""
                                            prefs.edit().putString("custom_system_bios_dir", "").apply()
                                        }
                                    }
                                }
                                else -> {
                                    var cyclesPref by remember { mutableStateOf(prefs.getString("dosbox_pure_cycles", "auto") ?: "auto") }
                                    Text("DOSBox Pure CPU Cycles", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf("auto" to "Auto", "max" to "Max", "3000" to "8086", "25000" to "486").forEach { (valStr, lbl) ->
                                            GridSelectChip(lbl, cyclesPref == valStr, Modifier.weight(1f)) {
                                                cyclesPref = valStr
                                                prefs.edit().putString("dosbox_pure_cycles", valStr).apply()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.VIDEO -> {
                    val rendererIdx = WindosPrefs.rendererBackendState.intValue.coerceIn(0, 2)
                    val rendererOptions = listOf(
                        StormChoiceOption(title = stringResource(R.string.auto), enabled = true),
                        StormChoiceOption(title = "Vulkan 1.1+", enabled = vkSupported),
                        StormChoiceOption(title = "OpenGL ES 3.2", enabled = true),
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

                            val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.1" }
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
                                    installedDrivers.firstOrNull { it.soPath == path }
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

                            val fsrQualities = listOf(
                                0 to R.string.vid_fsr_q_ultra,
                                1 to R.string.vid_fsr_q_quality,
                                2 to R.string.vid_fsr_q_balanced,
                                3 to R.string.vid_fsr_q_performance,
                            )
                            StormPreferenceCardRow(
                                title = stringResource(R.string.vid_fsr_quality),
                                summary = stringResource(fsrQualities.getOrElse(fsrQ.coerceIn(0, 3)) { fsrQualities[1] }.second),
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

                    // RetroArch .slangp Shaders across 7 systems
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

                            SystemSelectorGrid(selectedSystem = shaderTabSystem, onSelect = { shaderTabSystem = it })

                            val activeShaderPath = WindosPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
                            shaderPresets.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { preset ->
                                        GridSelectChip(preset.localizedName(), activeShaderPath == preset.path, Modifier.weight(1f)) {
                                            val prof = WindosPrefs.getOverlayProfile(shaderTabSystem)
                                            WindosPrefs.saveOverlayProfile(shaderTabSystem, prof.copy(retroArchShaderPath = preset.path))
                                            runCatching { NativeCore.nativeSetRetroArchShader(preset.path) }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                SettingsPage.AUDIO -> {
                    var audioMuted by remember { mutableStateOf(prefs.getBoolean("audio_muted", false)) }
                    WatermelonSectionLabel(stringResource(R.string.set_audio_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SettingsSwitchRow(stringResource(R.string.aud_mute), audioMuted) { m ->
                                audioMuted = m
                                prefs.edit().putBoolean("audio_muted", m).apply()
                                NativeCore.nativeAudioPause(m)
                            }
                        }
                    }
                }

                SettingsPage.CONTROLS -> {
                    WatermelonSectionLabel("Per-System Controls & Skins (7 Systems)")
                    WatermelonCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SystemSelectorGrid(
                                selectedSystem = controlsSystemTab,
                                onSelect = { controlsSystemTab = it },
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
                        SettingsNavRow(
                            icon = Icons.Filled.Devices,
                            title = stringResource(R.string.ctrl_skin_fmt, controlsSystemTab.label),
                            subtitle = "${WindosSkinId.fromKey(WindosPrefs.getSkinKey(controlsSystemTab), controlsSystemTab).localizedLabel(context)} (${WindosPrefs.getSkinDimming(controlsSystemTab)}%)",
                        ) { skinDialogSystem = controlsSystemTab }
                        WatermelonRowSeparator()
                        SettingsNavRow(
                            icon = Icons.Filled.Gamepad,
                            title = stringResource(R.string.ctrl_overlay_fmt, controlsSystemTab.label),
                            subtitle = ButtonThemeManager.resolve(ov.buttonStyle).localizedLabel(),
                        ) { overlayDialogSystem = controlsSystemTab }
                        WatermelonRowSeparator()
                        SettingsSwitchSubRow(
                            title = "Direct Touch Mouse Mode",
                            subtitle = "Enable touch trackpad mouse automatically on launch",
                            checked = ov.directTouchMouse,
                        ) { c ->
                            WindosPrefs.saveOverlayProfile(controlsSystemTab, ov.copy(directTouchMouse = c))
                        }
                    }

                    WatermelonSectionLabel(stringResource(R.string.ctrl_gamepad))
                    WatermelonCard {
                        SettingsNavRow(
                            icon = Icons.Filled.Gamepad,
                            title = stringResource(R.string.ctrl_gamepad),
                            subtitle = stringResource(R.string.ctrl_gamepad_sub),
                        ) { currentPageName = SettingsPage.GAMEPAD.name }
                    }
                }

                SettingsPage.GAMEPAD -> {
                    PhysicalInputSetupContent(
                        awaitingAction = awaitingAction,
                        onStartBind = onStartBindKey,
                        onCancelBind = onCancelBindKey,
                    )
                }

                SettingsPage.MULTIPLAYER -> {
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
                                                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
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
                        ) { onAddRomFolder() }
                    }
                }

                SettingsPage.GENERAL -> {
                    WatermelonSectionLabel(stringResource(R.string.themes_title))
                    WatermelonCard {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Theme.entries.chunked(3).forEach { rowThemes ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    rowThemes.forEach { t ->
                                        GridSelectChip(t.displayName, AppThemeManager.themeState.value == t, Modifier.weight(1f)) {
                                            AppThemeManager.updateTheme(context, t)
                                        }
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
                        var currentLang by remember { mutableStateOf(WindosPrefs.getAppLanguageTag()) }
                        val langs = listOf(
                            "" to stringResource(R.string.language_system),
                            "en" to "English",
                            "ru" to "Русский",
                            "de" to "Deutsch",
                            "fr" to "Français",
                            "es" to "Español",
                            "it" to "Italiano",
                            "pt-BR" to "Português (BR)",
                            "ja" to "日本語",
                            "zh-Hans" to "简体中文",
                            "ko" to "한국어",
                            "hi" to "हिन्दी",
                        )
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            langs.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (tag, label) ->
                                        GridSelectChip(label, currentLang == tag, Modifier.weight(1f)) {
                                            currentLang = tag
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
                        var currentOrientation by remember {
                            mutableStateOf(AppOrientation.fromPrefValue(prefs.getString("app_orientation", AppOrientation.AUTO.prefValue)))
                        }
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
                    WatermelonSectionLabel("STORM WINDOS")
                    WatermelonCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("STORM WINDOS $cleanAppVer", color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text("DOSBox Pure + blueMSX + librashader + Oboe + Vulkan", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.set_android_ver_fmt, Build.VERSION.RELEASE, Build.VERSION.SDK_INT), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Text(stringResource(R.string.set_abi_ram_fmt, WindosPrefs.detectedPrimaryAbi, WindosPrefs.detectedTotalRamMb), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            Text(stringResource(R.string.set_core_ver_fmt, cleanCoreVer), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.5.sp)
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
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(stringResource(R.string.update_channel_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    GridSelectChip(stringResource(R.string.update_channel_stable), updateChannel != "beta", Modifier.weight(1f)) {
                                        updateChannel = "stable"
                                        prefs.edit().putString("update_channel", "stable").apply()
                                    }
                                    GridSelectChip(stringResource(R.string.update_channel_beta), updateChannel == "beta", Modifier.weight(1f)) {
                                        updateChannel = "beta"
                                        prefs.edit().putString("update_channel", "beta").apply()
                                    }
                                }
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

    overlayDialogSystem?.let { sys ->
        OverlayPickerDialog(initialSystem = sys, onDismiss = { overlayDialogSystem = null })
    }

    if (showVulkanDriverSheet) {
        VulkanDriverManagerSheet(onDismiss = { showVulkanDriverSheet = false })
    }

    if (showRendererChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_renderer_title),
            icon = Icons.Filled.Tv,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.auto), enabled = true),
                StormChoiceOption(title = "Vulkan 1.1+", enabled = vkSupported),
                StormChoiceOption(title = "OpenGL ES 3.2", enabled = true),
            ),
            selectedIndex = WindosPrefs.rendererBackendState.intValue.coerceIn(0, 2),
            onSelect = { idx -> WindosPrefs.setRendererBackend(idx) },
            onDismiss = { showRendererChoice = false },
        )
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.GridView,
            options = listOf(
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_ultra)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_quality)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_balanced)),
                StormChoiceOption(title = stringResource(R.string.vid_fsr_q_performance)),
            ),
            selectedIndex = WindosPrefs.fsrQualityState.intValue.coerceIn(0, 3),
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

@Composable
private fun SystemSelectorGrid(
    selectedSystem: ConsoleSystem,
    onSelect: (ConsoleSystem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        ConsoleSystem.entries.chunked(4).forEach { rowSystems ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                rowSystems.forEach { sys ->
                    GridSelectChip(sys.label, sys == selectedSystem, Modifier.weight(1f)) {
                        onSelect(sys)
                    }
                }
                repeat(4 - rowSystems.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OsDiskPickerCard(
    title: String,
    path: String,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = watermelon
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StormPreferenceCardRow(
            title = title,
            summary = if (path.isBlank()) "No OS image selected" else File(path).name,
            valuePill = if (path.isNotBlank()) "READY" else null,
            leadingIcon = Icons.Filled.Storage,
            onClick = onPick,
        )
        if (path.isNotBlank()) {
            GridSelectChip("Clear OS Disk Image", false, Modifier.fillMaxWidth(), onClick = onClear)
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
private fun SettingsSwitchSubRow(title: String, subtitle: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChanged(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = colors.text2, fontSize = 11.5.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        WatermelonSwitch(checked = checked, onCheckedChange = onChanged)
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
