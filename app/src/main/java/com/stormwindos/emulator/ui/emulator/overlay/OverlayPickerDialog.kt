package com.stormwindos.emulator.ui.emulator.overlay

import com.stormwindos.emulator.ui.theme.WatermelonColors
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RetroArchShaderPreset
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.ui.common.StormDropdownOption
import com.stormwindos.emulator.ui.common.StormIconDropdown
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPlatformDropdown
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.emulator.shader.RetroArchShaderEditorDialog
import com.stormwindos.emulator.ui.emulator.shader.StormShaderBeforeAfterPreview
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryDialog
import com.stormwindos.emulator.ui.settings.InterlockInlineHint
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.Theme
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.util.Locale
import kotlin.math.roundToInt

private val BUILTIN_FILTER_OPTIONS = listOf(
    NativeCore.FILTER_CRT_SCANLINES to R.string.filter_crt_scanlines,
    NativeCore.FILTER_SHARP_BILINEAR to R.string.filter_sharp_bilinear,
    NativeCore.FILTER_LCD_GRID to R.string.filter_lcd_grid,
    NativeCore.FILTER_RGB_SUBPIXEL to R.string.filter_rgb_subpixel,
    NativeCore.FILTER_XBRZ_LITE to R.string.filter_xbrz_lite,
    NativeCore.FILTER_NEAREST to R.string.filter_nearest,
    NativeCore.FILTER_BILINEAR to R.string.filter_bilinear,
)

private enum class OverlaySystemCategory(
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
    );

    companion object {
        fun forSystem(system: ConsoleSystem): OverlaySystemCategory =
            entries.firstOrNull { system in it.systems } ?: IBM_PC_DOS
    }
}

@Composable
private fun OverlayLayoutPreset.localizedLabel(): String = when (this) {
    OverlayLayoutPreset.PC_GAMEPAD -> stringResource(R.string.ctrl_section_dos)
    OverlayLayoutPreset.MSX_COMPUTER -> stringResource(R.string.ctrl_section_msx)
    OverlayLayoutPreset.WINDOWS_MOUSE -> stringResource(R.string.windos_overlay_preset_windows_mouse)
    OverlayLayoutPreset.TANDY_VIS_REMOTE -> stringResource(R.string.overlay_preset_tandy_vis)
    OverlayLayoutPreset.FORTE_VFX1_PUCK -> stringResource(R.string.overlay_preset_vfx1)
    OverlayLayoutPreset.ZEMMIX_CONSOLE -> stringResource(R.string.overlay_preset_zemmix)
    OverlayLayoutPreset.SVI_JOYSTICK -> stringResource(R.string.overlay_preset_svi)
    OverlayLayoutPreset.SOVIET_CYRILLIC -> stringResource(R.string.overlay_preset_soviet_pc)
    OverlayLayoutPreset.WORKSTATION_NT -> stringResource(R.string.overlay_preset_workstation)
    OverlayLayoutPreset.COMPACT_MINIMAL -> stringResource(R.string.preset_compact_minimal)
    OverlayLayoutPreset.CUSTOM -> stringResource(R.string.preset_custom)
}

private fun activeAppLang(): String {
    val appLoc = AppCompatDelegate.getApplicationLocales()
    val locale = if (!appLoc.isEmpty) appLoc[0] else Locale.getDefault()
    return (locale?.language ?: "en").lowercase(Locale.ROOT)
}

