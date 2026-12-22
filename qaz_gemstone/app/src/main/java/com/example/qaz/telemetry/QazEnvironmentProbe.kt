package com.example.qaz.telemetry

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.VolumeMountEntity
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import org.qaz.gemstone.terminal.NativePty
import java.io.File

object QazEnvironmentProbe {

    fun read(
        context: Context,
        db: QazDatabase?,
        activePtyCount: Int,
        x11State: X11ServerState,
        lastError: String?,
    ): QazHealthSnapshot {
        val nativeLoaded = NativePty.isNativeLoaded
        val ptyBackend = if (nativeLoaded) "C++20 JNI PTY (forkpty)" else "QAZ Rootless SH Bridge"

        val dirsIntact = runCatching {
            val home = QazTerminalHome.rootDir(context)
            home.isDirectory && IsolationTier.entries.all {
                QazTerminalHome.tierDir(context, it).isDirectory
            }
        }.getOrDefault(false)

        var dbHealthy: Boolean? = null
        var dbDetail = "DB handle not attached"
        if (db != null) {
            runCatching {
                val readable = db.openHelper.readableDatabase
                dbHealthy = readable.isOpen
                dbDetail = if (readable.isOpen) "Room SQLite open (schema v1)" else "Room SQLite closed"
            }.onFailure { err ->
                dbHealthy = false
                dbDetail = "Room check failed: ${err.message ?: err.javaClass.simpleName}"
            }
        }

        val rootAvailable = runCatching {
            listOf("/system/bin/su", "/system/xbin/su", "/sbin/su").any { File(it).exists() }
        }.getOrDefault(false)

        return QazHealthSnapshot(
            nativePtyLoaded = nativeLoaded,
            ptyBackendLabel = ptyBackend,
            activePtyCount = activePtyCount,
            roomDbHealthy = dbHealthy,
            roomHealthDetail = dbDetail,
            workspaceDirsIntact = dirsIntact,
            rootAccessAvailable = rootAvailable,
            x11ServerRunning = x11State.serverRunning,
            x11Port = x11State.port,
            x11WindowCount = x11State.activeWindows.size,
            lastProbeError = lastError,
        )
    }

    fun readContainerUsages(
        context: Context,
        activeTabCountsByTier: Map<IsolationTier, Int> = emptyMap(),
        focusedTier: IsolationTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        volumeMounts: List<VolumeMountEntity> = emptyList(),
        x11State: X11ServerState = X11ServerState(),
        nativePtyLoaded: Boolean = NativePty.isNativeLoaded,
    ): List<ContainerTierUsage> = IsolationTier.entries.map { tier ->
        val ptyCount = activeTabCountsByTier[tier] ?: 0
        val tierDir = runCatching { QazTerminalHome.tierDir(context, tier) }.getOrNull()
        val dirBytes = MemoryStorageProbe.calculateDirectoryBytes(tierDir)
        val safCount = volumeMounts.count { it.targetTier == tier.level }
        val isFocused = tier == focusedTier
        val x11Active = tier == IsolationTier.TIER_3_DEV_WORKFLOW && x11State.serverRunning

        val backendLabel = when (tier) {
            IsolationTier.TIER_1_SANDBOX_ROOT -> "Read-Mostly Shield · Room"
            IsolationTier.TIER_2_TERMINAL_SHELL ->
                if (nativePtyLoaded) "ForkPTY JNI Shell" else "Rootless SH Bridge"
            IsolationTier.TIER_3_DEV_WORKFLOW ->
                if (x11Active) "X11 :${x11State.port} (${x11State.activeWindows.size} win)" else "Dev Container · Vim/Git"
            IsolationTier.TIER_4_PYTHON_STORAGE -> "Python Subset · VFS"
        }

        val statusSummary = when {
            ptyCount > 0 && isFocused -> "Focused · $ptyCount PTY"
            ptyCount > 0 -> "Active · $ptyCount PTY"
            x11Active -> "X11 Live"
            isFocused -> "Focused"
            else -> "Standby"
        }

        ContainerTierUsage(
            tier = tier,
            activePtyCount = ptyCount,
            isFocusedTier = isFocused,
            directoryBytes = dirBytes,
            safMountCount = safCount,
            x11Active = x11Active,
            backendLabel = backendLabel,
            statusSummary = statusSummary,
        )
    }
}
