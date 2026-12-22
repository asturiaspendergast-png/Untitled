package com.example.qaz.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.QazIconCatalog
import com.example.qaz.model.QazNebulaGlassSpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class QazThemeAssetEntry(
    val assetId: String,
    val semanticKey: String,
    val relativePath: String,
    val sha256: String,
    val byteSize: Long,
    val widthPx: Int,
    val heightPx: Int,
    val format: String,
)

data class QazThemeManifest(
    val themeId: String,
    val name: String,
    val version: String,
    val author: String,
    val license: String,
    val provenance: String,
    val defaultMaterialPreset: GlassMaterialPreset,
    val recommendedContrastMode: GlassContrastMode,
    val wallpaperFamily: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceHex: Long,
    val textHex: Long,
    val iconCoverage: List<String>,
    val assets: List<QazThemeAssetEntry> = emptyList(),
    val isBuiltIn: Boolean = true,
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("themeId", themeId)
        root.put("name", name)
        root.put("version", version)
        root.put("author", author)
        root.put("license", license)
        root.put("provenance", provenance)
        root.put("defaultMaterialPreset", defaultMaterialPreset.name)
        root.put("recommendedContrastMode", recommendedContrastMode.name)
        root.put("wallpaperFamily", wallpaperFamily)
        root.put("primaryHex", "%08X".format(primaryHex))
        root.put("secondaryHex", "%08X".format(secondaryHex))
        root.put("surfaceHex", "%08X".format(surfaceHex))
        root.put("textHex", "%08X".format(textHex))
        root.put("iconCoverage", JSONArray(iconCoverage))
        val arr = JSONArray()
        assets.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("assetId", entry.assetId)
                    put("semanticKey", entry.semanticKey)
                    put("relativePath", entry.relativePath)
                    put("sha256", entry.sha256)
                    put("byteSize", entry.byteSize)
                    put("widthPx", entry.widthPx)
                    put("heightPx", entry.heightPx)
                    put("format", entry.format)
                },
            )
        }
        root.put("assets", arr)
        return root.toString(2)
    }

    companion object {
        fun fromJsonString(raw: String, builtIn: Boolean = false): QazThemeManifest {
            val obj = JSONObject(raw)
            val themeId = obj.optString("themeId", "").trim()
            val name = obj.optString("name", "").trim()
            require(themeId.isNotEmpty() && name.isNotEmpty()) { "Theme manifest missing themeId or name." }
            val covArr = obj.optJSONArray("iconCoverage") ?: JSONArray()
            val coverage = buildList {
                for (i in 0 until covArr.length()) {
                    val v = covArr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
            val assetArr = obj.optJSONArray("assets") ?: JSONArray()
            val assets = buildList {
                for (i in 0 until assetArr.length()) {
                    val item = assetArr.getJSONObject(i)
                    add(
                        QazThemeAssetEntry(
                            assetId = item.optString("assetId", "").trim(),
                            semanticKey = item.optString("semanticKey", "").trim(),
                            relativePath = item.optString("relativePath", "").trim(),
                            sha256 = item.optString("sha256", "").trim().lowercase(),
                            byteSize = item.optLong("byteSize", 0L),
                            widthPx = item.optInt("widthPx", 0),
                            heightPx = item.optInt("heightPx", 0),
                            format = item.optString("format", "PNG").trim().uppercase(),
                        ),
                    )
                }
            }
            fun parseHex(key: String, fallback: Long): Long {
                val str = obj.optString(key, "").removePrefix("#").removePrefix("0x").trim()
                return str.toLongOrNull(16) ?: fallback
            }
            return QazThemeManifest(
                themeId = themeId,
                name = name,
                version = obj.optString("version", "1.0.0"),
                author = obj.optString("author", "Unknown Author"),
                license = obj.optString("license", "User Imported / Unspecified"),
                provenance = obj.optString("provenance", "User SAF Archive"),
                defaultMaterialPreset = GlassMaterialPreset.fromNameOrDefault(obj.optString("defaultMaterialPreset")),
                recommendedContrastMode = GlassContrastMode.fromNameOrDefault(obj.optString("recommendedContrastMode")),
                wallpaperFamily = obj.optString("wallpaperFamily", "midnight"),
                primaryHex = parseHex("primaryHex", 0xFF2EE8FFL),
                secondaryHex = parseHex("secondaryHex", 0xFFB85CFFFFL),
                surfaceHex = parseHex("surfaceHex", 0xFF0A1024L),
                textHex = parseHex("textHex", 0xFFF3F6FFL),
                iconCoverage = coverage,
                assets = assets,
                isBuiltIn = builtIn,
            )
        }
    }
}

sealed interface ThemeValidationResult {
    data class Valid(val manifest: QazThemeManifest, val totalBytes: Long, val estimatedBitmapBytes: Long) : ThemeValidationResult
    data class Rejected(val reason: String) : ThemeValidationResult
}

/**
 * Bounded LRU decoded bitmap cache with deterministic eviction & page-scoped predecode (Roadmap 146, 147).
 */
object QazBubbleAssetCache {
    private const val MAX_CACHE_KB = 8 * 1024 // 8 MB deterministic cap

    private val lru = object : LruCache<String, ImageBitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            val bytes = value.width * value.height * 4L
            return (bytes / 1024L).toInt().coerceAtLeast(1)
        }
    }

    var evictionCount: Int = 0
        private set

    fun getOrLoadDrawable(context: Context, iconKey: String, themeId: String): ImageBitmap? {
        val cacheKey = "${themeId}:${iconKey}"
        lru.get(cacheKey)?.let { return it }

        // Check if custom imported PNG/WEBP exists in private theme workspace first
        val customFile = QazThemePackageManager.customAssetFile(context, themeId, iconKey)
        val decoded: Bitmap? = runCatching {
            if (customFile != null && customFile.exists()) {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(customFile.absolutePath, boundsOpts)
                var sample = 1
                val maxTilePx = 256
                while (boundsOpts.outWidth / (sample * 2) >= maxTilePx &&
                    boundsOpts.outHeight / (sample * 2) >= maxTilePx
                ) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(customFile.absolutePath, decodeOpts)
            } else {
                val resId = QazIconCatalog.drawableForKey(iconKey)
                BitmapFactory.decodeResource(context.resources, resId)
            }
        }.getOrNull()
        val imageBitmap = decoded?.asImageBitmap() ?: return null
        val beforeCount = lru.evictionCount()
        lru.put(cacheKey, imageBitmap)
        if (lru.evictionCount() > beforeCount) {
            evictionCount += (lru.evictionCount() - beforeCount)
        }
        return imageBitmap
    }

    fun putForTest(cacheKey: String, bitmap: ImageBitmap) {
        val before = lru.evictionCount()
        lru.put(cacheKey, bitmap)
        if (lru.evictionCount() > before) evictionCount += (lru.evictionCount() - before)
    }

    fun getCached(cacheKey: String): ImageBitmap? = lru.get(cacheKey)

    fun currentSizeKb(): Int = lru.size()

    fun maxSizeKb(): Int = lru.maxSize()

    fun clear() {
        lru.evictAll()
    }

    /**
     * Dynamically adjusts the LRU cap to match the active QAZ memory budget (Roadmap 415).
     */
    fun resizeBudgetKb(maxKb: Int) {
        val clamped = maxKb.coerceIn(2 * 1024, 16 * 1024)
        lru.resize(clamped)
    }

    fun cachedEntryCount(): Int = lru.snapshot().size

    /**
     * Releases off-screen decoded icon bitmaps promptly while retaining visible desktop/folder keys (Roadmap 404, 405).
     */
    fun retainVisibleKeys(themeId: String, visibleIconKeys: Set<String>): Int {
        val allowed = visibleIconKeys.map { "$themeId:$it" }.toSet()
        var released = 0
        val keys = lru.snapshot().keys.toList()
        keys.forEach { key ->
            if (key !in allowed) {
                if (lru.remove(key) != null) {
                    released++
                }
            }
        }
        if (released > 0) evictionCount += released
        return released
    }

    /**
     * Predecodes strictly the icon keys visible on the active desktop page (Roadmap 147, 404, 405).
     */
    fun predecodeVisiblePageIcons(context: Context, visibleIconKeys: List<String>, themeId: String): Int {
        val distinct = visibleIconKeys.distinct()
        var count = 0
        distinct.forEach { key ->
            if (getOrLoadDrawable(context, key, themeId) != null) count++
        }
        return count
    }
}

