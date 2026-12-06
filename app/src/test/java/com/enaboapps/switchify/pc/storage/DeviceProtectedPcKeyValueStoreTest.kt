package com.enaboapps.switchify.pc.storage

import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class DeviceProtectedPcKeyValueStoreTest {
    private val directory: File = Files.createTempDirectory("pc-store").toFile()
    private val store = DeviceProtectedPcKeyValueStore(directory, "pairings.json")
    private val file = File(directory, "pairings.json")
    private val backup = File(directory, "pairings.json.corrupt")

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun createsTheFileOnFirstWrite() = runTest {
        store.put("a", "1")
        assertEquals("1", store.get("a"))
    }

    @Test
    fun aCorruptFileReadsAsEmptyAndIsBackedUp() = runTest {
        file.writeText("not json")
        assertNull(store.get("a"))
        assertEquals("not json", backup.readText())
    }

    @Test
    fun aCorruptFileIsBackedUpBeforeAWrite() = runTest {
        file.writeText("not json")
        store.put("a", "1")
        assertEquals("1", store.get("a"))
        assertEquals("not json", backup.readText())
    }

    @Test
    fun aFailedReadDoesNotOverwriteTheFile() = runTest {
        assertTrue(file.mkdir())
        File(file, "kept").writeText("kept")
        listOf<suspend () -> Unit>({ store.put("a", "1") }, { store.remove("a") }).forEach { write ->
            try {
                write()
                fail("Expected an unreadable file to fail writes.")
            } catch (_: IOException) {
            }
        }
        assertEquals("kept", File(file, "kept").readText())
        assertFalse(backup.exists())
    }
}
