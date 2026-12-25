package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerDurationTest {

    @Test
    fun `presets cycle 5 to 15 to 30 to 60 and wrap to 5`() {
        assertEquals(15, TimerDuration.nextPreset(5))
        assertEquals(30, TimerDuration.nextPreset(15))
        assertEquals(60, TimerDuration.nextPreset(30))
        assertEquals(5, TimerDuration.nextPreset(60))
    }

    @Test
    fun `cycle from doubled or custom durations moves to the next preset`() {
        assertEquals(15, TimerDuration.nextPreset(10))
        assertEquals(30, TimerDuration.nextPreset(20))
        assertEquals(60, TimerDuration.nextPreset(40))
        assertEquals(5, TimerDuration.nextPreset(80))
        assertEquals(5, TimerDuration.nextPreset(120))
    }

    @Test
    fun `doubling clamps at 120 minutes`() {
        assertEquals(10, TimerDuration.double(5))
        assertEquals(20, TimerDuration.double(10))
        assertEquals(60, TimerDuration.double(30))
        assertEquals(120, TimerDuration.double(60))
        assertEquals(120, TimerDuration.double(80))
        assertEquals(120, TimerDuration.double(120))
    }

    @Test
    fun `clamp keeps durations inside 5 to 120 minutes`() {
        assertEquals(5, TimerDuration.clamp(0))
        assertEquals(5, TimerDuration.clamp(-30))
        assertEquals(120, TimerDuration.clamp(999))
        assertEquals(45, TimerDuration.clamp(45))
    }

    @Test
    fun `preset detection only matches canonical presets`() {
        assertTrue(TimerDuration.isPreset(5))
        assertTrue(TimerDuration.isPreset(60))
        assertFalse(TimerDuration.isPreset(10))
        assertFalse(TimerDuration.isPreset(120))
    }

    @Test
    fun `clock formatting uses ceiling seconds and handles two hour maximum`() {
        assertEquals("15:00", TimerDuration.formatClock(15 * 60_000L))
        // Ceiling semantics: even one millisecond left still reads 15:00.
        assertEquals("15:00", TimerDuration.formatClock(15 * 60_000L - 1L))
        assertEquals("14:59", TimerDuration.formatClock(15 * 60_000L - 1_000L))
        assertEquals("00:01", TimerDuration.formatClock(1L))
        assertEquals("00:00", TimerDuration.formatClock(0L))
        assertEquals("00:00", TimerDuration.formatClock(-500L))
        assertEquals("120:00", TimerDuration.formatClock(120 * 60_000L))
        assertEquals("01:01", TimerDuration.formatClock(61_000L))
    }
}
