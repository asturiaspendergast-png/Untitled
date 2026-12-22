package com.example.qaz.contracts

/**
 * Q-Phase Q9 & Remaster v2.0 RV2.01: Terminal, Shell & Developer Workbench Portability (`Q9.001`–`Q9.015`).
 *
 * Compiled inside KMP `:shared-contracts` (`commonMain`) with ZERO `android.*`, `androidx.*`,
 * or platform-specific UI/Process/JNI dependencies.
 */

enum class QazTerminalSignal(val code: Int, val posixName: String) {
    SIGINT(2, "SIGINT"),
    SIGTERM(15, "SIGTERM"),
    SIGKILL(9, "SIGKILL"),
    SIGWINCH(28, "SIGWINCH"),
}

enum class QazTerminalSessionLifecycleState {
    CREATED,
    RUNNING,
    BACKGROUND_QUIESCED,
    EXITED,
    CANCELLED_AND_CLOSED,
}

interface QazPortableTerminalSession {
    val sessionId: String
    val state: QazTerminalSessionLifecycleState
    val columns: Int
    val rows: Int
    val workingDirectory: String
    val exitCode: Int?

    fun start(): Result<Unit>
    fun writeInput(text: String): Result<Int>
    fun resize(newColumns: Int, newRows: Int): Result<Pair<Int, Int>>
    fun sendSignal(signal: QazTerminalSignal): Result<Unit>
    fun readOutputLines(): List<String>
    fun switchWorkingDirectorySafely(targetRelativeOrChildPath: String): Result<String>
    fun onAppBackgrounded()
    fun onAppForegrounded()
    fun cancelAndClose(): Boolean
}

class QazDeterministicTerminalSessionController(
    override val sessionId: String,
    private val workspaceTierRoot: String,
    initialColumns: Int = 80,
    initialRows: Int = 24,
) : QazPortableTerminalSession {

    override var state: QazTerminalSessionLifecycleState = QazTerminalSessionLifecycleState.CREATED
        private set

    override var columns: Int = initialColumns.coerceIn(20, 400)
        private set

    override var rows: Int = initialRows.coerceIn(5, 200)
        private set

    override var workingDirectory: String = workspaceTierRoot.trimEnd('/', '\\')
        private set

    override var exitCode: Int? = null
        private set

    var activeChildProcessCount: Int = 0
        private set

    private val outputBuffer = mutableListOf<String>()

    override fun start(): Result<Unit> = runCatching {
        check(state != QazTerminalSessionLifecycleState.CANCELLED_AND_CLOSED) {
            "Cannot restart a closed terminal session ($sessionId)."
        }
        state = QazTerminalSessionLifecycleState.RUNNING
        activeChildProcessCount = 1
        outputBuffer += "[QAZ PTY] Session $sessionId started (${columns}x${rows}) at $workingDirectory"
    }

    override fun writeInput(text: String): Result<Int> = runCatching {
        check(state == QazTerminalSessionLifecycleState.RUNNING) {
            "Session $sessionId is not running (state=$state)."
        }
        val clean = text.trimEnd('\r', '\n')
        outputBuffer += "$ $clean"
        text.length
    }

    override fun resize(newColumns: Int, newRows: Int): Result<Pair<Int, Int>> = runCatching {
        check(state != QazTerminalSessionLifecycleState.CANCELLED_AND_CLOSED) {
            "Cannot resize closed session $sessionId."
        }
        columns = newColumns.coerceIn(20, 400)
        rows = newRows.coerceIn(5, 200)
        columns to rows
    }

    override fun sendSignal(signal: QazTerminalSignal): Result<Unit> = runCatching {
        check(state != QazTerminalSessionLifecycleState.CANCELLED_AND_CLOSED) {
            "Session $sessionId already closed."
        }
        outputBuffer += "[SIGNAL] ${signal.posixName} (${signal.code})"
        if (signal == QazTerminalSignal.SIGTERM || signal == QazTerminalSignal.SIGKILL) {
            activeChildProcessCount = 0
            exitCode = 128 + signal.code
            state = QazTerminalSessionLifecycleState.EXITED
        }
    }

    override fun readOutputLines(): List<String> = outputBuffer.toList()

    override fun switchWorkingDirectorySafely(targetRelativeOrChildPath: String): Result<String> {
        return QazSafeWorkingDirectorySwitcher.resolveSafeDirectorySwitch(
            tierRootPath = workspaceTierRoot,
            currentDirectoryPath = workingDirectory,
            requestedTarget = targetRelativeOrChildPath,
        ).onSuccess { resolved ->
            workingDirectory = resolved
        }
    }

    override fun onAppBackgrounded() {
        if (state == QazTerminalSessionLifecycleState.RUNNING) {
            state = QazTerminalSessionLifecycleState.BACKGROUND_QUIESCED
        }
    }

    override fun onAppForegrounded() {
        if (state == QazTerminalSessionLifecycleState.BACKGROUND_QUIESCED) {
            state = QazTerminalSessionLifecycleState.RUNNING
        }
    }

    override fun cancelAndClose(): Boolean {
        activeChildProcessCount = 0
        if (exitCode == null) {
            exitCode = 0
        }
        state = QazTerminalSessionLifecycleState.CANCELLED_AND_CLOSED
        return activeChildProcessCount == 0
    }
}

