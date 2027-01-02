package com.pulkit.last

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class TestSettings : SettingsRepository {
    override val data = MutableStateFlow(Settings())
    override suspend fun update(change: (Settings) -> Settings) = data.update(change)
}
