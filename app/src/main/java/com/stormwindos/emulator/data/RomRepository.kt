package com.stormwindos.emulator.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModTagExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

object RomRepository {
    private const val ASSETS_VERSION = "1.5.0"

    internal val GAMES_PLATFORM_SUBPATHS = listOf(
        "PERSONAL COMPUTERS/Microsoft MS-DOS",
        "PERSONAL COMPUTERS/Microsoft MSX",
        "PERSONAL COMPUTERS/Microsoft MSX2",
        "PERSONAL COMPUTERS/Microsoft MSX2+",
        "PERSONAL COMPUTERS/Microsoft MSX Turbo R",
        "PERSONAL COMPUTERS/Microsoft Windows 3x",
        "PERSONAL COMPUTERS/Microsoft Windows 9x",
        "PERSONAL COMPUTERS/Microsoft Windows NT",
        "PERSONAL COMPUTERS/Microsoft Windows 2000",
        "PERSONAL COMPUTERS/Microsoft Windows XP",
        "PERSONAL COMPUTERS/IBM PC",
        "PERSONAL COMPUTERS/IBM PCjr",
        "PERSONAL COMPUTERS/IBM OS-2",
        "PERSONAL COMPUTERS/Искра-1030",
        "PERSONAL COMPUTERS/Поиск",
        "PERSONAL COMPUTERS/Электроника МС 1502",
        "PERSONAL COMPUTERS/SpectraVideo SV-318",
        "PERSONAL COMPUTERS/SpectraVideo SV-328",
        "CONSOLES/Daewoo Zemmix",
        "CONSOLES/Tandy Memorex VIS",
        "VR AR HEADSETS/Forte VFX1",
    )

    val SUPPORTED_EXTENSIONS: Set<String> = ArchivePayloadHelper.SUPPORTED_ROM_EXTENSIONS

    private val REJECTED_EXTENSIONS = setOf(
        "col", "sg", "sc", "sf", "sf7", "mv", "omv",
    )

    private val REJECTED_KEYWORDS = listOf(
        "colecovision", "sg-1000", "sg1000", "sc-3000", "sc3000", "sf-7000", "sf7000",
        "windows 7", "windows_7", "win 7", "win7",
        "windows 8", "windows_8", "win 8", "win8",
        "windows 10", "windows_10", "win 10", "win10",
        "windows 11", "windows_11", "win 11", "win11",
    )

    private val EXO_MARKERS = listOf(
        "exodos", "exo_dos", "exo-dos",
        "exowin3x", "exo_win3x", "exo-win3x",
        "exowin9x", "exo_win9x", "exo-win9x",
        "!dos", "!win3x", "!win9x",
    )

    fun isDirectoryActuallyWritable(dir: File): Boolean {
        if (!dir.isDirectory) return false
        return runCatching {
            val probe = File(dir, ".storm_probe_${System.nanoTime()}")
            FileOutputStream(probe).use { it.write(0) }
            probe.delete()
            true
        }.getOrDefault(false)
    }

    fun getGuaranteedWritableRomsDir(context: Context): File {
        val candidates = listOfNotNull(
            context.getExternalFilesDir(null)?.let { File(it, "roms") },
            File(context.filesDir, "roms"),
        )
        for (c in candidates) {
            runCatching { c.mkdirs() }
            if (isDirectoryActuallyWritable(c)) return c
        }
        return File(context.filesDir, "roms").apply { mkdirs() }
    }

    fun getDefaultRomsDir(context: Context): File {
        val ext = File(Environment.getExternalStorageDirectory(), "STORM WINDOS/roms")
        if (runCatching { ext.mkdirs(); isDirectoryActuallyWritable(ext) }.getOrDefault(false)) {
            return ext
        }
        return getGuaranteedWritableRomsDir(context)
    }

    fun getSystemDir(context: Context): File {
        ensureRuntimeAssetsExtracted(context)
        return context.filesDir
    }

