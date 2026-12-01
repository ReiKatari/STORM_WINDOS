package com.stormwindos.emulator.data

import android.content.Context
import android.os.Environment
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModTagExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.io.File
import java.security.MessageDigest

object RomRepository {
    val SUPPORTED_EXTENSIONS = setOf(
        "zip", "dosz", "exe", "com", "bat", "img", "vhd", "iso", "cue", "chd",
        "rom", "mx1", "mx2", "dsk", "cas", "m3u"
    )

    fun getDefaultRomsDir(context: Context): File {
        val ext = File(Environment.getExternalStorageDirectory(), "STORM WINDOS/roms")
        if (runCatching { ext.mkdirs(); ext.canWrite() }.getOrDefault(false)) {
            return ext
        }
        return File(context.getExternalFilesDir(null) ?: context.filesDir, "roms").apply { mkdirs() }
    }

    suspend fun scanFolders(context: Context): List<RomEntry> = withContext(Dispatchers.IO) {
        val existingByPath = WindosPrefs.getCachedRoms().associateBy { it.path }
        val result = mutableListOf<RomEntry>()
        val seen = HashSet<String>()

        val roots = (WindosPrefs.romFoldersState.value + getDefaultRomsDir(context).absolutePath).distinct()
        for (folder in roots) {
            val dir = File(folder)
            if (dir.isDirectory) {
                scanDir(context, dir, existingByPath, seen, result, 0)
            }
        }
        val sorted = result.sortedBy { it.title.lowercase() }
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
            val ext = f.extension.lowercase()
            if (ext !in SUPPORTED_EXTENSIONS) continue
            val abs = f.absolutePath
            if (!seen.add(abs)) continue

            val prev = existing[abs]
            val sz = f.length()
            if (prev != null && prev.fileSizeBytes == sz) {
                out.add(prev)
                continue
            }

            val detected = NativeCore.nativeDetectPlatform(abs)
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
        return raw.replace(Regex("""\s*[\(\[].*?[\)\]]"""), "").trim().ifBlank { raw }
    }

    private fun sha1Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
