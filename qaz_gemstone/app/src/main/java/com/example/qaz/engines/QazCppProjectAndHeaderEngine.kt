package com.example.qaz.engines

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import java.io.File
import java.util.Locale

enum class QazCppProjectTemplate(
    val id: String,
    val title: String,
    val description: String,
) {
    MATH_VECTOR("math_vector", "C++20 Vec3 & Dot Product", "Header-separated constexpr 3D vector library + runner"),
    RING_BUFFER("ring_buffer", "Fixed Ring Buffer", "Zero-allocation circular buffer template with bounds checks"),
    HASH_BENCH("hash_bench", "FNV-1a Checksum Sandbox", "Deterministic C++20 constexpr string hasher"),
}

data class QazCppSafetyFinding(
    val file: String,
    val line: Int,
    val ruleId: String,
    val severity: String,
    val message: String,
)

data class QazCppProjectAnalysisReport(
    val projectDirName: String,
    val headerFiles: List<String>,
    val sourceFiles: List<String>,
    val resolvedIncludes: List<String>,
    val missingIncludes: List<String>,
    val cycleDetected: Boolean,
    val safetyFindings: List<QazCppSafetyFinding>,
) {
    val cleanBuildReady: Boolean
        get() = missingIncludes.isEmpty() && !cycleDetected && safetyFindings.none { it.severity == "ERROR" }
}

/**
 * Qphase 34: C++20 Sandbox Multi-File Project Templates & Header Analyzer.
 *
 * Scaffolds multi-file Tier 3 C++20 projects (`include/` headers and `src/` sources), resolves local
 * `#include "..."` dependency graphs with cycle detection, and performs expanded UB/bounds/policy
 * safety analysis (zero native binary compilation or dynamic `.so` loading).
 */
object QazCppProjectAndHeaderEngine {

    private const val PROJECTS_SUBDIR = "cpp_projects"

