package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenAlertTest {
    @Test fun `pulse rises holds falls and repeats at exact cycle boundary`() {
        fun frame(ms: Long) = ScreenAlertPattern.frame(ms, ScreenAlertColor.AMBER, true)
        assertEquals(0.45f, frame(0).strength, 0.0001f)
        assertEquals(0.725f, frame(150).strength, 0.0001f)
        assertEquals(1f, frame(300).strength, 0.0001f)
        assertEquals(1f, frame(649).strength, 0.0001f)
        assertEquals(0.725f, frame(825).strength, 0.0001f)
        assertEquals(0.45f, frame(1_000).strength, 0.0001f)
        assertEquals(frame(0), frame(ScreenAlertPattern.CYCLE_MS))
        assertEquals(frame(300), frame(ScreenAlertPattern.CYCLE_MS * 500 + 300))
    }

    @Test fun `strength always stays high visibility and cadence stays below one Hz`() {
        assertTrue(ScreenAlertPattern.CYCLE_MS >= 1_000L)
        for (ms in 0L..10_000L step 17L) {
            val strength = ScreenAlertPattern.frame(ms, ScreenAlertColor.AMBER, true).strength
            assertTrue(strength in 0.45f..1f)
        }
    }

    @Test fun `red blue changes only once per full cycle and loops back to red`() {
        fun frame(ms: Long) = ScreenAlertPattern.frame(ms, ScreenAlertColor.RED_BLUE, true)
        assertFalse(frame(0).bluePhase)
        assertFalse(frame(1_599).bluePhase)
        assertTrue(frame(1_600).bluePhase)
        assertTrue(frame(3_199).bluePhase)
        assertFalse(frame(3_200).bluePhase)
        assertEquals(frame(0), frame(3_200))
    }

    @Test fun `amber and white never alternate color`() {
        for (color in listOf(ScreenAlertColor.AMBER, ScreenAlertColor.WARM_WHITE)) {
            for (ms in listOf(0L, 1_600L, 3_200L, 80_000L)) {
                val frame = ScreenAlertPattern.frame(ms, color, true)
                assertEquals(color, frame.color)
                assertFalse(frame.bluePhase)
            }
        }
    }

    @Test fun `negative clock delta uses initial frame and huge elapsed remains bounded`() {
        assertEquals(ScreenAlertPattern.frame(0, ScreenAlertColor.RED_BLUE, true),
            ScreenAlertPattern.frame(-1_000, ScreenAlertColor.RED_BLUE, true))
        assertTrue(ScreenAlertPattern.frame(Long.MAX_VALUE, ScreenAlertColor.RED_BLUE, true).strength in 0.45f..1f)
    }

    @Test fun `photosensitivity yields a fixed high glow at every time`() {
        for (color in ScreenAlertColor.entries) {
            val initial = ScreenAlertPattern.frame(0, color, false)
            assertEquals(0.85f, initial.strength, 0f)
            for (ms in listOf(300L, 1_600L, 25_000L, Long.MAX_VALUE)) {
                assertEquals(initial, ScreenAlertPattern.frame(ms, color, false))
            }
        }
    }

    @Test fun `steady red blue becomes warm white without any color alternation`() {
        for (ms in 0L..10_000L step 50L) {
            val frame = ScreenAlertPattern.frame(ms, ScreenAlertColor.RED_BLUE, false)
            assertEquals(ScreenAlertColor.WARM_WHITE, frame.color)
            assertFalse(frame.bluePhase)
        }
    }

    @Test fun `system animations off uses the same steady fallback even when pulse selected`() {
        for (color in ScreenAlertColor.entries) {
            for (ms in listOf(0L, 300L, 1_600L, 3_200L)) {
                assertEquals(ScreenAlertPattern.frame(ms, color, false),
                    ScreenAlertPattern.frame(ms, color, true, animationsEnabled = false))
            }
        }
    }

    @Test fun `timeout caps expire at exact boundary and until stopped never expires`() {
        for (seconds in ScreenAlertPattern.timeoutOptions.filter { it != 0 }) {
            val duration = seconds * 1_000L
            assertEquals(duration, ScreenAlertPattern.timeoutMillis(seconds))
            assertFalse(ScreenAlertPattern.isExpired(duration - 1, seconds))
            assertTrue(ScreenAlertPattern.isExpired(duration, seconds))
        }
        assertNull(ScreenAlertPattern.timeoutMillis(0))
        assertFalse(ScreenAlertPattern.isExpired(Long.MAX_VALUE, 0))
    }

    @Test fun `invalid stored timeouts normalize to default`() {
        for (seconds in listOf(-1, 1, 12, 999, Int.MAX_VALUE)) {
            assertEquals(30, ScreenAlertPattern.normalizeTimeout(seconds))
            assertEquals(30_000L, ScreenAlertPattern.timeoutMillis(seconds))
        }
    }

    @Test fun `color keys round trip and invalid old settings default to amber`() {
        ScreenAlertColor.entries.forEach { assertEquals(it, ScreenAlertColor.fromKey(it.storageKey)) }
        assertEquals(ScreenAlertColor.AMBER, ScreenAlertColor.fromKey(null))
        assertEquals(ScreenAlertColor.AMBER, ScreenAlertColor.fromKey("unknown"))
    }

    @Test fun `new preferences preserve old mode default with boost off and thirty second cap`() {
        val preferences = AlertPreferences()
        assertEquals(AlertMode.SOUND, preferences.mode)
        assertEquals(ScreenAlertColor.AMBER, preferences.screenAlertColor)
        assertFalse(preferences.brightnessBoostEnabled)
        assertEquals(30, preferences.screenAlertTimeoutSeconds)
    }

    @Test fun `brightness boost restores automatic brightness sentinel and original awake bit`() {
        val restore = ScreenAlertWindowRestore()
        val original = AlertWindowState(-1f, false)
        assertEquals(AlertWindowState(1f, true), restore.begin(original, boost = true))
        assertTrue(restore.isActive)
        assertEquals(original, restore.restore())
        assertFalse(restore.isActive)
    }

    @Test fun `restoration retains exact manual brightness including zero and existing keep awake`() {
        for (brightness in listOf(0f, 0.22f, 0.8f, 1f)) {
            for (awake in listOf(false, true)) {
                val restore = ScreenAlertWindowRestore()
                val original = AlertWindowState(brightness, awake)
                restore.begin(original, boost = true)
                assertEquals(original, restore.restore())
            }
        }
    }

    @Test fun `no boost leaves brightness untouched but temporarily keeps screen awake`() {
        val restore = ScreenAlertWindowRestore()
        val original = AlertWindowState(0.12f, false)
        assertEquals(AlertWindowState(0.12f, true), restore.begin(original, boost = false))
        assertEquals(original, restore.restore())
    }

    @Test fun `repeated begin never captures the boosted state as original`() {
        val restore = ScreenAlertWindowRestore()
        val original = AlertWindowState(-1f, false)
        val boosted = restore.begin(original, boost = true)
        assertEquals(boosted, restore.begin(boosted, boost = true))
        assertEquals(AlertWindowState(-1f, true), restore.begin(boosted, boost = false))
        assertEquals(original, restore.restore())
    }

    @Test fun `restore is idempotent and background resume can capture fresh state`() {
        val restore = ScreenAlertWindowRestore()
        assertNull(restore.restore())
        val first = AlertWindowState(-1f, false)
        restore.begin(first, boost = true)
        assertEquals(first, restore.restore())
        assertNull(restore.restore())
        val resumed = AlertWindowState(0.6f, true)
        restore.begin(resumed, boost = true)
        assertEquals(resumed, restore.restore())
    }
}
