package com.cubepulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureRulesTest {

    @Test
    fun `default gesture bindings are flip cycle shake double and double tap cycle`() {
        val settings = GestureSettings()
        assertEquals(GestureAction.CYCLE_PRESET, settings.flip.action)
        assertEquals(GestureAction.DOUBLE_DURATION, settings.shake.action)
        assertEquals(GestureAction.CYCLE_PRESET, settings.doubleTap.action)
        assertTrue(settings.flip.enabled)
        assertTrue(settings.shake.enabled)
        assertTrue(settings.doubleTap.enabled)
        assertEquals(500, settings.debounceMs)
    }

    @Test
    fun `each gesture can be configured independently`() {
        val settings = GestureSettings()
            .withConfig(GestureType.FLIP, GestureConfig(GestureAction.DOUBLE_DURATION, enabled = false))
            .withConfig(GestureType.SHAKE, GestureConfig(GestureAction.CYCLE_PRESET, enabled = true))

        assertFalse(settings.flip.enabled)
        assertEquals(GestureAction.DOUBLE_DURATION, settings.flip.action)
        assertTrue(settings.shake.enabled)
        assertEquals(GestureAction.CYCLE_PRESET, settings.shake.action)
        assertTrue(settings.doubleTap.enabled)
        assertEquals(GestureAction.CYCLE_PRESET, settings.doubleTap.action)
    }

    @Test
    fun `debounce is clamped to the 400 to 600 millisecond window`() {
        assertEquals(400, GestureRules.clampDebounce(100))
        assertEquals(400, GestureRules.clampDebounce(399))
        assertEquals(400, GestureRules.clampDebounce(400))
        assertEquals(500, GestureRules.clampDebounce(500))
        assertEquals(600, GestureRules.clampDebounce(600))
        assertEquals(600, GestureRules.clampDebounce(900))
        assertEquals(600, GestureSettings().withDebounce(5_000).debounceMs)
        assertEquals(400, GestureSettings().withDebounce(0).debounceMs)
    }

    @Test
    fun `gesture action computes next duration`() {
        val cycle = GestureConfig(GestureAction.CYCLE_PRESET)
        val double = GestureConfig(GestureAction.DOUBLE_DURATION)
        assertEquals(15, GestureRules.nextDuration(5, cycle))
        assertEquals(5, GestureRules.nextDuration(60, cycle))
        assertEquals(10, GestureRules.nextDuration(5, double))
        assertEquals(120, GestureRules.nextDuration(60, double))
        assertEquals(120, GestureRules.nextDuration(120, double))
    }

    @Test
    fun `disabled gesture is rejected even when pocket mode is off`() {
        val config = GestureConfig(GestureAction.CYCLE_PRESET, enabled = false)
        assertFalse(GestureRules.shouldAccept(GestureType.FLIP, config, pocketModeEnabled = false))
        assertFalse(GestureRules.shouldAccept(GestureType.DOUBLE_TAP, config, pocketModeEnabled = false))
    }

    @Test
    fun `pocket mode suppresses flip and shake when proximity reports near`() {
        val config = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true)
        assertFalse(
            GestureRules.shouldAccept(
                GestureType.FLIP, config,
                pocketModeEnabled = true, proximityNear = true, hasProximitySensor = true
            )
        )
        assertFalse(
            GestureRules.shouldAccept(
                GestureType.SHAKE, config,
                pocketModeEnabled = true, proximityNear = true, hasProximitySensor = true
            )
        )
    }

    @Test
    fun `pocket mode allows sensor gestures when proximity reports far`() {
        val config = GestureConfig(GestureAction.DOUBLE_DURATION, enabled = true)
        assertTrue(
            GestureRules.shouldAccept(
                GestureType.SHAKE, config,
                pocketModeEnabled = true, proximityNear = false, hasProximitySensor = true
            )
        )
    }

    @Test
    fun `pocket mode without proximity sensor uses safe fallback and suppresses sensor gestures`() {
        val config = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true)
        assertFalse(
            GestureRules.shouldAccept(
                GestureType.FLIP, config,
                pocketModeEnabled = true, proximityNear = false, hasProximitySensor = false
            )
        )
        assertFalse(
            GestureRules.shouldAccept(
                GestureType.SHAKE, config,
                pocketModeEnabled = true, proximityNear = false, hasProximitySensor = false
            )
        )
    }

    @Test
    fun `pocket mode never suppresses an explicit on-screen double tap`() {
        val config = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true)
        assertTrue(
            GestureRules.shouldAccept(
                GestureType.DOUBLE_TAP, config,
                pocketModeEnabled = true, proximityNear = true, hasProximitySensor = true
            )
        )
        assertTrue(
            GestureRules.shouldAccept(
                GestureType.DOUBLE_TAP, config,
                pocketModeEnabled = true, proximityNear = false, hasProximitySensor = false
            )
        )
    }

    @Test
    fun `sensor gestures are accepted when pocket mode is off`() {
        val config = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true)
        assertTrue(
            GestureRules.shouldAccept(
                GestureType.FLIP, config,
                pocketModeEnabled = false, proximityNear = true, hasProximitySensor = true
            )
        )
    }

    @Test
    fun `pocket mode auto enables only for a new session when opted in and currently off`() {
        assertTrue(GestureRules.shouldAutoEnablePocketMode(true, startingNewSession = true, currentlyEnabled = false))
        assertFalse(GestureRules.shouldAutoEnablePocketMode(false, startingNewSession = true, currentlyEnabled = false))
        assertFalse(GestureRules.shouldAutoEnablePocketMode(true, startingNewSession = false, currentlyEnabled = false))
        assertFalse(GestureRules.shouldAutoEnablePocketMode(true, startingNewSession = true, currentlyEnabled = true))
    }

    @Test
    fun `proximity readings classify near and far correctly`() {
        assertTrue(GestureRules.isNearProximity(0f, 5f))
        assertTrue(GestureRules.isNearProximity(2.9f, 5f))
        assertFalse(GestureRules.isNearProximity(5f, 5f))
        assertFalse(GestureRules.isNearProximity(8f, 5f))
        // Degenerate maximum range is treated as at least 1 cm.
        assertTrue(GestureRules.isNearProximity(0f, 0f))
        assertFalse(GestureRules.isNearProximity(1f, 0f))
    }
}

