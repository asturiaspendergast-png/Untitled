package com.example.qaz.telemetry

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

object BatteryProbe {

    fun mapBatteryPercent(
        propertyCapacity: Int?,
        intentLevel: Int?,
        intentScale: Int?,
    ): Pair<Int?, String?> {
        if (propertyCapacity != null && propertyCapacity in 0..100) {
            return propertyCapacity to null
        }
        if (intentLevel != null && intentScale != null && intentScale > 0 && intentLevel in 0..intentScale) {
            val pct = ((intentLevel * 100.0) / intentScale.toDouble()).toInt().coerceIn(0, 100)
            return pct to null
        }
        return null to "Unavailable (battery capacity not reported by platform)"
    }

    fun mapChargingState(statusExtra: Int?): ChargingState = when (statusExtra) {
        BatteryManager.BATTERY_STATUS_CHARGING -> ChargingState.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingState.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> ChargingState.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingState.NOT_CHARGING
        else -> ChargingState.UNKNOWN
    }

    fun mapPowerSource(pluggedExtra: Int?, statusExtra: Int?): PowerSource = when (pluggedExtra) {
        BatteryManager.BATTERY_PLUGGED_AC -> PowerSource.AC
        BatteryManager.BATTERY_PLUGGED_USB -> PowerSource.USB
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> PowerSource.WIRELESS
        BatteryManager.BATTERY_PLUGGED_DOCK -> PowerSource.DOCK
        0 -> if (statusExtra == BatteryManager.BATTERY_STATUS_DISCHARGING ||
            statusExtra == BatteryManager.BATTERY_STATUS_NOT_CHARGING
        ) PowerSource.BATTERY else PowerSource.UNKNOWN
        else -> PowerSource.UNKNOWN
    }

    fun mapBatteryHealth(healthExtra: Int?): String = when (healthExtra) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Unspecified Failure"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Not reported"
    }

    fun mapTemperatureTenths(tempTenthsExtra: Int?): Pair<Int?, String?> {
        if (tempTenthsExtra == null || tempTenthsExtra <= 0) {
            return null to "Not reported by battery intent"
        }
        return tempTenthsExtra to null
    }

    fun mapThermalStatus(sdkInt: Int, thermalStatusInt: Int?): Pair<ThermalState, String?> {
        if (sdkInt < Build.VERSION_CODES.Q) {
            return ThermalState.UNSUPPORTED to "Unsupported (requires Android 10+ API 29)"
        }
        return when (thermalStatusInt) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE to null
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT to null
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE to null
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE to null
            PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL to null
            PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalState.EMERGENCY to null
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.SHUTDOWN to null
            else -> ThermalState.UNKNOWN to "Unavailable (thermal status not reported)"
        }
    }

    fun read(context: Context): PowerThermalMetrics {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val batteryManager = runCatching {
            context.getSystemService(BatteryManager::class.java)
        }.getOrNull()

        val powerManager = runCatching {
            context.getSystemService(PowerManager::class.java)
        }.getOrNull()

        val propCapacity = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrNull()?.takeIf { it != Int.MIN_VALUE }

        val intentLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)?.takeIf { it >= 0 }
        val intentScale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1)?.takeIf { it > 0 }
        val (batteryPercent, batteryReason) = mapBatteryPercent(propCapacity, intentLevel, intentScale)

        val statusExtra = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val pluggedExtra = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)?.takeIf { it >= 0 }
        val healthExtra = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val tempRaw = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)?.takeIf { it != Int.MIN_VALUE }
        val (tempTenths, tempReason) = mapTemperatureTenths(tempRaw)

        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }

        val currentNowRaw = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        }.getOrNull()?.takeIf { it != Int.MIN_VALUE && it != 0 }
        val currentReason = if (currentNowRaw == null) "Not reported" else null

        val chargeCounter = runCatching {
            batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        }.getOrNull()?.takeIf { it != Int.MIN_VALUE && it > 0 }

        val powerSave = runCatching { powerManager?.isPowerSaveMode }.getOrNull()
        val ignoringOpt = runCatching { powerManager?.isIgnoringBatteryOptimizations(context.packageName) }.getOrNull()

        val thermalRaw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { powerManager?.currentThermalStatus }.getOrNull()
        } else null
        val (thermalState, thermalReason) = mapThermalStatus(Build.VERSION.SDK_INT, thermalRaw)

        return PowerThermalMetrics(
            batteryPercent = batteryPercent,
            batteryReason = batteryReason,
            chargingState = mapChargingState(statusExtra),
            powerSource = mapPowerSource(pluggedExtra, statusExtra),
            batteryHealthLabel = mapBatteryHealth(healthExtra),
            temperatureTenthsC = tempTenths,
            temperatureReason = tempReason,
            voltageMv = voltageMv,
            currentNowUa = currentNowRaw,
            currentNowReason = currentReason,
            chargeCounterUah = chargeCounter,
            batterySaverEnabled = powerSave,
            ignoringBatteryOptimizations = ignoringOpt,
            thermalState = thermalState,
            thermalReason = thermalReason,
        )
    }
}
