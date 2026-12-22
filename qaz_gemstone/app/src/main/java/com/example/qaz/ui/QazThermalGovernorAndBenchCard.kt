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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazPerformanceBenchmarkHarness
import com.example.qaz.engines.QazPerformanceBenchmarkRun
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import java.util.Locale

/**
 * Wave 14 (PR-01, PR-02) — Live Thermal/Frame-Budget Governor & Repeatable Wall-Clock Benchmark Card
 * surfaced directly inside Power Manager.
 */
@Composable
fun QazThermalGovernorAndBenchCard(
    snapshot: DeviceSnapshot,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val budget by QazThermalAndFrameGovernor.state.collectAsState()
    var lastRun by remember { mutableStateOf<QazPerformanceBenchmarkRun?>(null) }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("power_thermal_governor_bench_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Thermal Frame Governor & Benchmark Harness (PR-01/02)",
                style = MaterialTheme.typography.titleSmall,
                color = QazCyan,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                color = QazTerminalBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Profile: ${budget.profile.label} · Blur=${budget.glassBlurRadiusDp}dp · FFT=${budget.visualizerFpsCap}fps · AI Threads=${budget.aiInferenceThreads}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazEmerald,
                    )
                    Text(
                        text = "ReducedMotion=${budget.reducedMotionEnforced} · Battery=${budget.batteryPercent}% · ThermalLvl=${budget.thermalLevel} · Frame=${String.format(Locale.US, "%.1f", budget.frameJankMs)}ms",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazAmber,
                    )
                    Text(
                        text = budget.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val thermalLabel = snapshot.power.thermalState.label
                        val thermalLvl = when {
                            thermalLabel.contains("CRITICAL", ignoreCase = true) ||
                                thermalLabel.contains("EMERGENCY", ignoreCase = true) -> 4
                            thermalLabel.contains("SEVERE", ignoreCase = true) -> 3
                            thermalLabel.contains("MODERATE", ignoreCase = true) -> 2
                            thermalLabel.contains("LIGHT", ignoreCase = true) -> 1
                            else -> 0
                        }
                        val charging = snapshot.power.chargingState.label.contains("Charg", ignoreCase = true) ||
                            snapshot.power.chargingState.label.contains("Full", ignoreCase = true)
                        QazThermalAndFrameGovernor.evaluateAndApply(
                            batteryPercent = snapshot.power.batteryPercent ?: 85,
                            isCharging = charging,
                            thermalLevel = thermalLvl,
                            observedFrameMs = 12.0,
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("power_governor_sync_btn"),
                ) {
                    Text("Sync Governor", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = {
                        lastRun = QazPerformanceBenchmarkHarness.runBenchmarks(context, exportToTier3 = true)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("power_run_benchmarks_btn"),
                ) {
                    Text("Run Benchmarks", style = MaterialTheme.typography.labelSmall)
                }
            }

            lastRun?.let { run ->
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (run.allWithinBudget) QazEmerald.copy(alpha = 0.6f) else QazAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("power_benchmarks_report_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Total: ${String.format(Locale.US, "%.1f", run.totalDurationMs)}ms · Budget: ${if (run.allWithinBudget) "ALL PASS" else "OVER BUDGET"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = if (run.allWithinBudget) QazEmerald else QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        run.metrics.forEach { m ->
                            Text(
                                text = "[${if (m.withinBudget) "OK" else "SLOW"}] ${m.label}: ${String.format(Locale.US, "%.1f", m.durationMs)}ms / ${m.budgetMs.toInt()}ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = if (m.withinBudget) QazCyan else QazCoral,
                            )
                        }
                        run.exportedReportFile?.let { file ->
                            Text(
                                text = "Exported: ${file.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
