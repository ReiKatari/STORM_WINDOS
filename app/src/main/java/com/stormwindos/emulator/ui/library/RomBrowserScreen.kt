package com.stormwindos.emulator.ui.library

import com.stormwindos.emulator.ui.common.stormTvFocusRing
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.TextButton
import android.os.Process
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateUtils
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.model.RomModFilter
import com.stormwindos.emulator.model.RomModFilterOption
import com.stormwindos.emulator.model.RomModTagExtractor
import com.stormwindos.emulator.model.RomSortMode
import com.stormwindos.emulator.model.RomViewMode
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwUpdateCandidate
import com.stormwindos.emulator.ui.common.StormBoxArtAspectRatio
import com.stormwindos.emulator.ui.common.StormCoverPlatformPill
import com.stormwindos.emulator.ui.common.StormDropdownOption
import com.stormwindos.emulator.ui.common.StormIconDropdown
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormPopupImmersiveEffect
import com.stormwindos.emulator.ui.common.WatermelonMark
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.platformIconRes
import com.stormwindos.emulator.ui.common.romFilterIconRes
import com.stormwindos.emulator.ui.common.stormAllSystemBarsPadding
import com.stormwindos.emulator.ui.romdetails.FullScreenCoverDialog
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonColors
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.rememberStormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.stormBlockFocusCycle
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch
import java.io.File
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RomBrowserScreen(
    roms: List<RomEntry>,
    continuePlayingRoms: List<RomEntry> = emptyList(),
    quickResumeHasSave: Boolean = false,
    quickResumeSaveTimestampMs: Long? = null,
    boxArtMap: Map<String, String>,
    installedMetaByPath: Map<String, SgwInstalledMeta> = emptyMap(),
    confirmedRaIds: Set<String> = emptySet(),
    gameUpdatesMap: Map<String, SgwUpdateCandidate> = emptyMap(),
    filter: RomFilter,
    modFilter: RomModFilter = RomModFilter.NONE,
    availableModOptions: List<RomModFilterOption> = emptyList(),
    totalModRomsCount: Int = 0,
    sortMode: RomSortMode,
    sortAscending: Boolean = true,
    viewMode: RomViewMode,
    searchQuery: String,
    isScanning: Boolean,
    hasConfiguredFolders: Boolean = false,
    hasRomSearchDirectories: Boolean = true,
    hasUpdateAvailable: Boolean,
    availableAppVersion: String? = null,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (RomFilter) -> Unit,
    onModFilterChange: (RomModFilter) -> Unit = {},
    onSortChange: (RomSortMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenCatalog: (openUpdates: Boolean) -> Unit = {},
    onUpdateRomFromSgw: (SgwUpdateCandidate) -> Unit = {},
    onAddFolder: () -> Unit,
    onAddVolumePath: (String) -> Unit = {},
    onOpenSingleFile: () -> Unit,
    onRandomRom: () -> Unit = {},
    onRefresh: () -> Unit,
    onCheckUpdates: () -> Unit = {},
    onOpenMultiplayer: () -> Unit = {},
    hasNearbyMultiplayerRooms: Boolean = false,
    onOpenPlayerStats: () -> Unit = {},
    onReportProblem: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onLaunchRom: (RomEntry) -> Unit,
    onOpenRomDetails: (RomEntry) -> Unit = {},
    onToggleFavorite: (RomEntry) -> Unit,
    onSendSaveFile: (RomEntry) -> Unit = {},
    onImportSaveFile: (RomEntry) -> Unit = {},
    onPickCustomCover: (RomEntry) -> Unit,
    onClearCustomCover: (RomEntry) -> Unit = {},
    hasCustomCover: (RomEntry) -> Boolean = { false },
    onDeleteRom: (RomEntry) -> Unit = {},
    tvBackgroundActive: Boolean = false,
    onRegisterFocusCycle: (((Int) -> Boolean)?) -> Unit = {},
) {
    val colors = watermelon
    var searchOpen by remember { mutableStateOf(false) }
    var contextRom by remember { mutableStateOf<RomEntry?>(null) }
    var pendingDeleteRom by remember { mutableStateOf<RomEntry?>(null) }
    var fullscreenCoverRom by remember { mutableStateOf<RomEntry?>(null) }
    var infoRom by remember { mutableStateOf<RomEntry?>(null) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val alphabetIndex = remember(roms, sortMode, sortAscending) {
        if (sortMode == RomSortMode.TITLE && roms.isNotEmpty()) {
            buildAlphabetIndex(
                titles = roms.map { it.title },
                ascending = sortAscending,
            )
        } else {
            emptyMap()
        }
    }
    val showAlphabetBar = sortMode == RomSortMode.TITLE && roms.isNotEmpty() && alphabetIndex.isNotEmpty()

    LaunchedEffect(filter, modFilter, sortMode, sortAscending, searchQuery) {
        gridState.scrollToItem(0)
        listState.scrollToItem(0)
    }

    val showContinueShelf = !searchOpen &&
        searchQuery.isBlank() &&
        filter == RomFilter.ALL &&
        modFilter == RomModFilter.NONE &&
        continuePlayingRoms.isNotEmpty()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val focusCycle = rememberStormBlockFocusCycle(4)
    SideEffect {
        onRegisterFocusCycle { delta ->
            if (delta < 0) focusCycle.movePrev() else focusCycle.moveNext()
        }
    }

    Surface(
        color = if (tvBackgroundActive) Color.Transparent else colors.bg,
        modifier = Modifier.fillMaxSize().stormBlockFocusCycle(focusCycle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .stormAllSystemBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusCycle.blocks[0])
                    .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(0) }
                    .focusGroup(),
            ) {
                WatermelonLibraryHeader(
                searchOpen = searchOpen,
                searchQuery = searchQuery,
                sgwUpdateCount = gameUpdatesMap.size,
                hasNearbyMultiplayerRooms = hasNearbyMultiplayerRooms,
                onSearchOpenChange = { open ->
                    searchOpen = open
                    if (!open) onSearchQueryChange("")
                },
                onSearchQueryChange = onSearchQueryChange,
                onOpenSingleRom = onOpenSingleFile,
                onRandomRom = onRandomRom,
                onRefresh = onRefresh,
                onCheckUpdates = onCheckUpdates,
                onOpenMultiplayer = onOpenMultiplayer,
                onOpenPlayerStats = onOpenPlayerStats,
                onReportProblem = onReportProblem,
                onOpenSettings = onOpenSettings,
                onOpenSgwStore = onOpenCatalog,
            )
            }

            if (isScanning) {
                LinearProgressIndicator(
                    color = colors.green,
                    backgroundColor = colors.surface2,
                    modifier = Modifier.fillMaxWidth().height(2.5.dp),
                )
            }

            if (!searchOpen && hasUpdateAvailable) {
                val cleanVer = availableAppVersion?.trim()?.removePrefix("v")?.removePrefix("V").orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                        .clickable { onOpenUpdateDialog() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = colors.green,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (cleanVer.isNotBlank()) "STORM WINDOS $cleanVer" else stringResource(R.string.update_dialog_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(R.string.update_now),
                        color = colors.green,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Top SGW updates banner removed per E272: cloud header icon already shows numeric badge.

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .fillMaxHeight()
                            .focusRequester(focusCycle.blocks[1])
                            .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(1) }
                            .focusGroup()
                            .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        if (showContinueShelf) {
                            ContinuePlayingLandscapeColumn(
                                roms = continuePlayingRoms,
                                boxArtMap = boxArtMap,
                                quickResumeHasSave = quickResumeHasSave,
                                quickResumeSaveTimestampMs = quickResumeSaveTimestampMs,
                                onRomClicked = onLaunchRom,
                                onRomLongPressed = { contextRom = it },
                            )
                        } else {
                            CompactLandscapeSidebar(totalRoms = roms.size)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        colors.line.copy(alpha = 0.6f),
                                        colors.red.copy(alpha = 0.5f),
                                        colors.line.copy(alpha = 0.6f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 10.dp, end = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusCycle.blocks[2])
                                .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(2) }
                                .focusGroup(),
                        ) {
                            FilterChipsRow(
                                selected = filter,
                                onFilterSelected = onFilterChange,
                                modFilter = modFilter,
                                totalModCount = totalModRomsCount,
                                modOptions = availableModOptions,
                                onModFilterSelected = onModFilterChange,
                                hasActiveModFilter = modFilter != RomModFilter.NONE,
                            )
                        }
                        if (!searchOpen) {
                            LibrarySectionHeader(
                                title = stringResource(R.string.library_all_games),
                                sortMode = sortMode,
                                sortAscending = sortAscending,
                                gamesCount = roms.size,
                                viewMode = viewMode,
                                onToggleViewMode = onToggleViewMode,
                                onSortSelected = onSortChange,
                            )
                        }
                        LibraryItemsArea(
                            roms = roms,
                            boxArtMap = boxArtMap,
                            installedMetaByPath = installedMetaByPath,
                            confirmedRaIds = confirmedRaIds,
                            gameUpdatesMap = gameUpdatesMap,
                            viewMode = viewMode,
                            gridState = gridState,
                            listState = listState,
                            showAlphabetBar = showAlphabetBar,
                            alphabetIndex = alphabetIndex,
                            isScanning = isScanning,
                            hasRomSearchDirectories = hasRomSearchDirectories,
                            activeFilter = filter,
                            searchQuery = searchQuery,
                            hasActiveSearchOrFilter = searchQuery.isNotBlank() || filter != RomFilter.ALL || modFilter != RomModFilter.NONE,
                            emptyModFilterActive = modFilter != RomModFilter.NONE && filter == RomFilter.ALL && searchQuery.isBlank(),
                            onLaunchRom = onLaunchRom,
                            onLongPressRom = { contextRom = it },
                            onOpenDetailsRom = onOpenRomDetails,
                            onUpdateRomFromSgw = onUpdateRomFromSgw,
                            onAddFolder = onAddFolder,
                            onAddVolumePath = onAddVolumePath,
                            onOpenSingleFile = onOpenSingleFile,
                            onOpenCatalog = onOpenCatalog,
                            onJumpToIndex = { targetIdx ->
                                coroutineScope.launch {
                                    when (viewMode) {
                                        RomViewMode.GRID -> gridState.scrollToItem(targetIdx)
                                        RomViewMode.LIST -> listState.scrollToItem(targetIdx)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .focusRequester(focusCycle.blocks[3])
                                .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(3) }
                                .focusGroup(),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusCycle.blocks[2])
                        .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(2) }
                        .focusGroup(),
                ) {
                    FilterChipsRow(
                        selected = filter,
                        onFilterSelected = onFilterChange,
                        modFilter = modFilter,
                        totalModCount = totalModRomsCount,
                        modOptions = availableModOptions,
                        onModFilterSelected = onModFilterChange,
                        hasActiveModFilter = modFilter != RomModFilter.NONE,
                    )
                }
                if (showContinueShelf) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusCycle.blocks[1])
                            .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(1) }
                            .focusGroup(),
                    ) {
                        ContinuePlayingShelf(
                            roms = continuePlayingRoms,
                            boxArtMap = boxArtMap,
                            quickResumeHasSave = quickResumeHasSave,
                            quickResumeSaveTimestampMs = quickResumeSaveTimestampMs,
                            onRomClicked = onLaunchRom,
                            onRomLongPressed = { contextRom = it },
                            horizontalPadding = 16.dp,
                        )
                    }
                }
                if (!searchOpen) {
                    LibrarySectionHeader(
                        title = stringResource(R.string.library_all_games),
                        sortMode = sortMode,
                        sortAscending = sortAscending,
                        gamesCount = roms.size,
                        viewMode = viewMode,
                        onToggleViewMode = onToggleViewMode,
                        onSortSelected = onSortChange,
                    )
                }
                LibraryItemsArea(
                    roms = roms,
                    boxArtMap = boxArtMap,
                    installedMetaByPath = installedMetaByPath,
                    confirmedRaIds = confirmedRaIds,
                    gameUpdatesMap = gameUpdatesMap,
                    viewMode = viewMode,
                    gridState = gridState,
                    listState = listState,
                    showAlphabetBar = showAlphabetBar,
                    alphabetIndex = alphabetIndex,
                    isScanning = isScanning,
                    hasConfiguredFolders = hasConfiguredFolders,
                    onRefresh = onRefresh,
                    hasRomSearchDirectories = hasRomSearchDirectories,
                    activeFilter = filter,
                    searchQuery = searchQuery,
                    hasActiveSearchOrFilter = searchQuery.isNotBlank() || filter != RomFilter.ALL || modFilter != RomModFilter.NONE,
                    emptyModFilterActive = modFilter != RomModFilter.NONE && filter == RomFilter.ALL && searchQuery.isBlank(),
                    onLaunchRom = onLaunchRom,
                    onLongPressRom = { contextRom = it },
                    onOpenDetailsRom = onOpenRomDetails,
                    onUpdateRomFromSgw = onUpdateRomFromSgw,
                    onAddFolder = onAddFolder,
                    onAddVolumePath = onAddVolumePath,
                    onOpenSingleFile = onOpenSingleFile,
                    onOpenCatalog = onOpenCatalog,
                    onJumpToIndex = { targetIdx ->
                        coroutineScope.launch {
                            when (viewMode) {
                                RomViewMode.GRID -> gridState.scrollToItem(targetIdx)
                                RomViewMode.LIST -> listState.scrollToItem(targetIdx)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .focusRequester(focusCycle.blocks[3])
                        .onFocusChanged { if (it.hasFocus) focusCycle.syncActiveBlock(3) }
                        .focusGroup(),
                )
            }
        }
    }

    contextRom?.let { rom ->
        val ctxUpdate = gameUpdatesMap[rom.path]
        val isCustom = hasCustomCover(rom)
        RomContextDialog(
            rom = rom,
            boxArtPath = boxArtMap[rom.path] ?: rom.coverPath,
            hasCustomCover = isCustom,
            gameUpdate = ctxUpdate,
            onDismiss = { contextRom = null },
            onLaunch = { contextRom = null; onLaunchRom(rom) },
            onUpdateFromSgw = {
                contextRom = null
                if (ctxUpdate != null) onUpdateRomFromSgw(ctxUpdate)
            },
            onToggleFavorite = { onToggleFavorite(rom); contextRom = null },
            onOpenDetails = { contextRom = null; onOpenRomDetails(rom) },
            onSendSaveFile = { contextRom = null; onSendSaveFile(rom) },
            onImportSaveFile = { contextRom = null; onImportSaveFile(rom) },
            onPickCustomCover = { onPickCustomCover(rom); contextRom = null },
            onClearCustomCover = { onClearCustomCover(rom); contextRom = null },
            onViewCover = { contextRom = null; fullscreenCoverRom = rom },
            onShowInfo = { contextRom = null; infoRom = rom },
            onDelete = {
                contextRom = null
                if (!rom.isCloudSgw) pendingDeleteRom = rom
            },
        )
    }

    pendingDeleteRom?.let { delRom ->
        StormModalDialog(
            onDismissRequest = { pendingDeleteRom = null },
            showBottomBackButton = true,
            maxWidth = 420.dp,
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
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.delete_game_confirm_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.delete_game_confirm_msg, delRom.title, delRom.fileName),
                        color = colors.text2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable { pendingDeleteRom = null }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.cancel), color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.red)
                                .clickable {
                                    val target = delRom
                                    pendingDeleteRom = null
                                    onDeleteRom(target)
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.delete_game_action), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    fullscreenCoverRom?.let { rom ->
        FullScreenCoverDialog(
            rom = rom,
            boxArtPath = boxArtMap[rom.path] ?: rom.coverPath,
            hasCustomCover = hasCustomCover(rom),
            onPickCustomCover = {
                fullscreenCoverRom = null
                onPickCustomCover(rom)
            },
            onResetCustomCover = {
                onClearCustomCover(rom)
            },
            onDismiss = { fullscreenCoverRom = null },
        )
    }

    infoRom?.let { rom ->
        RomTechnicalInfoDialog(
            rom = rom,
            onDismiss = { infoRom = null },
        )
    }
}

