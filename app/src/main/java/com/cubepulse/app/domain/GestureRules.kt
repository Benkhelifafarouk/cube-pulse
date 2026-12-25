package com.cubepulse.app.domain

enum class GestureType { FLIP, SHAKE, DOUBLE_TAP }

enum class GestureAction { CYCLE_PRESET, DOUBLE_DURATION }

data class GestureConfig(
    val action: GestureAction,
    val enabled: Boolean = true
)

data class GestureSettings(
    val flip: GestureConfig = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true),
    val shake: GestureConfig = GestureConfig(GestureAction.DOUBLE_DURATION, enabled = true),
    val doubleTap: GestureConfig = GestureConfig(GestureAction.CYCLE_PRESET, enabled = true),
    val debounceMs: Int = GestureRules.DEFAULT_DEBOUNCE_MS
) {
    fun configFor(type: GestureType): GestureConfig = when (type) {
        GestureType.FLIP -> flip
        GestureType.SHAKE -> shake
        GestureType.DOUBLE_TAP -> doubleTap
    }

    fun withConfig(type: GestureType, config: GestureConfig): GestureSettings = when (type) {
        GestureType.FLIP -> copy(flip = config)
        GestureType.SHAKE -> copy(shake = config)
        GestureType.DOUBLE_TAP -> copy(doubleTap = config)
    }

    fun withDebounce(ms: Int): GestureSettings = copy(debounceMs = GestureRules.clampDebounce(ms))
}

/**
 * Safety rules for cube gestures: independent enable switches, Pocket Mode
 * suppression and the 400-600 ms debounce window.
 */
object GestureRules {
    const val MIN_DEBOUNCE_MS: Int = 400
    const val MAX_DEBOUNCE_MS: Int = 600
    const val DEFAULT_DEBOUNCE_MS: Int = 500

    fun clampDebounce(ms: Int): Int = ms.coerceIn(MIN_DEBOUNCE_MS, MAX_DEBOUNCE_MS)

    fun nextDuration(currentMinutes: Int, config: GestureConfig): Int = when (config.action) {
        GestureAction.CYCLE_PRESET -> TimerDuration.nextPreset(currentMinutes)
        GestureAction.DOUBLE_DURATION -> TimerDuration.double(currentMinutes)
    }

    fun isSensorGesture(type: GestureType): Boolean =
        type == GestureType.FLIP || type == GestureType.SHAKE

    /**
     * Decides whether a gesture trigger is allowed to enter the debounce queue.
     *
     * Pocket Mode suppresses sensor gestures (flip/shake) when:
     *  - a proximity sensor exists and reports "near" (covered/in a pocket), or
     *  - no proximity sensor exists (safe fallback: suppress sensor gestures
     *    entirely while Pocket Mode is on).
     * Explicit on-screen double-taps remain available because the screen must
     * be visible and touched to perform them.
     */
    fun shouldAccept(
        gesture: GestureType,
        config: GestureConfig,
        pocketModeEnabled: Boolean,
        proximityNear: Boolean = false,
        hasProximitySensor: Boolean = false
    ): Boolean {
        if (!config.enabled) return false
        if (isSensorGesture(gesture) && pocketModeEnabled) {
            return if (hasProximitySensor) !proximityNear else false
        }
        return true
    }

    /**
     * Pocket Mode auto-enable rule: only when the user opted in, a new session
     * is starting, and Pocket Mode is not already active.
     */
    fun shouldAutoEnablePocketMode(
        autoEnableSetting: Boolean,
        startingNewSession: Boolean,
        currentlyEnabled: Boolean
    ): Boolean = autoEnableSetting && startingNewSession && !currentlyEnabled

    /**
     * Converts a raw proximity reading to "near". Binary sensors usually report
     * 0 (near) or their maximum range (far).
     */
    fun isNearProximity(value: Float, maxRange: Float): Boolean =
        value < maxRange.coerceAtLeast(1f)
}
