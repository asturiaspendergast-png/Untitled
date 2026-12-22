package com.example

import com.example.qaz.engines.PythonContainerEngine
import com.example.qaz.engines.VimEngine
import com.example.qaz.model.IsolationTier
import com.example.qaz.model.VimMode
import com.example.qaz.terminal.AnsiStreamFilter
import com.example.qaz.terminal.Utf8StreamDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class QazEnginesUnitTest {

    @Test
    fun utf8DecoderHandlesSplitMultiByteEmoji() {
        val decoder = Utf8StreamDecoder()
        val bytes = "QAZ🚀".toByteArray(Charsets.UTF_8)
        val first = decoder.append(bytes.copyOfRange(0, 5))
        val second = decoder.append(bytes.copyOfRange(5, bytes.size))
        assertEquals("QAZ", first)
        assertEquals("🚀", second)
        assertEquals("", decoder.finish())
    }

    @Test
    fun ansiFilterStripsSequencesAndDetectsClear() {
        val filter = AnsiStreamFilter()
        val text = filter.append("\u001B[32mOK\u001B[0m\r\n")
        assertEquals("OK\n", text)
        filter.append("\u001B[2J")
        assertTrue(filter.consumeClearFlag())
    }

    @Test
    fun vimEngineSupportsModalEditYankPasteUndoSearch() {
        var state = VimEngine.openText(
            fileName = "demo.txt",
            relativePath = "notes/demo.txt",
            tier = IsolationTier.TIER_3_DEV_WORKFLOW,
            content = "alpha\nbeta\ngamma",
        )
        assertEquals(VimMode.NORMAL, state.mode)
        state = VimEngine.moveCursor(state, 1, 0)
        state = VimEngine.yankCurrentLine(state)
        state = VimEngine.pasteLineBelow(state)
        assertEquals(listOf("alpha", "beta", "beta", "gamma"), state.lines)
        state = VimEngine.undo(state)
        assertEquals(listOf("alpha", "beta", "gamma"), state.lines)
        state = VimEngine.searchNext(state, "gamma")
        assertEquals(2, state.cursorRow)
        state = VimEngine.enterInsert(state)
        assertEquals(VimMode.INSERT, state.mode)
        state = VimEngine.exitToNormal(state)
        assertEquals(VimMode.NORMAL, state.mode)
    }

    @Test
    fun pythonContainerExecutesFunctionsLoopsAndVolumes() {
        val tempRoot = Files.createTempDirectory("qaz_tier4_test").toFile()
        try {
            val script = """
                def square(x):
                    return x * x

                total = 0
                for n in range(1, 5):
                    total = total + square(n)
                write_vol("out.txt", str(total))
                print("sum=", read_vol("out.txt"))
            """.trimIndent()
            val res = PythonContainerEngine.execute(script, tempRoot)
            assertNull(res.error)
            assertTrue(res.stdout.contains("sum= 30"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
