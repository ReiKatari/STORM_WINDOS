package com.stormwindos.emulator.ui.emulator.shader

import com.stormwindos.emulator.ui.theme.WatermelonColors
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.OnlineShaderEntry
import com.stormwindos.emulator.data.RetroArchGlslConverter
import com.stormwindos.emulator.data.RetroArchShaderPreset
import com.stormwindos.emulator.data.ShaderChainConfig
import com.stormwindos.emulator.data.ShaderFilterMode
import com.stormwindos.emulator.data.ShaderPassChoice
import com.stormwindos.emulator.data.ShaderPassConfig
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.ShaderScaleMode
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.common.SettingsDialogScaffold
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.util.Locale

private enum class EditorSubSheet {
    NONE,
    PICK_PASS_SHADER,
    PICK_PRESET,
    ONLINE_CATALOG,
}

@Composable
private fun ShaderFilterMode.localizedName(): String = when (this) {
    ShaderFilterMode.DONT_CARE -> stringResource(R.string.shader_filter_dont_care)
    ShaderFilterMode.NEAREST -> stringResource(R.string.shader_filter_nearest)
    ShaderFilterMode.LINEAR -> stringResource(R.string.shader_filter_linear)
}

@Composable
private fun ShaderScaleMode.localizedName(): String = when (this) {
    ShaderScaleMode.DEFAULT -> stringResource(R.string.shader_scale_default)
    ShaderScaleMode.SCALE_1X -> "1x"
    ShaderScaleMode.SCALE_2X -> "2x"
    ShaderScaleMode.SCALE_3X -> "3x"
    ShaderScaleMode.SCALE_4X -> "4x"
    ShaderScaleMode.SCALE_5X -> "5x"
    ShaderScaleMode.VIEWPORT -> stringResource(R.string.shader_scale_viewport)
}

/**
 * Full RetroArch-style Shaders Configuration UI (Screenshot 2 parity):
 * Apply Changes, Shader Passes (0..8), per-pass Shader #N (including dot.glsl), Filter, Scale,
 * live #pragma parameter sliders, Preset Loader, Online libretro Catalog, and .glsl/.slang/.zip Import.
 */
