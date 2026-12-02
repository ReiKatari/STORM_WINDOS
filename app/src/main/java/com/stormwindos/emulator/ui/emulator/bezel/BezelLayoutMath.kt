package com.stormwindos.emulator.ui.emulator.bezel

import androidx.compose.ui.geometry.Rect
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
    ): BezelRenderPlan {
        val bw = imgW.coerceAtLeast(1).toFloat()
        val bh = imgH.coerceAtLeast(1).toFloat()
        val bezelAspect = bw / bh
        val containerAspect = containerW / containerH

        val drawW: Float
        val drawH: Float
        if (containerAspect >= bezelAspect) {
            drawH = containerH
            drawW = containerH * bezelAspect
        } else {
            drawW = containerW
            drawH = containerW / bezelAspect
        }
        val bx = (containerW - drawW) * 0.5f
        val by = (containerH - drawH) * 0.5f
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
    ): BezelRenderPlan {
        // Reserve clean room below top bar and above portrait controls
        val zoneTop = containerH * 0.068f
        val zoneBottom = containerH * if (showVirtualControls) 0.555f else 0.96f
        val zoneH = (zoneBottom - zoneTop).coerceAtLeast(100f)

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
        val sidePad = (containerW * 0.085f).coerceIn(24f, 64f)
        val rimV = 14f

        val availW = (containerW - sidePad * 2f).coerceAtLeast(80f)
        val availH = (zoneH - rimV * 2f).coerceAtLeast(60f)
        val rawHole = Rect(sidePad, zoneTop + rimV, sidePad + availW, zoneTop + rimV + availH)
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
