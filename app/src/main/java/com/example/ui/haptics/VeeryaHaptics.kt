package com.example.ui.haptics

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

import com.example.data.AppCustomization

class VeeryaHapticEngine(
    private val context: Context?,
    val enabled: Boolean,
    val hapticLevel: String = if (enabled) AppCustomization.HAPTIC_CRISP else AppCustomization.HAPTIC_OFF,
    val soundsEnabled: Boolean = true
) {
    private val isHapticActive: Boolean
        get() = enabled && hapticLevel != AppCustomization.HAPTIC_OFF

    private val isSubtle: Boolean
        get() = hapticLevel == AppCustomization.HAPTIC_SUBTLE

    private val vibrator: Vibrator? by lazy {
        val ctx = context ?: return@lazy null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDuration(ms: Long, forceSubtle: Boolean = isSubtle): Long {
        return if (forceSubtle) (ms * 0.65f).toLong().coerceAtLeast(6L) else ms
    }

    private fun scaleAmplitude(amp: Int, forceSubtle: Boolean = isSubtle): Int {
        if (amp <= 0) return 0
        return if (forceSubtle) (amp * 0.42f).toInt().coerceIn(28, 120) else amp.coerceIn(1, 255)
    }

    /** Crisp or Subtle mechanical micro-tick + subtle tap sound for buttons, dock tabs, and toggles. */
    fun tap() {
        if (isHapticActive) vibrateOneShot(scaleDuration(12L), scaleAmplitude(85))
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.TAP, volume = 0.34f)
    }

    /** Refined snap + clean glass-snap sound for calendar dates, variation chips, and swatches. */
    fun select() {
        if (isHapticActive) vibrateOneShot(scaleDuration(18L), scaleAmplitude(125))
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.SELECT, volume = 0.40f)
    }

    /** Subtle pitch-stepped micro-tick for Wellness mood/energy/sleep sliders and goal dials. */
    fun sliderStep(fraction: Float = 0.5f) {
        if (isHapticActive) vibrateOneShot(scaleDuration(8L), scaleAmplitude(65))
        if (soundsEnabled) {
            val rate = 0.88f + (fraction.coerceIn(0f, 1f) * 0.36f)
            VeeryaSoundBank.play(context, VeeryaSoundCue.SLIDER_STEP, volume = 0.28f, rate = rate)
        }
    }

    /** Rising double-pulse tactile + dual-note chime for completed rituals, habits, meals, and workouts. */
    fun success() {
        if (isHapticActive) {
            vibrateWaveform(
                timings = longArrayOf(0L, scaleDuration(18L), 42L, scaleDuration(32L)),
                amplitudes = intArrayOf(0, scaleAmplitude(120), 0, scaleAmplitude(210))
            )
        }
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.SUCCESS, volume = 0.56f)
    }

    /** Celebratory 3-note triad chime + triple pulse for XP gains, step milestones, and full-day completion. */
    fun milestone() {
        if (isHapticActive) {
            vibrateWaveform(
                timings = longArrayOf(0L, scaleDuration(18L), 45L, scaleDuration(24L), 50L, scaleDuration(42L)),
                amplitudes = intArrayOf(0, scaleAmplitude(125), 0, scaleAmplitude(175), 0, scaleAmplitude(235))
            )
        }
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.MILESTONE, volume = 0.64f)
    }

    /** Crisp staccato countdown pip for workout rest timer final 3-2-1 seconds. */
    fun countdownTick() {
        if (isHapticActive) vibrateOneShot(scaleDuration(14L), scaleAmplitude(115))
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.COUNTDOWN_TICK, volume = 0.54f)
    }

    /** Distinct triple-pulse + triple-harmonic bell chime when workout rest timer finishes. */
    fun restComplete() {
        if (isHapticActive) {
            vibrateWaveform(
                timings = longArrayOf(0L, scaleDuration(28L), 65L, scaleDuration(28L), 65L, scaleDuration(50L)),
                amplitudes = intArrayOf(0, scaleAmplitude(160), 0, scaleAmplitude(180), 0, scaleAmplitude(240))
            )
        }
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.REST_COMPLETE, volume = 0.68f)
    }

    /** Deeper single thud + muted low tone for destructive actions or validation errors. */
    fun warning() {
        if (isHapticActive) vibrateOneShot(scaleDuration(42L), scaleAmplitude(190))
        if (soundsEnabled) VeeryaSoundBank.play(context, VeeryaSoundCue.WARNING, volume = 0.44f)
    }

    /** Plays the confirmation chime only (used when enabling UI Sounds toggle in Settings). */
    fun previewSoundOn() {
        VeeryaSoundBank.play(context, VeeryaSoundCue.SUCCESS, volume = 0.56f)
    }

    /** Triggers haptic confirmation at the requested level (Crisp or Subtle). */
    fun previewHapticLevel(level: String) {
        if (level == AppCustomization.HAPTIC_OFF) return
        val subtle = level == AppCustomization.HAPTIC_SUBTLE
        vibrateWaveform(
            timings = longArrayOf(0L, scaleDuration(18L, subtle), 42L, scaleDuration(32L, subtle)),
            amplitudes = intArrayOf(0, scaleAmplitude(120, subtle), 0, scaleAmplitude(210, subtle))
        )
    }

    /** Triggers haptic confirmation only (used when enabling Haptics toggle in Settings). */
    fun previewHapticOn() {
        previewHapticLevel(AppCustomization.HAPTIC_CRISP)
    }

    @SuppressLint("MissingPermission")
    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = if (v.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
                v.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Gracefully ignore on hardware without vibrator support
        }
    }

    @SuppressLint("MissingPermission")
    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (v.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                v.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        } catch (_: Exception) {
            // Ignore gracefully
        }
    }
}

val LocalVeeryaHaptics = staticCompositionLocalOf {
    VeeryaHapticEngine(
        context = null,
        enabled = true,
        hapticLevel = AppCustomization.HAPTIC_CRISP,
        soundsEnabled = true
    )
}

@Composable
fun rememberVeeryaHaptics(
    enabled: Boolean,
    hapticLevel: String = if (enabled) AppCustomization.HAPTIC_CRISP else AppCustomization.HAPTIC_OFF,
    soundsEnabled: Boolean = true
): VeeryaHapticEngine {
    val context = LocalContext.current
    LaunchedEffect(context) {
        VeeryaSoundBank.ensureInitialized(context.applicationContext)
    }
    return remember(context, enabled, hapticLevel, soundsEnabled) {
        VeeryaHapticEngine(
            context = context.applicationContext,
            enabled = enabled,
            hapticLevel = hapticLevel,
            soundsEnabled = soundsEnabled
        )
    }
}
