package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.BridgeStatus
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.model.GlassContrastMode
import com.example.qaz.model.GlassMaterialPreset
import com.example.qaz.model.QazNebulaGlassSpec
import com.example.qaz.model.QazSemanticPaletteMap
import com.example.qaz.model.QazWallpaperCropEngine
import com.example.qaz.model.WallpaperAspectTarget
import com.example.qaz.theme.QazAssetAudit
import com.example.qaz.theme.QazBubbleAssetCache
import com.example.qaz.theme.QazThemeAssetEntry
import com.example.qaz.theme.QazThemeManifest
import com.example.qaz.theme.QazThemePackageManager
import com.example.qaz.theme.ThemeValidationResult
import com.example.qaz.ui.QazCoinIcon
import com.example.qaz.ui.QazThemeStudioOverlay
import com.example.qaz.ui.SettingsScreen
import com.example.ui.theme.QazGemstoneTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase69NebulaGlassAndThemeSystemTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazBubbleAssetCache.clear()
        File(context.filesDir, "qaz_themes").deleteRecursively()
    }

    @Test
    fun nebulaGlassSpecDefinesUnifiedGeometryPresetsAndAmberDiscipline() {
        assertEquals("QAZ Nebula Glass / Vita Holo Bubble Deck", QazNebulaGlassSpec.SPEC_NAME)
        assertEquals(6, GlassMaterialPreset.entries.size)
        assertEquals(4, GlassContrastMode.entries.size)
        assertEquals(20, QazNebulaGlassSpec.coreBase20IconKeys.size)

        // Amber/gold reserved for diagnostics, warning, rescue, updates & power
        assertTrue(QazSemanticPaletteMap.isWarningAmberKey("diagnostics"))
        assertTrue(QazSemanticPaletteMap.isWarningAmberKey("rescue"))
        assertTrue(QazSemanticPaletteMap.isWarningAmberKey("updates"))
        assertTrue(QazSemanticPaletteMap.isWarningAmberKey("power"))
        assertFalse(QazSemanticPaletteMap.isWarningAmberKey("terminal"))
        assertFalse(QazSemanticPaletteMap.isWarningAmberKey("files"))
        assertFalse(QazSemanticPaletteMap.isWarningAmberKey("media"))
    }

    @Test
    fun assetAuditVerifiesAll20IconDrawablesTransparencyAndCatalogCompleteness() {
        val missing = QazAssetAudit.auditCatalogCompleteness()
        assertTrue("Expected all 20 base icons to resolve cleanly, missing=$missing", missing.isEmpty())

        val items = QazAssetAudit.auditIconDrawables(context)
        assertEquals(20, items.size)
        items.forEach { item ->
            assertTrue("Icon ${item.iconKey} should have valid width/height", item.widthPx > 0 && item.heightPx > 0)
            assertTrue("Icon ${item.iconKey} must retain alpha channel", item.hasTransparency)
            assertFalse("Icon ${item.iconKey} must not bake opaque checkerboard background", item.checkerboardSuspected)
        }
    }

    @Test
    fun themePackageValidatorRejectsTraversalDuplicatesBadFormatAndChecksumMismatch() {
        val validPng = createTinyPngBytes(64, 64)
        val validHash = QazThemePackageManager.sha256Hex(validPng)
        val baseManifest = QazThemeManifest(
            themeId = "unit_test_pack",
            name = "Unit Test Pack",
            version = "1.0.0",
            author = "QAZ Studio",
            license = "Apache-2.0",
            provenance = "Unit Test Asset",
            defaultMaterialPreset = GlassMaterialPreset.HOLO_PRISM,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "midnight",
            primaryHex = 0xFF2EE8FFL,
            secondaryHex = 0xFFB85CFFFFL,
            surfaceHex = 0xFF0A1024L,
            textHex = 0xFFF3F6FFL,
            iconCoverage = listOf("terminal"),
            assets = listOf(
                QazThemeAssetEntry(
                    assetId = "icon_term",
                    semanticKey = "terminal",
                    relativePath = "icons/terminal.png",
                    sha256 = validHash,
                    byteSize = validPng.size.toLong(),
                    widthPx = 64,
                    heightPx = 64,
                    format = "PNG",
                ),
            ),
            isBuiltIn = false,
        )

        val okResult = QazThemePackageManager.validatePackageFiles(
            manifest = baseManifest,
            filesByPath = mapOf("icons/terminal.png" to validPng),
        )
        assertTrue(okResult is ThemeValidationResult.Valid)

        // Path traversal rejected
        val traversalResult = QazThemePackageManager.validatePackageFiles(
            manifest = baseManifest.copy(
                assets = listOf(baseManifest.assets.first().copy(relativePath = "../evil/terminal.png")),
            ),
            filesByPath = mapOf("../evil/terminal.png" to validPng),
        )
        assertTrue(traversalResult is ThemeValidationResult.Rejected)

        // Duplicate asset IDs rejected
        val dupResult = QazThemePackageManager.validatePackageFiles(
            manifest = baseManifest.copy(
                assets = listOf(
                    baseManifest.assets.first(),
                    baseManifest.assets.first().copy(semanticKey = "files"),
                ),
            ),
            filesByPath = mapOf("icons/terminal.png" to validPng),
        )
        assertTrue(dupResult is ThemeValidationResult.Rejected)

        // Invalid non-image binary format rejected (.so / ELF header)
        val fakeElf = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte(), 0, 1, 2, 3, 4, 5, 6, 7, 8)
        val badFormatResult = QazThemePackageManager.validatePackageFiles(
            manifest = baseManifest.copy(
                assets = listOf(baseManifest.assets.first().copy(sha256 = QazThemePackageManager.sha256Hex(fakeElf))),
            ),
            filesByPath = mapOf("icons/terminal.png" to fakeElf),
        )
        assertTrue(badFormatResult is ThemeValidationResult.Rejected)

        // Corrupted SHA-256 rejected
        val badShaResult = QazThemePackageManager.validatePackageFiles(
            manifest = baseManifest.copy(
                assets = listOf(baseManifest.assets.first().copy(sha256 = "0".repeat(64))),
            ),
            filesByPath = mapOf("icons/terminal.png" to validPng),
        )
        assertTrue(badShaResult is ThemeValidationResult.Rejected)
    }

    @Test
    fun atomicThemeImportSafIconImportAndZipExportIsolatePrivateFiles() {
        // Place unrelated secret file in app filesDir to ensure theme export never leaks it
        val unrelatedPrivate = File(context.filesDir, "private_user_secret.txt").apply {
            writeText("DO_NOT_EXPORT")
        }

        val pngBytes = createTinyPngBytes(48, 48)
        val sha = QazThemePackageManager.sha256Hex(pngBytes)
        val manifest = QazThemeManifest(
            themeId = "custom_nebula",
            name = "Custom Nebula",
            version = "1.2.0",
            author = "Tester",
            license = "CC-BY-4.0",
            provenance = "Local Authoring",
            defaultMaterialPreset = GlassMaterialPreset.FLUID_NEBULA,
            recommendedContrastMode = GlassContrastMode.STANDARD,
            wallpaperFamily = "midnight",
            primaryHex = 0xFF39E5B6L,
            secondaryHex = 0xFF3A86FFL,
            surfaceHex = 0xFF0A1024L,
            textHex = 0xFFF3F6FFL,
            iconCoverage = listOf("terminal"),
            assets = listOf(
                QazThemeAssetEntry("a1", "terminal", "icons/terminal.png", sha, pngBytes.size.toLong(), 48, 48, "PNG"),
            ),
            isBuiltIn = false,
        )
        val validZip = buildThemeZipBytes(manifest.toJsonString(), mapOf("icons/terminal.png" to pngBytes))
        val importRes = QazThemePackageManager.importThemeArchiveBytesAtomically(context, validZip)
        assertTrue("Expected atomic theme import success", importRes.isSuccess)
        assertTrue(QazThemePackageManager.listAvailableThemes(context).any { it.themeId == "custom_nebula" })

        // Attempt bad archive with traversal & same themeId -> active custom_nebula remains intact!
        val badZip = buildThemeZipBytes(
            manifest.copy(assets = listOf(QazThemeAssetEntry("a1", "terminal", "../../escape.png", sha, 10, 48, 48, "PNG"))).toJsonString(),
            mapOf("../../escape.png" to pngBytes),
        )
        val failedImport = QazThemePackageManager.importThemeArchiveBytesAtomically(context, badZip)
        assertTrue(failedImport.isFailure)
        assertEquals("Custom Nebula", QazThemePackageManager.resolveThemeOrFallback(context, "custom_nebula").name)

        // SAF custom icon import via file URI
        val iconTmp = File(context.cacheDir, "user_icon_files.png").apply { writeBytes(pngBytes) }
        val safIconRes = QazThemePackageManager.importCustomIconFromSaf(context, Uri.fromFile(iconTmp), "files")
        assertTrue(safIconRes.isSuccess)
        assertNotNullCustomFile("custom_saf_icons", "files")

        // Export ZIP contains only manifest, license, and custom_nebula assets
        val exportedZip = QazThemePackageManager.exportThemeToZipBytes(context, "custom_nebula")
        val exportedNames = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(exportedZip)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                exportedNames += e.name
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        assertTrue(exportedNames.contains("manifest.json"))
        assertTrue(exportedNames.contains("LICENSE_PROVENANCE.txt"))
        assertTrue(exportedNames.contains("icons/terminal.png"))
        assertFalse(exportedNames.any { it.contains("private_user_secret") })
        unrelatedPrivate.delete()
    }

    @Test
    fun bubbleAssetCacheEvictsDeterministicallyAndPredecodesActivePageOnly() {
        val loaded = QazBubbleAssetCache.predecodeVisiblePageIcons(
            context = context,
            visibleIconKeys = listOf("terminal", "files", "media"),
            themeId = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
        )
        assertEquals(3, loaded)
        assertTrue(QazBubbleAssetCache.currentSizeKb() <= QazBubbleAssetCache.maxSizeKb())

        // Insert 3 x 1024x1024 ARGB bitmaps (4 MB each = 12 MB total) to force deterministic LRU eviction past 8 MB cap
        val big1 = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888).asImageBitmap()
        val big2 = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888).asImageBitmap()
        val big3 = Bitmap.createBitmap(1024, 1024, Bitmap.Config.ARGB_8888).asImageBitmap()
        QazBubbleAssetCache.putForTest("evict_1", big1)
        QazBubbleAssetCache.putForTest("evict_2", big2)
        QazBubbleAssetCache.putForTest("evict_3", big3)

        assertTrue("Cache size should remain within 8 MB budget", QazBubbleAssetCache.currentSizeKb() <= QazBubbleAssetCache.maxSizeKb())
        assertTrue("Oldest entry should be evicted deterministically", QazBubbleAssetCache.getCached("evict_1") == null)
        assertTrue(QazBubbleAssetCache.evictionCount > 0)
    }

    @Test
    fun wallpaperCropEngineLabelsFullHdVsHdHonestlyAndComputesFocalCrops() {
        val midnight = QazWallpaperCropEngine.metadataFor("midnight")
        val classic = QazWallpaperCropEngine.metadataFor("classic")
        val fuji = QazWallpaperCropEngine.metadataFor("neon_fuji")
        val cat = QazWallpaperCropEngine.metadataFor("neon_cat")

        assertEquals(1920, midnight.widthPx)
        assertEquals(1080, midnight.heightPx)
        assertEquals("Full HD 1920×1080", midnight.resolutionTierLabel)
        assertFalse(classic.resolutionTierLabel.contains("4K"))
        assertEquals("HD 1279×720", fuji.resolutionTierLabel)
        assertEquals("HD 1279×720", cat.resolutionTierLabel)

        val portraitCrop = QazWallpaperCropEngine.cropFor("neon_fuji", WallpaperAspectTarget.PORTRAIT_PHONE, GlassContrastMode.HIGH_CONTRAST_LOW_GLOW)
        val landscapeCrop = QazWallpaperCropEngine.cropFor("neon_fuji", WallpaperAspectTarget.LANDSCAPE_16_9, GlassContrastMode.STANDARD)
        assertTrue(portraitCrop.bottomScrimAlpha > landscapeCrop.bottomScrimAlpha)
        assertEquals(WallpaperAspectTarget.PORTRAIT_PHONE, QazWallpaperCropEngine.targetForViewport(412f, 915f))
        assertEquals(WallpaperAspectTarget.LANDSCAPE_16_9, QazWallpaperCropEngine.targetForViewport(1280f, 720f))
    }

    @Test
    fun builtInThemesAndContrastChecksPassWcagAaAndPreferencesPersist() = runBlocking {
        assertEquals(6, QazThemePackageManager.builtInThemes.size)
        QazThemePackageManager.builtInThemes.forEach { manifest ->
            val checks = QazAssetAudit.evaluateThemeContrast(manifest)
            assertEquals(3, checks.size)
            checks.forEach { chk ->
                assertTrue("Theme ${manifest.themeId} failed WCAG AA on ${chk.presetName}", chk.meetsWcagAaNormal)
            }
        }

        val repo = QazPreferencesRepository(context)
        repo.setGlassMaterialPreset(GlassMaterialPreset.CARBON_STARFIELD.name)
        repo.setActiveThemePackId("emerald_workshop")
        repo.setGlassContrastMode(GlassContrastMode.HIGH_CONTRAST_LOW_GLOW.name)

        val prefs = repo.preferences.first()
        assertEquals("CARBON_STARFIELD", prefs.glassMaterialPreset)
        assertEquals("emerald_workshop", prefs.activeThemePackId)
        assertEquals("HIGH_CONTRAST_LOW_GLOW", prefs.glassContrastMode)
    }

    @Test
    fun themeStudioAndSettingsRenderPresetsAccessibilityAndPackageInspector() {
        var appliedThemeId: String? = null
        var appliedPreset: GlassMaterialPreset? = null
        var appliedContrast: GlassContrastMode? = null
        val studioVisible = androidx.compose.runtime.mutableStateOf(false)

        composeTestRule.setContent {
            QazGemstoneTheme {
                androidx.compose.foundation.layout.Box {
                    androidx.compose.foundation.layout.Column {
                        Row {
                            QazCoinIcon(
                                label = "Terminal",
                                iconKey = "terminal",
                                materialPreset = GlassMaterialPreset.CLEAR_LENS,
                                contrastMode = GlassContrastMode.HIGH_CONTRAST_LOW_GLOW,
                                testTag = "glass_test_clear",
                                onClick = {},
                            )
                            QazCoinIcon(
                                label = "Rescue",
                                iconKey = "rescue",
                                materialPreset = GlassMaterialPreset.AMBER_SIGNAL,
                                contrastMode = GlassContrastMode.REDUCED_DETAIL,
                                testTag = "glass_test_reduced",
                                onClick = {},
                            )
                            QazCoinIcon(
                                label = "Files",
                                iconKey = "files",
                                materialPreset = GlassMaterialPreset.PEARL_FROST,
                                contrastMode = GlassContrastMode.MONOCHROME,
                                testTag = "glass_test_mono",
                                onClick = {},
                            )
                        }
                        SettingsScreen(
                            preferences = QazUserPreferences(),
                            bridgeStatus = com.example.qaz.core.ManagedBridgeAdapter.inspectStatus(false),
                            onSelectWallpaper = {},
                            onSetAudioEnabled = {},
                            onSetAudioVolume = {},
                            onSetFontSize = {},
                            onSetManagedBridge = {},
                            onOpenThemeStudio = { studioVisible.value = true },
                        )
                    }
                    if (studioVisible.value) {
                        QazThemeStudioOverlay(
                            availableThemes = QazThemePackageManager.builtInThemes,
                            activeThemeId = QazThemePackageManager.CORE_FALLBACK_THEME_ID,
                            activePreset = GlassMaterialPreset.HOLO_PRISM,
                            activeContrastMode = GlassContrastMode.STANDARD,
                            activeWallpaperFamily = "midnight",
                            onApplySelection = { manifest, preset, contrast, _ ->
                                appliedThemeId = manifest.themeId
                                appliedPreset = preset
                                appliedContrast = contrast
                                studioVisible.value = false
                            },
                            onPickCustomIconSaf = {},
                            onPickThemeArchiveSaf = {},
                            onExportThemeSaf = {},
                            onDismiss = { studioVisible.value = false },
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_open_theme_studio_btn"))
        composeTestRule.onNodeWithTag("settings_open_theme_studio_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("theme_studio_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_studio_backdrop_bright_daylight").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("theme_studio_lazy_column")
            .performScrollToNode(hasTestTag("theme_studio_preset_fluid_nebula"))
        composeTestRule.onNodeWithTag("theme_studio_preset_fluid_nebula").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("theme_studio_lazy_column")
            .performScrollToNode(hasTestTag("theme_studio_contrast_monochrome"))
        composeTestRule.onNodeWithTag("theme_studio_contrast_monochrome").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("theme_studio_apply_btn").performClick()

        assertEquals(QazThemePackageManager.CORE_FALLBACK_THEME_ID, appliedThemeId)
        assertEquals(GlassMaterialPreset.FLUID_NEBULA, appliedPreset)
        assertEquals(GlassContrastMode.MONOCHROME, appliedContrast)
    }

    private fun assertNotNullCustomFile(themeId: String, key: String) {
        val f = QazThemePackageManager.customAssetFile(context, themeId, key)
        assertTrue("Expected custom SAF file for $themeId:$key", f != null && f.exists())
    }

    private fun createTinyPngBytes(width: Int, height: Int): ByteArray {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(0x00000000)
        bmp.setPixel(width / 2, height / 2, 0xFF2EE8FF.toInt())
        return ByteArrayOutputStream().use { baos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }
    }

    private fun buildThemeZipBytes(manifestJson: String, files: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestJson.encodeToByteArray())
            zos.closeEntry()
            files.forEach { (path, bytes) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
