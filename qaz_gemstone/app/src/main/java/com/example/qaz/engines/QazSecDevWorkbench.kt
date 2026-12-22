package com.example.qaz.engines

import android.content.Context
import android.os.Process
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.model.IsolationTier
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import org.json.JSONArray
import org.json.JSONObject

/**
 * Play-compliant Developer, Debugging & Defensive SecOps Workbench for QAZ Gemstone.
 * Focuses on offline forensic decoding, cryptographic hashing/HMAC, authorized endpoint
 * TLS X.509 & HTTP security header auditing, Linux /proc & SELinux sandbox inspection,
 * static secret/syntax linting, unified file diffing, and persistent Tier 2 shell env.
 */
object QazSecDevWorkbench {

    private const val ENV_FILE_REL = "qaz_env.json"

    private val secretPatterns: List<Pair<String, Regex>> = listOf(
        "AWS Access Key ID" to Regex("""\bAKIA[0-9A-Z]{16}\b"""),
        "Google API Key literal" to Regex("""\bAIza[0-9A-Za-z_-]{35}\b"""),
        "Private Key PEM header" to Regex("""-----BEGIN (?:RSA |EC |DSA |OPENSSH )?PRIVATE KEY-----"""),
        "Hardcoded credential assignment" to Regex(
            """(?i)\b(password|passwd|secret|api_key|apikey|auth_token|bearer)\s*[:=]\s*['"][^'"\s]{6,}['"]"""
        ),
    )

    private val unsafeCallPatterns: List<Pair<String, Regex>> = listOf(
        "Dynamic eval()/exec() execution" to Regex("""\b(eval|exec)\s*\("""),
        "Unverified shell pipe execution" to Regex("""(?i)\b(curl|wget)\b[^\n]*\|\s*(sh|bash)\b"""),
        "World-writable chmod 777" to Regex("""\bchmod\s+777\b"""),
    )

    fun inspectJwt(rawInput: String): String {
        val cleaned = rawInput.trim()
            .removePrefix("Bearer ")
            .removePrefix("bearer ")
            .trim()
        if (cleaned.isEmpty()) {
            return "Usage: qaz-jwt <header.payload.signature>"
        }
        val parts = cleaned.split('.')
        if (parts.size < 2 || parts.size > 3) {
            return "[ERROR] Invalid JWT structure: expected 2 or 3 dot-separated Base64URL segments, got ${parts.size}."
        }
        val headerJsonStr = decodeBase64Url(parts[0])
            ?: return "[ERROR] Failed to Base64URL-decode JWT header."
        val payloadJsonStr = decodeBase64Url(parts[1])
            ?: return "[ERROR] Failed to Base64URL-decode JWT payload."

        val headerObj = runCatching { JSONObject(headerJsonStr) }.getOrNull()
        val payloadObj = runCatching { JSONObject(payloadJsonStr) }.getOrNull()

        val sb = StringBuilder()
        sb.appendLine("=== QAZ JWT Forensic Inspector ===")
        sb.appendLine("Header:")
        sb.appendLine(headerObj?.toString(2) ?: headerJsonStr)
        sb.appendLine()
        sb.appendLine("Payload:")
        sb.appendLine(payloadObj?.toString(2) ?: payloadJsonStr)
        sb.appendLine()
        sb.appendLine("Signature segment: ${if (parts.size == 3 && parts[2].isNotBlank()) "Present (${parts[2].length} chars)" else "MISSING / EMPTY"}")
        sb.appendLine()
        sb.appendLine("Security Advisories:")

        var findings = 0
        val alg = headerObj?.optString("alg", "").orEmpty()
        if (alg.equals("none", ignoreCase = true) || alg.isBlank()) {
            sb.appendLine("  [CRIT] alg='$alg' allows unsigned token acceptance (CVE-class alg=none risk).")
            findings++
        } else if (alg.equals("HS256", ignoreCase = true)) {
            sb.appendLine("  [INFO] Symmetric HMAC algorithm ($alg); enforce high-entropy secret >= 256 bits.")
        } else {
            sb.appendLine("  [PASS] Algorithm declared: $alg")
        }

        if (parts.size < 3 || parts[2].isBlank()) {
            sb.appendLine("  [CRIT] Signature section is empty.")
            findings++
        }

        val nowSec = System.currentTimeMillis() / 1000L
        if (payloadObj != null) {
            if (!payloadObj.has("exp")) {
                sb.appendLine("  [WARN] Missing 'exp' (expiration) claim; token may remain valid indefinitely.")
                findings++
            } else {
                val exp = payloadObj.optLong("exp", -1L)
                if (exp > 0) {
                    val expUtc = formatUtcEpoch(exp * 1000L)
                    if (exp < nowSec) {
                        sb.appendLine("  [WARN] Token EXPIRED at $expUtc (${nowSec - exp}s ago).")
                        findings++
                    } else {
                        sb.appendLine("  [PASS] Token valid until $expUtc (${exp - nowSec}s remaining).")
                    }
                }
            }
            if (payloadObj.has("nbf")) {
                val nbf = payloadObj.optLong("nbf", -1L)
                if (nbf > nowSec) {
                    sb.appendLine("  [WARN] Token 'nbf' is in the future (${formatUtcEpoch(nbf * 1000L)}).")
                    findings++
                }
            }
            if (payloadObj.has("iat")) {
                val iat = payloadObj.optLong("iat", -1L)
                if (iat > 0) {
                    sb.appendLine("  [INFO] Issued at: ${formatUtcEpoch(iat * 1000L)}")
                }
            }
        }
        sb.append("Summary: $findings security advisory flag(s).")
        return sb.toString()
    }

