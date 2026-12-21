package com.stormwindos.emulator.sgw

import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.RomEntry
import kotlinx.serialization.Serializable
import ru.stormgames.windos.NativeCore

enum class SgwPlatform(val defaultPlatformId: Int, val label: String) {
    MS_DOS(136, "Microsoft MS-DOS"),
    MSX(712, "Microsoft MSX"),
    MSX2(713, "Microsoft MSX2"),
    MSX2_PLUS(714, "Microsoft MSX2+"),
    MSX_TURBO_R(715, "Microsoft MSX Turbo R"),
    WINDOWS_3X(137, "Microsoft Windows 3x"),
    WINDOWS_9X(138, "Microsoft Windows 9x"),
    IBM_PCJR(110, "IBM PCjr"),
    TANDY_VIS(596, "Tandy Memorex VIS"),
    SPECTRAVIDEO_SV318(279, "SpectraVideo SV-318/328");

    val linkedGroup: String
        get() = name.lowercase()

    fun matchesFilter(filterPlatform: SgwPlatform): Boolean =
        this == filterPlatform || linkedGroup == filterPlatform.linkedGroup

    fun toConsoleSystem(): ConsoleSystem = when (this) {
        MS_DOS -> ConsoleSystem.MS_DOS
        MSX -> ConsoleSystem.MSX
        MSX2 -> ConsoleSystem.MSX2
        MSX2_PLUS -> ConsoleSystem.MSX2_PLUS
        MSX_TURBO_R -> ConsoleSystem.MSX_TURBO_R
        WINDOWS_3X -> ConsoleSystem.WINDOWS_3X
        WINDOWS_9X -> ConsoleSystem.WINDOWS_9X
        IBM_PCJR -> ConsoleSystem.IBM_PCJR
        TANDY_VIS -> ConsoleSystem.TANDY_VIS
        SPECTRAVIDEO_SV318 -> ConsoleSystem.SPECTRAVIDEO_SV318
    }

    companion object {
        fun fromPlatformId(id: Int): SgwPlatform? = when (id) {
            280 -> SPECTRAVIDEO_SV318
            else -> entries.firstOrNull { it.defaultPlatformId == id }
        }

        fun fromConsoleSystem(system: ConsoleSystem): SgwPlatform = when (system) {
            ConsoleSystem.MS_DOS -> MS_DOS
            ConsoleSystem.MSX -> MSX
            ConsoleSystem.MSX2 -> MSX2
            ConsoleSystem.MSX2_PLUS -> MSX2_PLUS
            ConsoleSystem.MSX_TURBO_R -> MSX_TURBO_R
            ConsoleSystem.WINDOWS_3X -> WINDOWS_3X
            ConsoleSystem.WINDOWS_9X -> WINDOWS_9X
            ConsoleSystem.IBM_PCJR -> IBM_PCJR
            ConsoleSystem.TANDY_VIS -> TANDY_VIS
            ConsoleSystem.SPECTRAVIDEO_SV318 -> SPECTRAVIDEO_SV318
        }

        fun fromNativePlatform(platform: Int): SgwPlatform =
            fromConsoleSystem(ConsoleSystem.fromPlatform(platform))
    }
}

enum class SgwSourceKind { MAIN_CATALOG, TRANSLATION }
enum class SgwEntryStatus { NOT_INSTALLED, INSTALLED, UPDATE_AVAILABLE }
enum class SgwUpdateReason { NEWER_VERSION, RUSSIAN_TRANSLATION_AVAILABLE, TRANSLATION_UPDATE }

data class SgwTranslationRelease(
    val id: Int,
    val gameId: Int,
    val version: String,
    val translatorTeam: String,
    val notes: String,
    val fileUrl: String,
    val fileSizeBytes: Long,
    val updatedAt: String,
    val translationType: String? = null,
    val progress: Int? = null,
    val fileName: String? = null,
    val chdSha1: String? = null,
    val md5: String? = null,
    val crc: String? = null,
)

data class SgwGameEntry(
    val id: Int,
    val title: String,
    val normalizedTitle: String,
    val platform: SgwPlatform,
    val version: String,
    val releaseYear: Int?,
    val fileSizeBytes: Long,
    val coverUrl: String?,
    val downloadUrl: String,
    val fallbackDownloadUrl: String?,
    val sourceKind: SgwSourceKind,
    val hasTranslation: Boolean = false,
    val translatorTeam: String? = null,
    val translationReleaseId: Int? = null,
    val isStormTeam: Boolean = false,
    val regions: List<String> = emptyList(),
    val codeName: String? = null,
    val serialId: String? = null,
    val translationVersion: String? = null,
    val translationType: String? = null,
    val translationProgress: Int? = null,
    val translationNotes: String? = null,
    val fallbackDownloadUrls: List<String> = emptyList(),
    val md5: String? = null,
    val crc: String? = null,
    val fileName: String? = null,
    val gameVersion: String? = null,
    val hasRetroAchievements: Boolean = false,
    val chdSha1: String? = null,
) {
    val entryKey: String
        get() = "${platform.name}_${sourceKind.name}_${id}_${translationReleaseId ?: 0}"
}

data class SgwUpdateCandidate(
    val localRom: RomEntry,
    val localVersion: String?,
    val remoteEntry: SgwGameEntry,
    val updateReason: SgwUpdateReason,
)

data class SgwCatalogSnapshot(
    val gamesByPlatform: Map<SgwPlatform, List<SgwGameEntry>> = emptyMap(),
    val translations: List<SgwGameEntry> = emptyList(),
    val updates: List<SgwUpdateCandidate> = emptyList(),
    val fetchedAtEpochMs: Long = 0L,
    val errorMessage: String? = null,
) {
    val allMainGames: List<SgwGameEntry>
        get() = SgwPlatform.entries.flatMap { gamesByPlatform[it].orEmpty() }
}

@Serializable
data class SgwInstalledMeta(
    val gameId: Int,
    val platformId: Int,
    val version: String,
    val isStormTeam: Boolean,
    val translatorTeam: String? = null,
    val translationReleaseId: Int? = null,
    val sourceKind: String = SgwSourceKind.MAIN_CATALOG.name,
    val title: String = "",
    val normalizedTitle: String = "",
    val installedAtEpochMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val fileName: String = "",
    val translationVersion: String? = null,
    val regions: List<String> = emptyList(),
) {
    val platform: SgwPlatform? get() = SgwPlatform.fromPlatformId(platformId)
    val releaseId: Int get() = translationReleaseId ?: 0
    val isTranslated: Boolean
        get() = sourceKind == SgwSourceKind.TRANSLATION.name ||
            isStormTeam ||
            !translatorTeam.isNullOrBlank() ||
            !translationVersion.isNullOrBlank()
    val isRussian: Boolean get() = isTranslated
}

data class SgwDownloadProgress(
    val entryKey: String,
    val fileName: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long = 0L,
    val isReplacing: Boolean = false,
)

data class SgwReplaceResult(
    val success: Boolean,
    val newRomPath: String? = null,
    val newFileName: String? = null,
    val errorMessage: String? = null,
    val httpStatusCode: Int? = null,
)
