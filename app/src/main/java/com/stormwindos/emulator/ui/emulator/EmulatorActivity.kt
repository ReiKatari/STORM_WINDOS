package com.stormwindos.emulator.ui.emulator

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.input.InputManager
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BezelRepository
import com.stormwindos.emulator.data.LoadedBezelGraphics
import com.stormwindos.emulator.data.RaGameSession
import com.stormwindos.emulator.data.RaPrefs
import com.stormwindos.emulator.data.RetroAchievementsClient
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.common.stormBottomSystemBarPadding
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.overlay.BezelCutoutSpec
import com.stormwindos.emulator.ui.emulator.overlay.CustomGameControlOverlay
import com.stormwindos.emulator.ui.emulator.overlay.CustomProfileEditorOverlay
import com.stormwindos.emulator.ui.emulator.overlay.GameControlCatalog
import com.stormwindos.emulator.ui.emulator.overlay.GameControlProfile
import com.stormwindos.emulator.ui.emulator.overlay.GameControlProfileManagerDialog
import com.stormwindos.emulator.ui.emulator.overlay.GameControlProfileStore
import com.stormwindos.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormwindos.emulator.model.GamepadAxisBinding
import com.stormwindos.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormwindos.emulator.ui.emulator.overlay.OverlayTopIconBar
import com.stormwindos.emulator.ui.emulator.overlay.PlayfieldLayoutSolver
import com.stormwindos.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.STORM_RW_WHEEL_RADIUS_DP
import com.stormwindos.emulator.ui.emulator.overlay.StormRewindRadialMenu
import com.stormwindos.emulator.ui.emulator.overlay.StormRewindRadialState
import com.stormwindos.emulator.ui.emulator.overlay.StormSpeedRadialMenu
import com.stormwindos.emulator.ui.emulator.overlay.StormSpeedRadialState
import com.stormwindos.emulator.ui.emulator.overlay.VirtualGamepadOverlay
import com.stormwindos.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormwindos.emulator.ui.emulator.overlay.formatSpeedPresetLabel
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.bezel.BezelOverlayView
import com.stormwindos.emulator.ui.emulator.shader.RetroArchShaderEditorDialog
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormwindos.emulator.ui.emulator.skin.UnifiedSkinBezelDialog
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.ra.GameAchievementsDialog
import com.stormwindos.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormwindos.emulator.ui.settings.SettingsActivity
import com.stormwindos.emulator.ui.settings.WindosInputPrefs
import com.stormwindos.emulator.ui.settings.WindosPhysicalAction
import com.stormwindos.emulator.ui.splash.Console3DBootScreen
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.Theme
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.vulkandriver.VulkanDriverRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import ru.stormgames.windos.CompilerStats
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.LockSupport
import java.util.concurrent.locks.ReentrantLock
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.withLock
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

