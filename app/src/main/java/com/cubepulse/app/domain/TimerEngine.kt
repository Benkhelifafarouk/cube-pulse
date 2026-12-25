package com.cubepulse.app.domain

enum class TimerStatus { IDLE, RUNNING, PAUSED, COMPLETED }

data class TimerSnapshot(
    val durationMinutes: Int,
    val remainingMillis: Long,
    val status: TimerStatus
)

data class TimerState(
    val durationMinutes: Int = TimerDuration.DEFAULT_MINUTES,
    val remainingMillis: Long = TimerDuration.totalMillis(TimerDuration.DEFAULT_MINUTES),
    val status: TimerStatus = TimerStatus.IDLE,
    val exitLockEnabled: Boolean = false,
    val lastUndo: TimerSnapshot? = null
) {
    val totalMillis: Long get() = TimerDuration.totalMillis(durationMinutes)

    val remainingRatio: Float
        get() = if (totalMillis <= 0L) 0f else {
            (remainingMillis.toDouble() / totalMillis.toDouble()).coerceIn(0.0, 1.0).toFloat()
        }

    val isSessionActive: Boolean get() = status == TimerStatus.RUNNING || status == TimerStatus.PAUSED

    val isExitLockActive: Boolean get() = exitLockEnabled && isSessionActive

    val canUndo: Boolean get() = lastUndo != null
}

data class GestureApplyResult(
    val state: TimerState,
    val applied: Boolean,
    val previousMinutes: Int,
    val newMinutes: Int
)

/**
 * Deterministic timer state machine. It has no Android dependencies and takes
 * the current monotonic time as a parameter, which keeps all timing rules
 * unit-testable. The ViewModel only owns the ticking coroutine and persistence.
 */
class TimerEngine(initialState: TimerState = TimerState()) {
    var state: TimerState = initialState
        private set

    private var endAtMillis: Long? = null

    val isTicking: Boolean get() = state.status == TimerStatus.RUNNING && endAtMillis != null

    /** Remaining milliseconds at [now], without mutating state. */
    fun remainingAt(now: Long): Long {
        if (state.status != TimerStatus.RUNNING) return state.remainingMillis
        val end = endAtMillis ?: return state.remainingMillis
        return (end - now).coerceAtLeast(0L)
    }

    /** Manually selects a duration. A running timer restarts at the new length. */
    fun selectDuration(minutes: Int, now: Long): TimerState {
        val newMinutes = TimerDuration.clamp(minutes)
        if (newMinutes == state.durationMinutes && state.status != TimerStatus.COMPLETED) {
            return state
        }
        val total = TimerDuration.totalMillis(newMinutes)
        state = when (state.status) {
            TimerStatus.RUNNING -> {
                endAtMillis = now + total
                state.copy(
                    durationMinutes = newMinutes,
                    remainingMillis = total,
                    status = TimerStatus.RUNNING,
                    lastUndo = null
                )
            }

            TimerStatus.PAUSED -> {
                endAtMillis = null
                state.copy(
                    durationMinutes = newMinutes,
                    remainingMillis = total,
                    status = TimerStatus.PAUSED,
                    lastUndo = null
                )
            }

            TimerStatus.IDLE, TimerStatus.COMPLETED -> {
                endAtMillis = null
                state.copy(
                    durationMinutes = newMinutes,
                    remainingMillis = total,
                    status = TimerStatus.IDLE,
                    lastUndo = null
                )
            }
        }
        return state
    }

