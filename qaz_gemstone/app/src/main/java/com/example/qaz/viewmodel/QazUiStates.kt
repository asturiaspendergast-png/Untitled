package com.example.qaz.viewmodel

import com.example.qaz.companion.QazCompanionUiState
import com.example.qaz.companion.QazMoodIconRegistry
import com.example.qaz.companion.QazMoodState
import com.example.qaz.companion.QazWorkspaceSceneProfile
import com.example.qaz.core.BatchUndoRecord
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.FileConflictPolicy
import com.example.qaz.core.FileOperationHistoryEntry
import com.example.qaz.core.FilePreviewKind
import com.example.qaz.core.FileTypeFilter
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazBootCrashReport
import com.example.qaz.core.QazFileBookmark
import com.example.qaz.core.QazMultiPlatformConfig
import com.example.qaz.core.QazPluginEventRecord
import com.example.qaz.core.QazSecurityAuditEntry
import com.example.qaz.core.QazTransferTask
import com.example.qaz.core.QazTrashItem
import com.example.qaz.core.SafMountHealthReport
import com.example.qaz.core.SnapshotRestorePreview
import com.example.qaz.core.TierQuotaInfo
import com.example.qaz.core.Win11HostBridgeConfig
import com.example.qaz.core.WirelessDebugAuthorization
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.PluginStateEntity
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.MediaPlayerUiState
import com.example.qaz.engines.VimBufferState
import com.example.qaz.engines.X11ServerState
import com.example.qaz.messenger.MessengerUiState
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.FileEntry
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.SafErrorState
import com.example.qaz.motion.MotionDiagnosticsState
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.power.DeviceCapabilityProfile
import com.example.qaz.power.FrameTelemetrySnapshot
import com.example.qaz.power.LiveWorkloadSummary
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerPolicyConfig
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.PowerRecommendation
import com.example.qaz.power.PowerSample
import com.example.qaz.power.PreloadAdvisory
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.theme.QazThemeManifest
import com.example.qaz.theme.QazThemePackageManager

data class DesktopUndoEntry(
    val description: String,
    val appsSnapshot: List<DesktopAppEntity>,
    val foldersSnapshot: List<DesktopFolderEntity>,
)

data class FloatingWindowState(
    val id: String,
    val route: DesktopRoute,
    val linuxApp: LinuxAppKind? = null,
    val title: String,
    val tierOverride: IsolationTier? = null,
    val xDp: Float = 24f,
    val yDp: Float = 16f,
    val widthDp: Float = 360f,
    val heightDp: Float = 320f,
    val zIndex: Int = 1,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val groupTag: String = "Workspace",
)

data class TerminalTabUiState(
    val sessionId: String,
    val title: String,
    val tier: IsolationTier,
    val workingDirectory: String,
    val statusLine: String,
    val engineLabel: String,
    val transcript: String,
    val history: List<String> = emptyList(),
    val profileId: String = "shell_l2",
    val bookmarks: List<Int> = emptyList(),
    val lastExitCode: Int = 0,
)

data class FilesBrowserUiState(
    val activeTier: IsolationTier = IsolationTier.TIER_3_DEV_WORKFLOW,
    val currentRelativePath: String = "",
    val containerEntries: List<FileEntry> = emptyList(),
    val selectedMountId: String? = null,
    val safBreadcrumbs: List<Pair<String, String>> = emptyList(),
    val safEntries: List<FileEntry> = emptyList(),
    val safHasValidGrant: Boolean = false,
    val safError: SafErrorState? = null,
    val previewTitle: String? = null,
    val previewBody: String? = null,
    val previewKind: FilePreviewKind = FilePreviewKind.TEXT,
    val previewTargetRelPath: String? = null,
    val statusNotice: String = "Browsing isolated 4-tier workspace",
    val showHiddenFiles: Boolean = false,
    val fileTypeFilter: FileTypeFilter = FileTypeFilter.ALL,
    val conflictPolicy: FileConflictPolicy = FileConflictPolicy.KEEP_BOTH,
    val selectedPaths: Set<String> = emptySet(),
    val lastBatchUndo: BatchUndoRecord? = null,
    val transferQueue: List<QazTransferTask> = emptyList(),
    val bookmarks: List<QazFileBookmark> = emptyList(),
    val trashItems: List<QazTrashItem> = emptyList(),
    val operationHistory: List<FileOperationHistoryEntry> = emptyList(),
    val tierQuotas: List<TierQuotaInfo> = emptyList(),
    val safMountHealth: SafMountHealthReport? = null,
    val folderSizeSummary: String? = null,
    val snapshotPreview: SnapshotRestorePreview? = null,
    val snapshotPreviewFilePath: String? = null,
    val availableSnapshots: List<String> = emptyList(),
)

data class PythonLabUiState(
    val activeScriptName: String = "hello_container.py",
    val scriptSource: String = "",
    val availableScripts: List<String> = emptyList(),
    val stdout: String = "Ready to execute inside Tier 4 (tier4-py-storage).",
    val error: String? = null,
    val elapsedMs: Long = 0L,
    val volumeFiles: List<String> = emptyList(),
    val volumePreview: String? = null,
    val replInput: String = "",
    val showVolumesPanel: Boolean = false,
    val isRunning: Boolean = false,
    val replModeActive: Boolean = false,
    val replEntries: List<com.example.qaz.engines.PythonReplEntry> = emptyList(),
    val replVariables: Map<String, String> = emptyMap(),
    val replFunctions: List<String> = emptyList(),
    val replClasses: List<String> = emptyList(),
    val replHistory: List<String> = emptyList(),
    val replHistoryIndex: Int = -1,
    val replMultiLineMode: Boolean = false,
    val replPrompt: String = ">>> ",
)

