package com.stormwindos.emulator.ui.sgw

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModFilter
import com.stormwindos.emulator.model.RomModTagExtractor
import com.stormwindos.emulator.sgw.SgwApiClient
import com.stormwindos.emulator.sgw.SgwCatalogSnapshot
import com.stormwindos.emulator.sgw.SgwDownloadProgress
import com.stormwindos.emulator.sgw.SgwEntryStatus
import com.stormwindos.emulator.sgw.SgwGameEntry
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwPlatform
import com.stormwindos.emulator.sgw.SgwReplaceResult
import com.stormwindos.emulator.sgw.SgwUpdateCandidate
import com.stormwindos.emulator.sgw.SgwUpdateReason
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.ui.common.StormBottomBackBar
import com.stormwindos.emulator.ui.common.StormBoxArtAspectRatio
import com.stormwindos.emulator.ui.common.StormColorPill
import com.stormwindos.emulator.ui.common.StormCoverModPill
import com.stormwindos.emulator.ui.common.StormCoverPlatformPill
import com.stormwindos.emulator.ui.common.StormDropdownOption
import com.stormwindos.emulator.ui.common.StormIconDropdown
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPillPalette
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.bouncingClickable
import com.stormwindos.emulator.ui.common.rememberStormPillPalette
import com.stormwindos.emulator.ui.common.sgwPlatformIconRes
import com.stormwindos.emulator.ui.common.sgwRegionIconRes
import com.stormwindos.emulator.ui.common.sgwSourceIconRes
import com.stormwindos.emulator.ui.common.stormHorizontalSafePadding
import com.stormwindos.emulator.ui.common.stormTopSystemBarPadding
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private sealed interface SgwStatusFilter {
    data object All : SgwStatusFilter
    data object StormTeam : SgwStatusFilter
    data object Translations : SgwStatusFilter
    data object Installed : SgwStatusFilter
    data class Team(val name: String) : SgwStatusFilter
}

private enum class SgwRegionFilter(val code: String?) {
    ALL(null),
    US("US"),
    EU("EU"),
    JP("JP"),
    WW("WW"),
    BR("BR"),
    KR("KR"),
    RU("RU"),
}

private enum class SgwSortMode(
    val labelRes: Int?,
    val fallbackEn: String,
    val fallbackRu: String,
) {
    NAME_ASC(R.string.sgw_sort_name_asc, "Name (A-Z)", "Название (А-Я)"),
    NAME_DESC(R.string.sgw_sort_name_desc, "Name (Z-A)", "Название (Я-А)"),
    TRANSLATIONS_FIRST(R.string.sgw_sort_translations_first, "Translations first", "Сначала переводы"),
    INSTALLED_FIRST(null, "Installed first", "Сначала установленные"),
    SIZE_DESC(R.string.sgw_sort_size_desc, "Size (largest)", "Размер (сначала большие)"),
    SIZE_ASC(null, "Size (smallest)", "Размер (сначала маленькие)");

    @Composable
    fun localizedLabel(): String {
        if (labelRes != null) return stringResource(labelRes)
        val lang = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (lang == "ru") fallbackRu else fallbackEn
    }
}

