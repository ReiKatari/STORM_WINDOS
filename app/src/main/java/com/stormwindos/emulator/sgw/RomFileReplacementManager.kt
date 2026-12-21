package com.stormwindos.emulator.sgw

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.system.Os
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication
import com.stormwindos.emulator.data.ArchivePayloadHelper
import com.stormwindos.emulator.data.BoxArtRepository
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.RomSaveFileManager
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomModTagExtractor
import com.stormwindos.emulator.ui.sgw.StormGamesWorldViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import ru.stormgames.windos.NativeCore
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

object RomFileReplacementManager {
    private const val TAG = "RomFileReplacement"
    private const val MIN_VALID_ROM_BYTES = 512L
    private const val IO_BUFFER_BYTES = 64 * 1024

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
            preparePartFileWithReleaseGuard(partFile, entry)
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

            val isMsx = entry.platform.toConsoleSystem().isMsx
            val (romPayload, cleanTargetName) = ArchivePayloadHelper.prepareSgwPayload(
                partFile = partFile,
                suggestedName = outcome.suggestedFileName ?: entry.fileName,
                fallbackTitle = entry.title,
                fallbackExt = defaultExtFor(entry.platform),
                isMsx = isMsx,
                stageKey = "new_${entry.id}_${entry.translationReleaseId ?: 0}",
            )
            extractedTempFile = if (romPayload.absolutePath != partFile.absolutePath) romPayload else null
            verifyRomPayload(romPayload, entry.platform)

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormWindosApplication.appString(R.string.err_cancelled),
                )
            }

            val (activeDirDoc, writtenDoc) = writeVerifiedWithFallback(
                context = context,
                preferredDir = targetDirDoc,
                source = romPayload,
                fileName = cleanTargetName,
                deletePreExisting = true,
            ) ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormWindosApplication.appString(R.string.err_write_rom_failed),
            )

            val resolvedName = writtenDoc.name ?: cleanTargetName
            val resolvedPath = resolveOutputPath(writtenDoc, activeDirDoc, resolvedName)
            val newRom = buildRomEntry(resolvedPath, resolvedName, writtenDoc.length().coerceAtLeast(romPayload.length()), entry)

            val updatedCached = WindosPrefs.getCachedRoms().toMutableList()
            val existingIdx = updatedCached.indexOfFirst { it.path == newRom.path }
            if (existingIdx >= 0) updatedCached[existingIdx] = newRom else updatedCached.add(newRom)
            WindosPrefs.saveCachedRoms(updatedCached.distinctBy { it.path })

            saveInstalledMetaForEntry(newRom, entry)

            partFile.delete()
            extractedTempFile?.delete()
            val rescanned = RomRepository.scanFolders(context, forceRescan = true)
            StormGamesWorldViewModel.recomputeSharedUpdates(rescanned)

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
            preparePartFileWithReleaseGuard(partFile, entry)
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

            val isMsx = entry.platform.toConsoleSystem().isMsx
            val (romPayload, cleanTargetName) = ArchivePayloadHelper.prepareSgwPayload(
                partFile = partFile,
                suggestedName = outcome.suggestedFileName ?: entry.fileName,
                fallbackTitle = entry.title,
                fallbackExt = defaultExtFor(entry.platform),
                isMsx = isMsx,
                stageKey = "rep_${entry.id}_${entry.translationReleaseId ?: 0}",
            )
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

            val (activeDirDoc, finalDoc) = writeVerifiedWithFallback(
                context = context,
                preferredDir = parentDirDoc,
                source = romPayload,
                fileName = cleanTargetName,
                deletePreExisting = true,
            ) ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormWindosApplication.appString(R.string.err_write_replacement_failed),
            )

            val resolvedNewName = finalDoc.name ?: cleanTargetName
            val finalPath = resolveOutputPath(finalDoc, activeDirDoc, resolvedNewName)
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
            var rescanned = RomRepository.scanFolders(context, forceRescan = true)
            if (oldRom.path != finalRom.path && rescanned.any { it.path == oldRom.path }) {
                deleteOldRomFile(context, oldRom.path, oldRom.fileName, parentDirDoc, cleanTargetName)
                rescanned = rescanned.filterNot { it.path == oldRom.path }
                WindosPrefs.saveCachedRoms(rescanned)
            }
            StormGamesWorldViewModel.recomputeSharedUpdates(rescanned)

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

    private fun writeVerifiedWithFallback(
        context: Context,
        preferredDir: DocumentFile,
        source: File,
        fileName: String,
        deletePreExisting: Boolean,
    ): Pair<DocumentFile, DocumentFile>? {
        if (deletePreExisting) {
            deleteMatchingFilesIgnoreCase(context, preferredDir, fileName)
        }
        writeVerifiedFileDirectly(context, preferredDir, source, fileName)?.let {
            return preferredDir to it
        }

        // If preferred POSIX path rejected write with EPERM, try persisted SAF permission covering it
        if (preferredDir.uri.scheme == "file" && !preferredDir.uri.path.isNullOrBlank()) {
            findPersistedSafDirectoryForPath(context, preferredDir.uri.path!!, createMissingSubdirs = true)?.let { safDoc ->
                if (deletePreExisting) deleteMatchingFilesIgnoreCase(context, safDoc, fileName)
                writeVerifiedFileDirectly(context, safDoc, source, fileName)?.let {
                    return safDoc to it
                }
            }
        }

        // Ultimate guaranteed writable fallback (app external files/roms or internal files/roms) - never hits EPERM
        val guaranteedDir = RomRepository.getGuaranteedWritableRomsDir(context)
        val guaranteedDoc = DocumentFile.fromFile(guaranteedDir)
        if (deletePreExisting) {
            deleteMatchingFilesIgnoreCase(context, guaranteedDoc, fileName)
        }
        val written = writeVerifiedFileDirectly(context, guaranteedDoc, source, fileName) ?: return null
        return guaranteedDoc to written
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
        val isTranslated = SgwVersionMatcher.isTranslatedCatalogEntry(entry)
        val version = SgwVersionMatcher.effectiveVersion(entry)
            .ifBlank { SgwVersionMatcher.stripVersionPrefix(entry.version) }
        val metaMap = WindosPrefs.getSgwInstalledMeta().toMutableMap()
        metaMap[rom.path] = SgwInstalledMeta(
            gameId = entry.id,
            platformId = entry.platform.defaultPlatformId,
            version = version,
            isStormTeam = entry.isStormTeam,
            translatorTeam = entry.translatorTeam?.takeIf { it.isNotBlank() },
            translationReleaseId = entry.translationReleaseId,
            sourceKind = if (isTranslated) SgwSourceKind.TRANSLATION.name else entry.sourceKind.name,
            title = entry.title,
            normalizedTitle = entry.normalizedTitle,
            installedAtEpochMs = System.currentTimeMillis(),
            fileSizeBytes = rom.fileSizeBytes,
            fileName = rom.fileName,
            translationVersion = if (isTranslated) {
                SgwVersionMatcher.stripVersionPrefix(entry.translationVersion).ifBlank { version }
            } else {
                null
            },
            regions = entry.regions,
        )
        WindosPrefs.saveSgwInstalledMeta(metaMap)
    }

    private fun preparePartFileWithReleaseGuard(partFile: File, entry: SgwGameEntry) {
        val metaFile = File(partFile.parentFile, "${partFile.name}.meta")
        val fingerprint = "${entry.id}|${entry.translationReleaseId ?: 0}|${entry.translationVersion.orEmpty()}|${entry.fileSizeBytes}|${entry.chdSha1.orEmpty()}"
        val prev = runCatching { if (metaFile.isFile) metaFile.readText(Charsets.UTF_8).trim() else null }.getOrNull()
        if (prev != fingerprint) {
            if (partFile.exists()) partFile.delete()
            runCatching {
                partFile.parentFile?.mkdirs()
                metaFile.writeText(fingerprint, Charsets.UTF_8)
            }
        }
    }

    private fun defaultExtFor(platform: SgwPlatform): String = when (platform) {
        SgwPlatform.MS_DOS,
        SgwPlatform.IBM_PCJR,
        SgwPlatform.TANDY_VIS,
        SgwPlatform.WINDOWS_3X,
        SgwPlatform.WINDOWS_9X,
        -> "zip"
        SgwPlatform.MSX,
        SgwPlatform.SPECTRAVIDEO_SV318,
        -> "rom"
        SgwPlatform.MSX2,
        SgwPlatform.MSX2_PLUS,
        SgwPlatform.MSX_TURBO_R,
        -> "mx2"
    }

    private fun verifyRomPayload(payload: File, platform: SgwPlatform) {
        if (!payload.isFile || payload.length() < MIN_VALID_ROM_BYTES) {
            throw IllegalStateException(StormWindosApplication.appString(R.string.err_rom_too_small_fmt, MIN_VALID_ROM_BYTES))
        }
        val allowZipArchive = !platform.toConsoleSystem().isMsx
        if ((!allowZipArchive && ArchivePayloadHelper.isZipFile(payload)) ||
            ArchivePayloadHelper.isSevenZFile(payload) ||
            ArchivePayloadHelper.isRarFile(payload)
        ) {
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

    private fun resolveContentUriToFilePath(uri: Uri): String? {
        if (uri.scheme == "file") return uri.path
        if (uri.authority != "com.android.externalstorage.documents") return null
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            ?: runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
            ?: return null
        val decoded = Uri.decode(docId).trim()
        if (':' !in decoded) return null
        val split = decoded.split(':', limit = 2)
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

    private fun deleteOldRomFile(
        context: Context,
        oldPath: String,
        oldFileName: String,
        parentDirDoc: DocumentFile,
        cleanTargetName: String,
    ): Boolean {
        if (oldPath.startsWith("content://")) {
            val oldUri = runCatching { Uri.parse(oldPath) }.getOrNull() ?: return false
            if (deleteDocumentSafely(context, oldUri)) return true
            val directFile = resolveContentUriToFilePath(oldUri)?.let(::File)
            if (directFile != null && (!directFile.exists() || runCatching { directFile.delete() }.getOrDefault(false))) {
                return true
            }
            deleteMatchingFilesIgnoreCase(context, parentDirDoc, oldFileName)
            if (!oldFileName.equals(cleanTargetName, ignoreCase = true)) {
                deleteMatchingFilesIgnoreCase(context, parentDirDoc, cleanTargetName)
            }
            return DocumentFile.fromSingleUri(context, oldUri)?.exists() != true
        } else {
            val f = File(oldPath)
            if (!f.exists() || runCatching { f.delete() }.getOrDefault(false)) {
                return true
            }
            deleteMatchingFilesIgnoreCase(context, parentDirDoc, oldFileName)
            Log.w(TAG, "Failed to delete old ROM before replacement: $oldPath")
            return !f.exists()
        }
    }

    private fun deleteMatchingFilesIgnoreCase(context: Context, dirDoc: DocumentFile, fileName: String) {
        if (dirDoc.uri.scheme == "file" && !dirDoc.uri.path.isNullOrBlank()) {
            val dir = File(dirDoc.uri.path!!)
            dir.listFiles()
                ?.filter { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
                ?.forEach { file ->
                    runCatching { file.delete() }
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
            return runCatching {
                val dest = File(dirDoc.uri.path!!, fileName)
                val tmp = File(dirDoc.uri.path!!, ".storm_stage_${System.nanoTime()}.tmp")
                BufferedInputStream(source.inputStream(), IO_BUFFER_BYTES).use { input ->
                    BufferedOutputStream(FileOutputStream(tmp, false), IO_BUFFER_BYTES).use { output ->
                        val copied = input.copyTo(output, IO_BUFFER_BYTES)
                        output.flush()
                        if (copied != expectedLength) {
                            runCatching { tmp.delete() }
                            return@runCatching null
                        }
                    }
                }
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    BufferedInputStream(tmp.inputStream(), IO_BUFFER_BYTES).use { input ->
                        BufferedOutputStream(FileOutputStream(dest, false), IO_BUFFER_BYTES).use { output ->
                            input.copyTo(output, IO_BUFFER_BYTES)
                            output.flush()
                        }
                    }
                    tmp.delete()
                }
                if (!dest.isFile || dest.length() != expectedLength) {
                    runCatching { dest.delete() }
                    null
                } else {
                    DocumentFile.fromFile(dest)
                }
            }.getOrElse { err ->
                Log.w(TAG, "Direct POSIX write failed for ${dirDoc.uri.path}/$fileName: ${err.message}")
                null
            }
        }

        val created = runCatching { dirDoc.createFile("application/octet-stream", fileName) }.getOrNull() ?: return null
        val outStream = runCatching { context.contentResolver.openOutputStream(created.uri, "wt") }.getOrNull()
            ?: runCatching { context.contentResolver.openOutputStream(created.uri, "w") }.getOrNull()
            ?: runCatching { context.contentResolver.openOutputStream(created.uri, "rwt") }.getOrNull()
            ?: runCatching {
                val pfd = context.contentResolver.openFileDescriptor(created.uri, "rw") ?: return@runCatching null
                try {
                    Os.ftruncate(pfd.fileDescriptor, 0L)
                    ParcelFileDescriptor.AutoCloseOutputStream(pfd)
                } catch (t: Throwable) {
                    runCatching { pfd.close() }
                    throw t
                }
            }.getOrNull()

        if (outStream == null) {
            runCatching { created.delete() }
            return null
        }

        val writtenBytes = runCatching {
            BufferedOutputStream(outStream, IO_BUFFER_BYTES).use { out ->
                BufferedInputStream(source.inputStream(), IO_BUFFER_BYTES).use { input ->
                    val copied = input.copyTo(out, IO_BUFFER_BYTES)
                    out.flush()
                    copied
                }
            }
        }.getOrDefault(-1L)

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
                if (RomRepository.isDirectoryActuallyWritable(dir)) {
                    return DocumentFile.fromFile(dir)
                }
                findPersistedSafDirectoryForPath(context, folderStr, createMissingSubdirs = true)?.let {
                    return it
                }
            }
        }
        val fallbackDir = RomRepository.getDefaultRomsDir(context)
        if (RomRepository.isDirectoryActuallyWritable(fallbackDir)) {
            return DocumentFile.fromFile(fallbackDir)
        }
        val guaranteed = RomRepository.getGuaranteedWritableRomsDir(context)
        return DocumentFile.fromFile(guaranteed)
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
            if (parent != null) {
                if (RomRepository.isDirectoryActuallyWritable(parent)) {
                    return DocumentFile.fromFile(parent)
                }
                findPersistedSafDirectoryForPath(context, parent.absolutePath, createMissingSubdirs = false)?.let {
                    return it
                }
            }
        }
        return resolveInstallDirectoryDoc(context)
    }

    private fun findPersistedSafDirectoryForPath(
        context: Context,
        rawFilePath: String,
        createMissingSubdirs: Boolean,
    ): DocumentFile? {
        val normTarget = rawFilePath.replace('\\', '/').trimEnd('/')
        if (normTarget.isBlank()) return null
        val primaryRoot = runCatching {
            Environment.getExternalStorageDirectory().absolutePath.replace('\\', '/').trimEnd('/')
        }.getOrNull() ?: "/storage/emulated/0"

        for (perm in context.contentResolver.persistedUriPermissions) {
            if (!perm.isWritePermission) continue
            val uri = perm.uri
            if (uri.authority != "com.android.externalstorage.documents") continue
            val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull() ?: continue
            val split = treeDocId.split(':', limit = 2)
            val volType = split.firstOrNull().orEmpty()
            val volRel = split.getOrNull(1).orEmpty().trim('/')
            val treePosix = if (volType.equals("primary", ignoreCase = true)) {
                if (volRel.isEmpty()) primaryRoot else "$primaryRoot/$volRel"
            } else if (volType.isNotBlank()) {
                if (volRel.isEmpty()) "/storage/$volType" else "/storage/$volType/$volRel"
            } else {
                continue
            }

            val isExact = normTarget.equals(treePosix, ignoreCase = true)
            val isChild = normTarget.startsWith("$treePosix/", ignoreCase = true)
            if (!isExact && !isChild) continue

            var cur: DocumentFile? = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull() ?: continue
            if (isChild) {
                val remainder = normTarget.substring(treePosix.length).trim('/')
                for (seg in remainder.split('/').filter { it.isNotEmpty() }) {
                    val activeCur = cur ?: break
                    val next = activeCur.listFiles().firstOrNull { it.isDirectory && it.name.equals(seg, ignoreCase = true) }
                        ?: if (createMissingSubdirs) activeCur.createDirectory(seg) else null
                    if (next == null) {
                        cur = null
                        break
                    }
                    cur = next
                }
            }
            if (cur != null && cur.exists() && cur.canWrite()) {
                return cur
            }
        }
        return null
    }

    private fun resolveDirectoryDocumentAccurately(context: Context, uri: Uri): DocumentFile? {
        if (uri.scheme == "file" || uri.scheme == null) {
            val dir = uri.path?.let(::File)
            return if (dir != null && RomRepository.isDirectoryActuallyWritable(dir)) DocumentFile.fromFile(dir) else null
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
        val candidates = (
            WindosPrefs.romFoldersState.value.filter { it.startsWith("content://") } +
                context.contentResolver.persistedUriPermissions.filter { it.isWritePermission }.map { it.uri.toString() }
            ).distinct()
        for (folderStr in candidates) {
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
            val directFile = resolveContentUriToFilePath(uri)?.let(::File)
            if (directFile != null && directFile.exists() && runCatching { directFile.delete() }.getOrDefault(false)) {
                return true
            }
            DocumentFile.fromSingleUri(context, uri)?.exists() != true
        }.getOrDefault(false)
    }

    private fun sha1Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
