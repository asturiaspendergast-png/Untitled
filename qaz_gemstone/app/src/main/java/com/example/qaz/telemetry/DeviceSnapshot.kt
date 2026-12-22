package com.example.qaz.telemetry

import com.example.qaz.model.IsolationTier
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ChargingState(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    FULL("Full"),
    NOT_CHARGING("Not Charging"),
    UNKNOWN("Unknown"),
}

enum class PowerSource(val label: String) {
    AC("AC Adapter"),
    USB("USB"),
    WIRELESS("Wireless"),
    BATTERY("Battery"),
    DOCK("Dock"),
    UNKNOWN("Unknown"),
}

enum class ThermalState(val label: String, val severityRank: Int) {
    NONE("Nominal", 0),
    LIGHT("Light", 1),
    MODERATE("Moderate", 2),
    SEVERE("Severe", 3),
    CRITICAL("Critical", 4),
    EMERGENCY("Emergency", 5),
    SHUTDOWN("Shutdown", 6),
    UNSUPPORTED("Unsupported", -1),
    UNKNOWN("Unknown", -1),
}

enum class HudCategory(val label: String, val testTagKey: String) {
    DEVICE("Device", "device"),
    OS_ENV("OS / Env", "os"),
    MEMORY("Memory", "memory"),
    POWER_THERMAL("Power / Thermal", "power"),
    STORAGE("Storage", "storage"),
    DISPLAY("Display", "display"),
    NETWORK("Network", "network"),
    HEALTH("Health", "health"),
}

data class DeviceIdentityInfo(
    val manufacturer: String? = null,
    val model: String? = null,
    val brand: String? = null,
    val device: String? = null,
    val hardware: String? = null,
    val board: String? = null,
    val product: String? = null,
    val supportedAbis: List<String> = emptyList(),
    val cpuCores: Int? = null,
)

data class OsRuntimeInfo(
    val androidRelease: String? = null,
    val sdkInt: Int = 0,
    val securityPatch: String? = null,
    val buildDisplay: String? = null,
    val buildType: String? = null,
    val kernelVersionRaw: String? = null,
    val jvmRuntime: String? = null,
    val appUid: Int = -1,
    val appPid: Int = -1,
    val qazVersionName: String = "5.0",
    val qazPtyBackend: String = "QAZ Rootless SH Bridge",
    val isNativePtyLoaded: Boolean = false,
)

data class MemoryMetrics(
    val deviceTotalBytes: Long? = null,
    val deviceAvailableBytes: Long? = null,
    val isLowMemory: Boolean? = null,
    val lowMemoryThresholdBytes: Long? = null,
    val appPssKb: Int? = null,
    val appPrivateDirtyKb: Int? = null,
    val jvmUsedBytes: Long? = null,
    val jvmMaxBytes: Long? = null,
    val memoryReason: String? = null,
)

data class PowerThermalMetrics(
    val batteryPercent: Int? = null,
    val batteryReason: String? = null,
    val chargingState: ChargingState = ChargingState.UNKNOWN,
    val powerSource: PowerSource = PowerSource.UNKNOWN,
    val batteryHealthLabel: String = "Unknown",
    val temperatureTenthsC: Int? = null,
    val temperatureReason: String? = null,
    val voltageMv: Int? = null,
    val currentNowUa: Int? = null,
    val currentNowReason: String? = null,
    val chargeCounterUah: Int? = null,
    val batterySaverEnabled: Boolean? = null,
    val ignoringBatteryOptimizations: Boolean? = null,
    val thermalState: ThermalState = ThermalState.UNKNOWN,
    val thermalReason: String? = null,
)

data class StorageMetrics(
    val internalAppVolumeTotalBytes: Long? = null,
    val internalAppVolumeAvailableBytes: Long? = null,
    val qazHomeBytes: Long? = null,
    val appFilesDirBytes: Long? = null,
    val appCacheDirBytes: Long? = null,
    val safMountCount: Int = 0,
    val safActiveGrantCount: Int = 0,
    val storageReason: String? = null,
)

data class DisplayTargetInfo(
    val displayId: Int,
    val name: String,
    val stateLabel: String,
    val widthPx: Int? = null,
    val heightPx: Int? = null,
    val densityDpi: Int? = null,
    val refreshRateHz: Float? = null,
    val isDefault: Boolean = false,
)

data class DisplayMetricsSnapshot(
    val displays: List<DisplayTargetInfo> = emptyList(),
    val defaultWidthPx: Int? = null,
    val defaultHeightPx: Int? = null,
    val defaultDensityDpi: Int? = null,
    val defaultRefreshRateHz: Float? = null,
    val orientationLabel: String = "Unknown",
    val externalDisplayCount: Int = 0,
    val displayReason: String? = null,
    val castingNote: String = "DisplayManager detects attached/virtual displays only; wireless Miracast/Cast session state is not reported.",
)

