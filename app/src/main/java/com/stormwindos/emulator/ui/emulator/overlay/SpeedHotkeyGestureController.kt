package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.CircleShape

const val SPEED_HOTKEY_HOLD_THRESHOLD_MS = 260L
const val SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS = 450L

val STORM_FF_SPEED_PRESETS: List<Float> = listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f, 5.0f, 6.0f, 16.0f)

enum class SpeedHotkeyKind {
    FAST_FORWARD,
    REWIND,
}

enum class SpeedHotkeyUpAction {
    NONE,
    TOGGLE,
    MOMENTARY_OFF,
    FINISH_WHEEL_DRAG,
}

data class SpeedHotkeyDownResult(
    val openedWheel: Boolean,
    val restoredActive: Boolean?,
)

data class SpeedHotkeyUpResult(
    val action: SpeedHotkeyUpAction,
    val nextActive: Boolean?,
)

/**
 * Pure deterministic gesture state machine for unified Fast-Forward & Rewind hotkeys:
 * - Single short tap (< 260ms): toggle ON/OFF
 * - Press-and-hold (>= 260ms): momentary active while held, turns OFF on release (NO radial wheel on hold)
 * - Fast double-tap (<= 280ms): restores pre-tap state cleanly and opens speed radial wheel
 */
typealias SpeedHotkeyGestureController = SpeedHotkeyGestureStateMachine

class SpeedHotkeyGestureStateMachine(
    val kind: SpeedHotkeyKind,
) {
    var isPressed: Boolean = false
        private set
    var pressDownTimeMs: Long = -1L
        private set
    var holdTriggered: Boolean = false
        private set
    var doubleTapTriggered: Boolean = false
        private set
    var lastTapUpTimeMs: Long = -1L
        private set
    var preTapActive: Boolean = false
        private set

    fun onPointerDown(nowMs: Long, currentActive: Boolean): SpeedHotkeyDownResult {
        isPressed = true
        pressDownTimeMs = nowMs
        holdTriggered = false
        doubleTapTriggered = false

        val isDoubleTap = lastTapUpTimeMs >= 0L && (nowMs - lastTapUpTimeMs) in 0L..SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS
        if (isDoubleTap) {
            doubleTapTriggered = true
            lastTapUpTimeMs = -1L
            return SpeedHotkeyDownResult(
                openedWheel = true,
                restoredActive = preTapActive,
            )
        }

        preTapActive = currentActive
        return SpeedHotkeyDownResult(
            openedWheel = false,
            restoredActive = null,
        )
    }

    fun onHoldThresholdReached(nowMs: Long): Boolean {
        if (!isPressed || doubleTapTriggered || holdTriggered) return false
        if (nowMs - pressDownTimeMs < SPEED_HOTKEY_HOLD_THRESHOLD_MS) return false
        holdTriggered = true
        lastTapUpTimeMs = -1L
        return true
    }

    fun onPointerUp(nowMs: Long, currentActive: Boolean): SpeedHotkeyUpResult {
        if (!isPressed) return SpeedHotkeyUpResult(SpeedHotkeyUpAction.NONE, currentActive)
        isPressed = false

        if (doubleTapTriggered) {
            doubleTapTriggered = false
            return SpeedHotkeyUpResult(SpeedHotkeyUpAction.FINISH_WHEEL_DRAG, currentActive)
        }

        if (holdTriggered) {
            holdTriggered = false
            lastTapUpTimeMs = -1L
            return SpeedHotkeyUpResult(SpeedHotkeyUpAction.MOMENTARY_OFF, false)
        }

        val elapsed = nowMs - pressDownTimeMs
        if (elapsed >= SPEED_HOTKEY_HOLD_THRESHOLD_MS) {
            lastTapUpTimeMs = -1L
            return SpeedHotkeyUpResult(SpeedHotkeyUpAction.MOMENTARY_OFF, false)
        }

        lastTapUpTimeMs = nowMs
        return SpeedHotkeyUpResult(SpeedHotkeyUpAction.TOGGLE, !preTapActive)
    }

    fun onPointerCancel(): SpeedHotkeyUpResult {
        if (!isPressed) return SpeedHotkeyUpResult(SpeedHotkeyUpAction.NONE, null)
        val wasHold = holdTriggered
        isPressed = false
        holdTriggered = false
        doubleTapTriggered = false
        return if (wasHold) {
            SpeedHotkeyUpResult(SpeedHotkeyUpAction.MOMENTARY_OFF, false)
        } else {
            SpeedHotkeyUpResult(SpeedHotkeyUpAction.NONE, null)
        }
    }

    fun reset() {
        isPressed = false
        pressDownTimeMs = -1L
        holdTriggered = false
        doubleTapTriggered = false
        lastTapUpTimeMs = -1L
        preTapActive = false
    }
}