private data class SgwDisplayItem(
    val key: String,
    val entry: SgwGameEntry,
    val installStatus: SgwEntryStatus,
    val updateCandidate: SgwUpdateCandidate?,
    val modTags: List<String>,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StormGamesWorldScreen(
    snapshot: SgwCatalogSnapshot,
    isLoading: Boolean,
    selectedTab: SgwStoreTab,
    searchQuery: String,
    downloadProgress: SgwDownloadProgress?,
    isBusy: Boolean = downloadProgress != null,
    highlightedRomPath: String? = null,
    lastReplaceResult: SgwReplaceResult?,
    installedRoms: List<RomEntry> = emptyList(),
    installedMetaByPath: Map<String, SgwInstalledMeta> = emptyMap(),
    coverFilesByKey: Map<String, File?> = emptyMap(),
    onResolveCover: (SgwGameEntry) -> Unit = {},
    onBack: () -> Unit,
    onSelectTab: (SgwStoreTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onDownloadEntry: (SgwGameEntry) -> Unit,
    onUpdateRom: (SgwUpdateCandidate) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissResult: () -> Unit,
    tvBackgroundActive: Boolean = false,
) {
    val colors = watermelon
    val pills = rememberStormPillPalette()
    val context = LocalContext.current
    val sgwImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(SgwApiClient.imageHttpClient)
            .crossfade(true)
            .build()
    }

    var statusFilter by remember { mutableStateOf<SgwStatusFilter>(SgwStatusFilter.All) }
    var regionFilter by remember { mutableStateOf(SgwRegionFilter.ALL) }
    var modFilter by remember { mutableStateOf<RomModFilter>(RomModFilter.NONE) }
    var sortMode by remember { mutableStateOf(SgwSortMode.NAME_ASC) }
    var showSortDialog by remember { mutableStateOf(false) }
    var selectedItemKey by remember { mutableStateOf<String?>(null) }

    val refreshTransition = rememberInfiniteTransition(label = "sgw_refresh_spin")
    val refreshRotation by refreshTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sgw_refresh_rot",
    )

    val totalCatalogCount = snapshot.allMainGames.size
    val q = searchQuery.trim().lowercase(Locale.ROOT)

    val rawItemsForTab = remember(snapshot, selectedTab, installedRoms, installedMetaByPath) {
        when (selectedTab) {
            SgwStoreTab.UPDATES -> snapshot.updates
                .distinctBy { upd ->
                    val r = upd.remoteEntry
                    val tr = SgwVersionMatcher.isTranslatedCatalogEntry(r)
                    "${r.platform.name}|${if (r.id > 0) r.id else r.normalizedTitle}|$tr|${if (tr) r.translationReleaseId ?: 0 else 0}"
                }
                .map { upd ->
                    SgwDisplayItem(
                        key = "upd_${upd.remoteEntry.entryKey}",
                        entry = upd.remoteEntry,
                        installStatus = SgwEntryStatus.UPDATE_AVAILABLE,
                        updateCandidate = upd,
                        modTags = extractEntryModTags(upd.remoteEntry),
                    )
                }
            else -> {
                val list = when (selectedTab) {
                    SgwStoreTab.ALL -> snapshot.allMainGames
                    SgwStoreTab.TRANSLATIONS -> snapshot.translations
                    SgwStoreTab.UPDATES -> emptyList()
                    else -> selectedTab.toSgwPlatform()?.let { snapshot.gamesByPlatform[it].orEmpty() }.orEmpty()
                }
                list.map { entry ->
                    val upd = SgwVersionMatcher.findMatchingUpdate(entry, snapshot.updates)
                    val st = StormGamesWorldViewModel.evaluateEntryStatus(
                        entry = entry,
                        localRoms = installedRoms,
                        installedMeta = installedMetaByPath,
                        updates = snapshot.updates,
                    )
                    SgwDisplayItem(
                        key = entry.entryKey,
                        entry = entry,
                        installStatus = st,
                        updateCandidate = upd,
                        modTags = extractEntryModTags(entry),
                    )
                }
            }
        }
    }

    val (availableModOptions, totalModEntriesCount) = remember(rawItemsForTab) {
        val counts = LinkedHashMap<String, Int>()
        var total = 0
        for (item in rawItemsForTab) {
            if (item.modTags.isNotEmpty()) {
                total++
                for (tag in item.modTags) {
                    counts[tag] = (counts[tag] ?: 0) + 1
                }
            }
        }
        RomModTagExtractor.sortModFilterOptions(counts) to total
    }

    val filteredAndSortedItems = remember(rawItemsForTab, q, statusFilter, regionFilter, modFilter, sortMode) {
        val filtered = rawItemsForTab.filter { item ->
            val e = item.entry
            val queryOk = q.isBlank() ||
                e.title.lowercase(Locale.ROOT).contains(q) ||
                (e.translatorTeam?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (e.codeName?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                (e.serialId?.lowercase(Locale.ROOT)?.contains(q) == true) ||
                e.regions.any { it.lowercase(Locale.ROOT).contains(q) }
            if (!queryOk) return@filter false

            val statusOk = when (val flt = statusFilter) {
                SgwStatusFilter.All -> true
                SgwStatusFilter.StormTeam -> e.isStormTeam
                SgwStatusFilter.Translations -> e.hasTranslation
                SgwStatusFilter.Installed -> item.installStatus == SgwEntryStatus.INSTALLED ||
                    item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE
                is SgwStatusFilter.Team -> !e.isStormTeam &&
                    e.translatorTeam?.trim().equals(flt.name, ignoreCase = true)
            }
            if (!statusOk) return@filter false

            val regionOk = when (val targetReg = regionFilter.code) {
                null -> true
                else -> SgwVersionMatcher.normalizeRegions(e.regions).any { it.equals(targetReg, ignoreCase = true) }
            }
            if (!regionOk) return@filter false

            RomModTagExtractor.matchesModFilter(item.modTags, modFilter)
        }

        when (sortMode) {
            SgwSortMode.NAME_ASC -> filtered.sortedBy { it.entry.title.lowercase(Locale.ROOT) }
            SgwSortMode.NAME_DESC -> filtered.sortedByDescending { it.entry.title.lowercase(Locale.ROOT) }
            SgwSortMode.INSTALLED_FIRST -> filtered.sortedWith(
                compareBy<SgwDisplayItem> {
                    when (it.installStatus) {
                        SgwEntryStatus.UPDATE_AVAILABLE -> 0
                        SgwEntryStatus.INSTALLED -> 1
                        SgwEntryStatus.NOT_INSTALLED -> 2
                    }
                }.thenBy { it.entry.title.lowercase(Locale.ROOT) }
            )
            SgwSortMode.TRANSLATIONS_FIRST -> filtered.sortedWith(
                compareByDescending<SgwDisplayItem> { it.entry.isStormTeam }
                    .thenByDescending { it.entry.hasTranslation }
                    .thenBy { it.entry.title.lowercase(Locale.ROOT) }
            )
            SgwSortMode.SIZE_DESC -> filtered.sortedWith(
                compareByDescending<SgwDisplayItem> { it.entry.fileSizeBytes }
                    .thenBy { it.entry.title.lowercase(Locale.ROOT) }
            )
            SgwSortMode.SIZE_ASC -> filtered.sortedWith(
                compareBy<SgwDisplayItem> {
                    if (it.entry.fileSizeBytes > 0L) it.entry.fileSizeBytes else Long.MAX_VALUE
                }.thenBy { it.entry.title.lowercase(Locale.ROOT) }
            )
        }
    }

    val selectedItem = remember(filteredAndSortedItems, selectedItemKey) {
        filteredAndSortedItems.firstOrNull { it.key == selectedItemKey }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(selectedTab, highlightedRomPath, filteredAndSortedItems) {
        if (selectedTab == SgwStoreTab.UPDATES && !highlightedRomPath.isNullOrBlank()) {
            val idx = filteredAndSortedItems.indexOfFirst { it.updateCandidate?.localRom?.path == highlightedRomPath }
            if (idx >= 0) {
                selectedItemKey = filteredAndSortedItems[idx].key
                listState.animateScrollToItem(idx)
            }
        }
    }

    val hasActiveFilter = statusFilter != SgwStatusFilter.All ||
        regionFilter != SgwRegionFilter.ALL ||
        modFilter != RomModFilter.NONE ||
        searchQuery.isNotBlank() ||
        sortMode != SgwSortMode.NAME_ASC

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (tvBackgroundActive) colors.bg.copy(alpha = 0.68f) else colors.bg),
    ) {
        // 1. Top Header Bar (100% STORM DS Watermelon style)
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
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sgw_store_title),
                        color = colors.text,
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitleText = when {
                        downloadProgress != null -> {
                            val pct = if (downloadProgress.totalBytes > 0L) {
                                ((downloadProgress.bytesDownloaded * 100L) / downloadProgress.totalBytes)
                                    .toInt().coerceIn(0, 100)
                            } else null
                            val opLabel = if (downloadProgress.isReplacing) {
                                stringResource(R.string.sgw_updating_migrating_status)
                            } else {
                                stringResource(R.string.sgw_downloading_status)
                            }
                            if (pct != null) "$opLabel: $pct% (${downloadProgress.fileName})"
                            else "$opLabel: ${downloadProgress.fileName}"
                        }
                        totalCatalogCount > 0 -> {
                            val activeLabel = when {
                                selectedTab == SgwStoreTab.ALL -> "${stringResource(R.string.sgw_filter_all)}: $totalCatalogCount"
                                selectedTab == SgwStoreTab.UPDATES -> stringResource(R.string.sgw_tab_updates, snapshot.updates.size)
                                selectedTab.toSgwPlatform() != null -> {
                                    val plat = selectedTab.toSgwPlatform()!!
                                    "${plat.label}: ${snapshot.gamesByPlatform[plat].orEmpty().size}"
                                }
                                else -> "${stringResource(R.string.sgw_tab_translations)}: ${snapshot.translations.size}"
                            }
                            if (selectedTab == SgwStoreTab.ALL) {
                                "$activeLabel - ${stringResource(R.string.sgw_tab_translations)}: ${snapshot.translations.size}"
                            } else {
                                "$totalCatalogCount - $activeLabel"
                            }
                        }
                        else -> stringResource(R.string.sgw_store_subtitle)
                    }
                    Text(
                        text = subtitleText,
                        color = if (downloadProgress != null) colors.green else colors.text2,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .bouncingClickable(enabled = !isLoading, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.retry),
                        tint = if (isLoading) colors.green else colors.text,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { rotationZ = if (isLoading) refreshRotation else 0f },
                    )
                }
            }
            WatermelonRowSeparator()
        }

        // 2. Main Interactive Area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .stormHorizontalSafePadding(),
        ) {
            // Search Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.sgw_search_hint),
                            color = colors.text3,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = colors.text3,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onSearchChange("") },
                    )
                }
            }

            // Platform Dropdown (All + ALL 10 supported systems with bespoke left icons) + Translations + Updates
            val tabs = listOf(
                StormDropdownOption(
                    value = SgwStoreTab.ALL,
                    label = stringResource(R.string.sgw_filter_all),
                    iconRes = sgwPlatformIconRes(null),
                    badgeText = "$totalCatalogCount",
                ),
            ) + SgwStoreTab.entries.mapNotNull { tab ->
                tab.toSgwPlatform()?.let { plat ->
                    StormDropdownOption(
                        value = tab,
                        label = plat.label,
                        iconRes = sgwPlatformIconRes(plat),
                        badgeText = "${snapshot.gamesByPlatform[plat].orEmpty().size}",
                        accentColor = Color(plat.toConsoleSystem().accentHex),
                    )
                }
            } + listOf(
                StormDropdownOption(
                    value = SgwStoreTab.TRANSLATIONS,
                    label = stringResource(R.string.sgw_tab_translations),
                    iconRes = R.drawable.ic_cat_translations,
                    badgeText = "${snapshot.translations.size}",
                ),
                StormDropdownOption(
                    value = SgwStoreTab.UPDATES,
                    label = stringResource(R.string.sgw_tab_updates, snapshot.updates.size),
                    iconRes = R.drawable.ic_cat_all_games,
                    badgeText = "${snapshot.updates.size}",
                ),
            )
            StormIconDropdown(
                selectedValue = selectedTab,
                options = tabs,
                onSelect = { tab ->
                    selectedItemKey = null
                    modFilter = RomModFilter.NONE
                    onSelectTab(tab)
                },
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )

            // Status/Team, Region & MOD Filter Dropdowns (Rule 25 bespoke icons)
            val otherTeams = remember(rawItemsForTab) {
                rawItemsForTab
                    .mapNotNull { item ->
                        val team = item.entry.translatorTeam?.trim()
                        if (!item.entry.isStormTeam && !team.isNullOrBlank()) team else null
                    }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .sortedBy { it.lowercase(Locale.ROOT) }
            }
            val statusOptions = listOf(
                StormDropdownOption<SgwStatusFilter>(
                    value = SgwStatusFilter.All,
                    label = stringResource(R.string.sgw_filter_all),
                    iconRes = sgwSourceIconRes("ALL"),
                ),
                StormDropdownOption<SgwStatusFilter>(
                    value = SgwStatusFilter.StormTeam,
                    label = "STORM TEAM",
                    iconRes = sgwSourceIconRes("STORM_TEAM"),
                ),
                StormDropdownOption<SgwStatusFilter>(
                    value = SgwStatusFilter.Translations,
                    label = stringResource(R.string.sgw_filter_translations),
                    iconRes = sgwSourceIconRes("TRANSLATIONS"),
                ),
                StormDropdownOption<SgwStatusFilter>(
                    value = SgwStatusFilter.Installed,
                    label = stringResource(R.string.sgw_filter_installed),
                    iconRes = sgwSourceIconRes("INSTALLED"),
                ),
            ) + otherTeams.map { teamName ->
                StormDropdownOption<SgwStatusFilter>(
                    value = SgwStatusFilter.Team(teamName),
                    label = teamName,
                    iconRes = sgwSourceIconRes(teamName),
                )
            }
            val regionOptions = SgwRegionFilter.entries.map { reg ->
                val label = when (reg) {
                    SgwRegionFilter.ALL -> stringResource(R.string.sgw_filter_region_all)
                    SgwRegionFilter.US -> "USA"
                    SgwRegionFilter.EU -> "EUR"
                    SgwRegionFilter.JP -> "JPN"
                    SgwRegionFilter.WW -> "WW"
                    SgwRegionFilter.BR -> "BRA"
                    SgwRegionFilter.KR -> "KOR"
                    SgwRegionFilter.RU -> "RUS"
                }
                StormDropdownOption(
                    value = reg,
                    label = label,
                    iconRes = sgwRegionIconRes(reg.code),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StormIconDropdown(
                    selectedValue = statusFilter,
                    options = statusOptions,
                    onSelect = { statusFilter = it },
                    compact = true,
                    modifier = Modifier.weight(1.3f),
                )
                StormIconDropdown(
                    selectedValue = regionFilter,
                    options = regionOptions,
                    onSelect = { regionFilter = it },
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
                if (availableModOptions.isNotEmpty()) {
                    val allModsLabel = stringResource(R.string.rom_filter_mods_all)
                    val modDropdownOptions: List<StormDropdownOption<RomModFilter>> = listOf<StormDropdownOption<RomModFilter>>(
                        StormDropdownOption(value = RomModFilter.NONE, label = stringResource(R.string.rom_filter_all)),
                        StormDropdownOption(value = RomModFilter.ANY_MOD, label = "$allModsLabel ($totalModEntriesCount)"),
                    ) + availableModOptions.map { option ->
                        StormDropdownOption<RomModFilter>(
                            value = RomModFilter.SPECIFIC(option.tag),
                            label = "${option.tag} (${option.count})",
                        )
                    }
                    StormIconDropdown(
                        selectedValue = modFilter,
                        options = modDropdownOptions,
                        onSelect = { modFilter = it },
                        compact = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Active Download Progress Card
            AnimatedVisibility(visible = downloadProgress != null) {
                downloadProgress?.let { dl ->
                    SgwGlobalDownloadBar(
                        downloadProgress = dl,
                        onCancelDownload = onCancelDownload,
                    )
                }
            }

            // Result Feedback Banner
            AnimatedVisibility(visible = lastReplaceResult != null) {
                lastReplaceResult?.let { res ->
                    val bgColor = if (res.success) colors.greenDim else colors.surface2
                    val borderColor = if (res.success) colors.green else colors.red
                    val message = if (res.success) {
                        stringResource(
                            R.string.sgw_operation_success,
                            res.newFileName ?: "ROM",
                            0,
                            0,
                        )
                    } else {
                        stringResource(
                            R.string.sgw_operation_failed,
                            res.errorMessage ?: stringResource(R.string.sgw_http_status_fmt, res.httpStatusCode ?: 0),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = message,
                            color = colors.text,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = colors.text2,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(onClick = onDismissResult),
                        )
                    }
                }
            }

            // 3. Content Area: Responsive Master-Detail
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    isLoading && totalCatalogCount == 0 && snapshot.translations.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = colors.green)
                        }
                    }
                    !snapshot.errorMessage.isNullOrBlank() && totalCatalogCount == 0 && snapshot.translations.isEmpty() -> {
                        SgwEmptyState(
                            text = snapshot.errorMessage.orEmpty(),
                            showRetry = true,
                            onRetry = onRefresh,
                        )
                    }
                    filteredAndSortedItems.isEmpty() -> {
                        val emptyText = if (selectedTab == SgwStoreTab.UPDATES && !hasActiveFilter) {
                            stringResource(R.string.sgw_no_updates_found)
                        } else {
                            stringResource(R.string.sgw_empty_catalog)
                        }
                        SgwEmptyState(
                            text = emptyText,
                            showRetry = selectedTab != SgwStoreTab.UPDATES,
                            onRetry = onRefresh,
                        )
                    }
                    else -> {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isSplitLandscape = maxWidth >= 680.dp
                            if (isSplitLandscape) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .weight(0.56f)
                                            .fillMaxHeight(),
                                        contentPadding = PaddingValues(bottom = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(filteredAndSortedItems, key = { it.key }) { item ->
                                            val isHighlighted = !highlightedRomPath.isNullOrBlank() &&
                                                item.updateCandidate?.localRom?.path == highlightedRomPath
                                            SgwGameCard(
                                                entry = item.entry,
                                                modTags = item.modTags,
                                                installStatus = item.installStatus,
                                                updateCandidate = item.updateCandidate,
                                                isSelected = selectedItemKey == item.key,
                                                highlighted = isHighlighted,
                                                downloadingThis = downloadProgress?.entryKey == item.entry.entryKey,
                                                busy = isBusy,
                                                pills = pills,
                                                imageLoader = sgwImageLoader,
                                                coverFile = coverFilesByKey[item.entry.entryKey],
                                                onResolveCover = { onResolveCover(item.entry) },
                                                onSelect = { selectedItemKey = item.key },
                                                onActionClick = {
                                                    if (item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE) {
                                                        item.updateCandidate?.let(onUpdateRom)
                                                    } else if (item.installStatus == SgwEntryStatus.NOT_INSTALLED) {
                                                        onDownloadEntry(item.entry)
                                                    }
                                                },
                                            )
                                        }
                                    }

                                    if (selectedItem != null) {
                                        SgwSelectedDetailsCard(
                                            item = selectedItem,
                                            isBusy = isBusy,
                                            downloadProgress = downloadProgress,
                                            pills = pills,
                                            imageLoader = sgwImageLoader,
                                            coverFile = coverFilesByKey[selectedItem.entry.entryKey],
                                            onResolveCover = { onResolveCover(selectedItem.entry) },
                                            showCloseButton = false,
                                            onClose = { selectedItemKey = null },
                                            onDownloadEntry = onDownloadEntry,
                                            onUpdateRom = onUpdateRom,
                                            onCancelDownload = onCancelDownload,
                                            modifier = Modifier
                                                .weight(0.44f)
                                                .fillMaxHeight()
                                                .padding(bottom = 10.dp),
                                        )
                                    } else {
                                        SgwDetailsPlaceholderCard(
                                            modifier = Modifier
                                                .weight(0.44f)
                                                .fillMaxHeight()
                                                .padding(bottom = 10.dp),
                                        )
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    AnimatedVisibility(visible = selectedItem != null) {
                                        selectedItem?.let { sel ->
                                            SgwSelectedDetailsCard(
                                                item = sel,
                                                isBusy = isBusy,
                                                downloadProgress = downloadProgress,
                                                pills = pills,
                                                imageLoader = sgwImageLoader,
                                                coverFile = coverFilesByKey[sel.entry.entryKey],
                                                onResolveCover = { onResolveCover(sel.entry) },
                                                showCloseButton = true,
                                                onClose = { selectedItemKey = null },
                                                onDownloadEntry = onDownloadEntry,
                                                onUpdateRom = onUpdateRom,
                                                onCancelDownload = onCancelDownload,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                                    .heightIn(max = 310.dp),
                                            )
                                        }
                                    }

                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(filteredAndSortedItems, key = { it.key }) { item ->
                                            val isHighlighted = !highlightedRomPath.isNullOrBlank() &&
                                                item.updateCandidate?.localRom?.path == highlightedRomPath
                                            SgwGameCard(
                                                entry = item.entry,
                                                modTags = item.modTags,
                                                installStatus = item.installStatus,
                                                updateCandidate = item.updateCandidate,
                                                isSelected = selectedItemKey == item.key,
                                                highlighted = isHighlighted,
                                                downloadingThis = downloadProgress?.entryKey == item.entry.entryKey,
                                                busy = isBusy,
                                                pills = pills,
                                                imageLoader = sgwImageLoader,
                                                coverFile = coverFilesByKey[item.entry.entryKey],
                                                onResolveCover = { onResolveCover(item.entry) },
                                                onSelect = {
                                                    selectedItemKey = if (selectedItemKey == item.key) null else item.key
                                                },
                                                onActionClick = {
                                                    if (item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE) {
                                                        item.updateCandidate?.let(onUpdateRom)
                                                    } else if (item.installStatus == SgwEntryStatus.NOT_INSTALLED) {
                                                        onDownloadEntry(item.entry)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Bottom Sort & Count Bar + UnifiedBackButton Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface),
        ) {
            WatermelonRowSeparator()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .stormHorizontalSafePadding()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable { showSortDialog = true }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = sortMode.localizedLabel(),
                        color = colors.green,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                if (hasActiveFilter) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                statusFilter = SgwStatusFilter.All
                                regionFilter = SgwRegionFilter.ALL
                                modFilter = RomModFilter.NONE
                                sortMode = SgwSortMode.NAME_ASC
                                onSearchChange("")
                            }
                            .padding(horizontal = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sgw_reset_filters),
                            color = colors.text2,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Text(
                    text = stringResource(
                        R.string.sgw_shown_count_fmt,
                        filteredAndSortedItems.size,
                        rawItemsForTab.size,
                    ),
                    color = colors.text2,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            StormBottomBackBar(
                onBack = onBack,
                backgroundColor = colors.bg,
                showDivider = true,
                applyNavigationBarPadding = true,
            )
        }
    }

    if (showSortDialog) {
        StormModalDialog(
            onDismissRequest = { showSortDialog = false },
            showBottomBackButton = true,
            maxWidth = 380.dp,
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
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.sgw_sort_title),
                        color = colors.text,
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    SgwSortMode.entries.forEach { mode ->
                        val selected = mode == sortMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.greenDim else colors.surface2)
                                .border(
                                    1.dp,
                                    if (selected) colors.green else colors.line,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    sortMode = mode
                                    showSortDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = mode.localizedLabel(),
                                color = if (selected) colors.green else colors.text,
                                fontFamily = Manrope,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SgwGameCard(
    entry: SgwGameEntry,
    modTags: List<String>,
    installStatus: SgwEntryStatus,
    updateCandidate: SgwUpdateCandidate?,
    isSelected: Boolean,
    highlighted: Boolean,
    downloadingThis: Boolean,
    busy: Boolean,
    pills: StormPillPalette,
    imageLoader: ImageLoader,
    coverFile: File?,
    onResolveCover: () -> Unit,
    onSelect: () -> Unit,
    onActionClick: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current

    val cleanVersion = SgwVersionMatcher.stripVersionPrefix(entry.version).ifBlank { "1.0" }
    val cleanTransVer = entry.translationVersion?.let(SgwVersionMatcher::stripVersionPrefix).orEmpty()
    val localVerClean = updateCandidate?.localVersion?.let(SgwVersionMatcher::stripVersionPrefix)?.ifBlank { null }
    val remoteVerClean = SgwVersionMatcher.effectiveVersion(entry).ifBlank { "1.0" }

    val borderWidth = if (isSelected || highlighted) 1.7.dp else 1.dp
    val borderColor = when {
        isSelected || highlighted -> colors.green
        installStatus == SgwEntryStatus.UPDATE_AVAILABLE -> colors.green.copy(alpha = 0.65f)
        else -> colors.line
    }

    val (platFullName, platAccent) = platformFullBadge(entry.platform)
    val primaryMod = modTags.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) colors.greenDim else colors.surface)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable { onSelect() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(StormBoxArtAspectRatio),
        ) {
            SgwEntryCoverBox(
                entry = entry,
                imageLoader = imageLoader,
                coverFile = coverFile,
                onResolveCover = onResolveCover,
                isUpdate = installStatus == SgwEntryStatus.UPDATE_AVAILABLE,
                modifier = Modifier.fillMaxSize(),
            )
            if (primaryMod != null) {
                StormCoverModPill(
                    text = primaryMod,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp),
                )
            }
        }

        Spacer(Modifier.width(11.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = entry.title,
                color = colors.text,
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 16.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SgwPlatformPillWithIcon(
                    platform = entry.platform,
                    text = platFullName,
                    bg = platAccent.copy(alpha = 0.22f),
                    textColor = platAccent,
                )
                val versionBadgeText = if (updateCandidate != null && !localVerClean.isNullOrBlank()) {
                    "$localVerClean -> $remoteVerClean"
                } else {
                    cleanVersion
                }
                StormColorPill(
                    text = versionBadgeText,
                    bg = pills.cyanBg,
                    textColor = pills.cyanText,
                    fontSize = 9.5.sp,
                    mono = true,
                )

                if (entry.hasRetroAchievements) {
                    StormColorPill(
                        text = "RA",
                        bg = Color(0x33F59E0B),
                        textColor = Color(0xFFFBBF24),
                        fontSize = 9.5.sp,
                        mono = true,
                    )
                }

                if (cleanTransVer.isNotBlank()) {
                    StormColorPill(
                        text = stringResource(R.string.sgw_translation_ver_short, cleanTransVer),
                        bg = pills.purpleBg,
                        textColor = pills.purpleText,
                        fontSize = 9.5.sp,
                    )
                } else if (!entry.codeName.isNullOrBlank()) {
                    StormColorPill(
                        text = entry.codeName.orEmpty(),
                        bg = pills.purpleBg,
                        textColor = pills.purpleText,
                        fontSize = 9.5.sp,
                        mono = true,
                    )
                }

                if (entry.fileSizeBytes > 0L) {
                    StormColorPill(
                        text = Formatter.formatShortFileSize(context, entry.fileSizeBytes),
                        bg = pills.amberBg,
                        textColor = pills.amberText,
                        fontSize = 9.5.sp,
                    )
                }
            }

            val hasRow2 = entry.regions.isNotEmpty() ||
                !entry.translatorTeam.isNullOrBlank() ||
                !entry.translationType.isNullOrBlank() ||
                entry.translationProgress != null

            if (hasRow2) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (entry.regions.isNotEmpty()) {
                        StormColorPill(
                            text = entry.regions.map { canonicalRegionCode(it) }.joinToString(", "),
                            bg = pills.blueBg,
                            textColor = pills.blueText,
                            fontSize = 9.5.sp,
                        )
                    }
                    if (!entry.translatorTeam.isNullOrBlank()) {
                        StormColorPill(
                            text = entry.translatorTeam.orEmpty(),
                            bg = pills.emeraldBg,
                            textColor = if (entry.isStormTeam) pills.stormTeamText else pills.emeraldText,
                            fontSize = 9.5.sp,
                        )
                    }
                    val typePart = entry.translationType?.takeIf { it.isNotBlank() }?.let { formatTranslationType(it) }
                    val progPart = entry.translationProgress?.let { "$it%" }
                    val typeProgText = listOfNotNull(typePart, progPart).joinToString(" ")
                    if (typeProgText.isNotBlank()) {
                        StormColorPill(
                            text = typeProgText,
                            bg = pills.purpleBg,
                            textColor = pills.purpleText,
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }

            if (updateCandidate != null) {
                val reasonText = when (updateCandidate.updateReason) {
                    SgwUpdateReason.RUSSIAN_TRANSLATION_AVAILABLE -> stringResource(R.string.sgw_reason_rus_available)
                    SgwUpdateReason.TRANSLATION_UPDATE -> stringResource(R.string.sgw_reason_trans_update)
                    SgwUpdateReason.NEWER_VERSION -> stringResource(R.string.sgw_reason_new_version)
                }
                Text(
                    text = reasonText,
                    color = pills.emeraldText,
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val serialLine = listOfNotNull(
                entry.serialId?.takeIf { it.isNotBlank() },
                entry.codeName?.takeIf { it.isNotBlank() && it != entry.serialId },
            ).distinct().joinToString(" | ")
            if (serialLine.isNotBlank()) {
                Text(
                    text = serialLine,
                    color = colors.text3,
                    fontFamily = WatermelonMono,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        when {
            downloadingThis -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(pills.amberBg)
                        .border(1.dp, pills.amberText.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_downloading_short),
                        color = pills.amberText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
            installStatus == SgwEntryStatus.UPDATE_AVAILABLE -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (busy) colors.surface3 else colors.green)
                        .bouncingClickable(enabled = !busy, onClick = onActionClick)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_update_replace_action),
                        color = Color(0xFF07131A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
            installStatus == SgwEntryStatus.INSTALLED -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(pills.emeraldBg)
                        .border(1.dp, pills.emeraldText.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_status_installed),
                        color = pills.emeraldText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (busy) colors.surface3 else colors.red)
                        .bouncingClickable(enabled = !busy, onClick = onActionClick)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_download_action),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SgwSelectedDetailsCard(
    item: SgwDisplayItem,
    isBusy: Boolean,
    downloadProgress: SgwDownloadProgress?,
    pills: StormPillPalette,
    imageLoader: ImageLoader,
    coverFile: File?,
    onResolveCover: () -> Unit,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onDownloadEntry: (SgwGameEntry) -> Unit,
    onUpdateRom: (SgwUpdateCandidate) -> Unit,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val entry = item.entry
    val scrollState = rememberScrollState()

    var copiedId by remember(entry.id, entry.serialId) { mutableStateOf(false) }
    LaunchedEffect(copiedId) {
        if (copiedId) {
            delay(1600L)
            copiedId = false
        }
    }

    val cleanVersion = SgwVersionMatcher.stripVersionPrefix(entry.version).ifBlank { "1.0" }
    val cleanTransVer = entry.translationVersion?.let(SgwVersionMatcher::stripVersionPrefix).orEmpty()
    val copyTarget = entry.serialId?.takeIf { it.isNotBlank() }
        ?: entry.codeName?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.5.dp, colors.green, RoundedCornerShape(12.dp))
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(StormBoxArtAspectRatio),
            ) {
                SgwEntryCoverBox(
                    entry = entry,
                    imageLoader = imageLoader,
                    coverFile = coverFile,
                    onResolveCover = onResolveCover,
                    isUpdate = item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = entry.title,
                        color = colors.text,
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showCloseButton) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = colors.text3,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onClose() },
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StormColorPill(
                        text = "${stringResource(R.string.sgw_meta_version)}: $cleanVersion",
                        bg = pills.cyanBg,
                        textColor = pills.cyanText,
                        fontSize = 10.sp,
                    )
                    if (!entry.codeName.isNullOrBlank()) {
                        StormColorPill(
                            text = entry.codeName.orEmpty(),
                            bg = pills.purpleBg,
                            textColor = pills.purpleText,
                            fontSize = 10.sp,
                            mono = true,
                        )
                    }
                    if (entry.fileSizeBytes > 0L) {
                        StormColorPill(
                            text = Formatter.formatShortFileSize(context, entry.fileSizeBytes),
                            bg = pills.amberBg,
                            textColor = pills.amberText,
                            fontSize = 10.sp,
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (entry.regions.isNotEmpty()) {
                        StormColorPill(
                            text = entry.regions.map { canonicalRegionCode(it) }.joinToString(", "),
                            bg = pills.blueBg,
                            textColor = pills.blueText,
                            fontSize = 10.sp,
                        )
                    }
                    if (!entry.translatorTeam.isNullOrBlank()) {
                        val trProgress = entry.translationProgress?.let { " $it%" }.orEmpty()
                        StormColorPill(
                            text = "${entry.translatorTeam}$trProgress",
                            bg = pills.emeraldBg,
                            textColor = if (entry.isStormTeam) pills.stormTeamText else pills.emeraldText,
                            fontSize = 10.sp,
                        )
                    }
                    if (cleanTransVer.isNotBlank() || !entry.translationType.isNullOrBlank()) {
                        val typeStr = entry.translationType?.takeIf { it.isNotBlank() }?.let { formatTranslationType(it) }
                        val label = listOfNotNull(
                            cleanTransVer.takeIf { it.isNotBlank() }?.let { stringResource(R.string.sgw_translation_ver_short, it) },
                            typeStr,
                        ).joinToString(" ")
                        if (label.isNotBlank()) {
                            StormColorPill(
                                text = label,
                                bg = pills.purpleBg,
                                textColor = pills.purpleText,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val sysAccent = Color(entry.platform.toConsoleSystem().accentHex)
                    SgwPlatformPillWithIcon(
                        platform = entry.platform,
                        text = entry.platform.label,
                        bg = sysAccent.copy(alpha = 0.18f),
                        textColor = sysAccent,
                    )
                    if (copyTarget != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.surface2)
                                .border(0.8.dp, colors.line, RoundedCornerShape(5.dp))
                                .clickable {
                                    clipboard.setText(AnnotatedString(copyTarget))
                                    copiedId = true
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "ID: $copyTarget",
                                color = pills.blueText,
                                fontFamily = WatermelonMono,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Icon(
                                imageVector = if (copiedId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.sgw_copy_id),
                                tint = if (copiedId) pills.emeraldText else colors.text3,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = stringResource(if (copiedId) R.string.sgw_copied else R.string.sgw_copy_id),
                                color = if (copiedId) pills.emeraldText else colors.text2,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        item.updateCandidate?.let { upd ->
            val localVer = upd.localVersion?.let(SgwVersionMatcher::stripVersionPrefix)?.ifBlank { null } ?: "1.0"
            val remoteVer = SgwVersionMatcher.effectiveVersion(entry).ifBlank { "1.0" }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(pills.emeraldBg)
                    .border(0.8.dp, pills.emeraldText.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "$localVer -> $remoteVer",
                    color = pills.emeraldText,
                    fontFamily = WatermelonMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Text(
                    text = stringResource(R.string.sgw_save_preserve_hint),
                    color = colors.text2,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                )
            }
        }

        val notes = entry.translationNotes?.trim().orEmpty()
        if (notes.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.sgw_details_description_title),
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                )
                Text(
                    text = notes,
                    color = colors.text2,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }

        val isDownloadingThis = downloadProgress != null && downloadProgress.entryKey == entry.entryKey
        if (isDownloadingThis && downloadProgress != null) {
            SgwInlineDownloadProgress(
                downloadProgress = downloadProgress,
                onCancelDownload = onCancelDownload,
            )
        } else {
            when (item.installStatus) {
                SgwEntryStatus.UPDATE_AVAILABLE -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isBusy) colors.surface3 else colors.green)
                            .bouncingClickable(enabled = !isBusy) {
                                item.updateCandidate?.let(onUpdateRom)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sgw_update_replace_action),
                            color = Color(0xFF07131A),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
                SgwEntryStatus.INSTALLED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pills.emeraldBg)
                            .border(1.dp, pills.emeraldText.copy(alpha = 0.65f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sgw_status_installed),
                            color = pills.emeraldText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
                SgwEntryStatus.NOT_INSTALLED -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isBusy) colors.surface3 else colors.red)
                            .bouncingClickable(enabled = !isBusy) {
                                onDownloadEntry(entry)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sgw_download_action),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SgwDetailsPlaceholderCard(modifier: Modifier = Modifier) {
    val colors = watermelon
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = null,
            tint = colors.green.copy(alpha = 0.7f),
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.sgw_select_game_hint),
            color = colors.text2,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SgwPlatformPillWithIcon(
    platform: SgwPlatform,
    text: String,
    bg: Color,
    textColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Image(
            painter = painterResource(sgwPlatformIconRes(platform)),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            color = textColor,
            fontFamily = Manrope,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SgwFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.greenDim else colors.surface2)
            .border(
                1.dp,
                if (selected) colors.green else colors.line,
                RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.green else colors.text2,
            fontFamily = Manrope,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun SgwGlobalDownloadBar(
    downloadProgress: SgwDownloadProgress,
    onCancelDownload: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val dlStr = Formatter.formatShortFileSize(context, downloadProgress.bytesDownloaded)
    val totStr = if (downloadProgress.totalBytes > 0L) {
        " / ${Formatter.formatShortFileSize(context, downloadProgress.totalBytes)}"
    } else ""
    val frac = if (downloadProgress.totalBytes > 0L) {
        (downloadProgress.bytesDownloaded.toFloat() / downloadProgress.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else null
    val statusText = if (downloadProgress.isReplacing) {
        stringResource(R.string.sgw_updating_migrating_status)
    } else {
        stringResource(R.string.sgw_downloading_status)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.green, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$statusText: ${downloadProgress.fileName}",
                color = colors.text,
                fontFamily = Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(android.R.string.cancel),
                color = colors.red,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                modifier = Modifier.clickable(onClick = onCancelDownload),
            )
        }
        if (frac != null) {
            LinearProgressIndicator(
                progress = frac,
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        } else {
            LinearProgressIndicator(
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
        Text(
            text = "$dlStr$totStr",
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 10.5.sp,
        )
    }
}

@Composable
private fun SgwInlineDownloadProgress(
    downloadProgress: SgwDownloadProgress,
    onCancelDownload: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val dlStr = Formatter.formatShortFileSize(context, downloadProgress.bytesDownloaded)
    val totStr = if (downloadProgress.totalBytes > 0L) {
        " / ${Formatter.formatShortFileSize(context, downloadProgress.totalBytes)}"
    } else ""
    val frac = if (downloadProgress.totalBytes > 0L) {
        (downloadProgress.bytesDownloaded.toFloat() / downloadProgress.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else null
    val statusText = if (downloadProgress.isReplacing) {
        stringResource(R.string.sgw_updating_migrating_status)
    } else {
        stringResource(R.string.sgw_downloading_status)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.green, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$statusText ($dlStr$totStr)",
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(android.R.string.cancel),
                color = colors.red,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                modifier = Modifier.clickable(onClick = onCancelDownload),
            )
        }
        if (frac != null) {
            LinearProgressIndicator(
                progress = frac,
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        } else {
            LinearProgressIndicator(
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun SgwEntryCoverBox(
    entry: SgwGameEntry,
    imageLoader: ImageLoader,
    coverFile: File?,
    onResolveCover: () -> Unit,
    isUpdate: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val remoteUrl = entry.coverUrl?.takeIf { it.isNotBlank() }
    var remoteFailed by remember(entry.entryKey, remoteUrl) { mutableStateOf(false) }

    LaunchedEffect(entry.entryKey, remoteUrl, remoteFailed) {
        if (remoteUrl == null || remoteFailed) {
            onResolveCover()
        }
    }

    val modelData: Any? = when {
        coverFile != null && coverFile.exists() && coverFile.length() > 128L -> coverFile
        remoteUrl != null && !remoteFailed -> remoteUrl
        else -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .allowHardware(false)
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                onError = {
                    if (modelData == remoteUrl && !remoteFailed) {
                        remoteFailed = true
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val fallbackIcon = when {
                isUpdate -> Icons.Filled.SystemUpdateAlt
                entry.hasTranslation -> Icons.Filled.Translate
                else -> Icons.Filled.CloudDownload
            }
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = if (isUpdate || entry.isStormTeam) colors.green else colors.text3,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun SgwEmptyState(
    text: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = null,
            tint = colors.text3,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = text,
            color = colors.text2,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
        )
        if (showRetry) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    color = colors.green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

private fun platformFullBadge(platform: SgwPlatform): Pair<String, Color> {
    val sys = platform.toConsoleSystem()
    return sys.fullName to Color(sys.accentHex).copy(alpha = 0.90f)
}

private fun extractEntryModTags(entry: SgwGameEntry): List<String> {
    val fromNames = RomModTagExtractor.extractModTags(entry.fileName, entry.title)
    if (fromNames.isNotEmpty()) return fromNames
    if (entry.hasTranslation || entry.isStormTeam) {
        return listOf(if (entry.isStormTeam) "MOD - RUS" else "RUS")
    }
    return emptyList()
}

private fun canonicalRegionCode(raw: String): String {
    return when (raw.trim().uppercase(Locale.ROOT)) {
        "US", "USA" -> "USA"
        "EU", "EUR", "EUROPE" -> "EUR"
        "JP", "JPN", "JAPAN" -> "JPN"
        "RU", "RUS", "RUSSIA" -> "RUS"
        "AU", "AUS", "AUSTRALIA" -> "AUS"
        "KR", "KOR", "KOREA" -> "KOR"
        "CN", "CHN", "CHINA" -> "CHN"
        "DE", "GER", "GERMANY" -> "GER"
        "FR", "FRA", "FRANCE" -> "FRA"
        "IT", "ITA", "ITALY" -> "ITA"
        "ES", "SPA", "SPAIN" -> "SPA"
        "TW", "TWN", "TAIWAN" -> "TWN"
        "WW", "WLD", "WORLD", "W" -> "WW"
        else -> raw.trim().uppercase(Locale.ROOT)
    }
}

@Composable
private fun formatTranslationType(raw: String): String {
    val normalized = raw.trim().uppercase(Locale.ROOT).replace('-', '_').replace(' ', '_')
    return when (normalized) {
        "TEXT_AND_TEXTURES" -> stringResource(R.string.sgw_trans_type_text_and_textures)
        "TEXT_ONLY", "TEXT" -> stringResource(R.string.sgw_trans_type_text_only)
        "TEXT_AND_VOICE" -> stringResource(R.string.sgw_trans_type_text_and_voice)
        "FULL", "TEXT_TEXTURES_VOICE" -> stringResource(R.string.sgw_trans_type_full)
        "VOICE", "VOICE_ONLY" -> stringResource(R.string.sgw_trans_type_voice)
        "SUBTITLES" -> stringResource(R.string.sgw_trans_type_subtitles)
        else -> {
            val locale = Locale.getDefault()
            raw.trim()
                .replace('_', ' ')
                .lowercase(locale)
                .split(Regex("""\s+"""))
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
                    }
                }
        }
    }
}
