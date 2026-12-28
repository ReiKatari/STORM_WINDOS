package com.stormwindos.emulator.ui.emulator.shader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.common.DirectoryPickerContract
import com.stormwindos.emulator.common.persistSafTreePermission
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.ui.common.OffscreenGlesPreviewEngine
import com.stormwindos.emulator.ui.common.SettingsDialogScaffold
import com.stormwindos.emulator.ui.common.StormPopupImmersiveEffect
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonColors
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class StormShaderGalleryItem(
    val id: String,
    val name: String,
    val category: String,
    val builtInFilterMode: Int?,
    val presetPath: String?,
    val featured: Boolean = false,
    val isBuiltin: Boolean = false,
    val isCustom: Boolean = false,
    val subtitle: String? = null,
    val safUri: Uri? = null,
)

private enum class ShaderPreviewViewMode {
    SPLIT,
    AFTER,
    BEFORE,
}

private enum class ShaderSimKind {
    NONE,
    LINEAR,
    QUILEZ,
    LCD_GRID,
    LCD_OLIVE,
    VGA_WARM,
    CRT_SCANLINES,
    RGB_SUBPIXEL,
    SMOOTH_EDGE,
    SHARPEN_FSR,
    NTSC_VHS,
    GRAYSCALE,
}

@Composable
fun StormShaderBeforeAfterPreview(
    selectedKey: String,
    selectedName: String,
    builtInFilterMode: Int?,
    presetPath: String?,
    livePreviewBitmap: Bitmap? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = watermelon
    var previewMode by remember { mutableStateOf(ShaderPreviewViewMode.SPLIT) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    val basePreviewBitmap = remember(livePreviewBitmap) {
        prepareBasePreviewBitmap(livePreviewBitmap)
    }
    val baseImageBitmap = remember(basePreviewBitmap) {
        basePreviewBitmap.asImageBitmap()
    }

    val simKind = remember(selectedKey, selectedName, builtInFilterMode, presetPath) {
        classifySimKind(selectedKey, selectedName, builtInFilterMode, presetPath)
    }
    val processedImageBitmap by produceState<ImageBitmap>(
        initialValue = baseImageBitmap,
        key1 = selectedKey,
        key2 = presetPath,
        key3 = builtInFilterMode to basePreviewBitmap,
    ) {
        value = withContext(Dispatchers.Default) {
            val sw = basePreviewBitmap.width
            val sh = basePreviewBitmap.height
            val dw = sw * 2
            val dh = sh * 2
            val pPath = presetPath.orEmpty()
            var rendered: Bitmap? = null
            if (pPath.isNotBlank() && File(pPath).isFile) {
                val srcPx = IntArray(sw * sh)
                val dstPx = IntArray(dw * dh)
                basePreviewBitmap.getPixels(srcPx, 0, sw, 0, 0, sw, sh)
                if (OffscreenGlesPreviewEngine.tryNativeSlangPreview(srcPx, sw, sh, pPath, dstPx, dw, dh, 0)) {
                    rendered = Bitmap.createBitmap(dstPx, dw, dh, Bitmap.Config.ARGB_8888)
                }
            }
            if (rendered == null) {
                val gpuMode = builtInFilterMode ?: when (simKind) {
                    ShaderSimKind.NONE -> NativeCore.FILTER_NEAREST
                    ShaderSimKind.LINEAR -> NativeCore.FILTER_BILINEAR
                    ShaderSimKind.QUILEZ -> NativeCore.FILTER_SHARP_BILINEAR
                    ShaderSimKind.LCD_GRID, ShaderSimKind.LCD_OLIVE, ShaderSimKind.VGA_WARM -> NativeCore.FILTER_LCD_GRID
                    ShaderSimKind.RGB_SUBPIXEL -> NativeCore.FILTER_RGB_SUBPIXEL
                    ShaderSimKind.SMOOTH_EDGE -> NativeCore.FILTER_XBRZ_LITE
                    ShaderSimKind.CRT_SCANLINES -> NativeCore.FILTER_CRT_SCANLINES
                    ShaderSimKind.SHARPEN_FSR -> 7
                    ShaderSimKind.NTSC_VHS -> NativeCore.FILTER_CRT_SCANLINES
                    ShaderSimKind.GRAYSCALE -> NativeCore.FILTER_LCD_GRID
                }
                rendered = OffscreenGlesPreviewEngine.renderOffscreenGpu(
                    context = context,
                    source = basePreviewBitmap,
                    dstW = dw,
                    dstH = dh,
                    effectiveMode = gpuMode,
                    slangpPath = pPath,
                )
            }
            (rendered ?: renderSimulatedShaderPreview(basePreviewBitmap, simKind)).asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black)
            .border(1.2.dp, colors.line, RoundedCornerShape(14.dp))
            .pointerInput(previewMode) {
                detectTapGestures { offset ->
                    if (previewMode == ShaderPreviewViewMode.SPLIT && size.width > 0) {
                        splitFraction = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    }
                }
            }
            .pointerInput(previewMode) {
                detectDragGestures { change, _ ->
                    change.consume()
                    if (previewMode == ShaderPreviewViewMode.SPLIT && size.width > 0) {
                        splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width.toInt().coerceAtLeast(1)
            val h = size.height.toInt().coerceAtLeast(1)
            when (previewMode) {
                ShaderPreviewViewMode.BEFORE -> {
                    drawImage(
                        image = baseImageBitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(baseImageBitmap.width, baseImageBitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(w, h),
                    )
                }
                ShaderPreviewViewMode.AFTER -> {
                    drawImage(
                        image = processedImageBitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(processedImageBitmap.width, processedImageBitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(w, h),
                    )
                }
                ShaderPreviewViewMode.SPLIT -> {
                    val splitPx = (w * splitFraction).roundToInt().coerceIn(1, max(1, w - 1))
                    val srcSplitX = (baseImageBitmap.width * splitFraction).roundToInt()
                        .coerceIn(1, max(1, baseImageBitmap.width - 1))
                    val procSplitX = (processedImageBitmap.width * splitFraction).roundToInt()
                        .coerceIn(1, max(1, processedImageBitmap.width - 1))

                    drawImage(
                        image = baseImageBitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(srcSplitX, baseImageBitmap.height),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(splitPx, h),
                    )
                    drawImage(
                        image = processedImageBitmap,
                        srcOffset = IntOffset(procSplitX, 0),
                        srcSize = IntSize(max(1, processedImageBitmap.width - procSplitX), processedImageBitmap.height),
                        dstOffset = IntOffset(splitPx, 0),
                        dstSize = IntSize(max(1, w - splitPx), h),
                    )

                    val splitXf = splitPx.toFloat()
                    drawLine(
                        color = colors.green,
                        start = Offset(splitXf, 0f),
                        end = Offset(splitXf, size.height),
                        strokeWidth = 3f,
                    )
                    drawCircle(
                        color = colors.green,
                        radius = 12f,
                        center = Offset(splitXf, size.height * 0.5f),
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 5f,
                        center = Offset(splitXf, size.height * 0.5f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (previewMode != ShaderPreviewViewMode.AFTER) {
                PreviewBadge(text = stringResource(R.string.shader_gallery_preview_original))
            } else {
                Spacer(Modifier.width(1.dp))
            }
            if (previewMode != ShaderPreviewViewMode.BEFORE) {
                PreviewBadge(
                    text = "${stringResource(R.string.shader_gallery_preview_effect)}: $selectedName",
                    accent = true,
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PreviewModeTab(
                label = stringResource(R.string.shader_gallery_mode_split),
                selected = previewMode == ShaderPreviewViewMode.SPLIT,
                onClick = { previewMode = ShaderPreviewViewMode.SPLIT },
            )
            PreviewModeTab(
                label = stringResource(R.string.shader_gallery_mode_after),
                selected = previewMode == ShaderPreviewViewMode.AFTER,
                onClick = { previewMode = ShaderPreviewViewMode.AFTER },
            )
            PreviewModeTab(
                label = stringResource(R.string.shader_gallery_mode_before),
                selected = previewMode == ShaderPreviewViewMode.BEFORE,
                onClick = { previewMode = ShaderPreviewViewMode.BEFORE },
            )
        }
    }
}

@Composable
fun StormShaderGalleryDialog(
    initialBuiltInFilter: Int,
    initialPresetPath: String,
    includeBuiltinFilters: Boolean = true,
    livePreviewBitmap: Bitmap? = null,
    onImportShaderFile: (() -> Unit)? = null,
    onApply: (builtInFilterMode: Int?, presetPath: String, displayName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = watermelon

    DisposableEffect(Unit) {
        onDispose { OffscreenGlesPreviewEngine.releaseNativePreviewer() }
    }

    var customFolderUri by remember { mutableStateOf(ShaderRepository.getCustomShaderFolderUri(context)) }
    val folderPickerLauncher = rememberLauncherForActivityResult(DirectoryPickerContract()) { uri ->
        if (uri != null) {
            persistSafTreePermission(context.contentResolver, uri)
            ShaderRepository.setCustomShaderFolderUri(context, uri)
            customFolderUri = uri
        }
    }

    var favoriteIds by remember { mutableStateOf(ShaderRepository.favoriteShaderIds(context)) }

    val baseItems = remember(context, includeBuiltinFilters) {
        buildBaseGalleryItems(context, includeBuiltinFilters)
    }

    var customItems by remember { mutableStateOf<List<StormShaderGalleryItem>>(emptyList()) }
    LaunchedEffect(customFolderUri) {
        customItems = if (customFolderUri != null) {
            withContext(Dispatchers.IO) {
                scanCustomSafPresets(context, customFolderUri!!)
            }
        } else {
            emptyList()
        }
    }

    val allItems = remember(baseItems, customItems) { deduplicateGalleryItems(baseItems + customItems) }

    var selectedCategory by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }

    LaunchedEffect(customFolderUri, customItems.size) {
        if (customFolderUri != null && customItems.isNotEmpty()) {
            selectedCategory = "custom"
        }
    }

    var selectedItemId by remember(allItems, initialBuiltInFilter, initialPresetPath) {
        mutableStateOf(
            (findInitialSelectedItem(allItems, initialBuiltInFilter, initialPresetPath)
                ?: allItems.firstOrNull())?.id
        )
    }
    val selectedItem = remember(allItems, selectedItemId) {
        allItems.firstOrNull { it.id == selectedItemId }
    }

    val filteredItems = remember(allItems, selectedCategory, searchQuery, favoriteIds) {
        val q = searchQuery.trim().lowercase()
        allItems.filter { item ->
            val matchesCat = when (selectedCategory) {
                "all" -> true
                "builtin" -> item.isBuiltin
                "favorites" -> favoriteIds.contains(item.id)
                "custom" -> item.isCustom
                else -> item.category == selectedCategory
            }
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                (item.subtitle?.lowercase()?.contains(q) == true) ||
                (item.presetPath?.lowercase()?.contains(q) == true)
            matchesCat && matchesQuery
        }
    }

    val categories = listOf(
        "all" to stringResource(R.string.shader_gallery_cat_all),
        "builtin" to stringResource(R.string.shader_gallery_cat_builtin),
        "favorites" to stringResource(R.string.shader_gallery_cat_favorites),
        "handheld" to stringResource(R.string.shader_gallery_cat_handheld),
        "crt" to stringResource(R.string.shader_gallery_cat_crt),
        "pixel" to stringResource(R.string.shader_gallery_cat_pixel),
        "upscale_aa" to stringResource(R.string.shader_gallery_cat_upscale),
        "analog_fx" to stringResource(R.string.shader_gallery_cat_analog),
        "custom" to stringResource(R.string.shader_gallery_cat_custom),
    )

    SettingsDialogScaffold(
        title = stringResource(R.string.shader_gallery_title),
        subtitle = selectedItem?.name ?: stringResource(R.string.shader_gallery_subtitle),
        icon = Icons.Filled.AutoAwesome,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StormShaderBeforeAfterPreview(
                selectedKey = selectedItem?.id ?: "none",
                selectedName = selectedItem?.name ?: stringResource(R.string.shader_off_name),
                builtInFilterMode = selectedItem?.builtInFilterMode,
                presetPath = selectedItem?.presetPath,
                livePreviewBitmap = livePreviewBitmap,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bg)
                        .border(
                            width = if (searchFocused) 1.5.dp else 1.dp,
                            color = if (searchFocused) colors.green else colors.line,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = if (searchFocused) colors.green else colors.text2,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.shader_gallery_search_hint),
                                color = colors.text3,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            cursorBrush = SolidColor(colors.green),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { searchFocused = it.isFocused },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable {
                            folderPickerLauncher.launch(customFolderUri)
                        }
                        .padding(horizontal = 11.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.shader_gallery_browse_folder),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            var catMenuExpanded by remember { mutableStateOf(false) }
            val activeCatLabel = categories.firstOrNull { it.first == selectedCategory }?.second
                ?: categories.first().second
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable { catMenuExpanded = true }
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = activeCatLabel,
                        color = colors.green,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = colors.text2,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = catMenuExpanded,
                    onDismissRequest = { catMenuExpanded = false },
                    modifier = Modifier.background(colors.surface),
                ) {
                    StormPopupImmersiveEffect()
                    categories.forEach { (catId, catLabel) ->
                        val isCur = selectedCategory == catId
                        DropdownMenuItem(
                            onClick = {
                                selectedCategory = catId
                                catMenuExpanded = false
                            },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = catLabel,
                                    color = if (isCur) colors.green else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isCur) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = colors.green,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 130.dp, max = 230.dp),
            ) {
                if (filteredItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (selectedCategory == "custom" && customFolderUri == null) {
                                stringResource(R.string.shader_gallery_custom_empty)
                            } else {
                                stringResource(R.string.shader_gallery_empty)
                            },
                            color = colors.text2,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                        )
                        if (selectedCategory == "custom" && onImportShaderFile != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.greenDim)
                                    .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onImportShaderFile()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.vid_import_shader),
                                    color = colors.green,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isSelected = selectedItemId != null && item.id == selectedItemId
                            val isFav = favoriteIds.contains(item.id)
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(shape)
                                    .background(if (isSelected) colors.greenDim else colors.surface2)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) colors.green.copy(alpha = 0.85f) else colors.line,
                                        shape = shape,
                                    )
                                    .clickable { selectedItemId = item.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val meta = item.subtitle ?: item.presetPath
                                    if (!meta.isNullOrBlank()) {
                                        Text(
                                            text = meta,
                                            color = colors.text2,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            favoriteIds = ShaderRepository.toggleFavoriteShader(context, item.id)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        tint = if (isFav) WatermelonColors.gold else colors.text3,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                if (isSelected) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = colors.green,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable { onDismiss() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                val canApply = selectedItem != null
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (canApply) colors.green else colors.surface2)
                        .clickable(enabled = canApply) {
                            val item = selectedItem ?: return@clickable
                            val resolvedPath = resolveSelectedPresetPath(context, item)
                            onApply(item.builtInFilterMode, resolvedPath, item.name)
                            onDismiss()
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.shader_gallery_apply),
                        color = if (canApply) colors.bg else colors.text3,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private fun resolveSelectedPresetPath(context: Context, item: StormShaderGalleryItem): String {
    val uri = item.safUri ?: return item.presetPath.orEmpty()
    val customRoot = ShaderRepository.customShadersDir(context)
    val safeName = item.name.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".slangp"
    val dst = File(customRoot, safeName)
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dst).use { output -> input.copyTo(output) }
        }
    }
    return if (dst.isFile && dst.length() > 0L) dst.absolutePath else item.presetPath.orEmpty()
}

@Composable
private fun PreviewBadge(text: String, accent: Boolean = false) {
    val colors = watermelon
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.68f))
            .border(
                width = 1.dp,
                color = if (accent) colors.green.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.25f),
                shape = RoundedCornerShape(6.dp),
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = if (accent) colors.green else Color.White,
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PreviewModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) colors.green else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = if (selected) colors.bg else Color.White.copy(alpha = 0.85f),
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun buildBaseGalleryItems(
    context: Context,
    includeBuiltinFilters: Boolean,
): List<StormShaderGalleryItem> {
    val items = mutableListOf<StormShaderGalleryItem>()
    if (includeBuiltinFilters) {
        val builtins = listOf(
            Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.vid_filter_desc_nearest) to "pixel",
            Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.vid_filter_desc_bilinear) to "pixel",
            Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.vid_filter_desc_lcd_grid) to "handheld",
            Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.vid_filter_desc_rgb_subpixel) to "crt",
            Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.vid_filter_desc_xbrz_lite) to "upscale_aa",
            Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.vid_filter_desc_crt_scanlines) to "crt",
            Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.vid_filter_desc_sharp_bilinear) to "pixel",
        )
        builtins.forEach { (triple, cat) ->
            val (mode, titleRes, descRes) = triple
            items += StormShaderGalleryItem(
                id = "builtin_filter_$mode",
                name = context.getString(titleRes),
                category = cat,
                builtInFilterMode = mode,
                presetPath = null,
                featured = mode in setOf(NativeCore.FILTER_CRT_SCANLINES, NativeCore.FILTER_LCD_GRID, NativeCore.FILTER_XBRZ_LITE, NativeCore.FILTER_SHARP_BILINEAR),
                isBuiltin = true,
                subtitle = context.getString(descRes),
            )
        }
    }

    val presets = ShaderRepository.listPresets(context)
    presets.forEach { p ->
        if (p.path.isBlank()) {
            if (!includeBuiltinFilters) {
                items += StormShaderGalleryItem(
                    id = "ra_off",
                    name = p.localizedName(context),
                    category = "pixel",
                    builtInFilterMode = null,
                    presetPath = "",
                    isBuiltin = true,
                    subtitle = p.description,
                )
            }
            return@forEach
        }
        val isCust = !p.isBuiltIn
        items += StormShaderGalleryItem(
            id = "ra_${p.id}",
            name = p.localizedName(context),
            category = if (isCust) "custom" else p.category.ifBlank { "handheld" },
            builtInFilterMode = null,
            presetPath = p.path,
            featured = p.featured,
            isBuiltin = false,
            isCustom = isCust,
            subtitle = p.description.ifBlank { File(p.path).name },
        )
    }
    return deduplicateGalleryItems(items)
}

internal fun deduplicateGalleryItems(items: List<StormShaderGalleryItem>): List<StormShaderGalleryItem> {
    val seenIds = HashSet<String>()
    val seenPaths = HashSet<String>()
    val seenAliasKeys = HashSet<String>()
    val out = ArrayList<StormShaderGalleryItem>(items.size)
    for (item in items) {
        if (!seenIds.add(item.id)) continue
        val path = item.presetPath?.trim().orEmpty()
        if (path.isNotEmpty() && !item.isCustom) {
            val normPath = ShaderRepository.normalizeShaderPath(path)
            if (!seenPaths.add(normPath)) continue
            val aliasKey = ShaderRepository.canonicalShaderDedupeKey(path, item.id)
            if (!seenAliasKeys.add(aliasKey)) continue
        } else if (path.isNotEmpty()) {
            val normPath = ShaderRepository.normalizeShaderPath(path)
            if (!seenPaths.add(normPath)) continue
        }
        out += item
    }
    return out
}

private fun scanCustomSafPresets(context: Context, rootUri: Uri): List<StormShaderGalleryItem> {
    val rootDoc = DocumentFile.fromTreeUri(context, rootUri) ?: return emptyList()
    if (!rootDoc.exists() || !rootDoc.isDirectory) return emptyList()

    val found = mutableListOf<StormShaderGalleryItem>()
    fun walk(dir: DocumentFile, prefix: String, depth: Int) {
        if (depth > 3 || found.size >= 250) return
        val children = dir.listFiles().sortedBy { it.name.orEmpty().lowercase() }
        for (child in children) {
            val name = child.name ?: continue
            val rel = if (prefix.isEmpty()) name else "$prefix/$name"
            if (child.isDirectory) {
                walk(child, rel, depth + 1)
            } else if (
                name.endsWith(".slangp", ignoreCase = true) ||
                name.endsWith(".glslp", ignoreCase = true) ||
                name.endsWith(".slang", ignoreCase = true) ||
                name.endsWith(".glsl", ignoreCase = true)
            ) {
                found += StormShaderGalleryItem(
                    id = "saf_custom_$rel",
                    name = name.substringBeforeLast('.'),
                    category = "custom",
                    builtInFilterMode = null,
                    presetPath = rel,
                    isCustom = true,
                    subtitle = rel,
                    safUri = child.uri,
                )
            }
        }
    }
    walk(rootDoc, "", 0)
    return found
}

internal fun findInitialSelectedItem(
    items: List<StormShaderGalleryItem>,
    builtInFilter: Int,
    presetPath: String,
): StormShaderGalleryItem? {
    val normalized = ShaderRepository.normalizeShaderPath(presetPath)
    if (normalized.isNotEmpty()) {
        items.firstOrNull { item ->
            val p = ShaderRepository.normalizeShaderPath(item.presetPath)
            p.isNotEmpty() && p == normalized
        }?.let { return it }
        items.firstOrNull { it.id == presetPath.trim() }?.let { return it }
        return null
    }
    return items.firstOrNull { it.isBuiltin && it.builtInFilterMode == builtInFilter }
        ?: items.firstOrNull()
}

private fun prepareBasePreviewBitmap(livePreviewBitmap: Bitmap?): Bitmap {
    if (livePreviewBitmap != null && !livePreviewBitmap.isRecycled && livePreviewBitmap.width >= 64 && livePreviewBitmap.height >= 64) {
        return Bitmap.createScaledBitmap(livePreviewBitmap, 256, 192, false)
    }
    return createSampleRetroSceneBitmap()
}

private fun createSampleRetroSceneBitmap(): Bitmap {
    val w = 256
    val h = 192
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(0)

    val skyColors = intArrayOf(
        AndroidColor.rgb(24, 54, 136),
        AndroidColor.rgb(42, 88, 178),
        AndroidColor.rgb(68, 136, 218),
        AndroidColor.rgb(112, 182, 240),
        AndroidColor.rgb(170, 220, 250),
    )
    val bandH = 128 / skyColors.size
    for (i in skyColors.indices) {
        paint.color = skyColors[i]
        canvas.drawRect(0f, (i * bandH).toFloat(), w.toFloat(), ((i + 1) * bandH + 8).toFloat(), paint)
    }

    paint.color = AndroidColor.rgb(255, 228, 108)
    canvas.drawRect(204f, 18f, 228f, 42f, paint)
    paint.color = AndroidColor.rgb(255, 248, 196)
    canvas.drawRect(208f, 22f, 224f, 38f, paint)

    paint.color = AndroidColor.WHITE
    canvas.drawRect(28f, 24f, 76f, 38f, paint)
    canvas.drawRect(36f, 18f, 68f, 44f, paint)
    canvas.drawRect(118f, 32f, 162f, 44f, paint)
    canvas.drawRect(126f, 26f, 154f, 48f, paint)

    paint.color = AndroidColor.rgb(66, 92, 140)
    for (step in 0 until 44) {
        canvas.drawRect((16 + step).toFloat(), (128 - step).toFloat(), (104 - step).toFloat(), (129 - step).toFloat(), paint)
    }
    paint.color = AndroidColor.rgb(86, 118, 168)
    for (step in 0 until 54) {
        canvas.drawRect((96 + step).toFloat(), (128 - step).toFloat(), (204 - step).toFloat(), (129 - step).toFloat(), paint)
    }

    paint.color = AndroidColor.rgb(156, 164, 182)
    canvas.drawRect(194f, 74f, 232f, 128f, paint)
    paint.color = AndroidColor.rgb(198, 54, 68)
    for (step in 0 until 20) {
        canvas.drawRect((192 + step).toFloat(), (74 - step).toFloat(), (234 - step).toFloat(), (75 - step).toFloat(), paint)
    }
    paint.color = AndroidColor.rgb(36, 42, 62)
    canvas.drawRect(208f, 92f, 218f, 108f, paint)

    paint.color = AndroidColor.rgb(52, 168, 72)
    canvas.drawRect(0f, 128f, w.toFloat(), 142f, paint)
    paint.color = AndroidColor.rgb(86, 208, 92)
    canvas.drawRect(0f, 128f, w.toFloat(), 134f, paint)
    paint.color = AndroidColor.rgb(132, 78, 44)
    canvas.drawRect(0f, 142f, w.toFloat(), h.toFloat(), paint)
    paint.color = AndroidColor.rgb(98, 54, 30)
    for (y in 142 until h step 12) {
        canvas.drawRect(0f, y.toFloat(), w.toFloat(), (y + 2).toFloat(), paint)
        val offset = ((y / 12) % 2) * 12
        for (x in offset until w step 24) {
            canvas.drawRect(x.toFloat(), y.toFloat(), (x + 2).toFloat(), min(h, y + 12).toFloat(), paint)
        }
    }

    paint.color = AndroidColor.rgb(220, 48, 56)
    canvas.drawRect(64f, 94f, 84f, 102f, paint)
    paint.color = AndroidColor.rgb(252, 204, 158)
    canvas.drawRect(66f, 102f, 82f, 112f, paint)
    paint.color = AndroidColor.rgb(34, 40, 56)
    canvas.drawRect(76f, 104f, 80f, 108f, paint)
    paint.color = AndroidColor.rgb(42, 108, 224)
    canvas.drawRect(64f, 112f, 84f, 124f, paint)
    paint.color = AndroidColor.rgb(246, 198, 52)
    canvas.drawRect(64f, 118f, 84f, 121f, paint)
    paint.color = AndroidColor.rgb(224, 236, 248)
    canvas.drawRect(84f, 104f, 96f, 108f, paint)
    paint.color = AndroidColor.rgb(90, 52, 28)
    canvas.drawRect(65f, 124f, 72f, 128f, paint)
    canvas.drawRect(76f, 124f, 83f, 128f, paint)

    paint.color = AndroidColor.rgb(252, 208, 44)
    canvas.drawRect(136f, 98f, 148f, 114f, paint)
    paint.color = AndroidColor.rgb(255, 242, 140)
    canvas.drawRect(139f, 101f, 143f, 111f, paint)

    paint.color = AndroidColor.argb(215, 18, 22, 34)
    canvas.drawRect(8f, 8f, 116f, 28f, paint)
    paint.color = AndroidColor.rgb(255, 68, 92)
    canvas.drawRect(14f, 13f, 24f, 23f, paint)
    canvas.drawRect(28f, 13f, 38f, 23f, paint)
    canvas.drawRect(42f, 13f, 52f, 23f, paint)
    paint.color = AndroidColor.rgb(72, 228, 152)
    canvas.drawRect(60f, 15f, 108f, 21f, paint)

    return bmp
}

private fun classifySimKind(
    selectedKey: String,
    selectedName: String,
    builtInFilterMode: Int?,
    presetPath: String?,
): ShaderSimKind {
    if (builtInFilterMode != null) {
        return when (builtInFilterMode) {
            NativeCore.FILTER_BILINEAR -> ShaderSimKind.LINEAR
            NativeCore.FILTER_LCD_GRID -> ShaderSimKind.LCD_GRID
            NativeCore.FILTER_RGB_SUBPIXEL -> ShaderSimKind.RGB_SUBPIXEL
            NativeCore.FILTER_XBRZ_LITE -> ShaderSimKind.SMOOTH_EDGE
            NativeCore.FILTER_CRT_SCANLINES -> ShaderSimKind.CRT_SCANLINES
            NativeCore.FILTER_SHARP_BILINEAR -> ShaderSimKind.QUILEZ
            else -> ShaderSimKind.NONE
        }
    }
    val key = "$selectedKey $selectedName ${presetPath.orEmpty()}".lowercase()
    return when {
        "olive" in key || "dmg" in key -> ShaderSimKind.LCD_OLIVE
        "pocket" in key || "grayscale" in key || "mono" in key -> ShaderSimKind.GRAYSCALE
        "gba" in key || "ags101" in key || "gbc" in key -> ShaderSimKind.VGA_WARM
        "subpixel" in key || "aperture" in key -> ShaderSimKind.RGB_SUBPIXEL
        "crt" in key || "scanline" in key -> ShaderSimKind.CRT_SCANLINES
        "lcd" in key || "dot" in key -> ShaderSimKind.LCD_GRID
        "xbr" in key || "hq2x" in key || "hq4x" in key || "scale2x" in key || "scalefx" in key || "sabr" in key -> ShaderSimKind.SMOOTH_EDGE
        "fsr" in key || "vibrant" in key -> ShaderSimKind.SHARPEN_FSR
        "sharp" in key || "quilez" in key -> ShaderSimKind.QUILEZ
        "ntsc" in key || "vhs" in key || "composite" in key || "dither" in key -> ShaderSimKind.NTSC_VHS
        "linear" in key || "bilinear" in key || "bicubic" in key -> ShaderSimKind.LINEAR
        else -> ShaderSimKind.NONE
    }
}

private fun renderSimulatedShaderPreview(src: Bitmap, kind: ShaderSimKind): Bitmap {
    val sw = src.width
    val sh = src.height
    val srcPixels = IntArray(sw * sh)
    src.getPixels(srcPixels, 0, sw, 0, 0, sw, sh)

    val dw = sw * 2
    val dh = sh * 2
    val dstPixels = IntArray(dw * dh)

    fun sampleClamped(x: Int, y: Int): Int {
        val cx = x.coerceIn(0, sw - 1)
        val cy = y.coerceIn(0, sh - 1)
        return srcPixels[cy * sw + cx]
    }

    fun bilinearSample(fx: Float, fy: Float): Int {
        val x0 = fx.toInt().coerceIn(0, sw - 1)
        val y0 = fy.toInt().coerceIn(0, sh - 1)
        val x1 = min(sw - 1, x0 + 1)
        val y1 = min(sh - 1, y0 + 1)
        val tx = (fx - x0).coerceIn(0f, 1f)
        val ty = (fy - y0).coerceIn(0f, 1f)
        val c00 = srcPixels[y0 * sw + x0]
        val c10 = srcPixels[y0 * sw + x1]
        val c01 = srcPixels[y1 * sw + x0]
        val c11 = srcPixels[y1 * sw + x1]
        fun lerpCh(shift: Int): Int {
            val a = ((c00 ushr shift) and 0xFF) * (1f - tx) + ((c10 ushr shift) and 0xFF) * tx
            val b = ((c01 ushr shift) and 0xFF) * (1f - tx) + ((c11 ushr shift) and 0xFF) * tx
            return (a * (1f - ty) + b * ty).roundToInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (lerpCh(16) shl 16) or (lerpCh(8) shl 8) or lerpCh(0)
    }

    for (dy in 0 until dh) {
        val sy = dy / 2
        val subY = dy and 1
        for (dx in 0 until dw) {
            val sx = dx / 2
            val subX = dx and 1
            val base = sampleClamped(sx, sy)
            var r = (base ushr 16) and 0xFF
            var g = (base ushr 8) and 0xFF
            var b = base and 0xFF

            when (kind) {
                ShaderSimKind.NONE -> Unit
                ShaderSimKind.LINEAR -> {
                    val c = bilinearSample(dx * 0.5f - 0.25f, dy * 0.5f - 0.25f)
                    r = (c ushr 16) and 0xFF
                    g = (c ushr 8) and 0xFF
                    b = c and 0xFF
                }
                ShaderSimKind.QUILEZ -> {
                    val fx = sx + if (subX == 0) 0.15f else 0.85f
                    val fy = sy + if (subY == 0) 0.15f else 0.85f
                    val c = bilinearSample(fx.coerceAtMost(sw - 1f), fy.coerceAtMost(sh - 1f))
                    r = (c ushr 16) and 0xFF
                    g = (c ushr 8) and 0xFF
                    b = c and 0xFF
                }
                ShaderSimKind.LCD_GRID -> {
                    val gridMul = if (subX == 1 && subY == 1) 0.62f else if (subX == 1 || subY == 1) 0.84f else 1.05f
                    val subTintR = if (dx % 3 == 0) 1.06f else 0.94f
                    val subTintG = if (dx % 3 == 1) 1.06f else 0.94f
                    val subTintB = if (dx % 3 == 2) 1.06f else 0.94f
                    r = (r * gridMul * subTintR).roundToInt().coerceIn(0, 255)
                    g = (g * gridMul * subTintG).roundToInt().coerceIn(0, 255)
                    b = (b * gridMul * subTintB).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.LCD_OLIVE -> {
                    val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                    val gridMul = if (subX == 1 || subY == 1) 0.82f else 1.0f
                    r = ((28f + luma * 142f) * gridMul).roundToInt().coerceIn(0, 255)
                    g = ((46f + luma * 158f) * gridMul).roundToInt().coerceIn(0, 255)
                    b = ((16f + luma * 54f) * gridMul).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.VGA_WARM -> {
                    val gridMul = if (subX == 1 && subY == 1) 0.85f else 1.0f
                    r = (r * 1.08f * gridMul).roundToInt().coerceIn(0, 255)
                    g = (g * 1.02f * gridMul).roundToInt().coerceIn(0, 255)
                    b = (b * 0.90f * gridMul).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.RGB_SUBPIXEL -> {
                    val m = dx % 3
                    val mr = if (m == 0) 1.18f else 0.72f
                    val mg = if (m == 1) 1.18f else 0.72f
                    val mb = if (m == 2) 1.18f else 0.72f
                    val v = if (subY == 1) 0.82f else 1.06f
                    r = (r * mr * v).roundToInt().coerceIn(0, 255)
                    g = (g * mg * v).roundToInt().coerceIn(0, 255)
                    b = (b * mb * v).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.CRT_SCANLINES -> {
                    val scanMul = if (subY == 1) 0.52f else 1.12f
                    val maskR = if (dx % 3 == 0) 1.10f else 0.88f
                    val maskG = if (dx % 3 == 1) 1.10f else 0.88f
                    val maskB = if (dx % 3 == 2) 1.10f else 0.88f
                    val nx = (dx / dw.toFloat()) * 2f - 1f
                    val ny = (dy / dh.toFloat()) * 2f - 1f
                    val vignette = (1f - 0.18f * (nx * nx + ny * ny)).coerceIn(0.65f, 1f)
                    r = (r * scanMul * maskR * vignette).roundToInt().coerceIn(0, 255)
                    g = (g * scanMul * maskG * vignette).roundToInt().coerceIn(0, 255)
                    b = (b * scanMul * maskB * vignette).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.SMOOTH_EDGE -> {
                    val n = sampleClamped(sx, sy - 1)
                    val s = sampleClamped(sx, sy + 1)
                    val w = sampleClamped(sx - 1, sy)
                    val e = sampleClamped(sx + 1, sy)
                    val hNeighbor = if (subX == 0) w else e
                    val vNeighbor = if (subY == 0) n else s
                    if (hNeighbor == vNeighbor && hNeighbor != base && n != s && w != e) {
                        val hr = (hNeighbor ushr 16) and 0xFF
                        val hg = (hNeighbor ushr 8) and 0xFF
                        val hb = hNeighbor and 0xFF
                        r = ((r + hr * 2) / 3)
                        g = ((g + hg * 2) / 3)
                        b = ((b + hb * 2) / 3)
                    }
                }
                ShaderSimKind.SHARPEN_FSR -> {
                    val n = sampleClamped(sx, sy - 1)
                    val s = sampleClamped(sx, sy + 1)
                    val w = sampleClamped(sx - 1, sy)
                    val e = sampleClamped(sx + 1, sy)
                    fun rcas(shift: Int, center: Int): Int {
                        val avg = (((n ushr shift) and 0xFF) + ((s ushr shift) and 0xFF) +
                            ((w ushr shift) and 0xFF) + ((e ushr shift) and 0xFF)) * 0.25f
                        val mn = min(center, min(min((n ushr shift) and 0xFF, (s ushr shift) and 0xFF), min((w ushr shift) and 0xFF, (e ushr shift) and 0xFF)))
                        val mx = max(center, max(max((n ushr shift) and 0xFF, (s ushr shift) and 0xFF), max((w ushr shift) and 0xFF, (e ushr shift) and 0xFF)))
                        return (center + (center - avg) * 0.55f).roundToInt().coerceIn(mn, mx)
                    }
                    r = rcas(16, r)
                    g = rcas(8, g)
                    b = rcas(0, b)
                }
                ShaderSimKind.NTSC_VHS -> {
                    val shiftLeft = sampleClamped(sx - 1, sy)
                    val shiftRight = sampleClamped(sx + 1, sy)
                    val phase = sin(dy * 0.9f) * 14f
                    val lr = (shiftLeft ushr 16) and 0xFF
                    val rb = shiftRight and 0xFF
                    val scan = if (subY == 1) 0.86f else 1.04f
                    r = ((r * 0.65f + lr * 0.35f + phase) * scan).roundToInt().coerceIn(0, 255)
                    g = (g * scan).roundToInt().coerceIn(0, 255)
                    b = ((b * 0.65f + rb * 0.35f - phase) * scan).roundToInt().coerceIn(0, 255)
                }
                ShaderSimKind.GRAYSCALE -> {
                    val luma = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt().coerceIn(0, 255)
                    val grid = if (subX == 1 && subY == 1) 0.88f else 1.0f
                    r = (luma * grid).roundToInt().coerceIn(0, 255)
                    g = (luma * grid).roundToInt().coerceIn(0, 255)
                    b = (luma * grid).roundToInt().coerceIn(0, 255)
                }
            }

            dstPixels[dy * dw + dx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    return Bitmap.createBitmap(dstPixels, dw, dh, Bitmap.Config.ARGB_8888)
}
