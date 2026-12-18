package com.stormwindos.emulator.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.sgw.SgwApiClient
import com.stormwindos.emulator.sgw.SgwSmartDns
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.ui.sgw.StormGamesWorldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Dual-source boxart repository for STORM WINDOS:
 * 1. Libretro Thumbnails (DOS, Microsoft_-_MSX, Microsoft_-_MSX2)
 *    with raw.githubusercontent.com primary + cdn.jsdelivr.net mirror fallback.
 * 2. RetroAchievements official boxart / title art via independent toggle.
 * 3. Custom user-selected cover image.
 */
object BoxArtRepository {
    private const val TAG = "BoxArtRepository"
    private const val USER_AGENT = "STORM-WINDOS/1.10.0 (Android)"
    private const val FUZZY_MATCH_THRESHOLD = 0.58

    private const val REPO_DOS = "DOS"
    private const val REPO_MSX = "Microsoft_-_MSX"
    private const val REPO_MSX2 = "Microsoft_-_MSX2"
    private const val REPO_SVI = "Spectravideo_-_SVI-318_-_SVI-328"

    private val LIBRETRO_FOLDERS = listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")

    private enum class DownloadResult {
        SUCCESS,
        NOT_FOUND,
        TRANSIENT_ERROR,
    }

    internal data class DosCoverMatch(
        val repo: String,
        val fileName: String,
    )

    internal data class IndexEntry(
        val fileName: String,
        val normalized: String,
        val tokens: Set<String>,
        val regionScore: Int,
        val regionTags: Set<String>,
        val isSecondaryRelease: Boolean,
    )

    internal class ParsedIndex(
        val entries: List<IndexEntry>,
        val exactMap: Map<String, List<IndexEntry>>,
    )

    private val client = OkHttpClient.Builder()
        .dns(SgwSmartDns)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val downloadSemaphore = Semaphore(6)
    private val sgwColdWarmMutex = Mutex()
    @Volatile
    private var lastSgwColdWarmMs: Long = 0L

    private val indexMutexes: Map<ConsoleSystem, Mutex> =
        ConsoleSystem.entries.associateWith { Mutex() }

    private val indexCache = ConcurrentHashMap<ConsoleSystem, List<IndexEntry>>()
    private val exactIndexMultiMap = ConcurrentHashMap<ConsoleSystem, Map<String, MutableList<IndexEntry>>>()
    private val failedLibretro = ConcurrentHashMap<String, Long>()
    private val failedRa = ConcurrentHashMap<String, Long>()

    private fun libretroCacheDir(context: Context): File =
        File(context.filesDir, "boxart").apply { mkdirs() }

    private fun sgwCoverCacheDir(context: Context): File =
        File(context.cacheDir, "sgw_covers").apply { mkdirs() }

    private fun raCacheDir(context: Context): File =
        File(context.filesDir, "ra_boxart").apply { mkdirs() }

    private fun customDir(context: Context): File =
        File(context.filesDir, "custom_covers").apply { mkdirs() }

    private fun downloadedIndexFile(context: Context, system: ConsoleSystem): File =
        File(libretroCacheDir(context), "gh_index_${system.name.lowercase(Locale.ROOT)}_v2.txt")

    private fun coverKey(rom: RomEntry): String {
        val base = rom.id.ifBlank { sha1Hex24(rom.path.ifBlank { rom.fileName }) }
        return "${rom.system.name.lowercase(Locale.ROOT)}_${base.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
    }

    private fun repoNameFor(system: ConsoleSystem): String = when (system) {
        ConsoleSystem.MS_DOS,
        ConsoleSystem.WINDOWS_3X,
        ConsoleSystem.WINDOWS_9X,
        ConsoleSystem.IBM_PCJR,
        ConsoleSystem.TANDY_VIS,
        -> REPO_DOS
        ConsoleSystem.MSX -> REPO_MSX
        ConsoleSystem.SPECTRAVIDEO_SV318 -> REPO_SVI
        ConsoleSystem.MSX2,
        ConsoleSystem.MSX2_PLUS,
        ConsoleSystem.MSX_TURBO_R,
        -> REPO_MSX2
    }

    private fun assetNameFor(system: ConsoleSystem): String = when (system) {
        ConsoleSystem.MS_DOS,
        ConsoleSystem.WINDOWS_3X,
        ConsoleSystem.WINDOWS_9X,
        ConsoleSystem.IBM_PCJR,
        ConsoleSystem.TANDY_VIS,
        -> "boxart_index/dos.txt"
        ConsoleSystem.MSX -> "boxart_index/msx.txt"
        ConsoleSystem.SPECTRAVIDEO_SV318 -> "boxart_index/svi.txt"
        ConsoleSystem.MSX2,
        ConsoleSystem.MSX2_PLUS,
        ConsoleSystem.MSX_TURBO_R,
        -> "boxart_index/msx2.txt"
    }

    private fun buildImageUrls(system: ConsoleSystem, fileName: String, folder: String = "Named_Boxarts"): List<String> =
        buildImageUrlsForRepo(repoNameFor(system), fileName, folder)

    private fun branchForRepo(repo: String): String = if (repo == REPO_SVI) "main" else "master"

    internal fun buildImageUrlsForRepo(repo: String, fileName: String, folder: String = "Named_Boxarts"): List<String> {
        val branch = branchForRepo(repo)
        val sanitized = sanitizeLibretroFileName(fileName)
        val encoded = encodePathSegment(sanitized)
        val thumbnailsRepo = repo.replace("_", "%20")
        return listOf(
            "https://raw.githubusercontent.com/libretro-thumbnails/$repo/$branch/$folder/$encoded",
            "https://thumbnails.libretro.com/$thumbnailsRepo/$folder/$encoded",
            "https://cdn.jsdelivr.net/gh/libretro-thumbnails/$repo@$branch/$folder/$encoded",
            "https://fastly.jsdelivr.net/gh/libretro-thumbnails/$repo@$branch/$folder/$encoded",
        )
    }

    private fun encodePathSegment(segment: String): String {
        return URLEncoder.encode(segment, "UTF-8")
            .replace("+", "%20")
            .replace("%28", "(")
            .replace("%29", ")")
            .replace("%2C", ",")
            .replace("%27", "'")
    }

