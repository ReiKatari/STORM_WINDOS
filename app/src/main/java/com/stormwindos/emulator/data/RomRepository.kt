package com.stormwindos.emulator.data

import android.content.Context
import android.net.Uri
import android.os.Environment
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

    suspend fun scanFolders(context: Context): List<RomEntry> = withContext(Dispatchers.IO) {
        ensureRuntimeAssetsExtracted(context)
        val existingByPath = WindosPrefs.getCachedRoms()
            .filterNot { isRejectedPath(it.path) }
            .associateBy { it.path }
        val result = mutableListOf<RomEntry>()
        val seen = HashSet<String>()

        val roots = (
            WindosPrefs.romFoldersState.value +
                getDefaultRomsDir(context).absolutePath +
                getGuaranteedWritableRomsDir(context).absolutePath
            ).distinct()
        for (folder in roots) {
            if (folder.startsWith("content://")) {
                val treeUri = runCatching { Uri.parse(folder) }.getOrNull() ?: continue
                val docRoot = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull()
                if (docRoot != null && docRoot.isDirectory) {
                    scanSafDir(context, docRoot, folder, existingByPath, seen, result, 0)
                }
            } else {
                val dir = File(folder)
                if (dir.isDirectory) {
                    scanDir(context, dir, existingByPath, seen, result, 0)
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
    ) {
        if (depth > 6) return
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isDirectory) {
                if (!f.name.startsWith(".")) {
                    scanDir(context, f, existing, seen, out, depth + 1)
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
            if (prev != null && prev.fileSizeBytes == sz && prev.isExoCollection == exo) {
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
    ) {
        if (depth > 6) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (child in children) {
            val childName = child.name ?: continue
            if (child.isDirectory) {
                if (!childName.startsWith(".")) {
                    scanSafDir(context, child, "$relLabel/$childName", existing, seen, out, depth + 1)
                }
                continue
            }
            if (!isSupportedFilename(childName)) continue
            val uriStr = child.uri.toString()
            if (isRejectedPath(childName) || isRejectedPath(relLabel)) continue
            if (!seen.add(uriStr)) continue

            val exo = isExoCollectionPath(childName) || isExoCollectionPath(relLabel)
            val prev = existing[uriStr]
            val sz = child.length().coerceAtLeast(0L)
            if (prev != null && prev.fileSizeBytes == sz && prev.isExoCollection == exo) {
                out.add(prev)
                continue
            }

            val detected = NativeCore.nativeDetectPlatform("$relLabel/$childName")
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
