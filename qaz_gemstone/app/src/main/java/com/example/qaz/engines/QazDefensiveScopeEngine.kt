package com.example.qaz.engines

import java.io.File
import java.security.MessageDigest

enum class QazFindingSeverity(val rank: Int, val label: String) {
    CRITICAL(4, "CRITICAL"),
    HIGH(3, "HIGH"),
    MEDIUM(2, "MEDIUM"),
    LOW(1, "LOW"),
    INFO(0, "INFO"),
}

/**
 * Checksummed workspace authorization manifest (CY-01).
 * Restricts defensive security tools strictly to explicitly authorized app-owned local directories
 * and synthetic localhost lab endpoints — never arbitrary external hosts or privileged OS paths.
 */
data class QazScopeManifest(
    val manifestId: String,
    val workspaceId: String,
    val authorizedCanonicalRoots: List<String>,
    val allowedLoopbackHosts: Set<String> = setOf("127.0.0.1", "localhost", "::1"),
    val createdAtMs: Long,
    val sha256Checksum: String,
)

data class QazDefensiveFinding(
    val ruleId: String,
    val title: String,
    val severity: QazFindingSeverity,
    val filePath: String,
    val lineNumber: Int,
    val evidenceRedacted: String,
    val rationale: String,
    val remediation: String,
    val confidence: String,
)