    internal fun mapRegionsToLibretro(regions: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (raw in regions) {
            for (part in raw.split(Regex("[,/|]+"))) {
                when (part.trim().uppercase(Locale.ROOT)) {
                    "US", "USA", "U" -> out.add("USA")
                    "EU", "EUR", "EUROPE", "E",
                    "FRANCE", "GERMANY", "SPAIN", "ITALY", "NETHERLANDS", "SWEDEN", "UK" -> out.add("EUROPE")
                    "JP", "JPN", "JAPAN", "J" -> out.add("JAPAN")
                    "AU", "AUS", "AUSTRALIA" -> out.add("AUSTRALIA")
                    "WW", "WORLD", "W" -> out.add("WORLD")
                    "RU", "RUS", "RUSSIA" -> out.add("RUSSIA")
                }
            }
        }
        return out.toList()
    }

    suspend fun resolveCoverUrlForSgw(
        context: Context,
        title: String,
        platform: ConsoleSystem,
        regions: List<String>,
        explicitCoverUrl: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        val validExplicit = explicitCoverUrl?.trim()?.takeIf {
            it.isNotBlank() && !SgwApiClient.isCoverConflictingWithRegions(it, regions)
        }
        if (validExplicit != null) {
            return@withContext validExplicit
        }

        val normalizedRegions = mapRegionsToLibretro(regions)
        val candidates = buildSgwTitleVariants(title, normalizedRegions)
        if (candidates.isEmpty()) return@withContext null

        for (sys in systemsWithFallback(platform)) {
            val entries = ensureIndex(context, sys, forceRefresh = false)
            if (entries.isEmpty()) continue
            val match = findBestMatch(candidates, sys, entries, normalizedRegions)
            if (match != null) {
                return@withContext buildImageUrls(sys, match.fileName, "Named_Boxarts").first()
            } else if (repoNameFor(sys) == REPO_DOS) {
                findCuratedDosMatch(candidates, entries)?.let { curated ->
                    return@withContext buildImageUrlsForRepo(curated.repo, curated.fileName, "Named_Boxarts").first()
                }
            }
        }
        if (repoNameFor(platform) == REPO_DOS) {
            findCuratedCrossPlatformMatch(candidates)?.let { cross ->
                return@withContext buildImageUrlsForRepo(cross.repo, cross.fileName, "Named_Boxarts").first()
            }
        }
        null
    }

    suspend fun resolveCoverFileForSgw(
        context: Context,
        title: String,
        platform: ConsoleSystem,
        regions: List<String>,
        explicitCoverUrl: String? = null,
    ): File? = withContext(Dispatchers.IO) {
        val normalizedRegions = mapRegionsToLibretro(regions)
        val normTitle = normalize(title)
        val rawCacheKey = "${platform.name}_${normalizedRegions.joinToString("-")}_$normTitle"
        val hash = sha1Hex24(rawCacheKey)
        val outFile = File(sgwCoverCacheDir(context), "$hash.img")
        if (outFile.isFile && outFile.length() > 128L) {
            return@withContext outFile
        }

        val validExplicit = explicitCoverUrl?.trim()?.takeIf {
            it.isNotBlank() && !SgwApiClient.isCoverConflictingWithRegions(it, regions)
        }
        if (validExplicit != null) {
            if (downloadImageToFile(validExplicit, outFile, httpClientOverride = SgwApiClient.imageHttpClient) != null) {
                return@withContext outFile
            }
        }

        val candidates = buildSgwTitleVariants(title, normalizedRegions)
        if (candidates.isEmpty()) return@withContext null

        for (sys in systemsWithFallback(platform)) {
            val entries = ensureIndex(context, sys, forceRefresh = false)
            if (entries.isEmpty()) continue
            val match = findBestMatch(candidates, sys, entries, normalizedRegions)
            if (match != null) {
                if (downloadFromLibretroFolders(repoNameFor(sys), match.fileName, outFile) == DownloadResult.SUCCESS) {
                    return@withContext outFile
                }
            } else if (repoNameFor(sys) == REPO_DOS) {
                val curated = findCuratedDosMatch(candidates, entries)
                if (curated != null && downloadFromLibretroFolders(curated.repo, curated.fileName, outFile) == DownloadResult.SUCCESS) {
                    return@withContext outFile
                }
            }
        }
        if (repoNameFor(platform) == REPO_DOS) {
            val cross = findCuratedCrossPlatformMatch(candidates)
            if (cross != null && downloadFromLibretroFolders(cross.repo, cross.fileName, outFile) == DownloadResult.SUCCESS) {
                return@withContext outFile
            }
        }
        for (probeName in directProbeTitleNames(title, normalizedRegions)) {
            val sanitized = sanitizeLibretroFileName(probeName)
            if (downloadFromLibretroFolders(repoNameFor(platform), "$sanitized.png", outFile) == DownloadResult.SUCCESS) {
                return@withContext outFile
            }
        }
        val rawExplicit = explicitCoverUrl?.trim()?.takeIf { it.isNotBlank() && it != validExplicit }
        if (rawExplicit != null) {
            if (downloadImageToFile(rawExplicit, outFile, httpClientOverride = SgwApiClient.imageHttpClient) != null) {
                return@withContext outFile
            }
        }
        null
    }

    private suspend fun downloadFromLibretroFolders(repo: String, fileName: String, outFile: File): DownloadResult {
        var sawTransient = false
        for (folder in LIBRETRO_FOLDERS) {
            for (url in buildImageUrlsForRepo(repo, fileName, folder)) {
                when (downloadImageWithOutcome(url, outFile)) {
                    DownloadResult.SUCCESS -> return DownloadResult.SUCCESS
                    DownloadResult.TRANSIENT_ERROR -> sawTransient = true
                    DownloadResult.NOT_FOUND -> Unit
                }
            }
        }
        return if (sawTransient) DownloadResult.TRANSIENT_ERROR else DownloadResult.NOT_FOUND
    }

    private fun systemsWithFallback(platform: ConsoleSystem): List<ConsoleSystem> = when (platform) {
        ConsoleSystem.MS_DOS -> listOf(ConsoleSystem.MS_DOS)
        ConsoleSystem.IBM_PCJR,
        ConsoleSystem.TANDY_VIS,
        ConsoleSystem.WINDOWS_3X,
        ConsoleSystem.WINDOWS_9X,
        -> listOf(platform, ConsoleSystem.MS_DOS)
        ConsoleSystem.MSX -> listOf(ConsoleSystem.MSX, ConsoleSystem.MSX2)
        ConsoleSystem.SPECTRAVIDEO_SV318 -> listOf(platform, ConsoleSystem.MSX, ConsoleSystem.MSX2)
        ConsoleSystem.MSX2 -> listOf(ConsoleSystem.MSX2, ConsoleSystem.MSX)
        ConsoleSystem.MSX2_PLUS -> listOf(ConsoleSystem.MSX2_PLUS, ConsoleSystem.MSX2, ConsoleSystem.MSX)
        ConsoleSystem.MSX_TURBO_R -> listOf(ConsoleSystem.MSX_TURBO_R, ConsoleSystem.MSX2, ConsoleSystem.MSX)
    }

