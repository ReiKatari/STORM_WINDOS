package com.stormwindos.emulator.ui.emulator.overlay

import androidx.compose.ui.geometry.Rect
import com.stormwindos.emulator.model.ConsoleSystem
import com.stormwindos.emulator.model.ScreenRectConfig
import com.stormwindos.emulator.ui.emulator.skin.WindosSkinId

data class BezelCutoutSpec(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val portraitLeft: Float,
    val portraitTop: Float,
    val portraitRight: Float,
    val portraitBottom: Float,
)

data class PlayfieldLayout(
    val containerW: Int,
    val containerH: Int,
    val isLandscape: Boolean,
    val gameRect: Rect,
    val dockBarRect: Rect,
    val leftWingRect: Rect,
    val rightWingRect: Rect,
    val controlsDeckRect: Rect,
    val edgeHandleRect: Rect,
    val hasSideWings: Boolean,
    val isStretchMode: Boolean,
    val safeLeftPx: Float,
    val safeTopPx: Float,
    val safeRightPx: Float,
    val safeBottomPx: Float,
)

/**
 * Deterministic zero-overlap geometry solver for DOS, Windows 3.x, Windows 9x, IBM PCjr, Tandy VIS,
 * MSX/2/2+/TurboR, and SpectraVideo across Portrait, Landscape-Wings, and Stretch modes.
 */
object PlayfieldLayoutSolver {

    private const val DOCK_BAR_DP = 46f
    private const val DOCK_GAP_DP = 6f
    private const val MIN_WING_DP = 56f
    private const val STRETCH_WING_THRESHOLD_DP = 48f

    fun targetDarForSystem(system: ConsoleSystem, nativeW: Int, nativeH: Int): Float {
        val raw = nativeW.coerceAtLeast(64).toFloat() / nativeH.coerceAtLeast(64).toFloat()
        return when (system) {
            ConsoleSystem.WINDOWS_9X, ConsoleSystem.WINDOWS_3X, ConsoleSystem.MS_DOS -> {
                if (raw > 1.55f) raw else (4f / 3f)
            }
            else -> 4f / 3f
        }
    }