@Composable
private fun LibraryItemsArea(
    roms: List<RomEntry>,
    boxArtMap: Map<String, String>,
    installedMetaByPath: Map<String, SgwInstalledMeta>,
    confirmedRaIds: Set<String>,
    gameUpdatesMap: Map<String, SgwUpdateCandidate>,
    viewMode: RomViewMode,
    gridState: LazyGridState,
    listState: LazyListState,
    showAlphabetBar: Boolean,
    alphabetIndex: Map<Char, Int>,
    isScanning: Boolean,
    hasConfiguredFolders: Boolean = false,
    hasRomSearchDirectories: Boolean = true,
    activeFilter: RomFilter = RomFilter.ALL,
    searchQuery: String = "",
    hasActiveSearchOrFilter: Boolean,
    emptyModFilterActive: Boolean = false,
    onLaunchRom: (RomEntry) -> Unit,
    onLongPressRom: (RomEntry) -> Unit,
    onOpenDetailsRom: (RomEntry) -> Unit,
    onUpdateRomFromSgw: (SgwUpdateCandidate) -> Unit,
    onRefresh: () -> Unit = {},
    onAddFolder: () -> Unit,
    onAddVolumePath: (String) -> Unit = {},
    onOpenSingleFile: () -> Unit,
    onOpenCatalog: (Boolean) -> Unit,
    onJumpToIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    var activeHoverChar by remember { mutableStateOf<Char?>(null) }

    Box(modifier = modifier) {
        if (roms.isEmpty()) {
            if (hasActiveSearchOrFilter) {
                val emptyMessage = when {
                    searchQuery.isNotBlank() -> stringResource(R.string.no_roms_found)
                    emptyModFilterActive -> stringResource(R.string.rom_filter_mod_empty)
                    else -> emptyStateMessageForFilter(activeFilter)
                }
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = emptyMessage,
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (!hasRomSearchDirectories && !isScanning) {
                NoRomSearchDirectoriesOnboarding(
                    onAddFolder = onAddFolder,
                    onAddVolumePath = onAddVolumePath,
                    onOpenSingleFile = onOpenSingleFile,
                    onOpenCatalog = { onOpenCatalog(false) },
                )
            } else if (isScanning) {
                ScanningLibraryCard()
            } else if (hasConfiguredFolders) {
                EmptyConfiguredFoldersCard(
                    onRescan = onRefresh,
                    onAddFolder = onAddFolder,
                )
            } else {
                EmptyLibraryOnboarding(
                    isScanning = isScanning,
                    onAddFolder = onAddFolder,
                    onOpenSingleFile = onOpenSingleFile,
                    onOpenCatalog = { onOpenCatalog(false) },
                )
            }
        } else {
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(180)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )) togetherWith fadeOut(animationSpec = tween(130))
                },
                label = "view_mode",
            ) { mode ->
                when (mode) {
                    RomViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = if (showAlphabetBar) 28.dp else 16.dp,
                                top = 4.dp,
                                bottom = 28.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            items(roms, key = { it.path }) { rom ->
                                val upd = gameUpdatesMap[rom.path]
                                RomGridCard(
                                    rom = rom,
                                    boxArtPath = boxArtMap[rom.path] ?: rom.coverPath,
                                    installedMeta = installedMetaByPath[rom.path],
                                    hasRaAchievements = rom.id in confirmedRaIds,
                                    gameUpdate = upd,
                                    onSgwBadgeClick = upd?.let { cand -> { onUpdateRomFromSgw(cand) } },
                                    onClick = { onLaunchRom(rom) },
                                    onLongPress = { onLongPressRom(rom) },
                                )
                            }
                        }
                    }
                    RomViewMode.LIST -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = if (showAlphabetBar) 28.dp else 14.dp,
                                top = 4.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(roms, key = { it.path }) { rom ->
                                val upd = gameUpdatesMap[rom.path]
                                RomListRow(
                                    rom = rom,
                                    boxArtPath = boxArtMap[rom.path] ?: rom.coverPath,
                                    installedMeta = installedMetaByPath[rom.path],
                                    hasRaAchievements = rom.id in confirmedRaIds,
                                    gameUpdate = upd,
                                    onSgwBadgeClick = upd?.let { cand -> { onUpdateRomFromSgw(cand) } },
                                    onClick = { onLaunchRom(rom) },
                                    onLongPress = { onLongPressRom(rom) },
                                    onOpenDetails = { onOpenDetailsRom(rom) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAlphabetBar) {
            val activeFirstVis by remember(viewMode) {
                derivedStateOf {
                    when (viewMode) {
                        RomViewMode.GRID -> gridState.firstVisibleItemIndex
                        RomViewMode.LIST -> listState.firstVisibleItemIndex
                    }
                }
            }
            val activeLetter by remember(alphabetIndex, viewMode) {
                derivedStateOf { letterForIndex(alphabetIndex, activeFirstVis) }
            }
            AlphabetIndexBar(
                alphabetIndex = alphabetIndex,
                activeLetter = activeLetter,
                onLetterTouched = { idx, _ -> onJumpToIndex(idx) },
                onHoverCharChanged = { activeHoverChar = it },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 8.dp, bottom = 12.dp, end = 2.dp),
            )
        }

        activeHoverChar?.let { ch ->
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(96.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(colors.red),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ch.toString(),
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun Pulse() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "phase",
    )
    Box(Modifier.size(8.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(8.dp)
                .scale(1f + phase * 1.6f)
                .alpha(0.75f * (1f - phase))
                .clip(CircleShape)
                .background(watermelon.green),
        )
        Box(Modifier.size(8.dp).clip(CircleShape).background(watermelon.green))
    }
}

@Composable
private fun WatermelonLibraryHeader(
    searchOpen: Boolean,
    searchQuery: String,
    sgwUpdateCount: Int,
    hasNearbyMultiplayerRooms: Boolean = false,
    onSearchOpenChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenSingleRom: () -> Unit,
    onRandomRom: () -> Unit,
    onRefresh: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onOpenPlayerStats: () -> Unit,
    onReportProblem: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSgwStore: (Boolean) -> Unit,
) {
    val colors = watermelon
    var overflowOpen by remember { mutableStateOf(false) }
    var showFullExitConfirm by remember { mutableStateOf(false) }
    val hostActivity = LocalContext.current as? Activity
    val searchFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = searchOpen) {
        onSearchOpenChange(false)
    }

    Column(modifier = Modifier.fillMaxWidth().background(colors.bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (searchOpen) {
                IconButton(
                    onClick = { onSearchOpenChange(false) },
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = colors.text2, modifier = Modifier.size(20.dp))
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = colors.text, fontSize = 15.sp),
                    cursorBrush = SolidColor(colors.red),
                    decorationBox = { innerTextField ->
                        Box {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.hint_search_roms),
                                    color = colors.text3,
                                    fontSize = 15.sp,
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .focusRequester(searchFocusRequester),
                )
                LaunchedEffect(Unit) {
                    runCatching { searchFocusRequester.requestFocus() }
                }
                IconButton(
                    onClick = {
                        if (searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        } else {
                            onSearchOpenChange(false)
                        }
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text2, modifier = Modifier.size(18.dp))
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 4.dp),
                ) {
                    WatermelonMark(height = 22.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.text, fontWeight = FontWeight.Bold)) {
                                append("STORM ")
                            }
                            withStyle(SpanStyle(color = Color(0xFF00E5FF), fontWeight = FontWeight.Bold)) {
                                append("WINDOS")
                            }
                        },
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.5.sp,
                        letterSpacing = (-0.3).sp,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.weight(1f))

                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = onOpenMultiplayer, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = stringResource(R.string.multiplayer_title),
                            tint = if (hasNearbyMultiplayerRooms) colors.green else colors.text2,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (hasNearbyMultiplayerRooms) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 5.dp),
                        ) {
                            Pulse()
                        }
                    }
                }

                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { onOpenSgwStore(sgwUpdateCount > 0) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = stringResource(R.string.sgw_store_title),
                            tint = if (sgwUpdateCount > 0) colors.green else colors.text2,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    if (sgwUpdateCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 4.dp, end = 3.dp)
                                .clip(CircleShape)
                                .background(colors.red)
                                .padding(horizontal = 4.dp, vertical = 0.5.dp),
                        ) {
                            Text(
                                text = sgwUpdateCount.coerceAtMost(99).toString(),
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                IconButton(onClick = { onSearchOpenChange(true) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.hint_search_roms), tint = colors.text2, modifier = Modifier.size(19.dp))
                }

                Box {
                    IconButton(onClick = { overflowOpen = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more_options), tint = colors.text2, modifier = Modifier.size(19.dp))
                    }
                    DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                        StormPopupImmersiveEffect()
                        DropdownMenuItem(onClick = { overflowOpen = false; onOpenSingleRom() }) {
                            Text(stringResource(R.string.action_open_single_rom))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onRandomRom() }) {
                            Text(stringResource(R.string.rom_list_random_rom))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onRefresh() }) {
                            Text(stringResource(R.string.action_refresh_rom_list))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onCheckUpdates() }) {
                            Text(stringResource(R.string.check_updates))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onOpenSgwStore(false) }) {
                            Text(stringResource(R.string.sgw_store_title))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onOpenPlayerStats() }) {
                            Text(stringResource(R.string.feature_stats_menu_title))
                        }
                        DropdownMenuItem(onClick = { overflowOpen = false; onReportProblem() }) {
                            Text(stringResource(R.string.feature_problem_report_menu_title))
                        }
                    }
                }

                IconButton(onClick = onOpenSettings, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Tune, contentDescription = stringResource(R.string.settings), tint = colors.text2, modifier = Modifier.size(19.dp))
                }
                val tvContext = LocalContext.current
                val isTvDevice = remember(tvContext) { com.stormwindos.emulator.ui.common.StormTvMode.isTv(tvContext) }
                if (isTvDevice) {
                    val exitBtnSrc = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = { showFullExitConfirm = true },
                        interactionSource = exitBtnSrc,
                        modifier = Modifier.size(40.dp).stormTvFocusRing(exitBtnSrc, CircleShape),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.pause_exit),
                            tint = colors.red,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (showFullExitConfirm) {
                    StormModalDialog(onDismissRequest = { showFullExitConfirm = false }, maxWidth = 380.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(18.dp))
                                .padding(20.dp),
                        ) {
                            Text(stringResource(R.string.pause_exit), color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.pause_exit) + "?", color = colors.text2, fontSize = 14.sp)
                            Spacer(Modifier.height(16.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                val noSrc = remember { MutableInteractionSource() }
                                TextButton(onClick = { showFullExitConfirm = false }, interactionSource = noSrc, modifier = Modifier.stormTvFocusRing(noSrc, RoundedCornerShape(10.dp))) {
                                    Text(stringResource(R.string.cancel), color = colors.text)
                                }
                                val yesSrc = remember { MutableInteractionSource() }
                                TextButton(onClick = { showFullExitConfirm = false; hostActivity?.finishAffinity(); Process.killProcess(Process.myPid()) }, interactionSource = yesSrc, modifier = Modifier.stormTvFocusRing(yesSrc, RoundedCornerShape(10.dp))) {
                                    Text(stringResource(R.string.pause_exit), color = colors.red, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

@Composable
private fun WatermelonChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = watermelon.red,
    unselectedBorderColor: Color? = null,
    fontSize: TextUnit = 10.5.sp,
    cornerRadius: Dp = 20.dp,
    horizontalPadding: Dp = 13.dp,
    verticalPadding: Dp = 7.dp,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "chip_press",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedBg else if (colors.isDark) colors.surface2 else colors.surface3,
        label = "chip_bg",
    )
    val selectedContentColor = if (selectedBg.luminance() > 0.5f) Color(0xFF05060A) else Color.White
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(bgColor)
            .let { if (!selected && unselectedBorderColor != null && !isFocused) it.border(0.8.dp, unselectedBorderColor, shape) else it }
            .let { if (isFocused) it.border(1.dp, colors.red, shape) else it }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) selectedContentColor else colors.text2,
            fontFamily = SpaceGrotesk,
            fontSize = fontSize,
            lineHeight = fontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
        )
    }
}

