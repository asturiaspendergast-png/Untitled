package com.example.qaz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import com.example.qaz.contracts.QazAvatarActivityState
import com.example.qaz.contracts.QazPersonaId
import com.example.qaz.engines.QazAnimePersonaTarget
import com.example.qaz.engines.QazAvatarVisualStore
import com.example.qaz.engines.VeraBishopAgentCoreEngine
import com.example.qaz.engines.VeraCoreState
import com.example.qaz.engines.VeraManaBudget
import com.example.qaz.engines.VeraSpellCastResult
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.QazSurfaceElevated
import com.example.ui.theme.QazTerminalBg

private enum class VeraCoreTab(val label: String) {
    TICK_LOOP("Tick Loop"),
    PIXEL_STAGE("Pixel Stage"),
    SEVEN_LAWS("7 Laws (L1–L7)"),
    MOBIUS("Möbius (L3)"),
    SPELLBOOK("Spellbook & Wards"),
    AVATAR_EYES("Eyes & Palette"),
    IDENTITY("Identity & Script"),
}

/**
 * Standalone Vera Bishop Companion Agent Core App (`DesktopRoute.VERA_BISHOP_CORE`).
 * Ported from `Vera-Bishop/vera_bishop` botanical tree architecture (`root`, `trunk`, `branches`, `veracodex`)
 * with live interactive Pixel Companion & 39-Bone Rig Stage and authentic Laws + Irish voice AI LLM Script export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VeraBishopCoreAppScreen(
    onBackToDesktop: () -> Unit,
    onApplyVeraLlmScript: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToDesktop)

    var activeTab by rememberSaveable { mutableStateOf(VeraCoreTab.TICK_LOOP) }
    var coreState by remember { mutableStateOf(VeraCoreState()) }
    var stimulusInput by rememberSaveable { mutableStateOf("Inspect workspace telemetry and verify math limb") }
    var acceptIntent by rememberSaveable { mutableStateOf(true) }

    // Live Pixel Companion Stage state driven directly by ticks, Möbius claims & spells
    var stagePersonaId by remember { mutableStateOf(QazPersonaId.VERA_BISHOP) }
    var stageActivityState by remember { mutableStateOf(QazAvatarActivityState.IDLE) }
    var stageReducedMotion by rememberSaveable { mutableStateOf(false) }
    var stageCaptionsEnabled by rememberSaveable { mutableStateOf(true) }
    var stageCaption by rememberSaveable {
        mutableStateOf("Dia duit! Vera Bishop's botanical core is online and listening on-device.")
    }

    // Möbius L3 state
    var mobiusClaim by rememberSaveable { mutableStateOf("Water freezes at 273.15 K at 1 atm") }
    var mobiusTraversals by rememberSaveable { mutableIntStateOf(2) }
    val mobiusResult = remember(mobiusClaim, mobiusTraversals) {
        VeraBishopAgentCoreEngine.verifyMobiusClaim(mobiusClaim, mobiusTraversals)
    }

    // VeraCodex Spellbook & Wards state
    var selectedSpellName by rememberSaveable { mutableStateOf(VeraBishopAgentCoreEngine.codexSpells.first().name) }
    var spellPayloadInput by rememberSaveable { mutableStateOf("Observed L4 verbatim record from local QAZ workspace.") }
    var grantSpellPermission by rememberSaveable { mutableStateOf(true) }
    var strictManaCap by rememberSaveable { mutableStateOf(false) }
    var lastSpellCast by remember { mutableStateOf<VeraSpellCastResult?>(null) }

    val context = LocalContext.current
    LaunchedEffect(Unit) { QazAvatarVisualStore.hydrateIfNeeded(context) }
    val avatarVisualState by QazAvatarVisualStore.state.collectAsState()
    val lawAudit = remember(coreState) { VeraBishopAgentCoreEngine.auditSevenLaws(coreState) }
    val veraScript = remember { VeraBishopAgentCoreEngine.buildVeraLlmSystemScript() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp)
            .testTag("vera_bishop_core_screen_root"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Individualized Vera Bishop Botanical Sanctuary Hero Header
        Surface(
            color = QazSurfaceElevated,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().testTag("vera_hero_banner"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.img_vera_bishop_sanctuary_1797457534971),
                    contentDescription = "Vera Bishop Botanical Sanctuary and Mobius Rings",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDE06100E), Color(0xA60B1917), Color(0xCE081214)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBackToDesktop,
                        modifier = Modifier.size(48.dp).testTag("vera_back_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Desktop", tint = QazCyan)
                    }
                    QazLiveAnimeEyeBadge(
                        cell = avatarVisualState.veraEye,
                        personaLabel = "Vera Bishop",
                        accentColor = QazEmerald,
                        animateBlink = avatarVisualState.blinkAnimationEnabled,
                        width = 62.dp,
                        height = 48.dp,
                        modifier = Modifier.testTag("vera_header_eye_badge"),
                        onClick = { activeTab = VeraCoreTab.AVATAR_EYES },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${VeraBishopAgentCoreEngine.NAME} Core",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${VeraBishopAgentCoreEngine.VOICE} Voice · ${VeraBishopAgentCoreEngine.MOTIF} · Ticks: ${coreState.tickCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazEmerald,
                        )
                    }
                    Button(
                        onClick = { onApplyVeraLlmScript("Vera Bishop Core", veraScript) },
                        colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = QazTerminalBg),
                        modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("vera_apply_llm_btn"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Use in AI LLM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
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
            VeraCoreTab.entries.forEach { tab ->
                val sel = tab == activeTab
                Surface(
                    color = if (sel) QazEmerald.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) QazEmerald else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .sizeIn(minHeight = 48.dp)
                        .clickable { activeTab = tab }
                        .testTag("vera_tab_${tab.name.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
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
                VeraCoreTab.TICK_LOOP -> {
                    // Live Companion Stage synchronized with Vera's Cognitive Loop
                    QazVeraPixelCompanionStage(
                        personaId = stagePersonaId,
                        activityState = stageActivityState,
                        captionTranscript = stageCaption,
                        reducedMotion = stageReducedMotion,
                        captionsEnabled = stageCaptionsEnabled,
                        showFullControls = false,
                        onSelectPersona = { next ->
                            stagePersonaId = next
                            stageCaption = if (next == QazPersonaId.VERA_BISHOP) {
                                "Vera Bishop speaking — botanical tree laws L1–L7 active."
                            } else {
                                "QAZ Companion linked — sharing 39-bone rig telemetry on-device."
                            }
                        },
                        onSelectActivityState = { stageActivityState = it },
                        onToggleReducedMotion = { stageReducedMotion = !stageReducedMotion },
                        onToggleCaptions = { stageCaptionsEnabled = !stageCaptionsEnabled },
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Botanical Tree Cognitive Loop (trunk/loop.py)", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)

                            // Quick Stimulus Presets (48dp touch targets)
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    "Telemetry Check" to "Inspect workspace telemetry and verify math limb",
                                    "Möbius Audit" to "Verify Möbius L3 symmetry on local Python module",
                                    "Boundary Probe" to "Test Law L2 executive refusal on unverified action",
                                    "Python Lab Sync" to "Audit offline CPython 3.12 packages and notebook state",
                                ).forEach { (chipLabel, presetPrompt) ->
                                    FilterChip(
                                        selected = stimulusInput == presetPrompt,
                                        onClick = {
                                            stimulusInput = presetPrompt
                                            stageActivityState = QazAvatarActivityState.LISTENING
                                            stageCaption = "Listening: \"$chipLabel\" queued for Tick #${coreState.tickCount + 1}."
                                        },
                                        label = { Text(chipLabel) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("vera_preset_${chipLabel.lowercase().replace(" ", "_")}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = QazEmerald.copy(alpha = 0.22f),
                                            selectedLabelColor = QazEmerald,
                                        ),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = stimulusInput,
                                onValueChange = { stimulusInput = it },
                                label = { Text("Percept stimulus") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("vera_stimulus_input"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Law L2: Accept Executive Intent", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = acceptIntent,
                                    onCheckedChange = { acceptIntent = it },
                                    modifier = Modifier.testTag("vera_l2_intent_switch"),
                                )
                            }
                            Button(
                                onClick = {
                                    val nextState = VeraBishopAgentCoreEngine.runTick(coreState, stimulusInput, acceptIntent)
                                    coreState = nextState
                                    val latest = nextState.tickHistory.lastOrNull()
                                    if (acceptIntent) {
                                        stageActivityState = QazAvatarActivityState.SPEAKING
                                        stageCaption = "Grand — Tick #${nextState.tickCount} committed (${latest?.commitJournalId ?: "WAL"}). ${latest?.actionTaken ?: "Intent executed safely."}"
                                    } else {
                                        stageActivityState = QazAvatarActivityState.ERROR
                                        stageCaption = "Hold on now — Law L2 refused intent on Tick #${nextState.tickCount}. Safe boundary held."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = QazTerminalBg),
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("vera_run_tick_btn"),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(4.dp))
                                Text("Execute Tick #${coreState.tickCount + 1}")
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth().testTag("vera_bridge_trace"),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Mood: ${coreState.activeMood} · Working Memory: ${coreState.workingMemory.size}/${coreState.workingMemoryCap} (Law L5)", style = MaterialTheme.typography.labelSmall, color = QazCyan)
                                    Text(coreState.lastBridgeTrace, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazEmerald)
                                }
                            }
                        }
                    }

                    coreState.tickHistory.reversed().forEach { rep ->
                        Surface(
                            color = QazSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (rep.intentAccepted) QazEmerald.copy(alpha = 0.5f) else QazAmber),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Tick #${rep.tickNumber} · WAL: ${rep.commitJournalId}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = QazCyan, fontWeight = FontWeight.Bold)
                                Text("5-Sense Trace (L1): ${rep.senseTrace.joinToString(" -> ")}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Appraisal: ${rep.appraisal}", style = MaterialTheme.typography.bodySmall)
                                Text("Action (L2): ${rep.actionTaken}", style = MaterialTheme.typography.bodySmall, color = if (rep.intentAccepted) QazEmerald else QazAmber, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                VeraCoreTab.PIXEL_STAGE -> {
                    QazVeraPixelCompanionStage(
                        personaId = stagePersonaId,
                        activityState = stageActivityState,
                        captionTranscript = stageCaption,
                        reducedMotion = stageReducedMotion,
                        captionsEnabled = stageCaptionsEnabled,
                        showFullControls = true,
                        onSelectPersona = { next ->
                            stagePersonaId = next
                            stageCaption = if (next == QazPersonaId.VERA_BISHOP) {
                                "Vera Bishop active on 39-bone rig v1.0.0 — ready for local guidance."
                            } else {
                                "QAZ Agent active on 39-bone rig v1.0.0 — offline-first mode verified."
                            }
                        },
                        onSelectActivityState = { next ->
                            stageActivityState = next
                            stageCaption = when (next) {
                                QazAvatarActivityState.IDLE -> "Idle breathing steady. Standing by on local deck."
                                QazAvatarActivityState.LISTENING -> "Listening carefully — ready for your next percept."
                                QazAvatarActivityState.THINKING -> "Thinking through Law L3 Möbius symmetry and local memory..."
                                QazAvatarActivityState.SPEAKING -> "Speaking with live viseme articulation (AA) — zero cloud round-trips."
                                QazAvatarActivityState.CELEBRATING -> "Brilliant! All seven botanical laws and wards verified green."
                                QazAvatarActivityState.ERROR -> "Safe fallback engaged — refusing unverified action cleanly."
                                else -> "State transitioned to ${next.label}."
                            }
                        },
                        onToggleReducedMotion = {
                            stageReducedMotion = !stageReducedMotion
                            stageCaption = if (stageReducedMotion) {
                                "Reduced Motion enabled — VFX preset locked to OFF with zero idle animation."
                            } else {
                                "Balanced VFX restored — subtle Möbius halo active."
                            }
                        },
                        onToggleCaptions = { stageCaptionsEnabled = !stageCaptionsEnabled },
                    )
                }

                VeraCoreTab.SEVEN_LAWS -> {
                    val passCount = lawAudit.count { it.passed }
                    Surface(
                        color = QazEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald),
                        modifier = Modifier.fillMaxWidth().testTag("vera_laws_summary"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = QazEmerald)
                            Text("Runtime Self-Audit: $passCount / ${lawAudit.size} Laws Passing", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                        }
                    }
                    lawAudit.forEach { law ->
                        Surface(
                            color = QazSurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (law.passed) QazEmerald.copy(alpha = 0.5f) else QazAmber),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${law.code} — Enforced Invariant", style = MaterialTheme.typography.labelMedium, color = QazCyan, fontWeight = FontWeight.Bold)
                                    Text(if (law.passed) "PASS" else "FAIL", style = MaterialTheme.typography.labelSmall, color = if (law.passed) QazEmerald else QazAmber, fontWeight = FontWeight.Bold)
                                }
                                Text(law.statement, style = MaterialTheme.typography.bodyMedium)
                                Text("Mechanism: ${law.enforcedBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                VeraCoreTab.MOBIUS -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Codex Möbius Dual-Pass Verifier (Law L3)", style = MaterialTheme.typography.titleSmall, color = QazMagenta, fontWeight = FontWeight.Bold)
                            Text(
                                text = "An odd number of traversals NEVER yields a verified claim. Select traversal count (1..4) to test orientation closure.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = mobiusClaim,
                                onValueChange = { mobiusClaim = it },
                                label = { Text("Claim to verify") },
                                modifier = Modifier.fillMaxWidth().testTag("vera_mobius_claim_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3, 4).forEach { count ->
                                    val sel = count == mobiusTraversals
                                    Surface(
                                        color = if (sel) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) QazMagenta else QazBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .sizeIn(minHeight = 44.dp)
                                            .clickable { mobiusTraversals = count }
                                            .testTag("vera_mobius_pass_$count"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("$count pass${if (count == 1) "" else "es"}", style = MaterialTheme.typography.labelMedium, color = if (sel) QazMagenta else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Surface(
                                color = QazTerminalBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (mobiusResult.verified) QazEmerald else QazAmber),
                                modifier = Modifier.fillMaxWidth().testTag("vera_mobius_result"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(
                                            imageVector = if (mobiusResult.verified) Icons.Default.CheckCircle else Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (mobiusResult.verified) QazEmerald else QazAmber,
                                        )
                                        Text(mobiusResult.verdict, style = MaterialTheme.typography.bodySmall, color = if (mobiusResult.verified) QazEmerald else QazAmber, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = "FWD=${mobiusResult.forwardHash} · REV=${mobiusResult.reverseHash}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = QazCyan,
                                    )
                                }
                            }
                        }
                    }
                }

                VeraCoreTab.SPELLBOOK -> {
                    val selectedSpell = VeraBishopAgentCoreEngine.codexSpells.firstOrNull { it.name == selectedSpellName }
                        ?: VeraBishopAgentCoreEngine.codexSpells.first()
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("vera_spellbook_panel"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("VeraCodex Spellbook & 3-Ward Gate", style = MaterialTheme.typography.titleSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Every registered spell passes PermissionWard, InputWard, and ManaWard preflight checks before running.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VeraBishopAgentCoreEngine.codexSpells.forEach { sp ->
                                    val sel = sp.name == selectedSpell.name
                                    Surface(
                                        color = if (sel) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) QazCyan else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 48.dp)
                                            .clickable { selectedSpellName = sp.name }
                                            .testTag("vera_spell_chip_${sp.name}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Text(sp.name, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = if (sel) QazCyan else MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Text(selectedSpell.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Permission: ${selectedSpell.permission} · Base Mana: ${selectedSpell.baseComputeUnits} CU / ${selectedSpell.baseStorageBytes} B / ${selectedSpell.baseTimeMs} ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = QazEmerald,
                            )
                            if (selectedSpell.requiredFields.isNotEmpty()) {
                                OutlinedTextField(
                                    value = spellPayloadInput,
                                    onValueChange = { spellPayloadInput = it },
                                    label = { Text("InputWard Payload (${selectedSpell.requiredFields.joinToString(", ")})") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("vera_spell_payload_input"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("PermissionWard: Grant ${selectedSpell.permission}", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = grantSpellPermission,
                                    onCheckedChange = { grantSpellPermission = it },
                                    modifier = Modifier.testTag("vera_perm_ward_switch"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("ManaWard: Strict 20 CU Budget (test cap)", style = MaterialTheme.typography.bodySmall)
                                Switch(
                                    checked = strictManaCap,
                                    onCheckedChange = { strictManaCap = it },
                                    modifier = Modifier.testTag("vera_mana_ward_switch"),
                                )
                            }
                            Button(
                                onClick = {
                                    val payload = selectedSpell.requiredFields.associateWith { field ->
                                        if (field == "target_id") "claim_b" else spellPayloadInput
                                    }
                                    val grants = if (grantSpellPermission) VeraBishopAgentCoreEngine.defaultCodexGrants else emptySet()
                                    val budget = if (strictManaCap) VeraManaBudget(maxComputeUnits = 20, maxStorageBytes = 512, maxTimeMs = 50) else VeraManaBudget()
                                    val castOutcome = VeraBishopAgentCoreEngine.castCodexSpell(
                                        spellName = selectedSpell.name,
                                        payload = payload,
                                        grants = grants,
                                        budget = budget,
                                        state = coreState,
                                    )
                                    lastSpellCast = castOutcome
                                    stageActivityState = if (castOutcome.ok) QazAvatarActivityState.CELEBRATING else QazAvatarActivityState.ERROR
                                    stageCaption = if (castOutcome.ok) {
                                        "Spell '${selectedSpell.name}' admitted cleanly (${castOutcome.estimate.computeUnits} CU)."
                                    } else {
                                        "Spell '${selectedSpell.name}' refused by ${castOutcome.blockedByWard} — wards intact."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = QazCyan, contentColor = QazTerminalBg),
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("vera_cast_spell_btn"),
                            ) {
                                Text("Cast ${selectedSpell.name}", fontWeight = FontWeight.Bold)
                            }
                            lastSpellCast?.let { res ->
                                Surface(
                                    color = QazTerminalBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (res.ok) QazEmerald else QazAmber),
                                    modifier = Modifier.fillMaxWidth().testTag("vera_spell_result"),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (res.ok) "ADMITTED · ${res.estimate.computeUnits} CU · ${res.estimate.storageBytes} B · ${res.estimate.timeMs} ms" else "REFUSED BY ${res.blockedByWard}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (res.ok) QazEmerald else QazAmber,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(res.summary, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                VeraCoreTab.AVATAR_EYES -> {
                    QazAvatarEyesAndPaletteStudioCard(
                        initialPersona = QazAnimePersonaTarget.VERA_BISHOP,
                    )
                }

                VeraCoreTab.IDENTITY -> {
                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Memory, contentDescription = null, tint = QazCyan)
                                Text("OCEAN Affect Profile & Core Values", style = MaterialTheme.typography.titleSmall, color = QazCyan, fontWeight = FontWeight.Bold)
                            }
                            coreState.oceanTraits.forEach { (trait, score) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(trait, style = MaterialTheme.typography.labelSmall)
                                        Text("${(score * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = QazEmerald)
                                    }
                                    LinearProgressIndicator(
                                        progress = { score },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = QazEmerald,
                                        trackColor = QazSurface,
                                    )
                                }
                            }
                            VeraBishopAgentCoreEngine.values.forEach { v ->
                                Text("• $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Surface(
                        color = QazSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().testTag("vera_script_preview"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Exportable Vera Bishop AI LLM System Script", style = MaterialTheme.typography.titleSmall, color = QazEmerald, fontWeight = FontWeight.Bold)
                            Text(veraScript, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = QazCyan)
                            Button(
                                onClick = { onApplyVeraLlmScript("Vera Bishop Core", veraScript) },
                                colors = ButtonDefaults.buttonColors(containerColor = QazEmerald, contentColor = QazTerminalBg),
                                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
                            ) {
                                Text("Apply Vera Bishop Script to QAZ Companion AI LLM")
                            }
                        }
                    }
                }
            }
        }
    }
}
