package com.pulkit.last

import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.theme.ActivityColor
import org.junit.Assert.*
import org.junit.Test

class ActivityInputTest {
    private val input = ActivityInput("Read", "book", "blue")

    @Test fun nameMustContainVisibleText() {
        for (name in listOf("", " ", "\n\t", "\u00A0")) {
            assertThrows(IllegalArgumentException::class.java) { input.copy(name = name).validate() }
        }
        input.copy(name = "  Read a book  ").validate()
    }

    @Test fun intervalCanBeAbsentOrPositive() {
        assertNull(input.days)
        assertNull(input.copy(interval = "  ").days)
        assertEquals(1, input.copy(interval = " 01 ").days)
        assertEquals(Int.MAX_VALUE, input.copy(interval = "2147483647").days)
    }

    @Test fun rejectInvalidIntervalsAndOverflow() {
        for (interval in listOf("0", "-1", "2.5", "1e3", "ten", "2 0", "2147483648")) {
            assertThrows(IllegalArgumentException::class.java) { input.copy(interval = interval).validate() }
        }
    }

    @Test fun activityKeysExcludeControlsAndHaveStableFallbacks() {
        for (key in IconRegistry.categories.values.flatten()) {
            assertEquals(key, IconRegistry.activityKey(key))
        }
        for (key in listOf("", "missing", "grid", "plus", "list")) {
            assertEquals("circle", IconRegistry.activityKey(key))
        }
        ActivityColor.entries.forEach { assertEquals(it, ActivityColor.fromKey(it.key)) }
        assertEquals(ActivityColor.Gray, ActivityColor.fromKey("missing"))
    }
}