    fun getCachedBoxArtPath(
        context: Context,
        rom: RomEntry,
        allowLibretro: Boolean = true,
        allowRa: Boolean = false,
    ): String? {
        val key = coverKey(rom)
        val custom = File(customDir(context), "$key.png")
        if (custom.isFile && custom.length() > 128L) return custom.absolutePath

        if (allowLibretro) {
            val cached = File(libretroCacheDir(context), "$key.png")
            if (cached.isFile && cached.length() > 128L) return cached.absolutePath
        }
        if (allowRa) {
            val raCached = File(raCacheDir(context), "$key.png")
            if (raCached.isFile && raCached.length() > 128L) return raCached.absolutePath
            val fallbackCached = File(libretroCacheDir(context), "$key.png")
            if (fallbackCached.isFile && fallbackCached.length() > 128L) return fallbackCached.absolutePath
        }
        return null
    }

    fun getCustomCoverFile(context: Context, rom: RomEntry): File =
        File(customDir(context), "${coverKey(rom)}.png")

    fun hasCustomCover(context: Context, rom: RomEntry): Boolean {
        val custom = getCustomCoverFile(context, rom)
        return custom.isFile && custom.length() > 128L
    }

    fun getCustomCoverPath(context: Context, rom: RomEntry): String? {
        val custom = getCustomCoverFile(context, rom)
        return if (custom.isFile && custom.length() > 128L) custom.absolutePath else null
    }

    fun clearCustomCover(context: Context, rom: RomEntry): Boolean {
        val custom = getCustomCoverFile(context, rom)
        return custom.exists() && custom.delete()
    }

