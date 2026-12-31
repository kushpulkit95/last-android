package com.pulkit.last

import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.data.local.CalendarMark
import com.pulkit.last.ui.calendar.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarTest {
    @Test fun leapAndMondayAlignment() {
        val feb = monthCells(YearMonth.of(2024, 2))
        assertEquals(3, feb.indexOfFirst { it != null })
        assertEquals(29, feb.filterNotNull().size)
        assertEquals(28, monthCells(YearMonth.of(2021, 2)).size)
        assertEquals(42, monthCells(YearMonth.of(2024, 9)).size)
        assertNull(feb.last())
    }

    @Test fun clampingAndYearBoundary() {
        val january = LocalDate.of(2024, 1, 31)
        assertEquals(LocalDate.of(2023, 12, 31), january.minusMonths(1))
        assertEquals(LocalDate.of(2024, 2, 29), january.plusMonths(1))
    }

    @Test fun distinctAndFilteredOverflow() {
        val day = LocalDate.of(2024, 3, 4)
        val marks = listOf("d", "c", "a", "a", "b", "e").map { CalendarMark(day.toString(), it) }
        val dots = indicators(marks, setOf("a", "b", "c", "d")).getValue(day)
        assertEquals(listOf("a", "b", "c"), dots.visible)
        assertEquals(1, dots.extra)
        assertTrue(indicators(marks, emptySet()).isEmpty())
    }

    @Test fun allNoneAndArchiveReconciliation() {
        val row = ActivityEntity("a", "Read", "book", "blue", null, 1)
        val archived = row.copy(archived = true)
        assertTrue(CalendarFilter().matches(row))
        assertFalse(CalendarFilter().matches(archived))
        val selected = CalendarFilter(emptySet()).toggle("a").toggle("b")
        assertTrue(selected.matches(row.copy(name = "Books")))
        assertTrue(selected.copy(archived = true).matches(archived))
        assertEquals(setOf("a"), selected.reconcile(listOf(archived)).ids)
        assertFalse(selected.reconcile(emptyList()).matches(row))
    }
}