    /**
     * Applies a gesture-triggered duration change and remembers a snapshot for
     * Undo. Returns applied = false when the duration would not change (for
     * example doubling at the 120 minute clamp).
     */
    fun changeDurationByGesture(newMinutes: Int, now: Long): GestureApplyResult {
        val target = TimerDuration.clamp(newMinutes)
        val previous = state
        if (target == previous.durationMinutes) {
            return GestureApplyResult(previous, applied = false, previousMinutes = previous.durationMinutes, newMinutes = target)
        }
        val snapshot = TimerSnapshot(previous.durationMinutes, previous.remainingMillis, previous.status)
        val total = TimerDuration.totalMillis(target)
        val nextState = when (previous.status) {
            TimerStatus.RUNNING -> {
                endAtMillis = now + total
                previous.copy(
                    durationMinutes = target,
                    remainingMillis = total,
                    status = TimerStatus.RUNNING,
                    lastUndo = snapshot
                )
            }

            TimerStatus.PAUSED -> {
                endAtMillis = null
                previous.copy(
                    durationMinutes = target,
                    remainingMillis = total,
                    status = TimerStatus.PAUSED,
                    lastUndo = snapshot
                )
            }

            TimerStatus.IDLE, TimerStatus.COMPLETED -> {
                endAtMillis = null
                previous.copy(
                    durationMinutes = target,
                    remainingMillis = total,
                    status = TimerStatus.IDLE,
                    lastUndo = snapshot
                )
            }
        }
        state = nextState
        return GestureApplyResult(nextState, applied = true, previousMinutes = previous.durationMinutes, newMinutes = target)
    }

    /**
     * Restores the snapshot captured by the last gesture change. A timer that
     * was running before the gesture resumes with its previous remaining time.
     */
    fun undoLastGesture(now: Long): Boolean {
        val snapshot = state.lastUndo ?: return false
        val restoredRemaining = snapshot.remainingMillis.coerceIn(0L, TimerDuration.totalMillis(snapshot.durationMinutes))
        endAtMillis = if (snapshot.status == TimerStatus.RUNNING) now + restoredRemaining else null
        state = state.copy(
            durationMinutes = snapshot.durationMinutes,
            remainingMillis = restoredRemaining,
            status = snapshot.status,
            lastUndo = null
        )
        return true
    }

    fun startOrPause(now: Long): TimerState {
        val current = state.copy(lastUndo = null)
        state = when (current.status) {
            TimerStatus.IDLE -> {
                val remaining = if (current.remainingMillis > 0L) current.remainingMillis else current.totalMillis
                endAtMillis = now + remaining
                current.copy(status = TimerStatus.RUNNING, remainingMillis = remaining)
            }

            TimerStatus.RUNNING -> {
                val remaining = remainingAt(now)
                endAtMillis = null
                if (remaining <= 0L) {
                    current.copy(status = TimerStatus.COMPLETED, remainingMillis = 0L)
                } else {
                    current.copy(status = TimerStatus.PAUSED, remainingMillis = remaining)
                }
            }

            TimerStatus.PAUSED -> {
                val remaining = if (current.remainingMillis > 0L) current.remainingMillis else current.totalMillis
                endAtMillis = now + remaining
                current.copy(status = TimerStatus.RUNNING, remainingMillis = remaining)
            }

            TimerStatus.COMPLETED -> {
                endAtMillis = now + current.totalMillis
                current.copy(status = TimerStatus.RUNNING, remainingMillis = current.totalMillis)
            }
        }
        return state
    }

    /** One-tap Restart / Repeat. Works while running, paused or after completion. */
    fun restart(now: Long): TimerState {
        val total = state.totalMillis
        endAtMillis = now + total
        state = state.copy(
            remainingMillis = total,
            status = TimerStatus.RUNNING,
            lastUndo = null
        )
        return state
    }

    fun reset(): TimerState {
        endAtMillis = null
        state = state.copy(
            remainingMillis = state.totalMillis,
            status = TimerStatus.IDLE,
            exitLockEnabled = false,
            lastUndo = null
        )
        return state
    }

    /** Advances a running timer. Returns true when this tick completes the session. */
    fun tick(now: Long): Boolean {
        if (state.status != TimerStatus.RUNNING) return false
        val end = endAtMillis ?: return false
        val remaining = (end - now).coerceAtLeast(0L)
        if (remaining <= 0L) {
            endAtMillis = null
            state = state.copy(
                remainingMillis = 0L,
                status = TimerStatus.COMPLETED,
                lastUndo = null
            )
            return true
        }
        if (remaining != state.remainingMillis) {
            state = state.copy(remainingMillis = remaining)
        }
        return false
    }

    fun setExitLockEnabled(enabled: Boolean): TimerState {
        state = state.copy(exitLockEnabled = enabled)
        return state
    }

    /** Clears the Undo snapshot without changing the timer, e.g. after manual edits. */
    fun clearUndo(): TimerState {
        if (state.lastUndo != null) state = state.copy(lastUndo = null)
        return state
    }
}
