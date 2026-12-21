package com.pulkit.last

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import com.pulkit.last.ui.components.IconRegistry
import com.pulkit.last.ui.components.pixelPaths
import com.pulkit.last.ui.dashboardSamples
import com.pulkit.last.ui.home.sampleActivities
import com.pulkit.last.ui.theme.dark
import com.pulkit.last.ui.theme.light
import org.junit.Assert.*
import org.junit.Test

class DashboardTest {
    @Test fun appearanceFollowsSystemUnlessOverridden() {
        for (night in listOf(false, true)) {
            assertEquals(night, Appearance.System.isDark(night))
            assertTrue(Appearance.Dark.isDark(night))
            assertFalse(Appearance.Light.isDark(night))
        }
    }

    @Test fun dashboardTextHasReadableContrast() {
        for (scheme in listOf(light, dark)) {
            for (surface in listOf(scheme.background, scheme.surface)) {
                for (text in listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary)) {
                    val a = surface.luminance()
                    val b = text.luminance()
                    val contrast = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                    assertTrue("$text on $surface = $contrast", contrast >= 4.5f)
                }
            }
        }
    }

    @Test fun sampleSizesAndBoundaryCases() {
        assertSame(sampleActivities, dashboardSamples(6))
        for (size in listOf(0, 1, 20, 50)) {
            val activities = dashboardSamples(size)
            assertEquals(size, activities.size)
            if (size > 0) {
                assertNull(activities.first().daysAgo)
                assertTrue(activities.first().name.length > 40)
            }
        }
    }

    @Test fun iconKeysAreUniqueAndPathsParse() {
        val keys = IconRegistry.categories.values.flatten()
        assertEquals(keys.size, keys.distinct().size)
        assertTrue(keys.size in 100..150)
        assertEquals("circle", IconRegistry.resolve("unknown"))
        for (key in keys + sampleActivities.map { it.iconKey }) {
            assertEquals(key, IconRegistry.resolve(key))
        }
        pixelPaths.values.forEach { group ->
            group.forEach { (key, data) ->
                assertTrue(key, PathParser().parsePathString(data).toNodes().isNotEmpty())
            }
        }
    }
}
