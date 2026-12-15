package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Hardware-backed [HapticFeedback] implementation for Paisa.
 *
 * Compose's default [androidx.compose.ui.platform.LocalHapticFeedback] dispatches
 * `View.performHapticFeedback(TEXT_HANDLE_MOVE)`, which is silent or imperceptibly weak on
 * many Samsung, Xiaomi, OnePlus, Vivo, and Oppo devices (and suppressed whenever system
 * touch-feedback is low). This implementation directly drives the device's [Vibrator]
 * with crisp predefined click effects (when hardware-supported) or tuned short one-shot
 * pulses, with a graceful [View.performHapticFeedback] fallback.
 */
class PaisaHapticFeedback(
    context: Context,
    private val view: View,
    initiallyEnabled: Boolean = true
) : HapticFeedback {

    @Volatile
    var isEnabled: Boolean = initiallyEnabled

    private val appContext = context.applicationContext

    private val vibrator: Vibrator? by lazy(LazyThreadSafetyMode.NONE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        if (!isEnabled) return
        val isHeavy = hapticFeedbackType == HapticFeedbackType.LongPress
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = buildVibrationEffect(vib, isHeavy)
                    vib.vibrate(effect)
                    return
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(if (isHeavy) 32L else 18L)
                    return
                }
            } catch (_: Throwable) {
                // Fall through to View-based haptic fallback below
            }
        }

        // Graceful fallback if vibrator service is unavailable
        val constant = if (isHeavy) {
            HapticFeedbackConstants.LONG_PRESS
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        @Suppress("DEPRECATION")
        view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
    }

    private fun buildVibrationEffect(vib: Vibrator, isHeavy: Boolean): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val effectId = if (isHeavy) {
                VibrationEffect.EFFECT_HEAVY_CLICK
            } else {
                VibrationEffect.EFFECT_CLICK
            }
            val supported = vib.areAllEffectsSupported(effectId)
            if (supported == Vibrator.VIBRATION_EFFECT_SUPPORT_YES) {
                return VibrationEffect.createPredefined(effectId)
            }
        }
        val durationMs = if (isHeavy) 30L else 18L
        val amplitude = if (vib.hasAmplitudeControl()) {
            if (isHeavy) 220 else 185
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs, amplitude)
    }
}
