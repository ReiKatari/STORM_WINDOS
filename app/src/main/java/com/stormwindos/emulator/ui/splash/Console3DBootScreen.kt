package com.stormwindos.emulator.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.ui.common.stormAllSystemBarsPadding
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import kotlinx.coroutines.delay

private enum class BootChassisKind {
    CRT_DESKTOP,
    SOVIET_CRT,
    TANDY_VIS_DECK,
    VFX1_VR_VISOR,
    MSX_KEYBOARD_DECK,
    ZEMMIX_CONSOLE,
    SVI_COMPUTER,
    WINDOWS_WORKSTATION,
}

private data class SystemBootSpec(
    val title: String,
    val subtitle: String,
    val archBadge: String,
    val bayLabel: String,
    val statusChip: String,
    val chassisKind: BootChassisKind,
    val primaryColor: Color,
    val secondaryColor: Color,
    val screenTint: Color,
    val chassisTop: Color,
    val chassisBottom: Color,
    val isOs2Motif: Boolean = false,
)

private fun resolveSystemBootSpec(system: ConsoleSystem): SystemBootSpec = when (system) {
    ConsoleSystem.MS_DOS -> SystemBootSpec(
        title = "Microsoft MS-DOS",
        subtitle = "DOS 6.22 | VGA | Sound Blaster 16",
        archBadge = "x86 386/486",
        bayLabel = "5.25\" / 3.5\" FDD",
        statusChip = "TURBO",
        chassisKind = BootChassisKind.CRT_DESKTOP,
        primaryColor = Color(0xFF06B6D4),
        secondaryColor = Color(0xFF3B82F6),
        screenTint = Color(0xFF061626),
        chassisTop = Color(0xFF1E293B),
        chassisBottom = Color(0xFF090D16),
    )
    ConsoleSystem.IBM_PC -> SystemBootSpec(
        title = "IBM PC / XT 5150",
        subtitle = "Intel 8088 | CGA / EGA | PC Speaker",
        archBadge = "x86 8088",
        bayLabel = "DUAL 5.25\" FDD",
        statusChip = "640K OK",
        chassisKind = BootChassisKind.CRT_DESKTOP,
        primaryColor = Color(0xFF0EA5E9),
        secondaryColor = Color(0xFF38BDF8),
        screenTint = Color(0xFF061928),
        chassisTop = Color(0xFF243040),
        chassisBottom = Color(0xFF0D131D),
    )
    ConsoleSystem.IBM_PCJR -> SystemBootSpec(
        title = "IBM PCjr 4860",
        subtitle = "16-Color TGA | SN76496 3-Voice",
        archBadge = "x86 PCJR",
        bayLabel = "CART + 5.25\" BAY",
        statusChip = "PCJR",
        chassisKind = BootChassisKind.CRT_DESKTOP,
        primaryColor = Color(0xFF0284C7),
        secondaryColor = Color(0xFF7DD3FC),
        screenTint = Color(0xFF071B2C),
        chassisTop = Color(0xFF1E2E42),
        chassisBottom = Color(0xFF0A111B),
    )
    ConsoleSystem.TANDY_VIS -> SystemBootSpec(
        title = "Tandy / Memorex VIS",
        subtitle = "Modular Windows | CD-ROM Multimedia",
        archBadge = "x86 VIS",
        bayLabel = "CD-ROM TRAY",
        statusChip = "CD AUDIO",
        chassisKind = BootChassisKind.TANDY_VIS_DECK,
        primaryColor = Color(0xFFEC4899),
        secondaryColor = Color(0xFFF472B6),
        screenTint = Color(0xFF1E0B1B),
        chassisTop = Color(0xFF26172A),
        chassisBottom = Color(0xFF0F0912),
    )
    ConsoleSystem.FORTE_VFX1 -> SystemBootSpec(
        title = "Forte VFX1 VR",
        subtitle = "Head-Mounted Stereo HMD | CyberPuck",
        archBadge = "VR 3DOF IMU",
        bayLabel = "STEREO OPTICS",
        statusChip = "HMD LIVE",
        chassisKind = BootChassisKind.VFX1_VR_VISOR,
        primaryColor = Color(0xFF22D3EE),
        secondaryColor = Color(0xFFA855F7),
        screenTint = Color(0xFF051829),
        chassisTop = Color(0xFF172338),
        chassisBottom = Color(0xFF080D18),
    )
    ConsoleSystem.ISKRA_1030 -> SystemBootSpec(
        title = "Iskra-1030",
        subtitle = "KR1810VM86 | Cyrillic CGA / EGA",
        archBadge = "1810VM86",
        bayLabel = "FDD 5.25\" x2",
        statusChip = "ISKRA",
        chassisKind = BootChassisKind.SOVIET_CRT,
        primaryColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFFF59E0B),
        screenTint = Color(0xFF1C0C09),
        chassisTop = Color(0xFF2D1E1D),
        chassisBottom = Color(0xFF120B0B),
    )
    ConsoleSystem.POISK -> SystemBootSpec(
        title = "Poisk-1",
        subtitle = "KM1810VM88 | Tape & Floppy PC",
        archBadge = "1810VM88",
        bayLabel = "POISK EXP BUS",
        statusChip = "POISK",
        chassisKind = BootChassisKind.SOVIET_CRT,
        primaryColor = Color(0xFFF97316),
        secondaryColor = Color(0xFFFBBF24),
        screenTint = Color(0xFF1C1007),
        chassisTop = Color(0xFF2D2218),
        chassisBottom = Color(0xFF120D09),
    )
    ConsoleSystem.ELEKTRONIKA_MS1502 -> SystemBootSpec(
        title = "Elektronika MS 1502",
        subtitle = "KM1810VM88 | Soviet PCjr Architecture",
        archBadge = "MS 1502",
        bayLabel = "ROM + TAPE I/O",
        statusChip = "1502",
        chassisKind = BootChassisKind.SOVIET_CRT,
        primaryColor = Color(0xFFEAB308),
        secondaryColor = Color(0xFF84CC16),
        screenTint = Color(0xFF171606),
        chassisTop = Color(0xFF282716),
        chassisBottom = Color(0xFF101009),
    )
    ConsoleSystem.MSX -> SystemBootSpec(
        title = "Microsoft MSX",
        subtitle = "Zilog Z80A 3.58 MHz | TMS9918A VDP",
        archBadge = "Z80A MSX",
        bayLabel = "SLOT 1 | SLOT 2",
        statusChip = "PSG",
        chassisKind = BootChassisKind.MSX_KEYBOARD_DECK,
        primaryColor = Color(0xFF6366F1),
        secondaryColor = Color(0xFF818CF8),
        screenTint = Color(0xFF0C102B),
        chassisTop = Color(0xFF1F223A),
        chassisBottom = Color(0xFF0B0D18),
    )
    ConsoleSystem.MSX2 -> SystemBootSpec(
        title = "Microsoft MSX2",
        subtitle = "Z80A | Yamaha V9938 VDP + OPLL FM",
        archBadge = "Z80A MSX2",
        bayLabel = "SLOT 1 | SLOT 2",
        statusChip = "V9938",
        chassisKind = BootChassisKind.MSX_KEYBOARD_DECK,
        primaryColor = Color(0xFF8B5CF6),
        secondaryColor = Color(0xFFA78BFA),
        screenTint = Color(0xFF120C2C),
        chassisTop = Color(0xFF231D3E),
        chassisBottom = Color(0xFF0C0A1A),
    )
    ConsoleSystem.MSX2_PLUS -> SystemBootSpec(
        title = "Microsoft MSX2+",
        subtitle = "Z80A | Yamaha V9958 YJK 19268",
        archBadge = "V9958 MSX2+",
        bayLabel = "FDD + DUAL SLOT",
        statusChip = "FM-PAC",
        chassisKind = BootChassisKind.MSX_KEYBOARD_DECK,
        primaryColor = Color(0xFFD946EF),
        secondaryColor = Color(0xFFF0ABFC),
        screenTint = Color(0xFF1E0A28),
        chassisTop = Color(0xFF2E1A39),
        chassisBottom = Color(0xFF110918),
    )
    ConsoleSystem.MSX_TURBO_R -> SystemBootSpec(
        title = "Microsoft MSX Turbo R",
        subtitle = "R800 16-Bit RISC | PCM + YM2413",
        archBadge = "R800 RISC",
        bayLabel = "GT / ST TURBO BAY",
        statusChip = "TURBO R",
        chassisKind = BootChassisKind.MSX_KEYBOARD_DECK,
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFFCD34D),
        screenTint = Color(0xFF1E1405),
        chassisTop = Color(0xFF302415),
        chassisBottom = Color(0xFF120E08),
    )
    ConsoleSystem.DAEWOO_ZEMMIX -> SystemBootSpec(
        title = "Daewoo Zemmix",
        subtitle = "MSX / MSX2 Home Console | Super V",
        archBadge = "Z80 ZEMMIX",
        bayLabel = "TOP CART SLOT",
        statusChip = "SUPER V",
        chassisKind = BootChassisKind.ZEMMIX_CONSOLE,
        primaryColor = Color(0xFFA855F7),
        secondaryColor = Color(0xFFEC4899),
        screenTint = Color(0xFF190A2B),
        chassisTop = Color(0xFF2B1A3D),
        chassisBottom = Color(0xFF10091A),
    )
    ConsoleSystem.SPECTRAVIDEO_SV318 -> SystemBootSpec(
        title = "SpectraVideo SV-318",
        subtitle = "Z80A | TMS9918A | AY-3-8910 PSG",
        archBadge = "Z80A SV-318",
        bayLabel = "SVI CART + CAS",
        statusChip = "SV-318",
        chassisKind = BootChassisKind.SVI_COMPUTER,
        primaryColor = Color(0xFF7C3AED),
        secondaryColor = Color(0xFF06B6D4),
        screenTint = Color(0xFF110C29),
        chassisTop = Color(0xFF231D3A),
        chassisBottom = Color(0xFF0C0A17),
    )
    ConsoleSystem.SPECTRAVIDEO_SV328 -> SystemBootSpec(
        title = "SpectraVideo SV-328",
        subtitle = "Z80A 64KB | Full Mechanical Deck",
        archBadge = "Z80A SV-328",
        bayLabel = "SVI 64K EXP BAY",
        statusChip = "SV-328",
        chassisKind = BootChassisKind.SVI_COMPUTER,
        primaryColor = Color(0xFF6D28D9),
        secondaryColor = Color(0xFF38BDF8),
        screenTint = Color(0xFF0E0B26),
        chassisTop = Color(0xFF1E1A38),
        chassisBottom = Color(0xFF0A0915),
    )
    ConsoleSystem.WINDOWS_3X -> SystemBootSpec(
        title = "Microsoft Windows 3x",
        subtitle = "386 Enhanced Mode | Program Manager",
        archBadge = "x86 WIN 3x",
        bayLabel = "3.5\" FDD + HDD",
        statusChip = "386 ENH",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF14B8A6),
        secondaryColor = Color(0xFF2DD4BF),
        screenTint = Color(0xFF061E1D),
        chassisTop = Color(0xFF1A2E33),
        chassisBottom = Color(0xFF081216),
    )
    ConsoleSystem.WINDOWS_9X -> SystemBootSpec(
        title = "Microsoft Windows 9x",
        subtitle = "DirectX / SVGA | Sound Blaster 16",
        archBadge = "x86 WIN 9x",
        bayLabel = "CD-ROM + HDD",
        statusChip = "32-BIT",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF3B82F6),
        secondaryColor = Color(0xFF60A5FA),
        screenTint = Color(0xFF07162E),
        chassisTop = Color(0xFF1A2842),
        chassisBottom = Color(0xFF080E1C),
    )
    ConsoleSystem.WINDOWS_NT -> SystemBootSpec(
        title = "Microsoft Windows NT",
        subtitle = "NT Workstation | STORM CORE",
        archBadge = "x86 WIN NT",
        bayLabel = "SCSI / IDE BAY",
        statusChip = "NT 4.0",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF2563EB),
        secondaryColor = Color(0xFF93C5FD),
        screenTint = Color(0xFF07132B),
        chassisTop = Color(0xFF19243D),
        chassisBottom = Color(0xFF080D19),
    )
    ConsoleSystem.WINDOWS_2000 -> SystemBootSpec(
        title = "Microsoft Windows 2000",
        subtitle = "NT 5.0 Professional | STORM CORE",
        archBadge = "x86 WIN 2000",
        bayLabel = "DVD / IDE BAY",
        statusChip = "NT 5.0",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF1D4ED8),
        secondaryColor = Color(0xFF38BDF8),
        screenTint = Color(0xFF061128),
        chassisTop = Color(0xFF17223B),
        chassisBottom = Color(0xFF070C17),
    )
    ConsoleSystem.WINDOWS_XP -> SystemBootSpec(
        title = "Microsoft Windows XP",
        subtitle = "NT 5.1 Luna | STORM CORE",
        archBadge = "x86 WIN XP",
        bayLabel = "CD-RW / IDE BAY",
        statusChip = "XP PRO",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF10B981),
        secondaryColor = Color(0xFF3B82F6),
        screenTint = Color(0xFF061C19),
        chassisTop = Color(0xFF172E2C),
        chassisBottom = Color(0xFF071313),
    )
    ConsoleSystem.IBM_OS2 -> SystemBootSpec(
        title = "IBM OS-2 Warp",
        subtitle = "32-Bit Multitasking | Workplace Shell",
        archBadge = "x86 OS-2",
        bayLabel = "WARP CD + HDD",
        statusChip = "WARP 4",
        chassisKind = BootChassisKind.WINDOWS_WORKSTATION,
        primaryColor = Color(0xFF0D9488),
        secondaryColor = Color(0xFF22D3EE),
        screenTint = Color(0xFF051C1E),
        chassisTop = Color(0xFF162C31),
        chassisBottom = Color(0xFF071115),
        isOs2Motif = true,
    )
}

