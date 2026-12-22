package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class QazImportOrigin {
    BUNDLED_QAZ_MODULE,
    BUNDLED_STDLIB,
    TIER4_LOCAL_PACKAGE,
    BLOCKED_POLICY,
    NOT_FOUND,
}

data class QazImportResolutionResult(
    val requestedModule: String,
    val origin: QazImportOrigin,
    val resolvedPath: String?,
    val allowed: Boolean,
    val detail: String,
)

data class QazTier4PackageAuditReport(
    val packagesDir: File,
    val localPackagesFound: List<String>,
    val bundledModulesAvailable: Int,
    val adversarialImportsBlocked: Int,
    val adversarialImportsTotal: Int,
    val cycleDetectionVerified: Boolean,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = bundledModulesAvailable >= 18 &&
            adversarialImportsBlocked == adversarialImportsTotal &&
            cycleDetectionVerified
}

/**
 * QE.0111–QE.0120 [python_pkg]: Tier 4 Virtual Package & Import Resolver Engine.
 *
 * Resolves imports deterministically across bundled QAZ modules, sandboxed stdlib helpers,
 * and canonical Tier 4 `qaz_packages/` virtual packages. Blocks path traversal (`..`),
 * dynamic binary loading (`.so`/`.dex`/`.jar`), detects cyclic local imports, and persists
 * resolution manifests atomically in Tier 1.
 */
object QazTier4PackageResolverEngine {

    private const val AUDIT_FILE = "qe_tier4_package_resolver.json"

    private val BUNDLED_STDLIB_NAMES: Set<String> = setOf(
        "math", "json", "random", "datetime", "time", "hashlib",
        "base64", "uuid", "statistics", "re", "csv", "collections", "itertools",
    )

    private val PROHIBITED_IMPORT_TOKENS: List<String> = listOf(
        "..", "/", "\\", ".so", ".dex", ".jar", ".apk", "ctypes", "subprocess", "cffi",
    )

    fun packagesDir(context: Context): File =
        File(QazTerminalHome.tierDir(context, IsolationTier.TIER_4_PYTHON_STORAGE), "qaz_packages").apply { mkdirs() }

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun sanitizePackageName(raw: String): String =
        raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifEmpty { "qaz_local_pkg" }

    fun scaffoldVirtualPackage(
        context: Context,
        rawPackageName: String,
    ): File {
        val pkgName = sanitizePackageName(rawPackageName)
        val pkgDir = File(packagesDir(context), pkgName).apply { mkdirs() }
        val initFile = File(pkgDir, "__init__.py")
        if (!initFile.isFile) {
            initFile.writeText(
                """
                # QAZ Tier 4 Virtual Package: $pkgName (QE.0111)
                PACKAGE_NAME = "$pkgName"
                VERSION = "1.0.0"
                """.trimIndent() + "\n",
                Charsets.UTF_8,
            )
        }
        val helperFile = File(pkgDir, "helpers.py")
        if (!helperFile.isFile) {
            helperFile.writeText(
                """
                import qaz_math
                def scale_metric(x, factor=2):
                    return qaz_math.clamp(x * factor, 0, 10000)
                """.trimIndent() + "\n",
                Charsets.UTF_8,
            )
        }
        return pkgDir
    }

    fun resolveImport(context: Context, rawModule: String): QazImportResolutionResult {
        val mod = rawModule.trim()
        if (mod.isEmpty()) {
            return QazImportResolutionResult(mod, QazImportOrigin.BLOCKED_POLICY, null, false, "Empty module name rejected")
        }
        val lower = mod.lowercase()
        val forbidden = PROHIBITED_IMPORT_TOKENS.firstOrNull { lower.contains(it) }
        if (forbidden != null) {
            return QazImportResolutionResult(
                requestedModule = mod,
                origin = QazImportOrigin.BLOCKED_POLICY,
                resolvedPath = null,
                allowed = false,
                detail = "Blocked prohibited import token '$forbidden' (zero traversal / zero DCL)",
            )
        }
        if (mod in QazPythonModuleCatalog.QAZ_MODULE_NAMES) {
            return QazImportResolutionResult(
                requestedModule = mod,
                origin = QazImportOrigin.BUNDLED_QAZ_MODULE,
                resolvedPath = "assets/qaz_python_modules/$mod.py",
                allowed = true,
                detail = "Resolved bundled QAZ methodology module '$mod'",
            )
        }
        if (mod in BUNDLED_STDLIB_NAMES) {
            return QazImportResolutionResult(
                requestedModule = mod,
                origin = QazImportOrigin.BUNDLED_STDLIB,
                resolvedPath = "builtin://stdlib/$mod",
                allowed = true,
                detail = "Resolved sandboxed Python stdlib module '$mod'",
            )
        }

        val relSegments = mod.split('.').filter { it.isNotBlank() }
        if (relSegments.isEmpty() || relSegments.any { !it.matches(Regex("^[A-Za-z_][A-Za-z0-9_]*$")) }) {
            return QazImportResolutionResult(
                requestedModule = mod,
                origin = QazImportOrigin.BLOCKED_POLICY,
                resolvedPath = null,
                allowed = false,
                detail = "Invalid Python identifier segment in '$mod'",
            )
        }
        val relBase = "qaz_packages/" + relSegments.joinToString("/")
        val candidates = listOf("$relBase.py", "$relBase/__init__.py")
        for (rel in candidates) {
            val check = QazCanonicalTierContainmentEngine.evaluatePath(
                context = context,
                tier = IsolationTier.TIER_4_PYTHON_STORAGE,
                rawRelativePath = rel,
            )
            if (check.allowed && check.canonicalPath != null) {
                val f = File(check.canonicalPath)
                if (f.isFile) {
                    return QazImportResolutionResult(
                        requestedModule = mod,
                        origin = QazImportOrigin.TIER4_LOCAL_PACKAGE,
                        resolvedPath = "L4/$rel",
                        allowed = true,
                        detail = "Resolved Tier 4 virtual package file L4/$rel",
                    )
                }
            }
        }
        return QazImportResolutionResult(
            requestedModule = mod,
            origin = QazImportOrigin.NOT_FOUND,
            resolvedPath = null,
            allowed = false,
            detail = "Module '$mod' not found in bundled QAZ modules or Tier 4 qaz_packages/",
        )
    }

