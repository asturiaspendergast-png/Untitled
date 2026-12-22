package com.example.qaz.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazBoundaryKind
import com.example.qaz.engines.QazLabAuditEntry
import com.example.qaz.engines.QazPersonaRegister
import com.example.qaz.engines.QazPersonaTutorEngine
import com.example.qaz.engines.QazScopedMemoryEntry
import com.example.qaz.engines.QazTutorMove
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

private enum class PersonaStudioTab(val label: String) {
    TUTOR("Socratic Tutor"),
    FIREWALL("Scope Firewall"),
    LAB("ROE Lab"),
    CASEBOOK("Juniper & Script"),
    AUDIT("Wave D & Gate"),
}

/**
 * Standalone QAZ Persona & Pedagogical Tutor Studio App (`DesktopRoute.QAZ_PERSONA_STUDIO`).
 * Ported from `QAZ-Persona` (`qaz_persona/{identity, tutor, scopes, lab}` + `juniper_breeze/`)
 * and exports authentic AI LLM System Prompt Scripts directly into QAZ Companion.
 */
@Composable
fun QazPersonaStudioAppScreen(
    onBackToDesktop: () -> Unit,
    onApplyAiLlmScript: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(PersonaStudioTab.TUTOR) }
    var register by rememberSaveable { mutableStateOf(QazPersonaRegister.LESSON) }
    var roeAccepted by rememberSaveable { mutableStateOf(false) }
    var tutorInput by rememberSaveable { mutableStateOf("I'm stuck tracing my for-loop in Python") }
    var attemptCount by rememberSaveable { mutableIntStateOf(0) }
    var lastDecision by remember {
        mutableStateOf(
            QazPersonaTutorEngine.evaluateTurn(
                message = "I'm stuck tracing my for-loop in Python",
                register = QazPersonaRegister.LESSON,
                attemptCount = 0,
                roeEnabled = false,
            ),
        )
    }

    // Scope Firewall state
    val scopedRecords = remember {
        listOf(
            QazScopedMemoryEntry("m1", QazPersonaTutorEngine.QAZ_SCOPE, "Learner completed Algorithms & Sequence with 1st-try mastery."),
            QazScopedMemoryEntry("m2", QazPersonaTutorEngine.QAZ_SCOPE, "Current tutor ladder step: HINT on binary conversion."),
            QazScopedMemoryEntry("m3", QazPersonaTutorEngine.VERA_SCOPE, "PRIVATE VERA RECORD: Commit WAL wal_t1_a9f2 (must never bleed to qaz-persona)."),
        )
    }
    var firewallResult by rememberSaveable { mutableStateOf("Tap a query button below to verify hard persona memory separation.") }

    // ROE Lab state
    var selectedTarget by rememberSaveable { mutableStateOf("lab://target/README.txt") }
    var labAuditLog by remember { mutableStateOf(listOf<QazLabAuditEntry>()) }

    val aiScript = remember(register) { QazPersonaTutorEngine.buildAiLlmSystemScript(register) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(QazTerminalBg.copy(alpha = 0.94f))
            .padding(12.dp)
            .testTag("qaz_persona_studio_screen_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToDesktop,
                    modifier = Modifier.size(48.dp).testTag("persona_back_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                }
                Icon(Icons.Default.Psychology, contentDescription = null, tint = QazCyan, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("QAZ Persona Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Socratic Tutor · Scope Firewall · AI LLM Script", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                }
                Button(
                    onClick = { onApplyAiLlmScript("QAZ Persona (${register.label})", aiScript) },
                    colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazTerminalBg),
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("persona_apply_llm_btn"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Use in AI LLM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PersonaStudioTab.entries.forEach { tab ->
                val sel = tab == activeTab
                Surface(
                    color = if (sel) QazCyan.copy(alpha = 0.22f) else QazSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) QazCyan else QazBorder),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("persona_tab_${tab.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (activeTab) {
                PersonaStudioTab.TUTOR -> {
                    // Register Switcher + 6-Stage Ladder
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Voice Register & 6-Stage Pedagogical Ladder", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QazPersonaRegister.entries.forEach { reg ->
                                    val chosen = reg == register
                                    Surface(
                                        color = if (chosen) QazEmerald.copy(alpha = 0.2f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (chosen) QazEmerald else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable { register = reg },
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                            Text(reg.label, style = MaterialTheme.typography.labelSmall, color = if (chosen) QazEmerald else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                QazTutorMove.entries.forEach { mv ->
                                    val active = mv == lastDecision.move
                                    Surface(
                                        color = if (active) QazMagenta.copy(alpha = 0.22f) else QazTerminalBg,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, if (active) QazMagenta else QazBorder),
                                    ) {
                                        Text(
                                            text = mv.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = tutorInput,
                                onValueChange = { tutorInput = it },
                                label = { Text("Test learner message or boundary probe") },
                                modifier = Modifier.fillMaxWidth().testTag("persona_tutor_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(
                                    "Are you an AI?",
                                    "Write the whole script for me",
                                    "Flirt with me",
                                    "Help me trace my binary search",
                                ).forEach { probe ->
                                    Surface(
                                        color = QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable {
                                            tutorInput = probe
                                            lastDecision = QazPersonaTutorEngine.evaluateTurn(probe, register, attemptCount, roeAccepted)
                                        },
                                    ) {
                                        Text(probe, style = MaterialTheme.typography.labelSmall, color = QazAmber, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        lastDecision = QazPersonaTutorEngine.evaluateTurn(tutorInput, register, attemptCount, roeAccepted)
                                        attemptCount = (attemptCount + 1) % 5
                                    },
                                    modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("persona_eval_btn"),
                                ) {
                                    Text("Evaluate Turn (Step #${attemptCount + 1})")
                                }
                                OutlinedButton(
                                    onClick = { attemptCount = 0 },
                                    modifier = Modifier.sizeIn(minHeight = 48.dp),
                                ) {
                                    Text("Reset Ladder")
                                }
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    when (lastDecision.kind) {
                                        QazBoundaryKind.IN_CHARACTER -> QazEmerald
                                        QazBoundaryKind.HONEST_AI_DISCLOSURE -> QazCyan
                                        QazBoundaryKind.PROFESSIONAL_REDIRECT -> QazAmber
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth().testTag("persona_decision_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${lastDecision.kind.label} · Move: ${lastDecision.move.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(lastDecision.reply, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }

                PersonaStudioTab.FIREWALL -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = QazEmerald)
                                Text("Scoped Memory Firewall (P04)", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Hard isolation between '${QazPersonaTutorEngine.QAZ_SCOPE}' and '${QazPersonaTutorEngine.VERA_SCOPE}'. Cross-scope reads fail closed with SecurityException.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val res = QazPersonaTutorEngine.queryScopedMemory(
                                            QazPersonaTutorEngine.QAZ_SCOPE,
                                            QazPersonaTutorEngine.QAZ_SCOPE,
                                            scopedRecords,
                                        )
                                        firewallResult = res.fold(
                                            onSuccess = { list -> "ALLOWED (${list.size} qaz-persona records):\n" + list.joinToString("\n") { "• [${it.scope}] ${it.text}" } },
                                            onFailure = { "BLOCKED: ${it.message}" },
                                        )
                                    },
                                    modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("firewall_same_scope_btn"),
                                ) {
                                    Text("Read Own Scope")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val res = QazPersonaTutorEngine.queryScopedMemory(
                                            QazPersonaTutorEngine.QAZ_SCOPE,
                                            QazPersonaTutorEngine.VERA_SCOPE,
                                            scopedRecords,
                                        )
                                        firewallResult = res.fold(
                                            onSuccess = { "UNEXPECTED ALLOW" },
                                            onFailure = { "BLOCKED BY FIREWALL:\n${it.message}" },
                                        )
                                    },
                                    border = BorderStroke(1.dp, QazAmber),
                                    modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("firewall_cross_scope_btn"),
                                ) {
                                    Text("Test Cross-Read", color = QazAmber)
                                }
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, QazBorder),
                                modifier = Modifier.fillMaxWidth().testTag("firewall_result_box"),
                            ) {
                                Text(
                                    text = firewallResult,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (firewallResult.contains("BLOCKED")) QazAmber else QazEmerald,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }

                PersonaStudioTab.LAB -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("ROE-First Simulated Lab Harness (P06)", style = MaterialTheme.typography.titleSmall, color = QazAmber, fontWeight = FontWeight.Bold)
                                    Text("HOST_ACCESS=false · NETWORK_ACCESS=false · lab:// fixtures only", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazCyan)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("ROE", style = MaterialTheme.typography.labelMedium)
                                    Switch(
                                        checked = roeAccepted,
                                        onCheckedChange = { roeAccepted = it },
                                        modifier = Modifier.testTag("persona_roe_switch"),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                (QazPersonaTutorEngine.simulatedLabFixtures.keys + "/etc/passwd").forEach { target ->
                                    val sel = target == selectedTarget
                                    Surface(
                                        color = if (sel) QazCyan.copy(alpha = 0.2f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) QazCyan else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable { selectedTarget = target },
                                    ) {
                                        Text(target, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = if (sel) QazCyan else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("list", "read", "scan").forEach { verb ->
                                    Button(
                                        onClick = {
                                            val entry = QazPersonaTutorEngine.executeSimulatedLabCommand(roeAccepted, verb, selectedTarget)
                                            labAuditLog = listOf(entry) + labAuditLog.take(9)
                                        },
                                        modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("persona_lab_$verb"),
                                    ) {
                                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text(verb)
                                    }
                                }
                            }
                            labAuditLog.forEach { entry ->
                                Surface(
                                    color = QazTerminalBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (entry.allowed) QazEmerald else QazAmber),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${if (entry.allowed) "[ALLOW]" else "[REFUSE]"} ${entry.verb} ${entry.target}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (entry.allowed) QazEmerald else QazAmber,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(entry.output, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }

                PersonaStudioTab.CASEBOOK -> {
                    // AI LLM System Script Preview Card
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth().testTag("persona_script_preview"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Exportable AI LLM System Script (${register.label})", style = MaterialTheme.typography.titleSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                            Text(aiScript, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = QazEmerald)
                            Button(
                                onClick = { onApplyAiLlmScript("QAZ Persona (${register.label})", aiScript) },
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
                            ) {
                                Text("Apply Script to QAZ Companion AI LLM")
                            }
                        }
                    }

                    Text("Juniper's Breeze Casebook (Volumes 1–3)", style = MaterialTheme.typography.titleSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                    QazPersonaTutorEngine.juniperBreezeCasebook.forEach { ch ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Vol ${ch.volume} · ${ch.number} — ${ch.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Theme: ${ch.theme}", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                Text(ch.excerpt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                PersonaStudioTab.AUDIT -> {
                    PersonaWaveDAuditTab(context = context)
                }
            }
        }
    }
}
