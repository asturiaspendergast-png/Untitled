package com.example.qaz.telemetry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class DeviceSnapshotFormattingTest {

    @Test
    fun `formatters never substitute zero placeholders for null values`() {
        assertEquals("Unavailable", TelemetryFormatters.formatPercent(null))
        assertEquals("Unavailable", TelemetryFormatters.formatPercent(-1))
        assertEquals("64%", TelemetryFormatters.formatPercent(64))

        assertEquals("Unavailable", TelemetryFormatters.formatBytes(null))
        assertEquals("1.5 MB", TelemetryFormatters.formatBytes((1.5 * 1024 * 1024).toLong()))

        assertEquals("Unavailable", TelemetryFormatters.formatKbAsMb(null))
        assertEquals("12.0 MB", TelemetryFormatters.formatKbAsMb(12 * 1024))

        assertEquals("Not reported", TelemetryFormatters.formatCelsiusTenths(null))
        assertEquals("34.2°C", TelemetryFormatters.formatCelsiusTenths(342))

        assertEquals("Unavailable", TelemetryFormatters.formatResolution(null, 1080))
        assertEquals("1080x2400", TelemetryFormatters.formatResolution(1080, 2400))

        assertEquals("Not captured", TelemetryFormatters.formatTimestamp(0L))
    }

    @Test
    fun `calculateUsedPercent validates inputs safely`() {
        assertNull(TelemetryFormatters.calculateUsedPercent(null, 100L))
        assertNull(TelemetryFormatters.calculateUsedPercent(0L, 0L))
        assertEquals(75, TelemetryFormatters.calculateUsedPercent(1000L, 250L))
    }

    @Test
    fun `calculateDirectoryBytes sums private directory files accurately`() {
        val tempRoot = createTempDirectory("qaz_dir_size_test").toFile()
        try {
            File(tempRoot, "a.txt").writeBytes(ByteArray(120))
            val sub = File(tempRoot, "sub").apply { mkdirs() }
            File(sub, "b.bin").writeBytes(ByteArray(80))
            assertEquals(200L, MemoryStorageProbe.calculateDirectoryBytes(tempRoot))
            assertNull(MemoryStorageProbe.calculateDirectoryBytes(File(tempRoot, "missing")))
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
