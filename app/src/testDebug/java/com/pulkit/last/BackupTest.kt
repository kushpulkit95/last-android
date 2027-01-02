package com.pulkit.last

import com.pulkit.last.backup.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import org.junit.Assert.*
import org.junit.Test
import java.io.*

class BackupTest {
    private val id = "00000000-0000-4000-8000-000000000001"
    private val row = Item(id, "Activity", "book", "purple", 2, 1000, true)
    private val log = Entry(id, id, 123, "1970-01-01", "UTC", null)
    private val sample = Backup(1000, "1", listOf(row), listOf(log), Settings(order = listOf(id)))

    @Test fun referencesAndIntervals() {
        sample.validate()
        for (bad in listOf(
            sample.copy(activities = listOf(row, row)), sample.copy(logs = listOf(log, log)),
            sample.copy(logs = listOf(log.copy(activityId = "unknown"))),
            sample.copy(activities = listOf(row.copy(interval = 0))),
            sample.copy(activities = listOf(row.copy(color = "unknown"))),
            sample.copy(activities = listOf(row.copy(icon = "unknown"))),
            sample.copy(activities = listOf(row.copy(name = " "))),
            sample.copy(preferences = Settings(order = listOf(id,id))),
            sample.copy(preferences = Settings(order = listOf(id), pins = setOf("other"))),
            sample.copy(preferences = Settings())
        )) assertThrows(InvalidBackup::class.java) { bad.validate() }
    }

    @Test fun originalDateZoneAndClock() {
        sample.validate(123)
        assertThrows(InvalidBackup::class.java) { sample.validate(122) }
        for (bad in listOf(log.copy(zone = "Not/AZone"), log.copy(recordedDate = "1970-02-30"),
            log.copy(zone = "America/New_York"), log.copy(note = "   "))) {
            assertThrows(InvalidBackup::class.java) { sample.copy(logs = listOf(bad)).validate() }
        }
        sample.copy(logs = listOf(log.copy(zone = "US/Eastern", recordedDate = "1969-12-31"))).validate()
    }

    @Test fun combinedRecordLimitIncludesActivities() {
        val logs = List(MAX_ROWS) { log.copy(id = java.util.UUID(0, it.toLong()).toString()) }
        for (count in listOf(MAX_ROWS - 1, MAX_ROWS)) {
            sample.copy(logs = logs.take(count - 1)).validate()
        }
        assertThrows(InvalidBackup::class.java) { sample.copy(logs = logs).validate() }
    }

    @Test fun boundedUnknownLength() {
        assertThrows(InvalidBackup::class.java) { ByteArrayInputStream(ByteArray(LIMIT+1)).bounded() }
    }

    @Test fun metadataOnlyAfterClose() = runBlocking {
        var marked = false
        val bytes = byteArrayOf(1,2,3)
        for (broken in listOf(null, object : OutputStream() {
            override fun write(b: Int) { throw IOException() }
        }, object : ByteArrayOutputStream() {
            override fun close() { throw IOException() }
        })) {
            assertTrue(runCatching { exportDocument(bytes, { broken }) { marked = true } }.isFailure)
            assertFalse(marked)
        }
        val out = ByteArrayOutputStream()
        exportDocument(bytes, { out }) { marked = true }
        assertTrue(marked)
        assertArrayEquals(bytes, out.toByteArray())
    }

    @Test fun queuedOldSessionCannotWrite() = runBlocking {
        val lock = Mutex(true)
        val session = Session(lock)
        var wrote = false
        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            runCatching { session.write { wrote = true } }
        }
        session.invalidate()
        lock.unlock()
        assertTrue(pending.await().isFailure)
        assertFalse(wrote)
    }
}
