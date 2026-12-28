package com.stormwindos.emulator

import com.stormwindos.emulator.data.RetroArchShaderPreset
import com.stormwindos.emulator.data.ShaderRepository
import com.stormwindos.emulator.sgw.SgwVersionMatcher
import com.stormwindos.emulator.ui.common.sgwRegionIconRes
import com.stormwindos.emulator.ui.common.sgwSourceIconRes
import com.stormwindos.emulator.ui.emulator.overlay.SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS
import com.stormwindos.emulator.ui.emulator.overlay.SPEED_HOTKEY_HOLD_THRESHOLD_MS
import com.stormwindos.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.STORM_RW_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.SpeedHotkeyCoordinator
import com.stormwindos.emulator.ui.emulator.overlay.SpeedHotkeyGestureStateMachine
import com.stormwindos.emulator.ui.emulator.overlay.SpeedHotkeyKind
import com.stormwindos.emulator.ui.emulator.overlay.SpeedHotkeyUpAction
import com.stormwindos.emulator.ui.emulator.shader.StormShaderGalleryItem
import com.stormwindos.emulator.ui.emulator.shader.deduplicateGalleryItems
import com.stormwindos.emulator.ui.emulator.shader.findInitialSelectedItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Rules25To27Test {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/build.gradle.kts").isFile && File(cur, "windows/Cargo.toml").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM WINDOS repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun rule25_sgwRegionAndSourceIconsMatchAll11DeployedAssets() {
        assertEquals(R.drawable.ic_reg_all, sgwRegionIconRes(null))
        assertEquals(R.drawable.ic_reg_all, sgwRegionIconRes("ALL"))
        assertEquals(R.drawable.ic_reg_usa, sgwRegionIconRes("US"))
        assertEquals(R.drawable.ic_reg_usa, sgwRegionIconRes("USA"))
        assertEquals(R.drawable.ic_reg_eur, sgwRegionIconRes("EU"))
        assertEquals(R.drawable.ic_reg_eur, sgwRegionIconRes("EUR"))
        assertEquals(R.drawable.ic_reg_jpn, sgwRegionIconRes("JP"))
        assertEquals(R.drawable.ic_reg_jpn, sgwRegionIconRes("JPN"))
        assertEquals(R.drawable.ic_reg_ww, sgwRegionIconRes("WW"))
        assertEquals(R.drawable.ic_reg_bra, sgwRegionIconRes("BR"))
        assertEquals(R.drawable.ic_reg_bra, sgwRegionIconRes("BRA"))
        assertEquals(R.drawable.ic_reg_kor, sgwRegionIconRes("KR"))
        assertEquals(R.drawable.ic_reg_kor, sgwRegionIconRes("KOR"))
        assertEquals(R.drawable.ic_reg_ww, sgwRegionIconRes("RU"))
        assertEquals(R.drawable.ic_reg_ww, sgwRegionIconRes("UNKNOWN"))

        assertEquals(R.drawable.ic_src_all, sgwSourceIconRes(null))
        assertEquals(R.drawable.ic_src_all, sgwSourceIconRes("ALL"))
        assertEquals(R.drawable.ic_src_storm_team, sgwSourceIconRes("STORM_TEAM"))
        assertEquals(R.drawable.ic_src_storm_team, sgwSourceIconRes("STORM TEAM"))
        assertEquals(R.drawable.ic_cat_translations, sgwSourceIconRes("TRANSLATIONS"))
        assertEquals(R.drawable.ic_src_installed, sgwSourceIconRes("INSTALLED"))
        assertEquals(R.drawable.ic_src_other_team, sgwSourceIconRes("Shedevr"))
        assertEquals(R.drawable.ic_src_other_team, sgwSourceIconRes("Chief-NET"))

        assertEquals("BR", SgwVersionMatcher.normalizeRegionTag("BRA"))
        assertEquals("KR", SgwVersionMatcher.normalizeRegionTag("KOR"))

        val root = resolveRepoRoot()
        val expectedIcons = listOf(
            "ic_reg_all.png", "ic_reg_usa.png", "ic_reg_eur.png", "ic_reg_jpn.png",
            "ic_reg_ww.png", "ic_reg_bra.png", "ic_reg_kor.png",
            "ic_src_all.png", "ic_src_storm_team.png", "ic_src_installed.png", "ic_src_other_team.png",
            "ic_cat_translations.png",
        )
        for (icon in expectedIcons) {
            assertTrue("Missing Android icon $icon", File(root, "app/src/main/res/drawable-nodpi/$icon").isFile)
        }
        assertTrue("Missing Windows icon.png", File(root, "windows/assets/icon.png").isFile)
        val winAppJs = File(root, "windows/ui/app.js").readText(Charsets.UTF_8)
        assertTrue(winAppJs.contains("sgwPlatform") && winAppJs.contains("sgwLang") && winAppJs.contains("/api/sgw/catalog"))
        val winSgwRs = File(root, "windows/src/sgw.rs").readText(Charsets.UTF_8)
        assertTrue(winSgwRs.contains("fetch_platforms") && winSgwRs.contains("fetch_games"))
    }

    @Test
    fun rule26_shaderCatalogDeduplicatedAndSingleRowSelectionIsExact() {
        val root = resolveRepoRoot()
        for (rel in listOf("app/src/main/assets/shaders/shaders_catalog.json", "windows/assets/shaders/shaders_catalog.json")) {
            val arr = Json.parseToJsonElement(File(root, rel).readText(Charsets.UTF_8)).jsonArray
            val ids = HashSet<String>()
            val paths = HashSet<String>()
            for (el in arr) {
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.content ?: ""
                val path = (obj["presetPath"]?.jsonPrimitive?.content ?: "").lowercase()
                assertTrue("Duplicate catalog id $id in $rel", ids.add(id))
                assertTrue("Duplicate catalog presetPath $path in $rel", paths.add(path))
            }
            assertFalse(ids.contains("dot_glsl"))
            assertFalse(ids.contains("ds_builtin_lcd"))
            assertFalse(ids.contains("storm_lcd3x_sharp"))
            assertFalse(ids.contains("ds_builtin_hq4x"))
            assertFalse(ids.contains("storm_fsr31_super_quality"))
        }

        val dupPresets = listOf(
            RetroArchShaderPreset("dot_matrix_slang", "Dot Matrix", "", "/shaders/handheld/dot.slangp", isBuiltIn = true),
            RetroArchShaderPreset("dot_glsl_dup", "Dot Matrix (dot.glsl)", "", "/shaders/dot.slangp", isBuiltIn = true),
            RetroArchShaderPreset("ra_lcd3x", "LCD3x", "", "/shaders/handheld/lcd3x.slangp", isBuiltIn = true),
            RetroArchShaderPreset("storm_lcd3x_sharp", "LCD3x Sharp", "", "/shaders/lcd3x-sharp.slangp", isBuiltIn = true),
            RetroArchShaderPreset("ra_hq2x", "hq2x", "", "/shaders/edge-smoothing/hqx/hq2x.slangp", isBuiltIn = true),
            RetroArchShaderPreset("ds_builtin_hq4x", "hq4x", "", "/shaders/edge-smoothing/hqx/hq2x.slangp", isBuiltIn = true),
            RetroArchShaderPreset("storm_fsr3", "FSR 3", "", "/shaders/fsr3-temporal-rcas.slangp", isBuiltIn = true),
            RetroArchShaderPreset("storm_fsr31", "FSR 3.1", "", "/shaders/fsr31-super-quality.slangp", isBuiltIn = true),
        )
        val dedupedPresets = ShaderRepository.deduplicatePresets(dupPresets)
        assertEquals(4, dedupedPresets.size)

        val galleryItems = deduplicateGalleryItems(
            listOf(
                StormShaderGalleryItem("builtin_filter_0", "Nearest", "pixel", 0, null, isBuiltin = true),
                StormShaderGalleryItem("builtin_filter_5", "CRT Scanlines", "crt", 5, null, isBuiltin = true),
                StormShaderGalleryItem("ra_crt_lottes", "CRT Lottes", "crt", null, "/shaders/crt/crt-lottes.slangp"),
                StormShaderGalleryItem("crt_lottes_root_alias", "CRT Lottes", "crt", null, "/shaders/crt-lottes.slangp"),
                StormShaderGalleryItem("ra_dot", "Dot Matrix", "handheld", null, "/shaders/handheld/dot.slangp"),
            )
        )
        assertEquals(4, galleryItems.size)

        val selected = findInitialSelectedItem(
            items = galleryItems,
            builtInFilter = 5,
            presetPath = "\\shaders\\crt\\crt-lottes.slangp",
        )
        assertNotNull(selected)
        assertEquals("ra_crt_lottes", selected?.id)
        assertEquals(1, galleryItems.count { it.id == selected?.id })

        val missingPathSelection = findInitialSelectedItem(
            items = galleryItems,
            builtInFilter = 5,
            presetPath = "/shaders/nonexistent.slangp",
        )
        assertNull(missingPathSelection)
    }

    @Test
    fun rule27_unifiedSpeedHotkeyGesturesAndExclusivityHold() {
        assertEquals(260L, SPEED_HOTKEY_HOLD_THRESHOLD_MS)
        assertEquals(450L, SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS)
        assertEquals(listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f, 5.0f, 6.0f, 16.0f), STORM_FF_SPEED_PRESETS)
        assertEquals(listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f), STORM_RW_SPEED_PRESETS)

        for (kind in listOf(SpeedHotkeyKind.FAST_FORWARD, SpeedHotkeyKind.REWIND)) {
            val sm = SpeedHotkeyGestureStateMachine(kind)
            var active = false

            // 1. Single short tap (< 260ms) -> Toggle ON
            val d1 = sm.onPointerDown(1000L, active)
            assertFalse(d1.openedWheel)
            val u1 = sm.onPointerUp(1120L, active)
            assertEquals(SpeedHotkeyUpAction.TOGGLE, u1.action)
            active = u1.nextActive!!
            assertTrue(active)

            // Second tap after > 280ms -> Toggle OFF
            val d2 = sm.onPointerDown(1700L, active)
            assertFalse(d2.openedWheel)
            val u2 = sm.onPointerUp(1780L, active)
            assertEquals(SpeedHotkeyUpAction.TOGGLE, u2.action)
            active = u2.nextActive!!
            assertFalse(active)

            // 2. Press-and-hold (>= 260ms) -> Momentary ON while held, OFF on release, NO radial wheel
            val dHold = sm.onPointerDown(2350L, active)
            assertFalse(dHold.openedWheel)
            assertTrue(sm.onHoldThresholdReached(2610L))
            active = true
            val uHold = sm.onPointerUp(2850L, active)
            assertEquals(SpeedHotkeyUpAction.MOMENTARY_OFF, uHold.action)
            assertEquals(false, uHold.nextActive)
            active = false

            // 3. Fast Double-Tap (<= 280ms) -> restores pre-tap state cleanly and opens wheel
            val preTapState = true
            active = preTapState
            sm.onPointerDown(3000L, active)
            val tap1Up = sm.onPointerUp(3080L, active)
            assertEquals(SpeedHotkeyUpAction.TOGGLE, tap1Up.action)
            active = tap1Up.nextActive!!
            assertFalse(active) // temporarily toggled on tap 1

            val tap2Down = sm.onPointerDown(3250L, active)
            assertTrue(tap2Down.openedWheel)
            assertEquals(preTapState, tap2Down.restoredActive)
            val tap2Up = sm.onPointerUp(3320L, tap2Down.restoredActive!!)
            assertEquals(SpeedHotkeyUpAction.FINISH_WHEEL_DRAG, tap2Up.action)
        }

        // Mutual exclusivity + auto-disable invariants
        val coord = SpeedHotkeyCoordinator()
        coord.setFastForward(true)
        assertTrue(coord.fastForwardActive)
        assertFalse(coord.rewindActive)

        assertTrue(coord.setRewind(true, canActivateRewind = true))
        assertTrue(coord.rewindActive)
        assertFalse(coord.fastForwardActive)

        coord.setFastForward(true)
        assertTrue(coord.fastForwardActive)
        assertFalse(coord.rewindActive)

        coord.setRewind(true, canActivateRewind = true)
        coord.onRewindBufferEmptied()
        assertFalse(coord.rewindActive)

        coord.setRewind(true, canActivateRewind = true)
        coord.onPausedChanged(true)
        assertFalse(coord.rewindActive)
    }
}
