package com.example.qaz.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QazTerminalSessionContractsTest {

    @Test
    fun backendModeDistinguishesTruePtyFromPipeFallback() {
        assertTrue(QazTerminalBackendMode.NATIVE_PTY.isTruePty)
        assertFalse(QazTerminalBackendMode.PIPE_SHELL_FALLBACK.isTruePty)
        assertFalse(QazTerminalBackendMode.BUILT_IN_SAFE_MODE.isTruePty)
        assertEquals("PTY", QazTerminalBackendMode.NATIVE_PTY.badge)
        assertEquals("PIPE SHELL", QazTerminalBackendMode.PIPE_SHELL_FALLBACK.badge)
    }

    @Test
    fun shellDiscoveryHonorsPerOsPreferencesWithoutWsl2Requirement() {
        val winProfiles = QazShellDiscoveryPolicy.discoverProfiles(
            osFamily = QazHostOsFamily.WINDOWS_11,
            availableExecutables = setOf("pwsh.exe", "cmd.exe"),
        )
        assertEquals("pwsh.exe", winProfiles.first().executablePath)
        assertTrue(winProfiles.first().isDefault)
        assertTrue(winProfiles.none { it.requiresWsl2 })

        val linuxProfiles = QazShellDiscoveryPolicy.discoverProfiles(
            osFamily = QazHostOsFamily.LINUX,
            envShell = "/bin/zsh",
            availableExecutables = setOf("/bin/zsh", "/bin/bash", "/bin/sh"),
        )
        assertEquals("/bin/zsh", linuxProfiles.first().executablePath)
        assertTrue(linuxProfiles.any { it.executablePath == "/bin/bash" })

        val androidProfiles = QazShellDiscoveryPolicy.discoverProfiles(QazHostOsFamily.ANDROID)
        assertEquals("/system/bin/sh", androidProfiles.single().executablePath)
    }

    @Test
    fun scrollbackBufferBoundsMemoryAndSearchesLines() {
        val buf = QazTerminalScrollbackBuffer(maxLines = 5)
        for (i in 1..12) {
            buf.appendChunk("line-$i-漢字🧪")
        }
        assertEquals(5, buf.lineCount())
        assertEquals("line-8-漢字🧪", buf.snapshot().first())
        assertEquals("line-12-漢字🧪", buf.snapshot().last())
        assertEquals(1, buf.search("line-10").size)
    }

    @Test
    fun programmerKeyboardEncodesChordsStickyModifiersAndPassesWorkflowAudit() {
        val audit = QazProgrammerKeymapModel.verifyMobileWorkflowCoverage()
        assertTrue(audit.passed)
        assertTrue(audit.allSixLayoutsPresent)
        assertTrue(audit.hasFunctionKeysF1ToF12)

        assertEquals("\u0003", QazProgrammerKeymapModel.encodeChord("c", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u0004", QazProgrammerKeymapModel.encodeChord("d", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u001A", QazProgrammerKeymapModel.encodeChord("z", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u000C", QazProgrammerKeymapModel.encodeChord("l", setOf(QazProgrammerModifier.CTRL)))
        assertEquals("\u001B[1;3D", QazProgrammerKeymapModel.encodeChord("LEFT", setOf(QazProgrammerModifier.ALT)))
        assertEquals("\u001B[1;3C", QazProgrammerKeymapModel.encodeChord("RIGHT", setOf(QazProgrammerModifier.ALT)))
        assertEquals("\u001B[Z", QazProgrammerKeymapModel.encodeChord("TAB", setOf(QazProgrammerModifier.SHIFT)))
        assertEquals("\u001B[24~", QazProgrammerKeymapModel.encodeChord("F12", emptySet()))

        val latched = mapOf(
            QazProgrammerModifier.CTRL to QazModifierLatchState.ONE_SHOT,
            QazProgrammerModifier.SHIFT to QazModifierLatchState.LOCKED,
        )
        val released = QazProgrammerKeymapModel.releaseOneShotModifiers(latched)
        assertEquals(QazModifierLatchState.OFF, released[QazProgrammerModifier.CTRL])
        assertEquals(QazModifierLatchState.LOCKED, released[QazProgrammerModifier.SHIFT])
    }
}
