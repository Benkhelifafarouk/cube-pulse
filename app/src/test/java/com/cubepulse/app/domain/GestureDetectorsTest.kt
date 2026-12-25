package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureDetectorsTest {

    @Test
    fun `flip detector starts disarmed and requires an upright hold before triggering`() {
        val detector = FlipDetector()
        // First sample initializes gravity only.
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 0L))
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 100L))
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 300L))
        // Still before the 450 ms upright hold.
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 549L))
        // Armed after the hold.
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 550L))

        var triggeredAt = -1L
        var now = 600L
        while (now < 3_000L) {
            if (detector.onSample(0f, 0f, -9.8f, now)) {
                triggeredAt = now
                break
            }
            now += 20L
        }
        assertTrue("face-down flip should trigger after smoothing", triggeredAt > 0L)
    }

    @Test
    fun `flip detector does not retrigger while phone stays face down`() {
        val detector = FlipDetector()
        detector.onSample(0f, 0f, 9.8f, now = 0L)
        detector.onSample(0f, 0f, 9.8f, now = 500L)
        // Second upright sample arms the detector after the 450 ms hold.
        detector.onSample(0f, 0f, 9.8f, now = 1_000L)
        var now = 1_020L
        var triggers = 0
        repeat(40) {
            if (detector.onSample(0f, 0f, -9.8f, now)) triggers += 1
            now += 20L
        }
        assertEquals(1, triggers)

        // Turning upright again does not trigger; it only re-arms after the hold.
        var rearmed = false
        repeat(60) {
            if (detector.onSample(0f, 0f, 9.8f, now)) rearmed = true
            now += 20L
        }
        assertFalse(rearmed)

        // A second face-down flip now triggers again.
        var secondTrigger = false
        repeat(60) {
            if (detector.onSample(0f, 0f, -9.8f, now)) secondTrigger = true
            now += 20L
        }
        assertTrue(secondTrigger)
    }

    @Test
    fun `shaking sideways above threshold triggers once per cooldown`() {
        val detector = ShakeDetector(threshold = 14f, cooldownMs = 900L)
        assertFalse(detector.onSample(0f, 0f, 9.8f, now = 0L))
        assertTrue(detector.onSample(30f, 0f, 9.8f, now = 100L))
        assertFalse(detector.onSample(-30f, 0f, 9.8f, now = 300L))
        assertFalse(detector.onSample(30f, 0f, 9.8f, now = 999L))
        assertTrue(detector.onSample(30f, 0f, 9.8f, now = 1_000L))
    }

    @Test
    fun `gentle movement below threshold never triggers shake`() {
        val detector = ShakeDetector()
        detector.onSample(0f, 0f, 9.8f, now = 0L)
        var triggered = false
        var now = 50L
        repeat(100) {
            if (detector.onSample(3f, 2f, 9.8f, now)) triggered = true
            now += 20L
        }
        assertFalse(triggered)
    }
}
