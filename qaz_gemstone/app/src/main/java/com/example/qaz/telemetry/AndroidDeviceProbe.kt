package com.example.qaz.telemetry

import android.os.Build
import android.os.Process
import android.os.SystemClock
import java.io.File

object AndroidDeviceProbe {

    class CpuDeltaSampler(
        private val cpuTimeProvider: () -> Long = { Process.getElapsedCpuTime() },
        private val wallClockProvider: () -> Long = { SystemClock.elapsedRealtime() },
        private val coreCountProvider: () -> Int = { Runtime.getRuntime().availableProcessors().coerceAtLeast(1) },
        private val threadCountProvider: () -> Int = { Thread.activeCount().coerceAtLeast(1) },
        private val loadAvgProvider: () -> Float? = {
            runCatching {
                val loadFile = File("/proc/loadavg")
                if (loadFile.canRead()) {
                    loadFile.readText().trim().split(Regex("\\s+")).firstOrNull()?.toFloatOrNull()
                } else null
            }.getOrNull()
        },
    ) {
        private var lastCpuMs: Long = -1L
        private var lastWallMs: Long = -1L

        @Synchronized
        fun sample(): CpuPerformanceMetrics {
            val nowCpuMs = runCatching { cpuTimeProvider() }.getOrDefault(0L).coerceAtLeast(0L)
            val nowWallMs = runCatching { wallClockProvider() }.getOrDefault(0L)
            val cores = runCatching { coreCountProvider() }.getOrDefault(1).coerceAtLeast(1)
            val threads = runCatching { threadCountProvider() }.getOrDefault(1).coerceAtLeast(1)
            val loadAvg = runCatching { loadAvgProvider() }.getOrNull()

            val cpuPercent: Float?
            val reason: String?

            if (lastWallMs < 0L || nowWallMs <= lastWallMs) {
                cpuPercent = null
                reason = "Baseline CPU sample captured; awaiting next tick"
            } else {
                val deltaCpu = (nowCpuMs - lastCpuMs).coerceAtLeast(0L)
                val deltaWall = (nowWallMs - lastWallMs).coerceAtLeast(1L)
                cpuPercent = ((deltaCpu.toDouble() / (deltaWall.toDouble() * cores.toDouble())) * 100.0)
                    .toFloat()
                    .coerceIn(0f, 100f)
                reason = if (loadAvg == null) {
                    "Process CPU via Android Process.getElapsedCpuTime(); /proc/loadavg restricted"
                } else null
            }

            lastCpuMs = nowCpuMs
            lastWallMs = nowWallMs

            return CpuPerformanceMetrics(
                processCpuPercent = cpuPercent,
                cpuCores = cores,
                activeThreadCount = threads,
                cumulativeCpuTimeMs = nowCpuMs,
                loadAvgOneMin = loadAvg,
                cpuReason = reason,
            )
        }
    }

    fun readDeviceIdentity(): DeviceIdentityInfo = DeviceIdentityInfo(
        manufacturer = Build.MANUFACTURER?.takeIf { it.isNotBlank() },
        model = Build.MODEL?.takeIf { it.isNotBlank() },
        brand = Build.BRAND?.takeIf { it.isNotBlank() },
        device = Build.DEVICE?.takeIf { it.isNotBlank() },
        hardware = Build.HARDWARE?.takeIf { it.isNotBlank() },
        board = Build.BOARD?.takeIf { it.isNotBlank() },
        product = Build.PRODUCT?.takeIf { it.isNotBlank() },
        supportedAbis = Build.SUPPORTED_ABIS?.toList().orEmpty().filter { it.isNotBlank() },
        cpuCores = runCatching { Runtime.getRuntime().availableProcessors() }.getOrNull()?.takeIf { it > 0 },
    )

    fun readOsRuntime(
        qazVersionName: String,
        ptyBackendLabel: String,
        isNativePtyLoaded: Boolean,
    ): OsRuntimeInfo = OsRuntimeInfo(
        androidRelease = Build.VERSION.RELEASE?.takeIf { it.isNotBlank() },
        sdkInt = Build.VERSION.SDK_INT,
        securityPatch = Build.VERSION.SECURITY_PATCH?.takeIf { it.isNotBlank() },
        buildDisplay = Build.DISPLAY?.takeIf { it.isNotBlank() },
        buildType = Build.TYPE?.takeIf { it.isNotBlank() },
        kernelVersionRaw = runCatching { System.getProperty("os.version") }
            .getOrNull()?.takeIf { it.isNotBlank() },
        jvmRuntime = runCatching {
            listOfNotNull(
                System.getProperty("java.vm.name")?.takeIf { it.isNotBlank() },
                System.getProperty("java.vm.version")?.takeIf { it.isNotBlank() },
            ).joinToString(" ").takeIf { it.isNotBlank() }
        }.getOrNull(),
        appUid = runCatching { Process.myUid() }.getOrDefault(-1),
        appPid = runCatching { Process.myPid() }.getOrDefault(-1),
        qazVersionName = qazVersionName,
        qazPtyBackend = ptyBackendLabel,
        isNativePtyLoaded = isNativePtyLoaded,
    )
}
