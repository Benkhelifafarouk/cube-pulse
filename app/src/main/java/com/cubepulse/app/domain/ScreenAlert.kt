package com.cubepulse.app.domain

/** Stable keys preserve old settings and leave the original screen_flash mode intact. */
enum class ScreenAlertColor(val storageKey: String) {
    AMBER("amber"), WARM_WHITE("warm_white"), RED_BLUE("red_blue");

    companion object {
        fun fromKey(key: String?): ScreenAlertColor =
            entries.firstOrNull { it.storageKey == key } ?: AMBER
    }
}

data class ScreenAlertFrame(
    val strength: Float,
    val color: ScreenAlertColor,
    val bluePhase: Boolean = false
)

/** Pure, monotonic-clock driven pattern shared by rendering and tests. No fast strobe. */
object ScreenAlertPattern {
    const val CYCLE_MS = 1_600L
    const val DEFAULT_TIMEOUT_SECONDS = 30
    val timeoutOptions = listOf(0, 15, 30, 60, 120)

    fun normalizeTimeout(seconds: Int): Int =
        seconds.takeIf { it in timeoutOptions } ?: DEFAULT_TIMEOUT_SECONDS

    fun timeoutMillis(seconds: Int): Long? = normalizeTimeout(seconds)
        .takeIf { it != 0 }?.times(1_000L)

    fun isExpired(elapsedMillis: Long, seconds: Int): Boolean =
        timeoutMillis(seconds)?.let { elapsedMillis >= it } ?: false

    fun frame(
        elapsedMillis: Long,
        color: ScreenAlertColor,
        pulseAllowed: Boolean,
        animationsEnabled: Boolean = true
    ): ScreenAlertFrame {
        if (!pulseAllowed || !animationsEnabled) {
            // Red/blue alternation is never retained in the photosensitivity fallback.
            return ScreenAlertFrame(0.85f, if (color == ScreenAlertColor.RED_BLUE) ScreenAlertColor.WARM_WHITE else color)
        }
        val elapsed = elapsedMillis.coerceAtLeast(0L)
        val phase = elapsed % CYCLE_MS
        val strength = when {
            phase < 300L -> 0.45f + 0.55f * phase / 300f
            phase < 650L -> 1f
            phase < 1_000L -> 1f - 0.55f * (phase - 650L) / 350f
            else -> 0.45f
        }
        return ScreenAlertFrame(
            strength = strength.coerceIn(0.45f, 1f),
            color = color,
            bluePhase = color == ScreenAlertColor.RED_BLUE && (elapsed / CYCLE_MS) % 2L == 1L
        )
    }
}

/** Exact window state, including Android's -1 automatic-brightness sentinel. */
data class AlertWindowState(val brightness: Float, val keepScreenOn: Boolean)

/**
 * Captures once per resumed window; repeated begins cannot overwrite the original.
 * The Android adapter restores on Stop, timeout, background, recreation and disposal.
 */
class ScreenAlertWindowRestore {
    private var original: AlertWindowState? = null
    val isActive: Boolean get() = original != null

    fun begin(current: AlertWindowState, boost: Boolean): AlertWindowState {
        if (original == null) original = current
        val saved = checkNotNull(original)
        return saved.copy(brightness = if (boost) 1f else saved.brightness, keepScreenOn = true)
    }

    fun restore(): AlertWindowState? = original.also { original = null }
}
