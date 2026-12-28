package com.example.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class CargoHapticType {
    NONE,
    TAP,
    SELECTION,
    CONFIRM,
    SUCCESS,
    WARNING,
    REJECT,
    TOGGLE
}

/**
 * Hardware-backed haptic engine using native Android [HapticFeedbackConstants]
 * with subtle [VibrationEffect] fallback for crisp, reliable tactile feedback on
 * every important user action (offer accept, ride request, cancel, fare bump, chat send, toggles).
 */
object CargoHaptics {

    fun perform(view: View?, type: CargoHapticType) {
        if (view == null || type == CargoHapticType.NONE) return
        when (type) {
            CargoHapticType.NONE -> Unit
            CargoHapticType.TAP -> {
                val ok = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (!ok) pulse(view.context, 12L, 80)
            }
            CargoHapticType.SELECTION -> {
                val ok = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                if (!ok) pulse(view.context, 8L, 65)
            }
            CargoHapticType.TOGGLE -> {
                val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                val ok = view.performHapticFeedback(flag)
                if (!ok) pulse(view.context, 14L, 100)
            }
            CargoHapticType.CONFIRM -> {
                val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.CONTEXT_CLICK
                }
                val ok = view.performHapticFeedback(flag)
                if (!ok) pulse(view.context, 18L, 145)
            }
            CargoHapticType.SUCCESS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                }
                pulsePattern(
                    view.context,
                    timings = longArrayOf(0L, 16L, 42L, 26L),
                    amplitudes = intArrayOf(0, 140, 0, 210)
                )
            }
            CargoHapticType.WARNING -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.REJECT)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
                pulse(view.context, 24L, 150)
            }
            CargoHapticType.REJECT -> {
                val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                }
                view.performHapticFeedback(flag)
                pulsePattern(
                    view.context,
                    timings = longArrayOf(0L, 26L, 38L, 26L),
                    amplitudes = intArrayOf(0, 180, 0, 160)
                )
            }
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()?.takeIf { it.hasVibrator() }

    private fun pulse(context: Context, durationMs: Long, amplitude: Int) {
        val vibrator = resolveVibrator(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) amplitude.coerceIn(1, 255)
                else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    private fun pulsePattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        val vibrator = resolveVibrator(context) ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        }
    }
}

@Immutable
class CargoHapticsHandle(private val view: View) {
    fun tap() = CargoHaptics.perform(view, CargoHapticType.TAP)
    fun selection() = CargoHaptics.perform(view, CargoHapticType.SELECTION)
    fun toggle() = CargoHaptics.perform(view, CargoHapticType.TOGGLE)
    fun confirm() = CargoHaptics.perform(view, CargoHapticType.CONFIRM)
    fun success() = CargoHaptics.perform(view, CargoHapticType.SUCCESS)
    fun warning() = CargoHaptics.perform(view, CargoHapticType.WARNING)
    fun reject() = CargoHaptics.perform(view, CargoHapticType.REJECT)
    fun perform(type: CargoHapticType) = CargoHaptics.perform(view, type)
}

@Composable
fun rememberCargoHaptics(): CargoHapticsHandle {
    val view = LocalView.current
    return remember(view) { CargoHapticsHandle(view) }
}
