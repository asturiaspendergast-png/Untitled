package com.example.qaz.messenger

import android.content.Context
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.engines.QazEventDomain
import com.example.qaz.engines.QazSubsystemEventBus
import com.example.qaz.model.IsolationTier
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class QazVaultChannelTemplate(
    val id: String,
    val title: String,
    val scaffoldMarkdown: String,
) {
    INCIDENT_POSTMORTEM(
        "incident",
        "Incident Postmortem",
        "## Summary\n- Impact:\n- Root Cause:\n- Remediation & Regression Test:\n",
    ),
    QPHASE_AUDIT(
        "qphase_audit",
        "Qphase Audit Checklist",
        "## Qphase Verification\n- [ ] Unit/Robolectric Tests\n- [ ] Release Preflight\n- [ ] Offline-First & Zero-DCL Check\n",
    ),
    ARCHITECTURE_DECISION(
        "adr",
        "Architecture Decision Record",
        "## ADR Context\n- Decision:\n- Alternatives Considered:\n- Consequences:\n",
    ),
    RELEASE_SIGNOFF(
        "release",
        "Release Sign-Off Log",
        "## Release Gate\n- Version Truth:\n- Hardware/Emulator Notes:\n- Rollback Plan:\n",
    );

    companion object {
        fun fromId(raw: String?): QazVaultChannelTemplate =
            entries.firstOrNull {
                it.id.equals(raw?.trim(), ignoreCase = true) ||
                    it.name.equals(raw?.trim(), ignoreCase = true)
            } ?: QPHASE_AUDIT
    }
}

data class QazVaultNotePlaintext(
    val noteId: String,
    val channelTitle: String,
    val templateId: String,
    val body: String,
    val createdAtEpochMs: Long,
)

data class QazVaultEncryptedEntryMetadata(
    val noteId: String,
    val channelTitle: String,
    val templateId: String,
    val algorithm: String,
    val createdAtEpochMs: Long,
)

/**
 * Qphase 32: QAZ Messenger Encrypted Local Notes Vault & Structured Channel Templates.
 *
 * Encrypts private engineering logs and checklists locally using real AES-256-GCM with per-entry
 * random 12-byte IV, per-entry 16-byte salt, and PBKDF2WithHmacSHA256 key derivation (zero
 * hardcoded keys, zero cloud sync), plus clean Markdown transcript export to Tier 3.
 */
object QazMessengerEncryptedVaultEngine {

    private const val STORE_REL_PATH = "messenger/encrypted_vault.qazv1.json"
    private const val EXPORT_SUBDIR = "notes/vault_exports"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()

    fun addEncryptedNote(
        context: Context,
        passphrase: String,
        channelTitle: String,
        body: String,
        template: QazVaultChannelTemplate = QazVaultChannelTemplate.QPHASE_AUDIT,
    ): Result<QazVaultEncryptedEntryMetadata> {
        if (passphrase.length < 6) {
            return Result.failure(IllegalArgumentException("Vault passphrase must be at least 6 characters."))
        }
        val cleanBody = body.trim().ifEmpty { template.scaffoldMarkdown }
        val cleanChannel = channelTitle.trim().take(36).ifEmpty { template.title }

        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(cleanBody.toByteArray(Charsets.UTF_8))

        val root = loadRawArray(context)
        val noteId = "VLT-${(root.length() + 1).toString().padStart(3, '0')}"
        val now = System.currentTimeMillis()
        val entryObj = JSONObject()
            .put("noteId", noteId)
            .put("channelTitle", cleanChannel)
            .put("templateId", template.id)
            .put("algorithm", "AES-256-GCM/PBKDF2WithHmacSHA256")
            .put("saltB64", Base64.getEncoder().encodeToString(salt))
            .put("ivB64", Base64.getEncoder().encodeToString(iv))
            .put("ciphertextB64", Base64.getEncoder().encodeToString(ciphertext))
            .put("createdAtEpochMs", now)

        root.put(entryObj)
        saveRawArray(context, root)

        QazSubsystemEventBus.publish(
            domain = QazEventDomain.SYSTEM,
            action = "vault_note_encrypt",
            summary = "Encrypted local vault note $noteId in '$cleanChannel' (AES-256-GCM)",
            outcome = "OK",
        )
        return Result.success(
            QazVaultEncryptedEntryMetadata(
                noteId = noteId,
                channelTitle = cleanChannel,
                templateId = template.id,
                algorithm = "AES-256-GCM/PBKDF2WithHmacSHA256",
                createdAtEpochMs = now,
            )
        )
    }

