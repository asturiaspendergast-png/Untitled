package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import java.io.File
import java.security.MessageDigest

enum class QazPyDepKind(val badge: String) {
    QAZ_BUNDLED_MODULE("QAZ Module"),
    STDLIB_SUBSET("Stdlib"),
    TIER4_LOCAL_SCRIPT("Tier 4 Local"),
    UNSUPPORTED_3P_BLOCKED("Blocked 3P"),
    UNKNOWN("Unresolved"),
}

data class QazPyDependencyEdge(
    val sourceFile: String,
    val targetModule: String,
    val kind: QazPyDepKind,
    val verifiedSha256Prefix: String,
    val note: String,
)

data class QazPyScriptIntegrityNode(
    val fileName: String,
    val sha256: String,
    val lineCount: Int,
    val imports: List<QazPyDependencyEdge>,
)

data class QazPyDependencyGraphReport(
    val bundledIntegrity: QazPythonModuleIntegrityReport,
    val analyzedNodes: List<QazPyScriptIntegrityNode>,
    val totalEdges: Int,
    val blocked3pCount: Int,
) {
    val cleanAndPlaySafe: Boolean get() = bundledIntegrity.allVerified && blocked3pCount == 0
}

/**
 * Qphase 06: Python Tier 4 Dependency Graph & Module Integrity Verifier.
 *
 * Scans Python scripts and bundled `qaz_*.py` modules for import graphs, validates SHA-256
 * asset manifests, flags unavailable C-extension 3P packages honestly, and emits live graph reports.
 */
object QazPythonDependencyGraphEngine {

    private val importPattern = Regex("""^\s*import\s+([A-Za-z0-9_.,\s]+)""")
    private val fromImportPattern = Regex("""^\s*from\s+([A-Za-z0-9_.]+)\s+import\s+""")

    fun extractImportedModules(source: String): List<String> {
        val found = linkedSetOf<String>()
        source.replace("\r\n", "\n").lineSequence().forEach { line ->
            val trimmed = line.substringBefore('#').trim()
            if (trimmed.isEmpty()) return@forEach
            val fromMatch = fromImportPattern.find(trimmed)
            if (fromMatch != null) {
                val rootMod = fromMatch.groupValues[1].substringBefore('.').trim()
                if (rootMod.isNotEmpty()) found += rootMod
                return@forEach
            }
            val impMatch = importPattern.find(trimmed)
            if (impMatch != null) {
                impMatch.groupValues[1].split(',').forEach { part ->
                    val rootMod = part.trim().substringBefore(" as ").substringBefore('.').trim()
                    if (rootMod.isNotEmpty()) found += rootMod
                }
            }
        }
        return found.toList()
    }

