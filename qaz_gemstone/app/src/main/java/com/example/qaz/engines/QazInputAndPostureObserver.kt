package com.example.qaz.engines

import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.ui.input.key.Key
import com.example.qaz.model.DesktopRoute

/**
 * Live device input affordances snapshot (AD-05, UX-03).
 * Uses standard read-only Android InputManager / Configuration APIs with zero extra permissions.
 */
data class QazLiveInputContext(
    val hasHardwareKeyboard: Boolean,
    val hasPointerOrMouse: Boolean,
    val hasStylus: Boolean,
    val keyboardNavigationHint: String,
)

sealed class QazHardwareShortcutAction {
    data object ToggleCommandPalette : QazHardwareShortcutAction()
    data object ToggleThemeMode : QazHardwareShortcutAction()
    data object OpenQazLink : QazHardwareShortcutAction()
    data object DismissOverlay : QazHardwareShortcutAction()
    data class JumpWorkspace(val route: DesktopRoute) : QazHardwareShortcutAction()
    data object None : QazHardwareShortcutAction()
}

/**
 * Wave 1 Adaptive Shell — Live Input-Mode Observer & External Keyboard Shortcut Dispatcher (AD-03, AD-05, UX-03).
 */
object QazInputAndPostureObserver {

    fun inspectInputDevices(context: Context): QazLiveInputContext {
        val cfg = context.resources.configuration
        var hasKeyboard = cfg.keyboard == Configuration.KEYBOARD_QWERTY &&
            cfg.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
        var hasPointer = false
        var hasStylus = false

        runCatching {
            val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
            im?.inputDeviceIds?.forEach { id ->
                val dev = im.getInputDevice(id) ?: return@forEach
                if (dev.isVirtual) return@forEach
                val sources = dev.sources
                if ((sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
                    dev.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
                ) {
                    hasKeyboard = true
                }
                if ((sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
                    (sources and InputDevice.SOURCE_TOUCHPAD) == InputDevice.SOURCE_TOUCHPAD
                ) {
                    hasPointer = true
                }
                if ((sources and InputDevice.SOURCE_STYLUS) == InputDevice.SOURCE_STYLUS) {
                    hasStylus = true
                }
            }
        }

        val hint = buildList {
            if (hasKeyboard) add("HW Keyboard (Ctrl+K Deck · Ctrl+Shift+T Contrast · Ctrl+1-9 Workspaces)")
            if (hasPointer) add("Pointer/DeX")
            if (hasStylus) add("Stylus")
            if (isEmpty()) add("Touch-First (48dp targets)")
        }.joinToString(" · ")

        return QazLiveInputContext(
            hasHardwareKeyboard = hasKeyboard,
            hasPointerOrMouse = hasPointer,
            hasStylus = hasStylus,
            keyboardNavigationHint = hint,
        )
    }

    /**
     * Resolves external hardware keyboard shortcuts into deterministic shell actions (UX-03).
     */
    fun resolveShortcut(
        key: Key,
        isCtrlPressed: Boolean,
        isShiftPressed: Boolean,
    ): QazHardwareShortcutAction {
        if (key == Key.Escape) {
            return QazHardwareShortcutAction.DismissOverlay
        }
        if (!isCtrlPressed) return QazHardwareShortcutAction.None

        if (isShiftPressed) {
            return when (key) {
                Key.T -> QazHardwareShortcutAction.ToggleThemeMode
                Key.L -> QazHardwareShortcutAction.OpenQazLink
                else -> QazHardwareShortcutAction.None
            }
        }

        return when (key) {
            Key.K -> QazHardwareShortcutAction.ToggleCommandPalette
            Key.One -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.DESKTOP)
            Key.Two -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.TERMINAL)
            Key.Three -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.PYTHON_CONTAINER)
            Key.Four -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.VIM_EDITOR)
            Key.Five -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.FILES)
            Key.Six -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.MEDIA_PLAYER)
            Key.Seven -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.VERA_BISHOP_CORE)
            Key.Eight -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.QAZ_COMPANION)
            Key.Nine -> QazHardwareShortcutAction.JumpWorkspace(DesktopRoute.SETTINGS)
            else -> QazHardwareShortcutAction.None
        }
    }
}
