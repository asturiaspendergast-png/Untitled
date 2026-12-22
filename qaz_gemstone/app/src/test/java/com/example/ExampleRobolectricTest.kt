package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.core.IsolationPolicyGuard
import com.example.qaz.core.QazTerminalHome
import com.example.qaz.model.IsolationTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesQazGemstone() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("QAZ GEMSTONE", appName)
    }

    @Test
    fun isolationPolicyGuardBlocksTraversalAndTier1Writes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        QazTerminalHome.prepare(context)

        val traversal = IsolationPolicyGuard.resolveSafePath(
            context,
            IsolationTier.TIER_2_TERMINAL_SHELL,
            "../../etc/passwd",
        )
        assertTrue("Path traversal must fail", traversal.isFailure)

        val tier1Write = IsolationPolicyGuard.writeFileText(
            context,
            IsolationTier.TIER_1_SANDBOX_ROOT,
            "etc/tamper.txt",
            "blocked",
        )
        assertTrue("Tier 1 write must be blocked by default", tier1Write.isFailure)

        val tier3Write = IsolationPolicyGuard.writeFileText(
            context,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            "projects/test.txt",
            "hello-qaz",
        )
        assertTrue("Tier 3 write should succeed", tier3Write.isSuccess)
        val readBack = IsolationPolicyGuard.readFileText(
            context,
            IsolationTier.TIER_3_DEV_WORKFLOW,
            "projects/test.txt",
        )
        assertEquals("hello-qaz", readBack.getOrNull())
    }
}
