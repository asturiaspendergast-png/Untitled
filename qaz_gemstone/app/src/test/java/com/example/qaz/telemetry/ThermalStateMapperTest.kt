package com.example.qaz.telemetry

import android.os.Build
import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalStateMapperTest {

    @Test
    fun `mapThermalStatus reports UNSUPPORTED on API below 29`() {
        val (state26, reason26) = BatteryProbe.mapThermalStatus(Build.VERSION_CODES.O, 0)
        assertEquals(ThermalState.UNSUPPORTED, state26)
        assertNotNull(reason26)
        assertTrue(reason26!!.contains("Android 10+"))

        val (state28, reason28) = BatteryProbe.mapThermalStatus(Build.VERSION_CODES.P, 1)
        assertEquals(ThermalState.UNSUPPORTED, state28)
        assertNotNull(reason28)
    }

    @Test
    fun `mapThermalStatus maps PowerManager constants on API 29 plus`() {
        assertEquals(ThermalState.NONE to null, BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_NONE))
        assertEquals(ThermalState.LIGHT to null, BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_LIGHT))
        assertEquals(ThermalState.MODERATE to null, BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_MODERATE))
        assertEquals(ThermalState.SEVERE to null, BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_SEVERE))
        assertEquals(ThermalState.CRITICAL to null, BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_CRITICAL))

        val (unknown, reason) = BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, null)
        assertEquals(ThermalState.UNKNOWN, unknown)
        assertNotNull(reason)
        assertNull(BatteryProbe.mapThermalStatus(Build.VERSION_CODES.Q, PowerManager.THERMAL_STATUS_NONE).second)
    }
}