/**
 * Coordinates mutual exclusivity and auto-disable invariants between Fast-Forward and Rewind.
 */
class SpeedHotkeyCoordinator {
    var fastForwardActive: Boolean = false
        private set
    var rewindActive: Boolean = false
        private set

    fun setFastForward(active: Boolean) {
        fastForwardActive = active
        if (active) {
            rewindActive = false
        }
    }

    fun setRewind(active: Boolean, canActivateRewind: Boolean = true): Boolean {
        if (active && !canActivateRewind) {
            rewindActive = false
            return false
        }
        rewindActive = active
        if (active) {
            fastForwardActive = false
        }
        return rewindActive
    }

    fun onRewindBufferEmptied() {
        rewindActive = false
    }

    fun onPausedChanged(paused: Boolean) {
        if (paused) {
            rewindActive = false
        }
    }
}

/**
 * Unified Compose hotkey button for Fast-Forward and Rewind:
 * - Short tap (< 260ms): toggle ON / OFF
 * - Hold (>= 260ms): momentary ON while held, OFF on release (NO radial wheel on hold)
 * - Fast double-tap (<= 280ms): restores pre-tap state and opens Circular Speed Radial Wheel
 */
@Composable
fun OverlaySpeedHotkeyButton(
    kind: SpeedHotkeyKind,
    contentDescription: String,
    style: WindosButtonStyle,
    active: Boolean,
    scale: Float = 1.0f,
    sizeDp: Dp = Dp.Unspecified,
    itemAlpha: Float = 1.0f,
    onSetActive: (Boolean) -> Unit,
    onDoubleTapWheelStart: (Offset) -> Unit,
    onDoubleTapWheelMove: (Offset) -> Unit,
    onDoubleTapWheelEnd: () -> Unit,
    content: @Composable (tint: Color) -> Unit,
) {
    val baseAccent = if (kind == SpeedHotkeyKind.FAST_FORWARD) Color(0xFFEF4444) else Color(0xFFA855F7)
    val borderGlow = Color(0xFFEF4444)
    val engagedBorderGlow = if (kind == SpeedHotkeyKind.REWIND) Color(0xFF00E5FF) else Color(0xFFEF4444)
    val activeAccent = lerp(engagedBorderGlow, baseAccent, 0.35f)
    val latestActive by rememberUpdatedState(active)
    val latestOnSetActive by rememberUpdatedState(onSetActive)
    val latestWheelStart by rememberUpdatedState(onDoubleTapWheelStart)
    val latestWheelMove by rememberUpdatedState(onDoubleTapWheelMove)
    val latestWheelEnd by rememberUpdatedState(onDoubleTapWheelEnd)
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val stateMachine = remember(kind) { SpeedHotkeyGestureStateMachine(kind) }

    var pressed by remember { mutableStateOf(false) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    val visualActive = active || pressed
    val glowPulseTransition = rememberInfiniteTransition(label = "speedGlow_${kind.name}")
    val pulseAlpha by glowPulseTransition.animateFloat(
        initialValue = 0.48f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "speedGlowPulse_${kind.name}",
    )
    val glowFactor by animateFloatAsState(
        targetValue = if (active) pulseAlpha else if (pressed) 0.85f else 0f,
        animationSpec = tween(220),
        label = "speedGlowFactor_${kind.name}",
    )
    val scaleAnim by animateFloatAsState(
        targetValue = when {
            pressed -> 1.08f
            active -> 1.05f
            else -> 1.0f
        },
        animationSpec = tween(220),
        label = "speedScale_${kind.name}",
    )
    val idleBg = Color(0xCC111827)
    val borderColor by animateColorAsState(
        targetValue = if (visualActive) activeAccent.copy(alpha = 0.70f + 0.30f * glowFactor) else borderGlow.copy(alpha = 0.44f),
        animationSpec = tween(220),
        label = "speedBorder_${kind.name}",
    )
    val bgColor by animateColorAsState(
        targetValue = if (visualActive) lerp(idleBg, activeAccent, 0.30f) else idleBg,
        animationSpec = tween(220),
        label = "speedBg_${kind.name}",
    )
    val tint by animateColorAsState(
        targetValue = if (visualActive) lerp(activeAccent, Color.White, 0.25f) else baseAccent,
        animationSpec = tween(220),
        label = "speedTint_${kind.name}",
    )

    val shape = CircleShape
    val btnSizeDp = if (sizeDp != Dp.Unspecified) sizeDp else (46.dp * scale.coerceIn(0.6f, 1.45f))

    Box(
        modifier = Modifier
            .size(btnSizeDp)
            .semantics {
                if (contentDescription.isNotBlank()) {
                    this.contentDescription = contentDescription
                }
            }
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .drawBehind {
                if (glowFactor > 0.01f) {
                    val haloR = size.minDimension * (0.68f + 0.14f * glowFactor)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAccent.copy(alpha = 0.42f * glowFactor), Color.Transparent),
                            center = center,
                            radius = haloR,
                        ),
                        radius = haloR,
                        center = center,
                    )
                }
            }
            .alpha(itemAlpha.coerceIn(0.2f, 1.0f))
            .onGloballyPositioned { rootOrigin = it.positionInRoot() }
            .shadow(
                elevation = if (active) 10.dp else 0.dp,
                shape = shape,
                ambientColor = activeAccent,
                spotColor = activeAccent,
            )
            .clip(shape)
            .background(bgColor)
            .border(if (visualActive) 1.6.dp else 1.dp, borderColor, shape)
            .pointerInput(kind, contentDescription) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    pressed = true
                    val downRes = stateMachine.onPointerDown(System.currentTimeMillis(), latestActive)
                    if (downRes.openedWheel) {
                        downRes.restoredActive?.let { restored ->
                            latestOnSetActive(restored)
                        }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val anchor = rootOrigin + Offset(size.width * 0.5f, size.height * 0.5f)
                        latestWheelStart(anchor)
                    }

                    val holdJob = if (!downRes.openedWheel) {
                        scope.launch {
                            delay(SPEED_HOTKEY_HOLD_THRESHOLD_MS)
                            if (stateMachine.onHoldThresholdReached(System.currentTimeMillis())) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnSetActive(true)
                            }
                        }
                    } else null

                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val primary = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (primary == null || !primary.pressed) {
                                holdJob?.cancel()
                                val upRes = stateMachine.onPointerUp(System.currentTimeMillis(), latestActive)
                                when (upRes.action) {
                                    SpeedHotkeyUpAction.TOGGLE -> upRes.nextActive?.let(latestOnSetActive)
                                    SpeedHotkeyUpAction.MOMENTARY_OFF -> latestOnSetActive(false)
                                    SpeedHotkeyUpAction.FINISH_WHEEL_DRAG -> latestWheelEnd()
                                    SpeedHotkeyUpAction.NONE -> Unit
                                }
                                pressed = false
                                break
                            }
                            primary.consume()
                            if (stateMachine.doubleTapTriggered) {
                                latestWheelMove(rootOrigin + primary.position)
                            }
                        }
                    } catch (t: Throwable) {
                        holdJob?.cancel()
                        val cancelRes = stateMachine.onPointerCancel()
                        if (cancelRes.action == SpeedHotkeyUpAction.MOMENTARY_OFF) {
                            latestOnSetActive(false)
                        }
                        pressed = false
                        if (t is kotlinx.coroutines.CancellationException) throw t
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}
