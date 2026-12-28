package com.stormwindos.emulator.ui

import com.stormwindos.emulator.model.SystemOverlayProfile
import com.stormwindos.emulator.ui.emulator.StormWindosCompressedRewindRing
import com.stormwindos.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormwindos.emulator.ui.emulator.overlay.findClosestSpeedPresetIndex
import com.stormwindos.emulator.ui.emulator.overlay.formatSpeedPresetLabel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Wave3UiAndL10nContractTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(System.getProperty("user.dir") ?: ".").canonicalFile
        repeat(6) {
            if (cur != null && File(cur, "app/build.gradle.kts").isFile) return cur!!
            cur = cur?.parentFile
        }
        return File("""F:\STORM WINDOS""")
    }

    @Test
    fun compressedRewindRingRoundtripsWithDeltaAndZlib() {
        val ring = StormWindosCompressedRewindRing(maxEntries = 12, maxTotalCompressedBytes = 1024 * 1024, keyframeInterval = 4)
        val rawSize = 16384
        val snapshots = (0 until 10).map { step ->
            ByteArray(rawSize) { idx -> ((idx / 64 + step * 3) and 0xFF).toByte() }
        }
        snapshots.forEach { snap -> assertTrue(ring.push(snap)) }
        assertEquals(10, ring.size())
        assertTrue("Compressed ring must shrink repetitive state significantly", ring.totalCompressedBytes() < rawSize * 2)

        for (step in 9 downTo 0) {
            val popped = ring.pop()
            assertNotNull(popped)
            assertArrayEquals(snapshots[step], popped)
        }
        assertNull(ring.pop())
        assertTrue(ring.isEmpty())
    }

    @Test
    fun windosSpeedPresetsScreenshotDefaultDockAndNoCyrillicInKt() {
        assertEquals(listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f, 5.0f, 6.0f, 16.0f), STORM_FF_SPEED_PRESETS)
        assertEquals("0.5x", formatSpeedPresetLabel(0.5f))
        assertEquals("MAX", formatSpeedPresetLabel(16.0f))
        assertEquals(0, findClosestSpeedPresetIndex(0.5f, STORM_FF_SPEED_PRESETS))
        assertEquals(7, findClosestSpeedPresetIndex(16.0f, STORM_FF_SPEED_PRESETS))
        assertTrue(SystemOverlayProfile().showScreenshotBtn)

        val root = resolveRepoRoot()
        val vgo = File(root, "app/src/main/java/com/stormwindos/emulator/ui/emulator/overlay/VirtualGamepadOverlay.kt").readText(Charsets.UTF_8)
        assertFalse(vgo.contains("dockHeightDp = 96.dp"))
        assertTrue(vgo.contains("dockHeightDp = 46.dp"))
        assertTrue(vgo.contains("a11y_hotkey_menu"))
        assertTrue(vgo.contains("drawBehind"))

        val custKit = File(root, "app/src/main/java/com/stormwindos/emulator/ui/emulator/overlay/OverlayCustomizationKit.kt").readText(Charsets.UTF_8)
        assertFalse(Regex("[\u0400-\u04FF]").containsMatchIn(custKit))

        val skinDialog = File(root, "app/src/main/java/com/stormwindos/emulator/ui/emulator/skin/UnifiedSkinBezelDialog.kt").readText(Charsets.UTF_8)
        assertFalse(skinDialog.contains(".horizontalScroll("))
    }
}
