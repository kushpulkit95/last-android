package com.pulkit.last.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val ScreenPadding = 16.dp
val ItemGap = 12.dp

internal val dark = darkColorScheme(
    primary = Color(0xFFFF343B),
    onPrimary = Color.Black,
    background = Color.Black,
    surface = Color(0xFF141414),
    onBackground = Color(0xFFF5F5F5),
    onSurface = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFA0A0A0),
    outline = Color(0xFFA0A0A0),
    outlineVariant = Color(0xFF292929)
)

internal val light = lightColorScheme(
    primary = Color(0xFFD71921),
    onPrimary = Color.White,
    background = Color(0xFFF5F5F5),
    surface = Color.White,
    onBackground = Color(0xFF111111),
    onSurface = Color(0xFF111111),
    onSurfaceVariant = Color(0xFF666666),
    outline = Color(0xFF666666),
    outlineVariant = Color(0xFFE0E0E0)
)

@Composable
fun LASTTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) dark else light,
        typography = Typography,
        shapes = Shapes(medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp)),
        content = content
    )
}