object QazSafeWorkingDirectorySwitcher {

    private val prohibitedShellMetacharacters = charArrayOf(';', '|', '&', '`', '$', '>', '<', '\u0000', '\n', '\r')

    fun resolveSafeDirectorySwitch(
        tierRootPath: String,
        currentDirectoryPath: String,
        requestedTarget: String,
    ): Result<String> = runCatching {
        val raw = requestedTarget.trim()
        if (raw.isEmpty() || raw == "~" || raw == "/") {
            return@runCatching tierRootPath.trimEnd('/', '\\')
        }
        if (raw.any { it in prohibitedShellMetacharacters }) {
            throw SecurityException("Shell metacharacter or control byte rejected in working-directory switch (Q9.013): $raw")
        }
        val cleanRoot = tierRootPath.replace('\\', '/').trimEnd('/')
        val cleanCurrent = currentDirectoryPath.replace('\\', '/').trimEnd('/')
        val normalizedTarget = raw.replace('\\', '/')
        if (normalizedTarget.startsWith("/")) {
            throw SecurityException("Absolute host path rejected outside workspace root (Q9.013): $raw")
        }

        val baseSegments = cleanCurrent.removePrefix(cleanRoot).trim('/').split('/').filter { it.isNotEmpty() }.toMutableList()
        for (segment in normalizedTarget.split('/')) {
            when (segment) {
                "", "." -> Unit
                ".." -> {
                    if (baseSegments.isEmpty()) {
                        throw SecurityException("Parent directory traversal ('..') escapes tier root '$cleanRoot' (Q9.013).")
                    }
                    baseSegments.removeAt(baseSegments.lastIndex)
                }
                else -> baseSegments += segment
            }
        }
        if (baseSegments.isEmpty()) cleanRoot else "$cleanRoot/${baseSegments.joinToString("/")}"
    }
}

enum class QazCommandExecutionOrigin {
    QAZ_CROSS_PLATFORM_BUILTIN,
    ANDROID_ROOTLESS_SH_OR_PTY,
    LINUX_POSIX_PTY_HOST,
    WINDOWS_CONPTY_POWERSHELL_OR_CMD,
}

data class QazTerminalCommandCatalogSpec(
    val commandName: String,
    val origin: QazCommandExecutionOrigin,
    val supportedSurfaces: Set<QazPlatformSurfaceId>,
    val requiresNativePty: Boolean,
    val description: String,
)

object QazTerminalCapabilityRegistry {

