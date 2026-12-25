package com.cubepulse.app.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertsTest {

    @Test
    fun `sound mode plans only the soft chime`() {
        val plan = AlertPlanner.plan(AlertPreferences(mode = AlertMode.SOUND))
        assertTrue(plan.playChime)
        assertFalse(plan.vibrate)
        assertFalse(plan.showScreenFlash)
        assertFalse(plan.pulseFlash)
    }

    @Test
    fun `vibration mode plans only haptics`() {
        val plan = AlertPlanner.plan(AlertPreferences(mode = AlertMode.VIBRATION))
        assertFalse(plan.playChime)
        assertTrue(plan.vibrate)
        assertFalse(plan.showScreenFlash)
        assertFalse(plan.pulseFlash)
    }

    @Test
    fun `screen flash mode plans overlay pulse and never sound or vibration`() {
        val plan = AlertPlanner.plan(AlertPreferences(mode = AlertMode.SCREEN_FLASH, pulseFlashAllowed = true))
        assertFalse(plan.playChime)
        assertFalse(plan.vibrate)
        assertTrue(plan.showScreenFlash)
        assertTrue(plan.pulseFlash)
    }

    @Test
    fun `photosensitivity toggle keeps static glow but disables pulsing`() {
        val plan = AlertPlanner.plan(AlertPreferences(mode = AlertMode.SCREEN_FLASH, pulseFlashAllowed = false))
        assertTrue(plan.showScreenFlash)
        assertFalse(plan.pulseFlash)
        assertFalse(plan.playChime)
        assertFalse(plan.vibrate)
    }

    @Test
    fun `exactly one alert channel is active for every mode`() {
        for (mode in AlertMode.entries) {
            val plan = AlertPlanner.plan(AlertPreferences(mode = mode))
            val channels = listOf(plan.playChime, plan.vibrate, plan.showScreenFlash).count { it }
            assertEquals("mode $mode should use exactly one channel", 1, channels)
        }
    }

    @Test
    fun `alert mode storage keys round trip and unknown values fall back to sound`() {
        for (mode in AlertMode.entries) {
            assertEquals(mode, AlertMode.fromKey(mode.storageKey))
        }
        assertEquals(AlertMode.SOUND, AlertMode.fromKey("flashlight"))
        assertEquals(AlertMode.SOUND, AlertMode.fromKey(null))
    }

    @Test
    fun `manifest never requests camera or flashlight permissions`() {
        val manifest = TestFiles.resolve("src/main/AndroidManifest.xml").readText()
        assertFalse("CAMERA permission must not be requested", manifest.contains("android.permission.CAMERA"))
        assertFalse("FLASHLIGHT permission must not be requested", manifest.contains("android.permission.FLASHLIGHT"))
        assertFalse("INTERNET permission must not be requested in the offline MVP", manifest.contains("android.permission.INTERNET"))
    }
}
