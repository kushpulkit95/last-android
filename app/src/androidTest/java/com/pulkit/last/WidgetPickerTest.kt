package com.pulkit.last

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.pulkit.last.backup.Session
import com.pulkit.last.domain.ActivityStats
import com.pulkit.last.ui.theme.ActivityColor
import com.pulkit.last.ui.theme.LASTTheme
import com.pulkit.last.widget.*
import org.junit.Rule
import org.junit.Test

class WidgetPickerTest {
    @get:Rule val ui = createComposeRule()

    @Test fun emptySelectionConfirmationAndReconfiguration() {
        val options = mutableStateOf(Choices(Session(), Binding(null), Settings(), emptyList()))
        val row = Tracked("first", "Shampoo", "shower", ActivityColor.Blue, ActivityStats())
        var saved: String? = null
        ui.setContent {
            LASTTheme { Column { Picker(options.value, Save.Idle, { saved = it.id }, {}) } }
        }
        ui.onNodeWithText("No active activities yet.").assertExists()
        ui.onNodeWithText("Add widget").assertDoesNotExist()
        ui.runOnIdle { options.value = options.value.copy(rows = listOf(row, row.copy(id = "second", name = "Journal"))) }
        ui.onNodeWithText("Add widget").assertIsNotEnabled()
        ui.onNodeWithText("Shampoo").performClick()
        ui.runOnIdle { check(saved == null) }
        ui.onNodeWithText("Add widget").performClick()
        ui.runOnIdle {
            check(saved == row.id)
            options.value = options.value.copy(original = Binding("second"))
        }
        ui.onNodeWithText("Journal").assertIsSelected()
        ui.onNodeWithText("Save widget").performClick()
        ui.runOnIdle { check(saved == "second") }
    }
}