    private val allDesktopAndMobileSurfaces = setOf(
        QazPlatformSurfaceId.ANDROID_HANDHELD,
        QazPlatformSurfaceId.ANDROID_DEX_TABLET,
        QazPlatformSurfaceId.CHROMEOS_ARC,
        QazPlatformSurfaceId.WINDOWS_11_NATIVE,
        QazPlatformSurfaceId.LINUX_NATIVE,
        QazPlatformSurfaceId.MACOS_COMPANION,
    )

    fun catalog(): List<QazTerminalCommandCatalogSpec> = listOf(
        QazTerminalCommandCatalogSpec(
            commandName = "qaz-doctor",
            origin = QazCommandExecutionOrigin.QAZ_CROSS_PLATFORM_BUILTIN,
            supportedSurfaces = QazPlatformSurfaceId.entries.toSet(),
            requiresNativePty = false,
            description = "Cross-platform offline health, version truth, ABI, and isolation audit.",
        ),
        QazTerminalCommandCatalogSpec(
            commandName = "qaz-platform",
            origin = QazCommandExecutionOrigin.QAZ_CROSS_PLATFORM_BUILTIN,
            supportedSurfaces = QazPlatformSurfaceId.entries.toSet(),
            requiresNativePty = false,
            description = "Cross-platform target matrix, path translator, and capability parity inspector.",
        ),
        QazTerminalCommandCatalogSpec(
            commandName = "python3",
            origin = QazCommandExecutionOrigin.QAZ_CROSS_PLATFORM_BUILTIN,
            supportedSurfaces = allDesktopAndMobileSurfaces,
            requiresNativePty = false,
            description = "QAZ Python-compatible subset engine in L4 storage (distinct from full CPython — Q9.008).",
        ),
        QazTerminalCommandCatalogSpec(
            commandName = "sh",
            origin = QazCommandExecutionOrigin.ANDROID_ROOTLESS_SH_OR_PTY,
            supportedSurfaces = setOf(
                QazPlatformSurfaceId.ANDROID_HANDHELD,
                QazPlatformSurfaceId.ANDROID_DEX_TABLET,
                QazPlatformSurfaceId.CHROMEOS_ARC,
                QazPlatformSurfaceId.LINUX_NATIVE,
                QazPlatformSurfaceId.MACOS_COMPANION,
            ),
            requiresNativePty = true,
            description = "POSIX /system/bin/sh or /bin/sh session; unavailable in browser sandbox or Windows cmd.exe.",
        ),
        QazTerminalCommandCatalogSpec(
            commandName = "pwsh",
            origin = QazCommandExecutionOrigin.WINDOWS_CONPTY_POWERSHELL_OR_CMD,
            supportedSurfaces = setOf(QazPlatformSurfaceId.WINDOWS_11_NATIVE),
            requiresNativePty = true,
            description = "Windows 11 ConPTY PowerShell 7 session; never silently falls back to Android sh.",
        ),
    )

    fun verifyCommandOnSurface(commandName: String, surface: QazPlatformSurfaceId): Result<QazTerminalCommandCatalogSpec> =
        runCatching {
            val spec = catalog().firstOrNull { it.commandName.equals(commandName.trim(), ignoreCase = true) }
                ?: throw IllegalArgumentException("Unregistered command '$commandName' in QazTerminalCapabilityRegistry.")
            if (surface !in spec.supportedSurfaces) {
                throw UnsupportedOperationException(
                    "Command '${spec.commandName}' (${spec.origin}) is not supported on ${surface.displayName}; silent cross-OS fallback is prohibited (Q9.004)."
                )
            }
            spec
        }
}

data class QazVtParsedFrame(
    val visibleText: String,
    val wrappedLines: List<String>,
    val activeForegroundAnsiCode: Int?,
    val isBold: Boolean,
    val isAlternateScreenActive: Boolean,
    val cursorRow: Int,
    val cursorCol: Int,
    val malformedEscapeCount: Int,
)

object QazVtAnsiTerminalParser {

