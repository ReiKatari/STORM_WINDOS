package com.stormwindos.emulator.ui.emulator.overlay

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.stormwindos.emulator.R
import com.stormwindos.emulator.StormWindosApplication

data class WindosButtonStyle(
    val key: String,
    @StringRes val labelRes: Int = 0,
    val fallbackLabel: String,
    val dpadBgTop: Color,
    val dpadBgBottom: Color,
    val dpadBorder: Color,
    val btnATop: Color,
    val btnABottom: Color,
    val btnBTop: Color,
    val btnBBottom: Color,
    val shoulderTop: Color,
    val shoulderBottom: Color,
    val pillBg: Color,
    val labelColor: Color,
    val glow: Color,
) {
    fun localizedLabel(@Suppress("UNUSED_PARAMETER") context: Context): String =
        if (labelRes != 0) StormWindosApplication.appString(labelRes) else fallbackLabel

    @Composable
    fun localizedLabel(): String =
        if (labelRes != 0) stringResource(labelRes) else fallbackLabel
}

object ButtonThemeManager {
    val STYLES: List<WindosButtonStyle> = listOf(
        WindosButtonStyle(
            key = "dos_crt",
            labelRes = R.string.windos_btn_style_dos_crt,
            fallbackLabel = "DOS Phosphor CRT",
            dpadBgTop = Color(0xFF222823), dpadBgBottom = Color(0xFF101411), dpadBorder = Color(0xFF22C55E),
            btnATop = Color(0xFF16A34A), btnABottom = Color(0xFF052E16),
            btnBTop = Color(0xFF0EA5E9), btnBBottom = Color(0xFF0C4A6E),
            shoulderTop = Color(0xFF334155), shoulderBottom = Color(0xFF1E293B),
            pillBg = Color(0xFF0F172A), labelColor = Color(0xFFECFDF5), glow = Color(0xFF22C55E),
        ),
        WindosButtonStyle(
            key = "msx_neon",
            labelRes = R.string.windos_btn_style_msx_neon,
            fallbackLabel = "MSX HitBit Neon",
            dpadBgTop = Color(0xFF2E2249), dpadBgBottom = Color(0xFF161028), dpadBorder = Color(0xFF8B5CF6),
            btnATop = Color(0xFF8B5CF6), btnABottom = Color(0xFF4C1D95),
            btnBTop = Color(0xFFF59E0B), btnBBottom = Color(0xFF92400E),
            shoulderTop = Color(0xFF4338CA), shoulderBottom = Color(0xFF1E1B4B),
            pillBg = Color(0xFF1E1B4B), labelColor = Color(0xFFF5F3FF), glow = Color(0xFFA855F7),
        ),
        WindosButtonStyle(
            key = "win_glass",
            labelRes = R.string.windos_btn_style_win_glass,
            fallbackLabel = "Windows Classic Glass",
            dpadBgTop = Color(0xFF1E3A5F), dpadBgBottom = Color(0xFF0F172A), dpadBorder = Color(0xFF38BDF8),
            btnATop = Color(0xFF0284C7), btnABottom = Color(0xFF075985),
            btnBTop = Color(0xFF14B8A6), btnBBottom = Color(0xFF115E59),
            shoulderTop = Color(0xFF334155), shoulderBottom = Color(0xFF1E293B),
            pillBg = Color(0xFF0F172A), labelColor = Color(0xFFF0F9FF), glow = Color(0xFF38BDF8),
        ),
        WindosButtonStyle(
            key = "storm_neon",
            labelRes = R.string.btn_style_storm_neon,
            fallbackLabel = "STORM NEON",
            dpadBgTop = Color(0xFF151E2E), dpadBgBottom = Color(0xFF090D16), dpadBorder = Color(0xFF00E5FF),
            btnATop = Color(0xFF00E5FF), btnABottom = Color(0xFF0284C7),
            btnBTop = Color(0xFFA855F7), btnBBottom = Color(0xFF6B21A8),
            shoulderTop = Color(0xFF1E293B), shoulderBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF111827), labelColor = Color.White, glow = Color(0xFF00E5FF),
        ),
        WindosButtonStyle(
            key = "matte_dark",
            labelRes = R.string.btn_style_matte_dark,
            fallbackLabel = "Matte Dark",
            dpadBgTop = Color(0xFF27272A), dpadBgBottom = Color(0xFF18181B), dpadBorder = Color(0xFF52525B),
            btnATop = Color(0xFF3F3F46), btnABottom = Color(0xFF18181B),
            btnBTop = Color(0xFF3F3F46), btnBBottom = Color(0xFF18181B),
            shoulderTop = Color(0xFF27272A), shoulderBottom = Color(0xFF18181B),
            pillBg = Color(0xFF18181B), labelColor = Color(0xFFF4F4F5), glow = Color(0xFF71717A),
        ),
        WindosButtonStyle(
            key = "crystal_glass",
            labelRes = R.string.btn_style_crystal_glass,
            fallbackLabel = "Crystal Glass",
            dpadBgTop = Color(0x99334155), dpadBgBottom = Color(0x660F172A), dpadBorder = Color(0xCCBAE6FD),
            btnATop = Color(0xAA7DD3FC), btnABottom = Color(0x880284C7),
            btnBTop = Color(0xAA7DD3FC), btnBBottom = Color(0x880284C7),
            shoulderTop = Color(0x99475569), shoulderBottom = Color(0x661E293B),
            pillBg = Color(0x881E293B), labelColor = Color(0xFFE0F2FE), glow = Color(0xFF7DD3FC),
        ),
        WindosButtonStyle(
            key = "cyberpunk",
            labelRes = R.string.btn_style_cyberpunk,
            fallbackLabel = "Cyberpunk",
            dpadBgTop = Color(0xFF2E1065), dpadBgBottom = Color(0xFF090612), dpadBorder = Color(0xFFFF007F),
            btnATop = Color(0xFFFF007F), btnABottom = Color(0xFF881337),
            btnBTop = Color(0xFF22D3EE), btnBBottom = Color(0xFF0E7490),
            shoulderTop = Color(0xFF1E1B4B), shoulderBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF1E1638), labelColor = Color(0xFFFDF2F8), glow = Color(0xFFFF007F),
        ),
        WindosButtonStyle(
            key = "sakura",
            labelRes = R.string.btn_style_sakura,
            fallbackLabel = "Sakura",
            dpadBgTop = Color(0xFFFBCFE8), dpadBgBottom = Color(0xFFEC4899), dpadBorder = Color(0xFFBE123C),
            btnATop = Color(0xFFFB7185), btnABottom = Color(0xFFBE123C),
            btnBTop = Color(0xFFF472B6), btnBBottom = Color(0xFF9D174D),
            shoulderTop = Color(0xFFF9A8D4), shoulderBottom = Color(0xFFDB2777),
            pillBg = Color(0xFF881337), labelColor = Color.White, glow = Color(0xFFF472B6),
        ),
        WindosButtonStyle(
            key = "solar",
            labelRes = R.string.btn_style_solar_amber,
            fallbackLabel = "Solar Amber",
            dpadBgTop = Color(0xFF451A03), dpadBgBottom = Color(0xFF1C0A00), dpadBorder = Color(0xFFF59E0B),
            btnATop = Color(0xFFFBBF24), btnABottom = Color(0xFFB45309),
            btnBTop = Color(0xFFFB923C), btnBBottom = Color(0xFFC2410C),
            shoulderTop = Color(0xFF78350F), shoulderBottom = Color(0xFF451A03),
            pillBg = Color(0xFF451A03), labelColor = Color(0xFFFFFBEB), glow = Color(0xFFF59E0B),
        ),
        WindosButtonStyle(
            key = "matrix",
            labelRes = R.string.btn_style_matrix,
            fallbackLabel = "Matrix",
            dpadBgTop = Color(0xFF064E3B), dpadBgBottom = Color(0xFF022C22), dpadBorder = Color(0xFF00FF66),
            btnATop = Color(0xFF10B981), btnABottom = Color(0xFF064E3B),
            btnBTop = Color(0xFF34D399), btnBBottom = Color(0xFF047857),
            shoulderTop = Color(0xFF065F46), shoulderBottom = Color(0xFF022C22),
            pillBg = Color(0xFF022C22), labelColor = Color(0xFFE6FFF0), glow = Color(0xFF00FF66),
        ),
        WindosButtonStyle(
            key = "aurora_glass",
            labelRes = R.string.btn_style_aurora_glass,
            fallbackLabel = "Aurora Glass",
            dpadBgTop = Color(0xAA0F172A), dpadBgBottom = Color(0x881E1B4B), dpadBorder = Color(0xFF2DD4BF),
            btnATop = Color(0xCC2DD4BF), btnABottom = Color(0xAA0D9488),
            btnBTop = Color(0xCCA855F7), btnBBottom = Color(0xAA6D28D9),
            shoulderTop = Color(0xAA1E293B), shoulderBottom = Color(0x880F172A),
            pillBg = Color(0x991E1B4B), labelColor = Color.White, glow = Color(0xFF2DD4BF),
        ),
        WindosButtonStyle(
            key = "tandy_vis",
            fallbackLabel = "Tandy VIS Remote",
            dpadBgTop = Color(0xFF2A2E38), dpadBgBottom = Color(0xFF13161D), dpadBorder = Color(0xFFF59E0B),
            btnATop = Color(0xFFF59E0B), btnABottom = Color(0xFF92400E),
            btnBTop = Color(0xFF38BDF8), btnBBottom = Color(0xFF0369A1),
            shoulderTop = Color(0xFF374151), shoulderBottom = Color(0xFF1F2937),
            pillBg = Color(0xFF111827), labelColor = Color(0xFFFEF3C7), glow = Color(0xFFF59E0B),
        ),
        WindosButtonStyle(
            key = "vfx1_puck",
            fallbackLabel = "Forte VFX1 CyberPuck",
            dpadBgTop = Color(0xFF161D2C), dpadBgBottom = Color(0xFF090D16), dpadBorder = Color(0xFF00E5FF),
            btnATop = Color(0xFF00E5FF), btnABottom = Color(0xFF0E7490),
            btnBTop = Color(0xFF8B5CF6), btnBBottom = Color(0xFF4C1D95),
            shoulderTop = Color(0xFF1E293B), shoulderBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF090D16), labelColor = Color(0xFFE0F2FE), glow = Color(0xFF00E5FF),
        ),
        WindosButtonStyle(
            key = "soviet_cyrillic",
            fallbackLabel = "Iskra / Poisk GOST",
            dpadBgTop = Color(0xFF4A473E), dpadBgBottom = Color(0xFF26241F), dpadBorder = Color(0xFFEF4444),
            btnATop = Color(0xFFDC2626), btnABottom = Color(0xFF7F1D1D),
            btnBTop = Color(0xFF22C55E), btnBBottom = Color(0xFF14532D),
            shoulderTop = Color(0xFF57534E), shoulderBottom = Color(0xFF292524),
            pillBg = Color(0xFF1C1917), labelColor = Color(0xFFFEF2F2), glow = Color(0xFFEF4444),
        ),
        WindosButtonStyle(
            key = "win_nt",
            fallbackLabel = "Windows NT Workstation",
            dpadBgTop = Color(0xFF293847), dpadBgBottom = Color(0xFF16202A), dpadBorder = Color(0xFF14B8A6),
            btnATop = Color(0xFF14B8A6), btnABottom = Color(0xFF0F766E),
            btnBTop = Color(0xFF3B82F6), btnBBottom = Color(0xFF1D4ED8),
            shoulderTop = Color(0xFF334155), shoulderBottom = Color(0xFF1E293B),
            pillBg = Color(0xFF0F172A), labelColor = Color(0xFFF0FDFA), glow = Color(0xFF14B8A6),
        ),
        WindosButtonStyle(
            key = "win_xp_luna",
            fallbackLabel = "Windows XP Luna",
            dpadBgTop = Color(0xFF1D4ED8), dpadBgBottom = Color(0xFF1E3A8A), dpadBorder = Color(0xFF60A5FA),
            btnATop = Color(0xFF22C55E), btnABottom = Color(0xFF15803D),
            btnBTop = Color(0xFF3B82F6), btnBBottom = Color(0xFF1D4ED8),
            shoulderTop = Color(0xFF2563EB), shoulderBottom = Color(0xFF1E40AF),
            pillBg = Color(0xFF172554), labelColor = Color.White, glow = Color(0xFF22C55E),
        ),
        WindosButtonStyle(
            key = "os2_warp",
            fallbackLabel = "IBM OS/2 Warp",
            dpadBgTop = Color(0xFF2A2438), dpadBgBottom = Color(0xFF14101D), dpadBorder = Color(0xFFEC4899),
            btnATop = Color(0xFFEC4899), btnABottom = Color(0xFF9D174D),
            btnBTop = Color(0xFF38BDF8), btnBBottom = Color(0xFF0369A1),
            shoulderTop = Color(0xFF3B2F4F), shoulderBottom = Color(0xFF1F182B),
            pillBg = Color(0xFF14101D), labelColor = Color(0xFFFDF2F8), glow = Color(0xFFEC4899),
        ),
        WindosButtonStyle(
            key = "zemmix_svi",
            fallbackLabel = "Zemmix / SVI Retro",
            dpadBgTop = Color(0xFF2C2F3A), dpadBgBottom = Color(0xFF15171E), dpadBorder = Color(0xFFEF4444),
            btnATop = Color(0xFFEF4444), btnABottom = Color(0xFF991B1B),
            btnBTop = Color(0xFFFBBF24), btnBBottom = Color(0xFFB45309),
            shoulderTop = Color(0xFF374151), shoulderBottom = Color(0xFF1F2937),
            pillBg = Color(0xFF18181B), labelColor = Color.White, glow = Color(0xFFEF4444),
        ),
    )

    fun resolve(key: String?): WindosButtonStyle =
        STYLES.firstOrNull { it.key.equals(key, ignoreCase = true) }
            ?: STYLES.firstOrNull { it.key == "storm_neon" }
            ?: STYLES.first()
}
