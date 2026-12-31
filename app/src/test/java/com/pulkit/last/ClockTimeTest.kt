package com.pulkit.last

import com.pulkit.last.ui.log.clockTime
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalTime

class ClockTimeTest {
    @Test fun midnightNoonAndPeriods() {
        assertEquals(LocalTime.MIDNIGHT, clockTime("12", "00", false, false))
        assertEquals(LocalTime.NOON, clockTime("12", "00", false, true))
        assertEquals(LocalTime.of(17, 44), clockTime("5", "44", false, true))
        assertEquals(LocalTime.of(5, 44), clockTime("5", "44", false, false))
        assertEquals(LocalTime.of(23, 59), clockTime("23", "59", true, false))
    }

    @Test fun incompleteAndInvalid() {
        for (h in listOf("", "00", "13")) assertNull(clockTime(h, "00", false, false))
        for (h in listOf("", "-1", "24")) assertNull(clockTime(h, "00", true, false))
        for (m in listOf("", "-1", "60")) assertNull(clockTime("1", m, false, true))
    }
}
