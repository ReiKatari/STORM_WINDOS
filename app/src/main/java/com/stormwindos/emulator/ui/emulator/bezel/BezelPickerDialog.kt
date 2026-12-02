package com.stormwindos.emulator.ui.emulator.bezel

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class BezelCategoryTab(
    @StringRes val labelRes: Int,
    val systems: List<ConsoleSystem>,
) {
    DOS_PC(
        R.string.skin_category_ibm_pc,
        listOf(
            ConsoleSystem.MS_DOS,
            ConsoleSystem.IBM_PC,
            ConsoleSystem.IBM_PCJR,
            ConsoleSystem.TANDY_VIS,
            ConsoleSystem.FORTE_VFX1,
        ),
    ),
    MSX_FAMILY(
        R.string.windos_cat_msx_family,
        listOf(
            ConsoleSystem.MSX,
            ConsoleSystem.MSX2,
            ConsoleSystem.MSX2_PLUS,
            ConsoleSystem.MSX_TURBO_R,
        ),
    ),
    WORKSTATION(
        R.string.skin_category_workstation,
        listOf(
            ConsoleSystem.WINDOWS_3X,
            ConsoleSystem.WINDOWS_9X,
            ConsoleSystem.WINDOWS_NT,
            ConsoleSystem.WINDOWS_2000,
            ConsoleSystem.WINDOWS_XP,
            ConsoleSystem.IBM_OS2,
        ),
    ),
    SOVIET(
        R.string.skin_category_soviet,
        listOf(
            ConsoleSystem.ISKRA_1030,
            ConsoleSystem.POISK,
            ConsoleSystem.ELEKTRONIKA_MS1502,
        ),
    ),
    ZEMMIX_SVI(
        R.string.skin_category_zemmix_svi,
        listOf(
            ConsoleSystem.DAEWOO_ZEMMIX,
            ConsoleSystem.SPECTRAVIDEO_SV318,
            ConsoleSystem.SPECTRAVIDEO_SV328,
        ),
    );

    companion object {
        fun forSystem(system: ConsoleSystem): BezelCategoryTab =
            entries.firstOrNull { system in it.systems } ?: DOS_PC
    }
}

@Composable
fun BezelPickerDialog(
    initialSystem: ConsoleSystem,
    onBezelChanged: (ConsoleSystem, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeCategory by remember { mutableStateOf(BezelCategoryTab.forSystem(initialSystem)) }
    var activeSystem by remember { mutableStateOf(initialSystem) }
    var showOnlineTab by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var downloadingId by remember { mutableStateOf<String?>(null) }

    var profile by remember(activeSystem) { mutableStateOf(WindosPrefs.getOverlayProfile(activeSystem)) }
    var bezels by remember(activeSystem, refreshTick) { mutableStateOf<List<BezelEntry>>(emptyList()) }
    var onlineCatalog by remember(activeSystem) { mutableStateOf<List<OnlineBezelItemDto>>(emptyList()) }

    fun saveProfile(next: com.stormwindos.emulator.model.SystemOverlayProfile) {
        profile = next
        WindosPrefs.saveOverlayProfile(activeSystem, next)
    }

    LaunchedEffect(activeSystem, refreshTick) {
        withContext(Dispatchers.IO) {
            bezels = BezelRepository.listBezelsForSystem(context, activeSystem)
            onlineCatalog = BezelRepository.listOnlineCatalog(context, activeSystem)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(context, uri)?.name }.getOrNull()
                val imported = BezelRepository.importCustomBezel(context, uri, docName, activeSystem)
                if (imported != null) {
                    saveProfile(profile.copy(bezelId = imported.id))
                    onBezelChanged(activeSystem, imported.id)
                    refreshTick++
                    Toast.makeText(context, context.getString(R.string.bezel_imported_fmt, imported.name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.bezel_import_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 560.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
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
                        Icon(Icons.Filled.Image, contentDescription = null, tint = colors.green, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bezel_picker_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.bezel_picker_subtitle),
                            color = colors.text2,
                            fontSize = 11.sp,
                        )
                    }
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

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // System Category + Full Platform Selector
                    BezelCategoryTab.entries.chunked(2).forEach { catRow ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            catRow.forEach { cat ->
                                val selected = cat == activeCategory
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.green else colors.surface2)
                                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(8.dp))
                                        .clickable {
                                            activeCategory = cat
                                            if (activeSystem !in cat.systems) activeSystem = cat.systems.first()
                                        }
                                        .padding(vertical = 5.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(cat.labelRes),
                                        color = if (selected) Color(0xFF05060A) else colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (catRow.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    activeCategory.systems.chunked(2).forEach { rowSys ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            rowSys.forEach { sys ->
                                val selected = sys == activeSystem
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(8.dp))
                                        .clickable { activeSystem = sys }
                                        .padding(vertical = 5.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = sys.fullName,
                                        color = if (selected) colors.green else colors.text,
                                        fontFamily = WatermelonMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowSys.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    // Offline vs Online Catalog Switcher
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        BezelSourceTabChip(
                            title = stringResource(R.string.bezel_tab_local),
                            selected = !showOnlineTab,
                            modifier = Modifier.weight(1f),
                        ) { showOnlineTab = false }
                        BezelSourceTabChip(
                            title = stringResource(R.string.bezel_tab_online),
                            selected = showOnlineTab,
                            modifier = Modifier.weight(1f),
                        ) { showOnlineTab = true }
                    }

                    // Adaptation & Opacity Controls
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

                    if (!showOnlineTab) {
                        // OFF card (default state)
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
                                    onBezelChanged(activeSystem, "")
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.bezel_off_name), color = if (isOff) colors.green else colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.bezel_off_desc), color = colors.text2, fontSize = 10.5.sp)
                            }
                            if (isOff) Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        }

                        // System Bezel Cards Grid (2 per row with real artwork preview!)
                        bezels.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { entry ->
                                    val selected = profile.bezelId == entry.id
                                    BezelThumbCard(
                                        entry = entry,
                                        selected = selected,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            saveProfile(profile.copy(bezelId = entry.id))
                                            onBezelChanged(activeSystem, entry.id)
                                        },
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        // Online Community Bezels Catalog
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
                                            onBezelChanged(activeSystem, item.id)
                                        } else {
                                            downloadingId = item.id
                                            scope.launch {
                                                val dl = BezelRepository.downloadOnlineBezel(context, item)
                                                downloadingId = null
                                                if (dl != null) {
                                                    refreshTick++
                                                    saveProfile(profile.copy(bezelId = dl.id))
                                                    onBezelChanged(activeSystem, dl.id)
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

@Composable
private fun BezelSourceTabChip(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = if (selected) Color(0xFF05060A) else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BezelThumbCard(
    entry: BezelEntry,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var thumb by remember(entry.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.id) {
        thumb = withContext(Dispatchers.IO) {
            BezelRepository.loadThumbnail(context, entry)
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) colors.greenDim else colors.surface2)
            .border(1.2.dp, if (selected) colors.green else colors.line, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF0A0D14)),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = thumb
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = entry.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.green),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(13.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.name,
            color = if (selected) colors.green else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = entry.source + if (entry.hasPortraitAsset) " + Portrait" else "",
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
