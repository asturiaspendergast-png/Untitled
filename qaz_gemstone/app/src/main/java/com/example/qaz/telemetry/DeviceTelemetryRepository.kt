package com.example.qaz.telemetry

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TelemetryRuntimeInputs(
    val activePtyCount: Int = 0,
    val x11State: X11ServerState = X11ServerState(),
    val volumeMounts: List<VolumeMountEntity> = emptyList(),
    val qazVersionName: String = "5.0",
    val localLlmPort: Int = 11434,
    val terminalTabsByTier: Map<IsolationTier, Int> = emptyMap(),
    val focusedTier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
)

class DeviceTelemetryRepository(
    private val context: Context,
    private val db: QazDatabase?,
    private val inputsSupplier: () -> TelemetryRuntimeInputs,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val cpuSampler = AndroidDeviceProbe.CpuDeltaSampler()

    private val _snapshot = MutableStateFlow(DeviceSnapshot())
    val snapshot: StateFlow<DeviceSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var foregroundActive: Boolean = false

    @Volatile
    private var pollingIntervalMs: Long = 12_000L

    @Volatile
    private var backgroundDiagnosticsEnabled: Boolean = false

    @Volatile
    private var idleModeEnabled: Boolean = false

    @Volatile
    private var terminalBackgrounded: Boolean = false

    @Volatile
    private var reduceBackgroundTerminalPolling: Boolean = true

    @Volatile
    private var receiversRegistered: Boolean = false

    @Volatile
    var isThermalCallbackActive: Boolean = false
        private set

    @Volatile
    private var lastProbeError: String? = null

    private var tickerJob: Job? = null

    private var thermalStatusListener: Any? = null

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshNow()
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshNow()
        override fun onDisplayRemoved(displayId: Int) = refreshNow()
        override fun onDisplayChanged(displayId: Int) = refreshNow()
    }

    /**
     * Effective polling interval accounting for idle mode and backgrounded terminal throttling
     * (Roadmap 424, 425).
     */
    fun effectivePollingIntervalMs(): Long {
        var interval = pollingIntervalMs
        if (idleModeEnabled) {
            interval = (interval * 2.5).toLong()
        }
        if (terminalBackgrounded && reduceBackgroundTerminalPolling) {
            interval = (interval * 2.0).toLong()
        }
        return interval.coerceIn(3_000L, 180_000L)
    }

    fun setIdleTelemetryMode(idle: Boolean) {
        if (idleModeEnabled == idle) return
        idleModeEnabled = idle
        if (foregroundActive || backgroundDiagnosticsEnabled) {
            restartTickerIfNeeded()
        }
    }

    fun setTerminalBackgroundPollingPolicy(terminalInBackground: Boolean, reducePolling: Boolean) {
        val changed = terminalBackgrounded != terminalInBackground ||
            reduceBackgroundTerminalPolling != reducePolling
        terminalBackgrounded = terminalInBackground
        reduceBackgroundTerminalPolling = reducePolling
        if (changed && (foregroundActive || backgroundDiagnosticsEnabled)) {
            restartTickerIfNeeded()
        }
    }

    fun setForegroundActive(active: Boolean) {
        if (foregroundActive == active) return
        foregroundActive = active
        if (active) {
            registerEventListeners()
            refreshNow()
            restartTickerIfNeeded()
        } else {
            unregisterEventListeners()
            if (!backgroundDiagnosticsEnabled) {
                tickerJob?.cancel()
                tickerJob = null
            } else {
                restartTickerIfNeeded()
            }
        }
    }

    fun updatePolicySchedule(intervalMs: Long, allowBackgroundTicker: Boolean) {
        val coerced = intervalMs.coerceIn(3_000L, 120_000L)
        val changed = pollingIntervalMs != coerced || backgroundDiagnosticsEnabled != allowBackgroundTicker
        pollingIntervalMs = coerced
        backgroundDiagnosticsEnabled = allowBackgroundTicker
        if (changed) {
            if (foregroundActive || backgroundDiagnosticsEnabled) {
                restartTickerIfNeeded()
            } else {
                tickerJob?.cancel()
                tickerJob = null
            }
        }
    }

    fun refreshNow() {
        scope.launch {
            val captured = collectSnapshotNow()
            _snapshot.value = captured
        }
    }

    /**
     * Injects or processes a thermal-status transition immediately (Roadmap 442, 450).
     */
    fun onThermalStatusEvent(statusCode: Int? = null) {
        if (statusCode == null) {
            refreshNow()
            return
        }
        val mapped = mapThermalStatusCode(statusCode)
        val current = _snapshot.value
        _snapshot.value = current.copy(
            capturedAtMs = System.currentTimeMillis(),
            power = current.power.copy(
                thermalState = mapped,
                thermalReason = "Thermal callback status=${mapped.label}",
            ),
        )
    }

    fun collectSnapshotNow(): DeviceSnapshot {
        val inputs = runCatching { inputsSupplier() }.getOrDefault(TelemetryRuntimeInputs())
        var capturedError: String? = null

        val health = runCatching {
            QazEnvironmentProbe.read(
                context = context,
                db = db,
                activePtyCount = inputs.activePtyCount,
                x11State = inputs.x11State,
                lastError = lastProbeError,
            )
        }.onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(QazHealthSnapshot(lastProbeError = capturedError))

        val device = runCatching { AndroidDeviceProbe.readDeviceIdentity() }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(DeviceIdentityInfo())

        val os = runCatching {
            AndroidDeviceProbe.readOsRuntime(
                qazVersionName = inputs.qazVersionName,
                ptyBackendLabel = health.ptyBackendLabel,
                isNativePtyLoaded = health.nativePtyLoaded,
            )
        }.onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(OsRuntimeInfo())

        val memory = runCatching { MemoryStorageProbe.readMemory(context) }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(MemoryMetrics(memoryReason = "Probe exception: ${capturedError ?: "unknown"}"))

        val power = runCatching { BatteryProbe.read(context) }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(
                PowerThermalMetrics(
                    batteryReason = "Probe exception: ${capturedError ?: "unknown"}",
                    thermalReason = "Probe exception: ${capturedError ?: "unknown"}",
                )
            )

        val storage = runCatching { MemoryStorageProbe.readStorage(context, inputs.volumeMounts) }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(StorageMetrics(storageReason = "Probe exception: ${capturedError ?: "unknown"}"))

        val display = runCatching { DisplayProbe.read(context) }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(DisplayMetricsSnapshot(displayReason = "Probe exception: ${capturedError ?: "unknown"}"))

        val connectivity = runCatching { NetworkConnectivityProbe.read(context, inputs.localLlmPort) }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(NetworkConnectivitySnapshot(statusReason = "Probe exception: ${capturedError ?: "unknown"}"))

        val cpu = runCatching { cpuSampler.sample() }
            .onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(CpuPerformanceMetrics(cpuReason = "Probe exception: ${capturedError ?: "unknown"}"))

        val containerUsages = runCatching {
            QazEnvironmentProbe.readContainerUsages(
                context = context,
                activeTabCountsByTier = inputs.terminalTabsByTier,
                focusedTier = inputs.focusedTier,
                volumeMounts = inputs.volumeMounts,
                x11State = inputs.x11State,
                nativePtyLoaded = health.nativePtyLoaded,
            )
        }.onFailure { capturedError = it.message ?: it.javaClass.simpleName }
            .getOrDefault(emptyList())

        if (capturedError != null) {
            lastProbeError = capturedError
        }

        return DeviceSnapshot(
            capturedAtMs = System.currentTimeMillis(),
            device = device,
            os = os,
            memory = memory,
            power = power,
            storage = storage,
            display = display,
            connectivity = connectivity,
            health = health.copy(lastProbeError = lastProbeError),
            cpu = cpu,
            containerUsages = containerUsages,
        )
    }

    private fun restartTickerIfNeeded() {
        tickerJob?.cancel()
        if (!foregroundActive && !backgroundDiagnosticsEnabled) return
        tickerJob = scope.launch {
            while (isActive && (foregroundActive || backgroundDiagnosticsEnabled)) {
                delay(effectivePollingIntervalMs())
                if (!isActive || (!foregroundActive && !backgroundDiagnosticsEnabled)) break
                _snapshot.value = collectSnapshotNow()
            }
        }
    }

    private fun registerEventListeners() {
        if (receiversRegistered) return
        receiversRegistered = true
        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            context.registerReceiver(systemReceiver, filter)
        }
        runCatching {
            context.getSystemService(DisplayManager::class.java)
                ?.registerDisplayListener(displayListener, mainHandler)
        }
        registerThermalCallback()
    }

    private fun registerThermalCallback() {
        isThermalCallbackActive = false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val pm = runCatching { context.getSystemService(PowerManager::class.java) }.getOrNull() ?: return
        runCatching {
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                onThermalStatusEvent(status)
            }
            pm.addThermalStatusListener(listener)
            thermalStatusListener = listener
            isThermalCallbackActive = true
        }.onFailure {
            thermalStatusListener = null
            isThermalCallbackActive = false
        }
    }

    private fun unregisterThermalCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val listener = thermalStatusListener as? PowerManager.OnThermalStatusChangedListener
            if (listener != null) {
                runCatching {
                    context.getSystemService(PowerManager::class.java)
                        ?.removeThermalStatusListener(listener)
                }
            }
        }
        thermalStatusListener = null
        isThermalCallbackActive = false
    }

    private fun unregisterEventListeners() {
        if (!receiversRegistered) return
        receiversRegistered = false
        runCatching { context.unregisterReceiver(systemReceiver) }
        runCatching {
            context.getSystemService(DisplayManager::class.java)
                ?.unregisterDisplayListener(displayListener)
        }
        unregisterThermalCallback()
    }

    fun close() {
        foregroundActive = false
        backgroundDiagnosticsEnabled = false
        tickerJob?.cancel()
        tickerJob = null
        unregisterEventListeners()
        scope.cancel()
    }

    companion object {
        fun mapThermalStatusCode(status: Int): ThermalState = when (status) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
            PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL
            PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalState.EMERGENCY
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.SHUTDOWN
            else -> ThermalState.UNKNOWN
        }
    }
}
