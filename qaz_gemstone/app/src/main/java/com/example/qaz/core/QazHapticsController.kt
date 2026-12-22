package com.example.qaz.core

import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

enum class QazHapticCue(val label: String) {
    TAP("Tap"),
    DOUBLE_TAP("Double Tap Float"),
    FOLDER_OPEN("Folder Open"),
    FOLDER_CLOSE("Folder Close"),
    DRAG_DROP("Drag Drop Settle"),
    FILE_SAVE("File Save Success"),
    SAVE_SUCCESS("Save Confirmed"),
    LONG_PRESS("Long Press Menu"),
}

/**
 * Capability-aware optional haptics controller (Roadmap 186, 187).
 * Uses Compose HapticFeedback (no extra AndroidManifest permissions required) and stays
 * disabled whenever the user disables haptics or the device does not expose a vibrator.
 */
object QazHapticsController {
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

    fun shouldTrigger(enabledByUser: Boolean, hasVibrator: Boolean): Boolean =
        enabledByUser && hasVibrator

    fun triggerIfAllowed(
        hapticFeedback: HapticFeedback?,
        cue: QazHapticCue,
        enabledByUser: Boolean,
        hasVibrator: Boolean,
    ): Boolean {
        if (!shouldTrigger(enabledByUser, hasVibrator) || hapticFeedback == null) return false
        val type = when (cue) {
            QazHapticCue.TAP,
            QazHapticCue.FOLDER_CLOSE,
            QazHapticCue.DRAG_DROP -> HapticFeedbackType.TextHandleMove
            QazHapticCue.DOUBLE_TAP,
            QazHapticCue.FOLDER_OPEN,
            QazHapticCue.FILE_SAVE,
            QazHapticCue.SAVE_SUCCESS,
            QazHapticCue.LONG_PRESS -> HapticFeedbackType.LongPress
        }
        runCatching { hapticFeedback.performHapticFeedback(type) }
        return true
    }
}