    /**
     * Pure DFS cycle detector over an import adjacency graph.
     */
    fun detectImportCycle(edges: Map<String, List<String>>): List<String>? {
        val visiting = LinkedHashSet<String>()
        val visited = HashSet<String>()

        fun dfs(node: String): List<String>? {
            if (node in visiting) {
                val cycleStart = visiting.indexOf(node)
                return visiting.toList().drop(cycleStart) + node
            }
            if (node in visited) return null
            visiting.add(node)
            for (next in edges[node].orEmpty()) {
                val found = dfs(next)
                if (found != null) return found
            }
            visiting.remove(node)
            visited.add(node)
            return null
        }

        for (n in edges.keys.sorted()) {
            val found = dfs(n)
            if (found != null) return found
        }
        return null
    }

    fun runPackageResolverAudit(context: Context): QazTier4PackageAuditReport {
        val startNs = System.nanoTime()
        val dir = packagesDir(context)
        scaffoldVirtualPackage(context, "qaz_demo_pkg")

        val localPkgs = dir.listFiles()
            ?.filter { it.isDirectory && File(it, "__init__.py").isFile }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()

        val adversarial = listOf(
            "../etc/passwd",
            "ctypes",
            "subprocess",
            "native_plugin.so",
            "evil.dex",
            "qaz..escape",
        )
        val blockedCount = adversarial.count { !resolveImport(context, it).allowed }

        val localHit = resolveImport(context, "qaz_demo_pkg.helpers").allowed
        val cycleFound = detectImportCycle(
            mapOf(
                "pkg_a" to listOf("pkg_b"),
                "pkg_b" to listOf("pkg_c"),
                "pkg_c" to listOf("pkg_a"),
            ),
        ) != null
        val acyclicClean = detectImportCycle(
            mapOf(
                "qaz_demo_pkg" to listOf("qaz_math"),
                "qaz_math" to emptyList(),
            ),
        ) == null
        val cycleVerified = localHit && cycleFound && acyclicClean

        val payload = JSONObject()
            .put("schema", "qaz-qe-tier4-pkg-resolver-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("localPackages", JSONArray(localPkgs))
            .put("bundledModulesAvailable", QazPythonModuleCatalog.QAZ_MODULE_NAMES.size)
            .put("adversarialBlocked", blockedCount)
            .put("adversarialTotal", adversarial.size)
            .put("cycleDetectionVerified", cycleVerified)
        QazAtomicPersistenceEngine.writeJsonAtomic(auditFile(context), payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0111_tier4_pkg_resolver",
            summary = "Tier 4 resolver: ${localPkgs.size} local pkg(s), $blockedCount/${adversarial.size} attacks blocked, cycleCheck=$cycleVerified",
            outcome = if (blockedCount == adversarial.size && cycleVerified) "OK" else "WARN",
        )
        return QazTier4PackageAuditReport(
            packagesDir = dir,
            localPackagesFound = localPkgs,
            bundledModulesAvailable = QazPythonModuleCatalog.QAZ_MODULE_NAMES.size,
            adversarialImportsBlocked = blockedCount,
            adversarialImportsTotal = adversarial.size,
            cycleDetectionVerified = cycleVerified,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazTier4PackageAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0111–QE.0120) — TIER 4 VIRTUAL PACKAGE RESOLVER ===")
        appendLine("Local   : ${report.localPackagesFound.size} Tier 4 package(s) [${report.localPackagesFound.joinToString()}]")
        appendLine("Bundled : ${report.bundledModulesAvailable} QAZ modules + ${BUNDLED_STDLIB_NAMES.size} stdlib modules")
        appendLine("Guards  : ${report.adversarialImportsBlocked}/${report.adversarialImportsTotal} unsafe/DCL imports blocked · Cycle guard=${report.cycleDetectionVerified}")
        appendLine("Status  : ${if (report.allPassed) "PASS (TIER 4 RESOLVER LOCKED)" else "WARN"} (${report.durationMicros}us)")
        append("Usage   : qaz-qe-pypkg [audit | resolve <module> | scaffold <pkg_name>]")
    }
}
