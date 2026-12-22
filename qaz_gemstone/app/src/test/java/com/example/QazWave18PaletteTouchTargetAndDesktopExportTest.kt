package com.example

import com.example.qaz.contracts.QazCapabilityTruthRegistry
import com.example.qaz.model.DesktopRoute
import com.example.qaz.ui.QAZ_WAVE_EXTENDED_PALETTE_ENTRIES
import com.example.qaz.ui.resolveDesktopRouteForCommand
import com.example.qaz.ui.searchExtendedCommandPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QazWave18PaletteTouchTargetAndDesktopExportTest {

    @Test
    fun extendedCommandPaletteRoutesAllWaveLabsDeterministically() {
        val expectedRoutes = mapOf(
            "act_qaz_link" to DesktopRoute.QAZ_LINK_HUB,
            "act_keyboard_studio" to DesktopRoute.QAZ_PRO_KEYBOARD,
            "act_power_governor" to DesktopRoute.POWER_MANAGER,
            "act_packages_sbom" to DesktopRoute.PACKAGE_MANAGER,
            "act_skullgems_dsp" to DesktopRoute.MEDIA_PLAYER,
            "act_x11_display" to DesktopRoute.X11_DISPLAY,
        )

        assertEquals(expectedRoutes.size, QAZ_WAVE_EXTENDED_PALETTE_ENTRIES.size)
        QAZ_WAVE_EXTENDED_PALETTE_ENTRIES.forEach { entry ->
            assertEquals(expectedRoutes[entry.id], resolveDesktopRouteForCommand(entry))
        }
    }

    @Test
    fun extendedCommandPaletteFuzzySearchFindsImeSbomDspThermalAndX11() {
        assertTrue(searchExtendedCommandPalette("ime").any { it.id == "act_keyboard_studio" })
        assertTrue(searchExtendedCommandPalette("sbom").any { it.id == "act_packages_sbom" })
        assertTrue(searchExtendedCommandPalette("fft").any { it.id == "act_skullgems_dsp" })
        assertTrue(searchExtendedCommandPalette("thermal").any { it.id == "act_power_governor" })
        assertTrue(searchExtendedCommandPalette("x11").any { it.id == "act_x11_display" })
        assertTrue(searchExtendedCommandPalette("qr").any { it.id == "act_qaz_link" })
        assertFalse(QazCapabilityTruthRegistry.hasUnverifiedL4Claims())
    }
}
