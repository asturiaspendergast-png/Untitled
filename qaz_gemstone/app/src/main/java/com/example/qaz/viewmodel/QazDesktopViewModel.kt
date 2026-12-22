package com.example.qaz.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.qaz.companion.CompanionChatEntry
import com.example.qaz.companion.CompanionMood
import com.example.qaz.companion.LocalLlmBridge
import com.example.qaz.companion.LoopbackDriverKind
import com.example.qaz.companion.ModelPipelineStage
import com.example.qaz.companion.ModelRegistryFilter
import com.example.qaz.companion.ModelRuntimeState
import com.example.qaz.companion.OfflineLlmManifest
import com.example.qaz.companion.OfflineModelFormat
import com.example.qaz.companion.OfflineModelInspector
import com.example.qaz.companion.QazCompanionRecordsStore
import com.example.qaz.companion.QazCompanionResponder
import com.example.qaz.companion.QazInferenceConfig
import com.example.qaz.companion.QazLocalDocIndex
import com.example.qaz.companion.QazPersonaCatalog
import com.example.qaz.companion.QazRuntimeCapabilityMatrix
import com.example.qaz.companion.StarterModelEntry
import com.example.qaz.companion.TelemetryContextPolicy
import java.util.concurrent.atomic.AtomicBoolean
import com.example.qaz.core.AndroidQuickTilesProbe
import com.example.qaz.core.AudioPackTheme
import com.example.qaz.core.FileConflictPolicy
import com.example.qaz.core.FileOperationHistoryEntry
import com.example.qaz.core.FilePreviewKind
import com.example.qaz.core.FileTypeFilter
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazCrashAndErrorRecorder
import com.example.qaz.core.QazDiagnosticsBundleExporter
import com.example.qaz.core.QazEncryptedBackupEngine
import com.example.qaz.core.QazFileBookmark
import com.example.qaz.core.QazFileOperationsEngine
import com.example.qaz.core.QazHapticsController
import com.example.qaz.core.QazHybridStorageEngine
import com.example.qaz.core.QazPluginGovernanceEngine
import com.example.qaz.core.QazSecurityAuditCategory
import com.example.qaz.core.QazSecurityAuditLog
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazTransferTask
import com.example.qaz.core.QazWorkspaceSnapshotAndMirrorEngine
import com.example.qaz.core.QuickTileAction
import com.example.qaz.core.TierProtectionPolicy
import com.example.qaz.core.TransferStatus
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.DesktopFolderEntity
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.SafResult
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.data.TerminalSessionEntity
import com.example.qaz.engines.EqPreset
import com.example.qaz.engines.LinuxToolkitEngine
import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.QazLanguageAndWorkbenchEngine
import com.example.qaz.engines.QazMediaEngine
import com.example.qaz.engines.QazPythonReplRuntime
import com.example.qaz.engines.VimBufferState
import com.example.qaz.engines.VimEngine
import com.example.qaz.engines.VimRecoveryManager
import com.example.qaz.engines.X11DisplayServer
import com.example.qaz.engines.X11WmLayoutMode
import com.example.qaz.messenger.CompanionSystemState
import com.example.qaz.messenger.CustomVectorShape
import com.example.qaz.messenger.QazMessengerStore
import com.example.qaz.messenger.QazStickerPackEngine
import com.example.qaz.messenger.QazStickerWorkspaceState
import com.example.qaz.messenger.StickerIntensityPreset
import com.example.qaz.messenger.StickerMaterialStyle
import com.example.qaz.messenger.StickerMilestoneUnlock
import com.example.qaz.messenger.StickerSpeedPreset
import com.example.qaz.model.AndroidShortcutTemplate
import com.example.qaz.model.AppCategory
import com.example.qaz.model.DesktopIconDensity
import com.example.qaz.model.DesktopRoute
import com.example.qaz.model.FileEntry
import com.example.qaz.model.FolderTintFamily
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.IconPackStyle
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.LinuxAppKind
import com.example.qaz.model.QazDesktopLayoutConfig
import com.example.qaz.model.QazDynamicCoinIconGenerator
import com.example.qaz.model.QazShellProfile
import com.example.qaz.model.RepeatMode
import com.example.qaz.model.TerminalColorTheme
import com.example.qaz.model.TerminalCursorStyle
import com.example.qaz.model.TerminalFontFamily
import com.example.qaz.model.TerminalSplitLayout
import com.example.qaz.model.TierSelectionMode
import com.example.qaz.model.UiLayoutMode
import com.example.qaz.model.VimMode
import com.example.qaz.model.VisualizerStyle
import com.example.qaz.model.X11AppKind
import com.example.qaz.motion.MotionDurationPreset
import com.example.qaz.motion.MotionEventId
import com.example.qaz.motion.QazMotionDiagnosticsTracker
import com.example.qaz.motion.QazMotionPolicyResolver
import com.example.qaz.power.AdaptiveRenderPreset
import com.example.qaz.power.FrameTelemetrySurface
import com.example.qaz.power.HeavyOperationKind
import com.example.qaz.power.PowerActionId
import com.example.qaz.power.PowerAdvisor
import com.example.qaz.power.PowerHistoryTracker
import com.example.qaz.power.PowerPolicy
import com.example.qaz.power.PowerProfile
import com.example.qaz.power.QazAdaptivePerformanceEngine
import com.example.qaz.power.QazFrameTelemetryTracker
import com.example.qaz.telemetry.DeviceTelemetryRepository
import com.example.qaz.telemetry.NetworkConnectivityProbe
import com.example.qaz.telemetry.TelemetryRuntimeInputs
import com.example.qaz.terminal.AnsiStreamFilter
import com.example.qaz.terminal.QazPtySession
import com.example.qaz.terminal.QazTerminalSessionLogger
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.theme.QazThemeManifest
import com.example.qaz.ui.QazEmoticonCatalog
import com.example.qaz.theme.QazThemePackageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class QazDesktopViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val db = QazDatabase.get(appContext)
    private val prefsRepo = QazPreferencesRepository(appContext)
    private val audioEngine = QazAudioEngine(appContext)
    private val motionTracker = QazMotionDiagnosticsTracker()
    private val frameTelemetryTracker = QazFrameTelemetryTracker()
    private val deviceHasVibrator = QazHapticsController.hasVibratorCapability(appContext)
    private val x11Server = X11DisplayServer()
    val mediaEngine = QazMediaEngine(appContext)

    @Volatile
    private var lastViewportWidthDp: Int? = null

    @Volatile
    private var lastViewportHeightDp: Int? = null

    private val _uiState = MutableStateFlow(QazDesktopUiState(deviceHasVibrator = deviceHasVibrator))
    val uiState: StateFlow<QazDesktopUiState> = _uiState.asStateFlow()

    private var activeCompanionGenJob: Job? = null
    private var activeModelStageCancelFlag: AtomicBoolean? = null
    private var activePythonCancelFlag: AtomicBoolean? = null
    private var activeFoundryPollJob: Job? = null

    private val telemetryRepository = DeviceTelemetryRepository(
        context = appContext,
        db = db,
        inputsSupplier = {
            val s = _uiState.value
            val llmPort = runCatching {
                val p = java.net.URI(s.companionState.localServerUrl.trim()).port
                if (p in 1..65535) p else 11434
            }.getOrDefault(11434)
            val tabsByTier = s.terminalTabs.groupingBy { it.tier }.eachCount()
            val focusedTier = IsolationTier.fromLevel(s.preferences.activeTierLevel)
            TelemetryRuntimeInputs(
                activePtyCount = s.terminalTabs.size,
                x11State = s.x11State,
                volumeMounts = s.volumeMounts,
                qazVersionName = BuildConfig.VERSION_NAME,
                localLlmPort = llmPort,
                terminalTabsByTier = tabsByTier,
                focusedTier = focusedTier,
            )
        },
    )

    private val liveSessions = ConcurrentHashMap<String, QazPtySession>()
    private val streamFilters = ConcurrentHashMap<String, AnsiStreamFilter>()
    private val pendingPersistJobs = ConcurrentHashMap<String, Job>()
    private val terminalAliases = ConcurrentHashMap<String, String>()
    private var bootChimePlayed = false
    @Volatile
    private var bootDismissedThisSession = false
    @Volatile
    private var loginUnlockedThisSession = false

    init {
        com.example.qaz.core.BetaVersionAuditLogger.runStartupAudit(appContext)
        observeFlows()
        bootstrapEnvironment()
        refreshAvailableThemes()
        refreshSecurityAuditTrail()
        telemetryRepository.refreshNow()
    }

    private fun observeFlows() {
        viewModelScope.launch {
            prefsRepo.preferences.collect { prefs ->
                val audioPluginOn = _uiState.value.plugins
                    .firstOrNull { it.pluginId == "plg_audio_hud" }?.enabled ?: true
                val disabledEffects = prefs.disabledSoundEventsCsv
                    .split(",")
                    .mapNotNull { token -> QazSoundEffect.entries.firstOrNull { it.name == token.trim() } }
                    .toSet()
                audioEngine.enabled = prefs.audioEnabled && audioPluginOn
                audioEngine.quietMode = prefs.quietModeEnabled
                audioEngine.silentBoot = prefs.silentBootEnabled
                audioEngine.startupChimeEnabled = prefs.startupChimeEnabled
                audioEngine.companionChirpEnabled = prefs.companionChirpEnabled
                audioEngine.disabledEvents = disabledEffects
                audioEngine.volume = prefs.audioVolume
                audioEngine.packTheme = AudioPackTheme.fromNameOrDefault(prefs.audioPackTheme)
                motionTracker.setRecordDroppedFrames(prefs.recordDroppedFrames)

                val profile = PowerProfile.fromName(prefs.powerProfile)
                val policy = PowerPolicy.forProfile(profile)
                val systemAnimScale = QazMotionPolicyResolver.readSystemAnimatorScale(appContext)
                telemetryRepository.updatePolicySchedule(
                    intervalMs = policy.telemetryIntervalMs,
                    allowBackgroundTicker = policy.backgroundDiagnosticsEnabled,
                )
                telemetryRepository.setTerminalBackgroundPollingPolicy(
                    terminalInBackground = _uiState.value.currentRoute != DesktopRoute.TERMINAL,
                    reducePolling = prefs.reduceBackgroundTerminalPolling,
                )
                val initialBoot = if (!bootChimePlayed && !bootDismissedThisSession) prefs.showBootOnLaunch else null
                val parsedRecents = prefs.recentAppIdsCsv
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val requestedRenderPreset = AdaptiveRenderPreset.fromNameOrDefault(prefs.adaptiveRenderPreset)
                var latestCap = _uiState.value.deviceCapability
                _uiState.update { state ->
                    val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
                        snapshot = state.deviceSnapshot,
                        requestedPreset = requestedRenderPreset,
                        powerProfile = profile,
                        reduceTransparency = prefs.reduceTransparency,
                        thermalCallbackActive = telemetryRepository.isThermalCallbackActive,
                        thermalOverrideEnabled = state.companionState.thermalThrottleOverride,
                        viewportWidthDp = lastViewportWidthDp,
                        viewportHeightDp = lastViewportHeightDp,
                    )
                    latestCap = cap
                    val motionPol = QazMotionPolicyResolver.resolve(
                        presetName = prefs.motionDurationPreset,
                        reducedMotion = prefs.reducedMotionEnabled,
                        powerProfile = profile,
                        snapshot = state.deviceSnapshot,
                        systemAnimatorScale = systemAnimScale,
                    )
                    val workload = QazAdaptivePerformanceEngine.buildLiveWorkloadSummary(
                        activePtyCount = state.terminalTabs.size,
                        openFloatingWindowCount = state.floatingWindows.count { !it.isMinimized },
                        isMediaPlaying = state.mediaState.isPlaying,
                        isX11Running = state.x11State.serverRunning,
                        aiModelLoaded = state.companionState.isRuntimeResident,
                        aiGenerating = state.companionState.isGeneratingReply,
                        iconCacheKb = QazBubbleAssetCache.currentSizeKb(),
                        telemetryIntervalMs = telemetryRepository.effectivePollingIntervalMs(),
                        backgroundPollingEnabled = policy.backgroundDiagnosticsEnabled,
                    )
                    val recs = buildPowerRecommendations(state.copy(powerPolicy = policy))
                    val initialMultiPlatform = com.example.qaz.core.QazMultiPlatformSupportEngine.loadConfig(appContext)
                    val initialWin11 = com.example.qaz.core.QazWindows11SupportEngine.loadConfig(appContext)
                    val savedRescued = com.example.qaz.companion.HiddenGemsArcadeEngine.loadSession(appContext)
                        ?.planets?.sumOf { it.rescuedCount } ?: 0
                    state.copy(
                        preferences = prefs,
                        recentAppIds = parsedRecents,
                        bridgeStatus = ManagedBridgeAdapter.inspectStatus(prefs.managedBridgeEnabled),
                        powerPolicy = policy,
                        powerRecommendations = recs,
                        motionPolicy = motionPol,
                        deviceCapability = cap,
                        liveWorkload = workload,
                        multiPlatformConfig = initialMultiPlatform,
                        win11Config = initialWin11,
                        hiddenGemsRescuedCount = maxOf(state.hiddenGemsRescuedCount, savedRescued),
                        bootOverlayVisible = if (bootDismissedThisSession) false else (initialBoot ?: state.bootOverlayVisible),
                        loginScreenVisible = if (loginUnlockedThisSession) false else (if (!bootChimePlayed) prefs.showLoginOnLaunch else state.loginScreenVisible),
                    )
                }
                QazBubbleAssetCache.resizeBudgetKb(latestCap.memoryBudget.iconCacheMaxKb)
                mediaEngine.configurePowerPolicy(
                    visualizerActive = latestCap.visualizerActive,
                    frameDelayMs = latestCap.visualizerFrameDelayMs,
                )
                if (!bootChimePlayed) {
                    bootChimePlayed = true
                    audioEngine.play(QazSoundEffect.BOOT_CHIME)
                }
            }
        }
        viewModelScope.launch {
            motionTracker.state.collect { diag ->
                _uiState.update { it.copy(motionDiagnostics = diag) }
            }
        }
        viewModelScope.launch {
            frameTelemetryTracker.snapshot.collect { fSnap ->
                _uiState.update { it.copy(frameTelemetry = fSnap) }
            }
        }
        viewModelScope.launch {
            telemetryRepository.snapshot.collect { snap ->
                val systemAnimScale = QazMotionPolicyResolver.readSystemAnimatorScale(appContext)
                var latestCap = _uiState.value.deviceCapability
                _uiState.update { state ->
                    val nextHistory = PowerHistoryTracker.appendSample(state.powerHistory, snap)
                    val profile = PowerProfile.fromName(state.preferences.powerProfile)
                    val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
                        snapshot = snap,
                        requestedPreset = AdaptiveRenderPreset.fromNameOrDefault(state.preferences.adaptiveRenderPreset),
                        powerProfile = profile,
                        reduceTransparency = state.preferences.reduceTransparency,
                        thermalCallbackActive = telemetryRepository.isThermalCallbackActive,
                        thermalOverrideEnabled = state.companionState.thermalThrottleOverride,
                        viewportWidthDp = lastViewportWidthDp,
                        viewportHeightDp = lastViewportHeightDp,
                    )
                    latestCap = cap
                    val motionPol = QazMotionPolicyResolver.resolve(
                        presetName = state.preferences.motionDurationPreset,
                        reducedMotion = state.preferences.reducedMotionEnabled,
                        powerProfile = profile,
                        snapshot = snap,
                        systemAnimatorScale = systemAnimScale,
                    )
                    val autoUnloaded = QazCompanionCoordinator.checkAutoUnloadIfNeeded(
                        currentState = state.companionState,
                        availableRamBytes = snap.memory.deviceAvailableBytes,
                    )
                    val workload = QazAdaptivePerformanceEngine.buildLiveWorkloadSummary(
                        activePtyCount = state.terminalTabs.size,
                        openFloatingWindowCount = state.floatingWindows.count { !it.isMinimized },
                        isMediaPlaying = state.mediaState.isPlaying,
                        isX11Running = state.x11State.serverRunning,
                        aiModelLoaded = (autoUnloaded ?: state.companionState).isRuntimeResident,
                        aiGenerating = (autoUnloaded ?: state.companionState).isGeneratingReply,
                        iconCacheKb = QazBubbleAssetCache.currentSizeKb(),
                        telemetryIntervalMs = telemetryRepository.effectivePollingIntervalMs(),
                        backgroundPollingEnabled = state.powerPolicy.backgroundDiagnosticsEnabled,
                    )
                    val next = state.copy(
                        deviceSnapshot = snap,
                        powerHistory = nextHistory,
                        motionPolicy = motionPol,
                        deviceCapability = cap,
                        liveWorkload = workload,
                        companionState = autoUnloaded ?: state.companionState,
                    )
                    next.copy(powerRecommendations = buildPowerRecommendations(next))
                }
                QazBubbleAssetCache.resizeBudgetKb(latestCap.memoryBudget.iconCacheMaxKb)
                mediaEngine.configurePowerPolicy(
                    visualizerActive = latestCap.visualizerActive,
                    frameDelayMs = latestCap.visualizerFrameDelayMs,
                )
            }
        }
        viewModelScope.launch {
            db.desktopAppDao().observeDesktopIcons().collect { icons ->
                _uiState.update { it.copy(desktopIcons = icons) }
            }
        }
        viewModelScope.launch {
            db.desktopAppDao().observeAll().collect { apps ->
                _uiState.update { it.copy(allApps = apps) }
            }
        }
        viewModelScope.launch {
            db.desktopFolderDao().observeAll().collect { folders ->
                _uiState.update { state ->
                    val validOpen = state.openFolderId?.takeIf { id -> folders.any { it.folderId == id } }
                    state.copy(desktopFolders = folders, openFolderId = validOpen)
                }
            }
        }
        viewModelScope.launch {
            db.volumeMountDao().observeAll().collect { mounts ->
                _uiState.update { state ->
                    val chosen = state.filesState.selectedMountId
                        ?.takeIf { id -> mounts.any { it.mountId == id } }
                        ?: mounts.firstOrNull()?.mountId
                    state.copy(
                        volumeMounts = mounts,
                        filesState = state.filesState.copy(selectedMountId = chosen),
                    )
                }
                refreshSafDirectory()
            }
        }
        viewModelScope.launch {
            db.pluginStateDao().observeAll().collect { plugins ->
                val audioOn = _uiState.value.preferences.audioEnabled &&
                    (plugins.firstOrNull { it.pluginId == "plg_audio_hud" }?.enabled ?: true)
                audioEngine.enabled = audioOn
                val x11On = plugins.firstOrNull { it.pluginId == "plg_x11_loopback" }?.enabled ?: true
                if (x11On) x11Server.startLoopbackServer() else x11Server.stopLoopbackServer()
                _uiState.update { it.copy(plugins = plugins) }
            }
        }
        viewModelScope.launch {
            x11Server.state.collect { x11 ->
                _uiState.update { state ->
                    val next = state.copy(x11State = x11)
                    next.copy(powerRecommendations = buildPowerRecommendations(next))
                }
            }
        }
        viewModelScope.launch {
            mediaEngine.state.collect { media ->
                _uiState.update { state ->
                    val next = state.copy(mediaState = media)
                    next.copy(powerRecommendations = buildPowerRecommendations(next))
                }
            }
        }
    }

    private fun bootstrapEnvironment() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                QazTerminalHome.prepare(appContext)
                QazDatabase.seedDefaultsIfEmpty(db)
                val savedPrefs = prefsRepo.preferences.first()

                val saved = db.terminalSessionDao().getAllOnce()
                val wasRestored = saved.isNotEmpty()
                val tabsToRestore = if (saved.isEmpty()) {
                    val defaultTab = TerminalSessionEntity(
                        sessionId = "tab_${UUID.randomUUID().toString().take(8)}",
                        title = "Shell 1",
                        tierLevel = savedPrefs.activeTierLevel,
                        workingDirectory = "",
                        transcriptTail = "",
                        commandHistory = "",
                        isActive = true,
                        lastUpdatedMs = System.currentTimeMillis(),
                    )
                    db.terminalSessionDao().upsert(defaultTab)
                    listOf(defaultTab)
                } else {
                    saved.take(4)
                }

                val restoredWindows = savedPrefs.openWindowsCsv
                    .split(",")
                    .mapNotNull { name -> DesktopRoute.entries.firstOrNull { it.name == name.trim() } }
                    .distinct()
                    .let { list -> if (DesktopRoute.DESKTOP in list) list else listOf(DesktopRoute.DESKTOP) + list }
                val restoredRoute = DesktopRoute.entries.firstOrNull { it.name == savedPrefs.lastRoute }
                    ?: DesktopRoute.DESKTOP
                val finalWindows = if (restoredRoute in restoredWindows) restoredWindows else restoredWindows + restoredRoute
                val restoredFilesTier = IsolationTier.fromLevel(savedPrefs.filesTierLevel)
                val restoredActiveId = savedPrefs.activeTabId
                    .takeIf { id -> tabsToRestore.any { it.sessionId == id } }
                    ?: tabsToRestore.firstOrNull { it.isActive }?.sessionId
                    ?: tabsToRestore.first().sessionId

                val restoredLinuxApp = LinuxAppKind.entries.firstOrNull { it.id == savedPrefs.activeLinuxAppId }
                    ?: LinuxAppKind.HTOP
                val mode = TierSelectionMode.entries.firstOrNull { it.name == savedPrefs.tierSelectionMode }
                    ?: TierSelectionMode.AUTO
                val restoredTier = TierProtectionPolicy.resolveEffectiveTier(
                    mode = mode,
                    manualTier = IsolationTier.fromLevel(savedPrefs.activeTierLevel),
                    route = restoredRoute,
                    linuxApp = restoredLinuxApp,
                )
                val protectionMsg = TierProtectionPolicy.protectionReasonFor(mode, restoredTier, restoredRoute, restoredLinuxApp)
                val loadedManifest = LocalLlmBridge.loadManifest(appContext)
                val loadedRegistry = runCatching { OfflineModelInspector.loadRegistry(appContext) }.getOrDefault(emptyList())
                val accessCheck = OfflineModelInspector.verifyManifestAccess(appContext, loadedManifest)
                val loadedCompanionChat = LocalLlmBridge.loadChatHistory(appContext)
                val loadedCustomSystemPrompt = LocalLlmBridge.readCustomSystemPrompt(appContext)
                val discoveredModels = runCatching { LocalLlmBridge.discoverWorkspaceModels(appContext) }.getOrDefault(emptyList())
                val loadedInferenceLogs = runCatching { QazCompanionRecordsStore.loadInferenceLogs(appContext) }.getOrDefault(emptyList())
                val loadedBenchmarks = runCatching { QazCompanionRecordsStore.loadBenchmarks(appContext) }.getOrDefault(emptyMap())
                val discoveredLocalDocs = runCatching { QazLocalDocIndex.discoverSelectableDocs(appContext) }.getOrDefault(emptyList())
                val effectiveRegistry = if (loadedRegistry.isNotEmpty()) loadedRegistry else listOfNotNull(loadedManifest)
                val assetSummary = runCatching {
                    QazCompanionRecordsStore.syncSeparateRecords(appContext, effectiveRegistry, QazPersonaCatalog.ID_QAZ)
                }.getOrDefault(com.example.qaz.companion.CompanionAssetRecordSummary())
                val loadedChannels = QazMessengerStore.loadOrSeed(appContext)
                val loadedStickerState = QazStickerPackEngine.loadState(appContext)
                val pendingCrash = runCatching {
                    com.example.qaz.core.QazBootRecoveryManager.loadPendingCrash(appContext)
                }.getOrNull()

                withContext(Dispatchers.Main) {
                    tabsToRestore.forEach { entity -> startPtyForEntity(entity) }
                    _uiState.update { state ->
                        val ramAdv = QazRuntimeCapabilityMatrix.evaluateMemoryFit(
                            manifest = loadedManifest,
                            contextLength = state.companionState.inferenceConfig.contextLength,
                            availableRamBytes = state.deviceSnapshot.memory.deviceAvailableBytes,
                        )?.summary ?: OfflineModelInspector.buildRamAdvisory(
                            loadedManifest,
                            state.deviceSnapshot.memory.deviceAvailableBytes,
                        )
                        val initialRuntimeState = when {
                            loadedManifest != null && (!loadedManifest.isValidHeader || !accessCheck.readable) -> ModelRuntimeState.ERROR
                            loadedManifest?.format == OfflineModelFormat.JSON_MANIFEST -> ModelRuntimeState.RUNTIME_READY
                            loadedManifest != null -> ModelRuntimeState.INDEXED
                            else -> ModelRuntimeState.NONE
                        }
                        state.copy(
                            activeTabId = restoredActiveId,
                            currentRoute = restoredRoute,
                            openWindows = finalWindows,
                            activeLinuxApp = restoredLinuxApp,
                            protectionNotice = protectionMsg,
                            filesState = state.filesState.copy(
                                activeTier = restoredFilesTier,
                                currentRelativePath = savedPrefs.filesRelPath,
                            ),
                            companionState = state.companionState.copy(
                                loadedManifest = loadedManifest,
                                modelRegistry = effectiveRegistry,
                                embeddedNativeAvailable = com.example.qaz.companion.NativeLlamaBridge.isAvailable(),
                                bridgeAdapterReady = loadedManifest?.isValidHeader == true && accessCheck.readable,
                                runtimeState = initialRuntimeState,
                                pipelineStage = when (initialRuntimeState) {
                                    ModelRuntimeState.RUNTIME_READY -> ModelPipelineStage.INFERENCE
                                    ModelRuntimeState.INDEXED -> ModelPipelineStage.REGISTER
                                    else -> ModelPipelineStage.IMPORT
                                },
                                importError = if (loadedManifest != null && !accessCheck.readable) accessCheck.detail else null,
                                ramAdvisoryBanner = ramAdv,
                                messages = loadedCompanionChat,
                                discoveredWorkspaceModels = discoveredModels,
                                customSystemPrompt = loadedCustomSystemPrompt,
                                inferenceLogs = loadedInferenceLogs,
                                benchmarks = loadedBenchmarks,
                                selectableLocalDocs = discoveredLocalDocs,
                                assetRecordSummary = assetSummary,
                                statusBanner = when {
                                    loadedManifest != null && !accessCheck.readable -> accessCheck.detail
                                    loadedManifest != null -> "${initialRuntimeState.badgeLabel}: ${loadedManifest.modelDisplayName ?: loadedManifest.fileName} (${loadedManifest.format.label})"
                                    else -> "Offline NPC Mode · Zero bundled cloud LLM"
                                },
                            ),
                            messengerState = state.messengerState.copy(
                                channels = loadedChannels,
                                activeChannelId = loadedChannels.firstOrNull()?.id ?: "ch_general",
                            ),
                            stickerState = loadedStickerState,
                            pendingBootCrash = pendingCrash,
                            bootOverlayVisible = when {
                                pendingCrash != null -> true
                                bootDismissedThisSession -> false
                                else -> savedPrefs.showBootOnLaunch
                            },
                            loginScreenVisible = when {
                                pendingCrash != null -> false
                                loginUnlockedThisSession -> false
                                else -> savedPrefs.showLoginOnLaunch
                            },
                            workspaceRestored = wasRestored,
                            workspacePersistedAtMs = System.currentTimeMillis(),
                        )
                    }
                    if (mode == TierSelectionMode.AUTO) {
                        switchActiveTabTier(restoredTier, lockManualChoice = false)
                    }
                }

                refreshContainerDirectory()
                refreshPythonLabState()
                openVimFromPrefs(
                    IsolationTier.fromLevel(savedPrefs.vimTierLevel),
                    savedPrefs.vimRelPath.ifBlank { "notes/WORKFLOW.md" },
                )
                refreshFoundryCatalogInternal(showToast = false)
            }.onFailure { err ->
                val bootCrash = runCatching {
                    com.example.qaz.core.QazBootRecoveryManager.recordCrash(
                        context = appContext,
                        throwable = err,
                        source = "BOOTSTRAP_ERROR",
                    )
                }.getOrNull()
                _uiState.update {
                    it.copy(
                        pendingBootCrash = bootCrash,
                        bootOverlayVisible = true,
                    )
                }
                postToast("Startup error detected — Bootloader Recovery Terminal ready")
            }
        }
    }

    private suspend fun openVimFromPrefs(tier: IsolationTier, relPath: String) {
        val text = IsolationPolicyGuard.readFileText(appContext, tier, relPath)
            .getOrElse {
                IsolationPolicyGuard.readFileText(
                    appContext,
                    IsolationTier.TIER_3_DEV_WORKFLOW,
                    "notes/WORKFLOW.md",
                ).getOrElse { "# QAZ GEMSTONE Vim Buffer\n" }
            }
        val fileName = relPath.substringAfterLast('/').ifBlank { "WORKFLOW.md" }
        val initialBuf = VimEngine.openText(
            fileName = fileName,
            relativePath = relPath,
            tier = tier,
            content = text,
        )
        val recovery = VimRecoveryManager.loadRecoverySnapshot(appContext)
        val workspaceFiles = collectVimWorkspaceFiles()
        _uiState.update {
            it.copy(
                vimState = initialBuf,
                vimOpenBuffers = listOf(initialBuf),
                vimActiveBufferIndex = 0,
                vimRecoveredBannerPath = recovery?.relativePath,
                vimWorkspaceFiles = workspaceFiles,
            )
        }
    }

    private fun collectVimWorkspaceFiles(): List<Pair<IsolationTier, String>> {
        val result = mutableListOf<Pair<IsolationTier, String>>()
        listOf(
            IsolationTier.TIER_2_TERMINAL_SHELL,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            IsolationTier.TIER_4_PYTHON_STORAGE,
        ).forEach { tier ->
            val root = QazTerminalHome.tierDir(appContext, tier)
            root.walkTopDown()
                .maxDepth(3)
                .filter { it.isFile && !it.name.startsWith(".") }
                .take(12)
                .forEach { file ->
                    val rel = file.relativeTo(root).path.replace('\\', '/')
                    result += tier to rel
                }
        }
        return result.take(28)
    }

    private fun applyProtectionPolicy(route: DesktopRoute, linuxApp: LinuxAppKind? = _uiState.value.activeLinuxApp) {
        val prefs = _uiState.value.preferences
        val mode = TierSelectionMode.entries.firstOrNull { it.name == prefs.tierSelectionMode } ?: TierSelectionMode.AUTO
        val manualTier = IsolationTier.fromLevel(prefs.activeTierLevel)
        val effective = TierProtectionPolicy.resolveEffectiveTier(mode, manualTier, route, linuxApp)
        val reason = TierProtectionPolicy.protectionReasonFor(mode, effective, route, linuxApp)
        _uiState.update { it.copy(protectionNotice = reason) }
        if (mode == TierSelectionMode.AUTO) {
            val activeTab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == _uiState.value.activeTabId }
            if (activeTab == null || activeTab.tier != effective) {
                switchActiveTabTier(effective, lockManualChoice = false)
            }
        }
    }

    // Navigation & Desktop App Launching + Freeform Multi-Window Overlay
    fun navigateTo(route: DesktopRoute, openAsFreeform: Boolean = _uiState.value.preferences.freeformModeEnabled) {
        if (route == DesktopRoute.DESKTOP) {
            if (_uiState.value.currentRoute != DesktopRoute.DESKTOP) {
                audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            }
            _uiState.update {
                it.copy(
                    currentRoute = DesktopRoute.DESKTOP,
                    workspacePersistedAtMs = System.currentTimeMillis(),
                )
            }
            applyProtectionPolicy(DesktopRoute.DESKTOP)
            viewModelScope.launch {
                prefsRepo.setWorkspaceNavigation(DesktopRoute.DESKTOP.name, _uiState.value.openWindows.map { w -> w.name })
            }
            return
        }

        if (route == DesktopRoute.PLUGIN_MANAGER) {
            refreshPluginGovernanceState()
        } else if (route == DesktopRoute.FILES) {
            refreshContainerDirectory()
            refreshSafDirectory()
        }

        if (openAsFreeform) {
            openFloatingWindow(route)
            return
        }

        if (route != _uiState.value.currentRoute) {
            audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        }
        var updatedWindows: List<DesktopRoute> = emptyList()
        _uiState.update { state ->
            val windows = if (route in state.openWindows) state.openWindows else state.openWindows + route
            updatedWindows = windows
            state.copy(
                currentRoute = route,
                openWindows = windows,
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        applyProtectionPolicy(route)
        viewModelScope.launch {
            prefsRepo.setWorkspaceNavigation(route.name, updatedWindows.map { it.name })
        }
    }

    fun openFloatingWindow(
        route: DesktopRoute,
        linuxApp: LinuxAppKind? = if (route == DesktopRoute.LINUX_SUITE) _uiState.value.activeLinuxApp else null,
    ) {
        if (route == DesktopRoute.DESKTOP) {
            navigateTo(DesktopRoute.DESKTOP, openAsFreeform = false)
            return
        }
        var targetId = ""
        var updatedRoutes: List<DesktopRoute> = emptyList()
        _uiState.update { state ->
            val (nextList, focused) = QazWindowManagerHelper.openOrFocus(
                windows = state.floatingWindows,
                route = route,
                linuxApp = linuxApp,
            )
            targetId = focused.id
            val routes = if (route in state.openWindows) state.openWindows else state.openWindows + route
            updatedRoutes = routes
            state.copy(
                floatingWindows = nextList,
                focusedWindowId = targetId,
                openWindows = routes,
                activeLinuxApp = linuxApp ?: state.activeLinuxApp,
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        applyProtectionPolicy(route, linuxApp)
        viewModelScope.launch {
            prefsRepo.setWorkspaceNavigation(route.name, updatedRoutes.map { it.name })
            if (linuxApp != null) prefsRepo.setActiveLinuxAppId(linuxApp.id)
        }
    }

    fun focusFloatingWindow(windowId: String) {
        val win = _uiState.value.floatingWindows.firstOrNull { it.id == windowId } ?: return
        _uiState.update { state ->
            state.copy(
                floatingWindows = QazWindowManagerHelper.focus(state.floatingWindows, windowId),
                focusedWindowId = windowId,
                activeLinuxApp = win.linuxApp ?: state.activeLinuxApp,
            )
        }
        val overrideTier = win.tierOverride
        if (overrideTier != null) {
            switchActiveTabTier(overrideTier, lockManualChoice = false)
        } else {
            applyProtectionPolicy(win.route, win.linuxApp)
        }
    }

    fun minimizeFloatingWindow(windowId: String) {
        _uiState.update { state ->
            val updated = state.floatingWindows.map {
                if (it.id == windowId) it.copy(isMinimized = true) else it
            }
            val nextFocus = updated.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.id
            state.copy(floatingWindows = updated, focusedWindowId = nextFocus)
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun toggleMaximizeFloatingWindow(windowId: String) {
        _uiState.update { state ->
            val updated = state.floatingWindows.map {
                if (it.id == windowId) it.copy(isMaximized = !it.isMaximized, isMinimized = false) else it
            }
            state.copy(floatingWindows = QazWindowManagerHelper.focus(updated, windowId), focusedWindowId = windowId)
        }
    }

    fun moveFloatingWindow(windowId: String, deltaXDp: Float, deltaYDp: Float, maxW: Float, maxH: Float) {
        _uiState.update { state ->
            state.copy(
                floatingWindows = state.floatingWindows.map { win ->
                    if (win.id != windowId || win.isMaximized) win
                    else win.copy(
                        xDp = (win.xDp + deltaXDp).coerceIn(0f, (maxW - 140f).coerceAtLeast(0f)),
                        yDp = (win.yDp + deltaYDp).coerceIn(0f, (maxH - 80f).coerceAtLeast(0f)),
                    )
                }
            )
        }
    }

    fun resizeFloatingWindow(windowId: String, deltaWDp: Float, deltaHDp: Float, maxW: Float, maxH: Float) {
        _uiState.update { state ->
            state.copy(
                floatingWindows = state.floatingWindows.map { win ->
                    if (win.id != windowId || win.isMaximized) win
                    else win.copy(
                        widthDp = (win.widthDp + deltaWDp).coerceIn(250f, maxW.coerceAtLeast(260f)),
                        heightDp = (win.heightDp + deltaHDp).coerceIn(210f, maxH.coerceAtLeast(220f)),
                    )
                }
            )
        }
    }

    fun snapFloatingWindow(windowId: String, leftHalf: Boolean, stageW: Float, stageH: Float) {
        _uiState.update { state ->
            state.copy(
                floatingWindows = state.floatingWindows.map { win ->
                    if (win.id == windowId) QazWindowManagerHelper.snapHalf(win, leftHalf, stageW, stageH) else win
                }
            )
        }
    }

    fun closeFloatingWindow(windowId: String) {
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        _uiState.update { state ->
            val remaining = state.floatingWindows.filterNot { it.id == windowId }
            val nextFocus = remaining.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.id
            state.copy(floatingWindows = remaining, focusedWindowId = nextFocus)
        }
    }

    fun cascadeFloatingWindows() {
        _uiState.update { state ->
            state.copy(floatingWindows = QazWindowManagerHelper.cascade(state.floatingWindows))
        }
    }

    fun tileFloatingWindows(stageW: Float, stageH: Float) {
        _uiState.update { state ->
            state.copy(
                floatingWindows = QazWindowManagerHelper.snapWithLayout(
                    windows = state.floatingWindows,
                    layout = state.win11Config.snapLayout,
                    stageWidthDp = stageW,
                    stageHeightDp = stageH,
                )
            )
        }
    }

    fun minimizeAllFloatingWindows() {
        _uiState.update { state ->
            state.copy(
                floatingWindows = state.floatingWindows.map { it.copy(isMinimized = true) },
                focusedWindowId = null,
                currentRoute = DesktopRoute.DESKTOP,
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun setWindowTierOverride(windowId: String, tier: IsolationTier) {
        _uiState.update { state ->
            state.copy(floatingWindows = QazWindowManagerHelper.setTierOverride(state.floatingWindows, windowId, tier))
        }
        switchActiveTabTier(tier, lockManualChoice = true)
    }

    fun setWindowGroup(windowId: String, groupTag: String) {
        _uiState.update { state ->
            state.copy(floatingWindows = QazWindowManagerHelper.setGroup(state.floatingWindows, windowId, groupTag))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun minimizeWindowGroup(groupTag: String) {
        _uiState.update { state ->
            val updated = QazWindowManagerHelper.minimizeGroup(state.floatingWindows, groupTag)
            val nextFocus = updated.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.id
            state.copy(floatingWindows = updated, focusedWindowId = nextFocus)
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun restoreWindowGroup(groupTag: String) {
        _uiState.update { state ->
            val updated = QazWindowManagerHelper.restoreGroup(state.floatingWindows, groupTag)
            val topInGroup = updated
                .filter { !it.isMinimized && it.groupTag.equals(groupTag, ignoreCase = true) }
                .maxByOrNull { it.zIndex }?.id
                ?: state.focusedWindowId
            state.copy(floatingWindows = updated, focusedWindowId = topInGroup)
        }
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
    }

    fun openLinuxApp(kind: LinuxAppKind) {
        _uiState.update { it.copy(activeLinuxApp = kind) }
        viewModelScope.launch { prefsRepo.setActiveLinuxAppId(kind.id) }
        if (_uiState.value.preferences.freeformModeEnabled) {
            openFloatingWindow(DesktopRoute.LINUX_SUITE, kind)
        } else {
            navigateTo(DesktopRoute.LINUX_SUITE, openAsFreeform = false)
            applyProtectionPolicy(DesktopRoute.LINUX_SUITE, kind)
        }
    }

    fun closeWindowRoute(route: DesktopRoute) {
        if (route == DesktopRoute.DESKTOP) return
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        var nextRoute = DesktopRoute.DESKTOP
        var remaining: List<DesktopRoute> = listOf(DesktopRoute.DESKTOP)
        _uiState.update { state ->
            remaining = state.openWindows.filterNot { it == route }.ifEmpty { listOf(DesktopRoute.DESKTOP) }
            nextRoute = if (state.currentRoute == route) remaining.last() else state.currentRoute
            state.copy(
                openWindows = remaining,
                currentRoute = nextRoute,
                floatingWindows = state.floatingWindows.filterNot { it.route == route },
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        viewModelScope.launch {
            prefsRepo.setWorkspaceNavigation(nextRoute.name, remaining.map { it.name })
        }
    }

    fun launchDesktopApp(app: DesktopAppEntity) {
        recordRecentAppLaunch(app.appId)
        _uiState.update {
            it.copy(
                openFolderId = null,
                appLibraryOpen = false,
                accessibilityAnnouncement = "Opened ${app.name}",
            )
        }
        when (AppCategory.entries.firstOrNull { it.name == app.category }) {
            AppCategory.SYSTEM, AppCategory.PACKAGE -> {
                if (app.launchTarget.startsWith("FOUNDRY_TASKER:")) {
                    val token = app.launchTarget.removePrefix("FOUNDRY_TASKER:")
                    val matchedFeature = com.example.qaz.companion.QazAiTaskerFeatureId.fromKeyOrNull(token)
                        ?: com.example.qaz.companion.QazAiTaskerFeatureId.fromDesktopAppIdOrNull(app.appId)
                    _uiState.update { state ->
                        val nextFeat = matchedFeature ?: state.companionState.activeTaskerFeature
                        state.copy(
                            companionState = state.companionState.copy(
                                activeTaskerFeature = nextFeat,
                                taskerAutoExpandFoundry = true,
                                statusBanner = "QAZ AI Foundry · AI Tasker: ${nextFeat.title} (${nextFeat.externalCollaboratorModels.first()})",
                            )
                        )
                    }
                    navigateTo(DesktopRoute.QAZ_COMPANION)
                    return
                }
                val linuxMatch = LinuxAppKind.entries.firstOrNull {
                    it.name.equals(app.launchTarget, ignoreCase = true)
                }
                if (linuxMatch != null) {
                    openLinuxApp(linuxMatch)
                } else {
                    val route = DesktopRoute.entries.firstOrNull { it.name == app.launchTarget }
                        ?: DesktopRoute.TERMINAL
                    navigateTo(route)
                }
            }
            AppCategory.X11_APP -> {
                val kind = X11AppKind.entries.firstOrNull { it.name == app.launchTarget }
                    ?: X11AppKind.XCLOCK
                x11Server.launchWindow(kind)
                navigateTo(DesktopRoute.X11_DISPLAY)
            }
            AppCategory.LINUX_APP -> {
                val kind = LinuxAppKind.entries.firstOrNull { it.name == app.launchTarget || it.id == app.appId }
                    ?: LinuxAppKind.HTOP
                openLinuxApp(kind)
            }
            AppCategory.ANDROID_SHORTCUT -> launchAndroidTarget(app.launchTarget, app.name)
            null -> navigateTo(DesktopRoute.TERMINAL)
        }
    }

    private fun recordRecentAppLaunch(appId: String) {
        val current = _uiState.value.recentAppIds
        val updated = (listOf(appId) + current.filterNot { it == appId }).take(6)
        _uiState.update { it.copy(recentAppIds = updated) }
        viewModelScope.launch { prefsRepo.setRecentAppIds(updated) }
    }

    fun launchAndroidTarget(target: String, label: String) {
        val intent = QazShortcutCatalog.buildLaunchIntent(target)
        if (intent == null) {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            val err = "Invalid or blocked shortcut target for \"$label\". Only https://, http://, geo:, tel:, mailto:, and curated Android intents are permitted."
            _uiState.update { it.copy(lastAppLaunchError = err) }
            postToast("Invalid shortcut target for $label")
            return
        }
        runCatching {
            appContext.startActivity(intent)
            _uiState.update { it.copy(lastAppLaunchError = null) }
            audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        }.onFailure {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            val err = "No installed Android app could handle \"$label\" ($target). You can safely return to the QAZ Desktop."
            _uiState.update { it.copy(lastAppLaunchError = err) }
            postToast("No Android app found to handle \"$label\".")
        }
    }

    fun dismissAppLaunchError() {
        _uiState.update { it.copy(lastAppLaunchError = null) }
    }

    fun returnToDesktopFromLaunchError() {
        _uiState.update { it.copy(lastAppLaunchError = null, appLibraryOpen = false, androidTrayOpen = false) }
        navigateTo(DesktopRoute.DESKTOP)
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun postToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    // Terminal Tabs & PTY Control
    fun createTerminalTab(tier: IsolationTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel)) {
        val nextNum = _uiState.value.terminalTabs.size + 1
        val entity = TerminalSessionEntity(
            sessionId = "tab_${UUID.randomUUID().toString().take(8)}",
            title = "Shell $nextNum",
            tierLevel = tier.level,
            workingDirectory = "",
            transcriptTail = "",
            commandHistory = "",
            isActive = true,
            lastUpdatedMs = System.currentTimeMillis(),
        )
        startPtyForEntity(entity)
        _uiState.update {
            it.copy(
                activeTabId = entity.sessionId,
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        viewModelScope.launch(Dispatchers.IO) {
            db.terminalSessionDao().upsert(entity)
            db.terminalSessionDao().setActiveSession(entity.sessionId)
            prefsRepo.setActiveTabId(entity.sessionId)
            prefsRepo.setActiveTierLevel(tier.level)
        }
    }

    fun selectTerminalTab(sessionId: String) {
        val selectedTab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == sessionId }
        _uiState.update {
            it.copy(
                activeTabId = sessionId,
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.terminalSessionDao().setActiveSession(sessionId)
            prefsRepo.setActiveTabId(sessionId)
            if (selectedTab != null) prefsRepo.setActiveTierLevel(selectedTab.tier.level)
        }
        persistSessionAsync(sessionId)
        audioEngine.play(QazSoundEffect.TERMINAL_FOCUS)
    }

    fun renameTerminalTab(sessionId: String, newTitle: String) {
        val clean = newTitle.trim().take(24)
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == sessionId) it.copy(title = clean) else it
                },
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        persistSessionAsync(sessionId)
    }

    fun closeTerminalTab(sessionId: String) {
        val tabs = _uiState.value.terminalTabs
        val closingTab = tabs.firstOrNull { it.sessionId == sessionId }
        if (tabs.size <= 1) {
            restartTerminalTab(sessionId)
            return
        }
        pendingPersistJobs.remove(sessionId)?.cancel()
        liveSessions.remove(sessionId)?.close()
        streamFilters.remove(sessionId)
        val remaining = tabs.filterNot { it.sessionId == sessionId }
        val nextActive = if (_uiState.value.activeTabId == sessionId) remaining.last().sessionId else _uiState.value.activeTabId
        val nextTab = remaining.firstOrNull { it.sessionId == nextActive }
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                terminalTabs = remaining,
                activeTabId = nextActive,
                closedTerminalTabs = if (closingTab != null) (it.closedTerminalTabs + closingTab).takeLast(5) else it.closedTerminalTabs,
                workspacePersistedAtMs = now,
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        viewModelScope.launch(Dispatchers.IO) {
            db.terminalSessionDao().deleteById(sessionId)
            db.terminalSessionDao().setActiveSession(nextActive)
            prefsRepo.setActiveTabId(nextActive)
            if (nextTab != null) prefsRepo.setActiveTierLevel(nextTab.tier.level)
        }
    }

    fun restoreLastClosedTerminalTab() {
        val lastClosed = _uiState.value.closedTerminalTabs.lastOrNull() ?: return
        val restoredEntity = TerminalSessionEntity(
            sessionId = "tab_${UUID.randomUUID().toString().take(8)}",
            title = lastClosed.title,
            tierLevel = lastClosed.tier.level,
            workingDirectory = lastClosed.workingDirectory,
            transcriptTail = lastClosed.transcript,
            commandHistory = lastClosed.history.joinToString("\n"),
            isActive = true,
            lastUpdatedMs = System.currentTimeMillis(),
        )
        startPtyForEntity(restoredEntity)
        _uiState.update { state ->
            state.copy(
                closedTerminalTabs = state.closedTerminalTabs.dropLast(1),
                activeTabId = restoredEntity.sessionId,
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        postToast("Restored closed tab '${lastClosed.title}'")
    }

    fun setTerminalScrollbackCap(maxLines: Int) {
        val clamped = maxLines.coerceIn(200, 10_000)
        _uiState.update { state ->
            state.copy(
                terminalMaxScrollbackLines = clamped,
                terminalTabs = state.terminalTabs.map { tab ->
                    val lines = tab.transcript.lines()
                    if (lines.size > clamped) tab.copy(transcript = lines.takeLast(clamped).joinToString("\n")) else tab
                },
            )
        }
        postToast("Terminal scrollback cap: $clamped lines")
    }

    fun setCustomProgrammerKeysCsv(csv: String) {
        val clean = csv.trim().ifEmpty { "|,/,\\,-,_,=,:,.,~,(,),[,],{,}" }
        _uiState.update { it.copy(customProgrammerKeysCsv = clean) }
        postToast("Updated custom key deck")
    }

    fun runWorkbenchTaskPreset(preset: com.example.qaz.engines.ProjectTaskPreset) {
        var targetTabId = _uiState.value.activeTabId
        if (targetTabId.isBlank()) {
            createTerminalTab(preset.tier)
            targetTabId = _uiState.value.activeTabId
        } else {
            switchActiveTabTier(preset.tier, lockManualChoice = true)
            updateTabWorkingDirectory(targetTabId, preset.workingDir)
        }
        navigateTo(DesktopRoute.TERMINAL)
        sendTerminalCommand(preset.command, targetTabId)
    }

    fun restartTerminalTab(sessionId: String) {
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == sessionId } ?: return
        pendingPersistJobs.remove(sessionId)?.cancel()
        liveSessions.remove(sessionId)?.close()
        streamFilters.remove(sessionId)
        _uiState.update { state ->
            state.copy(terminalTabs = state.terminalTabs.filterNot { it.sessionId == sessionId })
        }
        val now = System.currentTimeMillis()
        val entity = TerminalSessionEntity(
            sessionId = tab.sessionId,
            title = tab.title,
            tierLevel = tab.tier.level,
            workingDirectory = tab.workingDirectory,
            transcriptTail = "",
            commandHistory = tab.history.joinToString("\n"),
            isActive = true,
            lastUpdatedMs = now,
        )
        startPtyForEntity(entity)
        _uiState.update { it.copy(activeTabId = sessionId, workspacePersistedAtMs = now) }
        persistSessionAsync(sessionId)
    }

    fun switchActiveTabTier(tier: IsolationTier, lockManualChoice: Boolean = false) {
        val tabId = _uiState.value.activeTabId
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId }
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == tabId) it.copy(tier = tier) else it
                },
                protectionNotice = if (lockManualChoice) {
                    "User Choice Lock · ${tier.shortTitle} manually pinned"
                } else state.protectionNotice,
                workspacePersistedAtMs = now,
            )
        }
        viewModelScope.launch {
            prefsRepo.setActiveTierLevel(tier.level)
            if (lockManualChoice) prefsRepo.setTierSelectionMode(TierSelectionMode.MANUAL.name)
        }
        if (tab != null) {
            val tierDir = IsolationPolicyGuard.resolveTierRoot(appContext, tier)
            liveSessions[tabId]?.sendLine("cd \"${tierDir.absolutePath}\" && export QAZ_TIER=${tier.level}")
            appendToTabTranscript(tabId, "\n[Switched workspace to ${tier.shortTitle} (${tier.dirName})]\n")
            persistSessionAsync(tabId)
            if (tab.tier != tier) audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        }
    }

    fun setTierSelectionMode(mode: TierSelectionMode) {
        viewModelScope.launch { prefsRepo.setTierSelectionMode(mode.name) }
        val route = _uiState.value.floatingWindows
            .firstOrNull { it.id == _uiState.value.focusedWindowId }?.route
            ?: _uiState.value.currentRoute
        val linuxApp = _uiState.value.floatingWindows
            .firstOrNull { it.id == _uiState.value.focusedWindowId }?.linuxApp
            ?: _uiState.value.activeLinuxApp
        val manualTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel)
        val effective = TierProtectionPolicy.resolveEffectiveTier(mode, manualTier, route, linuxApp)
        _uiState.update {
            it.copy(protectionNotice = TierProtectionPolicy.protectionReasonFor(mode, effective, route, linuxApp))
        }
        if (mode == TierSelectionMode.AUTO) {
            switchActiveTabTier(effective, lockManualChoice = false)
        }
    }

    fun setUiLayoutMode(mode: UiLayoutMode) {
        viewModelScope.launch { prefsRepo.setUiLayoutMode(mode.name) }
    }

    fun setFreeformModeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFreeformModeEnabled(enabled) }
    }

    fun onSafAudioPicked(uri: Uri?) {
        if (uri == null) return
        val name = SafWorkspaceRepository.resolveDisplayName(appContext, uri)
        mediaEngine.addSafAudioTrack(uri, name)
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Added \"$name\" to SkullGems v1.0 queue")
    }

    fun onSafAudioBatchPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val added = mediaEngine.addSafAudioBatch(uris)
        if (added > 0) {
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Added $added audio file(s) to SkullGems v1.0 queue")
        } else {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            postToast("No playable audio tracks detected in selection.")
        }
    }

    fun onSafMusicFolderPicked(treeUri: Uri?) {
        if (treeUri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val res = mediaEngine.scanSafAudioFolder(treeUri)
            res.onSuccess { count ->
                if (count > 0) {
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    postToast("Loaded $count audio file(s) from SAF folder")
                } else {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("No supported audio files found inside selected folder.")
                }
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Folder scan error: ${err.message}")
            }
        }
    }

    fun onSafM3uPlaylistPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val name = SafWorkspaceRepository.resolveDisplayName(appContext, uri)
            val rawText = runCatching {
                appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (rawText.isNullOrBlank()) {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Unable to read M3U playlist \"$name\".")
                return@launch
            }
            val count = mediaEngine.importM3uContent(rawText, name)
            if (count > 0) {
                audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                postToast("Imported $count track(s) from \"$name\"")
            } else {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("No new M3U entries found in \"$name\".")
            }
        }
    }

    fun audioMixerSnapshot(): Map<com.example.qaz.core.QazAudioBus, com.example.qaz.core.QazAudioBusState> =
        audioEngine.mixerSnapshot()

    fun toggleAudioBusMute(bus: com.example.qaz.core.QazAudioBus) {
        val nextMuted = !audioEngine.isBusMuted(bus)
        audioEngine.setBusMuted(bus, nextMuted)
        postToast("${bus.label} bus ${if (nextMuted) "muted" else "unmuted"}")
    }

    fun setAudioBusGain(bus: com.example.qaz.core.QazAudioBus, gain: Float) {
        audioEngine.setBusGain(bus, gain)
    }

    fun previewAuthoredSoundCue(effect: QazSoundEffect): com.example.qaz.core.QazAudioPlayDecision =
        audioEngine.playWithPolicy(effect, bypassDebounce = true)

    fun activeWorkspaceRootForTier(tier: IsolationTier): File =
        IsolationPolicyGuard.resolveTierRoot(appContext, tier)

    /**
     * Handles inbound Android `ACTION_VIEW` / `ACTION_SEND` intents via [com.example.qaz.engines.QazInboundIntentRouter]
     * without requesting broad storage permissions (FM-02).
     */
    fun handleInboundIntent(intent: Intent?): Boolean {
        return when (val action = com.example.qaz.engines.QazInboundIntentRouter.parseIntent(appContext, intent)) {
            is com.example.qaz.engines.QazInboundIntentAction.OpenAudioUri -> {
                mediaEngine.addSafAudioTrack(action.uri, action.displayName)
                navigateTo(DesktopRoute.MEDIA_PLAYER, openAsFreeform = false)
                postToast("Opened shared audio: ${action.displayName}")
                true
            }
            is com.example.qaz.engines.QazInboundIntentAction.ImportM3uPlaylist -> {
                onSafM3uPlaylistPicked(action.uri)
                navigateTo(DesktopRoute.MEDIA_PLAYER, openAsFreeform = false)
                true
            }
            is com.example.qaz.engines.QazInboundIntentAction.ImportSharedCodeOrText -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val tier4Root = IsolationPolicyGuard.resolveTierRoot(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
                    val relPath = "inbox/${action.fileName}"
                    com.example.qaz.engines.QazWorkspaceIdentityRegistry.atomicSaveWithBackup(
                        workspaceRoot = tier4Root,
                        relativePath = relPath,
                        content = action.content,
                    )
                    if (action.openInPythonLab) {
                        updatePythonSource(action.content)
                    } else {
                        openInVim(IsolationTier.TIER_4_PYTHON_STORAGE, relPath)
                    }
                }
                val destination = if (action.openInPythonLab) {
                    DesktopRoute.PYTHON_CONTAINER
                } else {
                    DesktopRoute.VIM_EDITOR
                }
                navigateTo(destination, openAsFreeform = false)
                postToast("Imported ${action.fileName} to Tier 4 inbox")
                true
            }
            is com.example.qaz.engines.QazInboundIntentAction.Ignored -> false
        }
    }

    private fun startPtyForEntity(entity: TerminalSessionEntity) {
        val tier = IsolationTier.fromLevel(entity.tierLevel)
        val homeDir = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_2_TERMINAL_SHELL)
        val rcFile = File(homeDir, ".qazrc")
        val workDir = QazTerminalHome.tierDir(appContext, tier)
        val filter = AnsiStreamFilter()
        streamFilters[entity.sessionId] = filter

        val restoredHeader = if (entity.transcriptTail.isNotBlank()) {
            "[Restored persistent session · ${tier.shortTitle}]\n${entity.transcriptTail}\n--- live shell ---\n"
        } else ""

        lateinit var pty: QazPtySession
        pty = QazPtySession(
            onOutput = { chunk ->
                val cleaned = filter.append(chunk)
                if (filter.consumeClearFlag()) {
                    replaceTabTranscript(entity.sessionId, cleaned)
                } else if (cleaned.isNotEmpty()) {
                    appendToTabTranscript(entity.sessionId, cleaned)
                }
            },
            onState = { status ->
                _uiState.update { state ->
                    state.copy(
                        terminalTabs = state.terminalTabs.map {
                            if (it.sessionId == entity.sessionId) it.copy(statusLine = status) else it
                        }
                    )
                }
            },
        )
        liveSessions[entity.sessionId] = pty

        val uiTab = TerminalTabUiState(
            sessionId = entity.sessionId,
            title = entity.title,
            tier = tier,
            workingDirectory = entity.workingDirectory,
            statusLine = "BOOTING",
            engineLabel = pty.engineModeLabel,
            transcript = restoredHeader,
            history = entity.commandHistory.split("\n").filter { it.isNotBlank() },
        )
        _uiState.update { state ->
            val filtered = state.terminalTabs.filterNot { it.sessionId == entity.sessionId }
            state.copy(terminalTabs = filtered + uiTab)
        }
        pty.start(home = homeDir, rcFile = rcFile, workingDir = workDir)
    }

    fun sendTerminalCommand(rawCommand: String, tabId: String = _uiState.value.activeTabId) {
        val state = _uiState.value
        val targetTabIds = if (state.terminalBroadcastMode && state.terminalTabs.size > 1) {
            state.terminalTabs.map { it.sessionId }
        } else {
            listOf(tabId)
        }
        targetTabIds.forEach { targetId ->
            dispatchCommandToTab(rawCommand, targetId)
        }
    }

    private fun dispatchCommandToTab(rawCommand: String, tabId: String) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) {
            liveSessions[tabId]?.sendLine("")
            return
        }
        val currentTab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId }
        val updatedHistory = ((currentTab?.history ?: emptyList()) + cmd).distinct().takeLast(40)
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == tabId) it.copy(history = updatedHistory) else it
                }
            )
        }
        if (_uiState.value.preferences.terminalSessionLogging) {
            val tabTitle = currentTab?.title ?: "Shell"
            val tabTier = currentTab?.tier ?: IsolationTier.TIER_2_TERMINAL_SHELL
            viewModelScope.launch(Dispatchers.IO) {
                QazTerminalSessionLogger.recordInput(
                    context = appContext,
                    sessionId = tabId,
                    tabTitle = tabTitle,
                    tier = tabTier,
                    command = cmd,
                )
            }
        }

        val chained = splitChainedCommands(cmd)
        if (chained.size > 1) {
            chained.forEach { seg ->
                if (!handleBuiltinTerminalCommand(seg, tabId)) {
                    appendToTabTranscript(tabId, "\n$ $seg\n")
                    val sent = liveSessions[tabId]?.sendLine(seg) ?: false
                    if (!sent) {
                        appendToTabTranscript(tabId, "[Session inactive — tap Restart to respawn PTY]\n")
                        audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    }
                }
            }
            persistSessionAsync(tabId)
            return
        }

        if (handleBuiltinTerminalCommand(cmd, tabId)) {
            persistSessionAsync(tabId)
            return
        }

        appendToTabTranscript(tabId, "\n$ $cmd\n")
        val sent = liveSessions[tabId]?.sendLine(cmd) ?: false
        if (!sent) {
            appendToTabTranscript(tabId, "[Session inactive — tap Restart to respawn PTY]\n")
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
        }
        persistSessionAsync(tabId)
    }

    private fun splitChainedCommands(raw: String): List<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val firstWord = trimmed.split(Regex("\\s+")).firstOrNull()?.lowercase().orEmpty()
        if (
            firstWord == "python" ||
            firstWord == "python3" ||
            firstWord == "repl" ||
            firstWord == "pyrepl" ||
            firstWord == "python-repl" ||
            firstWord == "echo" ||
            firstWord == "alias"
        ) {
            return listOf(trimmed)
        }
        val segments = mutableListOf<String>()
        val sb = StringBuilder()
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i < trimmed.length) {
            val c = trimmed[i]
            when {
                c == '\'' && !inDouble -> { inSingle = !inSingle; sb.append(c) }
                c == '"' && !inSingle -> { inDouble = !inDouble; sb.append(c) }
                !inSingle && !inDouble && c == ';' -> {
                    val s = sb.toString().trim()
                    if (s.isNotEmpty()) segments += s
                    sb.clear()
                }
                !inSingle && !inDouble && c == '&' && i + 1 < trimmed.length && trimmed[i + 1] == '&' -> {
                    val s = sb.toString().trim()
                    if (s.isNotEmpty()) segments += s
                    sb.clear()
                    i++
                }
                else -> sb.append(c)
            }
            i++
        }
        val tail = sb.toString().trim()
        if (tail.isNotEmpty()) segments += tail
        return segments.ifEmpty { listOf(trimmed) }
    }

    fun sendControlSignal(asciiCode: Int, tabId: String = _uiState.value.activeTabId) {
        liveSessions[tabId]?.sendControl(asciiCode)
        if (_uiState.value.preferences.terminalSessionLogging) {
            val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId }
            val signalLabel = when (asciiCode) {
                3 -> "SIGINT (^C)"
                4 -> "EOF (^D)"
                27 -> "ESC"
                else -> "ASCII_$asciiCode"
            }
            viewModelScope.launch(Dispatchers.IO) {
                QazTerminalSessionLogger.recordControlSignal(
                    context = appContext,
                    sessionId = tabId,
                    tabTitle = tab?.title ?: "Shell",
                    tier = tab?.tier ?: IsolationTier.TIER_2_TERMINAL_SHELL,
                    signalLabel = signalLabel,
                )
            }
        }
        if (asciiCode == 3) appendToTabTranscript(tabId, "^C\n")
        if (asciiCode == 4) appendToTabTranscript(tabId, "^D\n")
        if (asciiCode == 12) replaceTabTranscript(tabId, "")
        audioEngine.play(QazSoundEffect.TERMINAL_BELL)
    }

    fun sendTabKey(tabId: String = _uiState.value.activeTabId) {
        liveSessions[tabId]?.sendTab()
    }

    private fun updateTabWorkingDirectory(tabId: String, relativeCwd: String) {
        val normalized = relativeCwd.trim().trim('/')
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == tabId) it.copy(workingDirectory = normalized) else it
                }
            )
        }
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId } ?: return
        val baseDir = IsolationPolicyGuard.resolveTierRoot(appContext, tab.tier)
        val target = if (normalized.isEmpty()) baseDir else File(baseDir, normalized)
        if (target.isDirectory) {
            liveSessions[tabId]?.sendLine("cd \"${target.absolutePath}\"")
        }
    }

    private fun handleBuiltinTerminalCommand(cmd: String, tabId: String): Boolean {
        val state = _uiState.value
        val tab = state.terminalTabs.firstOrNull { it.sessionId == tabId }
        val activeTier = tab?.tier ?: IsolationTier.TIER_2_TERMINAL_SHELL
        val manifest = state.companionState.loadedManifest
        val llmSummary = manifest?.let { "${it.fileName} (${it.format.label}, valid=${it.isValidHeader})" }
            ?: "No local model loaded"
        val activeTheme = TerminalColorTheme.fromNameOrDefault(state.preferences.terminalColorTheme)
        val outcome = QazTerminalBuiltins.evaluate(
            context = appContext,
            cmd = cmd,
            activeTier = activeTier,
            engineLabel = tab?.engineLabel ?: "QAZ Rootless SH",
            x11State = state.x11State,
            bridgeStatus = state.bridgeStatus,
            allApps = state.allApps,
            plugins = state.plugins,
            volumeMounts = state.volumeMounts,
            offlineLlmSummary = llmSummary,
            audioPackLabel = audioEngine.packTheme.label,
            deviceSnapshot = state.deviceSnapshot,
            localLlmServerUrl = state.companionState.localServerUrl,
            relativeCwd = tab?.workingDirectory.orEmpty(),
            activeTheme = activeTheme,
            aliases = terminalAliases.toMap(),
            offlineOnlyMode = state.preferences.offlineOnlyMode,
            wirelessDebugAuth = state.wirelessDebugAuth,
        )
        if (!outcome.handled) return false
        if (outcome.output.isNotEmpty()) appendToTabTranscript(tabId, outcome.output)
        when (val act = outcome.action) {
            BuiltinAction.None -> Unit
            BuiltinAction.ClearTranscript -> replaceTabTranscript(tabId, "")
            is BuiltinAction.SwitchTier -> switchActiveTabTier(act.tier)
            is BuiltinAction.SetPackage -> setPackageInstalled(act.app, installed = act.install)
            is BuiltinAction.LaunchX11 -> {
                x11Server.launchWindow(act.app)
                navigateTo(DesktopRoute.X11_DISPLAY)
            }
            is BuiltinAction.OpenVim -> {
                openInVim(act.tier, act.path)
                navigateTo(DesktopRoute.VIM_EDITOR)
            }
            is BuiltinAction.LaunchRoute -> navigateTo(act.route)
            is BuiltinAction.LaunchLinuxApp -> openLinuxApp(act.app)
            is BuiltinAction.PingHost -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val result = NetworkConnectivityProbe.pingHost(act.target)
                    appendToTabTranscript(tabId, "$result\n")
                }
            }
            is BuiltinAction.CurlUrl -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val resp = LinuxToolkitEngine.executeCurl(act.url)
                    val formatted = buildString {
                        if (resp.error != null) {
                            appendLine("curl error (${resp.elapsedMs}ms): ${resp.error}")
                        } else {
                            appendLine("HTTP ${resp.statusCode} (${resp.elapsedMs}ms)")
                            if (resp.headersSummary.isNotBlank()) appendLine(resp.headersSummary)
                            appendLine("--- body ---")
                            appendLine(resp.bodyPreview.take(1200))
                        }
                    }
                    appendToTabTranscript(tabId, formatted)
                }
            }
            is BuiltinAction.ProbeLoopbackLlm -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val base = _uiState.value.companionState
                    val probeState = if (act.url != null) base.copy(localServerUrl = act.url) else base
                    val probeRes = QazCompanionCoordinator.probeLoopback(probeState)
                    _uiState.update { it.copy(companionState = probeRes.nextCompanionState) }
                    appendToTabTranscript(tabId, "${probeRes.statusMsg}\n")
                }
            }
            BuiltinAction.ScanLoopbackPorts -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val scanRes = QazCompanionCoordinator.autoScanLoopbackDrivers(_uiState.value.companionState)
                    _uiState.update { it.copy(companionState = scanRes.nextCompanionState) }
                    appendToTabTranscript(tabId, "${scanRes.statusMsg}\n")
                }
            }
            BuiltinAction.SelfTestLoopbackLlm -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val testRes = QazCompanionCoordinator.runBridgeSelfTest(appContext, _uiState.value.companionState)
                    _uiState.update { it.copy(companionState = testRes.nextCompanionState) }
                    appendToTabTranscript(tabId, "${testRes.statusMsg}\n")
                }
            }
            BuiltinAction.InstallStarterPersona -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val outcomePersona = QazCompanionCoordinator.installStarterJsonPersona(
                        context = appContext,
                        currentState = _uiState.value.companionState,
                    )
                    _uiState.update { it.copy(companionState = outcomePersona.nextCompanionState) }
                    appendToTabTranscript(tabId, "${outcomePersona.statusMsg}\n")
                }
            }
            is BuiltinAction.UpdateCwd -> updateTabWorkingDirectory(tabId, act.workingDirectory)
            is BuiltinAction.SwitchTerminalTheme -> setTerminalColorTheme(act.theme)
            is BuiltinAction.SetAlias -> {
                terminalAliases[act.name] = act.command
            }
            is BuiltinAction.AskOfflineLlm -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val snapshotState = _uiState.value
                    val outcomeLlm = QazCompanionCoordinator.evaluatePrompt(
                        context = appContext,
                        prompt = act.prompt,
                        currentState = snapshotState.companionState,
                        activeTier = activeTier,
                        ptyCount = snapshotState.terminalTabs.size,
                        mountedCount = snapshotState.volumeMounts.size,
                        trackTitle = snapshotState.mediaState.currentTrack?.title,
                        deviceSnapshot = snapshotState.deviceSnapshot,
                        activeRouteName = snapshotState.currentRoute.title,
                        recentTerminalTail = snapshotState.terminalTabs
                            .firstOrNull { it.sessionId == tabId }
                            ?.transcript
                            ?.takeLast(600),
                    )
                    val reply = outcomeLlm.nextCompanionState.messages.lastOrNull()?.text
                        ?: "(no offline response)"
                    _uiState.update { it.copy(companionState = outcomeLlm.nextCompanionState) }
                    appendToTabTranscript(tabId, "\n[QAZ Companion]: $reply\n")
                }
            }
            is BuiltinAction.SkullGemsControl -> {
                when (act.subcommand) {
                    "play" -> {
                        mediaEngine.playCurrent()
                        val t = mediaEngine.state.value.currentTrack?.title ?: "No track"
                        appendToTabTranscript(tabId, "\n[SkullGems v1.0] Playing: $t\n")
                    }
                    "pause" -> {
                        mediaEngine.pause()
                        appendToTabTranscript(tabId, "\n[SkullGems v1.0] Paused playback.\n")
                    }
                    "next" -> {
                        mediaEngine.nextTrack()
                        val t = mediaEngine.state.value.currentTrack?.title ?: "No track"
                        appendToTabTranscript(tabId, "\n[SkullGems v1.0] Next track: $t\n")
                    }
                    "prev" -> {
                        mediaEngine.prevTrack()
                        val t = mediaEngine.state.value.currentTrack?.title ?: "No track"
                        appendToTabTranscript(tabId, "\n[SkullGems v1.0] Previous track: $t\n")
                    }
                    "eq" -> {
                        val query = act.arg.orEmpty().trim()
                        val matched = com.example.qaz.engines.EqPreset.entries.firstOrNull {
                            it.name.equals(query, ignoreCase = true) ||
                                it.label.equals(query, ignoreCase = true) ||
                                it.label.startsWith(query, ignoreCase = true)
                        }
                        if (matched == null) {
                            val presets = com.example.qaz.engines.EqPreset.entries.joinToString(", ") { it.label }
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Unknown EQ preset '$query'. Available: $presets\n")
                        } else {
                            mediaEngine.applyEqPreset(matched)
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] EQ preset -> ${matched.label}\n")
                        }
                    }
                    "viz" -> {
                        val query = act.arg.orEmpty().trim()
                        val matched = com.example.qaz.model.VisualizerStyle.entries.firstOrNull {
                            it.name.equals(query, ignoreCase = true) ||
                                it.label.contains(query, ignoreCase = true)
                        }
                        if (matched == null) {
                            val styles = com.example.qaz.model.VisualizerStyle.entries.joinToString(", ") { it.label }
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Visualizers: $styles\n")
                        } else {
                            mediaEngine.setVisualizerStyle(matched)
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Visualizer -> ${matched.label}\n")
                        }
                    }
                    "skin" -> {
                        val query = act.arg.orEmpty().trim()
                        val matched = com.example.qaz.model.SkullGemsSkin.entries.firstOrNull {
                            it.name.equals(query, ignoreCase = true) ||
                                it.label.contains(query, ignoreCase = true)
                        }
                        if (matched == null) {
                            val skins = com.example.qaz.model.SkullGemsSkin.entries.joinToString(", ") { it.label }
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Skins: $skins\n")
                        } else {
                            mediaEngine.setSkin(matched)
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Skin -> ${matched.label}\n")
                        }
                    }
                    "wav" -> {
                        mediaEngine.bounceCurrentTrackToWav().fold(
                            onSuccess = { f -> appendToTabTranscript(tabId, "\n[SkullGems v1.0] Bounced WAV -> ${f.name}\n") },
                            onFailure = { e -> appendToTabTranscript(tabId, "\n[SkullGems v1.0] Bounce failed: ${e.message}\n") },
                        )
                    }
                    "m3u" -> {
                        mediaEngine.exportQueueToM3u().fold(
                            onSuccess = { f -> appendToTabTranscript(tabId, "\n[SkullGems v1.0] Exported M3U8 -> ${f.name}\n") },
                            onFailure = { e -> appendToTabTranscript(tabId, "\n[SkullGems v1.0] Export failed: ${e.message}\n") },
                        )
                    }
                    "fav" -> {
                        val tid = mediaEngine.state.value.currentTrack?.id
                        if (tid != null) {
                            mediaEngine.toggleFavorite(tid)
                            val marked = tid in mediaEngine.state.value.favoriteIds
                            appendToTabTranscript(tabId, "\n[SkullGems v1.0] Favorite -> ${if (marked) "★ Added" else "Removed"}\n")
                        }
                    }
                    else -> {
                        val ms = mediaEngine.state.value
                        val t = ms.currentTrack?.title ?: "None"
                        appendToTabTranscript(
                            tabId,
                            "\n[SkullGems v1.0] ${if (ms.isPlaying) "PLAYING" else "PAUSED/STOPPED"} · $t · Skin=${ms.skin.label} · Viz=${ms.visualizerStyle.label} · EQ=${ms.activePresetName} · Speed=${ms.playbackSpeed}x\n"
                        )
                    }
                }
            }
            is BuiltinAction.DnsLookup -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val result = runCatching {
                        val addrs = java.net.InetAddress.getAllByName(act.host)
                        if (addrs.isEmpty()) {
                            "No DNS records returned for ${act.host}"
                        } else {
                            buildString {
                                appendLine("=== DNS ${act.host} (${addrs.size} record(s)) ===")
                                addrs.forEach { addr ->
                                    appendLine("  ${addr.hostAddress ?: "?"} (${addr.canonicalHostName})")
                                }
                            }.trimEnd()
                        }
                    }.getOrElse { err ->
                        "qaz-dns: failed to resolve '${act.host}': ${err.message ?: err.javaClass.simpleName}"
                    }
                    appendToTabTranscript(tabId, "$result\n")
                }
            }
            is BuiltinAction.InspectTlsEndpoint -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val report = com.example.qaz.engines.QazSecDevWorkbench.inspectTlsEndpoint(act.target)
                    appendToTabTranscript(tabId, "$report\n")
                }
            }
            is BuiltinAction.AuditHttpHeaders -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val report = com.example.qaz.engines.QazSecDevWorkbench.auditHttpSecurityHeaders(act.url)
                    appendToTabTranscript(tabId, "$report\n")
                }
            }
            is BuiltinAction.ImportWorkspaceLlm -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val home = QazTerminalHome.rootDir(appContext).canonicalFile
                    val directCandidate = File(home, act.relativePath.trimStart('/')).canonicalFile
                    val resolvedFile = if (
                        directCandidate.path.startsWith(home.path + File.separator) && directCandidate.isFile
                    ) {
                        directCandidate
                    } else {
                        val combinedRel = listOf(act.cwd.trim('/'), act.relativePath.trim('/'))
                            .filter { it.isNotEmpty() }
                            .joinToString("/")
                        IsolationPolicyGuard.resolveSafePath(appContext, act.tier, combinedRel)
                            .getOrNull()
                            ?.takeIf { it.isFile }
                    }
                    if (resolvedFile == null) {
                        appendToTabTranscript(tabId, "\nqaz-llm import: model file not found: ${act.relativePath}\n")
                    } else {
                        val outcomeImport = QazCompanionCoordinator.importSafModel(
                            context = appContext,
                            uri = Uri.fromFile(resolvedFile),
                            currentState = _uiState.value.companionState,
                            availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
                        )
                        _uiState.update { it.copy(companionState = outcomeImport.nextCompanionState) }
                        val m = outcomeImport.nextCompanionState.loadedManifest
                        val details = buildString {
                            appendLine("\n${outcomeImport.statusMsg}")
                            m?.let {
                                val quant = it.quantizationHint?.let { q -> " · quant=$q" }.orEmpty()
                                val arch = it.architecture?.let { a -> " · arch=$a" }.orEmpty()
                                appendLine("  File   : ${it.fileName} (${OfflineModelInspector.formatSize(it.fileSizeBytes)}$arch$quant)")
                                appendLine("  Digest : ${it.sha256.take(16)}… (validHeader=${it.isValidHeader})")
                            }
                            outcomeImport.nextCompanionState.ramAdvisoryBanner?.let { adv ->
                                appendLine("  Memory : $adv")
                            }
                        }
                        appendToTabTranscript(tabId, details)
                    }
                }
            }
            BuiltinAction.ClearOfflineLlm -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val next = QazCompanionCoordinator.clearModel(appContext, _uiState.value.companionState)
                    _uiState.update { it.copy(companionState = next) }
                    appendToTabTranscript(tabId, "\n[QAZ Offline Bridge cleared. Registry items preserved unless individually removed.]\n")
                }
            }
            BuiltinAction.ReplayDesktopReveal -> replayDesktopLoadReveal()
            is BuiltinAction.HostOpen -> {
                if (act.freeform) {
                    openFloatingWindow(act.route, act.linuxApp)
                } else if (act.linuxApp != null) {
                    openLinuxApp(act.linuxApp)
                } else {
                    navigateTo(act.route)
                }
            }
            is BuiltinAction.CreateProfileTab -> createTerminalTabForProfile(act.profile)
            is BuiltinAction.UpgradePackages -> {
                _uiState.update { cur ->
                    val additions = act.apps.associate { pkg -> pkg.appId to (pkg.isInstalled to pkg.version) }
                    cur.copy(packageRollbackSnapshot = cur.packageRollbackSnapshot + additions)
                }
                viewModelScope.launch(Dispatchers.IO) {
                    act.apps.forEach { pkg ->
                        db.desktopAppDao().upsert(QazPackageCatalog.upgradedEntity(pkg))
                    }
                    _uiState.update { it.copy(lastPackageUpdateCheckMs = System.currentTimeMillis()) }
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    postToast("Upgraded ${act.apps.size} package(s) to latest version")
                }
            }
            BuiltinAction.LaunchScreensaver -> openScreensaverMode()
            BuiltinAction.LaunchHiddenGems -> openHiddenGemsWorkspace()
            is BuiltinAction.DiagnosticsCommand -> {
                when (act.subcommand) {
                    "export" -> exportPrivacySafeDiagnosticsBundle { relPath ->
                        appendToTabTranscript(tabId, "\nExported diagnostics bundle -> Tier 3: $relPath\n")
                    }
                    "clear" -> {
                        clearRecordedDiagnostics()
                        appendToTabTranscript(tabId, "\nCleared consented error records and transient diagnostic notices.\n")
                    }
                }
            }
            is BuiltinAction.OpenSystemSettings -> {
                openWirelessSystemSettings(act.target)
            }
            is BuiltinAction.RecoveryCommand -> {
                when (act.subcommand) {
                    "clear" -> {
                        clearPendingBootCrash()
                        appendToTabTranscript(tabId, "\nCleared pending bootloader crash marker. Next launch will resume normal boot.\n")
                    }
                    "drill" -> {
                        triggerCrashRecoveryDrill()
                    }
                }
            }
            is BuiltinAction.SelectLlmRuntimeMode -> {
                selectCompanionRuntimeMode(act.mode)
                appendToTabTranscript(tabId, "\n${_uiState.value.companionState.statusBanner}\n")
            }
            BuiltinAction.OpenBubbleOcarina -> openBubbleOcarinaStudio()
            is BuiltinAction.PlayOcarina -> {
                val played = playOcarinaNote(
                    frequencyHz = act.frequencyHz,
                    breathIntensity = act.breathIntensity,
                    timbre = act.timbre,
                )
                if (!played && audioEngine.lastBlockedReason == "QUIET_MODE") {
                    appendToTabTranscript(tabId, "\n[Quiet Mode active — Bubble Ocarina PCM tone suppressed]\n")
                }
            }
            is BuiltinAction.ArrangeDesktop -> {
                if (act.mode == "undo") {
                    undoLastDesktopAction()
                } else {
                    applySmartArrangementByCategory()
                }
            }
            is BuiltinAction.SelectMood -> {
                selectCompanionMoodOverride(act.mood)
            }
            is BuiltinAction.Win11Snap -> {
                val updatedWin11 = com.example.qaz.core.QazWindows11SupportEngine.loadConfig(appContext)
                    .copy(snapLayout = act.layout)
                updateWin11Config(updatedWin11)
            }
            is BuiltinAction.UpdateMultiPlatform -> {
                updateMultiPlatformConfig(act.config)
            }
            is BuiltinAction.ApplyScene -> {
                applyWorkspaceSceneProfile(act.profile)
            }
            is BuiltinAction.OpenPythonRepl -> {
                val snap = QazPythonReplRuntime.defaultSession.snapshot()
                _uiState.update { st ->
                    st.copy(
                        pythonState = st.pythonState.copy(
                            replModeActive = true,
                            replEntries = snap.entries,
                            replVariables = snap.variables,
                            replFunctions = snap.functions,
                            replClasses = snap.classes,
                            replHistory = snap.history,
                            replPrompt = snap.nextPrompt,
                            error = snap.entries.lastOrNull()?.error,
                            elapsedMs = snap.entries.lastOrNull()?.elapsedMs ?: st.pythonState.elapsedMs,
                        ),
                    )
                }
                if (act.openUi) {
                    refreshPythonLabState()
                    navigateTo(DesktopRoute.PYTHON_CONTAINER)
                }
            }
            is BuiltinAction.X11WmAction -> {
                handleTerminalX11WmCommand(tabId, act.subcommand, act.arg)
            }
        }
        val exitCode = if (outcome.output.contains("Error:", ignoreCase = true) || outcome.output.contains("[FAIL]")) 1 else 0
        _uiState.update { st ->
            st.copy(
                terminalTabs = st.terminalTabs.map {
                    if (it.sessionId == tabId) it.copy(lastExitCode = exitCode) else it
                }
            )
        }
        return true
    }

    private fun appendToTabTranscript(tabId: String, text: String) {
        _uiState.update { state ->
            val maxChars = state.powerPolicy.terminalScrollbackChars
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == tabId) {
                        it.copy(transcript = (it.transcript + text).takeLast(maxChars))
                    } else it
                }
            )
        }
        val trimmed = text.trimStart()
        if (_uiState.value.preferences.terminalSessionLogging &&
            trimmed.isNotEmpty() &&
            !trimmed.startsWith("$ ") &&
            trimmed != "^C" &&
            trimmed != "^D"
        ) {
            val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId }
            val tabTitle = tab?.title ?: "Shell"
            val tabTier = tab?.tier ?: IsolationTier.TIER_2_TERMINAL_SHELL
            viewModelScope.launch(Dispatchers.IO) {
                QazTerminalSessionLogger.recordOutput(
                    context = appContext,
                    sessionId = tabId,
                    tabTitle = tabTitle,
                    tier = tabTier,
                    outputText = text,
                )
            }
        }
        scheduleDebouncedPersist(tabId)
    }

    private fun replaceTabTranscript(tabId: String, text: String) {
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == tabId) it.copy(transcript = text) else it
                }
            )
        }
        scheduleDebouncedPersist(tabId)
    }

    private fun scheduleDebouncedPersist(tabId: String) {
        pendingPersistJobs.remove(tabId)?.cancel()
        pendingPersistJobs[tabId] = viewModelScope.launch(Dispatchers.IO) {
            delay(500L)
            persistSessionNow(tabId)
        }
    }

    private fun persistSessionAsync(tabId: String) {
        viewModelScope.launch(Dispatchers.IO) { persistSessionNow(tabId) }
    }

    private suspend fun persistSessionNow(tabId: String) {
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId } ?: return
        val entity = TerminalSessionEntity(
            sessionId = tab.sessionId,
            title = tab.title,
            tierLevel = tab.tier.level,
            workingDirectory = tab.workingDirectory,
            transcriptTail = tab.transcript.takeLast(2500),
            commandHistory = tab.history.joinToString("\n"),
            isActive = tab.sessionId == _uiState.value.activeTabId,
            lastUpdatedMs = System.currentTimeMillis(),
        )
        runCatching {
            db.terminalSessionDao().upsert(entity)
            _uiState.update { it.copy(workspacePersistedAtMs = entity.lastUpdatedMs) }
        }
    }

    // Vim Modal Editor Actions & Multi-Buffer IDE
    fun openInVim(tier: IsolationTier, relativePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existingIdx = _uiState.value.vimOpenBuffers.indexOfFirst {
                it.tier == tier && it.relativePath == relativePath && it.safUri == null
            }
            if (existingIdx >= 0) {
                prefsRepo.setVimTarget(tier.level, relativePath)
                _uiState.update { cur ->
                    val target = cur.vimOpenBuffers[existingIdx]
                    cur.copy(
                        vimState = target,
                        vimActiveBufferIndex = existingIdx,
                        workspacePersistedAtMs = System.currentTimeMillis(),
                    )
                }
                return@launch
            }
            val content = IsolationPolicyGuard.readFileText(appContext, tier, relativePath)
                .getOrElse { "" }
            val fileName = relativePath.substringAfterLast('/').ifBlank { "untitled.txt" }
            prefsRepo.setVimTarget(tier.level, relativePath)
            val opened = VimEngine.openText(
                fileName = fileName,
                relativePath = relativePath,
                tier = tier,
                content = content,
            )
            val tree = collectVimWorkspaceFiles()
            _uiState.update { cur ->
                val updatedList = (cur.vimOpenBuffers + opened).takeLast(8)
                cur.copy(
                    vimState = opened,
                    vimOpenBuffers = updatedList,
                    vimActiveBufferIndex = (updatedList.lastIndex).coerceAtLeast(0),
                    vimWorkspaceFiles = tree,
                    workspacePersistedAtMs = System.currentTimeMillis(),
                )
            }
        }
    }

    fun openSafFileInVim(entry: FileEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = SafWorkspaceRepository.readTextFileSafe(appContext, Uri.parse(entry.pathOrUri))) {
                is SafResult.Success -> {
                    val opened = VimEngine.openText(
                        fileName = entry.name,
                        relativePath = entry.name,
                        tier = IsolationTier.TIER_4_PYTHON_STORAGE,
                        content = res.data,
                        safUri = entry.pathOrUri,
                    )
                    _uiState.update { cur ->
                        val updatedList = (cur.vimOpenBuffers.filterNot { it.safUri == entry.pathOrUri } + opened).takeLast(8)
                        cur.copy(
                            vimState = opened,
                            vimOpenBuffers = updatedList,
                            vimActiveBufferIndex = (updatedList.lastIndex).coerceAtLeast(0),
                            filesState = cur.filesState.copy(safError = null),
                            workspacePersistedAtMs = System.currentTimeMillis(),
                        )
                    }
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    withContext(Dispatchers.Main) { navigateTo(DesktopRoute.VIM_EDITOR) }
                }
                is SafResult.Failure -> {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = res.error)) }
                    postToast(res.error.message)
                }
            }
        }
    }

    fun switchVimBuffer(index: Int) {
        _uiState.update { cur ->
            if (index !in cur.vimOpenBuffers.indices) return@update cur
            val nextBuf = cur.vimOpenBuffers[index]
            cur.copy(
                vimState = nextBuf,
                vimActiveBufferIndex = index,
            )
        }
    }

    fun closeVimBuffer(index: Int) {
        _uiState.update { cur ->
            if (cur.vimOpenBuffers.size <= 1 || index !in cur.vimOpenBuffers.indices) return@update cur
            val nextList = cur.vimOpenBuffers.toMutableList().apply { removeAt(index) }
            val nextIdx = index.coerceIn(0, nextList.lastIndex)
            cur.copy(
                vimOpenBuffers = nextList,
                vimActiveBufferIndex = nextIdx,
                vimState = nextList[nextIdx],
            )
        }
    }

    fun restoreVimRecovery() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = VimRecoveryManager.loadRecoverySnapshot(appContext)
            if (snap == null) {
                _uiState.update { it.copy(vimRecoveredBannerPath = null) }
                return@launch
            }
            val restored = VimEngine.openText(
                fileName = snap.fileName,
                relativePath = snap.relativePath,
                tier = snap.tier,
                content = snap.text,
                safUri = snap.safUri,
            ).copy(
                dirty = true,
                statusMessage = "Restored unsaved snapshot for ${snap.relativePath}",
            )
            _uiState.update { cur ->
                val list = (cur.vimOpenBuffers.filterNot { it.relativePath == restored.relativePath } + restored).takeLast(8)
                cur.copy(
                    vimState = restored,
                    vimOpenBuffers = list,
                    vimActiveBufferIndex = list.lastIndex.coerceAtLeast(0),
                    vimRecoveredBannerPath = null,
                )
            }
            postToast("Recovered unsaved edits: ${snap.relativePath}")
        }
    }

    fun dismissVimRecovery() {
        viewModelScope.launch(Dispatchers.IO) {
            VimRecoveryManager.clearRecoverySnapshot(appContext)
            _uiState.update { it.copy(vimRecoveredBannerPath = null) }
        }
    }

    fun duplicateContainerFile(entry: FileEntry) {
        if (entry.isDirectory) return
        val tier = _uiState.value.filesState.activeTier
        viewModelScope.launch(Dispatchers.IO) {
            DualFilesExtras.duplicateContainerFile(appContext, tier, entry.pathOrUri)
                .onSuccess { newRel ->
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    refreshContainerDirectory()
                    postToast("Duplicated to $newRel")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Duplicate blocked: ${err.message}")
                }
        }
    }

    fun updateVimBufferText(newText: String) {
        _uiState.update { cur ->
            val updated = VimEngine.replaceTextFromEditor(cur.vimState, newText)
            val updatedList = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, updated)
            cur.copy(vimState = updated, vimOpenBuffers = updatedList)
        }
        persistVimRecoveryAsync(_uiState.value.vimState)
    }

    fun transformVimState(transform: (VimBufferState) -> VimBufferState) {
        _uiState.update { cur ->
            val updated = transform(cur.vimState)
            val updatedList = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, updated)
            cur.copy(vimState = updated, vimOpenBuffers = updatedList)
        }
        persistVimRecoveryAsync(_uiState.value.vimState)
    }

    private fun syncActiveVimBuffer(
        buffers: List<VimBufferState>,
        activeIndex: Int,
        updated: VimBufferState,
    ): List<VimBufferState> {
        if (buffers.isEmpty()) return listOf(updated)
        val idx = activeIndex.coerceIn(0, buffers.lastIndex)
        return buffers.toMutableList().apply { set(idx, updated) }
    }

    private fun persistVimRecoveryAsync(state: VimBufferState) {
        if (!state.dirty) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { VimRecoveryManager.saveRecoverySnapshot(appContext, state) }
        }
    }

    fun executeVimCommand(rawCmd: String) {
        val trimmed = rawCmd.trim()
        val state = _uiState.value.vimState
        if (trimmed.startsWith("/")) {
            val query = trimmed.removePrefix("/")
            _uiState.update { cur ->
                val next = VimEngine.searchNext(state, query).copy(commandInput = "")
                cur.copy(
                    vimState = next,
                    vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                )
            }
            return
        }
        val cmd = trimmed.removePrefix(":")
        when (cmd) {
            "w" -> saveVimBuffer(quitAfter = false)
            "wq", "x" -> saveVimBuffer(quitAfter = true)
            "q" -> {
                if (state.dirty) {
                    _uiState.update { cur ->
                        val next = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "Unsaved changes! Use :wq or :q!")
                        cur.copy(
                            vimState = next,
                            vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                        )
                    }
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                } else {
                    navigateTo(DesktopRoute.DESKTOP)
                }
            }
            "q!" -> {
                _uiState.update { cur ->
                    val next = state.copy(dirty = false, mode = VimMode.NORMAL, commandInput = "")
                    cur.copy(
                        vimState = next,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                    )
                }
                navigateTo(DesktopRoute.DESKTOP)
            }
            "set nu", "set number" -> {
                _uiState.update { cur ->
                    val next = state.copy(showLineNumbers = true, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Line numbers enabled")
                    cur.copy(
                        vimState = next,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                    )
                }
            }
            "set nonu", "set nonumber" -> {
                _uiState.update { cur ->
                    val next = state.copy(showLineNumbers = false, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Line numbers hidden")
                    cur.copy(
                        vimState = next,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                    )
                }
            }
            "set ts=2", "set tabstop=2" -> {
                _uiState.update { cur ->
                    val next = state.copy(tabWidth = 2, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Tab width set to 2")
                    cur.copy(
                        vimState = next,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                    )
                }
            }
            "set ts=4", "set tabstop=4" -> {
                _uiState.update { cur ->
                    val next = state.copy(tabWidth = 4, mode = VimMode.NORMAL, commandInput = "", statusMessage = "Tab width set to 4")
                    cur.copy(
                        vimState = next,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                    )
                }
            }
            else -> {
                val sub = VimEngine.parseSubstituteCommand(cmd)
                if (sub != null) {
                    _uiState.update { cur ->
                        val next = VimEngine.substituteAll(
                            state = state,
                            pattern = sub.pattern,
                            replacement = sub.replacement,
                            global = sub.global,
                            ignoreCase = sub.ignoreCase,
                        ).copy(commandInput = "")
                        cur.copy(
                            vimState = next,
                            vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                        )
                    }
                } else {
                    _uiState.update { cur ->
                        val next = state.copy(mode = VimMode.NORMAL, commandInput = "", statusMessage = "Unknown Vim command: :$cmd")
                        cur.copy(
                            vimState = next,
                            vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, next),
                        )
                    }
                }
            }
        }
    }

    private fun saveVimBuffer(quitAfter: Boolean) {
        val state = _uiState.value.vimState
        val body = state.lines.joinToString("\n")
        viewModelScope.launch(Dispatchers.IO) {
            val saveResult = if (state.safUri != null) {
                when (val res = SafWorkspaceRepository.writeTextFileSafe(appContext, Uri.parse(state.safUri), body)) {
                    is SafResult.Success -> Result.success(Unit)
                    is SafResult.Failure -> Result.failure(IllegalStateException(res.error.message))
                }
            } else {
                IsolationPolicyGuard.writeFileText(appContext, state.tier, state.relativePath, body)
            }
            saveResult.onSuccess {
                VimRecoveryManager.clearRecoverySnapshot(appContext)
                _uiState.update { cur ->
                    val savedState = state.copy(
                        dirty = false,
                        mode = VimMode.NORMAL,
                        commandInput = "",
                        statusMessage = "\"${state.relativePath}\" ${state.lines.size}L written",
                    )
                    cur.copy(
                        vimState = savedState,
                        vimOpenBuffers = syncActiveVimBuffer(cur.vimOpenBuffers, cur.vimActiveBufferIndex, savedState),
                        vimRecoveredBannerPath = null,
                        vimWorkspaceFiles = collectVimWorkspaceFiles(),
                    )
                }
                audioEngine.play(QazSoundEffect.FILE_SAVE)
                refreshContainerDirectory()
                refreshPythonLabState()
                if (quitAfter) {
                    withContext(Dispatchers.Main) { navigateTo(DesktopRoute.DESKTOP) }
                }
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                _uiState.update {
                    it.copy(
                        vimState = state.copy(
                            mode = VimMode.NORMAL,
                            commandInput = "",
                            statusMessage = err.message ?: "Write blocked",
                        )
                    )
                }
            }
        }
    }

    // Dual Files & Persistent SAF Volumes
    fun selectFilesTier(tier: IsolationTier) {
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(activeTier = tier, currentRelativePath = ""),
                workspacePersistedAtMs = now,
            )
        }
        viewModelScope.launch { prefsRepo.setFilesLocation(tier.level, "") }
        refreshContainerDirectory()
    }

    fun openContainerDirectory(relativePath: String) {
        val tier = _uiState.value.filesState.activeTier
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(currentRelativePath = relativePath),
                workspacePersistedAtMs = now,
            )
        }
        viewModelScope.launch { prefsRepo.setFilesLocation(tier.level, relativePath) }
        refreshContainerDirectory()
    }

    fun navigateContainerUp() {
        val cur = _uiState.value.filesState.currentRelativePath
        openContainerDirectory(if (cur.contains('/')) cur.substringBeforeLast('/') else "")
    }

    fun refreshContainerDirectory() {
        val files = _uiState.value.filesState
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.purgeExpiredTrash(appContext)
            val bookmarks = QazFileOperationsEngine.loadBookmarks(appContext)
            val trash = QazFileOperationsEngine.listTrash(appContext)
            val history = QazFileOperationsEngine.loadOperationHistory(appContext)
            val quotas = QazFileOperationsEngine.evaluateTierQuotas(appContext)
            val backupsDir = java.io.File(QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE), "backups")
            val snapshots = backupsDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".zip") }
                ?.sortedByDescending { it.lastModified() }
                ?.map { it.name }
                ?: emptyList()
            QazFilesCoordinator.listContainer(appContext, files.activeTier, files.currentRelativePath)
                .onSuccess { entries ->
                    _uiState.update {
                        it.copy(
                            filesState = it.filesState.copy(
                                containerEntries = entries,
                                bookmarks = bookmarks,
                                trashItems = trash,
                                operationHistory = history,
                                tierQuotas = quotas,
                                availableSnapshots = snapshots,
                                statusNotice = "${files.activeTier.shortTitle} · /${files.currentRelativePath}",
                            )
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(filesState = it.filesState.copy(statusNotice = err.message ?: "Directory error")) }
                }
        }
    }

    fun createContainerItem(name: String, isDirectory: Boolean) {
        val files = _uiState.value.filesState
        viewModelScope.launch(Dispatchers.IO) {
            QazFilesCoordinator.createContainerItem(appContext, files.activeTier, files.currentRelativePath, name, isDirectory)
                .onSuccess {
                    QazFileOperationsEngine.recordOperationHistory(
                        appContext,
                        FileOperationHistoryEntry(
                            operation = if (isDirectory) "MKDIR" else "CREATE",
                            summary = "Created ${if (isDirectory) "folder" else "file"} $name",
                            sourceBoundary = files.activeTier.shortTitle,
                            destBoundary = "${files.activeTier.shortTitle}/${files.currentRelativePath}",
                        ),
                    )
                    audioEngine.play(QazSoundEffect.WINDOW_OPEN)
                    refreshContainerDirectory()
                    refreshPythonLabState()
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast(err.message ?: "Operation blocked")
                }
        }
    }

    fun deleteContainerItem(entry: FileEntry) {
        val tier = _uiState.value.filesState.activeTier
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.moveToTrash(appContext, tier, entry.pathOrUri)
                .onSuccess { trashed ->
                    audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
                    _uiState.update {
                        it.copy(
                            filesState = it.filesState.copy(
                                lastBatchUndo = com.example.qaz.core.BatchUndoRecord(
                                    operation = "TRASH",
                                    description = "Trash ${trashed.displayName}",
                                    trashIds = listOf(trashed.id),
                                ),
                                selectedPaths = it.filesState.selectedPaths - entry.pathOrUri,
                            )
                        )
                    }
                    postToast("Moved ${entry.name} to Trash (14-day retention)")
                    refreshContainerDirectory()
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast(err.message ?: "Delete blocked")
                }
        }
    }

    fun inspectContainerFile(entry: FileEntry, preferHex: Boolean = false, preferLogTail: Boolean = false) {
        val tier = _uiState.value.filesState.activeTier
        viewModelScope.launch(Dispatchers.IO) {
            val file = IsolationPolicyGuard.resolveSafePath(appContext, tier, entry.pathOrUri).getOrNull()
                ?: return@launch
            if (!file.isFile) return@launch
            val preview = QazFileOperationsEngine.buildSafeFilePreview(
                file = file,
                preferHex = preferHex,
                preferLogTail = preferLogTail,
            )
            _uiState.update {
                it.copy(
                    filesState = it.filesState.copy(
                        previewTitle = preview.title,
                        previewBody = preview.body,
                        previewKind = preview.kind,
                        previewTargetRelPath = entry.pathOrUri,
                    )
                )
            }
        }
    }

    fun dismissFilePreview() {
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(
                    previewTitle = null,
                    previewBody = null,
                    previewTargetRelPath = null,
                )
            )
        }
    }

    fun onSafFolderPicked(uri: Uri?, targetTier: IsolationTier) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val (mount, writeGranted) = QazFilesCoordinator.mountSafTree(appContext, db.volumeMountDao(), uri, targetTier)
            _uiState.update {
                it.copy(
                    filesState = it.filesState.copy(
                        selectedMountId = mount.mountId,
                        safBreadcrumbs = emptyList(),
                        safError = null,
                    )
                )
            }
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            val modeNote = if (writeGranted) "R/W" else "Read-Only"
            postToast("Mounted \"${mount.label}\" ($modeNote) into ${targetTier.shortTitle}")
            refreshSafDirectory()
        }
    }

    fun selectSafMount(mountId: String) {
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(
                    selectedMountId = mountId,
                    safBreadcrumbs = emptyList(),
                    safError = null,
                )
            )
        }
        audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        refreshSafDirectory()
    }

    fun refreshSafDirectory() {
        val stateFiles = _uiState.value.filesState
        val mount = _uiState.value.volumeMounts.firstOrNull { it.mountId == stateFiles.selectedMountId }
        val currentDirUri = stateFiles.safBreadcrumbs.lastOrNull()?.second
        viewModelScope.launch(Dispatchers.IO) {
            val health = QazFileOperationsEngine.inspectSafMountHealth(appContext, mount)
            val (granted, entries, error) = QazFilesCoordinator.listSafDirectory(appContext, mount, currentDirUri)
            _uiState.update {
                it.copy(
                    filesState = it.filesState.copy(
                        safEntries = entries,
                        safHasValidGrant = granted,
                        safError = error,
                        safMountHealth = health,
                    )
                )
            }
        }
    }

    fun navigateSafDirectory(entry: FileEntry) {
        if (!entry.isDirectory) return
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(
                    safBreadcrumbs = it.filesState.safBreadcrumbs + (entry.name to entry.pathOrUri),
                    safError = null,
                )
            )
        }
        audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        refreshSafDirectory()
    }

    fun navigateSafUp() {
        val crumbs = _uiState.value.filesState.safBreadcrumbs
        if (crumbs.isEmpty()) return
        _uiState.update {
            it.copy(
                filesState = it.filesState.copy(
                    safBreadcrumbs = crumbs.dropLast(1),
                    safError = null,
                )
            )
        }
        audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        refreshSafDirectory()
    }

    fun createSafItem(name: String, isDirectory: Boolean) {
        val filesState = _uiState.value.filesState
        val mount = _uiState.value.volumeMounts.firstOrNull { it.mountId == filesState.selectedMountId } ?: return
        val currentDirUri = filesState.safBreadcrumbs.lastOrNull()?.second
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = QazFilesCoordinator.createSafItem(appContext, mount, currentDirUri, name, isDirectory)) {
                is SafResult.Success -> {
                    audioEngine.play(QazSoundEffect.WINDOW_OPEN)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = null)) }
                    refreshSafDirectory()
                }
                is SafResult.Failure -> {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = res.error)) }
                    postToast(res.error.message)
                }
            }
        }
    }

    fun renameSafItem(entry: FileEntry, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = SafWorkspaceRepository.renameDocumentSafe(appContext, Uri.parse(entry.pathOrUri), newName)) {
                is SafResult.Success -> {
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = null)) }
                    refreshSafDirectory()
                }
                is SafResult.Failure -> {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = res.error)) }
                    postToast(res.error.message)
                }
            }
        }
    }

    fun deleteSafItem(entry: FileEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = SafWorkspaceRepository.deleteDocumentSafe(appContext, Uri.parse(entry.pathOrUri))) {
                is SafResult.Success -> {
                    audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = null)) }
                    refreshSafDirectory()
                }
                is SafResult.Failure -> {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = res.error)) }
                    postToast(res.error.message)
                }
            }
        }
    }

    fun importSafFileToTier4(entry: FileEntry) {
        if (entry.isDirectory) return
        viewModelScope.launch(Dispatchers.IO) {
            QazFilesCoordinator.importSafFileToTier4(appContext, entry)
                .onSuccess {
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    postToast("Copied ${entry.name} into Tier 4 volumes/${entry.name}")
                    refreshPythonLabState()
                    refreshContainerDirectory()
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Import failed: ${err.message}")
                }
        }
    }

    fun exportContainerFileToSaf(entry: FileEntry) {
        if (entry.isDirectory) return
        val filesState = _uiState.value.filesState
        val mount = _uiState.value.volumeMounts.firstOrNull { it.mountId == filesState.selectedMountId }
        if (mount == null) {
            postToast("Mount an Android SAF folder first to export files.")
            return
        }
        val targetDirUri = Uri.parse(filesState.safBreadcrumbs.lastOrNull()?.second ?: mount.uriOrPath)
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = QazFilesCoordinator.exportContainerFileToSaf(appContext, filesState.activeTier, entry.pathOrUri, targetDirUri)) {
                is SafResult.Success -> {
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = null)) }
                    refreshSafDirectory()
                    postToast("Exported ${entry.name} to ${mount.label}")
                }
                is SafResult.Failure -> {
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    _uiState.update { it.copy(filesState = it.filesState.copy(safError = res.error)) }
                    postToast(res.error.message)
                }
            }
        }
    }

    fun unmountVolume(mountId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.volumeMountDao().deleteById(mountId)
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        }
    }

    // X11 Display Server
    fun toggleX11Server() {
        if (_uiState.value.x11State.serverRunning) x11Server.stopLoopbackServer()
        else x11Server.startLoopbackServer()
    }

    fun launchX11Window(kind: X11AppKind) {
        x11Server.launchWindow(kind, allowDuplicate = false)
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
    }

    fun spawnX11Window(kind: X11AppKind) {
        x11Server.launchWindow(kind, allowDuplicate = true)
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
    }

    fun focusX11Window(kind: X11AppKind) {
        x11Server.focusWindow(kind)
    }

    fun focusX11WindowById(windowId: String) {
        x11Server.focusWindowById(windowId)
    }

    fun moveX11Window(windowId: String, xDp: Float, yDp: Float) {
        x11Server.moveWindow(windowId, xDp, yDp)
    }

    fun resizeX11Window(windowId: String, widthDp: Float, heightDp: Float) {
        x11Server.resizeWindow(windowId, widthDp, heightDp)
    }

    fun toggleMinimizeX11Window(windowId: String) {
        x11Server.toggleMinimizeWindow(windowId)
    }

    fun toggleMaximizeX11Window(windowId: String) {
        x11Server.toggleMaximizeWindow(windowId)
    }

    fun toggleShadeX11Window(windowId: String) {
        x11Server.toggleShadeWindow(windowId)
    }

    fun closeX11Window(kind: X11AppKind) {
        x11Server.closeWindow(kind)
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun closeX11WindowById(windowId: String) {
        x11Server.closeWindowById(windowId)
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun switchX11Workspace(workspace: Int) {
        x11Server.switchWorkspace(workspace)
    }

    fun tileX11Windows(widthDp: Float = 640f, heightDp: Float = 420f) {
        x11Server.tileWorkspace(widthDp, heightDp)
    }

    fun cascadeX11Windows() {
        x11Server.cascadeWorkspace()
    }

    fun setX11FloatLayout() {
        x11Server.setLayoutMode(X11WmLayoutMode.FLOATING)
    }

    fun snapX11Window(windowId: String, side: String, widthDp: Float = 640f, heightDp: Float = 420f) {
        x11Server.snapWindow(windowId, side, widthDp, heightDp)
    }

    private fun resolveX11WindowId(arg: String?): String? {
        val windows = x11Server.state.value.windows
        if (arg.isNullOrBlank()) return x11Server.state.value.focusedWindowId ?: windows.lastOrNull()?.id
        val byId = windows.firstOrNull { it.id.equals(arg, ignoreCase = true) }
        if (byId != null) return byId.id
        val appKind = X11AppKind.entries.firstOrNull {
            it.command.equals(arg, ignoreCase = true) || it.name.equals(arg, ignoreCase = true)
        }
        if (appKind != null) {
            return windows.lastOrNull { it.appKind == appKind && it.workspace == x11Server.state.value.activeWorkspace }?.id
                ?: windows.lastOrNull { it.appKind == appKind }?.id
        }
        return null
    }

    private fun handleTerminalX11WmCommand(tabId: String, subcommand: String, arg: String?) {
        when (subcommand) {
            "status", "list", "ls" -> Unit
            "open", "ui" -> navigateTo(DesktopRoute.X11_DISPLAY)
            "spawn", "new", "launch" -> {
                val appKind = arg?.let { target ->
                    X11AppKind.entries.firstOrNull {
                        it.command.equals(target, ignoreCase = true) || it.name.equals(target, ignoreCase = true)
                    }
                } ?: X11AppKind.XCLOCK
                x11Server.launchWindow(appKind, allowDuplicate = true)
                audioEngine.play(QazSoundEffect.WINDOW_OPEN)
            }
            "focus", "raise" -> {
                val winId = resolveX11WindowId(arg)
                if (winId != null) {
                    x11Server.focusWindowById(winId)
                } else {
                    val appKind = arg?.let { target ->
                        X11AppKind.entries.firstOrNull { it.command.equals(target, ignoreCase = true) }
                    }
                    if (appKind != null) x11Server.focusWindow(appKind)
                }
            }
            "tile" -> x11Server.tileWorkspace()
            "cascade" -> x11Server.cascadeWorkspace()
            "float" -> x11Server.setLayoutMode(X11WmLayoutMode.FLOATING)
            "ws", "workspace" -> {
                val targetWs = arg?.toIntOrNull() ?: 1
                x11Server.switchWorkspace(targetWs)
            }
            "min", "minimize" -> resolveX11WindowId(arg)?.let { x11Server.toggleMinimizeWindow(it) }
            "max", "maximize" -> resolveX11WindowId(arg)?.let { x11Server.toggleMaximizeWindow(it) }
            "shade" -> resolveX11WindowId(arg)?.let { x11Server.toggleShadeWindow(it) }
            "snap" -> {
                val parts = arg?.split(Regex("\\s+")).orEmpty()
                val side = parts.firstOrNull { it.equals("left", true) || it.equals("right", true) } ?: "left"
                val idCandidate = parts.firstOrNull { !it.equals("left", true) && !it.equals("right", true) }
                resolveX11WindowId(idCandidate)?.let { x11Server.snapWindow(it, side) }
            }
            "close", "kill" -> {
                resolveX11WindowId(arg)?.let {
                    x11Server.closeWindowById(it)
                    audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
                }
            }
        }
        appendToTabTranscript(tabId, "\n${x11Server.formatWindowManagerSummary()}\n")
    }

    // Python Tier 4 Container
    fun refreshPythonLabState() {
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            val scripts = File(tier4, "notebooks").listFiles()
                ?.filter { it.isFile }?.map { it.name }?.sorted() ?: emptyList()
            val volumes = File(tier4, "volumes").listFiles()
                ?.map { it.name }?.sorted() ?: emptyList()
            val currentName = _uiState.value.pythonState.activeScriptName
            val src = if (_uiState.value.pythonState.scriptSource.isBlank()) {
                IsolationPolicyGuard.readFileText(
                    appContext,
                    IsolationTier.TIER_4_PYTHON_STORAGE,
                    "notebooks/$currentName",
                ).getOrElse { "print(\"Hello Tier 4 Python Container\")\n" }
            } else {
                _uiState.value.pythonState.scriptSource
            }
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        availableScripts = scripts,
                        volumeFiles = volumes,
                        scriptSource = src,
                    )
                )
            }
        }
    }

    fun loadPythonScript(scriptName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val src = IsolationPolicyGuard.readFileText(
                appContext,
                IsolationTier.TIER_4_PYTHON_STORAGE,
                "notebooks/$scriptName",
            ).getOrElse { "" }
            _uiState.update {
                it.copy(pythonState = it.pythonState.copy(activeScriptName = scriptName, scriptSource = src))
            }
        }
    }

    fun updatePythonSource(source: String) {
        _uiState.update { it.copy(pythonState = it.pythonState.copy(scriptSource = source)) }
    }

    fun createNewPythonScript(rawName: String) {
        val cleanBase = rawName.trim().replace(Regex("[^a-zA-Z0-9_.-]"), "_")
        if (cleanBase.isEmpty()) return
        val fileName = if (cleanBase.endsWith(".py")) cleanBase else "$cleanBase.py"
        val starter = "# $fileName · Tier 4 Python Container\nprint(\"Created $fileName\")\n"
        viewModelScope.launch(Dispatchers.IO) {
            IsolationPolicyGuard.writeFileText(
                appContext,
                IsolationTier.TIER_4_PYTHON_STORAGE,
                "notebooks/$fileName",
                starter,
            )
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        activeScriptName = fileName,
                        scriptSource = starter,
                        error = null,
                    )
                )
            }
            refreshPythonLabState()
        }
    }

    fun clearPythonStdout() {
        _uiState.update {
            it.copy(pythonState = it.pythonState.copy(stdout = "", error = null, elapsedMs = 0L))
        }
    }

    fun setPythonReplMode(active: Boolean) {
        val snap = QazPythonReplRuntime.defaultSession.snapshot()
        _uiState.update {
            it.copy(
                pythonState = it.pythonState.copy(
                    replModeActive = active,
                    replEntries = snap.entries,
                    replVariables = snap.variables,
                    replFunctions = snap.functions,
                    replClasses = snap.classes,
                    replHistory = snap.history,
                    replPrompt = snap.nextPrompt,
                ),
            )
        }
    }

    fun togglePythonReplMultiLine() {
        _uiState.update {
            val nextMulti = !it.pythonState.replMultiLineMode
            it.copy(
                pythonState = it.pythonState.copy(
                    replMultiLineMode = nextMulti,
                    replPrompt = if (nextMulti) "... " else QazPythonReplRuntime.defaultSession.snapshot().nextPrompt,
                ),
            )
        }
    }

    fun navigatePythonReplHistory(direction: Int) {
        _uiState.update { st ->
            val py = st.pythonState
            val history = py.replHistory
            if (history.isEmpty()) return@update st
            val nextIndex = if (direction < 0) {
                if (py.replHistoryIndex == -1) history.lastIndex else (py.replHistoryIndex - 1).coerceAtLeast(0)
            } else {
                when {
                    py.replHistoryIndex == -1 -> -1
                    py.replHistoryIndex + 1 > history.lastIndex -> -1
                    else -> py.replHistoryIndex + 1
                }
            }
            val nextInput = if (nextIndex == -1) "" else history[nextIndex]
            st.copy(
                pythonState = py.copy(
                    replHistoryIndex = nextIndex,
                    replInput = nextInput,
                    replMultiLineMode = nextInput.contains('\n'),
                ),
            )
        }
    }

    fun loadCurrentScriptIntoRepl() {
        val py = _uiState.value.pythonState
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            val turn = QazPythonReplRuntime.defaultSession.loadScriptIntoSession(
                scriptName = py.activeScriptName,
                scriptSource = py.scriptSource,
                storageRoot = tier4,
            )
            val snap = turn.snapshot
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        replModeActive = true,
                        replEntries = snap.entries,
                        replVariables = snap.variables,
                        replFunctions = snap.functions,
                        replClasses = snap.classes,
                        replHistory = snap.history,
                        replPrompt = snap.nextPrompt,
                        error = turn.entry?.error,
                        elapsedMs = turn.entry?.elapsedMs ?: 0L,
                    ),
                )
            }
            refreshPythonLabState()
        }
    }

    fun resetPythonRepl() {
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            val snap = QazPythonReplRuntime.defaultSession.reset(tier4)
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        replEntries = snap.entries,
                        replVariables = snap.variables,
                        replFunctions = snap.functions,
                        replClasses = snap.classes,
                        replHistory = snap.history,
                        replHistoryIndex = -1,
                        replPrompt = snap.nextPrompt,
                        replMultiLineMode = false,
                        error = null,
                        elapsedMs = 0L,
                    ),
                )
            }
        }
    }

    fun clearPythonReplEntries() {
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            val turn = QazPythonReplRuntime.defaultSession.evaluate("%clear", tier4)
            val snap = turn.snapshot
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        replEntries = snap.entries,
                        replVariables = snap.variables,
                        replFunctions = snap.functions,
                        replClasses = snap.classes,
                        replHistory = snap.history,
                        replPrompt = snap.nextPrompt,
                        error = null,
                    ),
                )
            }
        }
    }

    fun togglePythonVolumesPanel() {
        _uiState.update {
            it.copy(pythonState = it.pythonState.copy(showVolumesPanel = !it.pythonState.showVolumesPanel))
        }
        refreshPythonLabState()
    }

    fun inspectPythonVolumeFile(fileName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val preview = IsolationPolicyGuard.readFileText(
                appContext,
                IsolationTier.TIER_4_PYTHON_STORAGE,
                "volumes/$fileName",
            ).getOrElse { "(binary or unreadable volume entry: ${it.message})" }
            _uiState.update {
                it.copy(pythonState = it.pythonState.copy(volumePreview = "volumes/$fileName:\n${preview.take(800)}"))
            }
        }
    }

    fun updatePythonReplInput(input: String) {
        _uiState.update {
            it.copy(
                pythonState = it.pythonState.copy(
                    replInput = input,
                    replHistoryIndex = -1,
                ),
            )
        }
    }

    fun runPythonReplSnippet(customSnippet: String? = null) {
        val py = _uiState.value.pythonState
        val raw = customSnippet ?: py.replInput
        if (raw.trim().isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            val turn = QazPythonReplRuntime.defaultSession.evaluate(
                rawCode = raw,
                storageRoot = tier4,
            )
            val snap = turn.snapshot
            if (turn.needsContinuation) {
                val continued = if (customSnippet == null && !raw.endsWith("\n")) "$raw\n    " else raw
                _uiState.update {
                    it.copy(
                        pythonState = it.pythonState.copy(
                            replEntries = snap.entries,
                            replVariables = snap.variables,
                            replFunctions = snap.functions,
                            replClasses = snap.classes,
                            replHistory = snap.history,
                            replPrompt = "... ",
                            replMultiLineMode = true,
                            replInput = if (customSnippet == null) continued else it.pythonState.replInput,
                        ),
                    )
                }
                return@launch
            }
            val entry = turn.entry
            val prevOut = _uiState.value.pythonState.stdout.takeIf { it.isNotBlank() && !it.startsWith("Ready to execute") }
            val lineOut = buildString {
                if (!prevOut.isNullOrBlank()) {
                    append(prevOut.trimEnd('\n')).append('\n')
                }
                if (entry != null) {
                    append(entry.prompt).append(entry.code).append('\n')
                    if (entry.stdout.isNotBlank()) append(entry.stdout.trimEnd('\n')).append('\n')
                    if (entry.resultRepr != null) append("Out[${entry.index}]: ").append(entry.resultRepr).append('\n')
                    if (entry.error != null) append("Error: ").append(entry.error).append('\n')
                }
            }
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        stdout = lineOut,
                        error = entry?.error,
                        elapsedMs = entry?.elapsedMs ?: 0L,
                        replEntries = snap.entries,
                        replVariables = snap.variables,
                        replFunctions = snap.functions,
                        replClasses = snap.classes,
                        replHistory = snap.history,
                        replHistoryIndex = -1,
                        replPrompt = snap.nextPrompt,
                        replMultiLineMode = false,
                        replInput = if (customSnippet == null) "" else it.pythonState.replInput,
                    ),
                )
            }
            refreshPythonLabState()
        }
    }

    fun runPythonEditorScript() {
        val py = _uiState.value.pythonState
        activePythonCancelFlag?.set(true)
        val cancelFlag = AtomicBoolean(false)
        activePythonCancelFlag = cancelFlag
        _uiState.update {
            it.copy(pythonState = it.pythonState.copy(isRunning = true, error = null))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val tier4 = QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE)
            IsolationPolicyGuard.writeFileText(
                appContext,
                IsolationTier.TIER_4_PYTHON_STORAGE,
                "notebooks/${py.activeScriptName}",
                py.scriptSource,
            )
            val result = PythonContainerEngine.execute(
                script = py.scriptSource,
                storageRoot = tier4,
                cancelFlag = cancelFlag,
            )
            _uiState.update {
                it.copy(
                    pythonState = it.pythonState.copy(
                        stdout = result.stdout,
                        error = result.error,
                        elapsedMs = result.elapsedMs,
                        isRunning = false,
                    )
                )
            }
            refreshPythonLabState()
            if (result.error == null) audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            else audioEngine.play(QazSoundEffect.ERROR_BLIP)
        }
    }

    fun cancelPythonScript() {
        activePythonCancelFlag?.set(true)
        _uiState.update {
            it.copy(
                pythonState = it.pythonState.copy(
                    isRunning = false,
                    error = "Execution cancelled by user inside container.",
                )
            )
        }
        postToast("Python script execution cancelled")
    }

    fun exportPythonScript() {
        val py = _uiState.value.pythonState
        val name = py.activeScriptName.ifBlank { "export_script.py" }
        viewModelScope.launch(Dispatchers.IO) {
            val rel = "exports/$name"
            IsolationPolicyGuard.writeFileText(
                appContext,
                IsolationTier.TIER_3_DEV_WORKFLOW,
                rel,
                py.scriptSource,
            )
            IsolationPolicyGuard.writeFileText(
                appContext,
                IsolationTier.TIER_4_PYTHON_STORAGE,
                "notebooks/$name",
                py.scriptSource,
            )
            audioEngine.play(QazSoundEffect.FILE_SAVE)
            postToast("Exported $name to Tier 3 ($rel) & Tier 4")
        }
    }

    // Packages, Plugins, Android Shortcuts & Settings
    private suspend fun recordUndoSnapshot(description: String) {
        val apps = db.desktopAppDao().getAllOnce()
        val folders = db.desktopFolderDao().getAllOnce()
        _uiState.update {
            it.copy(
                desktopUndoEntry = DesktopUndoEntry(
                    description = description,
                    appsSnapshot = apps,
                    foldersSnapshot = folders,
                )
            )
        }
    }

    fun dismissUndoBanner() {
        _uiState.update { it.copy(desktopUndoEntry = null) }
    }

    fun undoLastDesktopAction() {
        val undo = _uiState.value.desktopUndoEntry ?: return
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopFolderDao().deleteAll()
            if (undo.foldersSnapshot.isNotEmpty()) {
                db.desktopFolderDao().upsertAll(undo.foldersSnapshot)
            }
            if (undo.appsSnapshot.isNotEmpty()) {
                db.desktopAppDao().upsertAll(undo.appsSnapshot)
            }
            _uiState.update { it.copy(desktopUndoEntry = null) }
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Undid: ${undo.description}")
        }
    }

    fun resetDesktopLayout() {
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Reset desktop layout")
            QazDatabase.resetDesktopLayoutToDefaults(db)
            _uiState.update { it.copy(openFolderId = null, activeDesktopPage = 0, desktopEditMode = false) }
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Restored default QAZ Orb Folder layout")
        }
    }

    /**
     * Phase 9 Reserve (ADD-05): Applies semantic cluster sorting across pinned desktop shortcuts
     * using QazBetaFeatureReserveCatalog categories, recording an Undo snapshot beforehand.
     */
    fun applySmartArrangementByCategory() {
        viewModelScope.launch(Dispatchers.IO) {
            val all = db.desktopAppDao().getAllOnce()
            val pinned = all.filter { it.isInstalled && it.pinnedToDesktop }
            if (pinned.isEmpty()) {
                postToast("No pinned shortcuts available to arrange")
                return@launch
            }
            recordUndoSnapshot("Smart cluster arrangement")
            fun clusterRank(name: String): Int {
                val lower = name.lowercase(java.util.Locale.US)
                return when {
                    "term" in lower || "vim" in lower || "python" in lower || "shell" in lower -> 0
                    "ai" in lower || "qaz" in lower || "vera" in lower || "foundry" in lower -> 1
                    "file" in lower || "mount" in lower || "volume" in lower -> 2
                    else -> 3
                }
            }
            val reordered = pinned
                .sortedWith(compareBy<DesktopAppEntity>({ clusterRank(it.name) }, { it.name.lowercase(java.util.Locale.US) }))
                .mapIndexed { idx, entity ->
                    entity.copy(sortOrder = idx + 1, gridX = -1, gridY = -1)
                }
            db.desktopAppDao().upsertAll(reordered)
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
            postToast("Tidied ${reordered.size} shortcuts into semantic clusters (Undo ready)")
        }
    }

    fun openFolder(folderId: String) {
        val folder = _uiState.value.desktopFolders.firstOrNull { it.folderId == folderId } ?: return
        val count = _uiState.value.allApps.count { it.isInstalled && it.folderId == folderId }
        audioEngine.play(QazSoundEffect.FOLDER_OPEN)
        _uiState.update {
            it.copy(
                openFolderId = folderId,
                accessibilityAnnouncement = "Opened ${folder.title} folder with $count apps",
            )
        }
    }

    fun closeFolder() {
        if (_uiState.value.openFolderId != null) {
            audioEngine.play(QazSoundEffect.FOLDER_CLOSE)
            _uiState.update {
                it.copy(
                    openFolderId = null,
                    accessibilityAnnouncement = "Closed folder",
                )
            }
        }
    }

    fun setDesktopPage(pageIndex: Int) {
        val clamped = pageIndex.coerceIn(0, QazDesktopLayoutConfig.defaultPages.lastIndex)
        if (_uiState.value.activeDesktopPage != clamped) {
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
            _uiState.update { it.copy(activeDesktopPage = clamped, openFolderId = null) }
            // Release off-screen cached icon bitmaps promptly while preserving visible page & dock icons (Roadmap 404, 405)
            val st = _uiState.value
            val visibleKeys = st.allApps
                .filter { it.isInstalled && (it.pageIndex == clamped || it.isDockPinned) }
                .map { it.iconKey }
                .toSet()
            QazBubbleAssetCache.retainVisibleKeys(st.preferences.activeThemePackId, visibleKeys)
        }
    }

    fun setDesktopSearchQuery(query: String) {
        _uiState.update { it.copy(desktopSearchQuery = query) }
    }

    fun toggleDesktopEditMode() {
        val next = !_uiState.value.desktopEditMode
        audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(desktopEditMode = next) }
    }

    fun setDesktopEditMode(enabled: Boolean) {
        _uiState.update { it.copy(desktopEditMode = enabled) }
    }

    fun setAppLibraryOpen(open: Boolean) {
        if (open) audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        _uiState.update { it.copy(appLibraryOpen = open) }
    }

    fun setCleanDesktopMode(clean: Boolean) {
        viewModelScope.launch { prefsRepo.setCleanDesktopMode(clean) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun setDesktopIconDensity(density: DesktopIconDensity) {
        viewModelScope.launch { prefsRepo.setDesktopIconDensity(density.name) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun setDesktopIconSizeDp(sizeDp: Int) {
        val clamped = sizeDp.coerceIn(48, 72)
        viewModelScope.launch { prefsRepo.setDesktopIconSizeDp(clamped) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun updateDesktopItemGridPosition(
        itemId: String,
        isFolder: Boolean,
        gridX: Int,
        gridY: Int,
    ) {
        val clampedX = gridX.coerceIn(0, 12)
        val clampedY = gridY.coerceIn(0, 12)
        viewModelScope.launch(Dispatchers.IO) {
            if (isFolder) {
                val fld = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == itemId } ?: return@launch
                db.desktopFolderDao().upsert(fld.copy(gridX = clampedX, gridY = clampedY))
            } else {
                val app = db.desktopAppDao().getAllOnce().firstOrNull { it.appId == itemId } ?: return@launch
                db.desktopAppDao().upsert(app.copy(gridX = clampedX, gridY = clampedY))
            }
            audioEngine.play(QazSoundEffect.COIN_TAP)
        }
    }

    fun duplicateFolderShortcutTile(folderId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val source = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == folderId } ?: return@launch
            recordUndoSnapshot("Duplicate folder ${source.title}")
            val copyFolder = source.copy(
                folderId = "fld_${UUID.randomUUID().toString().take(8)}",
                title = "${source.title.take(12)} Copy",
                sortOrder = source.sortOrder + 1,
                createdAtMs = System.currentTimeMillis(),
            )
            db.desktopFolderDao().upsert(copyFolder)
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Duplicated folder tile \"${copyFolder.title}\"")
        }
    }

    fun setErrorReportingConsent(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setErrorReportingConsent(enabled) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(if (enabled) "Privacy-safe error diagnostics consent enabled" else "Error recording consent disabled")
    }

    fun clearRecordedDiagnostics() {
        QazCrashAndErrorRecorder.clearConsentedErrors(appContext)
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        postToast("Cleared local error & diagnostic logs")
    }

    fun exportPrivacySafeDiagnosticsBundle(onComplete: ((String) -> Unit)? = null) {
        val snapshot = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            val result = QazDiagnosticsBundleExporter.exportBundle(
                context = appContext,
                preferences = snapshot.preferences,
                deviceSnapshot = snapshot.deviceSnapshot,
                ptyCount = snapshot.terminalTabs.size,
                bridgeStatus = snapshot.bridgeStatus,
                x11Running = snapshot.x11State.serverRunning,
                activeModelSummary = snapshot.companionState.loadedManifest?.fileName
                    ?: snapshot.companionState.selectedLoopbackModel
                    ?: snapshot.companionState.statusBanner,
                allApps = snapshot.allApps,
                plugins = snapshot.plugins,
            )
            result.onSuccess { relPath ->
                val audit = QazSecurityAuditLog.record(
                    context = appContext,
                    category = QazSecurityAuditCategory.SAF_EXPORT,
                    outcome = "EXPORTED",
                    detail = "Exported redacted diagnostics bundle to Tier 3/$relPath (no chat transcripts or model weights)",
                )
                _uiState.update { it.copy(securityAuditEntries = audit) }
                audioEngine.play(QazSoundEffect.FILE_SAVE)
                postToast("Exported privacy-safe diagnostics -> Tier 3/$relPath")
                onComplete?.invoke(relPath)
            }.onFailure { err ->
                QazCrashAndErrorRecorder.recordConsentedError(
                    context = appContext,
                    consentGranted = snapshot.preferences.errorReportingConsent,
                    component = "DiagnosticsExport",
                    throwable = err,
                )
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Diagnostics export failed: ${err.message}")
            }
        }
    }

    fun setHideDesktopSubtitles(hide: Boolean) {
        viewModelScope.launch { prefsRepo.setHideDesktopSubtitles(hide) }
    }

    fun dismissDesktopGuide() {
        viewModelScope.launch { prefsRepo.setDesktopGuideDismissed(true) }
    }

    fun createFolder(
        title: String,
        tintFamily: FolderTintFamily = FolderTintFamily.HOLO_PRISM,
        pageIndex: Int = _uiState.value.activeDesktopPage,
        initialAppIds: List<String> = emptyList(),
    ) {
        val cleanTitle = title.trim().ifEmpty { "Folder" }.take(18)
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Create folder $cleanTitle")
            val existing = db.desktopFolderDao().getAllOnce()
            val nextSort = (existing.filter { it.pageIndex == pageIndex }.maxOfOrNull { it.sortOrder } ?: 0) + 1
            val folder = DesktopFolderEntity(
                folderId = "fld_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                tintFamily = tintFamily.name,
                pageIndex = pageIndex,
                sortOrder = nextSort,
                createdAtMs = System.currentTimeMillis(),
            )
            db.desktopFolderDao().upsert(folder)
            if (initialAppIds.isNotEmpty()) {
                val appsToMove = db.desktopAppDao().getAllOnce()
                    .filter { it.appId in initialAppIds }
                    .map { it.copy(folderId = folder.folderId, pageIndex = pageIndex, pinnedToDesktop = true, isInstalled = true) }
                if (appsToMove.isNotEmpty()) {
                    db.desktopAppDao().upsertAll(appsToMove)
                }
            }
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Created folder \"$cleanTitle\"")
        }
    }

    fun createFolderFromApps(
        sourceApp: DesktopAppEntity,
        targetApp: DesktopAppEntity,
        title: String = "Workspace Group",
    ) {
        if (sourceApp.appId == targetApp.appId) return
        val targetPage = targetApp.pageIndex
        createFolder(
            title = title,
            tintFamily = FolderTintFamily.HOLO_PRISM,
            pageIndex = targetPage,
            initialAppIds = listOf(targetApp.appId, sourceApp.appId),
        )
    }

    fun renameFolder(folderId: String, newTitle: String) {
        val clean = newTitle.trim().take(18)
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == folderId } ?: return@launch
            db.desktopFolderDao().upsert(current.copy(title = clean))
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Renamed folder to \"$clean\"")
        }
    }

    fun recolorFolder(folderId: String, tint: FolderTintFamily) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == folderId } ?: return@launch
            db.desktopFolderDao().upsert(current.copy(tintFamily = tint.name))
            audioEngine.play(QazSoundEffect.COIN_TAP)
        }
    }

    fun setFolderIconStyleOverride(folderId: String, style: IconPackStyle?) {
        val currentJson = _uiState.value.preferences.folderThemesJson
        val nextJson = com.example.qaz.model.QazFolderThemeRegistry.updateFolder(currentJson, folderId) {
            it.copy(iconStyleOverride = style)
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setFolderThemesJson(nextJson)
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Folder icon style -> ${style?.label ?: "Follow Global Theme"}")
        }
    }

    fun setFolderAmbientTint(folderId: String, enabled: Boolean) {
        val currentJson = _uiState.value.preferences.folderThemesJson
        val nextJson = com.example.qaz.model.QazFolderThemeRegistry.updateFolder(currentJson, folderId) {
            it.copy(ambientWallpaperTint = enabled)
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setFolderThemesJson(nextJson)
            audioEngine.play(QazSoundEffect.COIN_TAP)
        }
    }

    fun moveFolderToPage(folderId: String, targetPageIndex: Int) {
        val page = targetPageIndex.coerceIn(0, QazDesktopLayoutConfig.defaultPages.lastIndex)
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Move folder to ${QazDesktopLayoutConfig.titleForPage(page)}")
            val current = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == folderId } ?: return@launch
            db.desktopFolderDao().upsert(current.copy(pageIndex = page))
            val children = db.desktopAppDao().getAllOnce().filter { it.folderId == folderId }.map { it.copy(pageIndex = page) }
            if (children.isNotEmpty()) db.desktopAppDao().upsertAll(children)
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
            postToast("Moved \"${current.title}\" to ${QazDesktopLayoutConfig.titleForPage(page)}")
        }
    }

    fun removeFolder(folderId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val folder = db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == folderId } ?: return@launch
            recordUndoSnapshot("Remove folder ${folder.title}")
            val children = db.desktopAppDao().getAllOnce()
                .filter { it.folderId == folderId }
                .map { it.copy(folderId = null, pageIndex = folder.pageIndex) }
            if (children.isNotEmpty()) {
                db.desktopAppDao().upsertAll(children)
            }
            db.desktopFolderDao().deleteById(folderId)
            _uiState.update { if (it.openFolderId == folderId) it.copy(openFolderId = null) else it }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Removed folder \"${folder.title}\" (apps kept)")
        }
    }

    fun moveAppToFolder(appId: String, folderId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = db.desktopAppDao().getAllOnce().firstOrNull { it.appId == appId } ?: return@launch
            val folder = folderId?.let { id -> db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == id } }
            if (folderId != null && folder == null) return@launch
            recordUndoSnapshot(if (folder != null) "Move ${app.name} to ${folder.title}" else "Remove ${app.name} from folder")
            val nextPage = folder?.pageIndex ?: app.pageIndex
            db.desktopAppDao().upsert(
                app.copy(
                    folderId = folderId,
                    pageIndex = nextPage,
                    pinnedToDesktop = true,
                    isInstalled = true,
                )
            )
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast(if (folder != null) "Added \"${app.name}\" to ${folder.title}" else "Moved \"${app.name}\" out of folder")
        }
    }

    fun moveAppToPage(appId: String, targetPageIndex: Int) {
        val page = targetPageIndex.coerceIn(0, QazDesktopLayoutConfig.defaultPages.lastIndex)
        viewModelScope.launch(Dispatchers.IO) {
            val app = db.desktopAppDao().getAllOnce().firstOrNull { it.appId == appId } ?: return@launch
            recordUndoSnapshot("Move ${app.name} to ${QazDesktopLayoutConfig.titleForPage(page)}")
            db.desktopAppDao().upsert(app.copy(folderId = null, pageIndex = page))
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        }
    }

    fun toggleAppFavorite(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopAppDao().setFavorite(app.appId, !app.isFavorite)
            audioEngine.play(QazSoundEffect.COIN_TAP)
        }
    }

    fun toggleAppDockPin(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val all = db.desktopAppDao().getAllOnce()
            val nextPinned = !app.isDockPinned
            if (nextPinned && all.count { it.isDockPinned } >= 5) {
                postToast("Dock supports up to 5 pinned modules. Unpin one first.")
                return@launch
            }
            db.desktopAppDao().setDockPinned(app.appId, nextPinned)
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast(if (nextPinned) "Pinned \"${app.name}\" to Dock" else "Unpinned \"${app.name}\" from Dock")
        }
    }

    fun setPackageInstalled(app: DesktopAppEntity, installed: Boolean) {
        _uiState.update {
            it.copy(
                packageRollbackSnapshot = it.packageRollbackSnapshot + (app.appId to (app.isInstalled to app.version))
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopAppDao().setInstallState(app.appId, installed = installed, pinned = installed)
            audioEngine.play(if (installed) QazSoundEffect.PKG_INSTALLED else QazSoundEffect.WINDOW_CLOSE)
        }
    }

    fun rollbackPackageTransaction(app: DesktopAppEntity) {
        val prior = _uiState.value.packageRollbackSnapshot[app.appId] ?: return
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopAppDao().upsert(app.copy(isInstalled = prior.first, pinnedToDesktop = prior.first, version = prior.second))
            _uiState.update { it.copy(packageRollbackSnapshot = it.packageRollbackSnapshot - app.appId) }
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
            postToast("Rolled back ${app.name} to v${prior.second} (installed=${prior.first})")
        }
    }

    fun toggleAppPinned(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot(if (app.pinnedToDesktop) "Unpin ${app.name}" else "Pin ${app.name}")
            db.desktopAppDao().setInstallState(app.appId, installed = app.isInstalled, pinned = !app.pinnedToDesktop)
        }
    }

    fun pinAndroidTemplateToDesktop(template: AndroidShortcutTemplate, folderId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val targetFolder = folderId?.let { id -> db.desktopFolderDao().getAllOnce().firstOrNull { it.folderId == id } }
            val entity = DesktopAppEntity(
                appId = template.id,
                name = template.label,
                subtitle = template.subtitle,
                category = AppCategory.ANDROID_SHORTCUT.name,
                iconKey = template.iconKey,
                launchTarget = QazShortcutCatalog.encodeTemplateTarget(template),
                version = "intent",
                sizeKb = 4,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 50,
                folderId = targetFolder?.folderId,
                pageIndex = targetFolder?.pageIndex ?: _uiState.value.activeDesktopPage,
            )
            db.desktopAppDao().upsert(entity)
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast(
                if (targetFolder != null) "Pinned \"${template.label}\" into ${targetFolder.title}"
                else "Pinned \"${template.label}\" to Desktop"
            )
        }
    }

    fun addCustomWebShortcut(label: String, url: String) {
        val cleanLabel = label.trim()
        val cleanUrl = url.trim()
        if (cleanLabel.isEmpty() || cleanUrl.isEmpty()) return
        val validation = QazPluginGovernanceEngine.validateShortcutTarget(cleanUrl)
        if (!validation.valid || validation.normalizedTarget == null) {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            postToast(validation.errorMessage ?: "Invalid shortcut URI scheme.")
            return
        }
        val normalized = validation.normalizedTarget
        val targetEncoded = if (validation.scheme == "http" || validation.scheme == "https") {
            QazShortcutCatalog.encodeUrlTarget(normalized)
        } else {
            "INTENT:$normalized"
        }
        viewModelScope.launch(Dispatchers.IO) {
            val id = "usr_${UUID.randomUUID().toString().take(8)}"
            val entity = DesktopAppEntity(
                appId = id,
                name = cleanLabel.take(18),
                subtitle = normalized.take(28),
                category = AppCategory.ANDROID_SHORTCUT.name,
                iconKey = QazDynamicCoinIconGenerator.encodeKey(cleanLabel),
                launchTarget = targetEncoded,
                version = validation.scheme ?: "web",
                sizeKb = 2,
                isInstalled = true,
                pinnedToDesktop = true,
                sortOrder = 60,
                pageIndex = _uiState.value.activeDesktopPage,
            )
            db.desktopAppDao().upsert(entity)
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Pinned \"$cleanLabel\" (${validation.scheme}) with QAZ coin icon")
        }
    }

    fun setOperatorProfile(profileName: String) {
        viewModelScope.launch { prefsRepo.setOperatorProfile(profileName) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Active profile: $profileName")
    }

    fun launchQuickTileSetting(action: QuickTileAction) {
        val ok = AndroidQuickTilesProbe.launchSystemTileSettings(appContext, action)
        if (ok) {
            audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        } else {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            postToast("System ${action.name.lowercase()} settings panel is unavailable on this device.")
        }
    }

    fun regenerateAppCoinIcon(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nextKey = if (app.iconKey.startsWith("dyn:")) {
                QazDynamicCoinIconGenerator.regenerateKey(app.iconKey, app.name)
            } else {
                QazDynamicCoinIconGenerator.encodeKey(app.name, salt = app.sortOrder + 1)
            }
            db.desktopAppDao().upsert(app.copy(iconKey = nextKey))
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Remastered QAZ Glass Medallion badge for ${app.name}")
        }
    }

    fun openDesktopAppAsFloating(app: DesktopAppEntity) {
        recordRecentAppLaunch(app.appId)
        _uiState.update { it.copy(openFolderId = null, appLibraryOpen = false) }
        viewModelScope.launch {
            if (!_uiState.value.preferences.freeformModeEnabled) {
                prefsRepo.setFreeformModeEnabled(true)
            }
            when (AppCategory.entries.firstOrNull { it.name == app.category }) {
                AppCategory.SYSTEM, AppCategory.PACKAGE -> {
                    val linuxMatch = LinuxAppKind.entries.firstOrNull {
                        it.name.equals(app.launchTarget, ignoreCase = true)
                    }
                    if (linuxMatch != null) {
                        openFloatingWindow(DesktopRoute.LINUX_SUITE, linuxMatch)
                    } else {
                        val route = DesktopRoute.entries.firstOrNull { it.name == app.launchTarget }
                            ?: DesktopRoute.TERMINAL
                        openFloatingWindow(route, null)
                    }
                }
                AppCategory.LINUX_APP -> {
                    val kind = LinuxAppKind.entries.firstOrNull { it.name == app.launchTarget || it.id == app.appId }
                        ?: LinuxAppKind.HTOP
                    openFloatingWindow(DesktopRoute.LINUX_SUITE, kind)
                }
                AppCategory.X11_APP -> {
                    val kind = X11AppKind.entries.firstOrNull { it.name == app.launchTarget } ?: X11AppKind.XCLOCK
                    x11Server.launchWindow(kind)
                    openFloatingWindow(DesktopRoute.X11_DISPLAY, null)
                }
                else -> launchDesktopApp(app)
            }
        }
    }

    fun trashOrUninstallApp(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Remove ${app.name}")
            if (app.category == AppCategory.ANDROID_SHORTCUT.name) {
                db.desktopAppDao().setInstallState(app.appId, installed = false, pinned = false)
                postToast("Moved shortcut \"${app.name}\" to Trash")
            } else if (app.category == AppCategory.SYSTEM.name) {
                db.desktopAppDao().setInstallState(app.appId, installed = true, pinned = false)
                postToast("Unpinned \"${app.name}\" from Desktop (re-pin via App Library)")
            } else {
                db.desktopAppDao().setInstallState(app.appId, installed = false, pinned = false)
                postToast("Moved \"${app.name}\" to Trash")
            }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        }
    }

    fun setTrashDialogOpen(open: Boolean) {
        if (open) audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(trashDialogOpen = open) }
    }

    fun restoreAppFromTrash(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopAppDao().setInstallState(app.appId, installed = true, pinned = true)
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Restored \"${app.name}\" to Desktop")
        }
    }

    fun purgeTrashedApp(app: DesktopAppEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Delete ${app.name}")
            db.desktopAppDao().deleteById(app.appId)
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Deleted \"${app.name}\" from Trash")
        }
    }

    fun moveDesktopApp(app: DesktopAppEntity, delta: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val ordered = _uiState.value.desktopIcons.sortedWith(compareBy({ it.sortOrder }, { it.name })).toMutableList()
            val idx = ordered.indexOfFirst { it.appId == app.appId }
            if (idx < 0) return@launch
            val targetIdx = (idx + delta).coerceIn(0, ordered.lastIndex)
            if (idx == targetIdx) return@launch
            recordUndoSnapshot("Reorder ${app.name}")
            val moved = ordered.removeAt(idx)
            ordered.add(targetIdx, moved)
            val reindexed = ordered.mapIndexed { newIdx, item -> item.copy(sortOrder = newIdx + 1) }
            db.desktopAppDao().upsertAll(reindexed)
            audioEngine.play(QazSoundEffect.COIN_TAP)
        }
    }

    fun removeShortcut(appId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            recordUndoSnapshot("Remove shortcut")
            db.desktopAppDao().deleteById(appId)
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        }
    }

    fun togglePlugin(pluginId: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentPlugins = db.pluginStateDao().getAllOnce()
            val target = currentPlugins.firstOrNull { it.pluginId == pluginId }
            val manifest = target?.let { QazPluginGovernanceEngine.manifestFor(it) }
            if (enabled && manifest != null && (!manifest.isDeclarativeQazOwned || !manifest.signatureVerified)) {
                QazPluginGovernanceEngine.recordPluginEvent(
                    appContext,
                    pluginId = pluginId,
                    pluginName = target.name,
                    requestedAction = "ENABLE",
                    allowed = false,
                    reason = "Blocked: non-declarative or unverified plugin manifest.",
                )
                refreshPluginGovernanceState()
                postToast("Blocked unverified plugin $pluginId")
                return@launch
            }
            QazPluginGovernanceEngine.savePluginRollbackSnapshot(appContext, currentPlugins)
            db.pluginStateDao().setEnabled(pluginId, enabled)
            val activeTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel)
            val lifecycleRes = if (enabled) {
                com.example.qaz.core.GemstonePluginRegistry.loadPlugin(
                    pluginId = pluginId,
                    context = com.example.qaz.core.GemstonePluginContext(activeTier = activeTier),
                )
            } else {
                com.example.qaz.core.GemstonePluginRegistry.unloadPlugin(
                    pluginId = pluginId,
                    context = com.example.qaz.core.GemstonePluginContext(activeTier = activeTier),
                )
            }
            QazPluginGovernanceEngine.recordPluginEvent(
                appContext,
                pluginId = pluginId,
                pluginName = target?.name ?: pluginId,
                requestedAction = if (enabled) "ENABLE" else "DISABLE",
                allowed = true,
                reason = if (enabled) {
                    "Declarative manifest verified (SHA-256 ${manifest?.manifestSha256?.take(10) ?: "ok"}, zero DCL) · ${lifecycleRes.message}"
                } else {
                    "Disabled cleanly by operator · ${lifecycleRes.message}"
                },
            )
            refreshPluginGovernanceState()
            val audit = QazSecurityAuditLog.record(
                context = appContext,
                category = QazSecurityAuditCategory.PLUGIN_TOGGLE,
                outcome = if (enabled) "ENABLED" else "DISABLED",
                detail = "Plugin $pluginId (${target?.name ?: pluginId}) toggled ${if (enabled) "ON" else "OFF"} (${lifecycleRes.state})",
            )
            _uiState.update { it.copy(securityAuditEntries = audit) }
            audioEngine.play(if (enabled) QazSoundEffect.WINDOW_OPEN else QazSoundEffect.WINDOW_CLOSE)
        }
    }

    fun executeGemstonePlugin(pluginId: String, command: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val activeTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel)
            val currentPlugins = db.pluginStateDao().getAllOnce()
            val target = currentPlugins.firstOrNull { it.pluginId == pluginId }
            if (target != null) {
                com.example.qaz.core.GemstonePluginRegistry.syncWithPersistedStates(
                    persistedStates = mapOf(pluginId to target.enabled),
                    activeTier = activeTier,
                )
            }
            val result = com.example.qaz.core.GemstonePluginRegistry.executePlugin(
                pluginId = pluginId,
                request = com.example.qaz.core.GemstonePluginExecutionRequest(
                    command = command,
                    activeTier = activeTier,
                ),
            )
            QazPluginGovernanceEngine.recordPluginEvent(
                appContext,
                pluginId = pluginId,
                pluginName = target?.name ?: pluginId,
                requestedAction = "EXECUTE(${result.command})",
                allowed = result.success,
                reason = result.output,
            )
            val events = QazPluginGovernanceEngine.loadPluginEvents(appContext)
            _uiState.update {
                it.copy(
                    lastPluginExecutionResult = result,
                    pluginEvents = events,
                )
            }
            audioEngine.play(if (result.success) QazSoundEffect.COIN_TAP else QazSoundEffect.ERROR_BLIP)
            postToast(result.output)
        }
    }

    fun refreshPluginGovernanceState() {
        viewModelScope.launch(Dispatchers.IO) {
            val events = QazPluginGovernanceEngine.loadPluginEvents(appContext)
            val hasRollback = QazPluginGovernanceEngine.loadPluginRollbackSnapshot(appContext).isNotEmpty()
            _uiState.update { it.copy(pluginEvents = events, hasPluginRollback = hasRollback) }
        }
    }

    fun resetPluginsToDefaults() {
        viewModelScope.launch(Dispatchers.IO) {
            val current = db.pluginStateDao().getAllOnce()
            QazPluginGovernanceEngine.savePluginRollbackSnapshot(appContext, current)
            val defaults = QazPluginGovernanceEngine.defaultPluginStatesMap()
            defaults.forEach { (id, en) -> db.pluginStateDao().setEnabled(id, en) }
            com.example.qaz.core.GemstonePluginRegistry.syncWithPersistedStates(
                persistedStates = defaults,
                activeTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel),
            )
            QazPluginGovernanceEngine.recordPluginEvent(
                appContext,
                pluginId = "system",
                pluginName = "Plugin Governance",
                requestedAction = "RESET_DEFAULTS",
                allowed = true,
                reason = "Reset all declarative plugins to compiled QAZ defaults.",
            )
            refreshPluginGovernanceState()
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
            postToast("Reset all plugins to QAZ defaults")
        }
    }

    fun rollbackPluginChanges() {
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = QazPluginGovernanceEngine.loadPluginRollbackSnapshot(appContext)
            if (snapshot.isEmpty()) {
                postToast("No plugin rollback state saved yet.")
                return@launch
            }
            snapshot.forEach { (id, en) -> db.pluginStateDao().setEnabled(id, en) }
            com.example.qaz.core.GemstonePluginRegistry.syncWithPersistedStates(
                persistedStates = snapshot,
                activeTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel),
            )
            QazPluginGovernanceEngine.recordPluginEvent(
                appContext,
                pluginId = "system",
                pluginName = "Plugin Governance",
                requestedAction = "ROLLBACK",
                allowed = true,
                reason = "Rolled back ${snapshot.size} plugin state(s) to previous snapshot.",
            )
            refreshPluginGovernanceState()
            audioEngine.play(QazSoundEffect.WINDOW_OPEN)
            postToast("Rolled back plugin states")
        }
    }

    fun clearPluginEventLog() {
        viewModelScope.launch(Dispatchers.IO) {
            QazPluginGovernanceEngine.clearPluginEvents(appContext)
            refreshPluginGovernanceState()
            postToast("Cleared plugin event log")
        }
    }

    fun loadRuntimePluginByClassName(className: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val activeTier = IsolationTier.fromLevel(_uiState.value.preferences.activeTierLevel)
            val result = com.example.qaz.core.PluginManager.default.loadByClassName(
                className = className,
                autoLoad = true,
                context = com.example.qaz.core.GemstonePluginContext(activeTier = activeTier),
            )
            result.fold(
                onSuccess = { loadedPlugin ->
                    val currentPlugins = db.pluginStateDao().getAllOnce()
                    QazPluginGovernanceEngine.savePluginRollbackSnapshot(appContext, currentPlugins)
                    db.pluginStateDao().upsertAll(
                        listOf(
                            com.example.qaz.data.PluginStateEntity(
                                pluginId = loadedPlugin.pluginId,
                                name = loadedPlugin.displayName,
                                description = loadedPlugin.description,
                                version = loadedPlugin.version,
                                capabilityScope = loadedPlugin.capabilityScope,
                                enabled = true,
                                configSummary = "In-APK Class: ${className.trim()}",
                            ),
                        ),
                    )
                    QazPluginGovernanceEngine.recordPluginEvent(
                        appContext,
                        pluginId = loadedPlugin.pluginId,
                        pluginName = loadedPlugin.displayName,
                        requestedAction = "DYNAMIC_LOAD(${className.trim()})",
                        allowed = true,
                        reason = "Loaded signed in-APK GemstonePlugin class via PluginManager.",
                    )
                    refreshPluginGovernanceState()
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    postToast("Dynamically loaded ${loadedPlugin.displayName} (${loadedPlugin.pluginId})")
                },
                onFailure = { err ->
                    QazPluginGovernanceEngine.recordPluginEvent(
                        appContext,
                        pluginId = className.trim().take(40).ifBlank { "unknown" },
                        pluginName = "PluginManager Runtime Loader",
                        requestedAction = "DYNAMIC_LOAD(${className.trim()})",
                        allowed = false,
                        reason = err.message ?: "Dynamic load rejected",
                    )
                    refreshPluginGovernanceState()
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Plugin load rejected: ${err.message}")
                },
            )
        }
    }

    fun setWallpaper(family: String) {
        viewModelScope.launch { prefsRepo.setWallpaper(family) }
    }

    fun setAudioEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAudioEnabled(enabled)
            if (enabled) audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        }
    }

    fun setAudioVolume(volume: Float) {
        viewModelScope.launch { prefsRepo.setAudioVolume(volume) }
    }

    fun setTerminalFontSize(sizeSp: Int) {
        viewModelScope.launch { prefsRepo.setTerminalFontSize(sizeSp.coerceIn(10, 18)) }
    }

    fun adjustTerminalFontSize(delta: Int) {
        val next = (_uiState.value.preferences.terminalFontSizeSp + delta).coerceIn(10, 18)
        setTerminalFontSize(next)
    }

    fun setTerminalFontFamily(fontFamily: TerminalFontFamily) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalFontFamily(fontFamily.name) }
        postToast("Terminal font: ${fontFamily.label}")
    }

    fun setTerminalSessionLogging(enabled: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalSessionLogging(enabled) }
        postToast(if (enabled) "Terminal session logging enabled" else "Terminal session logging paused")
    }

    fun setTerminalColorTheme(theme: TerminalColorTheme) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalColorTheme(theme.name) }
    }

    fun setTerminalThemeMode(mode: com.example.qaz.model.TerminalThemeMode) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalThemeMode(mode.name) }
        postToast("Terminal theme mode: ${mode.label}")
    }

    fun setTerminalSplitLayout(layout: TerminalSplitLayout) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalSplitLayout(layout.name) }
    }

    fun cycleTerminalCursorStyle() {
        val current = TerminalCursorStyle.fromNameOrDefault(_uiState.value.preferences.terminalCursorStyle)
        val next = when (current) {
            TerminalCursorStyle.BLOCK -> TerminalCursorStyle.BEAM
            TerminalCursorStyle.BEAM -> TerminalCursorStyle.UNDERLINE
            TerminalCursorStyle.UNDERLINE -> TerminalCursorStyle.BLOCK
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalCursorStyle(next.name) }
    }

    fun toggleTerminalLineNumbers() {
        val next = !_uiState.value.preferences.terminalLineNumbers
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalLineNumbers(next) }
    }

    fun toggleTerminalBroadcastMode() {
        val next = !_uiState.value.terminalBroadcastMode
        _uiState.update { it.copy(terminalBroadcastMode = next) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(if (next) "Broadcast input enabled across all tabs" else "Broadcast mode off")
    }

    fun createTerminalTabForProfile(profile: QazShellProfile) {
        val entity = TerminalSessionEntity(
            sessionId = "tab_${UUID.randomUUID().toString().take(8)}",
            title = profile.title,
            tierLevel = profile.tier.level,
            workingDirectory = "",
            transcriptTail = "",
            commandHistory = "",
            isActive = true,
            lastUpdatedMs = System.currentTimeMillis(),
        )
        startPtyForEntity(entity)
        _uiState.update { state ->
            state.copy(
                activeTabId = entity.sessionId,
                terminalTabs = state.terminalTabs.map {
                    if (it.sessionId == entity.sessionId) it.copy(profileId = profile.id) else it
                },
                workspacePersistedAtMs = System.currentTimeMillis(),
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        viewModelScope.launch(Dispatchers.IO) {
            db.terminalSessionDao().upsert(entity)
            db.terminalSessionDao().setActiveSession(entity.sessionId)
            prefsRepo.setActiveTabId(entity.sessionId)
            prefsRepo.setActiveTierLevel(profile.tier.level)
        }
        dispatchCommandToTab(profile.initCommand, entity.sessionId)
    }

    fun bookmarkTerminalLine(sessionId: String, lineNumber: Int) {
        _uiState.update { state ->
            state.copy(
                terminalTabs = state.terminalTabs.map { tab ->
                    if (tab.sessionId == sessionId) {
                        val updated = (tab.bookmarks + lineNumber).distinct().takeLast(20)
                        tab.copy(bookmarks = updated)
                    } else tab
                }
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Bookmarked line $lineNumber")
    }

    fun checkPackageUpdatesNow() {
        val updates = QazPackageCatalog.availableUpdates(_uiState.value.allApps)
        _uiState.update { it.copy(lastPackageUpdateCheckMs = System.currentTimeMillis()) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(
            if (updates.isEmpty()) "All QAZ packages are up to date"
            else "${updates.size} package update(s) available"
        )
    }

    fun upgradePackage(app: DesktopAppEntity) {
        val entry = QazPackageCatalog.findEntry(app.appId) ?: return
        _uiState.update {
            it.copy(
                packageRollbackSnapshot = it.packageRollbackSnapshot + (app.appId to (app.isInstalled to app.version))
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.desktopAppDao().upsert(QazPackageCatalog.upgradedEntity(app))
            _uiState.update { it.copy(lastPackageUpdateCheckMs = System.currentTimeMillis()) }
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Updated ${app.name} -> v${entry.latestVersion}")
        }
    }

    fun upgradeAllPackages() {
        val updates = QazPackageCatalog.availableUpdates(_uiState.value.allApps)
        if (updates.isEmpty()) {
            checkPackageUpdatesNow()
            return
        }
        _uiState.update { cur ->
            val additions = updates.associate { (app, _) -> app.appId to (app.isInstalled to app.version) }
            cur.copy(packageRollbackSnapshot = cur.packageRollbackSnapshot + additions)
        }
        viewModelScope.launch(Dispatchers.IO) {
            updates.forEach { (app, _) ->
                db.desktopAppDao().upsert(QazPackageCatalog.upgradedEntity(app))
            }
            _uiState.update { it.copy(lastPackageUpdateCheckMs = System.currentTimeMillis()) }
            audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            postToast("Upgraded ${updates.size} package(s) to latest release")
        }
    }

    fun setCompanionBubbleLocked(locked: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setCompanionBubbleLocked(locked) }
        postToast(if (locked) "QAZ bubble locked at current position" else "QAZ bubble unlocked — drag to move or hold & pull to shoot")
    }

    fun saveCompanionBubblePosition(xFrac: Float, yFrac: Float) {
        viewModelScope.launch { prefsRepo.setCompanionBubblePosition(xFrac, yFrac) }
    }

    fun openScreensaverMode() {
        audioEngine.play(QazSoundEffect.DESKTOP_REVEAL)
        _uiState.update { it.copy(screensaverActive = true) }
    }

    fun closeScreensaverMode() {
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        _uiState.update { it.copy(screensaverActive = false) }
    }

    fun openHiddenGemsWorkspace() {
        audioEngine.play(QazSoundEffect.DESKTOP_REVEAL)
        _uiState.update { it.copy(hiddenGemsWorkspaceOpen = true) }
    }

    fun closeHiddenGemsWorkspace() {
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        _uiState.update { it.copy(hiddenGemsWorkspaceOpen = false, activeMoodOverride = null) }
    }

    fun openBubbleOcarinaStudio() {
        audioEngine.play(QazSoundEffect.DESKTOP_REVEAL)
        _uiState.update { it.copy(bubbleOcarinaOpen = true) }
    }

    fun closeBubbleOcarinaStudio() {
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        _uiState.update { it.copy(bubbleOcarinaOpen = false) }
    }

    fun selectCompanionMoodOverride(mood: com.example.qaz.companion.QazMoodState?) {
        _uiState.update { it.copy(activeMoodOverride = mood) }
        if (mood != null) {
            postToast("QAZ Companion mood: ${mood.displayTitle}")
        }
    }

    fun selectPersonaPack(packId: String) {
        _uiState.update { it.copy(activePersonaPackId = packId) }
        val label = com.example.qaz.companion.QazMoodIconRegistry.builtInPacks
            .firstOrNull { it.packId == packId }?.displayName ?: packId
        postToast("Active Persona Pack: $label")
    }

    fun updateMultiPlatformConfig(config: com.example.qaz.core.QazMultiPlatformConfig) {
        com.example.qaz.core.QazMultiPlatformSupportEngine.saveConfig(appContext, config)
        _uiState.update { it.copy(multiPlatformConfig = config) }
        postToast("Platform target: ${config.activeTargetPlatform.displayName}")
    }

    fun updateWin11Config(config: com.example.qaz.core.Win11HostBridgeConfig) {
        com.example.qaz.core.QazWindows11SupportEngine.saveConfig(appContext, config)
        _uiState.update { state ->
            val snappedWindows = if (state.preferences.freeformModeEnabled && state.floatingWindows.any { !it.isMinimized }) {
                QazWindowManagerHelper.snapWithLayout(
                    windows = state.floatingWindows,
                    layout = config.snapLayout,
                    stageWidthDp = 1280f,
                    stageHeightDp = 720f,
                )
            } else {
                state.floatingWindows
            }
            state.copy(
                win11Config = config,
                floatingWindows = snappedWindows,
            )
        }
        postToast("Win11 Snap preset: ${config.snapLayout.label}")
    }

    fun syncHiddenGemsStats(rescuedTotal: Int) {
        val safeTotal = rescuedTotal.coerceAtLeast(0)
        _uiState.update { st ->
            if (safeTotal <= st.hiddenGemsRescuedCount) st
            else st.copy(hiddenGemsRescuedCount = safeTotal)
        }
    }

    fun applyWorkspaceSceneProfile(profile: com.example.qaz.companion.QazWorkspaceSceneProfile) {
        _uiState.update { it.copy(activeSceneProfile = profile) }
        viewModelScope.launch {
            prefsRepo.setReducedMotionEnabled(profile.reducedMotion)
            prefsRepo.setQuietModeEnabled(profile.quietAudio)
            prefsRepo.setTerminalHighContrast(profile.highContrast)
            val preset = com.example.qaz.model.QazDesktopLayoutPreset.entries
                .firstOrNull { it.name == profile.recommendedPreset }
            if (preset != null) {
                prefsRepo.setDesktopLayoutPreset(preset.name)
            }
        }
        postToast("Applied scene: ${profile.title}")
    }

    fun playBounceImpactSound(power: Int = 50) {
        if (power >= 25) audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(orbWallBounceCount = it.orbWallBounceCount + 1) }
    }

    fun showInfoNotice(msg: String) {
        postToast(msg)
    }

    fun setManagedBridgeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setManagedBridgeEnabled(enabled) }
    }

    // Phase 5.2 + Phase 04: Two-Stage Bubble Motion, Audio Registry, Quiet Mode & Haptics
    fun playCoinTapSound() {
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun playOcarinaNote(
        frequencyHz: Float,
        breathIntensity: Float = 0.85f,
        timbre: com.example.qaz.companion.OcarinaTimbre = com.example.qaz.companion.OcarinaTimbre.CERAMIC_VESSEL,
        durationMs: Int = 240,
        vibratoEnabled: Boolean = true,
    ): Boolean {
        val played = audioEngine.playOcarinaFrequency(
            frequencyHz = frequencyHz,
            breathIntensity = breathIntensity,
            timbre = timbre,
            durationMs = durationMs,
            vibratoEnabled = vibratoEnabled,
        )
        if (played) {
            _uiState.update { it.copy(ocarinaNotesPlayedCount = it.ocarinaNotesPlayedCount + 1) }
        }
        return played
    }

    fun playDoubleTapFloatSound() {
        audioEngine.play(QazSoundEffect.DOUBLE_TAP_FLOAT)
    }

    fun playDragDropSound() {
        audioEngine.play(QazSoundEffect.DRAG_DROP)
    }

    fun playDesktopRevealSound() {
        audioEngine.play(QazSoundEffect.DESKTOP_REVEAL)
    }

    fun markDesktopRevealCompleted() {
        _uiState.update { it.copy(desktopRevealCompleted = true) }
    }

    fun replayDesktopLoadReveal() {
        _uiState.update {
            it.copy(
                desktopRevealCompleted = false,
                desktopRevealNonce = it.desktopRevealNonce + 1,
                currentRoute = DesktopRoute.DESKTOP,
            )
        }
        postToast("Replaying desktop bubble load reveal")
    }

    fun previewSoundEffect(effect: QazSoundEffect) {
        audioEngine.play(effect, bypassDebounce = true)
    }

    fun stopSoundPreview() {
        audioEngine.stopActive()
    }

    fun setMotionDurationPreset(preset: MotionDurationPreset) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setMotionDurationPreset(preset.name) }
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReducedMotionEnabled(enabled) }
    }

    fun setQuietModeEnabled(enabled: Boolean) {
        audioEngine.quietMode = enabled
        viewModelScope.launch { prefsRepo.setQuietModeEnabled(enabled) }
        postToast(if (enabled) "Quiet UI Mode enabled (SkullGems music unaffected)" else "Quiet UI Mode disabled")
    }

    fun setSilentBootEnabled(enabled: Boolean) {
        audioEngine.silentBoot = enabled
        viewModelScope.launch { prefsRepo.setSilentBootEnabled(enabled) }
    }

    fun setStartupChimeEnabled(enabled: Boolean) {
        audioEngine.startupChimeEnabled = enabled
        viewModelScope.launch { prefsRepo.setStartupChimeEnabled(enabled) }
    }

    fun setCompanionChirpEnabled(enabled: Boolean) {
        audioEngine.companionChirpEnabled = enabled
        viewModelScope.launch { prefsRepo.setCompanionChirpEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun toggleSoundEventEnabled(effect: QazSoundEffect, enabled: Boolean) {
        val current = _uiState.value.preferences.disabledSoundEventsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        if (enabled) current.remove(effect.name) else current.add(effect.name)
        viewModelScope.launch { prefsRepo.setDisabledSoundEventsCsv(current.joinToString(",")) }
    }

    fun completeSoundOnboarding(fullSound: Boolean, quietMode: Boolean, silentBoot: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAudioEnabled(fullSound || !quietMode)
            prefsRepo.setQuietModeEnabled(quietMode)
            prefsRepo.setSilentBootEnabled(silentBoot)
            prefsRepo.setSoundOnboardingDone(true)
        }
        if (fullSound && !quietMode) {
            audioEngine.quietMode = false
            audioEngine.play(QazSoundEffect.COIN_TAP, bypassDebounce = true)
        }
    }

    fun setMotionInspectorEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setMotionInspectorEnabled(enabled) }
    }

    fun setRecordDroppedFrames(enabled: Boolean) {
        motionTracker.setRecordDroppedFrames(enabled)
        viewModelScope.launch { prefsRepo.setRecordDroppedFrames(enabled) }
    }

    fun onMotionBegin(event: MotionEventId) {
        motionTracker.beginEvent(event)
    }

    fun onMotionComplete(event: MotionEventId, durationMs: Long) {
        motionTracker.completeEvent(event, durationMs)
    }

    fun onMotionCancel(event: MotionEventId) {
        motionTracker.cancelEvent(event)
    }

    fun recordMotionFrameDelta(deltaMs: Float) {
        motionTracker.recordFrameDelta(deltaMs)
        val targetFps = _uiState.value.deviceCapability.motionTargetFps
        frameTelemetryTracker.recordFrame(FrameTelemetrySurface.DESKTOP, deltaMs, targetFps)
    }

    fun recordSurfaceFrameTime(surface: FrameTelemetrySurface, frameMs: Float) {
        val targetFps = _uiState.value.deviceCapability.motionTargetFps
        frameTelemetryTracker.recordFrame(surface, frameMs, targetFps)
    }

    fun resetDroppedFrames() {
        motionTracker.resetDroppedFrames()
        frameTelemetryTracker.reset()
    }

    fun setIconPackStyle(style: IconPackStyle) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setIconPackStyle(style.name) }
    }

    fun setGlassMaterialPreset(preset: GlassMaterialPreset) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setGlassMaterialPreset(preset.name) }
    }

    fun setGlassContrastMode(mode: GlassContrastMode) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setGlassContrastMode(mode.name) }
    }

    fun setThemeStudioOpen(open: Boolean) {
        if (open) {
            audioEngine.play(QazSoundEffect.COIN_TAP)
            refreshAvailableThemes()
        }
        _uiState.update { it.copy(themeStudioOpen = open) }
    }

    fun refreshAvailableThemes() {
        viewModelScope.launch(Dispatchers.IO) {
            val themes = QazThemePackageManager.listAvailableThemes(appContext)
            _uiState.update { it.copy(availableThemes = themes) }
        }
    }

    fun applyThemeStudioSelection(
        manifest: QazThemeManifest,
        preset: GlassMaterialPreset,
        contrastMode: GlassContrastMode,
        wallpaperFamily: String,
    ) {
        audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        viewModelScope.launch {
            prefsRepo.setActiveThemePackId(manifest.themeId)
            prefsRepo.setGlassMaterialPreset(preset.name)
            prefsRepo.setGlassContrastMode(contrastMode.name)
            prefsRepo.setWallpaper(wallpaperFamily)
            _uiState.update { it.copy(themeStudioOpen = false) }
            postToast("Applied ${manifest.name} (${preset.label})")
        }
    }

    fun onSafCustomIconPicked(uri: Uri?, semanticKey: String) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            QazThemePackageManager.importCustomIconFromSaf(appContext, uri, semanticKey)
                .onSuccess { updated ->
                    val themes = QazThemePackageManager.listAvailableThemes(appContext)
                    prefsRepo.setActiveThemePackId(updated.themeId)
                    _uiState.update { it.copy(availableThemes = themes) }
                    audioEngine.play(QazSoundEffect.COMPANION_CHIRP)
                    postToast("Imported custom '$semanticKey' icon safely.")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Icon import rejected: ${err.message}")
                }
        }
    }

    fun onSafThemeArchivePicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = runCatching {
                appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes == null) {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Unable to read selected theme archive.")
                return@launch
            }
            QazThemePackageManager.importThemeArchiveBytesAtomically(appContext, bytes)
                .onSuccess { manifest ->
                    QazBubbleAssetCache.clear()
                    val themes = QazThemePackageManager.listAvailableThemes(appContext)
                    prefsRepo.setActiveThemePackId(manifest.themeId)
                    prefsRepo.setGlassMaterialPreset(manifest.defaultMaterialPreset.name)
                    prefsRepo.setGlassContrastMode(manifest.recommendedContrastMode.name)
                    _uiState.update { it.copy(availableThemes = themes) }
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    postToast("Imported & verified theme '${manifest.name}'.")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Theme archive rejected: ${err.message}")
                }
        }
    }

    fun exportThemePackageToUri(uri: Uri?, themeId: String) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val zipBytes = QazThemePackageManager.exportThemeToZipBytes(appContext, themeId)
                appContext.contentResolver.openOutputStream(uri)?.use { it.write(zipBytes) }
                    ?: error("Output stream unavailable")
            }.onSuccess {
                audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                postToast("Exported theme package ($themeId.zip).")
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Theme export failed: ${err.message}")
            }
        }
    }

    fun setAudioPackTheme(theme: AudioPackTheme) {
        audioEngine.packTheme = theme
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setAudioPackTheme(theme.name) }
    }

    fun setShowBootOnLaunch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowBootOnLaunch(enabled) }
    }

    fun dismissBootOverlay() {
        bootDismissedThisSession = true
        _uiState.update { it.copy(bootOverlayVisible = false) }
    }

    fun bootIntoRecoveryTerminal() {
        bootDismissedThisSession = true
        val crash = _uiState.value.pendingBootCrash
        val banner = com.example.qaz.core.QazBootRecoveryManager.formatRecoveryTerminalBanner(appContext, crash)
        _uiState.update {
            it.copy(
                bootOverlayVisible = false,
                recoveryTerminalMode = true,
            )
        }
        navigateTo(DesktopRoute.TERMINAL)
        val activeTabId = _uiState.value.activeTabId.ifBlank {
            _uiState.value.terminalTabs.firstOrNull()?.sessionId.orEmpty()
        }
        if (activeTabId.isNotBlank()) {
            appendToTabTranscript(activeTabId, banner)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val entries = QazSecurityAuditLog.record(
                context = appContext,
                category = QazSecurityAuditCategory.BOOT_RECOVERY,
                outcome = if (crash != null) "RECOVERY_TERMINAL" else "BOOT_TERMINAL",
                detail = if (crash != null) {
                    "Prioritized Recovery Terminal after crash (${crash.exceptionClass})"
                } else {
                    "Opened Terminal directly from Bootloader splash screen"
                },
            )
            _uiState.update { it.copy(securityAuditEntries = entries) }
        }
        audioEngine.play(QazSoundEffect.BOOT_CHIME)
        postToast(
            if (crash != null) "Recovery Terminal loaded with crash log & file tools"
            else "Bootloader Terminal session ready"
        )
    }

    fun clearPendingBootCrash() {
        viewModelScope.launch(Dispatchers.IO) {
            com.example.qaz.core.QazBootRecoveryManager.clearPendingCrash(appContext)
            val entries = QazSecurityAuditLog.load(appContext)
            _uiState.update {
                it.copy(
                    pendingBootCrash = null,
                    recoveryTerminalMode = false,
                    securityAuditEntries = entries,
                )
            }
            postToast("Bootloader crash recovery flag cleared")
        }
    }

    fun triggerCrashRecoveryDrill() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = com.example.qaz.core.QazBootRecoveryManager.recordSimulatedCrashDrill(appContext)
            val entries = QazSecurityAuditLog.load(appContext)
            bootDismissedThisSession = false
            _uiState.update {
                it.copy(
                    pendingBootCrash = report,
                    bootOverlayVisible = true,
                    securityAuditEntries = entries,
                )
            }
            audioEngine.play(QazSoundEffect.BOOT_CHIME)
            postToast("Crash recovery drill active — Bootloader prioritized Recovery Terminal")
        }
    }

    fun replayBootOverlay() {
        bootDismissedThisSession = false
        audioEngine.play(QazSoundEffect.BOOT_CHIME)
        _uiState.update { it.copy(bootOverlayVisible = true) }
    }

    fun setShowLoginOnLaunch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLoginOnLaunch(enabled) }
    }

    fun unlockLoginSession(
        operatorName: String,
        layoutMode: UiLayoutMode,
        tier: IsolationTier,
    ) {
        val cleanName = operatorName.trim().ifEmpty { "operator" }.take(24)
        loginUnlockedThisSession = true
        bootDismissedThisSession = true
        audioEngine.play(QazSoundEffect.BOOT_CHIME)
        _uiState.update {
            it.copy(
                loginScreenVisible = false,
                bootOverlayVisible = false,
            )
        }
        viewModelScope.launch {
            prefsRepo.setOperatorProfile(cleanName)
            prefsRepo.setUiLayoutMode(layoutMode.name)
            prefsRepo.setActiveTierLevel(tier.level)
        }
        switchActiveTabTier(tier, lockManualChoice = false)
        postToast("Welcome, $cleanName · QAZ Gemstone unlocked (L${tier.level})")
    }

    fun lockSession() {
        loginUnlockedThisSession = false
        audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(loginScreenVisible = true) }
    }

    fun setAndroidTrayOpen(open: Boolean) {
        if (open) audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(androidTrayOpen = open) }
    }

    fun toggleTerminalCompactKeyboard() {
        val next = !_uiState.value.preferences.terminalCompactKeyboard
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(terminalCompactKeyboard = next))
        }
        viewModelScope.launch { prefsRepo.setTerminalCompactKeyboard(next) }
        postToast(if (next) "QAZ Hacker-Pro Keyboard active (native IME suppressed)" else "System Keyboard mode active")
    }

    fun exportActiveTerminalTranscript(tabId: String, overrideBody: String? = null) {
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId } ?: return
        val contentToWrite = overrideBody ?: tab.transcript
        viewModelScope.launch(Dispatchers.IO) {
            val exportResult = QazTerminalSessionLogger.exportSessionLog(
                context = appContext,
                sessionId = tab.sessionId,
                tabTitle = tab.title,
                tier = tab.tier,
                fallbackTranscript = contentToWrite,
                commandHistory = tab.history,
            )
            if (exportResult.success) {
                audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                refreshContainerDirectory()
                postToast(exportResult.message)
            } else {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast(exportResult.message)
            }
        }
    }

    fun exportTerminalSessionLog(
        tabId: String = _uiState.value.activeTabId,
        targetSafUri: Uri? = null,
    ) {
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId }
            ?: _uiState.value.terminalTabs.firstOrNull()
            ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val exportResult = QazTerminalSessionLogger.exportSessionLog(
                context = appContext,
                sessionId = tab.sessionId,
                tabTitle = tab.title,
                tier = tab.tier,
                fallbackTranscript = tab.transcript,
                commandHistory = tab.history,
                targetSafUri = targetSafUri,
            )
            if (exportResult.success) {
                audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                refreshContainerDirectory()
                postToast(exportResult.message)
            } else {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast(exportResult.message)
            }
        }
    }

    fun clearTerminalSessionLog(tabId: String = _uiState.value.activeTabId) {
        val tab = _uiState.value.terminalTabs.firstOrNull { it.sessionId == tabId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            QazTerminalSessionLogger.clearSessionLog(
                context = appContext,
                sessionId = tab.sessionId,
                tabTitle = tab.title,
                tier = tab.tier,
            )
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Cleared session log for ${tab.title}")
        }
    }

    fun onSafOfflineModelPicked(uri: Uri?) {
        if (uri == null) return
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    isImportingModel = true,
                    importError = null,
                    statusBanner = "Inspecting offline model metadata via SAF...",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.importSafModel(
                context = appContext,
                uri = uri,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(outcome.statusMsg)
        }
    }

    fun dismissCompanionImportError() {
        _uiState.update { state ->
            state.copy(companionState = state.companionState.copy(importError = null))
        }
    }

    fun testLoopbackLlmBridge() {
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.probeLoopback(_uiState.value.companionState)
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.reachable) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.COIN_TAP)
            postToast(outcome.statusMsg)
        }
    }

    fun autoScanLoopbackDrivers() {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    autoScanStatus = "Scanning 127.0.0.1 (:8080, :11434, :1234, :8000)...",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.autoScanLoopbackDrivers(_uiState.value.companionState)
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            telemetryRepository.refreshNow()
            audioEngine.play(if (outcome.reachable) QazSoundEffect.MODEL_READY else QazSoundEffect.COIN_TAP)
            postToast(outcome.statusMsg)
        }
    }

    fun selectCompanionRuntimeMode(mode: com.example.qaz.companion.QazInferenceRuntimeMode) {
        activeCompanionGenJob?.cancel()
        activeCompanionGenJob = null
        val snap = _uiState.value.deviceSnapshot
        QazCompanionCoordinator.updateDeviceContext(
            snapshot = snap,
            thermalOverride = _uiState.value.companionState.thermalThrottleOverride,
            availableRamBytes = snap.memory.deviceAvailableBytes,
        )
        val next = QazCompanionCoordinator.selectRuntimeMode(_uiState.value.companionState, mode)
        _uiState.update { it.copy(companionState = next) }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(next.statusBanner)
    }

    fun runCompanionStartupSelfTest() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = _uiState.value.deviceSnapshot
            QazCompanionCoordinator.updateDeviceContext(
                snapshot = snap,
                thermalOverride = _uiState.value.companionState.thermalThrottleOverride,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            val next = QazCompanionCoordinator.runStartupSelfTest(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast(next.statusBanner)
        }
    }

    fun loadCompanionRuntime() {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    runtimeState = ModelRuntimeState.LOADING,
                    importError = null,
                    statusBanner = "Verifying model integrity & opening ${state.companionState.selectedRuntimeMode.label}...",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val snap = _uiState.value.deviceSnapshot
            QazCompanionCoordinator.updateDeviceContext(
                snapshot = snap,
                thermalOverride = _uiState.value.companionState.thermalThrottleOverride,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            val outcome = QazCompanionCoordinator.loadRuntimeModel(
                context = appContext,
                currentState = _uiState.value.companionState,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.reachable) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(outcome.statusMsg)
        }
    }

    fun unloadCompanionRuntime() {
        activeCompanionGenJob?.cancel()
        activeCompanionGenJob = null
        val next = QazCompanionCoordinator.unloadRuntimeModel(_uiState.value.companionState)
        _uiState.update { it.copy(companionState = next) }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        postToast(next.statusBanner)
    }

    fun cancelCompanionGeneration() {
        QazCompanionCoordinator.cancelActiveGeneration(3_000L)
        activeCompanionGenJob?.cancel()
        activeCompanionGenJob = null
        _uiState.update { state ->
            val nextComp = state.companionState.copy(
                isGeneratingReply = false,
                streamingPartialReply = "",
                statusBanner = "Generation cancelled cleanly",
            )
            state.copy(
                companionState = nextComp.copy(
                    runtimeState = QazCompanionCoordinator.deriveRuntimeState(nextComp),
                )
            )
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
    }

    fun runCompanionBridgeSelfTest() {
        _uiState.update { state ->
            val targetDesc = if (state.companionState.selectedRuntimeMode == com.example.qaz.companion.QazInferenceRuntimeMode.EMBEDDED_NATIVE) {
                state.companionState.selectedRuntimeMode.label
            } else {
                state.companionState.localServerUrl
            }
            state.copy(
                companionState = state.companionState.copy(
                    isGeneratingReply = true,
                    runtimeState = ModelRuntimeState.GENERATING,
                    lastBridgeDiagnosticError = null,
                    statusBanner = "Running model load self-test on $targetDesc...",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val snap = _uiState.value.deviceSnapshot
            QazCompanionCoordinator.updateDeviceContext(
                snapshot = snap,
                thermalOverride = _uiState.value.companionState.thermalThrottleOverride,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            val outcome = QazCompanionCoordinator.runBridgeSelfTest(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.reachable) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.ERROR_BLIP)
            postToast(outcome.statusMsg)
        }
    }

    fun updateCompanionInferenceConfig(config: QazInferenceConfig) {
        val manifest = _uiState.value.companionState.loadedManifest
        val clamped = config.copy(
            contextLength = QazRuntimeCapabilityMatrix.clampContextLength(config.contextLength, manifest),
            temperature = config.temperature.coerceIn(0.0f, 1.5f),
            topP = config.topP.coerceIn(0.1f, 1.0f),
            repeatPenalty = config.repeatPenalty.coerceIn(1.0f, 1.5f),
            maxTokens = config.maxTokens.coerceIn(32, 2048),
        )
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    inferenceConfig = clamped,
                    statusBanner = "Inference config: T=${"%.1f".format(clamped.temperature)} · topP=${"%.2f".format(clamped.topP)} · rep=${"%.2f".format(clamped.repeatPenalty)} · ctx=${clamped.contextLength} · max=${clamped.maxTokens}",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun resetCompanionToSafePreset() {
        _uiState.update { state ->
            state.copy(companionState = QazCompanionCoordinator.resetToSafeInferencePreset(state.companionState))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(_uiState.value.companionState.statusBanner)
    }

    fun runCompanionBenchmark() {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    isRunningBenchmark = true,
                    lastBridgeDiagnosticError = null,
                    statusBanner = "Measuring device-specific load, first-token delay, tok/s, peak RAM & thermal trend...",
                ),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val snap = _uiState.value.deviceSnapshot
            QazCompanionCoordinator.updateDeviceContext(
                snapshot = snap,
                thermalOverride = _uiState.value.companionState.thermalThrottleOverride,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            val (res, next) = QazCompanionCoordinator.runModelBenchmark(
                context = appContext,
                currentState = _uiState.value.companionState,
                availableRamBytes = snap.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(if (res.isSuccess) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(next.statusBanner)
        }
    }

    fun selectCompanionPersona(personaId: String) {
        val persona = QazPersonaCatalog.byId(personaId)
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    activePersonaId = persona.id,
                    statusBanner = "Persona active: ${persona.name} v${persona.version} (independent of model weights)",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val records = QazCompanionRecordsStore.syncSeparateRecords(
                appContext,
                _uiState.value.companionState.modelRegistry,
                persona.id,
            )
            _uiState.update { it.copy(companionState = it.companionState.copy(assetRecordSummary = records)) }
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun updateCompanionTelemetryPolicy(policy: TelemetryContextPolicy) {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    telemetryPolicy = policy,
                    statusBanner = "Context telemetry fields: ${policy.enabledFieldNames().ifEmpty { listOf("None") }.joinToString(", ")}",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun toggleCompanionAutoUnload() {
        _uiState.update { state ->
            val next = !state.companionState.autoUnloadEnabled
            state.copy(
                companionState = state.companionState.copy(
                    autoUnloadEnabled = next,
                    statusBanner = if (next) "Auto-unload on idle/memory pressure ENABLED" else "Auto-unload paused",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun toggleCompanionRetainChatHistory() {
        val next = !_uiState.value.companionState.retainChatHistory
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    retainChatHistory = next,
                    statusBanner = if (next) "Local conversation history retention ENABLED" else "Ephemeral RAM-only chat mode (disk history cleared)",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            if (!next) {
                LocalLlmBridge.deleteChatHistoryFile(appContext)
            } else {
                LocalLlmBridge.saveChatHistory(appContext, _uiState.value.companionState.messages)
            }
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun toggleCompanionLogPromptOptIn() {
        _uiState.update { state ->
            val next = !state.companionState.logPromptTextOptIn
            state.copy(
                companionState = state.companionState.copy(
                    logPromptTextOptIn = next,
                    statusBanner = if (next) "Inference log prompt previews OPTED IN" else "Inference log prompts REDACTED (default)",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun clearCompanionInferenceLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            QazCompanionRecordsStore.clearInferenceLogs(appContext)
            _uiState.update { it.copy(companionState = it.companionState.copy(inferenceLogs = emptyList())) }
            postToast("Cleared inference performance logs")
        }
    }

    fun toggleCompanionThermalThrottleOverride() {
        _uiState.update { state ->
            val next = !state.companionState.thermalThrottleOverride
            state.copy(
                companionState = state.companionState.copy(
                    thermalThrottleOverride = next,
                    statusBanner = if (next) "Thermal/battery throttle OVERRIDE active" else "Thermal/battery-aware throttling AUTO",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun acceptCompanionModelLicense() {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    licenseAcceptedForImport = true,
                )
            )
        }
    }

    fun selectCompanionRegistryFilter(filter: ModelRegistryFilter) {
        _uiState.update { state ->
            state.copy(companionState = state.companionState.copy(registryFilter = filter))
        }
    }

    fun toggleArchiveRegisteredModel(manifest: OfflineLlmManifest) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.toggleArchiveModel(appContext, manifest, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast(next.statusBanner)
        }
    }

    fun refreshCompanionLocalDocs() {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.discoverLocalDocs(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            postToast("Found ${next.selectableLocalDocs.size} workspace document(s) for offline reference")
        }
    }

    fun toggleIndexedLocalDoc(relativePath: String) {
        _uiState.update { state ->
            val current = state.companionState.indexedLocalDocs
            val updated = if (relativePath in current) current - relativePath else current + relativePath
            state.copy(
                companionState = state.companionState.copy(
                    indexedLocalDocs = updated,
                    statusBanner = "Offline Local Reference Index: ${updated.size} file(s) selected",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun recheckCompanionModelIntegrity() {
        viewModelScope.launch(Dispatchers.IO) {
            val (ok, next) = QazCompanionCoordinator.recheckActiveModelIntegrity(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(if (ok) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(next.statusBanner)
        }
    }

    fun copyCompanionSetupCommand(label: String, command: String) {
        runCatching {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, command))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Copied $label to clipboard")
    }

    fun updateCompanionServerUrl(rawUrl: String) {
        val clean = rawUrl.trim()
        if (!LocalLlmBridge.isLoopbackUrl(clean)) {
            audioEngine.play(QazSoundEffect.ERROR_BLIP)
            postToast("Only 127.0.0.1 / localhost loopback URLs are allowed.")
            return
        }
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    localServerUrl = clean,
                    localServerReachable = null,
                    activeDriverKind = LoopbackDriverKind.NONE,
                    loopbackModels = emptyList(),
                    selectedLoopbackModel = null,
                    lastBridgeDiagnosticError = null,
                    statusBanner = "Loopback endpoint set to $clean (tap Probe or Auto-Scan)",
                )
            )
        }
        telemetryRepository.refreshNow()
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun selectCompanionLoopbackModel(modelName: String) {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    selectedLoopbackModel = modelName,
                    statusBanner = "Loopback target model -> $modelName",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun toggleCompanionSystemAwareness() {
        val next = !_uiState.value.companionState.includeSystemAwareness
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    includeSystemAwareness = next,
                    statusBanner = if (next) {
                        "System HUD + Connectivity Awareness ENABLED"
                    } else {
                        "System Awareness context paused"
                    },
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun scanCompanionWorkspaceModels() {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.scanWorkspaceModels(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
        }
    }

    fun createStarterCompanionPersona() {
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.installStarterJsonPersona(
                context = appContext,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.ERROR_BLIP)
            refreshContainerDirectory()
            postToast(outcome.statusMsg)
        }
    }

    fun bindWorkspaceModel(relativePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.importWorkspaceModel(
                context = appContext,
                relativePath = relativePath,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(outcome.statusMsg)
        }
    }

    fun switchRegisteredModel(manifest: OfflineLlmManifest) {
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.switchActiveModel(
                context = appContext,
                manifest = manifest,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.MODEL_READY else QazSoundEffect.ERROR_BLIP)
            postToast(outcome.statusMsg)
        }
    }

    fun removeRegisteredModel(manifest: OfflineLlmManifest) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.removeRegistryModel(
                context = appContext,
                manifest = manifest,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Removed ${manifest.fileName} from saved models")
        }
    }

    fun refreshFoundryCatalog() {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    foundryState = state.companionState.foundryState.copy(isRefreshingCatalog = true),
                ),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            refreshFoundryCatalogInternal(showToast = true)
        }
    }

    private suspend fun refreshFoundryCatalogInternal(showToast: Boolean) {
        val snap = _uiState.value.deviceSnapshot
        val next = QazCompanionCoordinator.refreshFoundryState(
            context = appContext,
            currentState = _uiState.value.companionState,
            availableRamBytes = snap.memory.deviceAvailableBytes,
        )
        _uiState.update { it.copy(companionState = next) }
        refreshSecurityAuditTrail()
        if (next.foundryState.activeDownloads.values.any {
                it.lifecycleState == com.example.qaz.companion.StarterInstallLifecycleState.DOWNLOADING
            }
        ) {
            ensureFoundryDownloadPolling()
        }
        if (showToast) {
            postToast(next.foundryState.lastFoundryNotice ?: "Refreshed AI Model Foundry catalog & storage checks")
        }
    }

    fun startFoundryModelDownload(entry: StarterModelEntry, allowMetered: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val stateSnap = _uiState.value
            val strictOffline = stateSnap.preferences.offlineOnlyMode
            val (res, next) = QazCompanionCoordinator.startFoundryDownload(
                context = appContext,
                currentState = stateSnap.companionState,
                entry = entry,
                allowMetered = allowMetered,
                strictOfflineOnlyActive = strictOffline,
                availableRamBytes = stateSnap.deviceSnapshot.memory.deviceAvailableBytes,
            )
            _uiState.update { it.copy(companionState = next) }
            refreshSecurityAuditTrail()
            if (res.isSuccess) {
                ensureFoundryDownloadPolling()
                audioEngine.play(QazSoundEffect.PKG_INSTALLED)
            } else {
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
            }
            postToast(next.foundryState.lastFoundryNotice ?: next.statusBanner)
        }
    }

    fun cancelFoundryModelDownload(modelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.cancelFoundryDownload(
                context = appContext,
                currentState = _uiState.value.companionState,
                modelId = modelId,
            )
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast(next.foundryState.lastFoundryNotice ?: "Download cancelled")
        }
    }

    fun removeFoundryModel(manifest: OfflineLlmManifest) {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.removeFoundryModel(
                context = appContext,
                currentState = _uiState.value.companionState,
                manifest = manifest,
            )
            _uiState.update { it.copy(companionState = next) }
            refreshSecurityAuditTrail()
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast(next.statusBanner)
        }
    }

    fun exportFoundryModelToUri(manifest: OfflineLlmManifest?, uri: Uri?) {
        if (manifest == null || uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val (ok, next) = QazCompanionCoordinator.exportFoundryModelToUri(
                context = appContext,
                currentState = _uiState.value.companionState,
                manifest = manifest,
                destinationUri = uri,
            )
            _uiState.update { it.copy(companionState = next) }
            refreshSecurityAuditTrail()
            audioEngine.play(if (ok) QazSoundEffect.PKG_INSTALLED else QazSoundEffect.ERROR_BLIP)
            postToast(next.foundryState.lastFoundryNotice ?: next.statusBanner)
        }
    }

    private fun ensureFoundryDownloadPolling() {
        if (activeFoundryPollJob?.isActive == true) return
        activeFoundryPollJob = viewModelScope.launch(Dispatchers.IO) {
            var rounds = 0
            while (rounds < 720) {
                kotlinx.coroutines.delay(1500L)
                rounds += 1
                val snap = _uiState.value.deviceSnapshot
                val next = QazCompanionCoordinator.refreshFoundryState(
                    context = appContext,
                    currentState = _uiState.value.companionState,
                    availableRamBytes = snap.memory.deviceAvailableBytes,
                )
                _uiState.update { it.copy(companionState = next) }
                val stillDownloading = next.foundryState.activeDownloads.values.any {
                    it.lifecycleState == com.example.qaz.companion.StarterInstallLifecycleState.DOWNLOADING
                }
                if (!stillDownloading) {
                    refreshSecurityAuditTrail()
                    break
                }
            }
        }
    }

    fun stageActiveModelToTier4() {
        val cancelFlag = AtomicBoolean(false)
        activeModelStageCancelFlag = cancelFlag
        _uiState.update { state ->
            state.copy(companionState = state.companionState.copy(isStagingModel = true, importError = null))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.stageActiveModelToTier4(
                context = appContext,
                currentState = _uiState.value.companionState,
                availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
                cancelFlag = cancelFlag,
            )
            activeModelStageCancelFlag = null
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.PKG_INSTALLED else QazSoundEffect.ERROR_BLIP)
            refreshContainerDirectory()
            postToast(outcome.statusMsg)
        }
    }

    fun cancelActiveModelStaging() {
        activeModelStageCancelFlag?.set(true)
        postToast("Cancelling Tier 4 model staging (resumable partial kept)...")
    }

    fun verifyActiveModelAccess() {
        viewModelScope.launch(Dispatchers.IO) {
            val (ok, next) = QazCompanionCoordinator.verifyActiveModel(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(if (ok) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.ERROR_BLIP)
            postToast(next.statusBanner)
        }
    }

    fun loadModelFromDualFiles(entry: FileEntry, fromSaf: Boolean) {
        if (entry.isDirectory) return
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    isImportingModel = true,
                    importError = null,
                    statusBanner = "Loading ${entry.name} into Offline AI Bridge...",
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = if (fromSaf) {
                val uri = Uri.parse(entry.pathOrUri)
                QazCompanionCoordinator.importSafModel(
                    context = appContext,
                    uri = uri,
                    currentState = _uiState.value.companionState,
                    availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
                )
            } else {
                val tier = _uiState.value.filesState.activeTier
                val resolved = IsolationPolicyGuard.resolveSafePath(appContext, tier, entry.pathOrUri)
                val file = resolved.getOrNull()
                if (file == null || !file.isFile) {
                    QazCompanionCoordinator.ImportOutcome(
                        success = false,
                        statusMsg = "Model file not accessible: ${entry.name}",
                        nextCompanionState = _uiState.value.companionState.copy(
                            isImportingModel = false,
                            importError = "Model file not accessible: ${entry.name}",
                        ),
                    )
                } else {
                    QazCompanionCoordinator.importSafModel(
                        context = appContext,
                        uri = Uri.fromFile(file),
                        currentState = _uiState.value.companionState,
                        availableRamBytes = _uiState.value.deviceSnapshot.memory.deviceAvailableBytes,
                    )
                }
            }
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
                audioEngine.play(if (outcome.success) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.ERROR_BLIP)
                postToast(outcome.statusMsg)
                if (outcome.success) {
                    navigateTo(DesktopRoute.QAZ_COMPANION)
                }
            }
        }
    }

    fun clearOfflineModel() {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.clearModel(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Unloaded offline LLM bridge manifest")
        }
    }

    fun clearCompanionChat() {
        viewModelScope.launch(Dispatchers.IO) {
            val next = QazCompanionCoordinator.clearChat(appContext, _uiState.value.companionState)
            _uiState.update { it.copy(companionState = next) }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Cleared QAZ Companion chat transcript")
        }
    }

    fun exportCompanionChatMarkdown() {
        val entries = _uiState.value.companionState.messages
        viewModelScope.launch(Dispatchers.IO) {
            LocalLlmBridge.exportChatMarkdown(appContext, entries)
                .onSuccess { rel ->
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    refreshContainerDirectory()
                    postToast("Exported Companion transcript to Tier 3 $rel")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Export failed: ${err.message}")
                }
        }
    }

    fun saveCompanionRule(matchKeyword: String, replyText: String, customSystemPrompt: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.saveCustomRule(
                context = appContext,
                matchKeyword = matchKeyword,
                replyText = replyText,
                customSystemPrompt = customSystemPrompt,
                currentState = _uiState.value.companionState,
            )
            _uiState.update { it.copy(companionState = outcome.nextCompanionState) }
            audioEngine.play(if (outcome.success) QazSoundEffect.COMPANION_CHIRP else QazSoundEffect.ERROR_BLIP)
            refreshContainerDirectory()
            postToast(outcome.statusMsg)
        }
    }

    fun applyCompanionSystemPromptScript(sourceTitle: String, systemScript: String) {
        val cleanScript = systemScript.trim()
        if (cleanScript.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    customSystemPrompt = cleanScript,
                ),
            )
        }
        audioEngine.play(QazSoundEffect.COMPANION_CHIRP)
        postToast("Applied $sourceTitle AI LLM system script to QAZ Companion.")
    }

    fun sendCompanionPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        val state = _uiState.value
        val activeTab = state.terminalTabs.firstOrNull { it.sessionId == state.activeTabId }
        val activeTier = activeTab?.tier ?: IsolationTier.fromLevel(state.preferences.activeTierLevel)
        val userEntry = CompanionChatEntry(
            id = "usr_${UUID.randomUUID().toString().take(6)}",
            isFromQaz = false,
            text = prompt,
            timestampMs = System.currentTimeMillis(),
        )
        val withUser = (state.companionState.messages + userEntry).takeLast(80)
        _uiState.update {
            it.copy(
                companionState = it.companionState.copy(
                    messages = withUser,
                    isGeneratingReply = true,
                    runtimeState = ModelRuntimeState.GENERATING,
                    streamingPartialReply = "",
                    streamingElapsedMs = 0L,
                    streamingTokenCount = 0,
                    streamingTokensPerSec = null,
                )
            )
        }

        activeCompanionGenJob?.cancel()
        activeCompanionGenJob = viewModelScope.launch(Dispatchers.IO) {
            val outcome = QazCompanionCoordinator.evaluatePromptStreaming(
                context = appContext,
                prompt = prompt,
                currentState = _uiState.value.companionState,
                activeTier = activeTier,
                ptyCount = state.terminalTabs.size,
                mountedCount = state.volumeMounts.size,
                trackTitle = state.mediaState.currentTrack?.title,
                deviceSnapshot = state.deviceSnapshot,
                activeRouteName = state.currentRoute.title,
                recentTerminalTail = activeTab?.transcript?.takeLast(500),
                onStreamChunk = { chunk ->
                    _uiState.update { cur ->
                        cur.copy(
                            companionState = cur.companionState.copy(
                                streamingPartialReply = chunk.accumulatedText,
                                streamingElapsedMs = chunk.elapsedMs,
                                streamingTokenCount = chunk.generatedTokensEstimate,
                                streamingTokensPerSec = chunk.tokensPerSec,
                            )
                        )
                    }
                },
            )
            _uiState.update {
                it.copy(
                    companionState = outcome.nextCompanionState.copy(
                        isGeneratingReply = false,
                        streamingPartialReply = "",
                    )
                )
            }
            if (outcome.qazReplied) audioEngine.play(QazSoundEffect.COMPANION_CHIRP)
        }
    }

    fun selectMessengerChannel(channelId: String) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        _uiState.update { it.copy(messengerState = it.messengerState.copy(activeChannelId = channelId)) }
    }

    fun sendMessengerMessage(channelId: String, body: String, emoticonId: String?, snippet: String?) {
        val cleanBody = body.trim()
        if (cleanBody.isEmpty() && emoticonId == null) return
        val current = _uiState.value
        val (packId, packVersion) = if (emoticonId != null) {
            QazStickerPackEngine.packForSticker(current.stickerState.customPacks, emoticonId)
        } else {
            null to null
        }
        val updatedChannels = QazMessengerStore.appendMessage(
            channels = current.messengerState.channels,
            channelId = channelId,
            sender = "operator",
            body = cleanBody.ifEmpty { "Sent sticker" },
            isCompanion = false,
            isSelf = true,
            emoticonId = emoticonId,
            terminalSnippet = snippet?.trim()?.takeIf { it.isNotEmpty() },
            stickerPackId = packId,
            stickerPackVersion = packVersion,
        )
        val nextRecents = if (emoticonId != null) {
            (listOf(emoticonId) + current.stickerState.recentIds.filterNot { it == emoticonId }).take(24)
        } else {
            current.stickerState.recentIds
        }
        val nextStickerState = current.stickerState.copy(
            recentIds = nextRecents,
            unlockedMilestones = current.stickerState.unlockedMilestones + StickerMilestoneUnlock.FIRST_DISPATCH.id,
        )
        if (emoticonId == null || current.stickerState.stickerSoundsEnabled) {
            audioEngine.play(QazSoundEffect.MESSAGE_CHIME)
        }
        _uiState.update {
            it.copy(
                messengerState = it.messengerState.copy(channels = updatedChannels),
                stickerState = nextStickerState,
            )
        }

        if (channelId == "ch_companion" && cleanBody.isNotEmpty()) {
            val activeTab = current.terminalTabs.firstOrNull { it.sessionId == current.activeTabId }
            val activeTier = activeTab?.tier ?: IsolationTier.TIER_2_TERMINAL_SHELL
            val compState = current.companionState
            val trackTitle = current.mediaState.currentTrack?.title
            val ptyCount = current.terminalTabs.size
            val mountedCount = current.volumeMounts.size
            val snapshot = if (compState.includeSystemAwareness) current.deviceSnapshot else null
            viewModelScope.launch(Dispatchers.IO) {
                QazMessengerStore.save(appContext, updatedChannels)
                QazStickerPackEngine.saveState(appContext, nextStickerState)
                val jsonReply = LocalLlmBridge.evaluateImportedJsonReply(
                    context = appContext,
                    manifest = compState.loadedManifest,
                    prompt = cleanBody,
                    tierLabel = activeTier.shortTitle,
                    trackTitle = trackTitle ?: "SkullGems Idle",
                    ptyCount = ptyCount,
                    modelLabel = compState.loadedManifest?.modelDisplayName ?: compState.loadedManifest?.fileName ?: "Offline NPC",
                )
                val daemonReply = if (jsonReply == null && compState.localServerReachable == true) {
                    val sysCtx = if (compState.includeSystemAwareness) {
                        QazCompanionResponder.buildAwarenessSummary(
                            activeTier = activeTier,
                            manifest = compState.loadedManifest,
                            ptyCount = ptyCount,
                            mountedCount = mountedCount,
                            deviceSnapshot = snapshot,
                            activeRouteName = current.currentRoute.title,
                            recentTerminalTail = activeTab?.transcript?.takeLast(300),
                            customSystemPrompt = compState.customSystemPrompt,
                        )
                    } else null
                    LocalLlmBridge.queryLoopbackDriver(
                        serverUrl = compState.localServerUrl,
                        driverKind = compState.activeDriverKind,
                        prompt = cleanBody,
                        modelName = compState.loadedManifest?.modelDisplayName ?: compState.loadedManifest?.fileName,
                        systemContext = sysCtx,
                        config = compState.inferenceConfig,
                    ).getOrNull()?.replyText
                } else {
                    null
                }
                val (replyText, moodPair) = if (!daemonReply.isNullOrBlank()) {
                    daemonReply to (com.example.qaz.companion.CompanionMood.CODING to "emo_sparkle")
                } else {
                    QazCompanionResponder.reply(
                        prompt = cleanBody,
                        activeTier = activeTier,
                        manifest = compState.loadedManifest,
                        ptyCount = ptyCount,
                        mountedCount = mountedCount,
                        trackTitle = trackTitle,
                        customJsonReply = jsonReply,
                        deviceSnapshot = snapshot,
                    )
                }
                var persisted: List<com.example.qaz.messenger.MessengerChannel> = emptyList()
                _uiState.update { latest ->
                    val nextChannels = QazMessengerStore.appendMessage(
                        channels = latest.messengerState.channels,
                        channelId = channelId,
                        sender = "QAZ",
                        body = replyText,
                        isCompanion = true,
                        isSelf = false,
                        emoticonId = moodPair.second,
                    )
                    persisted = nextChannels
                    latest.copy(messengerState = latest.messengerState.copy(channels = nextChannels))
                }
                audioEngine.play(QazSoundEffect.COMPANION_CHIRP)
                if (persisted.isNotEmpty()) {
                    QazMessengerStore.save(appContext, persisted)
                }
            }
        } else {
            viewModelScope.launch(Dispatchers.IO) {
                QazMessengerStore.save(appContext, updatedChannels)
                QazStickerPackEngine.saveState(appContext, nextStickerState)
            }
        }
    }

    fun toggleMessengerReaction(channelId: String, messageId: String, emojiKey: String) {
        var persisted: List<com.example.qaz.messenger.MessengerChannel> = emptyList()
        var nextStickerState: QazStickerWorkspaceState? = null
        _uiState.update { state ->
            val next = QazMessengerStore.toggleReaction(
                channels = state.messengerState.channels,
                channelId = channelId,
                messageId = messageId,
                emojiKey = emojiKey,
            )
            val updatedStickers = state.stickerState.copy(
                unlockedMilestones = state.stickerState.unlockedMilestones + StickerMilestoneUnlock.REACTION_SPARK.id,
            )
            persisted = next
            nextStickerState = updatedStickers
            state.copy(
                messengerState = state.messengerState.copy(channels = next),
                stickerState = updatedStickers,
            )
        }
        playStickerSound(QazSoundEffect.COIN_TAP)
        if (persisted.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) {
                QazMessengerStore.save(appContext, persisted)
                nextStickerState?.let { QazStickerPackEngine.saveState(appContext, it) }
            }
        }
    }

    fun exportMessengerChannel(channelId: String) {
        val state = _uiState.value
        val channel = state.messengerState.channels.firstOrNull { it.id == channelId } ?: return
        val customPacks = state.stickerState.customPacks
        viewModelScope.launch(Dispatchers.IO) {
            QazMessengerStore.exportChannelMarkdown(
                context = appContext,
                channel = channel,
                stickerAltResolver = { id -> QazEmoticonCatalog.altTextFor(id, customPacks) },
            )
                .onSuccess { rel ->
                    audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                    refreshContainerDirectory()
                    postToast("Exported ${channel.name} to Tier 3 $rel")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Export failed: ${err.message}")
                }
        }
    }

    fun createMessengerChannel(name: String, topic: String) {
        val current = _uiState.value.messengerState.channels
        val (updated, created) = QazMessengerStore.createChannel(current, name, topic, isLinuxBridge = true)
        _uiState.update {
            it.copy(messengerState = it.messengerState.copy(channels = updated, activeChannelId = created.id))
        }
        audioEngine.play(QazSoundEffect.PKG_INSTALLED)
        viewModelScope.launch(Dispatchers.IO) {
            QazMessengerStore.save(appContext, updated)
        }
    }

    fun runMessengerSnippet(command: String) {
        sendTerminalCommand(command)
        navigateTo(DesktopRoute.TERMINAL)
    }

    // Phase 05: Animated Emoticons, Stickers, Reactions & Companion Expression Actions
    fun deriveCompanionSystemState(state: QazDesktopUiState = _uiState.value): CompanionSystemState {
        val power = state.deviceSnapshot.power
        return when {
            power.thermalState.severityRank >= 2 -> CompanionSystemState.THERMAL_WARM
            (power.batteryPercent != null && power.batteryPercent in 1..20) || power.batterySaverEnabled == true ->
                CompanionSystemState.BATTERY_LOW
            state.mediaState.isPlaying -> CompanionSystemState.MEDIA_PLAYING
            state.currentRoute == DesktopRoute.TERMINAL ||
                state.currentRoute == DesktopRoute.VIM_EDITOR ||
                state.currentRoute == DesktopRoute.PYTHON_CONTAINER -> CompanionSystemState.DEV_ACTIVE
            else -> CompanionSystemState.NOMINAL
        }
    }

    fun toggleChannelAnimatedStickers(channelId: String, enabled: Boolean) {
        var persisted: List<com.example.qaz.messenger.MessengerChannel> = emptyList()
        _uiState.update { state ->
            val next = QazMessengerStore.setChannelAnimatedStickers(state.messengerState.channels, channelId, enabled)
            persisted = next
            state.copy(messengerState = state.messengerState.copy(channels = next))
        }
        if (persisted.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) { QazMessengerStore.save(appContext, persisted) }
        }
    }

    fun toggleStickerSounds() {
        updateStickerState { it.copy(stickerSoundsEnabled = !it.stickerSoundsEnabled) }
        val enabled = _uiState.value.stickerState.stickerSoundsEnabled
        postToast(if (enabled) "Sticker & reaction sounds enabled" else "Sticker & reaction no-sound mode active")
    }

    fun playStickerSound(effect: QazSoundEffect?) {
        val state = _uiState.value
        if (effect == null) return
        if (!state.stickerState.stickerSoundsEnabled) return
        if (state.preferences.quietModeEnabled) return
        audioEngine.play(effect)
    }

    fun cycleStickerMaterialStyle() {
        val all = StickerMaterialStyle.entries
        updateStickerState { s ->
            val next = all[(all.indexOf(s.materialStyle) + 1) % all.size]
            s.copy(materialStyle = next)
        }
        postToast("Sticker finish: ${_uiState.value.stickerState.materialStyle.label}")
    }

    fun toggleFavoriteSticker(stickerId: String) {
        updateStickerState { s ->
            val next = if (stickerId in s.favoriteIds) s.favoriteIds.filterNot { it == stickerId }
            else (listOf(stickerId) + s.favoriteIds).take(48)
            s.copy(favoriteIds = next)
        }
    }

    fun cycleStickerSpeed(stickerId: String) {
        val all = StickerSpeedPreset.entries
        updateStickerState { s ->
            val cur = s.speedOverrides[stickerId] ?: StickerSpeedPreset.NORMAL
            val next = all[(all.indexOf(cur) + 1) % all.size]
            s.copy(speedOverrides = s.speedOverrides + (stickerId to next))
        }
    }

    fun cycleStickerIntensity(stickerId: String) {
        val all = StickerIntensityPreset.entries
        updateStickerState { s ->
            val cur = s.intensityOverrides[stickerId] ?: StickerIntensityPreset.STANDARD
            val next = all[(all.indexOf(cur) + 1) % all.size]
            s.copy(intensityOverrides = s.intensityOverrides + (stickerId to next))
        }
    }

    fun createCustomSticker(
        label: String,
        kaomoji: String,
        category: String,
        shape: CustomVectorShape,
        primaryHex: Long,
        secondaryHex: Long,
        enamelBgHex: Long,
        materialStyle: StickerMaterialStyle,
        speedPreset: StickerSpeedPreset,
        intensityPreset: StickerIntensityPreset,
    ) {
        var createdLabel = label
        updateStickerState { current ->
            val (nextState, created) = QazStickerPackEngine.addUserCreatedSticker(
                state = current,
                label = label,
                kaomoji = kaomoji,
                category = category,
                shape = shape,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                enamelBgHex = enamelBgHex,
                materialStyle = materialStyle,
                speedPreset = speedPreset,
                intensityPreset = intensityPreset,
            )
            createdLabel = created.label
            nextState
        }
        playStickerSound(QazSoundEffect.PKG_INSTALLED)
        postToast("Saved custom QAZ sticker '$createdLabel'")
    }

    fun importStickerPackJson(rawJson: String): Pair<Boolean, String> {
        val validation = QazStickerPackEngine.validateImportJson(rawJson)
        if (!validation.isValid || validation.manifest == null) {
            return false to validation.errors.joinToString(" ")
        }
        val manifest = validation.manifest
        updateStickerState { current ->
            val merged = current.customPacks.filterNot { it.packId == manifest.packId } + manifest
            current.copy(
                customPacks = merged,
                unlockedMilestones = current.unlockedMilestones + StickerMilestoneUnlock.PACK_ARTISAN.id,
            )
        }
        playStickerSound(QazSoundEffect.PKG_INSTALLED)
        val msg = "Imported '${manifest.label}' v${manifest.version} (${manifest.entries.size} stickers)."
        postToast(msg)
        return true to msg
    }

    fun deleteCustomStickerPack(packId: String) {
        updateStickerState { current -> QazStickerPackEngine.removeCustomPack(current, packId) }
        postToast("Removed custom pack '$packId' (chat history safely uses neutral fallback).")
    }

    fun resetStickersToBaseline24() {
        updateStickerState { QazStickerPackEngine.resetToOriginal24() }
        postToast("Restored original 24 QAZ sticker defaults.")
    }

    fun overrideCompanionMood(mood: CompanionMood?) {
        updateStickerState { it.copy(companionMoodOverride = mood) }
        if (mood == null) {
            postToast("Companion expression returned to transparent Auto mapping.")
        }
    }

    fun triggerCompanionExpression(mood: CompanionMood, stickerId: String) {
        updateStickerState { current ->
            current.copy(
                companionMoodOverride = mood,
                unlockedMilestones = current.unlockedMilestones + StickerMilestoneUnlock.COMPANION_SYNC.id,
            )
        }
        _uiState.update { state ->
            state.copy(companionState = state.companionState.copy(mood = mood))
        }
        val (emo, _) = QazEmoticonCatalog.resolveWithFallback(stickerId, _uiState.value.stickerState.customPacks)
        playStickerSound(emo.soundEffect)
    }

    private fun updateStickerState(transform: (QazStickerWorkspaceState) -> QazStickerWorkspaceState) {
        var persisted: QazStickerWorkspaceState? = null
        _uiState.update { state ->
            val next = transform(state.stickerState)
            persisted = next
            state.copy(stickerState = next)
        }
        persisted?.let { saved ->
            viewModelScope.launch(Dispatchers.IO) {
                QazStickerPackEngine.saveState(appContext, saved)
            }
        }
    }

    // Phase 5.1: Device HUD & Power Manager Actions
    fun setTelemetryForeground(active: Boolean) {
        telemetryRepository.setForegroundActive(active)
    }

    fun refreshTelemetryNow() {
        telemetryRepository.refreshNow()
    }

    fun setHudExpanded(expanded: Boolean) {
        _uiState.update { it.copy(hudExpanded = expanded) }
        if (expanded) telemetryRepository.refreshNow()
    }

    fun toggleHudExpanded() {
        setHudExpanded(!_uiState.value.hudExpanded)
    }

    fun setPowerProfile(profile: PowerProfile) {
        val policy = PowerPolicy.forProfile(profile)
        telemetryRepository.updatePolicySchedule(
            intervalMs = policy.telemetryIntervalMs,
            allowBackgroundTicker = policy.backgroundDiagnosticsEnabled,
        )
        mediaEngine.configurePowerPolicy(
            visualizerActive = policy.previewRefreshEnabled,
            frameDelayMs = policy.visualizerDelayMs,
        )
        _uiState.update { state ->
            val trimmedTabs = state.terminalTabs.map { tab ->
                if (tab.transcript.length > policy.terminalScrollbackChars) {
                    tab.copy(transcript = tab.transcript.takeLast(policy.terminalScrollbackChars))
                } else tab
            }
            val next = state.copy(
                powerPolicy = policy,
                terminalTabs = trimmedTabs,
            )
            next.copy(powerRecommendations = buildPowerRecommendations(next))
        }
        audioEngine.play(QazSoundEffect.POWER_PROFILE_CHANGE)
        postToast("Power profile: ${profile.displayName}")
        viewModelScope.launch {
            prefsRepo.setPowerProfile(profile.name)
        }
    }

    fun executePowerAction(actionId: PowerActionId) {
        when (actionId) {
            PowerActionId.SWITCH_EFFICIENCY -> setPowerProfile(PowerProfile.EFFICIENCY)
            PowerActionId.SWITCH_LOW_RESOURCE -> setPowerProfile(PowerProfile.LOW_RESOURCE)
            PowerActionId.TRIM_TERMINAL_BUFFERS -> applyTrimTerminalBuffers()
            PowerActionId.PAUSE_MEDIA_ENGINE -> applyPauseMediaVisualizer()
            PowerActionId.STOP_IDLE_X11 -> applyStopIdleX11Server()
        }
    }

    fun applyTrimTerminalBuffers() {
        val targetCap = _uiState.value.powerPolicy.terminalScrollbackChars.coerceAtMost(4_000)
        _uiState.update { state ->
            val trimmed = state.terminalTabs.map { tab ->
                tab.copy(transcript = tab.transcript.takeLast(targetCap))
            }
            val next = state.copy(terminalTabs = trimmed)
            next.copy(powerRecommendations = buildPowerRecommendations(next))
        }
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        telemetryRepository.refreshNow()
        postToast("Trimmed terminal scrollback buffers to ${targetCap / 1000}k chars")
    }

    fun applyPauseMediaVisualizer() {
        if (_uiState.value.mediaState.isPlaying) {
            mediaEngine.pause()
            postToast("Paused SkullGems v1.0 audio & visualizer")
        } else {
            postToast("SkullGems v1.0 player is already idle")
        }
        telemetryRepository.refreshNow()
    }

    fun applyStopIdleX11Server() {
        x11Server.stopLoopbackServer()
        audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
        telemetryRepository.refreshNow()
        postToast("Stopped local X11 loopback listener")
    }

    fun trimAppIdleCaches() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = PowerHistoryTracker.trimAppIdleCaches(appContext)
            telemetryRepository.refreshNow()
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            val kb = (freed + 1023L) / 1024L
            postToast("Cleared $kb KB from idle app caches")
        }
    }

    fun exportPowerDiagnostics() {
        val state = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            PowerHistoryTracker.exportDiagnosticsJson(
                context = appContext,
                snapshot = state.deviceSnapshot,
                powerPolicy = state.powerPolicy,
                activePtyCount = state.terminalTabs.size,
                historyCount = state.powerHistory.size,
            ).onSuccess { rel ->
                audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                refreshContainerDirectory()
                postToast("Exported diagnostics to Tier 4 $rel")
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Diagnostic export failed: ${err.message}")
            }
        }
    }

    fun openAndroidPowerSettings() {
        val pm = appContext.packageManager
        val batteryIntent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val fallbackIntent = Intent(Settings.ACTION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val chosen = when {
            batteryIntent.resolveActivity(pm) != null -> batteryIntent
            fallbackIntent.resolveActivity(pm) != null -> fallbackIntent
            else -> null
        }

        if (chosen == null) {
            postToast("Android Power Settings activity is unavailable on this device.")
            return
        }
        runCatching {
            appContext.startActivity(chosen)
            audioEngine.play(QazSoundEffect.WINDOW_OPEN)
        }.onFailure {
            postToast("Unable to launch Android Battery Settings.")
        }
    }

    // --- Phase 8 Files, Trash, Transfers, Bookmarks, Snapshots & App Library ---

    private val activeTransferCancelFlags = mutableMapOf<String, AtomicBoolean>()
    private var folderSizeCancelFlag: AtomicBoolean? = null

    fun toggleShowHiddenFiles() {
        _uiState.update {
            it.copy(filesState = it.filesState.copy(showHiddenFiles = !it.filesState.showHiddenFiles))
        }
    }

    fun setFileTypeFilter(filter: FileTypeFilter) {
        _uiState.update {
            it.copy(filesState = it.filesState.copy(fileTypeFilter = filter))
        }
    }

    fun setFileConflictPolicy(policy: FileConflictPolicy) {
        _uiState.update {
            it.copy(filesState = it.filesState.copy(conflictPolicy = policy))
        }
        postToast("Conflict policy: ${policy.label}")
    }

    fun toggleFileSelection(relativePath: String) {
        _uiState.update { state ->
            val current = state.filesState.selectedPaths
            val updated = if (relativePath in current) current - relativePath else current + relativePath
            state.copy(filesState = state.filesState.copy(selectedPaths = updated))
        }
    }

    fun clearFileSelection() {
        _uiState.update { it.copy(filesState = it.filesState.copy(selectedPaths = emptySet())) }
    }

    fun batchCopyOrMoveSelected(destTier: IsolationTier, move: Boolean) {
        val files = _uiState.value.filesState
        val selected = files.selectedPaths.toList()
        if (selected.isEmpty()) return
        val task = QazTransferTask(
            label = "${if (move) "Move" else "Copy"} ${selected.size} item(s) -> ${destTier.shortTitle}",
            sourceBoundary = files.activeTier.shortTitle,
            destBoundary = destTier.shortTitle,
            bytesTotal = selected.size.toLong(),
            bytesDone = 0L,
            status = TransferStatus.RUNNING,
            conflictPolicy = files.conflictPolicy,
            sourceTierLevel = files.activeTier.level,
            sourceRelPath = selected.joinToString("|"),
            destTierLevel = destTier.level,
            destRelPath = "",
        )
        _uiState.update {
            it.copy(filesState = it.filesState.copy(transferQueue = (listOf(task) + it.filesState.transferQueue).take(8)))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = QazFileOperationsEngine.batchCopyOrMove(
                context = appContext,
                sourceTier = files.activeTier,
                sourceRelPaths = selected,
                destTier = destTier,
                destRelDir = "",
                move = move,
                conflictPolicy = files.conflictPolicy,
            )
            res.onSuccess { undo ->
                audioEngine.play(QazSoundEffect.FOLDER_PAGE_FLIP)
                _uiState.update { st ->
                    st.copy(
                        filesState = st.filesState.copy(
                            selectedPaths = emptySet(),
                            lastBatchUndo = undo,
                            transferQueue = st.filesState.transferQueue.map {
                                if (it.id == task.id) it.copy(status = TransferStatus.DONE, bytesDone = it.bytesTotal) else it
                            },
                        )
                    )
                }
                refreshContainerDirectory()
                postToast("${undo.description} -> ${destTier.shortTitle}")
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                _uiState.update { st ->
                    st.copy(
                        filesState = st.filesState.copy(
                            transferQueue = st.filesState.transferQueue.map {
                                if (it.id == task.id) it.copy(status = TransferStatus.FAILED, error = err.message) else it
                            },
                        )
                    )
                }
                postToast(err.message ?: "Batch transfer failed")
            }
        }
    }

    fun batchTrashSelected() {
        val files = _uiState.value.filesState
        val selected = files.selectedPaths.toList()
        if (selected.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.batchTrash(appContext, files.activeTier, selected)
                .onSuccess { undo ->
                    audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
                    _uiState.update {
                        it.copy(filesState = it.filesState.copy(selectedPaths = emptySet(), lastBatchUndo = undo))
                    }
                    refreshContainerDirectory()
                    postToast("${undo.description} (14d retention)")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast(err.message ?: "Batch trash blocked")
                }
        }
    }

    fun batchRenameSelected(prefix: String) {
        val files = _uiState.value.filesState
        val selected = files.selectedPaths.toList()
        if (selected.isEmpty() || prefix.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.batchRenameWithPrefix(appContext, files.activeTier, selected, prefix)
                .onSuccess { undo ->
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    _uiState.update {
                        it.copy(filesState = it.filesState.copy(selectedPaths = emptySet(), lastBatchUndo = undo))
                    }
                    refreshContainerDirectory()
                    postToast(undo.description)
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast(err.message ?: "Batch rename failed")
                }
        }
    }

    fun undoLastBatchFileOperation() {
        val undo = _uiState.value.filesState.lastBatchUndo ?: return
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.undoBatchOperation(appContext, undo)
                .onSuccess { count ->
                    audioEngine.play(QazSoundEffect.WINDOW_OPEN)
                    _uiState.update { it.copy(filesState = it.filesState.copy(lastBatchUndo = null)) }
                    refreshContainerDirectory()
                    postToast("Undid ${undo.description} ($count restored)")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Undo failed: ${err.message}")
                }
        }
    }

    fun createArchiveFromSelected(archiveName: String) {
        val files = _uiState.value.filesState
        val selected = files.selectedPaths.toList()
        if (selected.isEmpty()) return
        if (files.activeTier.isReadMostly) {
            postToast("Cannot create archive in read-mostly ${files.activeTier.shortTitle}.")
            return
        }
        val cleanName = archiveName.trim().ifBlank { "qaz_bundle_${System.currentTimeMillis()}.zip" }
            .let { if (it.endsWith(".zip", ignoreCase = true)) it else "$it.zip" }
        val cancelFlag = AtomicBoolean(false)
        val task = QazTransferTask(
            label = "Archive $cleanName (${selected.size} items)",
            sourceBoundary = files.activeTier.shortTitle,
            destBoundary = "${files.activeTier.shortTitle}/$cleanName",
            bytesTotal = selected.size.toLong(),
            status = TransferStatus.RUNNING,
        )
        activeTransferCancelFlags[task.id] = cancelFlag
        _uiState.update {
            it.copy(filesState = it.filesState.copy(transferQueue = (listOf(task) + it.filesState.transferQueue).take(8)))
        }
        viewModelScope.launch(Dispatchers.IO) {
            val resolvedSources = selected.mapNotNull { rel ->
                val f = IsolationPolicyGuard.resolveSafePath(appContext, files.activeTier, rel).getOrNull()
                if (f != null && f.exists()) f to f.name else null
            }
            val targetRel = if (files.currentRelativePath.isBlank()) cleanName else "${files.currentRelativePath}/$cleanName"
            val destFile = IsolationPolicyGuard.resolveSafePath(appContext, files.activeTier, targetRel).getOrNull()
            if (destFile == null) {
                activeTransferCancelFlags.remove(task.id)
                postToast("Blocked unsafe archive path.")
                return@launch
            }
            QazFileOperationsEngine.createZipArchive(resolvedSources, destFile, cancelFlag)
                .onSuccess { zip ->
                    activeTransferCancelFlags.remove(task.id)
                    QazFileOperationsEngine.recordOperationHistory(
                        appContext,
                        FileOperationHistoryEntry(
                            operation = "ARCHIVE_CREATE",
                            summary = "Created ${zip.name} (${resolvedSources.size} items)",
                            sourceBoundary = files.activeTier.shortTitle,
                            destBoundary = "${files.activeTier.shortTitle}/$targetRel",
                        ),
                    )
                    _uiState.update { st ->
                        st.copy(
                            filesState = st.filesState.copy(
                                selectedPaths = emptySet(),
                                transferQueue = st.filesState.transferQueue.map {
                                    if (it.id == task.id) it.copy(status = TransferStatus.DONE, bytesDone = it.bytesTotal) else it
                                },
                            )
                        )
                    }
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    refreshContainerDirectory()
                    postToast("Created archive ${zip.name}")
                }
                .onFailure { err ->
                    activeTransferCancelFlags.remove(task.id)
                    val cancelled = cancelFlag.get()
                    _uiState.update { st ->
                        st.copy(
                            filesState = st.filesState.copy(
                                transferQueue = st.filesState.transferQueue.map {
                                    if (it.id == task.id) it.copy(
                                        status = if (cancelled) TransferStatus.CANCELLED else TransferStatus.FAILED,
                                        error = err.message,
                                    ) else it
                                },
                            )
                        )
                    }
                    postToast(err.message ?: "Archive creation failed")
                }
        }
    }

    fun extractContainerArchive(entry: FileEntry) {
        val files = _uiState.value.filesState
        if (files.activeTier.isReadMostly) {
            postToast("Cannot extract archive in read-mostly ${files.activeTier.shortTitle}.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val zipFile = IsolationPolicyGuard.resolveSafePath(appContext, files.activeTier, entry.pathOrUri).getOrNull()
                ?: return@launch
            val advisory = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
                operation = HeavyOperationKind.ARCHIVE_EXTRACTION,
                requiredBytes = (zipFile.length() * 3L).coerceAtLeast(16L * 1024L * 1024L),
                snapshot = _uiState.value.deviceSnapshot,
            )
            _uiState.update { it.copy(lastPreloadAdvisory = advisory) }
            if (advisory.requiresWarning) {
                postToast(advisory.summary)
            }
            val destFolderName = entry.name.removeSuffix(".zip").ifBlank { "extracted" } + "_extracted"
            val destRel = if (files.currentRelativePath.isBlank()) destFolderName else "${files.currentRelativePath}/$destFolderName"
            val destDir = IsolationPolicyGuard.resolveSafePath(appContext, files.activeTier, destRel).getOrNull()
                ?: return@launch
            QazFileOperationsEngine.extractZipArchiveSafe(zipFile, destDir, files.conflictPolicy)
                .onSuccess { count ->
                    QazFileOperationsEngine.recordOperationHistory(
                        appContext,
                        FileOperationHistoryEntry(
                            operation = "ARCHIVE_EXTRACT",
                            summary = "Extracted $count file(s) from ${entry.name}",
                            sourceBoundary = "${files.activeTier.shortTitle}/${entry.pathOrUri}",
                            destBoundary = "${files.activeTier.shortTitle}/$destRel",
                        ),
                    )
                    audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                    refreshContainerDirectory()
                    postToast("Extracted $count file(s) to $destFolderName")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Archive blocked: ${err.message}")
                }
        }
    }

    fun cancelTransferTask(taskId: String) {
        activeTransferCancelFlags[taskId]?.set(true)
        _uiState.update { st ->
            st.copy(
                filesState = st.filesState.copy(
                    transferQueue = st.filesState.transferQueue.map {
                        if (it.id == taskId && (it.status == TransferStatus.RUNNING || it.status == TransferStatus.QUEUED)) {
                            it.copy(status = TransferStatus.CANCELLED, error = "Cancelled by operator")
                        } else it
                    }
                )
            )
        }
    }

    fun retryTransferTask(taskId: String) {
        val task = _uiState.value.filesState.transferQueue.firstOrNull { it.id == taskId } ?: return
        val srcLevel = task.sourceTierLevel ?: return
        val dstLevel = task.destTierLevel ?: return
        val paths = task.sourceRelPath?.split("|")?.filter { it.isNotBlank() }.orEmpty()
        if (paths.isEmpty()) return
        val isMove = task.label.startsWith("Move")
        _uiState.update { st ->
            st.copy(
                filesState = st.filesState.copy(
                    activeTier = IsolationTier.fromLevel(srcLevel),
                    selectedPaths = paths.toSet(),
                    transferQueue = st.filesState.transferQueue.filterNot { it.id == taskId },
                )
            )
        }
        batchCopyOrMoveSelected(IsolationTier.fromLevel(dstLevel), move = isMove)
    }

    fun inspectFileChecksum(entry: FileEntry) {
        val tier = _uiState.value.filesState.activeTier
        viewModelScope.launch(Dispatchers.IO) {
            val file = IsolationPolicyGuard.resolveSafePath(appContext, tier, entry.pathOrUri).getOrNull() ?: return@launch
            if (!file.isFile) return@launch
            val shaResult = runCatching {
                java.io.FileInputStream(file).use { fis ->
                    QazFileOperationsEngine.computeStreamingSha256(fis).getOrThrow()
                }
            }
            shaResult.onSuccess { sha ->
                _uiState.update {
                    it.copy(
                        filesState = it.filesState.copy(
                            previewTitle = "SHA-256 · ${entry.name}",
                            previewBody = buildString {
                                appendLine("Streaming SHA-256 Verification (32 KB Chunked)")
                                appendLine("File: ${entry.name}")
                                appendLine("Boundary: ${tier.shortTitle}/${entry.pathOrUri}")
                                appendLine("Size: ${QazFileOperationsEngine.formatBytes(file.length())}")
                                appendLine("SHA-256:")
                                appendLine(sha)
                            }.trimEnd(),
                            previewKind = FilePreviewKind.TEXT,
                            previewTargetRelPath = entry.pathOrUri,
                        )
                    )
                }
            }.onFailure { err ->
                postToast("Checksum failed: ${err.message}")
            }
        }
    }

    fun calculateCurrentFolderSize() {
        val files = _uiState.value.filesState
        folderSizeCancelFlag?.set(true)
        val flag = AtomicBoolean(false)
        folderSizeCancelFlag = flag
        _uiState.update { it.copy(filesState = it.filesState.copy(folderSizeSummary = "Calculating…")) }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = IsolationPolicyGuard.resolveSafePath(appContext, files.activeTier, files.currentRelativePath).getOrNull()
                ?: return@launch
            QazFileOperationsEngine.calculateDirectorySizeCancellable(dir, flag)
                .onSuccess { (bytes, count) ->
                    _uiState.update {
                        it.copy(
                            filesState = it.filesState.copy(
                                folderSizeSummary = "${QazFileOperationsEngine.formatBytes(bytes)} across $count item(s)",
                            )
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(filesState = it.filesState.copy(folderSizeSummary = "Cancelled")) }
                }
        }
    }

    fun cancelFolderSizeCalculation() {
        folderSizeCancelFlag?.set(true)
    }

    fun addCurrentLocationBookmark() {
        val files = _uiState.value.filesState
        val label = if (files.currentRelativePath.isBlank()) {
            "${files.activeTier.shortTitle} Root"
        } else {
            "${files.activeTier.shortTitle}/${files.currentRelativePath.substringAfterLast('/')}"
        }
        viewModelScope.launch(Dispatchers.IO) {
            val updated = QazFileOperationsEngine.saveBookmark(
                appContext,
                QazFileBookmark(
                    label = label,
                    isSaf = false,
                    tierLevel = files.activeTier.level,
                    pathOrUri = files.currentRelativePath,
                ),
            )
            _uiState.update { it.copy(filesState = it.filesState.copy(bookmarks = updated)) }
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Bookmarked $label")
        }
    }

    fun openBookmark(bookmark: QazFileBookmark) {
        if (bookmark.isSaf) {
            selectSafMount(bookmark.pathOrUri)
        } else {
            val tier = IsolationTier.fromLevel(bookmark.tierLevel)
            _uiState.update {
                it.copy(filesState = it.filesState.copy(activeTier = tier, currentRelativePath = bookmark.pathOrUri))
            }
            refreshContainerDirectory()
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = QazFileOperationsEngine.removeBookmark(appContext, bookmarkId)
            _uiState.update { it.copy(filesState = it.filesState.copy(bookmarks = updated)) }
        }
    }

    fun restoreTrashItem(trashId: String) {
        val policy = _uiState.value.filesState.conflictPolicy
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.restoreFromTrash(appContext, trashId, policy)
                .onSuccess { restoredName ->
                    audioEngine.play(QazSoundEffect.WINDOW_OPEN)
                    refreshContainerDirectory()
                    postToast("Restored $restoredName from Trash")
                }
                .onFailure { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Restore failed: ${err.message}")
                }
        }
    }

    fun emptyFileTrash() {
        viewModelScope.launch(Dispatchers.IO) {
            val removed = QazFileOperationsEngine.emptyTrash(appContext)
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            refreshContainerDirectory()
            postToast("Emptied $removed item(s) from Trash")
        }
    }

    fun clearFileOperationHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            QazFileOperationsEngine.clearOperationHistory(appContext)
            refreshContainerDirectory()
            postToast("Cleared file operation history")
        }
    }

    fun openTerminalAtCurrentFilesDirectory() {
        val files = _uiState.value.filesState
        val targetTier = files.activeTier
        val targetRel = files.currentRelativePath
        switchActiveTabTier(targetTier, lockManualChoice = true)
        if (targetRel.isNotBlank()) {
            sendTerminalCommand("cd $targetRel && pwd")
        } else {
            sendTerminalCommand("pwd")
        }
        navigateTo(DesktopRoute.TERMINAL)
        postToast("Terminal opened at ${targetTier.shortTitle}/${targetRel}")
    }

    fun createWorkspaceSnapshotBackup() {
        val prefs = _uiState.value.preferences
        viewModelScope.launch(Dispatchers.IO) {
            QazWorkspaceSnapshotAndMirrorEngine.createWorkspaceSnapshot(
                context = appContext,
                db = db,
                prefs = prefs,
                includeWorkspaceFiles = true,
            ).onSuccess { zip ->
                audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                refreshContainerDirectory()
                postToast("Saved workspace snapshot: ${zip.name}")
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Snapshot backup failed: ${err.message}")
            }
        }
    }

    fun previewWorkspaceSnapshot(snapshotFileName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val backupsDir = java.io.File(QazTerminalHome.tierDir(appContext, IsolationTier.TIER_4_PYTHON_STORAGE), "backups")
            val zipFile = java.io.File(backupsDir, snapshotFileName)
            val preview = QazWorkspaceSnapshotAndMirrorEngine.preflightWorkspaceSnapshot(zipFile)
            _uiState.update {
                it.copy(
                    filesState = it.filesState.copy(
                        snapshotPreview = preview,
                        snapshotPreviewFilePath = zipFile.absolutePath,
                    )
                )
            }
        }
    }

    fun dismissSnapshotPreview() {
        _uiState.update {
            it.copy(filesState = it.filesState.copy(snapshotPreview = null, snapshotPreviewFilePath = null))
        }
    }

    fun applyWorkspaceSnapshotRestore(overwriteExistingFiles: Boolean) {
        val path = _uiState.value.filesState.snapshotPreviewFilePath ?: return
        val zipFile = java.io.File(path)
        val advisory = QazAdaptivePerformanceEngine.evaluatePreloadAdvisory(
            operation = HeavyOperationKind.SNAPSHOT_RESTORE,
            requiredBytes = (zipFile.length() * 2L).coerceAtLeast(16L * 1024L * 1024L),
            snapshot = _uiState.value.deviceSnapshot,
        )
        _uiState.update { it.copy(lastPreloadAdvisory = advisory) }
        if (advisory.requiresWarning) {
            postToast(advisory.summary)
        }
        viewModelScope.launch(Dispatchers.IO) {
            QazWorkspaceSnapshotAndMirrorEngine.restoreWorkspaceSnapshot(
                context = appContext,
                db = db,
                prefsRepo = prefsRepo,
                zipFile = zipFile,
                overwriteExistingFiles = overwriteExistingFiles,
            ).onSuccess { summary ->
                audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                _uiState.update {
                    it.copy(filesState = it.filesState.copy(snapshotPreview = null, snapshotPreviewFilePath = null))
                }
                refreshContainerDirectory()
                postToast("Restored ${summary.appsRestored} apps, ${summary.foldersRestored} folders, ${summary.workspaceFilesRestored} files")
            }.onFailure { err ->
                audioEngine.play(QazSoundEffect.ERROR_BLIP)
                postToast("Restore blocked: ${err.message}")
            }
        }
    }

    // Phase 09: Performance, Power, Telemetry, Accessibility & Device Adaptation Actions (401-450)

    fun setAdaptiveRenderPreset(preset: AdaptiveRenderPreset) {
        audioEngine.play(QazSoundEffect.POWER_PROFILE_CHANGE)
        viewModelScope.launch { prefsRepo.setAdaptiveRenderPreset(preset.name) }
        postToast("Render preset: ${preset.displayName} (reversible · layout unchanged)")
    }

    fun setReduceTransparency(enabled: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setReduceTransparency(enabled) }
        postToast(if (enabled) "Reduce transparency enabled for higher legibility" else "Standard translucent glass restored")
    }

    fun setOneHandedMode(enabled: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setOneHandedMode(enabled) }
        postToast(if (enabled) "One-handed bottom-reach layout enabled" else "Standard layout alignment restored")
    }

    fun setTerminalLineSpacingExtraSp(extraSp: Int) {
        viewModelScope.launch { prefsRepo.setTerminalLineSpacingExtraSp(extraSp) }
    }

    fun setTerminalHighContrast(enabled: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setTerminalHighContrast(enabled) }
    }

    fun setReduceBackgroundTerminalPolling(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReduceBackgroundTerminalPolling(enabled) }
        telemetryRepository.setTerminalBackgroundPollingPolicy(
            terminalInBackground = _uiState.value.currentRoute != DesktopRoute.TERMINAL,
            reducePolling = enabled,
        )
        postToast(if (enabled) "Background terminal telemetry polling reduced" else "Standard terminal telemetry polling")
    }

    fun setColorBlindSafeBadges(enabled: Boolean) {
        audioEngine.play(QazSoundEffect.COIN_TAP)
        viewModelScope.launch { prefsRepo.setColorBlindSafeBadges(enabled) }
    }

    fun setTelemetryIdleMode(idle: Boolean) {
        telemetryRepository.setIdleTelemetryMode(idle)
    }

    fun updateViewportMetricsDp(widthDp: Int, heightDp: Int) {
        if (lastViewportWidthDp == widthDp && lastViewportHeightDp == heightDp) return
        lastViewportWidthDp = widthDp
        lastViewportHeightDp = heightDp
        val st = _uiState.value
        val cap = QazAdaptivePerformanceEngine.evaluateCapabilities(
            snapshot = st.deviceSnapshot,
            requestedPreset = AdaptiveRenderPreset.fromNameOrDefault(st.preferences.adaptiveRenderPreset),
            powerProfile = PowerProfile.fromName(st.preferences.powerProfile),
            reduceTransparency = st.preferences.reduceTransparency,
            thermalCallbackActive = telemetryRepository.isThermalCallbackActive,
            thermalOverrideEnabled = st.companionState.thermalThrottleOverride,
            viewportWidthDp = widthDp,
            viewportHeightDp = heightDp,
        )
        _uiState.update { it.copy(deviceCapability = cap) }
    }

    fun copyRedactedLocalStatusSummary(): String {
        val st = _uiState.value
        val summary = QazAdaptivePerformanceEngine.formatRedactedLocalStatusSummary(
            snapshot = st.deviceSnapshot,
            capability = st.deviceCapability,
            workload = st.liveWorkload,
            powerPolicy = st.powerPolicy,
            frameStats = st.frameTelemetry,
        )
        runCatching {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("QAZ Local Status Summary (Redacted)", summary))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Copied redacted status summary (no private paths)")
        return summary
    }

    fun toggleAppHidden(appId: String) {
        val current = _uiState.value.preferences.hiddenAppIdsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val nowHidden = if (appId in current) {
            current.remove(appId)
            false
        } else {
            current.add(appId)
            true
        }
        viewModelScope.launch {
            prefsRepo.setHiddenAppIdsCsv(current.joinToString(","))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast(if (nowHidden) "Hidden from App Library default view" else "Unhidden in App Library")
    }

    // Phase 10: Security, Privacy, Offline-Only Mode, Encrypted Backup & Local AI Data Controls (451-500)

    fun refreshSecurityAuditTrail() {
        viewModelScope.launch(Dispatchers.IO) {
            val entries = QazSecurityAuditLog.load(appContext)
            _uiState.update { it.copy(securityAuditEntries = entries) }
        }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setOfflineOnlyMode(enabled)
            val entries = QazSecurityAuditLog.record(
                context = appContext,
                category = QazSecurityAuditCategory.OFFLINE_MODE,
                outcome = if (enabled) "STRICT_ON" else "LOCAL_FIRST",
                detail = if (enabled) {
                    "Strict Offline-Only Mode enabled (outbound non-loopback terminal network diagnostics blocked; any active wireless release locked)"
                } else {
                    "Strict Offline-Only Mode disabled (Local-First mode restored)"
                },
            )
            _uiState.update { cur ->
                cur.copy(
                    securityAuditEntries = entries,
                    wirelessDebugAuth = if (enabled) {
                        com.example.qaz.core.WirelessDebugAuthorization()
                    } else {
                        cur.wirelessDebugAuth
                    },
                )
            }
            audioEngine.play(QazSoundEffect.POWER_PROFILE_CHANGE)
            postToast(if (enabled) "Strict Offline-Only Mode enabled (wireless release locked)" else "Local-First Mode restored")
        }
    }

    fun authorizeWirelessRemoteDebug(
        wifiDebug: Boolean,
        bluetoothDebug: Boolean,
        remoteTerminal: Boolean,
    ) {
        if (!wifiDebug && !bluetoothDebug && !remoteTerminal) {
            revokeWirelessRemoteDebug()
            return
        }
        val sessionId = "rel_${UUID.randomUUID().toString().take(8)}"
        val auth = com.example.qaz.core.WirelessDebugAuthorization(
            authorized = true,
            wifiDebugEnabled = wifiDebug,
            bluetoothDebugEnabled = bluetoothDebug,
            remoteTerminalEnabled = remoteTerminal,
            authorizedAtMs = System.currentTimeMillis(),
            sessionId = sessionId,
        )
        viewModelScope.launch(Dispatchers.IO) {
            val entries = QazSecurityAuditLog.record(
                context = appContext,
                category = QazSecurityAuditCategory.WIRELESS_DEBUG_AUTH,
                outcome = "AUTHORIZED",
                detail = "In-app release authorized (${auth.statusBadgeLabel()}, session=$sessionId). Tier isolation & .so/.dex/.jar blocking remain active.",
            )
            _uiState.update {
                it.copy(
                    wirelessDebugAuth = auth,
                    securityAuditEntries = entries,
                )
            }
            audioEngine.play(QazSoundEffect.POWER_PROFILE_CHANGE)
            postToast("Authorized ${auth.statusBadgeLabel()} for this session")
        }
    }

    fun revokeWirelessRemoteDebug() {
        viewModelScope.launch(Dispatchers.IO) {
            val entries = QazSecurityAuditLog.record(
                context = appContext,
                category = QazSecurityAuditCategory.WIRELESS_DEBUG_AUTH,
                outcome = "REVOKED",
                detail = "Wireless, Bluetooth & Remote Terminal Debug Release revoked; locked to default hardened posture.",
            )
            _uiState.update {
                it.copy(
                    wirelessDebugAuth = com.example.qaz.core.WirelessDebugAuthorization(),
                    securityAuditEntries = entries,
                )
            }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Wireless & Remote Debug Release locked (default posture restored)")
        }
    }

    fun openWirelessSystemSettings(target: String) {
        val action = when (target.uppercase()) {
            "WIFI" -> android.provider.Settings.ACTION_WIFI_SETTINGS
            "BLUETOOTH" -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
            "DEV_WIRELESS" -> android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            else -> android.provider.Settings.ACTION_WIRELESS_SETTINGS
        }
        runCatching {
            val intent = android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }.onFailure {
            postToast("Unable to open Android system settings for $target on this device")
        }
    }

    fun deleteSelectedOfflineModel() {
        val currentCompanion = _uiState.value.companionState
        viewModelScope.launch(Dispatchers.IO) {
            val nextCompanion = QazCompanionCoordinator.deleteSelectedModel(appContext, currentCompanion)
            val entries = QazSecurityAuditLog.load(appContext)
            _uiState.update {
                it.copy(
                    companionState = nextCompanion,
                    securityAuditEntries = entries,
                )
            }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast(nextCompanion.statusBanner)
        }
    }

    fun deleteAllLocalAiData() {
        val currentCompanion = _uiState.value.companionState
        viewModelScope.launch(Dispatchers.IO) {
            val nextCompanion = QazCompanionCoordinator.deleteAllLocalAiData(appContext, currentCompanion)
            val entries = QazSecurityAuditLog.load(appContext)
            _uiState.update {
                it.copy(
                    companionState = nextCompanion,
                    securityAuditEntries = entries,
                )
            }
            audioEngine.play(QazSoundEffect.WINDOW_CLOSE)
            postToast("Deleted all local AI models, weights, chat history & memory")
        }
    }

    fun exportEncryptedWorkspaceBackup(passphrase: String) {
        val prefs = _uiState.value.preferences
        viewModelScope.launch(Dispatchers.IO) {
            val snapResult = QazWorkspaceSnapshotAndMirrorEngine.createWorkspaceSnapshot(
                context = appContext,
                db = db,
                prefs = prefs,
                includeWorkspaceFiles = true,
            )
            snapResult.fold(
                onSuccess = { tempZip ->
                    val encResult = runCatching {
                        val plainBytes = tempZip.readBytes()
                        val cipherBytes = QazEncryptedBackupEngine.encrypt(plainBytes, passphrase).getOrThrow()
                        val outFile = File(tempZip.parentFile, "${tempZip.nameWithoutExtension}.qazbk1")
                        outFile.writeBytes(cipherBytes)
                        tempZip.delete()
                        outFile
                    }
                    encResult.onSuccess { outFile ->
                        val entries = QazSecurityAuditLog.record(
                            context = appContext,
                            category = QazSecurityAuditCategory.BACKUP_CRYPTO,
                            outcome = "ENCRYPTED",
                            detail = "Saved AES-256-GCM encrypted workspace backup ${outFile.name} (${outFile.length()} B)",
                        )
                        _uiState.update { it.copy(securityAuditEntries = entries) }
                        refreshContainerDirectory()
                        audioEngine.play(QazSoundEffect.PKG_INSTALLED)
                        postToast("Saved encrypted backup: Tier 4/backups/${outFile.name}")
                    }.onFailure { err ->
                        tempZip.delete()
                        audioEngine.play(QazSoundEffect.ERROR_BLIP)
                        postToast("Encrypted backup failed: ${err.message}")
                    }
                },
                onFailure = { err ->
                    audioEngine.play(QazSoundEffect.ERROR_BLIP)
                    postToast("Encrypted backup failed: ${err.message}")
                },
            )
        }
    }

    fun clearSecurityAuditTrail() {
        viewModelScope.launch(Dispatchers.IO) {
            QazSecurityAuditLog.clear(appContext)
            _uiState.update { it.copy(securityAuditEntries = emptyList()) }
            audioEngine.play(QazSoundEffect.COIN_TAP)
            postToast("Cleared local security audit trail")
        }
    }

    // Addendum Phase 7: QAZ Desktop Mode Presets, Independent Icon Packs, Left Rail & Mascot Physics (120-143)
    fun setDesktopLayoutPreset(preset: com.example.qaz.model.QazDesktopLayoutPreset) {
        viewModelScope.launch {
            prefsRepo.setDesktopLayoutPreset(preset.name)
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Desktop layout preset: ${preset.title}")
    }

    fun setQazIconPackId(pack: com.example.qaz.model.QazIconPackId) {
        viewModelScope.launch {
            prefsRepo.setQazIconPackId(pack.packId)
            val legacyStyle = when (pack) {
                com.example.qaz.model.QazIconPackId.RESCUE_UTILITY -> IconPackStyle.CLASSIC.name
                else -> IconPackStyle.VITA_HOLO.name
            }
            prefsRepo.setIconPackStyle(legacyStyle)
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
        postToast("Icon pack: ${pack.title}")
    }

    fun updateDesktopRailConfig(config: com.example.qaz.model.QazDesktopRailConfig) {
        val json = config.toJsonString()
        viewModelScope.launch {
            prefsRepo.setDesktopRailConfigJson(json)
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun setMascotWallDamping(damping: Float) {
        viewModelScope.launch {
            prefsRepo.setMascotWallDamping(damping.coerceIn(0.35f, 0.92f))
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun selectAiTaskerFeature(feature: com.example.qaz.companion.QazAiTaskerFeatureId) {
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    activeTaskerFeature = feature,
                    taskerAutoExpandFoundry = true,
                    statusBanner = "QAZ AI Tasker · ${feature.title} (${feature.externalCollaboratorModels.first()})",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun selectAiTaskerFolder(folder: com.example.qaz.companion.QazAiTaskerFolderId?) {
        _uiState.update { state ->
            val currentFeature = state.companionState.activeTaskerFeature
            val nextFeature = if (folder != null && currentFeature.taskerFolder != folder) {
                com.example.qaz.companion.QazAiTaskerEngine.featuresForFolder(folder).firstOrNull() ?: currentFeature
            } else {
                currentFeature
            }
            state.copy(
                companionState = state.companionState.copy(
                    activeTaskerFolder = folder,
                    activeTaskerFeature = nextFeature,
                    taskerAutoExpandFoundry = true,
                )
            )
        }
        audioEngine.play(QazSoundEffect.COIN_TAP)
    }

    fun runAiTaskerCollaboration(
        feature: com.example.qaz.companion.QazAiTaskerFeatureId,
        selectedExternalModel: String,
        userRequest: String,
        requirements: String,
        promptRules: String,
    ) {
        val result = com.example.qaz.companion.QazAiTaskerEngine.executeCollaboration(
            feature = feature,
            selectedExternalModel = selectedExternalModel,
            userRequest = userRequest,
            requirements = requirements,
            promptRules = promptRules,
        )
        _uiState.update { state ->
            state.copy(
                companionState = state.companionState.copy(
                    activeTaskerFeature = feature,
                    lastTaskerResult = result,
                    taskerAutoExpandFoundry = true,
                    statusBanner = "QAZ Collaborated with ${result.externalCollaboratorModel} on ${feature.title}",
                )
            )
        }
        audioEngine.play(QazSoundEffect.COMPANION_CHIRP)
        postToast("QAZ + ${result.externalCollaboratorModel}: ${feature.title} synthesized")
    }

    private fun buildPowerRecommendations(state: QazDesktopUiState) = PowerAdvisor.buildRecommendations(
        snapshot = state.deviceSnapshot,
        policy = state.powerPolicy,
        activePtyCount = state.terminalTabs.size,
        openFloatingWindowCount = state.floatingWindows.count { !it.isMinimized },
        isMediaPlaying = state.mediaState.isPlaying,
        isX11Running = state.x11State.serverRunning,
        x11WindowCount = state.x11State.activeWindows.size,
        totalTranscriptChars = state.terminalTabs.sumOf { it.transcript.length },
    )

    override fun onCleared() {
        telemetryRepository.close()
        pendingPersistJobs.values.forEach { it.cancel() }
        pendingPersistJobs.clear()
        val snapshot = _uiState.value
        val now = System.currentTimeMillis()
        val entities = snapshot.terminalTabs.map { tab ->
            TerminalSessionEntity(
                sessionId = tab.sessionId,
                title = tab.title,
                tierLevel = tab.tier.level,
                workingDirectory = tab.workingDirectory,
                transcriptTail = tab.transcript.takeLast(2500),
                commandHistory = tab.history.joinToString("\n"),
                isActive = tab.sessionId == snapshot.activeTabId,
                lastUpdatedMs = now,
            )
        }
        if (entities.isNotEmpty()) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                withContext(NonCancellable) {
                    runCatching {
                        db.terminalSessionDao().upsertAll(entities)
                        if (snapshot.activeTabId.isNotBlank()) {
                            db.terminalSessionDao().setActiveSession(snapshot.activeTabId)
                        }
                    }
                }
            }
        }
        liveSessions.values.forEach { runCatching { it.close() } }
        liveSessions.clear()
        streamFilters.clear()
        runCatching { x11Server.shutdown() }
        runCatching { mediaEngine.shutdown() }
        runCatching { audioEngine.shutdown() }
        runCatching { QazHybridStorageEngine.shutdownAll() }
        super.onCleared()
    }
}
