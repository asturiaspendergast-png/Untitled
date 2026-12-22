package com.example.qaz.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView

/**
 * Native Android InputMethodService for QAZ Pro Hacker Keyboard (Update Masterplan 2026-12-16 P5–P6).
 *
 * - Uses a custom native ViewGroup dark-hacker layout (zero deprecated `KeyboardView`).
 * - Live-reads offline `QazProKeyboardSettingsStore` (5 theme packs, haptics, key sound default OFF,
 *   48dp/54dp large-key accessibility mode, hardware-keyboard modifier bar, programmable macros M1–M4).
 * - Dedicated terminal row (`ESC`, `CTRL`, `ALT`, `TAB`, arrows, `GBOARD`, globe switcher).
 * - Sticky one-shot / locked modifiers, Symbols layer, Fn (`F1`–`F12`/Home/End/PgUp/PgDn/M1–M4) layer,
 *   and long-press alternate symbols on number & letter keys.
 * - Strictly offline: zero keystroke logging, hides previews in password fields, honors
 *   `IME_FLAG_NO_PERSONALIZED_LEARNING`, zero `INTERNET` dependency.
 */
class QazProImeService : InputMethodService() {

    private var modifierState: QazProModifierState = QazProModifierState()
    private var activeLayer: QazProLayer = QazProLayer.QWERTY
    private var isPasswordMode: Boolean = false
    private var privacyInspection: QazProPrivacyInspection = QazProPrivacyInspection()
    private var currentPrefs: QazProKeyboardPrefs = QazProKeyboardPrefs()

    private var rootContainer: LinearLayout? = null
    private var statusBanner: TextView? = null
    private var rowsHost: LinearLayout? = null
    private var globeButton: Button? = null

    private lateinit var switchController: QazProSwitchController