private fun localizedOverlayControlText(key: String): String {
    return when (activeAppLang()) {
        "ru" -> when (key) {
            "mouse_sens" -> "Чувствительность мыши"
            "show_controls" -> "Показывать виртуальное управление"
            "direct_mouse" -> "Режим прямой сенсорной мыши"
            "left_ctrl_mode" -> "Левый элемент управления"
            "left_ctrl_dpad" -> "Крестовина"
            "left_ctrl_stick" -> "Виртуальный стик"
            "left_ctrl_float" -> "Плавающий стик"
            "left_handed" -> "Режим для левши (зеркало)"
            "hotkey_bar_buttons" -> "Кнопки на верхней панели"
            "hk_menu" -> "Пауза / Меню"
            "hk_rewind" -> "Перемотка назад"
            "hk_ff" -> "Ускорение"
            "hk_qsave" -> "Быстрое сохранение"
            "hk_qload" -> "Быстрая загрузка"
            "hk_shot" -> "Скриншот"
            else -> key
        }
        "es" -> when (key) {
            "mouse_sens" -> "Sensibilidad del raton"
            "show_controls" -> "Mostrar controles virtuales"
            "direct_mouse" -> "Modo raton tactil directe"
            "left_ctrl_mode" -> "Control izquierdo"
            "left_ctrl_dpad" -> "Cruceta"
            "left_ctrl_stick" -> "Stick virtual"
            "left_ctrl_float" -> "Stick flotante"
            "left_handed" -> "Diseno para zurdos (espejo)"
            "hotkey_bar_buttons" -> "Botones de barra superior"
            "hk_menu" -> "Pausa / Menu"
            "hk_rewind" -> "Rebobinar"
            "hk_ff" -> "Avance rapido"
            "hk_qsave" -> "Guardado rapido"
            "hk_qload" -> "Carga rapida"
            "hk_shot" -> "Captura"
            else -> key
        }
        "fr" -> when (key) {
            "mouse_sens" -> "Sensibilite de la souris"
            "show_controls" -> "Afficher les controles virtuels"
            "direct_mouse" -> "Mode souris tactile directe"
            "left_ctrl_mode" -> "Controle gauche"
            "left_ctrl_dpad" -> "Croix"
            "left_ctrl_stick" -> "Stick virtuel"
            "left_ctrl_float" -> "Stick flottant"
            "left_handed" -> "Mode gaucher (miroir)"
            "hotkey_bar_buttons" -> "Raccourcis barre superieure"
            "hk_menu" -> "Pause / Menu"
            "hk_rewind" -> "Rembobiner"
            "hk_ff" -> "Avance rapide"
            "hk_qsave" -> "Sauvegarde rapide"
            "hk_qload" -> "Chargement rapide"
            "hk_shot" -> "Capture"
            else -> key
        }
        "de" -> when (key) {
            "mouse_sens" -> "Mausempfindlichkeit"
            "show_controls" -> "Virtuelle Steuerung anzeigen"
            "direct_mouse" -> "Direkter Touch-Maus-Modus"
            "left_ctrl_mode" -> "Linke Steuerung"
            "left_ctrl_dpad" -> "Steuerkreuz"
            "left_ctrl_stick" -> "Virtueller Stick"
            "left_ctrl_float" -> "Schwebender Stick"
            "left_handed" -> "Linkshaender-Layout (Spiegel)"
            "hotkey_bar_buttons" -> "Tasten der oberen Leiste"
            "hk_menu" -> "Pause / Menue"
            "hk_rewind" -> "Zurueckspulen"
            "hk_ff" -> "Vorspulen"
            "hk_qsave" -> "Schnellspeichern"
            "hk_qload" -> "Schnellladen"
            "hk_shot" -> "Bildschirmfoto"
            else -> key
        }
        "it" -> when (key) {
            "mouse_sens" -> "Sensibilita del mouse"
            "show_controls" -> "Mostra controlli virtuali"
            "direct_mouse" -> "Modalita mouse touch diretto"
            "left_ctrl_mode" -> "Controllo sinistro"
            "left_ctrl_dpad" -> "Croce direzionale"
            "left_ctrl_stick" -> "Stick virtuale"
            "left_ctrl_float" -> "Stick fluttuante"
            "left_handed" -> "Layout per mancini (specchio)"
            "hotkey_bar_buttons" -> "Tasti barra superiore"
            "hk_menu" -> "Pausa / Menu"
            "hk_rewind" -> "Riavvolgi"
            "hk_ff" -> "Avanti veloce"
            "hk_qsave" -> "Salvataggio rapido"
            "hk_qload" -> "Caricamento rapido"
            "hk_shot" -> "Schermata"
            else -> key
        }
        "pt" -> when (key) {
            "mouse_sens" -> "Sensibilidade do mouse"
            "show_controls" -> "Mostrar controles virtuais"
            "direct_mouse" -> "Modo mouse toque direto"
            "left_ctrl_mode" -> "Controle esquerdo"
            "left_ctrl_dpad" -> "Direcional"
            "left_ctrl_stick" -> "Stick virtual"
            "left_ctrl_float" -> "Stick flutuante"
            "left_handed" -> "Modo canhoto (espelho)"
            "hotkey_bar_buttons" -> "Atalhos da barra superior"
            "hk_menu" -> "Pausa / Menu"
            "hk_rewind" -> "Retroceder"
            "hk_ff" -> "Avanco rapido"
            "hk_qsave" -> "Salvamento rapido"
            "hk_qload" -> "Carregamento rapido"
            "hk_shot" -> "Captura de tela"
            else -> key
        }
        "ja" -> when (key) {
            "mouse_sens" -> "マウス感度"
            "show_controls" -> "仮想コントローラーを表示"
            "direct_mouse" -> "ダイレクトタッチマウス"
            "left_ctrl_mode" -> "左操作モード"
            "left_ctrl_dpad" -> "十字キー"
            "left_ctrl_stick" -> "仮想スティック"
            "left_ctrl_float" -> "フローティングスティック"
            "left_handed" -> "左利きレイアウト"
            "hotkey_bar_buttons" -> "上部バーボタン"
            "hk_menu" -> "一時停止 / メニュー"
            "hk_rewind" -> "巻き戻し"
            "hk_ff" -> "早送り"
            "hk_qsave" -> "クイックセーブ"
            "hk_qload" -> "クイックロード"
            "hk_shot" -> "スクリーンショット"
            else -> key
        }
        "ko" -> when (key) {
            "mouse_sens" -> "마우스 감도"
            "show_controls" -> "가상 컨트롤 표시"
            "direct_mouse" -> "직접 터치 마우스 모드"
            "left_ctrl_mode" -> "왼쪽 컨트롤 모드"
            "left_ctrl_dpad" -> "십자 패드"
            "left_ctrl_stick" -> "가상 스틱"
            "left_ctrl_float" -> "플로팅 스틱"
            "left_handed" -> "왼손잡이 레이아웃"
            "hotkey_bar_buttons" -> "상단 바 핫키"
            "hk_menu" -> "일시정지 / 메뉴"
            "hk_rewind" -> "되감기"
            "hk_ff" -> "빨리 감기"
            "hk_qsave" -> "빠른 저장"
            "hk_qload" -> "빠른 불러오기"
            "hk_shot" -> "스크린샷"
            else -> key
        }
        "zh" -> when (key) {
            "mouse_sens" -> "鼠标灵敏度"
            "show_controls" -> "显示虚拟按键"
            "direct_mouse" -> "直接触控鼠标模式"
            "left_ctrl_mode" -> "左侧控制模式"
            "left_ctrl_dpad" -> "十字方向键"
            "left_ctrl_stick" -> "虚拟摇杆"
            "left_ctrl_float" -> "浮动摇杆"
            "left_handed" -> "左手模式 (镜像)"
            "hotkey_bar_buttons" -> "顶部快捷键"
            "hk_menu" -> "暂停 / 菜单"
            "hk_rewind" -> "倒带"
            "hk_ff" -> "快进"
            "hk_qsave" -> "即时存档"
            "hk_qload" -> "即时读档"
            "hk_shot" -> "截图"
            else -> key
        }
        "hi" -> when (key) {
            "mouse_sens" -> "माउस संवेदनशीलता"
            "show_controls" -> "वर्चुअल नियंत्रण दिखाएं"
            "direct_mouse" -> "डायरेक्ट टच माउस मोड"
            "left_ctrl_mode" -> "बायां नियंत्रण मोड"
            "left_ctrl_dpad" -> "डी-पैड"
            "left_ctrl_stick" -> "वर्चुअल स्टिक"
            "left_ctrl_float" -> "फ्लोटिंग स्टिक"
            "left_handed" -> "बाएं हाथ का लेआउट"
            "hotkey_bar_buttons" -> "शीर्ष बार बटन"
            "hk_menu" -> "पॉज / मेनू"
            "hk_rewind" -> "रिवाइंड"
            "hk_ff" -> "फास्ट फॉरवर्ड"
            "hk_qsave" -> "त्वरित सहेजें"
            "hk_qload" -> "त्वरित लोड"
            "hk_shot" -> "स्क्रीनशॉट"
            else -> key
        }
        "id", "in" -> when (key) {
            "mouse_sens" -> "Sensitivitas Mouse"
            "show_controls" -> "Tampilkan Kontrol Virtual"
            "direct_mouse" -> "Mode Mouse Sentuh Langsung"
            "left_ctrl_mode" -> "Mode Kontrol Kiri"
            "left_ctrl_dpad" -> "D-Pad"
            "left_ctrl_stick" -> "Stik Virtual"
            "left_ctrl_float" -> "Stik Mengambang"
            "left_handed" -> "Tata Letak Kidal"
            "hotkey_bar_buttons" -> "Tombol Bilah Atas"
            "hk_menu" -> "Jeda / Menu"
            "hk_rewind" -> "Putar Balik"
            "hk_ff" -> "Maju Cepat"
            "hk_qsave" -> "Simpan Cepat"
            "hk_qload" -> "Muat Cepat"
            "hk_shot" -> "Tangkapan Layar"
            else -> key
        }
        else -> when (key) {
            "mouse_sens" -> "Mouse Sensitivity"
            "show_controls" -> "Show Virtual Controls"
            "direct_mouse" -> "Direct Touch Mouse Mode"
            "left_ctrl_mode" -> "Left Control Mode"
            "left_ctrl_dpad" -> "D-Pad"
            "left_ctrl_stick" -> "Virtual Stick"
            "left_ctrl_float" -> "Floating Stick"
            "left_handed" -> "Left-Handed Layout (Mirror)"
            "hotkey_bar_buttons" -> "Top Bar Hotkeys"
            "hk_menu" -> "Pause / Menu"
            "hk_rewind" -> "Rewind"
            "hk_ff" -> "Fast Forward"
            "hk_qsave" -> "Quick Save"
            "hk_qload" -> "Quick Load"
            "hk_shot" -> "Screenshot"
            else -> key
        }
    }
}

