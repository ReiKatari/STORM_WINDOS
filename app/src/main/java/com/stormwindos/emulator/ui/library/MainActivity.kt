package com.stormwindos.emulator.ui.library

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.BuildConfig
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BoxArtRepository
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.model.RomModFilter
import com.stormwindos.emulator.model.RomModTagExtractor
import com.stormwindos.emulator.model.RomSortMode
import com.stormwindos.emulator.model.RomViewMode
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwSourceKind
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.emulator.MultiplayerDialog
import com.stormwindos.emulator.ui.romdetails.RomDetailsActivity
import com.stormwindos.emulator.ui.sgw.SgwStoreTab
import com.stormwindos.emulator.ui.sgw.StormGamesWorldActivity
import com.stormwindos.emulator.ui.sgw.StormGamesWorldViewModel
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormTvCalibrationBackgroundLayer
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.TvCalibrationMode
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.isSoftwareKeyboardVisible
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

class MainActivity : AppCompatActivity() {
    companion object {
        val ACCEPTED_ROM_EXTENSIONS: Set<String> =
            com.stormwindos.emulator.data.ArchivePayloadHelper.SUPPORTED_ROM_EXTENSIONS
    }

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private val romsState = mutableStateOf<List<RomEntry>>(emptyList())
    private val installedMetaByPathState = mutableStateOf<Map<String, SgwInstalledMeta>>(emptyMap())
    private val romsWithSavesState = mutableStateOf<Set<String>>(emptySet())
    private val boxArtMap = mutableStateMapOf<String, String>()
    private val confirmedRaIdsState = mutableStateOf<Set<String>>(emptySet())
    private val filterState = mutableStateOf(RomFilter.ALL)
    private val modFilterState = mutableStateOf<RomModFilter>(RomModFilter.NONE)
    private val sortModeState = mutableStateOf(RomSortMode.TITLE)
    private val sortAscendingState = mutableStateOf(true)
    private val viewModeState = mutableStateOf(RomViewMode.LIST)
    private val searchQueryState = mutableStateOf("")
    private val isScanningState = mutableStateOf(false)
    private val hasAutoDiscoveredFoldersState = mutableStateOf(false)
    private val latestUpdateState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val showUpdateDialogState = mutableStateOf(false)
    private val activeProgressVersionState = mutableStateOf<String?>(null)
    private val updateInfoDialogState = mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null)
    private val showMultiplayerDialogState = mutableStateOf(false)
    private val showPlayerStatsDialogState = mutableStateOf(false)
    private val showReportProblemDialogState = mutableStateOf(false)

    private var rescanJob: Job? = null
    private var sgwUpdateCheckJob: Job? = null
    private var lastKnownStoragePermGranted = false
    private val showStoragePermissionPromptState = mutableStateOf(false)
    private var pendingStorageMarkPrompted: (() -> Boolean)? = null
    private var coverFetchJob: Job? = null
    private var raConfirmJob: Job? = null
    private var pendingCoverRom: RomEntry? = null
    private var pendingImportSaveTargetRom: RomEntry? = null
    private var onCycleFocusBlock: ((Int) -> Boolean)? = null
    private val pendingImportSaveConfirmState = mutableStateOf<Pair<RomEntry, Uri>?>(null)
    private val quickResumeHasSaveState = mutableStateOf(false)
    private val quickResumeTimestampState = mutableStateOf<Long?>(null)

    private val folderPicker = registerForActivityResult(
        com.stormwindos.emulator.common.DirectoryPickerContract(
            com.stormwindos.emulator.common.DirectoryPermission.READ_WRITE
        )
    ) { uri ->
        if (uri != null) {
            com.stormwindos.emulator.common.persistSafTreePermission(contentResolver, uri)
            val resolvedPath = resolveTreeUriToFilePath(uri)
            val entry = if (resolvedPath != null && RomRepository.isDirectoryActuallyWritable(File(resolvedPath))) {
                resolvedPath
            } else {
                uri.toString()
            }
            WindosPrefs.setRomFolders((WindosPrefs.romFoldersState.value + entry).distinct())
            rescanLibrary()
        }
    }

    private val singleFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            openRomFromUri(uri)
        }
    }

    private val coverPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val rom = pendingCoverRom ?: return@registerForActivityResult
        pendingCoverRom = null
        if (uri != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val dest = File(com.stormwindos.emulator.data.StormUserStorage.resolveSubdir(this@MainActivity, "covers/custom"), "${rom.id}.png")
                val ok = runCatching {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } != null && dest.length() > 0L
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    if (ok) {
                        boxArtMap[rom.path] = dest.absolutePath
                        val updated = romsState.value.map {
                            if (it.path == rom.path) it.copy(coverPath = dest.absolutePath) else it
                        }
                        romsState.value = updated
                        WindosPrefs.saveCachedRoms(updated)
                        Toast.makeText(this@MainActivity, getString(R.string.custom_cover_updated), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, getString(R.string.custom_cover_error), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private val saveImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val rom = pendingImportSaveTargetRom ?: return@registerForActivityResult
        pendingImportSaveTargetRom = null
        if (uri != null) {
            pendingImportSaveConfirmState.value = rom to uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        WindosPrefs.init(this)
        AppThemeManager.init(this)
        setTheme(AppThemeManager.themeState.value.getThemeResId())
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        AppThemeManager.applyEdgeToEdgeTheme(this)

        lifecycleScope.launch(Dispatchers.IO) {
            ShaderRepository.ensureExtracted(this@MainActivity)
        }

        WindosPrefs.romFilterState.value = RomFilter.ALL
        filterState.value = RomFilter.ALL
        val initialSort = WindosPrefs.romSortModeState.value
        sortModeState.value = initialSort
        sortAscendingState.value = initialSort == RomSortMode.TITLE || initialSort == RomSortMode.PLATFORM
        viewModeState.value = WindosPrefs.romViewModeState.value
        romsState.value = WindosPrefs.getCachedRoms()
        installedMetaByPathState.value = WindosPrefs.getSgwInstalledMeta()

        setContent {
            StormWatermelonTheme {
                val prefs = remember { PreferenceManager.getDefaultSharedPreferences(this@MainActivity) }
                val autoCheckGameUpdates = prefs.getBoolean("auto_check_game_updates", true)
                val sgwDirectPlay = WindosPrefs.sgwDirectPlayEnabledState.value
                val sgwSnapshot by StormGamesWorldViewModel.sharedSnapshot.collectAsState()
                LaunchedEffect(sgwDirectPlay, sgwSnapshot.fetchedAtEpochMs) {
                    if (sgwDirectPlay && sgwSnapshot.fetchedAtEpochMs == 0L) {
                        StormGamesWorldViewModel.refreshSharedCatalog(romsState.value, forceRefresh = false)
                    }
                }
                val allDisplayRoms = remember(
                    romsState.value,
                    sgwDirectPlay,
                    sgwSnapshot.allMainGames,
                    sgwSnapshot.translations,
                    installedMetaByPathState.value,
                ) {
                    val local = romsState.value
                    if (!sgwDirectPlay) return@remember local
                    val localMeta = installedMetaByPathState.value
                    val localIds = HashSet<Int>()
                    val localKeys = HashSet<Pair<ConsoleSystem, String>>()
                    for (r in local) {
                        localMeta[r.path]?.gameId?.takeIf { it > 0 }?.let { localIds.add(it) }
                        if (r.sgwId > 0) localIds.add(r.sgwId)
                        localKeys.add(r.system to r.fileName.lowercase(Locale.ROOT))
                        val norm = SgwVersionMatcher.normalizeTitle(r.fileName)
                            .ifBlank { SgwVersionMatcher.normalizeTitle(r.title) }
                        if (norm.isNotBlank()) localKeys.add(r.system to norm)
                    }
                    val cloudList = ArrayList<RomEntry>()
                    val seenCloud = HashSet<Int>()
                    for (e in sgwSnapshot.allMainGames + sgwSnapshot.translations) {
                        if (e.downloadUrl.isBlank()) continue
                        if (e.id in localIds || !seenCloud.add(e.id)) continue
                        val sys = e.platform.toConsoleSystem()
                        val fn = e.fileName?.takeIf { it.isNotBlank() } ?: "${e.title}.zip"
                        if ((sys to fn.lowercase(Locale.ROOT)) in localKeys) continue
                        if (e.normalizedTitle.isNotBlank() && (sys to e.normalizedTitle) in localKeys) continue
                        val tag = when {
                            !e.translatorTeam.isNullOrBlank() -> "RUS (${e.translatorTeam})"
                            e.hasTranslation || e.sourceKind == SgwSourceKind.TRANSLATION -> "RUS"
                            else -> ""
                        }
                        cloudList.add(
                            RomEntry(
                                id = "sgw_${e.platform.name.lowercase(Locale.ROOT)}_${e.id}_${e.translationReleaseId ?: 0}",
                                title = e.title,
                                fileName = fn,
                                path = "sgw://${e.platform.name}/${e.id}/${e.translationReleaseId ?: 0}",
                                system = sys,
                                fileSizeBytes = e.fileSizeBytes,
                                modTag = tag,
                                isCloudSgw = true,
                                sgwId = e.id,
                                sgwDownloadUrl = e.downloadUrl,
                                sgwCoverUrl = e.coverUrl.orEmpty(),
                                sgwTranslatorTeam = e.translatorTeam.orEmpty(),
                            )
                        )
                    }
                    local + cloudList
                }
                val sgwUpdatesMap = remember(sgwSnapshot.updates, autoCheckGameUpdates) {
                    if (autoCheckGameUpdates) {
                        sgwSnapshot.updates.associateBy { it.localRom.path }
                    } else {
                        emptyMap()
                    }
                }
                val continuePlayingRoms = remember(allDisplayRoms) {
                    allDisplayRoms
                        .filter { it.lastPlayedMs > 0L }
                        .sortedByDescending { it.lastPlayedMs }
                        .take(10)
                }
                val (availableModOptions, totalModRomsCount) = remember(allDisplayRoms) {
                    val counts = LinkedHashMap<String, Int>()
                    var total = 0
                    for (rom in allDisplayRoms) {
                        val tags = RomModTagExtractor.extractModTags(rom.fileName, rom.title, rom.modTag)
                        val effectiveTags = if (tags.isNotEmpty()) {
                            tags
                        } else if (rom.modTag.isNotBlank()) {
                            listOf(rom.modTag)
                        } else {
                            emptyList()
                        }
                        if (effectiveTags.isNotEmpty()) {
                            total++
                            for (tag in effectiveTags) {
                                counts[tag] = (counts[tag] ?: 0) + 1
                            }
                        }
                    }
                    RomModTagExtractor.sortModFilterOptions(counts) to total
                }
                val filteredRoms = remember(
                    allDisplayRoms,
                    filterState.value,
                    modFilterState.value,
                    sortModeState.value,
                    sortAscendingState.value,
                    searchQueryState.value,
                    confirmedRaIdsState.value,
                    romsWithSavesState.value,
                    installedMetaByPathState.value,
                ) {
                    val q = searchQueryState.value.trim().lowercase(Locale.ROOT)
                    allDisplayRoms
                        .filter { rom ->
                            val matchesFilter = when (filterState.value) {
                                RomFilter.ALL -> true
                                RomFilter.FAVORITES -> rom.isFavorite
                                RomFilter.RECENTLY_PLAYED -> rom.lastPlayedMs > 0L
                                RomFilter.UNPLAYED -> rom.lastPlayedMs == 0L && rom.playTimeSeconds == 0L
                                RomFilter.HAS_SAVES -> rom.hasSaveState || rom.path in romsWithSavesState.value
                                RomFilter.EXO_COLLECTIONS -> rom.isExo || rom.isExoCollection
                                RomFilter.MS_DOS,
                                RomFilter.MSX,
                                RomFilter.MSX2,
                                RomFilter.MSX2_PLUS,
                                RomFilter.MSX_TURBO_R,
                                RomFilter.WINDOWS_3X,
                                RomFilter.WINDOWS_9X,
                                RomFilter.IBM_PCJR,
                                RomFilter.TANDY_VIS,
                                RomFilter.SPECTRAVIDEO_SV318 -> filterState.value.matchesSystem(rom.system)
                                RomFilter.RUS_TRANSLATIONS -> {
                                    val meta = installedMetaByPathState.value[rom.path]
                                    SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                                        SgwVersionMatcher.hasTranslationMarker(rom.modTag) ||
                                        meta?.sourceKind == SgwSourceKind.TRANSLATION.name ||
                                        meta?.isStormTeam == true
                                }
                                RomFilter.WITH_RETRO_ACHIEVEMENTS -> rom.id in confirmedRaIdsState.value
                            }
                            val romTags = RomModTagExtractor.extractModTags(rom.fileName, rom.title, rom.modTag)
                                .ifEmpty { if (rom.modTag.isNotBlank()) listOf(rom.modTag) else emptyList() }
                            val matchesMod = RomModTagExtractor.matchesModFilter(romTags, modFilterState.value)
                            val matchesQuery = q.isEmpty() ||
                                rom.title.lowercase(Locale.ROOT).contains(q) ||
                                rom.fileName.lowercase(Locale.ROOT).contains(q) ||
                                rom.system.label.lowercase(Locale.ROOT).contains(q) ||
                                rom.modTag.lowercase(Locale.ROOT).contains(q)
                            matchesFilter && matchesMod && matchesQuery
                        }
                        .let { list ->
                            val sorted = when (sortModeState.value) {
                                RomSortMode.TITLE -> list.sortedBy { it.title.lowercase(Locale.ROOT) }
                                RomSortMode.RECENT -> list.sortedBy { it.lastPlayedMs }
                                RomSortMode.PLATFORM -> list.sortedWith(compareBy({ it.system.ordinal }, { it.title.lowercase(Locale.ROOT) }))
                                RomSortMode.PLAY_TIME -> list.sortedBy { it.playTimeSeconds }
                            }
                            if (sortAscendingState.value) sorted else sorted.asReversed()
                        }
                }

                LaunchedEffect(allDisplayRoms, sgwSnapshot.fetchedAtEpochMs) {
                    refreshCoverMap(allDisplayRoms)
                    refreshConfirmedRaBadges(allDisplayRoms, sgwSnapshot)
                }

                LaunchedEffect(romsState.value, continuePlayingRoms) {
                    val (savedPaths, qrHasSave, qrTimestamp) = withContext(Dispatchers.IO) {
                        val set = romsState.value.filter { rom ->
                            rom.hasSaveState ||
                                (0..10).any { slot -> RomRepository.getStateFile(this@MainActivity, rom.path, slot).exists() }
                        }.mapTo(HashSet()) { it.path }

                        val topRom = continuePlayingRoms.firstOrNull()
                        var hasQuickSave = false
                        var quickTs: Long? = null
                        if (topRom != null) {
                            val candidateFiles = (0..10)
                                .map { slot -> RomRepository.getStateFile(this@MainActivity, topRom.path, slot) }
                                .filter { it.isFile && it.length() > 0L }
                            val newest = candidateFiles.maxByOrNull { it.lastModified() }
                            if (newest != null) {
                                hasQuickSave = true
                                quickTs = newest.lastModified()
                            } else if (topRom.hasSaveState) {
                                hasQuickSave = true
                            }
                        }
                        Triple(set, hasQuickSave, quickTs)
                    }
                    romsWithSavesState.value = savedPaths
                    quickResumeHasSaveState.value = qrHasSave
                    quickResumeTimestampState.value = qrTimestamp
                }

                val activeTvMode = TvCalibrationMode.fromId(WindosPrefs.tvCalibrationModeState.value)
                val tvBgActive = WindosPrefs.tvCalibrationAsBackgroundState.value && activeTvMode != TvCalibrationMode.OFF

                Box(modifier = Modifier.fillMaxSize()) {
                    if (tvBgActive) {
                        StormTvCalibrationBackgroundLayer(
                            mode = activeTvMode,
                            enabled = true,
                            opacity = if (watermelon.isDark) 0.52f else 0.38f,
                            isDarkTheme = watermelon.isDark,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    RomBrowserScreen(
                    roms = filteredRoms,
                    continuePlayingRoms = continuePlayingRoms,
                    quickResumeHasSave = quickResumeHasSaveState.value,
                    quickResumeSaveTimestampMs = quickResumeTimestampState.value,
                    boxArtMap = boxArtMap,
                    installedMetaByPath = installedMetaByPathState.value,
                    confirmedRaIds = confirmedRaIdsState.value,
                    gameUpdatesMap = sgwUpdatesMap,
                    filter = filterState.value,
                    modFilter = modFilterState.value,
                    availableModOptions = availableModOptions,
                    totalModRomsCount = totalModRomsCount,
                    sortMode = sortModeState.value,
                    sortAscending = sortAscendingState.value,
                    viewMode = viewModeState.value,
                    searchQuery = searchQueryState.value,
                    isScanning = isScanningState.value,
                        hasConfiguredFolders = WindosPrefs.romFoldersState.value.isNotEmpty(),
                    hasRomSearchDirectories = WindosPrefs.romFoldersState.value.isNotEmpty() ||
                        romsState.value.isNotEmpty() ||
                        hasAutoDiscoveredFoldersState.value,
                    hasUpdateAvailable = latestUpdateState.value != null,
                    availableAppVersion = latestUpdateState.value?.primary?.version,
                    onSearchQueryChange = { searchQueryState.value = it },
                    onFilterChange = { f ->
                        filterState.value = f
                        WindosPrefs.romFilterState.value = f
                        if (f == RomFilter.ALL) {
                            modFilterState.value = RomModFilter.NONE
                        }
                    },
                    onModFilterChange = { sel ->
                        modFilterState.value = if (modFilterState.value == sel) RomModFilter.NONE else sel
                    },
                    onSortChange = { m ->
                        if (m == sortModeState.value) {
                            sortAscendingState.value = !sortAscendingState.value
                        } else {
                            sortModeState.value = m
                            sortAscendingState.value = (m == RomSortMode.TITLE || m == RomSortMode.PLATFORM)
                            WindosPrefs.romSortModeState.value = m
                        }
                    },
                    onToggleViewMode = {
                        val next = if (viewModeState.value == RomViewMode.GRID) RomViewMode.LIST else RomViewMode.GRID
                        viewModeState.value = next
                        WindosPrefs.setRomViewMode(next)
                    },
                    onOpenCatalog = { openUpdates ->
                        openStormGamesWorld(openUpdates = openUpdates)
                    },
                    onUpdateRomFromSgw = { cand ->
                        openStormGamesWorld(
                            openUpdates = true,
                            highlightRomPath = cand.localRom.path,
                        )
                    },
                    onAddFolder = {
                        folderPicker.launch(
                            DocumentsContract.buildDocumentUri(
                                "com.android.externalstorage.documents",
                                "primary:GAMES",
                            )
                        )
                    },
                    onAddVolumePath = { volPath ->
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && !android.os.Environment.isExternalStorageManager()) {
                            runCatching {
                                val permIntent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")).apply { addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY) }
                                if (runCatching { startActivity(permIntent) }.isFailure) {
                                    runCatching { startActivity(Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply { addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY) }) }
                                }
                            }
                        } else {
                            WindosPrefs.setRomFolders((WindosPrefs.romFoldersState.value + volPath).distinct())
                            rescanLibrary()
                        }
                    },
                    onOpenSingleFile = { singleFilePicker.launch(arrayOf("*/*")) },
                    onRandomRom = {
                        val pool = filteredRoms.ifEmpty { romsState.value }
                        val picked = pool.randomOrNull()
                        if (picked != null) {
                            launchRom(picked)
                        } else {
                            Toast.makeText(this@MainActivity, getString(R.string.no_roms_found), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRefresh = { rescanLibrary() },
                    onCheckUpdates = { runManualUpdateCheck() },
                    onOpenMultiplayer = { showMultiplayerDialogState.value = true },
                    onOpenPlayerStats = { showPlayerStatsDialogState.value = true },
                    onReportProblem = { showReportProblemDialogState.value = true },
                    onOpenSettings = {
                        runCatching {
                            val settingsIntent = Intent().setClassName(
                                this@MainActivity,
                                "com.stormwindos.emulator.ui.settings.SettingsActivity",
                            )
                            startActivity(settingsIntent)
                        }
                    },
                    onOpenUpdateDialog = {
                        val st = StormUpdateSession.state.value
                        if (st is UpdateDownloadState.Downloading || st is UpdateDownloadState.Ready) {
                            StormUpdateSession.showForeground()
                        } else {
                            showUpdateDialogState.value = true
                        }
                    },
                    onLaunchRom = { launchRom(it) },
                    onOpenRomDetails = { rom ->
                        startActivity(RomDetailsActivity.createIntent(this@MainActivity, rom))
                    },
                    onToggleFavorite = { rom ->
                        val updated = romsState.value.map {
                            if (it.path == rom.path) it.copy(isFavorite = !it.isFavorite) else it
                        }
                        romsState.value = updated
                        WindosPrefs.saveCachedRoms(updated)
                    },
                    onSendSaveFile = { rom -> shareSaveFile(rom) },
                    onImportSaveFile = { rom ->
                        pendingImportSaveTargetRom = rom
                        saveImportPicker.launch(arrayOf("*/*"))
                    },
                    onPickCustomCover = { rom ->
                        pendingCoverRom = rom
                        coverPicker.launch(arrayOf("image/*"))
                    },
                    onClearCustomCover = { rom -> clearCustomCover(rom) },
                    onDeleteRom = { rom -> deleteLocalRom(rom) },
                    hasCustomCover = { rom ->
                        val customFile = File(com.stormwindos.emulator.data.StormUserStorage.peekSubdir(this@MainActivity, "covers/custom"), "${rom.id}.png")
                        customFile.isFile && customFile.length() > 0L
                    },
                    tvBackgroundActive = tvBgActive,
                    onRegisterFocusCycle = { cb -> onCycleFocusBlock = cb },
                )
                }

                pendingImportSaveConfirmState.value?.let { (targetRom, importUri) ->
                    val colors = watermelon
                    StormModalDialog(
                        onDismissRequest = { pendingImportSaveConfirmState.value = null },
                        showBottomBackButton = true,
                        maxWidth = 390.dp,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = stringResource(R.string.rom_save_file_import_title),
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.rom_save_file_import_message, targetRom.title),
                                    color = colors.text2,
                                    fontFamily = Manrope,
                                    fontSize = 13.sp,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surface2)
                                            .clickable { pendingImportSaveConfirmState.value = null }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.red)
                                            .clickable {
                                                pendingImportSaveConfirmState.value = null
                                                importSaveFile(targetRom, importUri)
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.ok), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                val sessionDownloadState by StormUpdateSession.state.collectAsState()
                val sessionBackgrounded by StormUpdateSession.isBackgrounded.collectAsState()
                val updateRes = latestUpdateState.value
                val showProgModal = activeProgressVersionState.value != null &&
                    !sessionBackgrounded &&
                    sessionDownloadState !is UpdateDownloadState.Idle

                if (showProgModal) {
                    StormUpdateProgressDialog(
                        version = activeProgressVersionState.value ?: updateRes?.primary?.version.orEmpty(),
                        downloadState = sessionDownloadState,
                        onMoveToBackground = { StormUpdateSession.moveToBackground() },
                        onCancelDownload = {
                            StormUpdateSession.cancelDownload()
                            activeProgressVersionState.value = null
                        },
                        onInstallApk = { apk ->
                            StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk)
                        },
                    )
                } else if (showUpdateDialogState.value && updateRes != null) {
                    val preferredSrc = prefs.getString("update_source_pref", "auto") ?: "auto"
                    StormUpdateDialog(
                        release = updateRes.primary,
                        stormRelease = updateRes.stormRelease,
                        githubRelease = updateRes.githubRelease,
                        preferredSource = preferredSrc,
                        downloadState = sessionDownloadState,
                        onStartDownload = { selectedRel ->
                            activeProgressVersionState.value = selectedRel.version
                            showUpdateDialogState.value = false
                            StormUpdateSession.startDownload(this@MainActivity, updateRes, selectedRel)
                        },
                        onInstallApk = { apk ->
                            StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk)
                        },
                        onSkipVersion = {
                            prefs.edit().putString("skipped_update_version", updateRes.primary.version).apply()
                            showUpdateDialogState.value = false
                        },
                        onDismiss = { showUpdateDialogState.value = false },
                    )
                }

                updateInfoDialogState.value?.let { (infoMode, infoMsg) ->
                    StormUpdateInfoDialog(
                        mode = infoMode,
                        message = infoMsg,
                        onRetry = if (infoMode == StormUpdateInfoMode.ERROR) {
                            { runManualUpdateCheck() }
                        } else null,
                        onDismiss = { updateInfoDialogState.value = null },
                    )
                }

                if (showStoragePermissionPromptState.value) {
                    com.stormwindos.emulator.ui.common.StoragePermissionPromptDialog(
                        onAllow = {
                            pendingStorageMarkPrompted?.invoke()
                            pendingStorageMarkPrompted = null
                            showStoragePermissionPromptState.value = false
                            launchStoragePermissionRequest()
                        },
                        onLater = {
                            pendingStorageMarkPrompted?.invoke()
                            pendingStorageMarkPrompted = null
                            showStoragePermissionPromptState.value = false
                        },
                    )
                }

                if (showMultiplayerDialogState.value) {
                    MultiplayerDialog(
                        nativeHandle = 0L,
                        onDismiss = { showMultiplayerDialogState.value = false },
                    )
                }

                if (showPlayerStatsDialogState.value) {
                    PlayerStatsModalDialog(
                        roms = romsState.value,
                        onLaunchRom = { rom ->
                            showPlayerStatsDialogState.value = false
                            launchRom(rom)
                        },
                        onDismiss = { showPlayerStatsDialogState.value = false },
                    )
                }

                if (showReportProblemDialogState.value) {
                    ReportProblemModalDialog(
                        onCopyDiagnostics = { copyDeviceDiagnostics() },
                        onOpenIssues = {
                            showReportProblemDialogState.value = false
                            runCatching {
                                startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/ReiKatari/STORM_WINDOS/issues"),
                                    )
                                )
                            }
                        },
                        onDismiss = { showReportProblemDialogState.value = false },
                    )
                }
            }
        }

        lastKnownStoragePermGranted = com.stormwindos.emulator.data.StormUserStorage.hasStoragePermission(this)
        checkAndRequestStoragePermission()
        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
            openRomFromUri(intent.data!!)
        } else {
            rescanLibrary()
            checkUpdatesOnLaunch()
        }
    }

    override fun onResume() {
        super.onResume()
        val nowGranted = com.stormwindos.emulator.data.StormUserStorage.hasStoragePermission(this)
        com.stormwindos.emulator.data.StormUserStorage.ensureAndMigrateAsync(this, force = true)
        if (nowGranted && !lastKnownStoragePermGranted) {
            lastKnownStoragePermGranted = true
            rescanLibrary()
        } else {
            lastKnownStoragePermGranted = nowGranted
        }
        supportActionBar?.hide()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
        installedMetaByPathState.value = WindosPrefs.getSgwInstalledMeta()
        val cached = WindosPrefs.getCachedRoms()
        romsState.value = cached
        refreshCoverMap(cached)
        StormGamesWorldViewModel.recomputeSharedUpdates(cached)
        rescanLibrary()
    }

    private fun checkAndRequestStoragePermission() {
        if (com.stormwindos.emulator.data.StormUserStorage.hasStoragePermission(this)) return
        val prefs = getSharedPreferences("storm_storage_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("storage_all_files_prompted", false)) return
        window?.decorView?.post {
            if (isFinishing || isDestroyed) return@post
            if (com.stormwindos.emulator.data.StormUserStorage.hasStoragePermission(this)) return@post
            if (prefs.getBoolean("storage_all_files_prompted", false)) return@post
            val markPrompted = {
                prefs.edit().putBoolean("storage_all_files_prompted", true).commit()
            }
            showStoragePermissionPromptDialog(markPrompted)
        }
    }

    private fun showStoragePermissionPromptDialog(markPrompted: () -> Boolean) {
        pendingStorageMarkPrompted = markPrompted
        showStoragePermissionPromptState.value = true
    }

    private fun launchStoragePermissionRequest() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                runCatching {
                    startActivity(
                        Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
                        }
                    )
                }
            }
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ),
                4033,
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window?.decorView?.post { AppThemeManager.applyImmersiveFullscreen(this) }
        }
    }

    private fun rescanLibrary() {
        rescanJob?.cancel()
        rescanJob = lifecycleScope.launch {
            isScanningState.value = true
            try {
                val hasAuto = withContext(Dispatchers.IO) {
                    RomRepository.discoverAutoPlatformFolders().isNotEmpty()
                }
                hasAutoDiscoveredFoldersState.value = hasAuto
                val scanned = RomRepository.scanFolders(this@MainActivity)
                withContext(Dispatchers.IO) {
                    if (!isScanningState.value) WindosPrefs.pruneMissingCachedRoms(this@MainActivity) else WindosPrefs.getCachedRoms()
                }
                installedMetaByPathState.value = WindosPrefs.getSgwInstalledMeta()
                romsState.value = scanned
                StormGamesWorldViewModel.recomputeSharedUpdates(scanned)
                checkSgwGameUpdates(scanned)
            } finally {
                isScanningState.value = false
            }
        }
    }

    private fun checkSgwGameUpdates(roms: List<RomEntry>) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (!prefs.getBoolean("auto_check_game_updates", true)) {
            return
        }
        if (roms.isEmpty()) {
            StormGamesWorldViewModel.recomputeSharedUpdates(emptyList())
            return
        }
        sgwUpdateCheckJob?.cancel()
        sgwUpdateCheckJob = lifecycleScope.launch {
            StormGamesWorldViewModel.refreshSharedCatalog(roms, forceRefresh = false)
        }
    }

    private fun refreshCoverMap(roms: List<RomEntry>) {
        val coversDir = com.stormwindos.emulator.data.StormUserStorage.peekSubdir(this, "covers/custom")
        val next = HashMap<String, String>(roms.size)
        val missing = ArrayList<RomEntry>()
        for (rom in roms) {
            val customById = File(coversDir, "${rom.id}.png")
            val cached = when {
                customById.isFile && customById.length() > 128L -> customById.absolutePath
                !rom.coverPath.isNullOrBlank() && File(rom.coverPath).let { it.isFile && it.length() > 128L } -> rom.coverPath
                else -> BoxArtRepository.getCachedBoxArtPath(this, rom, allowLibretro = true, allowRa = true)
            }
            if (!cached.isNullOrBlank()) {
                next[rom.path] = cached
            } else {
                missing.add(rom)
            }
        }
        val activePaths = roms.mapTo(HashSet(roms.size)) { it.path }
        boxArtMap.keys.toList().forEach { key ->
            if (key !in activePaths) boxArtMap.remove(key)
        }
        boxArtMap.putAll(next)

        if (missing.isEmpty()) return
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        val useLibretro = prefs.getBoolean("enable_libretro_covers", true)
        val useRa = prefs.getBoolean("enable_ra_covers", true)
        if (!useLibretro && !useRa) return

        coverFetchJob?.cancel()
        coverFetchJob = lifecycleScope.launch(Dispatchers.IO) {
            val sem = Semaphore(4)
            coroutineScope {
                missing.map { rom ->
                    async {
                        sem.withPermit {
                            val resolved = BoxArtRepository.fetchOrGetBoxArt(
                                context = this@MainActivity,
                                rom = rom,
                                useLibretro = useLibretro,
                                useRa = useRa,
                                forceRefresh = false,
                            )
                            if (!resolved.isNullOrBlank()) {
                                withContext(Dispatchers.Main) {
                                    boxArtMap[rom.path] = resolved
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
        }
    }

    private fun refreshConfirmedRaBadges(
        roms: List<RomEntry>,
        sgwSnapshot: com.stormwindos.emulator.sgw.SgwCatalogSnapshot,
    ) {
        if (roms.isEmpty()) {
            confirmedRaIdsState.value = emptySet()
            return
        }
        val immediate = HashSet<String>(confirmedRaIdsState.value)
        val sgwRaEntries = (sgwSnapshot.allMainGames + sgwSnapshot.translations).filter { it.hasRetroAchievements }
        val metaMap = installedMetaByPathState.value
        for (rom in roms) {
            val meta = metaMap[rom.path]
            val norm = com.stormwindos.emulator.sgw.SgwVersionMatcher.normalizeTitle(rom.fileName)
                .ifBlank { com.stormwindos.emulator.sgw.SgwVersionMatcher.normalizeTitle(rom.title) }
            val matchedSgw = sgwRaEntries.any { e ->
                e.platform.toConsoleSystem() == rom.system && (
                    (meta != null && meta.gameId > 0 && meta.gameId == e.id) ||
                        (!e.fileName.isNullOrBlank() && e.fileName.equals(rom.fileName, ignoreCase = true)) ||
                        (norm.isNotBlank() && e.normalizedTitle == norm)
                    )
            }
            if (matchedSgw) immediate.add(rom.id)
        }
        confirmedRaIdsState.value = immediate

        if (!com.stormwindos.emulator.data.RetroAchievementsClient.isLoggedIn()) return
        val toProbe = roms.filter { it.id !in immediate }
        if (toProbe.isEmpty()) return

        raConfirmJob?.cancel()
        raConfirmJob = lifecycleScope.launch(Dispatchers.IO) {
            val sem = Semaphore(3)
            val discovered = HashSet<String>(immediate)
            coroutineScope {
                toProbe.map { rom ->
                    async {
                        sem.withPermit {
                            val file = File(rom.path)
                            if (file.isFile && file.length() > 0L) {
                                val hash = com.stormwindos.emulator.data.RetroAchievementsClient.computeRaHash(file)
                                if (hash.length == 32 && com.stormwindos.emulator.data.RetroAchievementsClient.lookupGameId(hash) > 0) {
                                    synchronized(discovered) { discovered.add(rom.id) }
                                }
                            }
                        }
                    }
                }.awaitAll()
            }
            withContext(Dispatchers.Main) {
                confirmedRaIdsState.value = confirmedRaIdsState.value + discovered
            }
        }
    }

    private fun deleteLocalRom(rom: RomEntry) {
        if (rom.isCloudSgw) return
        lifecycleScope.launch(Dispatchers.IO) {
            val deleted = runCatching {
                if (rom.path.startsWith("content://", ignoreCase = true)) {
                    DocumentFile.fromSingleUri(this@MainActivity, Uri.parse(rom.path))?.delete() == true
                } else {
                    val target = File(rom.path)
                    if (!target.exists()) true else target.delete()
                }
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (deleted) {
                    boxArtMap.remove(rom.path)
                    val updated = romsState.value.filterNot { it.path == rom.path }
                    romsState.value = updated
                    WindosPrefs.saveCachedRoms(updated)
                    Toast.makeText(this@MainActivity, getString(R.string.delete_game_ok, rom.title), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, getString(R.string.delete_game_fail), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun clearCustomCover(rom: RomEntry) {
        lifecycleScope.launch(Dispatchers.IO) {
            val customFile = File(com.stormwindos.emulator.data.StormUserStorage.peekSubdir(this@MainActivity, "covers/custom"), "${rom.id}.png")
            val removed = customFile.exists() && customFile.delete()
            withContext(Dispatchers.Main) {
                boxArtMap.remove(rom.path)
                val updated = romsState.value.map {
                    if (it.path == rom.path) it.copy(coverPath = null) else it
                }
                romsState.value = updated
                WindosPrefs.saveCachedRoms(updated)
                if (removed) {
                    Toast.makeText(this@MainActivity, getString(R.string.custom_cover_removed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun shareSaveFile(rom: RomEntry) {
        val stateFile = (0..10)
            .map { RomRepository.getStateFile(this, rom.path, it) }
            .firstOrNull { it.isFile && it.length() > 0L }
        if (stateFile == null) {
            Toast.makeText(this, getString(R.string.rom_save_file_missing), Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", stateFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.rom_save_file_share_chooser)))
        }.onFailure {
            Toast.makeText(this, getString(R.string.rom_save_file_share_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun importSaveFile(rom: RomEntry, uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val target = RomRepository.getStateFile(this@MainActivity, rom.path, 0)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { out -> input.copyTo(out) }
                } != null && target.length() > 0L
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (ok) {
                    romsWithSavesState.value = romsWithSavesState.value + rom.path
                    Toast.makeText(this@MainActivity, getString(R.string.rom_save_file_import_success), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, getString(R.string.rom_save_file_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openStormGamesWorld(openUpdates: Boolean = false, highlightRomPath: String? = null) {
        val intent = Intent(this, StormGamesWorldActivity::class.java).apply {
            if (openUpdates) {
                putExtra(StormGamesWorldActivity.EXTRA_INITIAL_TAB, SgwStoreTab.UPDATES.name)
            }
            if (!highlightRomPath.isNullOrBlank()) {
                putExtra(StormGamesWorldActivity.EXTRA_HIGHLIGHT_ROM_PATH, highlightRomPath)
            }
        }
        startActivity(intent)
    }

    private fun openRomFromUri(uri: Uri) {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }.onFailure {
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
        lifecycleScope.launch {
            val entry = withContext(Dispatchers.IO) { materializeOrLocateRom(uri) }
            if (entry != null) {
                val updated = (romsState.value.filterNot { it.path == entry.path } + entry)
                    .sortedBy { it.title.lowercase(Locale.ROOT) }
                romsState.value = updated
                WindosPrefs.saveCachedRoms(updated)
                launchRom(entry)
            } else {
                Toast.makeText(this@MainActivity, getString(R.string.toast_unsupported_rom), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun materializeOrLocateRom(uri: Uri): RomEntry? {
        fun isAcceptedName(name: String): Boolean {
            val low = name.lowercase(Locale.ROOT)
            if (low.endsWith(".tar.gz") || low.endsWith(".tar.bz2") || low.endsWith(".tar.xz")) return true
            return low.substringAfterLast('.', "") in ACCEPTED_ROM_EXTENSIONS
        }
        if (uri.scheme == "file") {
            val f = uri.path?.let(::File)?.takeIf { it.isFile } ?: return null
            if (!isAcceptedName(f.name)) return null
            return buildRomEntryForFile(f)
        }
        val displayName = resolveDisplayName(uri) ?: return null
        if (!isAcceptedName(displayName)) return null

        val destDir = RomRepository.getGuaranteedWritableRomsDir(this)
        val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val destFile = File(destDir, safeName)
        val ok = runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { out -> input.copyTo(out) }
            } != null && destFile.length() > 0L
        }.getOrDefault(false)
        if (!ok) return null
        return buildRomEntryForFile(destFile)
    }

    private fun buildRomEntryForFile(file: File): RomEntry {
        val detected = NativeCore.nativeDetectPlatform(file.absolutePath)
        val sys = ConsoleSystem.fromPlatform(detected)
        val modTag = RomModTagExtractor.extractModTags(file.name, file.nameWithoutExtension).firstOrNull().orEmpty()
        val cleanTitle = file.nameWithoutExtension
            .replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
            .trim()
            .ifBlank { file.nameWithoutExtension }
        val idBytes = MessageDigest.getInstance("SHA-1").digest(file.absolutePath.toByteArray(Charsets.UTF_8))
        val id = idBytes.joinToString("") { "%02x".format(it) }
        return RomEntry(
            id = id,
            title = cleanTitle,
            fileName = file.name,
            path = file.absolutePath,
            system = sys,
            fileSizeBytes = file.length(),
            modTag = modTag,
            hasSaveState = RomRepository.getStateFile(this, file.absolutePath, 0).exists(),
            isExoCollection = RomRepository.isExoCollectionPath(file.absolutePath),
        )
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun resolveTreeUriToFilePath(treeUri: Uri): String? {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parts = docId.split(":")
            val type = parts.firstOrNull().orEmpty()
            val rel = parts.getOrNull(1).orEmpty()
            val candidate = if (type.equals("primary", ignoreCase = true)) {
                if (rel.isBlank()) Environment.getExternalStorageDirectory()
                else File(Environment.getExternalStorageDirectory(), rel)
            } else if (type.isNotBlank()) {
                if (rel.isBlank()) File("/storage/$type")
                else File("/storage/$type/$rel")
            } else {
                null
            }
            candidate?.takeIf { it.isDirectory }?.absolutePath
        }.getOrNull()
    }

    private fun launchRom(rom: RomEntry) {
        runCatching {
            val intent = Intent().setClassName(this, "com.stormwindos.emulator.ui.emulator.EmulatorActivity").apply {
                putExtra("extra_rom_json", json.encodeToString(rom))
                putExtra("rom_path", rom.path)
            }
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, getString(R.string.toast_core_start_fail), Toast.LENGTH_SHORT).show()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window?.decorView) && event.keyCode != KeyEvent.KEYCODE_BUTTON_B) {
            return super.dispatchKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> if (onCycleFocusBlock?.invoke(-1) == true) return true
                KeyEvent.KEYCODE_BUTTON_R1 -> if (onCycleFocusBlock?.invoke(1) == true) return true
                KeyEvent.KEYCODE_TAB -> if (onCycleFocusBlock?.invoke(if (event.isShiftPressed) -1 else 1) == true) return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent?): Boolean {
        if (isSoftwareKeyboardVisible(window?.decorView)) {
            return super.dispatchGenericMotionEvent(event)
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun runManualUpdateCheck() {
        lifecycleScope.launch {
            val prefs = PreferenceManager.getDefaultSharedPreferences(this@MainActivity)
            val preferredSource = prefs.getString("update_source_pref", "auto") ?: "auto"
            val updateChannel = prefs.getString("update_channel", "stable") ?: "stable"
            when (
                val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                    preferredSource = preferredSource,
                    updateChannel = updateChannel,
                )
            ) {
                is UpdateCheckResult.Available -> {
                    latestUpdateState.value = res.bundle
                    showUpdateDialogState.value = true
                }
                is UpdateCheckResult.UpToDate -> {
                    updateInfoDialogState.value = StormUpdateInfoMode.UP_TO_DATE to null
                }
                is UpdateCheckResult.Error -> {
                    updateInfoDialogState.value = StormUpdateInfoMode.ERROR to res.message
                }
            }
        }
    }

    private fun checkUpdatesOnLaunch() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (!prefs.getBoolean("auto_check_updates", true)) return
        val preferredSource = prefs.getString("update_source_pref", "auto") ?: "auto"
        val updateChannel = prefs.getString("update_channel", "stable") ?: "stable"
        val skipped = prefs.getString("skipped_update_version", "") ?: ""
        lifecycleScope.launch {
            val res = StormUpdateMirrorClient.checkLatestUpdate(
                preferredSource = preferredSource,
                updateChannel = updateChannel,
            )
            if (res != null && res.primary.version != skipped) {
                latestUpdateState.value = res
                showUpdateDialogState.value = true
            }
        }
    }

    private fun copyDeviceDiagnostics() {
        val cleanVer = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V").ifBlank { "1.10.0" }
        val vkSupported = (packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION) || packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL) || java.io.File("/system/lib64/libvulkan.so").exists() || java.io.File("/system/lib/libvulkan.so").exists())
        val vkStatus = getString(if (vkSupported) R.string.v780_diagnostics_vulkan_supported else R.string.v780_diagnostics_vulkan_unsupported)
        val diag = buildString {
            appendLine("STORM WINDOS $cleanVer")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABI: ${WindosPrefs.detectedPrimaryAbi} | RAM: ${WindosPrefs.detectedTotalRamMb} MB")
            appendLine("Vulkan: $vkStatus")
            appendLine("ROMs: ${romsState.value.size} | Folders: ${WindosPrefs.romFoldersState.value.size}")
        }.trimEnd()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("STORM WINDOS Diagnostics", diag))
        Toast.makeText(this, getString(R.string.v780_about_copy_diagnostics_success), Toast.LENGTH_SHORT).show()
    }
}

@androidx.compose.runtime.Composable
private fun PlayerStatsModalDialog(
    roms: List<RomEntry>,
    onLaunchRom: (RomEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val totalGames = roms.size
    val favoritesCount = remember(roms) { roms.count { it.isFavorite } }
    val totalPlaySec = remember(roms) { roms.sumOf { it.playTimeSeconds } }
    val totalPlayStr = remember(totalPlaySec, hoursUnit, minutesUnit) {
        formatPlayTime(totalPlaySec, hoursUnit, minutesUnit).ifBlank { "0$minutesUnit" }
    }
    val systemCounts = remember(roms) {
        roms.groupingBy { it.system }.eachCount().entries.sortedByDescending { it.value }
    }
    val topPlayed = remember(roms) {
        roms.filter { it.playTimeSeconds > 0L }.sortedByDescending { it.playTimeSeconds }.take(5)
    }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 440.dp,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.feature_stats_menu_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                WatermelonRowSeparator()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.stats_total_games_fmt, totalGames),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.stats_favorites_count_fmt, favoritesCount),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 12.5.sp,
                    )
                    Text(
                        text = "${stringResource(R.string.stats_total_playtime)}: $totalPlayStr",
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (systemCounts.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_systems_breakdown).uppercase(Locale.ROOT),
                        color = colors.text3,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        systemCounts.forEach { (sys, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.surface2)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = sys.fullName,
                                    color = colors.text,
                                    fontFamily = Manrope,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = count.toString(),
                                    color = Color(sys.accentHex),
                                    fontFamily = WatermelonMono,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (topPlayed.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.stats_top_played).uppercase(Locale.ROOT),
                        color = colors.text3,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topPlayed.forEach { rom ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.surface2)
                                    .clickable { onLaunchRom(rom) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = rom.title,
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatPlayTime(rom.playTimeSeconds, hoursUnit, minutesUnit),
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ReportProblemModalDialog(
    onCopyDiagnostics: () -> Unit,
    onOpenIssues: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormModalDialog(
        onDismissRequest = onDismiss,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.BugReport, contentDescription = null, tint = colors.red, modifier = Modifier.size(22.dp))
                    Text(
                        text = stringResource(R.string.feature_problem_report_menu_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.report_problem_desc),
                    color = colors.text2,
                    fontFamily = Manrope,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable(onClick = onCopyDiagnostics)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = colors.green, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.v780_about_copy_diagnostics_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.green)
                        .clickable(onClick = onOpenIssues)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.report_problem_open_github),
                        color = Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
