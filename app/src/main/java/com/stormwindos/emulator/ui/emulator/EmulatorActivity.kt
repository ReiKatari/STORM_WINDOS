package com.stormwindos.emulator.ui.emulator

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.common.stormBottomSystemBarPadding
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormwindos.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormwindos.emulator.ui.emulator.overlay.VirtualGamepadOverlay
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormwindos.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.settings.SettingsActivity
import com.stormwindos.emulator.ui.settings.WindosInputPrefs
import com.stormwindos.emulator.ui.settings.WindosPhysicalAction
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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.locks.LockSupport
import java.util.concurrent.locks.ReentrantLock
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.withLock
import kotlin.math.min
import kotlin.math.roundToInt

class EmulatorActivity : AppCompatActivity(), SensorEventListener {
    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"
        const val EXTRA_ROM_PATH = "extra_rom_path"
        const val EXTRA_PLATFORM = "extra_platform"
        private const val APP_VERSION_STAMP = "1.0.0"
        private const val FRAME_DURATION_NS = 16_666_667L
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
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
    @Volatile private var displayRefreshHz: Float = 60f
    @Volatile private var activeGraphicsBackend: Int = 0
    @Volatile private var activeCustomDriverPath: String = ""

    private val isPaused = AtomicBoolean(false)
    private val isRunning = AtomicBoolean(false)
    private val touchKeyMask = AtomicInteger(0)
    private val physicalKeyMask = AtomicInteger(0)
    private var emuThread: Thread? = null
    private var sessionStartMs = 0L

    private var sensorManager: SensorManager? = null
    private var powerManager: PowerManager? = null
    private var thermalListenerObj: Any? = null
    private val isThermalThrottled = AtomicBoolean(false)
    @Volatile private var isActivityResumed = false
    @Volatile private var activeDepth3dMode = 0
    @Volatile private var depthUsesRotationVector = false
    @Volatile private var hasDepthBaseline = false
    @Volatile private var baseDepthPitch = 0f
    @Volatile private var baseDepthRoll = 0f
    @Volatile private var smoothDepthTiltX = 0f
    @Volatile private var smoothDepthTiltY = 0f
    private val depthRotMatrix = FloatArray(9)
    private val depthRemappedMatrix = FloatArray(9)
    private val depthOrientAngles = FloatArray(3)

    private val showPauseMenuState = mutableStateOf(false)
    private val showSkinPickerState = mutableStateOf(false)
    private val showOverlayPickerState = mutableStateOf(false)
    private val showRamFinderState = mutableStateOf(false)
    private val showMultiplayerState = mutableStateOf(false)
    private val showVirtualKeyboardState = mutableStateOf(false)
    private val touchMouseEnabledState = mutableStateOf(false)
    private val activeCoreLabelState = mutableStateOf("DOSBox Pure")
    private val activeBackendLabelState = mutableStateOf("GLES3")
    private val statusToastState = mutableStateOf<String?>(null)
    private val compilerStatsState = mutableStateOf(CompilerStats())
    private val fpsCounterState = mutableIntStateOf(60)
    private val videoWidthState = mutableIntStateOf(640)
    private val videoHeightState = mutableIntStateOf(400)

    @Volatile private var glVpX = 0
    @Volatile private var glVpY = 0
    @Volatile private var vkVpY = 0
    @Volatile private var glVpW = 1
    @Volatile private var glVpH = 1
    @Volatile private var glSurfaceW = 1
    @Volatile private var glSurfaceH = 1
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
        touchMouseEnabledState.value = WindosPrefs.getOverlayProfile(activeSystem).directTouchMouse || activeSystem.isWindows

        if (activeSystem.isMsx) {
            videoWidthState.intValue = 256
            videoHeightState.intValue = 212
        } else {
            videoWidthState.intValue = 640
            videoHeightState.intValue = 400
        }

        ensureMsxSystemExtracted()
        ShaderRepository.ensureExtracted(this)

        val initOverlay = WindosPrefs.getOverlayProfile(activeSystem)
        runCatching { NativeCore.nativeSetRetroArchShader(initOverlay.retroArchShaderPath) }