@Composable
fun Console3DBootScreen(
    system: ConsoleSystem = ConsoleSystem.MS_DOS,
    romTitle: String = "",
    statusText: String = stringResource(R.string.boot_initializing),
    versionLabel: String = "1.3.0",
    holdDurationMs: Long = 850L,
    onFinished: () -> Unit,
) {
    val spec = remember(system) { resolveSystemBootSpec(system) }
    val cleanVersion = remember(versionLabel) {
        versionLabel.trim().removePrefix("v").removePrefix("V").ifBlank { "1.3.0" }
    }
    val revealAnim = remember { Animatable(0f) }
    val fadeOutAnim = remember { Animatable(1f) }

    LaunchedEffect(system) {
        revealAnim.animateTo(1f, animationSpec = tween(620, easing = FastOutSlowInEasing))
        delay(holdDurationMs.coerceAtLeast(200L))
        fadeOutAnim.animateTo(0f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "windos_3d_boot")
    val spinY by infiniteTransition.animateFloat(
        initialValue = -13f,
        targetValue = 13f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "spin_y",
    )
    val tiltX by infiniteTransition.animateFloat(
        initialValue = 6f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "tilt_x",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.48f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led_pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(fadeOutAnim.value)
            .clickable { onFinished() }
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        spec.primaryColor.copy(alpha = 0.24f),
                        Color(0xFF070D19),
                        Color(0xFF03050A),
                    ),
                    radius = 1250f,
                )
            )
            .stormAllSystemBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            // 3D Rotating System Hardware Silhouette
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer {
                        rotationY = spinY
                        rotationX = tiltX
                        scaleX = 0.86f + 0.14f * revealAnim.value
                        scaleY = 0.86f + 0.14f * revealAnim.value
                        cameraDistance = 14f * density
                    },
            ) {
                // Primary Monitor / Visor / Console Display Shell
                Box(
                    modifier = Modifier
                        .width(284.dp)
                        .height(176.dp)
                        .shadow(28.dp, RoundedCornerShape(22.dp), spotColor = spec.primaryColor)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(spec.chassisTop, Color(0xFF0F172A), spec.chassisBottom),
                                start = Offset(0f, 0f),
                                end = Offset(284f, 176f),
                            )
                        )
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(spec.primaryColor, spec.secondaryColor, spec.primaryColor.copy(alpha = 0.65f)),
                            ),
                            shape = RoundedCornerShape(22.dp),
                        )
                        .padding(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF050811))
                            .border(1.3.dp, spec.primaryColor.copy(alpha = 0.68f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawSystemBootArtwork(spec, pulse)
                        }
                        // Top hardware badge inside CRT/Display bezel
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = system.label,
                                color = spec.primaryColor,
                                fontFamily = WatermelonMono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = spec.archBadge,
                                color = Color(0xFFCBD5E1),
                                fontFamily = WatermelonMono,
                                fontSize = 8.sp,
                            )
                        }
                        // Bottom hardware subtitle strip inside display
                        Text(
                            text = spec.subtitle,
                            color = Color(0xFFCBD5E1),
                            fontFamily = WatermelonMono,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Lower Hardware Base Deck (Floppy / Cart / CD-ROM / Keyboard Strip + LEDs)
                Row(
                    modifier = Modifier
                        .width(308.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(spec.chassisBottom)
                        .border(1.2.dp, spec.primaryColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E676).copy(alpha = pulse))
                                .shadow(6.dp, CircleShape, spotColor = Color(0xFF00E676)),
                        )
                        Text(
                            text = spec.bayLabel,
                            color = Color(0xFF94A3B8),
                            fontFamily = WatermelonMono,
                            fontSize = 8.sp,
                            maxLines = 1,
                        )
                    }
                    // Drive / Cartridge / Keycap Slot Silhouette
                    Box(
                        modifier = Modifier
                            .width(84.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF04070E))
                            .border(0.8.dp, spec.primaryColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp)),
                    )
                    Text(
                        text = spec.statusChip,
                        color = spec.primaryColor,
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Brand Title + Clean 1.3.0 Version Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "STORM WINDOS",
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.0.sp,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(spec.primaryColor.copy(alpha = 0.22f))
                        .border(1.dp, spec.primaryColor.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = cleanVersion,
                        color = spec.primaryColor,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Authentic Target System Title
            Text(
                text = spec.title,
                color = spec.secondaryColor,
                fontFamily = SpaceGrotesk,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (romTitle.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = romTitle,
                    color = Color(0xFFE2E8F0),
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = statusText,
                color = Color(0xFF94A3B8),
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = revealAnim.value,
                color = spec.primaryColor,
                backgroundColor = Color(0xFF1E293B),
                modifier = Modifier
                    .width(210.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
        }
    }
}

private fun DrawScope.drawSystemBootArtwork(spec: SystemBootSpec, pulse: Float) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f - 2f

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(spec.screenTint, Color(0xFF081020), Color(0xFF04070E)),
        ),
    )

    // Subtle phosphor scanlines
    val scanStep = 7f
    var y = 4f
    while (y < h) {
        drawLine(
            color = Color.White.copy(alpha = 0.035f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1f,
        )
        y += scanStep
    }

    when (spec.chassisKind) {
        BootChassisKind.VFX1_VR_VISOR -> {
            // Dual stereoscopic optical lenses + head-tracking horizon rings
            val lensR = 26f
            val sep = 40f
            drawCircle(
                color = spec.primaryColor.copy(alpha = 0.16f),
                radius = lensR + 7f,
                center = Offset(cx - sep, cy),
            )
            drawCircle(
                color = spec.secondaryColor.copy(alpha = 0.16f),
                radius = lensR + 7f,
                center = Offset(cx + sep, cy),
            )
            drawCircle(
                color = spec.primaryColor,
                radius = lensR,
                center = Offset(cx - sep, cy),
                style = Stroke(width = 2.6f),
            )
            drawCircle(
                color = spec.secondaryColor,
                radius = lensR,
                center = Offset(cx + sep, cy),
                style = Stroke(width = 2.6f),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.45f * pulse),
                start = Offset(cx - sep - 14f, cy),
                end = Offset(cx + sep + 14f, cy),
                strokeWidth = 1.6f,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * pulse),
                radius = 5f,
                center = Offset(cx - sep, cy),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f * pulse),
                radius = 5f,
                center = Offset(cx + sep, cy),
            )
        }

        BootChassisKind.WINDOWS_WORKSTATION -> {
            if (spec.isOs2Motif) {
                // IBM OS-2 Warp concentric geometric rings + orbital slash
                drawCircle(
                    color = spec.primaryColor.copy(alpha = 0.22f),
                    radius = 34f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = spec.primaryColor,
                    radius = 30f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f),
                )
                drawCircle(
                    color = spec.secondaryColor.copy(alpha = 0.85f * pulse),
                    radius = 17f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(cx - 40f, cy + 16f),
                    end = Offset(cx + 40f, cy - 16f),
                    strokeWidth = 3f,
                )
            } else {
                // Classic 4-pane workstation window emblem
                val paneW = 24f
                val paneH = 20f
                val gap = 5f
                val leftX = cx - paneW - gap / 2f
                val rightX = cx + gap / 2f
                val topY = cy - paneH - gap / 2f
                val botY = cy + gap / 2f
                drawRoundRect(Color(0xFFEF4444).copy(alpha = 0.9f), Offset(leftX, topY), Size(paneW, paneH), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF22C55E).copy(alpha = 0.9f), Offset(rightX, topY), Size(paneW, paneH), CornerRadius(4f, 4f))
                drawRoundRect(spec.primaryColor.copy(alpha = 0.95f), Offset(leftX, botY), Size(paneW, paneH), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFFFACC15).copy(alpha = 0.9f), Offset(rightX, botY), Size(paneW, paneH), CornerRadius(4f, 4f))
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f * pulse),
                    topLeft = Offset(leftX - 4f, topY - 4f),
                    size = Size(paneW * 2 + gap + 8f, paneH * 2 + gap + 8f),
                    cornerRadius = CornerRadius(7f, 7f),
                    style = Stroke(width = 1.6f),
                )
            }
        }

        BootChassisKind.TANDY_VIS_DECK -> {
            // Optical CD-ROM disc reflection ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(spec.primaryColor, Color.White, spec.secondaryColor, spec.primaryColor),
                    center = Offset(cx, cy),
                ),
                radius = 30f,
                center = Offset(cx, cy),
                style = Stroke(width = 6f),
            )
            drawCircle(
                color = Color(0xFF0A0E17),
                radius = 11f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = spec.primaryColor.copy(alpha = 0.7f * pulse),
                radius = 11f,
                center = Offset(cx, cy),
                style = Stroke(width = 2f),
            )
        }

        BootChassisKind.SOVIET_CRT -> {
            // Industrial amber/red phosphor terminal grid + oscilloscope wave
            drawRoundRect(
                color = spec.primaryColor.copy(alpha = 0.45f),
                topLeft = Offset(cx - 58f, cy - 26f),
                size = Size(116f, 52f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.8f),
            )
            val wave = Path().apply {
                moveTo(cx - 50f, cy)
                lineTo(cx - 30f, cy)
                lineTo(cx - 18f, cy - 18f)
                lineTo(cx - 4f, cy + 16f)
                lineTo(cx + 12f, cy - 14f)
                lineTo(cx + 26f, cy + 10f)
                lineTo(cx + 38f, cy)
                lineTo(cx + 50f, cy)
            }
            drawPath(wave, color = spec.secondaryColor, style = Stroke(width = 2.6f))
            drawCircle(
                color = spec.primaryColor.copy(alpha = pulse),
                radius = 4.5f,
                center = Offset(cx + 50f, cy),
            )
        }

        BootChassisKind.MSX_KEYBOARD_DECK,
        BootChassisKind.ZEMMIX_CONSOLE,
        BootChassisKind.SVI_COMPUTER,
        -> {
            // Stylized Z80 / R800 computer cartridge + phosphor wave bars
            for (i in 0..4) {
                val barW = 92f - i * 10f
                val barY = cy - 20f + i * 9f
                drawRoundRect(
                    color = if (i % 2 == 0) spec.primaryColor.copy(alpha = 0.88f) else spec.secondaryColor.copy(alpha = 0.75f * pulse),
                    topLeft = Offset(cx - barW / 2f, barY),
                    size = Size(barW, 5f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
            }
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(cx - 54f, cy - 28f),
                size = Size(108f, 56f),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 1.6f),
            )
        }

        BootChassisKind.CRT_DESKTOP -> {
            // Classic STORM lightning emblem on phosphor CRT
            val bolt = Path().apply {
                moveTo(cx + 8f, cy - 28f)
                lineTo(cx - 18f, cy + 2f)
                lineTo(cx - 2f, cy + 2f)
                lineTo(cx - 9f, cy + 28f)
                lineTo(cx + 18f, cy - 3f)
                lineTo(cx + 2f, cy - 3f)
                close()
            }
            drawPath(
                path = bolt,
                brush = Brush.linearGradient(
                    colors = listOf(spec.primaryColor, Color.White, spec.secondaryColor),
                ),
            )
            drawPath(
                path = bolt,
                color = spec.primaryColor.copy(alpha = 0.6f * pulse),
                style = Stroke(width = 2.4f),
            )
        }
    }
}
