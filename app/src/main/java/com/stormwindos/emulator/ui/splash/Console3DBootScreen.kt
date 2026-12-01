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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormwindos.emulator.R
import com.stormwindos.emulator.ui.common.stormAllSystemBarsPadding
import com.stormwindos.emulator.ui.theme.SpaceGrotesk
import com.stormwindos.emulator.ui.theme.WatermelonMono
import kotlinx.coroutines.delay

@Composable
fun Console3DBootScreen(
    statusText: String = stringResource(R.string.boot_initializing),
    onFinished: () -> Unit,
) {
    val revealAnim = remember { Animatable(0f) }
    val fadeOutAnim = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        revealAnim.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
        delay(950)
        fadeOutAnim.animateTo(0f, animationSpec = tween(350, easing = FastOutSlowInEasing))
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "windos_3d_boot")
    val spinY by infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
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
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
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
                        Color(0xFF0E223A),
                        Color(0xFF070D19),
                        Color(0xFF03050A),
                    ),
                    radius = 1200f,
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
            // 3D Rotating Retro PC / CRT Workstation + MSX Deck Silhouette
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .graphicsLayer {
                        rotationY = spinY
                        rotationX = tiltX
                        scaleX = 0.85f + 0.15f * revealAnim.value
                        scaleY = 0.85f + 0.15f * revealAnim.value
                        cameraDistance = 14f * density
                    },
            ) {
                // CRT Monitor Chassis
                Box(
                    modifier = Modifier
                        .width(276.dp)
                        .height(176.dp)
                        .shadow(28.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF00E5FF))
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF090D16)),
                                start = Offset(0f, 0f),
                                end = Offset(276f, 176f),
                            )
                        )
                        .border(
                            width = 1.8.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFF00E5FF), Color(0xFF3B82F6), Color(0xFF14B8A6)),
                            ),
                            shape = RoundedCornerShape(22.dp),
                        )
                        .padding(14.dp),
                ) {
                    // Phosphor CRT Display
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF050811))
                            .border(1.3.dp, Color(0xFF00E5FF).copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF071B30), Color(0xFF0B142C), Color(0xFF040812)),
                                )
                            )
                            val cx = w / 2f
                            val cy = h / 2f - 6f
                            val bolt = Path().apply {
                                moveTo(cx + 8f, cy - 30f)
                                lineTo(cx - 18f, cy + 2f)
                                lineTo(cx - 2f, cy + 2f)
                                lineTo(cx - 9f, cy + 30f)
                                lineTo(cx + 18f, cy - 3f)
                                lineTo(cx + 2f, cy - 3f)
                                close()
                            }
                            drawPath(
                                path = bolt,
                                brush = Brush.linearGradient(
                                    colors = listOf(Color(0xFF00E5FF), Color(0xFFFFFFFF), Color(0xFF3B82F6)),
                                ),
                            )
                            drawPath(
                                path = bolt,
                                color = Color(0xFF00E5FF).copy(alpha = 0.55f * pulse),
                                style = Stroke(width = 2.5f),
                            )
                        }
                        Text(
                            text = "DOS  |  MSX  |  WIN 3x  |  WIN 9x",
                            color = Color(0xFF94A3B8),
                            fontFamily = WatermelonMono,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 7.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Desktop Unit / Floppy Drive + Power LED
                Row(
                    modifier = Modifier
                        .width(304.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A))
                        .border(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp),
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
                            text = "x86 / Z80",
                            color = Color(0xFF64748B),
                            fontFamily = WatermelonMono,
                            fontSize = 8.5.sp,
                        )
                    }
                    // Floppy / Optical Bay Slot
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF04070E))
                            .border(0.8.dp, Color(0xFF334155), RoundedCornerShape(3.dp)),
                    )
                    Text(
                        text = "TURBO",
                        color = Color(0xFF00E5FF).copy(alpha = 0.85f),
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = "STORM WINDOS",
                color = Color.White,
                fontFamily = SpaceGrotesk,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.2.sp,
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = statusText,
                color = Color(0xFF94A3B8),
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = revealAnim.value,
                color = Color(0xFF00E5FF),
                backgroundColor = Color(0xFF1E293B),
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
        }
    }
}
