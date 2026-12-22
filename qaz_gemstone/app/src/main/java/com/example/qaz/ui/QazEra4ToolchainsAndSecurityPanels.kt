package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazBackupDiffAndKeyWizardEngine
import com.example.qaz.engines.QazBackupDiffPreview
import com.example.qaz.engines.QazCppProjectAnalysisReport
import com.example.qaz.engines.QazCppProjectAndHeaderEngine
import com.example.qaz.engines.QazCppProjectTemplate
import com.example.qaz.engines.QazFimVerificationReport
import com.example.qaz.engines.QazHardwareCapabilityProfileExporter
import com.example.qaz.engines.QazHardwareExportResult
import com.example.qaz.engines.QazSecDevHashChainEngine
import com.example.qaz.engines.QazThermalAndFrameGovernor
import com.example.qaz.engines.QazX11PlotAndHexEngine
import com.example.qaz.engines.QazX11PlotSeries
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import java.io.File
import java.util.Locale

/**
 * Era IV Part 1 (Qphase 33–38) Toolchains, Security & Hardware Telemetry Studio Card.
 */
@Composable
fun QazEra4ToolchainsAndSecurityCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        "Q33 xplot/xhex",
        "Q34 C++20",
        "Q35 FIM Chain",
        "Q36 .qazbk1 Diff",
        "Q37 Governor",
        "Q38 HW Profile",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("era4_toolchains_security_card"),
        shape = RoundedCornerShape(22.dp),
        color = QazSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = "Era IV Toolchains and Security",
                    tint = QazCyan,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Era IV · Toolchains, SecDev & Telemetry",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Qphase 33–38: xplot/xhex, C++20 Headers, FIM Hash Chain, .qazbk1 Diff, Governor & HW Profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("era4_tab_$idx"),
                    )
                }
            }

            when (selectedTab) {
                0 -> Era4XplotAndXhexPane()
                1 -> Era4CppProjectPane(context)
                2 -> Era4FimHashChainPane(context)
                3 -> Era4BackupDiffWizardPane(context)
                4 -> Era4ThermalGovernorPane()
                else -> Era4HardwareProfilePane(context)
            }
        }
    }
}

