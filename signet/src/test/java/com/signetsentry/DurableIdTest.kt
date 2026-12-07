package com.signetsentry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DurableIdTest {
    private class Memory(var value: String? = null, val accepts: Boolean = true) : DurableIdStore {
        var writes = 0
        override fun read() = value
        override fun write(id: String): Boolean { writes++; if (!accepts) return false; value = id; return true }
        override fun delete(): Boolean { value = null; return true }
    }

    @Test
    fun createsAnIdOnFirstUseAndReusesIt() {
        val store = Memory()
        val first = DurableIds.resolve(store)
        assertEquals(DurableIds.SOURCE_APP_STORAGE, first.source)
        assertTrue(DurableIds.isValid(first.id!!))
        assertEquals(first, DurableIds.resolve(store))
        assertEquals(1, store.writes)
    }

    @Test
    fun replacesAnInvalidStoredValue() {
        val store = Memory("garbage")
        val r = DurableIds.resolve(store)
        assertNotEquals("garbage", r.id)
        assertEquals(r.id, store.value)
    }

    @Test
    fun reportsUnavailableWhenNothingCanBeSaved() {
        val r = DurableIds.resolve(Memory(accepts = false))
        assertNull(r.id)
        assertEquals(DurableIds.SOURCE_UNAVAILABLE, r.source)
    }

    @Test
    fun fileStoreRoundTripsAndDeletes() {
        val dir = Files.createTempDirectory("signet-durable").toFile()
        val store = FileDurableIdStore(File(dir, "nested/signet_device_id"))
        assertNull(store.read())
        val id = DurableIds.resolve(store).id!!
        assertEquals(id, FileDurableIdStore(File(dir, "nested/signet_device_id")).read())
        assertTrue(store.delete())
        assertNull(store.read())
        dir.deleteRecursively()
    }
}
