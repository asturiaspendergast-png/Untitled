package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.json.JSONObject
import java.io.File

data class QazQeCppDiagnostic(
    val file: String,
    val line: Int,
    val severity: String,
    val ruleId: String,
    val message: String,
)

data class QazQeCppProjectAnalysis(
    val fileCount: Int,
    val includeEdges: List<Pair<String, String>>,
    val includeCycleDetected: Boolean,
    val cpp20FeaturesDetected: List<String>,
    val diagnostics: List<QazQeCppDiagnostic>,
) {
    val errorCount: Int get() = diagnostics.count { it.severity == "ERROR" }
    val warningCount: Int get() = diagnostics.count { it.severity == "WARN" }
    val clean: Boolean get() = errorCount == 0 && !includeCycleDetected
}

data class QazQeCppAuditReport(
    val cleanProjectPassed: Boolean,
    val ubUnsafeCallsCaught: Boolean,
    val dclShellExecBlocked: Boolean,
    val includeCycleDetected: Boolean,
    val cpp20FeaturesVerified: Boolean,
    val exportedReportFile: String,
    val durationMicros: Long,
) {
    val allPassed: Boolean
        get() = cleanProjectPassed &&
            ubUnsafeCallsCaught &&
            dclShellExecBlocked &&
            includeCycleDetected &&
            cpp20FeaturesVerified
}

/**
 * QE.0261–QE.0270 [cpp_sandbox]: C++20 Sandbox Multi-File Safety Analysis & Diagnostics Engine.
 *
 * Pure-Kotlin C++20 multi-file `#include` graph analyzer with DFS cycle detection, UB/memory-safety
 * rule scanner (`strcpy`/`gets`/`sprintf`, raw `new` without RAII), zero-DCL/zero-shell-escape guard
 * (`system`, `popen`, `dlopen`), and Tier 3 Markdown diagnostics exporter.
 */
object QazCpp20SafetyDiagnosticsEngine {

    const val SCHEMA_VERSION: String = "qaz-qe-cpp20-v1"
    const val REPORT_RELATIVE_PATH: String = "reports/qe_cpp20_diagnostics.md"
    private const val AUDIT_FILE = "qe_cpp20_safety_audit.json"

