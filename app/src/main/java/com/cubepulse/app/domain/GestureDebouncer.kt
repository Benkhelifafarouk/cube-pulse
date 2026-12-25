package com.cubepulse.app.domain

data class PendingGesture(
    val gesture: GestureType,
    val proposedAt: Long,
    val token: Long
)

/**
 * Confirmation window for gesture-triggered changes.
 *
 * A proposal is only eligible once [windowMs] (clamped to 400-600 ms) has
 * elapsed. Any newer proposal replaces the previous one, and [confirmDue]
 * consumes the proposal so a single gesture can never apply twice.
 */
class GestureDebouncer(windowMs: Int = GestureRules.DEFAULT_DEBOUNCE_MS) {
    val windowMs: Int = GestureRules.clampDebounce(windowMs)

    private var pending: PendingGesture? = null
    private var nextToken: Long = 0L

    val pendingGesture: PendingGesture? get() = pending

    fun propose(gesture: GestureType, now: Long): PendingGesture {
        nextToken += 1L
        val proposal = PendingGesture(gesture, now, nextToken)
        pending = proposal
        return proposal
    }

    fun remainingMs(now: Long): Long {
        val proposal = pending ?: return 0L
        return (windowMs - (now - proposal.proposedAt)).coerceAtLeast(0L)
    }

    /** Returns and consumes the pending gesture once its confirmation window elapsed. */
    fun confirmDue(now: Long): PendingGesture? {
        val proposal = pending ?: return null
        if (now - proposal.proposedAt < windowMs) return null
        pending = null
        return proposal
    }

    /** Clears a proposal only when [token] is still the active one. */
    fun cancelIfToken(token: Long): Boolean {
        if (pending?.token != token) return false
        pending = null
        return true
    }

    fun cancel() {
        pending = null
    }
}
