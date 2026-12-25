package com.cubepulse.app

import android.app.Application
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.AlertPlanner
import com.cubepulse.app.domain.AlertPreferences
import com.cubepulse.app.domain.AppLanguage
import com.cubepulse.app.domain.AppSettings
import com.cubepulse.app.domain.CheckInResult
import com.cubepulse.app.domain.FocusSessionRules
import com.cubepulse.app.domain.GestureConfig
import com.cubepulse.app.domain.GestureDebouncer
import com.cubepulse.app.domain.GestureRules
import com.cubepulse.app.domain.GestureType
import com.cubepulse.app.domain.ScreenAlertColor
import com.cubepulse.app.domain.ScreenAlertPattern
import com.cubepulse.app.domain.TimerDuration
import com.cubepulse.app.domain.TimerEngine
import com.cubepulse.app.domain.TimerState
import com.cubepulse.app.domain.TimerStatus
import com.cubepulse.app.domain.VisualTheme
import com.cubepulse.app.platform.CompletionAlertPlayer
import com.cubepulse.app.platform.LocaleStore
import com.cubepulse.app.platform.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CubePulseUiState(
    val timer: TimerState = TimerState(),
    val taskTitle: String = "",
    val checkInEnabled: Boolean = true,
    val checkInResult: CheckInResult? = null,
    val pendingGesture: GestureType? = null,
    val showCompletion: Boolean = false,
    val showExitLockDialog: Boolean = false,
    val flashActive: Boolean = false,
    val flashPreferences: AlertPreferences = AlertPreferences(),
    val flashStartedAt: Long = 0L,
    val proximityNear: Boolean = false,
    val hasProximitySensor: Boolean = false,
    val hasAccelerometer: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH
)

sealed interface UiEvent {
    data class GestureChanged(val newMinutes: Int) : UiEvent
    data class Message(@StringRes val resId: Int) : UiEvent
    data object ExitApp : UiEvent
}

class CubePulseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    private val alertPlayer = CompletionAlertPlayer(application)
    private val clock: () -> Long = { SystemClock.elapsedRealtime() }
    private val engine = TimerEngine()

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _ui = MutableStateFlow(
        CubePulseUiState(
            language = LocaleStore.currentLanguage(application),
            hasProximitySensor = application.hasSystemSensor(android.hardware.Sensor.TYPE_PROXIMITY),
            hasAccelerometer = application.hasSystemSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
        )
    )
    val ui: StateFlow<CubePulseUiState> = _ui.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var tickerJob: Job? = null
    private var debounceJob: Job? = null
    private var debouncer = GestureDebouncer()
    private var flashJob: Job? = null
    private var taskSaveJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = repository.load()
            _settings.value = loaded
            _ui.update { current ->
                current.copy(
                    taskTitle = if (current.taskTitle.isEmpty()) loaded.lastTaskTitle else current.taskTitle,
                    checkInEnabled = loaded.checkInEnabled,
                    language = LocaleStore.currentLanguage(application)
                )
            }
        }
    }

    // ---------------------------------------------------------------------
    // Settings
    // ---------------------------------------------------------------------

    fun setTheme(theme: VisualTheme) {
        if (_settings.value.theme == theme) return
        mutateSettings { it.copy(theme = theme) }
    }

    fun setWarmTint(enabled: Boolean) {
        mutateSettings { it.copy(warmTintEnabled = enabled) }
    }

    fun setDimLevel(level: Float) {
        mutateSettings { it.copy(dimLevel = level.coerceIn(0f, AppSettings.MAX_DIM_LEVEL)) }
    }

    fun setGestureConfig(type: GestureType, config: GestureConfig) {
        if (_ui.value.pendingGesture == type) cancelPendingGesture()
        mutateSettings { settings ->
            settings.copy(gestureSettings = settings.gestureSettings.withConfig(type, config))
        }
    }

    fun setDebounceMs(ms: Int) {
        val clamped = GestureRules.clampDebounce(ms)
        cancelPendingGesture()
        debouncer = GestureDebouncer(clamped)
        mutateSettings { settings ->
            settings.copy(gestureSettings = settings.gestureSettings.withDebounce(clamped))
        }
    }

    fun setPocketModeEnabled(enabled: Boolean) {
        if (enabled) {
            // A gesture already waiting for confirmation must not fire once the phone is pocketed.
            val pending = _ui.value.pendingGesture
            if (pending != null && GestureRules.isSensorGesture(pending)) cancelPendingGesture()
        }
        mutateSettings { it.copy(pocketModeEnabled = enabled) }
    }

    fun setPocketAutoEnable(enabled: Boolean) {
        mutateSettings { it.copy(pocketAutoEnableOnStart = enabled) }
    }

    fun setAlertMode(mode: AlertMode) {
        mutateSettings { settings ->
            settings.copy(alertPreferences = settings.alertPreferences.copy(mode = mode))
        }
    }

    fun setPulseFlashAllowed(enabled: Boolean) {
        mutateSettings { settings ->
            settings.copy(alertPreferences = settings.alertPreferences.copy(pulseFlashAllowed = enabled))
        }
    }

    fun setScreenAlertColor(color: ScreenAlertColor) {
        mutateSettings { it.copy(alertPreferences = it.alertPreferences.copy(screenAlertColor = color)) }
    }

    fun setScreenAlertBrightnessBoost(enabled: Boolean) {
        mutateSettings { it.copy(alertPreferences = it.alertPreferences.copy(brightnessBoostEnabled = enabled)) }
    }

    fun setScreenAlertTimeout(seconds: Int) {
        mutateSettings {
            it.copy(alertPreferences = it.alertPreferences.copy(
                screenAlertTimeoutSeconds = ScreenAlertPattern.normalizeTimeout(seconds)
            ))
        }
    }

    /** Explicit preview uses the same lifecycle and timeout without counting a session. */
    fun previewScreenAlert() {
        activateScreenAlert(_settings.value.alertPreferences.copy(mode = AlertMode.SCREEN_FLASH))
    }

    fun setCheckInEnabled(enabled: Boolean) {
        _ui.update { it.copy(checkInEnabled = enabled) }
        mutateSettings { it.copy(checkInEnabled = enabled) }
    }

    fun setTaskTitle(title: String) {
        val limited = FocusSessionRules.limitInput(title)
        _ui.update { it.copy(taskTitle = limited) }
        _settings.update { it.copy(lastTaskTitle = limited) }
        taskSaveJob?.cancel()
        taskSaveJob = viewModelScope.launch {
            delay(300L)
            val sanitized = FocusSessionRules.sanitizeTitle(limited)
            repository.update { it.copy(lastTaskTitle = sanitized) }
        }
    }

    fun resetStats() {
        mutateSettings { it.copy(completedSessions = 0, checkedOffSessions = 0) }
    }

    fun setLanguage(language: AppLanguage) {
        LocaleStore.saveLanguage(getApplication(), language)
        _ui.update { it.copy(language = language) }
    }

    // ---------------------------------------------------------------------
    // Timer controls
    // ---------------------------------------------------------------------

    fun onStartPause() {
        val previousStatus = engine.state.status
        engine.startOrPause(clock())
        if (previousStatus == TimerStatus.COMPLETED) clearCompletionUi()
        val startingNewSession = previousStatus == TimerStatus.IDLE || previousStatus == TimerStatus.COMPLETED
        if (startingNewSession && engine.state.status == TimerStatus.RUNNING) maybeAutoEnablePocket()
        publishTimer()
        syncTicker()
    }

    fun onRestart() {
        val previousStatus = engine.state.status
        engine.restart(clock())
        clearCompletionUi()
        val startingNewSession = previousStatus == TimerStatus.IDLE || previousStatus == TimerStatus.COMPLETED
        if (startingNewSession) maybeAutoEnablePocket()
        publishTimer()
        syncTicker()
    }

    /** Reset is guarded by Exit Lock while a locked session is running or paused. */
    fun onResetRequested() {
        if (engine.state.isExitLockActive) {
            _ui.update { it.copy(showExitLockDialog = true) }
        } else {
            onReset()
        }
    }

    fun onReset() {
        cancelPendingGesture()
        clearCompletionUi()
        engine.reset()
        _ui.update { it.copy(showExitLockDialog = false) }
        publishTimer()
        syncTicker()
    }

    fun onSelectDuration(minutes: Int) {
        cancelPendingGesture()
        val previousStatus = engine.state.status
        engine.selectDuration(minutes, clock())
        if (previousStatus == TimerStatus.COMPLETED) clearCompletionUi()
        publishTimer()
        syncTicker()
    }

    /** Manual ×2 chip: doubles the current duration and clamps at 120 minutes. */
    fun onDoubleDuration() {
        val current = engine.state.durationMinutes
        val target = TimerDuration.double(current)
        if (target == current) {
            _events.tryEmit(UiEvent.Message(R.string.double_max_reached))
            return
        }
        onSelectDuration(target)
    }

    // ---------------------------------------------------------------------
    // Gestures, debounce, Pocket Mode, Undo
    // ---------------------------------------------------------------------

    /**
     * Entry point for flip, shake and on-screen double-tap. Applies enable
     * switches and Pocket Mode first, then waits for the 400-600 ms
     * confirmation window before mutating the timer.
     */
    fun onGestureTriggered(type: GestureType) {
        if (_ui.value.flashActive || _ui.value.showCompletion) return
        val currentSettings = _settings.value
        val config = currentSettings.gestureSettings.configFor(type)
        val accepted = GestureRules.shouldAccept(
            gesture = type,
            config = config,
            pocketModeEnabled = currentSettings.pocketModeEnabled,
            proximityNear = _ui.value.proximityNear,
            hasProximitySensor = _ui.value.hasProximitySensor
        )
        if (!accepted) return

        val window = GestureRules.clampDebounce(currentSettings.gestureSettings.debounceMs)
        if (debouncer.windowMs != window) debouncer = GestureDebouncer(window)

        val now = clock()
        val proposal = debouncer.propose(type, now)
        debounceJob?.cancel()
        _ui.update { it.copy(pendingGesture = type) }

        debounceJob = viewModelScope.launch {
            while (isActive) {
                if (debouncer.pendingGesture?.token != proposal.token) return@launch
                val remaining = debouncer.remainingMs(clock())
                if (remaining <= 0L) break
                delay(remaining)
            }
            if (debouncer.pendingGesture?.token != proposal.token) return@launch
            var confirmed = debouncer.confirmDue(clock())
            if (confirmed == null) {
                // Monotonic clock and delay can disagree by a fraction of a millisecond.
                delay(5L)
                confirmed = debouncer.confirmDue(clock())
            }
            if (confirmed == null || confirmed.token != proposal.token) return@launch
            _ui.update { it.copy(pendingGesture = null) }
            applyGesture(confirmed.gesture)
        }
    }

    private fun applyGesture(type: GestureType) {
        val config = _settings.value.gestureSettings.configFor(type)
        val previousStatus = engine.state.status
        val target = GestureRules.nextDuration(engine.state.durationMinutes, config)
        val result = engine.changeDurationByGesture(target, clock())
        if (!result.applied) {
            _events.tryEmit(UiEvent.Message(R.string.double_max_reached))
            return
        }
        if (previousStatus == TimerStatus.COMPLETED) clearCompletionUi()
        publishTimer()
        syncTicker()
        _events.tryEmit(UiEvent.GestureChanged(result.newMinutes))
    }

    fun onUndoGesture() {
        cancelPendingGesture()
        if (engine.undoLastGesture(clock())) {
            publishTimer()
            syncTicker()
            _events.tryEmit(UiEvent.Message(R.string.undo_restored))
        }
    }

    fun onProximityChanged(near: Boolean) {
        _ui.update { it.copy(proximityNear = near) }
        if (near && _settings.value.pocketModeEnabled) {
            val pending = debouncer.pendingGesture
            if (pending != null && GestureRules.isSensorGesture(pending.gesture)) {
                cancelPendingGesture()
            }
        }
    }

    private fun cancelPendingGesture() {
        debounceJob?.cancel()
        debounceJob = null
        debouncer.cancel()
        if (_ui.value.pendingGesture != null) {
            _ui.update { it.copy(pendingGesture = null) }
        }
    }

    private fun maybeAutoEnablePocket() {
        val current = _settings.value
        if (GestureRules.shouldAutoEnablePocketMode(
                autoEnableSetting = current.pocketAutoEnableOnStart,
                startingNewSession = true,
                currentlyEnabled = current.pocketModeEnabled
            )
        ) {
            mutateSettings { it.copy(pocketModeEnabled = true) }
        }
    }

    // ---------------------------------------------------------------------
    // Completion, check-in and alerts
    // ---------------------------------------------------------------------

    private fun handleCompletion() {
        tickerJob = null
        cancelPendingGesture()
        val title = FocusSessionRules.sanitizeTitle(_ui.value.taskTitle)
        val plan = AlertPlanner.plan(_settings.value.alertPreferences)

        _ui.update {
            it.copy(
                timer = engine.state,
                showCompletion = true,
                checkInResult = null
            )
        }
        alertPlayer.play(plan)
        mutateSettings {
            it.copy(
                completedSessions = it.completedSessions + 1,
                lastTaskTitle = title
            )
        }

        if (plan.showScreenFlash) activateScreenAlert(_settings.value.alertPreferences)
    }

    private fun activateScreenAlert(preferences: AlertPreferences) {
        flashJob?.cancel()
        cancelPendingGesture()
        val startedAt = clock()
        _ui.update { it.copy(flashActive = true, flashPreferences = preferences, flashStartedAt = startedAt) }
        flashJob = ScreenAlertPattern.timeoutMillis(preferences.screenAlertTimeoutSeconds)?.let { timeout ->
            viewModelScope.launch {
                delay((timeout - (clock() - startedAt)).coerceAtLeast(0L))
                _ui.update { it.copy(flashActive = false) }
            }
        }
    }

    fun onCheckIn(result: CheckInResult) {
        if (_ui.value.checkInResult != null) return
        _ui.update { it.copy(checkInResult = result) }
        if (result == CheckInResult.DONE) {
            mutateSettings { it.copy(checkedOffSessions = it.checkedOffSessions + 1) }
        }
    }

    fun dismissFlash() {
        flashJob?.cancel()
        flashJob = null
        _ui.update { it.copy(flashActive = false) }
    }

    fun dismissCompletion() {
        clearCompletionUi()
    }

    fun repeatFromCompletion() {
        onRestart()
    }

    private fun clearCompletionUi() {
        flashJob?.cancel()
        flashJob = null
        alertPlayer.stop()
        _ui.update {
            it.copy(
                showCompletion = false,
                flashActive = false,
                checkInResult = null
            )
        }
    }

    // ---------------------------------------------------------------------
    // Exit Lock
    // ---------------------------------------------------------------------

    fun setExitLockEnabled(enabled: Boolean) {
        engine.setExitLockEnabled(enabled)
        _ui.update { state ->
            state.copy(
                timer = engine.state,
                showExitLockDialog = if (enabled) state.showExitLockDialog else false
            )
        }
    }

    fun requestExitLockDialog() {
        if (engine.state.isExitLockActive) {
            _ui.update { it.copy(showExitLockDialog = true) }
        }
    }

    fun dismissExitLockDialog() {
        _ui.update { it.copy(showExitLockDialog = false) }
    }

    /** Called after Back + hold-to-exit confirmation succeeds. */
    fun confirmExit() {
        engine.setExitLockEnabled(false)
        cancelPendingGesture()
        _ui.update { it.copy(timer = engine.state, showExitLockDialog = false) }
        _events.tryEmit(UiEvent.ExitApp)
    }

    // ---------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------

    private fun mutateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
        viewModelScope.launch {
            repository.update(transform)
        }
    }

    private fun publishTimer() {
        _ui.update { it.copy(timer = engine.state) }
    }

    private fun syncTicker() {
        if (engine.state.status != TimerStatus.RUNNING) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive && engine.state.status == TimerStatus.RUNNING) {
                delay(TICK_MS)
                val completed = engine.tick(clock())
                _ui.update { it.copy(timer = engine.state) }
                if (completed) {
                    handleCompletion()
                    break
                }
            }
        }
    }

    override fun onCleared() {
        alertPlayer.release()
        super.onCleared()
    }

    companion object {
        private const val TICK_MS = 50L

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer { CubePulseViewModel(application) }
        }
    }
}

private fun Application.hasSystemSensor(type: Int): Boolean {
    val manager = getSystemService(android.hardware.SensorManager::class.java) ?: return false
    return manager.getDefaultSensor(type) != null
}