/**
 * Manages built-in QAZ theme packs, SAF custom icon import, atomic ZIP theme package import/validation,
 * and private-only theme export (Roadmap 126-134, 143-145).
 */
object QazThemePackageManager {
    const val CORE_FALLBACK_THEME_ID = "core_glass_gemstone"
    const val MAX_PACKAGE_BYTES = 16L * 1024L * 1024L
    const val MAX_SINGLE_ASSET_BYTES = 4L * 1024L * 1024L
    const val MAX_DECODED_BITMAP_BYTES = 24L * 1024L * 1024L
    const val MAX_IMAGE_DIM_PX = 2048

    val builtInThemes: List<QazThemeManifest> = listOf(
        QazThemeManifest(
            themeId = CORE_FALLBACK_THEME_ID,
            name = "Core Glass Gemstone",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in fallback pack (drawable-nodpi/qaz_icon_*.png)",
            defaultMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "midnight",
            primaryHex = 0xFF2EE8FFL,
            secondaryHex = 0xFFB85CFFFFL,
            surfaceHex = 0xFF0A1024L,
            textHex = 0xFFF3F6FFL,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
        QazThemeManifest(
            themeId = "neon_district",
            name = "Neon District",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in variant pack",
            defaultMaterialPreset = GlassMaterialPreset.FLUID_NEBULA,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "neon_fuji",
            primaryHex = 0xFF38E8FFL,
            secondaryHex = 0xFFFF3DA5L,
            surfaceHex = 0xFF0E1428L,
            textHex = 0xFFF5FAFFL,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
        QazThemeManifest(
            themeId = "midnight_signal",
            name = "Midnight Signal",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in stealth variant pack",
            defaultMaterialPreset = GlassMaterialPreset.CARBON_STARFIELD,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "midnight",
            primaryHex = 0xFF8FD9FFL,
            secondaryHex = 0xFF6272A4L,
            surfaceHex = 0xFF070A12L,
            textHex = 0xFFE6F1FFL,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
        QazThemeManifest(
            themeId = "emerald_workshop",
            name = "Emerald Workshop",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in dev-focus variant pack",
            defaultMaterialPreset = GlassMaterialPreset.CLEAR_LENS,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "classic",
            primaryHex = 0xFF39E5B6L,
            secondaryHex = 0xFF2EE8FFL,
            surfaceHex = 0xFF061614L,
            textHex = 0xFFE9FFF6L,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
        QazThemeManifest(
            themeId = "amber_rescue",
            name = "Amber Rescue",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in diagnostic & recovery high-visibility pack",
            defaultMaterialPreset = GlassMaterialPreset.AMBER_SIGNAL,
            recommendedContrastMode = GlassContrastMode.HIGH_CONTRAST_LOW_GLOW,
            wallpaperFamily = "midnight",
            primaryHex = 0xFFFFB648L,
            secondaryHex = 0xFFFF6E54L,
            surfaceHex = 0xFF1A1008L,
            textHex = 0xFFFFF5E6L,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
        QazThemeManifest(
            themeId = "flat_glyph_companion",
            name = "Flat Glyph Companion",
            version = "11.0.0",
            author = "QAZ Gemstone Studio",
            license = "QAZ Standalone Original Artwork",
            provenance = "Built-in reduced-detail crisp glyph pack",
            defaultMaterialPreset = GlassMaterialPreset.PEARL_FROST,
            recommendedContrastMode = GlassContrastMode.REDUCED_DETAIL,
            wallpaperFamily = "midnight",
            primaryHex = 0xFFD9C7FFL,
            secondaryHex = 0xFF70D8FFL,
            surfaceHex = 0xFF0D1120L,
            textHex = 0xFFFFFFFFL,
            iconCoverage = QazNebulaGlassSpec.coreBase20IconKeys,
            isBuiltIn = true,
        ),
    )

    fun listAvailableThemes(context: Context): List<QazThemeManifest> {
        val root = File(context.filesDir, "qaz_themes")
        val custom = if (root.exists()) {
            root.listFiles()
                ?.filter { it.isDirectory && it.name.startsWith("pack_") }
                ?.mapNotNull { dir ->
                    val manifestFile = File(dir, "manifest.json")
                    if (!manifestFile.exists()) return@mapNotNull null
                    runCatching { QazThemeManifest.fromJsonString(manifestFile.readText(), builtIn = false) }.getOrNull()
                }
                .orEmpty()
        } else emptyList()
        return builtInThemes + custom
    }

    fun resolveThemeOrFallback(context: Context, themeId: String?): QazThemeManifest =
        listAvailableThemes(context).firstOrNull { it.themeId == themeId }
            ?: builtInThemes.first()

    fun customAssetFile(context: Context, themeId: String, semanticKey: String): File? {
        if (builtInThemes.any { it.themeId == themeId }) return null
        val packDir = File(context.filesDir, "qaz_themes/pack_${sanitizeSegment(themeId)}")
        val png = File(packDir, "icons/${sanitizeSegment(semanticKey)}.png")
        if (png.exists()) return png
        val webp = File(packDir, "icons/${sanitizeSegment(semanticKey)}.webp")
        return if (webp.exists()) webp else null
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.startsWith("/") || path.startsWith("\\") || path.contains('\u0000')) return false
        if (path.contains("..") || path.contains("\\")) return false
        return path.split('/').none { it.isEmpty() || it == "." || it == ".." }
    }

    fun detectImageFormatAndBounds(bytes: ByteArray): Triple<String, Int, Int>? {
        if (bytes.size < 12) return null
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isRiffWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()
        val fmt = when {
            isPng -> "PNG"
            isRiffWebp -> "WEBP"
            isJpeg -> "JPEG"
            else -> return null
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        return Triple(fmt, opts.outWidth, opts.outHeight)
    }

    fun validatePackageFiles(
        manifest: QazThemeManifest,
        filesByPath: Map<String, ByteArray>,
    ): ThemeValidationResult {
        if (manifest.themeId.isBlank() || manifest.themeId != sanitizeSegment(manifest.themeId)) {
            return ThemeValidationResult.Rejected("Invalid themeId '${manifest.themeId}'.")
        }
        if (manifest.license.isBlank() || manifest.provenance.isBlank()) {
            return ThemeValidationResult.Rejected("Theme manifest must include license and provenance metadata.")
        }
        var totalSize = 0L
        var estimatedDecodedBytes = 0L
        val seenAssetIds = HashSet<String>()
        val seenSemanticKeys = HashSet<String>()
        for (entry in manifest.assets) {
            if (entry.assetId.isBlank() || !seenAssetIds.add(entry.assetId)) {
                return ThemeValidationResult.Rejected("Duplicate or empty assetId '${entry.assetId}'.")
            }
            if (entry.semanticKey.isBlank() || !seenSemanticKeys.add(entry.semanticKey)) {
                return ThemeValidationResult.Rejected("Duplicate or empty semanticKey '${entry.semanticKey}'.")
            }
            if (!isSafeRelativePath(entry.relativePath)) {
                return ThemeValidationResult.Rejected("Unsafe path traversal rejected: '${entry.relativePath}'.")
            }
            val data = filesByPath[entry.relativePath]
                ?: return ThemeValidationResult.Rejected("Missing archive asset '${entry.relativePath}'.")
            if (data.size > MAX_SINGLE_ASSET_BYTES) {
                return ThemeValidationResult.Rejected("Asset '${entry.relativePath}' exceeds 4 MB limit.")
            }
            totalSize += data.size.toLong()
            if (totalSize > MAX_PACKAGE_BYTES) {
                return ThemeValidationResult.Rejected("Theme package exceeds 16 MB size limit.")
            }
            val actualHash = sha256Hex(data)
            if (entry.sha256.isNotBlank() && !entry.sha256.equals(actualHash, ignoreCase = true)) {
                return ThemeValidationResult.Rejected("SHA-256 mismatch for '${entry.relativePath}'.")
            }
            val detected = detectImageFormatAndBounds(data)
                ?: return ThemeValidationResult.Rejected("Invalid image format in '${entry.relativePath}' (PNG/WEBP/JPEG only).")
            val (_, w, h) = detected
            if (w > MAX_IMAGE_DIM_PX || h > MAX_IMAGE_DIM_PX) {
                return ThemeValidationResult.Rejected("Image '${entry.relativePath}' exceeds ${MAX_IMAGE_DIM_PX}px dimension limit.")
            }
            estimatedDecodedBytes += w.toLong() * h.toLong() * 4L
            if (estimatedDecodedBytes > MAX_DECODED_BITMAP_BYTES) {
                return ThemeValidationResult.Rejected("Theme decoded bitmap memory exceeds 24 MB budget.")
            }
        }
        return ThemeValidationResult.Valid(manifest, totalSize, estimatedDecodedBytes)
    }

    /**
     * Atomically imports a validated ZIP theme archive or rejects without mutating active packs (Roadmap 128-131).
     */
    fun importThemeArchiveBytesAtomically(
        context: Context,
        zipBytes: ByteArray,
    ): Result<QazThemeManifest> {
        if (zipBytes.size > MAX_PACKAGE_BYTES) {
            return Result.failure(IllegalArgumentException("Archive exceeds 16 MB limit."))
        }
        val files = linkedMapOf<String, ByteArray>()
        ZipInputStream(BufferedInputStream(ByteArrayInputStream(zipBytes))).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            var totalRead = 0L
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory) {
                    if (!isSafeRelativePath(name)) {
                        return Result.failure(IllegalArgumentException("Unsafe zip path rejected: '$name'."))
                    }
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var n = zis.read(buf)
                    while (n > 0) {
                        totalRead += n
                        if (totalRead > MAX_PACKAGE_BYTES) {
                            return Result.failure(IllegalArgumentException("Uncompressed archive exceeds 16 MB limit."))
                        }
                        out.write(buf, 0, n)
                        n = zis.read(buf)
                    }
                    if (files.containsKey(name)) {
                        return Result.failure(IllegalArgumentException("Duplicate archive entry '$name'."))
                    }
                    files[name] = out.toByteArray()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        val manifestBytes = files["manifest.json"]
            ?: return Result.failure(IllegalArgumentException("Theme archive missing manifest.json."))
        val parsed = runCatching { QazThemeManifest.fromJsonString(manifestBytes.decodeToString(), builtIn = false) }
            .getOrElse { return Result.failure(it) }

        val normalizedAssets = parsed.assets.map { asset ->
            val raw = files[asset.relativePath]
            val dims = if (raw != null) detectImageFormatAndBounds(raw) else null
            if (raw != null && dims != null) {
                asset.copy(
                    sha256 = asset.sha256.ifBlank { sha256Hex(raw) },
                    byteSize = raw.size.toLong(),
                    widthPx = dims.second,
                    heightPx = dims.third,
                    format = dims.first,
                )
            } else asset
        }
        val enrichedManifest = parsed.copy(assets = normalizedAssets)
        val validation = validatePackageFiles(enrichedManifest, files)
        if (validation is ThemeValidationResult.Rejected) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }

        val themesRoot = File(context.filesDir, "qaz_themes").apply { mkdirs() }
        val stagingDir = File(themesRoot, "staging_${System.currentTimeMillis()}").apply { mkdirs() }
        val targetDir = File(themesRoot, "pack_${sanitizeSegment(enrichedManifest.themeId)}")
        return try {
            enrichedManifest.assets.forEach { asset ->
                val raw = files[asset.relativePath] ?: error("Missing asset ${asset.relativePath}")
                val ext = if (asset.format == "WEBP") "webp" else "png"
                val dest = File(stagingDir, "icons/${sanitizeSegment(asset.semanticKey)}.$ext")
                dest.parentFile?.mkdirs()
                dest.writeBytes(raw)
            }
            File(stagingDir, "manifest.json").writeText(enrichedManifest.toJsonString())
            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!stagingDir.renameTo(targetDir)) {
                stagingDir.copyRecursively(targetDir, overwrite = true)
                stagingDir.deleteRecursively()
            }
            Result.success(enrichedManifest)
        } catch (t: Throwable) {
            stagingDir.deleteRecursively()
            Result.failure(t)
        }
    }

    /**
     * Imports a user-authored custom icon PNG/WEBP from SAF into a private custom pack (Roadmap 144).
     */
    fun importCustomIconFromSaf(
        context: Context,
        uri: Uri,
        semanticKey: String,
    ): Result<QazThemeManifest> {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return Result.failure(IllegalArgumentException("Unable to read selected icon file."))
        if (raw.size > MAX_SINGLE_ASSET_BYTES) {
            return Result.failure(IllegalArgumentException("Icon file exceeds 4 MB limit."))
        }
        val detected = detectImageFormatAndBounds(raw)
            ?: return Result.failure(IllegalArgumentException("Selected file is not a valid PNG, WEBP, or JPEG image."))
        val (fmt, w, h) = detected
        if (w > MAX_IMAGE_DIM_PX || h > MAX_IMAGE_DIM_PX) {
            return Result.failure(IllegalArgumentException("Icon dimensions exceed ${MAX_IMAGE_DIM_PX}px."))
        }
        val cleanKey = sanitizeSegment(semanticKey).ifBlank { "terminal" }
        val ext = if (fmt == "WEBP") "webp" else "png"
        val customPackId = "custom_saf_icons"
        val existing = resolveThemeOrFallback(context, customPackId).let {
            if (it.themeId == customPackId) it else QazThemeManifest(
                themeId = customPackId,
                name = "Custom User Icons",
                version = "1.0.0",
                author = "User SAF Import",
                license = "User Authored / Personal Workspace",
                provenance = "Imported via Android Photo/Document Picker",
                defaultMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
                recommendedContrastMode = GlassContrastMode.STANDARD,
                wallpaperFamily = "midnight",
                primaryHex = 0xFF2EE8FFL,
                secondaryHex = 0xFFB85CFFFFL,
                surfaceHex = 0xFF0A1024L,
                textHex = 0xFFF3F6FFL,
                iconCoverage = emptyList(),
                assets = emptyList(),
                isBuiltIn = false,
            )
        }
        val assetEntry = QazThemeAssetEntry(
            assetId = "custom_$cleanKey",
            semanticKey = cleanKey,
            relativePath = "icons/$cleanKey.$ext",
            sha256 = sha256Hex(raw),
            byteSize = raw.size.toLong(),
            widthPx = w,
            heightPx = h,
            format = fmt,
        )
        val updatedAssets = existing.assets.filterNot { it.semanticKey == cleanKey } + assetEntry
        val updatedManifest = existing.copy(
            iconCoverage = updatedAssets.map { it.semanticKey }.distinct(),
            assets = updatedAssets,
            isBuiltIn = false,
        )
        val packDir = File(context.filesDir, "qaz_themes/pack_$customPackId").apply { mkdirs() }
        val iconDest = File(packDir, "icons/$cleanKey.$ext").apply { parentFile?.mkdirs() }
        iconDest.writeBytes(raw)
        File(packDir, "manifest.json").writeText(updatedManifest.toJsonString())
        QazBubbleAssetCache.clear()
        return Result.success(updatedManifest)
    }

    /**
     * Exports a standalone theme archive (.zip) containing ONLY its manifest & assets (Roadmap 145).
     */
    fun exportThemeToZipBytes(context: Context, themeId: String): ByteArray {
        val manifest = resolveThemeOrFallback(context, themeId)
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest.toJsonString().encodeToByteArray())
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("LICENSE_PROVENANCE.txt"))
            val notes = buildString {
                appendLine("Theme: ${manifest.name} (${manifest.themeId}) v${manifest.version}")
                appendLine("Author: ${manifest.author}")
                appendLine("License: ${manifest.license}")
                appendLine("Provenance: ${manifest.provenance}")
            }
            zos.write(notes.encodeToByteArray())
            zos.closeEntry()

            manifest.assets.forEach { asset ->
                val f = customAssetFile(context, manifest.themeId, asset.semanticKey)
                if (f != null && f.exists()) {
                    zos.putNextEntry(ZipEntry(asset.relativePath))
                    zos.write(f.readBytes())
                    zos.closeEntry()
                }
            }
        }
        return out.toByteArray()
    }

    private fun sanitizeSegment(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").trim('_')
}
