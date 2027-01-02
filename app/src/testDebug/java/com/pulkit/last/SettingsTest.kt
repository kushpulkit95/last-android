package com.pulkit.last

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.datastore.preferences.core.*
import com.pulkit.last.data.local.ActivityEntity
import com.pulkit.last.domain.ActivityStats
import org.junit.Assert.*
import org.junit.Test

class SettingsTest {
    private val rows = listOf("Zulu", "alpha", "ALPHA").mapIndexed { i, name ->
        ActivityEntity(i.toString(), name, "book", "purple", null, if (i == 0) 1 else 2)
    }
    private val stats = mapOf("0" to ActivityStats(20, weekCount = 1), "2" to ActivityStats(10, weekCount = 3))

    @Test fun feedbackFollowsCurrentPreference() {
        val system = object : HapticFeedback {
            var calls = 0
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) { calls++ }
        }
        for (enabled in listOf(true, false, true)) {
            Settings(haptics = enabled).feedback(system).performHapticFeedback(HapticFeedbackType.LongPress)
        }
        assertEquals(2, system.calls)
    }

    @Test fun defaultsAndUnknownKeys() {
        assertEquals(Settings(), StoredSettings.decode(emptyPreferences()))
        val prefs = preferencesOf(stringPreferencesKey("layout") to "FUTURE",
            stringPreferencesKey("theme") to "DARK", stringPreferencesKey("sort") to "unknown")
        assertEquals(Settings(theme = Appearance.Dark), StoredSettings.decode(prefs))
    }

    @Test fun allModesBreakTiesByCreationAndId() {
        val expected = listOf("012", "120", "021", "120", "120", "201", "210")
        Sort.entries.forEachIndexed { i, sort ->
            val prefs = Settings(sort = sort, order = listOf("2", "1", "0"))
            assertEquals(sort.label, expected[i], prefs.sorted(rows.reversed(), stats).joinToString("") { it.id })
            assertEquals("1", prefs.copy(pins = setOf("1")).sorted(rows, stats).first().id)
        }
    }

    @Test fun staleDeletedDuplicateAndNewIds() {
        val s = Settings(order = listOf("b","a","b","gone"), pins = setOf("gone","a"))
        val clean = s.reconcile(listOf("a","b","c"))
        assertEquals(listOf("b","a","c"), clean.order)
        assertEquals(setOf("a"), clean.pins)
        assertEquals(clean, clean.reconcile(listOf("a","b","c")))
    }

    @Test fun savePreservesArchivedAndOtherGroupSlots() {
        val s = Settings(order = listOf("a","archived","b","c","d"), pins = setOf("a","c","archived"))
        val saved = s.mergeDraft(listOf("d","c","a","b"), setOf("a","b","c","d"))
        assertEquals(listOf("c","archived","d","a","b"), saved.order)
        assertEquals(s.pins, saved.pins)
        assertEquals(Sort.MANUAL_ORDER, saved.sort)
        assertEquals(saved.order, saved.copy(sort = Sort.ALPHABETICAL).order)
    }
}
