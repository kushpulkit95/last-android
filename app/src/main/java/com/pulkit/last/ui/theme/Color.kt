package com.pulkit.last.ui.theme

import androidx.compose.ui.graphics.Color

enum class ActivityColor(val key: String, val color: Color) {
    Red("red", Color(0xFFE5484D)),
    Green("green", Color(0xFF46A758)),
    Blue("blue", Color(0xFF3E8BDE)),
    Purple("purple", Color(0xFF8E6CD1)),
    Orange("orange", Color(0xFFE89532)),
    Yellow("yellow", Color(0xFFD4B83F)),
    Pink("pink", Color(0xFFD66A9B)),
    Gray("gray", Color(0xFF909090));

    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: Gray
    }
}
