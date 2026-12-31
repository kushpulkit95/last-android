package com.pulkit.last

import com.pulkit.last.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class LogInputTest {
    private val zone = ZoneId.of("America/New_York")
    private val now = Instant.parse("2024-11-03T07:00:00Z")
    private fun input(value: String) = LogInput(LocalDateTime.parse(value), zone)

    @Test fun rejectsGapAndRequiresExplicitOverlapChoice() {
        assertThrows(InvalidLogTime::class.java) { input("2024-03-10T02:30").resolve(now) }
        val overlap = input("2024-11-03T01:30")
        assertThrows(InvalidLogTime::class.java) { overlap.resolve(now) }
        for ((hour, utc) in listOf(-4 to "05", -5 to "06")) {
            val choice = overlap.copy(offset = ZoneOffset.ofHours(hour))
            assertEquals(Instant.parse("2024-11-03T$utc:30:00Z"), choice.resolve(now).toInstant())
        }
    }

    @Test fun rejectsFutureInstantEvenWithinRepeatedHour() {
        val later = input("2024-11-03T01:30").copy(offset = ZoneOffset.ofHours(-5))
        assertThrows(InvalidLogTime::class.java) { later.resolve(now.minusSeconds(3600)) }
        assertThrows(InvalidLogTime::class.java) { input("2024-11-04T00:00").resolve(now) }
        assertEquals(now, input("2024-11-03T02:00").resolve(now).toInstant())
    }
}
