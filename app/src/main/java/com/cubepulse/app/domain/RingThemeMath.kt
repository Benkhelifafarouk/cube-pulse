package com.cubepulse.app.domain

import kotlin.math.ceil

enum class VisualTheme(val storageKey: String) {
    SPECTRUM("spectrum"),
    AMBER("amber");

    companion object {
        fun fromKey(key: String?): VisualTheme =
            entries.firstOrNull { it.storageKey == key } ?: SPECTRUM
    }
}

/**
 * Progress snapshot consumed by both timer rings.
 *
 * [activeSegments] / [activeTicks] describe how many visual units remain lit,
 * while [sweepDegrees] is the remaining arc length. All values shrink
 * monotonically as time elapses and reach zero at completion.
 */
data class RingProgress(
    val remainingRatio: Float,
    val elapsedRatio: Float,
    val sweepDegrees: Float,
    val activeSegments: Int,
    val totalSegments: Int,
    val activeTicks: Int,
    val totalTicks: Int,
    val isComplete: Boolean
)

object RingThemeMath {
    const val SPECTRUM_SEGMENTS: Int = 16
    const val SPECTRUM_SEGMENT_GAP_DEGREES: Float = 4.5f
    const val AMBER_TICKS: Int = 60
    const val START_ANGLE_DEGREES: Float = -90f

    fun remainingRatio(remainingMillis: Long, totalMillis: Long): Float {
        if (totalMillis <= 0L) return 0f
        return (remainingMillis.coerceAtLeast(0L).toDouble() / totalMillis.toDouble())
            .coerceIn(0.0, 1.0)
            .toFloat()
    }

    /** Number of lit units with ceiling semantics: any remaining time lights at least one. */
    fun activeUnits(remainingRatio: Float, totalUnits: Int): Int {
        if (remainingRatio <= 0f || totalUnits <= 0) return 0
        return ceil(remainingRatio.coerceAtMost(1f) * totalUnits).toInt().coerceIn(1, totalUnits)
    }

    fun spectrumProgress(remainingMillis: Long, totalMillis: Long): RingProgress {
        val ratio = remainingRatio(remainingMillis, totalMillis)
        val active = activeUnits(ratio, SPECTRUM_SEGMENTS)
        return RingProgress(
            remainingRatio = ratio,
            elapsedRatio = 1f - ratio,
            sweepDegrees = 360f * ratio,
            activeSegments = active,
            totalSegments = SPECTRUM_SEGMENTS,
            activeTicks = 0,
            totalTicks = 0,
            isComplete = ratio <= 0f
        )
    }

    fun amberProgress(remainingMillis: Long, totalMillis: Long): RingProgress {
        val ratio = remainingRatio(remainingMillis, totalMillis)
        val active = activeUnits(ratio, AMBER_TICKS)
        return RingProgress(
            remainingRatio = ratio,
            elapsedRatio = 1f - ratio,
            sweepDegrees = 360f * ratio,
            activeSegments = 0,
            totalSegments = 0,
            activeTicks = active,
            totalTicks = AMBER_TICKS,
            isComplete = ratio <= 0f
        )
    }

    fun segmentSweepDegrees(totalSegments: Int, gapDegrees: Float): Float =
        if (totalSegments <= 0) 0f else (360f / totalSegments) - gapDegrees

    fun segmentStartAngle(index: Int, totalSegments: Int): Float =
        if (totalSegments <= 0) START_ANGLE_DEGREES else START_ANGLE_DEGREES + index * (360f / totalSegments)

    fun tickAngle(index: Int, totalTicks: Int): Float =
        if (totalTicks <= 0) START_ANGLE_DEGREES else START_ANGLE_DEGREES + index * (360f / totalTicks)
}
