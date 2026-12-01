package com.stormwindos.emulator.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.update.UpdateContentProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

object RomSaveFileManager {
    private const val MAX_SAVE_BYTES = 64 * 1024 * 1024 // 64 MB max for DOS/Win/MSX save files

    enum class ImportResult {
        SUCCESS,
        INVALID_FILE,
        FAILED,
    }

    private fun romStorageKey(rom: RomEntry): String {
        if (rom.id.isNotBlank()) return rom.id
        val digest = MessageDigest.getInstance("SHA-1").digest(rom.path.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun getSaveFile(context: Context, rom: RomEntry): File {
        val saveDir = RomRepository.getSaveDir(context)
        val key = romStorageKey(rom)
        val primary = File(saveDir, "$key.sav")
        if (primary.isFile && primary.length() > 0L) return primary

        val srm = File(saveDir, "$key.srm")
        if (srm.isFile && srm.length() > 0L) return srm

        val romFile = File(rom.path)
        val base = romFile.nameWithoutExtension
        val parent = romFile.parentFile
        if (parent != null && base.isNotBlank()) {
            for (ext in listOf("sav", "srm", "dsk")) {
                val sidecar = File(parent, "$base.$ext")
                if (sidecar.isFile && sidecar.length() > 0L && sidecar.absolutePath != rom.path) {
                    return sidecar
                }
            }
        }
        return primary
    }

    fun hasSaveFile(context: Context, rom: RomEntry): Boolean {
        val file = getSaveFile(context, rom)
        return file.isFile && file.length() > 0L
    }

    fun shareSaveFile(context: Context, rom: RomEntry): Boolean {
        val src = getSaveFile(context, rom)
        if (!src.isFile || src.length() <= 0L) {
            Toast.makeText(context, context.getString(R.string.rom_save_file_missing), Toast.LENGTH_SHORT).show()
            return false
        }
        return runCatching {
            val shareDir = File(context.cacheDir, "shared_saves").apply { mkdirs() }
            val safeBase = rom.title
                .replace(Regex("""[^\w\-. ]+"""), "_")
                .trim()
                .ifBlank { romStorageKey(rom) }
            val ext = src.extension.ifBlank { "sav" }
            val outFile = File(shareDir, "$safeBase.$ext")
            src.copyTo(outFile, overwrite = true)

            val uri = UpdateContentProvider.getUpdateFileUri(context, outFile)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, outFile.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                sendIntent,
                context.getString(R.string.rom_save_file_share_chooser),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrElse {
            Toast.makeText(context, context.getString(R.string.rom_save_file_share_failed), Toast.LENGTH_SHORT).show()
            false
        }
    }

    suspend fun validateAndImportSaveFile(
        context: Context,
        rom: RomEntry,
        sourceUri: Uri,
    ): ImportResult = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.readNBytes(MAX_SAVE_BYTES + 1)
            } ?: return@withContext ImportResult.FAILED

            if (bytes.isEmpty() || bytes.size > MAX_SAVE_BYTES) {
                return@withContext ImportResult.INVALID_FILE
            }

            val dest = File(RomRepository.getSaveDir(context), "${romStorageKey(rom)}.sav")
            dest.parentFile?.mkdirs()
            val temp = File(dest.parentFile, "${dest.name}.tmp")
            temp.writeBytes(bytes)
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
            ImportResult.SUCCESS
        }.getOrElse {
            ImportResult.FAILED
        }
    }
}
