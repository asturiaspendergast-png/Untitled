package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.qaz.core.BetaVersionAuditLogger
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazPhaseMasterplanCatalog
import com.example.qaz.engines.QazPythonModuleCatalog
import com.example.qaz.engines.QazPythonModuleCategory
import com.example.qaz.engines.QazPythonSelfTestResult
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg

/**
 * Qphase 03: In-App QAZ Python Modules Lab & Qphase 00–50 / Step 50 Q Evolution (QE.00–1000) Studio.
 *
 * Reusable across both the Tier 4 Python IDE (`PythonContainerScreen`) and Settings
 * (`ShortcutsAndSettingsScreens`). Strictly offline-first, rootless, zero DCL.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazPythonAndPhaseStudioPanel(
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
    onLoadIntoEditor: ((scriptName: String, source: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val allModules = remember(context) { QazPythonModuleCatalog.loadManifest(context) }
    var activeTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var categoryFilter by rememberSaveable { mutableStateOf("ALL") }
    var selectedModuleName by rememberSaveable {
        mutableStateOf(allModules.firstOrNull()?.name ?: "qaz_sys")
    }
    var runOutput by rememberSaveable { mutableStateOf("") }
    var selfTestResult by remember { mutableStateOf<QazPythonSelfTestResult?>(null) }
    var showAllQphases by rememberSaveable { mutableStateOf(false) }
    var selectedEvolutionEra by rememberSaveable { mutableIntStateOf(1) }

    val filteredModules = remember(allModules, categoryFilter) {
        when (categoryFilter) {
            "STDLIB" -> allModules.filter { it.category == QazPythonModuleCategory.STDLIB_QAZ }
            "BRIDGE" -> allModules.filter { it.category == QazPythonModuleCategory.APP_BRIDGE }
            else -> allModules
        }
    }
    val activeSpec = remember(filteredModules, selectedModuleName) {
        filteredModules.firstOrNull { it.name == selectedModuleName }
            ?: filteredModules.firstOrNull()
    }
    val activeSource = remember(context, activeSpec?.name) {
        activeSpec?.let { QazPythonModuleCatalog.loadModuleSource(context, it.name) }.orEmpty()
    }
    val versionTruth = remember { BetaVersionAuditLogger.verifyVersionTruthIntegrity() }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("qaz_python_and_phase_studio_panel"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "QAZ Python Modules & Qphase Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${allModules.size} bundled QAZ .py modules · Qphase 00–50 · Step 50 Q Evolution (QE.00 + 1,000 steps)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Default.Code,
                    contentDescription = "QAZ Python Modules Studio",
                    tint = QazEmerald,
                )
            }

            // Tab Switcher: Python Lab vs Qphase 00-50 & Q Evolution
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { activeTab = 0 },
                    color = if (activeTab == 0) QazEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (activeTab == 0) QazEmerald else QazBorder),
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_studio_tab_python"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "QAZ Python (${allModules.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeTab == 0) QazEmerald else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Surface(
                    onClick = { activeTab = 1 },
                    color = if (activeTab == 1) QazCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (activeTab == 1) QazCyan else QazBorder),
                    modifier = Modifier
                        .weight(1f)
                        .sizeIn(minHeight = 48.dp)
                        .testTag("qaz_studio_tab_qphase"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "Qphase 00–50 & QE.00",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeTab == 1) QazCyan else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (activeTab == 0) {
                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        Triple("ALL", "All (${allModules.size})", "qaz_py_filter_all"),
                        Triple("STDLIB", "QAZ Stdlib (12)", "qaz_py_filter_stdlib"),
                        Triple("BRIDGE", "App Bridge (6)", "qaz_py_filter_bridge"),
                    ).forEach { (key, label, tag) ->
                        val selected = categoryFilter == key
                        Surface(
                            onClick = { categoryFilter = key },
                            color = if (selected) QazCyan.copy(alpha = 0.22f) else QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag(tag),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Module Picker Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    filteredModules.forEach { mod ->
                        val isSelected = mod.name == activeSpec?.name
                        Surface(
                            onClick = {
                                selectedModuleName = mod.name
                                runOutput = ""
                            },
                            color = if (isSelected) QazEmerald.copy(alpha = 0.22f) else QazTerminalBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isSelected) QazEmerald else QazBorder),
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("qaz_py_mod_${mod.name}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = mod.name,
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Active Module Inspector & Live Runner
                activeSpec?.let { spec ->
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${spec.name}.py · modeled on ${spec.basedOn} (${spec.category.label})",
                                style = MaterialTheme.typography.labelMedium,
                                color = QazEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = spec.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "API: ${spec.functions.joinToString(", ")}",
                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = QazCyan),
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.background.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, QazBorder.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 140.dp),
                            ) {
                                Text(
                                    text = activeSource.ifBlank { "# ${spec.assetFile}" },
                                    style = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .verticalScroll(rememberScrollState()),
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
                                        val exec = PythonContainerEngine.executeRepl(spec.example, tier4)
                                        runOutput = buildString {
                                            appendLine(">>> ${spec.example}")
                                            if (exec.stdout.isNotBlank()) appendLine(exec.stdout.trimEnd())
                                            if (!exec.error.isNullOrBlank()) appendLine("[error] ${exec.error}")
                                        }.trimEnd()
                                    },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("qaz_py_run_example_btn"),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Run Module Example")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Run Example")
                                }

                                if (onLoadIntoEditor != null) {
                                    OutlinedButton(
                                        onClick = {
                                            val sampleScript = buildString {
                                                appendLine("# QAZ Methodology Python Demo: ${spec.name}")
                                                appendLine("import ${spec.name}")
                                                appendLine("result = ${spec.example}")
                                                appendLine("print(result)")
                                            }
                                            onLoadIntoEditor("${spec.name}_demo.py", sampleScript)
                                        },
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .testTag("qaz_py_load_ide_btn"),
                                    ) {
                                        Text("Load in IDE")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        selfTestResult = QazPythonModuleCatalog.runAllModuleSelfTests(context)
                                    },
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("qaz_py_run_selftest_btn"),
                                ) {
                                    Icon(Icons.Default.Verified, contentDescription = "Run All Python Module Self-Tests")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Self-Test All")
                                }
                            }

                            if (runOutput.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qaz_py_run_output_box"),
                                ) {
                                    Text(
                                        text = runOutput,
                                        style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, color = QazEmerald),
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }

                            selfTestResult?.let { res ->
                                Surface(
                                    color = if (res.allPassed) QazEmerald.copy(alpha = 0.14f) else QazCoral.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (res.allPassed) QazEmerald else QazCoral),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qaz_py_selftest_output_box"),
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Self-Test: ${res.passedChecks}/${res.totalChecks} PASSED · SHA-256 Verified",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (res.allPassed) QazEmerald else QazCoral,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        res.lines.take(6).forEach { line ->
                                            Text(
                                                text = line,
                                                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Tab 1: Qphase 00–50 & Step 50 Q Evolution (QE.00 Remaster + 1,000 Steps)
                Surface(
                    color = if (versionTruth.passed) QazEmerald.copy(alpha = 0.12f) else QazCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (versionTruth.passed) QazEmerald else QazCoral),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_qphase_version_truth_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Version Truth Integrity",
                            tint = if (versionTruth.passed) QazEmerald else QazCoral,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Version Truth: ${versionTruth.canonicalBetaLabel} · v${versionTruth.versionName} / vc${versionTruth.versionCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (versionTruth.passed) QazEmerald else QazCoral,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Qphase 00 COMPLETE (${QazPhaseMasterplanCatalog.QPHASE_00_ITEMS.size}/${QazPhaseMasterplanCatalog.QPHASE_00_ITEMS.size}) · Qphase 01–50: ${QazPhaseMasterplanCatalog.completedQphaseCount()}/${QazPhaseMasterplanCatalog.TOTAL_QPHASE_FEATURES}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Qphase 01-50 Checklist Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Qphase 01–50 Masterplan",
                        style = MaterialTheme.typography.labelLarge,
                        color = QazCyan,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedButton(
                        onClick = { showAllQphases = !showAllQphases },
                        modifier = Modifier
                            .sizeIn(minHeight = 48.dp)
                            .testTag("qaz_qphase_toggle_all_btn"),
                    ) {
                        Text(if (showAllQphases) "Show Active (${QazPhaseMasterplanCatalog.completedQphaseCount()})" else "Show All 50")
                    }
                }

                val phasesToShow = remember(showAllQphases) {
                    if (showAllQphases) QazPhaseMasterplanCatalog.QPHASE_01_TO_50
                    else QazPhaseMasterplanCatalog.QPHASE_01_TO_50.filter { it.completed }
                }
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .padding(8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        phasesToShow.forEach { entry ->
                            val mark = if (entry.completed) "[x]" else "[ ]"
                            Text(
                                text = "$mark ${entry.code} — ${entry.title}",
                                style = TextStyle(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = if (entry.completed) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }

                // Step 50 — Q Evolution Phase (QE.00 Remaster Gate + 1,000 Evolutionary Steps)
                Surface(
                    color = QazAmber.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qaz_q_evolution_hero_card"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Qphase 50 · Q Evolution Phase (QE.00 Remaster + 1,000 Steps)",
                            style = MaterialTheme.typography.labelLarge,
                            color = QazAmber,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Mandatory Rule: Execute Q Evolution 00 (Full-App Remaster) FIRST before applying QE.0001–QE.1000 updates. QE.1000 synthesizes the next-era roadmap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            QazPhaseMasterplanCatalog.Q_EVOLUTION_ERAS.forEach { era ->
                                val selected = era.eraIndex == selectedEvolutionEra
                                Surface(
                                    onClick = { selectedEvolutionEra = era.eraIndex },
                                    color = if (selected) QazAmber.copy(alpha = 0.25f) else QazTerminalBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (selected) QazAmber else QazBorder),
                                    modifier = Modifier
                                        .sizeIn(minHeight = 48.dp)
                                        .testTag("qaz_qevolution_era_${era.eraIndex}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = "Era ${era.eraIndex}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) QazAmber else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                        val activeEra = QazPhaseMasterplanCatalog.Q_EVOLUTION_ERAS
                            .firstOrNull { it.eraIndex == selectedEvolutionEra }
                            ?: QazPhaseMasterplanCatalog.Q_EVOLUTION_ERAS.first()
                        Text(
                            text = "Era ${activeEra.eraIndex} (QE.${activeEra.startStep.toString().padStart(4, '0')}–QE.${activeEra.endStep.toString().padStart(4, '0')}): ${activeEra.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = QazCyan,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = activeEra.focusSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Terminal CLI: `qaz-py ls` · `qaz-py test` · `qaz-phase status` · `qaz-evolution remaster`",
                            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = QazEmerald),
                        )
                    }
                }
            }
        }
    }
}
