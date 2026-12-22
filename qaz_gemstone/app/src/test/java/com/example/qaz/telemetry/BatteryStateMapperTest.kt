package com.example.qaz.telemetry

import android.os.BatteryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryStateMapperTest {

    @Test
    fun `mapBatteryPercent uses valid property capacity first`() {
        val (pct, reason) = BatteryProbe.mapBatteryPercent(78, 50, 100)
        assertEquals(78, pct)
        assertNull(reason)
    }

    @Test
    fun `mapBatteryPercent falls back to intent level and scale when property unavailable`() {
        val (pct, reason) = BatteryProbe.mapBatteryPercent(Int.MIN_VALUE, 42, 100)
        assertEquals(42, pct)
        assertNull(reason)
    }

    @Test
    fun `mapBatteryPercent returns null and reason instead of 0 when unavailable`() {
        val (pct, reason) = BatteryProbe.mapBatteryPercent(null, -1, 100)
        assertNull(pct)
        assertNotNull(reason)
    }

    @Test
    fun `mapChargingState and mapPowerSource map Android constants accurately`() {
        assertEquals(ChargingState.CHARGING, BatteryProbe.mapChargingState(BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(ChargingState.DISCHARGING, BatteryProbe.mapChargingState(BatteryManager.BATTERY_STATUS_DISCHARGING))
        assertEquals(ChargingState.FULL, BatteryProbe.mapChargingState(BatteryManager.BATTERY_STATUS_FULL))
        assertEquals(ChargingState.UNKNOWN, BatteryProbe.mapChargingState(null))

        assertEquals(PowerSource.USB, BatteryProbe.mapPowerSource(BatteryManager.BATTERY_PLUGGED_USB, BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(PowerSource.AC, BatteryProbe.mapPowerSource(BatteryManager.BATTERY_PLUGGED_AC, BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals(PowerSource.BATTERY, BatteryProbe.mapPowerSource(0, BatteryManager.BATTERY_STATUS_DISCHARGING))
        assertEquals(PowerSource.UNKNOWN, BatteryProbe.mapPowerSource(null, null))
    }

    @Test
    fun `mapTemperatureTenths rejects zero or negative placeholders`() {
        val (invalidZero, reasonZero) = BatteryProbe.mapTemperatureTenths(0)
        assertNull(invalidZero)
        assertNotNull(reasonZero)

        val (valid, reasonValid) = BatteryProbe.mapTemperatureTenths(315)
        assertEquals(315, valid)
        assertNull(reasonValid)
    }
}