@Composable
private fun FilterChipsRow(
    selected: RomFilter,
    onFilterSelected: (RomFilter) -> Unit,
    modifier: Modifier = Modifier,
    modFilter: RomModFilter = RomModFilter.NONE,
    totalModCount: Int = 0,
    modOptions: List<RomModFilterOption> = emptyList(),
    onModFilterSelected: (RomModFilter) -> Unit = {},
    hasActiveModFilter: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
) {
    val categoryFilters = listOf(
        RomFilter.ALL,
        RomFilter.FAVORITES,
        RomFilter.RECENTLY_PLAYED,
        RomFilter.UNPLAYED,
        RomFilter.HAS_SAVES,
        RomFilter.EXO_COLLECTIONS,
        RomFilter.RUS_TRANSLATIONS,
        RomFilter.WITH_RETRO_ACHIEVEMENTS,
    )
    val platformFilters = listOf(
        RomFilter.ALL,
        RomFilter.MS_DOS,
        RomFilter.WINDOWS_3X,
        RomFilter.WINDOWS_9X,
        RomFilter.IBM_PCJR,
        RomFilter.TANDY_VIS,
        RomFilter.MSX,
        RomFilter.MSX2,
        RomFilter.MSX2_PLUS,
        RomFilter.MSX_TURBO_R,
        RomFilter.SPECTRAVIDEO_SV318,
    )
    val selectedCategory = if (selected in categoryFilters) selected else RomFilter.ALL
    val selectedPlatform = if (selected in platformFilters) selected else RomFilter.ALL

    val categoryOptions = categoryFilters.map { flt ->
        val label = when (flt) {
            RomFilter.ALL -> stringResource(R.string.library_all_games)
            RomFilter.FAVORITES -> stringResource(R.string.filter_favorites)
            RomFilter.RECENTLY_PLAYED -> stringResource(R.string.library_filter_recent)
            RomFilter.UNPLAYED -> stringResource(R.string.library_filter_unplayed)
            RomFilter.HAS_SAVES -> stringResource(R.string.library_filter_has_saves)
            RomFilter.EXO_COLLECTIONS -> stringResource(R.string.rom_filter_exo)
            RomFilter.RUS_TRANSLATIONS -> stringResource(R.string.library_filter_rus)
            RomFilter.WITH_RETRO_ACHIEVEMENTS -> stringResource(R.string.library_filter_ra)
            else -> flt.name
        }
        StormDropdownOption(
            value = flt,
            label = label,
            iconRes = romFilterIconRes(flt),
        )
    }
    val allPlatformLabel = stringResource(R.string.sgw_all_platforms)
    val platformOptions = platformFilters.map { flt ->
        val sys = flt.targetConsoleSystem()
        val label = sys?.fullName ?: allPlatformLabel
        StormDropdownOption(
            value = flt,
            label = label,
            iconRes = platformIconRes(sys),
            accentColor = sys?.let { Color(it.accentHex) },
        )
    }
    val allModsLabel = stringResource(R.string.rom_filter_mods_all)
    val modDropdownOptions = buildList {
        add(StormDropdownOption<RomModFilter>(RomModFilter.NONE, "$allModsLabel ($totalModCount)", iconRes = R.drawable.ic_mod_all))
        modOptions.forEach { opt ->
            add(StormDropdownOption<RomModFilter>(RomModFilter.SPECIFIC(opt.tag), "${opt.tag} (${opt.count})", iconRes = modTagIconRes(opt.tag)))
        }
    }
    val activeModKey: RomModFilter = when (modFilter) {
        is RomModFilter.SPECIFIC -> modOptions.firstOrNull { it.tag.equals(modFilter.tag, ignoreCase = true) }?.let { RomModFilter.SPECIFIC(it.tag) } ?: RomModFilter.NONE
        else -> RomModFilter.NONE
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StormIconDropdown(
            selectedValue = if (hasActiveModFilter && selectedCategory == RomFilter.ALL) RomFilter.ALL else selectedCategory,
            options = categoryOptions,
            onSelect = onFilterSelected,
            compact = true,
            iconOnlyTrigger = true,
            modifier = Modifier.weight(1f),
        )
        StormIconDropdown(
            selectedValue = selectedPlatform,
            options = platformOptions,
            onSelect = onFilterSelected,
            compact = true,
            iconOnlyTrigger = true,
            modifier = Modifier.weight(1f),
        )
        StormIconDropdown(
            selectedValue = activeModKey,
            options = modDropdownOptions,
            onSelect = { chosen -> if (chosen != modFilter) onModFilterSelected(chosen) },
            compact = true,
            iconOnlyTrigger = true,
            modifier = Modifier.weight(1f),
        )
    }
}


