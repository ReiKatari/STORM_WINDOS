package com.stormwindos.emulator

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.ui.theme.AppOrientationManager
import com.stormwindos.emulator.ui.theme.AppThemeManager
import java.io.File
import java.io.FileOutputStream

class StormWindosApplication : Application() {
    companion object {
        const val NOTIFICATION_CHANNEL_ID_APP_UPDATES = "channel_app_updates"

        @Volatile
        lateinit var instance: StormWindosApplication
            private set

        fun appString(@StringRes resId: Int, vararg formatArgs: Any): String {
            val ctx = localizedContext()
            return if (formatArgs.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *formatArgs)
        }

        fun localizedContext(): Context {
            val app = instance
            val appLocales = AppCompatDelegate.getApplicationLocales()
            val locale = if (!appLocales.isEmpty) appLocales[0] else null
            if (locale == null) return app
            val conf = Configuration(app.resources.configuration)
            conf.setLocales(LocaleList(locale))
            return app.createConfigurationContext(conf)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        extractBundledAssetsIfNeeded()
        WindosPrefs.init(this)
        AppOrientationManager.registerLifecycleCallbacks(this)
        AppThemeManager.init(this)
        createNotificationChannels()
    }

    private fun extractBundledAssetsIfNeeded() {
        runCatching {
            val marker = File(filesDir, "msx_system/.extracted_1_0_0")
            if (!marker.exists()) {
                copyAssetDir("msx_system", File(filesDir, "msx_system"))
                marker.parentFile?.mkdirs()
                marker.writeText("1.0.0")
            }
            val shaderMarker = File(filesDir, "shaders/.extracted_1_0_0")
            if (!shaderMarker.exists()) {
                copyAssetDir("shaders", File(filesDir, "shaders"))
                shaderMarker.parentFile?.mkdirs()
                shaderMarker.writeText("1.0.0")
            }
        }
    }

    private fun copyAssetDir(assetPath: String, outDir: File) {
        val list = assets.list(assetPath) ?: return
        if (list.isEmpty()) {
            outDir.parentFile?.mkdirs()
            assets.open(assetPath).use { input ->
                FileOutputStream(outDir).use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            outDir.mkdirs()
            for (child in list) {
                copyAssetDir("$assetPath/$child", File(outDir, child))
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val updatesChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID_APP_UPDATES,
                getString(R.string.update_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(updatesChannel)
        }
    }
}