    fun analyzeSource(
        context: Context,
        scriptName: String,
        source: String,
    ): QazPyDependencyGraphReport {
        val integrity = QazPythonModuleCatalog.verifyBundledModulesIntegrity(context)
        val manifestMap = QazPythonModuleCatalog.loadManifest(context).associateBy { it.name }
        val tier4Scripts = listTier4PythonFiles(context).map { it.nameWithoutExtension }.toSet()
        val node = buildNode(scriptName, source, manifestMap, tier4Scripts)
        val blocked = node.imports.count { it.kind == QazPyDepKind.UNSUPPORTED_3P_BLOCKED }
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "dep_graph_analyze",
            summary = "$scriptName: ${node.imports.size} imports, blocked3p=$blocked, bundled=${integrity.verifiedCount}/${integrity.totalModules}",
            outcome = if (integrity.allVerified && blocked == 0) "OK" else "WARN",
        )
        return QazPyDependencyGraphReport(
            bundledIntegrity = integrity,
            analyzedNodes = listOf(node),
            totalEdges = node.imports.size,
            blocked3pCount = blocked,
        )
    }

    fun scanTier4Workspace(context: Context): QazPyDependencyGraphReport {
        val integrity = QazPythonModuleCatalog.verifyBundledModulesIntegrity(context)
        val manifestMap = QazPythonModuleCatalog.loadManifest(context).associateBy { it.name }
        val files = listTier4PythonFiles(context)
        val tier4Names = files.map { it.nameWithoutExtension }.toSet()
        val nodes = files.map { file ->
            val src = runCatching { file.readText() }.getOrDefault("")
            buildNode(file.name, src, manifestMap, tier4Names)
        }
        val totalEdges = nodes.sumOf { it.imports.size }
        val blocked = nodes.sumOf { n -> n.imports.count { it.kind == QazPyDepKind.UNSUPPORTED_3P_BLOCKED } }
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "dep_graph_workspace_scan",
            summary = "Scanned ${nodes.size} Tier 4 scripts · $totalEdges edges · bundled=${integrity.verifiedCount}/${integrity.totalModules}",
            outcome = if (integrity.allVerified && blocked == 0) "OK" else "WARN",
        )
        return QazPyDependencyGraphReport(
            bundledIntegrity = integrity,
            analyzedNodes = nodes,
            totalEdges = totalEdges,
            blocked3pCount = blocked,
        )
    }

    fun formatDependencyReport(report: QazPyDependencyGraphReport): String = buildString {
        val bi = report.bundledIntegrity
        appendLine("=== QAZ PYTHON DEPENDENCY GRAPH & SHA-256 VERIFIER (Qphase 06) ===")
        appendLine("Bundled QAZ Modules : ${bi.verifiedCount}/${bi.totalModules} SHA-256 verified (allVerified=${bi.allVerified})")
        appendLine("Analyzed Scripts    : ${report.analyzedNodes.size} · Edges=${report.totalEdges} · Blocked3P=${report.blocked3pCount}")
        if (report.analyzedNodes.isEmpty()) {
            appendLine("  (No Tier 4 .py scripts found yet)")
        } else {
            report.analyzedNodes.forEach { node ->
                appendLine("\n[${node.fileName}] (${node.lineCount} lines · sha256=${node.sha256.take(16)})")
                if (node.imports.isEmpty()) {
                    appendLine("  └── (no imports)")
                } else {
                    node.imports.forEachIndexed { idx, edge ->
                        val branch = if (idx == node.imports.lastIndex) "└──" else "├──"
                        val digest = if (edge.verifiedSha256Prefix.isNotEmpty()) " sha256=${edge.verifiedSha256Prefix}" else ""
                        appendLine("  $branch ${edge.targetModule} [${edge.kind.badge}]$digest — ${edge.note}")
                    }
                }
            }
        }
    }

    private fun buildNode(
        fileName: String,
        source: String,
        manifestMap: Map<String, QazPythonModuleSpec>,
        tier4Names: Set<String>,
    ): QazPyScriptIntegrityNode {
        val imported = extractImportedModules(source)
        val edges = imported.map { mod ->
            val qazSpec = manifestMap[mod]
            when {
                qazSpec != null -> QazPyDependencyEdge(
                    sourceFile = fileName,
                    targetModule = mod,
                    kind = QazPyDepKind.QAZ_BUNDLED_MODULE,
                    verifiedSha256Prefix = qazSpec.expectedSha256.take(12),
                    note = "${qazSpec.category.label} (from ${qazSpec.basedOn})",
                )
                mod in QazLanguageAndWorkbenchEngine.PYTHON_SUPPORTED_MODULES -> QazPyDependencyEdge(
                    sourceFile = fileName,
                    targetModule = mod,
                    kind = QazPyDepKind.STDLIB_SUBSET,
                    verifiedSha256Prefix = "builtin",
                    note = "QAZ Python-compatible subset stdlib",
                )
                mod in QazLanguageAndWorkbenchEngine.PYTHON_UNSUPPORTED_3P_PACKAGES -> QazPyDependencyEdge(
                    sourceFile = fileName,
                    targetModule = mod,
                    kind = QazPyDepKind.UNSUPPORTED_3P_BLOCKED,
                    verifiedSha256Prefix = "",
                    note = "Unavailable C-extension package (zero DCL policy)",
                )
                mod in tier4Names -> QazPyDependencyEdge(
                    sourceFile = fileName,
                    targetModule = mod,
                    kind = QazPyDepKind.TIER4_LOCAL_SCRIPT,
                    verifiedSha256Prefix = "tier4",
                    note = "Local Tier 4 workspace module",
                )
                else -> QazPyDependencyEdge(
                    sourceFile = fileName,
                    targetModule = mod,
                    kind = QazPyDepKind.UNKNOWN,
                    verifiedSha256Prefix = "",
                    note = "Not registered in bundled stdlib or Tier 4 workspace",
                )
            }
        }
        return QazPyScriptIntegrityNode(
            fileName = fileName,
            sha256 = sha256Hex(source),
            lineCount = if (source.isEmpty()) 0 else source.count { it == '\n' } + 1,
            imports = edges,
        )
    }

    private fun listTier4PythonFiles(context: Context): List<File> {
        val tier4 = QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE)
        val candidates = mutableListOf<File>()
        listOf(tier4, File(tier4, "notebooks")).forEach { dir ->
            if (dir.isDirectory) {
                dir.listFiles()?.filter { it.isFile && it.extension.equals("py", ignoreCase = true) }
                    ?.let { candidates.addAll(it) }
            }
        }
        return candidates.distinctBy { it.canonicalPath }.sortedBy { it.name }
    }

    private fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
