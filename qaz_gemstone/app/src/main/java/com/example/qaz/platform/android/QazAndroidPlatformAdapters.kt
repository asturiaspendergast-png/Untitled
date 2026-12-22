package com.example.qaz.platform.android

import android.content.Context
import com.example.qaz.contracts.QazAudioHapticsGatewayContract
import com.example.qaz.contracts.QazFilesystemGatewayContract
import com.example.qaz.contracts.QazPermissionGatewayContract
import com.example.qaz.contracts.QazSecureStorageGatewayContract
import com.example.qaz.contracts.QazTerminalSessionGatewayContract
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazAudioEngine
import com.example.qaz.core.QazCrashAndErrorRecorder
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazSoundEffect
import com.example.qaz.model.IsolationTier
import com.example.qaz.modular.QazTerminalCommandGroups
import org.qaz.gemstone.terminal.NativePty
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Android platform adapters implementing Q-Phase Q4 shared contracts around existing
 * L1–L4 app-private storage, SAF, `/system/bin/sh` + optional C++20 JNI PTY, permissions,
 * and audio/haptics (`Q4.005`, `Q4.008`).
 */
class AndroidFilesystemGatewayAdapter(
    private val context: Context,
) : QazFilesystemGatewayContract {

    override fun resolveCanonicalTierPath(tierLevel: Int, relativePath: String): Result<String> {
        val tier = IsolationTier.fromLevel(tierLevel)
        return IsolationPolicyGuard.resolveSafePath(context, tier, relativePath).map { it.canonicalPath }
    }

    override fun listTierEntries(tierLevel: Int, relativeDir: String): Result<List<String>> = runCatching {
        val resolvedDir = File(resolveCanonicalTierPath(tierLevel, relativeDir).getOrThrow())
        if (!resolvedDir.isDirectory) return@runCatching emptyList()
        resolvedDir.listFiles()
            ?.map { if (it.isDirectory) "${it.name}/" else it.name }
            ?.sorted()
            .orEmpty()
    }

    override fun isPathContainedInTier(tierLevel: Int, candidatePath: String): Boolean =
        resolveCanonicalTierPath(tierLevel, candidatePath).isSuccess
}

class AndroidTerminalSessionGatewayAdapter : QazTerminalSessionGatewayContract {

    override fun activeBackendDescription(): String =
        if (NativePty.isNativeLoaded) "C++20 JNI PTY (forkpty)" else "QAZ Rootless SH Bridge (/system/bin/sh)"

    override fun isNativePtyAvailable(): Boolean = NativePty.isNativeLoaded

    override fun validateWorkingDirectorySwitch(tierLevel: Int, targetRelativePath: String): Result<String> {
        val tier = IsolationTier.fromLevel(tierLevel)
        return QazTerminalCommandGroups.validateSafeWorkingDirectorySwitch(tier, targetRelativePath)
    }
}

class AndroidPermissionGatewayAdapter(
    private val context: Context,
) : QazPermissionGatewayContract {

    override fun declaredInstallTimePermissions(): List<String> = listOf(
        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE",
    )

    override fun hasZeroProhibitedBroadPermissions(): Boolean =
        QazManifestSecurityAuditor.auditInstalledPackage(context).passed
}

class AndroidSecureStorageGatewayAdapter : QazSecureStorageGatewayContract {
    private val store = ConcurrentHashMap<String, String>()

    override fun putRedactedDiagnosticNote(key: String, rawValue: String): Boolean {
        val cleanKey = key.trim().take(64)
        if (cleanKey.isEmpty()) return false
        store[cleanKey] = QazCrashAndErrorRecorder.sanitizeMessage(rawValue)
        return true
    }

    override fun getRedactedDiagnosticNote(key: String): String? =
        store[key.trim().take(64)]
}

class AndroidAudioHapticsGatewayAdapter(
    private val context: Context,
) : QazAudioHapticsGatewayContract {
    private val audioEngine = QazAudioEngine(context)

    override fun playOcarinaToneHz(frequencyHz: Float, durationMs: Int, vibratoDepth: Float): Boolean =
        runCatching {
            val pcm = QazAudioEngine.synthesizeOcarinaPcm(
                frequencyHz = frequencyHz,
                breathIntensity = 0.85f,
                durationMs = durationMs,
                vibratoEnabled = vibratoDepth > 0f,
            )
            audioEngine.playOcarinaFrequency(
                frequencyHz = frequencyHz,
                breathIntensity = 0.85f,
                durationMs = durationMs,
                vibratoEnabled = vibratoDepth > 0f,
            )
            pcm.isNotEmpty()
        }.getOrDefault(false)

    override fun triggerSemanticHapticPulse(eventKey: String): Boolean =
        runCatching {
            val effect = QazSoundEffect.fromSemanticId(eventKey) ?: QazSoundEffect.COIN_TAP
            val pcm = QazAudioEngine.synthesizePcm(effect)
            pcm.isNotEmpty()
        }.getOrDefault(false)
}
