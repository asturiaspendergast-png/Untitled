package com.example.qaz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.qaz.engines.QazEvolutionRemasterEngine
import com.example.qaz.engines.QazEvolutionRemasterReport
import com.example.qaz.modular.QazIconAtlasPackCoordinator
import com.example.qaz.viewmodel.QazEraTerminalDispatcher
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazSurface

enum class QazStudioEraTab(val id: String, val label: String, val subtitle: String) {
    RV2_PHASE_11("rv2_phase11", "Remaster P11", "RV2.11 Release Hardening"),
    RV2_PHASE_10("rv2_phase10", "Remaster P10", "RV2.10 QAZ Link & E2E Sync"),
    RV2_PHASE_9("rv2_phase9", "Remaster P9", "RV2.09 Developer Workbench"),
    RV2_PHASE_8("rv2_phase8", "Remaster P8", "RV2.08 Neural Cyberdeck UI"),
    RV2_PHASE_7("rv2_phase7", "Remaster P7", "RV2.07 Avatar Rig & Bake-Off"),
    RV2_PHASE_6("rv2_phase6", "Remaster P6", "RV2.06 AI Parity & REPL/Vim"),
    RV2_PHASE_5("rv2_phase5", "Remaster P5", "RV2.05 Vera Tree & Bridge"),
    RV2_PHASE_4("rv2_phase4", "Remaster P4", "RV2.04 CPython 3.12 Matrix"),
    RV2_PHASE_3("rv2_phase3", "Remaster P3", "RV2.03 Multi-OS PTY & Keymap"),
    RV2_PHASE_2("rv2_phase2", "Remaster P2", "RV2.02 Portable .qazproj"),
    RV2_PHASE_1("rv2_phase1", "Remaster P1", "RV2.01 KMP + Desktop Slice"),
    RV2_PHASE_0("rv2_phase0", "Remaster P0", "RV2.00 Phase 0 Complete"),
    QE_ERA_10("qe_era10", "QE Era 10", "QE.0901–1000 Complete"),
    QE_ERA_9("qe_era9", "QE Era 9", "QE.0801–0900 Complete"),
    QE_ERA_8("qe_era8", "QE Era 8", "QE.0701–0800 Complete"),
    QE_ERA_7("qe_era7", "QE Era 7", "QE.0601–0700 Complete"),
    QE_ERA_6("qe_era6", "QE Era 6", "QE.0501–0600 Complete"),
    QE_ERA_5("qe_era5", "QE Era 5", "QE.0401–0500 Complete"),
    QE_ERA_4("qe_era4", "QE Era 4", "QE.0301–0400 Complete"),
    QE_ERA_3("qe_era3", "QE Era 3", "QE.0201–0300 Complete"),
    QE_ERA_2("qe_era2", "QE Era 2", "QE.0101–0200 Complete"),
    QE_ERA_1("qe_era1", "QE Era 1", "QE.0001–0100 Complete"),
    ERA_III("era3", "Era III", "Atlas, Spaces & Creative"),
    ERA_IV("era4", "Era IV", "SecDev, A11y & Repair"),
    ERA_V("era5", "Era V", "Contracts, Bench & Pack"),
}

