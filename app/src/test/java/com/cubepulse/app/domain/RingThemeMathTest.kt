package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingThemeMathTest {

    private val total = 15 * 60_000L

    @Test
    fun `spectrum ring starts full with all 16 segments lit`() {
        val progress = RingThemeMath.spectrumProgress(total, total)
        assertEquals(1f, progress.remainingRatio, 0.0001f)
        assertEquals(0f, progress.elapsedRatio, 0.0001f)
        assertEquals(360f, progress.sweepDegrees, 0.0001f)
        assertEquals(16, progress.activeSegments)
        assertEquals(16, progress.totalSegments)
        assertEquals(0, progress.activeTicks)
        assertFalse(progress.isComplete)
    }

    @Test
    fun `spectrum ring depletes segments and sweep proportionally`() {
        val quarterElapsed = RingThemeMath.spectrumProgress(total * 3 / 4, total)
        assertEquals(0.75f, quarterElapsed.remainingRatio, 0.0001f)
        assertEquals(0.25f, quarterElapsed.elapsedRatio, 0.0001f)
        assertEquals(270f, quarterElapsed.sweepDegrees, 0.0001f)
        assertEquals(12, quarterElapsed.activeSegments)

        val half = RingThemeMath.spectrumProgress(total / 2, total)
        assertEquals(180f, half.sweepDegrees, 0.0001f)
        assertEquals(8, half.activeSegments)

        val almostDone = RingThemeMath.spectrumProgress(total / 4, total)
        assertEquals(90f, almostDone.sweepDegrees, 0.0001f)
        assertEquals(4, almostDone.activeSegments)
    }

    @Test
    fun `spectrum ring keeps one segment lit while any time remains then empties at completion`() {
        val lastMillisecond = RingThemeMath.spectrumProgress(1L, total)
        assertEquals(1, lastMillisecond.activeSegments)
        assertTrue(lastMillisecond.sweepDegrees > 0f)
        assertFalse(lastMillisecond.isComplete)

        val done = RingThemeMath.spectrumProgress(0L, total)
        assertEquals(0, done.activeSegments)
        assertEquals(0f, done.sweepDegrees, 0.0001f)
        assertEquals(0f, done.remainingRatio, 0.0001f)
        assertEquals(1f, done.elapsedRatio, 0.0001f)
        assertTrue(done.isComplete)
    }

    @Test
    fun `spectrum active segments never increase as time elapses`() {
        var previousActive = RingThemeMath.spectrumProgress(total, total).activeSegments
        var previousSweep = 360f
        for (step in 1..100) {
            val remaining = total - (total * step / 100)
            val progress = RingThemeMath.spectrumProgress(remaining, total)
            assertTrue(progress.activeSegments <= previousActive)
            assertTrue(progress.sweepDegrees <= previousSweep + 0.0001f)
            previousActive = progress.activeSegments
            previousSweep = progress.sweepDegrees
        }
        assertEquals(0, previousActive)
    }

    @Test
    fun `amber ring starts with 60 ticks and a full 360 degree arc`() {
        val progress = RingThemeMath.amberProgress(total, total)
        assertEquals(1f, progress.remainingRatio, 0.0001f)
        assertEquals(360f, progress.sweepDegrees, 0.0001f)
        assertEquals(60, progress.activeTicks)
        assertEquals(60, progress.totalTicks)
        assertEquals(0, progress.activeSegments)
        assertFalse(progress.isComplete)
    }

    @Test
    fun `amber ring progressively dims ticks and shortens arc`() {
        val half = RingThemeMath.amberProgress(total / 2, total)
        assertEquals(180f, half.sweepDegrees, 0.0001f)
        assertEquals(30, half.activeTicks)
        assertEquals(0.5f, half.remainingRatio, 0.0001f)

        val tenthLeft = RingThemeMath.amberProgress(total / 10, total)
        assertEquals(36f, tenthLeft.sweepDegrees, 0.0001f)
        assertEquals(6, tenthLeft.activeTicks)

        val done = RingThemeMath.amberProgress(0L, total)
        assertEquals(0f, done.sweepDegrees, 0.0001f)
        assertEquals(0, done.activeTicks)
        assertTrue(done.isComplete)
    }

    @Test
    fun `amber ticks never increase and hit zero at completion`() {
        var previousTicks = 60
        for (step in 1..120) {
            val remaining = total - (total * step / 120)
            val progress = RingThemeMath.amberProgress(remaining, total)
            assertTrue(progress.activeTicks <= previousTicks)
            previousTicks = progress.activeTicks
        }
        assertEquals(0, previousTicks)
    }

    @Test
    fun `progress handles invalid and out of range inputs defensively`() {
        assertEquals(0f, RingThemeMath.remainingRatio(100L, 0L), 0.0001f)
        assertEquals(0f, RingThemeMath.remainingRatio(100L, -1L), 0.0001f)
        assertEquals(1f, RingThemeMath.remainingRatio(2_000L, 1_000L), 0.0001f)
        assertEquals(0f, RingThemeMath.remainingRatio(-5L, 1_000L), 0.0001f)
        assertEquals(0, RingThemeMath.activeUnits(0f, 16))
        assertEquals(1, RingThemeMath.activeUnits(0.01f, 16))
        assertEquals(16, RingThemeMath.activeUnits(1.5f, 16))
        assertEquals(0, RingThemeMath.activeUnits(0.5f, 0))
    }

    @Test
    fun `ring geometry places segments clockwise from twelve o'clock`() {
        assertEquals(18f, RingThemeMath.segmentSweepDegrees(16, 4.5f), 0.0001f)
        assertEquals(-90f, RingThemeMath.segmentStartAngle(0, 16), 0.0001f)
        assertEquals(0f, RingThemeMath.segmentStartAngle(4, 16), 0.0001f)
        assertEquals(90f, RingThemeMath.segmentStartAngle(8, 16), 0.0001f)
        assertEquals(-90f, RingThemeMath.tickAngle(0, 60), 0.0001f)
        assertEquals(0f, RingThemeMath.tickAngle(15, 60), 0.0001f)
        assertEquals(0f, RingThemeMath.segmentSweepDegrees(0, 4f), 0.0001f)
    }

    @Test
    fun `theme storage keys round trip and unknown values fall back to spectrum`() {
        assertEquals(VisualTheme.SPECTRUM, VisualTheme.fromKey("spectrum"))
        assertEquals(VisualTheme.AMBER, VisualTheme.fromKey("amber"))
        assertEquals(VisualTheme.SPECTRUM, VisualTheme.fromKey("neon"))
        assertEquals(VisualTheme.SPECTRUM, VisualTheme.fromKey(null))
    }
}
