package com.cubepulse.app.domain

/**
 * Pure duration rules shared by the timer UI, gesture handling and tests.
 *
 * Durations are represented as whole minutes. Presets cycle through [presets];
 * doubling clamps at [MAX_MINUTES] so a session can never exceed two hours.
 */
object TimerDuration {
    val presets: List<Int> = listOf(5, 15, 30, 60)
    const val MIN_MINUTES: Int = 5
    const val MAX_MINUTES: Int = 120
    const val DEFAULT_MINUTES: Int = 15
    const val MILLIS_PER_MINUTE: Long = 60_000L

    fun clamp(minutes: Int): Int = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)

    /**
     * Returns the next preset strictly greater than [currentMinutes], wrapping
     * back to the first preset. Works for doubled/custom durations too:
     * 10 -> 15, 40 -> 60, 80 -> 5, 120 -> 5.
     */
    fun nextPreset(currentMinutes: Int): Int =
        presets.firstOrNull { it > currentMinutes } ?: presets.first()

    /** Doubles the current duration and clamps the result at [MAX_MINUTES]. */
    fun double(currentMinutes: Int): Int {
        val safe = clamp(currentMinutes)
        return (safe.toLong() * 2L).coerceAtMost(MAX_MINUTES.toLong()).toInt()
    }

    fun isPreset(minutes: Int): Boolean = minutes in presets

    fun totalMillis(minutes: Int): Long = clamp(minutes).toLong() * MILLIS_PER_MINUTE

    /**
     * Formats a countdown as MM:SS using ceiling semantics: a fresh 15 minute
     * timer reads 15:00 and the final partial second reads 00:01 until it
     * actually reaches zero.
     */
    fun formatClock(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return "%02d:%02d".format(minutes, seconds)
    }
}
