package com.stormwindos.emulator.ui.emulator

/**
 * Fractional frame-step accumulator for configurable Rewind speeds (0.5x .. 4.0x).
 */
class RewindSpeedStepper {
    var accum: Float = 0f
        private set

    fun reset() {
        accum = 0f
    }

    fun computeSteps(speedMultiplier: Float, rewindInterval: Int = 1): Int {
        val m = clampSpeed(speedMultiplier)
        val rate = when {
            m <= 0.55f -> 0.10f
            m <= 1.05f -> 0.25f
            m <= 1.55f -> 0.50f
            m <= 2.05f -> 1.00f
            m <= 3.05f -> 2.00f
            else -> 3.50f
        }
        val interval = rewindInterval.coerceAtLeast(1).toFloat()
        accum += rate / interval
        var steps = 0
        while (accum >= 1.0f) {
            accum -= 1.0f
            steps++
        }
        return steps
    }

    fun accumulateSteps(speedMultiplier: Float, rewindInterval: Int = 1): Int =
        computeSteps(speedMultiplier, rewindInterval)

    companion object {
        val PRESETS: List<Float> = listOf(0.5f, 1.0f, 1.5f, 2.0f, 3.0f, 4.0f)

        fun clampSpeed(speedMultiplier: Float): Float =
            if (speedMultiplier.isNaN() || !speedMultiplier.isFinite()) 1.0f else speedMultiplier.coerceIn(0.5f, 4.0f)
    }
}
