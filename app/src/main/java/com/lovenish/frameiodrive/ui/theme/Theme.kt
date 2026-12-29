package com.lovenish.frameiodrive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SymfoniumDarkColors = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    surface = Color(0xFF0E1116),
    surfaceContainer = Color(0xFF171C24),
    background = Color(0xFF090C10)
)

@Composable
fun FrameAudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SymfoniumDarkColors, content = content)
}