data class QazHealthSnapshot(
    val nativePtyLoaded: Boolean = false,
    val ptyBackendLabel: String = "QAZ Rootless SH Bridge",
    val activePtyCount: Int = 0,
    val roomDbHealthy: Boolean? = null,
    val roomHealthDetail: String = "Not checked",
    val workspaceDirsIntact: Boolean = false,
    val rootAccessAvailable: Boolean = false,
    val x11ServerRunning: Boolean = false,
    val x11Port: Int = 6000,
    val x11WindowCount: Int = 0,
    val pythonRuntimeSummary: String = "QAZ Tier 4 Kotlin-hosted subset interpreter (offline, no CPython binary)",
    val lastProbeError: String? = null,
)

data class NetworkConnectivitySnapshot(
    val hasActiveNetwork: Boolean = false,
    val transportLabel: String = "Offline",
    val validated: Boolean = false,
    val unmetered: Boolean = false,
    val interfaceName: String? = null,
    val dnsServers: List<String> = emptyList(),
    val ipv4Addresses: List<String> = emptyList(),
    val downstreamKbps: Int? = null,
    val upstreamKbps: Int? = null,
    val loopbackLlmPort: Int = 11434,
    val loopbackLlmOpen: Boolean = false,
    val statusReason: String? = null,
)

data class CpuPerformanceMetrics(
    val processCpuPercent: Float? = null,
    val cpuCores: Int? = null,
    val activeThreadCount: Int = 0,
    val cumulativeCpuTimeMs: Long = 0L,
    val loadAvgOneMin: Float? = null,
    val cpuReason: String? = null,
)

data class ContainerTierUsage(
    val tier: IsolationTier,
    val activePtyCount: Int = 0,
    val isFocusedTier: Boolean = false,
    val directoryBytes: Long? = null,
    val safMountCount: Int = 0,
    val x11Active: Boolean = false,
    val backendLabel: String = "",
    val statusSummary: String = "",
)

data class PerformanceSamplePoint(
    val timestampMs: Long,
    val cpuPercent: Float,
    val memoryUsedPercent: Float,
    val jvmHeapUsedMb: Float,
    val activeContainers: Int,
)

data class DeviceSnapshot(
    val capturedAtMs: Long = 0L,
    val device: DeviceIdentityInfo = DeviceIdentityInfo(),
    val os: OsRuntimeInfo = OsRuntimeInfo(),
    val memory: MemoryMetrics = MemoryMetrics(),
    val power: PowerThermalMetrics = PowerThermalMetrics(),
    val storage: StorageMetrics = StorageMetrics(),
    val display: DisplayMetricsSnapshot = DisplayMetricsSnapshot(),
    val connectivity: NetworkConnectivitySnapshot = NetworkConnectivitySnapshot(),
    val health: QazHealthSnapshot = QazHealthSnapshot(),
    val cpu: CpuPerformanceMetrics = CpuPerformanceMetrics(),
    val containerUsages: List<ContainerTierUsage> = emptyList(),
)

object TelemetryFormatters {
    fun formatPercent(percent: Int?, fallback: String = "Unavailable"): String =
        if (percent != null && percent in 0..100) "$percent%" else fallback

    fun formatCpuPercent(cpuPercent: Float?, fallback: String = "Sampling..."): String =
        if (cpuPercent != null && cpuPercent in 0f..100f) String.format(Locale.US, "%.1f%%", cpuPercent) else fallback

    fun formatBytes(bytes: Long?, fallback: String = "Unavailable"): String {
        if (bytes == null || bytes < 0L) return fallback
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatKbAsMb(kb: Int?, fallback: String = "Unavailable"): String {
        if (kb == null || kb < 0) return fallback
        return String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }

    fun formatCelsiusTenths(tenthsC: Int?, fallback: String = "Not reported"): String {
        if (tenthsC == null || tenthsC <= 0) return fallback
        return String.format(Locale.US, "%.1f°C", tenthsC / 10.0)
    }

    fun formatVoltageMv(mv: Int?, fallback: String = "Not reported"): String {
        if (mv == null || mv <= 0) return fallback
        return String.format(Locale.US, "%.2f V (%d mV)", mv / 1000.0, mv)
    }

    fun formatCurrentUa(ua: Int?, fallback: String = "Not reported"): String {
        if (ua == null) return fallback
        return String.format(Locale.US, "%.0f mA", ua / 1000.0)
    }

    fun formatRefreshHz(hz: Float?, fallback: String = "Unavailable"): String {
        if (hz == null || hz <= 0f) return fallback
        return String.format(Locale.US, "%.0f Hz", hz)
    }

    fun formatResolution(w: Int?, h: Int?, fallback: String = "Unavailable"): String {
        if (w == null || h == null || w <= 0 || h <= 0) return fallback
        return "${w}x${h}"
    }

    fun calculateUsedPercent(totalBytes: Long?, availBytes: Long?): Int? {
        if (totalBytes == null || availBytes == null || totalBytes <= 0L || availBytes < 0L) return null
        val clampedAvail = availBytes.coerceAtMost(totalBytes)
        val used = totalBytes - clampedAvail
        return ((used.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    fun formatTimestamp(capturedAtMs: Long): String {
        if (capturedAtMs <= 0L) return "Not captured"
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        return sdf.format(Date(capturedAtMs))
    }
}
