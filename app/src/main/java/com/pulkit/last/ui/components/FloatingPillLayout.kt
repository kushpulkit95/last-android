package com.pulkit.last.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pulkit.last.ui.theme.ScreenPadding

@Composable
internal fun FloatingPillLayout(
    label: String,
    host: SnackbarHostState,
    onClick: () -> Unit,
    icon: String = "plus",
    outlined: Boolean = false,
    visible: Boolean = true,
    enabled: Boolean = true,
    content: @Composable (PaddingValues) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    var overlayHeight by remember { mutableStateOf(0.dp) }
    Box(Modifier.fillMaxSize()) {
        content(PaddingValues(ScreenPadding, ScreenPadding, ScreenPadding, ScreenPadding + overlayHeight))
        // LastApp already places this box inside safe insets and above the tab bar.
        Column(Modifier.align(Alignment.BottomCenter)
            .onSizeChanged { overlayHeight = with(density) { it.height.toDp() } },
            horizontalAlignment = Alignment.CenterHorizontally) {
            SnackbarHost(host)
            if (visible) {
                Button(
                    onClick = onClick,
                    modifier = Modifier.padding(bottom = ScreenPadding).heightIn(min = 48.dp),
                    enabled = enabled,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    border = if (outlined) BorderStroke(1.dp, colors.outline) else null,
                    colors = if (outlined) ButtonDefaults.buttonColors(colors.surface, colors.onSurface)
                        else ButtonDefaults.buttonColors(colors.onSurface, colors.surface)
                ) {
                    PixelGlyph(icon)
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
