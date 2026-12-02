package com.ticketapp.core.util

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

object HapticUtils {

    @Suppress("DEPRECATION")
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateEffect(
        context: Context,
        effect: VibrationEffect,
        legacyPattern: LongArray,
        fallbackView: View? = null,
        fallbackHapticConstant: Int = HapticFeedbackConstants.LONG_PRESS
    ) {
        val vibrator = getVibrator(context)
        if (vibrator != null && vibrator.hasVibrator()) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attributes = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_NOTIFICATION)
                        .build()
                    vibrator.vibrate(effect, attributes)
                } else {
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    vibrator.vibrate(effect, audioAttributes)
                }
                return
            } catch (_: Exception) {
                try {
                    vibrator.vibrate(legacyPattern, -1)
                    return
                } catch (_: Exception) {
                    // Fall through to View haptic feedback
                }
            }
        }
        fallbackView?.performHapticFeedback(fallbackHapticConstant)
    }

    /**
     * Rung 1 nhịp rõ ràng (150ms, max amplitude) khi vé hợp lệ (Success)
     */
    fun triggerSuccess(context: Context, view: View? = null) {
        val effect = VibrationEffect.createOneShot(150L, 255)
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        vibrateEffect(
            context = context,
            effect = effect,
            legacyPattern = longArrayOf(0, 150),
            fallbackView = view,
            fallbackHapticConstant = constant
        )
    }

    /**
     * Rung kép dồn dập (180ms - nghỉ 90ms - 250ms, max amplitude) cảnh báo vé lỗi / từ chối
     */
    fun triggerError(context: Context, view: View? = null) {
        val timings = longArrayOf(0, 180, 90, 250)
        val amplitudes = intArrayOf(0, 255, 0, 255)
        val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        vibrateEffect(
            context = context,
            effect = effect,
            legacyPattern = timings,
            fallbackView = view,
            fallbackHapticConstant = constant
        )
    }
}
