package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {

    private val minute = 60_000L

    @Test
    fun `initial state is an idle fifteen minute timer with exit lock off`() {
        val state = TimerEngine().state
        assertEquals(15, state.durationMinutes)
        assertEquals(15 * minute, state.remainingMillis)
        assertEquals(TimerStatus.IDLE, state.status)
        assertFalse(state.exitLockEnabled)
        assertFalse(state.isExitLockActive)
        assertNull(state.lastUndo)
    }

    @Test
    fun `running timer counts down and completes exactly at zero`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 1_000L)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertTrue(engine.isTicking)

        assertFalse(engine.tick(now = 61_000L))
        assertEquals(14 * minute, engine.state.remainingMillis)
        assertEquals(14f / 15f, engine.state.remainingRatio, 0.0001f)

        assertTrue(engine.tick(now = 1_000L + 15 * minute))
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
        assertEquals(0L, engine.state.remainingMillis)
        assertFalse(engine.isTicking)
    }

    @Test
    fun `pause preserves remaining time and resume continues from there`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 0L)
        engine.tick(now = 10_000L)
        engine.startOrPause(now = 10_000L)
        assertEquals(TimerStatus.PAUSED, engine.state.status)
        assertEquals(15 * minute - 10_000L, engine.state.remainingMillis)

        assertFalse(engine.tick(now = 5_000_000L))
        assertEquals(15 * minute - 10_000L, engine.state.remainingMillis)

        engine.startOrPause(now = 20_000L)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        engine.tick(now = 20_000L + (15 * minute - 10_000L))
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
    }

    @Test
    fun `selecting a preset resets remaining time and restarts a running timer`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 0L)
        engine.tick(now = 60_000L)
        engine.selectDuration(30, now = 60_000L)
        assertEquals(30, engine.state.durationMinutes)
        assertEquals(30 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertTrue(engine.isTicking)
        engine.tick(now = 60_000L + 30 * minute)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
    }

    @Test
    fun `selecting a preset while idle or paused updates duration without starting`() {
        val idle = TimerEngine()
        idle.selectDuration(5, now = 0L)
        assertEquals(5, idle.state.durationMinutes)
        assertEquals(5 * minute, idle.state.remainingMillis)
        assertEquals(TimerStatus.IDLE, idle.state.status)

        val paused = TimerEngine()
        paused.startOrPause(now = 0L)
        paused.tick(now = 1_000L)
        paused.startOrPause(now = 1_000L)
        paused.selectDuration(60, now = 2_000L)
        assertEquals(60, paused.state.durationMinutes)
        assertEquals(60 * minute, paused.state.remainingMillis)
        assertEquals(TimerStatus.PAUSED, paused.state.status)
        assertFalse(paused.isTicking)
    }

    @Test
    fun `gesture change doubles duration and undo restores previous state while idle`() {
        val engine = TimerEngine()
        val result = engine.changeDurationByGesture(TimerDuration.double(15), now = 0L)
        assertTrue(result.applied)
        assertEquals(15, result.previousMinutes)
        assertEquals(30, result.newMinutes)
        assertEquals(30, engine.state.durationMinutes)
        assertEquals(30 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.IDLE, engine.state.status)
        assertNotNull(engine.state.lastUndo)
        assertTrue(engine.state.canUndo)

        assertTrue(engine.undoLastGesture(now = 100L))
        assertEquals(15, engine.state.durationMinutes)
        assertEquals(15 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.IDLE, engine.state.status)
        assertNull(engine.state.lastUndo)
    }

    @Test
    fun `undo restores remaining time and running status after a gesture during a session`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 0L)
        engine.tick(now = 60_000L) // 14:00 left
        assertEquals(14 * minute, engine.state.remainingMillis)

        val result = engine.changeDurationByGesture(TimerDuration.double(15), now = 60_000L)
        assertTrue(result.applied)
        assertEquals(30, engine.state.durationMinutes)
        assertEquals(30 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.RUNNING, engine.state.status)

        assertTrue(engine.undoLastGesture(now = 60_000L))
        assertEquals(15, engine.state.durationMinutes)
        assertEquals(14 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertTrue(engine.isTicking)

        // The restored timer resumes with its original remaining time, not a fresh 15 minutes.
        assertFalse(engine.tick(now = 60_000L + 13 * minute))
        assertEquals(1 * minute, engine.state.remainingMillis)
        assertTrue(engine.tick(now = 60_000L + 14 * minute))
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
    }

    @Test
    fun `undo restores paused status and remaining time`() {
        val engine = TimerEngine()
        engine.selectDuration(30, now = 0L)
        engine.startOrPause(now = 0L)
        engine.tick(now = 5 * minute)
        engine.startOrPause(now = 5 * minute) // paused with 25:00 left
        engine.changeDurationByGesture(60, now = 5 * minute)
        assertEquals(60, engine.state.durationMinutes)
        assertEquals(TimerStatus.PAUSED, engine.state.status)

        assertTrue(engine.undoLastGesture(now = 6 * minute))
        assertEquals(30, engine.state.durationMinutes)
        assertEquals(25 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.PAUSED, engine.state.status)
        assertFalse(engine.isTicking)
    }

    @Test
    fun `gesture change that does not alter duration is rejected without undo snapshot`() {
        val engine = TimerEngine()
        engine.selectDuration(120, now = 0L)
        val result = engine.changeDurationByGesture(TimerDuration.double(120), now = 100L)
        assertFalse(result.applied)
        assertEquals(120, engine.state.durationMinutes)
        assertNull(engine.state.lastUndo)
        assertFalse(engine.undoLastGesture(now = 200L))
    }

    @Test
    fun `gesture on completed timer starts a fresh idle timer and undo restores completion`() {
        val engine = TimerEngine()
        engine.selectDuration(5, now = 0L)
        engine.startOrPause(now = 0L)
        engine.tick(now = 5 * minute)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)

        val result = engine.changeDurationByGesture(15, now = 5 * minute)
        assertTrue(result.applied)
        assertEquals(15, engine.state.durationMinutes)
        assertEquals(15 * minute, engine.state.remainingMillis)
        assertEquals(TimerStatus.IDLE, engine.state.status)

        assertTrue(engine.undoLastGesture(now = 5 * minute))
        assertEquals(5, engine.state.durationMinutes)
        assertEquals(0L, engine.state.remainingMillis)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
    }

    @Test
    fun `manual controls clear the gesture undo snapshot`() {
        val engine = TimerEngine()
        engine.changeDurationByGesture(30, now = 0L)
        assertTrue(engine.state.canUndo)
        engine.startOrPause(now = 0L)
        assertNull(engine.state.lastUndo)
        assertFalse(engine.undoLastGesture(now = 1L))
    }

    @Test
    fun `restart resets remaining time and keeps running during and after a session`() {
        val engine = TimerEngine()
        engine.startOrPause(now = 0L)
        engine.tick(now = 5 * minute)
        engine.restart(now = 5 * minute)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertEquals(15 * minute, engine.state.remainingMillis)

        engine.tick(now = 5 * minute + 15 * minute)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
        engine.restart(now = 20 * minute)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertEquals(15 * minute, engine.state.remainingMillis)
        assertTrue(engine.isTicking)
    }

    @Test
    fun `exit lock is active only for running or paused sessions`() {
        val engine = TimerEngine()
        engine.setExitLockEnabled(true)
        assertTrue(engine.state.exitLockEnabled)
        assertFalse(engine.state.isExitLockActive) // idle

        engine.startOrPause(now = 0L)
        assertTrue(engine.state.isExitLockActive)
        engine.startOrPause(now = 1_000L)
        assertEquals(TimerStatus.PAUSED, engine.state.status)
        assertTrue(engine.state.isExitLockActive)

        engine.startOrPause(now = 2_000L)
        engine.tick(now = 2_000L + 15 * minute)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
        assertFalse(engine.state.isExitLockActive)
    }

    @Test
    fun `reset stops the timer clears exit lock and keeps the selected duration`() {
        val engine = TimerEngine()
        engine.selectDuration(30, now = 0L)
        engine.setExitLockEnabled(true)
        engine.startOrPause(now = 0L)
        engine.tick(now = 5 * minute)
        engine.reset()
        assertEquals(TimerStatus.IDLE, engine.state.status)
        assertEquals(30, engine.state.durationMinutes)
        assertEquals(30 * minute, engine.state.remainingMillis)
        assertFalse(engine.state.exitLockEnabled)
        assertFalse(engine.isTicking)
        assertNull(engine.state.lastUndo)
    }

    @Test
    fun `starting a completed timer again runs a full session`() {
        val engine = TimerEngine()
        engine.selectDuration(5, now = 0L)
        engine.startOrPause(now = 0L)
        engine.tick(now = 5 * minute)
        assertEquals(TimerStatus.COMPLETED, engine.state.status)
        engine.startOrPause(now = 10 * minute)
        assertEquals(TimerStatus.RUNNING, engine.state.status)
        assertEquals(5 * minute, engine.state.remainingMillis)
        assertTrue(engine.isTicking)
    }
}
