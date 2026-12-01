package com.stormwindos.emulator.ui.romdetails

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.RaGameSession
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.OverlayLayoutPreset
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.ui.common.StormChoiceOption
import com.stormwindos.emulator.ui.common.StormColorPill
import com.stormwindos.emulator.ui.common.StormModalDialog
import com.stormwindos.emulator.ui.common.StormSettingsChoiceDialog
import com.stormwindos.emulator.ui.common.WatermelonCard
import com.stormwindos.emulator.ui.common.WatermelonRowSeparator
import com.stormwindos.emulator.ui.common.WatermelonSectionLabel
import com.stormwindos.emulator.ui.common.WatermelonSwitch
import com.stormwindos.emulator.ui.common.rememberStormPillPalette
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import com.stormwindos.emulator.ui.theme.Manrope
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonColors
import com.stormwindos.emulator.ui.theme.WatermelonMono
import com.stormwindos.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import ru.stormgames.windos.NativeCore
import java.io.File
import java.util.UUID

@Serializable
private data class WindosCheatItem(
    val id: String,
    val name: String,
    val code: String,
    val enabled: Boolean = true,
)

private val cheatJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

private val OVERLAY_BUTTON_STYLES = listOf(
    "storm_neon" to "STORM Neon",
    "dos_crt" to "DOS CRT",
    "msx_neon" to "MSX Neon",
    "win_glass" to "Windows Glass",
    "matte_dark" to "Matte Dark",
    "crystal_glass" to "Crystal Glass",
)