    fun solve(
        containerW: Int,
        containerH: Int,
        nativeW: Int,
        nativeH: Int,
        system: ConsoleSystem,
        skinId: WindosSkinId,
        aspectMode: Int,
        customScreen: ScreenRectConfig? = null,
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
        densityPx: Float = 3.0f,
        bezelCutout: BezelCutoutSpec? = null,
    ): PlayfieldLayout {
        val fullW = containerW.toFloat().coerceAtLeast(64f)
        val fullH = containerH.toFloat().coerceAtLeast(64f)
        val d = densityPx.coerceIn(1.5f, 4.5f)
        val safeW = (fullW - safeLeftPx - safeRightPx).coerceAtLeast(64f)
        val safeH = (fullH - safeTopPx - safeBottomPx).coerceAtLeast(64f)
        val isLandscape = containerW > containerH

        val rotated = customScreen != null && (customScreen.rotationDeg == 90 || customScreen.rotationDeg == 270)
        val rawSrcW = (if (rotated) nativeH else nativeW).coerceAtLeast(64).toFloat()
        val rawSrcH = (if (rotated) nativeW else nativeH).coerceAtLeast(64).toFloat()
        val effAspect = customScreen?.aspectMode ?: aspectMode
        val targetDar = targetDarForSystem(system, nativeW, nativeH)
        val srcAspect = when (effAspect) {
            0 -> if (rotated) (1f / targetDar) else targetDar
            else -> rawSrcW / rawSrcH
        }
        val preset = customScreen?.screenPreset ?: 0

        val dockBarH = DOCK_BAR_DP * d
        val dockGap = DOCK_GAP_DP * d

        if (customScreen != null && (customScreen.useCustom || preset == 4)) {
            val boxW = safeW * customScreen.widthFraction.coerceIn(0.20f, 1.0f)
            val boxH = safeH * customScreen.heightFraction.coerceIn(0.20f, 1.0f)
            val (targetW, targetH) = fitDimensions(boxW, boxH, rawSrcW, rawSrcH, srcAspect, customScreen.aspectMode)
            val cx = safeW * customScreen.centerX.coerceIn(0.05f, 0.95f)
            val cy = safeH * customScreen.centerY.coerceIn(0.05f, 0.95f)
            val left = safeLeftPx + (cx - targetW / 2f).coerceIn(0f, (safeW - targetW).coerceAtLeast(0f))
            val top = safeTopPx + (cy - targetH / 2f).coerceIn(0f, (safeH - targetH).coerceAtLeast(0f))
            return buildAuxiliaryRegions(
                containerW, containerH, isLandscape,
                Rect(left, top, left + targetW, top + targetH),
                dockBarH, dockGap, safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, d, false,
            )
        }

        if (preset == 2 || (skinId == WindosSkinId.NONE && effAspect == 2)) {
            return buildAuxiliaryRegions(
                containerW, containerH, isLandscape,
                Rect(0f, 0f, fullW, fullH),
                dockBarH, dockGap, safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, d, true,
            )
        }

        if (isLandscape) {
            val has3DSkin = skinId != WindosSkinId.NONE
            val symSafeX = maxOf(safeLeftPx, safeRightPx)
            val availW = when {
                preset == 3 -> safeW * 0.64f
                has3DSkin -> safeW * 0.70f
                bezelCutout != null -> {
                    val symW = (fullW - 2f * symSafeX).coerceAtLeast(64f)
                    symW * (bezelCutout.right - bezelCutout.left).coerceIn(0.45f, 0.92f)
                }
                else -> (fullW - 2f * symSafeX).coerceAtLeast(64f)
            }
            val availH = when {
                preset == 3 -> safeH * 0.88f
                has3DSkin -> safeH * 0.84f
                bezelCutout != null -> safeH * (bezelCutout.bottom - bezelCutout.top).coerceIn(0.65f, 0.98f)
                else -> safeH
            }
            val (targetW, targetH) = fitDimensions(availW, availH, rawSrcW, rawSrcH, srcAspect, effAspect)
            val left = if (has3DSkin || preset == 3) {
                safeLeftPx + (safeW - targetW) * 0.5f
            } else {
                val centerX = (fullW * 0.5f).coerceIn(safeLeftPx + targetW * 0.5f, fullW - safeRightPx - targetW * 0.5f)
                centerX - targetW * 0.5f
            }
            val top = if (has3DSkin || preset == 3) {
                safeTopPx + (safeH - targetH) * 0.5f
            } else if (bezelCutout != null) {
                safeTopPx + (safeH - targetH) * ((bezelCutout.top + bezelCutout.bottom) * 0.5f).coerceIn(0.38f, 0.62f)
            } else {
                safeTopPx + (safeH - targetH) * 0.5f
            }
            return buildAuxiliaryRegions(
                containerW, containerH, true,
                Rect(left, top, left + targetW, top + targetH),
                dockBarH, dockGap, safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, d, false,
            )
        }

        val has3DSkin = skinId != WindosSkinId.NONE
        val maxDockBottom = fullH - safeBottomPx - (180f * d)
        val availW = when {
            preset == 3 -> safeW * 0.92f
            has3DSkin -> safeW * 0.88f
            bezelCutout != null -> safeW * (bezelCutout.portraitRight - bezelCutout.portraitLeft).coerceIn(0.75f, 0.98f)
            else -> safeW * 0.96f
        }
        val maxGameBottom = (maxDockBottom - dockGap - dockBarH).coerceAtLeast(safeTopPx + 120f * d)
        val availH = when {
            preset == 3 -> minOf(safeH * 0.44f, maxGameBottom - safeTopPx)
            has3DSkin -> minOf(safeH * 0.34f, maxGameBottom - safeTopPx)
            bezelCutout != null -> minOf(safeH * (bezelCutout.portraitBottom - bezelCutout.portraitTop).coerceIn(0.28f, 0.45f), maxGameBottom - safeTopPx)
            else -> minOf(safeH * 0.44f, maxGameBottom - safeTopPx)
        }.coerceAtLeast(100f * d)

        val (targetW, targetH) = fitDimensions(availW, availH, rawSrcW, rawSrcH, srcAspect, effAspect)
        val left = safeLeftPx + (safeW - targetW) * 0.5f
        val topAnchor = when {
            has3DSkin -> safeTopPx + (safeH * 0.085f).coerceAtLeast(10f * d)
            bezelCutout != null -> safeTopPx + (safeH * bezelCutout.portraitTop.coerceIn(0.05f, 0.14f))
            else -> safeTopPx + (14f * d)
        }
        val top = topAnchor.coerceAtMost((maxGameBottom - targetH).coerceAtLeast(safeTopPx))
        return buildAuxiliaryRegions(
            containerW, containerH, false,
            Rect(left, top, left + targetW, top + targetH),
            dockBarH, dockGap, safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, d, false,
        )
    }

