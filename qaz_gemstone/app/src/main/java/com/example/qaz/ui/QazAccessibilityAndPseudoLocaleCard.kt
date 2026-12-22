package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazAccessibilityAndPseudoLocaleEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazTerminalBg
import com.example.ui.theme.QazViolet

/**
 * Wave 13 (UX-03) — Interactive Accessibility, External Keyboard Chords, 1.9x Font-Scale Reflow,
 * and Pseudo-Localization Audit Card inside Settings.
 */
@Composable
fun QazAccessibilityAndPseudoLocaleCard(
    modifier: Modifier = Modifier,
) {
    val auditReport = remember { QazAccessibilityAndPseudoLocaleEngine.runAccessibilityAndLocaleAudit() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var sampleInput by rememberSaveable { mutableStateOf("Saved %s ({count} lines)") }
    val pseudoPreview = remember(sampleInput) {
        QazAccessibilityAndPseudoLocaleEngine.pseudoLocalize(sampleInput)
    }

    Surface(
        color = QazSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (auditReport.passed) QazCyan.copy(alpha = 0.6f) else QazAmber),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_a11y_pseudolocale_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AccessibilityNew,
                    contentDescription = null,
                    tint = QazCyan,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Accessibility, Keyboard & Pseudo-Locale Audit (UX-03)",
                        style = MaterialTheme.typography.titleSmall,
                        color = QazCyan,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${auditReport.passedCount}/${auditReport.totalCount} checks passed · >=${auditReport.minTouchTargetDp}dp targets · ${auditReport.supportedFontScaleRange}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (auditReport.passed) QazEmerald else QazAmber,
                    )
                }
            }

            OutlinedButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag("settings_a11y_expand_btn"),
            ) {
                Text(
                    text = if (expanded) "Hide Accessibility & Pseudo-Locale Tester" else "Inspect Checks & Test Pseudo-Localization",
                    color = QazCyan,
                )
            }

            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    auditReport.items.forEach { item ->
                        Surface(
                            color = QazTerminalBg,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (item.passed) QazEmerald.copy(alpha = 0.45f) else QazCoral),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "[${if (item.passed) "PASS" else "FAIL"}] ${item.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.passed) QazEmerald else QazCoral,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = item.evidence,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Text(
                        text = "Interactive Pseudo-Localization (~35% Expansion & Placeholder Guard):",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazViolet,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = sampleInput,
                        onValueChange = { sampleInput = it },
                        singleLine = true,
                        label = { Text("Sample UI String") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_pseudolocale_input"),
                    )
                    Surface(
                        color = QazTerminalBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_pseudolocale_preview"),
                    ) {
                        Text(
                            text = pseudoPreview.ifBlank { "(enter a string above to preview expansion)" },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = QazAmber,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }
    }
}
