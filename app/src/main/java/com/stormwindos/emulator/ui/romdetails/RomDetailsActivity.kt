package com.stormwindos.emulator.ui.romdetails

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RaGameSession
import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.theme.AppThemeManager
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.StormWatermelonTheme
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

class RomDetailsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"

        fun createIntent(
            context: Context,
            rom: RomEntry,
            initialTab: RomDetailsTab = RomDetailsTab.OVERVIEW,
        ): Intent {
            val serializer = Json { encodeDefaults = true; ignoreUnknownKeys = true }
            return Intent(context, RomDetailsActivity::class.java).apply {
                putExtra(EXTRA_ROM_JSON, serializer.encodeToString(rom))
                putExtra(EXTRA_INITIAL_TAB, initialTab.name)
            }
        }
    }

    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    private val romState = mutableStateOf<RomEntry?>(null)
    private val boxArtPathState = mutableStateOf<String?>(null)
    private val hasCustomCoverState = mutableStateOf(false)
    private val hasSaveFileState = mutableStateOf(false)
    private val raSessionState = mutableStateOf<RaGameSession?>(null)
    private val raLoadingState = mutableStateOf(false)
    private val showFullCoverState = mutableStateOf(false)
    private val pendingImportSaveUriState = mutableStateOf<Uri?>(null)
    private var pendingOsDiskTarget: ConsoleSystem? = null

    private val coverPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val rom = romState.value ?: return@registerForActivityResult
        if (uri != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val dest = File(com.stormwindos.emulator.data.StormUserStorage.resolveSubdir(this@RomDetailsActivity, "covers/custom"), "${rom.id}.png")
                val ok = runCatching {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } != null && dest.length() > 0L
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    if (ok) {
                        updateCurrentRom { it.copy(coverPath = dest.absolutePath) }
                        boxArtPathState.value = dest.absolutePath
                        hasCustomCoverState.value = true
                        Toast.makeText(this@RomDetailsActivity, getString(R.string.custom_cover_updated), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@RomDetailsActivity, getString(R.string.custom_cover_error), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private val osDiskPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingOsDiskTarget ?: return@registerForActivityResult
        pendingOsDiskTarget = null
        if (uri != null) {
            lifecycleScope.launch(Dispatchers.IO) {
                val name = resolveDisplayName(uri) ?: "${target.name.lowercase()}_os_disk.img"
                val osDir = File(getExternalFilesDir(null) ?: filesDir, "os_disks").apply { mkdirs() }
                val dest = File(osDir, name)
                val ok = runCatching {
                    contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } != null && dest.length() > 0L
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    if (ok) {
                        setOsDiskPath(target, dest.absolutePath)
                    } else {
                        Toast.makeText(this@RomDetailsActivity, getString(R.string.toast_rom_read_error), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private val saveImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingImportSaveUriState.value = uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        AppThemeManager.applyEdgeToEdgeTheme(this)

        val parsed = intent.getStringExtra(EXTRA_ROM_JSON)?.let { raw ->
            runCatching { json.decodeFromString<RomEntry>(raw) }.getOrNull()
        }
        if (parsed == null) {
            finish()
            return
        }

        val latest = WindosPrefs.getCachedRoms().firstOrNull { it.path == parsed.path } ?: parsed
        romState.value = latest

        val initialTab = intent.getStringExtra(EXTRA_INITIAL_TAB)?.let { name ->
            runCatching { RomDetailsTab.valueOf(name) }.getOrNull()
        } ?: RomDetailsTab.OVERVIEW

        refreshArtAndSaveState(latest)

        setContent {
            StormWatermelonTheme {
                val rom = romState.value ?: return@StormWatermelonTheme
                val installedMeta = remember(rom.path) {
                    WindosPrefs.getSgwInstalledMeta()[rom.path]
                }
                val prefs = remember { PreferenceManager.getDefaultSharedPreferences(this@RomDetailsActivity) }
                val isRaLoggedIn = !prefs.getString("ra_username", "").isNullOrBlank() &&
                    !prefs.getString("ra_token", "").isNullOrBlank()

                RomDetailsScreen(
                    rom = rom,
                    boxArtPath = boxArtPathState.value,
                    hasCustomCover = hasCustomCoverState.value,
                    hasSaveFile = hasSaveFileState.value,
                    installedMeta = installedMeta,
                    initialTab = initialTab,
                    isRaLoggedIn = isRaLoggedIn,
                    raSession = raSessionState.value,
                    raLoading = raLoadingState.value,
                    onNavigateBack = { finish() },
                    onLaunchRom = { launchRom(rom) },
                    onToggleFavorite = { updateCurrentRom { it.copy(isFavorite = !it.isFavorite) } },
                    onSetCustomName = { name -> updateCurrentRom { it.copy(title = name) } },
                    onSetSystemOverride = { sys -> updateCurrentRom { it.copy(system = sys) } },
                    onPickCustomCover = { coverPicker.launch(arrayOf("image/*")) },
                    onResetCustomCover = { resetCustomCover(rom) },
                    onPickOsDisk = { sys ->
                        pendingOsDiskTarget = sys
                        osDiskPicker.launch(arrayOf("*/*"))
                    },
                    onClearOsDisk = { sys -> setOsDiskPath(sys, "") },
                    onOpenFullScreenCover = { showFullCoverState.value = true },
                    onSendSaveFile = { shareSaveFile(rom) },
                    onImportSaveFile = { saveImportPicker.launch(arrayOf("*/*")) },
                    onResetPlayStats = {
                        updateCurrentRom { it.copy(lastPlayedMs = 0L, playTimeSeconds = 0L) }
                    },
                    onOpenRaLogin = {
                        runCatching {
                            val settingsIntent = Intent().setClassName(
                                this@RomDetailsActivity,
                                "com.stormwindos.emulator.ui.settings.SettingsActivity",
                            )
                            startActivity(settingsIntent)
                        }
                    },
                    onRetryRaLoad = { refreshArtAndSaveState(rom) },
                )

                if (showFullCoverState.value) {
                    FullScreenCoverDialog(
                        rom = rom,
                        boxArtPath = boxArtPathState.value,
                        hasCustomCover = hasCustomCoverState.value,
                        onPickCustomCover = { coverPicker.launch(arrayOf("image/*")) },
                        onResetCustomCover = { resetCustomCover(rom) },
                        onDismiss = { showFullCoverState.value = false },
                    )
                }

                pendingImportSaveUriState.value?.let { importUri ->
                    val colors = watermelon
                    StormModalDialog(
                        onDismissRequest = { pendingImportSaveUriState.value = null },
                        showBottomBackButton = true,
                        maxWidth = 390.dp,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colors.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.line, RoundedCornerShape(16.dp)),
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = stringResource(R.string.rom_save_file_import_title),
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.rom_save_file_import_message, rom.title),
                                    color = colors.text2,
                                    fontFamily = Manrope,
                                    fontSize = 13.sp,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.surface2)
                                            .clickable { pendingImportSaveUriState.value = null }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.red)
                                            .clickable {
                                                pendingImportSaveUriState.value = null
                                                importSaveFile(rom, importUri)
                                            }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(R.string.ok), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        supportActionBar?.hide()
        AppThemeManager.applyImmersiveFullscreen(this)
        romState.value?.let { cur ->
            val refreshed = WindosPrefs.getCachedRoms().firstOrNull { it.path == cur.path } ?: cur
            romState.value = refreshed
            refreshArtAndSaveState(refreshed)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }

    private fun updateCurrentRom(transform: (RomEntry) -> RomEntry) {
        val current = romState.value ?: return
        val updatedEntry = transform(current)
        romState.value = updatedEntry
        val cached = WindosPrefs.getCachedRoms()
        val replaced = if (cached.any { it.path == current.path }) {
            cached.map { if (it.path == current.path) updatedEntry else it }
        } else {
            cached + updatedEntry
        }
        WindosPrefs.saveCachedRoms(replaced)
    }

    private fun setOsDiskPath(system: ConsoleSystem, path: String) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        when (system) {
            ConsoleSystem.WINDOWS_3X -> {
                WindosPrefs.win3xDiskPathState.value = path
                prefs.edit().putString("win3x_disk_path", path).apply()
            }
            ConsoleSystem.WINDOWS_9X -> {
                WindosPrefs.win9xDiskPathState.value = path
                prefs.edit().putString("win9x_disk_path", path).apply()
            }
            else -> Unit
        }
    }

    private fun refreshArtAndSaveState(rom: RomEntry) {
        lifecycleScope.launch(Dispatchers.IO) {
            val customFile = File(com.stormwindos.emulator.data.StormUserStorage.peekSubdir(this@RomDetailsActivity, "covers/custom"), "${rom.id}.png")
            val hasCustom = customFile.isFile && customFile.length() > 0L
            val stateExists = (0..10).any { slot -> RomRepository.getStateFile(this@RomDetailsActivity, rom.path, slot).exists() }
            val resolvedArt = when {
                hasCustom -> customFile.absolutePath
                !rom.coverPath.isNullOrBlank() && File(rom.coverPath).isFile -> rom.coverPath
                else -> null
            }
            withContext(Dispatchers.Main) {
                hasCustomCoverState.value = hasCustom
                hasSaveFileState.value = stateExists || rom.hasSaveState
                boxArtPathState.value = resolvedArt
            }
        }
    }

    private fun resetCustomCover(rom: RomEntry) {
        lifecycleScope.launch(Dispatchers.IO) {
            val customFile = File(com.stormwindos.emulator.data.StormUserStorage.peekSubdir(this@RomDetailsActivity, "covers/custom"), "${rom.id}.png")
            val removed = customFile.exists() && customFile.delete()
            withContext(Dispatchers.Main) {
                hasCustomCoverState.value = false
                boxArtPathState.value = null
                updateCurrentRom { it.copy(coverPath = null) }
                if (removed) {
                    Toast.makeText(this@RomDetailsActivity, getString(R.string.custom_cover_removed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun shareSaveFile(rom: RomEntry) {
        val stateFile = (0..10)
            .map { RomRepository.getStateFile(this, rom.path, it) }
            .firstOrNull { it.isFile && it.length() > 0L }
        if (stateFile == null) {
            Toast.makeText(this, getString(R.string.rom_save_file_missing), Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", stateFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.rom_save_file_share_chooser)))
        }.onFailure {
            Toast.makeText(this, getString(R.string.rom_save_file_share_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun importSaveFile(rom: RomEntry, uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val target = RomRepository.getStateFile(this@RomDetailsActivity, rom.path, 0)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { out -> input.copyTo(out) }
                } != null && target.length() > 0L
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (ok) {
                    hasSaveFileState.value = true
                    updateCurrentRom { it.copy(hasSaveState = true) }
                    Toast.makeText(this@RomDetailsActivity, getString(R.string.rom_save_file_import_success), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@RomDetailsActivity, getString(R.string.rom_save_file_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun launchRom(rom: RomEntry) {
        runCatching {
            val intent = Intent().setClassName(this, "com.stormwindos.emulator.ui.emulator.EmulatorActivity").apply {
                putExtra("extra_rom_json", json.encodeToString(rom))
                putExtra("rom_path", rom.path)
            }
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, getString(R.string.toast_core_start_fail), Toast.LENGTH_SHORT).show()
        }
    }
}
