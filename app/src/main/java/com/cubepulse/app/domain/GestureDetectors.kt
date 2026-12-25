package com.cubepulse.app.domain

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pure accelerometer state machines. The Android sensor listener only feeds
 * samples into these detectors and forwards triggers to the ViewModel, where
 * enable switches, Pocket Mode and debouncing are applied.
 */
class FlipDetector(
    private val faceDownZ: Float = -7.0f,
    private val uprightZ: Float = 3.0f,
    private val maxTilt: Float = 5.0f,
    private val rearmHoldMs: Long = 450L,
    private val lowPassAlpha: Float = 0.8f
) {
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var initialized = false
    private var armed = false
    private var uprightSince: Long? = null

    /**
     * Starts disarmed: the phone must rest upright for [rearmHoldMs] before a
     * face-down flip can trigger. This avoids firing at listener startup when
     * the phone is already lying face down.
     */
    fun onSample(x: Float, y: Float, z: Float, now: Long): Boolean {
        if (!initialized) {
            gravityX = x
            gravityY = y
            gravityZ = z
            initialized = true
            return false
        }
        gravityX = lowPassAlpha * gravityX + (1f - lowPassAlpha) * x
        gravityY = lowPassAlpha * gravityY + (1f - lowPassAlpha) * y
        gravityZ = lowPassAlpha * gravityZ + (1f - lowPassAlpha) * z

        if (!armed) {
            if (gravityZ > uprightZ && abs(gravityX) < maxTilt && abs(gravityY) < maxTilt) {
                val since = uprightSince ?: now.also { uprightSince = it }
                if (now - since >= rearmHoldMs) {
                    armed = true
                    uprightSince = null
                }
            } else {
                uprightSince = null
            }
            return false
        }

        val isFaceDown = gravityZ < faceDownZ &&
            abs(gravityX) < maxTilt &&
            abs(gravityY) < maxTilt
        if (isFaceDown) {
            armed = false
            uprightSince = null
            return true
        }
        return false
    }

    fun reset() {
        initialized = false
        armed = false
        uprightSince = null
    }
}

class ShakeDetector(
    private val threshold: Float = 14.0f,
    private val cooldownMs: Long = 900L,
    private val lowPassAlpha: Float = 0.75f
) {
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var initialized = false
    private var lastTriggerAt: Long = Long.MIN_VALUE / 2

    fun onSample(x: Float, y: Float, z: Float, now: Long): Boolean {
        if (!initialized) {
            gravityX = x
            gravityY = y
            gravityZ = z
            initialized = true
            return false
        }
        gravityX = lowPassAlpha * gravityX + (1f - lowPassAlpha) * x
        gravityY = lowPassAlpha * gravityY + (1f - lowPassAlpha) * y
        gravityZ = lowPassAlpha * gravityZ + (1f - lowPassAlpha) * z

        val linearX = x - gravityX
        val linearY = y - gravityY
        val linearZ = z - gravityZ
        val magnitude = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ)
        if (magnitude >= threshold && now - lastTriggerAt >= cooldownMs) {
            lastTriggerAt = now
            return true
        }
        return false
    }

    fun reset() {
        initialized = false
        lastTriggerAt = Long.MIN_VALUE / 2
    }
}
