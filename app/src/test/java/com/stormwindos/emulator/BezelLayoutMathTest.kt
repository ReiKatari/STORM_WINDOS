package com.stormwindos.emulator

import com.stormwindos.emulator.ui.emulator.bezel.BezelAdaptMode
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.bezel.NormalizedRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BezelLayoutMathTest {

    @Test
    fun `detects transparent display cutout from bezel alpha mask`() {
        val w = 100
        val h = 100
        val px = IntArray(w * h) { 0xFF222222.toInt() }
        for (y in 10 until 90) {
            for (x in 15 until 85) {
                px[y * w + x] = 0x00000000
            }
        }
        val cut = BezelLayoutMath.detectCutoutFromAlpha(px, w, h)
        assertEquals(0.15f, cut.left, 0.02f)
        assertEquals(0.10f, cut.top, 0.02f)
        assertEquals(0.85f, cut.right, 0.02f)
        assertEquals(0.90f, cut.bottom, 0.02f)
    }

    @Test
    fun `landscape ultrawide fits bezel with side pillars and places viewport strictly inside cutout`() {
        val plan = BezelLayoutMath.computePlan(
            containerW = 2400f,
            containerH = 1080f,
            imgW = 1280,
            imgH = 720,
            cutout = NormalizedRect(0.125f, 0.0f, 0.875f, 1.0f),
            hasDedicatedPortrait = false,
            portraitAutoAdapt = true,
            showVirtualControls = true,
            nativeW = 640,
            nativeH = 480,
            aspectMode = 0,
        )
        assertEquals(BezelAdaptMode.LANDSCAPE_FIT, plan.mode)
        assertNotNull(plan.leftStripDst)
        assertNotNull(plan.rightStripDst)
        assertTrue(plan.viewportRect.left >= plan.bezelDrawRect.left)
        assertTrue(plan.viewportRect.right <= plan.bezelDrawRect.right)
        assertEquals(4f / 3f, plan.viewportRect.width / plan.viewportRect.height, 0.02f)
    }

    @Test
    fun `portrait auto-adapts 16_9 bezel into side strips above virtual controls without squishing`() {
        val plan = BezelLayoutMath.computePlan(
            containerW = 1080f,
            containerH = 2400f,
            imgW = 1280,
            imgH = 720,
            cutout = NormalizedRect(0.125f, 0.0f, 0.875f, 1.0f),
            hasDedicatedPortrait = false,
            portraitAutoAdapt = true,
            showVirtualControls = true,
            nativeW = 640,
            nativeH = 480,
            aspectMode = 0,
        )
        assertEquals(BezelAdaptMode.PORTRAIT_AUTO_SPLIT, plan.mode)
        assertNotNull(plan.leftStripDst)
        assertNotNull(plan.rightStripDst)
        assertTrue(plan.viewportRect.top >= 2400f * 0.06f)
        assertTrue(plan.viewportRect.bottom <= 2400f * 0.56f)
        assertEquals(4f / 3f, plan.viewportRect.width / plan.viewportRect.height, 0.02f)
    }

    @Test
    fun `portrait dedicated vertical bezel aligns viewport into dedicated cutout`() {
        val plan = BezelLayoutMath.computePlan(
            containerW = 1080f,
            containerH = 2400f,
            imgW = 720,
            imgH = 1280,
            cutout = NormalizedRect(0.10f, 0.40f, 0.90f, 0.78f),
            hasDedicatedPortrait = true,
            portraitAutoAdapt = true,
            showVirtualControls = true,
            nativeW = 640,
            nativeH = 480,
            aspectMode = 0,
        )
        assertEquals(BezelAdaptMode.PORTRAIT_DEDICATED, plan.mode)
        assertTrue(plan.viewportRect.top >= plan.bezelDrawRect.top + plan.bezelDrawRect.height * 0.38f)
        assertTrue(plan.viewportRect.bottom <= plan.bezelDrawRect.top + plan.bezelDrawRect.height * 0.80f)
    }
}