        refreshDisplayHz()
        val backendPref = WindosPrefs.rendererBackendState.intValue
        activeGraphicsBackend = backendPref
        activeCustomDriverPath = WindosPrefs.getActiveVulkanDriverPath()
        val wantVulkan = when (backendPref) {
            1 -> true
            2 -> false
            else -> runCatching { NativeCore.nativeIsVulkanSupported() }.getOrDefault(false)
        }
        useVulkanState.value = wantVulkan
        activeBackendLabelState.value = if (wantVulkan) "Vulkan" else "GLES3"
        refreshTelemetryAsync(wantVulkan)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager

        val glSurface = createGlSurfaceView()
        glView = glSurface
        val vkSurface = createVulkanSurfaceView()
        vkView = vkSurface

        setContent {
            val overlayProfile = WindosPrefs.getOverlayProfile(activeSystem)
            val systemThemeOverride = remember(overlayProfile.uiThemeKey) {
                overlayProfile.uiThemeKey.takeIf { it.isNotBlank() }?.let { Theme.fromPreference(it) }
            }
            StormWatermelonTheme(themeOverride = systemThemeOverride) {
                val skinKey = WindosPrefs.getSkinKey(activeSystem)
                val skinDim = WindosPrefs.getSkinDimming(activeSystem)
                val skinId = remember(skinKey, activeSystem) { WindosSkinId.fromKey(skinKey, activeSystem) }
                val isVulkanActive = useVulkanState.value
                val showKbd by showVirtualKeyboardState
                val touchMouse by touchMouseEnabledState

                LaunchedEffect(overlayProfile.retroArchShaderPath) {
                    runCatching { NativeCore.nativeSetRetroArchShader(overlayProfile.retroArchShaderPath) }
                }

                LaunchedEffect(
                    overlayProfile.shaderOverlay,
                    WindosPrefs.fsrModeState.intValue,
                    WindosPrefs.fsrQualityState.intValue,
                    WindosPrefs.rcasSharpnessState.value,
                    WindosPrefs.depth3dModeState.intValue,
                    WindosPrefs.depth3dStrengthState.value,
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

                BackHandler {
                    togglePauseMenu()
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

                    LaunchedEffect(activeScreenCfg.rotationDeg) {
                        activeRotationDeg = activeScreenCfg.rotationDeg
                        requestVideoRender()
                    }

                    val screenRect = remember(
                        wPx, hPx, activeScreenCfg,
                        videoWidthState.intValue, videoHeightState.intValue,
                    ) {
                        computeViewportRect(
                            containerW = wPx.toFloat(),
                            containerH = hPx.toFloat(),
                            cfg = activeScreenCfg,
                            nativeW = videoWidthState.intValue,
                            nativeH = videoHeightState.intValue,
                        )
                    }

                    SideEffect {
                        glVpX = screenRect.left.roundToInt()
                        glVpY = (hPx - screenRect.bottom).roundToInt().coerceAtLeast(0)
                        vkVpY = screenRect.top.roundToInt().coerceAtLeast(0)
                        glVpW = screenRect.width.roundToInt().coerceAtLeast(1)
                        glVpH = screenRect.height.roundToInt().coerceAtLeast(1)
                    }

                    if (isVulkanActive) {
                        AndroidView(factory = { vkSurface }, modifier = Modifier.fillMaxSize())
                    } else {
                        AndroidView(factory = { glSurface }, modifier = Modifier.fillMaxSize())
                    }

                    val isFullscreenMode = activeScreenCfg.screenPreset == 1 ||
                        activeScreenCfg.screenPreset == 2 ||
                        (activeScreenCfg.useCustom && activeScreenCfg.widthFraction >= 0.96f && activeScreenCfg.heightFraction >= 0.88f)
                    val effectiveSkinId = if (isFullscreenMode && activeScreenCfg.hideSkinInFullscreen) WindosSkinId.NONE else skinId

                    ConsoleSkinOverlayView(
                        skin = effectiveSkinId,
                        screenRect = activeScreenCfg,
                        isLandscape = isLandscape,
                        dimmingPct = skinDim,
                        modifier = Modifier.fillMaxSize(),
                    )

                    VirtualGamepadOverlay(
                        system = activeSystem,
                        profile = overlayProfile,
                        isLandscape = isLandscape,
                        showVirtualKeyboard = showKbd,
                        touchMouseEnabled = touchMouse,
                        onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                        onToggleMouse = {
                            val next = !touchMouseEnabledState.value
                            touchMouseEnabledState.value = next
                            showToast(if (next) "Touch Mouse ON" else "Touch Mouse OFF")
                        },
                        onGamepadMaskChanged = { mask ->
                            touchKeyMask.set(mask)
                            pushCombinedKeys()
                        },
                        onSendRetroKey = { retroKey, pressed, unicodeChar ->
                            if (nativeHandle != 0L) {
                                NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, pressed, unicodeChar, 0)
                            }
                        },
                        onSendMouseDelta = { dx, dy, buttonsMask ->
                            if (nativeHandle != 0L) {
                                NativeCore.nativeSendMouseEvent(nativeHandle, dx, dy, 0, 0, false, buttonsMask, 0)
                            }
                        },
                        onOpenMenu = { togglePauseMenu() },
                        onQuickSave = { saveStateSlot(1) },
                        onQuickLoad = { loadStateSlot(1) },
                    )

                    // Optional Compiler Telemetry + FPS HUD
                    if (WindosPrefs.showFpsCounterState.value || WindosPrefs.showCompilerTelemetryState.value) {
                        val stats = compilerStatsState.value
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .stormTopSystemBarPadding()
                                .stormHorizontalSafePadding()
                                .padding(start = 10.dp, top = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x990A0D16))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            if (WindosPrefs.showFpsCounterState.value) {
                                Text(
                                    text = "${fpsCounterState.intValue} FPS | ${activeBackendLabelState.value}",
                                    color = Color(0xFF00E5FF),
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.sp,
                                )
                            }
                            if (WindosPrefs.showCompilerTelemetryState.value) {
                                val modeName = when (WindosPrefs.getEffectiveCompilerMode()) {
                                    NativeCore.COMPILER_OFF -> "OFF"
                                    NativeCore.COMPILER_BALANCED -> "BAL"
                                    NativeCore.COMPILER_TURBO -> "TURBO"
                                    else -> "MAX"
                                }
                                Text(
                                    text = "JIT:$modeName ${String.format("%.1f", stats.speedMhz)}MHz B:${stats.x86Blocks + stats.msxBlocks}",
                                    color = Color(0xFF22C55E),
                                    fontFamily = WatermelonMono,
                                    fontSize = 9.5.sp,
                                )
                            }
                        }
                    }

                    statusToastState.value?.let { msg ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .stormBottomSystemBarPadding()
                                .stormHorizontalSafePadding()
                                .padding(bottom = 24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xD90A0D16))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        ) {
                            Text(msg, color = Color(0xFF00E5FF), fontFamily = WatermelonMono, fontSize = 12.sp)
                        }
                    }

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
                            onResume = { setPaused(false) },
                            onQuickSave = { slot -> saveStateSlot(slot) },
                            onQuickLoad = { slot -> loadStateSlot(slot) },
                            onSaveSlot = { slot -> saveStateSlot(slot) },
                            onLoadSlot = { slot -> loadStateSlot(slot) },
                            onToggleKeyboard = { showVirtualKeyboardState.value = !showVirtualKeyboardState.value },
                            onToggleMouse = { touchMouseEnabledState.value = !touchMouseEnabledState.value },
                            onOpenSkinPicker = { showSkinPickerState.value = true },
                            onOpenOverlayPicker = { showOverlayPickerState.value = true },
                            onOpenLayoutEditor = {
                                val intent = Intent(this@EmulatorActivity, LayoutEditorActivity::class.java).apply {
                                    putExtra("system", activeSystem.name)
                                }
                                startActivity(intent)
                            },
                            onOpenRamFinder = { showRamFinderState.value = true },
                            onOpenMultiplayer = { showMultiplayerState.value = true },
                            onConfigApplied = { applyRuntimeConfig() },
                            onTakeScreenshot = { captureScreenshot() },
                            onOpenSettings = {
                                startActivity(Intent(this@EmulatorActivity, SettingsActivity::class.java))
                            },
                            onReset = {
                                coreLock.withLock {
                                    if (nativeHandle != 0L) NativeCore.nativeReset(nativeHandle)
                                }
                                setPaused(false)
                            },
                            onExit = {
                                updatePlayTimeStats()
                                finish()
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
                        ConsoleSkinPickerDialog(
                            initialSystem = activeSystem,
                            onDismiss = { showSkinPickerState.value = false },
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
                }
            }
        }

        bootNativeCore(rom)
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
            title = file.nameWithoutExtension.ifBlank { "Session" },
            fileName = file.name,
            path = file.absolutePath,
            system = ConsoleSystem.fromPlatform(detected),
            fileSizeBytes = if (file.isFile) file.length() else 0L,
        )
    }

    private fun ensureMsxSystemExtracted() {
        runCatching {
            val msxDir = File(filesDir, "msx_system")
            val marker = File(msxDir, ".extracted_1_0_0")
            if (!marker.exists() || marker.readText().trim() != APP_VERSION_STAMP) {
                copyAssetDir("msx_system", msxDir)
                msxDir.mkdirs()
                marker.writeText(APP_VERSION_STAMP)
            }
        }
    }

    private fun copyAssetDir(assetPath: String, outDir: File) {
        val list = assets.list(assetPath) ?: return
        if (list.isEmpty()) {
            outDir.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                FileOutputStream(outDir).use { output -> input.copyTo(output) }
            }
        } else {
            outDir.mkdirs()
            for (child in list) {
                copyAssetDir("$assetPath/$child", File(outDir, child))
            }
        }
    }

    private fun computeViewportRect(
        containerW: Float,
        containerH: Float,
        cfg: ScreenRectConfig,
        nativeW: Int,
        nativeH: Int,
    ): Rect {
        val wf = if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 1.0f else cfg.widthFraction.coerceIn(0.25f, 1.0f)
        val hf = if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 1.0f else cfg.heightFraction.coerceIn(0.25f, 1.0f)
        val maxW = containerW * wf
        val maxH = containerH * hf
        val cx = containerW * if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 0.50f else cfg.centerX
        val cy = containerH * if (cfg.screenPreset == 1 || cfg.screenPreset == 2) 0.50f else cfg.centerY

        val nw = nativeW.coerceAtLeast(1).toFloat()
        val nh = nativeH.coerceAtLeast(1).toFloat()
        val (outW, outH) = when (cfg.aspectMode) {
            2, 3 -> maxW to maxH
            1 -> {
                val scale = min(maxW / nw, maxH / nh).toInt().coerceAtLeast(1).toFloat()
                (nw * scale).coerceAtMost(maxW) to (nh * scale).coerceAtMost(maxH)
            }
            else -> {
                val aspect = nw / nh
                if (maxW / maxH > aspect) (maxH * aspect) to maxH else maxW to (maxW / aspect)
            }
        }
        val left = (cx - outW / 2f).coerceIn(0f, (containerW - outW).coerceAtLeast(0f))
        val top = (cy - outH / 2f).coerceIn(0f, (containerH - outH).coerceAtLeast(0f))
        return Rect(left, top, left + outW, top + outH)
    }

    private fun createGlSurfaceView(): GLSurfaceView = GLSurfaceView(this).apply {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
        setRenderer(object : GLSurfaceView.Renderer {
            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                NativeCore.nativeGlesInit("")
                runCatching { NativeCore.nativeSetRetroArchShader(WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath) }
                syncPostProcessConfig()
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                glSurfaceW = width.coerceAtLeast(1)
                glSurfaceH = height.coerceAtLeast(1)
                NativeCore.nativeGlesResize(glSurfaceW, glSurfaceH)
            }

            override fun onDrawFrame(gl: GL10?) {
                val h = nativeHandle
                if (h == 0L) return
                val displayMode = WindosPrefs.getOverlayProfile(activeSystem).shaderOverlay
                coreLock.withLock {
                    NativeCore.nativeGlesRender(h, glVpX, glVpY, glVpW, glVpH, displayMode)
                }
            }
        })
        renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
    }

    private fun createVulkanSurfaceView(): SurfaceView = SurfaceView(this).apply {
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                val driverPath = WindosPrefs.getActiveVulkanDriverPath()
                val hookDir = applicationInfo.nativeLibraryDir
                val tmpDir = cacheDir.absolutePath
                val ok = vkLock.withLock {
                    NativeCore.nativeVkInit(holder.surface, driverPath, hookDir, tmpDir)
                }
                if (ok) {
                    vulkanReady.set(true)
                    activeBackendLabelState.value = "Vulkan"
                    runCatching { NativeCore.nativeSetRetroArchShader(WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath) }
                    syncPostProcessConfig()
                    pendingVkRender.set(true)
                    refreshTelemetryAsync(true)
                } else {
                    vulkanReady.set(false)
                    useVulkanState.value = false
                    activeBackendLabelState.value = "GLES3"
                    showToast(getString(R.string.toast_vulkan_fallback))
                    refreshTelemetryAsync(false)
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                glSurfaceW = width.coerceAtLeast(1)
                glSurfaceH = height.coerceAtLeast(1)
                refreshDisplayHz()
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

    private fun refreshTelemetryAsync(expectVulkan: Boolean) {
        activityScope.launch(Dispatchers.IO) {
            val tel = VulkanDriverRepository.readGraphicsTelemetry(this@EmulatorActivity)
            val vkLabel = tel.vulkanDeviceApi.ifBlank { tel.vulkanInstanceApi }.let { ver ->
                if (ver.isNotBlank()) "Vulkan $ver" else "Vulkan"
            }
            val glesLabel = if (tel.glesVersion.isNotBlank()) "GLES ${tel.glesVersion}" else "GLES3"
            withContext(Dispatchers.Main) {
                if (expectVulkan && !tel.vulkanSupported) {
                    useVulkanState.value = false
                    activeBackendLabelState.value = glesLabel
                } else {
                    activeBackendLabelState.value = if (useVulkanState.value) vkLabel else glesLabel
                }
            }
        }
    }

    private fun renderVulkanFrame() {
        if (!vulkanReady.get() || nativeHandle == 0L) return
        val linear = WindosPrefs.getOverlayProfile(activeSystem).shaderOverlay != NativeCore.FILTER_NEAREST
        vkLock.withLock {
            if (vulkanReady.get()) {
                coreLock.withLock {
                    if (nativeHandle != 0L) {
                        NativeCore.nativeVkRender(nativeHandle, glVpX, vkVpY, glVpW, glVpH, linear, activeRotationDeg)
                    }
                }
            }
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

    private fun bootNativeCore(rom: RomEntry) {
        activityScope.launch(Dispatchers.IO) {
            val h = NativeCore.nativeCreate()
            if (h == 0L) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EmulatorActivity, getString(R.string.toast_core_start_fail), Toast.LENGTH_LONG).show()
                    finish()
                }
                return@launch
            }

            val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
            val msxSysDir = WindosPrefs.customSystemBiosDirState.value.ifBlank {
                File(filesDir, "msx_system").absolutePath
            }
            val saveDir = RomRepository.getSaveDir(this@EmulatorActivity).absolutePath

            val loadedOk = coreLock.withLock {
                nativeHandle = h
                NativeCore.nativeSetDirectories(h, msxSysDir, saveDir)

                if (rom.system == ConsoleSystem.WINDOWS_3X) {
                    val img = WindosPrefs.win3xDiskPathState.value.ifBlank {
                        prefs.getString("win3x_disk_path", "") ?: ""
                    }
                    if (img.isNotBlank()) NativeCore.nativeSetOsDiskImage(h, img)
                } else if (rom.system == ConsoleSystem.WINDOWS_9X) {
                    val img = WindosPrefs.win9xDiskPathState.value.ifBlank {
                        prefs.getString("win9x_disk_path", "") ?: ""
                    }
                    if (img.isNotBlank()) NativeCore.nativeSetOsDiskImage(h, img)
                }

                NativeCore.nativeSetCompilerMode(h, WindosPrefs.getEffectiveCompilerMode())
                applyCoreOptionsLocked(h)

                val rc = NativeCore.nativeLoadGame(h, rom.path, rom.system.platformId)
                if (rc != 0) {
                    NativeCore.nativeDestroy(h)
                    nativeHandle = 0L
                    false
                } else {
                    val wh = IntArray(2)
                    NativeCore.nativeGetVideoInfo(h, wh)
                    if (wh[0] > 0 && wh[1] > 0) {
                        videoWidthState.intValue = wh[0]
                        videoHeightState.intValue = wh[1]
                    }
                    val info = NativeCore.getRomInfo(h)
                    activeCoreLabelState.value = info.core.ifBlank {
                        if (rom.system.isMsx) "blueMSX" else "DOSBox Pure"
                    }
                    val sampleRate = NativeCore.nativeGetAudioSampleRate(h).let { if (it > 0) it else 44100 }
                    NativeCore.nativeAudioStart(sampleRate)
                    if (prefs.getBoolean("audio_muted", false)) {
                        NativeCore.nativeAudioPause(true)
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
            startEmulationLoop()
        }
    }

    private fun applyCoreOptionsLocked(h: Long) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        prefs.getString("dosbox_pure_cycles", null)?.takeIf { it.isNotBlank() }?.let {
            NativeCore.nativeSetCoreOption(h, "dosbox_pure_cycles", it)
        }
        prefs.getString("dosbox_pure_cputype", null)?.takeIf { it.isNotBlank() }?.let {
            NativeCore.nativeSetCoreOption(h, "dosbox_pure_cputype", it)
        }
        prefs.getString("bluemsx_msxtype", null)?.takeIf { it.isNotBlank() }?.let {
            NativeCore.nativeSetCoreOption(h, "bluemsx_msxtype", it)
        }
    }

    private fun applyRuntimeConfig() {
        coreLock.withLock {
            if (nativeHandle != 0L) {
                NativeCore.nativeSetCompilerMode(nativeHandle, WindosPrefs.getEffectiveCompilerMode())
                applyCoreOptionsLocked(nativeHandle)
            }
        }
        syncPostProcessConfig()
        requestVideoRender()
    }

    private fun syncPostProcessConfig() {
        val fsrMode = WindosPrefs.fsrModeState.intValue.coerceIn(0, 2)
        val rcas = WindosPrefs.rcasSharpnessState.value.coerceIn(0f, 1f)
        val fsrQ = WindosPrefs.fsrQualityState.intValue.coerceIn(0, 3)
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
        if (dMode != activeDepth3dMode) {
            activeDepth3dMode = dMode
            if (isActivityResumed) registerMotionSensorsIfNeeded()
        }
    }

    private fun sleepUntilNs(targetNs: Long) {
        var remainingNs = targetNs - System.nanoTime()
        if (remainingNs <= 0L) return
        if (isThermalThrottled.get()) {
            LockSupport.parkNanos(remainingNs)
            return
        }
        if (remainingNs > 2_000_000L) {
            LockSupport.parkNanos(remainingNs - 1_500_000L)
        }
        while (isRunning.get() && !isPaused.get()) {
            remainingNs = targetNs - System.nanoTime()
            if (remainingNs <= 0L) break
            if (remainingNs > 400_000L) Thread.yield()
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Thread.onSpinWait()
            else Thread.yield()
        }
    }

    private fun startEmulationLoop() {
        isRunning.set(true)
        emuThread = Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY)
            var nextTickNs = System.nanoTime()
            var fpsFrames = 0
            var fpsWindowStart = System.currentTimeMillis()
            val wh = IntArray(2)

            while (isRunning.get()) {
                if (isPaused.get() || nativeHandle == 0L) {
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

                coreLock.withLock {
                    if (nativeHandle != 0L) {
                        NativeCore.nativeRunFrame(nativeHandle)
                        NativeCore.nativeGetVideoInfo(nativeHandle, wh)
                        if (wh[0] > 0 && wh[1] > 0 && (wh[0] != videoWidthState.intValue || wh[1] != videoHeightState.intValue)) {
                            videoWidthState.intValue = wh[0]
                            videoHeightState.intValue = wh[1]
                        }
                    }
                }

                pendingVkRender.set(false)
                requestVideoRender()

                fpsFrames++
                val nowMs = System.currentTimeMillis()
                if (nowMs - fpsWindowStart >= 1000L) {
                    fpsCounterState.intValue = ((fpsFrames * 1000L) / (nowMs - fpsWindowStart).coerceAtLeast(1L)).toInt()
                    fpsFrames = 0
                    fpsWindowStart = nowMs
                }

                nextTickNs += FRAME_DURATION_NS
                val rem = nextTickNs - System.nanoTime()
                if (rem < -FRAME_DURATION_NS * 4) {
                    nextTickNs = System.nanoTime()
                } else if (rem > 0L) {
                    sleepUntilNs(nextTickNs)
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
                val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "STORM_WINDOS").apply { mkdirs() }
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
        setPaused(!showPauseMenuState.value)
    }

    private fun setPaused(paused: Boolean) {
        isPaused.set(paused)
        showPauseMenuState.value = paused
        val muted = PreferenceManager.getDefaultSharedPreferences(applicationContext).getBoolean("audio_muted", false)
        NativeCore.nativeAudioPause(paused || muted)
    }

    private fun pushCombinedKeys() {
        val combined = touchKeyMask.get() or physicalKeyMask.get()
        if (nativeHandle != 0L) {
            NativeCore.nativeSetGamepadState(nativeHandle, 0, combined, 0, 0, 0, 0)
        }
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
        hasDepthBaseline = false
        smoothDepthTiltX = 0f
        smoothDepthTiltY = 0f
        if (WindosPrefs.depth3dModeState.intValue == 1) {
            val rotSensor = mgr.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
                ?: mgr.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (rotSensor != null) {
                depthUsesRotationVector = true
                mgr.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_GAME)
            } else {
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
        refreshDisplayHz()

        val backendPref = WindosPrefs.rendererBackendState.intValue
        val driverPath = WindosPrefs.getActiveVulkanDriverPath()
        val backendChanged = backendPref != activeGraphicsBackend
        val driverChanged = driverPath != activeCustomDriverPath
        if (backendChanged || driverChanged) {
            activeGraphicsBackend = backendPref
            activeCustomDriverPath = driverPath
            val wantVulkan = when (backendPref) {
                1 -> true
                2 -> false
                else -> runCatching { NativeCore.nativeIsVulkanSupported() }.getOrDefault(false)
            }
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
        applyRuntimeConfig()
        runCatching { NativeCore.nativeSetRetroArchShader(WindosPrefs.getOverlayProfile(activeSystem).retroArchShaderPath) }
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
        updatePlayTimeStats()
        sensorManager?.unregisterListener(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            unregisterThermalListenerApi29()
        }
        if (!useVulkanState.value) glView?.onPause()
    }

    override fun onDestroy() {
        isRunning.set(false)
        isPaused.set(false)
        pendingVkRender.set(false)
        val thread = emuThread
        emuThread = null
        thread?.interrupt()
        runCatching { thread?.join(2000L) }
        updatePlayTimeStats()
        coreLock.withLock {
            if (nativeHandle != 0L) {
                NativeCore.nativeAudioStop()
                NativeCore.nativeUnloadGame(nativeHandle)
                NativeCore.nativeDestroy(nativeHandle)
                nativeHandle = 0L
            }
        }
        vulkanReady.set(false)
        vkLock.withLock { NativeCore.nativeVkDestroy() }
        glView?.queueEvent { NativeCore.nativeGlesDestroy() }
        activityScope.cancel()
        super.onDestroy()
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

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || nativeHandle == 0L || WindosPrefs.depth3dModeState.intValue != 1) return
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(depthRotMatrix, event.values)
                val dispRot = @Suppress("DEPRECATION") windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                val (axisX, axisY) = when (dispRot) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
                SensorManager.remapCoordinateSystem(depthRotMatrix, axisX, axisY, depthRemappedMatrix)
                SensorManager.getOrientation(depthRemappedMatrix, depthOrientAngles)
                updateDepthParallaxTilt(depthOrientAngles[2], depthOrientAngles[1])
            }
            Sensor.TYPE_ACCELEROMETER -> if (!depthUsesRotationVector) {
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
        // Check physical hardware keyboard first when source is keyboard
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
        val matched = WindosPhysicalAction.entries.firstOrNull {
            val mapped = WindosInputPrefs.getKeyCode(this, it)
            mapped != 0 && mapped == keyCode
        }
        if (matched != null) {
            if (matched.coreKeyMask != 0) {
                physicalKeyMask.updateAndGet { it or matched.coreKeyMask }
                pushCombinedKeys()
            } else if (event?.repeatCount == 0) {
                handleHotkey(matched, pressed = true)
            }
            return true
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
        val isHardwareKeyboard = event != null && (event.source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        if (isHardwareKeyboard) {
            val retroKey = mapAndroidKeyToRetroKey(keyCode)
            if (retroKey != 0 && nativeHandle != 0L) {
                NativeCore.nativeSendKeyEvent(nativeHandle, retroKey, false, event?.unicodeChar ?: 0, 0)
                return true
            }
        }
        val matched = WindosPhysicalAction.entries.firstOrNull {
            val mapped = WindosInputPrefs.getKeyCode(this, it)
            mapped != 0 && mapped == keyCode
        }
        if (matched != null) {
            if (matched.coreKeyMask != 0) {
                physicalKeyMask.updateAndGet { it and matched.coreKeyMask.inv() }
                pushCombinedKeys()
            } else {
                handleHotkey(matched, pressed = false)
            }
            return true
        }
        val fallbackRetro = mapAndroidKeyToRetroKey(keyCode)
        if (fallbackRetro != 0 && nativeHandle != 0L) {
            NativeCore.nativeSendKeyEvent(nativeHandle, fallbackRetro, false, event?.unicodeChar ?: 0, 0)
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onGenericMotionEvent(event: MotionEvent?): Boolean {
        if (event != null &&
            ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
        ) {
            val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val stickX = event.getAxisValue(MotionEvent.AXIS_X)
            val stickY = event.getAxisValue(MotionEvent.AXIS_Y)
            val ax = if (kotlin.math.abs(hatX) > 0.3f) hatX else stickX
            val ay = if (kotlin.math.abs(hatY) > 0.3f) hatY else stickY

            var maskBits = 0
            if (ax < -0.45f) maskBits = maskBits or NativeCore.KEY_LEFT
            if (ax > 0.45f) maskBits = maskBits or NativeCore.KEY_RIGHT
            if (ay < -0.45f) maskBits = maskBits or NativeCore.KEY_UP
            if (ay > 0.45f) maskBits = maskBits or NativeCore.KEY_DOWN

            val lTrig = maxOf(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
            val rTrig = maxOf(event.getAxisValue(MotionEvent.AXIS_RTRIGGER), event.getAxisValue(MotionEvent.AXIS_GAS))
            if (lTrig > 0.35f) maskBits = maskBits or NativeCore.KEY_L
            if (rTrig > 0.35f) maskBits = maskBits or NativeCore.KEY_R

            val axisControlled = NativeCore.KEY_LEFT or NativeCore.KEY_RIGHT or
                NativeCore.KEY_UP or NativeCore.KEY_DOWN or
                NativeCore.KEY_L or NativeCore.KEY_R
            physicalKeyMask.updateAndGet { (it and axisControlled.inv()) or maskBits }
            val lx = (stickX * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
            val ly = (stickY * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
            val rx = (event.getAxisValue(MotionEvent.AXIS_Z) * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
            val ry = (event.getAxisValue(MotionEvent.AXIS_RZ) * 32767f).roundToInt().coerceIn(-32767, 32767).toShort()
            if (nativeHandle != 0L) {
                NativeCore.nativeSetGamepadState(nativeHandle, 0, touchKeyMask.get() or physicalKeyMask.get(), lx, ly, rx, ry)
            }
            return true
        }
        return super.onGenericMotionEvent(event)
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
