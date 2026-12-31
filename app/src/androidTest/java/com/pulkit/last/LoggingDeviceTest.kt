package com.pulkit.last

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.data.repository.ActivityRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import com.pulkit.last.domain.LogInput
import com.pulkit.last.data.repository.asInput
import java.time.LocalDateTime

class LoggingDeviceTest {
    private val db = Room.inMemoryDatabaseBuilder(
        InstrumentationRegistry.getInstrumentation().targetContext, LastDatabase::class.java
    ).build()
    private val now = Instant.parse("2024-03-03T19:00:00Z")
    private var zone = ZoneId.of("Asia/Kolkata")
    private val repo = ActivityRepository(db.activities(), Clock.fixed(now, zone)) { zone }
    private val input = ActivityInput("Read", "book", "blue")

    @After fun close() = db.close()

    @Test fun repeatedConcurrentLogsAndExactUndo() = runBlocking {
        val id = repo.create(input)
        val other = repo.create(input.copy(name = "Walk"))
        val first = repo.log(id, now.minusSeconds(2))
        val ids = List(20) { async(Dispatchers.Default) { repo.log(id) } }.awaitAll()
        val otherLog = repo.log(other)
        assertEquals(20, ids.toSet().size)
        assertEquals(21, repo.observeLogs(id).first().size)
        assertTrue(repo.deleteLog(first))
        assertFalse(repo.deleteLog(first))
        val remaining = repo.observeLogs(id).first()
        assertEquals(ids.toSet(), remaining.map { it.id }.toSet())
        remaining.forEach {
            assertEquals(it.id, UUID.fromString(it.id).toString())
            assertEquals(now.toEpochMilli(), it.occurredAt)
            assertEquals("2024-03-04", it.recordedDate)
            assertEquals("Asia/Kolkata", it.recordedZoneId)
        }
        assertEquals(otherLog, repo.observeLogs(other).first().single().id)
    }

    @Test fun cannotLogMissingArchivedOrFuture() = runBlocking {
        val id = repo.create(input)
        try {
            repo.log(id, now.plusMillis(1))
            fail("Accepted future time")
        } catch (_: IllegalArgumentException) {
            assertTrue(repo.observeLogs(id).first().isEmpty())
        }
        repo.setArchived(id, true)
        for (target in listOf(id, UUID.randomUUID().toString())) {
            try {
                repo.log(target)
                fail("Accepted inactive activity")
            } catch (_: IllegalStateException) {
                assertTrue(repo.observeLogs(target).first().isEmpty())
            }
        }
    }

    @Test fun reactiveCountsAndOriginalDatesSurviveTravel() = runBlocking {
        withTimeout(10000) {
            val id = repo.create(input)
            val today = MutableStateFlow(repo.today())
            val events = repo.observeStats(today).produceIn(this)
            assertTrue(events.receive().isEmpty())
            val first = repo.log(id)
            assertEquals(1, events.receive().getValue(id).weekCount)
            val second = repo.log(id)
            val stats = events.receive().getValue(id)
            assertEquals(2, stats.monthCount)
            assertEquals(2, stats.weekCount)
            assertNull(stats.averageDays)
            zone = ZoneId.of("America/New_York")
            today.value = repo.today()
            val afterTravel = events.receive().getValue(id)
            assertEquals("2024-03-04", afterTravel.latestRecordedDate.toString())
            assertEquals(0L, afterTravel.elapsedDays)
            assertEquals(0, afterTravel.weekCount)
            assertTrue(repo.deleteLog(first))
            assertEquals(1, events.receive().getValue(id).totalCount)
            repo.delete(id)
            assertTrue(events.receive().isEmpty())
            assertFalse(repo.deleteLog(second))
            events.cancel()
        }
    }

    @Test fun historicalOrderAndStatisticsAfterMovingAndDeleting() = runBlocking {
        val id = repo.create(input)
        val today = flowOf(repo.today())
        suspend fun stats() = repo.observeStats(today).first()[id]
        val newest = repo.log(id)
        val day = LogInput(LocalDateTime.parse("2024-03-03T09:00"), zone, " March ")
        val tied = listOf(repo.log(id, day), repo.log(id, day)).sorted()
        val logs = repo.observeLogs(id).first()
        assertEquals(listOf(newest) + tied, logs.map { it.id })
        assertEquals("March", logs.last().note)
        assertEquals(1, stats()!!.weekCount)
        assertEquals(3, stats()!!.monthCount)
        assertTrue(repo.editLog(logs.first(), day.copy(local = day.local.minusDays(3))))
        assertEquals(0, stats()!!.weekCount)
        assertEquals(2, stats()!!.monthCount)
        assertEquals(1L, stats()!!.elapsedDays)
        tied.forEach { assertTrue(repo.deleteLog(it)) }
        assertEquals(4L, stats()!!.elapsedDays)
        assertEquals(newest, repo.observeLogs(id).first().single().id)
        assertTrue(repo.deleteLog(newest))
        assertNull(stats())
        assertFalse(repo.editLog(logs.first(), day))
    }

    @Test fun noteChangeAcrossZonesPreservesIdentityAndPrecision() = runBlocking {
        val id = repo.create(input)
        repo.log(id, now.minusMillis(12345))
        suspend fun entry() = repo.observeLogs(id).first().single()
        val original = entry()
        zone = ZoneId.of("America/New_York")
        assertTrue(repo.editLog(original, original.asInput().copy(note = "  note ")))
        assertEquals(original.copy(note = "note"), entry())
        assertTrue(repo.editLog(entry(), entry().asInput().copy(note = " ")))
        assertEquals(original, entry())
    }
}