@Composable
fun RetroArchShaderEditorDialog(
    initialSystem: ConsoleSystem,
    onApplied: (ConsoleSystem, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSystem by remember { mutableStateOf(initialSystem) }
    var chain by remember(activeSystem) { mutableStateOf(ShaderRepository.loadChainForSystem(context, activeSystem)) }
    var availablePasses by remember { mutableStateOf<List<ShaderPassChoice>>(emptyList()) }
    var availablePresets by remember { mutableStateOf<List<RetroArchShaderPreset>>(emptyList()) }
    var onlineCatalog by remember { mutableStateOf<List<OnlineShaderEntry>>(emptyList()) }
    var loadingOnline by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    var subSheet by remember { mutableStateOf(EditorSubSheet.NONE) }
    var editingPassIndex by remember { mutableIntStateOf(0) }
    var filterChoicePassIndex by remember { mutableIntStateOf(-1) }
    var scaleChoicePassIndex by remember { mutableIntStateOf(-1) }
    var subQuery by remember { mutableStateOf("") }
    var subCategory by remember { mutableStateOf("all") }
    var previewPreset by remember { mutableStateOf<RetroArchShaderPreset?>(null) }
    var previewPassChoice by remember { mutableStateOf<ShaderPassChoice?>(null) }
    var previewOnlineEntry by remember { mutableStateOf<OnlineShaderEntry?>(null) }
    var favoriteIds by remember { mutableStateOf(ShaderRepository.favoriteShaderIds(context)) }

    LaunchedEffect(activeSystem) {
        chain = withContext(Dispatchers.IO) { ShaderRepository.loadChainForSystem(context, activeSystem) }
    }

    LaunchedEffect(refreshTick) {
        withContext(Dispatchers.IO) {
            availablePasses = ShaderRepository.listPassShaders(context)
            availablePresets = ShaderRepository.listPresets(context)
        }
    }

    val paramDefs = remember(chain.passes, chain.parameters) {
        RetroArchGlslConverter.collectChainParameters(chain)
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(context, uri)?.name }.getOrNull()
                val imported = ShaderRepository.importCustomShader(context, uri, docName)
                if (imported != null) {
                    refreshTick++
                    chain = withContext(Dispatchers.IO) {
                        RetroArchGlslConverter.parseChainConfig(imported.path)
                    }
                    val appliedPath = withContext(Dispatchers.IO) {
                        ShaderRepository.applyChainForSystem(context, activeSystem, chain)
                    }
                    runCatching { NativeCore.nativeSetRetroArchShader(appliedPath) }
                    onApplied(activeSystem, appliedPath)
                    Toast.makeText(context, context.getString(R.string.overlay_shader_added_fmt, imported.name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.overlay_shader_import_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun applyNow() {
        scope.launch {
            val appliedPath = withContext(Dispatchers.IO) {
                ShaderRepository.applyChainForSystem(context, activeSystem, chain)
            }
            runCatching { NativeCore.nativeSetRetroArchShader(appliedPath) }
            onApplied(activeSystem, appliedPath)
            Toast.makeText(
                context,
                if (appliedPath.isBlank()) context.getString(R.string.shader_off_name)
                else context.getString(R.string.shader_applied_toast_fmt, activeSystem.fullName, chain.passes.size),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun setPassCount(nextCount: Int) {
        val clamped = nextCount.coerceIn(0, 8)
        val defaultPass = availablePasses.firstOrNull { it.fileName.equals("dot.glsl", true) }
            ?: availablePasses.firstOrNull()
        val list = chain.passes.toMutableList()
        while (list.size > clamped) {
            list.removeAt(list.lastIndex)
        }
        while (list.size < clamped) {
            val pick = defaultPass
            if (pick != null) {
                list.add(
                    ShaderPassConfig(
                        shaderPath = pick.absolutePath,
                        displayName = pick.fileName,
                        filter = ShaderFilterMode.NEAREST,
                        scale = ShaderScaleMode.DEFAULT,
                    )
                )
            } else {
                break
            }
        }
        chain = chain.copy(passes = list)
    }

    SettingsDialogScaffold(
        title = stringResource(R.string.shader_editor_title),
        subtitle = activeSystem.fullName,
        icon = Icons.Filled.AutoFixHigh,
        onDismiss = {
            if (subSheet != EditorSubSheet.NONE) {
                subSheet = EditorSubSheet.NONE
                subQuery = ""
                previewPreset = null
                previewPassChoice = null
                previewOnlineEntry = null
            } else {
                onDismiss()
            }
        },
    ) {
        when (subSheet) {
            EditorSubSheet.NONE -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val activePreviewName = chain.passes.firstOrNull()?.displayName ?: stringResource(R.string.shader_off_name)
                    val activePreviewPath = chain.passes.joinToString(" ") { it.shaderPath }
                    StormShaderBeforeAfterPreview(
                        selectedKey = "editor_${activeSystem.name}_${activePreviewName}",
                        selectedName = activePreviewName,
                        builtInFilterMode = if (chain.passes.isEmpty()) NativeCore.FILTER_NEAREST else null,
                        presetPath = activePreviewPath,
                    )

                    // 1. Apply Changes Banner Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.greenDim)
                            .border(1.2.dp, colors.green, RoundedCornerShape(12.dp))
                            .clickable { applyNow() }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.shader_apply_changes), color = colors.green, fontFamily = SpaceGrotesk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.shader_apply_changes_sub), color = colors.text2, fontSize = 10.5.sp)
                        }
                    }

                    // 2. Quick Toolbar: Presets | Online RetroArch Catalog | Import | Clear
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ShaderActionChip(stringResource(R.string.shader_btn_presets), Modifier.weight(1f)) {
                            subQuery = ""
                            subCategory = "all"
                            previewPreset = availablePresets.firstOrNull()
                            subSheet = EditorSubSheet.PICK_PRESET
                        }
                        ShaderActionChip(stringResource(R.string.shader_btn_online), Modifier.weight(1f)) {
                            subQuery = ""
                            subCategory = "all"
                            subSheet = EditorSubSheet.ONLINE_CATALOG
                            if (onlineCatalog.isEmpty()) {
                                loadingOnline = true
                                scope.launch {
                                    onlineCatalog = ShaderRepository.fetchOnlineShaderCatalog()
                                    loadingOnline = false
                                }
                            }
                                }
                                ShaderActionChip(stringResource(R.string.vid_import_shader), Modifier.weight(1f)) {
                                    importLauncher.launch(arrayOf("*/*"))
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(9.dp))
                                        .clickable {
                                            chain = ShaderChainConfig()
                                            applyNow()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.shader_off_name), tint = colors.red, modifier = Modifier.size(16.dp))
                                }
                            }

                            // 3. Shader Passes Stepper (0..8)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.shader_passes_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.shader_passes_sub), color = colors.text2, fontSize = 10.5.sp)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StepperPill("-", enabled = chain.passes.isNotEmpty()) { setPassCount(chain.passes.size - 1) }
                                    Text(
                                        text = "${chain.passes.size}",
                                        color = colors.green,
                                        fontFamily = WatermelonMono,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                    StepperPill("+", enabled = chain.passes.size < 8) { setPassCount(chain.passes.size + 1) }
                                }
                            }

                            // 4. Per-Pass Rows (Shader #i, Shader #i Filter, Shader #i Scale)
                            chain.passes.forEachIndexed { idx, pass ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(12.dp)),
                                ) {
                                    PassSettingRow(
                                        label = stringResource(R.string.shader_pass_num_fmt, idx),
                                        value = pass.displayName,
                                        highlighted = true,
                                    ) {
                                        editingPassIndex = idx
                                        subSheet = EditorSubSheet.PICK_PASS_SHADER
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line.copy(alpha = 0.5f)))
                                    PassSettingRow(
                                        label = stringResource(R.string.shader_pass_filter_fmt, idx),
                                        value = pass.filter.localizedName(),
                                    ) {
                                        filterChoicePassIndex = idx
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line.copy(alpha = 0.5f)))
                                    PassSettingRow(
                                        label = stringResource(R.string.shader_pass_scale_fmt, idx),
                                        value = pass.scale.localizedName(),
                                    ) {
                                        scaleChoicePassIndex = idx
                                    }
                                }
                            }

                            // 5. Shader Parameters (#pragma parameter sliders)
                            if (paramDefs.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Filled.Tune, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.shader_params_title), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(
                                            text = stringResource(R.string.reset_defaults),
                                            color = colors.green,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable {
                                                chain = chain.copy(parameters = emptyMap())
                                            },
                                        )
                                    }
                                    paramDefs.forEach { p ->
                                        val valNow = chain.parameters[p.id] ?: p.defaultValue
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(p.label, color = colors.text, fontSize = 12.sp)
                                            Text(String.format(Locale.US, "%.2f", valNow), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                                        }
                                        Slider(
                                            value = valNow.coerceIn(p.minValue, p.maxValue),
                                            onValueChange = { nv ->
                                                val stepped = if (p.step > 0f) {
                                                    (kotlin.math.round((nv - p.minValue) / p.step) * p.step + p.minValue).coerceIn(p.minValue, p.maxValue)
                                                } else nv
                                                chain = chain.copy(parameters = chain.parameters + (p.id to stepped))
                                            },
                                            valueRange = p.minValue..p.maxValue.coerceAtLeast(p.minValue + 0.01f),
                                            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    EditorSubSheet.PICK_PASS_SHADER -> {
                        val passCategories = remember(availablePasses) {
                            listOf("all") + availablePasses.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                        }
                        val filteredPasses = remember(availablePasses, subCategory, subQuery) {
                            val q = subQuery.trim().lowercase(Locale.ROOT)
                            availablePasses.filter { ch ->
                                val catOk = subCategory == "all" || ch.category.equals(subCategory, ignoreCase = true)
                                val qOk = q.isEmpty() || ch.fileName.lowercase(Locale.ROOT).contains(q) || ch.relativePath.lowercase(Locale.ROOT).contains(q)
                                catOk && qOk
                            }
                        }
                        val activePass = previewPassChoice
                            ?: availablePasses.firstOrNull { it.absolutePath == chain.passes.getOrNull(editingPassIndex)?.shaderPath }
                            ?: filteredPasses.firstOrNull()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.shader_pick_file_fmt, editingPassIndex),
                                color = colors.green,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            StormShaderBeforeAfterPreview(
                                selectedKey = activePass?.absolutePath ?: "pass",
                                selectedName = activePass?.fileName ?: stringResource(R.string.shader_off_name),
                                builtInFilterMode = null,
                                presetPath = activePass?.relativePath,
                            )
                            ShaderSearchInputRow(query = subQuery, onQueryChange = { subQuery = it })
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                passCategories.forEach { cat ->
                                    val sel = subCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) colors.greenDim else colors.surface2)
                                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                            .clickable { subCategory = cat }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = if (cat == "all") stringResource(R.string.shader_gallery_cat_all) else cat,
                                            color = if (sel) colors.green else colors.text,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                filteredPasses.forEach { ch ->
                                    val selected = activePass?.absolutePath == ch.absolutePath
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) colors.greenDim else colors.surface2)
                                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                                            .clickable { previewPassChoice = ch }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.fileName, color = if (selected) colors.green else colors.text, fontFamily = WatermelonMono, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                            Text("${ch.category} (${ch.format}) - ${ch.relativePath}", color = colors.text2, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable {
                                            previewPassChoice = null
                                            subSheet = EditorSubSheet.NONE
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
                                        .clickable(enabled = activePass != null) {
                                            val picked = activePass ?: return@clickable
                                            val list = chain.passes.toMutableList()
                                            if (editingPassIndex in list.indices) {
                                                list[editingPassIndex] = list[editingPassIndex].copy(
                                                    shaderPath = picked.absolutePath,
                                                    displayName = picked.fileName,
                                                )
                                                chain = chain.copy(passes = list)
                                            }
                                            previewPassChoice = null
                                            subSheet = EditorSubSheet.NONE
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.shader_gallery_apply), color = colors.bg, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    EditorSubSheet.PICK_PRESET -> {
                        val presetCats = listOf(
                            "all" to stringResource(R.string.shader_gallery_cat_all),
                            "favorites" to stringResource(R.string.shader_gallery_cat_favorites),
                            "handheld" to stringResource(R.string.shader_gallery_cat_handheld),
                            "crt" to stringResource(R.string.shader_gallery_cat_crt),
                            "pixel" to stringResource(R.string.shader_gallery_cat_pixel),
                            "upscale_aa" to stringResource(R.string.shader_gallery_cat_upscale),
                            "analog_fx" to stringResource(R.string.shader_gallery_cat_analog),
                            "custom" to stringResource(R.string.shader_gallery_cat_custom),
                        )
                        val filteredPresets = remember(availablePresets, subCategory, subQuery, favoriteIds) {
                            val q = subQuery.trim().lowercase(Locale.ROOT)
                            availablePresets.filter { preset ->
                                val catOk = when (subCategory) {
                                    "all" -> true
                                    "favorites" -> favoriteIds.contains(preset.id)
                                    else -> preset.category.equals(subCategory, ignoreCase = true)
                                }
                                val qOk = q.isEmpty() || preset.name.lowercase(Locale.ROOT).contains(q) || preset.path.lowercase(Locale.ROOT).contains(q)
                                catOk && qOk
                            }
                        }
                        val activePreset = previewPreset ?: filteredPresets.firstOrNull()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            StormShaderBeforeAfterPreview(
                                selectedKey = activePreset?.id ?: "preset",
                                selectedName = activePreset?.localizedName() ?: stringResource(R.string.shader_off_name),
                                builtInFilterMode = if (activePreset?.path.isNullOrBlank()) NativeCore.FILTER_NEAREST else null,
                                presetPath = activePreset?.path,
                            )
                            ShaderSearchInputRow(query = subQuery, onQueryChange = { subQuery = it })
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                presetCats.forEach { (catId, catLabel) ->
                                    val sel = subCategory == catId
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) colors.greenDim else colors.surface2)
                                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                            .clickable { subCategory = catId }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(catLabel, color = if (sel) colors.green else colors.text, fontFamily = SpaceGrotesk, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                filteredPresets.forEach { preset ->
                                    val selected = activePreset?.id == preset.id
                                    val isFav = favoriteIds.contains(preset.id)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (selected) colors.greenDim else colors.surface2)
                                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                                            .clickable { previewPreset = preset }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.localizedName(), color = if (selected) colors.green else colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(preset.localizedDescription(), color = colors.text2, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = if (isFav) WatermelonColors.gold else colors.text3,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickable {
                                                    favoriteIds = ShaderRepository.toggleFavoriteShader(context, preset.id)
                                                },
                                        )
                                        if (selected) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable {
                                            previewPreset = null
                                            subSheet = EditorSubSheet.NONE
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
                                        .clickable(enabled = activePreset != null) {
                                            val chosen = activePreset ?: return@clickable
                                            scope.launch {
                                                chain = if (chosen.path.isBlank()) {
                                                    ShaderChainConfig()
                                                } else {
                                                    withContext(Dispatchers.IO) { RetroArchGlslConverter.parseChainConfig(chosen.path) }
                                                }
                                                applyNow()
                                                previewPreset = null
                                                subSheet = EditorSubSheet.NONE
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.shader_gallery_apply), color = colors.bg, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    EditorSubSheet.ONLINE_CATALOG -> {
                        val onlineCats = remember(onlineCatalog) {
                            listOf("all") + onlineCatalog.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                        }
                        val filteredOnline = remember(onlineCatalog, subCategory, subQuery) {
                            val q = subQuery.trim().lowercase(Locale.ROOT)
                            onlineCatalog.filter { entry ->
                                val catOk = subCategory == "all" || entry.category.equals(subCategory, ignoreCase = true)
                                val qOk = q.isEmpty() || entry.name.lowercase(Locale.ROOT).contains(q) || entry.presetRepoPath.lowercase(Locale.ROOT).contains(q)
                                catOk && qOk
                            }
                        }
                        val activeOnline = previewOnlineEntry ?: filteredOnline.firstOrNull()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.shader_online_title), color = colors.green, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            StormShaderBeforeAfterPreview(
                                selectedKey = activeOnline?.id ?: "online",
                                selectedName = activeOnline?.name ?: stringResource(R.string.shader_online_title),
                                builtInFilterMode = null,
                                presetPath = activeOnline?.presetRepoPath,
                            )
                            ShaderSearchInputRow(query = subQuery, onQueryChange = { subQuery = it })
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                onlineCats.forEach { cat ->
                                    val sel = subCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(if (sel) colors.greenDim else colors.surface2)
                                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                            .clickable { subCategory = cat }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = if (cat == "all") stringResource(R.string.shader_gallery_cat_all) else cat,
                                            color = if (sel) colors.green else colors.text,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                            if (loadingOnline) {
                                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = colors.green, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .heightIn(max = 190.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    filteredOnline.forEach { entry ->
                                        val busy = downloadingId == entry.id
                                        val selected = activeOnline?.id == entry.id
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (selected) colors.greenDim else colors.surface2)
                                                .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                                                .clickable(enabled = !busy) { previewOnlineEntry = entry }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.name, color = if (selected) colors.green else colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                Text("${entry.repo} (${entry.format})", color = colors.text2, fontSize = 10.sp)
                                            }
                                            if (busy) {
                                                CircularProgressIndicator(color = colors.green, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            } else {
                                                Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surface2)
                                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                            .clickable {
                                                previewOnlineEntry = null
                                                subSheet = EditorSubSheet.NONE
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.cancel), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    val canDownload = activeOnline != null && downloadingId == null
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (canDownload) colors.green else colors.surface2)
                                            .clickable(enabled = canDownload) {
                                                val entry = activeOnline ?: return@clickable
                                                downloadingId = entry.id
                                                scope.launch {
                                                    val downloaded = ShaderRepository.downloadOnlineShader(context, entry)
                                                    downloadingId = null
                                                    if (downloaded != null) {
                                                        refreshTick++
                                                        chain = withContext(Dispatchers.IO) {
                                                            RetroArchGlslConverter.parseChainConfig(downloaded.path)
                                                        }
                                                        applyNow()
                                                        previewOnlineEntry = null
                                                        subSheet = EditorSubSheet.NONE
                                                    } else {
                                                        Toast.makeText(context, context.getString(R.string.shader_online_fail), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.shader_gallery_apply), color = if (canDownload) colors.bg else colors.text3, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
    }

    if (filterChoicePassIndex in chain.passes.indices) {
        val pIdx = filterChoicePassIndex
        val cur = chain.passes[pIdx].filter
        val modes = ShaderFilterMode.entries
        val options = modes.map { mode ->
            StormChoiceOption(
                title = when (mode) {
                    ShaderFilterMode.DONT_CARE -> stringResource(R.string.shader_filter_dont_care)
                    ShaderFilterMode.NEAREST -> stringResource(R.string.shader_filter_nearest)
                    ShaderFilterMode.LINEAR -> stringResource(R.string.shader_filter_linear)
                },
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.shader_pass_filter_fmt, pIdx),
            options = options,
            selectedIndex = modes.indexOf(cur).coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = modes.getOrElse(idx) { ShaderFilterMode.DONT_CARE }
                val list = chain.passes.toMutableList()
                list[pIdx] = list[pIdx].copy(filter = chosen)
                chain = chain.copy(passes = list)
                filterChoicePassIndex = -1
            },
            onDismiss = { filterChoicePassIndex = -1 },
        )
    }

    if (scaleChoicePassIndex in chain.passes.indices) {
        val pIdx = scaleChoicePassIndex
        val cur = chain.passes[pIdx].scale
        val scales = ShaderScaleMode.entries
        val options = scales.map { sc ->
            StormChoiceOption(
                title = when (sc) {
                    ShaderScaleMode.DEFAULT -> stringResource(R.string.shader_scale_default)
                    ShaderScaleMode.SCALE_1X -> "1x"
                    ShaderScaleMode.SCALE_2X -> "2x"
                    ShaderScaleMode.SCALE_3X -> "3x"
                    ShaderScaleMode.SCALE_4X -> "4x"
                    ShaderScaleMode.SCALE_5X -> "5x"
                    ShaderScaleMode.VIEWPORT -> stringResource(R.string.shader_scale_viewport)
                },
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.shader_pass_scale_fmt, pIdx),
            options = options,
            selectedIndex = scales.indexOf(cur).coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = scales.getOrElse(idx) { ShaderScaleMode.DEFAULT }
                val list = chain.passes.toMutableList()
                list[pIdx] = list[pIdx].copy(scale = chosen)
                chain = chain.copy(passes = list)
                scaleChoicePassIndex = -1
            },
            onDismiss = { scaleChoicePassIndex = -1 },
        )
    }
}

@Composable
private fun ShaderSearchInputRow(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val colors = watermelon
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
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.shader_gallery_search_hint),
                    color = colors.text3,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.5.sp,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.text, fontFamily = SpaceGrotesk, fontSize = 12.5.sp),
                cursorBrush = SolidColor(colors.green),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShaderActionChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StepperPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) colors.surface else colors.surface.copy(alpha = 0.4f))
            .border(1.dp, if (enabled) colors.green else colors.line, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) colors.green else colors.text2, fontFamily = WatermelonMono, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PassSettingRow(
    label: String,
    value: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Text(label, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            color = if (highlighted) colors.green else colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