@androidx.annotation.DrawableRes
internal fun modTagIconRes(tag: String?): Int {
    val norm = tag?.trim()?.uppercase(java.util.Locale.ROOT)?.replace(Regex("""[\s_\-]+"""), " ").orEmpty()
    if (norm.isEmpty()) return R.drawable.ic_mod_all
    val isMachine = Regex("""\bM\.?(?:\s|$)""").containsMatchIn(norm) || "MACHINE" in norm || "AUTO" in norm
    val isVoice = "VOICE" in norm || ("DUB" in norm && "UNDUB" !in norm)
    return when {
        "UNDUB" in norm -> R.drawable.ic_mod_undub
        "60FPS" in norm || "60 FPS" in norm || "WIDESCREEN" in norm || "16:9" in norm || "FPS" in norm -> R.drawable.ic_mod_60fps
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) && isVoice -> R.drawable.ic_mod_rus_voice
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) && isVoice -> R.drawable.ic_mod_eng_voice
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) && isMachine -> R.drawable.ic_mod_m_rus
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) -> R.drawable.ic_mod_rus
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) && isMachine -> R.drawable.ic_mod_m_eng
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) -> R.drawable.ic_mod_eng
        else -> R.drawable.ic_mod_other
    }
}

@Suppress("unused")
@Composable
private fun ModFilterChipsRow(
    selected: RomModFilter,
    totalModCount: Int,
    options: List<RomModFilterOption>,
    onModFilterSelected: (RomModFilter) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
) {
    if (options.isEmpty()) return
    val allModsLabel = stringResource(R.string.rom_filter_mods_all)
    val dropdownOptions = buildList {
        add(StormDropdownOption<RomModFilter>(RomModFilter.NONE, "$allModsLabel ($totalModCount)", iconRes = R.drawable.ic_mod_all))
        options.forEach { opt ->
            add(StormDropdownOption<RomModFilter>(RomModFilter.SPECIFIC(opt.tag), "${opt.tag} (${opt.count})", iconRes = modTagIconRes(opt.tag)))
        }
    }
    val activeKey: RomModFilter = when (selected) {
        is RomModFilter.SPECIFIC -> options.firstOrNull { it.tag.equals(selected.tag, ignoreCase = true) }?.let { RomModFilter.SPECIFIC(it.tag) } ?: RomModFilter.NONE
        else -> RomModFilter.NONE
    }
    Row(
        modifier = modifier.fillMaxWidth().padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StormIconDropdown(
            selectedValue = activeKey,
            options = dropdownOptions,
            onSelect = { chosen -> if (chosen != selected) onModFilterSelected(chosen) },
            compact = true,
            modifier = Modifier.fillMaxWidth(0.58f),
        )
    }
}

