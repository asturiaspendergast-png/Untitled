package com.example.qaz.core

import android.os.Build

data class BridgeStatus(
    val optInEnabled: Boolean,
    val bridgePaired: Boolean,
    val activeIdentity: String,
    val detail: String,
)

/**
 * Opt-in Managed Privilege Bridge boundary.
 * QAZ GEMSTONE never requires root and fails closed unless a supported
 * external bridge service (e.g., user-paired local ADB/Shizuku broker) is detected.
 */
object ManagedBridgeAdapter {

    fun inspectStatus(optInEnabled: Boolean): BridgeStatus {
        if (!optInEnabled) {
            return BridgeStatus(
                optInEnabled = false,
                bridgePaired = false,
                activeIdentity = "Rootless App UID (${android.os.Process.myUid()})",
                detail = "Standard Android sandbox active. No elevated privileges requested.",
            )
        }
        // Fail-closed inspection: check if an external bridge environment endpoint is configured.
        val adbTcpPort = runCatching {
            System.getenv("QAZ_ADB_TCP_PORT")?.trim()
        }.getOrNull().orEmpty()

        val paired = adbTcpPort.isNotBlank() && adbTcpPort != "-1"
        return BridgeStatus(
            optInEnabled = true,
            bridgePaired = paired,
            activeIdentity = if (paired) {
                "Managed Bridge Ready (ADB TCP :$adbTcpPort)"
            } else {
                "Fail-Closed · App UID (${android.os.Process.myUid()})"
            },
            detail = if (paired) {
                "Managed bridge endpoint detected on port $adbTcpPort (Android ${Build.VERSION.RELEASE})."
            } else {
                "Opt-in enabled, but no external bridge daemon is paired. Execution remains safely inside QAZ app sandbox."
            },
        )
    }
}
