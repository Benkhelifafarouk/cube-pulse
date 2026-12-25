package com.cubepulse.app.platform

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.cubepulse.app.domain.AlertPlan

/**
 * Plays the completion alert selected by [com.cubepulse.app.domain.AlertPlanner].
 *
 * - Sound: a short, soft two-note built-in chime on the notification stream.
 * - Vibration: a clean waveform that respects silent mode and amplitude support.
 * - Screen-Flash is handled by the Compose overlay; this class never touches
 *   the camera or flashlight.
 */
class CompletionAlertPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var toneGenerator: ToneGenerator? = null
    private var generation: Int = 0

    fun play(plan: AlertPlan) {
        stop()
        generation += 1
        val currentGeneration = generation
        if (plan.playChime) playChime(currentGeneration)
        if (plan.vibrate) vibrate()
    }

    private fun playChime(currentGeneration: Int) {
        val tone = try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, CHIME_VOLUME)
        } catch (_: RuntimeException) {
            null
        } ?: return
        toneGenerator = tone

        try {
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 380)
        } catch (_: RuntimeException) {
            releaseTone(tone)
            return
        }

        handler.postDelayed({
            if (generation != currentGeneration || toneGenerator !== tone) return@postDelayed
            try {
                tone.startTone(ToneGenerator.TONE_PROP_ACK, 460)
            } catch (_: RuntimeException) {
                // Audio focus can disappear at any time; the alert simply ends quietly.
            }
        }, 430L)

        handler.postDelayed({
            if (generation == currentGeneration && toneGenerator === tone) {
                releaseTone(tone)
            }
        }, 1_300L)
    }

    private fun vibrate() {
        val audioManager = appContext.getSystemService(AudioManager::class.java)
        // Respect the system silent mode instead of vibrating unexpectedly.
        if (audioManager?.ringerMode == AudioManager.RINGER_MODE_SILENT) return

        val vibrator = resolveVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        val timings = longArrayOf(0L, 130L, 90L, 130L, 90L, 260L)
        val amplitudes = intArrayOf(0, 110, 0, 80, 0, 170)
        val effect = if (vibrator.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
        vibrator.vibrate(effect)
    }

    @Suppress("DEPRECATION")
    private fun resolveVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    fun stop() {
        generation += 1
        handler.removeCallbacksAndMessages(null)
        toneGenerator?.let { releaseTone(it) }
        toneGenerator = null
    }

    fun release() {
        stop()
    }

    private fun releaseTone(tone: ToneGenerator) {
        try {
            tone.stopTone()
        } catch (_: RuntimeException) {
            // Nothing left to stop.
        }
        try {
            tone.release()
        } catch (_: RuntimeException) {
            // Already released.
        }
        if (toneGenerator === tone) toneGenerator = null
    }

    private companion object {
        const val CHIME_VOLUME = 55
    }
}
