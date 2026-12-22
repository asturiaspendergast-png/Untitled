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
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.qaz.engines.QazAdaptiveLayoutFormFactorEngine
import com.example.qaz.engines.QazAtlasDecodeBudgetEngine
import com.example.qaz.engines.QazBrandingProvenanceHygieneEngine
import com.example.qaz.engines.QazDesktopShellPresetEngine
import com.example.qaz.engines.QazModeInteractionBoundaryEngine
import com.example.qaz.engines.QazMotionBudgetStillnessEngine
import com.example.qaz.engines.QazNebulaGlassHarmonyEngine
import com.example.qaz.engines.QazOrthogonalMascotStateEngine
import com.example.qaz.engines.QazThemeStudioContrastPackEngine
import com.example.qaz.engines.QazVirtualDesktopTilingEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra6SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0501–0550"),
    PART_2("part2", "Part 2 · 0551–0600"),
}

/**
 * Q Evolution Era 6 (QE.0501–QE.0600 — 100% Complete): 4K Icon Atlas, Nebula Glass & Adaptive Desktop Shell.
 *
 * Exposes all 10 interactive Era 6 Atlas decode, orthogonal mascot state, Nebula Glass harmony,
 * mode boundaries, desktop presets, virtual spaces, Stage B zero-idle motion, Theme Studio contrast,
 * adaptive foldable/DeX layouts, and branding provenance checks with 48dp touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra6AtlasDesktopStudioCard(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var activePart by remember { mutableStateOf(QazEra6SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 6 100% complete (QE.0501–QE.0600 · 10/10 4K Atlas, Nebula Glass & Adaptive Desktop pillars) · Run any audit below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era6_atlas_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Outlined.GridView,
                        contentDescription = "Q Evolution Era 6 4K Icon Atlas and Desktop Studio",
                        tint = QazCyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 6 · 4K Atlas, Nebula Glass & Desktop (QE.0501–0600)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · 7-Sheet Atlas, Orthogonal Mascot, Nebula Glass, Spaces, 0Hz Motion & DeX",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "600/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra6SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazCyan.copy(alpha = 0.22f),
                            selectedLabelColor = QazCyan,
                        ),
                    )
                }
            }

            if (activePart == QazEra6SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazAtlasDecodeBudgetEngine.runAtlasDecodeAudit(context)
                            consoleOutput = "QE.0501–0510 4K Atlas: sheets=${rep.atlasCount}/7 · entries=${rep.totalEntryCount}/190 · " +
                                "labelFree=${rep.cropsExcludeLabelsVerified} · cacheTrim=${rep.cacheTrimVerified} · " +
                                "thermal=${rep.thermalBudgetMonotonic} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_atlasdec_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = "Audit 7-Sheet 4K Icon Atlas Decode and LRU Cache Budget",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("4K Atlas")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazOrthogonalMascotStateEngine.runOrthogonalStateAudit()
                            consoleOutput = "QE.0511–0520 Orthogonal State: moodKeepsStyle=${rep.moodPreservesStyleVerified} · " +
                                "styleKeepsMood=${rep.stylePreservesMoodVerified} · fxIdleBlock=${rep.combatFxBlockedOutsideArcade} · " +
                                "fxArcadeOk=${rep.combatFxAllowedInArcade} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_atlasstate_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Audit Orthogonal Mascot Style Mood Ship and FX State",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Mascot State", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazNebulaGlassHarmonyEngine.runNebulaGlassAudit()
                            consoleOutput = "QE.0521–0530 Nebula Glass: accent=${rep.nominalToken.dominantHex} · " +
                                "contrast=${"%.2f".format(rep.nominalToken.textContrastRatio)}:1 · AA=${rep.contrastAaVerified} · " +
                                "thermalBlur=${rep.thermalBlurScaledDown} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_nebula_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Audit Dynamic Palette Extraction and Nebula Glass Tint Harmony",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Nebula Glass", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazModeInteractionBoundaryEngine.runModeBoundaryAudit()
                            consoleOutput = "QE.0531–0540 Mode Boundary: singleTapSheen=${rep.singleTapSheenOnlyVerified} · " +
                                "doubleTapLaunch=${rep.doubleTapLaunchesVerified} · dragKillsInertia=${rep.dragOverridesInertiaVerified} · " +
                                "mobileIsolated=${rep.mobileBlocksFreeformLeakage} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_modebound_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TouchApp,
                            contentDescription = "Audit Mobile vs QAZ Desktop Mode Interaction Boundaries",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Mode Guard", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazDesktopShellPresetEngine.runDesktopShellAudit(context)
                            consoleOutput = "QE.0541–0550 Desktop Shell: presets=${rep.presetCount} · " +
                                "dockDedup=${rep.dockDeduplicationVerified} · folderCap=${rep.folderCapacityEnforced} · " +
                                "atomicSave=${rep.atomicPersistenceVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_deskshell_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dashboard,
                            contentDescription = "Audit Desktop Presets Workspace Bar and Folder Orbs",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Shell Presets", color = QazCyan)
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazVirtualDesktopTilingEngine.runVirtualDesktopAudit()
                            consoleOutput = "QE.0551–0560 Virtual Desktops: spaces=${rep.spaceCount} · " +
                                "nonOverlap=${rep.snapZonesNonOverlapping} · zOrder=${rep.zOrderPromotionVerified} · " +
                                "clamp=${rep.viewportClampingVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_vdesk_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewQuilt,
                            contentDescription = "Audit Multi-Workspace Virtual Desktops and Snap Tiling",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Virtual Spaces")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazMotionBudgetStillnessEngine.runMotionStillnessAudit()
                            consoleOutput = "QE.0561–0570 Motion Budget: stageA<=300ms=${rep.stageABoundedUnder300Ms} · " +
                                "stageB0Hz=${rep.stageBZeroIdleCpuVerified} · reducedMotion=${rep.reducedMotionInstantSettleVerified} · " +
                                "critical0Hz=${rep.thermalCriticalZeroIdleVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_motion_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Animation,
                            contentDescription = "Audit Stage A Entrance and Stage B Zero-Idle-CPU Stillness",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("0Hz Motion", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazThemeStudioContrastPackEngine.runThemeStudioAudit(context)
                            consoleOutput = "QE.0571–0580 Theme Studio: text=${"%.2f".format(rep.contrastAudit.textOnSurfaceRatio)}:1 · " +
                                "AAA=${rep.contrastAudit.wcagAaaTextPassed} · roundTrip=${rep.exportImportRoundTripVerified} · " +
                                "tamperBlock=${rep.tamperChecksumRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_themestudio_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ColorLens,
                            contentDescription = "Audit Theme Studio Contrast and Signed Custom Pack Import Export",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Theme Studio", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazAdaptiveLayoutFormFactorEngine.runAdaptiveLayoutAudit()
                            consoleOutput = "QE.0581–0590 Adaptive UI: compact=${rep.compactPlan.navChrome.label} · " +
                                "expanded=${rep.expandedPlan.paneLayout.label} · hinge=${rep.foldableHingeProtected} · " +
                                "font2xSafe=${rep.fontScale2xSafe} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_adaptive_button"),
                        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Devices,
                            contentDescription = "Audit Adaptive Compact Medium Expanded Foldable and DeX Layouts",
                            tint = QazAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Adaptive DeX", color = QazAmber)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazBrandingProvenanceHygieneEngine.runBrandingHygieneAudit(context)
                            consoleOutput = "QE.0591–0600 Brand Lint: title=\"${rep.appTitle}\" · " +
                                "playOk=${rep.appTitlePlayPolicyCompliant} · cleanCopy=${rep.cleanOriginalCopyPassed} · " +
                                "blockedCaught=${rep.blockedThirdPartyTermCaught} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era6_brandlint_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = "Audit Branding Provenance and Original QAZ Terminology Hygiene",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Brand Lint", color = QazCyan)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era6_output_console"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Text(
                    text = consoleOutput,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}
