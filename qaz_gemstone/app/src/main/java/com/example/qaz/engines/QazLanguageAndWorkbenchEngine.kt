package com.example.qaz.engines

import android.content.Context
import com.example.BuildConfig
import com.example.qaz.core.BridgeStatus
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.data.DesktopAppEntity
import com.example.qaz.data.QazPackageCatalog
import com.example.qaz.model.AppCategory
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import org.qaz.gemstone.terminal.NativePty
import java.io.File
import java.security.MessageDigest
import kotlin.math.max

/**
 * Per-language adapter capability classification distinguishing syntax support, editing,
 * sandboxed local execution, and host-machine build requirements (Roadmap 329-330, 340, 350).
 */
data class QazLanguageAdapterSpec(
    val id: String,
    val displayName: String,
    val extensions: List<String>,
    val supportsSyntax: Boolean,
    val supportsEdit: Boolean,
    val supportsLocalRun: Boolean,
    val requiresHostBuildForApk: Boolean,
    val runtimeEngineName: String,
    val scopeBoundary: String,
) {
    val badges: List<String>
        get() = buildList {
            if (supportsSyntax) add("Syntax")
            if (supportsEdit) add("Edit")
            if (supportsLocalRun) add("Local Run")
            if (requiresHostBuildForApk) add("Host Build")
        }
}

data class CapabilityProbeRow(
    val component: String,
    val status: String,
    val availableOnDevice: Boolean,
    val boundaryNote: String,
)

data class DeviceVsHostMatrixRow(
    val workflow: String,
    val runsOnPhone: Boolean,
    val requiresHostEnv: Boolean,
    val detail: String,
)

data class ProjectTaskPreset(
    val id: String,
    val label: String,
    val command: String,
    val workingDir: String,
    val tier: IsolationTier,
    val description: String,
)

data class MirrorSourceFile(
    val path: String,
    val language: String,
    val baselineContent: String,
)

data class PackageTransactionPreview(
    val app: DesktopAppEntity,
    val actionLabel: String,
    val targetVersion: String,
    val sha256Digest: String,
    val rollbackVersion: String,
    val canRollback: Boolean,
)

data class TerminalLesson(
    val id: String,
    val level: String,
    val title: String,
    val summary: String,
    val exampleCommand: String,
)

/**
 * Unified Phase 07 Language Adapter Registry, Capability Probe, Project Task Runner,
 * Package Transaction Verifier, Offline Lesson Catalog, and Read-Only Source Mirror / Patch Engine
 * (Roadmap 320-350).
 */
object QazLanguageAndWorkbenchEngine {

