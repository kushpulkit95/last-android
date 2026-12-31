package com.pulkit.last

import com.pulkit.last.data.local.ActivityLogEntity
import com.pulkit.last.ui.log.*
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class HistoryTest {
    private val row = ActivityLogEntity("b", "read",
        Instant.parse("2026-12-23T20:14:32Z").toEpochMilli(), "2026-12-24", "Asia/Kolkata", null)

    @Test fun travelAndTiesUseRecordedDayThenInstantThenId() {
        val previous = row.copy(id = "d", recordedDate = "2026-12-23",
            recordedZoneId = "America/New_York", occurredAt = row.occurredAt + 60000)
        val later = row.copy(id = "c", occurredAt = row.occurredAt + 1000)
        val days = groupHistory(listOf(previous, row, later, row.copy(id = "a")))
        assertEquals(listOf("THU", "WED"), days.map { it.weekday })
        assertEquals("24 DEC 2026", days.first().label)
        assertEquals(listOf("c", "a", "b"), days.first().entries.map { it.id })
        assertEquals(listOf(3, 1), days.map { it.entries.size })
        assertEquals(1, days.first().entries.map { it.historyTime(false) }.distinct().size)
    }

    @Test fun compactTimeAndDetailedOriginalOffset() {
        assertEquals("1:44 AM", row.historyTime(false))
        assertEquals("01:44", row.historyTime(true))
        assertTrue(row.historyTime(true, true).contains("01:44:32\nAsia/Kolkata (UTC+05:30)"))
        val summer = row.copy(recordedZoneId = "America/New_York",
            occurredAt = Instant.parse("2026-07-01T21:44:33Z").toEpochMilli(), recordedDate = "2026-07-01")
        assertEquals("5:44 PM", summer.historyTime(false))
        assertTrue(summer.historyTime(false, true).contains("UTC-04:00"))
    }

    @Test fun totals() {
        assertTrue(groupHistory(emptyList()).isEmpty())
        assertEquals("00 LOGS", logCount(0))
        assertEquals("01 LOG", logCount(1))
        assertEquals("06 LOGS", logCount(6))
        assertEquals("123 LOGS", logCount(123))
    }
}