class EmulatorActivity : AppCompatActivity(), SensorEventListener {
    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"
        const val EXTRA_ROM_PATH = "extra_rom_path"
        const val EXTRA_PLATFORM = "extra_platform"
        private const val APP_VERSION_STAMP = "1.10.0"
        private const val FRAME_DURATION_NS = 16_666_667L
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val activityExceptionHandler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("StormEmu", "Uncaught coroutine error", throwable)
    }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + activityExceptionHandler)
    private val coreLock = ReentrantLock()
    private val vkLock = ReentrantLock()

    private var nativeHandle: Long = 0L
    private var romEntry: RomEntry? = null
    private var activeSystem: ConsoleSystem = ConsoleSystem.MS_DOS
    private var glView: GLSurfaceView? = null
    private var vkView: SurfaceView? = null

    private val useVulkanState = mutableStateOf(false)
    private val vulkanReady = AtomicBoolean(false)
    private val pendingVkRender = AtomicBoolean(false)
    private val vkFailureStreak = AtomicInteger(0)
    @Volatile private var displayRefreshHz: Float = 60f
    @Volatile private var lastPauseToggleMs: Long = 0L
    @Volatile private var activeGraphicsBackend: Int = 0
    @Volatile private var activeCustomDriverPath: String = ""

    private val isPaused = AtomicBoolean(false)
    private val isRunning = AtomicBoolean(false)
    private val touchKeyMask = AtomicInteger(0)
    private val physicalKeyMask = Array(2) { AtomicInteger(0) }
    private val physLx = ShortArray(2)
    private val physLy = ShortArray(2)
    private val physRx = ShortArray(2)
    private val physRy = ShortArray(2)
    @Volatile private var cachedBindings: List<List<Pair<WindosPhysicalAction, Int>>> = listOf(emptyList(), emptyList())
    @Volatile private var connectedPadIds: List<Int> = emptyList()
    private val activeAxisActions = Array(2) { HashSet<WindosPhysicalAction>() }
    private val deviceAxisBaselines = HashMap<Int, MutableMap<Int, Float>>()
    private var emuThread: Thread? = null
    private var sessionStartMs = 0L
    private var currentDiskIndex = 0

    private var sensorManager: SensorManager? = null
    private var powerManager: PowerManager? = null
    private var thermalListenerObj: Any? = null
    private val isThermalThrottled = AtomicBoolean(false)
    @Volatile private var isActivityResumed = false
    @Volatile private var touchLx: Short = 0
    @Volatile private var touchLy: Short = 0
    @Volatile private var touchRx: Short = 0
    @Volatile private var touchRy: Short = 0
    @Volatile private var activeDepth3dMode = 0
    @Volatile private var activeVfx1HeadTracking = false
    @Volatile private var depthUsesRotationVector = false
    @Volatile private var vrUsesRotationVector = false
    @Volatile private var hasDepthBaseline = false
    @Volatile private var baseDepthPitch = 0f
    @Volatile private var baseDepthRoll = 0f
    @Volatile private var smoothDepthTiltX = 0f
    @Volatile private var smoothDepthTiltY = 0f
    @Volatile private var hasVrBaseline = false
    @Volatile private var baseVrYaw = 0f
    @Volatile private var baseVrPitch = 0f
    @Volatile private var baseVrRoll = 0f
    @Volatile private var vfx1GyroYaw = 0f
    @Volatile private var vfx1GyroPitch = 0f
    @Volatile private var vfx1GyroRoll = 0f
    @Volatile private var lastGyroTimestampNs = 0L
    private val depthRotMatrix = FloatArray(9)
    private val depthRemappedMatrix = FloatArray(9)
    private val depthOrientAngles = FloatArray(3)

    private val showBootSplashState = mutableStateOf(false)
    private val showPauseMenuState = mutableStateOf(false)
    private val rewindActiveState = mutableStateOf(false)
    private val fastForwardState = mutableStateOf(false)
    private val rewindLock = Any()
    private val rewindRing = StormWindosCompressedRewindRing()
    private var rewindCaptureCounter = 0
    private val rewindStepper = RewindSpeedStepper()
    private var lastPeriodicSaveMs = 0L
    private val autoSavedOnExit = AtomicBoolean(false)
    private val isGamepadConnectedState = mutableStateOf(false)
    private var inputManager: InputManager? = null
    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshConnectedGamepads()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshConnectedGamepads()
        override fun onInputDeviceChanged(deviceId: Int) = refreshConnectedGamepads()
    }

    private fun refreshConnectedGamepads() {
        val ids = runCatching {
            InputDevice.getDeviceIds().filter { id ->
                val d = InputDevice.getDevice(id) ?: return@filter false
                if (d.isVirtual) return@filter false
                val src = d.sources
                val isPad = ((src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) ||
                    ((src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
                isPad && d.hasKeys(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_DPAD_UP).any { it }
            }
        }.getOrDefault(emptyList())
        connectedPadIds = ids
        isGamepadConnectedState.value = ids.isNotEmpty()
    }

    private fun refreshPhysicalBindingsCache() {
        cachedBindings = listOf(0, 1).map { port ->
            WindosPhysicalAction.entries.map { act ->
                act to WindosInputPrefs.getKeyCode(this, act, port)
            }
        }
    }

    private fun resolveNativePortForDevice(deviceId: Int): Int {
        val ids = connectedPadIds
        val idx = ids.indexOf(deviceId)
        val rawPort = if (idx >= 1) 1 else 0
        return if (WindosPrefs.swapPlayersState.value) (1 - rawPort) else rawPort
    }

    private fun handleSystemBackPressed() {
        when {
            showBootSplashState.value -> showBootSplashState.value = false
            showInGameCheatsState.value -> showInGameCheatsState.value = false
            showAchievementsState.value -> showAchievementsState.value = false
            showRamFinderState.value -> showRamFinderState.value = false
            showMultiplayerState.value -> showMultiplayerState.value = false
            showControlProfileManagerState.value -> showControlProfileManagerState.value = false
            showCustomProfileEditorState.value -> showCustomProfileEditorState.value = false
            showBezelPickerState.value -> showBezelPickerState.value = false
            showSkinPickerState.value -> showSkinPickerState.value = false
            showShaderEditorState.value -> showShaderEditorState.value = false
            showOverlayPickerState.value -> showOverlayPickerState.value = false
            showRaAccountState.value -> showRaAccountState.value = false
            else -> togglePauseMenu()
        }
    }
    private val showSkinPickerState = mutableStateOf(false)
    private val showBezelPickerState = mutableStateOf(false)
    private val showShaderEditorState = mutableStateOf(false)
    private val showOverlayPickerState = mutableStateOf(false)
    private val activeBezelGraphicsState = mutableStateOf<LoadedBezelGraphics?>(null)
    private val showInGameCheatsState = mutableStateOf(false)
    private val showAchievementsState = mutableStateOf(false)
    private val showRaAccountState = mutableStateOf(false)
    private val showRamFinderState = mutableStateOf(false)
    private val showMultiplayerState = mutableStateOf(false)
    private val showVirtualKeyboardState = mutableStateOf(false)
    private val touchMouseEnabledState = mutableStateOf(false)
    private val activeGameProfileState = mutableStateOf<GameControlProfile?>(null)
    private val useCustomOverlayState = mutableStateOf(false)
    private val showControlProfileManagerState = mutableStateOf(false)
    private val showCustomProfileEditorState = mutableStateOf(false)
    private val activeCoreLabelState = mutableStateOf("STORM CORE")
    private val activeBackendLabelState = mutableStateOf("GLES3")
    @Volatile private var lastFrameSeq: Long = -1L
    private val diskCountState = mutableIntStateOf(0)
    private val raSessionState = mutableStateOf<RaGameSession?>(null)
    private val raLoadingState = mutableStateOf(false)
    private val statusToastState = mutableStateOf<String?>(null)
    private val compilerStatsState = mutableStateOf(CompilerStats())
    private val fpsCounterState = mutableIntStateOf(60)
    private val videoWidthState = mutableIntStateOf(640)
    private val videoHeightState = mutableIntStateOf(400)

    private data class ViewportSnapshot(
        val system: ConsoleSystem,
        val nativeW: Int,
        val nativeH: Int,
        val safeLeftPx: Float,
        val safeTopPx: Float,
        val safeRightPx: Float,
        val safeBottomPx: Float,
        val controlsVisible: Boolean,
        val hotkeysVisible: Boolean,
        val topBarReservePx: Float,
        val bottomHotkeysReservePx: Float,
        val densityPxPerDp: Float,
        val activeBezel: LoadedBezelGraphics?,
        val bezelAutoFitScreen: Boolean,
        val bezelPortraitAutoAdapt: Boolean,
        val showGameplayTouch: Boolean,
    )

    @Volatile private var glVpX = 0
    @Volatile private var glVpY = 0
    @Volatile private var vkVpY = 0
    @Volatile private var glVpW = 1
    @Volatile private var glVpH = 1
    @Volatile private var glSurfaceW = 1
    @Volatile private var glSurfaceH = 1
    @Volatile private var activeContainerW = 0
    @Volatile private var activeContainerH = 0
    @Volatile private var activeScreenRect: Rect? = null
    @Volatile private var activeScreenHidden = false
    @Volatile private var activeViewportSnapshot: ViewportSnapshot? = null
    @Volatile private var activeRotationDeg = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        WindosPrefs.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        AppThemeManager.applyImmersiveFullscreen(this)

        val rom = parseIntentRom() ?: run {
            Toast.makeText(this, getString(R.string.toast_open_rom_fail), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        romEntry = rom
        activeSystem = rom.system
        val gameKey = GameControlProfileStore.canonicalGameKey(rom)
        val autoLoadedProfile = GameControlProfileStore.getBoundProfileForGame(this, gameKey)
        activeGameProfileState.value = autoLoadedProfile
        useCustomOverlayState.value = autoLoadedProfile != null &&
            GameControlProfileStore.isCustomOverlayEnabledForGame(this, gameKey)
        touchMouseEnabledState.value = WindosPrefs.getOverlayProfile(activeSystem).directTouchMouse ||
            activeSystem.isWindows

        val defaultPrefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        showBootSplashState.value = !defaultPrefs.getBoolean("skip_bios", true)

        if (activeSystem.isMsx) {
            videoWidthState.intValue = 256
            videoHeightState.intValue = 212
        } else {
            videoWidthState.intValue = 640
            videoHeightState.intValue = 400
        }

        RomRepository.ensureRuntimeAssetsExtracted(this)
        ShaderRepository.ensureExtracted(this)

        val perGameInit = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) } ?: com.stormwindos.emulator.model.PerGameWindosConfig()
        val initOverlay = WindosPrefs.getOverlayProfile(activeSystem)
        val initShaderPath = perGameInit.shaderPathOverride.ifBlank { initOverlay.retroArchShaderPath }
        runCatching { NativeCore.nativeSetRetroArchShader(initShaderPath) }

        refreshDisplayHz()
        val backendPref = if (perGameInit.rendererOverride in 1..2) perGameInit.rendererOverride else WindosPrefs.rendererBackendState.intValue
        activeGraphicsBackend = backendPref
        activeCustomDriverPath = WindosPrefs.getActiveVulkanDriverPath()
        val wantVulkan = (backendPref != 2) && runCatching { NativeCore.nativeIsVulkanSupported() }.getOrDefault(false)
        useVulkanState.value = wantVulkan
        activeBackendLabelState.value = if (wantVulkan) "Vulkan" else "GLES3"
        refreshTelemetryAsync(wantVulkan)

        inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager
        refreshConnectedGamepads()
        refreshPhysicalBindingsCache()
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    handleSystemBackPressed()
                }
            },
        )
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager

        // Single active video surface allocation: create GL or Vulkan view lazily on demand
        // (avoids allocating both EGL and Vulkan surfaces concurrently on Android 13 / Mali TV boxes).

        setContent {
            val rawOverlayProfile = WindosPrefs.getOverlayProfile(activeSystem)
            val perGame = remember(romEntry?.id) {
                romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) } ?: com.stormwindos.emulator.model.PerGameWindosConfig()
            }
            val overlayProfile = remember(rawOverlayProfile, perGame) {
                rawOverlayProfile.copy(
                    shaderOverlay = if (perGame.filterOverride >= 0) perGame.filterOverride else rawOverlayProfile.shaderOverlay,
                    retroArchShaderPath = perGame.shaderPathOverride.ifBlank { rawOverlayProfile.retroArchShaderPath },
                    bezelId = perGame.bezelIdOverride.ifBlank { rawOverlayProfile.bezelId },
                    layoutPreset = perGame.overlayPresetOverride.ifBlank { rawOverlayProfile.layoutPreset },
                    buttonStyle = perGame.buttonStyleOverride.ifBlank { rawOverlayProfile.buttonStyle },
                    portraitScreen = if (perGame.aspectOverride >= 0) rawOverlayProfile.portraitScreen.copy(aspectMode = perGame.aspectOverride) else rawOverlayProfile.portraitScreen,
                    landscapeScreen = if (perGame.aspectOverride >= 0) rawOverlayProfile.landscapeScreen.copy(aspectMode = perGame.aspectOverride) else rawOverlayProfile.landscapeScreen,
                )
            }
            val systemThemeOverride = remember(overlayProfile.uiThemeKey) {
                overlayProfile.uiThemeKey.takeIf { it.isNotBlank() }?.let { Theme.fromPreference(it) }
            }
            StormWatermelonTheme(themeOverride = systemThemeOverride) {
                val skinKey = perGame.skinKeyOverride.ifBlank { WindosPrefs.getSkinKey(activeSystem) }
                val skinDim = WindosPrefs.getSkinDimming(activeSystem)
                val skinId = remember(skinKey, activeSystem) { WindosSkinId.fromKey(skinKey, activeSystem) }
                val isVulkanActive = useVulkanState.value
                val showKbd by showVirtualKeyboardState
                val touchMouse by touchMouseEnabledState
                val showBootSplash by showBootSplashState
                val vfx1VrMode = WindosPrefs.vfx1VrModeState.intValue
                val raSession = raSessionState.value
                val raBadge = remember(raSession) {
                    raSession?.takeIf { it.totalCount > 0 }?.let { "${it.unlockedCount}/${it.totalCount}" }
                }

                LaunchedEffect(overlayProfile.retroArchShaderPath) {
                    runCatching { NativeCore.nativeSetRetroArchShader(overlayProfile.retroArchShaderPath) }
                    requestVideoRender()
                }

                val autoSkinBezel = WindosPrefs.autoSkinBezelOrientationState.value
                LaunchedEffect(overlayProfile.bezelId, activeSystem, autoSkinBezel) {
                    val targetBezelId = if (autoSkinBezel && overlayProfile.bezelId.isBlank()) {
                        val platDir = if (activeSystem == ConsoleSystem.SPECTRAVIDEO_SV318) "spectravideo" else activeSystem.name.lowercase()
                        "${platDir}__hardware_art"
                    } else {
                        overlayProfile.bezelId
                    }
                    activeBezelGraphicsState.value = BezelRepository.loadBezelGraphics(this@EmulatorActivity, targetBezelId)
                }

                LaunchedEffect(
                    overlayProfile.shaderOverlay,
                    WindosPrefs.resolutionScaleState.intValue,
                    WindosPrefs.fsrModeState.intValue,
                    WindosPrefs.fsrQualityState.intValue,
                    WindosPrefs.rcasSharpnessState.value,
                    WindosPrefs.depth3dModeState.intValue,
                    WindosPrefs.depth3dStrengthState.value,
                    WindosPrefs.vfx1VrModeState.intValue,
                    WindosPrefs.vfx1HeadTrackingState.value,
                ) {
                    syncPostProcessConfig()
                    requestVideoRender()
                }

                LaunchedEffect(Unit) {
                    while (true) {
                        delay(750L)
                        if (!isPaused.get() && nativeHandle != 0L && WindosPrefs.showCompilerTelemetryState.value) {
                            compilerStatsState.value = coreLock.withLock {
                                if (nativeHandle != 0L) NativeCore.getCompilerStats(nativeHandle) else CompilerStats()
                            }
                        }
                    }
                }

                val rwRadialState = remember { StormRewindRadialState() }
                val ffRadialState = remember { StormSpeedRadialState(STORM_FF_SPEED_PRESETS) }
                val haptic = LocalHapticFeedback.current
                BackHandler {
                    when {
                        rwRadialState.visible -> rwRadialState.dismiss()
                        ffRadialState.visible -> ffRadialState.dismiss()
                        else -> handleSystemBackPressed()
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    val density = LocalDensity.current
                    val wPx = with(density) { maxWidth.toPx() }.roundToInt().coerceAtLeast(1)
                    val hPx = with(density) { maxHeight.toPx() }.roundToInt().coerceAtLeast(1)
                    val isLandscape = wPx > hPx
                    val activeScreenCfg = if (isLandscape) overlayProfile.landscapeScreen else overlayProfile.portraitScreen
                    val layoutDirection = LocalLayoutDirection.current
                    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    val safeLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
                    val safeTopPx = safeInsets.getTop(density).toFloat()
                    val safeRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
                    val safeBottomPx = safeInsets.getBottom(density).toFloat()

                    val hideGameplayForGamepad = WindosPrefs.hideTouchOnGamepadState.value && isGamepadConnectedState.value
                    val showGameplayTouch = WindosPrefs.showTouchControlsState.value && !hideGameplayForGamepad
                    val showHotkeyBarTouch = WindosPrefs.showTouchControlsState.value &&
                        (!hideGameplayForGamepad || WindosPrefs.keepHotkeysOnGamepadState.value)

                    val activeLayout = if (isLandscape) overlayProfile.landscapeLayout else overlayProfile.portraitLayout
                    val (leftCtrlReserve, rightCtrlReserve, portraitCtrlTop) = remember(
                        wPx, hPx, activeLayout, overlayProfile.overlayScale,
                        overlayProfile.hiddenControls, overlayProfile.showRightStick,
                        overlayProfile.leftHanded, density.density,
                    ) {
                        BezelLayoutMath.computeControlReserveBounds(
                            containerW = wPx.toFloat(),
                            containerH = hPx.toFloat(),
                            layout = activeLayout,
                            overlayScale = overlayProfile.overlayScale,
                            hiddenControls = overlayProfile.hiddenControls,
                            showRightStick = overlayProfile.showRightStick,
                            densityPxPerDp = density.density,
                            leftHanded = overlayProfile.leftHanded,
                        )
                    }

                    LaunchedEffect(activeScreenCfg.rotationDeg) {
                        activeRotationDeg = activeScreenCfg.rotationDeg
                        requestVideoRender()
                    }

                    val activeBezel = if (autoSkinBezel && !isLandscape) null else activeBezelGraphicsState.value
                    val bezelPlan = remember(
                        activeBezel,
                        wPx,
                        hPx,
                        overlayProfile.bezelAutoFitScreen,
                        overlayProfile.bezelPortraitAutoAdapt,
                        overlayProfile.showVirtualControls,
                        activeScreenCfg.aspectMode,
                        videoWidthState.intValue,
                        videoHeightState.intValue,
                        safeLeftPx,
                        safeTopPx,
                        safeRightPx,
                        safeBottomPx,
                    ) {
                        val bez = activeBezel ?: return@remember null
                        val isPort = hPx > wPx
                        val usePortImg = isPort && bez.portraitBitmap != null
                        val bmp = if (usePortImg) bez.portraitBitmap!! else (bez.landscapeBitmap ?: bez.portraitBitmap)
                        val cut = if (usePortImg) (bez.entry.portraitCutout ?: bez.entry.cutout) else bez.entry.cutout
                        BezelLayoutMath.computePlan(
                            containerW = wPx.toFloat(),
                            containerH = hPx.toFloat(),
                            imgW = bmp?.width ?: bez.entry.width,
                            imgH = bmp?.height ?: bez.entry.height,
                            cutout = cut,
                            hasDedicatedPortrait = usePortImg,
                            portraitAutoAdapt = overlayProfile.bezelPortraitAutoAdapt,
                            showVirtualControls = overlayProfile.showVirtualControls && showGameplayTouch,
                            nativeW = videoWidthState.intValue,
                            nativeH = videoHeightState.intValue,
                            aspectMode = activeScreenCfg.aspectMode,
                            leftPillarColorArgb = bez.leftPillarColorArgb,
                            rightPillarColorArgb = bez.rightPillarColorArgb,
                            safeLeftPx = safeLeftPx,
                            safeTopPx = safeTopPx,
                            safeRightPx = safeRightPx,
                            safeBottomPx = safeBottomPx,
                        )
                    }

                    val topBarResPx = 0f
                    val bottomHotkeysResPx = if (!isLandscape && overlayProfile.showVirtualControls && showHotkeyBarTouch) {
                        with(density) { (48.dp + 12.dp).toPx() }
                    } else {
                        0f
                    }
                    val effPortraitCtrlTop = portraitCtrlTop.coerceAtLeast(safeTopPx + bottomHotkeysResPx + 120f)
                    val isFullscreenMode = activeScreenCfg.screenPreset == 1 ||
                        activeScreenCfg.screenPreset == 2 ||
                        (activeScreenCfg.useCustom && activeScreenCfg.widthFraction >= 0.96f && activeScreenCfg.heightFraction >= 0.88f)
                    val chassisEnabled = if (autoSkinBezel) !isLandscape else WindosPrefs.enable3dChassisState.value
                    val effectiveSkinId = if (activeBezel != null || !chassisEnabled || (isFullscreenMode && activeScreenCfg.hideSkinInFullscreen)) {
                        WindosSkinId.NONE
                    } else {
                        skinId
                    }

                    val solvedLayout = remember(
                        wPx, hPx, isLandscape, activeSystem, effectiveSkinId, activeScreenCfg,
                        bezelPlan, overlayProfile.bezelAutoFitScreen,
                        videoWidthState.intValue, videoHeightState.intValue,
                        safeLeftPx, safeTopPx, safeRightPx, safeBottomPx,
                        density.density, activeBezel,
                    ) {
                        val bezSpec = activeBezel?.entry?.let { ent ->
                            val pc = ent.portraitCutout ?: ent.cutout
                            BezelCutoutSpec(
                                left = ent.cutout.left,
                                top = ent.cutout.top,
                                right = ent.cutout.right,
                                bottom = ent.cutout.bottom,
                                portraitLeft = pc.left,
                                portraitTop = pc.top,
                                portraitRight = pc.right,
                                portraitBottom = pc.bottom,
                            )
                        }
                        PlayfieldLayoutSolver.solve(
                            containerW = wPx,
                            containerH = hPx,
                            nativeW = videoWidthState.intValue,
                            nativeH = videoHeightState.intValue,
                            system = activeSystem,
                            skinId = effectiveSkinId,
                            aspectMode = activeScreenCfg.aspectMode,
                            customScreen = activeScreenCfg,
                            safeLeftPx = safeLeftPx,
                            safeTopPx = safeTopPx,
                            safeRightPx = safeRightPx,
                            safeBottomPx = safeBottomPx,
                            densityPx = density.density,
                            bezelCutout = bezSpec,
                        )
                    }

                    val screenRect = if (bezelPlan != null && overlayProfile.bezelAutoFitScreen) {
                        bezelPlan.viewportRect
                    } else {
                        solvedLayout.gameRect
                    }

                    SideEffect {
                        activeContainerW = wPx
                        activeContainerH = hPx
                        activeScreenRect = screenRect
                        activeScreenHidden = activeScreenCfg.screenHidden
                        activeViewportSnapshot = ViewportSnapshot(
                            system = activeSystem,
                            nativeW = videoWidthState.intValue,
                            nativeH = videoHeightState.intValue,
                            safeLeftPx = safeLeftPx,
                            safeTopPx = safeTopPx,
                            safeRightPx = safeRightPx,
                            safeBottomPx = safeBottomPx,
                            controlsVisible = overlayProfile.showVirtualControls && showGameplayTouch && !showKbd,
                            hotkeysVisible = overlayProfile.showVirtualControls && showHotkeyBarTouch,
                            topBarReservePx = topBarResPx,
                            bottomHotkeysReservePx = bottomHotkeysResPx,
                            densityPxPerDp = density.density,
                            activeBezel = activeBezel,
                            bezelAutoFitScreen = overlayProfile.bezelAutoFitScreen,
                            bezelPortraitAutoAdapt = overlayProfile.bezelPortraitAutoAdapt,
                            showGameplayTouch = showGameplayTouch,
                        )
                        glVpX = screenRect.left.roundToInt()
                        glVpY = (hPx - screenRect.bottom).roundToInt().coerceAtLeast(0)
                        vkVpY = screenRect.top.roundToInt().coerceAtLeast(0)
                        glVpW = screenRect.width.roundToInt().coerceAtLeast(1)
                        glVpH = screenRect.height.roundToInt().coerceAtLeast(1)
                    }

                    if (activeScreenCfg.screenHidden) {
                        SideEffect {
                            glVpX = 0
                            glVpY = 0
                            vkVpY = 0
                            glVpW = 0
                            glVpH = 0
                        }
                    } else if (isVulkanActive) {
                        AndroidView(factory = { ensureVkView() }, modifier = Modifier.fillMaxSize())
                    } else {
                        AndroidView(factory = { ensureGlView() }, modifier = Modifier.fillMaxSize())
                    }

                    if (!activeScreenCfg.screenHidden && activeBezel != null && bezelPlan != null) {
                        BezelOverlayView(
                            graphics = activeBezel,
                            plan = bezelPlan,
                            opacity = overlayProfile.bezelOpacity,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (effectiveSkinId != WindosSkinId.NONE) {
                        ConsoleSkinOverlayView(
                            skin = effectiveSkinId,
                            screenRect = activeScreenCfg,
                            isLandscape = isLandscape,
                            dimmingPct = skinDim,
                            modifier = Modifier.fillMaxSize(),
                            skinKeyOverride = skinKey,
                            resolvedScreenRect = screenRect,
                        )
                    }

                    val activeGameProfile = activeGameProfileState.value
                    val useCustomOverlay = useCustomOverlayState.value && activeGameProfile != null
                    val showProfileEditor = showCustomProfileEditorState.value
                    val onToggleOverlayModeAction: () -> Unit = {
                        if (useCustomOverlayState.value) {
                            useCustomOverlayState.value = false
                            GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, false)
                            showToast(getString(R.string.overlay_mode_standard))
                        } else {
                            val ensured = activeGameProfileState.value
                                ?: GameControlProfileStore.getOrCreateDefaultProfileForGame(this@EmulatorActivity, rom)
                            activeGameProfileState.value = ensured
                            useCustomOverlayState.value = true
                            GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, ensured.id)
                            GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                            showToast("${getString(R.string.overlay_mode_custom)}: ${ensured.name}")
                        }
                    }

                    val onToggleMouseModeAction: () -> Unit = {
                        val nextAbs = !overlayProfile.mouseAbsoluteMode
                        val nextProfile = overlayProfile.copy(mouseAbsoluteMode = nextAbs)
                        WindosPrefs.saveOverlayProfile(activeSystem, nextProfile)
                        val modeText = if (nextAbs) "ABS" else "REL"
                        showToast("${getString(R.string.ctrl_icon_mouse)}: $modeText")
                    }

                    if (!showProfileEditor && (showGameplayTouch || showHotkeyBarTouch)) {
                        if (useCustomOverlay && activeGameProfile != null) {
                            CustomGameControlOverlay(
                                system = activeSystem,
                                profile = activeGameProfile,
                                isLandscape = isLandscape,
                                showVirtualKeyboard = showKbd,
                                touchMouseEnabled = touchMouse,
                                mouseSensitivity = overlayProfile.mouseSensitivity,
                                mouseAbsoluteMode = overlayProfile.mouseAbsoluteMode,
                                screenRect = screenRect,
                                hotkeysOnly = hideGameplayForGamepad,
                                onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                                onToggleMouse = {
                                    val next = !touchMouseEnabledState.value
                                    touchMouseEnabledState.value = next
                                    val stateLabel = getString(if (next) R.string.enabled else R.string.disabled)
                                    showToast("${getString(R.string.ctrl_direct_touch_mouse)}: $stateLabel")
                                },
                                onToggleMouseMode = onToggleMouseModeAction,
                                onGamepadMaskChanged = { mask ->
                                    touchKeyMask.set(mask)
                                    pushCombinedKeys()
                                },
                                onAnalogAxesChanged = { lx, ly, rx, ry ->
                                    touchLx = (lx.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchLy = (ly.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchRx = (rx.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchRy = (ry.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    pushCombinedKeys()
                                },
                                onSendRetroKey = { retroKey, pressed, unicodeChar ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, pressed, unicodeChar, 0)
                                    }
                                },
                                onSendMouseDelta = { dx, dy, buttonsMask ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendMouseEvent(nativeHandle, dx, dy, 0, 0, overlayProfile.mouseAbsoluteMode, buttonsMask, 0)
                                    }
                                },
                                onSendMouseAbs = { absX, absY, buttonsMask ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendMouseEvent(nativeHandle, 0, 0, absX, absY, true, buttonsMask, 0)
                                    }
                                },
                                onSendMouseWheel = { wheelDelta ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendMouseEvent(nativeHandle, 0, 0, 0, 0, overlayProfile.mouseAbsoluteMode, 0, wheelDelta)
                                    }
                                },
                                onQuickSave = { saveStateSlot(1) },
                                onQuickLoad = { loadStateSlot(1) },
                                onToggleFastForward = { setFastForwardActive(!fastForwardState.value) },
                                onOpenMenu = { togglePauseMenu() },
                                onTakeScreenshot = { captureScreenshot() },
                                onSwapDisk = { swapNextDisk() },
                                onSendSpecialKey = { code -> sendSpecialKey(code) },
                            )
                        } else {
                            AnimatedVisibility(
                                visible = showGameplayTouch || showHotkeyBarTouch,
                                enter = fadeIn(tween(200)),
                                exit = fadeOut(tween(200)),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                            VirtualGamepadOverlay(
                                system = activeSystem,
                                profile = overlayProfile,
                                isLandscape = isLandscape,
                                dpadStyleOverride = perGame.dpadStyleOverride,
                                showVirtualKeyboard = showKbd,
                                touchMouseEnabled = touchMouse,
                                mouseAbsoluteMode = overlayProfile.mouseAbsoluteMode,
                                screenRect = screenRect,
                                hotkeysOnly = hideGameplayForGamepad,
                                onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                                onToggleMouse = {
                                    val next = !touchMouseEnabledState.value
                                    touchMouseEnabledState.value = next
                                    val stateLabel = getString(if (next) R.string.enabled else R.string.disabled)
                                    showToast("${getString(R.string.ctrl_direct_touch_mouse)}: $stateLabel")
                                },
                                onToggleMouseMode = onToggleMouseModeAction,
                                onGamepadMaskChanged = { mask ->
                                    touchKeyMask.set(mask)
                                    pushCombinedKeys()
                                },
                                onAnalogAxesChanged = { lx, ly, rx, ry ->
                                    touchLx = (lx.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchLy = (ly.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchRx = (rx.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    touchRy = (ry.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                                    pushCombinedKeys()
                                },
                                onSendRetroKey = { retroKey, pressed, unicodeChar ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, pressed, unicodeChar, 0)
                                    }
                                },
                                onSendMouseDelta = { dx, dy, buttonsMask ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendMouseEvent(nativeHandle, dx, dy, 0, 0, overlayProfile.mouseAbsoluteMode, buttonsMask, 0)
                                    }
                                },
                                onSendMouseAbs = { absX, absY, buttonsMask ->
                                    if (nativeHandle != 0L) {
                                        NativeCore.nativeSendMouseEvent(nativeHandle, 0, 0, absX, absY, true, buttonsMask, 0)
                                    }
                                },
                                onOpenMenu = { togglePauseMenu() },
                                onQuickSave = { saveStateSlot(1) },
                                onQuickLoad = { loadStateSlot(1) },
                                onSendSpecialKey = { code -> sendSpecialKey(code) },
                                onResetVrHead = { resetVfx1HeadTracking() },
                                onToggleVrMode = { cycleVrMode() },
                                onSwapDisk = { swapNextDisk() },
                                skinId = effectiveSkinId,
                                skinKeyOverride = skinKey,
                            )
                            }
                        }

                        if (overlayProfile.showVirtualControls && showHotkeyBarTouch) {
                            OverlayTopIconBar(
                                buttonStyleKey = overlayProfile.buttonStyle,
                                alpha = overlayProfile.overlayAlpha,
                                touchMouseEnabled = touchMouse,
                                showVirtualKeyboard = showKbd,
                                useCustomOverlay = useCustomOverlay,
                                hasCustomProfile = activeGameProfile != null,
                                onOpenMenu = { togglePauseMenu() },
                                onQuickSave = { saveStateSlot(1) },
                                onQuickLoad = { loadStateSlot(1) },
                                onToggleMouse = {
                                    val next = !touchMouseEnabledState.value
                                    touchMouseEnabledState.value = next
                                    val stateLabel = getString(if (next) R.string.enabled else R.string.disabled)
                                    showToast("${getString(R.string.ctrl_direct_touch_mouse)}: $stateLabel")
                                },
                                onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                                onToggleOverlayMode = onToggleOverlayModeAction,
                                onOpenProfileManager = {
                                    setPaused(true)
                                    showControlProfileManagerState.value = true
                                },
                                onEditCustomProfile = {
                                    val ensured = activeGameProfileState.value
                                        ?: GameControlProfileStore.getOrCreateDefaultProfileForGame(this@EmulatorActivity, rom)
                                    activeGameProfileState.value = ensured
                                    useCustomOverlayState.value = true
                                    GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, ensured.id)
                                    GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                                    showCustomProfileEditorState.value = true
                                },
                                modifier = Modifier.align(Alignment.TopCenter),
                                profile = overlayProfile,
                                screenRect = screenRect,
                                portraitControlsTopPx = portraitCtrlTop,
                                rewindActive = rewindActiveState.value,
                                fastForwardActive = fastForwardState.value,
                                diskCount = diskCountState.intValue,
                                onRewindChange = { active -> setRewindActive(active) },
                                onToggleFastForward = { setFastForwardActive(!fastForwardState.value) },
                                onFastForwardChange = { active -> setFastForwardActive(active) },
                                onTakeScreenshot = { captureScreenshot() },
                                onSwapDisk = { swapNextDisk() },
                                onCycleLeftControlMode = {
                                    val cur = if (overlayProfile.leftControlMode in 0..2) overlayProfile.leftControlMode else if (overlayProfile.useAnalogLeftStick) 1 else 0
                                    val next = (cur + 1) % 3
                                    WindosPrefs.saveOverlayProfile(
                                        activeSystem,
                                        overlayProfile.copy(leftControlMode = next, useAnalogLeftStick = next != 0),
                                    )
                                },
                                onToggleLeftHanded = {
                                    WindosPrefs.saveOverlayProfile(
                                        activeSystem,
                                        overlayProfile.copy(leftHanded = !overlayProfile.leftHanded),
                                    )
                                },
                                onRewindRadialStart = { anchor ->
                                    ffRadialState.dismiss()
                                    rwRadialState.openFromAnchor(anchor)
                                },
                                onRewindRadialMove = { ptr ->
                                    val wheelRadPx = with(density) { STORM_RW_WHEEL_RADIUS_DP.toPx() }
                                    rwRadialState.updateDragPointer(ptr, wheelRadPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onRewindRadialEnd = {
                                    rwRadialState.finishDragRelease { chosen ->
                                        WindosPrefs.setRewindSpeed(chosen)
                                        showToast("${getString(R.string.rewind_speed_title)}: ${formatRewindSpeedLabel(chosen)}")
                                    }
                                },
                                onFastForwardRadialStart = { anchor ->
                                    rwRadialState.dismiss()
                                    ffRadialState.openFromAnchor(anchor)
                                },
                                onFastForwardRadialMove = { ptr ->
                                    val wheelRadPx = with(density) { STORM_RW_WHEEL_RADIUS_DP.toPx() }
                                    ffRadialState.updateDragPointer(ptr, wheelRadPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                },
                                onFastForwardRadialEnd = {
                                    ffRadialState.finishDragRelease { chosen ->
                                        WindosPrefs.setFastForwardMultiplier(chosen)
                                        showToast("${getString(R.string.pause_fast_forward)}: ${formatSpeedPresetLabel(chosen)}")
                                    }
                                },
                            )
                        }
                    }

                    StormRewindRadialMenu(
                        state = rwRadialState,
                        currentSpeed = WindosPrefs.rewindSpeedState.value,
                        accentColor = Color(0xFF00E5FF),
                        viewportW = wPx.toFloat(),
                        viewportH = hPx.toFloat(),
                        safeLeftPx = safeLeftPx,
                        safeTopPx = safeTopPx,
                        safeRightPx = safeRightPx,
                        safeBottomPx = safeBottomPx,
                        onSelectSpeed = { chosen ->
                            WindosPrefs.setRewindSpeed(chosen)
                            showToast("${getString(R.string.rewind_speed_title)}: ${formatRewindSpeedLabel(chosen)}")
                        },
                    )

                    StormSpeedRadialMenu(
                        state = ffRadialState,
                        title = getString(R.string.pause_fast_forward),
                        currentSpeed = WindosPrefs.fastForwardMultiplierState.value,
                        accentColor = Color(0xFFEF4444),
                        viewportW = wPx.toFloat(),
                        viewportH = hPx.toFloat(),
                        safeLeftPx = safeLeftPx,
                        safeTopPx = safeTopPx,
                        safeRightPx = safeRightPx,
                        safeBottomPx = safeBottomPx,
                        onSelectSpeed = { chosen ->
                            WindosPrefs.setFastForwardMultiplier(chosen)
                            showToast("${getString(R.string.pause_fast_forward)}: ${formatSpeedPresetLabel(chosen)}")
                        },
                    )

                    if (showProfileEditor && activeGameProfile != null) {
                        CustomProfileEditorOverlay(
                            profile = activeGameProfile,
                            isLandscape = isLandscape,
                            onSaveProfile = { updated ->
                                val saved = GameControlProfileStore.saveProfile(this@EmulatorActivity, updated)
                                GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, saved.id)
                                activeGameProfileState.value = saved
                                useCustomOverlayState.value = true
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                            },
                            onOpenProfileManager = {
                                showCustomProfileEditorState.value = false
                                showControlProfileManagerState.value = true
                            },
                            onExitEditor = {
                                showCustomProfileEditorState.value = false
                            },
                        )
                    }

                    // Isolated FPS & Compiler Telemetry Badge so 1Hz/2Hz updates never recompose the emulator Box
                    val fpsPos = WindosPrefs.fpsCounterPositionState.intValue.coerceIn(0, 3)
                    val fpsAlign = when (fpsPos) {
                        1 -> Alignment.TopEnd
                        2 -> Alignment.BottomStart
                        3 -> Alignment.BottomEnd
                        else -> Alignment.TopStart
                    }
                    val fpsIsTop = fpsPos == 0 || fpsPos == 1
                    FpsBadge(
                        fpsState = fpsCounterState,
                        compilerStatsState = compilerStatsState,
                        modifier = Modifier
                            .align(fpsAlign)
                            .then(if (fpsIsTop) Modifier.stormTopSystemBarPadding() else Modifier.stormBottomSystemBarPadding())
                            .stormHorizontalSafePadding()
                            .padding(
                                start = 10.dp,
                                end = 10.dp,
                                top = if (fpsIsTop) 52.dp else 10.dp,
                                bottom = if (fpsIsTop) 10.dp else 14.dp,
                            ),
                    )

                    statusToastState.value?.let { msg ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .stormBottomSystemBarPadding()
                                .stormHorizontalSafePadding()
                                .padding(bottom = 22.dp, start = 16.dp, end = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xEB1D5FD6), Color(0xEB2563EB))))
                                .border(1.5.dp, Color(0xCC60A5FA), RoundedCornerShape(14.dp))
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                        ) {
                            Text(msg, color = Color.White, fontSize = 13.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }

                    // Non-blocking 3D Console Boot Splash Overlay for all 10 platforms
                    if (showBootSplash && !showPauseMenuState.value) {
                        Console3DBootScreen(
                            system = activeSystem,
                            romTitle = rom.title.ifBlank { rom.fileName },
                            statusText = stringResource(R.string.boot_initializing),
                            versionLabel = APP_VERSION_STAMP,
                            onFinished = { showBootSplashState.value = false },
                        )
                    }


                    // Wave 2: Floating In-Game SGW Walkthrough Overlay (never pauses gameplay)
                    StormWalkthroughHudHost(
                        gameTitle = rom.title,
                        platformName = "MS-DOS",
                        sgwPlatformId = 136,
                        isRaHardcore = false,
                        onApplyCheat = null,
                    )

                    if (showPauseMenuState.value) {
                        PauseMenuOverlay(
                            rom = rom,
                            system = activeSystem,
                            sessionStartMs = sessionStartMs,
                            activeCoreName = activeCoreLabelState.value,
                            activeBackendLabel = activeBackendLabelState.value,
                            compilerStats = compilerStatsState.value,
                            showVirtualKeyboard = showKbd,
                            touchMouseEnabled = touchMouse,
                            diskCount = diskCountState.intValue,
                            vfx1VrMode = vfx1VrMode,
                            raSummaryBadge = raBadge,
                            customProfileBadge = if (useCustomOverlay) "ON" else null,
                            onResume = { setPaused(false) },
                            onQuickSave = { slot -> saveStateSlot(slot) },
                            onQuickLoad = { slot -> loadStateSlot(slot) },
                            onSaveSlot = { slot -> saveStateSlot(slot) },
                            onLoadSlot = { slot -> loadStateSlot(slot) },
                            onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                            onToggleMouse = {
                                val next = !touchMouseEnabledState.value
                                touchMouseEnabledState.value = next
                                val stateLabel = getString(if (next) R.string.enabled else R.string.disabled)
                                showToast("${getString(R.string.ctrl_direct_touch_mouse)}: $stateLabel")
                            },
                            onOpenControlProfiles = { showControlProfileManagerState.value = true },
                            onOpenBezelPicker = { showBezelPickerState.value = true },
                            onOpenShaderEditor = { showShaderEditorState.value = true },
                            onOpenSkinPicker = { showSkinPickerState.value = true },
                            onOpenOverlayPicker = { showOverlayPickerState.value = true },
                            onOpenLayoutEditor = {
                                val intent = Intent(this@EmulatorActivity, LayoutEditorActivity::class.java).apply {
                                    putExtra("system", activeSystem.name)
                                }
                                startActivity(intent)
                            },
                            onOpenCheats = { showInGameCheatsState.value = true },
                            onOpenAchievements = {
                                showAchievementsState.value = true
                                loadRetroAchievementsAsync(rom)
                            },
                            onOpenRamFinder = { showRamFinderState.value = true },
                            onOpenMultiplayer = { showMultiplayerState.value = true },
                            onSendSpecialKey = { code -> sendSpecialKey(code) },
                            onSwapDisk = { swapNextDisk() },
                            onChangeVrMode = { mode -> changeVrMode(mode) },
                            onConfigApplied = { applyRuntimeConfig() },
                            onTakeScreenshot = { captureScreenshot() },
                            onOpenSettings = {
                                startActivity(Intent(this@EmulatorActivity, SettingsActivity::class.java))
                            },
                            onReset = {
                                synchronized(rewindLock) { rewindRing.clear() }
                                coreLock.withLock {
                                    if (nativeHandle != 0L) NativeCore.nativeReset(nativeHandle)
                                }
                                setPaused(false)
                            },
                            onExit = {
                                performAutoSaveIfConfigured(force = true)
                                updatePlayTimeStats()
                                finish()
                            },
                        )
                    }

                    if (showInGameCheatsState.value) {
                        InGameCheatsDialog(
                            rom = rom,
                            onOpenRamFinder = { showRamFinderState.value = true },
                            onDismiss = { showInGameCheatsState.value = false },
                        )
                    }

                    if (showAchievementsState.value) {
                        GameAchievementsDialog(
                            gameTitleFallback = rom.title.ifBlank { rom.fileName },
                            session = raSessionState.value,
                            isLoading = raLoadingState.value,
                            raHardcoreActive = RaPrefs.raHardcoreState.value,
                            onToggleHardcoreMode = { wantHardcore ->
                                RaPrefs.setRaHardcore(wantHardcore)
                                if (wantHardcore) {
                                    coreLock.withLock {
                                        if (nativeHandle != 0L) NativeCore.nativeReset(nativeHandle)
                                    }
                                    showToast(getString(R.string.ra_switched_hardcore_toast))
                                }
                            },
                            onOpenLogin = {
                                showAchievementsState.value = false
                                showRaAccountState.value = true
                            },
                            onResumeGame = {
                                showAchievementsState.value = false
                                setPaused(false)
                            },
                            onDismiss = { showAchievementsState.value = false },
                        )
                    }

                    if (showRaAccountState.value) {
                        RetroAchievementsAccountDialog(
                            onHardcoreChanged = { wantHardcore ->
                                RaPrefs.setRaHardcore(wantHardcore)
                            },
                            onDismiss = {
                                showRaAccountState.value = false
                                if (RetroAchievementsClient.isLoggedIn()) {
                                    loadRetroAchievementsAsync(rom, force = true)
                                }
                            },
                        )
                    }

                    if (showMultiplayerState.value) {
                        MultiplayerDialog(
                            nativeHandle = nativeHandle,
                            onApplyNetplayOption = { k, v ->
                                coreLock.withLock {
                                    if (nativeHandle != 0L) NativeCore.nativeSetCoreOption(nativeHandle, k, v)
                                }
                            },
                            onDismiss = { showMultiplayerState.value = false },
                        )
                    }

                    if (showSkinPickerState.value) {
                        UnifiedSkinBezelDialog(
                            initialSystem = activeSystem,
                            initialSection = 0,
                            onBezelChanged = { sys, id ->
                                if (sys == activeSystem) {
                                    activityScope.launch {
                                        activeBezelGraphicsState.value = BezelRepository.loadBezelGraphics(this@EmulatorActivity, id)
                                        requestVideoRender()
                                    }
                                }
                            },
                            onDismiss = { showSkinPickerState.value = false },
                        )
                    }

                    if (showBezelPickerState.value) {
                        UnifiedSkinBezelDialog(
                            initialSystem = activeSystem,
                            initialSection = 1,
                            onBezelChanged = { sys, id ->
                                if (sys == activeSystem) {
                                    activityScope.launch {
                                        activeBezelGraphicsState.value = BezelRepository.loadBezelGraphics(this@EmulatorActivity, id)
                                        requestVideoRender()
                                    }
                                }
                            },
                            onDismiss = { showBezelPickerState.value = false },
                        )
                    }

                    if (showShaderEditorState.value) {
                        RetroArchShaderEditorDialog(
                            initialSystem = activeSystem,
                            onApplied = { sys, path ->
                                if (sys == activeSystem) {
                                    runCatching { NativeCore.nativeSetRetroArchShader(path) }
                                    requestVideoRender()
                                }
                            },
                            onDismiss = { showShaderEditorState.value = false },
                        )
                    }

                    if (showOverlayPickerState.value) {
                        OverlayPickerDialog(
                            initialSystem = activeSystem,
                            onShaderChanged = { sys, path ->
                                if (sys == activeSystem) {
                                    runCatching { NativeCore.nativeSetRetroArchShader(path) }
                                    requestVideoRender()
                                }
                            },
                            onDismiss = { showOverlayPickerState.value = false },
                        )
                    }

                    if (showRamFinderState.value) {
                        RamCheatFinderDialog(
                            system = activeSystem,
                            onDismiss = { showRamFinderState.value = false },
                        )
                    }

                    if (showControlProfileManagerState.value) {
                        GameControlProfileManagerDialog(
                            rom = rom,
                            activeProfile = activeGameProfileState.value,
                            useCustomOverlay = useCustomOverlayState.value,
                            onSelectProfile = { selected ->
                                val saved = GameControlProfileStore.saveProfile(this@EmulatorActivity, selected)
                                GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, saved.id)
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                                activeGameProfileState.value = saved
                                useCustomOverlayState.value = true
                            },
                            onCreateFromTemplate = { tpl, name ->
                                val created = GameControlCatalog.createTemplateProfile(
                                    template = tpl,
                                    id = "prof_${java.util.UUID.randomUUID().toString().take(8)}",
                                    name = name,
                                    boundGameKey = gameKey,
                                )
                                val saved = GameControlProfileStore.saveProfile(this@EmulatorActivity, created)
                                GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, saved.id)
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                                activeGameProfileState.value = saved
                                useCustomOverlayState.value = true
                            },
                            onDuplicateProfile = { src ->
                                val copy = GameControlProfileStore.duplicateProfile(
                                    context = this@EmulatorActivity,
                                    source = src,
                                    newName = "${src.name} (2)",
                                    bindGameKey = gameKey,
                                )
                                activeGameProfileState.value = copy
                                useCustomOverlayState.value = true
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                            },
                            onDeleteProfile = { target ->
                                GameControlProfileStore.deleteProfile(this@EmulatorActivity, target.id)
                                if (activeGameProfileState.value?.id == target.id) {
                                    val fallback = GameControlProfileStore.getBoundProfileForGame(this@EmulatorActivity, gameKey)
                                    activeGameProfileState.value = fallback
                                    if (fallback == null) {
                                        useCustomOverlayState.value = false
                                        GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, false)
                                    }
                                }
                            },
                            onUpdateProfileMeta = { updated ->
                                val saved = GameControlProfileStore.saveProfile(this@EmulatorActivity, updated)
                                activeGameProfileState.value = saved
                            },
                            onUseStandardOverlay = {
                                useCustomOverlayState.value = false
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, false)
                            },
                            onOpenVisualEditor = { target ->
                                val saved = GameControlProfileStore.saveProfile(this@EmulatorActivity, target)
                                GameControlProfileStore.bindProfileToGame(this@EmulatorActivity, gameKey, saved.id)
                                GameControlProfileStore.setCustomOverlayEnabledForGame(this@EmulatorActivity, gameKey, true)
                                activeGameProfileState.value = saved
                                useCustomOverlayState.value = true
                                showPauseMenuState.value = false
                                showCustomProfileEditorState.value = true
                            },
                            onDismiss = { showControlProfileManagerState.value = false },
                        )
                    }
                }
            }
        }

        bootNativeCore(rom)
        if (RetroAchievementsClient.isLoggedIn()) {
            loadRetroAchievementsAsync(rom)
        }
    }

    private fun parseIntentRom(): RomEntry? {
        val rawJson = intent.getStringExtra(EXTRA_ROM_JSON)
        if (!rawJson.isNullOrBlank()) {
            runCatching { json.decodeFromString<RomEntry>(rawJson) }.getOrNull()?.let { return it }
        }
        val pathExtra = intent.getStringExtra(EXTRA_ROM_PATH)?.takeIf { it.isNotBlank() }
            ?: intent.data?.path
            ?: return null
        val platExtra = intent.getIntExtra(EXTRA_PLATFORM, NativeCore.PLATFORM_NONE)
        val detected = if (platExtra != NativeCore.PLATFORM_NONE) platExtra else NativeCore.nativeDetectPlatform(pathExtra)
        val file = File(pathExtra)
        return RomEntry(
            id = file.absolutePath,
            title = file.nameWithoutExtension.ifBlank { getString(R.string.app_name) },
            fileName = file.name,
            path = file.absolutePath,
            system = ConsoleSystem.fromPlatform(detected),
            fileSizeBytes = if (file.isFile) file.length() else 0L,
        )
    }

    private fun loadRetroAchievementsAsync(rom: RomEntry, force: Boolean = false) {
        if (!force && (raLoadingState.value || raSessionState.value != null)) return
        if (!RetroAchievementsClient.isLoggedIn()) return
        activityScope.launch {
            raLoadingState.value = true
            val session = withContext(Dispatchers.IO) {
                RetroAchievementsClient.currentCoreName = RetroAchievementsClient.coreNameForPlatform(rom.system.platformId)
                val hash = rom.md5.ifBlank { RetroAchievementsClient.computeRaHash(File(rom.path)) }
                if (hash.isBlank()) return@withContext null
                RetroAchievementsClient.lookupGameSession(hash)
            }
            raSessionState.value = session
            raLoadingState.value = false
        }
    }

    private fun computeViewportRect(
        containerW: Float,
        containerH: Float,
        cfg: ScreenRectConfig,
        nativeW: Int,
        nativeH: Int,
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
        controlsVisible: Boolean = true,
        hotkeysVisible: Boolean = true,
        topBarReservePx: Float = 52f,
        bottomHotkeysReservePx: Float = 44f,
        leftControlReservePx: Float = 0f,
        rightControlReservePx: Float = 0f,
        portraitControlsTopPx: Float = containerH * 0.50f,
    ): Rect = BezelLayoutMath.computeSafeViewportRect(
        containerW = containerW,
        containerH = containerH,
        cfg = cfg,
        nativeW = nativeW,
        nativeH = nativeH,
        safeLeftPx = safeLeftPx,
        safeTopPx = safeTopPx,
        safeRightPx = safeRightPx,
        safeBottomPx = safeBottomPx,
        controlsVisible = controlsVisible,
        hotkeysVisible = hotkeysVisible,
        topBarReservePx = topBarReservePx,
        bottomHotkeysReservePx = bottomHotkeysReservePx,
        leftControlReservePx = leftControlReservePx,
        rightControlReservePx = rightControlReservePx,
        portraitControlsTopPx = portraitControlsTopPx,
    )

    private fun resolveActiveViewport(surfaceW: Int, surfaceH: Int, isOpenGl: Boolean): IntArray? {
        if (activeScreenHidden) return null
        val sw = surfaceW.coerceAtLeast(1)
        val sh = surfaceH.coerceAtLeast(1)
        val cached = activeScreenRect
        val rect = if (sw == activeContainerW && sh == activeContainerH && cached != null && cached.width > 1f && cached.height > 1f) {
            cached
        } else {
            val snap = activeViewportSnapshot ?: return intArrayOf(0, 0, sw, sh)
            val prof = WindosPrefs.getOverlayProfile(snap.system)
            val isLandscapeSurface = sw > sh
            val cfg = if (isLandscapeSurface) prof.landscapeScreen else prof.portraitScreen
            if (cfg.screenHidden) return null
            val bez = snap.activeBezel
            if (bez != null && snap.bezelAutoFitScreen) {
                val isPort = sh > sw
                val usePortImg = isPort && bez.portraitBitmap != null
                val bmp = if (usePortImg) bez.portraitBitmap!! else (bez.landscapeBitmap ?: bez.portraitBitmap)
                val cut = if (usePortImg) (bez.entry.portraitCutout ?: bez.entry.cutout) else bez.entry.cutout
                BezelLayoutMath.computePlan(
                    containerW = sw.toFloat(),
                    containerH = sh.toFloat(),
                    imgW = bmp?.width ?: bez.entry.width,
                    imgH = bmp?.height ?: bez.entry.height,
                    cutout = cut,
                    hasDedicatedPortrait = usePortImg,
                    portraitAutoAdapt = snap.bezelPortraitAutoAdapt,
                    showVirtualControls = prof.showVirtualControls && snap.showGameplayTouch,
                    nativeW = videoWidthState.intValue.coerceAtLeast(snap.nativeW),
                    nativeH = videoHeightState.intValue.coerceAtLeast(snap.nativeH),
                    aspectMode = cfg.aspectMode,
                    leftPillarColorArgb = bez.leftPillarColorArgb,
                    rightPillarColorArgb = bez.rightPillarColorArgb,
                    safeLeftPx = snap.safeLeftPx,
                    safeTopPx = snap.safeTopPx,
                    safeRightPx = snap.safeRightPx,
                    safeBottomPx = snap.safeBottomPx,
                ).viewportRect
            } else {
                val layout = if (isLandscapeSurface) prof.landscapeLayout else prof.portraitLayout
                val (lCtrl, rCtrl, pTop) = BezelLayoutMath.computeControlReserveBounds(
                    containerW = sw.toFloat(),
                    containerH = sh.toFloat(),
                    layout = layout,
                    overlayScale = prof.overlayScale,
                    hiddenControls = prof.hiddenControls,
                    showRightStick = prof.showRightStick,
                    densityPxPerDp = snap.densityPxPerDp,
                )
                computeViewportRect(
                    containerW = sw.toFloat(),
                    containerH = sh.toFloat(),
                    cfg = cfg,
                    nativeW = videoWidthState.intValue.coerceAtLeast(snap.nativeW),
                    nativeH = videoHeightState.intValue.coerceAtLeast(snap.nativeH),
                    safeLeftPx = snap.safeLeftPx,
                    safeTopPx = snap.safeTopPx,
                    safeRightPx = snap.safeRightPx,
                    safeBottomPx = snap.safeBottomPx,
                    controlsVisible = snap.controlsVisible,
                    hotkeysVisible = snap.hotkeysVisible,
                    topBarReservePx = snap.topBarReservePx,
                    bottomHotkeysReservePx = snap.bottomHotkeysReservePx,
                    leftControlReservePx = lCtrl,
                    rightControlReservePx = rCtrl,
                    portraitControlsTopPx = pTop,
                )
            }
        }
        val left = rect.left.roundToInt().coerceIn(0, (sw - 1).coerceAtLeast(0))
        val right = rect.right.roundToInt().coerceIn(left + 1, sw)
        val top = rect.top.roundToInt().coerceIn(0, (sh - 1).coerceAtLeast(0))
        val bottom = rect.bottom.roundToInt().coerceIn(top + 1, sh)
        val vpW = (right - left).coerceAtLeast(1)
        val vpH = (bottom - top).coerceAtLeast(1)
        val vpY = if (isOpenGl) (sh - bottom).coerceIn(0, (sh - vpH).coerceAtLeast(0)) else top
        return intArrayOf(left, vpY, vpW, vpH)
    }

    private fun ensureGlView(): GLSurfaceView = glView ?: createGlSurfaceView().also { glView = it }

    private fun ensureVkView(): SurfaceView = vkView ?: createVulkanSurfaceView().also { vkView = it }

    private fun createGlSurfaceView(): GLSurfaceView = GLSurfaceView(this).apply {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
        setRenderer(object : GLSurfaceView.Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                runCatching { NativeCore.nativeGlesSetCacheDir(cacheDir.absolutePath) }
                NativeCore.nativeGlesInit("")
                runCatching {
                    val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
                    val sh = pg?.shaderPathOverride?.ifBlank { WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath }
                        ?: WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath
                    NativeCore.nativeSetRetroArchShader(sh)
                }
                syncPostProcessConfig()
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                glSurfaceW = width.coerceAtLeast(1)
                glSurfaceH = height.coerceAtLeast(1)
                NativeCore.nativeGlesResize(glSurfaceW, glSurfaceH)
                requestVideoRender()
            }

            override fun onDrawFrame(gl: GL10?) {
                val h = nativeHandle
                val vp = resolveActiveViewport(glSurfaceW, glSurfaceH, isOpenGl = true)
                if (h == 0L || vp == null) return
                val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
                val displayMode = if (pg != null && pg.filterOverride >= 0) pg.filterOverride else WindosPrefs.getOverlayProfile(activeSystem).shaderOverlay
                coreLock.withLock {
                    NativeCore.nativeGlesRender(h, vp[0], vp[1], vp[2], vp[3], displayMode)
                }
            }
        })
        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    private fun createVulkanSurfaceView(): SurfaceView = SurfaceView(this).apply {
        holder.addCallback(object : SurfaceHolder.Callback {
            private fun tryInitVulkanSurface(holder: SurfaceHolder, fallbackOnFail: Boolean) {
                val driverPath = WindosPrefs.getActiveVulkanDriverPath()
                val hookDir = applicationInfo.nativeLibraryDir
                val tmpDir = cacheDir.absolutePath
                val ok = vkLock.withLock {
                    runCatching { NativeCore.nativeVkSetCacheDir(tmpDir) }
                    NativeCore.nativeVkInit(holder.surface, driverPath, hookDir, tmpDir)
                }
                if (ok) {
                    vkFailureStreak.set(0)
                    vulkanReady.set(true)
                    activeBackendLabelState.value = "Vulkan"
                    runCatching {
                        val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
                        val sh = pg?.shaderPathOverride?.ifBlank { WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath }
                            ?: WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath
                        NativeCore.nativeSetRetroArchShader(sh)
                    }
                    syncPostProcessConfig()
                    pendingVkRender.set(true)
                    refreshTelemetryAsync(true)
                } else if (fallbackOnFail) {
                    vulkanReady.set(false)
                    useVulkanState.value = false
                    activeBackendLabelState.value = "GLES3"
                    showToast(getString(R.string.toast_vulkan_fallback))
                    refreshTelemetryAsync(false)
                }
            }

            override fun surfaceCreated(holder: SurfaceHolder) {
                val frame = holder.surfaceFrame
                if (frame != null && frame.width() > 0 && frame.height() > 0) {
                    tryInitVulkanSurface(holder, fallbackOnFail = false)
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                glSurfaceW = width.coerceAtLeast(1)
                glSurfaceH = height.coerceAtLeast(1)
                refreshDisplayHz()
                if (!vulkanReady.get() && useVulkanState.value && width > 0 && height > 0) {
                    tryInitVulkanSurface(holder, fallbackOnFail = true)
                }
                if (vulkanReady.get()) {
                    vkLock.withLock { NativeCore.nativeVkResize(glSurfaceW, glSurfaceH) }
                    pendingVkRender.set(true)
                }
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                vulkanReady.set(false)
                vkLock.withLock { NativeCore.nativeVkDestroy() }
            }
        })
    }

    private fun refreshDisplayHz(): Float {
        val hz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.refreshRate ?: 60f
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay?.refreshRate ?: 60f
            }
        }.getOrDefault(60f)
        displayRefreshHz = hz
        return hz
    }

    private fun refreshTelemetryAsync(@Suppress("UNUSED_PARAMETER") expectVulkan: Boolean) {
        activityScope.launch(Dispatchers.IO) {
            val tel = VulkanDriverRepository.readGraphicsTelemetry(this@EmulatorActivity)
            val vkLabel = tel.vulkanDeviceApi.ifBlank { tel.vulkanInstanceApi }.let { ver ->
                if (ver.isNotBlank()) "Vulkan $ver" else "Vulkan"
            }
            val glesLabel = if (tel.glesVersion.isNotBlank()) "GLES ${tel.glesVersion}" else "GLES3"
            withContext(Dispatchers.Main) {
                activeBackendLabelState.value = if (useVulkanState.value) vkLabel else glesLabel
            }
        }
    }

    private fun fallbackToGles3FromVulkan() {
        if (!useVulkanState.value) return
        vulkanReady.set(false)
        vkFailureStreak.set(0)
        activityScope.launch(Dispatchers.Main) {
            if (useVulkanState.value) {
                vkLock.withLock { runCatching { NativeCore.nativeVkDestroy() } }
                useVulkanState.value = false
                activeBackendLabelState.value = "GLES3"
                glView?.onResume()
                glView?.requestRender()
                showToast(getString(R.string.toast_vulkan_fallback))
                refreshTelemetryAsync(false)
            }
        }
    }

    private fun renderVulkanFrame() {
        if (!vulkanReady.get() || nativeHandle == 0L) return
        val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
        val displayMode = if (pg != null && pg.filterOverride >= 0) pg.filterOverride else WindosPrefs.getOverlayProfile(activeSystem).shaderOverlay
        val vp = resolveActiveViewport(glSurfaceW, glSurfaceH, isOpenGl = false)
        val ok = vkLock.withLock {
            if (vulkanReady.get()) {
                coreLock.withLock {
                    if (nativeHandle != 0L && vp != null) {
                        NativeCore.nativeVkRender(nativeHandle, vp[0], vp[1], vp[2], vp[3], displayMode, activeRotationDeg)
                    } else {
                        true
                    }
                }
            } else {
                true
            }
        }
        if (ok) {
            vkFailureStreak.set(0)
        } else if (vkFailureStreak.incrementAndGet() >= 20) {
            fallbackToGles3FromVulkan()
        }
    }

    private fun requestVideoRender() {
        if (useVulkanState.value) {
            if (Thread.currentThread() === emuThread) {
                renderVulkanFrame()
            } else {
                pendingVkRender.set(true)
            }
        } else {
            glView?.requestRender()
        }
    }

    private fun resolveEffectiveBackend(system: ConsoleSystem): Int {
        val perGameBackend = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it).backendOverride } ?: -1
        if (perGameBackend != -1) return perGameBackend
        val perSystem = WindosPrefs.getSystemBackendOverride(system)
        if (perSystem != NativeCore.CORE_AUTO) return perSystem
        if (!system.isMsx && WindosPrefs.preferredX86BackendState.intValue != NativeCore.CORE_AUTO) {
            return WindosPrefs.preferredX86BackendState.intValue
        }
        return NativeCore.CORE_AUTO
    }

    private fun resolveSystemDirectory(system: ConsoleSystem, effectiveBackend: Int): String {
        val bundledRoot = RomRepository.getSystemDir(this)
        val bundledMsxDir = File(bundledRoot, "msx_system")
        val customDir = WindosPrefs.customSystemBiosDirState.value.trim()
        val isPc86Target = !system.isMsx && (
            effectiveBackend == NativeCore.CORE_PC86 ||
                (effectiveBackend == NativeCore.CORE_AUTO && system.isPc86Default)
            )
        return when {
            isPc86Target -> {
                if (customDir.isNotBlank() &&
                    (File(customDir, "BIOS-bochs-latest").isFile || File(customDir, "pc86_bios/BIOS-bochs-latest").isFile)
                ) {
                    customDir
                } else {
                    bundledRoot.absolutePath
                }
            }
            system.isMsx -> {
                if (customDir.isNotBlank() && File(customDir).isDirectory) {
                    customDir
                } else {
                    bundledMsxDir.absolutePath
                }
            }
            else -> bundledRoot.absolutePath
        }
    }

    private fun bootNativeCore(rom: RomEntry) {
        activityScope.launch(Dispatchers.IO) {
            RomRepository.ensureRuntimeAssetsExtracted(this@EmulatorActivity)
            val h = NativeCore.nativeCreate()
            if (h == 0L) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EmulatorActivity, getString(R.string.toast_core_start_fail), Toast.LENGTH_LONG).show()
                    finish()
                }
                return@launch
            }

            val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
            val effectiveBackend = resolveEffectiveBackend(rom.system)
            val systemDir = resolveSystemDirectory(rom.system, effectiveBackend)
            val saveDir = RomRepository.getSaveDir(this@EmulatorActivity).absolutePath

            val resolvedInputPath = withContext(Dispatchers.IO) {
                if (rom.isCloudSgw && rom.sgwDownloadUrl.isNotBlank() && !File(rom.path).isFile && !rom.path.startsWith("content://")) {
                    downloadToSgwStreamCache(rom) ?: rom.path
                } else {
                    rom.path
                }
            }
            val playablePath = withContext(Dispatchers.IO) {
                com.stormwindos.emulator.data.ArchivePayloadHelper.preparePlayableLocalPath(
                    context = this@EmulatorActivity,
                    romPath = resolvedInputPath,
                    system = rom.system,
                )
            }

        val loadedOk = coreLock.withLock {
                nativeHandle = h
                lastFrameSeq = -1L
                NativeCore.nativeSetDirectories(h, systemDir, saveDir)
                NativeCore.nativeSetBackendOverride(h, effectiveBackend)

                val osDiskPath = WindosPrefs.getOsDiskPathFor(rom.system)
                if (osDiskPath.isNotBlank()) {
                    NativeCore.nativeSetOsDiskImage(h, osDiskPath)
                }

                val perGameBoot = WindosPrefs.getPerGameConfig(rom.id)
                val effCompilerMode = if (perGameBoot.compilerOverride >= 0) perGameBoot.compilerOverride else WindosPrefs.getEffectiveCompilerMode()
                NativeCore.nativeSetCompilerMode(h, effCompilerMode)
                applyCoreOptionsLocked(h)

                val rc = NativeCore.nativeLoadGame(h, playablePath, rom.system.platformId)
                synchronized(rewindLock) { rewindRing.clear() }
                if (rc != 0) {
                    NativeCore.nativeDestroy(h)
                    nativeHandle = 0L
                    false
                } else {
                    // Apply VR mode after nativeLoadGame (core resets vr_mode on load)
                    NativeCore.nativeSetVrMode(h, 0)

                    val wh = IntArray(2)
                    NativeCore.nativeGetVideoInfo(h, wh)
                    if (wh[0] > 0 && wh[1] > 0) {
                        videoWidthState.intValue = wh[0]
                        videoHeightState.intValue = wh[1]
                    }
                    NativeCore.getRomInfo(h)
                    activeCoreLabelState.value = "STORM CORE"
                    diskCountState.intValue = NativeCore.nativeGetDiskCount(h).coerceAtLeast(0)
                    currentDiskIndex = 0
                    val sampleRate = NativeCore.nativeGetAudioSampleRate(h).let { if (it > 0) it else 44100 }
                    val effLatency = if (perGameBoot.audioLatencyMsOverride > 0) perGameBoot.audioLatencyMsOverride else WindosPrefs.audioLatencyMsState.intValue
                    val effPanorama = if (perGameBoot.audioStereoPanoramaOverride >= 0) perGameBoot.audioStereoPanoramaOverride else WindosPrefs.audioStereoPanoramaState.intValue
                    NativeCore.nativeAudioSetLatencyMs(effLatency)
                    NativeCore.nativeAudioSetStereoPanorama(effPanorama)
                    NativeCore.nativeAudioStart(sampleRate)
                    val effMuted = when (perGameBoot.audioOverride) {
                        0 -> true
                        1 -> false
                        else -> prefs.getBoolean("audio_muted", false)
                    }
                    if (effMuted) {
                        NativeCore.nativeAudioPause(true)
                    }
                    lastPeriodicSaveMs = System.currentTimeMillis()
                    autoSavedOnExit.set(false)
                    if (WindosPrefs.autoLoadOnLaunchState.value && !(RaPrefs.isRaHardcore() && raSessionState.value != null)) {
                        val autoFile = RomRepository.getStateFile(this@EmulatorActivity, rom.path, 0)
                        if (autoFile.exists() && autoFile.length() > 0L) {
                            val bytes = runCatching { autoFile.readBytes() }.getOrNull()
                            if (bytes != null && bytes.isNotEmpty()) {
                                NativeCore.nativeLoadState(h, bytes)
                            }
                        }
                    }
                    true
                }
            }

            if (!loadedOk) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EmulatorActivity, getString(R.string.toast_core_start_fail), Toast.LENGTH_LONG).show()
                    finish()
                }
                return@launch
            }

            sessionStartMs = System.currentTimeMillis()
            syncPostProcessConfig()
            withContext(Dispatchers.Main) {
                if (isActivityResumed) registerMotionSensorsIfNeeded()
            }
            startEmulationLoop()
        }
    }

    private fun applyCoreOptionsLocked(h: Long) {
        val sys = romEntry?.system
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        if (sys != ConsoleSystem.IBM_PCJR) {
            prefs.getString("dosbox_pure_cycles", null)?.takeIf { it.isNotBlank() }?.let {
                NativeCore.nativeSetCoreOption(h, "dosbox_pure_cycles", it)
            }
            (prefs.getString("dosbox_pure_cpu_type", null) ?: prefs.getString("dosbox_pure_cputype", null))
                ?.takeIf { it.isNotBlank() }?.let {
                    NativeCore.nativeSetCoreOption(h, "dosbox_pure_cpu_type", it)
                }
        }
        if (sys != ConsoleSystem.MSX_TURBO_R && sys != ConsoleSystem.SPECTRAVIDEO_SV318) {
            prefs.getString("bluemsx_msxtype", null)?.takeIf { it.isNotBlank() }?.let {
                NativeCore.nativeSetCoreOption(h, "bluemsx_msxtype", it)
            }
        }
    }

    private fun applyRuntimeConfig() {
        val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
        val effCompiler = if (pg != null && pg.compilerOverride >= 0) pg.compilerOverride else WindosPrefs.getEffectiveCompilerMode()
        val effLatency = if (pg != null && pg.audioLatencyMsOverride > 0) pg.audioLatencyMsOverride else WindosPrefs.audioLatencyMsState.intValue
        val effPanorama = if (pg != null && pg.audioStereoPanoramaOverride >= 0) pg.audioStereoPanoramaOverride else WindosPrefs.audioStereoPanoramaState.intValue
        coreLock.withLock {
            if (nativeHandle != 0L) {
                NativeCore.nativeSetCompilerMode(nativeHandle, effCompiler)
                applyCoreOptionsLocked(nativeHandle)
            }
        }
        runCatching {
            NativeCore.nativeAudioSetLatencyMs(effLatency)
            NativeCore.nativeAudioSetStereoPanorama(effPanorama)
            NativeCore.nativeSetEmulationThreadTuning(
                WindosPrefs.adpfEnabledState.value,
                WindosPrefs.pinBigCoresState.value,
            )
        }
        syncPostProcessConfig()
        requestVideoRender()
    }

    private fun downloadToSgwStreamCache(rom: RomEntry): String? = runCatching {
        val cacheRoot = File(cacheDir, "sgw_stream_cache").apply { mkdirs() }
        val safeName = rom.fileName.ifBlank { "${rom.id}.zip" }.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val outFile = File(cacheRoot, "${rom.sgwId}_$safeName")
        if (outFile.isFile && outFile.length() > 0L) {
            outFile.setLastModified(System.currentTimeMillis())
            return@runCatching outFile.absolutePath
        }
        // Simple LRU prune above 512 MB
        val maxBytes = 512L * 1024L * 1024L
        val existing = cacheRoot.listFiles()?.sortedBy { it.lastModified() }.orEmpty()
        var total = existing.sumOf { it.length() }
        for (f in existing) {
            if (total <= maxBytes) break
            total -= f.length()
            runCatching { f.delete() }
        }
        val conn = (URL(rom.sgwDownloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "STORM-WINDOS/$APP_VERSION_STAMP (Android)")
        }
        conn.inputStream.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        }
        outFile.takeIf { it.isFile && it.length() > 0L }?.absolutePath
    }.getOrNull()

    private fun sendSpecialKey(code: Int) {
        coreLock.withLock {
            if (nativeHandle != 0L) {
                NativeCore.nativeSendSpecialKey(nativeHandle, code)
            }
        }
        if (code == 1) {
            showToast(getString(R.string.pause_ctrl_alt_del))
        }
    }

    private fun swapNextDisk() {
        val (swapped, nextNum, total) = coreLock.withLock {
            if (nativeHandle == 0L) return
            val count = NativeCore.nativeGetDiskCount(nativeHandle).coerceAtLeast(0)
            diskCountState.intValue = count
            if (count > 1) {
                val nextIdx = (currentDiskIndex + 1) % count
                val ok = NativeCore.nativeSwapDisk(nativeHandle, nextIdx)
                if (ok) currentDiskIndex = nextIdx
                Triple(ok, nextIdx + 1, count)
            } else {
                Triple(false, 1, count.coerceAtLeast(1))
            }
        }
        if (swapped) {
            showToast("${getString(R.string.pause_swap_disk)} ($nextNum/$total)")
        } else {
            showToast("${getString(R.string.pause_swap_disk)} (1/$total)")
        }
    }

    private fun changeVrMode(mode: Int) {
        val clamped = mode.coerceIn(0, 2)
        WindosPrefs.setVfx1VrMode(clamped)
        coreLock.withLock {
            if (nativeHandle != 0L) {
                NativeCore.nativeSetVrMode(nativeHandle, clamped)
            }
        }
        val modeLabel = when (clamped) {
            1 -> getString(R.string.vid_depth3d_mode_sbs)
            2 -> getString(R.string.vid_depth3d_mode_anaglyph)
            else -> getString(R.string.off_label)
        }
        showToast("${getString(R.string.pause_vfx1_vr)}: $modeLabel")
        requestVideoRender()
    }

    private fun cycleVrMode() {
        val next = (WindosPrefs.vfx1VrModeState.intValue + 1) % 3
        changeVrMode(next)
    }

    private fun resetVfx1HeadTracking() {
        hasVrBaseline = false
        vfx1GyroYaw = 0f
        vfx1GyroPitch = 0f
        vfx1GyroRoll = 0f
        lastGyroTimestampNs = 0L
        if (nativeHandle != 0L) {
            NativeCore.nativeSetVrHeadTracking(nativeHandle, 0f, 0f, 0f)
        }
        showToast("${getString(R.string.pause_vfx1_vr)}: ${getString(R.string.reset)}")
    }

    private fun isVfx1HeadTrackingActive(): Boolean = false

    private fun syncPostProcessConfig() {
        val pg = romEntry?.id?.let { WindosPrefs.getPerGameConfig(it) }
        val resScale = (if (pg != null && pg.resolutionScaleOverride in 1..4) pg.resolutionScaleOverride else WindosPrefs.resolutionScaleState.intValue).coerceIn(1, 4)
        val hScale = nativeHandle
        if (hScale != 0L) {
            runCatching { NativeCore.nativeSetUpscale(hScale, resScale, 0) }
        }
        val fsrMode = WindosPrefs.fsrModeState.intValue.coerceIn(0, 2)
        val rcas = WindosPrefs.rcasSharpnessState.value.coerceIn(0f, 1f)
        val fsrQ = WindosPrefs.fsrQualityState.intValue.coerceIn(0, 5)
        runCatching { NativeCore.nativeSetPostProcess(fsrMode, rcas, fsrQ, false) }

        val dMode = WindosPrefs.depth3dModeState.intValue.coerceIn(0, 3)
        val dStrength = WindosPrefs.depth3dStrengthState.value.coerceIn(0f, 1f)
        runCatching { NativeCore.nativeSetDepth3d(dMode, dStrength) }
        if (dMode != 1) {
            smoothDepthTiltX = 0f
            smoothDepthTiltY = 0f
            hasDepthBaseline = false
            runCatching { NativeCore.nativeSetDepth3dTilt(0f, 0f) }
        }
        val wantVfx1Tracking = isVfx1HeadTrackingActive()
        if (dMode != activeDepth3dMode || wantVfx1Tracking != activeVfx1HeadTracking) {
            activeDepth3dMode = dMode
            activeVfx1HeadTracking = wantVfx1Tracking
            if (isActivityResumed) registerMotionSensorsIfNeeded()
        }
    }

    private fun sleepUntilNs(targetNs: Long) {
        val remainingNs = targetNs - System.nanoTime()
        if (remainingNs <= 0L) return
        LockSupport.parkNanos(remainingNs)
    }

    private fun startEmulationLoop() {
        isRunning.set(true)
        emuThread = Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY)
            var nextTickNs = System.nanoTime()
            var frameDurationNs = FRAME_DURATION_NS
            var fpsFrames = 0
            var fpsWindowStart = System.currentTimeMillis()
            var lastSentFastForwardMult = -1f
            var ffStepAccum = 0f
            val wh = IntArray(2)

            while (isRunning.get()) {
                if (isPaused.get() || nativeHandle == 0L) {
                    ffStepAccum = 0f
                    if (lastSentFastForwardMult != 1.0f) {
                        lastSentFastForwardMult = 1.0f
                        NativeCore.nativeAudioSetFastForward(1.0f)
                    }
                    if (nativeHandle != 0L && useVulkanState.value && pendingVkRender.compareAndSet(true, false)) {
                        renderVulkanFrame()
                    }
                    try {
                        Thread.sleep(16)
                    } catch (_: InterruptedException) {
                        break
                    }
                    nextTickNs = System.nanoTime()
                    continue
                }

                var shouldRender = false
                val ff = fastForwardState.value
                val rawFfMult = WindosPrefs.fastForwardMultiplierState.value
                val ffIsMax = ff && (rawFfMult <= 0f || rawFfMult >= 10.0f)
                val ffIsSlow = ff && !ffIsMax && rawFfMult < 0.75f
                val fastForwardMult = when {
                    !ff -> 1.0f
                    ffIsMax -> 16.0f
                    ffIsSlow -> 0.5f
                    else -> rawFfMult.coerceIn(1.0f, 6.0f)
                }
                val ffSteps = when {
                    !ff || ffIsSlow -> {
                        ffStepAccum = 0f
                        1
                    }
                    ffIsMax -> {
                        ffStepAccum = 0f
                        8
                    }
                    else -> {
                        ffStepAccum += fastForwardMult
                        val whole = ffStepAccum.toInt().coerceIn(1, 6)
                        ffStepAccum = (ffStepAccum - whole).coerceAtLeast(0f)
                        whole
                    }
                }
                if (fastForwardMult != lastSentFastForwardMult) {
                    lastSentFastForwardMult = fastForwardMult
                    NativeCore.nativeAudioSetFastForward(fastForwardMult)
                    coreLock.withLock {
                        if (nativeHandle != 0L) {
                            NativeCore.nativeSetFastForward(nativeHandle, fastForwardMult)
                        }
                    }
                }
                coreLock.withLock {
                    if (nativeHandle != 0L) {
                        if (rewindActiveState.value) {
                            NativeCore.nativeAudioSetRewindMute(true)
                            val steps = rewindStepper.computeSteps(WindosPrefs.rewindSpeedState.value)
                            for (i in 0 until steps) {
                                val snap = synchronized(rewindLock) { rewindRing.pop() }
                                if (snap != null) {
                                    NativeCore.nativeLoadState(nativeHandle, snap)
                                } else {
                                    rewindActiveState.value = false
                                    NativeCore.nativeAudioSetRewindMute(false)
                                    rewindStepper.reset()
                                    break
                                }
                            }
                        } else {
                            rewindStepper.reset()
                            val runAhead = if (!ff) WindosPrefs.runAheadFramesState.intValue.coerceIn(0, 3) else 0
                            repeat(ffSteps) {
                                NativeCore.nativeRunFrame(nativeHandle)
                            }
                            if (runAhead > 0) {
                                val raSnap = NativeCore.nativeSaveState(nativeHandle)
                                if (raSnap != null && raSnap.isNotEmpty() && raSnap.size <= 4 * 1024 * 1024) {
                                    repeat(runAhead) { NativeCore.nativeRunFrame(nativeHandle) }
                                    NativeCore.nativeLoadState(nativeHandle, raSnap)
                                }
                            }
                            if (!ff && (++rewindCaptureCounter >= 30)) {
                                rewindCaptureCounter = 0
                                val snap = NativeCore.nativeSaveState(nativeHandle)
                                if (snap != null && snap.isNotEmpty()) {
                                    synchronized(rewindLock) {
                                        rewindRing.push(snap)
                                    }
                                }
                            }
                        }
                        val fps = NativeCore.nativeGetVideoInfo(nativeHandle, wh)
                        if (fps in 24f..120f) {
                            frameDurationNs = (1_000_000_000.0 / fps).toLong()
                        }
                        if (wh[0] > 0 && wh[1] > 0 && (wh[0] != videoWidthState.intValue || wh[1] != videoHeightState.intValue)) {
                            videoWidthState.intValue = wh[0]
                            videoHeightState.intValue = wh[1]
                        }
                        val seq = NativeCore.nativeGetFrameSeq(nativeHandle)
                        if (seq != lastFrameSeq) {
                            lastFrameSeq = seq
                            shouldRender = true
                        }
                    }
                }

                if (shouldRender) {
                    pendingVkRender.set(false)
                    requestVideoRender()
                }

                fpsFrames++
                val nowMs = System.currentTimeMillis()
                if (nowMs - fpsWindowStart >= 1000L) {
                    fpsCounterState.intValue = ((fpsFrames * 1000L) / (nowMs - fpsWindowStart).coerceAtLeast(1L)).toInt()
                    fpsFrames = 0
                    fpsWindowStart = nowMs
                    performAutoSaveIfConfigured(force = false)
                }

                val stepDurationNs = if (ffIsSlow) frameDurationNs * 2L else frameDurationNs
                if (!ffIsMax) {
                    nextTickNs += stepDurationNs
                    val rem = nextTickNs - System.nanoTime()
                    if (rem < -stepDurationNs * 4) {
                        nextTickNs = System.nanoTime()
                    } else if (rem > 0L) {
                        sleepUntilNs(nextTickNs)
                    }
                } else {
                    nextTickNs = System.nanoTime()
                }
            }
        }, "StormWindosEmuThread").apply { start() }
    }

    private fun saveStateSlot(slot: Int) {
        val rom = romEntry ?: return
        val file = RomRepository.getStateFile(this, rom.path, slot)
        coreLock.withLock {
            if (nativeHandle == 0L) return
            val data = NativeCore.nativeSaveState(nativeHandle)
            if (data != null && data.isNotEmpty()) {
                runCatching { file.writeBytes(data) }
                val wh = IntArray(2)
                NativeCore.nativeGetVideoInfo(nativeHandle, wh)
                val w = wh[0].coerceAtLeast(160)
                val h = wh[1].coerceAtLeast(120)
                val px = IntArray(w * h)
                if (NativeCore.nativeCopyFrame(nativeHandle, px, px.size, NativeCore.PIXEL_FORMAT_RGBA8888) > 0) {
                    for (i in px.indices) {
                        val v = px[i]
                        val r = v and 0xFF
                        val g = (v ushr 8) and 0xFF
                        val b = (v ushr 16) and 0xFF
                        px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.setPixels(px, 0, w, 0, 0, w, h)
                    runCatching {
                        FileOutputStream(File("${file.absolutePath}.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
                    }
                    bmp.recycle()
                }
                showToast(if (slot == 1) getString(R.string.toast_quicksave_ok) else getString(R.string.toast_slot_saved_fmt, slot))
            }
        }
    }

    private fun loadStateSlot(slot: Int) {
        if (RaPrefs.isRaEnabled() && RaPrefs.isRaHardcore()) {
            showToast(getString(R.string.ra_hardcore_blocked_load_state))
            return
        }
        val rom = romEntry ?: return
        val file = RomRepository.getStateFile(this, rom.path, slot)
        if (!file.exists()) {
            showToast(getString(R.string.toast_slot_empty_fmt, slot))
            return
        }
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return
        coreLock.withLock {
            if (nativeHandle == 0L) return
            if (NativeCore.nativeLoadState(nativeHandle, bytes)) {
                lastFrameSeq = -1L
                requestVideoRender()
                showToast(if (slot == 1) getString(R.string.toast_quickload_ok) else getString(R.string.toast_slot_loaded_fmt, slot))
            }
        }
    }

    private fun captureScreenshot() {
        val rom = romEntry ?: return
        coreLock.withLock {
            if (nativeHandle == 0L) return
            val wh = IntArray(2)
            NativeCore.nativeGetVideoInfo(nativeHandle, wh)
            val w = wh[0].coerceAtLeast(160)
            val h = wh[1].coerceAtLeast(120)
            val px = IntArray(w * h)
            if (NativeCore.nativeCopyFrame(nativeHandle, px, px.size, NativeCore.PIXEL_FORMAT_RGBA8888) > 0) {
                for (i in px.indices) {
                    val v = px[i]
                    val r = v and 0xFF
                    val g = (v ushr 8) and 0xFF
                    val b = (v ushr 16) and 0xFF
                    px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.setPixels(px, 0, w, 0, 0, w, h)
                val dir = com.stormwindos.emulator.data.StormUserStorage.resolveSubdir(this, "screenshots")
                val safeTitle = rom.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "shot" }
                val outFile = File(dir, "${safeTitle}_${System.currentTimeMillis()}.png")
                val saved = runCatching {
                    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    true
                }.getOrDefault(false)
                bmp.recycle()
                showToast(if (saved) getString(R.string.toast_screenshot_saved_fmt, outFile.name) else getString(R.string.toast_screenshot_fail))
            }
        }
    }

    private fun togglePauseMenu() {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastPauseToggleMs < 280L) return
        lastPauseToggleMs = now
        setPaused(!showPauseMenuState.value)
    }

    private fun setFastForwardActive(active: Boolean) {
        if (active && rewindActiveState.value) {
            rewindActiveState.value = false
            NativeCore.nativeAudioSetRewindMute(false)
            rewindStepper.reset()
        }
        fastForwardState.value = active
    }

    private fun performAutoSaveIfConfigured(force: Boolean) {
        val rom = romEntry ?: return
        if (nativeHandle == 0L || (RaPrefs.isRaHardcore() && raSessionState.value != null)) return
        val now = System.currentTimeMillis()
        val shouldSave = if (force) {
            WindosPrefs.autoSaveOnExitState.value && autoSavedOnExit.compareAndSet(false, true)
        } else {
            val min = WindosPrefs.periodicAutoSaveMinState.intValue
            min > 0 && (now - lastPeriodicSaveMs) >= min * 60_000L
        }
        if (!shouldSave) return
        val file = RomRepository.getStateFile(this, rom.path, 0)
        coreLock.withLock {
            if (nativeHandle != 0L) {
                val bytes = NativeCore.nativeSaveState(nativeHandle)
                if (bytes != null && bytes.isNotEmpty()) {
                    file.parentFile?.mkdirs()
                    runCatching {
                        file.writeBytes(bytes)
                        lastPeriodicSaveMs = now
                    }
                }
            }
        }
    }

    private fun setRewindActive(active: Boolean) {
        if (active) {
            if (RaPrefs.isRaHardcore() && raSessionState.value != null) {
                showToast(getString(R.string.ra_hardcore_blocked_rewind))
                rewindActiveState.value = false
                NativeCore.nativeAudioSetRewindMute(false)
                return
            }
            val hasFrames = synchronized(rewindLock) { !rewindRing.isEmpty() }
            if (!hasFrames) {
                showToast(getString(R.string.toast_rewind_empty))
                rewindActiveState.value = false
                NativeCore.nativeAudioSetRewindMute(false)
                return
            }
            fastForwardState.value = false
            rewindActiveState.value = true
            NativeCore.nativeAudioSetRewindMute(true)
        } else {
            rewindActiveState.value = false
            NativeCore.nativeAudioSetRewindMute(false)
            rewindStepper.reset()
        }
    }

    private fun setPaused(paused: Boolean) {
        isPaused.set(paused)
        showPauseMenuState.value = paused
        if (paused && rewindActiveState.value) {
            setRewindActive(false)
        }
        val muted = PreferenceManager.getDefaultSharedPreferences(applicationContext).getBoolean("audio_muted", false)
        NativeCore.nativeAudioPause(paused || muted)
    }

    private fun pushCombinedKeys(port: Int = 0) {
        if (nativeHandle == 0L) return
        val p = port.coerceIn(0, 1)
        val combined = if (p == 0) {
            touchKeyMask.get() or physicalKeyMask[0].get()
        } else {
            physicalKeyMask[1].get()
        }
        val lx = if (p == 0 && physLx[0].toInt() == 0) touchLx else physLx[p]
        val ly = if (p == 0 && physLy[0].toInt() == 0) touchLy else physLy[p]
        val rx = if (p == 0 && physRx[0].toInt() == 0) touchRx else physRx[p]
        val ry = if (p == 0 && physRy[0].toInt() == 0) touchRy else physRy[p]
        NativeCore.nativeSetGamepadState(nativeHandle, p, combined, lx, ly, rx, ry)
    }

    private fun updatePlayTimeStats() {
        val rom = romEntry ?: return
        if (sessionStartMs > 0L) {
            val deltaSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
            sessionStartMs = System.currentTimeMillis()
            val list = WindosPrefs.getCachedRoms().map {
                if (it.path == rom.path) {
                    it.copy(
                        lastPlayedMs = System.currentTimeMillis(),
                        playTimeSeconds = it.playTimeSeconds + deltaSec,
                    )
                } else it
            }
            WindosPrefs.saveCachedRoms(list)
        }
    }

    private fun showToast(msg: String) {
        activityScope.launch(Dispatchers.Main) {
            statusToastState.value = msg
            delay(1800)
            if (statusToastState.value == msg) statusToastState.value = null
        }
    }

    private fun registerMotionSensorsIfNeeded() {
        val mgr = sensorManager ?: return
        mgr.unregisterListener(this)
        depthUsesRotationVector = false
        vrUsesRotationVector = false
        hasDepthBaseline = false
        smoothDepthTiltX = 0f
        smoothDepthTiltY = 0f
        hasVrBaseline = false
        vfx1GyroYaw = 0f
        vfx1GyroPitch = 0f
        vfx1GyroRoll = 0f
        lastGyroTimestampNs = 0L

        val needDepth = WindosPrefs.depth3dModeState.intValue == 1
        val needVfx1 = isVfx1HeadTrackingActive()
        if (!needDepth && !needVfx1) return

        val rotSensor = mgr.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: mgr.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (rotSensor != null) {
            depthUsesRotationVector = needDepth
            vrUsesRotationVector = needVfx1
            mgr.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            if (needVfx1) {
                mgr.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
                    mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            if (needDepth) {
                mgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    mgr.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun registerThermalListenerApi29() {
        val pm = powerManager ?: return
        isThermalThrottled.set(pm.currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE)
        val listener = (thermalListenerObj as? PowerManager.OnThermalStatusChangedListener)
            ?: PowerManager.OnThermalStatusChangedListener { status ->
                isThermalThrottled.set(status >= PowerManager.THERMAL_STATUS_MODERATE)
            }.also { thermalListenerObj = it }
        runCatching { pm.addThermalStatusListener(listener) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun unregisterThermalListenerApi29() {
        val pm = powerManager ?: return
        val listener = thermalListenerObj as? PowerManager.OnThermalStatusChangedListener ?: return
        runCatching { pm.removeThermalStatusListener(listener) }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        supportActionBar?.hide()
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyImmersiveFullscreen(this)
        refreshConnectedGamepads()
        refreshPhysicalBindingsCache()
        refreshDisplayHz()

        val backendPref = WindosPrefs.rendererBackendState.intValue
        val driverPath = WindosPrefs.getActiveVulkanDriverPath()
        val backendChanged = backendPref != activeGraphicsBackend
        val driverChanged = driverPath != activeCustomDriverPath
        if (backendChanged || driverChanged) {
            activeGraphicsBackend = backendPref
            activeCustomDriverPath = driverPath
            val wantVulkan = (backendPref != 2) && runCatching { NativeCore.nativeIsVulkanSupported() }.getOrDefault(false)
            if (wantVulkan) {
                if (!useVulkanState.value) {
                    glView?.onPause()
                    useVulkanState.value = true
                    activeBackendLabelState.value = "Vulkan"
                    refreshTelemetryAsync(true)
                } else if (driverChanged) {
                    val surface = vkView?.holder?.surface
                    if (surface != null && surface.isValid) {
                        val ok = vkLock.withLock {
                            NativeCore.nativeVkDestroy()
                            NativeCore.nativeVkInit(surface, driverPath, applicationInfo.nativeLibraryDir, cacheDir.absolutePath)
                        }
                        vulkanReady.set(ok)
                        if (ok) {
                            vkLock.withLock { NativeCore.nativeVkResize(glSurfaceW, glSurfaceH) }
                            pendingVkRender.set(true)
                            refreshTelemetryAsync(true)
                        } else {
                            useVulkanState.value = false
                            activeBackendLabelState.value = "GLES3"
                            showToast(getString(R.string.toast_vulkan_fallback))
                            refreshTelemetryAsync(false)
                        }
                    }
                }
            } else if (useVulkanState.value) {
                vulkanReady.set(false)
                vkLock.withLock { NativeCore.nativeVkDestroy() }
                useVulkanState.value = false
                activeBackendLabelState.value = "GLES3"
                refreshTelemetryAsync(false)
            }
        }
        if (!useVulkanState.value) glView?.onResume()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            registerThermalListenerApi29()
        }
        runCatching { NativeCore.nativeSetRetroArchShader(WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath) }
        applyRuntimeConfig()
        if (!showPauseMenuState.value) {
            isPaused.set(false)
            val muted = PreferenceManager.getDefaultSharedPreferences(applicationContext).getBoolean("audio_muted", false)
            NativeCore.nativeAudioPause(muted)
        }
        registerMotionSensorsIfNeeded()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun onPause() {
        super.onPause()
        isActivityResumed = false
        isPaused.set(true)
        NativeCore.nativeAudioPause(true)
        NativeCore.nativeAudioSetFastForward(1.0f)
        if (isFinishing) {
            performAutoSaveIfConfigured(force = true)
        }
        updatePlayTimeStats()
        sensorManager?.unregisterListener(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            unregisterThermalListenerApi29()
        }
        if (!useVulkanState.value) glView?.onPause()
    }

    override fun onDestroy() {
        performAutoSaveIfConfigured(force = true)
        isRunning.set(false)
        isPaused.set(false)
        pendingVkRender.set(false)
        val thread = emuThread
        emuThread = null
        thread?.interrupt()
        updatePlayTimeStats()
        val handleToDestroy = nativeHandle
        nativeHandle = 0L
        val glViewRef = glView
        glViewRef?.queueEvent { NativeCore.nativeGlesDestroy() }
        Thread({
            runCatching { thread?.join(2000L) }
            coreLock.withLock {
                runCatching { NativeCore.nativeAudioStop() }
                if (handleToDestroy != 0L) {
                    runCatching { NativeCore.nativeUnloadGame(handleToDestroy) }
                    runCatching { NativeCore.nativeDestroy(handleToDestroy) }
                }
            }
            vulkanReady.set(false)
            vkLock.withLock { runCatching { NativeCore.nativeVkDestroy() } }
        }, "StormWindosTeardown").start()
        activityScope.cancel()
        runCatching { inputManager?.unregisterInputDeviceListener(inputDeviceListener) }
        super.onDestroy()
    }

    private fun wrapAngleRad(delta: Float): Float {
        var a = delta
        val pi = PI.toFloat()
        val twoPi = pi * 2f
        while (a > pi) a -= twoPi
        while (a < -pi) a += twoPi
        return a
    }

    private fun updateDepthParallaxTilt(rawRoll: Float, rawPitch: Float) {
        if (!hasDepthBaseline) {
            baseDepthRoll = rawRoll
            baseDepthPitch = rawPitch
            hasDepthBaseline = true
            return
        }
        val targetX = ((rawRoll - baseDepthRoll) / 0.42f).coerceIn(-1f, 1f)
        val targetY = ((rawPitch - baseDepthPitch) / 0.42f).coerceIn(-1f, 1f)
        smoothDepthTiltX += (targetX - smoothDepthTiltX) * 0.18f
        smoothDepthTiltY += (targetY - smoothDepthTiltY) * 0.18f
        NativeCore.nativeSetDepth3dTilt(smoothDepthTiltX.coerceIn(-1f, 1f), smoothDepthTiltY.coerceIn(-1f, 1f))
    }

    private fun updateVfx1HeadTrackingFromOrientation(rawYaw: Float, rawPitch: Float, rawRoll: Float) {
        if (!hasVrBaseline) {
            baseVrYaw = rawYaw
            baseVrPitch = rawPitch
            baseVrRoll = rawRoll
            hasVrBaseline = true
            return
        }
        val relYaw = wrapAngleRad(rawYaw - baseVrYaw)
        val relPitch = wrapAngleRad(rawPitch - baseVrPitch)
        val relRoll = wrapAngleRad(rawRoll - baseVrRoll)
        NativeCore.nativeSetVrHeadTracking(nativeHandle, relYaw, relPitch, relRoll)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val needDepth = WindosPrefs.depth3dModeState.intValue == 1
        val needVfx1 = isVfx1HeadTrackingActive()
        if (event == null || nativeHandle == 0L || (!needDepth && !needVfx1)) return

        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(depthRotMatrix, event.values)
                val dispRot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    display?.rotation ?: Surface.ROTATION_0
                } else {
                    @Suppress("DEPRECATION")
                    windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                }
                val (axisX, axisY) = when (dispRot) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(depthRotMatrix, axisX, axisY, depthRemappedMatrix)
                SensorManager.getOrientation(depthRemappedMatrix, depthOrientAngles)
                if (needDepth && depthUsesRotationVector) {
                    updateDepthParallaxTilt(depthOrientAngles[2], depthOrientAngles[1])
                }
                if (needVfx1 && vrUsesRotationVector) {
                    updateVfx1HeadTrackingFromOrientation(
                        depthOrientAngles[0],
                        depthOrientAngles[1],
                        depthOrientAngles[2],
                    )
                }
            }
            Sensor.TYPE_GYROSCOPE -> if (needVfx1 && !vrUsesRotationVector) {
                val ts = event.timestamp
                if (lastGyroTimestampNs != 0L && ts > lastGyroTimestampNs) {
                    val dt = ((ts - lastGyroTimestampNs) * 1e-9f).coerceIn(0f, 0.1f)
                    vfx1GyroPitch += event.values[0] * dt
                    vfx1GyroYaw += event.values[1] * dt
                    vfx1GyroRoll += event.values[2] * dt
                    NativeCore.nativeSetVrHeadTracking(nativeHandle, vfx1GyroYaw, vfx1GyroPitch, vfx1GyroRoll)
                }
                lastGyroTimestampNs = ts
            }
            Sensor.TYPE_ACCELEROMETER -> if (needDepth && !depthUsesRotationVector) {
                updateDepthParallaxTilt((event.values[0] / 9.81f).coerceIn(-1f, 1f), (event.values[1] / 9.81f).coerceIn(-1f, 1f))
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return super.onKeyDown(keyCode, event)
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_BUTTON_MODE) {
            togglePauseMenu()
            return true
        }
        val dev = event?.device
        val port = if (dev != null) resolveNativePortForDevice(dev.id) else 0
        val bindings = cachedBindings.getOrElse(port) { emptyList() }
        val matches = bindings.filter { (_, code) -> !GamepadAxisBinding.isAxis(code) && code != 0 && code == keyCode }
        if (matches.isNotEmpty()) {
            var handled = false
            for ((act, _) in matches) {
                if (act.isHotkey) {
                    if (event?.repeatCount == 0) handleHotkey(act, pressed = true)
                    handled = true
                } else if (act.coreKeyMask != 0) {
                    physicalKeyMask[port].updateAndGet { it or act.coreKeyMask }
                    pushCombinedKeys(port)
                    handled = true
                }
            }
            if (handled) return true
        }
        val isHardwareKeyboard = event != null && (event.source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        if (isHardwareKeyboard) {
            val retroKey = mapAndroidKeyToRetroKey(keyCode)
            if (retroKey != 0 && nativeHandle != 0L) {
                val uni = event?.unicodeChar ?: 0
                NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, true, uni, 0)
                return true
            }
        }
        val fallbackRetro = mapAndroidKeyToRetroKey(keyCode)
        if (fallbackRetro != 0 && nativeHandle != 0L) {
            NativeCore.nativeSendKeyEvent(nativeHandle, fallbackRetro, true, event?.unicodeChar ?: 0, 0)
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN) return super.onKeyUp(keyCode, event)
        val dev = event?.device
        val port = if (dev != null) resolveNativePortForDevice(dev.id) else 0
        val bindings = cachedBindings.getOrElse(port) { emptyList() }
        val matches = bindings.filter { (_, code) -> !GamepadAxisBinding.isAxis(code) && code != 0 && code == keyCode }
        if (matches.isNotEmpty()) {
            var handled = false
            for ((act, _) in matches) {
                if (act.isHotkey) {
                    handleHotkey(act, pressed = false)
                    handled = true
                } else if (act.coreKeyMask != 0) {
                    physicalKeyMask[port].updateAndGet { it and act.coreKeyMask.inv() }
                    pushCombinedKeys(port)
                    handled = true
                }
            }
            if (handled) return true
        }
        val isHardwareKeyboard = event != null && (event.source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        if (isHardwareKeyboard) {
            val retroKey = mapAndroidKeyToRetroKey(keyCode)
            if (retroKey != 0 && nativeHandle != 0L) {
                NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, false, event?.unicodeChar ?: 0, 0)
                return true
            }
        }
        val fallbackRetro = mapAndroidKeyToRetroKey(keyCode)
        if (fallbackRetro != 0 && nativeHandle != 0L) {
            NativeCore.nativeSendKeyEvent(nativeHandle, fallbackRetro, false, event?.unicodeChar ?: 0, 0)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (com.stormwindos.emulator.ui.theme.isSoftwareKeyboardVisible(window?.decorView)) {
            return super.dispatchKeyEvent(event)
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent?): Boolean {
        if (com.stormwindos.emulator.ui.theme.isSoftwareKeyboardVisible(window?.decorView)) {
            return super.dispatchGenericMotionEvent(ev)
        }
        if (ev != null &&
            !showPauseMenuState.value &&
            ((ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
        ) {
            if (handleGamepadMotionEvent(ev)) return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        if (event != null &&
            ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
        ) {
            if (handleGamepadMotionEvent(event)) return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun readAxisWithFallback(event: MotionEvent, boundAxis: Int): Float {
        val raw = event.getAxisValue(boundAxis)
        return when (boundAxis) {
            MotionEvent.AXIS_LTRIGGER -> maxOf(raw, event.getAxisValue(MotionEvent.AXIS_BRAKE))
            MotionEvent.AXIS_BRAKE -> maxOf(raw, event.getAxisValue(MotionEvent.AXIS_LTRIGGER))
            MotionEvent.AXIS_RTRIGGER -> maxOf(raw, event.getAxisValue(MotionEvent.AXIS_GAS))
            MotionEvent.AXIS_GAS -> maxOf(raw, event.getAxisValue(MotionEvent.AXIS_RTRIGGER))
            MotionEvent.AXIS_Z -> if (abs(raw) >= 0.08f) raw else event.getAxisValue(MotionEvent.AXIS_RX)
            MotionEvent.AXIS_RX -> if (abs(raw) >= 0.08f) raw else event.getAxisValue(MotionEvent.AXIS_Z)
            MotionEvent.AXIS_RZ -> if (abs(raw) >= 0.08f) raw else event.getAxisValue(MotionEvent.AXIS_RY)
            MotionEvent.AXIS_RY -> if (abs(raw) >= 0.08f) raw else event.getAxisValue(MotionEvent.AXIS_RZ)
            else -> raw
        }
    }

    private fun handleGamepadMotionEvent(event: MotionEvent): Boolean {
        val port = resolveNativePortForDevice(event.deviceId)
        val baselines = deviceAxisBaselines.getOrPut(event.deviceId) { HashMap() }
        val bindings = cachedBindings.getOrElse(port) { emptyList() }
        val boundAxes = HashSet<Int>()

        for ((action, code) in bindings) {
            if (!GamepadAxisBinding.isAxis(code)) continue
            val axis = GamepadAxisBinding.axisOf(code)
            val neg = GamepadAxisBinding.isNegative(code)
            boundAxes.add(axis)
            val raw = readAxisWithFallback(event, axis)
            val base = baselines.getOrPut(axis) {
                if (abs(raw) > 0.7f) raw else 0f
            }
            val norm = (raw - base).coerceIn(-1f, 1f)
            val mag = if (neg) -norm else norm
            val wasActive = activeAxisActions[port].contains(action)
            val isActive = if (wasActive) mag >= 0.35f else mag >= 0.55f
            if (isActive != wasActive) {
                if (isActive) activeAxisActions[port].add(action) else activeAxisActions[port].remove(action)
                if (action.isHotkey) {
                    handleHotkey(action, pressed = isActive)
                } else if (action.coreKeyMask != 0) {
                    physicalKeyMask[port].updateAndGet {
                        if (isActive) (it or action.coreKeyMask) else (it and action.coreKeyMask.inv())
                    }
                }
            }
        }

        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        val stickX = event.getAxisValue(MotionEvent.AXIS_X)
        val stickY = event.getAxisValue(MotionEvent.AXIS_Y)
        val ax = if (abs(hatX) > 0.3f) hatX else stickX
        val ay = if (abs(hatY) > 0.3f) hatY else stickY

        var maskBits = 0
        if (MotionEvent.AXIS_X !in boundAxes && MotionEvent.AXIS_HAT_X !in boundAxes) {
            if (ax < -0.45f) maskBits = maskBits or NativeCore.KEY_LEFT
            if (ax > 0.45f) maskBits = maskBits or NativeCore.KEY_RIGHT
        }
        if (MotionEvent.AXIS_Y !in boundAxes && MotionEvent.AXIS_HAT_Y !in boundAxes) {
            if (ay < -0.45f) maskBits = maskBits or NativeCore.KEY_UP
            if (ay > 0.45f) maskBits = maskBits or NativeCore.KEY_DOWN
        }

        val lTrig = maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
        val rTrig = maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
        if (MotionEvent.AXIS_LTRIGGER !in boundAxes && MotionEvent.AXIS_BRAKE !in boundAxes && lTrig > 0.35f) {
            maskBits = maskBits or NativeCore.KEY_L
        }
        if (MotionEvent.AXIS_RTRIGGER !in boundAxes && MotionEvent.AXIS_GAS !in boundAxes && rTrig > 0.35f) {
            maskBits = maskBits or NativeCore.KEY_R
        }

        val axisControlled = NativeCore.KEY_LEFT or NativeCore.KEY_RIGHT or
            NativeCore.KEY_UP or NativeCore.KEY_DOWN or
            NativeCore.KEY_L or NativeCore.KEY_R
        physicalKeyMask[port].updateAndGet { (it and axisControlled.inv()) or maskBits }
        physLx[port] = if (MotionEvent.AXIS_X in boundAxes) 0 else (stickX * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
        physLy[port] = if (MotionEvent.AXIS_Y in boundAxes) 0 else (stickY * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
        val rawRx = if (MotionEvent.AXIS_Z in boundAxes || MotionEvent.AXIS_RX in boundAxes) 0f else readAxisWithFallback(event, MotionEvent.AXIS_Z)
        val rawRy = if (MotionEvent.AXIS_RZ in boundAxes || MotionEvent.AXIS_RY in boundAxes) 0f else readAxisWithFallback(event, MotionEvent.AXIS_RZ)
        physRx[port] = (rawRx * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
        physRy[port] = (rawRy * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
        pushCombinedKeys(port)
        return true
    }

    private fun handleHotkey(action: WindosPhysicalAction, pressed: Boolean) {
        when (action) {
            WindosPhysicalAction.MOUSE_LEFT -> if (nativeHandle != 0L) {
                NativeCore.nativeSendMouseEvent(nativeHandle, 0, 0, 0, 0, false, if (pressed) NativeCore.MOUSE_LEFT else 0, 0)
            }
            WindosPhysicalAction.MOUSE_RIGHT -> if (nativeHandle != 0L) {
                NativeCore.nativeSendMouseEvent(nativeHandle, 0, 0, 0, 0, false, if (pressed) NativeCore.MOUSE_RIGHT else 0, 0)
            }
            WindosPhysicalAction.TOGGLE_KEYBOARD -> if (pressed) showVirtualKeyboardState.value = !showVirtualKeyboardState.value
            WindosPhysicalAction.TOGGLE_MOUSE -> if (pressed) touchMouseEnabledState.value = !touchMouseEnabledState.value
            WindosPhysicalAction.QUICK_SAVE -> if (pressed) saveStateSlot(1)
            WindosPhysicalAction.QUICK_LOAD -> if (pressed) loadStateSlot(1)
            WindosPhysicalAction.FAST_FORWARD -> {
                val hold = WindosPrefs.fastForwardModeState.value.equals("hold", ignoreCase = true)
                if (hold) setFastForwardActive(pressed)
                else if (pressed) setFastForwardActive(!fastForwardState.value)
            }
            WindosPhysicalAction.HOLD_FAST_FORWARD -> setFastForwardActive(pressed)
            WindosPhysicalAction.REWIND -> setRewindActive(pressed)
            WindosPhysicalAction.SCREENSHOT -> if (pressed) captureScreenshot()
            WindosPhysicalAction.DISK_SWAP -> if (pressed) swapNextDisk()
            WindosPhysicalAction.OPEN_MENU,
            WindosPhysicalAction.PAUSE_MENU -> if (pressed) togglePauseMenu()
            else -> Unit
        }
    }

    private fun mapAndroidKeyToRetroKey(keyCode: Int): Int = when (keyCode) {
        KeyEvent.KEYCODE_DEL -> NativeCore.RETROK_BACKSPACE
        KeyEvent.KEYCODE_TAB -> NativeCore.RETROK_TAB
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> NativeCore.RETROK_RETURN
        KeyEvent.KEYCODE_ESCAPE -> NativeCore.RETROK_ESCAPE
        KeyEvent.KEYCODE_SPACE -> NativeCore.RETROK_SPACE
        KeyEvent.KEYCODE_DPAD_UP -> NativeCore.RETROK_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> NativeCore.RETROK_DOWN
        KeyEvent.KEYCODE_DPAD_RIGHT -> NativeCore.RETROK_RIGHT
        KeyEvent.KEYCODE_DPAD_LEFT -> NativeCore.RETROK_LEFT
        KeyEvent.KEYCODE_INSERT -> NativeCore.RETROK_INSERT
        KeyEvent.KEYCODE_MOVE_HOME -> NativeCore.RETROK_HOME
        KeyEvent.KEYCODE_MOVE_END -> NativeCore.RETROK_END
        KeyEvent.KEYCODE_PAGE_UP -> NativeCore.RETROK_PAGEUP
        KeyEvent.KEYCODE_PAGE_DOWN -> NativeCore.RETROK_PAGEDOWN
        KeyEvent.KEYCODE_FORWARD_DEL -> NativeCore.RETROK_DELETE
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> NativeCore.RETROK_LSHIFT
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> NativeCore.RETROK_LCTRL
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> NativeCore.RETROK_LALT
        KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT -> NativeCore.RETROK_LSUPER
        KeyEvent.KEYCODE_F1 -> NativeCore.RETROK_F1
        KeyEvent.KEYCODE_F2 -> NativeCore.RETROK_F2
        KeyEvent.KEYCODE_F3 -> NativeCore.RETROK_F3
        KeyEvent.KEYCODE_F4 -> NativeCore.RETROK_F4
        KeyEvent.KEYCODE_F5 -> NativeCore.RETROK_F5
        KeyEvent.KEYCODE_F6 -> NativeCore.RETROK_F6
        KeyEvent.KEYCODE_F7 -> NativeCore.RETROK_F7
        KeyEvent.KEYCODE_F8 -> NativeCore.RETROK_F8
        KeyEvent.KEYCODE_F9 -> NativeCore.RETROK_F9
        KeyEvent.KEYCODE_F10 -> NativeCore.RETROK_F10
        KeyEvent.KEYCODE_F11 -> NativeCore.RETROK_F11
        KeyEvent.KEYCODE_F12 -> NativeCore.RETROK_F12
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> ('0'.code + (keyCode - KeyEvent.KEYCODE_0))
        in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z -> ('a'.code + (keyCode - KeyEvent.KEYCODE_A))
        KeyEvent.KEYCODE_MINUS -> '-'.code
        KeyEvent.KEYCODE_EQUALS -> '='.code
        KeyEvent.KEYCODE_LEFT_BRACKET -> '['.code
        KeyEvent.KEYCODE_RIGHT_BRACKET -> ']'.code
        KeyEvent.KEYCODE_BACKSLASH -> '\\'.code
        KeyEvent.KEYCODE_SEMICOLON -> ';'.code
        KeyEvent.KEYCODE_APOSTROPHE -> '\''.code
        KeyEvent.KEYCODE_COMMA -> ','.code
        KeyEvent.KEYCODE_PERIOD -> '.'.code
        KeyEvent.KEYCODE_SLASH -> '/'.code
        KeyEvent.KEYCODE_GRAVE -> '`'.code
        else -> 0
    }
}

@Composable
private fun FpsBadge(
    fpsState: State<Int>,
    compilerStatsState: State<CompilerStats>,
    modifier: Modifier = Modifier,
) {
    val showFps = WindosPrefs.showFpsCounterState.value
    val showTelemetry = WindosPrefs.showCompilerTelemetryState.value
    if (!showFps && !showTelemetry) return
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x990A0D16))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (showFps) {
            Text(
                text = "${fpsState.value} FPS",
                color = Color(0xFF00E5FF),
                fontFamily = WatermelonMono,
                fontSize = 10.sp,
            )
        }
        if (showTelemetry) {
            val stats = compilerStatsState.value
            val modeName = when (WindosPrefs.getEffectiveCompilerMode()) {
                NativeCore.COMPILER_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility)
                NativeCore.COMPILER_BALANCED -> stringResource(R.string.compiler_profile_balanced)
                NativeCore.COMPILER_PERFORMANCE -> stringResource(R.string.compiler_profile_performance)
                NativeCore.COMPILER_ULTRA -> stringResource(R.string.compiler_profile_ultra)
                else -> stringResource(R.string.compiler_profile_auto)
            }
            Text(
                text = "COMPILER:$modeName ${String.format(Locale.US, "%.1f", stats.speedMhz)}MHz B:${stats.x86Blocks + stats.msxBlocks}",
                color = Color(0xFF22C55E),
                fontFamily = WatermelonMono,
                fontSize = 9.5.sp,
            )
        }
    }
}
