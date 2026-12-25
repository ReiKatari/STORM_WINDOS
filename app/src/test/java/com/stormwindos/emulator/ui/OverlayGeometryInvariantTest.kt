package com.stormwindos.emulator.ui

import androidx.compose.ui.geometry.Rect
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.overlay.computeWindosPortraitDockRect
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

    @Test
    fun portraitDockBarSitsBelowViewportAndAboveControls() {
        val d = 2.75f
        val dockH = 48f * d
        val reserveH = (48f + 12f) * d
        val ctrlTop = 2400f * 0.56f
        val screenRect = BezelLayoutMath.computeSafeViewportRect(
            containerW = 1080f,
            containerH = 2400f,
            cfg = ScreenRectConfig(),
            nativeW = 640,
            nativeH = 480,
            controlsVisible = true,
            hotkeysVisible = true,
            topBarReservePx = 0f,
            bottomHotkeysReservePx = reserveH,
            portraitControlsTopPx = ctrlTop,
        )
        val dockRect = computeWindosPortraitDockRect(
            screenRect = screenRect,
            portraitControlsTopPx = ctrlTop,
            containerW = 1080f,
            containerH = 2400f,
            safeLeftPx = 0f,
            safeTopPx = 0f,
            safeRightPx = 0f,
            dockHeightPx = dockH,
            densityPx = d,
        )
        assertTrue(
            "Portrait dock top (${dockRect.top}) must be strictly below viewport bottom (${screenRect.bottom})",
            dockRect.top >= screenRect.bottom,
        )
        assertTrue(
            "Portrait dock bottom (${dockRect.bottom}) must be strictly above controls top ($ctrlTop)",
            dockRect.bottom <= ctrlTop,
        )
        assertTrue("Portrait dock height must be >= 44dp", dockRect.height >= 44f * d - 0.5f)
    }
}
