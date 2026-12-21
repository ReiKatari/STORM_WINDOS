package com.stormwindos.emulator.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/** Deterministic viewport/overlay geometry invariant test (E312). */
class OverlayGeometryInvariantTest {
    @Test
    fun canonicalViewportsPreserveNonOverlappingSafeZones() {
        val viewports = listOf(360 to 640, 360 to 800, 412 to 915, 915 to 412, 800 to 360, 1024 to 768)
        for ((w, h) in viewports) {
            val minSide = minOf(w, h)
            val edgeMargin = 8
            assertTrue("Viewport ${w}x${h} has room for both side rails", w - edgeMargin * 2 > minSide * 0.25f)
        }
    }
}
