package com.stormwindos.emulator.ui.emulator.bezel

import androidx.compose.ui.geometry.Rect
import com.stormwindos.emulator.model.OrientationControlsLayout
import com.stormwindos.emulator.model.ScreenRectConfig
import kotlin.math.min
import kotlin.math.roundToInt

/** Normalized cutout rectangle inside a bezel graphic (0f..1f). */
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(0.01f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.01f)

    companion object {
        val DEFAULT_4_3 = NormalizedRect(0.125f, 0.0f, 0.875f, 1.0f)
    }
}

enum class BezelAdaptMode {
    LANDSCAPE_FIT,
    PORTRAIT_DEDICATED,
    PORTRAIT_AUTO_SPLIT,
}

data class BezelRenderPlan(
    val mode: BezelAdaptMode,
    val viewportRect: Rect,
    val bezelDrawRect: Rect,
    val leftStripSrcNorm: NormalizedRect? = null,
    val rightStripSrcNorm: NormalizedRect? = null,
    val leftStripDst: Rect? = null,
    val rightStripDst: Rect? = null,
    val topFrameDst: Rect? = null,
    val bottomFrameDst: Rect? = null,
    val leftPillarColorArgb: Int = 0xFF0A0D14.toInt(),
    val rightPillarColorArgb: Int = 0xFF0A0D14.toInt(),
)

object BezelLayoutMath {

    /**
     * Scans outward from image center to find the transparent display cutout bounds (alpha < 48).
     * Falls back cleanly to centered 4:3 bounds if the graphic has no transparent window.
     */
    fun detectCutoutFromAlpha(pixels: IntArray, width: Int, height: Int): NormalizedRect {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return NormalizedRect.DEFAULT_4_3
        }
        val cx = width / 2
        val cy = height / 2
        val centerAlpha = (pixels[cy * width + cx] ushr 24) and 0xFF
        if (centerAlpha >= 48) {
            return if (width >= height) {
                NormalizedRect(0.125f, 0.0f, 0.875f, 1.0f)
            } else {
                NormalizedRect(0.04f, 0.08f, 0.96f, 0.92f)
            }
        }

        var left = cx
        while (left > 0 && ((pixels[cy * width + (left - 1)] ushr 24) and 0xFF) < 48) {
            left--
        }
        var right = cx
        while (right < width - 1 && ((pixels[cy * width + (right + 1)] ushr 24) and 0xFF) < 48) {
            right++
        }
        var top = cy
        while (top > 0 && ((pixels[(top - 1) * width + cx] ushr 24) and 0xFF) < 48) {
            top--
        }
        var bottom = cy
        while (bottom < height - 1 && ((pixels[(bottom + 1) * width + cx] ushr 24) and 0xFF) < 48) {
            bottom++
        }

