package com.pulkit.last

import com.pulkit.last.data.local.*
import com.pulkit.last.ui.details.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class DetailsTest {
    private val today = LocalDate.of(2024, 3, 4)
    private val row = ActivityEntity("a", "Read", "book", "blue", 3, 0)

    @Test fun intervalsAndPlurality() {
        assertNull(intervalStatus(null, 5))
        assertEquals("Starts with your first log", intervalStatus(1, null))
        assertEquals("1 day remaining", intervalStatus(3, 2))
        assertEquals("2 days remaining", intervalStatus(3, 1))
        assertEquals("Due today", intervalStatus(3, 3))
        assertEquals("Overdue by 1 day", intervalStatus(3, 4))
        assertEquals("Overdue by 2 days", intervalStatus(3, 5))
    }

    @Test fun recentIncludesAllEntriesAndStatisticsIncludeOlderDates() {
        val logs = listOf(0L, 0L, 1L, 2L, 2L, 6L).mapIndexed { i, ago ->
            val date = today.minusDays(ago)
            ActivityLogEntity("$i", row.id, date.toEpochDay() * 86400000 + i, date.toString(), "UTC", null)
        }
        val state = detailsState(row, logs.reversed(), today)
        assertEquals(listOf(2, 1, 2), state.recent.map { it.entries.size })
        assertEquals("1", state.last?.id)
        assertEquals(6, state.stats.totalCount)
        assertEquals(2, state.stats.weekCount)
        assertEquals(5, state.stats.monthCount)
        assertEquals(2.0, state.stats.averageDays!!, 0.001)
        assertEquals(0L, state.stats.elapsedDays)
        assertNull(detailsState(row, logs.take(2), today).stats.averageDays)
        assertNull(detailsState(row, emptyList(), today).stats.elapsedDays)
    }

    @Test fun previewReplacesDatesAfterInsertMoveDeleteAndUndo() {
        fun entry(id: String, ago: Long): ActivityLogEntity {
            val date = today.minusDays(ago)
            return ActivityLogEntity(id, row.id, date.toEpochDay() * 86400000, date.toString(), "UTC", null)
        }
        fun preview(rows: List<ActivityLogEntity>) =
            detailsState(row, rows, today).recent.map { it.date }
        val existing = (1L..4L).map { entry("$it", it) }
        val added = existing + entry("now", 0)
        assertEquals(listOf(today), preview(List(100) { entry("$it", 0) }))
        assertEquals(2, preview(existing.take(2)).size)
        assertEquals(listOf(today, today.minusDays(1), today.minusDays(2)), preview(added))
        assertEquals(preview(existing), preview(added.filterNot { it.id == "now" }))
        val moved = existing.drop(1) + entry("1", 2)
        assertEquals(existing.drop(1).map { java.time.LocalDate.parse(it.recordedDate) }, preview(moved))
        assertEquals(2, detailsState(row, moved, today).recent.first().entries.size)
    }
}
