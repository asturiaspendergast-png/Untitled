package com.example.qaz.viewmodel

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.example.qaz.model.AndroidShortcutTemplate

/**
 * Built-in zero-permission Android shortcut templates (no QUERY_ALL_PACKAGES)
 * and terminal command metadata for QAZ GEMSTONE.
 */
object QazShortcutCatalog {

    val builtInTemplates: List<AndroidShortcutTemplate> = listOf(
        AndroidShortcutTemplate(
            id = "android_browser",
            label = "Web Browser",
            subtitle = "ACTION_VIEW · HTTPS",
            iconKey = "browser",
            intentAction = Intent.ACTION_VIEW,
            intentUri = "https://developer.android.com",
        ),
        AndroidShortcutTemplate(
            id = "android_mail",
            label = "Mail",
            subtitle = "APP_EMAIL",
            iconKey = "mail",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_EMAIL,
        ),
        AndroidShortcutTemplate(
            id = "android_messages",
            label = "Messages",
            subtitle = "APP_MESSAGING",
            iconKey = "messenger",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_MESSAGING,
        ),
        AndroidShortcutTemplate(
            id = "android_camera",
            label = "Camera",
            subtitle = "IMAGE_CAPTURE",
            iconKey = "camera",
            intentAction = MediaStore.ACTION_IMAGE_CAPTURE,
        ),
        AndroidShortcutTemplate(
            id = "android_video_cam",
            label = "Video Cam",
            subtitle = "VIDEO_CAMERA",
            iconKey = "camera",
            intentAction = MediaStore.INTENT_ACTION_VIDEO_CAMERA,
        ),
        AndroidShortcutTemplate(
            id = "android_gallery",
            label = "Gallery",
            subtitle = "APP_GALLERY",
            iconKey = "gallery",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_GALLERY,
        ),
        AndroidShortcutTemplate(
            id = "android_music_app",
            label = "Device Music",
            subtitle = "APP_MUSIC",
            iconKey = "music",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_MUSIC,
        ),
        AndroidShortcutTemplate(
            id = "android_maps",
            label = "Maps",
            subtitle = "APP_MAPS",
            iconKey = "maps",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_MAPS,
        ),
        AndroidShortcutTemplate(
            id = "android_clock",
            label = "Clock",
            subtitle = "SHOW_ALARMS",
            iconKey = "clock",
            intentAction = AlarmClock.ACTION_SHOW_ALARMS,
        ),
        AndroidShortcutTemplate(
            id = "android_timers",
            label = "Timers",
            subtitle = "SHOW_TIMERS",
            iconKey = "clock",
            intentAction = AlarmClock.ACTION_SHOW_TIMERS,
        ),
        AndroidShortcutTemplate(
            id = "android_dialer",
            label = "Dialer",
            subtitle = "ACTION_DIAL",
            iconKey = "dialer",
            intentAction = Intent.ACTION_DIAL,
        ),
        AndroidShortcutTemplate(
            id = "android_contacts",
            label = "Contacts",
            subtitle = "APP_CONTACTS",
            iconKey = "messenger",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_CONTACTS,
        ),
        AndroidShortcutTemplate(
            id = "android_calculator",
            label = "Calculator",
            subtitle = "APP_CALCULATOR",
            iconKey = "learning",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_CALCULATOR,
        ),
        AndroidShortcutTemplate(
            id = "android_calendar",
            label = "Calendar",
            subtitle = "APP_CALENDAR",
            iconKey = "diagnostics",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = Intent.CATEGORY_APP_CALENDAR,
        ),
        AndroidShortcutTemplate(
            id = "android_files_bridge",
            label = "Android Files",
            subtitle = "APP_FILES",
            iconKey = "files",
            intentAction = Intent.ACTION_MAIN,
            intentCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent.CATEGORY_APP_FILES
            } else {
                Intent.CATEGORY_DEFAULT
            },
        ),
        AndroidShortcutTemplate(
            id = "android_web_search",
            label = "Web Search",
            subtitle = "ACTION_WEB_SEARCH",
            iconKey = "browser",
            intentAction = Intent.ACTION_WEB_SEARCH,
        ),
        AndroidShortcutTemplate(
            id = "android_device_settings",
            label = "Android Settings",
            subtitle = "ACTION_SETTINGS",
            iconKey = "settings",
            intentAction = Settings.ACTION_SETTINGS,
        ),
        AndroidShortcutTemplate(
            id = "android_wifi_settings",
            label = "Wi-Fi Panel",
            subtitle = "WIFI_SETTINGS",
            iconKey = "network",
            intentAction = Settings.ACTION_WIFI_SETTINGS,
        ),
        AndroidShortcutTemplate(
            id = "android_bluetooth",
            label = "Bluetooth",
            subtitle = "BLUETOOTH_SETTINGS",
            iconKey = "devices",
            intentAction = Settings.ACTION_BLUETOOTH_SETTINGS,
        ),
        AndroidShortcutTemplate(
            id = "android_display",
            label = "Display & Cast",
            subtitle = "DISPLAY_SETTINGS",
            iconKey = "devices",
            intentAction = Settings.ACTION_DISPLAY_SETTINGS,
        ),
        AndroidShortcutTemplate(
            id = "android_cast",
            label = "Screen Cast",
            subtitle = "CAST_SETTINGS",
            iconKey = "devices",
            intentAction = Settings.ACTION_CAST_SETTINGS,
        ),
        AndroidShortcutTemplate(
            id = "android_python_docs",
            label = "Python Docs",
            subtitle = "docs.python.org",
            iconKey = "help",
            intentAction = Intent.ACTION_VIEW,
            intentUri = "https://docs.python.org/3/",
        ),
    )

    private val allowedIntentSchemes = setOf("http", "https", "geo", "tel", "mailto")

    fun buildLaunchIntent(target: String): Intent? {
        // Explicit custom format: "shortcut|<action>|<categoryOrEmpty>|<uriOrEmpty>"
        if (target.startsWith("shortcut|")) {
            val parts = target.split("|", limit = 4)
            val action = parts.getOrNull(1).orEmpty().ifBlank { Intent.ACTION_VIEW }
            val category = parts.getOrNull(2).orEmpty()
            val uriStr = parts.getOrNull(3).orEmpty().trim()
            val parsedUri = if (uriStr.isNotEmpty()) {
                val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return null
                val scheme = uri.scheme?.lowercase() ?: return null
                if (scheme !in allowedIntentSchemes) return null
                uri
            } else null
            return Intent(action).apply {
                if (category.isNotBlank()) addCategory(category)
                if (parsedUri != null) data = parsedUri
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        val template = builtInTemplates.firstOrNull { it.id == target } ?: return null
        return Intent(template.intentAction).apply {
            template.intentCategory?.let { addCategory(it) }
            template.intentUri?.let { data = Uri.parse(it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun sanitizeExternalHttpUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val lower = trimmed.lowercase()
        val hasScheme = trimmed.contains("://") || trimmed.startsWith("javascript:", ignoreCase = true) ||
            trimmed.startsWith("file:", ignoreCase = true) || trimmed.startsWith("content:", ignoreCase = true) ||
            trimmed.startsWith("intent:", ignoreCase = true)
        val candidate = when {
            lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
            hasScheme -> return null
            else -> "https://$trimmed"
        }
        val uri = runCatching { java.net.URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.trim()
        if ((scheme != "http" && scheme != "https") || host.isNullOrBlank()) return null
        return candidate
    }

    fun encodeTemplateTarget(template: AndroidShortcutTemplate): String =
        "shortcut|${template.intentAction}|${template.intentCategory.orEmpty()}|${template.intentUri.orEmpty()}"

    fun encodeUrlTarget(url: String): String {
        val sanitized = sanitizeExternalHttpUrl(url)
            ?: throw IllegalArgumentException("Invalid or unsafe URL. Only http:// and https:// web URLs are allowed.")
        return "shortcut|${Intent.ACTION_VIEW}||$sanitized"
    }
}
