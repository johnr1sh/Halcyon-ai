package com.halcyon.agent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HalcyonColors = darkColorScheme(
    primary = Color(0xFF76E4FF),
    onPrimary = Color(0xFF08131C),
    secondary = Color(0xFF8DF5D0),
    background = Color(0xFF080B12),
    surface = Color(0xFF111A28),
    onSurface = Color(0xFFE6EDF6),
)

@Composable
fun HalcyonTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HalcyonColors, content = content)
}
