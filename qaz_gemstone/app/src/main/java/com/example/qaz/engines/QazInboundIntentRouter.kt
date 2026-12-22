package com.example.qaz.engines

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.qaz.data.SafWorkspaceRepository

/**
 * Typed inbound Android Open/Share intent routing actions (FM-02).
 */
sealed class QazInboundIntentAction {
    data class OpenAudioUri(val uri: Uri, val displayName: String) : QazInboundIntentAction()
    data class ImportM3uPlaylist(val uri: Uri, val displayName: String) : QazInboundIntentAction()
    data class ImportSharedCodeOrText(
        val fileName: String,
        val content: String,
        val openInPythonLab: Boolean,
    ) : QazInboundIntentAction()

    data class Ignored(val reason: String) : QazInboundIntentAction()
}

/**
 * Safely parses inbound `ACTION_VIEW` and `ACTION_SEND` intents from external Android apps
 * without requiring any broad storage permissions (FM-02).
 */
object QazInboundIntentRouter {

    private val allowedCodeExtensions = setOf(
        "py", "kt", "java", "c", "cpp", "h", "hpp", "sh", "json", "xml", "md", "txt", "yml", "yaml", "js", "ts",
    )

    fun parseIntent(context: Context, intent: Intent?): QazInboundIntentAction {
        if (intent == null) return QazInboundIntentAction.Ignored("Null intent")
        val action = intent.action ?: return QazInboundIntentAction.Ignored("Missing action")
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) {
            return QazInboundIntentAction.Ignored("Non-document action: $action")
        }

        val mime = intent.type.orEmpty().lowercase()
        val uri: Uri? = when (action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> extractExtraStreamUri(intent)
            else -> null
        }

        // Plain shared text snippet (`ACTION_SEND` with `EXTRA_TEXT`)
        if (uri == null && action == Intent.ACTION_SEND) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(256_000)
            if (!sharedText.isNullOrBlank()) {
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                    ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    ?.take(40)
                    ?.takeIf { it.isNotBlank() }
                val looksLikePython = sharedText.contains("def ") || sharedText.contains("import ") || sharedText.contains("print(")
                val ext = if (looksLikePython) "py" else "txt"
                val fileName = "${subject ?: "shared_note_${System.currentTimeMillis() % 100_000}"}.$ext"
                return QazInboundIntentAction.ImportSharedCodeOrText(
                    fileName = fileName,
                    content = sharedText,
                    openInPythonLab = looksLikePython,
                )
            }
            return QazInboundIntentAction.Ignored("ACTION_SEND had neither stream URI nor text")
        }

        if (uri == null) return QazInboundIntentAction.Ignored("No URI attached to $action")

        // Only allow content:// or file:// URIs (reject javascript:, intent:, or unexpected schemes)
        val scheme = uri.scheme.orEmpty().lowercase()
        if (scheme != "content" && scheme != "file") {
            return QazInboundIntentAction.Ignored("Unsupported URI scheme: $scheme")
        }

        val displayName = sanitizeFileName(
            SafWorkspaceRepository.resolveDisplayName(context, uri)
                .ifBlank { uri.lastPathSegment ?: "shared_file" },
        )
        val ext = displayName.substringAfterLast('.', "").lowercase()

        if (ext == "m3u" || ext == "m3u8" || mime.contains("mpegurl")) {
            return QazInboundIntentAction.ImportM3uPlaylist(uri = uri, displayName = displayName)
        }

        if (mime.startsWith("audio/") || QazMediaCodecProbe.isAudioFileName(displayName)) {
            return QazInboundIntentAction.OpenAudioUri(uri = uri, displayName = displayName)
        }

        if (mime.startsWith("text/") || mime == "application/json" || ext in allowedCodeExtensions) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val buf = CharArray(256_000)
                    val read = reader.read(buf)
                    if (read > 0) String(buf, 0, read) else ""
                }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                return QazInboundIntentAction.ImportSharedCodeOrText(
                    fileName = displayName,
                    content = text,
                    openInPythonLab = ext == "py",
                )
            }
            return QazInboundIntentAction.Ignored("Shared text URI was empty or unreadable: $displayName")
        }

        return QazInboundIntentAction.Ignored("Unsupported MIME/extension: mime=$mime file=$displayName")
    }

    private fun extractExtraStreamUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
    }

    private fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
        val clean = base.replace(Regex("[^A-Za-z0-9._-]"), "_").trimStart('.')
        return clean.ifBlank { "shared_item.txt" }.take(64)
    }
}