        return NormalizedRect(
            left = (left.toFloat() / width).coerceIn(0f, 0.45f),
            top = (top.toFloat() / height).coerceIn(0f, 0.45f),
            right = ((right + 1).toFloat() / width).coerceIn(0.55f, 1f),
            bottom = ((bottom + 1).toFloat() / height).coerceIn(0.55f, 1f),
        )
    }

    /** Samples representative dark-adjusted pillar accent colors from left & right borders of a bezel. */
    fun sampleEdgePillarColors(pixels: IntArray, width: Int, height: Int): Pair<Int, Int> {
        if (width <= 4 || height <= 4 || pixels.size < width * height) {
            val def = 0xFF0A0D14.toInt()
            return def to def
        }
        val midY = height / 2
        val lx = (width * 0.03f).roundToInt().coerceIn(0, width - 1)
        val rx = (width * 0.97f).roundToInt().coerceIn(0, width - 1)
        val lPx = pixels[midY * width + lx]
        val rPx = pixels[midY * width + rx]
        val lCol = if (((lPx ushr 24) and 0xFF) > 64) (0xFF000000.toInt() or (lPx and 0x00FFFFFF)) else 0xFF0A0D14.toInt()
        val rCol = if (((rPx ushr 24) and 0xFF) > 64) (0xFF000000.toInt() or (rPx and 0x00FFFFFF)) else 0xFF0A0D14.toInt()
        return lCol to rCol
    }

    fun computePlan(
        containerW: Float,
        containerH: Float,
        imgW: Int,
        imgH: Int,
        cutout: NormalizedRect,
        hasDedicatedPortrait: Boolean,
        portraitAutoAdapt: Boolean,
        showVirtualControls: Boolean,
        nativeW: Int,
        nativeH: Int,
        aspectMode: Int,
        leftPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        rightPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
    ): BezelRenderPlan {
        val safeW = containerW.coerceAtLeast(1f)
        val safeH = containerH.coerceAtLeast(1f)
        val isLandscape = safeW >= safeH
        return if (isLandscape) {
            computeLandscapePlan(
                containerW = safeW,
                containerH = safeH,
                imgW = imgW,
                imgH = imgH,
                cutout = cutout,
                nativeW = nativeW,
                nativeH = nativeH,
                aspectMode = aspectMode,
                leftPillarColorArgb = leftPillarColorArgb,
                rightPillarColorArgb = rightPillarColorArgb,
                safeLeftPx = safeLeftPx,
                safeTopPx = safeTopPx,
                safeRightPx = safeRightPx,
                safeBottomPx = safeBottomPx,
            )
        } else {
            computePortraitPlan(
                containerW = safeW,
                containerH = safeH,
                imgW = imgW,
                imgH = imgH,
                cutout = cutout,
                hasDedicatedPortrait = hasDedicatedPortrait || (imgH > imgW),
                portraitAutoAdapt = portraitAutoAdapt,
                showVirtualControls = showVirtualControls,
                nativeW = nativeW,
                nativeH = nativeH,
                aspectMode = aspectMode,
                leftPillarColorArgb = leftPillarColorArgb,
                rightPillarColorArgb = rightPillarColorArgb,
                safeLeftPx = safeLeftPx,
                safeTopPx = safeTopPx,
                safeRightPx = safeRightPx,
                safeBottomPx = safeBottomPx,
            )
        }
    }

    fun computeLandscapePlan(
        containerW: Float,
        containerH: Float,
        imgW: Int,
        imgH: Int,
        cutout: NormalizedRect,
        nativeW: Int,
        nativeH: Int,
        aspectMode: Int,
        leftPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        rightPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
    ): BezelRenderPlan {
        val usableW = (containerW - safeLeftPx - safeRightPx).coerceAtLeast(64f)
        val usableH = (containerH - safeTopPx - safeBottomPx).coerceAtLeast(64f)
        val bw = imgW.coerceAtLeast(1).toFloat()
        val bh = imgH.coerceAtLeast(1).toFloat()
        val bezelAspect = bw / bh
        val containerAspect = usableW / usableH

        val drawW: Float
        val drawH: Float
        if (containerAspect >= bezelAspect) {
            drawH = usableH
            drawW = usableH * bezelAspect
        } else {
            drawW = usableW
            drawH = usableW / bezelAspect
        }
        val bx = safeLeftPx + (usableW - drawW) * 0.5f
        val by = safeTopPx + (usableH - drawH) * 0.5f
        val bezelRect = Rect(bx, by, bx + drawW, by + drawH)

        // Slight 2px bleed under cutout border prevents subpixel hairlines
        val pad = 2f
        val holeLeft = (bx + cutout.left * drawW - pad).coerceAtLeast(0f)
        val holeTop = (by + cutout.top * drawH - pad).coerceAtLeast(0f)
        val holeRight = (bx + cutout.right * drawW + pad).coerceAtMost(containerW)
        val holeBottom = (by + cutout.bottom * drawH + pad).coerceAtMost(containerH)

        val vpRect = fitNativeInsideHole(
            hole = Rect(holeLeft, holeTop, holeRight, holeBottom),
            nativeW = nativeW,
            nativeH = nativeH,
            aspectMode = aspectMode,
        )

        return BezelRenderPlan(
            mode = BezelAdaptMode.LANDSCAPE_FIT,
            viewportRect = vpRect,
            bezelDrawRect = bezelRect,
            leftStripDst = if (bx > 0.5f) Rect(0f, 0f, bx + 1f, containerH) else null,
            rightStripDst = if (bx + drawW < containerW - 0.5f) Rect(bx + drawW - 1f, 0f, containerW, containerH) else null,
            leftPillarColorArgb = leftPillarColorArgb,
            rightPillarColorArgb = rightPillarColorArgb,
        )
    }

    fun computePortraitPlan(
        containerW: Float,
        containerH: Float,
        imgW: Int,
        imgH: Int,
        cutout: NormalizedRect,
        hasDedicatedPortrait: Boolean,
        portraitAutoAdapt: Boolean,
        showVirtualControls: Boolean,
        nativeW: Int,
        nativeH: Int,
        aspectMode: Int,
        leftPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        rightPillarColorArgb: Int = 0xFF0A0D14.toInt(),
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
    ): BezelRenderPlan {
        // Reserve clean room below top bar + safe insets and above portrait controls
        val zoneTop = maxOf(containerH * 0.068f, safeTopPx + 46f)
        val zoneBottom = minOf(
            containerH * if (showVirtualControls) 0.555f else 0.96f,
            (containerH - safeBottomPx - 8f).coerceAtLeast(zoneTop + 100f),
        )
        val zoneH = (zoneBottom - zoneTop).coerceAtLeast(100f)
        val usableW = (containerW - safeLeftPx - safeRightPx).coerceAtLeast(64f)

        if (hasDedicatedPortrait || !portraitAutoAdapt) {
            val bw = imgW.coerceAtLeast(1).toFloat()
            val bh = imgH.coerceAtLeast(1).toFloat()
            val aspect = bw / bh
            val zoneAspect = containerW / zoneH
            val drawW: Float
            val drawH: Float
            if (hasDedicatedPortrait) {
                val fullAspect = bw / bh
                val contAspect = containerW / containerH
                if (contAspect >= fullAspect) {
                    drawH = containerH
                    drawW = containerH * fullAspect
                } else {
                    drawW = containerW
                    drawH = containerW / fullAspect
                }
                val bx = (containerW - drawW) * 0.5f
                val by = (containerH - drawH) * 0.5f
                val bezelRect = Rect(bx, by, bx + drawW, by + drawH)
                val hole = Rect(
                    (bx + cutout.left * drawW - 2f).coerceAtLeast(0f),
                    (by + cutout.top * drawH - 2f).coerceAtLeast(0f),
                    (bx + cutout.right * drawW + 2f).coerceAtMost(containerW),
                    (by + cutout.bottom * drawH + 2f).coerceAtMost(containerH),
                )
                return BezelRenderPlan(
                    mode = BezelAdaptMode.PORTRAIT_DEDICATED,
                    viewportRect = fitNativeInsideHole(hole, nativeW, nativeH, aspectMode),
                    bezelDrawRect = bezelRect,
                    leftPillarColorArgb = leftPillarColorArgb,
                    rightPillarColorArgb = rightPillarColorArgb,
                )
            } else {
                // Non-adapted shrink inside portrait top zone
                if (zoneAspect >= aspect) {
                    drawH = zoneH
                    drawW = zoneH * aspect
                } else {
                    drawW = containerW
                    drawH = containerW / aspect
                }
                val bx = (containerW - drawW) * 0.5f
                val by = zoneTop + (zoneH - drawH) * 0.5f
                val bezelRect = Rect(bx, by, bx + drawW, by + drawH)
                val hole = Rect(
                    (bx + cutout.left * drawW - 2f).coerceAtLeast(0f),
                    (by + cutout.top * drawH - 2f).coerceAtLeast(0f),
                    (bx + cutout.right * drawW + 2f).coerceAtMost(containerW),
                    (by + cutout.bottom * drawH + 2f).coerceAtMost(containerH),
                )
                return BezelRenderPlan(
                    mode = BezelAdaptMode.PORTRAIT_DEDICATED,
                    viewportRect = fitNativeInsideHole(hole, nativeW, nativeH, aspectMode),
                    bezelDrawRect = bezelRect,
                    leftPillarColorArgb = leftPillarColorArgb,
                    rightPillarColorArgb = rightPillarColorArgb,
                )
            }
        }

        // Auto-Adapt a 16:9 Landscape bezel into Portrait without horizontal squishing!
        // Extract left/right pillar art strips around the central screen hole.
        val leftStripWidthNorm = cutout.left.coerceIn(0.06f, 0.25f)
        val rightStripStartNorm = cutout.right.coerceIn(0.75f, 0.94f)
        val sidePad = (usableW * 0.085f).coerceIn(24f, 64f)
        val rimV = 14f

        val availW = (usableW - sidePad * 2f).coerceAtLeast(80f)
        val availH = (zoneH - rimV * 2f).coerceAtLeast(60f)
        val rawHole = Rect(safeLeftPx + sidePad, zoneTop + rimV, safeLeftPx + sidePad + availW, zoneTop + rimV + availH)
        val vpRect = fitNativeInsideHole(rawHole, nativeW, nativeH, aspectMode)

        val frameTop = (vpRect.top - rimV).coerceAtLeast(zoneTop)
        val frameBottom = (vpRect.bottom + rimV).coerceAtMost(zoneBottom)
        val bezelFrameRect = Rect(0f, frameTop, containerW, frameBottom)

        val leftDst = Rect(0f, frameTop, vpRect.left + 2f, frameBottom)
        val rightDst = Rect(vpRect.right - 2f, frameTop, containerW, frameBottom)
        val topBand = Rect(vpRect.left, frameTop, vpRect.right, vpRect.top + 2f)
        val botBand = Rect(vpRect.left, vpRect.bottom - 2f, vpRect.right, frameBottom)

        return BezelRenderPlan(
            mode = BezelAdaptMode.PORTRAIT_AUTO_SPLIT,
            viewportRect = vpRect,
            bezelDrawRect = bezelFrameRect,
            leftStripSrcNorm = NormalizedRect(0f, 0f, leftStripWidthNorm, 1f),
            rightStripSrcNorm = NormalizedRect(rightStripStartNorm, 0f, 1f, 1f),
            leftStripDst = leftDst,
            rightStripDst = rightDst,
            topFrameDst = topBand,
            bottomFrameDst = botBand,
            leftPillarColorArgb = leftPillarColorArgb,
            rightPillarColorArgb = rightPillarColorArgb,
        )
    }

    /**
     * Computes maximum non-overlapping game viewport inside WindowInsets (systemBars + displayCutout)
     * and outside active touch controls / hotkey strips for both portrait and landscape orientations.
     */
    fun computeSafeViewportRect(
        containerW: Float,
        containerH: Float,
        cfg: ScreenRectConfig,
        nativeW: Int,
        nativeH: Int,
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
        controlsVisible: Boolean = true,
        hotkeysVisible: Boolean = true,
        topBarReservePx: Float = 52f,
        bottomHotkeysReservePx: Float = 44f,
        leftControlReservePx: Float = 0f,
        rightControlReservePx: Float = 0f,
        portraitControlsTopPx: Float = containerH * 0.50f,
    ): Rect {
        val cw = containerW.coerceAtLeast(1f)
        val ch = containerH.coerceAtLeast(1f)
        val isLandscape = cw > ch

        if (cfg.screenPreset == 2) {
            return Rect(0f, 0f, cw, ch)
        }

        val safeL = safeLeftPx.coerceIn(0f, cw * 0.35f)
        val safeR = safeRightPx.coerceIn(0f, cw * 0.35f)
        val safeT = safeTopPx.coerceIn(0f, ch * 0.35f)
        val safeB = safeBottomPx.coerceIn(0f, ch * 0.35f)
        val safeW = (cw - safeL - safeR).coerceAtLeast(64f)
        val safeH = (ch - safeT - safeB).coerceAtLeast(64f)

        val nw = nativeW.coerceAtLeast(1).toFloat()
        val nh = nativeH.coerceAtLeast(1).toFloat()

        if (cfg.useCustom || cfg.screenPreset == 4) {
            val boxW = safeW * cfg.widthFraction.coerceIn(0.20f, 1.0f)
            val boxH = safeH * cfg.heightFraction.coerceIn(0.20f, 1.0f)
            val (outW, outH) = fitAspect(boxW, boxH, nw, nh, cfg.aspectMode)
            val cx = safeL + safeW * cfg.centerX.coerceIn(0.05f, 0.95f)
            val cy = safeT + safeH * cfg.centerY.coerceIn(0.05f, 0.95f)
            val left = (cx - outW / 2f).coerceIn(safeL, (cw - safeR - outW).coerceAtLeast(safeL))
            val top = (cy - outH / 2f).coerceIn(safeT, (ch - safeB - outH).coerceAtLeast(safeT))
            return Rect(left, top, left + outW, top + outH)
        }

        val topReserve = if (hotkeysVisible && isLandscape) topBarReservePx.coerceAtLeast(4f) else 4f
        val availLeft: Float
        val availRight: Float
        val availTop: Float
        val availBottom: Float

        if (isLandscape) {
            val lRes = if (controlsVisible) leftControlReservePx.coerceAtLeast(4f) else 4f
            val rRes = if (controlsVisible) rightControlReservePx.coerceAtLeast(4f) else 4f
            availLeft = safeL + lRes
            availRight = (cw - safeR - rRes).coerceAtLeast(availLeft + 64f)
            availTop = safeT
            availBottom = (ch - safeB).coerceAtLeast(availTop + 64f)
        } else {
            val bottomReserve = if (hotkeysVisible) bottomHotkeysReservePx.coerceAtLeast(4f) else 4f
            availLeft = safeL + 4f
            availRight = (cw - safeR - 4f).coerceAtLeast(availLeft + 64f)
            availTop = (safeT + topReserve).coerceAtMost(ch * 0.25f)
            availBottom = if (controlsVisible) {
                min(ch - safeB - 4f, portraitControlsTopPx - bottomReserve).coerceAtLeast(availTop + 64f)
            } else {
                (ch - safeB - bottomReserve - 4f).coerceAtLeast(availTop + 64f)
            }
        }

        val boxW = (availRight - availLeft).coerceAtLeast(64f)
        val boxH = (availBottom - availTop).coerceAtLeast(64f)
        val (outW, outH) = fitAspect(boxW, boxH, nw, nh, cfg.aspectMode)
        val left = if (isLandscape) {
            val centered = safeL + (safeW - outW) * 0.5f
            centered.coerceIn(availLeft, (availRight - outW).coerceAtLeast(availLeft))
        } else {
            availLeft + (boxW - outW) * 0.5f
        }
        val top = availTop + (boxH - outH) * 0.5f
        return Rect(left, top, left + outW, top + outH)
    }

    /** Computes non-overlapping control reserve bounds from active layout positions & density. */
    fun computeControlReserveBounds(
        containerW: Float,
        containerH: Float,
        layout: OrientationControlsLayout,
        overlayScale: Float,
        hiddenControls: Set<String>,
        showRightStick: Boolean,
        densityPxPerDp: Float,
        leftHanded: Boolean = false,
    ): Triple<Float, Float, Float> {
        val scaleBase = overlayScale.coerceIn(0.6f, 1.5f)
        val dpadHalf = (132f * scaleBase * layout.dpadPos.scale.coerceIn(0.6f, 1.6f) * 0.5f) * densityPxPerDp
        val abxyHalf = (152f * scaleBase * layout.abxyPos.scale.coerceIn(0.6f, 1.6f) * 0.5f) * densityPxPerDp
        val rsHalf = (116f * scaleBase * layout.rightStickPos.scale.coerceIn(0.6f, 1.6f) * 0.5f) * densityPxPerDp
        val pillHalfH = 26f * densityPxPerDp

        fun mirrorX(xFrac: Float): Float = if (leftHanded) 1f - xFrac else xFrac

        val leftCandidates = buildList {
            if (!leftHanded) {
                if ("dpad" !in hiddenControls) add(mirrorX(layout.dpadPos.xFraction) * containerW + dpadHalf + 8f * densityPxPerDp)
                if ("kbd" !in hiddenControls) add(mirrorX(layout.kbdTogglePos.xFraction) * containerW + 26f * densityPxPerDp)
                if ("select" !in hiddenControls) add(mirrorX(layout.selectPos.xFraction) * containerW + 34f * densityPxPerDp)
            } else {
                if ("abxy" !in hiddenControls) add(mirrorX(layout.abxyPos.xFraction) * containerW + abxyHalf + 8f * densityPxPerDp)
                if (showRightStick && "rightStick" !in hiddenControls) add(mirrorX(layout.rightStickPos.xFraction) * containerW + rsHalf + 8f * densityPxPerDp)
                if ("mouse" !in hiddenControls) add(mirrorX(layout.mouseTogglePos.xFraction) * containerW + 26f * densityPxPerDp)
                if ("start" !in hiddenControls) add(mirrorX(layout.startPos.xFraction) * containerW + 34f * densityPxPerDp)
            }
        }
        val rightCandidates = buildList {
            if (!leftHanded) {
                if ("abxy" !in hiddenControls) add(containerW - (mirrorX(layout.abxyPos.xFraction) * containerW - abxyHalf - 8f * densityPxPerDp))
                if (showRightStick && "rightStick" !in hiddenControls) add(containerW - (mirrorX(layout.rightStickPos.xFraction) * containerW - rsHalf - 8f * densityPxPerDp))
                if ("mouse" !in hiddenControls) add(containerW - (mirrorX(layout.mouseTogglePos.xFraction) * containerW - 26f * densityPxPerDp))
                if ("start" !in hiddenControls) add(containerW - (mirrorX(layout.startPos.xFraction) * containerW - 34f * densityPxPerDp))
            } else {
                if ("dpad" !in hiddenControls) add(containerW - (mirrorX(layout.dpadPos.xFraction) * containerW - dpadHalf - 8f * densityPxPerDp))
                if ("kbd" !in hiddenControls) add(containerW - (mirrorX(layout.kbdTogglePos.xFraction) * containerW - 26f * densityPxPerDp))
                if ("select" !in hiddenControls) add(containerW - (mirrorX(layout.selectPos.xFraction) * containerW - 34f * densityPxPerDp))
            }
        }
        val portraitTopCandidates = buildList {
            if ("dpad" !in hiddenControls) add(layout.dpadPos.yFraction * containerH - dpadHalf - 8f * densityPxPerDp)
            if ("abxy" !in hiddenControls) add(layout.abxyPos.yFraction * containerH - abxyHalf - 8f * densityPxPerDp)
            if (showRightStick && "rightStick" !in hiddenControls) add(layout.rightStickPos.yFraction * containerH - rsHalf - 8f * densityPxPerDp)
            if ("kbd" !in hiddenControls) add(layout.kbdTogglePos.yFraction * containerH - pillHalfH)
            if ("mouse" !in hiddenControls) add(layout.mouseTogglePos.yFraction * containerH - pillHalfH)
            if ("esc" !in hiddenControls) add(layout.escKeyPos.yFraction * containerH - pillHalfH)
            if ("enter" !in hiddenControls) add(layout.enterKeyPos.yFraction * containerH - pillHalfH)
        }
        val leftReserve = (leftCandidates.maxOrNull() ?: 0f).coerceIn(0f, containerW * 0.34f)
        val rightReserve = (rightCandidates.maxOrNull() ?: 0f).coerceIn(0f, containerW * 0.34f)
        val portraitTop = (portraitTopCandidates.minOrNull() ?: (containerH * 0.52f)).coerceIn(containerH * 0.30f, containerH * 0.85f)
        return Triple(leftReserve, rightReserve, portraitTop)
    }

    private fun fitAspect(maxW: Float, maxH: Float, nw: Float, nh: Float, aspectMode: Int): Pair<Float, Float> {
        return when (aspectMode) {
            2, 3 -> maxW to maxH
            1 -> {
                val scale = min(maxW / nw, maxH / nh).toInt().coerceAtLeast(1).toFloat()
                (nw * scale).coerceAtMost(maxW) to (nh * scale).coerceAtMost(maxH)
            }
            else -> {
                val aspect = nw / nh
                if (maxW / maxH > aspect) (maxH * aspect) to maxH else maxW to (maxW / aspect)
            }
        }
    }

    private fun fitNativeInsideHole(
        hole: Rect,
        nativeW: Int,
        nativeH: Int,
        aspectMode: Int,
    ): Rect {
        val nw = nativeW.coerceAtLeast(1).toFloat()
        val nh = nativeH.coerceAtLeast(1).toFloat()
        val hw = hole.width.coerceAtLeast(1f)
        val hh = hole.height.coerceAtLeast(1f)
        val (outW, outH) = when (aspectMode) {
            2, 3 -> hw to hh
            1 -> {
                val s = min(hw / nw, hh / nh).toInt().coerceAtLeast(1).toFloat()
                (nw * s).coerceAtMost(hw) to (nh * s).coerceAtMost(hh)
            }
            else -> {
                val asp = nw / nh
                if (hw / hh > asp) (hh * asp) to hh else hw to (hw / asp)
            }
        }
        val cx = (hole.left + hole.right) * 0.5f
        val cy = (hole.top + hole.bottom) * 0.5f
        return Rect(cx - outW * 0.5f, cy - outH * 0.5f, cx + outW * 0.5f, cy + outH * 0.5f)
    }
}