data class QazDefensiveScanReport(
    val manifestId: String,
    val targetRoot: String,
    val scopeVerified: Boolean,
    val filesScanned: Int,
    val findings: List<QazDefensiveFinding>,
    val rejectedReason: String? = null,
    val scannedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Wave 7 — Authorized Local Defensive Security & Static Hardening Lab Engine (CY-01, CY-02, CY-04).
 *
 * Strictly defensive, offline-by-default, Play-policy compliant:
 * - Zero remote target discovery, credential attacks, raw packet capture, or device-sandbox bypass.
 * - Revalidates ScopeManifest integrity before every scan.
 * - Redacts secrets before attaching line evidence or exporting Markdown reports.
 */
object QazDefensiveScopeEngine {

    private val scannableExtensions = setOf(
        "kt", "java", "py", "xml", "json", "properties", "gradle", "kts", "yml", "yaml", "env", "txt", "sh", "md", "js", "ts",
    )

    private data class StaticRule(
        val id: String,
        val title: String,
        val severity: QazFindingSeverity,
        val pattern: Regex,
        val rationale: String,
        val remediation: String,
        val confidence: String,
    )

    private val staticRules: List<StaticRule> = listOf(
        StaticRule(
            id = "SEC-SECRET-001",
            title = "Hardcoded Credential or API Token",
            severity = QazFindingSeverity.CRITICAL,
            pattern = Regex("""(?i)(api[_-]?key|secret[_-]?key|access[_-]?token|password|private[_-]?key)\s*[:=]\s*['"][A-Za-z0-9_\-./+=]{8,}['"]|AIza[0-9A-Za-z\-_]{20,}|ghp_[A-Za-z0-9]{20,}|sk-[A-Za-z0-9]{16,}"""),
            rationale = "Embedded secrets in workspace source or config files risk accidental leakage in exports, logs, or version control.",
            remediation = "Move the credential to Android Keystore or build-time Secrets injection and rotate the exposed token.",
            confidence = "HIGH",
        ),
        StaticRule(
            id = "SEC-KEYHEADER-002",
            title = "Private Key Material Detected",
            severity = QazFindingSeverity.CRITICAL,
            pattern = Regex("""-----BEGIN [A-Z ]*PRIVATE KEY-----"""),
            rationale = "Unencrypted private key blocks inside project directories expose signing or TLS identity.",
            remediation = "Remove the private key file from the workspace and store signing material in protected hardware keystore.",
            confidence = "HIGH",
        ),
        StaticRule(
            id = "SEC-CLEARTEXT-003",
            title = "Insecure Cleartext HTTP Endpoint",
            severity = QazFindingSeverity.MEDIUM,
            pattern = Regex("""http://(?!127\.0\.0\.1|localhost|::1|schemas\.android\.com|www\.w3\.org)[A-Za-z0-9._-]+"""),
            rationale = "Cleartext HTTP traffic to non-loopback hosts can be intercepted or modified in transit.",
            remediation = "Upgrade the endpoint to HTTPS with TLS certificate verification enabled.",
            confidence = "MEDIUM",
        ),
        StaticRule(
            id = "SEC-DCL-004",
            title = "Dynamic Code Loading or Unsafe Shell Execution",
            severity = QazFindingSeverity.HIGH,
            pattern = Regex("""\b(DexClassLoader|PathClassLoader|InMemoryDexClassLoader|Runtime\.getRuntime\(\)\.exec)\b"""),
            rationale = "Dynamic executable loading violates Play system integrity policies and widens injection risk.",
            remediation = "Replace dynamic code loading with statically compiled Kotlin modules or scoped QazExecutionSessionManager tasks.",
            confidence = "HIGH",
        ),
        StaticRule(
            id = "SEC-MANIFEST-005",
            title = "Insecure Android Manifest Hardening Flag",
            severity = QazFindingSeverity.HIGH,
            pattern = Regex("""android:(debuggable|usesCleartextTraffic|allowBackup)\s*=\s*"true""""),
            rationale = "Permissive manifest flags weaken release integrity, transport confidentiality, or local backup boundaries.",
            remediation = "Disable debuggable and cleartext traffic for production manifests and review backup rules explicitly.",
            confidence = "HIGH",
        ),
    )

    fun createManifest(
        workspaceId: String,
        authorizedRoots: List<File>,
        createdAtMs: Long = System.currentTimeMillis(),
    ): QazScopeManifest {
        val canonicalRoots = authorizedRoots
            .map { it.canonicalFile.path }
            .distinct()
            .sorted()
        val manifestId = "scope_${sha256Hex("$workspaceId|$createdAtMs|${canonicalRoots.joinToString(",")}").take(12)}"
        val checksum = computeManifestChecksum(
            manifestId = manifestId,
            workspaceId = workspaceId,
            authorizedCanonicalRoots = canonicalRoots,
            allowedLoopbackHosts = setOf("127.0.0.1", "localhost", "::1"),
            createdAtMs = createdAtMs,
        )
        return QazScopeManifest(
            manifestId = manifestId,
            workspaceId = workspaceId,
            authorizedCanonicalRoots = canonicalRoots,
            createdAtMs = createdAtMs,
            sha256Checksum = checksum,
        )
    }

    fun verifyManifest(manifest: QazScopeManifest): Boolean {
        if (manifest.authorizedCanonicalRoots.isEmpty()) return false
        val expected = computeManifestChecksum(
            manifestId = manifest.manifestId,
            workspaceId = manifest.workspaceId,
            authorizedCanonicalRoots = manifest.authorizedCanonicalRoots,
            allowedLoopbackHosts = manifest.allowedLoopbackHosts,
            createdAtMs = manifest.createdAtMs,
        )
        return expected.equals(manifest.sha256Checksum, ignoreCase = true)
    }

    fun isPathAuthorized(manifest: QazScopeManifest, target: File): Boolean {
        if (!verifyManifest(manifest)) return false
        val canonicalPath = runCatching { target.canonicalFile.path }.getOrNull() ?: return false
        return manifest.authorizedCanonicalRoots.any { root ->
            val prefix = root.trimEnd(File.separatorChar) + File.separatorChar
            canonicalPath == root || canonicalPath.startsWith(prefix)
        }
    }

    /**
     * Strictly restricts any local lab endpoint validation to loopback hosts only (CY-01).
     * Rejects remote domains, public IPs, and non-loopback network targets.
     */
    fun isTargetHostAuthorized(manifest: QazScopeManifest, host: String): Boolean {
        if (!verifyManifest(manifest)) return false
        val clean = host.trim().lowercase()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore('/')
            .substringBefore(':')
        return clean in manifest.allowedLoopbackHosts
    }

    fun runStaticHardeningScan(
        manifest: QazScopeManifest,
        targetDirOrFile: File,
        maxFiles: Int = 200,
    ): QazDefensiveScanReport {
        if (!verifyManifest(manifest)) {
            return QazDefensiveScanReport(
                manifestId = manifest.manifestId,
                targetRoot = targetDirOrFile.path,
                scopeVerified = false,
                filesScanned = 0,
                findings = emptyList(),
                rejectedReason = "ScopeManifest checksum verification failed (possible tampering).",
            )
        }
        if (!isPathAuthorized(manifest, targetDirOrFile)) {
            return QazDefensiveScanReport(
                manifestId = manifest.manifestId,
                targetRoot = targetDirOrFile.path,
                scopeVerified = false,
                filesScanned = 0,
                findings = emptyList(),
                rejectedReason = "Target path is outside authorized ScopeManifest workspace roots.",
            )
        }
        if (!targetDirOrFile.exists()) {
            return QazDefensiveScanReport(
                manifestId = manifest.manifestId,
                targetRoot = targetDirOrFile.path,
                scopeVerified = true,
                filesScanned = 0,
                findings = emptyList(),
                rejectedReason = "Target path does not exist.",
            )
        }

        val files = if (targetDirOrFile.isFile) {
            listOf(targetDirOrFile)
        } else {
            targetDirOrFile.walkTopDown()
                .onEnter { dir -> !dir.name.startsWith(".qaz_backups") && dir.name != "build" && dir.name != ".git" }
                .filter { it.isFile && it.length() <= 512_000L }
                .filter { it.extension.lowercase() in scannableExtensions || it.name == ".env" }
                .take(maxFiles)
                .toList()
        }

        val findings = mutableListOf<QazDefensiveFinding>()
        files.forEach { file ->
            val lines = runCatching { file.readLines() }.getOrDefault(emptyList())
            val relPath = runCatching {
                file.relativeTo(targetDirOrFile).path.ifBlank { file.name }
            }.getOrDefault(file.name)

            lines.forEachIndexed { idx, line ->
                staticRules.forEach { rule ->
                    if (rule.pattern.containsMatchIn(line)) {
                        val redactedLine = QazUnifiedToolBroker.redactSecrets(line.trim()).take(160)
                        findings += QazDefensiveFinding(
                            ruleId = rule.id,
                            title = rule.title,
                            severity = rule.severity,
                            filePath = relPath,
                            lineNumber = idx + 1,
                            evidenceRedacted = redactedLine,
                            rationale = rule.rationale,
                            remediation = rule.remediation,
                            confidence = rule.confidence,
                        )
                    }
                }
            }
        }

        return QazDefensiveScanReport(
            manifestId = manifest.manifestId,
            targetRoot = targetDirOrFile.canonicalFile.path,
            scopeVerified = true,
            filesScanned = files.size,
            findings = findings.sortedByDescending { it.severity.rank },
        )
    }

    fun exportRedactedMarkdownReport(report: QazDefensiveScanReport): String {
        val sb = StringBuilder()
        sb.appendLine("# QAZ Defensive Security & Hardening Report")
        sb.appendLine("- Scope Manifest: `${report.manifestId}` (Verified: `${report.scopeVerified}`)")
        sb.appendLine("- Files Scanned: `${report.filesScanned}`")
        sb.appendLine("- Findings: `${report.findings.size}`")
        if (report.rejectedReason != null) {
            sb.appendLine("- Status: **REJECTED** — ${report.rejectedReason}")
            return QazUnifiedToolBroker.redactSecrets(sb.toString())
        }
        if (report.findings.isEmpty()) {
            sb.appendLine("- Result: No static hardening issues detected in authorized scope.")
        } else {
            sb.appendLine()
            report.findings.forEach { f ->
                sb.appendLine("## [${f.severity.label}] ${f.ruleId} — ${f.title}")
                sb.appendLine("- Location: `${f.filePath}:${f.lineNumber}` (Confidence: ${f.confidence})")
                sb.appendLine("- Evidence (Redacted): `${f.evidenceRedacted}`")
                sb.appendLine("- Rationale: ${f.rationale}")
                sb.appendLine("- Remediation: ${f.remediation}")
                sb.appendLine()
            }
        }
        return QazUnifiedToolBroker.redactSecrets(sb.toString().trimEnd())
    }

    private fun computeManifestChecksum(
        manifestId: String,
        workspaceId: String,
        authorizedCanonicalRoots: List<String>,
        allowedLoopbackHosts: Set<String>,
        createdAtMs: Long,
    ): String {
        val payload = buildString {
            append(manifestId).append('|')
            append(workspaceId).append('|')
            append(createdAtMs).append('|')
            append(authorizedCanonicalRoots.joinToString(";")).append('|')
            append(allowedLoopbackHosts.sorted().joinToString(","))
        }
        return sha256Hex(payload)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
