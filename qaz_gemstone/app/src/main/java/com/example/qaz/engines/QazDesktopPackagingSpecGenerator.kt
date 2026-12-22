package com.example.qaz.engines

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

enum class QazDesktopTargetPlatform(val id: String, val label: String, val packageFormat: String) {
    WINDOWS_11("win11", "Windows 11 (x64 / ARM64)", ".msi / MSIX"),
    LINUX_DEBIAN("linux_deb", "Linux Debian/Ubuntu (x86_64 / arm64)", ".deb / AppImage"),
}

data class QazDesktopPackagingSpec(
    val platform: QazDesktopTargetPlatform,
    val appId: String,
    val versionName: String,
    val ptyAdapterContract: String,
    val pathMappings: Map<String, String>,
    val runtimeCapabilities: List<String>,
    val manifestSha256: String,
    val rawManifestJson: String,
)

/**
 * Qphase 46: Desktop (Windows 11 / Linux) Packaging & Toolchain Spec Generator.
 *
 * Produces reproducible, checksummed `.msi`/`.deb` packaging manifests, XDG/AppData
 * tier-to-host path maps, and ConPTY/POSIX-PTY adapter contracts in Tier 3 `reports/packaging/`.
 */
object QazDesktopPackagingSpecGenerator {

    private const val PACKAGING_SUBDIR = "reports/packaging"

    fun generateSpec(platform: QazDesktopTargetPlatform): QazDesktopPackagingSpec {
        val paths = when (platform) {
            QazDesktopTargetPlatform.WINDOWS_11 -> linkedMapOf(
                "L1_SANDBOX_ROOT" to "%APPDATA%\\QazGemstone\\tier1-sandbox-root",
                "L2_TERMINAL_SHELL" to "%APPDATA%\\QazGemstone\\tier2-shell-env",
                "L3_DEV_WORKFLOW" to "%USERPROFILE%\\QazGemstone\\tier3-dev-workflow",
                "L4_PYTHON_STORAGE" to "%USERPROFILE%\\QazGemstone\\tier4-python-storage",
                "RUNTIME_STATE" to "%LOCALAPPDATA%\\QazGemstone\\state",
                "CACHE_EPHEMERAL" to "%LOCALAPPDATA%\\QazGemstone\\cache",
            )
            QazDesktopTargetPlatform.LINUX_DEBIAN -> linkedMapOf(
                "L1_SANDBOX_ROOT" to "\$XDG_CONFIG_HOME/qaz-gemstone/tier1-sandbox-root",
                "L2_TERMINAL_SHELL" to "\$XDG_CONFIG_HOME/qaz-gemstone/tier2-shell-env",
                "L3_DEV_WORKFLOW" to "\$XDG_DATA_HOME/qaz-gemstone/tier3-dev-workflow",
                "L4_PYTHON_STORAGE" to "\$XDG_DATA_HOME/qaz-gemstone/tier4-python-storage",
                "RUNTIME_STATE" to "\$XDG_STATE_HOME/qaz-gemstone",
                "CACHE_EPHEMERAL" to "\$XDG_CACHE_HOME/qaz-gemstone/cache",
            )
        }

        val ptyContract = when (platform) {
            QazDesktopTargetPlatform.WINDOWS_11 -> "ConPTY (CreatePseudoConsole + Win32 VT100 Pipe Bridge)"
            QazDesktopTargetPlatform.LINUX_DEBIAN -> "POSIX PTY (openpty/forkpty + termios SIGWINCH Bridge)"
        }

        val caps = when (platform) {
            QazDesktopTargetPlatform.WINDOWS_11 -> listOf(
                "Snap Layouts (Win+Z) & Fluent Glass Surface",
                "WSL2 Path Translator (L1..L4 <-> /mnt/c)",
                "Offline GGUF Local Inference Loopback (127.0.0.1)",
                "Zero Dynamic Remote Code Download",
            )
            QazDesktopTargetPlatform.LINUX_DEBIAN -> listOf(
                "Wayland/X11 Window Tiling & Virtual Spaces 1–4",
                "XDG Base Directory Spec Compliance (Persistent Data under XDG_DATA_HOME)",
                "Offline GGUF Local Inference Loopback (127.0.0.1)",
                "Debian Policy Control + SHA-256 Checksums",
            )
        }

        val json = JSONObject()
            .put("schema", "qaz.desktop.packaging.v2")
            .put("buildArtifactStatus", "SPEC_ONLY_NOT_BUILT")
            .put("platform", platform.id)
            .put("platformLabel", platform.label)
            .put("packageFormat", platform.packageFormat)
            .put("applicationId", BuildConfig.APPLICATION_ID)
            .put("versionName", BuildConfig.VERSION_NAME)
            .put("versionCode", BuildConfig.VERSION_CODE)
            .put("ptyAdapterContract", ptyContract)
            .put(
                "pathMappings",
                JSONObject().apply { paths.forEach { (k, v) -> put(k, v) } }
            )
            .put("runtimeCapabilities", JSONArray(caps))
            .toString(2)

        val sha = sha256Hex(json.toByteArray(Charsets.UTF_8))
        return QazDesktopPackagingSpec(
            platform = platform,
            appId = BuildConfig.APPLICATION_ID,
            versionName = BuildConfig.VERSION_NAME,
            ptyAdapterContract = ptyContract,
            pathMappings = paths,
            runtimeCapabilities = caps,
            manifestSha256 = sha,
            rawManifestJson = json,
        )
    }

    fun exportAllSpecs(context: Context): List<File> {
        val dir = File(
            QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW),
            PACKAGING_SUBDIR,
        ).apply { mkdirs() }

        val written = mutableListOf<File>()
        QazDesktopTargetPlatform.entries.forEach { target ->
            val spec = generateSpec(target)
            val jsonFile = File(dir, "qaz_packaging_${target.id}.json")
            jsonFile.writeText(spec.rawManifestJson, Charsets.UTF_8)
            written += jsonFile

            if (target == QazDesktopTargetPlatform.LINUX_DEBIAN) {
                val debControl = File(dir, "DEBIAN_control.txt")
                debControl.writeText(
                    buildString {
                        appendLine("Package: qaz-gemstone")
                        appendLine("Version: ${spec.versionName}")
                        appendLine("Section: utils")
                        appendLine("Priority: optional")
                        appendLine("Architecture: amd64 arm64")
                        appendLine("Maintainer: QAZ Gemstone Engineering")
                        appendLine("Description: Offline-first modular developer workbench and Nebula Glass desktop")
                        appendLine("Manifest-SHA256: ${spec.manifestSha256}")
                    },
                    Charsets.UTF_8,
                )
                written += debControl
            }
        }

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "desktop_packaging_export",
            summary = "Exported ${written.size} Windows 11 & Linux packaging specs -> L3/$PACKAGING_SUBDIR/",
            outcome = "OK",
        )
        return written
    }

    fun formatCliReport(spec: QazDesktopPackagingSpec): String = buildString {
        appendLine("=== QAZ DESKTOP PACKAGING & TOOLCHAIN SPEC (Qphase 46) ===")
        appendLine("Target  : ${spec.platform.label} (${spec.platform.packageFormat})")
        appendLine("PTY     : ${spec.ptyAdapterContract}")
        appendLine("SHA-256 : ${spec.manifestSha256.take(24)}…")
        spec.pathMappings.forEach { (k, v) -> appendLine("  • $k -> $v") }
        append("Usage: qaz-pkg-spec [win11|linux|export]")
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
