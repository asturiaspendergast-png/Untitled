package com.example.qaz.engines

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class QazStdlibParityVector(
    val moduleName: String,
    val checkId: String,
    val isEdgeCase: Boolean,
    val passed: Boolean,
    val detail: String,
)

data class QazStdlibParityAuditReport(
    val vectors: List<QazStdlibParityVector>,
    val manifestModulesVerified: Int,
    val totalManifestModules: Int,
    val auditFile: File,
    val durationMicros: Long,
) {
    val passedCount: Int get() = vectors.count { it.passed }
    val edgeCasesPassed: Int get() = vectors.count { it.isEdgeCase && it.passed }
    val edgeCasesTotal: Int get() = vectors.count { it.isEdgeCase }
    val allPassed: Boolean get() = vectors.isNotEmpty() && vectors.all { it.passed } && manifestModulesVerified == totalManifestModules
}

/**
 * QE.0101–QE.0110 [python_stdlib]: QAZ Stdlib Module Parity & Edge-Case Coverage Engine.
 *
 * Exercises all 12 QAZ methodology stdlib modules (`qaz_sys`, `qaz_os`, `qaz_pathlib`,
 * `qaz_json`, `qaz_math`, `qaz_hashlib`, `qaz_datetime`, `qaz_collections`, `qaz_re`,
 * `qaz_statistics`, `qaz_base64`, `qaz_security`) across both nominal parity checks and
 * fail-closed boundary/adversarial edge cases, persisting atomic Tier 1 audit telemetry.
 */
object QazPythonStdlibParityEngine {

    private const val AUDIT_FILE = "qe_python_stdlib_parity.json"

    val STDLIB_MODULE_NAMES: List<String> = listOf(
        "qaz_sys",
        "qaz_os",
        "qaz_pathlib",
        "qaz_json",
        "qaz_math",
        "qaz_hashlib",
        "qaz_datetime",
        "qaz_collections",
        "qaz_re",
        "qaz_statistics",
        "qaz_base64",
        "qaz_security",
    )

    private fun auditFile(context: Context): File =
        File(QazAtomicPersistenceEngine.evolutionDir(context), AUDIT_FILE)

    fun runParityAudit(
        context: Context,
        filterModule: String? = null,
    ): QazStdlibParityAuditReport {
        val startNs = System.nanoTime()
        val filter = filterModule?.trim()?.lowercase().orEmpty()
        val integrity = QazPythonModuleCatalog.verifyBundledModulesIntegrity(context)

        val allVectors = mutableListOf<QazStdlibParityVector>()

        fun check(module: String, id: String, edge: Boolean, block: () -> Pair<Boolean, String>) {
            if (filter.isNotEmpty() && !module.equals(filter, ignoreCase = true)) return
            val (ok, detail) = runCatching(block).getOrElse { false to "Unhandled error: ${it.message}" }
            allVectors += QazStdlibParityVector(module, id, edge, ok, detail)
        }

        // 1. qaz_sys
        check("qaz_sys", "sys_version_truth", false) {
            val res = QazPythonModuleCatalog.dispatch("qaz_sys", "verify_version", emptyList(), context) as Map<*, *>
            val ok = res["passed"] == true
            ok to "verify_version passed=$ok"
        }
        check("qaz_sys", "sys_unknown_attr_rejected", true) {
            val failed = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_sys", "nonexistent_symbol", emptyList(), context)
            }.isFailure
            failed to "Unknown attribute rejected fail-closed=$failed"
        }