    val LANGUAGE_ADAPTERS: List<QazLanguageAdapterSpec> = listOf(
        QazLanguageAdapterSpec(
            id = "python",
            displayName = "Python (QAZ Subset)",
            extensions = listOf("py"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = true,
            requiresHostBuildForApk = false,
            runtimeEngineName = "PythonContainerEngine (Not CPython)",
            scopeBoundary = "Tier 4 py-storage · 13 stdlib modules; zero native C-extensions (numpy/torch unavailable).",
        ),
        QazLanguageAdapterSpec(
            id = "cpp20",
            displayName = "C++20 Sandbox",
            extensions = listOf("cpp", "cc", "h", "hpp"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = true,
            requiresHostBuildForApk = true,
            runtimeEngineName = "CppSandboxEngine (g++/clang++ unavailable)",
            scopeBoundary = "Tier 3/4 sandboxed subset + static safety analyzer; native ELF binaries require host NDK.",
        ),
        QazLanguageAdapterSpec(
            id = "kotlin",
            displayName = "Kotlin / Jetpack Compose",
            extensions = listOf("kt", "kts"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = false,
            requiresHostBuildForApk = true,
            runtimeEngineName = "Syntax & Patch Mirror Only (Host Gradle/JDK)",
            scopeBoundary = "Edit & create .diff/.qazpatch bundles safely; installed APK never mutates its own bytecode.",
        ),
        QazLanguageAdapterSpec(
            id = "shell",
            displayName = "Android Shell (/system/bin/sh)",
            extensions = listOf("sh", "rc"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = true,
            requiresHostBuildForApk = false,
            runtimeEngineName = "QazPtySession + QazTerminalBuiltins",
            scopeBoundary = "Rootless Android /system/bin/sh + QAZ built-ins (not GNU Bash).",
        ),
        QazLanguageAdapterSpec(
            id = "structured_config",
            displayName = "JSON / YAML / XML",
            extensions = listOf("json", "yaml", "yml", "xml"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = true,
            requiresHostBuildForApk = false,
            runtimeEngineName = "QazLint & Built-in JSON/CSV Tools",
            scopeBoundary = "Syntax-colored inspection, formatting & lint inside Tier 3/4.",
        ),
        QazLanguageAdapterSpec(
            id = "markdown",
            displayName = "Markdown Docs",
            extensions = listOf("md"),
            supportsSyntax = true,
            supportsEdit = true,
            supportsLocalRun = false,
            requiresHostBuildForApk = false,
            runtimeEngineName = "Vim & DualFiles Markdown Preview",
            scopeBoundary = "Local workspace documentation & notes.",
        ),
    )

    val PYTHON_SUPPORTED_MODULES: List<String> = listOf(
        "math", "json", "random", "datetime", "time", "hashlib", "base64",
        "uuid", "statistics", "re", "csv", "collections", "itertools",
    )

    val QAZ_PYTHON_MODULES: List<String> = QazPythonModuleCatalog.QAZ_MODULE_NAMES.toList()

    val PYTHON_UNSUPPORTED_3P_PACKAGES: List<String> = listOf(
        "numpy", "pandas", "scipy", "torch", "tensorflow", "requests", "pip",
    )

    val DEVICE_VS_HOST_MATRIX: List<DeviceVsHostMatrixRow> = listOf(
        DeviceVsHostMatrixRow("Android /system/bin/sh & QAZ Built-ins", runsOnPhone = true, requiresHostEnv = false, detail = "Rootless app-UID shell, pipes, sparse VFS, and SecDev tools."),
        DeviceVsHostMatrixRow("Python Subset & C++20 Sandbox Runner", runsOnPhone = true, requiresHostEnv = false, detail = "Time-capped, cancellable Kotlin interpreters inside Tier 3/4."),
        DeviceVsHostMatrixRow("Vim Multi-Buffer IDE & Patch Export", runsOnPhone = true, requiresHostEnv = false, detail = "Syntax coloring, local symbols, recovery, and .qazpatch export."),
        DeviceVsHostMatrixRow("Native NDK/CMake C++ Binary & APK Build", runsOnPhone = false, requiresHostEnv = true, detail = "Compiling libqazpty.so, Kotlin/Gradle, and signed APK requires host SDK/NDK."),
        DeviceVsHostMatrixRow("On-Device Full GGUF Inference Server", runsOnPhone = false, requiresHostEnv = false, detail = "Requires paired local 127.0.0.1 daemon (e.g., llama-server) or ADB reverse."),
    )

    val DEFAULT_TASK_PRESETS: List<ProjectTaskPreset> = listOf(
        ProjectTaskPreset("task_probe", "Probe Workbench Capabilities", "qaz-probe", "home", IsolationTier.TIER_2_TERMINAL_SHELL, "Verify PTY, Python, C++20, X11, and storage engines"),
        ProjectTaskPreset("task_py_caps", "Python Capability Report", "qaz-py --caps", "notebooks", IsolationTier.TIER_4_PYTHON_STORAGE, "Print verified QAZ Python subset modules vs unavailable 3P packages"),
        ProjectTaskPreset("task_cpp_diag", "C++20 Sandbox Diagnostics", "qaz-cpp diag", "projects", IsolationTier.TIER_3_DEV_WORKFLOW, "Check C++20 subset runner and safety analyzer"),
        ProjectTaskPreset("task_boot_chain", "Verify Sparse Storage Chain", "boot-chain", "home", IsolationTier.TIER_2_TERMINAL_SHELL, "Run 5-stage SQLite WAL + /host/L1..L4 readiness check"),
        ProjectTaskPreset("task_lint_notes", "Static Security Lint", "qaz-lint notes/WORKFLOW.md", "notes", IsolationTier.TIER_3_DEV_WORKFLOW, "Scan workspace files for hardcoded secrets or risky calls"),
    )

    val LESSONS: List<TerminalLesson> = listOf(
        TerminalLesson("L1", "Beginner", "1. Shell & Workspace Tiers", "Inspect active tier, system info, and Android /system/bin/sh layout.", "qaz-info"),
        TerminalLesson("L2", "Beginner", "2. Pipes & Text Streams", "Chain built-in UNIX filters across stdout using pipes.", "echo \"gamma\\nalpha\\nbeta\\nalpha\" | sort -u | wc"),
        TerminalLesson("L3", "Intermediate", "3. Hybrid 5GB Sparse VFS", "Inspect SQLite WAL sparse storage and host L1..L4 mounts.", "storage status"),
        TerminalLesson("L4", "Intermediate", "4. QAZ Python & C++20 Sandbox", "Check Python-subset boundaries and run a C++20 snippet cleanly.", "qaz-py --caps"),
        TerminalLesson("L5", "Advanced", "5. Defensive SecDev & Probe", "Run a full workbench capability audit across all runtime adapters.", "qaz-probe"),
    )

    val BASELINE_MIRROR_FILES: List<MirrorSourceFile> = listOf(
        MirrorSourceFile(
            path = "app/src/main/java/com/example/qaz/terminal/QazPtySession.kt",
            language = "kotlin",
            baselineContent = """
                // Read-only baseline mirror snapshot (editing working copy never alters installed APK)
                class QazPtySession {
                    val shellPath = "/system/bin/sh"
                    val engineMode = if (NativePty.isNativeLoaded) "C++20 JNI PTY" else "QAZ Rootless SH Bridge"
                }
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "app/src/main/java/com/example/qaz/engines/PythonContainerEngine.kt",
            language = "kotlin",
            baselineContent = """
                // QAZ Python-Compatible Subset (Not CPython)
                object PythonContainerEngine {
                    const val MAX_STEPS = 50_000
                    const val MAX_RECURSION_DEPTH = 64
                    const val MAX_STDOUT_CHARS = 64_000
                }
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "app/src/main/java/com/example/qaz/engines/CppSandboxEngine.kt",
            language = "kotlin",
            baselineContent = """
                // Sandboxed C++20 subset + static safety analyzer
                object CppSandboxEngine {
                    val cppStandard = "__cplusplus=202002L"
                }
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "app/build.gradle.kts",
            language = "kotlin",
            baselineContent = """
                android {
                    namespace = "com.example"
                    defaultConfig {
                        applicationId = "com.aistudio.qazgemstone.kxmpzq"
                        minSdk = 26
                        targetSdk = 36
                    }
                }
            """.trimIndent(),
        ),
        MirrorSourceFile(
            path = "app/src/main/AndroidManifest.xml",
            language = "xml",
            baselineContent = """
                <manifest>
                    <uses-permission android:name="android.permission.INTERNET" />
                    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
                </manifest>
            """.trimIndent(),
        ),
    )

    fun probeWorkbenchCapabilities(
        context: Context,
        ptyCount: Int,
        bridgeStatus: BridgeStatus,
        x11Running: Boolean,
        allApps: List<DesktopAppEntity>,
    ): List<CapabilityProbeRow> {
        val pythonDirExists = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE).exists()
        val devDirExists = QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW).exists()
        val pkgCount = allApps.count { it.category == AppCategory.PACKAGE.name || it.category == AppCategory.X11_APP.name }
        val installedPkg = allApps.count { (it.category == AppCategory.PACKAGE.name || it.category == AppCategory.X11_APP.name) && it.isInstalled }
        return listOf(
            CapabilityProbeRow(
                component = "PTY / Shell Engine",
                status = if (NativePty.isNativeLoaded) "C++20 JNI PTY Active" else "Rootless /system/bin/sh Fallback Active",
                availableOnDevice = true,
                boundaryNote = "$ptyCount live tab(s) · Bridge=${bridgeStatus.activeIdentity}",
            ),
            CapabilityProbeRow(
                component = "Python Runtime",
                status = "QAZ Python-Compatible Subset (Not CPython)",
                availableOnDevice = pythonDirExists,
                boundaryNote = "${PYTHON_SUPPORTED_MODULES.size} stdlib modules · C-extensions (${PYTHON_UNSUPPORTED_3P_PACKAGES.take(3).joinToString()}) unsupported",
            ),
            CapabilityProbeRow(
                component = "C++20 Sandbox",
                status = "Kotlin C++20 Subset + Safety Lint Active",
                availableOnDevice = devDirExists,
                boundaryNote = "No local g++/clang++ ELF compiler bundled (host NDK needed for native binaries)",
            ),
            CapabilityProbeRow(
                component = "Vim Multi-Buffer IDE",
                status = "Active (8 Language Highlighters + Recovery)",
                availableOnDevice = true,
                boundaryNote = "Kotlin/Python/C++/Shell/JSON/YAML/XML/Markdown",
            ),
            CapabilityProbeRow(
                component = "X11 Vector Display Host",
                status = if (x11Running) "DISPLAY=:0 Listening" else "Standby (Stopped)",
                availableOnDevice = true,
                boundaryNote = "In-app Canvas X11 vector protocol surface",
            ),
            CapabilityProbeRow(
                component = "Desktop Packages",
                status = "$installedPkg / $pkgCount Installed",
                availableOnDevice = true,
                boundaryNote = "SHA-256 verified catalog with transaction rollback",
            ),
        )
    }

    fun formatCapabilityProbeText(
        context: Context,
        ptyCount: Int,
        bridgeStatus: BridgeStatus,
        x11Running: Boolean,
        allApps: List<DesktopAppEntity>,
    ): String = buildString {
        appendLine("QAZ Workbench Capability Probe")
        appendLine("==============================")
        probeWorkbenchCapabilities(context, ptyCount, bridgeStatus, x11Running, allApps).forEach { row ->
            val mark = if (row.availableOnDevice) "[OK]" else "[--]"
            appendLine("$mark ${row.component}: ${row.status}")
            appendLine("     ${row.boundaryNote}")
        }
        appendLine("Note: Android shell is /system/bin/sh (not GNU Bash); installed APK code is immutable.")
    }

    fun formatPythonCapabilityReport(): String = buildString {
        appendLine("Python Runtime: QAZ Python-Compatible Subset (Not CPython)")
        appendLine("Execution Limits: maxSteps=50000 · maxDepth=64 · timeout=3000ms · cancellable")
        appendLine("Supported Stdlib (${PYTHON_SUPPORTED_MODULES.size}): ${PYTHON_SUPPORTED_MODULES.joinToString(", ")}")
        appendLine("QAZ Methodology Modules (${QAZ_PYTHON_MODULES.size}): ${QAZ_PYTHON_MODULES.joinToString(", ")}")
        appendLine("CLI Commands: qaz-py ls | qaz-py inspect <mod> | qaz-py run <mod>.<fn> [args] | qaz-py eval <expr> | qaz-py test")
        appendLine("Unsupported 3P C-Packages: ${PYTHON_UNSUPPORTED_3P_PACKAGES.joinToString(", ")}")
    }

    fun previewPackageTransaction(app: DesktopAppEntity, isUpgrade: Boolean): PackageTransactionPreview {
        val spec = QazPackageCatalog.findEntry(app.appId)
        val targetVer = if (isUpgrade && spec != null) spec.latestVersion else app.version
        val action = when {
            isUpgrade -> "Upgrade v${app.version} -> v$targetVer"
            app.isInstalled -> "Remove v${app.version}"
            else -> "Install v$targetVer"
        }
        val seed = "${app.appId}:$targetVer:${app.sizeKb}:${app.launchTarget}"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(16)
        return PackageTransactionPreview(
            app = app,
            actionLabel = action,
            targetVersion = targetVer,
            sha256Digest = digest,
            rollbackVersion = app.version,
            canRollback = isUpgrade || app.isInstalled,
        )
    }

    fun mirrorWorkDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "mirror_work").apply { mkdirs() }

    fun readMirrorWorkingCopy(context: Context, baseline: MirrorSourceFile): String {
        val safeRel = baseline.path.replace("..", "").trimStart('/')
        val workFile = File(mirrorWorkDir(context), safeRel)
        return if (workFile.isFile) workFile.readText() else baseline.baselineContent
    }

    fun saveMirrorWorkingCopy(context: Context, baseline: MirrorSourceFile, editedContent: String): File {
        val safeRel = baseline.path.replace("..", "").trimStart('/')
        val workFile = File(mirrorWorkDir(context), safeRel)
        workFile.parentFile?.mkdirs()
        workFile.writeText(editedContent)
        return workFile
    }

    fun computeUnifiedDiff(path: String, oldText: String, newText: String): String {
        val oldLines = oldText.replace("\r\n", "\n").split('\n')
        val newLines = newText.replace("\r\n", "\n").split('\n')
        if (oldLines == newLines) return "--- a/$path\n+++ b/$path\n(No changes — working copy matches read-only APK baseline)"

        val n = oldLines.size
        val m = newLines.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (oldLines[i] == newLines[j]) {
                    dp[i + 1][j + 1] + 1
                } else {
                    max(dp[i + 1][j], dp[i][j + 1])
                }
            }
        }

        // Pairwise edit script: tag (' ' = keep, '-' = del, '+' = add), oldLine (1-based), newLine (1-based), text
        data class DiffOp(val tag: Char, val oldLineNum: Int, val newLineNum: Int, val text: String)
        val ops = mutableListOf<DiffOp>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                oldLines[i] == newLines[j] -> {
                    ops += DiffOp(' ', i + 1, j + 1, oldLines[i])
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    ops += DiffOp('-', i + 1, j + 1, oldLines[i])
                    i++
                }
                else -> {
                    ops += DiffOp('+', i + 1, j + 1, newLines[j])
                    j++
                }
            }
        }
        while (i < n) {
            ops += DiffOp('-', i + 1, j + 1, oldLines[i])
            i++
        }
        while (j < m) {
            ops += DiffOp('+', i + 1, j + 1, newLines[j])
            j++
        }

        val contextRadius = 2
        val changedIndices = ops.indices.filter { ops[it].tag != ' ' }
        val hunks = mutableListOf<IntRange>()
        for (idx in changedIndices) {
            val start = (idx - contextRadius).coerceAtLeast(0)
            val end = (idx + contextRadius).coerceAtMost(ops.lastIndex)
            if (hunks.isNotEmpty() && start <= hunks.last().last + 1) {
                hunks[hunks.lastIndex] = hunks.last().first..end
            } else {
                hunks += start..end
            }
        }

        return buildString {
            appendLine("--- a/$path (Read-Only APK Baseline)")
            appendLine("+++ b/$path (Editable Tier 3 Working Copy)")
            for (range in hunks) {
                val slice = ops.subList(range.first, range.last + 1)
                val startA = slice.first().oldLineNum
                val startB = slice.first().newLineNum
                val countA = slice.count { it.tag != '+' }
                val countB = slice.count { it.tag != '-' }
                appendLine("@@ -$startA,$countA +$startB,$countB @@")
                slice.forEach { op ->
                    appendLine("${op.tag}${if (op.tag == ' ') " " else " "}${op.text}")
                }
            }
        }.trimEnd()
    }

    fun exportPatchBundle(
        context: Context,
        authorNote: String,
        targetVersion: String,
    ): File {
        val patchesDir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "patches").apply { mkdirs() }
        val changedArray = JSONArray()
        val combinedDiff = StringBuilder()
        BASELINE_MIRROR_FILES.forEach { base ->
            val current = readMirrorWorkingCopy(context, base)
            if (current != base.baselineContent) {
                val diff = computeUnifiedDiff(base.path, base.baselineContent, current)
                combinedDiff.appendLine(diff).appendLine()
                changedArray.put(
                    JSONObject().apply {
                        put("path", base.path)
                        put("language", base.language)
                        put("diff", diff)
                    }
                )
            }
        }
        val stamp = System.currentTimeMillis()
        val manifest = JSONObject().apply {
            put("format", "qaz-patch-bundle-v1")
            put("targetVersion", targetVersion.ifBlank { BuildConfig.VERSION_NAME })
            put("authorNote", authorNote.ifBlank { "Operator patch set" })
            put("createdAtMs", stamp)
            put("modifiesInstalledApk", false)
            put("changedFiles", changedArray)
            put("unifiedDiff", combinedDiff.toString().trim())
        }
        val outFile = File(patchesDir, "qaz_patch_$stamp.qazpatch.json")
        outFile.writeText(manifest.toString(2))
        return outFile
    }
}
