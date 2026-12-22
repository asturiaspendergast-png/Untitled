package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.ManagedBridgeAdapter
import com.example.qaz.core.QazBootCrashReport
import com.example.qaz.core.QazBootRecoveryManager
import com.example.qaz.core.QazManifestSecurityAuditor
import com.example.qaz.core.QazSecurityAuditCategory
import com.example.qaz.core.QazSecurityAuditLog
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.core.QazWirelessDebugPolicy
import com.example.qaz.core.WirelessDebugAuthorization
import com.example.qaz.data.QazUserPreferences
import com.example.qaz.engines.X11ServerState
import com.example.qaz.model.IsolationTier
import com.example.qaz.motion.MotionPolicySnapshot
import com.example.qaz.ui.SettingsPhase10SecurityControlsCard
import com.example.qaz.ui.StitchReaperBootOverlay
import com.example.qaz.viewmodel.BuiltinAction
import com.example.qaz.viewmodel.QazTerminalBuiltins
import com.example.ui.theme.QazGemstoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies:
 * 1. Hardened default posture (Strict Offline-Only ON by default, Wireless/BT/Remote Debug LOCKED,
 *    loopback 127.0.0.1 permitted, dynamic .so/.dex/.jar blocked, canonical tier checks enforced).
 * 2. In-app explicit authorization release toggle unlocks Wi-Fi, Bluetooth, and Remote Terminal
 *    debugging only while active & authorized, and revoking fails closed again.
 * 3. Crash-detecting Bootloader Splash Screen (QazBootRecoveryManager + StitchReaperBootOverlay):
 *    detects crash logs, holds auto-dismiss, prioritizes Boot Recovery Terminal first, and supplies
 *    diagnostic + file management terminal commands (`qaz-crash-log`, `ls`, `cat`, `qaz-tier`).
 * 4. Least-privilege manifest audit remains 100% PASS (zero extra runtime or Play-sensitive permissions).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase80WirelessReleaseAndBootRecoveryTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QazTerminalHome.prepare(context)
        QazBootRecoveryManager.clearPendingCrash(context)
        QazSecurityAuditLog.clear(context)
    }

    @Test
    fun defaultHardenedPostureBlocksRemoteAndWirelessWhileKeepingLoopbackAndTierChecks() {
        val defaultPrefs = QazUserPreferences()
        val defaultAuth = WirelessDebugAuthorization()

        assertTrue("Strict Offline-Only must be ON by default", defaultPrefs.offlineOnlyMode)
        assertFalse("Wireless/Remote Debug Release must be LOCKED by default", defaultAuth.authorized)
        assertTrue(
            QazWirelessDebugPolicy.isRemoteTerminalNetworkBlocked(
                offlineOnlyMode = defaultPrefs.offlineOnlyMode,
                auth = defaultAuth,
            )
        )

        val blockedCommands = listOf(
            "qaz-curl https://example.com",
            "qaz-dns example.com",
            "qaz-tls example.com:443",
            "qaz-audit https://example.com",
            "qaz-ping example.com",
            "qaz-wireless",
            "qaz-bt-debug",
            "qaz-remote status",
        )
        blockedCommands.forEach { cmd ->
            val res = evalBuiltin(
                cmd = cmd,
                offlineOnly = defaultPrefs.offlineOnlyMode,
                auth = defaultAuth,
            )
            assertTrue("Command '$cmd' must be handled", res.handled)
            assertTrue(
                "Command '$cmd' must be blocked by default posture, got: ${res.output}",
                res.output.contains("Blocked", ignoreCase = true),
            )
            assertEquals("Blocked '$cmd' must not dispatch action", BuiltinAction.None, res.action)
        }

        // Loopback 127.0.0.1 remains allowed even under Strict Offline-Only default
        val loopbackCurl = evalBuiltin(
            cmd = "qaz-curl http://127.0.0.1:11434/api/tags",
            offlineOnly = true,
            auth = defaultAuth,
        )
        assertTrue(loopbackCurl.action is BuiltinAction.CurlUrl)

        val loopbackPing = evalBuiltin(
            cmd = "qaz-ping 127.0.0.1:11434",
            offlineOnly = true,
            auth = defaultAuth,
        )
        assertTrue(loopbackPing.action is BuiltinAction.PingHost)

        // Dynamic executable blocking & canonical tier isolation remain active
        val dclWrite = IsolationPolicyGuard.writeFileText(
            context = context,
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            relativePath = "evil/payload.so",
            content = "ELF",
        )
        assertTrue("Dynamic .so files must stay blocked", dclWrite.isFailure)

        val escapeCheck = IsolationPolicyGuard.resolveSafePath(
            context = context,
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            relativePath = "../../tier_1_sandbox/secret.txt",
        )
        assertTrue("Cross-tier path traversal must fail closed", escapeCheck.isFailure)
    }

    @Test
    fun authorizedWirelessReleaseUnlocksWifiBluetoothAndRemoteTerminalThenFailsClosedOnRevoke() {
        val activeAuth = WirelessDebugAuthorization(
            authorized = true,
            wifiDebugEnabled = true,
            bluetoothDebugEnabled = true,
            remoteTerminalEnabled = true,
            authorizedAtMs = System.currentTimeMillis(),
            sessionId = "rel_test0001",
        )
        assertFalse(
            QazWirelessDebugPolicy.isRemoteTerminalNetworkBlocked(
                offlineOnlyMode = true,
                auth = activeAuth,
            )
        )

        val wifiOut = evalBuiltin("qaz-wireless", offlineOnly = true, auth = activeAuth)
        assertTrue(wifiOut.output.contains("QAZ WI-FI & WIRELESS NETWORK DEBUG"))
        assertTrue(wifiOut.output.contains("RELEASE ACTIVE"))

        val wifiSettings = evalBuiltin("qaz-wireless --dev", offlineOnly = true, auth = activeAuth)
        assertEquals(BuiltinAction.OpenSystemSettings("DEV_WIRELESS"), wifiSettings.action)

        val btOut = evalBuiltin("qaz-bt-debug", offlineOnly = true, auth = activeAuth)
        assertTrue(btOut.output.contains("QAZ BLUETOOTH HARDWARE DEBUG"))
        assertTrue(btOut.output.contains("Play least-privilege"))

        val btSettings = evalBuiltin("qaz-bt-debug --settings", offlineOnly = true, auth = activeAuth)
        assertEquals(BuiltinAction.OpenSystemSettings("BLUETOOTH"), btSettings.action)

        val remoteProbe = evalBuiltin("qaz-remote probe example.com:443", offlineOnly = true, auth = activeAuth)
        assertEquals(BuiltinAction.PingHost("example.com:443"), remoteProbe.action)

        val remoteCurl = evalBuiltin("qaz-curl https://example.com", offlineOnly = true, auth = activeAuth)
        assertTrue(remoteCurl.action is BuiltinAction.CurlUrl)

        val remoteDns = evalBuiltin("qaz-dns example.com", offlineOnly = true, auth = activeAuth)
        assertEquals(BuiltinAction.DnsLookup("example.com"), remoteDns.action)

        // Even when Wireless/Remote Debug Release is active, dynamic .so/.dex/.jar files STAY blocked!
        val dexWrite = IsolationPolicyGuard.writeFileText(
            context = context,
            tier = IsolationTier.TIER_2_TERMINAL_SHELL,
            relativePath = "injected.dex",
            content = "dex035",
        )
        assertTrue("Dynamic .dex files must stay blocked even with wireless release active", dexWrite.isFailure)

        // Revoking locks everything back down immediately
        val revoked = WirelessDebugAuthorization()
        val blockedAgain = evalBuiltin("qaz-wireless", offlineOnly = true, auth = revoked)
        assertTrue(blockedAgain.output.contains("Blocked"))
        val remoteBlockedAgain = evalBuiltin("qaz-curl https://example.com", offlineOnly = true, auth = revoked)
        assertTrue(remoteBlockedAgain.output.contains("Blocked"))
    }

    @Test
    fun bootRecoveryManagerRecordsSanitizesLoadsQuarantinesAndFormatsTerminalBanner() {
        assertNull(QazBootRecoveryManager.loadPendingCrash(context))

        val secretException = IllegalStateException("Crash with token Bearer secret_abc1234567890 on /data/user/0/pkg")
        val recorded = QazBootRecoveryManager.recordCrash(
            context = context,
            throwable = secretException,
            threadName = "main",
            source = "UNCAUGHT_EXCEPTION",
        )
        assertFalse("Crash summary must redact secrets", recorded.summary.contains("secret_abc1234567890"))

        val loaded = QazBootRecoveryManager.loadPendingCrash(context)
        assertNotNull("Pending crash must persist across reload", loaded)
        assertEquals("UNCAUGHT_EXCEPTION", loaded!!.source)
        assertTrue(loaded.exceptionClass.contains("IllegalStateException"))

        val banner = QazBootRecoveryManager.formatRecoveryTerminalBanner(context, loaded)
        assertTrue(banner.contains("BOOTLOADER RECOVERY TERMINAL SESSION"))
        assertTrue(banner.contains("Crash Detected : YES"))
        assertTrue(banner.contains("qaz-crash-log"))
        assertTrue(banner.contains("File Mgmt"))

        val crashCmd = evalBuiltin("qaz-crash-log", offlineOnly = true, auth = WirelessDebugAuthorization())
        assertTrue(crashCmd.output.contains("Crash Detected : YES"))

        val auditEntries = QazSecurityAuditLog.load(context)
        assertTrue(auditEntries.any { it.category == QazSecurityAuditCategory.BOOT_RECOVERY && it.outcome == "CRASH_LOGGED" })

        assertTrue(QazBootRecoveryManager.clearPendingCrash(context))
        assertNull(QazBootRecoveryManager.loadPendingCrash(context))

        // Corrupt crash file is safely quarantined instead of crashing bootloader
        val file = QazBootRecoveryManager.crashMarkerFile(context)
        file.writeText("{corrupt_json_without_closing", Charsets.UTF_8)
        assertNull(QazBootRecoveryManager.loadPendingCrash(context))
    }

    @Test
    fun bootloaderOverlayNormalVsCrashDetectedPrioritizesRecoveryTerminalFirst() {
        var enteredDesktop = 0
        var bootedTerminal = 0
        var clearedCrash = 0

        val crashReport = QazBootCrashReport(
            timestampMs = System.currentTimeMillis(),
            threadName = "main",
            exceptionClass = "java.lang.IllegalStateException",
            summary = "Simulated render fault during startup",
            stackPreview = "  at com.example.MainActivity.onCreate(MainActivity.kt:15)",
            source = "UNCAUGHT_EXCEPTION",
        )

        composeRule.setContent {
            QazGemstoneTheme {
                StitchReaperBootOverlay(
                    onDismissBoot = { enteredDesktop += 1 },
                    autoFinishMs = 120L,
                    motionPolicy = MotionPolicySnapshot(reducedMotionRequested = true),
                    pendingCrashReport = crashReport,
                    onBootTerminal = { bootedTerminal += 1 },
                    onClearPendingCrash = { clearedCrash += 1 },
                )
            }
        }

        // Advance past autoFinishMs to verify bootloader HOLDS on crash and does NOT auto-enter Desktop
        composeRule.mainClock.advanceTimeBy(600L)
        composeRule.waitForIdle()
        assertEquals("Bootloader must hold on crash instead of auto-entering Desktop", 0, enteredDesktop)

        composeRule.onNodeWithTag("boot_crash_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("boot_recovery_terminal_btn").assertIsDisplayed().performClick()
        assertEquals("Priority Boot Recovery Terminal callback must fire", 1, bootedTerminal)

        composeRule.onNodeWithTag("boot_clear_crash_btn").assertIsDisplayed().performClick()
        assertEquals("Clear Crash Flag callback must fire", 1, clearedCrash)
    }

    @Test
    fun settingsWirelessReleaseDialogRequiresExplicitInAppAuthorization() {
        var authCalls = 0
        var lastScopes = Triple(false, false, false)

        composeRule.setContent {
            QazGemstoneTheme {
                SettingsPhase10SecurityControlsCard(
                    preferences = QazUserPreferences(offlineOnlyMode = true),
                    activeModelName = null,
                    onSetOfflineOnlyMode = {},
                    onDeleteSelectedModel = {},
                    onDeleteAllLocalAiData = {},
                    onExportEncryptedBackup = {},
                    onExportSupportBundleWithNotice = {},
                    wirelessDebugAuth = WirelessDebugAuthorization(),
                    onAuthorizeWirelessRemoteDebug = { w, b, r ->
                        authCalls += 1
                        lastScopes = Triple(w, b, r)
                    },
                    onRevokeWirelessRemoteDebug = {},
                )
            }
        }

        // Tapping release switch opens authorization dialog rather than enabling silently
        composeRule.onNodeWithTag("settings_wireless_debug_switch").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dialog_authorize_wireless_debug").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_authorize_wireless_debug_btn").assertIsNotEnabled()
        assertEquals(0, authCalls)

        // Checking explicit confirmation enables the Authorize Release button
        composeRule.onNodeWithTag("confirm_wireless_auth_chk").performClick()
        composeRule.onNodeWithTag("confirm_authorize_wireless_debug_btn").assertIsEnabled().performClick()

        assertEquals(1, authCalls)
        assertEquals(Triple(true, true, true), lastScopes)
    }

    @Test
    fun manifestAuditRemainsLeastPrivilegeCompliantWithZeroExtraPermissions() {
        val audit = QazManifestSecurityAuditor.auditInstalledPackage(context)
        assertTrue("Manifest audit must remain PASS: ${audit.summary}", audit.passed)
        assertTrue(audit.prohibitedViolations.isEmpty())
        assertTrue(audit.broadStorageViolations.isEmpty())
    }

    private fun evalBuiltin(
        cmd: String,
        offlineOnly: Boolean,
        auth: WirelessDebugAuthorization,
    ) = QazTerminalBuiltins.evaluate(
        context = context,
        cmd = cmd,
        activeTier = IsolationTier.TIER_2_TERMINAL_SHELL,
        engineLabel = "QAZ Rootless SH",
        x11State = X11ServerState(),
        bridgeStatus = ManagedBridgeAdapter.inspectStatus(false),
        allApps = emptyList(),
        plugins = emptyList(),
        volumeMounts = emptyList(),
        offlineOnlyMode = offlineOnly,
        wirelessDebugAuth = auth,
    )
}
