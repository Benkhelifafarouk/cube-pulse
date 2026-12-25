package com.cubepulse.app.domain

/**
 * Exit Lock is an in-app speed bump, not an OS-level kiosk. It is off by
 * default, explicitly toggled per session, and only active while a session is
 * running or paused. Completing or resetting a session releases the lock.
 */
object ExitLockPolicy {
    const val HOLD_TO_EXIT_MS: Long = 1_500L

    fun isLockActive(enabled: Boolean, status: TimerStatus): Boolean =
        enabled && (status == TimerStatus.RUNNING || status == TimerStatus.PAUSED)

    fun holdProgress(elapsedMs: Long): Float =
        (elapsedMs.coerceAtLeast(0L).toDouble() / HOLD_TO_EXIT_MS.toDouble())
            .coerceIn(0.0, 1.0)
            .toFloat()

    fun isHoldComplete(elapsedMs: Long): Boolean = elapsedMs >= HOLD_TO_EXIT_MS
}