class GestureDebouncerTest {

    @Test
    fun `proposal is not confirmed before the 500 ms default window`() {
        val debouncer = GestureDebouncer()
        assertEquals(500, debouncer.windowMs)
        val pending = debouncer.propose(GestureType.SHAKE, now = 1_000L)
        assertEquals(GestureType.SHAKE, pending.gesture)
        assertEquals(1L, pending.token)
        assertNull(debouncer.confirmDue(now = 1_499L))
        assertEquals(1L, debouncer.remainingMs(now = 1_499L))
        assertNotNull(debouncer.pendingGesture)
    }

    @Test
    fun `proposal is confirmed exactly at the window boundary and consumed once`() {
        val debouncer = GestureDebouncer(500)
        debouncer.propose(GestureType.FLIP, now = 1_000L)
        val confirmed = debouncer.confirmDue(now = 1_500L)
        assertNotNull(confirmed)
        assertEquals(GestureType.FLIP, confirmed!!.gesture)
        assertNull(debouncer.confirmDue(now = 1_500L))
        assertNull(debouncer.confirmDue(now = 5_000L))
        assertEquals(0L, debouncer.remainingMs(now = 1_500L))
    }

    @Test
    fun `window is clamped to the 400 to 600 ms safety range`() {
        assertEquals(400, GestureDebouncer(50).windowMs)
        assertEquals(600, GestureDebouncer(2_000).windowMs)
        val debouncer = GestureDebouncer(400)
        debouncer.propose(GestureType.DOUBLE_TAP, now = 100L)
        assertNull(debouncer.confirmDue(now = 499L))
        assertNotNull(debouncer.confirmDue(now = 500L))
    }

    @Test
    fun `a newer proposal replaces the pending gesture and restarts the window`() {
        val debouncer = GestureDebouncer(500)
        val first = debouncer.propose(GestureType.FLIP, now = 1_000L)
        val second = debouncer.propose(GestureType.SHAKE, now = 1_200L)
        assertEquals(first.token + 1L, second.token)

        // The first gesture's window has elapsed, but it was replaced.
        assertNull(debouncer.confirmDue(now = 1_500L))
        assertNull(debouncer.confirmDue(now = 1_699L))
        val confirmed = debouncer.confirmDue(now = 1_700L)
        assertEquals(GestureType.SHAKE, confirmed!!.gesture)
        assertEquals(second.token, confirmed.token)
    }

    @Test
    fun `cancelIfToken only cancels the matching active proposal`() {
        val debouncer = GestureDebouncer()
        val first = debouncer.propose(GestureType.FLIP, now = 0L)
        val second = debouncer.propose(GestureType.SHAKE, now = 100L)
        assertFalse(debouncer.cancelIfToken(first.token))
        assertNotNull(debouncer.pendingGesture)
        assertTrue(debouncer.cancelIfToken(second.token))
        assertNull(debouncer.pendingGesture)
        assertNull(debouncer.confirmDue(now = 10_000L))
    }

    @Test
    fun `cancel clears any pending proposal`() {
        val debouncer = GestureDebouncer()
        debouncer.propose(GestureType.DOUBLE_TAP, now = 0L)
        debouncer.cancel()
        assertNull(debouncer.pendingGesture)
        assertNull(debouncer.confirmDue(now = 1_000L))
    }
}