    private val INCLUDE_REGEX = Regex("""^\s*#include\s+"([^"]+)"""")

    private val POLICY_RULES: List<Triple<String, String, Regex>> = listOf(
        Triple("CPP-SEC-001", "ERROR", Regex("""\b(system|popen|execve|dlopen|dlsym)\s*\(""")),
        Triple("CPP-UB-001", "ERROR", Regex("""\b(gets|strcpy|strcat|sprintf|vsprintf)\s*\(""")),
        Triple("CPP-MEM-002", "WARN", Regex("""\bnew\s+[A-Za-z_][A-Za-z0-9_:<>]*\s*(\(|\[)""")),
        Triple("CPP-UB-003", "WARN", Regex("""\breinterpret_cast\s*<""")),
    )

    private val CPP20_FEATURE_MARKERS: Map<String, Regex> = mapOf(
        "std::span" to Regex("""\bstd::span\b"""),
        "constexpr" to Regex("""\bconstexpr\b"""),
        "concepts" to Regex("""\b(concept|requires)\b"""),
        "std::ranges" to Regex("""\bstd::ranges\b"""),
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun analyzeFiles(files: Map<String, String>): QazQeCppProjectAnalysis {
        val edges = mutableListOf<Pair<String, String>>()
        val adj = mutableMapOf<String, MutableList<String>>()
        val diagnostics = mutableListOf<QazQeCppDiagnostic>()
        val features = linkedSetOf<String>()

        files.forEach { (fileName, content) ->
            val neighbors = adj.getOrPut(fileName) { mutableListOf() }
            content.lines().forEachIndexed { idx, line ->
                val lineNo = idx + 1
                INCLUDE_REGEX.find(line)?.let { m ->
                    val target = m.groupValues[1].trim()
                    if (target.contains("..") || target.startsWith("/")) {
                        diagnostics += QazQeCppDiagnostic(
                            file = fileName,
                            line = lineNo,
                            severity = "ERROR",
                            ruleId = "CPP-PATH-001",
                            message = "Disallowed parent/absolute #include path '$target'",
                        )
                    } else {
                        edges += fileName to target
                        neighbors += target
                    }
                }
                for ((ruleId, sev, regex) in POLICY_RULES) {
                    if (regex.containsMatchIn(line)) {
                        val msg = when (ruleId) {
                            "CPP-SEC-001" -> "Prohibited shell/DCL call in rootless sandbox"
                            "CPP-UB-001" -> "Unsafe unbounded C string function; use std::string / std::format"
                            "CPP-MEM-002" -> "Raw heap allocation; prefer std::unique_ptr or std::vector"
                            else -> "Low-level reinterpret_cast requires explicit bounds review"
                        }
                        diagnostics += QazQeCppDiagnostic(fileName, lineNo, sev, ruleId, msg)
                    }
                }
                CPP20_FEATURE_MARKERS.forEach { (feat, regex) ->
                    if (regex.containsMatchIn(line)) features += feat
                }
            }
        }

        val hasCycle = detectCycle(adj)
        if (hasCycle) {
            diagnostics += QazQeCppDiagnostic(
                file = "<include-graph>",
                line = 1,
                severity = "ERROR",
                ruleId = "CPP-INC-CYCLE",
                message = "Circular #include dependency cycle detected across project headers",
            )
        }

        return QazQeCppProjectAnalysis(
            fileCount = files.size,
            includeEdges = edges,
            includeCycleDetected = hasCycle,
            cpp20FeaturesDetected = features.toList(),
            diagnostics = diagnostics,
        )
    }

    fun runSafetyDiagnosticsAudit(context: Context): QazQeCppAuditReport {
        val startNs = System.nanoTime()

        // 1. Clean modern C++20 multi-file project
        val cleanProject = mapOf(
            "include/vec_math.hpp" to """
                #pragma once
                #include <span>
                template <typename T>
                concept Numeric = requires(T a, T b) { a + b; };
                constexpr int dot_sum(std::span<const int> vals) {
                    int total = 0;
                    for (int v : vals) total += v;
                    return total;
                }
            """.trimIndent(),
            "src/main.cpp" to """
                #include "include/vec_math.hpp"
                #include <array>
                int main() {
                    constexpr std::array<int, 3> a{2, 4, 6};
                    return dot_sum(a) == 12 ? 0 : 1;
                }
            """.trimIndent(),
        )
        val cleanRes = analyzeFiles(cleanProject)
        val cleanOk = cleanRes.clean && cleanRes.cpp20FeaturesDetected.containsAll(listOf("std::span", "constexpr", "concepts"))

        // 2. UB & raw-pointer unsafe C calls caught
        val ubRes = analyzeFiles(
            mapOf(
                "src/unsafe.cpp" to "void f(char* dst, const char* src) { strcpy(dst, src); int* p = new int(7); }",
            ),
        )
        val ubOk = ubRes.diagnostics.any { it.ruleId == "CPP-UB-001" } && ubRes.diagnostics.any { it.ruleId == "CPP-MEM-002" }

        // 3. Zero-DCL / shell escape blocked
        val secRes = analyzeFiles(
            mapOf(
                "src/escape.cpp" to "void run() { dlopen(\"evil.so\", 1); system(\"id\"); }",
            ),
        )
        val secOk = secRes.diagnostics.count { it.ruleId == "CPP-SEC-001" } == 1 && !secRes.clean

        // 4. Circular #include detection
        val cycleRes = analyzeFiles(
            mapOf(
                "a.hpp" to "#include \"b.hpp\"",
                "b.hpp" to "#include \"a.hpp\"",
            ),
        )
        val cycleOk = cycleRes.includeCycleDetected

        val reportMd = buildString {
            appendLine("# QAZ GEMSTONE — C++20 Safety Diagnostics Report (QE.0261–QE.0270)")
            appendLine()
            appendLine("- Clean C++20 Multi-File Project: **${if (cleanOk) "PASS" else "FAIL"}** (`${cleanRes.cpp20FeaturesDetected.joinToString()}`)")
            appendLine("- UB / Unsafe C String Rules: **${if (ubOk) "CAUGHT" else "MISS"}**")
            appendLine("- Zero-DCL / Shell Exec Guard (`dlopen`/`system`): **${if (secOk) "BLOCKED" else "MISS"}**")
            appendLine("- Include Cycle Detection: **${if (cycleOk) "DETECTED" else "MISS"}**")
        }
        val reportFile = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), REPORT_RELATIVE_PATH)
        QazAtomicPersistenceEngine.writeTextAtomic(reportFile, reportMd)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazAtomicPersistenceEngine.writeJsonAtomic(
            auditFile(context),
            JSONObject()
                .put("schema", SCHEMA_VERSION)
                .put("cleanProjectPassed", cleanOk)
                .put("ubUnsafeCallsCaught", ubOk)
                .put("dclShellExecBlocked", secOk)
                .put("includeCycleDetected", cycleOk)
                .put("cpp20Features", cleanRes.cpp20FeaturesDetected.joinToString(","))
                .put("updatedAtMs", System.currentTimeMillis()),
        )

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.TERMINAL,
            action = "qe0261_cpp20_safety_audit",
            summary = "C++20 safety audit: clean=$cleanOk, ubCaught=$ubOk, dclBlocked=$secOk, cycleGuard=$cycleOk",
            outcome = if (cleanOk && ubOk && secOk && cycleOk) "OK" else "WARN",
        )

        return QazQeCppAuditReport(
            cleanProjectPassed = cleanOk,
            ubUnsafeCallsCaught = ubOk,
            dclShellExecBlocked = secOk,
            includeCycleDetected = cycleOk,
            cpp20FeaturesVerified = cleanRes.cpp20FeaturesDetected.size >= 3,
            exportedReportFile = REPORT_RELATIVE_PATH,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazQeCppAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 3 (QE.0261–QE.0270) — C++20 SAFETY & DIAGNOSTICS ===")
        appendLine("Analysis   : CleanProject=${report.cleanProjectPassed} · C++20Features=${report.cpp20FeaturesVerified}")
        appendLine("Guards     : UB/UnsafeCaught=${report.ubUnsafeCallsCaught} · ZeroDCL/ShellBlocked=${report.dclShellExecBlocked} · CycleGuard=${report.includeCycleDetected}")
        appendLine("Report     : L3/${report.exportedReportFile} · Status=${if (report.allPassed) "PASS" else "WARN"} (${report.durationMicros}us)")
        append("Usage      : qaz-qe-cpp [audit | scan <snippet>]")
    }

    private fun detectCycle(adj: Map<String, List<String>>): Boolean {
        val state = mutableMapOf<String, Int>() // 0=unvisited, 1=visiting, 2=done
        fun dfs(node: String): Boolean {
            state[node] = 1
            for (next in adj[node].orEmpty()) {
                val st = state[next] ?: 0
                if (st == 1) return true
                if (st == 0 && dfs(next)) return true
            }
            state[node] = 2
            return false
        }
        return adj.keys.any { k -> (state[k] ?: 0) == 0 && dfs(k) }
    }
}
