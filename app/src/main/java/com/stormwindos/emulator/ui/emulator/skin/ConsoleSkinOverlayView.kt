package com.stormwindos.emulator.ui.emulator.skin

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.ScreenRectConfig

enum class WindosSkinId(
    val key: String,
    val system: ConsoleSystem?,
    val displayTitle: String,
    val bezelOuterColor: Long,
    val bezelInnerColor: Long,
    val accentColor: Long,
    val crtTintColor: Long,
    val badgeText: String,
) {
    NONE("none", null, "No Frame (Borderless)", 0xFF000000, 0xFF000000, 0xFF8B5CF6, 0x00000000, ""),

    // MS-DOS (6)
    DOS_IBM_5151("dos_ibm_5151", ConsoleSystem.MS_DOS, "IBM 5151 Green Phosphor", 0xFF2B2E28, 0xFF1A1D18, 0xFF22C55E, 0x1622C55E, "IBM PC 5151"),
    DOS_IBM_5153("dos_ibm_5153", ConsoleSystem.MS_DOS, "IBM 5153 Beige VGA", 0xFFD2CAB8, 0xFF9C9380, 0xFF0EA5E9, 0x00000000, "IBM VGA CRT"),
    DOS_COMPAQ_AMBER("dos_compaq_amber", ConsoleSystem.MS_DOS, "Compaq Amber Plasma", 0xFF3E3A33, 0xFF23201B, 0xFFF59E0B, 0x18F59E0B, "COMPAQ PORTABLE"),
    DOS_SB16_GRAPHITE("dos_sb16_graphite", ConsoleSystem.MS_DOS, "Sound Blaster 16 Graphite", 0xFF22252D, 0xFF13151B, 0xFF06B6D4, 0x00000000, "SB16 MULTIMEDIA"),
    DOS_VOODOO_OBSIDIAN("dos_voodoo_obsidian", ConsoleSystem.MS_DOS, "3dfx Voodoo Obsidian", 0xFF14151D, 0xFF0A0B10, 0xFF8B5CF6, 0x00000000, "3DFX VOODOO"),
    DOS_STORM_CYBER("dos_storm_cyber", ConsoleSystem.MS_DOS, "STORM Midnight Cyber CRT", 0xFF141026, 0xFF0B0818, 0xFF06B6D4, 0x0A06B6D4, "STORM DOS"),

    // MSX (4)
    MSX_SONY_HB75("msx_sony_hb75", ConsoleSystem.MSX, "Sony HitBit HB-75", 0xFF262932, 0xFF14171D, 0xFFEF4444, 0x00000000, "SONY HITBIT MSX"),
    MSX_PHILIPS_VG8020("msx_philips_vg8020", ConsoleSystem.MSX, "Philips VG-8020", 0xFF303238, 0xFF1A1B20, 0xFF6366F1, 0x00000000, "PHILIPS MSX"),
    MSX_YAMAHA_CX5M("msx_yamaha_cx5m", ConsoleSystem.MSX, "Yamaha CX5M Studio", 0xFF1B1C22, 0xFF101116, 0xFF10B981, 0x00000000, "YAMAHA CX5M"),
    MSX_PANASONIC_CF2700("msx_panasonic_cf2700", ConsoleSystem.MSX, "Panasonic CF-2700", 0xFF35383E, 0xFF1E2025, 0xFF38BDF8, 0x00000000, "PANASONIC MSX"),

    // MSX2 (4)
    MSX2_SONY_HBF1XD("msx2_sony_hbf1xd", ConsoleSystem.MSX2, "Sony HB-F1XD", 0xFF242731, 0xFF13151C, 0xFF8B5CF6, 0x00000000, "SONY MSX2"),
    MSX2_PHILIPS_8250("msx2_philips_8250", ConsoleSystem.MSX2, "Philips NMS 8250", 0xFF3C3B38, 0xFF22211E, 0xFFA855F7, 0x00000000, "NMS 8250 MSX2"),
    MSX2_PANASONIC_FSA1("msx2_panasonic_fsa1", ConsoleSystem.MSX2, "Panasonic FS-A1", 0xFF2B2834, 0xFF17151E, 0xFFEC4899, 0x00000000, "NATIONAL FS-A1"),
    MSX2_SANYO_WAVY23("msx2_sanyo_wavy23", ConsoleSystem.MSX2, "Sanyo Wavy 23", 0xFF31353D, 0xFF1B1E24, 0xFF22D3EE, 0x00000000, "SANYO MSX2"),

    // MSX2+ (4)
    MSX2P_PANASONIC_WX("msx2p_panasonic_wx", ConsoleSystem.MSX2_PLUS, "Panasonic FS-A1WX", 0xFF21242D, 0xFF12141B, 0xFFD946EF, 0x00000000, "FS-A1WX MSX2+"),
    MSX2P_SONY_XV("msx2p_sony_xv", ConsoleSystem.MSX2_PLUS, "Sony HB-F1XV", 0xFF1C1F28, 0xFF0E1016, 0xFFF43F5E, 0x00000000, "SONY HB-F1XV"),
    MSX2P_SANYO_70FD("msx2p_sanyo_70fd", ConsoleSystem.MSX2_PLUS, "Sanyo PHC-70FD", 0xFF2B2E36, 0xFF181A20, 0xFFA78BFA, 0x00000000, "SANYO MSX2+"),
    MSX2P_YJK_NEON("msx2p_yjk_neon", ConsoleSystem.MSX2_PLUS, "MSX2+ YJK Neon", 0xFF1A112B, 0xFF0E091A, 0xFFE879F9, 0x00000000, "V9958 YJK"),

    // MSX Turbo R (4)
    TR_PANASONIC_ST("tr_panasonic_st", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1ST", 0xFF2F333B, 0xFF1B1E24, 0xFFF59E0B, 0x00000000, "TURBO R A1ST"),
    TR_PANASONIC_GT("tr_panasonic_gt", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1GT", 0xFF191B20, 0xFF0D0E12, 0xFFFBBF24, 0x00000000, "TURBO R A1GT"),
    TR_R800_CARBON("tr_r800_carbon", ConsoleSystem.MSX_TURBO_R, "R800 Carbon Edition", 0xFF1E1F24, 0xFF111216, 0xFFFB923C, 0x00000000, "R800 28.6 MHZ"),
    TR_STORM_VIOLET("tr_storm_violet", ConsoleSystem.MSX_TURBO_R, "STORM Turbo R Violet", 0xFF1A1230, 0xFF0F0A1F, 0xFFF59E0B, 0x00000000, "STORM TURBO R"),

    // Windows 3x (4)
    WIN3X_BEIGE("win3x_beige", ConsoleSystem.WINDOWS_3X, "Windows 3.11 Beige CRT", 0xFFD6CFC0, 0xFFA8A090, 0xFF14B8A6, 0x00000000, "WINDOWS 3.11"),
    WIN3X_PROGMAN("win3x_progman", ConsoleSystem.WINDOWS_3X, "Program Manager Teal", 0xFF1D3B3F, 0xFF102528, 0xFF2DD4BF, 0x00000000, "PROGMAN 3.1"),
    WIN3X_THINKPAD("win3x_thinkpad", ConsoleSystem.WINDOWS_3X, "IBM ThinkPad 700C", 0xFF1A1C20, 0xFF0E1013, 0xFFEF4444, 0x00000000, "THINKPAD 700C"),
    WIN3X_DESKPRO("win3x_deskpro", ConsoleSystem.WINDOWS_3X, "Compaq Deskpro 486", 0xFFC5BFB0, 0xFF8E887B, 0xFF0D9488, 0x00000000, "DESKPRO 486"),

    // Windows 9x (5)
    WIN9X_WIN95_CRT("win9x_win95_crt", ConsoleSystem.WINDOWS_9X, "Windows 95 Teal CRT", 0xFF1A3A3A, 0xFF0E2323, 0xFF38BDF8, 0x00000000, "WINDOWS 95"),
    WIN9X_WIN98_SE("win9x_win98_se", ConsoleSystem.WINDOWS_9X, "Windows 98 SE Monitor", 0xFF243447, 0xFF131D29, 0xFF3B82F6, 0x00000000, "WINDOWS 98 SE"),
    WIN9X_VOODOO2("win9x_voodoo2", ConsoleSystem.WINDOWS_9X, "Pentium II Voodoo2 Rig", 0xFF181A22, 0xFF0C0D12, 0xFF60A5FA, 0x00000000, "PENTIUM II 3DFX"),
    WIN9X_TRINITRON("win9x_trinitron", ConsoleSystem.WINDOWS_9X, "Sony Trinitron FD Silver", 0xFF8E959E, 0xFF535860, 0xFF2563EB, 0x00000000, "SONY TRINITRON"),
    WIN9X_STORM_AURORA("win9x_storm_aurora", ConsoleSystem.WINDOWS_9X, "STORM Win9x Aurora Glass", 0xFF141026, 0xFF0B0818, 0xFF8B5CF6, 0x00000000, "STORM WIN 9X");

    fun localizedLabel(@Suppress("UNUSED_PARAMETER") context: Context): String = displayTitle

    companion object {
        fun fromKey(key: String?, system: ConsoleSystem): WindosSkinId {
            if (key == "none") return NONE
            return entries.firstOrNull { it.key == key }
                ?: entries.firstOrNull { it.system == system }
                ?: DOS_STORM_CYBER
        }

        fun skinsForSystem(system: ConsoleSystem): List<WindosSkinId> =
            listOf(NONE) + entries.filter { it.system == system }
    }
}

@Composable
fun ConsoleSkinOverlayView(
    skin: WindosSkinId,
    screenRect: ScreenRectConfig,
    isLandscape: Boolean,
    dimmingPct: Int,
    modifier: Modifier = Modifier,
) {
    if (skin == WindosSkinId.NONE) return
    val alpha = (dimmingPct.coerceIn(20, 100) / 100f)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val holeRect = remember(w, h, screenRect, isLandscape) {
            val hw = w * screenRect.widthFraction.coerceIn(0.3f, 0.98f)
            val hh = h * screenRect.heightFraction.coerceIn(0.25f, 0.96f)
            val cx = w * screenRect.centerX
            val cy = h * screenRect.centerY
            Rect(cx - hw / 2f, cy - hh / 2f, cx + hw / 2f, cy + hh / 2f)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerCol = Color(skin.bezelOuterColor).copy(alpha = alpha)
            val innerCol = Color(skin.bezelInnerColor).copy(alpha = alpha)
            val accentCol = Color(skin.accentColor).copy(alpha = alpha)

            val holePath = Path().apply {
                addRoundRect(RoundRect(holeRect, CornerRadius(18f, 18f)))
            }

            // Draw chassis body outside screen cutout
            clipPath(holePath, clipOp = ClipOp.Difference) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(outerCol, innerCol, outerCol.copy(alpha = alpha * 0.95f))
                    ),
                    size = size,
                )

                // Subtle cooling vents along top/side chassis
                val ventColor = Color.Black.copy(alpha = 0.28f * alpha)
                for (i in 0 until 7) {
                    val vx = holeRect.left + 24f + i * 18f
                    if (vx + 10f < holeRect.right - 24f && holeRect.top > 28f) {
                        drawRoundRect(
                            color = ventColor,
                            topLeft = Offset(vx, holeRect.top - 16f),
                            size = Size(10f, 5f),
                            cornerRadius = CornerRadius(2.5f, 2.5f),
                        )
                    }
                }

                // Accent trim line along bottom bezel
                val bezelBottomY = (holeRect.bottom + 24f).coerceAtMost(size.height - 16f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, accentCol.copy(alpha = 0.7f * alpha), Color.Transparent)
                    ),
                    start = Offset(holeRect.left, bezelBottomY),
                    end = Offset(holeRect.right, bezelBottomY),
                    strokeWidth = 3f,
                )

                // Power & Turbo / FDD LEDs
                val ledY = (holeRect.bottom + 12f).coerceAtMost(size.height - 20f)
                drawCircle(color = Color(0xFF22C55E).copy(alpha = 0.9f * alpha), radius = 5.5f, center = Offset(holeRect.right - 36f, ledY))
                drawCircle(color = accentCol.copy(alpha = 0.85f * alpha), radius = 4.5f, center = Offset(holeRect.right - 18f, ledY))

                // Engraved system nameplate below screen
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        color = accentCol.toArgb()
                        textSize = 24f
                        textAlign = android.graphics.Paint.Align.LEFT
                        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                    }
                    canvas.nativeCanvas.drawText(
                        skin.badgeText,
                        holeRect.left + 8f,
                        (holeRect.bottom + 20f).coerceAtMost(size.height - 8f),
                        paint,
                    )
                }
            }

            // Inner monitor glass bevel
            drawRoundRect(
                color = innerCol,
                topLeft = Offset(holeRect.left - 5f, holeRect.top - 5f),
                size = Size(holeRect.width + 10f, holeRect.height + 10f),
                cornerRadius = CornerRadius(20f, 20f),
                style = Stroke(width = 7f),
            )
            drawRoundRect(
                color = accentCol.copy(alpha = 0.45f * alpha),
                topLeft = Offset(holeRect.left - 8f, holeRect.top - 8f),
                size = Size(holeRect.width + 16f, holeRect.height + 16f),
                cornerRadius = CornerRadius(22f, 22f),
                style = Stroke(width = 2f),
            )

            // Optional phosphor glass tint over CRT
            if ((skin.crtTintColor ushr 24) > 0) {
                drawRoundRect(
                    color = Color(skin.crtTintColor),
                    topLeft = Offset(holeRect.left, holeRect.top),
                    size = Size(holeRect.width, holeRect.height),
                    cornerRadius = CornerRadius(18f, 18f),
                )
            }
        }
    }
}
