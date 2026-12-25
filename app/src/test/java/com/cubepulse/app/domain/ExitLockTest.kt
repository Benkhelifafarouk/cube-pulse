package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExitLockTest {

    @Test
    fun `exit lock is off by default`() {
        val engine = TimerEngine()
        assertFalse(engine.state.exitLockEnabled)
        assertFalse(engine.state.isExitLockActive)
    }

    @Test
    fun `exit lock requires explicit toggle and an active session`() {
        assertFalse(ExitLockPolicy.isLockActive(enabled = false, status = TimerStatus.RUNNING))
        assertFalse(ExitLockPolicy.isLockActive(enabled = false, status = TimerStatus.PAUSED))
        assertFalse(ExitLockPolicy.isLockActive(enabled = true, status = TimerStatus.IDLE))
        assertFalse(ExitLockPolicy.isLockActive(enabled = true, status = TimerStatus.COMPLETED))
        assertTrue(ExitLockPolicy.isLockActive(enabled = true, status = TimerStatus.RUNNING))
        assertTrue(ExitLockPolicy.isLockActive(enabled = true, status = TimerStatus.PAUSED))
    }

    @Test
    fun `exit lock can be toggled per session and reset clears it`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 0L)
        engine.setExitLockEnabled(true)
        assertTrue(engine.state.isExitLockActive)

        engine.setExitLockEnabled(false)
        assertFalse(engine.state.isExitLockActive)

        engine.setExitLockEnabled(true)
        engine.reset()
        assertFalse(engine.state.exitLockEnabled)
        assertFalse(engine.state.isExitLockActive)
    }

    @Test
    fun `hold to exit progresses linearly and completes at 1500 ms`() {
        assertEquals(0f, ExitLockPolicy.holdProgress(0L), 0.0001f)
        assertEquals(0.5f, ExitLockPolicy.holdProgress(750L), 0.0001f)
        assertEquals(1f, ExitLockPolicy.holdProgress(1_500L), 0.0001f)
        assertEquals(1f, ExitLockPolicy.holdProgress(5_000L), 0.0001f)
        assertEquals(0f, ExitLockPolicy.holdProgress(-100L), 0.0001f)

        assertFalse(ExitLockPolicy.isHoldComplete(1_499L))
        assertTrue(ExitLockPolicy.isHoldComplete(1_500L))
        assertTrue(ExitLockPolicy.isHoldComplete(2_000L))
    }

    @Test
    fun `completion releases the lock visually and repeat re-arms the session toggle`() {
        val engine = TimerEngine()
        engine.selectDuration(5, now = 0L)
        engine.setExitLockEnabled(true)
        engine.startOrPause(now = 0L)
        assertTrue(engine.state.isExitLockActive)

        engine.tick(now = 5 * 60_000L)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
        assertFalse(engine.state.isExitLockActive)

        engine.restart(now = 6 * 60_000L)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertTrue(engine.state.isExitLockActive)
    }
}