    fun scaffoldProject(
        context: Context,
        projectName: String,
        template: QazCppProjectTemplate = QazCppProjectTemplate.MATH_VECTOR,
    ): File {
        val slug = projectName.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_-]+"), "_").ifBlank { template.id }
        val root = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), "$PROJECTS_SUBDIR/$slug")
        val incDir = File(root, "include").apply { mkdirs() }
        val srcDir = File(root, "src").apply { mkdirs() }

        when (template) {
            QazCppProjectTemplate.MATH_VECTOR -> {
                File(incDir, "vec3.hpp").writeText(
                    """
                    #pragma once
                    #include <cmath>
                    namespace qaz {
                    struct Vec3 {
                        double x, y, z;
                        constexpr double dot(const Vec3& o) const noexcept { return x*o.x + y*o.y + z*o.z; }
                    };
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
                File(srcDir, "main.cpp").writeText(
                    """
                    #include <iostream>
                    #include "vec3.hpp"
                    int main() {
                        constexpr qaz::Vec3 a{1.0, 2.0, 3.0};
                        constexpr qaz::Vec3 b{4.0, 5.0, 6.0};
                        std::cout << "dot=" << a.dot(b) << "\n";
                        return 0;
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
            }
            QazCppProjectTemplate.RING_BUFFER -> {
                File(incDir, "ring_buffer.hpp").writeText(
                    """
                    #pragma once
                    #include <array>
                    #include <cstddef>
                    namespace qaz {
                    template <typename T, std::size_t N>
                    class RingBuffer {
                        std::array<T, N> buf_{};
                        std::size_t head_{0};
                    public:
                        void push(const T& v) noexcept { buf_[head_ % N] = v; ++head_; }
                        std::size_t count() const noexcept { return head_ < N ? head_ : N; }
                    };
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
                File(srcDir, "main.cpp").writeText(
                    """
                    #include <iostream>
                    #include "ring_buffer.hpp"
                    int main() {
                        qaz::RingBuffer<int, 8> rb;
                        rb.push(42);
                        std::cout << "count=" << rb.count() << "\n";
                        return 0;
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
            }
            QazCppProjectTemplate.HASH_BENCH -> {
                File(incDir, "fnv1a.hpp").writeText(
                    """
                    #pragma once
                    #include <cstdint>
                    #include <string_view>
                    namespace qaz {
                    constexpr std::uint64_t fnv1a64(std::string_view s) noexcept {
                        std::uint64_t h = 14695981039346656037ULL;
                        for (unsigned char c : s) { h ^= c; h *= 1099511628211ULL; }
                        return h;
                    }
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
                File(srcDir, "main.cpp").writeText(
                    """
                    #include <iostream>
                    #include "fnv1a.hpp"
                    int main() {
                        constexpr auto h = qaz::fnv1a64("QAZ_GEMSTONE");
                        std::cout << "fnv1a=" << h << "\n";
                        return 0;
                    }
                    """.trimIndent() + "\n",
                    Charsets.UTF_8,
                )
            }
        }

        File(root, "qaz_cpp_project.json").writeText(
            """{"schema":"qaz.cpp20.project.v1","name":"$slug","standard":"c++20","template":"${template.id}"}""",
            Charsets.UTF_8,
        )
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "cpp_scaffold",
            summary = "Scaffolded Tier 3 C++20 project '$slug' (${template.id})",
            outcome = "OK",
        )
        return root
    }

    fun analyzeProject(projectRoot: File): QazCppProjectAnalysisReport {
        val allFiles = projectRoot.walkTopDown().filter { it.isFile }.toList()
        val headers = allFiles.filter { it.extension in setOf("h", "hpp") }
        val sources = allFiles.filter { it.extension in setOf("cpp", "cc", "cxx") }
        val codeFiles = headers + sources

        val includeRegex = Regex("""^\s*#include\s+"([^"]+)"""")
        val resolved = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val adjacency = mutableMapOf<String, MutableList<String>>()
        val findings = mutableListOf<QazCppSafetyFinding>()

        val headerLookup = headers.associateBy { it.name }

        codeFiles.forEach { file ->
            val rel = file.relativeTo(projectRoot).path.replace('\\', '/')
            val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            lines.forEachIndexed { idx, line ->
                val ln = idx + 1
                val m = includeRegex.find(line)
                if (m != null) {
                    val incName = m.groupValues[1]
                    val direct = File(file.parentFile, incName)
                    val inInclude = File(File(projectRoot, "include"), incName)
                    val matched = when {
                        direct.isFile -> direct
                        inInclude.isFile -> inInclude
                        headerLookup[incName] != null -> headerLookup[incName]
                        else -> null
                    }
                    if (matched != null) {
                        val targetRel = matched.relativeTo(projectRoot).path.replace('\\', '/')
                        resolved += "$rel -> $targetRel"
                        adjacency.getOrPut(rel) { mutableListOf() }.add(targetRel)
                    } else {
                        missing += "$rel:$ln -> \"$incName\""
                    }
                }
                // UB / Bounds / Policy safety rules
                if (Regex("""\b(gets|strcpy|strcat|sprintf)\s*\(""").containsMatchIn(line)) {
                    findings += QazCppSafetyFinding(rel, ln, "QAZ-CPP-UB01", "ERROR", "Unbounded C buffer function detected; use std::string / std::span / snprintf.")
                }
                if (Regex("""\b(system|popen|dlopen)\s*\(""").containsMatchIn(line)) {
                    findings += QazCppSafetyFinding(rel, ln, "QAZ-CPP-SEC01", "ERROR", "Disallowed shell/dynamic-loader call inside rootless C++20 sandbox.")
                }
                if (Regex("""\bnew\s+[A-Za-z_].*\[""").containsMatchIn(line)) {
                    findings += QazCppSafetyFinding(rel, ln, "QAZ-CPP-MEM01", "WARN", "Raw heap array allocation; prefer std::vector or std::array.")
                }
            }
        }

        val cycle = detectCycle(adjacency)
        return QazCppProjectAnalysisReport(
            projectDirName = projectRoot.name,
            headerFiles = headers.map { it.relativeTo(projectRoot).path.replace('\\', '/') }.sorted(),
            sourceFiles = sources.map { it.relativeTo(projectRoot).path.replace('\\', '/') }.sorted(),
            resolvedIncludes = resolved.sorted(),
            missingIncludes = missing.sorted(),
            cycleDetected = cycle,
            safetyFindings = findings,
        )
    }

    fun formatCliReport(report: QazCppProjectAnalysisReport): String = buildString {
        appendLine("=== QAZ C++20 SANDBOX PROJECT & HEADER ANALYZER (Qphase 34) ===")
        appendLine("Project  : ${report.projectDirName} · Ready=${report.cleanBuildReady}")
        appendLine("Files    : ${report.headerFiles.size} header(s), ${report.sourceFiles.size} source(s)")
        appendLine("Includes : ${report.resolvedIncludes.size} resolved · ${report.missingIncludes.size} missing · Cycle=${report.cycleDetected}")
        if (report.missingIncludes.isNotEmpty()) {
            report.missingIncludes.forEach { appendLine("  [MISSING] $it") }
        }
        if (report.safetyFindings.isNotEmpty()) {
            report.safetyFindings.forEach { f ->
                appendLine("  [${f.severity} ${f.ruleId}] ${f.file}:${f.line} — ${f.message}")
            }
        }
        append("Usage: qaz-cpp-proj [scaffold <name> [math_vector|ring_buffer|hash_bench]|analyze <name>]")
    }

    private fun detectCycle(adj: Map<String, List<String>>): Boolean {
        val visiting = mutableSetOf<String>()
        val visited = mutableSetOf<String>()
        fun dfs(node: String): Boolean {
            if (node in visiting) return true
            if (node in visited) return false
            visiting += node
            for (next in adj[node].orEmpty()) {
                if (dfs(next)) return true
            }
            visiting -= node
            visited += node
            return false
        }
        return adj.keys.any { dfs(it) }
    }
}
