package com.stormwindos.emulator.ui.sgw

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.BoxArtRepository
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

enum class SgwStoreTab(val shortLabel: String) {
    ALL("All"),
    MS_DOS("Microsoft MS-DOS"),
    MSX("Microsoft MSX"),
    MSX2("Microsoft MSX2"),
    MSX2_PLUS("Microsoft MSX2+"),
    MSX_TURBO_R("Microsoft MSX Turbo R"),
    WINDOWS_3X("Microsoft Windows 3x"),
    WINDOWS_9X("Microsoft Windows 9x"),
    IBM_PCJR("IBM PCjr"),
    TANDY_VIS("Tandy Memorex VIS"),
    SPECTRAVIDEO_SV318("SpectraVideo SV-318/328"),
    TRANSLATIONS("Translations"),
    UPDATES("Updates");

    fun toSgwPlatform(): SgwPlatform? = when (this) {
        ALL -> null
        MS_DOS -> SgwPlatform.MS_DOS
        MSX -> SgwPlatform.MSX
        MSX2 -> SgwPlatform.MSX2
        MSX2_PLUS -> SgwPlatform.MSX2_PLUS
        MSX_TURBO_R -> SgwPlatform.MSX_TURBO_R
        WINDOWS_3X -> SgwPlatform.WINDOWS_3X
        WINDOWS_9X -> SgwPlatform.WINDOWS_9X
        IBM_PCJR -> SgwPlatform.IBM_PCJR
        TANDY_VIS -> SgwPlatform.TANDY_VIS
        SPECTRAVIDEO_SV318 -> SgwPlatform.SPECTRAVIDEO_SV318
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
                                res.onSuccess { list ->
                                    gamesMap[plat] = com.stormwindos.emulator.sgw.SgwCatalogRepository.deduplicateCatalogEntries(list)
                                }.onFailure { err ->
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
                            translations = com.stormwindos.emulator.sgw.SgwCatalogRepository.deduplicateCatalogEntries(translations)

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
            val updates = if (cur.allMainGames.isEmpty() && cur.translations.isEmpty()) {
                emptyList()
            } else {
                computeUpdates(
                    localRoms = localRoms,
                    mainEntries = cur.allMainGames,
                    translationEntries = cur.translations,
                    installedMeta = installedMeta,
                )
            }
            _sharedSnapshot.value = cur.copy(updates = updates)
        }

        fun evaluateEntryStatus(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
            updates: List<SgwUpdateCandidate>,
        ): SgwEntryStatus {
            return SgwVersionMatcher.evaluateEntryStatus(
                entry = entry,
                localRoms = localRoms,
                installedMetaByUri = installedMeta,
                updates = updates,
            )
        }

        fun findInstalledRomForEntry(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
        ): RomEntry? {
            return SgwVersionMatcher.findInstalledRomForEntry(
                entry = entry,
                localRoms = localRoms,
                installedMetaByUri = installedMeta,
            )
        }

        fun findExistingRomForReplacement(
            entry: SgwGameEntry,
            localRoms: List<RomEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
            updates: List<SgwUpdateCandidate>,
        ): RomEntry? {
            return SgwVersionMatcher.findExistingRomForReplacement(
                entry = entry,
                localRoms = localRoms,
                installedMetaByUri = installedMeta,
                updates = updates,
            )
        }

        private fun computeUpdates(
            localRoms: List<RomEntry>,
            mainEntries: List<SgwGameEntry>,
            translationEntries: List<SgwGameEntry>,
            installedMeta: Map<String, SgwInstalledMeta>,
        ): List<SgwUpdateCandidate> {
            return SgwVersionMatcher.findUpdates(
                localRoms = localRoms,
                mainEntries = mainEntries,
                translationEntries = translationEntries,
                installedMetaByUri = installedMeta,
            )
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
    private val failedCoverAtMs = ConcurrentHashMap<String, Long>()
    private val coverSemaphore = Semaphore(6)

    private var activeJob: Job? = null
    private val operationMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)

    init {
        viewModelScope.launch {
            combine(
                WindosPrefs.cachedRomsFlow,
                WindosPrefs.sgwInstalledMetaFlow,
            ) { roms, meta -> roms to meta }
                .distinctUntilChanged()
                .collect { (roms, meta) ->
                    _installedRoms.value = roms
                    _installedMetaByPath.value = meta
                    recomputeSharedUpdates(roms)
                }
        }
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
        if (_coverFilesByKey.value[key]?.let { it.isFile && it.length() > 128L } == true) {
            return
        }
        val lastFail = failedCoverAtMs[key]
        if (lastFail != null && (System.currentTimeMillis() - lastFail) < 4_000L) {
            return
        }
        if (!inflightCoverKeys.add(key)) {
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

                if (localCached != null) {
                    failedCoverAtMs.remove(key)
                    _coverFilesByKey.update { current -> current + (key to localCached) }
                    return@launch
                }

                val fetched = coverSemaphore.withPermit {
                    BoxArtRepository.resolveCoverFileForSgw(
                        context = app,
                        title = entry.title,
                        platform = entry.platform.toConsoleSystem(),
                        regions = entry.regions,
                        explicitCoverUrl = entry.coverUrl,
                    )
                }
                if (fetched != null && fetched.isFile && fetched.length() > 128L) {
                    failedCoverAtMs.remove(key)
                    _coverFilesByKey.update { current -> current + (key to fetched) }
                } else {
                    failedCoverAtMs[key] = System.currentTimeMillis()
                }
            } finally {
                inflightCoverKeys.remove(key)
            }
        }
    }

