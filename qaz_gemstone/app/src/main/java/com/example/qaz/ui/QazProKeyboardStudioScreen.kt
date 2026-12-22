package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qaz.engines.QazVersionRegistry
import com.example.qaz.keyboard.QazKeyEncodingProtocol
import com.example.qaz.keyboard.QazProGboardDiscovery
import com.example.qaz.keyboard.QazProInputPrivacyPolicy
import com.example.qaz.keyboard.QazProKeyAction
import com.example.qaz.keyboard.QazProKeybridgeResolver
import com.example.qaz.keyboard.QazProKeyboardSettingsStore
import com.example.qaz.keyboard.QazProLayoutPosture
import com.example.qaz.keyboard.QazProLayoutValidator
import com.example.qaz.keyboard.QazProModifierKey
import com.example.qaz.keyboard.QazProModifierMode
import com.example.qaz.keyboard.QazProModifierState
import com.example.qaz.keyboard.QazProSwitchController
import com.example.qaz.keyboard.QazProThemePack
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet
import java.util.Locale

/**
 * Standalone QAZ Pro Keyboard Studio (`DesktopRoute.QAZ_PRO_KEYBOARD`) implementing
 * Update Masterplan 2026-12-16 §3.6–§3.8 & §4.1:
 *
 * - Two-step native Android IME onboarding & Gboard discovery/switcher.
 * - Offline Theme Packs (Hacker Dark, High Contrast, OLED Black, StitchReaper Violet/Cobalt)
 *   with live keycap preview.
 * - Offline haptics, key-sound (default OFF), large-key accessibility, and Fn-layer macros M1–M4.
 * - Interactive Terminal Keybridge Chord Inspector verifying live Ctrl/Alt/Arrow/F-key hex bytes.
 * - Offline privacy guarantee & Unified Product Version Matrix.
 */
