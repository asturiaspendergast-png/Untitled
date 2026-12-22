package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazMediaAndSoakCertificationReport
import com.example.qaz.engines.QazMediaDspAndSoakCertifier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wave 16 Interactive Surface — SkullGems Real-FFT Spectral Truth (MD-03),
 * Synth DSP Mutation Audit (MD-04), and 24-Cycle Latency Soak Certifier (OPS-02).
 */
@Composable
fun QazMediaDspAndSoakSheet(
    accentColor: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<QazMediaAndSoakCertificationReport?>(null) }
    var isRunning by remember { mutableStateOf(false) }

    Surface(
        color = QazSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_dsp_soak_sheet"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SkullGems Real-FFT, DSP & Soak Lab",
                        style = MaterialTheme.typography.titleSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Verifies 440Hz/4000Hz Radix-2 FFT accuracy, live PCM DSP deltas, and 24-cycle p50/p95 soak latency.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .testTag("media_dsp_soak_close_btn"),
                ) {
                    Text("Close", style = MaterialTheme.typography.labelSmall)
                }
            }

            Button(
                enabled = !isRunning,
                onClick = {
                    isRunning = true
                    scope.launch {
                        val cert = withContext(Dispatchers.Default) {
                            val scratch = File(context.cacheDir, "qaz_dsp_soak_scratch").apply { mkdirs() }
                            QazMediaDspAndSoakCertifier.runFullCertification(scratchRoot = scratch)
                        }
                        report = cert
                        isRunning = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("media_dsp_soak_run_btn"),
            ) {
                Text(
                    text = if (isRunning) "Running FFT + DSP + Soak Certification..." else "Run FFT, DSP & Soak Certification",
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            report?.let { cert ->
                val statusAccent = if (cert.allPassed) QazEmerald else QazCoral
                Surface(
                    color = QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("media_dsp_soak_report_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (cert.allPassed) "CERTIFICATION PASSED" else "CERTIFICATION WARNING",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = statusAccent,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = cert.summary,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = QazCyan,
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Spectral FFT: 440Hz -> ${cert.spectral.detected440Hz.roundToInt()}Hz · 4000Hz -> ${cert.spectral.detected4000Hz.roundToInt()}Hz · RMS=${String.format(Locale.US, "%.2f", cert.spectral.rmsDbFs440Hz)} dBFS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (cert.spectral.passed) QazEmerald else QazCoral,
                                )
                                Text(
                                    text = "DSP PCM Deltas: Bass=${String.format(Locale.US, "%.1f", cert.dspMutation.bassBoostDelta)} · Crush=${String.format(Locale.US, "%.1f", cert.dspMutation.bitcrushDelta)} · Reverb=${String.format(Locale.US, "%.1f", cert.dspMutation.reverbDelta)} · Ambient=${String.format(Locale.US, "%.1f", cert.dspMutation.ambientBedDelta)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (cert.dspMutation.allEffectsAlterSignal) QazEmerald else QazAmber,
                                )
                                Text(
                                    text = "Soak (${cert.soak.iterations} cycles): p50=${cert.soak.p50Micros}us · p95=${cert.soak.p95Micros}us · max=${cert.soak.maxMicros}us",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (cert.soak.passed) QazCyan else QazCoral,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
