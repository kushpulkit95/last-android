package com.pulkit.last.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoStatsTest {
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

    @Test fun sampleStartsAtBoardValues() {
        assertEquals("02", DemoStats().days)
        assertEquals(2, DemoStats().weekly)
    }

    @Test fun repeatedSimulationsStayAtZeroDaysAndIncreaseFrequency() {
        for (taps in listOf(1, 2, 10)) {
            assertEquals("00", DemoStats(taps).days)
            assertEquals(2 + taps, DemoStats(taps).weekly)
        }
    }
}
