package com.buraqstudios.lifeos.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Unified strong haptic feedback engine modeled after iOS Taptic Engine
 * (UIImpactFeedbackGenerator / UINotificationFeedbackGenerator) and Android
 * VibrationEffect waveforms.
 */
enum class HapticStyle {
    LIGHT,      // Subtle UI tap / hover / chip select
    MEDIUM,     // Primary button / card press / tab switch
    HEAVY,      // Payment launch / unlock / destructive confirm
    SUCCESS,    // Double-pulse crisp confirmation (goal/task/payment done)
    WARNING,    // Firm single pulse
    ERROR,      // Triple-pulse rejection (wrong PIN / invalid form)
    SELECTION   // Crisp micro-tick for keypad / picker / scroll snap
}

class LifeOsHapticEngine(
    private val context: Context,
    var enabled: Boolean = true
) {
    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    fun perform(style: HapticStyle, view: View? = null) {
        if (!enabled) return
        val vib = vibrator
        if (vib != null && vib.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = when (style) {
                        HapticStyle.SELECTION -> VibrationEffect.createOneShot(10L, 140)
                        HapticStyle.LIGHT -> VibrationEffect.createOneShot(14L, 180)
                        HapticStyle.MEDIUM -> VibrationEffect.createOneShot(22L, 230)
                        HapticStyle.HEAVY -> VibrationEffect.createOneShot(36L, 255)
                        HapticStyle.WARNING -> VibrationEffect.createOneShot(45L, 240)
                        HapticStyle.SUCCESS -> VibrationEffect.createWaveform(
                            longArrayOf(0L, 16L, 48L, 26L),
                            intArrayOf(0, 210, 0, 255),
                            -1
                        )
                        HapticStyle.ERROR -> VibrationEffect.createWaveform(
                            longArrayOf(0L, 28L, 42L, 28L, 42L, 38L),
                            intArrayOf(0, 255, 0, 255, 0, 255),
                            -1
                        )
                    }
                    vib.vibrate(effect)
                    return
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(
                        when (style) {
                            HapticStyle.SELECTION -> 10L
                            HapticStyle.LIGHT -> 14L
                            HapticStyle.MEDIUM -> 24L
                            HapticStyle.HEAVY -> 38L
                            HapticStyle.WARNING -> 45L
                            HapticStyle.SUCCESS -> 35L
                            HapticStyle.ERROR -> 65L
                        }
                    )
                    return
                }
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        // Fallback to View-level haptic constants
        view?.let { v ->
            val constant = when (style) {
                HapticStyle.SELECTION, HapticStyle.LIGHT -> HapticFeedbackConstants.CLOCK_TICK
                HapticStyle.MEDIUM -> HapticFeedbackConstants.VIRTUAL_KEY
                HapticStyle.HEAVY, HapticStyle.WARNING -> HapticFeedbackConstants.LONG_PRESS
                HapticStyle.SUCCESS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
                HapticStyle.ERROR -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
            }
            v.performHapticFeedback(constant)
        }
    }
}

val LocalLifeOsHaptics = staticCompositionLocalOf<LifeOsHapticEngine?> { null }
