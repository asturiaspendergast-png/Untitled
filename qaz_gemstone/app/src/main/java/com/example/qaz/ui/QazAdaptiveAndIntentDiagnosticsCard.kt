package com.example.qaz.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazInboundIntentAction
import com.example.qaz.engines.QazInboundIntentRouter
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private data class FormFactorPreviewPreset(
    val id: String,
    val label: String,
    val widthDp: Int,
    val heightDp: Int,
    val hinge: Boolean = false,
    val dexPointer: Boolean = false,
)

/**
 * Wave 17 Interactive Surface — Live Container-Based Adaptive Display Inspector (AD-01/AD-02)
 * & Inbound Open/Share Intent Security Guard Verifier (FM-02).
 */
@Composable
fun QazAdaptiveAndIntentDiagnosticsCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val presets = remember {
        listOf(
            FormFactorPreviewPreset("phone", "Phone 360x780", 360, 780),
            FormFactorPreviewPreset("foldable", "Foldable 720x820", 720, 820, hinge = true),
            FormFactorPreviewPreset("dex", "DeX 1180x760", 1180, 760, dexPointer = true),
            FormFactorPreviewPreset("split", "Short Split 560x420", 560, 420),
        )
    }

    var selectedPreset by remember { mutableStateOf<FormFactorPreviewPreset?>(null) }
    var intentProbeResult by remember {
        mutableStateOf("Tap an inbound intent probe below to verify safe routing & hostile-scheme blocking.")
    }
    var lastIntentBlocked by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_adaptive_intent_card"),
    ) {
        val measuredWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val measuredHeightDp = if (maxHeight.value.isFinite() && maxHeight.value > 200f) {
            maxHeight.value.toInt()
        } else {
            720
        }
        val activePreset = selectedPreset
        val resolvedPlan = remember(measuredWidthDp, measuredHeightDp, density.fontScale, activePreset) {
            if (activePreset == null) {
                QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
                    widthDp = measuredWidthDp,
                    heightDp = measuredHeightDp,
                    fontScale = density.fontScale,
                )
            } else {
                QazAdaptiveLayoutFormFactorEngine.resolveLayoutPlan(
                    widthDp = activePreset.widthDp,
                    heightDp = activePreset.heightDp,
                    fontScale = density.fontScale,
                    foldableHingePresent = activePreset.hinge,
                    dexPointerActive = activePreset.dexPointer,
                )
            }
        }

        Surface(
            color = QazSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Adaptive Layout & Inbound Intent Guard",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        color = QazEmerald.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, QazEmerald),
                        modifier = Modifier.testTag("settings_adaptive_sizeclass_badge"),
                    ) {
                        Text(
                            text = resolvedPlan.sizeClass.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Live / Simulated Form-Factor Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = { selectedPreset = null },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_adaptive_preset_live"),
                    ) {
                        Text(
                            text = if (selectedPreset == null) "Live Window *" else "Live Window",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selectedPreset == null) QazEmerald else QazCyan,
                        )
                    }
                    presets.forEach { preset ->
                        val active = selectedPreset?.id == preset.id
                        OutlinedButton(
                            onClick = { selectedPreset = preset },
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("settings_adaptive_preset_${preset.id}"),
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_adaptive_plan_readout"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${resolvedPlan.widthDp}x${resolvedPlan.heightDp}dp · ${resolvedPlan.aspectProfile.label} · fontScale=${"%.2f".format(resolvedPlan.fontScale)}x",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazCyan,
                        )
                        Text(
                            text = "Chrome: ${resolvedPlan.navChrome.label} · Panes: ${resolvedPlan.paneLayout.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazEmerald,
                        )
                        Text(
                            text = "MinTouch=${resolvedPlan.minTouchTargetDp}dp · HingeGutter=${resolvedPlan.hingeAvoidanceGutterDp}dp · ShortHeight=${resolvedPlan.shortHeightConstrained}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazAmber,
                        )
                    }
                }

                // Inbound Open/Share Intent Security Guard Verifier (FM-02)
                Text(
                    text = "Inbound Open/Share Intent Router Guard (FM-02)",
                    style = MaterialTheme.typography.labelLarge,
                    color = QazMagenta,
                    fontWeight = FontWeight.SemiBold,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val pyIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "demo_calc")
                                putExtra(Intent.EXTRA_TEXT, "def add(a, b):\n    return a + b\nprint(add(20, 22))\n")
                            }
                            val action = QazInboundIntentRouter.parseIntent(context, pyIntent)
                            lastIntentBlocked = action is QazInboundIntentAction.Ignored
                            intentProbeResult = formatInboundIntentAction(action)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_intent_probe_python"),
                    ) {
                        Text("Test Python Share", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val audioIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse("content://com.example.qaz.test/tracks/synth_wave.ogg"), "audio/ogg")
                            }
                            val action = QazInboundIntentRouter.parseIntent(context, audioIntent)
                            lastIntentBlocked = action is QazInboundIntentAction.Ignored
                            intentProbeResult = formatInboundIntentAction(action)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_intent_probe_audio"),
                    ) {
                        Text("Test Audio View", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val badIntent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse("javascript:alert(1)")
                            }
                            val action = QazInboundIntentRouter.parseIntent(context, badIntent)
                            lastIntentBlocked = action is QazInboundIntentAction.Ignored
                            intentProbeResult = formatInboundIntentAction(action)
                        },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_intent_probe_unsafe_scheme"),
                    ) {
                        Text("Test Unsafe Scheme", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                    }
                }

                val resultAccent = if (lastIntentBlocked) QazAmber else QazEmerald
                Surface(
                    color = resultAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, resultAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_intent_probe_result"),
                ) {
                    Text(
                        text = intentProbeResult,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = resultAccent,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

internal fun formatInboundIntentAction(action: QazInboundIntentAction): String = when (action) {
    is QazInboundIntentAction.OpenAudioUri ->
        "ALLOWED -> OpenAudioUri(displayName=${action.displayName}, scheme=${action.uri.scheme})"
    is QazInboundIntentAction.ImportM3uPlaylist ->
        "ALLOWED -> ImportM3uPlaylist(displayName=${action.displayName})"
    is QazInboundIntentAction.ImportSharedCodeOrText ->
        "ALLOWED -> ImportSharedCodeOrText(file=${action.fileName}, pythonLab=${action.openInPythonLab}, chars=${action.content.length})"
    is QazInboundIntentAction.Ignored ->
        "BLOCKED (Fail-Closed) -> Ignored(${action.reason})"
}
