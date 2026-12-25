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
    /** When false, use steady high-glow with no animation or alternating colors. */
    val pulseFlashAllowed: Boolean = true,
    val screenAlertColor: ScreenAlertColor = ScreenAlertColor.AMBER,
    /** Window-only boost, opt-in; never writes system brightness. */
    val brightnessBoostEnabled: Boolean = false,
    /** Zero means until stopped. Other values are normalized to supported caps. */
    val screenAlertTimeoutSeconds: Int = ScreenAlertPattern.DEFAULT_TIMEOUT_SECONDS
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