@Composable
private fun LibrarySectionHeader(
    title: String,
    sortMode: RomSortMode,
    sortAscending: Boolean,
    gamesCount: Int,
    viewMode: RomViewMode,
    onToggleViewMode: () -> Unit,
    onSortSelected: (RomSortMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.library_sort_label),
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 104.dp),
        )
        Spacer(Modifier.width(8.dp))
        val sortArrow = if (sortAscending) " \u2191" else " \u2193"
        val sortOptions = listOf(
            StormDropdownOption(
                value = RomSortMode.TITLE,
                label = "A-Z" + if (sortMode == RomSortMode.TITLE) sortArrow else "",
                iconRes = R.drawable.ic_sort_az,
            ),
            StormDropdownOption(
                value = RomSortMode.RECENT,
                label = stringResource(R.string.library_sort_recent_chip) + if (sortMode == RomSortMode.RECENT) sortArrow else "",
                iconRes = R.drawable.ic_sort_recent,
            ),
            StormDropdownOption(
                value = RomSortMode.PLAY_TIME,
                label = stringResource(R.string.library_sort_most_played_chip) + if (sortMode == RomSortMode.PLAY_TIME) sortArrow else "",
                iconRes = R.drawable.ic_sort_most_played,
            ),
            StormDropdownOption(
                value = RomSortMode.PLATFORM,
                label = stringResource(R.string.library_sort_platform_chip) + if (sortMode == RomSortMode.PLATFORM) sortArrow else "",
                iconRes = R.drawable.ic_sort_platform,
            ),
        )
        StormIconDropdown(
            selectedValue = sortMode,
            options = sortOptions,
            onSelect = onSortSelected,
            compact = true,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.library_games_count, gamesCount),
            color = colors.text3,
            fontFamily = WatermelonMono,
            fontSize = 10.sp,
            maxLines = 1,
        )
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                .clickable(onClick = onToggleViewMode),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (viewMode == RomViewMode.GRID) Icons.Filled.ViewList else Icons.Filled.GridView,
                contentDescription = stringResource(R.string.rom_view_toggle),
                tint = colors.green,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun ContinuePlayingShelf(
    roms: List<RomEntry>,
    boxArtMap: Map<String, String>,
    quickResumeHasSave: Boolean = false,
    quickResumeSaveTimestampMs: Long? = null,
    onRomClicked: (RomEntry) -> Unit,
    onRomLongPressed: (RomEntry) -> Unit,
    horizontalPadding: Dp = 16.dp,
) {
    if (roms.isEmpty()) return
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var isCollapsed by remember { mutableStateOf(prefs.getBoolean("continue_playing_shelf_collapsed", false)) }

    Column(modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    val next = !isCollapsed
                    isCollapsed = next
                    prefs.edit().putBoolean("continue_playing_shelf_collapsed", next).apply()
                }
                .padding(start = horizontalPadding, end = horizontalPadding, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.library_continue_playing),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = roms.size.toString(),
                        color = colors.text3,
                        fontSize = 11.sp,
                        fontFamily = WatermelonMono,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(if (isCollapsed) R.string.v870_action_expand else R.string.v870_action_collapse),
                    tint = colors.text2,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = !isCollapsed,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val topRom = roms.firstOrNull()
                if (topRom != null) {
                    QuickResumeBannerCard(
                        rom = topRom,
                        boxArtPath = boxArtMap[topRom.path] ?: topRom.coverPath,
                        hasQuickSave = quickResumeHasSave,
                        quickSaveTimestampMs = quickResumeSaveTimestampMs,
                        onQuickResume = { onRomClicked(topRom) },
                        onLongPress = { onRomLongPressed(topRom) },
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    )
                }
                // storm:media-carousel (horizontal media thumbnail shelf)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(roms, key = { it.path }) { rom ->
                        ContinuePlayingCard(
                            rom = rom,
                            boxArtPath = boxArtMap[rom.path] ?: rom.coverPath,
                            onClick = { onRomClicked(rom) },
                            onLongPress = { onRomLongPressed(rom) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickResumeBannerCard(
    rom: RomEntry,
    boxArtPath: String?,
    hasQuickSave: Boolean = false,
    quickSaveTimestampMs: Long? = null,
    onQuickResume: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val title = rom.title
    val accentColor = Color(AppThemeManager.getAccentColor())
    val onAccentColor = if (accentColor.red * 0.299f + accentColor.green * 0.587f + accentColor.blue * 0.114f > 0.55f) {
        Color.Black
    } else {
        Color.White
    }
    val shape = RoundedCornerShape(14.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        label = "quick_resume_press",
    )
    val saveDateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    val subtitleText = if (hasQuickSave) {
        if (quickSaveTimestampMs != null && quickSaveTimestampMs > 0L) {
            stringResource(R.string.feature_quick_resume_from_save, saveDateFormat.format(Date(quickSaveTimestampMs)))
        } else {
            stringResource(R.string.feature_quick_resume_from_save_ready)
        }
    } else {
        val lastPlayedLabel = if (rom.lastPlayedMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                rom.lastPlayedMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            ).toString()
        } else {
            null
        }
        if (lastPlayedLabel != null) {
            stringResource(R.string.feature_quick_resume_last_played, lastPlayedLabel)
        } else {
            stringResource(R.string.feature_quick_resume_no_save_hint)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(colors.surface2, colors.surface)))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) accentColor else accentColor.copy(alpha = 0.45f),
                shape = shape,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onQuickResume,
                onLongClick = onLongPress,
            )
            .padding(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .aspectRatio(StormBoxArtAspectRatio)
                .clip(RoundedCornerShape(8.dp))
                .background(remember(title) { fallbackGradient(title) }),
            contentAlignment = Alignment.Center,
        ) {
            if (!boxArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(File(boxArtPath)).size(200, 200).allowRgb565(true).build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(rom.system.label, color = Color.White, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformBadge(system = rom.system, fontSize = 8.sp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.feature_quick_resume_continue),
                    color = accentColor,
                    fontFamily = WatermelonMono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = title,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleText,
                color = if (hasQuickSave) colors.green else colors.text3,
                fontFamily = WatermelonMono,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(accentColor)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = onAccentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.feature_quick_resume_continue),
                color = onAccentColor,
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinuePlayingCard(
    rom: RomEntry,
    boxArtPath: String?,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val title = rom.title
    val shape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "press",
    )

    Column(
        modifier = Modifier
            .width(116.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(StormBoxArtAspectRatio)
                .shadow(6.dp, shape)
                .clip(shape)
                .background(remember(title) { fallbackGradient(title) })
                .then(if (isFocused) Modifier.border(3.dp, colors.red, shape) else Modifier),
        ) {
            if (!boxArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(boxArtPath))
                        .size(220, 220)
                        .allowRgb565(true)
                        .build(),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    .padding(start = 8.dp, end = 28.dp, top = 9.dp, bottom = 7.dp),
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 7.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
        if (rom.lastPlayedMs > 0L) {
            val rel = DateUtils.getRelativeTimeSpanString(
                rom.lastPlayedMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
            ).toString()
            Text(
                text = stringResource(R.string.rom_last_played_format, rel),
                color = colors.text3,
                fontFamily = WatermelonMono,
                fontSize = 9.sp,
                lineHeight = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 1.dp, top = 5.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinuePlayingLandscapeColumn(
    roms: List<RomEntry>,
    boxArtMap: Map<String, String>,
    quickResumeHasSave: Boolean = false,
    quickResumeSaveTimestampMs: Long? = null,
    onRomClicked: (RomEntry) -> Unit,
    onRomLongPressed: (RomEntry) -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = colors.red,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.library_continue_playing),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface2)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = roms.size.toString(),
                    color = WatermelonColors.gold,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
            roms.firstOrNull()?.let { topRom ->
                item(key = "qr_${topRom.path}") {
                    QuickResumeBannerCard(
                        rom = topRom,
                        boxArtPath = boxArtMap[topRom.path] ?: topRom.coverPath,
                        hasQuickSave = quickResumeHasSave,
                        quickSaveTimestampMs = quickResumeSaveTimestampMs,
                        onQuickResume = { onRomClicked(topRom) },
                        onLongPress = { onRomLongPressed(topRom) },
                    )
                }
            }
            items(roms, key = { it.path }) { rom ->
                val title = rom.title
                val boxArtPath = boxArtMap[rom.path] ?: rom.coverPath
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .combinedClickable(
                            onClick = { onRomClicked(rom) },
                            onLongClick = { onRomLongPressed(rom) },
                        )
                        .padding(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(remember(title) { fallbackGradient(title) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!boxArtPath.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(File(boxArtPath)).size(160, 160).build(),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(rom.system.label, color = Color.White, fontFamily = WatermelonMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val rel = if (rom.lastPlayedMs > 0L) {
                            DateUtils.getRelativeTimeSpanString(
                                rom.lastPlayedMs,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS,
                            ).toString()
                        } else {
                            rom.system.label
                        }
                        Text(
                            text = rel,
                            color = colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun CompactLandscapeSidebar(totalRoms: Int) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.SportsEsports,
                contentDescription = null,
                tint = colors.red,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "STORM WINDOS",
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.library_games_count, totalRoms),
            color = colors.text3,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun emptyStateMessageForFilter(filter: RomFilter): String = when (filter) {
    RomFilter.ALL -> stringResource(R.string.no_roms_found)
    RomFilter.FAVORITES -> stringResource(R.string.rom_no_favorites)
    RomFilter.RECENTLY_PLAYED -> stringResource(R.string.rom_filter_recent_empty)
    RomFilter.UNPLAYED -> stringResource(R.string.rom_filter_unplayed_empty)
    RomFilter.HAS_SAVES -> stringResource(R.string.rom_filter_saves_empty)
    RomFilter.EXO_COLLECTIONS -> stringResource(R.string.rom_filter_exo_empty)
    RomFilter.RUS_TRANSLATIONS -> stringResource(R.string.rom_filter_rus_empty)
    RomFilter.WITH_RETRO_ACHIEVEMENTS -> stringResource(R.string.rom_filter_retro_achievements_empty)
    RomFilter.MS_DOS -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.MS_DOS.fullName)
    RomFilter.MSX -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.MSX.fullName)
    RomFilter.MSX2 -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.MSX2.fullName)
    RomFilter.MSX2_PLUS -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.MSX2_PLUS.fullName)
    RomFilter.MSX_TURBO_R -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.MSX_TURBO_R.fullName)
    RomFilter.WINDOWS_3X -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.WINDOWS_3X.fullName)
    RomFilter.WINDOWS_9X -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.WINDOWS_9X.fullName)
    RomFilter.IBM_PCJR -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.IBM_PCJR.fullName)
    RomFilter.TANDY_VIS -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.TANDY_VIS.fullName)
    RomFilter.SPECTRAVIDEO_SV318 -> stringResource(R.string.rom_filter_system_empty_fmt, ConsoleSystem.SPECTRAVIDEO_SV318.fullName)
}

@Composable
private fun NoRomSearchDirectoriesOnboarding(
    onAddFolder: () -> Unit,
    onAddVolumePath: (String) -> Unit = {},
    onOpenSingleFile: () -> Unit,
    onOpenCatalog: () -> Unit,
) {
    val colors = watermelon
    val accent = colors.green
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF05060A) else Color.White

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            WatermelonMark(height = 72.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.no_rom_search_directory_specified),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_library_desc),
                color = colors.text2,
                fontFamily = Manrope,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onAddFolder,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = accent,
                    contentColor = onAccent,
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    tint = onAccent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.set_rom_directory),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = onAccent,
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSingleFile,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    backgroundColor = Color.Transparent,
                    contentColor = colors.text,
                ),
                border = BorderStroke(1.dp, colors.line),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Text(
                    text = stringResource(R.string.open_rom_file),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = colors.text,
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenCatalog,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    backgroundColor = colors.green.copy(alpha = 0.12f),
                    contentColor = colors.green,
                ),
                border = BorderStroke(1.dp, colors.green.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sgw_open_catalog_cta),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = colors.green,
                )
            }
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val volumes = remember { com.stormwindos.emulator.data.RemovableStorageHelper.listStorageVolumes(ctx) }
            if (volumes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.storage_volumes_title),
                    color = colors.text2,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    volumes.forEach { vol ->
                        val p = vol.path
                        if (!p.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onAddVolumePath(p) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(backgroundColor = Color.Transparent, contentColor = colors.text),
                                border = BorderStroke(1.dp, colors.line),
                                modifier = Modifier.fillMaxWidth().height(40.dp),
                            ) {
                                Text(vol.label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanningLibraryCard() {
    val colors = watermelon
    Box(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface.copy(alpha = if (colors.isDark) 0.90f else 0.94f))
                .border(1.dp, colors.line, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(color = colors.green, modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
            Text(
                text = stringResource(R.string.scanning_library),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EmptyConfiguredFoldersCard(
    onRescan: () -> Unit,
    onAddFolder: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface.copy(alpha = if (colors.isDark) 0.90f else 0.94f))
                .border(1.dp, colors.line, RoundedCornerShape(20.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.empty_configured_folders_title),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_configured_folders_desc),
                color = colors.text2,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .clickable(onClick = onRescan)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.rescan_library_action),
                        color = Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddFolder)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.add_rom_folder),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryOnboarding(
    isScanning: Boolean,
    onAddFolder: () -> Unit,
    onOpenSingleFile: () -> Unit,
    onOpenCatalog: () -> Unit,
) {
    val colors = watermelon
    if (isScanning) {
        ScanningLibraryCard()
        return
    }
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface.copy(alpha = if (colors.isDark) 0.90f else 0.94f))
                .border(1.dp, colors.line, RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WatermelonMark(height = 72.dp)
            Text(
                text = stringResource(R.string.empty_library_title),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.empty_library_desc),
                color = colors.text2,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .clickable(onClick = onAddFolder)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.add_rom_folder),
                        color = Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSingleFile)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.open_rom_file),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.green.copy(alpha = 0.14f))
                    .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenCatalog)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = colors.green, modifier = Modifier.size(17.dp))
                    Text(
                        stringResource(R.string.sgw_open_catalog_cta),
                        color = colors.green,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlphabetIndexBar(
    alphabetIndex: Map<Char, Int>,
    activeLetter: Char?,
    onLetterTouched: (entriesIdx: Int, letter: Char) -> Unit,
    onHoverCharChanged: (Char?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (alphabetIndex.isEmpty()) return
    val colors = watermelon
    val letters = remember(alphabetIndex) { alphabetIndex.keys.toList() }
    val totalItems = letters.size

    var hoverChar by remember { mutableStateOf<Char?>(null) }
    var isTouching by remember { mutableStateOf(false) }
    var barHeightPx by remember { mutableIntStateOf(0) }

    fun updateHover(ch: Char?) {
        if (hoverChar != ch) {
            hoverChar = ch
            onHoverCharChanged(ch)
        }
    }

    fun handleDrag(yPx: Float) {
        if (barHeightPx <= 0 || totalItems == 0) return
        val itemHeight = barHeightPx.toFloat() / totalItems
        val rawIndex = (yPx / itemHeight).toInt()
        val clamped = rawIndex.coerceIn(0, totalItems - 1)
        val ch = letters.getOrNull(clamped) ?: return
        if (ch != hoverChar) {
            updateHover(ch)
            alphabetIndex[ch]?.let { idx -> onLetterTouched(idx, ch) }
        }
    }

    Box(
        modifier = modifier
            .width(28.dp)
            .fillMaxHeight()
            .focusProperties { canFocus = false }
            .onSizeChanged { barHeightPx = it.height }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isTouching = true
                    handleDrag(down.position.y)
                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        handleDrag(change.position.y)
                        change.consume()
                    }
                    isTouching = false
                    updateHover(null)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { ch ->
                val isHovered = hoverChar == ch
                val highlighted = isHovered || (hoverChar == null && !isTouching && activeLetter == ch)
                val scale by animateFloatAsState(
                    targetValue = if (isHovered) 1.7f else if (highlighted) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "letter_scale",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusProperties { canFocus = false },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ch.toString(),
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        lineHeight = 11.sp,
                        color = if (highlighted) colors.green else colors.text3,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun normalizeIndexBucketChar(title: String): Char {
    val trimmed = title.trimStart()
    if (trimmed.isEmpty()) return '#'
    val firstChar = trimmed[0]
    if (firstChar in '0'..'9') return firstChar
    if (firstChar == 'Ё' || firstChar == 'ё') return 'Е'
    if (firstChar in 'А'..'Я' || firstChar in 'а'..'я') return firstChar.uppercaseChar()

    val decomposed = Normalizer.normalize(firstChar.toString(), Normalizer.Form.NFKD)
        .replace(Regex("""\p{M}+"""), "")
    val base = decomposed.firstOrNull()?.uppercaseChar() ?: return '#'
    return when {
        base in '0'..'9' -> base
        base in 'A'..'Z' -> base
        base == 'Ё' -> 'Е'
        base in 'А'..'Я' -> base
        base.isLetter() -> base
        else -> '#'
    }
}

private fun bucketOrderKey(ch: Char): Int = when {
    ch == '#' -> 0
    ch in '0'..'9' -> 100 + (ch - '0')
    ch in 'A'..'Z' -> 200 + (ch - 'A')
    ch in 'А'..'Я' -> 300 + (ch - 'А')
    else -> 400 + ch.code
}

private fun buildAlphabetIndex(titles: List<String>, ascending: Boolean = true): LinkedHashMap<Char, Int> {
    val firstIndexByChar = HashMap<Char, Int>()
    titles.forEachIndexed { idx, title ->
        val ch = normalizeIndexBucketChar(title)
        if (!firstIndexByChar.containsKey(ch)) {
            firstIndexByChar[ch] = idx
        }
    }
    val sortedKeys = firstIndexByChar.keys.sortedBy(::bucketOrderKey).let {
        if (ascending) it else it.reversed()
    }
    val ordered = LinkedHashMap<Char, Int>(sortedKeys.size)
    sortedKeys.forEach { ch -> ordered[ch] = firstIndexByChar.getValue(ch) }
    return ordered
}

private fun letterForIndex(alphabetIndex: Map<Char, Int>, currentIndex: Int): Char? {
    if (alphabetIndex.isEmpty()) return null
    val firstLetter = alphabetIndex.keys.firstOrNull() ?: '#'
    val firstIndex = alphabetIndex.values.firstOrNull() ?: 0
    if (currentIndex <= firstIndex) return firstLetter

    var match: Char? = null
    var matchIndex = -1
    alphabetIndex.forEach { (letter, startIndex) ->
        if (startIndex <= currentIndex && startIndex > matchIndex) {
            match = letter
            matchIndex = startIndex
        }
    }
    return match ?: firstLetter
}

@Composable
private fun RomTechnicalInfoDialog(
    rom: RomEntry,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)

    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val lastPlayedStr = remember(rom.lastPlayedMs) {
        if (rom.lastPlayedMs > 0L) dateFormat.format(Date(rom.lastPlayedMs))
        else context.getString(R.string.rom_info_never_played)
    }
    val playTimeStr = remember(rom.playTimeSeconds, hoursUnit, minutesUnit) {
        formatPlayTime(rom.playTimeSeconds, hoursUnit, minutesUnit).ifBlank { "0$minutesUnit" }
    }
    val formattedSize = if (rom.fileSizeBytes <= 0L) {
        "-"
    } else {
        Formatter.formatShortFileSize(context, rom.fileSizeBytes)
    }
    val ext = remember(rom.fileName) {
        File(rom.fileName).extension.uppercase(Locale.ROOT).ifBlank { "-" }
    }

    val copyToClipboard = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val sb = StringBuilder()
        sb.appendLine("STORM WINDOS - ${context.getString(R.string.rom_technical_info_title)}")
        sb.appendLine("========================================")
        sb.appendLine("${context.getString(R.string.info_name)}: ${rom.title}")
        sb.appendLine("${context.getString(R.string.info_filename)}: ${rom.fileName}")
        sb.appendLine("${context.getString(R.string.info_platform)}: ${rom.system.fullName}")
        sb.appendLine("${context.getString(R.string.info_size)}: $formattedSize")
        sb.appendLine("${context.getString(R.string.rom_info_play_time_label)}: $playTimeStr")
        sb.appendLine("${context.getString(R.string.rom_info_last_played_label)}: $lastPlayedStr")
        sb.appendLine("Path: ${rom.path}")
        sb.appendLine("========================================")
        clipboard?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.rom_tech_info_title), sb.toString()))
        Toast.makeText(context, context.getString(R.string.rom_technical_info_copied), Toast.LENGTH_SHORT).show()
    }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 420.dp,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(colors.green),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.rom_technical_info_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HardwareBadgeCard(
                            label = stringResource(R.string.info_platform),
                            value = rom.system.label,
                            isAccent = true,
                        )
                        HardwareBadgeCard(
                            label = stringResource(R.string.info_size),
                            value = formattedSize,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HardwareBadgeCard(
                            label = stringResource(R.string.v870_rom_header_format),
                            value = ext,
                        )
                        HardwareBadgeCard(
                            label = stringResource(R.string.v870_rom_header_sav_status),
                            value = stringResource(if (rom.hasSaveState) R.string.v870_rom_header_sav_found else R.string.v870_rom_header_sav_none),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                WatermelonRowSeparator()
                Spacer(Modifier.height(10.dp))

                TechInfoRow(stringResource(R.string.info_name), rom.title)
                TechInfoRow(stringResource(R.string.info_filename), rom.fileName)
                if (rom.modTag.isNotBlank()) {
                    TechInfoRow("MOD", rom.modTag)
                }
                TechInfoRow(stringResource(R.string.rom_info_play_time_label), playTimeStr)
                TechInfoRow(stringResource(R.string.rom_info_last_played_label), lastPlayedStr)
                TechInfoRow("ID", rom.id, isMono = true)
                TechInfoRow("Path", rom.path, isMono = true)

                Spacer(Modifier.height(14.dp))
                WatermelonRowSeparator()
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = copyToClipboard,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            backgroundColor = colors.surface2,
                            contentColor = colors.text,
                        ),
                        border = BorderStroke(1.dp, colors.green.copy(alpha = 0.5f)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.padding(end = 6.dp).size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.rom_technical_info_copy),
                            fontSize = 12.5.sp,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareBadgeCard(
    label: String,
    value: String,
    isAccent: Boolean = false,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isAccent) colors.green.copy(alpha = 0.12f) else colors.surface2)
            .border(
                width = 1.dp,
                color = if (isAccent) colors.green.copy(alpha = 0.5f) else colors.line,
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label.uppercase(Locale.ROOT),
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = if (isAccent) colors.green else colors.text,
            fontFamily = WatermelonMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TechInfoRow(
    label: String,
    value: String,
    isMono: Boolean = false,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Text(
            text = label,
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            color = colors.text,
            fontFamily = if (isMono) WatermelonMono else Manrope,
            fontSize = if (isMono) 11.sp else 12.5.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun RomContextDialog(
    rom: RomEntry,
    boxArtPath: String?,
    hasCustomCover: Boolean,
    gameUpdate: SgwUpdateCandidate? = null,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onUpdateFromSgw: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onPickCustomCover: () -> Unit,
    onClearCustomCover: () -> Unit,
    onViewCover: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit = {},
) {
    val colors = watermelon
    val context = LocalContext.current
    val title = rom.title
    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val pt = formatPlayTime(rom.playTimeSeconds, hoursUnit, minutesUnit)

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 365.dp,
    ) {
        Surface(
            shape = RoundedCornerShape(17.dp),
            color = colors.surface,
            elevation = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(17.dp)),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(9.dp))
                            .clickable(onClick = onViewCover),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!boxArtPath.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(File(boxArtPath)).build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metaLine = listOfNotNull(
                            rom.system.label,
                            rom.modTag.takeIf { it.isNotBlank() },
                            pt.takeIf { it.isNotBlank() },
                        ).joinToString(" | ")
                        Text(
                            text = metaLine,
                            color = colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                WatermelonRowSeparator()
                Spacer(Modifier.height(6.dp))

                ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_launch)) {
                    ContextMenuItem(
                        icon = Icons.Filled.PlayArrow,
                        iconTint = colors.red,
                        label = stringResource(R.string.play),
                        subtitle = stringResource(R.string.v870_ctx_sub_launch),
                        onClick = onLaunch,
                    )
                    if (gameUpdate != null) {
                        ContextMenuItem(
                            icon = Icons.Filled.SystemUpdateAlt,
                            iconTint = colors.green,
                            label = stringResource(R.string.ctx_update_sgw),
                            subtitle = stringResource(R.string.sgw_reason_new_version),
                            onClick = onUpdateFromSgw,
                        )
                    }
                    ContextMenuItem(
                        icon = if (rom.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        iconTint = if (rom.isFavorite) WatermelonColors.favoriteStar else colors.text2,
                        label = stringResource(if (rom.isFavorite) R.string.rom_action_unfavorite else R.string.rom_action_favorite),
                        subtitle = stringResource(R.string.v870_ctx_sub_pin),
                        onClick = onToggleFavorite,
                    )
                    ContextMenuItem(
                        icon = Icons.Filled.Info,
                        iconTint = colors.green,
                        label = stringResource(R.string.rom_action_details),
                        subtitle = stringResource(R.string.v870_ctx_sub_config),
                        onClick = onOpenDetails,
                    )
                }

                Spacer(Modifier.height(4.dp))

                ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_data)) {
                    ContextMenuItem(
                        icon = Icons.Filled.Share,
                        iconTint = colors.text2,
                        label = stringResource(R.string.rom_action_send_save_file),
                        subtitle = stringResource(R.string.v870_ctx_sub_backup_sav),
                        onClick = onSendSaveFile,
                    )
                    ContextMenuItem(
                        icon = Icons.Filled.Download,
                        iconTint = colors.text2,
                        label = stringResource(R.string.rom_action_import_save_file),
                        subtitle = stringResource(R.string.v870_ctx_sub_restore_sav),
                        onClick = onImportSaveFile,
                    )
                    ContextMenuItem(
                        icon = Icons.Filled.Image,
                        iconTint = colors.text2,
                        label = stringResource(R.string.custom_cover_pick),
                        subtitle = stringResource(R.string.v870_ctx_sub_set_cover),
                        onClick = onPickCustomCover,
                    )
                    if (hasCustomCover) {
                        ContextMenuItem(
                            icon = Icons.Filled.Delete,
                            iconTint = colors.red,
                            label = stringResource(R.string.custom_cover_reset),
                            subtitle = stringResource(R.string.v870_ctx_sub_reset_cover),
                            onClick = onClearCustomCover,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_tech)) {
                    ContextMenuItem(
                        icon = Icons.Filled.Info,
                        iconTint = colors.green,
                        label = stringResource(R.string.rom_technical_info_title),
                        subtitle = stringResource(R.string.v870_ctx_sub_tech),
                        onClick = onShowInfo,
                    )
                    if (!rom.isCloudSgw) {
                        ContextMenuItem(
                            icon = Icons.Filled.Delete,
                            iconTint = colors.red,
                            label = stringResource(R.string.delete_game_action),
                            subtitle = rom.fileName,
                            onClick = onDelete,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2.copy(alpha = 0.5f))
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title.uppercase(Locale.ROOT),
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 2.dp),
        )
        content()
    }
}

@Composable
private fun ContextMenuItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.text3,
                    fontFamily = Manrope,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