        // 2. qaz_os
        check("qaz_os", "os_rootless_uname", false) {
            val rootless = QazPythonModuleCatalog.dispatch("qaz_os", "is_rootless", emptyList(), context) == true
            val norm = QazPythonModuleCatalog.dispatch("qaz_os", "normpath", listOf("notes/./alpha/spec.md"), context)
            val ok = rootless && norm == "notes/alpha/spec.md"
            ok to "rootless=$rootless norm=$norm"
        }
        check("qaz_os", "os_normpath_blocks_traversal", true) {
            val blocked = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_os", "normpath", listOf("notes/../../etc/passwd"), context)
            }.isFailure
            blocked to "Traversal '..' rejected=$blocked"
        }

        // 3. qaz_pathlib
        check("qaz_pathlib", "pathlib_join_stem_suffix", false) {
            val joined = QazPythonModuleCatalog.dispatch("qaz_pathlib", "safe_join", listOf("notebooks", "demo.py"), context)
            val stem = QazPythonModuleCatalog.dispatch("qaz_pathlib", "stem", listOf("notebooks/demo.py"), context)
            val suffix = QazPythonModuleCatalog.dispatch("qaz_pathlib", "suffix", listOf("notebooks/demo.py"), context)
            val ok = joined == "notebooks/demo.py" && stem == "demo" && suffix == ".py"
            ok to "join=$joined stem=$stem suffix=$suffix"
        }
        check("qaz_pathlib", "pathlib_blocks_dcl_and_escape", true) {
            val dclUnsafe = QazPythonModuleCatalog.dispatch("qaz_pathlib", "is_safe", listOf("plugins/evil.dex"), context) == false
            val joinBlocked = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_pathlib", "safe_join", listOf("notebooks", "../escape.py"), context)
            }.isFailure
            (dclUnsafe && joinBlocked) to "dclBlocked=$dclUnsafe escapeBlocked=$joinBlocked"
        }

        // 4. qaz_json
        check("qaz_json", "json_validate_and_keys", false) {
            val valid = QazPythonModuleCatalog.dispatch("qaz_json", "validate", listOf("""{"a":1,"b":2}"""), context) == true
            val keys = QazPythonModuleCatalog.dispatch("qaz_json", "keys", listOf("""{"a":1,"b":2}"""), context) as List<*>
            (valid && keys.containsAll(listOf("a", "b"))) to "valid=$valid keys=$keys"
        }
        check("qaz_json", "json_malformed_rejected", true) {
            val invalid = QazPythonModuleCatalog.dispatch("qaz_json", "validate", listOf("{broken_json"), context) == false
            invalid to "Malformed JSON rejected=$invalid"
        }

        // 5. qaz_math
        check("qaz_math", "math_gcd_factorial_hypot", false) {
            val g = QazPythonModuleCatalog.dispatch("qaz_math", "gcd", listOf(144L, 60L), context)
            val f = QazPythonModuleCatalog.dispatch("qaz_math", "factorial", listOf(6L), context)
            val h = QazPythonModuleCatalog.dispatch("qaz_math", "hypot", listOf(3.0, 4.0), context) as Double
            val ok = g == 12L && f == 720L && kotlin.math.abs(h - 5.0) < 1e-6
            ok to "gcd=$g fact=$f hypot=$h"
        }
        check("qaz_math", "math_factorial_overflow_bounded", true) {
            val bounded = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_math", "factorial", listOf(99L), context)
            }.isFailure
            val negBounded = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_math", "factorial", listOf(-1L), context)
            }.isFailure
            (bounded && negBounded) to "overflowBlocked=$bounded negativeBlocked=$negBounded"
        }

        // 6. qaz_hashlib
        check("qaz_hashlib", "hashlib_sha256_hmac_compare", false) {
            val h = QazPythonModuleCatalog.dispatch("qaz_hashlib", "sha256", listOf("qaz-era2"), context).toString()
            val mac = QazPythonModuleCatalog.dispatch("qaz_hashlib", "hmac_sha256", listOf("k", "msg"), context).toString()
            val eq = QazPythonModuleCatalog.dispatch("qaz_hashlib", "compare_digest", listOf(h, h), context) == true
            val neq = QazPythonModuleCatalog.dispatch("qaz_hashlib", "compare_digest", listOf(h, "0".repeat(64)), context) == false
            val ok = h.length == 64 && mac.length == 64 && eq && neq
            ok to "shaLen=${h.length} hmacLen=${mac.length} ctEq=$eq ctNeq=$neq"
        }

        // 7. qaz_datetime
        check("qaz_datetime", "datetime_iso_and_epoch", false) {
            val iso = QazPythonModuleCatalog.dispatch("qaz_datetime", "utc_now", emptyList(), context).toString()
            val epoch = (QazPythonModuleCatalog.dispatch("qaz_datetime", "epoch_sec", emptyList(), context) as Number).toLong()
            val ok = iso.contains("T") && epoch > 1_700_000_000L
            ok to "utc=$iso epoch=$epoch"
        }

        // 8. qaz_collections
        check("qaz_collections", "collections_dedupe_and_chunk", false) {
            val deduped = QazPythonModuleCatalog.dispatch("qaz_collections", "dedupe", listOf(listOf("a", "b", "a", "c")), context) as List<*>
            val chunked = QazPythonModuleCatalog.dispatch("qaz_collections", "chunk", listOf(listOf(1, 2, 3, 4, 5), 2), context) as List<*>
            val ok = deduped == listOf("a", "b", "c") && chunked.size == 3
            ok to "deduped=$deduped chunks=${chunked.size}"
        }

        // 9. qaz_re
        check("qaz_re", "re_findall_and_redact", false) {
            val found = QazPythonModuleCatalog.dispatch("qaz_re", "findall", listOf("[0-9]+", "QE0101-0110"), context) as List<*>
            val red = QazPythonModuleCatalog.dispatch("qaz_re", "redact_secrets", listOf("Bearer tok_secret_987654"), context).toString()
            val ok = found.size == 2 && !red.contains("tok_secret_987654")
            ok to "matches=$found redactedClean=${!red.contains("tok_secret_987654")}"
        }

        // 10. qaz_statistics
        check("qaz_statistics", "statistics_summary_nominal", false) {
            val s = QazPythonModuleCatalog.dispatch("qaz_statistics", "summary", listOf(listOf(10, 20, 30, 40)), context) as Map<*, *>
            val ok = s["count"] == 4L && s["mean"] == 25.0 && s["median"] == 25.0
            ok to "summary=$s"
        }
        check("qaz_statistics", "statistics_empty_list_rejected", true) {
            val rejected = runCatching {
                QazPythonModuleCatalog.dispatch("qaz_statistics", "summary", listOf(emptyList<Any>()), context)
            }.isFailure
            rejected to "Empty statistics input rejected=$rejected"
        }

        // 11. qaz_base64
        check("qaz_base64", "base64_roundtrip", false) {
            val enc = QazPythonModuleCatalog.dispatch("qaz_base64", "encode", listOf("QAZ-GEMSTONE"), context).toString()
            val dec = QazPythonModuleCatalog.dispatch("qaz_base64", "decode", listOf(enc), context).toString()
            val ok = dec == "QAZ-GEMSTONE"
            ok to "enc=$enc dec=$dec"
        }

        // 12. qaz_security
        check("qaz_security", "security_token_and_audit_path", false) {
            val tok = QazPythonModuleCatalog.dispatch("qaz_security", "token_hex", listOf(16), context).toString()
            val bad = QazPythonModuleCatalog.dispatch("qaz_security", "audit_path", listOf("../secret.so"), context) as Map<*, *>
            val ok = tok.length == 32 && bad["safe"] == false
            ok to "tokenLen=${tok.length} badBlocked=${bad["safe"] == false}"
        }

        val file = auditFile(context)
        val payload = JSONObject()
            .put("schema", "qaz-qe-python-stdlib-parity-v1")
            .put("auditedAtMs", System.currentTimeMillis())
            .put("manifestVerified", integrity.verifiedCount)
            .put("manifestTotal", integrity.totalModules)
            .put("passedVectors", allVectors.count { it.passed })
            .put("totalVectors", allVectors.size)
            .put(
                "vectors",
                JSONArray().apply {
                    allVectors.forEach { v ->
                        put(
                            JSONObject()
                                .put("module", v.moduleName)
                                .put("checkId", v.checkId)
                                .put("edgeCase", v.isEdgeCase)
                                .put("passed", v.passed)
                                .put("detail", v.detail)
                        )
                    }
                }
            )
        QazAtomicPersistenceEngine.writeJsonAtomic(file, payload)

        val micros = ((System.nanoTime() - startNs) / 1_000L).coerceAtLeast(1L)
        QazSubsystemEventBus.publish(
            domain = QazEventDomain.PYTHON,
            action = "qe0101_stdlib_parity_audit",
            summary = "Stdlib parity: ${allVectors.count { it.passed }}/${allVectors.size} vectors PASSED · manifest ${integrity.verifiedCount}/${integrity.totalModules}",
            outcome = if (allVectors.all { it.passed } && integrity.allVerified) "OK" else "WARN",
        )
        return QazStdlibParityAuditReport(
            vectors = allVectors,
            manifestModulesVerified = integrity.verifiedCount,
            totalManifestModules = integrity.totalModules,
            auditFile = file,
            durationMicros = micros,
        )
    }

    fun formatCliReport(report: QazStdlibParityAuditReport): String = buildString {
        appendLine("=== Q EVOLUTION ERA 2 (QE.0101–QE.0110) — QAZ PYTHON STDLIB PARITY ===")
        appendLine("Result   : ${report.passedCount}/${report.vectors.size} vectors PASSED (edge cases ${report.edgeCasesPassed}/${report.edgeCasesTotal}) · ${report.durationMicros}us")
        appendLine("Manifest : ${report.manifestModulesVerified}/${report.totalManifestModules} bundled .py assets SHA-256 verified")
        report.vectors.take(8).forEach { v ->
            val tag = if (v.passed) "[PASS]" else "[FAIL]"
            val kind = if (v.isEdgeCase) "EDGE" else "CORE"
            appendLine("  $tag [$kind] ${v.moduleName}.${v.checkId} — ${v.detail}")
        }
        if (report.vectors.size > 8) {
            appendLine("  … +${report.vectors.size - 8} more verified vector(s)")
        }
        appendLine("Status   : ${if (report.allPassed) "PASS (STDLIB PARITY LOCKED)" else "WARN"}")
        append("Usage    : qaz-qe-pystdlib [audit | module <qaz_name>]")
    }
}
