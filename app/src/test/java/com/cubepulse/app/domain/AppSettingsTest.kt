package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun `defaults match the MVP specification`() {
        val settings = AppSettings()
        assertEquals(VisualTheme.SPECTRUM, settings.theme)
        assertFalse(settings.warmTintEnabled)
        assertEquals(0f, settings.dimLevel, 0.0001f)
        assertEquals(GestureSettings(), settings.gestureSettings)
        assertFalse(settings.pocketModeEnabled)
        assertFalse(settings.pocketAutoEnableOnStart)
        assertEquals(AlertMode.SOUND, settings.alertPreferences.mode)
        assertTrue(settings.alertPreferences.pulseFlashAllowed)
        assertTrue(settings.checkInEnabled)
        assertEquals(0, settings.completedSessions)
        assertEquals("", settings.lastTaskTitle)
    }

    @Test
    fun `dim level stays in the safe eye comfort range`() {
        val clamped = AppSettings.MAX_DIM_LEVEL
        assertTrue(clamped in 0.3f..0.5f)
        // The UI uses coerceIn(0f, MAX_DIM_LEVEL); this documents the chosen ceiling.
        assertEquals(0.45f, clamped, 0.0001f)
    }

    @Test
    fun `gesture settings copy updates do not mutate the original`() {
        val original = AppSettings()
        val updated = original.copy(
            gestureSettings = original.gestureSettings.withConfig(
                GestureType.FLIP,
                GestureConfig(GestureAction.DOUBLE_DURATION, enabled = false)
            )
        )
        assertTrue(original.gestureSettings.flip.enabled)
        assertFalse(updated.gestureSettings.flip.enabled)
        assertEquals(GestureAction.CYCLE_PRESET, original.gestureSettings.flip.action)
        assertEquals(GestureAction.DOUBLE_DURATION, updated.gestureSettings.flip.action)
    }
}
