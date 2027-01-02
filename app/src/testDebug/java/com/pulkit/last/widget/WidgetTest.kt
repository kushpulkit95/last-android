package com.pulkit.last.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.Settings
import com.pulkit.last.Sort

class WidgetTest {
    @Test fun eachResponsiveSizeSelectsItsOwnLayout() {
        WidgetLayout.entries.forEach { layout ->
            assertEquals(layout, WidgetLayout.forSize(layout.minimum))
        }
    }

    @Test fun resizingEitherAxisChangesTheComposition() {
        fun layout(width: Int, height: Int) = WidgetLayout.forSize(DpSize(width.dp, height.dp))
        assertEquals(WidgetLayout.Compact, layout(160, 160))
        assertEquals(WidgetLayout.Slim, layout(340, 70))
        assertEquals(WidgetLayout.Expanded, layout(340, 160))
        assertEquals(WidgetLayout.Compact, layout(229, 96))
        assertEquals(WidgetLayout.Slim, layout(230, 95))
        assertEquals(WidgetLayout.Minimal, layout(229, 95))
        assertEquals(WidgetLayout.Minimal, layout(100, 44))
    }

    private fun row(days: Long?, weekly: Int = 0) = Tracked("id", "Activity", "book",
        com.pulkit.last.ui.theme.ActivityColor.Blue,
        com.pulkit.last.domain.ActivityStats(elapsedDays = days, weekCount = weekly))

    @Test fun elapsedMasksAndNever() {
        assertEquals("02", row(2).digits)
        assertEquals("1001", row(1001).digits)
        assertEquals("--", row(null).digits)
        assertEquals("Never logged", row(null).last)
    }

    @Test fun repeatedLogsStayAtZeroDaysAndIncreaseFrequency() {
        for (count in listOf(1, 2, 10)) {
            val today = java.time.LocalDate.of(2027, 1, 4)
            val stats = com.pulkit.last.domain.calculateStats(listOf(
                com.pulkit.last.domain.DailyLogs("id", today.toString(), 1, count)
            ), today)
            assertEquals("00", row(null).copy(stats = stats).digits)
            assertEquals(count, stats.weekCount)
        }
    }

    @Test fun pickerSharesHomeOrderAndExcludesArchived() {
        val rows = (1..5).map { ActivityEntity("$it", "Name $it", "book", "blue", null, it.toLong(), it == 2) }
        for (mode in Sort.entries) {
            val settings = Settings(sort = mode, pins = setOf("4"), order = listOf("5","1","3","4","2"))
            val choices = sortedChoices(settings, rows, emptyMap())
            assertEquals("4", choices.first().id)
            assertEquals(settings.sorted(rows.filterNot { it.archived }, emptyMap()).map { it.id }, choices.map { it.id })
        }
    }

    @Test fun selectionUsesOnlyTheBoundUuid() {
        val activity = row(2)
        assertEquals(null, preselect(emptyList(), activity.id))
        assertEquals(null, preselect(listOf(activity), null))
        assertEquals(null, preselect(listOf(activity), "missing"))
        assertEquals(activity, preselect(listOf(activity.copy(id = "other"), activity), activity.id))
    }
}
