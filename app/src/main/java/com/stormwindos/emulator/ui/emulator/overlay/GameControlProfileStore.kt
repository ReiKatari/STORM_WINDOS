package com.stormwindos.emulator.ui.emulator.overlay

import android.content.Context
import com.stormwindos.emulator.model.RomEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Persistent storage & per-game auto-load bindings for Magic DOSBox-style Custom Control Profiles.
 */
object GameControlProfileStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private fun rootDir(context: Context): File =
        File(context.filesDir, "control_profiles").apply { mkdirs() }

    private fun profilesFile(context: Context): File =
        File(rootDir(context), "profiles.json")

    private fun bindingsFile(context: Context): File =
        File(rootDir(context), "game_bindings.json")

    private fun overlayModesFile(context: Context): File =
        File(rootDir(context), "game_overlay_modes.json")

    fun canonicalGameKey(rom: RomEntry): String {
        val raw = rom.id.ifBlank { rom.fileName.ifBlank { rom.path } }
        return raw.lowercase(Locale.ROOT).trim()
    }

    @Synchronized
    fun loadProfiles(context: Context): List<GameControlProfile> {
        val f = profilesFile(context)
        if (!f.isFile || f.length() <= 2L) return emptyList()
        return runCatching {
            json.decodeFromString<List<GameControlProfile>>(f.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    @Synchronized
    private fun writeProfiles(context: Context, list: List<GameControlProfile>) {
        val f = profilesFile(context)
        val tmp = File(f.parentFile, "profiles.tmp")
        tmp.writeText(json.encodeToString(list), Charsets.UTF_8)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
    }

    @Synchronized
    fun saveProfile(context: Context, profile: GameControlProfile): GameControlProfile {
        val stamped = profile.copy(updatedAtMs = System.currentTimeMillis())
        val existing = loadProfiles(context).toMutableList()
        val idx = existing.indexOfFirst { it.id == stamped.id }
        if (idx >= 0) existing[idx] = stamped else existing.add(0, stamped)
        writeProfiles(context, existing)
        return stamped
    }

    @Synchronized
    fun deleteProfile(context: Context, profileId: String) {
        val existing = loadProfiles(context).filterNot { it.id == profileId }
        writeProfiles(context, existing)
        val bindings = loadBindings(context).filterValues { it != profileId }
        saveBindings(context, bindings)
    }

    @Synchronized
    fun duplicateProfile(
        context: Context,
        source: GameControlProfile,
        newName: String,
        bindGameKey: String? = null,
    ): GameControlProfile {
        val copy = source.copy(
            id = "prof_${UUID.randomUUID().toString().take(8)}",
            name = newName,
            boundGameKeys = listOfNotNull(bindGameKey?.takeIf { it.isNotBlank() }),
            updatedAtMs = System.currentTimeMillis(),
        )
        saveProfile(context, copy)
        if (!bindGameKey.isNullOrBlank()) {
            bindProfileToGame(context, bindGameKey, copy.id)
        }
        return copy
    }

    @Synchronized
    private fun loadBindings(context: Context): Map<String, String> {
        val f = bindingsFile(context)
        if (!f.isFile || f.length() <= 2L) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(f.readText(Charsets.UTF_8))
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    private fun saveBindings(context: Context, map: Map<String, String>) {
        val f = bindingsFile(context)
        val tmp = File(f.parentFile, "game_bindings.tmp")
        tmp.writeText(json.encodeToString(map), Charsets.UTF_8)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
    }

    @Synchronized
    fun bindProfileToGame(context: Context, gameKey: String, profileId: String) {
        if (gameKey.isBlank() || profileId.isBlank()) return
        val map = loadBindings(context).toMutableMap()
        map[gameKey] = profileId
        saveBindings(context, map)

        val profiles = loadProfiles(context).map { p ->
            if (p.id == profileId && gameKey !in p.boundGameKeys) {
                p.copy(boundGameKeys = p.boundGameKeys + gameKey)
            } else {
                p
            }
        }
        writeProfiles(context, profiles)
    }

    @Synchronized
    fun getBoundProfileForGame(context: Context, gameKey: String): GameControlProfile? {
        val profiles = loadProfiles(context)
        if (profiles.isEmpty()) return null
        val bindings = loadBindings(context)
        val boundId = bindings[gameKey]
        if (!boundId.isNullOrBlank()) {
            profiles.firstOrNull { it.id == boundId }?.let { return it }
        }
        return profiles.firstOrNull { gameKey in it.boundGameKeys }
    }

    @Synchronized
    fun getOrCreateDefaultProfileForGame(
        context: Context,
        rom: RomEntry,
    ): GameControlProfile {
        val gameKey = canonicalGameKey(rom)
        getBoundProfileForGame(context, gameKey)?.let { return it }

        val template = when {
            rom.system.isWindows || rom.system == com.stormwindos.emulator.model.ConsoleSystem.IBM_OS2 ->
                GameProfileTemplateId.POINT_CLICK
            rom.system.isMsx -> GameProfileTemplateId.ARCADE_MSX
            else -> GameProfileTemplateId.RPG_CLASSIC
        }
        val baseTitle = rom.cleanTitleBeforeYear.ifBlank { rom.title }.take(26)
        val created = GameControlCatalog.createTemplateProfile(
            template = template,
            id = "prof_${UUID.randomUUID().toString().take(8)}",
            name = baseTitle,
            boundGameKey = gameKey,
        )
        saveProfile(context, created)
        bindProfileToGame(context, gameKey, created.id)
        return created
    }

    @Synchronized
    fun isCustomOverlayEnabledForGame(context: Context, gameKey: String): Boolean {
        val f = overlayModesFile(context)
        if (!f.isFile || f.length() <= 2L) return false
        val map = runCatching {
            json.decodeFromString<Map<String, Boolean>>(f.readText(Charsets.UTF_8))
        }.getOrDefault(emptyMap())
        return map[gameKey] == true
    }

    @Synchronized
    fun setCustomOverlayEnabledForGame(context: Context, gameKey: String, enabled: Boolean) {
        if (gameKey.isBlank()) return
        val f = overlayModesFile(context)
        val map = if (f.isFile && f.length() > 2L) {
            runCatching { json.decodeFromString<Map<String, Boolean>>(f.readText(Charsets.UTF_8)) }
                .getOrDefault(emptyMap())
                .toMutableMap()
        } else {
            mutableMapOf()
        }
        map[gameKey] = enabled
        val tmp = File(f.parentFile, "game_overlay_modes.tmp")
        tmp.writeText(json.encodeToString(map), Charsets.UTF_8)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) {
            tmp.copyTo(f, overwrite = true)
            tmp.delete()
        }
    }

    fun exportProfileJson(profile: GameControlProfile): String = json.encodeToString(profile)

    @Synchronized
    fun importProfileJson(
        context: Context,
        rawJson: String,
        bindGameKey: String? = null,
    ): GameControlProfile? {
        val parsed = runCatching { json.decodeFromString<GameControlProfile>(rawJson.trim()) }.getOrNull()
            ?: return null
        val imported = parsed.copy(
            id = "prof_${UUID.randomUUID().toString().take(8)}",
            name = parsed.name.ifBlank { "Imported Profile" }.take(32),
            boundGameKeys = listOfNotNull(bindGameKey?.takeIf { it.isNotBlank() }),
            updatedAtMs = System.currentTimeMillis(),
        )
        saveProfile(context, imported)
        if (!bindGameKey.isNullOrBlank()) {
            bindProfileToGame(context, bindGameKey, imported.id)
        }
        return imported
    }
}