@Composable
fun RomConfigTab(
    rom: RomEntry,
    hasCustomCover: Boolean,
    hasSaveFile: Boolean,
    onToggleFavorite: () -> Unit,
    onSetCustomName: (String) -> Unit,
    onSetSystemOverride: (ConsoleSystem) -> Unit,
    onPickCustomCover: () -> Unit,
    onResetCustomCover: () -> Unit,
    onPickOsDisk: (ConsoleSystem) -> Unit,
    onClearOsDisk: (ConsoleSystem) -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onResetPlayStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showPlatformDialog by remember { mutableStateOf(false) }
    var showCompilerDialog by remember { mutableStateOf(false) }
    var showSkinDialog by remember { mutableStateOf(false) }
    var showOverlayPresetDialog by remember { mutableStateOf(false) }
    var showOverlayStyleDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }

    val activeSkinKey = WindosPrefs.getSkinKey(rom.system)
    val activeSkin = remember(activeSkinKey, rom.system) {
        WindosSkinId.fromKey(activeSkinKey, rom.system)
    }
    val overlayProfile = WindosPrefs.getOverlayProfile(rom.system)
    val compilerMode = WindosPrefs.getEffectiveCompilerMode()
    val compilerModeLabel = when (compilerMode) {
        NativeCore.COMPILER_OFF -> stringResource(R.string.off_label)
        NativeCore.COMPILER_BALANCED -> stringResource(R.string.opt_balanced)
        NativeCore.COMPILER_TURBO -> "Turbo"
        NativeCore.COMPILER_MAX -> "Max"
        else -> "Turbo"
    }
    val overlayPresetLabel = OverlayLayoutPreset.fromKey(overlayProfile.layoutPreset).name
    val overlayStyleLabel = OVERLAY_BUTTON_STYLES
        .firstOrNull { it.first == overlayProfile.buttonStyle }
        ?.second ?: overlayProfile.buttonStyle

    val win3xDiskPath = WindosPrefs.win3xDiskPathState.value
    val win9xDiskPath = WindosPrefs.win9xDiskPathState.value

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        WatermelonSectionLabel(stringResource(R.string.rom_config_section_profile), modifier = Modifier.padding(top = 0.dp))
        WatermelonCard {
            Column {
                ConfigRow(
                    title = stringResource(R.string.rom_config_custom_name),
                    subtitle = rom.title,
                    onClick = { showRenameDialog = true },
                )
                WatermelonRowSeparator()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleFavorite() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.filter_favorites),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.v870_ctx_sub_pin),
                            color = colors.text3,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                        )
                    }
                    WatermelonSwitch(checked = rom.isFavorite, onCheckedChange = { onToggleFavorite() })
                }
                WatermelonRowSeparator()
                ConfigRow(
                    title = stringResource(R.string.custom_cover_pick),
                    subtitle = stringResource(R.string.v870_ctx_sub_set_cover),
                    onClick = onPickCustomCover,
                )
                if (hasCustomCover) {
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = stringResource(R.string.custom_cover_reset),
                        subtitle = stringResource(R.string.v870_ctx_sub_reset_cover),
                        titleColor = colors.red,
                        onClick = onResetCustomCover,
                    )
                }
            }
        }

        WatermelonSectionLabel(stringResource(R.string.rom_config_section_system))
        WatermelonCard {
            Column {
                ConfigRow(
                    title = stringResource(R.string.info_platform),
                    subtitle = "${rom.system.fullName} (${rom.system.label})",
                    onClick = { showPlatformDialog = true },
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = "STORM-Compiler Mode",
                    subtitle = compilerModeLabel,
                    onClick = { showCompilerDialog = true },
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = "ConsoleSkin (${rom.system.label})",
                    subtitle = activeSkin.displayTitle,
                    onClick = { showSkinDialog = true },
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = "OverlayLayout (${rom.system.label})",
                    subtitle = overlayPresetLabel,
                    onClick = { showOverlayPresetDialog = true },
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = "OverlayStyle (${rom.system.label})",
                    subtitle = overlayStyleLabel,
                    onClick = { showOverlayStyleDialog = true },
                )
                if (rom.system == ConsoleSystem.WINDOWS_3X || rom.system == ConsoleSystem.WINDOWS_9X) {
                    val activeOsPath = if (rom.system == ConsoleSystem.WINDOWS_3X) win3xDiskPath else win9xDiskPath
                    WatermelonRowSeparator()
                    ConfigRow(
                        title = "OS Disk Image (${rom.system.label})",
                        subtitle = if (activeOsPath.isNotBlank()) activeOsPath else "Not selected (.img / .vhd / .iso)",
                        onClick = { onPickOsDisk(rom.system) },
                    )
                    if (activeOsPath.isNotBlank()) {
                        WatermelonRowSeparator()
                        ConfigRow(
                            title = "Clear OS Disk Image",
                            subtitle = File(activeOsPath).name,
                            titleColor = colors.red,
                            onClick = { onClearOsDisk(rom.system) },
                        )
                    }
                }
            }
        }

        WatermelonSectionLabel(stringResource(R.string.rom_config_section_saves))
        WatermelonCard {
            Column {
                ConfigRow(
                    title = stringResource(R.string.rom_action_send_save_file),
                    subtitle = stringResource(
                        if (hasSaveFile || rom.hasSaveState) R.string.v870_ctx_sub_backup_sav else R.string.rom_save_file_missing,
                    ),
                    onClick = onSendSaveFile,
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = stringResource(R.string.rom_action_import_save_file),
                    subtitle = stringResource(R.string.v870_ctx_sub_restore_sav),
                    onClick = onImportSaveFile,
                )
                WatermelonRowSeparator()
                ConfigRow(
                    title = stringResource(R.string.rom_config_reset_stats),
                    subtitle = stringResource(R.string.rom_config_reset_stats_confirm),
                    titleColor = colors.red,
                    onClick = { showResetStatsDialog = true },
                )
            }
        }
    }

    if (showRenameDialog) {
        var draftName by remember(rom.title) { mutableStateOf(rom.title) }
        val defaultTitle = remember(rom.fileName) {
            File(rom.fileName).nameWithoutExtension
                .replace(Regex("""\s*[\(\[].*?[\)\]]"""), "")
                .trim()
                .ifBlank { rom.fileName }
        }
        StormModalDialog(
            onDismissRequest = { showRenameDialog = false },
            showBottomBackButton = true,
            maxWidth = 420.dp,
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
                        text = stringResource(R.string.rom_config_custom_name),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rom_config_custom_name_hint)) },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            cursorColor = colors.green,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text3,
                            backgroundColor = colors.surface2,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetCustomName(defaultTitle)
                                    showRenameDialog = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.rom_config_reset_name),
                                color = colors.text2,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable {
                                    val clean = draftName.trim().ifBlank { defaultTitle }
                                    onSetCustomName(clean)
                                    showRenameDialog = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                color = Color(0xFF05060A),
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlatformDialog) {
        val options = ConsoleSystem.entries.map { sys ->
            StormChoiceOption(title = sys.fullName, subtitle = sys.label)
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.info_platform),
            subtitle = "MS-DOS, MSX / MSX2 / MSX2+ / Turbo R, Windows 3x / 9x",
            options = options,
            selectedIndex = ConsoleSystem.entries.indexOf(rom.system).coerceAtLeast(0),
            onSelect = { idx ->
                ConsoleSystem.entries.getOrNull(idx)?.let(onSetSystemOverride)
            },
            onDismiss = { showPlatformDialog = false },
        )
    }

    if (showCompilerDialog) {
        val modes = listOf(
            NativeCore.COMPILER_OFF to StormChoiceOption("Off", "Interpreter only"),
            NativeCore.COMPILER_BALANCED to StormChoiceOption("Balanced", "Low power / stable"),
            NativeCore.COMPILER_TURBO to StormChoiceOption("Turbo", "Fast JIT dynamic recompilation"),
            NativeCore.COMPILER_MAX to StormChoiceOption("Max", "Aggressive dynamic recompilation"),
        )
        StormSettingsChoiceDialog(
            title = "STORM-Compiler Mode",
            subtitle = "x86 / Z80 / R800 JIT execution mode",
            options = modes.map { it.second },
            selectedIndex = modes.indexOfFirst { it.first == compilerMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val modeVal = modes[idx].first
                WindosPrefs.setStormCompilerMode(modeVal)
            },
            onDismiss = { showCompilerDialog = false },
        )
    }

    if (showSkinDialog) {
        val skins = WindosSkinId.skinsForSystem(rom.system)
        StormSettingsChoiceDialog(
            title = "ConsoleSkin (${rom.system.label})",
            subtitle = rom.system.fullName,
            options = skins.map { StormChoiceOption(title = it.displayTitle, subtitle = it.badgeText.takeIf { b -> b.isNotBlank() }) },
            selectedIndex = skins.indexOfFirst { it.key == activeSkin.key }.coerceAtLeast(0),
            onSelect = { idx ->
                skins.getOrNull(idx)?.let { WindosPrefs.setSkinKey(rom.system, it.key) }
            },
            onDismiss = { showSkinDialog = false },
        )
    }

    if (showOverlayPresetDialog) {
        val presets = OverlayLayoutPreset.entries
        StormSettingsChoiceDialog(
            title = "OverlayLayout (${rom.system.label})",
            options = presets.map { StormChoiceOption(title = it.name, subtitle = it.key) },
            selectedIndex = presets.indexOfFirst { it.key.equals(overlayProfile.layoutPreset, ignoreCase = true) }.coerceAtLeast(0),
            onSelect = { idx ->
                presets.getOrNull(idx)?.let { preset ->
                    WindosPrefs.saveOverlayProfile(rom.system, overlayProfile.copy(layoutPreset = preset.key))
                }
            },
            onDismiss = { showOverlayPresetDialog = false },
        )
    }

    if (showOverlayStyleDialog) {
        StormSettingsChoiceDialog(
            title = "OverlayStyle (${rom.system.label})",
            options = OVERLAY_BUTTON_STYLES.map { StormChoiceOption(title = it.second, subtitle = it.first) },
            selectedIndex = OVERLAY_BUTTON_STYLES.indexOfFirst { it.first == overlayProfile.buttonStyle }.coerceAtLeast(0),
            onSelect = { idx ->
                OVERLAY_BUTTON_STYLES.getOrNull(idx)?.let { (key, _) ->
                    WindosPrefs.saveOverlayProfile(rom.system, overlayProfile.copy(buttonStyle = key))
                }
            },
            onDismiss = { showOverlayStyleDialog = false },
        )
    }

    if (showResetStatsDialog) {
        StormModalDialog(
            onDismissRequest = { showResetStatsDialog = false },
            showBottomBackButton = true,
            maxWidth = 380.dp,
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
                        text = stringResource(R.string.rom_config_reset_stats),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.rom_config_reset_stats_confirm),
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
                                .clickable { showResetStatsDialog = false }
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
                                    onResetPlayStats()
                                    showResetStatsDialog = false
                                    Toast.makeText(context, context.getString(R.string.rom_config_stats_reset_done), Toast.LENGTH_SHORT).show()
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

@Composable
private fun ConfigRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = watermelon.text,
    enabled: Boolean = true,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (enabled) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = title,
            color = if (enabled) titleColor else colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            color = colors.text3,
            fontFamily = Manrope,
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RomCheatsTab(
    rom: RomEntry,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val storageKey = remember(rom.id) { "windos_cheats_${rom.id}" }
    var cheats by remember(storageKey) {
        val raw = prefs.getString(storageKey, null)
        val decoded = if (!raw.isNullOrBlank()) {
            runCatching { cheatJson.decodeFromString<List<WindosCheatItem>>(raw) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
        mutableStateOf(decoded)
    }
    var editingCheat by remember { mutableStateOf<WindosCheatItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist(next: List<WindosCheatItem>) {
        cheats = next
        prefs.edit().putString(storageKey, cheatJson.encodeToString(next)).apply()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.rom_cheats_count_fmt, cheats.count { it.enabled }, cheats.size),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (cheats.any { it.enabled }) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .clickable { persist(cheats.map { it.copy(enabled = false) }) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.rom_cheats_disable_all),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.green)
                    .clickable {
                        editingCheat = null
                        showEditor = true
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFF05060A), modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.rom_cheats_add),
                    color = Color(0xFF05060A),
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (cheats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(34.dp))
                    Text(
                        text = stringResource(R.string.rom_cheats_empty_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Add memory patch or cheat codes for MS-DOS, MSX or Windows.",
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp),
            ) {
                items(cheats, key = { it.id }) { cheat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(
                                width = 1.dp,
                                color = if (cheat.enabled) colors.green.copy(alpha = 0.6f) else colors.line,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = cheat.name,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = cheat.code,
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                editingCheat = cheat
                                showEditor = true
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.text3, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { persist(cheats.filterNot { it.id == cheat.id }) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(4.dp))
                        WatermelonSwitch(
                            checked = cheat.enabled,
                            onCheckedChange = { checked ->
                                persist(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                            },
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        var name by remember(editingCheat) { mutableStateOf(editingCheat?.name ?: "") }
        var code by remember(editingCheat) { mutableStateOf(editingCheat?.code ?: "") }
        val fieldColors = TextFieldDefaults.outlinedTextFieldColors(
            textColor = colors.text,
            cursorColor = colors.green,
            focusedBorderColor = colors.green,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.green,
            unfocusedLabelColor = colors.text3,
            backgroundColor = colors.surface2,
        )
        StormModalDialog(
            onDismissRequest = { showEditor = false },
            showBottomBackButton = true,
            maxWidth = 420.dp,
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
                        text = stringResource(if (editingCheat == null) R.string.rom_cheats_add else R.string.rom_cheats_edit),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.rom_cheats_name_label)) },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Memory Patch / Cheat Code (Address:Value)") },
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.green)
                            .clickable {
                                val cleanCode = code.trim()
                                if (cleanCode.isBlank()) return@clickable
                                val cleanName = name.trim().ifBlank { cleanCode.take(24) }
                                val existing = editingCheat
                                val updatedList = if (existing == null) {
                                    cheats + WindosCheatItem(
                                        id = UUID.randomUUID().toString(),
                                        name = cleanName,
                                        code = cleanCode,
                                        enabled = true,
                                    )
                                } else {
                                    cheats.map {
                                        if (it.id == existing.id) it.copy(name = cleanName, code = cleanCode) else it
                                    }
                                }
                                persist(updatedList)
                                showEditor = false
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.save),
                            color = Color(0xFF05060A),
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RomRetroAchievementsTab(
    isLoggedIn: Boolean,
    isLoading: Boolean,
    session: RaGameSession?,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val pills = rememberStormPillPalette()
    val context = LocalContext.current
    var filterIndex by remember { mutableIntStateOf(0) }

    if (!isLoggedIn) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                    .padding(22.dp),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = WatermelonColors.gold, modifier = Modifier.size(38.dp))
                Text(
                    text = stringResource(R.string.ra_not_logged_in),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.green)
                        .clickable(onClick = onOpenLogin)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ra_sign_in),
                        color = Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        return
    }

    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.green)
        }
        return
    }

    if (session == null || session.achievements.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                    .padding(22.dp),
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.text3, modifier = Modifier.size(36.dp))
                Text(
                    text = stringResource(R.string.rom_ra_no_set),
                    color = colors.text2,
                    fontFamily = Manrope,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.retry), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }
            }
        }
        return
    }

    val filtered = remember(session.achievements, filterIndex) {
        when (filterIndex) {
            1 -> session.achievements.filter { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
            2 -> session.achievements.filterNot { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
            else -> session.achievements
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (session.gameIconUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(session.gameIconUrl).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = session.gameTitle,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StormColorPill(
                            text = "${session.unlockedCount}/${session.totalCount} (${session.completionPercent}%)",
                            bg = pills.amberBg,
                            textColor = pills.amberText,
                            mono = true,
                        )
                        StormColorPill(
                            text = "${session.earnedPoints}/${stringResource(R.string.unit_pts_fmt, session.totalPoints)}",
                            bg = pills.cyanBg,
                            textColor = pills.cyanText,
                            mono = true,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl)))
                        }
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = stringResource(R.string.rom_ra_open_web), tint = colors.green, modifier = Modifier.size(18.dp))
                }
            }
            LinearProgressIndicator(
                progress = (session.completionPercent / 100f).coerceIn(0f, 1f),
                color = WatermelonColors.gold,
                backgroundColor = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                0 to R.string.rom_ra_filter_all,
                1 to R.string.rom_ra_filter_unlocked,
                2 to R.string.rom_ra_filter_locked,
            ).forEach { (idx, labelRes) ->
                val selected = filterIndex == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .clickable { filterIndex = idx }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(labelRes),
                        color = if (selected) Color(0xFF05060A) else colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            items(filtered, key = { it.id }) { ach ->
                val isUnlocked = ach.unlocked || ach.unlockedCasual || ach.unlockedHardcore
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .border(
                            width = 1.dp,
                            color = if (ach.unlockedHardcore) WatermelonColors.gold.copy(alpha = 0.7f) else if (isUnlocked) colors.green.copy(alpha = 0.55f) else colors.line,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (ach.badgeUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(ach.badgeUrl).crossfade(true).build(),
                                contentDescription = ach.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = if (isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = if (isUnlocked) WatermelonColors.gold else colors.text3,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = ach.title,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ach.description,
                            color = colors.text3,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            lineHeight = 14.5.sp,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StormColorPill(
                            text = stringResource(R.string.unit_pts_fmt, ach.points),
                            bg = pills.amberBg,
                            textColor = pills.amberText,
                            fontSize = 9.5.sp,
                            mono = true,
                        )
                        if (ach.unlockedHardcore) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = WatermelonColors.gold, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RomOfflineAchievementsTab(
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val scope = rememberCoroutineScope()
    var offlineSoftcore by remember { mutableStateOf(prefs.getBoolean("ra_offline_softcore", true)) }
    var queueRaw by remember { mutableStateOf(prefs.getString("ra_pending_queue", "[]") ?: "[]") }
    var syncing by remember { mutableStateOf(false) }

    val queueEntries = remember(queueRaw) {
        val arr = runCatching { JSONArray(queueRaw) }.getOrNull() ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val kind = obj.optString("kind", "achievement")
            val id = obj.optInt("id", 0)
            val hc = obj.optBoolean("hardcore", false)
            Triple(kind, id, hc)
        }
    }
    val queueCount = queueEntries.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WatermelonCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val next = !offlineSoftcore
                        offlineSoftcore = next
                        prefs.edit().putBoolean("ra_offline_softcore", next).apply()
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ra_offline_softcore),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.rom_offline_queue_title),
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 11.5.sp,
                    )
                }
                WatermelonSwitch(
                    checked = offlineSoftcore,
                    onCheckedChange = {
                        offlineSoftcore = it
                        prefs.edit().putBoolean("ra_offline_softcore", it).apply()
                    },
                )
            }
        }

        WatermelonCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rom_offline_queue_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (queueCount == 0) {
                                stringResource(R.string.rom_offline_queue_empty)
                            } else {
                                stringResource(R.string.rom_offline_queue_count, queueCount)
                            },
                            color = colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                    }
                }

                queueEntries.forEachIndexed { idx, (kind, id, hc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabel = if (kind.equals("leaderboard", ignoreCase = true)) {
                            stringResource(R.string.ra_kind_leaderboard)
                        } else {
                            stringResource(R.string.ra_kind_achievement)
                        }
                        Text(
                            text = "${idx + 1}. $kindLabel #$id",
                            color = colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = stringResource(if (hc) R.string.ra_mode_hardcore else R.string.ra_softcore_badge),
                            color = if (hc) WatermelonColors.gold else colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (syncing) colors.surface3 else colors.green)
                        .clickable(enabled = !syncing) {
                            scope.launch {
                                syncing = true
                                queueRaw = prefs.getString("ra_pending_queue", "[]") ?: "[]"
                                syncing = false
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.rom_offline_sync_none),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (syncing) "..." else stringResource(R.string.rom_offline_sync_now),
                        color = if (syncing) colors.text3 else Color(0xFF05060A),
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
