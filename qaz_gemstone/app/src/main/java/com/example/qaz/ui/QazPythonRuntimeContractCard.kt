package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.contracts.QazPythonExecutionRequest
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.engines.AndroidQazPythonRuntimeProvider
import com.example.qaz.model.IsolationTier
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazTerminalBg

/**
 * Wave 14 (PY-02, PY-04) — Shared-Contract Python Runtime Capability Disclosure & Live Smoke Probe.
 *
 * Mirrors the desktop JVM provider view by reading [AndroidQazPythonRuntimeProvider.inspectCapabilities]
 * so Android and Desktop share one truthful runtime classification schema.
 */
@Composable
fun QazPythonRuntimeContractCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val provider = remember { AndroidQazPythonRuntimeProvider() }
    val caps = remember(provider) { provider.inspectCapabilities() }
    var smokeOutput by remember { mutableStateOf<String?>(null) }

    Surface(
        color = QazTerminalBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("python_runtime_contract_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "Shared Contract: ${caps.backendKind.label}",
                style = MaterialTheme.typography.labelLarge,
                color = if (caps.backendKind.isRealCPython) QazEmerald else QazAmber,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Version: ${caps.interpreterVersion} · ABI=${caps.abiTag}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = QazCyan,
            )
            Text(
                text = "isRealCPython=${caps.backendKind.isRealCPython} · pipWheels=${caps.supportsPipWheels} · nativeCExt=${caps.supportsNativeCExtensions}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = QazCoral,
            )
            caps.limitations.forEach { limit ->
                Text(
                    text = "• $limit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = {
                    val tier4 = IsolationPolicyGuard.resolveTierRoot(context, IsolationTier.TIER_4_PYTHON_STORAGE)
                    val res = provider.execute(
                        QazPythonExecutionRequest(
                            code = "import math, json\nprint(json.dumps({'sqrt144': int(math.sqrt(144)), 'subset': True}))",
                            workspacePath = tier4.absolutePath,
                            timeoutMs = 2_000L,
                        ),
                    )
                    smokeOutput = "exit=${res.exitCode} (${res.elapsedMs}ms, realCPython=${res.isRealCPython}): ${res.stdout.trim().ifBlank { res.stderr }}"
                },
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("python_runtime_contract_smoke_btn"),
            ) {
                Text("Run Shared-Contract Runtime Smoke Test", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
            }
            smokeOutput?.let { out ->
                Surface(
                    color = QazTerminalBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, QazBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("python_runtime_contract_smoke_output"),
                ) {
                    Text(
                        text = out,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = QazEmerald,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}
