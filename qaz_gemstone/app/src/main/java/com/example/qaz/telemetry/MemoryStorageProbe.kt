package com.example.qaz.telemetry

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Debug
import android.os.Process
import android.os.StatFs
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.SafWorkspaceRepository
import com.example.qaz.data.VolumeMountEntity
import java.io.File

object MemoryStorageProbe {

    fun readMemory(context: Context): MemoryMetrics {
        val am = runCatching { context.getSystemService(ActivityManager::class.java) }.getOrNull()
        val memInfo = ActivityManager.MemoryInfo()
        val amSuccess = runCatching {
            if (am != null) {
                am.getMemoryInfo(memInfo)
                true
            } else false
        }.getOrDefault(false)

        val totalMem = if (amSuccess && memInfo.totalMem > 0L) memInfo.totalMem else null
        val availMem = if (amSuccess && memInfo.availMem >= 0L && totalMem != null) memInfo.availMem else null
        val lowMem = if (amSuccess) memInfo.lowMemory else null
        val threshold = if (amSuccess && memInfo.threshold > 0L) memInfo.threshold else null

        val procInfo = runCatching {
            am?.getProcessMemoryInfo(intArrayOf(Process.myPid()))?.firstOrNull()
        }.getOrNull() ?: runCatching {
            Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }
        }.getOrNull()

        val totalPssKb = procInfo?.totalPss?.takeIf { it > 0 }
        val privateDirtyKb = procInfo?.totalPrivateDirty?.takeIf { it >= 0 }

        val runtime = Runtime.getRuntime()
        val jvmUsed = runCatching { (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L) }.getOrNull()
        val jvmMax = runCatching { runtime.maxMemory().takeIf { it > 0L && it != Long.MAX_VALUE } }.getOrNull()

        val reason = if (totalMem == null) "Unavailable (ActivityManager MemoryInfo did not report total RAM)" else null

        return MemoryMetrics(
            deviceTotalBytes = totalMem,
            deviceAvailableBytes = availMem,
            isLowMemory = lowMem,
            lowMemoryThresholdBytes = threshold,
            appPssKb = totalPssKb,
            appPrivateDirtyKb = privateDirtyKb,
            jvmUsedBytes = jvmUsed,
            jvmMaxBytes = jvmMax,
            memoryReason = reason,
        )
    }

    fun calculateDirectoryBytes(dir: File?): Long? {
        if (dir == null || !dir.exists()) return null
        return runCatching {
            var total = 0L
            dir.walkTopDown().maxDepth(16).forEach { file ->
                if (file.isFile) total += file.length().coerceAtLeast(0L)
            }
            total
        }.getOrNull()
    }

    fun readStorage(
        context: Context,
        volumeMounts: List<VolumeMountEntity>,
    ): StorageMetrics {
        val filesDir = runCatching { context.filesDir }.getOrNull()
        val cacheDir = runCatching { context.cacheDir }.getOrNull()
        val qazHome = runCatching { QazTerminalHome.rootDir(context) }.getOrNull()

        var totalBytes: Long? = null
        var availBytes: Long? = null
        var reason: String? = null

        if (filesDir != null) {
            runCatching {
                val statFs = StatFs(filesDir.path)
                val t = statFs.totalBytes
                val a = statFs.availableBytes
                if (t > 0L) totalBytes = t
                if (a >= 0L && t > 0L) availBytes = a
            }.onFailure { err ->
                reason = "StatFs unavailable: ${err.message ?: err.javaClass.simpleName}"
            }
        } else {
            reason = "App filesDir unavailable"
        }

        val activeSafGrants = volumeMounts.count { mount ->
            runCatching {
                SafWorkspaceRepository.hasValidGrant(context, Uri.parse(mount.uriOrPath))
            }.getOrDefault(false)
        }

        return StorageMetrics(
            internalAppVolumeTotalBytes = totalBytes,
            internalAppVolumeAvailableBytes = availBytes,
            qazHomeBytes = calculateDirectoryBytes(qazHome),
            appFilesDirBytes = calculateDirectoryBytes(filesDir),
            appCacheDirBytes = calculateDirectoryBytes(cacheDir),
            safMountCount = volumeMounts.size,
            safActiveGrantCount = activeSafGrants,
            storageReason = reason,
        )
    }
}
