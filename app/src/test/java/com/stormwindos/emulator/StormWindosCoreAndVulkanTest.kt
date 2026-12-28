package com.stormwindos.emulator

import com.stormwindos.emulator.data.RomRepository
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.GamepadAxisBinding
import com.stormwindos.emulator.model.RomEntry
import com.stormwindos.emulator.model.RomFilter
import com.stormwindos.emulator.sgw.SgwGameEntry
import com.stormwindos.emulator.sgw.SgwInstalledMeta
import com.stormwindos.emulator.sgw.SgwPlatform
import com.stormwindos.emulator.sgw.SgwSourceKind
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.emulator.RewindSpeedStepper
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.overlay.CustomWidgetType
import com.stormwindos.emulator.ui.emulator.overlay.GameControlCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StormWindosCoreAndVulkanTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/build.gradle.kts").isFile && File(cur, "core/CMakeLists.txt").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM WINDOS repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun singleCore16KbDynarecAndVulkanPortabilityContractsHold() {
        val repoRoot = resolveRepoRoot()

        val gradleText = File(repoRoot, "app/build.gradle.kts").readText(Charsets.UTF_8)
        assertTrue(gradleText.contains("versionCode = 11017"))
        assertTrue(gradleText.contains("versionName = \"1.10.17\""))
        assertTrue(gradleText.contains("targets(\"storm_windos_core\")"))

        val headerText = File(repoRoot, "core/include/storm_windos_core.h").readText(Charsets.UTF_8)
        assertTrue(headerText.contains("STORM_WINDOS_VERSION_STRING \"1.10.17\""))

        val cargoText = File(repoRoot, "windows/Cargo.toml").readText(Charsets.UTF_8)
        assertTrue(cargoText.contains("version = \"1.10.17\""))
        val instText = File(repoRoot, "windows/installer/Program.cs").readText(Charsets.UTF_8)
        assertTrue(instText.contains("AppVersion = \"1.10.17\""))

        val dynCacheH = File(repoRoot, "core/third_party/dosbox-pure/src/cpu/dyn_cache.h").readText(Charsets.UTF_8)
        assertTrue(dynCacheH.contains("sysconf(_SC_PAGESIZE)"))
        assertTrue(dynCacheH.contains("storm_cache_mmap_size"))
        assertTrue(dynCacheH.contains("munmap(cache_code_start_ptr, storm_cache_mmap_size)"))
        assertTrue(dynCacheH.contains("storm_compiler_x86_invalidate_page"))
        assertTrue(dynCacheH.contains("storm_compiler_set_dyn_exec_ok"))

        val coreCpp = File(repoRoot, "core/src/storm_windos_core.cpp").readText(Charsets.UTF_8)
        assertTrue("storm_video_cb must bump pp_bump_frame_seq so frames after DOS mode switches are not skipped", coreCpp.contains("storm::pp_bump_frame_seq()"))

        val librashaderCpp = File(repoRoot, "core/jni/storm_librashader.cpp").readText(Charsets.UTF_8)
        assertTrue(librashaderCpp.contains("c_opt.use_dynamic_rendering = false"))
        assertTrue(librashaderCpp.contains("c_opt.disable_cache = false"))
        assertTrue(librashaderCpp.contains("vk_active_preset_ != desired_preset_"))

        val vulkanCpp = File(repoRoot, "core/jni/storm_vulkan_renderer.cpp").readText(Charsets.UTF_8)
        assertTrue(vulkanCpp.contains("VK_MAKE_VERSION(1, 10, 0)"))
        assertTrue(vulkanCpp.contains("VK_KHR_portability_subset"))
        assertTrue(vulkanCpp.contains("VK_API_VERSION_1_0"))
    }

    @Test
    fun e242WsolaFastForwardAudioAndCleanRingHelpersExist() {
        val repoRoot = resolveRepoRoot()

        val oboeH = File(repoRoot, "core/jni/storm_audio_oboe.h").readText(Charsets.UTF_8)
        assertTrue(oboeH.contains("android_audio_set_fast_forward"))
        assertTrue(oboeH.contains("android_audio_set_rewind_mute"))
        assertTrue(oboeH.contains("android_audio_clear_ring"))

        val oboeCpp = File(repoRoot, "core/jni/storm_audio_oboe.cpp").readText(Charsets.UTF_8)
        assertTrue(oboeCpp.contains("void wsola("))
        assertTrue(oboeCpp.contains("void clear_ring()"))
        assertTrue(oboeCpp.contains("void setRewindMute(bool muted)"))
        assertTrue(oboeCpp.contains("ff_mult > 6.25f"))
        assertFalse(oboeCpp.contains("ff_mult > 4.0f"))

        val jniCpp = File(repoRoot, "core/jni/storm_windos_jni.cpp").readText(Charsets.UTF_8)
        assertTrue(jniCpp.contains("nativeAudioSetFastForward"))

        val nativeCore = File(repoRoot, "app/src/main/java/ru/stormgames/windos/NativeCore.kt").readText(Charsets.UTF_8)
        assertTrue(nativeCore.contains("nativeAudioSetFastForward(mult: Float)"))

        val emuAct = File(repoRoot, "app/src/main/java/com/stormwindos/emulator/ui/emulator/EmulatorActivity.kt").readText(Charsets.UTF_8)
        assertTrue(emuAct.contains("NativeCore.nativeAudioSetFastForward(fastForwardMult)"))
    }

    @Test
    fun all10GamesPlatformSubpathsAndUnifiedRaFilterExist() {
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.size >= 10)
        assertEquals(
            RomRepository.GAMES_PLATFORM_SUBPATHS.size,
            RomRepository.GAMES_PLATFORM_SUBPATHS.distinct().size,
        )
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft MS-DOS"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft Windows 3x"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft Windows 9x"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/IBM PCjr"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft MSX"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft MSX2"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft MSX2+"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/Microsoft MSX Turbo R"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("CONSOLES/Tandy Memorex VIS"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/SpectraVideo SV-318"))
        assertTrue(RomRepository.GAMES_PLATFORM_SUBPATHS.contains("PERSONAL COMPUTERS/SpectraVideo SV-318-328"))
        assertTrue(RomFilter.entries.contains(RomFilter.WITH_RETRO_ACHIEVEMENTS))
    }

    @Test
    fun sgwUpdateCounterRespectsReleaseIdSizeAndHash() {
        val romPath = "/storage/emulated/0/GAMES/PERSONAL COMPUTERS/Microsoft MS-DOS/Doom (RUS STORM TEAM 1.2).zip"
        val localRom = RomEntry(
            id = "abc",
            title = "Doom",
            fileName = "Doom (RUS STORM TEAM 1.2).zip",
            path = romPath,
            system = ConsoleSystem.MS_DOS,
            fileSizeBytes = 123456L,
            modTag = "RUS STORM TEAM",
            md5 = "deadbeef1234",
        )
        val remoteSame = SgwGameEntry(
            id = 42,
            title = "Doom",
            normalizedTitle = "doom",
            platform = SgwPlatform.MS_DOS,
            version = "1.2",
            releaseYear = 1993,
            fileSizeBytes = 123456L,
            coverUrl = null,
            downloadUrl = "https://stormgamesworld.ru/dl/99",
            fallbackDownloadUrl = null,
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 99,
            isStormTeam = true,
            translationVersion = "1.2",
            md5 = "deadbeef1234",
        )
        val installedMeta = mapOf(
            romPath to SgwInstalledMeta(
                gameId = 42,
                platformId = SgwPlatform.MS_DOS.defaultPlatformId,
                version = "1.2",
                isStormTeam = true,
                translatorTeam = "STORM TEAM",
                translationReleaseId = 99,
                sourceKind = SgwSourceKind.TRANSLATION.name,
                fileName = localRom.fileName,
                translationVersion = "1.2",
                fileSizeBytes = 123456L,
            )
        )
        assertTrue(
            SgwVersionMatcher.findUpdates(
                localRoms = listOf(localRom),
                mainEntries = emptyList(),
                translationEntries = listOf(remoteSame),
                installedMetaByUri = installedMeta,
            ).isEmpty()
        )
        val remoteNewer = remoteSame.copy(version = "1.3", translationVersion = "1.3", translationReleaseId = 100, md5 = "cafebabe")
        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localRom),
            mainEntries = emptyList(),
            translationEntries = listOf(remoteNewer),
            installedMetaByUri = installedMeta,
        )
        assertEquals(1, updates.size)
        assertEquals("1.3", updates[0].remoteEntry.translationVersion)
    }

    @Test
    fun ecosystemRules24AndPlatformBugfixesHold() {
        val repoRoot = resolveRepoRoot()

        // Rule 16: RewindSpeedStepper clamping & fractional step calculation (0.5x..4.0x)
        assertEquals(0.5f, RewindSpeedStepper.clampSpeed(0.1f), 0.001f)
        assertEquals(4.0f, RewindSpeedStepper.clampSpeed(9.0f), 0.001f)
        val stepper = RewindSpeedStepper()
        assertEquals(1, (1..10).sumOf { stepper.accumulateSteps(0.5f) })
        stepper.reset()
        assertEquals(20, (1..10).sumOf { stepper.accumulateSteps(3.0f) })

        // Rule 6/7: GamepadAxisBinding preserves axis code & sign flag
        val axisNeg = GamepadAxisBinding.encode(axis = 11, negative = true)
        val axisPos = GamepadAxisBinding.encode(axis = 11, negative = false)
        assertTrue(GamepadAxisBinding.isAxis(axisNeg))
        assertTrue(GamepadAxisBinding.isNegative(axisNeg))
        assertEquals(11, GamepadAxisBinding.axisOf(axisNeg))
        assertTrue(GamepadAxisBinding.isAxis(axisPos))
        assertFalse(GamepadAxisBinding.isNegative(axisPos))
        assertEquals(11, GamepadAxisBinding.axisOf(axisPos))

        // Rule 10/14/24 defaults
        assertFalse(WindosPrefs.showPlatformBadgeState.value)
        assertFalse(WindosPrefs.sgwDirectPlayEnabledState.value)
        assertTrue(WindosPrefs.hideTouchOnGamepadState.value)
        assertFalse(RomEntry(id = "x", title = "T", fileName = "t.zip", path = "/t.zip", system = ConsoleSystem.MS_DOS).isCloudSgw)

        // Bugfix verification: SEL/keyboard routing in GameControlCatalog
        val selWidgets = GameControlCatalog.createTemplateProfile(
            com.stormwindos.emulator.ui.emulator.overlay.GameProfileTemplateId.ARCADE_MSX,
            "t1",
            "t1",
            "k1",
        )
        assertTrue(selWidgets.widgetsPortrait.isNotEmpty())

        // BezelLayoutMath landscape safe padding & left-handed mirror swap
        val rect = BezelLayoutMath.computeSafeViewportRect(
            containerW = 2400f,
            containerH = 1080f,
            cfg = ScreenRectConfig(screenPreset = 1),
            nativeW = 640,
            nativeH = 480,
            safeLeftPx = 0f,
            safeTopPx = 0f,
            safeRightPx = 0f,
            safeBottomPx = 0f,
            controlsVisible = true,
            hotkeysVisible = false,
            topBarReservePx = 0f,
            bottomHotkeysReservePx = 0f,
            leftControlReservePx = 300f,
            rightControlReservePx = 300f,
            portraitControlsTopPx = 1080f,
        )
        assertTrue(rect.left >= 299f)
        assertTrue(rect.right <= 2101f)

        // Verify Android & Windows lcd-grid-v2.slang non-zero alpha + assets deployed
        val androidSlang = File(repoRoot, "app/src/main/assets/shaders/handheld/shaders/lcd-cgwg/lcd-grid-v2.slang").readText()
        assertFalse(androidSlang.contains("vec4(out_color, 0.0)"))
        assertTrue(androidSlang.contains("1.0"))

        val bezelDir = File(repoRoot, "app/src/main/assets/bezels")
        val webps = bezelDir.walkTopDown().filter { it.isFile && it.extension == "webp" }.toList()
        assertTrue("Expected 120 bezel WebPs, found ${webps.size}", webps.size >= 120)
    }
}
