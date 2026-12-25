package com.cubepulse.app.ui

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.cubepulse.app.R
import com.cubepulse.app.domain.AlertPreferences
import com.cubepulse.app.domain.AlertWindowState
import com.cubepulse.app.domain.ScreenAlertColor
import com.cubepulse.app.domain.ScreenAlertPattern
import com.cubepulse.app.domain.ScreenAlertWindowRestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Foreground in-app light only. Opaque layer above dimming and below no dialogs. */
@Composable
internal fun ScreenAlertOverlay(
    preferences: AlertPreferences,
    startedAt: Long,
    onDismiss: () -> Unit
) {
    val owner = LocalLifecycleOwner.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(startedAt) {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
    }
    var elapsed by remember(startedAt) { mutableLongStateOf(0L) }
    var animationsEnabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    LaunchedEffect(startedAt, preferences.pulseFlashAllowed, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            animationsEnabled = ValueAnimator.areAnimatorsEnabled()
            if (preferences.pulseFlashAllowed && animationsEnabled) {
                while (isActive && ValueAnimator.areAnimatorsEnabled()) {
                    elapsed = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0L)
                    delay(32L)
                }
                animationsEnabled = false
            }
        }
    }
    ScreenAlertWindowEffect(boost = preferences.brightnessBoostEnabled)
    val frame = ScreenAlertPattern.frame(
        elapsed, preferences.screenAlertColor, preferences.pulseFlashAllowed, animationsEnabled
    )
    val light = when (frame.color) {
        ScreenAlertColor.AMBER -> Color(0xFFFFA51F)
        ScreenAlertColor.WARM_WHITE -> Color(0xFFFFEBC8)
        ScreenAlertColor.RED_BLUE -> if (frame.bluePhase) Color(0xFF217BFF) else Color(0xFFFF253A)
    }
    val steady = !preferences.pulseFlashAllowed || !animationsEnabled
    // Entire screen is opaque: night dimming and the timer cannot weaken this alert.
    Box(
        modifier = Modifier.fillMaxSize()
            .background(lerp(Color(0xFF101016), light, frame.strength))
            // Absorb touches outside Stop; never let gestures reach the timer underneath.
            .pointerInput(Unit) { detectTapGestures(onTap = {}) }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 14.dp.toPx()
            val rect = Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f))
            val corner = CornerRadius(30.dp.toPx())
            listOf(80f to 0.16f, 56f to 0.28f, 36f to 0.55f, 20f to 1f).forEach { (width, alpha) ->
                drawRoundRect(light.copy(alpha = alpha), Offset(inset, inset), rect,
                    corner, style = Stroke(width.dp.toPx()))
            }
            drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(inset, inset), rect,
                corner, style = Stroke(3.dp.toPx()))
        }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.widthIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF101016),
                    contentColor = Color.White,
                    border = BorderStroke(2.dp, Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(stringResource(R.string.screen_alert_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
                        Text(stringResource(if (steady) R.string.screen_alert_steady_active else R.string.screen_alert_pulse_active),
                            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        val timeout = ScreenAlertPattern.normalizeTimeout(preferences.screenAlertTimeoutSeconds)
                        Text(
                            text = if (timeout == 0) stringResource(R.string.screen_alert_until_stopped)
                                else stringResource(R.string.screen_alert_timeout_value, timeout),
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center
                        )
                        Text(stringResource(R.string.settings_photosensitivity_warning),
                            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(min = 80.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF101016), contentColor = Color.White),
                border = BorderStroke(3.dp, Color.White),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(stringResource(R.string.screen_flash_dismiss), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Window-scoped only: restores the exact brightness sentinel and keep-awake bit. */
@Composable
private fun ScreenAlertWindowEffect(boost: Boolean) {
    val context = LocalContext.current
    val activity = remember(context) { context.findAlertActivity() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(activity, owner, boost) {
        val window = activity?.window
        val restore = ScreenAlertWindowRestore()
        fun apply(state: AlertWindowState) {
            window?.let {
                it.attributes = it.attributes.apply { screenBrightness = state.brightness }
                if (state.keepScreenOn) it.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else it.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        fun resume() {
            window?.let {
                val current = AlertWindowState(it.attributes.screenBrightness,
                    it.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON != 0)
                apply(restore.begin(current, boost))
            }
        }
        fun stop() { restore.restore()?.let(::apply) }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> stop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) resume()
        onDispose {
            owner.lifecycle.removeObserver(observer)
            stop()
        }
    }
}

private tailrec fun Context.findAlertActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAlertActivity()
    else -> null
}
