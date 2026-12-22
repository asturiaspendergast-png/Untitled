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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VpnKey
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qaz.engines.QazAndroidApiCompatMatrixEngine
import com.example.qaz.engines.QazCrossPlatformParityMatrixEngine
import com.example.qaz.engines.QazDexChromeOsWindowingEngine
import com.example.qaz.engines.QazKmpDomainContractEngine
import com.example.qaz.engines.QazLinuxPosixPtyAdapterEngine
import com.example.qaz.engines.QazLinuxXdgPackagingEngine
import com.example.qaz.engines.QazSignedLocalConnectorEngine
import com.example.qaz.engines.QazWebPwaCompanionWorkspaceEngine
import com.example.qaz.engines.QazWin11ConPtyAdapterEngine
import com.example.qaz.engines.QazWin11PathAndPackagingEngine
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface

private enum class QazEra9SubPart(val id: String, val label: String) {
    PART_1("part1", "Part 1 · 0801–0850"),
    PART_2("part2", "Part 2 · 0851–0900"),
}

/**
 * Q Evolution Era 9 (QE.0801–QE.0900 — 100% Complete): Cross-Platform Desktop, Web Companion & Compatibility.
 *
 * Exposes all 10 interactive Era 9 Android API 26–36 compat, DeX/ChromeOS windowing, KMP domain contracts,
 * Windows 11 ConPTY & MSI packaging, Linux POSIX PTY & XDG/.deb/.rpm specs, Browser PWA read-only mirror,
 * signed local-connector pairing, and honest parity matrix audits with 48dp touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QazEvolutionEra9CrossPlatformStudioCard(
    modifier: Modifier = Modifier,
) {
    var activePart by remember { mutableStateOf(QazEra9SubPart.PART_1) }
    var consoleOutput by remember {
        mutableStateOf(
            "QE Era 9 100% complete (QE.0801–QE.0900 · 10/10 Cross-Platform, Desktop & PWA pillars) · Run any audit below.",
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qe_era9_crossplat_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = QazSurface.copy(alpha = 0.92f)),
        border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Outlined.DevicesOther,
                        contentDescription = "Q Evolution Era 9 Cross Platform Desktop and Web Companion Studio",
                        tint = QazAmber,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "QE Era 9 · Cross-Platform, Desktop & PWA (QE.0801–0900)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10/10 pillars complete · API 26–36, DeX/ChromeOS, KMP, Win11, Linux, PWA & Parity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = QazAmber.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, QazAmber.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "900/1000 QE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = QazAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazEra9SubPart.entries.forEach { part ->
                    val selected = activePart == part
                    FilterChip(
                        selected = selected,
                        onClick = { activePart = part },
                        label = { Text(part.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_subpart_${part.id}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = QazAmber.copy(alpha = 0.22f),
                            selectedLabelColor = QazAmber,
                        ),
                    )
                }
            }

            if (activePart == QazEra9SubPart.PART_1) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            val rep = QazAndroidApiCompatMatrixEngine.runAndroidCompatAudit()
                            consoleOutput = "QE.0801–0810 API 26–36: host=${rep.hostApiLevel} · tested=${rep.testedApiCount} · " +
                                "oems=${rep.oemCount} · api26Fallback=${rep.api26FallbackVerified} · api36Edge=${rep.api36EdgeToEdgeVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_apicompat_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneAndroid,
                            contentDescription = "Audit Android API 26 to 36 Multi OEM Compatibility",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("API 26–36")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazDexChromeOsWindowingEngine.runDexChromeOsAudit()
                            consoleOutput = "QE.0811–0820 DeX/ChromeOS: dex=${rep.dexWindowingVerified} · chromeOs=${rep.chromeOsWindowingVerified} · " +
                                "minClamp=${rep.minBoundsClampVerified} · pointerKeys=${rep.pointerAndKeyboardVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_dexcos_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DesktopWindows,
                            contentDescription = "Audit Samsung DeX and ChromeOS Windowing Acceptance",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("DeX & ChromeOS", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazKmpDomainContractEngine.runKmpContractAudit()
                            consoleOutput = "QE.0821–0830 KMP Contracts: targets=${rep.targetPlatformCount} · roundTrip=${rep.roundTripVerified} · " +
                                "forwardCompat=${rep.unknownFieldForwardCompatVerified} · majorBlock=${rep.majorMismatchRejected} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_kmpcore_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Hub,
                            contentDescription = "Audit Shared KMP Pure Domain Contracts",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("KMP Core", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazWin11ConPtyAdapterEngine.runWin11ConPtyAudit()
                            consoleOutput = "QE.0831–0840 Win11 ConPTY: size=${rep.clampedCols}x${rep.clampedRows} · crlf=${rep.crlfNormalizedVerified} · " +
                                "injectBlock=${rep.injectionBlockedVerified} · zeroUAC=${rep.zeroUacElevationVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_win11pty_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Terminal,
                            contentDescription = "Audit Windows 11 ConPTY Terminal Adapter",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Win11 ConPTY", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazWin11PathAndPackagingEngine.runWin11PkgAudit()
                            consoleOutput = "QE.0841–0850 Win11 Pkg: pathNorm=${rep.normalizedPathVerified} · uncBlock=${rep.uncAndDeviceBlocked} · " +
                                "dosBlock=${rep.reservedDosNameBlocked} · perUserMsi=${rep.perUserMsiManifestVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_win11pkg_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = "Audit Windows Path Safety UNC Guard and MSI Packaging",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Win11 MSI", color = QazCyan)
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
                            val rep = QazLinuxPosixPtyAdapterEngine.runLinuxPosixPtyAudit()
                            consoleOutput = "QE.0851–0860 Linux PTY: shellAllow=${rep.shellAllowlistVerified} · ldStripped=${rep.ldPreloadStrippedVerified} · " +
                                "winsize=${rep.winsizeClampedVerified} · signals=${rep.signalPolicyVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_linuxpty_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = QazAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = "Audit Linux POSIX PTY Adapter and Environment Sanitizer",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Linux PTY")
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazLinuxXdgPackagingEngine.runLinuxPkgAudit()
                            consoleOutput = "QE.0861–0870 Linux XDG/Pkg: xdgOk=${rep.xdgResolutionVerified} · poisonBlock=${rep.poisonedXdgRejected} · " +
                                "desktop=${rep.desktopEntryVerified} · debRpm=${rep.debAndRpmSpecsVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_linuxpkg_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Archive,
                            contentDescription = "Audit Linux XDG Paths Desktop Entry and DEB RPM Specs",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Linux DEB/RPM", color = QazCyan)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazWebPwaCompanionWorkspaceEngine.runWebPwaAudit()
                            consoleOutput = "QE.0871–0880 Web PWA: readOnly=${rep.readOnlyEnforcedVerified} · cap50Mb=${rep.quotaCapEnforcedVerified} · " +
                                "pruneWatermark=${rep.pruneWatermarkTriggered} · csp=${rep.manifestAndCspVerified} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_webpwa_button"),
                        border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = "Audit Browser PWA Read Only Workspace and Quota Storage",
                            tint = QazEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Web PWA", color = QazEmerald)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazSignedLocalConnectorEngine.runLocalConnectorAudit()
                            consoleOutput = "QE.0881–0890 Local Connector: loopbackOnly=${rep.loopbackOriginOnlyVerified} · hmacOk=${rep.validSignatureAccepted} · " +
                                "replayBlock=${rep.replayNonceBlocked} · expiryBlock=${rep.expiredTokenBlocked} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_localconn_button"),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VpnKey,
                            contentDescription = "Audit Signed Local Connector Pairing with Origin and Replay Defense",
                            tint = QazMagenta,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Local Pairing", color = QazMagenta)
                    }

                    OutlinedButton(
                        onClick = {
                            val rep = QazCrossPlatformParityMatrixEngine.runParityMatrixAudit()
                            consoleOutput = "QE.0891–0900 Parity Matrix: ${rep.capabilityCount}x${rep.platformCount} complete=${rep.matrixCompleteVerified} · " +
                                "pwaHonest=${rep.pwaHonestRestrictionsVerified} · failClosed=${rep.unknownCapabilityFailClosed} (${rep.durationMicros}us)"
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qe_era9_parity_button"),
                        border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = "Audit Honest Cross Platform Capability Negotiation and Parity Matrix",
                            tint = QazCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Parity Matrix", color = QazCyan)
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qe_era9_output_console"),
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
