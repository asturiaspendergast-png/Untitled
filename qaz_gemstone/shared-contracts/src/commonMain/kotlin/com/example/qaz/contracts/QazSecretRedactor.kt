package com.example.qaz.contracts

/**
 * Canonical cross-platform secret & credential redactor shared across Android (`:app`)
 * and Desktop JVM (`:desktop-app`).
 *
 * Ensures prompts, dry-run diff previews, tool audit trails, and offline diagnostics exports
 * apply identical fail-closed secret scrubbing on every platform with zero drift.
 */
object QazSecretRedactor {

    const val REDACTED_PLACEHOLDER: String = "[REDACTED_SECRET]"

    private val keyValuePattern = Regex(
        """(?i)\b(api[_-]?key|secret|token|password|passwd|private[_-]?key|client[_-]?secret)\s*([:=])\s*['"]?([A-Za-z0-9_\-./+=]{8,})['"]?""",
    )

    private val bearerPattern = Regex(
        """(?i)\b(Bearer)\s+([A-Za-z0-9_\-./+=]{16,})""",
    )

    private val rawTokenPatterns: List<Regex> = listOf(
        Regex("""-----BEGIN [A-Z0-9 ]*PRIVATE KEY-----[\s\S]*?-----END [A-Z0-9 ]*PRIVATE KEY-----"""),
        Regex("""AIza[0-9A-Za-z\-_]{20,}"""),
        Regex("""ghp_[A-Za-z0-9_]{20,}"""),
        Regex("""github_pat_[A-Za-z0-9_]{20,}"""),
        Regex("""sk-[A-Za-z0-9_\-]{16,}"""),
        Regex("""xox[baprs]-[A-Za-z0-9\-]{16,}"""),
        Regex("""AKIA[0-9A-Z]{16}"""),
    )

    fun redact(input: String): String {
        if (input.isEmpty()) return input
        var sanitized = input
        rawTokenPatterns.forEach { regex ->
            sanitized = regex.replace(sanitized, REDACTED_PLACEHOLDER)
        }
        sanitized = bearerPattern.replace(sanitized) { match ->
            "${match.groupValues[1]} $REDACTED_PLACEHOLDER"
        }
        sanitized = keyValuePattern.replace(sanitized) { match ->
            "${match.groupValues[1]}=[REDACTED]"
        }
        return sanitized
    }

    fun containsPotentialSecret(input: String): Boolean = redact(input) != input
}
