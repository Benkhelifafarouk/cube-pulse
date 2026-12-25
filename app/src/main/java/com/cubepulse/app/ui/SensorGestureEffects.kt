package com.cubepulse.app.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cubepulse.app.domain.FlipDetector
import com.cubepulse.app.domain.GestureRules
import com.cubepulse.app.domain.GestureType
import com.cubepulse.app.domain.ShakeDetector

/**
 * Bridges Android's accelerometer and proximity sensors to pure domain
 * detectors while the timer screen is resumed and no modal is covering it.
 * No sensor permission is required.
 */
@Composable
fun SensorGestureEffects(
    enabled: Boolean,
    hasAccelerometer: Boolean,
    hasProximitySensor: Boolean,
    onGesture: (GestureType) -> Unit,
    onProximityChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnGesture by rememberUpdatedState(onGesture)
    val currentOnProximity by rememberUpdatedState(onProximityChanged)

    DisposableEffect(lifecycleOwner, enabled, hasAccelerometer, hasProximitySensor) {
        if (!enabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val proximity = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            val flipDetector = FlipDetector()
            val shakeDetector = ShakeDetector()
            val registered = mutableListOf<SensorEventListener>()

            val accelerometerListener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.values.size < 3) return
                    val now = SystemClock.elapsedRealtime()
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    if (flipDetector.onSample(x, y, z, now)) {
                        currentOnGesture(GestureType.FLIP)
                    }
                    if (shakeDetector.onSample(x, y, z, now)) {
                        currentOnGesture(GestureType.SHAKE)
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            val proximityListener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val value = event.values.firstOrNull() ?: return
                    val maxRange = proximity?.maximumRange ?: 0f
                    currentOnProximity(GestureRules.isNearProximity(value, maxRange))
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            fun register() {
                if (sensorManager == null) return
                flipDetector.reset()
                shakeDetector.reset()
                if (hasAccelerometer && accelerometer != null && accelerometerListener !in registered) {
                    if (sensorManager.registerListener(accelerometerListener, accelerometer, SensorManager.SENSOR_DELAY_GAME)) {
                        registered.add(accelerometerListener)
                    }
                }
                if (hasProximitySensor && proximity != null && proximityListener !in registered) {
                    if (sensorManager.registerListener(proximityListener, proximity, SensorManager.SENSOR_DELAY_NORMAL)) {
                        registered.add(proximityListener)
                    }
                }
            }

            fun unregister() {
                if (sensorManager != null) {
                    registered.forEach { sensorManager.unregisterListener(it) }
                }
                registered.clear()
                flipDetector.reset()
                shakeDetector.reset()
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> register()
                    Lifecycle.Event.ON_PAUSE -> {
                        unregister()
                        currentOnProximity(false)
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                register()
            }

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                unregister()
            }
        }
    }
}