    suspend fun saveCustomCover(context: Context, rom: RomEntry, uri: Uri): String? = withContext(Dispatchers.IO) {
        val key = coverKey(rom)
        val outFile = File(customDir(context), "$key.png")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            if (outFile.length() > 128L) outFile.absolutePath else null
        }.getOrNull()
    }

    fun clearAllCachedCovers(context: Context): Int {
        failedLibretro.clear()
        failedRa.clear()
        var removed = 0
        libretroCacheDir(context).listFiles()?.forEach { f ->
            if (f.name.endsWith(".png") && f.delete()) removed++
        }
        raCacheDir(context).listFiles()?.forEach { f ->
            if (f.name.endsWith(".png") && f.delete()) removed++
        }
        sgwCoverCacheDir(context).listFiles()?.forEach { f ->
            if (f.delete()) removed++
        }
        return removed
    }

    suspend fun fetchOrGetBoxArt(
        context: Context,
        rom: RomEntry,
        useLibretro: Boolean = true,
        useRa: Boolean = false,
        forceRefresh: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        val key = coverKey(rom)
        getCustomCoverPath(context, rom)?.let { return@withContext it }

        if (!useLibretro && !useRa) return@withContext null

        if (!forceRefresh) {
            getCachedBoxArtPath(context, rom, allowLibretro = useLibretro, allowRa = useRa)?.let {
                return@withContext it
            }
        } else {
            failedLibretro.remove(key)
            failedRa.remove(key)
        }

        if (rom.isCloudSgw && !rom.sgwCoverUrl.isNullOrBlank()) {
            cacheSgwCoverForRom(context, rom, rom.sgwCoverUrl)?.let { return@withContext it }
        }

        if (useLibretro) {
            fetchSgwCatalogBoxArt(context, rom, key)?.let { return@withContext it }
            fetchLibretroBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
        }
        if (useRa) {
            fetchRaBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
            if (!useLibretro) {
                fetchSgwCatalogBoxArt(context, rom, key)?.let { return@withContext it }
                fetchLibretroBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
            }
        }
        null
    }

    suspend fun cacheSgwCoverForRom(
        context: Context,
        rom: RomEntry,
        coverUrl: String?,
        preCachedFile: File? = null,
    ): String? = withContext(Dispatchers.IO) {
        val outFile = File(libretroCacheDir(context), "${coverKey(rom)}.png")
        if (outFile.isFile && outFile.length() > 128L) return@withContext outFile.absolutePath
        if (preCachedFile != null && preCachedFile.isFile && preCachedFile.length() > 128L) {
            runCatching {
                preCachedFile.copyTo(outFile, overwrite = true)
            }
            if (outFile.isFile && outFile.length() > 128L) return@withContext outFile.absolutePath
        }
        val validUrl = coverUrl?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
        downloadImageToFile(validUrl, outFile, httpClientOverride = SgwApiClient.imageHttpClient)
    }

    private suspend fun fetchSgwCatalogBoxArt(
        context: Context,
        rom: RomEntry,
        key: String,
    ): String? {
        var snapshot = StormGamesWorldViewModel.sharedSnapshot.value
        if (snapshot.allMainGames.isEmpty()) {
            sgwColdWarmMutex.withLock {
                snapshot = StormGamesWorldViewModel.sharedSnapshot.value
                val now = System.currentTimeMillis()
                if (snapshot.allMainGames.isEmpty() && now - lastSgwColdWarmMs > 45_000L) {
                    lastSgwColdWarmMs = now
                    runCatching {
                        StormGamesWorldViewModel.refreshSharedCatalog(
                            WindosPrefs.getCachedRoms(),
                            forceRefresh = false,
                        )
                    }
                    snapshot = StormGamesWorldViewModel.sharedSnapshot.value
                }
            }
        }
        val installedMeta = WindosPrefs.getSgwInstalledMeta()[rom.path]
        val romNorm = SgwVersionMatcher.normalizeTitle(rom.fileName)
            .ifBlank { SgwVersionMatcher.normalizeTitle(rom.title) }
        val pool = snapshot.gamesByPlatform[com.stormwindos.emulator.sgw.SgwPlatform.fromConsoleSystem(rom.system)].orEmpty() +
            snapshot.allMainGames.filter { it.platform.toConsoleSystem().isMsx == rom.system.isMsx } +
            snapshot.translations.filter { it.platform.toConsoleSystem().isMsx == rom.system.isMsx }
        val match = pool.firstOrNull { entry ->
            !entry.coverUrl.isNullOrBlank() && (
                (installedMeta != null && installedMeta.gameId > 0 && entry.id == installedMeta.gameId) ||
                    (!entry.fileName.isNullOrBlank() && entry.fileName.equals(rom.fileName, ignoreCase = true)) ||
                    (romNorm.isNotBlank() && entry.normalizedTitle == romNorm)
                )
        } ?: return null
        val url = match.coverUrl?.takeIf { it.isNotBlank() } ?: return null
        val outFile = File(libretroCacheDir(context), "$key.png")
        return downloadImageToFile(url, outFile, httpClientOverride = SgwApiClient.imageHttpClient)
    }

    private fun extractPreferredRegionsForRom(rom: RomEntry): List<String> {
        val extracted = SgwVersionMatcher.extractRegionsFromRom(null, rom.fileName, rom.title)
        return mapRegionsToLibretro(extracted).filter { it != "WORLD" }
    }

    private suspend fun fetchLibretroBoxArt(
        context: Context,
        rom: RomEntry,
        key: String,
        forceRefresh: Boolean,
    ): String? {
        if (!forceRefresh) {
            val lastFail = failedLibretro[key]
            if (lastFail != null && (System.currentTimeMillis() - lastFail) < 2L * 60 * 1000) {
                return null
            }
        }

        val systemsToTry = systemsWithFallback(rom.system)
        val preferredRegions = extractPreferredRegionsForRom(rom)
        val candidates = buildCandidates(rom, preferredRegions)
        val outFile = File(libretroCacheDir(context), "$key.png")
        var sawTransientError = false

        for (sys in systemsToTry) {
            val entries = ensureIndex(context, sys, forceRefresh)
            if (entries.isNotEmpty()) {
                val match = findBestMatch(candidates, sys, entries, preferredRegions)
                if (match != null) {
                    when (downloadFromLibretroFolders(repoNameFor(sys), match.fileName, outFile)) {
                        DownloadResult.SUCCESS -> return outFile.absolutePath
                        DownloadResult.TRANSIENT_ERROR -> sawTransientError = true
                        DownloadResult.NOT_FOUND -> Unit
                    }
                } else if (repoNameFor(sys) == REPO_DOS) {
                    val curated = findCuratedDosMatch(candidates, entries)
                    if (curated != null) {
                        when (downloadFromLibretroFolders(curated.repo, curated.fileName, outFile)) {
                            DownloadResult.SUCCESS -> return outFile.absolutePath
                            DownloadResult.TRANSIENT_ERROR -> sawTransientError = true
                            DownloadResult.NOT_FOUND -> Unit
                        }
                    }
                }
            }
        }

        if (repoNameFor(rom.system) == REPO_DOS) {
            val cross = findCuratedCrossPlatformMatch(candidates)
            if (cross != null) {
                when (downloadFromLibretroFolders(cross.repo, cross.fileName, outFile)) {
                    DownloadResult.SUCCESS -> return outFile.absolutePath
                    DownloadResult.TRANSIENT_ERROR -> sawTransientError = true
                    DownloadResult.NOT_FOUND -> Unit
                }
            }
        }

        for (name in directProbeNames(rom, preferredRegions)) {
            val sanitized = sanitizeLibretroFileName(name)
            when (downloadFromLibretroFolders(repoNameFor(rom.system), "$sanitized.png", outFile)) {
                DownloadResult.SUCCESS -> return outFile.absolutePath
                DownloadResult.TRANSIENT_ERROR -> sawTransientError = true
                DownloadResult.NOT_FOUND -> Unit
            }
        }

        if (!sawTransientError) {
            failedLibretro[key] = System.currentTimeMillis()
        }
        return null
    }

    private suspend fun fetchRaBoxArt(
        context: Context,
        rom: RomEntry,
        key: String,
        forceRefresh: Boolean,
    ): String? {
        if (!forceRefresh) {
            val lastFail = failedRa[key]
            if (lastFail != null && (System.currentTimeMillis() - lastFail) < 5L * 60 * 1000) {
                return null
            }
        }
        val romFile = File(rom.path)
        if (!romFile.isFile) return null
        val hash = RetroAchievementsClient.computeRaHash(romFile)
        if (hash.length != 32) return null

        val outFile = File(raCacheDir(context), "$key.png")
        val artUrl = RetroAchievementsClient.resolveGameBoxArtUrl(context, hash) ?: run {
            failedRa[key] = System.currentTimeMillis()
            return null
        }
        val saved = downloadImageToFile(artUrl, outFile)
        if (saved == null) {
            failedRa[key] = System.currentTimeMillis()
        }
        return saved
    }

    private suspend fun ensureIndex(
        context: Context,
        system: ConsoleSystem,
        forceRefresh: Boolean,
    ): List<IndexEntry> {
        if (!forceRefresh) {
            indexCache[system]?.let { if (it.isNotEmpty()) return it }
        }
        val mutex = indexMutexes[system] ?: return emptyList()
        return mutex.withLock {
            if (!forceRefresh) {
                indexCache[system]?.let { if (it.isNotEmpty()) return@withLock it }
            }

            val liveFile = downloadedIndexFile(context, system)
            if (forceRefresh) {
                fetchGithubTreeIndex(system)?.let { txt ->
                    runCatching { liveFile.writeText(txt) }
                    return@withLock parseIndex(system, txt)
                }
            }

            if (liveFile.isFile && liveFile.length() > 1024L) {
                runCatching { liveFile.readText() }.getOrNull()?.takeIf { it.isNotBlank() }?.let {
                    return@withLock parseIndex(system, it)
                }
            }

            val assetText = runCatching {
                context.assets.open(assetNameFor(system)).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.onFailure { Log.w(TAG, "Bundled index missing for $system: ${it.message}") }.getOrNull()

            if (!assetText.isNullOrBlank()) {
                return@withLock parseIndex(system, assetText)
            }

            fetchGithubTreeIndex(system)?.let { txt ->
                runCatching { liveFile.writeText(txt) }
                return@withLock parseIndex(system, txt)
            }

            emptyList()
        }
    }

    private fun fetchGithubTreeIndex(system: ConsoleSystem): String? {
        val repo = repoNameFor(system)
        val thumbnailsRepo = repo.replace("_", "%20")

        // 1. Try jsDelivr package tree API (no GitHub API rate limit)
        runCatching {
            val jsdUrl = "https://data.jsdelivr.com/v1/packages/gh/libretro-thumbnails/$repo@master?structure=flat"
            val req = Request.Builder()
                .url(jsdUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string()
                    val arr = body?.let { JSONObject(it).optJSONArray("files") }
                    if (arr != null) {
                        val names = ArrayList<String>(arr.length() / 2)
                        val prefix = "/Named_Boxarts/"
                        for (i in 0 until arr.length()) {
                            val p = arr.optJSONObject(i)?.optString("name").orEmpty()
                            if (p.startsWith(prefix) && p.endsWith(".png", ignoreCase = true)) {
                                names.add(p.removePrefix(prefix))
                            }
                        }
                        if (names.size >= 20) return names.sorted().joinToString("\n")
                    }
                }
            }
        }.onFailure { Log.d(TAG, "jsDelivr index fetch failed for $system: ${it.message}") }

        // 2. Try thumbnails.libretro.com directory listing mirror
        runCatching {
            val names = LinkedHashSet<String>()
            val hrefRegex = Regex("""href="([^"]+\.png)"""", RegexOption.IGNORE_CASE)
            val listUrl = "https://thumbnails.libretro.com/$thumbnailsRepo/Named_Boxarts/"
            val req = Request.Builder().url(listUrl).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val html = resp.body?.string().orEmpty()
                    for (m in hrefRegex.findAll(html)) {
                        val rawHref = m.groupValues[1].substringAfterLast('/').substringBefore('?')
                        val decoded = runCatching { java.net.URLDecoder.decode(rawHref, "UTF-8") }.getOrDefault(rawHref)
                        if (decoded.endsWith(".png", ignoreCase = true)) names.add(decoded)
                    }
                }
            }
            if (names.size >= 20) return names.sorted().joinToString("\n")
        }.onFailure { Log.d(TAG, "Libretro directory index fetch failed for $system: ${it.message}") }

        // 3. GitHub API tree fallback
        val rootTreeUrl = "https://api.github.com/repos/libretro-thumbnails/$repo/git/trees/master"
        return runCatching {
            val rootReq = Request.Builder()
                .url(rootTreeUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/vnd.github+json")
                .build()
            val subSha = client.newCall(rootReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONObject(resp.body?.string() ?: "{}").optJSONArray("tree") ?: return@use null
                var sha: String? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("path") == "Named_Boxarts") {
                        sha = obj.optString("sha").takeIf { it.isNotBlank() }
                        break
                    }
                }
                sha
            } ?: return@runCatching null

            val subReq = Request.Builder()
                .url("https://api.github.com/repos/libretro-thumbnails/$repo/git/trees/$subSha")
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(subReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val arr = JSONObject(body).optJSONArray("tree") ?: return@use null
                val names = ArrayList<String>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val p = obj.optString("path")
                    if (p.endsWith(".png")) {
                        names.add(p)
                    }
                }
                if (names.size < 20) null else names.sorted().joinToString("\n")
            }
        }.onFailure { Log.w(TAG, "GitHub tree fetch failed for $system: ${it.message}") }.getOrNull()
    }

    internal fun parseDosIndexForTest(lines: Sequence<String>): ParsedIndex =
        parseIndexLines(lines)

    internal fun findBestDosMatchForTitle(
        title: String,
        parsed: ParsedIndex,
        preferredRegions: List<String> = emptyList(),
    ): DosCoverMatch? {
        val candidates = buildSgwTitleVariants(title, preferredRegions)
        if (candidates.isEmpty()) return null
        val matched = findBestMatchInIndex(candidates, parsed.entries, parsed.exactMap, preferredRegions)
        if (matched != null) {
            return DosCoverMatch(REPO_DOS, matched.fileName)
        }
        return findCuratedDosMatch(candidates, parsed.entries)
            ?: findCuratedCrossPlatformMatch(candidates)
    }

    private fun parseIndex(system: ConsoleSystem, raw: String): List<IndexEntry> {
        val parsed = parseIndexLines(raw.lineSequence())
        exactIndexMultiMap[system] = parsed.exactMap.mapValues { it.value.toMutableList() }
        indexCache[system] = parsed.entries
        return parsed.entries
    }

    private fun parseIndexLines(lines: Sequence<String>): ParsedIndex {
        val exactMulti = HashMap<String, MutableList<IndexEntry>>(4096)
        val entries = ArrayList<IndexEntry>(4096)
        val parenGroupRegex = Regex("""\(([^)]+)\)""")

        lines.forEach { line ->
            val fileName = line.trim()
            if (fileName.isEmpty() || !fileName.endsWith(".png", ignoreCase = true)) return@forEach

            val regionTags = LinkedHashSet<String>()
            for (m in parenGroupRegex.findAll(fileName)) {
                val inner = m.groupValues[1]
                for (token in inner.split(Regex("""[,/]+"""))) {
                    when (token.trim().uppercase(Locale.ROOT)) {
                        "USA" -> regionTags.add("USA")
                        "EUROPE" -> regionTags.add("EUROPE")
                        "JAPAN" -> regionTags.add("JAPAN")
                        "AUSTRALIA" -> regionTags.add("AUSTRALIA")
                        "WORLD" -> regionTags.add("WORLD")
                    }
                }
            }

            val regionScore = when {
                fileName.contains("(USA, Europe", ignoreCase = true) -> 5
                "USA" in regionTags -> 4
                "WORLD" in regionTags -> 3
                "EUROPE" in regionTags -> 2
                "AUSTRALIA" in regionTags -> 2
                "JAPAN" in regionTags -> 1
                else -> 0
            }
            val isSecondary = fileName.contains("(Beta", ignoreCase = true) ||
                fileName.contains("(Proto", ignoreCase = true) ||
                fileName.contains("(Sample", ignoreCase = true) ||
                fileName.contains("(Demo", ignoreCase = true)

            val clean = fileName.removeSuffix(".png").substringBefore(" (").substringBefore(" [")
            val norm = normalize(clean)
            if (norm.isNotEmpty()) {
                val toks = norm.split(' ').filter { it.isNotEmpty() }.toSet()
                val entry = IndexEntry(
                    fileName = fileName,
                    normalized = norm,
                    tokens = toks,
                    regionScore = regionScore,
                    regionTags = regionTags,
                    isSecondaryRelease = isSecondary,
                )
                entries.add(entry)
                exactMulti.getOrPut(norm) { ArrayList(2) }.add(entry)
            }
        }

        return ParsedIndex(entries = entries, exactMap = exactMulti)
    }

    private fun regionMatchRank(entry: IndexEntry, preferredRegions: List<String>): Int {
        if (preferredRegions.isEmpty()) return 0
        if ("RUSSIA" in preferredRegions &&
            preferredRegions.none { it == "USA" || it == "EUROPE" || it == "JAPAN" || it == "AUSTRALIA" }
        ) {
            return when {
                "USA" in entry.regionTags -> 3
                "EUROPE" in entry.regionTags -> 2
                "WORLD" in entry.regionTags -> 1
                else -> 0
            }
        }
        val primary = preferredRegions.first()
        return when {
            entry.regionTags.size == 1 && entry.regionTags.first() == primary -> 5
            preferredRegions.all { it in entry.regionTags } -> 4
            entry.regionTags.any { it in preferredRegions } -> 3
            "WORLD" in entry.regionTags -> 2
            "WORLD" in preferredRegions -> 1
            else -> 0
        }
    }

    private fun compareEntriesByRegion(a: IndexEntry, b: IndexEntry, preferredRegions: List<String>): Int {
        val rankCmp = regionMatchRank(a, preferredRegions).compareTo(regionMatchRank(b, preferredRegions))
        if (rankCmp != 0) return rankCmp
        val primaryReleaseCmp = (!a.isSecondaryRelease).compareTo(!b.isSecondaryRelease)
        if (primaryReleaseCmp != 0) return primaryReleaseCmp
        return a.regionScore.compareTo(b.regionScore)
    }

    private fun findBestMatch(
        candidates: List<String>,
        system: ConsoleSystem,
        entries: List<IndexEntry>,
        preferredRegions: List<String> = emptyList(),
    ): IndexEntry? {
        val exactMap = exactIndexMultiMap[system] ?: emptyMap()
        return findBestMatchInIndex(candidates, entries, exactMap, preferredRegions)
    }

    private fun findBestMatchInIndex(
        candidates: List<String>,
        entries: List<IndexEntry>,
        exactMap: Map<String, List<IndexEntry>>,
        preferredRegions: List<String> = emptyList(),
    ): IndexEntry? {
        for (c in candidates) {
            val norm = normalize(c)
            if (norm.isEmpty()) continue
            val variants = exactMap[norm]
            if (!variants.isNullOrEmpty()) {
                return variants.maxWithOrNull { a, b -> compareEntriesByRegion(a, b, preferredRegions) }
            }
        }

        var best: IndexEntry? = null
        var bestComposite = 0.0
        var bestTitleScore = 0.0
        var bestJaccard = 0.0
        for (c in candidates) {
            val norm = normalize(c)
            if (norm.length < 2) continue
            val tokens = norm.split(' ').filter { it.isNotEmpty() }.toSet()
            if (tokens.isEmpty()) continue
            for (e in entries) {
                if (e.tokens.isEmpty()) continue
                val inter = tokens.intersect(e.tokens).size.toDouble()
                if (inter == 0.0) continue
                val union = tokens.union(e.tokens).size.toDouble()
                val jaccard = inter / union
                val contain = inter / minOf(tokens.size, e.tokens.size).toDouble()
                var titleScore = jaccard * 0.72 + contain * 0.28
                if (jaccard >= 0.72) {
                    titleScore = maxOf(titleScore, jaccard)
                }
                if (e.normalized.startsWith(norm) || norm.startsWith(e.normalized)) {
                    titleScore += 0.08
                }
                val regRank = regionMatchRank(e, preferredRegions)
                val composite = titleScore +
                    regRank * 0.05 +
                    (if (!e.isSecondaryRelease) 0.01 else 0.0) +
                    e.regionScore * 0.002

                if (composite > bestComposite) {
                    bestComposite = composite
                    bestTitleScore = titleScore
                    bestJaccard = jaccard
                    best = e
                }
            }
        }
        return if (bestJaccard >= 0.72 || bestTitleScore >= FUZZY_MATCH_THRESHOLD) best else null
    }

    private suspend fun downloadImageToFile(
        url: String,
        outFile: File,
        httpClientOverride: OkHttpClient? = null,
    ): String? {
        return when (downloadImageWithOutcome(url, outFile, httpClientOverride)) {
            DownloadResult.SUCCESS -> outFile.absolutePath
            else -> null
        }
    }

    private suspend fun downloadImageWithOutcome(
        url: String,
        outFile: File,
        httpClientOverride: OkHttpClient? = null,
    ): DownloadResult {
        val parent = outFile.parentFile ?: return DownloadResult.NOT_FOUND
        parent.mkdirs()
        val host = runCatching { URI(url).host.orEmpty().lowercase(Locale.ROOT) }.getOrDefault("")
        val ua = if (host == "retroachievements.org" || host.endsWith(".retroachievements.org")) {
            RetroAchievementsClient.buildUserAgent()
        } else {
            USER_AGENT
        }
        val activeClient = httpClientOverride ?: if (
            host == "stormgamesworld.ru" || host.endsWith(".stormgamesworld.ru")
        ) {
            SgwApiClient.imageHttpClient
        } else {
            client
        }

        for (attempt in 0..2) {
            val tmpFile = File(parent, "${outFile.name}.tmp_${System.nanoTime()}")
            val outcome = downloadSemaphore.withPermit {
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", ua)
                        .build()
                    activeClient.newCall(req).execute().use { resp ->
                        val code = resp.code
                        if (code == 404 || code == 410 || code == 400) {
                            return@withPermit DownloadResult.NOT_FOUND
                        }
                        if (code == 429 || code >= 500) {
                            return@withPermit DownloadResult.TRANSIENT_ERROR
                        }
                        if (!resp.isSuccessful) {
                            return@withPermit DownloadResult.NOT_FOUND
                        }
                        val bytes = resp.body?.bytes() ?: return@withPermit DownloadResult.NOT_FOUND
                        if (!isValidImageBytes(bytes)) return@withPermit DownloadResult.NOT_FOUND
                        FileOutputStream(tmpFile, false).use {
                            it.write(bytes)
                            it.flush()
                        }
                        if (outFile.exists() && !outFile.delete()) {
                            return@withPermit DownloadResult.TRANSIENT_ERROR
                        }
                        if (!tmpFile.renameTo(outFile)) {
                            tmpFile.copyTo(outFile, overwrite = true)
                        }
                        if (outFile.isFile && outFile.length() > 128L) {
                            DownloadResult.SUCCESS
                        } else {
                            DownloadResult.TRANSIENT_ERROR
                        }
                    }
                } catch (_: Throwable) {
                    DownloadResult.TRANSIENT_ERROR
                } finally {
                    if (tmpFile.exists()) {
                        runCatching { tmpFile.delete() }
                    }
                }
            }
            if (outcome != DownloadResult.TRANSIENT_ERROR) {
                return outcome
            }
            if (attempt < 2) {
                delay(180L * (attempt + 1))
            }
        }
        return DownloadResult.TRANSIENT_ERROR
    }

    private fun isValidImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 128) return false
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isJpg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isWebp = bytes[0] == 0x52.toByte() && bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() && bytes[3] == 0x46.toByte()
        val isGif = bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte() && bytes[2] == 0x46.toByte()
        return isPng || isJpg || isWebp || isGif
    }

    private val japanRomajiAliases: Map<String, List<String>> = mapOf(
        "metal gear 2 solid snake" to listOf("metal gear 2 solid snake"),
        "snatcher" to listOf("snatcher"),
        "vampire killer" to listOf("akumajou dracula"),
        "castlevania" to listOf("akumajou dracula"),
        "nemesis 2" to listOf("gradius 2"),
        "salamander" to listOf("salamander"),
        "parodius" to listOf("parodius"),
        "ys" to listOf("ys"),
        "dragon slayer iv" to listOf("dragon slayer 4"),
    )

    private val curatedDosAliases: Map<String, String> = mapOf(
        "a 10 tank killer" to "A Tank Killer.png",
        "the elder scrolls arena" to "Elder Scrolls, The_ Arena.png",
        "elder scrolls arena" to "Elder Scrolls, The_ Arena.png",
        "the elder scrolls daggerfall" to "Elder Scrolls, The_ Daggerfall.png",
        "elder scrolls daggerfall" to "Elder Scrolls, The_ Daggerfall.png",
        "bat 2" to "BAT 2_ The Koshan Conspiracy.png",
        "b a t 2" to "BAT 2_ The Koshan Conspiracy.png",
        "soldiers of fortune" to "The Chaos Engine.png",
        "supremacy" to "Overlord.png",
        "supremacy your will be done" to "Overlord.png",
        "the terminator rampage" to "Terminator, The_ Rampage.png",
        "terminator rampage" to "Terminator, The_ Rampage.png",
        "ultima 0 akalabeth" to "Akalabeth_ World of Doom.png",
        "ultima o akalabeth" to "Akalabeth_ World of Doom.png",
        "akalabeth" to "Akalabeth_ World of Doom.png",
        "kingdom the far reaches" to "Kingdom I_ The Far Reaches.png",
        "corridor 8" to "Corridor 7_ Alien Invasion.png",
        "corridor 8 galactic wars" to "Corridor 7_ Alien Invasion.png",
    )

    private val curatedCrossPlatformCovers: Map<String, DosCoverMatch> = mapOf(
        "bat" to DosCoverMatch("Commodore_-_Amiga", "B.A.T. (Europe).png"),
        "b a t" to DosCoverMatch("Commodore_-_Amiga", "B.A.T. (Europe).png"),
        "jet set willy" to DosCoverMatch("Microsoft_-_MSX", "Jet Set Willy (Japan).png"),
        "jet set willy 2" to DosCoverMatch("Sinclair_-_ZX_Spectrum", "Jet Set Willy II - The Final Frontier (Europe).png"),
        "super star wars" to DosCoverMatch("Nintendo_-_Super_Nintendo_Entertainment_System", "Super Star Wars (USA).png"),
        "night hunter" to DosCoverMatch("Commodore_-_Amiga", "Night Hunter (Europe).png"),
    )

    private val dosSuffixStripRegex = Regex(
        """(?i)(?:\s*:\s*|\s+-\s+|\s+)(?:eXoHOG|eXoDOS|eXoWin3x|Conspiracy|Deluxe Edition|Deluxe CD Edition|Max Pack|Enhanced Edition|Collector's Edition|Collector's CD-ROM|Special Edition|Gold Edition|Extended Edition|Complete Edition|Complete|Anthology|CD-ROM)\s*$""",
    )

    private val possessivePrefixRegex = Regex(
        """(?i)^(?:Disney's|Sid Meier's|Tom Clancy's|Clive Barker's|id Software's|Origin's|Sierra's|LucasArts')\s+""",
    )

    private val dottedAcronymRegex = Regex("""\b([A-Za-z])\.([A-Za-z])(?:\.([A-Za-z]))?(?:\.([A-Za-z]))?\.?""")

    private fun findCuratedDosMatch(
        candidates: List<String>,
        entries: List<IndexEntry>,
    ): DosCoverMatch? {
        for (c in candidates) {
            val norm = normalize(c)
            val target = curatedDosAliases[norm] ?: continue
            val exact = entries.firstOrNull { it.fileName.equals(target, ignoreCase = true) }
            return DosCoverMatch(REPO_DOS, exact?.fileName ?: target)
        }
        return null
    }

    private fun findCuratedCrossPlatformMatch(candidates: List<String>): DosCoverMatch? {
        for (c in candidates) {
            val norm = normalize(c)
            curatedCrossPlatformCovers[norm]?.let { return it }
        }
        return null
    }

    private fun addTitleOrderVariants(title: String, out: LinkedHashSet<String>) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        out.add(trimmed)

        val articleMatch = Regex("""(?i)^(The|An|A)\s+(.+)$""").find(trimmed)
        if (articleMatch != null) {
            val art = articleMatch.groupValues[1]
            val rest = articleMatch.groupValues[2].trim()
            val sepIdx = rest.indexOf(':').takeIf { it > 0 } ?: rest.indexOf(" - ").takeIf { it > 0 }
            if (sepIdx != null && sepIdx > 0) {
                val mainPart = rest.substring(0, sepIdx).trim()
                val subPart = rest.substring(sepIdx).trimStart(':', '-', ' ').trim()
                out.add("$mainPart, $art - $subPart")
                out.add("$mainPart, ${art}_ $subPart")
                out.add("$mainPart, $art: $subPart")
            }
            out.add("$rest, $art")
        }

        val trailingArticleMatch = Regex("""(?i)^([^,]+),\s*(The|An|A)(?:\s*[:_-]\s*(.+))?$""").find(trimmed)
        if (trailingArticleMatch != null) {
            val mainPart = trailingArticleMatch.groupValues[1].trim()
            val art = trailingArticleMatch.groupValues[2].trim()
            val subPart = trailingArticleMatch.groupValues[3].trim()
            if (subPart.isNotEmpty()) {
                out.add("$art $mainPart: $subPart")
                out.add("$art $mainPart - $subPart")
            } else {
                out.add("$art $mainPart")
            }
        }

        if (trimmed.contains(":")) {
            out.add(trimmed.replace(": ", "_ ").replace(":", "_"))
            out.add(trimmed.replace(": ", " - ").replace(":", " -"))
            val left = trimmed.substringBefore(":").trim()
            val right = trimmed.substringAfter(":").trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                out.add("$right: $left")
                out.add("$right $left")
            }
        }
        if (trimmed.contains("_")) {
            out.add(trimmed.replace("_ ", ": ").replace("_", ":"))
            out.add(trimmed.replace("_ ", " - ").replace("_", " "))
        }
        if (trimmed.contains(" - ")) {
            val left = trimmed.substringBefore(" - ").trim()
            val right = trimmed.substringAfter(" - ").trim()
            if (left.isNotEmpty() && right.isNotEmpty()) {
                out.add("$right: $left")
                out.add("$right - $left")
            }
            out.add(left)
        }
    }

    private fun buildSgwTitleVariants(
        title: String,
        preferredRegions: List<String> = emptyList(),
    ): List<String> {
        val raw = title.trim()
        if (raw.isEmpty()) return emptyList()
        val stripped = raw
            .replace(Regex("""\[[^\]]*]"""), " ")
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val res = LinkedHashSet<String>()
        if ("JAPAN" in preferredRegions) {
            val lookupKeys = listOf(normalize(stripped), normalize(raw)).filter { it.isNotBlank() }.distinct()
            for (key in lookupKeys) {
                japanRomajiAliases[key]?.forEach(res::add)
            }
        }

        val seeds = LinkedHashSet<String>()
        if (stripped.isNotBlank()) {
            seeds.add(stripped)
            var current = stripped
            repeat(3) {
                val trimmedSuffix = dosSuffixStripRegex.replace(current, "").trim()
                if (trimmedSuffix.isNotEmpty() && trimmedSuffix != current) {
                    seeds.add(trimmedSuffix)
                    current = trimmedSuffix
                }
            }
            val noPrefix = possessivePrefixRegex.replace(stripped, "").trim()
            if (noPrefix.isNotEmpty() && noPrefix != stripped) {
                seeds.add(noPrefix)
            }
            val underscoredSpaces = stripped.replace("_", " ").replace(Regex("""\s+"""), " ").trim()
            if (underscoredSpaces.isNotEmpty()) seeds.add(underscoredSpaces)
            val noVer = stripped.replace(
                Regex("""\b(v\d[\d.]*|rev\s*\d+|rus|eng|mod|m\.\s*rus|hack|patched|dos|msx|msx2|win3x|win9x)\b""", RegexOption.IGNORE_CASE),
                " ",
            ).replace(Regex("""\s+"""), " ").trim()
            if (noVer.isNotBlank()) seeds.add(noVer)
        }
        seeds.add(raw)

        for (s in seeds) {
            addTitleOrderVariants(s, res)
            val arabic = s
                .replace(Regex("""\bVIII\b"""), "8")
                .replace(Regex("""\bVII\b"""), "7")
                .replace(Regex("""\bVI\b"""), "6")
                .replace(Regex("""\bIV\b"""), "4")
                .replace(Regex("""\bIII\b"""), "3")
                .replace(Regex("""\bII\b"""), "2")
            if (arabic != s) addTitleOrderVariants(arabic, res)
        }
        return res.filter { it.isNotBlank() }
    }

    private fun buildCandidates(
        rom: RomEntry,
        preferredRegions: List<String> = emptyList(),
    ): List<String> {
        val raw = rom.fileName.substringBeforeLast('.')
        val res = LinkedHashSet<String>(buildSgwTitleVariants(raw, preferredRegions))
        if (rom.title.isNotBlank() && rom.title.length >= 2) {
            res.add(rom.title.trim())
        }
        return res.toList()
    }

    private fun directProbeNames(rom: RomEntry, preferredRegions: List<String>): List<String> {
        val raw = rom.fileName.substringBeforeLast('.').trim()
        val out = LinkedHashSet<String>()
        out.add(raw)
        out.addAll(directProbeTitleNames(raw, preferredRegions))
        return out.filter { it.isNotBlank() }
    }

    private fun directProbeTitleNames(rawTitle: String, preferredRegions: List<String>): List<String> {
        val raw = rawTitle.trim()
        val clean = raw.replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .replace(":", " -")
        val out = LinkedHashSet<String>()
        if (raw.isNotBlank()) out.add(raw)
        if (clean.isNotBlank()) {
            for (reg in preferredRegions) {
                when (reg) {
                    "USA" -> {
                        out.add("$clean (USA)")
                        out.add("$clean (USA, Europe)")
                    }
                    "EUROPE" -> out.add("$clean (Europe)")
                    "JAPAN" -> out.add("$clean (Japan)")
                    "AUSTRALIA" -> out.add("$clean (Australia)")
                    "WORLD" -> out.add("$clean (World)")
                }
            }
            out.add("$clean (USA, Europe)")
            out.add("$clean (USA)")
            out.add("$clean (Europe)")
            out.add("$clean (World)")
            out.add("$clean (Japan)")
        }
        return out.filter { it.isNotBlank() }
    }

    internal fun sanitizeLibretroFileName(name: String): String {
        val sb = StringBuilder(name.length)
        for (c in name) {
            sb.append(if (c in "&*/:`<>?\\|\"") '_' else c)
        }
        return sb.toString().trim()
    }

    private fun sha1Hex24(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun normalize(value: String): String {
        val collapsedAcronyms = dottedAcronymRegex.replace(value) { m ->
            buildString {
                for (i in 1..4) append(m.groupValues[i])
            }
        }
        val decomposed = Normalizer.normalize(collapsedAcronyms, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{M}+"""), "")
            .lowercase(Locale.ROOT)
            .replace("&", " and ")
            .replace("'", "")
            .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ")
            .replace(Regex("""\b(19\d\d|20\d\d)\b"""), " ")
            .replace(Regex("""\bviii\b"""), "8")
            .replace(Regex("""\bvii\b"""), "7")
            .replace(Regex("""\bvi\b"""), "6")
            .replace(Regex("""\biv\b"""), "4")
            .replace(Regex("""\biii\b"""), "3")
            .replace(Regex("""\bii\b"""), "2")
            .replace(Regex("""\bv\b"""), "5")
            .replace(Regex("""[^a-z0-9]+"""), " ")
            .trim()
            .replace(Regex("""\s+"""), " ")
    }
}
