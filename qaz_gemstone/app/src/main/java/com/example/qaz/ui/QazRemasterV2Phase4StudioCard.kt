package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazPythonBaselineCatalog
import com.example.qaz.contracts.QazPythonRuntimeMode
import com.example.qaz.engines.QazRemasterV2Phase4PythonEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

/**
 * QAZ GEMSTONE Remaster v2.0 — Phase 4 (`RV2.04`) Studio Card:
 * CPython 3.12 Baseline, Fail-Closed No-Silent-Fallback Router, 11-Package Scientific Matrix & Doctor.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazRemasterV2Phase4StudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var consoleOutput by remember {
        mutableStateOf(
            "RV2.04 CPython 3.12 Runtime & Scientific Package Matrix ready.\n" +
                "Verify strict no-silent-fallback enforcement, 11-package OS/ABI matrix, or Compatibility Doctor below."
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rv2_phase4_python_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Remaster v2.0 Phase 4 CPython 3.12 and Scientific Package Matrix",
                        tint = QazAmber,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "Remaster v2.0 — Phase 4 CPython 3.12",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "No-Silent-Fallback · 11-Package Matrix · LiteRT & WSL2 Truth",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.60f)),
                ) {
                    Text(
                        text = "RV2.04 P0",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazRemasterV2Phase4PythonEngine.runPhase4PythonAudit(context)
                        consoleOutput = QazRemasterV2Phase4PythonEngine.formatCliReport(
                            report = rep,
                            includeMatrix = false,
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase4_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazAmber,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run Remaster v2.0 Phase 4 CPython Audit",
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run Phase 4 Audit")
                }

                OutlinedButton(
                    onClick = {
                        consoleOutput = QazRemasterV2Phase4PythonEngine.formatPackageMatrix()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase4_matrix_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = "Inspect 11-Package Scientific Compatibility Matrix",
                        tint = QazCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Package Matrix", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val doctor = QazRemasterV2Phase4PythonEngine.runCompatibilityDoctor(context)
                        consoleOutput = QazRemasterV2Phase4PythonEngine.formatDoctorReport(doctor)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase4_doctor_button"),
                    border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HealthAndSafety,
                        contentDescription = "Run Python Compatibility Doctor",
                        tint = QazEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Compat Doctor", color = QazEmerald)
                }

                OutlinedButton(
                    onClick = {
                        val outcome = QazRemasterV2Phase4PythonEngine.executeWithStrictPolicy(
                            script = "import numpy as np; print(np.array([1,2,3]).mean())",
                            requestedMode = QazPythonRuntimeMode.CPYTHON_NATIVE_EMBEDDED,
                            storageRoot = context.cacheDir,
                        )
                        val toml = QazPythonBaselineCatalog.defaultPyproject("qaz-studio-py").renderToml()
                        consoleOutput = buildString {
                            appendLine("=== STRICT NO-SILENT-FALLBACK GUARD & PYPROJECT.TOML ===")
                            appendLine("Requested    : ${outcome.dispatch.requestedMode.displayLabel}")
                            appendLine("Selected     : ${outcome.dispatch.selectedMode.displayLabel}")
                            appendLine("FallbackBlk  : ${outcome.dispatch.silentFallbackBlocked}")
                            appendLine("Reason       : ${outcome.dispatch.reason}")
                            appendLine()
                            append(toml)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("rv2_phase4_guard_button"),
                    border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = "Test Fail-Closed No-Silent-Fallback Guard and pyproject.toml",
                        tint = QazMagenta,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Guard & TOML", color = QazMagenta)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .testTag("rv2_phase4_output_console"),
                )
            }
        }
    }
}
