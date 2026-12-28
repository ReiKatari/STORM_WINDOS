package com.stormwindos.emulator.ui.emulator.skin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BezelEntry
import com.stormwindos.emulator.data.BezelRepository
import com.stormwindos.emulator.data.OnlineBezelItemDto
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPlatformDropdown
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.emulator.bezel.BezelSourceTabChip
import com.stormwindos.emulator.ui.emulator.bezel.BezelThumbCard
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Block 22 unified Skin & Bezel configuration dialog consolidating Auto Orientation,
 * 3D console chassis skins, and Bezels into a single fullscreen modal.
 */
@Composable
fun UnifiedSkinBezelDialog(
    initialSystem: ConsoleSystem,
    initialSection: Int = 0,
    onBezelChanged: (ConsoleSystem, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(initialSystem) }
    var activeSection by remember { mutableIntStateOf(initialSection.coerceIn(0, 1)) }
    var showOnlineBezelTab by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    val chassisEnabled = WindosPrefs.enable3dChassisState.value
    val autoSkinBezel = WindosPrefs.autoSkinBezelOrientationState.value
    val selectedKey = remember(activeTab, refreshTick) { WindosPrefs.getSkinKey(activeTab) }
    val dimming = remember(activeTab, refreshTick) { WindosPrefs.getSkinDimming(activeTab) }
    val skins = remember(activeTab) { WindosSkinId.skinsForSystem(activeTab) }

    var profile by remember(activeTab) { mutableStateOf(WindosPrefs.getOverlayProfile(activeTab)) }
    var bezels by remember(activeTab, refreshTick) { mutableStateOf<List<BezelEntry>>(emptyList()) }
    var onlineCatalog by remember(activeTab) { mutableStateOf<List<OnlineBezelItemDto>>(emptyList()) }

    fun saveProfile(next: com.stormwindos.emulator.model.SystemOverlayProfile) {
        profile = next
        WindosPrefs.saveOverlayProfile(activeTab, next)
    }

    LaunchedEffect(activeTab, refreshTick) {
        withContext(Dispatchers.IO) {
            bezels = BezelRepository.listBezelsForSystem(context, activeTab)
            onlineCatalog = BezelRepository.listOnlineCatalog(context, activeTab)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(context, uri)?.name }.getOrNull()
                val imported = BezelRepository.importCustomBezel(context, uri, docName, activeTab)
                if (imported != null) {
                    saveProfile(profile.copy(bezelId = imported.id))
                    onBezelChanged(activeTab, imported.id)
                    refreshTick++
                    Toast.makeText(context, context.getString(R.string.bezel_imported_fmt, imported.name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.bezel_import_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 760.dp,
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (activeSection == 0) Icons.Filled.Devices else Icons.Filled.Image,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.skin_bezel_unified_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.skin_bezel_unified_desc),
                            color = colors.text2,
                            fontSize = 11.sp,
                        )
                    }
                    if (activeSection == 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.greenDim)
                                .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                                .clickable { importLauncher.launch(arrayOf("image/*", "*/*")) }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.bezel_import_btn), color = colors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Cascade Auto Orientation switch + Platform selector + Section tabs
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, if (autoSkinBezel) colors.green.copy(alpha = 0.6f) else colors.line, RoundedCornerShape(12.dp))
                            .clickable { WindosPrefs.setAutoSkinBezelOrientation(!autoSkinBezel) }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = stringResource(R.string.auto_skin_bezel_title),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.skin_bezel_auto_cascade_hint),
                                color = colors.text2,
                                fontSize = 10.5.sp,
                            )
                        }
                        WatermelonSwitch(
                            checked = autoSkinBezel,
                            onCheckedChange = { c -> WindosPrefs.setAutoSkinBezelOrientation(c) },
                        )
                    }

                    StormPlatformDropdown(
                        selectedSystem = activeTab,
                        onSelect = { activeTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BezelSourceTabChip(
                            title = stringResource(R.string.pause_skins),
                            selected = activeSection == 0,
                            modifier = Modifier.weight(1f),
                        ) { activeSection = 0 }
                        BezelSourceTabChip(
                            title = stringResource(R.string.bezel_picker_title),
                            selected = activeSection == 1,
                            modifier = Modifier.weight(1f),
                        ) { activeSection = 1 }
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (activeSection == 0) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = true),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(span = { GridItemSpan(2) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, if (chassisEnabled) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(12.dp))
                                        .clickable { WindosPrefs.setEnable3dChassis(!chassisEnabled) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.ctrl_enable_3d_chassis),
                                            color = colors.text,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = stringResource(R.string.ctrl_enable_3d_chassis_sub),
                                            color = colors.text2,
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    WatermelonSwitch(
                                        checked = chassisEnabled,
                                        onCheckedChange = { WindosPrefs.setEnable3dChassis(it) },
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Skin3DRepository.STYLES.chunked(3).forEach { rowStyles ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            rowStyles.forEach { style ->
                                                val is3dSel = chassisEnabled && selectedKey.equals(style, ignoreCase = true)
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (is3dSel) colors.green.copy(alpha = 0.16f) else colors.surface2)
                                                        .border(
                                                            width = if (is3dSel) 1.8.dp else 1.dp,
                                                            color = if (is3dSel) colors.green else colors.line,
                                                            shape = RoundedCornerShape(12.dp),
                                                        )
                                                        .clickable {
                                                            WindosPrefs.setSkinKey(activeTab, style)
                                                            WindosPrefs.setEnable3dChassis(true)
                                                            refreshTick++
                                                        }
                                                        .padding(6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(0.75f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color(0xFF0A0E17)),
                                                    ) {
                                                        SkinMiniPreview(
                                                            skin = WindosSkinId.fromKey(null, activeTab),
                                                            dimming = dimming,
                                                            skinKeyOverride = style,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(
                                                        text = stringResource(Skin3DRepository.styleTitleRes(style)),
                                                        color = if (is3dSel) colors.green else colors.text,
                                                        fontFamily = SpaceGrotesk,
                                                        fontSize = 10.sp,
                                                        fontWeight = if (is3dSel) FontWeight.Bold else FontWeight.Medium,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        minLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        lineHeight = 12.sp,
                                                    )
                                                }
                                            }
                                            repeat(3 - rowStyles.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .alpha(if (chassisEnabled) 1f else 0.45f)
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(stringResource(R.string.skin_brightness_fmt, activeTab.fullName), color = colors.text2, fontSize = 12.sp)
                                        Text("$dimming%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Slider(
                                        value = dimming.toFloat(),
                                        enabled = chassisEnabled,
                                        onValueChange = {
                                            WindosPrefs.setSkinDimming(activeTab, it.toInt())
                                            refreshTick++
                                        },
                                        valueRange = 20f..100f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.green,
                                            activeTrackColor = colors.green,
                                            inactiveTrackColor = colors.surface3,
                                        ),
                                    )
                                }
                            }
                        }

                        items(skins, key = { "${activeTab.name}_${it.key}" }) { skin ->
                            val isSelected = if (skin == WindosSkinId.NONE) {
                                !chassisEnabled || selectedKey.equals("none", ignoreCase = true)
                            } else {
                                chassisEnabled && skin.key.equals(selectedKey, ignoreCase = true)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) colors.green.copy(alpha = 0.14f) else colors.surface2)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.green else colors.line,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .clickable {
                                        WindosPrefs.setSkinKey(activeTab, skin.key)
                                        WindosPrefs.setEnable3dChassis(skin != WindosSkinId.NONE)
                                        refreshTick++
                                    }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.15f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF0A0E17))
                                        .border(0.8.dp, colors.line, RoundedCornerShape(10.dp)),
                                ) {
                                    SkinMiniPreview(
                                        skin = skin,
                                        dimming = dimming,
                                        skinKeyOverride = if (skin == WindosSkinId.NONE) null else skin.key,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(colors.green),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (skin == WindosSkinId.NONE) stringResource(R.string.skin_none) else skin.localizedLabel(context),
                                    color = if (isSelected) colors.green else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    minLines = 2,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = true)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BezelSourceTabChip(
                                title = stringResource(R.string.bezel_tab_local),
                                selected = !showOnlineBezelTab,
                                modifier = Modifier.weight(1f),
                            ) { showOnlineBezelTab = false }
                            BezelSourceTabChip(
                                title = stringResource(R.string.bezel_tab_online),
                                selected = showOnlineBezelTab,
                                modifier = Modifier.weight(1f),
                            ) { showOnlineBezelTab = true }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.bezel_autofit_title), color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.bezel_autofit_sub), color = colors.text2, fontSize = 10.sp)
                                }
                                WatermelonSwitch(
                                    checked = profile.bezelAutoFitScreen,
                                    onCheckedChange = { saveProfile(profile.copy(bezelAutoFitScreen = it)) },
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.bezel_portrait_adapt_title), color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.bezel_portrait_adapt_sub), color = colors.text2, fontSize = 10.sp)
                                }
                                WatermelonSwitch(
                                    checked = profile.bezelPortraitAutoAdapt,
                                    onCheckedChange = { saveProfile(profile.copy(bezelPortraitAutoAdapt = it)) },
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stringResource(R.string.bezel_opacity_label), color = colors.text, fontSize = 12.5.sp)
                                Text("${(profile.bezelOpacity * 100f).roundToInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                            }
                            Slider(
                                value = profile.bezelOpacity.coerceIn(0.2f, 1.0f),
                                onValueChange = { saveProfile(profile.copy(bezelOpacity = it.coerceIn(0.2f, 1.0f))) },
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                            )
                        }

                        if (!showOnlineBezelTab) {
                            val isOff = profile.bezelId.isBlank()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isOff) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (isOff) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        saveProfile(profile.copy(bezelId = ""))
                                        onBezelChanged(activeTab, "")
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.bezel_off_name), color = if (isOff) colors.green else colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.bezel_off_desc), color = colors.text2, fontSize = 10.5.sp)
                                }
                                if (isOff) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                            }

                            bezels.chunked(2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                ) {
                                    pair.forEach { entry ->
                                        val selected = profile.bezelId == entry.id
                                        BezelThumbCard(
                                            entry = entry,
                                            selected = selected,
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            onClick = {
                                                saveProfile(profile.copy(bezelId = entry.id))
                                                onBezelChanged(activeTab, entry.id)
                                            },
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        } else {
                            onlineCatalog.forEach { item ->
                                val alreadyInstalled = bezels.any { it.id == item.id }
                                val isBusy = downloadingId == item.id
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (profile.bezelId == item.id) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (profile.bezelId == item.id) colors.green else colors.line, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isBusy) {
                                            if (alreadyInstalled) {
                                                saveProfile(profile.copy(bezelId = item.id))
                                                onBezelChanged(activeTab, item.id)
                                            } else {
                                                downloadingId = item.id
                                                scope.launch {
                                                    val dl = BezelRepository.downloadOnlineBezel(context, item)
                                                    downloadingId = null
                                                    if (dl != null) {
                                                        refreshTick++
                                                        saveProfile(profile.copy(bezelId = dl.id))
                                                        onBezelChanged(activeTab, dl.id)
                                                        Toast.makeText(context, context.getString(R.string.bezel_downloaded_fmt, dl.name), Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        Toast.makeText(context, context.getString(R.string.bezel_download_fail), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, color = colors.text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        val orientTag = if (item.portrait) stringResource(R.string.bezel_orient_portrait) else stringResource(R.string.bezel_orient_landscape)
                                        Text("${item.source} - $orientTag", color = colors.text2, fontSize = 10.sp, fontFamily = WatermelonMono)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    when {
                                        isBusy -> CircularProgressIndicator(color = colors.green, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        alreadyInstalled -> Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                        else -> Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