    fun getPc86BiosDir(context: Context): File {
        ensureRuntimeAssetsExtracted(context)
        return File(context.filesDir, "pc86_bios").apply { mkdirs() }
    }

    fun ensureRuntimeAssetsExtracted(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            val msxOut = File(appCtx.filesDir, "msx_system")
            val msxMarker = File(msxOut, ".extracted_$ASSETS_VERSION")
            if (!msxMarker.exists()) {
                copyAssetDir(appCtx, "msx_system", msxOut)
                msxMarker.parentFile?.mkdirs()
                msxMarker.writeText(ASSETS_VERSION)
            }

            val pc86Out = File(appCtx.filesDir, "pc86_bios")
            val pc86Marker = File(pc86Out, ".extracted_$ASSETS_VERSION")
            if (!pc86Marker.exists() || !File(pc86Out, "BIOS-bochs-latest").exists()) {
                copyAssetDir(appCtx, "pc86_bios", pc86Out)
                pc86Marker.parentFile?.mkdirs()
                pc86Marker.writeText(ASSETS_VERSION)
            }
        }
    }

    private fun copyAssetDir(context: Context, assetPath: String, outDir: File) {
        val list = context.assets.list(assetPath) ?: return
        if (list.isEmpty()) {
            outDir.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outDir).use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            outDir.mkdirs()
            for (child in list) {
                copyAssetDir(context, "$assetPath/$child", File(outDir, child))
            }
        }
    }

    fun isRejectedPath(path: String): Boolean {
        val low = path.lowercase(Locale.ROOT)
        val ext = low.substringAfterLast('.', "")
        if (ext in REJECTED_EXTENSIONS) return true
        return REJECTED_KEYWORDS.any { it in low }
    }

    fun isExoCollectionPath(path: String): Boolean {
        val low = path.lowercase(Locale.ROOT)
        if (low.endsWith(".exo")) return true
        return EXO_MARKERS.any { it in low }
    }

    private fun isSupportedFilename(fileName: String): Boolean {
        val low = fileName.lowercase(Locale.ROOT)
        if (low.endsWith(".tar.gz") || low.endsWith(".tar.bz2") || low.endsWith(".tar.xz")) return true
        val ext = low.substringAfterLast('.', "")
        return ext in SUPPORTED_EXTENSIONS
    }

    fun discoverAutoPlatformFolders(): List<String> {
        val extRoots = listOfNotNull(
            runCatching { Environment.getExternalStorageDirectory() }.getOrNull(),
            File("/storage/emulated/0"),
        ).distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }

        val discovered = ArrayList<String>()
        val seenDirs = HashSet<String>()
        for (extRoot in extRoots) {
            val gamesDir = File(extRoot, "GAMES")
            if (!gamesDir.isDirectory) continue
            for (subPath in GAMES_PLATFORM_SUBPATHS) {
                val dir = File(gamesDir, subPath)
                if (dir.isDirectory && dir.canRead() && runCatching { dir.listFiles() != null }.getOrDefault(false)) {
                    val canon = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
                    if (seenDirs.add(canon)) {
                        discovered.add(dir.absolutePath)
                    }
                }
            }
        }
        return discovered
    }

    private fun resolveExternalDocIdToFilePath(rawDocId: String?): String? {
        val docId = Uri.decode(rawDocId.orEmpty()).trim()
        if (docId.isBlank() || ':' !in docId) return null
        val split = docId.split(':', limit = 2)
        val vol = split[0].trim()
        val rel = split.getOrElse(1) { "" }.trim('/')
        return if (vol.equals("primary", ignoreCase = true)) {
            val base = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
                ?: File("/storage/emulated/0")
            if (rel.isEmpty()) base.absolutePath else File(base, rel).absolutePath
        } else if (vol.isNotBlank()) {
            if (rel.isEmpty()) "/storage/$vol" else File("/storage/$vol", rel).absolutePath
        } else {
            null
        }
    }

    private fun resolveSafTreeToFilePath(treeUri: Uri): String? {
        if (treeUri.authority != "com.android.externalstorage.documents") return null
        val docId = runCatching {
            if (DocumentsContract.isDocumentUri(null, treeUri)) {
                DocumentsContract.getDocumentId(treeUri)
            } else {
                DocumentsContract.getTreeDocumentId(treeUri)
            }
        }.getOrNull() ?: runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        return resolveExternalDocIdToFilePath(docId)
    }

    private fun resolveSafDocToFilePath(docUri: Uri): String? {
        if (docUri.scheme == "file") return docUri.path
        if (docUri.authority != "com.android.externalstorage.documents") return null
        val docId = runCatching { DocumentsContract.getDocumentId(docUri) }.getOrNull()
        return resolveExternalDocIdToFilePath(docId)
    }

    private fun resolveSafTreeLabel(treeUri: Uri, rawFolder: String): String {
        resolveSafTreeToFilePath(treeUri)?.let { return it }
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (!treeId.isNullOrBlank()) return Uri.decode(treeId)
        return Uri.decode(rawFolder)
    }

    suspend fun scanFolders(context: Context, forceRescan: Boolean = false): List<RomEntry> = withContext(Dispatchers.IO) {
        ensureRuntimeAssetsExtracted(context)
        val existingByPath = WindosPrefs.getCachedRoms()
            .filterNot { isRejectedPath(it.path) }
            .associateBy { it.path }
        val result = mutableListOf<RomEntry>()
        val seen = HashSet<String>()
        val seenDirs = HashSet<String>()

        val autoFolders = discoverAutoPlatformFolders()
        val roots = (
            WindosPrefs.romFoldersState.value +
                autoFolders +
                getDefaultRomsDir(context).absolutePath +
                getGuaranteedWritableRomsDir(context).absolutePath
            ).distinct()
        for (folder in roots) {
            if (folder.startsWith("content://")) {
                val treeUri = runCatching { Uri.parse(folder) }.getOrNull() ?: continue
                val realDir = resolveSafTreeToFilePath(treeUri)?.let(::File)
                if (realDir != null && realDir.isDirectory && realDir.canRead() &&
                    runCatching { realDir.listFiles() != null }.getOrDefault(false)
                ) {
                    val canon = runCatching { realDir.canonicalPath }.getOrDefault(realDir.absolutePath)
                    if (seenDirs.add(canon)) {
                        scanDir(context, realDir, existingByPath, seen, result, 0, forceRescan)
                    }
                    continue
                }
                val docRoot = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull()
                if (docRoot != null && docRoot.isDirectory) {
                    val decodedLabel = resolveSafTreeLabel(treeUri, folder)
                    scanSafDir(context, docRoot, decodedLabel, existingByPath, seen, result, 0, forceRescan)
                }
            } else {
                val dir = File(folder)
                if (dir.isDirectory) {
                    val canon = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
                    if (seenDirs.add(canon)) {
                        scanDir(context, dir, existingByPath, seen, result, 0, forceRescan)
                    }
                }
            }
        }
        val sorted = result.sortedBy { it.title.lowercase(Locale.ROOT) }
        WindosPrefs.saveCachedRoms(sorted)
        sorted
    }

    private fun scanDir(
        context: Context,
        dir: File,
        existing: Map<String, RomEntry>,
        seen: MutableSet<String>,
        out: MutableList<RomEntry>,
        depth: Int,
        forceRescan: Boolean,
    ) {
        if (depth > 6) return
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isDirectory) {
                if (!f.name.startsWith(".")) {
                    scanDir(context, f, existing, seen, out, depth + 1, forceRescan)
                }
                continue
            }
            if (!isSupportedFilename(f.name)) continue
            val abs = f.absolutePath
            if (isRejectedPath(abs)) continue
            if (!seen.add(abs)) continue

            val exo = isExoCollectionPath(abs)
            val prev = existing[abs]
            val sz = f.length()
            if (!forceRescan && prev != null && prev.fileSizeBytes == sz && prev.isExoCollection == exo) {
                out.add(prev)
                continue
            }

            val detected = NativeCore.nativeDetectPlatform(abs)
            if (detected == NativeCore.PLATFORM_NONE) continue
            val sys = ConsoleSystem.fromPlatform(detected)
            val modTag = RomModTagExtractor.extract(f.name, f.nameWithoutExtension)
            val saveFile = getStateFile(context, abs, 0)

            out.add(
                RomEntry(
                    id = sha1Hex(abs),
                    title = cleanTitle(f.nameWithoutExtension),
                    fileName = f.name,
                    path = abs,
                    system = sys,
                    fileSizeBytes = sz,
                    modTag = modTag,
                    isFavorite = prev?.isFavorite ?: false,
                    lastPlayedMs = prev?.lastPlayedMs ?: 0L,
                    playTimeSeconds = prev?.playTimeSeconds ?: 0L,
                    hasSaveState = saveFile.exists(),
                    coverPath = prev?.coverPath,
                    isExoCollection = exo,
                )
            )
        }
    }

    private fun scanSafDir(
        context: Context,
        dir: DocumentFile,
        relLabel: String,
        existing: Map<String, RomEntry>,
        seen: MutableSet<String>,
        out: MutableList<RomEntry>,
        depth: Int,
        forceRescan: Boolean,
    ) {
        if (depth > 6) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            val childName = child.name ?: continue
            val decodedChildLabel = Uri.decode("$relLabel/$childName")
            if (child.isDirectory) {
                if (!childName.startsWith(".")) {
                    scanSafDir(context, child, decodedChildLabel, existing, seen, out, depth + 1, forceRescan)
                }
                continue
            }
            if (!isSupportedFilename(childName)) continue
            val uriStr = child.uri.toString()
            val resolvedFilePath = resolveSafDocToFilePath(child.uri)
                ?: decodedChildLabel.takeIf { it.startsWith("/") }
            if (isRejectedPath(childName) || isRejectedPath(decodedChildLabel)) continue
            if (resolvedFilePath != null && resolvedFilePath in seen) continue
            if (!seen.add(uriStr)) continue
            if (resolvedFilePath != null) seen.add(resolvedFilePath)

            val exo = isExoCollectionPath(childName) || isExoCollectionPath(decodedChildLabel)
            val prev = existing[uriStr]
            val sz = child.length().coerceAtLeast(0L)
            if (!forceRescan && prev != null && prev.fileSizeBytes == sz && prev.isExoCollection == exo) {
                out.add(prev)
                continue
            }

            val detectInput = resolvedFilePath?.takeIf { runCatching { File(it).isFile }.getOrDefault(false) }
                ?: decodedChildLabel
            val detected = NativeCore.nativeDetectPlatform(detectInput)
            if (detected == NativeCore.PLATFORM_NONE) continue
            val sys = ConsoleSystem.fromPlatform(detected)
            val baseName = childName.substringBeforeLast('.')
            val modTag = RomModTagExtractor.extract(childName, baseName)
            val saveFile = getStateFile(context, uriStr, 0)

            out.add(
                RomEntry(
                    id = sha1Hex(uriStr),
                    title = cleanTitle(baseName),
                    fileName = childName,
                    path = uriStr,
                    system = sys,
                    fileSizeBytes = sz,
                    modTag = modTag,
                    isFavorite = prev?.isFavorite ?: false,
                    lastPlayedMs = prev?.lastPlayedMs ?: 0L,
                    playTimeSeconds = prev?.playTimeSeconds ?: 0L,
                    hasSaveState = saveFile.exists(),
                    coverPath = prev?.coverPath,
                    isExoCollection = exo,
                )
            )
        }
    }

    fun getStateFile(context: Context, romPath: String, slot: Int): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "states").apply { mkdirs() }
        return File(dir, "${sha1Hex(romPath)}.st$slot")
    }

    fun getSaveDir(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, "saves").apply { mkdirs() }

    private fun cleanTitle(raw: String): String {
        val stripped = raw.replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
            .replace('_', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
        return stripped.ifBlank { raw.replace('_', ' ').trim() }
    }

    private fun sha1Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
