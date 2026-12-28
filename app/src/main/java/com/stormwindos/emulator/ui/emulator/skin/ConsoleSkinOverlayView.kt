package com.stormwindos.emulator.ui.emulator.skin

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.stormwindos.emulator.R
import com.stormwindos.emulator.data.WindosPrefs
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.ScreenRectConfig
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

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

    // MS-DOS (12)
    DOS_IBM_5151("dos_ibm_5151", ConsoleSystem.MS_DOS, "IBM 5151 Green Phosphor", 0xFF2B2E28, 0xFF1A1D18, 0xFF22C55E, 0x1622C55E, "IBM PC 5151", SkinChassisStyle.IBM_5150),
    DOS_IBM_5153("dos_ibm_5153", ConsoleSystem.MS_DOS, "IBM 5153 Beige VGA", 0xFFD2CAB8, 0xFF9C9380, 0xFF0EA5E9, 0x00000000, "IBM VGA CRT", SkinChassisStyle.CRT_BEIGE),
    DOS_COMPAQ_AMBER("dos_compaq_amber", ConsoleSystem.MS_DOS, "Compaq Amber Plasma", 0xFF3E3A33, 0xFF23201B, 0xFFF59E0B, 0x18F59E0B, "COMPAQ PORTABLE", SkinChassisStyle.CRT_BEIGE),
    DOS_SB16_GRAPHITE("dos_sb16_graphite", ConsoleSystem.MS_DOS, "Sound Blaster 16 Graphite", 0xFF22252D, 0xFF13151B, 0xFF06B6D4, 0x00000000, "SB16 MULTIMEDIA", SkinChassisStyle.CYBER_CRT),
    DOS_VOODOO_OBSIDIAN("dos_voodoo_obsidian", ConsoleSystem.MS_DOS, "3dfx Voodoo Obsidian", 0xFF14151D, 0xFF0A0B10, 0xFF8B5CF6, 0x00000000, "3DFX VOODOO", SkinChassisStyle.CYBER_CRT),
    DOS_STORM_CYBER("dos_storm_cyber", ConsoleSystem.MS_DOS, "STORM MIDNIGHT CYBER CRT", 0xFF141026, 0xFF0B0818, 0xFF06B6D4, 0x0A06B6D4, "STORM DOS", SkinChassisStyle.CYBER_CRT),
    IBM_PC_5150("ibm_pc_5150", ConsoleSystem.MS_DOS, "IBM PC 5150 Classic", 0xFFD5CEBE, 0xFF9A9282, 0xFF16A34A, 0x0E16A34A, "IBM PC 5150", SkinChassisStyle.IBM_5150),
    FORTE_VFX1_VISOR("forte_vfx1_visor", ConsoleSystem.MS_DOS, "Forte VFX1 CyberGear", 0xFF151923, 0xFF090B11, 0xFF00E5FF, 0x0800E5FF, "FORTE VFX1 VR", SkinChassisStyle.VFX1_VR_VISOR),
    ISKRA_1030("iskra_1030", ConsoleSystem.MS_DOS, "Iskra-1030M", 0xFFCFC8B4, 0xFF7B7668, 0xFF22C55E, 0x1022C55E, "ISKRA-1030", SkinChassisStyle.SOVIET_PC),
    POISK_1("poisk_1", ConsoleSystem.MS_DOS, "Poisk-1", 0xFF31353C, 0xFF1B1E24, 0xFFF59E0B, 0x0A000000, "POISK-1", SkinChassisStyle.SOVIET_PC),
    ELEKTRONIKA_MS1502("elektronika_ms1502", ConsoleSystem.MS_DOS, "Elektronika MS 1502", 0xFFB8B3A6, 0xFF6B675E, 0xFFEF4444, 0x00000000, "ELEKTRONIKA 1502", SkinChassisStyle.SOVIET_PC),
    STORM_RUSSIAN_RETRO("storm_russian_retro", ConsoleSystem.MS_DOS, "STORM RUSSIAN RETRO", 0xFF26181A, 0xFF140B0D, 0xFFF59E0B, 0x08F59E0B, "STORM RETRO PC", SkinChassisStyle.SOVIET_PC),

    // IBM PCjr (10)
    IBM_PCJR_HOME("ibm_pcjr_home", ConsoleSystem.IBM_PCJR, "IBM PCjr 4860 Home", 0xFFE2DDD2, 0xFF5A5854, 0xFFDC2626, 0x00000000, "IBM PCjr", SkinChassisStyle.IBM_PCJR),
    PCJR_CHICLET_CREAM("pcjr_chiclet_cream", ConsoleSystem.IBM_PCJR, "IBM PCjr Chiclet Cream", 0xFFE8E2D4, 0xFFA29B8B, 0xFFEA580C, 0x00000000, "PCjr CHICLET", SkinChassisStyle.IBM_PCJR),
    PCJR_4863_RGB("pcjr_4863_rgb", ConsoleSystem.IBM_PCJR, "IBM 4863 Color RGB", 0xFFD6CFC0, 0xFF7A7467, 0xFF0284C7, 0x00000000, "IBM 4863 RGB", SkinChassisStyle.CRT_BEIGE),
    PCJR_TANDY_1000("pcjr_tandy_1000", ConsoleSystem.IBM_PCJR, "Tandy 1000 3-Voice Cream", 0xFFDAD3C2, 0xFF8C8576, 0xFF16A34A, 0x00000000, "TANDY 3-VOICE", SkinChassisStyle.IBM_PCJR),
    PCJR_TWIN_CART("pcjr_twin_cart", ConsoleSystem.IBM_PCJR, "PCjr Twin-Cartridge Slate", 0xFF343842, 0xFF1A1D24, 0xFFF97316, 0x00000000, "PCjr DUAL SLOT", SkinChassisStyle.IBM_PCJR),
    PCJR_SIERRA_IVORY("pcjr_sierra_ivory", ConsoleSystem.IBM_PCJR, "Sierra 16-Color Ivory", 0xFFE6DFCF, 0xFF9C9484, 0xFF2563EB, 0x00000000, "PCjr 16-COLOR", SkinChassisStyle.CRT_BEIGE),
    PCJR_IR_STEALTH("pcjr_ir_stealth", ConsoleSystem.IBM_PCJR, "PCjr Infrared Stealth", 0xFF1E212B, 0xFF0F1117, 0xFFEF4444, 0x00000000, "PCjr IR LINK", SkinChassisStyle.IBM_PCJR),
    PCJR_COBALT_8088("pcjr_cobalt_8088", ConsoleSystem.IBM_PCJR, "IBM Cobalt 8088", 0xFF1A2842, 0xFF0E1626, 0xFF38BDF8, 0x00000000, "IBM 8088 PCjr", SkinChassisStyle.IBM_PCJR),
    PCJR_STORM_AMBER("pcjr_storm_amber", ConsoleSystem.IBM_PCJR, "STORM PCjr AmberCRT", 0xFF302418, 0xFF18110B, 0xFFF59E0B, 0x12F59E0B, "STORM PCjr AMBER", SkinChassisStyle.IBM_PCJR),
    PCJR_STORM_NEON("pcjr_storm_neon", ConsoleSystem.IBM_PCJR, "STORM PCjr CYBER", 0xFF121528, 0xFF080A16, 0xFF00E5FF, 0x0800E5FF, "STORM PCjr NEON", SkinChassisStyle.CYBER_CRT),

    // Tandy Memorex VIS (10)
    TANDY_VIS_DECK("tandy_vis_deck", ConsoleSystem.TANDY_VIS, "Tandy VIS CD-ROM Deck", 0xFF23262E, 0xFF12141A, 0xFFF59E0B, 0x00000000, "TANDY VIS", SkinChassisStyle.VIS_SETTOP),
    VIS_MEMOREX_MD2500("vis_memorex_md2500", ConsoleSystem.TANDY_VIS, "Memorex MD-2500 Graphite", 0xFF2C303A, 0xFF151820, 0xFF38BDF8, 0x00000000, "MEMOREX MD-2500", SkinChassisStyle.VIS_SETTOP),
    VIS_RADIOSHACK_AV("vis_radioshack_av", ConsoleSystem.TANDY_VIS, "RadioShack Hi-Fi Black", 0xFF181A20, 0xFF0B0C10, 0xFFEF4444, 0x00000000, "RADIOSHACK VIS", SkinChassisStyle.VIS_SETTOP),
    VIS_LASER_EMERALD("vis_laser_emerald", ConsoleSystem.TANDY_VIS, "Tandy VIS Laser Emerald", 0xFF142A26, 0xFF0A1614, 0xFF10B981, 0x00000000, "VIS OPTICAL CD", SkinChassisStyle.VIS_SETTOP),
    VIS_ZENITH_SLATE("vis_zenith_slate", ConsoleSystem.TANDY_VIS, "Zenith Modular Slate", 0xFF383E4B, 0xFF1D2129, 0xFFFBBF24, 0x00000000, "ZENITH VIS", SkinChassisStyle.VIS_SETTOP),
    VIS_LIVINGROOM_SILVER("vis_livingroom_silver", ConsoleSystem.TANDY_VIS, "VIS Living Room Silver", 0xFF949CA8, 0xFF4F5560, 0xFF0EA5E9, 0x00000000, "VIS TV SILVER", SkinChassisStyle.VIS_SETTOP),
    VIS_MEMOREX_BRONZE("vis_memorex_bronze", ConsoleSystem.TANDY_VIS, "Memorex Walnut & Bronze", 0xFF4A3122, 0xFF24160F, 0xFFF59E0B, 0x00000000, "MEMOREX BRONZE", SkinChassisStyle.VIS_SETTOP),
    VIS_MIDNIGHT_IR("vis_midnight_ir", ConsoleSystem.TANDY_VIS, "Tandy VIS Infrared Pro", 0xFF161926, 0xFF0B0D14, 0xFF8B5CF6, 0x00000000, "VIS IR REMOTE", SkinChassisStyle.VIS_SETTOP),
    VIS_STORM_GOLD("vis_storm_gold", ConsoleSystem.TANDY_VIS, "STORM VIS GOLD EDITION", 0xFF241D12, 0xFF120D07, 0xFFF59E0B, 0x08F59E0B, "STORM VIS GOLD", SkinChassisStyle.VIS_SETTOP),
    VIS_STORM_AURORA("vis_storm_aurora", ConsoleSystem.TANDY_VIS, "STORM VIS CYBER DECK", 0xFF111428, 0xFF070914, 0xFF00E5FF, 0x0800E5FF, "STORM VIS CYBER", SkinChassisStyle.CYBER_CRT),

    // MSX (10)
    MSX_SONY_HB75("msx_sony_hb75", ConsoleSystem.MSX, "Sony HitBit HB-75", 0xFF262932, 0xFF14171D, 0xFFEF4444, 0x00000000, "SONY HITBIT MSX", SkinChassisStyle.MSX_DECK),
    MSX_PHILIPS_VG8020("msx_philips_vg8020", ConsoleSystem.MSX, "Philips VG-8020", 0xFF303238, 0xFF1A1B20, 0xFF6366F1, 0x00000000, "PHILIPS MSX", SkinChassisStyle.MSX_DECK),
    MSX_YAMAHA_CX5M("msx_yamaha_cx5m", ConsoleSystem.MSX, "Yamaha CX5M Studio", 0xFF1B1C22, 0xFF101116, 0xFF10B981, 0x00000000, "YAMAHA CX5M", SkinChassisStyle.MSX_DECK),
    MSX_PANASONIC_CF2700("msx_panasonic_cf2700", ConsoleSystem.MSX, "Panasonic CF-2700", 0xFF35383E, 0xFF1E2025, 0xFF38BDF8, 0x00000000, "PANASONIC MSX", SkinChassisStyle.MSX_DECK),
    MSX_CANON_V20("msx_canon_v20", ConsoleSystem.MSX, "Canon V-20 Classic", 0xFF282D38, 0xFF151820, 0xFFEF4444, 0x00000000, "CANON V-20 MSX", SkinChassisStyle.MSX_DECK),
    MSX_TOSHIBA_HX10("msx_toshiba_hx10", ConsoleSystem.MSX, "Toshiba HX-10 Slate", 0xFF373D48, 0xFF1A1E26, 0xFF10B981, 0x00000000, "TOSHIBA HX-10", SkinChassisStyle.MSX_DECK),
    MSX_CASIO_PV7("msx_casio_pv7", ConsoleSystem.MSX, "Casio PV-7 Crimson", 0xFF881B1B, 0xFF3C0A0A, 0xFFFCA5A5, 0x00000000, "CASIO PV-7 MSX", SkinChassisStyle.MSX_DECK),
    MSX_SANYO_MPC100("msx_sanyo_mpc100", ConsoleSystem.MSX, "Sanyo MPC-100 Ivory", 0xFFD4CEC0, 0xFF888276, 0xFF2563EB, 0x00000000, "SANYO MPC-100", SkinChassisStyle.CRT_BEIGE),
    MSX_MITSUBISHI_MLF80("msx_mitsubishi_mlf80", ConsoleSystem.MSX, "Mitsubishi ML-F80 Silver", 0xFF7B8391, 0xFF414752, 0xFFF59E0B, 0x00000000, "MITSUBISHI MSX", SkinChassisStyle.MSX_DECK),
    MSX_STORM_CYBER("msx_storm_cyber", ConsoleSystem.MSX, "STORM MSX1 NEON DECK", 0xFF14112B, 0xFF090717, 0xFF00E5FF, 0x0800E5FF, "STORM MSX1", SkinChassisStyle.CYBER_CRT),

    // MSX2 (10)
    MSX2_SONY_HBF1XD("msx2_sony_hbf1xd", ConsoleSystem.MSX2, "Sony HB-F1XD", 0xFF242731, 0xFF13151C, 0xFF8B5CF6, 0x00000000, "SONY MSX2", SkinChassisStyle.MSX_DECK),
    MSX2_PHILIPS_8250("msx2_philips_8250", ConsoleSystem.MSX2, "Philips NMS 8250", 0xFF3C3B38, 0xFF22211E, 0xFFA855F7, 0x00000000, "NMS 8250 MSX2", SkinChassisStyle.MSX_DECK),
    MSX2_PANASONIC_FSA1("msx2_panasonic_fsa1", ConsoleSystem.MSX2, "Panasonic FS-A1", 0xFF2B2834, 0xFF17151E, 0xFFEC4899, 0x00000000, "NATIONAL FS-A1", SkinChassisStyle.MSX_DECK),
    MSX2_SANYO_WAVY23("msx2_sanyo_wavy23", ConsoleSystem.MSX2, "Sanyo Wavy 23", 0xFF31353D, 0xFF1B1E24, 0xFF22D3EE, 0x00000000, "SANYO MSX2", SkinChassisStyle.MSX_DECK),
    ZEMMIX_V("zemmix_v", ConsoleSystem.MSX2, "Daewoo Zemmix V", 0xFF2A2D36, 0xFF171920, 0xFFEF4444, 0x00000000, "ZEMMIX CPC-51", SkinChassisStyle.ZEMMIX_DECK),
    ZEMMIX_SUPER_V("zemmix_super_v", ConsoleSystem.MSX2, "Daewoo Zemmix Super V", 0xFFD6D3CB, 0xFF7E7B74, 0xFF2563EB, 0x00000000, "ZEMMIX SUPER V", SkinChassisStyle.ZEMMIX_DECK),
    ZEMMIX_TURBO("zemmix_turbo", ConsoleSystem.MSX2, "Daewoo Zemmix Turbo", 0xFF1F222A, 0xFF111319, 0xFFF59E0B, 0x00000000, "ZEMMIX TURBO", SkinChassisStyle.ZEMMIX_DECK),
    MSX2_PHILIPS_8280("msx2_philips_8280", ConsoleSystem.MSX2, "Philips NMS 8280", 0xFF232734, 0xFF10131C, 0xFF38BDF8, 0x00000000, "NMS 8280 MSX2", SkinChassisStyle.MSX_DECK),
    MSX2_SONY_HBF900("msx2_sony_hbf900", ConsoleSystem.MSX2, "Sony HB-F900 Video", 0xFF2D313B, 0xFF171A21, 0xFF60A5FA, 0x00000000, "SONY HB-F900", SkinChassisStyle.MSX_DECK),
    MSX2_STORM_VIOLET("msx2_storm_violet", ConsoleSystem.MSX2, "STORM MSX2 ULTRA", 0xFF191230, 0xFF0C081A, 0xFFA855F7, 0x08A855F7, "STORM MSX2", SkinChassisStyle.CYBER_CRT),

    // MSX2+ (10)
    MSX2P_PANASONIC_WX("msx2p_panasonic_wx", ConsoleSystem.MSX2_PLUS, "Panasonic FS-A1WX", 0xFF21242D, 0xFF12141B, 0xFFD946EF, 0x00000000, "FS-A1WX MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_SONY_XV("msx2p_sony_xv", ConsoleSystem.MSX2_PLUS, "Sony HB-F1XV", 0xFF1C1F28, 0xFF0E1016, 0xFFF43F5E, 0x00000000, "SONY HB-F1XV", SkinChassisStyle.MSX_DECK),
    MSX2P_SANYO_70FD("msx2p_sanyo_70fd", ConsoleSystem.MSX2_PLUS, "Sanyo PHC-70FD", 0xFF2B2E36, 0xFF181A20, 0xFFA78BFA, 0x00000000, "SANYO MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_YJK_NEON("msx2p_yjk_neon", ConsoleSystem.MSX2_PLUS, "MSX2+ YJK Neon", 0xFF1A112B, 0xFF0E091A, 0xFFE879F9, 0x00000000, "V9958 YJK", SkinChassisStyle.CYBER_CRT),
    MSX2P_PANASONIC_WSX("msx2p_panasonic_wsx", ConsoleSystem.MSX2_PLUS, "Panasonic FS-A1WSX", 0xFF272A36, 0xFF12141C, 0xFF38BDF8, 0x00000000, "FS-A1WSX MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_SONY_XDJ("msx2p_sony_xdj", ConsoleSystem.MSX2_PLUS, "Sony HB-F1XDJ", 0xFF1F1C2E, 0xFF0D0B17, 0xFF818CF8, 0x00000000, "SONY HB-F1XDJ", SkinChassisStyle.MSX_DECK),
    MSX2P_PANASONIC_FX("msx2p_panasonic_fx", ConsoleSystem.MSX2_PLUS, "Panasonic FS-A1FX", 0xFF181B22, 0xFF0B0D12, 0xFF22C55E, 0x00000000, "FS-A1FX MSX2+", SkinChassisStyle.MSX_DECK),
    MSX2P_SANYO_WAVY35("msx2p_sanyo_wavy35", ConsoleSystem.MSX2_PLUS, "Sanyo Wavy PHC-35J", 0xFF333642, 0xFF1A1C24, 0xFFFB7185, 0x00000000, "SANYO PHC-35J", SkinChassisStyle.MSX_DECK),
    MSX2P_V9958_COBALT("msx2p_v9958_cobalt", ConsoleSystem.MSX2_PLUS, "V9958 Cobalt Studio", 0xFF172542, 0xFF0C1426, 0xFF60A5FA, 0x00000000, "V9958 STUDIO", SkinChassisStyle.MSX_DECK),
    MSX2P_STORM_AURORA("msx2p_storm_aurora", ConsoleSystem.MSX2_PLUS, "STORM AURORA MSX2+", 0xFF120D29, 0xFF060414, 0xFF00E5FF, 0x0800E5FF, "STORM MSX2+", SkinChassisStyle.CYBER_CRT),

    // MSX Turbo R (10)
    TR_PANASONIC_ST("tr_panasonic_st", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1ST", 0xFF2F333B, 0xFF1B1E24, 0xFFF59E0B, 0x00000000, "TURBO R A1ST", SkinChassisStyle.MSX_DECK),
    TR_PANASONIC_GT("tr_panasonic_gt", ConsoleSystem.MSX_TURBO_R, "Panasonic FS-A1GT", 0xFF191B20, 0xFF0D0E12, 0xFFFBBF24, 0x00000000, "TURBO R A1GT", SkinChassisStyle.MSX_DECK),
    TR_R800_CARBON("tr_r800_carbon", ConsoleSystem.MSX_TURBO_R, "R800 Carbon Edition", 0xFF1E1F24, 0xFF111216, 0xFFFB923C, 0x00000000, "R800 28.6 MHZ", SkinChassisStyle.MSX_DECK),
    TR_STORM_VIOLET("tr_storm_violet", ConsoleSystem.MSX_TURBO_R, "STORM TURBO R VIOLET", 0xFF1A1230, 0xFF0F0A1F, 0xFFF59E0B, 0x00000000, "STORM TURBO R", SkinChassisStyle.CYBER_CRT),
    TR_A1GT_MIDI("tr_a1gt_midi", ConsoleSystem.MSX_TURBO_R, "FS-A1GT MIDI Champagne", 0xFF3E382E, 0xFF1F1C16, 0xFFEC4899, 0x00000000, "A1GT MIDI PRO", SkinChassisStyle.MSX_DECK),
    TR_R800_TITANIUM("tr_r800_titanium", ConsoleSystem.MSX_TURBO_R, "R800 28MHz Titanium", 0xFF475569, 0xFF1E293B, 0xFF38BDF8, 0x00000000, "R800 TITANIUM", SkinChassisStyle.MSX_DECK),
    TR_PCM_CRIMSON("tr_pcm_crimson", ConsoleSystem.MSX_TURBO_R, "Turbo R PCM Crimson", 0xFF3A1620, 0xFF1C090E, 0xFFF43F5E, 0x00000000, "TURBO R PCM", SkinChassisStyle.MSX_DECK),
    TR_ASCII_OBSIDIAN("tr_ascii_obsidian", ConsoleSystem.MSX_TURBO_R, "ASCII R800 Obsidian", 0xFF15171E, 0xFF090A0F, 0xFFE879F9, 0x00000000, "ASCII R800", SkinChassisStyle.MSX_DECK),
    TR_GUNMETAL_LAB("tr_gunmetal_lab", ConsoleSystem.MSX_TURBO_R, "Turbo R Gunmetal DevLab", 0xFF282D35, 0xFF14171D, 0xFF22C55E, 0x00000000, "TURBO R DEV", SkinChassisStyle.MSX_DECK),
    TR_STORM_AURORA("tr_storm_aurora", ConsoleSystem.MSX_TURBO_R, "STORM TURBO R AURORA", 0xFF1A0A22, 0xFF08030E, 0xFFEC4899, 0x08EC4899, "STORM R800", SkinChassisStyle.CYBER_CRT),

    // SpectraVideo SV-318/328 (10)
    SVI_318_CLASSIC("svi_318_classic", ConsoleSystem.SPECTRAVIDEO_SV318, "Spectravideo SVI-318", 0xFF1F2127, 0xFF111317, 0xFFDC2626, 0x00000000, "SVI-318", SkinChassisStyle.SVI_WEDGE),
    SVI_328_PRO("svi_328_pro", ConsoleSystem.SPECTRAVIDEO_SV318, "Spectravideo SVI-328 Pro", 0xFF282C34, 0xFF16191F, 0xFF06B6D4, 0x00000000, "SVI-328 MKII", SkinChassisStyle.SVI_WEDGE),
    SVI_318_MK2("svi_318_mk2", ConsoleSystem.SPECTRAVIDEO_SV318, "SpectraVideo SVI-318 MKII", 0xFF272930, 0xFF131519, 0xFFF97316, 0x00000000, "SVI-318 MKII", SkinChassisStyle.SVI_WEDGE),
    SVI_328_MK2("svi_328_mk2", ConsoleSystem.SPECTRAVIDEO_SV318, "SpectraVideo SVI-328 Black", 0xFF181A20, 0xFF0A0B0F, 0xFFF59E0B, 0x00000000, "SVI-328 PRO", SkinChassisStyle.SVI_WEDGE),
    SVI_728_MSX("svi_728_msx", ConsoleSystem.SPECTRAVIDEO_SV318, "SpectraVideo SVI-728", 0xFF333742, 0xFF181A22, 0xFF38BDF8, 0x00000000, "SVI-728 SYSTEM", SkinChassisStyle.SVI_WEDGE),
    SVI_738_XPRESS("svi_738_xpress", ConsoleSystem.SPECTRAVIDEO_SV318, "SVI-738 X'Press Portable", 0xFF3C3E45, 0xFF1E2026, 0xFF22C55E, 0x00000000, "SVI-738 XPRESS", SkinChassisStyle.SVI_WEDGE),
    SVI_601_EXPANDER("svi_601_expander", ConsoleSystem.SPECTRAVIDEO_SV318, "SVI-601 Super Expander", 0xFF242833, 0xFF12151C, 0xFFA855F7, 0x00000000, "SVI-601 RIG", SkinChassisStyle.SVI_WEDGE),
    SVI_NORDIC_AMBER("svi_nordic_amber", ConsoleSystem.SPECTRAVIDEO_SV318, "SVI Nordic Amber", 0xFF38291B, 0xFF1A130B, 0xFFF59E0B, 0x10F59E0B, "SVI NORDIC", SkinChassisStyle.SVI_WEDGE),
    SVI_STORM_EMBER("svi_storm_ember", ConsoleSystem.SPECTRAVIDEO_SV318, "STORM SVI EMBER FORGE", 0xFF2B1410, 0xFF140907, 0xFFEA580C, 0x08EA580C, "STORM SVI EMBER", SkinChassisStyle.SVI_WEDGE),
    SVI_STORM_CYBER("svi_storm_cyber", ConsoleSystem.SPECTRAVIDEO_SV318, "STORM SVI CYBER WEDGE", 0xFF121528, 0xFF070914, 0xFF00E5FF, 0x0800E5FF, "STORM SVI NEON", SkinChassisStyle.CYBER_CRT),

    // Windows 3x (10)
    WIN3X_BEIGE("win3x_beige", ConsoleSystem.WINDOWS_3X, "Windows 3.11 Beige CRT", 0xFFD6CFC0, 0xFFA8A090, 0xFF14B8A6, 0x00000000, "WINDOWS 3.11", SkinChassisStyle.CRT_BEIGE),
    WIN3X_PROGMAN("win3x_progman", ConsoleSystem.WINDOWS_3X, "Program Manager Teal", 0xFF1D3B3F, 0xFF102528, 0xFF2DD4BF, 0x00000000, "PROGMAN 3.1", SkinChassisStyle.WIN_BEZEL),
    WIN3X_THINKPAD("win3x_thinkpad", ConsoleSystem.WINDOWS_3X, "IBM ThinkPad 700C", 0xFF1A1C20, 0xFF0E1013, 0xFFEF4444, 0x00000000, "THINKPAD 700C", SkinChassisStyle.WIN_BEZEL),
    WIN3X_DESKPRO("win3x_deskpro", ConsoleSystem.WINDOWS_3X, "Compaq Deskpro 486", 0xFFC5BFB0, 0xFF8E887B, 0xFF0D9488, 0x00000000, "DESKPRO 486", SkinChassisStyle.CRT_BEIGE),
    WIN3X_AST_BRAVO("win3x_ast_bravo", ConsoleSystem.WINDOWS_3X, "AST Bravo 486DX2", 0xFFCEC7B6, 0xFF918B7D, 0xFF0284C7, 0x00000000, "AST BRAVO 486", SkinChassisStyle.CRT_BEIGE),
    WIN3X_DELL_486("win3x_dell_486", ConsoleSystem.WINDOWS_3X, "Dell Dimension 486", 0xFF334155, 0xFF182230, 0xFF38BDF8, 0x00000000, "DELL 486DX", SkinChassisStyle.WIN_BEZEL),
    WIN3X_GATEWAY_2000("win3x_gateway_2000", ConsoleSystem.WINDOWS_3X, "Gateway 2000 CrystalScan", 0xFFDAD4C8, 0xFF948E82, 0xFF16A34A, 0x00000000, "GATEWAY 2000", SkinChassisStyle.CRT_BEIGE),
    WIN3X_WORKGROUPS("win3x_workgroups", ConsoleSystem.WINDOWS_3X, "Workgroups 3.11 Slate", 0xFF263344, 0xFF121A24, 0xFF22D3EE, 0x00000000, "WFW 3.11", SkinChassisStyle.WIN_BEZEL),
    WIN3X_HOTDOG("win3x_hotdog", ConsoleSystem.WINDOWS_3X, "Hotdog Stand Retro", 0xFF991B1B, 0xFF520A0A, 0xFFFACC15, 0x00000000, "WIN 3.1 RETRO", SkinChassisStyle.WIN_BEZEL),
    WIN3X_STORM_TEAL("win3x_storm_teal", ConsoleSystem.WINDOWS_3X, "STORM WIN3X AURORA", 0xFF0D202A, 0xFF061017, 0xFF00E5FF, 0x0800E5FF, "STORM WIN 3X", SkinChassisStyle.CYBER_CRT),

    // Windows 9x (10)
    WIN9X_WIN95_CRT("win9x_win95_crt", ConsoleSystem.WINDOWS_9X, "Windows 95 Teal CRT", 0xFF1A3A3A, 0xFF0E2323, 0xFF38BDF8, 0x00000000, "WINDOWS 95", SkinChassisStyle.WIN_BEZEL),
    WIN9X_WIN95_OSR2("win9x_win95_osr2", ConsoleSystem.WINDOWS_9X, "Windows 95 OSR2 Tower", 0xFFC8C2B4, 0xFF8C8678, 0xFF0284C7, 0x00000000, "WINDOWS 95 OSR2", SkinChassisStyle.CRT_BEIGE),
    WIN9X_WIN98_GOLD("win9x_win98_gold", ConsoleSystem.WINDOWS_9X, "Windows 98 Gold Edition", 0xFF283446, 0xFF141C28, 0xFFF59E0B, 0x00000000, "WINDOWS 98", SkinChassisStyle.WIN_BEZEL),
    WIN9X_WIN98_SE("win9x_win98_se", ConsoleSystem.WINDOWS_9X, "Windows 98 SE Monitor", 0xFF243447, 0xFF131D29, 0xFF3B82F6, 0x00000000, "WINDOWS 98 SE", SkinChassisStyle.WIN_BEZEL),
    WIN9X_VOODOO2("win9x_voodoo2", ConsoleSystem.WINDOWS_9X, "Pentium II Voodoo2 Rig", 0xFF181A22, 0xFF0C0D12, 0xFF60A5FA, 0x00000000, "PENTIUM II 3DFX", SkinChassisStyle.WIN_BEZEL),
    WIN9X_TRINITRON("win9x_trinitron", ConsoleSystem.WINDOWS_9X, "Sony Trinitron FD Silver", 0xFF8E959E, 0xFF535860, 0xFF2563EB, 0x00000000, "SONY TRINITRON", SkinChassisStyle.WIN_BEZEL),
    WIN9X_COMPAQ_PRESARIO("win9x_compaq_presario", ConsoleSystem.WINDOWS_9X, "Compaq Presario MMX", 0xFF363C46, 0xFF1D2129, 0xFF10B981, 0x00000000, "COMPAQ PRESARIO", SkinChassisStyle.WIN_BEZEL),
    WIN9X_AWE64_STUDIO("win9x_awe64_studio", ConsoleSystem.WINDOWS_9X, "Sound Blaster AWE64 Rig", 0xFF2A261E, 0xFF15130E, 0xFFFBBF24, 0x00000000, "AWE64 STUDIO", SkinChassisStyle.WIN_BEZEL),
    WIN9X_IBM_APTIVA("win9x_ibm_aptiva", ConsoleSystem.WINDOWS_9X, "IBM Aptiva Black Tower", 0xFF1C1F26, 0xFF0D0F14, 0xFF38BDF8, 0x00000000, "IBM APTIVA 9X", SkinChassisStyle.WIN_BEZEL),
    WIN9X_STORM_AURORA("win9x_storm_aurora", ConsoleSystem.WINDOWS_9X, "STORM WIN9X AURORA GLASS", 0xFF141026, 0xFF0B0818, 0xFF8B5CF6, 0x00000000, "STORM WIN 9X", SkinChassisStyle.CYBER_CRT);

    fun localizedLabel(context: Context): String =
        if (this == NONE) context.getString(R.string.skin_none) else displayTitle

    companion object {
        fun fromKey(key: String?, system: ConsoleSystem): WindosSkinId {
            if (key == "none") return NONE
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
                ?: entries.firstOrNull { it.system == system }
                ?: DOS_STORM_CYBER
        }

        fun skinsForSystem(system: ConsoleSystem): List<WindosSkinId> =
            listOf(NONE) + entries.filter { it.system == system }
    }
}


data class Skin3DCutout(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

internal data class Skin3DManifestEntry(
    val id: String,
    val platform: String,
    val style: String,
    val assetFile: String,
    val portraitAssetFile: String,
    val landscapeAssetFile: String,
    val dual: Boolean,
    val cutout: Skin3DCutout?,
    val landscapeCutout: Skin3DCutout?,
)

object Skin3DRepository {
    val STYLES: List<String> = listOf(
        "classic_3d",
        "pearl_white_3d",
        "cobalt_matte_3d",
        "obsidian_3d",
        "atomic_smoke_3d",
    )

    private val bitmapCache = android.util.LruCache<String, ImageBitmap>(24)
    @Volatile private var manifestCache: Map<String, Skin3DManifestEntry>? = null

    fun is3DStyleKey(key: String?): Boolean {
        if (key.isNullOrBlank()) return false
        val low = key.trim().lowercase()
        return low in STYLES || STYLES.any { low.endsWith("__$it") }
    }

    fun styleTitleRes(style: String): Int = when (style.lowercase()) {
        "pearl_white_3d" -> R.string.skin_3d_pearl_white
        "cobalt_matte_3d" -> R.string.skin_3d_cobalt_matte
        "obsidian_3d" -> R.string.skin_3d_obsidian
        "atomic_smoke_3d" -> R.string.skin_3d_atomic_smoke
        else -> R.string.skin_3d_classic
    }

    fun extractStyle(skinKey: String?): String {
        val low = skinKey?.trim()?.lowercase().orEmpty()
        for (st in STYLES) {
            if (low == st || low.endsWith("__$st")) return st
        }
        return when {
            listOf("white", "pearl", "silver", "light", "beige").any { it in low } -> "pearl_white_3d"
            listOf("blue", "cobalt", "indigo", "cyan", "glacier", "ice", "teal", "sky", "aqua", "mint").any { it in low } -> "cobalt_matte_3d"
            listOf("black", "matte", "obsidian", "carbon", "graphite", "dark", "deluxe", "midnight").any { it in low } -> "obsidian_3d"
            listOf("clear", "transparent", "crystal", "atomic", "smoke", "aurora", "neon", "style").any { it in low } -> "atomic_smoke_3d"
            else -> "classic_3d"
        }
    }

    fun resolvePlatformDir(system: ConsoleSystem?, skinKey: String? = null): String {
        return when (system) {
            ConsoleSystem.SPECTRAVIDEO_SV318 -> "spectravideo"
            ConsoleSystem.MSX -> "msx"
            ConsoleSystem.MSX2 -> "msx2"
            ConsoleSystem.MSX2_PLUS -> "msx2_plus"
            ConsoleSystem.MSX_TURBO_R -> "msx_turbo_r"
            ConsoleSystem.WINDOWS_3X -> "windows_3x"
            ConsoleSystem.WINDOWS_9X -> "windows_9x"
            ConsoleSystem.IBM_PCJR -> "ibm_pcjr"
            ConsoleSystem.TANDY_VIS -> "tandy_vis"
            else -> "ms_dos"
        }
    }

    fun displayLabel(context: Context, system: ConsoleSystem, skinKey: String?): String {
        if (is3DStyleKey(skinKey)) {
            return context.getString(styleTitleRes(extractStyle(skinKey)))
        }
        return WindosSkinId.fromKey(skinKey, system).localizedLabel(context)
    }

    private fun ensureManifest(context: Context): Map<String, Skin3DManifestEntry> {
        manifestCache?.let { return it }
        val parsed = runCatching {
            val raw = context.assets.open("skins3d/skins3d_manifest.json").bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(raw)
            val arr = root.optJSONArray("skins") ?: org.json.JSONArray()
            val map = LinkedHashMap<String, Skin3DManifestEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val plat = obj.optString("platform").trim()
                val style = obj.optString("style").trim()
                val asset = obj.optString("assetFile").trim()
                if (plat.isEmpty() || style.isEmpty() || asset.isEmpty()) continue
                val cArr = obj.optJSONArray("cutouts")
                val c0 = cArr?.optJSONObject(0)?.let {
                    Skin3DCutout(
                        left = it.optDouble("left", 0.06).toFloat(),
                        top = it.optDouble("top", 0.11).toFloat(),
                        right = it.optDouble("right", 0.94).toFloat(),
                        bottom = it.optDouble("bottom", 0.41).toFloat(),
                    )
                }
                val lArr = obj.optJSONArray("landscapeCutouts")
                val l0 = lArr?.optJSONObject(0)?.let {
                    Skin3DCutout(
                        left = it.optDouble("left", 0.185).toFloat(),
                        top = it.optDouble("top", 0.08).toFloat(),
                        right = it.optDouble("right", 0.815).toFloat(),
                        bottom = it.optDouble("bottom", 0.92).toFloat(),
                    )
                }
                val entry = Skin3DManifestEntry(
                    id = obj.optString("id", "${plat}__${style}"),
                    platform = plat,
                    style = style,
                    assetFile = asset,
                    portraitAssetFile = obj.optString("portraitAssetFile", asset).trim().ifEmpty { asset },
                    landscapeAssetFile = obj.optString("landscapeAssetFile", asset).trim().ifEmpty { asset },
                    dual = obj.optBoolean("dual", false),
                    cutout = c0,
                    landscapeCutout = l0,
                )
                map["$plat/$style"] = entry
            }
            map
        }.getOrElse { emptyMap() }
        if (parsed.isNotEmpty()) {
            manifestCache = parsed
        }
        return parsed
    }

    fun getCutout(
        context: Context,
        platformDir: String,
        style: String,
        isLandscape: Boolean,
    ): Skin3DCutout {
        val entry = ensureManifest(context)["$platformDir/$style"]
        return if (isLandscape) {
            entry?.landscapeCutout ?: Skin3DCutout(0.185f, 0.08f, 0.815f, 0.92f)
        } else {
            entry?.cutout ?: Skin3DCutout(0.0597f, 0.1125f, 0.9403f, 0.41f)
        }
    }

    fun loadSkinBitmap(
        context: Context,
        platformDir: String,
        style: String,
        isLandscape: Boolean = true,
    ): ImageBitmap? {
        val orient = if (isLandscape) "L" else "P"
        val cacheKey = "$platformDir/$style|$orient"
        bitmapCache.get(cacheKey)?.let { return it }
        val manifest = ensureManifest(context)
        val entry = manifest["$platformDir/$style"]
        val candidatePath = if (isLandscape) {
            entry?.landscapeAssetFile ?: entry?.assetFile ?: "$platformDir/$style.webp"
        } else {
            entry?.portraitAssetFile ?: entry?.assetFile ?: "$platformDir/${style}_portrait.webp"
        }
        val bmp = runCatching {
            context.assets.open("skins3d/$candidatePath").use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull() ?: runCatching {
            context.assets.open("skins3d/$platformDir/$style.webp").use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull() ?: return null
        bmp.prepareToDraw()
        bitmapCache.put(cacheKey, bmp)
        return bmp
    }
}

@Composable
fun ConsoleSkinOverlayView(
    skin: WindosSkinId,
    screenRect: ScreenRectConfig,
    isLandscape: Boolean,
    dimmingPct: Int,
    modifier: Modifier = Modifier,
    skinKeyOverride: String? = null,
    resolvedScreenRect: Rect? = null,
) {
    if (skin == WindosSkinId.NONE && !Skin3DRepository.is3DStyleKey(skinKeyOverride)) return
    val context = LocalContext.current
    val effectiveKey = skinKeyOverride?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) } ?: skin.key
    val platformDir = remember(skin.system, effectiveKey) {
        Skin3DRepository.resolvePlatformDir(skin.system, effectiveKey)
    }
    val style3D = remember(effectiveKey) { Skin3DRepository.extractStyle(effectiveKey) }
    val webpSkinBitmap by produceState<ImageBitmap?>(initialValue = null, platformDir, style3D, isLandscape) {
        value = withContext(Dispatchers.IO) {
            Skin3DRepository.loadSkinBitmap(context, platformDir, style3D, isLandscape)
        }
    }
    val skinCutout = remember(platformDir, style3D, isLandscape) {
        Skin3DRepository.getCutout(context, platformDir, style3D, isLandscape)
    }
    val alpha = (dimmingPct.coerceIn(20, 100) / 100f)
    val phosphorMode = WindosPrefs.monitorPhosphorState.value

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wInt = constraints.maxWidth
        val hInt = constraints.maxHeight
        if (wInt <= 1 || hInt <= 1) return@BoxWithConstraints
        val w = wInt.toFloat()
        val h = hInt.toFloat()

        val holeRect = remember(w, h, screenRect, isLandscape, resolvedScreenRect) {
            if (resolvedScreenRect != null && resolvedScreenRect.width > 8f && resolvedScreenRect.height > 8f) {
                resolvedScreenRect
            } else {
                val hw = w * screenRect.widthFraction.coerceIn(0.3f, 0.98f)
                val hh = h * screenRect.heightFraction.coerceIn(0.25f, 0.96f)
                val cx = w * screenRect.centerX
                val cy = h * screenRect.centerY
                Rect(cx - hw / 2f, cy - hh / 2f, cx + hw / 2f, cy + hh / 2f)
            }
        }
        val cornerR = when (skin.chassisStyle) {
            SkinChassisStyle.VFX1_VR_VISOR -> 34f
            SkinChassisStyle.SOVIET_PC, SkinChassisStyle.IBM_5150 -> 10f
            else -> 18f
        }

        val cachedChassisBitmap by produceState<ImageBitmap?>(
            initialValue = null,
            skin, wInt, hInt, holeRect, dimmingPct, webpSkinBitmap,
        ) {
            delay(48L)
            val rendered = withContext(Dispatchers.Default) {
                val bmp = ImageBitmap(wInt, hInt, ImageBitmapConfig.Argb8888)
                val offCanvas = ComposeCanvas(bmp)
                val drawScope = CanvasDrawScope()
                drawScope.draw(
                    density = density,
                    layoutDirection = layoutDirection,
                    canvas = offCanvas,
                    size = Size(w, h),
                ) {
                    val outerCol = Color(skin.bezelOuterColor).copy(alpha = alpha)
                    val innerCol = Color(skin.bezelInnerColor).copy(alpha = alpha)
                    val accentCol = Color(skin.accentColor).copy(alpha = alpha)
                    val holePath = Path().apply {
                        addRoundRect(RoundRect(holeRect, CornerRadius(cornerR, cornerR)))
                    }
                    val photoBmp = webpSkinBitmap
                    clipPath(holePath, clipOp = ClipOp.Difference) {
                        if (photoBmp != null) {
                            drawSkin3DWebpFrame(
                                bmp = photoBmp,
                                cw = wInt,
                                ch = hInt,
                                screenRect = holeRect,
                                cutout = skinCutout,
                                dimFactor = alpha,
                            )
                        } else {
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
                                        typeface = android.graphics.Typeface.create(
                                            android.graphics.Typeface.MONOSPACE,
                                            android.graphics.Typeface.BOLD,
                                        )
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
                    }
                }
                bmp.prepareToDraw()
                bmp
            }
            value = rendered
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            cachedChassisBitmap?.let { drawImage(it) }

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

private fun DrawScope.drawSkin3DWebpFrame(
    bmp: ImageBitmap,
    cw: Int,
    ch: Int,
    screenRect: Rect,
    cutout: Skin3DCutout,
    dimFactor: Float,
) {
    val bw = bmp.width.coerceAtLeast(4)
    val bh = bmp.height.coerceAtLeast(4)
    val cutL = cutout.left.coerceIn(0.01f, 0.45f)
    val cutR = cutout.right.coerceIn(0.55f, 0.99f)
    val cutT = cutout.top.coerceIn(0.01f, 0.45f)
    val cutB = cutout.bottom.coerceIn(0.25f, 0.98f)

    val srcCutL = (bw * cutL).roundToInt().coerceIn(4, bw / 2 - 4)
    val srcCutR = (bw * cutR).roundToInt().coerceIn(bw / 2 + 4, bw - 4)
    val srcCutT = (bh * cutT).roundToInt().coerceIn(4, bh / 2)
    val srcCutB = (bh * cutB).roundToInt().coerceIn(srcCutT + 4, bh - 4)

    val dstL = screenRect.left.roundToInt().coerceIn(0, cw)
    val dstR = screenRect.right.roundToInt().coerceIn(dstL, cw)
    val dstT = screenRect.top.roundToInt().coerceIn(0, ch)
    val dstB = screenRect.bottom.roundToInt().coerceIn(dstT, ch)
    val dstRightW = (cw - dstR).coerceAtLeast(0)
    val dstBotH = (ch - dstB).coerceAtLeast(0)
    val midDstW = (dstR - dstL).coerceAtLeast(0)
    val midSrcW = (srcCutR - srcCutL).coerceAtLeast(1)
    val midDstH = (dstB - dstT).coerceAtLeast(0)
    val midSrcH = (srcCutB - srcCutT).coerceAtLeast(1)

    val dimFilter = if (dimFactor < 0.999f) {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(dimFactor, dimFactor, dimFactor, 1f) })
    } else null

    drawRect(color = Color(0xFF06080E), size = Size(cw.toFloat(), ch.toFloat()))
    if (dstL > 0 && dstT > 0) drawImage(bmp, IntOffset.Zero, IntSize(srcCutL, srcCutT), IntOffset.Zero, IntSize(dstL, dstT), colorFilter = dimFilter)
    if (midDstW > 0 && dstT > 0) drawImage(bmp, IntOffset(srcCutL, 0), IntSize(midSrcW, srcCutT), IntOffset(dstL, 0), IntSize(midDstW, dstT), colorFilter = dimFilter)
    if (dstRightW > 0 && dstT > 0) drawImage(bmp, IntOffset(srcCutR, 0), IntSize((bw - srcCutR).coerceAtLeast(1), srcCutT), IntOffset(dstR, 0), IntSize(dstRightW, dstT), colorFilter = dimFilter)
    if (dstL > 0 && midDstH > 0) drawImage(bmp, IntOffset(0, srcCutT), IntSize(srcCutL, midSrcH), IntOffset(0, dstT), IntSize(dstL, midDstH), colorFilter = dimFilter)
    if (dstRightW > 0 && midDstH > 0) drawImage(bmp, IntOffset(srcCutR, srcCutT), IntSize((bw - srcCutR).coerceAtLeast(1), midSrcH), IntOffset(dstR, dstT), IntSize(dstRightW, midDstH), colorFilter = dimFilter)
    if (dstL > 0 && dstBotH > 0) drawImage(bmp, IntOffset(0, srcCutB), IntSize(srcCutL, (bh - srcCutB).coerceAtLeast(1)), IntOffset(0, dstB), IntSize(dstL, dstBotH), colorFilter = dimFilter)
    if (midDstW > 0 && dstBotH > 0) drawImage(bmp, IntOffset(srcCutL, srcCutB), IntSize(midSrcW, (bh - srcCutB).coerceAtLeast(1)), IntOffset(dstL, dstB), IntSize(midDstW, dstBotH), colorFilter = dimFilter)
    if (dstRightW > 0 && dstBotH > 0) drawImage(bmp, IntOffset(srcCutR, srcCutB), IntSize((bw - srcCutR).coerceAtLeast(1), (bh - srcCutB).coerceAtLeast(1)), IntOffset(dstR, dstB), IntSize(dstRightW, dstBotH), colorFilter = dimFilter)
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
