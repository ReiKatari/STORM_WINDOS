package com.stormwindos.emulator.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.github.junrar.Archive as RarArchive
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication
import com.stormwindos.emulator.model.ConsoleSystem
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object ArchivePayloadHelper {
    private const val IO_BUF = 64 * 1024
    private const val MAX_EXTRACT_TOTAL_BYTES = 2L * 1024L * 1024L * 1024L

    val MSX_MEDIA_EXTENSIONS = setOf("rom", "mx1", "mx2", "dsk", "cas", "ri", "tsx", "m3u")
    val DOS_KEEP_ZIP_EXTENSIONS = setOf("zip", "dosz")
    val DOS_SELF_CONTAINED_IMAGE_EXTENSIONS = setOf(
        "zip", "dosz", "iso", "chd", "img", "ima", "flp", "vhd", "vhdx", "vmdk", "vdi", "hdd",
    )
    val DOS_PLAYABLE_EXTENSIONS = DOS_SELF_CONTAINED_IMAGE_EXTENSIONS + setOf("exe", "com", "bat", "conf", "cue", "bin", "jrc", "exo")
    val SUPPORTED_ROM_EXTENSIONS = setOf(
        "zip", "dosz", "7z", "rar", "exo",
        "tar", "tgz", "tbz2", "txz", "gz", "bz2", "xz",
        "exe", "com", "bat", "conf",
        "img", "ima", "flp", "vhd", "vhdx", "vmdk", "vdi", "hdd",
        "iso", "cue", "bin", "chd",
        "rom", "mx1", "mx2", "dsk", "cas", "ri", "tsx", "m3u", "jrc",
    )

    private enum class ContainerKind {
        NONE,
        ZIP,
        SEVEN_Z,
        RAR,
        TAR,
        TAR_GZ,
        TAR_BZ2,
        TAR_XZ,
        GZ,
        BZ2,
        XZ,
    }

    private fun detectContainerKind(file: File, nameHint: String?): ContainerKind {
        val low = nameHint?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (low.endsWith(".tar.gz") || low.endsWith(".tgz")) return ContainerKind.TAR_GZ
        if (low.endsWith(".tar.bz2") || low.endsWith(".tbz2")) return ContainerKind.TAR_BZ2
        if (low.endsWith(".tar.xz") || low.endsWith(".txz")) return ContainerKind.TAR_XZ

        if (isZipFile(file)) return ContainerKind.ZIP
        if (isSevenZFile(file)) return ContainerKind.SEVEN_Z
        if (isRarFile(file)) return ContainerKind.RAR
        if (isTarFile(file)) return ContainerKind.TAR
        if (isGzipFile(file)) {
            return if (isTarInsideCompressed { GzipCompressorInputStream(it) }.invoke(file)) ContainerKind.TAR_GZ else ContainerKind.GZ
        }
        if (isBzip2File(file)) {
            return if (isTarInsideCompressed { BZip2CompressorInputStream(it) }.invoke(file)) ContainerKind.TAR_BZ2 else ContainerKind.BZ2
        }
        if (isXzFile(file)) {
            return if (isTarInsideCompressed { XZCompressorInputStream(it) }.invoke(file)) ContainerKind.TAR_XZ else ContainerKind.XZ
        }

        return when {
            low.endsWith(".zip") || low.endsWith(".dosz") -> ContainerKind.ZIP
            low.endsWith(".7z") -> ContainerKind.SEVEN_Z
            low.endsWith(".rar") -> ContainerKind.RAR
            low.endsWith(".tar") -> ContainerKind.TAR
            low.endsWith(".gz") -> ContainerKind.GZ
            low.endsWith(".bz2") -> ContainerKind.BZ2
            low.endsWith(".xz") -> ContainerKind.XZ
            else -> ContainerKind.NONE
        }
    }

    private fun isTarInsideCompressed(wrap: (InputStream) -> InputStream): (File) -> Boolean = { file ->
        runCatching {
            BufferedInputStream(FileInputStream(file), IO_BUF).use { raw ->
                wrap(raw).use { dec ->
                    val hdr = ByteArray(265)
                    var off = 0
                    while (off < hdr.size) {
                        val r = dec.read(hdr, off, hdr.size - off)
                        if (r <= 0) break
                        off += r
                    }
                    off >= 262 && hdr[257] == 'u'.code.toByte() && hdr[258] == 's'.code.toByte() &&
                        hdr[259] == 't'.code.toByte() && hdr[260] == 'a'.code.toByte() && hdr[261] == 'r'.code.toByte()
                }
            }
        }.getOrDefault(false)
    }

    fun prepareSgwPayload(
        partFile: File,
        suggestedName: String?,
        fallbackTitle: String,
        fallbackExt: String,
        isMsx: Boolean,
        stageKey: String,
    ): Pair<File, String> {
        val rawNameHint = suggestedName?.trim()?.takeIf { it.isNotBlank() } ?: "$fallbackTitle.$fallbackExt"
        val kind = detectContainerKind(partFile, rawNameHint)

        if (!isMsx && kind == ContainerKind.ZIP) {
            val ext = rawNameHint.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val finalExt = if (ext in DOS_KEEP_ZIP_EXTENSIONS) ext else "zip"
            val clean = normalizeTargetFilename(rawNameHint, finalExt, DOS_PLAYABLE_EXTENSIONS)
            return partFile to clean
        }

        if (kind == ContainerKind.NONE) {
            val allowed = if (isMsx) MSX_MEDIA_EXTENSIONS else DOS_PLAYABLE_EXTENSIONS
            val clean = normalizeTargetFilename(rawNameHint, fallbackExt, allowed)
            return partFile to clean
        }

        if (kind == ContainerKind.GZ || kind == ContainerKind.BZ2 || kind == ContainerKind.XZ) {
            val innerName = stripSingleCompressionSuffix(rawNameHint)
            val allowed = if (isMsx) MSX_MEDIA_EXTENSIONS else DOS_PLAYABLE_EXTENSIONS
            val clean = normalizeTargetFilename(innerName, fallbackExt, allowed)
            val outFile = File(partFile.parentFile, "dec_${stageKey}_${clean}")
            decompressSingleStream(partFile, kind, outFile)
            val nestedKind = detectContainerKind(outFile, clean)
            if (nestedKind != ContainerKind.NONE && !( !isMsx && nestedKind == ContainerKind.ZIP )) {
                val nested = prepareSgwPayload(outFile, clean, fallbackTitle, fallbackExt, isMsx, "${stageKey}_n")
                if (nested.first.absolutePath != outFile.absolutePath) outFile.delete()
                return nested
            }
            return outFile to clean
        }

        val extractDir = File(partFile.parentFile, "ext_${stageKey}_${System.nanoTime()}").apply { mkdirs() }
        try {
            val extracted = extractAllSafe(partFile, kind, extractDir)
            if (extracted.isEmpty()) {
                throw IllegalStateException(
                    when (kind) {
                        ContainerKind.SEVEN_Z -> StormWindosApplication.appString(R.string.err_7z_no_rom)
                        else -> StormWindosApplication.appString(R.string.err_zip_no_rom)
                    },
                )
            }

            if (isMsx) {
                val chosen = extracted.firstOrNull { (rel, f) ->
                    val ext = rel.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    ext in MSX_MEDIA_EXTENSIONS && f.length() > 0L
                } ?: throw IllegalStateException(StormWindosApplication.appString(R.string.err_zip_no_rom))
                val leafName = chosen.first.substringAfterLast('/').ifBlank { "$fallbackTitle.$fallbackExt" }
                val ext = leafName.substringAfterLast('.', fallbackExt).lowercase(Locale.ROOT)
                val outTemp = File(partFile.parentFile, "extracted_${stageKey}.$ext")
                chosen.second.copyTo(outTemp, overwrite = true)
                return outTemp to normalizeTargetFilename(leafName, fallbackExt, MSX_MEDIA_EXTENSIONS)
            }

            if (extracted.size == 1) {
                val (rel, singleFile) = extracted[0]
                val leafName = rel.substringAfterLast('/')
                val ext = leafName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val safeStem = sanitizeLeaf(leafName.substringBeforeLast('.').ifBlank { fallbackTitle })
                if (ext in DOS_SELF_CONTAINED_IMAGE_EXTENSIONS) {
                    val outTemp = File(partFile.parentFile, "${safeStem}_${stageKey.take(8)}.$ext")
                    singleFile.copyTo(outTemp, overwrite = true)
                    return outTemp to normalizeTargetFilename(leafName, ext, DOS_PLAYABLE_EXTENSIONS)
                }
            }

            // Multi-file DOS/Windows/VIS archive: repack full tree into uniquely named .zip so companion discs/bins/setup files are never dropped or collide
            val baseStem = stripArchiveExtensionForZip(rawNameHint).ifBlank { fallbackTitle }
            val cleanZipName = "${sanitizeLeaf(baseStem)}.zip"
            val outZip = File(partFile.parentFile, "${sanitizeLeaf(baseStem)}_${stageKey.take(8)}.zip")
            repackDirectoryAsZip(extractDir, extracted, outZip)
            return outZip to cleanZipName
        } finally {
            runCatching { extractDir.deleteRecursively() }
        }
    }

    fun preparePlayableLocalPath(
        context: Context,
        romPath: String,
        system: ConsoleSystem,
    ): String {
        val stageDir = File(context.cacheDir, "rom_stage").apply { mkdirs() }
        val localSource = resolveOrStageContentUri(context, romPath, stageDir) ?: return romPath
        val sourceFile = File(localSource)
        if (!sourceFile.isFile || sourceFile.length() == 0L) return romPath

        val kind = detectContainerKind(sourceFile, sourceFile.name)
        val isMsx = system.isMsx
        if (kind == ContainerKind.NONE) return localSource
        if (!isMsx && kind == ContainerKind.ZIP && !zipContainsNestedDiskOrArchiveWithoutDosExec(sourceFile)) {
            return localSource
        }

        val cacheKey = sha1Hex("${sourceFile.absolutePath}:${sourceFile.length()}:${sourceFile.lastModified()}:${system.name}")
        val cachedMarker = File(stageDir, "$cacheKey.path")
        if (cachedMarker.isFile) {
            val prevPath = runCatching { cachedMarker.readText().trim() }.getOrNull()
            if (!prevPath.isNullOrBlank() && File(prevPath).let { it.isFile && it.length() > 0L }) {
                return prevPath
            }
        }

        val workWork = File(stageDir, "work_$cacheKey").apply { mkdirs() }
        return try {
            val fallbackExt = if (isMsx) "rom" else "zip"
            val (prepared, cleanName) = prepareSgwPayload(
                partFile = sourceFile,
                suggestedName = sourceFile.name,
                fallbackTitle = sourceFile.nameWithoutExtension.ifBlank { "game" },
                fallbackExt = fallbackExt,
                isMsx = isMsx,
                stageKey = cacheKey,
            )
            val ext = cleanName.substringAfterLast('.', fallbackExt).lowercase(Locale.ROOT)
            val safeFinalStem = sanitizeLeaf(cleanName.substringBeforeLast('.').ifBlank { sourceFile.nameWithoutExtension.ifBlank { "game" } })
            val finalCached = File(stageDir, "${safeFinalStem}_${cacheKey.take(10)}.$ext")
            if (prepared.absolutePath != sourceFile.absolutePath && prepared.absolutePath != finalCached.absolutePath) {
                prepared.copyTo(finalCached, overwrite = true)
                prepared.delete()
            } else if (prepared.absolutePath == sourceFile.absolutePath) {
                sourceFile.copyTo(finalCached, overwrite = true)
            }
            if (finalCached.isFile && finalCached.length() > 0L) {
                runCatching { cachedMarker.writeText(finalCached.absolutePath) }
                finalCached.absolutePath
            } else {
                localSource
            }
        } catch (_: Throwable) {
            localSource
        } finally {
            runCatching { workWork.deleteRecursively() }
        }
    }

    private fun resolveOrStageContentUri(context: Context, romPath: String, stageDir: File): String? {
        if (!romPath.startsWith("content://")) {
            return romPath
        }
        val uri = runCatching { Uri.parse(romPath) }.getOrNull() ?: return null
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: "game.zip"
        val sizeHint: Long = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getLong(0) else -1L
            }
        }.getOrNull() ?: -1L

        val safeLeaf = sanitizeLeaf(displayName).ifBlank { "game.zip" }
        val stagedFile = File(stageDir, "uri_${sha1Hex(romPath)}_$safeLeaf")
        if (stagedFile.isFile && stagedFile.length() > 0L && (sizeHint <= 0L || stagedFile.length() == sizeHint)) {
            return stagedFile.absolutePath
        }

        val ok = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedOutputStream(FileOutputStream(stagedFile, false), IO_BUF).use { out ->
                    input.copyTo(out, IO_BUF)
                    out.flush()
                }
            } != null && stagedFile.isFile && stagedFile.length() > 0L
        }.getOrDefault(false)
        return if (ok) stagedFile.absolutePath else null
    }

    private fun zipContainsNestedDiskOrArchiveWithoutDosExec(zipFile: File): Boolean = runCatching {
        var hasDosExec = false
        var hasNestedDiskOrArchive = false
        val nestedExts = setOf("vhd", "vhdx", "img", "ima", "flp", "iso", "chd", "zip", "7z", "rar")
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile), IO_BUF)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val ext = entry.name.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    if (ext in setOf("exe", "com", "bat", "conf")) hasDosExec = true
                    if (ext in nestedExts) hasNestedDiskOrArchive = true
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        !hasDosExec && hasNestedDiskOrArchive
    }.getOrDefault(false)

    private fun extractAllSafe(
        archiveFile: File,
        kind: ContainerKind,
        outDir: File,
    ): List<Pair<String, File>> {
        val collected = ArrayList<Pair<String, File>>()
        var totalBytes = 0L

        fun copyLimited(input: InputStream, relPath: String): File {
            val dest = File(outDir, relPath)
            dest.parentFile?.mkdirs()
            BufferedOutputStream(FileOutputStream(dest, false), IO_BUF).use { out ->
                val buf = ByteArray(IO_BUF)
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    totalBytes += read
                    if (totalBytes > MAX_EXTRACT_TOTAL_BYTES) {
                        throw IllegalStateException("Archive exceeds maximum safe uncompressed size")
                    }
                    out.write(buf, 0, read)
                }
                out.flush()
            }
            return dest
        }

        when (kind) {
            ContainerKind.ZIP -> {
                ZipInputStream(BufferedInputStream(FileInputStream(archiveFile), IO_BUF)).use { zis ->
                    var e = zis.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) {
                            sanitizeRelativeArchivePath(e.name.orEmpty())?.let { rel ->
                                collected.add(rel to copyLimited(zis, rel))
                            }
                        }
                        e = zis.nextEntry
                    }
                }
            }
            ContainerKind.SEVEN_Z -> {
                SevenZFile.builder().setFile(archiveFile).get().use { sz ->
                    var e = sz.nextEntry
                    while (e != null) {
                        if (!e.isDirectory) {
                            sanitizeRelativeArchivePath(e.name.orEmpty())?.let { rel ->
                                sz.getInputStream(e).use { input ->
                                    collected.add(rel to copyLimited(input, rel))
                                }
                            }
                        }
                        e = sz.nextEntry
                    }
                }
            }
            ContainerKind.RAR -> {
                RarArchive(archiveFile).use { rar ->
                    var hdr = rar.nextFileHeader()
                    while (hdr != null) {
                        if (!hdr.isDirectory) {
                            val rawName = hdr.fileName.orEmpty()
                            sanitizeRelativeArchivePath(rawName)?.let { rel ->
                                val dest = File(outDir, rel)
                                dest.parentFile?.mkdirs()
                                BufferedOutputStream(FileOutputStream(dest, false), IO_BUF).use { out ->
                                    rar.extractFile(hdr, out)
                                    out.flush()
                                }
                                totalBytes += dest.length()
                                if (totalBytes > MAX_EXTRACT_TOTAL_BYTES) {
                                    throw IllegalStateException("Archive exceeds maximum safe uncompressed size")
                                }
                                collected.add(rel to dest)
                            }
                        }
                        hdr = rar.nextFileHeader()
                    }
                }
            }
            ContainerKind.TAR, ContainerKind.TAR_GZ, ContainerKind.TAR_BZ2, ContainerKind.TAR_XZ -> {
                BufferedInputStream(FileInputStream(archiveFile), IO_BUF).use { raw ->
                    val decompressed: InputStream = when (kind) {
                        ContainerKind.TAR_GZ -> GzipCompressorInputStream(raw)
                        ContainerKind.TAR_BZ2 -> BZip2CompressorInputStream(raw)
                        ContainerKind.TAR_XZ -> XZCompressorInputStream(raw)
                        else -> raw
                    }
                    TarArchiveInputStream(decompressed).use { tis ->
                        var e = tis.nextEntry
                        while (e != null) {
                            if (!e.isDirectory && tis.canReadEntryData(e)) {
                                sanitizeRelativeArchivePath(e.name.orEmpty())?.let { rel ->
                                    collected.add(rel to copyLimited(tis, rel))
                                }
                            }
                            e = tis.nextEntry
                        }
                    }
                }
            }
            else -> {}
        }
        return collected
    }

    private fun decompressSingleStream(src: File, kind: ContainerKind, dst: File) {
        dst.parentFile?.mkdirs()
        BufferedInputStream(FileInputStream(src), IO_BUF).use { raw ->
            val stream: InputStream = when (kind) {
                ContainerKind.GZ -> GzipCompressorInputStream(raw)
                ContainerKind.BZ2 -> BZip2CompressorInputStream(raw)
                ContainerKind.XZ -> XZCompressorInputStream(raw)
                else -> raw
            }
            stream.use { input ->
                BufferedOutputStream(FileOutputStream(dst, false), IO_BUF).use { out ->
                    var total = 0L
                    val buf = ByteArray(IO_BUF)
                    while (true) {
                        val r = input.read(buf)
                        if (r < 0) break
                        total += r
                        if (total > MAX_EXTRACT_TOTAL_BYTES) {
                            throw IllegalStateException("Compressed file exceeds safe size limit")
                        }
                        out.write(buf, 0, r)
                    }
                    out.flush()
                }
            }
        }
    }

    private fun repackDirectoryAsZip(
        baseDir: File,
        entries: List<Pair<String, File>>,
        outZip: File,
    ) {
        val canonicalBase = baseDir.canonicalPath
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip, false), IO_BUF)).use { zos ->
            zos.setLevel(5)
            val buf = ByteArray(IO_BUF)
            for ((rel, file) in entries) {
                if (!file.isFile) continue
                if (!file.canonicalPath.startsWith(canonicalBase)) continue
                val ze = ZipEntry(rel.replace('\\', '/'))
                zos.putNextEntry(ze)
                BufferedInputStream(FileInputStream(file), IO_BUF).use { input ->
                    while (true) {
                        val r = input.read(buf)
                        if (r < 0) break
                        zos.write(buf, 0, r)
                    }
                }
                zos.closeEntry()
            }
            zos.finish()
        }
    }

    private fun sanitizeRelativeArchivePath(raw: String): String? {
        val segments = raw.replace('\\', '/')
            .split('/')
            .filter { it.isNotBlank() }
        if (segments.isEmpty() || segments.any { it == ".." || it == "." }) return null
        val cleaned = segments.map { sanitizeLeaf(it) }
        if (cleaned.any { it.isBlank() }) return null
        return cleaned.joinToString("/")
    }

    private fun sanitizeLeaf(raw: String): String =
        raw.replace(Regex("""[\\/:*?"<>|]"""), "_").trim()

    private fun stripSingleCompressionSuffix(name: String): String {
        val low = name.lowercase(Locale.ROOT)
        return when {
            low.endsWith(".gz") -> name.dropLast(3)
            low.endsWith(".bz2") -> name.dropLast(4)
            low.endsWith(".xz") -> name.dropLast(3)
            else -> name
        }
    }

    private fun stripArchiveExtensionForZip(name: String): String {
        val low = name.lowercase(Locale.ROOT)
        for (suf in listOf(".tar.gz", ".tar.bz2", ".tar.xz", ".tgz", ".tbz2", ".txz", ".7z", ".rar", ".tar", ".exo", ".gz", ".bz2", ".xz", ".zip", ".dosz")) {
            if (low.endsWith(suf)) {
                return name.dropLast(suf.length)
            }
        }
        return name.substringBeforeLast('.')
    }

    fun normalizeTargetFilename(
        rawName: String,
        fallbackExt: String,
        allowedExtensions: Set<String>,
    ): String {
        val clean = sanitizeLeaf(rawName.substringAfterLast('/').substringAfterLast('\\')).replace("..", "_")
        val ext = clean.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val base = clean.substringBeforeLast('.').trim()
        return if (ext in allowedExtensions && base.isNotBlank()) clean else "${base.ifBlank { "game" }}.$fallbackExt"
    }

    fun isZipFile(file: File): Boolean = hasMagic(file, byteArrayOf(0x50, 0x4B, 0x03, 0x04)) || hasMagic(file, byteArrayOf(0x50, 0x4B, 0x05, 0x06))

    fun isSevenZFile(file: File): Boolean = hasMagic(file, byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C))

    fun isRarFile(file: File): Boolean = hasMagic(file, byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07))

    fun isGzipFile(file: File): Boolean = hasMagic(file, byteArrayOf(0x1F, 0x8B.toByte()))

    fun isBzip2File(file: File): Boolean = hasMagic(file, byteArrayOf(0x42, 0x5A, 0x68))

    fun isXzFile(file: File): Boolean = hasMagic(file, byteArrayOf(0xFD.toByte(), 0x37, 0x7A, 0x58, 0x5A, 0x00))

    fun isTarFile(file: File): Boolean {
        if (!file.isFile || file.length() < 265L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                if (fis.skip(257L) != 257L) return@use false
                val tag = ByteArray(5)
                fis.read(tag) == 5 && String(tag, Charsets.US_ASCII) == "ustar"
            }
        }.getOrDefault(false)
    }

    private fun hasMagic(file: File, magic: ByteArray): Boolean {
        if (!file.isFile || file.length() < magic.size) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val hdr = ByteArray(magic.size)
                if (fis.read(hdr) != magic.size) return@use false
                hdr.contentEquals(magic)
            }
        }.getOrDefault(false)
    }

    private fun sha1Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return md.joinToString("") { "%02x".format(it) }
    }
}
