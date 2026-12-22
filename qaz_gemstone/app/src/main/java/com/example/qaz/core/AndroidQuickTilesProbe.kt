package com.example.qaz.core

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class AndroidQuickTileStatus(
    val networkLabel: String = "Offline",
    val isWifiConnected: Boolean = false,
    val isCellularConnected: Boolean = false,
    val bluetoothEnabled: Boolean? = null,
    val airplaneModeOn: Boolean = false,
    val batteryPercent: Int? = null,
    val batterySaverOn: Boolean? = null,
)

enum class QuickTileAction {
    WIFI,
    HOTSPOT,
    BLUETOOTH,
    DISPLAY,
    CAST,
    BATTERY,
}

/**
 * Inspects real Android connectivity/power quick-tile states via zero-permission or normal-permission
 * public Android APIs, and opens OS system settings panels safely without requesting elevated privileges.
 */
object AndroidQuickTilesProbe {

    fun inspect(context: Context): AndroidQuickTileStatus {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        var wifi = false
        var cell = false
        var label = "Offline"

        if (cm != null) {
            runCatching {
                val net = cm.activeNetwork
                val caps = if (net != null) cm.getNetworkCapabilities(net) else null
                if (caps != null) {
                    wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    cell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    label = when {
                        wifi -> "Wi-Fi Active"
                        cell -> "Cellular Active"
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                        else -> "Connected"
                    }
                }
            }
        }

        val btState = runCatching {
            val raw = Settings.Global.getInt(context.contentResolver, "bluetooth_on", -1)
            when (raw) {
                1 -> true
                0 -> false
                else -> null
            }
        }.getOrNull()

        val airplane = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val saver = runCatching { pm?.isPowerSaveMode }.getOrNull()

        return AndroidQuickTileStatus(
            networkLabel = if (airplane) "Airplane Mode" else label,
            isWifiConnected = wifi,
            isCellularConnected = cell,
            bluetoothEnabled = btState,
            airplaneModeOn = airplane,
            batteryPercent = batteryPct,
            batterySaverOn = saver,
        )
    }

    fun launchSystemTileSettings(context: Context, action: QuickTileAction): Boolean {
        val pm = context.packageManager
        val candidates: List<Intent> = when (action) {
            QuickTileAction.WIFI -> buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(Intent(Settings.Panel.ACTION_WIFI))
                }
                add(Intent(Settings.ACTION_WIFI_SETTINGS))
                add(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            }
            QuickTileAction.HOTSPOT -> listOf(
                Intent("android.settings.TETHER_SETTINGS"),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
                Intent(Settings.ACTION_WIFI_SETTINGS),
            )
            QuickTileAction.BLUETOOTH -> listOf(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
            QuickTileAction.DISPLAY -> listOf(
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
            QuickTileAction.CAST -> listOf(
                Intent(Settings.ACTION_CAST_SETTINGS),
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
            )
            QuickTileAction.BATTERY -> listOf(
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                Intent(Settings.ACTION_SETTINGS),
            )
        }

        val resolved = candidates.firstOrNull { candidate ->
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            candidate.resolveActivity(pm) != null
        } ?: return false

        return runCatching {
            context.startActivity(resolved)
            true
        }.getOrDefault(false)
    }
}