    fun parseAndWrap(rawOutput: String, maxColumns: Int = 80): QazVtParsedFrame {
        val safeCols = maxColumns.coerceIn(10, 400)
        val visible = StringBuilder()
        var fgColor: Int? = null
        var bold = false
        var altScreen = false
        var cursorRow = 1
        var cursorCol = 1
        var malformedCount = 0

        var i = 0
        val n = rawOutput.length
        while (i < n) {
            val ch = rawOutput[i]
            if (ch == '\u001B') {
                if (i + 1 >= n) {
                    malformedCount += 1
                    break
                }
                val next = rawOutput[i + 1]
                if (next == '[') {
                    var j = i + 2
                    while (j < n && rawOutput[j].code in 0x20..0x3F) {
                        j += 1
                    }
                    if (j >= n || rawOutput[j].code !in 0x40..0x7E) {
                        malformedCount += 1
                        i = j
                        continue
                    }
                    val params = rawOutput.substring(i + 2, j)
                    val finalChar = rawOutput[j]
                    when (finalChar) {
                        'm' -> {
                            val codes = params.split(';').mapNotNull { it.toIntOrNull() }.ifEmpty { listOf(0) }
                            for (code in codes) {
                                when (code) {
                                    0 -> {
                                        fgColor = null
                                        bold = false
                                    }
                                    1 -> bold = true
                                    in 30..37, in 90..97 -> fgColor = code
                                    38 -> fgColor = 38
                                }
                            }
                        }
                        'h' -> if (params == "?1049" || params == "?47") altScreen = true
                        'l' -> if (params == "?1049" || params == "?47") altScreen = false
                        'H', 'f' -> {
                            val parts = params.split(';')
                            cursorRow = parts.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            cursorCol = parts.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        }
                        'A' -> cursorRow = (cursorRow - (params.toIntOrNull() ?: 1)).coerceAtLeast(1)
                        'B' -> cursorRow += (params.toIntOrNull() ?: 1).coerceAtLeast(1)
                        'C' -> cursorCol += (params.toIntOrNull() ?: 1).coerceAtLeast(1)
                        'D' -> cursorCol = (cursorCol - (params.toIntOrNull() ?: 1)).coerceAtLeast(1)
                        'J', 'K' -> {
                            if (finalChar == 'J' && (params == "2" || params == "3")) {
                                visible.clear()
                                cursorRow = 1
                                cursorCol = 1
                            }
                        }
                    }
                    i = j + 1
                } else {
                    malformedCount += 1
                    i += 2
                }
            } else {
                visible.append(ch)
                if (ch == '\n') {
                    cursorRow += 1
                    cursorCol = 1
                } else {
                    cursorCol += 1
                }
                i += 1
            }
        }

        val cleanText = visible.toString()
        val wrapped = mutableListOf<String>()
        for (rawLine in cleanText.split('\n')) {
            if (rawLine.isEmpty()) {
                wrapped += ""
            } else {
                var offset = 0
                while (offset < rawLine.length) {
                    val end = (offset + safeCols).coerceAtMost(rawLine.length)
                    wrapped += rawLine.substring(offset, end)
                    offset = end
                }
            }
        }

        return QazVtParsedFrame(
            visibleText = cleanText,
            wrappedLines = wrapped,
            activeForegroundAnsiCode = fgColor,
            isBold = bold,
            isAlternateScreenActive = altScreen,
            cursorRow = cursorRow,
            cursorCol = cursorCol,
            malformedEscapeCount = malformedCount,
        )
    }
}

enum class QazToolchainAvailabilityStatus(val badge: String) {
    BUNDLED_COMPATIBLE_SUBSET("BUNDLED COMPATIBLE SUBSET"),
    HOST_BINARY_INSTALLED("HOST BINARY INSTALLED"),
    MISSING_NOT_BUNDLED("MISSING / NOT BUNDLED"),
    INCOMPATIBLE_WITH_SURFACE("INCOMPATIBLE WITH SURFACE"),
}

