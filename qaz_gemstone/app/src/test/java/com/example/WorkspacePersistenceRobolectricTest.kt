package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.qaz.data.QazDatabase
import com.example.qaz.data.QazPreferencesRepository
import com.example.qaz.data.TerminalSessionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkspacePersistenceRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: QazDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, QazDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun preferencesRepositoryPersistsAndRestoresFullWorkspaceState() = runBlocking {
        val repo = QazPreferencesRepository(context)
        repo.setActiveTierLevel(4)
        repo.setActiveTabId("tab_py_99")
        repo.setWorkspaceNavigation("PYTHON_CONTAINER", listOf("DESKTOP", "TERMINAL", "PYTHON_CONTAINER"))
        repo.setFilesLocation(3, "src/scripts")
        repo.setVimTarget(4, "notebooks/hello_container.py")

        val restored = repo.preferences.first()
        assertEquals(4, restored.activeTierLevel)
        assertEquals("tab_py_99", restored.activeTabId)
        assertEquals("PYTHON_CONTAINER", restored.lastRoute)
        assertEquals("DESKTOP,TERMINAL,PYTHON_CONTAINER", restored.openWindowsCsv)
        assertEquals(3, restored.filesTierLevel)
        assertEquals("src/scripts", restored.filesRelPath)
        assertEquals(4, restored.vimTierLevel)
        assertEquals("notebooks/hello_container.py", restored.vimRelPath)
    }

    @Test
    fun terminalSessionDaoPreservesTranscriptAndSingleActiveTab() = runBlocking {
        val dao = db.terminalSessionDao()
        val tab1 = TerminalSessionEntity(
            sessionId = "tab_1",
            title = "Shell 1",
            tierLevel = 2,
            workingDirectory = "",
            transcriptTail = "$ ls\nnotes",
            commandHistory = "ls",
            isActive = true,
            lastUpdatedMs = 100L,
        )
        val tab2 = TerminalSessionEntity(
            sessionId = "tab_2",
            title = "Shell 2",
            tierLevel = 4,
            workingDirectory = "notebooks",
            transcriptTail = "Python 3.12 ready",
            commandHistory = "python hello_container.py",
            isActive = false,
            lastUpdatedMs = 200L,
        )
        dao.upsertAll(listOf(tab1, tab2))
        dao.setActiveSession("tab_2")

        val loaded = dao.getAllOnce().associateBy { it.sessionId }
        assertEquals(2, loaded.size)
        assertFalse(loaded.getValue("tab_1").isActive)
        assertTrue(loaded.getValue("tab_2").isActive)
        assertEquals(4, loaded.getValue("tab_2").tierLevel)
        assertEquals("Python 3.12 ready", loaded.getValue("tab_2").transcriptTail)
    }
}
