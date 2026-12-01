package com.stormwindos.emulator.sgw

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication
import com.stormwindos.emulator.data.BoxArtRepository
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.RomSaveFileManager
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModTagExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import ru.stormgames.windos.NativeCore
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipInputStream

object RomFileReplacementManager {
    private const val TAG = "RomFileReplacement"
    private const val MIN_VALID_ROM_BYTES = 512L
    private val msxExtensions = setOf("rom", "mx1", "mx2", "dsk", "cas", "m3u")
    private val dosArchiveExtensions = setOf("zip", "dosz")
    private val dosPayloadExtensions = setOf("zip", "dosz", "exe", "com", "bat", "img", "vhd", "iso", "cue", "chd")

    private fun keepsArchiveIntact(platform: SgwPlatform): Boolean =
        !platform.toConsoleSystem().isMsx

    suspend fun downloadNewRom(
        context: Context,
        entry: SgwGameEntry,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean,
    ): SgwReplaceResult = withContext(Dispatchers.IO) {
        val targetDirDoc = resolveInstallDirectoryDoc(context)
            ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormWindosApplication.appString(R.string.err_no_writable_rom_dir),
            )

        val workDir = File(context.cacheDir, "sgw_stage").apply { mkdirs() }
        val partFile = File(workDir, "entry_${entry.id}_${entry.translationReleaseId ?: 0}.part")
        var extractedTempFile: File? = null