data class QazLanguageToolchainReport(
    val languageId: String,
    val displayTitle: String,
    val status: QazToolchainAvailabilityStatus,
    val grammarAndStdlibDisclosure: String,
)

object QazLanguageToolchainCatalog {

    const val QAZ_PYTHON_SUBSET_DISCLOSURE: String =
        "QAZ Python is an offline Python-compatible subset interpreter (assignments, arithmetic, control flow, functions, list comprehensions, and bounded stdlib: math, json, re, hashlib, time) running inside Tier 4 storage—not a full CPython 3.x native distribution with arbitrary C-extension wheels (Q9.008)."

    fun inspectToolchains(
        surface: QazPlatformSurfaceId,
        discoveredHostBinaries: Set<String> = emptySet(),
    ): List<QazLanguageToolchainReport> = listOf(
        QazLanguageToolchainReport(
            languageId = "python_qaz_subset",
            displayTitle = "QAZ Python-Compatible Subset (Tier 4)",
            status = if (surface == QazPlatformSurfaceId.WEB_BROWSER_PWA) {
                QazToolchainAvailabilityStatus.INCOMPATIBLE_WITH_SURFACE
            } else {
                QazToolchainAvailabilityStatus.BUNDLED_COMPATIBLE_SUBSET
            },
            grammarAndStdlibDisclosure = QAZ_PYTHON_SUBSET_DISCLOSURE,
        ),
        QazLanguageToolchainReport(
            languageId = "cpython_native",
            displayTitle = "Full CPython 3.11+ Native Interpreter",
            status = if ("python3" in discoveredHostBinaries || "/usr/bin/python3" in discoveredHostBinaries) {
                QazToolchainAvailabilityStatus.HOST_BINARY_INSTALLED
            } else {
                QazToolchainAvailabilityStatus.MISSING_NOT_BUNDLED
            },
            grammarAndStdlibDisclosure = "Requires external host CPython binary; not bundled inside the standalone Android APK (Q9.008, Q9.011).",
        ),
        QazLanguageToolchainReport(
            languageId = "rust_cargo",
            displayTitle = "Rust (rustc / cargo)",
            status = if ("cargo" in discoveredHostBinaries) {
                QazToolchainAvailabilityStatus.HOST_BINARY_INSTALLED
            } else {
                QazToolchainAvailabilityStatus.MISSING_NOT_BUNDLED
            },
            grammarAndStdlibDisclosure = "Editor syntax/template support included; native compilation requires host rustc/cargo toolchain (Q9.011).",
        ),
        QazLanguageToolchainReport(
            languageId = "cpp_clang",
            displayTitle = "C/C++20 (clang++ / g++)",
            status = if ("clang++" in discoveredHostBinaries || "g++" in discoveredHostBinaries) {
                QazToolchainAvailabilityStatus.HOST_BINARY_INSTALLED
            } else {
                QazToolchainAvailabilityStatus.MISSING_NOT_BUNDLED
            },
            grammarAndStdlibDisclosure = "Editor syntax/template support included; native compilation requires host clang++/g++ toolchain (Q9.011).",
        ),
    )
}

object QazRedactedSessionExporter {

    private val secretAssignmentRegex = Regex(
        """(?i)\b(api[_-]?key|token|secret|password|authorization|bearer|gemini[_-]?api[_-]?key)\s*([=:])\s*([^\s"']+)"""
    )
    private val skTokenRegex = Regex("""\b(sk-[A-Za-z0-9_-]{12,}|AIza[0-9A-Za-z_-]{20,}|ghp_[A-Za-z0-9]{20,})\b""")

    fun exportRedactedTranscript(rawLines: List<String>): String =
        rawLines.joinToString("\n") { line ->
            val pass1 = secretAssignmentRegex.replace(line) { m ->
                "${m.groupValues[1]}${m.groupValues[2]}[REDACTED_SECRET]"
            }
            skTokenRegex.replace(pass1, "[REDACTED_TOKEN]")
        }
}
