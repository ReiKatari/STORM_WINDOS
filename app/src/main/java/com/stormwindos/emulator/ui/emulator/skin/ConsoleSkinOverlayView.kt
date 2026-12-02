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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.ScreenRectConfig

enum class SkinChassisStyle {
    NONE,
    CRT_BEIGE,
    CYBER_CRT,
    MSX_DECK,
    WIN_BEZEL,
    IBM_5150,
    IBM_PCJR,
    VIS_SETTOP,
    VFX1_VR_VISOR,
    SOVIET_PC,
    WORKSTATION_NT,
    XP_LUNA,
    ZEMMIX_DECK,
    SVI_WEDGE,
    QUANTUM_PC86,
}

enum class WindosSkinId(
    val key: String,
    val system: ConsoleSystem?,
    val displayTitle: String,
    val bezelOuterColor: Long,
    val bezelInnerColor: Long,
    val accentColor: Long,
    val crtTintColor: Long,
    val badgeText: String,
    val chassisStyle: SkinChassisStyle = SkinChassisStyle.CYBER_CRT,
) {
    NONE("none", null, "No Frame (Borderless)", 0xFF000000, 0xFF000000, 0xFF8B5CF6, 0x00000000, "", SkinChassisStyle.NONE),

    // MS-DOS (6)
    DOS_IBM_5151("dos_ibm_5151", ConsoleSystem.MS_DOS, "IBM 5151 Green Phosphor", 0xFF2B2E28, 0xFF1A1D18, 0xFF22C55E, 0x1622C55E, "IBM PC 5151", SkinChassisStyle.IBM_5150),
    DOS_IBM_5153("dos_ibm_5153", ConsoleSystem.MS_DOS, "IBM 5153 Beige VGA", 0xFFD2CAB8, 0xFF9C9380, 0xFF0EA5E9, 0x00000000, "IBM VGA CRT", SkinChassisStyle.CRT_BEIGE),
    DOS_COMPAQ_AMBER("dos_compaq_amber", ConsoleSystem.MS_DOS, "Compaq Amber Plasma", 0xFF3E3A33, 0xFF23201B, 0xFFF59E0B, 0x18F59E0B, "COMPAQ PORTABLE", SkinChassisStyle.CRT_BEIGE),
    DOS_SB16_GRAPHITE("dos_sb16_graphite", ConsoleSystem.MS_DOS, "Sound Blaster 16 Graphite", 0xFF22252D, 0xFF13151B, 0xFF06B6D4, 0x00000000, "SB16 MULTIMEDIA", SkinChassisStyle.CYBER_CRT),
    DOS_VOODOO_OBSIDIAN("dos_voodoo_obsidian", ConsoleSystem.MS_DOS, "3dfx Voodoo Obsidian", 0xFF14151D, 0xFF0A0B10, 0xFF8B5CF6, 0x00000000, "3DFX VOODOO", SkinChassisStyle.CYBER_CRT),
    DOS_STORM_CYBER("dos_storm_cyber", ConsoleSystem.MS_DOS, "STORM MIDNIGHT CYBER CRT", 0xFF141026, 0xFF0B0818, 0xFF06B6D4, 0x0A06B6D4, "STORM DOS", SkinChassisStyle.CYBER_CRT),

    // IBM PC / PCjr / Tandy VIS / Forte VFX1 (4)
    IBM_PC_5150("ibm_pc_5150", ConsoleSystem.IBM_PC, "IBM PC 5150 Classic", 0xFFD5CEBE, 0xFF9A9282, 0xFF16A34A, 0x0E16A34A, "IBM PC 5150", SkinChassisStyle.IBM_5150),
    IBM_PCJR_HOME("ibm_pcjr_home", ConsoleSystem.IBM_PCJR, "IBM PCjr 4860 Home", 0xFFE2DDD2, 0xFF5A5854, 0xFFDC2626, 0x00000000, "IBM PCjr", SkinChassisStyle.IBM_PCJR),
    TANDY_VIS_DECK("tandy_vis_deck", ConsoleSystem.TANDY_VIS, "Tandy VIS CD-ROM Deck", 0xFF23262E, 0xFF12141A, 0xFFF59E0B, 0x00000000, "TANDY VIS", SkinChassisStyle.VIS_SETTOP),
    FORTE_VFX1_VISOR("forte_vfx1_visor", ConsoleSystem.FORTE_VFX1, "Forte VFX1 CyberGear", 0xFF151923, 0xFF090B11, 0xFF00E5FF, 0x0800E5FF, "FORTE VFX1 VR", SkinChassisStyle.VFX1_VR_VISOR),

    // Soviet PC/XT (4)
    ISKRA_1030("iskra_1030", ConsoleSystem.ISKRA_1030, "Iskra-1030M", 0xFFCFC8B4, 0xFF7B7668, 0xFF22C55E, 0x1022C55E, "ISKRA-1030", SkinChassisStyle.SOVIET_PC),
    POISK_1("poisk_1", ConsoleSystem.POISK, "Poisk-1", 0xFF31353C, 0xFF1B1E24, 0xFFF59E0B, 0x0A000000, "POISK-1", SkinChassisStyle.SOVIET_PC),
    ELEKTRONIKA_MS1502("elektronika_ms1502", ConsoleSystem.ELEKTRONIKA_MS1502, "Elektronika MS 1502", 0xFFB8B3A6, 0xFF6B675E, 0xFFEF4444, 0x00000000, "ELEKTRONIKA 1502", SkinChassisStyle.SOVIET_PC),
    STORM_RUSSIAN_RETRO("storm_russian_retro", ConsoleSystem.POISK, "STORM RUSSIAN RETRO", 0xFF26181A, 0xFF140B0D, 0xFFF59E0B, 0x08F59E0B, "STORM RETRO PC", SkinChassisStyle.SOVIET_PC),

    // MSX (4)
    MSX_SONY_HB75("msx_sony_hb75", ConsoleSystem.MSX, "Sony HitBit HB-75", 0xFF262932, 0xFF14171D, 0xFFEF4444, 0x00000000, "SONY HITBIT MSX", SkinChassisStyle.MSX_DECK),
    MSX_PHILIPS_VG8020("msx_philips_vg8020", ConsoleSystem.MSX, "Philips VG-8020", 0xFF303238, 0xFF1A1B20, 0xFF6366F1, 0x00000000, "PHILIPS MSX", SkinChassisStyle.MSX_DECK),
    MSX_YAMAHA_CX5M("msx_yamaha_cx5m", ConsoleSystem.MSX, "Yamaha CX5M Studio", 0xFF1B1C22, 0xFF101116, 0xFF10B981, 0x00000000, "YAMAHA CX5M", SkinChassisStyle.MSX_DECK),
    MSX_PANASONIC_CF2700("msx_panasonic_cf2700", ConsoleSystem.MSX, "Panasonic CF-2700", 0xFF35383E, 0xFF1E2025, 0xFF38BDF8, 0x00000000, "PANASONIC MSX", SkinChassisStyle.MSX_DECK),

    // MSX2 (4)
    MSX2_SONY_HBF1XD("msx2_sony_hbf1xd", ConsoleSystem.MSX2, "Sony HB-F1XD", 0xFF242731, 0xFF13151C, 0xFF8B5CF6, 0x00000000, "SONY MSX2", SkinChassisStyle.MSX_DECK),
    MSX2_PHILIPS_8250("msx2_philips_8250", ConsoleSystem.MSX2, "Philips NMS 8250", 0xFF3C3B38, 0xFF22211E, 0xFFA855F7, 0x00000000, "NMS 8250 MSX2", SkinChassisStyle.MSX_DECK),
    MSX2_PANASONIC_FSA1("msx2_panasonic_fsa1", ConsoleSystem.MSX2, "Panasonic FS-A1", 0xFF2B2834, 0xFF17151E, 0xFFEC4899, 0x00000000, "NATIONAL FS-A1", SkinChassisStyle.MSX_DECK),
    MSX2_SANYO_WAVY23("msx2_sanyo_wavy23", ConsoleSystem.MSX2, "Sanyo Wavy 23", 0xFF31353D, 0xFF1B1E24, 0xFF22D3EE, 0x00000000, "SANYO MSX2", SkinChassisStyle.MSX_DECK),

    // MSX2+ (4)
    MSX2P_PANASONIC_WX("msx2p_panasonic_wx", ConsoleSystem.MSX2_PLUS, "Panasonic FS-A1WX", 0xFF21242D, 0xFF12141B, 0xFFD946EF, 0x00000000, "FS-A1WX MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_SONY_XV("msx2p_sony_xv", ConsoleSystem.MSX2_PLUS, "Sony HB-F1XV", 0xFF1C1F28, 0xFF0E1016, 0xFFF43F5E, 0x00000000, "SONY HB-F1XV", SkinChassisStyle.MSX_DECK),
    MSX2P_SANYO_70FD("msx2p_sanyo_70fd", ConsoleSystem.MSX2_PLUS, "Sanyo PHC-70FD", 0xFF2B2E36, 0xFF181A20, 0xFFA78BFA, 0x00000000, "SANYO MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_YJK_NEON("msx2p_yjk_neon", ConsoleSystem.MSX2_PLUS, "MSX2+ YJK Neon", 0xFF1A112B, 0xFF0E091A, 0xFFE879F9, 0x00000000, "V9958 YJK", SkinChassisStyle.CYBER_CRT),

    // MSX Turbo R (4)
    TR_PANASONIC_ST("tr_panasonic_st", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1ST", 0xFF2F333B, 0xFF1B1E24, 0xFFF59E0B, 0x00000000, "TURBO R A1ST", SkinChassisStyle.MSX_DECK),
    TR_PANASONIC_GT("tr_panasonic_gt", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1GT", 0xFF191B20, 0xFF0D0E12, 0xFFFBBF24, 0x00000000, "TURBO R A1GT", SkinChassisStyle.MSX_DECK),
    TR_R800_CARBON("tr_r800_carbon", ConsoleSystem.MSX_TURBO_R, "R800 Carbon Edition", 0xFF1E1F24, 0xFF111216, 0xFFFB923C, 0x00000000, "R800 28.6 MHZ", SkinChassisStyle.MSX_DECK),
    TR_STORM_VIOLET("tr_storm_violet", ConsoleSystem.MSX_TURBO_R, "STORM TURBO R VIOLET", 0xFF1A1230, 0xFF0F0A1F, 0xFFF59E0B, 0x00000000, "STORM TURBO R", SkinChassisStyle.CYBER_CRT),

    // Daewoo Zemmix & Spectravideo SVI (5)
    ZEMMIX_V("zemmix_v", ConsoleSystem.DAEWOO_ZEMMIX, "Daewoo Zemmix V", 0xFF2A2D36, 0xFF171920, 0xFFEF4444, 0x00000000, "ZEMMIX CPC-51", SkinChassisStyle.ZEMMIX_DECK),
    ZEMMIX_SUPER_V("zemmix_super_v", ConsoleSystem.DAEWOO_ZEMMIX, "Daewoo Zemmix Super V", 0xFFD6D3CB, 0xFF7E7B74, 0xFF2563EB, 0x00000000, "ZEMMIX SUPER V", SkinChassisStyle.ZEMMIX_DECK),
    ZEMMIX_TURBO("zemmix_turbo", ConsoleSystem.DAEWOO_ZEMMIX, "Daewoo Zemmix Turbo", 0xFF1F222A, 0xFF111319, 0xFFF59E0B, 0x00000000, "ZEMMIX TURBO", SkinChassisStyle.ZEMMIX_DECK),
    SVI_318_CLASSIC("svi_318_classic", ConsoleSystem.SPECTRAVIDEO_SV318, "Spectravideo SVI-318", 0xFF1F2127, 0xFF111317, 0xFFDC2626, 0x00000000, "SVI-318", SkinChassisStyle.SVI_WEDGE),
    SVI_328_PRO("svi_328_pro", ConsoleSystem.SPECTRAVIDEO_SV328, "Spectravideo SVI-328 Pro", 0xFF282C34, 0xFF16191F, 0xFF06B6D4, 0x00000000, "SVI-328 MKII", SkinChassisStyle.SVI_WEDGE),

    // Windows 3x (4)
    WIN3X_BEIGE("win3x_beige", ConsoleSystem.WINDOWS_3X, "Windows 3.11 Beige CRT", 0xFFD6CFC0, 0xFFA8A090, 0xFF14B8A6, 0x00000000, "WINDOWS 3.11", SkinChassisStyle.CRT_BEIGE),
    WIN3X_PROGMAN("win3x_progman", ConsoleSystem.WINDOWS_3X, "Program Manager Teal", 0xFF1D3B3F, 0xFF102528, 0xFF2DD4BF, 0x00000000, "PROGMAN 3.1", SkinChassisStyle.WIN_BEZEL),
    WIN3X_THINKPAD("win3x_thinkpad", ConsoleSystem.WINDOWS_3X, "IBM ThinkPad 700C", 0xFF1A1C20, 0xFF0E1013, 0xFFEF4444, 0x00000000, "THINKPAD 700C", SkinChassisStyle.WIN_BEZEL),
    WIN3X_DESKPRO("win3x_deskpro", ConsoleSystem.WINDOWS_3X, "Compaq Deskpro 486", 0xFFC5BFB0, 0xFF8E887B, 0xFF0D9488, 0x00000000, "DESKPRO 486", SkinChassisStyle.CRT_BEIGE),

    // Windows 9x (5)
    WIN9X_WIN95_CRT("win9x_win95_crt", ConsoleSystem.WINDOWS_9X, "Windows 95 Teal CRT", 0xFF1A3A3A, 0xFF0E2323, 0xFF38BDF8, 0x00000000, "WINDOWS 95", SkinChassisStyle.WIN_BEZEL),
    WIN9X_WIN98_SE("win9x_win98_se", ConsoleSystem.WINDOWS_9X, "Windows 98 SE Monitor", 0xFF243447, 0xFF131D29, 0xFF3B82F6, 0x00000000, "WINDOWS 98 SE", SkinChassisStyle.WIN_BEZEL),
    WIN9X_VOODOO2("win9x_voodoo2", ConsoleSystem.WINDOWS_9X, "Pentium II Voodoo2 Rig", 0xFF181A22, 0xFF0C0D12, 0xFF60A5FA, 0x00000000, "PENTIUM II 3DFX", SkinChassisStyle.WIN_BEZEL),
    WIN9X_TRINITRON("win9x_trinitron", ConsoleSystem.WINDOWS_9X, "Sony Trinitron FD Silver", 0xFF8E959E, 0xFF535860, 0xFF2563EB, 0x00000000, "SONY TRINITRON", SkinChassisStyle.WIN_BEZEL),
    WIN9X_STORM_AURORA("win9x_storm_aurora", ConsoleSystem.WINDOWS_9X, "STORM WIN9X AURORA GLASS", 0xFF141026, 0xFF0B0818, 0xFF8B5CF6, 0x00000000, "STORM WIN 9X", SkinChassisStyle.CYBER_CRT),

    // Workstation NT / 2000 / XP / OS/2 / Quantum PC86 (6)
    WIN_NT_WORKSTATION("win_nt_workstation", ConsoleSystem.WINDOWS_NT, "Windows NT 4.0 Workstation", 0xFF2C3947, 0xFF19222C, 0xFF14B8A6, 0x00000000, "WINDOWS NT 4.0", SkinChassisStyle.WORKSTATION_NT),
    WIN_2000_PRO("win_2000_pro", ConsoleSystem.WINDOWS_2000, "Windows 2000 Professional", 0xFF424B59, 0xFF232833, 0xFF3B82F6, 0x00000000, "WINDOWS 2000", SkinChassisStyle.WORKSTATION_NT),
    WIN_XP_LUNA("win_xp_luna", ConsoleSystem.WINDOWS_XP, "Windows XP Luna", 0xFF1E4F9A, 0xFF132D5E, 0xFF22C55E, 0x00000000, "WINDOWS XP LUNA", SkinChassisStyle.XP_LUNA),
    WIN_XP_ROYALE("win_xp_royale", ConsoleSystem.WINDOWS_XP, "Windows XP Royale", 0xFF182542, 0xFF0D1426, 0xFF38BDF8, 0x00000000, "XP ROYALE MCE", SkinChassisStyle.XP_LUNA),
    IBM_OS2_WARP("ibm_os2_warp", ConsoleSystem.IBM_OS2, "IBM OS/2 Warp 4", 0xFF23222A, 0xFF121118, 0xFFEC4899, 0x00000000, "IBM OS/2 WARP", SkinChassisStyle.WORKSTATION_NT),
    STORM_QUANTUM_PC86("storm_quantum_pc86", ConsoleSystem.WINDOWS_NT, "STORM QUANTUM PC86", 0xFF10131F, 0xFF070910, 0xFF00E5FF, 0x0800E5FF, "QUANTUM PC86", SkinChassisStyle.QUANTUM_PC86);

    fun localizedLabel(context: Context): String =
        if (this == NONE) context.getString(R.string.skin_none) else displayTitle

    companion object {
        fun fromKey(key: String?, system: ConsoleSystem): WindosSkinId {
            if (key == "none") return NONE
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
                ?: entries.firstOrNull { it.system == system }
                ?: DOS_STORM_CYBER
        }

        fun skinsForSystem(system: ConsoleSystem): List<WindosSkinId> {
            val primary = entries.filter { it.system == system }
            val extra = when (system) {
                ConsoleSystem.IBM_PC,
                ConsoleSystem.IBM_PCJR,
                ConsoleSystem.TANDY_VIS,
                ConsoleSystem.FORTE_VFX1 -> listOf(STORM_QUANTUM_PC86, DOS_STORM_CYBER)

                ConsoleSystem.WINDOWS_NT,
                ConsoleSystem.WINDOWS_2000,
                ConsoleSystem.WINDOWS_XP,
                ConsoleSystem.IBM_OS2 -> listOf(STORM_QUANTUM_PC86)

                ConsoleSystem.ISKRA_1030,
                ConsoleSystem.POISK,
                ConsoleSystem.ELEKTRONIKA_MS1502 -> listOf(STORM_RUSSIAN_RETRO)

                ConsoleSystem.SPECTRAVIDEO_SV318,
                ConsoleSystem.SPECTRAVIDEO_SV328 -> listOf(MSX_SONY_HB75)

                else -> emptyList()
            }
            return listOf(NONE) + (primary + extra).distinct()
        }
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
    val phosphorMode = WindosPrefs.monitorPhosphorState.value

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
            val cornerR = when (skin.chassisStyle) {
                SkinChassisStyle.VFX1_VR_VISOR -> 34f
                SkinChassisStyle.SOVIET_PC, SkinChassisStyle.IBM_5150 -> 10f
                else -> 18f
            }

            val holePath = Path().apply {
                addRoundRect(RoundRect(holeRect, CornerRadius(cornerR, cornerR)))
            }

            clipPath(holePath, clipOp = ClipOp.Difference) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(outerCol, innerCol, outerCol.copy(alpha = alpha * 0.95f)),
                    ),
                    size = size,
                )

                drawChassisDetails(
                    style = skin.chassisStyle,
                    holeRect = holeRect,
                    accentCol = accentCol,
                    innerCol = innerCol,
                    alpha = alpha,
                )

                // Engraved system nameplate below screen (only when bezel has clean clearance)
                if (skin.badgeText.isNotBlank() && holeRect.bottom + 28f < size.height) {
                    drawIntoCanvas { canvas ->
                        val paint = android.graphics.Paint().apply {
                            isAntiAlias = true
                            color = accentCol.toArgb()
                            textSize = 16f
                            textAlign = android.graphics.Paint.Align.LEFT
                            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                        }
                        canvas.nativeCanvas.drawText(
                            skin.badgeText,
                            holeRect.left + 10f,
                            (holeRect.bottom + 24f).coerceAtMost(size.height - 8f),
                            paint,
                        )
                    }
                }
            }

            // Inner monitor glass bevel
            drawRoundRect(
                color = innerCol,
                topLeft = Offset(holeRect.left - 5f, holeRect.top - 5f),
                size = Size(holeRect.width + 10f, holeRect.height + 10f),
                cornerRadius = CornerRadius(cornerR + 2f, cornerR + 2f),
                style = Stroke(width = 7f),
            )
            drawRoundRect(
                color = accentCol.copy(alpha = 0.50f * alpha),
                topLeft = Offset(holeRect.left - 8f, holeRect.top - 8f),
                size = Size(holeRect.width + 16f, holeRect.height + 16f),
                cornerRadius = CornerRadius(cornerR + 4f, cornerR + 4f),
                style = Stroke(width = 2f),
            )

            // Phosphor glass tint (skin tint or user monitorPhosphorState)
            val pLower = phosphorMode.lowercase()
            val tintArg = when {
                (skin.crtTintColor ushr 24) > 0 -> Color(skin.crtTintColor)
                pLower == "1" || pLower.contains("green") || pLower.contains("p31") || pLower.contains("p1") -> Color(0x1622C55E)
                pLower == "2" || pLower.contains("amber") || pLower.contains("p39") || pLower.contains("p3") -> Color(0x18F59E0B)
                pLower == "3" || pLower.contains("white") || pLower.contains("soviet") || pLower.contains("cyan") || pLower.contains("paper") -> Color(0x1438BDF8)
                else -> Color.Transparent
            }
            if (tintArg.alpha > 0f) {
                drawRoundRect(
                    color = tintArg,
                    topLeft = Offset(holeRect.left, holeRect.top),
                    size = Size(holeRect.width, holeRect.height),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                )
            }
        }
    }
}