    override fun onCreate() {
        super.onCreate()
        currentPrefs = QazProKeyboardSettingsStore.readSnapshot(this)
        switchController = QazProSwitchController(
            switchToImeId = { imeId ->
                runCatching {
                    switchInputMethod(imeId)
                    true
                }.getOrDefault(false)
            },
            shouldOfferNextIme = {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        shouldOfferSwitchingToNextInputMethod()
                    } else {
                        true
                    }
                }.getOrDefault(true)
            },
            switchToNextIme = { onlyCurrentIme ->
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        switchToNextInputMethod(onlyCurrentIme)
                    } else {
                        QazProSwitchController.openSystemInputMethodPicker(this)
                    }
                }.getOrDefault(false)
            },
            showSystemPicker = {
                QazProSwitchController.openSystemInputMethodPicker(this)
            },
            openImeSettings = {
                QazProSwitchController.openSystemInputMethodSettings(this)
            },
        )
    }

    override fun onCreateInputView(): View {
        currentPrefs = QazProKeyboardSettingsStore.readSnapshot(this)
        val theme = currentPrefs.themePack

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor(theme.bgHex))
            val pad = dp(6)
            setPadding(pad, dp(4), pad, dp(8))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }

        val banner = TextView(this).apply {
            setTextColor(Color.parseColor(theme.highlightTextHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(6), dp(2), dp(6), dp(4))
            contentDescription = "QAZ Pro Hacker Keyboard Status"
        }
        statusBanner = banner
        container.addView(banner)

        val host = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        rowsHost = host
        container.addView(host)

        rootContainer = container
        rebuildKeyboardRows()
        return container
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentPrefs = QazProKeyboardSettingsStore.readSnapshot(this)
        val clipDesc = runCatching {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.primaryClipDescription
        }.getOrNull()
        privacyInspection = QazProInputPrivacyPolicy.inspectEditorPrivacy(info, clipDesc)
        isPasswordMode = privacyInspection.isPasswordField
        modifierState = modifierState.clearAll()
        rebuildKeyboardRows()
    }

    override fun onEvaluateInputViewShown(): Boolean {
        val prefs = QazProKeyboardSettingsStore.readSnapshot(this)
        return super.onEvaluateInputViewShown() || prefs.hardwareModifierBarEnabled
    }

    override fun onCustomImeSwitcherButtonRequestedVisible(visible: Boolean) {
        super.onCustomImeSwitcherButtonRequestedVisible(visible)
        handleCustomImeSwitcherButtonRequestedVisible(visible)
    }

    override fun onShouldVerifyKeyEvent(event: KeyEvent): Boolean {
        if ((event.flags and KeyEvent.FLAG_SOFT_KEYBOARD) != 0) {
            return false
        }
        return super.onShouldVerifyKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (currentPrefs.hardwareModifierBarEnabled &&
            modifierState.hasProtocolModifiers() &&
            event != null &&
            !event.isSystem
        ) {
            val logical = mapHardwareKeyToLogical(keyCode, event)
            val ic = currentInputConnection
            if (logical != null && ic != null) {
                val (action, nextMods) = QazProKeybridgeResolver.resolveKey(logical, modifierState)
                modifierState = nextMods
                when (action) {
                    is QazProKeyAction.CommitText -> ic.commitText(action.text, 1)
                    is QazProKeyAction.HardwareKey -> {
                        val now = SystemClock.uptimeMillis()
                        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, action.keyCode, 0, action.metaState, -1, 0, flags))
                        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, action.keyCode, 0, action.metaState, -1, 0, flags))
                    }
                }
                rebuildKeyboardRows()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return super.onKeyUp(keyCode, event)
    }

    private fun mapHardwareKeyToLogical(keyCode: Int, event: KeyEvent): String? = when (keyCode) {
        KeyEvent.KEYCODE_ESCAPE -> "ESC"
        KeyEvent.KEYCODE_TAB -> "TAB"
        KeyEvent.KEYCODE_ENTER -> "ENTER"
        KeyEvent.KEYCODE_DEL -> "BKSP"
        KeyEvent.KEYCODE_FORWARD_DEL -> "DEL"
        KeyEvent.KEYCODE_INSERT -> "INS"
        KeyEvent.KEYCODE_DPAD_UP -> "UP"
        KeyEvent.KEYCODE_DPAD_DOWN -> "DOWN"
        KeyEvent.KEYCODE_DPAD_LEFT -> "LEFT"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "RIGHT"
        KeyEvent.KEYCODE_MOVE_HOME -> "HOME"
        KeyEvent.KEYCODE_MOVE_END -> "END"
        KeyEvent.KEYCODE_PAGE_UP -> "PGUP"
        KeyEvent.KEYCODE_PAGE_DOWN -> "PGDN"
        in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 -> "F${keyCode - KeyEvent.KEYCODE_F1 + 1}"
        else -> {
            val ch = event.unicodeChar
            if (ch in 32..126) Char(ch).toString() else null
        }
    }

    /**
     * Android 16 (API 36+) callback guard: show in-keyboard switcher when system hides its own switcher.
     */
    fun handleCustomImeSwitcherButtonRequestedVisible(visible: Boolean) {
        switchController.onCustomImeSwitcherButtonRequestedVisible(visible)
        globeButton?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun rebuildKeyboardRows() {
        val host = rowsHost ?: return
        val theme = currentPrefs.themePack
        rootContainer?.setBackgroundColor(Color.parseColor(theme.bgHex))
        statusBanner?.setTextColor(
            Color.parseColor(
                if (theme == QazProThemePack.HIGH_CONTRAST) theme.accentTextHex else theme.highlightTextHex,
            ),
        )

        host.removeAllViews()

        val writingToolsNote = if (privacyInspection.writingToolsAllowed) "WT:ON" else "WT:OFF"
        statusBanner?.text =
            "QAZ PRO · ${theme.displayName} · ${currentPrefs.layoutPosture.shortLabel} · ${activeLayer.name} · ${modifierState.statusBadge()} · ${privacyInspection.badgeLabel} · $writingToolsNote"

        // Row 0: Dedicated Terminal & Native Gboard Switcher Row
        host.addView(
            buildKeyRow(
                listOf(
                    KeySpec("ESC", "ESC", 1f, accent = true),
                    KeySpec("CTRL", "MOD_CTRL", 1.15f, mod = QazProModifierKey.CTRL),
                    KeySpec("ALT", "MOD_ALT", 1f, mod = QazProModifierKey.ALT),
                    KeySpec("TAB", "TAB", 1f, accent = true),
                    KeySpec("◀", "LEFT", 0.9f),
                    KeySpec("▼", "DOWN", 0.9f),
                    KeySpec("▲", "UP", 0.9f),
                    KeySpec("▶", "RIGHT", 0.9f),
                    KeySpec("GBD", "SWITCH_GBOARD", 1.25f, highlight = true),
                ),
            ),
        )

        when (activeLayer) {
            QazProLayer.QWERTY -> {
                host.addView(
                    buildKeyRow(
                        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").map { digit ->
                            KeySpec(
                                label = digit,
                                actionId = digit,
                                longPressSymbol = QazProKeyboardSettingsStore.LONG_PRESS_SYMBOLS[digit],
                            )
                        },
                    ),
                )
                host.addView(buildKeyRow(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").map { letterSpec(it) }))
                host.addView(buildKeyRow(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").map { letterSpec(it) }))
                host.addView(
                    buildKeyRow(
                        listOf(KeySpec("⇧", "MOD_SHIFT", 1.35f, mod = QazProModifierKey.SHIFT)) +
                            listOf("z", "x", "c", "v", "b", "n", "m").map { letterSpec(it) } +
                            listOf(KeySpec("⌫", "BKSP", 1.35f, accent = true)),
                    ),
                )
            }

            QazProLayer.SYMBOLS -> {
                host.addView(buildKeyRow(listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")").map { KeySpec(it, it) }))
                host.addView(buildKeyRow(listOf("~", "`", "-", "_", "=", "+", "[", "]", "{", "}").map { KeySpec(it, it) }))
                host.addView(buildKeyRow(listOf("|", "\\", "=>", ":", ";", "'", "\"", "<", ">", "?").map { KeySpec(it, it) }))
                host.addView(
                    buildKeyRow(
                        listOf(
                            KeySpec("ABC", "LAYER_QWERTY", 1.4f, accent = true),
                            KeySpec(",", ","),
                            KeySpec(".", "."),
                            KeySpec("&&", "&&", 1.2f),
                            KeySpec("||", "||", 1.2f),
                            KeySpec("->", "->", 1.2f),
                            KeySpec("⌫", "BKSP", 1.4f, accent = true),
                        ),
                    ),
                )
            }

            QazProLayer.FN -> {
                host.addView(buildKeyRow((1..6).map { KeySpec("F$it", "F$it", accent = true) }))
                host.addView(buildKeyRow((7..12).map { KeySpec("F$it", "F$it", accent = true) }))
                host.addView(
                    buildKeyRow(
                        listOf(
                            KeySpec("HOME", "HOME", 1.2f),
                            KeySpec("END", "END", 1.2f),
                            KeySpec("PGUP", "PGUP", 1.2f),
                            KeySpec("PGDN", "PGDN", 1.2f),
                            KeySpec("INS", "INS", 1.1f),
                            KeySpec("DEL", "DEL", 1.1f),
                        ),
                    ),
                )
                // Sticky META/Super + Programmable Macros Row (M1–M4) stored offline
                host.addView(
                    buildKeyRow(
                        listOf(
                            KeySpec("META", "MOD_META", 1.2f, mod = QazProModifierKey.META),
                            KeySpec("M1", "MACRO_1", 1.4f, highlight = true),
                            KeySpec("M2", "MACRO_2", 1.4f, highlight = true),
                            KeySpec("M3", "MACRO_3", 1.4f, highlight = true),
                            KeySpec("M4", "MACRO_4", 1.4f, highlight = true),
                        ),
                    ),
                )
            }
        }

        // Bottom Modifier & Native Switcher Row
        val bottomRow = buildKeyRow(
            listOf(
                KeySpec("FN", "LAYER_FN", 1.15f, selected = activeLayer == QazProLayer.FN),
                KeySpec("SYM", "LAYER_SYMBOLS", 1.15f, selected = activeLayer == QazProLayer.SYMBOLS),
                KeySpec("🌐", "SWITCH_NEXT", 1.0f, isGlobe = true),
                KeySpec("SPACE", " ", 3.2f, longPressSymbol = QazProKeyboardSettingsStore.LONG_PRESS_SYMBOLS[" "]),
                KeySpec("/", "/", 0.9f),
                KeySpec("⏎", "ENTER", 1.55f, highlight = true),
            ),
        )
        host.addView(bottomRow)
    }

    private fun letterSpec(ch: String): KeySpec {
        val display = if (modifierState.isActive(QazProModifierKey.SHIFT)) ch.uppercase() else ch
        return KeySpec(
            label = display,
            actionId = ch,
            longPressSymbol = QazProKeyboardSettingsStore.LONG_PRESS_SYMBOLS[ch],
        )
    }

    private data class KeySpec(
        val label: String,
        val actionId: String,
        val weight: Float = 1f,
        val accent: Boolean = false,
        val highlight: Boolean = false,
        val selected: Boolean = false,
        val mod: QazProModifierKey? = null,
        val isGlobe: Boolean = false,
        val longPressSymbol: String? = null,
    )

    private fun buildKeyRow(keys: List<KeySpec>): LinearLayout {
        val theme = currentPrefs.themePack
        val posture = currentPrefs.layoutPosture
        val keyHeightPx = dp(currentPrefs.keyHeightDp())
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dp(3)
            }
        }
        if (posture == QazProLayoutPosture.ONE_HANDED_RIGHT) {
            row.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1.6f) })
        }
        val splitIndex = if (posture == QazProLayoutPosture.SPLIT_TABLET && keys.size >= 6) keys.size / 2 else -1
        keys.forEachIndexed { idx, spec ->
            if (idx == splitIndex) {
                row.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1.2f) })
            }
            val modMode = spec.mod?.let { modifierState.modeOf(it) }
            val isLocked = modMode == QazProModifierMode.LOCKED
            val isActive = spec.selected || (modMode != null && modMode != QazProModifierMode.OFF)

            val bgHex = when {
                isLocked -> theme.lockedBgHex
                isActive -> theme.activeBgHex
                spec.highlight -> theme.highlightBgHex
                spec.accent -> theme.accentBgHex
                else -> theme.keyBgHex
            }
            val borderHex = when {
                isLocked -> theme.lockedBgHex
                isActive || spec.highlight -> theme.highlightBorderHex
                spec.accent -> theme.accentBorderHex
                else -> theme.borderHex
            }
            val textColor = when {
                isLocked -> Color.parseColor(theme.lockedTextHex)
                spec.highlight -> Color.parseColor(theme.highlightTextHex)
                isActive -> Color.parseColor(if (theme == QazProThemePack.HIGH_CONTRAST) theme.lockedTextHex else theme.highlightTextHex)
                spec.accent -> Color.parseColor(theme.accentTextHex)
                else -> Color.parseColor(theme.textHex)
            }

            val hintSuffix = if (!isPasswordMode && spec.longPressSymbol != null && spec.label.length == 1) {
                "\n${spec.longPressSymbol}"
            } else {
                ""
            }

            val btn = Button(this).apply {
                text = (if (isLocked) "${spec.label}*" else spec.label) + hintSuffix
                isAllCaps = false
                setTextColor(textColor)
                setTextSize(
                    TypedValue.COMPLEX_UNIT_SP,
                    when {
                        spec.label.length > 2 -> 11f
                        hintSuffix.isNotEmpty() -> 11.5f
                        currentPrefs.largeKeyMode -> 15.5f
                        else -> 14f
                    },
                )
                setLineSpacing(0f, 0.85f)
                gravity = Gravity.CENTER
                minHeight = keyHeightPx
                minimumHeight = keyHeightPx
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(2), dp(2), dp(2), dp(2))
                contentDescription = if (spec.longPressSymbol != null) {
                    "QAZ Pro key ${spec.label}, long press for ${spec.longPressSymbol}"
                } else {
                    "QAZ Pro key ${spec.label}"
                }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(bgHex))
                    cornerRadius = dp(7).toFloat()
                    setStroke(dp(1), Color.parseColor(borderHex))
                }
                layoutParams = LinearLayout.LayoutParams(0, keyHeightPx, spec.weight).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener { view ->
                    if (currentPrefs.hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    if (currentPrefs.keySoundEnabled) {
                        view.playSoundEffect(SoundEffectConstants.CLICK)
                    }
                    onKeyTapped(spec.actionId)
                }
                if (spec.longPressSymbol != null) {
                    setOnLongClickListener { view ->
                        if (currentPrefs.hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        val ic = currentInputConnection
                        if (ic != null) {
                            ic.commitText(spec.longPressSymbol, 1)
                            modifierState = modifierState.consumeOneShot()
                            rebuildKeyboardRows()
                        }
                        true
                    }
                }
            }
            if (spec.isGlobe) {
                globeButton = btn
                btn.visibility = if (switchController.customSwitcherButtonVisible) View.VISIBLE else View.GONE
            }
            row.addView(btn)
        }
        if (posture == QazProLayoutPosture.ONE_HANDED_LEFT) {
            row.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1.6f) })
        }
        return row
    }

    private fun onKeyTapped(actionId: String) {
        when (actionId) {
            "MOD_CTRL" -> {
                modifierState = modifierState.cycleTap(QazProModifierKey.CTRL)
                rebuildKeyboardRows()
                return
            }
            "MOD_ALT" -> {
                modifierState = modifierState.cycleTap(QazProModifierKey.ALT)
                rebuildKeyboardRows()
                return
            }
            "MOD_SHIFT" -> {
                modifierState = modifierState.cycleTap(QazProModifierKey.SHIFT)
                rebuildKeyboardRows()
                return
            }
            "MOD_META" -> {
                modifierState = modifierState.cycleTap(QazProModifierKey.META)
                rebuildKeyboardRows()
                return
            }
            "MOD_FN" -> {
                modifierState = modifierState.cycleTap(QazProModifierKey.FN)
                rebuildKeyboardRows()
                return
            }
            "LAYER_QWERTY" -> {
                activeLayer = QazProLayer.QWERTY
                rebuildKeyboardRows()
                return
            }
            "LAYER_SYMBOLS" -> {
                activeLayer = if (activeLayer == QazProLayer.SYMBOLS) QazProLayer.QWERTY else QazProLayer.SYMBOLS
                rebuildKeyboardRows()
                return
            }
            "LAYER_FN" -> {
                activeLayer = if (activeLayer == QazProLayer.FN) QazProLayer.QWERTY else QazProLayer.FN
                rebuildKeyboardRows()
                return
            }
            "SWITCH_GBOARD" -> {
                val enabledImes = QazProGboardDiscovery.queryEnabledImes(this)
                switchController.switchToGboardOrFallback(enabledImes)
                return
            }
            "SWITCH_NEXT" -> {
                switchController.handleGlobeKey()
                return
            }
            "MACRO_1", "MACRO_2", "MACRO_3", "MACRO_4" -> {
                val slot = actionId.removePrefix("MACRO_").toIntOrNull() ?: return
                val macroText = currentPrefs.macroForSlot(slot)
                if (macroText.isNotBlank()) {
                    currentInputConnection?.commitText(macroText, 1)
                }
                return
            }
        }

        val ic = currentInputConnection ?: return
        val (action, nextMods) = QazProKeybridgeResolver.resolveKey(actionId, modifierState)
        modifierState = nextMods

        when (action) {
            is QazProKeyAction.CommitText -> {
                ic.commitText(action.text, 1)
            }
            is QazProKeyAction.HardwareKey -> {
                val now = SystemClock.uptimeMillis()
                val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, action.keyCode, 0, action.metaState, -1, 0, flags))
                ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, action.keyCode, 0, action.metaState, -1, 0, flags))
            }
        }
        rebuildKeyboardRows()
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