@Composable
fun QazProKeyboardStudioScreen(
    onBackToDesktop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToDesktop)

    val context = LocalContext.current
    LaunchedEffect(context) {
        QazProKeyboardSettingsStore.hydrate(context)
    }

    val prefs by QazProKeyboardSettingsStore.state.collectAsStateWithLifecycle()
    val enabledImes = remember(context) { QazProGboardDiscovery.queryEnabledImes(context) }
    val qazImeEnabled = remember(enabledImes, context.packageName) {
        QazProGboardDiscovery.findQazPro(enabledImes, context.packageName) != null
    }
    val gboardEnabled = remember(enabledImes) {
        QazProGboardDiscovery.findGboard(enabledImes) != null
    }

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var selectedProtocol by remember { mutableStateOf(QazKeyEncodingProtocol.LEGACY_XTERM) }
    var chordMods by remember { mutableStateOf(QazProModifierState()) }
    var lastChordSummary by remember {
        mutableStateOf("Tap sticky modifiers (CTRL/ALT/SHIFT) + any key below to inspect exact KeyEvent & hex bytes.")
    }
    var selfCheckOutput by remember {
        mutableStateOf("Tap 'Run Self-Check' to verify P4–P8 layout coverage, Gboard switching & Android 16 privacy guards.")
    }

    fun parseColorSafe(hex: String, fallback: Color = QazSurface): Color =
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QazTerminalBg.copy(alpha = 0.98f))
            .padding(12.dp)
            .testTag("qaz_pro_keyboard_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header Bar
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, QazCyan.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToDesktop,
                    modifier = Modifier.size(48.dp).testTag("qaz_pro_studio_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                }
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "QAZ Pro Hacker Keyboard",
                    tint = QazMagenta,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QAZ Pro Hacker Keyboard",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "v${QazVersionRegistry.keyboardVersion()} · ${prefs.themePack.displayName} · Offline IME",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazMagenta,
                    )
                }
            }
        }

        statusBanner?.let { banner ->
            Surface(
                color = QazEmerald.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_studio_status"),
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = QazEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. Native Android Onboarding & Gboard Switcher Card
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_studio_onboarding_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = QazCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Native Android IME Setup & Gboard Switch",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusChip(
                            label = if (qazImeEnabled) "QAZ PRO IME: ENABLED" else "QAZ PRO IME: ENABLE IN SETTINGS",
                            accent = if (qazImeEnabled) QazEmerald else QazAmber,
                            modifier = Modifier.weight(1f),
                        )
                        StatusChip(
                            label = if (gboardEnabled) "GBOARD: READY" else "GBOARD: PICKER FALLBACK",
                            accent = if (gboardEnabled) QazCyan else QazViolet,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = "Step 1: Enable QAZ Pro in Android Input Method Settings (Android displays a standard warning for every non-system keyboard).\nStep 2: Choose QAZ Pro in the system keyboard picker. Inside QAZ Pro, tap GBD to switch to Gboard in one tap, or long-press Gboard's globe key to return.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val opened = QazProSwitchController.openSystemInputMethodSettings(context)
                                statusBanner = if (opened) {
                                    "Opened Android Input Method Settings — toggle QAZ Pro ON."
                                } else {
                                    "Open System Settings -> Languages & Input -> On-screen keyboard to enable QAZ Pro."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazTerminalBg),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("qaz_pro_studio_enable_ime_btn"),
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("1. Enable IME", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val opened = QazProSwitchController.openSystemInputMethodPicker(context)
                                statusBanner = if (opened) {
                                    "Opened Android keyboard picker — switch between Gboard and QAZ Pro."
                                } else {
                                    "Keyboard picker unavailable in this host session."
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("qaz_pro_studio_switch_picker_btn"),
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = QazMagenta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("2. Switch Picker", color = QazMagenta, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Theme Pack Selector & Live Keycap Preview
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_studio_theme_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Keyboard Theme Packs (${QazProThemePack.entries.size} Offline Palettes)",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazMagenta,
                        fontWeight = FontWeight.Bold,
                    )

                    // Live Keycap Strip Preview using active theme colors
                    val t = prefs.themePack
                    Surface(
                        color = parseColorSafe(t.bgHex, QazTerminalBg),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, parseColorSafe(t.highlightBorderHex, QazCyan)),
                        modifier = Modifier.fillMaxWidth().testTag("qaz_pro_theme_preview_strip"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf(
                                Triple("ESC", t.accentBgHex, t.accentTextHex),
                                Triple("CTRL*", t.lockedBgHex, t.lockedTextHex),
                                Triple("ALT", t.activeBgHex, t.highlightTextHex),
                                Triple("TAB", t.accentBgHex, t.accentTextHex),
                                Triple("▲", t.keyBgHex, t.textHex),
                                Triple("GBD", t.highlightBgHex, t.highlightTextHex),
                            ).forEach { (label, bg, fg) ->
                                Surface(
                                    color = parseColorSafe(bg, QazSurface),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, parseColorSafe(t.borderHex, QazBorder)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (prefs.largeKeyMode) 44.dp else 38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = parseColorSafe(fg, Color.White),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazProThemePack.entries.forEach { pack ->
                            val selected = prefs.themePack == pack
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable {
                                        QazProKeyboardSettingsStore.setThemePack(context, pack)
                                        statusBanner = "Applied ${pack.displayName} theme to QAZ Pro IME."
                                    }
                                    .testTag("qaz_pro_theme_${pack.id}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = pack.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Offline Preferences & Accessibility Controls
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazViolet.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_studio_prefs_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = QazViolet, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Offline Accessibility & Input Preferences",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazViolet,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    PreferenceSwitchRow(
                        title = "Per-Key Haptic Feedback",
                        subtitle = "Optional subtle tactile pulse on key press",
                        checked = prefs.hapticsEnabled,
                        testTag = "qaz_pro_pref_haptics",
                        onCheckedChange = { QazProKeyboardSettingsStore.setHapticsEnabled(context, it) },
                    )
                    PreferenceSwitchRow(
                        title = "Key Click Sound (Default OFF)",
                        subtitle = "Masterplan §3.7 silent-by-default accessibility rule",
                        checked = prefs.keySoundEnabled,
                        testTag = "qaz_pro_pref_sound",
                        onCheckedChange = { QazProKeyboardSettingsStore.setKeySoundEnabled(context, it) },
                    )
                    PreferenceSwitchRow(
                        title = "Large-Key Accessibility Mode (54 dp)",
                        subtitle = "Expands key height from 48 dp to 54 dp for easier targeting",
                        checked = prefs.largeKeyMode,
                        testTag = "qaz_pro_pref_large_keys",
                        onCheckedChange = { QazProKeyboardSettingsStore.setLargeKeyMode(context, it) },
                    )
                    PreferenceSwitchRow(
                        title = "Keep Terminal Row With Hardware Keyboard",
                        subtitle = "Shows ESC/CTRL/ALT/Arrows when a Bluetooth/USB keyboard is connected",
                        checked = prefs.hardwareModifierBarEnabled,
                        testTag = "qaz_pro_pref_hw_row",
                        onCheckedChange = { QazProKeyboardSettingsStore.setHardwareModifierBarEnabled(context, it) },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Layout Posture (${prefs.layoutPosture.displayName})",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("qaz_pro_posture_row")
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazProLayoutPosture.entries.forEach { posture ->
                            val selected = prefs.layoutPosture == posture
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable {
                                        QazProKeyboardSettingsStore.setLayoutPosture(context, posture)
                                        statusBanner = "Switched QAZ Pro layout posture to ${posture.displayName}."
                                    }
                                    .testTag("qaz_pro_posture_${posture.name.lowercase(Locale.US)}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = posture.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Programmable Fn-Layer Macros (M1–M4)
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_studio_macros_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Fn-Layer Macros (M1–M4)",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                        OutlinedButton(
                            onClick = {
                                QazProKeyboardSettingsStore.resetDefaults(context)
                                statusBanner = "Restored default QAZ Pro themes, accessibility flags, and M1–M4 macros."
                            },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("qaz_pro_reset_prefs_btn"),
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset Defaults", tint = QazAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Reset", color = QazAmber)
                        }
                    }
                    listOf(
                        1 to prefs.macro1,
                        2 to prefs.macro2,
                        3 to prefs.macro3,
                        4 to prefs.macro4,
                    ).forEach { (slot, value) ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { QazProKeyboardSettingsStore.setMacro(context, slot, it) },
                            label = { Text("Macro M$slot (Fn layer)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qaz_pro_macro_$slot"),
                        )
                    }
                }
            }

            // 5. Interactive Live Terminal Keybridge Chord Inspector
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_chord_inspector_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, tint = QazCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Live Terminal Keybridge Chord Inspector",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Key Encoding Protocol (${selectedProtocol.label})",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QazKeyEncodingProtocol.entries.forEach { protocol ->
                            val isSelected = selectedProtocol == protocol
                            Surface(
                                color = if (isSelected) QazMagenta.copy(alpha = 0.24f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable {
                                        selectedProtocol = protocol
                                        statusBanner = "Keybridge inspector switched to ${protocol.label}."
                                    }
                                    .testTag("qaz_pro_protocol_chip_${protocol.name.lowercase(Locale.US)}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = protocol.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isSelected) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "Modifiers: ${chordMods.statusBadge()} (tap once = one-shot, twice = locked, thrice = off)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazAmber,
                        modifier = Modifier.testTag("qaz_pro_chord_mod_status"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            QazProModifierKey.CTRL to "CTRL",
                            QazProModifierKey.ALT to "ALT",
                            QazProModifierKey.SHIFT to "SHIFT",
                        ).forEach { (modKey, label) ->
                            val mode = chordMods.modeOf(modKey)
                            val active = mode != QazProModifierMode.OFF
                            Surface(
                                color = when (mode) {
                                    QazProModifierMode.LOCKED -> QazCyan
                                    QazProModifierMode.ONE_SHOT -> QazCyan.copy(alpha = 0.25f)
                                    QazProModifierMode.OFF -> QazSurface
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (active) QazCyan else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clickable { chordMods = chordMods.cycleTap(modKey) }
                                    .testTag("qaz_pro_chord_mod_${label.lowercase(Locale.US)}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = if (mode == QazProModifierMode.LOCKED) "$label*" else label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = if (mode == QazProModifierMode.LOCKED) QazTerminalBg else if (active) QazCyan else Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("a", "c", "z", "[", "ESC", "UP", "HOME", "F1", "F12").forEach { keyId ->
                            Surface(
                                color = QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable {
                                        val (action, nextMods) = QazProKeybridgeResolver.resolveKey(
                                            logicalKey = keyId,
                                            modifiers = chordMods,
                                            protocol = selectedProtocol,
                                        )
                                        chordMods = nextMods
                                        lastChordSummary = formatChordAction(keyId, action, selectedProtocol)
                                    }
                                    .testTag("qaz_pro_chord_key_${keyId.lowercase(Locale.US)}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = keyId.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = QazCyan,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("qaz_pro_chord_output_card"),
                    ) {
                        Text(
                            text = lastChordSummary,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazEmerald,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("qaz_pro_chord_output_text"),
                        )
                    }
                }
            }

            // 6. P4–P8 Coverage, Switching & Android 16 Privacy Self-Check
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_self_check_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "P4–P8 Coverage, Switching & Privacy Self-Check",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                val report = QazProLayoutValidator.validateAll()
                                val pwdInfo = EditorInfo().apply {
                                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                                    imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                                }
                                val privCheck = QazProInputPrivacyPolicy.inspectEditorPrivacy(pwdInfo, null)
                                val qazFound = QazProGboardDiscovery.findQazPro(enabledImes, context.packageName) != null
                                val gboardFound = QazProGboardDiscovery.findGboard(enabledImes) != null
                                val passed = report.passed && privCheck.isPasswordField && !privCheck.writingToolsAllowed && privCheck.noPersonalizedLearning
                                selfCheckOutput = buildString {
                                    appendLine("SELF-CHECK STATUS : ${if (passed) "PASS" else "FAIL"}")
                                    appendLine("Active Posture    : ${prefs.layoutPosture.displayName}")
                                    appendLine("Password Gate     : ${if (privCheck.isPasswordField && !privCheck.writingToolsAllowed) "PASS" else "FAIL"} (${privCheck.badgeLabel})")
                                    appendLine("No-Learning Flag  : ${if (privCheck.noPersonalizedLearning) "PASS" else "FAIL"}")
                                    appendLine("Host IME Status   : QAZ=${if (qazFound) "ENABLED" else "SETTINGS"} · Gboard=${if (gboardFound) "READY" else "PICKER_FALLBACK"}")
                                    append(report.formatSummary().trimEnd())
                                }
                                statusBanner = "P4–P8 self-check completed (${if (passed) "PASS" else "FAIL"})."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = QazAmber, contentColor = QazTerminalBg),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("qaz_pro_run_self_check_btn"),
                        ) {
                            Text("Run Self-Check", fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = selfCheckOutput,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = QazEmerald,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("qaz_pro_self_check_result"),
                        )
                    }
                }
            }

            // 7. Privacy Guarantee & Unified Product Version Matrix
            Surface(
                color = QazSurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("qaz_pro_privacy_version_card"),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = QazEmerald, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Offline Privacy Guardrails & Version Registry",
                            style = MaterialTheme.typography.titleSmall,
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "• Zero keystroke logging & zero IME network access.\n• Password fields hide long-press hints & disable learning.\n• Honors IME_FLAG_NO_PERSONALIZED_LEARNING & non-root IME boundaries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = QazVersionRegistry.formatVersionMatrix(),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = QazCyan,
                    )
                }
            }

            QazHardwareInputDiagnosticsCard()
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

internal fun formatChordAction(
    logicalKey: String,
    action: QazProKeyAction,
    protocol: QazKeyEncodingProtocol = QazKeyEncodingProtocol.LEGACY_XTERM,
): String = when (action) {
    is QazProKeyAction.CommitText ->
        "Protocol: ${protocol.label}\nAction: CommitText\nKey: '$logicalKey' -> \"${action.text}\"\nTerminal Bytes: ${action.text.toByteArray().joinToString(" ") { b -> String.format(Locale.US, "0x%02X", b.toInt() and 0xFF) }}"

    is QazProKeyAction.HardwareKey -> {
        val hexBytes = action.terminalBytes.joinToString(" ") { b ->
            String.format(Locale.US, "0x%02X", b.toInt() and 0xFF)
        }
        "Protocol: ${protocol.label}\nAction: HardwareKey (${action.displayLabel})\nKeyEvent: keyCode=${action.keyCode} · metaState=0x${action.metaState.toString(16).uppercase(Locale.US)}\nTerminal Bytes: $hexBytes"
    }
}