/**
 * Q Evolution 00 (QE.00): Consolidated Full-App Remaster Gate & On-Demand Era Studio Hub.
 *
 * Replaces 5 vertically stacked Settings studio cards with:
 *  1) Live QE.00 Full-App Remaster Gate controls (5/5 criteria audit, 4K Atlas LRU cache trim,
 *     and `qaz-workspace-snapshot-v1` baseline sealing).
 *  2) Segmented Era III / Era IV / Era V studio switcher rendering only the selected Era's
 *     studio cards on demand for lower scroll-frame composition cost and clearer visual hierarchy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionRemasterHubCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(QazStudioEraTab.QE_ERA_1) }
    var report by remember { mutableStateOf<QazEvolutionRemasterReport?>(null) }
    var cachedSpriteCount by remember { mutableStateOf(QazIconAtlasPackCoordinator.cachedSpriteCount()) }
    var statusBanner by remember {
        mutableStateOf("QE.00 Full-App Remaster Gate ready · Select an Era Studio below or run the 5-point audit.")
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe00_remaster_hub_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header + Live Gate Status Badge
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
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "QE.00 Full-App Remaster Gate",
                        tint = QazEmerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "QE.00 Full-App Remaster & Studio Hub",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "5/5 Remaster Gate · 4K Atlas Cache: $cachedSpriteCount sprites · On-demand Era III–V Studios",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val badgeText = when {
                    report == null -> "QE.00 READY"
                    report!!.qe0001Unlocked -> "5/5 UNLOCKED"
                    else -> "${report!!.passedCount}/${report!!.criteria.size} CHECK"
                }
                val badgeColor = when {
                    report == null -> QazCyan
                    report!!.qe0001Unlocked -> QazEmerald
                    else -> QazAmber
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Primary QE.00 Action Row (48dp touch targets)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val rep = QazEvolutionRemasterEngine.runFullRemasterAudit(
                            context = context,
                            extractedCliCommandCount = QazEraTerminalDispatcher.SUPPORTED_PRIMARY_COMMANDS.size,
                        )
                        report = rep
                        cachedSpriteCount = rep.cachedAtlasSprites
                        statusBanner = "QE.00 Audit: ${rep.passedCount}/${rep.criteria.size} PASSED · QE.0001 Unlocked=${rep.qe0001Unlocked} · sha=${rep.reportSha256.take(10)}…"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qe00_run_audit_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = QazEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = "Run QE.00 Full-App Remaster Audit",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Run QE.00 Audit")
                }

                OutlinedButton(
                    onClick = {
                        val trim = QazEvolutionRemasterEngine.trimRuntimeCachesAndCheckIdle(context)
                        cachedSpriteCount = trim.spritesRemainingAfter
                        statusBanner = "Trimmed 4K Atlas LRU (${trim.spritesClearedBefore} -> ${trim.spritesRemainingAfter} sprites) · ${trim.atlasEntriesVerified} verified · governor=${trim.thermalBudgetMode}"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qe00_trim_cache_button"),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = "Trim 4K Atlas LRU Cache",
                        tint = QazCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Trim Atlas Cache", color = QazCyan)
                }

                OutlinedButton(
                    onClick = {
                        val seal = QazEvolutionRemasterEngine.sealPreEvolutionSnapshot(context)
                        statusBanner = "Sealed ${seal.snapshotSchema} '${seal.snapshotName}' (sha=${seal.snapshotFingerprintSha256.take(10)}…)"
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qe00_seal_snapshot_button"),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = "Seal Pre-Evolution Workspace Snapshot v1",
                        tint = QazAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Seal Snapshot v1", color = QazAmber)
                }
            }

            // Live Status Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe00_status_banner"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }

            // Live 5-Criteria Checklist (shown once audit runs)
            report?.let { rep ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qe00_criteria_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rep.criteria.forEach { item ->
                        val tint = if (item.passed) QazEmerald else QazCoral
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = if (item.passed) "[PASS]" else "[FAIL]",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = tint,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.code} · ${item.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            // Consolidated Era Studio Switcher (renders only active Era on demand)
            Text(
                text = "Evolution & Era III–V Studio Switcher (On-Demand Composition)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = QazCyan,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QazStudioEraTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                text = tab.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe00_studio_tab_${tab.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            when (activeTab) {
                QazStudioEraTab.RV2_PHASE_11 -> {
                    QazRemasterV2Phase11StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_10 -> {
                    QazRemasterV2Phase10StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_9 -> {
                    QazRemasterV2Phase9StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_8 -> {
                    QazRemasterV2Phase8StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_7 -> {
                    QazRemasterV2Phase7StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_6 -> {
                    QazRemasterV2Phase6StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_5 -> {
                    QazRemasterV2Phase5StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_4 -> {
                    QazRemasterV2Phase4StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_3 -> {
                    QazRemasterV2Phase3StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_2 -> {
                    QazRemasterV2Phase2StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_1 -> {
                    QazRemasterV2Phase1StudioCard()
                }
                QazStudioEraTab.RV2_PHASE_0 -> {
                    QazRemasterV2Phase0StudioCard()
                }
                QazStudioEraTab.QE_ERA_10 -> {
                    QazEvolutionEra10HardeningStudioCard()
                }
                QazStudioEraTab.QE_ERA_9 -> {
                    QazEvolutionEra9CrossPlatformStudioCard()
                }
                QazStudioEraTab.QE_ERA_8 -> {
                    QazEvolutionEra8TelemetryA11yStudioCard()
                }
                QazStudioEraTab.QE_ERA_7 -> {
                    QazEvolutionEra7CreativeArcadeStudioCard()
                }
                QazStudioEraTab.QE_ERA_6 -> {
                    QazEvolutionEra6AtlasDesktopStudioCard()
                }
                QazStudioEraTab.QE_ERA_5 -> {
                    QazEvolutionEra5AiStudioCard()
                }
                QazStudioEraTab.QE_ERA_4 -> {
                    QazEvolutionEra4StorageStudioCard()
                }
                QazStudioEraTab.QE_ERA_3 -> {
                    QazEvolutionEra3TerminalWorkbenchCard()
                }
                QazStudioEraTab.QE_ERA_2 -> {
                    QazEvolutionEra2PythonStudioCard()
                }
                QazStudioEraTab.QE_ERA_1 -> {
                    QazEvolutionEra1FoundationsCard()
                }
                QazStudioEraTab.ERA_III -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        QazEra3AtlasAndDesktopStudioCard()
                        QazEra3CreativeStudiosCard()
                    }
                }
                QazStudioEraTab.ERA_IV -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        QazEra4ToolchainsAndSecurityCard()
                        QazEra4UxAndRecoveryCard()
                    }
                }
                QazStudioEraTab.ERA_V -> {
                    QazEra5CrossPlatformAndEvolutionCard()
                }
            }
        }
    }
}
