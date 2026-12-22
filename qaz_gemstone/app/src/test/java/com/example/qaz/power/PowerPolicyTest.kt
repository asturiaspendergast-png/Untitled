package com.example.qaz.power

import com.example.qaz.telemetry.ChargingState
import com.example.qaz.telemetry.DeviceSnapshot
import com.example.qaz.telemetry.MemoryMetrics
import com.example.qaz.telemetry.PowerThermalMetrics
import com.example.qaz.telemetry.QazHealthSnapshot
import com.example.qaz.telemetry.ThermalState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PowerPolicyTest {

    @Test
    fun `four power profiles map to distinct functional policies`() {
        val bal = PowerPolicy.forProfile(PowerProfile.BALANCED)
        val eco = PowerPolicy.forProfile(PowerProfile.EFFICIENCY)
        val low = PowerPolicy.forProfile(PowerProfile.LOW_RESOURCE)
        val perf = PowerPolicy.forProfile(PowerProfile.PERFORMANCE_PREVIEW)

        assertEquals(12_000L, bal.telemetryIntervalMs)
        assertEquals(25_000L, eco.telemetryIntervalMs)
        assertEquals(45_000L, low.telemetryIntervalMs)
        assertEquals(5_000L, perf.telemetryIntervalMs)

        assertTrue(bal.decorativeMotionEnabled)
        assertFalse(eco.decorativeMotionEnabled)
        assertFalse(low.decorativeMotionEnabled)
        assertFalse(low.previewRefreshEnabled)
        assertTrue(perf.backgroundDiagnosticsEnabled)
        assertEquals(4_000, low.terminalScrollbackChars)
        assertEquals(24_000, perf.terminalScrollbackChars)
    }

    @Test
    fun `osLimitationDisclosures honestly describe sandbox boundaries`() {
        val text = PowerPolicy.osLimitationDisclosures.joinToString("\n")
        assertTrue(text.contains("CPU governors"))
        assertTrue(text.contains("kill, freeze, or suspend other Android applications"))
    }

    @Test
    fun `powerAdvisor generates actionable recommendations on thermal, low battery, and high ram`() {
        val snap = DeviceSnapshot(
            capturedAtMs = 1_000_000L,
            memory = MemoryMetrics(
                deviceTotalBytes = 4_000_000_000L,
                deviceAvailableBytes = 300_000_000L,
                isLowMemory = true,
            ),
            power = PowerThermalMetrics(
                batteryPercent = 14,
                chargingState = ChargingState.DISCHARGING,
                thermalState = ThermalState.MODERATE,
            ),
            health = QazHealthSnapshot(x11Port = 6000),
        )
        val recs = PowerAdvisor.buildRecommendations(
            snapshot = snap,
            policy = PowerPolicy.forProfile(PowerProfile.BALANCED),
            activePtyCount = 2,
            openFloatingWindowCount = 1,
            isMediaPlaying = true,
            isX11Running = true,
            x11WindowCount = 1,
            totalTranscriptChars = 5_000,
        )

        assertTrue(recs.any { it.actionId == PowerActionId.SWITCH_LOW_RESOURCE })
        assertTrue(recs.any { it.actionId == PowerActionId.SWITCH_EFFICIENCY })
        assertTrue(recs.any { it.actionId == PowerActionId.TRIM_TERMINAL_BUFFERS })
        assertTrue(recs.any { it.actionId == PowerActionId.PAUSE_MEDIA_ENGINE })
        assertTrue(recs.any { it.actionId == PowerActionId.STOP_IDLE_X11 })
    }
}