    fun onResume() {
        viewModelScope.launch {
            syncLocalLibraryFromDisk(getApplication())
            if (!isLoading.value) {
                refreshCatalog(force = false)
            }
        }
    }

    suspend fun syncLocalLibraryFromDisk(context: Context = getApplication()): List<RomEntry> {
        val existing = withContext(Dispatchers.IO) {
            WindosPrefs.pruneMissingCachedRoms(context)
        }
        _installedRoms.value = existing
        _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
        recomputeSharedUpdates(existing)
        return existing
    }

    fun refreshCatalog(force: Boolean = true) {
        viewModelScope.launch {
            val localRoms = withContext(Dispatchers.IO) {
                WindosPrefs.pruneMissingCachedRoms(getApplication())
            }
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
                        val rescanned = RomRepository.scanFolders(app, forceRescan = true)
                        _installedRoms.value = rescanned
                        _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
                        recomputeSharedUpdates(rescanned)
                        val installedRom = result.newRomPath?.let { p -> rescanned.firstOrNull { it.path == p } }
                        if (installedRom != null) {
                            BoxArtRepository.cacheSgwCoverForRom(
                                context = app,
                                rom = installedRom,
                                coverUrl = entry.coverUrl,
                                preCachedFile = _coverFilesByKey.value[entry.entryKey],
                            )
                        }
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
                        val rescanned = RomRepository.scanFolders(app, forceRescan = true)
                        _installedRoms.value = rescanned
                        _installedMetaByPath.value = WindosPrefs.getSgwInstalledMeta()
                        recomputeSharedUpdates(rescanned)
                        val installedRom = result.newRomPath?.let { p -> rescanned.firstOrNull { it.path == p } }
                        if (installedRom != null) {
                            BoxArtRepository.cacheSgwCoverForRom(
                                context = app,
                                rom = installedRom,
                                coverUrl = candidate.remoteEntry.coverUrl,
                                preCachedFile = _coverFilesByKey.value[candidate.remoteEntry.entryKey],
                            )
                        }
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
    ): SgwReplaceResult {
        val displayTitle = entry.fileName?.takeIf { it.isNotBlank() } ?: entry.title
        _downloadProgress.value = SgwDownloadProgress(
            entryKey = entry.entryKey,
            fileName = displayTitle,
            bytesDownloaded = 0L,
            totalBytes = entry.fileSizeBytes,
            speedBytesPerSec = 0L,
            isReplacing = isReplacing,
        )

        var lastProgressMs = 0L
        var lastBytes = 0L
        var lastSpeed = 0L
        val onProgress: (Long, Long) -> Unit = { dl, total ->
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
        }

        return if (existingRom != null && isReplacing) {
            com.stormwindos.emulator.sgw.RomFileReplacementManager.downloadAndReplaceRom(
                context = app,
                oldRom = existingRom,
                entry = entry,
                onProgress = onProgress,
                isCancelled = { cancelRequested.get() },
            )
        } else {
            com.stormwindos.emulator.sgw.RomFileReplacementManager.downloadNewRom(
                context = app,
                entry = entry,
                onProgress = onProgress,
                isCancelled = { cancelRequested.get() },
            )
        }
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