    fun base64Transform(mode: String, input: String): String {
        val m = mode.trim().lowercase(Locale.US)
        if (input.isEmpty() && m !in listOf("enc", "dec", "urlenc", "urldec")) {
            return "Usage: qaz-b64 <enc|dec|urlenc|urldec> <text>"
        }
        return when (m) {
            "enc" -> Base64.getEncoder().encodeToString(input.toByteArray(StandardCharsets.UTF_8))
            "urlenc" -> Base64.getUrlEncoder().withoutPadding().encodeToString(input.toByteArray(StandardCharsets.UTF_8))
            "dec" -> {
                val padded = padBase64(input.trim())
                runCatching {
                    String(Base64.getDecoder().decode(padded), StandardCharsets.UTF_8)
                }.getOrElse { "[ERROR] Invalid Base64 input: ${it.message}" }
            }
            "urldec" -> decodeBase64Url(input.trim()) ?: "[ERROR] Invalid Base64URL input."
            else -> "Usage: qaz-b64 <enc|dec|urlenc|urldec> <text>"
        }
    }

    fun computeHmac(algInput: String, key: String, message: String): String {
        val jcaAlg = when (algInput.trim().lowercase(Locale.US)) {
            "sha256", "hmacsha256", "hmac-sha256", "256" -> "HmacSHA256"
            "sha512", "hmacsha512", "hmac-sha512", "512" -> "HmacSHA512"
            "sha1", "hmacsha1", "hmac-sha1" -> "HmacSHA1"
            else -> return "Unsupported HMAC algorithm '$algInput'. Use sha256 or sha512."
        }
        return runCatching {
            val mac = Mac.getInstance(jcaAlg)
            mac.init(SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), jcaAlg))
            val digest = mac.doFinal(message.toByteArray(StandardCharsets.UTF_8))
            val hex = digest.joinToString("") { "%02x".format(it) }
            val b64 = Base64.getEncoder().encodeToString(digest)
            "Alg    : $jcaAlg\nHex    : $hex\nBase64 : $b64"
        }.getOrElse { "[ERROR] HMAC calculation failed: ${it.message}" }
    }

    fun computeHash(algInput: String, input: String): String {
        val jcaAlg = when (algInput.trim().lowercase(Locale.US)) {
            "sha256", "sha-256", "256" -> "SHA-256"
            "sha512", "sha-512", "512" -> "SHA-512"
            "sha1", "sha-1" -> "SHA-1"
            "md5" -> "MD5"
            else -> return "Unsupported hash '$algInput'. Use sha256, sha512, sha1, or md5."
        }
        val digest = MessageDigest.getInstance(jcaAlg).digest(input.toByteArray(StandardCharsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        val legacyNote = if (jcaAlg == "MD5" || jcaAlg == "SHA-1") " (legacy digest; avoid for signatures)" else ""
        return "Alg  : $jcaAlg$legacyNote\nHex  : $hex\nBits : ${digest.size * 8}"
    }

    fun inspectTlsEndpoint(hostInput: String): String {
        val cleaned = hostInput.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .trim()
        if (cleaned.isEmpty()) return "Usage: qaz-tls <host[:port]>"

        val host: String
        val port: Int
        if (cleaned.contains(':')) {
            host = cleaned.substringBefore(':').trim()
            port = cleaned.substringAfter(':').trim().toIntOrNull()?.coerceIn(1, 65535) ?: 443
        } else {
            host = cleaned
            port = 443
        }
        if (host.isEmpty()) return "Usage: qaz-tls <host[:port]>"

        return runCatching {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val socket = (factory.createSocket() as SSLSocket)
            socket.use { tls ->
                tls.soTimeout = 5000
                tls.connect(InetSocketAddress(host, port), 5000)
                tls.startHandshake()
                val session = tls.session
                val certs = session.peerCertificates
                val sb = StringBuilder()
                sb.appendLine("=== QAZ TLS X.509 Endpoint Inspector ===")
                sb.appendLine("Target       : $host:$port")
                sb.appendLine("Protocol     : ${session.protocol}")
                sb.appendLine("Cipher Suite : ${session.cipherSuite}")
                if (session.protocol in listOf("TLSv1", "TLSv1.1", "SSLv3")) {
                    sb.appendLine("Advisory     : [WARN] Legacy protocol negotiated (${session.protocol}); prefer TLSv1.2 or TLSv1.3.")
                } else {
                    sb.appendLine("Advisory     : [PASS] Modern TLS transport (${session.protocol}).")
                }

                val leaf = certs.firstOrNull() as? X509Certificate
                if (leaf != null) {
                    val now = Date()
                    val expired = now.after(leaf.notAfter)
                    val notYet = now.before(leaf.notBefore)
                    val fp = MessageDigest.getInstance("SHA-256")
                        .digest(leaf.encoded)
                        .joinToString(":") { "%02X".format(it) }
                    val sans = runCatching {
                        leaf.subjectAlternativeNames
                            ?.mapNotNull { entry -> entry.getOrNull(1)?.toString() }
                            ?.take(8)
                            .orEmpty()
                    }.getOrDefault(emptyList())

                    sb.appendLine("Chain Depth  : ${certs.size} certificate(s)")
                    sb.appendLine("Subject      : ${leaf.subjectX500Principal.name}")
                    sb.appendLine("Issuer       : ${leaf.issuerX500Principal.name}")
                    sb.appendLine("Valid From   : ${formatUtcEpoch(leaf.notBefore.time)}")
                    sb.appendLine("Valid Until  : ${formatUtcEpoch(leaf.notAfter.time)}")
                    sb.appendLine(
                        "Cert Status  : " + when {
                            expired -> "[CRIT] EXPIRED"
                            notYet -> "[WARN] NOT YET VALID"
                            else -> "[PASS] Active within validity window"
                        }
                    )
                    sb.appendLine("SHA-256 FP   : $fp")
                    if (sans.isNotEmpty()) {
                        sb.appendLine("SANs (${sans.size})     : ${sans.joinToString(", ")}")
                    }
                }
                sb.toString().trimEnd()
            }
        }.getOrElse { err ->
            "[ERROR] TLS handshake to $host:$port failed: ${err.javaClass.simpleName}: ${err.message}"
        }
    }

    fun auditHttpSecurityHeaders(urlInput: String): String {
        val raw = urlInput.trim()
        if (raw.isEmpty()) return "Usage: qaz-audit <https://url>"
        val normalized = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"

        return runCatching {
            val startMs = System.currentTimeMillis()
            val url = URL(normalized)
            var conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "QAZ-SecDev-HeaderAuditor/10.0")
            }
            var code = runCatching { conn.responseCode }.getOrElse { -1 }
            if (code == HttpURLConnection.HTTP_BAD_METHOD || code == -1) {
                runCatching { conn.disconnect() }
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "QAZ-SecDev-HeaderAuditor/10.0")
                }
                code = conn.responseCode
            }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val headerMap = mutableMapOf<String, String>()
            conn.headerFields.forEach { (k, v) ->
                if (k != null && v.isNotEmpty()) {
                    headerMap[k.lowercase(Locale.US)] = v.joinToString("; ")
                }
            }
            conn.disconnect()

            val checks = listOf(
                "strict-transport-security" to "Strict-Transport-Security",
                "content-security-policy" to "Content-Security-Policy",
                "x-content-type-options" to "X-Content-Type-Options",
                "x-frame-options" to "X-Frame-Options",
                "referrer-policy" to "Referrer-Policy",
                "permissions-policy" to "Permissions-Policy",
            )

            val sb = StringBuilder()
            sb.appendLine("=== QAZ Defensive HTTP Security Header Audit ===")
            sb.appendLine("Target  : $normalized")
            sb.appendLine("Status  : HTTP $code (${elapsed}ms)")
            if (normalized.startsWith("http://")) {
                sb.appendLine("[WARN] Plaintext HTTP scheme requested; HTTPS is strongly recommended.")
            }
            headerMap["server"]?.let { sb.appendLine("Server  : $it") }
            sb.appendLine()

            var score = 0
            checks.forEach { (key, display) ->
                val value = headerMap[key]
                if (!value.isNullOrBlank()) {
                    score++
                    sb.appendLine("  [PASS] $display: ${value.take(120)}")
                } else {
                    sb.appendLine("  [WARN] $display: Missing")
                }
            }
            sb.appendLine()
            sb.append("Hardening Score: $score/${checks.size}")
            sb.toString()
        }.getOrElse { err ->
            "[ERROR] HTTP security audit failed for $normalized: ${err.javaClass.simpleName}: ${err.message}"
        }
    }

    fun inspectProcEntry(sectionInput: String): String {
        val section = sectionInput.trim().lowercase(Locale.US).ifEmpty { "summary" }
        return when (section) {
            "summary" -> {
                val pid = runCatching { Process.myPid() }.getOrDefault(-1)
                val uid = runCatching { Process.myUid() }.getOrDefault(-1)
                val statusLines = readProcLines("/proc/self/status", 35)
                val tracerPid = statusLines?.firstOrNull { it.startsWith("TracerPid:") } ?: "TracerPid: unavailable"
                val seccomp = statusLines?.firstOrNull { it.startsWith("Seccomp:") } ?: "Seccomp: unavailable"
                val threads = statusLines?.firstOrNull { it.startsWith("Threads:") } ?: "Threads: unavailable"
                val selinux = readProcLines("/sys/fs/selinux/enforce", 1)?.firstOrNull()
                    ?.let { if (it.trim() == "1") "Enforcing (1)" else "Permissive ($it)" }
                    ?: "Denied by SELinux / Android app sandbox"
                val loadavg = readProcLines("/proc/loadavg", 1)?.firstOrNull() ?: "Denied by Android sandbox"
                val kernel = readProcLines("/proc/version", 1)?.firstOrNull()?.take(120) ?: "Restricted"

                buildString {
                    appendLine("=== QAZ Linux Sandbox /proc Introspection ===")
                    appendLine("PID / UID  : $pid / $uid")
                    appendLine(tracerPid)
                    appendLine(seccomp)
                    appendLine(threads)
                    appendLine("SELinux    : $selinux")
                    appendLine("Loadavg    : $loadavg")
                    appendLine("Kernel     : $kernel")
                    append("Subcommands: qaz-proc <summary|status|maps|meminfo|cpuinfo|loadavg|selinux>")
                }
            }
            "status" -> formatProcFile("/proc/self/status", 40)
            "maps" -> formatProcFile("/proc/self/maps", 20)
            "meminfo" -> formatProcFile("/proc/meminfo", 20)
            "cpuinfo" -> formatProcFile("/proc/cpuinfo", 24)
            "loadavg" -> formatProcFile("/proc/loadavg", 5)
            "selinux" -> {
                val enf = readProcLines("/sys/fs/selinux/enforce", 1)?.firstOrNull()
                if (enf != null) {
                    "/sys/fs/selinux/enforce -> $enf (${if (enf.trim() == "1") "Enforcing" else "Permissive"})"
                } else {
                    "Denied by SELinux / Android app sandbox: /sys/fs/selinux/enforce (expected on hardened Android 8+)."
                }
            }
            else -> "Unknown /proc target '$section'. Try: summary, status, maps, meminfo, cpuinfo, loadavg, selinux."
        }
    }

    fun lintScript(
        context: Context,
        tier: IsolationTier,
        relativePath: String,
    ): String {
        val cleanPath = relativePath.trim()
        if (cleanPath.isEmpty()) return "Usage: qaz-lint <relative_path>"
        val text = IsolationPolicyGuard.readFileText(context, tier, cleanPath).getOrElse {
            return "[ERROR] Cannot read '${tier.shortTitle}/$cleanPath': ${it.message}"
        }
        val lines = text.lines()
        val ext = cleanPath.substringAfterLast('.', "").lowercase(Locale.US)
        val findings = mutableListOf<String>()

        if (ext == "json") {
            val trimmed = text.trim()
            val jsonOk = runCatching {
                if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
            }
            jsonOk.onFailure {
                findings += "[CRIT] Invalid JSON syntax: ${it.message}"
            }.onSuccess {
                findings += "[PASS] Valid JSON structure."
            }
        }

        // Delimiter balance scan (simple quote-aware for source/scripts)
        val stack = ArrayDeque<Char>()
        var inSingle = false
        var inDouble = false
        var prevChar = '\u0000'
        text.forEach { ch ->
            when {
                ch == '\'' && !inDouble && prevChar != '\\' -> inSingle = !inSingle
                ch == '"' && !inSingle && prevChar != '\\' -> inDouble = !inDouble
                !inSingle && !inDouble -> when (ch) {
                    '(', '[', '{' -> stack.addLast(ch)
                    ')' -> if (stack.lastOrNull() == '(') stack.removeLast() else findings += "[WARN] Unmatched ')' delimiter."
                    ']' -> if (stack.lastOrNull() == '[') stack.removeLast() else findings += "[WARN] Unmatched ']' delimiter."
                    '}' -> if (stack.lastOrNull() == '{') stack.removeLast() else findings += "[WARN] Unmatched '}' delimiter."
                }
            }
            prevChar = ch
        }
        if (stack.isNotEmpty()) {
            findings += "[WARN] Unclosed delimiter(s) remaining: ${stack.joinToString(" ")}"
        }

        val hasTabIndent = lines.any { it.startsWith("\t") }
        val hasSpaceIndent = lines.any { it.startsWith("  ") }
        if (hasTabIndent && hasSpaceIndent) {
            findings += "[WARN] Mixed tab and space indentation detected."
        }

        lines.forEachIndexed { idx, line ->
            val lineNum = idx + 1
            secretPatterns.forEach { (label, regex) ->
                if (regex.containsMatchIn(line)) {
                    findings += "[CRIT] Line $lineNum: Possible $label exposed in source."
                }
            }
            unsafeCallPatterns.forEach { (label, regex) ->
                if (regex.containsMatchIn(line)) {
                    findings += "[WARN] Line $lineNum: $label detected."
                }
            }
        }

        val sb = StringBuilder()
        sb.appendLine("=== QAZ Static Security & Syntax Linter ===")
        sb.appendLine("File  : L${tier.level}/$cleanPath (${lines.size} lines, ${text.length} bytes)")
        if (findings.isEmpty()) {
            sb.append("[PASS] Clean lint report: 0 warnings or secret findings.")
        } else {
            val critCount = findings.count { it.startsWith("[CRIT]") }
            val warnCount = findings.count { it.startsWith("[WARN]") }
            findings.distinct().take(25).forEach { sb.appendLine("  $it") }
            sb.append("Summary: $critCount critical, $warnCount warning(s).")
        }
        return sb.toString()
    }

    fun diffContainerFiles(
        context: Context,
        tier: IsolationTier,
        relA: String,
        relB: String,
    ): String {
        val aClean = relA.trim()
        val bClean = relB.trim()
        if (aClean.isEmpty() || bClean.isEmpty()) return "Usage: qaz-diff <fileA> <fileB>"

        val aLines = IsolationPolicyGuard.readFileText(context, tier, aClean).getOrElse {
            return "[ERROR] Cannot read $aClean: ${it.message}"
        }.lines()
        val bLines = IsolationPolicyGuard.readFileText(context, tier, bClean).getOrElse {
            return "[ERROR] Cannot read $bClean: ${it.message}"
        }.lines()

        val lcsTable = Array(aLines.size + 1) { IntArray(bLines.size + 1) }
        for (i in aLines.size - 1 downTo 0) {
            for (j in bLines.size - 1 downTo 0) {
                lcsTable[i][j] = if (aLines[i] == bLines[j]) {
                    1 + lcsTable[i + 1][j + 1]
                } else {
                    maxOf(lcsTable[i + 1][j], lcsTable[i][j + 1])
                }
            }
        }

        val diffLines = mutableListOf<String>()
        var i = 0
        var j = 0
        var additions = 0
        var deletions = 0
        while (i < aLines.size && j < bLines.size) {
            when {
                aLines[i] == bLines[j] -> {
                    diffLines += "  ${aLines[i]}"
                    i++
                    j++
                }
                lcsTable[i + 1][j] >= lcsTable[i][j + 1] -> {
                    diffLines += "- ${aLines[i]}"
                    deletions++
                    i++
                }
                else -> {
                    diffLines += "+ ${bLines[j]}"
                    additions++
                    j++
                }
            }
        }
        while (i < aLines.size) {
            diffLines += "- ${aLines[i]}"
            deletions++
            i++
        }
        while (j < bLines.size) {
            diffLines += "+ ${bLines[j]}"
            additions++
            j++
        }

        val sb = StringBuilder()
        sb.appendLine("--- L${tier.level}/$aClean")
        sb.appendLine("+++ L${tier.level}/$bClean")
        if (additions == 0 && deletions == 0) {
            sb.append("Files are identical (${aLines.size} lines).")
        } else {
            diffLines.take(80).forEach { sb.appendLine(it) }
            if (diffLines.size > 80) sb.appendLine("... (${diffLines.size - 80} more lines truncated)")
            sb.append("Diff Summary: +$additions addition(s), -$deletions deletion(s)")
        }
        return sb.toString()
    }

    fun loadEnvMap(context: Context): Map<String, String> {
        val raw = IsolationPolicyGuard.readFileText(context, IsolationTier.TIER_2_TERMINAL_SHELL, ENV_FILE_REL)
            .getOrNull()
            ?.trim()
            .orEmpty()
        if (raw.isEmpty()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, String>()
            obj.keys().forEach { k -> result[k] = obj.optString(k, "") }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    fun setEnvVar(context: Context, key: String, value: String): Result<Map<String, String>> {
        val cleanKey = key.trim()
        if (!Regex("""^[A-Za-z_][A-Za-z0-9_]*$""").matches(cleanKey)) {
            return Result.failure(IllegalArgumentException("Invalid variable name '$cleanKey'. Use [A-Za-z_][A-Za-z0-9_]*."))
        }
        val updated = loadEnvMap(context).toMutableMap()
        updated[cleanKey] = value
        return persistEnvMap(context, updated).map { updated }
    }

    fun unsetEnvVar(context: Context, key: String): Result<Map<String, String>> {
        val cleanKey = key.trim()
        val updated = loadEnvMap(context).toMutableMap()
        updated.remove(cleanKey)
        return persistEnvMap(context, updated).map { updated }
    }

    private fun persistEnvMap(context: Context, map: Map<String, String>): Result<Unit> {
        val obj = JSONObject()
        map.toSortedMap().forEach { (k, v) -> obj.put(k, v) }
        return IsolationPolicyGuard.writeFileText(
            context = context,
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            relativePath = ENV_FILE_REL,
            content = obj.toString(2),
        ).map { }
    }

    private fun readProcLines(path: String, maxLines: Int): List<String>? {
        return runCatching {
            val file = File(path)
            if (!file.exists() || !file.canRead()) return@runCatching null
            file.bufferedReader().use { reader ->
                val out = mutableListOf<String>()
                var count = 0
                while (count < maxLines) {
                    val line = reader.readLine() ?: break
                    out += line
                    count++
                }
                out
            }
        }.getOrNull()
    }

    private fun formatProcFile(path: String, maxLines: Int): String {
        val lines = readProcLines(path, maxLines)
            ?: return "Denied by SELinux / Android app sandbox: $path"
        return buildString {
            appendLine("=== $path (first ${lines.size} lines) ===")
            append(lines.joinToString("\n"))
        }
    }

    private fun decodeBase64Url(segment: String): String? {
        return runCatching {
            String(Base64.getUrlDecoder().decode(padBase64(segment)), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    private fun padBase64(value: String): String {
        val mod = value.length % 4
        return if (mod == 0) value else value + "=".repeat(4 - mod)
    }

    private fun formatUtcEpoch(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }
}