data class QazDesktopUiState(
    val currentRoute: DesktopRoute = DesktopRoute.DESKTOP,
    val openWindows: List<DesktopRoute> = listOf(DesktopRoute.DESKTOP),
    val floatingWindows: List<FloatingWindowState> = emptyList(),
    val focusedWindowId: String? = null,
    val activeLinuxApp: LinuxAppKind = LinuxAppKind.HTOP,
    val mediaState: MediaPlayerUiState = MediaPlayerUiState(),
    val preferences: QazUserPreferences = QazUserPreferences(),
    val desktopIcons: List<DesktopAppEntity> = emptyList(),
    val allApps: List<DesktopAppEntity> = emptyList(),
    val desktopFolders: List<DesktopFolderEntity> = emptyList(),
    val openFolderId: String? = null,
    val activeDesktopPage: Int = 0,
    val desktopSearchQuery: String = "",
    val desktopEditMode: Boolean = false,
    val appLibraryOpen: Boolean = false,
    val desktopUndoEntry: DesktopUndoEntry? = null,
    val recentAppIds: List<String> = emptyList(),
    val volumeMounts: List<VolumeMountEntity> = emptyList(),
    val plugins: List<PluginStateEntity> = emptyList(),
    val terminalTabs: List<TerminalTabUiState> = emptyList(),
    val activeTabId: String = "",
    val vimState: VimBufferState = VimBufferState(),
    val filesState: FilesBrowserUiState = FilesBrowserUiState(),
    val x11State: X11ServerState = X11ServerState(),
    val pythonState: PythonLabUiState = PythonLabUiState(),
    val bridgeStatus: BridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
    val protectionNotice: String = "Auto-Protect L1 · Desktop uses read-mostly sandbox shield",
    val workspacePersistedAtMs: Long = 0L,
    val workspaceRestored: Boolean = false,
    val hudExpanded: Boolean = false,
    val deviceSnapshot: DeviceSnapshot = DeviceSnapshot(),
    val powerPolicy: PowerPolicyConfig = PowerPolicy.forProfile(PowerProfile.BALANCED),
    val powerRecommendations: List<PowerRecommendation> = emptyList(),
    val powerHistory: List<PowerSample> = emptyList(),
    val companionState: QazCompanionUiState = QazCompanionUiState(),
    val messengerState: MessengerUiState = MessengerUiState(),
    val stickerState: QazStickerWorkspaceState = QazStickerWorkspaceState(),
    val bootOverlayVisible: Boolean = true,
    val loginScreenVisible: Boolean = false,
    val androidTrayOpen: Boolean = false,
    val trashDialogOpen: Boolean = false,
    val themeStudioOpen: Boolean = false,
    val availableThemes: List<QazThemeManifest> = QazThemePackageManager.builtInThemes,
    val motionPolicy: MotionPolicySnapshot = MotionPolicySnapshot(),
    val motionDiagnostics: MotionDiagnosticsState = MotionDiagnosticsState(),
    val desktopRevealCompleted: Boolean = false,
    val desktopRevealNonce: Int = 0,
    val accessibilityAnnouncement: String = "",
    val deviceHasVibrator: Boolean = false,
    val terminalBroadcastMode: Boolean = false,
    val lastPackageUpdateCheckMs: Long = 0L,
    val screensaverActive: Boolean = false,
    val hiddenGemsWorkspaceOpen: Boolean = false,
    val bubbleOcarinaOpen: Boolean = false,
    val activeMoodOverride: QazMoodState? = null,
    val activePersonaPackId: String = QazMoodIconRegistry.defaultFallbackPack().packId,
    val multiPlatformConfig: QazMultiPlatformConfig = QazMultiPlatformConfig(),
    val win11Config: Win11HostBridgeConfig = Win11HostBridgeConfig(),
    val activeSceneProfile: QazWorkspaceSceneProfile = QazWorkspaceSceneProfile.ARCADE_NEBULA,
    val orbWallBounceCount: Int = 0,
    val ocarinaNotesPlayedCount: Int = 0,
    val hiddenGemsRescuedCount: Int = 0,
    val vimOpenBuffers: List<VimBufferState> = emptyList(),
    val vimActiveBufferIndex: Int = 0,
    val vimRecoveredBannerPath: String? = null,
    val vimWorkspaceFiles: List<Pair<IsolationTier, String>> = emptyList(),
    val closedTerminalTabs: List<TerminalTabUiState> = emptyList(),
    val terminalMaxScrollbackLines: Int = 2_000,
    val customProgrammerKeysCsv: String = "|,/,\\,-,_,=,:,.,~,(,),[,],{,}",
    val packageRollbackSnapshot: Map<String, Pair<Boolean, String>> = emptyMap(),
    val pluginEvents: List<QazPluginEventRecord> = emptyList(),
    val hasPluginRollback: Boolean = false,
    val deviceCapability: DeviceCapabilityProfile = DeviceCapabilityProfile(),
    val frameTelemetry: FrameTelemetrySnapshot = FrameTelemetrySnapshot(),
    val liveWorkload: LiveWorkloadSummary = LiveWorkloadSummary(),
    val lastPreloadAdvisory: PreloadAdvisory? = null,
    val lastAppLaunchError: String? = null,
    val securityAuditEntries: List<QazSecurityAuditEntry> = emptyList(),
    val wirelessDebugAuth: WirelessDebugAuthorization = WirelessDebugAuthorization(),
    val pendingBootCrash: QazBootCrashReport? = null,
    val recoveryTerminalMode: Boolean = false,
    val lastPluginExecutionResult: com.example.qaz.core.GemstonePluginExecutionResult? = null,
    val toastMessage: String? = null,
)
