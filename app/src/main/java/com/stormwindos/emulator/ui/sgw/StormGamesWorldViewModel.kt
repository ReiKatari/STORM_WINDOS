package com.stormwindos.emulator.ui.sgw

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.sgw.SgwApiClient
import com.stormwindos.emulator.sgw.SgwCatalogSnapshot
import com.stormwindos.emulator.sgw.SgwDownloadProgress
import com.stormwindos.emulator.sgw.SgwEntryStatus
import com.stormwindos.emulator.sgw.SgwGameEntry
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwPlatform
import com.stormwindos.emulator.sgw.SgwReplaceResult
import com.stormwindos.emulator.sgw.SgwSourceKind
import com.stormwindos.emulator.sgw.SgwUpdateCandidate
import com.stormwindos.emulator.sgw.SgwUpdateReason
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class SgwStoreTab(val shortLabel: String) {
    MS_DOS("MS-DOS"),
    MSX("MSX"),
    MSX2("MSX2"),
    MSX2_PLUS("MSX2+"),
    MSX_TURBO_R("Turbo R"),
    WINDOWS_3X("Win 3x"),
    WINDOWS_9X("Win 9x"),
    IBM_PC("IBM PC"),
    IBM_PCJR("PCjr"),
    TANDY_VIS("Tandy VIS"),
    FORTE_VFX1("VFX1 VR"),
    ISKRA_1030("Iskra-1030"),
    POISK("Poisk-1"),
    ELEKTRONIKA_MS1502("MS-1502"),
    WINDOWS_NT("Win NT"),
    WINDOWS_2000("Win 2000"),
    WINDOWS_XP("Win XP"),
    IBM_OS2("OS/2"),
    DAEWOO_ZEMMIX("Zemmix"),
    SPECTRAVIDEO_SV318("SVI-318"),
    SPECTRAVIDEO_SV328("SVI-328"),
    TRANSLATIONS("Translations"),
    UPDATES("Updates");

    fun toSgwPlatform(): SgwPlatform? = when (this) {
        MS_DOS -> SgwPlatform.MS_DOS
        MSX -> SgwPlatform.MSX
        MSX2 -> SgwPlatform.MSX2
        MSX2_PLUS -> SgwPlatform.MSX2_PLUS
        MSX_TURBO_R -> SgwPlatform.MSX_TURBO_R
        WINDOWS_3X -> SgwPlatform.WINDOWS_3X
        WINDOWS_9X -> SgwPlatform.WINDOWS_9X
        IBM_PC -> SgwPlatform.IBM_PC
        IBM_PCJR -> SgwPlatform.IBM_PCJR
        TANDY_VIS -> SgwPlatform.TANDY_VIS
        FORTE_VFX1 -> SgwPlatform.FORTE_VFX1
        ISKRA_1030 -> SgwPlatform.ISKRA_1030
        POISK -> SgwPlatform.POISK
        ELEKTRONIKA_MS1502 -> SgwPlatform.ELEKTRONIKA_MS1502
        WINDOWS_NT -> SgwPlatform.WINDOWS_NT
        WINDOWS_2000 -> SgwPlatform.WINDOWS_2000
        WINDOWS_XP -> SgwPlatform.WINDOWS_XP
        IBM_OS2 -> SgwPlatform.IBM_OS2
        DAEWOO_ZEMMIX -> SgwPlatform.DAEWOO_ZEMMIX
        SPECTRAVIDEO_SV318 -> SgwPlatform.SPECTRAVIDEO_SV318
        SPECTRAVIDEO_SV328 -> SgwPlatform.SPECTRAVIDEO_SV328
        TRANSLATIONS, UPDATES -> null
    }
}

class StormGamesWorldViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private val _sharedSnapshot = MutableStateFlow(SgwCatalogSnapshot())
        val sharedSnapshot: StateFlow<SgwCatalogSnapshot> = _sharedSnapshot.asStateFlow()

        private val _sharedLoading = MutableStateFlow(false)
        val sharedLoading: StateFlow<Boolean> = _sharedLoading.asStateFlow()

        private val catalogRefreshMutex = Mutex()
        private const val CACHE_TTL_MS = 5 * 60 * 1000L

        suspend fun refreshSharedCatalog(
            localRoms: List<RomEntry>,
            forceRefresh: Boolean = false,
        ) {
            val existing = _sharedSnapshot.value
            val now = System.currentTimeMillis()
            if (!forceRefresh &&
                existing.fetchedAtEpochMs > 0L &&
                now - existing.fetchedAtEpochMs < CACHE_TTL_MS &&
                existing.allMainGames.isNotEmpty()
            ) {
                recomputeSharedUpdates(localRoms)
                return
            }

            catalogRefreshMutex.withLock {
                val recheck = _sharedSnapshot.value
                if (!forceRefresh &&
                    recheck.fetchedAtEpochMs > 0L &&
                    System.currentTimeMillis() - recheck.fetchedAtEpochMs < CACHE_TTL_MS &&
                    recheck.allMainGames.isNotEmpty()
                ) {
                    recomputeSharedUpdates(localRoms)
                    return@withLock
                }

                _sharedLoading.value = true
                try {
                    val installedMeta = WindosPrefs.getSgwInstalledMeta()
                    val result = withContext(Dispatchers.IO) {
                        coroutineScope {
                            val platformTasks = SgwPlatform.entries.map { plat ->
                                async { plat to SgwApiClient.fetchGames(plat) }
                            }
                            val overviewTask = async { SgwApiClient.fetchTranslationsOverview() }

                            val platformResults = platformTasks.awaitAll()
                            val gamesMap = linkedMapOf<SgwPlatform, List<SgwGameEntry>>()
                            var firstError: String? = null
                            for ((plat, res) in platformResults) {
                                res.onSuccess { list -> gamesMap[plat] = list }
                                    .onFailure { err ->
                                        gamesMap[plat] = emptyList()
                                        if (firstError == null) firstError = err.message
                                    }
                            }

                            var translations = overviewTask.await().getOrElse { emptyList() }
                            if (translations.isEmpty()) {
                                val perPlatformTrans = SgwPlatform.entries.map { plat ->
                                    async { SgwApiClient.fetchTranslatedGames(plat).getOrDefault(emptyList()) }
                                }.awaitAll().flatten()
                                translations = perPlatformTrans.distinctBy { it.entryKey }
                            }

                            val allMain = gamesMap.values.flatten()
                            val updates = computeUpdates(localRoms, allMain, translations, installedMeta)
                            SgwCatalogSnapshot(
                                gamesByPlatform = gamesMap,
                                translations = translations,
                                updates = updates,
                                fetchedAtEpochMs = System.currentTimeMillis(),
                                errorMessage = if (allMain.isEmpty() && translations.isEmpty()) firstError else null,
                            )
                        }
                    }
                    _sharedSnapshot.value = result
                } finally {
                    _sharedLoading.value = false
                }
            }
        }

        fun recomputeSharedUpdates(localRoms: List<RomEntry>) {
            val cur = _sharedSnapshot.value
            val installedMeta = WindosPrefs.getSgwInstalledMeta()
            val updates = computeUpdates(
                localRoms = localRoms,
                mainEntries = cur.allMainGames,
                translationEntries = cur.translations,
                installedMeta = installedMeta,
            )
            _sharedSnapshot.value = cur.copy(updates = updates)
        }

        fun evaluateEntryStatus(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
            updates: List<SgwUpdateCandidate>,
        ): SgwEntryStatus {
            if (SgwVersionMatcher.findMatchingUpdate(entry, updates) != null) {
                return SgwEntryStatus.UPDATE_AVAILABLE
            }
            if (findInstalledRomForEntry(entry, localRoms, installedMeta) != null) {
                return SgwEntryStatus.INSTALLED
            }
            return SgwEntryStatus.NOT_INSTALLED
        }

        fun findInstalledRomForEntry(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
        ): RomEntry? {
            if (localRoms.isEmpty()) return null
            val targetSys = entry.platform.toConsoleSystem()
            val entryTranslated = SgwVersionMatcher.isTranslatedCatalogEntry(entry)
            val entryVer = SgwVersionMatcher.effectiveVersion(entry)
            val entryFileName = entry.fileName?.trim().orEmpty()

            for (rom in localRoms) {
                if (rom.system != targetSys) continue
                val meta = installedMeta[rom.path]
                if (meta != null && meta.gameId > 0) {
                    if (meta.gameId == entry.id) {
                        val metaTranslated = meta.sourceKind == SgwSourceKind.TRANSLATION.name ||
                            !meta.translatorTeam.isNullOrBlank() ||
                            meta.isStormTeam
                        if (metaTranslated == entryTranslated) {
                            val sameRel = !entryTranslated ||
                                meta.translationReleaseId == null ||
                                entry.translationReleaseId == null ||
                                meta.translationReleaseId == entry.translationReleaseId
                            if (sameRel && !SgwVersionMatcher.isRemoteNewer(meta.version, entryVer)) {
                                return rom
                            }
                        }
                    }
                    continue
                }

                if (entryFileName.isNotBlank() && rom.fileName.equals(entryFileName, ignoreCase = true)) {
                    return rom
                }

                val localNorm = SgwVersionMatcher.normalizeTitle(rom.fileName)
                    .ifBlank { SgwVersionMatcher.normalizeTitle(rom.title) }
                if (localNorm.isNotBlank() && localNorm == entry.normalizedTitle) {
                    val localTranslated = SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                        SgwVersionMatcher.hasTranslationMarker(rom.modTag)
                    if (localTranslated == entryTranslated) {
                        val localVer = SgwVersionMatcher.extractVersion(rom.fileName)
                        if (!SgwVersionMatcher.isRemoteNewer(localVer, entryVer)) {
                            return rom
                        }
                    }
                }
            }
            return null
        }

        fun findExistingRomForReplacement(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
            updates: List<SgwUpdateCandidate>,
        ): RomEntry? {
            SgwVersionMatcher.findMatchingUpdate(entry, updates)?.localRom?.let { return it }
            findInstalledRomForEntry(entry, localRoms, installedMeta)?.let { return it }
            val targetSys = entry.platform.toConsoleSystem()
            val entryFileName = entry.fileName?.trim().orEmpty()
            for (rom in localRoms) {
                if (rom.system != targetSys) continue
                val meta = installedMeta[rom.path]
                if (meta != null && meta.gameId == entry.id) return rom
                if (entryFileName.isNotBlank() && rom.fileName.equals(entryFileName, ignoreCase = true)) return rom
                val localNorm = SgwVersionMatcher.normalizeTitle(rom.fileName)
                    .ifBlank { SgwVersionMatcher.normalizeTitle(rom.title) }
                if (localNorm.isNotBlank() && localNorm == entry.normalizedTitle) return rom
            }
            return null
        }

        private fun computeUpdates(
            localRoms: List<RomEntry>,
            mainEntries: List<SgwGameEntry>,
            translationEntries: List<SgwGameEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
        ): List<SgwUpdateCandidate> {
            if (localRoms.isEmpty()) return emptyList()
            val out = ArrayList<SgwUpdateCandidate>()
            val transPool = (translationEntries + mainEntries.filter(SgwVersionMatcher::isTranslatedCatalogEntry))
                .distinctBy { it.entryKey }
            val mainByTitle = mainEntries.groupBy { it.platform.toConsoleSystem() to it.normalizedTitle }
            val mainById = mainEntries.groupBy { it.platform.toConsoleSystem() to it.id }
            val transByTitle = transPool.groupBy { it.platform.toConsoleSystem() to it.normalizedTitle }
            val transById = transPool.groupBy { it.platform.toConsoleSystem() to it.id }

            for (rom in localRoms) {
                val sys = rom.system
                val meta = installedMeta[rom.path]
                val localVer = meta?.version?.let(SgwVersionMatcher::stripVersionPrefix)?.takeIf { it.isNotBlank() }
                    ?: SgwVersionMatcher.extractVersion(rom.fileName)
                val localTranslated = (meta?.isStormTeam == true) ||
                    !meta?.translatorTeam.isNullOrBlank() ||
                    meta?.sourceKind == SgwSourceKind.TRANSLATION.name ||
                    SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                    SgwVersionMatcher.hasTranslationMarker(rom.modTag)
                val normKey = SgwVersionMatcher.normalizeTitle(rom.fileName)
                    .ifBlank { SgwVersionMatcher.normalizeTitle(rom.title) }

                if (localTranslated) {
                    val candidates = buildList {
                        if (meta != null && meta.gameId > 0) addAll(transById[sys to meta.gameId].orEmpty())
                        if (normKey.length >= 2) addAll(transByTitle[sys to normKey].orEmpty())
                    }.distinctBy { it.entryKey }

                    val best = candidates.firstOrNull { entry ->
                        val sameTeam = meta?.translatorTeam.isNullOrBlank() ||
                            entry.translatorTeam.isNullOrBlank() ||
                            meta?.translatorTeam.equals(entry.translatorTeam, ignoreCase = true)
                        sameTeam && SgwVersionMatcher.isRemoteNewer(localVer, SgwVersionMatcher.effectiveVersion(entry))
                    }
                    if (best != null) {
                        out.add(SgwUpdateCandidate(rom, localVer, best, SgwUpdateReason.TRANSLATION_UPDATE))
                    }
                } else {
                    val transOffer = buildList {
                        if (meta != null && meta.gameId > 0) addAll(transById[sys to meta.gameId].orEmpty())
                        if (normKey.length >= 2) addAll(transByTitle[sys to normKey].orEmpty())
                    }.firstOrNull()
                    val mainOffer = buildList {
                        if (meta != null && meta.gameId > 0) addAll(mainById[sys to meta.gameId].orEmpty())
                        if (normKey.length >= 2) addAll(mainByTitle[sys to normKey].orEmpty())
                    }.firstOrNull { entry ->
                        !SgwVersionMatcher.isTranslatedCatalogEntry(entry) &&
                            SgwVersionMatcher.isRemoteNewer(localVer, SgwVersionMatcher.effectiveVersion(entry))
                    }

                    when {
                        mainOffer != null -> out.add(
                            SgwUpdateCandidate(rom, localVer, mainOffer, SgwUpdateReason.NEWER_VERSION)
                        )
                        transOffer != null -> out.add(
                            SgwUpdateCandidate(rom, localVer, transOffer, SgwUpdateReason.RUSSIAN_TRANSLATION_AVAILABLE)
                        )
                    }
                }
            }
            return out
        }
    }

    val snapshot: StateFlow<SgwCatalogSnapshot> = sharedSnapshot
    val isLoading: StateFlow<Boolean> = sharedLoading

    private val _selectedTab = MutableStateFlow(SgwStoreTab.MS_DOS)
    val selectedTab: StateFlow<SgwStoreTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _downloadProgress = MutableStateFlow<SgwDownloadProgress?>(null)
    val downloadProgress: StateFlow<SgwDownloadProgress?> = _downloadProgress.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _highlightedRomPath = MutableStateFlow<String?>(null)
    val highlightedRomPath: StateFlow<String?> = _highlightedRomPath.asStateFlow()

    private val _lastReplaceResult = MutableStateFlow<SgwReplaceResult?>(null)
    val lastReplaceResult: StateFlow<SgwReplaceResult?> = _lastReplaceResult.asStateFlow()

    private val _installedRoms = MutableStateFlow<List<RomEntry>>(WindosPrefs.getCachedRoms())
    val installedRoms: StateFlow<List<RomEntry>> = _installedRoms.asStateFlow()

    private val _installedMetaByPath = MutableStateFlow(WindosPrefs.getSgwInstalledMeta())
    val installedMetaByPath: StateFlow<Map<String, SgwInstalledMeta>> = _installedMetaByPath.asStateFlow()

    private val _coverFilesByKey = MutableStateFlow<Map<String, File?>>(emptyMap())
    val coverFilesByKey: StateFlow<Map<String, File?>> = _coverFilesByKey.asStateFlow()

    private val inflightCoverKeys = ConcurrentHashMap.newKeySet<String>()

    private var activeJob: Job? = null
    private val operationMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)

    init {
        refreshCatalog(force = false)
    }

    fun selectTab(tab: SgwStoreTab) {
        _selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setHighlightedRomPath(path: String?) {
        _highlightedRomPath.value = path
    }

    fun clearLastResult() {
        _lastReplaceResult.value = null
    }

    fun resolveCoverForEntry(entry: SgwGameEntry) {
        val key = entry.entryKey
        if (_coverFilesByKey.value.containsKey(key) || !inflightCoverKeys.add(key)) {
            return
        }
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val safeNorm = entry.normalizedTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val coversDir = File(app.cacheDir, "sgw_covers").apply { mkdirs() }
                val regionSuffix = entry.regions.firstOrNull()?.uppercase(Locale.ROOT)?.let { "_$it" }.orEmpty()
                val candidates = listOf(
                    File(coversDir, "${entry.platform.name}_${entry.id}$regionSuffix.jpg"),
                    File(coversDir, "${entry.platform.name}_${entry.id}$regionSuffix.png"),
                    File(coversDir, "${entry.platform.name}_$safeNorm$regionSuffix.jpg"),
                    File(coversDir, "${entry.platform.name}_$safeNorm.png"),
                )
                val localCached = candidates.firstOrNull { it.isFile && it.length() > 128L }
                    ?: _installedRoms.value
                        .firstOrNull {
                            it.system == entry.platform.toConsoleSystem() &&
                                SgwVersionMatcher.normalizeTitle(it.title) == entry.normalizedTitle &&
                                !it.coverPath.isNullOrBlank()
                        }
                        ?.coverPath
                        ?.let(::File)
                        ?.takeIf { it.isFile && it.length() > 128L }

                _coverFilesByKey.update { current -> current + (key to localCached) }
            } finally {
                inflightCoverKeys.remove(key)
            }
        }
    }

    fun refreshCatalog(force: Boolean = true) {
        viewModelScope.launch {
            val localRoms = WindosPrefs.getCachedRoms()
            _installedRoms.value = localRoms
            _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
            refreshSharedCatalog(localRoms, forceRefresh = force)
        }
    }

    fun downloadGame(entry: SgwGameEntry) {
        if (_isBusy.value || operationMutex.isLocked || activeJob?.isActive == true) return
        val app = getApplication<Application>()
        cancelRequested.set(false)
        activeJob = viewModelScope.launch {
            operationMutex.withLock {
                _isBusy.value = true
                try {
                    val existingRom = findExistingRomForReplacement(
                        entry = entry,
                        localRoms = _installedRoms.value,
                        installedMeta = _installedMetaByPath.value,
                        updates = snapshot.value.updates,
                    )
                    val result = executeDownloadOrReplace(
                        app = app,
                        entry = entry,
                        existingRom = existingRom,
                        isReplacing = existingRom != null,
                    )
                    _downloadProgress.value = null
                    _lastReplaceResult.value = result
                    if (result.success) {
                        val rescanned = RomRepository.scanFolders(app)
                        _installedRoms.value = rescanned
                        _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
                        recomputeSharedUpdates(rescanned)
                    }
                } finally {
                    _downloadProgress.value = null
                    _isBusy.value = false
                }
            }
        }
    }

    fun updateInstalledRom(candidate: SgwUpdateCandidate) {
        if (_isBusy.value || operationMutex.isLocked || activeJob?.isActive == true) return
        val app = getApplication<Application>()
        cancelRequested.set(false)
        activeJob = viewModelScope.launch {
            operationMutex.withLock {
                _isBusy.value = true
                try {
                    val result = executeDownloadOrReplace(
                        app = app,
                        entry = candidate.remoteEntry,
                        existingRom = candidate.localRom,
                        isReplacing = true,
                    )
                    _downloadProgress.value = null
                    _lastReplaceResult.value = result
                    if (result.success) {
                        val rescanned = RomRepository.scanFolders(app)
                        _installedRoms.value = rescanned
                        _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
                        recomputeSharedUpdates(rescanned)
                    }
                } finally {
                    _downloadProgress.value = null
                    _isBusy.value = false
                }
            }
        }
    }

    private suspend fun executeDownloadOrReplace(
        app: Context,
        entry: SgwGameEntry,
        existingRom: RomEntry?,
        isReplacing: Boolean,
    ): SgwReplaceResult = withContext(Dispatchers.IO) {
        val displayTitle = entry.fileName?.takeIf { it.isNotBlank() } ?: entry.title
        _downloadProgress.value = SgwDownloadProgress(
            entryKey = entry.entryKey,
            fileName = displayTitle,
            bytesDownloaded = 0L,
            totalBytes = entry.fileSizeBytes,
            speedBytesPerSec = 0L,
            isReplacing = isReplacing,
        )

        val targetDir = resolveWritableRomDir(app, existingRom)
        if (targetDir == null) {
            return@withContext SgwReplaceResult(
                success = false,
                errorMessage = app.getString(R.string.err_no_writable_rom_dir),
            )
        }

        val partFile = File(app.cacheDir, "sgw_dl/${entry.entryKey}.part").apply {
            parentFile?.mkdirs()
        }

        var lastProgressMs = 0L
        var lastBytes = 0L
        var lastSpeed = 0L
        val outcome = SgwApiClient.downloadWithResume(
            entry = entry,
            partFile = partFile,
            onProgress = { dl, total ->
                val now = SystemClock.elapsedRealtime()
                val elapsed = now - lastProgressMs
                if ((total > 0L && dl >= total) || elapsed >= 150L) {
                    if (elapsed > 0L && dl >= lastBytes) {
                        lastSpeed = ((dl - lastBytes) * 1000L) / elapsed.coerceAtLeast(1L)
                    }
                    lastBytes = dl
                    lastProgressMs = now
                    _downloadProgress.value = SgwDownloadProgress(
                        entryKey = entry.entryKey,
                        fileName = displayTitle,
                        bytesDownloaded = dl,
                        totalBytes = total,
                        speedBytesPerSec = lastSpeed,
                        isReplacing = isReplacing,
                    )
                }
            },
            isCancelled = { cancelRequested.get() },
        )

        if (!outcome.success || outcome.file == null) {
            return@withContext SgwReplaceResult(
                success = false,
                errorMessage = outcome.errorMessage ?: app.getString(R.string.err_download_failed),
                httpStatusCode = outcome.httpStatusCode,
            )
        }

        val rawName = (outcome.suggestedFileName ?: entry.fileName ?: "${entry.title}.zip")
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "${entry.id}.zip" }

        val destFile = File(targetDir, rawName)
        val tmpDest = File(targetDir, "$rawName.tmp")
        return@withContext runCatching {
            outcome.file.copyTo(tmpDest, overwrite = true)
            outcome.file.delete()

            if (existingRom != null) {
                val oldFile = File(existingRom.path)
                val oldState = RomRepository.getStateFile(app, existingRom.path, 0)
                if (destFile.exists()) destFile.delete()
                if (!tmpDest.renameTo(destFile)) {
                    tmpDest.copyTo(destFile, overwrite = true)
                    tmpDest.delete()
                }
                if (oldFile.exists() && oldFile.absolutePath != destFile.absolutePath) {
                    oldFile.delete()
                }
                val newState = RomRepository.getStateFile(app, destFile.absolutePath, 0)
                if (oldState.exists() && oldState.absolutePath != newState.absolutePath) {
                    oldState.copyTo(newState, overwrite = true)
                }
            } else {
                if (destFile.exists()) destFile.delete()
                if (!tmpDest.renameTo(destFile)) {
                    tmpDest.copyTo(destFile, overwrite = true)
                    tmpDest.delete()
                }
            }

            val metaMap = WindosPrefs.getSgwInstalledMeta().toMutableMap()
            if (existingRom != null && existingRom.path != destFile.absolutePath) {
                metaMap.remove(existingRom.path)
            }
            metaMap[destFile.absolutePath] = SgwInstalledMeta(
                gameId = entry.id,
                platformId = entry.platform.defaultPlatformId,
                version = SgwVersionMatcher.effectiveVersion(entry).ifBlank { "1.0" },
                isStormTeam = entry.isStormTeam,
                translatorTeam = entry.translatorTeam,
                translationReleaseId = entry.translationReleaseId,
                sourceKind = entry.sourceKind.name,
                title = entry.title,
                normalizedTitle = entry.normalizedTitle,
                installedAtEpochMs = System.currentTimeMillis(),
                fileSizeBytes = destFile.length(),
            )
            WindosPrefs.saveSgwInstalledMeta(metaMap)

            SgwReplaceResult(
                success = true,
                newRomPath = destFile.absolutePath,
                newFileName = destFile.name,
            )
        }.getOrElse { err ->
            tmpDest.delete()
            SgwReplaceResult(
                success = false,
                errorMessage = err.message ?: app.getString(R.string.err_write_rom_failed),
            )
        }
    }

    private fun resolveWritableRomDir(context: Context, existingRom: RomEntry?): File? {
        if (existingRom != null) {
            val parent = File(existingRom.path).parentFile
            if (parent != null && parent.isDirectory && parent.canWrite()) {
                return parent
            }
        }
        val configured = WindosPrefs.romFoldersState.value
            .map(::File)
            .firstOrNull { it.isDirectory && it.canWrite() }
        if (configured != null) return configured
        return RomRepository.getDefaultRomsDir(context).takeIf { it.isDirectory && it.canWrite() }
    }

    fun cancelDownload() {
        cancelRequested.set(true)
        activeJob?.cancel()
        _downloadProgress.value = null
    }

    override fun onCleared() {
        cancelRequested.set(true)
        activeJob?.cancel()
        super.onCleared()
    }
}
