package com.pulkit.last.widget

import com.pulkit.last.backup.Session
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class InteractionTest {
    private val target = Target(1, "00000000-0000-4000-8000-000000000001", "first", "initial")

    @Test fun feedbackIsPerInstanceAndExtendsOnRepeat() {
        val window = FeedbackWindow()
        window.mark(target, 100)
        assertEquals(1700L, window.remaining(target, 100))
        assertEquals(0L, window.remaining(target.copy(number = 2), 101))
        assertEquals(0L, window.remaining(target.copy(generation = "second"), 102))
        window.mark(target, 1100)
        assertEquals(1000L, window.remaining(target, 1800))
        assertEquals(0L, window.remaining(target, 2800))
        window.mark(target, 2900)
        assertEquals(0L, FeedbackWindow().remaining(target, 3000))
        window.clearAll()
        assertEquals(0L, window.remaining(target, 3000))
    }

    @Test fun identityRejectsOldBindingRestoreAndInvalidId() {
        val binding = Binding(target.uuid,"first")
        assertTrue(target.matches(Session(), binding))
        assertFalse(target.matches(Session(epoch = "next"), binding))
        assertFalse(target.matches(Session(), binding.copy(generation = "new")))
        assertFalse(target.matches(Session(), binding.copy(uuid = null)))
        assertFalse(target.copy(uuid = "bad").matches(Session(), Binding("bad","first")))
    }

    @Test fun localMidnightAcrossWeeksYearsZonesAndClockRollback() {
        fun next(now: String, zone: String = "UTC") = nextRollover(Instant.parse(now), ZoneId.of(zone), 2)
        assertEquals(Instant.parse("2024-02-29T00:00:00Z"), next("2024-02-28T23:59:59Z"))
        assertEquals(Instant.parse("2024-03-01T00:00:00Z"), next("2024-02-29T23:59:59Z"))
        assertNull(nextRollover(Instant.EPOCH, ZoneOffset.UTC, 0))
        assertEquals(Instant.parse("2024-01-01T00:00:00Z"), next("2023-12-31T23:59:59Z"))
        assertEquals(Instant.parse("2024-01-02T00:00:00Z"), next("2024-01-01T00:00:00Z"))
        assertEquals(Instant.parse("2024-01-01T18:30:00Z"), next("2023-12-31T23:59:59Z", "Asia/Kolkata"))
        assertEquals(Instant.parse("2023-12-31T00:00:00Z"), next("2023-12-30T22:00:00Z"))
        assertEquals(Instant.parse("2024-03-11T04:00:00Z"), next("2024-03-10T05:00:00Z","America/New_York"))
        assertEquals(Instant.parse("2024-11-04T05:00:00Z"), next("2024-11-03T04:00:00Z","America/New_York"))
    }

    @Test fun targetingSkipsUnrelatedAndSurvivesOneFailure() = runBlocking {
        val updates = mutableListOf<Int>()
        val rows = mapOf(1 to "a", 2 to "b", 3 to "a")
        refreshMatching(intArrayOf(1,2,3,4), setOf("a"), { rows[it] }) {
            updates.add(it)
            if (it == 1) error("host unavailable")
        }
        assertEquals(listOf(1,3), updates)
        updates.clear()
        refreshMatching(intArrayOf(2,3,4), null, { error("unneeded") }) { updates.add(it) }
        assertEquals(listOf(2,3,4), updates)
    }
}