    fun listMetadata(context: Context): List<QazVaultEncryptedEntryMetadata> {
        val arr = loadRawArray(context)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    QazVaultEncryptedEntryMetadata(
                        noteId = o.optString("noteId"),
                        channelTitle = o.optString("channelTitle"),
                        templateId = o.optString("templateId"),
                        algorithm = o.optString("algorithm", "AES-256-GCM"),
                        createdAtEpochMs = o.optLong("createdAtEpochMs", 0L),
                    )
                )
            }
        }
    }

    fun decryptNote(
        context: Context,
        noteId: String,
        passphrase: String,
    ): Result<QazVaultNotePlaintext> {
        val arr = loadRawArray(context)
        var targetObj: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("noteId").equals(noteId.trim(), ignoreCase = true)) {
                targetObj = o
                break
            }
        }
        val obj = targetObj ?: return Result.failure(IllegalArgumentException("Unknown vault note '$noteId'."))

        return runCatching {
            val salt = Base64.getDecoder().decode(obj.getString("saltB64"))
            val iv = Base64.getDecoder().decode(obj.getString("ivB64"))
            val ciphertext = Base64.getDecoder().decode(obj.getString("ciphertextB64"))
            val key = deriveAesKey(passphrase, salt)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            val plainBytes = cipher.doFinal(ciphertext)
            QazVaultNotePlaintext(
                noteId = obj.getString("noteId"),
                channelTitle = obj.getString("channelTitle"),
                templateId = obj.optString("templateId", "qphase_audit"),
                body = String(plainBytes, Charsets.UTF_8),
                createdAtEpochMs = obj.optLong("createdAtEpochMs", 0L),
            )
        }
    }

    fun exportDecryptedMarkdown(
        context: Context,
        noteId: String,
        passphrase: String,
    ): Result<File> {
        val decrypted = decryptNote(context, noteId, passphrase).getOrElse { return Result.failure(it) }
        val dir = File(QazTerminalHome.tierDir(context, IsolationTier.TIER_3_DEV_WORKFLOW), EXPORT_SUBDIR)
        dir.mkdirs()
        val slug = decrypted.noteId.lowercase(Locale.US)
        val outFile = File(dir, "${slug}_transcript.md")
        val md = buildString {
            appendLine("# QAZ Encrypted Vault Export — ${decrypted.channelTitle} (${decrypted.noteId})")
            appendLine("> Template: `${decrypted.templateId}` · Exported locally to Tier 3")
            appendLine()
            appendLine(decrypted.body)
        }
        outFile.writeText(md, Charsets.UTF_8)
        return Result.success(outFile)
    }

    fun clearVaultForTest(context: Context) {
        saveRawArray(context, JSONArray())
    }

    fun formatCliReport(entries: List<QazVaultEncryptedEntryMetadata>): String = buildString {
        appendLine("=== QAZ MESSENGER ENCRYPTED LOCAL VAULT (Qphase 32 · AES-256-GCM) ===")
        appendLine("Stored Vault Notes: ${entries.size} · Templates: ${QazVaultChannelTemplate.entries.joinToString(", ") { it.id }}")
        if (entries.isEmpty()) {
            appendLine("  (Vault empty — encrypt a private note with `qaz-vault add <passphrase> <template> <text>`)")
        } else {
            entries.forEach { e ->
                appendLine("  • [${e.noteId}] ${e.channelTitle} (template=${e.templateId} · ${e.algorithm})")
            }
        }
        append("Usage: qaz-vault [list|templates|add <pass> <template> <text>|open <id> <pass>|export <id> <pass>]")
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun storeFile(context: Context): File {
        val root = QazTerminalHome.tierDir(context, IsolationTier.TIER_1_SANDBOX_ROOT)
        val target = File(root, STORE_REL_PATH)
        target.parentFile?.mkdirs()
        return target
    }

    private fun loadRawArray(context: Context): JSONArray {
        val file = storeFile(context)
        if (!file.isFile) return JSONArray()
        return runCatching { JSONArray(file.readText(Charsets.UTF_8)) }.getOrElse { JSONArray() }
    }

    private fun saveRawArray(context: Context, arr: JSONArray) {
        val target = storeFile(context)
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(arr.toString(2), Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
            tmp.delete()
        }
    }
}
