package org.qaz.gemstone.terminal

import android.os.Build

data class CppNativeDiagnostics(
    val nativeLoaded: Boolean,
    val cppStandard: String,
    val abi: String,
    val pointerBits: Int,
    val pageSizeBytes: Long,
    val hardwareCores: Int,
    val kernelRelease: String,
    val machineArch: String,
    val rawPayload: String,
) {
    fun formatReport(): String = buildString {
        appendLine("=== QAZ NATIVE C++20 RUNTIME DIAGNOSTICS ===")
        appendLine("JNI Shared Lib : ${if (nativeLoaded) "libqazpty.so (ACTIVE)" else "JVM Sandbox Fallback (NDK lib unattached)"}")
        appendLine("C++ Standard   : $cppStandard")
        appendLine("Target ABI     : $abi (${pointerBits}-bit)")
        appendLine("CPU Cores      : $hardwareCores")
        appendLine("Page Size      : $pageSizeBytes bytes")
        appendLine("Kernel / Arch  : $kernelRelease · $machineArch")
    }
}

/**
 * QAZ-owned JNI API for Android's native PTY implementation & C++20 runtime diagnostics.
 * Gracefully reports unavailability if compiled without NDK/CMake so the
 * QAZ rootless process bridge can take over seamlessly.
 * No Termux or tmux library, service, or binding is ever used.
 */
object NativePty {
    val isNativeLoaded: Boolean = try {
        System.loadLibrary("qazpty")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeOpen(
        shellPath: String,
        homePath: String,
        rcPath: String,
        term: String,
        columns: Int,
        rows: Int,
    ): Long

    external fun nativeRead(handle: Long, maxBytes: Int, timeoutMs: Int): ByteArray?
    external fun nativeWrite(handle: Long, bytes: ByteArray): Int
    external fun nativeResize(handle: Long, columns: Int, rows: Int): Boolean
    external fun nativeStop(handle: Long)
    external fun nativeFinish(handle: Long): Int
    external fun nativeGetDiagnostics(): String

    fun queryDiagnostics(): CppNativeDiagnostics {
        val raw = if (isNativeLoaded) {
            runCatching { nativeGetDiagnostics() }.getOrElse { "" }
        } else {
            ""
        }
        val fields = raw.split(';')
            .mapNotNull { kv ->
                val idx = kv.indexOf('=')
                if (idx <= 0) null else kv.substring(0, idx) to kv.substring(idx + 1)
            }
            .toMap()

        val stdMacro = fields["cpp_std"] ?: "202002L (sandbox)"
        val stdLabel = when {
            stdMacro.startsWith("202002") -> "ISO C++20 ($stdMacro)"
            stdMacro.startsWith("2023") -> "ISO C++23 ($stdMacro)"
            stdMacro.startsWith("2017") -> "ISO C++17 ($stdMacro)"
            else -> stdMacro
        }
        val fallbackAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: System.getProperty("os.arch") ?: "arm64-v8a"
        val archBits = if (fallbackAbi.contains("64")) 64 else 32

        return CppNativeDiagnostics(
            nativeLoaded = isNativeLoaded && raw.isNotBlank(),
            cppStandard = stdLabel,
            abi = fields["abi"] ?: fallbackAbi,
            pointerBits = fields["ptr_bits"]?.toIntOrNull() ?: archBits,
            pageSizeBytes = fields["page_size"]?.toLongOrNull() ?: 4096L,
            hardwareCores = fields["cores"]?.toIntOrNull()?.takeIf { it > 0 }
                ?: Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            kernelRelease = fields["kernel"] ?: (System.getProperty("os.version") ?: "Android Linux"),
            machineArch = fields["machine"] ?: (System.getProperty("os.arch") ?: fallbackAbi),
            rawPayload = raw.ifBlank { "fallback=jvm_sandbox" },
        )
    }
}