@Composable
private fun Era4XplotAndXhexPane() {
    var inputSeries by remember { mutableStateOf("12, 19, 15, 28, 34, 29, 41, 38") }
    var showHexMode by remember { mutableStateOf(false) }
    val series = remember(inputSeries) {
        QazX11PlotAndHexEngine.parsePlotSeries(inputSeries, title = "DISPLAY=:0 Telemetry")
    }
    val sampleHex = remember(inputSeries) {
        QazX11PlotAndHexEngine.inspectBytes(
            sourceName = "qaz_stream.bin",
            bytes = ("GGUF" + "\u0003\u0000\u0000\u0000" + inputSeries).toByteArray(Charsets.UTF_8),
            maxBytes = 96,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Analytics, contentDescription = "xplot grapher", tint = QazCyan, modifier = Modifier.size(18.dp))
            Text(
                text = "X11 Vector Grapher (xplot) & Hex Inspector (xhex)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        OutlinedTextField(
            value = inputSeries,
            onValueChange = { inputSeries = it },
            label = { Text("CSV / numeric values") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era4_xplot_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { showHexMode = false },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_xplot_mode_btn"),
            ) {
                Text("xplot Canvas")
            }
            OutlinedButton(
                onClick = { showHexMode = true },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_xhex_mode_btn"),
            ) {
                Text("xhex Bytes")
            }
        }

        if (!showHexMode) {
            XplotVectorCanvas(
                series = series,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("era4_xplot_canvas"),
            )
            Text(
                text = "Pts=${series.values.size} · Min=${String.format(Locale.US, "%.1f", series.minValue)} · " +
                    "Max=${String.format(Locale.US, "%.1f", series.maxValue)} · Spark=${QazX11PlotAndHexEngine.renderAsciiSparkline(series)}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = QazEmerald,
            )
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("era4_xhex_preview"),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${sampleHex.sourceName} · ${sampleHex.totalBytes} B · Magic: ${sampleHex.detectedMagic}",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazAmber,
                    )
                    sampleHex.lines.take(4).forEach { row ->
                        Text(
                            text = "${row.offsetHex}: ${row.hexBytes.take(23)} | ${row.asciiPreview}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XplotVectorCanvas(
    series: QazX11PlotSeries,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A1020),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp).padding(10.dp)) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f || series.values.isEmpty()) return@Canvas

            val gridColor = QazCyan.copy(alpha = 0.16f)
            for (i in 0..3) {
                val y = h * i / 3f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val span = (series.maxValue - series.minValue).takeIf { it > 1e-9 } ?: 1.0
            val count = series.values.size
            val path = Path()
            series.values.forEachIndexed { idx, value ->
                val x = if (count == 1) w / 2f else (idx.toFloat() / (count - 1)) * w
                val norm = ((value - series.minValue) / span).toFloat().coerceIn(0f, 1f)
                val y = h - (norm * (h * 0.85f) + h * 0.08f)
                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(color = QazMagenta, radius = 4f, center = Offset(x, y))
            }
            drawPath(
                path = path,
                color = QazCyan,
                style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun Era4CppProjectPane(context: android.content.Context) {
    var selectedTemplate by remember { mutableStateOf(QazCppProjectTemplate.MATH_VECTOR) }
    var report by remember { mutableStateOf<QazCppProjectAnalysisReport?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Code, contentDescription = "C++20 project analyzer", tint = QazMagenta, modifier = Modifier.size(18.dp))
            Text(
                text = "C++20 Multi-File Templates & Header Graph",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QazCppProjectTemplate.entries.forEach { tpl ->
                FilterChip(
                    selected = selectedTemplate == tpl,
                    onClick = { selectedTemplate = tpl },
                    label = { Text(tpl.id) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        Button(
            onClick = {
                val root = QazCppProjectAndHeaderEngine.scaffoldProject(context, selectedTemplate.id, selectedTemplate)
                report = QazCppProjectAndHeaderEngine.analyzeProject(root)
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("era4_cpp_scaffold_btn"),
            colors = ButtonDefaults.buttonColors(containerColor = QazMagenta),
        ) {
            Icon(Icons.Outlined.Build, contentDescription = "Scaffold C++20", modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("Scaffold & Analyze C++20")
        }

        report?.let { r ->
            Text(
                text = "Project=${r.projectDirName} · Ready=${r.cleanBuildReady} · " +
                    "Headers=${r.headerFiles.size} · Resolved=${r.resolvedIncludes.size} · " +
                    "Missing=${r.missingIncludes.size} · Findings=${r.safetyFindings.size}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (r.cleanBuildReady) QazEmerald else QazCoral,
                modifier = Modifier.testTag("era4_cpp_report_text"),
            )
        }
    }
}

@Composable
private fun Era4FimHashChainPane(context: android.content.Context) {
    var report by remember { mutableStateOf<QazFimVerificationReport?>(null) }
    var statusMsg by remember { mutableStateOf("Seal a SHA-256 baseline block to monitor Tier 3 workspace drift.") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.VerifiedUser, contentDescription = "FIM Hash Chain", tint = QazEmerald, modifier = Modifier.size(18.dp))
            Text(
                text = "SecDev File Integrity Monitor & Hash Chain",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val blk = QazSecDevHashChainEngine.sealDirectorySnapshot(context)
                    statusMsg = "Sealed block #${blk.blockIndex} (${blk.fileCount} files, sha=${blk.blockHash.take(10)}…)"
                    report = QazSecDevHashChainEngine.verifyAgainstLatestBlock(context)
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_fim_seal_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = Color(0xFF04131A)),
            ) {
                Text("Seal Hash Block")
            }
            OutlinedButton(
                onClick = {
                    report = QazSecDevHashChainEngine.verifyAgainstLatestBlock(context)
                    statusMsg = "Verified hash chain integrity against live L3 workspace."
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_fim_verify_btn"),
            ) {
                Text("Verify Integrity")
            }
        }

        Text(
            text = statusMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        report?.let { r ->
            Text(
                text = "Blocks=${r.blockCount} · ChainIntact=${r.chainIntact} · Drift=${r.hasDrift} · " +
                    "+${r.addedFiles.size} / ~${r.modifiedFiles.size} / -${r.removedFiles.size}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (r.chainIntact && !r.hasDrift) QazEmerald else QazAmber,
                modifier = Modifier.testTag("era4_fim_report_text"),
            )
        }
    }
}

@Composable
private fun Era4BackupDiffWizardPane(context: android.content.Context) {
    var passphrase by remember { mutableStateOf("") }
    var lastBackup by remember { mutableStateOf<File?>(QazBackupDiffAndKeyWizardEngine.listBackups(context).firstOrNull()) }
    var diffPreview by remember { mutableStateOf<QazBackupDiffPreview?>(null) }
    var statusText by remember { mutableStateOf("Enter a passphrase (4+ chars) to create or verify an AES-256-GCM .qazbk1 snapshot.") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Encrypted .qazbk1 Backup Diff & Key-Check Wizard",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text("Backup passphrase") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("era4_bkdiff_passphrase_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    QazBackupDiffAndKeyWizardEngine.createEncryptedBackup(context, passphrase, "era4_snap").fold(
                        onSuccess = {
                            lastBackup = it.backupFile
                            statusText = "Created ${it.backupFile.name} (${it.fileCount} files, AES-256-GCM)."
                        },
                        onFailure = { statusText = "Backup error: ${it.message}" },
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_bkdiff_create_btn"),
            ) {
                Text("Create .qazbk1")
            }
            OutlinedButton(
                onClick = {
                    val target = lastBackup ?: QazBackupDiffAndKeyWizardEngine.listBackups(context).firstOrNull()
                    if (target == null) {
                        statusText = "No .qazbk1 backup found yet. Create one first."
                    } else {
                        QazBackupDiffAndKeyWizardEngine.verifyPassphraseAndPreviewDiff(context, target, passphrase).fold(
                            onSuccess = {
                                diffPreview = it
                                statusText = it.message
                            },
                            onFailure = { statusText = "Verify error: ${it.message}" },
                        )
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_bkdiff_verify_btn"),
            ) {
                Text("Verify Key & Diff")
            }
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("era4_bkdiff_status_text"),
        )
        diffPreview?.let { d ->
            Text(
                text = "KeyVerified=${d.keyVerified} · Restore=${d.addedInBackup.size} · Changed=${d.modifiedVsLive.size} · Unchanged=${d.unchangedCount}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = if (d.keyVerified) QazEmerald else QazCoral,
            )
        }
    }
}

@Composable
private fun Era4ThermalGovernorPane() {
    val budget by QazThermalAndFrameGovernor.state.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Speed, contentDescription = "Thermal governor", tint = QazAmber, modifier = Modifier.size(18.dp))
            Text(
                text = "Thermal, Battery & Frame-Jank Budget Governor",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { QazThermalAndFrameGovernor.evaluateAndApply(88, false, 0, 10.5) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_gov_cool_btn"),
            ) { Text("Cool") }
            OutlinedButton(
                onClick = { QazThermalAndFrameGovernor.evaluateAndApply(42, false, 2, 24.0) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_gov_warm_btn"),
            ) { Text("Warm") }
            Button(
                onClick = { QazThermalAndFrameGovernor.evaluateAndApply(9, false, 4, 48.0) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("era4_gov_rescue_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = QazCoral),
            ) { Text("Critical Rescue") }
        }

        Text(
            text = "Profile=${budget.profile.label} · Blur=${budget.glassBlurRadiusDp}dp · " +
                "FFT=${budget.visualizerFpsCap}FPS · AIThreads=${budget.aiInferenceThreads} · ReducedMotion=${budget.reducedMotionEnforced}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = QazCyan,
            modifier = Modifier.testTag("era4_gov_state_text"),
        )
        Text(
            text = budget.reason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Era4HardwareProfilePane(context: android.content.Context) {
    var exported by remember { mutableStateOf<QazHardwareExportResult?>(null) }
    val liveProfile = remember { QazHardwareCapabilityProfileExporter.collectProfile(context) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Memory, contentDescription = "Hardware capability profiler", tint = QazCyan, modifier = Modifier.size(18.dp))
            Text(
                text = "Honest Rootless Hardware & ABI Capability Profile",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Text(
            text = "ABIs: ${liveProfile.supportedAbis.joinToString(", ")} · Cores: ${liveProfile.cpuCores} · " +
                "JVM Max: ${liveProfile.jvmHeapMaxMb} MB · Sensors: ${liveProfile.availableSensors.size}",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Root-only metrics (gpuJunctionTempC, kernelVoltageRail): ${QazHardwareCapabilityProfileExporter.ROOTLESS_UNAVAILABLE_LABEL}",
            style = MaterialTheme.typography.bodySmall,
            color = QazAmber,
        )

        Button(
            onClick = { exported = QazHardwareCapabilityProfileExporter.exportProfile(context) },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("era4_hwprofile_export_btn"),
        ) {
            Text("Export Honest HW Profile (JSON + MD)")
        }

        exported?.let { res ->
            Text(
                text = "Saved ${res.jsonFile.name} & ${res.markdownFile.name} in L3/reports/",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = QazEmerald,
                modifier = Modifier.testTag("era4_hwprofile_result_text"),
            )
        }
    }
}
