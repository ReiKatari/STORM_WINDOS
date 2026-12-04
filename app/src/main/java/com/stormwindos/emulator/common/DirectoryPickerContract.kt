package com.stormwindos.emulator.common

import android.app.Activity
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.result.contract.ActivityResultContract

enum class DirectoryPermission {
    READ,
    WRITE,
    READ_WRITE;

    fun toFlags(): Int = when (this) {
        READ -> Intent.FLAG_GRANT_READ_URI_PERMISSION
        WRITE -> Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        READ_WRITE -> Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}

/**
 * Ported from STORM DS DirectoryPickerContract.
 * Launches ACTION_OPEN_DOCUMENT_TREE with persistable prefix permissions and optional initial URI.
 */
class DirectoryPickerContract(
    private val permissions: DirectoryPermission = DirectoryPermission.READ_WRITE,
) : ActivityResultContract<Uri?, Uri?>() {

    override fun createIntent(context: Context, input: Uri?): Intent {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        intent.addFlags(
            permissions.toFlags() or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && input != null) {
            intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, input)
        }

        return intent
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (intent == null || resultCode != Activity.RESULT_OK) {
            null
        } else {
            intent.data
        }
    }
}

fun persistSafTreePermission(contentResolver: ContentResolver, uri: Uri) {
    val rwOk = runCatching {
        contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        true
    }.getOrDefault(false)
    if (!rwOk) {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }
}