@Composable
fun OverlayPickerDialog(
    initialSystem: ConsoleSystem,
    onShaderChanged: ((ConsoleSystem, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeCategory by remember { mutableStateOf(OverlaySystemCategory.forSystem(initialSystem)) }
    var activeTab by remember { mutableStateOf(initialSystem) }
    var shaderListTick by remember { mutableIntStateOf(0) }
    var profile by remember(activeTab) { mutableStateOf(WindosPrefs.getOverlayProfile(activeTab)) }

    var raPresets by remember { mutableStateOf<List<RetroArchShaderPreset>>(emptyList()) }
    var librashaderReady by remember { mutableStateOf(false) }
    var showPassEditor by remember { mutableStateOf(false) }
    var showShaderGallery by remember { mutableStateOf(false) }
    var shaderSearchQuery by remember { mutableStateOf("") }
    var shaderCategory by remember { mutableStateOf("all") }
    var favoriteShaderIds by remember { mutableStateOf(ShaderRepository.favoriteShaderIds(context)) }
    var stagedShaderPath by remember(activeTab, profile.retroArchShaderPath) { mutableStateOf(profile.retroArchShaderPath) }
    var stagedBuiltinFilter by remember(activeTab, profile.shaderOverlay) { mutableIntStateOf(profile.shaderOverlay) }

    fun updateProfile(transform: (SystemOverlayProfile) -> SystemOverlayProfile) {
        val next = transform(profile)
        profile = next
        WindosPrefs.saveOverlayProfile(activeTab, next)
    }

    LaunchedEffect(Unit) {
        librashaderReady = withContext(Dispatchers.IO) {
            runCatching { NativeCore.nativeIsLibrashaderAvailable() }.getOrDefault(false)
        }
    }

    LaunchedEffect(shaderListTick) {
        raPresets = withContext(Dispatchers.IO) {
            ShaderRepository.listPresets(context)
        }
    }

    val shaderImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(context, uri)?.name }.getOrNull()
                val imported = ShaderRepository.importCustomShader(context, uri, docName)
                if (imported != null) {
                    updateProfile { it.copy(retroArchShaderPath = imported.path) }
                    onShaderChanged?.invoke(activeTab, imported.path)
                    shaderListTick++
                    Toast.makeText(context, context.getString(R.string.overlay_shader_added_fmt, imported.name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.overlay_shader_import_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 720.dp,
        fillMaxHeightFraction = 1f,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Gamepad, contentDescription = null, tint = colors.green, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.overlay_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.overlay_subtitle), color = colors.text2, fontSize = 11.sp)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Unified Platform Dropdown with Bespoke Left Icon
                    StormPlatformDropdown(
                        selectedSystem = activeTab,
                        onSelect = { activeTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Open Interactive Screen Size + Position + Buttons Editor
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable {
                                val intent = Intent(context, LayoutEditorActivity::class.java).apply {
                                    putExtra("system", activeTab.name)
                                }
                                context.startActivity(intent)
                            }
                            .padding(vertical = 11.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.OpenWith, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.overlay_editor_btn_fmt, activeTab.fullName),
                                color = Color(0xFF05060A),
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 1-Tap Screen Display Mode Presets
                    Text(stringResource(R.string.screen_preset_title), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val curScr = profile.portraitScreen
                    val screenPresets = listOf(
                        0 to R.string.screen_preset_skin,
                        1 to R.string.screen_preset_max_fit,
                        2 to R.string.screen_preset_fullscreen,
                        3 to R.string.screen_preset_integer,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        screenPresets.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { (presetId, labelRes) ->
                                    val selected = !curScr.useCustom && curScr.screenPreset == presetId
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) colors.green else colors.surface2)
                                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                            .clickable {
                                                updateProfile { p ->
                                                    p.copy(
                                                        portraitScreen = p.portraitScreen.copy(
                                                            useCustom = false,
                                                            screenPreset = presetId,
                                                            aspectMode = if (presetId == 2) 2 else if (presetId == 3) 1 else 0,
                                                            widthFraction = if (presetId == 1 || presetId == 2) 1.0f else 0.92f,
                                                            heightFraction = if (presetId == 1 || presetId == 2) 1.0f else 0.45f,
                                                            centerX = 0.50f,
                                                            centerY = if (presetId == 1 || presetId == 2) 0.50f else 0.31f,
                                                        ),
                                                        landscapeScreen = p.landscapeScreen.copy(
                                                            useCustom = false,
                                                            screenPreset = presetId,
                                                            aspectMode = if (presetId == 2) 2 else if (presetId == 3) 1 else 0,
                                                            widthFraction = if (presetId == 1 || presetId == 2) 1.0f else 0.72f,
                                                            heightFraction = if (presetId == 1 || presetId == 2) 1.0f else 0.88f,
                                                            centerX = 0.50f,
                                                            centerY = 0.50f,
                                                        ),
                                                    )
                                                }
                                            }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            stringResource(labelRes),
                                            color = if (selected) Color(0xFF05060A) else colors.text,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.screen_hide_skin_fs), color = colors.text, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = curScr.hideSkinInFullscreen,
                            onCheckedChange = { c ->
                                updateProfile { p ->
                                    p.copy(
                                        portraitScreen = p.portraitScreen.copy(hideSkinInFullscreen = c),
                                        landscapeScreen = p.landscapeScreen.copy(hideSkinInFullscreen = c),
                                    )
                                }
                            },
                        )
                    }

                    // RetroArch .slangp Shader Selector (librashader)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.overlay_ra_shader_fmt, activeTab.label),
                                color = colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (librashaderReady) stringResource(R.string.overlay_librashader_active) else stringResource(R.string.overlay_builtin_fallback),
                                color = if (librashaderReady) Color(0xFF22C55E) else colors.text2,
                                fontSize = 10.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.greenDim)
                                .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { showShaderGallery = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.green)
                                .clickable { showPassEditor = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Text(stringResource(R.string.shader_pass_editor_short), color = Color(0xFF05060A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.greenDim)
                                .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .clickable { shaderImportLauncher.launch(arrayOf("*/*")) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.vid_import_shader), color = colors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    val stagedPreset = raPresets.firstOrNull { it.path == stagedShaderPath }
                    val stagedPreviewName = stagedPreset?.localizedName()
                        ?: stringResource(BUILTIN_FILTER_OPTIONS.firstOrNull { it.first == stagedBuiltinFilter }?.second ?: R.string.filter_nearest)
                    StormShaderBeforeAfterPreview(
                        selectedKey = "overlay_${activeTab.name}_${stagedBuiltinFilter}_${stagedShaderPath}",
                        selectedName = stagedPreviewName,
                        builtInFilterMode = if (stagedShaderPath.isBlank()) stagedBuiltinFilter else null,
                        presetPath = stagedShaderPath.ifBlank { null },
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.bg)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (shaderSearchQuery.isEmpty()) {
                                Text(stringResource(R.string.shader_gallery_search_hint), color = colors.text3, fontSize = 12.sp)
                            }
                            BasicTextField(
                                value = shaderSearchQuery,
                                onValueChange = { shaderSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = colors.text, fontFamily = SpaceGrotesk, fontSize = 12.sp),
                                cursorBrush = SolidColor(colors.green),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    val overlayCats = listOf(
                        StormDropdownOption("all", stringResource(R.string.shader_gallery_cat_all)),
                        StormDropdownOption("favorites", stringResource(R.string.shader_gallery_cat_favorites)),
                        StormDropdownOption("handheld", stringResource(R.string.shader_gallery_cat_handheld)),
                        StormDropdownOption("crt", stringResource(R.string.shader_gallery_cat_crt)),
                        StormDropdownOption("pixel", stringResource(R.string.shader_gallery_cat_pixel)),
                        StormDropdownOption("upscale_aa", stringResource(R.string.shader_gallery_cat_upscale)),
                        StormDropdownOption("analog_fx", stringResource(R.string.shader_gallery_cat_analog)),
                        StormDropdownOption("custom", stringResource(R.string.shader_gallery_cat_custom)),
                    )
                    StormIconDropdown(
                        selectedValue = shaderCategory,
                        options = overlayCats,
                        onSelect = { shaderCategory = it },
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val filteredRaPresets = remember(raPresets, shaderCategory, shaderSearchQuery, favoriteShaderIds) {
                        val q = shaderSearchQuery.trim().lowercase(Locale.ROOT)
                        raPresets.filter { preset ->
                            val catOk = when (shaderCategory) {
                                "all" -> true
                                "favorites" -> favoriteShaderIds.contains(preset.id)
                                else -> preset.category.equals(shaderCategory, ignoreCase = true)
                            }
                            val qOk = q.isEmpty() || preset.name.lowercase(Locale.ROOT).contains(q) || preset.path.lowercase(Locale.ROOT).contains(q)
                            catOk && qOk
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredRaPresets.forEach { preset ->
                            val selected = stagedShaderPath == preset.path
                            val isFav = favoriteShaderIds.contains(preset.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable { stagedShaderPath = preset.path }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.localizedName(), color = if (selected) colors.green else colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(preset.localizedDescription(), color = colors.text2, fontSize = 10.sp)
                                }
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = null,
                                    tint = if (isFav) WatermelonColors.gold else colors.text3,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            favoriteShaderIds = ShaderRepository.toggleFavoriteShader(context, preset.id)
                                        },
                                )
                                if (selected) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    if (stagedShaderPath != profile.retroArchShaderPath || stagedBuiltinFilter != profile.shaderOverlay) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        stagedShaderPath = profile.retroArchShaderPath
                                        stagedBuiltinFilter = profile.shaderOverlay
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.cancel), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.green)
                                    .clickable {
                                        updateProfile { it.copy(retroArchShaderPath = stagedShaderPath, shaderOverlay = stagedBuiltinFilter) }
                                        runCatching { NativeCore.nativeSetRetroArchShader(stagedShaderPath) }
                                        onShaderChanged?.invoke(activeTab, stagedShaderPath)
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stringResource(R.string.shader_gallery_apply), color = Color(0xFF05060A), fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Layout Presets (all 11 localized presets)
                    Text(stringResource(R.string.overlay_layout_presets), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OverlayLayoutPreset.entries.forEach { preset ->
                            val selected = profile.layoutPreset.equals(preset.key, ignoreCase = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val autoDirectMouse = preset == OverlayLayoutPreset.WINDOWS_MOUSE ||
                                            preset == OverlayLayoutPreset.WORKSTATION_NT
                                        updateProfile {
                                            it.copy(
                                                layoutPreset = preset.key,
                                                directTouchMouse = if (autoDirectMouse) true else it.directTouchMouse,
                                            )
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Text(preset.localizedLabel(), color = if (selected) colors.green else colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Button Styles (all 18 styles)
                    Text(stringResource(R.string.overlay_button_style_fmt, activeTab.label), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ButtonThemeManager.STYLES.forEach { st ->
                            val selected = profile.buttonStyle.equals(st.key, ignoreCase = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        updateProfile { it.copy(buttonStyle = st.key) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(st.btnATop, st.btnABottom)))
                                            .border(1.dp, st.glow, CircleShape),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(st.btnBTop, st.btnBBottom)))
                                            .border(1.dp, st.glow, CircleShape),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(st.localizedLabel(), color = if (selected) colors.green else colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Built-in GLES3 Shader Filter
                    val slangpActive = profile.retroArchShaderPath.isNotBlank()
                    Text(stringResource(R.string.overlay_builtin_filter_fmt, activeTab.label), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (slangpActive) {
                        InterlockInlineHint(
                            message = stringResource(R.string.video_interlock_locked_by_slangp),
                            actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                            isWarning = true,
                            onAction = {
                                updateProfile { it.copy(retroArchShaderPath = "") }
                                runCatching { NativeCore.nativeSetRetroArchShader("") }
                                onShaderChanged?.invoke(activeTab, "")
                            },
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BUILTIN_FILTER_OPTIONS.forEach { (mode, titleRes) ->
                            val selected = stagedBuiltinFilter == mode && stagedShaderPath.isBlank()
                            val descRes = when (mode) {
                                NativeCore.FILTER_NEAREST -> R.string.vid_filter_desc_nearest
                                NativeCore.FILTER_BILINEAR -> R.string.vid_filter_desc_bilinear
                                NativeCore.FILTER_LCD_GRID -> R.string.vid_filter_desc_lcd_grid
                                NativeCore.FILTER_RGB_SUBPIXEL -> R.string.vid_filter_desc_rgb_subpixel
                                NativeCore.FILTER_XBRZ_LITE -> R.string.vid_filter_desc_xbrz_lite
                                NativeCore.FILTER_CRT_SCANLINES -> R.string.vid_filter_desc_crt_scanlines
                                else -> R.string.vid_filter_desc_sharp_bilinear
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (!slangpActive) 1f else 0.48f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !slangpActive) {
                                        stagedBuiltinFilter = mode
                                        stagedShaderPath = ""
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(titleRes), color = if (selected) colors.green else colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(descRes), color = colors.text2, fontSize = 10.sp)
                                }
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    // Opacity, Scale, Mouse Sensitivity & Toggles
                    val opacityPct = (profile.overlayAlpha * 100f).roundToInt().coerceIn(20, 100)
                    // Flexible Controls Customization: Accent Color, Stick Style, Hotkey Style & Button Icons
                    OverlayCustomizationSection(
                        customAccentHex = profile.customAccentColorHex,
                        stickStyle = profile.stickStyle,
                        hotkeyStyle = profile.hotkeyStyle,
                        buttonIconOverrides = profile.buttonIconOverrides,
                        onAccentChanged = { hex -> updateProfile { it.copy(customAccentColorHex = hex) } },
                        onStickStyleChanged = { sk -> updateProfile { it.copy(stickStyle = sk) } },
                        onHotkeyStyleChanged = { hk -> updateProfile { it.copy(hotkeyStyle = hk) } },
                        onButtonIconChanged = { btnId, iconKey ->
                            updateProfile { p ->
                                val next = p.buttonIconOverrides.toMutableMap()
                                if (iconKey.isBlank()) next.remove(btnId) else next[btnId] = iconKey
                                p.copy(buttonIconOverrides = next)
                            }
                        },
                    )


                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.overlay_opacity), color = colors.text, fontSize = 13.sp)
                        Text("${opacityPct}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp)
                    }
                    Slider(
                        value = profile.overlayAlpha.coerceIn(0.2f, 1.0f),
                        onValueChange = { v -> updateProfile { it.copy(overlayAlpha = v.coerceIn(0.2f, 1.0f)) } },
                        valueRange = 0.2f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green, inactiveTrackColor = colors.surface3),
                    )

                    val scalePct = (profile.overlayScale * 100f).roundToInt().coerceIn(70, 140)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.overlay_scale), color = colors.text, fontSize = 13.sp)
                        Text("${scalePct}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp)
                    }
                    Slider(
                        value = profile.overlayScale.coerceIn(0.7f, 1.4f),
                        onValueChange = { v -> updateProfile { it.copy(overlayScale = v.coerceIn(0.7f, 1.4f)) } },
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green, inactiveTrackColor = colors.surface3),
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(localizedOverlayControlText("mouse_sens"), color = colors.text, fontSize = 13.sp)
                        Text("${String.format(Locale.US, "%.2f", profile.mouseSensitivity)}x", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp)
                    }
                    Slider(
                        value = profile.mouseSensitivity.coerceIn(0.5f, 3.0f),
                        onValueChange = { v -> updateProfile { it.copy(mouseSensitivity = v.coerceIn(0.5f, 3.0f)) } },
                        valueRange = 0.5f..3.0f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green, inactiveTrackColor = colors.surface3),
                    )

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(localizedOverlayControlText("show_controls"), color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = profile.showVirtualControls,
                            onCheckedChange = { c -> updateProfile { it.copy(showVirtualControls = c) } },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.overlay_quick_strip), color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = profile.showQuickKeysBar,
                            onCheckedChange = { c -> updateProfile { it.copy(showQuickKeysBar = c) } },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(localizedOverlayControlText("direct_mouse"), color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = profile.directTouchMouse,
                            onCheckedChange = { c -> updateProfile { it.copy(directTouchMouse = c) } },
                        )
                    }

                    // 3 Left Control Modes (D-Pad <-> Virtual Stick <-> Floating Stick) & Left-Handed Mirror
                    Text(localizedOverlayControlText("left_ctrl_mode"), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val ctrlModes = listOf(
                        0 to localizedOverlayControlText("left_ctrl_dpad"),
                        1 to localizedOverlayControlText("left_ctrl_stick"),
                        2 to localizedOverlayControlText("left_ctrl_float"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        ctrlModes.forEach { (modeId, label) ->
                            val selected = profile.leftControlMode == modeId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        updateProfile {
                                            it.copy(
                                                leftControlMode = modeId,
                                                useAnalogLeftStick = modeId != 0,
                                            )
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color(0xFF05060A) else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(localizedOverlayControlText("left_handed"), color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        WatermelonSwitch(
                            checked = profile.leftHanded,
                            onCheckedChange = { c -> updateProfile { it.copy(leftHanded = c) } },
                        )
                    }

                    Text(localizedOverlayControlText("hotkey_bar_buttons"), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val dockToggles = listOf(
                        Triple("menu", localizedOverlayControlText("hk_menu"), profile.showMenuBtn),
                        Triple("rewind", localizedOverlayControlText("hk_rewind"), profile.showRewindBtn),
                        Triple("ff", localizedOverlayControlText("hk_ff"), profile.showFastForwardBtn),
                        Triple("qsave", localizedOverlayControlText("hk_qsave"), profile.showQuickSaveBtn),
                        Triple("qload", localizedOverlayControlText("hk_qload"), profile.showQuickLoadBtn),
                        Triple("shot", localizedOverlayControlText("hk_shot"), profile.showScreenshotBtn),
                    )
                    dockToggles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (id, label, checked) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable {
                                            val next = !checked
                                            updateProfile { p ->
                                                when (id) {
                                                    "menu" -> p.copy(showMenuBtn = next)
                                                    "rewind" -> p.copy(showRewindBtn = next)
                                                    "ff" -> p.copy(showFastForwardBtn = next)
                                                    "qsave" -> p.copy(showQuickSaveBtn = next)
                                                    "qload" -> p.copy(showQuickLoadBtn = next)
                                                    else -> p.copy(showScreenshotBtn = next)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                ) {
                                    Text(label, color = colors.text, fontSize = 11.5.sp, modifier = Modifier.weight(1f), maxLines = 2)
                                    WatermelonSwitch(
                                        checked = checked,
                                        onCheckedChange = { next ->
                                            updateProfile { p ->
                                                when (id) {
                                                    "menu" -> p.copy(showMenuBtn = next)
                                                    "rewind" -> p.copy(showRewindBtn = next)
                                                    "ff" -> p.copy(showFastForwardBtn = next)
                                                    "qsave" -> p.copy(showQuickSaveBtn = next)
                                                    "qload" -> p.copy(showQuickLoadBtn = next)
                                                    else -> p.copy(showScreenshotBtn = next)
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Per-System UI Theme selector
                    Text(stringResource(R.string.overlay_system_theme_fmt, activeTab.label), color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    val themeChoices = listOf("" to stringResource(R.string.theme_follow_app)) + Theme.entries.map { it.preferenceValue to it.displayName }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        themeChoices.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { (key, label) ->
                                    val selected = profile.uiThemeKey == key
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) colors.green else colors.surface2)
                                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                            .clickable { updateProfile { it.copy(uiThemeKey = key) } }
                                            .padding(vertical = 8.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color(0xFF05060A) else colors.text,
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
    }

    if (showShaderGallery) {
        StormShaderGalleryDialog(
            initialBuiltInFilter = profile.shaderOverlay,
            initialPresetPath = profile.retroArchShaderPath,
            includeBuiltinFilters = true,
            onImportShaderFile = { shaderImportLauncher.launch(arrayOf("*/*")) },
            onApply = { builtInMode, presetPath, _ ->
                if (builtInMode != null) {
                    stagedBuiltinFilter = builtInMode
                    stagedShaderPath = ""
                    updateProfile { it.copy(shaderOverlay = builtInMode, retroArchShaderPath = "") }
                    runCatching { NativeCore.nativeSetRetroArchShader("") }
                    onShaderChanged?.invoke(activeTab, "")
                } else {
                    stagedShaderPath = presetPath
                    updateProfile { it.copy(retroArchShaderPath = presetPath) }
                    runCatching { NativeCore.nativeSetRetroArchShader(presetPath) }
                    onShaderChanged?.invoke(activeTab, presetPath)
                }
            },
            onDismiss = { showShaderGallery = false },
        )
    }

    if (showPassEditor) {
        RetroArchShaderEditorDialog(
            initialSystem = activeTab,
            onApplied = { sys, path ->
                if (sys == activeTab) {
                    profile = WindosPrefs.getOverlayProfile(activeTab)
                }
                shaderListTick++
                onShaderChanged?.invoke(sys, path)
            },
            onDismiss = { showPassEditor = false },
        )
    }
}
