package com.cubepulse.app.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.AlertPreferences
import com.cubepulse.app.domain.AppSettings
import com.cubepulse.app.domain.GestureAction
import com.cubepulse.app.domain.GestureConfig
import com.cubepulse.app.domain.GestureRules
import com.cubepulse.app.domain.GestureSettings
import com.cubepulse.app.domain.ScreenAlertColor
import com.cubepulse.app.domain.ScreenAlertPattern
import com.cubepulse.app.domain.VisualTheme
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cubePulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "cube_pulse_settings")

/**
 * Local-only settings store backed by Preferences DataStore. No network or
 * account is involved; everything stays on the device.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val WARM_TINT = booleanPreferencesKey("warm_tint")
        val DIM_LEVEL = floatPreferencesKey("dim_level")
        val FLIP_ACTION = stringPreferencesKey("flip_action")
        val FLIP_ENABLED = booleanPreferencesKey("flip_enabled")
        val SHAKE_ACTION = stringPreferencesKey("shake_action")
        val SHAKE_ENABLED = booleanPreferencesKey("shake_enabled")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val DOUBLE_TAP_ENABLED = booleanPreferencesKey("double_tap_enabled")
        val DEBOUNCE_MS = intPreferencesKey("debounce_ms")
        val POCKET_MODE = booleanPreferencesKey("pocket_mode")
        val POCKET_AUTO = booleanPreferencesKey("pocket_auto")
        val ALERT_MODE = stringPreferencesKey("alert_mode")
        val PULSE_FLASH = booleanPreferencesKey("pulse_flash_allowed")
        val SCREEN_COLOR = stringPreferencesKey("screen_alert_color")
        val SCREEN_BOOST = booleanPreferencesKey("screen_alert_brightness_boost")
        val SCREEN_TIMEOUT = intPreferencesKey("screen_alert_timeout_seconds")
        val CHECK_IN = booleanPreferencesKey("check_in_enabled")
        val COMPLETED_SESSIONS = intPreferencesKey("completed_sessions")
        val CHECKED_OFF_SESSIONS = intPreferencesKey("checked_off_sessions")
        val LAST_TASK_TITLE = stringPreferencesKey("last_task_title")
    }

    val settings: Flow<AppSettings> = context.cubePulseDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toSettings() }

    suspend fun load(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.cubePulseDataStore.edit { preferences ->
            val updated = transform(preferences.toSettings())
            preferences.write(updated)
        }
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        val defaultGestures = defaults.gestureSettings
        return AppSettings(
            theme = VisualTheme.fromKey(this[Keys.THEME]),
            warmTintEnabled = this[Keys.WARM_TINT] ?: defaults.warmTintEnabled,
            dimLevel = (this[Keys.DIM_LEVEL] ?: defaults.dimLevel)
                .coerceIn(0f, AppSettings.MAX_DIM_LEVEL),
            gestureSettings = GestureSettings(
                flip = GestureConfig(
                    action = gestureAction(this[Keys.FLIP_ACTION], defaultGestures.flip.action),
                    enabled = this[Keys.FLIP_ENABLED] ?: defaultGestures.flip.enabled
                ),
                shake = GestureConfig(
                    action = gestureAction(this[Keys.SHAKE_ACTION], defaultGestures.shake.action),
                    enabled = this[Keys.SHAKE_ENABLED] ?: defaultGestures.shake.enabled
                ),
                doubleTap = GestureConfig(
                    action = gestureAction(this[Keys.DOUBLE_TAP_ACTION], defaultGestures.doubleTap.action),
                    enabled = this[Keys.DOUBLE_TAP_ENABLED] ?: defaultGestures.doubleTap.enabled
                ),
                debounceMs = GestureRules.clampDebounce(
                    this[Keys.DEBOUNCE_MS] ?: defaultGestures.debounceMs
                )
            ),
            pocketModeEnabled = this[Keys.POCKET_MODE] ?: defaults.pocketModeEnabled,
            pocketAutoEnableOnStart = this[Keys.POCKET_AUTO] ?: defaults.pocketAutoEnableOnStart,
            alertPreferences = AlertPreferences(
                mode = AlertMode.fromKey(this[Keys.ALERT_MODE]),
                pulseFlashAllowed = this[Keys.PULSE_FLASH] ?: defaults.alertPreferences.pulseFlashAllowed,
                screenAlertColor = ScreenAlertColor.fromKey(this[Keys.SCREEN_COLOR]),
                brightnessBoostEnabled = this[Keys.SCREEN_BOOST] ?: false,
                screenAlertTimeoutSeconds = ScreenAlertPattern.normalizeTimeout(
                    this[Keys.SCREEN_TIMEOUT] ?: ScreenAlertPattern.DEFAULT_TIMEOUT_SECONDS
                )
            ),
            checkInEnabled = this[Keys.CHECK_IN] ?: defaults.checkInEnabled,
            completedSessions = (this[Keys.COMPLETED_SESSIONS] ?: 0).coerceAtLeast(0),
            checkedOffSessions = (this[Keys.CHECKED_OFF_SESSIONS] ?: 0).coerceAtLeast(0),
            lastTaskTitle = this[Keys.LAST_TASK_TITLE] ?: defaults.lastTaskTitle
        )
    }

    private fun gestureAction(raw: String?, fallback: GestureAction): GestureAction =
        GestureAction.entries.firstOrNull { it.name == raw } ?: fallback

    private fun androidx.datastore.preferences.core.MutablePreferences.write(settings: AppSettings) {
        val gestures = settings.gestureSettings
        this[Keys.THEME] = settings.theme.storageKey
        this[Keys.WARM_TINT] = settings.warmTintEnabled
        this[Keys.DIM_LEVEL] = settings.dimLevel.coerceIn(0f, AppSettings.MAX_DIM_LEVEL)
        this[Keys.FLIP_ACTION] = gestures.flip.action.name
        this[Keys.FLIP_ENABLED] = gestures.flip.enabled
        this[Keys.SHAKE_ACTION] = gestures.shake.action.name
        this[Keys.SHAKE_ENABLED] = gestures.shake.enabled
        this[Keys.DOUBLE_TAP_ACTION] = gestures.doubleTap.action.name
        this[Keys.DOUBLE_TAP_ENABLED] = gestures.doubleTap.enabled
        this[Keys.DEBOUNCE_MS] = GestureRules.clampDebounce(gestures.debounceMs)
        this[Keys.POCKET_MODE] = settings.pocketModeEnabled
        this[Keys.POCKET_AUTO] = settings.pocketAutoEnableOnStart
        this[Keys.ALERT_MODE] = settings.alertPreferences.mode.storageKey
        this[Keys.PULSE_FLASH] = settings.alertPreferences.pulseFlashAllowed
        this[Keys.SCREEN_COLOR] = settings.alertPreferences.screenAlertColor.storageKey
        this[Keys.SCREEN_BOOST] = settings.alertPreferences.brightnessBoostEnabled
        this[Keys.SCREEN_TIMEOUT] = ScreenAlertPattern.normalizeTimeout(settings.alertPreferences.screenAlertTimeoutSeconds)
        this[Keys.CHECK_IN] = settings.checkInEnabled
        this[Keys.COMPLETED_SESSIONS] = settings.completedSessions.coerceAtLeast(0)
        this[Keys.CHECKED_OFF_SESSIONS] = settings.checkedOffSessions.coerceAtLeast(0)
        this[Keys.LAST_TASK_TITLE] = settings.lastTaskTitle
    }
}
