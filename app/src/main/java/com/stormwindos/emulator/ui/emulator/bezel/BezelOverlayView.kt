package com.stormwindos.emulator.ui.emulator.bezel

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect as AndroidRect
import android.graphics.RectF as AndroidRectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.stormwindos.emulator.data.LoadedBezelGraphics
import kotlin.math.roundToInt

/**
 * Draws the active graphic bezel overlay in either full landscape mode (with ultrawide
 * side pillar extension), dedicated portrait mode, or smart portrait auto-adaptation
 * mode (slicing left/right art pillars around the centered 4:3 screen without squishing).
 */
@Composable
fun BezelOverlayView(
    graphics: LoadedBezelGraphics,
    plan: BezelRenderPlan,
    opacity: Float,
    modifier: Modifier = Modifier,
) {
    val alpha = opacity.coerceIn(0.15f, 1.0f)
    val paint = remember {
        AndroidPaint().apply {
            isFilterBitmap = true
        }
    }
    val srcRect = remember { AndroidRect() }
    val dstRect = remember { AndroidRectF() }
    Canvas(modifier = modifier.fillMaxSize()) {
        val activeBitmap = when {
            plan.mode == BezelAdaptMode.PORTRAIT_DEDICATED && graphics.portraitBitmap != null -> graphics.portraitBitmap
            else -> graphics.landscapeBitmap ?: graphics.portraitBitmap
        } ?: return@Canvas

        val leftColor = Color(plan.leftPillarColorArgb).copy(alpha = alpha)
        val rightColor = Color(plan.rightPillarColorArgb).copy(alpha = alpha)

        when (plan.mode) {
            BezelAdaptMode.LANDSCAPE_FIT,
            BezelAdaptMode.PORTRAIT_DEDICATED -> {
                // Seamless ultrawide or pillarbox outer fill outside bezel borders
                plan.leftStripDst?.let { dst ->
                    drawRect(color = leftColor, topLeft = Offset(dst.left, dst.top), size = Size(dst.width, dst.height))
                }
                plan.rightStripDst?.let { dst ->
                    drawRect(color = rightColor, topLeft = Offset(dst.left, dst.top), size = Size(dst.width, dst.height))
                }
                drawImageRect(
                    bitmap = activeBitmap,
                    srcNorm = NormalizedRect(0f, 0f, 1f, 1f),
                    dst = plan.bezelDrawRect,
                    alpha = alpha,
                    paint = paint,
                    srcRect = srcRect,
                    dstRect = dstRect,
                )
            }

            BezelAdaptMode.PORTRAIT_AUTO_SPLIT -> {
                // Draw left & right artwork pillars sliced from the 16:9 bezel
                val lSrc = plan.leftStripSrcNorm
                val lDst = plan.leftStripDst
                if (lSrc != null && lDst != null) {
                    drawRect(color = leftColor, topLeft = Offset(lDst.left, lDst.top), size = Size(lDst.width, lDst.height))
                    drawImageRect(activeBitmap, lSrc, lDst, alpha, paint, srcRect, dstRect)
                }

                val rSrc = plan.rightStripSrcNorm
                val rDst = plan.rightStripDst
                if (rSrc != null && rDst != null) {
                    drawRect(color = rightColor, topLeft = Offset(rDst.left, rDst.top), size = Size(rDst.width, rDst.height))
                    drawImageRect(activeBitmap, rSrc, rDst, alpha, paint, srcRect, dstRect)
                }

                // Draw top & bottom molded monitor bands framing the central screen
                plan.topFrameDst?.let { band ->
                    drawBezelRimBand(band, leftColor, rightColor, alpha, isTop = true)
                }
                plan.bottomFrameDst?.let { band ->
                    drawBezelRimBand(band, leftColor, rightColor, alpha, isTop = false)
                }
            }
        }
    }
}

private fun DrawScope.drawBezelRimBand(
    band: Rect,
    leftColor: Color,
    rightColor: Color,
    alpha: Float,
    isTop: Boolean,
) {
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(leftColor, Color(0xFF1A1E28).copy(alpha = alpha), rightColor),
        ),
        topLeft = Offset(band.left, band.top),
        size = Size(band.width, band.height),
    )
    val rimY = if (isTop) band.bottom - 2.5f else band.top + 1.5f
    drawLine(
        color = Color(0xCC06080D).copy(alpha = alpha),
        start = Offset(band.left, rimY),
        end = Offset(band.right, rimY),
        strokeWidth = 3f,
    )
}

private fun DrawScope.drawImageRect(
    bitmap: Bitmap,
    srcNorm: NormalizedRect,
    dst: Rect,
    alpha: Float,
    paint: AndroidPaint,
    srcRect: AndroidRect,
    dstRect: AndroidRectF,
) {
    val sx = (srcNorm.left * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
    val sy = (srcNorm.top * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
    val sw = (srcNorm.width * bitmap.width).roundToInt().coerceIn(1, bitmap.width - sx)
    val sh = (srcNorm.height * bitmap.height).roundToInt().coerceIn(1, bitmap.height - sy)

    drawIntoCanvas { canvas ->
        paint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        srcRect.set(sx, sy, sx + sw, sy + sh)
        dstRect.set(dst.left, dst.top, dst.right, dst.bottom)
        canvas.nativeCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)
    }
}