    private fun fitDimensions(
        availW: Float,
        availH: Float,
        rawSrcW: Float,
        rawSrcH: Float,
        srcAspect: Float,
        aspectMode: Int,
    ): Pair<Float, Float> {
        if (aspectMode == 1) {
            val intScale = minOf((availW / rawSrcW).toInt(), (availH / rawSrcH).toInt()).coerceAtLeast(1)
            return (rawSrcW * intScale) to (rawSrcH * intScale)
        }
        if (aspectMode == 2 || aspectMode == 3) {
            return availW to availH
        }
        return if (availW / availH > srcAspect) {
            val h = availH
            (h * srcAspect) to h
        } else {
            val w = availW
            w to (w / srcAspect)
        }
    }

    private fun buildAuxiliaryRegions(
        containerW: Int,
        containerH: Int,
        isLandscape: Boolean,
        gameRect: Rect,
        dockBarH: Float,
        dockGap: Float,
        safeLeftPx: Float,
        safeTopPx: Float,
        safeRightPx: Float,
        safeBottomPx: Float,
        d: Float,
        forceStretch: Boolean,
    ): PlayfieldLayout {
        val fullW = containerW.toFloat().coerceAtLeast(64f)
        val fullH = containerH.toFloat().coerceAtLeast(64f)
        if (!isLandscape) {
            val dockTop = (gameRect.bottom + dockGap).coerceAtMost(fullH - safeBottomPx - dockBarH - 80f * d)
            val dockRect = Rect(safeLeftPx, dockTop, fullW - safeRightPx, dockTop + dockBarH)
            val deckRect = Rect(safeLeftPx, dockRect.bottom + dockGap, fullW - safeRightPx, fullH - safeBottomPx)
            return PlayfieldLayout(
                containerW = containerW, containerH = containerH, isLandscape = false,
                gameRect = gameRect, dockBarRect = dockRect,
                leftWingRect = Rect.Zero, rightWingRect = Rect.Zero,
                controlsDeckRect = deckRect, edgeHandleRect = Rect.Zero,
                hasSideWings = false, isStretchMode = forceStretch,
                safeLeftPx = safeLeftPx, safeTopPx = safeTopPx, safeRightPx = safeRightPx, safeBottomPx = safeBottomPx,
            )
        }
        val leftAvail = (gameRect.left - safeLeftPx).coerceAtLeast(0f)
        val rightAvail = (fullW - safeRightPx - gameRect.right).coerceAtLeast(0f)
        val minWingPx = MIN_WING_DP * d
        val stretchThresholdPx = STRETCH_WING_THRESHOLD_DP * d
        val hasSideWings = !forceStretch && leftAvail >= minWingPx && rightAvail >= minWingPx
        val isStretchMode = forceStretch || (leftAvail < stretchThresholdPx && rightAvail < stretchThresholdPx)
        val leftWing = if (hasSideWings) Rect(safeLeftPx, safeTopPx, gameRect.left, fullH - safeBottomPx) else Rect.Zero
        val rightWing = if (hasSideWings) Rect(gameRect.right, safeTopPx, fullW - safeRightPx, fullH - safeBottomPx) else Rect.Zero
        val handleW = 28f * d
        val handleH = 68f * d
        val handleTop = safeTopPx + ((fullH - safeTopPx - safeBottomPx) - handleH) * 0.5f
        val edgeHandle = if (isStretchMode) Rect(fullW - safeRightPx - handleW, handleTop, fullW - safeRightPx, handleTop + handleH) else Rect.Zero
        return PlayfieldLayout(
            containerW = containerW, containerH = containerH, isLandscape = true,
            gameRect = gameRect, dockBarRect = Rect.Zero,
            leftWingRect = leftWing, rightWingRect = rightWing,
            controlsDeckRect = Rect.Zero, edgeHandleRect = edgeHandle,
            hasSideWings = hasSideWings, isStretchMode = isStretchMode,
            safeLeftPx = safeLeftPx, safeTopPx = safeTopPx, safeRightPx = safeRightPx, safeBottomPx = safeBottomPx,
        )
    }
}