private fun DrawScope.drawChassisDetails(
    style: SkinChassisStyle,
    holeRect: Rect,
    accentCol: Color,
    innerCol: Color,
    alpha: Float,
) {
    val ventColor = Color.Black.copy(alpha = 0.30f * alpha)
    val bezelBottomY = (holeRect.bottom + 24f).coerceAtMost(size.height - 14f)
    val ledY = (holeRect.bottom + 13f).coerceAtMost(size.height - 18f)

    when (style) {
        SkinChassisStyle.VFX1_VR_VISOR -> {
            // Binocular optical bridge indent at top & bottom center
            val cx = holeRect.center.x
            if (holeRect.top > 24f) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f * alpha),
                    topLeft = Offset(cx - 34f, holeRect.top - 16f),
                    size = Size(68f, 12f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
            }
            // HUD corner brackets
            val brLen = 20f
            listOf(
                Offset(holeRect.left - 12f, holeRect.top - 12f) to Offset(1f, 1f),
                Offset(holeRect.right + 12f, holeRect.top - 12f) to Offset(-1f, 1f),
                Offset(holeRect.left - 12f, holeRect.bottom + 12f) to Offset(1f, -1f),
                Offset(holeRect.right + 12f, holeRect.bottom + 12f) to Offset(-1f, -1f),
            ).forEach { (pt, dir) ->
                drawLine(accentCol, pt, Offset(pt.x + dir.x * brLen, pt.y), strokeWidth = 3f)
                drawLine(accentCol, pt, Offset(pt.x, pt.y + dir.y * brLen), strokeWidth = 3f)
            }
            // Gyro + Stereo telemetry LEDs
            drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.9f * alpha), radius = 5f, center = Offset(holeRect.right - 44f, ledY))
            drawCircle(color = Color(0xFF22C55E).copy(alpha = 0.9f * alpha), radius = 5f, center = Offset(holeRect.right - 24f, ledY))
        }

        SkinChassisStyle.SOVIET_PC -> {
            // GOST ribbed cooling grille along top & sides
            for (i in 0 until 10) {
                val vx = holeRect.left + 16f + i * 16f
                if (vx + 8f < holeRect.right - 16f && holeRect.top > 26f) {
                    drawRect(color = ventColor, topLeft = Offset(vx, holeRect.top - 18f), size = Size(8f, 9f))
                }
            }
            // Riveted corner screws
            listOf(
                Offset(holeRect.left - 4f, holeRect.top - 4f),
                Offset(holeRect.right + 4f, holeRect.top - 4f),
            ).forEach { c ->
                drawCircle(Color.White.copy(alpha = 0.22f * alpha), radius = 4f, center = c)
            }
            // Rectangular Soviet indicator lamps (Power Red + Ready Green)
            drawRect(color = Color(0xFFEF4444).copy(alpha = 0.9f * alpha), topLeft = Offset(holeRect.right - 48f, ledY - 4f), size = Size(12f, 7f))
            drawRect(color = Color(0xFF22C55E).copy(alpha = 0.9f * alpha), topLeft = Offset(holeRect.right - 28f, ledY - 4f), size = Size(12f, 7f))
        }

        SkinChassisStyle.VIS_SETTOP -> {
            // Living room CD-ROM disc tray slot + VFD display bar
            if (holeRect.top > 28f) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.55f * alpha),
                    topLeft = Offset(holeRect.left + 20f, holeRect.top - 18f),
                    size = Size((holeRect.width * 0.45f).coerceAtLeast(40f), 6f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
            drawRoundRect(
                color = Color(0xFF042F2E).copy(alpha = 0.75f * alpha),
                topLeft = Offset(holeRect.right - 88f, ledY - 6f),
                size = Size(52f, 11f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawCircle(color = accentCol, radius = 4.5f, center = Offset(holeRect.right - 20f, ledY))
        }

        SkinChassisStyle.XP_LUNA, SkinChassisStyle.WORKSTATION_NT -> {
            // Top glossy window bar stripe
            if (holeRect.top > 24f) {
                drawLine(
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, accentCol, Color.Transparent)),
                    start = Offset(holeRect.left, holeRect.top - 12f),
                    end = Offset(holeRect.right, holeRect.top - 12f),
                    strokeWidth = 4.5f,
                )
            }
            // Triple HDD / LAN / PWR LEDs
            drawCircle(color = Color(0xFF22C55E).copy(alpha = 0.9f * alpha), radius = 4.5f, center = Offset(holeRect.right - 52f, ledY))
            drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.9f * alpha), radius = 4.5f, center = Offset(holeRect.right - 35f, ledY))
            drawCircle(color = accentCol, radius = 4.5f, center = Offset(holeRect.right - 18f, ledY))
        }

        SkinChassisStyle.ZEMMIX_DECK, SkinChassisStyle.SVI_WEDGE -> {
            // Top cartridge bay lip
            if (holeRect.top > 28f) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f * alpha),
                    topLeft = Offset(holeRect.center.x - 48f, holeRect.top - 19f),
                    size = Size(96f, 8f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
            // Bold racing stripe
            drawLine(
                color = accentCol.copy(alpha = 0.85f * alpha),
                start = Offset(holeRect.left, bezelBottomY),
                end = Offset(holeRect.right, bezelBottomY),
                strokeWidth = 4f,
            )
            drawCircle(color = accentCol, radius = 5.5f, center = Offset(holeRect.right - 24f, ledY))
        }

        SkinChassisStyle.IBM_5150, SkinChassisStyle.IBM_PCJR -> {
            // Classic IBM 5.25" dual drive bay slits + speaker louvres
            for (i in 0 until 8) {
                val vx = holeRect.left + 18f + i * 16f
                if (vx + 8f < holeRect.right - 18f && holeRect.top > 26f) {
                    drawRoundRect(
                        color = ventColor,
                        topLeft = Offset(vx, holeRect.top - 16f),
                        size = Size(9f, 5f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
            drawCircle(color = Color(0xFFEF4444).copy(alpha = 0.9f * alpha), radius = 5f, center = Offset(holeRect.right - 36f, ledY))
            drawCircle(color = accentCol, radius = 4.5f, center = Offset(holeRect.right - 18f, ledY))
        }

        SkinChassisStyle.QUANTUM_PC86 -> {
            drawRoundRect(
                color = Color(0xFF00E5FF).copy(alpha = 0.25f * alpha),
                topLeft = Offset(holeRect.left - 14f, holeRect.top - 14f),
                size = Size(holeRect.width + 28f, holeRect.height + 28f),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 1.5f),
            )
            drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.95f * alpha), radius = 5.5f, center = Offset(holeRect.right - 36f, ledY))
            drawCircle(color = Color(0xFFA855F7).copy(alpha = 0.9f * alpha), radius = 4.5f, center = Offset(holeRect.right - 18f, ledY))
        }

        else -> {
            // Subtle cooling vents along top chassis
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
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, accentCol.copy(alpha = 0.7f * alpha), Color.Transparent),
                ),
                start = Offset(holeRect.left, bezelBottomY),
                end = Offset(holeRect.right, bezelBottomY),
                strokeWidth = 3f,
            )
            drawCircle(color = Color(0xFF22C55E).copy(alpha = 0.9f * alpha), radius = 5.5f, center = Offset(holeRect.right - 36f, ledY))
            drawCircle(color = accentCol.copy(alpha = 0.85f * alpha), radius = 4.5f, center = Offset(holeRect.right - 18f, ledY))
        }
    }
    // Keep innerCol referenced cleanly if needed by future extensions
    if (innerCol.alpha < 0f) drawCircle(innerCol, 0f)
}