        try {
            val outcome = SgwApiClient.downloadWithResume(entry, partFile, onProgress, isCancelled)
            if (!outcome.success) {
                return@withContext SgwReplaceResult(
                    success = false,
                    httpStatusCode = outcome.httpStatusCode,
                    errorMessage = if (outcome.httpStatusCode == 404) {
                        StormWindosApplication.appString(R.string.sgw_err_file_missing_on_server)
                    } else {
                        outcome.errorMessage ?: StormWindosApplication.appString(R.string.err_download_failed)
                    },
                )
            }

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_cancelled),
                )
            }

            val (romPayload, cleanTargetName) = prepareRomPayload(partFile, outcome.suggestedFileName, entry)
            extractedTempFile = if (romPayload.absolutePath != partFile.absolutePath) romPayload else null
            verifyRomPayload(romPayload, entry.platform)

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_cancelled),
                )
            }

            deleteMatchingFilesIgnoreCase(context, targetDirDoc, cleanTargetName)

            val writtenDoc = writeVerifiedFileDirectly(context, targetDirDoc, romPayload, cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_write_rom_failed),
                )

            val resolvedName = writtenDoc.name ?: cleanTargetName
            val resolvedPath = resolveOutputPath(writtenDoc, targetDirDoc, resolvedName)
            val newRom = buildRomEntry(resolvedPath, resolvedName, writtenDoc.length().coerceAtLeast(romPayload.length()), entry)

            val updatedCached = WindosPrefs.getCachedRoms().toMutableList()
            val existingIdx = updatedCached.indexOfFirst { it.path == newRom.path }
            if (existingIdx >= 0) updatedCached[existingIdx] = newRom else updatedCached.add(newRom)
            WindosPrefs.saveCachedRoms(updatedCached.distinctBy { it.path })

            saveInstalledMetaForEntry(newRom, entry)

            partFile.delete()
            extractedTempFile?.delete()
            RomRepository.scanFolders(context)

            SgwReplaceResult(
                success = true,
                newRomPath = resolvedPath,
                newFileName = resolvedName,
            )
        } catch (t: Throwable) {
            SgwReplaceResult(success = false, errorMessage = t.message ?: t::class.java.simpleName)
        } finally {
            extractedTempFile?.takeIf { it.exists() }?.delete()
        }
    }

    suspend fun downloadAndReplaceRom(
        context: Context,
        oldRom: RomEntry,
        entry: SgwGameEntry,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean,
    ): SgwReplaceResult = withContext(Dispatchers.IO) {
        val parentDirDoc = resolveParentDirectoryForRom(context, oldRom.path)
            ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormWindosApplication.appString(R.string.err_rom_dir_readonly),
            )

        val workDir = File(context.cacheDir, "sgw_stage").apply { mkdirs() }
        val partFile = File(workDir, "replace_${entry.id}_${entry.translationReleaseId ?: 0}.part")
        var extractedTempFile: File? = null

        try {
            val outcome = SgwApiClient.downloadWithResume(entry, partFile, onProgress, isCancelled)
            if (!outcome.success) {
                return@withContext SgwReplaceResult(
                    success = false,
                    httpStatusCode = outcome.httpStatusCode,
                    errorMessage = if (outcome.httpStatusCode == 404) {
                        StormWindosApplication.appString(R.string.sgw_err_file_missing_on_server)
                    } else {
                        outcome.errorMessage ?: StormWindosApplication.appString(R.string.err_download_failed)
                    },
                )
            }

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_cancelled),
                )
            }

            val (romPayload, cleanTargetName) = prepareRomPayload(partFile, outcome.suggestedFileName, entry)
            extractedTempFile = if (romPayload.absolutePath != partFile.absolutePath) romPayload else null
            verifyRomPayload(romPayload, entry.platform)

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_cancelled),
                )
            }

            val predictedPath = resolveOutputPath(null, parentDirDoc, cleanTargetName)
            val stagedRom = buildRomEntry(predictedPath, cleanTargetName, romPayload.length(), entry).copy(
                isFavorite = oldRom.isFavorite,
                lastPlayedMs = oldRom.lastPlayedMs,
                playTimeSeconds = oldRom.playTimeSeconds,
                hasSaveState = oldRom.hasSaveState,
                coverPath = oldRom.coverPath,
            )
            migrateRomData(context, oldRom, stagedRom)

            deleteOldRomFile(context, oldRom.path, oldRom.fileName, parentDirDoc, cleanTargetName)
            deleteMatchingFilesIgnoreCase(context, parentDirDoc, cleanTargetName)

            val finalDoc = writeVerifiedFileDirectly(context, parentDirDoc, romPayload, cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_write_replacement_failed),
                )

            val resolvedNewName = finalDoc.name ?: cleanTargetName
            val finalPath = resolveOutputPath(finalDoc, parentDirDoc, resolvedNewName)
            val finalRom = buildRomEntry(finalPath, resolvedNewName, finalDoc.length().coerceAtLeast(romPayload.length()), entry).copy(
                isFavorite = oldRom.isFavorite,
                lastPlayedMs = oldRom.lastPlayedMs,
                playTimeSeconds = oldRom.playTimeSeconds,
                hasSaveState = oldRom.hasSaveState,
                coverPath = oldRom.coverPath,
            )
            if (finalRom.path != stagedRom.path) {
                migrateRomData(context, stagedRom, finalRom)
            }

            val existingCached = WindosPrefs.getCachedRoms().toMutableList()
            existingCached.removeAll { it.path == oldRom.path }
            val existingNewIdx = existingCached.indexOfFirst { it.path == finalRom.path }
            if (existingNewIdx >= 0) {
                existingCached[existingNewIdx] = finalRom
            } else {
                existingCached.add(finalRom)
            }
            WindosPrefs.saveCachedRoms(existingCached.distinctBy { it.path })

            val metaMap = WindosPrefs.getSgwInstalledMeta().toMutableMap()
            metaMap.remove(oldRom.path)
            WindosPrefs.saveSgwInstalledMeta(metaMap)
            saveInstalledMetaForEntry(finalRom, entry)

            partFile.delete()
            extractedTempFile?.delete()
            RomRepository.scanFolders(context)

            SgwReplaceResult(
                success = true,
                newRomPath = finalPath,
                newFileName = resolvedNewName,
            )
        } catch (t: Throwable) {
            SgwReplaceResult(success = false, errorMessage = t.message ?: t::class.java.simpleName)
        } finally {
            extractedTempFile?.takeIf { it.exists() }?.delete()
        }
    }

    private fun buildRomEntry(
        path: String,
        fileName: String,
        sizeBytes: Long,
        entry: SgwGameEntry,
    ): RomEntry {
        val detected = NativeCore.nativeDetectPlatform(path)
        val system = if (detected != NativeCore.PLATFORM_NONE) {
            com.stormwindos.emulator.model.ConsoleSystem.fromPlatform(detected)
        } else {
            entry.platform.toConsoleSystem()
        }
        val cleanTitle = fileName.substringBeforeLast('.')
            .replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
            .trim()
            .ifBlank { entry.title }
        return RomEntry(
            id = sha1Hex(path),
            title = cleanTitle,
            fileName = fileName,
            path = path,
            system = system,
            fileSizeBytes = sizeBytes,
            modTag = RomModTagExtractor.extract(fileName, fileName.substringBeforeLast('.')),
        )
    }

    private fun saveInstalledMetaForEntry(rom: RomEntry, entry: SgwGameEntry) {
        val version = SgwVersionMatcher.stripVersionPrefix(
            if (entry.hasTranslation) entry.translationVersion ?: entry.version else entry.version,
        )
        val metaMap = WindosPrefs.getSgwInstalledMeta().toMutableMap()
        metaMap[rom.path] = SgwInstalledMeta(
            gameId = entry.id,
            platformId = entry.platform.defaultPlatformId,
            version = version,
            isStormTeam = entry.isStormTeam,
            translatorTeam = entry.translatorTeam?.takeIf { it.isNotBlank() },
            translationReleaseId = entry.translationReleaseId,
            sourceKind = entry.sourceKind.name,
            title = entry.title,
            normalizedTitle = entry.normalizedTitle,
            installedAtEpochMs = System.currentTimeMillis(),
            fileSizeBytes = rom.fileSizeBytes,
        )
        WindosPrefs.saveSgwInstalledMeta(metaMap)
    }

    private fun prepareRomPayload(partFile: File, suggestedName: String?, entry: SgwGameEntry): Pair<File, String> {
        val keepArchive = keepsArchiveIntact(entry.platform)
        val isZip = isZipFile(partFile) || (suggestedName?.endsWith(".zip", ignoreCase = true) == true) ||
            (suggestedName?.endsWith(".dosz", ignoreCase = true) == true)

        if (isZip && keepArchive) {
            val rawCandidate = suggestedName?.trim()?.takeIf { it.isNotBlank() }
                ?: entry.fileName?.trim()?.takeIf { it.isNotBlank() }
                ?: "${entry.title}.zip"
            val ext = rawCandidate.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val finalExt = if (ext in dosArchiveExtensions) ext else "zip"
            val cleanName = normalizeRomFilename(rawCandidate, finalExt, dosPayloadExtensions)
            return partFile to cleanName
        }

        if (isZip) {
            ZipInputStream(FileInputStream(partFile).buffered()).use { zis ->
                var zipEntry = zis.nextEntry
                while (zipEntry != null) {
                    if (!zipEntry.isDirectory) {
                        val cleanName = sanitizeArchiveEntryName(zipEntry.name.orEmpty(), msxExtensions)
                        if (cleanName != null) {
                            val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                            val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                            FileOutputStream(outTemp, false).use { out ->
                                zis.copyTo(out)
                                out.flush()
                            }
                            if (outTemp.length() > 0L) {
                                return outTemp to cleanName
                            }
                        }
                    }
                    zipEntry = zis.nextEntry
                }
            }
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_zip_no_rom))
        }

        val allowedInCompressed = if (keepArchive) dosPayloadExtensions else msxExtensions
        val is7z = isSevenZFile(partFile) || (suggestedName?.endsWith(".7z", ignoreCase = true) == true)
        if (is7z) {
            SevenZFile.builder().setFile(partFile).get().use { sevenZ ->
                var sevenZEntry = sevenZ.nextEntry
                while (sevenZEntry != null) {
                    if (!sevenZEntry.isDirectory) {
                        val cleanName = sanitizeArchiveEntryName(sevenZEntry.name.orEmpty(), allowedInCompressed)
                        if (cleanName != null) {
                            val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                            val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                            sevenZ.getInputStream(sevenZEntry).use { input ->
                                FileOutputStream(outTemp, false).use { out ->
                                    input.copyTo(out)
                                    out.flush()
                                }
                            }
                            if (outTemp.length() > 0L) {
                                return outTemp to cleanName
                            }
                        }
                    }
                    sevenZEntry = sevenZ.nextEntry
                }
            }
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_7z_no_rom))
        }

        val isRar = isRarFile(partFile) || (suggestedName?.endsWith(".rar", ignoreCase = true) == true)
        if (isRar) {
            extractRarPayloadIfSupported(partFile, entry, allowedInCompressed)?.let { return it }
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_rar_unsupported))
        }

        val defaultExt = defaultExtFor(entry.platform)
        val allowed = if (keepArchive) dosPayloadExtensions else msxExtensions
        val rawCandidate = suggestedName?.trim()?.takeIf { it.isNotBlank() }
            ?: entry.fileName?.trim()?.takeIf { it.isNotBlank() }
            ?: "${entry.title}.$defaultExt"
        val cleanTargetName = normalizeRomFilename(rawCandidate, defaultExt, allowed)
        return partFile to cleanTargetName
    }

    private fun extractRarPayloadIfSupported(
        partFile: File,
        entry: SgwGameEntry,
        allowedExtensions: Set<String>,
    ): Pair<File, String>? {
        return runCatching {
            val archiveClass = Class.forName("com.github.junrar.Archive")
            val archive = archiveClass.getConstructor(File::class.java).newInstance(partFile)
            try {
                val nextMethod = archiveClass.getMethod("nextFileHeader")
                val extractMethod = archiveClass.getMethod(
                    "extractFile",
                    Class.forName("com.github.junrar.rarfile.FileHeader"),
                    java.io.OutputStream::class.java,
                )
                while (true) {
                    val header = nextMethod.invoke(archive) ?: break
                    val isDir = header.javaClass.getMethod("isDirectory").invoke(header) as? Boolean ?: false
                    if (isDir) continue
                    val rawName = (header.javaClass.getMethod("getFileName").invoke(header) as? String).orEmpty()
                    val cleanName = sanitizeArchiveEntryName(rawName, allowedExtensions) ?: continue
                    val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                    val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                    FileOutputStream(outTemp, false).use { out ->
                        extractMethod.invoke(archive, header, out)
                        out.flush()
                    }
                    if (outTemp.length() > 0L) {
                        return@runCatching outTemp to cleanName
                    }
                }
                null
            } finally {
                runCatching { archiveClass.getMethod("close").invoke(archive) }
            }
        }.getOrNull()
    }

    private fun defaultExtFor(platform: SgwPlatform): String = when (platform) {
        SgwPlatform.MS_DOS,
        SgwPlatform.IBM_PC,
        SgwPlatform.IBM_PCJR,
        SgwPlatform.TANDY_VIS,
        SgwPlatform.FORTE_VFX1,
        SgwPlatform.ISKRA_1030,
        SgwPlatform.POISK,
        SgwPlatform.ELEKTRONIKA_MS1502,
        SgwPlatform.WINDOWS_3X,
        SgwPlatform.WINDOWS_9X,
        SgwPlatform.WINDOWS_NT,
        SgwPlatform.WINDOWS_2000,
        SgwPlatform.WINDOWS_XP,
        SgwPlatform.IBM_OS2,
        -> "zip"
        SgwPlatform.MSX,
        SgwPlatform.DAEWOO_ZEMMIX,
        SgwPlatform.SPECTRAVIDEO_SV318,
        SgwPlatform.SPECTRAVIDEO_SV328,
        -> "rom"
        SgwPlatform.MSX2,
        SgwPlatform.MSX2_PLUS,
        SgwPlatform.MSX_TURBO_R,
        -> "mx2"
    }

    private fun sanitizeArchiveEntryName(rawEntryName: String, allowedExtensions: Set<String>): String? {
        val normalized = rawEntryName.replace('\\', '/')
        val segments = normalized.split('/').filter { it.isNotBlank() }
        if (segments.isEmpty() || segments.any { it == ".." || it == "." }) {
            return null
        }
        val base = segments.last().replace(Regex("""[\\/:*?"<>|]"""), "_").trim()
        if (base.isBlank()) return null
        val ext = base.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return if (ext in allowedExtensions) base else null
    }

    private fun verifyRomPayload(payload: File, platform: SgwPlatform) {
        if (!payload.isFile || payload.length() < MIN_VALID_ROM_BYTES) {
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_rom_too_small_fmt, MIN_VALID_ROM_BYTES))
        }
        val allowZipArchive = keepsArchiveIntact(platform)
        if ((!allowZipArchive && isZipFile(payload)) || isSevenZFile(payload) || isRarFile(payload)) {
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_rom_still_archive))
        }
        val head = ByteArray(128)
        val read = FileInputStream(payload).use { it.read(head) }
        if (read > 0) {
            val headText = String(head, 0, read, Charsets.UTF_8).trimStart().lowercase(Locale.ROOT)
            if (
                headText.startsWith("<html") ||
                headText.startsWith("<!doc") ||
                headText.startsWith("<?xml") ||
                headText.startsWith("<head") ||
                headText.startsWith("<body") ||
                headText.startsWith("<script") ||
                headText.startsWith("{\"") ||
                headText.startsWith("[{")
            ) {
                throw IllegalStateException(StormWindosApplication.appString(R.string.err_html_instead_of_rom))
            }
        }
    }

    private fun isZipFile(file: File): Boolean {
        if (!file.isFile || file.length() < 4L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val sig = ByteArray(4)
                fis.read(sig) == 4 && sig[0] == 0x50.toByte() && sig[1] == 0x4B.toByte()
            }
        }.getOrDefault(false)
    }

    private fun isSevenZFile(file: File): Boolean {
        if (!file.isFile || file.length() < 6L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val sig = ByteArray(6)
                fis.read(sig) == 6 &&
                    sig[0] == 0x37.toByte() &&
                    sig[1] == 0x7A.toByte() &&
                    sig[2] == 0xBC.toByte() &&
                    sig[3] == 0xAF.toByte() &&
                    sig[4] == 0x27.toByte() &&
                    sig[5] == 0x1C.toByte()
            }
        }.getOrDefault(false)
    }

    private fun isRarFile(file: File): Boolean {
        if (!file.isFile || file.length() < 6L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val sig = ByteArray(6)
                fis.read(sig) == 6 &&
                    sig[0] == 0x52.toByte() &&
                    sig[1] == 0x61.toByte() &&
                    sig[2] == 0x72.toByte() &&
                    sig[3] == 0x21.toByte() &&
                    sig[4] == 0x1A.toByte() &&
                    sig[5] == 0x07.toByte()
            }
        }.getOrDefault(false)
    }

    private fun normalizeRomFilename(
        rawName: String,
        fallbackExt: String,
        allowedExtensions: Set<String>,
    ): String {
        val clean = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "_")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .trim()
        val ext = clean.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val base = clean.substringBeforeLast('.').trim()
        return if (ext in allowedExtensions && base.isNotBlank()) clean else "${base.ifBlank { "game" }}.$fallbackExt"
    }

    private fun resolveOutputPath(writtenDoc: DocumentFile?, dirDoc: DocumentFile, fileName: String): String {
        val docUri = writtenDoc?.uri
        if (docUri != null && docUri.scheme == "file" && !docUri.path.isNullOrBlank()) {
            return docUri.path!!
        }
        if (dirDoc.uri.scheme == "file" && !dirDoc.uri.path.isNullOrBlank()) {
            return File(dirDoc.uri.path!!, fileName).absolutePath
        }
        return docUri?.toString() ?: fileName
    }

    private fun deleteOldRomFile(
        context: Context,
        oldPath: String,
        oldFileName: String,
        parentDirDoc: DocumentFile,
        cleanTargetName: String,
    ) {
        if (oldPath.startsWith("content://")) {
            val oldUri = runCatching { Uri.parse(oldPath) }.getOrNull()
            if (oldUri != null && !deleteDocumentSafely(context, oldUri) && oldFileName.equals(cleanTargetName, ignoreCase = true)) {
                deleteMatchingFilesIgnoreCase(context, parentDirDoc, cleanTargetName)
            }
        } else {
            val f = File(oldPath)
            if (f.exists() && !f.delete()) {
                Log.w(TAG, "Failed to delete old ROM before replacement: $oldPath")
            }
        }
    }

    private fun deleteMatchingFilesIgnoreCase(context: Context, dirDoc: DocumentFile, fileName: String) {
        if (dirDoc.uri.scheme == "file" && !dirDoc.uri.path.isNullOrBlank()) {
            val dir = File(dirDoc.uri.path!!)
            dir.listFiles()
                ?.filter { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
                ?.forEach { file ->
                    if (!file.delete()) {
                        Log.w(TAG, "Failed to delete pre-existing local file: ${file.absolutePath}")
                    }
                }
            return
        }
        runCatching {
            dirDoc.listFiles()
                .filter { !it.isDirectory && it.name?.equals(fileName, ignoreCase = true) == true }
                .forEach { existing ->
                    if (!existing.delete()) {
                        deleteDocumentSafely(context, existing.uri)
                    }
                }
        }
    }

    private fun writeVerifiedFileDirectly(
        context: Context,
        dirDoc: DocumentFile,
        source: File,
        fileName: String,
    ): DocumentFile? {
        val expectedLength = source.length()
        if (expectedLength < MIN_VALID_ROM_BYTES) return null

        if (dirDoc.uri.scheme == "file" && !dirDoc.uri.path.isNullOrBlank()) {
            val dest = File(dirDoc.uri.path!!, fileName)
            source.inputStream().use { input ->
                FileOutputStream(dest, false).use { output ->
                    val copied = input.copyTo(output)
                    output.flush()
                    if (copied != expectedLength) {
                        runCatching { dest.delete() }
                        return null
                    }
                }
            }
            if (!dest.isFile || dest.length() != expectedLength) {
                runCatching { dest.delete() }
                return null
            }
            return DocumentFile.fromFile(dest)
        }

        val created = dirDoc.createFile("application/octet-stream", fileName) ?: return null
        val outStream = runCatching { context.contentResolver.openOutputStream(created.uri, "wt") }.getOrNull()
            ?: runCatching { context.contentResolver.openOutputStream(created.uri, "w") }.getOrNull()
            ?: runCatching { context.contentResolver.openOutputStream(created.uri, "rwt") }.getOrNull()

        if (outStream == null) {
            runCatching { created.delete() }
            return null
        }

        val writtenBytes = outStream.use { out ->
            source.inputStream().use { input ->
                val copied = input.copyTo(out)
                out.flush()
                copied
            }
        }
        if (writtenBytes != expectedLength) {
            runCatching { created.delete() }
            return null
        }
        return created
    }

    private fun resolveInstallDirectoryDoc(context: Context): DocumentFile? {
        for (folderStr in WindosPrefs.romFoldersState.value) {
            if (folderStr.startsWith("content://")) {
                val dirUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
                val doc = resolveDirectoryDocumentAccurately(context, dirUri)
                if (doc != null && doc.exists() && doc.canWrite()) return doc
            } else {
                val dir = File(folderStr)
                if (dir.isDirectory && dir.canWrite()) return DocumentFile.fromFile(dir)
            }
        }
        val fallbackDir = RomRepository.getDefaultRomsDir(context)
        if (fallbackDir.isDirectory && fallbackDir.canWrite()) {
            return DocumentFile.fromFile(fallbackDir)
        }
        val internalFallback = File(context.filesDir, "roms").apply { mkdirs() }
        return if (internalFallback.isDirectory && internalFallback.canWrite()) {
            DocumentFile.fromFile(internalFallback)
        } else {
            null
        }
    }

    private fun resolveParentDirectoryForRom(context: Context, oldPath: String): DocumentFile? {
        if (oldPath.startsWith("content://")) {
            val oldUri = runCatching { Uri.parse(oldPath) }.getOrNull()
            if (oldUri != null) {
                val safParent = findSafParentDirectory(context, oldUri)
                if (safParent != null && safParent.exists() && safParent.canWrite()) {
                    return safParent
                }
            }
        } else if (oldPath.isNotBlank()) {
            val parent = File(oldPath).parentFile
            if (parent != null && parent.isDirectory && parent.canWrite()) {
                return DocumentFile.fromFile(parent)
            }
        }
        return resolveInstallDirectoryDoc(context)
    }

    private fun resolveDirectoryDocumentAccurately(context: Context, uri: Uri): DocumentFile? {
        if (uri.scheme == "file" || uri.scheme == null) {
            val dir = uri.path?.let(::File)
            return if (dir != null && dir.isDirectory) DocumentFile.fromFile(dir) else null
        }
        val treeRoot = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val docId = if (DocumentsContract.isDocumentUri(context, uri)) {
            runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        } else {
            null
        }
        if (treeRoot != null && treeDocId != null && docId != null && docId != treeDocId && docId.startsWith(treeDocId)) {
            val rel = docId.removePrefix(treeDocId).trimStart('/', ':')
            var current: DocumentFile? = treeRoot
            for (segment in rel.split('/').filter { it.isNotEmpty() }) {
                current = current?.findFile(segment)?.takeIf { it.isDirectory }
                if (current == null) break
            }
            if (current != null && current.exists()) {
                return current
            }
        }
        return treeRoot
    }

    private fun findSafParentDirectory(context: Context, childUri: Uri): DocumentFile? {
        val childId = runCatching { DocumentsContract.getDocumentId(childUri) }.getOrNull()
        for (folderStr in WindosPrefs.romFoldersState.value) {
            if (!folderStr.startsWith("content://")) continue
            val treeUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
            val rootDoc = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: continue
            if (!rootDoc.exists() || !rootDoc.isDirectory) continue
            val found = findParentInTree(rootDoc, childUri, childId, depth = 0)
            if (found != null) return found
        }
        return null
    }

    private fun findParentInTree(
        dir: DocumentFile,
        targetUri: Uri,
        targetDocId: String?,
        depth: Int,
    ): DocumentFile? {
        if (depth > 8) return null
        for (child in dir.listFiles()) {
            if (child.isDirectory) {
                findParentInTree(child, targetUri, targetDocId, depth + 1)?.let { return it }
            } else {
                if (child.uri == targetUri) return dir
                if (targetDocId != null) {
                    val cId = runCatching { DocumentsContract.getDocumentId(child.uri) }.getOrNull()
                    if (cId == targetDocId) return dir
                }
            }
        }
        return null
    }

    private fun migrateRomData(
        context: Context,
        oldRom: RomEntry,
        newRom: RomEntry,
    ) {
        if (oldRom.path == newRom.path) return

        val oldSave = RomSaveFileManager.getSaveFile(context, oldRom)
        if (oldSave.isFile && oldSave.length() > 0L) {
            val newSave = File(RomRepository.getSaveDir(context), "${newRom.id}.${oldSave.extension.ifBlank { "sav" }}")
            if (oldSave.absolutePath != newSave.absolutePath) {
                runCatching { oldSave.copyTo(newSave, overwrite = true) }
            }
        }

        for (slot in 0..10) {
            val oldState = RomRepository.getStateFile(context, oldRom.path, slot)
            val newState = RomRepository.getStateFile(context, newRom.path, slot)
            if (oldState.isFile && oldState.length() > 0L && oldState.absolutePath != newState.absolutePath) {
                runCatching { oldState.copyTo(newState, overwrite = true) }
            }
        }

        val oldCover = BoxArtRepository.getCustomCoverFile(context, oldRom)
        val newCover = BoxArtRepository.getCustomCoverFile(context, newRom)
        if (oldCover.isFile && oldCover.length() > 128L && oldCover.absolutePath != newCover.absolutePath) {
            runCatching { oldCover.copyTo(newCover, overwrite = true) }
        }
    }

    private fun deleteDocumentSafely(context: Context, uri: Uri): Boolean {
        return runCatching {
            if (uri.scheme == "file") {
                val f = uri.path?.let(::File) ?: return false
                return !f.exists() || f.delete()
            }
            val singleDoc = DocumentFile.fromSingleUri(context, uri)
            if (singleDoc?.delete() == true) return true
            if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)) {
                return true
            }
            val parent = findSafParentDirectory(context, uri)
            val targetId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            val matchedChild = parent?.listFiles()?.firstOrNull { c ->
                c.uri == uri || (targetId != null && runCatching { DocumentsContract.getDocumentId(c.uri) }.getOrNull() == targetId)
            }
            if (matchedChild?.delete() == true) return true
            DocumentFile.fromSingleUri(context, uri)?.exists() != true
        }.getOrDefault(false)
    }

    private fun sha1Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
