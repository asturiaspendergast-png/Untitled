package com.example.qaz.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.DesktopIconDensity
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalFontFamily
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.UiLayoutMode
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.QazAmber
import com.example.ui.theme.QazBorder
import com.example.ui.theme.QazCyan
import com.example.ui.theme.QazEmerald
import com.example.qaz.core.QazComplianceAndSbomCatalog
import com.example.qaz.core.QazSecurityAuditEntry
import com.example.qaz.motion.MotionDurationPreset
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.DeviceCapabilityProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.QazCoral
import com.example.ui.theme.QazMagenta
import com.example.ui.theme.QazSurface
import com.example.ui.theme.toComposeFontFamily

@Composable
fun AndroidShortcutsScreen(
    allApps: List<DesktopAppEntity>,
    onPinTemplate: (AndroidShortcutTemplate) -> Unit,
    onAddCustomShortcut: (String, String) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onLaunchTarget: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AndroidAppsPlacePanel(
            allApps = allApps,
            onPinTemplate = onPinTemplate,
            onAddCustomShortcut = onAddCustomShortcut,
            onRemoveShortcut = onRemoveShortcut,
            onLaunchTarget = onLaunchTarget,
            maxListHeight = 460.dp,
            showCustomBuilder = true,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

@Composable
fun SettingsScreen(
    preferences: QazUserPreferences,
    bridgeStatus: BridgeStatus,
    onSelectWallpaper: (String) -> Unit,
    onSetAudioEnabled: (Boolean) -> Unit,
    onSetAudioVolume: (Float) -> Unit,
    onSetFontSize: (Int) -> Unit,
    onSetManagedBridge: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onSetUiLayoutMode: (UiLayoutMode) -> Unit = {},
    onSetTierSelectionMode: (TierSelectionMode) -> Unit = {},
    onSetFreeformEnabled: (Boolean) -> Unit = {},
    onSetIconPackStyle: (IconPackStyle) -> Unit = {},
    onSetAudioPackTheme: (AudioPackTheme) -> Unit = {},
    onPreviewSoundEffect: (QazSoundEffect) -> Unit = {},
    onSetShowBootOnLaunch: (Boolean) -> Unit = {},
    onReplayBoot: () -> Unit = {},
    onSetShowLoginOnLaunch: (Boolean) -> Unit = {},
    onLockSession: () -> Unit = {},
    onSelectTerminalTheme: (TerminalColorTheme) -> Unit = {},
    onSelectTerminalThemeMode: (com.example.qaz.model.TerminalThemeMode) -> Unit = {},
    onSelectTerminalFontFamily: (TerminalFontFamily) -> Unit = {},
    onSetTerminalSessionLogging: (Boolean) -> Unit = {},
    onSelectIconDensity: (DesktopIconDensity) -> Unit = {},
    onSetCleanDesktopMode: (Boolean) -> Unit = {},
    onSetHideSubtitles: (Boolean) -> Unit = {},
    onResetDesktopLayout: () -> Unit = {},
    onSelectGlassMaterialPreset: (GlassMaterialPreset) -> Unit = {},
    onSelectGlassContrastMode: (GlassContrastMode) -> Unit = {},
    onOpenThemeStudio: () -> Unit = {},
    onSelectMotionPreset: (MotionDurationPreset) -> Unit = {},
    onSetReducedMotion: (Boolean) -> Unit = {},
    onReplayDesktopReveal: () -> Unit = {},
    onSetMotionInspectorEnabled: (Boolean) -> Unit = {},
    onSetRecordDroppedFrames: (Boolean) -> Unit = {},
    onSetQuietMode: (Boolean) -> Unit = {},
    onSetSilentBoot: (Boolean) -> Unit = {},
    onSetStartupChimeEnabled: (Boolean) -> Unit = {},
    onSetCompanionChirpEnabled: (Boolean) -> Unit = {},
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    deviceHasVibrator: Boolean = true,
    onStopSoundPreview: () -> Unit = {},
    onToggleSoundEventEnabled: (QazSoundEffect, Boolean) -> Unit = { _, _ -> },
    onToggleCompanionBubbleLock: (Boolean) -> Unit = {},
    onOpenScreensaverMode: () -> Unit = {},
    onShowEasterEggHint: (String) -> Unit = {},
    onSetDesktopIconSizeDp: (Int) -> Unit = {},
    onSetErrorReportingConsent: (Boolean) -> Unit = {},
    onExportDiagnosticsBundle: () -> Unit = {},
    onClearRecordedDiagnostics: () -> Unit = {},
    recordedDiagnosticCount: Int = 0,
    deviceCapability: DeviceCapabilityProfile = DeviceCapabilityProfile(),
    onSelectAdaptiveRenderPreset: (AdaptiveRenderPreset) -> Unit = {},
    onSetReduceTransparency: (Boolean) -> Unit = {},
    onSetOneHandedMode: (Boolean) -> Unit = {},
    onSetColorBlindSafeBadges: (Boolean) -> Unit = {},
    onSetTerminalLineSpacingExtraSp: (Int) -> Unit = {},
    onSetTerminalHighContrast: (Boolean) -> Unit = {},
    onSetReduceBackgroundTerminalPolling: (Boolean) -> Unit = {},
    onPickExternalWorkspaceSaf: () -> Unit = {},
    activeModelName: String? = null,
    securityAuditEntries: List<QazSecurityAuditEntry> = emptyList(),
    onSetOfflineOnlyMode: (Boolean) -> Unit = {},
    onDeleteSelectedModel: () -> Unit = {},
    onDeleteAllLocalAiData: () -> Unit = {},
    onExportEncryptedBackup: (String) -> Unit = {},
    onClearSecurityAuditTrail: () -> Unit = {},
    wirelessDebugAuth: com.example.qaz.core.WirelessDebugAuthorization = com.example.qaz.core.WirelessDebugAuthorization(),
    onAuthorizeWirelessRemoteDebug: (wifi: Boolean, bluetooth: Boolean, remoteTerminal: Boolean) -> Unit = { _, _, _ -> },
    onRevokeWirelessRemoteDebug: () -> Unit = {},
    onOpenWirelessSystemSettings: (String) -> Unit = {},
    onTriggerCrashRecoveryDrill: () -> Unit = {},
    onLaunchLiveHiddenGems: () -> Unit = {},
    onApplyWorkspaceSceneProfile: (com.example.qaz.companion.QazWorkspaceSceneProfile) -> Unit = {},
    shortcutTitles: List<String> = listOf(
        "Terminal",
        "DualFiles",
        "QAZ Companion",
        "SkullGems",
        "Vim IDE",
        "QAZ AI Foundry",
        "Messenger",
        "Linux Suite",
    ),
    onPlayOcarinaTone: (frequencyHz: Float, breathIntensity: Float) -> Unit = { _, _ -> },
    onOpenOcarinaStudio: () -> Unit = {},
    canUndoDesktopArrangement: Boolean = false,
    onApplySmartArrangement: () -> Unit = {},
    onUndoSmartArrangement: () -> Unit = {},
    activeMoodOverride: com.example.qaz.companion.QazMoodState? = null,
    onSelectMoodOverride: (com.example.qaz.companion.QazMoodState?) -> Unit = {},
    activePersonaPackId: String = com.example.qaz.companion.QazMoodIconRegistry.defaultFallbackPack().packId,
    onSelectPersonaPack: (String) -> Unit = {},
    onUpdateMultiPlatformConfig: (com.example.qaz.core.QazMultiPlatformConfig) -> Unit = {},
    onUpdateWin11Config: (com.example.qaz.core.Win11HostBridgeConfig) -> Unit = {},
    activeSceneProfile: com.example.qaz.companion.QazWorkspaceSceneProfile = com.example.qaz.companion.QazWorkspaceSceneProfile.ARCADE_NEBULA,
    totalOrbBounces: Int = 0,
    totalOcarinaNotes: Int = 0,
    totalRescuedPlanets: Int = 0,
    onSelectQazIconPack: (com.example.qaz.model.QazIconPackId) -> Unit = {},
    onSelectDesktopLayoutPreset: (com.example.qaz.model.QazDesktopLayoutPreset) -> Unit = {},
) {
    val activeLayoutMode = UiLayoutMode.entries
        .firstOrNull { it.name == preferences.uiLayoutMode }
        ?: UiLayoutMode.AUTO
    val activeTierMode = TierSelectionMode.entries
        .firstOrNull { it.name == preferences.tierSelectionMode }
        ?: TierSelectionMode.AUTO
    val activeIconPack = IconPackStyle.entries
        .firstOrNull { it.name == preferences.iconPackStyle }
        ?: IconPackStyle.VITA_HOLO
    val activeQazIconPack = com.example.qaz.model.QazIconPackId.fromIdOrDefault(preferences.qazIconPackId)
    val activeDesktopPreset = com.example.qaz.model.QazDesktopLayoutPreset.fromIdOrDefault(preferences.desktopLayoutPreset)
    val activeQazPackManifest = remember(activeQazIconPack) {
        com.example.qaz.model.QazIconPackRegistry.manifestFor(activeQazIconPack)
    }
    val activeQazPackValidation = remember(activeQazPackManifest) {
        com.example.qaz.model.QazIconPackRegistry.validateManifest(activeQazPackManifest)
    }
    val activeDensity = DesktopIconDensity.fromNameOrDefault(preferences.desktopIconDensity)
    val activeGlassPreset = GlassMaterialPreset.fromNameOrDefault(preferences.glassMaterialPreset)
    val activeContrastMode = GlassContrastMode.fromNameOrDefault(preferences.glassContrastMode)
    val activeAudioTheme = AudioPackTheme.fromNameOrDefault(preferences.audioPackTheme)
    val activeTerminalTheme = TerminalColorTheme.fromNameOrDefault(preferences.terminalColorTheme)
    val activeMotionPreset = MotionDurationPreset.fromNameOrDefault(preferences.motionDurationPreset)
    val disabledSoundNames = remember(preferences.disabledSoundEventsCsv) {
        preferences.disabledSoundEventsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("settings_lazy_column"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Phase 9A: About QAZ > Version History & Canonical Beta_Version 1.0 Audit
        item {
            SettingsAboutQazVersionHistoryCard()
        }

        // Qphase 11: Deterministic Workspace Profile Snapshots (Save, Diff & 1-Tap Restore)
        item {
            QazWorkspaceProfileSnapshotsCard(
                desktopLayoutPreset = activeDesktopPreset.id,
                iconPackId = activeQazIconPack.packId,
                sceneProfileId = activeSceneProfile.name,
                terminalThemeName = activeTerminalTheme.name,
                glassContrastMode = activeContrastMode.name,
                onApplyRestoredSnapshot = { snap ->
                    onSelectDesktopLayoutPreset(
                        com.example.qaz.model.QazDesktopLayoutPreset.fromIdOrDefault(snap.desktopLayoutPreset)
                    )
                    onSelectQazIconPack(
                        com.example.qaz.model.QazIconPackId.fromIdOrDefault(snap.iconPackId)
                    )
                    com.example.qaz.companion.QazWorkspaceSceneProfile.entries
                        .firstOrNull { it.name.equals(snap.sceneProfileId, ignoreCase = true) }
                        ?.let { onApplyWorkspaceSceneProfile(it) }
                    onSelectTerminalTheme(TerminalColorTheme.fromNameOrDefault(snap.terminalThemeName))
                    onSelectGlassContrastMode(GlassContrastMode.fromNameOrDefault(snap.glassContrastMode))
                },
            )
        }

        // Q Evolution 00 (QE.00): Consolidated Full-App Remaster Gate & On-Demand Era III–V Studio Hub
        item {
            QazEvolutionRemasterHubCard()
        }

        // Windows 11 Support: Snap Layouts (Win+Z), Fluent Mica Taskbar, WSL2 Path Translator & WinGet AI Bridge
        item {
            SettingsWindows11SupportCard(
                onConfigChanged = onUpdateWin11Config,
            )
        }

        // Multi-Platform Support: Android, ChromeOS/DeX, Windows 11, Linux X11, macOS & Web/PWA Matrix
        item {
            SettingsMultiPlatformSupportCard(
                onConfigChanged = onUpdateMultiPlatformConfig,
            )
        }

        // Phase 9B–9E: Hidden GEMS Mode, Mood Icon Packs, Companion Orb Physics & Bubble Ocarina
        item {
            SettingsPhase9BetaFeatureHubCard(
                shortcutTitles = shortcutTitles,
                reducedMotionEnabled = preferences.reducedMotionEnabled,
                audioEnabled = preferences.audioEnabled,
                onLaunchLiveHiddenGems = onLaunchLiveHiddenGems,
                onApplySceneProfile = onApplyWorkspaceSceneProfile,
                onPlayOcarinaTone = onPlayOcarinaTone,
                onOpenOcarinaStudio = onOpenOcarinaStudio,
                canUndoDesktopArrangement = canUndoDesktopArrangement,
                onApplySmartArrangement = onApplySmartArrangement,
                onUndoSmartArrangement = onUndoSmartArrangement,
                activeMood = activeMoodOverride,
                onSelectMood = onSelectMoodOverride,
                activePersonaPackId = activePersonaPackId,
                onSelectPersonaPack = onSelectPersonaPack,
                activeSceneProfile = activeSceneProfile,
                totalOrbBounces = totalOrbBounces,
                totalOcarinaNotes = totalOcarinaNotes,
                totalRescuedPlanets = totalRescuedPlanets,
            )
        }

        // Phase 09: Performance, Device Adaptation & Accessibility Controls
        item {
            SettingsPhase9AdaptationCard(
                preferences = preferences,
                capability = deviceCapability,
                onSelectAdaptiveRenderPreset = onSelectAdaptiveRenderPreset,
                onSetReduceTransparency = onSetReduceTransparency,
                onSetOneHandedMode = onSetOneHandedMode,
                onSetColorBlindSafeBadges = onSetColorBlindSafeBadges,
                onSetTerminalLineSpacingExtraSp = onSetTerminalLineSpacingExtraSp,
                onSetTerminalHighContrast = onSetTerminalHighContrast,
                onSetReduceBackgroundTerminalPolling = onSetReduceBackgroundTerminalPolling,
                onSelectGlassContrastMode = onSelectGlassContrastMode,
                onPickExternalWorkspaceSaf = onPickExternalWorkspaceSaf,
            )
        }

        item {
            SettingsPhase9TerminalAndAuditCard(
                preferences = preferences,
                capability = deviceCapability,
                onSetTerminalLineSpacingExtraSp = onSetTerminalLineSpacingExtraSp,
                onSetTerminalHighContrast = onSetTerminalHighContrast,
                onSetReduceBackgroundTerminalPolling = onSetReduceBackgroundTerminalPolling,
                onPickExternalWorkspaceSaf = onPickExternalWorkspaceSaf,
            )
        }

        // Phase 10: Security, Offline-Only Mode, Encrypted Backup & Local AI Data Controls
        item {
            SettingsPhase10SecurityControlsCard(
                preferences = preferences,
                activeModelName = activeModelName,
                onSetOfflineOnlyMode = onSetOfflineOnlyMode,
                onDeleteSelectedModel = onDeleteSelectedModel,
                onDeleteAllLocalAiData = onDeleteAllLocalAiData,
                onExportEncryptedBackup = onExportEncryptedBackup,
                onExportSupportBundleWithNotice = onExportDiagnosticsBundle,
                wirelessDebugAuth = wirelessDebugAuth,
                onAuthorizeWirelessRemoteDebug = onAuthorizeWirelessRemoteDebug,
                onRevokeWirelessRemoteDebug = onRevokeWirelessRemoteDebug,
                onOpenWirelessSystemSettings = onOpenWirelessSystemSettings,
                onTriggerCrashRecoveryDrill = onTriggerCrashRecoveryDrill,
            )
        }

        // Phase 10: Privacy Inventory, Offline Matrix, Audit Trail, Known Issues, Recovery & Release Manifest
        item {
            SettingsPhase10TrustCenterCard(
                auditEntries = securityAuditEntries,
                onClearAuditTrail = onClearSecurityAuditTrail,
            )
        }

        // Adaptive Shell Mode, Freeform Windows & Auto/User-Choice Protection
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Shell Mode, Freeform & Tier Protection", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Text(
                        text = "Auto switches to Android UI in portrait and Linux Desktop in landscape, or pin your preferred shell.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UiLayoutMode.entries.forEach { mode ->
                            val selected = mode == activeLayoutMode
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetUiLayoutMode(mode) }
                                    .testTag("settings_layout_${mode.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Freeform Multi-Window Overlays", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Open icons as independent draggable & resizable window overlays", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.freeformModeEnabled,
                            onCheckedChange = onSetFreeformEnabled,
                            modifier = Modifier.testTag("settings_freeform_switch"),
                        )
                    }

                    Text("4-Tier Protective Selection", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TierSelectionMode.entries.forEach { mode ->
                            val selected = mode == activeTierMode
                            Surface(
                                color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetTierSelectionMode(mode) }
                                    .testTag("settings_tier_mode_${mode.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // QAZ Icon Packs, Desktop Presets, Nebula Glass & StitchReaper OS Boot Screen
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_icon_packs_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("QAZ Icon Packs & Visual Identity", style = MaterialTheme.typography.titleMedium, color = QazMagenta)
                        Surface(
                            color = (if (activeQazPackValidation.isValid) QazEmerald else QazCoral).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (activeQazPackValidation.isValid) QazEmerald else QazCoral),
                            modifier = Modifier.testTag("settings_qaz_icon_pack_validation_badge"),
                        ) {
                            Text(
                                text = "${activeQazPackManifest.roleBindings.size} roles · ${activeQazPackManifest.baseResolutionDp}dp",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = if (activeQazPackValidation.isValid) QazEmerald else QazCoral,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = "Active Pack: ${activeQazIconPack.title} — ${activeQazIconPack.description}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_qaz_icon_pack_active_label"),
                    )

                    // 4 Built-in Original QAZ Icon Packs
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.example.qaz.model.QazIconPackId.entries.chunked(2).forEach { rowPacks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowPacks.forEach { pack ->
                                    val selected = pack == activeQazIconPack
                                    val accent = Color(pack.primaryStrokeHex)
                                    Surface(
                                        onClick = { onSelectQazIconPack(pack) },
                                        color = if (selected) accent.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else QazBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .sizeIn(minHeight = 56.dp)
                                            .testTag("settings_qaz_icon_pack_${pack.packId}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            QazSemanticPackIconBadge(
                                                semanticIconId = if (pack == com.example.qaz.model.QazIconPackId.RESCUE_UTILITY) "rescue" else "qaz_companion",
                                                iconPack = pack,
                                                label = pack.title,
                                                badgeSize = 36.dp,
                                                reducedGloss = preferences.reduceTransparency,
                                                highContrast = preferences.colorBlindSafeBadges,
                                                showLabel = false,
                                                testTag = "settings_qaz_pack_thumb_${pack.packId}",
                                                onClick = { onSelectQazIconPack(pack) },
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pack.title.removeSuffix(" Pack"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = if (selected) "ACTIVE" else if (pack.isHighContrastDefault) "High Contrast" else "Dimensional",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live Sample Icon Strip for active QAZ Icon Pack
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_qaz_icon_pack_preview_strip"),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Live Icon Pack Preview (${activeQazIconPack.title})",
                                style = MaterialTheme.typography.labelSmall,
                                color = QazCyan,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    "terminal" to "Terminal",
                                    "files" to "DualFiles",
                                    "ai_lab" to "AI Foundry",
                                    "games" to "Hidden GEMS",
                                    "settings" to "Settings",
                                    "rescue" to "Rescue",
                                    "qaz_companion" to "QAZ Mascot",
                                ).forEach { (roleId, title) ->
                                    QazSemanticPackIconBadge(
                                        semanticIconId = roleId,
                                        iconPack = activeQazIconPack,
                                        label = title,
                                        badgeSize = 44.dp,
                                        reducedGloss = preferences.reduceTransparency,
                                        highContrast = preferences.colorBlindSafeBadges,
                                        showLabel = true,
                                        testTag = "settings_pack_preview_$roleId",
                                        onClick = { onSelectQazIconPack(activeQazIconPack) },
                                    )
                                }
                            }
                        }
                    }

                    // Quick 4K Atlas Mascot Style (Atlas 05) & Bubble Ship (Atlas 06) Selector
                    val settingsCtx = LocalContext.current
                    LaunchedEffect(Unit) {
                        com.example.qaz.modular.QazIconAtlasPackCoordinator.syncPersistedAppearanceAndMood(settingsCtx)
                    }
                    val atlasAppearance by com.example.qaz.modular.QazIconAtlasPackCoordinator.liveAppearanceAndMoodState.collectAsState()
                    val quickCatalog = remember {
                        runCatching {
                            com.example.qaz.modular.QazIconAtlasPackCoordinator.getOrLoadAtlasCatalog(settingsCtx).second
                        }.getOrDefault(emptyList())
                    }
                    val quickStyles = remember(quickCatalog) {
                        quickCatalog.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.MASCOT_STYLE_APPEARANCE }
                    }
                    val quickShips = remember(quickCatalog) {
                        quickCatalog.filter { it.family == com.example.qaz.modular.QazAtlasAssetFamily.BUBBLE_SHIP_TRANSFORMATION }
                    }
                    val currentStyleEntry = remember(quickStyles, atlasAppearance.selectedMascotStyleAssetId) {
                        quickStyles.firstOrNull { it.assetId == atlasAppearance.selectedMascotStyleAssetId } ?: quickStyles.firstOrNull()
                    }
                    val currentShipEntry = remember(quickShips, atlasAppearance.selectedBubbleShipAssetId) {
                        quickShips.firstOrNull { it.assetId == atlasAppearance.selectedBubbleShipAssetId } ?: quickShips.firstOrNull()
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_quick_atlas_style_and_ship_box"),
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                QazAtlasCroppedSpriteAvatar(
                                    entry = currentStyleEntry,
                                    borderColor = QazMagenta,
                                    size = 44.dp,
                                    testTagId = "settings_quick_selected_style_sprite",
                                )
                                QazAtlasCroppedSpriteAvatar(
                                    entry = currentShipEntry,
                                    borderColor = QazAmber,
                                    size = 44.dp,
                                    testTagId = "settings_quick_selected_ship_sprite",
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Mascot Style: ${atlasAppearance.selectedMascotStyleName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QazMagenta,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Bubble Ship: ${atlasAppearance.selectedBubbleShipName} · Mood: ${atlasAppearance.activeMoodExpressionName}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = QazAmber,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                quickStyles.forEach { style ->
                                    val selected = style.assetId == atlasAppearance.selectedMascotStyleAssetId
                                    Surface(
                                        onClick = {
                                            com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalMascotStyle(
                                                context = settingsCtx,
                                                styleAssetId = style.assetId,
                                                styleName = style.displayName,
                                            )
                                        },
                                        color = if (selected) QazMagenta.copy(alpha = 0.22f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 36.dp)
                                            .testTag("settings_quick_style_${style.index}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                            Text(
                                                text = style.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                quickShips.forEach { ship ->
                                    val selected = ship.assetId == atlasAppearance.selectedBubbleShipAssetId
                                    Surface(
                                        onClick = {
                                            com.example.qaz.modular.QazIconAtlasPackCoordinator.setGlobalBubbleShipForm(
                                                context = settingsCtx,
                                                shipAssetId = ship.assetId,
                                                shipName = ship.displayName,
                                            )
                                        },
                                        color = if (selected) QazAmber.copy(alpha = 0.22f) else QazSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) QazAmber else QazBorder),
                                        modifier = Modifier
                                            .sizeIn(minHeight = 36.dp)
                                            .testTag("settings_quick_ship_${ship.index}"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                            Text(
                                                text = ship.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) QazAmber else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Desktop Presets, Home Coin Style, Nebula Glass & StitchReaper OS Boot Screen
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_layout_and_boot_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Desktop Layout Preset & Nebula Glass", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        com.example.qaz.model.QazDesktopLayoutPreset.entries.forEach { preset ->
                            val selected = preset == activeDesktopPreset
                            Surface(
                                onClick = { onSelectDesktopLayoutPreset(preset) },
                                color = if (selected) QazCyan.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_layout_preset_${preset.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Text("Home Coin Shell Style", style = MaterialTheme.typography.labelMedium, color = QazMagenta)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconPackStyle.entries.forEach { pack ->
                            val selected = pack == activeIconPack
                            Surface(
                                onClick = { onSetIconPackStyle(pack) },
                                color = if (selected) QazMagenta.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_icon_pack_${pack.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = pack.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Text("Nebula Glass Material Preset", style = MaterialTheme.typography.labelMedium, color = QazCyan)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GlassMaterialPreset.entries.forEach { preset ->
                            val selected = preset == activeGlassPreset
                            Surface(
                                onClick = { onSelectGlassMaterialPreset(preset) },
                                color = if (selected) Color(preset.primaryHex).copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) Color(preset.primaryHex) else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_glass_preset_${preset.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color(preset.primaryHex) else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Text("Accessibility & Contrast Treatment", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GlassContrastMode.entries.forEach { mode ->
                            val selected = mode == activeContrastMode
                            Surface(
                                onClick = { onSelectGlassContrastMode(mode) },
                                color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_glass_contrast_${mode.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Nebula Glass Studio & StitchReaper OS Optical Boot Controls (dedicated compact card)
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_theme_studio_and_boot_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenThemeStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_open_theme_studio_btn"),
                    ) {
                        Text("Open Nebula Glass Studio & Crop Preview", color = QazCyan)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show StitchReaper OS Optical Boot", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Rotating gemstone refraction + offset crest metallic shimmer", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.showBootOnLaunch,
                            onCheckedChange = onSetShowBootOnLaunch,
                            modifier = Modifier.testTag("settings_boot_switch"),
                        )
                    }

                    Button(
                        onClick = onReplayBoot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_replay_boot_btn"),
                    ) {
                        Text("Replay StitchReaper OS Optical Boot")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Cyberdeck Session Login", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Display operator handle, shell & tier selector after boot", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.showLoginOnLaunch,
                            onCheckedChange = onSetShowLoginOnLaunch,
                            modifier = Modifier.testTag("settings_login_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = onLockSession,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_lock_session_btn"),
                    ) {
                        Text("Lock Session (Open Cyberdeck Login)", color = QazAmber)
                    }
                }
            }
        }

        // Qphase 00-50, Step 50 Q Evolution (QE.00-1000) & QAZ Python Modules Studio
        item {
            QazPythonAndPhaseStudioPanel(initialTab = 1)
        }

        // Vita Folder-Bubble Density, Clean Mode & Reset Layout
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Desktop Organization & Bubble Density", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DesktopIconDensity.entries.forEach { density ->
                            val selected = density == activeDensity
                            Surface(
                                color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectIconDensity(density) }
                                    .testTag("settings_density_${density.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = density.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Coin & Bubble Scale (${preferences.desktopIconSizeDp}dp · >= 48dp touch minimum)",
                        style = MaterialTheme.typography.labelMedium,
                        color = QazCyan,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(48 to "Compact 48dp", 60 to "Standard 60dp", 72 to "Large 72dp").forEach { (dpVal, label) ->
                            val selected = preferences.desktopIconSizeDp == dpVal
                            Surface(
                                color = if (selected) QazCyan.copy(alpha = 0.20f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetDesktopIconSizeDp(dpVal) }
                                    .testTag("settings_icon_size_$dpVal"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clean Desktop Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Hide search bar, guides, subtitles, and recents for minimal wallpaper view", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.cleanDesktopMode,
                            onCheckedChange = onSetCleanDesktopMode,
                            modifier = Modifier.testTag("settings_clean_desktop_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Icon Subtitles", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Keep TalkBack descriptions active while showing titles only", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.hideDesktopSubtitles,
                            onCheckedChange = onSetHideSubtitles,
                            modifier = Modifier.testTag("settings_hide_subtitles_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = onResetDesktopLayout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_reset_layout_btn"),
                    ) {
                        Text("Reset QAZ Orb Folder Layout (Preserves User Shortcuts)", color = QazCyan)
                    }
                }
            }
        }

        // 4 Desktop Wallpapers Picker
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Desktop Wallpaper (Focal-Point Aspect Crop)", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WallpaperOptionCard(
                            title = "Midnight Signal (Full HD 1920×1080)",
                            drawableRes = R.drawable.qaz_wallpaper_midnight,
                            selected = preferences.wallpaperFamily !in setOf("classic", "neon_fuji", "neon_cat", "neon_district"),
                            testTag = "settings_wallpaper_midnight",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectWallpaper("midnight") },
                        )
                        WallpaperOptionCard(
                            title = "Classic Neon (Full HD 1920×1080)",
                            drawableRes = R.drawable.qaz_wallpaper_classic,
                            selected = preferences.wallpaperFamily == "classic",
                            testTag = "settings_wallpaper_classic",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectWallpaper("classic") },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WallpaperOptionCard(
                            title = "Neon District Fuji (HD 1279×720)",
                            drawableRes = R.drawable.qaz_wallpaper_neon_fuji,
                            selected = preferences.wallpaperFamily == "neon_fuji",
                            testTag = "settings_wallpaper_neon_fuji",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectWallpaper("neon_fuji") },
                        )
                        WallpaperOptionCard(
                            title = "QAZ & Companion Cat (HD 1279×720)",
                            drawableRes = R.drawable.qaz_wallpaper_neon_cat,
                            selected = preferences.wallpaperFamily == "neon_cat",
                            testTag = "settings_wallpaper_neon_cat",
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectWallpaper("neon_cat") },
                        )
                    }
                    WallpaperOptionCard(
                        title = "Neon District Remaster (Full HD)",
                        drawableRes = R.drawable.img_neon_district_remaster_1797381375840,
                        selected = preferences.wallpaperFamily == "neon_district",
                        testTag = "settings_wallpaper_neon_district",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelectWallpaper("neon_district") },
                    )
                }
            }
        }

        // Phase 04: Two-Stage Bubble Motion, Reduced Motion & Diagnostics Overlay
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazMagenta.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bubble Motion & Inspector (Phase 04)", style = MaterialTheme.typography.titleMedium, color = QazMagenta)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MotionDurationPreset.entries.forEach { preset ->
                            val selected = preset == activeMotionPreset
                            Surface(
                                color = if (selected) QazMagenta.copy(alpha = 0.22f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazMagenta else QazBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectMotionPreset(preset) }
                                    .testTag("settings_motion_preset_${preset.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazMagenta else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reduced Motion Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Replace 3D coin rotations with calm opacity & outline cues", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.reducedMotionEnabled,
                            onCheckedChange = onSetReducedMotion,
                            modifier = Modifier.testTag("settings_reduced_motion_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = onReplayDesktopReveal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_replay_reveal_btn"),
                    ) {
                        Text("Replay Desktop Load Reveal", color = QazCyan)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Developer Motion Inspector", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Inspect live animation stage, duration, and dropped frames", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.motionInspectorEnabled,
                            onCheckedChange = onSetMotionInspectorEnabled,
                            modifier = Modifier.testTag("settings_motion_inspector_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Record Dropped Frames", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Measure frame pacing spikes during visual effects", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.recordDroppedFrames,
                            onCheckedChange = onSetRecordDroppedFrames,
                            modifier = Modifier.testTag("settings_drop_frames_switch"),
                        )
                    }
                }
            }
        }

        // Phase 04: Sound Channels, Quiet Mode, Silent Boot & Optional Haptics
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Audio Channels, Quiet Mode & Haptics", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Synthesized Desktop Audio Pack", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Real mute blocks UI cues without muting SkullGems playback", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.audioEnabled,
                            onCheckedChange = onSetAudioEnabled,
                            modifier = Modifier.testTag("settings_audio_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Quiet Mode (UI Only)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Suppress UI chimes while leaving SkullGems music untouched", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.quietModeEnabled,
                            onCheckedChange = onSetQuietMode,
                            modifier = Modifier.testTag("settings_quiet_mode_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Silent Boot", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Skip boot chime on app startup", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = preferences.silentBootEnabled,
                            onCheckedChange = onSetSilentBoot,
                            modifier = Modifier.testTag("settings_silent_boot_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = if (preferences.startupChimeEnabled) QazCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (preferences.startupChimeEnabled) QazCyan else QazBorder),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetStartupChimeEnabled(!preferences.startupChimeEnabled) }
                                .testTag("settings_startup_chime_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = if (preferences.startupChimeEnabled) "Startup: ON" else "Startup: OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (preferences.startupChimeEnabled) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            color = if (preferences.companionChirpEnabled) QazMagenta.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (preferences.companionChirpEnabled) QazMagenta else QazBorder),
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSetCompanionChirpEnabled(!preferences.companionChirpEnabled) }
                                .testTag("settings_companion_chirp_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = if (preferences.companionChirpEnabled) "Companion: ON" else "Companion: OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (preferences.companionChirpEnabled) QazMagenta else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Optional Haptic Feedback", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (deviceHasVibrator) "Short tactile pulses for tap, folder open & save"
                                else "Disabled: device does not expose vibrator capability",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.hapticsEnabled && deviceHasVibrator,
                            enabled = deviceHasVibrator,
                            onCheckedChange = onSetHapticsEnabled,
                            modifier = Modifier.testTag("settings_haptics_switch"),
                        )
                    }
                }
            }
        }

        // Phase 04: Audio Pack Themes, Sound Preview (+ Stop Button) & Per-Event Toggles
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Audio Pack Themes & Sound Preview", style = MaterialTheme.typography.titleMedium, color = QazEmerald)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AudioPackTheme.entries.forEach { theme ->
                            val selected = theme == activeAudioTheme
                            Surface(
                                color = if (selected) QazEmerald.copy(alpha = 0.2f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) QazEmerald else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetAudioPackTheme(theme) }
                                    .testTag("settings_audio_theme_${theme.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = theme.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) QazEmerald else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sound Preview · Gain ${(preferences.audioVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onStopSoundPreview,
                            modifier = Modifier
                                .sizeIn(minHeight = 48.dp)
                                .testTag("settings_sfx_stop_btn"),
                        ) {
                            Text("Stop SFX", style = MaterialTheme.typography.labelSmall, color = QazAmber)
                        }
                    }

                    Slider(
                        value = preferences.audioVolume,
                        onValueChange = onSetAudioVolume,
                        valueRange = 0f..1f,
                        enabled = preferences.audioEnabled,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            QazSoundEffect.DESKTOP_REVEAL to "Reveal",
                            QazSoundEffect.COIN_TAP to "Coin Tap",
                            QazSoundEffect.DOUBLE_TAP_FLOAT to "2x Float",
                            QazSoundEffect.FOLDER_OPEN to "Folder Open",
                            QazSoundEffect.FOLDER_CLOSE to "Folder Close",
                            QazSoundEffect.DRAG_DROP to "Drag Drop",
                            QazSoundEffect.FILE_SAVE to "File Save",
                            QazSoundEffect.MODEL_READY to "Model Ready",
                            QazSoundEffect.COMPANION_CHIRP to "QAZ Chirp",
                            QazSoundEffect.MESSAGE_CHIME to "Msg Chime",
                            QazSoundEffect.ERROR_BLIP to "Error",
                        ).forEach { (sfx, label) ->
                            OutlinedButton(
                                onClick = { onPreviewSoundEffect(sfx) },
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("settings_sfx_${sfx.name.lowercase()}"),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Text("Per-Event Sound Enable / Disable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            QazSoundEffect.COIN_TAP,
                            QazSoundEffect.FOLDER_OPEN,
                            QazSoundEffect.DRAG_DROP,
                            QazSoundEffect.TERMINAL_FOCUS,
                            QazSoundEffect.FILE_SAVE,
                            QazSoundEffect.ERROR_BLIP,
                        ).forEach { sfx ->
                            val isOn = sfx.name !in disabledSoundNames
                            Surface(
                                color = if (isOn) QazCyan.copy(alpha = 0.16f) else MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isOn) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleSoundEventEnabled(sfx, !isOn) }
                                    .testTag("settings_event_toggle_${sfx.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "${sfx.label}: ${if (isOn) "ON" else "OFF"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOn) QazCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Terminal Display & Color Theme
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Terminal Display & Color Theme", style = MaterialTheme.typography.titleMedium, color = QazCyan)
                    Text(
                        text = "Terminal Monospace Size: ${preferences.terminalFontSizeSp}sp",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = preferences.terminalFontSizeSp.toFloat(),
                        onValueChange = { onSetFontSize(it.toInt()) },
                        valueRange = 10f..18f,
                        steps = 7,
                        modifier = Modifier.testTag("settings_terminal_font_size_slider"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_terminal_font_size_selector"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Quick Size:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        listOf(10, 12, 14, 16, 18).forEach { sizeSp ->
                            val isSelected = preferences.terminalFontSizeSp == sizeSp
                            Surface(
                                color = if (isSelected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSetFontSize(sizeSp) }
                                    .testTag("settings_terminal_font_size_$sizeSp"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "${sizeSp}sp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    val activeFontFamily = TerminalFontFamily.fromNameOrDefault(preferences.terminalFontFamily)
                    Text(
                        text = "Terminal Font Family: ${activeFontFamily.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("settings_terminal_font_family_selector"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TerminalFontFamily.entries.forEach { font ->
                            val isSelected = activeFontFamily == font
                            Surface(
                                color = if (isSelected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTerminalFontFamily(font) }
                                    .testTag("settings_terminal_font_${font.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = font.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = font.toComposeFontFamily(),
                                        ),
                                        color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Session Input/Output File Logging",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Record terminal commands, signals, and output history to a local session log file for export",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.terminalSessionLogging,
                            onCheckedChange = onSetTerminalSessionLogging,
                            modifier = Modifier.testTag("settings_terminal_session_logging_switch"),
                        )
                    }

                    val activeThemeMode = com.example.qaz.model.TerminalThemeMode.fromNameOrDefault(preferences.terminalThemeMode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_terminal_theme_mode_selector"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Terminal Mode:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        com.example.qaz.model.TerminalThemeMode.entries.forEach { mode ->
                            val isSelected = activeThemeMode == mode
                            Surface(
                                color = if (isSelected) QazCyan.copy(alpha = 0.22f) else QazSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) QazCyan else QazBorder),
                                modifier = Modifier
                                    .sizeIn(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTerminalThemeMode(mode) }
                                    .testTag("settings_terminal_mode_${mode.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) QazCyan else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TerminalColorTheme.entries.forEach { t ->
                            val selected = t == activeTerminalTheme
                            Surface(
                                color = Color(t.backgroundHex),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, Color(t.borderHex)),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTerminalTheme(t) }
                                    .testTag("settings_terminal_theme_${t.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = t.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(t.promptHex),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Opt-in Managed Privilege Bridge
        item {
            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (bridgeStatus.bridgePaired) QazEmerald else QazAmber.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Managed Privilege Bridge (Opt-In)", style = MaterialTheme.typography.titleMedium, color = QazAmber)
                            Text(
                                text = "Rootless by default. Fails closed unless a paired local bridge endpoint is active.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.managedBridgeEnabled,
                            onCheckedChange = onSetManagedBridge,
                            modifier = Modifier.testTag("settings_bridge_switch"),
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Identity: ${bridgeStatus.activeIdentity}", style = MaterialTheme.typography.labelMedium, color = if (bridgeStatus.bridgePaired) QazEmerald else QazCyan)
                            Text(bridgeStatus.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // QAZ Companion Bubble Physics & Build / Kernel Easter Egg
        item {
            var easterEggTapCount by remember { mutableIntStateOf(0) }
            val kernelInfo = remember {
                val osVer = System.getProperty("os.version") ?: "6.1-qaz"
                val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
                "Linux $osVer · $abi"
            }
            val handleEasterEggTap = {
                easterEggTapCount += 1
                val remaining = (5 - easterEggTapCount).coerceAtLeast(0)
                if (remaining == 0) {
                    easterEggTapCount = 0
                    onOpenScreensaverMode()
                } else {
                    onShowEasterEggHint("You are $remaining tap(s) away from QAZ Slingshot Screensaver")
                }
            }

            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazCyan.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "QAZ Bubble & About Build / Kernel",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazCyan,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lock QAZ Bubble Position",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(
                                text = "When unlocked, drag QAZ anywhere or hold & pull back to launch with 00–100 slingshot bounce.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.companionBubbleLocked,
                            onCheckedChange = onToggleCompanionBubbleLock,
                            modifier = Modifier.testTag("settings_bubble_lock_switch"),
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = handleEasterEggTap)
                            .testTag("settings_build_version_row"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Build Version", style = MaterialTheme.typography.labelMedium, color = QazAmber)
                            Text(
                                text = "QAZ-GEMSTONE-${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, QazBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = handleEasterEggTap)
                            .testTag("settings_kernel_version_row"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Kernel Version", style = MaterialTheme.typography.labelMedium, color = QazEmerald)
                            Text(
                                text = kernelInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (easterEggTapCount > 0) "Easter Egg Taps: $easterEggTapCount / 5" else "Tap Build or Kernel 5x",
                            style = MaterialTheme.typography.labelSmall,
                            color = QazMagenta,
                        )
                        Button(
                            onClick = onOpenScreensaverMode,
                            modifier = Modifier.testTag("settings_launch_screensaver_btn"),
                        ) {
                            Text("Launch Screensaver Arena")
                        }
                    }
                }
            }
        }

        // Phase 01: Diagnostics, Privacy & Compliance SBOM Audit
        item {
            var showSbomAudit by remember { mutableStateOf(false) }
            val sbomReport = remember { QazComplianceAndSbomCatalog.formatPermissionAndSbomText() }

            Surface(
                color = QazSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, QazEmerald.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_diagnostics_sbom_card"),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Diagnostics, Privacy & SBOM Audit",
                        style = MaterialTheme.typography.titleMedium,
                        color = QazEmerald,
                    )
                    Text(
                        text = "Exports strictly redact secrets, emails, private paths, and exclude Messenger/AI chat logs by default. Saved errors: $recordedDiagnosticCount.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Error Recording Consent",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Store redacted Tier 1 exception records for troubleshooting",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.errorReportingConsent,
                            onCheckedChange = onSetErrorReportingConsent,
                            modifier = Modifier.testTag("settings_error_consent_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onExportDiagnosticsBundle,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("settings_export_diag_btn"),
                        ) {
                            Text("Export Bundle", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = onClearRecordedDiagnostics,
                            modifier = Modifier
                                .weight(1f)
                                .sizeIn(minHeight = 48.dp)
                                .testTag("settings_clear_diag_btn"),
                        ) {
                            Text("Clear Logs", style = MaterialTheme.typography.labelSmall, color = QazCoral)
                        }
                    }

                    OutlinedButton(
                        onClick = { showSbomAudit = !showSbomAudit },
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag("settings_view_sbom_btn"),
                    ) {
                        Text(
                            text = if (showSbomAudit) "Hide Permission & SBOM Inventory" else "View Permission & SBOM Inventory",
                            color = QazCyan,
                        )
                    }

                    if (showSbomAudit) {
                        Surface(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, QazBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_sbom_audit_card"),
                        ) {
                            Text(
                                text = sbomReport,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            QazDataGovernanceAndRetentionCard()
        }

        item {
            QazAccessibilityAndPseudoLocaleCard()
        }

        item {
            QazBackupAndDiagnosticsCard()
        }

        item {
            QazAdaptiveAndIntentDiagnosticsCard()
        }
    }
}

@Composable
private fun WallpaperOptionCard(
    title: String,
    drawableRes: Int,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.dp, if (selected) QazCyan else QazBorder),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) QazCyan else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}
