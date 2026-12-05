package com.stormwindos.emulator

import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.sgw.SgwApiClient
import com.stormwindos.emulator.sgw.SgwPlatform
import com.stormwindos.emulator.ui.emulator.overlay.CustomControlIcon
import com.stormwindos.emulator.ui.emulator.overlay.CustomOverlayWidget
import com.stormwindos.emulator.ui.emulator.overlay.CustomWidgetShape
import com.stormwindos.emulator.ui.emulator.overlay.CustomWidgetType
import com.stormwindos.emulator.ui.emulator.overlay.GameControlCatalog
import com.stormwindos.emulator.ui.emulator.overlay.GameControlProfile
import com.stormwindos.emulator.ui.emulator.overlay.GameProfileTemplateId
import com.stormwindos.emulator.ui.emulator.overlay.clampEditorCenterPx
import com.stormwindos.emulator.ui.emulator.overlay.clampWidgetCenterFraction
import com.stormwindos.emulator.ui.emulator.overlay.clampWidgetTopLeftPx
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameControlProfileTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun profileSerializationRoundTripPreservesWidgetsAndLabels() {
        val original = GameControlProfile(
            id = "prof_test_1",
            name = "Buck Rogers RPG",
            templateKey = "RPG_CLASSIC",
            boundGameKeys = listOf("dos_buck_rogers"),
            showLabels = false,
            opacity = 0.78f,
            widgetsPortrait = listOf(
                CustomOverlayWidget(
                    id = "w1",
                    type = CustomWidgetType.KEY_COMBO,
                    label = "Quick Save",
                    showLabel = true,
                    icon = CustomControlIcon.SAVE,
                    showIcon = true,
                    xFraction = 0.75f,
                    yFraction = 0.65f,
                    sizeDp = 58f,
                    shape = CustomWidgetShape.ROUNDED,
                    accentHex = 0xFF22C55E,
                    comboKeys = listOf(306, 's'.code),
                    toggleMode = true,
                ),
            ),
            widgetsLandscape = emptyList(),
            updatedAtMs = 123456L,
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<GameControlProfile>(encoded)
        assertEquals(original, decoded)
        assertEquals(true, decoded.widgetsPortrait.first().showLabel)
        assertEquals(false, decoded.showLabels)
        assertEquals(CustomControlIcon.SAVE, decoded.widgetsPortrait.first().icon)
    }

    @Test
    fun clampingPreventsRightAndBottomEdgeClipping() {
        val maxW = 1080f
        val maxH = 2400f
        val widgetW = 152f * 3f
        val widgetH = 152f * 3f
        val side = 36f
        val top = 192f
        val bottom = 204f

        val (tlX, tlY) = clampWidgetTopLeftPx(
            centerXFraction = 0.99f,
            centerYFraction = 0.99f,
            widgetWidthPx = widgetW,
            widgetHeightPx = widgetH,
            containerW = maxW,
            containerH = maxH,
            sideMarginPx = side,
            topMarginPx = top,
            bottomMarginPx = bottom,
        )
        assertTrue("Right edge must stay inside safe margin", tlX + widgetW <= maxW - side + 0.01f)
        assertTrue("Bottom edge must stay inside safe margin", tlY + widgetH <= maxH - bottom + 0.01f)
        assertTrue("Left edge must stay inside safe margin", tlX >= side - 0.01f)
        assertTrue("Top edge must stay inside safe margin", tlY >= top - 0.01f)

        val (cx, cy) = clampWidgetCenterFraction(0.0f, 0.0f, widgetW, widgetH, maxW, maxH, side, top, bottom)
        val (checkX, checkY) = clampWidgetTopLeftPx(cx, cy, widgetW, widgetH, maxW, maxH, side, top, bottom)
        assertTrue(checkX >= side - 0.01f)
        assertTrue(checkY >= top - 0.01f)
    }

    @Test
    fun allBuiltInTemplatesProduceValidInBoundsWidgets() {
        for (tpl in GameProfileTemplateId.entries) {
            val prof = GameControlCatalog.createTemplateProfile(tpl, "id_${tpl.key}", tpl.key, "test_game")
            assertTrue("${tpl.key} portrait must not be empty", prof.widgetsPortrait.isNotEmpty())
            assertTrue("${tpl.key} landscape must not be empty", prof.widgetsLandscape.isNotEmpty())
            for (w in prof.widgetsPortrait + prof.widgetsLandscape) {
                assertTrue(w.xFraction in 0.05f..0.95f)
                assertTrue(w.yFraction in 0.15f..0.95f)
            }
        }
    }

    @Test
    fun sgwCoverUrlEncoderEncodesSpacesWithoutDoubleEncoding() {
        val raw = "https://stormgamesworld.ru/images/COVERS/PERSONAL COMPUTERS/Microsoft MS-DOS/Armor Alley.webp"
        val encoded = SgwApiClient.encodeUrlPathSegments(raw)
        assertEquals(
            "https://stormgamesworld.ru/images/COVERS/PERSONAL%20COMPUTERS/Microsoft%20MS-DOS/Armor%20Alley.webp",
            encoded,
        )
        assertEquals(encoded, SgwApiClient.encodeUrlPathSegments(encoded))
    }

    @Test
    fun all21PlatformsHaveFullOfficialNamesWithoutAbbreviations() {
        assertEquals(21, ConsoleSystem.entries.size)
        assertEquals(21, SgwPlatform.entries.size)

        val expectedFull = setOf(
            "Microsoft MS-DOS",
            "Microsoft MSX",
            "Microsoft MSX2",
            "Microsoft MSX2+",
            "Microsoft MSX Turbo R",
            "Microsoft Windows 3x",
            "Microsoft Windows 9x",
            "Microsoft Windows NT",
            "Microsoft Windows 2000",
            "Microsoft Windows XP",
            "IBM PC",
            "IBM PCjr",
            "IBM OS-2",
            "Tandy Memorex VIS",
            "Forte VFX1",
            "Искра-1030",
            "Поиск",
            "Электроника МС 1502",
            "Daewoo Zemmix",
            "SpectraVideo SV-318",
            "SpectraVideo SV-328",
        )
        assertEquals(expectedFull, ConsoleSystem.entries.map { it.fullName }.toSet())
        assertEquals(expectedFull, ConsoleSystem.entries.map { it.label }.toSet())
        assertEquals(expectedFull, SgwPlatform.entries.map { it.label }.toSet())
        for (sys in ConsoleSystem.entries) {
            assertFalse(sys.fullName.contains("Win "))
            assertFalse(sys.fullName.contains('\u2014'))
            assertFalse(sys.fullName.contains('\u2013'))
        }
    }

    @Test
    fun chassis3dIsDisabledByDefaultAndLayoutEditorCenterClampsSafely() {
        assertFalse(WindosPrefs.enable3dChassisState.value)

        val itemSize = 288f
        val containerSize = 900f
        val margin = 18f
        val low = clampEditorCenterPx(centerPx = -50f, itemSizePx = itemSize, containerSizePx = containerSize, marginPx = margin)
        val high = clampEditorCenterPx(centerPx = 1200f, itemSizePx = itemSize, containerSizePx = containerSize, marginPx = margin)
        assertTrue(low - itemSize / 2f >= margin - 0.01f)
        assertTrue(high + itemSize / 2f <= containerSize - margin + 0.01f)
    }

    @Test
    fun magicDosBoxUpgradeProvides72IconsAndGamepadHotkeysDefaultTrue() {
        assertEquals(72, com.stormwindos.emulator.ui.emulator.overlay.ALL_WINDOS_MAGIC_ICONS.size)
        assertEquals(72, com.stormwindos.emulator.ui.emulator.overlay.ALL_WINDOS_MAGIC_ICONS.map { it.id }.toSet().size)
        assertTrue(WindosPrefs.keepHotkeysOnGamepadState.value)
        assertTrue(CustomWidgetShape.DIAMOND in CustomWidgetShape.entries)
        assertTrue(CustomWidgetShape.HEXAGON in CustomWidgetShape.entries)
        assertTrue(CustomWidgetType.FAST_FORWARD in CustomWidgetType.entries)
    }
}
