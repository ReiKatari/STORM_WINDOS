package com.stormwindos.emulator

import androidx.compose.ui.geometry.Rect
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.emulator.bezel.BezelLayoutMath
import com.stormwindos.emulator.ui.emulator.overlay.CustomWidgetShape
import com.stormwindos.emulator.ui.emulator.overlay.CustomWidgetType
import com.stormwindos.emulator.ui.emulator.overlay.GameControlCatalog
import com.stormwindos.emulator.ui.emulator.overlay.clampWidgetTopLeftPx
import com.stormwindos.emulator.ui.emulator.overlay.clampWidgetTopLeftWithInsetsPx
import com.stormwindos.emulator.ui.emulator.overlay.computeMouseControlsBarTopLeftPx
import com.stormwindos.emulator.ui.emulator.overlay.computeWindosPortraitDockRect
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConsoleSkinsAndLayoutTest {

    private data class NamedRect(val name: String, val rect: Rect)

    private fun overlaps(a: Rect, b: Rect, eps: Float = 0.5f): Boolean =
        a.left + eps < b.right && b.left + eps < a.right &&
            a.top + eps < b.bottom && b.top + eps < a.bottom

    private fun checkBoundsAndOverlaps(
        label: String,
        items: List<NamedRect>,
        containerW: Float,
        containerH: Float,
    ) {
        for (item in items) {
            val r = item.rect
            assertTrue(
                "$label: ${item.name} out of bounds $r in ${containerW}x$containerH",
                r.left >= -0.01f && r.top >= -0.01f && r.right <= containerW + 0.01f && r.bottom <= containerH + 0.01f,
            )
        }
        for (i in items.indices) {
            for (j in i + 1 until items.size) {
                val a = items[i]
                val b = items[j]
                assertTrue(
                    "$label: overlap between ${a.name} (${a.rect}) and ${b.name} (${b.rect})",
                    !overlaps(a.rect, b.rect),
                )
            }
        }
    }

    @Test
    fun all10PlatformsHaveAtLeast10Unique3dSkinsOnAndroidAndWindows() {
        assertEquals(10, ConsoleSystem.entries.size)
        for (sys in ConsoleSystem.entries) {
            val dedicated = WindosSkinId.entries.filter { it.system == sys }
            assertTrue(
                "Android ${sys.fullName} must have >= 10 unique 3D skins, found ${dedicated.size}",
                dedicated.size >= 10,
            )
            val pickerList = WindosSkinId.skinsForSystem(sys)
            assertEquals(WindosSkinId.NONE, pickerList.first())
            assertTrue(pickerList.size - 1 >= 10)
            assertEquals(dedicated.size, dedicated.map { it.key }.toSet().size)
            assertEquals(dedicated.size, dedicated.map { it.displayTitle }.toSet().size)
        }

        // Verify Windows WindosConsoleSkinRenderer.cs also assigns >= 10 skins to every WindosPlatform
        val repoRoot = generateSequence(File(System.getProperty("user.dir") ?: ".")) { it.parentFile }
            .firstOrNull { File(it, "windows/src/StormWindos.UI/Views/Emulation/WindosConsoleSkinRenderer.cs").isFile }
        if (repoRoot != null) {
            val rendererSrc = File(repoRoot, "windows/src/StormWindos.UI/Views/Emulation/WindosConsoleSkinRenderer.cs").readText()
            val expectedWinPlatforms = listOf(
                "WindosPlatform.MsDos",
                "WindosPlatform.IbmPcJr",
                "WindosPlatform.TandyVis",
                "WindosPlatform.Msx",
                "WindosPlatform.Msx2",
                "WindosPlatform.Msx2Plus",
                "WindosPlatform.MsxTurboR",
                "WindosPlatform.SpectraVideoSv318",
                "WindosPlatform.Windows3x",
                "WindosPlatform.Windows9x",
            )
            val block = rendererSrc.substringAfter("GetPlatform(WindosHardwareSkin").substringBefore("GetSkinsForPlatform")
            val arms = block.split("=>").dropLast(1)
            for (wp in expectedWinPlatforms) {
                val matchingArm = arms.firstOrNull { arm ->
                    val afterArrow = block.substringAfter(arm + "=>").trimStart()
                    afterArrow.startsWith(wp)
                }
                val enumCount = if (matchingArm != null) {
                    Regex("""WindosHardwareSkin\.[A-Za-z0-9_]+""").findAll(matchingArm).count()
                } else {
                    0
                }
                assertTrue(
                    "Windows $wp must have >= 10 unique 3D skins, found $enumCount",
                    enumCount >= 10,
                )
            }
        }
    }

    @Test
    fun portrait1080x2400HasZeroOverlapsAndZeroOutOfBoundsForAll10Platforms() {
        val maxW = 1080f
        val maxH = 2400f
        val density = 3.0f
        val sideM = 10f * density
        val topM = 48f * density
        val bottomM = 54f * density

        for (sys in ConsoleSystem.entries) {
            val profile = WindosPrefs.defaultOverlayFor(sys)
            val layout = profile.portraitLayout
            val items = mutableListOf<NamedRect>()

            val dPx = 132f * profile.overlayScale * layout.dpadPos.scale.coerceIn(0.6f, 1.6f) * density
            val (dx, dy) = clampWidgetTopLeftWithInsetsPx(layout.dpadPos.xFraction, layout.dpadPos.yFraction, dPx, dPx, maxW, maxH, sideM, sideM, topM, bottomM)
            items.add(NamedRect("dpad", Rect(dx, dy, dx + dPx, dy + dPx)))

            val cPx = 152f * profile.overlayScale * layout.abxyPos.scale.coerceIn(0.6f, 1.6f) * density
            val (ax, ay) = clampWidgetTopLeftWithInsetsPx(layout.abxyPos.xFraction, layout.abxyPos.yFraction, cPx, cPx, maxW, maxH, sideM, sideM, topM, bottomM)
            items.add(NamedRect("abxy", Rect(ax, ay, ax + cPx, ay + cPx)))

            val sW = 62f * profile.overlayScale * layout.selectPos.scale.coerceIn(0.6f, 1.6f) * density
            val sH = 26f * profile.overlayScale * layout.selectPos.scale.coerceIn(0.6f, 1.6f) * density
            val (sx, sy) = clampWidgetTopLeftWithInsetsPx(layout.selectPos.xFraction, layout.selectPos.yFraction, sW, sH, maxW, maxH, sideM, sideM, topM, bottomM)
            items.add(NamedRect("select", Rect(sx, sy, sx + sW, sy + sH)))

            val stW = 62f * profile.overlayScale * layout.startPos.scale.coerceIn(0.6f, 1.6f) * density
            val stH = 26f * profile.overlayScale * layout.startPos.scale.coerceIn(0.6f, 1.6f) * density
            val (stx, sty) = clampWidgetTopLeftWithInsetsPx(layout.startPos.xFraction, layout.startPos.yFraction, stW, stH, maxW, maxH, sideM, sideM, topM, bottomM)
            items.add(NamedRect("start", Rect(stx, sty, stx + stW, sty + stH)))

            items.add(NamedRect("quickKeys", Rect(sideM, maxH - 46f * density, maxW - sideM, maxH - 12f * density)))

            val controlsTop = minOf(dy, ay)
            val screenRect = BezelLayoutMath.computeSafeViewportRect(
                containerW = maxW,
                containerH = maxH,
                cfg = profile.portraitScreen,
                nativeW = 640,
                nativeH = 480,
                safeLeftPx = 0f,
                safeTopPx = 0f,
                safeRightPx = 0f,
                safeBottomPx = 0f,
                controlsVisible = true,
                hotkeysVisible = true,
                topBarReservePx = 0f,
                bottomHotkeysReservePx = 44f * density,
                leftControlReservePx = 0f,
                rightControlReservePx = 0f,
                portraitControlsTopPx = controlsTop - 54f * density,
            )
            items.add(NamedRect("screenRect", screenRect))

            val portraitDock = computeWindosPortraitDockRect(
                screenRect = screenRect,
                portraitControlsTopPx = controlsTop,
                containerW = maxW,
                containerH = maxH,
                safeLeftPx = 0f,
                safeTopPx = 0f,
                safeRightPx = 0f,
                dockHeightPx = 46f * density,
                densityPx = density,
            )
            assertTrue("Portrait dock must be strictly below screenRect.bottom", portraitDock.top >= screenRect.bottom)
            items.add(NamedRect("portraitDockBar", portraitDock))

            val barW = 196f * density
            val barH = 36f * density
            val (bx, by) = computeMouseControlsBarTopLeftPx(
                containerW = maxW,
                containerH = maxH,
                isLandscape = false,
                screenRect = screenRect.copy(bottom = portraitDock.bottom + 4f * density),
                barWidthPx = barW,
                barHeightPx = barH,
                leftSafePx = sideM,
                topSafePx = maxOf(topM, portraitDock.bottom + 4f * density),
                rightSafePx = sideM,
                bottomSafePx = bottomM,
                controlsTopPx = controlsTop,
            )
            items.add(NamedRect("mouseBar", Rect(bx, by, bx + barW, by + barH)))

            checkBoundsAndOverlaps("Portrait ${sys.name}", items, maxW, maxH)
        }
    }

    @Test
    fun landscape2400x1080HasZeroOverlapsAndZeroOutOfBoundsForAll10Platforms() {
        val maxW = 2400f
        val maxH = 1080f
        val density = 3.0f
        val sideM = 10f * density
        val topM = 52f * density
        val bottomWingM = 16f * density

        for (sys in ConsoleSystem.entries) {
            val profile = WindosPrefs.defaultOverlayFor(sys)
            val layout = profile.landscapeLayout
            val items = mutableListOf<NamedRect>()

            val dPx = 132f * profile.overlayScale * layout.dpadPos.scale.coerceIn(0.6f, 1.6f) * density
            val (dx, dy) = clampWidgetTopLeftWithInsetsPx(layout.dpadPos.xFraction, layout.dpadPos.yFraction, dPx, dPx, maxW, maxH, sideM, sideM, topM, bottomWingM)
            items.add(NamedRect("dpad", Rect(dx, dy, dx + dPx, dy + dPx)))

            val cPx = 152f * profile.overlayScale * layout.abxyPos.scale.coerceIn(0.6f, 1.6f) * density
            val (ax, ay) = clampWidgetTopLeftWithInsetsPx(layout.abxyPos.xFraction, layout.abxyPos.yFraction, cPx, cPx, maxW, maxH, sideM, sideM, topM, bottomWingM)
            items.add(NamedRect("abxy", Rect(ax, ay, ax + cPx, ay + cPx)))

            val sW = 62f * profile.overlayScale * layout.selectPos.scale.coerceIn(0.6f, 1.6f) * density
            val sH = 26f * profile.overlayScale * layout.selectPos.scale.coerceIn(0.6f, 1.6f) * density
            val (sx, sy) = clampWidgetTopLeftWithInsetsPx(layout.selectPos.xFraction, layout.selectPos.yFraction, sW, sH, maxW, maxH, sideM, sideM, topM, bottomWingM)
            items.add(NamedRect("select", Rect(sx, sy, sx + sW, sy + sH)))

            val stW = 62f * profile.overlayScale * layout.startPos.scale.coerceIn(0.6f, 1.6f) * density
            val stH = 26f * profile.overlayScale * layout.startPos.scale.coerceIn(0.6f, 1.6f) * density
            val (stx, sty) = clampWidgetTopLeftWithInsetsPx(layout.startPos.xFraction, layout.startPos.yFraction, stW, stH, maxW, maxH, sideM, sideM, topM, bottomWingM)
            items.add(NamedRect("start", Rect(stx, sty, stx + stW, sty + stH)))

            val topBarRect = Rect(0f, 0f, maxW, 50f * density)
            val quickKeysRect = Rect(maxW * 0.5f - 190f * density, maxH - 44f * density, maxW * 0.5f + 190f * density, maxH - 12f * density)

            val leftReserve = maxOf(dx + dPx, sx + sW) + 10f * density
            val rightReserve = (maxW - minOf(ax, stx)) + 10f * density
            val screenRect = BezelLayoutMath.computeSafeViewportRect(
                containerW = maxW,
                containerH = maxH,
                cfg = profile.landscapeScreen,
                nativeW = 640,
                nativeH = 480,
                safeLeftPx = 0f,
                safeTopPx = 0f,
                safeRightPx = 0f,
                safeBottomPx = 0f,
                controlsVisible = true,
                hotkeysVisible = true,
                topBarReservePx = 50f * density,
                bottomHotkeysReservePx = 44f * density,
                leftControlReservePx = leftReserve,
                rightControlReservePx = rightReserve,
                portraitControlsTopPx = maxH,
            )
            items.add(NamedRect("screenRect", screenRect))

            val barW = 148f * density
            val barH = 36f * density
            val (bx, by) = computeMouseControlsBarTopLeftPx(
                containerW = maxW,
                containerH = maxH,
                isLandscape = true,
                screenRect = screenRect,
                barWidthPx = barW,
                barHeightPx = barH,
                leftSafePx = sideM,
                topSafePx = topM,
                rightSafePx = sideM,
                bottomSafePx = bottomWingM,
                controlsTopPx = dy,
            )
            items.add(NamedRect("mouseBar", Rect(bx, by, bx + barW, by + barH)))

            checkBoundsAndOverlaps("Landscape ${sys.name}", items, maxW, maxH)
            assertTrue("Landscape ${sys.name}: viewport height ${screenRect.height} must be >= 80% of $maxH", screenRect.height >= maxH * 0.80f && screenRect.height <= maxH + 1f)
            val dpadRect = items.first { it.name == "dpad" }.rect
            val abxyRect = items.first { it.name == "abxy" }.rect
            assertTrue("Landscape ${sys.name}: dpad right ${dpadRect.right} > 475", dpadRect.right <= 475f)
            assertTrue("Landscape ${sys.name}: abxy left ${abxyRect.left} < 1925", abxyRect.left >= 1925f)
            val hudItems = items.filter { it.name != "screenRect" } + listOf(NamedRect("topBar", topBarRect), NamedRect("quickKeys", quickKeysRect))
            checkBoundsAndOverlaps("Landscape HUD ${sys.name}", hudItems, maxW, maxH)
        }
    }

    @Test
    fun editModeSeededCustomProfilePreservesActiveSticksAndButtonsWithoutOverlap() {
        val density = 3.0f
        for (sys in ConsoleSystem.entries) {
            val sysProf = WindosPrefs.defaultOverlayFor(sys)
            val custom = GameControlCatalog.createProfileFromSystemOverlay(
                system = sys,
                sysProfile = sysProf,
                id = "seed_${sys.name}",
                name = sys.fullName,
                boundGameKey = "game_${sys.name}",
            )
            assertTrue("${sys.name} portrait seeded widgets non-empty", custom.widgetsPortrait.any { it.type == CustomWidgetType.DPAD })
            assertTrue("${sys.name} landscape seeded widgets non-empty", custom.widgetsLandscape.any { it.type == CustomWidgetType.DPAD })

            for ((isLand, w, h) in listOf(Triple(false, 1080f, 2400f), Triple(true, 2400f, 1080f))) {
                val list = if (isLand) custom.widgetsLandscape else custom.widgetsPortrait
                val rects = list.map { widget ->
                    val wDp = when {
                        widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK -> widget.sizeDp.coerceIn(96f, 188f)
                        widget.shape == CustomWidgetShape.PILL -> (widget.sizeDp * 1.42f).coerceIn(58f, 152f)
                        else -> widget.sizeDp.coerceIn(38f, 116f)
                    }
                    val hDp = when {
                        widget.type == CustomWidgetType.DPAD || widget.type == CustomWidgetType.RIGHT_STICK -> widget.sizeDp.coerceIn(96f, 188f)
                        widget.shape == CustomWidgetShape.PILL -> (widget.sizeDp * 0.78f).coerceIn(36f, 84f)
                        else -> widget.sizeDp.coerceIn(38f, 116f)
                    }
                    val wPx = wDp * density
                    val hPx = hDp * density
                    val (tlX, tlY) = clampWidgetTopLeftPx(
                        centerXFraction = widget.xFraction,
                        centerYFraction = widget.yFraction,
                        widgetWidthPx = wPx,
                        widgetHeightPx = hPx,
                        containerW = w,
                        containerH = h,
                        sideMarginPx = 10f * density,
                        topMarginPx = 62f * density,
                        bottomMarginPx = 14f * density,
                    )
                    NamedRect(widget.id, Rect(tlX, tlY, tlX + wPx, tlY + hPx))
                }
                checkBoundsAndOverlaps("CustomSeed ${sys.name} land=$isLand", rects, w, h)
            }
        }
    }
}
