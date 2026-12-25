package com.cubepulse.app.domain

enum class AlertMode(val storageKey: String) {
    SOUND("sound"),
    VIBRATION("vibration"),
    SCREEN_FLASH("screen_flash");

    companion object {
        fun fromKey(key: String?): AlertMode =
            entries.firstOrNull { it.storageKey == key } ?: SOUND
    }
}

data class AlertPreferences(
    val mode: AlertMode = AlertMode.SOUND,
    /**
     * Photosensitivity / eye-comfort control. When false, Screen-Flash still
     * shows a calm static edge glow at completion but never pulses.
     */
    val pulseFlashAllowed: Boolean = true
)

data class AlertPlan(
    val playChime: Boolean,
    val vibrate: Boolean,
    val showScreenFlash: Boolean,
    val pulseFlash: Boolean
)

/**
 * Maps the selected completion alert mode to concrete output channels.
 * Screen-Flash is strictly an in-app overlay: CubePulse never requests camera
 * or flashlight permissions and never drives the camera LED.
 */
object AlertPlanner {
    fun plan(preferences: AlertPreferences): AlertPlan = when (preferences.mode) {
        AlertMode.SOUND -> AlertPlan(
            playChime = true,
            vibrate = false,
            showScreenFlash = false,
            pulseFlash = false
        )

        AlertMode.VIBRATION -> AlertPlan(
            playChime = false,
            vibrate = true,
            showScreenFlash = false,
            pulseFlash = false
        )

        AlertMode.SCREEN_FLASH -> AlertPlan(
            playChime = false,
            vibrate = false,
            showScreenFlash = true,
            pulseFlash = preferences.pulseFlashAllowed
        )
    }
}
