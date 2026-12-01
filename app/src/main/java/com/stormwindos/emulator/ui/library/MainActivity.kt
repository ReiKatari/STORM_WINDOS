package com.stormwindos.emulator.ui.library

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.OpenableColumns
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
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
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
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
import com.stormwindos.emulator.ui.romdetails.RomDetailsActivity
import com.stormwindos.emulator.ui.sgw.SgwStoreTab
import com.stormwindos.emulator.ui.sgw.StormGamesWorldActivity
import com.stormwindos.emulator.ui.sgw.StormGamesWorldViewModel
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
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
import kotlinx.coroutines.launch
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
        val ACCEPTED_ROM_EXTENSIONS = setOf(
            "zip", "dosz", "exe", "com", "bat", "img", "vhd", "iso", "cue", "chd",
            "rom", "mx1", "mx2", "dsk", "cas", "m3u", "7z",
        )
    }

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private val romsState = mutableStateOf<List<RomEntry>>(emptyList())
    private val installedMetaByPathState = mutableStateOf<Map<String, SgwInstalledMeta>>(emptyMap())
    private val romsWithSavesState = mutableStateOf<Set<String>>(emptySet())
    private val boxArtMap = mutableStateMapOf<String, String>()
    private val confirmedRaIdsState = mutableStateOf<Set<String>>(emptySet())
    private val filterState = mutableStateOf(RomFilter.ALL)
    private val raOnlyFilterState = mutableStateOf(false)
    private val modFilterState = mutableStateOf<RomModFilter>(RomModFilter.NONE)
    private val sortModeState = mutableStateOf(RomSortMode.TITLE)
    private val sortAscendingState = mutableStateOf(true)
    private val viewModeState = mutableStateOf(RomViewMode.GRID)
    private val searchQueryState = mutableStateOf("")
    private val isScanningState = mutableStateOf(false)
    private val latestUpdateState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val showUpdateDialogState = mutableStateOf(false)
    private val activeProgressVersionState = mutableStateOf<String?>(null)
    private val updateInfoDialogState = mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null)

    private var sgwUpdateCheckJob: Job? = null
    private var pendingCoverRom: RomEntry? = null
    private var pendingImportSaveTargetRom: RomEntry? = null
    private val pendingImportSaveConfirmState = mutableStateOf<Pair<RomEntry, Uri>?>(null)
    private val quickResumeHasSaveState = mutableStateOf(false)
    private val quickResumeTimestampState = mutableStateOf<Long?>(null)

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            val resolvedPath = resolveTreeUriToFilePath(uri)
            if (resolvedPath != null) {
                WindosPrefs.setRomFolders(WindosPrefs.romFoldersState.value + resolvedPath)
                rescanLibrary()
            } else {
                Toast.makeText(this, getString(R.string.err_rom_dir_readonly), Toast.LENGTH_SHORT).show()
            }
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
                val dest = File(File(filesDir, "custom_covers").apply { mkdirs() }, "${rom.id}.png")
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
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        AppThemeManager.applyEdgeToEdgeTheme(this)

        lifecycleScope.launch(Dispatchers.IO) {
            ShaderRepository.ensureExtracted(this@MainActivity)
        }

        filterState.value = WindosPrefs.romFilterState.value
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
                val sgwSnapshot by StormGamesWorldViewModel.sharedSnapshot.collectAsState()
                val sgwUpdatesMap = remember(sgwSnapshot.updates, autoCheckGameUpdates) {
                    if (autoCheckGameUpdates) {
                        sgwSnapshot.updates.associateBy { it.localRom.path }
                    } else {
                        emptyMap()
                    }
                }
                val continuePlayingRoms = remember(romsState.value) {
                    romsState.value
                        .filter { it.lastPlayedMs > 0L }
                        .sortedByDescending { it.lastPlayedMs }
                        .take(10)
                }
                val (availableModOptions, totalModRomsCount) = remember(romsState.value) {
                    val counts = LinkedHashMap<String, Int>()
                    var total = 0
                    for (rom in romsState.value) {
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
                    romsState.value,
                    filterState.value,
                    raOnlyFilterState.value,
                    modFilterState.value,
                    sortModeState.value,
                    sortAscendingState.value,
                    searchQueryState.value,
                    confirmedRaIdsState.value,
                    romsWithSavesState.value,
                    installedMetaByPathState.value,
                ) {
                    val q = searchQueryState.value.trim().lowercase(Locale.ROOT)
                    romsState.value
                        .filter { rom ->
                            val matchesFilter = when (filterState.value) {
                                RomFilter.ALL -> true
                                RomFilter.FAVORITES -> rom.isFavorite
                                RomFilter.RECENTLY_PLAYED -> rom.lastPlayedMs > 0L
                                RomFilter.UNPLAYED -> rom.lastPlayedMs == 0L && rom.playTimeSeconds == 0L
                                RomFilter.HAS_SAVES -> rom.hasSaveState || rom.path in romsWithSavesState.value
                                RomFilter.MS_DOS -> rom.system == ConsoleSystem.MS_DOS
                                RomFilter.MSX -> rom.system == ConsoleSystem.MSX
                                RomFilter.MSX2 -> rom.system == ConsoleSystem.MSX2
                                RomFilter.MSX2_PLUS -> rom.system == ConsoleSystem.MSX2_PLUS
                                RomFilter.MSX_TURBO_R -> rom.system == ConsoleSystem.MSX_TURBO_R
                                RomFilter.WINDOWS_3X -> rom.system == ConsoleSystem.WINDOWS_3X
                                RomFilter.WINDOWS_9X -> rom.system == ConsoleSystem.WINDOWS_9X
                                RomFilter.RUS_TRANSLATIONS -> {
                                    val meta = installedMetaByPathState.value[rom.path]
                                    SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                                        SgwVersionMatcher.hasTranslationMarker(rom.modTag) ||
                                        meta?.sourceKind == SgwSourceKind.TRANSLATION.name ||
                                        meta?.isStormTeam == true
                                }
                            }
                            val matchesRa = !raOnlyFilterState.value || rom.id in confirmedRaIdsState.value
                            val romTags = RomModTagExtractor.extractModTags(rom.fileName, rom.title, rom.modTag)
                                .ifEmpty { if (rom.modTag.isNotBlank()) listOf(rom.modTag) else emptyList() }
                            val matchesMod = RomModTagExtractor.matchesModFilter(romTags, modFilterState.value)
                            val matchesQuery = q.isEmpty() ||
                                rom.title.lowercase(Locale.ROOT).contains(q) ||
                                rom.fileName.lowercase(Locale.ROOT).contains(q) ||
                                rom.system.label.lowercase(Locale.ROOT).contains(q) ||
                                rom.modTag.lowercase(Locale.ROOT).contains(q)
                            matchesFilter && matchesRa && matchesMod && matchesQuery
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

                LaunchedEffect(romsState.value) {
                    refreshCoverMap(romsState.value)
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
                    raOnlyFilter = raOnlyFilterState.value,
                    modFilter = modFilterState.value,
                    availableModOptions = availableModOptions,
                    totalModRomsCount = totalModRomsCount,
                    sortMode = sortModeState.value,
                    sortAscending = sortAscendingState.value,
                    viewMode = viewModeState.value,
                    searchQuery = searchQueryState.value,
                    isScanning = isScanningState.value,
                    hasUpdateAvailable = latestUpdateState.value != null,
                    availableAppVersion = latestUpdateState.value?.primary?.version,
                    onSearchQueryChange = { searchQueryState.value = it },
                    onFilterChange = { f ->
                        filterState.value = f
                        WindosPrefs.romFilterState.value = f
                        if (f == RomFilter.ALL) {
                            raOnlyFilterState.value = false
                            modFilterState.value = RomModFilter.NONE
                        }
                    },
                    onToggleRaFilter = {
                        raOnlyFilterState.value = !raOnlyFilterState.value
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
                        WindosPrefs.romViewModeState.value = next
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
                    onAddFolder = { folderPicker.launch(null) },
                    onOpenSingleFile = { singleFilePicker.launch(arrayOf("*/*")) },
                    onRefresh = { rescanLibrary() },
                    onCheckUpdates = { runManualUpdateCheck() },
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
                    hasCustomCover = { rom ->
                        val customFile = File(File(filesDir, "custom_covers"), "${rom.id}.png")
                        customFile.isFile && customFile.length() > 0L
                    },
                )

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
            }
        }

        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
            openRomFromUri(intent.data!!)
        } else {
            rescanLibrary()
            checkUpdatesOnLaunch()
        }
    }

    override fun onResume() {
        super.onResume()
        supportActionBar?.hide()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
        installedMetaByPathState.value = WindosPrefs.getSgwInstalledMeta()
        val cached = WindosPrefs.getCachedRoms()
        romsState.value = cached
        refreshCoverMap(cached)
        if (cached.isNotEmpty()) {
            checkSgwGameUpdates(cached)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }

    private fun rescanLibrary() {
        lifecycleScope.launch {
            isScanningState.value = true
            val scanned = RomRepository.scanFolders(this@MainActivity)
            romsState.value = scanned
            isScanningState.value = false
            checkSgwGameUpdates(scanned)
        }
    }

    private fun checkSgwGameUpdates(roms: List<RomEntry>) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (!prefs.getBoolean("auto_check_game_updates", true) || roms.isEmpty()) {
            return
        }
        sgwUpdateCheckJob?.cancel()
        sgwUpdateCheckJob = lifecycleScope.launch {
            StormGamesWorldViewModel.refreshSharedCatalog(roms, forceRefresh = false)
        }
    }

    private fun refreshCoverMap(roms: List<RomEntry>) {
        val coversDir = File(filesDir, "custom_covers")
        val next = HashMap<String, String>(roms.size)
        for (rom in roms) {
            val custom = File(coversDir, "${rom.id}.png")
            when {
                custom.isFile && custom.length() > 0L -> next[rom.path] = custom.absolutePath
                !rom.coverPath.isNullOrBlank() && File(rom.coverPath).isFile -> next[rom.path] = rom.coverPath
            }
        }
        boxArtMap.clear()
        boxArtMap.putAll(next)
    }

    private fun clearCustomCover(rom: RomEntry) {
        lifecycleScope.launch(Dispatchers.IO) {
            val customFile = File(File(filesDir, "custom_covers"), "${rom.id}.png")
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
        runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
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
        if (uri.scheme == "file") {
            val f = uri.path?.let(::File)?.takeIf { it.isFile } ?: return null
            if (f.extension.lowercase(Locale.ROOT) !in ACCEPTED_ROM_EXTENSIONS) return null
            return buildRomEntryForFile(f)
        }
        val displayName = resolveDisplayName(uri) ?: return null
        val ext = File(displayName).extension.lowercase(Locale.ROOT)
        if (ext !in ACCEPTED_ROM_EXTENSIONS) return null

        val destDir = RomRepository.getDefaultRomsDir(this)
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
}
