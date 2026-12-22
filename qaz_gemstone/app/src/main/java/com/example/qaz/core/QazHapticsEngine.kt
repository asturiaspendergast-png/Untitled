package com.example.qaz.core

import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Zero-permission tactile haptics dispatcher (Roadmap 186, 187).
 * Uses Android View.performHapticFeedback (requires NO VIBRATE manifest permission)
 * and automatically stays disabled when the device exposes no vibrator hardware.
 */
object QazHapticsEngine {

    @Volatile
    var enabled: Boolean = true

    fun hasVibratorCapability(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.hasVibrator() == true
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vib?.hasVibrator() == true
        }
    }.getOrDefault(false)

    fun perform(view: View?, cue: QazHapticCue): Boolean {
        if (!enabled || view == null) return false
        if (!hasVibratorCapability(view.context)) return false
        val constant = when (cue) {
            QazHapticCue.TAP -> HapticFeedbackConstants.CLOCK_TICK
            QazHapticCue.DOUBLE_TAP -> HapticFeedbackConstants.CONTEXT_CLICK
            QazHapticCue.FOLDER_OPEN -> HapticFeedbackConstants.CONTEXT_CLICK
            QazHapticCue.FOLDER_CLOSE -> HapticFeedbackConstants.CLOCK_TICK
            QazHapticCue.DRAG_DROP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_END
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            QazHapticCue.FILE_SAVE,
            QazHapticCue.SAVE_SUCCESS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.CONTEXT_CLICK
            }
            QazHapticCue.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
        }
        return runCatching { view.performHapticFeedback(constant) }.getOrDefault(false)
    }

    /**
     * Announces key structural changes for TalkBack / screen readers rather than relying on
     * visual animation alone (Roadmap 196).
     */
    @Suppress("DEPRECATION")
    fun announceForAccessibility(view: View?, message: String) {
        if (view == null || message.isBlank()) return
        runCatching { view.announceForAccessibility(message) }
    }
}
